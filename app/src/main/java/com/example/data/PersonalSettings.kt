package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class AppLanguage(val code: String, val nativeName: String) {
    GU("GU", "ગુજરાતી"),
    EN("EN", "English"),
    HI("HI", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GU
    }
}

enum class WallpaperPreset(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    SUNRISE("SUNRISE", "સવારનો સૂર્યોદય", "Morning Sunrise", "सुबह का सूर्योदय"),
    ROYAL_BLUE("ROYAL_BLUE", "રોયલ બ્લુ", "Royal Blue", "रॉयल ब्लू"),
    SUNSET_GOLD("SUNSET_GOLD", "સોનેરી સાંજ", "Sunset Gold", "सुनहरी शाम"),
    EMERALD_MINT("EMERALD_MINT", "લીલું મિન્ટ", "Emerald Mint", "हरा मिंट"),
    DARK_SLATE("DARK_SLATE", "ડાર્ક નાઇટ", "Dark Night", "डार्क नाइट"),
    CUSTOM("CUSTOM", "મારો ફોટો", "My Photo", "मेरी फोटो");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): WallpaperPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SUNRISE
    }
}

enum class BannerTheme(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    ELECTRIC_YELLOW("YELLOW", "ચમકતો પીળો", "Electric Yellow", "चमकदार पीला"),
    RAINBOW("RAINBOW", "મેઘધનુષ્ય", "Rainbow", "इंद्रधनुष"),
    EMERALD("EMERALD", "લીલો", "Emerald", "हरा"),
    ROYAL_NAVY("NAVY", "વાદળી", "Royal Blue", "नीला"),
    SUNSET("SUNSET", "નારંગી", "Sunset Orange", "नारंगी");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): BannerTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ELECTRIC_YELLOW
    }
}

enum class FontScaleOption(val id: String, val factor: Float, val labelGu: String, val labelEn: String, val labelHi: String) {
    SMALL("SMALL", 0.90f, "નાના", "Small", "छोटे"),
    NORMAL("NORMAL", 1.00f, "સામાન્ય", "Normal", "सामान्य"),
    LARGE("LARGE", 1.12f, "મોટા", "Large", "बड़े");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): FontScaleOption =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.GU,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.SUNRISE,
    val customWallpaperPath: String = "",
    val applyWallpaperInApp: Boolean = false,
    val showQuoteBanner: Boolean = true,
    val bannerTheme: BannerTheme = BannerTheme.ELECTRIC_YELLOW,
    val customQuote: String = "",
    val fontScale: FontScaleOption = FontScaleOption.NORMAL,
    val showPositiveOnLogin: Boolean = true
)

/**
 * Strictly device-local, per-staff settings store.
 * Changes made by one staff member NEVER overwrite or sync to other staff accounts.
 */
object PersonalSettingsStore {
    private const val PREFS_NAME = "preet_personal_settings_v1"

    private fun safeId(userId: String): String =
        userId.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_").ifBlank { "DEFAULT" }

    private fun key(userId: String, name: String) = "${safeId(userId)}_$name"

    fun load(context: Context, userId: String): UserSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawPath = prefs.getString(key(userId, "custom_wallpaper_path"), "").orEmpty()
        val validPath = if (rawPath.isNotBlank() && File(rawPath).exists()) rawPath else ""
        val preset = WallpaperPreset.fromId(prefs.getString(key(userId, "wallpaper_preset"), null))
        val effectivePreset = if (preset == WallpaperPreset.CUSTOM && validPath.isBlank()) {
            WallpaperPreset.SUNRISE
        } else preset

        return UserSettings(
            language = AppLanguage.fromCode(prefs.getString(key(userId, "language"), null)),
            wallpaperPreset = effectivePreset,
            customWallpaperPath = validPath,
            applyWallpaperInApp = prefs.getBoolean(key(userId, "apply_wallpaper_in_app"), false),
            showQuoteBanner = prefs.getBoolean(key(userId, "show_quote_banner"), true),
            bannerTheme = BannerTheme.fromId(prefs.getString(key(userId, "banner_theme"), null)),
            customQuote = prefs.getString(key(userId, "custom_quote"), "").orEmpty(),
            fontScale = FontScaleOption.fromId(prefs.getString(key(userId, "font_scale"), null)),
            showPositiveOnLogin = prefs.getBoolean(key(userId, "show_quote_login"), true)
        )
    }

    fun save(context: Context, userId: String, settings: UserSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(key(userId, "language"), settings.language.code)
            .putString(key(userId, "wallpaper_preset"), settings.wallpaperPreset.id)
            .putString(key(userId, "custom_wallpaper_path"), settings.customWallpaperPath)
            .putBoolean(key(userId, "apply_wallpaper_in_app"), settings.applyWallpaperInApp)
            .putBoolean(key(userId, "show_quote_banner"), settings.showQuoteBanner)
            .putString(key(userId, "banner_theme"), settings.bannerTheme.id)
            .putString(key(userId, "custom_quote"), settings.customQuote.trim())
            .putString(key(userId, "font_scale"), settings.fontScale.id)
            .putBoolean(key(userId, "show_quote_login"), settings.showPositiveOnLogin)
            .apply()
    }

    fun reset(context: Context, userId: String): UserSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "${safeId(userId)}_"
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
        runCatching { customWallpaperFile(context, userId).delete() }
        return UserSettings()
    }

    fun customWallpaperFile(context: Context, userId: String): File {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        return File(dir, "wp_${safeId(userId)}.jpg")
    }

    /**
     * Copies a photo picked via the zero-permission Android Photo Picker into
     * app-internal storage scoped strictly to this staff ID so it persists across restarts.
     */
    suspend fun importCustomWallpaper(
        context: Context,
        userId: String,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        try {
            val dest = customWallpaperFile(context, userId)
            val tmp = File(dest.parentFile, "${dest.name}.tmp")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (tmp.length() == 0L) {
                tmp.delete()
                return@withContext null
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
