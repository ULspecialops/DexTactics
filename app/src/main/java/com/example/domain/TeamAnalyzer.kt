package com.example.domain

/**
 * Pure Kotlin competitive Team Analyzer for DexTactics Team Builder Pro.
 * Evaluates defensive weaknesses, offensive coverage, speed tiers, roles,
 * hazard control, missing answers, legality clauses, benchmarks, and reasoned suggestions.
 */
data class TeamSuggestion(
    val title: String,
    val reason: String,
    val isMoveSuggestion: Boolean = false
)

data class SpeedTierRow(
    val memberId: Long,
    val name: String,
    val speedStat: Int,
    val scarfSpeed: Int
)

data class TeamLegalityWarning(
    val clause: String,
    val message: String,
    val isSevere: Boolean = true
)

data class TeamAnalysisReport(
    val defense: TeamTypeCoverage,
    val offensiveSuperEffectiveCounts: Map<PokeType, Int>,
    val speedOrder: List<SpeedTierRow>,
    val memberRoles: Map<Long, List<String>>,
    val hazardSetters: List<String>,
    val hazardRemovers: List<String>,
    val missingAnswers: List<String>,
    val suggestions: List<TeamSuggestion>,
    val legalityWarnings: List<TeamLegalityWarning>
)

data class BenchmarkResult(
    val summary: String,
    val passes: Boolean
)

enum class TeamRulesetClause(val label: String) {
    VGC_OPEN("VGC / Item+Species"),
    SMOGON_OU("OU / Species Clause"),
    CASUAL("Casual / No Limits")
}

object TeamAnalyzer {

    private val hazardSettingMoves = setOf("stealth-rock", "spikes", "toxic-spikes", "sticky-web", "ceaseless-edge", "stone-axe")
    private val hazardRemovalMoves = setOf("rapid-spin", "defog", "court-change", "tidy-up", "mortal-spin")
    private val pivotMoves = setOf("u-turn", "volt-switch", "flip-turn", "parting-shot", "teleport", "baton-pass", "chilly-reception")
    private val priorityMoves = setOf("fake-out", "extreme-speed", "mach-punch", "bullet-punch", "aqua-jet", "ice-shard", "sucker-punch", "shadow-sneak", "grassy-glide", "thunderclap", "protect", "detect")
    private val supportMoves = setOf("tailwind", "trick-room", "reflect", "light-screen", "aurora-veil", "follow-me", "rage-powder", "helping-hand", "will-o-wisp", "thunder-wave", "taunt", "encore", "yawn", "roost", "recover")

    private val archetypeTeammates = mapOf(
        PokeType.GROUND to ("Corviknight or Rillaboom" to "Immunity/resistance to Ground with pivot or hazard control."),
        PokeType.FIRE to ("Water-type pivot (e.g. Dondozo / Pelipper)" to "Checks Fire STAB and adds weather/defensive synergy."),
        PokeType.WATER to ("Grass or Dragon wall (e.g. Rillaboom / Ferrothorn)" to "Absorbs Water attacks and pressures opposing Waters."),
        PokeType.ICE to ("Steel or Fire tank (e.g. Heatran / Kingambit)" to "Switches into Ice attacks and threatens super-effective KO."),
        PokeType.FAIRY to ("Steel or Poison type (e.g. Gholdengo / Amoonguss)" to "Resists Fairy STAB and provides immunity to status/hazards."),
        PokeType.GHOST to ("Dark or Normal type (e.g. Kingambit / Ting-Lu)" to "Stops Ghost spam and secures late-game checks."),
        PokeType.ROCK to ("Steel or Ground type (e.g. Great Tusk / Garchomp)" to "Resists Rock and provides Stealth Rock / Rapid Spin."),
        PokeType.FIGHTING to ("Ghost or Fairy type (e.g. Flutter Mane / Dragapult)" to "Immunity/resist to Fighting attacks."),
        PokeType.ELECTRIC to ("Ground type (e.g. Landorus-T / Ting-Lu)" to "Blocks Volt Switch momentum with Electric immunity.")
    )

    fun analyze(
        team: TeamWithMembers,
        clause: TeamRulesetClause = TeamRulesetClause.VGC_OPEN,
        moveDetailsByApi: Map<String, MoveDetail> = emptyMap()
    ): TeamAnalysisReport {
        val members = team.members
        val defense = MainlineMechanics.analyzeTeamDefense(members)

        val lowerMoves = moveDetailsByApi.entries.associate { (k, v) -> k.lowercase() to v }
        val offCounts = PokeType.entries.associateWith { defType ->
            members.count { m ->
                val moveTypes = m.moveApiNames.mapNotNull { api ->
                    lowerMoves[api.lowercase()]?.let { if (it.category != MoveCategory.STATUS) it.type else null }
                }.ifEmpty { m.types }
                moveTypes.any { atkType -> MainlineMechanics.effectiveness(atkType, listOf(defType)) > 1.0 }
            }
        }

        val speedOrder = members.map { m ->
            val spd = m.calculatedStats.spe
            SpeedTierRow(
                memberId = m.id,
                name = m.displayLabel,
                speedStat = spd,
                scarfSpeed = (spd * 1.5).toInt()
            )
        }.sortedByDescending { it.speedStat }

        val memberRoles = mutableMapOf<Long, List<String>>()
        val setters = mutableListOf<String>()
        val removers = mutableListOf<String>()

        for (m in members) {
            val roles = mutableListOf<String>()
            val s = m.calculatedStats
            val mvSet = m.moveApiNames.map { it.lowercase() }.toSet()
            if ((s.atk >= 120 || s.spa >= 120) && s.spe >= 100) roles.add("Sweeper")
            else if (s.hp >= 100 && (s.def >= 100 || s.spd >= 100)) roles.add("Wall")
            if (mvSet.any { it in hazardSettingMoves }) {
                roles.add("Hazard Setter")
                setters.add(m.displayLabel)
            }
            if (mvSet.any { it in hazardRemovalMoves }) {
                roles.add("Hazard Control")
                removers.add(m.displayLabel)
            }
            if (mvSet.any { it in pivotMoves }) roles.add("Pivot")
            if (mvSet.any { it in supportMoves }) roles.add("Support")
            if (mvSet.any { it in priorityMoves }) roles.add("Priority")
            if (roles.isEmpty()) roles.add(if (s.atk >= s.spa) "Physical Breaker" else "Special Breaker")
            memberRoles[m.id] = roles
        }

        val missing = mutableListOf<String>()
        val suggestions = mutableListOf<TeamSuggestion>()

        if (members.isNotEmpty()) {
            val unresistedWeakTypes = PokeType.entries.filter { t ->
                val wk = defense.weakCounts[t] ?: 0
                val res = (defense.resistCounts[t] ?: 0) + (defense.immuneCounts[t] ?: 0)
                wk >= 2 && res == 0
            }
            unresistedWeakTypes.forEach { t ->
                missing.add("No resist/immunity to ${t.displayName} (${defense.weakCounts[t]} weak)")
                archetypeTeammates[t]?.let { (pick, why) ->
                    suggestions.add(TeamSuggestion("Add $pick", "$why Fixes ${t.displayName} weakness."))
                }
            }

            if (removers.isEmpty()) {
                missing.add("No hazard removal (Rapid Spin / Defog / Court Change)")
                suggestions.add(TeamSuggestion("Slot Rapid Spin or Defog", "Prevents Stealth Rock and Spikes chip from wearing down switches.", isMoveSuggestion = true))
            }
            if (setters.isEmpty()) {
                missing.add("No entry hazard setter (Stealth Rock / Spikes)")
                suggestions.add(TeamSuggestion("Add Stealth Rock", "Guarantees passive chip on every switch-in and breaks Focus Sash.", isMoveSuggestion = true))
            }
            if (speedOrder.isNotEmpty() && speedOrder.first().speedStat < 110) {
                missing.add("Low top speed (${speedOrder.first().speedStat} at Lv ${members.first().level})")
                suggestions.add(TeamSuggestion("Add Tailwind / Trick Room / Choice Scarf", "Helps overcome faster offensive threats cleanly.", isMoveSuggestion = true))
            }
            val zeroCov = PokeType.entries.filter { (offCounts[it] ?: 0) == 0 }
            if (zeroCov.isNotEmpty()) {
                val sample = zeroCov.take(3).joinToString(", ") { it.displayName }
                missing.add("No SE coverage vs: $sample")
                suggestions.add(TeamSuggestion("Add coverage move vs ${zeroCov.first().displayName}", "Currently 0 members hit ${zeroCov.first().displayName} super-effectively.", isMoveSuggestion = true))
            }
        }

        val warnings = mutableListOf<TeamLegalityWarning>()
        if (clause != TeamRulesetClause.CASUAL) {
            val dupSpecies = members.groupBy { it.pokemonId }.filter { it.value.size > 1 }
            dupSpecies.forEach { (_, list) ->
                warnings.add(TeamLegalityWarning("Species Clause", "Duplicate species: ${list.first().speciesName} (×${list.size})"))
            }
        }
        if (clause == TeamRulesetClause.VGC_OPEN) {
            val dupItems = members.filter { it.heldItemEnum != HeldItem.NONE }.groupBy { it.heldItemEnum }.filter { it.value.size > 1 }
            dupItems.forEach { (item, list) ->
                warnings.add(TeamLegalityWarning("Item Clause", "Duplicate item: ${item.displayName} (×${list.size})"))
            }
        }
        members.forEach { m ->
            if (m.evs.total > 510) {
                warnings.add(TeamLegalityWarning("EV Limit", "${m.displayLabel} exceeds 510 total EVs (${m.evs.total})."))
            }
            val dupMoves = m.moveApiNames.filter { it.isNotBlank() }.groupBy { it.lowercase() }.filter { it.value.size > 1 }
            if (dupMoves.isNotEmpty()) {
                warnings.add(TeamLegalityWarning("Move Clause", "${m.displayLabel} has duplicate moves: ${dupMoves.keys.joinToString()}"))
            }
        }

        return TeamAnalysisReport(
            defense = defense,
            offensiveSuperEffectiveCounts = offCounts,
            speedOrder = speedOrder,
            memberRoles = memberRoles,
            hazardSetters = setters,
            hazardRemovers = removers,
            missingAnswers = missing,
            suggestions = suggestions.distinctBy { it.title }.take(6),
            legalityWarnings = warnings
        )
    }

    /** Evaluates whether `defender` survives a standard attack from `attackerSpeed`/`power`/`atkStat`. */
    fun evaluateSurvivalBenchmark(
        defenderHp: Int,
        defenderDef: Int,
        defenderTypes: List<PokeType>,
        attackerLevel: Int = 50,
        attackerStat: Int,
        movePower: Int,
        moveType: PokeType,
        attackerStab: Boolean = true,
        moveCategory: MoveCategory = MoveCategory.PHYSICAL,
        label: String
    ): BenchmarkResult {
        val atkBlock = if (moveCategory == MoveCategory.PHYSICAL) StatsBlock(100, attackerStat, 100, 100, 100, 100)
        else StatsBlock(100, 100, 100, attackerStat, 100, 100)
        val defBlock = if (moveCategory == MoveCategory.PHYSICAL) StatsBlock(defenderHp, 100, defenderDef, 100, 100, 100)
        else StatsBlock(defenderHp, 100, 100, 100, defenderDef, 100)
        val res = MainlineMechanics.calculateDamage(
            attackerLevel = attackerLevel,
            attackerStats = atkBlock,
            attackerTypes = if (attackerStab) listOf(moveType) else listOf(PokeType.NORMAL),
            defenderStats = defBlock,
            defenderTypes = defenderTypes,
            moveType = moveType,
            moveCategory = moveCategory,
            movePower = movePower
        )
        val survives = res.maxDamage < defenderHp
        val maxPct = res.maxPercent
        return BenchmarkResult(
            summary = if (survives) "Survives $label (max ${"%.1f".format(maxPct)}%)" else "OHKO'd by $label (max ${"%.1f".format(maxPct)}%)",
            passes = survives
        )
    }

    fun evaluateOutspeedBenchmark(mySpeed: Int, targetSpeed: Int, targetName: String): BenchmarkResult {
        return when {
            mySpeed > targetSpeed -> BenchmarkResult("Outspeeds $targetName ($mySpeed > $targetSpeed)", passes = true)
            mySpeed == targetSpeed -> BenchmarkResult("Speed-ties $targetName ($mySpeed = $targetSpeed)", passes = true)
            else -> BenchmarkResult("Slower than $targetName ($mySpeed < $targetSpeed)", passes = false)
        }
    }
}
