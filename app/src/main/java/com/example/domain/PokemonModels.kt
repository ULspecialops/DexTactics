package com.example.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

enum class PokeType(
    val apiName: String,
    val displayName: String,
    val shortName: String,
    val color: Color,
    val onColor: Color = Color(0xFFFFFFFF)
) {
    NORMAL("normal", "Normal", "NOR", Color(0xFF78828E), Color.White),
    FIRE("fire", "Fire", "FIR", Color(0xFFEA580C), Color.White),
    WATER("water", "Water", "WAT", Color(0xFF0284C7), Color.White),
    ELECTRIC("electric", "Electric", "ELC", Color(0xFFCA8A04), Color.White),
    GRASS("grass", "Grass", "GRS", Color(0xFF16A34A), Color.White),
    ICE("ice", "Ice", "ICE", Color(0xFF0891B2), Color.White),
    FIGHTING("fighting", "Fighting", "FGT", Color(0xFFDC2626), Color.White),
    POISON("poison", "Poison", "PSN", Color(0xFF9333EA), Color.White),
    GROUND("ground", "Ground", "GND", Color(0xFFB45309), Color.White),
    FLYING("flying", "Flying", "FLY", Color(0xFF4F46E5), Color.White),
    PSYCHIC("psychic", "Psychic", "PSY", Color(0xFFDB2777), Color.White),
    BUG("bug", "Bug", "BUG", Color(0xFF65A30D), Color.White),
    ROCK("rock", "Rock", "RCK", Color(0xFF92400E), Color.White),
    GHOST("ghost", "Ghost", "GHT", Color(0xFF5B21B6), Color.White),
    DRAGON("dragon", "Dragon", "DRG", Color(0xFF4338CA), Color.White),
    DARK("dark", "Dark", "DRK", Color(0xFF334155), Color.White),
    STEEL("steel", "Steel", "STL", Color(0xFF475569), Color.White),
    FAIRY("fairy", "Fairy", "FAI", Color(0xFFE11D74), Color.White);

    val colorHex: Long get() = color.toArgb().toLong() and 0xFFFFFFFFL

    companion object {
        fun fromApi(name: String?): PokeType? {
            if (name.isNullOrBlank()) return null
            return entries.firstOrNull { it.apiName.equals(name.trim(), ignoreCase = true) }
        }
    }
}

enum class StatKind(val shortLabel: String, val fullLabel: String) {
    HP("HP", "HP"),
    ATK("ATK", "Attack"),
    DEF("DEF", "Defense"),
    SPA("SPA", "Sp. Atk"),
    SPD("SPD", "Sp. Def"),
    SPE("SPE", "Speed")
}

enum class BattleStatKind(val shortLabel: String, val fullLabel: String) {
    ATK("ATK", "Attack"),
    DEF("DEF", "Defense"),
    SPA("SPA", "Sp. Atk"),
    SPD("SPD", "Sp. Def"),
    SPE("SPE", "Speed"),
    ACC("ACC", "Accuracy"),
    EVA("EVA", "Evasion");

    companion object {
        fun fromApi(name: String?): BattleStatKind? = when (name?.lowercase()?.trim()) {
            "attack", "atk" -> ATK
            "defense", "def" -> DEF
            "special-attack", "spa" -> SPA
            "special-defense", "spd" -> SPD
            "speed", "spe" -> SPE
            "accuracy", "acc" -> ACC
            "evasion", "eva" -> EVA
            else -> null
        }

        fun fromStatKind(kind: StatKind): BattleStatKind? = when (kind) {
            StatKind.HP -> null
            StatKind.ATK -> ATK
            StatKind.DEF -> DEF
            StatKind.SPA -> SPA
            StatKind.SPD -> SPD
            StatKind.SPE -> SPE
        }
    }
}

enum class PokemonGender(val label: String, val symbol: String) {
    UNKNOWN("Genderless", "—"),
    MALE("Male", "♂"),
    FEMALE("Female", "♀");

    companion object {
        fun fromCode(raw: String?): PokemonGender =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.symbol == raw } ?: UNKNOWN
    }
}

enum class Nature(
    val displayName: String,
    val boosted: StatKind?,
    val lowered: StatKind?
) {
    HARDY("Hardy", null, null),
    LONELY("Lonely", StatKind.ATK, StatKind.DEF),
    BRAVE("Brave", StatKind.ATK, StatKind.SPE),
    ADAMANT("Adamant", StatKind.ATK, StatKind.SPA),
    NAUGHTY("Naughty", StatKind.ATK, StatKind.SPD),
    BOLD("Bold", StatKind.DEF, StatKind.ATK),
    DOCILE("Docile", null, null),
    RELAXED("Relaxed", StatKind.DEF, StatKind.SPE),
    IMPISH("Impish", StatKind.DEF, StatKind.SPA),
    LAX("Lax", StatKind.DEF, StatKind.SPD),
    TIMID("Timid", StatKind.SPE, StatKind.ATK),
    HASTY("Hasty", StatKind.SPE, StatKind.DEF),
    SERIOUS("Serious", null, null),
    JOLLY("Jolly", StatKind.SPE, StatKind.SPA),
    NAIVE("Naive", StatKind.SPE, StatKind.SPD),
    MODEST("Modest", StatKind.SPA, StatKind.ATK),
    MILD("Mild", StatKind.SPA, StatKind.DEF),
    QUIET("Quiet", StatKind.SPA, StatKind.SPE),
    BASHFUL("Bashful", null, null),
    RASH("Rash", StatKind.SPA, StatKind.SPD),
    CALM("Calm", StatKind.SPD, StatKind.ATK),
    GENTLE("Gentle", StatKind.SPD, StatKind.DEF),
    SASSY("Sassy", StatKind.SPD, StatKind.SPE),
    CAREFUL("Careful", StatKind.SPD, StatKind.SPA),
    QUIRKY("Quirky", null, null);

    fun multiplierFor(stat: StatKind): Double = when {
        boosted == null || lowered == null || boosted == lowered -> 1.0
        stat == boosted -> 1.1
        stat == lowered -> 0.9
        else -> 1.0
    }

    val summaryLabel: String
        get() = if (boosted == null || lowered == null) {
            "Neutral"
        } else {
            "+${boosted.shortLabel} / -${lowered.shortLabel}"
        }

    companion object {
        fun fromName(name: String): Nature =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: HARDY
    }
}

enum class MoveCategory(val apiName: String, val label: String) {
    PHYSICAL("physical", "Physical"),
    SPECIAL("special", "Special"),
    STATUS("status", "Status");

    companion object {
        fun fromApi(name: String): MoveCategory =
            entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) } ?: PHYSICAL
    }
}

enum class Weather(val label: String) {
    NONE("Clear"),
    SUN("Sun"),
    RAIN("Rain"),
    SAND("Sand"),
    SNOW("Snow")
}

enum class Terrain(val label: String) {
    NONE("None"),
    ELECTRIC("Electric"),
    GRASSY("Grassy"),
    PSYCHIC("Psychic"),
    MISTY("Misty")
}

enum class GenFilter(val label: String, val range: IntRange) {
    ALL("All", 1..1025),
    GEN1("G1", 1..151),
    GEN2("G2", 152..251),
    GEN3("G3", 252..386),
    GEN4("G4", 387..493),
    GEN5("G5", 494..649),
    GEN6("G6", 650..721),
    GEN7("G7", 722..809),
    GEN8("G8", 810..905),
    GEN9("G9", 906..1025)
}

fun artworkUrlFor(id: Int, shiny: Boolean = false): String {
    if (id <= 0) return ""
    return if (shiny) {
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/shiny/$id.png"
    } else {
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png"
    }
}

data class StatsBlock(
    val hp: Int = 0,
    val atk: Int = 0,
    val def: Int = 0,
    val spa: Int = 0,
    val spd: Int = 0,
    val spe: Int = 0
) {
    val total: Int get() = hp + atk + def + spa + spd + spe

    fun get(kind: StatKind): Int = when (kind) {
        StatKind.HP -> hp
        StatKind.ATK -> atk
        StatKind.DEF -> def
        StatKind.SPA -> spa
        StatKind.SPD -> spd
        StatKind.SPE -> spe
    }

    fun with(kind: StatKind, value: Int): StatsBlock = when (kind) {
        StatKind.HP -> copy(hp = value)
        StatKind.ATK -> copy(atk = value)
        StatKind.DEF -> copy(def = value)
        StatKind.SPA -> copy(spa = value)
        StatKind.SPD -> copy(spd = value)
        StatKind.SPE -> copy(spe = value)
    }

    companion object {
        val MAX_IVS = StatsBlock(31, 31, 31, 31, 31, 31)
        val ZERO_EVS = StatsBlock(0, 0, 0, 0, 0, 0)
    }
}

data class PokemonSummary(
    val id: Int,
    val apiName: String,
    val displayName: String,
    val types: List<PokeType> = emptyList(),
    val isCached: Boolean = false,
    val bst: Int = 0,
    val baseStats: StatsBlock = StatsBlock(),
    val isFavorite: Boolean = false,
    val hasNote: Boolean = false,
    val lastViewedAt: Long = 0L
) {
    val formattedId: String get() = "#${id.toString().padStart(4, '0')}"
    val artworkUrl: String get() = artworkUrlFor(id, shiny = false)
    val shinyArtworkUrl: String get() = artworkUrlFor(id, shiny = true)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(id, shiny)
}

data class PokemonUserMeta(
    val pokemonId: Int,
    val isFavorite: Boolean = false,
    val personalNote: String = "",
    val lastViewedAt: Long = 0L
)

data class PokemonVariety(
    val id: Int,
    val apiName: String,
    val label: String,
    val isDefault: Boolean = false
)

data class AbilityEntry(
    val name: String,
    val isHidden: Boolean
)

data class PokemonMoveEntry(
    val apiName: String,
    val displayName: String,
    val method: String,
    val levelLearnedAt: Int
)

data class EvolutionNode(
    val speciesId: Int,
    val apiName: String,
    val displayName: String,
    val triggerLabel: String = "",
    val evolvesTo: List<EvolutionNode> = emptyList()
) {
    val artworkUrl: String get() = artworkUrlFor(speciesId, shiny = false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(speciesId, shiny = shiny)
}

data class PokemonDetail(
    val id: Int,
    val apiName: String,
    val displayName: String,
    val types: List<PokeType>,
    val baseStats: StatsBlock,
    val heightDecimeters: Int,
    val weightHectograms: Int,
    val abilities: List<AbilityEntry>,
    val moves: List<PokemonMoveEntry>,
    val genus: String,
    val flavorText: String,
    val baseExperience: Int,
    val evolutionChainId: Int? = null,
    val speciesId: Int = id,
    val learnsetVersion: String = "",
    val varieties: List<PokemonVariety> = emptyList()
) {
    val formattedId: String get() = if (id <= 1025) "#${id.toString().padStart(4, '0')}" else "#${speciesId.toString().padStart(4, '0')}★"
    val heightMeters: Double get() = heightDecimeters / 10.0
    val weightKg: Double get() = weightHectograms / 10.0
    val artworkUrl: String get() = artworkUrlFor(id, shiny = false)
    val shinyArtworkUrl: String get() = artworkUrlFor(id, shiny = true)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(id, shiny = shiny)
}

data class MoveDetail(
    val apiName: String,
    val displayName: String,
    val type: PokeType,
    val category: MoveCategory,
    val power: Int?,
    val accuracy: Int?,
    val pp: Int?,
    val priority: Int,
    val effectText: String,
    val targetApiName: String = "selected-pokemon",
    val ailment: MajorStatus = MajorStatus.NONE,
    val ailmentChancePct: Int = 0,
    val inflictsConfusion: Boolean = false,
    val flinchChancePct: Int = 0,
    val statChancePct: Int = 0,
    val statChanges: List<StatStageChange> = emptyList(),
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val drainPct: Int = 0,
    val healingPct: Int = 0,
    val critRate: Int = 0,
    val categoryMeta: String = ""
) {
    val isSpreadMove: Boolean
        get() = targetApiName in setOf("all-opponents", "all-other-pokemon", "all-pokemon") ||
            BattleEffectsRegistry.isKnownSpreadMove(apiName)
}

data class AbilityIndexItem(
    val apiName: String,
    val displayName: String
)

data class AbilityDetail(
    val apiName: String,
    val displayName: String,
    val shortEffect: String,
    val fullEffect: String,
    val generation: String
)

data class MoveIndexItem(
    val apiName: String,
    val displayName: String
)

data class TeamWithMembers(
    val id: Long,
    val name: String,
    val notes: String,
    val updatedAt: Long,
    val members: List<TeamMemberModel>,
    val folder: String = "",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val wins: Int = 0,
    val losses: Int = 0
)

data class TeamMemberModel(
    val id: Long,
    val teamId: Long,
    val pokemonId: Int,
    val apiName: String,
    val speciesName: String,
    val nickname: String,
    val level: Int,
    val nature: Nature,
    val ability: String,
    val heldItem: String,
    val teraType: PokeType? = null,
    val types: List<PokeType>,
    val baseStats: StatsBlock,
    val ivs: StatsBlock,
    val evs: StatsBlock,
    val moveApiNames: List<String>,
    val currentHp: Int,
    val slotOrder: Int,
    val gender: PokemonGender = PokemonGender.UNKNOWN,
    val isShiny: Boolean = false,
    val formId: Int = pokemonId,
    val statPoints: StatsBlock = StatsBlock.ZERO_EVS
) {
    val heldItemEnum: HeldItem get() = HeldItem.fromId(heldItem)
    val displayLabel: String get() = nickname.ifBlank { speciesName }
    val artworkUrl: String get() = artworkUrlFor(pokemonId, shiny = false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny = shiny)
    val calculatedStats: StatsBlock = MainlineMechanics.calculateStats(
        base = baseStats,
        ivs = ivs,
        evs = evs,
        level = level,
        nature = nature,
        pokemonId = pokemonId
    )
    val clampedCurrentHp: Int
        get() = currentHp.coerceIn(0, calculatedStats.hp.coerceAtLeast(1))
}

data class BattleReplayModel(
    val id: Long,
    val title: String,
    val format: String,
    val sideALabel: String,
    val sideBLabel: String,
    val winnerLabel: String,
    val turnCount: Int,
    val createdAt: Long,
    val events: List<BattleNarrativeEvent>
)

data class BattleLogModel(
    val id: Long,
    val timestamp: Long,
    val summary: String,
    val detail: String,
    val effectiveness: Double,
    val wasCrit: Boolean
)

data class SpeedTrackerEntry(
    val uid: Long,
    val pokemonId: Int,
    val name: String,
    val types: List<PokeType>,
    val baseSpeed: Int,
    val level: Int = 50,
    val nature: Nature = Nature.JOLLY,
    val speedIv: Int = 31,
    val speedEv: Int = 252,
    val stage: Int = 0,
    val hasChoiceScarf: Boolean = false,
    val isParalyzed: Boolean = false,
    val hasTailwind: Boolean = false,
    val sideTag: String = "A"
) {
    val artworkUrl: String get() = artworkUrlFor(pokemonId, shiny = false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny = shiny)

    val rawSpeed: Int = MainlineMechanics.calculateStats(
        base = StatsBlock(spe = baseSpeed),
        ivs = StatsBlock(spe = speedIv),
        evs = StatsBlock(spe = speedEv),
        level = level,
        nature = nature,
        pokemonId = pokemonId
    ).spe

    val effectiveSpeed: Int
        get() = MainlineMechanics.calculateEffectiveSpeed(
            rawSpeed = rawSpeed,
            stage = stage,
            heldItem = if (hasChoiceScarf) HeldItem.CHOICE_SCARF else HeldItem.NONE,
            isParalyzed = isParalyzed,
            hasTailwind = hasTailwind
        )
}

fun String.toDisplayTitle(): String =
    split('-', '_')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.lowercase().replaceFirstChar { it.titlecase() }
        }
