package com.example.domain

import kotlin.math.abs

/**
 * Pure Kotlin (zero Android imports) models and safe bounded codec for Room-v14-compatible
 * Atlas overlays: custom route lines, territory shading, deployable campsites, quick field notes,
 * and rolling team breadcrumb trails.
 */
enum class AtlasRouteStyle(val label: String, val dashed: Boolean, val defaultColorArgb: Long) {
    ROAD("Road", false, 0xFFF59E0BL),
    SEA_LANE("Sea Lane", true, 0xFF38BDF8L),
    AIR_LANE("Air Lane", true, 0xFFA78BFA),
    SECRET_TRAIL("Secret Trail", true, 0xFF34D399L);

    fun next(): AtlasRouteStyle = entries[(ordinal + 1) % entries.size]
}

data class TileCoord(val x: Int, val y: Int)

data class AtlasCustomRoute(
    val id: String,
    val name: String,
    val style: AtlasRouteStyle = AtlasRouteStyle.ROAD,
    val colorArgb: Long = style.defaultColorArgb,
    val difficultyLabel: String = "Normal",
    val waypoints: List<TileCoord>
)

data class AtlasTerritoryOverlay(
    val id: String,
    val name: String,
    val colorArgb: Long = 0xFF3D7AB8L,
    val centerX: Int,
    val centerY: Int,
    val radiusTiles: Int = 8,
    val fillAlpha: Float = 0.20f
)

data class AtlasCampsite(
    val id: String,
    val name: String,
    val tileX: Int,
    val tileY: Int,
    val teamId: Long = AtlasTeamTokenCodec.FALLBACK_PARTY_ID,
    val rationsSpent: Int = 1,
    val lastEventSummary: String = "Calm night by the campfire.",
    val createdAtMs: Long = 0L
)

data class AtlasFieldNote(
    val id: String,
    val title: String,
    val body: String,
    val tileX: Int,
    val tileY: Int,
    val colorArgb: Long = 0xFFFBBF24L,
    val createdAtMs: Long = 0L
)

data class AtlasBreadcrumbTrail(
    val teamId: Long,
    val points: List<TileCoord>
)

data class AtlasRegionOverlays(
    val routes: List<AtlasCustomRoute> = emptyList(),
    val territories: List<AtlasTerritoryOverlay> = emptyList(),
    val campsites: List<AtlasCampsite> = emptyList(),
    val notes: List<AtlasFieldNote> = emptyList(),
    val breadcrumbs: List<AtlasBreadcrumbTrail> = emptyList()
) {
    val isEmpty: Boolean
        get() = routes.isEmpty() && territories.isEmpty() && campsites.isEmpty() &&
            notes.isEmpty() && breadcrumbs.all { it.points.isEmpty() }

    /** Appends a tile to a team's rolling breadcrumb ring buffer, deduplicating adjacent repeats. */
    fun withBreadcrumb(teamId: Long, x: Int, y: Int, maxPoints: Int = MAX_BREADCRUMBS): AtlasRegionOverlays {
        val existing = breadcrumbs.firstOrNull { it.teamId == teamId }
        val currentPoints = existing?.points.orEmpty()
        val last = currentPoints.lastOrNull()
        if (last != null && last.x == x && last.y == y) return this
        val nextPoints = (currentPoints + TileCoord(x, y)).takeLast(maxPoints.coerceIn(4, 128))
        val updated = if (existing == null) {
            breadcrumbs + AtlasBreadcrumbTrail(teamId, nextPoints)
        } else {
            breadcrumbs.map { if (it.teamId == teamId) it.copy(points = nextPoints) else it }
        }
        return copy(breadcrumbs = updated)
    }

    fun clearBreadcrumbs(teamId: Long? = null): AtlasRegionOverlays {
        val updated = if (teamId == null) emptyList() else breadcrumbs.filterNot { it.teamId == teamId }
        return copy(breadcrumbs = updated)
    }

    companion object {
        const val MAX_BREADCRUMBS = 48
        const val MAX_ROUTES = 32
        const val MAX_TERRITORIES = 24
        const val MAX_CAMPSITES = 48
        const val MAX_NOTES = 96
    }
}

/** Pure deterministic camp event table for tabletop rest/supply actions. */
object AtlasCampEventRoller {
    private val CALM_EVENTS = listOf(
        "Clear stars overhead — everyone wakes well-rested.",
        "Warm soup around the fire restores party morale.",
        "A passing traveler swaps local trail rumors at dusk.",
        "Light breeze keeps insects away; smooth watch shifts."
    )
    private val WILD_EVENTS = listOf(
        "Rustling in nearby brush — wild Pokémon sniff the camp rations.",
        "Distant owl cry echoes along the ridge until dawn.",
        "Sudden drizzle forces the team under the tarp until midnight.",
        "Glowing mushrooms sprout near the stones after sunset."
    )

    fun roll(biome: TtrpgBiome, rationsSpent: Int, seed: Long): String {
        val h = abs((seed * 31L) + biome.id.toInt() * 17L + rationsSpent * 13L)
        return when {
            rationsSpent <= 0 -> "Skipped rations — rough sleep; consider foraging berries soon."
            h % 5L == 0L -> WILD_EVENTS[(h / 5L).toInt() % WILD_EVENTS.size]
            else -> CALM_EVENTS[h.toInt() % CALM_EVENTS.size]
        }
    }
}

/**
 * Compact, injection-safe delimited codec for offline SharedPreferences persistence
 * (zero reflection / zero external JSON dependency so JVM unit tests run directly).
 */
object AtlasOverlayCodec {
    private const val VERSION = "v1"
    private const val SEC_SEP = "\n#SEC#\n"
    private const val ROW_SEP = "\n"
    private const val COL_SEP = "\t"

    private fun esc(s: String): String =
        s.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\t", "\\t")
            .replace("#SEC#", "\\#SEC#")

    private fun unesc(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (val next = s[i + 1]) {
                    'n' -> { out.append('\n'); i += 2 }
                    't' -> { out.append('\t'); i += 2 }
                    '\\' -> { out.append('\\'); i += 2 }
                    '#' -> { out.append('#'); i += 2 }
                    else -> { out.append(next); i += 2 }
                }
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun encodeCoords(coords: List<TileCoord>): String =
        coords.joinToString(";") { "${it.x},${it.y}" }

    private fun decodeCoords(raw: String): List<TileCoord> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { part ->
            val comma = part.indexOf(',')
            if (comma <= 0) return@mapNotNull null
            val x = part.substring(0, comma).toIntOrNull() ?: return@mapNotNull null
            val y = part.substring(comma + 1).toIntOrNull() ?: return@mapNotNull null
            TileCoord(x, y)
        }
    }

    fun encode(data: AtlasRegionOverlays): String {
        val routes = data.routes.take(AtlasRegionOverlays.MAX_ROUTES).joinToString(ROW_SEP) { r ->
            listOf(esc(r.id), esc(r.name), r.style.name, r.colorArgb.toString(), esc(r.difficultyLabel), encodeCoords(r.waypoints))
                .joinToString(COL_SEP)
        }
        val territories = data.territories.take(AtlasRegionOverlays.MAX_TERRITORIES).joinToString(ROW_SEP) { t ->
            listOf(esc(t.id), esc(t.name), t.colorArgb.toString(), t.centerX.toString(), t.centerY.toString(), t.radiusTiles.toString(), t.fillAlpha.toString())
                .joinToString(COL_SEP)
        }
        val camps = data.campsites.take(AtlasRegionOverlays.MAX_CAMPSITES).joinToString(ROW_SEP) { c ->
            listOf(esc(c.id), esc(c.name), c.tileX.toString(), c.tileY.toString(), c.teamId.toString(), c.rationsSpent.toString(), esc(c.lastEventSummary), c.createdAtMs.toString())
                .joinToString(COL_SEP)
        }
        val notes = data.notes.take(AtlasRegionOverlays.MAX_NOTES).joinToString(ROW_SEP) { n ->
            listOf(esc(n.id), esc(n.title), esc(n.body), n.tileX.toString(), n.tileY.toString(), n.colorArgb.toString(), n.createdAtMs.toString())
                .joinToString(COL_SEP)
        }
        val trails = data.breadcrumbs.filter { it.points.isNotEmpty() }.joinToString(ROW_SEP) { b ->
            listOf(b.teamId.toString(), encodeCoords(b.points.takeLast(AtlasRegionOverlays.MAX_BREADCRUMBS)))
                .joinToString(COL_SEP)
        }
        return listOf(VERSION, routes, territories, camps, notes, trails).joinToString(SEC_SEP)
    }

    fun decode(raw: String): AtlasRegionOverlays {
        if (raw.isBlank()) return AtlasRegionOverlays()
        return runCatching {
            val secs = raw.split(SEC_SEP)
            if (secs.size < 6 || secs[0] != VERSION) return@runCatching AtlasRegionOverlays()
            val routes = secs[1].split(ROW_SEP).mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val p = line.split(COL_SEP)
                if (p.size < 6) return@mapNotNull null
                val style = AtlasRouteStyle.entries.firstOrNull { it.name == p[2] } ?: AtlasRouteStyle.ROAD
                val coords = decodeCoords(p[5])
                if (coords.size < 2) return@mapNotNull null
                AtlasCustomRoute(
                    id = unesc(p[0]),
                    name = unesc(p[1]),
                    style = style,
                    colorArgb = p[3].toLongOrNull() ?: style.defaultColorArgb,
                    difficultyLabel = unesc(p[4]),
                    waypoints = coords
                )
            }
            val territories = secs[2].split(ROW_SEP).mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val p = line.split(COL_SEP)
                if (p.size < 7) return@mapNotNull null
                AtlasTerritoryOverlay(
                    id = unesc(p[0]),
                    name = unesc(p[1]),
                    colorArgb = p[2].toLongOrNull() ?: 0xFF3D7AB8L,
                    centerX = p[3].toIntOrNull() ?: return@mapNotNull null,
                    centerY = p[4].toIntOrNull() ?: return@mapNotNull null,
                    radiusTiles = (p[5].toIntOrNull() ?: 8).coerceIn(2, 48),
                    fillAlpha = (p[6].toFloatOrNull() ?: 0.20f).coerceIn(0.05f, 0.55f)
                )
            }
            val camps = secs[3].split(ROW_SEP).mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val p = line.split(COL_SEP)
                if (p.size < 8) return@mapNotNull null
                AtlasCampsite(
                    id = unesc(p[0]),
                    name = unesc(p[1]),
                    tileX = p[2].toIntOrNull() ?: return@mapNotNull null,
                    tileY = p[3].toIntOrNull() ?: return@mapNotNull null,
                    teamId = p[4].toLongOrNull() ?: AtlasTeamTokenCodec.FALLBACK_PARTY_ID,
                    rationsSpent = p[5].toIntOrNull() ?: 1,
                    lastEventSummary = unesc(p[6]),
                    createdAtMs = p[7].toLongOrNull() ?: 0L
                )
            }
            val notes = secs[4].split(ROW_SEP).mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val p = line.split(COL_SEP)
                if (p.size < 7) return@mapNotNull null
                AtlasFieldNote(
                    id = unesc(p[0]),
                    title = unesc(p[1]),
                    body = unesc(p[2]),
                    tileX = p[3].toIntOrNull() ?: return@mapNotNull null,
                    tileY = p[4].toIntOrNull() ?: return@mapNotNull null,
                    colorArgb = p[5].toLongOrNull() ?: 0xFFFBBF24L,
                    createdAtMs = p[6].toLongOrNull() ?: 0L
                )
            }
            val trails = secs[5].split(ROW_SEP).mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val p = line.split(COL_SEP)
                if (p.size < 2) return@mapNotNull null
                val teamId = p[0].toLongOrNull() ?: return@mapNotNull null
                val coords = decodeCoords(p[1])
                if (coords.isEmpty()) return@mapNotNull null
                AtlasBreadcrumbTrail(teamId, coords)
            }
            AtlasRegionOverlays(routes, territories, camps, notes, trails)
        }.getOrDefault(AtlasRegionOverlays())
    }
}
