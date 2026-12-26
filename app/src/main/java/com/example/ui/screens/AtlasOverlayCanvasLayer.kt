package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.AtlasRegionOverlays
import kotlin.math.max
import kotlin.math.min

private val EMPTY_FLOAT_ARRAY = FloatArray(0)

/**
 * Pure Compose Canvas layer rendering custom Atlas overlays above chunked map tiles:
 * - Translucent faction/custom Territory shading with crisp pixel-hardware rings
 * - Custom Route polylines (Road, Sea Lane, Air Lane, Secret Trail)
 * - Rolling party Breadcrumb trails
 * - Deployable Campsite icons & Quick Field Note badges
 * - Live Painter brush reticle & cyan Line-tool start anchor marker
 *
 * Scales strokes cleanly across 1x-9x zoom and uses remembered Path/PathEffect instances
 * so continuous panning allocates zero Paths.
 */
@Composable
fun AtlasOverlayCanvasLayer(
    overlays: AtlasRegionOverlays,
    imgLeft: Float,
    imgTop: Float,
    tileW: Float,
    tileH: Float,
    showTerritories: Boolean = true,
    showRoutes: Boolean = true,
    showBreadcrumbs: Boolean = true,
    showCampsites: Boolean = true,
    showNotes: Boolean = true,
    paintReticleTile: Pair<Int, Int>? = null,
    paintReticleRadius: Int = 0,
    paintLineStartTile: Pair<Int, Int>? = null,
    migrationSegments: FloatArray = EMPTY_FLOAT_ARRAY,
    showMigrations: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dashRoute = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
    val dashBorder = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f) }
    val dashMigration = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f) }
    val pathScratch = remember { Path() }
    val darkOutlineCol = remember { Color(0xFF0A0F1A) }
    val darkOutline62 = remember { Color(0xFF0A0F1A).copy(alpha = 0.62f) }
    val darkOutline58 = remember { Color(0xFF0A0F1A).copy(alpha = 0.58f) }
    val crumbFillCol = remember { Color(0xFFE0F2FE) }
    val migCyanCol = remember { Color(0xFF22D3EE) }
    val migCyan90 = remember { Color(0xFF22D3EE).copy(alpha = 0.90f) }
    val migEndGreen = remember { Color(0xFF34D399) }
    val campAmber = remember { Color(0xFFF59E0B) }
    val campFlame = remember { Color(0xFFFEF08A) }
    val campWood = remember { Color(0xFF78350F) }
    val reticleHaloStroke = remember { Stroke(width = 3.5f) }
    val reticleStroke = remember { Stroke(width = 1.8f) }
    val anchorHaloStroke = remember { Stroke(width = 4f) }
    val anchorStroke = remember { Stroke(width = 2.2f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (tileW <= 0f || tileH <= 0f) return@Canvas
        val viewW = size.width
        val viewH = size.height
        // Clamp visual stroke/icon scale across wide 1x views up to close 9x inspection
        val markerScale = (tileW / 16f).coerceIn(0.75f, 1.45f)
        val routeStrokeW = (3.0f * markerScale).coerceIn(2.2f, 5.2f)
        val routeHaloW = routeStrokeW + 2.6f
        val territoryStroke = Stroke(width = (2.2f * markerScale).coerceIn(1.6f, 3.6f), pathEffect = dashBorder)
        val routeHaloDashed = Stroke(width = routeHaloW, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashRoute)
        val routeHaloSolid = Stroke(width = routeHaloW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val routeLineDashed = Stroke(width = routeStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashRoute)
        val routeLineSolid = Stroke(width = routeStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // 1. Territory Shading (viewport-culled soft fill + crisp dashed border)
        if (showTerritories && overlays.territories.isNotEmpty()) {
            for (i in overlays.territories.indices) {
                val t = overlays.territories[i]
                val cx = imgLeft + (t.centerX + 0.5f) * tileW
                val cy = imgTop + (t.centerY + 0.5f) * tileH
                val radPx = t.radiusTiles * tileW
                if (cx + radPx < -8f || cx - radPx > viewW + 8f || cy + radPx < -8f || cy - radPx > viewH + 8f) continue
                val col = Color(t.colorArgb)
                drawCircle(
                    color = col.copy(alpha = t.fillAlpha.coerceIn(0.06f, 0.42f)),
                    radius = radPx,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = col.copy(alpha = 0.85f),
                    radius = radPx,
                    center = Offset(cx, cy),
                    style = territoryStroke
                )
            }
        }

        // 1.5. Seasonal Habitat Migration Corridors (viewport-culled zero-alloc FloatArray draw)
        if (showMigrations && migrationSegments.size >= 4) {
            val migStroke = (2.6f * markerScale).coerceIn(1.8f, 4.2f)
            val migHalo = migStroke + 2.2f
            val dotR = (3.4f * markerScale).coerceIn(2.4f, 5.2f)
            var idx = 0
            while (idx + 3 < migrationSegments.size) {
                val x0 = imgLeft + (migrationSegments[idx] + 0.5f) * tileW
                val y0 = imgTop + (migrationSegments[idx + 1] + 0.5f) * tileH
                val x1 = imgLeft + (migrationSegments[idx + 2] + 0.5f) * tileW
                val y1 = imgTop + (migrationSegments[idx + 3] + 0.5f) * tileH
                if (max(x0, x1) >= -16f && min(x0, x1) <= viewW + 16f &&
                    max(y0, y1) >= -16f && min(y0, y1) <= viewH + 16f
                ) {
                    val start = Offset(x0, y0)
                    val end = Offset(x1, y1)
                    drawLine(
                        color = darkOutline58,
                        start = start,
                        end = end,
                        strokeWidth = migHalo,
                        cap = StrokeCap.Round,
                        pathEffect = dashMigration
                    )
                    drawLine(
                        color = migCyan90,
                        start = start,
                        end = end,
                        strokeWidth = migStroke,
                        cap = StrokeCap.Round,
                        pathEffect = dashMigration
                    )
                    drawCircle(darkOutlineCol, radius = dotR + 1.2f, center = start)
                    drawCircle(migCyanCol, radius = dotR, center = start)
                    drawCircle(darkOutlineCol, radius = dotR + 1.2f, center = end)
                    drawCircle(migEndGreen, radius = dotR, center = end)
                }
                idx += 4
            }
        }

        // 2. Party Breadcrumb Trails (viewport-culled)
        if (showBreadcrumbs && overlays.breadcrumbs.isNotEmpty()) {
            val outerR = (3.6f * markerScale).coerceIn(2.6f, 5.0f)
            val innerR = (2.1f * markerScale).coerceIn(1.4f, 3.2f)
            for (ti in overlays.breadcrumbs.indices) {
                val trail = overlays.breadcrumbs[ti]
                val pts = trail.points
                if (pts.isEmpty()) continue
                val step = if (pts.size > 24) 2 else 1
                var p = 0
                while (p < pts.size) {
                    val coord = pts[p]
                    val sx = imgLeft + (coord.x + 0.5f) * tileW
                    val sy = imgTop + (coord.y + 0.5f) * tileH
                    if (sx >= -12f && sx <= viewW + 12f && sy >= -12f && sy <= viewH + 12f) {
                        val fade = 0.25f + 0.65f * (p.toFloat() / pts.lastIndex.coerceAtLeast(1))
                        drawCircle(darkOutlineCol.copy(alpha = fade * 0.85f), radius = outerR, center = Offset(sx, sy))
                        drawCircle(crumbFillCol.copy(alpha = fade), radius = innerR, center = Offset(sx, sy))
                    }
                    p += step
                }
            }
        }

        // 3. Custom Route Polylines (viewport-culled bounding box, zero per-loop list/Stroke alloc)
        if (showRoutes && overlays.routes.isNotEmpty()) {
            val endOuter = 8f * markerScale
            val endInner = 5f * markerScale
            for (ri in overlays.routes.indices) {
                val r = overlays.routes[ri]
                if (r.waypoints.size < 2) continue
                var minX = Float.POSITIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY
                var maxY = Float.NEGATIVE_INFINITY
                pathScratch.reset()
                val p0 = r.waypoints[0]
                val sx0 = imgLeft + (p0.x + 0.5f) * tileW
                val sy0 = imgTop + (p0.y + 0.5f) * tileH
                minX = sx0; maxX = sx0; minY = sy0; maxY = sy0
                pathScratch.moveTo(sx0, sy0)
                for (wi in 1 until r.waypoints.size) {
                    val wp = r.waypoints[wi]
                    val wx = imgLeft + (wp.x + 0.5f) * tileW
                    val wy = imgTop + (wp.y + 0.5f) * tileH
                    if (wx < minX) minX = wx
                    if (wx > maxX) maxX = wx
                    if (wy < minY) minY = wy
                    if (wy > maxY) maxY = wy
                    pathScratch.lineTo(wx, wy)
                }
                if (maxX < -16f || minX > viewW + 16f || maxY < -16f || minY > viewH + 16f) continue
                val col = Color(r.colorArgb)
                drawPath(
                    path = pathScratch,
                    color = darkOutline62,
                    style = if (r.style.dashed) routeHaloDashed else routeHaloSolid
                )
                drawPath(
                    path = pathScratch,
                    color = col,
                    style = if (r.style.dashed) routeLineDashed else routeLineSolid
                )
                val first = r.waypoints.first()
                val last = r.waypoints.last()
                val fx = imgLeft + (first.x + 0.5f) * tileW
                val fy = imgTop + (first.y + 0.5f) * tileH
                drawRect(darkOutlineCol, Offset(fx - endOuter * 0.5f, fy - endOuter * 0.5f), Size(endOuter, endOuter))
                drawRect(col, Offset(fx - endInner * 0.5f, fy - endInner * 0.5f), Size(endInner, endInner))
                val lx = imgLeft + (last.x + 0.5f) * tileW
                val ly = imgTop + (last.y + 0.5f) * tileH
                drawRect(darkOutlineCol, Offset(lx - endOuter * 0.5f, ly - endOuter * 0.5f), Size(endOuter, endOuter))
                drawRect(col, Offset(lx - endInner * 0.5f, ly - endInner * 0.5f), Size(endInner, endInner))
            }
        }

        // 4. Deployable Campsites (viewport-culled crisp DS pixel campfire marker)
        if (showCampsites && overlays.campsites.isNotEmpty()) {
            val s = markerScale
            for (ci in overlays.campsites.indices) {
                val c = overlays.campsites[ci]
                val sx = imgLeft + (c.tileX + 0.5f) * tileW
                val sy = imgTop + (c.tileY + 0.5f) * tileH
                if (sx < -16f || sx > viewW + 16f || sy < -16f || sy > viewH + 16f) continue
                drawRect(darkOutlineCol, Offset(sx - 7f * s, sy - 7f * s), Size(14f * s, 14f * s))
                drawRect(campAmber, Offset(sx - 5f * s, sy - 5f * s), Size(10f * s, 10f * s))
                drawRect(campFlame, Offset(sx - 2f * s, sy - 3f * s), Size(4f * s, 4f * s))
                drawRect(campWood, Offset(sx - 4f * s, sy + 2f * s), Size(8f * s, 2f * s))
            }
        }

        // 5. Quick Field Note Markers (viewport-culled tiny crisp parchment pin)
        if (showNotes && overlays.notes.isNotEmpty()) {
            val s = markerScale
            for (ni in overlays.notes.indices) {
                val n = overlays.notes[ni]
                val sx = imgLeft + (n.tileX + 0.5f) * tileW
                val sy = imgTop + (n.tileY + 0.5f) * tileH
                if (sx < -16f || sx > viewW + 16f || sy < -16f || sy > viewH + 16f) continue
                val col = Color(n.colorArgb)
                drawRect(darkOutlineCol, Offset(sx - 5.5f * s, sy - 6.5f * s), Size(11f * s, 13f * s))
                drawRect(col, Offset(sx - 4f * s, sy - 5f * s), Size(8f * s, 10f * s))
                drawRect(darkOutlineCol, Offset(sx - 2.5f * s, sy - 2.5f * s), Size(5f * s, 1.5f * s))
                drawRect(darkOutlineCol, Offset(sx - 2.5f * s, sy + 0.5f * s), Size(5f * s, 1.5f * s))
            }
        }

        // 6. Live Painter Brush Reticle
        if (paintReticleTile != null) {
            val (rx, ry) = paintReticleTile
            val r = paintReticleRadius.coerceIn(0, 3)
            val left = imgLeft + (rx - r) * tileW
            val top = imgTop + (ry - r) * tileH
            val boxW = (r * 2 + 1) * tileW
            val boxH = (r * 2 + 1) * tileH
            drawRect(
                color = darkOutlineCol.copy(alpha = 0.72f),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = reticleHaloStroke
            )
            drawRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = reticleStroke
            )
        }

        // 7. Line-Tool Start Anchor Marker (crisp cyan crosshair waiting for end tap)
        if (paintLineStartTile != null) {
            val (ax, ay) = paintLineStartTile
            val left = imgLeft + ax * tileW
            val top = imgTop + ay * tileH
            val cx = left + tileW * 0.5f
            val cy = top + tileH * 0.5f
            val pad = (tileW * 0.14f).coerceIn(1.5f, 4f)
            drawRect(
                color = darkOutlineCol.copy(alpha = 0.85f),
                topLeft = Offset(left - pad, top - pad),
                size = Size(tileW + pad * 2f, tileH + pad * 2f),
                style = anchorHaloStroke
            )
            drawRect(
                color = migCyanCol,
                topLeft = Offset(left - pad, top - pad),
                size = Size(tileW + pad * 2f, tileH + pad * 2f),
                style = anchorStroke
            )
            val tick = (tileW * 0.35f).coerceIn(4f, 10f)
            drawLine(migCyanCol, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = 2f)
            drawLine(migCyanCol, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = 2f)
        }
    }
}
