package com.example.domain

import kotlin.math.abs
import kotlin.random.Random

/**
 * Deterministic roaming wild Pokémon sprite rendered on the World Atlas canvas.
 */
data class AtlasWildEntity(
    val entityId: String,
    val speciesId: Int,
    val speciesName: String,
    val level: Int,
    val x: Float,
    val y: Float,
    val isShiny: Boolean,
    val biomeLabel: String,
    val phaseOffset: Float
)

/**
 * Deterministic route trainer NPC patrolling between settlements on the World Atlas.
 */
data class AtlasTrainerEntity(
    val trainerId: String,
    val name: String,
    val trainerClass: String,
    val quote: String,
    val x: Float,
    val y: Float,
    val baseLevel: Int,
    val scaledLevel: Int,
    val prizeDollars: Int,
    val rosterSpeciesIds: List<Int>,
    val defeated: Boolean
)

data class AtlasVisibleEntities(
    val wild: List<AtlasWildEntity> = emptyList(),
    val trainers: List<AtlasTrainerEntity> = emptyList()
)

/**
 * Pure-Kotlin viewport-culled entity generator for a living World Atlas.
 * Produces stable deterministic wild sprites and route trainers per region seed
 * with hard caps so rendering stays smooth on mid-range hardware.
 */
object AtlasEntityEngine {

    private val TRAINER_CLASSES = listOf(
        "Ace Trainer", "Ranger", "Hiker", "Bug Catcher", "Lass",
        "Youngster", "Hex Maniac", "Swimmer", "Blackbelt", "Vet"
    )
    private val TRAINER_NAMES = listOf(
        "Rowan", "Mira", "Talen", "Sera", "Kade", "Nori",
        "Juno", "Bram", "Vela", "Oren", "Linnea", "Dex"
    )
    private val TRAINER_QUOTES = listOf(
        "Our eyes met on the road—time to battle!",
        "These cliffs forge tough teams. Show me yours!",
        "I've been scouting this route since sunrise.",
        "Careful, my lead knows how to read switches."
    )
    private val WILD_POOL: List<Pair<Int, String>> = listOf(
        16 to "Pidgey", 19 to "Rattata", 25 to "Pikachu", 37 to "Vulpix",
        43 to "Oddish", 54 to "Psyduck", 58 to "Growlithe", 66 to "Machop",
        74 to "Geodude", 77 to "Ponyta", 92 to "Gastly", 129 to "Magikarp",
        133 to "Eevee", 179 to "Mareep", 215 to "Sneasel", 228 to "Houndour",
        280 to "Ralts", 304 to "Aron", 359 to "Absol", 396 to "Starly",
        403 to "Shinx", 447 to "Riolu", 551 to "Sandile", 661 to "Fletchling",
        744 to "Rockruff", 821 to "Rookidee", 906 to "Sprigatito", 935 to "Charcadet"
    )

    fun generateVisibleEntities(
        regionId: String,
        seed: Long,
        pins: List<TtrpgPin>,
        defeatedTrainerIds: Set<String>,
        difficulty: CampaignDifficulty,
        minX: Float = 0f,
        maxX: Float = 1f,
        minY: Float = 0f,
        maxY: Float = 1f,
        zoom: Float = 1f,
        maxWild: Int = 14,
        maxTrainers: Int = 8,
        tickBucket: Long = 0L,
        mapWidth: Int = 64,
        mapHeight: Int = 64
    ): AtlasVisibleEntities {
        // Hide clutter when zoomed far out to the full regional overview.
        if (zoom < 1.15f) return AtlasVisibleEntities()

        val rng = Random(seed xor regionId.hashCode().toLong())
        val basePartyLv = (pins.size * 3 + 10).coerceIn(6, 65)
        val mw = mapWidth.coerceAtLeast(1).toFloat()
        val mh = mapHeight.coerceAtLeast(1).toFloat()

        val wildAll = mutableListOf<AtlasWildEntity>()
        val totalWild = 28
        for (i in 0 until totalWild) {
            val baseX = (rng.nextFloat() * 0.84f + 0.08f)
            val baseY = (rng.nextFloat() * 0.84f + 0.08f)
            val driftPhase = (tickBucket + i * 3L) * 0.19f
            val x = (baseX + kotlin.math.sin(driftPhase.toDouble()).toFloat() * 0.014f).coerceIn(0.05f, 0.95f)
            val y = (baseY + kotlin.math.cos(driftPhase.toDouble() * 0.8).toFloat() * 0.012f).coerceIn(0.05f, 0.95f)
            val (spId, spName) = WILD_POOL[abs(rng.nextInt()) % WILD_POOL.size]
            val shiny = (abs(rng.nextInt()) % 128) == 0
            val lv = (basePartyLv - 4 + abs(rng.nextInt()) % 9).coerceIn(2, 95)
            wildAll.add(
                AtlasWildEntity(
                    entityId = "wild_${regionId}_$i",
                    speciesId = spId,
                    speciesName = spName,
                    level = lv,
                    x = x,
                    y = y,
                    isShiny = shiny,
                    biomeLabel = "Route Sector ${i % 6 + 1}",
                    phaseOffset = (i % 7) * 0.45f
                )
            )
        }

        val trainerAll = mutableListOf<AtlasTrainerEntity>()
        val anchors = pins.filter {
            it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.GYM || it.category == TtrpgPinCategory.DUNGEON
        }
        val trainerCount = (anchors.size + 4).coerceIn(5, 14)
        for (i in 0 until trainerCount) {
            val tx: Float
            val ty: Float
            if (anchors.size >= 2) {
                val a = anchors[i % anchors.size]
                val b = anchors[(i + 1) % anchors.size]
                val ax = (a.tileX / mw).coerceIn(0.04f, 0.96f)
                val ay = (a.tileY / mh).coerceIn(0.04f, 0.96f)
                val bx = (b.tileX / mw).coerceIn(0.04f, 0.96f)
                val by = (b.tileY / mh).coerceIn(0.04f, 0.96f)
                val t = 0.25f + (rng.nextFloat() * 0.5f)
                tx = (ax + (bx - ax) * t + (rng.nextFloat() - 0.5f) * 0.05f).coerceIn(0.06f, 0.94f)
                ty = (ay + (by - ay) * t + (rng.nextFloat() - 0.5f) * 0.05f).coerceIn(0.06f, 0.94f)
            } else {
                tx = (rng.nextFloat() * 0.8f + 0.1f).coerceIn(0.08f, 0.92f)
                ty = (rng.nextFloat() * 0.8f + 0.1f).coerceIn(0.08f, 0.92f)
            }
            val id = "trainer_${regionId}_$i"
            val tClass = TRAINER_CLASSES[abs(rng.nextInt()) % TRAINER_CLASSES.size]
            val tName = TRAINER_NAMES[abs(rng.nextInt()) % TRAINER_NAMES.size]
            val rawLv = (basePartyLv + (i % 5) * 2 - 2).coerceIn(5, 85)
            val scaledLv = NuzlockeEnforcementEngine.scaleEnemyLevel(rawLv, difficulty)
            val teamSize = if (difficulty == CampaignDifficulty.HARDCORE) 3 else 2 + (i % 2)
            val roster = (0 until teamSize).map { WILD_POOL[abs(rng.nextInt()) % WILD_POOL.size].first }
            val prize = NuzlockeEnforcementEngine.scalePayout(180 + scaledLv * 24, difficulty)
            trainerAll.add(
                AtlasTrainerEntity(
                    trainerId = id,
                    name = tName,
                    trainerClass = tClass,
                    quote = TRAINER_QUOTES[i % TRAINER_QUOTES.size],
                    x = tx,
                    y = ty,
                    baseLevel = rawLv,
                    scaledLevel = scaledLv,
                    prizeDollars = prize,
                    rosterSpeciesIds = roster,
                    defeated = id in defeatedTrainerIds
                )
            )
        }

        val pad = 0.04f
        val visibleWild = wildAll.filter {
            it.x in (minX - pad)..(maxX + pad) && it.y in (minY - pad)..(maxY + pad)
        }.take(maxWild)

        val visibleTrainers = trainerAll.filter {
            it.x in (minX - pad)..(maxX + pad) && it.y in (minY - pad)..(maxY + pad)
        }.take(maxTrainers)

        return AtlasVisibleEntities(wild = visibleWild, trainers = visibleTrainers)
    }
}
