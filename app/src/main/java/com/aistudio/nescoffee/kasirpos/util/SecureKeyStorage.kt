package com.aistudio.nescoffee.kasirpos.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Penyimpanan lokal terenkripsi untuk API Key BYO Gemini pengguna memakai Android Keystore (AES/GCM/NoPadding).
 * File shared_prefs/nescoffee_secure_keys.xml dikecualikan dari Auto Backup, Cloud Backup, Device Transfer,
 * BackupPayload ZIP, dan Firestore.
 */
object SecureKeyStorage {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "nescoffee_gemini_byo_key_v1"
    private const val PREFS_NAME = "nescoffee_secure_keys"
    private const val PREF_GEMINI_KEY_ENC = "gemini_api_key_enc"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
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

    fun saveGeminiApiKey(context: Context, rawKey: String): Result<Unit> = runCatching {
        val clean = rawKey.trim()
        require(clean.length >= 16) { "API key terlalu pendek. Periksa kembali kunci Gemini Anda." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_GEMINI_KEY_ENC, encoded)
            .apply()
    }

    fun loadGeminiApiKey(context: Context): String {
        return runCatching {
            val encoded = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREF_GEMINI_KEY_ENC, null)
                ?.takeIf { it.isNotBlank() }
                ?: return ""
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return ""
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8).trim()
        }.getOrDefault("")
    }

    fun hasGeminiApiKey(context: Context): Boolean = loadGeminiApiKey(context).isNotBlank()

    fun clearGeminiApiKey(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_GEMINI_KEY_ENC)
                .apply()
        }
    }

    fun maskedHint(rawKey: String): String {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return "Belum diatur"
        val tail = if (clean.length >= 4) clean.takeLast(4) else clean
        return "••••••••$tail"
    }
}
