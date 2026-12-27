package com.razor.keyboard.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ClipboardItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)

class ClipboardHistoryManager(private val context: Context) {

    private val clipboardManager: ClipboardManager? =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private val _clips = MutableStateFlow<List<ClipboardItem>>(emptyList())
    val clips: StateFlow<List<ClipboardItem>> = _clips.asStateFlow()

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        readPrimaryClip()
    }

    init {
        clipboardManager?.addPrimaryClipChangedListener(clipListener)
        readPrimaryClip()
    }

    private fun readPrimaryClip() {
        try {
            val clip = clipboardManager?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                if (!text.isNullOrEmpty()) {
                    addClip(text)
                }
            }
        } catch (_: Exception) {
            // Android 10+ background clipboard restrictions handled gracefully
        }
    }

    fun addClip(text: String) {
        val current = _clips.value.toMutableList()
        // If already top, skip
        if (current.firstOrNull()?.text == text) return

        // Remove previous duplicate if present and not pinned
        current.removeAll { it.text == text && !it.isPinned }
        current.add(0, ClipboardItem(text = text))

        // Retain max 25 items
        if (current.size > 25) {
            val pinned = current.filter { it.isPinned }
            val unpinned = current.filter { !it.isPinned }.take(25 - pinned.size)
            _clips.value = (pinned + unpinned).sortedByDescending { it.timestamp }
        } else {
            _clips.value = current
        }
    }

    fun togglePin(id: String) {
        _clips.value = _clips.value.map {
            if (it.id == id) it.copy(isPinned = !it.isPinned) else it
        }.sortedWith(compareByDescending<ClipboardItem> { it.isPinned }.thenByDescending { it.timestamp })
    }

    fun updateClip(id: String, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        _clips.value = _clips.value.map {
            if (it.id == id) it.copy(text = trimmed, timestamp = System.currentTimeMillis()) else it
        }
    }

    fun deleteClip(id: String) {
        _clips.value = _clips.value.filterNot { it.id == id }
    }

    fun clearAll() {
        _clips.value = _clips.value.filter { it.isPinned }
    }

    fun copyToClipboard(text: String) {
        try {
            val clip = ClipData.newPlainText("Razor Keyboard", text)
            clipboardManager?.setPrimaryClip(clip)
        } catch (_: Exception) {
        }
    }

    fun cleanup() {
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
    }
}
