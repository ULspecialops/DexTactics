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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CampaignDifficulty
import com.example.domain.NuzlockeRules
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
 * Campaign Difficulty Preset selector (Casual / Standard / Hardcore) and
 * automatic Nuzlocke rule toggles (Permadeath, Dupes Clause, Shiny Clause).
 */
@Composable
fun CampaignDifficultyCard(
    difficulty: CampaignDifficulty,
    nuzlockeRules: NuzlockeRules,
    onSelectDifficulty: (CampaignDifficulty) -> Unit,
    onUpdateNuzlockeRules: ((NuzlockeRules) -> NuzlockeRules) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(TacticalPanel)
            .border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))
            .padding(12.dp)
            .testTag("campaign_difficulty_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "CAMPAIGN DIFFICULTY PRESET",
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = ScannerCyan
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CampaignDifficulty.entries.forEach { preset ->
                val selected = preset == difficulty
                val accent = when (preset) {
                    CampaignDifficulty.CASUAL -> TacticalEmerald
                    CampaignDifficulty.STANDARD -> ScannerCyan
                    CampaignDifficulty.HARDCORE -> SensorCrimson
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) accent.copy(alpha = 0.16f) else TacticalPanel)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else TacticalBorder, RoundedCornerShape(4.dp))
                        .clickable { onSelectDifficulty(preset) }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag("difficulty_preset_${preset.name.lowercase()}")
                ) {
                    Text(
                        text = preset.label,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) accent else IceWhite
                    )
                }
            }
        }

        Text(
            text = difficulty.description,
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted
        )

        Text(
            text = "NUZLOCKE AUTO-ENFORCEMENT",
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TacticalAmber
        )

        RuleToggleRow(
            title = "Permadeath → Graveyard Box",
            subtitle = "Fainted party members auto-lock out of battles & heals",
            checked = nuzlockeRules.enforcePermadeath,
            testTag = "nuz_toggle_permadeath",
            onCheckedChange = { c -> onUpdateNuzlockeRules { it.copy(enforcePermadeath = c) } }
        )
        RuleToggleRow(
            title = "Dupes Clause",
            subtitle = "Flags duplicate evolution lines on route rolls",
            checked = nuzlockeRules.enforceDupesClause,
            testTag = "nuz_toggle_dupes",
            onCheckedChange = { c -> onUpdateNuzlockeRules { it.copy(enforceDupesClause = c) } }
        )
        RuleToggleRow(
            title = "Shiny Clause Override",
            subtitle = "Shinies stay catchable even on used/dupe routes",
            checked = nuzlockeRules.enforceShinyClause,
            testTag = "nuz_toggle_shiny",
            onCheckedChange = { c -> onUpdateNuzlockeRules { it.copy(enforceShinyClause = c) } }
        )
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = IceWhite, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = TacticalAmber),
            modifier = Modifier.testTag(testTag)
        )
    }
}
