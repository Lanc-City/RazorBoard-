package com.razor.keyboard.ui.keyboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.razor.keyboard.speech.VoiceState
import kotlinx.coroutines.delay

@Composable
fun SuggestionStrip(
    suggestions: List<String>,
    emojiSuggestions: List<String> = emptyList(),
    smartComposePhrase: String? = null,
    smartReplies: List<String> = emptyList(),
    voiceState: VoiceState,
    inputSessionId: Int = 0,
    onSuggestionClick: (String) -> Unit,
    onSmartComposeClick: (String) -> Unit = {},
    onSmartReplyClick: (String) -> Unit = {},
    onEmojiSuggestionClick: (String) -> Unit = onSuggestionClick,
    onGridClick: () -> Unit,
    onMicClick: () -> Unit,
    onCancelVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animate appearance whenever switching between input fields
    var stripVisible by remember { mutableStateOf(true) }
    LaunchedEffect(inputSessionId) {
        if (inputSessionId > 0) {
            stripVisible = false
            delay(45)
            stripVisible = true
        }
    }

    AnimatedVisibility(
        visible = stripVisible,
        enter = fadeIn(tween(180)) + expandVertically(tween(180)) + slideInVertically(tween(180)) { -it / 3 },
        exit = fadeOut(tween(90)) + shrinkVertically(tween(90)) + slideOutVertically(tween(90)) { -it / 3 }
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("suggestion_strip"),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            AnimatedContent(
                targetState = when (voiceState) {
                    is VoiceState.Listening -> 1
                    is VoiceState.Error -> 2
                    else -> 0
                },
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "strip_voice_transition"
            ) { mode ->
                when (mode) {
                    1 -> ListeningBannerRow(onCancelVoice = onCancelVoice)
                    2 -> VoiceErrorBannerRow(
                        message = (voiceState as? VoiceState.Error)?.message ?: "Voice input unavailable",
                        onDismiss = onCancelVoice
                    )
                    else -> DefaultSuggestionStripRow(
                        suggestions = suggestions,
                        emojiSuggestions = emojiSuggestions,
                        smartComposePhrase = smartComposePhrase,
                        smartReplies = smartReplies,
                        onSuggestionClick = onSuggestionClick,
                        onSmartComposeClick = onSmartComposeClick,
                        onSmartReplyClick = onSmartReplyClick,
                        onEmojiSuggestionClick = onEmojiSuggestionClick,
                        onGridClick = onGridClick,
                        onMicClick = onMicClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultSuggestionStripRow(
    suggestions: List<String>,
    emojiSuggestions: List<String>,
    smartComposePhrase: String?,
    smartReplies: List<String>,
    onSuggestionClick: (String) -> Unit,
    onSmartComposeClick: (String) -> Unit,
    onSmartReplyClick: (String) -> Unit,
    onEmojiSuggestionClick: (String) -> Unit,
    onGridClick: () -> Unit,
    onMicClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Gboard Apps / Quick Actions Grid Button
        IconButton(
            onClick = onGridClick,
            modifier = Modifier
                .size(40.dp)
                .testTag("suggestion_grid_button")
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Expand Utilities",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Center: Smart Compose, Word Predictions, Smart Replies & Emoji Chips
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (!smartComposePhrase.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier
                        .height(30.dp)
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSmartComposeClick(smartComposePhrase) }
                        .testTag("smart_compose_chip")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "✨ $smartComposePhrase",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val maxWords = when {
                !smartComposePhrase.isNullOrBlank() -> 1
                emojiSuggestions.isNotEmpty() -> 2
                else -> 3
            }
            val displayedWords = suggestions.take(maxWords)

            if (displayedWords.isEmpty() && emojiSuggestions.isEmpty() && smartComposePhrase.isNullOrBlank()) {
                if (smartReplies.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        smartReplies.take(3).forEachIndexed { idx, reply ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSmartReplyClick(reply) }
                                    .testTag("smart_reply_chip_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = reply,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                displayedWords.forEachIndexed { index, suggestion ->
                    val isPrimaryWord = (index == 0 && displayedWords.size <= 2) || index == 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSuggestionClick(suggestion) }
                            .testTag("suggestion_item_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = suggestion,
                            fontSize = if (isPrimaryWord) 15.sp else 14.sp,
                            fontWeight = if (isPrimaryWord) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPrimaryWord) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (index < displayedWords.lastIndex || emojiSuggestions.isNotEmpty()) {
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .height(18.dp)
                                .width(1.dp)
                        )
                    }
                }

                // Inline Emoji Prediction Chips
                if (emojiSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        emojiSuggestions.take(2).forEachIndexed { idx, emoji ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onEmojiSuggestionClick(emoji) }
                                    .testTag("emoji_suggestion_chip_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 17.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Stock Gboard Voice Dictation Mic Button
        IconButton(
            onClick = onMicClick,
            modifier = Modifier
                .size(40.dp)
                .testTag("suggestion_mic_button")
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Dictation",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningBannerRow(onCancelVoice: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_listening_pulse")
    val outerScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_scale"
    )
    val outerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_alpha"
    )
    val barWave by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            // Multi-ring pulsing Gboard microphone indicator
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .scale(outerScale)
                        .alpha(outerAlpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Listening Active",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "Speak now...",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Animated voice equalizer dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(barWave, 1.35f - barWave, barWave).forEach { factor ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((6f + 10f * factor.coerceIn(0f, 1f)).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        IconButton(
            onClick = onCancelVoice,
            modifier = Modifier
                .size(36.dp)
                .testTag("cancel_voice_button")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel Voice Dictation",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun VoiceErrorBannerRow(
    message: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.MicOff,
                contentDescription = "Voice Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss Error",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
