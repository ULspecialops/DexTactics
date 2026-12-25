package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.PendingEvolutionPrompt
import com.example.domain.artworkUrlFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

/**
 * Handheld Pokedex-styled evolution confirmation prompt showing before/after artwork
 * and projected stat increases.
 */
@Composable
fun EvolutionPromptDialog(
    prompt: PendingEvolutionPrompt,
    shinyMode: Boolean,
    onConfirm: (PendingEvolutionPrompt) -> Unit,
    onCancel: (PendingEvolutionPrompt) -> Unit
) {
    val label = prompt.nickname.ifBlank { prompt.fromSpeciesName }
    AlertDialog(
        onDismissRequest = { onCancel(prompt) },
        containerColor = TacticalSurface,
        shape = RoundedCornerShape(4.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "EVOLUTION SIGNAL",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = ScannerCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "What? $label is evolving!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = TacticalPanel,
                    border = BorderStroke(1.dp, TacticalBorder),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PokemonArtwork(
                                url = artworkUrlFor(prompt.fromSpeciesId, shinyMode),
                                contentDescription = prompt.fromSpeciesName,
                                size = 76.dp
                            )
                            Text(
                                prompt.fromSpeciesName,
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateMuted
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "evolves into",
                            tint = ScannerCyan
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PokemonArtwork(
                                url = artworkUrlFor(prompt.toSpeciesId, shinyMode),
                                contentDescription = prompt.toSpeciesName,
                                size = 76.dp
                            )
                            Text(
                                prompt.toSpeciesName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TacticalEmerald
                            )
                        }
                    }
                }
                Text(
                    "Lv.${prompt.level} · Stat projection",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = SlateMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatDeltaRow("HP", prompt.oldStats.hp, prompt.newStats.hp)
                    StatDeltaRow("ATK", prompt.oldStats.atk, prompt.newStats.atk)
                    StatDeltaRow("DEF", prompt.oldStats.def, prompt.newStats.def)
                    StatDeltaRow("SPA", prompt.oldStats.spa, prompt.newStats.spa)
                    StatDeltaRow("SPD", prompt.oldStats.spd, prompt.newStats.spd)
                    StatDeltaRow("SPE", prompt.oldStats.spe, prompt.newStats.spe)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(prompt) },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald),
                shape = RoundedCornerShape(3.dp)
            ) {
                Text("Evolve", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onCancel(prompt) },
                border = BorderStroke(1.dp, TacticalBorder),
                shape = RoundedCornerShape(3.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StatDeltaRow(label: String, oldVal: Int, newVal: Int) {
    val diff = newVal - oldVal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = SlateMuted
        )
        Text(
            "$oldVal → $newVal (+$diff)",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (diff > 0) TacticalEmerald else SlateMuted,
            fontWeight = if (diff > 0) FontWeight.Bold else FontWeight.Normal
        )
    }
}
