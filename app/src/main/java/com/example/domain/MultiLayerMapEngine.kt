package com.example.domain

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure Kotlin Multi-Layer World Atlas Engine.
 *
 * Deterministically derives navigable SKY and UNDERGROUND tile layers and
 * symmetrical Surface <-> Sky / Surface <-> Underground portal links directly
 * from a region's seed, terrain elevation, cities, shrines, and dungeons.
 * Zero extra database storage required.
 */
enum class AtlasMapLayer(val label: String, val shortLabel: String, val code: String) {
    SURFACE("Surface", "Surface", "SFC"),
    SKY("Sky Routes", "Sky", "SKY"),
    UNDERGROUND("Underground", "Under", "UND")
}

enum class LayerTileKind(
    val id: Byte,
    val displayName: String,
    val dayColorArgb: Long,
    val darkColorArgb: Long,
    val moveCost: Int,
    val isPassable: Boolean,
    val habitatLabel: String,
    val preferredTypes: List<PokeType>
) {
    // --- SKY LAYER (0..5) ---
    SKY_OPEN(0, "Open Sky", 0xFF7DD3FC, 0xFF0C2D57, 2, true, "High Altitude", listOf(PokeType.FLYING, PokeType.DRAGON)),
    CLOUD_BANK(1, "Cloud Bank", 0xFFEFF6FF, 0xFF334155, 2, true, "Cloud Deck", listOf(PokeType.FLYING, PokeType.FAIRY, PokeType.NORMAL)),
    WIND_CURRENT(2, "Wind Current", 0xFF38BDF8, 0xFF0EA5E9, 1, true, "Jetstream", listOf(PokeType.FLYING, PokeType.ELECTRIC)),
    FLOATING_ISLAND(3, "Floating Isle", 0xFF86EFAC, 0xFF1F5C44, 1, true, "Sky Islet", listOf(PokeType.GRASS, PokeType.FLYING, PokeType.FAIRY)),
    SKY_ROOST(4, "Sky Roost", 0xFFFDE68A, 0xFFB45309, 1, true, "Sky Sanctuary", listOf(PokeType.DRAGON, PokeType.FLYING, PokeType.PSYCHIC)),
    STORM_SQUALL(5, "Storm Squall", 0xFF64748B, 0xFF1E293B, 3, true, "Thunderhead", listOf(PokeType.ELECTRIC, PokeType.FLYING, PokeType.WATER)),

    // --- UNDERGROUND LAYER (10..16) ---
    SOLID_ROCK(10, "Bedrock", 0xFF334155, 0xFF0F172A, 9, false, "Solid Rock", listOf(PokeType.ROCK, PokeType.GROUND)),
    CAVERN_FLOOR(11, "Cavern Floor", 0xFF64748B, 0xFF283447, 1, true, "Cavern", listOf(PokeType.ROCK, PokeType.GROUND, PokeType.DARK, PokeType.POISON)),
    TUNNEL_RAIL(12, "Tunnel Line", 0xFF94A3B8, 0xFF475569, 1, true, "Metro Tunnel", listOf(PokeType.STEEL, PokeType.ELECTRIC, PokeType.NORMAL)),
    CRYSTAL_VEIN(13, "Crystal Vein", 0xFF67E8F9, 0xFF155E75, 2, true, "Crystal Grotto", listOf(PokeType.PSYCHIC, PokeType.FAIRY, PokeType.ICE, PokeType.ROCK)),
    SUB_LAKE(14, "Underground Lake", 0xFF0284C7, 0xFF0B3B59, 2, true, "Subterranean Sea", listOf(PokeType.WATER, PokeType.GROUND, PokeType.GHOST)),
    FOSSIL_BED(15, "Fossil Deposit", 0xFFD97706, 0xFF78350F, 2, true, "Fossil Strata", listOf(PokeType.ROCK, PokeType.GROUND, PokeType.BUG)),
    MAGMA_VENT(16, "Magma Chamber", 0xFFDC2626, 0xFF7F1D1D, 3, true, "Thermal Vent", listOf(PokeType.FIRE, PokeType.ROCK, PokeType.GROUND));

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: Byte, layer: AtlasMapLayer): LayerTileKind =
            byId[id] ?: if (layer == AtlasMapLayer.SKY) SKY_OPEN else SOLID_ROCK
    }
}

data class LayerPortal(
    val id: String,
    val fromLayer: AtlasMapLayer,
    val toLayer: AtlasMapLayer,
    val tileX: Int,
    val tileY: Int,
    val label: String,
    val sourcePinId: String? = null
)

data class DerivedLayerMap(
    val regionId: String,
    val layer: AtlasMapLayer,
    val width: Int,
    val height: Int,
    val tiles: ByteArray,
    val portals: List<LayerPortal>
) {
    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height
    fun tileAt(x: Int, y: Int): LayerTileKind {
        if (!inBounds(x, y)) return if (layer == AtlasMapLayer.SKY) LayerTileKind.SKY_OPEN else LayerTileKind.SOLID_ROCK
        return LayerTileKind.fromId(tiles[y * width + x], layer)
    }
    fun portalAt(x: Int, y: Int, tolerance: Int = 1): LayerPortal? =
        portals.firstOrNull { abs(it.tileX - x) <= tolerance && abs(it.tileY - y) <= tolerance }
}

object MultiLayerMapEngine {

    /** Returns all portals visible on the Surface layer leading to Sky or Underground. */
    fun buildSurfacePortals(region: TtrpgRegion, pins: List<TtrpgPin>): List<LayerPortal> {
        val sky = buildSkyPortals(region, pins).map {
            it.copy(id = "sfc_${it.id}", fromLayer = AtlasMapLayer.SURFACE, toLayer = AtlasMapLayer.SKY)
        }
        val under = buildUndergroundPortals(region, pins).map {
            it.copy(id = "sfc_${it.id}", fromLayer = AtlasMapLayer.SURFACE, toLayer = AtlasMapLayer.UNDERGROUND)
        }
        return sky + under
    }

    fun buildLayer(region: TtrpgRegion, pins: List<TtrpgPin>, layer: AtlasMapLayer): DerivedLayerMap {
        require(layer != AtlasMapLayer.SURFACE) { "Use base TtrpgRegion directly for SURFACE layer." }
        return when (layer) {
            AtlasMapLayer.SKY -> buildSkyLayer(region, pins)
            AtlasMapLayer.UNDERGROUND -> buildUndergroundLayer(region, pins)
            AtlasMapLayer.SURFACE -> error("Handled above")
        }
    }

    private fun buildSkyPortals(region: TtrpgRegion, pins: List<TtrpgPin>): List<LayerPortal> {
        val candidates = pins.filter {
            it.category in setOf(
                TtrpgPinCategory.LEAGUE, TtrpgPinCategory.SHRINE,
                TtrpgPinCategory.CITY, TtrpgPinCategory.GYM, TtrpgPinCategory.TOWN
            )
        }.sortedBy { pin ->
            when (pin.category) {
                TtrpgPinCategory.LEAGUE -> 0
                TtrpgPinCategory.SHRINE -> 1
                TtrpgPinCategory.CITY -> 2
                TtrpgPinCategory.GYM -> 3
                else -> 4
            }
        }.take(4)

        val result = mutableListOf<LayerPortal>()
        candidates.forEachIndexed { idx, p ->
            result += LayerPortal(
                id = "sky_${region.id}_$idx",
                fromLayer = AtlasMapLayer.SKY,
                toLayer = AtlasMapLayer.SURFACE,
                tileX = p.tileX.coerceIn(1, (region.width - 2).coerceAtLeast(1)),
                tileY = p.tileY.coerceIn(1, (region.height - 2).coerceAtLeast(1)),
                label = "Sky Dock · ${p.title}",
                sourcePinId = p.id
            )
        }

        // Guarantee at least 2 sky anchors using highest peaks if pins are sparse
        if (result.size < 2) {
            val peakCoords = findTopElevations(region, 4)
            peakCoords.forEachIndexed { idx, (px, py) ->
                if (result.size < 2 && result.none { hypot((it.tileX - px).toDouble(), (it.tileY - py).toDouble()) < 6.0 }) {
                    result += LayerPortal(
                        id = "sky_peak_${region.id}_$idx",
                        fromLayer = AtlasMapLayer.SKY,
                        toLayer = AtlasMapLayer.SURFACE,
                        tileX = px,
                        tileY = py,
                        label = "Updraft Ridge ${idx + 1}"
                    )
                }
            }
        }
        return result
    }

    private fun buildUndergroundPortals(region: TtrpgRegion, pins: List<TtrpgPin>): List<LayerPortal> {
        val candidates = pins.filter {
            it.category in setOf(
                TtrpgPinCategory.DUNGEON, TtrpgPinCategory.CITY,
                TtrpgPinCategory.LEAGUE, TtrpgPinCategory.PORT,
                TtrpgPinCategory.GYM, TtrpgPinCategory.DANGER
            )
        }.sortedBy { pin ->
            when (pin.category) {
                TtrpgPinCategory.DUNGEON -> 0
                TtrpgPinCategory.DANGER -> 1
                TtrpgPinCategory.CITY -> 2
                TtrpgPinCategory.LEAGUE -> 3
                TtrpgPinCategory.PORT -> 4
                else -> 5
            }
        }.take(6)

        val result = mutableListOf<LayerPortal>()
        candidates.forEachIndexed { idx, p ->
            result += LayerPortal(
                id = "und_${region.id}_$idx",
                fromLayer = AtlasMapLayer.UNDERGROUND,
                toLayer = AtlasMapLayer.SURFACE,
                tileX = p.tileX.coerceIn(1, (region.width - 2).coerceAtLeast(1)),
                tileY = p.tileY.coerceIn(1, (region.height - 2).coerceAtLeast(1)),
                label = "Shaft · ${p.title}",
                sourcePinId = p.id
            )
        }

        if (result.size < 2) {
            val w = region.width
            val h = region.height
            val fallback = listOf(w / 3 to h / 2, (w * 2) / 3 to h / 2)
            fallback.forEachIndexed { idx, (fx, fy) ->
                if (result.size < 2 && result.none { abs(it.tileX - fx) + abs(it.tileY - fy) < 6 }) {
                    result += LayerPortal(
                        id = "und_shaft_${region.id}_$idx",
                        fromLayer = AtlasMapLayer.UNDERGROUND,
                        toLayer = AtlasMapLayer.SURFACE,
                        tileX = fx.coerceIn(1, (w - 2).coerceAtLeast(1)),
                        tileY = fy.coerceIn(1, (h - 2).coerceAtLeast(1)),
                        label = "Cavern Entrance ${idx + 1}"
                    )
                }
            }
        }
        return result
    }

    private fun buildSkyLayer(region: TtrpgRegion, pins: List<TtrpgPin>): DerivedLayerMap {
        val w = region.width
        val h = region.height
        val size = w * h
        val tiles = ByteArray(size) { LayerTileKind.SKY_OPEN.id }
        val rng = Random(region.seed xor 0x51A7BEEFL)
        val portals = buildSkyPortals(region, pins)

        // 1. Drifting cloud banks and occasional storm squalls
        for (y in 0 until h) {
            for (x in 0 until w) {
                val n = pseudoNoise(x, y, region.seed xor 0x2233L)
                val edgeStorm = (x < 3 || y < 3 || x >= w - 3 || y >= h - 3) && n > 0.68f
                val biome = region.biomeAt(x, y)
                when {
                    edgeStorm || (biome == TtrpgBiome.VOLCANIC_CALDERA && n > 0.72f) ->
                        tiles[y * w + x] = LayerTileKind.STORM_SQUALL.id
                    n > 0.60f -> tiles[y * w + x] = LayerTileKind.CLOUD_BANK.id
                }
            }
        }

        // 2. Floating sky islands mirror actual surface mountain peaks & shrine summits
        val peaks = findTopElevations(region, 5)
        if (peaks.isNotEmpty()) {
            peaks.forEachIndexed { idx, (px, py) ->
                val rad = if (idx == 0) 2 else 1
                stampDisk(tiles, w, h, px, py, rad, LayerTileKind.FLOATING_ISLAND.id)
                if (idx == 0) tiles[py * w + px] = LayerTileKind.SKY_ROOST.id
            }
        } else {
            val extraIsles = 3 + rng.nextInt(3)
            repeat(extraIsles) {
                val ix = 4 + rng.nextInt((w - 8).coerceAtLeast(1))
                val iy = 4 + rng.nextInt((h - 8).coerceAtLeast(1))
                stampDisk(tiles, w, h, ix, iy, 1 + rng.nextInt(2), LayerTileKind.FLOATING_ISLAND.id)
            }
        }

        // 3. Connect all Sky Roosts via glowing Wind Current airways (+ loop back to first)
        for (i in 0 until portals.size - 1) {
            val a = portals[i]
            val b = portals[i + 1]
            carveCorridor(tiles, w, h, a.tileX, a.tileY, b.tileX, b.tileY, LayerTileKind.WIND_CURRENT.id)
        }
        if (portals.size >= 3) {
            carveCorridor(tiles, w, h, portals.last().tileX, portals.last().tileY, portals.first().tileX, portals.first().tileY, LayerTileKind.WIND_CURRENT.id)
        }

        // 4. Stamp floating island aprons & central Sky Roost sanctuary pads
        portals.forEach { p ->
            stampDisk(tiles, w, h, p.tileX, p.tileY, 2, LayerTileKind.FLOATING_ISLAND.id)
            tiles[p.tileY * w + p.tileX] = LayerTileKind.SKY_ROOST.id
        }

        return DerivedLayerMap(region.id, AtlasMapLayer.SKY, w, h, tiles, portals)
    }

    private fun buildUndergroundLayer(region: TtrpgRegion, pins: List<TtrpgPin>): DerivedLayerMap {
        val w = region.width
        val h = region.height
        val size = w * h
        val tiles = ByteArray(size) { LayerTileKind.SOLID_ROCK.id }
        val rng = Random(region.seed xor 0x3C47C4A5L)
        val portals = buildUndergroundPortals(region, pins)

        // 1. Subterranean terrain mirrors surface geology (caves under peaks, seas under lakes, magma under volcanoes)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val n = pseudoNoise(x, y, region.seed xor 0x8811L)
                val surf = region.biomeAt(x, y)
                val elev = region.elevationAt(x, y)
                val river = region.riverAt(x, y)
                val idx = y * w + x
                when {
                    surf == TtrpgBiome.VOLCANIC_CALDERA && n > 0.34f ->
                        tiles[idx] = LayerTileKind.MAGMA_VENT.id
                    (surf == TtrpgBiome.FRESHWATER_LAKE || (river > 0 && n > 0.56f)) ->
                        tiles[idx] = LayerTileKind.SUB_LAKE.id
                    (surf == TtrpgBiome.SNOW_ALPINE || surf == TtrpgBiome.MOUNTAIN_PEAK) && n > 0.52f ->
                        tiles[idx] = if (n > 0.66f) LayerTileKind.CRYSTAL_VEIN.id else LayerTileKind.CAVERN_FLOOR.id
                    (surf == TtrpgBiome.DESERT_DUNES || surf == TtrpgBiome.BADLANDS_CANYON) && n > 0.54f ->
                        tiles[idx] = LayerTileKind.FOSSIL_BED.id
                    elev >= 55 && n > 0.50f ->
                        tiles[idx] = LayerTileKind.CAVERN_FLOOR.id
                    n > 0.69f -> tiles[idx] = LayerTileKind.CRYSTAL_VEIN.id
                    n > 0.58f -> tiles[idx] = LayerTileKind.CAVERN_FLOOR.id
                }
            }
        }

        // 2. Connect every underground portal with carved metro/mine tunnels (nearest-neighbor chain + loop)
        val sorted = portals.sortedBy { it.tileX }
        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            carveCorridor(tiles, w, h, a.tileX, a.tileY, b.tileX, b.tileY, LayerTileKind.TUNNEL_RAIL.id)
        }
        if (sorted.size >= 3) {
            carveCorridor(tiles, w, h, sorted.first().tileX, sorted.first().tileY, sorted.last().tileX, sorted.last().tileY, LayerTileKind.CAVERN_FLOOR.id)
        }
        // Link a crystal grotto pocket off main hubs beneath high ridges
        if (sorted.isNotEmpty()) {
            repeat(2) {
                val hub = sorted[rng.nextInt(sorted.size)]
                val gx = (hub.tileX + rng.nextInt(-8, 9)).coerceIn(2, (w - 3).coerceAtLeast(2))
                val gy = (hub.tileY + rng.nextInt(-6, 7)).coerceIn(2, (h - 3).coerceAtLeast(2))
                carveCorridor(tiles, w, h, hub.tileX, hub.tileY, gx, gy, LayerTileKind.CAVERN_FLOOR.id)
                stampDisk(tiles, w, h, gx, gy, 1, LayerTileKind.CRYSTAL_VEIN.id)
            }
        }

        // 3. Stamp walkable cavern pads at every shaft entrance
        portals.forEach { p ->
            stampDisk(tiles, w, h, p.tileX, p.tileY, 1, LayerTileKind.CAVERN_FLOOR.id)
            tiles[p.tileY * w + p.tileX] = LayerTileKind.TUNNEL_RAIL.id
        }

        return DerivedLayerMap(region.id, AtlasMapLayer.UNDERGROUND, w, h, tiles, portals)
    }

    /** Generates a lightweight encounter table for Sky or Underground tiles. */
    fun buildLayerEncounterTable(
        allPokemon: List<PokemonSummary>,
        tile: LayerTileKind,
        regionMinLevel: Int,
        regionMaxLevel: Int,
        allowedGens: Set<Int>,
        seed: Long
    ): List<EncounterSlot> {
        val safePool = PokemonEcologyEngine.usableNonLegendaryPool(allPokemon, allowedGens)
        val pool = safePool.filter { p ->
            p.types.any { t -> t in tile.preferredTypes }
        }.ifEmpty { safePool }
        if (pool.isEmpty()) return emptyList()
        val rng = Random(seed)
        val picks = pool.shuffled(rng).take(5)
        val weights = listOf(35, 25, 20, 13, 7)
        val rarities = listOf("Common", "Common", "Uncommon", "Rare", "Very Rare")
        val lvLow = regionMinLevel.coerceAtLeast(2)
        val lvHigh = regionMaxLevel.coerceAtLeast(lvLow + 2)
        return picks.mapIndexed { idx, p ->
            val minL = (lvLow + idx * ((lvHigh - lvLow) / 5)).coerceAtMost(lvHigh)
            val maxL = (minL + 4).coerceAtMost(lvHigh)
            EncounterSlot(
                pokemonId = p.id,
                displayName = p.displayName,
                types = p.types,
                rarityLabel = rarities[idx.coerceAtMost(rarities.lastIndex)],
                weight = weights[idx.coerceAtMost(weights.lastIndex)],
                minLevel = minL,
                maxLevel = maxL,
                generation = PokemonEcologyEngine.generationOf(p.id)
            )
        }
    }

    private fun stampDisk(buf: ByteArray, w: Int, h: Int, cx: Int, cy: Int, rad: Int, id: Byte) {
        for (dy in -rad..rad) {
            for (dx in -rad..rad) {
                if (dx * dx + dy * dy <= rad * rad + 1) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 0 until w && ny in 0 until h) {
                        buf[ny * w + nx] = id
                    }
                }
            }
        }
    }

    private fun carveCorridor(buf: ByteArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int, id: Byte) {
        var cx = x0.coerceIn(0, w - 1)
        var cy = y0.coerceIn(0, h - 1)
        val tx = x1.coerceIn(0, w - 1)
        val ty = y1.coerceIn(0, h - 1)
        while (cx != tx) {
            buf[cy * w + cx] = id
            cx += if (tx > cx) 1 else -1
        }
        while (cy != ty) {
            buf[cy * w + cx] = id
            cy += if (ty > cy) 1 else -1
        }
        buf[ty * w + tx] = id
    }

    private fun findTopElevations(region: TtrpgRegion, limit: Int): List<Pair<Int, Int>> {
        val step = if (region.width > 56) 3 else 2
        val list = mutableListOf<Triple<Int, Int, Int>>()
        for (y in 2 until region.height - 2 step step) {
            for (x in 2 until region.width - 2 step step) {
                val e = region.elevationAt(x, y)
                if (e >= 60) list += Triple(x, y, e)
            }
        }
        return list.sortedByDescending { it.third }.take(limit).map { it.first to it.second }
    }

    private fun pseudoNoise(x: Int, y: Int, seed: Long): Float {
        var h = ((x / 2).toLong() * 374761393L) xor ((y / 2).toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        val coarse = abs((h xor (h ushr 16)) and 0xFFFFL).toFloat() / 65536f
        var h2 = (x.toLong() * 144269504L) xor (y.toLong() * 22695477L) xor (seed + 97L)
        h2 = (h2 xor (h2 ushr 15)) * 668265263L
        val fine = abs((h2 xor (h2 ushr 13)) and 0xFFFFL).toFloat() / 65536f
        return coarse * 0.72f + fine * 0.28f
    }
}
