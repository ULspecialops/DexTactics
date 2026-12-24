package com.example.domain

/**
 * Pure Kotlin Pokémon Showdown paste format importer & exporter.
 */
data class ShowdownParsedSet(
    val speciesName: String,
    val nickname: String = "",
    val gender: PokemonGender = PokemonGender.UNKNOWN,
    val heldItemName: String = "",
    val abilityName: String = "",
    val level: Int = 50,
    val isShiny: Boolean = false,
    val teraType: PokeType? = null,
    val evs: StatsBlock = StatsBlock.ZERO_EVS,
    val ivs: StatsBlock = StatsBlock.MAX_IVS,
    val nature: Nature = Nature.HARDY,
    val moveNames: List<String> = emptyList()
)

object ShowdownCodec {

    fun exportTeam(team: TeamWithMembers): String =
        team.members.joinToString("\n\n") { exportMember(it) }

    fun exportMember(m: TeamMemberModel): String = buildString {
        val headerName = if (m.nickname.isNotBlank() && !m.nickname.equals(m.speciesName, ignoreCase = true)) {
            "${m.nickname} (${m.speciesName})"
        } else {
            m.speciesName
        }
        val genderSuffix = when (m.gender) {
            PokemonGender.MALE -> " (M)"
            PokemonGender.FEMALE -> " (F)"
            else -> ""
        }
        val itemSuffix = if (m.heldItemEnum != HeldItem.NONE) " @ ${m.heldItemEnum.displayName}" else ""
        appendLine("$headerName$genderSuffix$itemSuffix")
        if (m.ability.isNotBlank()) appendLine("Ability: ${m.ability.toDisplayTitle()}")
        if (m.level != 100) appendLine("Level: ${m.level}")
        if (m.isShiny) appendLine("Shiny: Yes")
        m.teraType?.let { appendLine("Tera Type: ${it.displayName}") }
        val evParts = buildStatParts(m.evs, skipValue = 0)
        if (evParts.isNotEmpty()) appendLine("EVs: ${evParts.joinToString(" / ")}")
        appendLine("${m.nature.displayName} Nature")
        val ivParts = buildStatParts(m.ivs, skipValue = 31)
        if (ivParts.isNotEmpty()) appendLine("IVs: ${ivParts.joinToString(" / ")}")
        m.moveApiNames.filter { it.isNotBlank() }.take(4).forEach { mv ->
            appendLine("- ${mv.toDisplayTitle()}")
        }
    }.trimEnd()

    private fun buildStatParts(block: StatsBlock, skipValue: Int): List<String> = buildList {
        if (block.hp != skipValue) add("${block.hp} HP")
        if (block.atk != skipValue) add("${block.atk} Atk")
        if (block.def != skipValue) add("${block.def} Def")
        if (block.spa != skipValue) add("${block.spa} SpA")
        if (block.spd != skipValue) add("${block.spd} SpD")
        if (block.spe != skipValue) add("${block.spe} Spe")
    }

    fun parseTeam(paste: String): List<ShowdownParsedSet> {
        val blocks = paste.replace("\r\n", "\n")
            .split(Regex("\n\\s*\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return blocks.mapNotNull { parseSingleSet(it) }
    }

    private fun parseSingleSet(block: String): ShowdownParsedSet? {
        val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        val header = lines.first()
        val (leftHeader, itemPart) = if ("@" in header) {
            val idx = header.lastIndexOf('@')
            header.substring(0, idx).trim() to header.substring(idx + 1).trim()
        } else header to ""

        var gender = PokemonGender.UNKNOWN
        var cleanedHeader = leftHeader
        when {
            cleanedHeader.endsWith("(M)") -> { gender = PokemonGender.MALE; cleanedHeader = cleanedHeader.removeSuffix("(M)").trim() }
            cleanedHeader.endsWith("(F)") -> { gender = PokemonGender.FEMALE; cleanedHeader = cleanedHeader.removeSuffix("(F)").trim() }
        }

        val (nick, species) = Regex("""^(.*)\(([^)]+)\)$""").find(cleanedHeader)?.let { m ->
            m.groupValues[1].trim() to m.groupValues[2].trim()
        } ?: ("" to cleanedHeader)

        if (species.isBlank()) return null

        var ability = ""
        var level = 100
        var shiny = false
        var tera: PokeType? = null
        var evs = StatsBlock.ZERO_EVS
        var ivs = StatsBlock.MAX_IVS
        var nature = Nature.HARDY
        val moves = mutableListOf<String>()

        for (line in lines.drop(1)) {
            when {
                line.startsWith("Ability:", ignoreCase = true) -> ability = line.substringAfter(':').trim()
                line.startsWith("Level:", ignoreCase = true) -> level = line.substringAfter(':').trim().toIntOrNull()?.coerceIn(1, 100) ?: 100
                line.startsWith("Shiny:", ignoreCase = true) -> shiny = line.substringAfter(':').trim().equals("Yes", ignoreCase = true)
                line.startsWith("Tera Type:", ignoreCase = true) -> {
                    val tName = line.substringAfter(':').trim()
                    tera = PokeType.entries.firstOrNull { it.displayName.equals(tName, ignoreCase = true) || it.name.equals(tName, ignoreCase = true) }
                }
                line.startsWith("EVs:", ignoreCase = true) -> evs = parseStats(line.substringAfter(':'), StatsBlock.ZERO_EVS, 0, 252)
                line.startsWith("IVs:", ignoreCase = true) -> ivs = parseStats(line.substringAfter(':'), StatsBlock.MAX_IVS, 0, 31)
                line.endsWith("Nature", ignoreCase = true) -> {
                    val nName = line.replace(Regex("""\s+nature$""", RegexOption.IGNORE_CASE), "").trim()
                    nature = Nature.entries.firstOrNull { it.displayName.equals(nName, ignoreCase = true) || it.name.equals(nName, ignoreCase = true) } ?: Nature.HARDY
                }
                line.startsWith("-") -> {
                    val mv = line.removePrefix("-").trim()
                    if (mv.isNotBlank() && moves.size < 4) moves.add(mv)
                }
            }
        }

        return ShowdownParsedSet(
            speciesName = species,
            nickname = nick,
            gender = gender,
            heldItemName = itemPart,
            abilityName = ability,
            level = level,
            isShiny = shiny,
            teraType = tera,
            evs = evs,
            ivs = ivs,
            nature = nature,
            moveNames = moves
        )
    }

    private fun parseStats(raw: String, base: StatsBlock, min: Int, max: Int): StatsBlock {
        var result = base
        raw.split("/").forEach { token ->
            val parts = token.trim().split(Regex("\\s+"))
            if (parts.size == 2) {
                val value = parts[0].toIntOrNull()?.coerceIn(min, max) ?: return@forEach
                result = when (parts[1].lowercase()) {
                    "hp" -> result.with(StatKind.HP, value)
                    "atk" -> result.with(StatKind.ATK, value)
                    "def" -> result.with(StatKind.DEF, value)
                    "spa" -> result.with(StatKind.SPA, value)
                    "spd" -> result.with(StatKind.SPD, value)
                    "spe" -> result.with(StatKind.SPE, value)
                    else -> result
                }
            }
        }
        return result
    }

    fun matchHeldItem(name: String): HeldItem {
        val norm = name.trim().lowercase()
        if (norm.isEmpty()) return HeldItem.NONE
        return HeldItem.entries.firstOrNull {
            it.displayName.lowercase() == norm || it.id.lowercase() == norm.replace(' ', '-')
        } ?: HeldItem.NONE
    }

    fun normalizeApiName(name: String): String =
        name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
}
