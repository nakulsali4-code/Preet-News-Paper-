package com.example.ui

import android.content.Context
import com.example.data.AppLanguage
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

object PositiveQuotes {
    private val cache = ConcurrentHashMap<AppLanguage, List<String>>()

    private val fallbackGu = listOf(
        "દરેક નવી સવાર નવી સફળતા અને ખુશીઓ લઈને આવે છે! 🌅",
        "મહેનત અને પ્રામાણિકતા ક્યારેય વ્યર્થ નથી જતી. ✨",
        "આજનો દિવસ તમારા માટે શ્રેષ્ઠ અને શુભ રહે! 🙏",
        "નાની શરૂઆતથી જ મોટી સફળતા મળે છે. આગળ વધતા રહો! 🚀",
        "સકારાત્મક વિચાર એ સફળ દિવસની સાચી ચાવી છે. ☀️"
    )

    private val fallbackEn = listOf(
        "Every new morning brings fresh success and happiness! 🌅",
        "Hard work and honesty never go unrewarded. ✨",
        "May today be your brightest and most productive day! 🙏",
        "Big success starts with small consistent steps. Keep going! 🚀",
        "Positive thinking is the true key to a great day. ☀️"
    )

    private val fallbackHi = listOf(
        "हर नई सुबह नई सफलता और खुशियाँ लेकर आती है! 🌅",
        "मेहनत और ईमानदारी कभी व्यर्थ नहीं जाती। ✨",
        "आज का दिन आपके लिए सबसे अच्छा और शुभ हो! 🙏",
        "छोटी शुरुआत से ही बड़ी सफलता मिलती है। आगे बढ़ते रहें! 🚀",
        "सकारात्मक सोच ही सफल दिन की असली चाबी है। ☀️"
    )

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun forLanguage(lang: AppLanguage, context: Context? = null): List<String> {
        val ctx = context?.applicationContext ?: appContext
        cache[lang]?.let { if (it.isNotEmpty()) return it }
        if (ctx != null) {
            val loaded = loadFromAssets(ctx, assetFileName(lang))
            if (loaded.isNotEmpty()) {
                cache[lang] = loaded
                return loaded
            }
        }
        return when (lang) {
            AppLanguage.GU -> fallbackGu
            AppLanguage.EN -> fallbackEn
            AppLanguage.HI -> fallbackHi
        }
    }

    private fun assetFileName(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> "suvichar_gu.txt"
        AppLanguage.EN -> "suvichar_en.txt"
        AppLanguage.HI -> "suvichar_hi.txt"
    }

    private fun loadFromAssets(context: Context, fileName: String): List<String> {
        return try {
            context.assets.open(fileName).use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toList()
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
