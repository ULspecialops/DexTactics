package com.example.domain

/**
 * Pure Kotlin (zero Android imports) In-App GM Map Painter Engine.
 *
 * Supports:
 * - Raise / Lower land elevation
 * - Biome brush
 * - River, Road, Bridge carving
 * - Fog reveal / conceal brush
 * - Full Undo / Redo command stack
 * - Dirty 16×16 chunk coordinate tracking for instant re-rasterization
 * - Compact RLE persistence into Room v14 `region_painter_overrides`
 */
enum class MapPaintTool(val label: String, val code: String) {
    RAISE_LAND("Raise", "ELV+"),
    LOWER_LAND("Lower", "ELV-"),
    BIOME("Biome", "BIO"),
    RIVER("River", "RIV"),
    ROAD("Road", "RD"),
    BRIDGE("Bridge", "BRG"),
    FOG_CLEAR("Clear Fog", "FOG-"),
    FOG_HIDE("Hide Fog", "FOG+")
}

data class PaintDeltaTile(
    val index: Int,
    val prevElev: Int,
    val nextElev: Int,
    val prevBiome: Byte,
    val nextBiome: Byte,
    val prevRiver: Byte,
    val nextRiver: Byte,
    val prevRoad: Byte,
    val nextRoad: Byte,
    val prevExplored: Boolean,
    val nextExplored: Boolean
)

data class PaintStroke(
    val tool: MapPaintTool,
    val tiles: List<PaintDeltaTile>,
    val dirtyChunks: Set<Long>
)

enum class MapPaintShape(val label: String) {
    BRUSH("Brush"),
    LINE("Line"),
    FILL("Fill");

    fun next(): MapPaintShape = entries[(ordinal + 1) % entries.size]
}

class MapPainterSession(
    val width: Int,
    val height: Int,
    val maxHistory: Int = 40
) {
    private val undoStack = ArrayDeque<PaintStroke>()
    private val redoStack = ArrayDeque<PaintStroke>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    private fun applyToTile(
        region: TtrpgRegion,
        tx: Int,
        ty: Int,
        tool: MapPaintTool,
        paintBiome: TtrpgBiome,
        deltas: MutableList<PaintDeltaTile>,
        dirty: MutableSet<Long>
    ) {
        if (!region.inBounds(tx, ty)) return
        val idx = ty * region.width + tx
        val prevElev = region.elevations[idx].toInt() and 0xFF
        val prevBiome = region.biomes[idx]
        val prevRiver = region.rivers[idx]
        val prevRoad = region.roads[idx]
        val prevExp = region.fogOfWar[idx].toInt() != 0

        var nextElev = prevElev
        var nextBiome = prevBiome
        var nextRiver = prevRiver
        var nextRoad = prevRoad
        var nextExp = prevExp

        when (tool) {
            MapPaintTool.RAISE_LAND -> {
                nextElev = (prevElev + 10).coerceAtMost(100)
                if (nextElev >= 40 && TtrpgBiome.fromId(prevBiome).isWater) {
                    nextBiome = TtrpgBiome.BEACH_COAST.id
                }
            }
            MapPaintTool.LOWER_LAND -> {
                nextElev = (prevElev - 10).coerceAtLeast(0)
                if (nextElev < 40) {
                    nextBiome = TtrpgBiome.DEEP_OCEAN.id
                    nextRiver = 0
                } else if (nextElev in 40..45 && !TtrpgBiome.fromId(prevBiome).isWater) {
                    nextBiome = TtrpgBiome.BEACH_COAST.id
                }
            }
            MapPaintTool.BIOME -> {
                nextBiome = paintBiome.id
                if (!paintBiome.isWater && prevElev < 48) {
                    nextElev = if (paintBiome == TtrpgBiome.BEACH_COAST) 42 else 50
                } else if (paintBiome.isWater && prevElev >= 40) {
                    nextElev = if (paintBiome == TtrpgBiome.DEEP_OCEAN) 24 else 36
                }
            }
            MapPaintTool.RIVER -> {
                nextRiver = if ((prevRiver.toInt() and 0xFF) >= 2) 2 else 1
            }
            MapPaintTool.ROAD -> {
                nextRoad = if (TtrpgBiome.fromId(prevBiome).isWater || (prevRiver.toInt() and 0xFF) > 0) 2 else 1
            }
            MapPaintTool.BRIDGE -> {
                nextRoad = 2
            }
            MapPaintTool.FOG_CLEAR -> {
                nextExp = true
            }
            MapPaintTool.FOG_HIDE -> {
                nextExp = false
            }
        }

        if (nextElev != prevElev || nextBiome != prevBiome || nextRiver != prevRiver ||
            nextRoad != prevRoad || nextExp != prevExp
        ) {
            val clampedElev = nextElev.coerceIn(0, 100)
            region.elevations[idx] = clampedElev.toByte()
            region.biomes[idx] = nextBiome
            region.rivers[idx] = nextRiver
            region.roads[idx] = nextRoad
            region.fogOfWar[idx] = if (nextExp) 1 else 0
            deltas.add(
                PaintDeltaTile(
                    index = idx,
                    prevElev = prevElev, nextElev = clampedElev,
                    prevBiome = prevBiome, nextBiome = nextBiome,
                    prevRiver = prevRiver, nextRiver = nextRiver,
                    prevRoad = prevRoad, nextRoad = nextRoad,
                    prevExplored = prevExp, nextExplored = nextExp
                )
            )
            val coords = dirtyChunkCoordsForTile(tx, ty, region.width, region.height)
            for (c in coords) {
                dirty.add(packChunk(c.cx, c.cy))
            }
        }
    }

    private fun commitStroke(tool: MapPaintTool, deltas: List<PaintDeltaTile>, dirty: Set<Long>) {
        if (deltas.isEmpty()) return
        undoStack.addLast(PaintStroke(tool, deltas, dirty))
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
    }

    /**
     * Applies a circular brush stroke directly to the given mutable region arrays.
     * Returns the dirty 16×16 chunk keys (packed as (chunkX shl 32) or chunkY).
     */
    fun applyStroke(
        region: TtrpgRegion,
        centerX: Int,
        centerY: Int,
        radius: Int,
        tool: MapPaintTool,
        paintBiome: TtrpgBiome = TtrpgBiome.GRASSLAND
    ): Set<Long> {
        val deltas = mutableListOf<PaintDeltaTile>()
        val dirty = mutableSetOf<Long>()
        val r = radius.coerceIn(0, 3)

        for (dy in -r..r) {
            for (dx in -r..r) {
                if (dx * dx + dy * dy > r * r + 1) continue
                applyToTile(region, centerX + dx, centerY + dy, tool, paintBiome, deltas, dirty)
            }
        }
        commitStroke(tool, deltas, dirty)
        return dirty
    }

    /**
     * Applies a crisp Bresenham line stroke (ideal for carving rivers, roads, bridges, and mountain ridges).
     */
    fun applyLineStroke(
        region: TtrpgRegion,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        radius: Int,
        tool: MapPaintTool,
        paintBiome: TtrpgBiome = TtrpgBiome.GRASSLAND
    ): Set<Long> {
        val deltas = mutableListOf<PaintDeltaTile>()
        val dirty = mutableSetOf<Long>()
        val visited = HashSet<Int>()
        val r = radius.coerceIn(0, 2)

        var cx = x0
        var cy = y0
        val dx = kotlin.math.abs(x1 - x0)
        val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy

        while (true) {
            for (oy in -r..r) {
                for (ox in -r..r) {
                    if (ox * ox + oy * oy > r * r + 1) continue
                    val tx = cx + ox
                    val ty = cy + oy
                    if (region.inBounds(tx, ty) && visited.add(ty * region.width + tx)) {
                        applyToTile(region, tx, ty, tool, paintBiome, deltas, dirty)
                    }
                }
            }
            if (cx == x1 && cy == y1) break
            val e2 = err * 2
            if (e2 >= dy) { err += dy; cx += sx }
            if (e2 <= dx) { err += dx; cy += sy }
        }
        commitStroke(tool, deltas, dirty)
        return dirty
    }

    /**
     * Safe bounded BFS flood fill for biome/fog regions (capped at [maxTiles] to prevent huge stalls).
     */
    fun applyFloodFill(
        region: TtrpgRegion,
        startX: Int,
        startY: Int,
        tool: MapPaintTool,
        paintBiome: TtrpgBiome = TtrpgBiome.GRASSLAND,
        maxTiles: Int = 512
    ): Set<Long> {
        if (!region.inBounds(startX, startY)) return emptySet()
        val startIdx = startY * region.width + startX
        val targetBiome = region.biomes[startIdx]
        val targetExp = region.fogOfWar[startIdx]
        val isFogTool = tool == MapPaintTool.FOG_CLEAR || tool == MapPaintTool.FOG_HIDE

        val deltas = mutableListOf<PaintDeltaTile>()
        val dirty = mutableSetOf<Long>()
        val queue = ArrayDeque<Int>()
        val seen = HashSet<Int>()
        queue.addLast(startIdx)
        seen.add(startIdx)

        var processed = 0
        while (queue.isNotEmpty() && processed < maxTiles) {
            val idx = queue.removeFirst()
            val tx = idx % region.width
            val ty = idx / region.width
            val matches = if (isFogTool) region.fogOfWar[idx] == targetExp else region.biomes[idx] == targetBiome
            if (!matches) continue

            applyToTile(region, tx, ty, tool, paintBiome, deltas, dirty)
            processed++

            if (tx > 0 && seen.add(idx - 1)) queue.addLast(idx - 1)
            if (tx + 1 < region.width && seen.add(idx + 1)) queue.addLast(idx + 1)
            if (ty > 0 && seen.add(idx - region.width)) queue.addLast(idx - region.width)
            if (ty + 1 < region.height && seen.add(idx + region.width)) queue.addLast(idx + region.width)
        }
        commitStroke(tool, deltas, dirty)
        return dirty
    }

    fun undo(region: TtrpgRegion): Set<Long> {
        val stroke = undoStack.removeLastOrNull() ?: return emptySet()
        for (i in stroke.tiles.indices.reversed()) {
            val d = stroke.tiles[i]
            region.elevations[d.index] = d.prevElev.coerceIn(0, 100).toByte()
            region.biomes[d.index] = d.prevBiome
            region.rivers[d.index] = d.prevRiver
            region.roads[d.index] = d.prevRoad
            region.fogOfWar[d.index] = if (d.prevExplored) 1 else 0
        }
        redoStack.addLast(stroke)
        return stroke.dirtyChunks
    }

    fun redo(region: TtrpgRegion): Set<Long> {
        val stroke = redoStack.removeLastOrNull() ?: return emptySet()
        for (d in stroke.tiles) {
            region.elevations[d.index] = d.nextElev.coerceIn(0, 100).toByte()
            region.biomes[d.index] = d.nextBiome
            region.rivers[d.index] = d.nextRiver
            region.roads[d.index] = d.nextRoad
            region.fogOfWar[d.index] = if (d.nextExplored) 1 else 0
        }
        undoStack.addLast(stroke)
        return stroke.dirtyChunks
    }

    companion object {
        fun packChunk(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)

        /**
         * Returns the chunk containing `(tx, ty)` plus any adjacent neighbor chunks
         * when the tile lies on a chunk seam so border/elevation shading stays seamless.
         */
        fun dirtyChunkCoordsForTile(
            tx: Int,
            ty: Int,
            regionW: Int,
            regionH: Int,
            chunkSize: Int = 16
        ): List<ChunkCoord> {
            val cs = chunkSize.coerceAtLeast(1)
            if (regionW <= 0 || regionH <= 0 || tx !in 0 until regionW || ty !in 0 until regionH) {
                return emptyList()
            }
            val maxCx = ChunkGridMath.chunkCountX(regionW, cs) - 1
            val maxCy = ChunkGridMath.chunkCountY(regionH, cs) - 1
            val cx = tx / cs
            val cy = ty / cs
            val lx = tx % cs
            val ly = ty % cs

            val dxs = when {
                lx == 0 && cx > 0 -> intArrayOf(0, -1)
                lx == cs - 1 && cx < maxCx -> intArrayOf(0, 1)
                else -> intArrayOf(0)
            }
            val dys = when {
                ly == 0 && cy > 0 -> intArrayOf(0, -1)
                ly == cs - 1 && cy < maxCy -> intArrayOf(0, 1)
                else -> intArrayOf(0)
            }
            val out = ArrayList<ChunkCoord>(dxs.size * dys.size)
            for (dy in dys) {
                for (dx in dxs) {
                    val ncx = cx + dx
                    val ncy = cy + dy
                    if (ncx in 0..maxCx && ncy in 0..maxCy) {
                        out.add(ChunkCoord(ncx, ncy))
                    }
                }
            }
            return out
        }

        /** Encodes a ByteArray with lightweight run-length encoding ("val:count,..."). */
        fun encodeRle(data: ByteArray): String {
            if (data.isEmpty()) return ""
            val sb = StringBuilder()
            var cur = data[0]
            var count = 1
            for (i in 1 until data.size) {
                if (data[i] == cur) {
                    count++
                } else {
                    if (sb.isNotEmpty()) sb.append(',')
                    sb.append(cur.toInt() and 0xFF).append(':').append(count)
                    cur = data[i]
                    count = 1
                }
            }
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(cur.toInt() and 0xFF).append(':').append(count)
            return sb.toString()
        }

        /** Decodes RLE string produced by [encodeRle]. */
        fun decodeRle(encoded: String, expectedSize: Int): ByteArray? {
            if (encoded.isBlank() || expectedSize < 0) return null
            val out = ByteArray(expectedSize)
            var pos = 0
            val parts = encoded.split(',')
            for (part in parts) {
                val colon = part.indexOf(':')
                if (colon <= 0) return null
                val v = part.substring(0, colon).toIntOrNull() ?: return null
                val count = part.substring(colon + 1).toIntOrNull() ?: return null
                if (count <= 0) continue
                val b = v.toByte()
                val end = (pos + count).coerceAtMost(expectedSize)
                while (pos < end) {
                    out[pos++] = b
                }
            }
            return out
        }

        fun exportOverride(region: TtrpgRegion, revision: Int): RegionPainterOverrideModel {
            return RegionPainterOverrideModel(
                regionId = region.id,
                elevDeltaRle = encodeRle(region.elevations),
                biomeOverrideRle = encodeRle(region.biomes),
                roadMaskRle = encodeRle(region.roads),
                riverMaskRle = encodeRle(region.rivers),
                revision = revision
            )
        }

        fun applyOverride(region: TtrpgRegion, override: RegionPainterOverrideModel): Boolean {
            val total = region.width * region.height
            var applied = false
            decodeRle(override.elevDeltaRle, total)?.let { elevB ->
                val len = minOf(elevB.size, region.elevations.size)
                for (i in 0 until len) {
                    region.elevations[i] = (elevB[i].toInt() and 0xFF).coerceIn(0, 100).toByte()
                }
                applied = true
            }
            decodeRle(override.biomeOverrideRle, total)?.let { bioB ->
                val len = minOf(bioB.size, region.biomes.size)
                bioB.copyInto(region.biomes, endIndex = len)
                applied = true
            }
            decodeRle(override.roadMaskRle, total)?.let { rdB ->
                val len = minOf(rdB.size, region.roads.size)
                rdB.copyInto(region.roads, endIndex = len)
                applied = true
            }
            decodeRle(override.riverMaskRle, total)?.let { rivB ->
                val len = minOf(rivB.size, region.rivers.size)
                rivB.copyInto(region.rivers, endIndex = len)
                applied = true
            }
            return applied
        }
    }
}
