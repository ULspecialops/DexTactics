package com.example.domain

/**
 * Pure Kotlin offline battle AI opponent (Easy / Normal / Hard) while keeping full manual two-sided control.
 *
 * Upgraded HARD AI evaluates:
 * - KO guarantee & speed-order survival ("can I outspeed and KO, or survive a hit?")
 * - Matchup-aware switching out of 4× weak / walled positions (avoiding Stealth Rock suicide)
 * - Pivot moves (U-turn, Volt Switch, Flip Turn, Parting Shot) when disadvantaged
 * - Field tempo: Stealth Rock, Sticky Web, screens, Tailwind, Trick Room, Defog/Rapid Spin
 * - Doubles spread damage value, Follow Me/Protect reads, and focus-fire KO bonuses
 */
enum class AiDifficulty(val label: String) {
    OFF("Manual (2-Side)"),
    EASY("AI: Easy"),
    NORMAL("AI: Normal"),
    HARD("AI: Hard")
}

object BattleAi {

    private val CHOICE_ITEMS = setOf(HeldItem.CHOICE_SCARF, HeldItem.CHOICE_BAND, HeldItem.CHOICE_SPECS)
    private val TRICK_TARGET_ITEMS = setOf(HeldItem.LEFTOVERS, HeldItem.HEAVY_DUTY_BOOTS, HeldItem.EVIOLITE)

    fun chooseAction(
        state: BattleArenaState,
        slot: BattleSlotId,
        difficulty: AiDifficulty
    ): Pair<BattleAction, BattleRngState> {
        var rng = state.rng
        val unit = state.unitAt(slot)
        if (unit == null || unit.isFainted || difficulty == AiDifficulty.OFF) return BattleAction.Pass to rng
        val chargingIdx = unit.chargingMoveIndex
        if (chargingIdx != null) {
            return BattleAction.UseMove(chargingIdx) to rng
        }

        val legalMoveIndices = unit.moves.indices.filter { BattleEngine.isMoveBlockedForUnit(unit, it) == null }
        val oppSideId = if (slot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
        val mySide = state.sideOf(slot)
        val oppSide = state.sideOf(BattleSlotId.forSide(oppSideId, state.format).first())
        val oppSlots = BattleSlotId.forSide(oppSideId, state.format).filter { state.unitAt(it)?.isFainted == false }
        val targetSlot = oppSlots.firstOrNull()
        val targetUnit = targetSlot?.let { state.unitAt(it) }
        val benchIndices = mySide.healthyBenchForPosition(slot.position, state.format)

        if (legalMoveIndices.isEmpty() || targetUnit == null) {
            return if (benchIndices.isNotEmpty()) BattleAction.SwitchTo(benchIndices.first()) to rng else BattleAction.Pass to rng
        }

        return when (difficulty) {
            AiDifficulty.EASY -> {
                val (idx, nextRng) = rng.nextInt(legalMoveIndices.size)
                rng = nextRng
                BattleAction.UseMove(legalMoveIndices[idx], targetSlot = targetSlot) to rng
            }
            AiDifficulty.NORMAL -> {
                var bestIdx = legalMoveIndices.first()
                var bestTarget = targetSlot
                var bestScore = -100.0
                for (mIdx in legalMoveIndices) {
                    val mv = unit.moves[mIdx]
                    for (tSlot in oppSlots) {
                        val tu = state.unitAt(tSlot) ?: continue
                        val spec = mv.effectSpec
                        val score = when {
                            spec.healFraction > 0.0 && unit.currentHp < unit.maxHp * 0.45 -> 120.0
                            mv.category == MoveCategory.STATUS && spec.protectKind != ProtectKind.NONE && unit.consecutiveProtectCount == 0 -> 25.0
                            mv.category == MoveCategory.STATUS -> 15.0
                            else -> {
                                val prev = BattleEngine.previewDamage(
                                    attacker = unit,
                                    defender = tu,
                                    move = mv,
                                    field = state.field,
                                    defenderSide = state.sideOf(tSlot),
                                    isDoubles = state.format.isMultiOrDoubles,
                                    attackerSide = mySide
                                )
                                if (prev.typeEffectiveness == 0.0) -50.0
                                else prev.maxPercent + (if (prev.maxDamage >= tu.currentHp) 50.0 else 0.0)
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestIdx = mIdx
                            bestTarget = tSlot
                        }
                    }
                }
                BattleAction.UseMove(bestIdx, targetSlot = bestTarget) to rng
            }
            AiDifficulty.HARD -> {
                val hpRatio = unit.currentHp.toDouble() / unit.maxHp.toDouble().coerceAtLeast(1.0)
                val myEffSpe = CalcExtensions.effectiveSpeed(
                    rawSpeed = unit.stats.spe,
                    stage = unit.stageSpe,
                    hasChoiceScarf = unit.activeItem == HeldItem.CHOICE_SCARF,
                    hasTailwind = mySide.tailwindTurns > 0,
                    isParalyzed = unit.status == MajorStatus.PARALYSIS
                )
                val oppHealthyCount = oppSide.roster.count { !it.isFainted }
                val myHealthyCount = mySide.roster.count { !it.isFainted }
                val myMaxPower = mySide.roster.filter { !it.isFainted }.maxOfOrNull {
                    it.stats.atk + it.stats.spa + it.stats.spe
                } ?: 0
                val isAce = myHealthyCount >= 2 && (unit.stats.atk + unit.stats.spa + unit.stats.spe) >= myMaxPower

                // Assess incoming threat & 4x threat in a single zero-alloc pass across active foes
                var worstIncomingPct = 0.0
                var foeHas4xThreat = false
                for (foeSlot in oppSlots) {
                    val foe = state.unitAt(foeSlot) ?: continue
                    val foeMoves = foe.moves
                    for (j in foeMoves.indices) {
                        val fmv = foeMoves[j]
                        if (fmv.category == MoveCategory.STATUS) continue
                        val prev = BattleEngine.previewDamage(
                            foe, unit, fmv, state.field, mySide,
                            isDoubles = state.format.isMultiOrDoubles, attackerSide = oppSide
                        )
                        if (prev.maxPercent > worstIncomingPct) worstIncomingPct = prev.maxPercent
                        if (prev.typeEffectiveness >= 4.0) foeHas4xThreat = true
                    }
                }

                var bestAction: BattleAction = BattleAction.UseMove(legalMoveIndices.first(), targetSlot = targetSlot)
                var bestScore = -250.0

                for (mIdx in legalMoveIndices) {
                    val mv = unit.moves[mIdx]
                    val spec = mv.effectSpec
                    for (tSlot in oppSlots) {
                        val tu = state.unitAt(tSlot) ?: continue
                        val foeEffSpe = CalcExtensions.effectiveSpeed(
                            rawSpeed = tu.stats.spe,
                            stage = tu.stageSpe,
                            hasChoiceScarf = tu.activeItem == HeldItem.CHOICE_SCARF,
                            hasTailwind = oppSide.tailwindTurns > 0,
                            isParalyzed = tu.status == MajorStatus.PARALYSIS
                        )
                        val movesFirst = if (state.field.trickRoomTurns > 0) myEffSpe < foeEffSpe else myEffSpe > foeEffSpe

                        val score = when {
                            spec.supportLevel == MoveSupportLevel.UNSUPPORTED -> -180.0
                            spec.healFraction > 0.0 && hpRatio < 0.52 && worstIncomingPct < hpRatio * 100.0 -> 148.0
                            spec.isBellyDrum && hpRatio > 0.65 && worstIncomingPct < 45.0 -> 115.0
                            spec.statChanges.any { sc -> sc.targetSelf && sc.stages >= 2 && unit.stageFor(sc.stat) < 6 } && hpRatio > 0.65 && worstIncomingPct < 55.0 -> 98.0
                            spec.protectKind != ProtectKind.NONE && unit.consecutiveProtectCount == 0 && (unit.status == MajorStatus.TOXIC || hpRatio < 0.35 || foeHas4xThreat || (isAce && state.field.turnNumber == 1)) -> 74.0
                            spec.clearsOwnHazards && mySide.hazards.hasAny -> if (myHealthyCount >= 3) 104.0 else 88.0
                            spec.clearsAllHazardsAndScreens && (mySide.hazards.hasAny || oppSide.reflectTurns > 0 || oppSide.lightScreenTurns > 0) -> if (myHealthyCount >= 3) 100.0 else 85.0
                            spec.hazardToSet == "SR" && !oppSide.hazards.stealthRock && oppHealthyCount >= 2 -> if (state.field.turnNumber <= 3) 114.0 else 92.0
                            spec.hazardToSet == "WEB" && !oppSide.hazards.stickyWeb && oppHealthyCount >= 2 -> if (state.field.turnNumber <= 3) 108.0 else 86.0
                            spec.screenToSet == "REF" && mySide.reflectTurns == 0 && hpRatio > 0.55 -> 72.0
                            spec.screenToSet == "LS" && mySide.lightScreenTurns == 0 && hpRatio > 0.55 -> 72.0
                            spec.setsTailwind && mySide.tailwindTurns == 0 && !movesFirst -> 86.0
                            spec.togglesTrickRoom && state.field.trickRoomTurns == 0 && myEffSpe + 15 < foeEffSpe -> 84.0
                            spec.resetsAllStatStages && (tu.positiveStageSum() >= 2 && unit.positiveStageSum() <= 1) -> 105.0
                            spec.isDestinyBond && hpRatio < 0.40 && movesFirst -> 90.0
                            spec.isTrickItem && unit.activeItem in CHOICE_ITEMS && tu.activeItem in TRICK_TARGET_ITEMS -> 76.0
                            spec.isSwitchPivot && mv.category == MoveCategory.STATUS && benchIndices.isNotEmpty() && worstIncomingPct >= 55.0 -> 96.0
                            mv.category == MoveCategory.STATUS && spec.ailment != MajorStatus.NONE && tu.status == MajorStatus.NONE -> {
                                val tuTypes = tu.effectiveTypes
                                val tuGrounded = BattleEffectsRegistry.isGrounded(tuTypes, tu.ability)
                                val immune = (state.field.terrain == Terrain.MISTY && tuGrounded) ||
                                    (spec.ailment == MajorStatus.BURN && (PokeType.FIRE in tuTypes || BattleEffectsRegistry.isGuts(tu.ability))) ||
                                    (spec.ailment == MajorStatus.PARALYSIS && (PokeType.ELECTRIC in tuTypes || (mv.type == PokeType.ELECTRIC && PokeType.GROUND in tuTypes))) ||
                                    (spec.ailment == MajorStatus.SLEEP && state.field.terrain == Terrain.ELECTRIC && tuGrounded) ||
                                    ((spec.ailment == MajorStatus.TOXIC || spec.ailment == MajorStatus.POISON) && (PokeType.POISON in tuTypes || PokeType.STEEL in tuTypes))
                                if (immune) -120.0 else when (spec.ailment) {
                                    MajorStatus.BURN -> if (tu.stats.atk > tu.stats.spa) 74.0 else 18.0
                                    MajorStatus.PARALYSIS -> if (!movesFirst) 76.0 else 32.0
                                    MajorStatus.SLEEP -> 92.0
                                    MajorStatus.TOXIC -> 70.0
                                    else -> 28.0
                                }
                            }
                            mv.category == MoveCategory.STATUS -> 16.0
                            else -> {
                                val prev = BattleEngine.previewDamage(
                                    attacker = unit,
                                    defender = tu,
                                    move = mv,
                                    field = state.field,
                                    defenderSide = state.sideOf(tSlot),
                                    isDoubles = state.format.isMultiOrDoubles,
                                    attackerSide = mySide
                                )
                                if (prev.typeEffectiveness == 0.0) -120.0
                                else {
                                    var s = 0.0
                                    val accFactor = (mv.accuracy ?: 100) / 100.0
                                    val expHits = when {
                                        mv.maxHits > mv.minHits && mv.minHits == 2 && mv.maxHits == 5 -> 3.1
                                        mv.maxHits > 1 -> (mv.minHits + mv.maxHits) / 2.0
                                        else -> 1.0
                                    }
                                    val minTotal = prev.minDamage * expHits
                                    val maxTotal = prev.maxDamage * expHits
                                    val minKo = minTotal >= tu.currentHp
                                    val maxKo = maxTotal >= tu.currentHp
                                    s += prev.maxPercent * expHits * accFactor
                                    // Speed-order KO bonus: winning the turn before taking damage is huge
                                    if (minKo) s += if (movesFirst || mv.priority > 0) 145.0 else 108.0
                                    else if (maxKo) s += if (movesFirst || mv.priority > 0) 92.0 else 62.0
                                    // Knock Off item disruption bonus
                                    if (spec.isKnockOff && tu.activeItem != HeldItem.NONE) s += 26.0
                                    // Doubles spread bonus when both foes are alive
                                    if (state.format.isMultiOrDoubles && mv.isSpreadMove && oppSlots.size > 1) s += 28.0
                                    // Pivot bonus when disadvantaged or facing a 4× threat
                                    if (spec.isSwitchPivot && benchIndices.isNotEmpty() && (worstIncomingPct >= 60.0 || foeHas4xThreat)) s += 38.0
                                    // Avoid Sucker Punch if foe is low HP status passive
                                    if (spec.requiresTargetAttacking && worstIncomingPct < 15.0) s -= 30.0
                                    s
                                }
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestAction = BattleAction.UseMove(mIdx, targetSlot = tSlot)
                        }
                    }
                }

                // Evaluate matchup-aware switching out of terrible threats (never switch into hazard KO!)
                if (benchIndices.isNotEmpty() && (foeHas4xThreat || worstIncomingPct >= 85.0) && bestScore < 110.0) {
                    val owningRoster = if (mySide.trainers.isNotEmpty()) {
                        mySide.trainers[mySide.trainerOwnerIndex(slot.position)].roster
                    } else mySide.roster
                    var bestSwitchIdx: Int? = null
                    var bestSwitchScore = bestScore
                    for (bIdx in benchIndices) {
                        val candidate = owningRoster.getOrNull(bIdx) ?: continue
                        val ignoresHz = BattleEffectsRegistry.ignoresHazardDamage(candidate)
                        val srChip = if (mySide.hazards.stealthRock && !ignoresHz) {
                            MainlineMechanics.stealthRockDamage(candidate.maxHp, candidate.effectiveTypes, false)
                        } else 0
                        val spChip = if (mySide.hazards.spikesLayers > 0 && !ignoresHz) {
                            MainlineMechanics.spikesDamage(candidate.maxHp, mySide.hazards.spikesLayers, candidate.effectiveTypes, candidate.ability, false)
                        } else 0
                        if (candidate.currentHp - srChip - spChip <= (candidate.maxHp * 0.25)) continue // avoid hazard suicide
                        var incomingOnCand = 0.0
                        var candOffense = 0.0
                        for (foeSlot in oppSlots) {
                            val foe = state.unitAt(foeSlot) ?: continue
                            val foeMoves = foe.moves
                            for (j in foeMoves.indices) {
                                val fmv = foeMoves[j]
                                if (fmv.category == MoveCategory.STATUS) continue
                                val p = BattleEngine.previewDamage(foe, candidate, fmv, state.field, mySide, isDoubles = state.format.isMultiOrDoubles, attackerSide = oppSide).maxPercent
                                if (p > incomingOnCand) incomingOnCand = p
                            }
                            if (incomingOnCand + 22.0 >= worstIncomingPct) break // early-out: already worse than threshold!
                            val candMoves = candidate.moves
                            for (j in candMoves.indices) {
                                val cmv = candMoves[j]
                                if (cmv.category == MoveCategory.STATUS) continue
                                val p = BattleEngine.previewDamage(candidate, foe, cmv, state.field, oppSide, isDoubles = state.format.isMultiOrDoubles, attackerSide = mySide).maxPercent
                                if (p > candOffense) candOffense = p
                            }
                        }
                        // Only switch if candidate takes significantly less damage and poses threat (extra bonus to preserve ace)
                        if (incomingOnCand + 22.0 < worstIncomingPct) {
                            val aceBonus = if (isAce && worstIncomingPct >= 75.0) 18.0 else 0.0
                            val swScore = (worstIncomingPct - incomingOnCand) + (candOffense * 0.45) - (srChip * 100.0 / candidate.maxHp) + 32.0 + aceBonus
                            if (swScore > bestSwitchScore) {
                                bestSwitchScore = swScore
                                bestSwitchIdx = bIdx
                            }
                        }
                    }
                    if (bestSwitchIdx != null) {
                        bestAction = BattleAction.SwitchTo(bestSwitchIdx)
                    }
                }

                bestAction to rng
            }
            AiDifficulty.OFF -> BattleAction.Pass to rng
        }
    }
}
