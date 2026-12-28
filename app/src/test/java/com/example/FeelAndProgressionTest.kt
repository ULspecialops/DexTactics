package com.example

import com.example.domain.AiDifficulty
import com.example.domain.AmbientAudioSynth
import com.example.domain.AmbientSoundProfile
import com.example.domain.BattleAction
import com.example.domain.BattleAi
import com.example.domain.BattleArenaState
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleRngState
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.DsChiptuneWaveform
import com.example.domain.DsSfxType
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.RegionClimateBias
import com.example.domain.StatsBlock
import com.example.domain.TownDistrictEngine
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgRegion
import com.example.domain.XpAndEvolutionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeelAndProgressionTest {

    private fun testRegion(): TtrpgRegion {
        val w = 8
        val h = 8
        val n = w * h
        return TtrpgRegion(
            id = "reg_test_1",
            worldId = "world_1",
            orderIndex = 0,
            name = "Cobalt Reach",
            seed = 1234L,
            width = w,
            height = h,
            climate = RegionClimateBias.TEMPERATE,
            minLevel = 12,
            maxLevel = 32,
            atlasX = 0.5f,
            atlasY = 0.5f,
            biomes = ByteArray(n) { TtrpgBiome.GRASSLAND.id },
            elevations = ByteArray(n) { 40 },
            rivers = ByteArray(n) { 0 },
            roads = ByteArray(n) { 0 }
        )
    }

    private fun testUnit(
        id: Int,
        name: String,
        types: List<PokeType> = listOf(PokeType.NORMAL),
        atkBase: Int = 90,
        spaBase: Int = 90,
        speBase: Int = 90,
        moves: List<BattleMoveSlot>
    ): BattleUnit = BattleUnit(
        pokemonId = id,
        name = name,
        types = types,
        level = 50,
        nature = Nature.HARDY,
        ability = "pressure",
        baseStats = StatsBlock(95, atkBase, 85, spaBase, 85, speBase),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moves = moves,
        currentHp = 0
    ).let { it.copy(currentHp = it.maxHp) }

    private fun mv(
        apiName: String,
        displayName: String,
        type: PokeType,
        category: MoveCategory,
        power: Int?
    ) = BattleMoveSlot(
        apiName = apiName,
        displayName = displayName,
        type = type,
        category = category,
        power = power,
        accuracy = if (power == null) null else 100,
        maxPp = 15,
        currentPp = 15,
        priority = 0
    )

    @Test
    fun xpCurveAndEvolutionPromptRespectThresholdAndDismissal() {
        assertEquals(1, XpAndEvolutionEngine.defaultXpFor(1))
        assertEquals(4096, XpAndEvolutionEngine.defaultXpFor(16))
        assertEquals(1_000_000, XpAndEvolutionEngine.defaultXpFor(100))

        val trainerXp = XpAndEvolutionEngine.computeBattleXpReward(25, 3, isTrainerBattle = true, isBossOrGym = false)
        val wildXp = XpAndEvolutionEngine.computeBattleXpReward(25, 3, isTrainerBattle = false, isBossOrGym = false)
        val bossXp = XpAndEvolutionEngine.computeBattleXpReward(25, 3, isTrainerBattle = true, isBossOrGym = true)
        assertTrue(trainerXp > wildXp)
        assertTrue(bossXp > trainerXp)

        val charmanderXpAt15 = XpAndEvolutionEngine.defaultXpFor(15)
        val needFor16 = XpAndEvolutionEngine.defaultXpFor(16) - charmanderXpAt15 + 10
        val evolved = XpAndEvolutionEngine.applyXp(
            speciesId = 4,
            currentLevel = 15,
            currentXp = charmanderXpAt15,
            xpGain = needFor16
        )
        assertEquals(16, evolved.newLevel)
        assertEquals(1, evolved.levelsGained)
        assertNotNull(evolved.evolutionCandidate)
        assertEquals(5, evolved.evolutionCandidate?.toSpeciesId)

        // Dismissed evolution at level 16 suppresses re-prompt until level 17
        val suppressed = XpAndEvolutionEngine.applyXp(
            speciesId = 4,
            currentLevel = 15,
            currentXp = charmanderXpAt15,
            xpGain = needFor16,
            dismissedEvoLevel = 16
        )
        assertEquals(16, suppressed.newLevel)
        assertNull(suppressed.evolutionCandidate)
    }

    @Test
    fun ambientAudioSynthResolvesProfilesAndProducesClampedPcm() {
        assertEquals(AmbientSoundProfile.CAVE, AmbientAudioSynth.resolveProfile(TtrpgBiome.GRASSLAND, isNight = false, isRaining = false, isUnderground = true))
        assertEquals(AmbientSoundProfile.OCEAN, AmbientAudioSynth.resolveProfile(TtrpgBiome.DEEP_OCEAN, isNight = false, isRaining = false, isUnderground = false))
        assertEquals(AmbientSoundProfile.SNOW, AmbientAudioSynth.resolveProfile(TtrpgBiome.SNOW_ALPINE, isNight = false, isRaining = false, isUnderground = false))
        assertEquals(AmbientSoundProfile.RAIN, AmbientAudioSynth.resolveProfile(TtrpgBiome.GRASSLAND, isNight = false, isRaining = true, isUnderground = false))
        assertEquals(AmbientSoundProfile.NIGHT, AmbientAudioSynth.resolveProfile(TtrpgBiome.GRASSLAND, isNight = true, isRaining = false, isUnderground = false))
        val day = AmbientAudioSynth.resolveProfile(TtrpgBiome.GRASSLAND, isNight = false, isRaining = false, isUnderground = false)
        assertEquals(AmbientSoundProfile.PLAINS, day)

        val loop = AmbientAudioSynth.synthesizeLoop(day, sampleRate = AmbientAudioSynth.SAMPLE_RATE, durationSeconds = 1)
        assertEquals(AmbientAudioSynth.SAMPLE_RATE, loop.size)
        assertTrue(loop.any { it.toInt() != 0 })
        assertTrue(loop.all { it in Short.MIN_VALUE..Short.MAX_VALUE })
    }

    @Test
    fun hardAiPrioritizesStealthRockAgainstMultiFoeTeam() {
        val aiLead = testUnit(
            id = 450,
            name = "Hippowdon",
            types = listOf(PokeType.GROUND),
            atkBase = 80,
            moves = listOf(
                mv("stealth-rock", "Stealth Rock", PokeType.ROCK, MoveCategory.STATUS, null),
                mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40)
            )
        )
        val foe1 = testUnit(
            id = 143,
            name = "Snorlax",
            types = listOf(PokeType.NORMAL),
            atkBase = 70,
            moves = listOf(mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40))
        )
        val foe2 = testUnit(
            id = 6,
            name = "Charizard",
            types = listOf(PokeType.FIRE, PokeType.FLYING),
            moves = listOf(mv("ember", "Ember", PokeType.FIRE, MoveCategory.SPECIAL, 40))
        )
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(foe1, foe2), activeIndex = 0),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(aiLead), activeIndex = 0),
            field = BattleFieldState(turnNumber = 1),
            isBattleActive = true,
            rng = BattleRngState(seed = 7L)
        )
        val (action, _) = BattleAi.chooseAction(state, BattleSlotId.B1, AiDifficulty.HARD)
        assertTrue("Expected HARD AI to set Stealth Rock vs multi-foe team, got $action", action is BattleAction.UseMove && action.moveIndex == 0)
    }

    @Test
    fun rivalArcEscalatesAcrossAllStagesAndEncore() {
        val reg = testRegion()
        val s0 = TownDistrictEngine.buildRivalEncounter(99L, reg, badgesEarned = 0, allPokemon = emptyList(), arcStage = 0)
        val s1 = TownDistrictEngine.buildRivalEncounter(99L, reg, badgesEarned = 2, allPokemon = emptyList(), arcStage = 1)
        val s2 = TownDistrictEngine.buildRivalEncounter(99L, reg, badgesEarned = 5, allPokemon = emptyList(), arcStage = 2)
        val s3 = TownDistrictEngine.buildRivalEncounter(99L, reg, badgesEarned = 8, allPokemon = emptyList(), arcStage = 3)

        assertTrue(s0.title.startsWith("Rival ${s0.rivalName}"))
        assertTrue(s1.title.contains("Act 2"))
        assertTrue(s2.title.contains("Act 3"))
        assertTrue(s3.title.contains("Act 4"))
        assertEquals(s0.rivalName, s3.rivalName)
        assertTrue(s1.prizeDollars > s0.prizeDollars)
        assertTrue(s2.prizeDollars > s1.prizeDollars)
        assertTrue(s3.prizeDollars > s2.prizeDollars)
        assertTrue(s3.roster.size >= s2.roster.size)
        assertTrue(s2.roster.size >= s0.roster.size)
    }

    @Test
    fun newDsChiptuneCuesSynthesizeNonEmptyAudio() {
        val cues = listOf(DsSfxType.LEVEL_UP_CHIME, DsSfxType.EVOLUTION_FANFARE, DsSfxType.DUNGEON_TRAP)
        cues.forEach { cue ->
            val pcm = DsChiptuneWaveform.synthesize(cue)
            assertTrue("Expected non-empty PCM for $cue", pcm.size > 1000)
            assertTrue("Expected non-silent PCM for $cue", pcm.any { it.toInt() != 0 })
        }
    }
}
