package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class WhatsAppTargetType(val id: String) {
    ASK("ASK"),
    NUMBER("NUMBER"),
    GROUP("GROUP");

    companion object {
        fun fromId(raw: String?): WhatsAppTargetType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ASK
    }
}

data class WhatsAppTargetConfig(
    val type: WhatsAppTargetType = WhatsAppTargetType.ASK,
    val phoneDigits: String = "",
    val groupLink: String = "",
    val label: String = ""
) {
    fun summaryGu(): String = when (type) {
        WhatsAppTargetType.NUMBER -> {
            if (phoneDigits.isBlank()) "નંબર સેટ કરો"
            else listOfNotNull(label.takeIf { it.isNotBlank() }, "+$phoneDigits").joinToString(" · ")
        }
        WhatsAppTargetType.GROUP -> {
            if (groupLink.isBlank()) "ગ્રુપ લિંક સેટ કરો"
            else label.ifBlank { "WhatsApp ગ્રુપ" }
        }
        WhatsAppTargetType.ASK -> "દર વખતે પસંદ કરો"
    }
}

/**
 * Stores user-selected WhatsApp target (specific phone number OR WhatsApp group invite link)
 * on device so every WhatsApp send button routes to the chosen destination.
 */
object WhatsAppTargetStore {
    private const val PREFS_NAME = "preet_whatsapp_target_prefs"
    private const val KEY_TYPE = "target_type"
    private const val KEY_PHONE = "target_phone"
    private const val KEY_GROUP_LINK = "target_group_link"
    private const val KEY_LABEL = "target_label"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun normalizePhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits" // Default India country code
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun isValidGroupLink(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.startsWith("https://chat.whatsapp.com/", ignoreCase = true) &&
            trimmed.length > "https://chat.whatsapp.com/".length
    }

    fun load(context: Context): WhatsAppTargetConfig {
        val p = prefs(context)
        return WhatsAppTargetConfig(
            type = WhatsAppTargetType.fromId(p.getString(KEY_TYPE, null)),
            phoneDigits = p.getString(KEY_PHONE, "").orEmpty(),
            groupLink = p.getString(KEY_GROUP_LINK, "").orEmpty(),
            label = p.getString(KEY_LABEL, "").orEmpty()
        )
    }

    fun save(context: Context, config: WhatsAppTargetConfig) {
        val cleanPhone = normalizePhoneDigits(config.phoneDigits)
        val cleanGroup = config.groupLink.trim()
        prefs(context).edit()
            .putString(KEY_TYPE, config.type.id)
            .putString(KEY_PHONE, cleanPhone)
            .putString(KEY_GROUP_LINK, cleanGroup)
            .putString(KEY_LABEL, config.label.trim())
            .apply()
    }
}

/**
 * Local fallback mirror for 3-second drag-and-drop custom ordering so saved positions
 * always survive app restarts even if remote Google Sheets drops extra JSON fields.
 */
object CustomOrderStore {
    private const val PREFS_NAME = "preet_custom_order_prefs"
    private const val KEY_PLACE_ORDER = "custom_place_order_json"
    private const val KEY_HOUSE_ORDER = "custom_house_order_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun savePlaceOrder(context: Context, order: List<String>) {
        val arr = JSONArray()
        order.distinct().forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_PLACE_ORDER, arr.toString()).apply()
    }

    fun loadPlaceOrder(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_PLACE_ORDER, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHouseOrder(context: Context, map: Map<String, List<String>>) {
        val obj = JSONObject()
        map.forEach { (bid, list) ->
            val arr = JSONArray()
            list.distinct().forEach { arr.put(it) }
            obj.put(bid, arr)
        }
        prefs(context).edit().putString(KEY_HOUSE_ORDER, obj.toString()).apply()
    }

    fun loadHouseOrder(context: Context): Map<String, List<String>> {
        val raw = prefs(context).getString(KEY_HOUSE_ORDER, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, List<String>>()
            obj.keys().forEach { k ->
                val arr = obj.optJSONArray(k) ?: return@forEach
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }
                if (list.isNotEmpty()) out[k] = list
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun mergeInto(context: Context, db: AppDatabase): AppDatabase {
        val localPlaces = loadPlaceOrder(context)
        val localHouses = loadHouseOrder(context)
        val mergedPlaces = if (db.customPlaceOrder.isNotEmpty()) db.customPlaceOrder else localPlaces
        val mergedHouses = if (db.customHouseOrder.isNotEmpty()) {
            localHouses + db.customHouseOrder
        } else {
            localHouses
        }
        return if (mergedPlaces == db.customPlaceOrder && mergedHouses == db.customHouseOrder) {
            db
        } else {
            db.copy(customPlaceOrder = mergedPlaces, customHouseOrder = mergedHouses)
        }
    }
}
