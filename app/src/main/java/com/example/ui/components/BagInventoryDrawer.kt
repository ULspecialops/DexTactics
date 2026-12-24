package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.BagCategory
import com.example.domain.BagIconKind
import com.example.domain.BagItemCatalog
import com.example.domain.BagItemDef
import com.example.domain.BagUseEngine
import com.example.domain.BattleUnit
import com.example.domain.MainlineMechanics
import com.example.domain.SessionWalletSnapshot
import com.example.domain.TeamWithMembers
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LcdWellBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalBorderBright
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

private fun iconForBag(kind: BagIconKind): ImageVector = when (kind) {
    BagIconKind.BALL_STANDARD, BagIconKind.BALL_GREAT, BagIconKind.BALL_ULTRA -> Icons.Rounded.CatchingPokemon
    BagIconKind.POTION -> Icons.Rounded.LocalHospital
    BagIconKind.REVIVE -> Icons.Rounded.Favorite
    BagIconKind.ROPE -> Icons.Rounded.Route
    BagIconKind.RATIONS -> Icons.Rounded.LunchDining
}

@Composable
private fun accentForBag(kind: BagIconKind): Color = when (kind) {
    BagIconKind.BALL_STANDARD -> SensorCrimson
    BagIconKind.BALL_GREAT -> ScannerCyan
    BagIconKind.BALL_ULTRA -> TacticalAmber
    BagIconKind.POTION -> TacticalEmerald
    BagIconKind.REVIVE -> TacticalAmber
    BagIconKind.ROPE -> ScannerCyan
    BagIconKind.RATIONS -> TacticalEmerald
}

/**
 * Reusable DS Gen 4-5 handheld Bag Inventory Drawer supporting:
 * - BALLS with live CaptureRateEngine capture % inside Battle
 * - MEDICINE (Potions & Revives) targeting Battle allies or saved Teams
 * - FIELD supplies (Escape Rope exit inside Dungeons, Travel Rations)
 */
@Composable
fun BagInventoryDrawer(
    wallet: SessionWalletSnapshot,
    inBattleTarget: BattleUnit? = null,
    inBattleTurn: Int = 1,
    inBattlePlayerLevel: Int = 50,
    inBattleAllies: List<BattleUnit> = emptyList(),
    savedTeams: List<TeamWithMembers> = emptyList(),
    canThrowBall: Boolean = false,
    onThrowBall: ((String) -> Unit)? = null,
    onUseMedicineInBattle: ((itemKey: String, rosterIndex: Int) -> String)? = null,
    onUseMedicineOnTeam: ((itemKey: String, teamId: Long, memberId: Long) -> String)? = null,
    onUseFieldItem: ((String) -> Unit)? = null,
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var activeTab by remember(canThrowBall) {
        mutableStateOf(if (canThrowBall) BagCategory.BALLS else BagCategory.MEDICINE)
    }
    var selectedMedicine by remember { mutableStateOf<BagItemDef?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .border(2.dp, TacticalBorderBright, RoundedCornerShape(4.dp))
                .testTag("bag_inventory_drawer"),
            color = TacticalSurface
        ) {
            Column {
                // Header bezel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TacticalPanel)
                        .border(1.dp, TacticalBorder)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Backpack, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TRAINER BAG",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = IbmPlexMonoFontFamily,
                            color = IceWhite
                        )
                        Text(
                            "${if (wallet.gmInfiniteMoney) "GM ∞" else wallet.formattedBalance} · ${wallet.totalBagItems} items stocked",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = IbmPlexMonoFontFamily,
                            color = TacticalAmber
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("bag_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close bag", tint = IceWhite)
                    }
                }
                if (onToggleGmInfiniteMoney != null || onGrantDollars != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TacticalPanel)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onToggleGmInfiniteMoney != null) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = if (wallet.gmInfiniteMoney) TacticalAmber else TacticalSurface,
                                border = BorderStroke(1.dp, if (wallet.gmInfiniteMoney) TacticalAmber else TacticalBorder),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { onToggleGmInfiniteMoney(!wallet.gmInfiniteMoney) }
                                    .testTag("bag_gm_infinite_toggle")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        if (wallet.gmInfiniteMoney) "GM ∞ ON" else "GM ∞",
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (wallet.gmInfiniteMoney) DarkInk else TacticalAmber
                                    )
                                }
                            }
                        }
                        if (onGrantDollars != null) {
                            listOf(1000 to "+$1K", 10000 to "+$10K").forEach { (amt, lbl) ->
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = TacticalSurface,
                                    border = BorderStroke(1.dp, TacticalEmerald.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .clickable { onGrantDollars(amt) }
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            lbl,
                                            fontFamily = IbmPlexMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TacticalEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Category tabs (48.dp touch targets)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LcdWellBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BagCategory.entries.forEach { cat ->
                        val sel = activeTab == cat
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (sel) ScannerCyan else TacticalSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(3.dp))
                                .clip(RoundedCornerShape(3.dp))
                                .clickable {
                                    activeTab = cat
                                    selectedMedicine = null
                                }
                                .testTag("bag_tab_${cat.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = cat.label,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) DarkInk else IceWhite
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (feedback != null) {
                        Text(
                            text = feedback!!,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TacticalEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LcdWellBg, RoundedCornerShape(3.dp))
                                .border(1.dp, TacticalEmerald, RoundedCornerShape(3.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("bag_feedback_banner")
                        )
                    }

                    // Ally target selector when a Medicine item is selected
                    val med = selectedMedicine
                    if (med != null) {
                        Text(
                            "SELECT TARGET FOR ${med.displayName.uppercase()}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TacticalEmerald
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (inBattleAllies.isNotEmpty() && onUseMedicineInBattle != null) {
                                items(inBattleAllies.indices.toList(), key = { "b_$it" }) { idx ->
                                    val unit = inBattleAllies[idx]
                                    val eligible = if (med.revivesFainted) unit.isFainted else !unit.isFainted && unit.currentHp < unit.maxHp
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(TacticalPanel)
                                            .border(1.dp, if (eligible) TacticalEmerald else TacticalBorder, RoundedCornerShape(3.dp))
                                            .clickable(enabled = eligible) {
                                                feedback = onUseMedicineInBattle(med.key, idx)
                                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                selectedMedicine = null
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(unit.name, fontWeight = FontWeight.Bold, color = if (eligible) IceWhite else SlateMuted)
                                            Text(
                                                "${unit.currentHp}/${unit.maxHp} HP${if (unit.isFainted) " · FAINTED" else ""}",
                                                fontFamily = IbmPlexMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = if (unit.isFainted) SensorCrimson else SlateMuted
                                            )
                                        }
                                        Text(
                                            if (eligible) "USE" else "—",
                                            fontFamily = IbmPlexMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (eligible) TacticalEmerald else SlateMuted
                                        )
                                    }
                                }
                            } else if (savedTeams.isNotEmpty() && onUseMedicineOnTeam != null) {
                                val team = savedTeams.first()
                                items(team.members, key = { "m_${it.id}" }) { m ->
                                    val maxHp = MainlineMechanics.calculateStats(
                                        m.baseStats, m.ivs, m.evs, m.level, m.nature, m.pokemonId
                                    ).hp
                                    val eligible = if (med.revivesFainted) m.currentHp <= 0 else m.currentHp in 1 until maxHp
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(TacticalPanel)
                                            .border(1.dp, if (eligible) TacticalEmerald else TacticalBorder, RoundedCornerShape(3.dp))
                                            .clickable(enabled = eligible) {
                                                feedback = onUseMedicineOnTeam(med.key, team.id, m.id)
                                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                selectedMedicine = null
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.displayLabel, fontWeight = FontWeight.Bold, color = if (eligible) IceWhite else SlateMuted)
                                            Text(
                                                "${m.currentHp}/$maxHp HP${if (m.currentHp <= 0) " · FAINTED" else ""}",
                                                fontFamily = IbmPlexMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = if (m.currentHp <= 0) SensorCrimson else SlateMuted
                                            )
                                        }
                                        Text(
                                            if (eligible) "USE" else "—",
                                            fontFamily = IbmPlexMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (eligible) TacticalEmerald else SlateMuted
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { selectedMedicine = null },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Back to Items") }
                    } else {
                        val catItems = remember(activeTab) { BagItemCatalog.forCategory(activeTab) }
                        if (wallet.totalBagItems == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(LcdWellBg, RoundedCornerShape(3.dp))
                                    .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    "Your Bag is empty. Visit any Town Poké Mart on the Atlas to stock Poké Balls, Potions, Revives, and Escape Ropes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(catItems, key = { it.key }) { def ->
                                val qty = wallet.countOf(def.key)
                                val accent = accentForBag(def.icon)
                                val liveOdds = if (canThrowBall && inBattleTarget != null && def.ballType != null) {
                                    BagUseEngine.computeLiveBallOdds(
                                        ball = def.ballType,
                                        target = inBattleTarget,
                                        turnNumber = inBattleTurn,
                                        playerLevel = inBattlePlayerLevel
                                    )
                                } else null

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(TacticalPanel)
                                        .border(1.dp, if (qty > 0) accent.copy(alpha = 0.65f) else TacticalBorder, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                    ) {
                                        Icon(
                                            imageVector = iconForBag(def.icon),
                                            contentDescription = def.displayName,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${def.displayName}  ×$qty",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (qty > 0) IceWhite else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (liveOdds != null) {
                                                "${"%.1f".format(liveOdds.catchChancePct)}% catch chance · ${def.shortEffect}"
                                            } else def.shortEffect,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (liveOdds != null) TacticalEmerald else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val canAct = when (def.category) {
                                        BagCategory.BALLS -> qty > 0 && canThrowBall && onThrowBall != null
                                        BagCategory.MEDICINE -> qty > 0 && ((inBattleAllies.isNotEmpty() && onUseMedicineInBattle != null) || (savedTeams.isNotEmpty() && onUseMedicineOnTeam != null))
                                        BagCategory.FIELD -> qty > 0 && onUseFieldItem != null
                                    }
                                    Button(
                                        onClick = {
                                            when (def.category) {
                                                BagCategory.BALLS -> {
                                                    onThrowBall?.invoke(def.key)
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onDismiss()
                                                }
                                                BagCategory.MEDICINE -> selectedMedicine = def
                                                BagCategory.FIELD -> {
                                                    onUseFieldItem?.invoke(def.displayName)
                                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                    onDismiss()
                                                }
                                            }
                                        },
                                        enabled = canAct,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = DarkInk
                                        ),
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("bag_use_${def.key}")
                                    ) {
                                        Text(
                                            text = when (def.category) {
                                                BagCategory.BALLS -> "THROW"
                                                BagCategory.MEDICINE -> "USE"
                                                BagCategory.FIELD -> "USE"
                                            },
                                            fontFamily = IbmPlexMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
