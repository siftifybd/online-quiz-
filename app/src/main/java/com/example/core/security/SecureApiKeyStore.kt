package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecureApiKeyStore {
    private const val PREFS_NAME = "online_quiz_secure_vault"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "OnlineQuizApiVaultKey"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LEN_BYTES = 12
    private const val TAG_BITS = 128

    private val memoryCache = mutableMapOf<String, String>()

    fun saveKey(context: Context?, provider: String, apiKey: String) {
        val cleanProvider = provider.trim().lowercase()
        val cleanKey = apiKey.trim()
        if (cleanProvider.isBlank() || cleanKey.isBlank()) return
        memoryCache[cleanProvider] = cleanKey
        val appContext = context?.applicationContext ?: return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encrypted = runCatching { encryptWithKeystore(cleanKey) }.getOrNull()
        if (encrypted != null) {
            prefs.edit().putString("enc_$cleanProvider", encrypted).apply()
        }
    }

    fun getKey(context: Context?, provider: String): String? {
        val cleanProvider = provider.trim().lowercase()
        memoryCache[cleanProvider]?.let { return it }
        val appContext = context?.applicationContext ?: return null
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString("enc_$cleanProvider", null) ?: return null
        val decrypted = runCatching { decryptWithKeystore(stored) }.getOrNull()
        if (!decrypted.isNullOrBlank()) {
            memoryCache[cleanProvider] = decrypted
        }
        return decrypted
    }

    fun removeKey(context: Context?, provider: String) {
        val cleanProvider = provider.trim().lowercase()
        memoryCache.remove(cleanProvider)
        val appContext = context?.applicationContext ?: return
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("enc_$cleanProvider")
            .apply()
    }

    fun maskedHint(apiKey: String): String {
        val clean = apiKey.trim()
        return if (clean.length >= 6) "••••${clean.takeLast(4)}" else "••••"
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptWithKeystore(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > IV_LEN_BYTES)
        val iv = combined.copyOfRange(0, IV_LEN_BYTES)
        val ciphertext = combined.copyOfRange(IV_LEN_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
        val plain = cipher.doFinal(ciphertext)
        return String(plain, StandardCharsets.UTF_8)
    }
}
