package com.razor.keyboard.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.razor.keyboard.data.KeyShapeOption
import kotlin.math.abs

@Composable
fun RowScope.SpacebarTrackpad(
    modifier: Modifier = Modifier,
    weight: Float = 4.2f,
    keyHeight: Dp = 48.dp,
    keyShape: KeyShapeOption = KeyShapeOption.ROUNDED,
    label: String = "English (US)",
    keyColor: Color? = null,
    fontColor: Color? = null,
    onSpaceTap: () -> Unit,
    onDragStartCancelSpace: () -> Unit = {},
    onDragDelta: (Float) -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    val currentOnSpaceTap by rememberUpdatedState(onSpaceTap)
    val currentOnDragStartCancelSpace by rememberUpdatedState(onDragStartCancelSpace)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)

    val cornerShape = remember(keyShape) { RoundedCornerShape(keyShape.radiusDp.dp) }
    val surfaceColor = keyColor ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val activeColor = MaterialTheme.colorScheme.secondaryContainer
    val textColor = fontColor ?: MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .weight(weight)
            .height(keyHeight)
            .padding(horizontal = 2.5.dp, vertical = 2.5.dp)
            .testTag("key_spacebar"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (isPressed || isDragging) 0.dp else 1.5.dp,
                    shape = cornerShape
                )
                .clip(cornerShape)
                .background(if (isDragging || isPressed) activeColor else surfaceColor)
                .pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        isPressed = true
                        isDragging = false
                        var totalDragX = 0f
                        var trackpadActive = false

                        // Commit space immediately on ACTION_DOWN
                        currentOnSpaceTap()

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                                    break
                                }

                                if (event.type == PointerEventType.Move) {
                                    val dx = change.position.x - change.previousPosition.x
                                    if (!trackpadActive) {
                                        totalDragX += dx
                                        if (abs(totalDragX) > touchSlop) {
                                            trackpadActive = true
                                            isDragging = true
                                            change.consume()
                                            currentOnDragStartCancelSpace()
                                            currentOnDragDelta(totalDragX)
                                        }
                                    } else {
                                        change.consume()
                                        if (dx != 0f) {
                                            currentOnDragDelta(dx)
                                        }
                                    }
                                }
                            }
                        } finally {
                            isPressed = false
                            isDragging = false
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isDragging) "◄  SLIDE TO MOVE CURSOR  ►" else label,
                fontSize = if (isDragging) 11.sp else 13.sp,
                fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Medium,
                color = if (isDragging) MaterialTheme.colorScheme.primary else textColor
            )
        }
    }
}
