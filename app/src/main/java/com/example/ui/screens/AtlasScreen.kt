package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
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

private enum class PinLayerFilter(val label: String) {
    ALL("All"),
    TOWNS("Settlements"),
    GYMS("Gyms"),
    DUNGEONS("Dungeons"),
    ROUTES("Routes"),
    SECRETS("Secrets"),
    NOTES("Notes")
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
    onResetGroupNames: (String) -> Unit = {},
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    var showGenerateDialog by remember { mutableStateOf(false) }
    var gmView by remember { mutableStateOf(true) }
    var exportPendingJson by remember { mutableStateOf<String?>(null) }
    var worldClock by remember { mutableStateOf(WorldClockState()) }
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

    LaunchedEffect(worldClock.autoAdvance) {
        while (worldClock.autoAdvance) {
            delay(8_000L)
            worldClock = worldClock.advance(1)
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
                    onUpdateClock = { worldClock = it },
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
                    onResetGroupNames = { onResetGroupNames(activeWorld.id) },
                    onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
                    onGrantDollars = onGrantDollars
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
                    onUpdateClock = { worldClock = it },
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

@Composable
private fun WorldLibraryView(
    worlds: List<TtrpgWorld>,
    onGenerateClick: () -> Unit,
    onImportClick: () -> Unit,
    onOpenWorld: (String) -> Unit,
    onExportWorld: (TtrpgWorld) -> Unit,
    onDeleteWorld: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("World Atlas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                Text("Offline Pokemon world map and campaign notes", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            }
            OutlinedButton(
                onClick = onImportClick,
                modifier = Modifier.height(48.dp).testTag("atlas_import_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import")
            }
        }

        Button(
            onClick = onGenerateClick,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("atlas_generate_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
            shape = RoundedCornerShape(3.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("New World Map", fontWeight = FontWeight.Bold)
        }

        if (worlds.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = ScannerCyan.copy(alpha = 0.65f), modifier = Modifier.size(64.dp))
                    Text("No saved worlds yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                    Text(
                        "Create a linked multi-region world with illustrated towns & gyms, live weather, sailing ferries, roaming legends, mass outbreaks, procedural dungeons, and a ruler/mini-map — saved 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(worlds, key = { it.id }, contentType = { "world_card" }) { world ->
                    TacticalPanelCard(
                        onClick = { onOpenWorld(world.id) },
                        modifier = Modifier.fillMaxWidth().testTag("atlas_world_card_${world.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(3.dp)).background(ScannerCyan.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, tint = ScannerCyan)
                                    }
                                    Column {
                                        Text(world.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${world.regions.size} Regions · ${world.pins.size} Pins · Seed ${world.seed}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                IconButton(onClick = { onExportWorld(world) }) {
                                    Icon(Icons.Rounded.Upload, contentDescription = "Export atlas JSON", tint = ScannerCyan)
                                }
                                IconButton(onClick = { onDeleteWorld(world.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete world", tint = SensorCrimson)
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                world.regions.forEach { r ->
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(TacticalPanel).padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("${r.name} · ${r.exploredPercent()}%", style = MaterialTheme.typography.labelSmall, color = SlateLight)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldAtlasOverview(
    world: TtrpgWorld,
    clock: WorldClockState,
    gmView: Boolean,
    darkTheme: Boolean,
    perfProfile: ResolvedPerfProfile,
    reducedMotion: Boolean,
    globeResolutionOverride: Int,
    planetSettings: com.example.domain.PlanetarySettings?,
    overviewMode: AtlasOverviewMode,
    isMigratedLegacy: Boolean,
    stressBenchmarkRequestId: Int,
    onStressBenchmarkDone: () -> Unit,
    onUpdateOverviewMode: (AtlasOverviewMode) -> Unit,
    onMigrateToPlanet: () -> Unit,
    onUpdateClock: (WorldClockState) -> Unit,
    onSyncWeatherToArena: (RegionWeather) -> Unit,
    onToggleGmView: () -> Unit,
    onBackToLibrary: () -> Unit,
    onOpenRegion: (String) -> Unit,
    onOpenWorldForge: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenPerfHud: () -> Unit,
    onOpenFtsSearch: () -> Unit,
    onExportWorld: () -> Unit,
    migrationSnapshot: com.example.domain.MigrationRouteSnapshot? = null,
    onOpenPokemonDossier: (Int) -> Unit = {},
    onMigrationInspected: (String) -> Unit = {},
    chromeCollapsed: Boolean = false,
    onToggleChromeCollapsed: (Boolean) -> Unit = {}
) {
    var showClockDialog by remember { mutableStateOf(false) }
    var previews by remember(world.id, darkTheme) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(world.id, darkTheme, overviewMode) {
        if (overviewMode == AtlasOverviewMode.FLAT) {
            previews = buildMap {
                world.regions.forEach { r ->
                    put(r.id, RegionBitmapRenderer.renderPreviewCached(r, darkTheme))
                }
            }
        }
    }

    val firstWeather = world.regions.firstOrNull()?.let {
        WorldSimulationEngine.weatherForRegion(it, clock.hour, clock.dayCount, clock.lockedWeather)
    } ?: RegionWeather.CLEAR

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !chromeCollapsed,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToLibrary) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to worlds", tint = IceWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(world.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${world.regions.size} regions · ${clock.formattedClock} · ${overviewMode.shortLabel}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    IconButton(
                        onClick = onOpenFtsSearch,
                        modifier = Modifier.testTag("atlas_global_search_btn")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Global search across Dex and Atlas", tint = ScannerCyan)
                    }
                    IconButton(
                        onClick = { onUpdateOverviewMode(overviewMode.next()) },
                        modifier = Modifier.testTag("atlas_overview_mode_toggle")
                    ) {
                        Icon(
                            if (overviewMode == AtlasOverviewMode.GLOBE) Icons.Rounded.Map else Icons.Rounded.Public,
                            contentDescription = if (overviewMode == AtlasOverviewMode.GLOBE) "Switch to Flat Chart" else "Switch to 3D Globe",
                            tint = ScannerCyan
                        )
                    }
                    IconButton(onClick = onToggleGmView) {
                        Icon(if (gmView) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle GM view", tint = if (gmView) TacticalAmber else SlateMuted)
                    }
                    IconButton(onClick = onExportWorld) {
                        Icon(Icons.Rounded.Upload, contentDescription = "Export JSON", tint = ScannerCyan)
                    }
                    IconButton(
                        onClick = { onToggleChromeCollapsed(true) },
                        modifier = Modifier.testTag("atlas_collapse_chrome_btn")
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide top bar for full map view", tint = SlateMuted)
                    }
                }
            }

            if (overviewMode == AtlasOverviewMode.GLOBE) {
                PlanetGlobeOverview(
                    world = world,
                    clock = clock,
                    darkTheme = darkTheme,
                    perfProfile = perfProfile,
                    reducedMotion = reducedMotion,
                    globeResolutionOverride = globeResolutionOverride,
                    planetSettings = planetSettings,
                    isMigratedLegacy = isMigratedLegacy,
                    stressBenchmarkRequestId = stressBenchmarkRequestId,
                    onStressBenchmarkDone = onStressBenchmarkDone,
                    onMigrateToPlanet = onMigrateToPlanet,
                    onOpenRegion = onOpenRegion,
                    onOpenWorldForge = onOpenWorldForge,
                    onOpenDirectory = onOpenDirectory,
                    onOpenPerfHud = onOpenPerfHud,
                    migrationSnapshot = migrationSnapshot,
                    onLocateSpecies = onOpenPokemonDossier,
                    onMigrationInspected = onMigrationInspected,
                    chromeCollapsed = chromeCollapsed,
                    onRequestCollapseChrome = onToggleChromeCollapsed,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            } else {
                val density = androidx.compose.ui.platform.LocalDensity.current
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.5.dp, TacticalBorder, RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                if (darkTheme) listOf(Color(0xFF091B30), Color(0xFF103156), Color(0xFF0A203A))
                                else listOf(Color(0xFF165A92), Color(0xFF2282B8), Color(0xFF155184))
                            )
                        )
                ) {
                    val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val cardWdp = if (world.regions.size >= 5) 128.dp else 144.dp
                    val previewHdp = if (world.regions.size >= 5) 56.dp else 68.dp
                    val cardHdp = previewHdp + 58.dp
                    val cardWpx = with(density) { cardWdp.toPx() }
                    val cardHpx = with(density) { cardHdp.toPx() }
                    val padPx = with(density) { 8.dp.toPx() }
                    val topClearPx = with(density) { 62.dp.toPx() }
                    val gapPx = with(density) { 10.dp.toPx() }

                    // Deterministic non-overlapping layout solver so 2D region cards never stack!
                    val resolvedCenters = remember(world.regions, wPx, hPx, cardWpx, cardHpx) {
                        resolveFlatRegionCenters(
                            regions = world.regions,
                            wPx = wPx,
                            hPx = hPx,
                            cardWpx = cardWpx,
                            cardHpx = cardHpx,
                            padPx = padPx,
                            topClearPx = topClearPx,
                            gapPx = gapPx
                        )
                    }

                    // Ambient time-of-day wash BEHIND cards so labels stay sharp & readable
                    if (clock.timeOfDay.tintAlpha > 0f) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Color(clock.timeOfDay.tintArgb).copy(alpha = clock.timeOfDay.tintAlpha * 0.42f))
                        )
                    }

                    // Isolated animated ocean links & sailing ferries aligned to resolved non-overlapping centers!
                    OverviewLinksOverlay(
                        world = world,
                        clock = clock,
                        enableLiveLoop = perfProfile.enableLiveLoop && !reducedMotion,
                        resolvedNormalizedCenters = resolvedCenters.mapValues { (_, pt) ->
                            Offset(pt.x / wPx, pt.y / hPx)
                        }
                    )

                    val nodeCardBg = if (darkTheme) Color(0xEE111827) else Color(0xF6FFFFFF)
                    world.regions.forEach { region ->
                        val pinCount = world.pins.count { it.regionId == region.id && (gmView || it.discovered) }
                        val secretCount = world.pins.count { it.regionId == region.id && it.category.secretByDefault }
                        val regionWeather = WorldSimulationEngine.weatherForRegion(region, clock.hour, clock.dayCount, clock.lockedWeather)
                        val center = resolvedCenters[region.id] ?: Offset(region.atlasX * wPx, region.atlasY * hPx)
                        val previewBmp = previews[region.id]

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (center.x - cardWpx * 0.5f).roundToInt(),
                                        (center.y - cardHpx * 0.5f).roundToInt()
                                    )
                                }
                                .width(cardWdp)
                                .clickable { onOpenRegion(region.id) }
                                .testTag("atlas_region_node_${region.orderIndex}")
                        ) {
                            if (previewBmp != null) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = "${region.name} island preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(previewHdp)
                                )
                            } else {
                                Spacer(Modifier.height(previewHdp))
                            }
                            Surface(
                                color = nodeCardBg,
                                shadowElevation = 2.dp,
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(region.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TacticalEmerald.copy(alpha = 0.16f)).padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text("${region.exploredPercent()}%", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TacticalEmerald, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Lv ${region.minLevel}–${region.maxLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ScannerCyan,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        )
                                        Text(regionWeather.shortCode, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "$pinCount POIs · ${region.routeLabels.size} Rts${if (gmView && secretCount > 0) " · $secretCount ★" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = TacticalSurface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, ScannerCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateOverviewMode(AtlasOverviewMode.GLOBE) }
                                .testTag("atlas_flat_to_globe_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = "3D Globe view", tint = ScannerCyan, modifier = Modifier.size(16.dp))
                                Text("Globe", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ScannerCyan)
                            }
                        }
                        WorldClockWeatherPill(
                            clock = clock,
                            weather = firstWeather,
                            onClick = { showClockDialog = true }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    world.regions.forEach { region ->
                        OutlinedButton(onClick = { onOpenRegion(region.id) }, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${region.name} (${region.exploredPercent()}%)", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Compact floating expand pill when Atlas upper UI is hidden
        if (chromeCollapsed) {
            Surface(
                color = TacticalSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .height(48.dp)
                    .border(1.dp, ScannerCyan.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .clickable { onToggleChromeCollapsed(false) }
                    .testTag("atlas_expand_chrome_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = "Show Atlas top bar", tint = ScannerCyan, modifier = Modifier.size(16.dp))
                    Text("HUD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = IceWhite)
                }
            }
        }
    }

    if (showClockDialog) {
        WorldClockWeatherDialog(
            clock = clock,
            effectiveWeather = firstWeather,
            onUpdateClock = onUpdateClock,
            onSyncWeatherToArena = onSyncWeatherToArena,
            onDismiss = { showClockDialog = false }
        )
    }
}

/** Deterministic collision-free layout solver for 2D flat region overview cards. */
private fun resolveFlatRegionCenters(
    regions: List<TtrpgRegion>,
    wPx: Float,
    hPx: Float,
    cardWpx: Float,
    cardHpx: Float,
    padPx: Float,
    topClearPx: Float,
    gapPx: Float
): Map<String, Offset> {
    if (regions.isEmpty()) return emptyMap()
    val minX = (cardWpx * 0.5f + padPx).coerceAtMost(wPx * 0.5f)
    val maxX = (wPx - cardWpx * 0.5f - padPx).coerceAtLeast(minX)
    val minY = (cardHpx * 0.5f + topClearPx).coerceAtMost(hPx * 0.5f)
    val maxY = (hPx - cardHpx * 0.5f - padPx).coerceAtLeast(minY)

    val xs = FloatArray(regions.size) { i -> (regions[i].atlasX * wPx).coerceIn(minX, maxX) }
    val ys = FloatArray(regions.size) { i -> (regions[i].atlasY * hPx).coerceIn(minY, maxY) }
    val reqDx = cardWpx + gapPx
    val reqDy = cardHpx + gapPx

    // Run iterative axis-separated repulsion so overlapping cards push apart cleanly
    repeat(36) {
        var moved = false
        for (i in regions.indices) {
            for (j in i + 1 until regions.size) {
                val dx = xs[j] - xs[i]
                val dy = ys[j] - ys[i]
                val overlapX = reqDx - kotlin.math.abs(dx)
                val overlapY = reqDy - kotlin.math.abs(dy)
                if (overlapX > 0f && overlapY > 0f) {
                    moved = true
                    if (overlapX < overlapY) {
                        val push = (overlapX * 0.5f + 1f) * if (dx >= 0f) 1f else -1f
                        xs[i] = (xs[i] - push).coerceIn(minX, maxX)
                        xs[j] = (xs[j] + push).coerceIn(minX, maxX)
                    } else {
                        val push = (overlapY * 0.5f + 1f) * if (dy >= 0f) 1f else -1f
                        ys[i] = (ys[i] - push).coerceIn(minY, maxY)
                        ys[j] = (ys[j] + push).coerceIn(minY, maxY)
                    }
                }
            }
        }
        if (!moved) return@repeat
    }

    // If viewport is too tight for pure repulsion (still overlapping), fall back to a crisp grid
    var stillOverlapping = false
    for (i in regions.indices) {
        for (j in i + 1 until regions.size) {
            if (kotlin.math.abs(xs[j] - xs[i]) < cardWpx * 0.92f &&
                kotlin.math.abs(ys[j] - ys[i]) < cardHpx * 0.92f
            ) {
                stillOverlapping = true
                break
            }
        }
        if (stillOverlapping) break
    }
    if (stillOverlapping) {
        val cols = ((wPx - padPx * 2f) / (cardWpx + gapPx)).toInt().coerceIn(1, regions.size)
        val rows = (regions.size + cols - 1) / cols
        val cellW = (wPx - padPx * 2f) / cols
        val availH = (hPx - topClearPx - padPx).coerceAtLeast(cardHpx)
        val cellH = availH / rows
        regions.indices.forEach { idx ->
            val r = idx / cols
            val c = idx % cols
            xs[idx] = (padPx + cellW * (c + 0.5f)).coerceIn(minX, maxX)
            ys[idx] = (topClearPx + cellH * (r + 0.5f)).coerceIn(minY, maxY)
        }
    }

    return buildMap(regions.size) {
        regions.forEachIndexed { i, r -> put(r.id, Offset(xs[i], ys[i])) }
    }
}

/** Isolated GPU-layered animation leaf composable with zero per-frame allocations. */
@Composable
private fun OverviewLinksOverlay(
    world: TtrpgWorld,
    clock: WorldClockState,
    enableLiveLoop: Boolean = true,
    resolvedNormalizedCenters: Map<String, Offset> = emptyMap()
) {
    val animPhaseState: androidx.compose.runtime.State<Float>?
    val dashSlotState: androidx.compose.runtime.State<Float>?
    if (enableLiveLoop) {
        val pulse = rememberInfiniteTransition(label = "atlas_ovr_anim")
        animPhaseState = pulse.animateFloat(
            initialValue = 0f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
            label = "ferry_phase"
        )
        dashSlotState = pulse.animateFloat(
            initialValue = 0f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "dash_slot"
        )
    } else {
        animPhaseState = null
        dashSlotState = null
    }
    val regionById = remember(world.regions) { world.regions.associateBy { it.id } }
    // Pre-baked 8-slot PathEffect ring buffer (zero native PathEffect allocations per frame!)
    val dashRing = remember {
        Array(8) { i -> PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -(i * 3f)) }
    }
    // Single reusable ferry hull Path (zero Path allocations per ferry per frame!)
    val scratchHull = remember { Path() }

    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
        val animPhase = animPhaseState?.value ?: 0.25f
        val dashSlot = (dashSlotState?.value?.toInt() ?: 0) and 7
        val gridColor = Color.White.copy(alpha = 0.08f)
        for (i in 1..5) {
            val x = size.width * (i / 6f)
            val y = size.height * (i / 6f)
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val cr = Offset(size.width - 54f, size.height - 54f)
        drawCircle(Color.White.copy(alpha = 0.14f), 28f, cr, style = Stroke(2f))
        drawCircle(Color.White.copy(alpha = 0.28f), 14f, cr, style = Stroke(1.2f))
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x, cr.y - 26f), Offset(cr.x, cr.y + 26f), 2.2f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x - 26f, cr.y), Offset(cr.x + 26f, cr.y), 2.2f)

        val dash = dashRing[dashSlot]
        world.links.forEach { link ->
            val a = regionById[link.fromRegionId] ?: return@forEach
            val b = regionById[link.toRegionId] ?: return@forEach
            val pa = resolvedNormalizedCenters[a.id] ?: Offset(a.atlasX, a.atlasY)
            val pb = resolvedNormalizedCenters[b.id] ?: Offset(b.atlasX, b.atlasY)
            drawLine(
                color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                start = Offset(pa.x * size.width, pa.y * size.height),
                end = Offset(pb.x * size.width, pb.y * size.height),
                strokeWidth = 4f,
                pathEffect = dash
            )
        }

        // Animated sailing ferry boats along overview sea lanes (reusing scratchHull)
        val ferries = WorldSimulationEngine.computeOverviewFerries(world, clock.hour, animPhase)
        ferries.forEach { v ->
            val fx = v.curX * size.width
            val fy = v.curY * size.height
            rotate(degrees = v.headingDeg, pivot = Offset(fx, fy)) {
                scratchHull.reset()
                scratchHull.moveTo(fx + 10f, fy)
                scratchHull.lineTo(fx - 7f, fy - 5f)
                scratchHull.lineTo(fx - 9f, fy)
                scratchHull.lineTo(fx - 7f, fy + 5f)
                scratchHull.close()
                drawPath(scratchHull, Color.White)
                drawPath(scratchHull, Color(0xFF0284C7), style = Stroke(2f))
                drawCircle(Color(0xFFE11D48), 2.6f, Offset(fx - 1f, fy))
            }
        }
    }
}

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
    onResetGroupNames: () -> Unit = {},
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null
) {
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
        ChunkedAtlasRenderer.applyBudget(perfProfile.maxChunkCacheBytes)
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
    val context = LocalContext.current
    val streamScope = rememberCoroutineScope()
    var chunkRevision by remember(region.id) { mutableIntStateOf(0) }
    var visibleChunkCoords by remember(region.id) { mutableStateOf<List<ChunkCoord>>(emptyList()) }
    val inFlightChunkKeys = remember(region.id, region.seed, activeLayer, darkTheme) { HashSet<String>() }
    val liveActorPhase = remember(region.id) { mutableFloatStateOf(0f) }
    var activeSeason by remember(region.id, clock.dayCount) {
        mutableStateOf(com.example.domain.WorldSeason.forDay(clock.dayCount))
    }

    val foamEnabled = artStyle == AtlasArtStyle.PIXEL_DS && perfProfile.enableFoamFrames && perfProfile.enableLiveLoop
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

    val regionPinSig = remember(regionPins) {
        regionPins.fold(regionPins.size) { acc, p -> (acc * 31) xor (p.tileX * 73 + p.tileY * 131 + p.category.ordinal) }
    }
    LaunchedEffect(region.id, region.seed, activeLayer, activeDerivedLayer, activeLod, darkTheme, perfProfile, visibleChunkCoords, regionPins.size, regionPinSig, artStyle, activeSeason, clock.timeOfDay) {
        if (visibleChunkCoords.isEmpty()) return@LaunchedEffect
        val rgb565 = perfProfile.useRgb565Chunks
        for (cc in visibleChunkCoords) {
            val key = ChunkedAtlasRenderer.keyFor(
                region = region, layer = activeLayer, coord = cc, lod = activeLod,
                pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                foamFrame = 0, allowNightWindowGlow = perfProfile.allowNightWindowGlow,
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
            val foamSnapshot = if (foamEnabled) foamFrame else 0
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

    // Multi-team persistent Atlas tokens (every saved team gets its own symbol, color & parked tile)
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
    LaunchedEffect(region.id, gmView, darkTheme, perfProfile.fogCellPx) {
        pooledFog.syncFull(workingRegion, gmView, darkTheme)
        fogRevision++
    }
    val exploredPct = remember(region.id, fogRevision) {
        FogMask.exploredPercent(localFog, region.width * region.height)
    }

    // Dynamic living world weather & rotating mass outbreaks
    val effectiveWeather = remember(region.id, clock.hour, clock.dayCount, clock.lockedWeather) {
        WorldSimulationEngine.weatherForRegion(region, clock.hour, clock.dayCount, clock.lockedWeather)
    }
    val outbreaks = remember(region.id, clock.hour / 6, clock.dayCount, allPokemon.size, world.allowedGenerations) {
        WorldSimulationEngine.computeOutbreaks(world, region, clock.hour, clock.dayCount, allPokemon)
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

    // Connected Biome Habitat Zones (computed once per region & cached)
    val ecologyMap = remember(region.id, region.seed, allPokemon.size, world.allowedGenerations) {
        HabitatZoneEngine.getOrBuild(workingRegion, allPokemon, world.allowedGenerations)
    }

    // Live Roamer Alert state (surface top pill when weather/time aligns or party draws near)
    var showHabitatZones by remember { mutableStateOf(false) }
    var dismissedAlertId by remember(region.id, clock.hour / 3, effectiveWeather) { mutableStateOf<String?>(null) }
    val activeRoamersForAlerts = remember(region.id, clock.hour, effectiveWeather, allPokemon.size, world.allowedGenerations, ecologyMap) {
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
    var pendingFocusTile by remember(region.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastRoll by remember(region.id) { mutableStateOf<RolledEncounter?>(null) }
    var rollCounter by remember(region.id) { mutableLongStateOf(1L) }
    var dossierPin by remember(region.id) { mutableStateOf<TtrpgPin?>(null) }
    var editingPin by remember(region.id) { mutableStateOf<Pair<TtrpgPin, Boolean>?>(null) }
    var activeDungeon by remember(region.id) { mutableStateOf<GeneratedDungeon?>(null) }
    var activeTownPin by remember(region.id) { mutableStateOf<TtrpgPin?>(null) }
    var showChronicle by remember(region.id) { mutableStateOf(false) }
    var showPainter by remember(region.id) { mutableStateOf(false) }
    var paintTool by remember(region.id) { mutableStateOf(com.example.domain.MapPaintTool.RAISE_LAND) }
    var paintBiome by remember(region.id) { mutableStateOf(TtrpgBiome.GRASSLAND) }
    var paintRadius by remember(region.id) { mutableIntStateOf(1) }
    var paintRevision by remember(region.id) { mutableIntStateOf(painterOverride?.revision ?: 0) }
    val painterSession = remember(region.id) {
        com.example.domain.MapPainterSession(region.width, region.height)
    }
    var inspectedActor by remember(region.id) { mutableStateOf<LivingActorInspection?>(null) }

    LaunchedEffect(painterOverride?.regionId, painterOverride?.revision) {
        if (painterOverride != null) {
            if (com.example.domain.MapPainterSession.applyOverride(region, painterOverride)) {
                paintRevision = painterOverride.revision
            }
        }
    }
    LaunchedEffect(paintRevision) {
        if (paintRevision > 0) {
            ChunkedAtlasRenderer.invalidateRegion(region.id)
            RegionBitmapRenderer.invalidateRegion(region.id)
            chunkRevision++
            if (activeLayer == AtlasMapLayer.SURFACE) {
                fallbackBitmap = RegionBitmapRenderer.renderOpaqueBaseCached(region, darkTheme)
                miniMapBitmap = RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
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
        if (pooledFog.needsFullSync(gmView, darkTheme)) {
            pooledFog.syncFull(updated, gmView, darkTheme)
        } else {
            pooledFog.repaintDirty(updated, minX, minY, maxX, maxY)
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
            pendingFocusTile = token.tileX to token.tileY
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
        // Unified Slim Command Bar (less clutter, maximum map canvas)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
                .padding(horizontal = 4.dp, vertical = 2.dp),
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
                    color = if (gmView) TacticalAmber else TacticalEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Compact Layer Switcher Chip (Surface / Sky / Underground)
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (activeLayer) {
                        AtlasMapLayer.SKY -> ScannerCyan.copy(alpha = 0.16f)
                        AtlasMapLayer.UNDERGROUND -> TacticalAmber.copy(alpha = 0.16f)
                        AtlasMapLayer.SURFACE -> TacticalPanel
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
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
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                    }
                }
                DropdownMenu(expanded = showLayerMenu, onDismissRequest = { showLayerMenu = false }) {
                    AtlasMapLayer.entries.forEach { lyr ->
                        DropdownMenuItem(
                            text = { Text(lyr.label, fontWeight = if (activeLayer == lyr) FontWeight.Bold else FontWeight.Normal) },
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
                        shape = RoundedCornerShape(8.dp),
                        color = SensorCrimson,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)
                    ) {
                        Text(
                            "$activeQuestCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = DarkInk,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            // Overflow Menu (Directory, Filter Strip, GM View, Reset Zoom, Eco Mode)
            Box {
                IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("atlas_overflow_menu_btn")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More map options", tint = SlateMuted)
                }
                DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Search Directory") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showDirectory = true }
                    )
                    DropdownMenuItem(
                        text = { Text(if (showFilterStrip) "Hide Pin Filters" else "Show Pin Filters") },
                        leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showFilterStrip = !showFilterStrip }
                    )
                    DropdownMenuItem(
                        text = { Text("Species Finder") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ScannerCyan) },
                        onClick = { showOverflowMenu = false; showSpeciesFinder = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Season: ${activeSeason.displayName} (tap to cycle)") },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TacticalAmber) },
                        onClick = {
                            activeSeason = activeSeason.next()
                            onShowMessage("${activeSeason.displayName}: ${activeSeason.ecologyNote}")
                            showOverflowMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (showHabitatZones) "Hide Habitat Borders" else "Show Habitat Borders") },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TacticalEmerald) },
                        onClick = { showOverflowMenu = false; showHabitatZones = !showHabitatZones }
                    )
                    DropdownMenuItem(
                        text = { Text(if (gmView) "Switch to Player View" else "Switch to GM View") },
                        leadingIcon = { Icon(if (gmView) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onToggleGmView() }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Zoom") },
                        leadingIcon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null) },
                        onClick = { showOverflowMenu = false; scale = 1f; pan = Offset.Zero }
                    )
                    DropdownMenuItem(
                        text = { Text("Style: ${artStyle.shortLabel} (tap to toggle)") },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ScannerCyan) },
                        onClick = {
                            val next = artStyle.next()
                            onUpdateArtStyle(next)
                            onShowMessage("Map style: ${next.label}")
                            showOverflowMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Perf & Style: ${perfProfile.effectiveTierName}") },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, tint = TacticalEmerald) },
                        onClick = { showOverflowMenu = false; showPerfDialog = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Journal & Groups") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, tint = TacticalAmber) },
                        onClick = { showOverflowMenu = false; showChronicle = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Reroll Names") },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ScannerCyan) },
                        onClick = { showOverflowMenu = false; onRerollWorldNames() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (showPainter) "Close Map Painter" else "Map Painter") },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TacticalAmber) },
                        onClick = { showOverflowMenu = false; showPainter = !showPainter }
                    )
                    DropdownMenuItem(
                        text = { Text("Town Map") },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = ScannerCyan) },
                        onClick = {
                            showOverflowMenu = false
                            activeTownPin = regionPins.firstOrNull {
                                it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.CITY || it.category == TtrpgPinCategory.PORT
                            } ?: regionPins.firstOrNull()
                            if (activeTownPin == null) onShowMessage("No towns in this region yet.")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export Crisp PNG Map") },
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
                }
            }
        }

        // Docked GM Map Painter Toolbar
        AnimatedVisibility(visible = showPainter && activeLayer == AtlasMapLayer.SURFACE) {
            AtlasMapPainterBar(
                activeTool = paintTool,
                paintBiome = paintBiome,
                brushRadius = paintRadius,
                canUndo = painterSession.canUndo,
                canRedo = painterSession.canRedo,
                onSelectTool = { paintTool = it },
                onSelectBiome = { paintBiome = it },
                onCycleRadius = { paintRadius = (paintRadius + 1) % 3 },
                onUndo = {
                    val dirty = painterSession.undo(region)
                    if (dirty.isNotEmpty()) paintRevision++
                },
                onRedo = {
                    val dirty = painterSession.redo(region)
                    if (dirty.isNotEmpty()) paintRevision++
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
                },
                onClose = { showPainter = false },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Collapsible Layer Filter Chips (hidden by default for clean canvas!)
        AnimatedVisibility(visible = showFilterStrip && activeLayer == AtlasMapLayer.SURFACE) {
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
        AnimatedVisibility(visible = toolMode == AtlasToolMode.FOG && gmView) {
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
        AnimatedVisibility(visible = toolMode == AtlasToolMode.PIN) {
            Box(modifier = Modifier.fillMaxWidth().background(SensorCrimson.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any tile to drop a custom GM pin.", style = MaterialTheme.typography.labelMedium, color = SensorCrimson, fontWeight = FontWeight.SemiBold)
            }
        }
        AnimatedVisibility(visible = toolMode == AtlasToolMode.TRAVEL && activePlan == null) {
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
                val dw = baseDrawW * targetScale
                val dh = baseDrawH * targetScale
                scale = targetScale
                pan = Offset(
                    -((tx + 0.5f) / region.width - 0.5f) * dw,
                    -((ty + 0.5f) / region.height - 0.5f) * dh
                )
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
                val target = pendingFocusTile ?: return@LaunchedEffect
                focusTile(target.first, target.second, 2.2f)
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

            // Up-to-date gesture state refs eliminate stale closures during fast pinch/pan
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

            // Layer 1 & 2: Opaque Full-Region Base + Seamless Edge-Snapped Chunks + Dirty-Rect Fog
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(region.id, viewW, viewH) {
                        detectTransformGestures { centroid, gesturePan, zoomChange, _ ->
                            val curScale = latestScale
                            val curPan = latestPan
                            val newScale = (curScale * zoomChange).coerceIn(1f, 6.5f)
                            val appliedZoom = newScale / curScale
                            val nextPan = (curPan - centroid) * appliedZoom + centroid + gesturePan
                            val maxPanX = (baseDrawW * (newScale - 1f) * 0.65f) + viewW * 0.25f
                            val maxPanY = (baseDrawH * (newScale - 1f) * 0.65f) + viewH * 0.25f
                            scale = newScale
                            pan = Offset(nextPan.x.coerceIn(-maxPanX, maxPanX), nextPan.y.coerceIn(-maxPanY, maxPanY))
                        }
                    }
                    .pointerInput(region.id, visiblePins, toolMode, fogRevealMode, fogBrushRadius, partyX, partyY, outbreaks, rulerPoints, ecologyMap, showPainter, paintTool, paintBiome, paintRadius, localFog, activeLayer, workingRegion, world, allPokemon, teamTokens, selectedTeamId) {
                        detectTapGestures { tap ->
                            val curLeft = latestImgLeft
                            val curTop = latestImgTop
                            val curTileW = latestTileW
                            val curTileH = latestTileH
                            val curLayer = latestLayer
                            val curHour = latestClockHour
                            val curWeather = latestWeather
                            val curGm = latestGmView
                            val phase = liveActorPhase.floatValue
                            val tx = ((tap.x - curLeft) / curTileW).toInt()
                            val ty = ((tap.y - curTop) / curTileH).toInt()
                            if (showPainter && curLayer == AtlasMapLayer.SURFACE && region.inBounds(tx, ty)) {
                                val dirty = painterSession.applyStroke(region, tx, ty, paintRadius, paintTool, paintBiome)
                                if (dirty.isNotEmpty()) {
                                    paintRevision++
                                    onShowMessage("Painted ${paintTool.label} at ($tx,$ty)")
                                }
                                return@detectTapGestures
                            }
                            when (toolMode) {
                                AtlasToolMode.FOG -> {
                                    if (curGm && region.inBounds(tx, ty)) {
                                        val next = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, fogBrushRadius, fogRevealMode)
                                        commitExplorationDirty(
                                            next, partyX, partyY,
                                            tx - fogBrushRadius - 1, ty - fogBrushRadius - 1,
                                            tx + fogBrushRadius + 1, ty + fogBrushRadius + 1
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
                                        onShowMessage("Selected $tName (${hitToken.symbol.displayName})")
                                        return@detectTapGestures
                                    }
                                    if (region.inBounds(tx, ty)) {
                                        val plan = WorldTravelPlanner.planRoute(workingRegion, partyX, partyY, tx, ty)
                                        if (plan != null) {
                                            activePlan = plan
                                            planStepIdx = 0
                                        } else onShowMessage("No reachable path to that tile.")
                                    }
                                }
                                AtlasToolMode.RULER -> {
                                    if (region.inBounds(tx, ty)) {
                                        rulerPoints = rulerPoints + RulerPoint(tx, ty)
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
                                        onShowMessage("Selected $tName (${hitToken.symbol.displayName})")
                                        return@detectTapGestures
                                    }
                                    // 1. Check outbreak tap (Surface only)
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val hitOb = outbreaks.firstOrNull { ob ->
                                            val ox = curLeft + (ob.tileX + 0.5f) * curTileW
                                            val oy = curTop + (ob.tileY + 0.5f) * curTileH
                                            hypot((tap.x - ox).toDouble(), (tap.y - oy).toDouble()) <= 40.0
                                        }
                                        if (hitOb != null && (curGm || workingRegion.isExplored(hitOb.tileX, hitOb.tileY))) {
                                            inspectedActor = LivingActorInspection.Outbreak(hitOb)
                                            return@detectTapGestures
                                        }
                                    }
                                    // 2. Check live Roaming Legendary tap using EXACT rendered phase
                                    if (curLayer == AtlasMapLayer.SURFACE && curGm) {
                                        val roamers = WorldSimulationEngine.computeRoamers(world, workingRegion, curHour, phase, allPokemon, curWeather, ecologyMap)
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
                                        val hit = visiblePins.minByOrNull { pin ->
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
                                        val ferries = WorldSimulationEngine.computeRegionFerries(region, regionPins, curHour, phase)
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
                            foamFrame = activeFoam, pinSignature = regionPinSig
                        )
                        // Fallback to frame 0 during brief 2-frame foam transitions so no chunk flickers!
                        val chunkImg = ChunkedAtlasRenderer.getIfCached(key)
                            ?: (if (activeFoam == 1) {
                                ChunkedAtlasRenderer.getIfCached(
                                    ChunkedAtlasRenderer.keyFor(
                                        region = region, layer = activeLayer, coord = cc, lod = activeLod,
                                        pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                                        artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                                        foamFrame = 0, pinSignature = regionPinSig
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
                if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0) {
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
                teamNamesById = teamNamesById
            )

            // Floating HUD: Pixel Compass Rose + Dynamic Scale Bar (shifts right when D-pad is active)
            val dpadVisible = manualControlEnabled && activePlan == null && toolMode != AtlasToolMode.RULER
            CompassRoseAndScaleBar(
                tileScreenPx = tileW,
                artStyle = artStyle,
                modifier = if (dpadVisible) {
                    Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 10.dp)
                } else {
                    Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 74.dp)
                }
            )

            // Floating HUD Top-Left: Mini-Map (compact, single corner widget — no duplicate clock pill!)
            AtlasMiniMap(
                previewBitmap = miniMapBitmap,
                fogBitmap = if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0) pooledFog.imageBitmap else null,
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
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                teamTokens = teamTokens,
                selectedTeamId = selectedTeamId
            )

            // Live Roamer Sighting Alert Pill (top-right, 1-tap focus to live roamer location)
            if (activeLayer == AtlasMapLayer.SURFACE && topRoamerAlert != null) {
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
                        val plan = WorldTravelPlanner.planRoute(workingRegion, partyX, partyY, dest.x, dest.y)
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
                                        "Cost ${String.format("%.1f", plan.totalMoveCost)} · ${plan.dangerRating}${if (plan.usesWater) " · Sea Crossing" else ""}",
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
                        if (!freeRoamFly && targetBiome.isWater) {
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
        if ((manualControlEnabled || teamTokens.size > 1) && teamTokens.isNotEmpty()) {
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
                                val isSel = tok.teamId == selectedTeamId
                                val tokCol = Color(tok.colorArgb)
                                val rawName = teamNamesById[tok.teamId] ?: "PARTY"
                                val label = if (rawName.length > 10) rawName.take(9) + "…" else rawName
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = if (isSel) tokCol.copy(alpha = 0.24f) else TacticalPanel,
                                    border = androidx.compose.foundation.BorderStroke(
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
                                        modifier = Modifier.height(44.dp).padding(horizontal = 8.dp),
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
                        // Pinned DS color & symbol cyclers for the active team token
                        selectedTeamToken?.let { activeTok ->
                            val symTint = TacticalAmber
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { cycleSelectedTokenColor() }
                                    .testTag("atlas_cycle_color_btn")
                            ) {
                                Row(
                                    modifier = Modifier.height(44.dp).padding(horizontal = 7.dp),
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
                                border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { cycleSelectedTokenSymbol() }
                                    .testTag("atlas_cycle_symbol_btn")
                            ) {
                                Row(
                                    modifier = Modifier.height(44.dp).padding(horizontal = 7.dp),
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
        Surface(color = TacticalSurface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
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
                val updated = questStatuses.toMutableMap()
                updated[q.id] = nextStatus
                questStatuses = updated
                onUpdateWorldNotes(RegionalQuestEngine.encodeIntoWorldNotes(world.gmNotes, updated))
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
                pendingFocusTile = q.targetX to q.targetY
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
                    pendingFocusTile = p.tileX to p.tileY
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
                pendingFocusTile = dx to dy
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
            onDismiss = { inspectedTile = null }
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
                        pendingFocusTile = z.centroidX.toInt() to z.centroidY.toInt()
                        onShowMessage("Found ${p.displayName} in ${hit.totalHits} habitat/spot(s)")
                    }
                    hit.matchingShrines.isNotEmpty() -> {
                        val s = hit.matchingShrines.first()
                        pendingFocusTile = s.tileX to s.tileY
                        onShowMessage("${p.displayName} shrine located at ${s.title}")
                    }
                    hit.matchingRoamers.isNotEmpty() -> {
                        val r = hit.matchingRoamers.first()
                        pendingFocusTile = r.tileX to r.tileY
                        onShowMessage("${p.displayName} is roaming nearby!")
                    }
                    else -> onShowMessage("No sightings of ${p.displayName} in ${region.name}")
                }
            },
            onClearFilter = { finderPokemon = null },
            onDismiss = { showSpeciesFinder = false }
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
        PinEditorDialog(
            initialPin = pin,
            isNew = isNew,
            onSave = { updated -> onUpsertPin(updated); editingPin = null },
            onDelete = if (!isNew) { { onDeletePin(pin.id); editingPin = null } } else null,
            onOpenPokemon = { id -> editingPin = null; onOpenPokemonDossier(id) },
            onBattlePokemon = { id, lv -> editingPin = null; onSendEncounterToArena(id, lv, effectiveWeather) },
            onExploreDungeon = if (canExplore) {
                {
                    editingPin = null
                    activeDungeon = DungeonGenerator.generateDungeon(pin, workingRegion, allPokemon, world.allowedGenerations)
                }
            } else null,
            onDismiss = { editingPin = null }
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
        onGrantDollars = onGrantDollars
    )
}
