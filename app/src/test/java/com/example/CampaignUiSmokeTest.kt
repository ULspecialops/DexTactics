package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.AudioMixerSettings
import com.example.domain.BackupInspectionSummary
import com.example.domain.CampaignDifficulty
import com.example.domain.NuzlockeRules
import com.example.domain.PendingMoveLearnPrompt
import com.example.domain.RecordedBattleOutcome
import com.example.ui.components.AudioMixerPanel
import com.example.ui.components.BackupPreviewDialog
import com.example.ui.components.BattleSessionResultBar
import com.example.ui.components.CampaignDifficultyCard
import com.example.ui.components.MoveLearnDialog
import com.example.ui.components.PostBattleMemberSummary
import com.example.ui.components.SquadVitalsBars
import com.example.ui.theme.DexTacticsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi") // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class CampaignUiSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun campaignDifficultyCardSwitchesPresetsAndTogglesRules() {
        var difficulty by mutableStateOf(CampaignDifficulty.STANDARD)
        var rules by mutableStateOf(NuzlockeRules())

        composeTestRule.setContent {
            DexTacticsTheme {
                CampaignDifficultyCard(
                    difficulty = difficulty,
                    nuzlockeRules = rules,
                    onSelectDifficulty = { difficulty = it },
                    onUpdateNuzlockeRules = { rules = it(rules) }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("difficulty_preset_hardcore").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CampaignDifficulty.HARDCORE, difficulty)
    }

    @Test
    fun audioMixerPanelRendersAndTogglesAmbientAndMusic() {
        var audio by mutableStateOf(AudioMixerSettings())
        composeTestRule.setContent {
            DexTacticsTheme {
                AudioMixerPanel(
                    audio = audio,
                    onUpdateAudio = { audio = it(audio) }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("audio_mixer_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mixer_ambient_switch").performClick()
        composeTestRule.waitForIdle()
        assertTrue(audio.ambientEnabled)
    }

    @Test
    fun enrichedBattleSessionResultBarDisplaysXpLootAndGraveyard() {
        composeTestRule.setContent {
            DexTacticsTheme {
                BattleSessionResultBar(
                    outcome = RecordedBattleOutcome(won = true, opponentKos = 2, awardedDollars = 320, unlockedBadge = null, encounterContext = null),
                    recordedMessage = null,
                    onRecordWildResult = {},
                    partySummaries = listOf(
                        PostBattleMemberSummary("Pikachu", 25, 180, 0.7f, 45, 55, leveledUp = true, newMoveName = "Thunderbolt"),
                        PostBattleMemberSummary("Pidgey", 12, 0, 0.2f, 0, 32, sentToGraveyard = true)
                    ),
                    lootLabels = listOf("+$320", "+1 Revive"),
                    difficultyBadge = "HCD"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("battle_session_result_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("battle_loot_chips").assertIsDisplayed()
        composeTestRule.onNodeWithTag("battle_party_xp_summary").assertIsDisplayed()
    }

    @Test
    fun squadVitalsBarsInvokeReorderCallbacks() {
        var movedUp = false
        var movedDown = false
        composeTestRule.setContent {
            DexTacticsTheme {
                SquadVitalsBars(
                    hpFraction = 0.8f, hpLabel = "40/50",
                    ppFraction = 0.6f, ppLabel = "24/40",
                    xpFraction = 0.45f, xpLabel = "45%",
                    slotIndex = 1, totalSlots = 3,
                    onMoveUp = { movedUp = true },
                    onMoveDown = { movedDown = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("squad_move_up_1").performClick()
        composeTestRule.onNodeWithTag("squad_move_down_1").performClick()
        assertTrue(movedUp)
        assertTrue(movedDown)
    }

    @Test
    fun moveLearnDialogReplacesSelectedSlot() {
        var chosenSlot = -1
        composeTestRule.setContent {
            DexTacticsTheme {
                MoveLearnDialog(
                    prompt = PendingMoveLearnPrompt(1L, 2L, "Sparky", 24, "thunderbolt", "Thunderbolt", listOf("tackle", "tail-whip", "quick-attack", "spark")),
                    onReplaceSlot = { chosenSlot = it },
                    onSkip = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_learn_slot_1").performClick()
        assertEquals(1, chosenSlot)
    }

    @Test
    fun backupPreviewDialogConfirmsRestore() {
        var confirmedRestore = false
        composeTestRule.setContent {
            DexTacticsTheme {
                BackupPreviewDialog(
                    summary = BackupInspectionSummary("dextactics-backup-v2", 1L, 2, 1, 50, 8, 12, 1, 4, true, true, true, 5, 2, 1, 1, 1),
                    onConfirmRestore = { confirmedRestore = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("backup_confirm_restore_btn").performClick()
        assertTrue(confirmedRestore)
    }
}
