package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores each staff member's personal app password locally per userId.
 * - Custom password is stored only as a salted SHA-256 hash (never plaintext).
 * - The active Google Sheets sync password is encrypted with Android Keystore AES-256-GCM
 *   so live Google Sheets sync continues seamlessly after a staff member changes their password.
 */
object PersonalPasswordStore {
    private const val PREFS_NAME = "preet_personal_auth"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "preet_news_sync_aes_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun hashKey(userId: String) = "pw_hash_$userId"
    private fun syncEncKey(userId: String) = "sync_enc_$userId"

    private fun sha256(userId: String, rawPassword: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("preet_pw_v1:$userId:$rawPassword".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return "${Base64.encodeToString(iv, Base64.NO_WRAP)}:${Base64.encodeToString(ciphertext, Base64.NO_WRAP)}"
    }

    private fun decrypt(encoded: String): String? {
        val parts = encoded.split(":")
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun hasCustomPassword(context: Context, userId: String): Boolean {
        val p = prefs(context)
        return !p.getString(hashKey(userId), null).isNullOrBlank() &&
            !p.getString(syncEncKey(userId), null).isNullOrBlank()
    }

    fun matchesCustomPassword(context: Context, userId: String, candidate: String): Boolean {
        val savedHash = prefs(context).getString(hashKey(userId), null) ?: return false
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            sha256(userId, candidate).toByteArray(Charsets.UTF_8)
        )
    }

    fun setCustomPassword(
        context: Context,
        userId: String,
        currentSyncPassword: String,
        newPassword: String
    ): Boolean {
        if (currentSyncPassword.isBlank() || newPassword.length < 4) return false
        return try {
            val encSync = encrypt(currentSyncPassword)
            val newHash = sha256(userId, newPassword)
            prefs(context).edit()
                .putString(hashKey(userId), newHash)
                .putString(syncEncKey(userId), encSync)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getDecryptedSyncPassword(context: Context, userId: String): String? {
        val encoded = prefs(context).getString(syncEncKey(userId), null) ?: return null
        return decrypt(encoded)
    }

    private fun bioEnabledKey(userId: String) = "bio_enabled_$userId"
    private fun bioSyncEncKey(userId: String) = "bio_sync_enc_$userId"
    private const val LAST_STAFF_KEY = "last_staff_id"
    private const val NAKUL_MULTI_ACCOUNT_KEY = "nakul_multi_account_unlocked"

    fun getLastStaffId(context: Context): String? =
        prefs(context).getString(LAST_STAFF_KEY, null)?.takeIf { it.isNotBlank() }

    fun saveLastStaffId(context: Context, userId: String) {
        if (userId.isBlank()) return
        prefs(context).edit().putString(LAST_STAFF_KEY, userId).apply()
    }

    fun clearLastStaffId(context: Context) {
        prefs(context).edit().remove(LAST_STAFF_KEY).apply()
    }

    fun isNakulMultiAccountEnabled(context: Context): Boolean =
        prefs(context).getBoolean(NAKUL_MULTI_ACCOUNT_KEY, false)

    fun setNakulMultiAccountEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(NAKUL_MULTI_ACCOUNT_KEY, enabled).apply()
    }

    fun isFingerprintEnabled(context: Context, userId: String): Boolean {
        val p = prefs(context)
        return p.getBoolean(bioEnabledKey(userId), false) &&
            !p.getString(bioSyncEncKey(userId), null).isNullOrBlank()
    }

    fun setFingerprintEnabled(
        context: Context,
        userId: String,
        enabled: Boolean,
        currentSyncPassword: String? = null
    ): Boolean {
        val editor = prefs(context).edit()
        return if (enabled) {
            if (currentSyncPassword.isNullOrBlank()) return false
            try {
                val enc = encrypt(currentSyncPassword)
                editor.putBoolean(bioEnabledKey(userId), true)
                    .putString(bioSyncEncKey(userId), enc)
                    .apply()
                true
            } catch (_: Exception) {
                false
            }
        } else {
            editor.remove(bioEnabledKey(userId))
                .remove(bioSyncEncKey(userId))
                .apply()
            true
        }
    }

    fun getBiometricSyncPassword(context: Context, userId: String): String? {
        val encoded = prefs(context).getString(bioSyncEncKey(userId), null) ?: return null
        return decrypt(encoded)
    }

    fun clearCustomPassword(context: Context, userId: String) {
        prefs(context).edit()
            .remove(hashKey(userId))
            .remove(syncEncKey(userId))
            .apply()
    }
}
