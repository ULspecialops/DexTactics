package com.example.domain

import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin (zero Android imports) High-Definition PBR-style Planetary Texture Baker.
 *
 * Generates crisp, GPU-ready textures for the OpenGL ES 3D Planet Globe:
 *  1. Albedo + Elevation Height (1024×512 RGBA packed IntArray): smooth coastlines,
 *     5-stop bathymetry, continental shelves, domain-warped biome detail, desert dunes,
 *     snow-capped alpine ridges, and polar sea-ice caps.
 *  2. Normal + Water Specular + Night Lights (1024×512 RGBA packed IntArray): Sobel
 *     tangent-space surface normals (R/G) so mountains catch real moving sunlight,
 *     ocean specular roughness mask (B), and glowing amber harbor/city lights (A).
 *  3. Seamless Multi-Octave Cyclonic Cloud Layer (512×256 ByteArray).
 *  4. Exact aligned regionIdMap (256×128 ShortArray) for O(1) tap picking.
 *  5. Deterministic cratered Lunar Albedo + Height texture (256×128 RGBA) for the orbiting moon.
 */
class HdPlanetTextureBundle(
    val worldId: String,
    val layerMode: GlobeLayerMode,
    val darkTheme: Boolean,
    val width: Int,
    val height: Int,
    val albedoHeightArgb: IntArray,
    val normalWaterLightArgb: IntArray,
    val cloudWidth: Int,
    val cloudHeight: Int,
    val cloudAlpha: ByteArray,
    val pickWidth: Int,
    val pickHeight: Int,
    val regionIdMap: ShortArray,
    val placements: List<PlanetRegionPlacement>,
    val planetaryAtlas: PlanetaryAtlas,
    val settingsHash: String,
    val normalHash: String = settingsHash,
    val cloudHash: String = settingsHash,
    val pickHash: String = settingsHash
) {
    val approxGpuBytes: Long
        get() = (albedoHeightArgb.size.toLong() * 4L) +
            (normalWaterLightArgb.size.toLong() * 4L) +
            cloudAlpha.size.toLong() +
            (regionIdMap.size.toLong() * 2L)
}

object HdPlanetTextureBaker {
    const val HD_W = 1024
    const val HD_H = 512
    const val CLOUD_W = 512
    const val CLOUD_H = 256
    const val MOON_W = 256
    const val MOON_H = 128

    /** Returns memory- and speed-tuned (width, height) texture dimensions for the given perf tier. */
    fun adaptiveBakeSize(effectiveTierName: String): Pair<Int, Int> = when (effectiveTierName) {
        "Ultra Perf" -> 512 to 256
        "Eco Lite" -> 512 to 256
        "Balanced" -> 768 to 384
        else -> HD_W to HD_H
    }

    // Decoupled single-slot atomic caches so switching GlobeLayerMode or darkTheme skips Sobel + FBM cloud bakes safely!
    @Volatile private var cachedNormal: Pair<String, IntArray>? = null
    @Volatile private var cachedCloud: Pair<String, ByteArray>? = null
    @Volatile private var cachedPick: Pair<String, ShortArray>? = null

    // Reusable bake scratch buffers (eliminates ~3MB transient allocs per 1024x512 bake on 2-3GB phones)
    private val scratchLock = Any()
    private var trimEpoch: Int = 0
    private var scratchHeight: FloatArray? = null
    private var scratchWater: BooleanArray? = null
    private var scratchLights: ByteArray? = null

    fun trimCaches() {
        cachedNormal = null
        cachedCloud = null
        cachedPick = null
        synchronized(scratchLock) {
            trimEpoch++
            scratchHeight = null
            scratchWater = null
            scratchLights = null
        }
    }

    // Lightweight fast bitwise hash in [0, 1) — zero trig, zero allocations.
    private fun hash2(ix: Int, iy: Int, seed: Int): Float {
        var h = ix * 374761393 + iy * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0x00FFFFFF) / 16777216f
    }

    /** Seamless horizontally-wrapping smooth value noise (periodX cells around the globe!). */
    private fun wrapValueNoise(x: Float, y: Float, periodX: Int, seed: Int): Float {
        val fx = floor(x)
        val fy = floor(y)
        val ix0 = ((fx.toInt() % periodX) + periodX) % periodX
        val ix1 = (ix0 + 1) % periodX
        val iy0 = fy.toInt()
        val iy1 = iy0 + 1
        var tx = x - fx
        var ty = y - fy
        tx = tx * tx * (3f - 2f * tx)
        ty = ty * ty * (3f - 2f * ty)
        val v00 = hash2(ix0, iy0, seed)
        val v10 = hash2(ix1, iy0, seed)
        val v01 = hash2(ix0, iy1, seed)
        val v11 = hash2(ix1, iy1, seed)
        val a = v00 + (v10 - v00) * tx
        val b = v01 + (v11 - v01) * tx
        return a + (b - a) * ty
    }

    private fun clamp01(v: Float): Float = if (v < 0f) 0f else if (v > 1f) 1f else v

    private fun mixRgb(c0: Int, c1: Int, tRaw: Float): Int {
        val t = clamp01(tRaw)
        val r0 = (c0 ushr 16) and 0xFF
        val g0 = (c0 ushr 8) and 0xFF
        val b0 = c0 and 0xFF
        val r1 = (c1 ushr 16) and 0xFF
        val g1 = (c1 ushr 8) and 0xFF
        val b1 = c1 and 0xFF
        val r = (r0 + (r1 - r0) * t).toInt().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * t).toInt().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * t).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    private fun scaleRgb(c: Int, s: Float): Int {
        val r = (((c ushr 16) and 0xFF) * s).toInt().coerceIn(0, 255)
        val g = (((c ushr 8) and 0xFF) * s).toInt().coerceIn(0, 255)
        val b = ((c and 0xFF) * s).toInt().coerceIn(0, 255)
        return (r shl 16) or (g shl 8) or b
    }

    /** Bilinear sampler over horizontally-wrapping PlanetaryAtlas float arrays. */
    private fun sampleBilinear(field: FloatArray, aw: Int, ah: Int, u: Float, v: Float): Float {
        val fx = u * aw - 0.5f
        val fy = (v * ah - 0.5f).coerceIn(0f, (ah - 1.001f).coerceAtLeast(0f))
        val ix0f = floor(fx)
        val iy0 = fy.toInt().coerceIn(0, ah - 1)
        val iy1 = (iy0 + 1).coerceAtMost(ah - 1)
        val ix0 = ((ix0f.toInt() % aw) + aw) % aw
        val ix1 = (ix0 + 1) % aw
        val tx = fx - ix0f
        val ty = fy - iy0
        val row0 = iy0 * aw
        val row1 = iy1 * aw
        val v00 = field[row0 + ix0]
        val v10 = field[row0 + ix1]
        val v01 = field[row1 + ix0]
        val v11 = field[row1 + ix1]
        val a = v00 + (v10 - v00) * tx
        val b = v01 + (v11 - v01) * tx
        return a + (b - a) * ty
    }

    /**
     * Cancellable coroutine entry point for UI/ViewModel background baking.
     * Supports scaling down to 512×256 on ultra low-RAM API 23 devices.
     */
    suspend fun bakeAsync(
        world: TtrpgWorld,
        darkTheme: Boolean,
        layerMode: GlobeLayerMode,
        settingsOverride: PlanetarySettings? = null,
        width: Int = HD_W,
        height: Int = HD_H
    ): HdPlanetTextureBundle {
        val atlas = PlanetAtlasEngine.getOrBuildPlanetaryAtlas(world, settingsOverride)
        val ctx = coroutineContext
        ctx.ensureActive()
        val bundle = bakeSyncInternal(world, atlas, darkTheme, layerMode, width, height) { row ->
            if ((row and 15) == 0) {
                ctx.ensureActive()
            }
        }
        ctx.ensureActive()
        return bundle
    }

    /** Pure synchronous baker (usable straight from JVM unit tests and background threads). */
    fun bakeSync(
        world: TtrpgWorld,
        darkTheme: Boolean,
        layerMode: GlobeLayerMode,
        settingsOverride: PlanetarySettings? = null,
        width: Int = HD_W,
        height: Int = HD_H
    ): HdPlanetTextureBundle {
        val atlas = PlanetAtlasEngine.getOrBuildPlanetaryAtlas(world, settingsOverride)
        return bakeSyncInternal(world, atlas, darkTheme, layerMode, width, height, null)
    }

    private fun bakeSyncInternal(
        world: TtrpgWorld,
        atlas: PlanetaryAtlas,
        darkTheme: Boolean,
        layerMode: GlobeLayerMode,
        w: Int,
        h: Int,
        onRow: ((Int) -> Unit)?
    ): HdPlanetTextureBundle {
        val aw = atlas.width
        val ah = atlas.height
        val seedInt = (world.seed xor (world.seed ushr 32)).toInt()
        val sea = atlas.settings.seaLevel

        val pinsSig = world.pins.fold(world.pins.size) { acc, p -> (acc * 31) xor (p.tileX * 73 + p.tileY * 131 + p.category.ordinal) }
        val geoKey = "${world.id}_${world.seed}_${atlas.settings.seaLevel}_${atlas.settings.continentCount}_${atlas.settings.roughness}_${atlas.settings.splitSuperContinents}_${atlas.settings.polarIceWorld}_${w}x${h}_$pinsSig"
        val cloudDensityKey = "${world.seed}_${(atlas.settings.cloudDensity * 100f).toInt()}"
        val pickKey = "${world.id}_${world.seed}_${atlas.settings.shareCode()}"
        val normalSnap = cachedNormal?.takeIf { it.first == geoKey && it.second.size == w * h }?.second
        val cloudSnap = cachedCloud?.takeIf { it.first == cloudDensityKey && it.second.size == CLOUD_W * CLOUD_H }?.second
        val pickSnap = cachedPick?.takeIf { it.first == pickKey }?.second
        val reuseNormal = normalSnap != null
        val reuseCloud = cloudSnap != null
        val reusePick = pickSnap != null
        val normalWaterLight = normalSnap ?: IntArray(w * h)

        val totalPx = w * h
        val albedoHeight = IntArray(totalPx)
        val heightField: FloatArray
        val waterMask: BooleanArray
        val nightLights: ByteArray?
        val acquiredEpoch: Int
        synchronized(scratchLock) {
            acquiredEpoch = trimEpoch
            val hBuf = scratchHeight; scratchHeight = null
            heightField = if (hBuf != null && hBuf.size == totalPx) hBuf else FloatArray(totalPx)
            val wBuf = scratchWater; scratchWater = null
            waterMask = if (wBuf != null && wBuf.size == totalPx) wBuf else BooleanArray(totalPx)
            if (!reuseNormal) {
                val lBuf = scratchLights; scratchLights = null
                nightLights = if (lBuf != null && lBuf.size == totalPx) lBuf else ByteArray(totalPx)
                nightLights.fill(0)
            } else {
                nightLights = null
            }
        }

        // Rich, realistic satellite-inspired color palette for Biomes mode
        val colTrench = 0x051933
        val colAbyss = 0x092A54
        val colDeep = 0x0F4478
        val colShelf = 0x1D739F
        val colReef = 0x35B2B8
        val colCoastFoam = 0xB8F0F4
        val colSand = 0xD6C396
        val colSavanna = 0x9BB05C
        val colGrass = 0x4F8B42
        val colForest = 0x265E36
        val colJungle = 0x1A4C2C
        val colDesert = 0xCEAE72
        val colRedDesert = 0xB87B50
        val colTundra = 0x8A9889
        val colRock = 0x6F675E
        val colHighRock = 0x8E857B
        val colSnow = 0xEBF3FA
        val colIce = 0xD2E8F6
        val colBorder = 0xFAF6E6

        val atlasRegById = atlas.regions.associateBy { it.regionId }
        val tectonics = TectonicPlanetEngine.getOrBuild(world.seed)
        val tw = tectonics.width
        val th = tectonics.height
        val factionPalette = intArrayOf(0xC84B4B, 0x3D7AB8, 0x4E9A5A, 0xC9983A)

        for (py in 0 until h) {
            onRow?.invoke(py)
            val v = (py + 0.5f) / h
            val latRad = ((0.5f - v) * PI).toFloat()
            val absLat = abs(latRad) / (PI.toFloat() * 0.5f)
            val rowOff = py * w
            val ayNear = (v * ah).toInt().coerceIn(0, ah - 1)
            val aRowOff = ayNear * aw

            for (px in 0 until w) {
                val u = (px + 0.5f) / w
                val axNear = (u * aw).toInt().coerceIn(0, aw - 1)

                // Bilinear macro fields from deterministic PlanetaryAtlas
                var elev = sampleBilinear(atlas.elevation, aw, ah, u, v)
                val temp = sampleBilinear(atlas.temperature, aw, ah, u, v)
                val txNear = (u * tw).toInt().coerceIn(0, tw - 1)
                val tyNear = (v * th).toInt().coerceIn(0, th - 1)
                val tIdx = tyNear * tw + txNear
                val uplift = tectonics.tectonicUplift[tIdx]
                val rainShadow = tectonics.rainShadowFactor[tIdx]
                val moist = clamp01(sampleBilinear(atlas.moisture, aw, ah, u, v) * (0.68f + rainShadow * 0.42f))

                // Two-octave organic micro-detail + subtle tectonic mountain-belt uplift
                val n1 = wrapValueNoise(u * 64f, v * 32f, 64, seedInt xor 0x1357) - 0.5f
                val n2 = wrapValueNoise(u * 128f, v * 64f, 128, seedInt xor 0x2468) - 0.5f
                val detail = n1 * 0.048f + n2 * 0.024f + uplift * 0.14f
                elev = clamp01(elev + detail)

                val outIdx = rowOff + px
                heightField[outIdx] = elev

                val isSea = elev < sea
                waterMask[outIdx] = isSea

                val ownerId = atlas.regionIdMap[aRowOff + axNear]
                val col: Int

                if (isSea) {
                    val depth = sea - elev
                    var oc = when {
                        depth > 0.24f -> colTrench
                        depth > 0.14f -> mixRgb(colAbyss, colTrench, (depth - 0.14f) / 0.10f)
                        depth > 0.06f -> mixRgb(colDeep, colAbyss, (depth - 0.06f) / 0.08f)
                        depth > 0.022f -> mixRgb(colShelf, colDeep, (depth - 0.022f) / 0.038f)
                        depth > 0.006f -> mixRgb(colReef, colShelf, (depth - 0.006f) / 0.016f)
                        else -> mixRgb(colCoastFoam, colReef, depth / 0.006f)
                    }
                    // Subtle oceanic trench & wave variation
                    oc = scaleRgb(oc, 0.94f + (n2 + 0.5f) * 0.12f)
                    // Polar sea ice shelves
                    val iceLat = if (atlas.settings.polarIceWorld) 0.60f else 0.855f
                    if (layerMode == GlobeLayerMode.BIOMES && absLat > iceLat) {
                        val iceMix = clamp01((absLat - iceLat) / 0.075f + n1 * 0.35f)
                        oc = mixRgb(oc, colIce, iceMix * 0.92f)
                    }
                    col = oc
                } else {
                    val hNorm = clamp01((elev - sea) / (1f - sea).coerceAtLeast(0.05f))
                    val owner = atlasRegById[ownerId]
                    var lc = when (layerMode) {
                        GlobeLayerMode.BIOMES -> {
                            val microTex = 0.93f + (n1 + 0.5f) * 0.12f + (n2 + 0.5f) * 0.06f
                            var base = when {
                                absLat > (if (atlas.settings.polarIceWorld) 0.58f else 0.83f) -> {
                                    val iceStart = if (atlas.settings.polarIceWorld) 0.58f else 0.78f
                                    mixRgb(colTundra, colSnow, clamp01((absLat - iceStart) * 4.5f + n1 * 0.5f))
                                }
                                hNorm < 0.032f && moist < 0.65f ->
                                    mixRgb(colSand, colSavanna, hNorm / 0.032f)
                                temp > 0.62f && moist < 0.34f ->
                                    mixRgb(colRedDesert, colDesert, clamp01((n1 + 0.5f) * 1.2f))
                                temp > 0.58f && moist > 0.58f ->
                                    mixRgb(colForest, colJungle, clamp01((moist - 0.58f) * 2.5f))
                                temp < 0.28f ->
                                    mixRgb(colTundra, colSnow, clamp01((0.28f - temp) * 3.2f))
                                moist < 0.38f ->
                                    mixRgb(colDesert, colSavanna, moist / 0.38f)
                                moist < 0.62f ->
                                    mixRgb(colSavanna, colGrass, (moist - 0.38f) / 0.24f)
                                else ->
                                    mixRgb(colGrass, colForest, clamp01((moist - 0.62f) * 2.6f))
                            }
                            // Rocky mountain elevation & snowline blend
                            if (hNorm > 0.48f) {
                                val rockT = clamp01((hNorm - 0.48f) / 0.24f)
                                base = mixRgb(base, mixRgb(colRock, colHighRock, n1 + 0.5f), rockT)
                            }
                            val snowLine = (0.76f - absLat * 0.28f + n1 * 0.06f).coerceIn(0.42f, 0.82f)
                            if (hNorm > snowLine) {
                                base = mixRgb(base, colSnow, clamp01((hNorm - snowLine) / 0.14f))
                            }
                            scaleRgb(base, microTex)
                        }
                        GlobeLayerMode.RELIEF -> {
                            when {
                                hNorm < 0.22f -> mixRgb(0x2F8E52, 0x99C85E, hNorm / 0.22f)
                                hNorm < 0.50f -> mixRgb(0x99C85E, 0xD4924A, (hNorm - 0.22f) / 0.28f)
                                hNorm < 0.78f -> mixRgb(0xD4924A, 0x9A4434, (hNorm - 0.50f) / 0.28f)
                                else -> mixRgb(0x9A4434, 0xF5F8FC, (hNorm - 0.78f) / 0.22f)
                            }
                        }
                        GlobeLayerMode.TEMPERATURE -> {
                            when {
                                temp < 0.33f -> mixRgb(0x2B66D8, 0x45C5DA, temp / 0.33f)
                                temp < 0.66f -> mixRgb(0x45C5DA, 0xF4CE52, (temp - 0.33f) / 0.33f)
                                else -> mixRgb(0xF4CE52, 0xE24C3B, (temp - 0.66f) / 0.34f)
                            }
                        }
                        GlobeLayerMode.RAINFALL -> {
                            when {
                                moist < 0.35f -> mixRgb(0xD6B06A, 0x58B48C, moist / 0.35f)
                                moist < 0.70f -> mixRgb(0x58B48C, 0x2686CF, (moist - 0.35f) / 0.35f)
                                else -> mixRgb(0x2686CF, 0x1A42A2, (moist - 0.70f) / 0.30f)
                            }
                        }
                        GlobeLayerMode.BORDERS -> {
                            val tint = (owner?.let { if (darkTheme) it.darkTintArgb else it.lightTintArgb } ?: 0x5A8B62) and 0xFFFFFF
                            val lId = atlas.regionIdAt(axNear - 1, ayNear)
                            val rId = atlas.regionIdAt(axNear + 1, ayNear)
                            val uId = atlas.regionIdAt(axNear, (ayNear - 1).coerceAtLeast(0))
                            val dId = atlas.regionIdAt(axNear, (ayNear + 1).coerceAtMost(ah - 1))
                            if (lId != ownerId || rId != ownerId || uId != ownerId || dId != ownerId) {
                                colBorder
                            } else {
                                scaleRgb(tint, 0.90f + hNorm * 0.25f)
                            }
                        }
                        GlobeLayerMode.SPAWN_HEAT -> {
                            val density = clamp01(moist * 0.56f + (1f - abs(elev - 0.58f)) * 0.44f)
                            when {
                                density < 0.35f -> mixRgb(0x342A72, 0x26868E, density / 0.35f)
                                density < 0.70f -> mixRgb(0x26868E, 0x7AD056, (density - 0.35f) / 0.35f)
                                else -> mixRgb(0x7AD056, 0xFCE248, (density - 0.70f) / 0.30f)
                            }
                        }
                        GlobeLayerMode.TECTONICS -> {
                            val plate = tectonics.plateAt(txNear, tyNear)
                            val bKind = tectonics.boundaryAt(txNear, tyNear)
                            val bInt = tectonics.boundaryIntensity[tIdx]
                            when (bKind) {
                                PlateBoundaryKind.CONVERGENT -> mixRgb(plate.colorRgb, 0xF05644, (0.35f + bInt * 0.65f))
                                PlateBoundaryKind.DIVERGENT -> mixRgb(plate.colorRgb, 0x45D6F2, (0.35f + bInt * 0.65f))
                                PlateBoundaryKind.TRANSFORM -> mixRgb(plate.colorRgb, 0xF4C84A, (0.28f + bInt * 0.62f))
                                PlateBoundaryKind.INTERIOR -> scaleRgb(plate.colorRgb, 0.88f + hNorm * 0.24f)
                            }
                        }
                        GlobeLayerMode.WINDS_CURRENTS -> {
                            val absLatDeg = absLat * 90f
                            val bandBase = when {
                                absLatDeg < 30f -> 0x3A9CB2 // Trade winds (westward)
                                absLatDeg < 60f -> 0xD4A848 // Westerlies (eastward)
                                else -> 0x72A8DC            // Polar easterlies
                            }
                            val flowRipple = ((sin(u * 48f + (if (absLatDeg in 30f..60f) -v else v) * 28f)) * 0.5f + 0.5f)
                            val chevron = if (flowRipple > 0.82f) 0xF8F4D8 else scaleRgb(bandBase, 0.72f + rainShadow * 0.38f)
                            mixRgb(scaleRgb(bandBase, 0.76f + hNorm * 0.22f), chevron, if (flowRipple > 0.82f) 0.48f else 0.16f)
                        }
                        GlobeLayerMode.FACTIONS -> {
                            val facIdx = (((ownerId.toInt() and 0x7FFF).toLong() + (seedInt.toLong() and 0x7FFFFFFFL)) % factionPalette.size).toInt()
                            val fColor = factionPalette[facIdx]
                            val lId = atlas.regionIdAt(axNear - 1, ayNear)
                            val rId = atlas.regionIdAt(axNear + 1, ayNear)
                            val uId = atlas.regionIdAt(axNear, (ayNear - 1).coerceAtLeast(0))
                            val dId = atlas.regionIdAt(axNear, (ayNear + 1).coerceAtMost(ah - 1))
                            if (lId != ownerId || rId != ownerId || uId != ownerId || dId != ownerId) {
                                0xF7F1D8
                            } else {
                                scaleRgb(fColor, 0.82f + hNorm * 0.30f)
                            }
                        }
                        GlobeLayerMode.CAMPAIGN_PROGRESS -> {
                            val regHash = (((ownerId.toInt() * 1103515245 + seedInt) ushr 16) and 0x7FFFFFFF) % 100
                            val tint = when {
                                regHash < 38 -> 0x3CB868 // Cleared / explored emerald
                                regHash < 70 -> 0xE6B948 // Active frontier gold
                                else -> 0x45536E         // Uncharted slate
                            }
                            scaleRgb(tint, 0.86f + hNorm * 0.24f)
                        }
                    }
                    // Subtle warm coastal shelf tint on land borders
                    if (hNorm < 0.012f && layerMode == GlobeLayerMode.BIOMES) {
                        lc = mixRgb(lc, colSand, 0.35f)
                    }
                    col = lc
                }

                val hByte = (elev * 255f).toInt().coerceIn(0, 255)
                val themeCol = if (darkTheme) scaleRgb(col, 0.94f) else col
                albedoHeight[outIdx] = (hByte shl 24) or themeCol
            }
        }

        // Stamp glowing night-side amber city/harbor clusters & coastal sprawl (skipped when reusing normal map)
        fun stampCity(lightsBuf: ByteArray, cx: Int, cy: Int, radius: Int, peak: Int) {
            for (dy in -radius..radius) {
                val wy = (cy + dy).coerceIn(0, h - 1)
                for (dx in -radius..radius) {
                    val d2 = dx * dx + dy * dy
                    if (d2 > radius * radius) continue
                    val wx = ((cx + dx) % w + w) % w
                    val idx = wy * w + wx
                    if (waterMask[idx]) continue
                    val fall = (1f - sqrt(d2.toFloat()) / (radius + 0.5f))
                    val sparkle = 0.65f + hash2(wx, wy, seedInt xor 0xBEEF) * 0.55f
                    val valAmt = (peak * fall * fall * sparkle).toInt().coerceIn(0, 255)
                    val cur = lightsBuf[idx].toInt() and 0xFF
                    if (valAmt > cur) lightsBuf[idx] = valAmt.toByte()
                }
            }
        }

        val orderedRegions = atlas.regions.sortedBy { it.regionId }
        val worldRegionByOrder = world.regions.associateBy { it.orderIndex }
        val placements = ArrayList<PlanetRegionPlacement>(atlas.regions.size)
        val pinsByRegion = if (!reuseNormal) world.pins.groupBy { it.regionId } else emptyMap()

        orderedRegions.forEachIndexed { idx, pr ->
            val mappedWorldRegion = worldRegionByOrder[pr.regionId - 1]
                ?: if (world.regions.isNotEmpty()) {
                    world.regions[((pr.regionId - 1).coerceAtLeast(0)) % world.regions.size]
                } else null
            val targetId = mappedWorldRegion?.id ?: world.regions.firstOrNull()?.id.orEmpty()
            val displayName = mappedWorldRegion?.name ?: pr.name
            val tint = if (darkTheme) pr.darkTintArgb else pr.lightTintArgb
            placements.add(
                PlanetRegionPlacement(
                    regionId = targetId,
                    numericRegionId = pr.regionId,
                    regionName = displayName,
                    coord = pr.anchorCoord,
                    spanLonDeg = 28f,
                    spanLatDeg = 20f,
                    tier = pr.tier,
                    tintArgb = tint
                )
            )
            if (nightLights != null) {
                // Primary harbor & capital metropolitan glow
                val lx = (((pr.port.lonDeg + 180f) / 360f) * w).toInt()
                val ly = (((90f - pr.port.latDeg) / 180f) * h).toInt()
                stampCity(nightLights, lx, ly, (w / 100).coerceAtLeast(4), 255)

                val ax = (((pr.anchorCoord.lonDeg + 180f) / 360f) * w).toInt()
                val ay = (((90f - pr.anchorCoord.latDeg) / 180f) * h).toInt()
                stampCity(nightLights, ax, ay, (w / 110).coerceAtLeast(3), 240)

                // Secondary highway satellite towns
                val count = (pinsByRegion[mappedWorldRegion?.id].orEmpty().size).coerceIn(3, 8)
                for (s in 0 until count) {
                    val ang = s * 1.13f + idx * 0.7f
                    val dist = (w / 64f) * (0.6f + hash2(s, idx, seedInt) * 1.4f)
                    val sx = (ax + cos(ang) * dist).toInt()
                    val sy = (ay + sin(ang) * dist * 0.75f).toInt()
                    stampCity(nightLights, sx, sy, 3, 210)
                }
            }
        }

        // Pass 2: Analytical Sobel tangent-space normals + water specular mask + night lights (skipped if geo unchanged!)
        if (!reuseNormal && nightLights != null) {
            val normalStrength = 7.5f
            for (py in 0 until h) {
                onRow?.invoke(py)
                val yUp = (py - 1).coerceAtLeast(0) * w
                val yMid = py * w
                val yDn = (py + 1).coerceAtMost(h - 1) * w
                for (px in 0 until w) {
                    val xL = (px - 1 + w) % w
                    val xR = (px + 1) % w
                    val idx = yMid + px

                    val isWater = waterMask[idx]
                    val nx: Float
                    val ny: Float
                    if (isWater) {
                        val u = (px + 0.5f) / w
                        val v = (py + 0.5f) / h
                        val rip = (wrapValueNoise(u * 64f, v * 32f, 64, seedInt xor 0x333) - 0.5f) * 0.06f
                        nx = rip
                        ny = -rip * 0.6f
                    } else {
                        val tl = heightField[yUp + xL]; val tc = heightField[yUp + px]; val tr = heightField[yUp + xR]
                        val ml = heightField[yMid + xL]; val mr = heightField[yMid + xR]
                        val bl = heightField[yDn + xL]; val bc = heightField[yDn + px]; val br = heightField[yDn + xR]
                        val gx = ((tr + 2f * mr + br) - (tl + 2f * ml + bl)) * normalStrength
                        val gy = ((bl + 2f * bc + br) - (tl + 2f * tc + tr)) * normalStrength
                        val invLen = 1f / sqrt(gx * gx + gy * gy + 1f)
                        nx = (-gx * invLen).coerceIn(-1f, 1f)
                        ny = (gy * invLen).coerceIn(-1f, 1f)
                    }

                    val rByte = (nx * 127f + 128f).toInt().coerceIn(0, 255)
                    val gByte = (ny * 127f + 128f).toInt().coerceIn(0, 255)
                    val specByte = if (isWater) {
                        val depth = (sea - heightField[idx]).coerceAtLeast(0f)
                        (190 + (depth * 240f).toInt()).coerceIn(170, 255)
                    } else 0
                    val lightByte = nightLights[idx].toInt() and 0xFF
                    normalWaterLight[idx] = (lightByte shl 24) or (rByte shl 16) or (gByte shl 8) or specByte
                }
            }
            cachedNormal = geoKey to normalWaterLight
        }

        // Pass 3: Seamless domain-warped cyclonic FBM cloud map (skipped if seed+density unchanged!)
        val clouds: ByteArray
        if (cloudSnap != null) {
            clouds = cloudSnap
        } else {
            val cloudDensity = (atlas.settings.cloudDensity).coerceIn(0.1f, 1.0f)
            val baked = ByteArray(CLOUD_W * CLOUD_H)
            for (cy in 0 until CLOUD_H) {
                onRow?.invoke(cy)
                val v = (cy + 0.5f) / CLOUD_H
                val latRad = ((0.5f - v) * PI).toFloat()
                val band = 0.08f * sin(abs(latRad) * 3.0f)
                val rowOff = cy * CLOUD_W
                for (cx in 0 until CLOUD_W) {
                    val u = (cx + 0.5f) / CLOUD_W
                    val wx = wrapValueNoise(u * 6f, v * 3f, 6, seedInt xor 0x4455) - 0.5f
                    val wy = wrapValueNoise(u * 6f + 2.3f, v * 3f + 1.1f, 6, seedInt xor 0x6677) - 0.5f
                    val wu = u + wx * 0.09f
                    val wv = (v + wy * 0.07f).coerceIn(0f, 1f)
                    val f0 = wrapValueNoise(wu * 8f, wv * 4f, 8, seedInt xor 0xC10D)
                    val f1 = wrapValueNoise(wu * 16f, wv * 8f, 16, seedInt xor 0xD21E)
                    val f2 = wrapValueNoise(wu * 32f, wv * 16f, 32, seedInt xor 0xE32F)
                    val f3 = wrapValueNoise(wu * 64f, wv * 32f, 64, seedInt xor 0xF430)
                    val fbm = f0 * 0.48f + f1 * 0.27f + f2 * 0.16f + f3 * 0.09f + band
                    val threshold = 0.62f - cloudDensity * 0.22f
                    val alpha = clamp01((fbm - threshold) / 0.26f)
                    val smooth = alpha * alpha * (3f - 2f * alpha)
                    baked[rowOff + cx] = (smooth * 255f).toInt().coerceIn(0, 255).toByte()
                }
            }
            clouds = baked
            cachedCloud = cloudDensityKey to baked
        }

        // Reuse exact regionIdMap when world layout is unchanged
        val pickMap = pickSnap ?: atlas.regionIdMap.copyOf().also {
            cachedPick = pickKey to it
        }

        synchronized(scratchLock) {
            if (trimEpoch == acquiredEpoch) {
                scratchHeight = heightField
                scratchWater = waterMask
                if (nightLights != null) scratchLights = nightLights
            }
        }

        return HdPlanetTextureBundle(
            worldId = world.id,
            layerMode = layerMode,
            darkTheme = darkTheme,
            width = w,
            height = h,
            albedoHeightArgb = albedoHeight,
            normalWaterLightArgb = normalWaterLight,
            cloudWidth = CLOUD_W,
            cloudHeight = CLOUD_H,
            cloudAlpha = clouds,
            pickWidth = aw,
            pickHeight = ah,
            regionIdMap = pickMap,
            placements = placements,
            planetaryAtlas = atlas,
            settingsHash = "${world.id}_${world.seed}_${atlas.settings.shareCode()}_${atlas.settings.splitSuperContinents}_${layerMode.name}_${darkTheme}_${pinsSig}_${w}x${h}",
            normalHash = geoKey,
            cloudHash = cloudDensityKey,
            pickHash = pickKey
        )
    }

    /** Generates a crisp deterministic cratered Moon texture (albedo RGB + normal relief in A). */
    fun bakeMoonTexture(seed: Long): IntArray {
        val w = MOON_W
        val h = MOON_H
        val out = IntArray(w * h)
        val s = (seed xor 0x4D004E5AL).toInt()
        // Pre-seed 18 dramatic impact craters
        val cx = FloatArray(18) { hash2(it, 1, s) }
        val cy = FloatArray(18) { 0.14f + hash2(it, 2, s) * 0.72f }
        val cr = FloatArray(18) { 0.03f + hash2(it, 3, s) * 0.085f }

        for (py in 0 until h) {
            val v = (py + 0.5f) / h
            val rowOff = py * w
            for (px in 0 until w) {
                val u = (px + 0.5f) / w
                // Lunar maria (dark basalt basins) + regolith noise
                val maria = wrapValueNoise(u * 4f, v * 2f, 4, s xor 0x111)
                val mid = wrapValueNoise(u * 12f, v * 6f, 12, s xor 0x222)
                val fine = wrapValueNoise(u * 32f, v * 16f, 32, s xor 0x333)
                var lum = 0.54f + (maria - 0.5f) * 0.36f + (mid - 0.5f) * 0.18f + (fine - 0.5f) * 0.08f
                var hVal = 0.5f + (mid - 0.5f) * 0.25f

                for (i in 0 until 18) {
                    var du = u - cx[i]
                    if (du > 0.5f) du -= 1f
                    if (du < -0.5f) du += 1f
                    val dv = (v - cy[i]) * 0.65f
                    val dist = sqrt(du * du + dv * dv) / cr[i]
                    if (dist < 1.25f) {
                        if (dist < 0.80f) {
                            // Crater bowl floor
                            val bowl = 1f - dist / 0.80f
                            lum -= 0.10f * bowl
                            hVal -= 0.28f * bowl
                        } else {
                            // Bright raised crater rim
                            val rim = 1f - abs(dist - 0.96f) / 0.28f
                            val rimPos = rim.coerceAtLeast(0f)
                            lum += 0.14f * rimPos
                            hVal += 0.24f * rimPos
                        }
                    }
                }
                val r = (lum * 224f).toInt().coerceIn(36, 240)
                val g = (lum * 220f).toInt().coerceIn(36, 236)
                val b = (lum * 212f).toInt().coerceIn(38, 228)
                val a = (hVal * 255f).toInt().coerceIn(0, 255)
                out[rowOff + px] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }
}
