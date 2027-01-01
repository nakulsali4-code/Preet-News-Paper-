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

enum class AppThemeMode(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    LIGHT("LIGHT", "સફેદ (Light)", "Light", "लाइट"),
    SOFT_CREAM("SOFT_CREAM", "હળવો ક્રીમ", "Warm Paper", "हल्का क्रीम"),
    DARK("DARK", "ડાર્ક મોડ", "Dark", "डार्क मोड");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LIGHT
    }
}

enum class AppAccentTheme(
    val id: String,
    val colorLong: Long,
    val labelGu: String,
    val labelEn: String,
    val labelHi: String
) {
    ROYAL_NAVY("ROYAL_NAVY", 0xFF0F4C81L, "રોયલ વાદળી", "Royal Blue", "रॉयल नीला"),
    EMERALD("EMERALD", 0xFF15803DL, "લીલો", "Emerald", "हरा"),
    CRIMSON("CRIMSON", 0xFFDC2626L, "લાલ", "Crimson", "लाल"),
    PURPLE("PURPLE", 0xFF7C3AEDL, "જાંબલી", "Purple", "बैंगनी"),
    SUNSET("SUNSET", 0xFFEA580CL, "નારંગી", "Orange", "नारंगी"),
    TEAL("TEAL", 0xFF0F766EL, "ટીલ", "Teal", "टील"),
    ROSE("ROSE", 0xFFBE185DL, "ગુલાબી", "Rose Pink", "गुलाबी"),
    GOLD("GOLD", 0xFFB45309L, "ગોલ્ડન", "Golden", "सुनहरा"),
    INDIGO("INDIGO", 0xFF4338CAL, "ઇન્ડિગો", "Indigo", "इंडिगो"),
    CUSTOM("CUSTOM", 0xFF0F4C81L, "પોતાનો રંગ", "Custom", "अपना रंग");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): AppAccentTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROYAL_NAVY

        val CUSTOM_SWATCHES: List<Long> = listOf(
            0xFF0F4C81L, 0xFF1D4ED8L, 0xFF0284C7L, 0xFF0891B2L, 0xFF0F766EL, 0xFF059669L,
            0xFF15803DL, 0xFF65A30DL, 0xFFCA8A04L, 0xFFB45309L, 0xFFEA580CL, 0xFFDC2626L,
            0xFFBE123CL, 0xFFBE185DL, 0xFF9333EAL, 0xFF7C3AEDL, 0xFF4338CAL, 0xFF334155L
        )
    }
}

enum class HeaderStyle(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    RAINBOW("RAINBOW", "મેઘધનુષ્ય", "Rainbow", "इंद्रधनुष"),
    THEME_COLOR("THEME_COLOR", "થીમ રંગ", "Theme Color", "थीम रंग"),
    DARK_GLASS("DARK_GLASS", "ડાર્ક ક્લાસિક", "Dark Classic", "डार्क क्लासिक"),
    GOLD_ROYAL("GOLD_ROYAL", "રોયલ ગોલ્ડ", "Royal Gold", "रॉयल गोल्ड"),
    EMERALD_WAVE("EMERALD_WAVE", "લીલી લહેર", "Emerald Wave", "हरी लहर"),
    SUNSET_GLOW("SUNSET_GLOW", "સાંજનો રંગ", "Sunset Glow", "शाम की चमक");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): HeaderStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: RAINBOW
    }
}

enum class BottomBarStyle(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    CLEAN_WHITE("CLEAN_WHITE", "સફેદ", "Clean", "सफेद"),
    SOFT_TINT("SOFT_TINT", "હળવો રંગ", "Soft Tint", "हल्का रंग"),
    MATCH_THEME("MATCH_THEME", "થીમ રંગ", "Accent Bar", "थीम बार"),
    DARK_BAR("DARK_BAR", "ડાર્ક બાર", "Dark Bar", "डार्क बार");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): BottomBarStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLEAN_WHITE
    }
}

enum class CardCornerStyle(
    val id: String,
    val radiusDp: Int,
    val labelGu: String,
    val labelEn: String,
    val labelHi: String
) {
    SHARP("SHARP", 8, "તીક્ષ્ણ", "Crisp", "शार्प"),
    ROUNDED("ROUNDED", 16, "ગોળ", "Rounded", "गोल"),
    PILL("PILL", 24, "ખૂબ ગોળ", "Soft Pill", "ज्यादा गोल");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): CardCornerStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROUNDED
    }
}

enum class CardElevationLevel(
    val id: String,
    val elevationDp: Int,
    val labelGu: String,
    val labelEn: String,
    val labelHi: String
) {
    FLAT("FLAT", 0, "સપાટ", "Flat", "सपाट"),
    SOFT("SOFT", 2, "હળવું", "Soft", "हल्का"),
    ELEVATED("ELEVATED", 6, "ઊંડું", "Elevated", "गहरा");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): CardElevationLevel =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SOFT
    }
}

enum class StartScreenTab(val id: String, val labelGu: String, val labelEn: String, val labelHi: String) {
    DASHBOARD("DASHBOARD", "ડેશબોર્ડ", "Dashboard", "डैशबोर्ड"),
    ENTRY("ENTRY", "એન્ટ્રી", "Entry", "एंट्री"),
    DIRECTORY("DIRECTORY", "બિલ્ડિંગ", "Directory", "बिल्डिंग"),
    BILLING("BILLING", "બિલ/લેજર", "Bills", "बिल/लेजर");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> labelGu
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
    }

    companion object {
        fun fromId(id: String?): StartScreenTab =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DASHBOARD
    }
}

enum class DateDisplayFormat(val id: String, val example: String, val labelGu: String) {
    DD_MM_YYYY("DD_MM_YYYY", "31/12/2026", "દિવસ/મહિનો/વર્ષ"),
    DD_MMM("DD_MMM", "31 Dec", "ટૂંકી તારીખ"),
    YYYY_MM_DD("YYYY_MM_DD", "2026-12-31", "વર્ષ-મહિનો-દિવસ");

    fun format(iso: String): String {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return iso
        val (y, m, d) = parts
        return when (this) {
            DD_MM_YYYY -> "$d/$m/$y"
            DD_MMM -> {
                val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                val mName = names.getOrNull((m.toIntOrNull() ?: 1) - 1) ?: m
                "$d $mName"
            }
            YYYY_MM_DD -> iso
        }
    }

    companion object {
        fun fromId(id: String?): DateDisplayFormat =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DD_MM_YYYY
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
    SUNSET("SUNSET", "નારંગી", "Sunset Orange", "नारंगी"),
    BERRY("BERRY", "ગુલાબી", "Berry Pink", "गुलाबी"),
    TEAL("TEAL", "ટીલ", "Teal", "टील");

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
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentTheme: AppAccentTheme = AppAccentTheme.ROYAL_NAVY,
    val customPrimaryHex: Long = 0xFF0F4C81L,
    val headerStyle: HeaderStyle = HeaderStyle.RAINBOW,
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.CLEAN_WHITE,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.SUNRISE,
    val customWallpaperPath: String = "",
    val applyWallpaperInApp: Boolean = false,
    val wallpaperAlpha: Float = 0.24f,
    val showQuoteBanner: Boolean = true,
    val bannerTheme: BannerTheme = BannerTheme.ELECTRIC_YELLOW,
    val showQuoteStars: Boolean = true,
    val animateQuoteBanner: Boolean = true,
    val customQuote: String = "",
    val fontScale: FontScaleOption = FontScaleOption.NORMAL,
    val customFontScale: Float = 1.0f,
    val boldTextMode: Boolean = false,
    val compactSpacing: Boolean = false,
    val cardCornerStyle: CardCornerStyle = CardCornerStyle.ROUNDED,
    val cardElevationLevel: CardElevationLevel = CardElevationLevel.SOFT,
    val showNavLabels: Boolean = true,
    val showHeaderLogo: Boolean = true,
    val showHeaderTabBadge: Boolean = true,
    val showHeaderLineBadge: Boolean = true,
    val hapticOnTap: Boolean = true,
    val startScreenTab: StartScreenTab = StartScreenTab.DASHBOARD,
    val dateDisplayFormat: DateDisplayFormat = DateDisplayFormat.DD_MM_YYYY,
    val showPositiveOnLogin: Boolean = true
) {
    fun effectiveAccentHex(): Long =
        if (accentTheme == AppAccentTheme.CUSTOM) customPrimaryHex else accentTheme.colorLong

    fun effectiveFontScale(): Float = customFontScale.coerceIn(0.85f, 1.25f)
}

/**
 * Strictly device-local, per-staff settings store.
 * Every staff member (Sandip, Pankaj, Nakul) can customize their ENTIRE app look & details
 * independently — changes NEVER overwrite or sync to other staff accounts.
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
        val legacyFontOpt = FontScaleOption.fromId(prefs.getString(key(userId, "font_scale"), null))
        val savedCustomFont = prefs.getFloat(key(userId, "custom_font_scale"), legacyFontOpt.factor)

        return UserSettings(
            language = AppLanguage.fromCode(prefs.getString(key(userId, "language"), null)),
            themeMode = AppThemeMode.fromId(prefs.getString(key(userId, "theme_mode"), null)),
            accentTheme = AppAccentTheme.fromId(prefs.getString(key(userId, "accent_theme"), null)),
            customPrimaryHex = prefs.getLong(key(userId, "custom_primary_hex"), 0xFF0F4C81L),
            headerStyle = HeaderStyle.fromId(prefs.getString(key(userId, "header_style"), null)),
            bottomBarStyle = BottomBarStyle.fromId(prefs.getString(key(userId, "bottom_bar_style"), null)),
            wallpaperPreset = effectivePreset,
            customWallpaperPath = validPath,
            applyWallpaperInApp = prefs.getBoolean(key(userId, "apply_wallpaper_in_app"), false),
            wallpaperAlpha = prefs.getFloat(key(userId, "wallpaper_alpha"), 0.24f).coerceIn(0.05f, 0.60f),
            showQuoteBanner = prefs.getBoolean(key(userId, "show_quote_banner"), true),
            bannerTheme = BannerTheme.fromId(prefs.getString(key(userId, "banner_theme"), null)),
            showQuoteStars = prefs.getBoolean(key(userId, "show_quote_stars"), true),
            animateQuoteBanner = prefs.getBoolean(key(userId, "animate_quote_banner"), true),
            customQuote = prefs.getString(key(userId, "custom_quote"), "").orEmpty(),
            fontScale = legacyFontOpt,
            customFontScale = savedCustomFont.coerceIn(0.85f, 1.25f),
            boldTextMode = prefs.getBoolean(key(userId, "bold_text_mode"), false),
            compactSpacing = prefs.getBoolean(key(userId, "compact_spacing"), false),
            cardCornerStyle = CardCornerStyle.fromId(prefs.getString(key(userId, "card_corner_style"), null)),
            cardElevationLevel = CardElevationLevel.fromId(prefs.getString(key(userId, "card_elevation_level"), null)),
            showNavLabels = prefs.getBoolean(key(userId, "show_nav_labels"), true),
            showHeaderLogo = prefs.getBoolean(key(userId, "show_header_logo"), true),
            showHeaderTabBadge = prefs.getBoolean(key(userId, "show_header_tab_badge"), true),
            showHeaderLineBadge = prefs.getBoolean(key(userId, "show_header_line_badge"), true),
            hapticOnTap = prefs.getBoolean(key(userId, "haptic_on_tap"), true),
            startScreenTab = StartScreenTab.fromId(prefs.getString(key(userId, "start_screen_tab"), null)),
            dateDisplayFormat = DateDisplayFormat.fromId(prefs.getString(key(userId, "date_display_format"), null)),
            showPositiveOnLogin = prefs.getBoolean(key(userId, "show_quote_login"), true)
        )
    }

    fun save(context: Context, userId: String, settings: UserSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(key(userId, "language"), settings.language.code)
            .putString(key(userId, "theme_mode"), settings.themeMode.id)
            .putString(key(userId, "accent_theme"), settings.accentTheme.id)
            .putLong(key(userId, "custom_primary_hex"), settings.customPrimaryHex)
            .putString(key(userId, "header_style"), settings.headerStyle.id)
            .putString(key(userId, "bottom_bar_style"), settings.bottomBarStyle.id)
            .putString(key(userId, "wallpaper_preset"), settings.wallpaperPreset.id)
            .putString(key(userId, "custom_wallpaper_path"), settings.customWallpaperPath)
            .putBoolean(key(userId, "apply_wallpaper_in_app"), settings.applyWallpaperInApp)
            .putFloat(key(userId, "wallpaper_alpha"), settings.wallpaperAlpha.coerceIn(0.05f, 0.60f))
            .putBoolean(key(userId, "show_quote_banner"), settings.showQuoteBanner)
            .putString(key(userId, "banner_theme"), settings.bannerTheme.id)
            .putBoolean(key(userId, "show_quote_stars"), settings.showQuoteStars)
            .putBoolean(key(userId, "animate_quote_banner"), settings.animateQuoteBanner)
            .putString(key(userId, "custom_quote"), settings.customQuote.trim())
            .putString(key(userId, "font_scale"), settings.fontScale.id)
            .putFloat(key(userId, "custom_font_scale"), settings.customFontScale.coerceIn(0.85f, 1.25f))
            .putBoolean(key(userId, "bold_text_mode"), settings.boldTextMode)
            .putBoolean(key(userId, "compact_spacing"), settings.compactSpacing)
            .putString(key(userId, "card_corner_style"), settings.cardCornerStyle.id)
            .putString(key(userId, "card_elevation_level"), settings.cardElevationLevel.id)
            .putBoolean(key(userId, "show_nav_labels"), settings.showNavLabels)
            .putBoolean(key(userId, "show_header_logo"), settings.showHeaderLogo)
            .putBoolean(key(userId, "show_header_tab_badge"), settings.showHeaderTabBadge)
            .putBoolean(key(userId, "show_header_line_badge"), settings.showHeaderLineBadge)
            .putBoolean(key(userId, "haptic_on_tap"), settings.hapticOnTap)
            .putString(key(userId, "start_screen_tab"), settings.startScreenTab.id)
            .putString(key(userId, "date_display_format"), settings.dateDisplayFormat.id)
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
