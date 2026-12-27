package com.razor.keyboard.ui.keyboard

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

enum class InternalInputTarget {
    NONE,
    TRANSLATION,
    EMOJI_SEARCH,
    GIF_SEARCH,
    CLIPBOARD_EDIT
}

class KeyboardViewModel : ViewModel() {
    var keyboardMode by mutableStateOf(KeyboardMode.ALPHA)
    var shiftState by mutableStateOf(ShiftState.OFF)
    var activeSubPanel by mutableStateOf(ActiveSubPanel.NONE)
    var inputSessionId by mutableIntStateOf(0)

    // Direct typing target & local Compose MutableState<String> bindings (disconnected from external IME traps)
    var internalInputTarget by mutableStateOf(InternalInputTarget.NONE)
    val translationInputState: MutableState<String> = mutableStateOf("")
    val emojiSearchState: MutableState<String> = mutableStateOf("")
    val gifSearchState: MutableState<String> = mutableStateOf("")
    val clipboardEditState: MutableState<String> = mutableStateOf("")
    var clipboardEditItemId by mutableStateOf<String?>(null)

    // Signals emitted when Enter / Action key is tapped during internal typing
    var translationSubmitSignal by mutableIntStateOf(0)
        private set
    var gifSearchSubmitSignal by mutableIntStateOf(0)
        private set
    var clipboardEditSubmitSignal by mutableIntStateOf(0)
        private set

    var customBgColor by mutableStateOf<Long?>(null)
    var customKeyColor by mutableStateOf<Long?>(null)
    var customFontColor by mutableStateOf<Long?>(null)

    fun applyCustomColors(bg: Long, key: Long, font: Long) {
        customBgColor = bg
        customKeyColor = key
        customFontColor = font
    }

    fun notifyInputFieldChanged() {
        inputSessionId++
    }

    fun openSubPanel(panel: ActiveSubPanel) {
        activeSubPanel = panel
        internalInputTarget = when (panel) {
            ActiveSubPanel.TRANSLATION -> InternalInputTarget.TRANSLATION
            else -> InternalInputTarget.NONE
        }
    }

    fun closeSubPanel() {
        activeSubPanel = ActiveSubPanel.NONE
        internalInputTarget = InternalInputTarget.NONE
        clipboardEditItemId = null
    }

    fun startClipboardEdit(clipId: String, initialText: String) {
        clipboardEditItemId = clipId
        clipboardEditState.value = initialText
        internalInputTarget = InternalInputTarget.CLIPBOARD_EDIT
    }

    fun cancelClipboardEdit() {
        clipboardEditItemId = null
        if (internalInputTarget == InternalInputTarget.CLIPBOARD_EDIT) {
            internalInputTarget = InternalInputTarget.NONE
        }
    }

    fun activeInternalText(): String {
        return when (internalInputTarget) {
            InternalInputTarget.TRANSLATION -> translationInputState.value
            InternalInputTarget.EMOJI_SEARCH -> emojiSearchState.value
            InternalInputTarget.GIF_SEARCH -> gifSearchState.value
            InternalInputTarget.CLIPBOARD_EDIT -> clipboardEditState.value
            InternalInputTarget.NONE -> ""
        }
    }

    private fun updateActiveInternalText(updated: String) {
        when (internalInputTarget) {
            InternalInputTarget.TRANSLATION -> translationInputState.value = updated
            InternalInputTarget.EMOJI_SEARCH -> emojiSearchState.value = updated
            InternalInputTarget.GIF_SEARCH -> gifSearchState.value = updated
            InternalInputTarget.CLIPBOARD_EDIT -> clipboardEditState.value = updated
            InternalInputTarget.NONE -> Unit
        }
    }

    fun appendInternalText(text: String) {
        updateActiveInternalText(activeInternalText() + text)
    }

    fun backspaceInternalText() {
        val current = activeInternalText()
        if (current.isNotEmpty()) {
            // Drop cleanly by Unicode code point boundary when possible (handles surrogate pairs)
            val prevOffset = Character.offsetByCodePoints(current, current.length, -1)
            updateActiveInternalText(current.substring(0, prevOffset))
        }
    }

    fun deleteLastWordInternalText() {
        val current = activeInternalText()
        if (current.isEmpty()) return
        val trimmed = current.trimEnd()
        val lastSep = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t', '.', ',', '!', '?'))
        val updated = if (lastSep == -1) "" else trimmed.substring(0, lastSep + 1)
        updateActiveInternalText(updated)
    }

    fun replaceLastWordInternalText(word: String, autoSpacing: Boolean) {
        val current = activeInternalText()
        val prefixWithoutPartialWord = current.dropLastWhile { it.isLetterOrDigit() }
        val payload = if (autoSpacing) "$word " else word
        updateActiveInternalText(prefixWithoutPartialWord + payload)
    }

    fun submitInternalInputAction() {
        when (internalInputTarget) {
            InternalInputTarget.TRANSLATION -> {
                translationSubmitSignal++
            }
            InternalInputTarget.EMOJI_SEARCH -> {
                internalInputTarget = InternalInputTarget.NONE
            }
            InternalInputTarget.GIF_SEARCH -> {
                gifSearchSubmitSignal++
                internalInputTarget = InternalInputTarget.NONE
            }
            InternalInputTarget.CLIPBOARD_EDIT -> {
                clipboardEditSubmitSignal++
            }
            InternalInputTarget.NONE -> Unit
        }
    }

    fun reset() {
        keyboardMode = KeyboardMode.ALPHA
        shiftState = ShiftState.OFF
        activeSubPanel = ActiveSubPanel.NONE
        internalInputTarget = InternalInputTarget.NONE
        clipboardEditItemId = null
    }
}
