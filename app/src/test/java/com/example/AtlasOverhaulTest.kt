package com.example

import com.example.domain.AtlasMapLayer
import com.example.domain.DerivedLayerMap
import com.example.domain.DungeonGenerator
import com.example.domain.DungeonTheme
import com.example.domain.DungeonTile
import com.example.domain.LayerTileKind
import com.example.domain.MapPaintTool
import com.example.domain.MapPainterSession
import com.example.domain.MultiLayerPixelRasterizer
import com.example.domain.OverworldMarchController
import com.example.domain.MarchStatus
import com.example.domain.PlateBoundaryKind
import com.example.domain.PokemonSummary
import com.example.domain.RegionWeather
import com.example.domain.RegionClimateBias
import com.example.domain.TectonicPlanetEngine
import com.example.domain.TravelPlan
import com.example.domain.TravelStep
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgRegion
import com.example.domain.WorldFrontsAndFactionsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasOverhaulTest {

    private fun sampleRegion(w: Int = 24, h: Int = 16): TtrpgRegion {
        val total = w * h
        return TtrpgRegion(
            id = "reg_test",
            worldId = "w_test",
            orderIndex = 0,
            name = "Testia",
            seed = 123456L,
            width = w,
            height = h,
            climate = RegionClimateBias.TEMPERATE,
            minLevel = 5,
            maxLevel = 35,
            atlasX = 0.5f,
            atlasY = 0.5f,
            biomes = ByteArray(total) { TtrpgBiome.GRASSLAND.id },
            elevations = ByteArray(total) { 52 },
            rivers = ByteArray(total),
            roads = ByteArray(total),
            fogOfWar = ByteArray(total) { 0 },
            partyX = 2,
            partyY = 2
        )
    }

    @Test
    fun tectonicEngine_isDeterministicAndProducesConvergentAndDivergentBoundaries() {
        val f1 = TectonicPlanetEngine.build(seed = 987654321L, plateCount = 14, width = 96, height = 48)
        val f2 = TectonicPlanetEngine.build(seed = 987654321L, plateCount = 14, width = 96, height = 48)

        assertEquals(14, f1.plates.size)
        assertTrue(f1.plateIdGrid.contentEquals(f2.plateIdGrid))
        assertTrue(f1.rainShadowFactor.contentEquals(f2.rainShadowFactor))

        val kinds = f1.boundaryKindGrid.map { PlateBoundaryKind.entries[it.toInt() and 0xFF] }.toSet()
        assertTrue("Expected interior plates", PlateBoundaryKind.INTERIOR in kinds)
        assertTrue("Expected tectonic boundaries", kinds.size >= 3)
        assertTrue("Expected non-zero river flux", f1.riverFlux.any { it > 0.2f })
    }

    @Test
    fun weatherFrontsAndFactions_advectAndResolveTerritory() {
        val day1 = WorldFrontsAndFactionsEngine.computeActiveFronts(42L, worldDay = 1, hourOfDay = 0)
        val day3 = WorldFrontsAndFactionsEngine.computeActiveFronts(42L, worldDay = 3, hourOfDay = 0)
        assertEquals(5, day1.size)
        assertNotEquals(day1.first().lonDeg, day3.first().lonDeg)

        val reg = sampleRegion()
        val factions = WorldFrontsAndFactionsEngine.generateDefaultFactions("w1", 42L, listOf(reg))
        assertEquals(4, factions.size)
        val owner = WorldFrontsAndFactionsEngine.controllingFaction(factions[0].centerLon, factions[0].centerLat, factions)
        assertNotNull(owner)
        assertEquals(factions[0].id, owner?.id)

        val ev = WorldFrontsAndFactionsEngine.rollRoadsideEvent(TtrpgBiome.DESERT_DUNES, RegionWeather.SUN, 99L)
        assertTrue(ev.title.isNotBlank())
    }

    @Test
    fun overworldMarch_stepsClearsFogRollsEncountersAndArrives() {
        val reg = sampleRegion()
        val plan = TravelPlan(
            startX = 2,
            startY = 2,
            destX = 5,
            destY = 2,
            path = listOf(
                TravelStep(2, 2, 0f),
                TravelStep(3, 2, 1f),
                TravelStep(4, 2, 1f),
                TravelStep(5, 2, 1f)
            ),
            totalMoveCost = 3f,
            estimatedDays = 1f,
            dangerRating = "Safe",
            usesWater = false
        )
        val roster = listOf(PokemonSummary(id = 25, apiName = "pikachu", displayName = "Pikachu"))
        var state = OverworldMarchController.startMarch(plan, currentRations = 5)
        assertEquals(MarchStatus.MARCHING, state.status)

        val (afterStep, revealed) = OverworldMarchController.advanceOneStep(
            state = state,
            region = reg,
            weather = RegionWeather.CLEAR,
            allPokemon = roster,
            nuzlockeVisitedRoutes = emptySet(),
            encounterChancePct = 0,
            roadEventChancePct = 0,
            rngSeed = 7L
        )
        state = afterStep
        assertEquals(3, state.currentX)
        assertTrue("Expected fog revealed around marching party", revealed.isNotEmpty())

        val (step2, _) = OverworldMarchController.advanceOneStep(
            state, reg, RegionWeather.CLEAR, roster, emptySet(),
            encounterChancePct = 0, roadEventChancePct = 0, rngSeed = 8L
        )
        val (step3, _) = OverworldMarchController.advanceOneStep(
            step2, reg, RegionWeather.CLEAR, roster, emptySet(),
            encounterChancePct = 0, roadEventChancePct = 0, rngSeed = 9L
        )
        assertEquals(MarchStatus.ARRIVED, step3.status)
    }

    @Test
    fun dungeonGenerator_placesPuzzleFeaturesAndRemainsConnected() {
        val floor = DungeonGenerator.generateFloor(
            seed = 2026L,
            floorNumber = 2,
            isLastFloor = true,
            theme = DungeonTheme.RUINS,
            bossSpeciesId = 248,
            bossName = "Tyranitar",
            bossLevel = 42
        )
        assertTrue("Dungeon floor must remain traversable", DungeonGenerator.isConnected(floor))
        val uniqueTiles = floor.tiles.toSet()
        assertTrue(DungeonTile.BOSS in uniqueTiles)
        assertTrue(
            uniqueTiles.any {
                it == DungeonTile.KEY_PEDESTAL || it == DungeonTile.LOCKED_DOOR ||
                    it == DungeonTile.SWITCH || it == DungeonTile.CHEST
            }
        )
    }

    @Test
    fun mapPainter_undoRedoAndRleRoundTripWorkCleanly() {
        val reg = sampleRegion(16, 16)
        val session = MapPainterSession(reg.width, reg.height)
        val origElev = reg.elevationAt(5, 5)
        val dirty = session.applyStroke(reg, 5, 5, radius = 1, tool = MapPaintTool.RAISE_LAND)
        assertTrue(dirty.isNotEmpty())
        assertTrue(reg.elevationAt(5, 5) > origElev)
        assertTrue(session.canUndo)

        val override = MapPainterSession.exportOverride(reg, revision = 1)
        val regCopy = sampleRegion(16, 16)
        assertTrue(MapPainterSession.applyOverride(regCopy, override))
        assertEquals(reg.elevationAt(5, 5), regCopy.elevationAt(5, 5))

        session.undo(reg)
        assertEquals(origElev, reg.elevationAt(5, 5))
        assertTrue(session.canRedo)
        session.redo(reg)
        assertTrue(reg.elevationAt(5, 5) > origElev)
        assertFalse(session.canRedo)
    }

    @Test
    fun multiLayerPixelRasterizer_rendersSkyAndUndergroundWithLanternLighting() {
        val skyTiles = ByteArray(4 * 4) { idx ->
            when (idx) {
                0 -> LayerTileKind.CLOUD_BANK.id
                1 -> LayerTileKind.WIND_CURRENT.id
                5 -> LayerTileKind.FLOATING_ISLAND.id
                else -> LayerTileKind.SKY_OPEN.id
            }
        }
        val skyMap = DerivedLayerMap("r1", AtlasMapLayer.SKY, 4, 4, skyTiles, emptyList())
        val skyOut = IntArray(4 * 16 * 4 * 16)
        MultiLayerPixelRasterizer.rasterizeEnhancedSkyChunk(skyOut, skyMap, 99L, 0, 0, 4, 4, false, animFrame = 1)
        assertTrue(skyOut.any { it != 0 })

        val underTiles = ByteArray(16 * 16) { idx ->
            when (idx) {
                2 -> LayerTileKind.CRYSTAL_VEIN.id
                3 -> LayerTileKind.MAGMA_VENT.id
                else -> LayerTileKind.CAVERN_FLOOR.id
            }
        }
        val underMap = DerivedLayerMap("r1", AtlasMapLayer.UNDERGROUND, 16, 16, underTiles, emptyList())
        val litOut = IntArray(16 * 16 * 16 * 16)
        MultiLayerPixelRasterizer.rasterizeEnhancedUndergroundChunk(
            litOut, underMap, 99L, 0, 0, 16, 16, darkTheme = true, animFrame = 0,
            lanternTileX = 1, lanternTileY = 1, lanternRadiusTiles = 4f
        )
        val nearPixel = litOut[(1 * 16 + 8) * (16 * 16) + (1 * 16 + 8)]
        val farPixel = litOut[(15 * 16 + 8) * (16 * 16) + (15 * 16 + 8)]
        assertNotEquals("Lantern should brighten nearby tiles relative to distant dark tiles", nearPixel, farPixel)
    }
}
