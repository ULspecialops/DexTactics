package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LcdWellBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalBorderBright
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

/**
 * Grounded Handheld Pokedex bottom sheet replacing centered pop-up dialogs for map & GM flows.
 * Features a machined top handle notch, enamel indicator lens dot, and crisp header divider.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Color = SensorCrimson,
    skipPartiallyExpanded: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TacticalSurface,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .background(TacticalBorderBright)
                        .border(1.dp, TacticalBorder)
                )
            }
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(accent)
                        .border(1.5.dp, TacticalBorderBright)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    trailing()
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("field_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.cd_close),
                        tint = SlateLight
                    )
                }
            }
            HorizontalDivider(color = TacticalBorder, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                content = content
            )
        }
    }
}

/**
 * Recessed LCD-style display well for crisp numeric readouts, odds, stats, and hardware meters.
 */
@Composable
fun LcdWell(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LcdWellBg,
    borderColor: Color = TacticalBorder,
    padding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(2.dp),
        color = backgroundColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Open hairline-divided ledger row replacing nested bordered cards inside lists.
 */
@Composable
fun LedgerRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leading != null) leading()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) trailing()
        }
        if (showDivider) {
            HorizontalDivider(color = TacticalBorder.copy(alpha = 0.7f), thickness = 1.dp)
        }
    }
}

/**
 * Compact hardware chassis LED indicator strip for screen headers.
 */
@Composable
fun PokedexLensBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    primaryLensColor: Color = ScannerCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(color = TacticalSurface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Crisp DS cartridge header indicator blocks
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(primaryLensColor)
                            .border(1.5.dp, TacticalBorderBright)
                    )
                    Box(Modifier.size(4.dp).background(SensorCrimson))
                    Box(Modifier.size(4.dp).background(TacticalAmber))
                    Box(Modifier.size(4.dp).background(TacticalEmerald))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) trailing()
            }
            HorizontalDivider(color = TacticalBorder, thickness = 1.dp)
        }
    }
}

/**
 * Compact LED status chip — avoids monospace bloat on plain words while keeping crisp hardware contrast.
 */
@Composable
fun HardwareBadge(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    numeric: Boolean = false
) {
    val bg = if (filled) accent else accent.copy(alpha = 0.14f)
    val fg = if (filled) DarkInk else accent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = if (filled) 0.9f else 0.55f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = if (numeric) IbmPlexMonoFontFamily else MaterialTheme.typography.labelSmall.fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Hardware 3-shake indicator LED row for the Capture Calculator throw simulation.
 */
@Composable
fun PokeballShakeIndicator(
    throwSerial: Int,
    shakes: Int,
    caught: Boolean,
    ecoMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val wobble = remember { Animatable(0f) }
    LaunchedEffect(throwSerial) {
        if (throwSerial > 0 && !ecoMode) {
            repeat(shakes.coerceIn(0, 3)) {
                wobble.animateTo(12f, tween(90))
                wobble.animateTo(-12f, tween(140))
                wobble.animateTo(0f, tween(90))
            }
        } else {
            wobble.snapTo(0f)
        }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Drawn minimalist hardware ball emblem
        Box(
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { rotationZ = wobble.value }
                .clip(CircleShape)
                .background(if (caught && throwSerial > 0) TacticalEmerald else SensorCrimson)
                .border(2.dp, IceWhite, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .align(Alignment.BottomCenter)
                    .background(TacticalSurface)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(IceWhite)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TacticalSurface)
                    .border(2.dp, IceWhite, CircleShape)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 1..3) {
                val lit = throwSerial > 0 && (caught || i <= shakes)
                val color = when {
                    !lit -> TacticalPanel
                    caught -> TacticalEmerald
                    else -> TacticalAmber
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, if (lit) color else TacticalBorderBright, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(2.dp))
        Text(
            text = when {
                throwSerial == 0 -> "Ready"
                caught -> "Caught!"
                shakes == 3 -> "Broke free (3 shakes!)"
                shakes == 0 -> "Broke free immediately"
                else -> "Broke free ($shakes shake${if (shakes == 1) "" else "s"})"
            },
            style = MaterialTheme.typography.labelLarge,
            color = when {
                throwSerial == 0 -> SlateMuted
                caught -> TacticalEmerald
                else -> SensorCrimson
            }
        )
    }
}
