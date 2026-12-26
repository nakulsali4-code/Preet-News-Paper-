package com.example.data

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest

data class CachedSnapshot(val version: Int, val db: AppDatabase)

class LocalCache(context: Context) {
    private val prefs = context.getSharedPreferences("preet_news_paper_cache", Context.MODE_PRIVATE)

    fun save(userId: String, version: Int, db: AppDatabase) {
        try {
            val wrapper = JSONObject().apply {
                put("v", version)
                put("data", DbJsonCodec.toJson(db))
            }
            prefs.edit().putString("cache_$userId", wrapper.toString()).apply()
        } catch (_: Exception) {
        }
    }

    fun load(userId: String): CachedSnapshot? {
        return try {
            val raw = prefs.getString("cache_$userId", null) ?: return null
            val wrapper = JSONObject(raw)
            val dataObj = wrapper.optJSONObject("data") ?: return null
            CachedSnapshot(
                version = wrapper.optInt("v", 0),
                db = DbJsonCodec.fromJson(dataObj)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun hashCredential(userId: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("preet_v32:$userId:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun saveVerifiedSessionHash(userId: String, password: String) {
        prefs.edit().putString("auth_hash_$userId", hashCredential(userId, password)).apply()
    }

    fun matchesVerifiedSessionHash(userId: String, password: String): Boolean {
        val saved = prefs.getString("auth_hash_$userId", null) ?: return false
        return MessageDigest.isEqual(
            saved.toByteArray(Charsets.UTF_8),
            hashCredential(userId, password).toByteArray(Charsets.UTF_8)
        )
    }

    fun clear(userId: String) {
        prefs.edit()
            .remove("cache_$userId")
            .remove("auth_hash_$userId")
            .apply()
    }
}
