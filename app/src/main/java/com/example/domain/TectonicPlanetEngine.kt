package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin (zero Android imports) Spherical Tectonic Geology & Orographic Climate Engine.
 *
 * Computes:
 * - Spherical Fibonacci Voronoi tectonic plates (oceanic vs continental crust + drift vectors)
 * - Convergent mountain-belt uplift, divergent mid-ocean rifts, transform shear ridges
 * - Prevailing-wind orographic rain-shadow moisture field (trades, westerlies, polar easterlies)
 * - Deterministic runoff/drainage potential for rivers and inland lakes
 *
 * Cached in a single slot keyed by (worldSeed, plateCount, w, h) to stay memory-light offline.
 */
enum class PlateBoundaryKind {
    INTERIOR,
    CONVERGENT,
    DIVERGENT,
    TRANSFORM
}

data class TectonicPlate(
    val id: Int,
    val centerX: Float,
    val centerY: Float,
    val centerZ: Float,
    val isContinental: Boolean,
    val driftX: Float,
    val driftY: Float,
    val driftZ: Float,
    val baseElevOffset: Float,
    val colorRgb: Int
)

class TectonicField(
    val seed: Long,
    val width: Int,
    val height: Int,
    val plates: List<TectonicPlate>,
    val plateIdGrid: ByteArray,
    val boundaryKindGrid: ByteArray,
    val boundaryIntensity: FloatArray,
    val tectonicUplift: FloatArray,
    val rainShadowFactor: FloatArray,
    val riverFlux: FloatArray,
    val windU: FloatArray,
    val windV: FloatArray
) {
    fun plateAt(ax: Int, ay: Int): TectonicPlate {
        val wx = ((ax % width) + width) % width
        val wy = ay.coerceIn(0, height - 1)
        val pid = plateIdGrid[wy * width + wx].toInt() and 0xFF
        return plates.getOrElse(pid) { plates.first() }
    }

    fun boundaryAt(ax: Int, ay: Int): PlateBoundaryKind {
        val wx = ((ax % width) + width) % width
        val wy = ay.coerceIn(0, height - 1)
        val ord = boundaryKindGrid[wy * width + wx].toInt() and 0xFF
        return PlateBoundaryKind.entries.getOrElse(ord) { PlateBoundaryKind.INTERIOR }
    }
}

object TectonicPlanetEngine {
    const val DEFAULT_W = 128
    const val DEFAULT_H = 64

    @Volatile private var cachedEntry: Pair<String, TectonicField>? = null

    fun trimCache() {
        cachedEntry = null
    }

    private fun hash(n: Int): Int {
        var x = n * 374761393 + 668265263
        x = (x xor (x ushr 13)) * 1274126177
        return x xor (x ushr 16)
    }

    private fun rand01(seed: Int): Float = (hash(seed) and 0x00FFFFFF) / 16777216f

    private val PLATE_COLORS = intArrayOf(
        0x3D6D9B, 0xC85A4A, 0x5B8C5A, 0xD2A04A, 0x7A5B9A, 0x3E8E8A,
        0xA65C7A, 0x6B7D4F, 0x4A78B5, 0xC2783C, 0x4D8B6F, 0x8F5E56,
        0x5973A3, 0xB8914E, 0x628E4F, 0x9C4E68, 0x487A88, 0x8A7856
    )

    fun getOrBuild(
        seed: Long,
        plateCount: Int = 14,
        width: Int = DEFAULT_W,
        height: Int = DEFAULT_H
    ): TectonicField {
        val clampedPlates = plateCount.coerceIn(10, 18)
        val key = "${seed}_${clampedPlates}_${width}x${height}"
        cachedEntry?.let { (k, field) -> if (k == key) return field }
        val built = build(seed, clampedPlates, width, height)
        cachedEntry = key to built
        return built
    }

    fun build(
        seed: Long,
        plateCount: Int = 14,
        width: Int = DEFAULT_W,
        height: Int = DEFAULT_H
    ): TectonicField {
        val sInt = (seed xor (seed ushr 32)).toInt()
        val count = plateCount.coerceIn(10, 18)
        val goldenAngle = PI.toFloat() * (3f - sqrt(5f))

        val plates = ArrayList<TectonicPlate>(count)
        for (i in 0 until count) {
            val yBase = 1f - ((i + 0.5f) / count) * 2f
            val yJitter = (rand01(sInt + i * 31) - 0.5f) * 0.16f
            val cy = (yBase + yJitter).coerceIn(-0.92f, 0.92f)
            val rad = sqrt((1f - cy * cy).coerceAtLeast(0.01f))
            val theta = goldenAngle * i + rand01(sInt + i * 57 + 7) * 0.7f
            val cx = cos(theta) * rad
            val cz = sin(theta) * rad

            // Deterministic tangent drift vector orthogonal to (cx, cy, cz)
            val rawX = rand01(sInt + i * 97 + 13) - 0.5f
            val rawY = rand01(sInt + i * 101 + 17) - 0.5f
            val rawZ = rand01(sInt + i * 109 + 23) - 0.5f
            val dot = rawX * cx + rawY * cy + rawZ * cz
            var dx = rawX - cx * dot
            var dy = rawY - cy * dot
            var dz = rawZ - cz * dot
            val dLen = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
            val speed = 0.55f + rand01(sInt + i * 131 + 29) * 0.85f
            dx = (dx / dLen) * speed
            dy = (dy / dLen) * speed
            dz = (dz / dLen) * speed

            val isContinental = rand01(sInt + i * 149 + 3) > 0.44f
            plates.add(
                TectonicPlate(
                    id = i,
                    centerX = cx,
                    centerY = cy,
                    centerZ = cz,
                    isContinental = isContinental,
                    driftX = dx,
                    driftY = dy,
                    driftZ = dz,
                    baseElevOffset = if (isContinental) 0.10f else -0.09f,
                    colorRgb = PLATE_COLORS[i % PLATE_COLORS.size]
                )
            )
        }

        val total = width * height
        val plateIdGrid = ByteArray(total)
        val boundaryKindGrid = ByteArray(total)
        val boundaryIntensity = FloatArray(total)
        val tectonicUplift = FloatArray(total)
        val rainShadowFactor = FloatArray(total)
        val riverFlux = FloatArray(total)
        val windU = FloatArray(total)
        val windV = FloatArray(total)

        // 1. Voronoi assignment on the unit sphere with small angular domain warp
        for (py in 0 until height) {
            val v = (py + 0.5f) / height
            val lat = (0.5f - v) * PI.toFloat()
            val cosLat = cos(lat)
            val sinLat = sin(lat)
            val absLatDeg = abs(lat * 180f / PI.toFloat())
            val row = py * width

            // Prevailing planetary wind band (Trades, Westerlies, Polar Easterlies)
            val (bandU, bandV) = prevailingWindVector(lat, absLatDeg)

            for (px in 0 until width) {
                val u = (px + 0.5f) / width
                val lon = (u - 0.5f) * (2f * PI.toFloat())
                val sx = cosLat * sin(lon)
                val sy = sinLat
                val sz = cosLat * cos(lon)

                // Slight harmonic domain warp scaled by cosLat to vanish smoothly at the poles
                val warp = ((sin(lon * 5f + lat * 3f + (sInt and 15)) * 0.045f) +
                    (cos(lon * 9f - lat * 7f + ((sInt ushr 4) and 15)) * 0.022f)) * cosLat

                var best1 = -1
                var best2 = -1
                var maxDot1 = -2f
                var maxDot2 = -2f
                for (i in 0 until count) {
                    val pl = plates[i]
                    val pJitter = sin(lon * 3f + i * 1.9f) * warp
                    val d = sx * pl.centerX + sy * pl.centerY + sz * pl.centerZ + pJitter
                    if (d > maxDot1) {
                        maxDot2 = maxDot1
                        best2 = best1
                        maxDot1 = d
                        best1 = i
                    } else if (d > maxDot2) {
                        maxDot2 = d
                        best2 = i
                    }
                }

                val idx = row + px
                plateIdGrid[idx] = best1.toByte()
                windU[idx] = bandU
                windV[idx] = bandV

                val pA = plates[best1]
                val pB = plates[if (best2 >= 0) best2 else best1]
                val angDiff = (acos(maxDot1.coerceIn(-1f, 1f)) - acos(maxDot2.coerceIn(-1f, 1f))).let { abs(it) }
                val edgeProx = (1f - (angDiff / 0.16f)).coerceIn(0f, 1f)

                if (edgeProx > 0.05f && best1 != best2) {
                    // Relative velocity projected across boundary normal (pB - pA)
                    var nx = pB.centerX - pA.centerX
                    var ny = pB.centerY - pA.centerY
                    var nz = pB.centerZ - pA.centerZ
                    val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                    nx /= nLen; ny /= nLen; nz /= nLen

                    val relX = pA.driftX - pB.driftX
                    val relY = pA.driftY - pB.driftY
                    val relZ = pA.driftZ - pB.driftZ
                    val converge = relX * nx + relY * ny + relZ * nz

                    val kind = when {
                        converge > 0.22f -> PlateBoundaryKind.CONVERGENT
                        converge < -0.22f -> PlateBoundaryKind.DIVERGENT
                        else -> PlateBoundaryKind.TRANSFORM
                    }
                    boundaryKindGrid[idx] = kind.ordinal.toByte()
                    boundaryIntensity[idx] = edgeProx

                    val uplift = when (kind) {
                        PlateBoundaryKind.CONVERGENT -> {
                            val bothCont = pA.isContinental && pB.isContinental
                            val boost = if (bothCont) 0.26f else 0.17f
                            pA.baseElevOffset * 0.35f + edgeProx * boost
                        }
                        PlateBoundaryKind.DIVERGENT -> {
                            val trench = if (pA.isContinental || pB.isContinental) -0.10f else -0.04f
                            pA.baseElevOffset * 0.35f + edgeProx * trench
                        }
                        PlateBoundaryKind.TRANSFORM -> {
                            pA.baseElevOffset * 0.35f + edgeProx * 0.06f
                        }
                        PlateBoundaryKind.INTERIOR -> pA.baseElevOffset * 0.35f
                    }
                    tectonicUplift[idx] = uplift.coerceIn(-0.22f, 0.32f)
                } else {
                    boundaryKindGrid[idx] = PlateBoundaryKind.INTERIOR.ordinal.toByte()
                    boundaryIntensity[idx] = 0f
                    tectonicUplift[idx] = pA.baseElevOffset * 0.35f
                }
            }
        }

        // 2. Prevailing-wind orographic rain-shadow march along each latitude band
        for (py in 0 until height) {
            val row = py * width
            val marchDir = if (windU[row] >= 0f) 1 else -1
            var carryMoisture = 0.62f
            // Two passes to cleanly wrap across the antimeridian seam
            for (pass in 0 until 2) {
                for (step in 0 until width) {
                    val px = if (marchDir > 0) step else (width - 1 - step)
                    val idx = row + px
                    val uplift = tectonicUplift[idx]
                    val ridge = max(0f, uplift)
                    if (ridge > 0.10f) {
                        // Windward uplift precipitates rain; leeward air dries into a rain shadow
                        val precip = min(0.45f, ridge * 1.45f)
                        if (pass == 1) {
                            rainShadowFactor[idx] = (carryMoisture + precip * 0.55f).coerceIn(0.10f, 1.35f)
                        }
                        carryMoisture = (carryMoisture - precip * 1.35f).coerceAtLeast(0.14f)
                    } else {
                        // Ocean/lowland recharges atmospheric humidity
                        val recharge = if (uplift < 0f) 0.065f else 0.018f
                        carryMoisture = (carryMoisture + recharge).coerceAtMost(1.0f)
                        if (pass == 1) {
                            rainShadowFactor[idx] = carryMoisture.coerceIn(0.15f, 1.25f)
                        }
                    }
                }
            }
        }

        // 3. Fast single-pass river flux potential (higher on wet mountain flanks, draining downhill)
        val sortedIdx = (0 until total).sortedByDescending { tectonicUplift[it] }
        for (i in 0 until total) {
            riverFlux[i] = max(0.02f, rainShadowFactor[i] * 0.12f)
        }
        for (idx in sortedIdx) {
            val py = idx / width
            val px = idx % width
            val curH = tectonicUplift[idx]
            var bestTarget = -1
            var lowest = curH
            for (dy in -1..1) {
                val ny = py + dy
                if (ny !in 0 until height) continue
                for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val nx = ((px + dx) % width + width) % width
                    val nIdx = ny * width + nx
                    if (tectonicUplift[nIdx] < lowest) {
                        lowest = tectonicUplift[nIdx]
                        bestTarget = nIdx
                    }
                }
            }
            if (bestTarget >= 0) {
                riverFlux[bestTarget] = (riverFlux[bestTarget] + riverFlux[idx] * 0.85f).coerceAtMost(12f)
            }
        }
        // Normalize riverFlux to [0, 1]
        for (i in 0 until total) {
            riverFlux[i] = (sqrt(riverFlux[i]) / sqrt(12f)).coerceIn(0f, 1f)
        }

        return TectonicField(
            seed = seed,
            width = width,
            height = height,
            plates = plates,
            plateIdGrid = plateIdGrid,
            boundaryKindGrid = boundaryKindGrid,
            boundaryIntensity = boundaryIntensity,
            tectonicUplift = tectonicUplift,
            rainShadowFactor = rainShadowFactor,
            riverFlux = riverFlux,
            windU = windU,
            windV = windV
        )
    }

    /** Returns normalized prevailing surface wind vector (u = east, v = north) for a latitude. */
    fun prevailingWindVector(latRad: Float, absLatDeg: Float = abs(latRad * 180f / PI.toFloat())): Pair<Float, Float> {
        val northSign = if (latRad >= 0f) 1f else -1f
        return when {
            absLatDeg < 30f -> Pair(-0.85f, -0.35f * northSign) // Trade winds
            absLatDeg < 60f -> Pair(0.90f, 0.30f * northSign)   // Westerlies
            else -> Pair(-0.65f, -0.25f * northSign)            // Polar easterlies
        }
    }
}
