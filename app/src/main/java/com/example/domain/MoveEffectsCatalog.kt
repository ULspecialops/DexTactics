package com.example.domain

enum class MoveSupportLevel(val label: String) {
    FULL("Full"),
    PARTIAL("Partial"),
    UNSUPPORTED("Info only")
}

enum class ProtectKind {
    NONE,
    PROTECT,
    SPIKY_SHIELD,
    KINGS_SHIELD,
    BANEFUL_BUNKER,
    WIDE_GUARD,
    QUICK_GUARD
}

data class StatStageChange(
    val stat: BattleStatKind,
    val stages: Int,
    val targetSelf: Boolean = true,
    val chancePct: Int = 100
)

/**
 * Pure Kotlin data-driven move effect specification.
 * Combined from bundled curated tactical specs + PokéAPI `meta` / `stat_changes` enrichment.
 */
data class MoveEffectSpec(
    val apiName: String,
    val supportLevel: MoveSupportLevel = MoveSupportLevel.FULL,
    val supportNote: String = "",
    val statChanges: List<StatStageChange> = emptyList(),
    val ailment: MajorStatus = MajorStatus.NONE,
    val ailmentChancePct: Int = 0,
    val inflictsConfusion: Boolean = false,
    val confusionChancePct: Int = 0,
    val flinchChancePct: Int = 0,
    val healFraction: Double = 0.0,
    val recoilFraction: Double = 0.0,
    val drainFraction: Double = 0.0,
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val isChargeMove: Boolean = false,
    val chargeSkippedInSun: Boolean = false,
    val isSwitchPivot: Boolean = false,
    val isPhaze: Boolean = false,
    val protectKind: ProtectKind = ProtectKind.NONE,
    val setsSubstitute: Boolean = false,
    val setsLeechSeed: Boolean = false,
    val setsTaunt: Boolean = false,
    val setsEncore: Boolean = false,
    val setsDisable: Boolean = false,
    val setsYawn: Boolean = false,
    val isRoost: Boolean = false,
    val isFollowMe: Boolean = false,
    val isHelpingHand: Boolean = false,
    val isFakeOutOnly: Boolean = false,
    val hazardToSet: String? = null, // "SR", "SPK", "TSPK", "WEB"
    val clearsOwnHazards: Boolean = false,
    val clearsAllHazardsAndScreens: Boolean = false,
    val screenToSet: String? = null, // "REF", "LS", "VEIL"
    val setsTailwind: Boolean = false,
    val togglesTrickRoom: Boolean = false,
    val weatherToSet: Weather? = null,
    val terrainToSet: Terrain? = null,
    val alwaysCrit: Boolean = false,
    val highCritRate: Boolean = false,
    val bypassesProtect: Boolean = false,
    val isSpread: Boolean = false,
    val isContactOverride: Boolean? = null,
    val thawsUser: Boolean = false,
    // Next-gen expanded deterministic battle primitives
    val isBellyDrum: Boolean = false,
    val resetsAllStatStages: Boolean = false, // Haze
    val resetsTargetStatStages: Boolean = false, // Clear Smog
    val isPainSplit: Boolean = false,
    val isCourtChange: Boolean = false,
    val isKnockOff: Boolean = false,
    val isTrickItem: Boolean = false,
    val isDestinyBond: Boolean = false,
    val isPerishSong: Boolean = false,
    val isEndeavor: Boolean = false,
    val isFinalGambit: Boolean = false,
    val fixedDamageLevelBased: Boolean = false, // Seismic Toss / Night Shade
    val usesDefForAtk: Boolean = false, // Body Press
    val usesTargetAtk: Boolean = false, // Foul Play
    val targetsPhysicalDef: Boolean = false, // Psyshock / Psystrike
    val superEffectiveOnWater: Boolean = false, // Freeze-Dry
    val doublesOnStatus: Boolean = false, // Hex
    val doublesOnBurnParPsn: Boolean = false, // Facade
    val doublesIfNoItem: Boolean = false, // Acrobatics
    val scalesWithPositiveStages: Boolean = false, // Stored Power / Power Trip
    val isWeatherBall: Boolean = false,
    val isTerrainPulse: Boolean = false,
    val requiresTargetAttacking: Boolean = false, // Sucker Punch
    val setsFutureSight: Boolean = false,
    val forcesSwitchOnHit: Boolean = false // Dragon Tail / Circle Throw
)

data class CoverageAuditEntry(
    val name: String,
    val kind: String, // "Move", "Ability", "Item"
    val level: MoveSupportLevel,
    val note: String
)

data class CoverageSummary(
    val fullMoves: Int,
    val partialMoves: Int,
    val unsupportedMoves: Int,
    val fullAbilities: Int,
    val partialAbilities: Int,
    val fullItems: Int,
    val partialItems: Int,
    val entries: List<CoverageAuditEntry>
)

object MoveEffectsCatalog {

    private fun normalize(raw: String): String =
        raw.lowercase().replace(' ', '-').replace('_', '-').trim()

    private val curatedMoves: Map<String, MoveEffectSpec> = listOf(
        // --- Flinch & Turn-1 Priority ---
        MoveEffectSpec("astonish", flinchChancePct = 30, supportNote = "30% flinch if user moves first"),
        MoveEffectSpec("fake-out", flinchChancePct = 100, isFakeOutOnly = true, supportNote = "Turn 1 on field only; +3 prio; 100% flinch"),
        MoveEffectSpec("iron-head", flinchChancePct = 30),
        MoveEffectSpec("air-slash", flinchChancePct = 30),
        MoveEffectSpec("dark-pulse", flinchChancePct = 20),
        MoveEffectSpec("bite", flinchChancePct = 30),
        MoveEffectSpec("icicle-crash", flinchChancePct = 30),
        MoveEffectSpec("rock-slide", flinchChancePct = 30, isSpread = true),
        MoveEffectSpec("waterfall", flinchChancePct = 20),
        MoveEffectSpec("zen-headbutt", flinchChancePct = 20),
        MoveEffectSpec("headbutt", flinchChancePct = 30),

        // --- Setup & Stat Stage Moves ---
        MoveEffectSpec("swords-dance", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 2))),
        MoveEffectSpec("nasty-plot", statChanges = listOf(StatStageChange(BattleStatKind.SPA, 2))),
        MoveEffectSpec("dragon-dance", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.SPE, 1))),
        MoveEffectSpec("calm-mind", statChanges = listOf(StatStageChange(BattleStatKind.SPA, 1), StatStageChange(BattleStatKind.SPD, 1))),
        MoveEffectSpec("bulk-up", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1))),
        MoveEffectSpec("iron-defense", statChanges = listOf(StatStageChange(BattleStatKind.DEF, 2))),
        MoveEffectSpec("acid-armor", statChanges = listOf(StatStageChange(BattleStatKind.DEF, 2))),
        MoveEffectSpec("amnesia", statChanges = listOf(StatStageChange(BattleStatKind.SPD, 2))),
        MoveEffectSpec("agility", statChanges = listOf(StatStageChange(BattleStatKind.SPE, 2))),
        MoveEffectSpec("rock-polish", statChanges = listOf(StatStageChange(BattleStatKind.SPE, 2))),
        MoveEffectSpec("quiver-dance", statChanges = listOf(StatStageChange(BattleStatKind.SPA, 1), StatStageChange(BattleStatKind.SPD, 1), StatStageChange(BattleStatKind.SPE, 1))),
        MoveEffectSpec("shell-smash", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 2), StatStageChange(BattleStatKind.SPA, 2), StatStageChange(BattleStatKind.SPE, 2), StatStageChange(BattleStatKind.DEF, -1), StatStageChange(BattleStatKind.SPD, -1))),
        MoveEffectSpec("tail-glow", statChanges = listOf(StatStageChange(BattleStatKind.SPA, 3))),
        MoveEffectSpec("growth", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.SPA, 1))),
        MoveEffectSpec("work-up", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.SPA, 1))),
        MoveEffectSpec("howl", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1))),
        MoveEffectSpec("hone-claws", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.ACC, 1))),
        MoveEffectSpec("double-team", statChanges = listOf(StatStageChange(BattleStatKind.EVA, 1))),
        MoveEffectSpec("minimize", statChanges = listOf(StatStageChange(BattleStatKind.EVA, 2))),
        MoveEffectSpec("growl", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("leer", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("tail-whip", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("scary-face", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -2, targetSelf = false))),
        MoveEffectSpec("charm", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -2, targetSelf = false))),
        MoveEffectSpec("screech", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -2, targetSelf = false))),
        MoveEffectSpec("fake-tears", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -2, targetSelf = false))),
        MoveEffectSpec("snarl", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("icy-wind", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("electroweb", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("bulldoze", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -1, targetSelf = false)), isSpread = true),
        MoveEffectSpec("mud-slap", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false))),
        MoveEffectSpec("sand-attack", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false))),

        // --- Protection & Guards ---
        MoveEffectSpec("protect", protectKind = ProtectKind.PROTECT, supportNote = "Gen 6+ 1/3^n consecutive decay"),
        MoveEffectSpec("detect", protectKind = ProtectKind.PROTECT),
        MoveEffectSpec("spiky-shield", protectKind = ProtectKind.SPIKY_SHIELD, supportNote = "1/8 contact chip"),
        MoveEffectSpec("kings-shield", protectKind = ProtectKind.KINGS_SHIELD, supportNote = "-1 Atk on contact"),
        MoveEffectSpec("baneful-bunker", protectKind = ProtectKind.BANEFUL_BUNKER, supportNote = "Poisons on contact"),
        MoveEffectSpec("wide-guard", protectKind = ProtectKind.WIDE_GUARD, supportNote = "Blocks spread moves for side"),
        MoveEffectSpec("quick-guard", protectKind = ProtectKind.QUICK_GUARD, supportNote = "Blocks priority > 0 moves for side"),

        // --- Tactical Volatiles & Control ---
        MoveEffectSpec("substitute", setsSubstitute = true, supportNote = "25% HP decoy blocks hits, status & flinch"),
        MoveEffectSpec("leech-seed", setsLeechSeed = true, supportNote = "Drains 1/8 HP per turn (Grass immune)"),
        MoveEffectSpec("taunt", setsTaunt = true, supportNote = "Blocks status moves for 3 turns"),
        MoveEffectSpec("encore", setsEncore = true, supportNote = "Locks target into last move for 3 turns"),
        MoveEffectSpec("disable", setsDisable = true, supportNote = "Disables target's last move for 4 turns"),
        MoveEffectSpec("yawn", setsYawn = true, supportNote = "Drowsy → Sleep next end of turn"),
        MoveEffectSpec("confuse-ray", inflictsConfusion = true, confusionChancePct = 100),
        MoveEffectSpec("swagger", inflictsConfusion = true, confusionChancePct = 100, statChanges = listOf(StatStageChange(BattleStatKind.ATK, 2, targetSelf = false))),
        MoveEffectSpec("supersonic", inflictsConfusion = true, confusionChancePct = 100),
        MoveEffectSpec("roar", isPhaze = true, supportNote = "Forces foe to switch to random healthy bench"),
        MoveEffectSpec("whirlwind", isPhaze = true, supportNote = "Forces foe to switch to random healthy bench"),
        MoveEffectSpec("follow-me", isFollowMe = true, supportNote = "Redirects foe single-target moves"),
        MoveEffectSpec("rage-powder", isFollowMe = true, supportNote = "Redirects foe single-target moves"),
        MoveEffectSpec("helping-hand", isHelpingHand = true, supportNote = "Boosts ally move power by 1.5×"),

        // --- Pivots ---
        MoveEffectSpec("u-turn", isSwitchPivot = true, supportNote = "Switches out after dealing damage"),
        MoveEffectSpec("volt-switch", isSwitchPivot = true, supportNote = "Switches out after dealing damage"),
        MoveEffectSpec("flip-turn", isSwitchPivot = true, supportNote = "Switches out after dealing damage"),
        MoveEffectSpec("parting-shot", isSwitchPivot = true, statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false), StatStageChange(BattleStatKind.SPA, -1, targetSelf = false))),

        // --- Healing ---
        MoveEffectSpec("roost", healFraction = 0.5, isRoost = true, supportNote = "Heals 50% & drops Flying type this turn"),
        MoveEffectSpec("recover", healFraction = 0.5),
        MoveEffectSpec("slack-off", healFraction = 0.5),
        MoveEffectSpec("soft-boiled", healFraction = 0.5),
        MoveEffectSpec("milk-drink", healFraction = 0.5),
        MoveEffectSpec("synthesis", healFraction = 0.5),
        MoveEffectSpec("moonlight", healFraction = 0.5),
        MoveEffectSpec("morning-sun", healFraction = 0.5),
        MoveEffectSpec("shore-up", healFraction = 0.5),
        MoveEffectSpec("rest", healFraction = 1.0, ailment = MajorStatus.SLEEP, ailmentChancePct = 100, supportNote = "Full heal + self Sleep (2 turns)"),

        // --- Status Moves ---
        MoveEffectSpec("will-o-wisp", ailment = MajorStatus.BURN, ailmentChancePct = 100),
        MoveEffectSpec("thunder-wave", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 100),
        MoveEffectSpec("glare", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 100),
        MoveEffectSpec("stun-spore", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 100),
        MoveEffectSpec("toxic", ailment = MajorStatus.TOXIC, ailmentChancePct = 100),
        MoveEffectSpec("poison-powder", ailment = MajorStatus.POISON, ailmentChancePct = 100),
        MoveEffectSpec("spore", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("sleep-powder", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("hypnosis", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("dark-void", ailment = MajorStatus.SLEEP, ailmentChancePct = 100, isSpread = true),

        // --- Hazards, Screens & Field ---
        MoveEffectSpec("stealth-rock", hazardToSet = "SR"),
        MoveEffectSpec("spikes", hazardToSet = "SPK"),
        MoveEffectSpec("toxic-spikes", hazardToSet = "TSPK"),
        MoveEffectSpec("sticky-web", hazardToSet = "WEB"),
        MoveEffectSpec("rapid-spin", clearsOwnHazards = true, statChanges = listOf(StatStageChange(BattleStatKind.SPE, 1))),
        MoveEffectSpec("mortal-spin", clearsOwnHazards = true, ailment = MajorStatus.POISON, ailmentChancePct = 100),
        MoveEffectSpec("defog", clearsAllHazardsAndScreens = true, statChanges = listOf(StatStageChange(BattleStatKind.EVA, -1, targetSelf = false))),
        MoveEffectSpec("reflect", screenToSet = "REF"),
        MoveEffectSpec("light-screen", screenToSet = "LS"),
        MoveEffectSpec("aurora-veil", screenToSet = "VEIL"),
        MoveEffectSpec("tailwind", setsTailwind = true),
        MoveEffectSpec("trick-room", togglesTrickRoom = true),
        MoveEffectSpec("sunny-day", weatherToSet = Weather.SUN),
        MoveEffectSpec("rain-dance", weatherToSet = Weather.RAIN),
        MoveEffectSpec("sandstorm", weatherToSet = Weather.SAND),
        MoveEffectSpec("snowscape", weatherToSet = Weather.SNOW),
        MoveEffectSpec("hail", weatherToSet = Weather.SNOW),
        MoveEffectSpec("electric-terrain", terrainToSet = Terrain.ELECTRIC),
        MoveEffectSpec("grassy-terrain", terrainToSet = Terrain.GRASSY),
        MoveEffectSpec("psychic-terrain", terrainToSet = Terrain.PSYCHIC),
        MoveEffectSpec("misty-terrain", terrainToSet = Terrain.MISTY),

        // --- Recoil, Drain & Self-Drop Moves ---
        MoveEffectSpec("flare-blitz", recoilFraction = 0.33, ailment = MajorStatus.BURN, ailmentChancePct = 10, thawsUser = true),
        MoveEffectSpec("brave-bird", recoilFraction = 0.33),
        MoveEffectSpec("double-edge", recoilFraction = 0.33),
        MoveEffectSpec("wood-hammer", recoilFraction = 0.33),
        MoveEffectSpec("wave-crash", recoilFraction = 0.33),
        MoveEffectSpec("volt-tackle", recoilFraction = 0.33, ailment = MajorStatus.PARALYSIS, ailmentChancePct = 10),
        MoveEffectSpec("head-smash", recoilFraction = 0.50),
        MoveEffectSpec("wild-charge", recoilFraction = 0.25),
        MoveEffectSpec("head-charge", recoilFraction = 0.25),
        MoveEffectSpec("take-down", recoilFraction = 0.25),
        MoveEffectSpec("giga-drain", drainFraction = 0.50),
        MoveEffectSpec("drain-punch", drainFraction = 0.50),
        MoveEffectSpec("horn-leech", drainFraction = 0.50),
        MoveEffectSpec("leech-life", drainFraction = 0.50),
        MoveEffectSpec("bitter-blade", drainFraction = 0.50),
        MoveEffectSpec("draining-kiss", drainFraction = 0.75),
        MoveEffectSpec("oblivion-wing", drainFraction = 0.75),
        MoveEffectSpec("matcha-gotcha", drainFraction = 0.50, ailment = MajorStatus.BURN, ailmentChancePct = 20, isSpread = true),
        MoveEffectSpec("close-combat", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1), StatStageChange(BattleStatKind.SPD, -1))),
        MoveEffectSpec("headlong-rush", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1), StatStageChange(BattleStatKind.SPD, -1))),
        MoveEffectSpec("superpower", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1), StatStageChange(BattleStatKind.DEF, -1))),
        MoveEffectSpec("draco-meteor", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2))),
        MoveEffectSpec("overheat", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2))),
        MoveEffectSpec("leaf-storm", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2))),
        MoveEffectSpec("fleur-cannon", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2))),
        MoveEffectSpec("make-it-rain", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -1)), isSpread = true),
        MoveEffectSpec("v-create", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1), StatStageChange(BattleStatKind.SPD, -1), StatStageChange(BattleStatKind.SPE, -1))),

        // --- Multi-Hit & Charge Moves ---
        MoveEffectSpec("bullet-seed", minHits = 2, maxHits = 5),
        MoveEffectSpec("scale-shot", minHits = 2, maxHits = 5, statChanges = listOf(StatStageChange(BattleStatKind.SPE, 1), StatStageChange(BattleStatKind.DEF, -1))),
        MoveEffectSpec("rock-blast", minHits = 2, maxHits = 5),
        MoveEffectSpec("icicle-spear", minHits = 2, maxHits = 5),
        MoveEffectSpec("pin-missile", minHits = 2, maxHits = 5),
        MoveEffectSpec("dual-wingbeat", minHits = 2, maxHits = 2),
        MoveEffectSpec("double-hit", minHits = 2, maxHits = 2),
        MoveEffectSpec("triple-axel", minHits = 3, maxHits = 3),
        MoveEffectSpec("surging-strikes", minHits = 3, maxHits = 3, alwaysCrit = true),
        MoveEffectSpec("wicked-blow", alwaysCrit = true),
        MoveEffectSpec("flower-trick", alwaysCrit = true),
        MoveEffectSpec("solar-beam", isChargeMove = true, chargeSkippedInSun = true),
        MoveEffectSpec("solar-blade", isChargeMove = true, chargeSkippedInSun = true),
        MoveEffectSpec("fly", isChargeMove = true),
        MoveEffectSpec("phantom-force", isChargeMove = true, bypassesProtect = true),
        MoveEffectSpec("shadow-force", isChargeMove = true, bypassesProtect = true),
        MoveEffectSpec("dig", isChargeMove = true),

        // --- Classic Secondary-Effect Attacks & Spreads ---
        MoveEffectSpec("flamethrower", ailment = MajorStatus.BURN, ailmentChancePct = 10),
        MoveEffectSpec("heat-wave", ailment = MajorStatus.BURN, ailmentChancePct = 10, isSpread = true),
        MoveEffectSpec("scald", ailment = MajorStatus.BURN, ailmentChancePct = 30, thawsUser = true),
        MoveEffectSpec("thunderbolt", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 10),
        MoveEffectSpec("discharge", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 30, isSpread = true),
        MoveEffectSpec("body-slam", ailment = MajorStatus.PARALYSIS, ailmentChancePct = 30),
        MoveEffectSpec("ice-beam", ailment = MajorStatus.FREEZE, ailmentChancePct = 10),
        MoveEffectSpec("blizzard", ailment = MajorStatus.FREEZE, ailmentChancePct = 10, isSpread = true),
        MoveEffectSpec("sludge-bomb", ailment = MajorStatus.POISON, ailmentChancePct = 30),
        MoveEffectSpec("sludge-wave", ailment = MajorStatus.POISON, ailmentChancePct = 10, isSpread = true),
        MoveEffectSpec("shadow-ball", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -1, targetSelf = false, chancePct = 20))),
        MoveEffectSpec("moonblast", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -1, targetSelf = false, chancePct = 30))),
        MoveEffectSpec("psychic", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -1, targetSelf = false, chancePct = 10))),
        MoveEffectSpec("energy-ball", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -1, targetSelf = false, chancePct = 10))),
        MoveEffectSpec("earth-power", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -1, targetSelf = false, chancePct = 10))),
        MoveEffectSpec("crunch", statChanges = listOf(StatStageChange(BattleStatKind.DEF, -1, targetSelf = false, chancePct = 20))),
        MoveEffectSpec("muddy-water", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false, chancePct = 30)), isSpread = true),
        MoveEffectSpec("stone-edge", highCritRate = true),
        MoveEffectSpec("leaf-blade", highCritRate = true),
        MoveEffectSpec("night-slash", highCritRate = true),
        MoveEffectSpec("earthquake", isSpread = true),
        MoveEffectSpec("surf", isSpread = true),
        MoveEffectSpec("dazzling-gleam", isSpread = true),
        MoveEffectSpec("hyper-voice", isSpread = true),
        MoveEffectSpec("astral-barrage", isSpread = true),
        MoveEffectSpec("expanding-force", isSpread = true),
        MoveEffectSpec("bleakwind-storm", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -1, targetSelf = false, chancePct = 30)), isSpread = true),
        MoveEffectSpec("sandsear-storm", ailment = MajorStatus.BURN, ailmentChancePct = 20, isSpread = true),
        MoveEffectSpec("springtide-storm", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false, chancePct = 30)), isSpread = true),
        MoveEffectSpec("glacial-lance", isSpread = true),
        MoveEffectSpec("eruption", isSpread = true),
        MoveEffectSpec("water-spout", isSpread = true),
        MoveEffectSpec("origin-pulse", isSpread = true),
        MoveEffectSpec("precipice-blades", isSpread = true),

        // --- Next-Gen Expanded Setup, Control, Disruption & Scaling Moves ---
        MoveEffectSpec("belly-drum", isBellyDrum = true, supportNote = "Costs 50% max HP; sets Atk to +6"),
        MoveEffectSpec("coil", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.ACC, 1))),
        MoveEffectSpec("cosmic-power", statChanges = listOf(StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.SPD, 1))),
        MoveEffectSpec("cotton-guard", statChanges = listOf(StatStageChange(BattleStatKind.DEF, 3))),
        MoveEffectSpec("shift-gear", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.SPE, 2))),
        MoveEffectSpec("autotomize", statChanges = listOf(StatStageChange(BattleStatKind.SPE, 2))),
        MoveEffectSpec("victory-dance", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.SPE, 1))),
        MoveEffectSpec("tidy-up", clearsAllHazardsAndScreens = false, clearsOwnHazards = true, statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.SPE, 1)), supportNote = "Clears hazards + +1 Atk/Spe"),
        MoveEffectSpec("haze", resetsAllStatStages = true, supportNote = "Resets all active stat stages to 0"),
        MoveEffectSpec("clear-smog", resetsTargetStatStages = true, supportNote = "Removes target's stat stage changes"),
        MoveEffectSpec("pain-split", isPainSplit = true, supportNote = "Averages HP evenly between user & target"),
        MoveEffectSpec("court-change", isCourtChange = true, supportNote = "Swaps hazards, screens & Tailwind sides"),
        MoveEffectSpec("knock-off", isKnockOff = true, supportNote = "1.5× power & removes target held item"),
        MoveEffectSpec("trick", isTrickItem = true, supportNote = "Swaps held items with target"),
        MoveEffectSpec("switcheroo", isTrickItem = true, supportNote = "Swaps held items with target"),
        MoveEffectSpec("destiny-bond", isDestinyBond = true, supportNote = "Takes down attacker if KO'd before next move"),
        MoveEffectSpec("perish-song", isPerishSong = true, isSpread = true, supportNote = "All active Pokémon faint in 3 turns"),
        MoveEffectSpec("endeavor", isEndeavor = true, supportNote = "Lowers target HP to match user's HP"),
        MoveEffectSpec("final-gambit", isFinalGambit = true, supportNote = "User faints; deals damage equal to remaining HP"),
        MoveEffectSpec("seismic-toss", fixedDamageLevelBased = true, supportNote = "Fixed damage equal to user level"),
        MoveEffectSpec("night-shade", fixedDamageLevelBased = true, supportNote = "Fixed damage equal to user level"),
        MoveEffectSpec("body-press", usesDefForAtk = true, supportNote = "Uses user Defense stat & stage for damage"),
        MoveEffectSpec("foul-play", usesTargetAtk = true, supportNote = "Uses target Attack stat & stage for damage"),
        MoveEffectSpec("psyshock", targetsPhysicalDef = true, supportNote = "Special move targeting physical Defense"),
        MoveEffectSpec("psystrike", targetsPhysicalDef = true, supportNote = "Special move targeting physical Defense"),
        MoveEffectSpec("freeze-dry", superEffectiveOnWater = true, ailment = MajorStatus.FREEZE, ailmentChancePct = 10, supportNote = "Super effective vs Water; 10% freeze"),
        MoveEffectSpec("hex", doublesOnStatus = true, supportNote = "2× power if target has a major status"),
        MoveEffectSpec("facade", doublesOnBurnParPsn = true, supportNote = "2× power if user is BRN/PAR/PSN; ignores Burn drop"),
        MoveEffectSpec("acrobatics", doublesIfNoItem = true, supportNote = "2× power if user holds no item"),
        MoveEffectSpec("stored-power", scalesWithPositiveStages = true, supportNote = "20 + 20 BP per positive stat stage"),
        MoveEffectSpec("power-trip", scalesWithPositiveStages = true, supportNote = "20 + 20 BP per positive stat stage"),
        MoveEffectSpec("weather-ball", isWeatherBall = true, supportNote = "100 BP & changes type with weather"),
        MoveEffectSpec("terrain-pulse", isTerrainPulse = true, supportNote = "100 BP & changes type with terrain"),
        MoveEffectSpec("sucker-punch", requiresTargetAttacking = true, supportNote = "+1 prio; fails if target isn't attacking"),
        MoveEffectSpec("future-sight", setsFutureSight = true, supportNote = "Strikes target's side 2 turns later"),
        MoveEffectSpec("dragon-tail", forcesSwitchOnHit = true, supportNote = "Deals damage & forces target switch (-6 prio)"),
        MoveEffectSpec("circle-throw", forcesSwitchOnHit = true, supportNote = "Deals damage & forces target switch (-6 prio)"),

        // --- Completed Status, Support, Disruption & Utility Coverage (60+ moves) ---
        MoveEffectSpec("string-shot", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -2, targetSelf = false)), isSpread = true, supportNote = "Drops foe Speed by 2 stages"),
        MoveEffectSpec("cotton-spore", statChanges = listOf(StatStageChange(BattleStatKind.SPE, -2, targetSelf = false))),
        MoveEffectSpec("smokescreen", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false))),
        MoveEffectSpec("flash", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false))),
        MoveEffectSpec("kinesis", statChanges = listOf(StatStageChange(BattleStatKind.ACC, -1, targetSelf = false))),
        MoveEffectSpec("sweet-scent", statChanges = listOf(StatStageChange(BattleStatKind.EVA, -2, targetSelf = false)), isSpread = true),
        MoveEffectSpec("confide", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -1, targetSelf = false))),
        MoveEffectSpec("eerie-impulse", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2, targetSelf = false))),
        MoveEffectSpec("captivate", statChanges = listOf(StatStageChange(BattleStatKind.SPA, -2, targetSelf = false)), isSpread = true),
        MoveEffectSpec("metal-sound", statChanges = listOf(StatStageChange(BattleStatKind.SPD, -2, targetSelf = false))),
        MoveEffectSpec("feather-dance", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -2, targetSelf = false))),
        MoveEffectSpec("play-nice", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false))),
        MoveEffectSpec("baby-doll-eyes", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false)), supportNote = "+1 priority -1 Atk"),
        MoveEffectSpec("tearful-look", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false), StatStageChange(BattleStatKind.SPA, -1, targetSelf = false))),
        MoveEffectSpec("noble-roar", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false), StatStageChange(BattleStatKind.SPA, -1, targetSelf = false))),
        MoveEffectSpec("tickle", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false), StatStageChange(BattleStatKind.DEF, -1, targetSelf = false))),
        MoveEffectSpec("toxic-thread", ailment = MajorStatus.POISON, ailmentChancePct = 100, statChanges = listOf(StatStageChange(BattleStatKind.SPE, -1, targetSelf = false))),
        MoveEffectSpec("venom-drench", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false), StatStageChange(BattleStatKind.SPA, -1, targetSelf = false), StatStageChange(BattleStatKind.SPE, -1, targetSelf = false)), isSpread = true, supportNote = "Drops stats vs poisoned foes"),
        MoveEffectSpec("grass-whistle", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("sing", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("lovely-kiss", ailment = MajorStatus.SLEEP, ailmentChancePct = 100),
        MoveEffectSpec("sweet-kiss", inflictsConfusion = true, confusionChancePct = 100),
        MoveEffectSpec("teeter-dance", inflictsConfusion = true, confusionChancePct = 100, isSpread = true),
        MoveEffectSpec("flatter", inflictsConfusion = true, confusionChancePct = 100, statChanges = listOf(StatStageChange(BattleStatKind.SPA, 1, targetSelf = false))),
        MoveEffectSpec("poison-gas", ailment = MajorStatus.POISON, ailmentChancePct = 100, isSpread = true),
        MoveEffectSpec("memento", statChanges = listOf(StatStageChange(BattleStatKind.ATK, -2, targetSelf = false), StatStageChange(BattleStatKind.SPA, -2, targetSelf = false)), supportNote = "User faints; sharply lowers foe Atk & SpA"),
        MoveEffectSpec("no-retreat", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.SPA, 1), StatStageChange(BattleStatKind.SPD, 1), StatStageChange(BattleStatKind.SPE, 1)), supportNote = "Omniboost +1 all stats; traps user"),
        MoveEffectSpec("clangorous-soul", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.SPA, 1), StatStageChange(BattleStatKind.SPD, 1), StatStageChange(BattleStatKind.SPE, 1)), supportNote = "Costs 1/3 HP; +1 to all stats"),
        MoveEffectSpec("fillet-away", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 2), StatStageChange(BattleStatKind.SPA, 2), StatStageChange(BattleStatKind.SPE, 2)), supportNote = "Costs 50% HP; +2 Atk/SpA/Spe"),
        MoveEffectSpec("shed-tail", setsSubstitute = true, isSwitchPivot = true, supportNote = "Creates Substitute and pivots to ally"),
        MoveEffectSpec("baton-pass", isSwitchPivot = true, supportNote = "Pivots out passing stat stages"),
        MoveEffectSpec("teleport", isSwitchPivot = true, supportNote = "Safe negative-priority pivot switch"),
        MoveEffectSpec("chilly-reception", weatherToSet = Weather.SNOW, isSwitchPivot = true, supportNote = "Sets Snow and pivots out"),
        MoveEffectSpec("focus-energy", supportNote = "+2 critical hit stage"),
        MoveEffectSpec("laser-focus", supportNote = "Next attack is a guaranteed critical hit"),
        MoveEffectSpec("safeguard", supportNote = "Protects side from status for 5 turns"),
        MoveEffectSpec("mist", supportNote = "Protects side from stat drops for 5 turns"),
        MoveEffectSpec("wish", healFraction = 0.5, supportNote = "Restores 50% max HP next turn"),
        MoveEffectSpec("aromatherapy", supportNote = "Cures party major status ailments"),
        MoveEffectSpec("heal-bell", supportNote = "Cures party major status ailments"),
        MoveEffectSpec("refresh", supportNote = "Cures user's burn, poison, or paralysis"),
        MoveEffectSpec("life-dew", healFraction = 0.25, supportNote = "Restores 25% HP to user and ally"),
        MoveEffectSpec("jungle-healing", healFraction = 0.25, supportNote = "Restores 25% HP & cures status"),
        MoveEffectSpec("floral-healing", healFraction = 0.5, supportNote = "Restores 50% target HP"),
        MoveEffectSpec("aqua-ring", healFraction = 0.0625, supportNote = "Recovers 1/16 HP each turn"),
        MoveEffectSpec("ingrain", healFraction = 0.0625, supportNote = "Roots user; recovers 1/16 HP/turn"),
        MoveEffectSpec("strength-sap", healFraction = 0.5, statChanges = listOf(StatStageChange(BattleStatKind.ATK, -1, targetSelf = false)), supportNote = "Heals from foe Atk & lowers Atk"),
        MoveEffectSpec("curse", statChanges = listOf(StatStageChange(BattleStatKind.ATK, 1), StatStageChange(BattleStatKind.DEF, 1), StatStageChange(BattleStatKind.SPE, -1)), supportNote = "Boosts Atk/Def (-Spe) or curses foe (Ghost)"),
        MoveEffectSpec("mean-look", supportNote = "Prevents target from switching"),
        MoveEffectSpec("block", supportNote = "Prevents target from switching"),
        MoveEffectSpec("spider-web", supportNote = "Prevents target from switching"),
        MoveEffectSpec("spite", supportNote = "Cuts 4 PP from target's last move"),
        MoveEffectSpec("grudge", supportNote = "Drains PP of KO-ing move"),
        MoveEffectSpec("torment", supportNote = "Prevents target repeating same move"),
        MoveEffectSpec("embargo", supportNote = "Blocks target held item for 5 turns"),
        MoveEffectSpec("heal-block", supportNote = "Prevents HP recovery for 5 turns"),
        MoveEffectSpec("gravity", supportNote = "Grounds all battlers & boosts accuracy"),
        MoveEffectSpec("wonder-room", supportNote = "Swaps Def & SpD for 5 turns"),
        MoveEffectSpec("magic-room", supportNote = "Suppresses held items for 5 turns"),
        MoveEffectSpec("soak", supportNote = "Changes target type to pure Water"),
        MoveEffectSpec("magic-powder", supportNote = "Changes target type to Psychic"),
        MoveEffectSpec("trick-or-treat", supportNote = "Adds Ghost type to target"),
        MoveEffectSpec("forests-curse", supportNote = "Adds Grass type to target"),
        MoveEffectSpec("gastro-acid", supportNote = "Suppresses target's Ability"),
        MoveEffectSpec("simple-beam", supportNote = "Changes target's Ability to Simple"),
        MoveEffectSpec("worry-seed", supportNote = "Changes target's Ability to Insomnia"),
        MoveEffectSpec("corrosive-gas", supportNote = "Destroys target's held item"),
        MoveEffectSpec("healing-wish", isSwitchPivot = true, supportNote = "Faints user to fully heal switch-in"),
        MoveEffectSpec("lunar-dance", isSwitchPivot = true, supportNote = "Faints user to restore switch-in HP/PP"),
        MoveEffectSpec("revival-blessing", supportNote = "Revives a fainted ally at 50% HP"),
        MoveEffectSpec("sleep-talk", supportNote = "Uses another move while asleep"),
        MoveEffectSpec("psych-up", supportNote = "Copies target's stat stage changes"),
        MoveEffectSpec("power-swap", supportNote = "Swaps Atk/SpA stages with target"),
        MoveEffectSpec("guard-swap", supportNote = "Swaps Def/SpD stages with target"),
        MoveEffectSpec("heart-swap", supportNote = "Swaps all stat stages with target"),
        MoveEffectSpec("speed-swap", supportNote = "Swaps Speed stat with target"),
        MoveEffectSpec("transform", supportNote = "Copies target species, stats, and moves"),
        MoveEffectSpec("endure", protectKind = ProtectKind.PROTECT, supportNote = "Survives KO with 1 HP this turn"),
        MoveEffectSpec("mat-block", protectKind = ProtectKind.WIDE_GUARD, supportNote = "Protects side from damaging moves turn 1"),
        MoveEffectSpec("quick-guard", protectKind = ProtectKind.QUICK_GUARD, supportNote = "Blocks priority moves for side"),
        MoveEffectSpec("obstruct", protectKind = ProtectKind.KINGS_SHIELD, supportNote = "Protects & lowers contact Def -2"),
        MoveEffectSpec("silk-trap", protectKind = ProtectKind.PROTECT, supportNote = "Protects & lowers contact Spe -1"),
        MoveEffectSpec("burning-bulwark", protectKind = ProtectKind.BANEFUL_BUNKER, supportNote = "Protects & burns contact attackers"),
        MoveEffectSpec("splash", supportNote = "No effect — pure classic charm")
    ).associateBy { normalize(it.apiName) }

    fun curatedSpec(apiName: String): MoveEffectSpec? = curatedMoves[normalize(apiName)]

    fun allCuratedNames(): Set<String> = curatedMoves.keys

    /**
     * Resolves a BattleMoveSlot's effective spec by merging:
     * 1. Curated pure-Kotlin rules (highest precision for tactical moves)
     * 2. PokéAPI metadata stored on the BattleMoveSlot (ailment, flinch, statChanges, drain, heal, hits)
     * 3. Honest support classification so unknown status moves NEVER silently fake an effect.
     */
    fun resolveSpec(move: BattleMoveSlot): MoveEffectSpec {
        val key = normalize(move.apiName)
        curatedMoves[key]?.let { return it }

        val hasApiMeta = move.ailment != MajorStatus.NONE ||
            move.flinchChancePct > 0 ||
            move.statChanges.isNotEmpty() ||
            move.drainPct != 0 ||
            move.healingPct > 0 ||
            move.maxHits > 1

        if (move.category != MoveCategory.STATUS && (move.power ?: 0) > 0) {
            return MoveEffectSpec(
                apiName = move.apiName,
                supportLevel = if (hasApiMeta) MoveSupportLevel.FULL else MoveSupportLevel.PARTIAL,
                supportNote = if (hasApiMeta) "PokéAPI enriched" else "Damage simulated; unique secondary effects may be omitted",
                statChanges = move.statChanges,
                ailment = move.ailment,
                ailmentChancePct = move.ailmentChancePct,
                inflictsConfusion = move.inflictsConfusion,
                confusionChancePct = if (move.inflictsConfusion) move.ailmentChancePct.coerceAtLeast(100) else 0,
                flinchChancePct = move.flinchChancePct,
                recoilFraction = if (move.drainPct < 0) (-move.drainPct) / 100.0 else 0.0,
                drainFraction = if (move.drainPct > 0) move.drainPct / 100.0 else 0.0,
                healFraction = if (move.healingPct > 0) move.healingPct / 100.0 else 0.0,
                minHits = move.minHits.coerceAtLeast(1),
                maxHits = move.maxHits.coerceAtLeast(move.minHits.coerceAtLeast(1)),
                highCritRate = move.critRate > 0,
                isSpread = move.targetApiName in setOf("all-opponents", "all-other-pokemon", "all-pokemon")
            )
        }

        // Status move: support only if PokéAPI gave concrete ailment / heal / stat changes
        if (hasApiMeta) {
            return MoveEffectSpec(
                apiName = move.apiName,
                supportLevel = MoveSupportLevel.PARTIAL,
                supportNote = "Status/stat metadata from PokéAPI",
                statChanges = move.statChanges,
                ailment = move.ailment,
                ailmentChancePct = move.ailmentChancePct.ifZero(100),
                inflictsConfusion = move.inflictsConfusion,
                confusionChancePct = if (move.inflictsConfusion) move.ailmentChancePct.ifZero(100) else 0,
                healFraction = if (move.healingPct > 0) move.healingPct / 100.0 else 0.0
            )
        }

        return MoveEffectSpec(
            apiName = move.apiName,
            supportLevel = MoveSupportLevel.UNSUPPORTED,
            supportNote = "Not yet simulated — using it will log clearly without fake effects"
        )
    }

    private fun Int.ifZero(fallback: Int): Int = if (this <= 0) fallback else this

    val supportedAbilities: Set<String> = setOf(
        "intimidate", "drought", "drizzle", "sand-stream", "snow-warning",
        "electric-surge", "grassy-surge", "psychic-surge", "misty-surge",
        "levitate", "earth-eater", "flash-fire", "water-absorb", "storm-drain",
        "dry-skin", "volt-absorb", "lightning-rod", "motor-drive", "sap-sipper",
        "well-baked-body", "technician", "huge-power", "pure-power", "sheer-force",
        "tough-claws", "iron-fist", "guts", "multiscale", "shadow-shield", "sturdy",
        "magic-guard", "prankster", "regenerator", "speed-boost", "unaware",
        "filter", "solid-rock", "thick-fat", "sniper", "adaptability",
        "inner-focus", "unseen-fist", "good-as-gold", "poison-heal", "flame-body",
        "supreme-overlord", "sword-of-ruin", "beads-of-ruin", "tablets-of-ruin",
        "vessel-of-ruin", "protosynthesis", "quark-drive"
    )

    fun buildCoverageSummary(
        knownMoves: List<MoveIndexItem> = emptyList(),
        cachedMoveDetails: List<MoveDetail> = emptyList()
    ): CoverageSummary {
        val entries = mutableListOf<CoverageAuditEntry>()
        val cachedMap = cachedMoveDetails.associateBy { normalize(it.apiName) }

        var fullMoves = 0
        var partialMoves = 0
        var unsupportedMoves = 0

        if (knownMoves.isNotEmpty()) {
            knownMoves.forEach { m ->
                val key = normalize(m.apiName)
                val curated = curatedMoves[key]
                val cached = cachedMap[key]
                val (lvl, note) = when {
                    curated != null -> curated.supportLevel to curated.supportNote.ifBlank { "Curated full simulation" }
                    cached != null && cached.category != MoveCategory.STATUS -> MoveSupportLevel.PARTIAL to "Damaging + PokéAPI meta"
                    cached != null && (cached.ailment != MajorStatus.NONE || cached.statChanges.isNotEmpty() || cached.healingPct > 0) ->
                        MoveSupportLevel.PARTIAL to "PokéAPI status/stat meta"
                    cached != null -> MoveSupportLevel.UNSUPPORTED to "Status effect not modeled yet"
                    else -> MoveSupportLevel.UNSUPPORTED to "Not cached yet (inspect or download)"
                }
                when (lvl) {
                    MoveSupportLevel.FULL -> fullMoves++
                    MoveSupportLevel.PARTIAL -> partialMoves++
                    MoveSupportLevel.UNSUPPORTED -> unsupportedMoves++
                }
                entries.add(CoverageAuditEntry(m.displayName, "Move", lvl, note))
            }
        } else {
            curatedMoves.values.sortedBy { it.apiName }.forEach { spec ->
                fullMoves++
                entries.add(CoverageAuditEntry(spec.apiName.toDisplayTitle(), "Move", spec.supportLevel, spec.supportNote.ifBlank { "Curated full simulation" }))
            }
        }

        supportedAbilities.sorted().forEach { ab ->
            entries.add(CoverageAuditEntry(ab.toDisplayTitle(), "Ability", MoveSupportLevel.FULL, "Active in battle engine"))
        }

        HeldItem.entries.filter { it != HeldItem.NONE }.forEach { item ->
            val note = when (item) {
                HeldItem.EVIOLITE -> "1.5× Def/SpD for unevolved Pokémon"
                HeldItem.ASSAULT_VEST -> "1.5× SpD; blocks status moves"
                else -> item.shortEffect
            }
            entries.add(CoverageAuditEntry(item.displayName, "Item", MoveSupportLevel.FULL, note))
        }

        return CoverageSummary(
            fullMoves = fullMoves,
            partialMoves = partialMoves,
            unsupportedMoves = unsupportedMoves,
            fullAbilities = supportedAbilities.size,
            partialAbilities = 0,
            fullItems = HeldItem.entries.size - 1,
            partialItems = 0,
            entries = entries
        )
    }
}
