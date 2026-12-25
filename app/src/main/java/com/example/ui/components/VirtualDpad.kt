package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable DS-style directional pad for manual tile-by-tile character movement
 * on both the 2D Atlas Region Map and the Dungeon Explorer.
 *
 * Supports single taps and smooth press-and-hold continuous stepping.
 */
@Composable
fun VirtualDpad(
    onStep: (dx: Int, dy: Int) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 44.dp,
    actionLabel: String? = null,
    actionHighlighted: Boolean = false,
    onAction: (() -> Unit)? = null
) {
    val latestStep by rememberUpdatedState(onStep)
    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, TacticalBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            DpadKey(
                icon = Icons.Rounded.KeyboardArrowUp,
                description = "Move Up",
                tag = "dpad_up",
                size = buttonSize,
                onTrigger = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestStep(0, -1)
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DpadKey(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    description = "Move Left",
                    tag = "dpad_left",
                    size = buttonSize,
                    onTrigger = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestStep(-1, 0)
                    }
                )
                if (onAction != null && actionLabel != null) {
                    val bg = if (actionHighlighted) TacticalAmber else TacticalPanel
                    val fg = if (actionHighlighted) DarkInk else IceWhite
                    Surface(
                        shape = CircleShape,
                        color = bg,
                        border = BorderStroke(
                            1.5.dp,
                            if (actionHighlighted) TacticalAmber else TacticalBorder
                        ),
                        modifier = Modifier
                            .size(buttonSize)
                            .testTag("dpad_action")
                            .clickable(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAction()
                            })
                            .semantics {
                                contentDescription = actionLabel
                                role = Role.Button
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = actionLabel.take(2).uppercase(),
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = fg
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(buttonSize)
                            .background(TacticalPanel, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(TacticalBorder, CircleShape)
                        )
                    }
                }
                DpadKey(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    description = "Move Right",
                    tag = "dpad_right",
                    size = buttonSize,
                    onTrigger = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestStep(1, 0)
                    }
                )
            }
            DpadKey(
                icon = Icons.Rounded.KeyboardArrowDown,
                description = "Move Down",
                tag = "dpad_down",
                size = buttonSize,
                onTrigger = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestStep(0, 1)
                }
            )
        }
    }
}

@Composable
private fun DpadKey(
    icon: ImageVector,
    description: String,
    tag: String,
    size: Dp,
    onTrigger: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestTrigger by rememberUpdatedState(onTrigger)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(2.dp),
        color = if (pressed) ScannerCyan else TacticalPanel,
        border = BorderStroke(1.dp, if (pressed) ScannerCyan else TacticalBorder),
        modifier = Modifier
            .size(size)
            .testTag(tag)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    latestTrigger()
                    val repeatJob = scope.launch {
                        delay(240L)
                        while (true) {
                            latestTrigger()
                            delay(125L)
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeatJob.cancel()
                        pressed = false
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (pressed) DarkInk else IceWhite,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
