package com.example.domain

/**
 * Extended offline progression supporting evolution stones/items, friendship, trade,
 * cached PokéAPI evolution-chain tree traversal, and level-up move learning prompts.
 */
enum class EvolutionTriggerMethod(val label: String) {
    LEVEL_UP("Level Up"),
    ITEM("Evolution Item"),
    FRIENDSHIP("Friendship"),
    TRADE("Link Trade")
}

data class ExtendedEvolutionRule(
    val fromSpeciesId: Int,
    val toSpeciesId: Int,
    val toName: String,
    val method: EvolutionTriggerMethod,
    val requiredItemId: String? = null,
    val requiredItemLabel: String? = null,
    val targetTypes: List<PokeType> = emptyList()
)

data class PendingMoveLearnPrompt(
    val teamId: Long,
    val memberId: Long,
    val nickname: String,
    val level: Int,
    val newMoveApiName: String,
    val newMoveDisplayName: String,
    val currentMoves: List<String>
)

data class LevelUpMoveMilestone(
    val speciesId: Int,
    val level: Int,
    val moveApiName: String,
    val displayName: String
)

object EvolutionAndMoveLearnEngine {

    val ITEM_EVOLUTIONS: List<ExtendedEvolutionRule> = listOf(
        ExtendedEvolutionRule(25, 26, "Raichu", EvolutionTriggerMethod.ITEM, "thunder-stone", "Thunder Stone", listOf(PokeType.ELECTRIC)),
        ExtendedEvolutionRule(30, 31, "Nidoqueen", EvolutionTriggerMethod.ITEM, "moon-stone", "Moon Stone", listOf(PokeType.POISON, PokeType.GROUND)),
        ExtendedEvolutionRule(33, 34, "Nidoking", EvolutionTriggerMethod.ITEM, "moon-stone", "Moon Stone", listOf(PokeType.POISON, PokeType.GROUND)),
        ExtendedEvolutionRule(35, 36, "Clefable", EvolutionTriggerMethod.ITEM, "moon-stone", "Moon Stone", listOf(PokeType.FAIRY)),
        ExtendedEvolutionRule(37, 38, "Ninetales", EvolutionTriggerMethod.ITEM, "fire-stone", "Fire Stone", listOf(PokeType.FIRE)),
        ExtendedEvolutionRule(39, 40, "Wigglytuff", EvolutionTriggerMethod.ITEM, "moon-stone", "Moon Stone", listOf(PokeType.NORMAL, PokeType.FAIRY)),
        ExtendedEvolutionRule(44, 45, "Vileplume", EvolutionTriggerMethod.ITEM, "leaf-stone", "Leaf Stone", listOf(PokeType.GRASS, PokeType.POISON)),
        ExtendedEvolutionRule(58, 59, "Arcanine", EvolutionTriggerMethod.ITEM, "fire-stone", "Fire Stone", listOf(PokeType.FIRE)),
        ExtendedEvolutionRule(61, 62, "Poliwrath", EvolutionTriggerMethod.ITEM, "water-stone", "Water Stone", listOf(PokeType.WATER, PokeType.FIGHTING)),
        ExtendedEvolutionRule(70, 71, "Victreebel", EvolutionTriggerMethod.ITEM, "leaf-stone", "Leaf Stone", listOf(PokeType.GRASS, PokeType.POISON)),
        ExtendedEvolutionRule(90, 91, "Cloyster", EvolutionTriggerMethod.ITEM, "water-stone", "Water Stone", listOf(PokeType.WATER, PokeType.ICE)),
        ExtendedEvolutionRule(102, 103, "Exeggutor", EvolutionTriggerMethod.ITEM, "leaf-stone", "Leaf Stone", listOf(PokeType.GRASS, PokeType.PSYCHIC)),
        ExtendedEvolutionRule(120, 121, "Starmie", EvolutionTriggerMethod.ITEM, "water-stone", "Water Stone", listOf(PokeType.WATER, PokeType.PSYCHIC)),
        ExtendedEvolutionRule(133, 134, "Vaporeon", EvolutionTriggerMethod.ITEM, "water-stone", "Water Stone", listOf(PokeType.WATER)),
        ExtendedEvolutionRule(133, 135, "Jolteon", EvolutionTriggerMethod.ITEM, "thunder-stone", "Thunder Stone", listOf(PokeType.ELECTRIC)),
        ExtendedEvolutionRule(133, 136, "Flareon", EvolutionTriggerMethod.ITEM, "fire-stone", "Fire Stone", listOf(PokeType.FIRE)),
        ExtendedEvolutionRule(133, 196, "Espeon", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.PSYCHIC)),
        ExtendedEvolutionRule(133, 197, "Umbreon", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.DARK)),
        ExtendedEvolutionRule(133, 470, "Leafeon", EvolutionTriggerMethod.ITEM, "leaf-stone", "Leaf Stone", listOf(PokeType.GRASS)),
        ExtendedEvolutionRule(133, 471, "Glaceon", EvolutionTriggerMethod.ITEM, "ice-stone", "Ice Stone", listOf(PokeType.ICE)),
        ExtendedEvolutionRule(133, 700, "Sylveon", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.FAIRY)),
        ExtendedEvolutionRule(176, 468, "Togekiss", EvolutionTriggerMethod.ITEM, "shiny-stone", "Shiny Stone", listOf(PokeType.FAIRY, PokeType.FLYING)),
        ExtendedEvolutionRule(198, 430, "Honchkrow", EvolutionTriggerMethod.ITEM, "dusk-stone", "Dusk Stone", listOf(PokeType.DARK, PokeType.FLYING)),
        ExtendedEvolutionRule(200, 429, "Mismagius", EvolutionTriggerMethod.ITEM, "dusk-stone", "Dusk Stone", listOf(PokeType.GHOST)),
        ExtendedEvolutionRule(281, 475, "Gallade", EvolutionTriggerMethod.ITEM, "dawn-stone", "Dawn Stone", listOf(PokeType.PSYCHIC, PokeType.FIGHTING)),
        ExtendedEvolutionRule(315, 407, "Roserade", EvolutionTriggerMethod.ITEM, "shiny-stone", "Shiny Stone", listOf(PokeType.GRASS, PokeType.POISON)),
        ExtendedEvolutionRule(608, 609, "Chandelure", EvolutionTriggerMethod.ITEM, "dusk-stone", "Dusk Stone", listOf(PokeType.GHOST, PokeType.FIRE)),
        ExtendedEvolutionRule(935, 936, "Armarouge", EvolutionTriggerMethod.ITEM, "fire-stone", "Fire Stone", listOf(PokeType.FIRE, PokeType.PSYCHIC)),
        ExtendedEvolutionRule(935, 937, "Ceruledge", EvolutionTriggerMethod.ITEM, "dusk-stone", "Dusk Stone", listOf(PokeType.FIRE, PokeType.GHOST)),
        // Classic Link-Trade evolutions usable via Link Cable item
        ExtendedEvolutionRule(64, 65, "Alakazam", EvolutionTriggerMethod.TRADE, "link-cable", "Link Cable", listOf(PokeType.PSYCHIC)),
        ExtendedEvolutionRule(67, 68, "Machamp", EvolutionTriggerMethod.TRADE, "link-cable", "Link Cable", listOf(PokeType.FIGHTING)),
        ExtendedEvolutionRule(75, 76, "Golem", EvolutionTriggerMethod.TRADE, "link-cable", "Link Cable", listOf(PokeType.ROCK, PokeType.GROUND)),
        ExtendedEvolutionRule(93, 94, "Gengar", EvolutionTriggerMethod.TRADE, "link-cable", "Link Cable", listOf(PokeType.GHOST, PokeType.POISON)),
        ExtendedEvolutionRule(123, 212, "Scizor", EvolutionTriggerMethod.TRADE, "link-cable", "Link Cable", listOf(PokeType.BUG, PokeType.STEEL)),
        // Friendship evolutions triggered via Soothe Bell
        ExtendedEvolutionRule(42, 169, "Crobat", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.POISON, PokeType.FLYING)),
        ExtendedEvolutionRule(113, 242, "Blissey", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.NORMAL)),
        ExtendedEvolutionRule(447, 448, "Lucario", EvolutionTriggerMethod.FRIENDSHIP, "soothe-bell", "Soothe Bell", listOf(PokeType.FIGHTING, PokeType.STEEL))
    )

    val LEVEL_UP_MOVES: List<LevelUpMoveMilestone> = listOf(
        LevelUpMoveMilestone(1, 13, "sleep-powder", "Sleep Powder"),
        LevelUpMoveMilestone(2, 20, "razor-leaf", "Razor Leaf"),
        LevelUpMoveMilestone(3, 32, "petal-dance", "Petal Dance"),
        LevelUpMoveMilestone(4, 17, "flame-burst", "Flame Burst"),
        LevelUpMoveMilestone(5, 28, "flamethrower", "Flamethrower"),
        LevelUpMoveMilestone(6, 36, "air-slash", "Air Slash"),
        LevelUpMoveMilestone(7, 16, "water-pulse", "Water Pulse"),
        LevelUpMoveMilestone(8, 28, "surf", "Surf"),
        LevelUpMoveMilestone(9, 42, "hydro-pump", "Hydro Pump"),
        LevelUpMoveMilestone(25, 24, "thunderbolt", "Thunderbolt"),
        LevelUpMoveMilestone(25, 36, "volt-tackle", "Volt Tackle"),
        LevelUpMoveMilestone(129, 15, "tackle", "Tackle"),
        LevelUpMoveMilestone(130, 20, "bite", "Bite"),
        LevelUpMoveMilestone(130, 32, "dragon-dance", "Dragon Dance"),
        LevelUpMoveMilestone(130, 36, "waterfall", "Waterfall"),
        LevelUpMoveMilestone(92, 22, "shadow-ball", "Shadow Ball"),
        LevelUpMoveMilestone(94, 30, "sludge-bomb", "Sludge Bomb"),
        LevelUpMoveMilestone(147, 30, "dragon-tail", "Dragon Tail"),
        LevelUpMoveMilestone(149, 55, "hurricane", "Hurricane"),
        LevelUpMoveMilestone(247, 35, "rock-slide", "Rock Slide"),
        LevelUpMoveMilestone(248, 55, "crunch", "Crunch"),
        LevelUpMoveMilestone(281, 26, "psychic", "Psychic"),
        LevelUpMoveMilestone(282, 34, "moonblast", "Moonblast"),
        LevelUpMoveMilestone(444, 36, "earthquake", "Earthquake"),
        LevelUpMoveMilestone(445, 48, "dragon-claw", "Dragon Claw"),
        LevelUpMoveMilestone(448, 32, "aura-sphere", "Aura Sphere"),
        LevelUpMoveMilestone(448, 42, "close-combat", "Close Combat"),
        LevelUpMoveMilestone(657, 28, "night-slash", "Night Slash"),
        LevelUpMoveMilestone(658, 36, "water-shuriken", "Water Shuriken")
    )

    fun rulesForSpecies(speciesId: Int): List<ExtendedEvolutionRule> =
        ITEM_EVOLUTIONS.filter { it.fromSpeciesId == speciesId }

    fun findItemEvolution(speciesId: Int, itemId: String): ExtendedEvolutionRule? {
        val norm = itemId.lowercase().trim().replace(' ', '-').replace('_', '-')
        return ITEM_EVOLUTIONS.firstOrNull {
            it.fromSpeciesId == speciesId && it.requiredItemId == norm
        }
    }

    /**
     * Traverses a cached PokéAPI [EvolutionNode] tree offline to find a direct next evolution
     * matching [speciesId] and [newLevel].
     */
    fun findFromCachedChain(
        chainRoot: EvolutionNode?,
        speciesId: Int,
        newLevel: Int
    ): EvolutionCandidate? {
        if (chainRoot == null) return null
        val node = findNode(chainRoot, speciesId) ?: return null
        val next = node.evolvesTo.firstOrNull() ?: return null
        val levelReq = parseMinLevel(next.triggerLabel) ?: return null
        if (newLevel >= levelReq) {
            return EvolutionCandidate(
                toSpeciesId = next.speciesId,
                toName = next.displayName,
                minLevel = levelReq,
                targetTypes = emptyList()
            )
        }
        return null
    }

    private fun findNode(node: EvolutionNode, speciesId: Int): EvolutionNode? {
        if (node.speciesId == speciesId) return node
        node.evolvesTo.forEach { child ->
            findNode(child, speciesId)?.let { return it }
        }
        return null
    }

    /** Extracts a level number from cached trigger labels like `"Lv. 16"` or `"Level 32"`. */
    fun parseMinLevel(triggerLabel: String): Int? {
        val match = Regex("""(?:Lv\.?|Level)\s*(\d+)""", RegexOption.IGNORE_CASE).find(triggerLabel)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..100 }
    }

    /**
     * Returns newly unlocked level-up moves when advancing from [oldLevel] to [newLevel]
     * that aren't already in [existingMoves].
     */
    fun findNewMovesUnlocked(
        speciesId: Int,
        oldLevel: Int,
        newLevel: Int,
        existingMoves: List<String>
    ): List<LevelUpMoveMilestone> {
        if (newLevel <= oldLevel) return emptyList()
        val owned = existingMoves.map { it.lowercase().trim() }.toSet()
        return LEVEL_UP_MOVES.filter { m ->
            m.speciesId == speciesId &&
                m.level in (oldLevel + 1)..newLevel &&
                m.moveApiName !in owned
        }
    }

    /** All known evolution item keys supported in the Bag & Poké Mart. */
    val SUPPORTED_EVO_ITEMS: List<Pair<String, String>> = listOf(
        "fire-stone" to "Fire Stone",
        "water-stone" to "Water Stone",
        "thunder-stone" to "Thunder Stone",
        "leaf-stone" to "Leaf Stone",
        "moon-stone" to "Moon Stone",
        "ice-stone" to "Ice Stone",
        "shiny-stone" to "Shiny Stone",
        "dusk-stone" to "Dusk Stone",
        "dawn-stone" to "Dawn Stone",
        "soothe-bell" to "Soothe Bell",
        "link-cable" to "Link Cable"
    )
}
