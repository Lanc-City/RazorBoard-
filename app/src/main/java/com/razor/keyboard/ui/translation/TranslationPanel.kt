package com.razor.keyboard.ui.translation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.razor.keyboard.data.TOP_TRANSLATION_LANGUAGES
import com.razor.keyboard.data.TranslationEngine
import com.razor.keyboard.ui.keyboard.DirectTypingInputBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TranslationPanel(
    translationEngine: TranslationEngine,
    inputState: MutableState<String>,
    isInputActive: Boolean,
    submitSignal: Int,
    onActivateInput: () -> Unit,
    sourceLang: String,
    targetLang: String,
    isLiveMode: Boolean,
    onLanguagesChanged: (source: String, target: String) -> Unit,
    onLiveModeToggled: (Boolean) -> Unit,
    onCommitTranslation: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var inputText by inputState
    var translatedText by remember { mutableStateOf("") }
    var isTranslating by remember { mutableStateOf(false) }

    var showSourceDropdown by remember { mutableStateOf(false) }
    var showTargetDropdown by remember { mutableStateOf(false) }

    // Automatically translate whenever typed text or selected language pair changes
    LaunchedEffect(inputText, sourceLang, targetLang) {
        if (inputText.isBlank()) {
            translatedText = ""
            isTranslating = false
        } else {
            delay(220)
            isTranslating = true
            translatedText = translationEngine.translate(inputText, sourceLang, targetLang)
            isTranslating = false
        }
    }

    // Handle keyboard Enter / Submit signal cleanly
    LaunchedEffect(submitSignal) {
        if (submitSignal > 0 && inputText.isNotBlank()) {
            val payload = if (translatedText.isNotBlank()) {
                translatedText
            } else {
                isTranslating = true
                val res = translationEngine.translate(inputText, sourceLang, targetLang)
                isTranslating = false
                res
            }
            if (payload.isNotBlank()) {
                onCommitTranslation(payload)
                inputText = ""
                translatedText = ""
            }
        }
    }

    val sourceLanguageObj = TOP_TRANSLATION_LANGUAGES.find { it.code == sourceLang } ?: TOP_TRANSLATION_LANGUAGES.first()
    val targetLanguageObj = TOP_TRANSLATION_LANGUAGES.find { it.code == targetLang } ?: TOP_TRANSLATION_LANGUAGES[2]

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("translation_panel"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // Gboard Translate Top Controls Row: Back | [Source Pill <-> Target Pill] | Live | Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Keyboard",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Centered Language Selection Pills Bar ("English <-> Spanish")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showSourceDropdown = true }
                                .testTag("source_lang_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sourceLanguageObj.flag} ${sourceLanguageObj.name}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSourceDropdown,
                            onDismissRequest = { showSourceDropdown = false }
                        ) {
                            TOP_TRANSLATION_LANGUAGES.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.flag} ${lang.name}", fontSize = 12.sp) },
                                    onClick = {
                                        onLanguagesChanged(lang.code, targetLang)
                                        showSourceDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            val newSource = if (targetLang == "auto") "en" else targetLang
                            val newTarget = if (sourceLang == "auto") "en" else sourceLang
                            onLanguagesChanged(newSource, newTarget)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Swap Languages",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showTargetDropdown = true }
                                .testTag("target_lang_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${targetLanguageObj.flag} ${targetLanguageObj.name}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showTargetDropdown,
                            onDismissRequest = { showTargetDropdown = false }
                        ) {
                            TOP_TRANSLATION_LANGUAGES.filter { it.code != "auto" }.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.flag} ${lang.name}", fontSize = 12.sp) },
                                    onClick = {
                                        onLanguagesChanged(sourceLang, lang.code)
                                        showTargetDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Right: Live Toggle + Close
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Live",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiveMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Switch(
                        checked = isLiveMode,
                        onCheckedChange = onLiveModeToggled,
                        modifier = Modifier
                            .size(width = 36.dp, height = 22.dp)
                            .testTag("toggle_live_translation")
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Translation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // IME-isolated "Type here to translate" input pill bound directly to MutableState<String>
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DirectTypingInputBox(
                    value = inputText,
                    placeholder = "Type here to translate",
                    leadingIcon = Icons.Default.Translate,
                    isActive = isInputActive,
                    onActivate = onActivateInput,
                    onClear = {
                        inputText = ""
                        translatedText = ""
                    },
                    onPasteText = { pasted ->
                        inputText = pasted
                        onActivateInput()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("translation_input_field")
                )

                if (translatedText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onCommitTranslation(translatedText)
                            inputText = ""
                            translatedText = ""
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("insert_translation_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Insert Translation",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insert", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Translated Result Preview Line
            if (translatedText.isNotBlank() || isTranslating) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Translating...",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "➜ $translatedText",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        scope.launch {
                                            onCommitTranslation(translatedText)
                                            inputText = ""
                                            translatedText = ""
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
