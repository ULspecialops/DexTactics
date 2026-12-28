package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtlasTokensStore
import com.example.domain.AtlasArtStyle
import com.example.domain.AtlasMapLayer
import com.example.domain.AtlasOverviewMode
import com.example.domain.AtlasRenderStats
import com.example.domain.AtlasTeamToken
import com.example.domain.AtlasTeamTokenCodec
import com.example.domain.ChunkCoord
import com.example.domain.ChunkGridMath
import com.example.domain.DerivedLayerMap
import com.example.domain.DungeonGenerator
import com.example.domain.FerryVessel
import com.example.domain.FogMask
import com.example.domain.GeneratedDungeon
import com.example.domain.HabitatZoneEngine
import com.example.domain.LayerPortal
import com.example.domain.LeaderPokemonSlot
import com.example.domain.LocationLoreEngine
import com.example.domain.MassOutbreak
import com.example.domain.MultiLayerMapEngine
import com.example.domain.PerfMode
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.QuestStatus
import com.example.domain.RegionEcologyMap
import com.example.domain.RegionWeather
import com.example.domain.RegionalQuest
import com.example.domain.RegionalQuestEngine
import com.example.domain.ResolvedPerfProfile
import com.example.domain.RoamerAlert
import com.example.domain.RoamingActor
import com.example.domain.RolledEncounter
import com.example.domain.RulerMetrics
import com.example.domain.RulerPoint
import com.example.domain.TimeOfDay
import com.example.domain.TravelPlan
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldClockState
import com.example.domain.WorldSimulationEngine
import com.example.domain.AtlasCameraMath
import com.example.domain.WorldTravelPlanner
import com.example.ui.components.TacticalPanelCard
import com.example.ui.map.ChunkedAtlasRenderer
import com.example.ui.map.DevicePerfDetector
import com.example.ui.map.MapLod
import com.example.ui.map.PooledFogSurface
import com.example.ui.map.RegionBitmapRenderer
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class PinLayerFilter(val label: String) {
    ALL("All"),
    TOWNS("Settlements"),
    GYMS("Gyms"),
    DUNGEONS("Dungeons"),
    ROUTES("Routes"),
    SECRETS("Secrets"),
    NOTES("Notes")
}

private const val ATLAS_CLOCK_PREFS = "dex_tactics_atlas_clock_v1"

private fun loadPersistedWorldClock(context: android.content.Context, worldId: String?): WorldClockState {
    if (worldId.isNullOrBlank()) return WorldClockState()
    val prefs = context.applicationContext.getSharedPreferences(ATLAS_CLOCK_PREFS, android.content.Context.MODE_PRIVATE)
    val hour = prefs.getInt("hour_$worldId", 10).coerceIn(0, 23)
    val dayCount = prefs.getInt("day_$worldId", 1).coerceAtLeast(1)
    return WorldClockState(hour = hour, dayCount = dayCount)
}

private fun savePersistedWorldClock(context: android.content.Context, worldId: String?, clock: WorldClockState) {
    if (worldId.isNullOrBlank()) return
    val prefs = context.applicationContext.getSharedPreferences(ATLAS_CLOCK_PREFS, android.content.Context.MODE_PRIVATE)
    prefs.edit()
        .putInt("hour_$worldId", clock.hour.coerceIn(0, 23))
        .putInt("day_$worldId", clock.dayCount.coerceAtLeast(1))
        .apply()
}

private fun parseQuestRewardDollars(rewardText: String): Int {
    val beforeCurrency = rewardText.substringBefore('₽').trim()
    val digits = beforeCurrency.filter { it.isDigit() }
    return digits.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
}

private enum class AtlasToolMode(val label: String) {
    INSPECT("Inspect"),
    TRAVEL("Travel"),
    RULER("Ruler"),
    FOG("Fog"),
    PIN("Pin")
}

@Composable
fun AtlasScreen(
    worlds: List<TtrpgWorld>,
    activeWorldId: String?,
    activeRegionId: String?,
    isGenerating: Boolean,
    allPokemon: List<PokemonSummary>,
    darkTheme: Boolean,
    shinyMode: Boolean,
    onSelectWorld: (String?) -> Unit,
    onSelectRegion: (String?) -> Unit,
    onGenerateWorld: (TtrpgWorldConfig) -> Unit,
    onDeleteWorld: (String) -> Unit,
    onImportWorldJson: (String) -> Unit,
    onUpsertPin: (String, TtrpgPin) -> Unit,
    onDeletePin: (String, String) -> Unit,
    onOpenPokemonDossier: (Int) -> Unit,
    onSendEncounterToArena: (Int, Int) -> Unit,
    onUpdateExploration: (String, String, ByteArray, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateWorldNotes: (String, String) -> Unit = { _, _ -> },
    onChallengeLeader: (String, List<LeaderPokemonSlot>) -> Unit = { _, _ -> },
    onSyncWeatherToArena: (RegionWeather) -> Unit = {},
    onShowMessage: (String) -> Unit,
    onSendEncounterPackToArena: (List<Int>, Int, String) -> Unit = { ids, lv, _ -> ids.firstOrNull()?.let { onSendEncounterToArena(it, lv) } },
    onAddExpeditionLog: (com.example.domain.ExpeditionLogEntry) -> Unit = {},
    onOpenCaptureCalculator: () -> Unit = {},
    onGlobalFtsSearch: suspend (String, String) -> List<com.example.data.local.SearchIndexFtsEntity> = { _, _ -> emptyList() },
    migrationSnapshot: com.example.domain.MigrationRouteSnapshot? = null,
    onChallengeLeaderWithBadge: (String, List<LeaderPokemonSlot>, com.example.domain.PendingGymBadge?) -> Unit = { title, team, _ -> onChallengeLeader(title, team) },
    onMigrationInspected: (String) -> Unit = {},
    pendingHabitatFocus: com.example.domain.PendingHabitatFocus? = null,
    onConsumeHabitatFocus: () -> Unit = {},
    diagnosticsDbCounts: com.example.data.DiagnosticsDbCounts? = null,
    onRefreshDiagnosticsDbCounts: () -> Unit = {},
    chronicleEntries: List<com.example.domain.WorldChronicleEntry> = emptyList(),
    factions: List<com.example.domain.FactionStateModel> = emptyList(),
    dungeonProgressList: List<com.example.domain.DungeonProgressModel> = emptyList(),
    painterOverrides: List<com.example.domain.RegionPainterOverrideModel> = emptyList(),
    onLogChronicle: (com.example.domain.ChronicleEventKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteChronicleEntry: (Long) -> Unit = {},
    onSaveFactions: (List<com.example.domain.FactionStateModel>) -> Unit = {},
    onUpdateFaction: (com.example.domain.FactionStateModel) -> Unit = {},
    onSaveDungeonProgress: (com.example.domain.DungeonProgressModel) -> Unit = {},
    onSavePainterOverride: (com.example.domain.RegionPainterOverrideModel) -> Unit = {},
    onResetPainterOverride: (String) -> Unit = {},
    sessionWallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    teams: List<com.example.domain.TeamWithMembers> = emptyList(),
    nuzlockeRuns: List<com.example.domain.NuzlockeRunModel> = emptyList(),
    nuzlockeEncounters: List<com.example.domain.NuzlockeEncounterModel> = emptyList(),
    onToggleSessionStrip: (Boolean) -> Unit = {},
    onHealPartyFromTown: (Long?, String) -> Unit = { _, _ -> },
    onPurchaseMartItem: (String, Int) -> Boolean = { _, _ -> false },
    onChallengeTownGym: (String, List<LeaderPokemonSlot>, com.example.domain.PendingGymBadge?, Int) -> Unit = { t, r, b, _ -> onChallengeLeaderWithBadge(t, r, b) },
    onChallengeDungeonBoss: (String, List<LeaderPokemonSlot>, Int) -> Unit = { t, r, _ -> onChallengeLeader(t, r) },
    onJumpToTeams: () -> Unit = {},
    onJumpToCampaign: () -> Unit = {},
    onUseBagMedicineOnTeam: (itemKey: String, teamId: Long, memberId: Long) -> String = { _, _, _ -> "Bag unavailable." },
    onConsumeFieldItem: (String) -> Boolean = { false },
    onRerollWorldNames: (String) -> Unit = {},
    onRebuildWorldEcology: (String) -> Unit = {},
    onResetGroupNames: (String) -> Unit = {},
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null,
    onThrowWildBall: ((com.example.domain.RolledEncounter, com.example.domain.PokeBallType, String, String, Boolean, Boolean, (com.example.domain.WildCatchOutcome) -> Unit) -> Unit)? = null,
    ambientAudioEnabled: Boolean = false,
    onToggleAmbientAudio: () -> Unit = {},
    audioSettings: com.example.domain.AudioMixerSettings? = null,
    onUpdateAudio: (((com.example.domain.AudioMixerSettings) -> com.example.domain.AudioMixerSettings) -> Unit)? = null,
    campaignDifficulty: com.example.domain.CampaignDifficulty = com.example.domain.CampaignDifficulty.STANDARD,
    defeatedTrainerIds: Set<String> = emptySet(),
    onMarkTrainerDefeated: (String) -> Unit = {},
    rivalArcStage: Int = 0,
    sfxEnabled: Boolean = true
) {
    val context = LocalContext.current
    var showGenerateDialog by remember { mutableStateOf(false) }
    var gmView by remember { mutableStateOf(true) }
    var exportPendingJson by remember { mutableStateOf<String?>(null) }
    var worldClock by remember(activeWorldId) { mutableStateOf(loadPersistedWorldClock(context, activeWorldId)) }
    var perfMode by remember { mutableStateOf(DevicePerfDetector.loadPerfMode(context)) }
    var artStyle by remember { mutableStateOf(DevicePerfDetector.loadArtStyle(context)) }
    var overviewMode by remember { mutableStateOf(DevicePerfDetector.loadOverviewMode(context)) }
    var reducedMotion by remember { mutableStateOf(DevicePerfDetector.loadReducedMotion(context)) }
    var globeResOverride by remember { mutableIntStateOf(DevicePerfDetector.loadGlobeResolutionOverride(context)) }
    var planetMigrationRev by remember { mutableIntStateOf(0) }
    var showWorldForge by remember { mutableStateOf(false) }
    var showDirectory by remember { mutableStateOf(false) }
    var showPerfHud by remember { mutableStateOf(false) }
    var showMiniHud by remember { mutableStateOf(false) }
    var showFtsSearch by remember { mutableStateOf(false) }
    var showBagDrawer by remember { mutableStateOf(false) }
    var pendingSettings by remember { mutableStateOf<com.example.domain.PlanetarySettings?>(null) }
    var pendingRemap by remember { mutableStateOf<com.example.domain.RemapPreview?>(null) }
    var stressBenchId by remember { mutableIntStateOf(0) }
    var stressBenchRunning by remember { mutableStateOf(false) }
    val perfProfile = remember(perfMode) { DevicePerfDetector.resolveForDevice(context, perfMode) }
    val apiLevel = remember { android.os.Build.VERSION.SDK_INT }

    fun updateWorldClock(next: WorldClockState) {
        worldClock = next
        savePersistedWorldClock(context, activeWorldId, next)
    }

    LaunchedEffect(worldClock.autoAdvance, activeWorldId) {
        while (worldClock.autoAdvance) {
            delay(8_000L)
            updateWorldClock(worldClock.advance(1))
        }
    }

    val activeWorld = remember(worlds, activeWorldId) { worlds.firstOrNull { it.id == activeWorldId } }
    val activeRegion = remember(activeWorld, activeRegionId) {
        activeWorld?.regions?.firstOrNull { it.id == activeRegionId }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                onImportWorldJson(text)
            } ?: onShowMessage("Could not read selected atlas file.")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = exportPendingJson
        exportPendingJson = null
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                onShowMessage("World Atlas exported!")
            }.onFailure {
                onShowMessage("Export failed: ${it.message}")
            }
        }
    }

    BackHandler(enabled = activeRegion != null || activeWorld != null) {
        when {
            activeRegion != null -> onSelectRegion(null)
            activeWorld != null -> onSelectWorld(null)
        }
    }

    var atlasChromeCollapsed by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val activeRun = remember(nuzlockeRuns) {
            nuzlockeRuns.firstOrNull { it.status == com.example.domain.NuzlockeRunStatus.ACTIVE }
        }
        AnimatedVisibility(
            visible = !atlasChromeCollapsed,
            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
        ) {
            com.example.ui.components.ActiveSessionStrip(
                wallet = sessionWallet,
                activeTeam = teams.firstOrNull(),
                activeRun = activeRun,
                runEncounters = nuzlockeEncounters,
                onToggleExpanded = onToggleSessionStrip,
                onJumpToTeams = onJumpToTeams,
                onJumpToCampaign = onJumpToCampaign,
                onOpenBag = { showBagDrawer = true },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when {
            activeWorld != null && activeRegion != null -> {
                LaunchedEffect(activeWorld.id, activeRegion.id, darkTheme, perfProfile.effectiveTierName) {
                    if (perfProfile.effectiveTierName != "Ultra Perf" && activeWorld.regions.size > 1) {
                        kotlinx.coroutines.delay(650L)
                        RegionBitmapRenderer.prefetchNeighborPreviews(
                            regions = activeWorld.regions,
                            activeRegionId = activeRegion.id,
                            darkTheme = darkTheme,
                            maxNeighbors = if (perfProfile.effectiveTierName == "Eco Lite") 1 else 2
                        )
                    }
                }
                RegionMapExplorer(
                    world = activeWorld,
                    region = activeRegion,
                    clock = worldClock,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    shinyMode = shinyMode,
                    perfMode = perfMode,
                    artStyle = artStyle,
                    perfProfile = perfProfile,
                    reducedMotion = reducedMotion,
                    apiLevel = apiLevel,
                    allPokemon = allPokemon,
                    onUpdatePerfMode = {
                        perfMode = it
                        DevicePerfDetector.savePerfMode(context, it)
                    },
                    onUpdateArtStyle = {
                        artStyle = it
                        DevicePerfDetector.saveArtStyle(context, it)
                    },
                    onUpdateClock = ::updateWorldClock,
                    onToggleGmView = { gmView = !gmView },
                    onBackToAtlas = { onSelectRegion(null) },
                    onUpsertPin = { onUpsertPin(activeWorld.id, it) },
                    onDeletePin = { onDeletePin(activeWorld.id, it) },
                    onOpenPokemonDossier = onOpenPokemonDossier,
                    onSendEncounterToArena = { id, lv, w ->
                        onSyncWeatherToArena(w)
                        onSendEncounterToArena(id, lv)
                    },
                    onUpdateExploration = { fog, px, py ->
                        onUpdateExploration(activeWorld.id, activeRegion.id, fog, px, py)
                    },
                    onUpdateWorldNotes = { nextNotes ->
                        onUpdateWorldNotes(activeWorld.id, nextNotes)
                    },
                    onChallengeLeader = { title, team, w ->
                        onSyncWeatherToArena(w)
                        onChallengeLeader(title, team)
                    },
                    onChallengeLeaderWithBadge = { title, team, w, badge ->
                        onSyncWeatherToArena(w)
                        onChallengeLeaderWithBadge(title, team, badge)
                    },
                    pendingHabitatFocus = pendingHabitatFocus?.takeIf { it.regionId == activeRegion.id },
                    onConsumeHabitatFocus = onConsumeHabitatFocus,
                    onSyncWeatherToArena = { w ->
                        onSyncWeatherToArena(w)
                        onShowMessage("Arena weather set to ${w.arenaWeather.label}")
                    },
                    onShowMessage = onShowMessage,
                    onSendEncounterPackToArena = onSendEncounterPackToArena,
                    onAddExpeditionLog = onAddExpeditionLog,
                    onOpenCaptureCalculator = onOpenCaptureCalculator,
                    chronicleEntries = chronicleEntries,
                    factions = factions,
                    dungeonProgressList = dungeonProgressList,
                    painterOverride = painterOverrides.firstOrNull { it.regionId == activeRegion.id },
                    onLogChronicle = onLogChronicle,
                    onDeleteChronicleEntry = onDeleteChronicleEntry,
                    onSaveFactions = onSaveFactions,
                    onUpdateFaction = onUpdateFaction,
                    onSaveDungeonProgress = onSaveDungeonProgress,
                    onSavePainterOverride = onSavePainterOverride,
                    onResetPainterOverride = { onResetPainterOverride(activeRegion.id) },
                    wallet = sessionWallet,
                    teams = teams,
                    onHealPartyFromTown = onHealPartyFromTown,
                    onPurchaseMartItem = onPurchaseMartItem,
                    onSailToRegion = { targetId -> onSelectRegion(targetId) },
                    onChallengeTownGym = { title, roster, w, badge, prize ->
                        onSyncWeatherToArena(w)
                        onChallengeTownGym(title, roster, badge, prize)
                    },
                    onChallengeDungeonBoss = { title, roster, w, prize ->
                        onSyncWeatherToArena(w)
                        onChallengeDungeonBoss(title, roster, prize)
                    },
                    onUseBagMedicineOnTeam = onUseBagMedicineOnTeam,
                    onConsumeFieldItem = onConsumeFieldItem,
                    onRerollWorldNames = { onRerollWorldNames(activeWorld.id) },
                    onRebuildWorldEcology = { onRebuildWorldEcology(activeWorld.id) },
                    onResetGroupNames = { onResetGroupNames(activeWorld.id) },
                    onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
                    onGrantDollars = onGrantDollars,
                    onThrowWildBall = onThrowWildBall,
                    ambientAudioEnabled = ambientAudioEnabled,
                    onToggleAmbientAudio = onToggleAmbientAudio,
                    audioSettings = audioSettings,
                    onUpdateAudio = onUpdateAudio,
                    campaignDifficulty = campaignDifficulty,
                    defeatedTrainerIds = defeatedTrainerIds,
                    onMarkTrainerDefeated = onMarkTrainerDefeated,
                    rivalArcStage = rivalArcStage,
                    sfxEnabled = sfxEnabled,
                    chromeCollapsed = atlasChromeCollapsed,
                    onToggleChromeCollapsed = { atlasChromeCollapsed = it }
                )
            }
            activeWorld != null -> {
                val isPlanetMigrated = remember(activeWorld.id, planetMigrationRev) {
                    DevicePerfDetector.isWorldPlanetMigrated(context, activeWorld.id)
                }
                val savedPlanetSettings = remember(activeWorld.id, planetMigrationRev) {
                    DevicePerfDetector.loadPlanetSettings(context, activeWorld.id)
                }
                WorldAtlasOverview(
                    world = activeWorld,
                    clock = worldClock,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    perfProfile = perfProfile,
                    reducedMotion = reducedMotion,
                    globeResolutionOverride = globeResOverride,
                    planetSettings = savedPlanetSettings,
                    overviewMode = overviewMode,
                    isMigratedLegacy = isPlanetMigrated,
                    stressBenchmarkRequestId = stressBenchId,
                    onStressBenchmarkDone = {
                        stressBenchRunning = false
                        onShowMessage("5s spin stress test complete!")
                    },
                    onUpdateOverviewMode = { next ->
                        overviewMode = next
                        DevicePerfDetector.saveOverviewMode(context, next)
                    },
                    onMigrateToPlanet = {
                        DevicePerfDetector.markWorldPlanetMigrated(context, activeWorld.id)
                        planetMigrationRev++
                        onShowMessage("World synced to planetary latitude belts!")
                    },
                    onUpdateClock = ::updateWorldClock,
                    onSyncWeatherToArena = { w ->
                        onSyncWeatherToArena(w)
                        onShowMessage("Arena weather set to ${w.arenaWeather.label}")
                    },
                    onToggleGmView = { gmView = !gmView },
                    onBackToLibrary = { onSelectWorld(null) },
                    onOpenRegion = { onSelectRegion(it) },
                    onOpenWorldForge = { showWorldForge = true },
                    onOpenDirectory = { showDirectory = true },
                    onOpenPerfHud = {
                        onRefreshDiagnosticsDbCounts()
                        showPerfHud = true
                    },
                    onOpenFtsSearch = { showFtsSearch = true },
                    chromeCollapsed = atlasChromeCollapsed,
                    onToggleChromeCollapsed = { atlasChromeCollapsed = it },
                    onExportWorld = {
                        exportPendingJson = WorldAtlasCodec.exportWorld(activeWorld)
                        val safeName = activeWorld.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        exportLauncher.launch("dextactics_atlas_${safeName}.json")
                    },
                    migrationSnapshot = migrationSnapshot,
                    onOpenPokemonDossier = onOpenPokemonDossier,
                    onMigrationInspected = onMigrationInspected
                )
            }
            else -> {
                WorldLibraryView(
                    worlds = worlds,
                    onGenerateClick = { showGenerateDialog = true },
                    onImportClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    onOpenWorld = { onSelectWorld(it) },
                    onExportWorld = { w ->
                        exportPendingJson = WorldAtlasCodec.exportWorld(w)
                        val safeName = w.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        exportLauncher.launch("dextactics_atlas_${safeName}.json")
                    },
                    onDeleteWorld = onDeleteWorld
                )
            }
        }

        if (showWorldForge && activeWorld != null) {
            val currentSettings = remember(activeWorld.id, planetMigrationRev) {
                DevicePerfDetector.loadPlanetSettings(context, activeWorld.id)
                    ?: com.example.domain.PlanetarySettings(
                        seed = activeWorld.seed,
                        continentCount = activeWorld.regions.size.coerceIn(2, 6)
                    )
            }
            WorldForgeSheet(
                worldName = activeWorld.name,
                initialSettings = currentSettings,
                onDismiss = { showWorldForge = false },
                onCopyToast = onShowMessage,
                onPreviewApply = { draft ->
                    val oldAtlas = com.example.domain.PlanetAtlasEngine.getOrBuildPlanetaryAtlas(activeWorld, currentSettings)
                    val newAtlas = com.example.domain.PlanetaryWorldEngine.generate(
                        draft.copy(width = oldAtlas.width, height = oldAtlas.height)
                    )
                    val userPins = oldAtlas.regions.mapIndexed { idx, pr ->
                        val worldReg = activeWorld.regions.getOrNull(idx % activeWorld.regions.size.coerceAtLeast(1))
                        com.example.domain.RemapUserPin(
                            id = worldReg?.id ?: "r_${pr.regionId}",
                            title = worldReg?.name ?: pr.name,
                            latDeg = pr.anchorCoord.latDeg,
                            lonDeg = pr.anchorCoord.lonDeg,
                            oldRegionId = pr.regionId
                        )
                    }
                    pendingSettings = draft
                    pendingRemap = com.example.domain.RegenerationRemapEngine.previewRemap(
                        oldMap = oldAtlas.regionIdMap,
                        newMap = newAtlas.regionIdMap,
                        width = oldAtlas.width,
                        height = oldAtlas.height,
                        userPins = userPins
                    )
                    showWorldForge = false
                }
            )
        }

        val remapPreview = pendingRemap
        val remapSettings = pendingSettings
        if (remapPreview != null && remapSettings != null && activeWorld != null) {
            RegenerationRemapSheet(
                preview = remapPreview,
                newSettings = remapSettings,
                onDismiss = { pendingRemap = null; pendingSettings = null },
                onConfirmApply = {
                    DevicePerfDetector.savePlanetSettings(context, activeWorld.id, remapSettings)
                    DevicePerfDetector.markWorldPlanetMigrated(context, activeWorld.id)
                    planetMigrationRev++
                    pendingRemap = null
                    pendingSettings = null
                    onShowMessage("Applied ${remapSettings.shareCode()} safely!")
                }
            )
        }

        if (showDirectory && activeWorld != null) {
            RegionDirectorySheet(
                world = activeWorld,
                reducedMotion = reducedMotion,
                onToggleReducedMotion = { enabled ->
                    reducedMotion = enabled
                    DevicePerfDetector.saveReducedMotion(context, enabled)
                },
                onEnterRegion = { regId ->
                    showDirectory = false
                    onSelectRegion(regId)
                },
                onDismiss = { showDirectory = false }
            )
        }

        if (showMiniHud && !showPerfHud) {
            PerfMiniHudChip(
                onOpenFullHud = {
                    onRefreshDiagnosticsDbCounts()
                    showPerfHud = true
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 64.dp, end = 8.dp)
            )
        }

        if (showPerfHud) {
            PerfDiagnosticsSheet(
                perfProfile = perfProfile,
                globeResolutionOverride = globeResOverride,
                benchmarkRunning = stressBenchRunning,
                showMiniHud = showMiniHud,
                onToggleMiniHud = { showMiniHud = it },
                onSelectResolution = { px ->
                    globeResOverride = px
                    DevicePerfDetector.saveGlobeResolutionOverride(context, px)
                },
                onRunBenchmark = {
                    stressBenchRunning = true
                    stressBenchId++
                },
                onDismiss = { showPerfHud = false },
                dbCounts = diagnosticsDbCounts
            )
        }

        if (showFtsSearch) {
            GlobalFtsSearchSheet(
                onSearch = onGlobalFtsSearch,
                onSelectResult = { hit ->
                    showFtsSearch = false
                    val parts = hit.docKey.split(':')
                    when (parts.firstOrNull()) {
                        "pokemon" -> parts.getOrNull(1)?.toIntOrNull()?.let { onOpenPokemonDossier(it) }
                        "region" -> {
                            parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { onSelectWorld(it) }
                            parts.getOrNull(2)?.takeIf { it.isNotBlank() }?.let { onSelectRegion(it) }
                        }
                        "pin" -> {
                            parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { onSelectWorld(it) }
                            parts.getOrNull(2)?.takeIf { it.isNotBlank() }?.let { onSelectRegion(it) }
                        }
                        else -> onShowMessage("Matched ${hit.title}")
                    }
                },
                onDismiss = { showFtsSearch = false }
            )
        }

        if (isGenerating) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(3.dp), color = TacticalSurface) {
                    Row(modifier = Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(color = ScannerCyan, modifier = Modifier.size(28.dp))
                        Column {
                            Text("Forging World Atlas…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = IceWhite)
                            Text("Sculpting smooth coasts, LOD tiles, gyms & weather", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                    }
                }
            }
        }
        }
    }

    if (showGenerateDialog) {
        GenerateWorldDialog(
            onDismiss = { showGenerateDialog = false },
            onGenerate = { cfg ->
                showGenerateDialog = false
                onGenerateWorld(cfg)
            }
        )
    }

    if (showBagDrawer) {
        com.example.ui.components.BagInventoryDrawer(
            wallet = sessionWallet,
            savedTeams = teams,
            canThrowBall = false,
            onUseMedicineOnTeam = onUseBagMedicineOnTeam,
            onUseFieldItem = { itemName ->
                if (onConsumeFieldItem(itemName)) {
                    onShowMessage("Used $itemName!")
                } else {
                    onShowMessage("No $itemName left in Bag.")
                }
            },
            onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
            onGrantDollars = onGrantDollars,
            onDismiss = { showBagDrawer = false }
        )
    }
}

// WorldLibraryView, WorldAtlasOverview, resolveFlatRegionCenters, and OverviewLinksOverlay live in AtlasOverviewSection.kt

@Composable
private fun RegionMapExplorer(
    world: TtrpgWorld,
    region: TtrpgRegion,
    clock: WorldClockState,
    gmView: Boolean,
    darkTheme: Boolean,
    shinyMode: Boolean,
    perfMode: PerfMode,
    artStyle: AtlasArtStyle = AtlasArtStyle.PIXEL_DS,
    perfProfile: ResolvedPerfProfile,
    reducedMotion: Boolean = false,
    apiLevel: Int,
    allPokemon: List<PokemonSummary>,
    onUpdatePerfMode: (PerfMode) -> Unit,
    onUpdateArtStyle: (AtlasArtStyle) -> Unit = {},
    onUpdateClock: (WorldClockState) -> Unit,
    onToggleGmView: () -> Unit,
    onBackToAtlas: () -> Unit,
    onUpsertPin: (TtrpgPin) -> Unit,
    onDeletePin: (String) -> Unit,
    onOpenPokemonDossier: (Int) -> Unit,
    onSendEncounterToArena: (Int, Int, RegionWeather) -> Unit,
    onUpdateExploration: (ByteArray, Int, Int) -> Unit,
    onUpdateWorldNotes: (String) -> Unit,
    onChallengeLeader: (String, List<LeaderPokemonSlot>, RegionWeather) -> Unit,
    onSyncWeatherToArena: (RegionWeather) -> Unit,
    onShowMessage: (String) -> Unit,
    onSendEncounterPackToArena: (List<Int>, Int, String) -> Unit = { ids, lv, _ -> ids.firstOrNull()?.let { onSendEncounterToArena(it, lv, RegionWeather.CLEAR) } },
    onAddExpeditionLog: (com.example.domain.ExpeditionLogEntry) -> Unit = {},
    onOpenCaptureCalculator: () -> Unit = {},
    onChallengeLeaderWithBadge: (String, List<LeaderPokemonSlot>, RegionWeather, com.example.domain.PendingGymBadge?) -> Unit = { t, r, w, _ -> onChallengeLeader(t, r, w) },
    pendingHabitatFocus: com.example.domain.PendingHabitatFocus? = null,
    onConsumeHabitatFocus: () -> Unit = {},
    chronicleEntries: List<com.example.domain.WorldChronicleEntry> = emptyList(),
    factions: List<com.example.domain.FactionStateModel> = emptyList(),
    dungeonProgressList: List<com.example.domain.DungeonProgressModel> = emptyList(),
    painterOverride: com.example.domain.RegionPainterOverrideModel? = null,
    onLogChronicle: (com.example.domain.ChronicleEventKind, String, String) -> Unit = { _, _, _ -> },
    onDeleteChronicleEntry: (Long) -> Unit = {},
    onSaveFactions: (List<com.example.domain.FactionStateModel>) -> Unit = {},
    onUpdateFaction: (com.example.domain.FactionStateModel) -> Unit = {},
    onSaveDungeonProgress: (com.example.domain.DungeonProgressModel) -> Unit = {},
    onSavePainterOverride: (com.example.domain.RegionPainterOverrideModel) -> Unit = {},
    onResetPainterOverride: () -> Unit = {},
    wallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    teams: List<com.example.domain.TeamWithMembers> = emptyList(),
    onHealPartyFromTown: (Long?, String) -> Unit = { _, _ -> },
    onPurchaseMartItem: (String, Int) -> Boolean = { _, _ -> false },
    onSailToRegion: (String) -> Unit = {},
    onChallengeTownGym: (String, List<LeaderPokemonSlot>, RegionWeather, com.example.domain.PendingGymBadge?, Int) -> Unit = { t, r, w, b, _ -> onChallengeLeaderWithBadge(t, r, w, b) },
    onChallengeDungeonBoss: (String, List<LeaderPokemonSlot>, RegionWeather, Int) -> Unit = { t, r, w, _ -> onChallengeLeader(t, r, w) },
    onUseBagMedicineOnTeam: (itemKey: String, teamId: Long, memberId: Long) -> String = { _, _, _ -> "Bag unavailable." },
    onConsumeFieldItem: (String) -> Boolean = { false },
    onRerollWorldNames: () -> Unit = {},
    onRebuildWorldEcology: () -> Unit = {},
    onResetGroupNames: () -> Unit = {},
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null,
    onThrowWildBall: ((com.example.domain.RolledEncounter, com.example.domain.PokeBallType, String, String, Boolean, Boolean, (com.example.domain.WildCatchOutcome) -> Unit) -> Unit)? = null,
    ambientAudioEnabled: Boolean = false,
    onToggleAmbientAudio: () -> Unit = {},
    audioSettings: com.example.domain.AudioMixerSettings? = null,
    onUpdateAudio: (((com.example.domain.AudioMixerSettings) -> com.example.domain.AudioMixerSettings) -> Unit)? = null,
    campaignDifficulty: com.example.domain.CampaignDifficulty = com.example.domain.CampaignDifficulty.STANDARD,
    defeatedTrainerIds: Set<String> = emptySet(),
    onMarkTrainerDefeated: (String) -> Unit = {},
    rivalArcStage: Int = 0,
    sfxEnabled: Boolean = true,
    chromeCollapsed: Boolean = false,
    onToggleChromeCollapsed: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val streamScope = rememberCoroutineScope()
    val regionPins = remember(world.pins, region.id) {
        world.pins.filter { it.regionId == region.id }
    }
    var activeLayer by remember(region.id) { mutableStateOf(AtlasMapLayer.SURFACE) }
    var scale by remember(region.id) { mutableFloatStateOf(1f) }
    var pan by remember(region.id) { mutableStateOf(Offset.Zero) }
    val activeLod = remember(scale) { MapLod.forScale(scale) }

    // Lazily derived vertical layers & symmetrical portals (zero DB overhead!)
    val surfacePortals = remember(region.id, region.seed, regionPins.size) {
        MultiLayerMapEngine.buildSurfacePortals(region, regionPins)
    }
    val skyLayer = remember(region.id, region.seed, regionPins.size, activeLayer == AtlasMapLayer.SKY) {
        if (activeLayer == AtlasMapLayer.SKY) MultiLayerMapEngine.buildLayer(region, regionPins, AtlasMapLayer.SKY) else null
    }
    val underLayer = remember(region.id, region.seed, regionPins.size, activeLayer == AtlasMapLayer.UNDERGROUND) {
        if (activeLayer == AtlasMapLayer.UNDERGROUND) MultiLayerMapEngine.buildLayer(region, regionPins, AtlasMapLayer.UNDERGROUND) else null
    }
    val activeDerivedLayer = when (activeLayer) {
        AtlasMapLayer.SKY -> skyLayer
        AtlasMapLayer.UNDERGROUND -> underLayer
        AtlasMapLayer.SURFACE -> null
    }
    val activePortals: List<LayerPortal> = when (activeLayer) {
        AtlasMapLayer.SURFACE -> surfacePortals
        AtlasMapLayer.SKY -> skyLayer?.portals.orEmpty()
        AtlasMapLayer.UNDERGROUND -> underLayer?.portals.orEmpty()
    }

    // Apply chunk cache byte budget whenever performance profile changes
    LaunchedEffect(perfProfile) {
        ChunkedAtlasRenderer.applyBudget(perfProfile)
    }

    // Multi-team persistent Atlas tokens (declared above chunk loading so live token coords are always available!)
    val teamIds = remember(teams) { teams.map { it.id } }
    val teamNamesById = remember(teams) { teams.associate { it.id to it.name } }
    var teamTokens by remember(region.id, teamIds) {
        val stored = AtlasTokensStore.loadTokens(context, region.id)
        val synced = AtlasTeamTokenCodec.syncWithTeams(
            existing = stored,
            teamIds = teamIds,
            defaultX = region.partyX,
            defaultY = region.partyY,
            mapWidth = region.width,
            mapHeight = region.height
        )
        mutableStateOf(synced)
    }
    var selectedTeamId by remember(region.id, teamIds) {
        val storedSel = AtlasTokensStore.loadSelectedTeamId(context, region.id)
        val valid = teamTokens.firstOrNull { it.teamId == storedSel }?.teamId
            ?: teamTokens.firstOrNull()?.teamId
            ?: AtlasTeamTokenCodec.FALLBACK_PARTY_ID
        mutableLongStateOf(valid)
    }
    val selectedTeamToken = remember(teamTokens, selectedTeamId) {
        teamTokens.firstOrNull { it.teamId == selectedTeamId } ?: teamTokens.firstOrNull()
    }
    LaunchedEffect(region.id, teamIds) {
        val stored = AtlasTokensStore.loadTokens(context, region.id)
        if (stored != teamTokens) {
            AtlasTokensStore.saveTokens(context, region.id, teamTokens)
        }
    }

    // Dirty-rect pooled Fog of War surface scaled to performance profile
    var localFog by remember(region.id, region.fogOfWar.size) { mutableStateOf(region.fogOfWar) }
    var manualControlEnabled by remember { mutableStateOf(true) }
    var freeRoamFly by remember { mutableStateOf(false) }
    var partyX by remember(region.id) {
        mutableIntStateOf(
            (selectedTeamToken?.tileX ?: region.partyX).coerceIn(0, (region.width - 1).coerceAtLeast(0))
        )
    }
    var partyY by remember(region.id) {
        mutableIntStateOf(
            (selectedTeamToken?.tileY ?: region.partyY).coerceIn(0, (region.height - 1).coerceAtLeast(0))
        )
    }
    // Keep partyX/partyY aligned if selectedTeamId falls back after a team is deleted
    LaunchedEffect(region.id, selectedTeamToken?.teamId) {
        val tok = selectedTeamToken ?: return@LaunchedEffect
        partyX = tok.tileX.coerceIn(0, (region.width - 1).coerceAtLeast(0))
        partyY = tok.tileY.coerceIn(0, (region.height - 1).coerceAtLeast(0))
    }
    var fogRevision by remember(region.id) { mutableIntStateOf(0) }
    val workingRegion = remember(region, localFog, partyX, partyY) {
        region.copy(fogOfWar = localFog, partyX = partyX, partyY = partyY)
    }
    val pooledFog = remember(region.id, region.width, region.height, perfProfile.fogCellPx) {
        PooledFogSurface(region.width, region.height, cellPx = perfProfile.fogCellPx)
    }
    DisposableEffect(pooledFog) {
        onDispose { pooledFog.dispose() }
    }
    LaunchedEffect(region.id, gmView, darkTheme, perfProfile.fogCellPx, pooledFog) {
        if (!pooledFog.isDisposed) {
            pooledFog.syncFull(workingRegion, gmView, darkTheme)
            fogRevision++
        }
    }
    val exploredPct = remember(region.id, fogRevision) {
        FogMask.exploredPercent(localFog, region.width * region.height)
    }

    // Always-present opaque RGB_565 full-region base bitmap so NO box ever cuts off at any zoom
    var fallbackBitmap by remember(region.id, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    var miniMapBitmap by remember(region.id, activeLayer, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(region.id, region.seed, activeLayer, activeDerivedLayer, darkTheme) {
        if (activeLayer == AtlasMapLayer.SURFACE) {
            val base = RegionBitmapRenderer.renderOpaqueBaseCached(region, darkTheme)
            fallbackBitmap = base
            miniMapBitmap = RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
        } else {
            miniMapBitmap = ChunkedAtlasRenderer.renderLayerMiniMap(region, activeDerivedLayer, activeLayer, darkTheme)
        }
    }

    // Non-cancelling priority chunk streaming scheduler (panning/zooming never aborts in-flight chunks!)
    var chunkRevision by remember(region.id) { mutableIntStateOf(0) }
    var visibleChunkCoords by remember(region.id) { mutableStateOf<List<ChunkCoord>>(emptyList()) }
    val inFlightChunkKeys = remember(region.id, region.seed, activeLayer, darkTheme) { HashSet<String>() }
    val liveActorPhase = remember(region.id) { mutableFloatStateOf(0f) }
    // Key activeSeason on region.id / world.id so manual cycling is not overwritten on day ticks
    var activeSeason by remember(region.id, world.id) {
        mutableStateOf(com.example.domain.WorldSeason.forDay(clock.dayCount))
    }

    // Live 2-frame animated shoreline foam, sparkles, waterfalls, smoke & wind sway
    val foamEnabled = artStyle == AtlasArtStyle.PIXEL_DS &&
        perfProfile.enableFoamFrames &&
        perfProfile.enableLiveLoop &&
        perfProfile.effectiveTierName != "Ultra Perf" &&
        !reducedMotion
    var foamFrame by remember(region.id) { mutableIntStateOf(0) }
    LaunchedEffect(foamEnabled) {
        if (!foamEnabled) {
            foamFrame = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1_150L)
            foamFrame = foamFrame xor 1
        }
    }
    val activeFoamForLoad = if (foamEnabled) foamFrame else 0

    val regionPinSig = remember(regionPins) {
        regionPins.fold(regionPins.size) { acc, p -> (acc * 31) xor (p.tileX * 73 + p.tileY * 131 + p.category.ordinal) }
    }
    LaunchedEffect(
        region.id, region.seed, activeLayer, activeDerivedLayer, activeLod, darkTheme,
        perfProfile, visibleChunkCoords, regionPins.size, regionPinSig, artStyle,
        activeSeason, clock.timeOfDay, activeFoamForLoad
    ) {
        if (visibleChunkCoords.isEmpty()) return@LaunchedEffect
        val rgb565 = perfProfile.useRgb565Chunks
        for (cc in visibleChunkCoords) {
            val key = ChunkedAtlasRenderer.keyFor(
                region = region, layer = activeLayer, coord = cc, lod = activeLod,
                pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                foamFrame = activeFoamForLoad, allowNightWindowGlow = perfProfile.allowNightWindowGlow,
                pinSignature = regionPinSig
            )
            if (ChunkedAtlasRenderer.getIfCached(key) != null || !inFlightChunkKeys.add(key)) continue
            val dlSnapshot = activeDerivedLayer
            val layerSnapshot = activeLayer
            val lodSnapshot = activeLod
            val darkSnapshot = darkTheme
            val profileSnapshot = perfProfile
            val pinsSnapshot = regionPins
            val styleSnapshot = artStyle
            val seasonSnapshot = activeSeason
            val todSnapshot = clock.timeOfDay
            val foamSnapshot = activeFoamForLoad
            streamScope.launch {
                try {
                    ChunkedAtlasRenderer.renderChunkCached(
                        region = region,
                        derivedLayer = dlSnapshot,
                        pins = pinsSnapshot,
                        layer = layerSnapshot,
                        coord = cc,
                        lod = lodSnapshot,
                        darkTheme = darkSnapshot,
                        profile = profileSnapshot,
                        artStyle = styleSnapshot,
                        season = seasonSnapshot,
                        timeOfDay = todSnapshot,
                        foamFrame = foamSnapshot
                    )
                    chunkRevision++
                } finally {
                    inFlightChunkKeys.remove(key)
                }
            }
        }
    }

    // Painter state hoisted above ecologyMap so terrain edits rebuild habitat zones accurately
    var showPainter by remember(region.id) { mutableStateOf(false) }
    var paintTool by remember(region.id) { mutableStateOf(com.example.domain.MapPaintTool.RAISE_LAND) }
    var paintShape by remember(region.id) { mutableStateOf(com.example.domain.MapPaintShape.BRUSH) }
    var paintLineStart by remember(region.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var paintReticleTile by remember(region.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var paintBiome by remember(region.id) { mutableStateOf(TtrpgBiome.GRASSLAND) }
    var paintRadius by remember(region.id) { mutableIntStateOf(1) }
    var paintRevision by remember(region.id) { mutableIntStateOf(painterOverride?.revision ?: 0) }
    val painterSession = remember(region.id) {
        com.example.domain.MapPainterSession(region.width, region.height)
    }

    // Dynamic living world weather
    val effectiveWeather = remember(region.id, clock.hour, clock.dayCount, clock.lockedWeather) {
        WorldSimulationEngine.weatherForRegion(region, clock.hour, clock.dayCount, clock.lockedWeather)
    }
    val ambientProfile = remember(
        region.id,
        partyX,
        partyY,
        clock.timeOfDay,
        effectiveWeather,
        activeLayer
    ) {
        com.example.domain.AmbientAudioSynth.resolveProfile(
            biome = workingRegion.biomeAt(partyX, partyY),
            isNight = clock.timeOfDay == com.example.domain.TimeOfDay.NIGHT,
            isRaining = effectiveWeather == RegionWeather.RAIN || effectiveWeather == RegionWeather.STORM,
            isUnderground = activeLayer == AtlasMapLayer.UNDERGROUND
        )
    }
    com.example.ui.components.BindAmbientAudioLifecycle(
        enabled = ambientAudioEnabled,
        profile = ambientProfile,
        volume = audioSettings?.ambientVolume ?: 0.28f
    )

    // Connected Biome Habitat Zones (invalidated cleanly by paintRevision, activeSeason & pin edits)
    val ecologyMap = remember(region.id, region.seed, allPokemon.size, world.allowedGenerations, paintRevision, activeSeason, regionPins.size) {
        HabitatZoneEngine.getOrBuild(
            region = workingRegion,
            allPokemon = allPokemon,
            allowedGens = world.allowedGenerations,
            season = activeSeason,
            regionPins = regionPins
        )
    }

    // Rotating mass outbreaks weighted by connected habitat zones
    val outbreaks = remember(region.id, clock.hour / 6, clock.dayCount, allPokemon.size, world.allowedGenerations, ecologyMap) {
        WorldSimulationEngine.computeOutbreaks(world, region, clock.hour, clock.dayCount, allPokemon, ecologyMap = ecologyMap)
    }
    val outbreakTiles = remember(outbreaks) {
        outbreaks.mapTo(HashSet(outbreaks.size)) { WorldTravelPlanner.packTileKey(it.tileX, it.tileY) }
    }

    // Regional Quests, NPCs & Bounty Board (persisted inside world.gmNotes footer tag)
    var questRefreshNonce by remember(region.id) { mutableIntStateOf(0) }
    var questStatuses by remember(world.id, world.gmNotes) {
        mutableStateOf(RegionalQuestEngine.decodeFromWorldNotes(world.gmNotes))
    }
    val regionQuests = remember(region.id, regionPins.size, allPokemon.size, questStatuses, questRefreshNonce) {
        RegionalQuestEngine.generateQuests(world, region, regionPins, allPokemon, questStatuses, questRefreshNonce)
    }
    val activeQuestCount = remember(regionQuests) { regionQuests.count { it.status == QuestStatus.ACTIVE } }

    // Live Roamer Alert state & overlay toggles
    var showHabitatZones by remember { mutableStateOf(false) }
    var showMigrations by remember(region.id) { mutableStateOf(false) }
    var showFactionBorders by remember(region.id) { mutableStateOf(false) }
    var showWonders by remember(region.id) { mutableStateOf(true) }
    var showWeatherFx by remember { mutableStateOf(true) }
    val regionWonders = remember(workingRegion.id, workingRegion.seed) {
        com.example.domain.NaturalWonderEngine.discoverWonders(workingRegion)
    }
    val activeWorldEvents = remember(world.seed, workingRegion.id, regionPins, activeSeason, clock.dayCount, clock.hour / 3, effectiveWeather) {
        com.example.domain.WorldEventsAndBordersEngine.activeEventsForRegion(
            worldSeed = world.seed,
            region = workingRegion,
            pins = regionPins,
            season = activeSeason,
            dayCount = clock.dayCount,
            clockHour = clock.hour,
            weather = effectiveWeather
        )
    }
    val factionBorders = remember(workingRegion.id, regionPins, factions, clock.dayCount / 2, activeWorldEvents) {
        com.example.domain.WorldEventsAndBordersEngine.computeFactionBorders(
            region = workingRegion,
            pins = regionPins,
            factions = factions,
            dayCount = clock.dayCount,
            activeEvents = activeWorldEvents
        )
    }
    val pantheonAuraPins = remember(regionPins) {
        regionPins.filter {
            (it.category == TtrpgPinCategory.SHRINE || it.category == TtrpgPinCategory.ROAMING) &&
                it.linkedPokemonIds.isNotEmpty()
        }
    }
    var dismissedAlertId by remember(region.id, clock.hour / 3, effectiveWeather) { mutableStateOf<String?>(null) }
    val activeRoamersForAlerts = remember(region.id, regionPins, clock.hour, effectiveWeather, allPokemon.size, world.allowedGenerations, ecologyMap) {
        WorldSimulationEngine.computeRoamers(world, workingRegion, clock.hour, 0f, allPokemon, effectiveWeather, ecologyMap)
    }
    val topRoamerAlert = remember(activeRoamersForAlerts, partyX, partyY, dismissedAlertId, gmView) {
        if (!gmView) null
        else WorldSimulationEngine.computeRoamerAlerts(activeRoamersForAlerts, partyX, partyY)
            .firstOrNull { "${it.roamerId}_${it.reason}" != dismissedAlertId }
    }

    var layerFilter by remember { mutableStateOf(PinLayerFilter.ALL) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showLayerMenu by remember { mutableStateOf(false) }
    var showQuestBoard by remember { mutableStateOf(false) }
    var showPerfDialog by remember { mutableStateOf(false) }
    var toolMode by remember(region.id) { mutableStateOf(AtlasToolMode.INSPECT) }
    var fogRevealMode by remember(region.id) { mutableStateOf(true) }
    var fogBrushRadius by remember(region.id) { mutableIntStateOf(2) }
    var showDirectory by remember(region.id) { mutableStateOf(false) }
    var showClockDialog by remember(region.id) { mutableStateOf(false) }
    var showSpeciesFinder by remember(region.id) { mutableStateOf(false) }
    var finderPokemon by remember(region.id) { mutableStateOf<PokemonSummary?>(null) }
    var pendingConfirmReroll by remember { mutableStateOf(false) }
    var pendingConfirmRebuild by remember { mutableStateOf(false) }
    var pendingDeletePin by remember { mutableStateOf<TtrpgPin?>(null) }
    val finderHit = remember(finderPokemon, region.id, regionPins, ecologyMap, activeRoamersForAlerts) {
        finderPokemon?.let { p ->
            com.example.domain.SpeciesFinderEngine.findInRegion(p.id, regionPins, ecologyMap, activeRoamersForAlerts)
        }
    }

    // Travel & Ruler states
    var activePlan by remember(region.id) { mutableStateOf<TravelPlan?>(null) }
    var planStepIdx by remember(region.id) { mutableIntStateOf(0) }
    var rulerPoints by remember(region.id) { mutableStateOf<List<RulerPoint>>(emptyList()) }
    val rulerSummary = remember(workingRegion, rulerPoints) { RulerMetrics.measure(workingRegion, rulerPoints) }

    // Dialog states (region-scoped so sailing/jumping clears old region modals)
    var inspectedTile by remember(region.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var inspectedLayerTile by remember(region.id) { mutableStateOf<Triple<AtlasMapLayer, Int, Int>?>(null) }
    var pendingFocusTile by remember(region.id) { mutableStateOf<Triple<Int, Int, Float>?>(null) }
    var lastRoll by remember(region.id) { mutableStateOf<RolledEncounter?>(null) }
    var lastWildCatch by remember(region.id) { mutableStateOf<com.example.domain.WildCatchOutcome?>(null) }
    var rollCounter by remember(region.id) { mutableLongStateOf(1L) }
    var dossierPin by remember(region.id) { mutableStateOf<TtrpgPin?>(null) }
    var editingPin by remember(region.id) { mutableStateOf<Pair<TtrpgPin, Boolean>?>(null) }
    var activeDungeon by remember(region.id) { mutableStateOf<GeneratedDungeon?>(null) }
    var activeTownPin by remember(region.id) { mutableStateOf<TtrpgPin?>(null) }
    var showChronicle by remember(region.id) { mutableStateOf(false) }
    var showFieldCraft by remember(region.id) { mutableStateOf(false) }
    var regionOverlays by remember(region.id) {
        mutableStateOf(com.example.data.AtlasOverlayStore.load(context, region.id))
    }
    var showCustomRoutes by remember(region.id) { mutableStateOf(true) }
    var showTerritoryZones by remember(region.id) { mutableStateOf(true) }
    var showBreadcrumbs by remember(region.id) { mutableStateOf(true) }
    var showCampsites by remember(region.id) { mutableStateOf(true) }
    var showFieldNotes by remember(region.id) { mutableStateOf(true) }
    var enablePinClustering by remember(region.id) { mutableStateOf(true) }
    var inspectedActor by remember(region.id) { mutableStateOf<LivingActorInspection?>(null) }

    fun invalidatePaintedChunks(dirtyPacked: Set<Long>, centerTileX: Int? = null, centerTileY: Int? = null) {
        val coords = if (dirtyPacked.isNotEmpty()) {
            dirtyPacked.map { packed ->
                ChunkCoord((packed ushr 32).toInt(), (packed and 0xFFFFFFFFL).toInt())
            }
        } else if (centerTileX != null && centerTileY != null) {
            com.example.domain.MapPainterSession.dirtyChunkCoordsForTile(
                tx = centerTileX,
                ty = centerTileY,
                regionW = region.width,
                regionH = region.height,
                chunkSize = perfProfile.chunkTileCount
            )
        } else emptyList()
        if (coords.isNotEmpty()) {
            ChunkedAtlasRenderer.invalidateChunkCoords(region.id, coords, includeNeighbors = true)
        } else {
            ChunkedAtlasRenderer.invalidateRegion(region.id)
        }
        RegionBitmapRenderer.invalidateRegion(region.id)
        chunkRevision++
        if (activeLayer == AtlasMapLayer.SURFACE) {
            streamScope.launch {
                fallbackBitmap = RegionBitmapRenderer.renderOpaqueBaseCached(region, darkTheme)
                miniMapBitmap = RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
            }
        }
    }

    LaunchedEffect(painterOverride?.regionId, painterOverride?.revision) {
        if (painterOverride != null) {
            if (com.example.domain.MapPainterSession.applyOverride(region, painterOverride)) {
                paintRevision = painterOverride.revision
                ChunkedAtlasRenderer.invalidateRegion(region.id)
                RegionBitmapRenderer.invalidateRegion(region.id)
                chunkRevision++
                if (activeLayer == AtlasMapLayer.SURFACE) {
                    fallbackBitmap = RegionBitmapRenderer.renderOpaqueBaseCached(region, darkTheme)
                    miniMapBitmap = RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
                }
            }
        }
    }

    val nearbyPortal = remember(activePortals, partyX, partyY) {
        activePortals.firstOrNull { kotlin.math.abs(it.tileX - partyX) <= 2 && kotlin.math.abs(it.tileY - partyY) <= 2 }
    }

    LaunchedEffect(gmView) {
        if (!gmView && toolMode == AtlasToolMode.FOG) toolMode = AtlasToolMode.INSPECT
    }

    val starterPin = remember(regionPins) { regionPins.firstOrNull { it.category == TtrpgPinCategory.TOWN } }
    val visiblePins = remember(regionPins, gmView, layerFilter) {
        regionPins
            .filter { gmView || it.discovered }
            .filter { pin ->
                when (layerFilter) {
                    PinLayerFilter.ALL -> true
                    PinLayerFilter.TOWNS -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP)
                    PinLayerFilter.GYMS -> pin.category in setOf(TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE)
                    PinLayerFilter.DUNGEONS -> pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.DANGER)
                    PinLayerFilter.ROUTES -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.LEAGUE)
                    PinLayerFilter.SECRETS -> pin.category in setOf(TtrpgPinCategory.SHRINE, TtrpgPinCategory.ROAMING)
                    PinLayerFilter.NOTES -> pin.category in setOf(TtrpgPinCategory.GM_NOTE, TtrpgPinCategory.QUEST)
                }
            }
    }
    val showRoutes = activeLayer == AtlasMapLayer.SURFACE && (layerFilter == PinLayerFilter.ALL || layerFilter == PinLayerFilter.ROUTES)

    fun commitExplorationDirty(nextFog: ByteArray, nextPx: Int, nextPy: Int, minX: Int, minY: Int, maxX: Int, maxY: Int) {
        localFog = nextFog
        partyX = nextPx
        partyY = nextPy
        val updated = region.copy(fogOfWar = nextFog, partyX = nextPx, partyY = nextPy)
        if (!pooledFog.isDisposed) {
            if (pooledFog.needsFullSync(gmView, darkTheme)) {
                pooledFog.syncFull(updated, gmView, darkTheme)
            } else {
                pooledFog.repaintDirty(updated, minX, minY, maxX, maxY)
            }
        }
        fogRevision++
        onUpdateExploration(nextFog, nextPx, nextPy)
    }

    fun movePartyAndReveal(tx: Int, ty: Int, revealRadius: Int = 3) {
        val nextFog = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, revealRadius, reveal = true)
        commitExplorationDirty(
            nextFog, tx, ty,
            tx - revealRadius - 1, ty - revealRadius - 1,
            tx + revealRadius + 1, ty + revealRadius + 1
        )
    }

    fun updateSelectedTokenPosition(tx: Int, ty: Int) {
        val safeX = tx.coerceIn(0, (region.width - 1).coerceAtLeast(0))
        val safeY = ty.coerceIn(0, (region.height - 1).coerceAtLeast(0))
        val nextTokens = teamTokens.map { tok ->
            if (tok.teamId == selectedTeamId) tok.copy(tileX = safeX, tileY = safeY) else tok
        }
        teamTokens = nextTokens
        AtlasTokensStore.saveTokens(context, region.id, nextTokens)
        val nextOverlays = regionOverlays.withBreadcrumb(selectedTeamId, safeX, safeY)
        if (nextOverlays !== regionOverlays) {
            regionOverlays = nextOverlays
            com.example.data.AtlasOverlayStore.save(context, region.id, nextOverlays)
        }
    }

    fun moveSelectedToken(tx: Int, ty: Int, revealRadius: Int = 3) {
        updateSelectedTokenPosition(tx, ty)
        movePartyAndReveal(tx, ty, revealRadius)
    }

    fun selectTeamToken(token: AtlasTeamToken, focusCamera: Boolean) {
        selectedTeamId = token.teamId
        AtlasTokensStore.saveSelectedTeamId(context, region.id, token.teamId)
        partyX = token.tileX
        partyY = token.tileY
        activePlan = null
        planStepIdx = 0
        if (focusCamera) {
            pendingFocusTile = Triple(token.tileX, token.tileY, 2.2f)
        }
    }

    fun cycleSelectedTokenSymbol() {
        val cur = teamTokens.firstOrNull { it.teamId == selectedTeamId } ?: return
        val nextSym = cur.symbol.next()
        val nextTokens = teamTokens.map { tok ->
            if (tok.teamId == selectedTeamId) tok.copy(symbol = nextSym) else tok
        }
        teamTokens = nextTokens
        AtlasTokensStore.saveTokens(context, region.id, nextTokens)
        val label = teamNamesById[cur.teamId] ?: "PARTY"
        onShowMessage("$label symbol: ${nextSym.displayName} ${nextSym.glyph}")
    }

    fun cycleSelectedTokenColor() {
        val cur = teamTokens.firstOrNull { it.teamId == selectedTeamId } ?: return
        val palette = AtlasTeamTokenCodec.PALETTE_ARGB
        val curIdx = palette.indexOf(cur.colorArgb).let { if (it < 0) 0 else it }
        val nextColor = palette[(curIdx + 1) % palette.size]
        val nextTokens = teamTokens.map { tok ->
            if (tok.teamId == selectedTeamId) tok.copy(colorArgb = nextColor) else tok
        }
        teamTokens = nextTokens
        AtlasTokensStore.saveTokens(context, region.id, nextTokens)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified Slim Command Bar (collapsible for full-map breathing room)
        AnimatedVisibility(visible = !chromeCollapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TacticalSurface)
                    .padding(horizontal = 4.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackToAtlas) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to atlas", tint = IceWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        region.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "$exploredPct% · ${effectiveWeather.shortCode} · ${perfProfile.effectiveTierName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = IbmPlexMonoFontFamily,
                        color = if (gmView) TacticalAmber else TacticalEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Compact Layer Switcher Chip (Surface / Sky / Underground)
                Box {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = when (activeLayer) {
                            AtlasMapLayer.SKY -> ScannerCyan.copy(alpha = 0.16f)
                            AtlasMapLayer.UNDERGROUND -> TacticalAmber.copy(alpha = 0.16f)
                            AtlasMapLayer.SURFACE -> TacticalPanel
                        },
                        border = BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { showLayerMenu = true }
                            .testTag("atlas_layer_switcher")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = "Switch map layer",
                                tint = when (activeLayer) {
                                    AtlasMapLayer.SKY -> ScannerCyan
                                    AtlasMapLayer.UNDERGROUND -> TacticalAmber
                                    AtlasMapLayer.SURFACE -> IceWhite
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                activeLayer.code,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite
                            )
                        }
                    }
                    DropdownMenu(expanded = showLayerMenu, onDismissRequest = { showLayerMenu = false }) {
                        AtlasMapLayer.entries.forEach { lyr ->
                            DropdownMenuItem(
                                text = { Text(lyr.label, fontFamily = IbmPlexMonoFontFamily, fontWeight = if (activeLayer == lyr) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    activeLayer = lyr
                                    showLayerMenu = false
                                    inspectedTile = null
                                    inspectedLayerTile = null
                                }
                            )
                        }
                    }
                }
                // Compact Clock/Weather trigger
                IconButton(onClick = { showClockDialog = true }, modifier = Modifier.testTag("atlas_clock_compact_btn")) {
                    Icon(weatherIcon(effectiveWeather), contentDescription = "Clock & Weather (${clock.formattedClock})", tint = ScannerCyan)
                }
                // Quest & Bounty Board trigger with active badge
                Box {
                    IconButton(onClick = { showQuestBoard = true }, modifier = Modifier.testTag("atlas_quest_board_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = "Quest & Bounty Board", tint = if (activeQuestCount > 0) TacticalAmber else IceWhite)
                    }
                    if (activeQuestCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = SensorCrimson,
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)
                        ) {
                            Text(
                                "$activeQuestCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontFamily = IbmPlexMonoFontFamily,
                                color = DarkInk,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                // One-tap Full-Map Collapse toggle
                IconButton(
                    onClick = { onToggleChromeCollapsed(true) },
                    modifier = Modifier.testTag("atlas_region_collapse_chrome_btn")
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Collapse UI for full map", tint = SlateMuted)
                }
                // Slim Categorized Overflow Menu
                Box {
                    IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("atlas_overflow_menu_btn")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More map options", tint = SlateMuted)
                    }
                    DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Layers & Display", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = ScannerCyan) },
                            onClick = { showOverflowMenu = false; showLayersSheet = true },
                            modifier = Modifier.testTag("atlas_menu_layers_display")
                        )
                        DropdownMenuItem(
                            text = { Text("Search Directory", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showDirectory = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Species Finder", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ScannerCyan) },
                            onClick = { showOverflowMenu = false; showSpeciesFinder = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Town Map", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = ScannerCyan) },
                            onClick = {
                                showOverflowMenu = false
                                val nearestTown = regionPins
                                    .filter {
                                        it.category == TtrpgPinCategory.TOWN ||
                                            it.category == TtrpgPinCategory.CITY ||
                                            it.category == TtrpgPinCategory.PORT
                                    }
                                    .minByOrNull { pin ->
                                        val dx = pin.tileX - partyX
                                        val dy = pin.tileY - partyY
                                        dx * dx + dy * dy
                                    }
                                if (nearestTown != null) {
                                    activeTownPin = nearestTown
                                } else {
                                    onShowMessage("No towns or cities in this region yet.")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Field Craft & Routes", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, tint = TacticalEmerald) },
                            onClick = { showOverflowMenu = false; showFieldCraft = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Journal & Groups", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, tint = TacticalAmber) },
                            onClick = { showOverflowMenu = false; showChronicle = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Crisp PNG Map", fontFamily = IbmPlexMonoFontFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null, tint = TacticalEmerald) },
                            onClick = {
                                showOverflowMenu = false
                                streamScope.launch(Dispatchers.Default) {
                                    val res = com.example.ui.map.AtlasPngExporter.saveRegionPng(
                                        context = context,
                                        region = workingRegion,
                                        pins = regionPins,
                                        season = activeSeason,
                                        timeOfDay = clock.timeOfDay,
                                        darkTheme = darkTheme
                                    )
                                    withContext(Dispatchers.Main) {
                                        res.onSuccess { uri ->
                                            onShowMessage("Saved PNG map to Pictures/DexTactics!")
                                            runCatching {
                                                com.example.ui.map.AtlasPngExporter.launchShareSheet(context, uri, "${region.name} Atlas")
                                            }
                                        }.onFailure { err ->
                                            onShowMessage("PNG export failed: ${err.message}")
                                        }
                                    }
                                }
                            }
                        )
                        if (gmView) {
                            HorizontalDivider(color = TacticalBorder)
                            if (activeLayer == AtlasMapLayer.SURFACE) {
                                DropdownMenuItem(
                                    text = { Text(if (showPainter) "Close Map Painter" else "GM: Map Painter", fontFamily = IbmPlexMonoFontFamily, color = TacticalAmber) },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TacticalAmber) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showPainter = !showPainter
                                        paintLineStart = null
                                        paintReticleTile = null
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("GM: Reroll Names", fontFamily = IbmPlexMonoFontFamily, color = TacticalAmber) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TacticalAmber) },
                                onClick = { showOverflowMenu = false; pendingConfirmReroll = true }
                            )
                            DropdownMenuItem(
                                text = { Text("GM: Rebuild Ecology & Sets", fontFamily = IbmPlexMonoFontFamily, color = TacticalAmber) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TacticalAmber) },
                                onClick = { showOverflowMenu = false; pendingConfirmRebuild = true }
                            )
                        }
                    }
                }
            }
        }

        // Docked GM Map Painter Toolbar
        AnimatedVisibility(visible = !chromeCollapsed && showPainter && activeLayer == AtlasMapLayer.SURFACE) {
            AtlasMapPainterBar(
                activeTool = paintTool,
                paintBiome = paintBiome,
                brushRadius = paintRadius,
                canUndo = painterSession.canUndo,
                canRedo = painterSession.canRedo,
                onSelectTool = { paintTool = it; paintLineStart = null },
                onSelectBiome = { paintBiome = it },
                onCycleRadius = { paintRadius = (paintRadius + 1) % 3 },
                onUndo = {
                    paintLineStart = null
                    val dirty = painterSession.undo(region)
                    if (dirty.isNotEmpty()) {
                        if (!region.fogOfWar.contentEquals(localFog)) {
                            commitExplorationDirty(region.fogOfWar.copyOf(), partyX, partyY, 0, 0, region.width - 1, region.height - 1)
                        }
                        invalidatePaintedChunks(dirty)
                        paintRevision++
                    }
                },
                onRedo = {
                    paintLineStart = null
                    val dirty = painterSession.redo(region)
                    if (dirty.isNotEmpty()) {
                        if (!region.fogOfWar.contentEquals(localFog)) {
                            commitExplorationDirty(region.fogOfWar.copyOf(), partyX, partyY, 0, 0, region.width - 1, region.height - 1)
                        }
                        invalidatePaintedChunks(dirty)
                        paintRevision++
                    }
                },
                onSave = {
                    val nextRev = paintRevision + 1
                    onSavePainterOverride(com.example.domain.MapPainterSession.exportOverride(region, nextRev))
                    paintRevision = nextRev
                    onShowMessage("Saved GM map edits (rev $nextRev)!")
                },
                onReset = {
                    onResetPainterOverride()
                    showPainter = false
                    paintLineStart = null
                    paintReticleTile = null
                    ChunkedAtlasRenderer.invalidateRegion(region.id)
                    RegionBitmapRenderer.invalidateRegion(region.id)
                    chunkRevision++
                },
                onClose = { showPainter = false; paintLineStart = null; paintReticleTile = null },
                paintShape = paintShape,
                onSelectShape = { paintShape = it; paintLineStart = null },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // Collapsible Layer Filter Chips (hidden by default for clean canvas!)
        AnimatedVisibility(visible = !chromeCollapsed && showFilterStrip && activeLayer == AtlasMapLayer.SURFACE) {
            Row(
                modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PinLayerFilter.entries.forEach { f ->
                    FilterChip(selected = layerFilter == f, onClick = { layerFilter = f }, label = { Text(f.label) })
                }
            }
        }

        // Contextual banners
        AnimatedVisibility(visible = !chromeCollapsed && toolMode == AtlasToolMode.FOG && gmView) {
            Row(
                modifier = Modifier.fillMaxWidth().background(TacticalPanel).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = fogRevealMode, onClick = { fogRevealMode = true }, label = { Text("Reveal") })
                FilterChip(selected = !fogRevealMode, onClick = { fogRevealMode = false }, label = { Text("Hide") })
                listOf(1 to "S", 2 to "M", 4 to "L").forEach { (r, lbl) ->
                    FilterChip(selected = fogBrushRadius == r, onClick = { fogBrushRadius = r }, label = { Text(lbl) })
                }
                TextButton(onClick = {
                    commitExplorationDirty(FogMask.allRevealed(region.width * region.height), partyX, partyY, 0, 0, region.width - 1, region.height - 1)
                    onShowMessage("Revealed entire region!")
                }) { Text("Reveal All") }
                TextButton(onClick = {
                    val reset = FogMask.paintCircle(FogMask.allHidden(region.width * region.height), region.width, region.height, partyX, partyY, 4, reveal = true)
                    commitExplorationDirty(reset, partyX, partyY, 0, 0, region.width - 1, region.height - 1)
                    onShowMessage("Fog reset around Party")
                }) { Text("Reset") }
            }
        }
        AnimatedVisibility(visible = !chromeCollapsed && toolMode == AtlasToolMode.PIN) {
            Box(modifier = Modifier.fillMaxWidth().background(SensorCrimson.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any tile to drop a custom GM pin.", style = MaterialTheme.typography.labelMedium, color = SensorCrimson, fontWeight = FontWeight.SemiBold)
            }
        }
        AnimatedVisibility(visible = !chromeCollapsed && toolMode == AtlasToolMode.TRAVEL && activePlan == null) {
            Box(modifier = Modifier.fillMaxWidth().background(ScannerCyan.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any destination tile to plan a route from the Party Token.", style = MaterialTheme.typography.labelMedium, color = ScannerCyan, fontWeight = FontWeight.SemiBold)
            }
        }

        // Layered Zero-Jank Map Viewport
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(
                    when (activeLayer) {
                        AtlasMapLayer.SKY -> if (darkTheme) Color(0xFF0C2D57) else Color(0xFF7DD3FC)
                        AtlasMapLayer.UNDERGROUND -> if (darkTheme) Color(0xFF0F172A) else Color(0xFF334155)
                        AtlasMapLayer.SURFACE -> if (darkTheme) Color(0xFF0A1D36) else Color(0xFF15528A)
                    }
                )
        ) {
            val viewW = constraints.maxWidth.toFloat()
            val viewH = constraints.maxHeight.toFloat()
            val aspect = region.width.toFloat() / region.height.toFloat().coerceAtLeast(1f)
            val baseDrawW = min(viewW, viewH * aspect)
            val baseDrawH = baseDrawW / aspect
            val drawW = baseDrawW * scale
            val drawH = baseDrawH * scale
            val imgLeft = (viewW - drawW) / 2f + pan.x
            val imgTop = (viewH - drawH) / 2f + pan.y
            val tileW = drawW / region.width
            val tileH = drawH / region.height

            val focusTile: (Int, Int, Float) -> Unit = { tx, ty, targetScale ->
                val next = AtlasCameraMath.focusTileTransform(
                    tileX = tx,
                    tileY = ty,
                    regionWidth = region.width,
                    regionHeight = region.height,
                    targetScale = targetScale,
                    baseDrawW = baseDrawW,
                    baseDrawH = baseDrawH,
                    viewW = viewW,
                    viewH = viewH
                )
                scale = next.scale
                pan = Offset(next.panX, next.panY)
            }
            val visNormLeft = (-imgLeft / drawW).coerceIn(0f, 1f)
            val visNormTop = (-imgTop / drawH).coerceIn(0f, 1f)
            val visNormRight = ((viewW - imgLeft) / drawW).coerceIn(0f, 1f)
            val visNormBottom = ((viewH - imgTop) / drawH).coerceIn(0f, 1f)
            val neededChunks = remember(region.width, region.height, visNormLeft, visNormTop, visNormRight, visNormBottom, perfProfile.prefetchRing) {
                val raw = ChunkGridMath.visibleChunks(
                    regionWidth = region.width,
                    regionHeight = region.height,
                    chunkTiles = perfProfile.chunkTileCount,
                    normLeft = visNormLeft,
                    normTop = visNormTop,
                    normRight = visNormRight,
                    normBottom = visNormBottom,
                    prefetchRing = perfProfile.prefetchRing
                )
                // Sort center-out so chunks nearest the user's focus appear first
                val centerTileX = ((visNormLeft + visNormRight) * 0.5f) * region.width
                val centerTileY = ((visNormTop + visNormBottom) * 0.5f) * region.height
                val ct = perfProfile.chunkTileCount.toFloat()
                raw.sortedBy { cc ->
                    val dx = (cc.cx + 0.5f) * ct - centerTileX
                    val dy = (cc.cy + 0.5f) * ct - centerTileY
                    dx * dx + dy * dy
                }
            }
            LaunchedEffect(neededChunks) { visibleChunkCoords = neededChunks }

            LaunchedEffect(pendingFocusTile) {
                val (tx, ty, targetZoom) = pendingFocusTile ?: return@LaunchedEffect
                focusTile(tx, ty, targetZoom)
                pendingFocusTile = null
            }

            LaunchedEffect(pendingHabitatFocus?.serial) {
                val focus = pendingHabitatFocus ?: return@LaunchedEffect
                val tx = focus.tileX.coerceIn(0, (region.width - 1).coerceAtLeast(0))
                val ty = focus.tileY.coerceIn(0, (region.height - 1).coerceAtLeast(0))
                focusTile(tx, ty, 2.4f)
                inspectedTile = tx to ty
                onConsumeHabitatFocus()
            }

            // Up-to-date gesture state refs eliminate stale closures & keep pointerInput(region.id) rock-steady
            val latestScale by rememberUpdatedState(scale)
            val latestPan by rememberUpdatedState(pan)
            val latestImgLeft by rememberUpdatedState(imgLeft)
            val latestImgTop by rememberUpdatedState(imgTop)
            val latestTileW by rememberUpdatedState(tileW)
            val latestTileH by rememberUpdatedState(tileH)
            val latestLayer by rememberUpdatedState(activeLayer)
            val latestWeather by rememberUpdatedState(effectiveWeather)
            val latestClockHour by rememberUpdatedState(clock.hour)
            val latestGmView by rememberUpdatedState(gmView)
            val latestTeamTokens by rememberUpdatedState(teamTokens)
            val latestSelectedTeamId by rememberUpdatedState(selectedTeamId)
            val latestTeamNames by rememberUpdatedState(teamNamesById)
            val latestShowPainter by rememberUpdatedState(showPainter)
            val latestPaintTool by rememberUpdatedState(paintTool)
            val latestPaintShape by rememberUpdatedState(paintShape)
            val latestPaintLineStart by rememberUpdatedState(paintLineStart)
            val latestPaintBiome by rememberUpdatedState(paintBiome)
            val latestPaintRadius by rememberUpdatedState(paintRadius)
            val latestLocalFog by rememberUpdatedState(localFog)
            val latestPartyX by rememberUpdatedState(partyX)
            val latestPartyY by rememberUpdatedState(partyY)
            val latestVisiblePins by rememberUpdatedState(visiblePins)
            val latestRegionPins by rememberUpdatedState(regionPins)
            val latestToolMode by rememberUpdatedState(toolMode)
            val latestFogRevealMode by rememberUpdatedState(fogRevealMode)
            val latestFogBrushRadius by rememberUpdatedState(fogBrushRadius)
            val latestOutbreaks by rememberUpdatedState(outbreaks)
            val latestOutbreakTiles by rememberUpdatedState(outbreakTiles)
            val latestRulerPoints by rememberUpdatedState(rulerPoints)
            val latestEcologyMap by rememberUpdatedState(ecologyMap)
            val latestWorkingRegion by rememberUpdatedState(workingRegion)
            val latestWorld by rememberUpdatedState(world)
            val latestAllPokemon by rememberUpdatedState(allPokemon)
            val latestOnShowMessage by rememberUpdatedState(onShowMessage)

            // World/tile-space pin clustering (re-clusters ONLY on pin/zoom bucket change, NEVER on pan!)
            val selectedPinId = dossierPin?.id ?: editingPin?.first?.id
            val clusteringActive = activeLayer == AtlasMapLayer.SURFACE && enablePinClustering && scale < 1.95f && visiblePins.size >= 4
            val clusterScaleBucket = (scale * 4f).toInt().coerceAtLeast(1)
            val tileClusters = remember(clusteringActive, visiblePins, clusterScaleBucket, baseDrawW, region.width, selectedPinId) {
                if (!clusteringActive) emptyList()
                else {
                    val approxTileW = (baseDrawW * (clusterScaleBucket / 4f)) / region.width.coerceAtLeast(1)
                    val cellTiles = (64f / approxTileW.coerceAtLeast(4f)).coerceIn(3f, 20f)
                    com.example.domain.AtlasPinClusterer.clusterInTileSpace(
                        pins = visiblePins,
                        cellTiles = cellTiles,
                        selectedPinId = selectedPinId
                    )
                }
            }
            val hiddenPinIds = remember(tileClusters) {
                if (tileClusters.isEmpty()) emptySet()
                else {
                    val set = HashSet<String>(tileClusters.size * 3)
                    for (c in tileClusters) {
                        for (m in c.members) set.add(m.id)
                    }
                    set
                }
            }
            val projectedClusters = remember(tileClusters, imgLeft, imgTop, tileW, tileH) {
                if (tileClusters.isEmpty()) emptyList()
                else tileClusters.map { c ->
                    c.copy(
                        screenX = imgLeft + (c.centerTileX + 0.5f) * tileW,
                        screenY = imgTop + (c.centerTileY + 0.5f) * tileH
                    )
                }
            }

            // Layer 1 & 2: Opaque Full-Region Base + Seamless Edge-Snapped Chunks + Dirty-Rect Fog
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(region.id, viewW, viewH, baseDrawW, baseDrawH) {
                        detectTransformGestures { centroid, gesturePan, zoomChange, _ ->
                            val next = AtlasCameraMath.applyPinchPan(
                                curScale = latestScale,
                                curPanX = latestPan.x,
                                curPanY = latestPan.y,
                                centroidX = centroid.x,
                                centroidY = centroid.y,
                                gesturePanX = gesturePan.x,
                                gesturePanY = gesturePan.y,
                                zoomChange = zoomChange,
                                baseDrawW = baseDrawW,
                                baseDrawH = baseDrawH,
                                viewW = viewW,
                                viewH = viewH
                            )
                            scale = next.scale
                            pan = Offset(next.panX, next.panY)
                        }
                    }
                    .pointerInput(region.id) {
                        detectTapGestures { tap ->
                            val curLeft = latestImgLeft
                            val curTop = latestImgTop
                            val curTileW = latestTileW
                            val curTileH = latestTileH
                            val curLayer = latestLayer
                            val curHour = latestClockHour
                            val curWeather = latestWeather
                            val curGm = latestGmView
                            val curPx = latestPartyX
                            val curPy = latestPartyY
                            val curRegion = latestWorkingRegion
                            val curWorld = latestWorld
                            val curPokemon = latestAllPokemon
                            val curOutbreaks = latestOutbreaks
                            val curOutbreakTiles = latestOutbreakTiles
                            val curEcology = latestEcologyMap
                            val curVisiblePins = latestVisiblePins
                            val curToolMode = latestToolMode
                            val curFog = latestLocalFog
                            val curMsg = latestOnShowMessage
                            val phase = liveActorPhase.floatValue
                            val tx = ((tap.x - curLeft) / curTileW).toInt()
                            val ty = ((tap.y - curTop) / curTileH).toInt()
                            if (latestShowPainter && curLayer == AtlasMapLayer.SURFACE && region.inBounds(tx, ty)) {
                                val curTool = latestPaintTool
                                val curShape = latestPaintShape
                                val curBiome = latestPaintBiome
                                val curRadius = latestPaintRadius
                                val isFogTool = curTool == com.example.domain.MapPaintTool.FOG_CLEAR ||
                                    curTool == com.example.domain.MapPaintTool.FOG_HIDE
                                if (isFogTool && curFog.size == region.fogOfWar.size) {
                                    curFog.copyInto(region.fogOfWar)
                                }
                                paintReticleTile = tx to ty
                                val dirty = when (curShape) {
                                    com.example.domain.MapPaintShape.BRUSH ->
                                        painterSession.applyStroke(region, tx, ty, curRadius, curTool, curBiome)
                                    com.example.domain.MapPaintShape.FILL ->
                                        painterSession.applyFloodFill(region, tx, ty, curTool, curBiome)
                                    com.example.domain.MapPaintShape.LINE -> {
                                        val start = latestPaintLineStart
                                        if (start == null) {
                                            paintLineStart = tx to ty
                                            curMsg("Line start ($tx,$ty) — tap end tile")
                                            emptySet()
                                        } else {
                                            paintLineStart = null
                                            painterSession.applyLineStroke(region, start.first, start.second, tx, ty, curRadius.coerceAtMost(1), curTool, curBiome)
                                        }
                                    }
                                }
                                if (dirty.isNotEmpty()) {
                                    if (isFogTool || !region.fogOfWar.contentEquals(curFog)) {
                                        commitExplorationDirty(region.fogOfWar.copyOf(), curPx, curPy, 0, 0, region.width - 1, region.height - 1)
                                    }
                                    invalidatePaintedChunks(dirty, tx, ty)
                                    paintRevision++
                                    curMsg("Painted ${curTool.label} (${curShape.label}) at ($tx,$ty)")
                                }
                                return@detectTapGestures
                            }
                            when (curToolMode) {
                                AtlasToolMode.FOG -> {
                                    if (curGm && region.inBounds(tx, ty)) {
                                        val br = latestFogBrushRadius
                                        val next = FogMask.paintCircle(curFog, region.width, region.height, tx, ty, br, latestFogRevealMode)
                                        commitExplorationDirty(
                                            next, curPx, curPy,
                                            tx - br - 1, ty - br - 1,
                                            tx + br + 1, ty + br + 1
                                        )
                                    }
                                }
                                AtlasToolMode.TRAVEL -> {
                                    val hitToken = latestTeamTokens.firstOrNull { tok ->
                                        tok.teamId != latestSelectedTeamId && run {
                                            val mx = curLeft + (tok.tileX + 0.5f) * curTileW
                                            val my = curTop + (tok.tileY + 0.5f) * curTileH
                                            hypot((tap.x - mx).toDouble(), (tap.y - my).toDouble()) <= 46.0
                                        }
                                    }
                                    if (hitToken != null) {
                                        selectTeamToken(hitToken, focusCamera = false)
                                        val tName = latestTeamNames[hitToken.teamId] ?: "PARTY"
                                        curMsg("Selected $tName (${hitToken.symbol.displayName})")
                                        return@detectTapGestures
                                    }
                                    if (region.inBounds(tx, ty)) {
                                        val plan = WorldTravelPlanner.planRoute(
                                            region = curRegion,
                                            startX = curPx,
                                            startY = curPy,
                                            destX = tx,
                                            destY = ty,
                                            weather = curWeather,
                                            outbreakTiles = curOutbreakTiles
                                        )
                                        if (plan != null) {
                                            activePlan = plan
                                            planStepIdx = 0
                                        } else curMsg("No reachable path to that tile.")
                                    }
                                }
                                AtlasToolMode.RULER -> {
                                    if (region.inBounds(tx, ty)) {
                                        rulerPoints = latestRulerPoints + RulerPoint(tx, ty)
                                    }
                                }
                                AtlasToolMode.PIN -> {
                                    if (region.inBounds(tx, ty)) {
                                        toolMode = AtlasToolMode.INSPECT
                                        editingPin = TtrpgPin(
                                            id = "pin_${UUID.randomUUID().toString().take(8)}",
                                            regionId = region.id,
                                            tileX = tx,
                                            tileY = ty,
                                            category = TtrpgPinCategory.GM_NOTE,
                                            title = "New Waypoint",
                                            recommendedLevel = region.minLevel,
                                            discovered = false
                                        ) to true
                                    }
                                }
                                AtlasToolMode.INSPECT -> {
                                    // 0. Check direct tap on another parked team token to switch control
                                    val hitToken = latestTeamTokens.firstOrNull { tok ->
                                        tok.teamId != latestSelectedTeamId && run {
                                            val mx = curLeft + (tok.tileX + 0.5f) * curTileW
                                            val my = curTop + (tok.tileY + 0.5f) * curTileH
                                            hypot((tap.x - mx).toDouble(), (tap.y - my).toDouble()) <= 46.0
                                        }
                                    }
                                    if (hitToken != null) {
                                        selectTeamToken(hitToken, focusCamera = false)
                                        val tName = latestTeamNames[hitToken.teamId] ?: "PARTY"
                                        curMsg("Selected $tName (${hitToken.symbol.displayName})")
                                        return@detectTapGestures
                                    }
                                    // 1. Check outbreak tap (Surface only)
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val hitOb = curOutbreaks.firstOrNull { ob ->
                                            val ox = curLeft + (ob.tileX + 0.5f) * curTileW
                                            val oy = curTop + (ob.tileY + 0.5f) * curTileH
                                            hypot((tap.x - ox).toDouble(), (tap.y - oy).toDouble()) <= 40.0
                                        }
                                        if (hitOb != null && (curGm || curRegion.isExplored(hitOb.tileX, hitOb.tileY))) {
                                            inspectedActor = LivingActorInspection.Outbreak(hitOb)
                                            return@detectTapGestures
                                        }
                                    }
                                    // 2. Check live Roaming Legendary tap using EXACT rendered phase
                                    if (curLayer == AtlasMapLayer.SURFACE && curGm) {
                                        val roamers = WorldSimulationEngine.computeRoamers(curWorld, curRegion, curHour, phase, curPokemon, curWeather, curEcology)
                                        val hitRoamer = roamers.firstOrNull { r ->
                                            val rx = curLeft + r.curX * curTileW
                                            val ry = curTop + r.curY * curTileH
                                            hypot((tap.x - rx).toDouble(), (tap.y - ry).toDouble()) <= 46.0
                                        }
                                        if (hitRoamer != null) {
                                            inspectedActor = LivingActorInspection.Roamer(hitRoamer)
                                            return@detectTapGestures
                                        }
                                    }
                                    // 3. Check POI pin tap
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val hit = curVisiblePins.minByOrNull { pin ->
                                            val px = curLeft + (pin.tileX + 0.5f) * curTileW
                                            val py = curTop + (pin.tileY + 0.5f) * curTileH
                                            hypot((tap.x - px).toDouble(), (tap.y - py).toDouble())
                                        }?.takeIf { pin ->
                                            val px = curLeft + (pin.tileX + 0.5f) * curTileW
                                            val py = curTop + (pin.tileY + 0.5f) * curTileH
                                            hypot((tap.x - px).toDouble(), (tap.y - py).toDouble()) <= 44.0
                                        }
                                        if (hit != null) {
                                            val hasDossier = hit.category in setOf(
                                                TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE,
                                                TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN,
                                                TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP
                                            )
                                            if (hasDossier) dossierPin = hit else editingPin = hit to false
                                            return@detectTapGestures
                                        }
                                    }
                                    // 4. Check live Ferry tap using EXACT rendered phase
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val ferries = WorldSimulationEngine.computeRegionFerries(region, latestRegionPins, curHour, phase)
                                        val hitFerry = ferries.firstOrNull { v ->
                                            val fx = curLeft + v.curX * curTileW
                                            val fy = curTop + v.curY * curTileH
                                            hypot((tap.x - fx).toDouble(), (tap.y - fy).toDouble()) <= 44.0
                                        }
                                        if (hitFerry != null) {
                                            inspectedActor = LivingActorInspection.Ferry(hitFerry)
                                            return@detectTapGestures
                                        }
                                    }
                                    if (curLayer != AtlasMapLayer.SURFACE) {
                                        if (region.inBounds(tx, ty)) {
                                            inspectedLayerTile = Triple(curLayer, tx, ty)
                                        }
                                        return@detectTapGestures
                                    }
                                    if (region.inBounds(tx, ty)) {
                                        lastRoll = null
                                        inspectedTile = tx to ty
                                    }
                                }
                            }
                        }
                    }
            ) {
                val imgFilter = if (artStyle == AtlasArtStyle.PIXEL_DS) FilterQuality.None else FilterQuality.Low
                // Opaque full-region base guarantees ZERO cutoff or blank boxes anywhere on screen
                if (activeLayer == AtlasMapLayer.SURFACE) {
                    fallbackBitmap?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                            dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                            filterQuality = imgFilter
                        )
                    }
                }
                // Edge-snapped chunk blits from byte-budgeted LRU cache (zero 1px seams!)
                if (chunkRevision >= 0) {
                    val rgb565 = perfProfile.useRgb565Chunks
                    val activeFoam = if (foamEnabled) foamFrame else 0
                    for (cc in neededChunks) {
                        val key = ChunkedAtlasRenderer.keyFor(
                            region = region, layer = activeLayer, coord = cc, lod = activeLod,
                            pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                            artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                            foamFrame = activeFoam, allowNightWindowGlow = perfProfile.allowNightWindowGlow,
                            pinSignature = regionPinSig
                        )
                        // Fallback to frame 0 during brief 2-frame foam transitions so no chunk flickers!
                        val chunkImg = ChunkedAtlasRenderer.getIfCached(key)
                            ?: (if (activeFoam == 1) {
                                ChunkedAtlasRenderer.getIfCached(
                                    ChunkedAtlasRenderer.keyFor(
                                        region = region, layer = activeLayer, coord = cc, lod = activeLod,
                                        pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                                        artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                                        foamFrame = 0, allowNightWindowGlow = perfProfile.allowNightWindowGlow,
                                        pinSignature = regionPinSig
                                    )
                                )
                            } else null)
                            ?: continue
                        val b = ChunkGridMath.chunkBounds(cc, region.width, region.height, perfProfile.chunkTileCount)
                        val dstX = (imgLeft + b.startX * tileW).roundToInt()
                        val dstY = (imgTop + b.startY * tileH).roundToInt()
                        val dstRight = (imgLeft + b.endX * tileW).roundToInt()
                        val dstBottom = (imgTop + b.endY * tileH).roundToInt()
                        drawImage(
                            image = chunkImg,
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize((dstRight - dstX).coerceAtLeast(1), (dstBottom - dstY).coerceAtLeast(1)),
                            filterQuality = imgFilter
                        )
                    }
                }
                // Surface Fog of War dirty-rect bitmap
                if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0 && !pooledFog.isDisposed) {
                    drawImage(
                        image = pooledFog.imageBitmap,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                        filterQuality = imgFilter
                    )
                }
            }

            // Layer 3: Allocation-Free Viewport-Culled Animated Overlay
            RegionLiveOverlay(
                world = world,
                region = workingRegion,
                ecologyMap = ecologyMap,
                showHabitatZones = showHabitatZones,
                activeLayer = activeLayer,
                activePortals = activePortals,
                regionPins = regionPins,
                visiblePins = visiblePins,
                outbreaks = if (activeLayer == AtlasMapLayer.SURFACE) outbreaks else emptyList(),
                clock = clock,
                weather = effectiveWeather,
                gmView = gmView,
                showRoutes = showRoutes,
                showAllRouteLabels = layerFilter == PinLayerFilter.ROUTES || scale >= 1.35f,
                scale = scale,
                imgLeft = imgLeft,
                imgTop = imgTop,
                tileW = tileW,
                tileH = tileH,
                partyX = partyX,
                partyY = partyY,
                activePlan = activePlan,
                rulerPoints = rulerPoints,
                perfProfile = perfProfile,
                allPokemon = allPokemon,
                liveActorPhaseOut = liveActorPhase,
                activeSeason = activeSeason,
                finderHit = finderHit,
                artStyle = artStyle,
                teamTokens = teamTokens,
                selectedTeamId = selectedTeamId,
                teamNamesById = teamNamesById,
                hiddenPinIds = hiddenPinIds
            )

            // Layer 3.5: Custom Routes, Territory Zones, Migrations, Breadcrumbs, Campsites, Quick Notes, Reticle & Line Anchor
            if (activeLayer == AtlasMapLayer.SURFACE && (!regionOverlays.isEmpty || (showMigrations && ecologyMap.migrationSegments.isNotEmpty()) || (showPainter && (paintReticleTile != null || paintLineStart != null)))) {
                AtlasOverlayCanvasLayer(
                    overlays = regionOverlays,
                    imgLeft = imgLeft,
                    imgTop = imgTop,
                    tileW = tileW,
                    tileH = tileH,
                    showTerritories = showTerritoryZones,
                    showRoutes = showCustomRoutes,
                    showBreadcrumbs = showBreadcrumbs,
                    showCampsites = showCampsites,
                    showNotes = showFieldNotes,
                    paintReticleTile = if (showPainter) paintReticleTile else null,
                    paintReticleRadius = paintRadius,
                    paintLineStartTile = if (showPainter) paintLineStart else null,
                    migrationSegments = ecologyMap.migrationSegments,
                    showMigrations = showMigrations
                )
            }

            // Layer 3.55: Zero-alloc Weather Particles, Faction Borders, Natural Wonders, Events, Moving Herds & Pantheon Auras
            if (activeLayer == AtlasMapLayer.SURFACE) {
                AtlasLivingFxLayer(
                    imgLeft = imgLeft,
                    imgTop = imgTop,
                    tileW = tileW,
                    tileH = tileH,
                    phaseState = liveActorPhase,
                    weather = effectiveWeather,
                    timeOfDay = clock.timeOfDay,
                    season = activeSeason,
                    wonders = regionWonders,
                    events = activeWorldEvents,
                    factionBorders = factionBorders,
                    corridors = ecologyMap.migrationCorridors,
                    pantheonPins = pantheonAuraPins,
                    showWonders = showWonders,
                    showFactionBorders = showFactionBorders,
                    showWeatherFx = showWeatherFx,
                    ecoLite = perfProfile.effectiveTierName == "Eco Lite",
                    reducedMotion = reducedMotion,
                    weatherParticleCap = if (perfProfile.effectiveTierName == "Ultra Perf" || !showWeatherFx) 0 else perfProfile.weatherParticleCap,
                    pixelSnap = artStyle == AtlasArtStyle.PIXEL_DS
                )
            }

            // Layer 3.58: Viewport-culled roaming wild Pokémon sprites & patrolling route trainers
            if (activeLayer == AtlasMapLayer.SURFACE && scale >= 1.15f && !showPainter) {
                val visibleEntities = remember(
                    region.id,
                    region.seed,
                    regionPins.size,
                    defeatedTrainerIds,
                    campaignDifficulty,
                    (scale * 4f).toInt(),
                    clock.hour
                ) {
                    com.example.domain.AtlasEntityEngine.generateVisibleEntities(
                        regionId = region.id,
                        seed = region.seed,
                        pins = regionPins,
                        defeatedTrainerIds = defeatedTrainerIds,
                        difficulty = campaignDifficulty,
                        zoom = scale,
                        tickBucket = clock.hour.toLong()
                    )
                }
                com.example.ui.components.AtlasEntityOverlay(
                    entities = visibleEntities,
                    onTapWild = { wild ->
                        onShowMessage("Wild ${wild.speciesName} (Lv.${wild.level})${if (wild.isShiny) " ✨ SHINY!" else ""} spotted!")
                        onSendEncounterToArena(wild.speciesId, wild.level, effectiveWeather)
                    },
                    onTapTrainer = { tr ->
                        if (tr.defeated) {
                            onShowMessage("${tr.trainerClass} ${tr.name} already defeated.")
                        } else {
                            val slots = tr.rosterSpeciesIds.mapIndexed { idx, pid ->
                                LeaderPokemonSlot(
                                    pokemonId = pid,
                                    displayName = allPokemon.firstOrNull { it.id == pid }?.displayName ?: "Pokémon #$pid",
                                    level = (tr.scaledLevel - (idx % 2)).coerceIn(1, 100),
                                    role = if (idx == 0) "Lead" else "Bench"
                                )
                            }
                            onMarkTrainerDefeated(tr.trainerId)
                            onChallengeLeader("${tr.trainerClass} ${tr.name}", slots, effectiveWeather)
                        }
                    }
                )
            }

            // Layer 3.6: Keyed Zoom-adaptive Pin Cluster Badges (computed in world/tile space, projected per frame)
            if (projectedClusters.isNotEmpty()) {
                AtlasPinClusterOverlay(
                    clusters = projectedClusters,
                    onClusterClick = { cluster ->
                        focusTile(
                            cluster.centerTileX.toInt().coerceIn(0, region.width - 1),
                            cluster.centerTileY.toInt().coerceIn(0, region.height - 1),
                            (scale + 1.0f).coerceIn(2.15f, 3.6f)
                        )
                    }
                )
            }

            // Floating HUD: Pixel Compass Rose + Dynamic Scale Bar (shifts right when D-pad is active)
            val dpadVisible = !chromeCollapsed && manualControlEnabled && activePlan == null && toolMode != AtlasToolMode.RULER
            CompassRoseAndScaleBar(
                tileScreenPx = tileW,
                artStyle = artStyle,
                modifier = if (dpadVisible) {
                    Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 8.dp)
                } else {
                    Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 10.dp)
                }
            )

            // Floating HUD Top-Left: Mini-Map (compact, single corner widget — no duplicate clock pill!)
            AtlasMiniMap(
                previewBitmap = miniMapBitmap,
                fogBitmap = if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0 && !pooledFog.isDisposed) pooledFog.imageBitmap else null,
                regionWidth = region.width,
                regionHeight = region.height,
                partyX = partyX,
                partyY = partyY,
                outbreaks = if (activeLayer == AtlasMapLayer.SURFACE) outbreaks else emptyList(),
                viewportNormLeft = visNormLeft,
                viewportNormTop = visNormTop,
                viewportNormRight = visNormRight,
                viewportNormBottom = visNormBottom,
                onTapNormalized = { nx, ny ->
                    focusTile((nx * region.width).toInt().coerceIn(0, region.width - 1), (ny * region.height).toInt().coerceIn(0, region.height - 1), scale.coerceAtLeast(1.8f))
                },
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                teamTokens = teamTokens,
                selectedTeamId = selectedTeamId
            )

            // Floating Coordinate Readout Pill for INSPECT / RULER / PIN modes
            if (!chromeCollapsed && (toolMode == AtlasToolMode.INSPECT || toolMode == AtlasToolMode.RULER || toolMode == AtlasToolMode.PIN)) {
                val readout = when (toolMode) {
                    AtlasToolMode.RULER -> "RULER · ${rulerPoints.size} PTS"
                    AtlasToolMode.PIN -> "PIN · TAP TILE"
                    else -> "($partyX,$partyY) · ${workingRegion.biomeAt(partyX, partyY).shortLabel}"
                }
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, TacticalBorder),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .testTag("atlas_coord_readout_pill")
                ) {
                    Text(
                        text = readout,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (toolMode) {
                            AtlasToolMode.PIN -> SensorCrimson
                            AtlasToolMode.RULER -> TacticalAmber
                            else -> IceWhite
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Floating Expand UI Pill when full-map collapse mode is active
            if (chromeCollapsed) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ScannerCyan.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onToggleChromeCollapsed(false) }
                        .testTag("atlas_region_expand_chrome_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "SHOW UI",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                    }
                }
            }

            // Live Roamer Sighting Alert Pill (top-right, 1-tap focus to live roamer location)
            if (!chromeCollapsed && activeLayer == AtlasMapLayer.SURFACE && topRoamerAlert != null) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(
                            1.dp,
                            if (topRoamerAlert.isPeak) TacticalAmber else ScannerCyan.copy(alpha = 0.7f),
                            RoundedCornerShape(3.dp)
                        )
                        .clickable {
                            val live = WorldSimulationEngine.computeRoamers(
                                world, workingRegion, clock.hour, liveActorPhase.floatValue, allPokemon, effectiveWeather, ecologyMap
                            ).firstOrNull { it.id == topRoamerAlert.roamerId }
                            if (live != null) {
                                focusTile(live.tileX, live.tileY, 2.2f)
                                inspectedActor = LivingActorInspection.Roamer(live)
                            } else {
                                focusTile(topRoamerAlert.tileX, topRoamerAlert.tileY, 2.2f)
                            }
                        }
                        .testTag("atlas_roamer_alert_pill")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.padding(end = 4.dp)) {
                            Text(
                                topRoamerAlert.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (topRoamerAlert.isPeak) TacticalAmber else ScannerCyan,
                                maxLines = 1
                            )
                            Text(
                                topRoamerAlert.reason,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { dismissedAlertId = "${topRoamerAlert.roamerId}_${topRoamerAlert.reason}" }
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Dismiss sighting", tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Contextual 1-tap Portal Jump Pill when party stands near a Sky/Underground portal
            if (nearbyPortal != null && toolMode != AtlasToolMode.RULER && activePlan == null) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.96f),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (dpadVisible) 150.dp else 12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.5.dp, TacticalAmber.copy(alpha = 0.80f), RoundedCornerShape(3.dp))
                        .clickable {
                            activeLayer = nearbyPortal.toLayer
                            onShowMessage("Entered ${nearbyPortal.toLayer.label} via ${nearbyPortal.label}")
                        }
                        .testTag("atlas_portal_jump_pill")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(18.dp))
                        Text(
                            "Enter ${nearbyPortal.toLayer.shortLabel} (${nearbyPortal.label})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating Ruler Measurement Bar
            if (toolMode == AtlasToolMode.RULER) {
                RulerMeasurementBar(
                    summary = rulerSummary,
                    onConvertToRoute = {
                        val dest = rulerPoints.lastOrNull() ?: return@RulerMeasurementBar
                        val plan = WorldTravelPlanner.planRoute(
                            region = workingRegion,
                            startX = partyX,
                            startY = partyY,
                            destX = dest.x,
                            destY = dest.y,
                            weather = effectiveWeather,
                            outbreakTiles = outbreakTiles
                        )
                        if (plan != null) {
                            activePlan = plan
                            planStepIdx = 0
                            toolMode = AtlasToolMode.TRAVEL
                            rulerPoints = emptyList()
                        } else {
                            onShowMessage("No reachable A* route to endpoint.")
                        }
                    },
                    onClear = { rulerPoints = emptyList() },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)
                )
            }

            // Floating Travel Planner Bar
            activePlan?.let { plan ->
                if (toolMode != AtlasToolMode.RULER) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = TacticalSurface.copy(alpha = 0.96f),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .border(1.5.dp, ScannerCyan.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Route: ${plan.tileCount} tiles · ${plan.estimatedDays} day${if (plan.estimatedDays == 1f) "" else "s"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = IceWhite
                                    )
                                    Text(
                                        "Cost ${String.format(java.util.Locale.US, "%.1f", plan.totalMoveCost)} · ${plan.rationsRequired} Rations · ~${plan.expectedEncounters} Enc · ${plan.dangerRating}${if (plan.campStops.isNotEmpty()) " · ${plan.campStops.size} Camp" else ""}${if (plan.usesWater) " · Sea" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (plan.dangerRating) {
                                            "Perilous" -> SensorCrimson
                                            "Moderate" -> TacticalAmber
                                            else -> TacticalEmerald
                                        }
                                    )
                                }
                                TextButton(onClick = { activePlan = null; planStepIdx = 0 }) { Text("Clear") }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val nextIdx = (planStepIdx + 1).coerceAtMost(plan.path.lastIndex)
                                        val step = plan.path[nextIdx]
                                        planStepIdx = nextIdx
                                        moveSelectedToken(step.x, step.y, revealRadius = 3)
                                        val ob = outbreaks.firstOrNull { kotlin.math.abs(it.tileX - step.x) + kotlin.math.abs(it.tileY - step.y) <= 1 }
                                        val chance = WorldTravelPlanner.encounterChancePct(workingRegion, step.x, step.y) + if (ob != null) 25 else 0
                                        if (chance > 0 && Random.nextInt(100) < chance) {
                                            val diff = WorldAtlasGenerator.terrainDifficulty(workingRegion, step.x, step.y, starterPin)
                                            val table = PokemonEcologyEngine.buildEncounterTable(
                                                allPokemon = allPokemon,
                                                biome = workingRegion.biomeAt(step.x, step.y),
                                                regionMinLevel = region.minLevel,
                                                regionMaxLevel = region.maxLevel,
                                                tileDifficulty = diff,
                                                allowedGens = world.allowedGenerations,
                                                seed = System.nanoTime(),
                                                timeOfDay = clock.timeOfDay,
                                                weather = effectiveWeather,
                                                activeOutbreak = ob
                                            )
                                            lastRoll = PokemonEcologyEngine.rollEncounter(
                                                table,
                                                workingRegion.biomeAt(step.x, step.y).displayName,
                                                System.nanoTime(),
                                                shinyMultiplier = ob?.shinyMultiplier ?: 1
                                            )
                                            inspectedTile = step.x to step.y
                                            onShowMessage(if (ob != null) "Mass Outbreak encounter!" else "Wild encounter on the road!")
                                        }
                                        if (nextIdx >= plan.path.lastIndex) {
                                            activePlan = null
                                            planStepIdx = 0
                                            onShowMessage("${teamNamesById[selectedTeamId] ?: "Party"} arrived at destination!")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_step_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                                ) { Text("Step (+1)", fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = {
                                        val revealedFog = FogMask.paintPath(localFog, region.width, region.height, plan.path.map { it.x to it.y }, radius = 2)
                                        val dest = plan.path.last()
                                        updateSelectedTokenPosition(dest.x, dest.y)
                                        commitExplorationDirty(revealedFog, dest.x, dest.y, 0, 0, region.width - 1, region.height - 1)
                                        activePlan = null
                                        planStepIdx = 0
                                        onShowMessage("${teamNamesById[selectedTeamId] ?: "Party"} marched to (${dest.x}, ${dest.y})!")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_walk_all_btn")
                                ) { Text("Walk All", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            if (dpadVisible) {
                val activeTeamLabel = teamNamesById[selectedTeamId] ?: "PARTY"
                val nearbyPin = visiblePins.minByOrNull { pin ->
                    kotlin.math.abs(pin.tileX - partyX) + kotlin.math.abs(pin.tileY - partyY)
                }?.takeIf { pin ->
                    kotlin.math.abs(pin.tileX - partyX) <= 1 && kotlin.math.abs(pin.tileY - partyY) <= 1
                }
                val canInteract = nearbyPin != null || nearbyPortal != null
                com.example.ui.components.VirtualDpad(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp)
                        .testTag("atlas_virtual_dpad"),
                    buttonSize = 42.dp,
                    actionLabel = "A",
                    actionHighlighted = canInteract,
                    onStep = { dx, dy ->
                        val nx = partyX + dx
                        val ny = partyY + dy
                        if (!region.inBounds(nx, ny)) return@VirtualDpad
                        val targetBiome = region.biomeAt(nx, ny)
                        val isBridge = region.roadAt(nx, ny) == 2
                        if (!freeRoamFly && targetBiome.isWater && !isBridge) {
                            onShowMessage("Water ahead (${targetBiome.displayName}) — toggle FLY to cross!")
                            return@VirtualDpad
                        }
                        moveSelectedToken(nx, ny, revealRadius = 3)
                        // Keep active team visible in viewport when walking toward edges
                        val sx = latestImgLeft + (nx + 0.5f) * latestTileW
                        val sy = latestImgTop + (ny + 0.5f) * latestTileH
                        if (sx < viewW * 0.22f || sx > viewW * 0.78f || sy < viewH * 0.22f || sy > viewH * 0.78f) {
                            focusTile(nx, ny, scale.coerceAtLeast(1.8f))
                        }
                    },
                    onAction = {
                        when {
                            nearbyPin != null -> {
                                when {
                                    nearbyPin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT) ->
                                        activeTownPin = nearbyPin
                                    nearbyPin.category == TtrpgPinCategory.DUNGEON ->
                                        activeDungeon = DungeonGenerator.generateDungeon(nearbyPin, workingRegion, allPokemon, world.allowedGenerations)
                                    nearbyPin.category in setOf(TtrpgPinCategory.GM_NOTE, TtrpgPinCategory.QUEST) ->
                                        editingPin = nearbyPin to false
                                    else -> dossierPin = nearbyPin
                                }
                            }
                            nearbyPortal != null -> {
                                activeLayer = nearbyPortal.toLayer
                                onShowMessage("Entered ${nearbyPortal.toLayer.label} via ${nearbyPortal.label}")
                            }
                            else -> onShowMessage("$activeTeamLabel at ($partyX, $partyY) · ${region.biomeAt(partyX, partyY).displayName}")
                        }
                    }
                )
            }

            if (showDirectory) {
                LocationDirectoryDialog(
                    region = workingRegion,
                    pins = regionPins,
                    gmView = gmView,
                    onJumpToTile = { tx, ty -> focusTile(tx, ty, 2.5f) },
                    onDismiss = { showDirectory = false }
                )
            }
        }

        // DS-styled Team Token Roster Strip (select which squad to control; parked teams stay on map)
        AnimatedVisibility(visible = !chromeCollapsed && (manualControlEnabled || teamTokens.size > 1) && teamTokens.isNotEmpty()) {
            val iconPath = remember { Path() }
            Surface(
                color = TacticalSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TacticalBorder))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            teamTokens.forEach { tok ->
                                key(tok.teamId) {
                                    val isSel = tok.teamId == selectedTeamId
                                    val tokCol = Color(tok.colorArgb)
                                    val rawName = teamNamesById[tok.teamId] ?: "PARTY"
                                    val label = if (rawName.length > 10) rawName.take(9) + "…" else rawName
                                    Surface(
                                        shape = RoundedCornerShape(3.dp),
                                        color = if (isSel) tokCol.copy(alpha = 0.24f) else TacticalPanel,
                                        border = BorderStroke(
                                            if (isSel) 1.5.dp else 1.dp,
                                            if (isSel) TacticalAmber else TacticalBorder
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .clickable {
                                                selectTeamToken(tok, focusCamera = true)
                                            }
                                            .testTag("atlas_team_token_${tok.teamId}")
                                    ) {
                                        Row(
                                            modifier = Modifier.height(48.dp).padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val frameColor = if (isSel) TacticalAmber else Color(0xFFF8FAFC)
                                        Canvas(modifier = Modifier.size(20.dp)) {
                                            drawRect(
                                                color = frameColor,
                                                topLeft = Offset.Zero,
                                                size = size
                                            )
                                            drawRect(
                                                color = Color(0xFF0F172A),
                                                topLeft = Offset(1.5f, 1.5f),
                                                size = androidx.compose.ui.geometry.Size(size.width - 3f, size.height - 3f)
                                            )
                                            drawRect(
                                                color = tokCol,
                                                topLeft = Offset(3f, 3f),
                                                size = androidx.compose.ui.geometry.Size(size.width - 6f, size.height - 6f)
                                            )
                                            drawAtlasTokenSymbol(
                                                symbol = tok.symbol,
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                radius = size.minDimension * 0.28f,
                                                color = Color.White,
                                                scratchPath = iconPath
                                            )
                                            }
                                            Column(verticalArrangement = Arrangement.Center) {
                                                Text(
                                                    label,
                                                    fontFamily = IbmPlexMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) IceWhite else SlateMuted,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    "${tok.tileX},${tok.tileY}",
                                                    fontFamily = IbmPlexMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    lineHeight = 10.sp,
                                                    color = if (isSel) TacticalAmber else SlateMuted.copy(alpha = 0.8f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Pinned DS color & symbol cyclers for the active team token
                        selectedTeamToken?.let { activeTok ->
                            val symTint = TacticalAmber
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { cycleSelectedTokenColor() }
                                    .testTag("atlas_cycle_color_btn")
                            ) {
                                Row(
                                    modifier = Modifier.height(48.dp).padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(Color(activeTok.colorArgb), RoundedCornerShape(2.dp))
                                            .border(1.dp, Color(0xFFF8FAFC), RoundedCornerShape(2.dp))
                                    )
                                    Text(
                                        "CLR",
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IceWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { cycleSelectedTokenSymbol() }
                                    .testTag("atlas_cycle_symbol_btn")
                            ) {
                                Row(
                                    modifier = Modifier.height(48.dp).padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Canvas(modifier = Modifier.size(15.dp)) {
                                        drawAtlasTokenSymbol(
                                            symbol = activeTok.symbol,
                                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            radius = size.minDimension * 0.44f,
                                            color = symTint,
                                            scratchPath = iconPath
                                        )
                                    }
                                    Text(
                                        "SYM",
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IceWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TacticalBorder))
                }
            }
        }

        // Bottom Mode Dock (PAD / FLY / Inspect / Travel / Ruler / Fog / Pin)
        AnimatedVisibility(visible = !chromeCollapsed) {
            Surface(color = TacticalSurface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = if (manualControlEnabled) TacticalAmber.copy(alpha = 0.20f) else Color.Transparent,
                    border = if (manualControlEnabled) androidx.compose.foundation.BorderStroke(1.dp, TacticalAmber) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { manualControlEnabled = !manualControlEnabled }
                        .testTag("atlas_toggle_dpad_btn")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = "Manual D-Pad", tint = if (manualControlEnabled) TacticalAmber else SlateMuted, modifier = Modifier.size(18.dp))
                        Text(
                            "PAD",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (manualControlEnabled) TacticalAmber else SlateMuted,
                            fontWeight = if (manualControlEnabled) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                if (manualControlEnabled) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (freeRoamFly) TacticalEmerald.copy(alpha = 0.20f) else Color.Transparent,
                        border = if (freeRoamFly) androidx.compose.foundation.BorderStroke(1.dp, TacticalEmerald) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable {
                                freeRoamFly = !freeRoamFly
                                onShowMessage(if (freeRoamFly) "FLY mode ON — walk over water & cliffs!" else "FLY mode OFF — normal terrain rules.")
                            }
                            .testTag("atlas_toggle_fly_btn")
                    ) {
                        Box(modifier = Modifier.height(48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "FLY",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (freeRoamFly) TacticalEmerald else SlateMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                val modes = if (gmView) AtlasToolMode.entries else listOf(AtlasToolMode.INSPECT, AtlasToolMode.TRAVEL, AtlasToolMode.RULER, AtlasToolMode.PIN)
                modes.forEach { mode ->
                    val active = toolMode == mode
                    val icon = when (mode) {
                        AtlasToolMode.INSPECT -> Icons.Rounded.TouchApp
                        AtlasToolMode.TRAVEL -> Icons.AutoMirrored.Rounded.DirectionsWalk
                        AtlasToolMode.RULER -> Icons.Rounded.Straighten
                        AtlasToolMode.FOG -> Icons.Rounded.Cloud
                        AtlasToolMode.PIN -> Icons.Rounded.AddLocationAlt
                    }
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (active) ScannerCyan.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable {
                                toolMode = mode
                                if (mode != AtlasToolMode.TRAVEL) activePlan = null
                                if (mode != AtlasToolMode.RULER) rulerPoints = emptyList()
                            }
                            .testTag("atlas_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, contentDescription = mode.label, tint = if (active) ScannerCyan else SlateMuted, modifier = Modifier.size(18.dp))
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ScannerCyan else SlateMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showClockDialog) {
        WorldClockWeatherDialog(
            clock = clock,
            effectiveWeather = effectiveWeather,
            onUpdateClock = onUpdateClock,
            onSyncWeatherToArena = onSyncWeatherToArena,
            onDismiss = { showClockDialog = false }
        )
    }

    if (showQuestBoard) {
        QuestBoardDialog(
            regionName = region.name,
            quests = regionQuests,
            shinyMode = shinyMode,
            onSetStatus = { q, nextStatus ->
                val prevStatus = questStatuses[q.id] ?: q.status
                val updated = questStatuses.toMutableMap()
                updated[q.id] = nextStatus
                questStatuses = updated
                onUpdateWorldNotes(RegionalQuestEngine.encodeIntoWorldNotes(world.gmNotes, updated))
                if (nextStatus == QuestStatus.COMPLETED && prevStatus != QuestStatus.COMPLETED) {
                    val rewardDollars = parseQuestRewardDollars(q.rewardText)
                    if (rewardDollars > 0) {
                        onGrantDollars?.invoke(rewardDollars)
                    }
                }
                onShowMessage(
                    when (nextStatus) {
                        QuestStatus.ACTIVE -> "Accepted: ${q.title}"
                        QuestStatus.COMPLETED -> "Completed: ${q.title} (+${q.rewardText})"
                        QuestStatus.AVAILABLE -> "Reopened: ${q.title}"
                    }
                )
            },
            onJumpToQuest = { q ->
                showQuestBoard = false
                activeLayer = q.targetLayer
                pendingFocusTile = Triple(q.targetX, q.targetY, 2.4f)
                onShowMessage("Focused ${q.title} (${q.targetLayer.shortLabel})")
            },
            onBattleTarget = { id, lv ->
                showQuestBoard = false
                onSendEncounterToArena(id, lv, effectiveWeather)
            },
            onRefreshBoard = {
                questRefreshNonce++
                onShowMessage("Posted fresh regional bounties!")
            },
            onDismiss = { showQuestBoard = false }
        )
    }

    if (showPerfDialog) {
        PerformanceProfileDialog(
            selectedMode = perfMode,
            resolved = perfProfile,
            cacheBytes = ChunkedAtlasRenderer.cacheUsageBytes(),
            apiLevel = apiLevel,
            artStyle = artStyle,
            onSelectArtStyle = {
                onUpdateArtStyle(it)
                onShowMessage("Map style: ${it.label}")
            },
            onSelectMode = {
                onUpdatePerfMode(it)
                onShowMessage("Performance mode: ${it.shortLabel}")
            },
            onTrimNow = {
                ChunkedAtlasRenderer.trimMemory()
                RegionBitmapRenderer.trimMemory()
                onShowMessage("Map cache trimmed!")
            },
            onDismiss = { showPerfDialog = false }
        )
    }

    inspectedLayerTile?.let { (lyr, lx, ly) ->
        val dl = if (lyr == AtlasMapLayer.SKY) skyLayer else underLayer
        if (dl != null) {
            val tk = dl.tileAt(lx, ly)
            val portal = dl.portalAt(lx, ly, tolerance = 1)
            val enc = remember(lyr, lx, ly, allPokemon.size, world.allowedGenerations) {
                MultiLayerMapEngine.buildLayerEncounterTable(
                    allPokemon = allPokemon,
                    tile = tk,
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    allowedGens = world.allowedGenerations,
                    seed = region.seed xor (lx * 92837111L) xor (ly * 689287499L)
                )
            }
            LayerTileInspectorDialog(
                layer = lyr,
                tileX = lx,
                tileY = ly,
                tileKind = tk,
                portal = portal,
                encounters = enc,
                shinyMode = shinyMode,
                onJumpPortal = { p ->
                    inspectedLayerTile = null
                    activeLayer = p.toLayer
                    pendingFocusTile = Triple(p.tileX, p.tileY, 2.3f)
                    onShowMessage("Returned to ${p.toLayer.label}")
                },
                onBattleEncounter = { id, lv ->
                    inspectedLayerTile = null
                    onSendEncounterToArena(id, lv, effectiveWeather)
                },
                onOpenDossier = { id ->
                    inspectedLayerTile = null
                    onOpenPokemonDossier(id)
                },
                onDismiss = { inspectedLayerTile = null }
            )
        }
    }

    inspectedActor?.let { actor ->
        LivingActorDialog(
            actor = actor,
            shinyMode = shinyMode,
            weather = effectiveWeather,
            onBoardFerry = { dx, dy ->
                moveSelectedToken(dx, dy, revealRadius = 4)
                pendingFocusTile = Triple(dx, dy, 2.2f)
                onShowMessage("Ferry docked! ${teamNamesById[selectedTeamId] ?: "Party"} arrived at port.")
            },
            onSendToArena = onSendEncounterToArena,
            onOpenDossier = onOpenPokemonDossier,
            onDismiss = { inspectedActor = null }
        )
    }

    inspectedTile?.let { (tx, ty) ->
        val difficulty = remember(region.id, tx, ty, starterPin) {
            WorldAtlasGenerator.terrainDifficulty(workingRegion, tx, ty, starterPin)
        }
        val activeOb = remember(outbreaks, tx, ty) {
            outbreaks.firstOrNull { kotlin.math.abs(it.tileX - tx) + kotlin.math.abs(it.tileY - ty) <= 1 }
        }
        val zone = remember(ecologyMap, tx, ty) { ecologyMap.zoneAt(tx, ty) }
        val borderNeighbor = remember(ecologyMap, tx, ty) { ecologyMap.compatibleBorderNeighbor(tx, ty) }
        val isBorder = remember(ecologyMap, tx, ty) { ecologyMap.isBiomeBorder(tx, ty) }
        val table = remember(zone, borderNeighbor, difficulty, clock.timeOfDay, effectiveWeather, activeOb) {
            if (zone != null) {
                PokemonEcologyEngine.buildZoneEncounterTable(
                    zone = zone,
                    borderNeighbor = borderNeighbor,
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = difficulty,
                    timeOfDay = clock.timeOfDay,
                    weather = effectiveWeather,
                    activeOutbreak = activeOb
                )
            } else {
                PokemonEcologyEngine.buildEncounterTable(
                    allPokemon = allPokemon,
                    biome = workingRegion.biomeAt(tx, ty),
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = difficulty,
                    allowedGens = world.allowedGenerations,
                    seed = region.seed xor workingRegion.biomeAt(tx, ty).ordinal.toLong(),
                    timeOfDay = clock.timeOfDay,
                    weather = effectiveWeather,
                    activeOutbreak = activeOb
                )
            }
        }
        TileInspectorDialog(
            region = workingRegion,
            tileX = tx,
            tileY = ty,
            table = table,
            lastRoll = lastRoll,
            shinyMode = shinyMode,
            habitatZone = zone,
            isBorderTile = isBorder,
            season = activeSeason,
            onRoll = {
                rollCounter++
                lastWildCatch = null
                lastRoll = PokemonEcologyEngine.rollEncounter(
                    table = table,
                    biomeName = zone?.name ?: workingRegion.biomeAt(tx, ty).displayName,
                    seed = System.nanoTime() xor (rollCounter * 9973L),
                    shinyMultiplier = activeOb?.shinyMultiplier ?: 1
                )
            },
            onDropPinHere = {
                inspectedTile = null
                editingPin = TtrpgPin(
                    id = "pin_${UUID.randomUUID().toString().take(8)}",
                    regionId = region.id,
                    tileX = tx,
                    tileY = ty,
                    category = TtrpgPinCategory.GM_NOTE,
                    title = "${zone?.name ?: workingRegion.biomeAt(tx, ty).shortLabel} Camp",
                    recommendedLevel = (region.minLevel + (region.maxLevel - region.minLevel) * difficulty).toInt(),
                    discovered = true
                ) to true
            },
            onOpenDossier = { id -> inspectedTile = null; onOpenPokemonDossier(id) },
            onSendToArena = { id, lv -> inspectedTile = null; onSendEncounterToArena(id, lv, effectiveWeather) },
            onLaunchPack = { ids, lv, label -> inspectedTile = null; onSendEncounterPackToArena(ids, lv, label) },
            onLogDiscovery = { placeName ->
                onAddExpeditionLog(
                    com.example.domain.ExpeditionLogEntry(
                        worldId = world.id,
                        regionName = "${region.name} · $placeName",
                        dayNumber = clock.dayCount,
                        seasonName = activeSeason.displayName,
                        category = com.example.domain.ExpeditionLogCategory.DISCOVERY,
                        title = "Surveyed $placeName",
                        body = "Biome: ${workingRegion.biomeAt(tx, ty).displayName}, elevation ${workingRegion.elevationAt(tx, ty)}m.",
                        tileX = tx,
                        tileY = ty
                    )
                )
            },
            onOpenCaptureCalc = { inspectedTile = null; onOpenCaptureCalculator() },
            wallet = wallet,
            lastCatch = lastWildCatch,
            isNightOrCave = clock.timeOfDay == com.example.domain.TimeOfDay.NIGHT,
            onThrowWildBall = onThrowWildBall?.let { handler ->
                { roll, ball ->
                    val b = workingRegion.biomeAt(tx, ty)
                    handler(
                        roll,
                        ball,
                        region.name,
                        zone?.name ?: b.displayName,
                        clock.timeOfDay == com.example.domain.TimeOfDay.NIGHT,
                        b.isWater
                    ) { outcome ->
                        lastWildCatch = outcome
                    }
                }
            },
            onDismiss = { inspectedTile = null; lastWildCatch = null }
        )
    }

    if (showSpeciesFinder) {
        SpeciesFinderSheet(
            allPokemon = allPokemon,
            activeHitName = finderPokemon?.displayName,
            activeHitCount = finderHit?.totalHits ?: 0,
            shinyMode = shinyMode,
            onSelectSpecies = { p ->
                finderPokemon = p
                val hit = com.example.domain.SpeciesFinderEngine.findInRegion(p.id, regionPins, ecologyMap, activeRoamersForAlerts)
                when {
                    hit.matchingZones.isNotEmpty() -> {
                        val z = hit.matchingZones.first()
                        pendingFocusTile = Triple(z.centroidX.toInt(), z.centroidY.toInt(), 2.0f)
                        onShowMessage("Found ${p.displayName} in ${hit.totalHits} habitat/spot(s)")
                    }
                    hit.matchingShrines.isNotEmpty() -> {
                        val s = hit.matchingShrines.first()
                        pendingFocusTile = Triple(s.tileX, s.tileY, 2.5f)
                        onShowMessage("${p.displayName} shrine located at ${s.title}")
                    }
                    hit.matchingRoamers.isNotEmpty() -> {
                        val r = hit.matchingRoamers.first()
                        pendingFocusTile = Triple(r.tileX, r.tileY, 2.4f)
                        onShowMessage("${p.displayName} is roaming nearby!")
                    }
                    else -> onShowMessage("No sightings of ${p.displayName} in ${region.name}")
                }
            },
            onClearFilter = { finderPokemon = null },
            onDismiss = { showSpeciesFinder = false }
        )
    }

    if (showFieldCraft) {
        AtlasFieldCraftDialog(
            overlays = regionOverlays,
            partyX = partyX,
            partyY = partyY,
            partyTeamId = selectedTeamId,
            currentBiome = workingRegion.biomeAt(partyX, partyY),
            regionPins = regionPins,
            showRoutes = showCustomRoutes,
            showTerritories = showTerritoryZones,
            showBreadcrumbs = showBreadcrumbs,
            showCampsites = showCampsites,
            showNotes = showFieldNotes,
            enableClustering = enablePinClustering,
            onToggleRoutes = { showCustomRoutes = !showCustomRoutes },
            onToggleTerritories = { showTerritoryZones = !showTerritoryZones },
            onToggleBreadcrumbs = { showBreadcrumbs = !showBreadcrumbs },
            onToggleCampsites = { showCampsites = !showCampsites },
            onToggleNotes = { showFieldNotes = !showFieldNotes },
            onToggleClustering = { enablePinClustering = !enablePinClustering },
            onUpdateOverlays = { next, msg ->
                regionOverlays = next
                com.example.data.AtlasOverlayStore.save(context, region.id, next)
                onShowMessage(msg)
            },
            onFocusTile = { tx, ty, zoom -> pendingFocusTile = Triple(tx, ty, zoom) },
            onDismiss = { showFieldCraft = false }
        )
    }

    dossierPin?.let { pin ->
        val resolvedDossier = remember(pin.id, region.seed, allPokemon.size) {
            pin.dossier ?: LocationLoreEngine.buildDossierForPin(
                pin = pin,
                culture = region.namingCulture,
                regionSeed = region.seed,
                allPokemon = allPokemon,
                allowedGens = world.allowedGenerations
            )
        }
        val canExplore = pin.category in setOf(TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE)
        if (resolvedDossier != null) {
            LocationDossierDialog(
                pin = pin,
                dossier = resolvedDossier,
                shinyMode = shinyMode,
                onMovePartyHere = {
                    moveSelectedToken(pin.tileX, pin.tileY, revealRadius = 4)
                    dossierPin = null
                    onShowMessage("${teamNamesById[selectedTeamId] ?: "Party"} moved to ${pin.title}")
                },
                onChallengeLeader = { title, team ->
                    dossierPin = null
                    val badge = if (pin.category == TtrpgPinCategory.GYM || pin.category == TtrpgPinCategory.LEAGUE) {
                        com.example.domain.PendingGymBadge(
                            badgeId = "badge_${pin.id}",
                            title = resolvedDossier.badgeName.ifBlank { "${pin.title} Badge" },
                            type = pin.specialtyType ?: com.example.domain.PokeType.NORMAL,
                            leaderName = resolvedDossier.leaderName,
                            regionName = region.name
                        )
                    } else null
                    onChallengeLeaderWithBadge(title, team, effectiveWeather, badge)
                },
                onExploreDungeon = if (canExplore) {
                    {
                        dossierPin = null
                        activeDungeon = DungeonGenerator.generateDungeon(pin, workingRegion, allPokemon, world.allowedGenerations)
                    }
                } else null,
                onOpenPokemonDossier = { id -> dossierPin = null; onOpenPokemonDossier(id) },
                onEditPin = { dossierPin = null; editingPin = pin to false },
                onDismiss = { dossierPin = null }
            )
        }
    }

    editingPin?.let { (pin, isNew) ->
        val canExplore = pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DANGER)
        val pantheonSummary = remember(pin.id, world.pins, world.gmNotes) {
            val setId = com.example.domain.LegendaryPantheonEngine.extractSetId(pin)
            if (setId != null) {
                com.example.domain.LegendaryPantheonEngine.buildPantheonSummaries(world)
                    .firstOrNull { it.def.id == setId }
            } else null
        }
        PinEditorDialog(
            initialPin = pin,
            isNew = isNew,
            onSave = { updated -> onUpsertPin(updated); editingPin = null },
            onDelete = if (!isNew) { { pendingDeletePin = pin } } else null,
            onOpenPokemon = { id -> editingPin = null; onOpenPokemonDossier(id) },
            onBattlePokemon = { id, lv -> editingPin = null; onSendEncounterToArena(id, lv, effectiveWeather) },
            onExploreDungeon = if (canExplore) {
                {
                    editingPin = null
                    activeDungeon = DungeonGenerator.generateDungeon(pin, workingRegion, allPokemon, world.allowedGenerations)
                }
            } else null,
            pantheonSummary = pantheonSummary,
            onJumpToSibling = { targetRegionId, tx, ty ->
                editingPin = null
                if (targetRegionId == region.id) {
                    pendingFocusTile = Triple(tx, ty, 2.3f)
                } else {
                    onSailToRegion(targetRegionId)
                }
            },
            onDismiss = { editingPin = null }
        )
    }

    if (showLayersSheet) {
        AtlasLayersSheet(
            regionName = region.name,
            activeLayerLabel = activeLayer.label,
            perfTierName = perfProfile.effectiveTierName,
            artStyle = artStyle,
            activeSeason = activeSeason,
            gmView = gmView,
            showHabitatZones = showHabitatZones,
            showMigrations = showMigrations,
            showFactionBorders = showFactionBorders,
            showWonders = showWonders,
            showWeatherFx = showWeatherFx,
            enablePinClustering = enablePinClustering,
            showFilterStrip = showFilterStrip,
            layerFilter = layerFilter,
            ambientAudioEnabled = ambientAudioEnabled,
            ambientProfileLabel = ambientProfile.label,
            onToggleHabitatZones = { showHabitatZones = !showHabitatZones },
            onToggleMigrations = { showMigrations = !showMigrations },
            onToggleFactionBorders = { showFactionBorders = !showFactionBorders },
            onToggleWonders = { showWonders = !showWonders },
            onToggleWeatherFx = { showWeatherFx = !showWeatherFx },
            onTogglePinClustering = { enablePinClustering = !enablePinClustering },
            onToggleFilterStrip = { showFilterStrip = !showFilterStrip },
            onToggleGmView = onToggleGmView,
            onSelectPinFilter = { layerFilter = it },
            onCycleSeason = {
                activeSeason = activeSeason.next()
                onShowMessage("${activeSeason.displayName}: ${activeSeason.ecologyNote}")
            },
            onCycleArtStyle = {
                val next = artStyle.next()
                onUpdateArtStyle(next)
                onShowMessage("Map style: ${next.label}")
            },
            onOpenPerfDialog = { showPerfDialog = true },
            onToggleAmbientAudio = onToggleAmbientAudio,
            audioSettings = audioSettings,
            onUpdateAudio = onUpdateAudio,
            onResetZoom = { scale = 1f; pan = Offset.Zero },
            onDismiss = { showLayersSheet = false }
        )
    }

    if (pendingConfirmReroll) {
        AlertDialog(
            onDismissRequest = { pendingConfirmReroll = false },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(4.dp),
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = TacticalAmber) },
            title = {
                Text("Reroll World Names?", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = IceWhite)
            },
            text = {
                Text(
                    "This replaces generated settlement, gym, and landmark names across ${world.name}. Manual edits may be overwritten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmReroll = false
                        onRerollWorldNames()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("REROLL", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmReroll = false }, modifier = Modifier.height(48.dp)) {
                    Text("CANCEL", fontFamily = IbmPlexMonoFontFamily, color = SlateMuted)
                }
            }
        )
    }

    if (pendingConfirmRebuild) {
        AlertDialog(
            onDismissRequest = { pendingConfirmRebuild = false },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(4.dp),
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = TacticalAmber) },
            title = {
                Text("Rebuild Ecology & Sets?", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = IceWhite)
            },
            text = {
                Text(
                    "This regenerates biome habitat zones and legendary shrine sets across ${world.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmRebuild = false
                        onRebuildWorldEcology()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("REBUILD", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmRebuild = false }, modifier = Modifier.height(48.dp)) {
                    Text("CANCEL", fontFamily = IbmPlexMonoFontFamily, color = SlateMuted)
                }
            }
        )
    }

    pendingDeletePin?.let { pinToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeletePin = null },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(4.dp),
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = SensorCrimson) },
            title = {
                Text("Delete Pin?", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = IceWhite)
            },
            text = {
                Text(
                    "Remove \"${pinToDelete.title}\" from ${region.name}? This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePin = null
                        editingPin = null
                        onDeletePin(pinToDelete.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("DELETE", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePin = null }, modifier = Modifier.height(48.dp)) {
                    Text("CANCEL", fontFamily = IbmPlexMonoFontFamily, color = SlateMuted)
                }
            }
        )
    }

    AtlasDistrictOverlays(
        world = world,
        region = region,
        clock = clock,
        gmView = gmView,
        effectiveWeather = effectiveWeather,
        allPokemon = allPokemon,
        wallet = wallet,
        teams = teams,
        activeDungeon = activeDungeon,
        activeTownPin = activeTownPin,
        showChronicle = showChronicle,
        chronicleEntries = chronicleEntries,
        factions = factions,
        dungeonProgressList = dungeonProgressList,
        onDismissDungeon = { activeDungeon = null },
        onDismissTown = { activeTownPin = null },
        onDismissChronicle = { showChronicle = false },
        onSaveDungeonProgress = onSaveDungeonProgress,
        onChallengeDungeonBoss = { title, roster, w ->
            onChallengeDungeonBoss(title, roster, w, (1200 + region.maxLevel * 25).coerceAtLeast(1500))
        },
        onChallengeTownGym = onChallengeTownGym,
        onHealPartyFromTown = onHealPartyFromTown,
        onPurchaseMartItem = onPurchaseMartItem,
        onSailToRegion = onSailToRegion,
        onLogChronicle = onLogChronicle,
        onDeleteChronicleEntry = onDeleteChronicleEntry,
        onSaveFactions = onSaveFactions,
        onUpdateFaction = onUpdateFaction,
        onShowMessage = onShowMessage,
        onUseBagMedicineOnTeam = onUseBagMedicineOnTeam,
        onConsumeFieldItem = onConsumeFieldItem,
        onResetGroupNames = onResetGroupNames,
        onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
        onGrantDollars = onGrantDollars,
        activeSeason = activeSeason,
        isFestivalActive = activeWorldEvents.any { it.kind == com.example.domain.WorldEventKind.FESTIVAL },
        rivalArcStage = rivalArcStage,
        sfxEnabled = sfxEnabled
    )
}
