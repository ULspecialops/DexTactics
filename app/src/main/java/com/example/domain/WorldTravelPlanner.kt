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
    val usesWater: Boolean
) {
    val tileCount: Int get() = (path.size - 1).coerceAtLeast(0)
}

object WorldTravelPlanner {

    private val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    fun planRoute(
        region: TtrpgRegion,
        startX: Int,
        startY: Int,
        destX: Int,
        destY: Int,
        allowDeepSea: Boolean = true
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

        data class Node(val idx: Int, val f: Float)
        val open = PriorityQueue<Node>(11, compareBy { it.f })
        open.add(Node(startIdx, heuristic(startX, startY, destX, destY)))

        while (open.isNotEmpty()) {
            val current = open.poll() ?: break
            if (current.idx == goalIdx) break
            if (closed[current.idx]) continue
            closed[current.idx] = true

            val cx = current.idx % w
            val cy = current.idx / w

            for ((dx, dy) in dirs) {
                val nx = cx + dx
                val ny = cy + dy
                if (!region.inBounds(nx, ny)) continue
                val nIdx = region.index(nx, ny)
                if (closed[nIdx]) continue

                val biome = region.biomeAt(nx, ny)
                if (!allowDeepSea && biome == TtrpgBiome.DEEP_OCEAN && region.roadAt(nx, ny) == 0) continue

                val stepCost = moveCostForTile(region, nx, ny)
                val tentativeG = gScore[current.idx] + stepCost
                if (tentativeG < gScore[nIdx]) {
                    cameFrom[nIdx] = current.idx
                    gScore[nIdx] = tentativeG
                    open.add(Node(nIdx, tentativeG + heuristic(nx, ny, destX, destY)))
                }
            }
        }

        if (cameFrom[goalIdx] == -1) return null

        val reversed = ArrayList<TravelStep>()
        var cur = goalIdx
        while (cur != -1) {
            val x = cur % w
            val y = cur / w
            val cost = if (cur == startIdx) 0f else moveCostForTile(region, x, y)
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
        val days = ceil((totalCost / 4.0f) * 2f) / 2f
        val danger = when {
            hazardCount >= 3 -> "Perilous"
            wildTiles >= 5 || hazardCount >= 1 || usesWater -> "Moderate"
            else -> "Safe"
        }

        return TravelPlan(
            startX = startX,
            startY = startY,
            destX = destX,
            destY = destY,
            path = path,
            totalMoveCost = totalCost,
            estimatedDays = days,
            dangerRating = danger,
            usesWater = usesWater
        )
    }

    /** Roads, bridges, and piers cut travel cost sharply so A* naturally follows Pokémon Routes. */
    fun moveCostForTile(region: TtrpgRegion, x: Int, y: Int): Float {
        val road = region.roadAt(x, y)
        if (road == 2) return 0.70f // Bridge / ferry lane
        if (road == 1) return 0.60f // Paved Route
        val biome = region.biomeAt(x, y)
        return when (biome) {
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
