package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MainlineMechanics
import com.example.domain.PokeType
import com.example.ui.components.MultiplierPill
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SelectableTypeChip
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TypeBadge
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypesScreen(
    selectedAttackType: PokeType,
    defenderType1: PokeType?,
    defenderType2: PokeType?,
    onSelectAttackType: (PokeType) -> Unit,
    onToggleDefenderType: (PokeType) -> Unit,
    onClearDefenderTypes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defTypes = remember(defenderType1, defenderType2) { listOfNotNull(defenderType1, defenderType2) }
    val defMatchups = remember(defTypes) { MainlineMechanics.defensiveMatchups(defTypes) }
    val offMatchups = remember(selectedAttackType) { MainlineMechanics.offensiveMatchups(selectedAttackType) }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("Type Chart", style = MaterialTheme.typography.headlineLarge)
                Text("Offline Matchups", style = MaterialTheme.typography.labelMedium, color = TacticalEmerald)
            }
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow(
                        title = "Dual-Type Defender",
                        trailing = {
                            if (defTypes.isNotEmpty()) {
                                TextButton(onClick = onClearDefenderTypes) { Text("Clear", color = SensorCrimson, fontSize = 12.sp) }
                            }
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Pick up to 2 defending types for combined multipliers.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PokeType.entries.forEach { t ->
                            SelectableTypeChip(t, t in defTypes, { onToggleDefenderType(t) }, compact = true)
                        }
                    }

                    if (defTypes.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("DEFENDING:", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            defTypes.forEach { TypeBadge(it) }
                            Spacer(Modifier.weight(1f))
                            val weakCount = defMatchups[4.0].orEmpty().size + defMatchups[2.0].orEmpty().size
                            val resCount = defMatchups[0.5].orEmpty().size + defMatchups[0.25].orEmpty().size
                            val immCount = defMatchups[0.0].orEmpty().size
                            Text(
                                "${weakCount}W · ${resCount}R · ${immCount}I",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateMuted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4.0, 2.0, 0.5, 0.25, 0.0).forEach { mult ->
                                val list = defMatchups[mult].orEmpty()
                                if (list.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MultiplierPill(mult, modifier = Modifier.width(46.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                            list.forEach { TypeBadge(it, compact = true) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Attacking Coverage", accent = SensorCrimson)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PokeType.entries.forEach { t ->
                            SelectableTypeChip(t, selectedAttackType == t, { onSelectAttackType(t) }, compact = true)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2.0, 0.5, 0.0).forEach { mult ->
                            val list = offMatchups[mult].orEmpty()
                            if (list.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MultiplierPill(mult, modifier = Modifier.width(46.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        list.forEach { TypeBadge(it, compact = true) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Stat Stages")
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (-6..6).forEach { s ->
                            val mult = MainlineMechanics.stageMultiplier(s)
                            val tone = if (s > 0) TacticalEmerald else if (s < 0) SensorCrimson else SlateMuted
                            val bgTint = if (s == 0) TacticalPanel else tone.copy(alpha = 0.09f)
                            val borderTint = if (s == 0) TacticalBorder else tone.copy(alpha = 0.34f)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bgTint,
                                border = BorderStroke(1.dp, borderTint)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Text(if (s > 0) "+$s" else "$s", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = tone)
                                    Text("%.2f×".format(mult), fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Status Rules", accent = TacticalAmber)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusRuleRow("BRN", Color(0xFFEA580C), "Halves Physical move damage; deals 1/16 max HP each turn.")
                        StatusRuleRow("PAR", Color(0xFFCA8A04), "Halves Speed stat; 25% chance to be unable to move.")
                        StatusRuleRow("PSN", Color(0xFF9333EA), "Deals 1/8 max HP at the end of every turn.")
                        StatusRuleRow("TOX", Color(0xFF9333EA), "Deals 1/16, 2/16, 3/16... escalating HP each turn.")
                        StatusRuleRow("SLP", SlateMuted, "Cannot act for 1–3 turns (except Snore/Sleep Talk).")
                        StatusRuleRow("FRZ", Color(0xFF0891B2), "Cannot move; 20% thaw chance per turn or Fire-type hit.")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRuleRow(tag: String, color: Color, description: String) {
    val lum = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    val ink = if (lum > 0.45f) Color(0xFF141310) else Color.White
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            tag,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            color = ink,
            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(color).padding(horizontal = 7.dp, vertical = 3.dp)
        )
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    }
}
