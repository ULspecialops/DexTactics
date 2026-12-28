package com.example.domain

/**
 * Campaign-wide difficulty presets tuning XP flow, enemy scaling, AI tier,
 * prize payouts, and recovery strictness across the RPG campaign.
 */
enum class CampaignDifficulty(
    val label: String,
    val shortLabel: String,
    val description: String,
    val xpMultiplier: Double,
    val enemyLevelOffset: Int,
    val payoutMultiplier: Double,
    val aiSkillBoost: Int,
    val allowFreeCenterHeal: Boolean
) {
    CASUAL(
        label = "Casual",
        shortLabel = "CSL",
        description = "1.35× XP, gentler foes (-2 lv), generous payouts, free healing.",
        xpMultiplier = 1.35,
        enemyLevelOffset = -2,
        payoutMultiplier = 1.30,
        aiSkillBoost = -1,
        allowFreeCenterHeal = true
    ),
    STANDARD(
        label = "Standard",
        shortLabel = "STD",
        description = "Authentic balance: 1.0× XP, standard foes, normal payouts.",
        xpMultiplier = 1.0,
        enemyLevelOffset = 0,
        payoutMultiplier = 1.0,
        aiSkillBoost = 0,
        allowFreeCenterHeal = true
    ),
    HARDCORE(
        label = "Hardcore",
        shortLabel = "HCD",
        description = "0.85× XP, tougher foes (+3 lv), adaptive AI, lean payouts, strict rules.",
        xpMultiplier = 0.85,
        enemyLevelOffset = 3,
        payoutMultiplier = 0.75,
        aiSkillBoost = 1,
        allowFreeCenterHeal = false
    )
}

/**
 * Automatic enforcement toggles when a Nuzlocke run is active.
 */
data class NuzlockeRules(
    val enforcePermadeath: Boolean = true,
    val enforceDupesClause: Boolean = true,
    val enforceShinyClause: Boolean = true
)

/**
 * Unified mixer controls for ambient biome audio, procedural battle/town music, and DS SFX.
 */
data class AudioMixerSettings(
    val ambientEnabled: Boolean = false,
    val battleMusicEnabled: Boolean = false,
    val ambientVolume: Float = 0.28f,
    val musicVolume: Float = 0.24f,
    val sfxVolume: Float = 0.85f
) {
    fun clamped(): AudioMixerSettings = copy(
        ambientVolume = ambientVolume.coerceIn(0f, 1f),
        musicVolume = musicVolume.coerceIn(0f, 1f),
        sfxVolume = sfxVolume.coerceIn(0f, 1f)
    )
}

/**
 * Combined campaign preferences stored outside Room v14 and included in Unified Backup v2.
 */
data class CampaignSettings(
    val difficulty: CampaignDifficulty = CampaignDifficulty.STANDARD,
    val nuzlockeRules: NuzlockeRules = NuzlockeRules(),
    val audio: AudioMixerSettings = AudioMixerSettings(),
    val defeatedTrainerIds: Set<String> = emptySet()
)

enum class BattleMusicTrack(val label: String) {
    NONE("Silent"),
    TOWN("Town Theme"),
    WILD("Wild Encounter"),
    TRAINER("Trainer Battle"),
    GYM_BOSS("Gym / Boss Theme")
}

data class RouteEncounterLegality(
    val allowedToCatch: Boolean,
    val reason: String,
    val isDupe: Boolean = false,
    val isShinyOverride: Boolean = false
)

/**
 * Pure-Kotlin Nuzlocke clause enforcement: permadeath graveyard moves,
 * dupes clause detection by evolution-line root, and shiny clause override.
 */
object NuzlockeEnforcementEngine {

    /**
     * Resolves whether a wild encounter on [routeKey] is catchable under active Nuzlocke rules.
     */
    fun evaluateRouteEncounter(
        routeAlreadyLogged: Boolean,
        speciesId: Int,
        ownedSpeciesIds: Set<Int>,
        isShiny: Boolean,
        rules: NuzlockeRules,
        resolveLineRoot: (Int) -> Int = { it }
    ): RouteEncounterLegality {
        val targetRoot = resolveLineRoot(speciesId)
        val ownedRoots = ownedSpeciesIds.map(resolveLineRoot).toSet()
        val isDupe = targetRoot in ownedRoots

        if (isShiny && rules.enforceShinyClause) {
            return RouteEncounterLegality(
                allowedToCatch = true,
                reason = "Shiny Clause override! Always catchable.",
                isDupe = isDupe,
                isShinyOverride = true
            )
        }
        if (routeAlreadyLogged) {
            return RouteEncounterLegality(
                allowedToCatch = false,
                reason = "Route encounter already logged.",
                isDupe = isDupe
            )
        }
        if (isDupe && rules.enforceDupesClause) {
            return RouteEncounterLegality(
                allowedToCatch = false,
                reason = "Dupes Clause: evolution line already owned. Reroll allowed.",
                isDupe = true
            )
        }
        return RouteEncounterLegality(
            allowedToCatch = true,
            reason = "Valid first route encounter.",
            isDupe = false
        )
    }

    fun shouldSendToGraveyard(
        hpAfterBattle: Int,
        isNuzlockeActive: Boolean,
        rules: NuzlockeRules
    ): Boolean = isNuzlockeActive && rules.enforcePermadeath && hpAfterBattle <= 0

    fun scaleEnemyLevel(baseLevel: Int, difficulty: CampaignDifficulty): Int =
        (baseLevel + difficulty.enemyLevelOffset).coerceIn(1, 100)

    fun scaleXp(rawXp: Int, difficulty: CampaignDifficulty): Int =
        (rawXp * difficulty.xpMultiplier).toInt().coerceAtLeast(10)

    fun scalePayout(rawDollars: Int, difficulty: CampaignDifficulty): Int =
        (rawDollars * difficulty.payoutMultiplier).toInt().coerceAtLeast(0)
}
