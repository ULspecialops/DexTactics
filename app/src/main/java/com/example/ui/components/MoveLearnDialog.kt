package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.PendingMoveLearnPrompt
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalPanel

/**
 * DS-styled modal prompting the player to replace a move slot (or skip)
 * when a party member unlocks a new level-up move.
 */
@Composable
fun MoveLearnDialog(
    prompt: PendingMoveLearnPrompt,
    onReplaceSlot: (Int) -> Unit,
    onSkip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = TacticalPanel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NEW MOVE UNLOCKED · LV.${prompt.level}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TacticalAmber
                )
                Text(
                    text = "${prompt.nickname} wants to learn ${prompt.newMoveDisplayName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (prompt.currentMoves.size < 4) {
                        "Tap below to add ${prompt.newMoveDisplayName} to an open slot:"
                    } else {
                        "Choose a move to forget for ${prompt.newMoveDisplayName}:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                prompt.currentMoves.forEachIndexed { idx, moveName ->
                    val label = moveName.replace('-', ' ').split(' ')
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))
                            .background(TacticalPanel)
                            .clickable { onReplaceSlot(idx) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("move_learn_slot_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, color = IceWhite, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Replace", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, color = ScannerCyan)
                    }
                }
            }
        },
        confirmButton = {
            if (prompt.currentMoves.size < 4) {
                OutlinedButton(
                    onClick = { onReplaceSlot(prompt.currentMoves.size) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("move_learn_add_open_btn")
                ) {
                    Text("Learn ${prompt.newMoveDisplayName}", color = ScannerCyan)
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.heightIn(min = 48.dp).testTag("move_learn_skip_btn")
            ) {
                Text("Keep Current", color = SlateMuted)
            }
        }
    )
}
