package com.example.domain

import kotlin.math.floor

/**
 * Exact 1HKO / 2HKO / 3HKO verdict factoring entry hazards, end-of-turn chip, and recovery.
 */
data class ExtendedKoVerdict(
    val ohkoChancePct: Int,
    val twoHitKoChancePct: Int,
    val threeHitKoChancePct: Int,
    val effectiveStartHp: Int,
    val endOfTurnNetDelta: Int, // positive = chip damage, negative = net healing
    val summaryLabel: String
)

/**
 * Single speed benchmark row under a specific competitive speed modifier.
 */
data class SpeedScenarioRow(
    val label: String,
    val attackerSpeed: Int,
    val defenderSpeed: Int,
    val attackerMovesFirst: Boolean,
    val isSpeedTie: Boolean
)

/**
 * Result of computing the minimum Speed EV investment needed to outspeed a target.
 */
data class SpeedEvTargetResult(
    val targetSpeed: Int,
    val neededEvs: Int?, // null if unreachable even at 252 EVs
    val achievedSpeed: Int
)

object CalcExtensions {

    /**
     * Exact discrete probability distribution across the 16 damage rolls (85..100%)
     * for OHKO, 2HKO, and 3HKO including entry hazards and per-turn residual/recovery.
     */
    fun computeExtendedKo(
        rolls: List<Int>,
        defenderMaxHp: Int,
        entryHazardDamage: Int = 0,
        endOfTurnResidual: Int = 0,
        endOfTurnRecovery: Int = 0
    ): ExtendedKoVerdict {
        val maxHp = defenderMaxHp.coerceAtLeast(1)
        if (rolls.isEmpty()) {
            return ExtendedKoVerdict(0, 0, 0, maxHp, endOfTurnResidual - endOfTurnRecovery, "0% KO")
        }
        val startHp = (maxHp - entryHazardDamage.coerceAtLeast(0)).coerceAtLeast(0)
        val netChip = endOfTurnResidual - endOfTurnRecovery // >0 drains HP each turn, <0 heals

        if (startHp <= 0) {
            return ExtendedKoVerdict(100, 100, 100, 0, netChip, "KO ON ENTRY")
        }

        val n = rolls.size
        // Turn 1: OHKO
        val ohkoCount = rolls.count { it >= startHp }
        val ohkoPct = ((ohkoCount * 100.0) / n).toInt().coerceIn(0, 100)

        // Exact DP over remaining HP (bounded 0..maxHp) for 2HKO and 3HKO
        var dist = DoubleArray(maxHp + 1)
        dist[startHp] = 1.0
        var koByTurn1 = 0.0
        var koByTurn2 = 0.0
        var koByTurn3 = 0.0

        for (turn in 1..3) {
            val next = DoubleArray(maxHp + 1)
            var koThisTurn = 0.0
            for (hp in 1..maxHp) {
                val prob = dist[hp]
                if (prob <= 0.0) continue
                val stepProb = prob / n
                for (dmg in rolls) {
                    val afterHit = hp - dmg
                    if (afterHit <= 0) {
                        koThisTurn += stepProb
                    } else if (turn < 3) {
                        // Apply end-of-turn recovery then residual (chip)
                        val afterTurn = (afterHit - netChip).coerceIn(0, maxHp)
                        if (afterTurn <= 0) {
                            koThisTurn += stepProb
                        } else {
                            next[afterTurn] += stepProb
                        }
                    } else {
                        next[afterHit] += stepProb
                    }
                }
            }
            when (turn) {
                1 -> koByTurn1 = koThisTurn
                2 -> koByTurn2 = koByTurn1 + koThisTurn
                3 -> koByTurn3 = koByTurn2 + koThisTurn
            }
            dist = next
        }

        val twoPct = (koByTurn2 * 100.0).toInt().coerceIn(0, 100)
        val threePct = (koByTurn3 * 100.0).toInt().coerceIn(0, 100)
        val label = when {
            ohkoPct == 100 -> "GUARANTEED OHKO"
            ohkoPct > 0 -> "$ohkoPct% OHKO"
            twoPct == 100 -> "GUARANTEED 2HKO"
            twoPct > 0 -> "$twoPct% 2HKO"
            threePct == 100 -> "GUARANTEED 3HKO"
            threePct > 0 -> "$threePct% 3HKO"
            else -> "4HKO+"
        }
        return ExtendedKoVerdict(ohkoPct, twoPct, threePct, startHp, netChip, label)
    }

    /** Computes effective speed using Gen 9 stage, Scarf (1.5x), Tailwind (2x), and Paralysis (0.5x) flooring. */
    fun effectiveSpeed(
        rawSpeed: Int,
        stage: Int = 0,
        hasChoiceScarf: Boolean = false,
        hasTailwind: Boolean = false,
        isParalyzed: Boolean = false
    ): Int {
        var s = rawSpeed.coerceAtLeast(1)
        val stageMult = MainlineMechanics.stageMultiplier(stage.coerceIn(-6, 6))
        s = floor(s * stageMult).toInt().coerceAtLeast(1)
        if (hasChoiceScarf) s = floor(s * 1.5).toInt().coerceAtLeast(1)
        if (isParalyzed) s = (s / 2).coerceAtLeast(1)
        if (hasTailwind) s *= 2
        return s.coerceAtLeast(1)
    }

    fun buildSpeedScenarioMatrix(
        attackerRawSpe: Int,
        defenderRawSpe: Int,
        trickRoom: Boolean = false
    ): List<SpeedScenarioRow> {
        data class Spec(val label: String, val atkScarf: Boolean, val atkWind: Boolean, val atkPar: Boolean, val atkStage: Int, val defScarf: Boolean, val defWind: Boolean, val defPar: Boolean, val defStage: Int)
        val specs = listOf(
            Spec("RAW", false, false, false, 0, false, false, false, 0),
            Spec("ATK SCARF", true, false, false, 0, false, false, false, 0),
            Spec("DEF SCARF", false, false, false, 0, true, false, false, 0),
            Spec("ATK WIND", false, true, false, 0, false, false, false, 0),
            Spec("BOTH WIND", false, true, false, 0, false, true, false, 0),
            Spec("ATK +1", false, false, false, 1, false, false, false, 0),
            Spec("ATK +2", false, false, false, 2, false, false, false, 0),
            Spec("DEF PAR", false, false, false, 0, false, false, true, 0),
            Spec("ATK PAR", false, false, true, 0, false, false, false, 0)
        )
        return specs.map { sp ->
            val a = effectiveSpeed(attackerRawSpe, sp.atkStage, sp.atkScarf, sp.atkWind, sp.atkPar)
            val d = effectiveSpeed(defenderRawSpe, sp.defStage, sp.defScarf, sp.defWind, sp.defPar)
            val tie = (a == d)
            val atkFirst = if (trickRoom) a < d else a > d
            SpeedScenarioRow(sp.label, a, d, atkFirst, tie)
        }
    }

    /**
     * Finds the lowest valid Speed EV (0..252, step 4) to strictly outspeed [targetEffectiveSpeed]
     * (or move before it under Trick Room).
     */
    fun computeEvsToOutspeed(
        baseSpeed: Int,
        level: Int,
        nature: Nature,
        ivSpe: Int,
        targetEffectiveSpeed: Int,
        stage: Int = 0,
        hasChoiceScarf: Boolean = false,
        hasTailwind: Boolean = false,
        isParalyzed: Boolean = false
    ): SpeedEvTargetResult {
        var bestEv: Int? = null
        var maxAchieved = 0
        for (ev in 0..252 step 4) {
            val raw = MainlineMechanics.calculateStats(
                base = StatsBlock(50, 50, 50, 50, 50, baseSpeed),
                ivs = StatsBlock(31, 31, 31, 31, 31, ivSpe),
                evs = StatsBlock(0, 0, 0, 0, 0, ev),
                level = level,
                nature = nature
            ).spe
            val eff = effectiveSpeed(raw, stage, hasChoiceScarf, hasTailwind, isParalyzed)
            if (eff > maxAchieved) maxAchieved = eff
            if (eff > targetEffectiveSpeed && bestEv == null) {
                bestEv = ev
            }
        }
        return SpeedEvTargetResult(
            targetSpeed = targetEffectiveSpeed,
            neededEvs = bestEv,
            achievedSpeed = maxAchieved
        )
    }

    /** Standard competitive residual values per turn (as positive chip or positive recovery). */
    fun sandstormChip(maxHp: Int, types: List<PokeType>, ability: String): Int {
        if (types.any { it == PokeType.ROCK || it == PokeType.GROUND || it == PokeType.STEEL }) return 0
        if (BattleEffectsRegistry.hasMagicGuard(ability)) return 0
        return (maxHp / 16).coerceAtLeast(1)
    }

    fun burnChip(maxHp: Int, ability: String): Int {
        if (BattleEffectsRegistry.hasMagicGuard(ability)) return 0
        return (maxHp / 16).coerceAtLeast(1)
    }

    fun leftoversRecovery(
        maxHp: Int,
        heldItem: HeldItem,
        types: List<PokeType> = emptyList()
    ): Int {
        return when (heldItem) {
            HeldItem.LEFTOVERS -> (maxHp / 16).coerceAtLeast(1)
            HeldItem.BLACK_SLUDGE -> {
                if (types.isEmpty() || PokeType.POISON in types) (maxHp / 16).coerceAtLeast(1)
                else -(maxHp / 8).coerceAtLeast(1)
            }
            else -> 0
        }
    }

    fun grassyTerrainRecovery(
        maxHp: Int,
        terrain: Terrain,
        types: List<PokeType>,
        ability: String = ""
    ): Int {
        if (terrain != Terrain.GRASSY || !BattleEffectsRegistry.isGrounded(types, ability)) return 0
        return (maxHp / 16).coerceAtLeast(1)
    }
}
