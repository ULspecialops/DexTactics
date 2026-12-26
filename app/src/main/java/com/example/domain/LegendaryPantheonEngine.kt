package com.example.domain

/**
 * Pure Kotlin (zero Android imports) Canonical Legendary & Mythical Set Engine.
 *
 * Guarantees lore-coherent set placement across Gen 1–9:
 * - Whenever a subordinate legendary spawns (e.g., Zapdos), EVERY sibling in its set
 *   (Articuno & Moltres) is placed in the same region—or in a biome-matching neighboring
 *   region on the planet if the home region lacks that biome (e.g., glacier vs. volcano).
 * - Trio/Duo Masters (Lugia, Ho-Oh, Rayquaza, Regigigas, Giratina, Kyurem, Zygarde,
 *   Eternatus, Calyrex, Ogerpon, Terapagos, Arceus) and Mythicals are placed as Sealed Sanctums
 *   linked to Pantheon Seal Quests in the Quest Board.
 * - O(1) lookup maps keep runtime checks allocation-free during map panning and rendering.
 */
enum class LegendaryRole { SHRINE, ROAMING, MASTER_SEALED, MYTHICAL_SEALED }

data class LegendaryMemberDef(
    val speciesId: Int,
    val name: String,
    val types: List<PokeType>,
    val preferredBiomes: Set<TtrpgBiome>,
    val role: LegendaryRole,
    val requiresFreshwaterLake: Boolean = false,
    val requiresCoastOrOcean: Boolean = false,
    val epithet: String
)

data class LegendarySetDef(
    val id: String,
    val displayName: String,
    val generation: Int,
    val members: List<LegendaryMemberDef>,
    val master: LegendaryMemberDef? = null
) {
    val allSpeciesIds: Set<Int> by lazy {
        buildSet {
            members.forEach { add(it.speciesId) }
            master?.let { add(it.speciesId) }
        }
    }
}

data class PlacedPantheonMember(
    val setId: String,
    val speciesId: Int,
    val displayName: String,
    val regionId: String,
    val pinId: String,
    val tileX: Int,
    val tileY: Int,
    val role: LegendaryRole,
    val isMaster: Boolean,
    val isSealed: Boolean,
    val discovered: Boolean
)

data class PantheonSetSummary(
    val def: LegendarySetDef,
    val placedMembers: List<PlacedPantheonMember>,
    val placedMaster: PlacedPantheonMember?,
    val discoveredCount: Int,
    val totalSubordinates: Int,
    val isCompleteSetPlaced: Boolean,
    val isMasterUnlocked: Boolean
)

data class PantheonRebuildResult(
    val world: TtrpgWorld,
    val setsPlaced: Int,
    val pinsPlaced: Int,
    val masterSealsCreated: Int,
    val preservedPinsCount: Int
)

object LegendaryPantheonEngine {
    const val SEALED_MASTER_TAG_PREFIX = "[SEALED_MASTER:"
    const val SET_TAG_PREFIX = "[SET:"
    private const val UNLOCKED_TAG_START = "[[PANTHEON_UNLOCKED:"
    private const val UNLOCKED_TAG_END = "]]"

    val allSets: List<LegendarySetDef> = listOf(
        LegendarySetDef(
            id = "kanto_birds",
            displayName = "Legendary Birds",
            generation = 1,
            members = listOf(
                LegendaryMemberDef(144, "Articuno", listOf(PokeType.ICE, PokeType.FLYING),
                    setOf(TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.ROAMING, epithet = "Glacier Wing"),
                LegendaryMemberDef(145, "Zapdos", listOf(PokeType.ELECTRIC, PokeType.FLYING),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.URBAN_METRO, TtrpgBiome.COASTAL_SEA),
                    LegendaryRole.ROAMING, epithet = "Storm Wing"),
                LegendaryMemberDef(146, "Moltres", listOf(PokeType.FIRE, PokeType.FLYING),
                    setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.DESERT_DUNES, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.ROAMING, epithet = "Ember Wing")
            ),
            master = LegendaryMemberDef(249, "Lugia", listOf(PokeType.PSYCHIC, PokeType.FLYING),
                setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA, TtrpgBiome.HARBOR_PIER, TtrpgBiome.ANCIENT_RUINS),
                LegendaryRole.MASTER_SEALED, requiresCoastOrOcean = true, epithet = "Guardian of the Seas")
        ),
        LegendarySetDef(
            id = "johto_beasts",
            displayName = "Legendary Beasts",
            generation = 2,
            members = listOf(
                LegendaryMemberDef(243, "Raikou", listOf(PokeType.ELECTRIC),
                    setOf(TtrpgBiome.GRASSLAND, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.ROAMING, epithet = "Thunder Fang"),
                LegendaryMemberDef(244, "Entei", listOf(PokeType.FIRE),
                    setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.DESERT_DUNES, TtrpgBiome.GRASSLAND),
                    LegendaryRole.ROAMING, epithet = "Volcano Roar"),
                LegendaryMemberDef(245, "Suicune", listOf(PokeType.WATER),
                    setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.BEACH_COAST, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.COASTAL_SEA),
                    LegendaryRole.ROAMING, requiresFreshwaterLake = true, epithet = "North Wind")
            ),
            master = LegendaryMemberDef(250, "Ho-Oh", listOf(PokeType.FIRE, PokeType.FLYING),
                setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.MEADOW_FLOWER),
                LegendaryRole.MASTER_SEALED, epithet = "Rainbow Sovereign")
        ),
        LegendarySetDef(
            id = "hoenn_regis",
            displayName = "Titan Golems",
            generation = 3,
            members = listOf(
                LegendaryMemberDef(377, "Regirock", listOf(PokeType.ROCK),
                    setOf(TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Stone Sentinel"),
                LegendaryMemberDef(378, "Regice", listOf(PokeType.ICE),
                    setOf(TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.SHRINE, epithet = "Frost Sentinel"),
                LegendaryMemberDef(379, "Registeel", listOf(PokeType.STEEL),
                    setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.HIGHLAND_HILLS),
                    LegendaryRole.SHRINE, epithet = "Iron Sentinel")
            ),
            master = LegendaryMemberDef(486, "Regigigas", listOf(PokeType.NORMAL),
                setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA),
                LegendaryRole.MASTER_SEALED, epithet = "Continent Shaper")
        ),
        LegendarySetDef(
            id = "hoenn_eon",
            displayName = "Eon Duo",
            generation = 3,
            members = listOf(
                LegendaryMemberDef(380, "Latias", listOf(PokeType.DRAGON, PokeType.PSYCHIC),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA, TtrpgBiome.TEMPERATE_FOREST),
                    LegendaryRole.ROAMING, requiresCoastOrOcean = true, epithet = "Crimson Jet"),
                LegendaryMemberDef(381, "Latios", listOf(PokeType.DRAGON, PokeType.PSYCHIC),
                    setOf(TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.ROAMING, requiresCoastOrOcean = true, epithet = "Cobalt Jet")
            )
        ),
        LegendarySetDef(
            id = "hoenn_weather",
            displayName = "Super-Ancient Duo",
            generation = 3,
            members = listOf(
                LegendaryMemberDef(382, "Kyogre", listOf(PokeType.WATER),
                    setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA, TtrpgBiome.DEEP_OCEAN),
                    LegendaryRole.SHRINE, requiresCoastOrOcean = true, epithet = "Sea Basin Titan"),
                LegendaryMemberDef(383, "Groudon", listOf(PokeType.GROUND),
                    setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON),
                    LegendaryRole.SHRINE, epithet = "Continent Titan")
            ),
            master = LegendaryMemberDef(384, "Rayquaza", listOf(PokeType.DRAGON, PokeType.FLYING),
                setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE),
                LegendaryRole.MASTER_SEALED, epithet = "Ozone Sovereign")
        ),
        LegendarySetDef(
            id = "sinnoh_lakes",
            displayName = "Lake Guardians",
            generation = 4,
            members = listOf(
                LegendaryMemberDef(480, "Uxie", listOf(PokeType.PSYCHIC),
                    setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE),
                    LegendaryRole.SHRINE, requiresFreshwaterLake = true, epithet = "Being of Knowledge"),
                LegendaryMemberDef(481, "Mesprit", listOf(PokeType.PSYCHIC),
                    setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.TEMPERATE_FOREST),
                    LegendaryRole.ROAMING, requiresFreshwaterLake = true, epithet = "Being of Emotion"),
                LegendaryMemberDef(482, "Azelf", listOf(PokeType.PSYCHIC),
                    setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.SHRINE, requiresFreshwaterLake = true, epithet = "Being of Willpower")
            ),
            master = LegendaryMemberDef(493, "Arceus", listOf(PokeType.NORMAL),
                setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.MOUNTAIN_PEAK),
                LegendaryRole.MASTER_SEALED, epithet = "The Original One")
        ),
        LegendarySetDef(
            id = "sinnoh_creation",
            displayName = "Creation Duo",
            generation = 4,
            members = listOf(
                LegendaryMemberDef(483, "Dialga", listOf(PokeType.STEEL, PokeType.DRAGON),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE),
                    LegendaryRole.SHRINE, epithet = "Lord of Time"),
                LegendaryMemberDef(484, "Palkia", listOf(PokeType.WATER, PokeType.DRAGON),
                    setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.SHRINE, epithet = "Lord of Space")
            ),
            master = LegendaryMemberDef(487, "Giratina", listOf(PokeType.GHOST, PokeType.DRAGON),
                setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SWAMP_MARSH, TtrpgBiome.VOLCANIC_CALDERA),
                LegendaryRole.MASTER_SEALED, epithet = "Renegade Sovereign")
        ),
        LegendarySetDef(
            id = "sinnoh_lunar",
            displayName = "Lunar Duo",
            generation = 4,
            members = listOf(
                LegendaryMemberDef(488, "Cresselia", listOf(PokeType.PSYCHIC),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.BEACH_COAST, TtrpgBiome.TEMPERATE_FOREST),
                    LegendaryRole.ROAMING, requiresCoastOrOcean = true, epithet = "Crescent Blessing"),
                LegendaryMemberDef(491, "Darkrai", listOf(PokeType.DARK),
                    setOf(TtrpgBiome.SWAMP_MARSH, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.TUNDRA),
                    LegendaryRole.MYTHICAL_SEALED, epithet = "Newmoon Shadow")
            )
        ),
        LegendarySetDef(
            id = "unova_swords",
            displayName = "Swords of Justice",
            generation = 5,
            members = listOf(
                LegendaryMemberDef(638, "Cobalion", listOf(PokeType.STEEL, PokeType.FIGHTING),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.TUNDRA),
                    LegendaryRole.SHRINE, epithet = "Iron Will"),
                LegendaryMemberDef(639, "Terrakion", listOf(PokeType.ROCK, PokeType.FIGHTING),
                    setOf(TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.DESERT_DUNES),
                    LegendaryRole.SHRINE, epithet = "Cavern Strength"),
                LegendaryMemberDef(640, "Virizion", listOf(PokeType.GRASS, PokeType.FIGHTING),
                    setOf(TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.JUNGLE),
                    LegendaryRole.SHRINE, epithet = "Grassland Grace")
            ),
            master = LegendaryMemberDef(647, "Keldeo", listOf(PokeType.WATER, PokeType.FIGHTING),
                setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.SWAMP_MARSH, TtrpgBiome.TEMPERATE_FOREST),
                LegendaryRole.MASTER_SEALED, requiresFreshwaterLake = true, epithet = "Colt Resolve")
        ),
        LegendarySetDef(
            id = "unova_forces",
            displayName = "Forces of Nature",
            generation = 5,
            members = listOf(
                LegendaryMemberDef(641, "Tornadus", listOf(PokeType.FLYING),
                    setOf(TtrpgBiome.GRASSLAND, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.COASTAL_SEA),
                    LegendaryRole.ROAMING, epithet = "Cyclone Spirit"),
                LegendaryMemberDef(642, "Thundurus", listOf(PokeType.ELECTRIC, PokeType.FLYING),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.SWAMP_MARSH),
                    LegendaryRole.ROAMING, epithet = "Bolt Spirit"),
                LegendaryMemberDef(645, "Landorus", listOf(PokeType.GROUND, PokeType.FLYING),
                    setOf(TtrpgBiome.DESERT_DUNES, TtrpgBiome.GRASSLAND, TtrpgBiome.BADLANDS_CANYON),
                    LegendaryRole.ROAMING, epithet = "Harvest Guardian"),
                LegendaryMemberDef(905, "Enamorus", listOf(PokeType.FAIRY, PokeType.FLYING),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE),
                    LegendaryRole.ROAMING, epithet = "Spring Herald")
            )
        ),
        LegendarySetDef(
            id = "unova_tao",
            displayName = "Tao Duo",
            generation = 5,
            members = listOf(
                LegendaryMemberDef(643, "Reshiram", listOf(PokeType.DRAGON, PokeType.FIRE),
                    setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.DESERT_DUNES, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Vast White Truth"),
                LegendaryMemberDef(644, "Zekrom", listOf(PokeType.DRAGON, PokeType.ELECTRIC),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.URBAN_METRO),
                    LegendaryRole.SHRINE, epithet = "Deep Black Ideals")
            ),
            master = LegendaryMemberDef(646, "Kyurem", listOf(PokeType.DRAGON, PokeType.ICE),
                setOf(TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA, TtrpgBiome.ANCIENT_RUINS),
                LegendaryRole.MASTER_SEALED, epithet = "Hollow Frost Shell")
        ),
        LegendarySetDef(
            id = "kalos_aura",
            displayName = "Aura Duo",
            generation = 6,
            members = listOf(
                LegendaryMemberDef(716, "Xerneas", listOf(PokeType.FAIRY),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE),
                    LegendaryRole.SHRINE, epithet = "Giver of Life"),
                LegendaryMemberDef(717, "Yveltal", listOf(PokeType.DARK, PokeType.FLYING),
                    setOf(TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.SWAMP_MARSH, TtrpgBiome.VOLCANIC_CALDERA),
                    LegendaryRole.SHRINE, epithet = "Taker of Life")
            ),
            master = LegendaryMemberDef(718, "Zygarde", listOf(PokeType.DRAGON, PokeType.GROUND),
                setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.JUNGLE, TtrpgBiome.MOUNTAIN_PEAK),
                LegendaryRole.MASTER_SEALED, epithet = "Order Monitor")
        ),
        LegendarySetDef(
            id = "alola_tapus",
            displayName = "Island Guardians",
            generation = 7,
            members = listOf(
                LegendaryMemberDef(785, "Tapu Koko", listOf(PokeType.ELECTRIC, PokeType.FAIRY),
                    setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, requiresCoastOrOcean = true, epithet = "Melemele Spirit"),
                LegendaryMemberDef(786, "Tapu Lele", listOf(PokeType.PSYCHIC, PokeType.FAIRY),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Akala Spirit"),
                LegendaryMemberDef(787, "Tapu Bulu", listOf(PokeType.GRASS, PokeType.FAIRY),
                    setOf(TtrpgBiome.JUNGLE, TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.DESERT_DUNES),
                    LegendaryRole.SHRINE, epithet = "Ula'ula Spirit"),
                LegendaryMemberDef(788, "Tapu Fini", listOf(PokeType.WATER, PokeType.FAIRY),
                    setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.SWAMP_MARSH),
                    LegendaryRole.SHRINE, requiresCoastOrOcean = true, epithet = "Poni Spirit")
            )
        ),
        LegendarySetDef(
            id = "galar_heroes",
            displayName = "Hero Duo",
            generation = 8,
            members = listOf(
                LegendaryMemberDef(888, "Zacian", listOf(PokeType.FAIRY, PokeType.STEEL),
                    setOf(TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Crowned Sword"),
                LegendaryMemberDef(889, "Zamazenta", listOf(PokeType.FIGHTING, PokeType.STEEL),
                    setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Crowned Shield")
            ),
            master = LegendaryMemberDef(890, "Eternatus", listOf(PokeType.POISON, PokeType.DRAGON),
                setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.ANCIENT_RUINS),
                LegendaryRole.MASTER_SEALED, epithet = "Darkest Day Core")
        ),
        LegendarySetDef(
            id = "galar_crown",
            displayName = "Crown Steeds",
            generation = 8,
            members = listOf(
                LegendaryMemberDef(896, "Glastrier", listOf(PokeType.ICE),
                    setOf(TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.ROAMING, epithet = "Wild Ice Steed"),
                LegendaryMemberDef(897, "Spectrier", listOf(PokeType.GHOST),
                    setOf(TtrpgBiome.SWAMP_MARSH, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.TEMPERATE_FOREST),
                    LegendaryRole.ROAMING, epithet = "Swift Ghost Steed")
            ),
            master = LegendaryMemberDef(898, "Calyrex", listOf(PokeType.PSYCHIC, PokeType.GRASS),
                setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.ANCIENT_RUINS),
                LegendaryRole.MASTER_SEALED, epithet = "King of Bountiful Harvests")
        ),
        LegendarySetDef(
            id = "paldea_ruin",
            displayName = "Treasures of Ruin",
            generation = 9,
            members = listOf(
                LegendaryMemberDef(1001, "Wo-Chien", listOf(PokeType.DARK, PokeType.GRASS),
                    setOf(TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE, TtrpgBiome.SWAMP_MARSH),
                    LegendaryRole.SHRINE, epithet = "Tablets of Ruin"),
                LegendaryMemberDef(1002, "Chien-Pao", listOf(PokeType.DARK, PokeType.ICE),
                    setOf(TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.SHRINE, epithet = "Sword of Ruin"),
                LegendaryMemberDef(1003, "Ting-Lu", listOf(PokeType.DARK, PokeType.GROUND),
                    setOf(TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.DESERT_DUNES, TtrpgBiome.HIGHLAND_HILLS),
                    LegendaryRole.SHRINE, epithet = "Vessel of Ruin"),
                LegendaryMemberDef(1004, "Chi-Yu", listOf(PokeType.DARK, PokeType.FIRE),
                    setOf(TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.DESERT_DUNES),
                    LegendaryRole.SHRINE, epithet = "Beads of Ruin")
            )
        ),
        LegendarySetDef(
            id = "paldea_loyal",
            displayName = "Loyal Three",
            generation = 9,
            members = listOf(
                LegendaryMemberDef(1014, "Okidogi", listOf(PokeType.POISON, PokeType.FIGHTING),
                    setOf(TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.SWAMP_MARSH),
                    LegendaryRole.SHRINE, epithet = "Toxic Brawler"),
                LegendaryMemberDef(1015, "Munkidori", listOf(PokeType.POISON, PokeType.PSYCHIC),
                    setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Toxic Schemer"),
                LegendaryMemberDef(1016, "Fezandipiti", listOf(PokeType.POISON, PokeType.FAIRY),
                    setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.MOUNTAIN_PEAK),
                    LegendaryRole.SHRINE, epithet = "Toxic Plumage")
            ),
            master = LegendaryMemberDef(1017, "Ogerpon", listOf(PokeType.GRASS),
                setOf(TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.MEADOW_FLOWER),
                LegendaryRole.MASTER_SEALED, epithet = "Masked Guardian")
        ),
        LegendarySetDef(
            id = "paldea_paradox",
            displayName = "Paradox Duo",
            generation = 9,
            members = listOf(
                LegendaryMemberDef(1007, "Koraidon", listOf(PokeType.FIGHTING, PokeType.DRAGON),
                    setOf(TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.JUNGLE),
                    LegendaryRole.SHRINE, epithet = "Winged King"),
                LegendaryMemberDef(1008, "Miraidon", listOf(PokeType.ELECTRIC, PokeType.DRAGON),
                    setOf(TtrpgBiome.URBAN_METRO, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS),
                    LegendaryRole.SHRINE, epithet = "Iron Serpent")
            ),
            master = LegendaryMemberDef(1024, "Terapagos", listOf(PokeType.NORMAL),
                setOf(TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.BEACH_COAST),
                LegendaryRole.MASTER_SEALED, epithet = "Tera Core Sovereign")
        )
    )

    val mythicals: List<LegendaryMemberDef> = listOf(
        LegendaryMemberDef(151, "Mew", listOf(PokeType.PSYCHIC), setOf(TtrpgBiome.JUNGLE, TtrpgBiome.ANCIENT_RUINS), LegendaryRole.MYTHICAL_SEALED, epithet = "Origin Ancestor"),
        LegendaryMemberDef(251, "Celebi", listOf(PokeType.PSYCHIC, PokeType.GRASS), setOf(TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.MEADOW_FLOWER), LegendaryRole.MYTHICAL_SEALED, epithet = "Voice of the Forest"),
        LegendaryMemberDef(385, "Jirachi", listOf(PokeType.STEEL, PokeType.PSYCHIC), setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.ANCIENT_RUINS), LegendaryRole.MYTHICAL_SEALED, epithet = "Wish Star"),
        LegendaryMemberDef(386, "Deoxys", listOf(PokeType.PSYCHIC), setOf(TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.DESERT_DUNES), LegendaryRole.MYTHICAL_SEALED, epithet = "Orbital Anomaly"),
        LegendaryMemberDef(490, "Manaphy", listOf(PokeType.WATER), setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA), LegendaryRole.MYTHICAL_SEALED, requiresCoastOrOcean = true, epithet = "Prince of the Sea"),
        LegendaryMemberDef(492, "Shaymin", listOf(PokeType.GRASS), setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.TEMPERATE_FOREST), LegendaryRole.MYTHICAL_SEALED, epithet = "Gratitude Bloom"),
        LegendaryMemberDef(494, "Victini", listOf(PokeType.PSYCHIC, PokeType.FIRE), setOf(TtrpgBiome.BEACH_COAST, TtrpgBiome.HARBOR_PIER, TtrpgBiome.GRASSLAND), LegendaryRole.MYTHICAL_SEALED, epithet = "Victory Star"),
        LegendaryMemberDef(648, "Meloetta", listOf(PokeType.NORMAL, PokeType.PSYCHIC), setOf(TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.URBAN_METRO), LegendaryRole.MYTHICAL_SEALED, epithet = "Melody Spirit"),
        LegendaryMemberDef(719, "Diancie", listOf(PokeType.ROCK, PokeType.FAIRY), setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.MOUNTAIN_PEAK), LegendaryRole.MYTHICAL_SEALED, epithet = "Jewel Princess"),
        LegendaryMemberDef(802, "Marshadow", listOf(PokeType.FIGHTING, PokeType.GHOST), setOf(TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SWAMP_MARSH), LegendaryRole.MYTHICAL_SEALED, epithet = "Gloom Dweller"),
        LegendaryMemberDef(893, "Zarude", listOf(PokeType.DARK, PokeType.GRASS), setOf(TtrpgBiome.JUNGLE, TtrpgBiome.TEMPERATE_FOREST), LegendaryRole.MYTHICAL_SEALED, epithet = "Rogue Monkey"),
        LegendaryMemberDef(1025, "Pecharunt", listOf(PokeType.POISON, PokeType.GHOST), setOf(TtrpgBiome.SWAMP_MARSH, TtrpgBiome.TEMPERATE_FOREST), LegendaryRole.MYTHICAL_SEALED, epithet = "Subjugation Peach")
    )

    // O(1) lookup indexes (zero iteration churn in hot UI/simulation paths)
    private val setById: Map<String, LegendarySetDef> = allSets.associateBy { it.id }
    private val setBySpeciesId: Map<Int, LegendarySetDef> = buildMap {
        for (set in allSets) {
            for (m in set.members) put(m.speciesId, set)
            set.master?.let { put(it.speciesId, set) }
        }
    }
    private val memberBySpeciesId: Map<Int, LegendaryMemberDef> = buildMap {
        for (set in allSets) {
            for (m in set.members) put(m.speciesId, m)
            set.master?.let { put(it.speciesId, it) }
        }
        for (myth in mythicals) put(myth.speciesId, myth)
    }

    private val mythicalSetDefById: Map<String, LegendarySetDef> = mythicals.associate { myth ->
        val sid = "myth_${myth.speciesId}"
        sid to LegendarySetDef(
            id = sid,
            displayName = "${myth.name} Myth",
            generation = PokemonEcologyEngine.generationOf(myth.speciesId).coerceAtLeast(1),
            members = emptyList(),
            master = myth
        )
    }

    fun setForSpecies(speciesId: Int): LegendarySetDef? = setBySpeciesId[speciesId]
    fun memberDef(speciesId: Int): LegendaryMemberDef? = memberBySpeciesId[speciesId]
    fun setById(setId: String): LegendarySetDef? = setById[setId]

    fun decodeUnlockedSetIds(gmNotes: String): Set<String> {
        val start = gmNotes.indexOf(UNLOCKED_TAG_START)
        if (start < 0) return emptySet()
        val end = gmNotes.indexOf(UNLOCKED_TAG_END, start + UNLOCKED_TAG_START.length)
        if (end < 0) return emptySet()
        val body = gmNotes.substring(start + UNLOCKED_TAG_START.length, end).trim()
        if (body.isEmpty()) return emptySet()
        return body.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun encodeUnlockedSetIds(gmNotes: String, unlocked: Set<String>): String {
        val stripped = run {
            val s = gmNotes.indexOf(UNLOCKED_TAG_START)
            if (s < 0) gmNotes
            else {
                val e = gmNotes.indexOf(UNLOCKED_TAG_END, s)
                if (e < 0) gmNotes else (gmNotes.substring(0, s) + gmNotes.substring(e + UNLOCKED_TAG_END.length)).trim()
            }
        }
        if (unlocked.isEmpty()) return stripped
        val tag = "$UNLOCKED_TAG_START${unlocked.sorted().joinToString(",")}$UNLOCKED_TAG_END"
        return if (stripped.isBlank()) tag else "$stripped\n$tag"
    }

    /**
     * Generates complete Legendary & Mythical set pins across [regions].
     * Guarantees every subordinate member of every selected set is placed in its best-matching
     * biome (preferring the home region, completing across neighboring regions if needed).
     */
    fun placeWorldPantheonSets(
        regions: List<TtrpgRegion>,
        existingPins: List<TtrpgPin>,
        allowedGens: Set<Int>,
        shrineDensity: Int,
        seed: Long,
        allPokemon: List<PokemonSummary> = emptyList(),
        unlockedSetIds: Set<String> = emptySet()
    ): List<TtrpgPin> {
        if (regions.isEmpty()) return emptyList()
        val genSets = allSets.filter { it.generation in allowedGens }.ifEmpty { allSets }
        val targetSetCount = (regions.size + shrineDensity.coerceIn(1, 3) - 1).coerceIn(1, genSets.size)
        var rng = BattleRngState(seed xor 0x7A41D9B5E2C30F11L)

        // Deterministically shuffle candidate sets and pick coherent sets matching region climates
        val pool = genSets.toMutableList()
        val chosenSets = ArrayList<LegendarySetDef>(targetSetCount)
        repeat(targetSetCount) {
            if (pool.isEmpty()) return@repeat
            val (idx, n) = rng.nextInt(pool.size)
            rng = n
            chosenSets.add(pool.removeAt(idx))
        }

        val placedPins = ArrayList<TtrpgPin>()
        val usedCoordsByRegion = HashMap<String, MutableList<Pair<Int, Int>>>()
        existingPins.forEach { p ->
            usedCoordsByRegion.getOrPut(p.regionId) { ArrayList() }.add(p.tileX to p.tileY)
        }
        val usedNames = existingPins.map { it.title }.toMutableSet()
        var seq = 0

        for ((setIdx, set) in chosenSets.withIndex()) {
            val homeRegion = regions[setIdx % regions.size]
            // Order regions starting with homeRegion so sets cluster in one region when biomes match
            val regionOrder = listOf(homeRegion) + regions.filter { it.id != homeRegion.id }

            // 1. Place EVERY subordinate member of the set (zero split trios/duos/quartets!)
            for (member in set.members) {
                val placement = findBestWorldSpot(member, regionOrder, usedCoordsByRegion, rng)
                rng = placement.second
                val (targetRegion, coord) = placement.first
                usedCoordsByRegion.getOrPut(targetRegion.id) { ArrayList() }.add(coord)

                val display = PokemonTaxonomy.curatedName(
                    member.speciesId,
                    allPokemon.firstOrNull { it.id == member.speciesId }?.displayName ?: member.name
                )
                val isSealedMythMember = member.role == LegendaryRole.MYTHICAL_SEALED
                val mythKey = "myth_${member.speciesId}"
                val isMythUnlocked = mythKey in unlockedSetIds || set.id in unlockedSetIds
                val cat = if (member.role == LegendaryRole.ROAMING) TtrpgPinCategory.ROAMING else TtrpgPinCategory.SHRINE
                val title = when {
                    cat == TtrpgPinCategory.ROAMING -> "$display Sighting"
                    isSealedMythMember && !isMythUnlocked -> "Sealed Myth ($display)"
                    else -> WorldNamingEngine.shrine(targetRegion.namingCulture, usedNames, rng).let { (n, nextR) ->
                        rng = nextR; usedNames += n; n
                    }
                }
                val lv = when {
                    cat == TtrpgPinCategory.ROAMING -> ((targetRegion.minLevel + targetRegion.maxLevel) / 2 + 10).coerceIn(45, 78)
                    isSealedMythMember -> (targetRegion.maxLevel + 10).coerceIn(55, 88)
                    else -> (targetRegion.maxLevel + 6).coerceIn(50, 85)
                }
                val biome = targetRegion.biomeAt(coord.first, coord.second)
                val note = if (isSealedMythMember) {
                    val sealTag = if (isMythUnlocked) "" else "$SEALED_MASTER_TAG_PREFIX$mythKey] "
                    "$SET_TAG_PREFIX${set.id}] $sealTag${set.displayName} — $display (${member.epithet}) near ${biome.displayName}. Unlocks via Quest Board seal."
                } else {
                    "$SET_TAG_PREFIX${set.id}] ${set.displayName} — $display (${member.epithet}) near ${biome.displayName}. Complete the full set to awaken ${set.master?.name ?: "its secret"}."
                }
                placedPins.add(
                    TtrpgPin(
                        id = "pan_${targetRegion.id}_${set.id}_${member.speciesId}_${seq++}",
                        regionId = targetRegion.id,
                        tileX = coord.first,
                        tileY = coord.second,
                        category = cat,
                        title = title,
                        specialtyType = member.types.firstOrNull(),
                        recommendedLevel = lv,
                        linkedPokemonIds = listOf(member.speciesId),
                        note = note,
                        discovered = if (isSealedMythMember) isMythUnlocked else false
                    )
                )
            }

            // 2. Place Trio/Duo Master as a quest-sealed sanctum (unlocked once set quest completes!)
            set.master?.let { master ->
                val placement = findBestWorldSpot(master, regionOrder, usedCoordsByRegion, rng)
                rng = placement.second
                val (targetRegion, coord) = placement.first
                usedCoordsByRegion.getOrPut(targetRegion.id) { ArrayList() }.add(coord)
                val masterName = PokemonTaxonomy.curatedName(
                    master.speciesId,
                    allPokemon.firstOrNull { it.id == master.speciesId }?.displayName ?: master.name
                )
                val isUnlocked = set.id in unlockedSetIds
                val sName = WorldNamingEngine.shrine(targetRegion.namingCulture, usedNames, rng).let { (n, nextR) ->
                    rng = nextR; usedNames += n; n
                }
                val siblingNames = set.members.joinToString(", ") { it.name }
                placedPins.add(
                    TtrpgPin(
                        id = "pan_master_${targetRegion.id}_${set.id}_${master.speciesId}_${seq++}",
                        regionId = targetRegion.id,
                        tileX = coord.first,
                        tileY = coord.second,
                        category = TtrpgPinCategory.SHRINE,
                        title = if (isUnlocked) sName else "Sealed Shrine ($masterName)",
                        specialtyType = master.types.firstOrNull(),
                        recommendedLevel = (targetRegion.maxLevel + 12).coerceIn(60, 92),
                        linkedPokemonIds = listOf(master.speciesId),
                        note = "$SET_TAG_PREFIX${set.id}] ${if (isUnlocked) "" else "$SEALED_MASTER_TAG_PREFIX${set.id}] "}Master of ${set.displayName}: $masterName (${master.epithet}). Requires surveying: $siblingNames.",
                        discovered = isUnlocked
                    )
                )
            }
        }

        // 3. Add 1 quest-sealed Mythical anomaly matching allowed generations
        val mythCandidates = mythicals.filter { PokemonEcologyEngine.generationOf(it.speciesId) in allowedGens }
        if (mythCandidates.isNotEmpty() && shrineDensity >= 2) {
            val (mIdx, nextR) = rng.nextInt(mythCandidates.size)
            rng = nextR
            val myth = mythCandidates[mIdx]
            val placement = findBestWorldSpot(myth, regions, usedCoordsByRegion, rng)
            rng = placement.second
            val (targetRegion, coord) = placement.first
            usedCoordsByRegion.getOrPut(targetRegion.id) { ArrayList() }.add(coord)
            val mName = PokemonTaxonomy.curatedName(
                myth.speciesId,
                allPokemon.firstOrNull { it.id == myth.speciesId }?.displayName ?: myth.name
            )
            val mythSetId = "myth_${myth.speciesId}"
            val isMythUnlocked = mythSetId in unlockedSetIds
            val mythTitle = if (isMythUnlocked) {
                WorldNamingEngine.shrine(targetRegion.namingCulture, usedNames, rng).let { (n, nextR) ->
                    rng = nextR; usedNames += n; n
                }
            } else {
                "Sealed Myth ($mName)"
            }
            val mythSealTag = if (isMythUnlocked) "" else "$SEALED_MASTER_TAG_PREFIX$mythSetId] "
            placedPins.add(
                TtrpgPin(
                    id = "pan_myth_${targetRegion.id}_${myth.speciesId}_${seq++}",
                    regionId = targetRegion.id,
                    tileX = coord.first,
                    tileY = coord.second,
                    category = TtrpgPinCategory.SHRINE,
                    title = mythTitle,
                    specialtyType = myth.types.firstOrNull(),
                    recommendedLevel = (targetRegion.maxLevel + 10).coerceIn(55, 88),
                    linkedPokemonIds = listOf(myth.speciesId),
                    note = "$SET_TAG_PREFIX$mythSetId] ${mythSealTag}Mythical anomaly: $mName (${myth.epithet}). Unlocks via Quest Board seal.",
                    discovered = isMythUnlocked
                )
            )
        }

        return placedPins
    }

    private fun findBestWorldSpot(
        member: LegendaryMemberDef,
        regionOrder: List<TtrpgRegion>,
        usedCoordsByRegion: Map<String, List<Pair<Int, Int>>>,
        rngIn: BattleRngState
    ): Pair<Pair<TtrpgRegion, Pair<Int, Int>>, BattleRngState> {
        var bestRegion = regionOrder.first()
        var bestTile = (bestRegion.width / 2) to (bestRegion.height / 2)
        var bestScore = Int.MIN_VALUE
        var rng = rngIn

        for ((rOrder, region) in regionOrder.withIndex()) {
            val existing = usedCoordsByRegion[region.id].orEmpty()
            val minSpacing = (minOf(region.width, region.height) / 9).coerceAtLeast(4)
            val minSpacingSq = minSpacing * minSpacing
            // Home region gets a mild cohesion bonus so sets stay together when biomes match!
            val homeBonus = if (rOrder == 0) 6 else 0

            val step = if (region.width * region.height > 8000) 2 else 1
            var bestInRegionScore = Int.MIN_VALUE
            val topSpots = ArrayList<Pair<Int, Int>>(6)
            for (y in 2 until region.height - 2 step step) {
                for (x in 2 until region.width - 2 step step) {
                    val b = region.biomeAt(x, y)
                    val isUsableLandOrShore = !b.isWater || b == TtrpgBiome.FRESHWATER_LAKE
                    if (!isUsableLandOrShore && !member.requiresCoastOrOcean) continue
                    val score = scoreTileForMember(region, x, y, b, member, existing, minSpacingSq) + homeBonus
                    if (score > bestInRegionScore) {
                        bestInRegionScore = score
                        topSpots.clear()
                        topSpots.add(x to y)
                    } else if (score == bestInRegionScore && topSpots.size < 6) {
                        topSpots.add(x to y)
                    }
                }
            }
            if (topSpots.isNotEmpty() && bestInRegionScore > bestScore) {
                val (pick, n) = rng.nextInt(topSpots.size)
                rng = n
                bestScore = bestInRegionScore
                bestRegion = region
                bestTile = topSpots[pick]
            }
        }
        return (bestRegion to bestTile) to rng
    }

    private fun scoreTileForMember(
        region: TtrpgRegion,
        x: Int,
        y: Int,
        biome: TtrpgBiome,
        member: LegendaryMemberDef,
        existing: List<Pair<Int, Int>>,
        minSpacingSq: Int
    ): Int {
        var score = 0
        if (biome in member.preferredBiomes) score += 28
        if (member.requiresFreshwaterLake) {
            if (biome == TtrpgBiome.FRESHWATER_LAKE || hasNeighborBiome(region, x, y, TtrpgBiome.FRESHWATER_LAKE)) score += 24
        }
        if (member.requiresCoastOrOcean) {
            if (biome == TtrpgBiome.BEACH_COAST || biome == TtrpgBiome.HARBOR_PIER ||
                hasNeighborWater(region, x, y)
            ) score += 16
        }
        val elev = region.elevationAt(x, y)
        if (biome == TtrpgBiome.MOUNTAIN_PEAK || biome == TtrpgBiome.SNOW_ALPINE) {
            score += (elev / 12).coerceAtMost(8)
        }
        if (existing.any { (ex, ey) ->
                val dx = ex - x
                val dy = ey - y
                dx * dx + dy * dy < minSpacingSq
            }
        ) {
            score -= 22
        }
        if (biome.isWater && biome != TtrpgBiome.FRESHWATER_LAKE) score -= 10
        return score
    }

    private fun hasNeighborBiome(region: TtrpgRegion, x: Int, y: Int, target: TtrpgBiome): Boolean {
        for (dy in -1..1) for (dx in -1..1) {
            if ((dx != 0 || dy != 0) && region.inBounds(x + dx, y + dy) && region.biomeAt(x + dx, y + dy) == target) {
                return true
            }
        }
        return false
    }

    private fun hasNeighborWater(region: TtrpgRegion, x: Int, y: Int): Boolean {
        for (dy in -1..1) for (dx in -1..1) {
            if ((dx != 0 || dy != 0) && region.inBounds(x + dx, y + dy) && region.biomeAt(x + dx, y + dy).isWater) {
                return true
            }
        }
        return false
    }

    fun isPinSealedMaster(pin: TtrpgPin): Boolean = pin.note.contains(SEALED_MASTER_TAG_PREFIX)

    fun extractSetId(pin: TtrpgPin): String? {
        val idx = pin.note.indexOf(SET_TAG_PREFIX)
        if (idx >= 0) {
            val end = pin.note.indexOf(']', idx + SET_TAG_PREFIX.length)
            if (end > idx) return pin.note.substring(idx + SET_TAG_PREFIX.length, end)
        }
        val spId = pin.linkedPokemonIds.firstOrNull() ?: return null
        return setBySpeciesId[spId]?.id
    }

    fun extractSealedTagId(pin: TtrpgPin): String? {
        val idx = pin.note.indexOf(SEALED_MASTER_TAG_PREFIX)
        if (idx < 0) return null
        val end = pin.note.indexOf(']', idx + SEALED_MASTER_TAG_PREFIX.length)
        return if (end > idx) pin.note.substring(idx + SEALED_MASTER_TAG_PREFIX.length, end) else null
    }

    /** Computes live completion status for every Pantheon set present in [world]. */
    fun buildPantheonSummaries(world: TtrpgWorld): List<PantheonSetSummary> {
        val unlocked = decodeUnlockedSetIds(world.gmNotes)
        val grouped = HashMap<String, MutableList<PlacedPantheonMember>>()
        for (pin in world.pins) {
            if (pin.category != TtrpgPinCategory.SHRINE && pin.category != TtrpgPinCategory.ROAMING) continue
            val spId = pin.linkedPokemonIds.firstOrNull() ?: continue
            val setId = extractSetId(pin) ?: continue
            val def = setById[setId] ?: mythicalSetDefById[setId] ?: continue
            val isMaster = def.master?.speciesId == spId
            val sealedTagId = extractSealedTagId(pin)
            val isSealed = sealedTagId != null && sealedTagId !in unlocked && setId !in unlocked
            val mDef = memberBySpeciesId[spId]
            val role = mDef?.role ?: if (pin.category == TtrpgPinCategory.ROAMING) LegendaryRole.ROAMING else LegendaryRole.SHRINE
            val name = PokemonTaxonomy.curatedName(spId, mDef?.name)
            grouped.getOrPut(setId) { ArrayList() }.add(
                PlacedPantheonMember(
                    setId = setId,
                    speciesId = spId,
                    displayName = name,
                    regionId = pin.regionId,
                    pinId = pin.id,
                    tileX = pin.tileX,
                    tileY = pin.tileY,
                    role = role,
                    isMaster = isMaster,
                    isSealed = isSealed,
                    discovered = pin.discovered
                )
            )
        }
        return grouped.mapNotNull { (setId, list) ->
            val def = setById[setId] ?: mythicalSetDefById[setId] ?: return@mapNotNull null
            val subs = list.filter { !it.isMaster }
            val master = list.firstOrNull { it.isMaster }
            val discoveredCount = subs.asSequence().filter { it.discovered }.map { it.speciesId }.distinct().count()
            val masterUnlocked = setId in unlocked || (def.members.isNotEmpty() && discoveredCount >= def.members.size)
            PantheonSetSummary(
                def = def,
                placedMembers = subs,
                placedMaster = master,
                discoveredCount = discoveredCount,
                totalSubordinates = def.members.size,
                isCompleteSetPlaced = subs.map { it.speciesId }.toSet().containsAll(def.members.map { it.speciesId }),
                isMasterUnlocked = masterUnlocked
            )
        }.sortedBy { it.def.generation }
    }

    /**
     * Safely rebuilds ecology sets on an existing saved world without losing custom pins,
     * towns, cities, ports, gyms, dungeons, player positions, painted terrain, fog, or GM notes.
     */
    fun rebuildWorldEcologyAndSets(
        world: TtrpgWorld,
        allPokemon: List<PokemonSummary> = emptyList(),
        shrineDensity: Int = 2
    ): PantheonRebuildResult {
        val preservedPins = world.pins.filter { pin ->
            val isPantheonPin = pin.id.startsWith("pan_") ||
                pin.note.contains(SET_TAG_PREFIX) ||
                pin.note.contains(SEALED_MASTER_TAG_PREFIX)
            !isPantheonPin
        }
        val unlocked = decodeUnlockedSetIds(world.gmNotes)
        val newSetPins = placeWorldPantheonSets(
            regions = world.regions,
            existingPins = preservedPins,
            allowedGens = world.allowedGenerations,
            shrineDensity = shrineDensity,
            seed = world.seed,
            allPokemon = allPokemon,
            unlockedSetIds = unlocked
        )
        val rebuiltWorld = world.copy(
            pins = preservedPins + newSetPins,
            updatedAt = System.currentTimeMillis()
        )
        val setsCount = newSetPins.mapNotNull { extractSetId(it) }.distinct().size
        val mastersCount = newSetPins.count { isPinSealedMaster(it) }
        return PantheonRebuildResult(
            world = rebuiltWorld,
            setsPlaced = setsCount,
            pinsPlaced = newSetPins.size,
            masterSealsCreated = mastersCount,
            preservedPinsCount = preservedPins.size
        )
    }
}
