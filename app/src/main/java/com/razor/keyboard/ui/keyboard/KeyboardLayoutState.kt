package com.razor.keyboard.ui.keyboard

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK;

    fun isShifted(): Boolean = this == ONCE || this == CAPS_LOCK

    fun toggle(): ShiftState {
        return when (this) {
            OFF -> ONCE
            ONCE -> CAPS_LOCK
            CAPS_LOCK -> OFF
        }
    }

    fun onCharacterTyped(): ShiftState {
        return if (this == ONCE) OFF else this
    }
}

enum class KeyboardMode {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2
}

enum class ActiveSubPanel {
    NONE,
    CLIPBOARD,
    MEDIA_EMOJI,
    MEDIA_GIF,
    SETTINGS,
    TRANSLATION
}
