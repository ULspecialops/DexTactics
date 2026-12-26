package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AtlasOverviewMode
import com.example.domain.MigrationRouteSnapshot
import com.example.domain.PlanetarySettings
import com.example.domain.RegionWeather
import com.example.domain.ResolvedPerfProfile
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.WorldClockState
import com.example.domain.WorldSimulationEngine
import com.example.ui.components.TacticalPanelCard
import com.example.ui.map.RegionBitmapRenderer
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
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
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Extracted World Library & Multi-Region Overview screens (flat chart + 3D globe host).
 * Keeps AtlasScreen leaner for faster incremental builds and cleaner Compose scoping.
 */
@Composable
internal fun WorldLibraryView(
    worlds: List<TtrpgWorld>,
    onGenerateClick: () -> Unit,
    onImportClick: () -> Unit,
    onOpenWorld: (String) -> Unit,
    onExportWorld: (TtrpgWorld) -> Unit,
    onDeleteWorld: (String) -> Unit
) {
    var pendingDeleteWorld by remember { mutableStateOf<TtrpgWorld?>(null) }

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
                shape = RoundedCornerShape(3.dp),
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
                                            fontFamily = IbmPlexMonoFontFamily
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onExportWorld(world) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Upload, contentDescription = "Export atlas JSON", tint = ScannerCyan)
                                }
                                IconButton(
                                    onClick = { pendingDeleteWorld = world },
                                    modifier = Modifier.size(48.dp).testTag("atlas_delete_world_btn_${world.id}")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete world", tint = SensorCrimson)
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                world.regions.forEach { r ->
                                    key(r.id) {
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(TacticalPanel).padding(horizontal = 8.dp, vertical = 4.dp)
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

    pendingDeleteWorld?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWorld = null },
            modifier = Modifier.border(1.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            containerColor = TacticalSurface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(4.dp),
            titleContentColor = IceWhite,
            textContentColor = SlateLight,
            title = {
                Text(
                    "Delete World?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IceWhite
                )
            },
            text = {
                Text(
                    "Permanently delete \"${target.name}\" (${target.regions.size} regions, ${target.pins.size} pins)? This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteWorld = null
                        onDeleteWorld(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SensorCrimson,
                        contentColor = DarkInk
                    ),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp).testTag("atlas_delete_world_confirm_btn")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingDeleteWorld = null },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel", color = IceWhite)
                }
            }
        )
    }
}

@Composable
internal fun WorldAtlasOverview(
    world: TtrpgWorld,
    clock: WorldClockState,
    gmView: Boolean,
    darkTheme: Boolean,
    perfProfile: ResolvedPerfProfile,
    reducedMotion: Boolean,
    globeResolutionOverride: Int,
    planetSettings: PlanetarySettings?,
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
    migrationSnapshot: MigrationRouteSnapshot? = null,
    onOpenPokemonDossier: (Int) -> Unit = {},
    onMigrationInspected: (String) -> Unit = {},
    chromeCollapsed: Boolean = false,
    onToggleChromeCollapsed: (Boolean) -> Unit = {}
) {
    var showClockDialog by remember { mutableStateOf(false) }
    var previews by remember(world.id, darkTheme) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(world.id, darkTheme, overviewMode) {
        if (overviewMode == AtlasOverviewMode.FLAT) {
            previews = withContext(Dispatchers.Default) {
                buildMap(world.regions.size) {
                    world.regions.forEach { r ->
                        put(r.id, RegionBitmapRenderer.renderPreviewCached(r, darkTheme))
                    }
                }
            }
        }
    }

    val weatherByRegion = remember(world.regions, clock.hour, clock.dayCount, clock.lockedWeather) {
        buildMap(world.regions.size) {
            world.regions.forEach { r ->
                put(r.id, WorldSimulationEngine.weatherForRegion(r, clock.hour, clock.dayCount, clock.lockedWeather))
            }
        }
    }
    val firstWeather = world.regions.firstOrNull()?.let { weatherByRegion[it.id] } ?: RegionWeather.CLEAR

    val pinCountsByRegion = remember(world.pins, gmView) {
        val map = HashMap<String, Int>(world.regions.size)
        for (p in world.pins) {
            if (gmView || p.discovered) {
                map[p.regionId] = (map[p.regionId] ?: 0) + 1
            }
        }
        map
    }
    val secretCountsByRegion = remember(world.pins) {
        val map = HashMap<String, Int>(world.regions.size)
        for (p in world.pins) {
            if (p.category.secretByDefault) {
                map[p.regionId] = (map[p.regionId] ?: 0) + 1
            }
        }
        map
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !chromeCollapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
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
                val density = LocalDensity.current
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
                    val normalizedCenters = remember(resolvedCenters, wPx, hPx) {
                        resolvedCenters.mapValues { (_, pt) -> Offset(pt.x / wPx, pt.y / hPx) }
                    }

                    if (clock.timeOfDay.tintAlpha > 0f) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Color(clock.timeOfDay.tintArgb).copy(alpha = clock.timeOfDay.tintAlpha * 0.42f))
                        )
                    }

                    OverviewLinksOverlay(
                        world = world,
                        clock = clock,
                        enableLiveLoop = perfProfile.enableLiveLoop && !reducedMotion,
                        resolvedNormalizedCenters = normalizedCenters
                    )

                    val nodeCardBg = remember(darkTheme) {
                        if (darkTheme) Color(0xEE111827) else Color(0xF6FFFFFF)
                    }
                    world.regions.forEach { region ->
                        key(region.id) {
                            val pinCount = pinCountsByRegion[region.id] ?: 0
                            val secretCount = secretCountsByRegion[region.id] ?: 0
                            val regionWeather = weatherByRegion[region.id] ?: RegionWeather.CLEAR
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
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = TacticalSurface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, ScannerCyan.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                                .clip(RoundedCornerShape(3.dp))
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
                        key(region.id) {
                            OutlinedButton(
                                onClick = { onOpenRegion(region.id) },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${region.name} (${region.exploredPercent()}%)", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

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

    repeat(36) {
        var moved = false
        for (i in regions.indices) {
            for (j in i + 1 until regions.size) {
                val dx = xs[j] - xs[i]
                val dy = ys[j] - ys[i]
                val overlapX = reqDx - abs(dx)
                val overlapY = reqDy - abs(dy)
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

    var stillOverlapping = false
    for (i in regions.indices) {
        for (j in i + 1 until regions.size) {
            if (abs(xs[j] - xs[i]) < cardWpx * 0.92f &&
                abs(ys[j] - ys[i]) < cardHpx * 0.92f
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

/** Isolated GPU-layered animation leaf composable with zero per-frame color/path allocations. */
@Composable
private fun OverviewLinksOverlay(
    world: TtrpgWorld,
    clock: WorldClockState,
    enableLiveLoop: Boolean = true,
    resolvedNormalizedCenters: Map<String, Offset> = emptyMap()
) {
    val animPhaseState: State<Float>?
    val dashSlotState: State<Float>?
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
    val dashRing = remember {
        Array(8) { i -> PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -(i * 3f)) }
    }
    val scratchHull = remember { Path() }
    val gridColor = remember { Color.White.copy(alpha = 0.08f) }
    val compassOuter = remember { Color.White.copy(alpha = 0.14f) }
    val compassInner = remember { Color.White.copy(alpha = 0.28f) }
    val compassCross = remember { Color.White.copy(alpha = 0.45f) }
    val linkColor = remember { Color(0xFFFDE68A).copy(alpha = 0.85f) }
    val ferryBorder = remember { Color(0xFF0284C7) }
    val ferryBeacon = remember { Color(0xFFE11D48) }

    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
        val animPhase = animPhaseState?.value ?: 0.25f
        val dashSlot = (dashSlotState?.value?.toInt() ?: 0) and 7
        for (i in 1..5) {
            val x = size.width * (i / 6f)
            val y = size.height * (i / 6f)
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val cr = Offset(size.width - 54f, size.height - 54f)
        drawCircle(compassOuter, 28f, cr, style = Stroke(2f))
        drawCircle(compassInner, 14f, cr, style = Stroke(1.2f))
        drawLine(compassCross, Offset(cr.x, cr.y - 26f), Offset(cr.x, cr.y + 26f), 2.2f)
        drawLine(compassCross, Offset(cr.x - 26f, cr.y), Offset(cr.x + 26f, cr.y), 2.2f)

        val dash = dashRing[dashSlot]
        world.links.forEach { link ->
            val a = regionById[link.fromRegionId] ?: return@forEach
            val b = regionById[link.toRegionId] ?: return@forEach
            val pa = resolvedNormalizedCenters[a.id] ?: Offset(a.atlasX, a.atlasY)
            val pb = resolvedNormalizedCenters[b.id] ?: Offset(b.atlasX, b.atlasY)
            drawLine(
                color = linkColor,
                start = Offset(pa.x * size.width, pa.y * size.height),
                end = Offset(pb.x * size.width, pb.y * size.height),
                strokeWidth = 4f,
                pathEffect = dash
            )
        }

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
                drawPath(scratchHull, ferryBorder, style = Stroke(2f))
                drawCircle(ferryBeacon, 2.6f, Offset(fx - 1f, fy))
            }
        }
    }
}
