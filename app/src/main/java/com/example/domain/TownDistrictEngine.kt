package com.example.domain

import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Deterministic climate- and level-scaled Gym Challenge generated for any Atlas town pin.
 */
data class TownGymBlueprint(
    val leaderName: String,
    val leaderTitle: String,
    val specialtyType: PokeType,
    val prizeDollars: Int,
    val badgeId: String,
    val badgeTitle: String,
    val roster: List<LeaderPokemonSlot>
)

/**
 * Live ferry/bridge/rail route derived directly from the world's region link graph.
 */
data class HarborRouteInfo(
    val destinationRegionId: String,
    val destinationName: String,
    val linkType: String,
    val voyageLabel: String
)

object TownDistrictEngine {

    private val LEADER_NAMES_BY_TYPE: Map<PokeType, List<String>> = mapOf(
        PokeType.NORMAL to listOf("Clara", "Liam", "Bram"),
        PokeType.FIRE to listOf("Kenji", "Marco", "Rita"),
        PokeType.WATER to listOf("Nora", "Kai", "Sam"),
        PokeType.ELECTRIC to listOf("Tessa", "Leo", "Max"),
        PokeType.GRASS to listOf("Hana", "Mina", "Ben"),
        PokeType.ICE to listOf("Yuki", "Claire", "Dan"),
        PokeType.FIGHTING to listOf("Koji", "Dara", "Rory"),
        PokeType.POISON to listOf("Sera", "Vance", "Mila"),
        PokeType.GROUND to listOf("Taro", "Cole", "Omar"),
        PokeType.FLYING to listOf("Sora", "Maya", "Kate"),
        PokeType.PSYCHIC to listOf("Iris", "Noel", "Talia"),
        PokeType.BUG to listOf("Milo", "Faye", "Nico"),
        PokeType.ROCK to listOf("Grant", "Ken", "Tess"),
        PokeType.GHOST to listOf("Mora", "Ezra", "Lina"),
        PokeType.DRAGON to listOf("Ren", "Lucia", "Gavin"),
        PokeType.DARK to listOf("Nadia", "Devon", "Riku"),
        PokeType.STEEL to listOf("Owen", "Maren", "Tom"),
        PokeType.FAIRY to listOf("Elin", "Ayla", "Theo")
    )

    private val FALLBACK_POOL_BY_TYPE: Map<PokeType, List<Pair<Int, String>>> = mapOf(
        PokeType.NORMAL to listOf(133 to "Eevee", 143 to "Snorlax", 216 to "Teddiursa", 300 to "Skitty", 427 to "Buneary"),
        PokeType.FIRE to listOf(4 to "Charmander", 58 to "Growlithe", 155 to "Cyndaquil", 255 to "Torchic", 322 to "Numel"),
        PokeType.WATER to listOf(7 to "Squirtle", 120 to "Staryu", 131 to "Lapras", 258 to "Mudkip", 393 to "Piplup"),
        PokeType.ELECTRIC to listOf(25 to "Pikachu", 81 to "Magnemite", 100 to "Voltorb", 179 to "Mareep", 403 to "Shinx"),
        PokeType.GRASS to listOf(1 to "Bulbasaur", 43 to "Oddish", 152 to "Chikorita", 252 to "Treecko", 387 to "Turtwig"),
        PokeType.ICE to listOf(86 to "Seel", 131 to "Lapras", 215 to "Sneasel", 220 to "Swinub", 361 to "Snorunt"),
        PokeType.FIGHTING to listOf(56 to "Mankey", 66 to "Machop", 236 to "Tyrogue", 296 to "Makuhita", 447 to "Riolu"),
        PokeType.POISON to listOf(23 to "Ekans", 41 to "Zubat", 88 to "Grimer", 109 to "Koffing", 453 to "Croagunk"),
        PokeType.GROUND to listOf(27 to "Sandshrew", 104 to "Cubone", 328 to "Trapinch", 343 to "Baltoy", 449 to "Hippopotas"),
        PokeType.FLYING to listOf(16 to "Pidgey", 21 to "Spearow", 163 to "Hoothoot", 276 to "Taillow", 396 to "Starly"),
        PokeType.PSYCHIC to listOf(63 to "Abra", 79 to "Slowpoke", 177 to "Natu", 280 to "Ralts", 436 to "Bronzor"),
        PokeType.BUG to listOf(123 to "Scyther", 127 to "Pinsir", 214 to "Heracross", 290 to "Nincada", 401 to "Kricketot"),
        PokeType.ROCK to listOf(74 to "Geodude", 95 to "Onix", 246 to "Larvitar", 304 to "Aron", 408 to "Cranidos"),
        PokeType.GHOST to listOf(92 to "Gastly", 200 to "Misdreavus", 353 to "Shuppet", 355 to "Duskull", 425 to "Drifloon"),
        PokeType.DRAGON to listOf(147 to "Dratini", 329 to "Vibrava", 333 to "Swablu", 371 to "Bagon", 443 to "Gible"),
        PokeType.DARK to listOf(197 to "Umbreon", 198 to "Murkrow", 215 to "Sneasel", 228 to "Houndour", 261 to "Poochyena"),
        PokeType.STEEL to listOf(81 to "Magnemite", 205 to "Forretress", 227 to "Skarmory", 304 to "Aron", 436 to "Bronzor"),
        PokeType.FAIRY to listOf(35 to "Clefairy", 39 to "Jigglypuff", 175 to "Togepi", 209 to "Snubbull", 280 to "Ralts")
    )

    private fun specialtyForClimate(climate: RegionClimateBias, seed: Long): PokeType {
        val candidates = when (climate) {
            RegionClimateBias.TEMPERATE -> listOf(PokeType.GRASS, PokeType.FLYING, PokeType.ELECTRIC)
            RegionClimateBias.TROPICAL -> listOf(PokeType.GRASS, PokeType.WATER, PokeType.DRAGON)
            RegionClimateBias.ARID -> listOf(PokeType.GROUND, PokeType.ROCK, PokeType.FIRE)
            RegionClimateBias.ALPINE -> listOf(PokeType.ICE, PokeType.STEEL, PokeType.FLYING)
            RegionClimateBias.VOLCANIC -> listOf(PokeType.FIRE, PokeType.ROCK, PokeType.DARK)
            RegionClimateBias.ARCHIPELAGO -> listOf(PokeType.WATER, PokeType.ELECTRIC, PokeType.FLYING)
        }
        val idx = ((seed ushr 3) and 0x7FFFFFFFL).toInt() % candidates.size
        return candidates[idx]
    }

    /**
     * Generates a deterministic, climate-themed, level-scaled Gym Challenge roster for [pin] in [region].
     * Uses [allPokemon] when available so species match the user's loaded offline Pokédex.
     */
    fun buildTownGym(
        worldSeed: Long,
        region: TtrpgRegion,
        pin: TtrpgPin,
        allPokemon: List<PokemonSummary>
    ): TownGymBlueprint {
        val seed = worldSeed xor (pin.id.hashCode().toLong() * 31L) xor (region.id.hashCode().toLong() * 17L)
        val rng = Random(seed)
        val dossier = pin.dossier
        val specialty = pin.specialtyType ?: specialtyForClimate(region.climate, seed)
        val names = LEADER_NAMES_BY_TYPE[specialty] ?: listOf("Kenji", "Nora", "Sam")
        val leaderName = dossier?.leaderName?.takeIf { it.isNotBlank() } ?: names[rng.nextInt(names.size)]

        val avgLevel = (if (pin.recommendedLevel > 0) pin.recommendedLevel else (region.minLevel + region.maxLevel) / 2)
            .coerceIn(8, 85)
        val teamSize = when {
            avgLevel >= 45 -> 4
            avgLevel >= 24 -> 3
            else -> 2
        }

        val restricted = PokemonEcologyEngine.legendaryAndMythicalIds
        val dossierTeam = dossier?.leaderTeam?.filter { it.pokemonId !in restricted }.orEmpty()
        val roster: List<LeaderPokemonSlot> = if (dossierTeam.isNotEmpty()) {
            dossierTeam
        } else {
            val matchingDex = allPokemon.filter {
                it.id !in restricted && specialty in it.types && it.bst in 240..540
            }
            val pool: List<Pair<Int, String>> = if (matchingDex.size >= teamSize) {
                matchingDex.shuffled(rng).take(teamSize).map { it.id to it.displayName }
            } else {
                (FALLBACK_POOL_BY_TYPE[specialty] ?: FALLBACK_POOL_BY_TYPE[PokeType.ELECTRIC].orEmpty())
                    .filter { (id, _) -> id !in restricted }
                    .ifEmpty { FALLBACK_POOL_BY_TYPE.values.firstOrNull().orEmpty() }
                    .shuffled(rng)
                    .take(teamSize)
            }
            pool.mapIndexed { idx, (id, name) ->
                val isAce = idx == pool.lastIndex
                val lv = (avgLevel - (pool.lastIndex - idx) * 2 + if (isAce) 2 else 0).coerceIn(5, 100)
                LeaderPokemonSlot(
                    pokemonId = id,
                    displayName = name,
                    level = lv,
                    role = if (isAce) "Ace" else if (idx == 0) "Lead" else "Support"
                )
            }
        }

        val badgeTitle = dossier?.badgeName?.takeIf { it.isNotBlank() }
            ?: "${specialty.displayName} Crest (${pin.title.take(16)})"
        val badgeId = "town_gym_${pin.id}"
        val leaderTitle = dossier?.leaderTitle?.takeIf { it.isNotBlank() }
            ?: "$leaderName · ${pin.title} Gym"
        val prize = (600 + avgLevel * 35 + roster.size * 150).coerceIn(600, 6500)

        return TownGymBlueprint(
            leaderName = leaderName,
            leaderTitle = leaderTitle,
            specialtyType = specialty,
            prizeDollars = prize,
            badgeId = badgeId,
            badgeTitle = badgeTitle,
            roster = roster
        )
    }

    /**
     * Resolves real ferry/rail/bridge destinations connected to [regionId] in [world].
     */
    fun buildHarborRoutes(world: TtrpgWorld, regionId: String): List<HarborRouteInfo> {
        val origin = world.regions.firstOrNull { it.id == regionId } ?: return emptyList()
        val byId = world.regions.associateBy { it.id }
        val seen = HashSet<String>()
        val out = ArrayList<HarborRouteInfo>()
        world.links.forEach { link ->
            val targetId = when (regionId) {
                link.fromRegionId -> link.toRegionId
                link.toRegionId -> link.fromRegionId
                else -> return@forEach
            }
            if (!seen.add(targetId)) return@forEach
            val dest = byId[targetId] ?: return@forEach
            val dist = hypot((dest.atlasX - origin.atlasX).toDouble(), (dest.atlasY - origin.atlasY).toDouble())
            val hours = (dist * 18.0).roundToInt().coerceIn(2, 36)
            out.add(
                HarborRouteInfo(
                    destinationRegionId = dest.id,
                    destinationName = dest.name,
                    linkType = link.linkType,
                    voyageLabel = "~${hours}h via ${link.linkType}"
                )
            )
        }
        return out
    }

    data class SeasonalMartBargain(
        val itemName: String,
        val originalPrice: Int,
        val salePrice: Int,
        val tag: String
    )

    data class RivalEncounterBlueprint(
        val rivalName: String,
        val title: String,
        val quote: String,
        val prizeDollars: Int,
        val roster: List<LeaderPokemonSlot>
    )

    fun districtPersonality(pin: TtrpgPin, seed: Long): String {
        val traits = listOf(
            "Lantern-lit streets bustling with trainers swapping battle stories.",
            "Sea-salted air carries bell chimes from the harbor watchtower.",
            "Terraced wooden roofs overlook flower boxes and quiet tea stalls.",
            "Stone arches hold brass plaques honoring past League champions.",
            "Smoky smithy lanterns and berry carts crowd the central square.",
            "Wind-spinning weather vanes clatter above the old clock plaza."
        )
        val idx = ((seed xor pin.id.hashCode().toLong()).toInt() and 0x7FFFFFFF) % traits.size
        return traits[idx]
    }

    fun seasonalBargain(season: WorldSeason, isFestival: Boolean): SeasonalMartBargain {
        val base = when (season) {
            WorldSeason.SPRING -> Triple("Great Ball", 600, "SPRING")
            WorldSeason.SUMMER -> Triple("Super Potion", 700, "SUMMER")
            WorldSeason.AUTUMN -> Triple("Escape Rope", 550, "HARVEST")
            WorldSeason.WINTER -> Triple("Revive", 2000, "WINTER")
        }
        val discount = if (isFestival) 0.75f else 0.85f
        val sale = (base.second * discount).roundToInt().coerceAtLeast(100)
        return SeasonalMartBargain(base.first, base.second, sale, if (isFestival) "FESTIVAL -25%" else "${base.third} -15%")
    }

    fun buildRivalEncounter(
        worldSeed: Long,
        region: TtrpgRegion,
        badgesEarned: Int,
        allPokemon: List<PokemonSummary>,
        arcStage: Int = 0
    ): RivalEncounterBlueprint {
        val stage = arcStage.coerceAtLeast(0)
        // Decouple rival identity from arcStage so the Rival keeps the same name across Acts 1, 2, 3+.
        val nameRng = Random(worldSeed xor (region.id.hashCode().toLong() * 53L) xor 0xB17A1L)
        val rng = Random(worldSeed xor (region.id.hashCode().toLong() * 53L) xor 0xB17A1L xor (stage.toLong() * 997L))
        val names = listOf("Kieran", "Sable", "Rowan", "Toby", "Vera", "Hollis")
        val rivalName = names[nameRng.nextInt(names.size)]
        val lv = (region.minLevel + 4 + badgesEarned * 3 + stage * 4).coerceIn(10, 96)
        val size = when {
            stage >= 3 || lv >= 52 -> 5
            stage >= 1 || lv >= 38 -> 4
            lv >= 24 -> 3
            else -> 2
        }
        val restricted = PokemonEcologyEngine.legendaryAndMythicalIds
        val pool = allPokemon.filter { it.id !in restricted && it.bst in 320..560 }.ifEmpty {
            listOf(
                PokemonSummary(133, "eevee", "Eevee", listOf(PokeType.NORMAL), bst = 325),
                PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
                PokemonSummary(59, "arcanine", "Arcanine", listOf(PokeType.FIRE), bst = 555),
                PokemonSummary(94, "gengar", "Gengar", listOf(PokeType.GHOST, PokeType.POISON), bst = 500)
            )
        }
        val picks = pool.shuffled(rng).take(size)
        val roster = picks.mapIndexed { idx, p ->
            LeaderPokemonSlot(
                pokemonId = p.id,
                displayName = p.displayName,
                level = (lv - (picks.lastIndex - idx) * 2 + if (idx == picks.lastIndex) 2 else 0).coerceIn(6, 100),
                role = if (idx == picks.lastIndex) "Ace" else "Lead"
            )
        }
        val quote = when {
            stage >= 3 -> "One final clash—no holding back this time!"
            stage >= 1 || badgesEarned >= 3 -> "You kept pace all this way—let's settle it right here!"
            else -> "Just passed through the next route. Show me what you've got!"
        }
        return RivalEncounterBlueprint(
            rivalName = rivalName,
            title = if (stage > 0) "Rival $rivalName (Act ${stage + 1})" else "Rival $rivalName",
            quote = quote,
            prizeDollars = (800 + lv * 40 + stage * 250).coerceIn(900, 9500),
            roster = roster
        )
    }
}
