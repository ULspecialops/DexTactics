package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SearchIndexFtsEntity
import com.example.domain.AtlasRenderStats
import com.example.domain.EtymologyStyle
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetarySettings
import com.example.domain.RegionClimateBias
import com.example.domain.RemapPreview
import com.example.domain.ResolvedPerfProfile
import com.example.domain.TtrpgWorld
import com.example.ui.components.FieldSheet
import com.example.ui.components.LcdWell
import com.example.ui.components.copyPlainTextToClipboard
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * World Forge customization sheet with all planetary sliders/toggles, seed lock,
 * and deterministic DX2 share-code copy/import.
 */
@Composable
fun WorldForgeSheet(
    worldName: String,
    initialSettings: PlanetarySettings,
    onDismiss: () -> Unit,
    onPreviewApply: (PlanetarySettings) -> Unit,
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    var seed by remember { mutableStateOf(initialSettings.seed) }
    var seedLocked by remember { mutableStateOf(true) }
    var seaLevel by remember { mutableFloatStateOf(initialSettings.seaLevel) }
    var axialTilt by remember { mutableFloatStateOf(initialSettings.axialTiltDeg) }
    var continents by remember { mutableIntStateOf(initialSettings.continentCount) }
    var roughness by remember { mutableFloatStateOf(initialSettings.roughness) }
    var moons by remember { mutableIntStateOf(initialSettings.moonCount) }
    var tide by remember { mutableFloatStateOf(initialSettings.tideFactor) }
    var clouds by remember { mutableFloatStateOf(initialSettings.cloudDensity) }
    var conn8 by remember { mutableStateOf(initialSettings.connectivity == 8) }
    var splitSuper by remember { mutableStateOf(initialSettings.splitSuperContinents) }
    var polarIce by remember { mutableStateOf(initialSettings.polarIceWorld) }
    var style by remember { mutableStateOf(initialSettings.etymologyStyle) }
    var shareInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    val draft = PlanetarySettings(
        seed = seed,
        seaLevel = seaLevel,
        axialTiltDeg = axialTilt,
        continentCount = continents,
        roughness = roughness,
        moonCount = moons,
        tideFactor = tide,
        cloudDensity = clouds,
        connectivity = if (conn8) 8 else 4,
        splitSuperContinents = splitSuper,
        polarIceWorld = polarIce,
        etymologyStyle = style
    )
    val shareCode = draft.shareCode()

    FieldSheet(
        title = "Map Settings",
        subtitle = "World sliders and share codes for $worldName",
        accent = TacticalAmber,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LcdWell(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SHARE CODE", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
                        Text(shareCode, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ScannerCyan.copy(alpha = 0.2f),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, ScannerCyan, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                copyPlainTextToClipboard(context, "World Share Code", shareCode)
                                onCopyToast("Share code copied!")
                            }
                            .testTag("forge_copy_share_code_btn")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy share code", tint = ScannerCyan, modifier = Modifier.size(16.dp))
                            Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                        }
                    }
                }
            }

            // Seed lock + reroll
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (seedLocked) TacticalAmber.copy(alpha = 0.18f) else TacticalSurface,
                    modifier = Modifier
                        .weight(1f).height(48.dp)
                        .border(1.dp, if (seedLocked) TacticalAmber else TacticalBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { seedLocked = !seedLocked }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(if (seedLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (seedLocked) "Seed Locked" else "Seed Unlocked", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                }
                OutlinedButton(
                    onClick = { if (!seedLocked) seed = (seed * 6364136223846793005L + 1442695040888963407L) and 0x7FFFFFFFL else onCopyToast("Unlock seed first to reroll") },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reroll seed", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reroll", fontSize = 11.sp)
                }
            }

            ForgeSliderRow("Sea Level", "${(seaLevel * 100).roundToInt()}%", seaLevel, 0.10f..0.85f) { seaLevel = it }
            ForgeSliderRow("Axial Tilt", "${axialTilt.roundToInt()}°", axialTilt, 0f..45f) { axialTilt = it }
            ForgeSliderRow("Continents", "$continents", continents.toFloat(), 1f..8f) { continents = it.roundToInt().coerceIn(1, 8) }
            ForgeSliderRow("Roughness", "${(roughness * 100).roundToInt()}%", roughness, 0.15f..0.90f) { roughness = it }
            ForgeSliderRow("Cloud Cover", "${(clouds * 100).roundToInt()}%", clouds, 0f..1f) { clouds = it }
            ForgeSliderRow("Moons / Tide", "$moons · ${(tide * 100).roundToInt()}%", moons.toFloat(), 0f..3f) { moons = it.roundToInt().coerceIn(0, 3) }

            Text("Etymology Style", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EtymologyStyle.entries.forEach { st ->
                    val sel = style == st
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ScannerCyan.copy(alpha = 0.22f) else TacticalSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { style = st }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(st.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ScannerCyan else IceWhite)
                        }
                    }
                }
            }

            ForgeToggleRow("8-Way Land Connectivity", conn8) { conn8 = it }
            ForgeToggleRow("Split Super-Continents (>55%)", splitSuper) { splitSuper = it }
            ForgeToggleRow("Polar Ice World", polarIce) { polarIce = it }

            OutlinedTextField(
                value = shareInput,
                onValueChange = { shareInput = it; importError = null },
                label = { Text("Import DX2 Share Code", fontSize = 12.sp) },
                singleLine = true,
                isError = importError != null,
                supportingText = importError?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth()
            )
            if (shareInput.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val parsed = PlanetarySettings.parseShareCode(shareInput)
                        if (parsed != null) {
                            seed = parsed.seed; seaLevel = parsed.seaLevel; axialTilt = parsed.axialTiltDeg
                            continents = parsed.continentCount; roughness = parsed.roughness; clouds = parsed.cloudDensity
                            conn8 = parsed.connectivity == 8; splitSuper = parsed.splitSuperContinents
                            polarIce = parsed.polarIceWorld; style = parsed.etymologyStyle
                            shareInput = ""; onCopyToast("Share code loaded!")
                        } else {
                            importError = "Expected format: DX2-SEED-SEA-TILT-CONT-FLAGS-STYLE"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Load Share Code") }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onPreviewApply(draft) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("forge_preview_apply_btn")
            ) {
                Text("Preview & Apply Remap", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ForgeSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IceWhite)
            Text(valueText, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = TacticalAmber)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ForgeToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = IceWhite, fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Safe World Regeneration Remap Diff Sheet — protects campaign pins before committing planetary changes.
 */
@Composable
fun RegenerationRemapSheet(
    preview: RemapPreview,
    newSettings: PlanetarySettings,
    onDismiss: () -> Unit,
    onConfirmApply: () -> Unit
) {
    FieldSheet(
        title = "Regeneration Remap Preview",
        subtitle = "Spatial cell-overlap safety check before applying",
        accent = if (preview.requiresUserConfirmation) TacticalAmber else TacticalEmerald,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LcdWell(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "NEW CODE: ${newSettings.shareCode()}\n" +
                        "MATCHED REGIONS: ${preview.regionIdMapping.size}\n" +
                        "AUTO-REMAPPED PINS: ${preview.remappedPins.size}\n" +
                        "UNMAPPABLE PINS: ${preview.unmappablePins.size}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    color = SlateLight
                )
            }
            if (preview.unmappablePins.isNotEmpty()) {
                val warnColor = MaterialTheme.colorScheme.error
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = warnColor.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, warnColor, RoundedCornerShape(8.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(18.dp))
                            Text("${preview.unmappablePins.size} pin(s) landed in ocean", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                        }
                        preview.unmappablePins.take(5).forEach { pin ->
                            Text("• ${pin.title} (${pin.latDeg.roundToInt()}°, ${pin.lonDeg.roundToInt()}°)", fontSize = 11.sp, color = SlateLight)
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TacticalEmerald.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, TacticalEmerald, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        "All existing pins overlap valid land on the new planet.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = IceWhite,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Cancel")
                }
                Button(
                    onClick = onConfirmApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (preview.requiresUserConfirmation) TacticalAmber else TacticalEmerald,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("remap_confirm_apply_btn")
                ) {
                    Text("Apply Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Accessible TalkBack-friendly Region Directory list alternative to spinning the globe,
 * featuring biome symbols alongside colors and the Reduced Motion toggle.
 */
@Composable
fun RegionDirectorySheet(
    world: TtrpgWorld,
    reducedMotion: Boolean,
    onToggleReducedMotion: (Boolean) -> Unit,
    onEnterRegion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var sortByLevel by remember { mutableStateOf(false) }
    val sorted = remember(world.regions, sortByLevel) {
        if (sortByLevel) world.regions.sortedBy { it.minLevel }
        else world.regions.sortedBy { it.name }
    }
    val pinCountByRegion = remember(world.pins) {
        world.pins.groupingBy { it.regionId }.eachCount()
    }

    FieldSheet(
        title = "Region Directory",
        subtitle = "Accessible list view · ${world.regions.size} regions",
        accent = ScannerCyan,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TacticalSurface)
                    .border(1.dp, TacticalBorder, RoundedCornerShape(8.dp))
                    .clickable { onToggleReducedMotion(!reducedMotion) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(18.dp))
                    Text("Reduced Motion", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                }
                Switch(checked = reducedMotion, onCheckedChange = onToggleReducedMotion)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (!sortByLevel) ScannerCyan.copy(alpha = 0.22f) else TacticalSurface,
                    modifier = Modifier.weight(1f).height(48.dp)
                        .border(1.dp, if (!sortByLevel) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp)).clickable { sortByLevel = false }
                ) { Box(contentAlignment = Alignment.Center) { Text("Sort: A–Z", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite) } }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sortByLevel) ScannerCyan.copy(alpha = 0.22f) else TacticalSurface,
                    modifier = Modifier.weight(1f).height(48.dp)
                        .border(1.dp, if (sortByLevel) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp)).clickable { sortByLevel = true }
                ) { Box(contentAlignment = Alignment.Center) { Text("Sort: Level", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite) } }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sorted, key = { it.id }, contentType = { "directory_region_row" }) { reg ->
                    val pinCount = pinCountByRegion[reg.id] ?: 0
                    val symbol = when (reg.climate) {
                        RegionClimateBias.ALPINE -> "▲"
                        RegionClimateBias.TROPICAL -> "♣"
                        RegionClimateBias.ARID -> "◆"
                        RegionClimateBias.VOLCANIC -> "△"
                        RegionClimateBias.ARCHIPELAGO -> "≈"
                        RegionClimateBias.TEMPERATE -> "●"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TacticalSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .semantics {
                                contentDescription = "${reg.name}, ${reg.climate.label}, Levels ${reg.minLevel} to ${reg.maxLevel}, ${reg.exploredPercent()} percent explored, $pinCount pins. Tap to enter."
                            }
                            .clickable { onEnterRegion(reg.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(ScannerCyan.copy(alpha = 0.16f))
                            ) {
                                Text(symbol, fontSize = 15.sp, color = ScannerCyan, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reg.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${reg.climate.label} · Lv ${reg.minLevel}–${reg.maxLevel} · ${reg.exploredPercent()}% · $pinCount pins",
                                    fontSize = 11.sp, color = SlateMuted, maxLines = 1
                                )
                            }
                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = TacticalEmerald, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live Runtime Performance Diagnostics HUD & 5-second automated Spin Stress Benchmark.
 * All timings and memory stats come directly from Android runtime & FrameMetricsRingBuffer (never synthetic).
 */
@Composable
fun PerfDiagnosticsSheet(
    perfProfile: ResolvedPerfProfile,
    globeResolutionOverride: Int,
    benchmarkRunning: Boolean,
    showMiniHud: Boolean = false,
    onToggleMiniHud: (Boolean) -> Unit = {},
    onSelectResolution: (Int) -> Unit,
    onRunBenchmark: () -> Unit,
    onDismiss: () -> Unit,
    dbCounts: com.example.data.DiagnosticsDbCounts? = null
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var lastTrimFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(benchmarkRunning) {
        while (true) {
            delay(250L)
            tick++
        }
    }
    val snap = remember(tick) { AtlasRenderStats.globeMetrics.snapshot() }
    val memStats = remember(tick) {
        val rt = Runtime.getRuntime()
        val usedBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val maxBytes = rt.maxMemory().coerceAtLeast(1L)
        val heapPct = ((usedBytes * 100L) / maxBytes).toInt().coerceIn(0, 100)
        val nativeMb = android.os.Debug.getNativeHeapAllocatedSize() / (1024f * 1024f)
        val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val memInfo = android.app.ActivityManager.MemoryInfo()
        val lowMem = if (am != null) {
            runCatching { am.getMemoryInfo(memInfo); memInfo.lowMemory }.getOrDefault(false)
        } else false
        val cacheUsedMb = com.example.ui.map.ChunkedAtlasRenderer.cacheUsageBytes() / (1024f * 1024f)
        val cacheBudgetMb = com.example.ui.map.ChunkedAtlasRenderer.cacheBudgetBytes() / (1024f * 1024f)
        val dbMb = com.example.data.local.DexDatabase.dbTotalBytes(context) / (1024f * 1024f)
        Triple(
            "%.1f / %.0f MB (%d%%)".format(usedBytes / (1024f * 1024f), maxBytes / (1024f * 1024f), heapPct),
            "NAT: %.1f MB · LOW_MEM: %s".format(nativeMb, if (lowMem) "YES" else "NO"),
            "CACHE: %.2f / %.2f MB · DB+WAL: %.2f MB".format(cacheUsedMb, cacheBudgetMb, dbMb)
        )
    }

    FieldSheet(
        title = "Perf Diagnostics HUD",
        subtitle = "Measured live on this device · ${perfProfile.effectiveTierName} (${perfProfile.displayRefreshHz}Hz)",
        accent = TacticalEmerald,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LcdWell(modifier = Modifier.fillMaxWidth()) {
                val vramMb = AtlasRenderStats.glVramBytes / (1024f * 1024f)
                val dbLine = if (dbCounts != null) {
                    "\nDB v14: DEX ${dbCounts.dexIndexed} (${dbCounts.dexCached} cached) · TEAM ${dbCounts.teams} · GM ${dbCounts.gmCards} · INIT ${dbCounts.initiativeUnits}\n" +
                        "REG ${dbCounts.regions} · BDG ${dbCounts.badgesEarned} · NUZ ${dbCounts.nuzlockeRuns}/${dbCounts.nuzlockeEncounters} · SHN ${dbCounts.shinyHunts} · LG ${dbCounts.leagueNodes}\n" +
                        "CHR ${dbCounts.chronicleEntries} · FAC ${dbCounts.factions} · DNG ${dbCounts.dungeonSaves} · PNT ${dbCounts.painterOverrides} · FTS ${dbCounts.ftsRows}"
                } else {
                    ""
                }
                Text(
                    text = "GPU: ${AtlasRenderStats.glRendererName}\n" +
                        "VRAM: ${"%.2f".format(vramMb)} MB · BAKE: ${"%.0f".format(AtlasRenderStats.hdBakeMs)}ms · TRIMS: ${AtlasRenderStats.trimEventCount}\n" +
                        "HEAP: ${memStats.first}\n" +
                        "${memStats.second}\n" +
                        "${memStats.third}\n" +
                        "SAMPLES: ${snap.sampleCount} · OVER 16.7ms: ${snap.overBudgetCount}\n" +
                        "AVG: ${"%.2f".format(snap.avgMs)}ms · P50: ${"%.2f".format(snap.p50Ms)}ms\n" +
                        "P90: ${"%.2f".format(snap.p90Ms)}ms · P95: ${"%.2f".format(snap.p95Ms)}ms · P99: ${"%.2f".format(snap.p99Ms)}ms\n" +
                        "CHUNKS: ${AtlasRenderStats.totalChunksBuilt} · POOL REUSES: ${AtlasRenderStats.poolReuses} · IDLE SKIPS: ${AtlasRenderStats.skippedIdleFrames}" +
                        dbLine,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    color = SlateLight
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(TacticalSurface, RoundedCornerShape(3.dp))
                    .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Floating Mini-HUD", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    Text("Compact FPS & heap chip (2Hz, off = 0 cost)", fontSize = 10.sp, color = SlateMuted)
                }
                Switch(
                    checked = showMiniHud,
                    onCheckedChange = onToggleMiniHud,
                    modifier = Modifier.testTag("perf_mini_hud_switch")
                )
            }

            lastTrimFeedback?.let { feedback ->
                Text(
                    text = feedback,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 10.sp,
                    color = TacticalEmerald,
                    modifier = Modifier.testTag("perf_trim_feedback")
                )
            }

            Text("Globe Render Resolution (independent of 256×128 grid)", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
            val options = listOf(0 to "Auto", 64 to "64", 96 to "96", 128 to "128", 160 to "160", 224 to "224")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (px, label) ->
                    val sel = globeResolutionOverride == px
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (sel) TacticalEmerald.copy(alpha = 0.22f) else TacticalSurface,
                        modifier = Modifier.height(48.dp)
                            .border(1.dp, if (sel) TacticalEmerald else TacticalBorder, RoundedCornerShape(3.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onSelectResolution(px) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) TacticalEmerald else IceWhite)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val reclaimedBytes = com.example.DexTacticsApplication.trimAllCaches(hard = false)
                        lastTrimFeedback = if (reclaimedBytes >= 1024L * 1024L) {
                            "Trimmed %.2f MB from Atlas chunk cache + scratch pools.".format(reclaimedBytes / (1024f * 1024f))
                        } else {
                            "Trimmed ${reclaimedBytes / 1024L} KB from Atlas chunk cache + scratch pools."
                        }
                        tick++
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("perf_trim_caches_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Trim Caches", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        AtlasRenderStats.reset()
                        lastTrimFeedback = null
                        tick++
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("perf_reset_stats_btn")
                ) { Text("Reset Stats", fontSize = 11.sp, maxLines = 1) }
            }

            Button(
                onClick = onRunBenchmark,
                enabled = !benchmarkRunning,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("perf_run_benchmark_btn")
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (benchmarkRunning) "Running 5s Stress Test…" else "Run 5s Stress Test", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Optional floating 2Hz compact FPS + Java Heap % readout (zero overhead when hidden).
 */
@Composable
fun PerfMiniHudChip(
    onOpenFullHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            tick++
        }
    }
    val label = remember(tick) {
        val snap = AtlasRenderStats.globeMetrics.snapshot()
        val fps = if (snap.avgMs > 0.1f) (1000f / snap.avgMs).coerceAtMost(120f).roundToInt() else 0
        val rt = Runtime.getRuntime()
        val used = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val pct = ((used * 100L) / rt.maxMemory().coerceAtLeast(1L)).toInt().coerceIn(0, 100)
        if (fps > 0) "${fps}FPS · ${pct}%MEM" else "--FPS · ${pct}%MEM"
    }
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface.copy(alpha = 0.90f),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onOpenFullHud)
            .semantics { contentDescription = "Live performance monitor: $label. Tap to open full diagnostics." }
            .testTag("perf_mini_hud_chip")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .border(1.dp, TacticalEmerald.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = TacticalEmerald,
                maxLines = 1
            )
        }
    }
}

/**
 * Instant Room v9 FTS4 Global Search overlay across Pokémon, Moves, Abilities, Regions, and Pins.
 */
@Composable
fun GlobalFtsSearchSheet(
    onSearch: suspend (String, String) -> List<SearchIndexFtsEntity>,
    onSelectResult: (SearchIndexFtsEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ALL") }
    var results by remember { mutableStateOf<List<SearchIndexFtsEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query, category) {
        if (query.trim().length < 2) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(120L)
        results = onSearch(query, category)
        loading = false
    }

    FieldSheet(
        title = "Search",
        subtitle = "Offline FTS4 across Dex, Moves, Regions, Pins, GM Cards & Nuzlocke",
        accent = ScannerCyan,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ScannerCyan) },
                placeholder = { Text("Search Garchomp, Earthquake, Boss, Route…", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("fts_search_input")
            )
            val cats = listOf("ALL" to "All", "POKEMON" to "Dex", "REGION" to "Regions", "PIN" to "Pins", "MOVE" to "Moves", "GM_CARD" to "GM Cards", "NUZLOCKE" to "Nuzlocke")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cats.forEach { (key, label) ->
                    val sel = category == key
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) ScannerCyan.copy(alpha = 0.22f) else TacticalSurface,
                        modifier = Modifier.height(48.dp)
                            .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { category = key }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ScannerCyan else IceWhite)
                        }
                    }
                }
            }

            if (query.trim().length < 2) {
                Text("Type at least 2 letters to search instantly offline.", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(vertical = 12.dp))
            } else if (loading) {
                Text("Searching index…", fontSize = 12.sp, color = ScannerCyan, modifier = Modifier.padding(vertical = 12.dp))
            } else if (results.isEmpty()) {
                Text("No matches for \"$query\".", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(results, key = { it.docKey }) { hit ->
                        val catIcon = when (hit.category) {
                            "REGION" -> Icons.Rounded.Terrain
                            "PIN" -> Icons.Rounded.LocationOn
                            "MOVE" -> Icons.Rounded.WbSunny
                            else -> Icons.Rounded.Explore
                        }
                        val catColor = when (hit.category) {
                            "REGION" -> TacticalEmerald
                            "PIN" -> TacticalAmber
                            "POKEMON" -> ScannerCyan
                            "GM_CARD" -> SensorCrimson
                            "NUZLOCKE" -> TacticalAmber
                            else -> SlateLight
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TacticalSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TacticalBorder, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectResult(hit) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(catIcon, contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hit.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(hit.subtitle, fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(hit.category, fontFamily = IbmPlexMonoFontFamily, fontSize = 9.sp, color = catColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
