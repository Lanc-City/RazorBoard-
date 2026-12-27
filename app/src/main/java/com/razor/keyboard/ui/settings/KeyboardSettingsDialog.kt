package com.razor.keyboard.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.razor.keyboard.R
import com.razor.keyboard.data.KeyShapeOption
import com.razor.keyboard.data.KeyboardLanguage
import com.razor.keyboard.data.KeyboardPreferences
import com.razor.keyboard.data.KeyboardSettings
import com.razor.keyboard.data.OneHandedMode
import com.razor.keyboard.data.ThemeOption
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun KeyboardSettingsPanel(
    settings: KeyboardSettings,
    preferences: KeyboardPreferences,
    onOpenFullSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("keyboard_settings_panel"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // Header with Open Full Settings & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Razor Keyboard Preferences",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Open full settings activity button
                    FilledTonalButton(
                        onClick = onOpenFullSettings,
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("btn_open_full_settings"),
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Full App", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Scrollable Categorized Settings Sections
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // CATEGORY 1: Appearance & Themes
                SettingsSectionHeader(title = "1. Appearance & Themes")

                // Theme Selector
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.FormatPaint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Theme Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ThemeOption.values().filter { it != ThemeOption.MATERIAL_YOU }) { option ->
                                val isSelected = settings.theme == option ||
                                    (option == ThemeOption.DYNAMIC && settings.theme == ThemeOption.MATERIAL_YOU)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { scope.launch { preferences.setTheme(option) } }
                                        .testTag("theme_chip_${option.name}")
                                ) {
                                    Text(
                                        text = option.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Key Button Shape Selector
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Key Button Shape", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KeyShapeOption.values().forEach { shapeOption ->
                                val isSelected = settings.keyShape == shapeOption
                                Surface(
                                    shape = RoundedCornerShape(shapeOption.radiusDp.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(shapeOption.radiusDp.dp))
                                        .clickable { scope.launch { preferences.setKeyShape(shapeOption) } }
                                        .testTag("shape_btn_${shapeOption.name}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = shapeOption.displayName.substringBefore(" "),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // CATEGORY 2: Layout & Height Scaling
                SettingsSectionHeader(title = "2. Layout & Height Scaling")

                // Expanded Height Slider (80% to 180%)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FormatSize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Vertical Height Scale", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${(settings.heightScale * 100).roundToInt()}% (${(52 * settings.heightScale).roundToInt()}dp)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Slider(
                            value = settings.heightScale,
                            onValueChange = { scale -> scope.launch { preferences.setHeightScale(scale) } },
                            valueRange = 0.80f..1.80f,
                            steps = 9,
                            modifier = Modifier.testTag("height_resizer_slider")
                        )
                    }
                }

                // Keyboard Language Selector
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Keyboard Language", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(KeyboardLanguage.values()) { lang ->
                                val isSelected = settings.language == lang
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { scope.launch { preferences.setLanguage(lang) } }
                                        .testTag("lang_chip_${lang.name}")
                                ) {
                                    Text(
                                        text = lang.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // One-Handed Mode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PanTool,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "One-Handed Layout", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { scope.launch { preferences.setOneHandedMode(OneHandedMode.OFF) } },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (settings.oneHandedMode == OneHandedMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = if (settings.oneHandedMode == OneHandedMode.OFF) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Standard", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = { scope.launch { preferences.setOneHandedMode(OneHandedMode.LEFT) } },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (settings.oneHandedMode == OneHandedMode.LEFT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = if (settings.oneHandedMode == OneHandedMode.LEFT) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Left", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = { scope.launch { preferences.setOneHandedMode(OneHandedMode.RIGHT) } },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (settings.oneHandedMode == OneHandedMode.RIGHT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = if (settings.oneHandedMode == OneHandedMode.RIGHT) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Right", fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Dedicated Number Row
                SettingToggleItem(
                    title = "Dedicated Number Row",
                    subtitle = "Always show clean 0-9 digits above keyboard",
                    checked = settings.showNumberRow,
                    onCheckedChange = { checked -> scope.launch { preferences.setNumberRow(checked) } },
                    testTag = "toggle_number_row"
                )

                // CATEGORY 3: Smart Typing & Auto-Creations
                SettingsSectionHeader(title = "3. Typing & Auto-Creations")

                SettingToggleItem(
                    title = "Gesture Typing",
                    subtitle = "Swipe to type words",
                    checked = settings.gestureTypingEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setGestureTyping(checked) } },
                    testTag = "toggle_gesture_typing"
                )

                SettingToggleItem(
                    title = "Auto-Spacing",
                    subtitle = "Automatically insert space after punctuation (. , ! ?) or suggestions",
                    checked = settings.autoSpacingEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setAutoSpacing(checked) } },
                    testTag = "toggle_auto_spacing"
                )

                SettingToggleItem(
                    title = "Auto-Correction",
                    subtitle = "Fix common typos and replace on spacebar tap",
                    checked = settings.autoCorrectionEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setAutoCorrection(checked) } },
                    testTag = "toggle_auto_correction"
                )

                SettingToggleItem(
                    title = "Smart User Learning Engine",
                    subtitle = "Learn and remember frequent custom phrasing and words",
                    checked = settings.userLearningEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setUserLearning(checked) } },
                    testTag = "toggle_user_learning"
                )

                SettingToggleItem(
                    title = "Auto-Capitalization",
                    subtitle = "Automatically capitalize first letter of sentences",
                    checked = settings.autoCapitalization,
                    onCheckedChange = { checked -> scope.launch { preferences.setAutoCapitalization(checked) } },
                    testTag = "toggle_auto_capitalization"
                )

                SettingToggleItem(
                    title = "Word suggestions",
                    subtitle = "Show in suggestion strip",
                    checked = settings.wordPredictions,
                    onCheckedChange = { checked -> scope.launch { preferences.setWordPredictions(checked) } },
                    testTag = "toggle_predictions"
                )

                // CATEGORY 4: Spelling & Grammar
                SettingsSectionHeader(title = "4. Spelling & Grammar")

                SettingToggleItem(
                    title = "Spell check",
                    subtitle = "Underline misspelled words in red",
                    checked = settings.spellCheckEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setSpellCheck(checked) } },
                    testTag = "toggle_spell_check"
                )

                SettingToggleItem(
                    title = "Grammar check",
                    subtitle = "Underline grammatical errors in blue",
                    checked = settings.grammarCheckEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setGrammarCheck(checked) } },
                    testTag = "toggle_grammar_check"
                )

                // CATEGORY 5: Suggestions & Smart Compose
                SettingsSectionHeader(title = "5. Suggestions")

                SettingToggleItem(
                    title = "Smart compose",
                    subtitle = "Suggest words inline while typing",
                    checked = settings.smartComposeEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setSmartCompose(checked) } },
                    testTag = "toggle_smart_compose"
                )

                SettingToggleItem(
                    title = "Don't suggest offensive words",
                    subtitle = "Filter profanity from predictions",
                    checked = settings.blockOffensiveWords,
                    onCheckedChange = { checked -> scope.launch { preferences.setBlockOffensiveWords(checked) } },
                    testTag = "toggle_block_offensive"
                )

                SettingToggleItem(
                    title = "Suggestion strip",
                    subtitle = "Show suggestions and access features",
                    checked = settings.suggestionStripEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setSuggestionStripEnabled(checked) } },
                    testTag = "toggle_suggestion_strip"
                )

                SettingToggleItem(
                    title = "Next-word suggestions",
                    subtitle = "Use previous context to make suggestions",
                    checked = settings.nextWordSuggestionsEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setNextWordSuggestions(checked) } },
                    testTag = "toggle_next_word_suggestions"
                )

                SettingToggleItem(
                    title = "Smart replies",
                    subtitle = "Show quick contextual reply chips",
                    checked = settings.smartRepliesEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setSmartReplies(checked) } },
                    testTag = "toggle_smart_replies"
                )

                // CATEGORY 6: Feedback & Utility
                SettingsSectionHeader(title = "6. Feedback & Clipboard")

                SettingToggleItem(
                    title = "Haptic Feedback",
                    subtitle = "Crisp vibration on each keypress",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { checked -> scope.launch { preferences.setHaptic(checked) } },
                    testTag = "toggle_haptic"
                )

                SettingToggleItem(
                    title = "Sound Effects",
                    subtitle = "Tactile mechanical audio clicks",
                    checked = settings.soundEffects,
                    onCheckedChange = { checked -> scope.launch { preferences.setSound(checked) } },
                    testTag = "toggle_sound"
                )

                SettingToggleItem(
                    title = "Clipboard History",
                    subtitle = "Track copied text snippets in header bar",
                    checked = settings.clipboardHistory,
                    onCheckedChange = { checked -> scope.launch { preferences.setClipboardHistory(checked) } },
                    testTag = "toggle_clipboard"
                )

                // CATEGORY 7: Media & Translation
                SettingsSectionHeader(title = "7. Media & Smart Tools")

                SettingToggleItem(
                    title = "Translation Tool",
                    subtitle = "Enable real-time multilingual translation bar",
                    checked = settings.translationEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setTranslationEnabled(checked) } },
                    testTag = "toggle_translation"
                )

                SettingToggleItem(
                    title = "Emoji & KLIPY GIF Search",
                    subtitle = "Integrated media drawer with search",
                    checked = settings.mediaPanelEnabled,
                    onCheckedChange = { checked -> scope.launch { preferences.setMediaPanel(checked) } },
                    testTag = "toggle_media_panel"
                )

                // CATEGORY 8: Privacy & Legal
                SettingsSectionHeader(title = "8. Privacy & Legal")

                val privacyTitle = stringResource(R.string.privacy_policy_title)
                val privacyDesc = stringResource(R.string.privacy_policy_desc)
                val privacyUrl = stringResource(R.string.privacy_policy_url)
                val privacyError = stringResource(R.string.privacy_policy_error)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, privacyError, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .testTag("panel_privacy_policy_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = privacyTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = privacyTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = privacyDesc,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in browser",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
fun SettingToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
