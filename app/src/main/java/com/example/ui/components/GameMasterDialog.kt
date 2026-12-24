package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BattleArenaState
import com.example.domain.BattleSlotId
import com.example.domain.BattleStatKind
import com.example.domain.ForceOutcome
import com.example.domain.GameMasterController
import com.example.domain.HeldItem
import com.example.domain.MajorStatus
import com.example.domain.PokeType
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameMasterDialog(
    state: BattleArenaState,
    slot: BattleSlotId,
    onApply: (BattleArenaState) -> Unit,
    onDismiss: () -> Unit
) {
    val unit = state.unitAt(slot)
    if (unit == null) {
        androidx.compose.runtime.LaunchedEffect(slot) { onDismiss() }
        return
    }
    val ov = state.gm.overrideFor(slot)
    var tab by remember { mutableIntStateOf(0) }
    var directHpInput by remember(unit.currentHp) { mutableStateOf(unit.currentHp.toString()) }
    var abilityInput by remember(unit.ability) { mutableStateOf(unit.ability) }
    var bonusStat by remember { mutableStateOf(BattleStatKind.ATK) }
    var bonusFlat by remember { mutableStateOf("0") }
    var bonusPct by remember { mutableStateOf("25") }
    var bonusTurns by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Game Master · ${slot.label}", style = MaterialTheme.typography.titleLarge)
                    Text("${unit.name} (${unit.currentHp}/${unit.maxHp} HP)", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TacticalAmber)
                }
                TextButton(
                    onClick = { onApply(GameMasterController.resetAll(state)) },
                    modifier = Modifier.testTag("gm_reset_all_button")
                ) {
                    Text("Reset All", color = SensorCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("HP/Stats", "Overrides", "Unit/Field").forEachIndexed { idx, label ->
                        TacticalPillButton(label, tab == idx, { tab = idx }, accentColor = TacticalAmber, modifier = Modifier.weight(1f))
                    }
                }
                HorizontalDivider(color = TacticalBorder)

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    when (tab) {
                        0 -> {
                            // HP Controls
                            item {
                                SectionEyebrow("HP Controls", accent = TacticalEmerald)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(-50, -10, -1, 1, 10, 50).forEach { d ->
                                        TacticalPillButton(if (d > 0) "+$d" else "$d", false, {
                                            onApply(GameMasterController.adjustHpExact(state, slot, d))
                                        }, accentColor = if (d > 0) TacticalEmerald else SensorCrimson)
                                    }
                                    TacticalPillButton("-25%", false, { onApply(GameMasterController.adjustHpPercent(state, slot, -25)) }, accentColor = SensorCrimson)
                                    TacticalPillButton("+25%", false, { onApply(GameMasterController.adjustHpPercent(state, slot, 25)) }, accentColor = TacticalEmerald)
                                    TacticalPillButton("Faint", unit.isFainted, { onApply(GameMasterController.faint(state, slot)) }, accentColor = SensorCrimson, modifier = Modifier.testTag("gm_faint_button"))
                                    TacticalPillButton("Revive", false, { onApply(GameMasterController.revive(state, slot, 100)) }, accentColor = TacticalEmerald)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = directHpInput,
                                        onValueChange = { directHpInput = it.filter(Char::isDigit) },
                                        label = { Text("Set exact HP") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        directHpInput.toIntOrNull()?.let { onApply(GameMasterController.setHp(state, slot, it)) }
                                    }) { Text("Set") }
                                }
                            }

                            // 7 Stat Stages (-6 to +6)
                            item {
                                SectionEyebrow("Stat Stages (-6 to +6)", accent = ScannerCyan)
                                Spacer(Modifier.height(4.dp))
                                BattleStatKind.entries.forEach { st ->
                                    val cur = unit.stageFor(st)
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${st.fullLabel} (${if (cur > 0) "+$cur" else "$cur"})", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TacticalPillButton("-1", false, { onApply(GameMasterController.setStage(state, slot, st, cur - 1)) }, accentColor = SensorCrimson)
                                            TacticalPillButton("0", cur == 0, { onApply(GameMasterController.setStage(state, slot, st, 0)) }, accentColor = SlateMuted)
                                            TacticalPillButton("+1", false, { onApply(GameMasterController.setStage(state, slot, st, cur + 1)) }, accentColor = TacticalEmerald)
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                }
                            }

                            // Flat / % Timed Stat Bonuses (separate from normal stages)
                            item {
                                SectionEyebrow("GM Stat Bonuses (Separate from Stages)", accent = TacticalViolet)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(BattleStatKind.ATK, BattleStatKind.DEF, BattleStatKind.SPA, BattleStatKind.SPD, BattleStatKind.SPE).forEach { st ->
                                        TacticalPillButton(st.shortLabel, bonusStat == st, { bonusStat = st }, accentColor = TacticalViolet)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = bonusFlat, onValueChange = { bonusFlat = it }, label = { Text("Flat") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = bonusPct, onValueChange = { bonusPct = it }, label = { Text("%") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = bonusTurns, onValueChange = { bonusTurns = it }, label = { Text("Turns") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = {
                                        onApply(
                                            GameMasterController.addBonus(
                                                state, slot, bonusStat,
                                                bonusFlat.toIntOrNull() ?: 0,
                                                bonusPct.toIntOrNull() ?: 0,
                                                bonusTurns.toIntOrNull()?.takeIf { it > 0 }
                                            )
                                        )
                                    }, modifier = Modifier.weight(1f)) { Text("Add Bonus") }
                                    TextButton(onClick = { onApply(GameMasterController.clearBonuses(state, slot)) }) { Text("Clear", color = SensorCrimson) }
                                }
                                ov.bonuses.forEach { b ->
                                    Text("• ${b.badgeText()}", fontSize = 11.sp, color = TacticalViolet, fontFamily = JetBrainsMonoFontFamily)
                                }
                            }
                        }

                        1 -> {
                            // Forced Accuracy
                            item {
                                SectionEyebrow("Accuracy Overrides", accent = TacticalAmber)
                                Text("Per-Unit (${slot.label}):", fontSize = 11.sp, color = SlateMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ForceOutcome.entries.forEach { out ->
                                        TacticalPillButton(out.label, ov.forcedAccuracy == out, {
                                            onApply(GameMasterController.setAccuracyOverride(state, slot, out))
                                        }, accentColor = TacticalAmber, modifier = Modifier.weight(1f))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Turn-Wide (All Pokémon):", fontSize = 11.sp, color = SlateMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ForceOutcome.entries.forEach { out ->
                                        TacticalPillButton(out.label, state.gm.turnWideAccuracy == out, {
                                            onApply(GameMasterController.setTurnWideAccuracy(state, out))
                                        }, accentColor = SensorCrimson, modifier = Modifier.weight(1f))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Per-Move Override:", fontSize = 11.sp, color = SlateMuted)
                                unit.moves.forEachIndexed { idx, mv ->
                                    val cur = ov.moveAccuracyOverrides[idx] ?: ForceOutcome.NORMAL
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(mv.displayName, fontSize = 11.5.sp, modifier = Modifier.width(105.dp), maxLines = 1)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ForceOutcome.entries.forEach { out ->
                                                val short = when (out) { ForceOutcome.NORMAL -> "Nrm"; ForceOutcome.FORCE_HIT -> "Hit"; ForceOutcome.FORCE_MISS -> "Miss" }
                                                TacticalPillButton(short, cur == out, {
                                                    onApply(GameMasterController.setMoveAccuracyOverride(state, slot, idx, out))
                                                }, accentColor = ScannerCyan)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Separate Bypass Flags (Force Hit respects Protect/Immunity by default):", fontSize = 10.5.sp, color = SlateMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TacticalPillButton("Bypass Protect", ov.bypassProtect, {
                                        onApply(GameMasterController.setBypassFlags(state, slot, !ov.bypassProtect, ov.bypassImmunity))
                                    }, accentColor = TacticalViolet, modifier = Modifier.weight(1f))
                                    TacticalPillButton("Bypass Immunity", ov.bypassImmunity, {
                                        onApply(GameMasterController.setBypassFlags(state, slot, ov.bypassProtect, !ov.bypassImmunity))
                                    }, accentColor = TacticalViolet, modifier = Modifier.weight(1f))
                                }
                            }

                            // Crit, Secondary, Status RNG, Damage Roll
                            item {
                                SectionEyebrow("RNG Outcome Forces", accent = ScannerCyan)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TacticalPillButton("Force Crit", ov.forceCrit == true, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, forceCrit = if (ov.forceCrit == true) null else true, forceSecondary = ov.forceSecondary, forceFullPar = ov.forceFullParalysis, forceWake = ov.forceWakeUp, forceThaw = ov.forceThaw, rollIndex = ov.forcedDamageRollIndex))
                                    }, accentColor = SensorCrimson)
                                    TacticalPillButton("Force Secondary", ov.forceSecondary == true, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, forceCrit = ov.forceCrit, forceSecondary = if (ov.forceSecondary == true) null else true, forceFullPar = ov.forceFullParalysis, forceWake = ov.forceWakeUp, forceThaw = ov.forceThaw, rollIndex = ov.forcedDamageRollIndex))
                                    }, accentColor = TacticalAmber)
                                    TacticalPillButton("Full Par", ov.forceFullParalysis == true, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, forceCrit = ov.forceCrit, forceSecondary = ov.forceSecondary, forceFullPar = if (ov.forceFullParalysis == true) null else true, forceWake = ov.forceWakeUp, forceThaw = ov.forceThaw, rollIndex = ov.forcedDamageRollIndex))
                                    }, accentColor = TacticalAmber)
                                    TacticalPillButton("Force Wake", ov.forceWakeUp == true, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, forceCrit = ov.forceCrit, forceSecondary = ov.forceSecondary, forceFullPar = ov.forceFullParalysis, forceWake = if (ov.forceWakeUp == true) null else true, forceThaw = ov.forceThaw, rollIndex = ov.forcedDamageRollIndex))
                                    }, accentColor = TacticalEmerald)
                                    TacticalPillButton("Force Thaw", ov.forceThaw == true, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, forceCrit = ov.forceCrit, forceSecondary = ov.forceSecondary, forceFullPar = ov.forceFullParalysis, forceWake = ov.forceWakeUp, forceThaw = if (ov.forceThaw == true) null else true, rollIndex = ov.forcedDamageRollIndex))
                                    }, accentColor = ScannerCyan)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Damage Roll: ${ov.forcedDamageRollIndex?.let { "Index $it (${85 + it}%)" } ?: "Normal (Random)"}", fontSize = 11.sp, color = SlateMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TacticalPillButton("Random", ov.forcedDamageRollIndex == null, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, ov.forceCrit, ov.forceSecondary, ov.forceFullParalysis, ov.forceWakeUp, ov.forceThaw, null))
                                    }, modifier = Modifier.weight(1f))
                                    TacticalPillButton("Min (0)", ov.forcedDamageRollIndex == 0, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, ov.forceCrit, ov.forceSecondary, ov.forceFullParalysis, ov.forceWakeUp, ov.forceThaw, 0))
                                    }, modifier = Modifier.weight(1f))
                                    TacticalPillButton("Max (15)", ov.forcedDamageRollIndex == 15, {
                                        onApply(GameMasterController.setRngOverrides(state, slot, ov.forceCrit, ov.forceSecondary, ov.forceFullParalysis, ov.forceWakeUp, ov.forceThaw, 15))
                                    }, modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        2 -> {
                            // Status
                            item {
                                SectionEyebrow("Major Status", accent = TacticalAmber)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MajorStatus.entries.forEach { st ->
                                        TacticalPillButton(st.displayName, unit.status == st, {
                                            onApply(GameMasterController.setStatus(state, slot, st))
                                        }, accentColor = if (st == MajorStatus.NONE) TacticalEmerald else TacticalAmber)
                                    }
                                }
                            }

                            // PP per move
                            item {
                                SectionEyebrow("Move PP", accent = ScannerCyan)
                                unit.moves.forEachIndexed { idx, mv ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${mv.displayName} (${mv.currentPp}/${mv.maxPp})", fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TacticalPillButton("0", mv.currentPp == 0, { onApply(GameMasterController.setMovePp(state, slot, idx, 0)) }, accentColor = SensorCrimson)
                                            TacticalPillButton("-1", false, { onApply(GameMasterController.setMovePp(state, slot, idx, mv.currentPp - 1)) }, accentColor = TacticalAmber)
                                            TacticalPillButton("Max", mv.currentPp == mv.maxPp, { onApply(GameMasterController.setMovePp(state, slot, idx, mv.maxPp)) }, accentColor = TacticalEmerald)
                                        }
                                    }
                                }
                            }

                            // Ability & Held Item
                            item {
                                SectionEyebrow("Ability & Held Item", accent = TacticalViolet)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(value = abilityInput, onValueChange = { abilityInput = it }, label = { Text("Ability") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(onClick = { onApply(GameMasterController.setAbility(state, slot, abilityInput)) }) { Text("Set") }
                                }
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    HeldItem.entries.take(8).forEach { itx ->
                                        TacticalPillButton(itx.displayName, unit.heldItem == itx, {
                                            onApply(GameMasterController.setHeldItem(state, slot, itx))
                                        }, accentColor = TacticalViolet)
                                    }
                                }
                            }

                            // Field Controls
                            item {
                                SectionEyebrow("Field Overrides", accent = TacticalEmerald)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Weather.entries.forEach { w ->
                                        TacticalPillButton(w.label, state.field.weather == w, {
                                            onApply(state.copy(field = state.field.copy(weather = w)))
                                        }, accentColor = TacticalAmber)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Terrain.entries.forEach { t ->
                                        TacticalPillButton(t.label, state.field.terrain == t, {
                                            onApply(state.copy(field = state.field.copy(terrain = t)))
                                        }, accentColor = TacticalEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson)) {
                Text("Done")
            }
        }
    )
}
