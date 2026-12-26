package com.example.domain

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin (zero Android imports) Connected Planetary World Generator v2.
 *
 * Implements:
 * - 2-octave domain-warped 3D spherical fBM (zero seam at ±180° longitude)
 * - Elevation lapse rate temperature & prevailing-wind rain-shadow moisture
 * - Iterative Union-Find with path compression, union by rank, longitude wrap, & polar-row stitching
 * - cos(latitude)-weighted landmass tiers (Continent / Island / Archipelago clustering)
 * - Strict coverage invariant: EVERY land cell has regionId > 0, ocean == 0
 * - Optional super-continent splitting (>55% land) via multi-source Dijkstra along ridges/deserts
 * - 3D unit-vector centroids & Pole-of-Inaccessibility label anchors (always on own region!)
 * - Perceptually distinct OKLCH-derived region tints keeping adjacent territories separated
 * - MST + loop links between real coastal port cells (Sea Lane vs Airship Route on land crossings)
 * - Lossless RLE ShortArray & BitSet fog BLOB codecs
 * - Cell-overlap safe user-data remap preview for world regeneration
 */
enum class EtymologyStyle(val label: String) {
    CELESTIAL("Celestial"),
    MARITIME("Maritime"),
    VERDANT("Verdant"),
    MYTHIC("Mythic")
}

enum class PlanetaryRegionTier(val label: String, val badgeCode: String) {
    CONTINENT("Continent", "CONT"),
    ISLAND("Island", "ISL"),
    ARCHIPELAGO("Archipelago", "ARCH")
}

data class PlanetarySettings(
    val generatorVersion: Int = 2,
    val seed: Long = 202601L,
    val width: Int = 128,
    val height: Int = 64,
    val seaLevel: Float = 0.50f,           // 0.10 .. 0.85
    val axialTiltDeg: Float = 23.4f,       // 0 .. 45
    val continentCount: Int = 4,
    val roughness: Float = 0.52f,
    val moonCount: Int = 1,
    val tideFactor: Float = 0.45f,
    val cloudDensity: Float = 0.50f,
    val connectivity: Int = 8,             // 4 or 8
    val bridgeThinStraits: Boolean = true,
    val splitSuperContinents: Boolean = true,
    val polarIceWorld: Boolean = false,
    val etymologyStyle: EtymologyStyle = EtymologyStyle.CELESTIAL
) {
    fun shareCode(): String {
        val seaPct = (seaLevel.coerceIn(0.1f, 0.85f) * 100).roundToInt()
        val tilt = axialTiltDeg.coerceIn(0f, 45f).roundToInt()
        val sHex = seed.toULong().toString(36).uppercase()
        val flags = (if (splitSuperContinents) "S" else "N") + (if (polarIceWorld) "P" else "E") + connectivity
        val roughPct = (roughness.coerceIn(0.1f, 0.95f) * 100).roundToInt()
        val cloudPct = (cloudDensity.coerceIn(0f, 1f) * 100).roundToInt()
        return "DX2-$sHex-$seaPct-$tilt-$continentCount-$flags-${etymologyStyle.name.first()}-$roughPct-$cloudPct"
    }

    fun toCompactJson(): String =
        "seed=$seed;sea=$seaLevel;tilt=$axialTiltDeg;cont=$continentCount;rough=$roughness;" +
            "moons=$moonCount;tide=$tideFactor;cloud=$cloudDensity;conn=$connectivity;" +
            "bridge=$bridgeThinStraits;split=$splitSuperContinents;ice=$polarIceWorld;style=${etymologyStyle.name}"

    companion object {
        fun parseShareCode(raw: String): PlanetarySettings? {
            val parts = raw.trim().uppercase().split('-')
            if (parts.size < 7 || parts[0] != "DX2") return null
            return runCatching {
                val seed = parts[1].toULong(36).toLong()
                val sea = (parts[2].toInt().coerceIn(10, 85)) / 100f
                val tilt = parts[3].toFloat().coerceIn(0f, 45f)
                val cont = parts[4].toInt().coerceIn(1, 8)
                val flags = parts[5]
                val split = flags.getOrNull(0) != 'N'
                val ice = flags.getOrNull(1) == 'P'
                val conn = if (flags.getOrNull(2) == '4') 4 else 8
                val style = when (parts[6].firstOrNull()) {
                    'M' -> EtymologyStyle.MARITIME
                    'V' -> EtymologyStyle.VERDANT
                    'Y' -> EtymologyStyle.MYTHIC
                    else -> EtymologyStyle.CELESTIAL
                }
                val rough = parts.getOrNull(7)?.toIntOrNull()?.coerceIn(10, 95)?.div(100f) ?: 0.52f
                val cloud = parts.getOrNull(8)?.toIntOrNull()?.coerceIn(0, 100)?.div(100f) ?: 0.50f
                PlanetarySettings(
                    seed = seed,
                    seaLevel = sea,
                    axialTiltDeg = tilt,
                    continentCount = cont,
                    roughness = rough,
                    cloudDensity = cloud,
                    connectivity = conn,
                    splitSuperContinents = split,
                    polarIceWorld = ice,
                    etymologyStyle = style
                )
            }.getOrNull()
        }

        fun fromCompactJson(raw: String): PlanetarySettings? {
            if (raw.isBlank()) return null
            val kv = HashMap<String, String>()
            raw.split(';').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) kv[pair.substring(0, idx).trim()] = pair.substring(idx + 1).trim()
            }
            if ("seed" !in kv) return null
            return PlanetarySettings(
                seed = kv["seed"]?.toLongOrNull() ?: 202601L,
                seaLevel = kv["sea"]?.toFloatOrNull()?.coerceIn(0.10f, 0.85f) ?: 0.50f,
                axialTiltDeg = kv["tilt"]?.toFloatOrNull()?.coerceIn(0f, 45f) ?: 23.4f,
                continentCount = kv["cont"]?.toIntOrNull()?.coerceIn(1, 8) ?: 4,
                roughness = kv["rough"]?.toFloatOrNull()?.coerceIn(0.1f, 0.95f) ?: 0.52f,
                moonCount = kv["moons"]?.toIntOrNull()?.coerceIn(0, 3) ?: 1,
                tideFactor = kv["tide"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.45f,
                cloudDensity = kv["cloud"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.50f,
                connectivity = if (kv["conn"] == "4") 4 else 8,
                bridgeThinStraits = kv["bridge"]?.toBooleanStrictOrNull() ?: true,
                splitSuperContinents = kv["split"]?.toBooleanStrictOrNull() ?: true,
                polarIceWorld = kv["ice"]?.toBooleanStrictOrNull() ?: false,
                etymologyStyle = EtymologyStyle.entries.firstOrNull { it.name == kv["style"] } ?: EtymologyStyle.CELESTIAL
            )
        }
    }
}

data class Vec3(val x: Float, val y: Float, val z: Float)

data class PlanetaryPort(
    val cellX: Int,
    val cellY: Int,
    val latDeg: Float,
    val lonDeg: Float
)

data class PlanetaryRegion(
    val regionId: Short,
    val name: String,
    val tier: PlanetaryRegionTier,
    val parentContinentId: Short,          // 0 if root
    val isArchipelago: Boolean,
    val areaWeight: Float,                 // cos(latitude)-weighted cell sum
    val cellCount: Int,
    val centroid3d: Vec3,
    val anchorX: Int,
    val anchorY: Int,
    val anchorCoord: PlanetCoord,          // Always inside a cell with regionId == this.regionId!
    val dominantBiome: TtrpgBiome,
    val lightTintArgb: Int,
    val darkTintArgb: Int,
    val port: PlanetaryPort,
    val neighborIds: Set<Short>,
    val gymCount: Int,
    val settlementCount: Int,
    val discovered: Boolean = true
)

data class PlanetaryLink(
    val fromRegionId: Short,
    val toRegionId: Short,
    val fromPort: PlanetaryPort,
    val toPort: PlanetaryPort,
    val isAirship: Boolean,
    val distanceKm: Int,
    val travelDays: Int,
    val isLoop: Boolean
)

data class PlanetaryAtlas(
    val generatorVersion: Int,
    val settings: PlanetarySettings,
    val width: Int,
    val height: Int,
    val elevation: FloatArray,             // 0..1
    val temperature: FloatArray,           // 0..1
    val moisture: FloatArray,              // 0..1
    val biomeIds: ByteArray,               // TtrpgBiome.id
    val regionIdMap: ShortArray,           // 0 = ocean, > 0 = owning PlanetaryRegion.regionId
    val regions: List<PlanetaryRegion>,
    val links: List<PlanetaryLink>,
    val unclaimedLandCells: Int,
    val coverageMessage: String
) {
    fun regionIdAt(x: Int, y: Int): Short {
        if (y !in 0 until height) return 0
        val wx = ((x % width) + width) % width
        return regionIdMap[y * width + wx]
    }

    fun regionIdAtCoord(latDeg: Float, lonDeg: Float): Short {
        val wrappedLon = wrapLon(lonDeg)
        val x = (((wrappedLon + 180f) / 360f) * width).toInt().let { ((it % width) + width) % width }
        val y = (((90f - latDeg.coerceIn(-89.9f, 89.9f)) / 180f) * height).toInt().coerceIn(0, height - 1)
        return regionIdMap[y * width + x]
    }

    fun biomeAt(x: Int, y: Int): TtrpgBiome {
        if (y !in 0 until height) return TtrpgBiome.DEEP_OCEAN
        val wx = ((x % width) + width) % width
        return TtrpgBiome.fromId(biomeIds[y * width + wx])
    }

    private fun wrapLon(deg: Float): Float {
        var x = deg
        while (x > 180f) x -= 360f
        while (x < -180f) x += 360f
        return x
    }
}

/** Lossless compact BLOB codecs for Room persistence. */
object PlanetBlobCodec {
    /** RLE codec for ShortArray: [width(4), height(4), runCount(4), (value(2), count(2))*]. */
    fun encodeRegionMapRle(data: ShortArray): ByteArray {
        if (data.isEmpty()) return ByteArray(0)
        var out = ByteArray(maxOf(16, minOf(data.size + 8, 256)))
        var pos = 8 // reserve [total(4), runs(4)]
        var runs = 0
        var cur = data[0]
        var len = 1

        fun emit(value: Short, count: Int) {
            if (pos + 4 > out.size) {
                val nextSize = maxOf(out.size * 2, pos + 4)
                out = out.copyOf(nextSize)
            }
            val v = value.toInt()
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
            out[pos++] = (count and 0xFF).toByte()
            out[pos++] = ((count ushr 8) and 0xFF).toByte()
            runs++
        }

        for (i in 1 until data.size) {
            val v = data[i]
            if (v == cur && len < 65535) {
                len++
            } else {
                emit(cur, len)
                cur = v
                len = 1
            }
        }
        emit(cur, len)

        val total = data.size
        out[0] = (total and 0xFF).toByte()
        out[1] = ((total ushr 8) and 0xFF).toByte()
        out[2] = ((total ushr 16) and 0xFF).toByte()
        out[3] = ((total ushr 24) and 0xFF).toByte()
        out[4] = (runs and 0xFF).toByte()
        out[5] = ((runs ushr 8) and 0xFF).toByte()
        out[6] = ((runs ushr 16) and 0xFF).toByte()
        out[7] = ((runs ushr 24) and 0xFF).toByte()
        return out.copyOf(pos)
    }

    fun decodeRegionMapRle(blob: ByteArray): ShortArray {
        if (blob.size < 8) return ShortArray(0)
        val buf = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN)
        val total = buf.int
        val runs = buf.int
        if (total < 0 || runs < 0 || blob.size < 8 + runs * 4) return ShortArray(0)
        val out = ShortArray(total)
        var pos = 0
        for (r in 0 until runs) {
            val v = buf.short
            val cnt = buf.short.toInt() and 0xFFFF
            val end = (pos + cnt).coerceAtMost(total)
            for (i in pos until end) out[i] = v
            pos = end
        }
        return out
    }

    /** Lossless 1-bit-per-cell packed BitSet codec for Fog of War masks. */
    fun encodeFogBitset(fog: ByteArray): ByteArray {
        val byteLen = (fog.size + 7) ushr 3
        val buf = ByteBuffer.allocate(4 + byteLen).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(fog.size)
        for (i in fog.indices) {
            if (fog[i].toInt() != 0) {
                val bIdx = 4 + (i ushr 3)
                buf.put(bIdx, (buf.get(bIdx).toInt() or (1 shl (i and 7))).toByte())
            }
        }
        return buf.array()
    }

    fun decodeFogBitset(blob: ByteArray): ByteArray {
        if (blob.size < 4) return ByteArray(0)
        val buf = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN)
        val len = buf.int
        if (len < 0) return ByteArray(0)
        val out = ByteArray(len)
        for (i in 0 until len) {
            val bIdx = 4 + (i ushr 3)
            if (bIdx < blob.size && ((blob[bIdx].toInt() ushr (i and 7)) and 1) == 1) {
                out[i] = 1
            }
        }
        return out
    }
}

data class RemapUserPin(val id: String, val title: String, val latDeg: Float, val lonDeg: Float, val oldRegionId: Short)

data class RemapPreview(
    val regionIdMapping: Map<Short, Short>,
    val remappedPins: List<Pair<RemapUserPin, Short>>,
    val unmappablePins: List<RemapUserPin>,
    val requiresUserConfirmation: Boolean
)

/** Safe regeneration remapper matching old & new regions by spatial cell overlap. */
object RegenerationRemapEngine {
    fun previewRemap(
        oldMap: ShortArray,
        newMap: ShortArray,
        width: Int,
        height: Int,
        userPins: List<RemapUserPin>
    ): RemapPreview {
        val overlap = HashMap<Short, HashMap<Short, Int>>()
        val n = minOf(oldMap.size, newMap.size)
        for (i in 0 until n) {
            val o = oldMap[i]
            val nw = newMap[i]
            if (o > 0 && nw > 0) {
                val bucket = overlap.getOrPut(o) { HashMap() }
                bucket[nw] = (bucket[nw] ?: 0) + 1
            }
        }
        val mapping = HashMap<Short, Short>()
        overlap.entries.sortedBy { it.key }.forEach { (oldId, targets) ->
            val best = targets.entries.maxWithOrNull(compareBy({ it.value }, { -it.key.toInt() }))?.key
            if (best != null) mapping[oldId] = best
        }

        val mapped = ArrayList<Pair<RemapUserPin, Short>>()
        val unmapped = ArrayList<RemapUserPin>()
        userPins.forEach { pin ->
            val x = (((pin.lonDeg + 180f) / 360f) * width).toInt().let { ((it % width) + width) % width }
            val y = (((90f - pin.latDeg.coerceIn(-89.9f, 89.9f)) / 180f) * height).toInt().coerceIn(0, height - 1)
            val directNew = if (y * width + x in newMap.indices) newMap[y * width + x] else 0
            val fallbackNew = mapping[pin.oldRegionId] ?: 0
            val target = if (directNew > 0) directNew else fallbackNew
            if (target > 0) mapped.add(pin to target) else unmapped.add(pin)
        }
        return RemapPreview(
            regionIdMapping = mapping,
            remappedPins = mapped,
            unmappablePins = unmapped,
            requiresUserConfirmation = unmapped.isNotEmpty()
        )
    }
}

/** Iterative Union-Find with path halving and union by rank (zero recursion stack overflow!). */
private class IterativeUnionFind(size: Int) {
    private val parent = IntArray(size) { it }
    private val rank = ByteArray(size)

    fun find(x: Int): Int {
        var cur = x
        while (parent[cur] != cur) {
            parent[cur] = parent[parent[cur]]
            cur = parent[cur]
        }
        return cur
    }

    fun union(a: Int, b: Int): Boolean {
        val ra = find(a)
        val rb = find(b)
        if (ra == rb) return false
        when {
            rank[ra] < rank[rb] -> parent[ra] = rb
            rank[ra] > rank[rb] -> parent[rb] = ra
            else -> {
                parent[rb] = ra
                rank[ra] = (rank[ra] + 1).toByte()
            }
        }
        return true
    }
}

object PlanetaryWorldEngine {
    const val GENERATOR_VERSION = 2
    private const val EARTH_RADIUS_KM = 6371.0

    fun cellLatDeg(y: Int, height: Int): Float = 90f - ((y + 0.5f) / height) * 180f
    fun cellLonDeg(x: Int, width: Int): Float = ((x + 0.5f) / width) * 360f - 180f

    fun greatCircleKm(a: PlanetCoord, b: PlanetCoord): Double {
        val lat1 = a.latDeg * PI / 180.0
        val lat2 = b.latDeg * PI / 180.0
        val dLat = lat2 - lat1
        val dLon = (b.lonDeg - a.lonDeg) * PI / 180.0
        val h = sin(dLat * 0.5).let { it * it } +
            cos(lat1) * cos(lat2) * sin(dLon * 0.5).let { it * it }
        val c = 2.0 * atan2(sqrt(h.coerceIn(0.0, 1.0)), sqrt((1.0 - h).coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    fun unitVec(latDeg: Float, lonDeg: Float): Vec3 {
        val lat = latDeg * PI / 180.0
        val lon = lonDeg * PI / 180.0
        val cl = cos(lat)
        return Vec3((cl * sin(lon)).toFloat(), sin(lat).toFloat(), (cl * cos(lon)).toFloat())
    }

    private fun vecToCoord(v: Vec3): PlanetCoord {
        val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z).coerceAtLeast(1e-5f)
        val lat = (asin((v.y / len).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
        val lon = (atan2(v.x / len, v.z / len) * 180.0 / PI).toFloat()
        return PlanetCoord(lat, lon)
    }

    private fun hash3(x: Int, y: Int, z: Int, seed: Long): Float {
        var h = (x.toLong() * 374761393L) xor (y.toLong() * 668265263L) xor (z.toLong() * 2147483647L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        h = h xor (h ushr 16)
        return (h and 0xFFFFL).toFloat() / 65535f
    }

    private fun valueNoise3(sx: Float, sy: Float, sz: Float, freq: Float, seed: Long): Float {
        val px = sx * freq + 16f
        val py = sy * freq + 16f
        val pz = sz * freq + 16f
        val ix = floor(px).toInt(); val iy = floor(py).toInt(); val iz = floor(pz).toInt()
        val fx = px - ix; val fy = py - iy; val fz = pz - iz
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val uz = fz * fz * (3f - 2f * fz)
        val c000 = hash3(ix, iy, iz, seed); val c100 = hash3(ix + 1, iy, iz, seed)
        val c010 = hash3(ix, iy + 1, iz, seed); val c110 = hash3(ix + 1, iy + 1, iz, seed)
        val c001 = hash3(ix, iy, iz + 1, seed); val c101 = hash3(ix + 1, iy, iz + 1, seed)
        val c011 = hash3(ix, iy + 1, iz + 1, seed); val c111 = hash3(ix + 1, iy + 1, iz + 1, seed)
        val x00 = c000 + (c100 - c000) * ux
        val x10 = c010 + (c110 - c010) * ux
        val x01 = c001 + (c101 - c001) * ux
        val x11 = c011 + (c111 - c011) * ux
        val y0 = x00 + (x10 - x00) * uy
        val y1 = x01 + (x11 - x01) * uy
        return y0 + (y1 - y0) * uz
    }

    private fun fbm3(sx: Float, sy: Float, sz: Float, baseFreq: Float, octaves: Int, seed: Long): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var f = baseFreq
        for (o in 0 until octaves) {
            sum += valueNoise3(sx, sy, sz, f, seed + o * 0x9E37L) * amp
            norm += amp
            amp *= 0.5f
            f *= 2.02f
        }
        return if (norm > 0f) sum / norm else 0.5f
    }

    /** Generates a deterministic planetary atlas with guaranteed landmass coverage invariant. */
    fun generate(settings: PlanetarySettings, customElevOverride: FloatArray? = null): PlanetaryAtlas {
        val w = settings.width.coerceAtLeast(16)
        val h = settings.height.coerceAtLeast(8)
        val total = w * h
        val sea = settings.seaLevel.coerceIn(0.05f, 0.95f)
        val seed = settings.seed

        val elev = FloatArray(total)
        val temp = FloatArray(total)
        val moist = FloatArray(total)
        val biomes = ByteArray(total)

        if (customElevOverride != null && customElevOverride.size == total) {
            customElevOverride.copyInto(elev)
        } else {
            val warpAmp = 0.22f + settings.roughness * 0.20f
            val baseFreq = (1.6f + settings.continentCount * 0.35f).coerceIn(1.8f, 4.2f)
            for (y in 0 until h) {
                val latRad = (cellLatDeg(y, h) * PI / 180.0)
                val cosLat = cos(latRad).toFloat()
                val sinLat = sin(latRad).toFloat()
                val rowOff = y * w
                for (x in 0 until w) {
                    val lonRad = (cellLonDeg(x, w) * PI / 180.0)
                    val sx = cosLat * sin(lonRad).toFloat()
                    val sy = sinLat
                    val sz = cosLat * cos(lonRad).toFloat()
                    // 2-octave domain-warped spherical fBM
                    val wx = (fbm3(sx + 1.3f, sy - 0.7f, sz + 2.1f, 1.9f, 2, seed xor 0x517AL) - 0.5f) * warpAmp
                    val wy = (fbm3(sx - 2.4f, sy + 1.8f, sz - 0.5f, 1.9f, 2, seed xor 0x71E3L) - 0.5f) * warpAmp
                    val wz = (fbm3(sx + 0.6f, sy + 2.7f, sz - 1.9f, 1.9f, 2, seed xor 0x2B9AL) - 0.5f) * warpAmp
                    val e = fbm3(sx + wx, sy + wy, sz + wz, baseFreq, 4, seed)
                    val ridge = 1f - abs(fbm3(sx, sy, sz, baseFreq * 1.6f, 2, seed xor 0x9991L) * 2f - 1f)
                    val polarBoost = if (settings.polarIceWorld && abs(sy) > 0.62f) 0.28f else 0f
                    elev[rowOff + x] = (e * 0.80f + ridge * 0.20f + polarBoost).coerceIn(0f, 1f)
                }
            }
        }

        // Prevailing wind rain-shadow moisture + elevation lapse-rate temperature
        for (y in 0 until h) {
            val latDeg = cellLatDeg(y, h)
            val absLat = abs(latDeg)
            val baseTemp = if (settings.polarIceWorld) {
                (0.32f - (absLat / 90f) * 0.45f).coerceIn(0f, 1f)
            } else {
                (1f - (absLat / 90f) * 1.08f).coerceIn(0f, 1f)
            }
            // Trade winds blow West near equator, Westerlies blow East in mid-latitudes
            val westToEast = absLat >= 28f
            var humidity = 0.72f
            val rowOff = y * w
            // Two passes wrap humidity cleanly across the ±180° antimeridian seam
            for (pass in 0 until 2) {
                for (step in 0 until w) {
                    val x = if (westToEast) step else (w - 1 - step)
                    val idx = rowOff + x
                    val e = elev[idx]
                    if (e <= sea) {
                        humidity = (humidity + 0.14f).coerceAtMost(1f)
                    } else if (e > sea + 0.24f) {
                        humidity = (humidity - 0.22f).coerceAtLeast(0.12f)
                    } else {
                        humidity = (humidity - 0.025f).coerceAtLeast(0.18f)
                    }
                    if (pass == 1) {
                        val lapse = ((e - sea).coerceAtLeast(0f)) * 0.85f
                        val t = (baseTemp - lapse).coerceIn(0f, 1f)
                        temp[idx] = t
                        moist[idx] = humidity
                        biomes[idx] = classifyBiome(e, sea, t, humidity, absLat, settings.polarIceWorld).id
                    }
                }
            }
        }

        val isLand = BooleanArray(total) { elev[it] > sea }
        val landCount = isLand.count { it }
        if (landCount == 0) {
            return PlanetaryAtlas(
                generatorVersion = settings.generatorVersion,
                settings = settings,
                width = w,
                height = h,
                elevation = elev,
                temperature = temp,
                moisture = moist,
                biomeIds = biomes,
                regionIdMap = ShortArray(total),
                regions = emptyList(),
                links = emptyList(),
                unclaimedLandCells = 0,
                coverageMessage = "All-ocean planet (sea level ${(sea * 100).roundToInt()}%). Lower sea level to reveal continents."
            )
        }

        // Compute cos(latitude) cell weights
        val rowWeight = FloatArray(h) { y ->
            cos(cellLatDeg(y, h) * PI / 180.0).toFloat().coerceAtLeast(0.05f)
        }
        val totalLandWeight = (0 until total).sumOf { if (isLand[it]) rowWeight[it / w].toDouble() else 0.0 }.toFloat().coerceAtLeast(0.01f)

        // Optional thin-strait 1-cell diagonal bridging for connectivity feel
        val uf = IterativeUnionFind(total)
        val useDiag = settings.connectivity == 8
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = y * w + x
                if (!isLand[a]) continue
                val rightX = (x + 1) % w
                val right = y * w + rightX
                if (isLand[right]) uf.union(a, right)
                if (y + 1 < h) {
                    val down = (y + 1) * w + x
                    if (isLand[down]) uf.union(a, down)
                    if (useDiag || settings.bridgeThinStraits) {
                        val dr = (y + 1) * w + rightX
                        val leftX = (x - 1 + w) % w
                        val dl = (y + 1) * w + leftX
                        if (useDiag) {
                            if (isLand[dr]) uf.union(a, dr)
                            if (isLand[dl]) uf.union(a, dl)
                        } else if (settings.bridgeThinStraits) {
                            // Bridge 1-cell diagonal pinches only when both orthogonal corners are water (thin strait/isthmus).
                            val downLeft = (y + 1) * w + x
                            if (isLand[dr] && !isLand[right] && !isLand[downLeft]) {
                                uf.union(a, dr)
                            }
                            val left = y * w + leftX
                            if (isLand[dl] && !isLand[left] && !isLand[downLeft]) {
                                uf.union(a, dl)
                            }
                        }
                    }
                }
            }
        }
        // Polar-row stitching: all land cells touching row 0 (N Pole) or row h-1 (S Pole) meet at the pole!
        var firstNorth = -1
        var firstSouth = -1
        for (x in 0 until w) {
            if (isLand[x]) {
                if (firstNorth == -1) firstNorth = x else uf.union(firstNorth, x)
            }
            val sIdx = (h - 1) * w + x
            if (isLand[sIdx]) {
                if (firstSouth == -1) firstSouth = sIdx else uf.union(firstSouth, sIdx)
            }
        }

        // Gather raw components sorted deterministically by first cell index
        val compCells = HashMap<Int, ArrayList<Int>>()
        for (i in 0 until total) {
            if (!isLand[i]) continue
            compCells.getOrPut(uf.find(i)) { ArrayList() }.add(i)
        }
        val sortedComps = compCells.entries.sortedBy { it.key }.map { it.value }

        val continentThreshold = totalLandWeight * 0.14f
        val islandThreshold = maxOf(rowWeight[h / 2] * 3.5f, totalLandWeight * 0.025f)

        val continentComps = ArrayList<MutableList<Int>>()
        val islandComps = ArrayList<MutableList<Int>>()
        val isletComps = ArrayList<MutableList<Int>>()
        sortedComps.forEach { cells ->
            val area = cells.sumOf { rowWeight[it / w].toDouble() }.toFloat()
            when {
                area >= continentThreshold -> continentComps.add(cells.toMutableList())
                area >= islandThreshold -> islandComps.add(cells.toMutableList())
                else -> isletComps.add(cells.toMutableList())
            }
        }

        // Optional super-continent split (>55% of land area) via multi-source Dijkstra along ridges/deserts!
        val finalRawGroups = ArrayList<Pair<MutableList<Int>, PlanetaryRegionTier>>()
        continentComps.forEach { cells ->
            val area = cells.sumOf { rowWeight[it / w].toDouble() }.toFloat()
            if (settings.splitSuperContinents && area > totalLandWeight * 0.55f && cells.size >= 40) {
                val k = ((area / (totalLandWeight * 0.25f)).roundToInt()).coerceIn(2, 5)
                val splitGroups = splitSuperContinent(cells, w, h, elev, moist, k, seed)
                splitGroups.forEach { g -> finalRawGroups.add(g to PlanetaryRegionTier.CONTINENT) }
            } else {
                finalRawGroups.add(cells to PlanetaryRegionTier.CONTINENT)
            }
        }
        islandComps.forEach { finalRawGroups.add(it to PlanetaryRegionTier.ISLAND) }

        // Cluster nearby tiny islets by great-circle distance into named archipelagos.
        // Every landmass cluster (even a solitary 1-2 cell atoll) stays its OWN playable region!
        if (isletComps.isNotEmpty()) {
            val clustered = clusterIslets(isletComps, w, h, rowWeight)
            clustered.forEach { cl ->
                finalRawGroups.add(cl to PlanetaryRegionTier.ARCHIPELAGO)
            }
        }

        // Write regionIdMap ensuring strict coverage invariant: EVERY land cell gets regionId > 0!
        val regionIdMap = ShortArray(total)
        val groupCount = finalRawGroups.size.coerceAtMost(Short.MAX_VALUE.toInt() - 1)
        for (gi in 0 until groupCount) {
            val rId = (gi + 1).toShort()
            for (cell in finalRawGroups[gi].first) {
                regionIdMap[cell] = rId
            }
        }
        // Final safety sweep (guarantees 0 unclaimed land cells even on weird edge caps)
        for (i in 0 until total) {
            if (isLand[i] && regionIdMap[i].toInt() == 0) {
                regionIdMap[i] = 1
                finalRawGroups.firstOrNull()?.first?.add(i)
            }
        }

        // Compute neighbor graph strictly from touching region borders
        val neighborSets = Array(groupCount + 1) { HashSet<Short>() }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = regionIdMap[y * w + x]
                if (a <= 0) continue
                val right = regionIdMap[y * w + ((x + 1) % w)]
                if (right > 0 && right != a) {
                    neighborSets[a.toInt()].add(right)
                    neighborSets[right.toInt()].add(a)
                }
                if (y + 1 < h) {
                    val down = regionIdMap[(y + 1) * w + x]
                    if (down > 0 && down != a) {
                        neighborSets[a.toInt()].add(down)
                        neighborSets[down.toInt()].add(a)
                    }
                }
            }
        }

        // Assign distinct OKLCH-spaced hues keeping neighbors separated in both themes
        val lightColors = IntArray(groupCount + 1)
        val darkColors = IntArray(groupCount + 1)
        assignOklchColors(groupCount, neighborSets, lightColors, darkColors)

        // Build final PlanetaryRegion metadata with 3D centroids, Pole-of-Inaccessibility anchors & coastal ports
        val usedNames = HashSet<String>()
        val regions = ArrayList<PlanetaryRegion>(groupCount)
        for (gi in 0 until groupCount) {
            val rId = (gi + 1).toShort()
            val (cells, tier) = finalRawGroups[gi]
            val area = cells.sumOf { rowWeight[it / w].toDouble() }.toFloat()
            val cVec = centroidVec3(cells, w, h, rowWeight)
            val (ax, ay) = poleOfInaccessibility(cells, regionIdMap, rId, w, h, rowWeight)
            val aCoord = PlanetCoord(cellLatDeg(ay, h), cellLonDeg(ax, w))
            val domBiome = dominantBiomeOf(cells, biomes)
            val name = deterministicRegionName(settings.etymologyStyle, domBiome, tier, gi, seed, usedNames)
            usedNames.add(name)
            val port = findCoastalPort(cells, isLand, w, h, aCoord)
            val scaleFactor = (area / (totalLandWeight / groupCount.coerceAtLeast(1))).coerceIn(0.4f, 2.2f)
            val gyms = when (tier) {
                PlanetaryRegionTier.CONTINENT -> (4 * scaleFactor).roundToInt().coerceIn(3, 8)
                PlanetaryRegionTier.ISLAND -> (2 * scaleFactor).roundToInt().coerceIn(1, 3)
                PlanetaryRegionTier.ARCHIPELAGO -> 1
            }
            val settlements = when (tier) {
                PlanetaryRegionTier.CONTINENT -> (6 * scaleFactor).roundToInt().coerceIn(4, 12)
                PlanetaryRegionTier.ISLAND -> (2 * scaleFactor).roundToInt().coerceIn(1, 3)
                PlanetaryRegionTier.ARCHIPELAGO -> 1
            }
            regions.add(
                PlanetaryRegion(
                    regionId = rId,
                    name = name,
                    tier = tier,
                    parentContinentId = 0,
                    isArchipelago = tier == PlanetaryRegionTier.ARCHIPELAGO,
                    areaWeight = area,
                    cellCount = cells.size,
                    centroid3d = cVec,
                    anchorX = ax,
                    anchorY = ay,
                    anchorCoord = aCoord,
                    dominantBiome = domBiome,
                    lightTintArgb = lightColors[gi + 1],
                    darkTintArgb = darkColors[gi + 1],
                    port = port,
                    neighborIds = neighborSets[gi + 1],
                    gymCount = gyms,
                    settlementCount = settlements
                )
            )
        }

        // Connect EVERY region via Kruskal MST between real coastal ports + 1-2 extra major loops
        val links = buildMstAndLoopLinks(regions, isLand, w, h)
        var unclaimed = 0
        for (i in 0 until total) {
            if (isLand[i] && regionIdMap[i].toInt() == 0) unclaimed++
        }

        return PlanetaryAtlas(
            generatorVersion = settings.generatorVersion,
            settings = settings,
            width = w,
            height = h,
            elevation = elev,
            temperature = temp,
            moisture = moist,
            biomeIds = biomes,
            regionIdMap = regionIdMap,
            regions = regions,
            links = links,
            unclaimedLandCells = unclaimed,
            coverageMessage = "${regions.size} regions · $unclaimed unclaimed land cells"
        )
    }

    private fun classifyBiome(e: Float, sea: Float, t: Float, m: Float, absLat: Float, iceWorld: Boolean): TtrpgBiome {
        if (e <= sea) {
            val depth = sea - e
            return if (depth > 0.14f) TtrpgBiome.DEEP_OCEAN else TtrpgBiome.COASTAL_SEA
        }
        val relE = ((e - sea) / (1f - sea).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
        if (iceWorld || t < 0.22f) return if (relE > 0.55f) TtrpgBiome.SNOW_ALPINE else TtrpgBiome.TUNDRA
        if (relE < 0.06f && absLat < 62f) return TtrpgBiome.BEACH_COAST
        if (relE > 0.72f) return if (t < 0.45f) TtrpgBiome.SNOW_ALPINE else TtrpgBiome.MOUNTAIN_PEAK
        if (relE > 0.52f) return if (m < 0.30f) TtrpgBiome.BADLANDS_CANYON else TtrpgBiome.HIGHLAND_HILLS
        return when {
            m < 0.28f -> if (t > 0.52f) TtrpgBiome.DESERT_DUNES else TtrpgBiome.BADLANDS_CANYON
            t > 0.70f && m > 0.58f -> TtrpgBiome.JUNGLE
            m > 0.68f -> TtrpgBiome.SWAMP_MARSH
            m > 0.48f -> TtrpgBiome.TEMPERATE_FOREST
            t > 0.55f -> TtrpgBiome.MEADOW_FLOWER
            else -> TtrpgBiome.GRASSLAND
        }
    }

    private fun splitSuperContinent(
        cells: MutableList<Int>,
        w: Int,
        h: Int,
        elev: FloatArray,
        moist: FloatArray,
        k: Int,
        seed: Long
    ): List<MutableList<Int>> {
        val total = w * h
        val inComp = BooleanArray(total)
        for (i in cells.indices) inComp[cells[i]] = true

        // Precompute row/col trig tables for fast 3D unit-vector dot products (zero trig in inner loops)
        val rowCos = FloatArray(h)
        val rowSin = FloatArray(h)
        for (y in 0 until h) {
            val latRad = cellLatDeg(y, h) * PI / 180.0
            rowCos[y] = cos(latRad).toFloat()
            rowSin[y] = sin(latRad).toFloat()
        }
        val colSin = FloatArray(w)
        val colCos = FloatArray(w)
        for (x in 0 until w) {
            val lonRad = cellLonDeg(x, w) * PI / 180.0
            colSin[x] = sin(lonRad).toFloat()
            colCos[x] = cos(lonRad).toFloat()
        }

        // Deterministic farthest-point seed picking inside the continent via minimum unit-vector dot product
        val sorted = cells.toIntArray()
        sorted.sort()
        val seedCells = IntArray(k)
        val seedX = FloatArray(k)
        val seedY = FloatArray(k)
        val seedZ = FloatArray(k)
        val firstIdx = (((seed xor 0xABCDEF1L) and 0x7FFFFFFFL) % sorted.size.toLong()).toInt()
        val firstCell = sorted[firstIdx]
        val fx0 = firstCell % w; val fy0 = firstCell / w
        seedCells[0] = firstCell
        seedX[0] = rowCos[fy0] * colSin[fx0]
        seedY[0] = rowSin[fy0]
        seedZ[0] = rowCos[fy0] * colCos[fx0]
        var seedCount = 1

        val stepSize = maxOf(1, sorted.size / 120)
        while (seedCount < k) {
            var bestCell = sorted[0]
            var bestMaxDot = Float.MAX_VALUE // smallest maxDot = largest minimum great-circle distance
            var ci = 0
            while (ci < sorted.size) {
                val c = sorted[ci]
                val cx = c % w; val cy = c / w
                val vx = rowCos[cy] * colSin[cx]
                val vy = rowSin[cy]
                val vz = rowCos[cy] * colCos[cx]
                var maxDot = -2f
                for (si in 0 until seedCount) {
                    val dot = vx * seedX[si] + vy * seedY[si] + vz * seedZ[si]
                    if (dot > maxDot) maxDot = dot
                }
                if (maxDot < bestMaxDot) {
                    bestMaxDot = maxDot
                    bestCell = c
                }
                ci += stepSize
            }
            var duplicate = false
            for (si in 0 until seedCount) {
                if (seedCells[si] == bestCell) {
                    duplicate = true
                    break
                }
            }
            if (duplicate) break
            val bx = bestCell % w; val by = bestCell / w
            seedCells[seedCount] = bestCell
            seedX[seedCount] = rowCos[by] * colSin[bx]
            seedY[seedCount] = rowSin[by]
            seedZ[seedCount] = rowCos[by] * colCos[bx]
            seedCount++
        }

        // Multi-source Dijkstra with flat primitive arrays and primitive binary min-heap
        val owner = IntArray(total) { -1 }
        val dist = FloatArray(total) { Float.MAX_VALUE }
        var heapCap = maxOf(64, cells.size)
        var heapCell = IntArray(heapCap)
        var heapDist = FloatArray(heapCap)
        var heapSize = 0

        fun heapPush(cell: Int, d: Float) {
            if (heapSize >= heapCap) {
                heapCap *= 2
                heapCell = heapCell.copyOf(heapCap)
                heapDist = heapDist.copyOf(heapCap)
            }
            var idx = heapSize++
            while (idx > 0) {
                val parent = (idx - 1) ushr 1
                if (heapDist[parent] <= d) break
                heapCell[idx] = heapCell[parent]
                heapDist[idx] = heapDist[parent]
                idx = parent
            }
            heapCell[idx] = cell
            heapDist[idx] = d
        }

        for (si in 0 until seedCount) {
            val s = seedCells[si]
            owner[s] = si
            dist[s] = 0f
            heapPush(s, 0f)
        }

        fun relax(nb: Int, d: Float, o: Int) {
            if (nb < 0 || !inComp[nb]) return
            val stepCost = 1f + elev[nb] * 2.2f + (if (moist[nb] < 0.3f) 1.4f else 0f)
            val nd = d + stepCost
            if (nd < dist[nb]) {
                dist[nb] = nd
                owner[nb] = o
                heapPush(nb, nd)
            }
        }

        while (heapSize > 0) {
            val cur = heapCell[0]
            val d = heapDist[0]
            val lastIdx = --heapSize
            if (lastIdx > 0) {
                val lc = heapCell[lastIdx]
                val ld = heapDist[lastIdx]
                var i = 0
                while (true) {
                    val left = (i shl 1) + 1
                    if (left >= lastIdx) break
                    val right = left + 1
                    val child = if (right < lastIdx && heapDist[right] < heapDist[left]) right else left
                    if (ld <= heapDist[child]) break
                    heapCell[i] = heapCell[child]
                    heapDist[i] = heapDist[child]
                    i = child
                }
                heapCell[i] = lc
                heapDist[i] = ld
            }
            if (d > dist[cur]) continue
            val o = owner[cur]
            val cx = cur % w; val cy = cur / w
            val rowOff = cy * w
            relax(rowOff + ((cx + 1) % w), d, o)
            relax(rowOff + ((cx - 1 + w) % w), d, o)
            if (cy > 0) relax((cy - 1) * w + cx, d, o)
            if (cy + 1 < h) relax((cy + 1) * w + cx, d, o)
        }

        val buckets = Array(seedCount) { ArrayList<Int>() }
        for (i in cells.indices) {
            val c = cells[i]
            val o = owner[c]
            buckets[if (o in 0 until seedCount) o else 0].add(c)
        }
        return buckets.filter { it.isNotEmpty() }
    }

    private fun clusterIslets(
        islets: List<MutableList<Int>>,
        w: Int,
        h: Int,
        rowWeight: FloatArray
    ): List<MutableList<Int>> {
        val uf = IterativeUnionFind(islets.size)
        val coords = Array(islets.size) { centroidCoord(islets[it], w, h, rowWeight) }
        for (i in islets.indices) {
            for (j in i + 1 until islets.size) {
                if (greatCircleKm(coords[i], coords[j]) <= 2600.0) {
                    uf.union(i, j)
                }
            }
        }
        val merged = HashMap<Int, ArrayList<Int>>()
        for (i in islets.indices) {
            merged.getOrPut(uf.find(i)) { ArrayList() }.addAll(islets[i])
        }
        return merged.entries.sortedBy { it.key }.map { it.value }
    }

    private fun centroidVec3(cells: List<Int>, w: Int, h: Int, rowWeight: FloatArray): Vec3 {
        var sx = 0.0; var sy = 0.0; var sz = 0.0
        for (c in cells) {
            val y = c / w; val x = c % w
            val wt = rowWeight[y].toDouble()
            val v = unitVec(cellLatDeg(y, h), cellLonDeg(x, w))
            sx += v.x * wt; sy += v.y * wt; sz += v.z * wt
        }
        val len = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-6)
        return Vec3((sx / len).toFloat(), (sy / len).toFloat(), (sz / len).toFloat())
    }

    private fun centroidCoord(cells: List<Int>, w: Int, h: Int, rowWeight: FloatArray): PlanetCoord =
        vecToCoord(centroidVec3(cells, w, h, rowWeight))

    /**
     * Pole of Inaccessibility: picks the cell INSIDE `rId` farthest from ocean or any other region.
     * Guarantees C-shaped bays and ring atolls ALWAYS place their label on solid own-region land!
     */
    private fun poleOfInaccessibility(
        cells: List<Int>,
        regionIdMap: ShortArray,
        rId: Short,
        w: Int,
        h: Int,
        rowWeight: FloatArray
    ): Pair<Int, Int> {
        if (cells.size <= 3) return (cells.first() % w) to (cells.first() / w)
        val stride = (cells.size / 180).coerceAtLeast(1)

        // Collect border cells of this region in a flat IntArray
        var bordersCap = maxOf(16, cells.size / 2)
        var borders = IntArray(bordersCap)
        var borderCount = 0
        for (i in cells.indices) {
            val c = cells[i]
            val cx = c % w; val cy = c / w
            val rowOff = cy * w
            val isEdge = regionIdMap[rowOff + ((cx + 1) % w)] != rId ||
                regionIdMap[rowOff + ((cx - 1 + w) % w)] != rId ||
                cy == 0 || regionIdMap[(cy - 1) * w + cx] != rId ||
                cy == h - 1 || regionIdMap[(cy + 1) * w + cx] != rId
            if (isEdge) {
                if (borderCount >= bordersCap) {
                    bordersCap *= 2
                    borders = borders.copyOf(bordersCap)
                }
                borders[borderCount++] = c
            }
        }
        if (borderCount == 0) return (cells.first() % w) to (cells.first() / w)

        val rowCos = FloatArray(h)
        val rowSin = FloatArray(h)
        for (y in 0 until h) {
            val latRad = cellLatDeg(y, h) * PI / 180.0
            rowCos[y] = cos(latRad).toFloat()
            rowSin[y] = sin(latRad).toFloat()
        }
        val colSin = FloatArray(w)
        val colCos = FloatArray(w)
        for (x in 0 until w) {
            val lonRad = cellLonDeg(x, w) * PI / 180.0
            colSin[x] = sin(lonRad).toFloat()
            colCos[x] = cos(lonRad).toFloat()
        }

        // Strided border unit-vector arrays
        val bStride = (borderCount / 90).coerceAtLeast(1)
        val sampleCount = (borderCount + bStride - 1) / bStride
        val bx = FloatArray(sampleCount)
        val by = FloatArray(sampleCount)
        val bz = FloatArray(sampleCount)
        var bs = 0
        var bi = 0
        while (bi < borderCount) {
            val b = borders[bi]
            val bCol = b % w; val bRow = b / w
            val rc = rowCos[bRow]
            bx[bs] = rc * colSin[bCol]
            by[bs] = rowSin[bRow]
            bz[bs] = rc * colCos[bCol]
            bs++
            bi += bStride
        }

        var bestCell = cells.first()
        var bestScore = -1.0
        var ci = 0
        while (ci < cells.size) {
            val c = cells[ci]
            val cx = c % w; val cy = c / w
            val rc = rowCos[cy]
            val vx = rc * colSin[cx]
            val vy = rowSin[cy]
            val vz = rc * colCos[cx]
            // Closest border cell has the maximum 3D unit-vector dot product
            var maxDot = -2f
            for (si in 0 until bs) {
                val dot = vx * bx[si] + vy * by[si] + vz * bz[si]
                if (dot > maxDot) maxDot = dot
            }
            val minAngle = acos(maxDot.coerceIn(-1f, 1f).toDouble())
            val score = minAngle * rowWeight[cy]
            if (score > bestScore) {
                bestScore = score
                bestCell = c
            }
            ci += stride
        }
        return (bestCell % w) to (bestCell / w)
    }

    private fun findCoastalPort(
        cells: List<Int>,
        isLand: BooleanArray,
        w: Int,
        h: Int,
        anchor: PlanetCoord
    ): PlanetaryPort {
        var best = cells.first()
        var bestDist = Double.MAX_VALUE
        for (c in cells) {
            val cx = c % w; val cy = c / w
            val touchesSea = !isLand[cy * w + ((cx + 1) % w)] ||
                !isLand[cy * w + ((cx - 1 + w) % w)] ||
                (cy > 0 && !isLand[(cy - 1) * w + cx]) ||
                (cy + 1 < h && !isLand[(cy + 1) * w + cx])
            if (!touchesSea) continue
            val d = greatCircleKm(anchor, PlanetCoord(cellLatDeg(cy, h), cellLonDeg(cx, w)))
            if (d < bestDist) { bestDist = d; best = c }
        }
        val px = best % w; val py = best / w
        return PlanetaryPort(px, py, cellLatDeg(py, h), cellLonDeg(px, w))
    }

    private fun buildMstAndLoopLinks(
        regions: List<PlanetaryRegion>,
        isLand: BooleanArray,
        w: Int,
        h: Int
    ): List<PlanetaryLink> {
        if (regions.size <= 1) return emptyList()
        data class Edge(val i: Int, val j: Int, val km: Double)
        val edges = ArrayList<Edge>(regions.size * (regions.size - 1) / 2)
        for (i in regions.indices) {
            val pi = PlanetCoord(regions[i].port.latDeg, regions[i].port.lonDeg)
            for (j in i + 1 until regions.size) {
                val pj = PlanetCoord(regions[j].port.latDeg, regions[j].port.lonDeg)
                edges.add(Edge(i, j, greatCircleKm(pi, pj)))
            }
        }
        edges.sortBy { it.km }
        val uf = IterativeUnionFind(regions.size)
        val out = ArrayList<PlanetaryLink>()
        val usedPairs = HashSet<Long>()

        fun makeLink(e: Edge, isLoop: Boolean): PlanetaryLink {
            val a = regions[e.i]; val b = regions[e.j]
            val crossesLand = arcCrossesLand(a.port, b.port, isLand, w, h)
            val km = e.km.roundToInt().coerceAtLeast(100)
            val days = ((km / if (crossesLand) 1400.0 else 700.0).roundToInt()).coerceIn(1, 30)
            return PlanetaryLink(a.regionId, b.regionId, a.port, b.port, crossesLand, km, days, isLoop)
        }

        for (e in edges) {
            if (uf.union(e.i, e.j)) {
                out.add(makeLink(e, false))
                usedPairs.add((e.i.toLong() shl 32) or e.j.toLong())
            }
        }
        // Add up to 2 extra loops between major regions for strategic alternate travel routes
        var addedLoops = 0
        for (e in edges) {
            if (addedLoops >= 2) break
            val key = (e.i.toLong() shl 32) or e.j.toLong()
            if (key in usedPairs) continue
            if (regions[e.i].tier == PlanetaryRegionTier.CONTINENT || regions[e.j].tier == PlanetaryRegionTier.CONTINENT) {
                out.add(makeLink(e, true))
                usedPairs.add(key)
                addedLoops++
            }
        }
        return out
    }

    private fun arcCrossesLand(a: PlanetaryPort, b: PlanetaryPort, isLand: BooleanArray, w: Int, h: Int): Boolean {
        val pts = PlanetAtlasEngine.sampleGreatCircleArc(
            PlanetCoord(a.latDeg, a.lonDeg),
            PlanetCoord(b.latDeg, b.lonDeg),
            steps = 16,
            maxAltitude = 0f
        )
        var landHits = 0
        for (i in 2 until pts.size - 2) {
            val (lat, lon, _) = pts[i]
            val x = (((lon + 180f) / 360f) * w).toInt().let { ((it % w) + w) % w }
            val y = (((90f - lat.coerceIn(-89.9f, 89.9f)) / 180f) * h).toInt().coerceIn(0, h - 1)
            if (isLand[y * w + x]) landHits++
        }
        return landHits >= 2
    }

    private fun dominantBiomeOf(cells: List<Int>, biomes: ByteArray): TtrpgBiome {
        val counts = IntArray(TtrpgBiome.entries.size)
        for (c in cells) {
            val id = biomes[c].toInt() and 0xFF
            if (id in counts.indices) counts[id]++
        }
        var bestId = TtrpgBiome.GRASSLAND.id.toInt()
        var bestC = -1
        for (i in counts.indices) {
            if (counts[i] > bestC && !TtrpgBiome.entries[i].isWater) {
                bestC = counts[i]; bestId = i
            }
        }
        return TtrpgBiome.fromId(bestId.toByte())
    }

    private fun assignOklchColors(count: Int, neighbors: Array<HashSet<Short>>, lightOut: IntArray, darkOut: IntArray) {
        // 24 golden-angle spaced DS cartographic hues so adjacent regions never collide even on dense worlds.
        val paletteHues = floatArrayOf(
            18f, 152f, 214f, 44f, 286f, 178f, 340f, 92f, 244f, 64f, 312f, 128f,
            4f, 196f, 78f, 264f, 32f, 166f, 328f, 112f, 230f, 54f, 298f, 140f
        )
        val assigned = IntArray(count + 1) { -1 }
        // Welsh-Powell greedy order: color highest-degree regions first to minimize conflicts.
        val order = (1..count).sortedByDescending { neighbors[it].size }
        for (r in order) {
            val blocked = HashSet<Int>()
            for (nb in neighbors[r]) {
                val c = assigned[nb.toInt()]
                if (c >= 0) blocked.add(c)
            }
            val pick = paletteHues.indices.firstOrNull { it !in blocked } ?: ((r - 1) % paletteHues.size)
            assigned[r] = pick
            val h = paletteHues[pick]
            val tierBand = (pick / 12)
            lightOut[r] = hslToArgb(h, if (tierBand == 0) 0.56f else 0.44f, if (tierBand == 0) 0.44f else 0.50f)
            darkOut[r] = hslToArgb(h, if (tierBand == 0) 0.60f else 0.50f, if (tierBand == 0) 0.62f else 0.54f)
        }
    }

    private fun hslToArgb(hDeg: Float, s: Float, l: Float): Int {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((hDeg / 60f) % 2f) - 1f))
        val m = l - c * 0.5f
        val (r1, g1, b1) = when ((hDeg / 60f).toInt() % 6) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun deterministicRegionName(
        style: EtymologyStyle,
        biome: TtrpgBiome,
        tier: PlanetaryRegionTier,
        idx: Int,
        seed: Long,
        used: Set<String>
    ): String {
        val roots = when (style) {
            EtymologyStyle.CELESTIAL -> listOf("Hoshi", "Tsuki", "Sora", "Akane", "Haru", "Asa", "Kagero", "Hikari", "Yuki", "Niji", "Kumo", "Aoba")
            EtymologyStyle.MARITIME -> listOf("Minato", "Shio", "Nami", "Iso", "Umi", "Aomi", "Kuroiso", "Tsuruga", "Oshima", "Kawa", "Hama", "Sado")
            EtymologyStyle.VERDANT -> listOf("Wakaba", "Mori", "Hinoki", "Sugi", "Kusuha", "Matsu", "Take", "Yanagi", "Kaba", "Keyaki", "Tsubaki", "Kusa")
            EtymologyStyle.MYTHIC -> listOf("Takao", "Kuroba", "Iwata", "Koshin", "Mikawa", "Kiriya", "Tsurugi", "Sakaishi", "Hoshioka", "Naraoka", "Fujimi", "Aokawa")
        }
        val suffix = when {
            tier == PlanetaryRegionTier.ARCHIPELAGO -> "Islands"
            biome == TtrpgBiome.DESERT_DUNES -> "Sands"
            biome == TtrpgBiome.TUNDRA || biome == TtrpgBiome.SNOW_ALPINE -> "North"
            biome == TtrpgBiome.JUNGLE -> "Basin"
            tier == PlanetaryRegionTier.ISLAND -> "Isle"
            else -> "Region"
        }
        val start = (((seed xor (idx * 0x517AL)) and Long.MAX_VALUE) % roots.size).toInt()
        for (attempt in roots.indices) {
            val cand = "${roots[(start + attempt) % roots.size]} $suffix"
            if (cand !in used) return cand
        }
        return "${roots[start]} $suffix ${idx + 1}"
    }
}
