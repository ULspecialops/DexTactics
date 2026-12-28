package com.example

import android.content.ComponentCallbacks2
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.BattleSideId
import com.example.ui.DexTacticsViewModel
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.ToolsTab
import com.example.ui.map.ChunkedAtlasRenderer
import com.example.ui.map.RegionBitmapRenderer
import com.example.ui.screens.AtlasScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.PokemonDossierScreen
import com.example.ui.screens.TeamDetailScreen
import com.example.ui.screens.TeamMemberEditorScreen
import com.example.ui.screens.TeamsListScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TypesScreen
import com.example.ui.theme.DexTacticsTheme
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.ScannerCyanContainer
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SensorCrimsonContainer
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val vm: DexTacticsViewModel = viewModel()
            remember(savedInstanceState) {
                if (savedInstanceState != null) {
                    val savedName = savedInstanceState.getString(KEY_CURRENT_TAB)
                    MainTab.entries.firstOrNull { it.name == savedName }?.let(vm::selectTab)
                }
                true
            }
            val currentTab by vm.currentTab.collectAsStateWithLifecycle()
            lastKnownTab = currentTab
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            val largeText by vm.largeText.collectAsStateWithLifecycle()
            val colorBlindTypes by vm.colorBlindTypes.collectAsStateWithLifecycle()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose { }
            }
            DexTacticsTheme(
                darkTheme = darkTheme,
                largeText = largeText,
                colorBlindTypes = colorBlindTypes
            ) {
                DexTacticsApp(viewModel = vm)
            }
        }
    }

    private var lastKnownTab: MainTab = MainTab.POKEDEX

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_CURRENT_TAB, lastKnownTab.name)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            RegionBitmapRenderer.trimMemory()
            ChunkedAtlasRenderer.trimMemory()
        }
    }

    companion object {
        private const val KEY_CURRENT_TAB = "dex_tactics_current_tab_v1"
    }
}

private data class NavDestination(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val navDestinations = listOf(
    NavDestination(MainTab.POKEDEX, Icons.Rounded.CatchingPokemon, Icons.Outlined.CatchingPokemon, "nav_pokedex"),
    NavDestination(MainTab.TEAMS, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_teams"),
    NavDestination(MainTab.BATTLE, Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, "nav_battle"),
    NavDestination(MainTab.ATLAS, Icons.Rounded.Public, Icons.Outlined.Public, "nav_atlas"),
    NavDestination(MainTab.TOOLS, Icons.AutoMirrored.Rounded.CompareArrows, Icons.AutoMirrored.Outlined.CompareArrows, "nav_tools"),
    NavDestination(MainTab.TYPES, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_types")
)

/**
 * Ultra-fast scoped root shell:
 * Only subscribes to navigation + snackbar flows here so inactive tabs stay lazy
 * and updates inside Battle, Atlas, Teams, or Dex never recompose the Scaffold or sibling tabs.
 */
@Composable
fun DexTacticsApp(
    viewModel: DexTacticsViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingEvolution by viewModel.pendingEvolution.collectAsStateWithLifecycle()
    val pendingMoveLearn by viewModel.pendingMoveLearn.collectAsStateWithLifecycle()
    val pendingBackupInspection by viewModel.pendingBackupInspection.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val useRail = maxWidth >= 720.dp
        val showChrome = subScreen == SubScreen.None

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = IceWhite,
                        contentColor = TacticalSurface,
                        actionColor = ScannerCyanContainer
                    )
                }
            },
            bottomBar = {
                if (!useRail && showChrome) {
                    DaylightBottomNav(currentTab = currentTab, onSelectTab = viewModel::selectTab)
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && showChrome) {
                    NavigationRail(containerColor = TacticalSurface, contentColor = IceWhite, modifier = Modifier.fillMaxHeight()) {
                        navDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.tab.label) },
                                label = { Text(dest.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                                    selectedTextColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                                    indicatorColor = if (dest.tab == MainTab.BATTLE) SensorCrimsonContainer else ScannerCyanContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                    VerticalDivider(color = TacticalBorder)
                }

                val tabStateHolder = rememberSaveableStateHolder()
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = Pair(currentTab, subScreen),
                        transitionSpec = {
                            val enteringSub = targetState.second != SubScreen.None && initialState.second == SubScreen.None
                            val exitingSub = targetState.second == SubScreen.None && initialState.second != SubScreen.None
                            when {
                                enteringSub -> (slideInHorizontally(tween(220)) { it / 6 } + fadeIn(tween(180))) togetherWith fadeOut(tween(120))
                                exitingSub -> fadeIn(tween(140)) togetherWith (slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(140)))
                                else -> fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                            }
                        },
                        label = "main_nav_transition"
                    ) { (tab, sub) ->
                        tabStateHolder.SaveableStateProvider(key = if (sub == SubScreen.None) "tab_${tab.name}" else "sub_${sub.hashCode()}") {
                            when (sub) {
                                is SubScreen.PokemonDossier -> DossierSubHost(sub, viewModel)
                                is SubScreen.TeamDetail -> TeamDetailSubHost(sub, viewModel)
                                is SubScreen.MemberEditor -> MemberEditorSubHost(sub, viewModel)
                                SubScreen.None -> when (tab) {
                                    MainTab.POKEDEX -> PokedexTabHost(viewModel)
                                    MainTab.TEAMS -> TeamsTabHost(viewModel)
                                    MainTab.BATTLE -> BattleTabHost(viewModel)
                                    MainTab.ATLAS -> AtlasTabHost(viewModel)
                                    MainTab.TOOLS -> ToolsTabHost(viewModel)
                                    MainTab.TYPES -> TypesTabHost(viewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingEvolution?.let { evoPrompt ->
        com.example.ui.components.EvolutionPromptDialog(
            prompt = evoPrompt,
            shinyMode = shinyMode,
            onConfirm = viewModel::confirmEvolution,
            onCancel = viewModel::cancelEvolution
        )
    }

    if (pendingEvolution == null) {
        pendingMoveLearn?.let { movePrompt ->
            com.example.ui.components.MoveLearnDialog(
                prompt = movePrompt,
                onReplaceSlot = viewModel::confirmMoveLearn,
                onSkip = viewModel::skipMoveLearn
            )
        }
    }

    pendingBackupInspection?.let { summary ->
        com.example.ui.components.BackupPreviewDialog(
            summary = summary,
            onConfirmRestore = viewModel::confirmPendingBackupRestore,
            onDismiss = viewModel::dismissBackupPreview
        )
    }
}

@Composable
private fun DossierSubHost(sub: SubScreen.PokemonDossier, viewModel: DexTacticsViewModel) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val evolutionChain by viewModel.evolutionChain.collectAsStateWithLifecycle()
    val evoLoading by viewModel.evoLoading.collectAsStateWithLifecycle()
    val userMetaMap by viewModel.userMetaMap.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val inspectedMove by viewModel.inspectedMove.collectAsStateWithLifecycle()
    val moveLoading by viewModel.moveLoading.collectAsStateWithLifecycle()
    val locatorIndex by viewModel.dexLocatorIndex.collectAsStateWithLifecycle()

    PokemonDossierScreen(
        pokemonId = sub.pokemonId,
        detailState = detailState,
        evolutionChain = evolutionChain,
        evoLoading = evoLoading,
        userMeta = userMetaMap[sub.pokemonId],
        shinyMode = shinyMode,
        teams = teams,
        inspectedMove = inspectedMove,
        moveLoading = moveLoading,
        onBack = { viewModel.navigateBack() },
        onRetry = { viewModel.loadPokemonDetail(sub.pokemonId, force = true) },
        onToggleShiny = viewModel::toggleShinyMode,
        onToggleFavorite = viewModel::toggleFavorite,
        onSaveNote = viewModel::savePersonalNote,
        onSwitchForm = viewModel::switchDossierForm,
        onSelectEvolution = viewModel::openPokemonDossier,
        onInspectMove = viewModel::inspectMove,
        onClearInspectedMove = viewModel::clearInspectedMove,
        onSendToCalc = viewModel::sendAttackerToCalc,
        onAddToTeam = viewModel::addPokemonToTeam,
        onCreateTeamAndAdd = viewModel::createTeamWithPokemon,
        onSendToArena = viewModel::sendDossierToArena,
        locatorIndex = locatorIndex,
        onJumpToHabitat = viewModel::jumpToAtlasHabitat
    )
}

@Composable
private fun TeamDetailSubHost(sub: SubScreen.TeamDetail, viewModel: DexTacticsViewModel) {
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val team = teams.firstOrNull { it.id == sub.teamId }
    if (team != null) {
        TeamDetailScreen(
            team = team,
            allPokemon = allPokemon,
            onBack = { viewModel.navigateBack() },
            onRenameTeam = { name, notes -> viewModel.renameTeam(team, name, notes) },
            onHealTeam = { viewModel.healTeam(team) },
            onAddPokemonById = { id -> viewModel.addPokemonByIdToTeam(team.id, id) },
            onEditMember = { memberId -> viewModel.openMemberEditor(team.id, memberId) },
            onAdjustHp = viewModel::adjustMemberHp,
            onRemoveMember = viewModel::removeMember,
            onLoadTeamToArena = { side -> viewModel.loadTeamIntoArena(side, team) },
            onLoadTeamToSpeed = {
                viewModel.loadTeamIntoSpeedTracker(team, "A")
                viewModel.selectTab(MainTab.TOOLS)
                viewModel.selectToolsTab(ToolsTab.SPEED)
            },
            onDuplicateMember = viewModel::duplicateMember,
            onMoveMember = { from, to -> viewModel.moveMember(team, from, to) },
            onUpdateTeamMeta = { fld, tags, fav -> viewModel.updateTeamMeta(team, fld, tags, fav) },
            onUndoTeamChange = viewModel::undoLastTeamChange
        )
    } else {
        LaunchedEffect(Unit) { viewModel.navigateBack() }
    }
}

@Composable
private fun MemberEditorSubHost(sub: SubScreen.MemberEditor, viewModel: DexTacticsViewModel) {
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val member = teams.firstOrNull { it.id == sub.teamId }?.members?.firstOrNull { it.id == sub.memberId }
    if (member != null) {
        TeamMemberEditorScreen(
            member = member,
            detailState = detailState,
            onBack = { viewModel.navigateBack() },
            onSave = { updated -> viewModel.updateMember(updated, returnToTeam = true) }
        )
    } else {
        LaunchedEffect(Unit) { viewModel.navigateBack() }
    }
}

@Composable
private fun PokedexTabHost(viewModel: DexTacticsViewModel) {
    val filteredPokemon by viewModel.filteredPokemon.collectAsStateWithLifecycle()
    val recentPokemon by viewModel.recentPokemon.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val cachedCount by viewModel.cachedCount.collectAsStateWithLifecycle()
    val isIndexLoading by viewModel.isIndexLoading.collectAsStateWithLifecycle()
    val indexError by viewModel.indexError.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val fullSyncState by viewModel.fullSyncState.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()

    PokedexScreen(
        pokemonList = filteredPokemon,
        recentPokemon = recentPokemon,
        totalIndexedCount = allPokemon.size,
        cachedCount = cachedCount,
        isLoading = isIndexLoading,
        errorMessage = indexError,
        filterState = filterState,
        fullSyncState = fullSyncState,
        shinyMode = shinyMode,
        darkTheme = darkTheme,
        onToggleDarkTheme = viewModel::toggleDarkTheme,
        onToggleShiny = viewModel::toggleShinyMode,
        onToggleFavorite = viewModel::toggleFavorite,
        onPauseFullSync = viewModel::pauseFullSync,
        onResumeFullSync = viewModel::startOrResumeFullSync,
        onDismissSyncBanner = viewModel::dismissSyncBanner,
        onQueryChange = viewModel::updateSearchQuery,
        onGenSelect = viewModel::updateGenFilter,
        onTypeToggle = viewModel::toggleFilterType,
        onSortSelect = viewModel::updateSortMode,
        onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
        onToggleCachedOnly = viewModel::toggleCachedOnly,
        onStatThresholdsChange = viewModel::updateStatThresholds,
        onResetAdvanced = viewModel::resetAdvancedFilters,
        onRefresh = { viewModel.refreshIndex(force = true) },
        onPokemonClick = viewModel::openPokemonDossier
    )
}

@Composable
private fun TeamsTabHost(viewModel: DexTacticsViewModel) {
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    TeamsListScreen(
        teams = teams,
        onCreateTeam = { name, notes -> viewModel.createTeam(name, notes, openAfter = true) },
        onOpenTeam = viewModel::openTeamDetail,
        onDeleteTeam = viewModel::deleteTeam,
        onDuplicateTeam = viewModel::duplicateTeam,
        onToggleFavorite = viewModel::toggleTeamFavorite,
        onImportShowdown = viewModel::importShowdownTeam
    )
}

@Composable
private fun BattleTabHost(viewModel: DexTacticsViewModel) {
    val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
    val arenaLoadingNote by viewModel.arenaLoadingNote.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val pendingArenaEditor by viewModel.pendingArenaEditor.collectAsStateWithLifecycle()
    val lastBattleOutcome by viewModel.lastBattleOutcome.collectAsStateWithLifecycle()
    val sessionResultRecorded by viewModel.sessionResultRecorded.collectAsStateWithLifecycle()
    val sessionWallet by viewModel.sessionWallet.collectAsStateWithLifecycle()
    val postBattleSummaries by viewModel.postBattleSummaries.collectAsStateWithLifecycle()
    val postBattleLoot by viewModel.postBattleLoot.collectAsStateWithLifecycle()
    val campaignSettings by viewModel.campaignSettings.collectAsStateWithLifecycle()

    BattleScreen(
        arenaState = arenaState,
        loadingNote = arenaLoadingNote,
        shinyMode = shinyMode,
        teams = teams,
        allPokemon = allPokemon,
        onToggleShiny = viewModel::toggleShinyMode,
        onSetFormat = viewModel::setBattleFormat,
        onAddUnitByDexId = viewModel::addUnitToArenaByDexId,
        onLoadTeam = viewModel::loadTeamIntoArena,
        onRemoveUnit = viewModel::removeArenaUnit,
        onUpdateUnitItem = viewModel::updateArenaUnitItem,
        onUpdateUnitTera = viewModel::updateArenaUnitTera,
        onUpdateTwoVsOneBalance = viewModel::updateTwoVsOneBalance,
        onUpdateRuleset = viewModel::updateBattleRuleset,
        onSetAiDifficulty = viewModel::setAiDifficulty,
        onTogglePassAndPlay = viewModel::togglePassAndPlay,
        onSetAnimationSpeed = viewModel::setAnimationSpeed,
        onSetRngSeed = viewModel::setArenaRngSeed,
        onApplyGameMaster = viewModel::applyGameMasterState,
        onStartBattle = viewModel::startBattle,
        onExitToSetup = viewModel::exitBattleToSetup,
        onSelectAction = viewModel::selectBattleAction,
        onSetSelectingSlot = viewModel::setSelectingSlot,
        onExecuteTurn = viewModel::executeArenaTurn,
        onUndoTurn = viewModel::undoLastTurn,
        onSaveReplay = viewModel::saveCurrentReplay,
        onForcedSwitch = viewModel::applyForcedSwitch,
        onSetWeather = viewModel::setArenaFieldWeather,
        onSetTerrain = viewModel::setArenaFieldTerrain,
        onToggleTrickRoom = viewModel::toggleArenaTrickRoom,
        onToggleHazard = viewModel::toggleHazard,
        onTogglePreview = viewModel::toggleDamagePreview,
        onInflictStatus = viewModel::inflictStatusOnSlot,
        pendingArenaEditor = pendingArenaEditor,
        onEditLobbyUnit = viewModel::openArenaEditUnit,
        onSwitchEditorForm = viewModel::switchArenaEditorForm,
        onDismissEditor = viewModel::dismissArenaEditor,
        onQuickAddEditor = viewModel::quickAddArenaUnit,
        onConfirmEditor = viewModel::confirmArenaUnitSetup,
        onSaveEditorToTeam = viewModel::saveConfiguredUnitToTeam,
        lastBattleOutcome = lastBattleOutcome,
        sessionResultRecorded = sessionResultRecorded,
        onRecordWildResult = viewModel::recordBattleEncounterResult,
        sessionWallet = sessionWallet,
        onThrowBagBall = { viewModel.throwBagBallInBattle(it) },
        onUseBagMedicine = viewModel::useBagMedicineInBattle,
        partySummaries = postBattleSummaries,
        lootLabels = postBattleLoot,
        difficultyBadge = campaignSettings.difficulty.shortLabel,
        battleMusicEnabled = campaignSettings.audio.battleMusicEnabled,
        battleMusicVolume = campaignSettings.audio.musicVolume
    )
}

@Composable
private fun AtlasTabHost(viewModel: DexTacticsViewModel) {
    val ttrpgWorlds by viewModel.ttrpgWorlds.collectAsStateWithLifecycle()
    val activeWorldId by viewModel.activeWorldId.collectAsStateWithLifecycle()
    val activeRegionId by viewModel.activeRegionId.collectAsStateWithLifecycle()
    val isGeneratingWorld by viewModel.isGeneratingWorld.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val locatorIndex by viewModel.dexLocatorIndex.collectAsStateWithLifecycle()
    val pendingHabitatFocus by viewModel.pendingHabitatFocus.collectAsStateWithLifecycle()
    val diagnosticsDbCounts by viewModel.diagnosticsDbCounts.collectAsStateWithLifecycle()
    val worldChronicle by viewModel.worldChronicle.collectAsStateWithLifecycle()
    val factions by viewModel.factions.collectAsStateWithLifecycle()
    val allDungeonProgress by viewModel.allDungeonProgress.collectAsStateWithLifecycle()
    val regionPainterOverrides by viewModel.regionPainterOverrides.collectAsStateWithLifecycle()
    val sessionWallet by viewModel.sessionWallet.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val nuzlockeRuns by viewModel.nuzlockeRuns.collectAsStateWithLifecycle()
    val nuzlockeEncounters by viewModel.nuzlockeEncounters.collectAsStateWithLifecycle()
    val partyVitals by viewModel.partyVitals.collectAsStateWithLifecycle()
    val campaignSettings by viewModel.campaignSettings.collectAsStateWithLifecycle()
    val trainerProfile by viewModel.trainerProfile.collectAsStateWithLifecycle()
    val rivalArcStage = partyVitals.rivalArcStages[activeWorldId.orEmpty()] ?: 0

    AtlasScreen(
        worlds = ttrpgWorlds,
        activeWorldId = activeWorldId,
        activeRegionId = activeRegionId,
        isGenerating = isGeneratingWorld,
        allPokemon = allPokemon,
        darkTheme = darkTheme,
        shinyMode = shinyMode,
        onSelectWorld = viewModel::selectAtlasWorld,
        onSelectRegion = viewModel::selectAtlasRegion,
        onGenerateWorld = viewModel::generateTtrpgWorld,
        onDeleteWorld = viewModel::deleteTtrpgWorld,
        onImportWorldJson = viewModel::importTtrpgWorldJson,
        onUpsertPin = viewModel::upsertTtrpgPin,
        onDeletePin = viewModel::deleteTtrpgPin,
        onOpenPokemonDossier = viewModel::openPokemonDossier,
        onSendEncounterToArena = viewModel::sendEncounterToArena,
        onUpdateExploration = viewModel::updateRegionExploration,
        onUpdateWorldNotes = viewModel::updateTtrpgWorldNotes,
        onChallengeLeader = { title, team -> viewModel.challengeLeaderInArena(title, team) },
        onChallengeLeaderWithBadge = viewModel::challengeLeaderInArena,
        onSyncWeatherToArena = { rw -> viewModel.setArenaFieldWeather(rw.arenaWeather) },
        onShowMessage = viewModel::showToastMessage,
        onSendEncounterPackToArena = viewModel::sendEncounterPackToArena,
        onAddExpeditionLog = viewModel::addExpeditionLog,
        onOpenCaptureCalculator = viewModel::openCaptureCalculator,
        onGlobalFtsSearch = viewModel::searchGlobalFts,
        migrationSnapshot = locatorIndex?.migrationSnapshot,
        onMigrationInspected = viewModel::markMigrationSeen,
        pendingHabitatFocus = pendingHabitatFocus,
        onConsumeHabitatFocus = viewModel::consumePendingHabitatFocus,
        diagnosticsDbCounts = diagnosticsDbCounts,
        onRefreshDiagnosticsDbCounts = viewModel::refreshDiagnosticsDbCounts,
        chronicleEntries = worldChronicle,
        factions = factions,
        dungeonProgressList = allDungeonProgress,
        painterOverrides = regionPainterOverrides,
        onLogChronicle = { kind, title, detail -> viewModel.logChronicle(kind, title, detail) },
        onDeleteChronicleEntry = viewModel::deleteChronicleEntry,
        onSaveFactions = viewModel::saveFactionsForWorld,
        onUpdateFaction = viewModel::updateFaction,
        onSaveDungeonProgress = viewModel::saveDungeonProgress,
        onSavePainterOverride = viewModel::saveRegionPainterOverride,
        onResetPainterOverride = viewModel::resetRegionPainterOverride,
        sessionWallet = sessionWallet,
        teams = teams,
        nuzlockeRuns = nuzlockeRuns,
        nuzlockeEncounters = nuzlockeEncounters,
        onToggleSessionStrip = viewModel::setSessionStripExpanded,
        onHealPartyFromTown = viewModel::healPartyFromTown,
        onPurchaseMartItem = viewModel::purchaseMartItem,
        onChallengeTownGym = { title, roster, badge, prize ->
            viewModel.challengeLeaderInArena(title, roster, badge, prizeDollars = prize, isDungeonBoss = false)
        },
        onChallengeDungeonBoss = { title, roster, prize ->
            viewModel.challengeLeaderInArena(title, roster, gymBadge = null, prizeDollars = prize, isDungeonBoss = true)
        },
        onJumpToTeams = { viewModel.selectTab(MainTab.TEAMS) },
        onJumpToCampaign = {
            viewModel.selectTab(MainTab.TOOLS)
            viewModel.selectToolsTab(com.example.ui.ToolsTab.CAMPAIGN)
        },
        onUseBagMedicineOnTeam = viewModel::useBagMedicineOnTeam,
        onConsumeFieldItem = viewModel::consumeBagFieldItem,
        onRerollWorldNames = viewModel::rerollWorldNames,
        onRebuildWorldEcology = viewModel::rebuildWorldEcology,
        onResetGroupNames = viewModel::resetGroupNamesForWorld,
        onToggleGmInfiniteMoney = viewModel::setGmInfiniteMoney,
        onGrantDollars = { amt -> viewModel.grantPokeDollars(amt, "Atlas Party") },
        onThrowWildBall = viewModel::throwBallAtWildEncounter,
        ambientAudioEnabled = campaignSettings.audio.ambientEnabled,
        onToggleAmbientAudio = { viewModel.setAmbientAudioEnabled(!campaignSettings.audio.ambientEnabled) },
        audioSettings = campaignSettings.audio,
        onUpdateAudio = viewModel::updateAudioMixer,
        campaignDifficulty = campaignSettings.difficulty,
        defeatedTrainerIds = campaignSettings.defeatedTrainerIds,
        onMarkTrainerDefeated = viewModel::markAtlasTrainerDefeated,
        rivalArcStage = rivalArcStage,
        sfxEnabled = trainerProfile.badgeChimeEnabled
    )
}

@Composable
private fun ToolsTabHost(viewModel: DexTacticsViewModel) {
    val toolsTab by viewModel.toolsTab.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val compareA by viewModel.compareA.collectAsStateWithLifecycle()
    val compareB by viewModel.compareB.collectAsStateWithLifecycle()
    val speedEntries by viewModel.speedEntries.collectAsStateWithLifecycle()
    val speedTrickRoom by viewModel.speedTrickRoom.collectAsStateWithLifecycle()
    val battleReplays by viewModel.battleReplays.collectAsStateWithLifecycle()
    val abilityIndex by viewModel.abilityIndex.collectAsStateWithLifecycle()
    val moveIndex by viewModel.moveIndex.collectAsStateWithLifecycle()
    val allCachedMoves by viewModel.allCachedMoves.collectAsStateWithLifecycle()
    val wikiLoading by viewModel.wikiLoading.collectAsStateWithLifecycle()
    val inspectedAbility by viewModel.inspectedAbility.collectAsStateWithLifecycle()
    val abilityLoading by viewModel.abilityLoading.collectAsStateWithLifecycle()
    val inspectedMove by viewModel.inspectedMove.collectAsStateWithLifecycle()
    val moveLoading by viewModel.moveLoading.collectAsStateWithLifecycle()
    val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val largeText by viewModel.largeText.collectAsStateWithLifecycle()
    val colorBlindTypes by viewModel.colorBlindTypes.collectAsStateWithLifecycle()
    val pcBoxEntries by viewModel.pcBoxEntries.collectAsStateWithLifecycle()
    val trainerProfile by viewModel.trainerProfile.collectAsStateWithLifecycle()
    val expeditionLog by viewModel.expeditionLog.collectAsStateWithLifecycle()
    val badgeCaseEntries by viewModel.badgeCaseEntries.collectAsStateWithLifecycle()
    val livingDexSummary by viewModel.livingDexSummary.collectAsStateWithLifecycle()
    val locatorIndex by viewModel.dexLocatorIndex.collectAsStateWithLifecycle()
    val diceHistory by viewModel.diceHistory.collectAsStateWithLifecycle()
    val initiativeUnits by viewModel.initiativeUnits.collectAsStateWithLifecycle()
    val initiativeTrickRoom by viewModel.initiativeTrickRoom.collectAsStateWithLifecycle()
    val initiativeRound by viewModel.initiativeRound.collectAsStateWithLifecycle()
    val gmCards by viewModel.gmEncounterCards.collectAsStateWithLifecycle()
    val nuzlockeRuns by viewModel.nuzlockeRuns.collectAsStateWithLifecycle()
    val nuzlockeEncounters by viewModel.nuzlockeEncounters.collectAsStateWithLifecycle()
    val shinyHunts by viewModel.shinyHunts.collectAsStateWithLifecycle()
    val gymLeagueNodes by viewModel.gymLeagueNodes.collectAsStateWithLifecycle()
    val sessionWallet by viewModel.sessionWallet.collectAsStateWithLifecycle()
    val campaignSettings by viewModel.campaignSettings.collectAsStateWithLifecycle()
    val ttrpgWorlds by viewModel.ttrpgWorlds.collectAsStateWithLifecycle()
    val activeWorldId by viewModel.activeWorldId.collectAsStateWithLifecycle()
    val activeRegionId by viewModel.activeRegionId.collectAsStateWithLifecycle()
    val activeAtlasRegionName = remember(ttrpgWorlds, activeWorldId, activeRegionId) {
        val w = ttrpgWorlds.firstOrNull { it.id == activeWorldId } ?: ttrpgWorlds.firstOrNull()
        w?.regions?.firstOrNull { it.id == activeRegionId }?.name
            ?: w?.regions?.firstOrNull()?.name
            ?: "Kanto"
    }

    ToolsScreen(
        activeTab = toolsTab,
        onSelectTab = viewModel::selectToolsTab,
        allPokemon = allPokemon,
        teams = teams,
        shinyMode = shinyMode,
        compareA = compareA,
        compareB = compareB,
        onPickCompare = viewModel::pickCompareUnit,
        onUpdateCompare = viewModel::updateCompareUnit,
        onOpenInCalc = viewModel::sendToDamageCalc,
        speedEntries = speedEntries,
        speedTrickRoom = speedTrickRoom,
        onAddSpeedByDex = viewModel::addSpeedEntryByDexId,
        onLoadTeamToSpeed = viewModel::loadTeamIntoSpeedTracker,
        onUpdateSpeedEntry = viewModel::updateSpeedEntry,
        onRemoveSpeedEntry = viewModel::removeSpeedEntry,
        onToggleSpeedTrickRoom = viewModel::toggleSpeedTrickRoom,
        onClearSpeed = viewModel::clearSpeedTracker,
        replays = battleReplays,
        onDeleteReplay = viewModel::deleteReplay,
        abilityIndex = abilityIndex,
        moveIndex = moveIndex,
        cachedMoves = allCachedMoves,
        wikiLoading = wikiLoading,
        inspectedAbility = inspectedAbility,
        abilityLoading = abilityLoading,
        inspectedMove = inspectedMove,
        moveLoading = moveLoading,
        onInspectAbility = viewModel::inspectAbility,
        onClearAbility = viewModel::clearInspectedAbility,
        onInspectMove = viewModel::inspectMove,
        onClearMove = viewModel::clearInspectedMove,
        hasActiveBattle = arenaState.isBattleActive,
        onLoadFromBattle = viewModel::loadBattleIntoDamageCalc,
        onImportReplayJson = viewModel::importSingleReplayJson,
        darkTheme = darkTheme,
        largeText = largeText,
        colorBlindTypes = colorBlindTypes,
        onToggleDarkTheme = viewModel::toggleDarkTheme,
        onToggleLargeText = viewModel::toggleLargeText,
        onToggleColorBlindTypes = viewModel::toggleColorBlindTypes,
        onPlayPuzzle = viewModel::loadPuzzleIntoArena,
        onAddDraftToBattle = { id ->
            viewModel.addUnitToArenaByDexId(BattleSideId.SIDE_A, id, 0)
            viewModel.selectTab(MainTab.BATTLE)
        },
        onExportBackupJson = viewModel::exportBackupJson,
        onImportBackupJson = viewModel::inspectBackupJson,
        pcBoxEntries = pcBoxEntries,
        trainerProfile = trainerProfile,
        expeditionLog = expeditionLog,
        badgeCaseEntries = badgeCaseEntries,
        livingDexSummary = livingDexSummary,
        locatorIndex = locatorIndex,
        onSaveTrainerProfile = viewModel::saveTrainerProfile,
        onSetBadgeEarned = viewModel::setBadgeEarned,
        onUpdateBadgePolish = viewModel::updateBadgePolish,
        onSetLivingDexStatus = viewModel::setLivingDexStatus,
        onSetLivingDexBatch = viewModel::setLivingDexStatusBatch,
        onJumpToHabitat = viewModel::jumpToAtlasHabitat,
        onAddPcBoxEntry = viewModel::addPcBoxEntry,
        onDeletePcBoxEntry = viewModel::deletePcBoxEntry,
        onCopyPcBoxToTeam = viewModel::sendPcBoxEntryToTeam,
        onUpdateTrainerName = viewModel::updateTrainerName,
        onAdjustPokeDollars = viewModel::adjustPokeDollars,
        onToggleBadge = viewModel::toggleBadge,
        onAdjustBagItem = viewModel::adjustBagItem,
        onAddExpeditionLog = viewModel::addExpeditionLog,
        onDeleteExpeditionLog = viewModel::deleteExpeditionLog,
        diceHistory = diceHistory,
        onRollDice = viewModel::rollDice,
        onClearDiceHistory = viewModel::clearDiceHistory,
        initiativeUnits = initiativeUnits,
        initiativeTrickRoom = initiativeTrickRoom,
        initiativeRound = initiativeRound,
        sessionWallet = sessionWallet,
        onToggleGmInfiniteMoney = viewModel::setGmInfiniteMoney,
        onGrantDollars = viewModel::grantPokeDollars,
        onSetDollars = viewModel::setPokeDollars,
        onAddInitiativeByDex = viewModel::addInitiativeUnitByDex,
        onLoadTeamToInitiative = viewModel::loadTeamIntoInitiative,
        onUpdateInitiativeUnit = viewModel::updateInitiativeUnit,
        onRemoveInitiativeUnit = viewModel::removeInitiativeUnit,
        onClearInitiative = viewModel::clearInitiativeUnits,
        onToggleInitiativeTrickRoom = viewModel::toggleInitiativeTrickRoom,
        onStepInitiativeTurn = viewModel::stepInitiativeTurn,
        gmCards = gmCards,
        onSaveGmCard = viewModel::saveGmEncounterCard,
        onDeleteGmCard = viewModel::deleteGmEncounterCard,
        onLaunchGmCard = viewModel::launchGmEncounterInArena,
        nuzlockeRuns = nuzlockeRuns,
        nuzlockeEncounters = nuzlockeEncounters,
        shinyHunts = shinyHunts,
        gymLeagueNodes = gymLeagueNodes,
        activeRegionName = activeAtlasRegionName,
        onSaveNuzlockeRun = viewModel::saveNuzlockeRun,
        onDeleteNuzlockeRun = viewModel::deleteNuzlockeRun,
        onSaveNuzlockeEncounter = viewModel::saveNuzlockeEncounter,
        onDeleteNuzlockeEncounter = viewModel::deleteNuzlockeEncounter,
        onStartShinyHunt = viewModel::startShinyHunt,
        onAdjustShinyHuntCount = viewModel::adjustShinyHuntCount,
        onMarkShinyHuntCaught = viewModel::markShinyHuntCaught,
        onDeleteShinyHunt = viewModel::deleteShinyHunt,
        onChallengeLeagueNode = viewModel::challengeLeagueNode,
        onToggleLeagueCleared = viewModel::toggleLeagueNodeCleared,
        onApplyOptimizedEvsToMember = viewModel::applyOptimizedEvsToMember,
        campaignSettings = campaignSettings,
        onSelectDifficulty = viewModel::setCampaignDifficulty,
        onUpdateNuzlockeRules = viewModel::updateNuzlockeRules,
        onUpdateAudio = viewModel::updateAudioMixer
    )
}

@Composable
private fun TypesTabHost(viewModel: DexTacticsViewModel) {
    val selectedAttackType by viewModel.selectedAttackType.collectAsStateWithLifecycle()
    val defenderType1 by viewModel.defenderType1.collectAsStateWithLifecycle()
    val defenderType2 by viewModel.defenderType2.collectAsStateWithLifecycle()
    TypesScreen(
        selectedAttackType = selectedAttackType,
        defenderType1 = defenderType1,
        defenderType2 = defenderType2,
        onSelectAttackType = viewModel::selectAttackType,
        onToggleDefenderType = viewModel::toggleDefenderType,
        onClearDefenderTypes = viewModel::clearDefenderTypes
    )
}

@Composable
private fun DaylightBottomNav(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Column {
        HorizontalDivider(color = TacticalBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = TacticalSurface,
            contentColor = IceWhite,
            windowInsets = WindowInsets.navigationBars
        ) {
            navDestinations.forEach { dest ->
                val selected = currentTab == dest.tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(dest.tab) },
                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.tab.label) },
                    label = { Text(dest.tab.label, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                        selectedTextColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                        indicatorColor = if (dest.tab == MainTab.BATTLE) SensorCrimsonContainer else ScannerCyanContainer,
                        unselectedIconColor = SlateMuted,
                        unselectedTextColor = SlateMuted
                    ),
                    modifier = Modifier.testTag(dest.tag)
                )
            }
        }
    }
}
