package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin (zero Android imports) Planetary World Atlas Renderer & Zero-Trig LUT Engine.
 *
 * Performance upgrades:
 * - Pre-baked orthographic SphereNormal LUT (zero sqrt() per frame).
 * - Pre-baked 1025-entry asin() LUT & fast polynomial atan2() (zero transcendental trig per pixel!).
 * - Zero heap allocations inside renderGlobeFrame().
 * - Supports connected PlanetaryAtlas regionIdMap textures (100% land coverage, O(1) tap picking!).
 * - Atmospheric rim glow, amber twilight scattering band, ocean specular glint, cloud shadows,
 *   selected-region crisp border outlining, and foreign-region dimming.
 */
enum class PlanetCameraPreset(val label: String, val pitchDeg: Float) {
    EQUATOR("Equator", 8f),
    NORTH_POLE("N Pole", 74f),
    SOUTH_POLE("S Pole", -74f)
}

enum class GlobeLayerMode(val label: String, val shortLabel: String) {
    BIOMES("Biomes", "Biomes"),
    RELIEF("Elevation Relief", "Relief"),
    TEMPERATURE("Temperature Belts", "Temp"),
    RAINFALL("Rainfall & Wind", "Rain"),
    BORDERS("Region Borders", "Borders"),
    SPAWN_HEAT("Spawn Density", "Spawns"),
    TECTONICS("Tectonic Plates", "Plates"),
    WINDS_CURRENTS("Winds & Currents", "Winds"),
    FACTIONS("Faction Realms", "Factions"),
    CAMPAIGN_PROGRESS("Campaign Progress", "Run")
}

data class PlanetCoord(val latDeg: Float, val lonDeg: Float)

data class PlanetRegionPlacement(
    val regionId: String,
    val numericRegionId: Short = 0,
    val regionName: String,
    val coord: PlanetCoord,
    val spanLonDeg: Float,
    val spanLatDeg: Float,
    val tier: PlanetaryRegionTier = PlanetaryRegionTier.CONTINENT,
    val tintArgb: Int = 0xFFE11D48.toInt()
)

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val zDepth: Float,
    val visible: Boolean
)

/** Flat primitive planetary buffers (~192 KB per world). */
class PlanetTexture(
    val worldId: String,
    val width: Int,
    val height: Int,
    val terrainArgb: IntArray,
    val nightLights: ByteArray,
    val clouds: ByteArray,
    val regionIdMap: ShortArray,
    val isWaterMask: BooleanArray,
    val isCoastWater: BooleanArray,
    val placements: List<PlanetRegionPlacement>,
    val planetaryAtlas: PlanetaryAtlas? = null
) {
    val approxBytes: Int
        get() = terrainArgb.size * 4 + nightLights.size + clouds.size + regionIdMap.size * 2 + isWaterMask.size + isCoastWater.size
}

/** Pre-baked orthographic sphere normal LUT — eliminates sqrt & bounds checks inside spin loops! */
class PlanetSphereLut(val diameter: Int) {
    val radius: Float = diameter * 0.5f
    val pixelIndices: IntArray
    val nx: FloatArray
    val ny: FloatArray
    val nz: FloatArray
    val count: Int

    init {
        val max = diameter * diameter
        val tmpIdx = IntArray(max)
        val tmpX = FloatArray(max)
        val tmpY = FloatArray(max)
        val tmpZ = FloatArray(max)
        val invR = 1f / radius.coerceAtLeast(1f)
        var n = 0
        for (py in 0 until diameter) {
            val y = (py + 0.5f - radius) * invR
            val y2 = y * y
            for (px in 0 until diameter) {
                val x = (px + 0.5f - radius) * invR
                val r2 = x * x + y2
                if (r2 <= 1f) {
                    tmpIdx[n] = py * diameter + px
                    tmpX[n] = x
                    tmpY[n] = y
                    tmpZ[n] = sqrt((1f - r2).coerceAtLeast(0f))
                    n++
                }
            }
        }
        count = n
        pixelIndices = tmpIdx.copyOf(n)
        nx = tmpX.copyOf(n)
        ny = tmpY.copyOf(n)
        nz = tmpZ.copyOf(n)
    }

    val approxBytes: Int get() = pixelIndices.size * 16
}

object PlanetAtlasEngine {
    const val TEX_W = 256
    const val TEX_H = 128

    // Pre-baked 1025-entry asin(y) normalized to [0..1] equirectangular V coordinate (zero asin per pixel!)
    private val vFromWyLut = FloatArray(1025) { idx ->
        val wy = (idx / 512f - 1f).coerceIn(-1f, 1f)
        (0.5f - (asin(wy) / PI).toFloat()).coerceIn(0f, 0.9999f)
    }

    /** Branch-light rational approximation for u = 0.5 + atan2(x, z)/(2*PI) in [0, 1). Max err < 0.0006. */
    private fun fastUFromXZ(x: Float, z: Float): Float {
        val ax = abs(x)
        val az = abs(z)
        val mn = if (ax < az) ax else az
        val mx = if (ax > az) ax else az
        if (mx < 1e-6f) return 0.5f
        val a = mn / mx
        val s = a * a
        var r = ((-0.0464964749f * s + 0.15931422f) * s - 0.327622764f) * s * a + a
        if (az < ax) r = 1.57079637f - r
        if (z < 0f) r = 3.14159274f - r
        if (x < 0f) r = -r
        var u = 0.5f + r * 0.15915494f
        if (u < 0f) u += 1f
        if (u >= 1f) u -= 1f
        return u
    }

    private val lutCacheLock = Any()
    private val lutCache = HashMap<Int, PlanetSphereLut>(4)
    private val texCache = HashMap<String, PlanetTexture>(4)
    private val planetaryCache = HashMap<String, PlanetaryAtlas>(3)

    fun getOrBuildLut(diameter: Int): PlanetSphereLut {
        val clamped = diameter.coerceIn(64, 256)
        synchronized(lutCacheLock) {
            lutCache[clamped]?.let { return it }
            val built = PlanetSphereLut(clamped)
            lutCache[clamped] = built
            return built
        }
    }

    fun getOrBuildPlanetaryAtlas(
        world: TtrpgWorld,
        settingsOverride: PlanetarySettings? = null
    ): PlanetaryAtlas {
        val effSettings = settingsOverride?.copy(
            generatorVersion = PlanetaryWorldEngine.GENERATOR_VERSION,
            width = TEX_W,
            height = TEX_H
        ) ?: PlanetarySettings(
            generatorVersion = PlanetaryWorldEngine.GENERATOR_VERSION,
            seed = world.seed,
            width = TEX_W,
            height = TEX_H,
            seaLevel = 0.50f,
            axialTiltDeg = 23.4f,
            continentCount = world.regions.size.coerceIn(2, 6),
            splitSuperContinents = true
        )
        val key = "${world.id}_${effSettings.shareCode()}_${TEX_W}x${TEX_H}"
        synchronized(lutCacheLock) {
            planetaryCache[key]?.let { return it }
        }
        val built = PlanetaryWorldEngine.generate(effSettings)
        synchronized(lutCacheLock) {
            if (planetaryCache.size >= 3) planetaryCache.clear()
            planetaryCache[key] = built
        }
        return built
    }

    fun getOrBuildTexture(
        world: TtrpgWorld,
        darkTheme: Boolean = false,
        layerMode: GlobeLayerMode = GlobeLayerMode.BIOMES,
        settingsOverride: PlanetarySettings? = null
    ): PlanetTexture {
        val sKey = settingsOverride?.shareCode() ?: "default"
        val key = "${world.id}_${world.seed}_${world.regions.size}_${world.pins.size}_${darkTheme}_${layerMode.name}_$sKey"
        synchronized(lutCacheLock) {
            texCache[key]?.let { return it }
        }
        val built = bakePlanetTexture(world, darkTheme, layerMode, settingsOverride)
        synchronized(lutCacheLock) {
            if (texCache.size >= 4) texCache.clear()
            texCache[key] = built
        }
        return built
    }

    fun trimCaches() {
        synchronized(lutCacheLock) {
            texCache.clear()
            planetaryCache.clear()
            if (lutCache.size > 2) lutCache.clear()
        }
    }

    /** Assigns balanced, climate-accurate planetary (lat, lon) coordinates to every region. */
    fun placeRegionsOnPlanet(world: TtrpgWorld): List<PlanetRegionPlacement> {
        val count = world.regions.size.coerceAtLeast(1)
        val out = ArrayList<PlanetRegionPlacement>(count)
        for (i in world.regions.indices) {
            val r = world.regions[i]
            val spreadLon = ((i * 360f) / count) - 180f + (180f / count)
            val jitter = ((DsPixelPalettes.hash256(i, 17, world.seed) - 128) / 128f) * 14f
            val baseLat = when (r.climate) {
                RegionClimateBias.ALPINE -> if (i % 2 == 0) 48f else -46f
                RegionClimateBias.TROPICAL -> if (i % 2 == 0) 8f else -10f
                RegionClimateBias.ARID -> if (i % 2 == 0) 24f else -24f
                RegionClimateBias.VOLCANIC -> if (i % 2 == 0) 20f else -28f
                RegionClimateBias.ARCHIPELAGO -> if (i % 2 == 0) -14f else 16f
                RegionClimateBias.TEMPERATE -> if (i % 2 == 0) 34f else -32f
            }
            val lat = (baseLat + jitter * 0.45f).coerceIn(-58f, 58f)
            val lon = wrapLon(spreadLon + jitter)
            out += PlanetRegionPlacement(
                regionId = r.id,
                numericRegionId = (i + 1).toShort(),
                regionName = r.name,
                coord = PlanetCoord(lat, lon),
                spanLonDeg = (r.width * 0.92f).coerceIn(38f, 68f),
                spanLatDeg = (r.height * 0.92f).coerceIn(28f, 50f)
            )
        }
        return out
    }

    fun wrapLon(lonDeg: Float): Float {
        var x = lonDeg
        while (x > 180f) x -= 360f
        while (x < -180f) x += 360f
        return x
    }

    /** Axial tilt in degrees shifting the solar declination by season. */
    fun axialTiltForSeason(season: WorldSeason): Float = when (season) {
        WorldSeason.SPRING -> 0f
        WorldSeason.SUMMER -> 23.4f
        WorldSeason.AUTUMN -> 0f
        WorldSeason.WINTER -> -23.4f
    }

    /**
     * Bakes a razor-sharp native 1:1 256×128 equirectangular planetary texture with:
     * - NW directional elevation hillshading (relief normals)
     * - 5-stop bathymetric ocean shelf + precomputed coastal water foam mask
     * - Crisp 1px coastline dark rim & neighbor-distinct border emphasis
     * - Rich cartographic palettes across all 6 GlobeLayerMode overlays
     * - Multi-pixel glowing amber port/capital light clusters
     */
    fun bakePlanetTexture(
        world: TtrpgWorld,
        darkTheme: Boolean = false,
        layerMode: GlobeLayerMode = GlobeLayerMode.BIOMES,
        settingsOverride: PlanetarySettings? = null,
        factionInfluenceByRegion: Map<String, Int>? = null,
        clearedGymsByRegion: Map<String, Float>? = null
    ): PlanetTexture {
        val atlas = getOrBuildPlanetaryAtlas(world, settingsOverride)
        val w = TEX_W
        val h = TEX_H
        val terrain = IntArray(w * h)
        val lights = ByteArray(w * h)
        val clouds = ByteArray(w * h)
        val regMap = ShortArray(w * h)
        val waterMask = BooleanArray(w * h)
        val coastMask = BooleanArray(w * h)

        val seaTrench = DsPixelPalettes.rgb(9, 34, 74)
        val seaAbyss = DsPixelPalettes.rgb(16, 62, 114)
        val seaDeep = DsPixelPalettes.rgb(26, 98, 156)
        val seaShelf = DsPixelPalettes.rgb(44, 148, 194)
        val seaReef = DsPixelPalettes.rgb(88, 206, 224)
        val coastOutlineDark = DsPixelPalettes.rgb(18, 42, 68)
        val borderLight = DsPixelPalettes.rgb(252, 248, 228)
        val iceCapCol = DsPixelPalettes.rgb(228, 242, 252)

        val atlasRegById = atlas.regions.associateBy { it.regionId }
        val sea = atlas.settings.seaLevel
        val tec = if (layerMode == GlobeLayerMode.TECTONICS) TectonicPlanetEngine.getOrBuild(world.seed) else null
        val worldRegionByOrder = world.regions.associateBy { it.orderIndex }
        val worldRegionIdByNumeric: Map<Short, String> = atlas.regions.associate { pr ->
            val mapped = worldRegionByOrder[pr.regionId - 1]
                ?: if (world.regions.isNotEmpty()) {
                    world.regions[((pr.regionId - 1).coerceAtLeast(0)) % world.regions.size]
                } else null
            pr.regionId to (mapped?.id.orEmpty())
        }

        for (py in 0 until h) {
            val ay = if (atlas.height == h) py else ((py * atlas.height) / h).coerceIn(0, atlas.height - 1)
            val latRad = ((0.5f - (py + 0.5f) / h) * PI).toFloat()
            val absLat = abs(latRad) / (PI.toFloat() * 0.5f)
            val band = abs(sin(latRad * 3.0f))
            val rowOff = py * w
            for (px in 0 until w) {
                val ax = if (atlas.width == w) px else ((px * atlas.width) / w).coerceIn(0, atlas.width - 1)
                val aIdx = ay * atlas.width + ax
                val elev = atlas.elevation[aIdx]
                val temp = atlas.temperature[aIdx]
                val moist = atlas.moisture[aIdx]
                val rId = atlas.regionIdMap[aIdx]
                val isSea = rId.toInt() == 0
                val outIdx = rowOff + px
                regMap[outIdx] = rId
                waterMask[outIdx] = isSea

                val rLeft = atlas.regionIdAt(ax - 1, ay)
                val rRight = atlas.regionIdAt(ax + 1, ay)
                val rUp = if (ay > 0) atlas.regionIdAt(ax, ay - 1) else rId
                val rDown = if (ay + 1 < atlas.height) atlas.regionIdAt(ax, ay + 1) else rId
                val touchesLand = rLeft > 0 || rRight > 0 || rUp > 0 || rDown > 0
                val touchesSea = rLeft.toInt() == 0 || rRight.toInt() == 0 || rUp.toInt() == 0 || rDown.toInt() == 0

                if (isSea && touchesLand) coastMask[outIdx] = true

                // NW directional hillshade gradient from elevation neighbors
                val eW = atlas.elevation[ay * atlas.width + ((ax - 1 + atlas.width) % atlas.width)]
                val eE = atlas.elevation[ay * atlas.width + ((ax + 1) % atlas.width)]
                val eN = atlas.elevation[(ay - 1).coerceAtLeast(0) * atlas.width + ax]
                val eS = atlas.elevation[(ay + 1).coerceAtMost(atlas.height - 1) * atlas.width + ax]
                val slope = ((eW - eE) + (eN - eS)) * 2.8f
                val hillShade = (1.0f + slope.coerceIn(-0.26f, 0.28f))

                val rawCol = if (isSea) {
                    val depth = sea - elev
                    var oc = when {
                        depth > 0.26f -> seaTrench
                        depth > 0.16f -> seaAbyss
                        depth > 0.08f -> seaDeep
                        depth > 0.03f -> seaShelf
                        else -> seaReef
                    }
                    // Subtle Bayer-dithered bathymetry texture & crisp shoreline contour
                    if (DsPixelPalettes.bayer2x2(px, py) == 0 && depth > 0.05f && depth < 0.09f) {
                        oc = DsPixelPalettes.blend(oc, seaShelf, 0.35f)
                    }
                    if (touchesLand && layerMode == GlobeLayerMode.BIOMES) {
                        oc = DsPixelPalettes.blend(oc, seaReef, 0.45f)
                    }
                    // Subtle polar ice shelves near extreme latitudes in cold worlds
                    if (layerMode == GlobeLayerMode.BIOMES && absLat > (if (atlas.settings.polarIceWorld) 0.62f else 0.87f)) {
                        oc = DsPixelPalettes.blend(oc, iceCapCol, if (absLat > 0.92f) 0.90f else 0.62f)
                    }
                    oc
                } else {
                    val biome = TtrpgBiome.fromId(atlas.biomeIds[aIdx])
                    val owner = atlasRegById[rId]
                    var lc = when (layerMode) {
                        GlobeLayerMode.BIOMES -> {
                            val base = biome.dayColorArgb.toInt()
                            val elevBoost = 0.90f + ((elev - sea) * 0.56f).coerceIn(0f, 0.26f)
                            val shaded = DsPixelPalettes.shade(base, elevBoost * hillShade)
                            // Snow-dust highest peaks for unmistakable relief
                            if (elev > 0.83f) DsPixelPalettes.blend(shaded, iceCapCol, 0.72f) else shaded
                        }
                        GlobeLayerMode.RELIEF -> {
                            // Hypsometric cartographic ramp: lowland green -> ochre -> sienna -> peak white
                            val t = ((elev - sea) / (1f - sea).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                            val base = when {
                                t < 0.25f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(54, 148, 86), DsPixelPalettes.rgb(164, 198, 92), t / 0.25f)
                                t < 0.55f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(164, 198, 92), DsPixelPalettes.rgb(208, 138, 72), (t - 0.25f) / 0.30f)
                                t < 0.80f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(208, 138, 72), DsPixelPalettes.rgb(166, 74, 58), (t - 0.55f) / 0.25f)
                                else -> DsPixelPalettes.blend(DsPixelPalettes.rgb(166, 74, 58), DsPixelPalettes.rgb(246, 248, 252), (t - 0.80f) / 0.20f)
                            }
                            DsPixelPalettes.shade(base, hillShade)
                        }
                        GlobeLayerMode.TEMPERATURE -> {
                            // Diverging arctic-blue -> teal -> warm-amber -> equatorial-coral
                            val base = when {
                                temp < 0.33f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(56, 122, 232), DsPixelPalettes.rgb(74, 198, 214), temp / 0.33f)
                                temp < 0.66f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(74, 198, 214), DsPixelPalettes.rgb(244, 206, 88), (temp - 0.33f) / 0.33f)
                                else -> DsPixelPalettes.blend(DsPixelPalettes.rgb(244, 206, 88), DsPixelPalettes.rgb(232, 84, 62), (temp - 0.66f) / 0.34f)
                            }
                            DsPixelPalettes.shade(base, 0.94f + (hillShade - 1f) * 0.4f)
                        }
                        GlobeLayerMode.RAINFALL -> {
                            // Arid sandstone -> sage -> coastal blue -> deep monsoon indigo
                            val base = when {
                                moist < 0.35f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(214, 178, 108), DsPixelPalettes.rgb(104, 184, 148), moist / 0.35f)
                                moist < 0.70f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(104, 184, 148), DsPixelPalettes.rgb(44, 142, 208), (moist - 0.35f) / 0.35f)
                                else -> DsPixelPalettes.blend(DsPixelPalettes.rgb(44, 142, 208), DsPixelPalettes.rgb(28, 72, 168), (moist - 0.70f) / 0.30f)
                            }
                            DsPixelPalettes.shade(base, 0.94f + (hillShade - 1f) * 0.4f)
                        }
                        GlobeLayerMode.BORDERS -> {
                            val tint = owner?.let { if (darkTheme) it.darkTintArgb else it.lightTintArgb } ?: biome.dayColorArgb.toInt()
                            DsPixelPalettes.shade(tint, 0.92f + (hillShade - 1f) * 0.45f)
                        }
                        GlobeLayerMode.SPAWN_HEAT -> {
                            // Viridis-inspired density gradient: deep slate -> teal -> lime -> bright gold
                            val d = (moist * 0.58f + (1f - abs(elev - 0.58f)) * 0.42f).coerceIn(0f, 1f)
                            val base = when {
                                d < 0.35f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(52, 42, 114), DsPixelPalettes.rgb(38, 134, 142), d / 0.35f)
                                d < 0.70f -> DsPixelPalettes.blend(DsPixelPalettes.rgb(38, 134, 142), DsPixelPalettes.rgb(122, 208, 86), (d - 0.35f) / 0.35f)
                                else -> DsPixelPalettes.blend(DsPixelPalettes.rgb(122, 208, 86), DsPixelPalettes.rgb(252, 226, 72), (d - 0.70f) / 0.30f)
                            }
                            DsPixelPalettes.shade(base, 0.95f + (hillShade - 1f) * 0.3f)
                        }
                        GlobeLayerMode.TECTONICS -> {
                            val t = tec ?: error("Tectonic field missing for TECTONICS layer")
                            val tx = (px * t.width / w).coerceIn(0, t.width - 1)
                            val ty = (py * t.height / h).coerceIn(0, t.height - 1)
                            val tIdx = ty * t.width + tx
                            val plate = t.plates.getOrElse(t.plateIdGrid[tIdx].toInt() and 0xFF) { t.plates.first() }
                            val bKind = t.boundaryAt(tx, ty)
                            val base = when (bKind) {
                                PlateBoundaryKind.CONVERGENT -> DsPixelPalettes.rgb(240, 86, 68)
                                PlateBoundaryKind.DIVERGENT -> DsPixelPalettes.rgb(69, 214, 242)
                                PlateBoundaryKind.TRANSFORM -> DsPixelPalettes.rgb(244, 200, 74)
                                PlateBoundaryKind.INTERIOR -> plate.colorRgb
                            }
                            DsPixelPalettes.shade(base, 0.90f + (hillShade - 1f) * 0.35f)
                        }
                        GlobeLayerMode.WINDS_CURRENTS -> {
                            val base = when {
                                absLat < 0.33f -> DsPixelPalettes.rgb(58, 156, 178)
                                absLat < 0.66f -> DsPixelPalettes.rgb(212, 168, 72)
                                else -> DsPixelPalettes.rgb(114, 168, 220)
                            }
                            DsPixelPalettes.shade(base, 0.92f + (hillShade - 1f) * 0.25f)
                        }
                        GlobeLayerMode.FACTIONS -> {
                            val pal = intArrayOf(
                                DsPixelPalettes.rgb(200, 75, 75),
                                DsPixelPalettes.rgb(61, 122, 184),
                                DsPixelPalettes.rgb(78, 154, 90),
                                DsPixelPalettes.rgb(201, 152, 58)
                            )
                            val regKey = worldRegionIdByNumeric[rId]
                            val realFac = if (regKey != null && factionInfluenceByRegion != null) {
                                factionInfluenceByRegion[regKey]
                            } else null
                            val facIdx = if (realFac != null) {
                                ((realFac % pal.size) + pal.size) % pal.size
                            } else {
                                (rId.toInt() and 0x7FFF) % pal.size
                            }
                            val base = pal[facIdx]
                            DsPixelPalettes.shade(base, 0.90f + (hillShade - 1f) * 0.35f)
                        }
                        GlobeLayerMode.CAMPAIGN_PROGRESS -> {
                            val regKey = worldRegionIdByNumeric[rId]
                            val realProgress = if (regKey != null && clearedGymsByRegion != null) {
                                clearedGymsByRegion[regKey]
                            } else null
                            val base = if (realProgress != null) {
                                val p = realProgress.coerceIn(0f, 1f)
                                when {
                                    p >= 0.99f -> DsPixelPalettes.rgb(60, 184, 104)
                                    p >= 0.50f -> DsPixelPalettes.rgb(122, 204, 86)
                                    p > 0.01f -> DsPixelPalettes.rgb(230, 185, 72)
                                    else -> DsPixelPalettes.rgb(69, 83, 110)
                                }
                            } else {
                                val mod = (rId.toInt() and 0x7FFF) % 3
                                when (mod) {
                                    0 -> DsPixelPalettes.rgb(60, 184, 104)
                                    1 -> DsPixelPalettes.rgb(230, 185, 72)
                                    else -> DsPixelPalettes.rgb(69, 83, 110)
                                }
                            }
                            DsPixelPalettes.shade(base, 0.90f + (hillShade - 1f) * 0.3f)
                        }
                    }

                    // Crisp 1px coastline outline & political region borders
                    if (touchesSea) {
                        lc = DsPixelPalettes.blend(lc, coastOutlineDark, 0.42f)
                    } else if (layerMode == GlobeLayerMode.BORDERS) {
                        val regBorder = rLeft != rId || rRight != rId || rUp != rId || rDown != rId
                        if (regBorder) lc = borderLight
                    }
                    lc
                }
                terrain[outIdx] = if (darkTheme) DsPixelPalettes.shade(rawCol, 0.88f, 0.91f, 0.97f) else rawCol

                // Layered deterministic clouds along tropical ITCZ & mid-latitude storm belts
                val cFine = DsPixelPalettes.hash256(px / 2, py / 2, world.seed xor 0xC10DL) / 255f
                val cMacro = DsPixelPalettes.hash256(px / 5, py / 4, world.seed xor 0x7711L) / 255f
                val cMix = cFine * 0.42f + cMacro * 0.58f
                val cVal = ((cMix - 0.48f + band * 0.14f) * 390f * (atlas.settings.cloudDensity * 2f)).toInt().coerceIn(0, 255)
                clouds[outIdx] = cVal.toByte()
            }
        }

        // Map real generated TtrpgRegions onto the connected planetary regions so tapping opens real tile maps!
        val placements = ArrayList<PlanetRegionPlacement>(atlas.regions.size)
        val pinsByRegion = world.pins.groupBy { it.regionId }
        val orderedPlanetRegions = atlas.regions.sortedBy { it.regionId }

        fun stampLight(cx: Int, cy: Int, peak: Int) {
            val wx = ((cx % w) + w) % w
            val wy = cy.coerceIn(0, h - 1)
            val cur = lights[wy * w + wx].toInt() and 0xFF
            if (peak > cur) lights[wy * w + wx] = peak.toByte()
            // Soft 4-neighbor amber glow halo
            val halo = (peak * 0.52f).toInt()
            val dirs = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)
            var di = 0
            while (di < dirs.size) {
                val nx = ((wx + dirs[di]) % w + w) % w
                val ny = (wy + dirs[di + 1]).coerceIn(0, h - 1)
                val ni = ny * w + nx
                if (!waterMask[ni] && halo > (lights[ni].toInt() and 0xFF)) {
                    lights[ni] = halo.toByte()
                }
                di += 2
            }
        }

        orderedPlanetRegions.forEach { pr ->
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
            // Stamp glowing amber harbor/capital light clusters
            val lx = (((pr.port.lonDeg + 180f) / 360f) * w).toInt()
            val ly = (((90f - pr.port.latDeg) / 180f) * h).toInt()
            stampLight(lx, ly, 255)
            val ax = (((pr.anchorCoord.lonDeg + 180f) / 360f) * w).toInt()
            val ay = (((90f - pr.anchorCoord.latDeg) / 180f) * h).toInt()
            stampLight(ax, ay, 240)
            if (mappedWorldRegion != null) {
                pinsByRegion[mappedWorldRegion.id].orEmpty().take(5).forEachIndexed { pIdx, _ ->
                    val ox = ax + (pIdx - 2) * 3
                    val oy = ay + ((pIdx % 2) * 2 - 1)
                    val wx = ((ox % w) + w) % w
                    val wy = oy.coerceIn(0, h - 1)
                    if (!waterMask[wy * w + wx]) stampLight(wx, wy, 220)
                }
            }
        }

        return PlanetTexture(world.id, w, h, terrain, lights, clouds, regMap, waterMask, coastMask, placements, atlas)
    }

    /**
     * Zero-allocation, zero-trig per-frame pixel-art sphere renderer writing straight into `out`.
     * Uses pre-baked SphereNormal LUT, pre-baked asin LUT, fast polynomial atan2,
     * axial-tilt solar vector, amber twilight band, ocean specular glint, cloud shadows,
     * selected-region outline + foreign dimming, and atmospheric rim halo.
     */
    fun renderGlobeFrame(
        out: IntArray,
        lut: PlanetSphereLut,
        texture: PlanetTexture,
        yawRad: Float,
        pitchRad: Float,
        sunLonRad: Float,
        season: WorldSeason,
        cloudShift: Float,
        currentShift: Float,
        showClouds: Boolean,
        showDayNight: Boolean,
        showCurrents: Boolean,
        selectedRegionId: Short = 0
    ) {
        out.fill(0)
        val texW = texture.width
        val texH = texture.height
        val terrain = texture.terrainArgb
        val lights = texture.nightLights
        val clouds = texture.clouds
        val regMap = texture.regionIdMap
        val waterMask = texture.isWaterMask

        val cosYaw = cos(yawRad)
        val sinYaw = sin(yawRad)
        val cosPitch = cos(pitchRad)
        val sinPitch = sin(pitchRad)

        val tiltRad = (axialTiltForSeason(season) * PI / 180.0).toFloat()
        val cosTilt = cos(tiltRad)
        val sinTilt = sin(tiltRad)
        val sunX = cosTilt * sin(sunLonRad)
        val sunY = sinTilt
        val sunZ = cosTilt * cos(sunLonRad)

        val cloudPxShift = (cloudShift * texW).toInt()
        val currentPxShift = (currentShift * texW).toInt()

        val nightCityColor = DsPixelPalettes.rgb(255, 214, 102)
        val twilightAmber = DsPixelPalettes.rgb(232, 128, 72)
        val rimDay = DsPixelPalettes.rgb(122, 224, 255)
        val rimNight = DsPixelPalettes.rgb(42, 78, 138)
        val cloudWhite = DsPixelPalettes.rgb(242, 248, 255)
        val currentCol = DsPixelPalettes.rgb(126, 226, 246)
        val selectOutlineCol = DsPixelPalettes.rgb(255, 245, 160)
        val diameter = lut.diameter

        val idxArr = lut.pixelIndices
        val nxArr = lut.nx
        val nyArr = lut.ny
        val nzArr = lut.nz
        val total = lut.count

        val coastMask = texture.isCoastWater
        val foamWhite = DsPixelPalettes.rgb(232, 250, 255)
        val auroraTeal = DsPixelPalettes.rgb(64, 244, 196)
        val auroraCyan = DsPixelPalettes.rgb(92, 198, 255)
        val foamTick = (currentShift * 24f).toInt()
        val auroraShift = (currentShift * 36f).toInt()

        for (i in 0 until total) {
            val dst = idxArr[i]
            val px = dst % diameter
            val py = dst / diameter
            val vx = nxArr[i]
            val vy = -nyArr[i]
            val vz = nzArr[i]

            val ry = vy * cosPitch - vz * sinPitch
            val rz1 = vy * sinPitch + vz * cosPitch
            val wx = vx * cosYaw + rz1 * sinYaw
            val wz = -vx * sinYaw + rz1 * cosYaw
            val wy = ry.coerceIn(-1f, 1f)

            // Zero transcendental trig per pixel!
            val u = fastUFromXZ(wx, wz)
            val v = vFromWyLut[((wy + 1f) * 512f).toInt().coerceIn(0, 1024)]
            val tx = (u * texW).toInt().coerceIn(0, texW - 1)
            val ty = (v * texH).toInt().coerceIn(0, texH - 1)
            val tIdx = ty * texW + tx

            var col = terrain[tIdx]
            val isWater = waterMask[tIdx]
            val cellReg = regMap[tIdx]

            // Focus dimming + crisp 1px glowing outline when a region is selected
            if (selectedRegionId > 0) {
                if (cellReg == selectedRegionId) {
                    val nbDiff = regMap[ty * texW + ((tx + 1) % texW)] != selectedRegionId ||
                        regMap[ty * texW + ((tx - 1 + texW) % texW)] != selectedRegionId ||
                        (ty > 0 && regMap[(ty - 1) * texW + tx] != selectedRegionId) ||
                        (ty + 1 < texH && regMap[(ty + 1) * texW + tx] != selectedRegionId)
                    if (nbDiff) col = selectOutlineCol
                } else {
                    col = DsPixelPalettes.shade(col, 0.54f, 0.57f, 0.66f)
                }
            }

            // Animated shoreline wave foam along coastal pixels
            if (showCurrents && coastMask[tIdx]) {
                if (((tx + ty + foamTick) and 3) == 0) {
                    col = DsPixelPalettes.blend(col, foamWhite, 0.62f)
                }
            }

            // Swirling ocean current streaks
            if (showCurrents && isWater && (ty in 52..76 || ty in 26..36 || ty in 92..102)) {
                if ((((tx + currentPxShift) and 15) in 0..4) && ((ty and 3) == 0)) {
                    col = DsPixelPalettes.blend(col, currentCol, 0.30f)
                }
            }

            // Cloud shadow offset + drifting pixel cloud layer
            if (showClouds) {
                val cShadX = ((tx + cloudPxShift - 3) % texW + texW) % texW
                val cShadY = (ty + 2).coerceIn(0, texH - 1)
                if ((clouds[cShadY * texW + cShadX].toInt() and 0xFF) > 130) {
                    col = DsPixelPalettes.shade(col, 0.78f, 0.80f, 0.86f)
                }
                val cTx = ((tx + cloudPxShift) % texW + texW) % texW
                val cVal = clouds[ty * texW + cTx].toInt() and 0xFF
                if (cVal > 118) {
                    col = DsPixelPalettes.blend(col, cloudWhite, if (cVal > 186) 0.76f else 0.42f)
                }
            }

            // Day/Night terminator with amber twilight band, polar auroras, specular ocean glint, & city lights
            val ndl = wx * sunX + wy * sunY + wz * sunZ
            if (showDayNight) {
                val bayer = (DsPixelPalettes.bayer2x2(px, py) - 1.5f) * 0.04f
                val lit = ndl + bayer
                col = when {
                    lit < -0.10f -> {
                        var nightCol = DsPixelPalettes.blend(DsPixelPalettes.shade(col, 0.30f, 0.36f, 0.62f), DsPixelPalettes.rgb(9, 16, 40), 0.40f)
                        val lightAmt = lights[tIdx].toInt() and 0xFF
                        if (lightAmt > 80) nightCol = DsPixelPalettes.blend(nightCol, nightCityColor, (lightAmt / 255f).coerceAtMost(0.95f))
                        // Subtle shimmering polar aurora ribbons on high-latitude night skies
                        val absWy = abs(wy)
                        if (absWy in 0.80f..0.95f) {
                            val ribbon = ((tx + auroraShift + (ty * 2)) and 15)
                            if (ribbon in 0..3) {
                                val aurCol = if ((ribbon and 1) == 0) auroraTeal else auroraCyan
                                nightCol = DsPixelPalettes.blend(nightCol, aurCol, 0.44f)
                            }
                        }
                        nightCol
                    }
                    lit < 0.09f -> {
                        val duskCol = DsPixelPalettes.blend(DsPixelPalettes.shade(col, 0.74f, 0.58f, 0.64f), twilightAmber, 0.28f)
                        val lightAmt = lights[tIdx].toInt() and 0xFF
                        if (lightAmt > 140) DsPixelPalettes.blend(duskCol, nightCityColor, 0.56f) else duskCol
                    }
                    lit < 0.42f -> DsPixelPalettes.shade(col, 0.90f, 0.92f, 0.96f)
                    else -> {
                        var dayCol = DsPixelPalettes.shade(col, 1.07f, 1.05f, 1.02f)
                        if (isWater && lit > 0.78f) {
                            dayCol = DsPixelPalettes.blend(dayCol, rimDay, 0.28f)
                        }
                        dayCol
                    }
                }
            }

            // Atmospheric Fresnel horizon limb glow
            if (vz < 0.24f) {
                val rimAmt = ((0.24f - vz) / 0.24f) * 0.66f
                val rimTint = if (!showDayNight || ndl > -0.05f) rimDay else rimNight
                col = DsPixelPalettes.blend(col, rimTint, rimAmt)
            }

            out[dst] = col or (0xFF shl 24)
        }
    }

    /** O(1) tap picking: screen (x, y) -> unit sphere -> lat/lon -> owning regionIdMap entry. */
    fun pickRegionAtScreenPoint(
        screenX: Float,
        screenY: Float,
        centerX: Float,
        centerY: Float,
        radiusPx: Float,
        yawRad: Float,
        pitchRad: Float,
        texture: PlanetTexture
    ): Short {
        val invR = 1f / radiusPx.coerceAtLeast(1f)
        val vx = (screenX - centerX) * invR
        val vy = -(screenY - centerY) * invR
        val r2 = vx * vx + vy * vy
        if (r2 > 1f) return 0
        val vz = sqrt((1f - r2).coerceAtLeast(0f))
        val cosP = cos(pitchRad); val sinP = sin(pitchRad)
        val cosY = cos(yawRad); val sinY = sin(yawRad)
        val ry = vy * cosP - vz * sinP
        val rz1 = vy * sinP + vz * cosP
        val wx = vx * cosY + rz1 * sinY
        val wz = -vx * sinY + rz1 * cosY
        val wy = ry.coerceIn(-1f, 1f)
        val u = fastUFromXZ(wx, wz)
        val v = vFromWyLut[((wy + 1f) * 512f).toInt().coerceIn(0, 1024)]
        val tx = (u * texture.width).toInt().coerceIn(0, texture.width - 1)
        val ty = (v * texture.height).toInt().coerceIn(0, texture.height - 1)
        return texture.regionIdMap[ty * texture.width + tx]
    }

    /** Projects a planetary (lat, lon) onto screen space with front-hemisphere visibility flag. */
    fun projectPoint(
        latDeg: Float,
        lonDeg: Float,
        yawRad: Float,
        pitchRad: Float,
        radiusPx: Float,
        centerX: Float,
        centerY: Float,
        altitudeScale: Float = 1f
    ): ProjectedPoint {
        val latR = (latDeg * PI / 180.0).toFloat()
        val lonR = (lonDeg * PI / 180.0).toFloat()
        val cosLat = cos(latR)
        val wx = cosLat * sin(lonR) * altitudeScale
        val wy = sin(latR) * altitudeScale
        val wz = cosLat * cos(lonR) * altitudeScale

        val cosY = cos(-yawRad)
        val sinY = sin(-yawRad)
        val vx = wx * cosY + wz * sinY
        val vz1 = -wx * sinY + wz * cosY

        val cosP = cos(-pitchRad)
        val sinP = sin(-pitchRad)
        val vy = wy * cosP - vz1 * sinP
        val vz = wy * sinP + vz1 * cosP

        return ProjectedPoint(
            x = centerX + vx * radiusPx,
            y = centerY - vy * radiusPx,
            zDepth = vz,
            visible = vz >= -0.02f
        )
    }

    /** Computes shortest angular camera target (yawRad, pitchRad) to center `coord` at screen dead-center. */
    fun cameraTargetFor(coord: PlanetCoord): Pair<Float, Float> {
        val targetYaw = (coord.lonDeg * PI / 180.0).toFloat()
        // Negative pitch rotates +latitude down to the equator (z=+1) in projectPoint & renderGlobeFrame!
        val targetPitch = (-(coord.latDeg * PI / 180.0)).toFloat().coerceIn(-1.32f, 1.32f)
        return targetYaw to targetPitch
    }

    /** Samples an elevated great-circle arc between two planetary coordinates (handles ±180° cleanly). */
    fun sampleGreatCircleArc(
        from: PlanetCoord,
        to: PlanetCoord,
        steps: Int = 20,
        maxAltitude: Float = 0.14f,
        outCoords: MutableList<Triple<Float, Float, Float>> = ArrayList(steps + 1)
    ): List<Triple<Float, Float, Float>> {
        outCoords.clear()
        val lat1 = (from.latDeg * PI / 180.0).toFloat()
        val lon1 = (from.lonDeg * PI / 180.0).toFloat()
        val lat2 = (to.latDeg * PI / 180.0).toFloat()
        val lon2 = (to.lonDeg * PI / 180.0).toFloat()

        val x1 = cos(lat1) * sin(lon1); val y1 = sin(lat1); val z1 = cos(lat1) * cos(lon1)
        val x2 = cos(lat2) * sin(lon2); val y2 = sin(lat2); val z2 = cos(lat2) * cos(lon2)
        val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1f, 1f)
        val omega = acos(dot)
        val sinOmega = sin(omega)

        for (i in 0..steps) {
            val t = i.toFloat() / steps.coerceAtLeast(1)
            val vx: Float; val vy: Float; val vz: Float
            if (sinOmega < 0.001f) {
                vx = x1 + (x2 - x1) * t; vy = y1 + (y2 - y1) * t; vz = z1 + (z2 - z1) * t
            } else {
                val a = sin((1f - t) * omega) / sinOmega
                val b = sin(t * omega) / sinOmega
                vx = a * x1 + b * x2; vy = a * y1 + b * y2; vz = a * z1 + b * z2
            }
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.0001f)
            val lat = (asin((vy / len).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
            val lon = (atan2(vx / len, vz / len) * 180.0 / PI).toFloat()
            val alt = 1f + sin(t * PI.toFloat()) * maxAltitude
            outCoords.add(Triple(lat, lon, alt))
        }
        return outCoords
    }
}
