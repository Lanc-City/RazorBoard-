package com.razor.keyboard.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TranslationLanguage(
    val code: String,
    val name: String,
    val flag: String
)

val TOP_TRANSLATION_LANGUAGES = listOf(
    TranslationLanguage("auto", "Auto-Detect", "🌐"),
    TranslationLanguage("en", "English", "🇺🇸"),
    TranslationLanguage("es", "Spanish", "🇪🇸"),
    TranslationLanguage("fr", "French", "🇫🇷"),
    TranslationLanguage("de", "German", "🇩🇪"),
    TranslationLanguage("pt", "Portuguese", "🇧🇷"),
    TranslationLanguage("it", "Italian", "🇮🇹"),
    TranslationLanguage("ru", "Russian", "🇷🇺"),
    TranslationLanguage("zh", "Chinese", "🇨🇳"),
    TranslationLanguage("ja", "Japanese", "🇯🇵"),
    TranslationLanguage("ko", "Korean", "🇰🇷"),
    TranslationLanguage("ar", "Arabic", "🇸🇦"),
    TranslationLanguage("hi", "Hindi", "🇮🇳")
)

class TranslationEngine {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    // Offline fast-cache dictionary for instant zero-latency responses
    private val offlinePhrasebook = mapOf(
        "hello" to mapOf("es" to "hola", "fr" to "bonjour", "de" to "hallo", "pt" to "olá", "it" to "ciao", "ru" to "привет", "zh" to "你好", "ja" to "こんにちは", "ko" to "안녕하세요", "ar" to "مرحبا", "hi" to "नमस्ते"),
        "hi" to mapOf("es" to "hola", "fr" to "salut", "de" to "hi", "pt" to "oi", "it" to "ciao", "ru" to "привет", "zh" to "嗨", "ja" to "やあ", "ko" to "안녕", "ar" to "أهلا", "hi" to "नमस्ते"),
        "how are you" to mapOf("es" to "¿cómo estás?", "fr" to "comment allez-vous?", "de" to "wie geht es dir?", "pt" to "como você está?", "it" to "come stai?", "ru" to "как дела?", "zh" to "你好吗？", "ja" to "お元気ですか？", "ko" to "어떻게 지내세요?", "ar" to "كيف حالك؟", "hi" to "आप कैसे हैं?"),
        "good morning" to mapOf("es" to "buenos días", "fr" to "bonjour", "de" to "guten morgen", "pt" to "bom dia", "it" to "buongiorno", "ru" to "доброе утро", "zh" to "早上好", "ja" to "おはようございます", "ko" to "좋은 아침입니다", "ar" to "صباح الخير", "hi" to "शुभ प्रभात"),
        "good night" to mapOf("es" to "buenas noches", "fr" to "bonne nuit", "de" to "gute nacht", "pt" to "boa noite", "it" to "buona notte", "ru" to "спокойной ночи", "zh" to "晚安", "ja" to "おやすみなさい", "ko" to "안녕히 주무세요", "ar" to "تصبح على خير", "hi" to "शुभ रात्रि"),
        "thank you" to mapOf("es" to "gracias", "fr" to "merci", "de" to "danke", "pt" to "obrigado", "it" to "grazie", "ru" to "спасибо", "zh" to "谢谢", "ja" to "ありがとう", "ko" to "감사합니다", "ar" to "شكرا لك", "hi" to "धन्यवाद"),
        "thanks" to mapOf("es" to "gracias", "fr" to "merci", "de" to "danke", "pt" to "valeu", "it" to "grazie", "ru" to "спасибо", "zh" to "多谢", "ja" to "どうも", "ko" to "고마워", "ar" to "شكرا", "hi" to "धन्यवाद"),
        "please" to mapOf("es" to "por favor", "fr" to "s'il vous plaît", "de" to "bitte", "pt" to "por favor", "it" to "per favore", "ru" to "пожалуйста", "zh" to "请", "ja" to "お願いします", "ko" to "부탁합니다", "ar" to "من فضلك", "hi" to "कृपया"),
        "yes" to mapOf("es" to "sí", "fr" to "oui", "de" to "ja", "pt" to "sim", "it" to "sì", "ru" to "да", "zh" to "是", "ja" to "はい", "ko" to "네", "ar" to "نعم", "hi" to "हाँ"),
        "no" to mapOf("es" to "no", "fr" to "non", "de" to "nein", "pt" to "não", "it" to "no", "ru" to "нет", "zh" to "不", "ja" to "いいえ", "ko" to "아니요", "ar" to "لا", "hi" to "नहीं"),
        "what are you doing" to mapOf("es" to "¿qué estás haciendo?", "fr" to "que fais-tu?", "de" to "was machst du?", "pt" to "o que você está fazendo?", "it" to "cosa stai facendo?", "ru" to "что ты делаешь?", "zh" to "你在干什么？", "ja" to "何をしているの？", "ko" to "뭐 하고 있어?", "ar" to "ماذا تفعل؟", "hi" to "आप क्या कर रहे हैं?"),
        "i love you" to mapOf("es" to "te quiero", "fr" to "je t'aime", "de" to "ich liebe dich", "pt" to "eu te amo", "it" to "ti amo", "ru" to "я тебя люблю", "zh" to "我爱你", "ja" to "愛してる", "ko" to "사랑해요", "ar" to "أحبك", "hi" to "मैं तुमसे प्यार करता हूँ"),
        "where are you" to mapOf("es" to "¿dónde estás?", "fr" to "où es-tu?", "de" to "wo bist du?", "pt" to "onde você está?", "it" to "dove sei?", "ru" to "где ты?", "zh" to "你在哪？", "ja" to "どこにいますか？", "ko" to "어디에 있어?", "ar" to "أين أنت؟", "hi" to "आप कहाँ हैं?"),
        "see you later" to mapOf("es" to "hasta luego", "fr" to "à plus tard", "de" to "bis später", "pt" to "até mais tarde", "it" to "a dopo", "ru" to "до встречи", "zh" to "回头见", "ja" to "また後で", "ko" to "나중에 봐요", "ar" to "أراك لاحقاً", "hi" to "बाद में मिलते हैं")
    )

    fun detectLanguage(text: String): String {
        val trimmed = text.trim()
        if (trimmed.any { it in '\u4e00'..'\u9fa5' }) return "zh"
        if (trimmed.any { it in '\u3040'..'\u30ff' }) return "ja"
        if (trimmed.any { it in '\uac00'..'\ud7af' }) return "ko"
        if (trimmed.any { it in '\u0400'..'\u04ff' }) return "ru"
        if (trimmed.any { it in '\u0600'..'\u06ff' }) return "ar"
        if (trimmed.any { it in '\u0900'..'\u097f' }) return "hi"
        val lower = trimmed.lowercase()
        if (trimmed.contains(Regex("[áéíóúñ¿¡]", RegexOption.IGNORE_CASE)) ||
            lower.split(Regex("[\\s,?.!]+")).any { it in listOf("hola", "gracias", "amigo", "amigos", "buenos", "dias", "noches", "por", "favor") }) return "es"
        if (trimmed.contains(Regex("[äöüß]", RegexOption.IGNORE_CASE)) ||
            lower.split(Regex("[\\s,?.!]+")).any { it in listOf("hallo", "danke", "guten", "morgen", "bitte") }) return "de"
        if (trimmed.contains(Regex("[àâçéèêëîïôûù]", RegexOption.IGNORE_CASE)) ||
            lower.split(Regex("[\\s,?.!]+")).any { it in listOf("bonjour", "salut", "merci", "oui") }) return "fr"
        return "en"
    }

    suspend fun translate(
        text: String,
        sourceLang: String = "auto",
        targetLang: String = "es"
    ): String = withContext(Dispatchers.IO) {
        val query = text.trim()
        if (query.isEmpty()) return@withContext ""

        val effectiveSource = if (sourceLang == "auto") detectLanguage(query) else sourceLang
        if (effectiveSource.equals(targetLang, ignoreCase = true)) {
            return@withContext query
        }

        // Check offline fast phrasebook
        val normalized = query.lowercase().replace(Regex("[?!.,]"), "").trim()
        val offlineHit = offlinePhrasebook[normalized]?.get(targetLang)
        if (offlineHit != null) {
            return@withContext offlineHit
        }

        // Network translation via open MyMemory endpoint
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val langPair = "$effectiveSource|$targetLang"
            val url = "https://api.mymemory.translated.net/get?q=$encodedQuery&langpair=$langPair"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RazorKeyboard/1.0")
                .build()

            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                if (!body.isNullOrEmpty()) {
                    val json = JSONObject(body)
                    val responseData = json.optJSONObject("responseData")
                    val translatedText = responseData?.optString("translatedText")
                    if (!translatedText.isNullOrEmpty() && !translatedText.equals("NO QUERY SPECIFIED", true)) {
                        return@withContext translatedText
                    }
                }
            }
        } catch (_: Exception) {
            // Graceful fallback
        }

        // Return original if network unreachable
        query
    }
}
