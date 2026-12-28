package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.domain.trainerOwnerIndex
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.R
import com.example.domain.AiDifficulty
import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleEventTone
import com.example.domain.BattleFormat
import com.example.domain.BattleRulesetConfig
import com.example.domain.BattleRulesetMode
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.TwoVsOneBalanceConfig
import com.example.domain.healthyBenchForPosition
import com.example.domain.trainerAt
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveSupportLevel
import com.example.domain.PokeType
import com.example.domain.PokemonDetail
import com.example.domain.PokemonSummary
import com.example.ui.DexTacticsViewModel
import com.example.ui.components.ConfiguredUnitSpec
import com.example.ui.components.GameMasterDialog
import com.example.ui.components.UnitSetupDialog
import com.example.domain.BattleAnimSpeed
import com.example.domain.BattleFxEngine
import com.example.domain.BattleFxSpec
import com.example.domain.TeamWithMembers
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.ui.components.PixelBattleTurfPlatform
import com.example.ui.components.PixelMoveFxOverlay
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SpriteRequestFactory
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalHpBar
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
import com.example.ui.theme.DarkInk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.IceWhite
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideABlueSoft
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SideBRedSoft
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalBorderBright
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun BattleScreen(
    arenaState: BattleArenaState,
    loadingNote: String?,
    shinyMode: Boolean,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    onToggleShiny: () -> Unit,
    onSetFormat: (BattleFormat) -> Unit,
    onAddUnitByDexId: (BattleSideId, Int, Int) -> Unit,
    onLoadTeam: (BattleSideId, TeamWithMembers, Int) -> Unit,
    onRemoveUnit: (BattleSideId, Int, Int) -> Unit,
    onUpdateUnitItem: (BattleSideId, Int, HeldItem, Int) -> Unit,
    onUpdateUnitTera: (BattleSideId, Int, PokeType?, Int) -> Unit,
    onUpdateTwoVsOneBalance: (TwoVsOneBalanceConfig) -> Unit = {},
    onUpdateRuleset: (BattleRulesetConfig) -> Unit = {},
    onSetAiDifficulty: (AiDifficulty) -> Unit = {},
    onTogglePassAndPlay: () -> Unit = {},
    onSetAnimationSpeed: (Float) -> Unit = {},
    onSetRngSeed: (Long) -> Unit = {},
    onApplyGameMaster: (BattleArenaState) -> Unit = {},
    onStartBattle: () -> Unit,
    onExitToSetup: () -> Unit,
    onSelectAction: (BattleSlotId, BattleAction) -> Unit,
    onSetSelectingSlot: (BattleSlotId) -> Unit,
    onExecuteTurn: () -> Unit,
    onUndoTurn: () -> Unit,
    onSaveReplay: () -> Unit,
    onForcedSwitch: (BattleSlotId, Int) -> Unit,
    onSetWeather: (Weather) -> Unit,
    onSetTerrain: (Terrain) -> Unit,
    onToggleTrickRoom: () -> Unit,
    onToggleHazard: (BattleSideId, String) -> Unit,
    onTogglePreview: () -> Unit,
    onInflictStatus: (BattleSlotId, MajorStatus) -> Unit,
    pendingArenaEditor: DexTacticsViewModel.PendingArenaUnitEdit? = null,
    onEditLobbyUnit: (BattleSideId, Int, Int) -> Unit = { _, _, _ -> },
    onSwitchEditorForm: (Int) -> Unit = {},
    onDismissEditor: () -> Unit = {},
    onQuickAddEditor: (PokemonDetail) -> Unit = {},
    onConfirmEditor: (ConfiguredUnitSpec) -> Unit = {},
    onSaveEditorToTeam: (ConfiguredUnitSpec, Long?) -> Unit = { _, _ -> },
    lastBattleOutcome: com.example.domain.RecordedBattleOutcome? = null,
    sessionResultRecorded: String? = null,
    onRecordWildResult: (String) -> Unit = {},
    sessionWallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    onThrowBagBall: (String) -> Unit = {},
    onUseBagMedicine: (itemKey: String, slotId: BattleSlotId, rosterIndex: Int) -> String = { _, _, _ -> "" },
    partySummaries: List<com.example.ui.components.PostBattleMemberSummary> = emptyList(),
    lootLabels: List<String> = emptyList(),
    difficultyBadge: String? = null,
    battleMusicEnabled: Boolean = false,
    battleMusicVolume: Float = 0.24f,
    modifier: Modifier = Modifier
) {
    if (arenaState.isBattleActive) {
        val ctx = lastBattleOutcome?.encounterContext
        val musicTrack = when {
            ctx?.isDungeonBoss == true || ctx?.isGymChallenge == true -> com.example.domain.BattleMusicTrack.GYM_BOSS
            ctx?.isWildEncounter == true -> com.example.domain.BattleMusicTrack.WILD
            else -> com.example.domain.BattleMusicTrack.TRAINER
        }
        com.example.ui.components.BindBattleMusicLifecycle(
            enabled = battleMusicEnabled,
            trackKind = musicTrack,
            volume = battleMusicVolume
        )
    }
    if (!arenaState.isBattleActive) {
        ArenaSetupLobby(
            arenaState = arenaState,
            loadingNote = loadingNote,
            shinyMode = shinyMode,
            teams = teams,
            allPokemon = allPokemon,
            onToggleShiny = onToggleShiny,
            onSetFormat = onSetFormat,
            onUpdateTwoVsOneBalance = onUpdateTwoVsOneBalance,
            onUpdateRuleset = onUpdateRuleset,
            onSetAiDifficulty = onSetAiDifficulty,
            onTogglePassAndPlay = onTogglePassAndPlay,
            onSetAnimationSpeed = onSetAnimationSpeed,
            onSetRngSeed = onSetRngSeed,
            onAddUnitByDexId = onAddUnitByDexId,
            onLoadTeam = onLoadTeam,
            onRemoveUnit = onRemoveUnit,
            onEditUnit = onEditLobbyUnit,
            onUpdateUnitItem = onUpdateUnitItem,
            onUpdateUnitTera = onUpdateUnitTera,
            onStartBattle = onStartBattle,
            modifier = modifier
        )
        if (pendingArenaEditor != null) {
            val sideName = if (pendingArenaEditor.sideId == BattleSideId.SIDE_A) "Blue Side" else "Red Side"
            UnitSetupDialog(
                title = if (pendingArenaEditor.editIndex == null) "Setup for $sideName" else "Edit ${pendingArenaEditor.detail.displayName}",
                detail = pendingArenaEditor.detail,
                initialUnit = pendingArenaEditor.existingUnit,
                teams = teams,
                isSwitchingForm = pendingArenaEditor.isSwitchingForm,
                onSwitchForm = onSwitchEditorForm,
                onDismiss = onDismissEditor,
                onQuickAdd = onQuickAddEditor,
                onConfirm = onConfirmEditor,
                onSaveToTeam = onSaveEditorToTeam
            )
        }
    } else {
        LiveBattleArena(
            state = arenaState,
            shinyMode = shinyMode,
            onToggleShiny = onToggleShiny,
            onExitToSetup = onExitToSetup,
            onSelectAction = onSelectAction,
            onSetSelectingSlot = onSetSelectingSlot,
            onExecuteTurn = onExecuteTurn,
            onUndoTurn = onUndoTurn,
            onSaveReplay = onSaveReplay,
            onForcedSwitch = onForcedSwitch,
            onSetWeather = onSetWeather,
            onSetTerrain = onSetTerrain,
            onToggleTrickRoom = onToggleTrickRoom,
            onToggleHazard = onToggleHazard,
            onTogglePreview = onTogglePreview,
            onInflictStatus = onInflictStatus,
            onApplyGameMaster = onApplyGameMaster,
            onRematch = onStartBattle,
            lastBattleOutcome = lastBattleOutcome,
            partySummaries = partySummaries,
            lootLabels = lootLabels,
            difficultyBadge = difficultyBadge,
            sessionResultRecorded = sessionResultRecorded,
            onRecordWildResult = onRecordWildResult,
            sessionWallet = sessionWallet,
            onThrowBagBall = onThrowBagBall,
            onUseBagMedicine = onUseBagMedicine,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArenaSetupLobby(
    arenaState: BattleArenaState,
    loadingNote: String?,
    shinyMode: Boolean,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    onToggleShiny: () -> Unit,
    onSetFormat: (BattleFormat) -> Unit,
    onUpdateTwoVsOneBalance: (TwoVsOneBalanceConfig) -> Unit,
    onUpdateRuleset: (BattleRulesetConfig) -> Unit,
    onSetAiDifficulty: (AiDifficulty) -> Unit,
    onTogglePassAndPlay: () -> Unit,
    onSetAnimationSpeed: (Float) -> Unit,
    onSetRngSeed: (Long) -> Unit,
    onAddUnitByDexId: (BattleSideId, Int, Int) -> Unit,
    onLoadTeam: (BattleSideId, TeamWithMembers, Int) -> Unit,
    onRemoveUnit: (BattleSideId, Int, Int) -> Unit,
    onEditUnit: (BattleSideId, Int, Int) -> Unit,
    onUpdateUnitItem: (BattleSideId, Int, HeldItem, Int) -> Unit,
    onUpdateUnitTera: (BattleSideId, Int, PokeType?, Int) -> Unit,
    onStartBattle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickingTarget by remember { mutableStateOf<Pair<BattleSideId, Int>?>(null) }
    var loadingTeamTarget by remember { mutableStateOf<Pair<BattleSideId, Int>?>(null) }
    val fmt = arenaState.format
    val canStart = when (fmt) {
        BattleFormat.SINGLES -> arenaState.sideA.roster.isNotEmpty() && arenaState.sideB.roster.isNotEmpty()
        BattleFormat.DOUBLES -> arenaState.sideA.roster.size >= 2 && arenaState.sideB.roster.size >= 2
        BattleFormat.TWO_VS_ONE ->
            (arenaState.sideA.trainers.getOrNull(0)?.roster?.isNotEmpty() == true) &&
                (arenaState.sideA.trainers.getOrNull(1)?.roster?.isNotEmpty() == true) &&
                ((arenaState.sideB.trainers.getOrNull(0)?.roster?.size ?: 0) >= 2)
        BattleFormat.MULTI_2V2 ->
            arenaState.sideA.trainers.size == 2 && arenaState.sideA.trainers.all { it.roster.isNotEmpty() } &&
                arenaState.sideB.trainers.size == 2 && arenaState.sideB.trainers.all { it.roster.isNotEmpty() }
    }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battle", style = MaterialTheme.typography.headlineLarge)
                    Text("Singles · Doubles · 2v1 Team · 2v2 Multi", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
                IconButton(onClick = onToggleShiny) {
                    Icon(Icons.Rounded.Grade, contentDescription = "Shiny toggle", tint = if (shinyMode) TacticalAmber else SlateMuted)
                }
            }
        }
        if (loadingNote != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SensorCrimson)
            Text(loadingNote, fontSize = 11.sp, color = SlateMuted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Format Toggle: 2×2 grid for 4 formats
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BattleFormat.entries.chunked(2).forEach { rowFmts ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowFmts.forEach { f ->
                                    TacticalPillButton(
                                        text = f.label,
                                        selected = fmt == f,
                                        onClick = { onSetFormat(f) },
                                        accentColor = when (f) {
                                            BattleFormat.DOUBLES -> TacticalViolet
                                            BattleFormat.TWO_VS_ONE -> TacticalAmber
                                            BattleFormat.MULTI_2V2 -> TacticalEmerald
                                            else -> ScannerCyan
                                        },
                                        modifier = Modifier.weight(1f).testTag("format_${f.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                    val helperText = when (fmt) {
                        BattleFormat.SINGLES -> "1 active Pokémon per side."
                        BattleFormat.DOUBLES -> "2 active Pokémon per side with spread-move (0.75×) & target picking."
                        BattleFormat.TWO_VS_ONE -> "Two separate A trainers (isolated benches, shared screens/Tailwind) vs one solo B trainer with 2 active slots."
                        BattleFormat.MULTI_2V2 -> "4 independent trainers (A1 & A2 vs B1 & B2), each with their own isolated bench."
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(helperText, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }

            // 2v1 Balance Controls
            if (fmt == BattleFormat.TWO_VS_ONE) {
                item {
                    val bal = arenaState.twoVsOneBalance
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = TacticalAmber) {
                        Text("2v1 Balance Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TacticalAmber)
                        Spacer(Modifier.height(6.dp))
                        Text("Each A trainer max size: ${bal.teamSizePerATrainer}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3, 6).forEach { sz ->
                                TacticalPillButton(
                                    text = "$sz",
                                    selected = bal.teamSizePerATrainer == sz,
                                    onClick = { onUpdateTwoVsOneBalance(bal.copy(teamSizePerATrainer = sz)) },
                                    accentColor = SideABlue,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Solo B max size: ${bal.soloSideMaxSize}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 6, 9, 12).forEach { sz ->
                                TacticalPillButton(
                                    text = "$sz",
                                    selected = bal.soloSideMaxSize == sz,
                                    onClick = { onUpdateTwoVsOneBalance(bal.copy(soloSideMaxSize = sz)) },
                                    accentColor = SideBRed,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Solo B HP/Stat Boost: +${bal.soloStatBoostPct}%", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 15, 25, 50).forEach { pct ->
                                TacticalPillButton(
                                    text = if (pct == 0) "Off" else "+$pct%",
                                    selected = bal.soloStatBoostPct == pct,
                                    onClick = { onUpdateTwoVsOneBalance(bal.copy(soloStatBoostPct = pct)) },
                                    accentColor = TacticalAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Ruleset, Gimmicks, AI, Pass-and-Play, Speed & RNG Seed Card
            item {
                val rules = arenaState.ruleset
                var seedText by remember(arenaState.rng.seed) { mutableStateOf(arenaState.rng.seed.toString()) }
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Ruleset & Arena Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScannerCyan)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BattleRulesetMode.entries.forEach { mode ->
                            TacticalPillButton(
                                text = mode.label,
                                selected = rules.mode == mode,
                                onClick = {
                                    onUpdateRuleset(
                                        if (mode == BattleRulesetMode.CHAMPIONS) BattleRulesetConfig.CHAMPIONS_PRESET
                                        else rules.copy(mode = BattleRulesetMode.MAINLINE)
                                    )
                                },
                                accentColor = if (mode == BattleRulesetMode.CHAMPIONS) TacticalViolet else ScannerCyan,
                                modifier = Modifier.weight(1f).testTag("ruleset_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Gimmick Toggles", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TacticalPillButton("Mega", rules.allowMegaEvolution, { onUpdateRuleset(rules.copy(allowMegaEvolution = !rules.allowMegaEvolution)) }, accentColor = TacticalAmber)
                        TacticalPillButton("Z-Moves", rules.allowZMoves, { onUpdateRuleset(rules.copy(allowZMoves = !rules.allowZMoves)) }, accentColor = TacticalViolet)
                        TacticalPillButton("Dynamax", rules.allowDynamax, { onUpdateRuleset(rules.copy(allowDynamax = !rules.allowDynamax)) }, accentColor = SensorCrimson)
                        TacticalPillButton("Tera", rules.allowTerastallization, { onUpdateRuleset(rules.copy(allowTerastallization = !rules.allowTerastallization)) }, accentColor = ScannerCyan)
                    }
                    if (rules.isChampions) {
                        Spacer(Modifier.height(6.dp))
                        Text("Champions Rules (individually toggleable)", style = MaterialTheme.typography.labelSmall, color = TacticalViolet)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TacticalPillButton("66/32 SP", rules.championsStatPointsEnabled, { onUpdateRuleset(rules.copy(championsStatPointsEnabled = !rules.championsStatPointsEnabled)) }, accentColor = TacticalViolet)
                            TacticalPillButton("12.5% Par", rules.championsParalysis125Pct, { onUpdateRuleset(rules.copy(championsParalysis125Pct = !rules.championsParalysis125Pct)) }, accentColor = TacticalViolet)
                            TacticalPillButton("Sleep T1/33%/T3", rules.championsRevisedSleep, { onUpdateRuleset(rules.copy(championsRevisedSleep = !rules.championsRevisedSleep)) }, accentColor = TacticalViolet)
                            TacticalPillButton("Freeze 25%/T3", rules.championsRevisedFreeze, { onUpdateRuleset(rules.copy(championsRevisedFreeze = !rules.championsRevisedFreeze)) }, accentColor = TacticalViolet)
                            TacticalPillButton("PP Caps", rules.championsPpCaps, { onUpdateRuleset(rules.copy(championsPpCaps = !rules.championsPpCaps)) }, accentColor = TacticalViolet)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Red Side Opponent", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiDifficulty.entries.forEach { diff ->
                            TacticalPillButton(
                                text = diff.label,
                                selected = arenaState.aiDifficulty == diff,
                                onClick = { onSetAiDifficulty(diff) },
                                accentColor = if (diff == AiDifficulty.OFF) SideBRed else TacticalEmerald,
                                modifier = Modifier.testTag("ai_${diff.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TacticalPillButton(
                            text = if (arenaState.passAndPlay) "Pass & Play ON" else "Pass & Play",
                            selected = arenaState.passAndPlay,
                            onClick = onTogglePassAndPlay,
                            accentColor = TacticalAmber
                        )
                        listOf(0.5f to "0.5×", 1f to "1×", 2f to "2×", 10f to "MAX").forEach { (spd, lbl) ->
                            TacticalPillButton(
                                text = lbl,
                                selected = arenaState.animationSpeed == spd,
                                onClick = { onSetAnimationSpeed(spd) },
                                accentColor = ScannerCyan
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = seedText,
                            onValueChange = { v ->
                                seedText = v.filter { it.isDigit() || it == '-' }
                                seedText.toLongOrNull()?.let(onSetRngSeed)
                            },
                            label = { Text("RNG Seed (reproducible)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("arena_seed_input")
                        )
                        OutlinedButton(onClick = {
                            val r = kotlin.random.Random.nextLong(1000L, 9999999L)
                            seedText = r.toString()
                            onSetRngSeed(r)
                        }) { Text("Random") }
                    }
                }
            }

            // Blue Side Trainer Card(s)
            if (arenaState.sideA.trainers.isNotEmpty()) {
                arenaState.sideA.trainers.forEachIndexed { tIdx, trainer ->
                    item(key = "A_tr_$tIdx") {
                        LobbyTrainerCard(
                            label = trainer.label,
                            roster = trainer.roster,
                            maxSize = trainer.maxTeamSize,
                            statBoostPct = trainer.statBoostPct,
                            shinyMode = shinyMode,
                            accent = SideABlue,
                            softBg = SideABlueSoft,
                            onAddPokemon = { pickingTarget = BattleSideId.SIDE_A to tIdx },
                            onLoadTeam = { loadingTeamTarget = BattleSideId.SIDE_A to tIdx },
                            onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_A, idx, tIdx) },
                            onEdit = { idx -> onEditUnit(BattleSideId.SIDE_A, idx, tIdx) },
                            onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_A, idx, item, tIdx) },
                            onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_A, idx, tera, tIdx) }
                        )
                    }
                }
            } else {
                item {
                    LobbyTrainerCard(
                        label = arenaState.sideA.trainerLabel,
                        roster = arenaState.sideA.roster,
                        maxSize = 6,
                        statBoostPct = 0,
                        shinyMode = shinyMode,
                        accent = SideABlue,
                        softBg = SideABlueSoft,
                        onAddPokemon = { pickingTarget = BattleSideId.SIDE_A to 0 },
                        onLoadTeam = { loadingTeamTarget = BattleSideId.SIDE_A to 0 },
                        onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_A, idx, 0) },
                        onEdit = { idx -> onEditUnit(BattleSideId.SIDE_A, idx, 0) },
                        onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_A, idx, item, 0) },
                        onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_A, idx, tera, 0) }
                    )
                }
            }

            // Red Side Trainer Card(s)
            if (arenaState.sideB.trainers.isNotEmpty()) {
                arenaState.sideB.trainers.forEachIndexed { tIdx, trainer ->
                    item(key = "B_tr_$tIdx") {
                        LobbyTrainerCard(
                            label = trainer.label,
                            roster = trainer.roster,
                            maxSize = trainer.maxTeamSize,
                            statBoostPct = trainer.statBoostPct,
                            shinyMode = shinyMode,
                            accent = SideBRed,
                            softBg = SideBRedSoft,
                            onAddPokemon = { pickingTarget = BattleSideId.SIDE_B to tIdx },
                            onLoadTeam = { loadingTeamTarget = BattleSideId.SIDE_B to tIdx },
                            onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_B, idx, tIdx) },
                            onEdit = { idx -> onEditUnit(BattleSideId.SIDE_B, idx, tIdx) },
                            onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_B, idx, item, tIdx) },
                            onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_B, idx, tera, tIdx) }
                        )
                    }
                }
            } else {
                item {
                    LobbyTrainerCard(
                        label = arenaState.sideB.trainerLabel,
                        roster = arenaState.sideB.roster,
                        maxSize = 6,
                        statBoostPct = 0,
                        shinyMode = shinyMode,
                        accent = SideBRed,
                        softBg = SideBRedSoft,
                        onAddPokemon = { pickingTarget = BattleSideId.SIDE_B to 0 },
                        onLoadTeam = { loadingTeamTarget = BattleSideId.SIDE_B to 0 },
                        onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_B, idx, 0) },
                        onEdit = { idx -> onEditUnit(BattleSideId.SIDE_B, idx, 0) },
                        onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_B, idx, item, 0) },
                        onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_B, idx, tera, 0) }
                    )
                }
            }

            item {
                Button(
                    onClick = onStartBattle,
                    enabled = canStart,
                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("arena_start_battle_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (canStart) "Start ${fmt.label}"
                        else when (fmt) {
                            BattleFormat.TWO_VS_ONE -> "Need ≥1 on A1 & A2 and ≥2 on B"
                            BattleFormat.MULTI_2V2 -> "Need ≥1 on each trainer (A1, A2, B1, B2)"
                            else -> "Need ≥${fmt.activeSlots} Pokémon per side"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    pickingTarget?.let { (sId, tIdx) ->
        QuickDexPickerDialog(
            title = "Add to ${if (sId == BattleSideId.SIDE_A) "Blue" else "Red"} (T${tIdx + 1})",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { pickingTarget = null },
            onPick = { id -> onAddUnitByDexId(sId, id, tIdx); pickingTarget = null }
        )
    }

    loadingTeamTarget?.let { (sId, tIdx) ->
        AlertDialog(
            onDismissRequest = { loadingTeamTarget = null },
            containerColor = TacticalSurface,
            title = { Text("Load Saved Squad") },
            text = {
                if (teams.isEmpty()) Text("No saved squads yet. Create one in the Teams tab.", color = SlateMuted)
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    teams.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onLoadTeam(sId, t, tIdx); loadingTeamTarget = null }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t.name, fontWeight = FontWeight.Bold)
                                Text("${t.members.size}/6", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { loadingTeamTarget = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun LobbyTrainerCard(
    label: String,
    roster: List<BattleUnit>,
    maxSize: Int,
    statBoostPct: Int,
    shinyMode: Boolean,
    accent: Color,
    softBg: Color,
    onAddPokemon: () -> Unit,
    onLoadTeam: () -> Unit,
    onRemove: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onUpdateItem: (Int, HeldItem) -> Unit,
    onUpdateTera: (Int, PokeType?) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                    Text("${roster.size}/$maxSize", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                    if (statBoostPct > 0) {
                        Text(
                            "+$statBoostPct%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TacticalAmber,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(TacticalAmber.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onLoadTeam, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("Load Team", fontSize = 11.sp, color = accent)
                    }
                    Button(
                        onClick = onAddPokemon,
                        enabled = roster.size < maxSize,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Add", fontSize = 11.sp)
                    }
                }
            }

            if (roster.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(softBg).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    Text("No Pokémon yet — tap Add or Load Team", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    roster.forEachIndexed { idx, unit ->
                        var itemMenu by remember { mutableStateOf(false) }
                        var teraMenu by remember { mutableStateOf(false) }
                        Surface(shape = RoundedCornerShape(3.dp), color = softBg, border = BorderStroke(1.dp, accent.copy(alpha = 0.2f))) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PokemonArtwork(unit.displayArtwork(shinyMode), unit.name, 48.dp, accentColor = accent)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${unit.name} · Lv ${unit.level}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("${unit.ability} · HP ${unit.maxHp} · SPE ${unit.stats.spe}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(TacticalPanel)
                                                    .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                                    .clickable { itemMenu = true }
                                                    .padding(horizontal = 8.dp)
                                            ) {
                                                Text(
                                                    unit.heldItem.displayName,
                                                    fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet
                                                )
                                            }
                                            DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                                HeldItem.entries.forEach { itx ->
                                                    DropdownMenuItem(text = { Text("${itx.displayName} (${itx.badgeTag})") }, onClick = { onUpdateItem(idx, itx); itemMenu = false })
                                                }
                                            }
                                        }
                                        Box {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(TacticalPanel)
                                                    .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                                    .clickable { teraMenu = true }
                                                    .padding(horizontal = 8.dp)
                                            ) {
                                                Text(
                                                    "Tera ${unit.teraType?.shortName ?: "—"}",
                                                    fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = unit.teraType?.color ?: SlateMuted
                                                )
                                            }
                                            DropdownMenu(expanded = teraMenu, onDismissRequest = { teraMenu = false }) {
                                                PokeType.entries.forEach { t ->
                                                    DropdownMenuItem(text = { Text(t.displayName) }, onClick = { onUpdateTera(idx, t); teraMenu = false })
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { onEdit(idx) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${unit.name}", tint = accent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRemove(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${unit.name}", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveBattleArena(
    state: BattleArenaState,
    shinyMode: Boolean,
    onToggleShiny: () -> Unit,
    onExitToSetup: () -> Unit,
    onSelectAction: (BattleSlotId, BattleAction) -> Unit,
    onSetSelectingSlot: (BattleSlotId) -> Unit,
    onExecuteTurn: () -> Unit,
    onUndoTurn: () -> Unit,
    onSaveReplay: () -> Unit,
    onForcedSwitch: (BattleSlotId, Int) -> Unit,
    onSetWeather: (Weather) -> Unit,
    onSetTerrain: (Terrain) -> Unit,
    onToggleTrickRoom: () -> Unit,
    onToggleHazard: (BattleSideId, String) -> Unit,
    onTogglePreview: () -> Unit,
    onInflictStatus: (BattleSlotId, MajorStatus) -> Unit,
    onApplyGameMaster: (BattleArenaState) -> Unit,
    onRematch: () -> Unit,
    lastBattleOutcome: com.example.domain.RecordedBattleOutcome? = null,
    partySummaries: List<com.example.ui.components.PostBattleMemberSummary> = emptyList(),
    lootLabels: List<String> = emptyList(),
    difficultyBadge: String? = null,
    sessionResultRecorded: String? = null,
    onRecordWildResult: (String) -> Unit = {},
    sessionWallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    onThrowBagBall: (String) -> Unit = {},
    onUseBagMedicine: (itemKey: String, slotId: BattleSlotId, rosterIndex: Int) -> String = { _, _, _ -> "" },
    modifier: Modifier = Modifier
) {
    androidx.activity.compose.BackHandler(onBack = onExitToSetup)
    val isDoubles = state.format.isMultiOrDoubles
    val haptics = LocalHapticFeedback.current
    var muted by remember { mutableStateOf(false) }
    var gmSlot by remember { mutableStateOf<BattleSlotId?>(null) }
    var showBagDrawer by remember { mutableStateOf(false) }
    var revealedSide by remember(state.field.turnNumber, state.passAndPlay) { mutableStateOf<BattleSideId?>(if (state.passAndPlay) null else state.selectingSlot.side) }
    var wantTera by remember(state.selectingSlot, state.field.turnNumber) { mutableStateOf(false) }
    var selectedTarget by remember(state.selectingSlot, state.field.turnNumber) {
        mutableStateOf(
            if (state.selectingSlot.side == BattleSideId.SIDE_A) BattleSlotId.B1 else BattleSlotId.A1
        )
    }
    var showSwitchPanel by remember { mutableStateOf(false) }
    var showFieldPanel by remember { mutableStateOf(false) }
    var showBanner by remember { mutableStateOf(false) }

    val speedDiv = state.animationSpeed.coerceAtLeast(0.5f)
    val instant = state.animationSpeed >= 10f
    val animSpeedEnum = when {
        instant -> BattleAnimSpeed.MAX
        speedDiv >= 1.8f -> BattleAnimSpeed.FAST
        else -> BattleAnimSpeed.NORMAL
    }
    val stageTurf = remember(state.field.terrain, state.field.weather) {
        BattleFxEngine.resolveTurf(state.field.terrain, state.field.weather)
    }

    // Prewarm sprites for active + bench rosters when a battle starts or changes
    val battleContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(state.sideA.roster.size, state.sideB.roster.size, shinyMode) {
        val ids = (state.sideA.roster + state.sideB.roster).map { it.pokemonId }.distinct()
        SpriteRequestFactory.prefetchIds(battleContext, ids, shinyMode, SpriteRequestFactory.SizeBucket.ICON)
    }

    // Hit-stop, micro-shake, damage blink & type-coded pixel FX state
    val shakeOffset = remember { Animatable(0f) }
    val lungeOffset = remember { Animatable(0f) }
    val fxProgress = remember { Animatable(0f) }
    var activeFx by remember { mutableStateOf<BattleFxSpec?>(null) }
    var stageShakeX by remember { mutableStateOf(0f) }
    var blinkPulse by remember { mutableStateOf(false) }
    var activeFlashIsCrit by remember { mutableStateOf(false) }

    LaunchedEffect(state.animCue.sequence) {
        if (state.animCue.sequence > 0L) {
            if (state.animCue.bannerText != null) showBanner = true
            if (!muted) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

            val recentEvents = state.events.take(3)
            val latestTone = recentEvents.firstOrNull()?.tone
            val moveType = state.animCue.attackerSlot?.let { slot ->
                val act = state.pendingActions[slot]
                if (act is BattleAction.UseMove) state.unitAt(slot)?.moves?.getOrNull(act.moveIndex)?.type else null
            } ?: state.animCue.attackerSlot?.let { state.unitAt(it)?.types?.firstOrNull() }
                ?: com.example.domain.PokeType.NORMAL
            val isCrit = recentEvents.any { it.text.contains("crit", ignoreCase = true) }
            val eff = when {
                recentEvents.any { it.text.contains("super", ignoreCase = true) } -> 2.0
                latestTone == com.example.domain.BattleEventTone.SUPER -> 1.5
                else -> 1.0
            }
            val fxSpec = BattleFxEngine.resolveFx(
                type = moveType,
                effectiveness = eff,
                isCrit = isCrit,
                damageFraction = if (state.animCue.hitSlots.isNotEmpty()) 0.35f else 0f,
                speed = animSpeedEnum,
                reducedMotion = instant
            )
            activeFx = fxSpec
            activeFlashIsCrit = isCrit

            try {
                if (!instant) {
                    lungeOffset.animateTo(14f, tween((75f / speedDiv).toInt().coerceAtLeast(16)))
                    // Authentic 2–4 frame hit-stop freeze on contact
                    if (state.animCue.hitSlots.isNotEmpty() && fxSpec.hitStopMs > 0L) {
                        blinkPulse = true
                        delay(fxSpec.hitStopMs)
                    }
                    fxProgress.snapTo(0.01f)
                    fxProgress.animateTo(1f, tween(fxSpec.fxDurationMs.toInt().coerceAtLeast(80)))
                    blinkPulse = false
                    lungeOffset.animateTo(0f, spring(stiffness = 460f * speedDiv))
                    if (state.animCue.hitSlots.isNotEmpty()) {
                        val amp = fxSpec.shakeAmplitudeDp * 2.2f
                        val pattern = listOf(-amp, amp, -amp * 0.6f, amp * 0.6f, 0f)
                        for (d in pattern) {
                            stageShakeX = if (eff >= 2.0 || isCrit) d * 0.45f else 0f
                            shakeOffset.animateTo(d, tween((34f / speedDiv).toInt().coerceAtLeast(12)))
                        }
                    }
                } else {
                    fxProgress.snapTo(0f)
                }
            } finally {
                activeFx = null
                blinkPulse = false
                activeFlashIsCrit = false
                stageShakeX = 0f
                shakeOffset.snapTo(0f)
                lungeOffset.snapTo(0f)
            }
            if (showBanner) {
                delay(if (instant) 650L else (1600f / speedDiv).toLong().coerceAtLeast(420L))
                showBanner = false
            }
        }
    }

    val selectingSlot = state.selectingSlot
    val selectingSide = state.sideOf(selectingSlot)
    val selectingUnit = state.unitAt(selectingSlot)
    val oppSideId = if (selectingSlot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
    val oppSlots = BattleSlotId.forSide(oppSideId, state.format)
    val effectiveTargetSlot = selectedTarget.takeIf { it.side == oppSideId && state.unitAt(it)?.isFainted == false }
        ?: oppSlots.firstOrNull { state.unitAt(it)?.isFainted == false }
        ?: oppSlots.first()
    val targetUnit = state.unitAt(effectiveTargetSlot)?.takeIf { !it.isFainted }
    val targetSide = state.sideOf(effectiveTargetSlot)

    val curGmSlot = gmSlot
    if (curGmSlot != null) {
        GameMasterDialog(
            state = state,
            slot = curGmSlot,
            onApply = { next ->
                if (!muted) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onApplyGameMaster(next)
            },
            onDismiss = { gmSlot = null }
        )
    }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Top Arena Controls Bar
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitToSetup) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit arena") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Turn ${state.field.turnNumber} · ${state.format.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${state.sideA.trainerLabel} vs ${state.sideB.trainerLabel} · ${state.ruleset.mode.label}", style = MaterialTheme.typography.labelSmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { muted = !muted }, modifier = Modifier.testTag("arena_mute_button")) {
                    Icon(if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = if (muted) "Unmute haptics" else "Mute haptics", tint = if (muted) SlateMuted else TacticalAmber)
                }
                IconButton(onClick = onUndoTurn, enabled = state.canUndo, modifier = Modifier.testTag("arena_undo_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo turn", tint = if (state.canUndo) ScannerCyan else SlateMuted.copy(alpha = 0.4f))
                }
                IconButton(onClick = onTogglePreview) {
                    Icon(if (state.showDamagePreview) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle damage preview", tint = ScannerCyan)
                }
                IconButton(onClick = onSaveReplay, modifier = Modifier.testTag("arena_save_replay_button")) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save replay", tint = TacticalEmerald)
                }
                IconButton(onClick = onToggleShiny) {
                    Icon(Icons.Rounded.Grade, contentDescription = "Shiny toggle", tint = if (shinyMode) TacticalAmber else SlateMuted)
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        val stageBlock: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.5.dp, TacticalBorder),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(if (isDoubles) 290.dp else 235.dp)) {
                        Image(
                            painter = painterResource(R.drawable.img_daylight_arena_1797872531853),
                            contentDescription = "Daylight battle stadium",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Theme-aware flat translucent readability scrim (no vertical gradient)
                        val scrimColor = if (com.example.ui.theme.LocalDexColors.current.isDark) {
                            Color.Black.copy(alpha = 0.34f)
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        }
                        Box(
                            modifier = Modifier.fillMaxSize().background(scrimColor)
                        )
                        // Weather + Terrain Dynamic Pixel Canvas Overlay (draw-phase deferred)
                        com.example.ui.components.PixelBattleWeatherAndTerrainOverlay(
                            weather = state.field.weather,
                            terrain = state.field.terrain,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Active Field Timers Pill Strip (Top Center)
                        Row(
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (state.field.weather != Weather.NONE) MiniFieldChip(state.field.weather.label, TacticalAmber)
                            if (state.field.terrain != Terrain.NONE) MiniFieldChip(state.field.terrain.label, TacticalEmerald)
                            if (state.field.trickRoomTurns > 0) MiniFieldChip("TR ${state.field.trickRoomTurns}", TacticalViolet)
                        }

                        // Ability Activation Banner
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showBanner && state.animCue.bannerText != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel.copy(alpha = 0.96f),
                                border = BorderStroke(1.5.dp, TacticalBorderBright),
                                shadowElevation = 0.dp
                            ) {
                                Text(
                                    text = state.animCue.bannerText ?: "",
                                    color = IceWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Active Unit Plates with DS Gen 4-5 Elliptical Turf Platforms & Isolated Pixel Move FX
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = stageShakeX }
                                .padding(horizontal = 10.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Red Side (B1, and B2 in Doubles)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                HazardChipRow(state.sideB, SideBRed)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BattleSlotId.forSide(BattleSideId.SIDE_B, state.format).forEach { slot ->
                                        val u = state.unitAt(slot)
                                        val isHit = slot in state.animCue.hitSlots
                                        val isAttacker = slot == state.animCue.attackerSlot
                                        Box(modifier = Modifier.weight(1f)) {
                                            PixelBattleTurfPlatform(
                                                turf = stageTurf,
                                                isEnemy = true,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth(0.92f)
                                                    .height(22.dp)
                                            )
                                            BattleStageUnitPlate(
                                                slot = slot,
                                                unit = u,
                                                gmBadges = state.gm.bonusBadgesFor(slot),
                                                shinyMode = shinyMode,
                                                accent = SideBRed,
                                                isSelected = slot == selectingSlot || (isDoubles && slot == selectedTarget),
                                                offsetX = 0f,
                                                hitBlink = isHit && blinkPulse,
                                                onOpenGm = { gmSlot = slot },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 6.dp)
                                                    .graphicsLayer {
                                                        translationX = if (isHit) shakeOffset.value else if (isAttacker) -lungeOffset.value else 0f
                                                    }
                                                    .clickable {
                                                        gmSlot = slot
                                                    }
                                            )
                                            if (isHit && activeFx != null) {
                                                PixelMoveFxOverlay(
                                                    fx = activeFx,
                                                    progressProvider = { fxProgress.value },
                                                    modifier = Modifier.matchParentSize()
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Blue Side (A1, and A2 in Doubles)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BattleSlotId.forSide(BattleSideId.SIDE_A, state.format).forEach { slot ->
                                        val u = state.unitAt(slot)
                                        val isHit = slot in state.animCue.hitSlots
                                        val isAttacker = slot == state.animCue.attackerSlot
                                        Box(modifier = Modifier.weight(1f)) {
                                            PixelBattleTurfPlatform(
                                                turf = stageTurf,
                                                isEnemy = false,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth(0.96f)
                                                    .height(24.dp)
                                            )
                                            BattleStageUnitPlate(
                                                slot = slot,
                                                unit = u,
                                                gmBadges = state.gm.bonusBadgesFor(slot),
                                                shinyMode = shinyMode,
                                                accent = SideABlue,
                                                isSelected = slot == selectingSlot || (isDoubles && slot == selectedTarget),
                                                offsetX = 0f,
                                                hitBlink = isHit && blinkPulse,
                                                onOpenGm = { gmSlot = slot },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 6.dp)
                                                    .graphicsLayer {
                                                        translationX = if (isHit) shakeOffset.value else if (isAttacker) lungeOffset.value else 0f
                                                    }
                                                    .clickable {
                                                        gmSlot = slot
                                                    }
                                            )
                                            if (isHit && activeFx != null) {
                                                PixelMoveFxOverlay(
                                                    fx = activeFx,
                                                    progressProvider = { fxProgress.value },
                                                    modifier = Modifier.matchParentSize()
                                                )
                                            }
                                        }
                                    }
                                }
                                HazardChipRow(state.sideA, SideABlue)
                            }
                        }
                        if (blinkPulse && activeFx != null) {
                            val flashTint = if (activeFlashIsCrit) Color.White else Color(activeFx?.accentHex ?: 0xFFFFFFFFL)
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(flashTint.copy(alpha = if (activeFlashIsCrit) 0.24f else 0.14f))
                            )
                        }
                    }
            }
        }

        // 1b. Turn Order Preview Strip (effective speed order accounting for Trick Room & Tailwind)
        val speedOrderBlock: @Composable () -> Unit = {
                fun computedSpe(slot: BattleSlotId, unit: BattleUnit): Int {
                    val side = state.sideOf(slot)
                    var spe = unit.effectiveSpeed
                    if (side.tailwindTurns > 0) spe *= 2
                    val gmMult = state.gm.percentMultiplierFor(slot, com.example.domain.BattleStatKind.SPE)
                    val gmFlat = state.gm.flatDeltaFor(slot, com.example.domain.BattleStatKind.SPE)
                    return ((spe + gmFlat) * gmMult).toInt().coerceAtLeast(1)
                }
                val ordered = state.activeSlots()
                    .mapNotNull { slot -> state.unitAt(slot)?.takeIf { !it.isFainted }?.let { slot to it } }
                    .sortedByDescending { (slot, unit) ->
                        val eff = computedSpe(slot, unit)
                        if (state.field.trickRoomTurns > 0) -eff else eff
                    }
                if (ordered.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            Text(
                                if (state.field.trickRoomTurns > 0) "ORDER (TR)" else "SPEED ORDER",
                                fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp,
                                color = SlateMuted, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(ordered, key = { (slot, _) -> slot.name }) { (slot, unit) ->
                            val c = if (slot.side == BattleSideId.SIDE_A) SideABlue else SideBRed
                            Surface(shape = RoundedCornerShape(6.dp), color = c.copy(alpha = 0.12f), border = BorderStroke(0.5.dp, c)) {
                                Text(
                                    "${slot.label} ${unit.name.take(7)} (${computedSpe(slot, unit)})",
                                    fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp,
                                    color = c, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
            }
        }

        // 2. Victory Banner / Forced Switch / Action Deck
        val commandDeckBlock: @Composable () -> Unit = {
            if (state.winner != null) {
                val winLabel = if (state.winner == BattleSideId.SIDE_A) state.sideA.trainerLabel else state.sideB.trainerLabel
                val winColor = if (state.winner == BattleSideId.SIDE_A) SideABlue else SideBRed
                BattleVictoryBanner(
                    winnerLabel = winLabel,
                    winnerColor = winColor,
                    turnNumber = state.field.turnNumber,
                    sideAKos = state.sideB.faintedCount,
                    sideBKos = state.sideA.faintedCount,
                    sideALabel = state.sideA.trainerLabel,
                    sideBLabel = state.sideB.trainerLabel,
                    onRematch = onRematch,
                    onSaveReplay = onSaveReplay
                )
                if (lastBattleOutcome != null) {
                    Spacer(Modifier.height(8.dp))
                    com.example.ui.components.BattleSessionResultBar(
                        outcome = lastBattleOutcome,
                        recordedMessage = sessionResultRecorded,
                        onRecordWildResult = onRecordWildResult,
                        partySummaries = partySummaries,
                        lootLabels = lootLabels,
                        difficultyBadge = difficultyBadge
                    )
                }
            } else if (state.forcedSwitchSlots.isNotEmpty()) {
                // 3. Forced Switch Prompt
                val forcedSlot = state.forcedSwitchSlots.first()
                val fSide = state.sideOf(forcedSlot)
                TacticalPanelCard(borderColor = TacticalAmber) {
                        val fTrainer = fSide.trainerAt(forcedSlot.position)
                        Text("Replace fainted unit (${forcedSlot.label} · ${fTrainer.label})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TacticalAmber)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(fSide.healthyBenchForPosition(forcedSlot.position, state.format), key = { it }) { benchIdx ->
                                val bUnit = fTrainer.roster[benchIdx]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(1.dp, TacticalBorder),
                                    modifier = Modifier.clickable { onForcedSwitch(forcedSlot, benchIdx) }
                                ) {
                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PokemonArtwork(bUnit.displayArtwork(shinyMode), bUnit.name, 36.dp)
                                        Column {
                                            Text(bUnit.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text("${bUnit.currentHp}/${bUnit.maxHp} HP", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
                                        }
                                    }
                                }
                            }
                        }
                }
            } else {
                // 4. Two-Sided Action Deck (Controls A1, A2, B1, B2)
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        // Active Slot Tabs with Ready Checkmarks
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.activeSlots().forEach { slot ->
                                val u = state.unitAt(slot)
                                val ready = state.pendingActions.containsKey(slot)
                                val isSelected = slot == selectingSlot
                                val accent = if (slot.side == BattleSideId.SIDE_A) SideABlue else SideBRed
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) accent else accent.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.weight(1f).clickable { onSetSelectingSlot(slot) }
                                ) {
                                    Row(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        if (ready) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (isSelected) Color.White else TacticalEmerald, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        val queuedSkip = state.pendingActions[slot] is BattleAction.Pass
                                        Text(
                                            text = when {
                                                queuedSkip -> "${slot.label} SKIP"
                                                u != null -> "${slot.label} ${u.name.take(6)}"
                                                else -> slot.label
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else accent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (state.passAndPlay && revealedSide != selectingSlot.side) {
                            Spacer(Modifier.height(10.dp))
                            val targetColor = if (selectingSlot.side == BattleSideId.SIDE_A) SideABlue else SideBRed
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = targetColor.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, targetColor),
                                modifier = Modifier.fillMaxWidth().clickable { revealedSide = selectingSlot.side }
                            ) {
                                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = "Reveal choices", tint = targetColor)
                                    Text("Pass device to ${selectingSide.trainerLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = targetColor)
                                    Text("Tap to reveal ${selectingSlot.label}'s moves (opposing choices are hidden)", style = MaterialTheme.typography.bodySmall, color = SlateMuted, textAlign = TextAlign.Center)
                                }
                            }
                        } else if (selectingUnit != null && !selectingUnit.isFainted) {
                            Spacer(Modifier.height(10.dp))
                            // Doubles target selector + Tera + Switch + Field toggle row
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isDoubles) {
                                    oppSlots.forEach { tSlot ->
                                        val tu = state.unitAt(tSlot)
                                        if (tu != null && !tu.isFainted) {
                                            TacticalPillButton(
                                                text = "→ ${tSlot.label} ${tu.name.take(7)}",
                                                selected = effectiveTargetSlot == tSlot,
                                                onClick = { selectedTarget = tSlot },
                                                accentColor = if (oppSideId == BattleSideId.SIDE_A) SideABlue else SideBRed
                                            )
                                        }
                                    }
                                }
                                if (state.ruleset.allowTerastallization && !selectingSide.hasUsedTera && selectingUnit.teraType != null) {
                                    TacticalPillButton(
                                        text = if (wantTera) "[T] TERA ON" else "TERA ${selectingUnit.teraType.shortName}",
                                        selected = wantTera,
                                        onClick = { wantTera = !wantTera },
                                        accentColor = TacticalViolet
                                    )
                                }
                                val skipSelected = state.pendingActions[selectingSlot] is BattleAction.Pass
                                TacticalPillButton(
                                    text = if (skipSelected) "Skip ✓" else "Skip",
                                    selected = skipSelected,
                                    onClick = { onSelectAction(selectingSlot, BattleAction.Pass) },
                                    accentColor = SlateMuted,
                                    modifier = Modifier.testTag("arena_skip_button_${selectingSlot.label.lowercase()}")
                                )
                                TacticalPillButton(text = "Switch", selected = showSwitchPanel, onClick = { showSwitchPanel = !showSwitchPanel }, accentColor = TacticalAmber)
                                TacticalPillButton(
                                    text = "Bag (${sessionWallet.totalBagItems})",
                                    selected = showBagDrawer,
                                    onClick = { showBagDrawer = true },
                                    accentColor = ScannerCyan,
                                    modifier = Modifier.testTag("arena_bag_button")
                                )
                                TacticalPillButton(text = "Field/Hz", selected = showFieldPanel, onClick = { showFieldPanel = !showFieldPanel }, accentColor = TacticalEmerald)
                            }

                            Spacer(Modifier.height(8.dp))

                            if (showSwitchPanel) {
                                val bench = selectingSide.healthyBenchForPosition(selectingSlot.position, state.format)
                                val owningRoster = selectingSide.trainerAt(selectingSlot.position).roster
                                if (bench.isEmpty()) Text("No healthy bench Pokémon left.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(bench, key = { it }) { idx ->
                                        val bu = owningRoster[idx]
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ObsidianBg,
                                            border = BorderStroke(1.dp, TacticalBorder),
                                            modifier = Modifier.clickable {
                                                onSelectAction(selectingSlot, BattleAction.SwitchTo(idx))
                                                showSwitchPanel = false
                                            }
                                        ) {
                                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                                                Text("${bu.name} (${bu.currentHp} HP)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // 2x2 Move Cards with Live Damage Preview
                                val moves = selectingUnit.moves
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    moves.chunked(2).forEachIndexed { rowIdx, pair ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            pair.forEachIndexed { colIdx, move ->
                                                val moveIdx = rowIdx * 2 + colIdx
                                                val blockReason = remember(selectingUnit, moveIdx) {
                                                    BattleEngine.isMoveBlockedForUnit(selectingUnit, moveIdx)
                                                }
                                                val isLockedOut = blockReason != null
                                                val pending = state.pendingActions[selectingSlot]
                                                val isPicked = pending is BattleAction.UseMove && pending.moveIndex == moveIdx
                                                val supportLvl = move.supportLevel
                                                val preview = remember(
                                                    state.showDamagePreview,
                                                    selectingUnit,
                                                    targetUnit,
                                                    move,
                                                    state.field,
                                                    targetSide,
                                                    wantTera,
                                                    isDoubles,
                                                    selectingSide
                                                ) {
                                                    if (state.showDamagePreview && targetUnit != null && (move.power ?: 0) > 0) {
                                                        BattleEngine.previewDamage(
                                                            attacker = selectingUnit,
                                                            defender = targetUnit,
                                                            move = move,
                                                            field = state.field,
                                                            defenderSide = targetSide,
                                                            terastallizeNow = wantTera,
                                                            isDoubles = isDoubles,
                                                            attackerSide = selectingSide
                                                        )
                                                    } else null
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isPicked) move.type.color else move.type.color.copy(alpha = 0.12f),
                                                    border = BorderStroke(if (isPicked) 2.dp else 1.dp, move.type.color.copy(alpha = if (isLockedOut) 0.25f else 0.72f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .alpha(if (isLockedOut) 0.5f else 1f)
                                                        .clickable(enabled = !isLockedOut) {
                                                            onSelectAction(
                                                                selectingSlot,
                                                                BattleAction.UseMove(moveIdx, wantTera, if (isDoubles) effectiveTargetSlot else null)
                                                            )
                                                        }
                                                ) {
                                                    val pickedLum = 0.2126f * move.type.color.red + 0.7152f * move.type.color.green + 0.0722f * move.type.color.blue
                                                    val pickedInk = if (pickedLum > 0.45f) Color(0xFF141310) else Color.White
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                            Text(move.displayName, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = if (isPicked) pickedInk else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                            Text("${move.currentPp}/${move.maxPp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = if (isPicked) pickedInk.copy(alpha = 0.85f) else SlateMuted)
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Text(move.type.shortName, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (isPicked) pickedInk else move.type.color)
                                                            if (isDoubles && move.isSpreadMove) Text("¾× ALL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isPicked) pickedInk else TacticalViolet)
                                                            if (move.priority != 0) Text("${if (move.priority > 0) "+" else ""}${move.priority}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isPicked) pickedInk else TacticalAmber)
                                                            if (supportLvl != MoveSupportLevel.FULL) {
                                                                Text(
                                                                    supportLvl.label,
                                                                    fontSize = 8.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isPicked) pickedInk else if (supportLvl == MoveSupportLevel.UNSUPPORTED) SensorCrimson else TacticalAmber
                                                                )
                                                            }
                                                        }
                                                        if (blockReason != null) {
                                                            Text(blockReason, fontSize = 9.5.sp, color = SensorCrimson, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        } else if (preview != null) {
                                                            val curHp = targetUnit?.currentHp?.coerceAtLeast(1) ?: 1
                                                            val koTag = when {
                                                                preview.minDamage >= curHp -> "OHKO"
                                                                preview.maxDamage >= curHp -> "roll KO"
                                                                preview.minDamage * 2 >= curHp -> "2HKO"
                                                                else -> null
                                                            }
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "${preview.minPercent.roundToInt()}–${preview.maxPercent.roundToInt()}% · ${MainlineMechanics.formatMultiplier(preview.typeEffectiveness)}",
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isPicked) pickedInk else when {
                                                                        preview.typeEffectiveness >= 2.0 -> TacticalEmerald
                                                                        preview.typeEffectiveness <= 0.5 -> SensorCrimson
                                                                        else -> SlateMuted
                                                                    }
                                                                )
                                                                if (koTag != null) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .clip(RoundedCornerShape(4.dp))
                                                                            .background(
                                                                                if (isPicked) pickedInk.copy(alpha = 0.22f)
                                                                                else if (koTag == "OHKO") SensorCrimson
                                                                                else TacticalAmber
                                                                            )
                                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = koTag,
                                                                            fontFamily = JetBrainsMonoFontFamily,
                                                                            fontSize = 8.5.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = if (isPicked) pickedInk else DarkInk
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        } else if (move.supportNote.isNotBlank()) {
                                                            Text(move.supportNote, fontSize = 9.sp, color = if (isPicked) pickedInk.copy(alpha = 0.85f) else SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            // Tabletop Quick Field, Hazard & Status Controls
                            AnimatedVisibility(visible = showFieldPanel) {
                                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("WEATHER & TERRAIN", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(Weather.entries, key = { it.name }) { w -> TacticalPillButton(w.label, state.field.weather == w, { onSetWeather(w) }, accentColor = TacticalAmber) }
                                        item(key = "tr_toggle") { TacticalPillButton(if (state.field.trickRoomTurns > 0) "TR ON" else "TR OFF", state.field.trickRoomTurns > 0, onToggleTrickRoom, accentColor = TacticalViolet) }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(Terrain.entries, key = { it.name }) { t -> TacticalPillButton(t.label, state.field.terrain == t, { onSetTerrain(t) }, accentColor = TacticalEmerald) }
                                    }
                                    Text("HAZARDS (${selectingSide.trainerLabel})", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("SR", "SPK", "TSPK", "WEB", "CLEAR").forEach { hz ->
                                            TacticalPillButton(hz, false, { onToggleHazard(selectingSlot.side, hz) }, accentColor = if (hz == "CLEAR") TacticalEmerald else SensorCrimson)
                                        }
                                    }
                                    Text("STATUS (${selectingUnit.name})", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(MajorStatus.entries, key = { it.name }) { st ->
                                            TacticalPillButton(st.code, selectingUnit.status == st, { onInflictStatus(selectingSlot, st) }, accentColor = TacticalAmber)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onExecuteTurn,
                                enabled = state.allLivingSlotsReady(),
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("arena_resolve_turn_button")
                            ) {
                                Text(
                                    if (state.allLivingSlotsReady()) "Resolve Turn ${state.field.turnNumber}"
                                    else "Pick moves for all active slots",
                                    fontWeight = FontWeight.Bold
                                )
                        }
                    }
                }
            }
        }

        // 5. Play-by-Play Battle Feed
        val battleFeedBlock: @Composable () -> Unit = {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Battle Feed (${state.events.size})", accent = ScannerCyan)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.events.take(18).forEach { ev ->
                            val color = when (ev.tone) {
                                BattleEventTone.SIDE_A -> SideABlue
                                BattleEventTone.SIDE_B -> SideBRed
                                BattleEventTone.SUPER -> TacticalEmerald
                                BattleEventTone.RESIST -> SlateMuted
                                BattleEventTone.ITEM -> TacticalViolet
                                BattleEventTone.STATUS -> TacticalAmber
                                BattleEventTone.KO -> SensorCrimson
                                BattleEventTone.TERA -> TacticalViolet
                                BattleEventTone.ABILITY -> ScannerCyan
                                BattleEventTone.HAZARD -> Color(0xFFB45309)
                                BattleEventTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                Text("T${ev.turn}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Bold)
                                Text(ev.text, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = if (ev.tone in setOf(BattleEventTone.KO, BattleEventTone.ABILITY, BattleEventTone.TERA)) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth >= 720.dp) {
                Row(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1.05f).fillMaxHeight(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "stage") { stageBlock() }
                        item(key = "feed") { battleFeedBlock() }
                    }
                    VerticalDivider(color = TacticalBorder)
                    LazyColumn(
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "speed_order") { speedOrderBlock() }
                        item(key = "command_deck") { commandDeckBlock() }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "stage") { stageBlock() }
                    item(key = "speed_order") { speedOrderBlock() }
                    item(key = "command_deck") { commandDeckBlock() }
                    item(key = "feed") { battleFeedBlock() }
                }
            }
        }
    }

    if (showBagDrawer) {
        val foeTarget = BattleSlotId.forSide(BattleSideId.SIDE_B, state.format)
            .firstNotNullOfOrNull { slot -> state.unitAt(slot)?.takeIf { !it.isFainted } }
        val allySlot = if (selectingSlot.side == BattleSideId.SIDE_A) selectingSlot else BattleSlotId.A1
        val allyRoster = if (state.sideA.trainers.isNotEmpty()) {
            state.sideA.trainers[state.sideA.trainerOwnerIndex(allySlot.position)].roster
        } else {
            state.sideA.roster
        }
        com.example.ui.components.BagInventoryDrawer(
            wallet = sessionWallet,
            inBattleTarget = foeTarget,
            inBattleTurn = state.field.turnNumber,
            inBattlePlayerLevel = state.unitAt(allySlot)?.level ?: 50,
            inBattleAllies = allyRoster,
            canThrowBall = state.isBattleActive && state.winner == null && foeTarget != null,
            onThrowBall = onThrowBagBall,
            onUseMedicineInBattle = { itemKey, rosterIdx ->
                onUseBagMedicine(itemKey, allySlot, rosterIdx)
            },
            onDismiss = { showBagDrawer = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BattleStageUnitPlate(
    slot: BattleSlotId,
    unit: BattleUnit?,
    gmBadges: List<String> = emptyList(),
    shinyMode: Boolean,
    accent: Color,
    isSelected: Boolean,
    offsetX: Float,
    hitBlink: Boolean = false,
    onOpenGm: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val flashAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (hitBlink || kotlin.math.abs(offsetX) > 2f) 0.52f else 0f,
        animationSpec = tween(durationMillis = 65),
        label = "unit_hit_flash"
    )
    val faintDrop by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (unit?.isFainted == true) 18f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "unit_faint_drop"
    )
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = TacticalSurface.copy(alpha = 0.94f),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else TacticalBorderBright),
        shadowElevation = 2.dp,
        modifier = modifier.offset { IntOffset(offsetX.roundToInt(), faintDrop.roundToInt()) }
    ) {
        if (unit == null) {
            Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                Text("${slot.label} Empty", fontSize = 10.sp, color = SlateMuted)
            }
        } else {
            val stageChips = unit.statStageChips()
            val volatileChips = unit.volatileChips()
            Box {
            Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp).alpha(if (unit.isFainted) 0.35f else 1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (unit.isTerastallized) {
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, TacticalViolet, CircleShape))
                        }
                        PokemonArtwork(unit.displayArtwork(shinyMode || unit.isShiny), unit.name, 40.dp, accentColor = if (unit.isTerastallized) TacticalViolet else accent)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(unit.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (unit.status != MajorStatus.NONE) StatusBadge(unit.status)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = TacticalAmber.copy(alpha = 0.18f),
                                border = BorderStroke(0.5.dp, TacticalAmber),
                                modifier = Modifier
                                    .padding(start = 3.dp)
                                    .clickable(onClick = onOpenGm)
                                    .testTag("gm_open_${slot.label.lowercase()}")
                            ) {
                                Text("GM", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TacticalAmber, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        TacticalHpBar(currentHp = unit.currentHp, maxHp = unit.maxHp, height = 6.dp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${unit.currentHp}/${unit.maxHp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
                            Text(if (unit.isTerastallized) "T:${unit.teraType?.shortName ?: ""}" else unit.activeItem.badgeTag, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (unit.isTerastallized) TacticalViolet else accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (stageChips.isNotEmpty() || volatileChips.isNotEmpty() || gmBadges.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        stageChips.forEach { (label, positive) ->
                            val bg = if (positive) TacticalEmerald else SensorCrimson
                            Surface(shape = RoundedCornerShape(4.dp), color = bg.copy(alpha = 0.16f), border = BorderStroke(0.5.dp, bg)) {
                                Text(label, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = bg, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        volatileChips.forEach { tag ->
                            Surface(shape = RoundedCornerShape(4.dp), color = TacticalViolet.copy(alpha = 0.15f)) {
                                Text(tag, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TacticalViolet, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                        // Separate GM timed/persistent bonuses row pills
                        gmBadges.forEach { tag ->
                            Surface(shape = RoundedCornerShape(4.dp), color = TacticalAmber.copy(alpha = 0.22f), border = BorderStroke(0.5.dp, TacticalAmber)) {
                                Text(tag, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TacticalAmber, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                        }
                    }
                }
            }
            if (flashAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.White.copy(alpha = flashAlpha))
                )
            }
            }
        }
    }
}

@Composable
private fun HazardChipRow(side: BattleSideState, accent: Color) {
    val chips = buildList {
        addAll(side.hazards.summaryChips())
        if (side.reflectTurns > 0) add("REF ${side.reflectTurns}")
        if (side.lightScreenTurns > 0) add("LS ${side.lightScreenTurns}")
        if (side.auroraVeilTurns > 0) add("VEIL ${side.auroraVeilTurns}")
        if (side.tailwindTurns > 0) add("TW ${side.tailwindTurns}")
    }
    if (chips.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        chips.forEach { c ->
            Surface(shape = RoundedCornerShape(5.dp), color = accent.copy(alpha = 0.85f)) {
                Text(c, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun MiniFieldChip(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = color) {
        Text(text, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun WeatherParticleOverlay(weather: Weather, modifier: Modifier = Modifier) {
    if (weather == Weather.NONE) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val reducedMotion = remember(context) {
        com.example.ui.map.DevicePerfDetector.loadReducedMotion(context)
    }
    val phaseState = if (reducedMotion) {
        remember { mutableStateOf(0.35f) }
    } else {
        val transition = rememberInfiniteTransition(label = "weather_anim")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "weather_phase"
        )
    }
    Canvas(modifier = modifier) {
        val phase = phaseState.value
        when (weather) {
            Weather.SUN -> {
                // Stepped crisp flat sun disc rings (zero blurred radial gradient)
                val sunCenter = Offset(size.width * 0.88f, size.height * 0.14f)
                drawCircle(color = Color(0xFFFDE047).copy(alpha = 0.16f), radius = size.minDimension * 0.42f, center = sunCenter)
                drawCircle(color = Color(0xFFFEF08A).copy(alpha = 0.24f), radius = size.minDimension * 0.24f, center = sunCenter)
            }
            Weather.RAIN -> {
                for (i in 0..26) {
                    val x = ((i * 53f + phase * 180f) % size.width)
                    val y = ((i * 41f + phase * size.height * 1.4f) % size.height)
                    val alpha = if ((i and 1) == 0) 0.48f else 0.24f
                    val len = if ((i and 1) == 0) 28f else 18f
                    drawLine(Color(0xFF38BDF8).copy(alpha = alpha), Offset(x, y), Offset(x - 10f, y + len), strokeWidth = if ((i and 1) == 0) 2f else 1.2f)
                }
            }
            Weather.SAND -> {
                for (i in 0..22) {
                    val x = ((i * 61f + phase * size.width * 1.3f) % size.width)
                    val y = ((i * 29f + 20f) % size.height)
                    val r = if ((i % 3) == 0) 4.2f else 2.6f
                    drawCircle(Color(0xFFD97706).copy(alpha = if ((i % 3) == 0) 0.38f else 0.22f), radius = r, center = Offset(x, y))
                }
            }
            Weather.SNOW -> {
                for (i in 0..26) {
                    val x = ((i * 47f + phase * 42f) % size.width)
                    val y = ((i * 37f + phase * size.height) % size.height)
                    val r = if ((i and 1) == 0) 4.2f else 2.6f
                    drawCircle(Color.White.copy(alpha = if ((i and 1) == 0) 0.78f else 0.45f), radius = r, center = Offset(x, y))
                }
            }
            Weather.NONE -> {}
        }
    }
}

@Composable
fun QuickDexPickerDialog(
    title: String,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allPokemon, query) {
        val q = query.trim().lowercase()
        allPokemon.filter { q.isBlank() || it.displayName.lowercase().contains(q) || it.id.toString() == q }.take(50)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Pokémon...", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            modifier = Modifier.fillMaxWidth().clickable { onPick(p.id) }
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PokemonArtwork(p.displayArtwork(shinyMode), p.displayName, 36.dp)
                                Text(p.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(p.formattedId, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
