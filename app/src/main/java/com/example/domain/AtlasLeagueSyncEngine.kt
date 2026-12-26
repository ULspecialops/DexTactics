package com.example.domain

/**
 * Pure Kotlin helper for:
 * 1) Deterministic two-way matching between Atlas gym/league pins and Tools League bracket nodes.
 * 2) Wild catch placement decision (active team first when < 6 members, otherwise Living Dex Box).
 */
data class AtlasLeagueMatch(
    val nodeId: String,
    val pinId: String,
    val worldId: String,
    val regionId: String,
    val matchReason: String
)

enum class CatchDestination { ACTIVE_TEAM, PC_BOX }

data class WildCatchOutcome(
    val ball: PokeBallType,
    val speciesId: Int,
    val speciesName: String,
    val level: Int,
    val isShiny: Boolean,
    val oddsPct: Double,
    val shakes: Int,
    val criticalCapture: Boolean,
    val caught: Boolean,
    val destination: CatchDestination? = null,
    val teamName: String? = null,
    val message: String
)

object AtlasLeagueSyncEngine {

    private val CLEARED_MARKER_REGEX = Regex("""\s*\[CLEARED]\s*""", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    private val GENERIC_TITLES = setOf("gym", "league", "champion", "elite", "elite four", "badge")

    /**
     * Finds the matching Tools League node for an Atlas Gym/League pin without requiring schema changes.
     * Matches by:
     *  1) Normalized title / leader match (preferring same regionKey),
     *  2) Exact specialty type + tier (preferring same regionKey, then closest levelCap),
     *  3) Same-tier ordinal fallback within the world's gym/league pin list.
     */
    fun findMatchingNodeForPin(
        pin: TtrpgPin,
        worldPins: List<TtrpgPin>,
        nodes: List<GymLeagueNodeModel>
    ): GymLeagueNodeModel? {
        if (nodes.isEmpty()) return null
        if (pin.category != TtrpgPinCategory.GYM && pin.category != TtrpgPinCategory.LEAGUE) return null

        val sortedNodes = nodes.sortedBy { it.orderIndex }
        val pinTitleNorm = normalize(pin.title)
        val levelComparator = compareBy<GymLeagueNodeModel>(
            { if (it.regionKey == pin.regionId) 0 else 1 },
            { kotlin.math.abs(it.levelCap - pin.recommendedLevel) },
            { it.orderIndex }
        )

        // 1. Exact / gym-suffix-normalized title match (preferring matching regionKey)
        sortedNodes
            .filter { titlesMatch(pinTitleNorm, normalize(it.title), normalize(it.leaderName)) }
            .minWithOrNull(levelComparator)
            ?.let { return it }

        // 2. Specialty type + tier match (preferring matching regionKey + closest levelCap)
        val pinTier = if (pin.category == TtrpgPinCategory.LEAGUE) LeagueTier.CHAMPION else LeagueTier.GYM
        if (pin.category == TtrpgPinCategory.LEAGUE) {
            sortedNodes
                .filter { it.tier == LeagueTier.CHAMPION }
                .minWithOrNull(levelComparator)
                ?.let { return it }
        }
        val spec = pin.specialtyType
        if (spec != null) {
            sortedNodes
                .filter { it.tier == pinTier && it.specialtyType == spec }
                .minWithOrNull(levelComparator)
                ?.let { return it }
        }

        // 3. Deterministic ordinal slot fallback across all gyms in this world
        val sameTierPins = worldPins
            .filter { it.category == pin.category }
            .sortedWith(compareBy({ it.recommendedLevel }, { it.id }))
        val pinIdx = sameTierPins.indexOfFirst { it.id == pin.id }
        val sameTierNodes = sortedNodes.filter { it.tier == pinTier }
        if (pinIdx >= 0 && pinIdx < sameTierNodes.size) {
            return sameTierNodes[pinIdx]
        }
        return null
    }

    /**
     * Finds the matching Atlas Gym/League pin for a Tools League node (reverse sync direction).
     * Optional [nodes] lets reverse ordinal fallback index strictly among [LeagueTier.GYM] nodes.
     */
    fun findMatchingPinForNode(
        node: GymLeagueNodeModel,
        worldPins: List<TtrpgPin>,
        nodes: List<GymLeagueNodeModel> = emptyList()
    ): TtrpgPin? {
        val candidates = worldPins.filter {
            it.category == TtrpgPinCategory.GYM || it.category == TtrpgPinCategory.LEAGUE
        }
        if (candidates.isEmpty()) return null

        val pinComparator = compareBy<TtrpgPin>(
            { if (it.regionId == node.regionKey) 0 else 1 },
            { kotlin.math.abs(it.recommendedLevel - node.levelCap) },
            { it.id }
        )

        val nodeTitleNorm = normalize(node.title)
        val leaderNorm = normalize(node.leaderName)
        candidates
            .filter { titlesMatch(normalize(it.title), nodeTitleNorm, leaderNorm) }
            .minWithOrNull(pinComparator)
            ?.let { return it }

        if (node.tier == LeagueTier.CHAMPION) {
            candidates
                .filter { it.category == TtrpgPinCategory.LEAGUE }
                .minWithOrNull(pinComparator)
                ?.let { return it }
        }
        if (node.tier == LeagueTier.GYM) {
            candidates
                .filter { it.category == TtrpgPinCategory.GYM && it.specialtyType == node.specialtyType }
                .minWithOrNull(pinComparator)
                ?.let { return it }
            val gyms = candidates
                .filter { it.category == TtrpgPinCategory.GYM }
                .sortedWith(compareBy({ it.recommendedLevel }, { it.id }))
            val gymNodes = if (nodes.isNotEmpty()) {
                nodes.filter { it.tier == LeagueTier.GYM }.sortedBy { it.orderIndex }
            } else {
                emptyList()
            }
            val gymIdx = if (gymNodes.isNotEmpty()) {
                gymNodes.indexOfFirst { it.id == node.id }
            } else {
                node.orderIndex
            }
            if (gymIdx in gyms.indices) return gyms[gymIdx]
        }
        return null
    }

    /** Finds a matching CampaignBadgeSlot index for a cleared League node (0..7). */
    fun matchingBadgeIndex(node: GymLeagueNodeModel): Int? =
        if (node.tier == LeagueTier.GYM && node.orderIndex in 0..7) node.orderIndex else null

    /**
     * Builds a clean catch destination decision: active team (< 6 members) first,
     * otherwise Living Dex PC Box overflow so a caught Pokémon is never lost.
     */
    fun chooseCatchDestination(activeTeam: TeamWithMembers?): CatchDestination {
        return if (activeTeam != null && activeTeam.members.size < 6) {
            CatchDestination.ACTIVE_TEAM
        } else {
            CatchDestination.PC_BOX
        }
    }

    const val CLEARED_MARKER = "[CLEARED]"

    fun isPinCleared(note: String): Boolean =
        note.contains(CLEARED_MARKER, ignoreCase = true)

    fun withClearedMarker(note: String, cleared: Boolean): String {
        val stripped = note
            .replace(CLEARED_MARKER_REGEX, " ")
            .trim()
        return if (cleared) {
            if (stripped.isEmpty()) CLEARED_MARKER else "$stripped $CLEARED_MARKER"
        } else {
            stripped
        }
    }

    private fun titlesMatch(pinTitleNorm: String, nodeTitleNorm: String, leaderNorm: String): Boolean {
        if (pinTitleNorm.isEmpty()) return false
        if (pinTitleNorm == nodeTitleNorm) return true
        if (leaderNorm.isNotEmpty() && pinTitleNorm == leaderNorm) return true
        val pinCore = stripGymSuffix(pinTitleNorm)
        val nodeCore = stripGymSuffix(nodeTitleNorm)
        if (pinCore.isNotEmpty() && pinCore == nodeCore && pinCore !in GENERIC_TITLES) return true
        return false
    }

    private fun stripGymSuffix(norm: String): String =
        norm.removeSuffix(" gym").removeSuffix(" city").trim()

    private fun normalize(raw: String): String =
        raw.lowercase().replace(NON_ALNUM_REGEX, " ").trim()
}
