package com.example.domain

/**
 * Pure Kotlin multi-team / character token system for the 2D Atlas Region Map.
 * Every saved Team gets its own persistent geometric symbol, accent color, and
 * independent (tileX, tileY) position so multiple squads can roam and stay parked
 * across the map simultaneously.
 */
enum class AtlasTokenSymbol(val displayName: String, val glyph: String) {
    STAR("Star", "★"),
    DIAMOND("Diamond", "◆"),
    TRIANGLE("Triangle", "▲"),
    CIRCLE("Circle", "●"),
    SQUARE("Square", "■"),
    SPARK("Spark", "✦"),
    HEX("Hex", "⬣"),
    CROSS("Cross", "✚");

    fun next(): AtlasTokenSymbol = entries[(ordinal + 1) % entries.size]
}

data class AtlasTeamToken(
    val teamId: Long,
    val symbol: AtlasTokenSymbol,
    val colorArgb: Long,
    val tileX: Int,
    val tileY: Int
)

object AtlasTeamTokenCodec {
    /** Sentinel ID used when the player has not created any Teams yet. */
    const val FALLBACK_PARTY_ID: Long = -1L

    /** Accent palette aligned with DexTactics DS tactical tokens (legible on both day & dark maps). */
    val PALETTE_ARGB: List<Long> = listOf(
        0xFF0E7490L, // Cyan
        0xFFB91C1CL, // Crimson
        0xFFB45309L, // Amber
        0xFF047857L, // Emerald
        0xFF6D28D9L, // Violet
        0xFF1D4ED8L, // Cobalt
        0xFFBE185DL, // Rose
        0xFF3F6212L  // Olive
    )

    fun defaultSymbolFor(index: Int): AtlasTokenSymbol =
        AtlasTokenSymbol.entries[index.coerceAtLeast(0) % AtlasTokenSymbol.entries.size]

    fun defaultColorFor(index: Int): Long =
        PALETTE_ARGB[index.coerceAtLeast(0) % PALETTE_ARGB.size]

    /**
     * Reconciles persisted tokens with the user's current saved Teams.
     * - Existing teams keep their saved (tileX, tileY), symbol, and color.
     * - Newly created teams receive the first unused symbol/color and fan out slightly from spawn.
     * - Deleted teams are dropped.
     * - When no teams exist, a single fallback "PARTY" token is maintained.
     */
    fun syncWithTeams(
        existing: List<AtlasTeamToken>,
        teamIds: List<Long>,
        defaultX: Int,
        defaultY: Int,
        mapWidth: Int,
        mapHeight: Int
    ): List<AtlasTeamToken> {
        val maxX = (mapWidth - 1).coerceAtLeast(0)
        val maxY = (mapHeight - 1).coerceAtLeast(0)
        val safeDefX = defaultX.coerceIn(0, maxX)
        val safeDefY = defaultY.coerceIn(0, maxY)

        if (teamIds.isEmpty()) {
            val prev = existing.firstOrNull { it.teamId == FALLBACK_PARTY_ID }
            return listOf(
                prev?.copy(
                    tileX = prev.tileX.coerceIn(0, maxX),
                    tileY = prev.tileY.coerceIn(0, maxY)
                ) ?: AtlasTeamToken(
                    teamId = FALLBACK_PARTY_ID,
                    symbol = AtlasTokenSymbol.STAR,
                    colorArgb = PALETTE_ARGB[0],
                    tileX = safeDefX,
                    tileY = safeDefY
                )
            )
        }

        val existingById = existing.associateBy { it.teamId }
        val usedSymbols = mutableSetOf<AtlasTokenSymbol>()
        val result = mutableListOf<AtlasTeamToken>()

        // Keep existing tokens first to preserve custom symbol choices and positions
        for (id in teamIds) {
            existingById[id]?.let { prev ->
                usedSymbols.add(prev.symbol)
                result.add(
                    prev.copy(
                        tileX = prev.tileX.coerceIn(0, maxX),
                        tileY = prev.tileY.coerceIn(0, maxY)
                    )
                )
            }
        }

        // Assign unique symbols & slight spawn offsets to new teams
        val offsets = listOf(
            0 to 0, 2 to 0, -2 to 0, 0 to 2, 0 to -2, 2 to 2, -2 to -2, 2 to -2, -2 to 2
        )
        var newIdx = 0
        for (id in teamIds) {
            if (existingById.containsKey(id)) continue
            val symbol = AtlasTokenSymbol.entries.firstOrNull { it !in usedSymbols }
                ?: defaultSymbolFor(result.size)
            usedSymbols.add(symbol)
            val color = defaultColorFor(result.size)
            val (ox, oy) = offsets[newIdx % offsets.size]
            newIdx++
            result.add(
                AtlasTeamToken(
                    teamId = id,
                    symbol = symbol,
                    colorArgb = color,
                    tileX = (safeDefX + ox).coerceIn(0, maxX),
                    tileY = (safeDefY + oy).coerceIn(0, maxY)
                )
            )
        }

        val order = teamIds.withIndex().associate { it.value to it.index }
        return result.sortedBy { order[it.teamId] ?: Int.MAX_VALUE }
    }

    fun encode(tokens: List<AtlasTeamToken>): String =
        tokens.joinToString(";") { t ->
            "${t.teamId},${t.symbol.name},${t.colorArgb},${t.tileX},${t.tileY}"
        }

    fun decode(raw: String): List<AtlasTeamToken> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val p = entry.split(",")
            if (p.size < 5) return@mapNotNull null
            val teamId = p[0].toLongOrNull() ?: return@mapNotNull null
            val symbol = runCatching { AtlasTokenSymbol.valueOf(p[1]) }.getOrNull() ?: return@mapNotNull null
            val color = p[2].toLongOrNull() ?: PALETTE_ARGB[0]
            val tx = p[3].toIntOrNull() ?: 0
            val ty = p[4].toIntOrNull() ?: 0
            AtlasTeamToken(teamId, symbol, color, tx, ty)
        }
    }
}
