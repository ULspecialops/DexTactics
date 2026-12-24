package com.example.domain

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

data class DamageResult(
    val rolls: List<Int>,
    val minDamage: Int,
    val maxDamage: Int,
    val minPercent: Double,
    val maxPercent: Double,
    val typeEffectiveness: Double,
    val stabMultiplier: Double,
    val weatherMultiplier: Double,
    val terrainMultiplier: Double,
    val critMultiplier: Double,
    val itemMultiplier: Double,
    val burnApplied: Boolean,
    val screenApplied: Boolean,
    val koSummary: String,
    val isStatusMove: Boolean,
    val formulaBreakdown: String,
    val ohkoChancePct: Int = 0,
    val twoHitKoChancePct: Int = 0,
    val abilityMultiplier: Double = 1.0,
    val spreadApplied: Boolean = false
)

data class TeamTypeCoverage(
    val weakCounts: Map<PokeType, Int>,
    val resistCounts: Map<PokeType, Int>,
    val immuneCounts: Map<PokeType, Int>
)

object MainlineMechanics {

    // Mainline Gen 6–9 Type Chart: Map<AttackingType, Map<DefendingType, Multiplier>>
    private val chart: Map<PokeType, Map<PokeType, Double>> = mapOf(
        PokeType.NORMAL to mapOf(
            PokeType.ROCK to 0.5, PokeType.GHOST to 0.0, PokeType.STEEL to 0.5
        ),
        PokeType.FIRE to mapOf(
            PokeType.FIRE to 0.5, PokeType.WATER to 0.5, PokeType.GRASS to 2.0,
            PokeType.ICE to 2.0, PokeType.BUG to 2.0, PokeType.ROCK to 0.5,
            PokeType.DRAGON to 0.5, PokeType.STEEL to 2.0
        ),
        PokeType.WATER to mapOf(
            PokeType.FIRE to 2.0, PokeType.WATER to 0.5, PokeType.GRASS to 0.5,
            PokeType.GROUND to 2.0, PokeType.ROCK to 2.0, PokeType.DRAGON to 0.5
        ),
        PokeType.ELECTRIC to mapOf(
            PokeType.WATER to 2.0, PokeType.ELECTRIC to 0.5, PokeType.GRASS to 0.5,
            PokeType.GROUND to 0.0, PokeType.FLYING to 2.0, PokeType.DRAGON to 0.5
        ),
        PokeType.GRASS to mapOf(
            PokeType.FIRE to 0.5, PokeType.WATER to 2.0, PokeType.GRASS to 0.5,
            PokeType.POISON to 0.5, PokeType.GROUND to 2.0, PokeType.FLYING to 0.5,
            PokeType.BUG to 0.5, PokeType.ROCK to 2.0, PokeType.DRAGON to 0.5,
            PokeType.STEEL to 0.5
        ),
        PokeType.ICE to mapOf(
            PokeType.FIRE to 0.5, PokeType.WATER to 0.5, PokeType.GRASS to 2.0,
            PokeType.ICE to 0.5, PokeType.GROUND to 2.0, PokeType.FLYING to 2.0,
            PokeType.DRAGON to 2.0, PokeType.STEEL to 0.5
        ),
        PokeType.FIGHTING to mapOf(
            PokeType.NORMAL to 2.0, PokeType.ICE to 2.0, PokeType.POISON to 0.5,
            PokeType.FLYING to 0.5, PokeType.PSYCHIC to 0.5, PokeType.BUG to 0.5,
            PokeType.ROCK to 2.0, PokeType.GHOST to 0.0, PokeType.DARK to 2.0,
            PokeType.STEEL to 2.0, PokeType.FAIRY to 0.5
        ),
        PokeType.POISON to mapOf(
            PokeType.GRASS to 2.0, PokeType.POISON to 0.5, PokeType.GROUND to 0.5,
            PokeType.ROCK to 0.5, PokeType.GHOST to 0.5, PokeType.STEEL to 0.0,
            PokeType.FAIRY to 2.0
        ),
        PokeType.GROUND to mapOf(
            PokeType.FIRE to 2.0, PokeType.ELECTRIC to 2.0, PokeType.GRASS to 0.5,
            PokeType.POISON to 2.0, PokeType.FLYING to 0.0, PokeType.BUG to 0.5,
            PokeType.ROCK to 2.0, PokeType.STEEL to 2.0
        ),
        PokeType.FLYING to mapOf(
            PokeType.ELECTRIC to 0.5, PokeType.GRASS to 2.0, PokeType.FIGHTING to 2.0,
            PokeType.BUG to 2.0, PokeType.ROCK to 0.5, PokeType.STEEL to 0.5
        ),
        PokeType.PSYCHIC to mapOf(
            PokeType.FIGHTING to 2.0, PokeType.POISON to 2.0, PokeType.PSYCHIC to 0.5,
            PokeType.DARK to 0.0, PokeType.STEEL to 0.5
        ),
        PokeType.BUG to mapOf(
            PokeType.FIRE to 0.5, PokeType.GRASS to 2.0, PokeType.FIGHTING to 0.5,
            PokeType.POISON to 0.5, PokeType.FLYING to 0.5, PokeType.PSYCHIC to 2.0,
            PokeType.GHOST to 0.5, PokeType.DARK to 2.0, PokeType.STEEL to 0.5,
            PokeType.FAIRY to 0.5
        ),
        PokeType.ROCK to mapOf(
            PokeType.FIRE to 2.0, PokeType.ICE to 2.0, PokeType.FIGHTING to 0.5,
            PokeType.GROUND to 0.5, PokeType.FLYING to 2.0, PokeType.BUG to 2.0,
            PokeType.STEEL to 0.5
        ),
        PokeType.GHOST to mapOf(
            PokeType.NORMAL to 0.0, PokeType.PSYCHIC to 2.0, PokeType.GHOST to 2.0,
            PokeType.DARK to 0.5
        ),
        PokeType.DRAGON to mapOf(
            PokeType.DRAGON to 2.0, PokeType.STEEL to 0.5, PokeType.FAIRY to 0.0
        ),
        PokeType.DARK to mapOf(
            PokeType.FIGHTING to 0.5, PokeType.PSYCHIC to 2.0, PokeType.GHOST to 2.0,
            PokeType.DARK to 0.5, PokeType.FAIRY to 0.5
        ),
        PokeType.STEEL to mapOf(
            PokeType.FIRE to 0.5, PokeType.WATER to 0.5, PokeType.ELECTRIC to 0.5,
            PokeType.ICE to 2.0, PokeType.ROCK to 2.0, PokeType.STEEL to 0.5,
            PokeType.FAIRY to 2.0
        ),
        PokeType.FAIRY to mapOf(
            PokeType.FIRE to 0.5, PokeType.FIGHTING to 2.0, PokeType.POISON to 0.5,
            PokeType.DRAGON to 2.0, PokeType.DARK to 2.0, PokeType.STEEL to 0.5
        )
    )

    private val TYPE_COUNT: Int = PokeType.entries.size
    private val typeMatrix: DoubleArray = DoubleArray(TYPE_COUNT * TYPE_COUNT) { idx ->
        val atk = PokeType.entries[idx / TYPE_COUNT]
        val def = PokeType.entries[idx % TYPE_COUNT]
        chart[atk]?.get(def) ?: 1.0
    }

    fun singleTypeEffectiveness(attackType: PokeType, defendingType: PokeType): Double =
        typeMatrix[attackType.ordinal * TYPE_COUNT + defendingType.ordinal]

    fun effectiveness(attackType: PokeType, defendingTypes: List<PokeType>): Double {
        val sz = defendingTypes.size
        if (sz == 0) return 1.0
        val rowOff = attackType.ordinal * TYPE_COUNT
        val d0 = defendingTypes[0]
        if (sz == 1) return typeMatrix[rowOff + d0.ordinal]
        val d1 = defendingTypes[1]
        if (sz == 2) {
            return if (d1 === d0) typeMatrix[rowOff + d0.ordinal]
            else typeMatrix[rowOff + d0.ordinal] * typeMatrix[rowOff + d1.ordinal]
        }
        var mult = typeMatrix[rowOff + d0.ordinal]
        for (i in 1 until sz) {
            val di = defendingTypes[i]
            var seen = false
            for (j in 0 until i) {
                if (defendingTypes[j] === di) {
                    seen = true
                    break
                }
            }
            if (!seen) mult *= typeMatrix[rowOff + di.ordinal]
        }
        return mult
    }

    fun offensiveMatchups(attackType: PokeType): Map<Double, List<PokeType>> =
        PokeType.entries.groupBy { effectiveness(attackType, listOf(it)) }

    fun defensiveMatchups(defendingTypes: List<PokeType>): Map<Double, List<PokeType>> =
        PokeType.entries.groupBy { effectiveness(it, defendingTypes) }

    fun formatMultiplier(mult: Double): String = when (mult) {
        0.0 -> "0×"
        0.25 -> "¼×"
        0.5 -> "½×"
        1.0 -> "1×"
        2.0 -> "2×"
        4.0 -> "4×"
        else -> "${((mult * 100).roundToInt() / 100.0)}×"
    }

    fun calculateStats(
        base: StatsBlock,
        ivs: StatsBlock = StatsBlock.MAX_IVS,
        evs: StatsBlock = StatsBlock.ZERO_EVS,
        level: Int = 50,
        nature: Nature = Nature.HARDY,
        pokemonId: Int = 0
    ): StatsBlock {
        val lvl = level.coerceIn(1, 100)
        val hp = if (pokemonId == 292) {
            1
        } else {
            val evTerm = evs.hp.coerceIn(0, 252) / 4
            val ivTerm = ivs.hp.coerceIn(0, 31)
            (((2 * base.hp + ivTerm + evTerm) * lvl) / 100) + lvl + 10
        }

        fun calcOther(baseStat: Int, iv: Int, ev: Int, kind: StatKind): Int {
            val raw = (((2 * baseStat + iv.coerceIn(0, 31) + (ev.coerceIn(0, 252) / 4)) * lvl) / 100) + 5
            return floor(raw * nature.multiplierFor(kind)).toInt()
        }

        return StatsBlock(
            hp = hp.coerceAtLeast(1),
            atk = calcOther(base.atk, ivs.atk, evs.atk, StatKind.ATK).coerceAtLeast(1),
            def = calcOther(base.def, ivs.def, evs.def, StatKind.DEF).coerceAtLeast(1),
            spa = calcOther(base.spa, ivs.spa, evs.spa, StatKind.SPA).coerceAtLeast(1),
            spd = calcOther(base.spd, ivs.spd, evs.spd, StatKind.SPD).coerceAtLeast(1),
            spe = calcOther(base.spe, ivs.spe, evs.spe, StatKind.SPE).coerceAtLeast(1)
        )
    }

    fun stageMultiplier(stage: Int): Double {
        val s = stage.coerceIn(-6, 6)
        return if (s >= 0) (2.0 + s) / 2.0 else 2.0 / (2.0 - s)
    }

    fun accuracyStageMultiplier(stage: Int): Double {
        val s = stage.coerceIn(-6, 6)
        return if (s >= 0) (3.0 + s) / 3.0 else 3.0 / (3.0 - s)
    }

    fun calculateEffectiveSpeed(
        rawSpeed: Int,
        stage: Int = 0,
        heldItem: HeldItem = HeldItem.NONE,
        isParalyzed: Boolean = false,
        hasTailwind: Boolean = false
    ): Int {
        var spe = floor(rawSpeed * stageMultiplier(stage)).toInt()
        if (heldItem == HeldItem.CHOICE_SCARF) spe = floor(spe * 1.5).toInt()
        if (isParalyzed) spe = floor(spe * 0.5).toInt()
        if (hasTailwind) spe *= 2
        return spe.coerceAtLeast(1)
    }

    fun stealthRockDamage(maxHp: Int, defendingTypes: List<PokeType>, ignoresHazards: Boolean = false): Int {
        if (ignoresHazards || maxHp <= 1) return 0
        val mult = effectiveness(PokeType.ROCK, defendingTypes)
        return floor(maxHp * (mult / 8.0)).toInt().coerceAtLeast(1)
    }

    fun spikesDamage(
        maxHp: Int,
        layers: Int,
        defendingTypes: List<PokeType>,
        ability: String = "",
        ignoresHazards: Boolean = false
    ): Int {
        if (ignoresHazards || layers <= 0 || maxHp <= 1) return 0
        if (!BattleEffectsRegistry.isGrounded(defendingTypes, ability)) return 0
        val frac = when (layers.coerceIn(1, 3)) {
            1 -> 1.0 / 8.0
            2 -> 1.0 / 6.0
            else -> 1.0 / 4.0
        }
        return floor(maxHp * frac).toInt().coerceAtLeast(1)
    }

    /**
     * Exact mainline Gen 5–9 damage formula enhanced with Held Items, Terastallization,
     * Abilities, Doubles spread multiplier (0.75×), and residual hazard KO probabilities.
     */
    fun calculateDamage(
        attackerLevel: Int,
        attackerStats: StatsBlock,
        attackerTypes: List<PokeType>,
        defenderStats: StatsBlock,
        defenderTypes: List<PokeType>,
        moveType: PokeType,
        moveCategory: MoveCategory,
        movePower: Int,
        attackStage: Int = 0,
        defenseStage: Int = 0,
        weather: Weather = Weather.NONE,
        terrain: Terrain = Terrain.NONE,
        isCritical: Boolean = false,
        isBurned: Boolean = false,
        hasScreen: Boolean = false,
        hasAdaptability: Boolean = false,
        attackerItem: HeldItem = HeldItem.NONE,
        defenderItem: HeldItem = HeldItem.NONE,
        attackerPokemonId: Int = 0,
        attackerTeraType: PokeType? = null,
        defenderTeraType: PokeType? = null,
        attackerAbility: String = "",
        defenderAbility: String = "",
        defenderAtFullHp: Boolean = true,
        attackerFlashFire: Boolean = false,
        isSpreadMove: Boolean = false,
        isDoubles: Boolean = false,
        priorResidualDamage: Int = 0,
        customMultiplier: Double = 1.0,
        defenderCanEvolve: Boolean = true,
        helpingHandActive: Boolean = false,
        supremeOverlordFainted: Int = 0,
        ruinAtkMult: Double = 1.0,
        ruinDefMult: Double = 1.0,
        attackerFlatBonusMult: Double = 1.0,
        defenderFlatBonusMult: Double = 1.0,
        attackerHasStatus: Boolean = isBurned,
        hasSecondaryEffect: Boolean = false,
        isContactMove: Boolean = (moveCategory == MoveCategory.PHYSICAL),
        isPunchMove: Boolean = false
    ): DamageResult {
        val defenderMaxHp = defenderStats.hp.coerceAtLeast(1)
        val effHp = (defenderMaxHp - priorResidualDamage).coerceAtLeast(1)
        val effDefenderTypes = if (defenderTeraType != null) listOf(defenderTeraType) else defenderTypes

        if (moveCategory == MoveCategory.STATUS || movePower <= 0) {
            return DamageResult(
                rolls = List(16) { 0 },
                minDamage = 0, maxDamage = 0, minPercent = 0.0, maxPercent = 0.0,
                typeEffectiveness = 1.0, stabMultiplier = 1.0, weatherMultiplier = 1.0,
                terrainMultiplier = 1.0, critMultiplier = 1.0, itemMultiplier = 1.0,
                burnApplied = false, screenApplied = false, koSummary = "Status Move",
                isStatusMove = true, formulaBreakdown = "Non-damaging tactical effect"
            )
        }

        val (immuneByAbility, immuneAbName) = BattleEffectsRegistry.isHazardImmunityAbility(defenderAbility, moveType)
        if (immuneByAbility) {
            return DamageResult(
                rolls = List(16) { 0 },
                minDamage = 0, maxDamage = 0, minPercent = 0.0, maxPercent = 0.0,
                typeEffectiveness = 0.0, stabMultiplier = 1.0, weatherMultiplier = 1.0,
                terrainMultiplier = 1.0, critMultiplier = 1.0, itemMultiplier = 1.0,
                burnApplied = false, screenApplied = false, koSummary = "Immune ($immuneAbName)",
                isStatusMove = false, formulaBreakdown = "Blocked by defender's $immuneAbName ability"
            )
        }

        val typeMult = effectiveness(moveType, effDefenderTypes)
        if (typeMult == 0.0) {
            return DamageResult(
                rolls = List(16) { 0 },
                minDamage = 0, maxDamage = 0, minPercent = 0.0, maxPercent = 0.0,
                typeEffectiveness = 0.0, stabMultiplier = 1.0, weatherMultiplier = 1.0,
                terrainMultiplier = 1.0, critMultiplier = 1.0, itemMultiplier = 1.0,
                burnApplied = false, screenApplied = false, koSummary = "Immune (0 dmg)",
                isStatusMove = false, formulaBreakdown = "Target is immune to ${moveType.displayName} attacks"
            )
        }

        val lvl = attackerLevel.coerceIn(1, 100)
        val effAtkStage = when {
            BattleEffectsRegistry.isUnaware(defenderAbility) -> 0
            isCritical && attackStage < 0 -> 0
            else -> attackStage
        }
        val effDefStage = when {
            BattleEffectsRegistry.isUnaware(attackerAbility) -> 0
            isCritical && defenseStage > 0 -> 0
            else -> defenseStage
        }

        val rawAtk = if (moveCategory == MoveCategory.PHYSICAL) attackerStats.atk else attackerStats.spa
        val rawDef = if (moveCategory == MoveCategory.PHYSICAL) defenderStats.def else defenderStats.spd

        var atkVal = floor(rawAtk * stageMultiplier(effAtkStage)).toInt().coerceAtLeast(1)
        var defVal = floor(rawDef * stageMultiplier(effDefStage)).toInt().coerceAtLeast(1)

        // Held item stat boosts
        if (moveCategory == MoveCategory.PHYSICAL && attackerItem == HeldItem.CHOICE_BAND) atkVal = floor(atkVal * 1.5).toInt()
        if (moveCategory == MoveCategory.SPECIAL && attackerItem == HeldItem.CHOICE_SPECS) atkVal = floor(atkVal * 1.5).toInt()
        if (attackerItem == HeldItem.LIGHT_BALL && attackerPokemonId == 25) atkVal *= 2
        if (moveCategory == MoveCategory.SPECIAL && defenderItem == HeldItem.ASSAULT_VEST) defVal = floor(defVal * 1.5).toInt()
        if (defenderItem == HeldItem.EVIOLITE && defenderCanEvolve) defVal = floor(defVal * 1.5).toInt()

        // Ruin auras & GM flat/percent bonuses
        atkVal = floor(atkVal * ruinAtkMult * attackerFlatBonusMult).toInt().coerceAtLeast(1)
        defVal = floor(defVal * ruinDefMult * defenderFlatBonusMult).toInt().coerceAtLeast(1)

        // Weather stat boosts
        if (weather == Weather.SNOW && moveCategory == MoveCategory.PHYSICAL && PokeType.ICE in effDefenderTypes) defVal = floor(defVal * 1.5).toInt()
        if (weather == Weather.SAND && moveCategory == MoveCategory.SPECIAL && PokeType.ROCK in effDefenderTypes) defVal = floor(defVal * 1.5).toInt()

        val effPower = when {
            moveCategory == MoveCategory.PHYSICAL && attackerItem == HeldItem.MUSCLE_BAND -> floor(movePower * 1.1).toInt()
            moveCategory == MoveCategory.SPECIAL && attackerItem == HeldItem.WISE_GLASSES -> floor(movePower * 1.1).toInt()
            else -> movePower
        }

        val levelFactor = (2 * lvl) / 5 + 2
        val baseDamage = ((levelFactor * effPower * atkVal) / defVal) / 50 + 2

        val weatherMult = when {
            weather == Weather.SUN && moveType == PokeType.FIRE -> 1.5
            weather == Weather.SUN && moveType == PokeType.WATER -> 0.5
            weather == Weather.RAIN && moveType == PokeType.WATER -> 1.5
            weather == Weather.RAIN && moveType == PokeType.FIRE -> 0.5
            else -> 1.0
        }

        val attackerEffTypes = if (attackerTeraType != null) listOf(attackerTeraType) else attackerTypes
        val defenderEffTypes = if (defenderTeraType != null) listOf(defenderTeraType) else defenderTypes
        val attackerGrounded = BattleEffectsRegistry.isGrounded(attackerEffTypes, attackerAbility)
        val defenderGrounded = BattleEffectsRegistry.isGrounded(defenderEffTypes, defenderAbility)

        val terrainMult = when {
            terrain == Terrain.ELECTRIC && moveType == PokeType.ELECTRIC && attackerGrounded -> 1.3
            terrain == Terrain.GRASSY && moveType == PokeType.GRASS && attackerGrounded -> 1.3
            terrain == Terrain.PSYCHIC && moveType == PokeType.PSYCHIC && attackerGrounded -> 1.3
            terrain == Terrain.MISTY && moveType == PokeType.DRAGON && defenderGrounded -> 0.5
            else -> 1.0
        }

        val adapt = hasAdaptability || BattleEffectsRegistry.isAdaptability(attackerAbility)
        val isOrigStab = moveType in attackerTypes
        val stabMult = when {
            attackerTeraType != null && moveType == attackerTeraType && isOrigStab -> if (adapt) 2.25 else 2.0
            attackerTeraType != null && moveType == attackerTeraType -> if (adapt) 2.0 else 1.5
            attackerTeraType != null && isOrigStab -> 1.5 // Gen 9: Adaptability only boosts Tera STAB
            isOrigStab -> if (adapt) 2.0 else 1.5
            else -> 1.0
        }

        val itemDmgMult = when {
            attackerItem == HeldItem.LIFE_ORB -> 1.3
            attackerItem == HeldItem.EXPERT_BELT && typeMult >= 2.0 -> 1.2
            else -> 1.0
        }

        val critMult = when {
            isCritical && BattleEffectsRegistry.isSniper(attackerAbility) -> 2.25
            isCritical -> 1.5
            else -> 1.0
        }

        val gutsIgnoreBurn = BattleEffectsRegistry.isGuts(attackerAbility)
        val burnApplied = isBurned && moveCategory == MoveCategory.PHYSICAL && !gutsIgnoreBurn
        val burnMult = if (burnApplied) 0.5 else 1.0
        val screenApplied = hasScreen && !isCritical
        val screenMult = if (screenApplied) (if (isDoubles) 0.66 else 0.5) else 1.0
        val spreadApplied = isDoubles && isSpreadMove
        val spreadMult = if (spreadApplied) 0.75 else 1.0

        val abilityAtkMult = BattleEffectsRegistry.abilityAttackMultiplier(
            attackerAbility = attackerAbility,
            movePower = movePower,
            moveType = moveType,
            moveCategory = moveCategory,
            attackerBurned = isBurned,
            attackerFlashFire = attackerFlashFire,
            attackerHasStatus = attackerHasStatus,
            hasSecondaryEffect = hasSecondaryEffect,
            isContactMove = isContactMove,
            isPunchMove = isPunchMove
        )
        val abilityDefMult = BattleEffectsRegistry.abilityDefenseMultiplier(
            defenderAbility = defenderAbility,
            defenderAtFullHp = defenderAtFullHp && priorResidualDamage == 0,
            moveType = moveType,
            typeEffectiveness = typeMult,
            isCritical = isCritical,
            moveCategory = moveCategory
        )
        val supremeMult = if (BattleEffectsRegistry.isSupremeOverlord(attackerAbility) && supremeOverlordFainted > 0) {
            1.0 + (supremeOverlordFainted.coerceAtMost(5) * 0.1)
        } else 1.0
        val helpingHandMult = if (helpingHandActive) 1.5 else 1.0
        val totalAbilityMult = abilityAtkMult * abilityDefMult * supremeMult

        val rolls = (85..100).map { rollPct ->
            var d = baseDamage.toDouble()
            d = floor(d * spreadMult)
            d = floor(d * weatherMult)
            d = floor(d * critMult)
            d = floor(d * (rollPct / 100.0))
            d = floor(d * stabMult)
            d = floor(d * typeMult)
            d = floor(d * burnMult)
            d = floor(d * terrainMult)
            d = floor(d * screenMult)
            d = floor(d * itemDmgMult)
            d = floor(d * helpingHandMult)
            d = floor(d * totalAbilityMult)
            d = floor(d * customMultiplier)
            d.toInt().coerceAtLeast(1)
        }

        val minDmg = rolls.first()
        val maxDmg = rolls.last()
        val minPct = (minDmg.toDouble() / defenderMaxHp) * 100.0
        val maxPct = (maxDmg.toDouble() / defenderMaxHp) * 100.0

        val ohkoPct = (rolls.count { it >= effHp } * 100.0 / rolls.size).roundToInt()
        var twoHitCombos = 0
        for (r1 in rolls) {
            for (r2 in rolls) {
                if (r1 + r2 >= effHp) twoHitCombos++
            }
        }
        val twoHitPct = (twoHitCombos * 100.0 / (rolls.size * rolls.size)).roundToInt()

        val koSummary = computeKoSummary(rolls, effHp, ohkoPct, twoHitPct, priorResidualDamage > 0)
        val breakdown = buildString {
            append("Lv$lvl · BP $effPower · A/D $atkVal/$defVal")
            if (spreadApplied) append(" · Spread ¾×")
            if (attackerTeraType != null) append(" · Tera ${attackerTeraType.shortName}")
            if (stabMult > 1.0) append(" · STAB ${formatMultiplier(stabMult)}")
            if (typeMult != 1.0) append(" · ${formatMultiplier(typeMult)}")
            if (totalAbilityMult != 1.0) append(" · Abil ${formatMultiplier(totalAbilityMult)}")
            if (attackerItem != HeldItem.NONE) append(" · ${attackerItem.displayName}")
            if (defenderItem != HeldItem.NONE) append(" · vs ${defenderItem.displayName}")
            if (weatherMult != 1.0) append(" · ${weather.label}")
            if (terrainMult != 1.0) append(" · ${terrain.label}")
            if (isCritical) append(" · CRIT")
            if (burnApplied) append(" · Burn ½×")
            if (screenApplied) append(" · Screen")
            if (priorResidualDamage > 0) append(" · -$priorResidualDamage hazard")
        }

        return DamageResult(
            rolls = rolls,
            minDamage = minDmg,
            maxDamage = maxDmg,
            minPercent = minPct,
            maxPercent = maxPct,
            typeEffectiveness = typeMult,
            stabMultiplier = stabMult,
            weatherMultiplier = weatherMult,
            terrainMultiplier = terrainMult,
            critMultiplier = critMult,
            itemMultiplier = itemDmgMult,
            burnApplied = burnApplied,
            screenApplied = screenApplied,
            koSummary = koSummary,
            isStatusMove = false,
            formulaBreakdown = breakdown,
            ohkoChancePct = ohkoPct,
            twoHitKoChancePct = twoHitPct,
            abilityMultiplier = totalAbilityMult,
            spreadApplied = spreadApplied
        )
    }

    private fun computeKoSummary(
        rolls: List<Int>,
        effHp: Int,
        ohkoPct: Int,
        twoHitPct: Int,
        afterChip: Boolean
    ): String {
        val chipSuffix = if (afterChip) " after hazards" else ""
        if (ohkoPct == 100) return "Guaranteed OHKO$chipSuffix"
        if (ohkoPct > 0) return "$ohkoPct% OHKO$chipSuffix"
        if (twoHitPct == 100) return "Guaranteed 2HKO$chipSuffix"
        if (twoHitPct > 0) return "$twoHitPct% 2HKO$chipSuffix"
        val minDmg = rolls.first().coerceAtLeast(1)
        val maxDmg = rolls.last().coerceAtLeast(1)
        val minHits = ceil(effHp.toDouble() / maxDmg).toInt()
        val maxHits = ceil(effHp.toDouble() / minDmg).toInt()
        return if (minHits == maxHits) "Guaranteed ${minHits}HKO" else "Possible ${minHits}HKO"
    }

    fun analyzeTeamDefense(members: List<TeamMemberModel>): TeamTypeCoverage {
        val weak = mutableMapOf<PokeType, Int>()
        val resist = mutableMapOf<PokeType, Int>()
        val immune = mutableMapOf<PokeType, Int>()
        for (atk in PokeType.entries) {
            var wCount = 0
            var rCount = 0
            var iCount = 0
            for (m in members) {
                if (m.types.isEmpty()) continue
                val mult = effectiveness(atk, m.types)
                when {
                    mult == 0.0 -> iCount++
                    mult >= 2.0 -> wCount++
                    mult <= 0.5 -> rCount++
                }
            }
            weak[atk] = wCount
            resist[atk] = rCount
            immune[atk] = iCount
        }
        return TeamTypeCoverage(weak, resist, immune)
    }
}
