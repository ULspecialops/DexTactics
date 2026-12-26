package com.example.ui.screens

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.AtlasRenderStats
import com.example.domain.GlobeLayerMode
import com.example.domain.HdPlanetTextureBaker
import com.example.domain.HdPlanetTextureBundle
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCameraPreset
import com.example.domain.PlanetCoord
import com.example.domain.PlanetRegionPlacement
import com.example.domain.PlanetarySettings
import com.example.domain.ResolvedPerfProfile
import com.example.domain.TtrpgWorld
import com.example.domain.WorldClockState
import com.example.domain.WorldFrontsAndFactionsEngine
import com.example.domain.WorldSeason
import com.example.ui.components.FieldSheet
import com.example.ui.components.LcdWell
import com.example.ui.map.PlanetGlFrameState
import com.example.ui.map.PlanetGlTextureView
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Isolated vsync-driven camera state holder so 60–120 FPS spinning, zooming, clouds,
 * rings, and moon orbit NEVER trigger whole-screen Compose recompositions.
 */
@Stable
private class GlobeCameraHolder(
    initialYaw: Float = 0.45f,
    initialPitch: Float = -0.14f
) {
    @Volatile var yawRad: Float = initialYaw
    @Volatile var pitchRad: Float = initialPitch
    @Volatile var zoom: Float = 1.0f
    @Volatile var yawVel: Float = 0f
    @Volatile var targetYaw: Float? = null
    @Volatile var targetPitch: Float? = null
    @Volatile var timeSec: Float = 0f
    @Volatile var cloudPhase: Float = 0f
    @Volatile var moonAngle: Float = 0.85f
    @Volatile var arcPhase: Float = 0f
    @Volatile var isDragging: Boolean = false
    @Volatile var stressSpinActive: Boolean = false

    // Read ONLY inside lightweight overlay Canvas DrawScope so parents stay completely idle!
    var frameSignal by mutableIntStateOf(0)
    var frontIsA by mutableStateOf(true)
}

/**
 * Hardware-accelerated OpenGL ES 3D Planet Globe Overview (API 23–37+).
 *
 * - TextureView + GLSL ES 2.0 analytic raycast shader (zero blocky scaling, smooth anti-aliased limb)
 * - 1024×512 packed PBR-style textures (albedo+height, Sobel normals+specular+night-lights, clouds)
 * - Real-time Rayleigh/Mie atmosphere, sunset terminator, ocean glint, polar auroras,
 *   tilted shadow-cast planetary rings, orbiting cratered moon, & 3-layer parallax starfield
 * - Display-vsync Choreographer pacing (60 / 90 / 120 Hz) with zero idle CPU/GPU when paused
 * - Exact inverse-matrix tap picking aligned 1:1 with projected Compose labels & curved arcs
 * - Graceful automatic fallback to software renderer if EGL is unavailable
 */
@Composable
fun PlanetGlobeOverview(
    world: TtrpgWorld,
    clock: WorldClockState,
    darkTheme: Boolean,
    perfProfile: ResolvedPerfProfile,
    reducedMotion: Boolean,
    globeResolutionOverride: Int,
    planetSettings: PlanetarySettings?,
    isMigratedLegacy: Boolean,
    stressBenchmarkRequestId: Int,
    onStressBenchmarkDone: () -> Unit,
    onMigrateToPlanet: () -> Unit,
    onOpenRegion: (String) -> Unit,
    onOpenWorldForge: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenPerfHud: () -> Unit,
    migrationSnapshot: com.example.domain.MigrationRouteSnapshot? = null,
    onLocateSpecies: (Int) -> Unit = {},
    onMigrationInspected: (String) -> Unit = {},
    chromeCollapsed: Boolean = false,
    onRequestCollapseChrome: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val carouselState = rememberLazyListState()

    var layerMode by remember { mutableStateOf(GlobeLayerMode.BIOMES) }
    var showLayersSheet by remember { mutableStateOf(false) }

    // Hardware GL enabled by default; falls back seamlessly only if EGL init fails on an exotic host
    var useGlRenderer by remember { mutableStateOf(true) }
    var glViewRef by remember { mutableStateOf<PlanetGlTextureView?>(null) }

    // Bake HD PBR textures off the main thread using adaptive resolution for the resolved perf tier
    val (bakeW, bakeH) = remember(perfProfile.effectiveTierName) {
        HdPlanetTextureBaker.adaptiveBakeSize(perfProfile.effectiveTierName)
    }

    var hdBundle by remember(world.id) { mutableStateOf<HdPlanetTextureBundle?>(null) }
    var isBaking by remember(world.id) { mutableStateOf(true) }

    LaunchedEffect(
        world.id, world.seed, world.regions.size, world.pins.size,
        darkTheme, layerMode, planetSettings?.shareCode(), bakeW, bakeH
    ) {
        isBaking = true
        val startNs = System.nanoTime()
        val baked = withContext(Dispatchers.Default) {
            HdPlanetTextureBaker.bakeAsync(
                world = world,
                darkTheme = darkTheme,
                layerMode = layerMode,
                settingsOverride = planetSettings,
                width = bakeW,
                height = bakeH
            )
        }
        AtlasRenderStats.hdBakeMs = (System.nanoTime() - startNs) / 1_000_000f
        hdBundle = baked
        glViewRef?.setTextureBundle(baked)
        isBaking = false
    }

    // Fallback CPU texture only created if EGL fails
    val fallbackDiameter = remember(perfProfile.globeResolutionPx, globeResolutionOverride) {
        if (globeResolutionOverride > 0) globeResolutionOverride.coerceIn(64, 224)
        else perfProfile.globeResolutionPx.coerceIn(96, 160)
    }
    val fallbackTex = remember(useGlRenderer, world.id, world.seed, world.regions.size, darkTheme, layerMode, planetSettings?.shareCode()) {
        if (useGlRenderer) null else PlanetAtlasEngine.getOrBuildTexture(world, darkTheme, layerMode, planetSettings)
    }
    val fallbackLut = remember(useGlRenderer, fallbackDiameter) {
        if (useGlRenderer) null else PlanetAtlasEngine.getOrBuildLut(fallbackDiameter)
    }
    val fallbackPixels = remember(useGlRenderer, fallbackDiameter) {
        if (useGlRenderer) null else IntArray(fallbackDiameter * fallbackDiameter)
    }
    val fallbackBmpA = remember(useGlRenderer, fallbackDiameter) {
        if (useGlRenderer) null else Bitmap.createBitmap(fallbackDiameter, fallbackDiameter, Bitmap.Config.ARGB_8888)
    }
    val fallbackBmpB = remember(useGlRenderer, fallbackDiameter) {
        if (useGlRenderer) null else Bitmap.createBitmap(fallbackDiameter, fallbackDiameter, Bitmap.Config.ARGB_8888)
    }
    val fallbackImgA = remember(fallbackBmpA) { fallbackBmpA?.asImageBitmap() }
    val fallbackImgB = remember(fallbackBmpB) { fallbackBmpB?.asImageBitmap() }
    val fallbackInFlight = remember(useGlRenderer, fallbackDiameter) { AtomicBoolean(false) }
    val fallbackDrawJob = remember(useGlRenderer, fallbackDiameter) { AtomicReference<Job?>(null) }
    DisposableEffect(fallbackBmpA, fallbackBmpB) {
        onDispose {
            fallbackDrawJob.getAndSet(null)?.cancel()
            if (fallbackBmpA != null && !fallbackBmpA.isRecycled) fallbackBmpA.recycle()
            if (fallbackBmpB != null && !fallbackBmpB.isRecycled) fallbackBmpB.recycle()
        }
    }

    val camera = remember(world.id) { GlobeCameraHolder() }
    val glFrameState = remember(world.id) { PlanetGlFrameState() }

    // Discrete low-frequency UI state (read only on toolbar/sheets, never recomposes during spin)
    var selectedNumericReg by remember(world.id) { mutableIntStateOf(0) }
    var activePreset by remember(world.id) { mutableStateOf(PlanetCameraPreset.EQUATOR) }
    var activeSeason by remember(world.id) { mutableStateOf(WorldSeason.forDay(clock.dayCount)) }
    var showClouds by remember { mutableStateOf(true) }
    var showDayNight by remember { mutableStateOf(true) }
    var showCurrents by remember { mutableStateOf(true) }
    var showRings by remember { mutableStateOf(true) }
    var pixelScale by remember { mutableStateOf(3f) }
    var showMoon by remember { mutableStateOf(true) }
    var showMigrations by remember { mutableStateOf(true) }
    var showGraticule by remember { mutableStateOf(false) }
    var inspectedMigration by remember { mutableStateOf<com.example.domain.MigrationArc?>(null) }
    var inspectedEndemic by remember { mutableStateOf<com.example.domain.EndemicStampPin?>(null) }
    var hudLatDeg by remember(world.id) { mutableIntStateOf(8) }
    var hudLonDeg by remember(world.id) { mutableIntStateOf(26) }
    var isLifecycleActive by remember { mutableStateOf(true) }

    // Lifecycle-aware pause/resume so GL thread consumes ZERO battery in background!
    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleActive = true
                    glViewRef?.resumeRender()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isLifecycleActive = false
                    glViewRef?.pauseRender()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val placements = hdBundle?.placements ?: fallbackTex?.placements.orEmpty()
    val regionById = remember(world.regions) { world.regions.associateBy { it.id } }
    val placementByNumId = remember(placements) { placements.associateBy { it.numericRegionId } }
    val activeAtlas = hdBundle?.planetaryAtlas ?: fallbackTex?.planetaryAtlas

    val precomputedArcs = remember(activeAtlas) {
        val atlas = activeAtlas ?: return@remember emptyList()
        atlas.links.map { link ->
            val pts = ArrayList<Triple<Float, Float, Float>>(24)
            PlanetAtlasEngine.sampleGreatCircleArc(
                from = PlanetCoord(link.fromPort.latDeg, link.fromPort.lonDeg),
                to = PlanetCoord(link.toPort.latDeg, link.toPort.lonDeg),
                steps = 22,
                maxAltitude = if (link.isAirship) 0.16f else 0.045f,
                outCoords = pts
            )
            Triple(link.isAirship, "${link.distanceKm} km", pts)
        }
    }

    val arcDashRing = remember {
        Array(8) { i -> PathEffect.dashPathEffect(floatArrayOf(9f, 7f), -(i * 4f)) }
    }
    val scratchArcPath = remember { Path() }
    val livingSnapshotCache = remember { com.example.domain.AtlasLivingSnapshotCache() }

    // Load bundled IBM Plex Mono / Rubik typefaces for crisp cohesive pill labels!
    val monoTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.ibm_plex_mono) }.getOrNull()
            ?: android.graphics.Typeface.MONOSPACE
    }
    val labelPaint = remember(density, monoTypeface) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(241, 245, 249)
            textSize = with(density) { 10.sp.toPx() }
            typeface = android.graphics.Typeface.create(monoTypeface, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val labelSelPaint = remember(density, monoTypeface) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(254, 240, 138)
            textSize = with(density) { 10.8.sp.toPx() }
            typeface = android.graphics.Typeface.create(monoTypeface, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val labelPillPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(206, 9, 14, 26)
            style = android.graphics.Paint.Style.FILL
        }
    }
    val labelBorderPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(150, 76, 201, 240)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 1.8f
        }
    }
    val placedLabelXs = remember(placements.size) { FloatArray(placements.size) }
    val placedLabelYs = remember(placements.size) { FloatArray(placements.size) }
    val labelHalfWidths = remember(placements, labelPaint) {
        FloatArray(placements.size) { i -> labelPaint.measureText(placements[i].regionName) * 0.5f + 10f }
    }
    val labelSelHalfWidths = remember(placements, labelSelPaint) {
        FloatArray(placements.size) { i -> labelSelPaint.measureText(placements[i].regionName) * 0.5f + 10f }
    }
    val activeFronts = remember(world.seed, clock.dayCount, clock.hour) {
        WorldFrontsAndFactionsEngine.computeActiveFronts(
            worldSeed = world.seed,
            worldDay = clock.dayCount,
            hourOfDay = clock.hour
        )
    }

    val sunLonRad = (((clock.hour.toFloat() / 24f) - 0.5f) * 2f * PI).toFloat()
    val tiltRad = (PlanetAtlasEngine.axialTiltForSeason(activeSeason) * PI / 180.0).toFloat()
    val sunX = cos(tiltRad) * sin(sunLonRad)
    val sunY = sin(tiltRad)
    val sunZ = cos(tiltRad) * cos(sunLonRad)

    fun syncGlUniforms() {
        glFrameState.yawRad = camera.yawRad
        glFrameState.pitchRad = camera.pitchRad
        glFrameState.sunX = sunX
        glFrameState.sunY = sunY
        glFrameState.sunZ = sunZ
        glFrameState.timeSec = camera.timeSec
        glFrameState.cloudShift = camera.cloudPhase
        glFrameState.moonAngle = camera.moonAngle
        glFrameState.selectedRegionId = selectedNumericReg
        glFrameState.showDayNight = showDayNight
        glFrameState.showClouds = showClouds
        glFrameState.showRings = showRings
        glFrameState.showMoon = showMoon
        glFrameState.showWaves = showCurrents
        glFrameState.darkTheme = darkTheme
        glFrameState.pixelScale = pixelScale
        glFrameState.showGraticule = showGraticule
        glViewRef?.requestRender()
    }

    fun requestSingleFallbackDraw() {
        val lut = fallbackLut ?: return
        val tex = fallbackTex ?: return
        val px = fallbackPixels ?: return
        val bmpA = fallbackBmpA ?: return
        val bmpB = fallbackBmpB ?: return
        if (bmpA.isRecycled || bmpB.isRecycled) return
        if (!fallbackInFlight.compareAndSet(false, true)) return
        val writeA = !camera.frontIsA
        val target = if (writeA) bmpA else bmpB
        val reqYaw = camera.yawRad
        val reqPitch = camera.pitchRad
        val reqSunLon = sunLonRad
        val reqSeason = activeSeason
        val reqCloudShift = camera.cloudPhase
        val reqShowClouds = showClouds
        val reqShowDayNight = showDayNight
        val reqShowCurrents = showCurrents
        val reqSelId = selectedNumericReg.toShort()
        val reqDia = fallbackDiameter
        val job = scope.launch {
            try {
                val start = System.nanoTime()
                withContext(Dispatchers.Default) {
                    PlanetAtlasEngine.renderGlobeFrame(
                        out = px, lut = lut, texture = tex,
                        yawRad = reqYaw, pitchRad = reqPitch,
                        sunLonRad = reqSunLon, season = reqSeason,
                        cloudShift = reqCloudShift, currentShift = reqCloudShift * 1.8f,
                        showClouds = reqShowClouds, showDayNight = reqShowDayNight,
                        showCurrents = reqShowCurrents, selectedRegionId = reqSelId
                    )
                }
                if (target.isRecycled) return@launch
                target.setPixels(px, 0, reqDia, 0, 0, reqDia, reqDia)
                camera.frontIsA = writeA
                camera.frameSignal++
                AtlasRenderStats.recordGlobeFrame(System.nanoTime() - start, reqDia)
            } finally {
                fallbackInFlight.set(false)
            }
        }
        fallbackDrawJob.set(job)
    }

    fun pushFrame() {
        if (useGlRenderer) {
            syncGlUniforms()
            camera.frameSignal++
        } else {
            requestSingleFallbackDraw()
        }
    }

    // Sync discrete toggles / theme / season immediately
    LaunchedEffect(
        useGlRenderer, hdBundle, darkTheme, sunLonRad, activeSeason,
        showClouds, showDayNight, showCurrents, showRings, showMoon, showGraticule, pixelScale, selectedNumericReg
    ) {
        pushFrame()
    }

    val allowLoop = !reducedMotion && perfProfile.enableLiveLoop && isLifecycleActive

    // 5-second automated vsync spin stress benchmark triggered from Perf Diagnostics HUD
    LaunchedEffect(stressBenchmarkRequestId) {
        if (stressBenchmarkRequestId <= 0) return@LaunchedEffect
        AtlasRenderStats.globeMetrics.clear()
        camera.stressSpinActive = true
        val startMs = System.currentTimeMillis()
        var lastNs = 0L
        while (isActive && System.currentTimeMillis() - startMs < 5000L) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = ns
                camera.timeSec += dt
                camera.yawRad += 2.4f * dt
                camera.cloudPhase = (camera.cloudPhase + 0.024f * dt) % 1f
                camera.moonAngle = (camera.moonAngle + 0.35f * dt) % (2f * PI.toFloat())
                camera.arcPhase = (camera.arcPhase + 0.25f * dt) % 1f
                pushFrame()
            }
        }
        camera.stressSpinActive = false
        onStressBenchmarkDone()
    }

    // Vsync-locked Choreographer animation loop (60 / 90 / 120 Hz native, ZERO delay() judder, 0% idle when paused!)
    LaunchedEffect(allowLoop, useGlRenderer, selectedNumericReg, showClouds, showMoon, showCurrents) {
        AtlasRenderStats.isIdleLoopSleeping = !allowLoop
        if (!allowLoop) {
            AtlasRenderStats.skippedIdleFrames++
            pushFrame()
            return@LaunchedEffect
        }
        var lastNs = 0L
        var readoutAccum = 0f
        while (isActive) {
            withFrameNanos { frameNs ->
                if (camera.stressSpinActive) {
                    lastNs = frameNs
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = frameNs

                camera.timeSec += dt
                var moved = false
                val ty = camera.targetYaw
                val tp = camera.targetPitch
                if (ty != null && tp != null) {
                    val dy = shortestAngleDiff(camera.yawRad, ty)
                    val dp = tp - camera.pitchRad
                    val k = (1f - kotlin.math.exp(-8.5f * dt)).coerceIn(0.05f, 0.55f)
                    if (abs(dy) < 0.003f && abs(dp) < 0.003f) {
                        camera.yawRad = ty
                        camera.pitchRad = tp
                        camera.targetYaw = null
                        camera.targetPitch = null
                    } else {
                        camera.yawRad += dy * k
                        camera.pitchRad += dp * k
                    }
                    moved = true
                } else if (!camera.isDragging && abs(camera.yawVel) > 0.003f) {
                    camera.yawRad += camera.yawVel * dt
                    camera.yawVel *= kotlin.math.exp(-3.4f * dt)
                    moved = true
                } else if (!camera.isDragging && selectedNumericReg == 0) {
                    camera.yawRad += 0.085f * dt
                    moved = true
                }

                if (showClouds) camera.cloudPhase = (camera.cloudPhase + 0.0065f * dt) % 1f
                if (showMoon) camera.moonAngle = (camera.moonAngle + 0.14f * dt) % (2f * PI.toFloat())
                camera.arcPhase = (camera.arcPhase + 0.16f * dt) % 1f

                if (moved || showClouds || showMoon || showCurrents || camera.timeSec < 0.1f) {
                    pushFrame()
                } else {
                    AtlasRenderStats.skippedIdleFrames++
                }

                // Throttle LCD coordinate readout to ~4 Hz
                readoutAccum += dt
                if (readoutAccum >= 0.25f) {
                    readoutAccum = 0f
                    hudLatDeg = (-camera.pitchRad * 180f / PI.toFloat()).roundToInt()
                    hudLonDeg = PlanetAtlasEngine.wrapLon(camera.yawRad * 180f / PI.toFloat()).roundToInt()
                }
            }
        }
    }

    fun focusPlacement(p: PlanetRegionPlacement) {
        selectedNumericReg = p.numericRegionId.toInt()
        val (ty, tp) = PlanetAtlasEngine.cameraTargetFor(p.coord)
        camera.yawVel = 0f
        if (!allowLoop) {
            camera.yawRad = ty
            camera.pitchRad = tp
            camera.targetYaw = null
            camera.targetPitch = null
            hudLatDeg = (-tp * 180f / PI.toFloat()).roundToInt()
            hudLonDeg = PlanetAtlasEngine.wrapLon(ty * 180f / PI.toFloat()).roundToInt()
        } else {
            camera.targetYaw = ty
            camera.targetPitch = tp
        }
        pushFrame()
        val idx = placements.indexOfFirst { it.numericRegionId == p.numericRegionId }
        if (idx >= 0) scope.launch { carouselState.animateScrollToItem(idx) }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // Updated refs so pointerInput never restarts mid-spin!
    val latestBundle by rememberUpdatedState(hdBundle)
    val latestFallbackTex by rememberUpdatedState(fallbackTex)
    val latestPlacements by rememberUpdatedState(placementByNumId)
    val latestSelected by rememberUpdatedState(selectedNumericReg)
    val latestOpenRegion by rememberUpdatedState(onOpenRegion)
    val latestFocus by rememberUpdatedState(::focusPlacement)
    val latestPushFrame by rememberUpdatedState(::pushFrame)

    val tiltDeg = PlanetAtlasEngine.axialTiltForSeason(activeSeason)
    val coverageText = activeAtlas?.coverageMessage ?: "${placements.size} regions"

    val latestChromeCollapsed by rememberUpdatedState(chromeCollapsed)
    val latestSetChromeCollapsed by rememberUpdatedState(onRequestCollapseChrome)

    Column(modifier = modifier.fillMaxSize()) {
        // Collapsible machined orbital telemetry & action toolbar
        AnimatedVisibility(
            visible = !chromeCollapsed,
            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LcdWell(modifier = Modifier.weight(1f)) {
                    Column {
                        Text(
                            text = "${if (hudLatDeg >= 0) "${hudLatDeg}°N" else "${-hudLatDeg}°S"} · ${if (hudLonDeg >= 0) "${hudLonDeg}°E" else "${-hudLonDeg}°W"}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite,
                            maxLines = 1
                        )
                        Text(
                            text = "${activeSeason.shortLabel.uppercase()} ${if (tiltDeg >= 0) "+" else ""}${tiltDeg}° · ${layerMode.shortLabel.uppercase()} · ${if (useGlRenderer) "GPU" else "CPU"}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            color = SlateMuted,
                            maxLines = 1
                        )
                    }
                }
                if (!isMigratedLegacy) {
                    OrbitalChipButton(
                        icon = Icons.Rounded.Public,
                        label = "Sync",
                        contentDesc = "Sync legacy world to planetary latitude belts",
                        tint = Color.Black,
                        bg = TacticalAmber.copy(alpha = 0.94f),
                        borderColor = TacticalAmber,
                        textColor = Color.Black,
                        tag = "planet_migrate_btn",
                        onClick = onMigrateToPlanet
                    )
                }
                OrbitalChipButton(
                    icon = Icons.Rounded.Tune,
                    label = "Settings",
                    contentDesc = "Open Map Settings and share codes",
                    tint = TacticalAmber,
                    tag = "planet_forge_btn",
                    onClick = onOpenWorldForge
                )
                OrbitalChipButton(
                    icon = Icons.Rounded.Layers,
                    label = "Layers",
                    contentDesc = "Open globe layers and atmosphere sheet",
                    tint = ScannerCyan,
                    tag = "planet_layers_btn",
                    onClick = { showLayersSheet = true }
                )
            }
        }

        // Main HD 3D Orbital Planet Viewport
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = if (chromeCollapsed) 4.dp else 10.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp))
                .background(Color(0xFF040814))
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val centerX = wPx * 0.5f
            val centerY = hPx * (if (chromeCollapsed) 0.48f else 0.46f)
            val isPortrait = hPx >= wPx
            // Breathing room for tilted rings (outer radius 1.78×) & orbiting moon; expands when upper UI hides!
            val baseRadius = minOf(wPx, hPx) * when {
                isPortrait && chromeCollapsed && showRings -> 0.275f
                isPortrait && showRings -> 0.265f
                chromeCollapsed && showRings -> 0.37f
                chromeCollapsed -> 0.42f
                showRings -> 0.34f
                else -> 0.39f
            }

            val latestCenterX by rememberUpdatedState(centerX)
            val latestCenterY by rememberUpdatedState(centerY)
            val latestBaseRadius by rememberUpdatedState(baseRadius)

            // Keep GL viewport geometry in lockstep immediately
            glFrameState.centerX = centerX
            glFrameState.centerYFromTop = centerY
            glFrameState.radiusPx = (baseRadius * camera.zoom).coerceIn(baseRadius * 0.78f, baseRadius * 2.5f)

            if (useGlRenderer) {
                // Layer 0: Native-resolution Hardware OpenGL ES 2.0/3.0 Analytic Raycast 3D Globe
                key(world.id) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PlanetGlTextureView(
                                context = ctx,
                                frameState = glFrameState,
                                onGlInfo = { renderer, vram ->
                                    AtlasRenderStats.glRendererName = renderer
                                    AtlasRenderStats.glVramBytes = vram
                                },
                                onGlUnavailable = {
                                    useGlRenderer = false
                                    AtlasRenderStats.glRendererName = "Software Fallback"
                                }
                            ).also { tv ->
                                glViewRef = tv
                                hdBundle?.let { tv.setTextureBundle(it) }
                            }
                        },
                        update = { tv ->
                            glViewRef = tv
                            hdBundle?.let { tv.setTextureBundle(it) }
                            tv.requestRender()
                        },
                        onRelease = { tv ->
                            if (glViewRef === tv) glViewRef = null
                        }
                    )
                }
            } else {
                // Seamless fallback only if EGL is unavailable
                Image(
                    painter = painterResource(id = R.drawable.img_orbital_nebula_1798014286563),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.92f)
                )
            }

            // Layer 1: Lightweight Gesture + Curved Great-Circle Arcs + Crisp Bundled-Font Labels Overlay
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer()
                    .semantics {
                        contentDescription = "Interactive HD 3D planet globe showing $coverageText. Drag to spin, pinch to zoom, double-tap to reset, or use the Region Directory."
                    }
                    .pointerInput(world.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            camera.isDragging = true
                            try {
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                } while (event.changes.any { it.pressed })
                            } finally {
                                camera.isDragging = false
                            }
                        }
                    }
                    .pointerInput(world.id) {
                        var lastHudUpdateMs = 0L
                        detectTransformGestures { _, pan, zoom, _ ->
                            camera.targetYaw = null
                            camera.targetPitch = null
                            val nextZoom = (camera.zoom * zoom).coerceIn(0.78f, 2.50f)
                            if (!latestChromeCollapsed && nextZoom > 1.18f) {
                                latestSetChromeCollapsed(true)
                            }
                            camera.zoom = nextZoom
                            val effR = (latestBaseRadius * nextZoom).coerceAtLeast(60f)
                            glFrameState.radiusPx = effR
                            val sens = 1f / effR
                            camera.yawRad -= pan.x * sens * 1.45f
                            camera.pitchRad = (camera.pitchRad + pan.y * sens * 1.25f).coerceIn(-1.35f, 1.35f)
                            camera.yawVel = (-pan.x * sens * 4.8f).coerceIn(-4.2f, 4.2f)
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastHudUpdateMs >= 120L) {
                                lastHudUpdateMs = nowMs
                                hudLatDeg = (-camera.pitchRad * 180f / PI.toFloat()).roundToInt()
                                hudLonDeg = PlanetAtlasEngine.wrapLon(camera.yawRad * 180f / PI.toFloat()).roundToInt()
                            }
                            latestPushFrame()
                        }
                    }
                    .pointerInput(world.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                selectedNumericReg = 0
                                camera.zoom = 1.0f
                                glFrameState.radiusPx = latestBaseRadius
                                camera.yawVel = 0f
                                val ty = 0.45f; val tp = -0.14f
                                if (!allowLoop) {
                                    camera.yawRad = ty; camera.pitchRad = tp
                                } else {
                                    camera.targetYaw = ty; camera.targetPitch = tp
                                }
                                activePreset = PlanetCameraPreset.EQUATOR
                                latestPushFrame()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onTap = { tap ->
                                val effR = (latestBaseRadius * camera.zoom).coerceIn(latestBaseRadius * 0.78f, latestBaseRadius * 2.50f)
                                if (showMigrations && migrationSnapshot != null) {
                                    val overlayHit = com.example.domain.GlobeOverlayHitTester.findHit(
                                        tapX = tap.x,
                                        tapY = tap.y,
                                        snapshot = migrationSnapshot,
                                        yawRad = camera.yawRad,
                                        pitchRad = camera.pitchRad,
                                        radiusPx = effR,
                                        centerX = latestCenterX,
                                        centerY = latestCenterY,
                                        arcPhase = camera.arcPhase,
                                        reducedMotion = reducedMotion,
                                        hitRadiusPx = with(density) { 26.dp.toPx() }
                                    )
                                    if (overlayHit != null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (overlayHit) {
                                            is com.example.domain.GlobeOverlayHit.MigrationHit -> {
                                                inspectedMigration = overlayHit.arc
                                                onMigrationInspected(overlayHit.arc.id)
                                            }
                                            is com.example.domain.GlobeOverlayHit.EndemicHit -> {
                                                inspectedEndemic = overlayHit.pin
                                            }
                                        }
                                        return@detectTapGestures
                                    }
                                }
                                val hitNumId: Short = latestBundle?.let { b ->
                                    pickRegionFromMap(
                                        tap.x, tap.y, latestCenterX, latestCenterY, effR,
                                        camera.yawRad, camera.pitchRad,
                                        b.regionIdMap, b.pickWidth, b.pickHeight
                                    )
                                } ?: latestFallbackTex?.let { ft ->
                                    PlanetAtlasEngine.pickRegionAtScreenPoint(
                                        tap.x, tap.y, latestCenterX, latestCenterY, effR,
                                        camera.yawRad, camera.pitchRad, ft
                                    )
                                } ?: 0
                                if (hitNumId > 0) {
                                    val p = latestPlacements[hitNumId]
                                    if (p != null) {
                                        if (latestSelected == hitNumId.toInt()) {
                                            latestOpenRegion(p.regionId)
                                        } else {
                                            latestFocus(p)
                                        }
                                    }
                                } else {
                                    selectedNumericReg = 0
                                    latestPushFrame()
                                }
                            }
                        )
                    }
            ) {
                val _sig = camera.frameSignal
                val curYaw = camera.yawRad
                val curPitch = camera.pitchRad
                val radiusPx = (baseRadius * camera.zoom).coerceIn(baseRadius * 0.78f, baseRadius * 2.50f)

                // Software fallback sphere blit only when EGL failed (crisp DS pixel ring, zero radial glow)
                if (!useGlRenderer) {
                    drawCircle(
                        color = Color(0xFF1E3A5F),
                        radius = radiusPx + 4f,
                        center = Offset(centerX, centerY),
                        style = Stroke(width = 3f)
                    )
                    val img = if (camera.frontIsA) fallbackImgA else fallbackImgB
                    val bmp = if (camera.frontIsA) fallbackBmpA else fallbackBmpB
                    if (img != null && bmp != null && !bmp.isRecycled) {
                        val sz = (radiusPx * 2f).roundToInt().coerceAtLeast(1)
                        drawImage(
                            image = img,
                            dstOffset = IntOffset((centerX - radiusPx).roundToInt(), (centerY - radiusPx).roundToInt()),
                            dstSize = IntSize(sz, sz),
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                // Smooth elevated great-circle Sea Lane (gold) & Airship Route (cyan) arcs
                val dash = arcDashRing[(camera.arcPhase * 8f).toInt() and 7]
                precomputedArcs.forEach { (isAirship, _, pts) ->
                    val arcColor = if (isAirship) Color(0xFF4CC9F0) else Color(0xFFFCD34D)
                    var penDown = false
                    scratchArcPath.reset()
                    var headX = 0f; var headY = 0f; var headVis = false
                    val headIdx = ((camera.arcPhase * pts.size).toInt()).coerceIn(0, (pts.size - 1).coerceAtLeast(0))
                    for (pi in pts.indices) {
                        val (lat, lon, alt) = pts[pi]
                        val proj = PlanetAtlasEngine.projectPoint(
                            lat, lon, curYaw, curPitch, radiusPx, centerX, centerY, altitudeScale = alt
                        )
                        if (proj.visible) {
                            if (!penDown) {
                                scratchArcPath.moveTo(proj.x, proj.y)
                                penDown = true
                            } else {
                                scratchArcPath.lineTo(proj.x, proj.y)
                            }
                            if (pi == headIdx) {
                                headX = proj.x; headY = proj.y; headVis = true
                            }
                        } else {
                            penDown = false
                        }
                    }
                    drawPath(
                        path = scratchArcPath,
                        color = arcColor.copy(alpha = 0.78f),
                        style = Stroke(width = if (isAirship) 2.2f else 2.6f, cap = StrokeCap.Round, pathEffect = dash)
                    )
                    if (headVis && allowLoop) {
                        drawCircle(arcColor.copy(alpha = 0.35f), radius = 6.5f, center = Offset(headX, headY))
                        drawCircle(Color.White, radius = 2.8f, center = Offset(headX, headY))
                    }
                }

                // Live advecting Weather Fronts (memoized outside 60-120Hz draw loop to eliminate GC churn)
                activeFronts.forEach { wf ->
                    val fp = PlanetAtlasEngine.projectPoint(
                        wf.latDeg, wf.lonDeg, curYaw, curPitch, radiusPx, centerX, centerY, altitudeScale = 1.03f
                    )
                    if (!fp.visible) return@forEach
                    val fCol = Color(wf.kind.colorArgb)
                    val spinAng = (camera.timeSec * (if (reducedMotion) 0f else 1.8f))
                    val fRad = (radiusPx * 0.085f).coerceIn(10f, 24f)
                    if (wf.kind == com.example.domain.WeatherFrontKind.CYCLONE) {
                        drawCircle(fCol.copy(alpha = 0.72f), fRad, Offset(fp.x, fp.y), style = Stroke(2.2f))
                        for (arm in 0 until 3) {
                            val a = spinAng + arm * 2.094f
                            val ax = fp.x + kotlin.math.cos(a.toDouble()).toFloat() * (fRad * 0.65f)
                            val ay = fp.y + kotlin.math.sin(a.toDouble()).toFloat() * (fRad * 0.65f)
                            drawRect(Color.White, Offset(ax - 2f, ay - 2f), androidx.compose.ui.geometry.Size(4f, 4f))
                        }
                        drawRect(Color(0xFF0A0F1A), Offset(fp.x - 2f, fp.y - 2f), androidx.compose.ui.geometry.Size(4f, 4f))
                    } else {
                        drawCircle(fCol.copy(alpha = 0.34f), fRad * 0.85f, Offset(fp.x, fp.y), style = Stroke(1.8f, pathEffect = dash))
                    }
                }

                // Live pixel Trade Ships sailing great-circle lanes (quantized 15Hz snapshot cache)
                val tradeShips = livingSnapshotCache.getTradeShips(placements, camera.timeSec)
                tradeShips.forEach { ship ->
                    val sp = PlanetAtlasEngine.projectPoint(
                        ship.latDeg, ship.lonDeg, curYaw, curPitch, radiusPx, centerX, centerY, altitudeScale = 1.01f
                    )
                    if (!sp.visible) return@forEach
                    drawRect(Color(0xFF0A0F1A), Offset(sp.x - 4f, sp.y - 2f), androidx.compose.ui.geometry.Size(8f, 5f))
                    drawRect(Color.White, Offset(sp.x - 3f, sp.y - 1f), androidx.compose.ui.geometry.Size(6f, 3f))
                    drawRect(Color(0xFFFDE047), Offset(sp.x - 1f, sp.y - 4f), androidx.compose.ui.geometry.Size(2f, 3f))
                }

                // Live DS pixel-stepped seasonal Migration Arcs & Endemic Stamp Pins
                if (showMigrations && migrationSnapshot != null) {
                    val seasonColor = when (migrationSnapshot.season) {
                        WorldSeason.SPRING -> Color(0xFF4ADE80)
                        WorldSeason.SUMMER -> Color(0xFFFBBF24)
                        WorldSeason.AUTUMN -> Color(0xFFC084FC)
                        WorldSeason.WINTER -> Color(0xFF38BDF8)
                    }
                    migrationSnapshot.arcs.forEach { arc ->
                        val pts = arc.waypoints
                        var prevX = 0f; var prevY = 0f; var hasPrev = false
                        val pulseIdx = if (reducedMotion) pts.size / 2 else ((camera.arcPhase * pts.size).toInt()) % pts.size.coerceAtLeast(1)
                        pts.forEachIndexed { idx, coord ->
                            val alt = 1.0f + kotlin.math.sin((idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * PI.toFloat()) * 0.10f
                            val proj = PlanetAtlasEngine.projectPoint(
                                coord.latDeg, coord.lonDeg, curYaw, curPitch, radiusPx, centerX, centerY, altitudeScale = alt
                            )
                            if (proj.visible) {
                                if (hasPrev && (idx and 1) == 0) {
                                    // Crisp stepped square pixel dashes (no smooth blur glow!)
                                    val mx = (prevX + proj.x) * 0.5f
                                    val my = (prevY + proj.y) * 0.5f
                                    drawRect(Color(0xFF0A0F1A), Offset(mx - 3.5f, my - 3.5f), androidx.compose.ui.geometry.Size(7f, 7f))
                                    drawRect(seasonColor, Offset(mx - 2f, my - 2f), androidx.compose.ui.geometry.Size(4f, 4f))
                                }
                                if (idx == pulseIdx) {
                                    drawRect(Color(0xFF0A0F1A), Offset(proj.x - 5.5f, proj.y - 5.5f), androidx.compose.ui.geometry.Size(11f, 11f))
                                    drawRect(Color.White, Offset(proj.x - 3.5f, proj.y - 3.5f), androidx.compose.ui.geometry.Size(7f, 7f))
                                    drawRect(seasonColor, Offset(proj.x - 2f, proj.y - 2f), androidx.compose.ui.geometry.Size(4f, 4f))
                                }
                                prevX = proj.x; prevY = proj.y; hasPrev = true
                            } else {
                                hasPrev = false
                            }
                        }
                    }
                    // Crisp square Endemic Species stamp pins beside landmass anchors
                    migrationSnapshot.endemicPins.forEach { ep ->
                        val proj = PlanetAtlasEngine.projectPoint(
                            ep.coord.latDeg, ep.coord.lonDeg, curYaw, curPitch, radiusPx, centerX, centerY
                        )
                        if (proj.visible) {
                            val sx = proj.x + 11f
                            val sy = proj.y - 2f
                            drawRect(Color(0xFF0A0F1A), Offset(sx - 5f, sy - 5f), androidx.compose.ui.geometry.Size(10f, 10f))
                            drawRect(Color(ep.leadTypes.firstOrNull()?.colorHex ?: 0xFF34D399), Offset(sx - 3.5f, sy - 3.5f), androidx.compose.ui.geometry.Size(7f, 7f))
                            drawRect(Color.White, Offset(sx - 1.5f, sy - 1.5f), androidx.compose.ui.geometry.Size(3f, 3f))
                        }
                    }
                }

                // Collision-free DS pixel region callout plates with square beacons
                val nativeCanvas = drawContext.canvas.nativeCanvas
                var placedCount = 0
                val padEdge = 16f

                for (pIdx in placements.indices) {
                    val p = placements[pIdx]
                    val pt = PlanetAtlasEngine.projectPoint(
                        p.coord.latDeg, p.coord.lonDeg, curYaw, curPitch, radiusPx, centerX, centerY
                    )
                    if (!pt.visible) continue
                    val fade = ((pt.zDepth + 0.02f) / 0.35f).coerceIn(0.32f, 1f)
                    val isSel = selectedNumericReg == p.numericRegionId.toInt()
                    val alpha = if (selectedNumericReg > 0 && !isSel) (fade * 0.50f) else fade

                    // Crisp flat DS square pin beacon (zero glow halo)
                    val bSize = if (isSel) 10f else 8f
                    val halfB = bSize * 0.5f
                    drawRect(Color(0xFF0A0F1A).copy(alpha = alpha), Offset(pt.x - halfB - 1.5f, pt.y - halfB - 1.5f), Size(bSize + 3f, bSize + 3f))
                    drawRect(Color.White.copy(alpha = alpha), Offset(pt.x - halfB, pt.y - halfB), Size(bSize, bSize))
                    drawRect(Color(p.tintArgb).copy(alpha = alpha), Offset(pt.x - halfB + 1.5f, pt.y - halfB + 1.5f), Size(bSize - 3f, bSize - 3f))

                    val paint = if (isSel) labelSelPaint else labelPaint
                    val halfW = if (isSel) labelSelHalfWidths[pIdx] else labelHalfWidths[pIdx]
                    val lx = pt.x.coerceIn(halfW + padEdge, (size.width - halfW - padEdge).coerceAtLeast(halfW + padEdge))
                    var ly = (pt.y - 18f).coerceAtLeast(32f)
                    for (j in 0 until placedCount) {
                        if (abs(lx - placedLabelXs[j]) < (halfW * 1.45f) && abs(ly - placedLabelYs[j]) < 32f) {
                            ly = (placedLabelYs[j] - 34f).coerceAtLeast(32f)
                        }
                    }
                    placedLabelXs[placedCount] = lx
                    placedLabelYs[placedCount] = ly
                    placedCount++

                    if (abs(ly - (pt.y - 18f)) > 5f || abs(lx - pt.x) > 5f) {
                        drawLine(
                            Color.White.copy(alpha = alpha * 0.58f),
                            Offset(pt.x, pt.y - 5f),
                            Offset(lx, ly + 6f),
                            strokeWidth = 1.6f
                        )
                    }
                    paint.alpha = (alpha * 255).toInt()
                    labelPillPaint.alpha = (alpha * 238).toInt()
                    labelBorderPaint.color = if (isSel) {
                        android.graphics.Color.argb(255, 250, 204, 21)
                    } else {
                        android.graphics.Color.argb((alpha * 200).toInt(), 76, 201, 240)
                    }
                    val boxTop = ly - paint.textSize - 4f
                    val boxBot = ly + 6f
                    // Hard 2px drop shadow + flat beveled pixel plate
                    drawRect(Color(0xFF040814).copy(alpha = alpha * 0.85f), Offset(lx - halfW + 2f, boxTop + 2f), Size(halfW * 2f, boxBot - boxTop))
                    nativeCanvas.drawRect(lx - halfW, boxTop, lx + halfW, boxBot, labelPillPaint)
                    nativeCanvas.drawRect(lx - halfW, boxTop, lx + halfW, boxBot, labelBorderPaint)
                    nativeCanvas.drawText(p.regionName, lx, ly, paint)
                }

                if (_sig < 0) drawCircle(Color.Transparent, 1f)
            }

            // Subtle non-blocking badge while baking initial HD 1024×512 textures
            if (isBaking) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .border(1.5.dp, ScannerCyan.copy(alpha = 0.78f), RoundedCornerShape(3.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ScannerCyan
                        )
                        Text(
                            text = "BAKING ${bakeW}x${bakeH}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            color = IceWhite
                        )
                    }
                }
            }

            // Bottom quick orbital preset & utility strip (all 48dp accessible touch targets!)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlanetCameraPreset.entries.forEach { preset ->
                    val sel = activePreset == preset
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (sel) ScannerCyan.copy(alpha = 0.24f) else TacticalSurface.copy(alpha = 0.90f),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(3.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .clickable {
                                activePreset = preset
                                val tp = (-(preset.pitchDeg * PI / 180.0)).toFloat()
                                camera.yawVel = 0f
                                if (!allowLoop) {
                                    camera.pitchRad = tp
                                } else {
                                    camera.targetYaw = camera.yawRad
                                    camera.targetPitch = tp
                                }
                                pushFrame()
                            }
                            .testTag("planet_preset_${preset.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ScannerCyan else IceWhite)
                        }
                    }
                }
                OrbitalChipButton(
                    icon = Icons.Rounded.MyLocation,
                    label = "Focus",
                    contentDesc = "Focus primary region",
                    tint = TacticalEmerald,
                    tag = "planet_track_party_btn",
                    onClick = { placements.firstOrNull()?.let { focusPlacement(it) } }
                )
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface.copy(alpha = 0.90f),
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                        .clip(RoundedCornerShape(3.dp))
                        .clickable {
                            activeSeason = activeSeason.next()
                            pushFrame()
                        }
                        .testTag("planet_season_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(activeSeason.shortLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TacticalAmber)
                    }
                }
                OrbitalChipButton(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    label = "List",
                    contentDesc = "Open accessible region directory list",
                    tint = ScannerCyan,
                    tag = "planet_directory_btn",
                    onClick = onOpenDirectory
                )
                OrbitalChipButton(
                    icon = Icons.Rounded.Speed,
                    label = if (useGlRenderer) "GPU" else "${fallbackDiameter}px",
                    contentDesc = "Open performance diagnostics HUD",
                    tint = TacticalEmerald,
                    tag = "planet_perf_btn",
                    onClick = onOpenPerfHud
                )
            }
        }

        // Snapping Region Carousel (full TalkBack & tap alternative to spinning the globe)
        LazyRow(
            state = carouselState,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
        ) {
            itemsIndexed(
                items = placements,
                key = { _, p -> "${p.numericRegionId}_${p.regionId}" },
                contentType = { _, _ -> "region_carousel_card" }
            ) { _, p ->
                val reg = regionById[p.regionId]
                val isSel = selectedNumericReg == p.numericRegionId.toInt()
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = if (isSel) ScannerCyan.copy(alpha = 0.14f) else TacticalSurface,
                    modifier = Modifier
                        .widthIn(min = 168.dp, max = 212.dp)
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = if (isSel) ScannerCyan else TacticalBorder,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { focusPlacement(p) }
                        .testTag("planet_carousel_${p.numericRegionId}")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(p.tintArgb)))
                            Text(
                                text = p.regionName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = p.tier.badgeCode,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = TacticalAmber
                            )
                        }
                        if (reg != null) {
                            Text(
                                text = "Lv ${reg.minLevel}–${reg.maxLevel} · ${reg.exploredPercent()}% explored",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { onOpenRegion(p.regionId) },
                            shape = RoundedCornerShape(3.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enter", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showLayersSheet) {
        FieldSheet(
            title = "Planet Layers & Atmosphere",
            subtitle = coverageText,
            accent = ScannerCyan,
            onDismiss = { showLayersSheet = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Data Overlay", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
                GlobeLayerMode.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { mode ->
                            val sel = layerMode == mode
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) ScannerCyan.copy(alpha = 0.18f) else TacticalSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { layerMode = mode }
                                    .testTag("planet_layer_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(mode.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) ScannerCyan else IceWhite, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Text("Atmosphere & Orbit", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayerToggleChip(
                        label = "Sun",
                        active = showDayNight,
                        accent = TacticalAmber,
                        icon = if (showDayNight) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                        modifier = Modifier.weight(1f),
                        onClick = { showDayNight = !showDayNight }
                    )
                    LayerToggleChip(
                        label = "Clouds",
                        active = showClouds,
                        accent = ScannerCyan,
                        icon = Icons.Rounded.Cloud,
                        modifier = Modifier.weight(1f),
                        onClick = { showClouds = !showClouds }
                    )
                    LayerToggleChip(
                        label = "Waves",
                        active = showCurrents,
                        accent = TacticalEmerald,
                        icon = Icons.Rounded.Public,
                        modifier = Modifier.weight(1f),
                        onClick = { showCurrents = !showCurrents }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayerToggleChip(
                        label = "Rings",
                        active = showRings,
                        accent = TacticalAmber,
                        icon = Icons.Rounded.Layers,
                        modifier = Modifier.weight(1f),
                        onClick = { showRings = !showRings }
                    )
                    LayerToggleChip(
                        label = "Moon",
                        active = showMoon,
                        accent = ScannerCyan,
                        icon = Icons.Rounded.NightsStay,
                        modifier = Modifier.weight(1f),
                        onClick = { showMoon = !showMoon }
                    )
                    LayerToggleChip(
                        label = "Migr.",
                        active = showMigrations,
                        accent = TacticalEmerald,
                        icon = Icons.Rounded.Public,
                        modifier = Modifier.weight(1f),
                        onClick = { showMigrations = !showMigrations }
                    )
                    LayerToggleChip(
                        label = "Grid",
                        active = showGraticule,
                        accent = ScannerCyan,
                        icon = Icons.Rounded.Layers,
                        modifier = Modifier.weight(1f),
                        onClick = { showGraticule = !showGraticule }
                    )
                }
                if (migrationSnapshot != null && migrationSnapshot.arcs.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "ACTIVE ${migrationSnapshot.season.shortLabel} MIGRATIONS (${migrationSnapshot.arcs.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(migrationSnapshot.arcs.take(8), key = { it.id }) { arc ->
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = com.example.ui.theme.TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .clickable {
                                        inspectedMigration = arc
                                        onMigrationInspected(arc.id)
                                        showLayersSheet = false
                                    }
                            ) {
                                Text(
                                    "${arc.speciesName} · ${arc.fromRegionName.take(5)}→${arc.toRegionName.take(5)}",
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    color = IceWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Text("Pixel Grid Scale", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2f to "2× Fine", 3f to "3× DS", 4f to "4× Retro").forEach { (sc, lbl) ->
                        val active = pixelScale == sc
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (active) ScannerCyan.copy(alpha = 0.22f) else com.example.ui.theme.TacticalPanel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .border(1.5.dp, if (active) ScannerCyan else TacticalBorder, RoundedCornerShape(3.dp))
                                .clickable { pixelScale = sc }
                                .testTag("planet_pixel_scale_${sc.toInt()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    lbl,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) ScannerCyan else IceWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                activeAtlas?.let { atlas ->
                    val cont = atlas.regions.count { it.tier == com.example.domain.PlanetaryRegionTier.CONTINENT }
                    val isl = atlas.regions.count { it.tier == com.example.domain.PlanetaryRegionTier.ISLAND }
                    val arch = atlas.regions.count { it.tier == com.example.domain.PlanetaryRegionTier.ARCHIPELAGO }
                    LcdWell(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "LANDMASSES: ${atlas.regions.size} (${cont}C / ${isl}I / ${arch}A)\n" +
                                "RENDERER: ${AtlasRenderStats.glRendererName} · ${pixelScale.toInt()}× PIXEL\n" +
                                "TEXTURES: ${bakeW}×${bakeH} · CODE: ${atlas.settings.shareCode()}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            color = SlateLight
                        )
                    }
                }
            }
        }
    }

    inspectedMigration?.let { arc ->
        val seasonAccent = when (arc.season) {
            WorldSeason.SPRING -> Color(0xFF4ADE80)
            WorldSeason.SUMMER -> Color(0xFFFBBF24)
            WorldSeason.AUTUMN -> Color(0xFFC084FC)
            WorldSeason.WINTER -> Color(0xFF38BDF8)
        }
        AlertDialog(
            onDismissRequest = { inspectedMigration = null },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(3.dp),
            title = {
                Text(
                    text = "${arc.speciesName.uppercase()} MIGRATION",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = seasonAccent
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdWell(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "SEASON: ${arc.season.shortLabel}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite
                            )
                            Text(
                                text = "ROUTE: ${arc.fromRegionName} → ${arc.toRegionName}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.sp,
                                color = ScannerCyan
                            )
                            Text(
                                text = "DEX #${arc.speciesId.toString().padStart(4, '0')} · ${arc.speciesTypes.joinToString("/") { it.shortName }}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 10.sp,
                                color = SlateLight
                            )
                        }
                    }
                    Text(
                        text = "${if (arc.isAirshipLane) "Airship lane" else "Sea corridor"} · ${arc.travelDays}d transit",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 11.sp,
                        color = SlateLight
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        inspectedMigration = null
                        onLocateSpecies(arc.speciesId)
                    },
                    modifier = Modifier.testTag("migration_dossier_btn")
                ) {
                    Text(
                        "DOSSIER",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ScannerCyan
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        inspectedMigration = null
                        onOpenRegion(arc.toRegionId)
                    },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp).testTag("migration_visit_dest_btn")
                ) {
                    Text(
                        "VISIT DEST",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        )
    }

    inspectedEndemic?.let { ep ->
        AlertDialog(
            onDismissRequest = { inspectedEndemic = null },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(3.dp),
            title = {
                Text(
                    text = "${ep.regionName.uppercase()} ENDEMICS",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TacticalEmerald
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdWell(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "LEAD: ${ep.leadSpeciesName} (#${ep.leadSpeciesId.toString().padStart(4, '0')})",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite
                            )
                            Text(
                                text = "POOL: ${ep.endemicSpecies.size} EXCLUSIVE SPECIES",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 10.sp,
                                color = ScannerCyan
                            )
                        }
                    }
                    ep.endemicSpecies.take(5).forEach { sp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TacticalBorder, RoundedCornerShape(2.dp))
                                .clickable {
                                    inspectedEndemic = null
                                    onLocateSpecies(sp.id)
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${sp.id.toString().padStart(4, '0')} ${sp.displayName}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.sp,
                                color = IceWhite
                            )
                            Text(
                                text = sp.types.joinToString("/") { it.shortName },
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 9.5.sp,
                                color = SlateLight
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        inspectedEndemic = null
                        onLocateSpecies(ep.leadSpeciesId)
                    },
                    modifier = Modifier.testTag("endemic_dossier_btn")
                ) {
                    Text(
                        "DOSSIER",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ScannerCyan
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        inspectedEndemic = null
                        onOpenRegion(ep.regionId)
                    },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(48.dp).testTag("endemic_visit_region_btn")
                ) {
                    Text(
                        "ENTER",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        )
    }
}

@Composable
private fun LayerToggleChip(
    label: String,
    active: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (active) accent.copy(alpha = 0.20f) else TacticalSurface,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, if (active) accent else TacticalBorder, RoundedCornerShape(3.dp))
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) accent else SlateMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) IceWhite else SlateMuted)
        }
    }
}

@Composable
private fun OrbitalChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDesc: String,
    tint: Color,
    tag: String,
    bg: Color = TacticalSurface.copy(alpha = 0.92f),
    borderColor: Color = TacticalBorder,
    textColor: Color = IceWhite,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = bg,
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1)
        }
    }
}

/** Exact inverse-camera region picker aligned pixel-for-pixel with PlanetGlEngine.FRAGMENT_SHADER. */
private fun pickRegionFromMap(
    screenX: Float,
    screenY: Float,
    centerX: Float,
    centerY: Float,
    radiusPx: Float,
    yawRad: Float,
    pitchRad: Float,
    regionIdMap: ShortArray,
    mapW: Int,
    mapH: Int
): Short {
    val invR = 1f / radiusPx.coerceAtLeast(12f)
    val vx = (screenX - centerX) * invR
    val vy = -(screenY - centerY) * invR
    val r2 = vx * vx + vy * vy
    if (r2 > 1f) return 0
    val vz = sqrt((1f - r2).coerceAtLeast(0f))
    val cosP = cos(pitchRad); val sinP = sin(pitchRad)
    val cosY = cos(yawRad); val sinY = sin(yawRad)
    val ry = vy * cosP - vz * sinP
    val rz1 = vy * sinP + vz * cosP
    val wx = vx * cosY + rz1 * sinY
    val wz = -vx * sinY + rz1 * cosY
    val wy = ry.coerceIn(-1f, 1f)
    val u = (0.5f + atan2(wx, wz) / (2f * PI.toFloat())).let {
        when {
            it < 0f -> it + 1f
            it >= 1f -> it - 1f
            else -> it
        }
    }
    val v = (0.5f - asin(wy) / PI.toFloat()).coerceIn(0f, 0.9999f)
    val tx = (u * mapW).toInt().coerceIn(0, mapW - 1)
    val ty = (v * mapH).toInt().coerceIn(0, mapH - 1)
    return regionIdMap[ty * mapW + tx]
}

private fun shortestAngleDiff(from: Float, to: Float): Float {
    var d = (to - from) % (2f * PI.toFloat())
    if (d > PI.toFloat()) d -= 2f * PI.toFloat()
    if (d < -PI.toFloat()) d += 2f * PI.toFloat()
    return d
}
