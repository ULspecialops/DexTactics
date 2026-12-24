package com.example.domain

/**
 * Pure Kotlin registry covering iconic mainline competitive Abilities and Move special effects
 * (hazards, hazard removal, recoil, drain, self-drops, Protect, pivots, and Doubles spread flags).
 */
object BattleEffectsRegistry {

    // Known spread moves in Doubles (apply 0.75x damage modifier when hitting 2+ foes)
    private val spreadMoves = setOf(
        "earthquake", "surf", "heat-wave", "rock-slide", "dazzling-gleam",
        "blizzard", "discharge", "muddy-water", "hyper-voice", "icy-wind",
        "make-it-rain", "astral-barrage", "snarl", "bleakwind-storm",
        "sandsear-storm", "springtide-storm", "expanding-force", "eruption",
        "water-spout", "origin-pulse", "precipice-blades", "glacial-lance",
        "electroweb", "sludge-wave", "bulldoze", "petal-blizzard", "razor-leaf",
        "air-cutter", "lava-plume", "parabolic-charge", "boomburst", "diamond-storm"
    )

    private val recoilMoves = mapOf(
        "flare-blitz" to 0.33,
        "brave-bird" to 0.33,
        "double-edge" to 0.33,
        "wood-hammer" to 0.33,
        "wave-crash" to 0.33,
        "volt-tackle" to 0.33,
        "head-smash" to 0.50,
        "wild-charge" to 0.25,
        "take-down" to 0.25,
        "submission" to 0.25,
        "head-charge" to 0.25,
        "light-of-ruin" to 0.50
    )

    private val drainMoves = mapOf(
        "giga-drain" to 0.50,
        "drain-punch" to 0.50,
        "horn-leech" to 0.50,
        "leech-life" to 0.50,
        "bitter-blade" to 0.50,
        "parabolic-charge" to 0.50,
        "draining-kiss" to 0.75,
        "oblivion-wing" to 0.75,
        "mega-drain" to 0.50,
        "absorb" to 0.50,
        "matcha-gotcha" to 0.50
    )

    private val pivotMoves = setOf("u-turn", "volt-switch", "flip-turn", "parting-shot", "chilly-reception", "teleport")

    private val protectMoves = setOf("protect", "detect", "spiky-shield", "kings-shield", "baneful-bunker", "burning-bulwark", "silk-trap")

    private val hazardRemovalMoves = setOf("rapid-spin", "defog", "mortal-spin", "tidy-up", "court-change")

    private val contactMovesOverrides = setOf(
        "earthquake", "rock-slide", "stone-edge", "precipice-blades", "razor-leaf",
        "petal-blizzard", "icicle-crash", "gunk-shot", "pyro-ball", "thousand-arrows",
        "leaf-storm", "flower-trick", "ivy-cudgel"
    )

    fun isKnownSpreadMove(apiName: String): Boolean = apiName.lowercase() in spreadMoves

    fun recoilFraction(apiName: String): Double = recoilMoves[apiName.lowercase()] ?: 0.0

    fun drainFraction(apiName: String): Double = drainMoves[apiName.lowercase()] ?: 0.0

    fun isPivotMove(apiName: String): Boolean = apiName.lowercase() in pivotMoves

    fun isProtectMove(apiName: String): Boolean = apiName.lowercase() in protectMoves

    fun isHazardRemoval(apiName: String): Boolean = apiName.lowercase() in hazardRemovalMoves

    fun isContactMove(move: BattleMoveSlot): Boolean =
        move.category == MoveCategory.PHYSICAL && move.apiName.lowercase() !in contactMovesOverrides

    fun normalizeAbility(raw: String): String =
        raw.lowercase().replace('_', '-').replace(' ', '-').trim()

    fun isGrounded(types: List<PokeType>, ability: String): Boolean {
        val ab = normalizeAbility(ability)
        if (PokeType.FLYING in types) return false
        if (ab == "levitate") return false
        return true
    }

    fun hasMagicGuard(ability: String): Boolean = normalizeAbility(ability) == "magic-guard"

    fun ignoresHazardDamage(unit: BattleUnit): Boolean =
        unit.activeItem == HeldItem.HEAVY_DUTY_BOOTS || hasMagicGuard(unit.ability)

    fun isHazardImmunityAbility(ability: String, attackType: PokeType): Pair<Boolean, String?> {
        val ab = normalizeAbility(ability)
        return when {
            ab == "levitate" && attackType == PokeType.GROUND -> true to "Levitate"
            ab == "earth-eater" && attackType == PokeType.GROUND -> true to "Earth Eater"
            ab == "flash-fire" && attackType == PokeType.FIRE -> true to "Flash Fire"
            ab == "water-absorb" && attackType == PokeType.WATER -> true to "Water Absorb"
            ab == "storm-drain" && attackType == PokeType.WATER -> true to "Storm Drain"
            ab == "dry-skin" && attackType == PokeType.WATER -> true to "Dry Skin"
            ab == "volt-absorb" && attackType == PokeType.ELECTRIC -> true to "Volt Absorb"
            ab == "lightning-rod" && attackType == PokeType.ELECTRIC -> true to "Lightning Rod"
            ab == "motor-drive" && attackType == PokeType.ELECTRIC -> true to "Motor Drive"
            ab == "sap-sipper" && attackType == PokeType.GRASS -> true to "Sap Sipper"
            ab == "well-baked-body" && attackType == PokeType.FIRE -> true to "Well-Baked Body"
            else -> false to null
        }
    }

    fun selfStatDrops(apiName: String): List<Pair<StatKind, Int>> = when (apiName.lowercase()) {
        "close-combat", "headlong-rush", "armor-cannon" -> listOf(StatKind.DEF to -1, StatKind.SPD to -1)
        "superpower" -> listOf(StatKind.ATK to -1, StatKind.DEF to -1)
        "draco-meteor", "overheat", "leaf-storm", "psycho-boost", "fleur-cannon" -> listOf(StatKind.SPA to -2)
        "make-it-rain" -> listOf(StatKind.SPA to -1)
        "v-create" -> listOf(StatKind.DEF to -1, StatKind.SPD to -1, StatKind.SPE to -1)
        else -> emptyList()
    }

    /** Computes damage multiplier contributed by attacker/defender abilities. */
    fun abilityAttackMultiplier(
        attackerAbility: String,
        movePower: Int,
        moveType: PokeType,
        moveCategory: MoveCategory,
        attackerBurned: Boolean,
        attackerFlashFire: Boolean,
        attackerHasStatus: Boolean = attackerBurned,
        hasSecondaryEffect: Boolean = false,
        isContactMove: Boolean = (moveCategory == MoveCategory.PHYSICAL),
        isPunchMove: Boolean = false
    ): Double {
        val ab = normalizeAbility(attackerAbility)
        var mult = 1.0
        if (ab == "technician" && movePower in 1..60) mult *= 1.5
        if ((ab == "huge-power" || ab == "pure-power") && moveCategory == MoveCategory.PHYSICAL) mult *= 2.0
        if (ab == "sheer-force" && hasSecondaryEffect) mult *= 1.3
        if (ab == "tough-claws" && isContactMove) mult *= 1.3
        if (ab == "iron-fist" && isPunchMove) mult *= 1.2
        if (ab == "guts" && attackerHasStatus && moveCategory == MoveCategory.PHYSICAL) mult *= 1.5
        if (attackerFlashFire && moveType == PokeType.FIRE) mult *= 1.5
        return mult
    }

    fun abilityDefenseMultiplier(
        defenderAbility: String,
        defenderAtFullHp: Boolean,
        moveType: PokeType,
        typeEffectiveness: Double,
        isCritical: Boolean,
        moveCategory: MoveCategory = MoveCategory.PHYSICAL
    ): Double {
        val ab = normalizeAbility(defenderAbility)
        var mult = 1.0
        if ((ab == "multiscale" || ab == "shadow-shield") && defenderAtFullHp) mult *= 0.5
        if ((ab == "filter" || ab == "solid-rock" || ab == "prism-armor") && typeEffectiveness >= 2.0) mult *= 0.75
        if (ab == "thick-fat" && (moveType == PokeType.FIRE || moveType == PokeType.ICE)) mult *= 0.5
        if (ab == "ice-scales" && moveCategory == MoveCategory.SPECIAL) mult *= 0.5
        return mult
    }

    fun isPunchMove(apiName: String): Boolean = apiName.lowercase() in setOf(
        "bullet-punch", "comet-punch", "dizzy-punch", "double-iron-bash", "drain-punch",
        "dynamic-punch", "fire-punch", "focus-punch", "hammer-arm", "headlong-rush",
        "ice-hammer", "ice-punch", "jet-punch", "mach-punch", "mega-punch", "meteor-mash",
        "plasma-fists", "power-up-punch", "rage-fist", "shadow-punch", "sky-uppercut",
        "surging-strikes", "thunder-punch", "wicked-blow"
    )

    fun isAdaptability(ability: String): Boolean = normalizeAbility(ability) == "adaptability"
    fun isUnaware(ability: String): Boolean = normalizeAbility(ability) == "unaware"
    fun isSturdy(ability: String): Boolean = normalizeAbility(ability) == "sturdy"
    fun isPrankster(ability: String): Boolean = normalizeAbility(ability) == "prankster"
    fun isSniper(ability: String): Boolean = normalizeAbility(ability) == "sniper"
    fun isGuts(ability: String): Boolean = normalizeAbility(ability) == "guts"
    fun isRegenerator(ability: String): Boolean = normalizeAbility(ability) == "regenerator"
    fun isSpeedBoost(ability: String): Boolean = normalizeAbility(ability) == "speed-boost"
    fun hasInnerFocus(ability: String): Boolean = normalizeAbility(ability) == "inner-focus"
    fun hasUnseenFist(ability: String): Boolean = normalizeAbility(ability) == "unseen-fist"
    fun hasGoodAsGold(ability: String): Boolean = normalizeAbility(ability) == "good-as-gold"
    fun hasPoisonHeal(ability: String): Boolean = normalizeAbility(ability) == "poison-heal"
    fun hasFlameBody(ability: String): Boolean = normalizeAbility(ability) == "flame-body"
    fun isSupremeOverlord(ability: String): Boolean = normalizeAbility(ability) == "supreme-overlord"
    fun isSwordOfRuin(ability: String): Boolean = normalizeAbility(ability) == "sword-of-ruin"
    fun isBeadsOfRuin(ability: String): Boolean = normalizeAbility(ability) == "beads-of-ruin"
    fun isTabletsOfRuin(ability: String): Boolean = normalizeAbility(ability) == "tablets-of-ruin"
    fun isVesselOfRuin(ability: String): Boolean = normalizeAbility(ability) == "vessel-of-ruin"
    fun isProtosynthesis(ability: String): Boolean = normalizeAbility(ability) == "protosynthesis"
    fun isQuarkDrive(ability: String): Boolean = normalizeAbility(ability) == "quark-drive"

    fun isSoundMove(apiName: String): Boolean = apiName.lowercase() in setOf(
        "hyper-voice", "boomburst", "snarl", "bug-buzz", "disarming-voice", "uproar",
        "parting-shot", "roar", "overdrive", "alluring-voice", "torch-song"
    )
}
