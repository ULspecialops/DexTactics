package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BattleSideId
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.TeamMemberModel
import androidx.compose.ui.platform.LocalContext
import com.example.domain.ShowdownCodec
import com.example.domain.TeamAnalyzer
import com.example.domain.TeamCoverageExtensions
import com.example.domain.TeamRulesetClause
import com.example.domain.TeamWithMembers
import com.example.domain.toDisplayTitle
import com.example.ui.components.copyPlainTextToClipboard
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.QrCodeDialog
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalHpBar
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.ScannerCyanContainer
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
fun TeamsListScreen(
    teams: List<TeamWithMembers>,
    onCreateTeam: (String, String) -> Unit,
    onOpenTeam: (Long) -> Unit,
    onDeleteTeam: (Long) -> Unit,
    onDuplicateTeam: (TeamWithMembers) -> Unit = {},
    onToggleFavorite: (TeamWithMembers) -> Unit = {},
    onImportShowdown: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var favOnly by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf("All") }

    val folders = remember(teams) {
        listOf("All") + teams.map { it.folder.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val visibleTeams = remember(teams, favOnly, selectedFolder) {
        teams.filter { t ->
            (!favOnly || t.isFavorite) &&
                (selectedFolder == "All" || t.folder.equals(selectedFolder, ignoreCase = true))
        }.sortedWith(compareByDescending<TeamWithMembers> { it.isFavorite }.thenByDescending { it.updatedAt })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = SensorCrimson,
                contentColor = com.example.ui.theme.DarkInk,
                modifier = Modifier.testTag("teams_create_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_team))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Surface(color = TacticalSurface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Squads", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Squads · 6-Slot Party",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalEmerald
                        )
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        border = BorderStroke(1.dp, ScannerCyan),
                        shape = RoundedCornerShape(3.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("teams_import_showdown_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", color = ScannerCyan, fontSize = 12.sp)
                    }
                }
            }
            if (teams.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TacticalPillButton("FAV", favOnly, { favOnly = !favOnly }, accentColor = TacticalAmber)
                    folders.take(4).forEach { fld ->
                        TacticalPillButton(fld, selectedFolder == fld, { selectedFolder = fld }, accentColor = ScannerCyan)
                    }
                }
            }
            HorizontalDivider(color = TacticalBorder)

            if (visibleTeams.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_daylight_empty_squad_1797872534930),
                            contentDescription = stringResource(R.string.cd_empty_squad),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(196.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            if (teams.isEmpty()) stringResource(R.string.empty_teams_title) else "No squads match filter",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            if (teams.isEmpty()) stringResource(R.string.empty_teams_subtitle) else "Clear Favorites or folder filter to view all squads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        if (teams.isEmpty()) {
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("teams_empty_create_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Create First Squad")
                            }
                        }
                    }
                }
            } else {
                var previewTeamId by remember(visibleTeams) { mutableStateOf(visibleTeams.firstOrNull()?.id) }
                val previewTeam = visibleTeams.firstOrNull { it.id == previewTeamId } ?: visibleTeams.firstOrNull()
                val listContent: @Composable (Boolean) -> Unit = { isSplit ->
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(visibleTeams, key = { it.id }, contentType = { "team_card" }) { team ->
                            TeamSummaryCard(
                                team = team,
                                onClick = {
                                    if (isSplit) previewTeamId = team.id
                                    onOpenTeam(team.id)
                                },
                                onDelete = { onDeleteTeam(team.id) },
                                onDuplicate = { onDuplicateTeam(team) },
                                onToggleFavorite = { onToggleFavorite(team) }
                            )
                        }
                    }
                }
                com.example.ui.components.AdaptiveSplitPane(
                    modifier = Modifier.fillMaxSize(),
                    splitThreshold = 760.dp,
                    primaryWeight = 0.56f,
                    secondaryWeight = 0.44f,
                    singlePane = { listContent(false) },
                    primaryPane = { listContent(true) },
                    secondaryPane = {
                        Surface(
                            color = TacticalSurface,
                            border = BorderStroke(1.dp, TacticalBorder),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        ) {
                            if (previewTeam != null) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                previewTeam.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${previewTeam.members.size}/6 members · ${previewTeam.wins}W–${previewTeam.losses}L",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SlateMuted
                                            )
                                        }
                                        Button(
                                            onClick = { onOpenTeam(previewTeam.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                            shape = RoundedCornerShape(3.dp),
                                            modifier = Modifier.testTag("teams_split_open_btn")
                                        ) {
                                            Text("Open Squad")
                                        }
                                    }
                                    if (previewTeam.notes.isNotBlank()) {
                                        Text(
                                            previewTeam.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted
                                        )
                                    }
                                    HorizontalDivider(color = TacticalBorder)
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(previewTeam.members, key = { it.id }) { m ->
                                            val maxHp = m.calculatedStats.hp.coerceAtLeast(1)
                                            val curHp = m.currentHp.coerceIn(0, maxHp)
                                            Surface(
                                                color = TacticalPanel,
                                                border = BorderStroke(1.dp, TacticalBorder),
                                                shape = RoundedCornerShape(3.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    PokemonArtwork(
                                                        url = m.displayArtwork(m.isShiny),
                                                        contentDescription = m.displayLabel,
                                                        size = 44.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            "${m.displayLabel} · Lv.${m.level}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            "HP $curHp/$maxHp · ${m.ability.ifBlank { "No ability" }}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (curHp == 0) SensorCrimson else SlateMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    // Quick selector chips for switching previewed squad without navigating away
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        visibleTeams.take(6).forEach { t ->
                                            val isSelected = t.id == previewTeam.id
                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = if (isSelected) ScannerCyanContainer else TacticalPanel,
                                                border = BorderStroke(1.dp, if (isSelected) ScannerCyan else TacticalBorder),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { previewTeamId = t.id }
                                            ) {
                                                Text(
                                                    t.name.take(12),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    if (showCreateDialog) {
        TeamFormDialog(
            title = "New Squad",
            initialName = "",
            initialNotes = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, notes -> onCreateTeam(name, notes); showCreateDialog = false }
        )
    }

    if (showImportDialog) {
        ShowdownImportPreviewDialog(
            onDismiss = { showImportDialog = false },
            onConfirmImport = { paste, name ->
                onImportShowdown(paste, name)
            }
        )
    }
}

@Composable
private fun TeamSummaryCard(
    team: TeamWithMembers,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val avgLevel = if (team.members.isNotEmpty()) team.members.map { it.level }.average().toInt() else 0
    TacticalPanelCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("team_card_${team.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(team.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${team.members.size}/6" + if (avgLevel > 0) " · Avg Lv $avgLevel" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerCyan
                    )
                    if (team.wins > 0 || team.losses > 0) {
                        Text(
                            "${team.wins}W-${team.losses}L",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TacticalEmerald
                        )
                    }
                    if (team.folder.isNotBlank()) {
                        Text(
                            team.folder,
                            fontSize = 10.sp,
                            color = TacticalViolet,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TacticalViolet.copy(alpha = 0.12f)).padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Row {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (team.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite team",
                        tint = if (team.isFavorite) SensorCrimson else SlateMuted
                    )
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate team", tint = SlateMuted)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_team), tint = SlateMuted)
                }
            }
        }
        if (team.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(team.notes, style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(6) { idx ->
                val member = team.members.getOrNull(idx)
                val slotAccent = member?.types?.firstOrNull()?.color ?: ScannerCyan
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (member != null) slotAccent.copy(alpha = 0.10f) else TacticalPanel)
                        .border(
                            1.dp,
                            if (member != null) slotAccent.copy(alpha = 0.30f) else TacticalBorder,
                            RoundedCornerShape(3.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (member != null) {
                        PokemonArtwork(
                            url = member.artworkUrl,
                            contentDescription = member.displayLabel,
                            size = 48.dp,
                            accentColor = slotAccent
                        )
                    } else {
                        Text("—", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamDetailScreen(
    team: TeamWithMembers,
    allPokemon: List<PokemonSummary>,
    onBack: () -> Unit,
    onRenameTeam: (String, String) -> Unit,
    onHealTeam: () -> Unit,
    onAddPokemonById: (Int) -> Unit,
    onEditMember: (Long) -> Unit,
    onAdjustHp: (TeamMemberModel, Int) -> Unit,
    onRemoveMember: (TeamMemberModel) -> Unit,
    onLoadTeamToArena: (BattleSideId) -> Unit,
    onLoadTeamToSpeed: () -> Unit,
    onDuplicateMember: (TeamMemberModel) -> Unit = {},
    onMoveMember: (Int, Int) -> Unit = { _, _ -> },
    onUpdateTeamMeta: (String, List<String>, Boolean) -> Unit = { _, _, _ -> },
    onUndoTeamChange: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddPokemonSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }
    var clause by remember { mutableStateOf(TeamRulesetClause.VGC_OPEN) }
    val analysis = remember(team, clause) { TeamAnalyzer.analyze(team, clause) }
    val coverageMatrix = remember(team, analysis) { TeamCoverageExtensions.buildMatrix(team, analysis) }
    val autoFixCandidates = remember(team, coverageMatrix, allPokemon) {
        TeamCoverageExtensions.findAutoFixCandidates(team, coverageMatrix, allPokemon)
    }
    val coverage = analysis.defense
    val showdownExport = remember(team) { ShowdownCodec.exportTeam(team) }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("team_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(team.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${team.members.size}/6 · ${team.wins}W-${team.losses}L", style = MaterialTheme.typography.labelSmall, color = ScannerCyan)
                }
                IconButton(onClick = onUndoTeamChange) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last change", tint = SlateMuted)
                }
                IconButton(onClick = onHealTeam, modifier = Modifier.testTag("team_heal_all")) {
                    Icon(Icons.Rounded.Healing, contentDescription = "Heal entire squad", tint = TacticalEmerald)
                }
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit squad name", tint = SlateMuted)
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (team.members.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLoadTeamToArena(BattleSideId.SIDE_A) },
                                colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Blue Side", maxLines = 1)
                            }
                            Button(
                                onClick = { onLoadTeamToArena(BattleSideId.SIDE_B) },
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Red Side", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onLoadTeamToSpeed,
                                border = BorderStroke(1.dp, TacticalAmber),
                                shape = RoundedCornerShape(3.dp)
                            ) {
                                Text("Speed", color = TacticalAmber, maxLines = 1)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TacticalPillButton("Export Paste", false, { showExportDialog = true }, accentColor = ScannerCyan)
                            TacticalPillButton("Share QR", false, { showQrDialog = true }, accentColor = TacticalViolet)
                            TacticalPillButton("Folder/Tags", false, { showMetaDialog = true }, accentColor = TacticalEmerald)
                        }
                    }
                }
            }

            if (team.members.size < 6) {
                item {
                    OutlinedButton(
                        onClick = { showAddPokemonSheet = true },
                        border = BorderStroke(1.dp, ScannerCyan),
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.fillMaxWidth().testTag("team_add_member_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ScannerCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Pokémon (${team.members.size}/6)", color = ScannerCyan)
                    }
                }
            }

            items(team.members.size, key = { team.members[it].id }) { idx ->
                val member = team.members[idx]
                TeamMemberCard(
                    member = member,
                    roles = analysis.memberRoles[member.id].orEmpty(),
                    canMoveUp = idx > 0,
                    canMoveDown = idx < team.members.lastIndex,
                    onMoveUp = { onMoveMember(idx, idx - 1) },
                    onMoveDown = { onMoveMember(idx, idx + 1) },
                    onDuplicate = { onDuplicateMember(member) },
                    onEdit = { onEditMember(member.id) },
                    onAdjustHp = { delta -> onAdjustHp(member, delta) },
                    onRemove = { onRemoveMember(member) }
                )
            }

            if (team.members.isNotEmpty()) {
                // Legality Warnings & Ruleset Clause
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (analysis.legalityWarnings.isNotEmpty()) TacticalAmber else TacticalEmerald) {
                        SectionEyebrow("Legality Check & Analysis", accent = if (analysis.legalityWarnings.isNotEmpty()) TacticalAmber else TacticalEmerald)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TeamRulesetClause.entries.forEach { c ->
                                TacticalPillButton(c.label, clause == c, { clause = c }, accentColor = TacticalViolet, modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (analysis.legalityWarnings.isEmpty()) {
                            Text("✓ Legal under ${clause.label}", style = MaterialTheme.typography.bodySmall, color = TacticalEmerald, fontWeight = FontWeight.Bold)
                        } else {
                            analysis.legalityWarnings.forEach { w ->
                                Text("⚠ [${w.clause}] ${w.message}", style = MaterialTheme.typography.bodySmall, color = SensorCrimson)
                            }
                        }
                    }
                }

                // Speed Order, Hazard Control, Missing Answers & Reasoned Suggestions
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        SectionEyebrow("Speed Tier & Hazard Control", accent = ScannerCyan)
                        Spacer(Modifier.height(8.dp))
                        analysis.speedOrder.forEachIndexed { idx, row ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${idx + 1}. ${row.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("${row.speedStat} SPE (Scarf ${row.scarfSpeed})", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, color = ScannerCyan)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Hazard Setters: ${analysis.hazardSetters.ifEmpty { listOf("None") }.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        Text("Hazard Control: ${analysis.hazardRemovers.ifEmpty { listOf("None") }.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)

                        if (analysis.suggestions.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("SUGGESTIONS", style = MaterialTheme.typography.labelSmall, color = TacticalViolet)
                            Spacer(Modifier.height(4.dp))
                            analysis.suggestions.forEach { s ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = TacticalPanel,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(s.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TacticalViolet)
                                        Text(s.reason, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                // 18xN Coverage Matrix & Auto-Fix Picks
                item {
                    TeamCoverageMatrixCard(
                        team = team,
                        matrix = coverageMatrix,
                        autoFixCandidates = autoFixCandidates,
                        onAddAutoFix = onAddPokemonById
                    )
                }

                // Defensive Coverage Scan
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        SectionEyebrow("Defensive & Offensive Coverage", accent = TacticalEmerald)
                        Spacer(Modifier.height(10.dp))
                        val severeWeaknesses = PokeType.entries.filter { (coverage.weakCounts[it] ?: 0) >= 2 }
                        val strongResists = PokeType.entries.filter {
                            ((coverage.resistCounts[it] ?: 0) + (coverage.immuneCounts[it] ?: 0)) >= 2
                        }

                        Text("SHARED WEAKNESSES (2+)", style = MaterialTheme.typography.labelSmall, color = SensorCrimson)
                        Spacer(Modifier.height(6.dp))
                        if (severeWeaknesses.isEmpty()) {
                            Text("Balanced coverage — no shared blind spots.", style = MaterialTheme.typography.bodySmall, color = TacticalEmerald)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                severeWeaknesses.forEach { t ->
                                    val cnt = coverage.weakCounts[t] ?: 0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(TacticalPanel).padding(end = 6.dp)
                                    ) {
                                        TypeBadge(t, compact = true)
                                        Text("×$cnt", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (cnt >= 3) SensorCrimson else TacticalAmber)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("KEY RESISTANCES / IMMUNITIES (2+)", style = MaterialTheme.typography.labelSmall, color = TacticalEmerald)
                        Spacer(Modifier.height(6.dp))
                        if (strongResists.isEmpty()) {
                            Text("Add varied typings to build defensive pivots.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                strongResists.forEach { t ->
                                    val cnt = (coverage.resistCounts[t] ?: 0) + (coverage.immuneCounts[t] ?: 0)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(TacticalPanel).padding(end = 6.dp)
                                    ) {
                                        TypeBadge(t, compact = true)
                                        Text("×$cnt", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val coveredCount = PokeType.entries.count { (analysis.offensiveSuperEffectiveCounts[it] ?: 0) > 0 }
                        Text("Offensive SE Coverage: $coveredCount / 18 types", style = MaterialTheme.typography.bodySmall, color = ScannerCyan)
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        TeamFormDialog("Edit Squad", team.name, team.notes, "Save", { showRenameDialog = false }) { name, notes ->
            onRenameTeam(name, notes)
            showRenameDialog = false
        }
    }

    if (showMetaDialog) {
        var folderInput by remember { mutableStateOf(team.folder) }
        var tagsInput by remember { mutableStateOf(team.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showMetaDialog = false },
            containerColor = TacticalSurface,
            title = { Text("Folder & Tags") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = folderInput, onValueChange = { folderInput = it }, label = { Text("Folder (e.g. VGC, OU, Draft)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagsInput, onValueChange = { tagsInput = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onUpdateTeamMeta(folderInput.trim(), tags, team.isFavorite)
                    showMetaDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showMetaDialog = false }) { Text("Cancel", color = SlateMuted) } }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = TacticalSurface,
            title = { Text("Showdown Paste Export") },
            text = {
                OutlinedTextField(
                    value = showdownExport,
                    onValueChange = {},
                    readOnly = true,
                    minLines = 8,
                    maxLines = 14,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    copyPlainTextToClipboard(context, "Showdown Team", showdownExport)
                    showExportDialog = false
                }, shape = RoundedCornerShape(3.dp)) { Text("Copy & Close") }
            },
            dismissButton = { TextButton(onClick = { showExportDialog = false }) { Text("Close", color = SlateMuted) } }
        )
    }

    if (showQrDialog) {
        val compactPayload = "DEXTACTICS:" + team.name.take(24) + "\n" + showdownExport
        QrCodeDialog(
            title = "Share Team QR",
            payload = compactPayload,
            caption = "Scan with any QR reader. Compacted to 270 bytes for reliable offline scanning.",
            onDismiss = { showQrDialog = false }
        )
    }

    if (showAddPokemonSheet) {
        QuickPokemonPickerDialog("Add Pokémon to ${team.name}", allPokemon, { showAddPokemonSheet = false }) { id ->
            onAddPokemonById(id)
            showAddPokemonSheet = false
        }
    }
}

@Composable
private fun TeamMemberCard(
    member: TeamMemberModel,
    roles: List<String> = emptyList(),
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onEdit: () -> Unit,
    onAdjustHp: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val stats = member.calculatedStats
    val accent = member.types.firstOrNull()?.color ?: ScannerCyan

    TacticalPanelCard(borderColor = accent.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PokemonArtwork(url = member.artworkUrl, contentDescription = member.displayLabel, size = 68.dp, accentColor = accent)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(member.displayLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Lv ${member.level}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ScannerCyan)
                }
                Text("${member.nature.displayName} · ${member.ability}", style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    member.types.forEach { TypeBadge(it, compact = true) }
                    if (member.teraType != null) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(TacticalViolet.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("TERA ${member.teraType.shortName}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet)
                        }
                    }
                }
                if (roles.isNotEmpty()) {
                    Text(roles.joinToString(" · "), fontSize = 10.sp, color = TacticalEmerald, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (member.heldItemEnum != HeldItem.NONE) {
                    Text("Item: ${member.heldItemEnum.displayName}", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                }
            }
            Column {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Edit build", tint = ScannerCyan) }
                IconButton(onClick = onDuplicate) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate member", tint = TacticalViolet) }
                IconButton(onClick = onRemove) { Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = SlateMuted) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMoveUp, enabled = canMoveUp) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (canMoveUp) ScannerCyan else SlateMuted.copy(alpha = 0.3f)) }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (canMoveDown) ScannerCyan else SlateMuted.copy(alpha = 0.3f)) }
            Spacer(Modifier.weight(1f))
            Text("HP ${member.clampedCurrentHp} / ${stats.hp}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(4.dp))
        TacticalHpBar(member.clampedCurrentHp, stats.hp, height = 10.dp)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HpAdjustChip("-10", SensorCrimson) { onAdjustHp(-10) }
            HpAdjustChip("-1", SensorCrimson) { onAdjustHp(-1) }
            HpAdjustChip("+1", TacticalEmerald) { onAdjustHp(1) }
            HpAdjustChip("MAX", ScannerCyan) { onAdjustHp(stats.hp) }
        }

        if (member.moveApiNames.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                member.moveApiNames.take(4).forEach { mv ->
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(TacticalPanel).padding(horizontal = 6.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mv.toDisplayTitle(), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HpAdjustChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = color)
    }
}

@Composable
fun TeamFormDialog(
    title: String,
    initialName: String,
    initialNotes: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var notes by remember { mutableStateOf(initialNotes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Squad Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("team_name_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.ifBlank { "Untitled Squad" }, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                modifier = Modifier.testTag("team_form_confirm")
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) } }
    )
}

@Composable
fun QuickPokemonPickerDialog(
    title: String,
    allPokemon: List<PokemonSummary>,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allPokemon, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allPokemon.take(40)
        else allPokemon.filter {
            it.displayName.lowercase().contains(q) ||
                it.id.toString() == q.removePrefix("#") ||
                it.formattedId.contains(q)
        }.take(40)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 1,025 Pokémon...", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ScannerCyan,
                        unfocusedBorderColor = TacticalBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalPanel,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(p.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PokemonArtwork(p.artworkUrl, p.displayName, 40.dp)
                                Text(p.formattedId, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                                Text(p.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = SlateMuted) } }
    )
}
