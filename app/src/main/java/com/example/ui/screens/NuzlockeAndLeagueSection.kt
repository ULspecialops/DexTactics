package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.GymLeagueEngine
import com.example.domain.GymLeagueNodeModel
import com.example.domain.NuzlockeEncounterModel
import com.example.domain.NuzlockeEncounterStatus
import com.example.domain.NuzlockeRunModel
import com.example.domain.NuzlockeRunStatus
import com.example.domain.PokemonSummary
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TypeBadge
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import java.util.UUID

@Composable
fun NuzlockeAndLeagueSection(
    allPokemon: List<PokemonSummary>,
    runs: List<NuzlockeRunModel>,
    encounters: List<NuzlockeEncounterModel>,
    leagueNodes: List<GymLeagueNodeModel>,
    activeRegionName: String,
    onSaveRun: (NuzlockeRunModel) -> Unit,
    onDeleteRun: (String) -> Unit,
    onSaveEncounter: (NuzlockeEncounterModel) -> Unit,
    onDeleteEncounter: (Long) -> Unit,
    onChallengeLeagueNode: (GymLeagueNodeModel) -> Unit,
    onToggleLeagueCleared: (GymLeagueNodeModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRun = remember(runs) {
        runs.firstOrNull { it.status == NuzlockeRunStatus.ACTIVE } ?: runs.firstOrNull()
    }
    val activeEncounters = remember(encounters, activeRun) {
        if (activeRun == null) emptyList() else encounters.filter { it.runId == activeRun.id }
    }
    val deadEncounters = remember(activeEncounters) {
        activeEncounters.filter { it.status == NuzlockeEncounterStatus.DEAD }
    }
    val activeLevelCap = remember(leagueNodes) { GymLeagueEngine.nextLevelCap(leagueNodes) }

    var newRouteName by remember { mutableStateOf("Route 1") }
    var newSpeciesName by remember { mutableStateOf("") }
    var newNickname by remember { mutableStateOf("") }
    var speciesError by remember { mutableStateOf<String?>(null) }
    var showDeleteRunConfirm by remember { mutableStateOf(false) }
    var showGraveyard by remember { mutableStateOf(false) }

    val speciesSuggestions = remember(allPokemon, newSpeciesName) {
        val q = newSpeciesName.trim().lowercase()
        if (q.length < 2) emptyList()
        else if (allPokemon.any { it.displayName.equals(newSpeciesName.trim(), ignoreCase = true) }) emptyList()
        else allPokemon.filter { it.displayName.lowercase().startsWith(q) }.take(4)
            .ifEmpty { allPokemon.filter { it.displayName.lowercase().contains(q) }.take(4) }
    }

    if (showDeleteRunConfirm && activeRun != null) {
        AlertDialog(
            onDismissRequest = { showDeleteRunConfirm = false },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(4.dp),
            title = { Text("Delete Nuzlocke Run?", color = IceWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove \"${activeRun.name}\" and its logged route encounters? This cannot be undone.",
                    color = SlateMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRun(activeRun.id)
                        showDeleteRunConfirm = false
                    },
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk)
                ) {
                    Text("DELETE", fontFamily = SilkscreenFontFamily, fontSize = 10.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRunConfirm = false }) {
                    Text("Cancel", color = ScannerCyan)
                }
            }
        )
    }

    @Composable
    fun NuzlockePane(paneMod: Modifier) {
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("NUZLOCKE RUN TRACKER")
                        if (activeRun == null) {
                            Text("No active run yet. Start one synced to $activeRegionName & the Gym League level cap.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            Button(
                                onClick = {
                                    onSaveRun(
                                        NuzlockeRunModel(
                                            id = UUID.randomUUID().toString(),
                                            name = "$activeRegionName Hardcore Run",
                                            regionName = activeRegionName,
                                            levelCap = activeLevelCap
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(3.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("nuzlocke_start_run")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  START NUZLOCKE RUN", fontFamily = SilkscreenFontFamily, fontSize = 11.sp)
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activeRun.name, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                    Text(
                                        "Region: ${activeRun.regionName} · Level Cap: Lv $activeLevelCap",
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = TacticalAmber
                                    )
                                }
                                IconButton(onClick = { showDeleteRunConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete run", tint = SlateMuted)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Dupes", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Switch(checked = activeRun.duplicateClause, onCheckedChange = { onSaveRun(activeRun.copy(duplicateClause = it)) })
                                Text("Set", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Switch(checked = activeRun.setMode, onCheckedChange = { onSaveRun(activeRun.copy(setMode = it)) })
                                Text("Cap", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Switch(checked = activeRun.hardcoreLevelCap, onCheckedChange = { onSaveRun(activeRun.copy(hardcoreLevelCap = it)) })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = !showGraveyard, onClick = { showGraveyard = false }, label = { Text("Routes (${activeEncounters.size})") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.minimumInteractiveComponentSize())
                                FilterChip(selected = showGraveyard, onClick = { showGraveyard = true }, label = { Text("Graveyard (${deadEncounters.size})") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.minimumInteractiveComponentSize())
                            }
                            if (!showGraveyard) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = newRouteName, onValueChange = { newRouteName = it }, label = { Text("Route") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(
                                        value = newSpeciesName,
                                        onValueChange = {
                                            newSpeciesName = it
                                            speciesError = null
                                        },
                                        label = { Text("Species") },
                                        isError = speciesError != null,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (speciesError != null) {
                                    Text(
                                        text = speciesError.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SensorCrimson,
                                        fontFamily = IbmPlexMonoFontFamily
                                    )
                                }
                                if (speciesSuggestions.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        speciesSuggestions.forEach { s ->
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    newSpeciesName = s.displayName
                                                    speciesError = null
                                                },
                                                label = { Text(s.displayName, fontSize = 11.sp) },
                                                shape = RoundedCornerShape(3.dp)
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(value = newNickname, onValueChange = { newNickname = it }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            val trimmed = newSpeciesName.trim()
                                            val match = allPokemon.firstOrNull { it.displayName.equals(trimmed, ignoreCase = true) }
                                            if (match == null) {
                                                speciesError = if (trimmed.isBlank()) {
                                                    "Enter a Pokémon species name."
                                                } else {
                                                    "Species \"$trimmed\" not found in Dex."
                                                }
                                            } else {
                                                speciesError = null
                                                onSaveEncounter(
                                                    NuzlockeEncounterModel(
                                                        runId = activeRun.id,
                                                        routeKey = newRouteName.trim().lowercase().replace(" ", "_"),
                                                        routeLabel = newRouteName.trim().ifBlank { "Route" },
                                                        pokemonId = match.id,
                                                        speciesName = match.displayName,
                                                        nickname = newNickname.trim(),
                                                        status = NuzlockeEncounterStatus.CAUGHT,
                                                        caughtLevel = (activeLevelCap - 4).coerceIn(2, 100)
                                                    )
                                                )
                                                newNickname = ""
                                                newSpeciesName = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(3.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("nuzlocke_log_encounter")
                                    ) {
                                        Text("LOG", fontFamily = SilkscreenFontFamily, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val shown = if (showGraveyard) deadEncounters else activeEncounters
            items(shown, key = { it.id }) { enc ->
                val stCol = Color(enc.status.colorHex)
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.dp, stCol.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${enc.routeLabel} — ${enc.nickname.ifBlank { enc.speciesName }}", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            Text("${enc.speciesName} · Lv ${enc.caughtLevel}", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                        }
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = stCol.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, stCol),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                onSaveEncounter(enc.copy(status = enc.status.next()))
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(enc.status.code, fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = stCol)
                            }
                        }
                        IconButton(onClick = { onDeleteEncounter(enc.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete encounter", tint = SlateMuted)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun LeaguePane(paneMod: Modifier) {
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionEyebrow("GYM LEAGUE BRACKET · 8 + E4 + CHAMP")
                        val clearedCount = leagueNodes.count { it.cleared }
                        Text(
                            "$clearedCount/${leagueNodes.size} cleared · Active Level Cap: Lv $activeLevelCap",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 12.sp,
                            color = TacticalEmerald
                        )
                    }
                }
            }
            items(leagueNodes, key = { it.id }) { node ->
                val unlocked = GymLeagueEngine.isNodeUnlocked(leagueNodes, node)
                val borderCol = when {
                    node.cleared -> TacticalEmerald
                    unlocked -> ScannerCyan
                    else -> TacticalBorder
                }
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                node.cleared -> Icons.Rounded.CheckCircle
                                unlocked -> Icons.Rounded.Add
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = if (node.cleared) "Cleared" else if (unlocked) "Available" else "Locked",
                            tint = borderCol,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${node.tier.shortCode} · ${node.title}", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(node.leaderName, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                TypeBadge(node.specialtyType)
                                Text("Cap ${node.levelCap}", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = TacticalAmber)
                            }
                        }
                        OutlinedButton(
                            onClick = { onToggleLeagueCleared(node) },
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, if (node.cleared) TacticalEmerald else TacticalBorder),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("league_toggle_${node.orderIndex}")
                        ) {
                            Text(if (node.cleared) "UNDO" else "CLEAR", fontFamily = SilkscreenFontFamily, fontSize = 9.sp, color = if (node.cleared) TacticalEmerald else IceWhite)
                        }
                        Button(
                            onClick = { onChallengeLeagueNode(node) },
                            enabled = unlocked || node.cleared,
                            shape = RoundedCornerShape(3.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("league_battle_${node.orderIndex}")
                        ) {
                            Text("BATTLE", fontFamily = SilkscreenFontFamily, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        if (maxWidth >= 760.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                NuzlockePane(Modifier.weight(1f).fillMaxHeight())
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(TacticalBorder))
                LeaguePane(Modifier.weight(1.05f).fillMaxHeight())
            }
        } else {
            var subTab by remember { mutableIntStateOf(0) }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Nuzlocke") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f).minimumInteractiveComponentSize())
                    FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("League Bracket") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f).minimumInteractiveComponentSize())
                }
                if (subTab == 0) NuzlockePane(Modifier.weight(1f).fillMaxWidth())
                else LeaguePane(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}
