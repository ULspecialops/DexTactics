package com.example.domain

/**
 * Pure Kotlin all-generation (Gen 1–9) ecological Pokémon placement & encounter roller.
 * Maps PokéAPI/Bulbapedia habitat groups, primary/secondary types, BST tiers, and curated
 * legendary/mythical species into thoughtful biome- and level-scaled TTRPG encounter tables.
 */
object PokemonEcologyEngine {

    /** Includes Box Legendaries, Mythicals, Sub-Legendaries, Ultra Beasts, and Paradox Pokémon. */
    val legendaryAndMythicalIds: Set<Int> get() = PokemonTaxonomy.nonWildRestrictedIds

    val roamingIconicIds: Set<Int> = setOf(
        144, 145, 146, 243, 244, 245, 380, 381, 481, 488, 641, 642, 645, 894, 895, 1001, 1002, 1003, 1004
    )

    fun generationOf(pokemonId: Int): Int = when (pokemonId) {
        in 1..151 -> 1
        in 152..251 -> 2
        in 252..386 -> 3
        in 387..493 -> 4
        in 494..649 -> 5
        in 650..721 -> 6
        in 722..809 -> 7
        in 810..905 -> 8
        in 906..1025 -> 9
        else -> 0 // Alternate forms (>= 10001) or unknown IDs
    }

    private fun typeMask(vararg types: PokeType): Int {
        var mask = 0
        for (t in types) mask = mask or (1 shl t.ordinal)
        return mask
    }

    private val WATER_BIT = 1 shl PokeType.WATER.ordinal
    private val DRAGON_BIT = 1 shl PokeType.DRAGON.ordinal
    private val FLYING_BIT = 1 shl PokeType.FLYING.ordinal
    private val GRASS_BIT = 1 shl PokeType.GRASS.ordinal
    private val FIRE_BIT = 1 shl PokeType.FIRE.ordinal
    private val ICE_BIT = 1 shl PokeType.ICE.ordinal

    private val biomePreferredTypeMasks: IntArray = IntArray(TtrpgBiome.entries.size).also { arr ->
        arr[TtrpgBiome.DEEP_OCEAN.ordinal] = typeMask(PokeType.WATER, PokeType.DRAGON, PokeType.ICE, PokeType.DARK)
        arr[TtrpgBiome.COASTAL_SEA.ordinal] = typeMask(PokeType.WATER, PokeType.FLYING, PokeType.ELECTRIC)
        arr[TtrpgBiome.BEACH_COAST.ordinal] = typeMask(PokeType.WATER, PokeType.GROUND, PokeType.FLYING, PokeType.NORMAL)
        arr[TtrpgBiome.GRASSLAND.ordinal] = typeMask(PokeType.NORMAL, PokeType.GRASS, PokeType.FLYING, PokeType.BUG, PokeType.ELECTRIC)
        arr[TtrpgBiome.MEADOW_FLOWER.ordinal] = typeMask(PokeType.FAIRY, PokeType.GRASS, PokeType.BUG, PokeType.NORMAL, PokeType.PSYCHIC)
        arr[TtrpgBiome.TEMPERATE_FOREST.ordinal] = typeMask(PokeType.GRASS, PokeType.BUG, PokeType.POISON, PokeType.NORMAL, PokeType.DARK, PokeType.FAIRY)
        arr[TtrpgBiome.JUNGLE.ordinal] = typeMask(PokeType.GRASS, PokeType.BUG, PokeType.POISON, PokeType.DRAGON, PokeType.FIGHTING)
        arr[TtrpgBiome.SWAMP_MARSH.ordinal] = typeMask(PokeType.POISON, PokeType.WATER, PokeType.GROUND, PokeType.GHOST, PokeType.BUG)
        arr[TtrpgBiome.DESERT_DUNES.ordinal] = typeMask(PokeType.GROUND, PokeType.ROCK, PokeType.FIRE, PokeType.BUG, PokeType.FIGHTING)
        arr[TtrpgBiome.BADLANDS_CANYON.ordinal] = typeMask(PokeType.ROCK, PokeType.GROUND, PokeType.FIRE, PokeType.FIGHTING, PokeType.DRAGON)
        arr[TtrpgBiome.HIGHLAND_HILLS.ordinal] = typeMask(PokeType.FLYING, PokeType.NORMAL, PokeType.ROCK, PokeType.GRASS, PokeType.FIGHTING)
        arr[TtrpgBiome.MOUNTAIN_PEAK.ordinal] = typeMask(PokeType.ROCK, PokeType.STEEL, PokeType.FLYING, PokeType.FIGHTING, PokeType.ICE, PokeType.DRAGON)
        arr[TtrpgBiome.VOLCANIC_CALDERA.ordinal] = typeMask(PokeType.FIRE, PokeType.ROCK, PokeType.GROUND, PokeType.STEEL, PokeType.DARK)
        arr[TtrpgBiome.TUNDRA.ordinal] = typeMask(PokeType.ICE, PokeType.STEEL, PokeType.WATER, PokeType.GROUND, PokeType.NORMAL)
        arr[TtrpgBiome.SNOW_ALPINE.ordinal] = typeMask(PokeType.ICE, PokeType.FAIRY, PokeType.FLYING, PokeType.PSYCHIC, PokeType.GHOST)
        arr[TtrpgBiome.ANCIENT_RUINS.ordinal] = typeMask(PokeType.GHOST, PokeType.PSYCHIC, PokeType.ROCK, PokeType.DRAGON, PokeType.DARK, PokeType.STEEL)
        arr[TtrpgBiome.URBAN_METRO.ordinal] = typeMask(PokeType.ELECTRIC, PokeType.STEEL, PokeType.NORMAL, PokeType.POISON, PokeType.PSYCHIC, PokeType.DARK)
        arr[TtrpgBiome.FRESHWATER_LAKE.ordinal] = typeMask(PokeType.WATER, PokeType.GRASS, PokeType.FLYING, PokeType.BUG, PokeType.ICE)
        arr[TtrpgBiome.VICTORY_PASS.ordinal] = typeMask(PokeType.DRAGON, PokeType.FIGHTING, PokeType.ROCK, PokeType.STEEL, PokeType.GROUND, PokeType.PSYCHIC)
        arr[TtrpgBiome.HARBOR_PIER.ordinal] = typeMask(PokeType.WATER, PokeType.FLYING, PokeType.ELECTRIC, PokeType.STEEL, PokeType.NORMAL)
    }

    private val fossilBonusBiomes: BooleanArray = BooleanArray(TtrpgBiome.entries.size).also { arr ->
        arr[TtrpgBiome.ANCIENT_RUINS.ordinal] = true
        arr[TtrpgBiome.BADLANDS_CANYON.ordinal] = true
        arr[TtrpgBiome.VOLCANIC_CALDERA.ordinal] = true
    }

    /** Returns affinity score (0..12) for how naturally a Pokémon belongs in `biome`. */
    fun biomeAffinity(types: List<PokeType>, pokemonId: Int, biome: TtrpgBiome): Int {
        if (types.isEmpty()) return if (biome == TtrpgBiome.GRASSLAND) 3 else 1
        val bOrd = biome.ordinal
        val preferredMask = biomePreferredTypeMasks[bOrd]
        var typesMask = 0
        for (i in types.indices) typesMask = typesMask or (1 shl types[i].ordinal)

        // Strict habitat exclusion rules prevent land species from spawning in ocean or fire mons in glaciers
        if (biome == TtrpgBiome.DEEP_OCEAN && (typesMask and (WATER_BIT or DRAGON_BIT)) == 0) return 0
        if (biome == TtrpgBiome.COASTAL_SEA && (typesMask and (WATER_BIT or FLYING_BIT)) == 0) return 0
        if (biome == TtrpgBiome.FRESHWATER_LAKE && (typesMask and (WATER_BIT or FLYING_BIT or GRASS_BIT)) == 0) return 0
        if (biome == TtrpgBiome.SNOW_ALPINE && (typesMask and FIRE_BIT) != 0 && (typesMask and ICE_BIT) == 0) return 0
        if (biome == TtrpgBiome.VOLCANIC_CALDERA && (typesMask and (ICE_BIT or GRASS_BIT)) != 0 && (typesMask and FIRE_BIT) == 0) return 0

        var score = 0
        for (idx in types.indices) {
            if ((preferredMask and (1 shl types[idx].ordinal)) != 0) {
                score += if (idx == 0) 6 else 3
            }
        }
        // Fossil species thrive in ancient ruins, canyons, and quarries
        if (fossilBonusBiomes[bOrd] && pokemonId in PokemonTaxonomy.fossilIds) {
            score += 4
        }
        return score
    }

    /** Fallback starter pool when local Pokédex index hasn't been synced yet. */
    private val builtInFallbackRoster: List<PokemonSummary> = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(10, "caterpie", "Caterpie", listOf(PokeType.BUG), bst = 195),
        PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 251),
        PokemonSummary(17, "pidgeotto", "Pidgeotto", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 349),
        PokemonSummary(19, "rattata", "Rattata", listOf(PokeType.NORMAL), bst = 253),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(37, "vulpix", "Vulpix", listOf(PokeType.FIRE), bst = 299),
        PokemonSummary(43, "oddish", "Oddish", listOf(PokeType.GRASS, PokeType.POISON), bst = 320),
        PokemonSummary(58, "growlithe", "Growlithe", listOf(PokeType.FIRE), bst = 350),
        PokemonSummary(60, "poliwag", "Poliwag", listOf(PokeType.WATER), bst = 300),
        PokemonSummary(63, "abra", "Abra", listOf(PokeType.PSYCHIC), bst = 310),
        PokemonSummary(72, "tentacool", "Tentacool", listOf(PokeType.WATER, PokeType.POISON), bst = 335),
        PokemonSummary(74, "geodude", "Geodude", listOf(PokeType.ROCK, PokeType.GROUND), bst = 300),
        PokemonSummary(81, "magnemite", "Magnemite", listOf(PokeType.ELECTRIC, PokeType.STEEL), bst = 325),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON), bst = 310),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER), bst = 200),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535),
        PokemonSummary(133, "eevee", "Eevee", listOf(PokeType.NORMAL), bst = 325),
        PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING), bst = 580),
        PokemonSummary(145, "zapdos", "Zapdos", listOf(PokeType.ELECTRIC, PokeType.FLYING), bst = 580),
        PokemonSummary(146, "moltres", "Moltres", listOf(PokeType.FIRE, PokeType.FLYING), bst = 580),
        PokemonSummary(147, "dratini", "Dratini", listOf(PokeType.DRAGON), bst = 300),
        PokemonSummary(172, "pichu", "Pichu", listOf(PokeType.ELECTRIC), bst = 205),
        PokemonSummary(179, "mareep", "Mareep", listOf(PokeType.ELECTRIC), bst = 280),
        PokemonSummary(197, "umbreon", "Umbreon", listOf(PokeType.DARK), bst = 525),
        PokemonSummary(212, "scizor", "Scizor", listOf(PokeType.BUG, PokeType.STEEL), bst = 500),
        PokemonSummary(215, "sneasel", "Sneasel", listOf(PokeType.DARK, PokeType.ICE), bst = 430),
        PokemonSummary(220, "swinub", "Swinub", listOf(PokeType.ICE, PokeType.GROUND), bst = 250),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), bst = 600),
        PokemonSummary(249, "lugia", "Lugia", listOf(PokeType.PSYCHIC, PokeType.FLYING), bst = 680),
        PokemonSummary(280, "ralts", "Ralts", listOf(PokeType.PSYCHIC, PokeType.FAIRY), bst = 198),
        PokemonSummary(282, "gardevoir", "Gardevoir", listOf(PokeType.PSYCHIC, PokeType.FAIRY), bst = 518),
        PokemonSummary(304, "aron", "Aron", listOf(PokeType.STEEL, PokeType.ROCK), bst = 330),
        PokemonSummary(306, "aggron", "Aggron", listOf(PokeType.STEEL, PokeType.ROCK), bst = 530),
        PokemonSummary(328, "trapinch", "Trapinch", listOf(PokeType.GROUND), bst = 290),
        PokemonSummary(330, "flygon", "Flygon", listOf(PokeType.GROUND, PokeType.DRAGON), bst = 520),
        PokemonSummary(359, "absol", "Absol", listOf(PokeType.DARK), bst = 465),
        PokemonSummary(376, "metagross", "Metagross", listOf(PokeType.STEEL, PokeType.PSYCHIC), bst = 600),
        PokemonSummary(384, "rayquaza", "Rayquaza", listOf(PokeType.DRAGON, PokeType.FLYING), bst = 680),
        PokemonSummary(443, "gible", "Gible", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 300),
        PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 600),
        PokemonSummary(447, "riolu", "Riolu", listOf(PokeType.FIGHTING), bst = 285),
        PokemonSummary(448, "lucario", "Lucario", listOf(PokeType.FIGHTING, PokeType.STEEL), bst = 525),
        PokemonSummary(473, "mamoswine", "Mamoswine", listOf(PokeType.ICE, PokeType.GROUND), bst = 530),
        PokemonSummary(479, "rotom", "Rotom", listOf(PokeType.ELECTRIC, PokeType.GHOST), bst = 440),
        PokemonSummary(551, "sandile", "Sandile", listOf(PokeType.GROUND, PokeType.DARK), bst = 292),
        PokemonSummary(553, "krookodile", "Krookodile", listOf(PokeType.GROUND, PokeType.DARK), bst = 519),
        PokemonSummary(607, "litwick", "Litwick", listOf(PokeType.GHOST, PokeType.FIRE), bst = 275),
        PokemonSummary(609, "chandelure", "Chandelure", listOf(PokeType.GHOST, PokeType.FIRE), bst = 520),
        PokemonSummary(637, "volcarona", "Volcarona", listOf(PokeType.BUG, PokeType.FIRE), bst = 550),
        PokemonSummary(658, "greninja", "Greninja", listOf(PokeType.WATER, PokeType.DARK), bst = 530),
        PokemonSummary(679, "honedge", "Honedge", listOf(PokeType.STEEL, PokeType.GHOST), bst = 325),
        PokemonSummary(681, "aegislash-shield", "Aegislash", listOf(PokeType.STEEL, PokeType.GHOST), bst = 500),
        PokemonSummary(742, "cutiefly", "Cutiefly", listOf(PokeType.BUG, PokeType.FAIRY), bst = 304),
        PokemonSummary(745, "lycanroc-midday", "Lycanroc", listOf(PokeType.ROCK), bst = 487),
        PokemonSummary(778, "mimikyu-disguised", "Mimikyu", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 476),
        PokemonSummary(821, "rookidee", "Rookidee", listOf(PokeType.FLYING), bst = 245),
        PokemonSummary(823, "corviknight", "Corviknight", listOf(PokeType.FLYING, PokeType.STEEL), bst = 495),
        PokemonSummary(887, "dragapult", "Dragapult", listOf(PokeType.DRAGON, PokeType.GHOST), bst = 600),
        PokemonSummary(957, "tinkatink", "Tinkatink", listOf(PokeType.FAIRY, PokeType.STEEL), bst = 297),
        PokemonSummary(959, "tinkaton", "Tinkaton", listOf(PokeType.FAIRY, PokeType.STEEL), bst = 506),
        PokemonSummary(987, "flutter-mane", "Flutter Mane", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 570),
        PokemonSummary(1002, "chien-pao", "Chien-Pao", listOf(PokeType.DARK, PokeType.ICE), bst = 570),
        PokemonSummary(1004, "chi-yu", "Chi-Yu", listOf(PokeType.DARK, PokeType.FIRE), bst = 570),
        PokemonSummary(1007, "koraidon", "Koraidon", listOf(PokeType.FIGHTING, PokeType.DRAGON), bst = 670),
        PokemonSummary(1008, "miraidon", "Miraidon", listOf(PokeType.ELECTRIC, PokeType.DRAGON), bst = 670)
    )

    private fun usablePool(allPokemon: List<PokemonSummary>, allowedGens: Set<Int>): List<PokemonSummary> {
        val base = if (allPokemon.size >= 40) allPokemon else builtInFallbackRoster
        val filtered = base.filter { generationOf(it.id) in allowedGens }
        return filtered.ifEmpty { base }
    }

    /** Returns strictly non-legendary, non-mythical, non-Paradox, non-Ultra-Beast wild species. */
    internal fun usableNonLegendaryPool(allPokemon: List<PokemonSummary>, allowedGens: Set<Int>): List<PokemonSummary> {
        val base = usablePool(allPokemon, allowedGens)
        val nonLeg = base.filter { it.id !in legendaryAndMythicalIds }
        return nonLeg.ifEmpty { builtInFallbackRoster.filter { it.id !in legendaryAndMythicalIds } }
    }

    /**
     * Builds a coherent encounter table from a tile's connected [HabitatZone] roster.
     * Nearby tiles in the same zone share the same core Common/Uncommon/Rare species,
     * with weather/time/season weight shifts and family-deduplicated border spillover ("Nearby").
     * STRICTLY zero Legendaries, Sub-Legendaries, Mythicals, Paradox Pokémon, or Ultra Beasts.
     */
    fun buildZoneEncounterTable(
        zone: HabitatZone,
        borderNeighbor: HabitatZone?,
        regionMinLevel: Int,
        regionMaxLevel: Int,
        tileDifficulty: Float,
        timeOfDay: TimeOfDay = TimeOfDay.DAY,
        weather: RegionWeather = RegionWeather.CLEAR,
        activeOutbreak: MassOutbreak? = null,
        season: WorldSeason = WorldSeason.SPRING,
        profileCache: Map<Int, SpeciesProfile>? = null,
        activeEvent: WorldEventKind? = null
    ): List<EncounterSlot> {
        val span = (regionMaxLevel - regionMinLevel).coerceAtLeast(4)
        val centerLv = (regionMinLevel + span * tileDifficulty.coerceIn(0f, 1f)).toInt()
        val lvLow = (centerLv - 4).coerceAtLeast(1)
        val lvHigh = (centerLv + 4).coerceAtMost(100)

        val isDuskOrNight = timeOfDay.isNightOrDusk
        val nightBoost = when (timeOfDay) {
            TimeOfDay.NIGHT, TimeOfDay.DUSK -> setOf(PokeType.GHOST, PokeType.DARK, PokeType.PSYCHIC, PokeType.FAIRY)
            TimeOfDay.DAWN -> setOf(PokeType.FLYING, PokeType.BUG, PokeType.GRASS, PokeType.NORMAL)
            TimeOfDay.DAY -> emptySet()
        }
        val weatherBoost = weather.boostedTypes
        val seasonBoost = when (season) {
            WorldSeason.WINTER -> setOf(PokeType.ICE, PokeType.STEEL)
            WorldSeason.SPRING -> setOf(PokeType.FAIRY, PokeType.GRASS)
            WorldSeason.SUMMER -> setOf(PokeType.FIRE, PokeType.BUG)
            WorldSeason.AUTUMN -> setOf(PokeType.GHOST, PokeType.DARK)
        }

        fun weightMod(p: PokemonSummary, baseWeight: Int): Int {
            var w = baseWeight
            if (p.types.any { it in nightBoost }) w += 4
            if (p.types.any { it in weatherBoost }) w += 6
            if (p.types.any { it in seasonBoost }) w += 3
            if (activeEvent == WorldEventKind.STORM_SURGE && (PokeType.ELECTRIC in p.types || PokeType.WATER in p.types)) {
                w *= 2
            }
            if (activeEvent == WorldEventKind.COMET_SHOWER && isDuskOrNight && (PokeType.PSYCHIC in p.types || PokeType.FAIRY in p.types)) {
                w = (w * 3 + 1) / 2 + 4
            }
            return w.coerceAtLeast(1)
        }

        val usedIds = HashSet<Int>()
        val usedFamilies = HashSet<Int>()
        val result = ArrayList<EncounterSlot>(10)

        fun tryAdd(p: PokemonSummary, rarity: String, weight: Int, minL: Int, maxL: Int) {
            if (p.id in legendaryAndMythicalIds || p.id in usedIds) return
            val prof = profileCache?.get(p.id) ?: PokemonTaxonomy.classify(p)
            if (rarity != "Outbreak" && prof.tier == EcologicalTier.PSEUDO_APEX && tileDifficulty < 0.72f) return
            if (prof.familyRoot in usedFamilies && rarity != "Outbreak") return
            usedIds.add(p.id)
            usedFamilies.add(prof.familyRoot)
            val baseReason = HabitatThinker.explainPlacement(p, prof, zone.biome, zone.microClimate, timeOfDay, weather, season)
            val eventNote = when {
                activeEvent == WorldEventKind.STORM_SURGE && (PokeType.ELECTRIC in p.types || PokeType.WATER in p.types) ->
                    " · Storm Surge ×2"
                activeEvent == WorldEventKind.COMET_SHOWER && isDuskOrNight && (PokeType.PSYCHIC in p.types || PokeType.FAIRY in p.types) ->
                    " · Starfall peak (+shiny)"
                activeEvent == WorldEventKind.COMET_SHOWER && isDuskOrNight ->
                    " · Starfall (+shiny)"
                else -> ""
            }
            val tags = HabitatThinker.nicheTagsFor(p.types, prof)
            result.add(
                EncounterSlot(
                    pokemonId = p.id,
                    displayName = p.displayName,
                    types = p.types,
                    rarityLabel = rarity,
                    weight = weight,
                    minLevel = minL,
                    maxLevel = maxL,
                    generation = generationOf(p.id),
                    ecologyReason = baseReason + eventNote,
                    nicheTags = tags,
                    trophicRole = prof.role.name.lowercase().replaceFirstChar { it.uppercase() }
                )
            )
        }

        if (activeOutbreak != null && activeOutbreak.speciesId !in legendaryAndMythicalIds) {
            val obProf = profileCache?.get(activeOutbreak.speciesId) ?: PokemonTaxonomy.classify(
                PokemonSummary(activeOutbreak.speciesId, activeOutbreak.displayName.lowercase(), activeOutbreak.displayName, activeOutbreak.types)
            )
            usedIds.add(activeOutbreak.speciesId)
            usedFamilies.add(obProf.familyRoot)
            result.add(
                EncounterSlot(
                    pokemonId = activeOutbreak.speciesId,
                    displayName = activeOutbreak.displayName,
                    types = activeOutbreak.types,
                    rarityLabel = "Outbreak",
                    weight = 44,
                    minLevel = (activeOutbreak.level - 2).coerceAtLeast(1),
                    maxLevel = (activeOutbreak.level + 2).coerceAtMost(100),
                    generation = generationOf(activeOutbreak.speciesId)
                )
            )
        }

        zone.commonRoster.forEach { p ->
            tryAdd(p, "Common", weightMod(p, 22), lvLow, (lvLow + 4).coerceAtMost(lvHigh))
        }
        zone.uncommonRoster.forEach { p ->
            tryAdd(p, "Uncommon", weightMod(p, 13), (lvLow + 1).coerceAtMost(lvHigh), lvHigh)
        }
        zone.rareRoster.forEach { p ->
            tryAdd(p, "Rare", weightMod(p, 6), centerLv.coerceAtMost(lvHigh), (lvHigh + 2).coerceAtMost(100))
        }

        // Organic spillover: at zone borders, 1 compatible non-duplicate-family species drifts in
        if (borderNeighbor != null) {
            val stray = borderNeighbor.commonRoster.firstOrNull { cand ->
                cand.id !in usedIds && cand.id !in legendaryAndMythicalIds &&
                    (profileCache?.get(cand.id) ?: PokemonTaxonomy.classify(cand)).familyRoot !in usedFamilies
            }
            if (stray != null) {
                tryAdd(stray, "Nearby", weightMod(stray, 8), lvLow, lvHigh)
            }
        }
        return result
    }

    /**
     * Builds a deterministic, AAA-balanced, biome- and progression-matched encounter table.
     * STRICT RULES:
     * - Zero Legendaries, Sub-Legendaries, Mythicals, Paradox Pokémon, or Ultra Beasts.
     * - Zero final-stage Pseudo-Legendaries (BST 600) or Stage 3 Apexes on early routes.
     * - One representative per evolutionary family per table.
     * - Ecological role caps keep Foragers & Flocks dominant over Predators & Apex threats.
     */
    fun buildEncounterTable(
        allPokemon: List<PokemonSummary>,
        biome: TtrpgBiome,
        regionMinLevel: Int,
        regionMaxLevel: Int,
        tileDifficulty: Float,
        allowedGens: Set<Int>,
        seed: Long,
        timeOfDay: TimeOfDay = TimeOfDay.DAY,
        weather: RegionWeather = RegionWeather.CLEAR,
        activeOutbreak: MassOutbreak? = null,
        season: WorldSeason = WorldSeason.SPRING,
        absLatDeg: Float = 28f,
        elevation: Int = 45,
        isIsolatedIsland: Boolean = false,
        profileCache: Map<Int, SpeciesProfile>? = null,
        activeEvent: WorldEventKind? = null
    ): List<EncounterSlot> {
        val nonLeg = usableNonLegendaryPool(allPokemon, allowedGens)
        val isDuskOrNight = timeOfDay.isNightOrDusk
        val nightBoost = when (timeOfDay) {
            TimeOfDay.NIGHT, TimeOfDay.DUSK -> setOf(PokeType.GHOST, PokeType.DARK, PokeType.PSYCHIC, PokeType.FAIRY)
            TimeOfDay.DAWN -> setOf(PokeType.FLYING, PokeType.BUG, PokeType.GRASS, PokeType.NORMAL)
            TimeOfDay.DAY -> emptySet()
        }
        val weatherBoost = weather.boostedTypes

        val scored = nonLeg.mapNotNull { p ->
            var aff = biomeAffinity(p.types, p.id, biome)
            if (aff <= 0) return@mapNotNull null
            val prof = profileCache?.get(p.id) ?: PokemonTaxonomy.classify(p)
            aff += PokemonTaxonomy.environmentBonus(prof, p.types, absLatDeg, elevation, isIsolatedIsland, season)
            if (p.types.any { it in nightBoost }) aff += 2
            if (p.types.any { it in weatherBoost }) aff += 3
            if (activeEvent == WorldEventKind.STORM_SURGE && (PokeType.ELECTRIC in p.types || PokeType.WATER in p.types)) {
                aff *= 2
            }
            if (activeEvent == WorldEventKind.COMET_SHOWER && isDuskOrNight && (PokeType.PSYCHIC in p.types || PokeType.FAIRY in p.types)) {
                aff = (aff * 3 + 1) / 2 + 2
            }
            Triple(p, prof, aff.coerceAtLeast(1))
        }.ifEmpty {
            nonLeg.map { p -> Triple(p, profileCache?.get(p.id) ?: PokemonTaxonomy.classify(p), 1) }
        }

        val span = (regionMaxLevel - regionMinLevel).coerceAtLeast(4)
        val centerLv = (regionMinLevel + span * tileDifficulty.coerceIn(0f, 1f)).toInt()
        val lvLow = (centerLv - 4).coerceAtLeast(1)
        val lvHigh = (centerLv + 4).coerceAtMost(100)

        var rng = BattleRngState(seed)
        val usedIds = HashSet<Int>()
        val usedFamilies = HashSet<Int>()
        val roleCounts = HashMap<EcologicalRole, Int>()

        fun pickWeighted(
            candidates: List<Triple<PokemonSummary, SpeciesProfile, Int>>,
            count: Int
        ): List<PokemonSummary> {
            val picked = ArrayList<PokemonSummary>(count)
            val avail = candidates.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }.toMutableList()
            repeat(count) {
                val eligible = avail.filter {
                    it.first.id !in usedIds &&
                        it.second.familyRoot !in usedFamilies &&
                        (roleCounts[it.second.role] ?: 0) < it.second.role.maxPerZone
                }.ifEmpty {
                    avail.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }
                }
                if (eligible.isEmpty()) return@repeat
                val total = eligible.sumOf { it.third.coerceAtLeast(1) }
                val (r, next) = rng.nextInt(total)
                rng = next
                var acc = 0
                var chosen = eligible.first()
                for (item in eligible) {
                    acc += item.third.coerceAtLeast(1)
                    if (r < acc) { chosen = item; break }
                }
                picked += chosen.first
                usedIds += chosen.first.id
                usedFamilies += chosen.second.familyRoot
                roleCounts[chosen.second.role] = (roleCounts[chosen.second.role] ?: 0) + 1
                avail.removeAll { it.second.familyRoot == chosen.second.familyRoot }
            }
            return picked
        }

        val commonCand = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Common") }
            .ifEmpty { scored.filter { it.second.tier.wildAllowed && it.second.stage <= 2 } }
            .ifEmpty { scored }
        val uncommonCand = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Uncommon") }
            .ifEmpty { scored.filter { it.second.tier.wildAllowed && it.second.tier != EcologicalTier.PSEUDO_APEX } }
            .ifEmpty { scored }
        val rareCand = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Rare") }
            .ifEmpty { scored.filter { it.second.tier.wildAllowed && (tileDifficulty >= 0.72f || it.second.tier != EcologicalTier.PSEUDO_APEX) } }
            .ifEmpty { scored }

        val result = ArrayList<EncounterSlot>(8)
        if (activeOutbreak != null && activeOutbreak.speciesId !in legendaryAndMythicalIds) {
            val obProf = PokemonTaxonomy.classify(
                PokemonSummary(activeOutbreak.speciesId, activeOutbreak.displayName.lowercase(), activeOutbreak.displayName, activeOutbreak.types)
            )
            usedIds += activeOutbreak.speciesId
            usedFamilies += obProf.familyRoot
            result += EncounterSlot(
                pokemonId = activeOutbreak.speciesId,
                displayName = activeOutbreak.displayName,
                types = activeOutbreak.types,
                rarityLabel = "Outbreak",
                weight = 48,
                minLevel = (activeOutbreak.level - 2).coerceAtLeast(1),
                maxLevel = (activeOutbreak.level + 2).coerceAtMost(100),
                generation = generationOf(activeOutbreak.speciesId)
            )
        }
        pickWeighted(commonCand, 3).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Common", 20, lvLow, (lvLow + 4).coerceAtMost(lvHigh), generationOf(p.id))
        }
        pickWeighted(uncommonCand, 2).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Uncommon", 14, (lvLow + 1).coerceAtMost(lvHigh), lvHigh, generationOf(p.id))
        }
        pickWeighted(rareCand, 2).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Rare", 7, centerLv.coerceAtMost(lvHigh), (lvHigh + 2).coerceAtMost(100), generationOf(p.id))
        }
        return result
    }

    fun pickShrineLegendary(
        allPokemon: List<PokemonSummary>,
        biome: TtrpgBiome,
        allowedGens: Set<Int>,
        excludeIds: Set<Int>,
        rng: BattleRngState
    ): Pair<PokemonSummary, BattleRngState> {
        val pool = usablePool(allPokemon, allowedGens)
        val sacredIds = PokemonTaxonomy.mythicalAndBoxIds + PokemonTaxonomy.subLegendaryIds
        val legPool = pool.filter { it.id in sacredIds && it.id !in excludeIds }
            .ifEmpty { pool.filter { it.id in sacredIds } }
            .ifEmpty { pool }
        val matched = legPool.filter { biomeAffinity(it.types, it.id, biome) >= 3 }.ifEmpty { legPool }
        val (idx, next) = rng.nextInt(matched.size)
        val chosen = matched[idx]
        val safeName = PokemonTaxonomy.curatedName(chosen.id, chosen.displayName)
        return chosen.copy(displayName = safeName) to next
    }

    fun rollEncounter(
        table: List<EncounterSlot>,
        biomeName: String,
        seed: Long = System.nanoTime(),
        shinyMultiplier: Int = 1,
        activeEvent: WorldEventKind? = null,
        timeOfDay: TimeOfDay = TimeOfDay.DAY
    ): RolledEncounter? {
        if (table.isEmpty()) return null
        var rng = BattleRngState(seed)
        val total = table.sumOf { it.weight.coerceAtLeast(1) }
        val (pick, n1) = rng.nextInt(total)
        rng = n1
        var acc = 0
        var chosen = table.first()
        for (slot in table) {
            acc += slot.weight.coerceAtLeast(1)
            if (pick < acc) { chosen = slot; break }
        }
        val lvRange = (chosen.maxLevel - chosen.minLevel).coerceAtLeast(0)
        val (lvOff, n2) = rng.nextInt(lvRange + 1)
        rng = n2
        val eventShinyMul = if (activeEvent == WorldEventKind.COMET_SHOWER && timeOfDay.isNightOrDusk) 2 else 1
        val effectiveDenom = (512 / (shinyMultiplier.coerceIn(1, 16) * eventShinyMul)).coerceAtLeast(8)
        val (shinyRoll, _) = rng.nextInt(effectiveDenom)
        return RolledEncounter(
            pokemonId = chosen.pokemonId,
            displayName = chosen.displayName,
            types = chosen.types,
            level = chosen.minLevel + lvOff,
            rarityLabel = chosen.rarityLabel,
            isShiny = shinyRoll == 0,
            generation = chosen.generation,
            biomeName = biomeName
        )
    }

    /** Rolls an ecologically coherent wild pack (alpha leader + companion minions) scaled by role & difficulty. */
    fun rollPackEncounter(
        table: List<EncounterSlot>,
        biomeName: String,
        tileDifficulty: Float,
        seed: Long = System.nanoTime(),
        shinyMultiplier: Int = 1
    ): List<RolledEncounter> {
        val leader = rollEncounter(table, biomeName, seed, shinyMultiplier) ?: return emptyList()
        val prof = PokemonTaxonomy.classify(
            PokemonSummary(leader.pokemonId, leader.displayName.lowercase(), leader.displayName, leader.types)
        )
        val (packSize, _) = PokemonTaxonomy.packSizeFor(prof.role, tileDifficulty, BattleRngState(seed xor 0x51A7L))
        if (packSize <= 1) return listOf(leader)
        val pack = ArrayList<RolledEncounter>(packSize)
        pack.add(leader)
        for (i in 1 until packSize) {
            pack.add(
                leader.copy(
                    level = (leader.level - 2 - (i % 2)).coerceAtLeast(1),
                    isShiny = false
                )
            )
        }
        return pack
    }
}
