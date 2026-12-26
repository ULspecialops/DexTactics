package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.ActiveWorldEvent
import com.example.domain.FactionBorderMap
import com.example.domain.MigrationCorridor
import com.example.domain.NaturalWonder
import com.example.domain.RegionWeather
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.WorldEventsAndBordersEngine
import com.example.domain.WorldSeason
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Zero-allocation live atmospheric & world-state Canvas overlay above chunked DS map tiles:
 * - Voronoi Faction Control Borders drawn straight from pre-packed FloatArray segments
 * - Named Natural Wonder pixel-diamond beacons
 * - Active World Event pulsing rings (Festivals, Storm Surges, Starfall, Rare Swarms)
 * - Moving Seasonal Herd dots travelling along HabitatZone migration corridors
 * - Glowing Pantheon aura rings around Shrine & Roaming pins
 * - Pooled primitive Weather Particles (Rain / Snow / Sand / Mist / Dusk-Night Fireflies)
 *
 * Automatically halves particle density in Eco Lite mode and calms down for Reduced Motion.
 */
@Composable
fun AtlasLivingFxLayer(
    imgLeft: Float,
    imgTop: Float,
    tileW: Float,
    tileH: Float,
    phaseState: State<Float>,
    weather: RegionWeather,
    timeOfDay: TimeOfDay,
    season: WorldSeason,
    wonders: List<NaturalWonder>,
    events: List<ActiveWorldEvent>,
    factionBorders: FactionBorderMap,
    corridors: List<MigrationCorridor>,
    pantheonPins: List<TtrpgPin>,
    showWonders: Boolean = true,
    showFactionBorders: Boolean = false,
    showWeatherFx: Boolean = true,
    ecoLite: Boolean = false,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    weatherParticleCap: Int = 36,
    pixelSnap: Boolean = false
) {
    val shouldAnimateFx = !reducedMotion && (
        (showWeatherFx && weatherParticleCap > 0) ||
            events.isNotEmpty() ||
            (corridors.isNotEmpty() && !ecoLite) ||
            (pantheonPins.isNotEmpty() && !ecoLite)
        )
    val fxSecondsState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimateFx, ecoLite) {
        if (!shouldAnimateFx) return@LaunchedEffect
        val minIntervalNs = if (ecoLite) 50_000_000L else 16_000_000L
        val startNs = withFrameNanos { it }
        var lastEmitNs = startNs
        while (true) {
            withFrameNanos { nowNs ->
                if (nowNs - lastEmitNs >= minIntervalNs) {
                    lastEmitNs = nowNs
                    fxSecondsState.floatValue = ((nowNs - startNs).coerceAtLeast(0L)) / 1_000_000_000f
                }
            }
        }
    }
    val dashBorder = remember { PathEffect.dashPathEffect(floatArrayOf(9f, 6f), 0f) }
    val diamondScratch = remember { Path() }
    val herdScratch = remember { FloatArray(16) }
    val borderOutlineCol = remember { Color(0xFF0A0F1A).copy(alpha = 0.50f) }
    val auraRoamCol = remember { Color(0xFF34D399) }
    val auraShrineCol = remember { Color(0xFFFBBF24) }
    val auraRoamFill = remember { auraRoamCol.copy(alpha = 0.18f) }
    val auraShrineFill = remember { auraShrineCol.copy(alpha = 0.18f) }
    val auraRoamStroke = remember { auraRoamCol.copy(alpha = 0.65f) }
    val auraShrineStroke = remember { auraShrineCol.copy(alpha = 0.65f) }
    val herdOutlineCol = remember { Color(0xFF0A0F1A) }
    val herdFillCol = remember { Color(0xFFA7F3D0) }
    val wonderOutlineCol = remember { Color(0xFF0A0F1A) }
    val wonderCoreCol = remember { Color.White.copy(alpha = 0.9f) }
    val rainCol = remember { Color(0xFFBAE6FD).copy(alpha = 0.38f) }
    val stormCol = remember { Color(0xFFBAE6FD).copy(alpha = 0.55f) }
    val stormFlashCol = remember { Color.White.copy(alpha = 0.14f) }
    val snowCol = remember { Color(0xFFF8FAFC).copy(alpha = 0.72f) }
    val sandCol = remember { Color(0xFFFDE68A).copy(alpha = 0.42f) }
    val mistCol = remember { Color(0xFFE2E8F0).copy(alpha = 0.12f) }
    val fireflyOuterCol = remember { Color(0xFFFEF08A) }
    val fireflyInnerCol = remember { Color(0xFFFEF9C3) }
    // Fixed zero-allocation particle seed buffer [normX, normY, speed, size] * 64
    val particleSeeds = remember {
        val count = 64
        FloatArray(count * 4).also { buf ->
            var s = 0x517CC1B727220A95L
            fun nextF(): Float {
                s = s * 6364136223846793005L + 1442695040888963407L
                return ((s ushr 40).toFloat() / (1L shl 24).toFloat()).coerceIn(0f, 1f)
            }
            for (i in 0 until count) {
                val o = i * 4
                buf[o] = nextF()
                buf[o + 1] = nextF()
                buf[o + 2] = 0.65f + nextF() * 0.9f
                buf[o + 3] = 0.7f + nextF() * 0.9f
            }
        }
    }

    val wonderStroke = remember { Stroke(width = 3.2f) }
    val auraStroke = remember { Stroke(width = 1.6f) }
    val eventStroke = remember { Stroke(width = 2.0f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = if (reducedMotion) 0f else fxSecondsState.floatValue
        val herdPhase = if (reducedMotion) 0f else phaseState.value
        val markerScale = (tileW / 16f).coerceIn(0.75f, 1.45f)

        // 1. Voronoi Faction Control Borders (viewport-culled zero-alloc FloatArray lines)
        if (showFactionBorders && factionBorders.borderSegments.size >= 4) {
            val segs = factionBorders.borderSegments
            val cols = factionBorders.segmentColorArgb
            val borderW = (2.6f * markerScale).coerceIn(1.8f, 4.0f)
            var si = 0
            var ci = 0
            while (si + 3 < segs.size && ci < cols.size) {
                val x0 = imgLeft + segs[si] * tileW
                val y0 = imgTop + segs[si + 1] * tileH
                val x1 = imgLeft + segs[si + 2] * tileW
                val y1 = imgTop + segs[si + 3] * tileH
                if (max(x0, x1) >= -8f && min(x0, x1) <= size.width + 8f &&
                    max(y0, y1) >= -8f && min(y0, y1) <= size.height + 8f
                ) {
                    val start = Offset(x0, y0)
                    val end = Offset(x1, y1)
                    val col = Color(cols[ci])
                    drawLine(borderOutlineCol, start, end, borderW + 1.8f, pathEffect = dashBorder)
                    drawLine(col.copy(alpha = 0.88f), start, end, borderW, pathEffect = dashBorder)
                }
                si += 4
                ci++
            }
        }

        // 2. Glowing Pantheon Aura Rings around Shrine & Roaming pins
        if (pantheonPins.isNotEmpty() && !ecoLite) {
            val pulse = if (reducedMotion) 1f else 0.90f + 0.16f * sin(t * 2.8f)
            for (i in pantheonPins.indices) {
                val pin = pantheonPins[i]
                val cx = imgLeft + (pin.tileX + 0.5f) * tileW
                val cy = imgTop + (pin.tileY + 0.5f) * tileH
                if (cx < -32f || cy < -32f || cx > size.width + 32f || cy > size.height + 32f) continue
                val isRoam = pin.category == TtrpgPinCategory.ROAMING
                val r = (10f * markerScale * pulse).coerceIn(7f, 22f)
                drawCircle(if (isRoam) auraRoamFill else auraShrineFill, radius = r * 1.35f, center = Offset(cx, cy))
                drawCircle(if (isRoam) auraRoamStroke else auraShrineStroke, radius = r, center = Offset(cx, cy), style = auraStroke)
            }
        }

        // 3. Moving Seasonal Herds along Migration Corridors (zero-alloc FloatArray)
        if (corridors.isNotEmpty() && !ecoLite) {
            val herdCount = WorldEventsAndBordersEngine.computeMovingHerdsInto(corridors, herdPhase * 0.12f, herdScratch)
            val hr = (3.4f * markerScale).coerceIn(2.6f, 5.4f)
            for (i in 0 until herdCount) {
                val o = i * 2
                val hx = imgLeft + (herdScratch[o] + 0.5f) * tileW
                val hy = imgTop + (herdScratch[o + 1] + 0.5f) * tileH
                if (hx < -16f || hy < -16f || hx > size.width + 16f || hy > size.height + 16f) continue
                drawCircle(herdOutlineCol, radius = hr + 1.4f, center = Offset(hx, hy))
                drawCircle(herdFillCol, radius = hr, center = Offset(hx, hy))
            }
        }

        // 4. Active World Event Pulsing Beacon Rings
        if (events.isNotEmpty()) {
            val wave = if (reducedMotion) 0.5f else (t * 0.65f) % 1f
            for (i in events.indices) {
                val e = events[i]
                val cx = imgLeft + (e.tileX + 0.5f) * tileW
                val cy = imgTop + (e.tileY + 0.5f) * tileH
                if (cx < -48f || cy < -48f || cx > size.width + 48f || cy > size.height + 48f) continue
                val col = Color(e.kind.colorArgb)
                val baseR = (10f * markerScale).coerceIn(8f, 18f)
                drawCircle(
                    color = col.copy(alpha = (1f - wave) * 0.62f),
                    radius = baseR + wave * 18f * markerScale,
                    center = Offset(cx, cy),
                    style = eventStroke
                )
                drawCircle(col.copy(alpha = 0.92f), radius = 3.8f * markerScale, center = Offset(cx, cy))
            }
        }

        // 5. Named Natural Wonder Pixel Diamonds
        if (showWonders && wonders.isNotEmpty()) {
            val d = (6.2f * markerScale).coerceIn(4.8f, 10f)
            for (i in wonders.indices) {
                val w = wonders[i]
                val cx = imgLeft + (w.tileX + 0.5f) * tileW
                val cy = imgTop + (w.tileY + 0.5f) * tileH
                if (cx < -24f || cy < -24f || cx > size.width + 24f || cy > size.height + 24f) continue
                val col = Color(w.kind.colorArgb)
                diamondScratch.reset()
                diamondScratch.moveTo(cx, cy - d)
                diamondScratch.lineTo(cx + d, cy)
                diamondScratch.lineTo(cx, cy + d)
                diamondScratch.lineTo(cx - d, cy)
                diamondScratch.close()
                drawPath(diamondScratch, color = wonderOutlineCol, style = wonderStroke)
                drawPath(diamondScratch, color = col)
                drawCircle(wonderCoreCol, radius = d * 0.28f, center = Offset(cx, cy))
            }
        }

        // 6. Pooled Primitive Weather Particles (single source of truth; respects weatherParticleCap)
        if (showWeatherFx && !reducedMotion && weatherParticleCap > 0 && size.width > 0f && size.height > 0f) {
            val isFireflyWindow = weather == RegionWeather.CLEAR && (timeOfDay == TimeOfDay.DUSK || timeOfDay == TimeOfDay.NIGHT)
            val baseCount = when {
                ecoLite -> 18
                weather == RegionWeather.STORM -> 56
                weather == RegionWeather.RAIN || weather == RegionWeather.SNOW -> 42
                weather == RegionWeather.SAND -> 36
                weather == RegionWeather.MIST -> 14
                isFireflyWindow -> 20
                else -> 0
            }
            val activeCount = minOf(baseCount, weatherParticleCap, particleSeeds.size / 4)

            if (activeCount > 0) {
                when {
                    weather == RegionWeather.RAIN || weather == RegionWeather.STORM -> {
                        val streakCol = if (weather == RegionWeather.STORM) stormCol else rainCol
                        val len = if (weather == RegionWeather.STORM) 18f else 12f
                        val dx = if (weather == RegionWeather.STORM) -7f else -3f
                        for (i in 0 until activeCount) {
                            val o = i * 4
                            val sp = particleSeeds[o + 2]
                            var px = (((particleSeeds[o] * size.width) - t * 90f * sp) % size.width + size.width) % size.width
                            var py = (((particleSeeds[o + 1] * size.height) + t * 440f * sp) % size.height + size.height) % size.height
                            if (pixelSnap) {
                                px = floor(px)
                                py = floor(py)
                                drawRect(streakCol, Offset(px, py), Size(2f, len * 0.5f))
                                drawRect(streakCol, Offset(px + dx * 0.5f, py + len * 0.5f), Size(2f, len * 0.5f))
                            } else {
                                drawLine(streakCol, Offset(px, py), Offset(px + dx, py + len), strokeWidth = 1.6f, cap = StrokeCap.Round)
                            }
                        }
                        if (weather == RegionWeather.STORM && (abs(sin(t * 0.7f)) > 0.992f)) {
                            drawRect(stormFlashCol, Offset.Zero, size)
                        }
                    }
                    weather == RegionWeather.SNOW -> {
                        for (i in 0 until activeCount) {
                            val o = i * 4
                            val sp = particleSeeds[o + 2]
                            val sz = 1.8f + particleSeeds[o + 3] * 1.8f
                            val sway = sin(t * 1.8f + i) * 14f
                            var px = (((particleSeeds[o] * size.width) + sway) % size.width + size.width) % size.width
                            var py = (((particleSeeds[o + 1] * size.height) + t * 55f * sp) % size.height + size.height) % size.height
                            if (pixelSnap) {
                                px = floor(px)
                                py = floor(py)
                                val sq = if ((i and 1) == 0) 4f else 2f
                                drawRect(snowCol, Offset(px, py), Size(sq, sq))
                            } else {
                                drawCircle(snowCol, radius = sz, center = Offset(px, py))
                            }
                        }
                    }
                    weather == RegionWeather.SAND -> {
                        for (i in 0 until activeCount) {
                            val o = i * 4
                            val sp = particleSeeds[o + 2]
                            var px = (((particleSeeds[o] * size.width) + t * 220f * sp) % size.width + size.width) % size.width
                            var py = (((particleSeeds[o + 1] * size.height) + t * 38f * sp) % size.height + size.height) % size.height
                            if (pixelSnap) {
                                px = floor(px)
                                py = floor(py)
                                drawRect(sandCol, Offset(px, py), Size(14f, 2f))
                            } else {
                                drawLine(sandCol, Offset(px, py), Offset(px + 14f, py + 2f), strokeWidth = 1.8f)
                            }
                        }
                    }
                    weather == RegionWeather.MIST -> {
                        for (i in 0 until activeCount) {
                            val o = i * 4
                            val sp = particleSeeds[o + 2]
                            var px = (((particleSeeds[o] * size.width) + t * 18f * sp) % size.width + size.width) % size.width
                            var py = particleSeeds[o + 1] * size.height
                            if (pixelSnap) {
                                px = floor(px)
                                py = floor(py)
                            }
                            drawRect(mistCol, Offset(px - 60f, py), Size(120f, 18f))
                        }
                    }
                    isFireflyWindow -> {
                        for (i in 0 until activeCount) {
                            val o = i * 4
                            val glow = (0.35f + 0.65f * abs(sin(t * 1.9f + i * 1.3f))).coerceIn(0f, 1f)
                            var px = (((particleSeeds[o] * size.width) + sin(t * 0.6f + i) * 22f) % size.width + size.width) % size.width
                            var py = (((particleSeeds[o + 1] * size.height) + sin(t * 0.8f + i * 2.1f) * 16f) % size.height + size.height) % size.height
                            if (pixelSnap) {
                                px = floor(px)
                                py = floor(py)
                                drawRect(fireflyOuterCol.copy(alpha = glow * 0.32f), Offset(px - 3f, py - 3f), Size(6f, 6f))
                                drawRect(fireflyInnerCol.copy(alpha = glow * 0.88f), Offset(px - 1f, py - 1f), Size(2f, 2f))
                            } else {
                                drawCircle(fireflyOuterCol.copy(alpha = glow * 0.32f), radius = 6.5f, center = Offset(px, py))
                                drawCircle(fireflyInnerCol.copy(alpha = glow * 0.88f), radius = 2.0f, center = Offset(px, py))
                            }
                        }
                    }
                }
            }
        }
    }
}
