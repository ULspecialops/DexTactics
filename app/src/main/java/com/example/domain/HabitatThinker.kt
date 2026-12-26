package com.example.domain

import kotlin.math.abs

/**
 * Pure Kotlin (zero Android imports) Habitat Thinker & Performance-Optimized Spatial Field Engine.
 *
 * Pre-computes single-pass O(W*H) primitive BFS fields (coast distance & river/lake distance)
 * so even EPIC 140x96 continents compute rich micro-climates, evolution-stage curves,
 * food-chain balance, predator-prey warnings, seasonal migration corridors, and plain-English
 * placement explanations in a few milliseconds with minimal GC churn.
 */
data class ZoneMicroClimate(
    val localAbsLatDeg: Float,
    val avgElevation: Int,
    val minCoastDist: Int,
    val nearRiverOrLake: Boolean,
    val difficultyFromTown: Float
) {
    val summaryLabel: String
        get() = buildString {
            append("${avgElevation}m · ${localAbsLatDeg.toInt()}° lat")
            if (minCoastDist <= 2) append(" · Coast")
            if (nearRiverOrLake) append(" · Fresh Water")
        }
}

data class FoodChainSummary(
    val foragers: Int,
    val flocks: Int,
    val predators: Int,
    val scavengers: Int,
    val mystics: Int,
    val apexCount: Int
) {
    val statusLabel: String
        get() = when {
            apexCount > 0 && (foragers + flocks) < 2 -> "Apex-Dominated"
            predators >= (foragers + flocks + 1) -> "Predator-Heavy"
            foragers + flocks >= 3 && predators in 1..2 -> "Balanced Web"
            else -> "Calm Habitat"
        }
}

data class MigrationCorridor(
    val fromZoneId: Int,
    val toZoneId: Int,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val season: WorldSeason,
    val speciesHint: String
)

class SpatialWaterFields(
    val width: Int,
    val height: Int,
    val coastDist: IntArray,
    val freshWaterDist: IntArray
)

object HabitatThinker {

    /** Single-pass primitive IntArray BFS computing exact tile distances to ocean coasts and fresh water. */
    fun computeSpatialFields(region: TtrpgRegion): SpatialWaterFields {
        val w = region.width.coerceAtLeast(1)
        val h = region.height.coerceAtLeast(1)
        val total = w * h
        val coastDist = IntArray(total) { 99 }
        val freshDist = IntArray(total) { 99 }
        val queue = IntArray(total)

        // 1. Distance to salt water / sea tiles
        var head = 0
        var tail = 0
        for (i in 0 until total) {
            val b = TtrpgBiome.fromId(region.biomes[i])
            if (b == TtrpgBiome.DEEP_OCEAN || b == TtrpgBiome.COASTAL_SEA) {
                coastDist[i] = 0
                queue[tail++] = i
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val nd = coastDist[cur] + 1
            if (nd > 18) continue
            val cx = cur % w
            val cy = cur / w
            if (cx > 0 && coastDist[cur - 1] > nd) { coastDist[cur - 1] = nd; queue[tail++] = cur - 1 }
            if (cx < w - 1 && coastDist[cur + 1] > nd) { coastDist[cur + 1] = nd; queue[tail++] = cur + 1 }
            if (cy > 0 && coastDist[cur - w] > nd) { coastDist[cur - w] = nd; queue[tail++] = cur - w }
            if (cy < h - 1 && coastDist[cur + w] > nd) { coastDist[cur + w] = nd; queue[tail++] = cur + w }
        }

        // 2. Distance to freshwater rivers & inland lakes
        head = 0
        tail = 0
        for (i in 0 until total) {
            val b = TtrpgBiome.fromId(region.biomes[i])
            if (b == TtrpgBiome.FRESHWATER_LAKE || (region.rivers[i].toInt() and 0xFF) > 0) {
                freshDist[i] = 0
                queue[tail++] = i
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val nd = freshDist[cur] + 1
            if (nd > 10) continue
            val cx = cur % w
            val cy = cur / w
            if (cx > 0 && freshDist[cur - 1] > nd) { freshDist[cur - 1] = nd; queue[tail++] = cur - 1 }
            if (cx < w - 1 && freshDist[cur + 1] > nd) { freshDist[cur + 1] = nd; queue[tail++] = cur + 1 }
            if (cy > 0 && freshDist[cur - w] > nd) { freshDist[cur - w] = nd; queue[tail++] = cur - w }
            if (cy < h - 1 && freshDist[cur + w] > nd) { freshDist[cur + w] = nd; queue[tail++] = cur + w }
        }

        return SpatialWaterFields(w, h, coastDist, freshDist)
    }

    /** Computes local north-south latitude shifted by the region's climate bias. */
    fun localLatitudeDeg(climate: RegionClimateBias, normY: Float): Float {
        val baseLat = when (climate) {
            RegionClimateBias.ALPINE -> 54f
            RegionClimateBias.TROPICAL -> 10f
            RegionClimateBias.ARID -> 24f
            RegionClimateBias.VOLCANIC -> 19f
            RegionClimateBias.ARCHIPELAGO -> 16f
            RegionClimateBias.TEMPERATE -> 35f
        }
        val gradient = (0.5f - normY.coerceIn(0f, 1f)) * 18f
        return (baseLat + abs(gradient) * 0.55f + gradient * 0.45f).coerceIn(2f, 76f)
    }

    /** Extra micro-climate fitness bonus combining local coast, freshwater, elevation, and evolution curve. */
    fun microClimateBonus(
        types: List<PokeType>,
        profile: SpeciesProfile,
        climate: ZoneMicroClimate,
        biome: TtrpgBiome
    ): Int {
        var bonus = 0
        // Coastal and freshwater affinities
        if (climate.minCoastDist <= 2 && (PokeType.WATER in types || PokeType.FLYING in types || PokeType.GROUND in types)) {
            bonus += 3
        }
        if (climate.nearRiverOrLake && (PokeType.WATER in types || PokeType.GRASS in types || PokeType.BUG in types)) {
            bonus += 3
        }
        // Inland dry desert penalties for pure water swimmers
        if (!climate.nearRiverOrLake && climate.minCoastDist >= 6 && biome == TtrpgBiome.DESERT_DUNES && PokeType.WATER in types) {
            bonus -= 5
        }
        // Evolution-line distance progression (prevents late-stage titans hugging Starter Town!)
        val d = climate.difficultyFromTown
        bonus += when (profile.stage) {
            1 -> if (d < 0.35f) 5 else if (d > 0.78f) -3 else 1
            2 -> if (d in 0.25f..0.75f) 4 else 0
            else -> if (d >= 0.62f) 6 else if (d < 0.30f) -6 else 1
        }
        return bonus
    }

    /** Returns compact activity niche tags (e.g. "Night", "Storm", "Winter", "Stage 2"). */
    fun nicheTagsFor(types: List<PokeType>, profile: SpeciesProfile): List<String> {
        val tags = ArrayList<String>(3)
        when {
            PokeType.GHOST in types || PokeType.DARK in types -> tags.add("Night")
            PokeType.FLYING in types || PokeType.BUG in types -> tags.add("Dawn")
            else -> {}
        }
        when {
            PokeType.ELECTRIC in types -> tags.add("Storm")
            PokeType.ICE in types -> tags.add("Winter")
            PokeType.WATER in types -> tags.add("Rain")
            PokeType.FIRE in types -> tags.add("Sun")
            else -> {}
        }
        if (profile.tier == EcologicalTier.PSEUDO_APEX) {
            tags.add("Apex")
        } else if (profile.stage >= 3) {
            tags.add("Final Evo")
        } else if (profile.tier == EcologicalTier.BABY) {
            tags.add("Early Route")
        }
        return tags.take(3)
    }

    /** Builds a concise, human-readable explanation of WHY this Pokémon lives on this tile. */
    fun explainPlacement(
        species: PokemonSummary,
        profile: SpeciesProfile,
        biome: TtrpgBiome,
        climate: ZoneMicroClimate?,
        timeOfDay: TimeOfDay,
        weather: RegionWeather,
        season: WorldSeason
    ): String {
        val reasons = ArrayList<String>(3)
        val elev = climate?.avgElevation ?: 35
        when {
            biome == TtrpgBiome.FRESHWATER_LAKE || (climate?.nearRiverOrLake == true && PokeType.WATER in species.types) ->
                reasons.add("drawn to fresh water")
            climate != null && climate.minCoastDist <= 2 && (PokeType.WATER in species.types || PokeType.FLYING in species.types) ->
                reasons.add("coastal range")
            elev >= 72 && (PokeType.ROCK in species.types || PokeType.ICE in species.types || PokeType.FLYING in species.types) ->
                reasons.add("high ridge (${elev}m)")
            else -> reasons.add("fits ${biome.shortLabel.lowercase()}")
        }
        when {
            weather == RegionWeather.STORM && PokeType.ELECTRIC in species.types -> reasons.add("storm-drawn")
            weather == RegionWeather.RAIN && PokeType.WATER in species.types -> reasons.add("active in rain")
            (season == WorldSeason.WINTER || weather == RegionWeather.SNOW) && PokeType.ICE in species.types -> reasons.add("winter peak")
            (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) && (PokeType.GHOST in species.types || PokeType.DARK in species.types) -> reasons.add("nocturnal")
            profile.tier == EcologicalTier.PSEUDO_APEX -> reasons.add("deep-wild apex")
            profile.stage == 1 -> reasons.add("early-route line")
            profile.stage == 2 -> reasons.add("mid-route evo")
            else -> reasons.add("mature evo")
        }
        return reasons.joinToString(" · ")
    }

    /** Summarizes a zone's trophic pyramid and flags real predator-prey / territorial warnings. */
    fun analyzeFoodChainAndWarnings(
        allRoster: List<PokemonSummary>,
        climate: ZoneMicroClimate?,
        profileCache: Map<Int, SpeciesProfile>? = null
    ): Pair<FoodChainSummary, List<String>> {
        var foragers = 0
        var flocks = 0
        var predators = 0
        var scavengers = 0
        var mystics = 0
        var apex = 0
        val preyNames = ArrayList<String>()
        val predNames = ArrayList<String>()
        var apexName: String? = null

        for (p in allRoster) {
            val prof = profileCache?.get(p.id) ?: PokemonTaxonomy.classify(p)
            when (prof.role) {
                EcologicalRole.FORAGER -> { foragers++; preyNames.add(p.displayName) }
                EcologicalRole.FLOCK -> { flocks++; preyNames.add(p.displayName) }
                EcologicalRole.PREDATOR -> { predators++; predNames.add(p.displayName) }
                EcologicalRole.SCAVENGER -> scavengers++
                EcologicalRole.MYSTIC -> mystics++
                EcologicalRole.APEX -> { apex++; apexName = p.displayName }
            }
        }
        val summary = FoodChainSummary(foragers, flocks, predators, scavengers, mystics, apex)
        val warnings = ArrayList<String>(2)
        if (apexName != null && preyNames.isNotEmpty()) {
            warnings.add("Apex alert: $apexName stalks ${preyNames.first()} herds here.")
        } else if (predNames.isNotEmpty() && preyNames.isNotEmpty()) {
            warnings.add("Predator-prey: ${predNames.first()} hunts local ${preyNames.first()}.")
        }
        if (predators + apex >= foragers + flocks + 1) {
            warnings.add("Tense habitat: predators outnumber prey.")
        }
        if (climate != null && climate.difficultyFromTown >= 0.72f && warnings.isEmpty()) {
            warnings.add("Deep-wild zone: evolved species patrol off the main road.")
        }
        return summary to warnings
    }

    /**
     * Builds subtle seasonal migration corridors linking compatible neighboring zones
     * and packs them into a zero-alloc FloatArray [x0, y0, x1, y1, ...].
     */
    fun buildMigrationCorridors(zones: List<HabitatZone>): Pair<List<MigrationCorridor>, FloatArray> {
        val corridors = ArrayList<MigrationCorridor>()
        val seenPairs = HashSet<Long>()
        val maxCorridors = 18

        for (z in zones) {
            if (corridors.size >= maxCorridors) break
            if (z.commonRoster.isEmpty()) continue
            for (nbId in z.neighborIds) {
                if (corridors.size >= maxCorridors) break
                val nb = zones.getOrNull(nbId) ?: continue
                if (z.biome.isWater != nb.biome.isWater) continue
                val key = if (z.id < nb.id) (z.id.toLong() shl 32) or nb.id.toLong() else (nb.id.toLong() shl 32) or z.id.toLong()
                if (!seenPairs.add(key)) continue
                val sharedHint = z.commonRoster.firstOrNull { a -> nb.commonRoster.any { it.types.any { t -> t in a.types } } }?.displayName
                    ?: z.commonRoster.first().displayName
                val season = when {
                    z.biome == TtrpgBiome.SNOW_ALPINE || nb.biome == TtrpgBiome.SNOW_ALPINE -> WorldSeason.WINTER
                    z.biome == TtrpgBiome.MEADOW_FLOWER || nb.biome == TtrpgBiome.MEADOW_FLOWER -> WorldSeason.SPRING
                    z.biome == TtrpgBiome.DESERT_DUNES || nb.biome == TtrpgBiome.VOLCANIC_CALDERA -> WorldSeason.SUMMER
                    else -> WorldSeason.AUTUMN
                }
                corridors.add(
                    MigrationCorridor(
                        fromZoneId = z.id,
                        toZoneId = nb.id,
                        fromX = z.centroidX,
                        fromY = z.centroidY,
                        toX = nb.centroidX,
                        toY = nb.centroidY,
                        season = season,
                        speciesHint = sharedHint
                    )
                )
            }
        }
        val packed = FloatArray(corridors.size * 4)
        for (i in corridors.indices) {
            val c = corridors[i]
            val o = i * 4
            packed[o] = c.fromX
            packed[o + 1] = c.fromY
            packed[o + 2] = c.toX
            packed[o + 3] = c.toY
        }
        return corridors to packed
    }
}
