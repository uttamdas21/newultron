package com.ultron.assistant.model

import java.util.Calendar

data class UiStrings(
    val onlineListeningFor: String,
    val offlineListeningFor: String,
    val statusThinking: String,
    val statusSpeaking: String,
    val batteryLabel: String,
    val memoryLabel: String,
    val networkLabel: String,
    val liveModeTitle: String,
    val handsFreeLabel: String,
    val wakeOnlyLabel: String,
    val waitingTitle: String,
    val listeningTitle: String,
    val thinkingTitle: String,
    val speakingTitle: String,
    val tapMicHint: String,
    val quickActions: String,
    val routines: String,
    val systemStatus: String,
    val situationAnalysis: String,
    val navHome: String,
    val navChat: String,
    val navMemory: String,
    val navLive: String,
    val navSkills: String,
    val navMore: String,
    val chatPlaceholder: String,
    val memoryTitle: String,
    val memoryEmpty: String,
    val addFactHint: String,
    val saveLabel: String,
    val skillsTitle: String,
    val moreTitle: String,
    val settingsAiTitle: String,
    val permissionsTitle: String,
    val confirmTitle: String,
    val confirmYes: String,
    val confirmNo: String,
    val refreshAnalysis: String
)

object LocalizedStrings {

    fun forLanguage(language: AssistantLanguage): UiStrings {
        return when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> UiStrings(
                onlineListeningFor = "অনলাইন • 'আলট্রন' শুনছি",
                offlineListeningFor = "অফলাইন • 'আলট্রন' শুনছি",
                statusThinking = "চিন্তা করছি • প্রসেসিং চলছে",
                statusSpeaking = "কথা বলছি • ভয়েস আউটপুট",
                batteryLabel = "ব্যাটারি",
                memoryLabel = "মেমোরি",
                networkLabel = "নেটওয়ার্ক",
                liveModeTitle = "লাইভ মোড",
                handsFreeLabel = "ওয়েক-ওয়ার্ড ছাড়াই",
                wakeOnlyLabel = "'আলট্রন' ওয়েক মোড",
                waitingTitle = "অপেক্ষা করছি",
                listeningTitle = "শুনছি...",
                thinkingTitle = "বিশ্লেষণ করছি",
                speakingTitle = "উত্তর দিচ্ছি",
                tapMicHint = "'আলট্রন' বলুন বা মাইক্রোফোনে ট্যাপ করুন",
                quickActions = "দ্রুত\nঅ্যাকশন",
                routines = "রুটিন",
                systemStatus = "সিস্টেম\nস্ট্যাটাস",
                situationAnalysis = "পরিস্থিতি\nবিশ্লেষণ",
                navHome = "হোম",
                navChat = "ডায়ালগ",
                navMemory = "মেমোরি",
                navLive = "লাইভ",
                navSkills = "দক্ষতা",
                navMore = "আরও",
                chatPlaceholder = "আলট্রনকে লিখুন বা বলুন...",
                memoryTitle = "দীর্ঘমেয়াদী মেমোরি",
                memoryEmpty = "এখনও কোনো তথ্য সংরক্ষিত নেই। যেমন বলুন: 'আমার নাম উত্তম মনে রেখো'।",
                addFactHint = "নতুন তথ্য যোগ করুন (যেমন: প্রিয় শহর কলকাতা)",
                saveLabel = "সংরক্ষণ করুন",
                skillsTitle = "আলট্রনের দক্ষতা ও ক্ষমতা",
                moreTitle = "সেটিংস ও সিস্টেম কন্ট্রোল",
                settingsAiTitle = "AI ইঞ্জিন ও API কী",
                permissionsTitle = "অ্যান্ড্রয়েড পারমিশন হাব",
                confirmTitle = "নিশ্চিতকরণ প্রয়োজন",
                confirmYes = "হ্যাঁ, চালান",
                confirmNo = "বাতিল",
                refreshAnalysis = "তথ্য রিফ্রেশ করুন"
            )

            AssistantLanguage.HINDI -> UiStrings(
                onlineListeningFor = "ऑनलाइन • 'अल्ट्रॉन' सुन रहा हूँ",
                offlineListeningFor = "ऑफ़लाइन • 'अल्ट्रॉन' सुन रहा हूँ",
                statusThinking = "सोच रहा हूँ • प्रोसेसिंग",
                statusSpeaking = "बोल रहा हूँ • वॉइस आउटपुट",
                batteryLabel = "बैटरी",
                memoryLabel = "मेमोरी",
                networkLabel = "नेटवर्क",
                liveModeTitle = "लाइव मोड",
                handsFreeLabel = "बिना वेक-वर्ड",
                wakeOnlyLabel = "'अल्ट्रॉन' वेक मोड",
                waitingTitle = "प्रतीक्षा में",
                listeningTitle = "सुन रहा हूँ...",
                thinkingTitle = "विश्लेषण कर रहा हूँ",
                speakingTitle = "उत्तर दे रहा हूँ",
                tapMicHint = "'अल्ट्रॉन' बोलें या माइक पर टैप करें",
                quickActions = "त्वरित\nकार्य",
                routines = "रूटीन",
                systemStatus = "सिस्टम\nस्थिति",
                situationAnalysis = "स्थिति\nविश्लेषण",
                navHome = "होम",
                navChat = "संवाद",
                navMemory = "मेमोरी",
                navLive = "लाइव",
                navSkills = "कौशल",
                navMore = "अधिक",
                chatPlaceholder = "अल्ट्रॉन को लिखें या बोलें...",
                memoryTitle = "दीर्घकालिक मेमोरी",
                memoryEmpty = "अभी कोई जानकारी सेव नहीं है। कहें: 'मेरा नाम उत्तम याद रखो'।",
                addFactHint = "नई जानकारी जोड़ें (जैसे: शहर दिल्ली)",
                saveLabel = "सेव करें",
                skillsTitle = "अल्ट्रॉन कौशल और क्षमताएं",
                moreTitle = "सेटिंग्स और कंट्रोल",
                settingsAiTitle = "AI इंजन और API कुंजी",
                permissionsTitle = "एंड्रॉइड अनुमति केंद्र",
                confirmTitle = "पुष्टि आवश्यक",
                confirmYes = "हाँ, आगे बढ़ें",
                confirmNo = "रद्द करें",
                refreshAnalysis = "विश्लेषण रीफ्रेश करें"
            )

            else -> UiStrings(
                onlineListeningFor = "Online • Listening for 'Ultron'",
                offlineListeningFor = "Offline • Listening for 'Ultron'",
                statusThinking = "Thinking • Processing request",
                statusSpeaking = "Speaking • Audio output",
                batteryLabel = "Battery",
                memoryLabel = "Memory",
                networkLabel = "Network",
                liveModeTitle = "Live Mode",
                handsFreeLabel = "Wake-Free",
                wakeOnlyLabel = "Say 'Ultron'",
                waitingTitle = "Waiting...",
                listeningTitle = "Listening...",
                thinkingTitle = "Thinking...",
                speakingTitle = "Speaking",
                tapMicHint = "Say 'Ultron' or tap the microphone",
                quickActions = "Quick\nActions",
                routines = "Routines",
                systemStatus = "System\nStatus",
                situationAnalysis = "Situation\nAnalysis",
                navHome = "Home",
                navChat = "Chat",
                navMemory = "Memory",
                navLive = "Live",
                navSkills = "Skills",
                navMore = "More",
                chatPlaceholder = "Message Ultron...",
                memoryTitle = "Long-Term Memory",
                memoryEmpty = "No saved facts yet. Try saying 'Remember my name is Uttam'.",
                addFactHint = "Add a fact (e.g. Favorite city: Kolkata)",
                saveLabel = "Save",
                skillsTitle = "Ultron Capabilities",
                moreTitle = "Settings & Controls",
                settingsAiTitle = "AI Models & API Keys",
                permissionsTitle = "Android Permissions Hub",
                confirmTitle = "Confirmation Required",
                confirmYes = "Confirm",
                confirmNo = "Cancel",
                refreshAnalysis = "Refresh Analysis"
            )
        }
    }

    fun contextualGreeting(
        language: AssistantLanguage,
        userName: String?,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): String {
        val honorific = when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> userName?.takeIf { it.isNotBlank() } ?: "স্যার"
            AssistantLanguage.HINDI -> userName?.takeIf { it.isNotBlank() } ?: "सर"
            else -> userName?.takeIf { it.isNotBlank() } ?: "sir"
        }

        return when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> when (hourOfDay) {
                in 5..11 -> "শুভ সকাল, $honorific। আজ কী কাজ করব?"
                in 12..16 -> "শুভ অপরাহ্ন, $honorific। কী সাহায্য করব?"
                in 17..20 -> "শুভ সন্ধ্যা, $honorific। বলুন কী করতে হবে?"
                else -> "শুভ রাত্রি, $honorific। আমি প্রস্তুত আছি।"
            }

            AssistantLanguage.HINDI -> when (hourOfDay) {
                in 5..11 -> "सुप्रभात, $honorific। आज हम क्या करें?"
                in 12..16 -> "नमस्कार, $honorific। क्या काम करना है?"
                in 17..20 -> "शुभ संध्या, $honorific। बताइए क्या सेवा करूँ?"
                else -> "शुभ रात्रि, $honorific। मैं आपकी सहायता के लिए तैयार हूँ।"
            }

            else -> when (hourOfDay) {
                in 5..11 -> "Good morning, $honorific. What's on our agenda?"
                in 12..16 -> "Good afternoon, $honorific. What shall we work on?"
                in 17..20 -> "Good evening, $honorific. How may I assist?"
                else -> "All systems online, $honorific. Ready on your command."
            }
        }
    }
}
