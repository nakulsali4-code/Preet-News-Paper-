package com.example.data

import android.content.Context
import org.json.JSONObject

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

    fun clear(userId: String) {
        prefs.edit().remove("cache_$userId").apply()
    }
}
