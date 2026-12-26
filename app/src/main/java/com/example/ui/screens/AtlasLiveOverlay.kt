package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.domain.AtlasArtStyle
import com.example.domain.AtlasMapLayer
import com.example.domain.AtlasRenderStats
import com.example.domain.AtlasTeamToken
import com.example.domain.AtlasTokenSymbol
import com.example.domain.LayerPortal
import com.example.domain.MassOutbreak
import com.example.domain.PokemonSummary
import com.example.domain.RegionEcologyMap
import com.example.domain.RegionWeather
import com.example.domain.ResolvedPerfProfile
import com.example.domain.RulerPoint
import com.example.domain.SpeciesFinderHit
import com.example.domain.TravelPlan
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.WorldClockState
import com.example.domain.WorldSeason
import com.example.domain.WorldSimulationEngine
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Isolated viewport-culled live animation layer:
 * renders ferries, roaming legendaries, outbreaks, routes, pins, party beacon,
 * ruler polyline, atmospheric time-of-day tint & animated weather particles without
 * ever recomposing the heavy static terrain or UI controls.
 */
@Composable
internal fun RegionLiveOverlay(
    world: TtrpgWorld,
    region: TtrpgRegion,
    ecologyMap: RegionEcologyMap,
    showHabitatZones: Boolean,
    activeLayer: AtlasMapLayer,
    activePortals: List<LayerPortal>,
    regionPins: List<TtrpgPin>,
    visiblePins: List<TtrpgPin>,
    outbreaks: List<MassOutbreak>,
    clock: WorldClockState,
    weather: RegionWeather,
    gmView: Boolean,
    showRoutes: Boolean,
    showAllRouteLabels: Boolean,
    scale: Float,
    imgLeft: Float,
    imgTop: Float,
    tileW: Float,
    tileH: Float,
    partyX: Int,
    partyY: Int,
    activePlan: TravelPlan?,
    rulerPoints: List<RulerPoint>,
    perfProfile: ResolvedPerfProfile,
    allPokemon: List<PokemonSummary>,
    liveActorPhaseOut: MutableFloatState,
    activeSeason: WorldSeason = WorldSeason.SPRING,
    finderHit: SpeciesFinderHit? = null,
    artStyle: AtlasArtStyle = AtlasArtStyle.PIXEL_DS,
    teamTokens: List<AtlasTeamToken> = emptyList(),
    selectedTeamId: Long = -1L,
    teamNamesById: Map<Long, String> = emptyMap(),
    hiddenPinIds: Set<String> = emptySet()
) {
    // Demand-gated monotonic frame clock: 0% idle CPU in Ultra Perf mode, no composition writes!
    val beaconPhaseState = remember { mutableFloatStateOf(0f) }
    val actorPhaseState = remember { mutableFloatStateOf(0f) }
    val shouldTick = perfProfile.enableLiveLoop && perfProfile.animationIntervalMs > 0L
    LaunchedEffect(shouldTick, perfProfile.animationIntervalMs) {
        AtlasRenderStats.isIdleLoopSleeping = !shouldTick
        if (!shouldTick) return@LaunchedEffect
        val minIntervalNs = perfProfile.animationIntervalMs.coerceAtLeast(16L) * 1_000_000L
        val startNs = withFrameNanos { it }
        var lastEmitNs = startNs
        while (true) {
            withFrameNanos { nowNs ->
                if (nowNs - lastEmitNs >= minIntervalNs) {
                    lastEmitNs = nowNs
                    val elapsedSec = ((nowNs - startNs).coerceAtLeast(0L)) / 1_000_000_000f
                    beaconPhaseState.floatValue = (elapsedSec % 1.8f) / 1.8f
                    val monotonicPhase = elapsedSec / 9f
                    actorPhaseState.floatValue = monotonicPhase
                    liveActorPhaseOut.floatValue = monotonicPhase
                }
            }
        }
    }

    // Pre-baked PathEffect ring buffer & hoisted DrawScope resources (zero allocations per frame)
    val routeDashRing = remember {
        Array(8) { i ->
            PathEffect.dashPathEffect(floatArrayOf(12f, 8f), -(i * 5f))
        }
    }
    val routeStrokeRing = remember(routeDashRing) {
        Array(8) { i ->
            Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = routeDashRing[i])
        }
    }
    val routeHaloStroke = remember { Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val rulerHaloStroke = remember { Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val rulerDash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) }
    val rulerLineStroke = remember(rulerDash) { Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = rulerDash) }
    val roamerPathDash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val roamerPathStroke = remember(roamerPathDash) { Stroke(1.8f, pathEffect = roamerPathDash) }
    val portalStroke = remember { Stroke(2.2f) }
    val outbreakPulseStroke = remember { Stroke(3f) }
    val finderZoneStroke = remember { Stroke(width = 3f) }
    val finderShrineStroke = remember { Stroke(width = 3.5f) }
    val ferryStroke = remember { Stroke(2f) }
    val roamerBoostedStroke = remember { Stroke(3f) }
    val roamerNormalStroke = remember { Stroke(2.2f) }
    val pinBeaconStroke = remember { Stroke(3f) }
    val pinBadgeRingStroke = remember { Stroke(1.6f) }
    val tokenHaloStroke = remember { Stroke(3f) }
    val stackBadgeStroke = remember { Stroke(1.5f) }
    val scratchPath = remember { Path() }

    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.argb(220, 10, 15, 26))
        }
    }
    val codePaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val routeTextPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val routeBgPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.FILL } }
    val routeStrokePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 2.2f } }
    val routeRect = remember { android.graphics.RectF() }

    val amberCol = TacticalAmber
    val emeraldCol = TacticalEmerald
    val cyanCol = ScannerCyan
    val crimsonCol = SensorCrimson
    val cloudShadowCol = remember { Color(0xFF0E1D33).copy(alpha = 0.08f) }
    val habitatLineCol = remember(emeraldCol) { emeraldCol.copy(alpha = 0.58f) }
    val routeBlueCol = remember { Color(0xFF38BDF8) }
    val blackHalo45 = remember { Color.Black.copy(alpha = 0.45f) }
    val blackHalo40 = remember { Color.Black.copy(alpha = 0.40f) }
    val blackHalo35 = remember { Color.Black.copy(alpha = 0.35f) }
    val blackHalo50 = remember { Color.Black.copy(alpha = 0.50f) }
    val hiddenPinRingCol = remember { Color(0xFFFEF3C7) }
    val shinyStarCol = remember { Color(0xFFFEF08A) }
    val ferryStrokeCol = remember { Color(0xFF0284C7) }
    val tokenDarkBgCol = remember { Color(0xFF0F172A) }
    val tokenOffWhiteCol = remember { Color(0xFFF8FAFC) }
    val birdSkyCol = remember { Color(0xFFFFFFFF) }
    val birdLandCol = remember { Color(0xFF0F172A) }
    val toriiTopCol = remember { Color(0xFF7F1D1D) }
    val toriiRedCol = remember { Color(0xFFDC2626) }
    val ruinTopCol = remember { Color(0xFF1E1B4B) }
    val ruinPillarCol = remember { Color(0xFF4C1D95) }
    val ruinDoorCol = remember { Color(0xFF090D16) }
    val volcanoFillCol = remember { Color(0xFF450A0A) }
    val volcanoGlowBaseCol = remember { Color(0xFFFB923C) }

    val buildingLodCategories = remember {
        setOf(
            TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.CITY,
            TtrpgPinCategory.TOWN, TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE
        )
    }
    val alwaysLabelCategories = remember {
        setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.LEAGUE)
    }
    val truncatedTeamLabels = remember(teamTokens, teamNamesById) {
        HashMap<Long, String>(teamTokens.size).apply {
            teamTokens.forEach { tok ->
                val raw = teamNamesById[tok.teamId] ?: "PARTY"
                put(tok.teamId, if (raw.length > 10) raw.take(9) + "…" else raw)
            }
        }
    }
    val tokenSlotInfo = remember(teamTokens) {
        val grouped = teamTokens.groupBy { it.tileX to it.tileY }
        HashMap<Long, Pair<Int, Int>>(teamTokens.size).apply {
            grouped.values.forEach { group ->
                group.forEachIndexed { idx, tok ->
                    put(tok.teamId, idx to group.size)
                }
            }
        }
    }
    val stackBadgeOwnerByTile = remember(teamTokens, selectedTeamId) {
        val grouped = teamTokens.groupBy { it.tileX to it.tileY }
        HashMap<Pair<Int, Int>, Long>(grouped.size).apply {
            grouped.forEach { (tile, group) ->
                if (group.size > 1) {
                    val owner = group.firstOrNull { it.teamId == selectedTeamId } ?: group.last()
                    put(tile, owner.teamId)
                }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val beaconPhase = beaconPhaseState.floatValue
        val actorPhase = actorPhaseState.floatValue
        val routeStroke = routeStrokeRing[(beaconPhase * 8f).toInt() and 7]

        // 0. Optional Habitat Zone boundary contour lines (zero per-frame allocation)
        if (showHabitatZones && activeLayer == AtlasMapLayer.SURFACE) {
            val segs = ecologyMap.boundarySegments
            var i = 0
            while (i + 3 < segs.size) {
                val x0 = imgLeft + segs[i] * tileW
                val y0 = imgTop + segs[i + 1] * tileH
                val x1 = imgLeft + segs[i + 2] * tileW
                val y1 = imgTop + segs[i + 3] * tileH
                if (x1 >= -8f && x0 <= size.width + 8f && y1 >= -8f && y0 <= size.height + 8f) {
                    drawLine(habitatLineCol, Offset(x0, y0), Offset(x1, y1), strokeWidth = 1.6f)
                }
                i += 4
            }
        }

        // 1. Subtle atmospheric wash (Pixel DS already bakes real Season & Time palettes directly into sprites)
        if (activeLayer == AtlasMapLayer.SURFACE && perfProfile.enableAmbientFx) {
            if (artStyle != AtlasArtStyle.PIXEL_DS) {
                if (activeSeason.terrainTintArgb != 0L) {
                    drawRect(Color(activeSeason.terrainTintArgb))
                }
                if (clock.timeOfDay.tintAlpha > 0f) {
                    drawRect(Color(clock.timeOfDay.tintArgb).copy(alpha = clock.timeOfDay.tintAlpha))
                }
            }
            if (weather.tintAlpha > 0f) {
                drawRect(Color(weather.tintArgb).copy(alpha = weather.tintAlpha))
            }
            // Drifting DS pixel cloud shadows gliding across the landscape
            if (artStyle == AtlasArtStyle.PIXEL_DS && perfProfile.enableCloudShadows) {
                val drift = (actorPhase * size.width * 1.4f)
                for (ci in 0 until 3) {
                    val cw = (110f + ci * 42f)
                    val ch = (42f + ci * 14f)
                    val cx = ((ci * 260f + drift) % (size.width + cw)) - cw
                    val cy = 90f + ci * (size.height * 0.28f)
                    drawRect(cloudShadowCol, Offset(cx, cy), Size(cw, ch))
                    drawRect(cloudShadowCol, Offset(cx + 18f, cy - 12f), Size(cw * 0.65f, 12f))
                }
            }
        }

        // 1b. Species & Zone Finder highlight beacons
        if (activeLayer == AtlasMapLayer.SURFACE && finderHit != null && !finderHit.isEmpty) {
            val pulse = if (shouldTick) 1f + 0.18f * sin(beaconPhase * 6.28f) else 1f
            finderHit.matchingZones.forEach { z ->
                val cx = imgLeft + (z.centroidX + 0.5f) * tileW
                val cy = imgTop + (z.centroidY + 0.5f) * tileH
                drawCircle(cyanCol.copy(alpha = 0.22f), radius = (tileW * 2.2f * pulse).coerceAtLeast(18f), center = Offset(cx, cy))
                drawCircle(cyanCol, radius = (tileW * 1.4f).coerceAtLeast(12f), center = Offset(cx, cy), style = finderZoneStroke)
            }
            finderHit.matchingShrines.forEach { pin ->
                val cx = imgLeft + (pin.tileX + 0.5f) * tileW
                val cy = imgTop + (pin.tileY + 0.5f) * tileH
                drawCircle(amberCol, radius = (tileW * 1.6f * pulse).coerceAtLeast(14f), center = Offset(cx, cy), style = finderShrineStroke)
            }
        }

        // Note: weather particles are rendered exclusively by AtlasLivingFxLayer so
        // the user's "Disable Weather FX" toggle cleanly suppresses all precipitation.

        // 2b. Sky / Underground Portal Diamonds across active layer (reusing scratchPath)
        activePortals.forEach { p ->
            val px = imgLeft + (p.tileX + 0.5f) * tileW
            val py = imgTop + (p.tileY + 0.5f) * tileH
            if (px < -40f || px > size.width + 40f || py < -40f || py > size.height + 40f) return@forEach
            val pColor = if (p.toLayer == AtlasMapLayer.SKY) cyanCol else amberCol
            val d = 8f
            scratchPath.reset()
            scratchPath.moveTo(px, py - d); scratchPath.lineTo(px + d, py); scratchPath.lineTo(px, py + d); scratchPath.lineTo(px - d, py); scratchPath.close()
            drawPath(scratchPath, Color.White)
            drawPath(scratchPath, pColor, style = portalStroke)
        }

        // 3. Planned Travel Route (reuses scratchPath)
        activePlan?.let { plan ->
            if (plan.path.size >= 2) {
                scratchPath.reset()
                scratchPath.moveTo(imgLeft + (plan.path[0].x + 0.5f) * tileW, imgTop + (plan.path[0].y + 0.5f) * tileH)
                for (i in 1 until plan.path.size) {
                    scratchPath.lineTo(imgLeft + (plan.path[i].x + 0.5f) * tileW, imgTop + (plan.path[i].y + 0.5f) * tileH)
                }
                drawPath(scratchPath, blackHalo45, style = routeHaloStroke)
                drawPath(scratchPath, routeBlueCol, style = routeStroke)
                val dest = plan.path.last()
                drawCircle(routeBlueCol, 10f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
                drawCircle(Color.White, 5f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
            }
        }

        // 4. Multi-point Ruler polyline (reuses scratchPath & rulerDash)
        if (rulerPoints.isNotEmpty()) {
            if (rulerPoints.size >= 2) {
                scratchPath.reset()
                scratchPath.moveTo(imgLeft + (rulerPoints[0].x + 0.5f) * tileW, imgTop + (rulerPoints[0].y + 0.5f) * tileH)
                for (i in 1 until rulerPoints.size) {
                    scratchPath.lineTo(imgLeft + (rulerPoints[i].x + 0.5f) * tileW, imgTop + (rulerPoints[i].y + 0.5f) * tileH)
                }
                drawPath(scratchPath, blackHalo40, style = rulerHaloStroke)
                drawPath(scratchPath, amberCol, style = rulerLineStroke)
            }
            rulerPoints.forEachIndexed { idx, pt ->
                val cx = imgLeft + (pt.x + 0.5f) * tileW
                val cy = imgTop + (pt.y + 0.5f) * tileH
                drawCircle(Color.White, 9f, Offset(cx, cy))
                drawCircle(if (idx == 0) emeraldCol else amberCol, 6f, Offset(cx, cy))
            }
        }

        // 5. Viewport-culled Route Plaques (crisp square pixel plaques in DS mode)
        if (showRoutes && region.routeLabels.isNotEmpty()) {
            routeStrokePaint.strokeWidth = 2.2f
            val nativeCanvas = drawContext.canvas.nativeCanvas
            region.routeLabels.forEachIndexed { idx, rl ->
                if (!gmView && !region.isExplored(rl.tileX, rl.tileY)) return@forEachIndexed
                if (!showAllRouteLabels && idx % 2 != 0 && !rl.name.contains("Victory", ignoreCase = true)) return@forEachIndexed
                val rx = imgLeft + (rl.tileX + 0.5f) * tileW
                val ry = imgTop + (rl.tileY + 0.5f) * tileH
                if (rx < -80f || rx > size.width + 80f || ry < -40f || ry > size.height + 40f) return@forEachIndexed

                val isVictory = rl.name.contains("Victory", ignoreCase = true)
                val plaqueText = when {
                    isVictory -> "Victory Rd"
                    rl.isSea -> "SR${rl.number}"
                    else -> "R${rl.number}"
                }
                val tSize = (15f + (scale - 1f) * 2.2f).coerceIn(14f, 22f)
                routeTextPaint.textSize = tSize
                val textW = routeTextPaint.measureText(plaqueText)
                val padH = 9f
                val halfH = tSize * 0.72f
                routeRect.set(rx - textW / 2f - padH, ry - halfH, rx + textW / 2f + padH, ry + halfH)

                routeBgPaint.color = when {
                    isVictory -> android.graphics.Color.rgb(254, 243, 199)
                    rl.isSea -> android.graphics.Color.rgb(224, 242, 254)
                    else -> android.graphics.Color.argb(244, 255, 255, 255)
                }
                routeStrokePaint.color = when {
                    isVictory -> android.graphics.Color.rgb(180, 83, 9)
                    rl.isSea -> android.graphics.Color.rgb(2, 132, 199)
                    else -> android.graphics.Color.rgb(30, 58, 138)
                }
                routeTextPaint.color = routeStrokePaint.color
                val corner = if (artStyle == AtlasArtStyle.PIXEL_DS) 2f else halfH
                nativeCanvas.drawRoundRect(routeRect, corner, corner, routeBgPaint)
                nativeCanvas.drawRoundRect(routeRect, corner, corner, routeStrokePaint)
                nativeCanvas.drawText(plaqueText, rx, ry + tSize * 0.34f, routeTextPaint)
            }
        }

        // 6. Viewport-culled Mass Outbreaks with DS pixel shiny twinkle
        outbreaks.forEach { ob ->
            if (!gmView && !region.isExplored(ob.tileX, ob.tileY)) return@forEach
            val ox = imgLeft + (ob.tileX + 0.5f) * tileW
            val oy = imgTop + (ob.tileY + 0.5f) * tileH
            if (ox < -60f || ox > size.width + 60f || oy < -60f || oy > size.height + 60f) return@forEach
            drawCircle(amberCol.copy(alpha = (1f - beaconPhase) * 0.7f), 14f + beaconPhase * 24f, Offset(ox, oy), style = outbreakPulseStroke)
            drawCircle(Color.White, 10f, Offset(ox, oy))
            drawCircle(emeraldCol, 7.5f, Offset(ox, oy))
            // Crisp 4-point DS pixel shiny star orbiting outbreak marker
            val ang = actorPhase * 6.283f + ob.tileX
            val sx = ox + cos(ang.toDouble()).toFloat() * 14f
            val sy = oy + sin(ang.toDouble()).toFloat() * 14f
            val starR = if (beaconPhase < 0.5f) 5f else 3f
            drawRect(shinyStarCol, Offset(sx - starR, sy - 1.5f), Size(starR * 2f, 3f))
            drawRect(shinyStarCol, Offset(sx - 1.5f, sy - starR), Size(3f, starR * 2f))
        }

        // 6b. Ambient migrating DS pixel bird flocks (zero allocations, lightweight)
        if (activeLayer != AtlasMapLayer.UNDERGROUND) {
            val flockCount = if (activeLayer == AtlasMapLayer.SKY) 6 else 4
            val flapUp = ((actorPhase * 12f).toInt() and 1) == 0
            val birdCol = if (activeLayer == AtlasMapLayer.SKY) birdSkyCol else birdLandCol
            for (fi in 0 until flockCount) {
                val baseFx = ((actorPhase * region.width + fi * (region.width / flockCount.toFloat())) % region.width)
                val baseFy = (((region.seed.toInt() and 63) + fi * 17) % region.height.coerceAtLeast(16)).toFloat()
                val bx = imgLeft + baseFx * tileW
                val by = imgTop + baseFy * tileH + sin((actorPhase * 6.283f + fi).toDouble()).toFloat() * 10f
                if (bx !in -40f..(size.width + 40f) || by !in -40f..(size.height + 40f)) continue
                for (bi in 0 until 3) {
                    val ox = bx - bi * 10f
                    val oy = by + (if (bi == 1) -5f else if (bi == 2) 5f else 0f)
                    val wy = if (flapUp) -3f else 2f
                    drawLine(birdCol, Offset(ox - 4f, oy + wy), Offset(ox, oy), strokeWidth = 2f)
                    drawLine(birdCol, Offset(ox, oy), Offset(ox + 4f, oy + wy), strokeWidth = 2f)
                }
            }
        }

        // 7-9. Surface-only ferries, roaming legendaries, and POI markers
        if (activeLayer == AtlasMapLayer.SURFACE) {
            // 7. Animated Ferry Vessels sailing between Harbor Ports (reuses scratchPath)
            val ferries = WorldSimulationEngine.computeRegionFerries(region, regionPins, clock.hour, actorPhase)
            ferries.forEach { v ->
                val fx = imgLeft + v.curX * tileW
                val fy = imgTop + v.curY * tileH
                if (fx < -40f || fx > size.width + 40f || fy < -40f || fy > size.height + 40f) return@forEach
                rotate(degrees = v.headingDeg, pivot = Offset(fx, fy)) {
                    scratchPath.reset()
                    scratchPath.moveTo(fx + 10f, fy)
                    scratchPath.lineTo(fx - 7f, fy - 5f)
                    scratchPath.lineTo(fx - 9f, fy)
                    scratchPath.lineTo(fx - 7f, fy + 5f)
                    scratchPath.close()
                    drawPath(scratchPath, Color.White)
                    drawPath(scratchPath, ferryStrokeCol, style = ferryStroke)
                    drawCircle(crimsonCol, 2.5f, Offset(fx - 1f, fy))
                }
            }

            // 8. Authentic Roaming Legendary Actors
            if (gmView) {
                val roamers = WorldSimulationEngine.computeRoamers(world, region, clock.hour, actorPhase, allPokemon, weather, ecologyMap)
                roamers.forEach { r ->
                    val auraColor = if (r.isPeakActivity) amberCol else if (r.isBoosted) emeraldCol else cyanCol
                    if ((scale >= 1.25f || r.isBoosted) && r.pathWaypoints.size >= 3) {
                        scratchPath.reset()
                        scratchPath.moveTo(imgLeft + r.pathWaypoints[0].first * tileW, imgTop + r.pathWaypoints[0].second * tileH)
                        for (wi in 1 until r.pathWaypoints.size) {
                            scratchPath.lineTo(imgLeft + r.pathWaypoints[wi].first * tileW, imgTop + r.pathWaypoints[wi].second * tileH)
                        }
                        scratchPath.close()
                        drawPath(scratchPath, auraColor.copy(alpha = if (r.isBoosted) 0.28f else 0.14f), style = roamerPathStroke)
                    }
                    r.trail.forEachIndexed { idx, (tx, ty) ->
                        val ax = imgLeft + tx * tileW
                        val ay = imgTop + ty * tileH
                        drawCircle(auraColor.copy(alpha = (0.65f - idx * 0.095f).coerceAtLeast(0.08f)), 4.6f - idx * 0.55f, Offset(ax, ay))
                    }
                    val rx = imgLeft + r.curX * tileW
                    val ry = imgTop + r.curY * tileH
                    if (rx in -48f..(size.width + 48f) && ry in -48f..(size.height + 48f)) {
                        val pulseMax = if (r.isPeakActivity) 26f else if (r.isBoosted) 20f else 15f
                        drawCircle(auraColor.copy(alpha = (1f - beaconPhase) * if (r.isBoosted) 0.9f else 0.65f), 11f + beaconPhase * pulseMax, Offset(rx, ry), style = if (r.isBoosted) roamerBoostedStroke else roamerNormalStroke)
                        drawCircle(Color.White, 9.5f, Offset(rx, ry))
                        drawCircle(auraColor, 6.5f, Offset(rx, ry))
                        labelPaint.textSize = (15f + (scale - 1f) * 1.8f).coerceIn(14f, 20f)
                        drawContext.canvas.nativeCanvas.drawText(r.displayName, rx, ry - 14f, labelPaint)
                    }
                }
            }

            // 9. Viewport-culled POI Markers (skip pins currently collapsed into cluster badges)
            visiblePins.forEach { pin ->
                if (pin.id in hiddenPinIds) return@forEach
                if (!gmView && !region.isExplored(pin.tileX, pin.tileY) && pin.category != TtrpgPinCategory.TOWN) return@forEach
                val px = imgLeft + (pin.tileX + 0.5f) * tileW
                val py = imgTop + (pin.tileY + 0.5f) * tileH
                if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 80f) return@forEach

                val pinColor = Color(pin.category.colorArgb)
                val isBuildingLod = (artStyle == AtlasArtStyle.PIXEL_DS && scale >= 1.25f) ||
                    (scale >= 2.35f && pin.category in buildingLodCategories)
                val radius = (11f + (scale - 1f) * 2.0f).coerceIn(11f, 20f)
                if (pin.category == TtrpgPinCategory.SHRINE || pin.category == TtrpgPinCategory.ROAMING) {
                    drawCircle(pinColor.copy(alpha = (1f - beaconPhase) * 0.65f), radius + beaconPhase * 22f, Offset(px, py), style = pinBeaconStroke)
                }
                if (!isBuildingLod) {
                    drawCircle(blackHalo35, radius + 2.5f, Offset(px, py + 2.5f))
                    drawCircle(if (!pin.discovered) hiddenPinRingCol else Color.White, radius + 2.5f, Offset(px, py))
                    drawCircle(pinColor, radius, Offset(px, py))
                    codePaint.textSize = (radius * 1.05f).coerceIn(14f, 22f)
                    drawContext.canvas.nativeCanvas.drawText(pin.category.code.take(1), px, py + codePaint.textSize * 0.35f, codePaint)
                } else {
                    // Micro-landmark silhouettes for crisp regional storytelling (zero per-frame alloc)
                    when (pin.category) {
                        TtrpgPinCategory.PORT -> {
                            drawRect(tokenDarkBgCol, Offset(px - 6f, py - 18f), Size(12f, 19f))
                            drawRect(Color.White, Offset(px - 4.5f, py - 16f), Size(9f, 15f))
                            drawRect(crimsonCol, Offset(px - 4.5f, py - 10f), Size(9f, 4f))
                            drawRect(shinyStarCol, Offset(px - 3f, py - 19f), Size(6f, 4f))
                            if (shouldTick) {
                                val beamSide = if (beaconPhase < 0.5f) 1f else -1f
                                drawLine(
                                    shinyStarCol.copy(alpha = 0.38f),
                                    Offset(px, py - 17f),
                                    Offset(px + beamSide * (20f + beaconPhase * 8f), py - 21f),
                                    strokeWidth = 3f
                                )
                            }
                        }
                        TtrpgPinCategory.SHRINE -> {
                            drawRect(toriiTopCol, Offset(px - 11f, py - 16f), Size(22f, 3.5f))
                            drawRect(toriiRedCol, Offset(px - 9f, py - 12f), Size(18f, 2.5f))
                            drawRect(toriiRedCol, Offset(px - 6.5f, py - 13f), Size(3f, 15f))
                            drawRect(toriiRedCol, Offset(px + 3.5f, py - 13f), Size(3f, 15f))
                        }
                        TtrpgPinCategory.DUNGEON -> {
                            drawRect(ruinTopCol, Offset(px - 9f, py - 14f), Size(18f, 4f))
                            drawRect(ruinPillarCol, Offset(px - 8f, py - 10f), Size(4.5f, 12f))
                            drawRect(ruinPillarCol, Offset(px + 3.5f, py - 10f), Size(4.5f, 12f))
                            drawRect(ruinDoorCol, Offset(px - 3.5f, py - 10f), Size(7f, 11f))
                        }
                        TtrpgPinCategory.DANGER -> {
                            scratchPath.reset()
                            scratchPath.moveTo(px - 12f, py + 2f)
                            scratchPath.lineTo(px - 5f, py - 12f)
                            scratchPath.lineTo(px + 5f, py - 12f)
                            scratchPath.lineTo(px + 12f, py + 2f)
                            scratchPath.close()
                            drawPath(scratchPath, volcanoFillCol)
                            drawPath(scratchPath, toriiRedCol, style = pinBadgeRingStroke)
                            val glowAlpha = if (shouldTick) 0.55f + 0.35f * sin(beaconPhase * 6.28f) else 0.7f
                            drawRect(volcanoGlowBaseCol.copy(alpha = glowAlpha), Offset(px - 4f, py - 12.5f), Size(8f, 3f))
                        }
                        else -> Unit
                    }
                    drawCircle(pinColor, 8.5f, Offset(px + tileW * 0.32f, py - tileH * 0.32f))
                    drawCircle(Color.White, 8.5f, Offset(px + tileW * 0.32f, py - tileH * 0.32f), style = pinBadgeRingStroke)
                }

                val showLabel = scale >= 1.75f || pin.category in alwaysLabelCategories
                if (showLabel) {
                    labelPaint.textSize = (18f + (scale - 1f) * 2.2f).coerceIn(18f, 26f)
                    val ly = if (isBuildingLod) py + tileH * 0.56f else py + radius + 20f
                    drawContext.canvas.nativeCanvas.drawText(pin.title, px, ly, labelPaint)
                }
            }
        } else {
            // Sky & Underground portal names
            labelPaint.textSize = (16f + (scale - 1f) * 2f).coerceIn(16f, 22f)
            activePortals.forEach { p ->
                val px = imgLeft + (p.tileX + 0.5f) * tileW
                val py = imgTop + (p.tileY + 0.5f) * tileH
                if (px in -80f..(size.width + 80f) && py in -40f..(size.height + 40f)) {
                    drawContext.canvas.nativeCanvas.drawText(p.label, px, py + 24f, labelPaint)
                }
            }
        }

        // 10. Multi-Team / Party Tokens (parked teams first, selected team on top with DS cursor brackets)
        if (teamTokens.isNotEmpty()) {
            // Draw parked teams first so the actively controlled team always sits cleanly on top
            for (pass in 0..1) {
                teamTokens.forEach { tok ->
                    val isSel = tok.teamId == selectedTeamId
                    if ((pass == 1) != isSel) return@forEach
                    val (stackIdx, stackSize) = tokenSlotInfo[tok.teamId] ?: (0 to 1)
                    val fanStep = if (stackSize > 1) 10f else 0f
                    val fanOffset = (stackIdx - (stackSize - 1) * 0.5f) * fanStep
                    val ptx = imgLeft + (tok.tileX + 0.5f) * tileW + fanOffset
                    val pty = imgTop + (tok.tileY + 0.5f) * tileH - fanOffset * 0.5f
                    if (ptx < -80f || ptx > size.width + 80f || pty < -80f || pty > size.height + 80f) return@forEach

                    val baseR = if (isSel) 15f else 12.5f
                    val pr = (baseR + (scale - 1f) * 1.8f).coerceIn(baseR, if (isSel) 24f else 20f)
                    val tokCol = Color(tok.colorArgb)

                    if (isSel) {
                        drawCircle(
                            amberCol.copy(alpha = (1f - beaconPhase) * 0.85f),
                            pr + 3f + beaconPhase * 16f,
                            Offset(ptx, pty),
                            style = tokenHaloStroke
                        )
                        val bHalf = pr + 7f
                        val bLen = 6f
                        drawLine(amberCol, Offset(ptx - bHalf, pty - bHalf), Offset(ptx - bHalf + bLen, pty - bHalf), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx - bHalf, pty - bHalf), Offset(ptx - bHalf, pty - bHalf + bLen), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx + bHalf, pty - bHalf), Offset(ptx + bHalf - bLen, pty - bHalf), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx + bHalf, pty - bHalf), Offset(ptx + bHalf, pty - bHalf + bLen), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx - bHalf, pty + bHalf), Offset(ptx - bHalf + bLen, pty + bHalf), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx - bHalf, pty + bHalf), Offset(ptx - bHalf, pty + bHalf - bLen), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx + bHalf, pty + bHalf), Offset(ptx + bHalf - bLen, pty + bHalf), strokeWidth = 2.6f)
                        drawLine(amberCol, Offset(ptx + bHalf, pty + bHalf), Offset(ptx + bHalf, pty + bHalf - bLen), strokeWidth = 2.6f)
                    }

                    val badgeHalf = pr
                    val framePad = 2.5f
                    drawRect(
                        color = blackHalo50,
                        topLeft = Offset(ptx - badgeHalf - framePad, pty - badgeHalf - framePad + 3f),
                        size = Size((badgeHalf + framePad) * 2f, (badgeHalf + framePad) * 2f)
                    )
                    drawRect(
                        color = if (isSel) amberCol else tokenOffWhiteCol,
                        topLeft = Offset(ptx - badgeHalf - framePad, pty - badgeHalf - framePad),
                        size = Size((badgeHalf + framePad) * 2f, (badgeHalf + framePad) * 2f)
                    )
                    drawRect(
                        color = tokenDarkBgCol,
                        topLeft = Offset(ptx - badgeHalf - 0.8f, pty - badgeHalf - 0.8f),
                        size = Size((badgeHalf + 0.8f) * 2f, (badgeHalf + 0.8f) * 2f)
                    )
                    drawRect(
                        color = tokCol,
                        topLeft = Offset(ptx - badgeHalf + 0.8f, pty - badgeHalf + 0.8f),
                        size = Size((badgeHalf - 0.8f) * 2f, (badgeHalf - 0.8f) * 2f)
                    )

                    drawAtlasTokenSymbol(
                        symbol = tok.symbol,
                        center = Offset(ptx, pty),
                        radius = pr * 0.62f,
                        color = Color.White,
                        scratchPath = scratchPath
                    )

                    // Draw ×N stack badge strictly once per stacked tile
                    if (stackSize > 1 && stackBadgeOwnerByTile[tok.tileX to tok.tileY] == tok.teamId) {
                        val badgeLabel = "×$stackSize"
                        val bx = ptx + badgeHalf + 1f
                        val by = pty - badgeHalf - 1f
                        drawRect(tokenDarkBgCol, Offset(bx - 12f, by - 9f), Size(24f, 16f))
                        drawRect(amberCol, Offset(bx - 12f, by - 9f), Size(24f, 16f), style = stackBadgeStroke)
                        routeTextPaint.textSize = 11f
                        routeTextPaint.color = android.graphics.Color.rgb(254, 243, 199)
                        drawContext.canvas.nativeCanvas.drawText(badgeLabel, bx, by + 3f, routeTextPaint)
                    }

                    val shortLabel = truncatedTeamLabels[tok.teamId] ?: "PARTY"
                    routeTextPaint.textSize = if (isSel) 15f else 13f
                    val textW = routeTextPaint.measureText(shortLabel)
                    val ly = pty + badgeHalf + 17f
                    routeRect.set(
                        ptx - textW * 0.5f - 6f,
                        ly - 13f,
                        ptx + textW * 0.5f + 6f,
                        ly + 4.5f
                    )
                    routeBgPaint.color = if (isSel) 0xEE0F172A.toInt() else 0xCC0F172A.toInt()
                    routeStrokePaint.color = if (isSel) 0xFFD97706.toInt() else (tok.colorArgb or 0xFF000000L).toInt()
                    routeStrokePaint.strokeWidth = if (isSel) 2f else 1.4f
                    drawContext.canvas.nativeCanvas.drawRoundRect(routeRect, 3f, 3f, routeBgPaint)
                    drawContext.canvas.nativeCanvas.drawRoundRect(routeRect, 3f, 3f, routeStrokePaint)
                    routeTextPaint.color = if (isSel) android.graphics.Color.rgb(254, 243, 199) else android.graphics.Color.WHITE
                    drawContext.canvas.nativeCanvas.drawText(shortLabel, ptx, ly, routeTextPaint)
                }
            }
            routeStrokePaint.strokeWidth = 2.2f
        } else {
            val ptx = imgLeft + (partyX + 0.5f) * tileW
            val pty = imgTop + (partyY + 0.5f) * tileH
            val pr = (13f + (scale - 1f) * 1.8f).coerceIn(13f, 22f)
            drawCircle(amberCol.copy(alpha = (1f - beaconPhase) * 0.8f), pr + beaconPhase * 18f, Offset(ptx, pty), style = finderShrineStroke)
            drawCircle(blackHalo45, pr + 3f, Offset(ptx, pty + 3f))
            drawCircle(Color.White, pr + 3f, Offset(ptx, pty))
            drawCircle(crimsonCol, pr, Offset(ptx, pty))
            drawCircle(Color.White, pr * 0.38f, Offset(ptx, pty))
        }
    }
}

/**
 * Shared vector geometric renderer for Atlas team tokens so both the live map
 * Canvas and the DS Team Token Roster Strip show identical crisp pixel-sharp icons.
 */
internal fun DrawScope.drawAtlasTokenSymbol(
    symbol: AtlasTokenSymbol,
    center: Offset,
    radius: Float,
    color: Color,
    scratchPath: Path = Path()
) {
    val cx = center.x
    val cy = center.y
    val r = radius
    when (symbol) {
        AtlasTokenSymbol.CIRCLE -> {
            drawCircle(color, radius = r * 0.86f, center = center)
        }
        AtlasTokenSymbol.SQUARE -> {
            val s = r * 1.48f
            drawRect(color, topLeft = Offset(cx - s * 0.5f, cy - s * 0.5f), size = Size(s, s))
        }
        AtlasTokenSymbol.DIAMOND -> {
            scratchPath.reset()
            scratchPath.moveTo(cx, cy - r * 1.05f)
            scratchPath.lineTo(cx + r * 0.92f, cy)
            scratchPath.lineTo(cx, cy + r * 1.05f)
            scratchPath.lineTo(cx - r * 0.92f, cy)
            scratchPath.close()
            drawPath(scratchPath, color)
        }
        AtlasTokenSymbol.TRIANGLE -> {
            scratchPath.reset()
            scratchPath.moveTo(cx, cy - r * 1.0f)
            scratchPath.lineTo(cx + r * 0.98f, cy + r * 0.80f)
            scratchPath.lineTo(cx - r * 0.98f, cy + r * 0.80f)
            scratchPath.close()
            drawPath(scratchPath, color)
        }
        AtlasTokenSymbol.STAR -> {
            scratchPath.reset()
            val outer = r * 1.08f
            val inner = r * 0.46f
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * (PI / 5.0)
                val rad = if (i % 2 == 0) outer else inner
                val x = cx + (cos(angle) * rad).toFloat()
                val y = cy + (sin(angle) * rad).toFloat()
                if (i == 0) scratchPath.moveTo(x, y) else scratchPath.lineTo(x, y)
            }
            scratchPath.close()
            drawPath(scratchPath, color)
        }
        AtlasTokenSymbol.SPARK -> {
            scratchPath.reset()
            val outer = r * 1.12f
            val inner = r * 0.30f
            for (i in 0 until 8) {
                val angle = -PI / 2.0 + i * (PI / 4.0)
                val rad = if (i % 2 == 0) outer else inner
                val x = cx + (cos(angle) * rad).toFloat()
                val y = cy + (sin(angle) * rad).toFloat()
                if (i == 0) scratchPath.moveTo(x, y) else scratchPath.lineTo(x, y)
            }
            scratchPath.close()
            drawPath(scratchPath, color)
        }
        AtlasTokenSymbol.HEX -> {
            scratchPath.reset()
            for (i in 0 until 6) {
                val angle = -PI / 2.0 + i * (PI / 3.0)
                val x = cx + (cos(angle) * r * 1.0f).toFloat()
                val y = cy + (sin(angle) * r * 1.0f).toFloat()
                if (i == 0) scratchPath.moveTo(x, y) else scratchPath.lineTo(x, y)
            }
            scratchPath.close()
            drawPath(scratchPath, color)
        }
        AtlasTokenSymbol.CROSS -> {
            val thick = r * 0.62f
            val span = r * 1.88f
            drawRect(color, topLeft = Offset(cx - thick * 0.5f, cy - span * 0.5f), size = Size(thick, span))
            drawRect(color, topLeft = Offset(cx - span * 0.5f, cy - thick * 0.5f), size = Size(span, thick))
        }
    }
}
