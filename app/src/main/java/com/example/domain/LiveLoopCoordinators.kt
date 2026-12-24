package com.example.domain

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One-shot navigation request emitted by the Dex Locator when jumping to a specific habitat tile.
 */
data class PendingHabitatFocus(
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val method: EncounterMethod,
    val window: DayWindow,
    val serial: Long
)

/**
 * Badge metadata attached to an active Gym Leader battle launched from an Atlas dossier.
 */
data class PendingGymBadge(
    val badgeId: String,
    val title: String,
    val type: PokeType,
    val leaderName: String,
    val regionName: String
)

/**
 * Origin metadata attached to an active battle launched from Atlas (wild tile, town Gym, or dungeon boss).
 */
data class PendingEncounterContext(
    val regionId: String,
    val regionName: String,
    val routeLabel: String,
    val speciesId: Int = 0,
    val speciesName: String = "",
    val wildLevel: Int = 0,
    val isWildEncounter: Boolean = false,
    val isGymChallenge: Boolean = false,
    val isDungeonBoss: Boolean = false,
    val leaderTitle: String = "",
    val prizeDollars: Int = 0
)

/**
 * Resolved outcome computed once when a battle finishes.
 */
data class RecordedBattleOutcome(
    val won: Boolean,
    val opponentKos: Int,
    val unlockedBadge: PendingGymBadge?,
    val encounterContext: PendingEncounterContext? = null,
    val awardedDollars: Int = 0
)

/**
 * Pure immutable snapshot of the offline session wallet & Poké Mart bag counts.
 */
data class SessionWalletSnapshot(
    val pokeDollars: Int = DEFAULT_STARTING_DOLLARS,
    val bagCounts: Map<String, Int> = emptyMap(),
    val sessionStripExpanded: Boolean = true,
    val gmInfiniteMoney: Boolean = false
) {
    fun countOf(itemId: String): Int = bagCounts[itemId] ?: 0
    val totalBagItems: Int get() = bagCounts.values.sum()
    val formattedBalance: String get() = if (gmInfiniteMoney) "∞" else "$$pokeDollars"
    fun canAfford(price: Int): Boolean = gmInfiniteMoney || (price >= 0 && pokeDollars >= price)

    companion object {
        const val DEFAULT_STARTING_DOLLARS = 3000
        const val MAX_DOLLARS = 999_999
        const val MAX_ITEM_STACK = 99

        fun itemKey(name: String): String = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")

        fun earn(current: SessionWalletSnapshot, amount: Int): SessionWalletSnapshot {
            if (amount <= 0) return current
            val next = (current.pokeDollars.toLong() + amount).coerceIn(0L, MAX_DOLLARS.toLong()).toInt()
            return current.copy(pokeDollars = next)
        }

        fun setDollars(current: SessionWalletSnapshot, amount: Int): SessionWalletSnapshot {
            val next = amount.coerceIn(0, MAX_DOLLARS)
            return current.copy(pokeDollars = next)
        }

        fun setGmInfiniteMoney(current: SessionWalletSnapshot, enabled: Boolean): SessionWalletSnapshot =
            current.copy(gmInfiniteMoney = enabled)

        fun spendAndAddItem(
            current: SessionWalletSnapshot,
            itemName: String,
            price: Int
        ): SessionWalletSnapshot? {
            if (price < 0 || (!current.gmInfiniteMoney && current.pokeDollars < price)) return null
            val key = itemKey(itemName)
            val prevQty = current.bagCounts[key] ?: 0
            val nextQty = (prevQty + 1).coerceAtMost(MAX_ITEM_STACK)
            val nextDollars = if (current.gmInfiniteMoney) current.pokeDollars else (current.pokeDollars - price).coerceAtLeast(0)
            return current.copy(
                pokeDollars = nextDollars,
                bagCounts = current.bagCounts + (key to nextQty)
            )
        }

        fun consumeItem(current: SessionWalletSnapshot, itemName: String): SessionWalletSnapshot? {
            val key = itemKey(itemName)
            val prevQty = current.bagCounts[key] ?: 0
            if (prevQty <= 0) return null
            val nextMap = if (prevQty == 1) current.bagCounts - key else current.bagCounts + (key to (prevQty - 1))
            return current.copy(bagCounts = nextMap)
        }
    }
}

/**
 * Pure Kotlin once-per-match guard ensuring W/L stats, KO deltas, Gym badge unlocks,
 * prize Poké Dollars, and Atlas encounter/Chronicle context commit at most once per completed battle.
 */
class MatchOutcomeTracker {
    private var currentMatchSerial: Long = 0L
    private var lastCommittedSerial: Long = -1L
    var activeGymBadge: PendingGymBadge? = null
        private set
    var activeEncounter: PendingEncounterContext? = null
        private set

    fun armGymBadge(badge: PendingGymBadge?) {
        activeGymBadge = badge
    }

    fun armEncounterContext(ctx: PendingEncounterContext?) {
        activeEncounter = ctx
    }

    fun clearGymBadge() {
        activeGymBadge = null
    }

    fun clearEncounterContext() {
        activeEncounter = null
    }

    fun clearAll() {
        activeGymBadge = null
        activeEncounter = null
    }

    fun onMatchStarted() {
        currentMatchSerial++
    }

    fun recordIfFirstCompletion(
        winner: BattleSideId?,
        opponentRoster: List<BattleUnit>
    ): RecordedBattleOutcome? {
        if (winner == null || lastCommittedSerial == currentMatchSerial) return null
        lastCommittedSerial = currentMatchSerial
        val won = (winner == BattleSideId.SIDE_A)
        val kos = opponentRoster.count { it.currentHp <= 0 }
        val unlocked = if (won) activeGymBadge else null
        val ctx = activeEncounter
        val prize = if (won) {
            when {
                ctx != null && ctx.prizeDollars > 0 -> ctx.prizeDollars
                ctx != null && ctx.isDungeonBoss -> 1800
                ctx != null && ctx.isGymChallenge -> 1200
                ctx != null && ctx.isWildEncounter -> (ctx.wildLevel.coerceAtLeast(1) * 20)
                else -> (kos.coerceAtLeast(1) * 150)
            }
        } else 0
        if (unlocked != null) {
            activeGymBadge = null
        }
        return RecordedBattleOutcome(
            won = won,
            opponentKos = kos,
            unlockedBadge = unlocked,
            encounterContext = ctx,
            awardedDollars = prize
        )
    }
}

/**
 * Pure Kotlin deduplicating tracker for witnessed seasonal migration routes.
 */
class MigrationSightingTracker {
    private val seenIds = HashSet<String>()

    /** Returns true only the first time [arcId] is inspected in this session. */
    fun markSeen(arcId: String): Boolean {
        if (arcId.isBlank()) return false
        return seenIds.add(arcId)
    }

    fun count(): Int = seenIds.size
}

/**
 * Result of a screen-space hit-test against visible migration arcs and endemic stamp pins.
 */
sealed interface GlobeOverlayHit {
    data class MigrationHit(val arc: MigrationArc) : GlobeOverlayHit
    data class EndemicHit(val pin: EndemicStampPin) : GlobeOverlayHit
}

/**
 * Pure Kotlin screen-space proximity hit-tester for the 3D pixel globe migration overlay.
 */
object GlobeOverlayHitTester {

    fun findHit(
        tapX: Float,
        tapY: Float,
        snapshot: MigrationRouteSnapshot?,
        yawRad: Float,
        pitchRad: Float,
        radiusPx: Float,
        centerX: Float,
        centerY: Float,
        arcPhase: Float,
        reducedMotion: Boolean,
        hitRadiusPx: Float = 36f
    ): GlobeOverlayHit? {
        if (snapshot == null) return null
        val maxDistSq = hitRadiusPx * hitRadiusPx
        var bestDistSq = maxDistSq
        var bestHit: GlobeOverlayHit? = null

        // Check square endemic stamp pins first (offset matches PlanetGlobeOverview rendering)
        for (pin in snapshot.endemicPins) {
            val proj = PlanetAtlasEngine.projectPoint(
                pin.coord.latDeg, pin.coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY
            )
            if (!proj.visible) continue
            val sx = proj.x + 11f
            val sy = proj.y - 2f
            val dx = tapX - sx
            val dy = tapY - sy
            val dSq = dx * dx + dy * dy
            if (dSq <= bestDistSq) {
                bestDistSq = dSq
                bestHit = GlobeOverlayHit.EndemicHit(pin)
            }
        }

        // Check migration arc pulse head and every other waypoint along visible arches
        for (arc in snapshot.arcs) {
            val pts = arc.waypoints
            if (pts.isEmpty()) continue
            val pulseIdx = if (reducedMotion) pts.size / 2 else ((arcPhase * pts.size).toInt()) % pts.size
            val denom = (pts.size - 1).coerceAtLeast(1)
            for (idx in pts.indices) {
                if (idx != pulseIdx && (idx and 1) != 0) continue
                val coord = pts[idx]
                val alt = 1.0f + sin((idx.toFloat() / denom) * PI.toFloat()) * 0.10f
                val proj = PlanetAtlasEngine.projectPoint(
                    coord.latDeg, coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY, altitudeScale = alt
                )
                if (!proj.visible) continue
                val dx = tapX - proj.x
                val dy = tapY - proj.y
                val dSq = dx * dx + dy * dy
                // Slight priority bonus for the live pulse head marker
                val weighted = if (idx == pulseIdx) dSq * 0.8f else dSq
                if (dSq <= maxDistSq && weighted <= bestDistSq) {
                    bestDistSq = weighted
                    bestHit = GlobeOverlayHit.MigrationHit(arc)
                }
            }
        }
        return bestHit
    }

    fun distance(x0: Float, y0: Float, x1: Float, y1: Float): Float {
        val dx = x1 - x0
        val dy = y1 - y0
        return sqrt(dx * dx + dy * dy)
    }
}
