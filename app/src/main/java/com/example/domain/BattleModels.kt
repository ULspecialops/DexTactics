package com.example.domain

enum class BattleSideId { SIDE_A, SIDE_B }

enum class BattleFormat(
    val label: String,
    val activeSlots: Int,
    val sideATrainers: Int = 1,
    val sideBTrainers: Int = 1
) {
    SINGLES("1v1 Singles", 1, 1, 1),
    DOUBLES("2v2 Doubles", 2, 1, 1),
    TWO_VS_ONE("2v1 Team", 2, 2, 1),
    MULTI_2V2("2v2 Multi", 2, 2, 2);

    val isMultiOrDoubles: Boolean get() = activeSlots == 2
}

enum class BattleSlotId(val side: BattleSideId, val position: Int, val label: String) {
    A1(BattleSideId.SIDE_A, 0, "A1"),
    A2(BattleSideId.SIDE_A, 1, "A2"),
    B1(BattleSideId.SIDE_B, 0, "B1"),
    B2(BattleSideId.SIDE_B, 1, "B2");

    companion object {
        fun forSide(side: BattleSideId, format: BattleFormat): List<BattleSlotId> = when (side) {
            BattleSideId.SIDE_A -> if (format.activeSlots == 1) listOf(A1) else listOf(A1, A2)
            BattleSideId.SIDE_B -> if (format.activeSlots == 1) listOf(B1) else listOf(B1, B2)
        }
    }
}

data class SideHazards(
    val stealthRock: Boolean = false,
    val spikesLayers: Int = 0,
    val toxicSpikesLayers: Int = 0,
    val stickyWeb: Boolean = false
) {
    val hasAny: Boolean get() = stealthRock || spikesLayers > 0 || toxicSpikesLayers > 0 || stickyWeb
    fun summaryChips(): List<String> = buildList {
        if (stealthRock) add("SR")
        if (spikesLayers > 0) add("SPK×$spikesLayers")
        if (toxicSpikesLayers > 0) add("TSPK×$toxicSpikesLayers")
        if (stickyWeb) add("WEB")
    }
}

data class BattleMoveSlot(
    val apiName: String,
    val displayName: String,
    val type: PokeType,
    val category: MoveCategory,
    val power: Int?,
    val accuracy: Int?,
    val maxPp: Int,
    val currentPp: Int,
    val priority: Int = 0,
    val targetApiName: String = "selected-pokemon",
    // PokéAPI enrichment metadata
    val ailment: MajorStatus = MajorStatus.NONE,
    val ailmentChancePct: Int = 0,
    val inflictsConfusion: Boolean = false,
    val flinchChancePct: Int = 0,
    val statChanges: List<StatStageChange> = emptyList(),
    val drainPct: Int = 0,
    val healingPct: Int = 0,
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val critRate: Int = 0
) {
    val effectSpec: MoveEffectSpec get() = MoveEffectsCatalog.resolveSpec(this)
    val supportLevel: MoveSupportLevel get() = effectSpec.supportLevel
    val supportNote: String get() = effectSpec.supportNote

    val isSpreadMove: Boolean
        get() = effectSpec.isSpread ||
            targetApiName in setOf("all-opponents", "all-other-pokemon", "all-pokemon") ||
            BattleEffectsRegistry.isKnownSpreadMove(apiName)

    companion object {
        fun fromMoveDetail(detail: MoveDetail, overrideCurrentPp: Int? = null): BattleMoveSlot {
            val basePp = (detail.pp ?: 15).coerceAtLeast(1)
            return BattleMoveSlot(
                apiName = detail.apiName,
                displayName = detail.displayName,
                type = detail.type,
                category = detail.category,
                power = detail.power,
                accuracy = detail.accuracy,
                maxPp = basePp,
                currentPp = (overrideCurrentPp ?: basePp).coerceIn(0, basePp),
                priority = detail.priority,
                targetApiName = detail.targetApiName,
                ailment = detail.ailment,
                ailmentChancePct = detail.ailmentChancePct,
                inflictsConfusion = detail.inflictsConfusion,
                flinchChancePct = detail.flinchChancePct,
                statChanges = detail.statChanges,
                drainPct = detail.drainPct,
                healingPct = detail.healingPct,
                minHits = detail.minHits,
                maxHits = detail.maxHits,
                critRate = detail.critRate
            )
        }
    }
}

data class BattleUnit(
    val pokemonId: Int,
    val name: String,
    val types: List<PokeType>,
    val level: Int,
    val nature: Nature,
    val ability: String,
    val baseStats: StatsBlock,
    val ivs: StatsBlock,
    val evs: StatsBlock,
    val moves: List<BattleMoveSlot>,
    val currentHp: Int,
    val heldItem: HeldItem = HeldItem.NONE,
    val itemConsumed: Boolean = false,
    val teraType: PokeType? = null,
    val isTerastallized: Boolean = false,
    val status: MajorStatus = MajorStatus.NONE,
    val toxicCounter: Int = 1,
    val sleepTurnsLeft: Int = 0,
    val freezeTurns: Int = 0,
    val stageAtk: Int = 0,
    val stageDef: Int = 0,
    val stageSpa: Int = 0,
    val stageSpd: Int = 0,
    val stageSpe: Int = 0,
    val stageAcc: Int = 0,
    val stageEva: Int = 0,
    val lockedMoveIndex: Int? = null,
    val linkedTeamMemberId: Long? = null,
    val isProtected: Boolean = false,
    val protectKind: ProtectKind = ProtectKind.NONE,
    val consecutiveProtectCount: Int = 0,
    val flashFireBoosted: Boolean = false,
    // Phase 1 volatile states
    val flinched: Boolean = false,
    val hasActedThisTurn: Boolean = false,
    val substituteHp: Int = 0,
    val leechSeeded: Boolean = false,
    val tauntTurns: Int = 0,
    val encoreTurns: Int = 0,
    val encoredMoveIndex: Int? = null,
    val disableTurns: Int = 0,
    val disabledMoveIndex: Int? = null,
    val yawnPending: Int = 0, // 2 = drowsy now, 1 = falls asleep end of this turn
    val confusionTurns: Int = 0,
    val roostedThisTurn: Boolean = false,
    val chargingMoveIndex: Int? = null,
    val lastUsedMoveIndex: Int? = null,
    val turnsOnField: Int = 0,
    val helpingHandActive: Boolean = false,
    val gender: PokemonGender = PokemonGender.UNKNOWN,
    val isShiny: Boolean = false,
    val canEvolve: Boolean = true,
    val maxHpBonusPct: Int = 0,
    // Next-gen volatile states
    val destinyBondActive: Boolean = false,
    val perishCount: Int = 0 // 0 = inactive, 3..1 = turns left before fainting
) {
    val stats: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId)

    val maxHp: Int
        get() = if (maxHpBonusPct > 0) (stats.hp * (1.0 + maxHpBonusPct / 100.0)).toInt().coerceAtLeast(1)
        else stats.hp.coerceAtLeast(1)
    val isFainted: Boolean get() = currentHp <= 0
    val effectiveTypes: List<PokeType>
        get() {
            val base = if (isTerastallized && teraType != null) listOf(teraType) else types
            if (!roostedThisTurn) return base
            val withoutFlying = base.filterNot { it == PokeType.FLYING }
            return withoutFlying.ifEmpty { listOf(PokeType.NORMAL) }
        }
    val activeItem: HeldItem get() = if (itemConsumed) HeldItem.NONE else heldItem
    fun displayArtwork(shiny: Boolean = isShiny): String = artworkUrlFor(pokemonId, shiny)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, isShiny)

    val effectiveSpeed: Int
        get() = MainlineMechanics.calculateEffectiveSpeed(
            rawSpeed = stats.spe,
            stage = stageSpe,
            heldItem = activeItem,
            isParalyzed = status == MajorStatus.PARALYSIS,
            hasTailwind = false
        )

    fun stageFor(stat: BattleStatKind): Int = when (stat) {
        BattleStatKind.ATK -> stageAtk
        BattleStatKind.DEF -> stageDef
        BattleStatKind.SPA -> stageSpa
        BattleStatKind.SPD -> stageSpd
        BattleStatKind.SPE -> stageSpe
        BattleStatKind.ACC -> stageAcc
        BattleStatKind.EVA -> stageEva
    }

    fun positiveStageSum(): Int =
        listOf(stageAtk, stageDef, stageSpa, stageSpd, stageSpe, stageAcc, stageEva)
            .filter { it > 0 }
            .sum()

    fun withStageDelta(stat: BattleStatKind, delta: Int): Pair<BattleUnit, Int> {
        val current = stageFor(stat)
        val next = (current + delta).coerceIn(-6, 6)
        val applied = next - current
        val updated = when (stat) {
            BattleStatKind.ATK -> copy(stageAtk = next)
            BattleStatKind.DEF -> copy(stageDef = next)
            BattleStatKind.SPA -> copy(stageSpa = next)
            BattleStatKind.SPD -> copy(stageSpd = next)
            BattleStatKind.SPE -> copy(stageSpe = next)
            BattleStatKind.ACC -> copy(stageAcc = next)
            BattleStatKind.EVA -> copy(stageEva = next)
        }
        return updated to applied
    }

    /** Returns formatted stage badges like "+2 ATK", "-1 SPE" for the battle HUD. */
    fun statStageChips(): List<Pair<String, Boolean>> = buildList {
        BattleStatKind.entries.forEach { stat ->
            val v = stageFor(stat)
            if (v != 0) {
                val sign = if (v > 0) "+" else ""
                add("$sign$v ${stat.shortLabel}" to (v > 0))
            }
        }
    }

    /** Returns concise volatile status chips for the battle HUD. */
    fun volatileChips(): List<String> = buildList {
        if (isProtected) {
            add(
                when (protectKind) {
                    ProtectKind.SPIKY_SHIELD -> "SPIKY"
                    ProtectKind.KINGS_SHIELD -> "KING"
                    ProtectKind.BANEFUL_BUNKER -> "BUNKER"
                    else -> "PROT"
                }
            )
        }
        if (substituteHp > 0) add("SUB $substituteHp")
        if (leechSeeded) add("SEED")
        if (tauntTurns > 0) add("TAUNT $tauntTurns")
        if (encoreTurns > 0) add("ENC $encoreTurns")
        if (disableTurns > 0) add("DIS $disableTurns")
        if (yawnPending > 0) add("YAWN")
        if (confusionTurns > 0) add("CONF")
        if (roostedThisTurn) add("ROOST")
        if (helpingHandActive) add("HH 1.5×")
        if (chargingMoveIndex != null) add("CHRG")
        if (destinyBondActive) add("DBOND")
        if (perishCount > 0) add("PERISH $perishCount")
    }

    fun resetStagesAndLock(): BattleUnit = copy(
        stageAtk = 0, stageDef = 0, stageSpa = 0, stageSpd = 0, stageSpe = 0,
        stageAcc = 0, stageEva = 0,
        lockedMoveIndex = null, toxicCounter = 1, isProtected = false,
        protectKind = ProtectKind.NONE, consecutiveProtectCount = 0,
        flinched = false, hasActedThisTurn = false,
        substituteHp = 0, leechSeeded = false, tauntTurns = 0,
        encoreTurns = 0, encoredMoveIndex = null,
        disableTurns = 0, disabledMoveIndex = null,
        yawnPending = 0, confusionTurns = 0, roostedThisTurn = false,
        chargingMoveIndex = null, lastUsedMoveIndex = null,
        turnsOnField = 0, helpingHandActive = false,
        destinyBondActive = false, perishCount = 0
    )
}

data class BattleSideState(
    val id: BattleSideId,
    val trainerLabel: String,
    val roster: List<BattleUnit>,
    val activeIndex: Int = 0,
    val activeIndex2: Int? = null, // Used in 2v2 Doubles
    val tailwindTurns: Int = 0,
    val reflectTurns: Int = 0,
    val lightScreenTurns: Int = 0,
    val auroraVeilTurns: Int = 0,
    val hazards: SideHazards = SideHazards(),
    val hasUsedTera: Boolean = false,
    val wideGuardActive: Boolean = false,
    val quickGuardActive: Boolean = false,
    val futureSightTurns: Int = 0,
    val futureSightDamage: Int = 0,
    val trainers: List<BattleTrainerState> = emptyList()
) {
    val activeUnit: BattleUnit? get() = unitFor(0)
    val activeUnit2: BattleUnit? get() = unitFor(1)

    fun activeIndexFor(pos: Int): Int? =
        if (trainers.isNotEmpty()) trainerAt(pos).activeIndexFor(localSlotOffset(pos))
        else if (pos == 0) activeIndex else activeIndex2

    fun unitFor(pos: Int): BattleUnit? =
        if (trainers.isNotEmpty()) trainerAt(pos).unitFor(localSlotOffset(pos))
        else activeIndexFor(pos)?.let { roster.getOrNull(it) }

    fun trainerLabelFor(pos: Int): String =
        if (trainers.isNotEmpty()) trainerAt(pos).label else trainerLabel

    fun healthyBenchIndices(format: BattleFormat): List<Int> {
        val activeSet = buildSet {
            add(activeIndex)
            if (format.activeSlots == 2 && activeIndex2 != null) add(activeIndex2)
        }
        return roster.indices.filter { it !in activeSet && !roster[it].isFainted }
    }

    val healthyBenchIndices: List<Int>
        get() = healthyBenchIndices(if (activeIndex2 != null) BattleFormat.DOUBLES else BattleFormat.SINGLES)

    val allFainted: Boolean get() =
        if (trainers.isNotEmpty()) trainers.all { it.allFainted }
        else roster.isNotEmpty() && roster.all { it.isFainted }

    val faintedCount: Int get() =
        if (trainers.isNotEmpty()) trainers.sumOf { it.faintedCount }
        else roster.count { it.isFainted }
}

sealed interface BattleAction {
    data class UseMove(
        val moveIndex: Int,
        val terastallize: Boolean = false,
        val targetSlot: BattleSlotId? = null
    ) : BattleAction
    data class SwitchTo(val unitIndex: Int) : BattleAction
    data object Pass : BattleAction
}

data class BattleFieldState(
    val weather: Weather = Weather.NONE,
    val terrain: Terrain = Terrain.NONE,
    val trickRoomTurns: Int = 0,
    val turnNumber: Int = 1,
    val weatherTurnsLeft: Int = 0,
    val terrainTurnsLeft: Int = 0
)

enum class BattleEventTone { NEUTRAL, SIDE_A, SIDE_B, SUPER, RESIST, ITEM, STATUS, KO, TERA, ABILITY, HAZARD }

data class BattleNarrativeEvent(
    val id: Long,
    val turn: Int,
    val text: String,
    val tone: BattleEventTone = BattleEventTone.NEUTRAL
)

data class BattleAnimCue(
    val sequence: Long = 0L,
    val attackerSlot: BattleSlotId? = null,
    val hitSlots: List<BattleSlotId> = emptyList(),
    val teraSlots: List<BattleSlotId> = emptyList(),
    val bannerText: String? = null
)

data class BattleArenaState(
    val format: BattleFormat = BattleFormat.SINGLES,
    val sideA: BattleSideState = BattleSideState(BattleSideId.SIDE_A, "Blue Side", emptyList()),
    val sideB: BattleSideState = BattleSideState(BattleSideId.SIDE_B, "Red Side", emptyList()),
    val field: BattleFieldState = BattleFieldState(),
    val isBattleActive: Boolean = false,
    val pendingActions: Map<BattleSlotId, BattleAction> = emptyMap(),
    val selectingSlot: BattleSlotId = BattleSlotId.A1,
    val forcedSwitchSlots: List<BattleSlotId> = emptyList(),
    val winner: BattleSideId? = null,
    val events: List<BattleNarrativeEvent> = emptyList(),
    val nextEventId: Long = 1L,
    val showDamagePreview: Boolean = true,
    val animCue: BattleAnimCue = BattleAnimCue(),
    val canUndo: Boolean = false,
    val rng: BattleRngState = BattleRngState(),
    val twoVsOneBalance: TwoVsOneBalanceConfig = TwoVsOneBalanceConfig.DEFAULT,
    val gm: GameMasterState = GameMasterState(),
    val ruleset: BattleRulesetConfig = BattleRulesetConfig.DEFAULT,
    val aiDifficulty: AiDifficulty = AiDifficulty.OFF,
    val passAndPlay: Boolean = false,
    val animationSpeed: Float = 1.0f
) {
    // Convenience properties for Singles backwards compatibility
    val pendingActionA: BattleAction? get() = pendingActions[BattleSlotId.A1]
    val pendingActionB: BattleAction? get() = pendingActions[BattleSlotId.B1]
    val mustSwitchA: Boolean get() = BattleSlotId.A1 in forcedSwitchSlots || BattleSlotId.A2 in forcedSwitchSlots
    val mustSwitchB: Boolean get() = BattleSlotId.B1 in forcedSwitchSlots || BattleSlotId.B2 in forcedSwitchSlots
    val selectingSide: BattleSideId get() = selectingSlot.side

    fun unitAt(slot: BattleSlotId): BattleUnit? {
        val side = if (slot.side == BattleSideId.SIDE_A) sideA else sideB
        return side.unitFor(slot.position)
    }

    fun sideOf(slot: BattleSlotId): BattleSideState =
        if (slot.side == BattleSideId.SIDE_A) sideA else sideB

    fun activeSlots(): List<BattleSlotId> =
        BattleSlotId.forSide(BattleSideId.SIDE_A, format) + BattleSlotId.forSide(BattleSideId.SIDE_B, format)

    fun allLivingSlotsReady(): Boolean {
        val needed = activeSlots().filter {
            unitAt(it)?.isFainted == false &&
                (aiDifficulty == AiDifficulty.OFF || it.side == BattleSideId.SIDE_A)
        }
        return needed.all { pendingActions.containsKey(it) }
    }
}
