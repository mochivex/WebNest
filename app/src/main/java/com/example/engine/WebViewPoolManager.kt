package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Maintains at most 1 pre-warmed WebView instance in memory.
 * Initialized during main-thread idle time after first UI paint so launching a web project
 * skips cold Chromium renderer inflation and avoids frame drops or white flashes.
 */
object WebViewPoolManager {

    private var pooledWebView: WebView? = null
    private val warmScheduled = AtomicBoolean(false)
    private var appContextRef: Context? = null

    fun warmUpWhenIdle(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (pooledWebView != null || !warmScheduled.compareAndSet(false, true)) return

        Handler(Looper.getMainLooper()).post {
            Looper.myQueue().addIdleHandler {
                warmScheduled.set(false)
                if (pooledWebView == null) {
                    runCatching {
                        pooledWebView = createConfiguredWebView(appCtx)
                    }
                }
                false
            }
        }
    }

    fun acquire(context: Context): WebView {
        appContextRef = context.applicationContext
        val existing = pooledWebView
        if (existing != null) {
            pooledWebView = null
            (existing.parent as? ViewGroup)?.removeView(existing)
            val wrapper = existing.context as? MutableContextWrapper
            wrapper?.baseContext = context
            existing.onResume()
            return existing
        }
        return createConfiguredWebView(context)
    }

    fun release(webView: WebView, resetBackgroundColor: Int) {
        runCatching {
            webView.stopLoading()
            webView.removeJavascriptInterface(LocalProjectWebViewClient.BRIDGE_NAME)
            webView.setDownloadListener(null)
            webView.webChromeClient = WebChromeClient()
            webView.webViewClient = WebViewClient()
            webView.setBackgroundColor(resetBackgroundColor)
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.keepScreenOn = false
            (webView.parent as? ViewGroup)?.removeView(webView)
            val appCtx = appContextRef
            if (appCtx != null) {
                (webView.context as? MutableContextWrapper)?.baseContext = appCtx
            }
            if (pooledWebView == null) {
                pooledWebView = webView
            } else {
                webView.destroy()
            }
        }.onFailure {
            runCatching { webView.destroy() }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(context: Context): WebView {
        val wrapped = MutableContextWrapper(context)
        return WebView(wrapped).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
            }
        }
    }
}
