package com.example.domain

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Pure Kotlin weighted A* route planner for TTRPG party travel across a region grid.
 * Prefers marked routes, bridges, and harbor piers while factoring terrain difficulty
 * into total move cost, estimated tabletop travel days, and encounter risk.
 */
data class TravelStep(val x: Int, val y: Int, val stepCost: Float)

data class TravelPlan(
    val startX: Int,
    val startY: Int,
    val destX: Int,
    val destY: Int,
    val path: List<TravelStep>,
    val totalMoveCost: Float,
    val estimatedDays: Float,
    val dangerRating: String, // "Safe", "Moderate", "Perilous"
    val usesWater: Boolean,
    val rationsRequired: Int = 0,
    val expectedEncounters: Int = 0,
    val campStops: List<Pair<Int, Int>> = emptyList()
) {
    val tileCount: Int get() = (path.size - 1).coerceAtLeast(0)
}

object WorldTravelPlanner {

    private val DIR_DX = intArrayOf(1, -1, 0, 0)
    private val DIR_DY = intArrayOf(0, 0, 1, -1)

    fun packTileKey(x: Int, y: Int): Long =
        (x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)

    fun planRoute(
        region: TtrpgRegion,
        startX: Int,
        startY: Int,
        destX: Int,
        destY: Int,
        allowDeepSea: Boolean = true,
        weather: RegionWeather = RegionWeather.CLEAR,
        outbreakTiles: Set<Long>? = null
    ): TravelPlan? {
        if (!region.inBounds(startX, startY) || !region.inBounds(destX, destY)) return null
        if (startX == destX && startY == destY) {
            return TravelPlan(
                startX = startX,
                startY = startY,
                destX = destX,
                destY = destY,
                path = listOf(TravelStep(startX, startY, 0f)),
                totalMoveCost = 0f,
                estimatedDays = 0f,
                dangerRating = "Safe",
                usesWater = false
            )
        }

        val w = region.width
        val total = w * region.height
        val gScore = FloatArray(total) { Float.POSITIVE_INFINITY }
        val cameFrom = IntArray(total) { -1 }
        val closed = BooleanArray(total)

        val startIdx = region.index(startX, startY)
        val goalIdx = region.index(destX, destY)
        gScore[startIdx] = 0f

        val open = PriorityQueue<Long>(11, compareBy { it ushr 32 })
        fun packNode(f: Float, idx: Int): Long {
            val fi = (f * 1024f).toInt().coerceIn(0, 0x7FFF_FFFF)
            return (fi.toLong() shl 32) or (idx.toLong() and 0xFFFFFFFFL)
        }
        open.add(packNode(heuristic(startX, startY, destX, destY), startIdx))

        while (open.isNotEmpty()) {
            val packed = open.poll() ?: break
            val curIdx = (packed and 0xFFFFFFFFL).toInt()
            if (curIdx == goalIdx) break
            if (closed[curIdx]) continue
            closed[curIdx] = true

            val cx = curIdx % w
            val cy = curIdx / w

            for (d in 0..3) {
                val nx = cx + DIR_DX[d]
                val ny = cy + DIR_DY[d]
                if (!region.inBounds(nx, ny)) continue
                val nIdx = region.index(nx, ny)
                if (closed[nIdx]) continue

                val biome = region.biomeAt(nx, ny)
                if (!allowDeepSea && biome == TtrpgBiome.DEEP_OCEAN && region.roadAt(nx, ny) == 0) continue

                val stepCost = moveCostForTile(region, nx, ny, weather, outbreakTiles)
                val tentativeG = gScore[curIdx] + stepCost
                if (tentativeG < gScore[nIdx]) {
                    cameFrom[nIdx] = curIdx
                    gScore[nIdx] = tentativeG
                    open.add(packNode(tentativeG + heuristic(nx, ny, destX, destY), nIdx))
                }
            }
        }

        if (cameFrom[goalIdx] == -1) return null

        val reversed = ArrayList<TravelStep>()
        var cur = goalIdx
        while (cur != -1) {
            val x = cur % w
            val y = cur / w
            val cost = if (cur == startIdx) 0f else moveCostForTile(region, x, y, weather, outbreakTiles)
            reversed += TravelStep(x, y, cost)
            cur = cameFrom[cur]
        }
        val path = reversed.asReversed()
        val totalCost = gScore[goalIdx]
        val usesWater = path.any { region.biomeAt(it.x, it.y).isWater && region.roadAt(it.x, it.y) == 0 }
        val wildTiles = path.count {
            val b = region.biomeAt(it.x, it.y)
            b != TtrpgBiome.URBAN_METRO && b != TtrpgBiome.HARBOR_PIER && region.roadAt(it.x, it.y) == 0
        }
        val hazardCount = path.count {
            val b = region.biomeAt(it.x, it.y)
            b == TtrpgBiome.VICTORY_PASS || b == TtrpgBiome.VOLCANIC_CALDERA ||
                b == TtrpgBiome.DEEP_OCEAN || b == TtrpgBiome.SNOW_ALPINE || b == TtrpgBiome.MOUNTAIN_PEAK
        }
        val weatherMul = when (weather) {
            RegionWeather.STORM, RegionWeather.SNOW -> 1.25f
            RegionWeather.SAND -> 1.20f
            RegionWeather.RAIN, RegionWeather.MIST -> 1.10f
            else -> 1.0f
        }
        val adjustedCost = totalCost * weatherMul
        val days = ceil((adjustedCost / 4.0f) * 2f) / 2f
        val rations = ceil(days.toDouble()).toInt().coerceAtLeast(if (path.size > 1) 1 else 0)
        val encSum = path.drop(1).sumOf { encounterChancePct(region, it.x, it.y) }
        val expectedEnc = ((encSum / 100f) * (if (weather == RegionWeather.STORM) 1.2f else 1.0f)).toInt()
            .coerceAtLeast(if (wildTiles > 2) 1 else 0)
        val camps = ArrayList<Pair<Int, Int>>()
        var accCost = 0f
        for (step in path) {
            accCost += step.stepCost * weatherMul
            if (accCost >= 4.0f && (step.x != destX || step.y != destY)) {
                camps.add(step.x to step.y)
                accCost = 0f
            }
        }
        val danger = when {
            hazardCount >= 3 || (weather == RegionWeather.STORM && hazardCount >= 1) -> "Perilous"
            wildTiles >= 5 || hazardCount >= 1 || usesWater || weather == RegionWeather.STORM -> "Moderate"
            else -> "Safe"
        }

        return TravelPlan(
            startX = startX,
            startY = startY,
            destX = destX,
            destY = destY,
            path = path,
            totalMoveCost = adjustedCost,
            estimatedDays = days,
            dangerRating = danger,
            usesWater = usesWater,
            rationsRequired = rations,
            expectedEncounters = expectedEnc,
            campStops = camps
        )
    }

    /** Roads, bridges, and piers cut travel cost sharply; weather and outbreaks add detour hazard penalties. */
    fun moveCostForTile(
        region: TtrpgRegion,
        x: Int,
        y: Int,
        weather: RegionWeather = RegionWeather.CLEAR,
        outbreakTiles: Set<Long>? = null
    ): Float {
        val road = region.roadAt(x, y)
        var cost = when (road) {
            2 -> 0.70f // Bridge / ferry lane
            1 -> 0.60f // Paved Route
            else -> when (region.biomeAt(x, y)) {
                TtrpgBiome.URBAN_METRO, TtrpgBiome.HARBOR_PIER -> 0.55f
                TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.BEACH_COAST -> 1.15f
                TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.DESERT_DUNES,
                TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.TUNDRA, TtrpgBiome.ANCIENT_RUINS -> 1.85f
                TtrpgBiome.COASTAL_SEA, TtrpgBiome.FRESHWATER_LAKE -> 2.10f
                TtrpgBiome.JUNGLE, TtrpgBiome.SWAMP_MARSH, TtrpgBiome.VICTORY_PASS -> 2.50f
                TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.SNOW_ALPINE,
                TtrpgBiome.DEEP_OCEAN -> 3.60f
            }
        }
        if (road == 0) {
            val biome = region.biomeAt(x, y)
            when (weather) {
                RegionWeather.STORM -> when (biome) {
                    TtrpgBiome.DEEP_OCEAN, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.SNOW_ALPINE -> cost += 1.4f
                    TtrpgBiome.COASTAL_SEA, TtrpgBiome.HIGHLAND_HILLS -> cost += 0.6f
                    else -> {}
                }
                RegionWeather.SNOW -> when (biome) {
                    TtrpgBiome.SNOW_ALPINE, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.TUNDRA -> cost += 0.8f
                    else -> {}
                }
                RegionWeather.SAND -> when (biome) {
                    TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON -> cost += 0.8f
                    else -> {}
                }
                else -> {}
            }
        }
        if (outbreakTiles != null && packTileKey(x, y) in outbreakTiles) {
            cost += 1.8f
        }
        return cost
    }

    /** Probability (0..100) that stepping onto this tile triggers a random wild encounter. */
    fun encounterChancePct(region: TtrpgRegion, x: Int, y: Int): Int {
        val biome = region.biomeAt(x, y)
        if (biome == TtrpgBiome.URBAN_METRO || biome == TtrpgBiome.HARBOR_PIER) return 0
        if (region.roadAt(x, y) > 0) return 20
        return when (biome) {
            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.BEACH_COAST -> 32
            TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE, TtrpgBiome.SWAMP_MARSH -> 45
            TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.COASTAL_SEA -> 35
            TtrpgBiome.VICTORY_PASS, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.VOLCANIC_CALDERA -> 55
            else -> 40
        }
    }

    private fun heuristic(x1: Int, y1: Int, x2: Int, y2: Int): Float =
        (abs(x1 - x2) + abs(y1 - y2)) * 0.55f
}
