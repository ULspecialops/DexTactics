package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * 3-Tier LOD Mipmap Cartography Renderer with Reusable Bitmap Pooling & Illustrated Tabletop Tile Art.
 *
 * Performance engineering:
 * - Three mipmap resolutions (LOW 10px, MID 20px, HIGH 36px) so overview/mini-map stay sharp & memory-lean
 *   while close-up zoom reveals crisp tabletop buildings, Poké Centers, Gyms, League citadels & mountain ridges.
 * - Reusable scratch Paint/Path/RectF/FloatArray buffers per render pass (zero inner-loop allocations).
 * - Mutable Fog-of-War bitmap cache supporting dirty-tile rectangle repaints (sub-ms brush response).
 * - Transparent island preview cache for the World Overview ocean canvas.
 */
enum class MapLod(val tilePx: Int, val drawProps: Boolean, val drawBuildings: Boolean) {
    LOW(10, drawProps = false, drawBuildings = false),
    MID(20, drawProps = true, drawBuildings = false),
    HIGH(36, drawProps = true, drawBuildings = true);

    companion object {
        fun forScale(scale: Float): MapLod = when {
            scale < 1.35f -> LOW
            scale < 2.35f -> MID
            else -> HIGH
        }
    }
}

/** Mutable pooled Fog-of-War bitmap supporting instant dirty-rect updates without full reallocations. */
class PooledFogSurface(val widthTiles: Int, val heightTiles: Int, val cellPx: Int = 10) {
    private val effectiveCellPx: Int = if (widthTiles * heightTiles > 9000) cellPx.coerceAtMost(6) else cellPx
    private var _bitmap: Bitmap? = Bitmap.createBitmap(
        (widthTiles * effectiveCellPx).coerceAtLeast(1),
        (heightTiles * effectiveCellPx).coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    private var _imageBitmap: ImageBitmap? = _bitmap?.asImageBitmap()
    private var _canvas: Canvas? = _bitmap?.let(::Canvas)

    @Volatile
    var isDisposed: Boolean = false
        private set

    val bitmap: Bitmap
        get() = checkNotNull(_bitmap) { "PooledFogSurface has been disposed" }

    val imageBitmap: ImageBitmap
        get() = checkNotNull(_imageBitmap) { "PooledFogSurface has been disposed" }

    private val paint = PixelPaint.bitmap()
    private val rect = RectF()
    private var lastGm = false
    private var lastDark = false

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        _canvas = null
        _imageBitmap = null
        val bmp = _bitmap
        _bitmap = null
        if (bmp != null && !bmp.isRecycled) {
            bmp.recycle()
        }
    }

    fun syncFull(region: TtrpgRegion, gmView: Boolean, darkTheme: Boolean) {
        val bmp = _bitmap ?: return
        val canvas = _canvas ?: return
        if (isDisposed || bmp.isRecycled) return
        lastGm = gmView
        lastDark = darkTheme
        bmp.eraseColor(Color.TRANSPARENT)
        repaintRegion(canvas, region, 0, 0, widthTiles - 1, heightTiles - 1)
    }

    fun needsFullSync(gmView: Boolean, darkTheme: Boolean): Boolean =
        gmView != lastGm || darkTheme != lastDark

    fun repaintDirty(region: TtrpgRegion, minX: Int, minY: Int, maxX: Int, maxY: Int) {
        val bmp = _bitmap ?: return
        val canvas = _canvas ?: return
        if (isDisposed || bmp.isRecycled) return
        val x0 = (minX - 2).coerceIn(0, widthTiles - 1)
        val y0 = (minY - 2).coerceIn(0, heightTiles - 1)
        val x1 = (maxX + 2).coerceIn(0, widthTiles - 1)
        val y1 = (maxY + 2).coerceIn(0, heightTiles - 1)
        val drawX0 = (x0 - 1).coerceIn(0, widthTiles - 1)
        val drawY0 = (y0 - 1).coerceIn(0, heightTiles - 1)
        val drawX1 = (x1 + 1).coerceIn(0, widthTiles - 1)
        val drawY1 = (y1 + 1).coerceIn(0, heightTiles - 1)
        val c = effectiveCellPx.toFloat()
        // Clear dirty rect, then redraw with an extra 1-tile outer ring so rounded puffs never clip flat
        val save = canvas.save()
        canvas.clipRect(x0 * c, y0 * c, (x1 + 1) * c, (y1 + 1) * c)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        repaintRegion(canvas, region, drawX0, drawY0, drawX1, drawY1)
        canvas.restoreToCount(save)
    }

    private fun repaintRegion(canvas: Canvas, region: TtrpgRegion, x0: Int, y0: Int, x1: Int, y1: Int) {
        val cloudColor = when {
            lastGm && lastDark -> Color.argb(96, 2, 6, 23)
            lastGm -> Color.argb(80, 15, 23, 42)
            lastDark -> Color.argb(236, 10, 19, 36)
            else -> Color.argb(230, 224, 238, 250)
        }
        val puffHighlight = when {
            lastGm -> Color.TRANSPARENT
            lastDark -> Color.argb(42, 148, 163, 184)
            else -> Color.argb(122, 255, 255, 255)
        }
        val c = effectiveCellPx.toFloat()
        for (y in y0..y1) {
            for (x in x0..x1) {
                if (region.isExplored(x, y)) continue
                val left = x * c
                val top = y * c
                val touchesExplored = region.isExplored(x - 1, y) || region.isExplored(x + 1, y) ||
                    region.isExplored(x, y - 1) || region.isExplored(x, y + 1)
                paint.color = cloudColor
                if (touchesExplored) {
                    rect.set(left - 1.5f, top - 1.5f, left + c + 1.5f, top + c + 1.5f)
                    canvas.drawRoundRect(rect, 4.5f, 4.5f, paint)
                } else {
                    canvas.drawRect(left - 0.5f, top - 0.5f, left + c + 0.5f, top + c + 0.5f, paint)
                }
                if (!lastGm && hash(x, y, region.seed xor 0x7711L) > 0.62f) {
                    paint.color = puffHighlight
                    canvas.drawCircle(left + c * 0.5f, top + c * 0.45f, c * 0.6f, paint)
                }
            }
        }
    }

    private fun hash(x: Int, y: Int, seed: Long): Float {
        var h = (x.toLong() * 374761393L) xor (y.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        return abs((h xor (h ushr 16)) and 0xFFFFL).toFloat() / 65536f
    }
}

object RegionBitmapRenderer {
    private const val DEFAULT_MIP_CACHE_BYTES = 16 * 1024 * 1024
    private const val RECYCLE_COOLDOWN_NS = 250_000_000L

    private data class PooledBitmap(val bitmap: Bitmap, val evictedAtNs: Long)

    @Volatile private var currentMipMaxBytes: Int = DEFAULT_MIP_CACHE_BYTES
    @Volatile private var maxPooledBitmaps: Int = 10
    private val poolLock = Any()
    private val bitmapPool = ArrayDeque<PooledBitmap>(12)
    private val regionKeyLock = Any()
    private val regionKeys = HashMap<String, MutableSet<String>>()

    private val mipCache = object : LruCache<String, ImageBitmap>(DEFAULT_MIP_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)

        override fun entryRemoved(evicted: Boolean, key: String, oldValue: ImageBitmap, newValue: ImageBitmap?) {
            if (evicted && newValue == null) {
                val bmp = runCatching { oldValue.asAndroidBitmap() }.getOrNull() ?: return
                if (!bmp.isRecycled && bmp.isMutable && bmp.config == Bitmap.Config.ARGB_8888) {
                    offerBitmapToPool(bmp)
                }
            }
        }
    }
    private val previewCache = object : LruCache<String, ImageBitmap>(14) {}
    private val opaqueBaseCache = object : LruCache<String, ImageBitmap>(8) {}

    private fun offerBitmapToPool(bmp: Bitmap) {
        if (bmp.isRecycled || !bmp.isMutable) return
        synchronized(poolLock) {
            if (bitmapPool.size < maxPooledBitmaps) {
                bitmapPool.addLast(PooledBitmap(bmp, System.nanoTime()))
            }
        }
    }

    fun applyBudget(budget: com.example.domain.AtlasMemoryBudget) {
        currentMipMaxBytes = budget.mipCacheBytes.coerceAtLeast(2 * 1024 * 1024)
        maxPooledBitmaps = budget.maxPooledBitmaps.coerceIn(4, 20)
        mipCache.resize(currentMipMaxBytes)
        previewCache.resize(budget.maxPreviewEntries.coerceIn(4, 20))
        opaqueBaseCache.resize(budget.maxBaseEntries.coerceIn(2, 12))
        synchronized(poolLock) {
            while (bitmapPool.size > maxPooledBitmaps) {
                bitmapPool.removeFirst()
            }
        }
    }

    private fun indexKey(regionId: String, key: String) {
        synchronized(regionKeyLock) {
            regionKeys.getOrPut(regionId) { HashSet(8) }.add(key)
        }
    }

    private fun obtainBitmap(width: Int, height: Int): Bitmap {
        val tw = width.coerceAtLeast(1)
        val th = height.coerceAtLeast(1)
        val nowNs = System.nanoTime()
        synchronized(poolLock) {
            val iter = bitmapPool.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                val b = entry.bitmap
                if (b.isRecycled) {
                    iter.remove()
                    continue
                }
                if ((nowNs - entry.evictedAtNs) >= RECYCLE_COOLDOWN_NS &&
                    b.isMutable && b.width == tw && b.height == th && b.config == Bitmap.Config.ARGB_8888
                ) {
                    iter.remove()
                    b.eraseColor(Color.TRANSPARENT)
                    return b
                }
            }
        }
        return Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
    }

    fun invalidateRegion(regionId: String) {
        val indexed = synchronized(regionKeyLock) { regionKeys.remove(regionId)?.toList() }
        if (indexed != null) {
            indexed.forEach { k ->
                opaqueBaseCache.remove(k)
                previewCache.remove(k)
                mipCache.remove(k)
            }
        } else {
            val needle = "_${regionId}_"
            opaqueBaseCache.snapshot().keys.forEach { k -> if (k.contains(needle)) opaqueBaseCache.remove(k) }
            previewCache.snapshot().keys.forEach { k -> if (k.contains(needle)) previewCache.remove(k) }
            mipCache.snapshot().keys.forEach { k -> if (k.contains(needle)) mipCache.remove(k) }
        }
    }

    fun getCachedIfAvailable(region: TtrpgRegion, pins: List<TtrpgPin>, lod: MapLod, darkTheme: Boolean): ImageBitmap? {
        val key = mipKey(region, pins.size, lod, darkTheme)
        return mipCache.get(key)
    }

    suspend fun renderLodCached(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        lod: MapLod,
        darkTheme: Boolean
    ): ImageBitmap {
        val key = mipKey(region, pins.size, lod, darkTheme)
        mipCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val rendered = renderBitmap(region, pins, lod, darkTheme)
            mipCache.put(key, rendered)
            indexKey(region.id, key)
            rendered
        }
    }

    suspend fun renderPreviewCached(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val key = "prev_v3_${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}"
        previewCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val rendered = renderIslandPreview(region, darkTheme)
            previewCache.put(key, rendered)
            indexKey(region.id, key)
            rendered
        }
    }

    /**
     * Lazily warms lightweight opaque base previews for adjacent regions off the UI thread
     * so switching regions shows a crisp full-bleed map from frame zero with zero blank flash.
     */
    suspend fun prefetchNeighborPreviews(
        regions: List<TtrpgRegion>,
        activeRegionId: String,
        darkTheme: Boolean,
        maxNeighbors: Int = 2
    ) {
        if (regions.size < 2 || maxNeighbors <= 0) return
        val idx = regions.indexOfFirst { it.id == activeRegionId }
        if (idx < 0) return
        val targets = ArrayList<TtrpgRegion>(maxNeighbors)
        for (offset in 1..maxNeighbors) {
            val next = regions[(idx + offset) % regions.size]
            if (next.id != activeRegionId && targets.none { it.id == next.id }) {
                targets.add(next)
            }
        }
        withContext(Dispatchers.Default) {
            for (neighbor in targets) {
                renderOpaqueBaseCached(neighbor, darkTheme)
            }
        }
    }

    /**
     * Ultra-lightweight opaque RGB_565 full-region base canvas (ocean + bathymetry + land + rivers + roads).
     * Guarantees 100% seamless edge-to-edge map visibility from frame zero while sharp chunks stream in,
     * making cropped/cut-off boxes impossible at any zoom or region size.
     */
    suspend fun renderOpaqueBaseCached(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val key = "base_v1_${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}"
        opaqueBaseCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            opaqueBaseCache.get(key)?.let { return@withContext it }
            val w = region.width.coerceAtLeast(1)
            val h = region.height.coerceAtLeast(1)
            val px = if (w * h > 3600) 5 else 6
            val bmp = Bitmap.createBitmap(w * px, h * px, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            val sc = RenderScratch()
            val waterDist = computeLandDistance(region)
            val abyssSea = if (darkTheme) Color.rgb(6, 20, 42) else Color.rgb(14, 60, 110)
            val deepSea = if (darkTheme) Color.rgb(10, 29, 54) else Color.rgb(20, 80, 136)
            val midSea = if (darkTheme) Color.rgb(17, 56, 94) else Color.rgb(34, 126, 178)
            val shallowSea = if (darkTheme) Color.rgb(30, 98, 146) else Color.rgb(74, 186, 222)
            canvas.drawColor(abyssSea)
            val t = px.toFloat()
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val b = region.biomeAt(x, y)
                    val d = waterDist[y * w + x]
                    sc.tilePaint.color = if (b.isWater && b != TtrpgBiome.FRESHWATER_LAKE) {
                        when (d) {
                            1 -> shallowSea
                            2 -> midSea
                            3 -> deepSea
                            else -> abyssSea
                        }
                    } else {
                        val elev = region.elevationAt(x, y)
                        val eEast = region.elevationAt((x + 1).coerceAtMost(w - 1), y)
                        val eSouth = region.elevationAt(x, (y + 1).coerceAtMost(h - 1))
                        val slope = ((elev - eEast) + (elev - eSouth)) * 0.005f
                        val base = if (darkTheme) b.darkColorArgb.toInt() else b.dayColorArgb.toInt()
                        scaleBrightness(base, (1f + slope.coerceIn(-0.16f, 0.16f)))
                    }
                    canvas.drawRect(x * t, y * t, (x + 1) * t + 0.5f, (y + 1) * t + 0.5f, sc.tilePaint)
                }
            }
            sc.riverPaint.color = if (darkTheme) Color.rgb(56, 158, 224) else Color.rgb(44, 162, 226)
            sc.riverPaint.strokeWidth = (t * 0.28f).coerceAtLeast(1.2f)
            sc.roadPaint.color = if (darkTheme) Color.rgb(242, 214, 154) else Color.rgb(252, 238, 198)
            sc.roadPaint.strokeWidth = (t * 0.22f).coerceAtLeast(1.0f)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val cx = x * t + t * 0.5f
                    val cy = y * t + t * 0.5f
                    if (region.riverAt(x, y) > 0) {
                        if (x + 1 < w && region.riverAt(x + 1, y) > 0) canvas.drawLine(cx, cy, cx + t, cy, sc.riverPaint)
                        if (y + 1 < h && region.riverAt(x, y + 1) > 0) canvas.drawLine(cx, cy, cx, cy + t, sc.riverPaint)
                    }
                    if (region.roadAt(x, y) > 0) {
                        if (x + 1 < w && region.roadAt(x + 1, y) > 0) canvas.drawLine(cx, cy, cx + t, cy, sc.roadPaint)
                        if (y + 1 < h && region.roadAt(x, y + 1) > 0) canvas.drawLine(cx, cy, cx, cy + t, sc.roadPaint)
                    }
                }
            }
            val img = bmp.asImageBitmap()
            opaqueBaseCache.put(key, img)
            indexKey(region.id, key)
            img
        }
    }

    /** Clears high-res caches safely under memory pressure while keeping tiny previews warm. */
    fun trimMemory() {
        mipCache.trimToSize((currentMipMaxBytes / 3).coerceAtLeast(1 * 1024 * 1024))
        opaqueBaseCache.trimToSize(4)
        synchronized(poolLock) {
            bitmapPool.clear()
        }
    }

    private fun mipKey(region: TtrpgRegion, pinCount: Int, lod: MapLod, darkTheme: Boolean): String =
        "lod_v3_${lod.name}_${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}_$pinCount"

    internal class RenderScratch {
        val tilePaint = PixelPaint.bitmap()
        val detailPaint = PixelPaint.bitmap()
        val strokePaint = PixelPaint.stroke(Color.BLACK, 1f)
        val riverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val riverHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val roadBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val bridgePaint = PixelPaint.stroke(Color.BLACK, 1f).apply {
            strokeCap = Paint.Cap.BUTT
        }
        val path = Path()
        val rect = RectF()
        val radii = FloatArray(8)
    }

    private fun renderIslandPreview(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val w = region.width
        val h = region.height
        val px = 4.5f
        val bmp = obtainBitmap((w * px).toInt().coerceAtLeast(1), (h * px).toInt().coerceAtLeast(1))
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF()
        val oceanRing = if (darkTheme) Color.argb(150, 56, 189, 248) else Color.argb(165, 125, 211, 252)
        val shadow = Color.argb(95, 4, 18, 36)

        paint.color = shadow
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                canvas.drawCircle(x * px + px * 0.5f + 1.6f, y * px + px * 0.5f + 2.8f, px * 0.94f, paint)
            }
        }
        paint.color = oceanRing
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                canvas.drawCircle(x * px + px * 0.5f, y * px + px * 0.5f, px * 1.18f, paint)
            }
        }
        paint.color = if (darkTheme) Color.argb(215, 224, 242, 254) else Color.argb(242, 255, 255, 255)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                canvas.drawCircle(x * px + px * 0.5f, y * px + px * 0.5f, px * 0.78f, paint)
            }
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val b = region.biomeAt(x, y)
                if (b.isWater) continue
                paint.color = if (darkTheme) b.darkColorArgb.toInt() else b.dayColorArgb.toInt()
                rect.set(x * px - 0.5f, y * px - 0.5f, (x + 1) * px + 0.5f, (y + 1) * px + 0.5f)
                canvas.drawRoundRect(rect, 2.4f, 2.4f, paint)
            }
        }
        return bmp.asImageBitmap()
    }

    private fun renderBitmap(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        lod: MapLod,
        darkTheme: Boolean
    ): ImageBitmap {
        val w = region.width
        val h = region.height
        val tilePx = lod.tilePx
        val t = tilePx.toFloat()
        val s = t / 28f
        val bmp = obtainBitmap((w * tilePx).coerceAtLeast(1), (h * tilePx).coerceAtLeast(1))
        val canvas = Canvas(bmp)
        val sc = RenderScratch()

        val waterDist = computeLandDistance(region)
        val deepSea = if (darkTheme) Color.rgb(10, 29, 54) else Color.rgb(20, 80, 136)
        val midSea = if (darkTheme) Color.rgb(17, 56, 94) else Color.rgb(34, 126, 178)
        val shallowSea = if (darkTheme) Color.rgb(28, 92, 138) else Color.rgb(72, 182, 218)
        val foamColor = if (darkTheme) Color.argb(165, 186, 230, 253) else Color.argb(232, 244, 252, 255)
        val shelfContour = if (darkTheme) Color.argb(60, 125, 211, 252) else Color.argb(80, 224, 242, 254)

        // Build pin lookup for tabletop landmark architecture on HIGH LOD
        val pinMap = if (lod.drawBuildings) {
            HashMap<Int, TtrpgPin>(pins.size).apply {
                pins.forEach { put(it.tileY * w + it.tileX, it) }
            }
        } else emptyMap()

        // Pass 1: 3-band ocean bathymetry & shelf contours
        sc.strokePaint.color = shelfContour
        sc.strokePaint.strokeWidth = (1.8f * s).coerceAtLeast(0.8f)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val biome = region.biomeAt(x, y)
                val left = x * t
                val top = y * t
                val d = waterDist[y * w + x]
                sc.tilePaint.color = when {
                    biome == TtrpgBiome.FRESHWATER_LAKE -> if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                    d == 1 -> shallowSea
                    d == 2 -> midSea
                    else -> deepSea
                }
                canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)

                if (d == 1 && lod != MapLod.LOW) {
                    if (y > 0 && waterDist[(y - 1) * w + x] >= 2) canvas.drawLine(left, top + 2f * s, left + t, top + 2f * s, sc.strokePaint)
                    if (y < h - 1 && waterDist[(y + 1) * w + x] >= 2) canvas.drawLine(left, top + t - 2f * s, left + t, top + t - 2f * s, sc.strokePaint)
                    if (x > 0 && waterDist[y * w + (x - 1)] >= 2) canvas.drawLine(left + 2f * s, top, left + 2f * s, top + t, sc.strokePaint)
                    if (x < w - 1 && waterDist[y * w + (x + 1)] >= 2) canvas.drawLine(left + t - 2f * s, top, left + t - 2f * s, top + t, sc.strokePaint)
                }

                if (lod.drawProps && biome.isWater) {
                    drawTileProp(canvas, biome, left, top, t, s, x, y, region.seed, darkTheme, sc)
                }
            }
        }

        // Pass 2: Soft coastal drop shadow & rounded shoreline foam
        val shoreRadius = t * 0.42f
        val coastShadow = Color.argb(if (darkTheme) 94 else 70, 6, 26, 48)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                val left = x * t
                val top = y * t
                val nL = !region.biomeAt(x, y - 1).isWater
                val sL = !region.biomeAt(x, y + 1).isWater
                val wL = !region.biomeAt(x - 1, y).isWater
                val eL = !region.biomeAt(x + 1, y).isWater
                fillCornerRadii(sc.radii, !nL && !wL, !nL && !eL, !sL && !eL, !sL && !wL, shoreRadius)
                if (!sL) {
                    sc.tilePaint.color = coastShadow
                    sc.rect.set(left - 1f * s, top + 2f * s, left + t + 1f * s, top + t + 5f * s)
                    sc.path.reset()
                    sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                }
                if (!nL || !sL || !wL || !eL) {
                    sc.tilePaint.color = foamColor
                    sc.rect.set(left - 2.6f * s, top - 2.6f * s, left + t + 2.6f * s, top + t + 2.6f * s)
                    sc.path.reset()
                    sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                }
            }
        }

        // Pass 3: Smooth rounded land tiles, elevation hillshade, and biome props
        val landRadius = t * 0.36f
        for (y in 0 until h) {
            for (x in 0 until w) {
                val biome = region.biomeAt(x, y)
                if (biome.isWater) continue
                val elev = region.elevationAt(x, y)
                val baseColor = if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                val left = x * t
                val top = y * t

                val eastElev = region.elevationAt((x + 1).coerceAtMost(w - 1), y)
                val southElev = region.elevationAt(x, (y + 1).coerceAtMost(h - 1))
                val slope = ((elev - eastElev) + (elev - southElev)) * 0.0045f
                val shade = (1f + slope.coerceIn(-0.15f, 0.15f) + ((hash(x, y, region.seed) - 0.5f) * 0.05f))
                sc.tilePaint.color = scaleBrightness(baseColor, shade)

                val nL = !region.biomeAt(x, y - 1).isWater
                val sL = !region.biomeAt(x, y + 1).isWater
                val wL = !region.biomeAt(x - 1, y).isWater
                val eL = !region.biomeAt(x + 1, y).isWater
                if (!nL || !sL || !wL || !eL) {
                    fillCornerRadii(sc.radii, !nL && !wL, !nL && !eL, !sL && !eL, !sL && !wL, landRadius)
                    sc.rect.set(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f)
                    sc.path.reset()
                    sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                } else {
                    canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                }

                if (lod.drawProps) {
                    drawTileProp(canvas, biome, left, top, t, s, x, y, region.seed, darkTheme, sc)
                }
            }
        }

        // Pass 4: Subtle tactical graticule grid (MID & HIGH LOD)
        if (lod != MapLod.LOW) {
            sc.strokePaint.color = if (darkTheme) Color.argb(22, 255, 255, 255) else Color.argb(18, 15, 23, 42)
            sc.strokePaint.strokeWidth = 0.85f
            sc.strokePaint.pathEffect = null
            for (x in 0..w) canvas.drawLine(x * t, 0f, x * t, h * t, sc.strokePaint)
            for (y in 0..h) canvas.drawLine(0f, y * t, w * t, y * t, sc.strokePaint)
        }

        // Pass 5: Continuous hydrological rivers
        sc.riverPaint.color = if (darkTheme) Color.rgb(56, 158, 224) else Color.rgb(44, 162, 226)
        sc.riverHighlight.color = if (darkTheme) Color.argb(95, 186, 230, 253) else Color.argb(160, 224, 242, 254)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = region.riverAt(x, y)
                if (r <= 0) continue
                val cx = x * t + t / 2f
                val cy = y * t + t / 2f
                val rw = (3.4f + r * 2.1f) * s
                sc.riverPaint.strokeWidth = rw
                sc.riverHighlight.strokeWidth = (rw * 0.34f).coerceAtLeast(0.8f)
                var connected = false
                if (x + 1 < w && (region.riverAt(x + 1, y) > 0 || region.biomeAt(x + 1, y).isWater)) {
                    val ex = (x + 1) * t + t / 2f
                    canvas.drawLine(cx, cy, ex, cy, sc.riverPaint)
                    canvas.drawLine(cx, cy, ex, cy, sc.riverHighlight)
                    connected = true
                }
                if (y + 1 < h && (region.riverAt(x, y + 1) > 0 || region.biomeAt(x, y + 1).isWater)) {
                    val ey = (y + 1) * t + t / 2f
                    canvas.drawLine(cx, cy, cx, ey, sc.riverPaint)
                    canvas.drawLine(cx, cy, cx, ey, sc.riverHighlight)
                    connected = true
                }
                if (!connected) canvas.drawCircle(cx, cy, rw * 0.45f, sc.riverPaint)
            }
        }

        // Pass 6: Pokémon Route roads & timber/stone bridges
        sc.roadBg.color = if (darkTheme) Color.argb(210, 30, 24, 18) else Color.argb(185, 120, 78, 38)
        sc.roadBg.strokeWidth = (5.8f * s).coerceAtLeast(1.8f)
        sc.roadPaint.color = if (darkTheme) Color.rgb(248, 224, 166) else Color.rgb(255, 244, 210)
        sc.roadPaint.strokeWidth = (3.0f * s).coerceAtLeast(1.0f)
        sc.roadPaint.pathEffect = if (lod == MapLod.LOW) null else DashPathEffect(floatArrayOf(7f * s, 4f * s), 0f)
        sc.bridgePaint.color = if (darkTheme) Color.rgb(212, 160, 96) else Color.rgb(190, 134, 74)
        sc.bridgePaint.strokeWidth = (5.4f * s).coerceAtLeast(1.6f)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = region.roadAt(x, y)
                if (r <= 0) continue
                val cx = x * t + t / 2f
                val cy = y * t + t / 2f
                if (x + 1 < w && region.roadAt(x + 1, y) > 0) {
                    val ex = (x + 1) * t + t / 2f
                    if (r == 2 || region.roadAt(x + 1, y) == 2) {
                        canvas.drawLine(cx, cy, ex, cy, sc.bridgePaint)
                    } else {
                        canvas.drawLine(cx, cy, ex, cy, sc.roadBg)
                    }
                    canvas.drawLine(cx, cy, ex, cy, sc.roadPaint)
                }
                if (y + 1 < h && region.roadAt(x, y + 1) > 0) {
                    val ey = (y + 1) * t + t / 2f
                    if (r == 2 || region.roadAt(x, y + 1) == 2) {
                        canvas.drawLine(cx, cy, cx, ey, sc.bridgePaint)
                    } else {
                        canvas.drawLine(cx, cy, cx, ey, sc.roadBg)
                    }
                    canvas.drawLine(cx, cy, cx, ey, sc.roadPaint)
                }
            }
        }

        // Pass 7: Illustrated tabletop settlement / gym / league / dungeon miniature architecture (HIGH LOD)
        if (lod.drawBuildings && pinMap.isNotEmpty()) {
            pinMap.values.forEach { pin ->
                drawIllustratedLandmark(canvas, pin, pin.tileX * t, pin.tileY * t, t, s, darkTheme, sc)
            }
        }

        return bmp.asImageBitmap()
    }

    internal fun drawIllustratedLandmark(
        canvas: Canvas,
        pin: TtrpgPin,
        left: Float,
        top: Float,
        t: Float,
        s: Float,
        dark: Boolean,
        sc: RenderScratch
    ) {
        val fill = sc.detailPaint
        val rect = sc.rect
        val path = sc.path
        fill.style = Paint.Style.FILL
        val cx = left + t * 0.5f
        val cy = top + t * 0.5f

        when (pin.category) {
            TtrpgPinCategory.GYM -> {
                // Ground shadow
                fill.color = Color.argb(85, 0, 0, 0)
                rect.set(left + 3f * s, top + 7f * s, left + t - 2f * s, top + t - 2f * s)
                canvas.drawRoundRect(rect, 4f * s, 4f * s, fill)
                // White stadium body
                fill.color = if (dark) Color.rgb(220, 226, 236) else Color.rgb(248, 250, 252)
                rect.set(left + 3f * s, top + 6f * s, left + t - 3f * s, top + t - 4f * s)
                canvas.drawRoundRect(rect, 4f * s, 4f * s, fill)
                // Crimson domed arena roof
                fill.color = Color.rgb(225, 29, 72)
                path.reset()
                path.moveTo(left + 2f * s, top + 12f * s)
                path.lineTo(cx, top + 2f * s)
                path.lineTo(left + t - 2f * s, top + 12f * s)
                path.close()
                canvas.drawPath(path, fill)
                // Gold Pokéball crest stripe
                fill.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(cx, top + 10.5f * s, 2.7f * s, fill)
                // Arch doorway
                fill.color = Color.rgb(30, 41, 59)
                rect.set(cx - 3f * s, top + t - 9.5f * s, cx + 3f * s, top + t - 4f * s)
                canvas.drawRoundRect(rect, 1.5f * s, 1.5f * s, fill)
            }
            TtrpgPinCategory.LEAGUE -> {
                // Grand gilded Pokémon League citadel with twin spires
                fill.color = Color.argb(95, 0, 0, 0)
                rect.set(left + 2f * s, top + 6f * s, left + t - 1f * s, top + t - 1f * s)
                canvas.drawRoundRect(rect, 3f * s, 3f * s, fill)
                fill.color = if (dark) Color.rgb(226, 232, 240) else Color.rgb(255, 255, 255)
                rect.set(left + 3f * s, top + 9f * s, left + t - 3f * s, top + t - 3f * s)
                canvas.drawRoundRect(rect, 2.5f * s, 2.5f * s, fill)
                // Central golden dome & twin cerulean spires
                fill.color = Color.rgb(30, 58, 138)
                rect.set(left + 3f * s, top + 3f * s, left + 8f * s, top + 12f * s)
                canvas.drawRect(rect, fill)
                rect.set(left + t - 8f * s, top + 3f * s, left + t - 3f * s, top + 12f * s)
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(245, 158, 11)
                path.reset()
                path.moveTo(left + 7f * s, top + 10f * s)
                path.lineTo(cx, top + 1f * s)
                path.lineTo(left + t - 7f * s, top + 10f * s)
                path.close()
                canvas.drawPath(path, fill)
                // Glowing portal
                fill.color = Color.rgb(254, 240, 138)
                rect.set(cx - 2.6f * s, top + 14f * s, cx + 2.6f * s, top + t - 3f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
            }
            TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN -> {
                // Miniature Poké Center (crimson roof) + Blue Mart
                fill.color = Color.argb(70, 0, 0, 0)
                rect.set(left + 3f * s, top + 10f * s, left + 15f * s, top + 24f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
                // Center walls & roof
                fill.color = Color.rgb(248, 250, 252)
                rect.set(left + 3f * s, top + 12f * s, left + 14f * s, top + 22f * s)
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(225, 29, 72)
                rect.set(left + 2f * s, top + 7f * s, left + 15f * s, top + 13f * s)
                canvas.drawRoundRect(rect, 2.5f * s, 2.5f * s, fill)
                // Mart walls & cerulean roof
                fill.color = Color.rgb(241, 245, 249)
                rect.set(left + 15f * s, top + 14f * s, left + 25f * s, top + 23f * s)
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(37, 99, 235)
                rect.set(left + 14f * s, top + 10f * s, left + 26f * s, top + 15f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
                // Tiny warm lit windows
                fill.color = Color.rgb(254, 240, 138)
                canvas.drawRect(left + 6f * s, top + 15f * s, left + 9f * s, top + 18f * s, fill)
                canvas.drawRect(left + 18f * s, top + 17f * s, left + 21f * s, top + 20f * s, fill)
            }
            TtrpgPinCategory.DUNGEON -> {
                // Dark stone cavern archway with amber torch
                fill.color = Color.rgb(71, 65, 60)
                rect.set(left + 4f * s, top + 6f * s, left + t - 4f * s, top + t - 4f * s)
                canvas.drawRoundRect(rect, 6f * s, 6f * s, fill)
                fill.color = Color.rgb(15, 18, 26)
                rect.set(cx - 5f * s, top + 11f * s, cx + 5f * s, top + t - 4f * s)
                canvas.drawRoundRect(rect, 5f * s, 5f * s, fill)
                fill.color = Color.rgb(251, 191, 36)
                canvas.drawCircle(left + 6f * s, top + 14f * s, 1.8f * s, fill)
                canvas.drawCircle(left + t - 6f * s, top + 14f * s, 1.8f * s, fill)
            }
            TtrpgPinCategory.SHRINE -> {
                // Sacred golden Torii-style shrine gate
                fill.color = Color.rgb(180, 83, 9)
                rect.set(left + 7f * s, top + 8f * s, left + 10f * s, top + t - 4f * s)
                canvas.drawRect(rect, fill)
                rect.set(left + t - 10f * s, top + 8f * s, left + t - 7f * s, top + t - 4f * s)
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(245, 158, 11)
                rect.set(left + 4f * s, top + 6f * s, left + t - 4f * s, top + 9.5f * s)
                canvas.drawRoundRect(rect, 1.5f * s, 1.5f * s, fill)
                fill.color = Color.rgb(254, 240, 138)
                canvas.drawCircle(cx, top + 15f * s, 2.8f * s, fill)
            }
            else -> Unit
        }
    }

    internal fun drawTileProp(
        canvas: Canvas,
        biome: TtrpgBiome,
        left: Float,
        top: Float,
        t: Float,
        s: Float,
        x: Int,
        y: Int,
        seed: Long,
        dark: Boolean,
        sc: RenderScratch
    ) {
        val h = hash(x, y, seed)
        val cx = left + t * (0.35f + h * 0.30f)
        val cy = top + t * (0.38f + hash(x + 31, y + 17, seed) * 0.26f)
        val fill = sc.detailPaint
        val stroke = sc.strokePaint
        val path = sc.path
        val rect = sc.rect
        fill.style = Paint.Style.FILL
        stroke.style = Paint.Style.STROKE
        stroke.pathEffect = null

        when (biome) {
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.COASTAL_SEA -> {
                if (h > 0.48f) {
                    stroke.color = if (dark) Color.argb(72, 165, 224, 255) else Color.argb(115, 255, 255, 255)
                    stroke.strokeWidth = (1.5f * s).coerceAtLeast(0.8f)
                    val wy = top + t * (0.30f + h * 0.36f)
                    rect.set(left + 4f * s, wy - 3.2f * s, left + 15f * s, wy + 2.8f * s)
                    canvas.drawArc(rect, 195f, 150f, false, stroke)
                    rect.set(left + 12f * s, wy - 3.2f * s, left + 23f * s, wy + 2.8f * s)
                    canvas.drawArc(rect, 195f, 150f, false, stroke)
                    if (biome == TtrpgBiome.COASTAL_SEA && h > 0.72f) {
                        fill.color = if (dark) Color.argb(55, 186, 230, 253) else Color.argb(95, 240, 249, 255)
                        canvas.drawCircle(left + 18f * s, wy - 2f * s, 1.4f * s, fill)
                    }
                }
            }
            TtrpgBiome.BEACH_COAST -> {
                if (h > 0.62f) {
                    fill.color = if (dark) Color.argb(85, 210, 185, 130) else Color.argb(120, 214, 182, 118)
                    canvas.drawCircle(cx, cy, 1.8f * s, fill)
                    canvas.drawCircle(cx + 5f * s, cy - 3f * s, 1.3f * s, fill)
                }
            }
            TtrpgBiome.GRASSLAND -> {
                if (h > 0.50f) {
                    stroke.color = if (dark) Color.argb(95, 115, 165, 92) else Color.argb(115, 90, 148, 44)
                    stroke.strokeWidth = (1.5f * s).coerceAtLeast(0.8f)
                    canvas.drawLine(cx - 2f * s, cy + 3f * s, cx - 4f * s, cy - 2f * s, stroke)
                    canvas.drawLine(cx, cy + 3f * s, cx, cy - 3f * s, stroke)
                    canvas.drawLine(cx + 2f * s, cy + 3f * s, cx + 4f * s, cy - 2f * s, stroke)
                }
            }
            TtrpgBiome.MEADOW_FLOWER -> {
                fill.color = if (h > 0.5f) Color.argb(225, 252, 224, 98) else Color.argb(215, 244, 138, 178)
                canvas.drawCircle(cx - 3f * s, cy, 2.2f * s, fill)
                canvas.drawCircle(cx + 4f * s, cy - 3f * s, 1.8f * s, fill)
                fill.color = Color.argb(215, 255, 255, 255)
                canvas.drawCircle(cx + 2f * s, cy + 4f * s, 1.7f * s, fill)
            }
            TtrpgBiome.TEMPERATE_FOREST -> {
                fill.color = Color.argb(65, 10, 25, 12)
                rect.set(cx - 8f * s, cy + 2f * s, cx + 9f * s, cy + 8.5f * s)
                canvas.drawOval(rect, fill)
                fill.color = if (dark) Color.rgb(34, 88, 50) else Color.rgb(40, 112, 50)
                canvas.drawCircle(cx - 3.5f * s, cy, 5.5f * s, fill)
                fill.color = if (dark) Color.rgb(48, 118, 66) else Color.rgb(66, 152, 68)
                canvas.drawCircle(cx + 3f * s, cy - 2f * s, 5.9f * s, fill)
                fill.color = if (dark) Color.rgb(74, 146, 90) else Color.rgb(104, 190, 88)
                canvas.drawCircle(cx + 1.5f * s, cy - 3.8f * s, 2.4f * s, fill)
            }
            TtrpgBiome.JUNGLE -> {
                fill.color = if (dark) Color.rgb(18, 72, 54) else Color.rgb(22, 92, 66)
                canvas.drawCircle(cx - 4f * s, cy + 1f * s, 6.2f * s, fill)
                fill.color = if (dark) Color.rgb(34, 108, 78) else Color.rgb(38, 134, 92)
                canvas.drawCircle(cx + 3f * s, cy - 3f * s, 6.5f * s, fill)
                fill.color = if (dark) Color.rgb(70, 142, 94) else Color.rgb(92, 174, 100)
                canvas.drawCircle(cx + 1f * s, cy - 4f * s, 2.8f * s, fill)
            }
            TtrpgBiome.SWAMP_MARSH -> {
                fill.color = if (dark) Color.argb(120, 48, 98, 108) else Color.argb(125, 86, 134, 124)
                rect.set(cx - 7f * s, cy - 2f * s, cx + 7f * s, cy + 5f * s)
                canvas.drawOval(rect, fill)
                stroke.color = if (dark) Color.argb(130, 125, 160, 112) else Color.argb(135, 62, 86, 52)
                stroke.strokeWidth = (1.4f * s).coerceAtLeast(0.7f)
                canvas.drawLine(cx + 5f * s, cy + 2f * s, cx + 6f * s, cy - 5f * s, stroke)
            }
            TtrpgBiome.DESERT_DUNES -> {
                stroke.color = if (dark) Color.argb(105, 178, 140, 74) else Color.argb(125, 198, 148, 72)
                stroke.strokeWidth = (1.7f * s).coerceAtLeast(0.8f)
                rect.set(left + 3f * s, cy - 3f * s, left + t - 3f * s, cy + 7f * s)
                canvas.drawArc(rect, 200f, 140f, false, stroke)
            }
            TtrpgBiome.BADLANDS_CANYON -> {
                fill.color = if (dark) Color.rgb(138, 78, 48) else Color.rgb(176, 98, 62)
                rect.set(cx - 6f * s, cy - 4f * s, cx + 6f * s, cy + 4f * s)
                canvas.drawRoundRect(rect, 2.5f * s, 2.5f * s, fill)
                fill.color = if (dark) Color.rgb(162, 98, 64) else Color.rgb(212, 138, 94)
                rect.set(cx - 4f * s, cy - 6f * s, cx + 4f * s, cy - 2f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
            }
            TtrpgBiome.HIGHLAND_HILLS -> {
                fill.color = if (dark) Color.argb(108, 92, 102, 74) else Color.argb(110, 128, 138, 96)
                rect.set(cx - 9f * s, cy - 3f * s, cx + 9f * s, cy + 9f * s)
                canvas.drawArc(rect, 180f, 180f, true, fill)
            }
            TtrpgBiome.MOUNTAIN_PEAK -> {
                // Two-facet illustrated tabletop peak with sunlit west face & shadowed east ridge
                path.reset()
                path.moveTo(cx, cy - 10f * s)
                path.lineTo(cx - 9.8f * s, cy + 6.8f * s)
                path.lineTo(cx, cy + 6.8f * s)
                path.close()
                fill.color = if (dark) Color.rgb(112, 122, 138) else Color.rgb(142, 152, 166)
                canvas.drawPath(path, fill)

                path.reset()
                path.moveTo(cx, cy - 10f * s)
                path.lineTo(cx + 9.8f * s, cy + 6.8f * s)
                path.lineTo(cx, cy + 6.8f * s)
                path.close()
                fill.color = if (dark) Color.rgb(72, 80, 94) else Color.rgb(94, 102, 114)
                canvas.drawPath(path, fill)

                path.reset()
                path.moveTo(cx, cy - 10f * s)
                path.lineTo(cx - 4.4f * s, cy - 2f * s)
                path.lineTo(cx, cy - 4.2f * s)
                path.lineTo(cx + 4.4f * s, cy - 2f * s)
                path.close()
                fill.color = if (dark) Color.rgb(218, 228, 240) else Color.rgb(250, 252, 255)
                canvas.drawPath(path, fill)
            }
            TtrpgBiome.VOLCANIC_CALDERA -> {
                path.reset()
                path.moveTo(cx - 4.2f * s, cy - 7.5f * s)
                path.lineTo(cx + 4.2f * s, cy - 7.5f * s)
                path.lineTo(cx + 9.5f * s, cy + 6.5f * s)
                path.lineTo(cx - 9.5f * s, cy + 6.5f * s)
                path.close()
                fill.color = if (dark) Color.rgb(62, 34, 34) else Color.rgb(104, 48, 42)
                canvas.drawPath(path, fill)
                fill.color = Color.rgb(251, 146, 60)
                rect.set(cx - 4.2f * s, cy - 8.5f * s, cx + 4.2f * s, cy - 5f * s)
                canvas.drawOval(rect, fill)
                fill.color = Color.rgb(254, 240, 138)
                canvas.drawCircle(cx, cy - 6.8f * s, 1.9f * s, fill)
            }
            TtrpgBiome.TUNDRA -> {
                if (h > 0.45f) {
                    path.reset()
                    path.moveTo(cx, cy - 6.5f * s)
                    path.lineTo(cx - 4.8f * s, cy + 3.2f * s)
                    path.lineTo(cx + 4.8f * s, cy + 3.2f * s)
                    path.close()
                    fill.color = if (dark) Color.rgb(68, 108, 118) else Color.rgb(92, 136, 144)
                    canvas.drawPath(path, fill)
                }
            }
            TtrpgBiome.SNOW_ALPINE -> {
                path.reset()
                path.moveTo(cx, cy - 8.8f * s)
                path.lineTo(cx - 8.8f * s, cy + 5.8f * s)
                path.lineTo(cx + 8.8f * s, cy + 5.8f * s)
                path.close()
                fill.color = if (dark) Color.rgb(154, 178, 194) else Color.rgb(220, 234, 242)
                canvas.drawPath(path, fill)
                fill.color = Color.argb(230, 255, 255, 255)
                canvas.drawCircle(cx - 2f * s, cy - 2f * s, 2.1f * s, fill)
            }
            TtrpgBiome.ANCIENT_RUINS -> {
                fill.color = if (dark) Color.rgb(126, 114, 92) else Color.rgb(142, 128, 102)
                canvas.drawRect(cx - 6f * s, cy - 5f * s, cx - 2.5f * s, cy + 5f * s, fill)
                canvas.drawRect(cx + 2.5f * s, cy - 3f * s, cx + 6f * s, cy + 5f * s, fill)
                canvas.drawRect(cx - 7f * s, cy - 6.5f * s, cx + 7f * s, cy - 4f * s, fill)
            }
            TtrpgBiome.URBAN_METRO -> {
                fill.color = if (dark) Color.rgb(62, 74, 94) else Color.rgb(206, 214, 226)
                rect.set(left + 1.5f * s, top + 1.5f * s, left + t - 1.5f * s, top + t - 1.5f * s)
                canvas.drawRoundRect(rect, 4f * s, 4f * s, fill)
                fill.color = if (h > 0.70f) Color.rgb(225, 29, 72) else if (h > 0.36f) Color.rgb(37, 99, 235) else if (dark) Color.rgb(106, 120, 140) else Color.rgb(148, 163, 184)
                rect.set(left + 4f * s, top + 4f * s, left + 13.5f * s, top + 13.5f * s)
                canvas.drawRoundRect(rect, 2.5f * s, 2.5f * s, fill)
                fill.color = if (dark) Color.rgb(122, 138, 160) else Color.rgb(100, 116, 139)
                rect.set(left + 15f * s, top + 13.5f * s, left + 24f * s, top + 23.5f * s)
                canvas.drawRoundRect(rect, 2.5f * s, 2.5f * s, fill)
                fill.color = if (dark) Color.rgb(154, 174, 198) else Color.rgb(241, 245, 249)
                rect.set(left + 16f * s, top + 4f * s, left + 23f * s, top + 9.5f * s)
                canvas.drawRoundRect(rect, 1.5f * s, 1.5f * s, fill)
            }
            TtrpgBiome.FRESHWATER_LAKE -> {
                fill.color = if (dark) Color.argb(95, 125, 211, 252) else Color.argb(125, 224, 242, 254)
                rect.set(left + 4f * s, top + 6f * s, left + 22f * s, top + 16f * s)
                canvas.drawOval(rect, fill)
                stroke.color = if (dark) Color.argb(120, 186, 230, 253) else Color.argb(175, 255, 255, 255)
                stroke.strokeWidth = (1.6f * s).coerceAtLeast(0.8f)
                canvas.drawLine(left + 7f * s, top + 17f * s, left + 19f * s, top + 17f * s, stroke)
            }
            TtrpgBiome.VICTORY_PASS -> {
                fill.color = if (dark) Color.rgb(96, 90, 82) else Color.rgb(158, 150, 140)
                rect.set(left + 4f * s, top + 6f * s, left + 13f * s, top + 13f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
                rect.set(left + 15f * s, top + 14f * s, left + 24f * s, top + 21f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
                fill.color = Color.argb(215, 245, 158, 11)
                canvas.drawCircle(cx, cy - 3f * s, 2.5f * s, fill)
            }
            TtrpgBiome.HARBOR_PIER -> {
                fill.color = if (dark) Color.rgb(17, 56, 94) else Color.rgb(44, 152, 198)
                canvas.drawRect(left, top, left + t, top + t, fill)
                fill.color = if (dark) Color.rgb(138, 96, 56) else Color.rgb(184, 134, 84)
                rect.set(left + 3f * s, top + 6f * s, left + t - 3f * s, top + t - 6f * s)
                canvas.drawRoundRect(rect, 2f * s, 2f * s, fill)
                stroke.color = if (dark) Color.rgb(88, 56, 30) else Color.rgb(120, 78, 42)
                stroke.strokeWidth = (1.3f * s).coerceAtLeast(0.7f)
                canvas.drawLine(left + 7f * s, top + 6f * s, left + 7f * s, top + t - 6f * s, stroke)
                canvas.drawLine(left + 12f * s, top + 6f * s, left + 12f * s, top + t - 6f * s, stroke)
                canvas.drawLine(left + 17f * s, top + 6f * s, left + 17f * s, top + t - 6f * s, stroke)
                canvas.drawLine(left + 22f * s, top + 6f * s, left + 22f * s, top + t - 6f * s, stroke)
                fill.color = Color.argb(115, 254, 240, 138)
                canvas.drawCircle(left + t - 6f * s, top + 7f * s, 4.4f * s, fill)
                fill.color = Color.rgb(255, 251, 235)
                canvas.drawCircle(left + t - 6f * s, top + 7f * s, 1.9f * s, fill)
            }
        }
    }

    internal fun fillCornerRadii(out: FloatArray, nw: Boolean, ne: Boolean, se: Boolean, sw: Boolean, r: Float) {
        out[0] = if (nw) r else 0f; out[1] = out[0]
        out[2] = if (ne) r else 0f; out[3] = out[2]
        out[4] = if (se) r else 0f; out[5] = out[4]
        out[6] = if (sw) r else 0f; out[7] = out[6]
    }

    internal fun computeLandDistance(region: TtrpgRegion): IntArray {
        val w = region.width
        val h = region.height
        val total = w * h
        val dist = IntArray(total) { 9 }
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (!region.biomeAt(x, y).isWater) {
                    dist[idx] = 0
                    queue[tail++] = idx
                }
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val d = dist[cur]
            if (d >= 3) continue
            val cx = cur % w
            val cy = cur / w
            val next = d + 1
            if (cx > 0 && dist[cur - 1] > next) { dist[cur - 1] = next; queue[tail++] = cur - 1 }
            if (cx < w - 1 && dist[cur + 1] > next) { dist[cur + 1] = next; queue[tail++] = cur + 1 }
            if (cy > 0 && dist[cur - w] > next) { dist[cur - w] = next; queue[tail++] = cur - w }
            if (cy < h - 1 && dist[cur + w] > next) { dist[cur + w] = next; queue[tail++] = cur + w }
        }
        return dist
    }

    internal fun scaleBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    internal fun hash(x: Int, y: Int, seed: Long): Float {
        var h = (x.toLong() * 374761393L) xor (y.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        return abs((h xor (h ushr 16)) and 0xFFFFL).toFloat() / 65536f
    }
}
