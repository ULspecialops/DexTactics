package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BackupInspectionSummary
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel

/**
 * Pre-restore inspection dialog showing exact counts inside a v1 or v2 unified backup
 * before overwriting local campaign data.
 */
@Composable
fun BackupPreviewDialog(
    summary: BackupInspectionSummary,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalPanel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "BACKUP INSPECTION · ${summary.schema.uppercase()}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ScannerCyan
                )
                Text(
                    text = "Review before restoring",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PreviewLine("Teams", "${summary.teamsCount}")
                PreviewLine("Battle Replays", "${summary.replaysCount}")
                PreviewLine("Living Dex Entries", "${summary.livingDexCount}")
                PreviewLine("League Nodes", "${summary.leagueNodesCount}")
                PreviewLine("PC Box Pokémon", "${summary.pcBoxCount}")
                PreviewLine("Nuzlocke Runs / Encounters", "${summary.nuzlockeRunsCount} / ${summary.nuzlockeEncountersCount}")
                PreviewLine("Chronicle / Factions / Dungeons", "${summary.chronicleCount} / ${summary.factionsCount} / ${summary.dungeonsCount}")
                PreviewLine("Atlas Tokens / Overlays Regions", "${summary.tokensRegionsCount} / ${summary.overlaysRegionsCount}")
                PreviewLine("Wallet & Bag", if (summary.hasWallet) "Included" else "Not present")
                PreviewLine("Party Vitals (XP / PP / Rivals)", if (summary.hasPartyVitals) "Included" else "Not present")
                PreviewLine("Difficulty & Audio Settings", if (summary.hasCampaignSettings) "Included" else "Not present")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                modifier = Modifier.heightIn(min = 48.dp).testTag("backup_confirm_restore_btn")
            ) {
                Text("Restore All", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("backup_cancel_restore_btn")
            ) {
                Text("Cancel", color = SlateMuted)
            }
        }
    )
}

@Composable
private fun PreviewLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateMuted, modifier = Modifier.weight(1f))
        Text(value, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite)
    }
}
