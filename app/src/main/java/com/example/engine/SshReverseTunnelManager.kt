package com.example.engine

import com.example.data.TunnelProvider
import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UIKeyboardInteractive
import com.jcraft.jsch.UserInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Properties
import java.util.concurrent.atomic.AtomicBoolean

enum class OnlineTunnelState {
    OFF,
    CONNECTING,
    ONLINE,
    ERROR
}

@androidx.compose.runtime.Immutable
data class OnlineTunnelStatus(
    val state: OnlineTunnelState = OnlineTunnelState.OFF,
    val publicUrl: String? = null,
    val activeProvider: TunnelProvider? = null,
    val errorMessage: String? = null,
    val remainingAutoOffSeconds: Int? = null,
    val startedAtMillis: Long? = null
)

class SshReverseTunnelManager {

    private data class ProviderSpec(
        val provider: TunnelProvider,
        val host: String,
        val port: Int,
        val user: String,
        val remoteBindPort: Int
    )

    private var activeSession: Session? = null
    private var activeChannel: ChannelShell? = null
    private var readerJob: Job? = null
    private val intentionalStop = AtomicBoolean(false)

    suspend fun startTunnel(
        scope: CoroutineScope,
        localProxyPort: Int,
        preferredProvider: TunnelProvider,
        onStatusUpdate: (OnlineTunnelStatus) -> Unit,
        onUnexpectedDrop: (String) -> Unit
    ) {
        stopTunnel()
        intentionalStop.set(false)

        val candidates = when (preferredProvider) {
            TunnelProvider.AUTO -> listOf(
                ProviderSpec(TunnelProvider.LOCALHOST_RUN, "localhost.run", 22, "nokey", 80),
                ProviderSpec(TunnelProvider.PINGGY, "free.pinggy.io", 443, "qr", 0),
                ProviderSpec(TunnelProvider.SERVEO, "serveo.net", 22, "serveo", 80)
            )
            TunnelProvider.LOCALHOST_RUN -> listOf(
                ProviderSpec(TunnelProvider.LOCALHOST_RUN, "localhost.run", 22, "nokey", 80)
            )
            TunnelProvider.PINGGY -> listOf(
                ProviderSpec(TunnelProvider.PINGGY, "free.pinggy.io", 443, "qr", 0)
            )
            TunnelProvider.SERVEO -> listOf(
                ProviderSpec(TunnelProvider.SERVEO, "serveo.net", 22, "serveo", 80)
            )
        }

        val errors = mutableListOf<String>()

        for (spec in candidates) {
            if (intentionalStop.get() || !currentCoroutineContext().isActive) return

            onStatusUpdate(
                OnlineTunnelStatus(
                    state = OnlineTunnelState.CONNECTING,
                    activeProvider = spec.provider,
                    errorMessage = null
                )
            )

            val result = connectSingleProvider(
                scope = scope,
                spec = spec,
                localProxyPort = localProxyPort,
                onUnexpectedDrop = onUnexpectedDrop
            )

            if (result.isSuccess) {
                val url = result.getOrThrow()
                onStatusUpdate(
                    OnlineTunnelStatus(
                        state = OnlineTunnelState.ONLINE,
                        publicUrl = url.trimEnd('/'),
                        activeProvider = spec.provider,
                        errorMessage = null,
                        startedAtMillis = System.currentTimeMillis()
                    )
                )
                return
            } else {
                val msg = result.exceptionOrNull()?.message ?: "Connection failed"
                errors.add("${spec.provider.label}: $msg")
                cleanupInternal()
            }
        }

        if (!intentionalStop.get()) {
            onStatusUpdate(
                OnlineTunnelStatus(
                    state = OnlineTunnelState.ERROR,
                    activeProvider = preferredProvider,
                    errorMessage = errors.lastOrNull() ?: "Unable to establish public tunnel"
                )
            )
        }
    }

    private suspend fun connectSingleProvider(
        scope: CoroutineScope,
        spec: ProviderSpec,
        localProxyPort: Int,
        onUnexpectedDrop: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val jsch = JSch()
            val session = jsch.getSession(spec.user, spec.host, spec.port)
            val config = Properties().apply {
                put("StrictHostKeyChecking", "no")
                put("PreferredAuthentications", "none,keyboard-interactive,password")
                put("ConnectTimeout", "14000")
            }
            session.setConfig(config)
            session.setUserInfo(EmptyPromptUserInfo())
            session.serverAliveInterval = 15_000
            session.serverAliveCountMax = 3

            session.connect(15_000)
            activeSession = session

            session.setPortForwardingR("127.0.0.1", spec.remoteBindPort, "127.0.0.1", localProxyPort)

            val channel = session.openChannel("shell") as ChannelShell
            channel.setPty(true)
            channel.setPtyType("xterm")
            val inputStream = channel.inputStream
            channel.connect(10_000)
            activeChannel = channel

            var foundUrl: String? = null
            val recentLines = ArrayList<String>(12)

            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
            val urlFoundResult = withTimeoutOrNull(22_000L) {
                while (isActive && !intentionalStop.get() && session.isConnected) {
                    if (inputStream.available() > 0) {
                        val line = reader.readLine() ?: break
                        val clean = stripAnsi(line).trim()
                        if (clean.isNotEmpty()) {
                            recentLines.add(clean)
                            if (recentLines.size > 15) recentLines.removeAt(0)
                            val extracted = extractPublicTunnelUrl(clean, spec.provider)
                            if (extracted != null) {
                                foundUrl = extracted
                                break
                            }
                        }
                    } else {
                        if (channel.isClosed) break
                        delay(80)
                    }
                }
                foundUrl
            }

            val resolvedUrl = urlFoundResult ?: error(
                recentLines.lastOrNull()?.take(120)
                    ?: "Timed out waiting for public URL from ${spec.provider.label}"
            )

            // Keep draining the remote PTY stream in background so the SSH window never stalls,
            // and detect when the tunnel drops unexpectedly.
            readerJob = scope.launch(Dispatchers.IO) {
                try {
                    val buf = CharArray(1024)
                    while (isActive && !intentionalStop.get() && session.isConnected && !channel.isClosed) {
                        if (inputStream.available() > 0) {
                            val n = reader.read(buf)
                            if (n < 0) break
                        } else {
                            delay(400)
                        }
                    }
                    if (!intentionalStop.get()) {
                        onUnexpectedDrop("${spec.provider.label} tunnel disconnected")
                    }
                } catch (e: Exception) {
                    if (!intentionalStop.get()) {
                        onUnexpectedDrop(e.message ?: "${spec.provider.label} connection closed")
                    }
                }
            }

            resolvedUrl
        }
    }

    fun stopTunnel() {
        intentionalStop.set(true)
        cleanupInternal()
    }

    private fun cleanupInternal() {
        runCatching { readerJob?.cancel() }
        readerJob = null
        runCatching { activeChannel?.disconnect() }
        activeChannel = null
        runCatching { activeSession?.disconnect() }
        activeSession = null
    }

    private fun stripAnsi(raw: String): String {
        return raw
            .replace(ANSI_CSI_REGEX, "")
            .replace(ANSI_OSC_REGEX, "")
            .replace("\r", "")
    }

    private fun extractPublicTunnelUrl(line: String, provider: TunnelProvider): String? {
        val matches = URL_REGEX.findAll(line).map { it.value.trimEnd('.', ',', ';', ')', ']', '"', '\'') }.toList()
        if (matches.isEmpty()) return null

        for (candidate in matches) {
            val lower = candidate.lowercase()
            val host = lower.removePrefix("https://").substringBefore('/')
            if (host.isBlank()) continue

            // Ignore documentation/promo links emitted in MOTDs
            if (host == "localhost.run" ||
                host == "www.localhost.run" ||
                host == "admin.localhost.run" ||
                host == "pinggy.io" ||
                host == "www.pinggy.io" ||
                host == "dashboard.pinggy.io" ||
                host == "serveo.net" ||
                host == "www.serveo.net" ||
                host.endsWith("twitter.com") ||
                host.endsWith("x.com") ||
                host.endsWith("github.com")
            ) {
                continue
            }

            when (provider) {
                TunnelProvider.LOCALHOST_RUN -> {
                    if (host.endsWith(".lhr.life") || host.endsWith(".lhr.rocks") || host.endsWith(".localhost.run")) {
                        return candidate
                    }
                }
                TunnelProvider.PINGGY -> {
                    if (host.contains("pinggy")) {
                        return candidate
                    }
                }
                TunnelProvider.SERVEO -> {
                    if (host.endsWith(".serveo.net") || host.endsWith(".serveousercontent.com")) {
                        return candidate
                    }
                }
                TunnelProvider.AUTO -> return candidate
            }

            // Fallback: accept any non-ignored HTTPS endpoint printed alongside "tunneled" or "forwarding"
            val lineLower = line.lowercase()
            if ("tunneled" in lineLower || "forwarding" in lineLower || "http" in lineLower) {
                return candidate
            }
        }
        return null
    }

    private class EmptyPromptUserInfo : UserInfo, UIKeyboardInteractive {
        override fun getPassphrase(): String = ""
        override fun getPassword(): String = ""
        override fun promptPassword(message: String?): Boolean = true
        override fun promptPassphrase(message: String?): Boolean = false
        override fun promptYesNo(message: String?): Boolean = true
        override fun showMessage(message: String?) {}
        override fun promptKeyboardInteractive(
            destination: String?,
            name: String?,
            instruction: String?,
            prompt: Array<out String>?,
            echo: BooleanArray?
        ): Array<String> {
            val count = prompt?.size ?: 0
            return Array(count) { "" }
        }
    }

    companion object {
        private val ANSI_CSI_REGEX = Regex("\\u001B\\[[0-9;?]*[ -/]*[@-~]")
        private val ANSI_OSC_REGEX = Regex("\\u001B\\][^\\u0007\\u001B]*(?:\\u0007|\\u001B\\\\)")
        private val URL_REGEX = Regex("""https://[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}(?::\d+)?(?:/[^\s"'<>]*)?""")
    }
}
