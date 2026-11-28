package com.example.engine

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import com.example.data.PreferencesRepository
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic helper for WebNest App Lock.
 * - Hashes PIN/password credentials with a random 16-byte salt via PBKDF2WithHmacSHA256.
 * - Seals the resulting verifier with Android Keystore AES/GCM/NoPadding so raw secrets
 *   or predictable hashes are never stored directly in DataStore.
 */
object SecurityCryptoManager {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "webnest_applock_master_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val PBKDF2_KEY_BITS = 256
    private const val PREFIX_KEYSTORE = "v2ks:"
    private const val PREFIX_SALTED_PLAIN = "v2plain:"

    private val secureRandom = SecureRandom()

    fun sealCredential(rawCredential: String): String {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val derived = pbkdf2(rawCredential, salt)
        val payload = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(derived, Base64.NO_WRAP)

        return runCatching {
            val secretKey = getOrCreateAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
            PREFIX_KEYSTORE +
                Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(cipherText, Base64.NO_WRAP)
        }.getOrElse {
            // Salted PBKDF2 fallback when Keystore is unavailable (e.g., JVM test environment)
            PREFIX_SALTED_PLAIN + payload
        }
    }

    fun verifyCredential(
        rawInput: String,
        sealedVerifier: String,
        legacyCredentialHash: String = ""
    ): Boolean {
        if (sealedVerifier.isNotBlank()) {
            val payload = when {
                sealedVerifier.startsWith(PREFIX_KEYSTORE) -> decryptPayload(
                    sealedVerifier.removePrefix(PREFIX_KEYSTORE)
                )
                sealedVerifier.startsWith(PREFIX_SALTED_PLAIN) ->
                    sealedVerifier.removePrefix(PREFIX_SALTED_PLAIN)
                else -> null
            }
            if (payload != null) {
                val parts = payload.split(':')
                if (parts.size == 2) {
                    val salt = runCatching { Base64.decode(parts[0], Base64.NO_WRAP) }.getOrNull()
                    val expected = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull()
                    if (salt != null && expected != null) {
                        val candidate = pbkdf2(rawInput, salt)
                        return MessageDigest.isEqual(candidate, expected)
                    }
                }
            }
        }

        if (legacyCredentialHash.isNotBlank()) {
            val candidateLegacy = PreferencesRepository.hashCredential(rawInput)
            return MessageDigest.isEqual(
                candidateLegacy.toByteArray(Charsets.UTF_8),
                legacyCredentialHash.toByteArray(Charsets.UTF_8)
            )
        }

        return false
    }

    fun hasAnyCredential(sealedVerifier: String, legacyHash: String): Boolean {
        return sealedVerifier.isNotBlank() || legacyHash.isNotBlank()
    }

    fun isBiometricAvailable(context: Context): Boolean {
        return runCatching {
            val manager = BiometricManager.from(context)
            val result = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            result == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    private fun decryptPayload(encodedIvAndCipher: String): String? {
        return runCatching {
            val parts = encodedIvAndCipher.split(':')
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val secretKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: return null
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun pbkdf2(raw: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(raw.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
