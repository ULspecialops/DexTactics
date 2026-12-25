package com.example.domain

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin (zero Android imports) Rugged Continent & Weighted Route Enhancer.
 *
 * Used strictly when generating NEW regions (existing saved regions remain untouched):
 * - Ridged multifractal mountain spines + continental shelf bathymetry
 * - Hydrological river carving with inland lake basin spillover toward the sea
 * - Foothill/coast biome blending for crisp natural transitions
 * - Weighted A* terrain-aware route carver that follows valleys & bridges narrow straits
 */
object RegionTerrainEnhancer {

    private val CARDINAL = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    /**
     * Shapes a base elevation field into a rugged continent with distinct mountain spines,
     * sharper fjords/bays, and clean coastal shelves while preserving overall landmass ratio.
     */
    fun applyRidgedSpinesAndShelves(
        elev: FloatArray,
        w: Int,
        h: Int,
        seaLevel: Float,
        seed: Long,
        ridgeNoise: (Float, Float, Long, Int) -> Float
    ) {
        val spineSeed = seed xor 0x3A8E2B91D4C60F17L
        val detailSeed = seed xor 0x61D94C05A72F83B1L
        val invWm = 1f / (w - 1).coerceAtLeast(1)
        val invHm = 1f / (h - 1).coerceAtLeast(1)

        // Two subtle directional tectonic spines give realistic continental mountain chains
        val angle = (((seed ushr 12) and 0xFFL).toFloat() / 255f) * 3.14159f
        val dirX = kotlin.math.cos(angle.toDouble()).toFloat()
        val dirY = kotlin.math.sin(angle.toDouble()).toFloat()

        for (y in 0 until h) {
            val ny = y * invHm
            for (x in 0 until w) {
                val nx = x * invWm
                val idx = y * w + x
                val base = elev[idx]
                if (base <= seaLevel - 0.04f) {
                    // Gently deepen open sea away from continental shelf
                    val shelf = ((base - (seaLevel - 0.14f)) / 0.10f).coerceIn(0f, 1f)
                    elev[idx] = (seaLevel - 0.14f + shelf * 0.10f).coerceIn(0f, 1f)
                    continue
                }
                val rx = nx * dirX - ny * dirY
                val ry = nx * dirY + ny * dirX
                val raw = ridgeNoise(rx * 2.8f + 3.1f, ry * 1.9f + 1.7f, spineSeed, 3)
                // Ridged multifractal fold: sharp mountain crests along mid-noise bands
                val folded = 1f - abs(raw * 2f - 1f)
                val ridge = folded * folded * folded
                val fine = (ridgeNoise(nx * 6.5f, ny * 6.5f, detailSeed, 2) - 0.5f) * 0.08f

                // Scale ridge strength upward inland so coastlines keep natural bays/beaches and plains stay lush
                val inland = ((base - seaLevel) / 0.28f).coerceIn(0f, 1f)
                val boosted = base + ridge * 0.14f * inland + fine * (0.35f + inland * 0.65f)
                elev[idx] = boosted.coerceIn(0f, 1f)
            }
        }
    }

    /**
     * Carves dramatic glacially incised coastal fjords and circular volcanic caldera rings
     * with raised crater rims so every region has memorable geographical silhouettes.
     */
    fun applyFjordsAndVolcanicChains(
        elev: FloatArray,
        w: Int,
        h: Int,
        seaLevel: Float,
        climate: RegionClimateBias,
        seed: Long,
        noise: (Float, Float, Long, Int) -> Float
    ) {
        val invWm = 1f / (w - 1).coerceAtLeast(1)
        val invHm = 1f / (h - 1).coerceAtLeast(1)
        var rng = BattleRngState(seed xor 0x51F7D3A9C28E40B1L)

        // 1. Coastal fjords (especially dramatic in Alpine & Archipelago regions)
        val fjordStrength = when (climate) {
            RegionClimateBias.ALPINE, RegionClimateBias.ARCHIPELAGO -> 0.16f
            RegionClimateBias.TEMPERATE -> 0.10f
            else -> 0.06f
        }
        val fjordSeed = seed xor 0x2B94A7C3D18E6F05L
        for (y in 2 until h - 2) {
            val ny = y * invHm
            for (x in 2 until w - 2) {
                val nx = x * invWm
                val idx = y * w + x
                val e = elev[idx]
                if (e in (seaLevel - 0.03f)..(seaLevel + 0.18f)) {
                    val band = noise(nx * 5.8f + 1.2f, ny * 2.9f + 0.7f, fjordSeed, 2)
                    val channel = 1f - abs(band * 2f - 1f)
                    if (channel > 0.78f) {
                        val carve = (channel - 0.78f) / 0.22f
                        elev[idx] = (e - carve * fjordStrength).coerceIn(0f, 1f)
                    }
                }
            }
        }

        // 2. Volcanic caldera chain (1–3 cratered peaks depending on climate & map size)
        val calderaCount = when {
            climate == RegionClimateBias.VOLCANIC -> if (w >= 90) 3 else 2
            climate == RegionClimateBias.ARCHIPELAGO || climate == RegionClimateBias.ALPINE -> 1
            w >= 110 -> 1
            else -> 0
        }
        if (calderaCount <= 0) return

        val placed = ArrayList<Pair<Int, Int>>(calderaCount)
        var tries = 0
        while (placed.size < calderaCount && tries < 60) {
            tries++
            val (rx, n1) = rng.nextInt((w - 14).coerceAtLeast(1))
            val (ry, n2) = rng.nextInt((h - 14).coerceAtLeast(1))
            rng = n2
            val cx = 7 + rx
            val cy = 7 + ry
            val base = elev[cy * w + cx]
            if (base < seaLevel + 0.12f) continue
            if (placed.any { hypot((it.first - cx).toDouble(), (it.second - cy).toDouble()) < min(w, h) * 0.25 }) continue
            placed.add(cx to cy)

            val rimRadius = (3.4f + (w / 42f)).coerceIn(3.4f, 6.2f)
            val radCeil = (rimRadius + 3.2f).toInt()
            for (dy in -radCeil..radCeil) {
                val py = cy + dy
                if (py !in 2 until h - 2) continue
                for (dx in -radCeil..radCeil) {
                    val px = cx + dx
                    if (px !in 2 until w - 2) continue
                    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    if (dist > rimRadius + 3.0f) continue
                    val idx = py * w + px
                    when {
                        dist < rimRadius * 0.56f -> {
                            // Deep sunken caldera bowl
                            val dip = 1f - (dist / (rimRadius * 0.56f))
                            elev[idx] = (elev[idx] - dip * 0.12f).coerceAtLeast(seaLevel + 0.04f)
                        }
                        dist <= rimRadius + 1.2f -> {
                            // Crisp volcanic crater rim ring
                            val rimDelta = 1f - abs(dist - rimRadius) / 1.5f
                            val boost = rimDelta.coerceIn(0f, 1f) * 0.26f
                            elev[idx] = (elev[idx] + boost).coerceIn(0f, 1f)
                        }
                        else -> {
                            // Sloping volcanic apron
                            val falloff = 1f - ((dist - (rimRadius + 1.2f)) / 1.8f).coerceIn(0f, 1f)
                            elev[idx] = (elev[idx] + falloff * 0.10f).coerceIn(0f, 1f)
                        }
                    }
                }
            }
        }
    }

    /**
     * Single-pass prevailing-wind rain-shadow simulation using primitive FloatArrays.
     * Windward slopes condense heavy moisture (jungles/forests/waterfalls) while leeward
     * sides drop into arid rain-shadow belts (badlands/dunes/steppes).
     */
    fun computeRainShadowMoisture(
        elevSmooth: FloatArray,
        w: Int,
        h: Int,
        seaLevel: Float,
        climate: RegionClimateBias,
        seed: Long,
        moistNoise: (Float, Float, Long, Int) -> Float
    ): FloatArray {
        val out = FloatArray(w * h)
        val moistSeed = seed xor 0x62B82175L
        val invWm = 1f / (w - 1).coerceAtLeast(1)
        val invHm = 1f / (h - 1).coerceAtLeast(1)
        val westToEast = ((seed ushr 5) and 1L) == 0L || climate == RegionClimateBias.TEMPERATE

        for (y in 0 until h) {
            val ny = y * invHm
            var windHumidity = (0.78f + climate.moistureShift * 0.35f).coerceIn(0.35f, 1.0f)
            var prevElev = seaLevel
            val startX = if (westToEast) 0 else w - 1
            val endX = if (westToEast) w else -1
            val stepX = if (westToEast) 1 else -1

            var x = startX
            while (x != endX) {
                val nx = x * invWm
                val idx = y * w + x
                val e = elevSmooth[idx]
                val climb = (e - prevElev).coerceAtLeast(0f)
                val drop = (prevElev - e).coerceAtLeast(0f)

                var orographicBoost = 0f
                when {
                    e <= seaLevel -> {
                        windHumidity = min(1.0f, windHumidity + 0.16f)
                    }
                    climb > 0.025f && e > seaLevel + 0.08f -> {
                        // Windward uplift: dump lush rain right here, drain remaining humidity
                        orographicBoost = (climb * 2.2f).coerceAtMost(0.28f)
                        windHumidity = max(0.14f, windHumidity - climb * 1.45f)
                    }
                    drop > 0.03f && e > seaLevel + 0.06f -> {
                        // Leeward rain shadow: dry descending air
                        windHumidity = max(0.12f, windHumidity - drop * 0.55f)
                    }
                    e > 0.68f -> {
                        windHumidity = max(0.16f, windHumidity - 0.14f)
                    }
                    else -> {
                        windHumidity = max(0.24f, windHumidity - 0.014f)
                    }
                }
                prevElev = e
                val mn = (moistNoise(nx * 3.4f, ny * 3.4f, moistSeed, 3) - 0.5f) * 0.22f
                out[idx] = (windHumidity * 0.68f + orographicBoost + 0.14f + climate.moistureShift * 0.44f + mn).coerceIn(0f, 1f)
                x += stepX
            }
        }
        return out
    }

    /**
     * Traces rivers downhill from high ridge sources. If a river reaches a local basin before
     * the sea, it fills a tiny freshwater tarn and spills toward the lowest neighboring rim.
     */
    fun traceHydrologyWithBasins(
        elevSmooth: FloatArray,
        elevBytes: ByteArray,
        biomes: ByteArray,
        rivers: ByteArray,
        w: Int,
        h: Int,
        seaLevel: Float,
        seed: Long
    ) {
        var rng = BattleRngState(seed xor 0x3C6EF372FE94F82AL)
        val candidates = ArrayList<Pair<Int, Int>>()
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val e = elevSmooth[y * w + x]
                if (e >= (seaLevel + 0.26f).coerceAtLeast(0.60f)) {
                    candidates += x to y
                }
            }
        }
        val targetRivers = (w / 11).coerceIn(4, 8)
        repeat(targetRivers) {
            if (candidates.isEmpty()) return@repeat
            val (pick, n1) = rng.nextInt(candidates.size)
            rng = n1
            var (cx, cy) = candidates[pick]
            candidates.removeAll { hypot((it.first - cx).toDouble(), (it.second - cy).toDouble()) < 7.0 }

            val visited = HashSet<Int>(w + h)
            var steps = 0
            while (steps < (w + h) * 2) {
                steps++
                val idx = cy * w + cx
                if (elevSmooth[idx] <= seaLevel) break
                visited += idx
                rivers[idx] = ((rivers[idx].toInt() and 0xFF) + 1).coerceAtMost(3).toByte()

                var bestX = -1
                var bestY = -1
                var bestE = elevSmooth[idx]
                for ((dx, dy) in CARDINAL) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                        val ni = ny * w + nx
                        if (ni !in visited && elevSmooth[ni] < bestE) {
                            bestE = elevSmooth[ni]
                            bestX = nx
                            bestY = ny
                        }
                    }
                }
                if (bestX < 0) {
                    // Local basin: carve a small scenic tarn and spill over the lowest unvisited neighbor
                    var spillX = -1
                    var spillY = -1
                    var spillE = Float.MAX_VALUE
                    for ((dx, dy) in CARDINAL) {
                        val nx = cx + dx
                        val ny = cy + dy
                        if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                            val ni = ny * w + nx
                            if (ni !in visited && elevSmooth[ni] < spillE) {
                                spillE = elevSmooth[ni]
                                spillX = nx
                                spillY = ny
                            }
                        }
                    }
                    if (spillX < 0 || spillE > elevSmooth[idx] + 0.08f) {
                        if (elevSmooth[idx] > seaLevel + 0.05f && rivers[idx] >= 2) {
                            biomes[idx] = TtrpgBiome.FRESHWATER_LAKE.id
                            elevBytes[idx] = ((seaLevel + 0.02f) * 100f).toInt().toByte()
                        }
                        break
                    }
                    elevSmooth[spillY * w + spillX] = min(elevSmooth[spillY * w + spillX], elevSmooth[idx])
                    cx = spillX
                    cy = spillY
                } else {
                    cx = bestX
                    cy = bestY
                }
            }
        }
    }

    /**
     * Smooths biome transitions along mountains and beaches so rugged peaks step naturally
     * down through Highland Hills rather than jumping abruptly from Glacier/Peak to Meadow.
     */
    fun blendFoothillsAndCoasts(biomes: ByteArray, elevSmooth: FloatArray, w: Int, h: Int, seaLevel: Float) {
        val snapshot = biomes.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val b = TtrpgBiome.fromId(snapshot[idx])
                if (b.isWater || b == TtrpgBiome.URBAN_METRO || b == TtrpgBiome.HARBOR_PIER) continue

                if (b == TtrpgBiome.GRASSLAND || b == TtrpgBiome.MEADOW_FLOWER || b == TtrpgBiome.TEMPERATE_FOREST) {
                    var nearHighPeak = false
                    var nearDeepSea = false
                    for ((dx, dy) in CARDINAL) {
                        val nb = TtrpgBiome.fromId(snapshot[(y + dy) * w + (x + dx)])
                        if (nb == TtrpgBiome.MOUNTAIN_PEAK || nb == TtrpgBiome.SNOW_ALPINE) nearHighPeak = true
                        if (nb == TtrpgBiome.DEEP_OCEAN) nearDeepSea = true
                    }
                    if (nearHighPeak && elevSmooth[idx] >= seaLevel + 0.16f) {
                        biomes[idx] = TtrpgBiome.HIGHLAND_HILLS.id
                    } else if (nearDeepSea && elevSmooth[idx] <= seaLevel + 0.08f) {
                        biomes[idx] = TtrpgBiome.BEACH_COAST.id
                    }
                }
            }
        }
    }

    /**
     * Weighted A* terrain-aware route carver. Respects elevation climb, prefers existing roads
     * and valleys, avoids deep oceans/cliffs unless a short bridge/strait crossing is cheaper,
     * and smoothly paints coastal bridges (`roads = 2`) where roads cross water.
     */
    fun carveWeightedRoute(
        roads: ByteArray,
        biomes: ByteArray,
        elevBytes: ByteArray,
        w: Int,
        h: Int,
        sx: Int,
        sy: Int,
        tx: Int,
        ty: Int,
        paintVictoryStone: Boolean,
        rivers: ByteArray? = null
    ): List<Pair<Int, Int>> {
        val total = w * h
        val start = sy * w + sx
        val goal = ty * w + tx
        if (start !in 0 until total || goal !in 0 until total) return emptyList()
        if (start == goal) return listOf(sx to sy)

        val gScore = FloatArray(total) { Float.POSITIVE_INFINITY }
        val cameFrom = IntArray(total) { -1 }
        val closed = BooleanArray(total)
        val open = PriorityQueue<Long>(11, compareBy { it ushr 32 }) // packed (quantizedF shl 32) or idx

        fun pack(f: Float, idx: Int): Long {
            val q = (f * 16f).toInt().coerceIn(0, 0x7FFFFFFF).toLong()
            return (q shl 32) or (idx.toLong() and 0xFFFFFFFFL)
        }

        gScore[start] = 0f
        open.add(pack(hypot((tx - sx).toDouble(), (ty - sy).toDouble()).toFloat(), start))

        var found = false
        var expanded = 0
        val maxExpand = (w * h).coerceAtMost(14000)
        while (open.isNotEmpty() && expanded < maxExpand) {
            val entry = open.poll() ?: break
            val cur = (entry and 0xFFFFFFFFL).toInt()
            if (closed[cur]) continue
            closed[cur] = true
            expanded++
            if (cur == goal) {
                found = true
                break
            }
            val cx = cur % w
            val cy = cur / w
            val curElev = elevBytes[cur].toInt() and 0xFF
            for ((dx, dy) in CARDINAL) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx !in 0 until w || ny !in 0 until h) continue
                val nIdx = ny * w + nx
                if (closed[nIdx]) continue

                val nb = TtrpgBiome.fromId(biomes[nIdx])
                val climb = abs((elevBytes[nIdx].toInt() and 0xFF) - curElev) * 0.045f
                val stepCost = when {
                    roads[nIdx] > 0 -> 0.52f
                    nb == TtrpgBiome.DEEP_OCEAN -> 5.8f
                    nb == TtrpgBiome.COASTAL_SEA || nb == TtrpgBiome.FRESHWATER_LAKE -> 2.7f
                    nb == TtrpgBiome.MOUNTAIN_PEAK || nb == TtrpgBiome.VOLCANIC_CALDERA -> 3.1f + climb
                    nb == TtrpgBiome.SNOW_ALPINE -> 2.4f + climb
                    else -> 1.0f + nb.moveCost * 0.22f + climb
                }
                val tentativeG = gScore[cur] + stepCost
                if (tentativeG < gScore[nIdx]) {
                    cameFrom[nIdx] = cur
                    gScore[nIdx] = tentativeG
                    val hDist = hypot((tx - nx).toDouble(), (ty - ny).toDouble()).toFloat() * 0.95f
                    open.add(pack(tentativeG + hDist, nIdx))
                }
            }
        }

        if (!found) return emptyList()

        val reversed = ArrayList<Pair<Int, Int>>()
        var node = goal
        while (node != -1) {
            val px = node % w
            val py = node / w
            reversed += px to py
            if (node == start) break
            node = cameFrom[node]
        }
        val path = reversed.asReversed()
        for (i in path.indices) {
            val (px, py) = path[i]
            val idx = py * w + px
            val b = TtrpgBiome.fromId(biomes[idx])
            val overRiver = rivers != null && idx < rivers.size && (rivers[idx].toInt() and 0xFF) > 0
            roads[idx] = if (b.isWater || overRiver) 2 else 1
            if (paintVictoryStone && !b.isWater && i > 1) {
                biomes[idx] = TtrpgBiome.VICTORY_PASS.id
            }
        }
        return path
    }
}
