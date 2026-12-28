package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel

/**
 * Compact HP, PP, and XP telemetry bars + accessible reorder controls
 * for Squad member cards. Enforces 48.dp touch targets on move buttons.
 */
@Composable
fun SquadVitalsBars(
    hpFraction: Float,
    hpLabel: String,
    ppFraction: Float,
    ppLabel: String,
    xpFraction: Float,
    xpLabel: String,
    slotIndex: Int,
    totalSlots: Int,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hpColor = when {
        hpFraction <= 0f -> SensorCrimson
        hpFraction <= 0.25f -> SensorCrimson
        hpFraction <= 0.5f -> TacticalAmber
        else -> TacticalEmerald
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(TacticalPanel.copy(alpha = 0.72f))
            .border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("squad_vitals_slot_$slotIndex"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VitalBarRow("HP", hpLabel, hpFraction, hpColor)
        VitalBarRow("PP", ppLabel, ppFraction, TacticalAmber)
        VitalBarRow("XP", xpLabel, xpFraction, ScannerCyan)

        if (onMoveUp != null || onMoveDown != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = "Reorder handle slot ${slotIndex + 1}",
                    tint = SlateMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (slotIndex == 0) "LEAD" else "SLOT ${slotIndex + 1}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (slotIndex == 0) TacticalEmerald else SlateMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { onMoveUp?.invoke() },
                    enabled = slotIndex > 0 && onMoveUp != null,
                    modifier = Modifier.testTag("squad_move_up_$slotIndex")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Move slot ${slotIndex + 1} up",
                        tint = if (slotIndex > 0) IceWhite else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onMoveDown?.invoke() },
                    enabled = slotIndex < totalSlots - 1 && onMoveDown != null,
                    modifier = Modifier.testTag("squad_move_down_$slotIndex")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Move slot ${slotIndex + 1} down",
                        tint = if (slotIndex < totalSlots - 1) IceWhite else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VitalBarRow(
    tag: String,
    valueLabel: String,
    fraction: Float,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = tag,
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DarkInk)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
        Text(
            text = valueLabel,
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
