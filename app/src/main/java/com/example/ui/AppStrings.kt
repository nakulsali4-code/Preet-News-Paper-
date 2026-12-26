package com.example.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage
import com.example.data.UserSettings

val LocalAppSettings = staticCompositionLocalOf { UserSettings() }

object AppStrings {
    fun tabLabel(tab: AppTab, lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> tab.label
        AppLanguage.EN -> when (tab) {
            AppTab.DASHBOARD -> "Dashboard"
            AppTab.ENTRY -> "Entry"
            AppTab.DIRECTORY -> "Buildings"
            AppTab.BILLING -> "Bills"
            AppTab.RATES -> "Rates"
            AppTab.REPORTS -> "Reports"
            AppTab.NOTES -> "Notes"
        }
        AppLanguage.HI -> when (tab) {
            AppTab.DASHBOARD -> "डैशबोर्ड"
            AppTab.ENTRY -> "एंट्री"
            AppTab.DIRECTORY -> "बिल्डिंग"
            AppTab.BILLING -> "बिल/लेजर"
            AppTab.RATES -> "दर"
            AppTab.REPORTS -> "रिपोर्ट"
            AppTab.NOTES -> "नोट्स"
        }
    }

    fun lineBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "લાઇન"
        AppLanguage.EN -> "Line"
        AppLanguage.HI -> "लाइन"
    }

    fun notesBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "નોંધ"
        AppLanguage.EN -> "Notes"
        AppLanguage.HI -> "नोट्स"
    }

    fun updateBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "અપડેટ"
        AppLanguage.EN -> "Update"
        AppLanguage.HI -> "अपडेट"
    }

    fun logoutBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "બહાર"
        AppLanguage.EN -> "Logout"
        AppLanguage.HI -> "बाहर"
    }

    fun settingsTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "મારા અંગત સેટિંગ"
        AppLanguage.EN -> "My Personal Settings"
        AppLanguage.HI -> "मेरी निजी सेटिंग्स"
    }

    fun settingsOnlyMineNote(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "અહીં કરેલા ફેરફાર ફક્ત તમારી જ એપમાં દેખાશે — બીજા સ્ટાફમાં બદલાશે નહીં."
        AppLanguage.EN -> "Changes here apply only to your personal app — other staff are unaffected."
        AppLanguage.HI -> "यहाँ किए गए बदलाव केवल आपके ऐप में ही दिखेंगे — बाकी स्टाफ में नहीं।"
    }

    fun back(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "પાછા"
        AppLanguage.EN -> "Back"
        AppLanguage.HI -> "वापस"
    }

    fun languageHeading(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "ભાષા પસંદ કરો"
        AppLanguage.EN -> "Choose Language"
        AppLanguage.HI -> "भाषा चुनें"
    }

    fun wallpaperHeading(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "વોલપેપર (પૃષ્ઠભૂમિ)"
        AppLanguage.EN -> "Wallpaper"
        AppLanguage.HI -> "वॉलपेपर"
    }

    fun pickGalleryPhoto(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "ગેલેરીમાંથી ફોટો પસંદ કરો"
        AppLanguage.EN -> "Pick Photo from Gallery"
        AppLanguage.HI -> "गैलरी से फोटो चुनें"
    }

    fun applyInAppLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "આખી એપમાં હળવું વોલપેપર બતાવો"
        AppLanguage.EN -> "Show subtle wallpaper inside app screens"
        AppLanguage.HI -> "पूरे ऐप में हल्का वॉलपेपर दिखाएँ"
    }

    fun quoteHeading(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "પોઝિટિવ વાક્ય અને રંગ"
        AppLanguage.EN -> "Positive Quote & Banner Color"
        AppLanguage.HI -> "सकारात्मक वाक्य और रंग"
    }

    fun showBannerLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "ઉપર પોઝિટિવ વાક્યની પટ્ટી બતાવો"
        AppLanguage.EN -> "Show quote banner on every screen"
        AppLanguage.HI -> "ऊपर सकारात्मक वाक्य की पट्टी दिखाएँ"
    }

    fun showLoginQuoteLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "લોગિન સ્ક્રીન પર પોઝિટિવ વાક્ય બતાવો"
        AppLanguage.EN -> "Show quote on login screen"
        AppLanguage.HI -> "लॉगिन स्क्रीन पर वाक्य दिखाएँ"
    }

    fun customQuoteLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "તમારું મનપસંદ વાક્ય (ખાલી રાખો તો આપોઆપ બદલાશે)"
        AppLanguage.EN -> "Custom quote (leave blank for automatic quotes)"
        AppLanguage.HI -> "अपना पसंदीदा वाक्य (खाली रखें तो अपने आप बदलेगा)"
    }

    fun saveQuoteBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "વાક્ય સેવ કરો"
        AppLanguage.EN -> "Save Quote"
        AppLanguage.HI -> "वाक्य सेव करें"
    }

    fun fontSizeHeading(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "અક્ષરની સાઇઝ"
        AppLanguage.EN -> "Text Size"
        AppLanguage.HI -> "अक्षर का आकार"
    }

    fun appActionsHeading(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "એપ અને ડેટા"
        AppLanguage.EN -> "App & Data"
        AppLanguage.HI -> "ऐप और डेटा"
    }

    fun checkUpdateBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "એપ અપડેટ ચેક કરો"
        AppLanguage.EN -> "Check for App Update"
        AppLanguage.HI -> "ऐप अपडेट चेक करें"
    }

    fun syncDataBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "લાઇવ ડેટા સિંક કરો"
        AppLanguage.EN -> "Sync Live Data"
        AppLanguage.HI -> "लाइव डेटा सिंक करें"
    }

    fun resetSettingsBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "મારા સેટિંગ ડિફોલ્ટ કરો"
        AppLanguage.EN -> "Reset My Settings"
        AppLanguage.HI -> "मेरी सेटिंग्स रीसेट करें"
    }

    fun savedToast(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "તમારા અંગત સેટિંગ સેવ થઈ ગયા ✅"
        AppLanguage.EN -> "Personal settings saved ✅"
        AppLanguage.HI -> "आपकी निजी सेटिंग्स सेव हो गईं ✅"
    }

    fun welcomeSubtitle(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "પ્રીત ન્યૂઝ પેપરમાં આપનું સ્વાગત છે"
        AppLanguage.EN -> "Welcome to Preet News Paper"
        AppLanguage.HI -> "प्रीत न्यूज़ पेपर में आपका स्वागत है"
    }

    fun selectStaffLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "સ્ટાફ પસંદ કરો"
        AppLanguage.EN -> "Select Staff"
        AppLanguage.HI -> "स्टाफ चुनें"
    }

    fun passwordLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "પાસવર્ડ"
        AppLanguage.EN -> "Password"
        AppLanguage.HI -> "पासवर्ड"
    }

    fun openBtn(lang: AppLanguage) = when (lang) {
        AppLanguage.GU -> "ખોલો"
        AppLanguage.EN -> "Open"
        AppLanguage.HI -> "खोलें"
    }

    fun quotes(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.GU -> listOf(
            "દરેક નવી સવાર નવી સફળતા અને ખુશીઓ લઈને આવે છે! 🌅",
            "મહેનત અને પ્રામાણિકતા ક્યારેય વ્યર્થ નથી જતી. ✨",
            "આજનો દિવસ તમારા માટે શ્રેષ્ઠ અને શુભ રહે! 🙏",
            "નાની શરૂઆતથી જ મોટી સફળતા મળે છે. આગળ વધતા રહો! 🚀",
            "સકારાત્મક વિચાર એ સફળ દિવસની સાચી ચાવી છે. ☀️",
            "સમયસરનું કામ અને મીઠી વાણી હંમેશા જીત અપાવે છે. 🌿",
            "વિશ્વાસ રાખો, આજે કંઈક સુંદર બનવાનું છે! 💫",
            "દરેક સવારે એક નવી તક તમારી રાહ જુએ છે. 🌻"
        )
        AppLanguage.EN -> listOf(
            "Every new morning brings fresh success and happiness! 🌅",
            "Hard work and honesty never go unrewarded. ✨",
            "May today be your brightest and most productive day! 🙏",
            "Big success starts with small consistent steps. Keep going! 🚀",
            "Positive thinking is the true key to a great day. ☀️",
            "Timely work and kind words always win hearts. 🌿",
            "Believe it — something wonderful is happening today! 💫",
            "Every sunrise brings a brand-new opportunity. 🌻"
        )
        AppLanguage.HI -> listOf(
            "हर नई सुबह नई सफलता और खुशियाँ लेकर आती है! 🌅",
            "मेहनत और ईमानदारी कभी व्यर्थ नहीं जाती। ✨",
            "आज का दिन आपके लिए सबसे अच्छा और शुभ हो! 🙏",
            "छोटी शुरुआत से ही बड़ी सफलता मिलती है। आगे बढ़ते रहें! 🚀",
            "सकारात्मक सोच ही सफल दिन की असली चाबी है। ☀️",
            "समय पर काम और मीठी वाणी हमेशा जीत दिलाती है। 🌿",
            "विश्वास रखो, आज कुछ अच्छा होने वाला है! 💫",
            "हर सुबह एक नया अवसर आपका इंतज़ार करता है। 🌻"
        )
    }
}
