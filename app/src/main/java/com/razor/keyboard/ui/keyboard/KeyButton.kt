package com.razor.keyboard.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.razor.keyboard.data.KeyShapeOption
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

@Composable
fun RowScope.KeyButton(
    modifier: Modifier = Modifier,
    weight: Float = 1f,
    keyHeight: Dp = 48.dp,
    keyShape: KeyShapeOption = KeyShapeOption.ROUNDED,
    label: String? = null,
    subLabel: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    isSpecial: Boolean = false,
    isAccent: Boolean = false,
    keyColor: Color? = null,
    fontColor: Color? = null,
    showPreview: Boolean = true,
    testTag: String = "key_${label ?: "action"}",
    fontSizeSp: Float = 18f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val buttonCornerShape = remember(keyShape) { RoundedCornerShape(keyShape.radiusDp.dp) }

    val surfaceColor = when {
        isAccent -> MaterialTheme.colorScheme.primary
        isSpecial -> keyColor?.let { it.copy(alpha = 0.85f) } ?: MaterialTheme.colorScheme.surfaceVariant
        else -> keyColor ?: MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val contentColor = when {
        isAccent -> MaterialTheme.colorScheme.onPrimary
        isSpecial -> fontColor?.let { it.copy(alpha = 0.85f) } ?: MaterialTheme.colorScheme.onSurfaceVariant
        else -> fontColor ?: MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .weight(weight)
            .height(keyHeight)
            .padding(horizontal = 2.5.dp, vertical = 2.5.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        // Zero-frame-delay key preview bubble shown immediately on ACTION_DOWN
        if (showPreview && isPressed && !isSpecial && label != null && label.length == 1) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-46).dp)
                    .size(width = 52.dp, height = 52.dp)
                    .zIndex(10f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = label,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Key Base Surface with instant ACTION_DOWN commitment
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (isPressed) 0.dp else 1.5.dp,
                    shape = buttonCornerShape
                )
                .clip(buttonCornerShape)
                .background(if (isPressed) surfaceColor.copy(alpha = 0.7f) else surfaceColor)
                .semantics { role = Role.Button }
                .pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        val downPos = down.position
                        isPressed = true

                        // Commit immediately on ACTION_DOWN (zero wait for ACTION_UP)
                        currentOnClick()

                        try {
                            val longPressHandler = currentOnLongClick
                            if (longPressHandler != null) {
                                var pointerReleasedOrMoved = false
                                val timedResult = withTimeoutOrNull(longPressTimeout) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                        if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                            pointerReleasedOrMoved = true
                                            break
                                        }
                                        if (change.isConsumed) {
                                            // Glide typing or parent gesture took ownership on ACTION_MOVE
                                            pointerReleasedOrMoved = true
                                            break
                                        }
                                        val dist = hypot(
                                            change.position.x - downPos.x,
                                            change.position.y - downPos.y
                                        )
                                        if (dist > touchSlop) {
                                            break
                                        }
                                    }
                                    true
                                }

                                if (timedResult == null) {
                                    // Long-press timeout elapsed while stationary & unconsumed
                                    longPressHandler()
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                        if (change == null || !change.pressed || change.changedToUpIgnoreConsumed() || change.isConsumed) {
                                            break
                                        }
                                    }
                                } else if (!pointerReleasedOrMoved) {
                                    // Moved past touchSlop before timeout; await release without firing long-press
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                        if (change == null || !change.pressed || change.changedToUpIgnoreConsumed() || change.isConsumed) {
                                            break
                                        }
                                    }
                                }
                            } else {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                    if (change == null || !change.pressed || change.changedToUpIgnoreConsumed() || change.isConsumed) {
                                        break
                                    }
                                }
                            }
                        } finally {
                            isPressed = false
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Optional tiny top-right secondary label for long press hint
            if (!subLabel.isNullOrEmpty() && !isSpecial) {
                Text(
                    text = subLabel,
                    fontSize = 9.sp,
                    color = contentColor.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp, top = 2.dp)
                )
            }

            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label ?: "Key action",
                    tint = iconTint ?: contentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else if (label != null) {
                Text(
                    text = label,
                    fontSize = if (label.length > 2) (fontSizeSp * 0.72f).sp else fontSizeSp.sp,
                    fontWeight = if (isAccent || isSpecial) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
