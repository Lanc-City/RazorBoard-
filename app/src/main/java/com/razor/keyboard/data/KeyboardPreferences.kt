package com.razor.keyboard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "killa_keyboard_prefs")

enum class OneHandedMode {
    OFF,
    LEFT,
    RIGHT
}

enum class ThemeOption(val displayName: String) {
    DYNAMIC("Dynamic"),
    MATERIAL_YOU("Material You"),
    AMOLED("AMOLED Pure Black"),
    LIQUID_FROST("Liquid Frost"),
    LIGHT("Clean Light"),
    DARK("Deep Dark"),
    CYBER_NEON("Cyber Neon")
}

enum class KeyShapeOption(val displayName: String, val radiusDp: Int) {
    ROUNDED("Rounded", 8),
    PILL("Capsule Pill", 24),
    SQUARE("Square Sharp", 2),
    SQUIRCLE("Soft Squircle", 14)
}

enum class KeyboardLanguage(val code: String, val displayName: String, val spaceLabel: String) {
    SYSTEM_AUTO("auto", "System Default", "English (Auto)"),
    ENGLISH("en", "English (US)", "English (US)"),
    SPANISH("es", "Español", "Español"),
    FRENCH("fr", "Français", "Français"),
    GERMAN("de", "Deutsch", "Deutsch"),
    PORTUGUESE("pt", "Português", "Português"),
    ITALIAN("it", "Italiano", "Italiano")
}

data class KeyboardSettings(
    val showNumberRow: Boolean = true,
    val hapticFeedback: Boolean = true,
    val soundEffects: Boolean = true,
    val clipboardHistory: Boolean = true,
    val wordPredictions: Boolean = true,
    val autoCapitalization: Boolean = true,
    val autoSpacingEnabled: Boolean = true,
    val autoCorrectionEnabled: Boolean = true,
    val userLearningEnabled: Boolean = true,
    val mediaPanelEnabled: Boolean = true,
    val heightScale: Float = 1.0f,
    val fontSizeSp: Float = 18f,
    val emojiSizeSp: Float = 24f,
    val customPrimaryColor: Long = 0xFF64D2FF,
    val customBackgroundColor: Long = 0xFF0D1B26L,
    val customKeyColor: Long = 0xFF182D3EL,
    val customFontColor: Long = 0xFFF0F8FFL,
    val themePreset: String = "DYNAMIC",
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val theme: ThemeOption = ThemeOption.DYNAMIC,
    val keyShape: KeyShapeOption = KeyShapeOption.ROUNDED,
    val language: KeyboardLanguage = KeyboardLanguage.SYSTEM_AUTO,
    val translationEnabled: Boolean = true,
    val translationLiveMode: Boolean = false,
    val translationSourceLang: String = "auto",
    val translationTargetLang: String = "es",
    val voiceContinuousEnabled: Boolean = true,
    val gestureTypingEnabled: Boolean = true,
    // Spelling & Grammar
    val spellCheckEnabled: Boolean = true,
    val grammarCheckEnabled: Boolean = true,
    // Suggestions & Smart Compose
    val smartComposeEnabled: Boolean = true,
    val blockOffensiveWords: Boolean = true,
    val suggestionStripEnabled: Boolean = true,
    val nextWordSuggestionsEnabled: Boolean = true,
    val suggestContactsEnabled: Boolean = false,
    val smartRepliesEnabled: Boolean = true
)

class KeyboardPreferences(private val context: Context) {

    companion object {
        val KEY_NUMBER_ROW = booleanPreferencesKey("pref_number_row")
        val KEY_HAPTIC = booleanPreferencesKey("pref_haptic")
        val KEY_SOUND = booleanPreferencesKey("pref_sound")
        val KEY_CLIPBOARD = booleanPreferencesKey("pref_clipboard")
        val KEY_PREDICTIONS = booleanPreferencesKey("pref_predictions")
        val KEY_AUTO_CAP = booleanPreferencesKey("pref_auto_cap")
        val KEY_AUTO_SPACING = booleanPreferencesKey("pref_auto_spacing")
        val KEY_AUTO_CORRECTION = booleanPreferencesKey("pref_auto_correction")
        val KEY_USER_LEARNING = booleanPreferencesKey("pref_user_learning")
        val KEY_LEARNED_WORDS = stringSetPreferencesKey("pref_learned_words")
        val KEY_MEDIA = booleanPreferencesKey("pref_media")
        val KEY_HEIGHT_SCALE = floatPreferencesKey("pref_height_scale")
        val KEY_ONE_HANDED = stringPreferencesKey("pref_one_handed")
        val KEY_THEME = stringPreferencesKey("pref_theme")
        val KEY_KEY_SHAPE = stringPreferencesKey("pref_key_shape")
        val KEY_LANGUAGE = stringPreferencesKey("pref_language")
        val KEY_TRANSLATION_ENABLED = booleanPreferencesKey("pref_trans_enabled")
        val KEY_TRANSLATION_LIVE_MODE = booleanPreferencesKey("pref_trans_live_mode")
        val KEY_TRANSLATION_SOURCE = stringPreferencesKey("pref_trans_source")
        val KEY_TRANSLATION_TARGET = stringPreferencesKey("pref_trans_target")
        val KEY_FONT_SIZE = floatPreferencesKey("pref_font_size")
        val KEY_EMOJI_SIZE = floatPreferencesKey("pref_emoji_size")
        val KEY_CUSTOM_COLOR = stringPreferencesKey("pref_custom_color")
        val KEY_CUSTOM_BG_COLOR = stringPreferencesKey("pref_custom_bg_color")
        val KEY_CUSTOM_KEY_COLOR = stringPreferencesKey("pref_custom_key_color")
        val KEY_CUSTOM_FONT_COLOR = stringPreferencesKey("pref_custom_font_color")
        val KEY_THEME_PRESET = stringPreferencesKey("pref_theme_preset")
        val KEY_VOICE_CONTINUOUS = booleanPreferencesKey("pref_voice_continuous")
        val KEY_GESTURE_TYPING = booleanPreferencesKey("pref_gesture_typing")
        val KEY_RECENT_EMOJIS = stringPreferencesKey("pref_recent_emojis")
        val KEY_EMOJI_SKIN_TONES = stringPreferencesKey("pref_emoji_skin_tones")
        // Spelling & Grammar
        val KEY_SPELL_CHECK = booleanPreferencesKey("pref_spell_check")
        val KEY_GRAMMAR_CHECK = booleanPreferencesKey("pref_grammar_check")
        // Suggestions & Smart Compose
        val KEY_SMART_COMPOSE = booleanPreferencesKey("pref_smart_compose")
        val KEY_BLOCK_OFFENSIVE = booleanPreferencesKey("pref_block_offensive")
        val KEY_SUGGESTION_STRIP = booleanPreferencesKey("pref_suggestion_strip")
        val KEY_NEXT_WORD_SUGGESTIONS = booleanPreferencesKey("pref_next_word_suggestions")
        val KEY_SUGGEST_CONTACTS = booleanPreferencesKey("pref_suggest_contacts")
        val KEY_SMART_REPLIES = booleanPreferencesKey("pref_smart_replies")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.dataStore.data.map { prefs ->
        val oneHandedStr = prefs[KEY_ONE_HANDED] ?: OneHandedMode.OFF.name
        val oneHanded = try { OneHandedMode.valueOf(oneHandedStr) } catch (_: Exception) { OneHandedMode.OFF }

        val themeStr = prefs[KEY_THEME] ?: ThemeOption.DYNAMIC.name
        val theme = try { ThemeOption.valueOf(themeStr) } catch (_: Exception) { ThemeOption.DYNAMIC }

        val shapeStr = prefs[KEY_KEY_SHAPE] ?: KeyShapeOption.ROUNDED.name
        val keyShape = try { KeyShapeOption.valueOf(shapeStr) } catch (_: Exception) { KeyShapeOption.ROUNDED }

        val langStr = prefs[KEY_LANGUAGE] ?: KeyboardLanguage.SYSTEM_AUTO.name
        val language = try { KeyboardLanguage.valueOf(langStr) } catch (_: Exception) { KeyboardLanguage.SYSTEM_AUTO }

        val colorStr = prefs[KEY_CUSTOM_COLOR]
        val customColor = colorStr?.toLongOrNull() ?: 0xFF64D2FF

        val customBgColor = prefs[KEY_CUSTOM_BG_COLOR]?.toLongOrNull() ?: 0xFF0D1B26L
        val customKeyColor = prefs[KEY_CUSTOM_KEY_COLOR]?.toLongOrNull() ?: 0xFF182D3EL
        val customFontColor = prefs[KEY_CUSTOM_FONT_COLOR]?.toLongOrNull() ?: 0xFFF0F8FFL

        KeyboardSettings(
            showNumberRow = prefs[KEY_NUMBER_ROW] ?: true,
            hapticFeedback = prefs[KEY_HAPTIC] ?: true,
            soundEffects = prefs[KEY_SOUND] ?: true,
            clipboardHistory = prefs[KEY_CLIPBOARD] ?: true,
            wordPredictions = prefs[KEY_PREDICTIONS] ?: true,
            autoCapitalization = prefs[KEY_AUTO_CAP] ?: true,
            autoSpacingEnabled = prefs[KEY_AUTO_SPACING] ?: true,
            autoCorrectionEnabled = prefs[KEY_AUTO_CORRECTION] ?: true,
            userLearningEnabled = prefs[KEY_USER_LEARNING] ?: true,
            mediaPanelEnabled = prefs[KEY_MEDIA] ?: true,
            heightScale = prefs[KEY_HEIGHT_SCALE] ?: 1.0f,
            fontSizeSp = prefs[KEY_FONT_SIZE] ?: 18f,
            emojiSizeSp = prefs[KEY_EMOJI_SIZE] ?: 24f,
            customPrimaryColor = customColor,
            customBackgroundColor = customBgColor,
            customKeyColor = customKeyColor,
            customFontColor = customFontColor,
            themePreset = prefs[KEY_THEME_PRESET] ?: "DYNAMIC",
            oneHandedMode = oneHanded,
            theme = theme,
            keyShape = keyShape,
            language = language,
            translationEnabled = prefs[KEY_TRANSLATION_ENABLED] ?: true,
            translationLiveMode = prefs[KEY_TRANSLATION_LIVE_MODE] ?: false,
            translationSourceLang = prefs[KEY_TRANSLATION_SOURCE] ?: "auto",
            translationTargetLang = prefs[KEY_TRANSLATION_TARGET] ?: "es",
            voiceContinuousEnabled = prefs[KEY_VOICE_CONTINUOUS] ?: true,
            gestureTypingEnabled = prefs[KEY_GESTURE_TYPING] ?: true,
            spellCheckEnabled = prefs[KEY_SPELL_CHECK] ?: true,
            grammarCheckEnabled = prefs[KEY_GRAMMAR_CHECK] ?: true,
            smartComposeEnabled = prefs[KEY_SMART_COMPOSE] ?: true,
            blockOffensiveWords = prefs[KEY_BLOCK_OFFENSIVE] ?: true,
            suggestionStripEnabled = prefs[KEY_SUGGESTION_STRIP] ?: true,
            nextWordSuggestionsEnabled = prefs[KEY_NEXT_WORD_SUGGESTIONS] ?: true,
            suggestContactsEnabled = prefs[KEY_SUGGEST_CONTACTS] ?: false,
            smartRepliesEnabled = prefs[KEY_SMART_REPLIES] ?: true
        )
    }

    val learnedWordsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_LEARNED_WORDS] ?: emptySet()
    }

    val recentEmojisFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_RECENT_EMOJIS]
        if (raw.isNullOrBlank()) {
            DEFAULT_RECENT_EMOJIS
        } else {
            raw.split('\u001F').filter { it.isNotBlank() }.ifEmpty { DEFAULT_RECENT_EMOJIS }
        }
    }

    val emojiSkinTonesFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_EMOJI_SKIN_TONES]
        if (raw.isNullOrBlank()) {
            emptyMap()
        } else {
            raw.split('\u001F')
                .mapNotNull { entry ->
                    val parts = entry.split('\u001E')
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        parts[0] to parts[1]
                    } else null
                }
                .toMap()
        }
    }

    suspend fun setNumberRow(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NUMBER_ROW] = enabled }
    }

    suspend fun setHaptic(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC] = enabled }
    }

    suspend fun setSound(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SOUND] = enabled }
    }

    suspend fun setClipboardHistory(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CLIPBOARD] = enabled }
    }

    suspend fun setWordPredictions(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PREDICTIONS] = enabled }
    }

    suspend fun setAutoCapitalization(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_CAP] = enabled }
    }

    suspend fun setAutoSpacing(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_SPACING] = enabled }
    }

    suspend fun setAutoCorrection(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_CORRECTION] = enabled }
    }

    suspend fun setUserLearning(enabled: Boolean) {
        context.dataStore.edit { it[KEY_USER_LEARNING] = enabled }
    }

    suspend fun addLearnedWord(word: String) {
        val clean = word.trim().lowercase()
        if (clean.length in 2..35 && clean.all { it.isLetter() }) {
            context.dataStore.edit { prefs ->
                val current = prefs[KEY_LEARNED_WORDS] ?: emptySet()
                if (!current.contains(clean)) {
                    val updated = (current + clean).toList().takeLast(500).toSet()
                    prefs[KEY_LEARNED_WORDS] = updated
                }
            }
        }
    }

    suspend fun setMediaPanel(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MEDIA] = enabled }
    }

    suspend fun setHeightScale(scale: Float) {
        val clamped = scale.coerceIn(0.80f, 1.80f)
        context.dataStore.edit { it[KEY_HEIGHT_SCALE] = clamped }
    }

    suspend fun setOneHandedMode(mode: OneHandedMode) {
        context.dataStore.edit { it[KEY_ONE_HANDED] = mode.name }
    }

    suspend fun setTheme(theme: ThemeOption) {
        context.dataStore.edit {
            it[KEY_THEME] = theme.name
            it[KEY_THEME_PRESET] = when (theme) {
                ThemeOption.DYNAMIC, ThemeOption.MATERIAL_YOU -> "DYNAMIC"
                ThemeOption.AMOLED -> "MIDNIGHT_OLED"
                ThemeOption.LIQUID_FROST -> "LIQUID_FROST"
                ThemeOption.CYBER_NEON -> "CYBER_NEON"
                ThemeOption.LIGHT -> "LIGHT"
                ThemeOption.DARK -> "DARK"
            }
        }
    }

    suspend fun setKeyShape(shape: KeyShapeOption) {
        context.dataStore.edit { it[KEY_KEY_SHAPE] = shape.name }
    }

    suspend fun setLanguage(language: KeyboardLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setTranslationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_TRANSLATION_ENABLED] = enabled }
    }

    suspend fun setTranslationLiveMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_TRANSLATION_LIVE_MODE] = enabled }
    }

    suspend fun setTranslationLanguages(source: String, target: String) {
        context.dataStore.edit {
            it[KEY_TRANSLATION_SOURCE] = source
            it[KEY_TRANSLATION_TARGET] = target
        }
    }

    suspend fun setFontSize(size: Float) {
        val clamped = size.coerceIn(12f, 24f)
        context.dataStore.edit { it[KEY_FONT_SIZE] = clamped }
    }

    suspend fun setEmojiSize(size: Float) {
        val clamped = size.coerceIn(18f, 36f)
        context.dataStore.edit { it[KEY_EMOJI_SIZE] = clamped }
    }

    suspend fun setCustomPrimaryColor(color: Long) {
        context.dataStore.edit { it[KEY_CUSTOM_COLOR] = color.toString() }
    }

    suspend fun setCustomBackgroundColor(color: Long) {
        context.dataStore.edit { it[KEY_CUSTOM_BG_COLOR] = color.toString() }
    }

    suspend fun setCustomKeyColor(color: Long) {
        context.dataStore.edit { it[KEY_CUSTOM_KEY_COLOR] = color.toString() }
    }

    suspend fun setCustomFontColor(color: Long) {
        context.dataStore.edit { it[KEY_CUSTOM_FONT_COLOR] = color.toString() }
    }

    suspend fun setCustomColors(bg: Long, key: Long, font: Long, primary: Long? = null) {
        context.dataStore.edit {
            it[KEY_CUSTOM_BG_COLOR] = bg.toString()
            it[KEY_CUSTOM_KEY_COLOR] = key.toString()
            it[KEY_CUSTOM_FONT_COLOR] = font.toString()
            if (primary != null) {
                it[KEY_CUSTOM_COLOR] = primary.toString()
            }
        }
    }

    suspend fun setThemePreset(preset: String) {
        context.dataStore.edit {
            it[KEY_THEME_PRESET] = preset
            val mappedOption = when (preset) {
                "DYNAMIC" -> ThemeOption.DYNAMIC
                "MATERIAL_YOU" -> ThemeOption.MATERIAL_YOU
                "MIDNIGHT_OLED" -> ThemeOption.AMOLED
                "LIQUID_FROST" -> ThemeOption.LIQUID_FROST
                "CYBER_NEON" -> ThemeOption.CYBER_NEON
                "LIGHT" -> ThemeOption.LIGHT
                "DARK" -> ThemeOption.DARK
                else -> null
            }
            if (mappedOption != null) {
                it[KEY_THEME] = mappedOption.name
            }
        }
    }

    suspend fun setVoiceContinuous(enabled: Boolean) {
        context.dataStore.edit { it[KEY_VOICE_CONTINUOUS] = enabled }
    }

    suspend fun setGestureTyping(enabled: Boolean) {
        context.dataStore.edit { it[KEY_GESTURE_TYPING] = enabled }
    }

    suspend fun setSpellCheck(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SPELL_CHECK] = enabled }
    }

    suspend fun setGrammarCheck(enabled: Boolean) {
        context.dataStore.edit { it[KEY_GRAMMAR_CHECK] = enabled }
    }

    suspend fun setSmartCompose(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SMART_COMPOSE] = enabled }
    }

    suspend fun setBlockOffensiveWords(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BLOCK_OFFENSIVE] = enabled }
    }

    suspend fun setSuggestionStripEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SUGGESTION_STRIP] = enabled }
    }

    suspend fun setNextWordSuggestions(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NEXT_WORD_SUGGESTIONS] = enabled }
    }

    suspend fun setSuggestContacts(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SUGGEST_CONTACTS] = enabled }
    }

    suspend fun setSmartReplies(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SMART_REPLIES] = enabled }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        val clean = emoji.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_RECENT_EMOJIS]
                ?.split('\u001F')
                ?.filter { it.isNotBlank() }
                ?.ifEmpty { DEFAULT_RECENT_EMOJIS }
                ?: DEFAULT_RECENT_EMOJIS
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(32)
            prefs[KEY_RECENT_EMOJIS] = updated.joinToString("\u001F")
        }
    }

    suspend fun setEmojiSkinTone(baseEmoji: String, variantEmoji: String) {
        val cleanBase = baseEmoji.trim()
        val cleanVariant = variantEmoji.trim()
        if (cleanBase.isEmpty() || cleanVariant.isEmpty()) return
        context.dataStore.edit { prefs ->
            val map = prefs[KEY_EMOJI_SKIN_TONES]
                ?.split('\u001F')
                ?.mapNotNull { entry ->
                    val parts = entry.split('\u001E')
                    if (parts.size == 2) parts[0] to parts[1] else null
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()
            map[cleanBase] = cleanVariant
            prefs[KEY_EMOJI_SKIN_TONES] = map.entries.joinToString("\u001F") { "${it.key}\u001E${it.value}" }
        }
    }
}

private val DEFAULT_RECENT_EMOJIS = listOf(
    "😀", "😂", "🔥", "❤️", "👍", "🙏", "🎉", "✨",
    "😊", "😎", "😍", "🥳", "🚀", "💡", "🍕", "☕️"
)
