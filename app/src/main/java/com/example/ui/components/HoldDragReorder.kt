package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

const val HOLD_TO_REORDER_DURATION_MS = 3000L

/**
 * Tracks active 3-second hold-to-drag state for a reorderable list section
 * hosted inside a LazyColumn or Column without hijacking normal scrolling.
 */
class HoldDragReorderState {
    var holdingKey by mutableStateOf<String?>(null)
    var holdProgress by mutableFloatStateOf(0f)
    var draggingKey by mutableStateOf<String?>(null)
    var dragOffsetY by mutableFloatStateOf(0f)
    var unlockedKey by mutableStateOf<String?>(null)

    private val itemHeights = mutableStateMapOf<String, Int>()
    var lastSwapIndex by mutableIntStateOf(-1)

    fun recordHeight(key: String, heightPx: Int) {
        if (heightPx > 0) {
            itemHeights[key] = heightPx
        }
    }

    fun heightFor(key: String, fallbackPx: Float): Float {
        return itemHeights[key]?.takeIf { it > 0 }?.toFloat() ?: fallbackPx
    }

    fun resetDrag() {
        holdingKey = null
        holdProgress = 0f
        draggingKey = null
        dragOffsetY = 0f
        lastSwapIndex = -1
    }

    fun clearUnlock() {
        unlockedKey = null
    }
}

@Composable
fun rememberHoldDragReorderState(): HoldDragReorderState = remember { HoldDragReorderState() }

/**
 * Attaches a 3-second long-press gesture that:
 *  - Cancels immediately if the user moves past touchSlop before 3s (preserving normal scroll).
 *  - Shows progress after 250ms so quick taps never flash.
 *  - After 3000ms, triggers haptic feedback, unlocks the item, and tracks vertical drag
 *    to swap items via [onMove]. Commits via [onCommit] on release.
 */
fun Modifier.holdToDragReorder(
    key: String,
    index: Int,
    itemCount: Int,
    state: HoldDragReorderState,
    enabled: Boolean = true,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onCommit: () -> Unit,
): Modifier = composed {
    if (!enabled) return@composed this

    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val currentIndex by rememberUpdatedState(index)
    val currentCount by rememberUpdatedState(itemCount)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnCommit by rememberUpdatedState(onCommit)

    val isDragging = state.draggingKey == key

    this
        .onSizeChanged { state.recordHeight(key, it.height) }
        .zIndex(if (isDragging) 10f else 0f)
        .graphicsLayer {
            if (isDragging) {
                translationY = state.dragOffsetY
                scaleX = 1.02f
                scaleY = 1.02f
                shadowElevation = 18f
            }
        }
        .pointerInput(key, enabled) {
            val touchSlop = viewConfig.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var totalPreHoldDist = 0f
                val pointerId = down.id
                var holdActivated = false
                var movedDuringDrag = false

                val holdJob = scope.launch {
                    val stepMs = 50L
                    var elapsed = 0L
                    while (elapsed < HOLD_TO_REORDER_DURATION_MS) {
                        delay(stepMs)
                        elapsed += stepMs
                        if (elapsed >= 250L) {
                            state.holdingKey = key
                            state.holdProgress = (elapsed.toFloat() / HOLD_TO_REORDER_DURATION_MS).coerceIn(0f, 1f)
                        }
                    }
                    holdActivated = true
                    state.holdingKey = null
                    state.holdProgress = 0f
                    state.draggingKey = key
                    state.unlockedKey = key
                    state.dragOffsetY = 0f
                    state.lastSwapIndex = currentIndex
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent(
                            pass = if (holdActivated) PointerEventPass.Initial else PointerEventPass.Main
                        )
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            break
                        }
                        val delta = change.positionChange()
                        if (!holdActivated) {
                            totalPreHoldDist += abs(delta.x) + abs(delta.y)
                            if (totalPreHoldDist > touchSlop * 1.4f) {
                                // User is scrolling normally; cancel hold timer cleanly.
                                holdJob.cancel()
                                if (state.holdingKey == key) {
                                    state.holdingKey = null
                                    state.holdProgress = 0f
                                }
                                break
                            }
                        } else {
                            // Active drag mode: consume pointer so parent LazyColumn does not scroll.
                            change.consume()
                            state.dragOffsetY += delta.y
                            val rowH = state.heightFor(key, 120f).coerceAtLeast(64f)
                            val threshold = rowH * 0.65f
                            val idx = state.lastSwapIndex.takeIf { it >= 0 } ?: currentIndex
                            if (state.dragOffsetY > threshold && idx < currentCount - 1) {
                                currentOnMove(idx, idx + 1)
                                state.lastSwapIndex = idx + 1
                                state.dragOffsetY -= rowH
                                movedDuringDrag = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (state.dragOffsetY < -threshold && idx > 0) {
                                currentOnMove(idx, idx - 1)
                                state.lastSwapIndex = idx - 1
                                state.dragOffsetY += rowH
                                movedDuringDrag = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                } finally {
                    holdJob.cancel()
                    if (state.holdingKey == key) {
                        state.holdingKey = null
                        state.holdProgress = 0f
                    }
                    if (holdActivated) {
                        state.draggingKey = null
                        state.dragOffsetY = 0f
                        state.lastSwapIndex = -1
                        if (movedDuringDrag) {
                            currentOnCommit()
                        }
                    }
                }
            }
        }
}

/**
 * Subtle amber progress bar visible while the user holds an item for 3 seconds.
 */
@Composable
fun HoldProgressBanner(
    visible: Boolean,
    progress: Float,
    accentColor: Color = Color(0xFFD97706),
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = accentColor,
            trackColor = accentColor.copy(alpha = 0.2f),
        )
    }
}

/**
 * Compact unlocked reorder controls shown after a 3-second hold so the user can
 * either drag vertically or tap ↑ / ↓ to place the entry exactly where they want.
 */
@Composable
fun UnlockedReorderBar(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDone: () -> Unit,
    tagPrefix: String,
    accentColor: Color = Color(0xFFD97706),
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = accentColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "ખસેડો",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "↕ ઉપર-નીચે ખસેડો",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.testTag("${tagPrefix}_up"),
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "ઉપર ખસેડો",
                        tint = if (canMoveUp) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.testTag("${tagPrefix}_down"),
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "નીચે ખસેડો",
                        tint = if (canMoveDown) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    )
                }
                IconButton(
                    onClick = onDone,
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                        .testTag("${tagPrefix}_done"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "ક્રમ રાખો",
                        tint = accentColor,
                    )
                }
            }
        }
    }
}
