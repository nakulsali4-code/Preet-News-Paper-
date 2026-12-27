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
            "દરેક સવારે એક નવી તક તમારી રાહ જુએ છે. 🌻",
            "જે વ્યક્તિ સવાર જીતે છે, તે આખો દિવસ જીતે છે! 🏆",
            "ધીરજ અને સતત પ્રયાસથી અશક્ય પણ શક્ય બને છે. 🌱",
            "તમારી સ્મિત આજનો સૌથી સુંદર શણગાર છે. 😊",
            "કામ પ્રત્યેની નિષ્ઠા જ સાચી ઓળખ બનાવે છે. 💼",
            "આજે જે મહેનત કરશો, કાલે તેનું મીઠું ફળ મળશે. 🍎",
            "મજબૂત મનોબળ સામે કોઈ પણ મુશ્કેલી ટકી શકતી નથી. 💪",
            "શાંત મન અને સાફ દિલથી દરેક નિર્ણય સાચો પડે છે. 🕊️",
            "ભરોસો રાખો, તમારો શ્રેષ્ઠ સમય હજુ આવવાનો છે! 🌈",
            "જે કામ દિલથી કરો છો, તેમાં સફળતા નિશ્ચિત છે. ❤️",
            "રોજ થોડું શીખો અને ગઈકાલ કરતાં વધુ બહેતર બનો. 📚",
            "ગ્રાહકનો વિશ્વાસ એ જ સૌથી મોટી મૂડી છે. 🤝",
            "દરેક અંધારી રાત પછી સોનેરી સવાર ચોક્કસ આવે છે. 🌄",
            "તમારી મહેનત પર શંકા ન કરો, પરિણામ ચોક્કસ આવશે. ⭐",
            "સારા વિચારો સારા દિવસની શરૂઆત કરે છે. 🌼",
            "જેમ બીજમાંથી વટવૃક્ષ બને, તેમ શિસ્તમાંથી સફળતા બને. 🌳",
            "બીજાની મદદ કરવાથી મળતો આનંદ અનોખો હોય છે. 🙌",
            "હિંમત રાખો, મોટા સપના માટે પહેલું પગલું પૂરતું છે. 👣",
            "કામ નાનું કે મોટું નથી હોતું, નિષ્ઠા મોટી હોય છે. 🎯",
            "આભાર માનવાની આદત જીવનમાં ખુશીઓ બમણી કરે છે. 🌸",
            "તમે જેટલું વિચારો છો, તેના કરતાં ઘણા વધુ મજબૂત છો. 🦁",
            "સમયની કિંમત કરો, સમય તમારી કિંમત કરશે. ⏰",
            "દરેક ભૂલ એક નવો પાઠ શીખવીને જાય છે. 📖",
            "સકારાત્મક લોકો સાથે રહેવાથી ઊર્જા વધે છે. ⚡",
            "તમારું દરેક સારું કામ બીજાને પ્રેરણા આપે છે. 💡",
            "આજે નવી આશા, નવો ઉત્સાહ અને નવી જીત! 🎉",
            "શાંતિથી સાંભળવું અને વિચારીને બોલવું એ સાચી સમજદારી છે. 🧠",
            "દરેક સપનું સાકાર કરવાની તાકાત તમારામાં જ છે. 🔥",
            "અટકશો નહીં, ધીમે ચાલો પણ આગળ વધતા રહો. 🚶",
            "ખુશ રહેવાનો સૌથી સરળ રસ્તો — નાની બાબતોની કદર કરો. 💐",
            "સત્ય અને સરળતા હંમેશા લાંબો સમય ટકે છે. 💎",
            "તમારો ઉત્સાહ જ તમારી સૌથી મોટી તાકાત છે. 🌟",
            "આજનો દિવસ નવી યાદો અને નવી સફળતા માટે છે! 📸",
            "દરેક મુશ્કેલી તમારામાં છુપાયેલી શક્તિને બહાર લાવે છે. ⛰️",
            "સારી શરૂઆત એટલે અડધું કામ પૂરું! ✅",
            "જેટલો વધુ પ્રયાસ, તેટલી જ મોટી જીત. 🥇",
            "મનને પ્રફુલ્લિત રાખો, કામ આપમેળે સરળ બની જશે. 🍃",
            "પરિશ્રમનો કોઈ વિકલ્પ નથી — એ જ સાચો માર્ગ છે. 🛤️",
            "આજે તમારી દરેક ઇચ્છા પૂરી થાય તેવી શુભકામના! 🌺",
            "હસતા રહો, કારણ કે ખુશીઓ વહેંચવાથી વધે છે. 😄",
            "ધ્યેય પર નજર રાખો, વિઘ્નો આપોઆપ નાના લાગશે. 🏹",
            "તમારી સાચી તાકાત તમારી નિયમિતતામાં છે. 📅",
            "સારા સંબંધો જીવનની સૌથી મોટી દોલત છે. 🤍",
            "એક નાનો સકારાત્મક વિચાર આખો દિવસ બદલી શકે છે. ☀️",
            "તક ક્યારેય પૂછીને નથી આવતી, તૈયાર રહો! 🔔",
            "જે વિચારે છે તે કરી શકે છે — ફક્ત શરૂઆત કરો. 🏁",
            "સંતોષ અને મહેનત સાથે હોય તો જીવન સુંદર બને છે. 🌷",
            "તમારી મહેનતની સુગંધ દૂર સુધી ફેલાશે. 🌹",
            "રોજ સવારે પોતાને કહો: આજે હું શ્રેષ્ઠ કરીશ! 💯",
            "સાચા હૃદયથી કરેલી પ્રાર્થના ક્યારેય ખાલી નથી જતી. 🪔",
            "દરેક ક્ષણ કિંમતી છે, તેને આનંદથી જીવો. ⏳",
            "તમારી પ્રામાણિકતા જ તમારી સૌથી મોટી શક્તિ છે. 🛡️",
            "આવતીકાલની ચિંતા છોડીને આજને શ્રેષ્ઠ બનાવો! ✨"
        )
        AppLanguage.EN -> listOf(
            "Every new morning brings fresh success and happiness! 🌅",
            "Hard work and honesty never go unrewarded. ✨",
            "May today be your brightest and most productive day! 🙏",
            "Big success starts with small consistent steps. Keep going! 🚀",
            "Positive thinking is the true key to a great day. ☀️",
            "Timely work and kind words always win hearts. 🌿",
            "Believe it — something wonderful is happening today! 💫",
            "Every sunrise brings a brand-new opportunity. 🌻",
            "Win the morning and you win the entire day! 🏆",
            "Patience and steady effort turn the impossible into possible. 🌱",
            "Your smile is the finest thing you can wear today. 😊",
            "Dedication to your work builds a lasting name. 💼",
            "Today's effort is tomorrow's sweet reward. 🍎",
            "No obstacle can stand against a determined mind. 💪",
            "A calm mind and pure heart make the right decisions. 🕊️",
            "Trust the journey — your best days are ahead! 🌈",
            "Whatever you do with heart is bound to succeed. ❤️",
            "Learn one small thing daily and outgrow yesterday. 📚",
            "Customer trust is the greatest wealth of any business. 🤝",
            "After every dark night comes a golden morning. 🌄",
            "Never doubt your hard work — results always follow. ⭐",
            "Good thoughts build great days from the start. 🌼",
            "Just as a seed grows into a tree, discipline builds success. 🌳",
            "Helping others brings a joy nothing else can match. 🙌",
            "Take the first brave step — big dreams start small. 👣",
            "No job is small when done with full sincerity. 🎯",
            "Gratitude doubles every happiness in life. 🌸",
            "You are far stronger than you give yourself credit for. 🦁",
            "Respect time and time will respect your efforts. ⏰",
            "Every mistake carries a valuable lesson forward. 📖",
            "Good energy grows when you surround yourself with positivity. ⚡",
            "Every good deed quietly inspires someone else. 💡",
            "New hope, fresh energy, and new victories today! 🎉",
            "Listen calmly and speak thoughtfully — that is wisdom. 🧠",
            "The power to achieve every dream lives inside you. 🔥",
            "Do not stop — walk slowly, but keep moving forward. 🚶",
            "Appreciate the little things; that is true happiness. 💐",
            "Truth and simplicity always stand the test of time. 💎",
            "Your enthusiasm is your strongest superpower. 🌟",
            "Today is a blank page for great memories and wins! 📸",
            "Every challenge unlocks a hidden strength within you. ⛰️",
            "A strong start is already half the work done! ✅",
            "The greater the effort, the sweeter the victory. 🥇",
            "Keep your spirit light and work flows effortlessly. 🍃",
            "There is no shortcut to sincere hard work. 🛤️",
            "Wishing you steady progress and peace in everything today! 🌺",
            "Keep smiling — joy multiplies whenever it is shared. 😄",
            "Focus on the goal and every hurdle looks smaller. 🏹",
            "Consistency is where real strength lives. 📅",
            "Good relationships are life's richest treasure. 🤍",
            "One positive thought can transform an entire day. ☀️",
            "Opportunity rewards those who stay ready! 🔔",
            "If you believe it, begin it — action changes everything. 🏁",
            "Effort paired with contentment makes life beautiful. 🌷",
            "Honest effort spreads further than you imagine. 🌹",
            "Tell yourself every morning: today I give my best! 💯",
            "Sincere effort and prayer never go unanswered. 🪔",
            "Every moment is precious — live it with joy. ⏳",
            "Your integrity is your strongest shield. 🛡️",
            "Let go of tomorrow's worry and make today shine! ✨"
        )
        AppLanguage.HI -> listOf(
            "हर नई सुबह नई सफलता और खुशियाँ लेकर आती है! 🌅",
            "मेहनत और ईमानदारी कभी व्यर्थ नहीं जाती। ✨",
            "आज का दिन आपके लिए सबसे अच्छा और शुभ हो! 🙏",
            "छोटी शुरुआत से ही बड़ी सफलता मिलती है। आगे बढ़ते रहें! 🚀",
            "सकारात्मक सोच ही सफल दिन की असली चाबी है। ☀️",
            "समय पर काम और मीठी वाणी हमेशा जीत दिलाती है। 🌿",
            "विश्वास रखो, आज कुछ अच्छा होने वाला है! 💫",
            "हर सुबह एक नया अवसर आपका इंतज़ार करता है। 🌻",
            "जो सुबह जीत लेता है, वह पूरा दिन जीत लेता है! 🏆",
            "धैर्य और लगातार प्रयास से असंभव भी संभव होता है। 🌱",
            "आपकी मुस्कान आज का सबसे सुंदर गहना है। 😊",
            "काम के प्रति निष्ठा ही असली पहचान बनाती है। 💼",
            "आज की मेहनत कल का मीठा फल बनकर लौटेगी। 🍎",
            "मज़बूत इरादों के आगे कोई मुश्किल नहीं टिकती। 💪",
            "शांत मन और साफ दिल से हर फैसला सही होता है। 🕊️",
            "भरोसा रखो, आपका सबसे अच्छा समय अभी आने वाला है! 🌈",
            "जो काम दिल से किया जाए, उसमें सफलता तय है। ❤️",
            "रोज़ थोड़ा सीखें और कल से बेहतर बनें। 📚",
            "ग्राहक का विश्वास ही सबसे बड़ी पूँजी है। 🤝",
            "हर अंधेरी रात के बाद सुनहरी सुबह ज़रूर आती है। 🌄",
            "अपनी मेहनत पर भरोसा रखें, परिणाम ज़रूर मिलेगा। ⭐",
            "अच्छे विचार अच्छे दिन की शुरुआत करते हैं। 🌼",
            "जैसे बीज से पेड़ बनता है, वैसे अनुशासन से सफलता बनती है। 🌳",
            "दूसरों की मदद करने से अनोखी खुशी मिलती है। 🙌",
            "हिम्मत रखो, बड़े सपनों के लिए पहला कदम काफी है। 👣",
            "काम छोटा या बड़ा नहीं होता, लगन बड़ी होती है। 🎯",
            "आभार मानने की आदत खुशियाँ दोगुनी करती है। 🌸",
            "आप जितना सोचते हैं, उससे कहीं ज़्यादा मज़बूत हैं। 🦁",
            "समय की कद्र करें, समय आपकी कद्र करेगा। ⏰",
            "हर गलती एक नया सबक सिखाकर जाती है। 📖",
            "सकारात्मक लोगों के साथ ऊर्जा बढ़ती है। ⚡",
            "आपका हर अच्छा काम किसी को प्रेरणा देता है। 💡",
            "आज नई आशा, नया उत्साह और नई जीत! 🎉",
            "ध्यान से सुनना और सोचकर बोलना ही सच्ची समझदारी है। 🧠",
            "हर सपना पूरा करने की ताकत आपके भीतर है। 🔥",
            "रुकिए मत, धीरे चलें पर आगे बढ़ते रहें। 🚶",
            "छोटी खुशियों की कद्र करना ही असली आनंद है। 💐",
            "सच्चाई और सरलता हमेशा लंबे समय तक टिकती है। 💎",
            "आपका उत्साह ही आपकी सबसे बड़ी ताकत है। 🌟",
            "आज का दिन नई यादों और नई सफलताओं के नाम! 📸",
            "हर मुश्किल आपकी छुपी हुई शक्ति को बाहर लाती है। ⛰️",
            "अच्छी शुरुआत का मतलब आधा काम पूरा! ✅",
            "जितना बड़ा प्रयास, उतनी ही बड़ी जीत। 🥇",
            "मन प्रसन्न रखें, काम अपने आप आसान लगेगा। 🍃",
            "परिश्रम का कोई विकल्प नहीं — यही सही रास्ता है। 🛤️",
            "आज आपके हर काम में सफलता और शांति मिले! 🌺",
            "मुस्कुराते रहें, क्योंकि खुशियाँ बाँटने से बढ़ती हैं। 😄",
            "लक्ष्य पर नज़र रखें, बाधाएँ छोटी लगने लगेंगी। 🏹",
            "नियमितता ही आपकी सबसे बड़ी शक्ति है। 📅",
            "अच्छे रिश्ते जीवन की सबसे बड़ी दौलत हैं। 🤍",
            "एक छोटा सकारात्मक विचार पूरा दिन बदल सकता है। ☀️",
            "अवसर हमेशा तैयार रहने वालों का साथ देता है! 🔔",
            "जो ठान लिया वो संभव है — बस शुरुआत करें। 🏁",
            "मेहनत और संतोष साथ हों तो जीवन सुंदर बनता है। 🌷",
            "सच्ची मेहनत की खुशबू दूर तक फैलती है। 🌹",
            "हर सुबह खुद से कहें: आज मैं अपना सर्वश्रेष्ठ दूँगा! 💯",
            "सच्चे दिल से की गई प्रार्थना कभी खाली नहीं जाती। 🪔",
            "हर पल कीमती है, इसे खुशी से जिएँ। ⏳",
            "आपकी ईमानदारी ही आपका सबसे बड़ा कवच है। 🛡️",
            "कल की चिंता छोड़कर आज को बेहतर बनाएँ! ✨"
        )
    }
}
