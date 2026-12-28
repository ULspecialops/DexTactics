package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RecordedBattleOutcome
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
 * Per-member summary row shown inside the enriched post-battle result bar.
 */
data class PostBattleMemberSummary(
    val name: String,
    val level: Int,
    val xpGain: Int,
    val xpProgress: Float,
    val currentHp: Int,
    val maxHp: Int,
    val leveledUp: Boolean = false,
    val canEvolve: Boolean = false,
    val newMoveName: String? = null,
    val sentToGraveyard: Boolean = false
)

/**
 * Post-battle DS pixel-framed Session Result Bar linking Battle outcomes directly to
 * XP progress bars, loot drops, fainted/Nuzlocke graveyard warnings, Living Dex, and Journal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BattleSessionResultBar(
    outcome: RecordedBattleOutcome,
    recordedMessage: String?,
    onRecordWildResult: (String) -> Unit,
    modifier: Modifier = Modifier,
    partySummaries: List<PostBattleMemberSummary> = emptyList(),
    lootLabels: List<String> = emptyList(),
    difficultyBadge: String? = null
) {
    val ctx = outcome.encounterContext
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(TacticalPanel)
            .border(1.5.dp, if (outcome.won) TacticalEmerald else TacticalAmber, RoundedCornerShape(4.dp))
            .padding(12.dp)
            .testTag("battle_session_result_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        ctx?.isDungeonBoss == true -> "DUNGEON BOSS RESULT"
                        ctx?.isGymChallenge == true -> "TOWN GYM RESULT"
                        ctx?.isWildEncounter == true -> "WILD · ${ctx.speciesName.uppercase()} LV.${ctx.wildLevel}"
                        else -> "SESSION REWARD"
                    },
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ScannerCyan
                )
                if (!difficultyBadge.isNullOrBlank()) {
                    SummaryChip(difficultyBadge, SlateMuted)
                }
            }
            if (outcome.awardedDollars > 0) {
                Text(
                    text = "+$${outcome.awardedDollars}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TacticalAmber
                )
            }
        }

        if (lootLabels.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().testTag("battle_loot_chips"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                lootLabels.forEach { label ->
                    SummaryChip(label, TacticalAmber)
                }
            }
        }

        if (partySummaries.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("battle_party_xp_summary"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                partySummaries.forEach { m ->
                    val animXp by animateFloatAsState(
                        targetValue = m.xpProgress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 420),
                        label = "xp_bar_${m.name}"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${m.name} · Lv.${m.level}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (m.currentHp <= 0) SensorCrimson else IceWhite
                            )
                            Text(
                                text = when {
                                    m.sentToGraveyard -> "GRAVEYARD"
                                    m.currentHp <= 0 -> "FAINTED"
                                    m.xpGain > 0 -> "+${m.xpGain} XP"
                                    else -> "${m.currentHp}/${m.maxHp} HP"
                                },
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    m.sentToGraveyard || m.currentHp <= 0 -> SensorCrimson
                                    else -> ScannerCyan
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(DarkInk)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animXp)
                                    .fillMaxHeight()
                                    .background(if (m.currentHp <= 0) SensorCrimson else ScannerCyan)
                            )
                        }
                        if (m.leveledUp || m.canEvolve || m.newMoveName != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (m.leveledUp) SummaryChip("LV UP", TacticalEmerald)
                                if (m.canEvolve) SummaryChip("EVOLVE!", TacticalAmber)
                                if (m.newMoveName != null) SummaryChip("NEW: ${m.newMoveName}", ScannerCyan)
                            }
                        }
                    }
                }
            }
        }

        if (recordedMessage != null) {
            Text(
                text = recordedMessage,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = TacticalEmerald,
                modifier = Modifier.testTag("battle_session_recorded_msg")
            )
        } else if (ctx?.isWildEncounter == true) {
            Text(
                text = "Log outcome to Living Dex, active Nuzlocke run, and Journal:",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { onRecordWildResult("CAUGHT") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TacticalEmerald,
                        contentColor = DarkInk
                    ),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("battle_record_caught_btn")
                ) {
                    Text("Caught", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onRecordWildResult("DEFEATED") },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("battle_record_defeated_btn")
                ) {
                    Text("Defeated", fontSize = 11.sp, color = IceWhite, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onRecordWildResult("FLED") },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("battle_record_fled_btn")
                ) {
                    Text("Fled", fontSize = 11.sp, color = SlateMuted, maxLines = 1)
                }
            }
        } else if (ctx != null && outcome.won) {
            Text(
                text = "Logged victory & prize payout to your Journal automatically.",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalEmerald
            )
        } else {
            Spacer(Modifier.height(0.dp))
            Text(
                text = "Prize Poké Dollars added to your offline wallet.",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun SummaryChip(text: String, tint: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        fontFamily = IbmPlexMonoFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = tint,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .border(1.dp, tint.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}
