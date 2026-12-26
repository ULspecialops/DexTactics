package com.example.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin (zero Android imports) Living World Simulation:
 * 1. Advecting Weather Fronts (cyclones, rain bands, heat domes, blizzards) moving with World Clock
 * 2. Deterministic Faction Generator + territory influence queries
 * 3. Tabletop Roadside Event table rolled while marching overworld routes
 */
enum class WeatherFrontKind(
    val label: String,
    val regionWeather: RegionWeather,
    val colorArgb: Long
) {
    CYCLONE("CYCLONE", RegionWeather.STORM, 0xFF38BDF8),
    RAIN_BAND("RAIN FRONT", RegionWeather.RAIN, 0xFF60A5FA),
    HEAT_DOME("HEAT DOME", RegionWeather.SUN, 0xFFF59E0B),
    BLIZZARD("BLIZZARD", RegionWeather.SNOW, 0xFFE2E8F0),
    SAND_PLUME("SAND FRONT", RegionWeather.SAND, 0xFFD97706);
}

data class WeatherFront(
    val id: String,
    val kind: WeatherFrontKind,
    val lonDeg: Float,
    val latDeg: Float,
    val radiusDeg: Float,
    val driftLonPerDay: Float,
    val driftLatPerDay: Float,
    val intensity: Float
)

data class RoadsideEvent(
    val id: String,
    val title: String,
    val summary: String,
    val outcomeLabel: String,
    val pokeDollarsDelta: Int = 0,
    val rationDelta: Int = 0,
    val moraleDelta: Int = 0,
    val isShrineOrBerry: Boolean = false
)

object WorldFrontsAndFactionsEngine {

    /** Generates advecting global pressure cells for a given world day/hour. */
    fun computeActiveFronts(worldSeed: Long, worldDay: Int, hourOfDay: Int = 12): List<WeatherFront> {
        val rng = Random(worldSeed xor 0x5EED42L)
        val tDays = worldDay + (hourOfDay / 24f)
        val kinds = WeatherFrontKind.entries
        return (0 until 5).map { idx ->
            val kind = kinds[rng.nextInt(kinds.size)]
            val startLon = rng.nextFloat() * 360f - 180f
            val baseLat = when (kind) {
                WeatherFrontKind.BLIZZARD -> if (rng.nextBoolean()) 58f + rng.nextFloat() * 14f else -58f - rng.nextFloat() * 14f
                WeatherFrontKind.HEAT_DOME -> rng.nextFloat() * 34f - 17f
                WeatherFrontKind.CYCLONE -> (if (rng.nextBoolean()) 18f else -18f) + rng.nextFloat() * 16f
                else -> rng.nextFloat() * 90f - 45f
            }
            val driftLon = when {
                abs(baseLat) < 30f -> -18f - rng.nextFloat() * 10f
                abs(baseLat) < 60f -> 22f + rng.nextFloat() * 12f
                else -> -12f - rng.nextFloat() * 8f
            }
            val rawLon = startLon + driftLon * tDays
            val wrappedLon = ((((rawLon + 180f) % 360f) + 360f) % 360f) - 180f
            val bobLat = (baseLat + sin(tDays * 0.45f + idx * 1.4f) * 6f).coerceIn(-76f, 76f)
            WeatherFront(
                id = "front_${idx}_${kind.name}",
                kind = kind,
                lonDeg = wrappedLon,
                latDeg = bobLat,
                radiusDeg = 16f + rng.nextFloat() * 12f,
                driftLonPerDay = driftLon,
                driftLatPerDay = 0f,
                intensity = (0.55f + rng.nextFloat() * 0.45f).coerceIn(0f, 1f)
            )
        }
    }

    /** Computes deterministic sea-lane trade ship positions along great-circle arcs between placements. */
    data class TradeShipMarker(
        val id: String,
        val lonDeg: Float,
        val latDeg: Float,
        val headingDeg: Float
    )

    fun computeTradeShips(placements: List<PlanetRegionPlacement>, timeSec: Float): List<TradeShipMarker> {
        if (placements.size < 2) return emptyList()
        val ships = mutableListOf<TradeShipMarker>()
        val pairCount = (placements.size).coerceAtMost(6)
        val piF = Math.PI.toFloat()
        val degToRad = piF / 180f
        val radToDeg = 180.0 / Math.PI
        for (i in 0 until pairCount) {
            val a = placements[i].coord
            val b = placements[(i + 1) % placements.size].coord
            val dLon = shortestLonDelta(a.lonDeg, b.lonDeg)
            val dLat = b.latDeg - a.latDeg
            val t = ((timeSec * 0.035f + i * 0.27f) % 1f).let { if (it < 0f) it + 1f else it }
            val forward = t < 0.5f
            val pingPong = if (forward) t * 2f else (1f - t) * 2f
            val lon = a.lonDeg + dLon * pingPong
            val wrappedLon = ((((lon + 180f) % 360f) + 360f) % 360f) - 180f
            val lat = (a.latDeg + dLat * pingPong + sin(pingPong * piF) * 3.5f).coerceIn(-78f, 78f)
            val dirSign = if (forward) 1f else -1f
            val cosLat = cos(lat * degToRad).coerceAtLeast(0.15f)
            val tanEast = dLon * cosLat * dirSign
            val tanNorth = (dLat + cos(pingPong * piF) * piF * 3.5f) * dirSign
            // Compass bearing: 0° = N, 90° = E, -90° = W (matches prior convention)
            val heading = (atan2(tanEast.toDouble(), tanNorth.toDouble()) * radToDeg).toFloat()
            ships.add(TradeShipMarker("ship_$i", wrappedLon, lat, heading))
        }
        return ships
    }

    private fun shortestLonDelta(from: Float, to: Float): Float {
        var d = to - from
        while (d > 180f) d -= 360f
        while (d < -180f) d += 360f
        return d
    }

    /** Returns weather override if any active front blankets the given lat/lon coordinate. */
    fun weatherAt(lonDeg: Float, latDeg: Float, fronts: List<WeatherFront>): WeatherFront? {
        val cosLat = cos(latDeg * (Math.PI.toFloat() / 180f)).coerceAtLeast(0.15f)
        return fronts.firstOrNull { f ->
            val dx = abs(shortestLonDelta(lonDeg, f.lonDeg)) * cosLat
            val dy = abs(latDeg - f.latDeg)
            hypot(dx, dy) <= f.radiusDeg
        }
    }

    internal val FACTION_ARCHETYPES = listOf(
        Triple("Route Patrol", "Roads & town safety", 0xFF3D7AB8L),
        Triple("Woods Keepers", "Forest trails & parks", 0xFF4E9A5AL),
        Triple("Stone Miners", "Quarries & old tunnels", 0xFFC84B4BL),
        Triple("Harbor Club", "Ferries & coastal trade", 0xFFC9983AL)
    )

    internal val FACTION_PALETTE: LongArray = LongArray(FACTION_ARCHETYPES.size) { FACTION_ARCHETYPES[it].third }

    /** Generates 4 deterministic campaign factions anchored across the world. */
    fun generateDefaultFactions(worldId: String, worldSeed: Long, regions: List<TtrpgRegion>): List<FactionStateModel> {
        val rng = Random(worldSeed xor 0xFACC7L)
        return FACTION_ARCHETYPES.mapIndexed { idx, (name, ethos, color) ->
            val reg = regions.getOrNull(idx % regions.size.coerceAtLeast(1))
            val lon = (idx * 90f - 135f) + (rng.nextFloat() - 0.5f) * 32f
            val lat = (if (idx % 2 == 0) 24f else -18f) + (rng.nextFloat() - 0.5f) * 24f
            FactionStateModel(
                id = "${worldId}_faction_$idx",
                worldId = worldId,
                name = name,
                colorArgb = color,
                ethos = ethos,
                centerLon = lon.coerceIn(-170f, 170f),
                centerLat = lat.coerceIn(-68f, 68f),
                strength = 42 + rng.nextInt(32),
                relation = when (idx) {
                    0 -> "ALLIED"
                    2 -> "RIVAL"
                    else -> "NEUTRAL"
                },
                capitalName = reg?.name?.let { "$it Town" } ?: "East Dock"
            )
        }
    }

    /** Finds controlling faction for a coordinate based on strength-weighted proximity. */
    fun controllingFaction(lonDeg: Float, latDeg: Float, factions: List<FactionStateModel>): FactionStateModel? {
        if (factions.isEmpty()) return null
        return factions.maxByOrNull { f ->
            val dist = hypot(shortestLonDelta(lonDeg, f.centerLon), latDeg - f.centerLat).coerceAtLeast(6f)
            (f.strength + 30f) / dist
        }
    }

    /** Rolls an atmospheric offline TTRPG roadside event while marching. */
    fun rollRoadsideEvent(biome: TtrpgBiome, weather: RegionWeather, seed: Long): RoadsideEvent {
        val rng = Random(seed)
        val pool = mutableListOf(
            RoadsideEvent(
                id = "berry_grove",
                title = "Berry Bush",
                summary = "Fresh Oran and Sitrus berries grow along the fence line.",
                outcomeLabel = "+2 Rations",
                rationDelta = 2,
                isShrineOrBerry = true
            ),
            RoadsideEvent(
                id = "traveling_peddler",
                title = "Shop Cart",
                summary = "A local seller pays for news about the road ahead.",
                outcomeLabel = "+350 Pokedollars",
                pokeDollarsDelta = 350
            ),
            RoadsideEvent(
                id = "wayfarer_camp",
                title = "Passing Hiker",
                summary = "A hiker shares lunch and points out a shortcut on the map.",
                outcomeLabel = "+1 Ration · Good Mood",
                rationDelta = 1,
                moraleDelta = 1
            ),
            RoadsideEvent(
                id = "lost_cache",
                title = "Lost Bag",
                summary = "You spot a spare pouch tucked behind a roadside bench.",
                outcomeLabel = "+500 Pokedollars",
                pokeDollarsDelta = 500
            ),
            RoadsideEvent(
                id = "ancient_marker",
                title = "Old Signpost",
                summary = "Faded chalk notes list seasonal sightings near the next town.",
                outcomeLabel = "Note Saved",
                moraleDelta = 1,
                isShrineOrBerry = true
            )
        )
        if (weather == RegionWeather.RAIN || weather == RegionWeather.STORM) {
            pool.add(
                RoadsideEvent(
                    id = "storm_shelter",
                    title = "Dry Shed",
                    summary = "You wait out the rain inside a small wooden rest shed.",
                    outcomeLabel = "Rested",
                    rationDelta = 1
                )
            )
        }
        if (biome == TtrpgBiome.DESERT_DUNES || biome == TtrpgBiome.BADLANDS_CANYON) {
            pool.add(
                RoadsideEvent(
                    id = "desert_oasis",
                    title = "Desert Spring",
                    summary = "Clean cool water pools beside flat rocks off the trail.",
                    outcomeLabel = "+2 Rations",
                    rationDelta = 2,
                    isShrineOrBerry = true
                )
            )
        }
        return pool[rng.nextInt(pool.size)]
    }
}
