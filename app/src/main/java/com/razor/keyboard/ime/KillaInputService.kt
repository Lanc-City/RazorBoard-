package com.razor.keyboard.ime

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.razor.keyboard.data.ClipboardHistoryManager
import com.razor.keyboard.data.DictionaryEngine
import com.razor.keyboard.data.KeyboardPreferences
import com.razor.keyboard.data.KeyboardSettings
import com.razor.keyboard.data.TranslationEngine
import com.razor.keyboard.speech.SpeechRecognitionManager
import com.razor.keyboard.speech.VoiceState
import com.razor.keyboard.ui.keyboard.InternalInputTarget
import com.razor.keyboard.ui.keyboard.KeyboardScreen
import com.razor.keyboard.ui.keyboard.KeyboardViewModel
import com.razor.keyboard.ui.theme.KillaKeyboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class KillaInputService : android.inputmethodservice.InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        private const val FEEDBACK_HAPTIC = 1
        private const val FEEDBACK_SOUND = 2
        private const val FEEDBACK_TICK = 4
    }

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val feedbackDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val feedbackChannel = Channel<Int>(Channel.CONFLATED)

    private val editVersion = AtomicLong(0L)
    private var autoCorrectJob: Job? = null

    private val _suggestionRefreshSignal = MutableSharedFlow<Unit>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val suggestionRefreshSignal = _suggestionRefreshSignal.asSharedFlow()

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val viewModel = KeyboardViewModel()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    lateinit var preferences: KeyboardPreferences
        private set
    lateinit var dictionaryEngine: DictionaryEngine
        private set
    lateinit var clipboardHistoryManager: ClipboardHistoryManager
        private set
    lateinit var translationEngine: TranslationEngine
        private set
    lateinit var speechManager: SpeechRecognitionManager
        private set

    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null
    private var clickVibrationEffect: VibrationEffect? = null
    private var tickVibrationEffect: VibrationEffect? = null

    // Track cursor accumulation for spacebar trackpad
    private var trackpadAccumulator = 0f
    private val trackpadStepPx = 40f

    private fun installViewTreeOwners(targetView: View?) {
        targetView?.let { view ->
            view.setViewTreeLifecycleOwner(this)
            view.setViewTreeSavedStateRegistryOwner(this)
            view.setViewTreeViewModelStoreOwner(this)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        preferences = KeyboardPreferences(applicationContext)
        dictionaryEngine = DictionaryEngine()
        clipboardHistoryManager = ClipboardHistoryManager(applicationContext)
        translationEngine = TranslationEngine()
        speechManager = SpeechRecognitionManager(applicationContext).apply {
            onResultReceived = { spokenText ->
                val ic = currentInputConnection
                if (ic != null && spokenText.isNotBlank()) {
                    editVersion.incrementAndGet()
                    ic.beginBatchEdit()
                    try {
                        ic.commitText("$spokenText ", 1)
                    } finally {
                        ic.endBatchEdit()
                    }
                    requestSuggestionRefresh()
                }
            }
        }

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            clickVibrationEffect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            tickVibrationEffect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            clickVibrationEffect = VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE)
            tickVibrationEffect = VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE)
        }

        // Dedicated non-blocking IO worker for haptics and sound effects
        serviceScope.launch(feedbackDispatcher) {
            for (flags in feedbackChannel) {
                dispatchFeedbackNow(flags)
            }
        }

        // Collect learned words and sync with dictionary engine
        serviceScope.launch(Dispatchers.IO) {
            preferences.learnedWordsFlow.collect { learnedWords ->
                dictionaryEngine.syncLearnedWords(learnedWords)
            }
        }
        requestSuggestionRefresh()
    }

    override fun onConfigureWindow(win: Window, isFullscreen: Boolean, isCandidatesOnly: Boolean) {
        super.onConfigureWindow(win, isFullscreen, isCandidatesOnly)
        installViewTreeOwners(win.decorView)
    }

    override fun onCreateInputView(): View {
        installViewTreeOwners(window?.window?.decorView)

        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            installViewTreeOwners(this)

            setContent {
                val settings by preferences.settingsFlow.collectAsState(initial = KeyboardSettings())
                KillaKeyboardTheme(
                    themeOption = settings.theme,
                    themePreset = settings.themePreset,
                    customPrimaryColor = settings.customPrimaryColor,
                    customBackgroundColor = viewModel.customBgColor ?: settings.customBackgroundColor,
                    customKeyColor = viewModel.customKeyColor ?: settings.customKeyColor,
                    customFontColor = viewModel.customFontColor ?: settings.customFontColor
                ) {
                    KeyboardScreen(
                        viewModel = viewModel,
                        service = this@KillaInputService
                    )
                }
            }
        }
    }

    fun launchVoiceInput() {
        if (speechManager.voiceState.value is VoiceState.Listening) {
            speechManager.stopListening()
            return
        }

        if (speechManager.hasRecordAudioPermission() && speechManager.isRecognitionAvailable()) {
            serviceScope.launch {
                val settings = preferences.settingsFlow.first()
                speechManager.startListening(settings.voiceContinuousEnabled)
            }
        } else {
            VoiceInputActivity.onVoiceResultCallback = { spokenText ->
                val ic = currentInputConnection
                if (ic != null && spokenText.isNotBlank()) {
                    ic.beginBatchEdit()
                    try {
                        ic.commitText("$spokenText ", 1)
                    } finally {
                        ic.endBatchEdit()
                    }
                }
            }
            val intent = Intent(this, VoiceInputActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            }
            startActivity(intent)
        }
    }

    fun stopVoiceInput() {
        speechManager.stopListening()
    }

    fun openFullSettings() {
        stopVoiceInput()
        val intent = Intent(this, com.razor.keyboard.MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    fun dismissKeyboard() {
        stopVoiceInput()
        requestHideSelf(0)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        // Never auto-resume an old mic session when the keyboard opens
        stopVoiceInput()
        viewModel.reset()
        viewModel.notifyInputFieldChanged()
        requestSuggestionRefresh()
        installViewTreeOwners(window?.window?.decorView)
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    override fun onWindowHidden() {
        stopVoiceInput()
        super.onWindowHidden()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopVoiceInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        stopVoiceInput()
        super.onFinishInput()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        stopVoiceInput()
        super.onStartInput(attribute, restarting)
        trackpadAccumulator = 0f
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()
        viewModel.notifyInputFieldChanged()
        requestSuggestionRefresh()
    }

    fun shouldAutoCapitalize(): Boolean {
        val ic = currentInputConnection ?: return true
        val text = ic.getTextBeforeCursor(4, 0)?.toString() ?: return true
        if (text.isEmpty()) return true
        val trimmed = text.trimEnd(' ', '\t')
        if (trimmed.isEmpty()) return true
        val lastChar = trimmed.last()
        return lastChar == '.' || lastChar == '?' || lastChar == '!' || lastChar == '\n'
    }

    fun requestSuggestionRefresh() {
        _suggestionRefreshSignal.tryEmit(Unit)
    }

    fun handleKeyPress(text: String, isHaptic: Boolean, isSound: Boolean, settings: KeyboardSettings) {
        // Non-blocking feedback queued off the main thread
        performFeedback(isHaptic, isSound)
        val currentVersion = editVersion.incrementAndGet()

        // Direct typing mode for Translation, Emoji Search, GIF Search, and Clipboard Edit
        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.appendInternalText(text)
            requestSuggestionRefresh()
            return
        }

        val ic: InputConnection = currentInputConnection ?: return

        val isPunctuation = text == "." || text == "," || text == "!" || text == "?"
        val isSeparator = text == " " || isPunctuation
        val commitPayload = if (settings.autoSpacingEnabled && isPunctuation) "$text " else text

        // Instant character commitment on ACTION_DOWN without blocking on dictionary lookups
        ic.beginBatchEdit()
        try {
            ic.commitText(commitPayload, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()

        // Offload auto-correction & word learning asynchronously to Dispatchers.IO
        if (isSeparator && (settings.autoCorrectionEnabled || settings.userLearningEnabled)) {
            autoCorrectJob?.cancel()
            autoCorrectJob = serviceScope.launch(Dispatchers.IO) {
                val rawBefore = ic.getTextBeforeCursor(40 + commitPayload.length, 0)?.toString()
                    ?: return@launch
                if (!rawBefore.endsWith(commitPayload)) return@launch

                val textBeforeSep = rawBefore.dropLast(commitPayload.length)
                val lastWord = textBeforeSep.takeLastWhile { it.isLetter() }
                if (lastWord.length < 2) return@launch

                if (settings.autoCorrectionEnabled) {
                    val corrected = dictionaryEngine.evaluateAutoCorrectionAsync(
                        word = lastWord,
                        blockOffensive = settings.blockOffensiveWords
                    )
                    if (corrected != null && !corrected.equals(lastWord, ignoreCase = true)) {
                        withContext(Dispatchers.Main.immediate) {
                            val activeIc = currentInputConnection ?: return@withContext
                            if (editVersion.get() == currentVersion) {
                                val expectedSuffix = "$lastWord$commitPayload"
                                val verifyBefore = activeIc.getTextBeforeCursor(expectedSuffix.length, 0)?.toString()
                                if (verifyBefore == expectedSuffix) {
                                    activeIc.beginBatchEdit()
                                    try {
                                        activeIc.deleteSurroundingText(expectedSuffix.length, 0)
                                        activeIc.commitText("$corrected$commitPayload", 1)
                                    } finally {
                                        activeIc.endBatchEdit()
                                    }
                                    editVersion.incrementAndGet()
                                    requestSuggestionRefresh()
                                }
                            }
                        }
                        if (settings.userLearningEnabled) {
                            dictionaryEngine.learnWord(corrected)
                            preferences.addLearnedWord(corrected)
                        }
                        return@launch
                    }
                }

                if (settings.userLearningEnabled) {
                    dictionaryEngine.learnWord(lastWord)
                    preferences.addLearnedWord(lastWord)
                }
            }
        }
    }

    /**
     * Replaces the single character committed on ACTION_DOWN when a stationary long-press fires.
     */
    fun replaceLastCharWithSymbol(symbol: String, isHaptic: Boolean, isSound: Boolean) {
        if (isHaptic) performHapticTick()
        if (isSound) performFeedback(isHaptic = false, isSound = true)
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.backspaceInternalText()
            viewModel.appendInternalText(symbol)
            requestSuggestionRefresh()
            return
        }

        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(symbol, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    /**
     * Removes the transient space committed on Spacebar ACTION_DOWN when the user transitions
     * into Spacebar Trackpad drag mode on ACTION_MOVE.
     */
    fun removeTransientSpaceForTrackpad() {
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            if (viewModel.activeInternalText().endsWith(" ")) {
                viewModel.backspaceInternalText()
                requestSuggestionRefresh()
            }
            return
        }

        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(1, 0)?.toString()
        if (before == " ") {
            ic.beginBatchEdit()
            try {
                ic.deleteSurroundingText(1, 0)
            } finally {
                ic.endBatchEdit()
            }
            requestSuggestionRefresh()
        }
    }

    fun commitExternalText(
        text: String,
        isHaptic: Boolean,
        isSound: Boolean,
        appendTrailingSpace: Boolean = false
    ) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        val ic: InputConnection = currentInputConnection ?: return
        val payload = if (appendTrailingSpace) "$text " else text
        ic.beginBatchEdit()
        try {
            ic.commitText(payload, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    fun handleDelete(isHaptic: Boolean, isSound: Boolean) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.backspaceInternalText()
            requestSuggestionRefresh()
            return
        }
        val ic: InputConnection = currentInputConnection ?: return

        ic.beginBatchEdit()
        try {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    fun handleDeleteWord(isHaptic: Boolean, isSound: Boolean) {
        if (isHaptic) performHapticTick()
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.deleteLastWordInternalText()
            requestSuggestionRefresh()
            return
        }
        val ic: InputConnection = currentInputConnection ?: return

        ic.beginBatchEdit()
        try {
            val textBefore = ic.getTextBeforeCursor(60, 0)?.toString() ?: ""
            if (textBefore.isNotEmpty()) {
                val trimmed = textBefore.trimEnd()
                val spacesToDelete = textBefore.length - trimmed.length
                val lastWordIndex = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t', '.', ',', '!', '?'))
                val wordCharsToDelete = if (lastWordIndex == -1) {
                    trimmed.length
                } else {
                    trimmed.length - (lastWordIndex + 1)
                }
                val totalDelete = spacesToDelete + maxOf(1, wordCharsToDelete)
                ic.deleteSurroundingText(totalDelete, 0)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    fun handleEnter(isHaptic: Boolean, isSound: Boolean) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.submitInternalInputAction()
            requestSuggestionRefresh()
            return
        }
        val ic: InputConnection = currentInputConnection ?: return

        val info = currentInputEditorInfo
        if (info != null && info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0) {
            val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
                requestSuggestionRefresh()
                return
            }
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        requestSuggestionRefresh()
    }

    fun handleSpacebarTrackpadDrag(dragAmountPx: Float) {
        trackpadAccumulator += dragAmountPx
        val steps = (trackpadAccumulator / trackpadStepPx).toInt()
        if (steps != 0) {
            trackpadAccumulator -= steps * trackpadStepPx
            moveCursorBy(steps)
            performHapticTick()
        }
    }

    fun moveCursorBy(step: Int) {
        val ic: InputConnection = currentInputConnection ?: return
        try {
            val before = ic.getTextBeforeCursor(1000, 0) ?: ""
            val after = ic.getTextAfterCursor(1000, 0) ?: ""
            val currentPos = before.length
            val maxPos = before.length + after.length
            val targetPos = (currentPos + step).coerceIn(0, maxPos)
            ic.setSelection(targetPos, targetPos)
            requestSuggestionRefresh()
        } catch (_: Exception) {
            if (step > 0) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))
            }
        }
    }

    fun commitSuggestion(word: String, isHaptic: Boolean, isSound: Boolean, autoSpacing: Boolean = true) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.replaceLastWordInternalText(word, autoSpacing)
            requestSuggestionRefresh()
            return
        }
        val ic: InputConnection = currentInputConnection ?: return

        ic.beginBatchEdit()
        try {
            val before = ic.getTextBeforeCursor(50, 0)?.toString() ?: ""
            val lastWord = before.takeLastWhile { it.isLetterOrDigit() }
            if (lastWord.isNotEmpty()) {
                ic.deleteSurroundingText(lastWord.length, 0)
            }
            val textToCommit = if (autoSpacing) "$word " else word
            ic.commitText(textToCommit, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
        recordLearnedWord(word)
    }

    /**
     * Commits a glided word after replacing the single starting character committed on ACTION_DOWN.
     */
    fun commitGlidedWord(
        word: String,
        replacePrecedingChars: Int = 1,
        isHaptic: Boolean,
        isSound: Boolean,
        autoSpacing: Boolean = true
    ) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        autoCorrectJob?.cancel()

        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            repeat(replacePrecedingChars) { viewModel.backspaceInternalText() }
            val payload = if (autoSpacing) "$word " else word
            viewModel.appendInternalText(payload)
            requestSuggestionRefresh()
            return
        }

        val ic: InputConnection = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            if (replacePrecedingChars > 0) {
                val before = ic.getTextBeforeCursor(replacePrecedingChars, 0)?.toString() ?: ""
                if (before.length == replacePrecedingChars && before.all { it.isLetter() }) {
                    ic.deleteSurroundingText(replacePrecedingChars, 0)
                }
            }
            val textToCommit = if (autoSpacing) "$word " else word
            ic.commitText(textToCommit, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
        recordLearnedWord(word)
    }

    fun recordLearnedWord(word: String) {
        val trimmed = word.trim()
        if (trimmed.length in 2..30 && trimmed.all { it.isLetter() }) {
            serviceScope.launch(Dispatchers.IO) {
                dictionaryEngine.learnWord(trimmed)
                preferences.addLearnedWord(trimmed)
            }
        }
    }

    fun commitGifContent(gifUrl: String, title: String) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        val supportedMimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val acceptsGif = supportedMimeTypes.any { ClipDescription.compareMimeTypes(it, "image/gif") }

        if (acceptsGif) {
            try {
                val contentUri = Uri.parse(gifUrl)
                val description = ClipDescription(title, arrayOf("image/gif"))
                val inputContentInfo = InputContentInfoCompat(
                    contentUri,
                    description,
                    null
                )

                var flags = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                    flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                }

                val committed = InputConnectionCompat.commitContent(
                    ic,
                    editorInfo,
                    inputContentInfo,
                    flags,
                    null
                )
                if (!committed) {
                    // Fallback to text link
                    ic.commitText(gifUrl, 1)
                }
            } catch (_: Exception) {
                ic.commitText(gifUrl, 1)
            }
        } else {
            // Target app does not accept image/gif content, commit URL
            ic.commitText(gifUrl, 1)
        }
    }

    fun commitEmojiFromStrip(emoji: String, isHaptic: Boolean, isSound: Boolean) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace()
            val payload = if (needsLeadingSpace) " $emoji " else "$emoji "
            ic.commitText(payload, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    fun commitEmojiKitchenSticker(
        leftEmoji: String,
        rightEmoji: String,
        fallbackText: String,
        accentArgb: Long,
        isHaptic: Boolean,
        isSound: Boolean
    ) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo

        val acceptsPng = if (editorInfo != null) {
            EditorInfoCompat.getContentMimeTypes(editorInfo).any {
                ClipDescription.compareMimeTypes(it, "image/png") ||
                    ClipDescription.compareMimeTypes(it, "image/*")
            }
        } else false

        if (acceptsPng && editorInfo != null) {
            try {
                val stickerUri = com.razor.keyboard.ui.media.EmojiKitchenBitmapGenerator.generateStickerUri(
                    context = applicationContext,
                    leftEmoji = leftEmoji,
                    rightEmoji = rightEmoji,
                    accentArgb = accentArgb
                )
                if (stickerUri != null) {
                    val description = ClipDescription("Emoji Kitchen Mashup", arrayOf("image/png"))
                    val info = InputContentInfoCompat(stickerUri, description, null)
                    var flags = 0
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                        flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                    }
                    val committed = InputConnectionCompat.commitContent(ic, editorInfo, info, flags, null)
                    if (committed) return
                }
            } catch (_: Exception) {
                // Fall back to dual-emoji text below
            }
        }

        ic.beginBatchEdit()
        try {
            ic.commitText("$fallbackText ", 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    fun getCurrentWordPrefix(): String {
        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            return viewModel.activeInternalText().takeLastWhile { it.isLetter() }
        }
        val ic: InputConnection = currentInputConnection ?: return ""
        val text = ic.getTextBeforeCursor(30, 0)?.toString() ?: return ""
        return text.takeLastWhile { it.isLetter() }
    }

    fun getTextBeforeCursorContext(maxChars: Int = 120): String {
        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            return viewModel.activeInternalText().takeLast(maxChars)
        }
        val ic: InputConnection = currentInputConnection ?: return ""
        return ic.getTextBeforeCursor(maxChars, 0)?.toString() ?: ""
    }

    fun getPreviousWordBeforeCursor(): String {
        val text = getTextBeforeCursorContext(60)
        if (text.isEmpty() || !text.last().isWhitespace()) return ""
        val trimmed = text.trimEnd()
        return trimmed.takeLastWhile { it.isLetter() || it == '\'' }
    }

    fun commitInlinePhrase(
        phrase: String,
        isHaptic: Boolean,
        isSound: Boolean,
        autoSpacing: Boolean
    ) {
        performFeedback(isHaptic, isSound)
        editVersion.incrementAndGet()
        val endsWithPunctuation = phrase.lastOrNull()?.let { it == '!' || it == '?' || it == '.' || it == ',' } ?: false
        val payload = if (autoSpacing && !endsWithPunctuation) "$phrase " else phrase
        if (viewModel.internalInputTarget != InternalInputTarget.NONE) {
            viewModel.appendInternalText(payload)
            requestSuggestionRefresh()
            return
        }
        val ic: InputConnection = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            ic.commitText(payload, 1)
        } finally {
            ic.endBatchEdit()
        }
        requestSuggestionRefresh()
    }

    /**
     * Non-blocking feedback enqueue. Returns immediately without Binder IPC on the touch thread.
     */
    private fun performFeedback(isHaptic: Boolean, isSound: Boolean) {
        var flags = 0
        if (isHaptic) flags = flags or FEEDBACK_HAPTIC
        if (isSound) flags = flags or FEEDBACK_SOUND
        if (flags != 0) {
            feedbackChannel.trySend(flags)
        }
    }

    private fun performHapticTick() {
        feedbackChannel.trySend(FEEDBACK_TICK)
    }

    private fun dispatchFeedbackNow(flags: Int) {
        if ((flags and FEEDBACK_HAPTIC) != 0) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    clickVibrationEffect?.let { vibrator?.vibrate(it) }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(14L)
                }
            } catch (_: Exception) {
            }
        } else if ((flags and FEEDBACK_TICK) != 0) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    tickVibrationEffect?.let { vibrator?.vibrate(it) }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(8L)
                }
            } catch (_: Exception) {
            }
        }

        if ((flags and FEEDBACK_SOUND) != 0) {
            try {
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.4f)
            } catch (_: Exception) {
            }
        }
    }

    fun switchToNextInputMethod() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                switchToNextInputMethod(false)
            } else {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                @Suppress("DEPRECATION")
                imm?.switchToNextInputMethod(window?.window?.attributes?.token, false)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        feedbackChannel.close()
        clipboardHistoryManager.cleanup()
        speechManager.destroy()
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }
}
