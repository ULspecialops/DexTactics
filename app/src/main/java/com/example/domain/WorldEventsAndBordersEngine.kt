package com.example.domain

import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure Kotlin (zero Android imports) Living World Events, Festivals, Shifting Herds &
 * Zero-Allocation Voronoi Faction Control Border Engine.
 */
enum class WorldEventKind(
    val label: String,
    val badgeCode: String,
    val colorArgb: Long,
    val effectSummary: String
) {
    FESTIVAL("Seasonal Festival", "FST", 0xFFF59E0B, "25% Mart discount · Bonus town quest"),
    STORM_SURGE("Storm Surge", "STM", 0xFF38BDF8, "Electric/Water spawns ×2 · Rare storm sightings"),
    COMET_SHOWER("Starfall Night", "STR", 0xFFA78BFA, "Psychic/Fairy peak · Boosted shiny spark"),
    RARE_SWARM("Rare Herd Swarm", "SWM", 0xFF10B981, "Migrating herd active along route corridor"),
    FACTION_MARCH("Border Patrol", "FCT", 0xFFEF4444, "Shifting faction borders · Bonus bounty pay")
}

data class ActiveWorldEvent(
    val id: String,
    val kind: WorldEventKind,
    val title: String,
    val summary: String,
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val remainingHours: Int
)

data class FactionAnchor(
    val factionId: String,
    val name: String,
    val colorArgb: Long,
    val centerX: Float,
    val centerY: Float
)

data class FactionBorderMap(
    val anchors: List<FactionAnchor>,
    /** Pre-packed tile-coordinate frontline segments [x0, y0, x1, y1, ...] for zero-alloc draw. */
    val borderSegments: FloatArray,
    /** Pre-packed segment owner color indices matching segments (length = borderSegments.size / 4). */
    val segmentColorArgb: LongArray
)

data class MovingHerdMarker(
    val speciesHint: String,
    val tileX: Float,
    val tileY: Float,
    val season: WorldSeason
)

object WorldEventsAndBordersEngine {

    private val festivalNames = mapOf(
        WorldSeason.SPRING to "Bloom Lantern Fair",
        WorldSeason.SUMMER to "Harbor Sun Festival",
        WorldSeason.AUTUMN to "Harvest Moon Market",
        WorldSeason.WINTER to "Frostlight Bell Night"
    )

    /** Computes 1–2 live world events inside [region] deterministically from seed, day & season. */
    fun activeEventsForRegion(
        worldSeed: Long,
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        season: WorldSeason,
        dayCount: Int,
        clockHour: Int,
        weather: RegionWeather
    ): List<ActiveWorldEvent> {
        val events = ArrayList<ActiveWorldEvent>(2)
        val towns = pins.filter {
            it.category == TtrpgPinCategory.CITY || it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.PORT
        }
        val dayKey = dayCount / 2
        val hash = (worldSeed xor region.seed xor (dayKey.toLong() * 2654435761L)).toInt() and 0x7FFFFFFF
        val remain = ((48 - ((dayCount % 2) * 24 + clockHour)) % 48).coerceIn(1, 48)

        // 1. Seasonal festival or swarm or starfall based on cycle
        val cycleIdx = hash % 4
        val hostTown = towns.getOrNull(hash % towns.size.coerceAtLeast(1))
        when {
            weather == RegionWeather.STORM -> {
                events.add(
                    ActiveWorldEvent(
                        id = "evt_storm_${region.id}_$dayKey",
                        kind = WorldEventKind.STORM_SURGE,
                        title = "Thunderhead Surge",
                        summary = "Electric and Water species roam closer to the coast.",
                        regionId = region.id,
                        tileX = hostTown?.tileX ?: (region.width / 2),
                        tileY = hostTown?.tileY ?: (region.height / 2),
                        remainingHours = (6 - (clockHour % 6)).coerceAtLeast(1)
                    )
                )
            }
            cycleIdx == 0 && hostTown != null -> {
                val fName = festivalNames[season] ?: "Town Festival"
                events.add(
                    ActiveWorldEvent(
                        id = "evt_fest_${region.id}_$dayKey",
                        kind = WorldEventKind.FESTIVAL,
                        title = "${hostTown.title}: $fName",
                        summary = "Lantern stalls open — 25% Mart discount and extra town rumors.",
                        regionId = region.id,
                        tileX = hostTown.tileX,
                        tileY = hostTown.tileY,
                        remainingHours = remain
                    )
                )
            }
            cycleIdx == 1 -> {
                events.add(
                    ActiveWorldEvent(
                        id = "evt_comet_${region.id}_$dayKey",
                        kind = WorldEventKind.COMET_SHOWER,
                        title = "Starfall Over ${region.name}",
                        summary = "Clear skies bring Psychic and Fairy sightings after dusk.",
                        regionId = region.id,
                        tileX = region.width / 2,
                        tileY = (region.height / 3).coerceAtLeast(2),
                        remainingHours = (12 - (clockHour % 12)).coerceAtLeast(1)
                    )
                )
            }
            cycleIdx == 2 -> {
                val tx = (region.width / 4) + (hash % (region.width / 2).coerceAtLeast(1))
                val ty = (region.height / 4) + ((hash ushr 4) % (region.height / 2).coerceAtLeast(1))
                events.add(
                    ActiveWorldEvent(
                        id = "evt_swarm_${region.id}_$dayKey",
                        kind = WorldEventKind.RARE_SWARM,
                        title = "Seasonal Herd Shift",
                        summary = "A large flock is resting along this corridor before moving on.",
                        regionId = region.id,
                        tileX = tx.coerceIn(2, (region.width - 3).coerceAtLeast(2)),
                        tileY = ty.coerceIn(2, (region.height - 3).coerceAtLeast(2)),
                        remainingHours = remain
                    )
                )
            }
            else -> {
                events.add(
                    ActiveWorldEvent(
                        id = "evt_patrol_${region.id}_$dayKey",
                        kind = WorldEventKind.FACTION_MARCH,
                        title = "Shifting Frontier",
                        summary = "Regional groups are contesting routes with boosted bounty rewards.",
                        regionId = region.id,
                        tileX = hostTown?.tileX ?: (region.width / 2),
                        tileY = hostTown?.tileY ?: (region.height / 2),
                        remainingHours = remain
                    )
                )
            }
        }
        return events
    }

    /** Computes gently drifting herd positions along HabitatZone migration corridors. */
    fun computeMovingHerds(
        corridors: List<MigrationCorridor>,
        season: WorldSeason,
        animPhase: Float
    ): List<MovingHerdMarker> {
        if (corridors.isEmpty()) return emptyList()
        val limit = corridors.size.coerceAtMost(8)
        val out = ArrayList<MovingHerdMarker>(limit)
        for (i in 0 until limit) {
            val c = corridors[i]
            val tRaw = ((animPhase * 0.25f + i * 0.19f) % 1f).let { if (it < 0f) it + 1f else it }
            val pingPong = if (tRaw < 0.5f) tRaw * 2f else (1f - tRaw) * 2f
            val hx = c.fromX + (c.toX - c.fromX) * pingPong
            val hy = c.fromY + (c.toY - c.fromY) * pingPong
            out.add(MovingHerdMarker(c.speciesHint, hx, hy, season))
        }
        return out
    }

    /** Zero-allocation herd position updater writing [x0, y0, x1, y1, ...] into [outXY]. Returns herd count. */
    fun computeMovingHerdsInto(
        corridors: List<MigrationCorridor>,
        animPhase: Float,
        outXY: FloatArray
    ): Int {
        if (corridors.isEmpty() || outXY.size < 2) return 0
        val limit = minOf(corridors.size, 8, outXY.size / 2)
        for (i in 0 until limit) {
            val c = corridors[i]
            val raw = (animPhase * 0.25f + i * 0.19f) % 1f
            val tRaw = if (raw < 0f) raw + 1f else raw
            val pingPong = if (tRaw < 0.5f) tRaw * 2f else (1f - tRaw) * 2f
            val o = i * 2
            outXY[o] = c.fromX + (c.toX - c.fromX) * pingPong
            outXY[o + 1] = c.fromY + (c.toY - c.fromY) * pingPong
        }
        return limit
    }

    /**
     * Computes coarse Voronoi faction control frontlines packed into a flat FloatArray
     * so Compose draws shifting political borders with ZERO per-frame allocations.
     */
    fun computeFactionBorders(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        factions: List<FactionStateModel>,
        dayCount: Int,
        activeEvents: List<ActiveWorldEvent> = emptyList()
    ): FactionBorderMap {
        val w = region.width
        val h = region.height
        val hubs = pins.filter {
            it.category in setOf(TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN, TtrpgPinCategory.PORT, TtrpgPinCategory.LEAGUE)
        }
        if (hubs.size < 2) return FactionBorderMap(emptyList(), FloatArray(0), LongArray(0))

        val palette = WorldFrontsAndFactionsEngine.FACTION_PALETTE
        val count = hubs.size.coerceAtMost(4)
        val driftPhase = (dayCount % 28) / 28f * 6.28318f
        val anchors = (0 until count).map { i ->
            val hPin = hubs[i]
            val fac = factions.getOrNull(i)
            FactionAnchor(
                factionId = fac?.id ?: "local_$i",
                name = fac?.name ?: hPin.title,
                colorArgb = fac?.colorArgb ?: palette[i % palette.size],
                centerX = (hPin.tileX + 0.5f).coerceIn(1f, (w - 1).coerceAtLeast(1).toFloat()),
                centerY = (hPin.tileY + 0.5f).coerceIn(1f, (h - 1).coerceAtLeast(1).toFloat())
            )
        }
        val anchorBiasSq = FloatArray(count) { i ->
            val fac = factions.getOrNull(i)
            val baseStrength = ((fac?.strength ?: 50) - 50) * 0.45f
            val hasBorderEvent = activeEvents.any { ev ->
                ev.kind == WorldEventKind.FACTION_MARCH &&
                    hypot((ev.tileX - anchors[i].centerX).toDouble(), (ev.tileY - anchors[i].centerY).toDouble()) <= 6.0
            }
            val eventPush = if (hasBorderEvent) 24f else 0f
            val tide = kotlin.math.sin((driftPhase + i * 1.6f).toDouble()).toFloat() * 8f
            baseStrength + eventPush + tide
        }

        // Coarse cell sampling (stride 2 on large maps for blazing speed!)
        val step = if (w * h > 6000) 3 else 2
        val gw = (w + step - 1) / step
        val gh = (h + step - 1) / step
        val owner = IntArray(gw * gh) { -1 }

        for (gy in 0 until gh) {
            val ty = (gy * step).coerceAtMost(h - 1)
            for (gx in 0 until gw) {
                val tx = (gx * step).coerceAtMost(w - 1)
                if (region.biomeAt(tx, ty).isWater) continue
                var best = 0
                var bestD = Float.MAX_VALUE
                for (ai in anchors.indices) {
                    val a = anchors[ai]
                    val dx = tx - a.centerX
                    val dy = ty - a.centerY
                    val d2 = dx * dx + dy * dy - anchorBiasSq[ai]
                    if (d2 < bestD) {
                        bestD = d2
                        best = ai
                    }
                }
                owner[gy * gw + gx] = best
            }
        }

        // Pack boundary edges where adjacent land cells belong to different factions
        val segs = ArrayList<Float>(128)
        val cols = ArrayList<Long>(32)
        for (gy in 0 until gh) {
            val y0 = (gy * step).toFloat()
            val y1 = ((gy + 1) * step).coerceAtMost(h).toFloat()
            for (gx in 0 until gw) {
                val o = owner[gy * gw + gx]
                if (o < 0) continue
                val x0 = (gx * step).toFloat()
                val x1 = ((gx + 1) * step).coerceAtMost(w).toFloat()
                if (gx + 1 < gw) {
                    val r = owner[gy * gw + (gx + 1)]
                    if (r >= 0 && r != o) {
                        segs.add(x1); segs.add(y0); segs.add(x1); segs.add(y1)
                        cols.add(anchors[o].colorArgb)
                    }
                }
                if (gy + 1 < gh) {
                    val d = owner[(gy + 1) * gw + gx]
                    if (d >= 0 && d != o) {
                        segs.add(x0); segs.add(y1); segs.add(x1); segs.add(y1)
                        cols.add(anchors[o].colorArgb)
                    }
                }
            }
        }
        return FactionBorderMap(
            anchors = anchors,
            borderSegments = segs.toFloatArray(),
            segmentColorArgb = cols.toLongArray()
        )
    }

    /** Formats a compact readable summary label for an event badge. */
    fun formatEventCountdown(event: ActiveWorldEvent): String =
        "${event.kind.badgeCode} · ${event.remainingHours}h"

    /** Estimates tile distance to the nearest active event for alert gating. */
    fun distanceToEvent(event: ActiveWorldEvent, px: Int, py: Int): Int =
        hypot((event.tileX - px).toDouble(), (event.tileY - py).toDouble()).roundToInt()
}
