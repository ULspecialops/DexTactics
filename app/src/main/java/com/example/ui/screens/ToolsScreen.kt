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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AbilityDetail
import com.example.domain.AbilityIndexItem
import com.example.domain.BattleReplayModel
import com.example.domain.MainlineMechanics
import com.example.domain.MoveDetail
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MoveIndexItem
import com.example.domain.MoveSupportLevel
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.SpeedTrackerEntry
import com.example.domain.StatKind
import com.example.domain.TeamWithMembers
import com.example.ui.CompareUnit
import com.example.ui.ToolsTab
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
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

@Composable
fun ToolsScreen(
    activeTab: ToolsTab,
    onSelectTab: (ToolsTab) -> Unit,
    allPokemon: List<PokemonSummary>,
    teams: List<TeamWithMembers>,
    shinyMode: Boolean,
    compareA: CompareUnit?,
    compareB: CompareUnit?,
    onPickCompare: (Boolean, Int) -> Unit,
    onUpdateCompare: (Boolean, (CompareUnit) -> CompareUnit) -> Unit,
    onOpenInCalc: (CompareUnit, CompareUnit) -> Unit,
    speedEntries: List<SpeedTrackerEntry>,
    speedTrickRoom: Boolean,
    onAddSpeedByDex: (Int, String) -> Unit,
    onLoadTeamToSpeed: (TeamWithMembers, String) -> Unit,
    onUpdateSpeedEntry: (Long, (SpeedTrackerEntry) -> SpeedTrackerEntry) -> Unit,
    onRemoveSpeedEntry: (Long) -> Unit,
    onToggleSpeedTrickRoom: () -> Unit,
    onClearSpeed: () -> Unit,
    replays: List<BattleReplayModel>,
    onDeleteReplay: (Long) -> Unit,
    abilityIndex: List<AbilityIndexItem>,
    moveIndex: List<MoveIndexItem>,
    cachedMoves: List<MoveDetail> = emptyList(),
    wikiLoading: Boolean,
    inspectedAbility: AbilityDetail?,
    abilityLoading: Boolean,
    inspectedMove: MoveDetail?,
    moveLoading: Boolean,
    onInspectAbility: (String) -> Unit,
    onClearAbility: () -> Unit,
    onInspectMove: (String) -> Unit,
    onClearMove: () -> Unit,
    hasActiveBattle: Boolean = false,
    onLoadFromBattle: () -> Unit = {},
    onImportReplayJson: (String) -> Unit = {},
    darkTheme: Boolean = false,
    largeText: Boolean = false,
    colorBlindTypes: Boolean = false,
    onToggleDarkTheme: () -> Unit = {},
    onToggleLargeText: () -> Unit = {},
    onToggleColorBlindTypes: () -> Unit = {},
    onPlayPuzzle: (com.example.domain.BattlePuzzle) -> Unit = {},
    onAddDraftToBattle: (Int) -> Unit = {},
    onExportBackupJson: () -> String = { "" },
    onImportBackupJson: (String) -> Unit = {},
    pcBoxEntries: List<com.example.domain.PcBoxEntry> = emptyList(),
    trainerProfile: com.example.domain.TrainerProfile = com.example.domain.TrainerProfile(),
    expeditionLog: List<com.example.domain.ExpeditionLogEntry> = emptyList(),
    onAddPcBoxEntry: (com.example.domain.PcBoxEntry) -> Unit = {},
    onDeletePcBoxEntry: (Long) -> Unit = {},
    onCopyPcBoxToTeam: (com.example.domain.PcBoxEntry, Long) -> Unit = { _, _ -> },
    onUpdateTrainerName: (String) -> Unit = {},
    onAdjustPokeDollars: (Int) -> Unit = {},
    onToggleBadge: (String) -> Unit = {},
    onAdjustBagItem: (String, Int) -> Unit = { _, _ -> },
    onAddExpeditionLog: (com.example.domain.ExpeditionLogEntry) -> Unit = {},
    onDeleteExpeditionLog: (Long) -> Unit = {},
    badgeCaseEntries: List<com.example.domain.CampaignBadgeSlot> = emptyList(),
    livingDexSummary: com.example.domain.LivingDexSummary = com.example.domain.LivingDexSummary(),
    locatorIndex: com.example.domain.DexLocatorIndex? = null,
    onSaveTrainerProfile: (com.example.domain.TrainerProfile) -> Unit = {},
    onSetBadgeEarned: (String, Boolean) -> Unit = { _, _ -> },
    onUpdateBadgePolish: (String, Int) -> Unit = { _, _ -> },
    onSetLivingDexStatus: (Int, com.example.domain.LivingDexStatus) -> Unit = { _, _ -> },
    onSetLivingDexBatch: (List<Int>, com.example.domain.LivingDexStatus) -> Unit = { _, _ -> },
    onJumpToHabitat: (String, Int, Int, com.example.domain.EncounterMethod, com.example.domain.DayWindow) -> Unit = { _, _, _, _, _ -> },
    diceHistory: List<com.example.domain.DiceRollResult> = emptyList(),
    onRollDice: (com.example.domain.DiceRollRequest) -> Unit = {},
    onClearDiceHistory: () -> Unit = {},
    initiativeUnits: List<com.example.domain.InitiativeUnit> = emptyList(),
    initiativeTrickRoom: Boolean = false,
    initiativeRound: Int = 1,
    sessionWallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    onToggleGmInfiniteMoney: (Boolean) -> Unit = {},
    onGrantDollars: (Int, String) -> Unit = { _, _ -> },
    onSetDollars: (Int) -> Unit = {},
    onAddInitiativeByDex: (Int) -> Unit = {},
    onLoadTeamToInitiative: (TeamWithMembers) -> Unit = {},
    onUpdateInitiativeUnit: (com.example.domain.InitiativeUnit) -> Unit = {},
    onRemoveInitiativeUnit: (Long) -> Unit = {},
    onClearInitiative: () -> Unit = {},
    onToggleInitiativeTrickRoom: () -> Unit = {},
    onStepInitiativeTurn: (Boolean) -> Unit = {},
    gmCards: List<com.example.domain.GmEncounterCard> = emptyList(),
    onSaveGmCard: (com.example.domain.GmEncounterCard) -> Unit = {},
    onDeleteGmCard: (String) -> Unit = {},
    onLaunchGmCard: (com.example.domain.GmEncounterCard) -> Unit = {},
    nuzlockeRuns: List<com.example.domain.NuzlockeRunModel> = emptyList(),
    nuzlockeEncounters: List<com.example.domain.NuzlockeEncounterModel> = emptyList(),
    shinyHunts: List<com.example.domain.ShinyHuntModel> = emptyList(),
    gymLeagueNodes: List<com.example.domain.GymLeagueNodeModel> = emptyList(),
    activeRegionName: String = "Kanto",
    onSaveNuzlockeRun: (com.example.domain.NuzlockeRunModel) -> Unit = {},
    onDeleteNuzlockeRun: (String) -> Unit = {},
    onSaveNuzlockeEncounter: (com.example.domain.NuzlockeEncounterModel) -> Unit = {},
    onDeleteNuzlockeEncounter: (Long) -> Unit = {},
    onStartShinyHunt: (PokemonSummary, com.example.domain.ShinyHuntMethod, Boolean) -> Unit = { _, _, _ -> },
    onAdjustShinyHuntCount: (com.example.domain.ShinyHuntModel, Int) -> Unit = { _, _ -> },
    onMarkShinyHuntCaught: (com.example.domain.ShinyHuntModel) -> Unit = {},
    onDeleteShinyHunt: (Long) -> Unit = {},
    onChallengeLeagueNode: (com.example.domain.GymLeagueNodeModel) -> Unit = {},
    onToggleLeagueCleared: (com.example.domain.GymLeagueNodeModel) -> Unit = {},
    onApplyOptimizedEvsToMember: (com.example.domain.TeamMemberModel, com.example.domain.StatsBlock) -> Unit = { _, _ -> },
    campaignSettings: com.example.domain.CampaignSettings = com.example.domain.CampaignSettings(),
    onSelectDifficulty: (com.example.domain.CampaignDifficulty) -> Unit = {},
    onUpdateNuzlockeRules: ((com.example.domain.NuzlockeRules) -> com.example.domain.NuzlockeRules) -> Unit = {},
    onUpdateAudio: ((com.example.domain.AudioMixerSettings) -> com.example.domain.AudioMixerSettings) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        com.example.ui.components.PokedexLensBar(
            title = "Tools",
            subtitle = "Calculators & Campaign",
            primaryLensColor = ScannerCyan
        )
        Surface(color = TacticalSurface, modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ToolsTab.entries, key = { it.name }) { tab ->
                    val sel = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (sel) SensorCrimson else TacticalPanel,
                        border = BorderStroke(1.dp, if (sel) SensorCrimson else TacticalBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("tools_tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) com.example.ui.theme.DarkInk else SlateMuted,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        when (activeTab) {
            ToolsTab.CAPTURE -> CaptureCalcSection(
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onAddCatchToPcBox = onAddPcBoxEntry
            )
            ToolsTab.CAMPAIGN -> CampaignHubSection(
                allPokemon = allPokemon,
                teams = teams,
                pcBoxEntries = pcBoxEntries,
                trainerProfile = trainerProfile,
                expeditionLog = expeditionLog,
                shinyMode = shinyMode,
                onAddPcBoxEntry = onAddPcBoxEntry,
                onDeletePcBoxEntry = onDeletePcBoxEntry,
                onCopyPcBoxToTeam = onCopyPcBoxToTeam,
                onUpdateTrainerName = onUpdateTrainerName,
                onAdjustPokeDollars = onAdjustPokeDollars,
                onToggleBadge = onToggleBadge,
                onAdjustBagItem = onAdjustBagItem,
                onAddExpeditionLog = onAddExpeditionLog,
                onDeleteExpeditionLog = onDeleteExpeditionLog,
                badgeCaseEntries = badgeCaseEntries,
                livingDexSummary = livingDexSummary,
                locatorIndex = locatorIndex,
                onSaveTrainerProfile = onSaveTrainerProfile,
                onSetBadgeEarned = onSetBadgeEarned,
                onUpdateBadgePolish = onUpdateBadgePolish,
                onSetLivingDexStatus = onSetLivingDexStatus,
                onSetLivingDexBatch = onSetLivingDexBatch,
                onJumpToHabitat = onJumpToHabitat
            )
            ToolsTab.LEAGUE -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    com.example.ui.components.CampaignDifficultyCard(
                        difficulty = campaignSettings.difficulty,
                        nuzlockeRules = campaignSettings.nuzlockeRules,
                        onSelectDifficulty = onSelectDifficulty,
                        onUpdateNuzlockeRules = onUpdateNuzlockeRules
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    NuzlockeAndLeagueSection(
                        allPokemon = allPokemon,
                        runs = nuzlockeRuns,
                        encounters = nuzlockeEncounters,
                        leagueNodes = gymLeagueNodes,
                        activeRegionName = activeRegionName,
                        onSaveRun = onSaveNuzlockeRun,
                        onDeleteRun = onDeleteNuzlockeRun,
                        onSaveEncounter = onSaveNuzlockeEncounter,
                        onDeleteEncounter = onDeleteNuzlockeEncounter,
                        onChallengeLeagueNode = onChallengeLeagueNode,
                        onToggleLeagueCleared = onToggleLeagueCleared
                    )
                }
            }
            ToolsTab.CALC -> DamageCalcSection(
                attacker = compareA,
                defender = compareB,
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onPickUnit = onPickCompare,
                onUpdateUnit = onUpdateCompare,
                hasActiveBattle = hasActiveBattle,
                onLoadFromBattle = onLoadFromBattle,
                cachedMoves = cachedMoves
            )
            ToolsTab.MULTI_CALC -> MultiCalcAndOptimizerSection(
                teams = teams,
                shinyMode = shinyMode,
                onApplyOptimizedSpread = onApplyOptimizedEvsToMember
            )
            ToolsTab.META -> OneVsAllMetaSection(
                attacker = compareA,
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onPickAttacker = { id -> onPickCompare(true, id) },
                onOpenInCalc = onOpenInCalc
            )
            ToolsTab.BREEDING -> BreedingAndShinySection(
                allPokemon = allPokemon,
                shinyHunts = shinyHunts,
                shinyMode = shinyMode,
                onStartHunt = onStartShinyHunt,
                onAdjustHuntCount = onAdjustShinyHuntCount,
                onMarkHuntCaught = onMarkShinyHuntCaught,
                onDeleteHunt = onDeleteShinyHunt
            )
            ToolsTab.COMPARE -> ComparatorPane(compareA, compareB, allPokemon, shinyMode, onPickCompare, onUpdateCompare)
            ToolsTab.SPEED -> SpeedTrackerPane(
                entries = speedEntries,
                trickRoom = speedTrickRoom,
                teams = teams,
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onAddByDex = onAddSpeedByDex,
                onLoadTeam = onLoadTeamToSpeed,
                onUpdate = onUpdateSpeedEntry,
                onRemove = onRemoveSpeedEntry,
                onToggleTrickRoom = onToggleSpeedTrickRoom,
                onClear = onClearSpeed
            )
            ToolsTab.GM_SUITE -> GmSuiteSection(
                allPokemon = allPokemon,
                teams = teams,
                shinyMode = shinyMode,
                diceHistory = diceHistory,
                onRollDice = onRollDice,
                onClearDiceHistory = onClearDiceHistory,
                initiativeUnits = initiativeUnits,
                initiativeTrickRoom = initiativeTrickRoom,
                initiativeRound = initiativeRound,
                onAddInitiativeByDex = onAddInitiativeByDex,
                onLoadTeamToInitiative = onLoadTeamToInitiative,
                onUpdateInitiativeUnit = onUpdateInitiativeUnit,
                onRemoveInitiativeUnit = onRemoveInitiativeUnit,
                onClearInitiative = onClearInitiative,
                onToggleInitiativeTrickRoom = onToggleInitiativeTrickRoom,
                onStepInitiativeTurn = onStepInitiativeTurn,
                gmCards = gmCards,
                onSaveGmCard = onSaveGmCard,
                onDeleteGmCard = onDeleteGmCard,
                onLaunchGmCard = onLaunchGmCard,
                wallet = sessionWallet,
                onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
                onGrantDollars = onGrantDollars,
                onSetDollars = onSetDollars
            )
            ToolsTab.REPLAYS -> ReplayLibrarySection(
                replays = replays,
                onDeleteReplay = onDeleteReplay,
                onImportReplayJson = onImportReplayJson
            )
            ToolsTab.ENCYCLOPEDIA -> EncyclopediaPane(
                abilityIndex = abilityIndex,
                moveIndex = moveIndex,
                cachedMoves = cachedMoves,
                isLoading = wikiLoading,
                inspectedAbility = inspectedAbility,
                abilityLoading = abilityLoading,
                inspectedMove = inspectedMove,
                moveLoading = moveLoading,
                onInspectAbility = onInspectAbility,
                onClearAbility = onClearAbility,
                onInspectMove = onInspectMove,
                onClearMove = onClearMove
            )
            ToolsTab.EXTRAS -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    com.example.ui.components.AudioMixerPanel(
                        audio = campaignSettings.audio,
                        onUpdateAudio = onUpdateAudio
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    ExtrasSection(
                        allPokemon = allPokemon,
                        teams = teams,
                        replays = replays,
                        shinyMode = shinyMode,
                        darkTheme = darkTheme,
                        largeText = largeText,
                        colorBlindTypes = colorBlindTypes,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onToggleLargeText = onToggleLargeText,
                        onToggleColorBlindTypes = onToggleColorBlindTypes,
                        onPlayPuzzle = onPlayPuzzle,
                        onAddDraftToBattle = onAddDraftToBattle,
                        onExportBackupJson = onExportBackupJson,
                        onImportBackupJson = onImportBackupJson
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparatorPane(
    unitA: CompareUnit?,
    unitB: CompareUnit?,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onPickCompare: (Boolean, Int) -> Unit,
    onUpdateCompare: (Boolean, (CompareUnit) -> CompareUnit) -> Unit
) {
    var pickingA by remember { mutableStateOf<Boolean?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompareSlotCard(unitA, "Unit A", SideABlue, shinyMode, { pickingA = true }, { d -> onUpdateCompare(true) { it.copy(level = (it.level + d).coerceIn(1, 100)) } }, Modifier.weight(1f))
                CompareSlotCard(unitB, "Unit B", SideBRed, shinyMode, { pickingA = false }, { d -> onUpdateCompare(false) { it.copy(level = (it.level + d).coerceIn(1, 100)) } }, Modifier.weight(1f))
            }
        }

        if (unitA != null && unitB != null) {
            val sA = unitA.stats
            val sB = unitB.stats
            val speWinner = when {
                sA.spe > sB.spe -> "${unitA.name} moves first (+${sA.spe - sB.spe} SPE)"
                sB.spe > sA.spe -> "${unitB.name} moves first (+${sB.spe - sA.spe} SPE)"
                else -> "Speed Tie (${sA.spe} SPE)"
            }
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Stat-by-Stat Comparison", accent = TacticalEmerald)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(TacticalEmerald.copy(alpha = 0.12f)).padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(speWinner, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatKind.entries.forEach { stat ->
                            val vA = sA.get(stat)
                            val vB = sB.get(stat)
                            val maxVal = maxOf(vA, vB, 1).toFloat()
                            val diff = vA - vB
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$vA", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = if (vA > vB) SideABlue else SlateMuted)
                                    Text(
                                        "${stat.shortLabel} (${if (diff > 0) "+$diff" else "$diff"})",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                    Text("$vB", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = if (vB > vA) SideBRed else SlateMuted)
                                }
                                Row(modifier = Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(TacticalPanel), contentAlignment = Alignment.CenterEnd) {
                                        Box(Modifier.fillMaxHeight().fillMaxWidth((vA / maxVal).coerceIn(0.05f, 1f)).clip(RoundedCornerShape(4.dp)).background(SideABlue))
                                    }
                                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(TacticalPanel), contentAlignment = Alignment.CenterStart) {
                                        Box(Modifier.fillMaxHeight().fillMaxWidth((vB / maxVal).coerceIn(0.05f, 1f)).clip(RoundedCornerShape(4.dp)).background(SideBRed))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = TacticalBorder)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BST ${unitA.baseStats.total}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = SideABlue)
                        Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text("BST ${unitB.baseStats.total}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = SideBRed)
                    }
                }
            }
        } else {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Tap both cards above to pick any two Pokémon from the 1,025 index and compare their stats, speed initiative, and base totals side-by-side.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    pickingA?.let { isA ->
        QuickDexPickerDialog(
            title = if (isA) "Pick Unit A" else "Pick Unit B",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { pickingA = null },
            onPick = { id -> onPickCompare(isA, id); pickingA = null }
        )
    }
}

@Composable
private fun CompareSlotCard(
    unit: CompareUnit?,
    label: String,
    accent: Color,
    shinyMode: Boolean,
    onClick: () -> Unit,
    onLevelDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    TacticalPanelCard(borderColor = accent.copy(alpha = 0.45f), onClick = onClick, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(label.uppercase(), fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = accent)
            if (unit == null) {
                Spacer(Modifier.height(16.dp))
                Icon(Icons.Rounded.Add, contentDescription = "Pick Pokémon", tint = accent, modifier = Modifier.size(32.dp))
                Text("Select", style = MaterialTheme.typography.labelMedium, color = accent)
                Spacer(Modifier.height(16.dp))
            } else {
                PokemonArtwork(unit.displayArtwork(shinyMode), unit.name, 78.dp, accentColor = accent)
                Text(unit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { unit.types.forEach { TypeBadge(it, compact = true) } }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "-10",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = accent,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.1f)).clickable { onLevelDelta(-10) }.padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                    Text("Lv${unit.level}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "+10",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = accent,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.1f)).clickable { onLevelDelta(10) }.padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedTrackerPane(
    entries: List<SpeedTrackerEntry>,
    trickRoom: Boolean,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onAddByDex: (Int, String) -> Unit,
    onLoadTeam: (TeamWithMembers, String) -> Unit,
    onUpdate: (Long, (SpeedTrackerEntry) -> SpeedTrackerEntry) -> Unit,
    onRemove: (Long) -> Unit,
    onToggleTrickRoom: () -> Unit,
    onClear: () -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    var showTeamPicker by remember { mutableStateOf(false) }

    val sorted = remember(entries, trickRoom) {
        if (trickRoom) entries.sortedBy { it.effectiveSpeed }
        else entries.sortedByDescending { it.effectiveSpeed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showPicker = true }, colors = ButtonDefaults.buttonColors(containerColor = SideABlue), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Unit")
                }
                if (teams.isNotEmpty()) {
                    OutlinedButton(onClick = { showTeamPicker = true }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Squad")
                    }
                }
                if (entries.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear list", tint = SlateMuted)
                    }
                }
            }
        }

        item {
            TacticalPillButton(
                text = if (trickRoom) "TRICK ROOM ACTIVE · Slowest Moves First" else "Normal Order · Fastest Moves First (Tap for Trick Room)",
                selected = trickRoom,
                onClick = onToggleTrickRoom,
                accentColor = TacticalViolet,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (sorted.isEmpty()) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(36.dp))
                        Text("Initiative Ladder Empty", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Add Pokémon or import a squad to compute live turn order with Choice Scarf, Paralysis, Tailwind, Stat Stages, and Trick Room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(sorted, key = { it.uid }) { entry ->
                val rank = sorted.indexOf(entry) + 1
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(if (rank == 1) TacticalEmerald else TacticalPanel),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("#$rank", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (rank == 1) com.example.ui.theme.DarkInk else SlateMuted)
                        }
                        PokemonArtwork(entry.displayArtwork(shinyMode), entry.name, 46.dp, accentColor = entry.types.firstOrNull()?.color ?: ScannerCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.name} · Lv${entry.level}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Base ${entry.baseSpeed} · Raw ${entry.rawSpeed}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${entry.effectiveSpeed}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SideABlue)
                            Text("EFF SPE", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
                        }
                        IconButton(onClick = { onRemove(entry.uid) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = SlateMuted)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TacticalPillButton("Scarf", entry.hasChoiceScarf, { onUpdate(entry.uid) { it.copy(hasChoiceScarf = !it.hasChoiceScarf) } }, accentColor = TacticalAmber)
                        TacticalPillButton("PAR", entry.isParalyzed, { onUpdate(entry.uid) { it.copy(isParalyzed = !it.isParalyzed) } }, accentColor = SensorCrimson)
                        TacticalPillButton("Wind", entry.hasTailwind, { onUpdate(entry.uid) { it.copy(hasTailwind = !it.hasTailwind) } }, accentColor = TacticalEmerald)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "-",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(6.dp)).background(TacticalPanel).clickable { onUpdate(entry.uid) { it.copy(stage = (it.stage - 1).coerceIn(-6, 6)) } }.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                        Text(if (entry.stage >= 0) "+${entry.stage}" else "${entry.stage}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "+",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(6.dp)).background(TacticalPanel).clickable { onUpdate(entry.uid) { it.copy(stage = (it.stage + 1).coerceIn(-6, 6)) } }.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        QuickDexPickerDialog(
            title = "Add to Speed Tracker",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { showPicker = false },
            onPick = { id ->
                onAddByDex(id, "A")
                showPicker = false
            }
        )
    }

    if (showTeamPicker) {
        AlertDialog(
            onDismissRequest = { showTeamPicker = false },
            containerColor = TacticalSurface,
            title = { Text("Import Squad Speeds") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    teams.forEach { t ->
                        Surface(shape = RoundedCornerShape(10.dp), color = TacticalPanel, modifier = Modifier.fillMaxWidth().clickable { onLoadTeam(t, "A"); showTeamPicker = false }) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t.name, style = MaterialTheme.typography.titleSmall)
                                Text("${t.members.size} units", fontFamily = JetBrainsMonoFontFamily, color = ScannerCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTeamPicker = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun EncyclopediaPane(
    abilityIndex: List<AbilityIndexItem>,
    moveIndex: List<MoveIndexItem>,
    cachedMoves: List<MoveDetail>,
    isLoading: Boolean,
    inspectedAbility: AbilityDetail?,
    abilityLoading: Boolean,
    inspectedMove: MoveDetail?,
    moveLoading: Boolean,
    onInspectAbility: (String) -> Unit,
    onClearAbility: () -> Unit,
    onInspectMove: (String) -> Unit,
    onClearMove: () -> Unit
) {
    var wikiMode by remember { mutableStateOf(0) } // 0 = Abilities, 1 = Moves, 2 = Coverage
    var coverageFilter by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }

    val filteredAbilities = remember(abilityIndex, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) abilityIndex.take(80) else abilityIndex.filter { it.displayName.lowercase().contains(q) }.take(80)
    }
    val filteredMoves = remember(moveIndex, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) moveIndex.take(80) else moveIndex.filter { it.displayName.lowercase().contains(q) }.take(80)
    }
    val coverage = remember(moveIndex, cachedMoves, wikiMode) {
        if (wikiMode == 2) MoveEffectsCatalog.buildCoverageSummary(moveIndex, cachedMoves) else null
    }
    val filteredCoverage = remember(coverage, coverageFilter, query) {
        val q = query.trim().lowercase()
        coverage?.entries?.filter { entry ->
            val okKind = coverageFilter == "All" || entry.kind == coverageFilter ||
                (coverageFilter == "Unsupported" && entry.level == MoveSupportLevel.UNSUPPORTED)
            val okQ = q.isEmpty() || entry.name.lowercase().contains(q) || entry.note.lowercase().contains(q)
            okKind && okQ
        }?.take(120).orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TacticalPillButton("Abilities (${abilityIndex.size})", wikiMode == 0, { wikiMode = 0 }, modifier = Modifier.weight(1f))
            TacticalPillButton("Moves (${moveIndex.size})", wikiMode == 1, { wikiMode = 1 }, modifier = Modifier.weight(1f))
            TacticalPillButton("Coverage", wikiMode == 2, { wikiMode = 2 }, accentColor = TacticalEmerald, modifier = Modifier.weight(1f))
        }
        if (wikiMode == 2 && coverage != null) {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${coverage.fullMoves}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TacticalEmerald, fontSize = 16.sp)
                        Text("Full Moves", fontSize = 10.sp, color = SlateMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${coverage.partialMoves}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TacticalAmber, fontSize = 16.sp)
                        Text("Partial", fontSize = 10.sp, color = SlateMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${coverage.unsupportedMoves}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = SensorCrimson, fontSize = 16.sp)
                        Text("Info Only", fontSize = 10.sp, color = SlateMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${coverage.fullAbilities}/${coverage.fullItems}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ScannerCyan, fontSize = 16.sp)
                        Text("Abil/Item", fontSize = 10.sp, color = SlateMuted)
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Move", "Ability", "Item", "Unsupported"), key = { it }) { f ->
                    TacticalPillButton(f, coverageFilter == f, { coverageFilter = f }, accentColor = TacticalEmerald)
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(when (wikiMode) { 0 -> "Search abilities..."; 1 -> "Search moves..."; else -> "Search audit report..." }, color = SlateMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(3.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ScannerCyan,
                unfocusedBorderColor = TacticalBorder,
                focusedContainerColor = TacticalSurface,
                unfocusedContainerColor = TacticalSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (isLoading && abilityIndex.isEmpty() && moveIndex.isEmpty() && wikiMode != 2) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ScannerCyan)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                when (wikiMode) {
                    0 -> items(filteredAbilities, key = { it.apiName }) { item ->
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = TacticalSurface,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onInspectAbility(item.apiName) }
                        ) {
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("Inspect ›", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = ScannerCyan)
                            }
                        }
                    }
                    1 -> items(filteredMoves, key = { it.apiName }) { item ->
                        val curated = MoveEffectsCatalog.curatedSpec(item.apiName)
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = TacticalSurface,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onInspectMove(item.apiName) }
                        ) {
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (curated != null) {
                                    Text("FULL", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald, modifier = Modifier.padding(end = 8.dp))
                                }
                                Text("Inspect ›", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = ScannerCyan)
                            }
                        }
                    }
                    else -> items(filteredCoverage, key = { "${it.kind}_${it.name}" }) { entry ->
                        val badgeColor = when (entry.level) {
                            MoveSupportLevel.FULL -> TacticalEmerald
                            MoveSupportLevel.PARTIAL -> TacticalAmber
                            MoveSupportLevel.UNSUPPORTED -> SensorCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = TacticalSurface,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.name} · ${entry.kind}", style = MaterialTheme.typography.titleSmall)
                                    Text(entry.note, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.14f)) {
                                    Text(entry.level.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeColor, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (inspectedAbility != null || abilityLoading) {
        AlertDialog(
            onDismissRequest = onClearAbility,
            containerColor = TacticalSurface,
            title = { Text(inspectedAbility?.displayName ?: "Loading Ability...") },
            text = {
                if (abilityLoading) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else if (inspectedAbility != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (inspectedAbility.generation.isNotBlank()) {
                            Text(inspectedAbility.generation, style = MaterialTheme.typography.labelSmall, color = ScannerCyan)
                        }
                        Text(inspectedAbility.shortEffect, style = MaterialTheme.typography.titleSmall)
                        if (inspectedAbility.fullEffect != inspectedAbility.shortEffect) {
                            Text(inspectedAbility.fullEffect, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClearAbility) { Text("Close") } }
        )
    }

    if (inspectedMove != null || moveLoading) {
        AlertDialog(
            onDismissRequest = onClearMove,
            containerColor = TacticalSurface,
            title = { Text(inspectedMove?.displayName ?: "Loading Move...") },
            text = {
                if (moveLoading) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else if (inspectedMove != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TypeBadge(inspectedMove.type)
                            Text(inspectedMove.category.label.uppercase(), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("BP: ${inspectedMove.power ?: "—"}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                            Text("ACC: ${inspectedMove.accuracy?.let { "$it%" } ?: "∞"}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                            Text("PP: ${inspectedMove.pp ?: "—"}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        Text(inspectedMove.effectText, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClearMove) { Text("Close") } }
        )
    }
}
