package com.example.domain

import kotlin.math.roundToInt

/**
 * Offline level-up evolution candidate resolved from the built-in evolution table.
 */
data class EvolutionCandidate(
    val toSpeciesId: Int,
    val toName: String,
    val minLevel: Int,
    val targetTypes: List<PokeType> = emptyList()
)

data class XpAwardResult(
    val newLevel: Int,
    val newXp: Int,
    val levelsGained: Int,
    val evolutionCandidate: EvolutionCandidate? = null
)

data class PendingEvolutionPrompt(
    val teamId: Long,
    val memberId: Long,
    val nickname: String,
    val level: Int,
    val fromSpeciesId: Int,
    val fromSpeciesName: String,
    val toSpeciesId: Int,
    val toSpeciesName: String,
    val targetTypes: List<PokeType>,
    val oldStats: StatsBlock,
    val newStats: StatsBlock
)

/**
 * Pure-Kotlin battle XP curve (Medium Fast `n^3`), level-up calculator,
 * and offline level-based evolution lookup table.
 */
object XpAndEvolutionEngine {

    private val LEVEL_EVOLUTIONS: Map<Int, EvolutionCandidate> = mapOf(
        // Gen 1 starters & staples
        1 to EvolutionCandidate(2, "Ivysaur", 16, listOf(PokeType.GRASS, PokeType.POISON)),
        2 to EvolutionCandidate(3, "Venusaur", 32, listOf(PokeType.GRASS, PokeType.POISON)),
        4 to EvolutionCandidate(5, "Charmeleon", 16, listOf(PokeType.FIRE)),
        5 to EvolutionCandidate(6, "Charizard", 36, listOf(PokeType.FIRE, PokeType.FLYING)),
        7 to EvolutionCandidate(8, "Wartortle", 16, listOf(PokeType.WATER)),
        8 to EvolutionCandidate(9, "Blastoise", 36, listOf(PokeType.WATER)),
        10 to EvolutionCandidate(11, "Metapod", 7, listOf(PokeType.BUG)),
        11 to EvolutionCandidate(12, "Butterfree", 10, listOf(PokeType.BUG, PokeType.FLYING)),
        13 to EvolutionCandidate(14, "Kakuna", 7, listOf(PokeType.BUG, PokeType.POISON)),
        14 to EvolutionCandidate(15, "Beedrill", 10, listOf(PokeType.BUG, PokeType.POISON)),
        16 to EvolutionCandidate(17, "Pidgeotto", 18, listOf(PokeType.NORMAL, PokeType.FLYING)),
        17 to EvolutionCandidate(18, "Pidgeot", 36, listOf(PokeType.NORMAL, PokeType.FLYING)),
        19 to EvolutionCandidate(20, "Raticate", 20, listOf(PokeType.NORMAL)),
        23 to EvolutionCandidate(24, "Arbok", 22, listOf(PokeType.POISON)),
        29 to EvolutionCandidate(30, "Nidorina", 16, listOf(PokeType.POISON)),
        32 to EvolutionCandidate(33, "Nidorino", 16, listOf(PokeType.POISON)),
        43 to EvolutionCandidate(44, "Gloom", 21, listOf(PokeType.GRASS, PokeType.POISON)),
        60 to EvolutionCandidate(61, "Poliwhirl", 25, listOf(PokeType.WATER)),
        63 to EvolutionCandidate(64, "Kadabra", 16, listOf(PokeType.PSYCHIC)),
        66 to EvolutionCandidate(67, "Machoke", 28, listOf(PokeType.FIGHTING)),
        69 to EvolutionCandidate(70, "Weepinbell", 21, listOf(PokeType.GRASS, PokeType.POISON)),
        74 to EvolutionCandidate(75, "Graveler", 25, listOf(PokeType.ROCK, PokeType.GROUND)),
        92 to EvolutionCandidate(93, "Haunter", 25, listOf(PokeType.GHOST, PokeType.POISON)),
        129 to EvolutionCandidate(130, "Gyarados", 20, listOf(PokeType.WATER, PokeType.FLYING)),
        147 to EvolutionCandidate(148, "Dragonair", 30, listOf(PokeType.DRAGON)),
        148 to EvolutionCandidate(149, "Dragonite", 55, listOf(PokeType.DRAGON, PokeType.FLYING)),
        // Gen 2
        152 to EvolutionCandidate(153, "Bayleef", 16, listOf(PokeType.GRASS)),
        153 to EvolutionCandidate(154, "Meganium", 32, listOf(PokeType.GRASS)),
        155 to EvolutionCandidate(156, "Quilava", 14, listOf(PokeType.FIRE)),
        156 to EvolutionCandidate(157, "Typhlosion", 36, listOf(PokeType.FIRE)),
        158 to EvolutionCandidate(159, "Croconaw", 18, listOf(PokeType.WATER)),
        159 to EvolutionCandidate(160, "Feraligatr", 30, listOf(PokeType.WATER)),
        179 to EvolutionCandidate(180, "Flaaffy", 15, listOf(PokeType.ELECTRIC)),
        180 to EvolutionCandidate(181, "Ampharos", 30, listOf(PokeType.ELECTRIC)),
        246 to EvolutionCandidate(247, "Pupitar", 30, listOf(PokeType.ROCK, PokeType.GROUND)),
        247 to EvolutionCandidate(248, "Tyranitar", 55, listOf(PokeType.ROCK, PokeType.DARK)),
        // Gen 3
        252 to EvolutionCandidate(253, "Grovyle", 16, listOf(PokeType.GRASS)),
        253 to EvolutionCandidate(254, "Sceptile", 36, listOf(PokeType.GRASS)),
        255 to EvolutionCandidate(256, "Combusken", 16, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        256 to EvolutionCandidate(257, "Blaziken", 36, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        258 to EvolutionCandidate(259, "Marshtomp", 16, listOf(PokeType.WATER, PokeType.GROUND)),
        259 to EvolutionCandidate(260, "Swampert", 36, listOf(PokeType.WATER, PokeType.GROUND)),
        280 to EvolutionCandidate(281, "Kirlia", 20, listOf(PokeType.PSYCHIC, PokeType.FAIRY)),
        281 to EvolutionCandidate(282, "Gardevoir", 30, listOf(PokeType.PSYCHIC, PokeType.FAIRY)),
        304 to EvolutionCandidate(305, "Lairon", 32, listOf(PokeType.STEEL, PokeType.ROCK)),
        305 to EvolutionCandidate(306, "Aggron", 42, listOf(PokeType.STEEL, PokeType.ROCK)),
        328 to EvolutionCandidate(329, "Vibrava", 35, listOf(PokeType.GROUND, PokeType.DRAGON)),
        329 to EvolutionCandidate(330, "Flygon", 45, listOf(PokeType.GROUND, PokeType.DRAGON)),
        371 to EvolutionCandidate(372, "Shelgon", 30, listOf(PokeType.DRAGON)),
        372 to EvolutionCandidate(373, "Salamence", 50, listOf(PokeType.DRAGON, PokeType.FLYING)),
        374 to EvolutionCandidate(375, "Metang", 20, listOf(PokeType.STEEL, PokeType.PSYCHIC)),
        375 to EvolutionCandidate(376, "Metagross", 45, listOf(PokeType.STEEL, PokeType.PSYCHIC)),
        // Gen 4
        387 to EvolutionCandidate(388, "Grotle", 18, listOf(PokeType.GRASS)),
        388 to EvolutionCandidate(389, "Torterra", 32, listOf(PokeType.GRASS, PokeType.GROUND)),
        390 to EvolutionCandidate(391, "Monferno", 14, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        391 to EvolutionCandidate(392, "Infernape", 36, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        393 to EvolutionCandidate(394, "Prinplup", 16, listOf(PokeType.WATER)),
        394 to EvolutionCandidate(395, "Empoleon", 36, listOf(PokeType.WATER, PokeType.STEEL)),
        396 to EvolutionCandidate(397, "Staravia", 14, listOf(PokeType.NORMAL, PokeType.FLYING)),
        397 to EvolutionCandidate(398, "Staraptor", 34, listOf(PokeType.NORMAL, PokeType.FLYING)),
        403 to EvolutionCandidate(404, "Luxio", 15, listOf(PokeType.ELECTRIC)),
        404 to EvolutionCandidate(405, "Luxray", 30, listOf(PokeType.ELECTRIC)),
        443 to EvolutionCandidate(444, "Gabite", 24, listOf(PokeType.DRAGON, PokeType.GROUND)),
        444 to EvolutionCandidate(445, "Garchomp", 48, listOf(PokeType.DRAGON, PokeType.GROUND)),
        // Gen 5-9 starters & pseudos
        495 to EvolutionCandidate(496, "Servine", 17, listOf(PokeType.GRASS)),
        496 to EvolutionCandidate(497, "Serperior", 36, listOf(PokeType.GRASS)),
        498 to EvolutionCandidate(499, "Pignite", 17, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        499 to EvolutionCandidate(500, "Emboar", 36, listOf(PokeType.FIRE, PokeType.FIGHTING)),
        501 to EvolutionCandidate(502, "Dewott", 17, listOf(PokeType.WATER)),
        502 to EvolutionCandidate(503, "Samurott", 36, listOf(PokeType.WATER)),
        650 to EvolutionCandidate(651, "Quilladin", 16, listOf(PokeType.GRASS)),
        651 to EvolutionCandidate(652, "Chesnaught", 36, listOf(PokeType.GRASS, PokeType.FIGHTING)),
        653 to EvolutionCandidate(654, "Braixen", 16, listOf(PokeType.FIRE)),
        654 to EvolutionCandidate(655, "Delphox", 36, listOf(PokeType.FIRE, PokeType.PSYCHIC)),
        656 to EvolutionCandidate(657, "Frogadier", 16, listOf(PokeType.WATER)),
        657 to EvolutionCandidate(658, "Greninja", 36, listOf(PokeType.WATER, PokeType.DARK)),
        722 to EvolutionCandidate(723, "Dartrix", 17, listOf(PokeType.GRASS, PokeType.FLYING)),
        723 to EvolutionCandidate(724, "Decidueye", 34, listOf(PokeType.GRASS, PokeType.GHOST)),
        725 to EvolutionCandidate(726, "Torracat", 17, listOf(PokeType.FIRE)),
        726 to EvolutionCandidate(727, "Incineroar", 34, listOf(PokeType.FIRE, PokeType.DARK)),
        728 to EvolutionCandidate(729, "Brionne", 17, listOf(PokeType.WATER)),
        729 to EvolutionCandidate(730, "Primarina", 34, listOf(PokeType.WATER, PokeType.FAIRY)),
        810 to EvolutionCandidate(811, "Thwackey", 16, listOf(PokeType.GRASS)),
        811 to EvolutionCandidate(812, "Rillaboom", 35, listOf(PokeType.GRASS)),
        813 to EvolutionCandidate(814, "Raboot", 16, listOf(PokeType.FIRE)),
        814 to EvolutionCandidate(815, "Cinderace", 35, listOf(PokeType.FIRE)),
        816 to EvolutionCandidate(817, "Drizzile", 16, listOf(PokeType.WATER)),
        817 to EvolutionCandidate(818, "Inteleon", 35, listOf(PokeType.WATER)),
        906 to EvolutionCandidate(907, "Floragato", 16, listOf(PokeType.GRASS)),
        907 to EvolutionCandidate(908, "Meowscarada", 36, listOf(PokeType.GRASS, PokeType.DARK)),
        909 to EvolutionCandidate(910, "Crocalor", 16, listOf(PokeType.FIRE)),
        910 to EvolutionCandidate(911, "Skeledirge", 36, listOf(PokeType.FIRE, PokeType.GHOST)),
        912 to EvolutionCandidate(913, "Quaxwell", 16, listOf(PokeType.WATER)),
        913 to EvolutionCandidate(914, "Quaquaval", 36, listOf(PokeType.WATER, PokeType.FIGHTING))
    )

    fun defaultXpFor(level: Int): Int {
        val lv = level.coerceIn(1, 100)
        return lv * lv * lv
    }

    fun computeBattleXpReward(
        defeatedAvgLevel: Int,
        defeatedCount: Int,
        isTrainerBattle: Boolean,
        isBossOrGym: Boolean
    ): Int {
        val lv = defeatedAvgLevel.coerceIn(1, 100)
        val count = defeatedCount.coerceIn(1, 12)
        val base = (lv * 26 + 40) * count
        val mult = when {
            isBossOrGym -> 1.8
            isTrainerBattle -> 1.35
            else -> 1.0
        }
        return (base * mult).roundToInt().coerceAtLeast(25)
    }

    fun applyXp(
        speciesId: Int,
        currentLevel: Int,
        currentXp: Int,
        xpGain: Int,
        dismissedEvoLevel: Int? = null
    ): XpAwardResult {
        val startLv = currentLevel.coerceIn(1, 100)
        val maxXp = defaultXpFor(100)
        val baseXp = currentXp.coerceAtLeast(defaultXpFor(startLv))
        val newXp = (baseXp.toLong() + xpGain.coerceAtLeast(0).toLong()).coerceAtMost(maxXp.toLong()).toInt()
        var newLv = startLv
        while (newLv < 100 && newXp >= defaultXpFor(newLv + 1)) {
            newLv++
        }
        val gained = newLv - startLv
        val candidate = LEVEL_EVOLUTIONS[speciesId]?.takeIf { evo ->
            newLv >= evo.minLevel && (dismissedEvoLevel == null || newLv > dismissedEvoLevel)
        }
        return XpAwardResult(
            newLevel = newLv,
            newXp = newXp,
            levelsGained = gained,
            evolutionCandidate = candidate
        )
    }

    fun estimateEvolvedBaseStats(baseStats: StatsBlock): StatsBlock {
        fun bump(v: Int): Int = (v * 1.18 + 8).roundToInt().coerceIn(v.coerceAtLeast(1), 255)
        return StatsBlock(
            hp = bump(baseStats.hp),
            atk = bump(baseStats.atk),
            def = bump(baseStats.def),
            spa = bump(baseStats.spa),
            spd = bump(baseStats.spd),
            spe = bump(baseStats.spe)
        )
    }
}
