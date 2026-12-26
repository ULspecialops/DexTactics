package com.example.domain

import java.util.PriorityQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin deterministic living-world simulation for the DexTactics World Atlas:
 * - World Clock (Dawn / Day / Dusk / Night)
 * - Biome-weighted regional weather (with direct handoff to Battle Arena Weather)
 * - Animated Ferry Ships sailing along water lanes / links
 * - Roaming Legendary actors patrolling valid habitats with trailing footprints
 * - Rotating Mass Outbreak hotspots boosting featured species & shiny odds
 */
enum class TimeOfDay(
    val label: String,
    val startHour: Int,
    val tintArgb: Long,
    val tintAlpha: Float,
    val isNightOrDusk: Boolean
) {
    DAWN("Dawn", 5, 0xFFFFB48A, 0.14f, false),
    DAY("Day", 8, 0x00000000, 0.00f, false),
    DUSK("Dusk", 17, 0xFFEA8A52, 0.19f, true),
    NIGHT("Night", 20, 0xFF0A1434, 0.36f, true);

    companion object {
        fun fromHour(hour: Int): TimeOfDay {
            val h = ((hour % 24) + 24) % 24
            return when (h) {
                in 5..7 -> DAWN
                in 8..16 -> DAY
                in 17..19 -> DUSK
                else -> NIGHT
            }
        }
    }
}

enum class RegionWeather(
    val label: String,
    val shortCode: String,
    val arenaWeather: Weather,
    val boostedTypes: Set<PokeType>,
    val tintArgb: Long,
    val tintAlpha: Float
) {
    CLEAR("Clear", "CLR", Weather.NONE, emptySet(), 0x00000000, 0.0f),
    SUN("Harsh Sun", "SUN", Weather.SUN, setOf(PokeType.FIRE, PokeType.GRASS, PokeType.GROUND), 0xFFFFD166, 0.08f),
    RAIN("Rain", "RN", Weather.RAIN, setOf(PokeType.WATER, PokeType.ELECTRIC, PokeType.BUG), 0xFF2B6CB0, 0.12f),
    STORM("Storm", "STM", Weather.RAIN, setOf(PokeType.ELECTRIC, PokeType.WATER, PokeType.FLYING), 0xFF1A365D, 0.18f),
    SNOW("Snow", "SNW", Weather.SNOW, setOf(PokeType.ICE, PokeType.STEEL), 0xFFE2F1F8, 0.14f),
    SAND("Sandstorm", "SND", Weather.SAND, setOf(PokeType.ROCK, PokeType.GROUND, PokeType.STEEL), 0xFFC2924A, 0.14f),
    MIST("Heavy Mist", "MST", Weather.NONE, setOf(PokeType.FAIRY, PokeType.GHOST, PokeType.PSYCHIC), 0xFFCBD5E1, 0.16f)
}

data class WorldClockState(
    val hour: Int = 10,
    val dayCount: Int = 1,
    val autoAdvance: Boolean = false,
    val lockedWeather: RegionWeather? = null
) {
    val timeOfDay: TimeOfDay get() = TimeOfDay.fromHour(hour)
    val formattedClock: String
        get() = "Day $dayCount · ${hour.toString().padStart(2, '0')}:00"

    fun advance(hours: Int): WorldClockState {
        val total = hour + hours
        val wrapped = ((total % 24) + 24) % 24
        val dayDelta = if (total >= 0) total / 24 else ((total - 23) / 24)
        return copy(hour = wrapped, dayCount = (dayCount + dayDelta).coerceAtLeast(1))
    }
}

data class FerryVessel(
    val id: String,
    val label: String,
    val fromName: String,
    val toName: String,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val curX: Float,
    val curY: Float,
    val headingDeg: Float,
    val progress: Float,
    val destTileX: Int = 0,
    val destTileY: Int = 0
)

enum class RoamerDomain(val label: String) {
    LAND("Overland Trails"),
    WATER("Ocean Currents"),
    HIGHLAND("Highland Ridges"),
    SKY("High Skies")
}

data class RoamerProfile(
    val domain: RoamerDomain,
    val speedMultiplier: Float,
    val preferredWeathers: Set<RegionWeather>,
    val preferredTimes: Set<TimeOfDay>,
    val epithet: String
)

data class RoamingActor(
    val id: String,
    val speciesId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val curX: Float,
    val curY: Float,
    val tileX: Int,
    val tileY: Int,
    val level: Int,
    val habitatLabel: String,
    val trail: List<Pair<Float, Float>>,
    val pathWaypoints: List<Pair<Float, Float>> = emptyList(),
    val domain: RoamerDomain = RoamerDomain.LAND,
    val speedMultiplier: Float = 1.0f,
    val preferredWeathers: Set<RegionWeather> = emptySet(),
    val preferredTimes: Set<TimeOfDay> = emptySet(),
    val isWeatherActive: Boolean = false,
    val isTimeActive: Boolean = false,
    val zoneName: String = "",
    val epithet: String = "Wandering Legend"
) {
    val isBoosted: Boolean get() = isWeatherActive || isTimeActive
    val isPeakActivity: Boolean get() = isWeatherActive && isTimeActive
    val activityLabel: String
        get() = when {
            isPeakActivity -> "PEAK ACTIVITY"
            isWeatherActive -> "WEATHER MATCH"
            isTimeActive -> "TIME MATCH"
            else -> "ROAMING"
        }
}

data class RoamerAlert(
    val roamerId: String,
    val speciesId: Int,
    val displayName: String,
    val tileX: Int,
    val tileY: Int,
    val reason: String,
    val isPeak: Boolean
)

data class MassOutbreak(
    val id: String,
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val speciesId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val shinyMultiplier: Int,
    val remainingHours: Int,
    val level: Int,
    val biomeName: String
)

object WorldSimulationEngine {

    /** Picks deterministic regional weather biased by climate preset, globe fronts, and clock block (every 3 hours). */
    fun weatherForRegion(
        region: TtrpgRegion,
        clockHour: Int,
        dayCount: Int,
        locked: RegionWeather? = null,
        activeFronts: List<WeatherFront>? = null,
        regionLonLat: Pair<Float, Float>? = null
    ): RegionWeather {
        if (locked != null) return locked
        if (activeFronts != null && regionLonLat != null) {
            WorldFrontsAndFactionsEngine.weatherAt(regionLonLat.first, regionLonLat.second, activeFronts)?.let {
                return it.kind.regionWeather
            }
        }
        val slot = (dayCount * 8) + (((clockHour % 24) + 24) % 24) / 3
        val rng = BattleRngState(region.seed xor (slot.toLong() * 0x7F4A7C159E37L))
        val (roll, _) = rng.nextInt(100)
        return when (region.climate) {
            RegionClimateBias.TEMPERATE -> when {
                roll < 42 -> RegionWeather.CLEAR
                roll < 64 -> RegionWeather.RAIN
                roll < 76 -> RegionWeather.SUN
                roll < 86 -> RegionWeather.MIST
                roll < 95 -> RegionWeather.STORM
                else -> RegionWeather.SNOW
            }
            RegionClimateBias.TROPICAL -> when {
                roll < 30 -> RegionWeather.SUN
                roll < 56 -> RegionWeather.RAIN
                roll < 74 -> RegionWeather.STORM
                roll < 88 -> RegionWeather.CLEAR
                else -> RegionWeather.MIST
            }
            RegionClimateBias.ARID -> when {
                roll < 45 -> RegionWeather.SUN
                roll < 72 -> RegionWeather.SAND
                roll < 92 -> RegionWeather.CLEAR
                else -> RegionWeather.STORM
            }
            RegionClimateBias.ALPINE -> when {
                roll < 44 -> RegionWeather.SNOW
                roll < 64 -> RegionWeather.MIST
                roll < 82 -> RegionWeather.CLEAR
                else -> RegionWeather.STORM
            }
            RegionClimateBias.VOLCANIC -> when {
                roll < 40 -> RegionWeather.SUN
                roll < 62 -> RegionWeather.SAND
                roll < 78 -> RegionWeather.CLEAR
                roll < 90 -> RegionWeather.STORM
                else -> RegionWeather.MIST
            }
            RegionClimateBias.ARCHIPELAGO -> when {
                roll < 34 -> RegionWeather.CLEAR
                roll < 58 -> RegionWeather.RAIN
                roll < 72 -> RegionWeather.STORM
                roll < 86 -> RegionWeather.SUN
                else -> RegionWeather.MIST
            }
        }
    }

    /** Generates sailing ferry boats along inter-region sea lanes on the World Overview. */
    fun computeOverviewFerries(
        world: TtrpgWorld,
        clockHour: Int,
        animPhase: Float
    ): List<FerryVessel> {
        val regionById = world.regions.associateBy { it.id }
        val result = ArrayList<FerryVessel>(world.links.size)
        world.links.forEachIndexed { idx, link ->
            val a = regionById[link.fromRegionId] ?: return@forEachIndexed
            val b = regionById[link.toRegionId] ?: return@forEachIndexed
            val cycle = ((clockHour * 0.08f) + animPhase + idx * 0.37f) % 2f
            val forward = cycle <= 1f
            val t = if (forward) cycle else (2f - cycle)
            val fx = if (forward) a.atlasX else b.atlasX
            val fy = if (forward) a.atlasY else b.atlasY
            val tx = if (forward) b.atlasX else a.atlasX
            val ty = if (forward) b.atlasY else a.atlasY
            val cx = fx + (tx - fx) * t
            val cy = fy + (ty - fy) * t
            val heading = (atan2((ty - fy).toDouble(), (tx - fx).toDouble()) * 180.0 / PI).toFloat()
            result += FerryVessel(
                id = "ovr_ferry_$idx",
                label = link.linkType.ifBlank { "SS Horizon" },
                fromName = if (forward) a.name else b.name,
                toName = if (forward) b.name else a.name,
                fromX = fx, fromY = fy,
                toX = tx, toY = ty,
                curX = cx, curY = cy,
                headingDeg = heading,
                progress = t
            )
        }
        return result
    }

    /** Generates ferries sailing smoothly along cached water-only A* lanes between Harbor Ports. */
    fun computeRegionFerries(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        clockHour: Int,
        animPhase: Float
    ): List<FerryVessel> {
        val ports = pins.filter { it.category == TtrpgPinCategory.PORT }
        if (ports.isEmpty()) return emptyList()
        val vessels = mutableListOf<FerryVessel>()
        if (ports.size >= 2) {
            for (i in 0 until ports.size - 1) {
                val p1 = ports[i]
                val p2 = ports[i + 1]
                val path = getOrBuildFerryPath(region, p1, p2)
                val cycle = ((clockHour * 0.1f) + animPhase + i * 0.41f) % 2f
                val forward = cycle <= 1f
                val t = if (forward) cycle else (2f - cycle)
                val (cx, cy, rawHeading) = samplePolyline(path, t)
                val heading = if (forward) rawHeading else {
                    val rev = rawHeading + 180f
                    if (rev > 180f) rev - 360f else rev
                }
                val sx = (if (forward) p1.tileX else p2.tileX) + 0.5f
                val sy = (if (forward) p1.tileY else p2.tileY) + 0.5f
                val ex = (if (forward) p2.tileX else p1.tileX) + 0.5f
                val ey = (if (forward) p2.tileY else p1.tileY) + 0.5f
                vessels += FerryVessel(
                    id = "ferry_${region.id}_$i",
                    label = "SS ${region.name.take(8)} ${i + 1}",
                    fromName = if (forward) p1.title else p2.title,
                    toName = if (forward) p2.title else p1.title,
                    fromX = sx, fromY = sy, toX = ex, toY = ey,
                    curX = cx, curY = cy,
                    headingDeg = heading,
                    progress = t,
                    destTileX = if (forward) p2.tileX else p1.tileX,
                    destTileY = if (forward) p2.tileY else p1.tileY
                )
            }
        } else {
            // Single port: cruise out across coastal waters and back
            val p = ports.first()
            val outX = (p.tileX + if (p.tileX < region.width / 2) -5 else 5).coerceIn(1, region.width - 2)
            val outY = (p.tileY + if (p.tileY < region.height / 2) -4 else 4).coerceIn(1, region.height - 2)
            val cycle = ((clockHour * 0.1f) + animPhase) % 2f
            val forward = cycle <= 1f
            val t = if (forward) cycle else (2f - cycle)
            val sx = if (forward) p.tileX + 0.5f else outX + 0.5f
            val sy = if (forward) p.tileY + 0.5f else outY + 0.5f
            val ex = if (forward) outX + 0.5f else p.tileX + 0.5f
            val ey = if (forward) outY + 0.5f else p.tileY + 0.5f
            val cx = sx + (ex - sx) * t
            val cy = sy + (ey - sy) * t
            vessels += FerryVessel(
                id = "ferry_${region.id}_patrol",
                label = "Coastal Liner",
                fromName = p.title,
                toName = "Outer Reef",
                fromX = sx, fromY = sy, toX = ex, toY = ey,
                curX = cx, curY = cy,
                headingDeg = (atan2((ey - sy).toDouble(), (ex - sx).toDouble()) * 180.0 / PI).toFloat(),
                progress = t,
                destTileX = p.tileX,
                destTileY = p.tileY
            )
        }
        return vessels
    }

    private val waypointLock = Any()
    private val waypointCache = LinkedHashMap<String, List<Pair<Float, Float>>>(16, 0.75f, true)
    private val ferryPathLock = Any()
    private val ferryPathCache = LinkedHashMap<String, List<Pair<Float, Float>>>(16, 0.75f, true)

    private val FERRY_DX = intArrayOf(1, -1, 0, 0)
    private val FERRY_DY = intArrayOf(0, 0, 1, -1)

    fun clearRoamerCache() {
        synchronized(waypointLock) { waypointCache.clear() }
        synchronized(ferryPathLock) { ferryPathCache.clear() }
    }

    private fun isNavigableWater(region: TtrpgRegion, x: Int, y: Int): Boolean {
        val b = region.biomeAt(x, y)
        return b.isWater || b == TtrpgBiome.HARBOR_PIER || region.roadAt(x, y) == 2
    }

    private fun findNearestWaterTile(region: TtrpgRegion, tx: Int, ty: Int): Pair<Int, Int>? {
        if (isNavigableWater(region, tx, ty)) return tx to ty
        for (r in 1..2) {
            for (dy in -r..r) {
                for (dx in -r..r) {
                    val nx = tx + dx
                    val ny = ty + dy
                    if (region.inBounds(nx, ny) && isNavigableWater(region, nx, ny)) {
                        return nx to ny
                    }
                }
            }
        }
        return null
    }

    private fun getOrBuildFerryPath(
        region: TtrpgRegion,
        p1: TtrpgPin,
        p2: TtrpgPin
    ): List<Pair<Float, Float>> {
        val key = "${region.id}_${region.seed}_${p1.tileX}_${p1.tileY}_${p2.tileX}_${p2.tileY}"
        synchronized(ferryPathLock) {
            ferryPathCache[key]?.let { return it }
        }
        val direct = listOf(
            (p1.tileX + 0.5f) to (p1.tileY + 0.5f),
            (p2.tileX + 0.5f) to (p2.tileY + 0.5f)
        )
        val start = findNearestWaterTile(region, p1.tileX, p1.tileY)
        val goal = findNearestWaterTile(region, p2.tileX, p2.tileY)
        val path = if (start != null && goal != null && start != goal) {
            findWaterAStarPath(region, start.first, start.second, goal.first, goal.second, p1, p2) ?: direct
        } else {
            direct
        }
        synchronized(ferryPathLock) {
            ferryPathCache[key] = path
            while (ferryPathCache.size > 32) {
                ferryPathCache.remove(ferryPathCache.entries.iterator().next().key)
            }
        }
        return path
    }

    private fun findWaterAStarPath(
        region: TtrpgRegion,
        startX: Int,
        startY: Int,
        goalX: Int,
        goalY: Int,
        p1: TtrpgPin,
        p2: TtrpgPin
    ): List<Pair<Float, Float>>? {
        val w = region.width
        val total = w * region.height
        val gScore = FloatArray(total) { Float.POSITIVE_INFINITY }
        val cameFrom = IntArray(total) { -1 }
        val closed = BooleanArray(total)
        val startIdx = region.index(startX, startY)
        val goalIdx = region.index(goalX, goalY)
        gScore[startIdx] = 0f

        val open = PriorityQueue<Long>(11, compareBy { it ushr 32 })
        fun pack(f: Float, idx: Int): Long {
            val fi = (f * 256f).toInt().coerceIn(0, 0x7FFF_FFFF)
            return (fi.toLong() shl 32) or (idx.toLong() and 0xFFFFFFFFL)
        }
        open.add(pack((abs(goalX - startX) + abs(goalY - startY)).toFloat(), startIdx))

        var iterations = 0
        val maxIterations = 2500
        var found = false
        while (open.isNotEmpty() && iterations++ < maxIterations) {
            val curPacked = open.poll() ?: break
            val curIdx = (curPacked and 0xFFFFFFFFL).toInt()
            if (curIdx == goalIdx) { found = true; break }
            if (closed[curIdx]) continue
            closed[curIdx] = true

            val cx = curIdx % w
            val cy = curIdx / w
            for (d in 0..3) {
                val nx = cx + FERRY_DX[d]
                val ny = cy + FERRY_DY[d]
                if (!region.inBounds(nx, ny)) continue
                val nIdx = region.index(nx, ny)
                if (closed[nIdx]) continue
                if (nIdx != goalIdx && !isNavigableWater(region, nx, ny)) continue
                val stepCost = if (region.biomeAt(nx, ny) == TtrpgBiome.DEEP_OCEAN) 1.0f else 1.15f
                val tentativeG = gScore[curIdx] + stepCost
                if (tentativeG < gScore[nIdx]) {
                    cameFrom[nIdx] = curIdx
                    gScore[nIdx] = tentativeG
                    val h = (abs(goalX - nx) + abs(goalY - ny)).toFloat()
                    open.add(pack(tentativeG + h, nIdx))
                }
            }
        }
        if (!found) return null

        val reversed = ArrayList<Pair<Float, Float>>()
        reversed.add((p2.tileX + 0.5f) to (p2.tileY + 0.5f))
        var cur = goalIdx
        while (cur != -1) {
            reversed.add(((cur % w) + 0.5f) to ((cur / w) + 0.5f))
            cur = cameFrom[cur]
        }
        reversed.add((p1.tileX + 0.5f) to (p1.tileY + 0.5f))
        return reversed.asReversed()
    }

    private fun samplePolyline(pts: List<Pair<Float, Float>>, tRaw: Float): Triple<Float, Float, Float> {
        if (pts.isEmpty()) return Triple(0.5f, 0.5f, 0f)
        if (pts.size == 1) return Triple(pts[0].first, pts[0].second, 0f)
        val t = tRaw.coerceIn(0f, 1f)
        if (pts.size == 2) {
            val a = pts[0]
            val b = pts[1]
            val dx = b.first - a.first
            val dy = b.second - a.second
            val h = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
            return Triple(a.first + dx * t, a.second + dy * t, h)
        }
        var totalLen = 0f
        for (i in 0 until pts.size - 1) {
            val dx = pts[i + 1].first - pts[i].first
            val dy = pts[i + 1].second - pts[i].second
            totalLen += sqrt(dx * dx + dy * dy)
        }
        if (totalLen <= 0.0001f) return Triple(pts[0].first, pts[0].second, 0f)
        val target = t * totalLen
        var acc = 0f
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            val dx = b.first - a.first
            val dy = b.second - a.second
            val segLen = sqrt(dx * dx + dy * dy)
            if (acc + segLen >= target || i == pts.size - 2) {
                val localT = if (segLen > 0.0001f) ((target - acc) / segLen).coerceIn(0f, 1f) else 0f
                val h = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                return Triple(a.first + dx * localT, a.second + dy * localT, h)
            }
            acc += segLen
        }
        val last = pts.last()
        return Triple(last.first, last.second, 0f)
    }

    /** Authentic per-species domain, speed, and weather/time affinity table. */
    fun profileForRoamer(speciesId: Int, types: List<PokeType>): RoamerProfile = when (speciesId) {
        144 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.00f, setOf(RegionWeather.SNOW, RegionWeather.MIST), setOf(TimeOfDay.DAWN, TimeOfDay.NIGHT), "Frostwing Sentinel")
        145 -> RoamerProfile(RoamerDomain.SKY, 1.38f, setOf(RegionWeather.STORM, RegionWeather.RAIN), setOf(TimeOfDay.DUSK, TimeOfDay.DAY), "Thundercloud Strider")
        146 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.24f, setOf(RegionWeather.SUN, RegionWeather.CLEAR), setOf(TimeOfDay.DAY, TimeOfDay.DAWN), "Solar Crest Phoenix")
        243 -> RoamerProfile(RoamerDomain.LAND, 1.48f, setOf(RegionWeather.STORM, RegionWeather.RAIN), setOf(TimeOfDay.DAY, TimeOfDay.DUSK), "Thunderhead Sprinter")
        244 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.22f, setOf(RegionWeather.SUN, RegionWeather.SAND), setOf(TimeOfDay.DAY), "Volcanic Runner")
        245 -> RoamerProfile(RoamerDomain.WATER, 1.18f, setOf(RegionWeather.RAIN, RegionWeather.MIST), setOf(TimeOfDay.DAWN, TimeOfDay.NIGHT), "North Wind Purifier")
        380 -> RoamerProfile(RoamerDomain.SKY, 1.46f, setOf(RegionWeather.CLEAR, RegionWeather.MIST), setOf(TimeOfDay.DAWN, TimeOfDay.DAY), "Eon Sky Dancer")
        381 -> RoamerProfile(RoamerDomain.SKY, 1.55f, setOf(RegionWeather.CLEAR, RegionWeather.SUN), setOf(TimeOfDay.DAY, TimeOfDay.DUSK), "Jetstream Voyager")
        481 -> RoamerProfile(RoamerDomain.WATER, 1.10f, setOf(RegionWeather.MIST, RegionWeather.CLEAR), setOf(TimeOfDay.DAWN, TimeOfDay.DUSK), "Lakebound Spirit")
        488 -> RoamerProfile(RoamerDomain.SKY, 0.96f, setOf(RegionWeather.MIST, RegionWeather.CLEAR), setOf(TimeOfDay.NIGHT, TimeOfDay.DUSK), "Lunar Wing Guardian")
        641 -> RoamerProfile(RoamerDomain.SKY, 1.40f, setOf(RegionWeather.STORM, RegionWeather.RAIN), setOf(TimeOfDay.DAY), "Gale Force Nomad")
        642 -> RoamerProfile(RoamerDomain.SKY, 1.42f, setOf(RegionWeather.STORM), setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT), "Lightning Herald")
        645 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.12f, setOf(RegionWeather.SAND, RegionWeather.SUN), setOf(TimeOfDay.DAY, TimeOfDay.DUSK), "Harvest Ridge Lord")
        894 -> RoamerProfile(RoamerDomain.LAND, 1.68f, setOf(RegionWeather.STORM, RegionWeather.CLEAR), setOf(TimeOfDay.DAY), "Surge Phantom")
        895 -> RoamerProfile(RoamerDomain.HIGHLAND, 0.92f, setOf(RegionWeather.MIST, RegionWeather.STORM), setOf(TimeOfDay.NIGHT), "Ancient Wyrm Core")
        1001 -> RoamerProfile(RoamerDomain.LAND, 0.84f, setOf(RegionWeather.RAIN, RegionWeather.MIST), setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT), "Withering Tablet")
        1002 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.35f, setOf(RegionWeather.SNOW, RegionWeather.MIST), setOf(TimeOfDay.NIGHT, TimeOfDay.DAWN), "Ruinous Snowblade")
        1003 -> RoamerProfile(RoamerDomain.HIGHLAND, 0.78f, setOf(RegionWeather.SAND, RegionWeather.MIST), setOf(TimeOfDay.NIGHT), "Chasm Vessel")
        1004 -> RoamerProfile(RoamerDomain.HIGHLAND, 1.16f, setOf(RegionWeather.SUN, RegionWeather.SAND), setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT), "Ember Bead Spirit")
        else -> {
            val domain = when {
                PokeType.WATER in types -> RoamerDomain.WATER
                PokeType.FLYING in types -> RoamerDomain.SKY
                PokeType.ROCK in types || PokeType.ICE in types || PokeType.FIRE in types -> RoamerDomain.HIGHLAND
                else -> RoamerDomain.LAND
            }
            val weathers = when {
                PokeType.WATER in types -> setOf(RegionWeather.RAIN, RegionWeather.MIST)
                PokeType.ELECTRIC in types -> setOf(RegionWeather.STORM, RegionWeather.RAIN)
                PokeType.FIRE in types -> setOf(RegionWeather.SUN)
                PokeType.ICE in types -> setOf(RegionWeather.SNOW)
                PokeType.ROCK in types || PokeType.GROUND in types -> setOf(RegionWeather.SAND)
                else -> setOf(RegionWeather.CLEAR, RegionWeather.MIST)
            }
            val times = if (PokeType.DARK in types || PokeType.GHOST in types) setOf(TimeOfDay.NIGHT, TimeOfDay.DUSK) else setOf(TimeOfDay.DAY, TimeOfDay.DAWN)
            RoamerProfile(domain, 1.05f, weathers, times, "Wandering Legend")
        }
    }

    private fun tileMatchesDomain(region: TtrpgRegion, x: Int, y: Int, domain: RoamerDomain): Boolean {
        val b = region.biomeAt(x, y)
        return when (domain) {
            RoamerDomain.WATER -> b.isWater || b == TtrpgBiome.BEACH_COAST || b == TtrpgBiome.FRESHWATER_LAKE || b == TtrpgBiome.SWAMP_MARSH
            RoamerDomain.HIGHLAND -> !b.isWater && (b in setOf(
                TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.SNOW_ALPINE,
                TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.VICTORY_PASS,
                TtrpgBiome.TUNDRA, TtrpgBiome.ANCIENT_RUINS
            ) || region.elevationAt(x, y) >= 50)
            RoamerDomain.LAND -> !b.isWater && b != TtrpgBiome.URBAN_METRO && b != TtrpgBiome.HARBOR_PIER
            RoamerDomain.SKY -> true
        }
    }

    private fun getOrBuildWaypoints(
        region: TtrpgRegion,
        speciesId: Int,
        domain: RoamerDomain,
        slotIndex: Int
    ): List<Pair<Float, Float>> {
        val key = "${region.id}_${region.seed}_${speciesId}_${domain.name}_$slotIndex"
        synchronized(waypointLock) {
            waypointCache[key]?.let { return it }
        }
        val w = region.width.coerceAtLeast(4)
        val h = region.height.coerceAtLeast(4)
        val candidates = ArrayList<Pair<Int, Int>>()
        val step = if (w * h > 2800) 3 else 2
        for (y in 2 until h - 2 step step) {
            for (x in 2 until w - 2 step step) {
                if (tileMatchesDomain(region, x, y, domain)) candidates.add(x to y)
            }
        }
        // Fallback if domain is scarce (e.g. arid map with little water)
        if (candidates.size < 4) {
            candidates.clear()
            for (y in 2 until h - 2 step step) {
                for (x in 2 until w - 2 step step) {
                    val b = region.biomeAt(x, y)
                    val ok = if (domain == RoamerDomain.WATER) b.isWater || b == TtrpgBiome.BEACH_COAST else !b.isWater
                    if (ok) candidates.add(x to y)
                }
            }
        }
        if (candidates.isEmpty()) {
            candidates.add(w / 2 to h / 2)
        }

        var rng = BattleRngState(region.seed xor (speciesId.toLong() * 0x517CC1B727220A95L) xor (slotIndex * 9973L))
        val targetPoints = (if (w >= 60) 7 else 5).coerceAtMost(candidates.size)
        val chosen = ArrayList<Pair<Int, Int>>(targetPoints)
        val (firstIdx, n1) = rng.nextInt(candidates.size)
        rng = n1
        chosen.add(candidates[firstIdx])

        // Pick well-spaced connected habitat waypoints (minimum spacing, capped max jump)
        val minDistSq = (w * 0.14f) * (w * 0.14f)
        val maxDistSq = (w * 0.48f) * (w * 0.48f)
        repeat(targetPoints - 1) {
            val prev = chosen.last()
            val good = candidates.filter { cand ->
                val dx = (cand.first - prev.first).toFloat()
                val dy = (cand.second - prev.second).toFloat()
                val d2 = dx * dx + dy * dy
                d2 in minDistSq..maxDistSq && chosen.none { it == cand }
            }.ifEmpty {
                candidates.filter { cand -> chosen.none { it == cand } }
            }
            if (good.isEmpty()) return@repeat
            val (pick, next) = rng.nextInt(good.size)
            rng = next
            chosen.add(good[pick])
        }

        val floatPts = chosen.map { (x, y) -> (x + 0.5f) to (y + 0.5f) }
        synchronized(waypointLock) {
            waypointCache[key] = floatPts
            while (waypointCache.size > 24) {
                waypointCache.remove(waypointCache.entries.iterator().next().key)
            }
        }
        return floatPts
    }

    private fun sampleClosedPath(pts: List<Pair<Float, Float>>, uRaw: Float): Pair<Float, Float> {
        if (pts.isEmpty()) return 0.5f to 0.5f
        if (pts.size == 1) return pts[0]
        val u = ((uRaw % 1f) + 1f) % 1f
        val scaled = u * pts.size
        val idx = scaled.toInt().coerceIn(0, pts.size - 1)
        val next = (idx + 1) % pts.size
        val f = scaled - idx
        // Smoothstep easing gently curves speed at waypoints without snapping
        val s = f * f * (3f - 2f * f)
        val a = pts[idx]
        val b = pts[next]
        return (a.first + (b.first - a.first) * s) to (a.second + (b.second - a.second) * s)
    }

    /** Generates 2–3 authentic roaming legendaries moving along real habitat-matched waypoint loops. */
    fun computeRoamers(
        world: TtrpgWorld,
        region: TtrpgRegion,
        clockHour: Int,
        animPhase: Float,
        allPokemon: List<PokemonSummary>,
        activeWeather: RegionWeather = RegionWeather.CLEAR,
        ecologyMap: RegionEcologyMap? = null
    ): List<RoamingActor> {
        val pool = if (allPokemon.size >= 40) allPokemon else emptyList()
        val roamerPool = pool.filter { it.id in PokemonEcologyEngine.roamingIconicIds && PokemonEcologyEngine.generationOf(it.id) in world.allowedGenerations }
            .ifEmpty {
                listOf(
                    PokemonSummary(243, "raikou", "Raikou", listOf(PokeType.ELECTRIC), bst = 580),
                    PokemonSummary(244, "entei", "Entei", listOf(PokeType.FIRE), bst = 580),
                    PokemonSummary(245, "suicune", "Suicune", listOf(PokeType.WATER), bst = 580),
                    PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING), bst = 580),
                    PokemonSummary(145, "zapdos", "Zapdos", listOf(PokeType.ELECTRIC, PokeType.FLYING), bst = 580),
                    PokemonSummary(380, "latias", "Latias", listOf(PokeType.DRAGON, PokeType.PSYCHIC), bst = 600),
                    PokemonSummary(381, "latios", "Latios", listOf(PokeType.DRAGON, PokeType.PSYCHIC), bst = 600)
                )
            }
        val pinnedRoamerIds = world.pins
            .asSequence()
            .filter { it.regionId == region.id && it.category == TtrpgPinCategory.ROAMING && it.linkedPokemonIds.isNotEmpty() }
            .sortedByDescending { it.id.startsWith("pan_") || it.note.contains(LegendaryPantheonEngine.SET_TAG_PREFIX) }
            .map { it.linkedPokemonIds.first() }
            .distinct()
            .toList()
        val pinnedSpecies = pinnedRoamerIds.map { spId ->
            pool.firstOrNull { it.id == spId } ?: run {
                val m = LegendaryPantheonEngine.memberDef(spId)
                PokemonSummary(
                    id = spId,
                    apiName = (m?.name ?: PokemonTaxonomy.curatedName(spId)).lowercase(),
                    displayName = PokemonTaxonomy.curatedName(spId, m?.name),
                    types = m?.types ?: listOf(PokeType.NORMAL),
                    bst = 580
                )
            }
        }
        val activeRoster = if (pinnedSpecies.isNotEmpty()) pinnedSpecies else roamerPool
        val count = if (pinnedSpecies.isNotEmpty()) {
            pinnedSpecies.size.coerceAtMost(8)
        } else {
            when {
                region.width >= 72 -> 3
                region.width >= 52 -> 2
                else -> 1
            }.coerceAtMost(activeRoster.size)
        }
        val tod = TimeOfDay.fromHour(clockHour)
        var rng = BattleRngState(region.seed xor 0x5A17L)
        val pickedIds = HashSet<Int>()
        val result = ArrayList<RoamingActor>(count)

        for (i in 0 until count) {
            val species = if (pinnedSpecies.isNotEmpty()) {
                pinnedSpecies[i]
            } else {
                val available = activeRoster.filter { it.id !in pickedIds }.ifEmpty { activeRoster }
                val (pickIdx, n1) = rng.nextInt(available.size)
                rng = n1
                available[pickIdx]
            }
            pickedIds.add(species.id)
            val profile = profileForRoamer(species.id, species.types)
            val waypoints = getOrBuildWaypoints(region, species.id, profile.domain, i)

            val weatherActive = activeWeather in profile.preferredWeathers
            val timeActive = tod in profile.preferredTimes
            // Keep cumulative path phase keyed to intrinsic speedMultiplier so weather/TOD transitions never teleport roamers.
            val baseU = (clockHour * 0.045f * profile.speedMultiplier) + (animPhase * 0.5f * profile.speedMultiplier) + i * 0.31f
            val (cx, cy) = sampleClosedPath(waypoints, baseU)
            val trail = (1..6).map { step -> sampleClosedPath(waypoints, baseU - step * 0.022f) }

            val tx = cx.toInt().coerceIn(0, region.width - 1)
            val ty = cy.toInt().coerceIn(0, region.height - 1)
            val biome = region.biomeAt(tx, ty)
            val zoneName = ecologyMap?.zoneAt(tx, ty)?.name ?: biome.displayName
            result += RoamingActor(
                id = "roamer_${region.id}_${species.id}",
                speciesId = species.id,
                displayName = species.displayName,
                types = species.types,
                curX = cx.coerceIn(0.6f, region.width - 0.6f),
                curY = cy.coerceIn(0.6f, region.height - 0.6f),
                tileX = tx,
                tileY = ty,
                level = (region.maxLevel + 5).coerceIn(45, 80),
                habitatLabel = biome.displayName,
                trail = trail,
                pathWaypoints = waypoints,
                domain = profile.domain,
                speedMultiplier = profile.speedMultiplier,
                preferredWeathers = profile.preferredWeathers,
                preferredTimes = profile.preferredTimes,
                isWeatherActive = weatherActive,
                isTimeActive = timeActive,
                zoneName = zoneName,
                epithet = profile.epithet
            )
        }
        return result
    }

    /** Identifies live roamer sighting alerts when weather/time aligns or the party draws close. */
    fun computeRoamerAlerts(
        roamers: List<RoamingActor>,
        partyX: Int,
        partyY: Int
    ): List<RoamerAlert> = roamers.mapNotNull { r ->
        val dist = kotlin.math.abs(r.tileX - partyX) + kotlin.math.abs(r.tileY - partyY)
        val reason = when {
            dist <= 8 -> "Nearby (${dist} tiles)"
            r.isPeakActivity -> "Peak weather & time"
            r.isWeatherActive -> "Weather boost active"
            else -> null
        } ?: return@mapNotNull null
        RoamerAlert(
            roamerId = r.id,
            speciesId = r.speciesId,
            displayName = r.displayName,
            tileX = r.tileX,
            tileY = r.tileY,
            reason = reason,
            isPeak = r.isPeakActivity || dist <= 8
        )
    }.sortedByDescending { it.isPeak }

    /** Generates 2–3 rotating Mass Outbreaks per region every 6 in-game hours (reusing ecologyMap when supplied). */
    fun computeOutbreaks(
        world: TtrpgWorld,
        region: TtrpgRegion,
        clockHour: Int,
        dayCount: Int,
        allPokemon: List<PokemonSummary>,
        ecologyMap: RegionEcologyMap? = null
    ): List<MassOutbreak> {
        val block = (dayCount * 4) + (((clockHour % 24) + 24) % 24) / 6
        val remaining = 6 - ((((clockHour % 24) + 24) % 24) % 6)
        var rng = BattleRngState(region.seed xor (block.toLong() * 0x1CE4E5B9BF58L))
        val targetCount = if (region.width >= 60) 3 else 2
        val outbreaks = mutableListOf<MassOutbreak>()
        var attempts = 0
        while (outbreaks.size < targetCount && attempts < 80) {
            attempts++
            val (tx, n1) = rng.nextInt(region.width.coerceAtLeast(1))
            val (ty, n2) = rng.nextInt(region.height.coerceAtLeast(1))
            rng = n2
            val biome = region.biomeAt(tx, ty)
            if (biome == TtrpgBiome.URBAN_METRO || biome == TtrpgBiome.HARBOR_PIER) continue
            if (outbreaks.any { abs(it.tileX - tx) + abs(it.tileY - ty) < 8 }) continue

            val zone = ecologyMap?.zoneAt(tx, ty)
            val table = if (zone != null) {
                PokemonEcologyEngine.buildZoneEncounterTable(
                    zone = zone,
                    borderNeighbor = ecologyMap.compatibleBorderNeighbor(tx, ty),
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = zone.microClimate?.difficultyFromTown ?: 0.55f,
                    timeOfDay = TimeOfDay.fromHour(clockHour),
                    profileCache = ecologyMap.profileCache.ifEmpty { null }
                )
            } else {
                PokemonEcologyEngine.buildEncounterTable(
                    allPokemon = allPokemon,
                    biome = biome,
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = 0.55f,
                    allowedGens = world.allowedGenerations,
                    seed = region.seed xor (tx * 7919L) xor (ty * 6271L) xor block.toLong()
                )
            }
            val featured = table.firstOrNull { it.rarityLabel != "Secret" } ?: table.firstOrNull() ?: continue
            val (shinyBoostRoll, n3) = rng.nextInt(2)
            rng = n3
            outbreaks += MassOutbreak(
                id = "ob_${region.id}_${block}_${outbreaks.size}",
                regionId = region.id,
                tileX = tx,
                tileY = ty,
                speciesId = featured.pokemonId,
                displayName = featured.displayName,
                types = featured.types,
                shinyMultiplier = if (shinyBoostRoll == 0) 4 else 2,
                remainingHours = remaining,
                level = ((featured.minLevel + featured.maxLevel) / 2).coerceIn(1, 100),
                biomeName = biome.displayName
            )
        }
        return outbreaks
    }
}
