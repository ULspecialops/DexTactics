package com.example.domain

/**
 * Pure Kotlin Connected Biome Habitat Zone Engine.
 *
 * Groups contiguous same-biome tiles into named ecological territories (splitting giant
 * continents into balanced sectors via bounded BFS) so nearby tiles naturally share
 * coherent Common / Uncommon / Rare wild Pokémon rosters instead of re-rolling every square.
 *
 * Strict rule: Legendary and Mythical species are NEVER included in any HabitatZone roster.
 */
data class HabitatZone(
    val id: Int,
    val name: String,
    val biome: TtrpgBiome,
    val tileCount: Int,
    val centroidX: Float,
    val centroidY: Float,
    val commonRoster: List<PokemonSummary>,
    val uncommonRoster: List<PokemonSummary>,
    val rareRoster: List<PokemonSummary>,
    val neighborIds: Set<Int>,
    val microClimate: ZoneMicroClimate? = null,
    val foodChain: FoodChainSummary? = null,
    val warnings: List<String> = emptyList()
) {
    val allSpeciesIds: Set<Int> by lazy {
        val out = HashSet<Int>(commonRoster.size + uncommonRoster.size + rareRoster.size)
        commonRoster.forEach { out.add(it.id) }
        uncommonRoster.forEach { out.add(it.id) }
        rareRoster.forEach { out.add(it.id) }
        out
    }
}

class RegionEcologyMap(
    val width: Int,
    val height: Int,
    val zoneIndexByTile: IntArray,
    val zones: List<HabitatZone>,
    /** Pre-packed tile-coordinate boundary edges [x0, y0, x1, y1, ...] between distinct zones. */
    val boundarySegments: FloatArray,
    val migrationCorridors: List<MigrationCorridor> = emptyList(),
    /** Pre-packed tile-coordinate migration links [x0, y0, x1, y1, ...] for zero-alloc overlay draw. */
    val migrationSegments: FloatArray = FloatArray(0),
    val profileCache: Map<Int, SpeciesProfile> = emptyMap()
) {
    fun zoneIdAt(x: Int, y: Int): Int {
        if (x !in 0 until width || y !in 0 until height) return -1
        return zoneIndexByTile[y * width + x]
    }

    fun zoneAt(x: Int, y: Int): HabitatZone? {
        val id = zoneIdAt(x, y)
        return zones.getOrNull(id)
    }

    fun neighborZones(zoneId: Int): List<HabitatZone> {
        val z = zones.getOrNull(zoneId) ?: return emptyList()
        return z.neighborIds.mapNotNull { zones.getOrNull(it) }
    }

    /** Returns true if any cardinal neighbor belongs to a different biome zone. */
    fun isBiomeBorder(x: Int, y: Int): Boolean {
        val self = zoneAt(x, y) ?: return false
        for (i in 0..3) {
            val nb = zoneAt(x + CARDINAL_DX[i], y + CARDINAL_DY[i]) ?: continue
            if (nb.id != self.id && nb.biome != self.biome) return true
        }
        return false
    }

    /** Finds a neighboring zone that shares water/land compatibility for gentle species spillover. */
    fun compatibleBorderNeighbor(x: Int, y: Int): HabitatZone? {
        val self = zoneAt(x, y) ?: return null
        for (i in 0..3) {
            val nb = zoneAt(x + CARDINAL_DX[i], y + CARDINAL_DY[i]) ?: continue
            if (nb.id != self.id && nb.biome.isWater == self.biome.isWater) return nb
        }
        return null
    }

    companion object {
        private val CARDINAL_DX = intArrayOf(1, -1, 0, 0)
        private val CARDINAL_DY = intArrayOf(0, 0, 1, -1)
    }
}

object HabitatZoneEngine {

    private val lock = Any()
    private val cache = LinkedHashMap<String, RegionEcologyMap>(8, 0.75f, true)
    private const val MAX_CACHED_REGIONS = 8

    fun clearCache() {
        synchronized(lock) { cache.clear() }
    }

    fun invalidateRegion(regionId: String) {
        val prefix = "${regionId}_"
        synchronized(lock) {
            cache.keys.removeAll { it.startsWith(prefix) }
        }
    }

    private fun sampledTerrainHash(region: TtrpgRegion): Int {
        val len = region.biomes.size
        if (len == 0) return 0
        val step = (len / 128).coerceAtLeast(1)
        var h = len
        var i = 0
        while (i < len) {
            h = 31 * h + region.biomes[i].toInt()
            if (i < region.rivers.size) {
                h = 31 * h + region.rivers[i].toInt()
            }
            i += step
        }
        val last = len - 1
        h = 31 * h + region.biomes[last].toInt()
        if (last < region.rivers.size) {
            h = 31 * h + region.rivers[last].toInt()
        }
        return h
    }

    private fun settlementAnchorHash(regionId: String, regionPins: List<TtrpgPin>): Int {
        if (regionPins.isEmpty()) return 0
        var h = 0
        for (i in regionPins.indices) {
            val p = regionPins[i]
            if (p.regionId != regionId) continue
            if (p.category == TtrpgPinCategory.TOWN || p.category == TtrpgPinCategory.CITY || p.category == TtrpgPinCategory.PORT) {
                h = 31 * h + p.tileX
                h = 31 * h + p.tileY
                h = 31 * h + p.recommendedLevel
                h = 31 * h + p.category.ordinal
            }
        }
        return h
    }

    fun getOrBuild(
        region: TtrpgRegion,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>,
        season: WorldSeason = WorldSeason.SPRING,
        regionPins: List<TtrpgPin> = emptyList()
    ): RegionEcologyMap {
        val terrainHash = sampledTerrainHash(region)
        val anchorHash = settlementAnchorHash(region.id, regionPins)
        val key = "${region.id}_${region.seed}_${region.width}x${region.height}_${allPokemon.size}_${allowedGens.hashCode()}_${season.ordinal}_${terrainHash}_$anchorHash"
        synchronized(lock) {
            cache[key]?.let { return it }
        }
        val built = build(region, allPokemon, allowedGens, season, regionPins)
        synchronized(lock) {
            cache[key] = built
            while (cache.size > MAX_CACHED_REGIONS) {
                val oldest = cache.entries.iterator().next().key
                cache.remove(oldest)
            }
        }
        return built
    }

    /** Builds a deterministic RegionEcologyMap directly (pure Kotlin, JVM-testable). */
    fun build(
        region: TtrpgRegion,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>,
        season: WorldSeason = WorldSeason.SPRING,
        regionPins: List<TtrpgPin> = emptyList()
    ): RegionEcologyMap {
        val w = region.width.coerceAtLeast(1)
        val h = region.height.coerceAtLeast(1)
        val total = w * h
        val zoneIds = IntArray(total) { -1 }
        val maxZoneTiles = (total / 14).coerceIn(36, 130)

        val queue = IntArray(total)
        val rawBiomes = ArrayList<TtrpgBiome>()
        val rawCounts = ArrayList<Int>()
        val rawSumX = ArrayList<Long>()
        val rawSumY = ArrayList<Long>()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val startIdx = y * w + x
                if (zoneIds[startIdx] != -1) continue
                val biome = region.biomeAt(x, y)
                val zId = rawBiomes.size
                var head = 0
                var tail = 0
                var count = 0
                var sx = 0L
                var sy = 0L
                zoneIds[startIdx] = zId
                queue[tail++] = startIdx

                while (head < tail && count < maxZoneTiles) {
                    val cur = queue[head++]
                    val cx = cur % w
                    val cy = cur / w
                    count++
                    sx += cx
                    sy += cy
                    if (count >= maxZoneTiles) break

                    if (cx > 0) {
                        val n = cur - 1
                        if (zoneIds[n] == -1 && region.biomeAt(cx - 1, cy) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cx < w - 1) {
                        val n = cur + 1
                        if (zoneIds[n] == -1 && region.biomeAt(cx + 1, cy) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cy > 0) {
                        val n = cur - w
                        if (zoneIds[n] == -1 && region.biomeAt(cx, cy - 1) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cy < h - 1) {
                        val n = cur + w
                        if (zoneIds[n] == -1 && region.biomeAt(cx, cy + 1) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                }
                // Release any queued-but-uncounted tiles if cap stopped BFS early
                while (head < tail) {
                    val leftover = queue[head++]
                    zoneIds[leftover] = -1
                }
                rawBiomes.add(biome)
                rawCounts.add(count)
                rawSumX.add(sx)
                rawSumY.add(sy)
            }
        }

        // Merge tiny 1–2 tile orphan fragments into a compatible adjacent zone to avoid clutter
        for (i in 0 until total) {
            val zId = zoneIds[i]
            if (zId < 0 || rawCounts[zId] > 2) continue
            val selfWater = rawBiomes[zId].isWater
            val cx = i % w
            val cy = i / w
            var bestNeighbor = -1
            var bestSize = -1
            val candidates = intArrayOf(
                if (cx > 0) zoneIds[i - 1] else -1,
                if (cx < w - 1) zoneIds[i + 1] else -1,
                if (cy > 0) zoneIds[i - w] else -1,
                if (cy < h - 1) zoneIds[i + w] else -1
            )
            for (nb in candidates) {
                if (nb >= 0 && nb != zId && rawBiomes[nb].isWater == selfWater && rawCounts[nb] > bestSize) {
                    bestNeighbor = nb
                    bestSize = rawCounts[nb]
                }
            }
            if (bestNeighbor >= 0) {
                zoneIds[i] = bestNeighbor
            }
        }

        // Compact remaining non-empty zone IDs
        val remap = IntArray(rawBiomes.size) { -1 }
        val finalBiomes = ArrayList<TtrpgBiome>()
        val finalCounts = ArrayList<Int>()
        val finalSumX = ArrayList<Long>()
        val finalSumY = ArrayList<Long>()
        for (i in 0 until total) {
            val old = zoneIds[i]
            var mapped = remap[old]
            if (mapped == -1) {
                mapped = finalBiomes.size
                remap[old] = mapped
                finalBiomes.add(rawBiomes[old])
                finalCounts.add(0)
                finalSumX.add(0L)
                finalSumY.add(0L)
            }
            zoneIds[i] = mapped
            finalCounts[mapped]++
            finalSumX[mapped] += (i % w)
            finalSumY[mapped] += (i / w)
        }

        // Compute zone adjacency graph & pre-packed boundary segments for zero-alloc overlay draw
        val neighborSets = Array(finalBiomes.size) { HashSet<Int>() }
        val segList = ArrayList<Float>(total / 2)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = zoneIds[y * w + x]
                if (x + 1 < w) {
                    val b = zoneIds[y * w + (x + 1)]
                    if (a != b) {
                        neighborSets[a].add(b)
                        neighborSets[b].add(a)
                        val ex = (x + 1).toFloat()
                        segList.add(ex); segList.add(y.toFloat())
                        segList.add(ex); segList.add((y + 1).toFloat())
                    }
                }
                if (y + 1 < h) {
                    val b = zoneIds[(y + 1) * w + x]
                    if (a != b) {
                        neighborSets[a].add(b)
                        neighborSets[b].add(a)
                        val ey = (y + 1).toFloat()
                        segList.add(x.toFloat()); segList.add(ey)
                        segList.add((x + 1).toFloat()); segList.add(ey)
                    }
                }
            }
        }
        val boundaryArr = FloatArray(segList.size)
        for (i in segList.indices) boundaryArr[i] = segList[i]

        // Single-pass O(W*H) BFS coast & freshwater distance fields (ultra-fast even on EPIC 140x96!)
        val waterFields = HabitatThinker.computeSpatialFields(region)
        val nonLegPool = PokemonEcologyEngine.usableNonLegendaryPool(allPokemon, allowedGens)
        val profileCache = HashMap<Int, SpeciesProfile>(nonLegPool.size * 2)
        nonLegPool.forEach { profileCache[it.id] = PokemonTaxonomy.classify(it) }
        val usedNames = HashSet<String>()
        val globalUsage = HashMap<Int, Int>()
        val isIsolatedRegion = region.silhouette == RegionSilhouette.ATOLL_RING ||
            region.silhouette == RegionSilhouette.TWIN_ISLANDS ||
            region.climate == RegionClimateBias.ARCHIPELAGO
        val settlements = regionPins.filter {
            it.regionId == region.id &&
                (it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.CITY)
        }
        val starterPin = settlements.minByOrNull { it.recommendedLevel }
            ?: regionPins.firstOrNull {
                it.regionId == region.id && it.category == TtrpgPinCategory.PORT
            }
        val refX = (starterPin?.tileX ?: (w / 4)).coerceIn(0, w - 1)
        val refY = (starterPin?.tileY ?: (h / 2)).coerceIn(0, h - 1)
        val maxDiag = kotlin.math.hypot(w.toDouble(), h.toDouble()).toFloat().coerceAtLeast(1f)

        val zones = ArrayList<HabitatZone>(finalBiomes.size)
        for (zId in finalBiomes.indices) {
            val biome = finalBiomes[zId]
            val cnt = finalCounts[zId].coerceAtLeast(1)
            val cx = finalSumX[zId].toFloat() / cnt
            val cy = finalSumY[zId].toFloat() / cnt
            val cxi = cx.toInt().coerceIn(0, w - 1)
            val cyi = cy.toInt().coerceIn(0, h - 1)
            val cIdx = cyi * w + cxi
            val zoneSeed = region.seed xor ((zId.toLong() + 1L) * 0x1E3779B97F4A7C15L) xor biome.ordinal.toLong()
            val name = pickZoneName(biome, zoneSeed, usedNames, zId)
            val distNorm = (kotlin.math.hypot((cx - refX).toDouble(), (cy - refY).toDouble()).toFloat() / (maxDiag * 0.72f)).coerceIn(0f, 1f)
            val elev = region.elevationAt(cxi, cyi)
            val biomeDiffBoost = when (biome) {
                TtrpgBiome.VICTORY_PASS -> 0.30f
                TtrpgBiome.DEEP_OCEAN, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.ANCIENT_RUINS -> 0.22f
                TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.JUNGLE, TtrpgBiome.DESERT_DUNES -> 0.12f
                else -> 0f
            }
            val difficulty = (distNorm * 0.72f + (elev / 100f) * 0.16f + biomeDiffBoost).coerceIn(0f, 1f)
            val localLat = HabitatThinker.localLatitudeDeg(region.climate, cy / h.coerceAtLeast(1).toFloat())
            val micro = ZoneMicroClimate(
                localAbsLatDeg = localLat,
                avgElevation = elev,
                minCoastDist = waterFields.coastDist[cIdx],
                nearRiverOrLake = waterFields.freshWaterDist[cIdx] <= 2,
                difficultyFromTown = difficulty
            )
            val (common, uncommon, rare) = buildZoneRosters(
                nonLegPool = nonLegPool,
                profileCache = profileCache,
                biome = biome,
                seed = zoneSeed,
                tileDifficulty = difficulty,
                microClimate = micro,
                isIsolatedIsland = isIsolatedRegion,
                globalUsage = globalUsage,
                season = season
            )
            val (foodChain, warnings) = HabitatThinker.analyzeFoodChainAndWarnings(common + uncommon + rare, micro, profileCache)
            zones.add(
                HabitatZone(
                    id = zId,
                    name = name,
                    biome = biome,
                    tileCount = cnt,
                    centroidX = cx,
                    centroidY = cy,
                    commonRoster = common,
                    uncommonRoster = uncommon,
                    rareRoster = rare,
                    neighborIds = neighborSets[zId],
                    microClimate = micro,
                    foodChain = foodChain,
                    warnings = warnings
                )
            )
        }

        val (migrations, migrationSegs) = HabitatThinker.buildMigrationCorridors(zones)
        return RegionEcologyMap(
            width = w,
            height = h,
            zoneIndexByTile = zoneIds,
            zones = zones,
            boundarySegments = boundaryArr,
            migrationCorridors = migrations,
            migrationSegments = migrationSegs,
            profileCache = profileCache
        )
    }

    private fun buildZoneRosters(
        nonLegPool: List<PokemonSummary>,
        profileCache: Map<Int, SpeciesProfile>,
        biome: TtrpgBiome,
        seed: Long,
        tileDifficulty: Float,
        microClimate: ZoneMicroClimate,
        isIsolatedIsland: Boolean,
        globalUsage: MutableMap<Int, Int>,
        season: WorldSeason = WorldSeason.SPRING
    ): Triple<List<PokemonSummary>, List<PokemonSummary>, List<PokemonSummary>> {
        val scored = nonLegPool.mapNotNull { p ->
            val baseAff = PokemonEcologyEngine.biomeAffinity(p.types, p.id, biome)
            if (baseAff <= 0) return@mapNotNull null
            val prof = profileCache[p.id] ?: PokemonTaxonomy.classify(p)
            if (!prof.tier.wildAllowed) return@mapNotNull null
            val env = PokemonTaxonomy.environmentBonus(
                prof, p.types, microClimate.localAbsLatDeg, microClimate.avgElevation, isIsolatedIsland, season
            )
            val micro = HabitatThinker.microClimateBonus(p.types, prof, microClimate, biome)
            // Anti-repetition cooldown across zones so neighboring territories don't clone rosters
            val repeats = globalUsage[p.id] ?: 0
            val diversityDiv = 1f + repeats * 0.9f
            val finalWeight = ((baseAff + env + micro) / diversityDiv).toInt().coerceAtLeast(1)
            Triple(p, prof, finalWeight)
        }.ifEmpty {
            nonLegPool.mapNotNull { p ->
                val prof = profileCache[p.id] ?: PokemonTaxonomy.classify(p)
                if (!prof.tier.wildAllowed) null else Triple(p, prof, 1)
            }
        }

        val commonPool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Common") }
            .ifEmpty { scored.filter { it.second.stage <= 2 } }
            .ifEmpty { scored }
        val uncommonPool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Uncommon") }
            .ifEmpty { scored.filter { it.second.tier != EcologicalTier.PSEUDO_APEX } }
            .ifEmpty { scored }
        val rarePool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Rare") }
            .ifEmpty { scored.filter { tileDifficulty >= 0.72f || it.second.tier != EcologicalTier.PSEUDO_APEX } }
            .ifEmpty { scored }

        var rng = BattleRngState(seed)
        val usedIds = HashSet<Int>()
        val usedFamilies = HashSet<Int>()
        val roleCounts = HashMap<EcologicalRole, Int>()

        fun pick(cands: List<Triple<PokemonSummary, SpeciesProfile, Int>>, count: Int): List<PokemonSummary> {
            val avail = cands.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }.toMutableList()
            val out = ArrayList<PokemonSummary>(count)
            repeat(count) {
                val eligible = avail.filter {
                    it.first.id !in usedIds &&
                        it.second.familyRoot !in usedFamilies &&
                        (roleCounts[it.second.role] ?: 0) < it.second.role.maxPerZone
                }.ifEmpty {
                    avail.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }
                }
                if (eligible.isEmpty()) return@repeat
                val total = eligible.sumOf { it.third.coerceAtLeast(1) }
                val (r, next) = rng.nextInt(total)
                rng = next
                var acc = 0
                var chosen = eligible.first()
                for (item in eligible) {
                    acc += item.third.coerceAtLeast(1)
                    if (r < acc) { chosen = item; break }
                }
                out.add(chosen.first)
                usedIds.add(chosen.first.id)
                usedFamilies.add(chosen.second.familyRoot)
                roleCounts[chosen.second.role] = (roleCounts[chosen.second.role] ?: 0) + 1
                globalUsage[chosen.first.id] = (globalUsage[chosen.first.id] ?: 0) + 1
                avail.removeAll { it.second.familyRoot == chosen.second.familyRoot }
            }
            return out
        }

        val common = pick(commonPool, 4)
        val uncommon = pick(uncommonPool, 3)
        val rare = pick(rarePool, 2)
        return Triple(common, uncommon, rare)
    }

    private fun pickZoneName(
        biome: TtrpgBiome,
        seed: Long,
        used: MutableSet<String>,
        fallbackIndex: Int
    ): String {
        val prefixes = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> listOf("Outer", "Deep", "Open", "Dark", "Trench", "Kuro")
            TtrpgBiome.COASTAL_SEA -> listOf("Blue", "Clear", "Tide", "Coral", "Spray", "Gull")
            TtrpgBiome.BEACH_COAST -> listOf("White", "Shell", "Drift", "Pearl", "Sand", "Shore")
            TtrpgBiome.GRASSLAND -> listOf("Green", "Clover", "Wind", "Grass", "Field", "High")
            TtrpgBiome.MEADOW_FLOWER -> listOf("Petal", "Bloom", "Ume", "Clover", "Honey", "Spring")
            TtrpgBiome.TEMPERATE_FOREST -> listOf("Moss", "Mori", "Fern", "Sugi", "Pine", "Cedar")
            TtrpgBiome.JUNGLE -> listOf("Rain", "Green", "Tall", "Jade", "Vine", "Bamboo")
            TtrpgBiome.SWAMP_MARSH -> listOf("Bog", "Willow", "Fen", "Reed", "Mist", "Silt")
            TtrpgBiome.DESERT_DUNES -> listOf("Red", "Dry", "Suna", "Dust", "Ochre", "Sun")
            TtrpgBiome.BADLANDS_CANYON -> listOf("Red", "Copper", "Ash", "Rock", "Iron", "Steep")
            TtrpgBiome.HIGHLAND_HILLS -> listOf("High", "Wind", "Hawk", "West", "Thistle", "Upland")
            TtrpgBiome.MOUNTAIN_PEAK -> listOf("North", "Stone", "Crag", "Takao", "Tall", "Snow")
            TtrpgBiome.VOLCANIC_CALDERA -> listOf("Ash", "Ember", "Magma", "Coal", "Smoke", "Kuro")
            TtrpgBiome.TUNDRA -> listOf("Cold", "Frost", "Ice", "Yuki", "North", "White")
            TtrpgBiome.SNOW_ALPINE -> listOf("Clear", "Snow", "Drift", "Icicle", "Pale", "Winter")
            TtrpgBiome.ANCIENT_RUINS -> listOf("Old", "Stone", "Moss", "Bell", "East", "Silent")
            TtrpgBiome.URBAN_METRO -> listOf("Central", "Harbor", "South", "Market", "Station", "Mid")
            TtrpgBiome.FRESHWATER_LAKE -> listOf("Mirror", "Willow", "Loon", "Clear", "Calm", "Blue")
            TtrpgBiome.VICTORY_PASS -> listOf("League", "Final", "Summit", "High", "North", "Stone")
            TtrpgBiome.HARBOR_PIER -> listOf("East", "Dock", "Boat", "Salt", "Ferry", "Pier")
        }
        val suffixes = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> listOf("Deep", "Sea", "Basin", "Waters")
            TtrpgBiome.COASTAL_SEA -> listOf("Shoals", "Strait", "Sound", "Channel")
            TtrpgBiome.BEACH_COAST -> listOf("Beach", "Cove", "Sands", "Shore")
            TtrpgBiome.GRASSLAND -> listOf("Plains", "Field", "Grass", "Downs")
            TtrpgBiome.MEADOW_FLOWER -> listOf("Meadow", "Park", "Garden", "Flats")
            TtrpgBiome.TEMPERATE_FOREST -> listOf("Woods", "Forest", "Grove", "Path")
            TtrpgBiome.JUNGLE -> listOf("Jungle", "Forest", "Basin", "Woods")
            TtrpgBiome.SWAMP_MARSH -> listOf("Marsh", "Swamp", "Bog", "Wetlands")
            TtrpgBiome.DESERT_DUNES -> listOf("Dunes", "Flats", "Sand", "Desert")
            TtrpgBiome.BADLANDS_CANYON -> listOf("Mesa", "Canyon", "Gorge", "Ridge")
            TtrpgBiome.HIGHLAND_HILLS -> listOf("Hills", "Moor", "Ridge", "Slope")
            TtrpgBiome.MOUNTAIN_PEAK -> listOf("Peak", "Ridge", "Summit", "Range")
            TtrpgBiome.VOLCANIC_CALDERA -> listOf("Caldera", "Vent", "Slope", "Crater")
            TtrpgBiome.TUNDRA -> listOf("Tundra", "Drift", "Flat", "Plain")
            TtrpgBiome.SNOW_ALPINE -> listOf("Pass", "Heights", "Slope", "Snow")
            TtrpgBiome.ANCIENT_RUINS -> listOf("Ruins", "Hall", "Wall", "Remains")
            TtrpgBiome.URBAN_METRO -> listOf("Ward", "Quarter", "Street", "Block")
            TtrpgBiome.FRESHWATER_LAKE -> listOf("Lake", "Pool", "Pond", "Shore")
            TtrpgBiome.VICTORY_PASS -> listOf("Trail", "Road", "Gate", "Steps")
            TtrpgBiome.HARBOR_PIER -> listOf("Wharf", "Quay", "Pier", "Docks")
        }
        var rng = BattleRngState(seed)
        repeat(8) {
            val (pi, n1) = rng.nextInt(prefixes.size)
            val (si, n2) = rng.nextInt(suffixes.size)
            rng = n2
            val candidate = "${prefixes[pi]} ${suffixes[si]}"
            if (used.add(candidate)) return candidate
        }
        val fallback = "${prefixes[fallbackIndex % prefixes.size]} ${suffixes[(fallbackIndex / prefixes.size) % suffixes.size]} ${fallbackIndex + 1}"
        used.add(fallback)
        return fallback
    }
}
