package com.example.domain

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pure Kotlin (zero Android imports) Named Natural Wonders & Landmark Engine.
 *
 * Deterministically inspects a region's actual terrain (peaks, volcanic calderas,
 * waterfall drops, inland lakes, dry canyons, coastal cliffs) to produce 2–4 evocative
 * named natural wonders with zero extra database storage required.
 */
enum class NaturalWonderKind(
    val label: String,
    val code: String,
    val colorArgb: Long,
    val bonusText: String
) {
    VOLCANIC_CALDERA("Caldera Rim", "CLD", 0xFFEA580C, "Fire/Rock spawn surge · +10% rare"),
    TWIN_FALLS("Great Falls", "WFL", 0xFF06B6D4, "Freshwater surge · Heals 10 HP/rest"),
    MIRROR_TARN("Mirror Tarn", "TRN", 0xFF38BDF8, "Calm lake · Rare Water/Psychic boost"),
    ALPINE_CREST("Sky Crest", "CRS", 0xFFE2E8F0, "Sky Route updraft · Ice/Flying peak"),
    SUNLESS_GORGE("Deep Gorge", "GRG", 0xFFA16207, "Echo canyon · Dragon/Ground fossils"),
    WHISPER_GROVE("Ancient Grove", "GRV", 0xFF22C55E, "Old-growth canopy · Berry forage ×2"),
    TIDEBREAK_CAPE("Storm Cape", "CPE", 0xFF2563EB, "Sea cliff beacon · Electric storm boost")
}

data class NaturalWonder(
    val id: String,
    val regionId: String,
    val kind: NaturalWonderKind,
    val name: String,
    val lore: String,
    val tileX: Int,
    val tileY: Int,
    val elevation: Int,
    val recommendedLevel: Int
)

object NaturalWonderEngine {

    private val namesByKind: Map<NaturalWonderKind, List<String>> = mapOf(
        NaturalWonderKind.VOLCANIC_CALDERA to listOf("Ash Basin Rim", "Ember Bowl", "Cinder Crown", "Brimstone Well"),
        NaturalWonderKind.TWIN_FALLS to listOf("Silver Falls", "Misty Drop", "Cascade Gorge", "Twin Ribbon Falls"),
        NaturalWonderKind.MIRROR_TARN to listOf("Mirror Tarn", "Clearlight Pool", "Stillwater Basin", "Skyglass Lake"),
        NaturalWonderKind.ALPINE_CREST to listOf("Cloudline Crest", "Frost Needle", "Whitehorn Peak", "Highwatch Ridge"),
        NaturalWonderKind.SUNLESS_GORGE to listOf("Redrock Gorge", "Echo Canyon", "Splitstone Pass", "Dustwind Cut"),
        NaturalWonderKind.WHISPER_GROVE to listOf("Mosswood Heart", "Cedar Canopy", "Old Fern Grove", "Sunbeam Woods"),
        NaturalWonderKind.TIDEBREAK_CAPE to listOf("Tidebreak Point", "Galehorn Cape", "Saltcliff Overlook", "Spraycrest Bluff")
    )

    private val loreByKind: Map<NaturalWonderKind, String> = mapOf(
        NaturalWonderKind.VOLCANIC_CALDERA to "A steep volcanic rim radiating steady warmth after dusk.",
        NaturalWonderKind.TWIN_FALLS to "River water plunges over a sheer stone ledge into foaming mist.",
        NaturalWonderKind.MIRROR_TARN to "A sheltered inland lake so calm it mirrors passing clouds.",
        NaturalWonderKind.ALPINE_CREST to "Thin alpine air carries updrafts straight toward the Sky Routes.",
        NaturalWonderKind.SUNLESS_GORGE to "Wind-carved canyon walls hide layered fossil veins below.",
        NaturalWonderKind.WHISPER_GROVE to "Dense old-growth trees shelter rare foraging berries year-round.",
        NaturalWonderKind.TIDEBREAK_CAPE to "A windswept headland battered by surf and rolling sea storms."
    )

    /** Discovers 2–4 terrain-authentic Natural Wonders inside [region] deterministically. */
    fun discoverWonders(region: TtrpgRegion): List<NaturalWonder> {
        val w = region.width
        val h = region.height
        if (w < 12 || h < 12) return emptyList()

        val minSep = (minOf(w, h) * 0.22).coerceAtLeast(6.0)
        val picks = ArrayList<NaturalWonder>(4)
        val usedKinds = HashSet<NaturalWonderKind>()
        var seq = 0

        fun tryAdd(kind: NaturalWonderKind, x: Int, y: Int, elev: Int): Boolean {
            if (kind in usedKinds) return false
            if (picks.any { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) < minSep }) return false
            val names = namesByKind.getValue(kind)
            val hash = (region.seed xor (x * 73856093L) xor (y * 19349663L)).toInt() and 0x7FFFFFFF
            val title = names[hash % names.size]
            val ratio = (elev / 100f).coerceIn(0f, 1f)
            val lv = (region.minLevel + (region.maxLevel - region.minLevel) * (0.45f + ratio * 0.45f)).toInt()
                .coerceIn(region.minLevel, region.maxLevel)
            picks.add(
                NaturalWonder(
                    id = "wonder_${region.id}_${seq++}",
                    regionId = region.id,
                    kind = kind,
                    name = title,
                    lore = loreByKind.getValue(kind),
                    tileX = x,
                    tileY = y,
                    elevation = elev,
                    recommendedLevel = lv
                )
            )
            usedKinds.add(kind)
            return true
        }

        // Single fast strided scan for best candidate coordinate of each wonder kind
        val step = if (w * h > 7000) 2 else 1
        var bestFall: Triple<Int, Int, Int>? = null
        var bestFallDrop = -1
        var bestPeak: Triple<Int, Int, Int>? = null
        var bestCaldera: Triple<Int, Int, Int>? = null
        var bestLake: Triple<Int, Int, Int>? = null
        var bestCanyon: Triple<Int, Int, Int>? = null
        var bestGrove: Triple<Int, Int, Int>? = null
        var bestCape: Triple<Int, Int, Int>? = null

        for (y in 2 until h - 2 step step) {
            for (x in 2 until w - 2 step step) {
                val b = region.biomeAt(x, y)
                val e = region.elevationAt(x, y)
                val riv = region.riverAt(x, y)

                val nElev = region.elevationAt(x, y - 1)
                val sElev = region.elevationAt(x, y + 1)
                val wElev = region.elevationAt(x - 1, y)
                val eElev = region.elevationAt(x + 1, y)
                val maxDrop = maxOf(e - nElev, e - sElev, e - wElev, e - eElev)

                if (riv > 0 && maxDrop >= 9) {
                    if (bestFall == null || maxDrop > bestFallDrop) {
                        bestFall = Triple(x, y, e)
                        bestFallDrop = maxDrop
                    }
                }
                if (b == TtrpgBiome.VOLCANIC_CALDERA && (bestCaldera == null || e > bestCaldera.third)) {
                    bestCaldera = Triple(x, y, e)
                }
                if ((b == TtrpgBiome.SNOW_ALPINE || b == TtrpgBiome.MOUNTAIN_PEAK) && (bestPeak == null || e > bestPeak.third)) {
                    bestPeak = Triple(x, y, e)
                }
                if (b == TtrpgBiome.FRESHWATER_LAKE && bestLake == null) {
                    bestLake = Triple(x, y, e)
                }
                if ((b == TtrpgBiome.BADLANDS_CANYON || b == TtrpgBiome.DESERT_DUNES) && (bestCanyon == null || e > bestCanyon.third)) {
                    bestCanyon = Triple(x, y, e)
                }
                if ((b == TtrpgBiome.JUNGLE || b == TtrpgBiome.TEMPERATE_FOREST) && (bestGrove == null || e > bestGrove.third)) {
                    bestGrove = Triple(x, y, e)
                }
                val touchesWater = region.biomeAt(x, y - 1).isWater ||
                    region.biomeAt(x, y + 1).isWater ||
                    region.biomeAt(x - 1, y).isWater ||
                    region.biomeAt(x + 1, y).isWater
                if (b == TtrpgBiome.BEACH_COAST || (!b.isWater && touchesWater && e >= 34)) {
                    if (bestCape == null || e > bestCape.third) {
                        bestCape = Triple(x, y, e)
                    }
                }
            }
        }

        val ordered = listOf(
            NaturalWonderKind.VOLCANIC_CALDERA to bestCaldera,
            NaturalWonderKind.TWIN_FALLS to bestFall,
            NaturalWonderKind.MIRROR_TARN to bestLake,
            NaturalWonderKind.ALPINE_CREST to bestPeak,
            NaturalWonderKind.SUNLESS_GORGE to bestCanyon,
            NaturalWonderKind.WHISPER_GROVE to bestGrove,
            NaturalWonderKind.TIDEBREAK_CAPE to bestCape
        )
        for ((kind, triple) in ordered) {
            if (picks.size >= 4) break
            if (triple != null) tryAdd(kind, triple.first, triple.second, triple.third)
        }
        return picks
    }

    /** Returns the wonder near (tileX, tileY) within [tolerance] tiles, if any. */
    fun wonderAt(wonders: List<NaturalWonder>, tileX: Int, tileY: Int, tolerance: Int = 1): NaturalWonder? =
        wonders.firstOrNull { abs(it.tileX - tileX) <= tolerance && abs(it.tileY - tileY) <= tolerance }
}
