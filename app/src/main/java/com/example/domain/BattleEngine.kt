package com.example.domain

import kotlin.math.floor
import kotlin.math.pow
import kotlin.random.Random

/**
 * Pure Kotlin data-driven battle engine supporting:
 * - 1v1 Singles AND 2v2 Doubles (spread 0.75× damage, redirection, Helping Hand, Wide/Quick Guard)
 * - MoveEffectsCatalog data-driven move execution (zero silent/fake fallbacks)
 * - Protect / Detect / Spiky Shield / King's Shield / Baneful Bunker (1/3^n decay)
 * - Substitute, Leech Seed, Taunt, Encore, Disable, Yawn, Confusion, Roost, Roar, Fake Out
 * - Multi-hit, charge moves, pivot switching, entry hazards, screens, Tailwind, Trick Room
 * - Expanded competitive moves: Belly Drum, Haze, Clear Smog, Pain Split, Court Change, Knock Off,
 *   Trick/Switcheroo, Destiny Bond, Perish Song, Future Sight, Dragon Tail/Circle Throw,
 *   Body Press, Foul Play, Psyshock, Freeze-Dry, Weather Ball, Terrain Pulse, Hex, Facade,
 *   Acrobatics, Stored Power/Power Trip, Seismic Toss/Night Shade, Endeavor, Final Gambit, Sucker Punch
 * - Seeded immutable BattleRngState for exact deterministic Undo & Replays
 */
object BattleEngine {

    fun isMoveBlockedForUnit(unit: BattleUnit, moveIndex: Int): String? {
        val move = unit.moves.getOrNull(moveIndex) ?: return "Missing move"
        if (move.currentPp <= 0) return "No PP left"
        if (unit.activeItem == HeldItem.ASSAULT_VEST && move.category == MoveCategory.STATUS) {
            return "Blocked by Assault Vest"
        }
        if (unit.tauntTurns > 0 && move.category == MoveCategory.STATUS) {
            return "Blocked by Taunt"
        }
        if (unit.disableTurns > 0 && unit.disabledMoveIndex == moveIndex) {
            return "Disabled"
        }
        if (unit.encoreTurns > 0 && unit.encoredMoveIndex != null && unit.encoredMoveIndex != moveIndex) {
            return "Locked by Encore"
        }
        if (unit.lockedMoveIndex != null && unit.lockedMoveIndex != moveIndex) {
            return "Locked by Choice item"
        }
        return null
    }

    fun previewDamage(
        attacker: BattleUnit,
        defender: BattleUnit,
        move: BattleMoveSlot,
        field: BattleFieldState,
        defenderSide: BattleSideState,
        terastallizeNow: Boolean = false,
        isDoubles: Boolean = false,
        attackerSide: BattleSideState? = null
    ): DamageResult {
        val atkTera = if (terastallizeNow && attacker.teraType != null) attacker.teraType
        else if (attacker.isTerastallized) attacker.teraType else null
        val defTera = if (defender.isTerastallized) defender.teraType else null
        val effMoveType = BattleMoveHelpers.resolveEffectiveMoveType(move, field)
        val effPower = BattleMoveHelpers.resolveEffectivePower(move, attacker, defender, field)
        val fixedDmg = BattleMoveHelpers.fixedDamageOverride(move, attacker, defender)
        if (fixedDmg != null) {
            val eff = MainlineMechanics.effectiveness(effMoveType, defender.effectiveTypes)
            val adjFixed = if (eff == 0.0) 0 else fixedDmg
            val rolls = List(16) { adjFixed }
            val maxPct = (adjFixed * 100.0 / defender.maxHp.coerceAtLeast(1)).coerceAtLeast(0.0)
            return DamageResult(
                rolls = rolls,
                minDamage = adjFixed,
                maxDamage = adjFixed,
                minPercent = maxPct,
                maxPercent = maxPct,
                typeEffectiveness = eff,
                stabMultiplier = 1.0,
                weatherMultiplier = 1.0,
                terrainMultiplier = 1.0,
                critMultiplier = 1.0,
                itemMultiplier = 1.0,
                burnApplied = false,
                screenApplied = false,
                koSummary = when {
                    eff == 0.0 -> "No effect"
                    adjFixed >= defender.currentHp -> "Guaranteed KO"
                    else -> "Fixed $adjFixed HP"
                },
                isStatusMove = false,
                formulaBreakdown = if (eff == 0.0) "Immune (0 dmg)" else "Fixed damage ($adjFixed HP)",
                ohkoChancePct = if (adjFixed >= defender.currentHp && eff > 0.0) 100 else 0
            )
        }
        val screen = defenderSide.auroraVeilTurns > 0 ||
            ((move.category == MoveCategory.PHYSICAL || move.effectSpec.targetsPhysicalDef) && defenderSide.reflectTurns > 0) ||
            (move.category == MoveCategory.SPECIAL && !move.effectSpec.targetsPhysicalDef && defenderSide.lightScreenTurns > 0)
        val (atkPair, defPair) = BattleMoveHelpers.resolveCalcStats(move, attacker, defender, attacker.stats, defender.stats)
        val defTeraSafe = if (defender.isTerastallized && !defender.roostedThisTurn) defender.teraType else null
        val hasSec = move.ailmentChancePct > 0 || move.flinchChancePct > 0 || move.inflictsConfusion || move.statChanges.any { !it.targetSelf && it.chancePct < 100 }
        val baseRes = MainlineMechanics.calculateDamage(
            attackerLevel = attacker.level,
            attackerStats = atkPair.first,
            attackerTypes = attacker.types,
            defenderStats = defPair.first,
            defenderTypes = if (defender.roostedThisTurn) defender.effectiveTypes else defender.types,
            moveType = effMoveType,
            moveCategory = move.category,
            movePower = effPower,
            attackStage = atkPair.second,
            defenseStage = defPair.second,
            weather = field.weather,
            terrain = field.terrain,
            isCritical = move.effectSpec.alwaysCrit,
            isBurned = attacker.status == MajorStatus.BURN && !move.effectSpec.doublesOnBurnParPsn,
            hasScreen = screen,
            attackerItem = attacker.activeItem,
            defenderItem = defender.activeItem,
            attackerPokemonId = attacker.pokemonId,
            attackerTeraType = atkTera,
            defenderTeraType = defTeraSafe,
            attackerAbility = attacker.ability,
            defenderAbility = defender.ability,
            defenderAtFullHp = defender.currentHp >= defender.maxHp,
            attackerFlashFire = attacker.flashFireBoosted,
            isSpreadMove = move.isSpreadMove,
            isDoubles = isDoubles,
            defenderCanEvolve = defender.canEvolve,
            helpingHandActive = attacker.helpingHandActive,
            supremeOverlordFainted = attackerSide?.faintedCount ?: 0,
            attackerHasStatus = attacker.status != MajorStatus.NONE,
            hasSecondaryEffect = hasSec,
            isContactMove = BattleEffectsRegistry.isContactMove(move),
            isPunchMove = BattleEffectsRegistry.isPunchMove(move.apiName)
        )
        val adjEff = BattleMoveHelpers.adjustedTypeEffectiveness(
            baseRes.typeEffectiveness,
            move.effectSpec,
            defender.effectiveTypes
        )
        return if (adjEff != baseRes.typeEffectiveness && baseRes.typeEffectiveness > 0.0) {
            val scale = adjEff / baseRes.typeEffectiveness
            val newRolls = baseRes.rolls.map { (it * scale).toInt().coerceAtLeast(1) }
            val minD = newRolls.first()
            val maxD = newRolls.last()
            val curHp = defender.currentHp.coerceAtLeast(1)
            val ohkoCount = newRolls.count { it >= curHp }
            val ohkoPct = (ohkoCount * 100) / newRolls.size
            val twoCount = newRolls.count { it * 2 >= curHp }
            val twoPct = (twoCount * 100) / newRolls.size
            val summary = when {
                ohkoPct == 100 -> "Guaranteed OHKO"
                ohkoPct > 0 -> "$ohkoPct% chance to OHKO"
                twoPct == 100 -> "Guaranteed 2HKO"
                twoPct > 0 -> "$twoPct% chance to 2HKO"
                else -> "3HKO+"
            }
            baseRes.copy(
                rolls = newRolls,
                minDamage = minD,
                maxDamage = maxD,
                minPercent = minD * 100.0 / defender.maxHp.coerceAtLeast(1),
                maxPercent = maxD * 100.0 / defender.maxHp.coerceAtLeast(1),
                typeEffectiveness = adjEff,
                ohkoChancePct = ohkoPct,
                twoHitKoChancePct = twoPct,
                koSummary = summary
            )
        } else baseRes
    }

    /** Backwards-compatible Singles entry point used in unit tests and quick calls. */
    fun resolveTurn(
        state: BattleArenaState,
        actionA: BattleAction,
        actionB: BattleAction,
        random: Random = Random.Default
    ): BattleArenaState {
        val rngSeed = if (random === Random.Default) state.rng else BattleRngState(seed = random.nextLong())
        return resolveTurn(
            state = state.copy(rng = rngSeed),
            actions = mapOf(BattleSlotId.A1 to actionA, BattleSlotId.B1 to actionB)
        )
    }

    fun resolveTurn(
        state: BattleArenaState,
        actions: Map<BattleSlotId, BattleAction>,
        random: Random = Random.Default
    ): BattleArenaState {
        var rng = if (random === Random.Default) state.rng else BattleRngState(seed = random.nextLong())
        fun nextInt(bound: Int): Int {
            val (v, n) = rng.nextInt(bound)
            rng = n
            return v
        }
        fun nextInt(from: Int, until: Int): Int {
            val (v, n) = rng.nextInt(from, until)
            rng = n
            return v
        }
        fun nextBool(): Boolean {
            val (v, n) = rng.nextBoolean()
            rng = n
            return v
        }

        var sA = state.sideA.copy(wideGuardActive = false, quickGuardActive = false)
        var sB = state.sideB.copy(wideGuardActive = false, quickGuardActive = false)
        var field = state.field
        val format = state.format
        val isDoubles = format.isMultiOrDoubles
        val newEvents = mutableListOf<BattleNarrativeEvent>()
        var evId = state.nextEventId
        val turn = field.turnNumber
        val hitSlots = mutableListOf<BattleSlotId>()
        val teraSlots = mutableListOf<BattleSlotId>()
        val forcedSwitches = mutableListOf<BattleSlotId>()
        val redirectedTargetForSide = mutableMapOf<BattleSideId, BattleSlotId>()
        var primaryAttacker: BattleSlotId? = null
        var bannerText: String? = null

        fun log(text: String, tone: BattleEventTone = BattleEventTone.NEUTRAL) {
            newEvents.add(BattleNarrativeEvent(evId++, turn, text, tone))
        }

        fun getSide(id: BattleSideId): BattleSideState = if (id == BattleSideId.SIDE_A) sA else sB
        fun setSide(side: BattleSideState) { if (side.id == BattleSideId.SIDE_A) sA = side else sB = side }
        fun getUnit(slot: BattleSlotId): BattleUnit? = getSide(slot.side).unitFor(slot.position)
        fun setUnit(slot: BattleSlotId, unit: BattleUnit) {
            val side = getSide(slot.side)
            if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(slot.position)
                val trainer = side.trainers.getOrNull(tIdx) ?: return
                val localPos = side.localSlotOffset(slot.position)
                val idx = trainer.activeIndexFor(localPos) ?: return
                if (idx !in trainer.roster.indices) return
                val list = trainer.roster.toMutableList()
                list[idx] = unit
                setSide(side.withUpdatedTrainer(tIdx, trainer.copy(roster = list)))
            } else {
                val idx = side.activeIndexFor(slot.position) ?: return
                if (idx !in side.roster.indices) return
                val list = side.roster.toMutableList()
                list[idx] = unit
                setSide(side.copy(roster = list))
            }
        }
        fun switchUnitOnSlot(side: BattleSideState, pos: Int, newLocalIdx: Int, regenOutgoing: Boolean): Pair<BattleSideState, Pair<BattleUnit, Int>?> {
            if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(pos)
                val trainer = side.trainers.getOrNull(tIdx) ?: return side to null
                val localPos = side.localSlotOffset(pos)
                val oldIdx = trainer.activeIndexFor(localPos) ?: return side to null
                if (newLocalIdx !in trainer.roster.indices || trainer.roster[newLocalIdx].isFainted) return side to null
                val dualActive = side.trainers.size == 1 && format.activeSlots == 2
                val otherIdx = if (dualActive) trainer.activeIndexFor(1 - localPos) else null
                if (newLocalIdx == oldIdx || newLocalIdx == otherIdx) return side to null
                val list = trainer.roster.toMutableList()
                val outgoing = list[oldIdx]
                val regenHeal = if (regenOutgoing && !outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                list[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
                val updatedTrainer = if (localPos == 0) trainer.copy(roster = list, activeIndex = newLocalIdx)
                else trainer.copy(roster = list, activeIndex2 = newLocalIdx)
                return side.withUpdatedTrainer(tIdx, updatedTrainer) to (outgoing to regenHeal)
            } else {
                val oldIdx = side.activeIndexFor(pos) ?: return side to null
                if (newLocalIdx !in side.roster.indices || side.roster[newLocalIdx].isFainted) return side to null
                val otherActiveIdx = if (isDoubles) side.activeIndexFor(1 - pos) else null
                if (newLocalIdx == oldIdx || newLocalIdx == otherActiveIdx) return side to null
                val roster = side.roster.toMutableList()
                val outgoing = roster[oldIdx]
                val regenHeal = if (regenOutgoing && !outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
                val updatedSide = if (pos == 0) side.copy(roster = roster, activeIndex = newLocalIdx)
                else side.copy(roster = roster, activeIndex2 = newLocalIdx)
                return updatedSide to (outgoing to regenHeal)
            }
        }

        fun otherSideId(side: BattleSideId): BattleSideId =
            if (side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A

        fun applySwitchInEffects(slot: BattleSlotId) {
            var side = getSide(slot.side)
            var u = getUnit(slot) ?: return
            if (u.isFainted) return

            // 1. Entry Hazards
            val hz = side.hazards
            val ignores = BattleEffectsRegistry.ignoresHazardDamage(u)
            if (hz.stealthRock && !ignores) {
                val srDmg = MainlineMechanics.stealthRockDamage(u.maxHp, u.effectiveTypes, false)
                u = u.copy(currentHp = (u.currentHp - srDmg).coerceAtLeast(0))
                log("Pointed stones dug into ${u.name} (-$srDmg HP)!", BattleEventTone.HAZARD)
            }
            if (!u.isFainted && hz.spikesLayers > 0 && !ignores) {
                val spDmg = MainlineMechanics.spikesDamage(u.maxHp, hz.spikesLayers, u.effectiveTypes, u.ability, false)
                if (spDmg > 0) {
                    u = u.copy(currentHp = (u.currentHp - spDmg).coerceAtLeast(0))
                    log("${u.name} was hurt by Spikes (-$spDmg HP)!", BattleEventTone.HAZARD)
                }
            }
            if (!u.isFainted && hz.toxicSpikesLayers > 0 && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                if (PokeType.POISON in u.effectiveTypes) {
                    side = side.copy(hazards = hz.copy(toxicSpikesLayers = 0))
                    setSide(side)
                    log("${u.name} absorbed the Toxic Spikes!", BattleEventTone.HAZARD)
                } else if (!ignores && u.status == MajorStatus.NONE && PokeType.STEEL !in u.effectiveTypes) {
                    val st = if (hz.toxicSpikesLayers >= 2) MajorStatus.TOXIC else MajorStatus.POISON
                    u = u.copy(status = st, toxicCounter = 1)
                    log("${u.name} was poisoned by Toxic Spikes!", BattleEventTone.HAZARD)
                }
            }
            if (!u.isFainted && hz.stickyWeb && !ignores && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                val (webbed, _) = u.withStageDelta(BattleStatKind.SPE, -1)
                u = webbed
                log("${u.name} was caught in a Sticky Web (-1 Spe)!", BattleEventTone.HAZARD)
            }
            setUnit(slot, u)
            if (u.isFainted) {
                log("${u.name} fainted from hazards!", BattleEventTone.KO)
                return
            }

            // 2. Switch-in Ability Triggers
            val ab = BattleEffectsRegistry.normalizeAbility(u.ability)
            when (ab) {
                "intimidate" -> {
                    val foes = BattleSlotId.forSide(otherSideId(slot.side), format)
                    foes.forEach { foeSlot ->
                        val foe = getUnit(foeSlot) ?: return@forEach
                        if (!foe.isFainted) {
                            if (BattleEffectsRegistry.hasInnerFocus(foe.ability)) {
                                log("${foe.name}'s Inner Focus blocked Intimidate!", BattleEventTone.ABILITY)
                            } else {
                                val (dropped, delta) = foe.withStageDelta(BattleStatKind.ATK, -1)
                                setUnit(foeSlot, dropped)
                                if (delta < 0) log("${u.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
                            }
                        }
                    }
                    bannerText = "${u.name}: Intimidate!"
                }
                "drought" -> { field = field.copy(weather = Weather.SUN, weatherTurnsLeft = 5); log("${u.name}'s Drought made the sunlight harsh!", BattleEventTone.ABILITY); bannerText = "Drought · Harsh Sun" }
                "drizzle" -> { field = field.copy(weather = Weather.RAIN, weatherTurnsLeft = 5); log("${u.name}'s Drizzle made it rain!", BattleEventTone.ABILITY); bannerText = "Drizzle · Rain" }
                "sand-stream" -> { field = field.copy(weather = Weather.SAND, weatherTurnsLeft = 5); log("${u.name}'s Sand Stream kicked up a sandstorm!", BattleEventTone.ABILITY); bannerText = "Sand Stream" }
                "snow-warning" -> { field = field.copy(weather = Weather.SNOW, weatherTurnsLeft = 5); log("${u.name}'s Snow Warning started a snowstorm!", BattleEventTone.ABILITY); bannerText = "Snow Warning" }
                "electric-surge" -> { field = field.copy(terrain = Terrain.ELECTRIC, terrainTurnsLeft = 5); log("${u.name}'s Electric Surge electrified the field!", BattleEventTone.ABILITY) }
                "grassy-surge" -> { field = field.copy(terrain = Terrain.GRASSY, terrainTurnsLeft = 5); log("${u.name}'s Grassy Surge grew lush grass!", BattleEventTone.ABILITY) }
                "psychic-surge" -> { field = field.copy(terrain = Terrain.PSYCHIC, terrainTurnsLeft = 5); log("${u.name}'s Psychic Surge made the field eerie!", BattleEventTone.ABILITY) }
                "misty-surge" -> { field = field.copy(terrain = Terrain.MISTY, terrainTurnsLeft = 5); log("${u.name}'s Misty Surge shrouded the field!", BattleEventTone.ABILITY) }
            }
        }

        fun applyStageChange(slot: BattleSlotId, stat: BattleStatKind, delta: Int, reason: String? = null) {
            val u = getUnit(slot) ?: return
            if (u.isFainted || delta == 0) return
            val (next, applied) = u.withStageDelta(stat, delta)
            setUnit(slot, next)
            val prefix = if (reason != null) "$reason: " else ""
            if (applied == 0) {
                val limit = if (delta > 0) "higher" else "lower"
                log("$prefix${u.name}'s ${stat.fullLabel} won't go any $limit!", BattleEventTone.NEUTRAL)
            } else {
                val desc = when {
                    applied >= 3 -> "drastically rose"
                    applied == 2 -> "sharply rose"
                    applied == 1 -> "rose"
                    applied == -1 -> "fell"
                    applied == -2 -> "harshly fell"
                    else -> "severely fell"
                }
                val sign = if (applied > 0) "+" else ""
                log("$prefix${u.name}'s ${stat.fullLabel} $desc ($sign$applied)!", BattleEventTone.STATUS)
            }
        }

        fun ruinMultipliers(atk: BattleUnit, def: BattleUnit, category: MoveCategory): Pair<Double, Double> {
            val activeUnits = state.activeSlots().mapNotNull { getUnit(it) }.filterNot { it.isFainted }
            var atkMult = 1.0
            var defMult = 1.0
            if (category == MoveCategory.PHYSICAL) {
                if (activeUnits.any { BattleEffectsRegistry.isTabletsOfRuin(it.ability) } && !BattleEffectsRegistry.isTabletsOfRuin(atk.ability)) atkMult *= 0.75
                if (activeUnits.any { BattleEffectsRegistry.isSwordOfRuin(it.ability) } && !BattleEffectsRegistry.isSwordOfRuin(def.ability)) defMult *= 0.75
            } else if (category == MoveCategory.SPECIAL) {
                if (activeUnits.any { BattleEffectsRegistry.isVesselOfRuin(it.ability) } && !BattleEffectsRegistry.isVesselOfRuin(atk.ability)) atkMult *= 0.75
                if (activeUnits.any { BattleEffectsRegistry.isBeadsOfRuin(it.ability) } && !BattleEffectsRegistry.isBeadsOfRuin(def.ability)) defMult *= 0.75
            }
            return atkMult to defMult
        }

        // Track whether each active unit used a protect move this turn (so consecutive counter resets properly)
        val usedProtectThisTurn = mutableSetOf<BattleSlotId>()

        // Clear per-turn transient flags
        state.activeSlots().forEach { slot ->
            getUnit(slot)?.let {
                setUnit(
                    slot,
                    it.copy(
                        isProtected = false,
                        protectKind = ProtectKind.NONE,
                        flinched = false,
                        hasActedThisTurn = false,
                        roostedThisTurn = false,
                        helpingHandActive = false
                    )
                )
            }
        }

        // 0. Log Pass / Skip actions cleanly (uses no PP)
        for (slot in state.activeSlots()) {
            val action = actions[slot]
            if (action is BattleAction.Pass) {
                val u = getUnit(slot) ?: continue
                if (!u.isFainted) {
                    val sideTone = if (slot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
                    log("${u.name} skipped its turn (no PP used).", sideTone)
                    setUnit(slot, u.copy(hasActedThisTurn = true))
                }
            }
        }

        // 1. Handle Switches first (including Regenerator healing + hazards + switch-in abilities)
        for (slot in state.activeSlots()) {
            val action = actions[slot] ?: continue
            if (action is BattleAction.SwitchTo) {
                val side = getSide(slot.side)
                val allowed = side.healthyBenchForPosition(slot.position, format)
                if (action.unitIndex !in allowed) {
                    val actorName = getUnit(slot)?.name ?: slot.label
                    log("$actorName cannot switch to that slot (different trainer or unavailable).", BattleEventTone.NEUTRAL)
                    continue
                }
                val (updatedSide, info) = switchUnitOnSlot(side, slot.position, action.unitIndex, regenOutgoing = true)
                if (info == null) continue
                val (outgoing, regenHeal) = info
                setSide(updatedSide)
                val incomingName = getUnit(slot)?.name ?: "Pokémon"
                val sideTone = if (slot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
                val tLabel = updatedSide.trainerLabelFor(slot.position)
                log("$tLabel withdrew ${outgoing.name} and sent out $incomingName!", sideTone)
                if (regenHeal > 0) log("${outgoing.name}'s Regenerator restored $regenHeal HP.", BattleEventTone.ABILITY)
                applySwitchInEffects(slot)
            }
        }

        // 2. Handle Terastallization flags before moves resolve
        if (state.ruleset.allowTerastallization) {
            for (slot in state.activeSlots()) {
                val action = actions[slot] ?: continue
                if (action is BattleAction.UseMove && action.terastallize) {
                    val side = getSide(slot.side)
                    val u = getUnit(slot) ?: continue
                    val tera = u.teraType ?: continue
                    if (!side.hasUsedTera && !u.isFainted) {
                        setUnit(slot, u.copy(isTerastallized = true))
                        setSide(getSide(slot.side).copy(hasUsedTera = true))
                        teraSlots.add(slot)
                        log("${u.name} Terastallized into ${tera.displayName} type!", BattleEventTone.TERA)
                    }
                }
            }
        }

        // 3. Sort active move execution order by priority (+Prankster), effective speed, Tailwind, Trick Room
        fun effectivePriority(slot: BattleSlotId, act: BattleAction): Int {
            if (act !is BattleAction.UseMove) return -99
            val u = getUnit(slot) ?: return -99
            val m = u.moves.getOrNull(act.moveIndex) ?: return -99
            var p = m.priority
            if (m.category == MoveCategory.STATUS && BattleEffectsRegistry.isPrankster(u.ability)) p += 1
            return p
        }

        fun effSpeed(slot: BattleSlotId): Int {
            val side = getSide(slot.side)
            val u = getUnit(slot) ?: return 0
            return MainlineMechanics.calculateEffectiveSpeed(
                rawSpeed = u.stats.spe,
                stage = u.stageSpe,
                heldItem = u.activeItem,
                isParalyzed = u.status == MajorStatus.PARALYSIS,
                hasTailwind = side.tailwindTurns > 0
            )
        }

        val orderedSlots = state.activeSlots().mapNotNull { slot ->
            val act = actions[slot] ?: return@mapNotNull null
            if (act is BattleAction.UseMove) Triple(slot, act, effectivePriority(slot, act)) else null
        }.sortedWith { a, b ->
            when {
                a.third != b.third -> b.third.compareTo(a.third)
                else -> {
                    val s1 = effSpeed(a.first)
                    val s2 = effSpeed(b.first)
                    if (s1 == s2) if (nextBool()) -1 else 1
                    else if (field.trickRoomTurns > 0) s1.compareTo(s2) else s2.compareTo(s1)
                }
            }
        }

        // 4. Resolve each move sequentially
        for ((orderIdx, entry) in orderedSlots.withIndex()) {
            val (actorSlot, action, movePrio) = entry
            var atk = getUnit(actorSlot) ?: continue
            if (atk.isFainted) continue
            val isLastActor = orderIdx == orderedSlots.lastIndex
            val sideTone = if (actorSlot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
            val oppSideId = otherSideId(actorSlot.side)

            // Resolve charging move override
            val actualMoveIndex = atk.chargingMoveIndex ?: if (atk.encoreTurns > 0 && atk.encoredMoveIndex != null) {
                atk.encoredMoveIndex
            } else action.moveIndex
            val move = atk.moves.getOrNull(actualMoveIndex) ?: continue
            val spec = move.effectSpec

            // Mark unit as having acted this turn and expire any previous turn's Destiny Bond
            atk = atk.copy(hasActedThisTurn = true, destinyBondActive = false)
            setUnit(actorSlot, atk)

            // Flinch check (before moving)
            if (atk.flinched) {
                log("${atk.name} flinched and couldn't move!", BattleEventTone.STATUS)
                continue
            }

            val atkGm = state.gm.overrideFor(actorSlot)

            // Status impediment checks (with GM overrides & Champions ruleset support)
            if (atk.status == MajorStatus.SLEEP) {
                val forceWake = atkGm.forceWakeUp
                val wakes = when {
                    forceWake == true -> true
                    forceWake == false -> false
                    state.ruleset.useRevisedSleep -> {
                        val elapsed = (3 - atk.sleepTurnsLeft).coerceAtLeast(0)
                        nextInt(1000) < BattleRulesetHelper.championsSleepWakePermille(elapsed)
                    }
                    else -> atk.sleepTurnsLeft <= 1
                }
                if (!wakes) {
                    setUnit(actorSlot, getUnit(actorSlot)!!.copy(sleepTurnsLeft = (atk.sleepTurnsLeft - 1).coerceAtLeast(0)))
                    log(
                        if (forceWake == false) "[GM] ${atk.name} remained asleep!" else "${atk.name} is fast asleep!",
                        BattleEventTone.STATUS
                    )
                    continue
                } else {
                    atk = getUnit(actorSlot)!!.copy(status = MajorStatus.NONE, sleepTurnsLeft = 0)
                    setUnit(actorSlot, atk)
                    log(
                        if (forceWake == true) "[GM] ${atk.name} woke up!" else "${atk.name} woke up!",
                        BattleEventTone.STATUS
                    )
                }
            } else if (atk.status == MajorStatus.FREEZE) {
                val forceThaw = atkGm.forceThaw
                val thaws = when {
                    forceThaw == true || move.type == PokeType.FIRE || spec.thawsUser -> true
                    forceThaw == false -> false
                    state.ruleset.useRevisedFreeze -> {
                        val turnsFrozen = atk.freezeTurns
                        nextInt(1000) < BattleRulesetHelper.championsFreezeThawPermille(turnsFrozen)
                    }
                    else -> nextInt(100) < 20
                }
                if (thaws) {
                    atk = getUnit(actorSlot)!!.copy(status = MajorStatus.NONE, freezeTurns = 0)
                    setUnit(actorSlot, atk)
                    log(if (forceThaw == true) "[GM] ${atk.name} thawed out!" else "${atk.name} thawed out!", BattleEventTone.STATUS)
                } else {
                    setUnit(actorSlot, getUnit(actorSlot)!!.copy(freezeTurns = atk.freezeTurns + 1))
                    log("${atk.name} is frozen solid!", BattleEventTone.STATUS)
                    continue
                }
            } else if (atk.status == MajorStatus.PARALYSIS) {
                val forcePar = atkGm.forceFullParalysis
                val parThreshold = BattleRulesetHelper.fullParalysisThresholdPermille(state.ruleset)
                val fullPar = when (forcePar) {
                    true -> true
                    false -> false
                    null -> nextInt(1000) < parThreshold
                }
                if (fullPar) {
                    log(
                        if (forcePar == true) "[GM] ${atk.name} is fully paralyzed!" else "${atk.name} is fully paralyzed and couldn't move!",
                        BattleEventTone.STATUS
                    )
                    continue
                }
            }

            // Confusion check (2-5 turns; 33% self-hit for 40 BP typeless physical damage)
            atk = getUnit(actorSlot) ?: continue
            if (atk.confusionTurns > 0) {
                val nextConf = atk.confusionTurns - 1
                if (nextConf <= 0) {
                    atk = atk.copy(confusionTurns = 0)
                    setUnit(actorSlot, atk)
                    log("${atk.name} snapped out of confusion!", BattleEventTone.STATUS)
                } else {
                    atk = atk.copy(confusionTurns = nextConf)
                    setUnit(actorSlot, atk)
                    log("${atk.name} is confused!", BattleEventTone.STATUS)
                    if (nextInt(100) < 33) {
                        val lvlFactor = (2 * atk.level) / 5 + 2
                        val atkVal = floor(atk.stats.atk * MainlineMechanics.stageMultiplier(atk.stageAtk)).toInt().coerceAtLeast(1)
                        val defVal = floor(atk.stats.def * MainlineMechanics.stageMultiplier(atk.stageDef)).toInt().coerceAtLeast(1)
                        val selfDmg = (((lvlFactor * 40 * atkVal) / defVal) / 50 + 2).coerceAtLeast(1)
                        val hurt = atk.copy(currentHp = (atk.currentHp - selfDmg).coerceAtLeast(0))
                        setUnit(actorSlot, hurt)
                        hitSlots.add(actorSlot)
                        log("It hurt itself in its confusion (-$selfDmg HP)!", BattleEventTone.STATUS)
                        if (hurt.isFainted) log("${hurt.name} fainted!", BattleEventTone.KO)
                        continue
                    }
                }
            }

            // Assault Vest / Taunt / Disable blocks
            atk = getUnit(actorSlot) ?: continue
            if (atk.activeItem == HeldItem.ASSAULT_VEST && move.category == MoveCategory.STATUS) {
                log("${atk.name} can't use ${move.displayName} while holding Assault Vest!", BattleEventTone.ITEM)
                continue
            }
            if (atk.tauntTurns > 0 && move.category == MoveCategory.STATUS) {
                log("${atk.name} can't use ${move.displayName} after the Taunt!", BattleEventTone.STATUS)
                continue
            }
            if (atk.disableTurns > 0 && atk.disabledMoveIndex == actualMoveIndex) {
                log("${atk.name}'s ${move.displayName} is disabled!", BattleEventTone.STATUS)
                continue
            }
            if (move.currentPp <= 0 && atk.chargingMoveIndex == null) {
                log("${atk.name} has no PP left for ${move.displayName}!", BattleEventTone.NEUTRAL)
                continue
            }

            // Handle charge move turn 1
            if (spec.isChargeMove && atk.chargingMoveIndex == null) {
                val skipsCharge = spec.chargeSkippedInSun && field.weather == Weather.SUN
                if (!skipsCharge) {
                    val updatedMoves = atk.moves.toMutableList()
                    updatedMoves[actualMoveIndex] = move.copy(currentPp = (move.currentPp - 1).coerceAtLeast(0))
                    setUnit(actorSlot, atk.copy(moves = updatedMoves, chargingMoveIndex = actualMoveIndex, lastUsedMoveIndex = actualMoveIndex))
                    log("${atk.name} began charging ${move.displayName}!", sideTone)
                    continue
                }
            }

            // Deduct PP (unless firing turn 2 of a charge move), record lastUsedMove, lock Choice
            val updatedMoves = atk.moves.toMutableList()
            if (atk.chargingMoveIndex == null) {
                updatedMoves[actualMoveIndex] = move.copy(currentPp = (move.currentPp - 1).coerceAtLeast(0))
            }
            val isChoice = atk.activeItem in listOf(HeldItem.CHOICE_BAND, HeldItem.CHOICE_SPECS, HeldItem.CHOICE_SCARF)
            atk = atk.copy(
                moves = updatedMoves,
                chargingMoveIndex = null,
                lastUsedMoveIndex = actualMoveIndex,
                lockedMoveIndex = if (isChoice) actualMoveIndex else atk.lockedMoveIndex
            )
            setUnit(actorSlot, atk)
            if (primaryAttacker == null) primaryAttacker = actorSlot

            log("${atk.name} used ${move.displayName}!", sideTone)

            // Fake Out fails after turn 1 on field
            if (spec.isFakeOutOnly && atk.turnsOnField > 0) {
                log("But it failed! Fake Out only works on the user's first turn on the field.", BattleEventTone.NEUTRAL)
                continue
            }

            // Protect / Detect / Spiky Shield / King's Shield / Baneful Bunker / Wide Guard / Quick Guard
            if (spec.protectKind != ProtectKind.NONE) {
                val anyLivingFoe = BattleSlotId.forSide(oppSideId, format).any { getUnit(it)?.isFainted == false }
                if (!anyLivingFoe || (isLastActor && spec.protectKind !in setOf(ProtectKind.WIDE_GUARD, ProtectKind.QUICK_GUARD))) {
                    log("But it failed! Nothing left to block this turn.", BattleEventTone.NEUTRAL)
                    continue
                }
                when (spec.protectKind) {
                    ProtectKind.WIDE_GUARD -> {
                        setSide(getSide(actorSlot.side).copy(wideGuardActive = true))
                        log("Wide Guard protected ${getSide(actorSlot.side).trainerLabel}'s team from wide attacks!", BattleEventTone.STATUS)
                    }
                    ProtectKind.QUICK_GUARD -> {
                        setSide(getSide(actorSlot.side).copy(quickGuardActive = true))
                        log("Quick Guard protected ${getSide(actorSlot.side).trainerLabel}'s team from priority moves!", BattleEventTone.STATUS)
                    }
                    else -> {
                        val denom = 3.0.pow(atk.consecutiveProtectCount).toInt().coerceAtLeast(1)
                        val success = atk.consecutiveProtectCount == 0 || nextInt(denom) == 0
                        if (success) {
                            usedProtectThisTurn.add(actorSlot)
                            setUnit(
                                actorSlot,
                                atk.copy(
                                    isProtected = true,
                                    protectKind = spec.protectKind,
                                    consecutiveProtectCount = atk.consecutiveProtectCount + 1
                                )
                            )
                            val pct = "%.0f".format(100.0 / denom)
                            val extra = if (atk.consecutiveProtectCount > 0) " ($pct% odds)" else ""
                            log("${atk.name} protected itself$extra!", BattleEventTone.STATUS)
                        } else {
                            setUnit(actorSlot, atk.copy(consecutiveProtectCount = 0))
                            log("But it failed! Consecutive ${move.displayName} dropped to 1/$denom odds.", BattleEventTone.NEUTRAL)
                        }
                    }
                }
                continue
            }

            // Pick target for status moves
            fun resolveSingleTarget(requested: BattleSlotId?): BattleSlotId? {
                val redirect = redirectedTargetForSide[oppSideId]?.takeIf { getUnit(it)?.isFainted == false }
                if (redirect != null && move.targetApiName != "user") return redirect
                return requested?.takeIf { it.side == oppSideId && getUnit(it)?.isFainted == false }
                    ?: BattleSlotId.forSide(oppSideId, format).firstOrNull { getUnit(it)?.isFainted == false }
            }

            // Status / Tactical Moves
            if (move.category == MoveCategory.STATUS || (move.power ?: 0) <= 0) {
                var atkSide = getSide(actorSlot.side)
                var oppSide = getSide(oppSideId)
                val primaryDefSlot = resolveSingleTarget(action.targetSlot)
                var def = primaryDefSlot?.let { getUnit(it) }

                // Check honest UNSUPPORTED status move FIRST — never fake effects!
                if (spec.supportLevel == MoveSupportLevel.UNSUPPORTED) {
                    log("${move.displayName} is not yet simulated (no effect).", BattleEventTone.NEUTRAL)
                    continue
                }

                // Follow Me / Rage Powder
                if (spec.isFollowMe) {
                    redirectedTargetForSide[actorSlot.side] = actorSlot
                    log("${atk.name} became the center of attention!", BattleEventTone.STATUS)
                    continue
                }

                // Helping Hand
                if (spec.isHelpingHand) {
                    val allySlot = BattleSlotId.forSide(actorSlot.side, format).firstOrNull { it != actorSlot && getUnit(it)?.isFainted == false }
                    val ally = allySlot?.let { getUnit(it) }
                    if (allySlot != null && ally != null) {
                        setUnit(allySlot, ally.copy(helpingHandActive = true))
                        log("${atk.name} is ready to help ${ally.name} (1.5× power)!", BattleEventTone.STATUS)
                    } else {
                        log("But it failed! No active ally to boost.", BattleEventTone.NEUTRAL)
                    }
                    continue
                }

                // Substitute
                if (spec.setsSubstitute) {
                    val cost = (atk.maxHp / 4).coerceAtLeast(1)
                    if (atk.substituteHp > 0) {
                        log("${atk.name} already has a substitute!", BattleEventTone.NEUTRAL)
                    } else if (atk.currentHp <= cost) {
                        log("But it failed! ${atk.name} doesn't have enough HP for a Substitute.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(actorSlot, atk.copy(currentHp = atk.currentHp - cost, substituteHp = cost))
                        log("${atk.name} put in a Substitute (-$cost HP, $cost HP decoy)!", BattleEventTone.STATUS)
                    }
                    continue
                }

                // Roost / Healing moves / Rest
                if (spec.healFraction > 0.0) {
                    val isRest = spec.apiName == "rest"
                    if (atk.currentHp >= atk.maxHp) {
                        log("${atk.name}'s HP is already full!", BattleEventTone.NEUTRAL)
                    } else if (isRest && atk.status == MajorStatus.SLEEP) {
                        log("But it failed! ${atk.name} is already asleep.", BattleEventTone.NEUTRAL)
                    } else {
                        val heal = (atk.maxHp * spec.healFraction).toInt().coerceAtLeast(1)
                        val updated = if (isRest) {
                            atk.copy(
                                currentHp = atk.maxHp,
                                status = MajorStatus.SLEEP,
                                sleepTurnsLeft = 2,
                                freezeTurns = 0,
                                toxicCounter = 1
                            )
                        } else {
                            atk.copy(
                                currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp),
                                roostedThisTurn = spec.isRoost && PokeType.FLYING in atk.effectiveTypes
                            )
                        }
                        setUnit(actorSlot, updated)
                        if (isRest) {
                            log("${atk.name} went to sleep and restored all HP!", BattleEventTone.STATUS)
                        } else {
                            val roostNote = if (updated.roostedThisTurn) " (grounded this turn)" else ""
                            log("${atk.name} restored $heal HP$roostNote!", BattleEventTone.ITEM)
                        }
                    }
                    continue
                }

                // Field & Side Effects
                when (spec.hazardToSet) {
                    "SR" -> {
                        if (oppSide.hazards.stealthRock) log("Pointed stones are already floating around ${oppSide.trainerLabel}!", BattleEventTone.NEUTRAL)
                        else { setSide(oppSide.copy(hazards = oppSide.hazards.copy(stealthRock = true))); log("Pointed stones float around ${oppSide.trainerLabel}!", BattleEventTone.HAZARD) }
                        continue
                    }
                    "SPK" -> {
                        if (oppSide.hazards.spikesLayers >= 3) log("But it failed! Spikes are already at 3 layers.", BattleEventTone.NEUTRAL)
                        else {
                            val layers = oppSide.hazards.spikesLayers + 1
                            setSide(oppSide.copy(hazards = oppSide.hazards.copy(spikesLayers = layers)))
                            log("Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/3)!", BattleEventTone.HAZARD)
                        }
                        continue
                    }
                    "TSPK" -> {
                        if (oppSide.hazards.toxicSpikesLayers >= 2) log("But it failed! Toxic Spikes are already at 2 layers.", BattleEventTone.NEUTRAL)
                        else {
                            val layers = oppSide.hazards.toxicSpikesLayers + 1
                            setSide(oppSide.copy(hazards = oppSide.hazards.copy(toxicSpikesLayers = layers)))
                            log("Toxic Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/2)!", BattleEventTone.HAZARD)
                        }
                        continue
                    }
                    "WEB" -> {
                        if (oppSide.hazards.stickyWeb) log("Sticky Web is already set on ${oppSide.trainerLabel}'s side!", BattleEventTone.NEUTRAL)
                        else { setSide(oppSide.copy(hazards = oppSide.hazards.copy(stickyWeb = true))); log("A sticky web covers ${oppSide.trainerLabel}'s side!", BattleEventTone.HAZARD) }
                        continue
                    }
                }
                if (spec.clearsAllHazardsAndScreens) {
                    setSide(atkSide.copy(hazards = SideHazards()))
                    setSide(oppSide.copy(hazards = SideHazards(), reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0))
                    log("Defog cleared hazards and opponent screens!", BattleEventTone.HAZARD)
                    if (primaryDefSlot != null) applyStageChange(primaryDefSlot, BattleStatKind.EVA, -1)
                    continue
                }
                when (spec.screenToSet) {
                    "REF" -> {
                        if (atkSide.reflectTurns > 0) log("But it failed! Reflect is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(reflectTurns = 5)); log("Reflect raised ${atkSide.trainerLabel}'s Defense for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                    "LS" -> {
                        if (atkSide.lightScreenTurns > 0) log("But it failed! Light Screen is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(lightScreenTurns = 5)); log("Light Screen raised ${atkSide.trainerLabel}'s Sp. Def for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                    "VEIL" -> {
                        if (field.weather != Weather.SNOW) log("But it failed! Aurora Veil requires Snow.", BattleEventTone.NEUTRAL)
                        else if (atkSide.auroraVeilTurns > 0) log("But it failed! Aurora Veil is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(auroraVeilTurns = 5)); log("Aurora Veil shielded ${atkSide.trainerLabel} for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                }
                if (spec.setsTailwind) {
                    if (atkSide.tailwindTurns > 0) log("But it failed! Tailwind is already blowing.", BattleEventTone.NEUTRAL)
                    else { setSide(atkSide.copy(tailwindTurns = 4)); log("Tailwind boosted ${atkSide.trainerLabel}'s speed for 4 turns!", BattleEventTone.STATUS) }
                    continue
                }
                if (spec.togglesTrickRoom) {
                    field = field.copy(trickRoomTurns = if (field.trickRoomTurns > 0) 0 else 5)
                    log(if (field.trickRoomTurns > 0) "Dimensions twisted! Slower Pokémon move first for 5 turns." else "Dimensions returned to normal.", BattleEventTone.STATUS)
                    continue
                }
                spec.weatherToSet?.let { w ->
                    field = field.copy(weather = w, weatherTurnsLeft = if (w == Weather.NONE) 0 else 5)
                    log("The weather changed to ${w.label}!", BattleEventTone.STATUS)
                    continue
                }
                spec.terrainToSet?.let { t ->
                    field = field.copy(terrain = t, terrainTurnsLeft = if (t == Terrain.NONE) 0 else 5)
                    log("The battlefield turned into ${t.label} Terrain!", BattleEventTone.STATUS)
                    continue
                }

                // Belly Drum: -50% max HP, +6 Atk
                if (spec.isBellyDrum) {
                    val cost = (atk.maxHp / 2).coerceAtLeast(1)
                    if (atk.currentHp <= cost || atk.stageAtk >= 6) {
                        log("But it failed! ${atk.name} couldn't use Belly Drum.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(actorSlot, atk.copy(currentHp = atk.currentHp - cost, stageAtk = 6))
                        log("${atk.name} cut its own HP (-$cost) and maximized Attack (+6)!", BattleEventTone.STATUS)
                    }
                    continue
                }

                // Haze: reset all active stat stages
                if (spec.resetsAllStatStages) {
                    state.activeSlots().forEach { s ->
                        getUnit(s)?.takeIf { !it.isFainted }?.let { u ->
                            setUnit(s, u.copy(stageAtk = 0, stageDef = 0, stageSpa = 0, stageSpd = 0, stageSpe = 0, stageAcc = 0, stageEva = 0))
                        }
                    }
                    log("All stat changes were eliminated!", BattleEventTone.STATUS)
                    continue
                }

                // Court Change: swap hazards, screens, and Tailwind
                if (spec.isCourtChange) {
                    val newA = atkSide.copy(
                        hazards = oppSide.hazards,
                        reflectTurns = oppSide.reflectTurns,
                        lightScreenTurns = oppSide.lightScreenTurns,
                        auroraVeilTurns = oppSide.auroraVeilTurns,
                        tailwindTurns = oppSide.tailwindTurns
                    )
                    val newB = oppSide.copy(
                        hazards = atkSide.hazards,
                        reflectTurns = atkSide.reflectTurns,
                        lightScreenTurns = atkSide.lightScreenTurns,
                        auroraVeilTurns = atkSide.auroraVeilTurns,
                        tailwindTurns = atkSide.tailwindTurns
                    )
                    setSide(newA)
                    setSide(newB)
                    log("${atk.name} swapped the battle effects on each side!", BattleEventTone.HAZARD)
                    continue
                }

                // Destiny Bond
                if (spec.isDestinyBond) {
                    setUnit(actorSlot, atk.copy(destinyBondActive = true))
                    log("${atk.name} is trying to take its foe down with it!", BattleEventTone.STATUS)
                    continue
                }

                // Perish Song
                if (spec.isPerishSong) {
                    state.activeSlots().forEach { s ->
                        getUnit(s)?.takeIf { !it.isFainted && it.perishCount == 0 }?.let { u ->
                            setUnit(s, u.copy(perishCount = 3))
                        }
                    }
                    log("All Pokémon hearing the song will faint in 3 turns!", BattleEventTone.STATUS)
                    continue
                }

                // Pure self stat-boost moves (Swords Dance, Nasty Plot, Dragon Dance, Calm Mind, Tidy Up, etc.)
                if (spec.clearsOwnHazards && move.category == MoveCategory.STATUS && atkSide.hazards.hasAny) {
                    setSide(atkSide.copy(hazards = SideHazards()))
                    log("${atk.name} cleared hazards from its side!", BattleEventTone.HAZARD)
                }
                val selfChanges = spec.statChanges.filter { it.targetSelf }
                if (selfChanges.isNotEmpty() && !spec.isSwitchPivot) {
                    selfChanges.forEach { sc -> applyStageChange(actorSlot, sc.stat, sc.stages) }
                    continue
                }

                // Opponent-targeted status moves: check Protect, Good As Gold, Accuracy, Substitute
                if (primaryDefSlot == null || def == null) {
                    log("But there was no target!", BattleEventTone.NEUTRAL)
                    continue
                }
                if (def.isProtected && !spec.bypassesProtect && !atkGm.bypassProtect) {
                    log("${def.name} protected itself!", BattleEventTone.STATUS)
                    continue
                }
                if (BattleEffectsRegistry.hasGoodAsGold(def.ability)) {
                    log("${def.name}'s Good as Gold blocked ${move.displayName}!", BattleEventTone.ABILITY)
                    continue
                }
                // Check accuracy for targeted status moves (with GM override)
                val statusAccOverride = state.gm.effectiveAccuracyFor(actorSlot, action.moveIndex)
                when (statusAccOverride) {
                    ForceOutcome.FORCE_MISS -> {
                        log("[GM] ${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                        continue
                    }
                    ForceOutcome.FORCE_HIT -> {
                        log("[GM] Forced Hit on ${move.displayName}!", BattleEventTone.ABILITY)
                    }
                    ForceOutcome.NORMAL -> {
                        val accBase = move.accuracy
                        if (accBase != null) {
                            val accMult = MainlineMechanics.accuracyStageMultiplier(atk.stageAcc - def.stageEva)
                            val effAcc = (accBase * accMult).toInt().coerceIn(1, 100)
                            if (nextInt(1, 101) > effAcc) {
                                log("${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                                continue
                            }
                        }
                    }
                }

                // Roar / Whirlwind (bypasses Substitute in Gen 6+)
                if (spec.isPhaze) {
                    val oSide = getSide(oppSideId)
                    val oppBench = oSide.healthyBenchForPosition(primaryDefSlot.position, format)
                    if (oppBench.isEmpty()) {
                        log("But it failed! ${oSide.trainerLabelFor(primaryDefSlot.position)} has no healthy bench Pokémon.", BattleEventTone.NEUTRAL)
                    } else {
                        val pickIdx = oppBench[nextInt(oppBench.size)]
                        val (nextSide, info) = switchUnitOnSlot(oSide, primaryDefSlot.position, pickIdx, regenOutgoing = false)
                        if (info == null) continue
                        setSide(nextSide)
                        val dragged = getUnit(primaryDefSlot)
                        log("${dragged?.name} was dragged out by ${move.displayName}!", BattleEventTone.STATUS)
                        applySwitchInEffects(primaryDefSlot)
                    }
                    continue
                }

                // Substitute blocks non-sound targeted status moves
                if (def.substituteHp > 0 && !BattleEffectsRegistry.isSoundMove(move.apiName)) {
                    log("But it failed! ${def.name}'s Substitute blocked ${move.displayName}.", BattleEventTone.NEUTRAL)
                    continue
                }

                var didSomething = false
                if (spec.setsLeechSeed) {
                    if (PokeType.GRASS in def.effectiveTypes) {
                        log("It doesn't affect ${def.name} (Grass type)!", BattleEventTone.RESIST)
                    } else if (def.leechSeeded) {
                        log("${def.name} is already seeded!", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, def.copy(leechSeeded = true))
                        log("${def.name} was seeded!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsTaunt) {
                    if (def.tauntTurns > 0) log("${def.name} is already taunted!", BattleEventTone.NEUTRAL)
                    else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(tauntTurns = 3))
                        log("${def.name} fell for the Taunt (3 turns)!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsEncore) {
                    val lastIdx = def.lastUsedMoveIndex
                    if (def.encoreTurns > 0 || lastIdx == null || lastIdx !in def.moves.indices) {
                        log("But it failed! ${def.name} has no recent move to encore.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(encoreTurns = 3, encoredMoveIndex = lastIdx))
                        log("${def.name} must do an encore of ${def.moves[lastIdx].displayName}!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsDisable) {
                    val lastIdx = def.lastUsedMoveIndex
                    if (def.disableTurns > 0 || lastIdx == null || lastIdx !in def.moves.indices) {
                        log("But it failed! ${def.name} has no recent move to disable.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(disableTurns = 4, disabledMoveIndex = lastIdx))
                        log("${def.name}'s ${def.moves[lastIdx].displayName} was disabled (4 turns)!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsYawn) {
                    if (def.status != MajorStatus.NONE || def.yawnPending > 0) {
                        log("But it failed! ${def.name} is already affected.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(yawnPending = 2))
                        log("${def.name} grew drowsy! It will fall asleep next turn.", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.inflictsConfusion) {
                    def = getUnit(primaryDefSlot)!!
                    if (def.confusionTurns > 0) {
                        log("${def.name} is already confused!", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, def.copy(confusionTurns = nextInt(2, 6)))
                        log("${def.name} became confused!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.ailment != MajorStatus.NONE) {
                    def = getUnit(primaryDefSlot)!!
                    val isPranksterBlocked = BattleEffectsRegistry.normalizeAbility(atk.ability) == "prankster" &&
                        PokeType.DARK in def.effectiveTypes
                    val failReason = if (isPranksterBlocked) {
                        "Dark types are immune to Prankster moves."
                    } else {
                        statusImmunityReason(def, spec.ailment, field.terrain, move.type, move.apiName)
                    }
                    if (failReason != null) {
                        log("But it failed! $failReason", BattleEventTone.NEUTRAL)
                    } else {
                        val updated = when (spec.ailment) {
                            MajorStatus.SLEEP -> def.copy(status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                            MajorStatus.TOXIC -> def.copy(status = MajorStatus.TOXIC, toxicCounter = 1)
                            else -> def.copy(status = spec.ailment)
                        }
                        setUnit(primaryDefSlot, updated)
                        log("${def.name} was afflicted with ${spec.ailment.displayName}!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                val oppChanges = spec.statChanges.filterNot { it.targetSelf }
                if (oppChanges.isNotEmpty()) {
                    oppChanges.forEach { sc -> applyStageChange(primaryDefSlot, sc.stat, sc.stages) }
                    didSomething = true
                }
                // Pain Split: average HP evenly between user & target
                if (spec.isPainSplit) {
                    val avg = ((atk.currentHp + def.currentHp) / 2).coerceAtLeast(1)
                    setUnit(actorSlot, atk.copy(currentHp = avg.coerceAtMost(atk.maxHp)))
                    setUnit(primaryDefSlot, def.copy(currentHp = avg.coerceAtMost(def.maxHp)))
                    log("The battlers shared their pain ($avg HP each)!", BattleEventTone.STATUS)
                    continue
                }

                // Trick / Switcheroo: swap held items
                if (spec.isTrickItem) {
                    val aItem = atk.activeItem
                    val dItem = def.activeItem
                    setUnit(actorSlot, atk.copy(heldItem = dItem, itemConsumed = dItem == HeldItem.NONE, lockedMoveIndex = null))
                    setUnit(primaryDefSlot, def.copy(heldItem = aItem, itemConsumed = aItem == HeldItem.NONE, lockedMoveIndex = null))
                    log("${atk.name} switched items with ${def.name} (${aItem.displayName} ↔ ${dItem.displayName})!", BattleEventTone.ITEM)
                    continue
                }

                // Parting Shot pivot
                if (spec.isSwitchPivot && getSide(actorSlot.side).healthyBenchForPosition(actorSlot.position, format).isNotEmpty()) {
                    forcedSwitches.add(actorSlot)
                    log("${atk.name} retreated after ${move.displayName}!", BattleEventTone.STATUS)
                    didSomething = true
                }

                if (!didSomething) {
                    log("${move.displayName} is not yet simulated (no effect).", BattleEventTone.NEUTRAL)
                }
                continue
            }

            // Future Sight schedules delayed strike for 2 turns later
            if (spec.setsFutureSight) {
                val opp = getSide(oppSideId)
                val targetSlot = resolveSingleTarget(action.targetSlot)
                val targetUnit = targetSlot?.let { getUnit(it) }
                if (opp.futureSightTurns > 0) {
                    log("But it failed! Future Sight is already foreseen.", BattleEventTone.NEUTRAL)
                } else {
                    val projected = if (targetUnit != null) {
                        val neutralProxy = targetUnit.copy(types = listOf(PokeType.NORMAL), isTerastallized = false, teraType = null)
                        previewDamage(atk, neutralProxy, move, field, opp, isDoubles = isDoubles, attackerSide = getSide(actorSlot.side)).rolls[8]
                    } else 60
                    setSide(opp.copy(futureSightTurns = 3, futureSightDamage = projected.coerceAtLeast(1)))
                    log("${atk.name} foresaw an attack!", BattleEventTone.STATUS)
                }
                continue
            }

            // Sucker Punch check: fails if target isn't selecting a damaging move or already acted this turn
            if (spec.requiresTargetAttacking) {
                val checkSlot = resolveSingleTarget(action.targetSlot)
                val foeAct = checkSlot?.let { actions[it] }
                val foeUnit = checkSlot?.let { getUnit(it) }
                val isAttacking = foeAct is BattleAction.UseMove && foeUnit != null && !foeUnit.hasActedThisTurn &&
                    foeUnit.moves.getOrNull(foeAct.moveIndex)?.category != MoveCategory.STATUS
                if (!isAttacking) {
                    log("But it failed! Target wasn't preparing an attack.", BattleEventTone.NEUTRAL)
                    continue
                }
            }

            // Damaging Move target selection (single target vs Doubles spread + redirection)
            val targets: List<BattleSlotId> = if (isDoubles && move.isSpreadMove) {
                BattleSlotId.forSide(oppSideId, format).filter { getUnit(it)?.isFainted == false }
            } else {
                listOfNotNull(resolveSingleTarget(action.targetSlot))
            }
            if (targets.isEmpty()) {
                log("But there was no target!", BattleEventTone.NEUTRAL)
                continue
            }

            val hitMultiple = isDoubles && move.isSpreadMove && targets.size > 1
            if (isDoubles && move.isSpreadMove && getSide(oppSideId).wideGuardActive) {
                log("Wide Guard blocked ${move.displayName}!", BattleEventTone.STATUS)
                continue
            }
            if (movePrio > 0 && getSide(oppSideId).quickGuardActive) {
                log("Quick Guard blocked ${move.displayName}!", BattleEventTone.STATUS)
                continue
            }

            var totalDealtByAttack = 0
            var hitAnyTarget = false
            var sheerForceApplied = false

            for (defSlot in targets) {
                atk = getUnit(actorSlot) ?: break
                var def = getUnit(defSlot) ?: continue
                if (atk.isFainted || def.isFainted) continue

                if (field.terrain == Terrain.PSYCHIC && movePrio > 0 &&
                    BattleEffectsRegistry.isGrounded(def.effectiveTypes, def.ability)
                ) {
                    log("${def.name} is protected by Psychic Terrain!", BattleEventTone.STATUS)
                    continue
                }

                val isContact = spec.isContactOverride ?: BattleEffectsRegistry.isContactMove(move)
                val bypassesProtect = spec.bypassesProtect || atkGm.bypassProtect || (isContact && BattleEffectsRegistry.hasUnseenFist(atk.ability))

                if (def.isProtected && !bypassesProtect) {
                    log("${def.name} protected itself!", BattleEventTone.STATUS)
                    when (def.protectKind) {
                        ProtectKind.SPIKY_SHIELD -> if (isContact && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                            val chip = (atk.maxHp / 8).coerceAtLeast(1)
                            atk = atk.copy(currentHp = (atk.currentHp - chip).coerceAtLeast(0))
                            setUnit(actorSlot, atk)
                            log("${atk.name} was hurt by Spiky Shield (-$chip HP)!", BattleEventTone.STATUS)
                            if (atk.isFainted) log("${atk.name} fainted!", BattleEventTone.KO)
                        }
                        ProtectKind.KINGS_SHIELD -> if (isContact) {
                            applyStageChange(actorSlot, BattleStatKind.ATK, -1, "King's Shield")
                        }
                        ProtectKind.BANEFUL_BUNKER -> if (isContact && statusImmunityReason(atk, MajorStatus.POISON, field.terrain) == null) {
                            setUnit(actorSlot, atk.copy(status = MajorStatus.POISON))
                            log("${atk.name} was poisoned by Baneful Bunker!", BattleEventTone.STATUS)
                        }
                        else -> {}
                    }
                    continue
                }

                // Accuracy check (with GM override; Force Hit does NOT bypass Protect or type immunity unless separately toggled)
                val dmgAccOverride = state.gm.effectiveAccuracyFor(actorSlot, action.moveIndex)
                when (dmgAccOverride) {
                    ForceOutcome.FORCE_MISS -> {
                        log("[GM] ${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                        continue
                    }
                    ForceOutcome.FORCE_HIT -> {
                        log("[GM] Forced Hit on ${move.displayName}!", BattleEventTone.ABILITY)
                    }
                    ForceOutcome.NORMAL -> {
                        val acc = move.accuracy
                        if (acc != null) {
                            val accMult = MainlineMechanics.accuracyStageMultiplier(atk.stageAcc - def.stageEva)
                            val effAcc = (acc * accMult).toInt().coerceIn(1, 100)
                            if (nextInt(1, 101) > effAcc) {
                                log("${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                                continue
                            }
                        }
                    }
                }

                // Immunity Ability checks (use resolved effective type for Weather Ball / Terrain Pulse)
                val effMoveTypeCheck = BattleMoveHelpers.resolveEffectiveMoveType(move, field)
                val (immuneByAb, abName) = BattleEffectsRegistry.isHazardImmunityAbility(def.ability, effMoveTypeCheck)
                if (immuneByAb) {
                    when (BattleEffectsRegistry.normalizeAbility(def.ability)) {
                        "flash-fire" -> setUnit(defSlot, def.copy(flashFireBoosted = true))
                        "water-absorb", "volt-absorb", "dry-skin", "earth-eater" -> {
                            val heal = (def.maxHp / 4).coerceAtLeast(1)
                            setUnit(defSlot, def.copy(currentHp = (def.currentHp + heal).coerceAtMost(def.maxHp)))
                            log("${def.name}'s $abName restored $heal HP!", BattleEventTone.ABILITY)
                            continue
                        }
                        "lightning-rod", "storm-drain" -> {
                            applyStageChange(defSlot, BattleStatKind.SPA, 1, abName)
                            continue
                        }
                        "sap-sipper" -> {
                            applyStageChange(defSlot, BattleStatKind.ATK, 1, abName)
                            continue
                        }
                        "motor-drive" -> {
                            applyStageChange(defSlot, BattleStatKind.SPE, 1, abName)
                            continue
                        }
                        "well-baked-body" -> {
                            applyStageChange(defSlot, BattleStatKind.DEF, 2, abName)
                            continue
                        }
                    }
                    log("${def.name}'s $abName negated ${move.displayName}!", BattleEventTone.ABILITY)
                    continue
                }

                // Multi-hit count (exact 2-5 distribution: 35%, 35%, 15%, 15%)
                val hitCount = when {
                    spec.maxHits <= 1 -> 1
                    spec.minHits == spec.maxHits -> spec.minHits
                    spec.minHits == 2 && spec.maxHits == 5 -> {
                        val r = nextInt(100)
                        when {
                            r < 35 -> 2
                            r < 70 -> 3
                            r < 85 -> 4
                            else -> 5
                        }
                    }
                    else -> nextInt(spec.minHits, spec.maxHits + 1)
                }

                var hitsLanded = 0
                var subBrokenThisMove = false
                var hitSub = false
                var lastTypeEff = 1.0
                var lastCrit = false

                for (h in 1..hitCount) {
                    atk = getUnit(actorSlot) ?: break
                    def = getUnit(defSlot) ?: break
                    if (atk.isFainted || def.isFainted) break

                    val isCrit = when (atkGm.forceCrit) {
                        true -> true
                        false -> false
                        null -> spec.alwaysCrit || (if (spec.highCritRate) nextInt(8) == 0 else nextInt(24) == 0)
                    }
                    lastCrit = isCrit
                    val defSide = getSide(defSlot.side)
                    val atkSide = getSide(actorSlot.side)
                    val atkStage = if (move.category == MoveCategory.PHYSICAL) atk.stageAtk else atk.stageSpa
                    val defStage = if (move.category == MoveCategory.PHYSICAL) def.stageDef else def.stageSpd
                    val screenActive = defSide.auroraVeilTurns > 0 ||
                        ((move.category == MoveCategory.PHYSICAL || spec.targetsPhysicalDef) && defSide.reflectTurns > 0) ||
                        (move.category == MoveCategory.SPECIAL && !spec.targetsPhysicalDef && defSide.lightScreenTurns > 0)
                    val (ruinAtk, ruinDef) = ruinMultipliers(atk, def, move.category)
                    val atkStatKind = if (move.category == MoveCategory.PHYSICAL) BattleStatKind.ATK else BattleStatKind.SPA
                    val defStatKind = if (move.category == MoveCategory.PHYSICAL || spec.targetsPhysicalDef) BattleStatKind.DEF else BattleStatKind.SPD
                    val atkStatsAdj = atk.stats.let { st ->
                        val flat = state.gm.flatDeltaFor(actorSlot, atkStatKind)
                        if (flat == 0) st
                        else if (atkStatKind == BattleStatKind.ATK) st.copy(atk = (st.atk + flat).coerceAtLeast(1))
                        else st.copy(spa = (st.spa + flat).coerceAtLeast(1))
                    }
                    val defStatsAdj = def.stats.let { st ->
                        val flat = state.gm.flatDeltaFor(defSlot, defStatKind)
                        if (flat == 0) st
                        else if (defStatKind == BattleStatKind.DEF) st.copy(def = (st.def + flat).coerceAtLeast(1))
                        else st.copy(spd = (st.spd + flat).coerceAtLeast(1))
                    }
                    val gmAtkMult = state.gm.percentMultiplierFor(actorSlot, atkStatKind)
                    val gmDefMult = state.gm.percentMultiplierFor(defSlot, defStatKind)

                    val effMoveType = BattleMoveHelpers.resolveEffectiveMoveType(move, field)
                    val effPower = BattleMoveHelpers.resolveEffectivePower(move, atk, def, field)
                    val fixedDmg = BattleMoveHelpers.fixedDamageOverride(move, atk, def)
                    if (spec.isEndeavor && fixedDmg == 0) {
                        log("But it failed! ${def.name}'s HP is not higher than ${atk.name}'s.", BattleEventTone.NEUTRAL)
                        continue
                    }
                    val (atkPair, defPair) = BattleMoveHelpers.resolveCalcStats(move, atk, def, atkStatsAdj, defStatsAdj)

                    val dmgResult = if (fixedDmg != null) {
                        val eff = MainlineMechanics.effectiveness(effMoveType, def.effectiveTypes)
                        DamageResult(
                            rolls = List(16) { if (eff == 0.0) 0 else fixedDmg },
                            minDamage = if (eff == 0.0) 0 else fixedDmg,
                            maxDamage = if (eff == 0.0) 0 else fixedDmg,
                            minPercent = fixedDmg * 100.0 / def.maxHp.coerceAtLeast(1),
                            maxPercent = fixedDmg * 100.0 / def.maxHp.coerceAtLeast(1),
                            typeEffectiveness = eff,
                            stabMultiplier = 1.0,
                            weatherMultiplier = 1.0,
                            terrainMultiplier = 1.0,
                            critMultiplier = 1.0,
                            itemMultiplier = 1.0,
                            burnApplied = false,
                            screenApplied = false,
                            koSummary = "Fixed",
                            isStatusMove = false,
                            formulaBreakdown = "Fixed damage ($fixedDmg HP)",
                            ohkoChancePct = if (eff > 0.0 && fixedDmg >= def.currentHp) 100 else 0
                        )
                    } else {
                        val hasSec = move.ailmentChancePct > 0 || move.flinchChancePct > 0 || move.inflictsConfusion || move.statChanges.any { !it.targetSelf && it.chancePct < 100 }
                        if (hasSec && BattleEffectsRegistry.normalizeAbility(atk.ability) == "sheer-force") {
                            sheerForceApplied = true
                        }
                        val rawRes = MainlineMechanics.calculateDamage(
                            attackerLevel = atk.level,
                            attackerStats = atkPair.first,
                            attackerTypes = atk.types,
                            defenderStats = defPair.first,
                            defenderTypes = if (def.roostedThisTurn) def.effectiveTypes else def.types,
                            moveType = effMoveType,
                            moveCategory = move.category,
                            movePower = effPower,
                            attackStage = atkPair.second,
                            defenseStage = defPair.second,
                            weather = field.weather,
                            terrain = field.terrain,
                            isCritical = isCrit,
                            isBurned = atk.status == MajorStatus.BURN && !spec.doublesOnBurnParPsn,
                            hasScreen = screenActive,
                            attackerItem = atk.activeItem,
                            defenderItem = def.activeItem,
                            attackerPokemonId = atk.pokemonId,
                            attackerTeraType = if (atk.isTerastallized) atk.teraType else null,
                            defenderTeraType = if (def.isTerastallized && !def.roostedThisTurn) def.teraType else null,
                            attackerAbility = atk.ability,
                            defenderAbility = def.ability,
                            defenderAtFullHp = def.currentHp >= def.maxHp,
                            attackerFlashFire = atk.flashFireBoosted,
                            isSpreadMove = hitMultiple,
                            isDoubles = isDoubles,
                            defenderCanEvolve = def.canEvolve,
                            helpingHandActive = atk.helpingHandActive,
                            supremeOverlordFainted = atkSide.faintedCount,
                            ruinAtkMult = ruinAtk,
                            ruinDefMult = ruinDef,
                            attackerFlatBonusMult = (1.0 + (atkSide.trainerAt(actorSlot.position).statBoostPct / 100.0)) * gmAtkMult,
                            defenderFlatBonusMult = (1.0 + (defSide.trainerAt(defSlot.position).statBoostPct / 100.0)) * gmDefMult,
                            attackerHasStatus = atk.status != MajorStatus.NONE,
                            hasSecondaryEffect = hasSec,
                            isContactMove = BattleEffectsRegistry.isContactMove(move),
                            isPunchMove = BattleEffectsRegistry.isPunchMove(move.apiName)
                        )
                        val adjEff = BattleMoveHelpers.adjustedTypeEffectiveness(rawRes.typeEffectiveness, spec, def.effectiveTypes)
                        if (adjEff != rawRes.typeEffectiveness && rawRes.typeEffectiveness > 0.0) {
                            val scale = adjEff / rawRes.typeEffectiveness
                            val nr = rawRes.rolls.map { (it * scale).toInt().coerceAtLeast(1) }
                            rawRes.copy(rolls = nr, minDamage = nr.first(), maxDamage = nr.last(), typeEffectiveness = adjEff)
                        } else rawRes
                    }

                    lastTypeEff = dmgResult.typeEffectiveness
                    if (dmgResult.typeEffectiveness == 0.0) {
                        if (!atkGm.bypassImmunity) {
                            log("It doesn't affect ${def.name}...", BattleEventTone.RESIST)
                            break
                        } else {
                            log("[GM] Type immunity bypassed!", BattleEventTone.ABILITY)
                        }
                    }

                    val rollIdx = atkGm.forcedDamageRollIndex ?: nextInt(16)
                    var dealt = dmgResult.rolls[rollIdx.coerceIn(0, 15)]
                    if (dmgResult.typeEffectiveness == 0.0 && atkGm.bypassImmunity && dealt <= 0) {
                        dealt = (def.maxHp / 8).coerceAtLeast(1)
                    }
                    if (spec.isFinalGambit) {
                        atk = atk.copy(currentHp = 0)
                        setUnit(actorSlot, atk)
                        log("${atk.name} sacrificed itself for Final Gambit!", BattleEventTone.KO)
                    }
                    val bypassesSub = BattleEffectsRegistry.isSoundMove(move.apiName)
                    if (def.substituteHp > 0 && !bypassesSub) {
                        hitSub = true
                        val newSub = (def.substituteHp - dealt).coerceAtLeast(0)
                        def = def.copy(substituteHp = newSub)
                        hitsLanded++
                        if (newSub == 0) {
                            subBrokenThisMove = true
                            log("${def.name}'s Substitute took the hit and broke!", BattleEventTone.STATUS)
                        } else {
                            log("${def.name}'s Substitute absorbed $dealt damage ($newSub HP left).", BattleEventTone.STATUS)
                        }
                        setUnit(defSlot, def)
                        setUnit(actorSlot, atk)
                        continue
                    }

                    val hpBefore = def.currentHp
                    val wasFullHp = hpBefore >= def.maxHp
                    when {
                        def.activeItem == HeldItem.FOCUS_SASH && wasFullHp && dealt >= hpBefore -> {
                            dealt = (hpBefore - 1).coerceAtLeast(0)
                            def = def.copy(currentHp = 1, itemConsumed = true)
                            log("${def.name} hung on using its Focus Sash!", BattleEventTone.ITEM)
                        }
                        BattleEffectsRegistry.isSturdy(def.ability) && wasFullHp && dealt >= hpBefore -> {
                            dealt = (hpBefore - 1).coerceAtLeast(0)
                            def = def.copy(currentHp = 1)
                            log("${def.name} endured the hit with Sturdy!", BattleEventTone.ABILITY)
                        }
                        else -> {
                            def = def.copy(currentHp = (hpBefore - dealt).coerceAtLeast(0))
                        }
                    }
                    val actualDealt = (hpBefore - def.currentHp).coerceAtLeast(0)
                    hitsLanded++
                    totalDealtByAttack += actualDealt
                    hitSlots.add(defSlot)

                    val pct = "%.1f".format(dealt * 100.0 / def.maxHp)
                    val effNote = when {
                        dmgResult.typeEffectiveness >= 2.0 -> " Super effective!"
                        dmgResult.typeEffectiveness <= 0.5 -> " Not very effective."
                        else -> ""
                    }
                    val critNote = if (isCrit) " Critical hit!" else ""
                    val hitNote = if (hitCount > 1) " [Hit $h]" else ""
                    log(
                        "${def.name} took $dealt damage ($pct% HP).$hitNote$critNote$effNote",
                        when {
                            dmgResult.typeEffectiveness >= 2.0 || isCrit -> BattleEventTone.SUPER
                            dmgResult.typeEffectiveness <= 0.5 -> BattleEventTone.RESIST
                            else -> BattleEventTone.NEUTRAL
                        }
                    )

                    // Fire move thaws frozen defender
                    if (move.type == PokeType.FIRE && def.status == MajorStatus.FREEZE && !def.isFainted) {
                        def = def.copy(status = MajorStatus.NONE)
                        log("${def.name} thawed out from the heat!", BattleEventTone.STATUS)
                    }

                    // Weakness Policy
                    if (!def.isFainted && def.activeItem == HeldItem.WEAKNESS_POLICY && dmgResult.typeEffectiveness >= 2.0) {
                        def = def.copy(
                            itemConsumed = true,
                            stageAtk = (def.stageAtk + 2).coerceAtMost(6),
                            stageSpa = (def.stageSpa + 2).coerceAtMost(6)
                        )
                        log("${def.name}'s Weakness Policy boosted Atk & SpA (+2)!", BattleEventTone.ITEM)
                    }

                    // Sitrus Berry
                    if (!def.isFainted && def.activeItem == HeldItem.SITRUS_BERRY && def.currentHp <= def.maxHp / 2) {
                        val heal = (def.maxHp / 4).coerceAtLeast(1)
                        def = def.copy(currentHp = (def.currentHp + heal).coerceAtMost(def.maxHp), itemConsumed = true)
                        log("${def.name} ate Sitrus Berry (+$heal HP)!", BattleEventTone.ITEM)
                    }

                    // Rocky Helmet & Flame Body on contact
                    if (isContact && !atk.isFainted) {
                        if (def.activeItem == HeldItem.ROCKY_HELMET && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                            val chip = (atk.maxHp / 6).coerceAtLeast(1)
                            atk = atk.copy(currentHp = (atk.currentHp - chip).coerceAtLeast(0))
                            log("${atk.name} was hurt by Rocky Helmet (-$chip HP)!", BattleEventTone.ITEM)
                            if (atk.isFainted) {
                                log("${atk.name} fainted!", BattleEventTone.KO)
                            }
                        }
                        if (!atk.isFainted && BattleEffectsRegistry.hasFlameBody(def.ability) && statusImmunityReason(atk, MajorStatus.BURN) == null && nextInt(100) < 30) {
                            atk = atk.copy(status = MajorStatus.BURN)
                            log("${atk.name} was burned by ${def.name}'s Flame Body!", BattleEventTone.ABILITY)
                        }
                    }

                    setUnit(defSlot, def)
                    setUnit(actorSlot, atk)
                }

                if (hitsLanded > 0) hitAnyTarget = true
                if (hitsLanded > 1) log("Hit $hitsLanded times!", BattleEventTone.NEUTRAL)

                def = getUnit(defSlot) ?: continue
                atk = getUnit(actorSlot) ?: break

                // Secondary effects (only when direct damage landed, not blocked by active Substitute, and not suppressed by Sheer Force)
                if (hitsLanded > 0 && !def.isFainted && (!hitSub || subBrokenThisMove) && !sheerForceApplied) {
                    // Flinch (Astonish, Fake Out, Iron Head, Air Slash, Rock Slide, etc.)
                    if (spec.flinchChancePct > 0 && !def.hasActedThisTurn) {
                        val flinchHit = when (atkGm.forceSecondary) {
                            true -> true
                            false -> false
                            null -> nextInt(100) < spec.flinchChancePct
                        }
                        if (BattleEffectsRegistry.hasInnerFocus(def.ability)) {
                            log("${def.name}'s Inner Focus prevented flinching!", BattleEventTone.ABILITY)
                        } else if (flinchHit) {
                            def = def.copy(flinched = true)
                            setUnit(defSlot, def)
                            log(if (atkGm.forceSecondary == true) "[GM] ${def.name} flinched!" else "${def.name} flinched!", BattleEventTone.STATUS)
                        }
                    }
                    // Secondary ailment
                    if (spec.ailment != MajorStatus.NONE && spec.ailmentChancePct > 0) {
                        val ailHit = when (atkGm.forceSecondary) {
                            true -> true
                            false -> false
                            null -> nextInt(100) < spec.ailmentChancePct
                        }
                        if (statusImmunityReason(def, spec.ailment) == null && ailHit) {
                            val st = when (spec.ailment) {
                                MajorStatus.SLEEP -> def.copy(status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                                MajorStatus.TOXIC -> def.copy(status = MajorStatus.TOXIC, toxicCounter = 1)
                                else -> def.copy(status = spec.ailment)
                            }
                            setUnit(defSlot, st)
                            log("${def.name} was afflicted with ${spec.ailment.displayName}!", BattleEventTone.STATUS)
                        }
                    }
                    // Secondary opponent stat drops
                    spec.statChanges.filterNot { it.targetSelf }.forEach { sc ->
                        if (sc.chancePct >= 100 || nextInt(100) < sc.chancePct) {
                            applyStageChange(defSlot, sc.stat, sc.stages)
                        }
                    }
                }

                // Rapid Spin / Mortal Spin clears hazards
                if (spec.clearsOwnHazards && hitsLanded > 0 && !atk.isFainted) {
                    val atkSide = getSide(actorSlot.side)
                    if (atkSide.hazards.hasAny) {
                        setSide(atkSide.copy(hazards = SideHazards()))
                        log("${atk.name} blew away entry hazards!", BattleEventTone.HAZARD)
                    }
                }

                // Knock Off removes held item
                if (spec.isKnockOff && hitsLanded > 0 && !def.isFainted && def.activeItem != HeldItem.NONE && (!hitSub || subBrokenThisMove)) {
                    val knocked = def.activeItem.displayName
                    def = def.copy(itemConsumed = true, lockedMoveIndex = null)
                    setUnit(defSlot, def)
                    log("${atk.name} knocked off ${def.name}'s $knocked!", BattleEventTone.ITEM)
                }

                // Clear Smog resets target stat stages
                if (spec.resetsTargetStatStages && hitsLanded > 0 && !def.isFainted && (!hitSub || subBrokenThisMove)) {
                    def = def.copy(stageAtk = 0, stageDef = 0, stageSpa = 0, stageSpd = 0, stageSpe = 0, stageAcc = 0, stageEva = 0)
                    setUnit(defSlot, def)
                    log("${def.name}'s stat changes were removed!", BattleEventTone.STATUS)
                }

                // Dragon Tail / Circle Throw force switch on hit
                if (spec.forcesSwitchOnHit && hitsLanded > 0 && !def.isFainted && (!hitSub || subBrokenThisMove)) {
                    val oSide = getSide(defSlot.side)
                    val oppBench = oSide.healthyBenchForPosition(defSlot.position, format)
                    if (oppBench.isNotEmpty()) {
                        val pickIdx = oppBench[nextInt(oppBench.size)]
                        val (nextSide, info) = switchUnitOnSlot(oSide, defSlot.position, pickIdx, regenOutgoing = false)
                        if (info != null) {
                            setSide(nextSide)
                            log("${getUnit(defSlot)?.name} was dragged out by ${move.displayName}!", BattleEventTone.STATUS)
                            applySwitchInEffects(defSlot)
                        }
                    }
                }

                // Destiny Bond triggers when defender with Destiny Bond is KO'd by a direct attack
                if (def.isFainted) {
                    log("${def.name} fainted!", BattleEventTone.KO)
                    if (def.destinyBondActive && !atk.isFainted) {
                        atk = atk.copy(currentHp = 0, destinyBondActive = false)
                        setUnit(actorSlot, atk)
                        log("${def.name} took ${atk.name} down with it (Destiny Bond)!", BattleEventTone.KO)
                    }
                }
            }

            // Post-attack self effects: recoil/drain/Life Orb require actual HP damage; self stat drops & pivot switch fire even on Substitute hit
            atk = getUnit(actorSlot) ?: continue
            if (!atk.isFainted && (totalDealtByAttack > 0 || hitAnyTarget)) {
                if (totalDealtByAttack > 0) {
                    if (spec.recoilFraction > 0.0 && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                        val rec = (totalDealtByAttack * spec.recoilFraction).toInt().coerceAtLeast(1)
                        atk = atk.copy(currentHp = (atk.currentHp - rec).coerceAtLeast(0))
                        log("${atk.name} took $rec recoil damage!", BattleEventTone.STATUS)
                    }
                    if (spec.drainFraction > 0.0 && atk.currentHp < atk.maxHp) {
                        val heal = (totalDealtByAttack * spec.drainFraction).toInt().coerceAtLeast(1)
                        atk = atk.copy(currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp))
                        log("${atk.name} drained $heal HP!", BattleEventTone.ITEM)
                    }
                    if (atk.activeItem == HeldItem.LIFE_ORB && !sheerForceApplied && !atk.isFainted && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                        val recoil = (atk.maxHp / 10).coerceAtLeast(1)
                        atk = atk.copy(currentHp = (atk.currentHp - recoil).coerceAtLeast(0))
                        log("${atk.name} lost $recoil HP from Life Orb.", BattleEventTone.ITEM)
                    }
                    setUnit(actorSlot, atk)
                }
                if (hitAnyTarget) {
                    spec.statChanges.filter { it.targetSelf }.forEach { sc ->
                        if (sc.chancePct >= 100 || nextInt(100) < sc.chancePct) {
                            applyStageChange(actorSlot, sc.stat, sc.stages)
                        }
                    }
                    atk = getUnit(actorSlot) ?: continue
                    if (atk.isFainted) {
                        log("${atk.name} fainted!", BattleEventTone.KO)
                    } else if (spec.isSwitchPivot && getSide(actorSlot.side).healthyBenchForPosition(actorSlot.position, format).isNotEmpty()) {
                        forcedSwitches.add(actorSlot)
                        log("${atk.name} pivoted out after ${move.displayName}!", BattleEventTone.STATUS)
                    }
                } else if (atk.isFainted) {
                    log("${atk.name} fainted!", BattleEventTone.KO)
                }
            }
        }

        // 5. End-of-turn recovery, Leech Seed, Yawn, volatile timers, Weather chip, Status chip
        for (slot in state.activeSlots()) {
            var u = getUnit(slot) ?: continue
            if (u.isFainted) continue
            val magicGuard = BattleEffectsRegistry.hasMagicGuard(u.ability)

            // Reset consecutive Protect counter if unit didn't succeed with Protect this turn
            if (slot !in usedProtectThisTurn && u.consecutiveProtectCount > 0) {
                u = u.copy(consecutiveProtectCount = 0)
            }

            if (BattleEffectsRegistry.isSpeedBoost(u.ability) && u.stageSpe < 6) {
                u = u.copy(stageSpe = u.stageSpe + 1)
                log("${u.name}'s Speed Boost raised Speed (+1)!", BattleEventTone.ABILITY)
            }

            when (u.activeItem) {
                HeldItem.LEFTOVERS -> if (u.currentHp < u.maxHp) {
                    val heal = (u.maxHp / 16).coerceAtLeast(1)
                    u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                    log("${u.name} restored $heal HP with Leftovers.", BattleEventTone.ITEM)
                }
                HeldItem.BLACK_SLUDGE -> {
                    if (PokeType.POISON in u.effectiveTypes) {
                        if (u.currentHp < u.maxHp) {
                            val heal = (u.maxHp / 16).coerceAtLeast(1)
                            u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                            log("${u.name} restored $heal HP with Black Sludge.", BattleEventTone.ITEM)
                        }
                    } else if (!magicGuard) {
                        val chip = (u.maxHp / 8).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by Black Sludge (-$chip HP).", BattleEventTone.STATUS)
                    }
                }
                HeldItem.FLAME_ORB -> if (statusImmunityReason(u, MajorStatus.BURN) == null) {
                    u = u.copy(status = MajorStatus.BURN)
                    log("${u.name} was burned by Flame Orb!", BattleEventTone.STATUS)
                }
                else -> {}
            }

            // Poison Heal restores 1/8 HP instead of taking poison chip
            val isPoisoned = u.status == MajorStatus.POISON || u.status == MajorStatus.TOXIC
            if (!u.isFainted && isPoisoned && BattleEffectsRegistry.hasPoisonHeal(u.ability)) {
                if (u.currentHp < u.maxHp) {
                    val heal = (u.maxHp / 8).coerceAtLeast(1)
                    u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                    log("${u.name}'s Poison Heal restored $heal HP!", BattleEventTone.ABILITY)
                }
            } else if (!u.isFainted && !magicGuard) {
                when (u.status) {
                    MajorStatus.BURN -> {
                        val chip = (u.maxHp / 16).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by burn (-$chip HP).", BattleEventTone.STATUS)
                    }
                    MajorStatus.POISON -> {
                        val chip = (u.maxHp / 8).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by poison (-$chip HP).", BattleEventTone.STATUS)
                    }
                    MajorStatus.TOXIC -> {
                        val chip = floor(u.maxHp * (u.toxicCounter / 16.0)).toInt().coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0), toxicCounter = (u.toxicCounter + 1).coerceAtMost(15))
                        log("${u.name} was badly hurt by poison (-$chip HP).", BattleEventTone.STATUS)
                    }
                    else -> {}
                }
            }

            // Leech Seed drain
            if (!u.isFainted && u.leechSeeded && !magicGuard) {
                val drain = (u.maxHp / 8).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp - drain).coerceAtLeast(0))
                log("${u.name}'s health was sapped by Leech Seed (-$drain HP)!", BattleEventTone.STATUS)
                val oppSlot = BattleSlotId.forSide(otherSideId(slot.side), format).firstOrNull { getUnit(it)?.isFainted == false }
                oppSlot?.let { os ->
                    val receiver = getUnit(os)
                    if (receiver != null && receiver.currentHp < receiver.maxHp) {
                        val healed = (receiver.currentHp + drain).coerceAtMost(receiver.maxHp)
                        setUnit(os, receiver.copy(currentHp = healed))
                    }
                }
            }

            // Sandstorm chip
            if (!u.isFainted && !magicGuard && field.weather == Weather.SAND && u.effectiveTypes.none { it in setOf(PokeType.ROCK, PokeType.GROUND, PokeType.STEEL) }) {
                val chip = (u.maxHp / 16).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                log("${u.name} is buffeted by the sandstorm (-$chip HP).", BattleEventTone.STATUS)
            }

            // Grassy Terrain healing
            if (field.terrain == Terrain.GRASSY && !u.isFainted && u.currentHp < u.maxHp && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                val heal = (u.maxHp / 16).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
            }

            // Yawn countdown
            if (!u.isFainted && u.yawnPending > 0) {
                if (u.yawnPending == 1) {
                    val yawnBlocked = statusImmunityReason(u, MajorStatus.SLEEP, field.terrain)
                    if (yawnBlocked == null) {
                        u = u.copy(yawnPending = 0, status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                        log("${u.name} fell asleep from Yawn!", BattleEventTone.STATUS)
                    } else {
                        u = u.copy(yawnPending = 0)
                        log("${u.name} stayed awake! $yawnBlocked", BattleEventTone.NEUTRAL)
                    }
                } else {
                    u = u.copy(yawnPending = u.yawnPending - 1)
                }
            }

            // Perish Song countdown
            if (!u.isFainted && u.perishCount > 0) {
                val nextP = u.perishCount - 1
                if (nextP == 0) {
                    u = u.copy(currentHp = 0, perishCount = 0)
                    log("${u.name}'s perish count fell to 0!", BattleEventTone.KO)
                } else {
                    u = u.copy(perishCount = nextP)
                    log("${u.name}'s perish count fell to $nextP.", BattleEventTone.STATUS)
                }
            }

            // Decrement volatile turn counters & advance turnsOnField
            val nextTaunt = (u.tauntTurns - 1).coerceAtLeast(0)
            val nextEncore = (u.encoreTurns - 1).coerceAtLeast(0)
            val nextDisable = (u.disableTurns - 1).coerceAtLeast(0)
            u = u.copy(
                tauntTurns = nextTaunt,
                encoreTurns = nextEncore,
                encoredMoveIndex = if (nextEncore == 0) null else u.encoredMoveIndex,
                disableTurns = nextDisable,
                disabledMoveIndex = if (nextDisable == 0) null else u.disabledMoveIndex,
                roostedThisTurn = false,
                turnsOnField = u.turnsOnField + 1
            )

            if (u.isFainted) log("${u.name} fainted!", BattleEventTone.KO)
            setUnit(slot, u)
        }

        // Future Sight strikes end-of-turn when timer hits 1
        fun tickFutureSight(side: BattleSideState): BattleSideState {
            if (side.futureSightTurns <= 0) return side
            val nextT = side.futureSightTurns - 1
            if (nextT == 0) {
                val slot0 = BattleSlotId.forSide(side.id, format).firstOrNull { side.unitFor(it.position)?.isFainted == false }
                if (slot0 != null) {
                    val target = side.unitFor(slot0.position)!!
                    val eff = MainlineMechanics.effectiveness(PokeType.PSYCHIC, target.effectiveTypes)
                    val dmg = (side.futureSightDamage * eff).toInt()
                    if (dmg > 0) {
                        val updated = target.copy(currentHp = (target.currentHp - dmg).coerceAtLeast(0))
                        setUnit(slot0, updated)
                        log("${target.name} took the Future Sight attack (-$dmg HP)!", BattleEventTone.SUPER)
                        if (updated.isFainted) log("${target.name} fainted!", BattleEventTone.KO)
                    } else {
                        log("Future Sight had no effect on ${target.name}!", BattleEventTone.RESIST)
                    }
                }
                return getSide(side.id).copy(futureSightTurns = 0, futureSightDamage = 0)
            }
            return side.copy(futureSightTurns = nextT)
        }
        sA = tickFutureSight(sA)
        sB = tickFutureSight(sB)

        // Decrement side & field timers
        sA = sA.copy(
            tailwindTurns = (sA.tailwindTurns - 1).coerceAtLeast(0),
            reflectTurns = (sA.reflectTurns - 1).coerceAtLeast(0),
            lightScreenTurns = (sA.lightScreenTurns - 1).coerceAtLeast(0),
            auroraVeilTurns = (sA.auroraVeilTurns - 1).coerceAtLeast(0)
        )
        sB = sB.copy(
            tailwindTurns = (sB.tailwindTurns - 1).coerceAtLeast(0),
            reflectTurns = (sB.reflectTurns - 1).coerceAtLeast(0),
            lightScreenTurns = (sB.lightScreenTurns - 1).coerceAtLeast(0),
            auroraVeilTurns = (sB.auroraVeilTurns - 1).coerceAtLeast(0)
        )
        var nextWeather = field.weather
        var nextWeatherTurns = field.weatherTurnsLeft
        if (field.weatherTurnsLeft > 0) {
            nextWeatherTurns = field.weatherTurnsLeft - 1
            if (nextWeatherTurns == 0 && field.weather != Weather.NONE) {
                log("The ${field.weather.label.lowercase()} subsided.", BattleEventTone.STATUS)
                nextWeather = Weather.NONE
            }
        }
        var nextTerrain = field.terrain
        var nextTerrainTurns = field.terrainTurnsLeft
        if (field.terrainTurnsLeft > 0) {
            nextTerrainTurns = field.terrainTurnsLeft - 1
            if (nextTerrainTurns == 0 && field.terrain != Terrain.NONE) {
                log("The ${field.terrain.label} Terrain faded.", BattleEventTone.STATUS)
                nextTerrain = Terrain.NONE
            }
        }
        field = field.copy(
            weather = nextWeather,
            weatherTurnsLeft = nextWeatherTurns,
            terrain = nextTerrain,
            terrainTurnsLeft = nextTerrainTurns,
            trickRoomTurns = (field.trickRoomTurns - 1).coerceAtLeast(0),
            turnNumber = field.turnNumber + 1
        )

        val winner = when {
            sA.allFainted && sB.allFainted -> BattleSideId.SIDE_A
            sB.allFainted -> BattleSideId.SIDE_A
            sA.allFainted -> BattleSideId.SIDE_B
            else -> null
        }
        if (winner != null) {
            val winLabel = if (winner == BattleSideId.SIDE_A) sA.trainerLabel else sB.trainerLabel
            log("$winLabel wins the battle!", BattleEventTone.KO)
        }

        // Determine forced switches per owning trainer (so A1 & A2 never claim each other's bench)
        if (winner == null) {
            fun addForcedForSide(side: BattleSideState) {
                val claimedByTrainer = mutableMapOf<Int, Int>()
                for (existing in forcedSwitches) {
                    if (existing.side == side.id) {
                        val tIdx = side.trainerOwnerIndex(existing.position)
                        claimedByTrainer[tIdx] = (claimedByTrainer[tIdx] ?: 0) + 1
                    }
                }
                for (slot in BattleSlotId.forSide(side.id, format)) {
                    if (side.unitFor(slot.position)?.isFainted == true && slot !in forcedSwitches) {
                        val tIdx = side.trainerOwnerIndex(slot.position)
                        val benchCount = side.healthyBenchForPosition(slot.position, format).size
                        val alreadyClaimed = claimedByTrainer[tIdx] ?: 0
                        if (alreadyClaimed < benchCount) {
                            forcedSwitches.add(slot)
                            claimedByTrainer[tIdx] = alreadyClaimed + 1
                        }
                    }
                }
            }
            addForcedForSide(sA)
            addForcedForSide(sB)
        }

        val firstLiving = BattleSlotId.forSide(BattleSideId.SIDE_A, format)
            .firstOrNull { sA.unitFor(it.position)?.isFainted == false }
            ?: BattleSlotId.A1

        return state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            pendingActions = emptyMap(),
            selectingSlot = firstLiving,
            forcedSwitchSlots = forcedSwitches.distinct(),
            winner = winner,
            events = (newEvents.reversed() + state.events).take(200),
            nextEventId = evId,
            rng = rng,
            gm = state.gm.tickTurnEnd(),
            animCue = BattleAnimCue(
                sequence = state.animCue.sequence + 1L,
                attackerSlot = primaryAttacker,
                hitSlots = hitSlots.distinct(),
                teraSlots = teraSlots,
                bannerText = bannerText
            )
        )
    }

    private fun statusImmunityReason(
        target: BattleUnit,
        ailment: MajorStatus,
        terrain: Terrain = Terrain.NONE,
        moveType: PokeType? = null,
        moveApiName: String = ""
    ): String? {
        if (target.status != MajorStatus.NONE) return "${target.name} already has ${target.status.displayName}."
        val grounded = BattleEffectsRegistry.isGrounded(target.effectiveTypes, target.ability)
        if (terrain == Terrain.MISTY && grounded) return "Misty Terrain prevents status conditions."
        if (ailment == MajorStatus.SLEEP && terrain == Terrain.ELECTRIC && grounded) {
            return "Electric Terrain prevents sleep."
        }
        val moveKey = moveApiName.lowercase()
        val isPowderMove = moveKey in setOf("spore", "sleep-powder", "stun-spore", "poison-powder")
        if (isPowderMove && PokeType.GRASS in target.effectiveTypes) {
            return "Grass types are immune to powder moves."
        }
        if (ailment == MajorStatus.PARALYSIS && moveType == PokeType.ELECTRIC && PokeType.GROUND in target.effectiveTypes) {
            return "Ground types are immune to Electric paralysis."
        }
        return when (ailment) {
            MajorStatus.BURN -> if (PokeType.FIRE in target.effectiveTypes) "Fire types can't be burned." else null
            MajorStatus.FREEZE -> if (PokeType.ICE in target.effectiveTypes) "Ice types can't be frozen." else null
            MajorStatus.PARALYSIS -> if (PokeType.ELECTRIC in target.effectiveTypes) "Electric types can't be paralyzed." else null
            MajorStatus.POISON, MajorStatus.TOXIC ->
                if (PokeType.POISON in target.effectiveTypes || PokeType.STEEL in target.effectiveTypes)
                    "Poison/Steel types can't be poisoned." else null
            else -> null
        }
    }

    fun applyForcedSwitch(state: BattleArenaState, slotId: BattleSlotId, newIndex: Int): BattleArenaState {
        var sA = state.sideA
        var sB = state.sideB
        var field = state.field
        val format = state.format
        val side = if (slotId.side == BattleSideId.SIDE_A) sA else sB
        val allowed = side.healthyBenchForPosition(slotId.position, format)
        if (newIndex !in allowed) return state

        var updatedSide: BattleSideState = if (side.trainers.isNotEmpty()) {
            val tIdx = side.trainerOwnerIndex(slotId.position)
            val trainer = side.trainers[tIdx]
            val localPos = side.localSlotOffset(slotId.position)
            val oldIdx = trainer.activeIndexFor(localPos)
            val roster = trainer.roster.toMutableList()
            if (oldIdx != null && oldIdx in roster.indices && oldIdx != newIndex) {
                val outgoing = roster[oldIdx]
                val regenHeal = if (!outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
            }
            val nextTrainer = if (localPos == 0) trainer.copy(roster = roster, activeIndex = newIndex)
            else trainer.copy(roster = roster, activeIndex2 = newIndex)
            side.withUpdatedTrainer(tIdx, nextTrainer)
        } else {
            val oldIdx = side.activeIndexFor(slotId.position)
            val roster = side.roster.toMutableList()
            if (oldIdx != null && oldIdx in roster.indices && oldIdx != newIndex) {
                val outgoing = roster[oldIdx]
                val regenHeal = if (!outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
            }
            if (slotId.position == 0) side.copy(roster = roster, activeIndex = newIndex)
            else side.copy(roster = roster, activeIndex2 = newIndex)
        }

        val evs = mutableListOf<BattleNarrativeEvent>()
        var evId = state.nextEventId
        fun log(text: String, tone: BattleEventTone) {
            evs.add(0, BattleNarrativeEvent(evId++, field.turnNumber, text, tone))
        }

        var finalUnit = updatedSide.unitFor(slotId.position)
        log("${updatedSide.trainerLabelFor(slotId.position)} sent out ${finalUnit?.name}!", if (slotId.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B)

        if (finalUnit != null) {
            val hz = updatedSide.hazards
            val ignores = BattleEffectsRegistry.ignoresHazardDamage(finalUnit)
            if (hz.stealthRock && !ignores) {
                val dmg = MainlineMechanics.stealthRockDamage(finalUnit.maxHp, finalUnit.effectiveTypes, false)
                finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - dmg).coerceAtLeast(0))
                log("Stealth Rock hit ${finalUnit.name} (-$dmg HP)!", BattleEventTone.HAZARD)
            }
            if (!finalUnit.isFainted && hz.spikesLayers > 0 && !ignores) {
                val sp = MainlineMechanics.spikesDamage(finalUnit.maxHp, hz.spikesLayers, finalUnit.effectiveTypes, finalUnit.ability, false)
                if (sp > 0) {
                    finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - sp).coerceAtLeast(0))
                    log("Spikes hit ${finalUnit.name} (-$sp HP)!", BattleEventTone.HAZARD)
                }
            }
            if (!finalUnit.isFainted && hz.toxicSpikesLayers > 0 && BattleEffectsRegistry.isGrounded(finalUnit.effectiveTypes, finalUnit.ability)) {
                if (PokeType.POISON in finalUnit.effectiveTypes) {
                    updatedSide = updatedSide.copy(hazards = hz.copy(toxicSpikesLayers = 0))
                    log("${finalUnit.name} absorbed the Toxic Spikes!", BattleEventTone.HAZARD)
                } else if (!ignores && finalUnit.status == MajorStatus.NONE && PokeType.STEEL !in finalUnit.effectiveTypes) {
                    val st = if (hz.toxicSpikesLayers >= 2) MajorStatus.TOXIC else MajorStatus.POISON
                    finalUnit = finalUnit.copy(status = st, toxicCounter = 1)
                    log("${finalUnit.name} was poisoned by Toxic Spikes!", BattleEventTone.HAZARD)
                }
            }
            if (!finalUnit.isFainted && hz.stickyWeb && !ignores && BattleEffectsRegistry.isGrounded(finalUnit.effectiveTypes, finalUnit.ability)) {
                val (webbed, _) = finalUnit.withStageDelta(BattleStatKind.SPE, -1)
                finalUnit = webbed
                log("${finalUnit.name} was caught in a Sticky Web (-1 Spe)!", BattleEventTone.HAZARD)
            }
            if (updatedSide.trainers.isNotEmpty()) {
                val tIdx = updatedSide.trainerOwnerIndex(slotId.position)
                val trainer = updatedSide.trainers[tIdx]
                val finalRoster = trainer.roster.toMutableList()
                finalRoster[newIndex] = finalUnit
                updatedSide = updatedSide.withUpdatedTrainer(tIdx, trainer.copy(roster = finalRoster))
            } else {
                val finalRoster = updatedSide.roster.toMutableList()
                finalRoster[newIndex] = finalUnit
                updatedSide = updatedSide.copy(roster = finalRoster)
            }
        }

        if (slotId.side == BattleSideId.SIDE_A) sA = updatedSide else sB = updatedSide

        // Trigger switch-in abilities on forced switch-in
        if (finalUnit != null && !finalUnit.isFainted) {
            val ab = BattleEffectsRegistry.normalizeAbility(finalUnit.ability)
            val oppSideId = if (slotId.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
            when (ab) {
                "intimidate" -> {
                    var opp = if (oppSideId == BattleSideId.SIDE_A) sA else sB
                    BattleSlotId.forSide(oppSideId, format).forEach { foeSlot ->
                        val foe = opp.unitFor(foeSlot.position) ?: return@forEach
                        if (!foe.isFainted && !BattleEffectsRegistry.hasInnerFocus(foe.ability)) {
                            val (dropped, _) = foe.withStageDelta(BattleStatKind.ATK, -1)
                            if (opp.trainers.isNotEmpty()) {
                                val ftIdx = opp.trainerOwnerIndex(foeSlot.position)
                                val fTrainer = opp.trainers[ftIdx]
                                val fIdx = fTrainer.activeIndexFor(opp.localSlotOffset(foeSlot.position)) ?: return@forEach
                                val fRoster = fTrainer.roster.toMutableList()
                                fRoster[fIdx] = dropped
                                opp = opp.withUpdatedTrainer(ftIdx, fTrainer.copy(roster = fRoster))
                            } else {
                                val fIdx = opp.activeIndexFor(foeSlot.position) ?: return@forEach
                                val fRoster = opp.roster.toMutableList()
                                fRoster[fIdx] = dropped
                                opp = opp.copy(roster = fRoster)
                            }
                            log("${finalUnit.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
                        }
                    }
                    if (oppSideId == BattleSideId.SIDE_A) sA = opp else sB = opp
                }
                "drought" -> { field = field.copy(weather = Weather.SUN, weatherTurnsLeft = 5); log("${finalUnit.name}'s Drought made the sunlight harsh!", BattleEventTone.ABILITY) }
                "drizzle" -> { field = field.copy(weather = Weather.RAIN, weatherTurnsLeft = 5); log("${finalUnit.name}'s Drizzle made it rain!", BattleEventTone.ABILITY) }
                "sand-stream" -> { field = field.copy(weather = Weather.SAND, weatherTurnsLeft = 5); log("${finalUnit.name}'s Sand Stream kicked up a sandstorm!", BattleEventTone.ABILITY) }
                "snow-warning" -> { field = field.copy(weather = Weather.SNOW, weatherTurnsLeft = 5); log("${finalUnit.name}'s Snow Warning started a snowstorm!", BattleEventTone.ABILITY) }
                "electric-surge" -> { field = field.copy(terrain = Terrain.ELECTRIC, terrainTurnsLeft = 5); log("${finalUnit.name}'s Electric Surge electrified the field!", BattleEventTone.ABILITY) }
                "grassy-surge" -> { field = field.copy(terrain = Terrain.GRASSY, terrainTurnsLeft = 5); log("${finalUnit.name}'s Grassy Surge grew lush grass!", BattleEventTone.ABILITY) }
                "psychic-surge" -> { field = field.copy(terrain = Terrain.PSYCHIC, terrainTurnsLeft = 5); log("${finalUnit.name}'s Psychic Surge made the field eerie!", BattleEventTone.ABILITY) }
                "misty-surge" -> { field = field.copy(terrain = Terrain.MISTY, terrainTurnsLeft = 5); log("${finalUnit.name}'s Misty Surge shrouded the field!", BattleEventTone.ABILITY) }
            }
        } else if (finalUnit != null && finalUnit.isFainted) {
            log("${finalUnit.name} fainted from entry hazards!", BattleEventTone.KO)
        }

        val winner = when {
            sA.allFainted && sB.allFainted -> BattleSideId.SIDE_A
            sB.allFainted -> BattleSideId.SIDE_A
            sA.allFainted -> BattleSideId.SIDE_B
            else -> state.winner
        }
        if (winner != null && state.winner == null) {
            val winLabel = if (winner == BattleSideId.SIDE_A) sA.trainerLabel else sB.trainerLabel
            log("$winLabel wins the battle!", BattleEventTone.KO)
        }

        val remaining = if (winner != null) {
            emptyList()
        } else {
            val base = state.forcedSwitchSlots.filterNot { it == slotId }
            val switchSide = if (slotId.side == BattleSideId.SIDE_A) sA else sB
            if (finalUnit != null && finalUnit.isFainted && switchSide.healthyBenchForPosition(slotId.position, format).isNotEmpty()) {
                base + slotId
            } else base
        }
        return state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            winner = winner,
            forcedSwitchSlots = remaining,
            events = evs + state.events,
            nextEventId = evId
        )
    }

    fun applyForcedSwitch(state: BattleArenaState, sideId: BattleSideId, newIndex: Int): BattleArenaState {
        val slot = state.forcedSwitchSlots.firstOrNull { it.side == sideId }
            ?: if (sideId == BattleSideId.SIDE_A) BattleSlotId.A1 else BattleSlotId.B1
        return applyForcedSwitch(state, slot, newIndex)
    }

    /**
     * Triggers opening lead switch-in abilities (Intimidate, weather/terrain setters) on Turn 1,
     * ordered fastest-first so the slower setter's weather or terrain prevails (mainline rule).
     */
    fun applyOpeningLeads(state: BattleArenaState): BattleArenaState {
        var sA = state.sideA
        var sB = state.sideB
        var field = state.field
        var evId = state.nextEventId
        val evs = mutableListOf<BattleNarrativeEvent>()
        val format = state.format

        fun log(text: String, tone: BattleEventTone) {
            evs.add(0, BattleNarrativeEvent(evId++, field.turnNumber, text, tone))
        }
        fun getSide(id: BattleSideId) = if (id == BattleSideId.SIDE_A) sA else sB
        fun setSide(side: BattleSideState) { if (side.id == BattleSideId.SIDE_A) sA = side else sB = side }
        fun getUnit(slot: BattleSlotId) = getSide(slot.side).unitFor(slot.position)
        fun setUnit(slot: BattleSlotId, unit: BattleUnit) {
            val side = getSide(slot.side)
            if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(slot.position)
                val trainer = side.trainers.getOrNull(tIdx) ?: return
                val localPos = side.localSlotOffset(slot.position)
                val idx = trainer.activeIndexFor(localPos) ?: return
                if (idx !in trainer.roster.indices) return
                val list = trainer.roster.toMutableList()
                list[idx] = unit
                setSide(side.withUpdatedTrainer(tIdx, trainer.copy(roster = list)))
            } else {
                val idx = side.activeIndexFor(slot.position) ?: return
                if (idx !in side.roster.indices) return
                val list = side.roster.toMutableList()
                list[idx] = unit
                setSide(side.copy(roster = list))
            }
        }

        val order = state.activeSlots().mapNotNull { slot ->
            val u = getUnit(slot) ?: return@mapNotNull null
            if (u.isFainted) return@mapNotNull null
            slot to u.stats.spe
        }.sortedByDescending { it.second }.map { it.first }

        for (slot in order) {
            val u = getUnit(slot) ?: continue
            if (u.isFainted) continue
            when (BattleEffectsRegistry.normalizeAbility(u.ability)) {
                "intimidate" -> {
                    val foes = BattleSlotId.forSide(
                        if (slot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A,
                        format
                    )
                    foes.forEach { foeSlot ->
                        val foe = getUnit(foeSlot) ?: return@forEach
                        if (!foe.isFainted) {
                            if (BattleEffectsRegistry.hasInnerFocus(foe.ability)) {
                                log("${foe.name}'s Inner Focus blocked Intimidate!", BattleEventTone.ABILITY)
                            } else {
                                val (dropped, delta) = foe.withStageDelta(BattleStatKind.ATK, -1)
                                setUnit(foeSlot, dropped)
                                if (delta < 0) log("${u.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
                            }
                        }
                    }
                }
                "drought" -> { field = field.copy(weather = Weather.SUN, weatherTurnsLeft = 5); log("${u.name}'s Drought made the sunlight harsh!", BattleEventTone.ABILITY) }
                "drizzle" -> { field = field.copy(weather = Weather.RAIN, weatherTurnsLeft = 5); log("${u.name}'s Drizzle made it rain!", BattleEventTone.ABILITY) }
                "sand-stream" -> { field = field.copy(weather = Weather.SAND, weatherTurnsLeft = 5); log("${u.name}'s Sand Stream kicked up a sandstorm!", BattleEventTone.ABILITY) }
                "snow-warning" -> { field = field.copy(weather = Weather.SNOW, weatherTurnsLeft = 5); log("${u.name}'s Snow Warning started a snowstorm!", BattleEventTone.ABILITY) }
                "electric-surge" -> { field = field.copy(terrain = Terrain.ELECTRIC, terrainTurnsLeft = 5); log("${u.name}'s Electric Surge electrified the field!", BattleEventTone.ABILITY) }
                "grassy-surge" -> { field = field.copy(terrain = Terrain.GRASSY, terrainTurnsLeft = 5); log("${u.name}'s Grassy Surge grew lush grass!", BattleEventTone.ABILITY) }
                "psychic-surge" -> { field = field.copy(terrain = Terrain.PSYCHIC, terrainTurnsLeft = 5); log("${u.name}'s Psychic Surge made the field eerie!", BattleEventTone.ABILITY) }
                "misty-surge" -> { field = field.copy(terrain = Terrain.MISTY, terrainTurnsLeft = 5); log("${u.name}'s Misty Surge shrouded the field!", BattleEventTone.ABILITY) }
            }
        }
        return if (evs.isEmpty()) state else state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            events = evs + state.events,
            nextEventId = evId
        )
    }
}
