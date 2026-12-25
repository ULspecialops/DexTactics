package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LcdWell
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateLight
import com.example.ui.theme.TacticalBorder

/**
 * DS Gen 4-5 pixel-framed battle result banner with KO tally, turn count,
 * and accessible 48dp rematch / save-replay actions.
 */
@Composable
internal fun BattleVictoryBanner(
    winnerLabel: String,
    winnerColor: Color,
    turnNumber: Int,
    sideAKos: Int,
    sideBKos: Int,
    sideALabel: String,
    sideBLabel: String,
    onRematch: () -> Unit,
    onSaveReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    TacticalPanelCard(borderColor = winnerColor, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MilitaryTech,
                    contentDescription = "Winner",
                    tint = winnerColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "RESULT: ${winnerLabel.uppercase()}",
                    fontFamily = SilkscreenFontFamily,
                    fontSize = 13.sp,
                    color = winnerColor,
                    modifier = Modifier.testTag("battle_victory_title")
                )
            }

            LcdWell(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = sideALabel.uppercase().take(10),
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = SlateLight
                        )
                        Text(
                            text = "KO $sideAKos",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = winnerColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, winnerColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "T$turnNumber",
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 10.sp,
                            color = winnerColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = sideBLabel.uppercase().take(10),
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = SlateLight
                        )
                        Text(
                            text = "KO $sideBKos",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = winnerColor, contentColor = com.example.ui.theme.DarkInk),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("battle_rematch_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("REMATCH", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onSaveReplay,
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, TacticalBorder),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("battle_save_replay_btn")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("REPLAY", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}
