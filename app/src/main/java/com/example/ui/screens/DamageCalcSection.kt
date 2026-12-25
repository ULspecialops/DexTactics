package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BattleEffectsRegistry
import com.example.domain.CalcExtensions
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveCategory
import com.example.domain.MoveDetail
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.ui.CompareUnit
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SelectableTypeChip
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import kotlin.math.roundToInt

private data class QuickMovePreset(val name: String, val type: PokeType, val cat: MoveCategory, val bp: Int, val spread: Boolean = false)

private val calcMovePresets = listOf(
    QuickMovePreset("Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, true),
    QuickMovePreset("Moonblast", PokeType.FAIRY, MoveCategory.SPECIAL, 95),
    QuickMovePreset("Flare Blitz", PokeType.FIRE, MoveCategory.PHYSICAL, 120),
    QuickMovePreset("Close Combat", PokeType.FIGHTING, MoveCategory.PHYSICAL, 120),
    QuickMovePreset("Shadow Ball", PokeType.GHOST, MoveCategory.SPECIAL, 80),
    QuickMovePreset("Draco Meteor", PokeType.DRAGON, MoveCategory.SPECIAL, 130),
    QuickMovePreset("Make It Rain", PokeType.STEEL, MoveCategory.SPECIAL, 120, true),
    QuickMovePreset("Thunderbolt", PokeType.ELECTRIC, MoveCategory.SPECIAL, 90),
    QuickMovePreset("Ice Beam", PokeType.ICE, MoveCategory.SPECIAL, 90),
    QuickMovePreset("Heat Wave", PokeType.FIRE, MoveCategory.SPECIAL, 95, true)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DamageCalcSection(
    attacker: CompareUnit?,
    defender: CompareUnit?,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onPickUnit: (slotIsA: Boolean, pokemonId: Int) -> Unit,
    onUpdateUnit: (slotIsA: Boolean, (CompareUnit) -> CompareUnit) -> Unit,
    hasActiveBattle: Boolean = false,
    onLoadFromBattle: () -> Unit = {},
    cachedMoves: List<MoveDetail> = emptyList()
) {
    var pickingSlotA by remember { mutableStateOf<Boolean?>(null) }
    var showMovePicker by remember { mutableStateOf(false) }
    var speedTrickRoom by remember { mutableStateOf(false) }
    var defBurnedChip by remember { mutableStateOf(false) }
    var moveType by remember { mutableStateOf(PokeType.FIRE) }
    var moveCategory by remember { mutableStateOf(MoveCategory.SPECIAL) }
    var movePower by remember { mutableIntStateOf(95) }
    var moveLabel by remember { mutableStateOf("Custom Move") }
    var atkStage by remember { mutableIntStateOf(0) }
    var defStage by remember { mutableIntStateOf(0) }
    var weather by remember { mutableStateOf(Weather.NONE) }
    var terrain by remember { mutableStateOf(Terrain.NONE) }
    var isCrit by remember { mutableStateOf(false) }
    var isBurned by remember { mutableStateOf(false) }
    var hasScreen by remember { mutableStateOf(false) }
    var isDoublesSpread by remember { mutableStateOf(false) }
    var stealthRock by remember { mutableStateOf(false) }
    var spikesLayers by remember { mutableIntStateOf(0) }
    var atkTeraActive by remember { mutableStateOf(false) }
    var defTeraActive by remember { mutableStateOf(false) }

    val result = remember(
        attacker, defender, moveType, moveCategory, movePower, atkStage, defStage,
        weather, terrain, isCrit, isBurned, hasScreen, isDoublesSpread, stealthRock, spikesLayers,
        atkTeraActive, defTeraActive
    ) {
        if (attacker == null || defender == null) null
        else {
            val ignoresHazards = defender.heldItem == HeldItem.HEAVY_DUTY_BOOTS || BattleEffectsRegistry.hasMagicGuard(defender.ability)
            val defTypes = if (defTeraActive && defender.teraType != null) listOf(defender.teraType) else defender.types
            val sr = if (stealthRock) MainlineMechanics.stealthRockDamage(defender.stats.hp, defTypes, ignoresHazards) else 0
            val spk = if (spikesLayers > 0) MainlineMechanics.spikesDamage(defender.stats.hp, spikesLayers, defTypes, defender.ability, ignoresHazards) else 0
            MainlineMechanics.calculateDamage(
                attackerLevel = attacker.level,
                attackerStats = attacker.stats,
                attackerTypes = attacker.types,
                defenderStats = defender.stats,
                defenderTypes = defender.types,
                moveType = moveType,
                moveCategory = moveCategory,
                movePower = movePower,
                attackStage = atkStage,
                defenseStage = defStage,
                weather = weather,
                terrain = terrain,
                isCritical = isCrit,
                isBurned = isBurned,
                hasScreen = hasScreen,
                attackerItem = attacker.heldItem,
                defenderItem = defender.heldItem,
                attackerPokemonId = attacker.pokemonId,
                attackerTeraType = if (atkTeraActive) attacker.teraType else null,
                defenderTeraType = if (defTeraActive) defender.teraType else null,
                attackerAbility = attacker.ability,
                defenderAbility = defender.ability,
                isSpreadMove = isDoublesSpread,
                isDoubles = isDoublesSpread,
                priorResidualDamage = sr + spk
            )
        }
    }

    val extendedKo = remember(result, defender, stealthRock, spikesLayers, defTeraActive, weather, terrain, defBurnedChip) {
        if (result == null || defender == null) null
        else {
            val ignoresHazards = defender.heldItem == HeldItem.HEAVY_DUTY_BOOTS || BattleEffectsRegistry.hasMagicGuard(defender.ability)
            val defTypes = if (defTeraActive && defender.teraType != null) listOf(defender.teraType) else defender.types
            val sr = if (stealthRock) MainlineMechanics.stealthRockDamage(defender.stats.hp, defTypes, ignoresHazards) else 0
            val spk = if (spikesLayers > 0) MainlineMechanics.spikesDamage(defender.stats.hp, spikesLayers, defTypes, defender.ability, ignoresHazards) else 0
            val sandChip = if (weather == Weather.SAND) CalcExtensions.sandstormChip(defender.stats.hp, defTypes, defender.ability) else 0
            val burnChip = if (defBurnedChip) CalcExtensions.burnChip(defender.stats.hp, defender.ability) else 0
            val recovery = CalcExtensions.leftoversRecovery(defender.stats.hp, defender.heldItem) +
                CalcExtensions.grassyTerrainRecovery(defender.stats.hp, terrain, defTypes)
            CalcExtensions.computeExtendedKo(
                rolls = result.rolls,
                defenderMaxHp = defender.stats.hp,
                entryHazardDamage = sr + spk,
                endOfTurnResidual = sandChip + burnChip,
                endOfTurnRecovery = recovery
            )
        }
    }

    val evTarget = remember(attacker, defender) {
        if (attacker == null || defender == null) null
        else CalcExtensions.computeEvsToOutspeed(
            baseSpeed = attacker.baseStats.spe,
            level = attacker.level,
            nature = attacker.nature,
            ivSpe = attacker.ivs.spe,
            targetEffectiveSpeed = defender.stats.spe,
            hasChoiceScarf = attacker.heldItem == HeldItem.CHOICE_SCARF
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Load directly from active Battle Arena shortcut
        if (hasActiveBattle) {
            item {
                TacticalPillButton(
                    text = "Load Active Matchup from Battle Arena",
                    selected = true,
                    onClick = onLoadFromBattle,
                    accentColor = SensorCrimson,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        // Attacker vs Defender Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcUnitCard("ATTACKER", attacker, SideABlue, shinyMode, Modifier.weight(1f)) { pickingSlotA = true }
                IconButton(
                    onClick = {
                        if (attacker != null && defender != null) {
                            onUpdateUnit(true) { defender }
                            onUpdateUnit(false) { attacker }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap sides", tint = ScannerCyan)
                }
                CalcUnitCard("DEFENDER", defender, SideBRed, shinyMode, Modifier.weight(1f)) { pickingSlotA = false }
            }
        }

        // Exact 16-Roll Verdict & Distribution Chart
        if (result != null && defender != null) {
            item {
                val verdictColor = when {
                    result.ohkoChancePct == 100 -> TacticalEmerald
                    result.ohkoChancePct > 0 -> TacticalAmber
                    result.twoHitKoChancePct >= 80 -> ScannerCyan
                    else -> SensorCrimson
                }
                TacticalPanelCard(borderColor = verdictColor.copy(alpha = 0.5f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(moveLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${result.minDamage}–${result.maxDamage} (${"%.1f".format(result.minPercent)}–${"%.1f".format(result.maxPercent)}%)",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(shape = RoundedCornerShape(3.dp), color = verdictColor) {
                            Text(
                                text = result.koSummary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = com.example.ui.theme.DarkInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(result.formulaBreakdown, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, color = SlateMuted)
                    Spacer(Modifier.height(10.dp))

                    // Exact OHKO / 2HKO / 3HKO & Residual Breakdown
                    if (extendedKo != null) {
                        ExtendedKoSummaryBar(extendedKo)
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RollStatPill("OHKO", "${result.ohkoChancePct}%", TacticalEmerald, Modifier.weight(1f))
                            RollStatPill("2HKO", "${result.twoHitKoChancePct}%", ScannerCyan, Modifier.weight(1f))
                            RollStatPill("DEF HP", "${defender.stats.hp}", SideBRed, Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    // Visual 16-Roll Bar Chart
                    Text("ALL 16 POSSIBLE DAMAGE ROLLS", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    val barMax = maxOf(result.maxDamage, defender.stats.hp).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        result.rolls.forEach { roll ->
                            val frac = (roll.toFloat() / barMax).coerceIn(0.08f, 1f)
                            val c = when {
                                roll >= defender.stats.hp -> TacticalEmerald
                                roll * 2 >= defender.stats.hp -> ScannerCyan
                                else -> TacticalAmber
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((56f * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(c)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = result.rolls.joinToString(", "),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Tap Attacker and Defender above to run an exact 16-roll Showdown-style calculation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            }
        }

        // Move Quick Presets, Cached Dex Move Picker & Power Controls
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionEyebrow("Move Configuration", accent = ScannerCyan)
                    if (cachedMoves.isNotEmpty()) {
                        TacticalPillButton(
                            text = "Dex Moves (${cachedMoves.count { (it.power ?: 0) > 0 }})",
                            selected = showMovePicker,
                            onClick = { showMovePicker = true },
                            accentColor = TacticalEmerald
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(calcMovePresets) { preset ->
                        TacticalPillButton(
                            text = "${preset.name} (${preset.bp})",
                            selected = moveLabel == preset.name,
                            onClick = {
                                moveLabel = preset.name
                                moveType = preset.type
                                moveCategory = preset.cat
                                movePower = preset.bp
                                isDoublesSpread = preset.spread
                            },
                            accentColor = preset.type.color
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BASE POWER", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Text("$movePower BP", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = SensorCrimson)
                }
                Slider(
                    value = movePower.toFloat(),
                    onValueChange = { movePower = (it.roundToInt() / 5) * 5; moveLabel = "Custom Move" },
                    valueRange = 20f..200f,
                    colors = SliderDefaults.colors(thumbColor = SensorCrimson, activeTrackColor = SensorCrimson)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TacticalPillButton("Physical", moveCategory == MoveCategory.PHYSICAL, { moveCategory = MoveCategory.PHYSICAL }, Modifier.weight(1f), SensorCrimson)
                    TacticalPillButton("Special", moveCategory == MoveCategory.SPECIAL, { moveCategory = MoveCategory.SPECIAL }, Modifier.weight(1f), ScannerCyan)
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PokeType.entries) { t ->
                        SelectableTypeChip(t, moveType == t, { moveType = t }, compact = true)
                    }
                }
            }
        }

        // Modifiers: Stages, Hazards, Weather, Terrain, Tera, Held Items
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("Field, Items & Hazards", accent = TacticalViolet)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TacticalPillButton("Crit 1.5×", isCrit, { isCrit = !isCrit }, accentColor = TacticalAmber)
                    TacticalPillButton("Burn ½×", isBurned, { isBurned = !isBurned }, accentColor = SensorCrimson)
                    TacticalPillButton("Def BRN Chip", defBurnedChip, { defBurnedChip = !defBurnedChip }, accentColor = SensorCrimson)
                    TacticalPillButton("Screen", hasScreen, { hasScreen = !hasScreen }, accentColor = ScannerCyan)
                    TacticalPillButton("Doubles ¾×", isDoublesSpread, { isDoublesSpread = !isDoublesSpread }, accentColor = TacticalViolet)
                    TacticalPillButton("Stealth Rock", stealthRock, { stealthRock = !stealthRock }, accentColor = Color(0xFFB45309))
                    TacticalPillButton("Spikes ×$spikesLayers", spikesLayers > 0, { spikesLayers = (spikesLayers + 1) % 4 }, accentColor = Color(0xFF92400E))
                    if (attacker != null) {
                        TacticalPillButton("Atk Tera", atkTeraActive, { atkTeraActive = !atkTeraActive }, accentColor = TacticalViolet)
                    }
                    if (defender != null) {
                        TacticalPillButton("Def Tera", defTeraActive, { defTeraActive = !defTeraActive }, accentColor = TacticalViolet)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ATK STAGE: ${if (atkStage >= 0) "+$atkStage" else atkStage}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, color = SideABlue)
                        Slider(value = atkStage.toFloat(), onValueChange = { atkStage = it.roundToInt() }, valueRange = -6f..6f)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DEF STAGE: ${if (defStage >= 0) "+$defStage" else defStage}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, color = SideBRed)
                        Slider(value = defStage.toFloat(), onValueChange = { defStage = it.roundToInt() }, valueRange = -6f..6f)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(Weather.entries) { w -> TacticalPillButton(w.label, weather == w, { weather = w }, accentColor = TacticalAmber) }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(Terrain.entries) { t -> TacticalPillButton(t.label, terrain == t, { terrain = t }, accentColor = TacticalEmerald) }
                }

                if (attacker != null || defender != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (attacker != null) {
                            CalcItemDropdown("Atk Item", attacker.heldItem, Modifier.weight(1f)) { itx ->
                                onUpdateUnit(true) { it.copy(heldItem = itx) }
                            }
                        }
                        if (defender != null) {
                            CalcItemDropdown("Def Item", defender.heldItem, Modifier.weight(1f)) { itx ->
                                onUpdateUnit(false) { it.copy(heldItem = itx) }
                            }
                        }
                    }
                }
            }
        }

        // Integrated Speed Benchmark Matrix & EVs-to-Outspeed Solver
        if (attacker != null && defender != null) {
            item {
                SpeedTierMatrixCard(
                    attackerName = attacker.name,
                    defenderName = defender.name,
                    attackerRawSpe = attacker.stats.spe,
                    defenderRawSpe = defender.stats.spe,
                    trickRoom = speedTrickRoom,
                    evTarget = evTarget,
                    onToggleTrickRoom = { speedTrickRoom = !speedTrickRoom }
                )
            }
        }
    }

    val slotA = pickingSlotA
    if (slotA != null) {
        QuickDexPickerDialog(
            title = if (slotA) "Pick Attacker" else "Pick Defender",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { pickingSlotA = null },
            onPick = { id -> onPickUnit(slotA, id); pickingSlotA = null }
        )
    }

    if (showMovePicker) {
        CachedMovePickerDialog(
            cachedMoves = cachedMoves,
            onPick = { mv ->
                moveLabel = mv.displayName
                moveType = mv.type
                moveCategory = mv.category
                movePower = (mv.power ?: 80).coerceIn(20, 200)
                showMovePicker = false
            },
            onDismiss = { showMovePicker = false }
        )
    }
}

@Composable
private fun CalcUnitCard(
    label: String,
    unit: CompareUnit?,
    accent: Color,
    shinyMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
            if (unit != null) {
                PokemonArtwork(unit.displayArtwork(shinyMode), unit.name, 56.dp, accentColor = accent)
                Text(unit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Lv${unit.level} · HP ${unit.stats.hp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
            } else {
                Box(modifier = Modifier.height(56.dp), contentAlignment = Alignment.Center) {
                    Text("Tap to pick", fontSize = 11.sp, color = SlateMuted)
                }
            }
        }
    }
}

@Composable
private fun RollStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(3.dp), color = color.copy(alpha = 0.1f), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = color)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
        }
    }
}

@Composable
private fun CalcItemDropdown(label: String, current: HeldItem, modifier: Modifier = Modifier, onSelect: (HeldItem) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(TacticalPanel).clickable { open = true }.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 10.sp, color = SlateMuted)
            Text(current.displayName, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            HeldItem.entries.forEach { itx ->
                DropdownMenuItem(text = { Text("${itx.displayName} (${itx.badgeTag})") }, onClick = { onSelect(itx); open = false })
            }
        }
    }
}
