package com.razor.keyboard

import com.razor.keyboard.data.DictionaryEngine
import com.razor.keyboard.data.KeyShapeOption
import com.razor.keyboard.data.ThemeOption
import com.razor.keyboard.data.TranslationEngine
import com.razor.keyboard.ui.keyboard.ShiftState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testShiftStateMachine() {
        var state = ShiftState.OFF
        assertEquals(false, state.isShifted())

        state = state.toggle()
        assertEquals(ShiftState.ONCE, state)
        assertEquals(true, state.isShifted())

        state = state.toggle()
        assertEquals(ShiftState.CAPS_LOCK, state)
        assertEquals(true, state.isShifted())

        state = state.toggle()
        assertEquals(ShiftState.OFF, state)
        assertEquals(false, state.isShifted())
    }

    @Test
    fun testShiftOnCharacterTyped() {
        var state = ShiftState.ONCE
        state = state.onCharacterTyped()
        assertEquals(ShiftState.OFF, state)

        state = ShiftState.CAPS_LOCK
        state = state.onCharacterTyped()
        assertEquals(ShiftState.CAPS_LOCK, state)
    }

    @Test
    fun testDictionarySuggestions() = runBlocking {
        val engine = DictionaryEngine()
        val suggestions = engine.getSuggestions("kil")
        assertTrue(suggestions.isNotEmpty() || engine.getSuggestions("th").isNotEmpty())
    }

    @Test
    fun testTranslationEngineOfflinePhrase() = runBlocking {
        val engine = TranslationEngine()
        val spanish = engine.translate("hello", "en", "es")
        assertEquals("hola", spanish.lowercase())

        val french = engine.translate("thank you", "en", "fr")
        assertEquals("merci", french.lowercase())
    }

    @Test
    fun testTranslationLanguageDetection() {
        val engine = TranslationEngine()
        assertEquals("es", engine.detectLanguage("hola amigo"))
        assertEquals("de", engine.detectLanguage("schön"))
        assertEquals("en", engine.detectLanguage("hello world"))
    }

    @Test
    fun testKeyShapeOptions() {
        assertEquals(8, KeyShapeOption.ROUNDED.radiusDp)
        assertEquals(24, KeyShapeOption.PILL.radiusDp)
        assertEquals(2, KeyShapeOption.SQUARE.radiusDp)
        assertEquals(14, KeyShapeOption.SQUIRCLE.radiusDp)
    }

    @Test
    fun testThemeOptions() {
        assertTrue(ThemeOption.values().contains(ThemeOption.AMOLED))
        assertTrue(ThemeOption.values().contains(ThemeOption.CYBER_NEON))
        assertTrue(ThemeOption.values().contains(ThemeOption.MATERIAL_YOU))
    }

    @Test
    fun testDictionaryEngineAutoCorrection() = runBlocking {
        val engine = DictionaryEngine()
        // Test common typo correction
        val correctedTeh = engine.getAutoCorrection("teh")
        assertEquals("the", correctedTeh)

        val correctedAdn = engine.getAutoCorrection("adn")
        assertEquals("and", correctedAdn)
    }

    @Test
    fun testDictionaryEngineUserLearning() = runBlocking {
        val engine = DictionaryEngine()
        engine.learnWord("killabeast")
        val suggestions = engine.getSuggestions("killa", limit = 5)
        assertTrue(suggestions.contains("killabeast") || suggestions.contains("killa"))

        // Sync learned words set
        engine.syncLearnedWords(setOf("supercustomword"))
        val customSuggestions = engine.getSuggestions("super", limit = 5)
        assertTrue(customSuggestions.contains("supercustomword"))
    }

    @Test
    fun testVoiceStateSealedClass() {
        val idle = com.razor.keyboard.speech.VoiceState.Idle
        val listening = com.razor.keyboard.speech.VoiceState.Listening
        val success = com.razor.keyboard.speech.VoiceState.Success("Hello World")
        val error = com.razor.keyboard.speech.VoiceState.Error("Mic permission required")

        assertEquals("Hello World", success.text)
        assertEquals("Mic permission required", error.message)
        assertTrue(idle is com.razor.keyboard.speech.VoiceState.Idle)
        assertTrue(listening is com.razor.keyboard.speech.VoiceState.Listening)
    }

    @Test
    fun testEmojiSkinToneVariantsAndStripping() {
        val wave = "👋"
        assertTrue(com.razor.keyboard.data.EmojiDataSource.supportsSkinTone(wave))
        val variants = com.razor.keyboard.data.EmojiDataSource.getSkinToneVariants(wave)
        assertEquals(6, variants.size)
        assertEquals("👋", variants[0])
        assertEquals("👋🏻", variants[1])
        assertEquals("👋🏿", variants[5])
        assertEquals("👋", com.razor.keyboard.data.EmojiDataSource.stripSkinTone("👋🏽"))

        // Verify variation selector U+FE0F is stripped before appending skin tone modifier
        val victory = "✌️"
        assertTrue(com.razor.keyboard.data.EmojiDataSource.supportsSkinTone(victory))
        val lightVictory = com.razor.keyboard.data.EmojiDataSource.applySkinTone(
            victory,
            com.razor.keyboard.data.EmojiDataSource.EmojiSkinTone.LIGHT
        )
        assertEquals("✌🏻", lightVictory)
        assertEquals("✌️", com.razor.keyboard.data.EmojiDataSource.stripSkinTone(lightVictory))
    }

    @Test
    fun testDirectInternalTypingRouting() {
        val vm = com.razor.keyboard.ui.keyboard.KeyboardViewModel()
        vm.openSubPanel(com.razor.keyboard.ui.keyboard.ActiveSubPanel.TRANSLATION)
        assertEquals(com.razor.keyboard.ui.keyboard.InternalInputTarget.TRANSLATION, vm.internalInputTarget)

        vm.appendInternalText("hola")
        vm.appendInternalText(" ")
        vm.appendInternalText("mun")
        assertEquals("hola mun", vm.translationInputState.value)

        vm.replaceLastWordInternalText("mundo", autoSpacing = false)
        assertEquals("hola mundo", vm.translationInputState.value)

        vm.backspaceInternalText()
        assertEquals("hola mund", vm.translationInputState.value)

        vm.deleteLastWordInternalText()
        assertEquals("hola ", vm.translationInputState.value)

        vm.internalInputTarget = com.razor.keyboard.ui.keyboard.InternalInputTarget.EMOJI_SEARCH
        vm.appendInternalText("fire")
        assertEquals("fire", vm.emojiSearchState.value)

        vm.submitInternalInputAction()
        assertEquals(com.razor.keyboard.ui.keyboard.InternalInputTarget.NONE, vm.internalInputTarget)
    }

    @Test
    fun testDynamicThemeOptionExists() {
        assertTrue(ThemeOption.values().contains(ThemeOption.DYNAMIC))
        assertEquals("Dynamic", ThemeOption.DYNAMIC.displayName)
    }

    @Test
    fun testSpellingAndGrammarDetection() {
        val engine = DictionaryEngine()
        val misspelled = engine.findMisspelledRanges("hello wrldz today")
        assertEquals(1, misspelled.size)
        assertEquals("wrldz", "hello wrldz today".substring(misspelled[0]))

        val grammar = engine.findGrammarRanges("i saw a apple in the the park")
        assertTrue(grammar.size >= 3)
    }

    @Test
    fun testSuggestionsContactsNextWordSmartComposeAndReplies() = runBlocking {
        val engine = DictionaryEngine()
        engine.syncContactNames(setOf("Zara Vance"))

        val withContacts = engine.getSuggestions("zar", limit = 3, blockOffensive = true, includeContacts = true)
        assertTrue(withContacts.contains("Zara"))

        val withoutContacts = engine.getSuggestions("zar", limit = 3, blockOffensive = true, includeContacts = false)
        assertTrue(!withoutContacts.contains("Zara"))

        val nextWords = engine.getNextWordSuggestions("thank", limit = 3, blockOffensive = true)
        assertTrue(nextWords.contains("you"))

        assertEquals("way", engine.getSmartComposeSuggestion("on my "))
        assertTrue(engine.getSmartReplies("How are you?").isNotEmpty())
        assertTrue(engine.isOffensive("shit"))
    }
}
