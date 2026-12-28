package com.example

import com.example.domain.AtlasEntityEngine
import com.example.domain.AudioMixerSettings
import com.example.domain.BackupChronicleRecord
import com.example.domain.BackupCodec
import com.example.domain.BackupDungeonRecord
import com.example.domain.BackupFactionRecord
import com.example.domain.BackupPartyVitalsSnapshot
import com.example.domain.BackupRegionOverlayRecord
import com.example.domain.BackupRegionTokenRecord
import com.example.domain.BattleMusicSynth
import com.example.domain.BattleMusicTrack
import com.example.domain.BattleMoveSlot
import com.example.domain.CampaignDifficulty
import com.example.domain.CampaignSettings
import com.example.domain.EvolutionAndMoveLearnEngine
import com.example.domain.EvolutionNode
import com.example.domain.MoveCategory
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MoveSupportLevel
import com.example.domain.NuzlockeEnforcementEngine
import com.example.domain.NuzlockeRules
import com.example.domain.PokeType
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampaignEnginesTest {

    @Test
    fun backupV2RoundTripsAllCampaignSectionsAndInspectsCorrectly() {
        val json = BackupCodec.exportBackup(
            teams = emptyList(),
            replays = emptyList(),
            partyVitals = BackupPartyVitalsSnapshot(
                memberMovePp = mapOf("1:flamethrower" to 12),
                memberXp = mapOf(1L to 4096),
                dismissedEvoLevels = mapOf(1L to 16),
                claimedBossRewards = setOf("r1:Shrine"),
                rivalArcStages = mapOf("w1" to 3)
            ),
            campaignSettings = CampaignSettings(
                difficulty = CampaignDifficulty.HARDCORE,
                nuzlockeRules = NuzlockeRules(enforcePermadeath = true, enforceDupesClause = true, enforceShinyClause = true),
                audio = AudioMixerSettings(ambientEnabled = true, battleMusicEnabled = true, ambientVolume = 0.4f, musicVolume = 0.5f, sfxVolume = 0.9f),
                defeatedTrainerIds = setOf("trainer_r1_0")
            ),
            chronicle = listOf(BackupChronicleRecord("c1", "r1", "Gym Cleared", "Beat Brock", "GYM_CLEAR", 100L)),
            factions = listOf(BackupFactionRecord("f1", "w1", "Guild", 75, "ALLIED", "Allies")),
            dungeons = listOf(BackupDungeonRecord("d1", 2, true, "Cleared", 200L)),
            regionTokens = listOf(BackupRegionTokenRecord("r1", "tok", 7L)),
            regionOverlays = listOf(BackupRegionOverlayRecord("r1", "ovl"))
        )

        val summary = BackupCodec.inspectBackup(json).getOrThrow()
        assertEquals(BackupCodec.SCHEMA_V2, summary.schema)
        assertTrue(summary.hasPartyVitals)
        assertTrue(summary.hasCampaignSettings)
        assertEquals(1, summary.chronicleCount)
        assertEquals(1, summary.factionsCount)
        assertEquals(1, summary.dungeonsCount)
        assertEquals(1, summary.tokensRegionsCount)
        assertEquals(1, summary.overlaysRegionsCount)

        val decoded = BackupCodec.importBackup(json).getOrThrow()
        assertEquals(2, decoded.schemaVersion)
        assertEquals(12, decoded.partyVitals?.memberMovePp?.get("1:flamethrower"))
        assertEquals(4096, decoded.partyVitals?.memberXp?.get(1L))
        assertEquals(CampaignDifficulty.HARDCORE, decoded.campaignSettings?.difficulty)
        assertTrue(decoded.campaignSettings?.defeatedTrainerIds?.contains("trainer_r1_0") == true)
    }

    @Test
    fun backupV1StillImportsCleanly() {
        val v1Json = """{"schema":"dextactics-backup-v1","exportedAt":123,"teams":[],"replays":[]}"""
        val decoded = BackupCodec.importBackup(v1Json).getOrThrow()
        assertEquals(1, decoded.schemaVersion)
        assertEquals(0, decoded.teams.size)
    }

    @Test
    fun nuzlockeRulesEnforcePermadeathDupesAndShinyClause() {
        val rules = NuzlockeRules(enforcePermadeath = true, enforceDupesClause = true, enforceShinyClause = true)
        assertTrue(NuzlockeEnforcementEngine.shouldSendToGraveyard(0, isNuzlockeActive = true, rules = rules))
        assertFalse(NuzlockeEnforcementEngine.shouldSendToGraveyard(10, isNuzlockeActive = true, rules = rules))
        assertFalse(NuzlockeEnforcementEngine.shouldSendToGraveyard(0, isNuzlockeActive = false, rules = rules))

        val dupeCheck = NuzlockeEnforcementEngine.evaluateRouteEncounter(
            routeAlreadyLogged = false,
            speciesId = 17,
            ownedSpeciesIds = setOf(16),
            isShiny = false,
            rules = rules,
            resolveLineRoot = { if (it in 16..18) 16 else it }
        )
        assertFalse(dupeCheck.allowedToCatch)
        assertTrue(dupeCheck.isDupe)

        val shinyCheck = NuzlockeEnforcementEngine.evaluateRouteEncounter(
            routeAlreadyLogged = true,
            speciesId = 17,
            ownedSpeciesIds = setOf(16),
            isShiny = true,
            rules = rules,
            resolveLineRoot = { if (it in 16..18) 16 else it }
        )
        assertTrue(shinyCheck.allowedToCatch)
        assertTrue(shinyCheck.isShinyOverride)
    }

    @Test
    fun difficultyScalingAppliesExpectedModifiers() {
        assertTrue(NuzlockeEnforcementEngine.scaleXp(100, CampaignDifficulty.CASUAL) > 100)
        assertEquals(100, NuzlockeEnforcementEngine.scaleXp(100, CampaignDifficulty.STANDARD))
        assertTrue(NuzlockeEnforcementEngine.scaleXp(100, CampaignDifficulty.HARDCORE) < 100)
        assertTrue(NuzlockeEnforcementEngine.scaleEnemyLevel(20, CampaignDifficulty.HARDCORE) > 20)
        assertTrue(NuzlockeEnforcementEngine.scaleEnemyLevel(20, CampaignDifficulty.CASUAL) < 20)
    }

    @Test
    fun evolutionItemCachedChainAndMoveLearningWorkOffline() {
        val raichu = EvolutionAndMoveLearnEngine.findItemEvolution(25, "thunder-stone")
        assertNotNull(raichu)
        assertEquals("Raichu", raichu?.toName)

        val gengar = EvolutionAndMoveLearnEngine.findItemEvolution(93, "link-cable")
        assertNotNull(gengar)
        assertEquals("Gengar", gengar?.toName)

        val chain = EvolutionNode(
            speciesId = 100,
            apiName = "voltorb",
            displayName = "Voltorb",
            triggerLabel = "Base",
            evolvesTo = listOf(EvolutionNode(101, "electrode", "Electrode", "Lv. 30"))
        )
        val fromChain = EvolutionAndMoveLearnEngine.findFromCachedChain(chain, 100, 30)
        assertEquals("Electrode", fromChain?.toName)

        val newMoves = EvolutionAndMoveLearnEngine.findNewMovesUnlocked(
            speciesId = 25,
            oldLevel = 22,
            newLevel = 25,
            existingMoves = listOf("quick-attack")
        )
        assertTrue(newMoves.any { it.moveApiName == "thunderbolt" })
    }

    @Test
    fun atlasEntityEngineCullsWhenZoomedOutAndSpawnsWhenZoomedIn() {
        val pins = listOf(
            TtrpgPin("p1", "r1", 12, 12, TtrpgPinCategory.TOWN, "Pallet"),
            TtrpgPin("p2", "r1", 40, 40, TtrpgPinCategory.GYM, "Viridian")
        )
        val zoomedOut = AtlasEntityEngine.generateVisibleEntities(
            regionId = "r1", seed = 42L, pins = pins,
            defeatedTrainerIds = emptySet(), difficulty = CampaignDifficulty.STANDARD, zoom = 0.9f
        )
        assertTrue(zoomedOut.wild.isEmpty() && zoomedOut.trainers.isEmpty())

        val zoomedIn = AtlasEntityEngine.generateVisibleEntities(
            regionId = "r1", seed = 42L, pins = pins,
            defeatedTrainerIds = setOf("trainer_r1_0"), difficulty = CampaignDifficulty.HARDCORE, zoom = 1.6f
        )
        assertTrue(zoomedIn.wild.isNotEmpty())
        assertTrue(zoomedIn.trainers.isNotEmpty())
        assertTrue(zoomedIn.trainers.any { it.defeated })
    }

    @Test
    fun battleMusicSynthGeneratesValidLoopBuffers() {
        BattleMusicTrack.entries.forEach { track ->
            val pcm = BattleMusicSynth.synthesizeLoop(track, sampleRate = 8000, durationSeconds = 1)
            assertEquals(8000, pcm.size)
            if (track != BattleMusicTrack.NONE) {
                assertTrue("Expected audible PCM for $track", pcm.any { it != 0.toShort() })
            }
        }
    }

    @Test
    fun expandedMoveEffectsCatalogCoversPreviouslyUnsupportedMoves() {
        val newlyCovered = listOf(
            "string-shot", "smokescreen", "sing", "memento", "no-retreat",
            "baton-pass", "wish", "aromatherapy", "curse", "soak", "endure", "splash"
        )
        newlyCovered.forEach { api ->
            val slot = BattleMoveSlot(
                apiName = api,
                displayName = api,
                type = PokeType.NORMAL,
                category = MoveCategory.STATUS,
                power = null,
                accuracy = 100,
                maxPp = 15,
                currentPp = 15
            )
            val spec = MoveEffectsCatalog.resolveSpec(slot)
            assertEquals("Expected FULL coverage for $api", MoveSupportLevel.FULL, spec.supportLevel)
        }
    }
}
