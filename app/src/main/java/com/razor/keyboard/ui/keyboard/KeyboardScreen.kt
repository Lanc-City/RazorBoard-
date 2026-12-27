package com.razor.keyboard.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.razor.keyboard.data.EmojiDataSource
import com.razor.keyboard.data.KeyboardSettings
import com.razor.keyboard.data.OneHandedMode
import com.razor.keyboard.ime.KillaInputService
import com.razor.keyboard.speech.VoiceState
import com.razor.keyboard.ui.media.MediaPanel
import com.razor.keyboard.ui.settings.KeyboardSettingsPanel
import com.razor.keyboard.ui.translation.TranslationPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private data class SuggestionSnapshot(
    val suggestions: List<String> = emptyList(),
    val emojiSuggestions: List<String> = emptyList(),
    val smartComposePhrase: String? = null,
    val smartReplies: List<String> = emptyList()
)

@Composable
fun KeyboardScreen(
    viewModel: KeyboardViewModel,
    service: KillaInputService
) {
    val settings by service.preferences.settingsFlow.collectAsState(initial = KeyboardSettings())
    val recentEmojis by service.preferences.recentEmojisFlow.collectAsState(initial = emptyList())
    val skinToneMap by service.preferences.emojiSkinTonesFlow.collectAsState(initial = emptyMap())
    val voiceState by service.speechManager.voiceState.collectAsState()
    val clips by service.clipboardHistoryManager.clips.collectAsState()
    val scope = rememberCoroutineScope()

    val latestSettings by rememberUpdatedState(settings)
    var showQuickMenu by remember { mutableStateOf(false) }
    var currentSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentEmojiSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var smartComposePhrase by remember { mutableStateOf<String?>(null) }
    var smartReplies by remember { mutableStateOf<List<String>>(emptyList()) }
    var liveGestureCandidates by remember { mutableStateOf<List<String>>(emptyList()) }

    // Ensure voice dictation always stops if user opens a sub-panel, quick menu, or view disposes
    LaunchedEffect(viewModel.activeSubPanel, showQuickMenu) {
        if (viewModel.activeSubPanel != ActiveSubPanel.NONE || showQuickMenu) {
            service.stopVoiceInput()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            service.stopVoiceInput()
        }
    }

    // Event-driven suggestion strip updates offloaded completely to Dispatchers.IO
    LaunchedEffect(Unit) {
        combine(
            service.suggestionRefreshSignal,
            snapshotFlow {
                Triple(latestSettings, liveGestureCandidates, viewModel.inputSessionId)
            }
        ) { _, state -> state }
            .collectLatest { (s, gestureWords, _) ->
                val snapshot = withContext(Dispatchers.IO) {
                    if (!s.suggestionStripEnabled) {
                        SuggestionSnapshot()
                    } else if (gestureWords.isNotEmpty()) {
                        val topGestureWord = gestureWords.firstOrNull().orEmpty()
                        SuggestionSnapshot(
                            emojiSuggestions = EmojiDataSource.getEmojiSuggestionsForPrefix(topGestureWord, 2)
                        )
                    } else {
                        val prefix = service.getCurrentWordPrefix()
                        val textBefore = service.getTextBeforeCursorContext(120)
                        val smartCompose = if (s.smartComposeEnabled) {
                            service.dictionaryEngine.getSmartComposeSuggestionAsync(textBefore, s.blockOffensiveWords)
                        } else {
                            null
                        }

                        if (prefix.isNotEmpty()) {
                            val words = if (s.wordPredictions) {
                                service.dictionaryEngine.getSuggestions(
                                    prefix = prefix,
                                    limit = 3,
                                    blockOffensive = s.blockOffensiveWords,
                                    includeContacts = s.suggestContactsEnabled
                                )
                            } else {
                                emptyList()
                            }
                            SuggestionSnapshot(
                                suggestions = words,
                                emojiSuggestions = EmojiDataSource.getEmojiSuggestionsForPrefix(prefix, 2),
                                smartComposePhrase = smartCompose
                            )
                        } else {
                            val prevWord = service.getPreviousWordBeforeCursor()
                            val nextWords = if (s.nextWordSuggestionsEnabled && prevWord.isNotEmpty()) {
                                service.dictionaryEngine.getNextWordSuggestionsAsync(
                                    previousWord = prevWord,
                                    limit = 3,
                                    blockOffensive = s.blockOffensiveWords
                                )
                            } else {
                                emptyList()
                            }
                            val replies = if (s.smartRepliesEnabled && nextWords.isEmpty()) {
                                service.dictionaryEngine.getSmartRepliesAsync(textBefore, 3)
                            } else {
                                emptyList()
                            }
                            val emojis = if (prevWord.isNotEmpty()) {
                                EmojiDataSource.getEmojiSuggestionsForPrefix(prevWord, 2)
                            } else {
                                emptyList()
                            }
                            SuggestionSnapshot(
                                suggestions = nextWords,
                                emojiSuggestions = emojis,
                                smartComposePhrase = smartCompose,
                                smartReplies = replies
                            )
                        }
                    }
                }
                currentSuggestions = snapshot.suggestions
                currentEmojiSuggestions = snapshot.emojiSuggestions
                smartComposePhrase = snapshot.smartComposePhrase
                smartReplies = snapshot.smartReplies
            }
    }

    val isSubPanelSharingKeyboard =
        viewModel.activeSubPanel == ActiveSubPanel.TRANSLATION ||
            (viewModel.activeSubPanel == ActiveSubPanel.MEDIA_EMOJI && viewModel.internalInputTarget == InternalInputTarget.EMOJI_SEARCH) ||
            (viewModel.activeSubPanel == ActiveSubPanel.MEDIA_GIF && viewModel.internalInputTarget == InternalInputTarget.GIF_SEARCH) ||
            (viewModel.activeSubPanel == ActiveSubPanel.CLIPBOARD && viewModel.internalInputTarget == InternalInputTarget.CLIPBOARD_EDIT)

    val stripHidden = viewModel.activeSubPanel == ActiveSubPanel.NONE &&
        !settings.suggestionStripEnabled &&
        !showQuickMenu &&
        voiceState is VoiceState.Idle

    // Dynamic height calculation (supports 80% to 180% range plus extra headroom when Translate/Search bar is open)
    val baseHeight = 280f * settings.heightScale
    val dynamicHeight = when {
        isSubPanelSharingKeyboard -> (baseHeight + 82f).dp.coerceIn(300.dp, 560.dp)
        stripHidden -> (baseHeight - 44f).dp.coerceIn(185.dp, 476.dp)
        else -> baseHeight.dp.coerceIn(220.dp, 520.dp)
    }

    val effectiveBgColor = if (settings.themePreset == "CUSTOM") {
        Color(viewModel.customBgColor ?: settings.customBackgroundColor)
    } else MaterialTheme.colorScheme.surface

    val effectiveKeyColor: Color? = if (settings.themePreset == "CUSTOM") {
        Color(viewModel.customKeyColor ?: settings.customKeyColor)
    } else null

    val effectiveFontColor: Color? = if (settings.themePreset == "CUSTOM") {
        Color(viewModel.customFontColor ?: settings.customFontColor)
    } else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(dynamicHeight)
            .background(effectiveBgColor)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
            .testTag("killa_keyboard_root"),
        color = effectiveBgColor
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // SUB-PANELS
            when (viewModel.activeSubPanel) {
                ActiveSubPanel.CLIPBOARD -> {
                    val isEditingClip = viewModel.clipboardEditItemId != null &&
                        viewModel.internalInputTarget == InternalInputTarget.CLIPBOARD_EDIT
                    ClipboardPanel(
                        clips = clips,
                        editingClipId = viewModel.clipboardEditItemId,
                        editState = viewModel.clipboardEditState,
                        editSubmitSignal = viewModel.clipboardEditSubmitSignal,
                        onStartInlineEdit = { id, text -> viewModel.startClipboardEdit(id, text) },
                        onCancelInlineEdit = { viewModel.cancelClipboardEdit() },
                        onClipClick = { clipText ->
                            service.commitExternalText(clipText, settings.hapticFeedback, settings.soundEffects)
                        },
                        onPinToggle = { service.clipboardHistoryManager.togglePin(it) },
                        onEditClip = { id, newText -> service.clipboardHistoryManager.updateClip(id, newText) },
                        onDeleteClip = { service.clipboardHistoryManager.deleteClip(it) },
                        onClearAll = { service.clipboardHistoryManager.clearAll() },
                        onClose = { viewModel.closeSubPanel() },
                        modifier = if (isEditingClip) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
                    )
                    if (!isEditingClip) return@Column
                }

                ActiveSubPanel.MEDIA_EMOJI, ActiveSubPanel.MEDIA_GIF -> {
                    val isSearchTyping =
                        viewModel.internalInputTarget == InternalInputTarget.EMOJI_SEARCH ||
                            viewModel.internalInputTarget == InternalInputTarget.GIF_SEARCH

                    MediaPanel(
                        initialTab = if (viewModel.activeSubPanel == ActiveSubPanel.MEDIA_GIF) 1 else 0,
                        emojiSearchState = viewModel.emojiSearchState,
                        gifSearchState = viewModel.gifSearchState,
                        activeInputTarget = viewModel.internalInputTarget,
                        gifSearchSubmitSignal = viewModel.gifSearchSubmitSignal,
                        recentEmojis = recentEmojis,
                        skinToneMap = skinToneMap,
                        onActivateSearchTarget = { target ->
                            viewModel.internalInputTarget = target
                        },
                        onDeactivateSearchTarget = {
                            viewModel.internalInputTarget = InternalInputTarget.NONE
                        },
                        onSelectSkinTone = { baseEmoji, variantEmoji ->
                            scope.launch {
                                service.preferences.setEmojiSkinTone(baseEmoji, variantEmoji)
                            }
                        },
                        onEmojiSelected = { emoji ->
                            scope.launch {
                                service.preferences.recordRecentEmoji(emoji)
                            }
                            service.commitExternalText(emoji, settings.hapticFeedback, settings.soundEffects)
                        },
                        onEmojiKitchenSelected = { left, right, fallback, accentArgb ->
                            service.commitEmojiKitchenSticker(
                                leftEmoji = left,
                                rightEmoji = right,
                                fallbackText = fallback,
                                accentArgb = accentArgb,
                                isHaptic = settings.hapticFeedback,
                                isSound = settings.soundEffects
                            )
                        },
                        onGifSelected = { url, title ->
                            service.commitGifContent(url, title)
                        },
                        onBackToKeyboard = { viewModel.closeSubPanel() },
                        onDeleteCharacter = { service.handleDelete(settings.hapticFeedback, settings.soundEffects) },
                        emojiSizeSp = settings.emojiSizeSp,
                        modifier = if (isSearchTyping) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
                    )
                    if (!isSearchTyping) return@Column
                }

                ActiveSubPanel.SETTINGS -> {
                    KeyboardSettingsPanel(
                        settings = settings,
                        preferences = service.preferences,
                        onOpenFullSettings = { service.openFullSettings() },
                        onClose = { viewModel.closeSubPanel() },
                        modifier = Modifier.fillMaxSize()
                    )
                    return@Column
                }

                ActiveSubPanel.TRANSLATION -> {
                    TranslationPanel(
                        translationEngine = service.translationEngine,
                        inputState = viewModel.translationInputState,
                        isInputActive = viewModel.internalInputTarget == InternalInputTarget.TRANSLATION,
                        submitSignal = viewModel.translationSubmitSignal,
                        onActivateInput = {
                            viewModel.internalInputTarget = InternalInputTarget.TRANSLATION
                        },
                        sourceLang = settings.translationSourceLang,
                        targetLang = settings.translationTargetLang,
                        isLiveMode = settings.translationLiveMode,
                        onLanguagesChanged = { src, tgt ->
                            scope.launch { service.preferences.setTranslationLanguages(src, tgt) }
                        },
                        onLiveModeToggled = { live ->
                            scope.launch { service.preferences.setTranslationLiveMode(live) }
                        },
                        onCommitTranslation = { translated ->
                            service.commitExternalText(translated, settings.hapticFeedback, settings.soundEffects)
                        },
                        onClose = { viewModel.closeSubPanel() }
                    )
                }

                ActiveSubPanel.NONE -> {
                    if (showQuickMenu) {
                        QuickActionsBar(
                            onSelectSubPanel = { panel ->
                                service.stopVoiceInput()
                                viewModel.openSubPanel(panel)
                                showQuickMenu = false
                            },
                            onClose = { showQuickMenu = false }
                        )
                    } else if (settings.suggestionStripEnabled || voiceState !is VoiceState.Idle) {
                        SuggestionStrip(
                            suggestions = if (liveGestureCandidates.isNotEmpty()) liveGestureCandidates else currentSuggestions,
                            emojiSuggestions = currentEmojiSuggestions,
                            smartComposePhrase = smartComposePhrase,
                            smartReplies = smartReplies,
                            voiceState = voiceState,
                            inputSessionId = viewModel.inputSessionId,
                            onSuggestionClick = { word ->
                                service.commitSuggestion(
                                    word = word,
                                    isHaptic = settings.hapticFeedback,
                                    isSound = settings.soundEffects,
                                    autoSpacing = settings.autoSpacingEnabled
                                )
                                liveGestureCandidates = emptyList()
                            },
                            onSmartComposeClick = { phrase ->
                                service.commitInlinePhrase(
                                    phrase = phrase,
                                    isHaptic = settings.hapticFeedback,
                                    isSound = settings.soundEffects,
                                    autoSpacing = settings.autoSpacingEnabled
                                )
                                smartComposePhrase = null
                            },
                            onSmartReplyClick = { reply ->
                                service.commitInlinePhrase(
                                    phrase = reply,
                                    isHaptic = settings.hapticFeedback,
                                    isSound = settings.soundEffects,
                                    autoSpacing = settings.autoSpacingEnabled
                                )
                                smartReplies = emptyList()
                            },
                            onEmojiSuggestionClick = { emoji ->
                                scope.launch {
                                    service.preferences.recordRecentEmoji(emoji)
                                }
                                service.commitEmojiFromStrip(
                                    emoji = emoji,
                                    isHaptic = settings.hapticFeedback,
                                    isSound = settings.soundEffects
                                )
                            },
                            onGridClick = {
                                service.stopVoiceInput()
                                showQuickMenu = !showQuickMenu
                            },
                            onMicClick = { service.launchVoiceInput() },
                            onCancelVoice = { service.stopVoiceInput() }
                        )
                    }
                }
            }

            // MAIN KEYBOARD CONTAINER (with One-Handed Mode support)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (settings.oneHandedMode == OneHandedMode.RIGHT) {
                    OneHandedSideBar(
                        onSwitchSide = { scope.launch { service.preferences.setOneHandedMode(OneHandedMode.LEFT) } },
                        onExpand = { scope.launch { service.preferences.setOneHandedMode(OneHandedMode.OFF) } },
                        isLeft = false
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(if (settings.oneHandedMode == OneHandedMode.OFF) 1f else 0.85f)
                        .fillMaxHeight()
                ) {
                    when (viewModel.keyboardMode) {
                        KeyboardMode.ALPHA -> {
                            QwertyAlphaLayout(
                                viewModel = viewModel,
                                service = service,
                                settings = settings,
                                keyColor = effectiveKeyColor,
                                fontColor = effectiveFontColor,
                                onGesturePreviewUpdate = { _, candidates ->
                                    liveGestureCandidates = candidates
                                }
                            )
                        }
                        KeyboardMode.SYMBOLS_1 -> {
                            SymbolsLayout(
                                mode = KeyboardMode.SYMBOLS_1,
                                viewModel = viewModel,
                                service = service,
                                settings = settings,
                                keyColor = effectiveKeyColor,
                                fontColor = effectiveFontColor
                            )
                        }
                        KeyboardMode.SYMBOLS_2 -> {
                            SymbolsLayout(
                                mode = KeyboardMode.SYMBOLS_2,
                                viewModel = viewModel,
                                service = service,
                                settings = settings,
                                keyColor = effectiveKeyColor,
                                fontColor = effectiveFontColor
                            )
                        }
                    }
                }

                if (settings.oneHandedMode == OneHandedMode.LEFT) {
                    OneHandedSideBar(
                        onSwitchSide = { scope.launch { service.preferences.setOneHandedMode(OneHandedMode.RIGHT) } },
                        onExpand = { scope.launch { service.preferences.setOneHandedMode(OneHandedMode.OFF) } },
                        isLeft = true
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionsBar(
    onSelectSubPanel: (ActiveSubPanel) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = { onSelectSubPanel(ActiveSubPanel.MEDIA_EMOJI) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.EmojiEmotions, contentDescription = "Emojis", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { onSelectSubPanel(ActiveSubPanel.MEDIA_GIF) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Gif, contentDescription = "GIFs", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = { onSelectSubPanel(ActiveSubPanel.CLIPBOARD) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.ContentPaste, contentDescription = "Clipboard", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { onSelectSubPanel(ActiveSubPanel.TRANSLATION) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Translate, contentDescription = "Translate", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { onSelectSubPanel(ActiveSubPanel.SETTINGS) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }

        IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close Bar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun QwertyAlphaLayout(
    viewModel: KeyboardViewModel,
    service: KillaInputService,
    settings: KeyboardSettings,
    keyColor: Color? = null,
    fontColor: Color? = null,
    onGesturePreviewUpdate: (word: String?, candidates: List<String>) -> Unit = { _, _ -> }
) {
    val isShifted = viewModel.shiftState.isShifted()

    val row1Letters = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val row1Symbols = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val row2Letters = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row2Symbols = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")")
    val row3Letters = listOf("z", "x", "c", "v", "b", "n", "m")
    val row3Symbols = listOf("*", "\"", "'", ":", ";", "!", "?")

    val gesturePoints = remember { mutableStateListOf<Offset>() }
    val swipedLetters = remember { mutableListOf<String>() }
    var liveGestureWord by remember { mutableStateOf<String?>(null) }
    val trailColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
    val gestureScope = rememberCoroutineScope()
    var gestureLookupJob by remember { mutableStateOf<Job?>(null) }
    val latestSettings by rememberUpdatedState(settings)
    val latestPreviewCallback by rememberUpdatedState(onGesturePreviewUpdate)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalWidth = constraints.maxWidth.toFloat()
        val totalHeight = constraints.maxHeight.toFloat()
        val rowCount = if (settings.showNumberRow) 5 else 4
        val singleRowHeight = totalHeight / rowCount
        val responsiveKeyHeight = ((maxHeight - 4.dp) / rowCount).coerceIn(36.dp, 88.dp)

        fun getClosestLetter(x: Float, y: Float): String? {
            val startY = if (settings.showNumberRow) singleRowHeight else 0f
            val relY = y - startY
            if (relY < 0 || relY > singleRowHeight * 3) return null

            val rowIndex = (relY / singleRowHeight).toInt().coerceIn(0, 2)
            return when (rowIndex) {
                0 -> {
                    val keyW = totalWidth / 10f
                    val col = (x / keyW).toInt().coerceIn(0, 9)
                    row1Letters.getOrNull(col)
                }
                1 -> {
                    val sidePad = totalWidth * 0.05f
                    val availableW = totalWidth * 0.9f
                    val keyW = availableW / 9f
                    val col = ((x - sidePad) / keyW).toInt().coerceIn(0, 8)
                    row2Letters.getOrNull(col)
                }
                2 -> {
                    val shiftW = totalWidth * 0.15f
                    val lettersW = totalWidth * 0.70f
                    val keyW = lettersW / 7f
                    if (x < shiftW || x > shiftW + lettersW) null
                    else {
                        val col = ((x - shiftW) / keyW).toInt().coerceIn(0, 6)
                        row3Letters.getOrNull(col)
                    }
                }
                else -> null
            }
        }

        fun dispatchGestureMatchAsync(sequence: List<String>, blockOffensive: Boolean) {
            gestureLookupJob?.cancel()
            gestureLookupJob = gestureScope.launch(Dispatchers.IO) {
                val matches = service.dictionaryEngine.getWordFromPath(
                    keySequence = sequence,
                    blockOffensive = blockOffensive
                )
                val top = matches.firstOrNull() ?: sequence.joinToString("")
                withContext(Dispatchers.Main.immediate) {
                    if (gesturePoints.isNotEmpty()) {
                        liveGestureWord = top
                        latestPreviewCallback(top, matches)
                    }
                }
            }
        }

        val gestureModifier = if (settings.gestureTypingEnabled) {
            Modifier.pointerInput(settings.showNumberRow, totalWidth, totalHeight) {
                val glideThresholdPx = maxOf(viewConfiguration.touchSlop * 1.35f, 22f)
                awaitEachGesture {
                    // ACTION_DOWN: only capture start coordinates; never block KeyButton ACTION_DOWN
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startPos = down.position
                    val startLetter = getClosestLetter(startPos.x, startPos.y) ?: return@awaitEachGesture
                    val pointerId = down.id
                    var isGliding = false

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                        if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                            if (isGliding) {
                                change.consume()
                                val finalSequence = swipedLetters.toList()
                                val resolvedWord = liveGestureWord
                                val lookupStillRunning = gestureLookupJob?.isActive == true
                                val s = latestSettings
                                gestureLookupJob?.cancel()

                                if (finalSequence.size >= 2) {
                                    if (resolvedWord != null && !lookupStillRunning) {
                                        service.commitGlidedWord(
                                            word = resolvedWord,
                                            replacePrecedingChars = 1,
                                            isHaptic = s.hapticFeedback,
                                            isSound = s.soundEffects,
                                            autoSpacing = s.autoSpacingEnabled
                                        )
                                    } else {
                                        gestureScope.launch(Dispatchers.IO) {
                                            val fallback = service.dictionaryEngine.getWordFromPath(
                                                keySequence = finalSequence,
                                                blockOffensive = s.blockOffensiveWords
                                            ).firstOrNull() ?: finalSequence.joinToString("")
                                            if (fallback.isNotBlank()) {
                                                withContext(Dispatchers.Main.immediate) {
                                                    service.commitGlidedWord(
                                                        word = fallback,
                                                        replacePrecedingChars = 1,
                                                        isHaptic = s.hapticFeedback,
                                                        isSound = s.soundEffects,
                                                        autoSpacing = s.autoSpacingEnabled
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                gesturePoints.clear()
                                swipedLetters.clear()
                                liveGestureWord = null
                                latestPreviewCallback(null, emptyList())
                            }
                            break
                        }

                        // Strictly process glide coordinates on ACTION_MOVE
                        if (event.type == PointerEventType.Move) {
                            val currentPos = change.position
                            val distFromStart = hypot(currentPos.x - startPos.x, currentPos.y - startPos.y)
                            val hoveredLetter = getClosestLetter(currentPos.x, currentPos.y)

                            if (!isGliding && distFromStart > glideThresholdPx &&
                                (hoveredLetter != null && hoveredLetter != startLetter || distFromStart > glideThresholdPx * 1.4f)
                            ) {
                                isGliding = true
                                change.consume()
                                gesturePoints.clear()
                                gesturePoints.add(startPos)
                                gesturePoints.add(currentPos)
                                swipedLetters.clear()
                                swipedLetters.add(startLetter)
                                if (hoveredLetter != null && hoveredLetter != startLetter) {
                                    swipedLetters.add(hoveredLetter)
                                }
                                dispatchGestureMatchAsync(swipedLetters.toList(), latestSettings.blockOffensiveWords)
                            } else if (isGliding) {
                                change.consume()
                                val lastRecorded = gesturePoints.lastOrNull()
                                if (lastRecorded == null || hypot(currentPos.x - lastRecorded.x, currentPos.y - lastRecorded.y) > 4f) {
                                    gesturePoints.add(currentPos)
                                }
                                if (hoveredLetter != null && (swipedLetters.isEmpty() || swipedLetters.last() != hoveredLetter)) {
                                    swipedLetters.add(hoveredLetter)
                                    dispatchGestureMatchAsync(swipedLetters.toList(), latestSettings.blockOffensiveWords)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(gestureModifier)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (settings.showNumberRow) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.Center
                ) {
                    val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                    numbers.forEach { digit ->
                        KeyButton(
                            weight = 1f,
                            keyHeight = responsiveKeyHeight,
                            label = digit,
                            keyShape = settings.keyShape,
                            keyColor = keyColor,
                            fontColor = fontColor,
                            fontSizeSp = settings.fontSizeSp,
                            onClick = {
                                service.handleKeyPress(digit, settings.hapticFeedback, settings.soundEffects, settings)
                            }
                        )
                    }
                }
            }

            // Row 1: Q W E R T Y U I O P
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                row1Letters.forEachIndexed { idx, letter ->
                    val display = if (isShifted) letter.uppercase() else letter
                    val sub = row1Symbols.getOrNull(idx)
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = display,
                        subLabel = sub,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onLongClick = {
                            sub?.let { service.replaceLastCharWithSymbol(it, settings.hapticFeedback, settings.soundEffects) }
                        },
                        onClick = {
                            val commitChar = if (isShifted) letter.uppercase() else letter
                            service.handleKeyPress(commitChar, settings.hapticFeedback, settings.soundEffects, settings)
                            if (viewModel.shiftState == ShiftState.ONCE) {
                                viewModel.shiftState = ShiftState.OFF
                            }
                        }
                    )
                }
            }

            // Row 2: A S D F G H J K L
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.weight(0.5f))
                row2Letters.forEachIndexed { idx, letter ->
                    val display = if (isShifted) letter.uppercase() else letter
                    val sub = row2Symbols.getOrNull(idx)
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = display,
                        subLabel = sub,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onLongClick = {
                            sub?.let { service.replaceLastCharWithSymbol(it, settings.hapticFeedback, settings.soundEffects) }
                        },
                        onClick = {
                            val commitChar = if (isShifted) letter.uppercase() else letter
                            service.handleKeyPress(commitChar, settings.hapticFeedback, settings.soundEffects, settings)
                            if (viewModel.shiftState == ShiftState.ONCE) {
                                viewModel.shiftState = ShiftState.OFF
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.weight(0.5f))
            }

            // Row 3: Shift | Z X C V B N M | Backspace
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                val shiftIcon = when (viewModel.shiftState) {
                    ShiftState.CAPS_LOCK -> Icons.Default.KeyboardCapslock
                    ShiftState.ONCE -> Icons.Default.KeyboardArrowUp
                    ShiftState.OFF -> Icons.Default.KeyboardArrowUp
                }
                val isShiftActive = viewModel.shiftState != ShiftState.OFF
                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    icon = shiftIcon,
                    isSpecial = true,
                    isAccent = isShiftActive,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onClick = {
                        viewModel.shiftState = viewModel.shiftState.toggle()
                    }
                )

                row3Letters.forEachIndexed { idx, letter ->
                    val display = if (isShifted) letter.uppercase() else letter
                    val sub = row3Symbols.getOrNull(idx)
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = display,
                        subLabel = sub,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onLongClick = {
                            sub?.let { service.replaceLastCharWithSymbol(it, settings.hapticFeedback, settings.soundEffects) }
                        },
                        onClick = {
                            val commitChar = if (isShifted) letter.uppercase() else letter
                            service.handleKeyPress(commitChar, settings.hapticFeedback, settings.soundEffects, settings)
                            if (viewModel.shiftState == ShiftState.ONCE) {
                                viewModel.shiftState = ShiftState.OFF
                            }
                        }
                    )
                }

                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onLongClick = {
                        service.handleDeleteWord(settings.hapticFeedback, settings.soundEffects)
                    },
                    onClick = {
                        service.handleDelete(settings.hapticFeedback, settings.soundEffects)
                    }
                )
            }

            // Row 4: Bottom Action Row (?123 | Emoji | Comma | Spacebar | Period | Enter)
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    label = "?123",
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        viewModel.keyboardMode = KeyboardMode.SYMBOLS_1
                    }
                )

                KeyButton(
                    weight = 1f,
                    keyHeight = responsiveKeyHeight,
                    icon = Icons.Default.EmojiEmotions,
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onClick = {
                        viewModel.openSubPanel(ActiveSubPanel.MEDIA_EMOJI)
                    }
                )

                KeyButton(
                    weight = 1f,
                    keyHeight = responsiveKeyHeight,
                    label = ",",
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onLongClick = {
                        viewModel.openSubPanel(ActiveSubPanel.SETTINGS)
                    },
                    onClick = {
                        service.handleKeyPress(",", settings.hapticFeedback, settings.soundEffects, settings)
                    }
                )

                SpacebarTrackpad(
                    weight = 4.2f,
                    keyHeight = responsiveKeyHeight,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    label = settings.language.spaceLabel,
                    onSpaceTap = {
                        service.handleKeyPress(" ", settings.hapticFeedback, settings.soundEffects, settings)
                    },
                    onDragStartCancelSpace = {
                        service.removeTransientSpaceForTrackpad()
                    },
                    onDragDelta = { deltaX ->
                        if (viewModel.internalInputTarget == InternalInputTarget.NONE) {
                            service.handleSpacebarTrackpadDrag(deltaX)
                        }
                    }
                )

                KeyButton(
                    weight = 1f,
                    keyHeight = responsiveKeyHeight,
                    label = ".",
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        service.handleKeyPress(".", settings.hapticFeedback, settings.soundEffects, settings)
                    }
                )

                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                    isAccent = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onClick = {
                        service.handleEnter(settings.hapticFeedback, settings.soundEffects)
                    }
                )
            }
        }

        // Draw Fluid Multi-Layer Gesture Trail Overlay Canvas
        if (settings.gestureTypingEnabled && gesturePoints.size > 1) {
            Canvas(modifier = Modifier.fillMaxSize().zIndex(50f)) {
                val path = Path()
                path.moveTo(gesturePoints.first().x, gesturePoints.first().y)
                for (i in 1 until gesturePoints.size) {
                    val p0 = gesturePoints[i - 1]
                    val p1 = gesturePoints[i]
                    path.quadraticBezierTo(p0.x, p0.y, (p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
                }
                val startPt = gesturePoints.first()
                val endPt = gesturePoints.last()
                val trailBrush = Brush.linearGradient(
                    colors = listOf(
                        trailColor.copy(alpha = 0.25f),
                        trailColor.copy(alpha = 0.70f),
                        trailColor.copy(alpha = 1.0f)
                    ),
                    start = startPt,
                    end = endPt
                )
                drawPath(
                    path = path,
                    color = trailColor.copy(alpha = 0.28f),
                    style = Stroke(
                        width = 14.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = path,
                    brush = trailBrush,
                    style = Stroke(
                        width = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Live Floating Gesture Word Preview Bubble
        if (settings.gestureTypingEnabled && gesturePoints.isNotEmpty() && !liveGestureWord.isNullOrBlank()) {
            val lastPoint = gesturePoints.last()

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset {
                        val bubbleWidth = 100.dp.roundToPx()
                        val clampedX = (lastPoint.x - (bubbleWidth / 2f)).toInt().coerceIn(
                            8.dp.roundToPx(),
                            (totalWidth - bubbleWidth - 8.dp.roundToPx()).toInt().coerceAtLeast(8.dp.roundToPx())
                        )
                        val clampedY = (lastPoint.y - 64.dp.roundToPx()).toInt().coerceAtLeast(4.dp.roundToPx())
                        IntOffset(clampedX, clampedY)
                    }
                    .zIndex(100f)
            ) {
                Text(
                    text = liveGestureWord!!,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SymbolsLayout(
    mode: KeyboardMode,
    viewModel: KeyboardViewModel,
    service: KillaInputService,
    settings: KeyboardSettings,
    keyColor: Color? = null,
    fontColor: Color? = null
) {
    val isSymbols2 = mode == KeyboardMode.SYMBOLS_2

    val row1 = if (!isSymbols2) {
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    } else {
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆")
    }

    val row2 = if (!isSymbols2) {
        listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
    } else {
        listOf("€", "£", "¥", "¢", "^", "°", "=", "{", "}", "\\")
    }

    val row3 = if (!isSymbols2) {
        listOf("*", "\"", "'", ":", ";", "!", "?")
    } else {
        listOf("%", "_", "<", ">", "[", "]", "§")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val responsiveKeyHeight = ((maxHeight - 4.dp) / 4).coerceIn(36.dp, 88.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                row1.forEach { sym ->
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = sym,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onClick = {
                            service.handleKeyPress(sym, settings.hapticFeedback, settings.soundEffects, settings)
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                row2.forEach { sym ->
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = sym,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onClick = {
                            service.handleKeyPress(sym, settings.hapticFeedback, settings.soundEffects, settings)
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center
            ) {
                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    label = if (!isSymbols2) "=<" else "1/2",
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        viewModel.keyboardMode = if (!isSymbols2) KeyboardMode.SYMBOLS_2 else KeyboardMode.SYMBOLS_1
                    }
                )

                row3.forEach { sym ->
                    KeyButton(
                        weight = 1f,
                        keyHeight = responsiveKeyHeight,
                        label = sym,
                        keyShape = settings.keyShape,
                        keyColor = keyColor,
                        fontColor = fontColor,
                        fontSizeSp = settings.fontSizeSp,
                        onClick = {
                            service.handleKeyPress(sym, settings.hapticFeedback, settings.soundEffects, settings)
                        }
                    )
                }

                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onLongClick = {
                        service.handleDeleteWord(settings.hapticFeedback, settings.soundEffects)
                    },
                    onClick = {
                        service.handleDelete(settings.hapticFeedback, settings.soundEffects)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    label = "ABC",
                    isSpecial = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        viewModel.keyboardMode = KeyboardMode.ALPHA
                    }
                )

                KeyButton(
                    weight = 1f,
                    keyHeight = responsiveKeyHeight,
                    label = ",",
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        service.handleKeyPress(",", settings.hapticFeedback, settings.soundEffects, settings)
                    }
                )

                SpacebarTrackpad(
                    weight = 4.2f,
                    keyHeight = responsiveKeyHeight,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    label = settings.language.spaceLabel,
                    onSpaceTap = {
                        service.handleKeyPress(" ", settings.hapticFeedback, settings.soundEffects, settings)
                    },
                    onDragStartCancelSpace = {
                        service.removeTransientSpaceForTrackpad()
                    },
                    onDragDelta = { deltaX ->
                        if (viewModel.internalInputTarget == InternalInputTarget.NONE) {
                            service.handleSpacebarTrackpadDrag(deltaX)
                        }
                    }
                )

                KeyButton(
                    weight = 1f,
                    keyHeight = responsiveKeyHeight,
                    label = ".",
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    fontSizeSp = settings.fontSizeSp,
                    onClick = {
                        service.handleKeyPress(".", settings.hapticFeedback, settings.soundEffects, settings)
                    }
                )

                KeyButton(
                    weight = 1.4f,
                    keyHeight = responsiveKeyHeight,
                    icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                    isAccent = true,
                    keyShape = settings.keyShape,
                    keyColor = keyColor,
                    fontColor = fontColor,
                    onClick = {
                        service.handleEnter(settings.hapticFeedback, settings.soundEffects)
                    }
                )
            }
        }
    }
}

@Composable
fun OneHandedSideBar(
    onSwitchSide: () -> Unit,
    onExpand: () -> Unit,
    isLeft: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(52.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceAround,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(onClick = onSwitchSide) {
                Icon(
                    imageVector = if (isLeft) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Switch Handedness",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onExpand) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Exit One-Handed Mode",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
