package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.NuzlockeEncounterModel
import com.example.domain.NuzlockeEncounterStatus
import com.example.domain.NuzlockeRunModel
import com.example.domain.SessionWalletSnapshot
import com.example.domain.TeamWithMembers
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

/**
 * Compact collapsible DS pixel field bar surfacing active party HP pips, Poké Dollars,
 * bag item count, and active Nuzlocke run status with zero idle animation cost.
 */
@Composable
fun ActiveSessionStrip(
    wallet: SessionWalletSnapshot,
    activeTeam: TeamWithMembers?,
    activeRun: NuzlockeRunModel?,
    runEncounters: List<NuzlockeEncounterModel>,
    onToggleExpanded: (Boolean) -> Unit,
    onJumpToTeams: () -> Unit = {},
    onJumpToCampaign: () -> Unit = {},
    onOpenBag: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val expanded = wallet.sessionStripExpanded
    val partyMembers = remember(activeTeam) { activeTeam?.members?.take(6).orEmpty() }
    val partyMaxHps = remember(partyMembers) {
        partyMembers.map { m ->
            com.example.domain.MainlineMechanics.calculateStats(
                m.baseStats, m.ivs, m.evs, m.level, m.nature, m.pokemonId
            ).hp.coerceAtLeast(1)
        }
    }
    val (caughtCount, lostCount) = remember(runEncounters, activeRun?.id) {
        val runId = activeRun?.id
        if (runId == null) 0 to 0 else {
            var caught = 0
            var lost = 0
            runEncounters.forEach { enc ->
                if (enc.runId == runId) {
                    if (enc.status == NuzlockeEncounterStatus.CAUGHT || enc.status == NuzlockeEncounterStatus.BOXED) caught++
                    else if (enc.status == NuzlockeEncounterStatus.DEAD) lost++
                }
            }
            caught to lost
        }
    }

    Surface(
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface.copy(alpha = 0.94f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
            .testTag("active_session_strip")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleExpanded(!expanded) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .semantics {
                        contentDescription = "Session bar: ${if (wallet.gmInfiniteMoney) "Infinite GM" else "${wallet.pokeDollars}"} Poke Dollars, ${wallet.totalBagItems} items. Tap to ${if (expanded) "collapse" else "expand"}."
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(if (lostCount > 0) SensorCrimson else TacticalEmerald, RoundedCornerShape(1.dp))
                )
                Text(
                    text = if (wallet.gmInfiniteMoney) "GM ∞" else wallet.formattedBalance,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TacticalAmber,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onOpenBag)
                        .padding(horizontal = 8.dp)
                        .semantics { contentDescription = "Open Bag with ${wallet.totalBagItems} items" }
                        .testTag("session_strip_bag_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BAG ${wallet.totalBagItems}",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ScannerCyan,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.weight(1f))
                if (activeRun != null) {
                    Text(
                        text = "${activeRun.name.take(10)} · ${caughtCount}C/${lostCount}K",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (lostCount > 0) SensorCrimson else IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "FREE PLAY",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        color = SlateMuted,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse session bar" else "Expand session bar",
                    tint = SlateMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TacticalPanel)
                        .border(1.dp, TacticalBorder.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clickable(onClick = onJumpToTeams)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = activeTeam?.name ?: "NO SAVED TEAM",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        if (partyMembers.isEmpty()) {
                            Text(
                                text = "Tap to create party",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 10.sp,
                                color = SlateMuted
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                partyMembers.forEachIndexed { idx, m ->
                                    val max = partyMaxHps.getOrElse(idx) { 1 }
                                    val cur = m.currentHp.coerceIn(0, max)
                                    val ratio = cur.toFloat() / max.toFloat()
                                    val col = when {
                                        cur <= 0 -> SensorCrimson
                                        ratio < 0.35f -> TacticalAmber
                                        else -> TacticalEmerald
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(6.dp)
                                            .background(col, RoundedCornerShape(1.dp))
                                            .border(0.5.dp, TacticalBorder, RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clickable(onClick = onJumpToCampaign)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = "Open Nuzlocke and Campaign",
                            tint = if (activeRun != null) TacticalEmerald else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (activeRun != null) "LV CAP ${activeRun.levelCap}" else "RUNS",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeRun != null) TacticalEmerald else SlateMuted
                        )
                    }
                }
            }
        }
    }
}
