package com.example.data

import android.content.Context
import com.example.ui.PositiveQuotes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the non-repeating shuffled deck of up to 1500 Suvichar quotes across:
 * - App Home Screen (DashboardScreen)
 * - Top Quote Banner (PreetNewsApp)
 * - Login Screen
 * - Screen-On Lock-Screen Notification Service
 * - Home Screen App Widget
 *
 * Works equally for ALL three staff accounts: સંદીપ (STAFF01), પંકજ (STAFF02), નકુલ (STAFF03).
 */
object SuvicharManager {
    private const val PREFS_NAME = "preet_suvichar_prefs"
    private const val KEY_SCREEN_ON_ENABLED = "screen_on_suvichar_enabled"
    private const val KEY_LAST_ADVANCE_MS = "last_advance_ms"

    private fun deckKey(lang: AppLanguage) = "deck_${lang.code}"
    private fun posKey(lang: AppLanguage) = "pos_${lang.code}"
    private fun lastQuoteKey(lang: AppLanguage) = "last_quote_${lang.code}"

    private val _currentQuote = MutableStateFlow("")
    val currentQuoteFlow: StateFlow<String> = _currentQuote.asStateFlow()

    @Volatile
    private var lastAdvanceEpochMs: Long = 0L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Enabled by default for all 3 staff members (નકુલ, પંકજ, સંદીપ). */
    fun isScreenOnEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_SCREEN_ON_ENABLED, true)
    }

    fun setScreenOnEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SCREEN_ON_ENABLED, enabled).apply()
    }

    fun resolveActiveLanguage(context: Context, staffIdOverride: String? = null): AppLanguage {
        val id = staffIdOverride?.takeIf { it.isNotBlank() }
            ?: PersonalPasswordStore.getLastStaffId(context)
        return if (!id.isNullOrBlank()) {
            PersonalSettingsStore.load(context, id).language
        } else {
            AppLanguage.GU
        }
    }

    fun totalQuotesCount(context: Context, lang: AppLanguage = resolveActiveLanguage(context)): Int {
        PositiveQuotes.initialize(context)
        return PositiveQuotes.forLanguage(lang, context).size
    }

    @Synchronized
    fun ensureInitialized(context: Context, lang: AppLanguage = resolveActiveLanguage(context)): String {
        PositiveQuotes.initialize(context)
        val quotes = PositiveQuotes.forLanguage(lang, context)
        if (quotes.isEmpty()) return ""
        val p = prefs(context)
        val deck = loadOrCreateDeck(p, lang, quotes.size)
        val pos = p.getInt(posKey(lang), 0).coerceIn(0, deck.lastIndex)
        val quote = quotes[deck[pos].coerceIn(0, quotes.lastIndex)]
        if (_currentQuote.value != quote) {
            _currentQuote.value = quote
        }
        return quote
    }

    @Synchronized
    fun getCurrentQuote(context: Context, lang: AppLanguage = resolveActiveLanguage(context)): String {
        return ensureInitialized(context, lang)
    }

    /**
     * Advances to the next unique quote in the shuffled deck.
     * When debounceMs > 0, rapid consecutive triggers (e.g. SCREEN_ON + USER_PRESENT)
     * return the current quote without skipping twice.
     */
    @Synchronized
    fun nextQuote(
        context: Context,
        lang: AppLanguage = resolveActiveLanguage(context),
        debounceMs: Long = 0L
    ): String {
        PositiveQuotes.initialize(context)
        val quotes = PositiveQuotes.forLanguage(lang, context)
        if (quotes.isEmpty()) return ""

        val now = System.currentTimeMillis()
        val p = prefs(context)
        val storedLastMs = p.getLong(KEY_LAST_ADVANCE_MS, 0L)
        val effectiveLastMs = maxOf(lastAdvanceEpochMs, storedLastMs)
        if (debounceMs > 0L && now - effectiveLastMs in 0L..debounceMs) {
            return ensureInitialized(context, lang)
        }

        var deck = loadOrCreateDeck(p, lang, quotes.size)
        var nextPos = p.getInt(posKey(lang), 0) + 1
        val lastQuote = p.getString(lastQuoteKey(lang), null)

        if (nextPos >= deck.size) {
            val reshuffled = (quotes.indices).toMutableList().apply { shuffle() }
            if (lastQuote != null && reshuffled.size > 1 && quotes[reshuffled[0]] == lastQuote) {
                val first = reshuffled.removeAt(0)
                reshuffled.add(first)
            }
            deck = reshuffled
            nextPos = 0
        }

        val quote = quotes[deck[nextPos].coerceIn(0, quotes.lastIndex)]
        lastAdvanceEpochMs = now
        p.edit()
            .putString(deckKey(lang), deck.joinToString(","))
            .putInt(posKey(lang), nextPos)
            .putString(lastQuoteKey(lang), quote)
            .putLong(KEY_LAST_ADVANCE_MS, now)
            .apply()

        _currentQuote.value = quote
        return quote
    }

    /** Returns the user's display quote (custom override if set, else current deck quote). */
    fun getDisplayQuote(
        context: Context,
        staffId: String? = null,
        lang: AppLanguage = resolveActiveLanguage(context, staffId)
    ): String {
        val id = staffId?.takeIf { it.isNotBlank() } ?: PersonalPasswordStore.getLastStaffId(context)
        if (!id.isNullOrBlank()) {
            val custom = PersonalSettingsStore.load(context, id).customQuote.trim()
            if (custom.isNotBlank()) return custom
        }
        return getCurrentQuote(context, lang)
    }

    private fun loadOrCreateDeck(
        p: android.content.SharedPreferences,
        lang: AppLanguage,
        size: Int
    ): List<Int> {
        val raw = p.getString(deckKey(lang), null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(',').mapNotNull { it.toIntOrNull() }
            if (parsed.size == size && parsed.all { it in 0 until size }) {
                return parsed
            }
        }
        val fresh = (0 until size).toMutableList().apply { shuffle() }
        p.edit()
            .putString(deckKey(lang), fresh.joinToString(","))
            .putInt(posKey(lang), 0)
            .apply()
        return fresh
    }
}
