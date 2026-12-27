package com.razor.keyboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.razor.keyboard.data.*
import com.razor.keyboard.ui.settings.CustomColorPickerScreen
import com.razor.keyboard.ui.settings.SettingToggleItem
import com.razor.keyboard.ui.theme.KillaKeyboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var preferences: KeyboardPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferences = KeyboardPreferences(applicationContext)

        setContent {
            val settings by preferences.settingsFlow.collectAsState(initial = KeyboardSettings())
            KillaKeyboardTheme(
                themeOption = settings.theme,
                themePreset = settings.themePreset,
                customPrimaryColor = settings.customPrimaryColor,
                customBackgroundColor = settings.customBackgroundColor,
                customKeyColor = settings.customKeyColor,
                customFontColor = settings.customFontColor
            ) {
                MainSettingsScreen(preferences = preferences)
            }
        }
    }
}

@Composable
fun MainSettingsScreen(preferences: KeyboardPreferences) {
    var currentScreen by remember { mutableStateOf("DASHBOARD") }
    val settings by preferences.settingsFlow.collectAsState(initial = KeyboardSettings())
    val scope = rememberCoroutineScope()

    BackHandler(enabled = currentScreen != "DASHBOARD") {
        currentScreen = if (currentScreen == "CustomColorPicker") "Appearance" else "DASHBOARD"
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        if (currentScreen == "DASHBOARD") {
            SettingsDashboard(
                settings = settings,
                onNavigate = { currentScreen = it }
            )
        } else if (currentScreen == "CustomColorPicker") {
            CustomColorPickerScreen(
                settings = settings,
                preferences = preferences,
                onBack = { currentScreen = "Appearance" },
                scope = scope
            )
        } else {
            SubSettingsScreen(
                screen = currentScreen,
                settings = settings,
                preferences = preferences,
                onNavigate = { currentScreen = it },
                onBack = { currentScreen = "DASHBOARD" },
                scope = scope
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDashboard(
    settings: KeyboardSettings,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var isEnabledInSystem by remember { mutableStateOf(false) }
    var isDefaultIme by remember { mutableStateOf(false) }
    var testInputText by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkImeStatus() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        isEnabledInSystem = imm.enabledInputMethodList.any { it.packageName == context.packageName }
        val currentDefaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        isDefaultIme = currentDefaultIme.contains(context.packageName)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) checkImeStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        checkImeStatus()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Razor Keyboard Control", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { checkImeStatus() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Activation Status Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDefaultIme) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDefaultIme) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (isDefaultIme) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = if (isDefaultIme) "Keyboard is Active!" else "Keyboard Inactive", fontWeight = FontWeight.Bold)
                        Text(text = if (isDefaultIme) "Razor Keyboard is your current keyboard." else "Finish setup to start typing.", fontSize = 12.sp)
                    }
                }
            }

            // Setup Steps
            if (!isDefaultIme) {
                Text("Setup Flow", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("1. Enable in System Settings")
                }

                FilledTonalButton(
                    onClick = { (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("2. Select Razor Keyboard")
                }
            }

            // Step 3: Sandbox with live Spell Check (red underline) & Grammar Check (blue underline)
            val sandboxDictionary = remember { DictionaryEngine() }
            val sandboxVisualTransformation = remember(settings.spellCheckEnabled, settings.grammarCheckEnabled) {
                VisualTransformation { annotated ->
                    val raw = annotated.text
                    val styled = buildAnnotatedString {
                        append(raw)
                        if (settings.spellCheckEnabled) {
                            sandboxDictionary.findMisspelledRanges(raw).forEach { range ->
                                addStyle(
                                    style = SpanStyle(
                                        color = Color(0xFFD32F2F),
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    start = range.first,
                                    end = range.last + 1
                                )
                            }
                        }
                        if (settings.grammarCheckEnabled) {
                            sandboxDictionary.findGrammarRanges(raw).forEach { range ->
                                addStyle(
                                    style = SpanStyle(
                                        color = Color(0xFF1976D2),
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    start = range.first,
                                    end = range.last + 1
                                )
                            }
                        }
                    }
                    TransformedText(styled, OffsetMapping.Identity)
                }
            }

            Text("Typing Sandbox", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = testInputText,
                onValueChange = { testInputText = it },
                placeholder = { Text("Tap to test your keyboard layout...") },
                visualTransformation = sandboxVisualTransformation,
                supportingText = if (settings.spellCheckEnabled || settings.grammarCheckEnabled) {
                    {
                        Text(
                            text = buildString {
                                if (settings.spellCheckEnabled) append("Spell check (red)")
                                if (settings.spellCheckEnabled && settings.grammarCheckEnabled) append(" • ")
                                if (settings.grammarCheckEnabled) append("Grammar check (blue)")
                            },
                            fontSize = 11.sp
                        )
                    }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            // Categorical Cards
            Text("Categorical Settings", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            DashboardCard("Preferences & Layout", "Height scaling, One-handed mode, Language", Icons.Default.Layers) { onNavigate("Layout") }
            DashboardCard("Theme & Appearance", "Dynamic Material You, Presets, Colors & Key shape", Icons.Default.FormatPaint) { onNavigate("Appearance") }
            DashboardCard("Suggestions", "Smart compose, offensive filter, strip & smart replies", Icons.Default.AutoAwesome) { onNavigate("Suggestions") }
            DashboardCard("Spelling & Grammar", "Spell check (red underline) & Grammar check (blue)", Icons.Default.Spellcheck) { onNavigate("Spelling & Grammar") }
            DashboardCard("Text Correction & Gesture", "Gesture typing, auto-spacing, correction, learning", Icons.Default.Edit) { onNavigate("Typing") }
            DashboardCard("Emojis, Stickers & GIFs", "Media panel toggle, emoji size", Icons.Default.Face) { onNavigate("Media") }
            DashboardCard("Voice Dictation", "Continuous dictation mode, speech settings", Icons.Default.Mic) { onNavigate("Voice") }
            DashboardCard("Advanced & Controls", "Number row, haptics, sounds, clipboard, translation", Icons.Default.Settings) { onNavigate("Advanced") }

            Text("Privacy & Legal", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            val privacyPolicyTitle = stringResource(R.string.privacy_policy_title)
            val privacyPolicyDesc = stringResource(R.string.privacy_policy_desc)
            val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
            val privacyPolicyError = stringResource(R.string.privacy_policy_error)
            DashboardCard(
                title = privacyPolicyTitle,
                desc = privacyPolicyDesc,
                icon = Icons.Default.PrivacyTip,
                modifier = Modifier.testTag("privacy_policy_button")
            ) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, privacyPolicyError, Toast.LENGTH_SHORT).show()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubSettingsScreen(
    screen: String,
    settings: KeyboardSettings,
    preferences: KeyboardPreferences,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    scope: CoroutineScope
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screen) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (screen) {
                "Appearance" -> {
                    Text("Theme & Style", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Theme Presets", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    "Dynamic automatically extracts accent colors from your device wallpaper."
                                } else {
                                    "Dynamic adapts cleanly between light and dark system styles."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val presets = listOf("DYNAMIC", "MIDNIGHT_OLED", "LIQUID_FROST", "CYBER_NEON", "ROSE_GOLD", "CUSTOM")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets) { p ->
                                    val isSelected = settings.themePreset == p ||
                                        (p == "DYNAMIC" && settings.themePreset == "MATERIAL_YOU")
                                    val label = when (p) {
                                        "DYNAMIC" -> "Dynamic"
                                        "MIDNIGHT_OLED" -> "Midnight OLED"
                                        "LIQUID_FROST" -> "Liquid Frost"
                                        "CYBER_NEON" -> "Cyber Neon"
                                        "ROSE_GOLD" -> "Rose Gold"
                                        else -> "Custom"
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { scope.launch { preferences.setThemePreset(p) } },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            
                            if (settings.themePreset == "CUSTOM") {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onNavigate("CustomColorPicker") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Palette, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open Custom Color & Layer Picker")
                                }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Key Button Shape", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeyShapeOption.values().forEach { shape ->
                                    val isSelected = settings.keyShape == shape
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { scope.launch { preferences.setKeyShape(shape) } },
                                        label = { Text(shape.displayName) }
                                    )
                                }
                            }
                        }
                    }

                    Text("Sizing", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Key Font Size", fontWeight = FontWeight.Bold)
                                Text("${settings.fontSizeSp.roundToInt()} sp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = settings.fontSizeSp,
                                onValueChange = { scope.launch { preferences.setFontSize(it) } },
                                valueRange = 12f..24f
                            )
                        }
                    }
                }

                "Spelling & Grammar" -> {
                    Text("Proofreading", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem(
                        title = "Spell check",
                        subtitle = "Underline misspelled words in red",
                        checked = settings.spellCheckEnabled,
                        onCheckedChange = { scope.launch { preferences.setSpellCheck(it) } },
                        testTag = "toggle_spell_check"
                    )
                    SettingToggleItem(
                        title = "Grammar check",
                        subtitle = "Underline grammatical errors in blue",
                        checked = settings.grammarCheckEnabled,
                        onCheckedChange = { scope.launch { preferences.setGrammarCheck(it) } },
                        testTag = "toggle_grammar_check"
                    )
                }

                "Suggestions" -> {
                    Text("Smart Assistance", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem(
                        title = "Smart compose",
                        subtitle = "Suggest words inline while typing",
                        checked = settings.smartComposeEnabled,
                        onCheckedChange = { scope.launch { preferences.setSmartCompose(it) } },
                        testTag = "toggle_smart_compose"
                    )
                    SettingToggleItem(
                        title = "Don't suggest offensive words",
                        subtitle = "Hide profanity and offensive suggestions",
                        checked = settings.blockOffensiveWords,
                        onCheckedChange = { scope.launch { preferences.setBlockOffensiveWords(it) } },
                        testTag = "toggle_block_offensive"
                    )

                    Text("Suggestion Strip", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem(
                        title = "Suggestion strip",
                        subtitle = "Show suggestions and access features",
                        checked = settings.suggestionStripEnabled,
                        onCheckedChange = { scope.launch { preferences.setSuggestionStripEnabled(it) } },
                        testTag = "toggle_suggestion_strip"
                    )
                    SettingToggleItem(
                        title = "Word suggestions",
                        subtitle = "Show in suggestion strip",
                        checked = settings.wordPredictions,
                        onCheckedChange = { scope.launch { preferences.setWordPredictions(it) } },
                        testTag = "toggle_word_suggestions"
                    )
                    SettingToggleItem(
                        title = "Next-word suggestions",
                        subtitle = "Use previous context to make suggestions",
                        checked = settings.nextWordSuggestionsEnabled,
                        onCheckedChange = { scope.launch { preferences.setNextWordSuggestions(it) } },
                        testTag = "toggle_next_word_suggestions"
                    )
                    SettingToggleItem(
                        title = "Smart replies",
                        subtitle = "Suggest quick contextual replies",
                        checked = settings.smartRepliesEnabled,
                        onCheckedChange = { scope.launch { preferences.setSmartReplies(it) } },
                        testTag = "toggle_smart_replies"
                    )
                }

                "Typing" -> {
                    Text("Input Assistants", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem("Gesture Typing (Glide)", "Swipe across letters to type words", settings.gestureTypingEnabled, { scope.launch { preferences.setGestureTyping(it) } }, "toggle_gesture")
                    SettingToggleItem("Auto-Spacing", "Insert space after punctuation", settings.autoSpacingEnabled, { scope.launch { preferences.setAutoSpacing(it) } }, "toggle_spacing")
                    SettingToggleItem("Auto-Correction", "Fix typos automatically", settings.autoCorrectionEnabled, { scope.launch { preferences.setAutoCorrection(it) } }, "toggle_correction")
                    SettingToggleItem("Auto-Capitalization", "Capitalize sentences", settings.autoCapitalization, { scope.launch { preferences.setAutoCapitalization(it) } }, "toggle_cap")
                    SettingToggleItem("Word Predictions", "Suggest words as you type", settings.wordPredictions, { scope.launch { preferences.setWordPredictions(it) } }, "toggle_pred")
                    SettingToggleItem("Smart User Learning", "Learn frequent custom phrasing", settings.userLearningEnabled, { scope.launch { preferences.setUserLearning(it) } }, "toggle_learn")
                }

                "Layout" -> {
                    Text("Keyboard Geometry", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Vertical Height Scale", fontWeight = FontWeight.Bold)
                                Text("${(settings.heightScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = settings.heightScale,
                                onValueChange = { scope.launch { preferences.setHeightScale(it) } },
                                valueRange = 0.80f..1.80f
                            )
                        }
                    }
                    
                    Text("One-Handed Mode", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OneHandedMode.values().forEach { mode ->
                                FilterChip(
                                    selected = settings.oneHandedMode == mode,
                                    onClick = { scope.launch { preferences.setOneHandedMode(mode) } },
                                    label = { Text(mode.name.lowercase().capitalize()) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text("Language Settings", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Keyboard Language", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(KeyboardLanguage.values()) { lang ->
                                    FilterChip(
                                        selected = settings.language == lang,
                                        onClick = { scope.launch { preferences.setLanguage(lang) } },
                                        label = { Text(lang.displayName) }
                                    )
                                }
                            }
                        }
                    }
                }

                "Media" -> {
                    Text("Emojis, Stickers & GIFs", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem("Media Panel", "Enable Emoji & GIF drawer", settings.mediaPanelEnabled, { scope.launch { preferences.setMediaPanel(it) } }, "toggle_media")
                    
                    Text("Sizing", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Emoji Picker Size", fontWeight = FontWeight.Bold)
                                Text("${settings.emojiSizeSp.roundToInt()} sp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = settings.emojiSizeSp,
                                onValueChange = { scope.launch { preferences.setEmojiSize(it) } },
                                valueRange = 18f..36f
                            )
                        }
                    }
                }

                "Voice" -> {
                    Text("Voice Dictation", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem("Continuous Dictation", "Keep microphone open for long text", settings.voiceContinuousEnabled, { scope.launch { preferences.setVoiceContinuous(it) } }, "toggle_voice_cont")
                    
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Speech Info", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Voice input uses system speech recognition. Make sure you have the Google app installed and updated.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                "CustomColorPicker" -> {
                    com.razor.keyboard.ui.settings.CustomColorPickerScreen(
                        settings = settings,
                        preferences = preferences,
                        onBack = onBack,
                        scope = scope
                    )
                }

                "Advanced" -> {
                    Text("Feedback", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem("Haptic Feedback", "Vibrate on keypress", settings.hapticFeedback, { scope.launch { preferences.setHaptic(it) } }, "toggle_haptic")
                    SettingToggleItem("Sound Effects", "Click sounds on keypress", settings.soundEffects, { scope.launch { preferences.setSound(it) } }, "toggle_sound")
                    
                    Text("Controls", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    SettingToggleItem("Dedicated Number Row", "Show digits above keys", settings.showNumberRow, { scope.launch { preferences.setNumberRow(it) } }, "toggle_num")
                    SettingToggleItem("Clipboard History", "Track copied text", settings.clipboardHistory, { scope.launch { preferences.setClipboardHistory(it) } }, "toggle_clip")
                    SettingToggleItem("Translation Tool", "Enable live translation", settings.translationEnabled, { scope.launch { preferences.setTranslationEnabled(it) } }, "toggle_trans")
                }
            }

            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
