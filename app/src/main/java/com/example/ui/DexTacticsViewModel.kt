package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DexRepository
import com.example.data.local.DexDatabase
import com.example.data.local.PokemonUserMetaEntity
import com.example.data.remote.PokeApiService
import com.example.domain.AbilityDetail
import com.example.domain.AbilityIndexItem
import com.example.domain.AiDifficulty
import com.example.domain.BackupCodec
import com.example.domain.BattleAction
import com.example.domain.BattleAi
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleEventTone
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleNarrativeEvent
import com.example.domain.BattlePuzzle
import com.example.domain.BattleReplayModel
import com.example.domain.ReplayCodec
import com.example.domain.BattleRngState
import com.example.domain.BattleRulesetConfig
import com.example.domain.BattleRulesetHelper
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleTrainerState
import com.example.domain.BattleUnit
import com.example.domain.TwoVsOneBalanceConfig
import com.example.domain.withSoloBoostIfApplicable
import com.example.domain.withUpdatedTrainer
import com.example.domain.localSlotOffset
import com.example.domain.trainerOwnerIndex
import com.example.domain.EvolutionNode
import com.example.domain.GenFilter
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.MoveDetail
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MoveIndexItem
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonDetail
import com.example.domain.PokemonGender
import com.example.domain.PokemonSummary
import com.example.domain.ShowdownCodec
import com.example.domain.SideHazards
import com.example.domain.SpeedTrackerEntry
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.Terrain
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.Weather
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.domain.artworkUrlFor
import com.example.domain.toDisplayTitle
import com.example.ui.components.ConfiguredUnitSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    POKEDEX("Dex"),
    TEAMS("Teams"),
    BATTLE("Battle"),
    ATLAS("Atlas"),
    TOOLS("Tools"),
    TYPES("Types")
}

enum class ToolsTab(val label: String) {
    CAPTURE("Capture"),
    CAMPAIGN("Campaign"),
    LEAGUE("League"),
    CALC("Calc"),
    MULTI_CALC("Multi"),
    META("1vAll"),
    BREEDING("Breed"),
    COMPARE("Compare"),
    SPEED("Speed"),
    GM_SUITE("GM Suite"),
    REPLAYS("Replays"),
    ENCYCLOPEDIA("Wiki"),
    EXTRAS("Extras")
}

enum class DexSortMode(val label: String) {
    ID("#ID"),
    NAME("A-Z"),
    CACHED("Saved"),
    BST("BST"),
    SPEED("Speed"),
    ATK("Atk"),
    SPA("SpA"),
    HP("HP")
}

sealed interface SubScreen {
    data object None : SubScreen
    data class PokemonDossier(val pokemonId: Int) : SubScreen
    data class TeamDetail(val teamId: Long) : SubScreen
    data class MemberEditor(val teamId: Long, val memberId: Long) : SubScreen
}

sealed interface DetailLoadState {
    data object Idle : DetailLoadState
    data object Loading : DetailLoadState
    data class Success(val detail: PokemonDetail) : DetailLoadState
    data class Error(val message: String) : DetailLoadState
}

data class DexFilterState(
    val query: String = "",
    val genFilter: GenFilter = GenFilter.ALL,
    val typeFilter: PokeType? = null,
    val typeFilter2: PokeType? = null,
    val favoritesOnly: Boolean = false,
    val cachedOnly: Boolean = false,
    val minBst: Int = 0,
    val minSpe: Int = 0,
    val minAtk: Int = 0,
    val minSpa: Int = 0,
    val sortMode: DexSortMode = DexSortMode.ID
) {
    val hasAdvancedFilters: Boolean
        get() = typeFilter != null || typeFilter2 != null || minBst > 0 || minSpe > 0 || minAtk > 0 || minSpa > 0 || favoritesOnly || cachedOnly
}

enum class FullSyncStatus {
    IDLE,
    RUNNING,
    PAUSED,
    PARTIAL_ERROR,
    COMPLETED
}

data class FullSyncUiState(
    val status: FullSyncStatus = FullSyncStatus.IDLE,
    val completed: Int = 0,
    val total: Int = 1025,
    val failed: Int = 0,
    val dismissed: Boolean = false
) {
    val progress: Float
        get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val shouldShowBanner: Boolean
        get() = !dismissed && status != FullSyncStatus.IDLE && status != FullSyncStatus.COMPLETED
}

data class CompareUnit(
    val pokemonId: Int,
    val name: String,
    val types: List<PokeType>,
    val baseStats: StatsBlock,
    val level: Int = 50,
    val nature: Nature = Nature.HARDY,
    val ivs: StatsBlock = StatsBlock.MAX_IVS,
    val evs: StatsBlock = StatsBlock.ZERO_EVS,
    val heldItem: HeldItem = HeldItem.NONE,
    val teraType: PokeType? = null,
    val ability: String = ""
) {
    val stats: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny)
}

@OptIn(FlowPreview::class)
class DexTacticsViewModel(application: Application) : AndroidViewModel(application) {

    private val database = DexDatabase.getInstance(application)
    private val repository = DexRepository(
        api = PokeApiService.create(application),
        dao = database.dexDao()
    )

    private val _currentTab = MutableStateFlow(MainTab.POKEDEX)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _toolsTab = MutableStateFlow(ToolsTab.CALC)
    val toolsTab: StateFlow<ToolsTab> = _toolsTab.asStateFlow()

    private val _subScreen = MutableStateFlow<SubScreen>(SubScreen.None)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val syncPrefs = application.getSharedPreferences("dextactics_sync_prefs", Context.MODE_PRIVATE)
    // Global Shiny Sprite Toggle
    private val _shinyMode = MutableStateFlow(syncPrefs.getBoolean(KEY_SHINY_MODE, false))
    val shinyMode: StateFlow<Boolean> = _shinyMode.asStateFlow()
    private val sessionWalletStore = com.example.data.SessionWalletStore(application)
    val sessionWallet: StateFlow<com.example.domain.SessionWalletSnapshot> = sessionWalletStore.state
    private val partyVitalsStore = com.example.data.PartyVitalsStore(application)
    val partyVitals: StateFlow<com.example.data.PartyVitalsSnapshot> = partyVitalsStore.state
    private val campaignSettingsStore = com.example.data.CampaignSettingsStore(application)
    val campaignSettings: StateFlow<com.example.domain.CampaignSettings> = campaignSettingsStore.state
    private val evolutionQueue = ArrayDeque<com.example.domain.PendingEvolutionPrompt>()
    private val _pendingEvolution = MutableStateFlow<com.example.domain.PendingEvolutionPrompt?>(null)
    val pendingEvolution: StateFlow<com.example.domain.PendingEvolutionPrompt?> = _pendingEvolution.asStateFlow()
    private val moveLearnQueue = ArrayDeque<com.example.domain.PendingMoveLearnPrompt>()
    private val _pendingMoveLearn = MutableStateFlow<com.example.domain.PendingMoveLearnPrompt?>(null)
    val pendingMoveLearn: StateFlow<com.example.domain.PendingMoveLearnPrompt?> = _pendingMoveLearn.asStateFlow()
    private val _postBattleSummaries = MutableStateFlow<List<com.example.ui.components.PostBattleMemberSummary>>(emptyList())
    val postBattleSummaries: StateFlow<List<com.example.ui.components.PostBattleMemberSummary>> = _postBattleSummaries.asStateFlow()
    private val _postBattleLoot = MutableStateFlow<List<String>>(emptyList())
    val postBattleLoot: StateFlow<List<String>> = _postBattleLoot.asStateFlow()
    private var pendingBackupJsonRaw: String? = null
    private val _pendingBackupInspection = MutableStateFlow<com.example.domain.BackupInspectionSummary?>(null)
    val pendingBackupInspection: StateFlow<com.example.domain.BackupInspectionSummary?> = _pendingBackupInspection.asStateFlow()
    private val _lastBattleOutcome = MutableStateFlow<com.example.domain.RecordedBattleOutcome?>(null)
    val lastBattleOutcome: StateFlow<com.example.domain.RecordedBattleOutcome?> = _lastBattleOutcome.asStateFlow()
    private val _sessionResultRecorded = MutableStateFlow<String?>(null)
    val sessionResultRecorded: StateFlow<String?> = _sessionResultRecorded.asStateFlow()
    private var fullSyncJob: Job? = null

    fun setAmbientAudioEnabled(enabled: Boolean) {
        partyVitalsStore.setAmbientAudioEnabled(enabled)
        campaignSettingsStore.updateAudio { it.copy(ambientEnabled = enabled) }
    }

    fun setCampaignDifficulty(difficulty: com.example.domain.CampaignDifficulty) {
        campaignSettingsStore.setDifficulty(difficulty)
        _snackbarMessage.value = "Difficulty set to ${difficulty.label}"
    }

    fun updateNuzlockeRules(transform: (com.example.domain.NuzlockeRules) -> com.example.domain.NuzlockeRules) {
        campaignSettingsStore.updateNuzlockeRules(transform)
    }

    fun updateAudioMixer(transform: (com.example.domain.AudioMixerSettings) -> com.example.domain.AudioMixerSettings) {
        campaignSettingsStore.updateAudio(transform)
        val a = campaignSettingsStore.state.value.audio
        partyVitalsStore.setAmbientAudioEnabled(a.ambientEnabled)
        com.example.ui.components.AudioMixer.applyVolumes(a.ambientVolume, a.musicVolume, a.sfxVolume)
    }

    fun markAtlasTrainerDefeated(trainerId: String) {
        campaignSettingsStore.markTrainerDefeated(trainerId)
    }

    fun moveTeamMember(teamId: Long, fromIndex: Int, toIndex: Int) {
        val team = teams.value.firstOrNull { it.id == teamId } ?: return
        val ordered = team.members.sortedBy { it.slotOrder }.toMutableList()
        if (fromIndex !in ordered.indices || toIndex !in ordered.indices || fromIndex == toIndex) return
        val moved = ordered.removeAt(fromIndex)
        ordered.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderTeamMembers(teamId, ordered)
        }
    }

    fun tryUseEvolutionItem(member: TeamMemberModel, itemId: String) {
        val rule = com.example.domain.EvolutionAndMoveLearnEngine.findItemEvolution(member.pokemonId, itemId)
        if (rule == null) {
            _snackbarMessage.value = "That item has no effect on ${member.speciesName}."
            return
        }
        val evolvedBase = com.example.domain.XpAndEvolutionEngine.estimateEvolvedBaseStats(member.baseStats)
        val oldStats = MainlineMechanics.calculateStats(member.baseStats, member.ivs, member.evs, member.level, member.nature, member.pokemonId)
        val newStats = MainlineMechanics.calculateStats(evolvedBase, member.ivs, member.evs, member.level, member.nature, rule.toSpeciesId)
        _pendingEvolution.value = com.example.domain.PendingEvolutionPrompt(
            teamId = member.teamId,
            memberId = member.id,
            nickname = member.nickname,
            level = member.level,
            fromSpeciesId = member.pokemonId,
            fromSpeciesName = member.speciesName,
            toSpeciesId = rule.toSpeciesId,
            toSpeciesName = rule.toName,
            targetTypes = rule.targetTypes,
            oldStats = oldStats,
            newStats = newStats
        )
    }

    private val _darkTheme = MutableStateFlow(syncPrefs.getBoolean(KEY_DARK_THEME, false))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _largeText = MutableStateFlow(syncPrefs.getBoolean(KEY_LARGE_TEXT, false))
    val largeText: StateFlow<Boolean> = _largeText.asStateFlow()

    private val _colorBlindTypes = MutableStateFlow(syncPrefs.getBoolean(KEY_COLOR_BLIND, false))
    val colorBlindTypes: StateFlow<Boolean> = _colorBlindTypes.asStateFlow()

    // TTRPG World Atlas State
    val ttrpgWorlds: StateFlow<List<TtrpgWorld>> = repository.ttrpgWorlds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _activeWorldId = MutableStateFlow<String?>(null)
    val activeWorldId: StateFlow<String?> = _activeWorldId.asStateFlow()
    private val _activeRegionId = MutableStateFlow<String?>(null)
    val activeRegionId: StateFlow<String?> = _activeRegionId.asStateFlow()
    private val _isGeneratingWorld = MutableStateFlow(false)
    val isGeneratingWorld: StateFlow<Boolean> = _isGeneratingWorld.asStateFlow()

    // TTRPG Campaign Suite (PC Box, Trainer Profile & Badges, Expedition Log)
    val pcBoxEntries: StateFlow<List<com.example.domain.PcBoxEntry>> = repository.pcBoxEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trainerProfile: StateFlow<com.example.domain.TrainerProfile> = repository.trainerProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.domain.TrainerProfile())
    val expeditionLog: StateFlow<List<com.example.domain.ExpeditionLogEntry>> = repository.expeditionLog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _fullSyncState = MutableStateFlow(FullSyncUiState())
    val fullSyncState: StateFlow<FullSyncUiState> = _fullSyncState.asStateFlow()

    // Pokédex State
    private val _isIndexLoading = MutableStateFlow(false)
    val isIndexLoading: StateFlow<Boolean> = _isIndexLoading.asStateFlow()

    private val _indexError = MutableStateFlow<String?>(null)
    val indexError: StateFlow<String?> = _indexError.asStateFlow()

    private val _filterState = MutableStateFlow(DexFilterState())
    val filterState: StateFlow<DexFilterState> = _filterState.asStateFlow()

    val allPokemonIndex: StateFlow<List<PokemonSummary>> = repository.pokemonIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMetaMap: StateFlow<Map<Int, PokemonUserMetaEntity>> = repository.userMetaMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val recentPokemon: StateFlow<List<PokemonSummary>> = repository.pokemonIndex
        .map { list ->
            list.filter { it.lastViewedAt > 0L }
                .sortedByDescending { it.lastViewedAt }
                .take(12)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedCount: StateFlow<Int> = repository.cachedDetailCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Pre-indexed Pokédex search cache for sub-millisecond filtering & sorting over 1,025+ species
    private val pokemonSearchIndex: StateFlow<com.example.domain.PokemonSearchIndex> = repository.pokemonIndex
        .map { com.example.domain.PokemonSearchIndex.build(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.domain.PokemonSearchIndex.EMPTY)

    // Debounced off-main-thread filtering powered by pre-lowercased tokens, type bitmasks & pre-sorted arrays
    val filteredPokemon: StateFlow<List<PokemonSummary>> = combine(
        pokemonSearchIndex,
        _filterState.debounce(45)
    ) { index, filter ->
        index.query(
            queryText = filter.query,
            genRange = filter.genFilter.range,
            type1 = filter.typeFilter,
            type2 = filter.typeFilter2,
            favoritesOnly = filter.favoritesOnly,
            cachedOnly = filter.cachedOnly,
            minBst = filter.minBst,
            minSpe = filter.minSpe,
            minAtk = filter.minAtk,
            minSpa = filter.minSpa,
            sortOrdinal = filter.sortMode.ordinal
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Detail Dossier & Evolution Chain State
    private val _detailState = MutableStateFlow<DetailLoadState>(DetailLoadState.Idle)
    val detailState: StateFlow<DetailLoadState> = _detailState.asStateFlow()

    private val _evolutionChain = MutableStateFlow<EvolutionNode?>(null)
    val evolutionChain: StateFlow<EvolutionNode?> = _evolutionChain.asStateFlow()

    private val _evoLoading = MutableStateFlow(false)
    val evoLoading: StateFlow<Boolean> = _evoLoading.asStateFlow()

    private val _inspectedMove = MutableStateFlow<MoveDetail?>(null)
    val inspectedMove: StateFlow<MoveDetail?> = _inspectedMove.asStateFlow()

    private val _moveLoading = MutableStateFlow(false)
    val moveLoading: StateFlow<Boolean> = _moveLoading.asStateFlow()

    // Teams State
    val teams: StateFlow<List<TeamWithMembers>> = repository.teamsWithMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Playable Two-Sided Battle Arena State + Undo Snapshot Stack
    private val undoStack = ArrayDeque<BattleArenaState>()
    private val _arenaState = MutableStateFlow(BattleArenaState())
    val arenaState: StateFlow<BattleArenaState> = _arenaState.asStateFlow()

    private val _arenaLoadingNote = MutableStateFlow<String?>(null)
    val arenaLoadingNote: StateFlow<String?> = _arenaLoadingNote.asStateFlow()

    // Battle Replay Library
    val battleReplays: StateFlow<List<BattleReplayModel>> = repository.battleReplays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Comparator / Damage Calc State
    private val _compareA = MutableStateFlow<CompareUnit?>(null)
    val compareA: StateFlow<CompareUnit?> = _compareA.asStateFlow()

    private val _compareB = MutableStateFlow<CompareUnit?>(null)
    val compareB: StateFlow<CompareUnit?> = _compareB.asStateFlow()

    // Speed Tier Tracker State
    private var nextSpeedUid = 1L
    private val _speedEntries = MutableStateFlow<List<SpeedTrackerEntry>>(emptyList())
    val speedEntries: StateFlow<List<SpeedTrackerEntry>> = _speedEntries.asStateFlow()

    private val _speedTrickRoom = MutableStateFlow(false)
    val speedTrickRoom: StateFlow<Boolean> = _speedTrickRoom.asStateFlow()

    // Encyclopedia State (Abilities, Moves & Coverage Audit)
    val abilityIndex: StateFlow<List<AbilityIndexItem>> = repository.abilityIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moveIndex: StateFlow<List<MoveIndexItem>> = repository.moveIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCachedMoves: StateFlow<List<MoveDetail>> = repository.allCachedMoves
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    data class PendingArenaUnitEdit(
        val sideId: BattleSideId,
        val editIndex: Int?, // null = adding new unit, non-null = editing existing lobby unit
        val detail: PokemonDetail,
        val existingUnit: BattleUnit? = null,
        val isSwitchingForm: Boolean = false,
        val trainerIndex: Int = 0
    )

    private val _pendingArenaEditor = MutableStateFlow<PendingArenaUnitEdit?>(null)
    val pendingArenaEditor: StateFlow<PendingArenaUnitEdit?> = _pendingArenaEditor.asStateFlow()

    private val _wikiLoading = MutableStateFlow(false)
    val wikiLoading: StateFlow<Boolean> = _wikiLoading.asStateFlow()

    private val _inspectedAbility = MutableStateFlow<AbilityDetail?>(null)
    val inspectedAbility: StateFlow<AbilityDetail?> = _inspectedAbility.asStateFlow()

    private val _abilityLoading = MutableStateFlow(false)
    val abilityLoading: StateFlow<Boolean> = _abilityLoading.asStateFlow()

    // Types Tab State
    private val _selectedAttackType = MutableStateFlow(PokeType.FIRE)
    val selectedAttackType: StateFlow<PokeType> = _selectedAttackType.asStateFlow()

    private val _defenderType1 = MutableStateFlow<PokeType?>(PokeType.GRASS)
    val defenderType1: StateFlow<PokeType?> = _defenderType1.asStateFlow()

    private val _defenderType2 = MutableStateFlow<PokeType?>(PokeType.STEEL)
    val defenderType2: StateFlow<PokeType?> = _defenderType2.asStateFlow()

    init {
        refreshIndex(force = false)
        viewModelScope.launch {
            repository.seedGymLeagueIfEmpty()
        }
    }

    fun toggleShinyMode() {
        val next = !_shinyMode.value
        _shinyMode.value = next
        syncPrefs.edit().putBoolean(KEY_SHINY_MODE, next).apply()
    }

    fun toggleDarkTheme() {
        val next = !_darkTheme.value
        _darkTheme.value = next
        syncPrefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
    }

    fun toggleLargeText() {
        val next = !_largeText.value
        _largeText.value = next
        syncPrefs.edit().putBoolean(KEY_LARGE_TEXT, next).apply()
    }

    fun toggleColorBlindTypes() {
        val next = !_colorBlindTypes.value
        _colorBlindTypes.value = next
        syncPrefs.edit().putBoolean(KEY_COLOR_BLIND, next).apply()
    }

    fun loadBattleIntoDamageCalc() {
        val s = _arenaState.value
        val uA = s.unitAt(BattleSlotId.A1) ?: return
        val uB = s.unitAt(BattleSlotId.B1) ?: return
        _compareA.value = CompareUnit(
            pokemonId = uA.pokemonId,
            name = uA.name,
            types = uA.types,
            baseStats = uA.baseStats,
            ability = uA.ability,
            heldItem = uA.heldItem,
            teraType = uA.teraType,
            level = uA.level,
            nature = uA.nature,
            evs = uA.evs
        )
        _compareB.value = CompareUnit(
            pokemonId = uB.pokemonId,
            name = uB.name,
            types = uB.types,
            baseStats = uB.baseStats,
            ability = uB.ability,
            heldItem = uB.heldItem,
            teraType = uB.teraType,
            level = uB.level,
            nature = uB.nature,
            evs = uB.evs
        )
        _toolsTab.value = ToolsTab.CALC
        _currentTab.value = MainTab.TOOLS
        _snackbarMessage.value = "Loaded ${uA.name} vs ${uB.name} into Damage Calc"
    }

    fun loadPuzzleIntoArena(puzzle: BattlePuzzle) {
        undoStack.clear()
        val ev = BattleNarrativeEvent(1L, 1, "Puzzle: ${puzzle.title} — ${puzzle.objective}", BattleEventTone.ABILITY)
        _arenaState.value = puzzle.initialState.copy(
            events = listOf(ev),
            nextEventId = 2L,
            canUndo = false
        )
        _currentTab.value = MainTab.BATTLE
        _snackbarMessage.value = "Loaded puzzle: ${puzzle.title}"
    }

    fun importSingleReplayJson(json: String) {
        ReplayCodec.importReplay(json)
            .onSuccess { rep ->
                viewModelScope.launch {
                    repository.saveBattleReplay(
                        title = rep.title,
                        format = rep.format,
                        sideALabel = rep.sideALabel,
                        sideBLabel = rep.sideBLabel,
                        winnerLabel = rep.winnerLabel,
                        turnCount = rep.turnCount,
                        events = rep.events
                    )
                    _snackbarMessage.value = "Imported replay: ${rep.title}"
                }
            }
            .onFailure {
                _snackbarMessage.value = "Invalid replay JSON"
            }
    }

    fun exportBackupJson(): String {
        val w = sessionWallet.value
        val walletSnap = com.example.domain.BackupWalletSnapshot(
            pokeDollars = w.pokeDollars,
            bag = w.bagCounts,
            gmInfiniteMoney = w.gmInfiniteMoney
        )
        val livingDex = userMetaMap.value.entries.mapNotNull { (id, meta) ->
            val st = com.example.domain.LivingDexStatus.fromRaw(meta.dexStatus)
            if (st == com.example.domain.LivingDexStatus.UNSEEN) null
            else com.example.domain.BackupLivingDexEntry(id, st)
        }
        val pv = partyVitalsStore.state.value
        val vitalsSnap = com.example.domain.BackupPartyVitalsSnapshot(
            memberMovePp = pv.memberMovePp,
            memberXp = pv.memberXp,
            dismissedEvoLevels = pv.dismissedEvoLevels,
            claimedBossRewards = pv.claimedBossRewards,
            rivalArcStages = pv.rivalArcStages
        )
        val chronicleRecords = worldChronicle.value.map { c ->
            com.example.domain.BackupChronicleRecord(
                id = c.id.toString(),
                regionId = c.regionId,
                title = c.title,
                body = c.detail,
                tag = c.kind.name,
                createdAt = c.createdAt
            )
        }
        val factionRecords = factions.value.map { f ->
            com.example.domain.BackupFactionRecord(
                id = f.id,
                regionId = f.worldId,
                name = f.name,
                reputation = f.strength,
                standing = f.relation,
                notes = f.ethos
            )
        }
        return BackupCodec.exportBackup(
            teams = teams.value,
            replays = battleReplays.value,
            wallet = walletSnap,
            livingDex = livingDex,
            leagueNodes = gymLeagueNodes.value,
            pcBox = pcBoxEntries.value,
            nuzlockeRuns = nuzlockeRuns.value,
            nuzlockeEncounters = nuzlockeEncounters.value,
            partyVitals = vitalsSnap,
            campaignSettings = campaignSettingsStore.state.value,
            chronicle = chronicleRecords,
            factions = factionRecords
        )
    }

    fun inspectBackupJson(json: String) {
        BackupCodec.inspectBackup(json)
            .onSuccess { summary ->
                pendingBackupJsonRaw = json
                _pendingBackupInspection.value = summary
            }
            .onFailure {
                _snackbarMessage.value = "Backup preview failed: invalid JSON"
            }
    }

    fun confirmPendingBackupRestore() {
        val raw = pendingBackupJsonRaw ?: return
        pendingBackupJsonRaw = null
        _pendingBackupInspection.value = null
        importBackupJson(raw)
    }

    fun dismissBackupPreview() {
        pendingBackupJsonRaw = null
        _pendingBackupInspection.value = null
    }

    fun importBackupJson(json: String) {
        BackupCodec.importBackup(json)
            .onSuccess { payload ->
                viewModelScope.launch {
                    var droppedMembers = 0
                    payload.teams.forEach { t ->
                        val newTeamId = repository.createTeam(t.name, t.notes)
                        repository.updateTeamMeta(newTeamId, t.folder, t.tags, t.isFavorite)
                        t.members.sortedBy { it.slotOrder }.forEachIndexed { idx, m ->
                            val rowId = repository.insertRawMember(m.copy(id = 0L, teamId = newTeamId, slotOrder = idx))
                            if (rowId == -1L) droppedMembers++
                        }
                    }
                    payload.replays.forEach { r ->
                        repository.saveBattleReplay(
                            title = r.title,
                            format = r.format,
                            sideALabel = r.sideALabel,
                            sideBLabel = r.sideBLabel,
                            winnerLabel = r.winnerLabel,
                            turnCount = r.turnCount,
                            events = r.events,
                            reverseEvents = false
                        )
                    }
                    payload.wallet?.let { w ->
                        sessionWalletStore.setDollars(w.pokeDollars)
                        sessionWalletStore.setGmInfiniteMoney(w.gmInfiniteMoney)
                        w.bag.forEach { (k, v) ->
                            val cur = sessionWallet.value.countOf(k)
                            if (v > cur) sessionWalletStore.addItem(k, v - cur)
                        }
                        repository.updateTrainerProfile { profile ->
                            profile.copy(pokeDollars = w.pokeDollars.coerceIn(0, com.example.domain.SessionWalletSnapshot.MAX_DOLLARS))
                        }
                    }
                    payload.livingDex.forEach { d ->
                        repository.setDexStatus(d.pokemonId, d.status)
                    }
                    payload.leagueNodes.forEach { n ->
                        repository.saveGymLeagueNode(n)
                    }
                    payload.pcBox.forEach { e ->
                        repository.upsertPcBoxEntry(e.copy(id = 0L))
                    }
                    payload.nuzlockeRuns.forEach { r ->
                        repository.saveNuzlockeRun(r)
                    }
                    payload.nuzlockeEncounters.forEach { e ->
                        repository.saveNuzlockeEncounter(e.copy(id = 0L))
                    }
                    payload.partyVitals?.let { pv ->
                        partyVitalsStore.replaceAll(
                            com.example.data.PartyVitalsSnapshot(
                                memberMovePp = pv.memberMovePp,
                                memberXp = pv.memberXp,
                                dismissedEvoLevels = pv.dismissedEvoLevels,
                                claimedBossRewards = pv.claimedBossRewards,
                                rivalArcStages = pv.rivalArcStages,
                                ambientAudioEnabled = payload.campaignSettings?.audio?.ambientEnabled
                                    ?: partyVitalsStore.state.value.ambientAudioEnabled
                            )
                        )
                    }
                    payload.campaignSettings?.let { cs ->
                        campaignSettingsStore.replaceAll(cs)
                        com.example.ui.components.AudioMixer.applyVolumes(
                            cs.audio.ambientVolume,
                            cs.audio.musicVolume,
                            cs.audio.sfxVolume
                        )
                    }
                    payload.regionTokens.forEach { tk ->
                        val decoded = com.example.domain.AtlasTeamTokenCodec.decode(tk.encodedTokens)
                        com.example.data.AtlasTokensStore.saveTokens(getApplication(), tk.regionId, decoded)
                        tk.selectedTeamId?.let { sel ->
                            com.example.data.AtlasTokensStore.saveSelectedTeamId(getApplication(), tk.regionId, sel)
                        }
                    }
                    payload.regionOverlays.forEach { ov ->
                        val decoded = com.example.domain.AtlasOverlayCodec.decode(ov.encodedOverlays)
                        com.example.data.AtlasOverlayStore.save(getApplication(), ov.regionId, decoded)
                    }
                    payload.chronicle.forEach { c ->
                        val kind = runCatching { com.example.domain.ChronicleEventKind.valueOf(c.tag) }
                            .getOrDefault(com.example.domain.ChronicleEventKind.DISCOVERY)
                        repository.logChronicleEntry(
                            com.example.domain.WorldChronicleEntry(
                                worldId = activeWorldId.value ?: "default",
                                regionId = c.regionId,
                                kind = kind,
                                title = c.title,
                                detail = c.body,
                                createdAt = c.createdAt
                            )
                        )
                    }
                    payload.factions.forEach { f ->
                        repository.saveFaction(
                            com.example.domain.FactionStateModel(
                                id = f.id,
                                worldId = f.regionId.ifBlank { activeWorldId.value ?: "default" },
                                name = f.name,
                                colorArgb = 0xFF38BDF8L,
                                ethos = f.notes,
                                strength = f.reputation,
                                relation = f.standing
                            )
                        )
                    }
                    val extras = buildList {
                        if (payload.wallet != null) add("wallet")
                        if (payload.partyVitals != null) add("vitals")
                        if (payload.campaignSettings != null) add("settings")
                        if (payload.livingDex.isNotEmpty()) add("${payload.livingDex.size} dex")
                        if (payload.leagueNodes.isNotEmpty()) add("${payload.leagueNodes.size} league")
                        if (payload.pcBox.isNotEmpty()) add("${payload.pcBox.size} box")
                        if (payload.nuzlockeRuns.isNotEmpty()) add("${payload.nuzlockeRuns.size} run(s)")
                        if (payload.chronicle.isNotEmpty()) add("${payload.chronicle.size} chronicle")
                    }
                    val extrasNote = if (extras.isNotEmpty()) " + ${extras.joinToString(", ")}" else ""
                    val dropNote = if (droppedMembers > 0) " ($droppedMembers over-cap skipped)" else ""
                    _snackbarMessage.value = "Restored ${payload.teams.size} team(s) & ${payload.replays.size} replay(s)$extrasNote$dropNote"
                }
            }
            .onFailure {
                _snackbarMessage.value = "Backup restore failed: invalid JSON"
            }
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
        _subScreen.value = SubScreen.None
        if (tab == MainTab.TOOLS && _toolsTab.value == ToolsTab.ENCYCLOPEDIA) {
            ensureEncyclopediaLoaded()
        }
    }

    fun selectToolsTab(tab: ToolsTab) {
        _toolsTab.value = tab
        if (tab == ToolsTab.ENCYCLOPEDIA) {
            ensureEncyclopediaLoaded()
        }
    }

    fun openPokemonDossier(pokemonId: Int) {
        _subScreen.value = SubScreen.PokemonDossier(pokemonId)
        _inspectedMove.value = null
        loadPokemonDetail(pokemonId, force = false)
        viewModelScope.launch { repository.recordRecentView(pokemonId) }
    }

    fun switchDossierForm(varietyId: Int) {
        _inspectedMove.value = null
        loadPokemonDetail(varietyId, force = false)
    }

    fun openTeamDetail(teamId: Long) {
        _currentTab.value = MainTab.TEAMS
        _subScreen.value = SubScreen.TeamDetail(teamId)
    }

    fun openMemberEditor(teamId: Long, memberId: Long) {
        val member = teams.value.firstOrNull { it.id == teamId }
            ?.members?.firstOrNull { it.id == memberId }
        if (member != null) {
            loadPokemonDetail(member.pokemonId, force = false)
        }
        _subScreen.value = SubScreen.MemberEditor(teamId, memberId)
    }

    fun navigateBack(): Boolean = when (val current = _subScreen.value) {
        is SubScreen.MemberEditor -> { _subScreen.value = SubScreen.TeamDetail(current.teamId); true }
        is SubScreen.TeamDetail, is SubScreen.PokemonDossier -> { _subScreen.value = SubScreen.None; true }
        SubScreen.None -> false
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }

    // Favorites & Personal Notes
    fun toggleFavorite(pokemonId: Int) {
        viewModelScope.launch { repository.toggleFavorite(pokemonId) }
    }

    fun savePersonalNote(pokemonId: Int, note: String) {
        viewModelScope.launch {
            repository.savePersonalNote(pokemonId, note)
            _snackbarMessage.value = "Strategy note saved"
        }
    }

    // Pokédex Actions
    fun refreshIndex(force: Boolean = true) {
        viewModelScope.launch {
            _isIndexLoading.value = true
            _indexError.value = null
            val result = repository.ensureIndexLoaded(forceRefresh = force)
            result.onFailure {
                _indexError.value = "Unable to reach PokéAPI. Check your connection and retry."
            }
            _isIndexLoading.value = false
            if (result.isSuccess) {
                maybeStartOneTimeFullSync()
            }
        }
    }

    private fun maybeStartOneTimeFullSync() {
        val alreadyDone = syncPrefs.getBoolean(KEY_FULL_SYNC_DONE, false)
        if (alreadyDone) {
            _fullSyncState.value = FullSyncUiState(status = FullSyncStatus.COMPLETED)
            return
        }
        if (fullSyncJob?.isActive == true) return
        startOrResumeFullSync()
    }

    fun startOrResumeFullSync() {
        if (fullSyncJob?.isActive == true) return
        fullSyncJob = viewModelScope.launch {
            val allIds = (1..1025).toList()
            val cachedNow = repository.getCachedDetailIds().size
            _fullSyncState.value = FullSyncUiState(
                status = FullSyncStatus.RUNNING,
                completed = cachedNow,
                total = allIds.size,
                failed = 0,
                dismissed = false
            )
            val result = repository.downloadAllPokemonOnce(pokemonIds = allIds) { p ->
                _fullSyncState.update { prev ->
                    prev.copy(
                        status = if (p.isComplete) FullSyncStatus.COMPLETED else FullSyncStatus.RUNNING,
                        completed = p.completed,
                        total = p.total,
                        failed = p.failed
                    )
                }
            }
            result.onSuccess { final ->
                if (final.isComplete) {
                    syncPrefs.edit().putBoolean(KEY_FULL_SYNC_DONE, true).apply()
                    _fullSyncState.value = FullSyncUiState(
                        status = FullSyncStatus.COMPLETED,
                        completed = final.completed,
                        total = final.total,
                        failed = 0
                    )
                    _snackbarMessage.value = "All ${final.total} Pokémon saved offline!"
                } else {
                    _fullSyncState.value = FullSyncUiState(
                        status = FullSyncStatus.PARTIAL_ERROR,
                        completed = final.completed,
                        total = final.total,
                        failed = final.failed,
                        dismissed = false
                    )
                }
            }.onFailure {
                _fullSyncState.update { prev ->
                    prev.copy(status = FullSyncStatus.PARTIAL_ERROR, dismissed = false)
                }
            }
        }
    }

    fun pauseFullSync() {
        fullSyncJob?.cancel()
        fullSyncJob = null
        _fullSyncState.update { prev ->
            if (prev.status == FullSyncStatus.RUNNING) prev.copy(status = FullSyncStatus.PAUSED)
            else prev
        }
    }

    fun dismissSyncBanner() {
        _fullSyncState.update { it.copy(dismissed = true) }
    }

    companion object {
        private const val KEY_FULL_SYNC_DONE = "full_pokedex_sync_done_v1"
        private const val KEY_DARK_THEME = "pref_dark_theme_v1"
        private const val KEY_SHINY_MODE = "pref_shiny_mode_v1"
        private const val KEY_LARGE_TEXT = "pref_large_text_v1"
        private const val KEY_COLOR_BLIND = "pref_color_blind_v1"
    }

    fun updateSearchQuery(query: String) { _filterState.update { it.copy(query = query) } }
    fun updateGenFilter(gen: GenFilter) { _filterState.update { it.copy(genFilter = gen) } }
    fun updateSortMode(mode: DexSortMode) { _filterState.update { it.copy(sortMode = mode) } }
    fun toggleFavoritesOnly() { _filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) } }
    fun toggleCachedOnly() { _filterState.update { it.copy(cachedOnly = !it.cachedOnly) } }
    fun updateStatThresholds(minBst: Int, minSpe: Int, minAtk: Int, minSpa: Int) {
        _filterState.update { it.copy(minBst = minBst, minSpe = minSpe, minAtk = minAtk, minSpa = minSpa) }
    }
    fun resetAdvancedFilters() {
        _filterState.update {
            it.copy(
                typeFilter = null, typeFilter2 = null,
                favoritesOnly = false, cachedOnly = false,
                minBst = 0, minSpe = 0, minAtk = 0, minSpa = 0,
                sortMode = DexSortMode.ID
            )
        }
    }

    fun toggleFilterType(type: PokeType) {
        _filterState.update { s ->
            when {
                s.typeFilter == type -> s.copy(typeFilter = s.typeFilter2, typeFilter2 = null)
                s.typeFilter2 == type -> s.copy(typeFilter2 = null)
                s.typeFilter == null -> s.copy(typeFilter = type)
                s.typeFilter2 == null -> s.copy(typeFilter2 = type)
                else -> s.copy(typeFilter = s.typeFilter2, typeFilter2 = type)
            }
        }
    }

    fun loadPokemonDetail(pokemonId: Int, force: Boolean = false) {
        viewModelScope.launch {
            _detailState.value = DetailLoadState.Loading
            repository.getPokemonDetail(pokemonId, forceRefresh = force)
                .onSuccess { detail ->
                    _detailState.value = DetailLoadState.Success(detail)
                    val chainId = detail.evolutionChainId
                    if (chainId != null) {
                        _evoLoading.value = true
                        repository.getEvolutionChain(chainId)
                            .onSuccess { _evolutionChain.value = it }
                        _evoLoading.value = false
                    }
                }
                .onFailure {
                    _detailState.value = DetailLoadState.Error("Failed to load #$pokemonId from PokéAPI.")
                }
        }
    }

    fun inspectMove(apiName: String) {
        viewModelScope.launch {
            _moveLoading.value = true
            repository.getMoveDetail(apiName)
                .onSuccess { _inspectedMove.value = it }
                .onFailure { _snackbarMessage.value = "Could not load move details." }
            _moveLoading.value = false
        }
    }

    fun clearInspectedMove() { _inspectedMove.value = null }

    // Encyclopedia Actions
    fun ensureEncyclopediaLoaded() {
        viewModelScope.launch {
            _wikiLoading.value = true
            repository.ensureAbilityIndexLoaded()
            repository.ensureMoveIndexLoaded()
            _wikiLoading.value = false
        }
    }

    fun inspectAbility(apiName: String) {
        viewModelScope.launch {
            _abilityLoading.value = true
            repository.getAbilityDetail(apiName)
                .onSuccess { _inspectedAbility.value = it }
                .onFailure { _snackbarMessage.value = "Could not load ability details." }
            _abilityLoading.value = false
        }
    }

    fun clearInspectedAbility() { _inspectedAbility.value = null }

    // Team Actions
    fun createTeam(name: String, notes: String = "", openAfter: Boolean = false) {
        viewModelScope.launch {
            val id = repository.createTeam(name, notes)
            _snackbarMessage.value = "Squad created locally"
            if (openAfter) openTeamDetail(id)
        }
    }

    fun renameTeam(team: TeamWithMembers, newName: String, newNotes: String) {
        viewModelScope.launch {
            repository.renameTeam(team, newName, newNotes)
            _snackbarMessage.value = "Squad updated"
        }
    }

    fun deleteTeam(teamId: Long) {
        viewModelScope.launch {
            repository.deleteTeam(teamId)
            com.example.data.AtlasTokensStore.removeTeamFromAllRegions(getApplication(), teamId)
            if (_subScreen.value is SubScreen.TeamDetail) _subScreen.value = SubScreen.None
            _snackbarMessage.value = "Squad deleted"
        }
    }

    fun addPokemonToTeam(
        teamId: Long,
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        ability: String,
        heldItem: HeldItem = HeldItem.NONE,
        teraType: PokeType? = null
    ) {
        viewModelScope.launch {
            repository.addPokemonToTeam(teamId, detail, level, nature, ivs, evs, ability, heldItem.id, teraType)
                .onSuccess {
                    val teamName = teams.value.firstOrNull { it.id == teamId }?.name ?: "Squad"
                    _snackbarMessage.value = "${detail.displayName} (Lv $level) added to $teamName"
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Could not add Pokémon" }
        }
    }

    fun createTeamWithPokemon(
        teamName: String,
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        ability: String,
        heldItem: HeldItem = HeldItem.NONE,
        teraType: PokeType? = null
    ) {
        viewModelScope.launch {
            val teamId = repository.createTeam(teamName, "")
            repository.addPokemonToTeam(teamId, detail, level, nature, ivs, evs, ability, heldItem.id, teraType)
                .onSuccess { _snackbarMessage.value = "Created \"$teamName\" with ${detail.displayName}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Could not add Pokémon" }
        }
    }

    fun addPokemonByIdToTeam(teamId: Long, pokemonId: Int) {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { detail ->
                    repository.addPokemonToTeam(
                        teamId = teamId, detail = detail, level = 50, nature = Nature.HARDY,
                        ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
                        ability = detail.abilities.firstOrNull()?.name ?: "Standard"
                    ).onSuccess { _snackbarMessage.value = "${detail.displayName} joined the squad" }
                        .onFailure { _snackbarMessage.value = it.message ?: "Squad is full (max 6)" }
                }
                .onFailure { _snackbarMessage.value = "Could not fetch Pokémon data" }
        }
    }

    fun updateMember(member: TeamMemberModel, returnToTeam: Boolean = false) {
        viewModelScope.launch {
            repository.updateTeamMember(member)
            _snackbarMessage.value = "Build saved"
            if (returnToTeam) _subScreen.value = SubScreen.TeamDetail(member.teamId)
        }
    }

    fun adjustMemberHp(member: TeamMemberModel, delta: Int) {
        val newHp = (member.clampedCurrentHp + delta).coerceIn(0, member.calculatedStats.hp)
        viewModelScope.launch { repository.updateMemberHp(member.id, newHp) }
    }

    fun healTeam(team: TeamWithMembers) {
        viewModelScope.launch {
            repository.healEntireTeam(team)
            _snackbarMessage.value = "${team.name} restored to full HP"
        }
    }

    private var lastRemovedMember: TeamMemberModel? = null
    private var lastEditedMemberBefore: TeamMemberModel? = null

    fun duplicateTeam(team: TeamWithMembers) {
        viewModelScope.launch {
            val id = repository.duplicateTeam(team)
            _snackbarMessage.value = "Duplicated ${team.name}"
            openTeamDetail(id)
        }
    }

    fun toggleTeamFavorite(team: TeamWithMembers) {
        viewModelScope.launch {
            repository.updateTeamMeta(team.id, team.folder, team.tags, !team.isFavorite)
        }
    }

    fun updateTeamMeta(team: TeamWithMembers, folder: String, tags: List<String>, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.updateTeamMeta(team.id, folder, tags, isFavorite)
            _snackbarMessage.value = "Updated team folder & tags"
        }
    }

    fun duplicateMember(member: TeamMemberModel) {
        viewModelScope.launch {
            repository.duplicateMember(member)
                .onSuccess { _snackbarMessage.value = "Duplicated ${member.displayLabel}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Squad is full" }
        }
    }

    fun moveMember(team: TeamWithMembers, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in team.members.indices || toIndex !in team.members.indices || fromIndex == toIndex) return
        val mutable = team.members.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            repository.reorderTeamMembers(team.id, mutable)
        }
    }

    fun undoLastTeamChange() {
        val removed = lastRemovedMember
        val edited = lastEditedMemberBefore
        viewModelScope.launch {
            when {
                removed != null -> {
                    repository.insertRawMember(removed.copy(id = 0L))
                    lastRemovedMember = null
                    _snackbarMessage.value = "Restored ${removed.displayLabel}"
                }
                edited != null -> {
                    repository.updateTeamMember(edited)
                    lastEditedMemberBefore = null
                    _snackbarMessage.value = "Reverted edit on ${edited.displayLabel}"
                }
                else -> _snackbarMessage.value = "Nothing to undo"
            }
        }
    }

    fun importShowdownTeam(paste: String, teamName: String = "Imported Squad") {
        val parsed = ShowdownCodec.parseTeam(paste)
        if (parsed.isEmpty()) {
            _snackbarMessage.value = "Could not parse any Pokémon sets from paste."
            return
        }
        viewModelScope.launch {
            val all = allPokemonIndex.value.ifEmpty { repository.pokemonIndex.first() }
            val teamId = repository.createTeam(teamName.ifBlank { "Imported Squad" }, "Imported from Showdown paste")
            var importedCount = 0
            for (set in parsed.take(6)) {
                val apiSlug = ShowdownCodec.normalizeApiName(set.speciesName)
                val match = all.firstOrNull {
                    it.apiName.equals(apiSlug, ignoreCase = true) ||
                        it.displayName.equals(set.speciesName, ignoreCase = true)
                } ?: continue
                val detail = repository.getPokemonDetail(match.id).getOrNull() ?: continue
                val legalMoves = set.moveNames.mapNotNull { mvRaw ->
                    val mvSlug = ShowdownCodec.normalizeApiName(mvRaw)
                    detail.moves.firstOrNull { it.apiName.equals(mvSlug, ignoreCase = true) }?.apiName ?: mvSlug.ifBlank { null }
                }.take(4)
                val itemEnum = ShowdownCodec.matchHeldItem(set.heldItemName)
                repository.addPokemonToTeam(
                    teamId = teamId,
                    detail = detail,
                    level = set.level,
                    nature = set.nature,
                    ivs = set.ivs,
                    evs = set.evs,
                    ability = set.abilityName.ifBlank { detail.abilities.firstOrNull()?.name ?: "Unknown" },
                    heldItem = itemEnum.id,
                    teraType = set.teraType ?: detail.types.firstOrNull(),
                    moves = legalMoves,
                    nickname = set.nickname,
                    gender = set.gender,
                    isShiny = set.isShiny,
                    formId = detail.id
                )
                importedCount++
            }
            if (importedCount > 0) {
                openTeamDetail(teamId)
                _snackbarMessage.value = "Imported $importedCount Pokémon from Showdown paste"
            } else {
                repository.deleteTeam(teamId)
                _snackbarMessage.value = "No matching species found in local Pokédex."
            }
        }
    }

    fun removeMember(member: TeamMemberModel) {
        lastRemovedMember = member
        lastEditedMemberBefore = null
        viewModelScope.launch {
            repository.removeTeamMember(member)
            _snackbarMessage.value = "${member.displayLabel} removed (Undo available)"
        }
    }

    // Playable Two-Sided Battle Arena 2.0 (Concurrent move prefetching + Honest Coverage + Undo stack + Replays)
    private suspend fun buildBattleUnitFromDetail(
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        heldItem: HeldItem,
        teraType: PokeType?,
        preferredMoveNames: List<String> = emptyList(),
        nickname: String = "",
        abilityName: String? = null,
        linkedId: Long? = null,
        gender: PokemonGender = PokemonGender.UNKNOWN,
        isShiny: Boolean = false,
        currentHpOverride: Int? = null
    ): BattleUnit {
        val chosenApiNames = preferredMoveNames.ifEmpty {
            val curated = detail.moves.filter { MoveEffectsCatalog.curatedSpec(it.apiName) != null }.map { it.apiName }
            val levelUps = detail.moves.filter { it.method == "Level Up" }.map { it.apiName }
            (curated.take(2) + levelUps.takeLast(4)).distinct().take(4)
                .ifEmpty { detail.moves.take(4).map { it.apiName } }
        }.take(4)

        val moveMap = repository.getMovesConcurrently(chosenApiNames)
        val slots = chosenApiNames.map { mvName ->
            val info = moveMap[mvName]
            if (info != null) {
                BattleMoveSlot.fromMoveDetail(info)
            } else {
                // Honest uncached fallback: NEVER fabricate a fake 75-BP physical move!
                val curated = MoveEffectsCatalog.curatedSpec(mvName)
                BattleMoveSlot(
                    apiName = mvName,
                    displayName = mvName.toDisplayTitle(),
                    type = detail.types.firstOrNull() ?: PokeType.NORMAL,
                    category = MoveCategory.STATUS,
                    power = null,
                    accuracy = if (curated != null) 100 else null,
                    maxPp = 15,
                    currentPp = 15
                )
            }
        }
        val stats = MainlineMechanics.calculateStats(detail.baseStats, ivs, evs, level, nature, detail.id)
        val hp = (currentHpOverride ?: stats.hp).coerceIn(1, stats.hp.coerceAtLeast(1))
        val canEvolveGuess = detail.baseStats.total < 460 || detail.id in setOf(113, 137, 233, 356, 440, 808)
        return BattleUnit(
            pokemonId = detail.id,
            name = nickname.ifBlank { detail.displayName },
            types = detail.types,
            level = level,
            nature = nature,
            ability = abilityName?.takeIf { it.isNotBlank() } ?: detail.abilities.firstOrNull()?.name ?: "Standard",
            baseStats = detail.baseStats,
            ivs = ivs,
            evs = evs,
            moves = slots,
            currentHp = hp,
            heldItem = heldItem,
            teraType = teraType ?: detail.types.firstOrNull(),
            linkedTeamMemberId = linkedId,
            gender = gender,
            isShiny = isShiny,
            canEvolve = canEvolveGuess
        )
    }

    private fun normalizeSideForFormat(
        side: BattleSideState,
        targetTrainerCount: Int,
        maxSize: Int,
        boostPct: Int,
        labels: List<String>
    ): BattleSideState {
        if (targetTrainerCount <= 1 && side.trainers.isEmpty() && boostPct == 0) {
            return side.copy(activeIndex = 0, activeIndex2 = null)
        }
        val existingUnits = if (side.trainers.isNotEmpty()) side.trainers.flatMap { it.roster } else side.roster
        if (targetTrainerCount <= 1) {
            val single = BattleTrainerState(
                trainerId = "${side.id.name}_0",
                label = side.trainerLabel,
                roster = existingUnits.take(maxSize),
                activeIndex = 0,
                activeIndex2 = null,
                maxTeamSize = maxSize,
                statBoostPct = boostPct
            )
            return side.copy(trainers = listOf(single), roster = single.roster, activeIndex = 0, activeIndex2 = null)
        }
        val existingTrainers = side.trainers
        val nextTrainers = (0 until targetTrainerCount).map { i ->
            val roster = if (existingTrainers.size == targetTrainerCount) {
                existingTrainers[i].roster.take(maxSize)
            } else {
                existingUnits.filterIndexed { idx, _ -> idx % targetTrainerCount == i }.take(maxSize)
            }
            BattleTrainerState(
                trainerId = "${side.id.name}_$i",
                label = existingTrainers.getOrNull(i)?.label ?: labels.getOrElse(i) { "${side.id.name}-${i + 1}" },
                roster = roster,
                activeIndex = 0,
                activeIndex2 = null,
                maxTeamSize = maxSize,
                statBoostPct = 0
            )
        }
        return side.copy(
            trainers = nextTrainers,
            roster = nextTrainers.flatMap { it.roster },
            activeIndex = 0,
            activeIndex2 = nextTrainers.firstOrNull()?.roster?.size
        )
    }

    fun setBattleFormat(format: BattleFormat) {
        _arenaState.update { s ->
            val bal = s.twoVsOneBalance
            val nextA = when (format) {
                BattleFormat.TWO_VS_ONE -> normalizeSideForFormat(s.sideA, 2, bal.teamSizePerATrainer, 0, listOf("Trainer A1", "Trainer A2"))
                BattleFormat.MULTI_2V2 -> normalizeSideForFormat(s.sideA, 2, 6, 0, listOf("Trainer A1", "Trainer A2"))
                else -> s.sideA.copy(
                    trainers = emptyList(),
                    roster = if (s.sideA.trainers.isNotEmpty()) s.sideA.trainers.flatMap { it.roster }.take(6) else s.sideA.roster,
                    activeIndex = 0, activeIndex2 = null
                )
            }
            val nextB = when (format) {
                BattleFormat.TWO_VS_ONE -> normalizeSideForFormat(s.sideB, 1, bal.soloSideMaxSize, bal.soloStatBoostPct, listOf("Solo Boss B"))
                BattleFormat.MULTI_2V2 -> normalizeSideForFormat(s.sideB, 2, 6, 0, listOf("Trainer B1", "Trainer B2"))
                else -> s.sideB.copy(
                    trainers = emptyList(),
                    roster = if (s.sideB.trainers.isNotEmpty()) s.sideB.trainers.flatMap { it.roster }.take(6) else s.sideB.roster,
                    activeIndex = 0, activeIndex2 = null
                )
            }
            s.copy(format = format, sideA = nextA, sideB = nextB, isBattleActive = false)
        }
    }

    fun updateTwoVsOneBalance(config: TwoVsOneBalanceConfig) {
        _arenaState.update { s ->
            if (s.format != BattleFormat.TWO_VS_ONE) return@update s.copy(twoVsOneBalance = config)
            val nextA = normalizeSideForFormat(s.sideA, 2, config.teamSizePerATrainer, 0, listOf("Trainer A1", "Trainer A2"))
            val nextB = normalizeSideForFormat(s.sideB, 1, config.soloSideMaxSize, config.soloStatBoostPct, listOf("Solo Boss B"))
            s.copy(twoVsOneBalance = config, sideA = nextA, sideB = nextB)
        }
    }

    private fun updateLobbyTrainerRoster(
        state: BattleArenaState,
        sideId: BattleSideId,
        trainerIndex: Int,
        transform: (List<BattleUnit>, Int) -> List<BattleUnit>
    ): BattleArenaState {
        val side = if (sideId == BattleSideId.SIDE_A) state.sideA else state.sideB
        val updatedSide = if (side.trainers.isNotEmpty() && trainerIndex in side.trainers.indices) {
            val trainer = side.trainers[trainerIndex]
            val nextRoster = transform(trainer.roster, trainer.maxTeamSize)
            side.withUpdatedTrainer(trainerIndex, trainer.copy(roster = nextRoster, activeIndex = 0, activeIndex2 = null))
        } else {
            side.copy(roster = transform(side.roster, 6), activeIndex = 0, activeIndex2 = null)
        }
        return if (sideId == BattleSideId.SIDE_A) state.copy(sideA = updatedSide) else state.copy(sideB = updatedSide)
    }

    fun openArenaAddSetup(
        sideId: BattleSideId,
        pokemonId: Int,
        trainerIndex: Int = 0,
        suggestedLevel: Int = 50
    ) {
        viewModelScope.launch {
            _arenaLoadingNote.value = "Loading #$pokemonId..."
            repository.getPokemonDetail(pokemonId)
                .onSuccess { detail ->
                    val prefill = if (suggestedLevel != 50) {
                        buildBattleUnitFromDetail(
                            detail = detail,
                            level = suggestedLevel.coerceIn(1, 100),
                            nature = Nature.HARDY,
                            ivs = StatsBlock.MAX_IVS,
                            evs = StatsBlock.ZERO_EVS,
                            heldItem = HeldItem.NONE,
                            teraType = detail.types.firstOrNull()
                        )
                    } else null
                    _pendingArenaEditor.value = PendingArenaUnitEdit(
                        sideId = sideId,
                        editIndex = null,
                        detail = detail,
                        existingUnit = prefill,
                        trainerIndex = trainerIndex
                    )
                }
                .onFailure { _snackbarMessage.value = "Failed to load Pokémon #$pokemonId" }
            _arenaLoadingNote.value = null
        }
    }

    fun openArenaEditUnit(sideId: BattleSideId, index: Int, trainerIndex: Int = 0) {
        val side = if (sideId == BattleSideId.SIDE_A) _arenaState.value.sideA else _arenaState.value.sideB
        val existing = if (side.trainers.isNotEmpty() && trainerIndex in side.trainers.indices) {
            side.trainers[trainerIndex].roster.getOrNull(index)
        } else {
            side.roster.getOrNull(index)
        } ?: return
        viewModelScope.launch {
            _arenaLoadingNote.value = "Loading ${existing.name}..."
            repository.getPokemonDetail(existing.pokemonId)
                .onSuccess { detail ->
                    _pendingArenaEditor.value = PendingArenaUnitEdit(
                        sideId = sideId,
                        editIndex = index,
                        detail = detail,
                        existingUnit = existing,
                        trainerIndex = trainerIndex
                    )
                }
                .onFailure { _snackbarMessage.value = "Could not open editor for ${existing.name}" }
            _arenaLoadingNote.value = null
        }
    }

    fun switchArenaEditorForm(formId: Int) {
        val cur = _pendingArenaEditor.value ?: return
        _pendingArenaEditor.value = cur.copy(isSwitchingForm = true)
        viewModelScope.launch {
            repository.getPokemonDetail(formId)
                .onSuccess { newDetail ->
                    _pendingArenaEditor.update { it?.copy(detail = newDetail, isSwitchingForm = false) }
                }
                .onFailure {
                    _pendingArenaEditor.update { it?.copy(isSwitchingForm = false) }
                    _snackbarMessage.value = "Could not load form"
                }
        }
    }

    fun dismissArenaEditor() {
        _pendingArenaEditor.value = null
    }

    fun confirmArenaUnitSetup(spec: ConfiguredUnitSpec) {
        val edit = _pendingArenaEditor.value ?: return
        _pendingArenaEditor.value = null
        viewModelScope.launch {
            _arenaLoadingNote.value = "Preparing ${spec.detail.displayName}..."
            val unit = buildBattleUnitFromDetail(
                detail = spec.detail,
                level = spec.level,
                nature = spec.nature,
                ivs = spec.ivs,
                evs = spec.evs,
                heldItem = spec.heldItem,
                teraType = spec.teraType,
                preferredMoveNames = spec.moveApiNames,
                nickname = spec.nickname,
                abilityName = spec.ability,
                gender = spec.gender,
                isShiny = spec.isShiny,
                currentHpOverride = spec.currentHp
            )
            _arenaState.update { s ->
                updateLobbyTrainerRoster(s, edit.sideId, edit.trainerIndex) { roster, maxSize ->
                    val next = roster.toMutableList()
                    if (edit.editIndex != null && edit.editIndex in next.indices) next[edit.editIndex] = unit
                    else if (next.size < maxSize) next.add(unit)
                    next
                }
            }
            _arenaLoadingNote.value = null
            _snackbarMessage.value = "${unit.name} ready in Arena"
        }
    }

    fun quickAddArenaUnit(detail: PokemonDetail) {
        val edit = _pendingArenaEditor.value ?: return
        _pendingArenaEditor.value = null
        viewModelScope.launch {
            _arenaLoadingNote.value = "Quick-adding ${detail.displayName}..."
            val unit = buildBattleUnitFromDetail(
                detail = detail, level = 50, nature = Nature.HARDY,
                ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
                heldItem = HeldItem.NONE, teraType = detail.types.firstOrNull()
            )
            _arenaState.update { s ->
                updateLobbyTrainerRoster(s, edit.sideId, edit.trainerIndex) { roster, maxSize ->
                    val next = roster.toMutableList()
                    if (edit.editIndex != null && edit.editIndex in next.indices) next[edit.editIndex] = unit
                    else if (next.size < maxSize) next.add(unit)
                    next
                }
            }
            _arenaLoadingNote.value = null
            _snackbarMessage.value = "Quick-added ${unit.name} (tap pencil to customize)"
        }
    }

    fun saveConfiguredUnitToTeam(spec: ConfiguredUnitSpec, teamIdOrNull: Long?) {
        viewModelScope.launch {
            val targetTeamId = teamIdOrNull ?: repository.createTeam("${spec.detail.displayName} Squad", "")
            repository.addPokemonToTeam(
                teamId = targetTeamId,
                detail = spec.detail,
                level = spec.level,
                nature = spec.nature,
                ivs = spec.ivs,
                evs = spec.evs,
                ability = spec.ability,
                heldItem = spec.heldItem.id,
                teraType = spec.teraType,
                moves = spec.moveApiNames,
                nickname = spec.nickname,
                gender = spec.gender,
                isShiny = spec.isShiny,
                formId = spec.detail.id,
                currentHpOverride = spec.currentHp
            ).onSuccess {
                _snackbarMessage.value = "Saved ${spec.detail.displayName} to team"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Could not save to team"
            }
        }
    }

    fun addUnitToArenaByDexId(sideId: BattleSideId, pokemonId: Int, trainerIndex: Int = 0) {
        openArenaAddSetup(sideId, pokemonId, trainerIndex)
    }

    fun loadTeamIntoArena(sideId: BattleSideId, team: TeamWithMembers, trainerIndex: Int = 0) {
        if (team.members.isEmpty()) return
        viewModelScope.launch {
            _arenaLoadingNote.value = "Loading ${team.name}..."
            val maxSize = _arenaState.value.let { st ->
                val side = if (sideId == BattleSideId.SIDE_A) st.sideA else st.sideB
                if (side.trainers.isNotEmpty() && trainerIndex in side.trainers.indices) side.trainers[trainerIndex].maxTeamSize else 6
            }
            val built = mutableListOf<BattleUnit>()
            for (m in team.members.take(maxSize)) {
                val detail = repository.getPokemonDetail(m.pokemonId).getOrNull() ?: continue
                built.add(
                    buildBattleUnitFromDetail(
                        detail = detail, level = m.level, nature = m.nature,
                        ivs = m.ivs, evs = m.evs, heldItem = m.heldItemEnum,
                        teraType = m.teraType ?: m.types.firstOrNull(),
                        preferredMoveNames = m.moveApiNames,
                        nickname = m.displayLabel, abilityName = m.ability, linkedId = m.id,
                        gender = m.gender, isShiny = m.isShiny
                    )
                )
            }
            if (built.isNotEmpty()) {
                _arenaState.update { s ->
                    val side = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
                    val nextSide = if (side.trainers.isNotEmpty() && trainerIndex in side.trainers.indices) {
                        val tr = side.trainers[trainerIndex]
                        side.withUpdatedTrainer(trainerIndex, tr.copy(label = team.name, roster = built.take(tr.maxTeamSize), activeIndex = 0, activeIndex2 = null))
                    } else {
                        BattleSideState(id = sideId, trainerLabel = team.name, roster = built, activeIndex = 0)
                    }
                    if (sideId == BattleSideId.SIDE_A) s.copy(sideA = nextSide, isBattleActive = false)
                    else s.copy(sideB = nextSide, isBattleActive = false)
                }
                _currentTab.value = MainTab.BATTLE
                _subScreen.value = SubScreen.None
                _snackbarMessage.value = "${team.name} loaded into Arena"
            }
            _arenaLoadingNote.value = null
        }
    }

    fun sendDossierToArena(
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        heldItem: HeldItem,
        teraType: PokeType?,
        sideId: BattleSideId
    ) {
        viewModelScope.launch {
            _arenaLoadingNote.value = "Preparing ${detail.displayName}..."
            val unit = buildBattleUnitFromDetail(detail, level, nature, ivs, evs, heldItem, teraType)
            _arenaState.update { s ->
                updateLobbyTrainerRoster(s, sideId, 0) { roster, maxSize ->
                    (roster + unit).take(maxSize)
                }.copy(isBattleActive = false)
            }
            _arenaLoadingNote.value = null
            _currentTab.value = MainTab.BATTLE
            _subScreen.value = SubScreen.None
        }
    }

    fun removeArenaUnit(sideId: BattleSideId, index: Int, trainerIndex: Int = 0) {
        _arenaState.update { s ->
            updateLobbyTrainerRoster(s, sideId, trainerIndex) { roster, _ ->
                roster.toMutableList().also { if (index in it.indices) it.removeAt(index) }
            }
        }
    }

    fun updateArenaUnitItem(sideId: BattleSideId, index: Int, item: HeldItem, trainerIndex: Int = 0) {
        _arenaState.update { s ->
            updateLobbyTrainerRoster(s, sideId, trainerIndex) { roster, _ ->
                roster.toMutableList().also {
                    if (index in it.indices) it[index] = it[index].copy(heldItem = item, itemConsumed = false)
                }
            }
        }
    }

    fun updateArenaUnitTera(sideId: BattleSideId, index: Int, tera: PokeType?, trainerIndex: Int = 0) {
        _arenaState.update { s ->
            updateLobbyTrainerRoster(s, sideId, trainerIndex) { roster, _ ->
                roster.toMutableList().also {
                    if (index in it.indices) it[index] = it[index].copy(teraType = tera)
                }
            }
        }
    }

    fun startBattle() {
        undoStack.clear()
        matchOutcomeTracker.onMatchStarted()
        _arenaState.update { s ->
            val fmt = s.format
            val validationError = when (fmt) {
                BattleFormat.SINGLES -> if (s.sideA.roster.isEmpty() || s.sideB.roster.isEmpty()) "Add at least 1 Pokémon to both sides." else null
                BattleFormat.DOUBLES -> if (s.sideA.roster.size < 2 || s.sideB.roster.size < 2) "Need at least 2 Pokémon per side for Doubles." else null
                BattleFormat.TWO_VS_ONE -> {
                    val a1 = s.sideA.trainers.getOrNull(0)?.roster?.size ?: 0
                    val a2 = s.sideA.trainers.getOrNull(1)?.roster?.size ?: 0
                    val b0 = s.sideB.trainers.getOrNull(0)?.roster?.size ?: 0
                    if (a1 < 1 || a2 < 1 || b0 < 2) "Need ≥1 on A1 & A2 and ≥2 on Solo Side B." else null
                }
                BattleFormat.MULTI_2V2 -> {
                    val okA = s.sideA.trainers.size == 2 && s.sideA.trainers.all { it.roster.isNotEmpty() }
                    val okB = s.sideB.trainers.size == 2 && s.sideB.trainers.all { it.roster.isNotEmpty() }
                    if (!okA || !okB) "Need at least 1 Pokémon on every trainer (A1, A2, B1, B2)." else null
                }
            }
            if (validationError != null) {
                _snackbarMessage.value = validationError
                return@update s
            }
            fun healRoster(list: List<BattleUnit>, boostPct: Int = 0) = list.map {
                val cappedMoves = it.moves.map { m ->
                    val restored = m.copy(currentPp = m.maxPp)
                    BattleRulesetHelper.applyPpCapIfNeeded(restored, s.ruleset)
                }
                val base = it.copy(
                    status = MajorStatus.NONE, itemConsumed = false,
                    isTerastallized = false, isProtected = false, flashFireBoosted = false,
                    maxHpBonusPct = 0,
                    moves = cappedMoves
                ).resetStagesAndLock()
                val boosted = base.withSoloBoostIfApplicable(boostPct)
                boosted.copy(currentHp = boosted.maxHp)
            }
            val isCampaignEncounter = matchOutcomeTracker.activeEncounter != null
            val activeTeamSnap = teams.value.firstOrNull()
            val vitalsSnap = partyVitalsStore.state.value
            fun prepareSideA(list: List<BattleUnit>): List<BattleUnit> {
                if (!isCampaignEncounter || activeTeamSnap == null) return healRoster(list)
                return list.mapIndexed { idx, u ->
                    val member = activeTeamSnap.members.firstOrNull { it.pokemonId == u.pokemonId && it.slotOrder == idx }
                        ?: activeTeamSnap.members.firstOrNull { it.pokemonId == u.pokemonId }
                    if (member == null) return@mapIndexed healRoster(listOf(u)).first()
                    val persistedMoves = u.moves.map { m ->
                        val savedPp = vitalsSnap.memberMovePp[com.example.data.PartyVitalsStore.ppKey(member.id, m.apiName)]
                        val restored = m.copy(currentPp = (savedPp ?: m.maxPp).coerceIn(0, m.maxPp))
                        BattleRulesetHelper.applyPpCapIfNeeded(restored, s.ruleset)
                    }
                    val persistentHp = member.currentHp.coerceIn(0, u.maxHp)
                    u.copy(
                        currentHp = persistentHp,
                        status = if (persistentHp == 0) MajorStatus.NONE else u.status,
                        itemConsumed = false,
                        isTerastallized = false,
                        isProtected = false,
                        flashFireBoosted = false,
                        moves = persistedMoves
                    ).resetStagesAndLock()
                }
            }
            val nextSideA = if (s.sideA.trainers.isNotEmpty()) {
                val nextTr = s.sideA.trainers.map { tr ->
                    val dual = s.sideA.trainers.size == 1 && fmt.activeSlots == 2
                    tr.copy(
                        roster = healRoster(tr.roster, tr.statBoostPct),
                        activeIndex = 0,
                        activeIndex2 = if (dual && tr.roster.size >= 2) 1 else null
                    )
                }
                s.sideA.copy(
                    trainers = nextTr,
                    roster = nextTr.flatMap { it.roster },
                    activeIndex = 0,
                    activeIndex2 = if (nextTr.size >= 2) nextTr[0].roster.size else nextTr[0].activeIndex2,
                    tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false
                )
            } else {
                val preparedA = prepareSideA(s.sideA.roster)
                val firstHealthy = preparedA.indexOfFirst { !it.isFainted }
                if (isCampaignEncounter && firstHealthy < 0) {
                    _snackbarMessage.value = "All party Pokémon have fainted! Use a Revive or visit a Town Poké Center."
                    return@update s
                }
                val startIdx = if (firstHealthy >= 0) firstHealthy else 0
                val secondHealthy = if (fmt.activeSlots == 2 && preparedA.size >= 2) {
                    preparedA.indices.firstOrNull { it != startIdx && !preparedA[it].isFainted }
                } else null
                s.sideA.copy(
                    roster = preparedA, activeIndex = startIdx,
                    activeIndex2 = secondHealthy,
                    tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false
                )
            }
            val nextSideB = if (s.sideB.trainers.isNotEmpty()) {
                val nextTr = s.sideB.trainers.map { tr ->
                    val dual = s.sideB.trainers.size == 1 && fmt.activeSlots == 2
                    tr.copy(
                        roster = healRoster(tr.roster, tr.statBoostPct),
                        activeIndex = 0,
                        activeIndex2 = if (dual && tr.roster.size >= 2) 1 else null
                    )
                }
                s.sideB.copy(
                    trainers = nextTr,
                    roster = nextTr.flatMap { it.roster },
                    activeIndex = 0,
                    activeIndex2 = if (nextTr.size >= 2) nextTr[0].roster.size else nextTr[0].activeIndex2,
                    tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false
                )
            } else {
                val healedB = healRoster(s.sideB.roster)
                s.sideB.copy(
                    roster = healedB, activeIndex = 0,
                    activeIndex2 = if (fmt.activeSlots == 2 && healedB.size >= 2) 1 else null,
                    tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false
                )
            }
            val startMsg = when (fmt) {
                BattleFormat.SINGLES -> "Battle started! ${nextSideA.unitFor(0)?.name} vs ${nextSideB.unitFor(0)?.name}."
                BattleFormat.DOUBLES -> "Doubles started! ${nextSideA.unitFor(0)?.name} & ${nextSideA.unitFor(1)?.name} vs ${nextSideB.unitFor(0)?.name} & ${nextSideB.unitFor(1)?.name}."
                BattleFormat.TWO_VS_ONE -> "2v1 Team battle started! ${nextSideA.trainerLabelFor(0)} & ${nextSideA.trainerLabelFor(1)} vs ${nextSideB.trainerLabelFor(0)}."
                BattleFormat.MULTI_2V2 -> "2v2 Multi Battle started! ${nextSideA.trainerLabelFor(0)} & ${nextSideA.trainerLabelFor(1)} vs ${nextSideB.trainerLabelFor(0)} & ${nextSideB.trainerLabelFor(1)}."
            }
            BattleEngine.applyOpeningLeads(
                BattleArenaState(
                    format = fmt,
                    sideA = nextSideA,
                    sideB = nextSideB,
                    field = BattleFieldState(),
                    isBattleActive = true,
                    selectingSlot = BattleSlotId.A1,
                    events = listOf(BattleNarrativeEvent(1L, 1, startMsg, BattleEventTone.NEUTRAL)),
                    nextEventId = 2L,
                    canUndo = false,
                    rng = BattleRngState(seed = s.rng.seed),
                    twoVsOneBalance = s.twoVsOneBalance,
                    ruleset = s.ruleset,
                    aiDifficulty = s.aiDifficulty,
                    passAndPlay = s.passAndPlay,
                    animationSpeed = s.animationSpeed
                )
            )
        }
    }

    fun updateBattleRuleset(config: BattleRulesetConfig) {
        _arenaState.update { it.copy(ruleset = config) }
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        _arenaState.update { it.copy(aiDifficulty = difficulty) }
    }

    fun togglePassAndPlay() {
        _arenaState.update { it.copy(passAndPlay = !it.passAndPlay) }
    }

    fun setAnimationSpeed(speed: Float) {
        _arenaState.update { it.copy(animationSpeed = speed) }
    }

    fun setArenaRngSeed(seed: Long) {
        _arenaState.update { it.copy(rng = BattleRngState(seed = seed)) }
    }

    fun applyGameMasterState(next: BattleArenaState) {
        val current = _arenaState.value
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(current.copy(canUndo = true))
        _arenaState.value = next.copy(canUndo = undoStack.isNotEmpty())
    }

    fun exitBattleToSetup() {
        undoStack.clear()
        matchOutcomeTracker.clearGymBadge()
        _arenaState.update { it.copy(isBattleActive = false, winner = null, canUndo = false) }
    }

    fun setArenaFieldWeather(weather: Weather) {
        _arenaState.update { it.copy(field = it.field.copy(weather = weather)) }
    }

    fun setArenaFieldTerrain(terrain: Terrain) {
        _arenaState.update { it.copy(field = it.field.copy(terrain = terrain)) }
    }

    fun toggleArenaTrickRoom() {
        _arenaState.update { s ->
            val next = if (s.field.trickRoomTurns > 0) 0 else 5
            s.copy(field = s.field.copy(trickRoomTurns = next))
        }
    }

    fun toggleHazard(sideId: BattleSideId, kind: String) {
        _arenaState.update { s ->
            val side = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
            val hz = side.hazards
            val updated = when (kind) {
                "SR" -> hz.copy(stealthRock = !hz.stealthRock)
                "SPK" -> hz.copy(spikesLayers = (hz.spikesLayers + 1) % 4)
                "TSPK" -> hz.copy(toxicSpikesLayers = (hz.toxicSpikesLayers + 1) % 3)
                "WEB" -> hz.copy(stickyWeb = !hz.stickyWeb)
                "CLEAR" -> SideHazards()
                else -> hz
            }
            val newSide = side.copy(hazards = updated)
            if (sideId == BattleSideId.SIDE_A) s.copy(sideA = newSide) else s.copy(sideB = newSide)
        }
    }

    fun toggleDamagePreview() {
        _arenaState.update { it.copy(showDamagePreview = !it.showDamagePreview) }
    }

    fun selectBattleAction(slotId: BattleSlotId, action: BattleAction) {
        _arenaState.update { s ->
            val nextActions = s.pendingActions.toMutableMap().apply { put(slotId, action) }
            val activeLiving = s.activeSlots().filter {
                s.unitAt(it)?.isFainted == false &&
                    (s.aiDifficulty == AiDifficulty.OFF || it.side == BattleSideId.SIDE_A)
            }
            val nextUnassigned = activeLiving.firstOrNull { !nextActions.containsKey(it) } ?: slotId
            s.copy(pendingActions = nextActions, selectingSlot = nextUnassigned)
        }
    }

    fun setSelectingSlot(slotId: BattleSlotId) {
        _arenaState.update { it.copy(selectingSlot = slotId) }
    }

    fun executeArenaTurn() {
        val current = _arenaState.value
        // Save immutable snapshot for instant Undo Turn
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(current.copy(canUndo = true))

        var workingRng = current.rng
        val actionsToRun = current.activeSlots().associateWith { slot ->
            val queued = current.pendingActions[slot]
            when {
                queued != null -> queued
                slot.side == BattleSideId.SIDE_B && current.aiDifficulty != AiDifficulty.OFF -> {
                    val (aiAction, nextRng) = BattleAi.chooseAction(
                        current.copy(rng = workingRng),
                        slot,
                        current.aiDifficulty
                    )
                    workingRng = nextRng
                    aiAction
                }
                else -> BattleAction.Pass
            }
        }
        val next = BattleEngine.resolveTurn(current.copy(rng = workingRng), actionsToRun)
            .copy(canUndo = undoStack.isNotEmpty())
        _arenaState.value = next
        val sfxEnabled = trainerProfile.value.badgeChimeEnabled
        if (next.winner != null) {
            playSfx(com.example.domain.DsSfxType.VICTORY_FANFARE, sfxEnabled)
        } else {
            val recent = next.events.take(4)
            when {
                recent.any { it.tone == BattleEventTone.KO } -> playSfx(com.example.domain.DsSfxType.FAINT, sfxEnabled)
                recent.any { it.text.contains("Critical", ignoreCase = true) } -> playSfx(com.example.domain.DsSfxType.CRIT_HIT, sfxEnabled)
                recent.any { it.text.contains("super effective", ignoreCase = true) } -> playSfx(com.example.domain.DsSfxType.SUPER_HIT, sfxEnabled)
                else -> playSfx(com.example.domain.DsSfxType.BATTLE_HIT, sfxEnabled)
            }
        }
        matchOutcomeTracker.recordIfFirstCompletion(next.winner, next.sideB.roster)?.let { outcome ->
            recordBattleOutcome(won = outcome.won, kos = outcome.opponentKos)
            val diffPreset = campaignSettingsStore.state.value.difficulty
            val scaledPrize = com.example.domain.NuzlockeEnforcementEngine.scalePayout(outcome.awardedDollars, diffPreset)
            val earned = if (scaledPrize > 0) sessionWalletStore.earnDollars(scaledPrize) else 0
            _lastBattleOutcome.value = outcome.copy(awardedDollars = earned)
            _sessionResultRecorded.value = null
            _postBattleLoot.value = if (earned > 0) listOf("+$${earned}") else emptyList()
            outcome.unlockedBadge?.let { badge ->
                unlockGymBadge(badge)
            }
            val ctx = outcome.encounterContext
            // Strict persistent party HP, PP & post-battle XP/leveling/evolution flow
            val activeTeam = teams.value.firstOrNull()
            if (activeTeam != null && next.sideA.roster.isNotEmpty() && ctx != null) {
                persistPartyVitalsAndAwardXp(
                    activeTeam = activeTeam,
                    sideARoster = next.sideA.roster,
                    sideBRoster = next.sideB.roster,
                    won = outcome.won,
                    isTrainerBattle = ctx.isGymChallenge || ctx.isDungeonBoss || ctx.leaderTitle.isNotBlank(),
                    isBossOrGym = ctx.isGymChallenge || ctx.isDungeonBoss
                )
            }
            if (outcome.won && ctx != null) {
                when {
                    ctx.isDungeonBoss -> {
                        val rewardKey = "${ctx.regionId}:${ctx.routeLabel}"
                        val firstClearBonus = if (partyVitalsStore.claimBossReward(rewardKey)) {
                            sessionWalletStore.addItem("Ultra Ball", 2)
                            sessionWalletStore.addItem("Revive", 1)
                            sessionWalletStore.earnDollars(500)
                        } else 0
                        val lootNote = if (firstClearBonus > 0) " Loot: +2 Ultra Ball, +1 Revive, +$$firstClearBonus!" else ""
                        logChronicle(
                            com.example.domain.ChronicleEventKind.DUNGEON_CLEAR,
                            "Cleared ${ctx.routeLabel}",
                            "Defeated ${ctx.leaderTitle.ifBlank { "Dungeon Boss" }} in ${ctx.regionName} (+$${earned}).$lootNote",
                            regionId = ctx.regionId
                        )
                        if (firstClearBonus > 0) {
                            _snackbarMessage.value = "Boss Cleared! +2 Ultra Ball, +1 Revive, +$$firstClearBonus"
                        }
                    }
                    ctx.leaderTitle.startsWith("Rival", ignoreCase = true) -> {
                        val wId = activeWorldId.value ?: ttrpgWorlds.value.firstOrNull()?.id ?: "default"
                        val nextStage = partyVitalsStore.advanceRivalArc(wId)
                        logChronicle(
                            com.example.domain.ChronicleEventKind.DISCOVERY,
                            "Beat ${ctx.leaderTitle}",
                            "Won rival arc clash in ${ctx.regionName} (+$${earned}). Next rival act: ${nextStage + 1}.",
                            regionId = ctx.regionId
                        )
                    }
                    ctx.isGymChallenge -> logChronicle(
                        com.example.domain.ChronicleEventKind.GYM_CLEAR,
                        "Defeated ${ctx.leaderTitle.ifBlank { "${ctx.routeLabel} Gym" }}",
                        "Won Town Gym battle in ${ctx.regionName} (+$${earned}).",
                        regionId = ctx.regionId
                    )
                }
            } else if (earned > 0 && ctx == null) {
                _snackbarMessage.value = "Victory! Earned $$earned"
            }
        }
    }

    private fun persistPartyVitalsAndAwardXp(
        activeTeam: TeamWithMembers,
        sideARoster: List<BattleUnit>,
        sideBRoster: List<BattleUnit>,
        won: Boolean,
        isTrainerBattle: Boolean,
        isBossOrGym: Boolean
    ) {
        val settings = campaignSettingsStore.state.value
        val avgFoeLv = if (sideBRoster.isNotEmpty()) sideBRoster.map { it.level }.average().toInt().coerceAtLeast(1) else 10
        val rawXpPool = if (won) {
            com.example.domain.XpAndEvolutionEngine.computeBattleXpReward(
                defeatedAvgLevel = avgFoeLv,
                defeatedCount = sideBRoster.size.coerceAtLeast(1),
                isTrainerBattle = isTrainerBattle,
                isBossOrGym = isBossOrGym
            )
        } else 0
        val xpPool = if (rawXpPool > 0) com.example.domain.NuzlockeEnforcementEngine.scaleXp(rawXpPool, settings.difficulty) else 0

        val ppUpdates = HashMap<String, Int>()
        var anyLevelUp = false
        val newEvoPrompts = mutableListOf<com.example.domain.PendingEvolutionPrompt>()
        val newMovePrompts = mutableListOf<com.example.domain.PendingMoveLearnPrompt>()
        val summaryRows = mutableListOf<com.example.ui.components.PostBattleMemberSummary>()
        val vitalsSnap = partyVitalsStore.state.value

        viewModelScope.launch {
            val activeRun = repository.getActiveNuzlockeRunSnapshot()
            sideARoster.forEachIndexed { idx, unit ->
                val member = activeTeam.members.firstOrNull { it.pokemonId == unit.pokemonId && it.slotOrder == idx }
                    ?: activeTeam.members.firstOrNull { it.pokemonId == unit.pokemonId }
                    ?: return@forEachIndexed
                // Persist spent PP per move
                unit.moves.forEach { m ->
                    ppUpdates[com.example.data.PartyVitalsStore.ppKey(member.id, m.apiName)] = m.currentPp.coerceIn(0, m.maxPp)
                }
                val maxHp = member.calculatedStats.hp.coerceAtLeast(1)
                val newHp = unit.currentHp.coerceIn(0, maxHp)
                val sentToGrave = com.example.domain.NuzlockeEnforcementEngine.shouldSendToGraveyard(
                    hpAfterBattle = newHp,
                    isNuzlockeActive = activeRun != null,
                    rules = settings.nuzlockeRules
                )
                if (sentToGrave) {
                    repository.upsertPcBoxEntry(
                        com.example.domain.PcBoxEntry(
                            pokemonId = member.pokemonId,
                            speciesName = member.speciesName,
                            nickname = member.nickname.ifBlank { member.speciesName },
                            level = member.level,
                            isShiny = member.isShiny,
                            boxName = "Graveyard",
                            notes = "Fainted in battle (auto-archived by Nuzlocke rule)."
                        )
                    )
                }
                // Strict survival: fainted stays 0 HP; XP only awarded to living party members on win
                if (won && newHp > 0 && xpPool > 0) {
                    val share = if (idx == 0) xpPool else (xpPool * 0.65).toInt().coerceAtLeast(15)
                    val curXp = vitalsSnap.memberXp[member.id] ?: com.example.domain.XpAndEvolutionEngine.defaultXpFor(member.level)
                    val res = com.example.domain.XpAndEvolutionEngine.applyXp(
                        speciesId = member.pokemonId,
                        currentLevel = member.level,
                        currentXp = curXp,
                        xpGain = share,
                        dismissedEvoLevel = vitalsSnap.dismissedEvoLevels[member.id]
                    )
                    partyVitalsStore.setMemberXp(member.id, res.newXp)
                    var unlockedMoveLabel: String? = null
                    var canEvo = false
                    if (res.levelsGained > 0) {
                        anyLevelUp = true
                        val oldStats = MainlineMechanics.calculateStats(
                            member.baseStats, member.ivs, member.evs, member.level, member.nature, member.pokemonId
                        )
                        val newStats = MainlineMechanics.calculateStats(
                            member.baseStats, member.ivs, member.evs, res.newLevel, member.nature, member.pokemonId
                        )
                        val hpBoost = (newStats.hp - oldStats.hp).coerceAtLeast(0)
                        repository.updateTeamMember(
                            member.copy(level = res.newLevel, currentHp = (newHp + hpBoost).coerceIn(1, newStats.hp))
                        )
                        val unlockedMoves = com.example.domain.EvolutionAndMoveLearnEngine.findNewMovesUnlocked(
                            speciesId = member.pokemonId,
                            oldLevel = member.level,
                            newLevel = res.newLevel,
                            existingMoves = member.moveApiNames
                        )
                        unlockedMoves.forEach { ml ->
                            unlockedMoveLabel = ml.displayName
                            newMovePrompts += com.example.domain.PendingMoveLearnPrompt(
                                teamId = member.teamId,
                                memberId = member.id,
                                nickname = member.nickname.ifBlank { member.speciesName },
                                level = res.newLevel,
                                newMoveApiName = ml.moveApiName,
                                newMoveDisplayName = ml.displayName,
                                currentMoves = member.moveApiNames
                            )
                        }
                        res.evolutionCandidate?.let { cand ->
                            canEvo = true
                            val evolvedBase = com.example.domain.XpAndEvolutionEngine.estimateEvolvedBaseStats(member.baseStats)
                            val evoStats = MainlineMechanics.calculateStats(
                                evolvedBase, member.ivs, member.evs, res.newLevel, member.nature, cand.toSpeciesId
                            )
                            newEvoPrompts += com.example.domain.PendingEvolutionPrompt(
                                teamId = member.teamId,
                                memberId = member.id,
                                nickname = member.nickname,
                                level = res.newLevel,
                                fromSpeciesId = member.pokemonId,
                                fromSpeciesName = member.speciesName,
                                toSpeciesId = cand.toSpeciesId,
                                toSpeciesName = cand.toName,
                                targetTypes = cand.targetTypes,
                                oldStats = newStats,
                                newStats = evoStats
                            )
                        }
                    } else {
                        repository.updateMemberHp(member.id, newHp)
                    }
                    val curFloor = com.example.domain.XpAndEvolutionEngine.defaultXpFor(res.newLevel)
                    val nextCeil = com.example.domain.XpAndEvolutionEngine.defaultXpFor((res.newLevel + 1).coerceAtMost(100))
                    val xpProg = if (nextCeil > curFloor) ((res.newXp - curFloor).toFloat() / (nextCeil - curFloor)).coerceIn(0f, 1f) else 1f
                    summaryRows += com.example.ui.components.PostBattleMemberSummary(
                        name = member.nickname.ifBlank { member.speciesName },
                        level = res.newLevel,
                        xpGain = share,
                        xpProgress = xpProg,
                        currentHp = newHp,
                        maxHp = maxHp,
                        leveledUp = res.levelsGained > 0,
                        canEvolve = canEvo,
                        newMoveName = unlockedMoveLabel,
                        sentToGraveyard = sentToGrave
                    )
                } else {
                    repository.updateMemberHp(member.id, newHp)
                    val curXp = vitalsSnap.memberXp[member.id] ?: com.example.domain.XpAndEvolutionEngine.defaultXpFor(member.level)
                    val curFloor = com.example.domain.XpAndEvolutionEngine.defaultXpFor(member.level)
                    val nextCeil = com.example.domain.XpAndEvolutionEngine.defaultXpFor((member.level + 1).coerceAtMost(100))
                    val xpProg = if (nextCeil > curFloor) ((curXp - curFloor).toFloat() / (nextCeil - curFloor)).coerceIn(0f, 1f) else 1f
                    summaryRows += com.example.ui.components.PostBattleMemberSummary(
                        name = member.nickname.ifBlank { member.speciesName },
                        level = member.level,
                        xpGain = 0,
                        xpProgress = xpProg,
                        currentHp = newHp,
                        maxHp = maxHp,
                        sentToGraveyard = sentToGrave
                    )
                }
            }
            partyVitalsStore.setMovePpBatch(ppUpdates)
            _postBattleSummaries.value = summaryRows
            if (anyLevelUp) playSfx(com.example.domain.DsSfxType.LEVEL_UP_CHIME)
            if (newEvoPrompts.isNotEmpty()) {
                evolutionQueue.addAll(newEvoPrompts)
                if (_pendingEvolution.value == null) {
                    _pendingEvolution.value = evolutionQueue.removeFirstOrNull()
                }
            }
            if (newMovePrompts.isNotEmpty()) {
                moveLearnQueue.addAll(newMovePrompts)
                if (_pendingMoveLearn.value == null && _pendingEvolution.value == null) {
                    _pendingMoveLearn.value = moveLearnQueue.removeFirstOrNull()
                }
            }
        }
    }

    fun confirmMoveLearn(slotIndex: Int) {
        val prompt = _pendingMoveLearn.value ?: return
        viewModelScope.launch {
            val team = teams.value.firstOrNull { it.id == prompt.teamId }
            val member = team?.members?.firstOrNull { it.id == prompt.memberId }
            if (member != null) {
                val updated = member.moveApiNames.toMutableList()
                if (slotIndex in updated.indices) {
                    updated[slotIndex] = prompt.newMoveApiName
                } else if (updated.size < 4) {
                    updated.add(prompt.newMoveApiName)
                }
                repository.updateTeamMember(member.copy(moveApiNames = updated.take(4)))
                _snackbarMessage.value = "${prompt.nickname} learned ${prompt.newMoveDisplayName}!"
            }
            _pendingMoveLearn.value = moveLearnQueue.removeFirstOrNull()
        }
    }

    fun skipMoveLearn() {
        val prompt = _pendingMoveLearn.value ?: return
        _snackbarMessage.value = "${prompt.nickname} did not learn ${prompt.newMoveDisplayName}."
        _pendingMoveLearn.value = moveLearnQueue.removeFirstOrNull()
    }

    fun confirmEvolution(prompt: com.example.domain.PendingEvolutionPrompt) {
        viewModelScope.launch {
            val team = teams.value.firstOrNull { it.id == prompt.teamId }
            val member = team?.members?.firstOrNull { it.id == prompt.memberId }
            if (member != null) {
                val evolvedBase = com.example.domain.XpAndEvolutionEngine.estimateEvolvedBaseStats(member.baseStats)
                val evolvedMaxHp = prompt.newStats.hp.coerceAtLeast(1)
                val hpRatio = member.currentHp.toFloat() / member.calculatedStats.hp.coerceAtLeast(1)
                val nextHp = if (member.currentHp <= 0) 0 else (hpRatio * evolvedMaxHp).toInt().coerceIn(1, evolvedMaxHp)
                repository.updateTeamMember(
                    member.copy(
                        pokemonId = prompt.toSpeciesId,
                        apiName = prompt.toSpeciesName.lowercase(),
                        speciesName = prompt.toSpeciesName,
                        types = prompt.targetTypes.ifEmpty { member.types },
                        baseStats = evolvedBase,
                        currentHp = nextHp
                    )
                )
                repository.setDexStatus(prompt.toSpeciesId, com.example.domain.LivingDexStatus.CAUGHT)
                partyVitalsStore.clearEvolutionDismissal(member.id)
                playSfx(com.example.domain.DsSfxType.EVOLUTION_FANFARE)
                logChronicle(
                    com.example.domain.ChronicleEventKind.DISCOVERY,
                    "${prompt.fromSpeciesName} evolved!",
                    "Became ${prompt.toSpeciesName} at Lv.${prompt.level}."
                )
                _snackbarMessage.value = "Congratulations! ${prompt.fromSpeciesName} evolved into ${prompt.toSpeciesName}!"
            }
            val nextEvo = evolutionQueue.removeFirstOrNull()
            _pendingEvolution.value = nextEvo
            if (nextEvo == null && _pendingMoveLearn.value == null) {
                _pendingMoveLearn.value = moveLearnQueue.removeFirstOrNull()
            }
        }
    }

    fun cancelEvolution(prompt: com.example.domain.PendingEvolutionPrompt) {
        partyVitalsStore.dismissEvolutionAtLevel(prompt.memberId, prompt.level)
        _snackbarMessage.value = "Stopped ${prompt.fromSpeciesName}'s evolution."
        val nextEvo = evolutionQueue.removeFirstOrNull()
        _pendingEvolution.value = nextEvo
        if (nextEvo == null && _pendingMoveLearn.value == null) {
            _pendingMoveLearn.value = moveLearnQueue.removeFirstOrNull()
        }
    }

    fun undoLastTurn() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        _arenaState.value = previous.copy(canUndo = undoStack.isNotEmpty(), pendingActions = emptyMap())
        _snackbarMessage.value = "Rewound to Turn ${previous.field.turnNumber}"
    }

    fun applyForcedSwitch(slotId: BattleSlotId, newIndex: Int) {
        _arenaState.update { BattleEngine.applyForcedSwitch(it, slotId, newIndex) }
    }

    fun inflictStatusOnSlot(slotId: BattleSlotId, status: MajorStatus) {
        _arenaState.update { s ->
            val side = s.sideOf(slotId)
            val newSide = if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(slotId.position)
                val trainer = side.trainers[tIdx]
                val localPos = side.localSlotOffset(slotId.position)
                val idx = trainer.activeIndexFor(localPos) ?: return@update s
                val u = trainer.roster.getOrNull(idx) ?: return@update s
                val updated = trainer.roster.toMutableList()
                updated[idx] = u.copy(
                    status = status,
                    sleepTurnsLeft = if (status == MajorStatus.SLEEP) 2 else 0,
                    freezeTurns = 0
                )
                side.withUpdatedTrainer(tIdx, trainer.copy(roster = updated))
            } else {
                val idx = side.activeIndexFor(slotId.position) ?: return@update s
                val u = side.roster.getOrNull(idx) ?: return@update s
                val updated = side.roster.toMutableList()
                updated[idx] = u.copy(
                    status = status,
                    sleepTurnsLeft = if (status == MajorStatus.SLEEP) 2 else 0,
                    freezeTurns = 0
                )
                side.copy(roster = updated)
            }
            if (slotId.side == BattleSideId.SIDE_A) s.copy(sideA = newSide) else s.copy(sideB = newSide)
        }
    }

    fun saveCurrentReplay() {
        val s = _arenaState.value
        if (s.events.isEmpty()) return
        val winnerLabel = when (s.winner) {
            BattleSideId.SIDE_A -> s.sideA.trainerLabel
            BattleSideId.SIDE_B -> s.sideB.trainerLabel
            null -> "In Progress"
        }
        viewModelScope.launch {
            repository.saveBattleReplay(
                title = "${s.sideA.trainerLabel} vs ${s.sideB.trainerLabel}",
                format = s.format.name,
                sideALabel = s.sideA.trainerLabel,
                sideBLabel = s.sideB.trainerLabel,
                winnerLabel = winnerLabel,
                turnCount = s.field.turnNumber,
                events = s.events,
                reverseEvents = true
            )
            _snackbarMessage.value = "Replay saved locally"
        }
    }

    fun deleteReplay(replayId: Long) {
        viewModelScope.launch {
            repository.deleteBattleReplay(replayId)
            _snackbarMessage.value = "Replay deleted"
        }
    }

    // Comparator / Damage Calc Actions
    fun pickCompareUnit(slotIsA: Boolean, pokemonId: Int) {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { d ->
                    val unit = CompareUnit(
                        pokemonId = d.id,
                        name = d.displayName,
                        types = d.types,
                        baseStats = d.baseStats,
                        ability = d.abilities.firstOrNull()?.name ?: ""
                    )
                    if (slotIsA) _compareA.value = unit else _compareB.value = unit
                }
                .onFailure { _snackbarMessage.value = "Failed to load #$pokemonId" }
        }
    }

    fun updateCompareUnit(slotIsA: Boolean, transform: (CompareUnit) -> CompareUnit) {
        if (slotIsA) _compareA.update { it?.let(transform) }
        else _compareB.update { it?.let(transform) }
    }

    fun sendToDamageCalc(attacker: CompareUnit, defender: CompareUnit) {
        _compareA.value = attacker
        _compareB.value = defender
        _currentTab.value = MainTab.TOOLS
        _toolsTab.value = ToolsTab.CALC
    }

    fun sendAttackerToCalc(attacker: CompareUnit) {
        _compareA.value = attacker
        _currentTab.value = MainTab.TOOLS
        _toolsTab.value = ToolsTab.CALC
        _subScreen.value = SubScreen.None
    }

    // Speed Tier Tracker Actions
    fun addSpeedEntryByDexId(pokemonId: Int, sideTag: String = "A") {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { d ->
                    val entry = SpeedTrackerEntry(
                        uid = nextSpeedUid++, pokemonId = d.id, name = d.displayName,
                        types = d.types, baseSpeed = d.baseStats.spe, sideTag = sideTag
                    )
                    _speedEntries.update { it + entry }
                }
                .onFailure { _snackbarMessage.value = "Failed to load #$pokemonId" }
        }
    }

    fun loadTeamIntoSpeedTracker(team: TeamWithMembers, sideTag: String = "A") {
        val added = team.members.map { m ->
            SpeedTrackerEntry(
                uid = nextSpeedUid++, pokemonId = m.pokemonId, name = m.displayLabel,
                types = m.types, baseSpeed = m.baseStats.spe, level = m.level, nature = m.nature,
                speedIv = m.ivs.spe, speedEv = m.evs.spe,
                hasChoiceScarf = m.heldItemEnum == HeldItem.CHOICE_SCARF, sideTag = sideTag
            )
        }
        _speedEntries.update { it + added }
        _snackbarMessage.value = "Added ${added.size} units to Speed Tracker"
    }

    fun updateSpeedEntry(uid: Long, transform: (SpeedTrackerEntry) -> SpeedTrackerEntry) {
        _speedEntries.update { list -> list.map { if (it.uid == uid) transform(it) else it } }
    }

    fun removeSpeedEntry(uid: Long) { _speedEntries.update { list -> list.filterNot { it.uid == uid } } }
    fun toggleSpeedTrickRoom() { _speedTrickRoom.update { !it } }
    fun clearSpeedTracker() { _speedEntries.value = emptyList() }

    // Types Tab Actions
    fun selectAttackType(type: PokeType) { _selectedAttackType.value = type }
    fun toggleDefenderType(type: PokeType) {
        val t1 = _defenderType1.value
        val t2 = _defenderType2.value
        when {
            t1 == type -> { _defenderType1.value = t2; _defenderType2.value = null }
            t2 == type -> _defenderType2.value = null
            t1 == null -> _defenderType1.value = type
            t2 == null -> _defenderType2.value = type
            else -> { _defenderType1.value = t2; _defenderType2.value = type }
        }
    }
    fun clearDefenderTypes() { _defenderType1.value = null; _defenderType2.value = null }

    // TTRPG World Atlas Actions
    fun selectAtlasWorld(worldId: String?) {
        _activeWorldId.value = worldId
        _activeRegionId.value = null
    }

    fun selectAtlasRegion(regionId: String?) {
        _activeRegionId.value = regionId
    }

    fun showToastMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun generateTtrpgWorld(config: TtrpgWorldConfig) {
        if (_isGeneratingWorld.value) return
        viewModelScope.launch {
            _isGeneratingWorld.value = true
            try {
                val snapshot = allPokemonIndex.value
                val world = kotlinx.coroutines.withContext(Dispatchers.Default) {
                    val pSettings = com.example.domain.PlanetarySettings(
                        generatorVersion = com.example.domain.PlanetaryWorldEngine.GENERATOR_VERSION,
                        seed = config.seed,
                        width = com.example.domain.PlanetAtlasEngine.TEX_W,
                        height = com.example.domain.PlanetAtlasEngine.TEX_H,
                        seaLevel = 0.50f,
                        axialTiltDeg = 23.4f,
                        continentCount = config.regionCount.coerceIn(2, 6),
                        splitSuperContinents = true
                    )
                    val atlas = com.example.domain.PlanetaryWorldEngine.generate(pSettings)
                    WorldAtlasGenerator.generateWorldFromPlanet(atlas, config, snapshot)
                }
                repository.saveTtrpgWorld(world)
                repository.rebuildFtsIndex()
                _activeWorldId.value = world.id
                _activeRegionId.value = null
                _snackbarMessage.value = "Created \"${world.name}\" (${world.regions.size} regions)"
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                _snackbarMessage.value = "World generation failed: ${e.message}"
            } finally {
                _isGeneratingWorld.value = false
            }
        }
    }

    fun deleteTtrpgWorld(worldId: String) {
        viewModelScope.launch {
            val worldSnapshot = ttrpgWorlds.value.firstOrNull { it.id == worldId }
            repository.deleteTtrpgWorld(worldId)
            com.example.ui.map.DevicePerfDetector.deleteWorldKeys(getApplication(), worldId)
            worldSnapshot?.regions?.forEach { reg ->
                com.example.data.AtlasTokensStore.deleteRegionKeys(getApplication(), reg.id)
                com.example.data.AtlasOverlayStore.deleteRegionKeys(getApplication(), reg.id)
            }
            if (_activeWorldId.value == worldId) {
                _activeWorldId.value = null
                _activeRegionId.value = null
            }
            _snackbarMessage.value = "World deleted"
        }
    }

    fun importTtrpgWorldJson(json: String) {
        viewModelScope.launch {
            WorldAtlasCodec.importWorld(json)
                .onSuccess { world ->
                    repository.saveTtrpgWorld(world)
                    _activeWorldId.value = world.id
                    _activeRegionId.value = null
                    _snackbarMessage.value = "Imported \"${world.name}\""
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Invalid atlas file: ${err.message}"
                }
        }
    }

    fun upsertTtrpgPin(worldId: String, pin: TtrpgPin) {
        viewModelScope.launch {
            repository.upsertTtrpgPin(worldId, pin)
            repository.rebuildFtsIndex()
            syncLeagueNodeFromPin(worldId, pin)
        }
    }

    private suspend fun syncLeagueNodeFromPin(worldId: String, pin: TtrpgPin) {
        if (pin.category != com.example.domain.TtrpgPinCategory.GYM && pin.category != com.example.domain.TtrpgPinCategory.LEAGUE) return
        val world = ttrpgWorlds.value.firstOrNull { it.id == worldId } ?: return
        val nodes = gymLeagueNodes.value.ifEmpty { repository.gymLeagueNodes.first() }
        val matched = com.example.domain.AtlasLeagueSyncEngine.findMatchingNodeForPin(pin, world.pins, nodes) ?: return
        val pinCleared = com.example.domain.AtlasLeagueSyncEngine.isPinCleared(pin.note)
        if (matched.cleared == pinCleared) return
        val updatedNode = matched.copy(
            cleared = pinCleared,
            wins = if (pinCleared) matched.wins + 1 else matched.wins,
            clearedAt = if (pinCleared) System.currentTimeMillis() else 0L
        )
        repository.saveGymLeagueNode(updatedNode)
        val refreshedNodes = nodes.map { if (it.id == matched.id) updatedNode else it }
        val nextCap = com.example.domain.GymLeagueEngine.nextLevelCap(refreshedNodes)
        repository.getActiveNuzlockeRunSnapshot()?.let { run ->
            if (run.hardcoreLevelCap && run.levelCap != nextCap) {
                repository.saveNuzlockeRun(run.copy(levelCap = nextCap))
            }
        }
        val badgeIdx = com.example.domain.AtlasLeagueSyncEngine.matchingBadgeIndex(matched)
        if (pinCleared && badgeIdx != null) {
            val badgeSlot = repository.badgeCaseEntries.first().getOrNull(badgeIdx)
            if (badgeSlot != null && !badgeSlot.earned) {
                repository.setBadgeEarnedAtomic(badgeSlot.id, true)
                repository.updateTrainerProfile { p ->
                    if (badgeSlot.id !in p.earnedBadgeIds) p.copy(earnedBadgeIds = p.earnedBadgeIds + badgeSlot.id) else p
                }
            }
        }
        playSfx(if (pinCleared) com.example.domain.DsSfxType.BADGE_CHIME_2 else com.example.domain.DsSfxType.UI_TICK)
        _snackbarMessage.value = if (pinCleared) {
            "Synced League clear: ${matched.title} (Cap Lv.$nextCap)"
        } else {
            "Reopened League stage: ${matched.title}"
        }
    }

    private suspend fun syncAtlasPinFromLeagueNode(node: com.example.domain.GymLeagueNodeModel, cleared: Boolean) {
        for (world in ttrpgWorlds.value) {
            val matchedPin = com.example.domain.AtlasLeagueSyncEngine.findMatchingPinForNode(
                node,
                world.pins,
                gymLeagueNodes.value
            )
            if (matchedPin != null && com.example.domain.AtlasLeagueSyncEngine.isPinCleared(matchedPin.note) != cleared) {
                val updatedNote = com.example.domain.AtlasLeagueSyncEngine.withClearedMarker(matchedPin.note, cleared)
                repository.upsertTtrpgPin(
                    world.id,
                    matchedPin.copy(note = updatedNote, discovered = matchedPin.discovered || cleared)
                )
            }
        }
    }

    fun deleteTtrpgPin(worldId: String, pinId: String) {
        viewModelScope.launch {
            repository.deleteTtrpgPin(worldId, pinId)
            repository.rebuildFtsIndex()
            _snackbarMessage.value = "Pin removed"
        }
    }

    suspend fun searchGlobalFts(
        query: String,
        category: String
    ): List<com.example.data.local.SearchIndexFtsEntity> {
        repository.ensureFtsIndexed()
        return repository.searchGlobalFts(query, category)
    }

    fun sendEncounterToArena(pokemonId: Int, wildLevel: Int) {
        val regionId = activeRegionId.value.orEmpty()
        val region = ttrpgWorlds.value.flatMap { it.regions }.firstOrNull { it.id == regionId }
        val species = allPokemonIndex.value.firstOrNull { it.id == pokemonId }
        val regionName = region?.name ?: "Overworld"
        val speciesName = species?.displayName ?: "#$pokemonId"
        matchOutcomeTracker.armEncounterContext(
            com.example.domain.PendingEncounterContext(
                regionId = regionId,
                regionName = regionName,
                routeLabel = "$regionName Wild",
                speciesId = pokemonId,
                speciesName = speciesName,
                wildLevel = wildLevel.coerceIn(1, 100),
                isWildEncounter = true
            )
        )
        _lastBattleOutcome.value = null
        _sessionResultRecorded.value = null
        playSfx(com.example.domain.DsSfxType.ENCOUNTER_ALERT)
        _currentTab.value = MainTab.BATTLE
        openArenaAddSetup(BattleSideId.SIDE_B, pokemonId, trainerIndex = 0, suggestedLevel = wildLevel)
        _snackbarMessage.value = "Wild $speciesName Lv.$wildLevel loaded for Side B"
    }

    fun purchaseMartItem(itemName: String, price: Int): Boolean {
        val ok = sessionWalletStore.purchaseItem(itemName, price)
        if (ok) {
            playSfx(com.example.domain.DsSfxType.MART_COIN)
            val snap = sessionWallet.value
            val qty = snap.countOf(com.example.domain.SessionWalletSnapshot.itemKey(itemName))
            _snackbarMessage.value = if (snap.gmInfiniteMoney) {
                "Bought $itemName ($qty in bag) · GM ∞"
            } else {
                "Bought $itemName ($qty in bag) for $$price"
            }
        } else {
            _snackbarMessage.value = "Not enough Poké Dollars for $itemName"
        }
        return ok
    }

    fun setSessionStripExpanded(expanded: Boolean) {
        sessionWalletStore.setStripExpanded(expanded)
    }

    fun healPartyFromTown(teamId: Long? = null, townTitle: String = "Town") {
        val list = teams.value
        val target = if (teamId != null) list.firstOrNull { it.id == teamId } else list.firstOrNull()
        if (target == null) {
            _snackbarMessage.value = "No saved teams yet — create a team in Teams to heal it."
            return
        }
        viewModelScope.launch {
            val activeRun = repository.getActiveNuzlockeRunSnapshot()
            val rules = campaignSettingsStore.state.value.nuzlockeRules
            val protectFallen = activeRun != null && rules.enforcePermadeath
            if (protectFallen) {
                val living = target.members.filter { it.currentHp > 0 }
                living.forEach { m ->
                    repository.updateMemberHp(m.id, m.calculatedStats.hp.coerceAtLeast(1))
                }
                partyVitalsStore.restoreAllPpForMembers(living.map { it.id })
                val fallenCount = target.members.size - living.size
                val note = if (fallenCount > 0) " ($fallenCount fallen kept in Graveyard)" else ""
                _snackbarMessage.value = "Healed living members at $townTitle$note."
            } else {
                repository.healEntireTeam(target)
                partyVitalsStore.restoreAllPpForMembers(target.members.map { it.id })
                _snackbarMessage.value = "${target.name} fully healed (HP & PP) at $townTitle!"
            }
            playSfx(com.example.domain.DsSfxType.HEAL_CHIME)
            logChronicle(
                com.example.domain.ChronicleEventKind.CAMP,
                "Rested at $townTitle",
                "${target.name} restored at the Pokémon Center."
            )
        }
    }

    fun recordBattleEncounterResult(result: String) {
        val outcome = _lastBattleOutcome.value ?: return
        val ctx = outcome.encounterContext ?: return
        if (_sessionResultRecorded.value != null) return
        _sessionResultRecorded.value = "Saving..."
        val speciesId = ctx.speciesId
        val speciesName = ctx.speciesName.ifBlank { "Wild Pokémon" }
        viewModelScope.launch {
            val activeRun = repository.getActiveNuzlockeRunSnapshot()
            when (result) {
                "CAUGHT" -> {
                    if (speciesId > 0) {
                        repository.setDexStatus(speciesId, com.example.domain.LivingDexStatus.CAUGHT)
                    }
                    if (activeRun != null) {
                        repository.saveNuzlockeEncounter(
                            com.example.domain.NuzlockeEncounterModel(
                                runId = activeRun.id,
                                routeKey = "${ctx.regionId}_${ctx.routeLabel.lowercase().replace(" ", "_")}",
                                routeLabel = ctx.routeLabel,
                                pokemonId = speciesId,
                                speciesName = speciesName,
                                status = com.example.domain.NuzlockeEncounterStatus.CAUGHT,
                                caughtLevel = ctx.wildLevel.coerceIn(1, 100),
                                notes = "Logged from Battle Arena"
                            )
                        )
                    }
                    logChronicle(
                        com.example.domain.ChronicleEventKind.NUZLOCKE_CATCH,
                        "Caught $speciesName",
                        "Lv.${ctx.wildLevel} at ${ctx.routeLabel}" + (if (activeRun != null) " (${activeRun.name})" else ""),
                        regionId = ctx.regionId
                    )
                    playSfx(com.example.domain.DsSfxType.CAPTURE_CONFIRM)
                    _sessionResultRecorded.value = if (activeRun != null) {
                        "Saved $speciesName to Living Dex, ${activeRun.name} & Journal!"
                    } else {
                        "Saved $speciesName to Living Dex & Journal! (Start a Nuzlocke run in Campaign to track rules)"
                    }
                }
                "DEFEATED" -> {
                    if (speciesId > 0) {
                        val cur = com.example.domain.LivingDexStatus.fromRaw(
                            repository.getUserMetaSnapshot(speciesId)?.dexStatus
                        )
                        if (!cur.isSeenOrHigher) {
                            repository.setDexStatus(speciesId, com.example.domain.LivingDexStatus.SEEN)
                        }
                    }
                    if (activeRun != null) {
                        repository.saveNuzlockeEncounter(
                            com.example.domain.NuzlockeEncounterModel(
                                runId = activeRun.id,
                                routeKey = "${ctx.regionId}_${ctx.routeLabel.lowercase().replace(" ", "_")}",
                                routeLabel = ctx.routeLabel,
                                pokemonId = speciesId,
                                speciesName = speciesName,
                                status = com.example.domain.NuzlockeEncounterStatus.MISSED,
                                caughtLevel = ctx.wildLevel.coerceIn(1, 100),
                                notes = "Defeated in Battle Arena"
                            )
                        )
                    }
                    logChronicle(
                        com.example.domain.ChronicleEventKind.ROAD_EVENT,
                        "Defeated wild $speciesName",
                        "Lv.${ctx.wildLevel} at ${ctx.routeLabel}",
                        regionId = ctx.regionId
                    )
                    playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
                    _sessionResultRecorded.value = "Recorded defeat of $speciesName."
                }
                else -> {
                    if (activeRun != null) {
                        repository.saveNuzlockeEncounter(
                            com.example.domain.NuzlockeEncounterModel(
                                runId = activeRun.id,
                                routeKey = "${ctx.regionId}_${ctx.routeLabel.lowercase().replace(" ", "_")}",
                                routeLabel = ctx.routeLabel,
                                pokemonId = speciesId,
                                speciesName = speciesName,
                                status = com.example.domain.NuzlockeEncounterStatus.MISSED,
                                caughtLevel = ctx.wildLevel.coerceIn(1, 100),
                                notes = "Fled from encounter"
                            )
                        )
                    }
                    playSfx(com.example.domain.DsSfxType.UI_BACK)
                    _sessionResultRecorded.value = "Logged encounter as fled."
                }
            }
            matchOutcomeTracker.clearEncounterContext()
        }
    }

    fun dismissLastBattleOutcome() {
        _lastBattleOutcome.value = null
        _sessionResultRecorded.value = null
    }

    fun consumeBagFieldItem(itemName: String): Boolean {
        val ok = sessionWalletStore.consumeItem(itemName)
        if (ok) {
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Used $itemName!"
        } else {
            _snackbarMessage.value = "No $itemName left in Bag."
        }
        return ok
    }

    fun useBagMedicineInBattle(itemKey: String, slotId: BattleSlotId, rosterIndex: Int): String {
        val item = com.example.domain.BagItemCatalog.find(itemKey) ?: return "Item not found."
        if (sessionWallet.value.countOf(item.key) <= 0) return "Out of ${item.displayName}!"
        val state = _arenaState.value
        val side = state.sideOf(slotId)
        val unit = if (side.trainers.isNotEmpty()) {
            side.trainers[side.trainerOwnerIndex(slotId.position)].roster.getOrNull(rosterIndex)
        } else {
            side.roster.getOrNull(rosterIndex)
        } ?: return "Invalid ally."
        val res = com.example.domain.BagUseEngine.applyMedicine(item, unit.currentHp, unit.maxHp, unit.name)
        if (!res.applied) {
            _snackbarMessage.value = res.reason
            return res.reason
        }
        if (!sessionWalletStore.consumeItem(item.displayName)) return "Out of ${item.displayName}!"
        _arenaState.update { s ->
            val curSide = s.sideOf(slotId)
            val nextSide = if (curSide.trainers.isNotEmpty()) {
                val tIdx = curSide.trainerOwnerIndex(slotId.position)
                val trainer = curSide.trainers[tIdx]
                val updatedRoster = trainer.roster.toMutableList()
                val curUnit = updatedRoster.getOrNull(rosterIndex) ?: return@update s
                updatedRoster[rosterIndex] = curUnit.copy(currentHp = res.newHp)
                curSide.withUpdatedTrainer(tIdx, trainer.copy(roster = updatedRoster))
            } else {
                val updatedRoster = curSide.roster.toMutableList()
                val curUnit = updatedRoster.getOrNull(rosterIndex) ?: return@update s
                updatedRoster[rosterIndex] = curUnit.copy(currentHp = res.newHp)
                curSide.copy(roster = updatedRoster)
            }
            val logEvt = BattleNarrativeEvent(
                id = s.nextEventId,
                turn = s.field.turnNumber,
                text = "[BAG] Used ${item.displayName}: ${res.reason}",
                tone = BattleEventTone.ITEM
            )
            val nextEvents = (listOf(logEvt) + s.events).take(200)
            if (slotId.side == BattleSideId.SIDE_A) s.copy(sideA = nextSide, events = nextEvents, nextEventId = s.nextEventId + 1)
            else s.copy(sideB = nextSide, events = nextEvents, nextEventId = s.nextEventId + 1)
        }
        playSfx(com.example.domain.DsSfxType.HEAL_CHIME)
        _snackbarMessage.value = res.reason
        return res.reason
    }

    fun useBagMedicineOnTeam(itemKey: String, teamId: Long, memberId: Long): String {
        val item = com.example.domain.BagItemCatalog.find(itemKey) ?: return "Item not found."
        if (sessionWallet.value.countOf(item.key) <= 0) return "Out of ${item.displayName}!"
        val team = teams.value.firstOrNull { it.id == teamId } ?: return "Team not found."
        val member = team.members.firstOrNull { it.id == memberId } ?: return "Member not found."
        val maxHp = MainlineMechanics.calculateStats(
            member.baseStats, member.ivs, member.evs, member.level, member.nature, member.pokemonId
        ).hp.coerceAtLeast(1)
        val res = com.example.domain.BagUseEngine.applyMedicine(
            item, member.currentHp.coerceIn(0, maxHp), maxHp, member.displayLabel
        )
        if (!res.applied) {
            _snackbarMessage.value = res.reason
            return res.reason
        }
        if (!sessionWalletStore.consumeItem(item.displayName)) return "Out of ${item.displayName}!"
        viewModelScope.launch { repository.updateMemberHp(member.id, res.newHp) }
        playSfx(com.example.domain.DsSfxType.HEAL_CHIME)
        _snackbarMessage.value = res.reason
        return res.reason
    }

    fun throwBagBallInBattle(itemKey: String): com.example.domain.BattleBallThrowOutcome? {
        val item = com.example.domain.BagItemCatalog.find(itemKey) ?: return null
        val ball = item.ballType ?: return null
        if (sessionWallet.value.countOf(item.key) <= 0) {
            _snackbarMessage.value = "Out of ${item.displayName}!"
            return null
        }
        val state = _arenaState.value
        if (!state.isBattleActive || state.winner != null) {
            _snackbarMessage.value = "Cannot throw a Poké Ball right now."
            return null
        }
        val targetSlot = BattleSlotId.forSide(BattleSideId.SIDE_B, state.format)
            .firstOrNull { state.unitAt(it)?.isFainted == false } ?: return null
        val targetUnit = state.unitAt(targetSlot) ?: return null
        val playerLevel = BattleSlotId.forSide(BattleSideId.SIDE_A, state.format)
            .firstNotNullOfOrNull { state.unitAt(it)?.takeIf { u -> !u.isFainted }?.level } ?: 50
        val alreadyCaught = com.example.domain.LivingDexStatus.fromRaw(userMetaMap.value[targetUnit.pokemonId]?.dexStatus).isCaughtOrShiny
        if (!sessionWalletStore.consumeItem(item.displayName)) return null
        playSfx(com.example.domain.DsSfxType.BALL_THROW)
        val outcome = com.example.domain.BagUseEngine.throwBall(
            ball = ball,
            target = targetUnit,
            turnNumber = state.field.turnNumber,
            playerLevel = playerLevel,
            alreadyCaught = alreadyCaught
        )
        _arenaState.update { s ->
            val ev = BattleNarrativeEvent(
                id = s.nextEventId,
                turn = s.field.turnNumber,
                text = "[BALL] ${outcome.message} (${String.format(java.util.Locale.US, "%.1f", outcome.odds.catchChancePct)}% odds)",
                tone = if (outcome.throwResult.caught) BattleEventTone.KO else BattleEventTone.ITEM
            )
            val nextEvents = (listOf(ev) + s.events).take(200)
            if (outcome.throwResult.caught) {
                s.copy(winner = BattleSideId.SIDE_A, events = nextEvents, nextEventId = s.nextEventId + 1)
            } else {
                s.copy(events = nextEvents, nextEventId = s.nextEventId + 1)
            }
        }
        if (outcome.throwResult.caught) {
            playSfx(com.example.domain.DsSfxType.CAPTURE_CONFIRM)
            val prevCtx = matchOutcomeTracker.activeEncounter ?: com.example.domain.PendingEncounterContext(
                regionId = activeRegionId.value.orEmpty(),
                regionName = ttrpgWorlds.value.flatMap { it.regions }.firstOrNull { it.id == activeRegionId.value }?.name ?: "Overworld",
                routeLabel = "Wild Battle",
                speciesId = targetUnit.pokemonId,
                speciesName = targetUnit.name,
                wildLevel = targetUnit.level,
                isWildEncounter = true
            )
            matchOutcomeTracker.armEncounterContext(prevCtx.copy(speciesId = targetUnit.pokemonId, speciesName = targetUnit.name, wildLevel = targetUnit.level, isWildEncounter = true))
            val earned = sessionWalletStore.earnDollars(targetUnit.level * 15)
            _lastBattleOutcome.value = com.example.domain.RecordedBattleOutcome(
                won = true,
                opponentKos = 1,
                unlockedBadge = null,
                encounterContext = matchOutcomeTracker.activeEncounter,
                awardedDollars = earned
            )
            _sessionResultRecorded.value = null
            recordBattleEncounterResult("CAUGHT")
        } else {
            playSfx(com.example.domain.DsSfxType.BALL_BREAK_FREE)
        }
        _snackbarMessage.value = outcome.message
        return outcome
    }

    /**
     * Throws a real Poké Ball from the Bag directly at a rolled Atlas wild encounter.
     * Adds caught Pokémon to the active team (< 6 members) or overflows safely to PC Box,
     * marks Living Dex status, logs a World Chronicle entry, and triggers chiptune SFX.
     */
    fun throwBallAtWildEncounter(
        roll: com.example.domain.RolledEncounter,
        ball: com.example.domain.PokeBallType,
        regionName: String,
        biomeName: String,
        isNightOrCave: Boolean,
        isWater: Boolean,
        onResult: (com.example.domain.WildCatchOutcome) -> Unit
    ) {
        if (!sessionWalletStore.consumeItem(ball.displayName)) {
            val emptyMsg = "Out of ${ball.displayName}s — buy more at a town Mart."
            _snackbarMessage.value = emptyMsg
            onResult(
                com.example.domain.WildCatchOutcome(
                    ball = ball,
                    speciesId = roll.pokemonId,
                    speciesName = roll.displayName,
                    level = roll.level,
                    isShiny = roll.isShiny,
                    oddsPct = 0.0,
                    shakes = 0,
                    criticalCapture = false,
                    caught = false,
                    message = emptyMsg
                )
            )
            return
        }
        playSfx(com.example.domain.DsSfxType.BALL_THROW)
        val alreadyCaught = com.example.domain.LivingDexStatus
            .fromRaw(userMetaMap.value[roll.pokemonId]?.dexStatus).isCaughtOrShiny
        val activeTeam = teams.value.firstOrNull()
        val playerLevel = activeTeam?.members?.maxOfOrNull { it.level } ?: 25
        val input = com.example.domain.CaptureInput(
            pokemonId = roll.pokemonId,
            speciesName = roll.displayName,
            baseCatchRate = com.example.domain.CaptureRateEngine.estimateCatchRate(roll.pokemonId),
            types = roll.types,
            hpPercent = 100,
            ball = ball,
            turnNumber = 1,
            isNightOrCave = isNightOrCave,
            isWaterEncounter = isWater,
            alreadyCaught = alreadyCaught,
            targetLevel = roll.level,
            playerLevel = playerLevel
        )
        val odds = com.example.domain.CaptureRateEngine.calculate(input)
        val throwRes = com.example.domain.CaptureRateEngine.simulateThrow(input)
        if (!throwRes.caught) {
            playSfx(com.example.domain.DsSfxType.BALL_BREAK_FREE)
            val shakeText = if (throwRes.shakes == 1) "1 shake" else "${throwRes.shakes} shakes"
            val msg = "${roll.displayName} broke free after $shakeText! (${String.format(java.util.Locale.US, "%.1f", odds.catchChancePct)}%)"
            _snackbarMessage.value = msg
            onResult(
                com.example.domain.WildCatchOutcome(
                    ball = ball,
                    speciesId = roll.pokemonId,
                    speciesName = roll.displayName,
                    level = roll.level,
                    isShiny = roll.isShiny,
                    oddsPct = odds.catchChancePct,
                    shakes = throwRes.shakes,
                    criticalCapture = throwRes.criticalCapture,
                    caught = false,
                    message = msg
                )
            )
            return
        }

        viewModelScope.launch {
            val dexStatus = if (roll.isShiny) {
                com.example.domain.LivingDexStatus.SHINY_CAUGHT
            } else {
                com.example.domain.LivingDexStatus.CAUGHT
            }
            repository.setDexStatus(roll.pokemonId, dexStatus)

            val preferredDest = com.example.domain.AtlasLeagueSyncEngine.chooseCatchDestination(activeTeam)
            var finalDest = com.example.domain.CatchDestination.PC_BOX
            var destTeamName: String? = null

            if (preferredDest == com.example.domain.CatchDestination.ACTIVE_TEAM && activeTeam != null) {
                val summary = allPokemonIndex.value.firstOrNull { it.id == roll.pokemonId }
                val baseStats = StatsBlock(75, 75, 75, 75, 75, 75)
                val ivs = StatsBlock(15, 15, 15, 15, 15, 15)
                val maxHp = MainlineMechanics.calculateStats(
                    base = baseStats,
                    ivs = ivs,
                    evs = StatsBlock.ZERO_EVS,
                    level = roll.level,
                    nature = Nature.HARDY,
                    pokemonId = roll.pokemonId
                ).hp
                val rowId = repository.insertRawMember(
                    TeamMemberModel(
                        id = 0L,
                        teamId = activeTeam.id,
                        pokemonId = roll.pokemonId,
                        apiName = summary?.apiName ?: roll.displayName.lowercase(),
                        speciesName = roll.displayName,
                        nickname = "",
                        level = roll.level,
                        nature = Nature.HARDY,
                        ability = "",
                        heldItem = "",
                        types = roll.types.ifEmpty { listOf(PokeType.NORMAL) },
                        baseStats = baseStats,
                        ivs = ivs,
                        evs = StatsBlock.ZERO_EVS,
                        moveApiNames = emptyList(),
                        currentHp = maxHp,
                        slotOrder = activeTeam.members.size,
                        isShiny = roll.isShiny
                    )
                )
                if (rowId != -1L) {
                    finalDest = com.example.domain.CatchDestination.ACTIVE_TEAM
                    destTeamName = activeTeam.name
                }
            }

            if (finalDest == com.example.domain.CatchDestination.PC_BOX) {
                repository.upsertPcBoxEntry(
                    com.example.domain.PcBoxEntry(
                        pokemonId = roll.pokemonId,
                        speciesName = roll.displayName,
                        level = roll.level,
                        isShiny = roll.isShiny,
                        ballName = ball.displayName,
                        caughtLocation = "$regionName · $biomeName"
                    )
                )
            }

            val destLabel = if (finalDest == com.example.domain.CatchDestination.ACTIVE_TEAM && destTeamName != null) {
                "Added to $destTeamName"
            } else {
                "Sent to Living Dex Box"
            }
            val critTag = if (throwRes.criticalCapture) "Critical catch! " else ""
            val msg = "${critTag}Caught ${roll.displayName} Lv.${roll.level} in ${ball.displayName}! $destLabel."
            playSfx(com.example.domain.DsSfxType.CAPTURE_CONFIRM)
            logChronicle(
                kind = com.example.domain.ChronicleEventKind.NUZLOCKE_CATCH,
                title = "Caught ${roll.displayName} Lv.${roll.level}",
                detail = "${ball.displayName} · $biomeName · $destLabel"
            )
            _snackbarMessage.value = msg
            onResult(
                com.example.domain.WildCatchOutcome(
                    ball = ball,
                    speciesId = roll.pokemonId,
                    speciesName = roll.displayName,
                    level = roll.level,
                    isShiny = roll.isShiny,
                    oddsPct = odds.catchChancePct,
                    shakes = throwRes.shakes,
                    criticalCapture = throwRes.criticalCapture,
                    caught = true,
                    destination = finalDest,
                    teamName = destTeamName,
                    message = msg
                )
            )
        }
    }

    fun updateRegionExploration(
        worldId: String,
        regionId: String,
        fogOfWar: ByteArray,
        partyX: Int,
        partyY: Int
    ) {
        viewModelScope.launch {
            repository.updateRegionExploration(worldId, regionId, fogOfWar, partyX, partyY)
        }
    }

    fun updateTtrpgWorldNotes(worldId: String, notes: String) {
        viewModelScope.launch {
            repository.updateTtrpgWorldNotes(worldId, notes)
        }
    }

    fun challengeLeaderInArena(
        leaderTitle: String,
        roster: List<com.example.domain.LeaderPokemonSlot>,
        gymBadge: com.example.domain.PendingGymBadge? = null,
        prizeDollars: Int = 0,
        isDungeonBoss: Boolean = false
    ) {
        if (roster.isEmpty()) return
        val regionId = activeRegionId.value.orEmpty()
        val regionName = ttrpgWorlds.value.flatMap { it.regions }.firstOrNull { it.id == regionId }?.name ?: "Region"
        matchOutcomeTracker.armGymBadge(gymBadge)
        matchOutcomeTracker.armEncounterContext(
            com.example.domain.PendingEncounterContext(
                regionId = regionId,
                regionName = regionName,
                routeLabel = leaderTitle,
                isGymChallenge = !isDungeonBoss,
                isDungeonBoss = isDungeonBoss,
                leaderTitle = leaderTitle,
                prizeDollars = prizeDollars
            )
        )
        _lastBattleOutcome.value = null
        _sessionResultRecorded.value = null
        viewModelScope.launch {
            _arenaLoadingNote.value = "Summoning $leaderTitle..."
            val built = mutableListOf<BattleUnit>()
            for (slot in roster.take(6)) {
                val detail = repository.getPokemonDetail(slot.pokemonId).getOrNull() ?: continue
                built.add(
                    buildBattleUnitFromDetail(
                        detail = detail,
                        level = slot.level.coerceIn(1, 100),
                        nature = Nature.HARDY,
                        ivs = StatsBlock(20, 20, 20, 20, 20, 20),
                        evs = StatsBlock(0, 0, 0, 0, 0, 0),
                        heldItem = HeldItem.NONE,
                        teraType = detail.types.firstOrNull(),
                        nickname = slot.displayName
                    )
                )
            }
            if (built.isNotEmpty()) {
                _arenaState.update { s ->
                    val sideB = s.sideB
                    val nextSideB = if (sideB.trainers.isNotEmpty()) {
                        val tr = sideB.trainers[0]
                        sideB.withUpdatedTrainer(0, tr.copy(label = leaderTitle, roster = built.take(tr.maxTeamSize), activeIndex = 0, activeIndex2 = null))
                    } else {
                        BattleSideState(id = BattleSideId.SIDE_B, trainerLabel = leaderTitle, roster = built, activeIndex = 0)
                    }
                    s.copy(sideB = nextSideB, isBattleActive = false)
                }
                _currentTab.value = MainTab.BATTLE
                _subScreen.value = SubScreen.None
                _snackbarMessage.value = "$leaderTitle team ready in Arena!"
            } else {
                _snackbarMessage.value = "Could not load Leader team offline. Sync Pokédex data first."
            }
            _arenaLoadingNote.value = null
        }
    }

    // ---- TTRPG Campaign Suite Actions ----
    fun addPcBoxEntry(entry: com.example.domain.PcBoxEntry) {
        viewModelScope.launch {
            repository.upsertPcBoxEntry(entry)
            _snackbarMessage.value = "${entry.displayTitle} stored in ${entry.boxName}"
        }
    }

    fun deletePcBoxEntry(id: Long) {
        viewModelScope.launch {
            repository.deletePcBoxEntry(id)
            _snackbarMessage.value = "Removed from PC Box"
        }
    }

    fun sendPcBoxEntryToTeam(entry: com.example.domain.PcBoxEntry, teamId: Long) {
        viewModelScope.launch {
            addPokemonByIdToTeam(teamId, entry.pokemonId)
            _snackbarMessage.value = "Copied ${entry.displayTitle} to active team"
        }
    }

    fun updateTrainerName(name: String) {
        viewModelScope.launch {
            repository.updateTrainerProfile { it.copy(name = name) }
        }
    }

    fun adjustPokeDollars(delta: Int) {
        if (delta > 0) {
            sessionWalletStore.earnDollars(delta)
        } else if (delta < 0 && !sessionWalletStore.state.value.gmInfiniteMoney) {
            val next = (sessionWalletStore.state.value.pokeDollars + delta).coerceAtLeast(0)
            sessionWalletStore.setDollars(next)
        }
        viewModelScope.launch {
            repository.updateTrainerProfile { cur ->
                val next = if (delta < 0 && sessionWalletStore.state.value.gmInfiniteMoney) {
                    cur.pokeDollars
                } else {
                    (cur.pokeDollars.toLong() + delta).coerceIn(0L, com.example.domain.SessionWalletSnapshot.MAX_DOLLARS.toLong()).toInt()
                }
                cur.copy(pokeDollars = next)
            }
        }
    }

    fun setGmInfiniteMoney(enabled: Boolean) {
        sessionWalletStore.setGmInfiniteMoney(enabled)
        playSfx(if (enabled) com.example.domain.DsSfxType.BADGE_CHIME_2 else com.example.domain.DsSfxType.UI_TICK)
        _snackbarMessage.value = if (enabled) "GM Infinite Money ENABLED (∞)" else "GM Infinite Money disabled"
    }

    fun grantPokeDollars(amount: Int, recipientLabel: String = "Party") {
        val safe = amount.coerceAtLeast(0)
        if (safe <= 0) return
        val added = sessionWalletStore.earnDollars(safe)
        viewModelScope.launch {
            repository.updateTrainerProfile { cur ->
                val next = (cur.pokeDollars.toLong() + safe).coerceIn(0L, com.example.domain.SessionWalletSnapshot.MAX_DOLLARS.toLong()).toInt()
                cur.copy(pokeDollars = next)
            }
        }
        playSfx(com.example.domain.DsSfxType.MART_COIN)
        logChronicle(
            com.example.domain.ChronicleEventKind.ROAD_EVENT,
            "GM granted $$safe",
            "Awarded to $recipientLabel"
        )
        _snackbarMessage.value = if (added > 0 || sessionWalletStore.state.value.gmInfiniteMoney) {
            "GM granted $$safe to $recipientLabel!"
        } else {
            "Wallet already at max ($${com.example.domain.SessionWalletSnapshot.MAX_DOLLARS})!"
        }
    }

    fun setPokeDollars(amount: Int) {
        val clamped = sessionWalletStore.setDollars(amount)
        viewModelScope.launch {
            repository.updateTrainerProfile { it.copy(pokeDollars = clamped) }
        }
        playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
        _snackbarMessage.value = "Wallet set to $$clamped"
    }

    fun toggleBadge(badgeId: String) {
        viewModelScope.launch {
            val cur = repository.getTrainerProfileSnapshot()
            val nextEarned = badgeId !in cur.earnedBadgeIds
            val existing = repository.setBadgeEarnedAtomic(badgeId, nextEarned)
            if (existing == null) {
                repository.updateTrainerProfile { p ->
                    val next = if (nextEarned) p.earnedBadgeIds + badgeId else p.earnedBadgeIds - badgeId
                    p.copy(earnedBadgeIds = next)
                }
            }
        }
    }

    fun adjustBagItem(itemId: String, delta: Int) {
        viewModelScope.launch {
            repository.updateTrainerProfile { cur ->
                val nextQty = ((cur.bagItems[itemId] ?: 0) + delta).coerceAtLeast(0)
                val nextBag = cur.bagItems.toMutableMap().apply {
                    if (nextQty > 0) put(itemId, nextQty) else remove(itemId)
                }
                cur.copy(bagItems = nextBag)
            }
        }
    }

    fun addExpeditionLog(entry: com.example.domain.ExpeditionLogEntry) {
        viewModelScope.launch {
            repository.addExpeditionLog(entry)
            _snackbarMessage.value = "Logged: ${entry.title}"
        }
    }

    fun deleteExpeditionLog(id: Long) {
        viewModelScope.launch {
            repository.deleteExpeditionLog(id)
        }
    }

    fun sendEncounterPackToArena(pokemonIds: List<Int>, wildLevel: Int, label: String = "Wild Encounter") {
        val ids = pokemonIds.distinct().take(4)
        if (ids.isEmpty()) return
        if (ids.size == 1) {
            sendEncounterToArena(ids.first(), wildLevel)
            return
        }
        viewModelScope.launch {
            _arenaLoadingNote.value = "Preparing $label..."
            val built = mutableListOf<BattleUnit>()
            for (pid in ids) {
                val detail = repository.getPokemonDetail(pid).getOrNull() ?: continue
                built.add(
                    buildBattleUnitFromDetail(
                        detail = detail,
                        level = wildLevel.coerceIn(1, 100),
                        nature = Nature.HARDY,
                        ivs = StatsBlock(12, 12, 12, 12, 12, 12),
                        evs = StatsBlock(0, 0, 0, 0, 0, 0),
                        heldItem = HeldItem.NONE,
                        teraType = detail.types.firstOrNull(),
                        nickname = detail.displayName
                    )
                )
            }
            if (built.isNotEmpty()) {
                matchOutcomeTracker.clearEncounterContext()
                matchOutcomeTracker.clearGymBadge()
                _lastBattleOutcome.value = null
                _sessionResultRecorded.value = null
                _arenaState.update { s ->
                    val nextSideB = BattleSideState(
                        id = BattleSideId.SIDE_B,
                        trainerLabel = label,
                        roster = built,
                        activeIndex = 0
                    )
                    s.copy(sideB = nextSideB, isBattleActive = false, winner = null)
                }
                _currentTab.value = MainTab.BATTLE
                _subScreen.value = SubScreen.None
                _snackbarMessage.value = "$label (${built.size}) ready in Arena!"
            } else {
                sendEncounterToArena(ids.first(), wildLevel)
            }
            _arenaLoadingNote.value = null
        }
    }

    fun openCaptureCalculator() {
        _currentTab.value = MainTab.TOOLS
        _toolsTab.value = ToolsTab.CAPTURE
        _subScreen.value = SubScreen.None
    }

    // --- DS Trainer Card, Badge Case, Living Dex & Dex Locator State ---
    private val matchOutcomeTracker = com.example.domain.MatchOutcomeTracker()
    private val migrationSightingTracker = com.example.domain.MigrationSightingTracker()
    private var habitatFocusSerial = 0L
    private val _pendingHabitatFocus = MutableStateFlow<com.example.domain.PendingHabitatFocus?>(null)
    val pendingHabitatFocus: StateFlow<com.example.domain.PendingHabitatFocus?> = _pendingHabitatFocus.asStateFlow()

    fun consumePendingHabitatFocus() {
        _pendingHabitatFocus.value = null
    }

    private val _activeWorldSeason = MutableStateFlow(com.example.domain.WorldSeason.SPRING)
    val activeWorldSeason: StateFlow<com.example.domain.WorldSeason> = _activeWorldSeason.asStateFlow()

    fun setWorldSeason(season: com.example.domain.WorldSeason) {
        _activeWorldSeason.value = season
    }

    val badgeCaseEntries: StateFlow<List<com.example.domain.CampaignBadgeSlot>> = combine(
        repository.badgeCaseEntries,
        trainerProfile
    ) { stored, profile ->
        if (stored.isNotEmpty()) {
            stored
        } else {
            com.example.domain.TrainerProfile.defaultBadges.map { (id, pair) ->
                com.example.domain.CampaignBadgeSlot(
                    id = id,
                    title = pair.first,
                    type = pair.second,
                    earned = id in profile.earnedBadgeIds,
                    polishLevel = profile.badgePolishLevels[id] ?: 0
                )
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val livingDexSummary: StateFlow<com.example.domain.LivingDexSummary> = combine(
        allPokemonIndex,
        userMetaMap,
        pcBoxEntries
    ) { pokemon, metaMap, box ->
        val statusMap = HashMap<Int, com.example.domain.LivingDexStatus>(metaMap.size * 2)
        metaMap.forEach { (id, m) ->
            statusMap[id] = com.example.domain.LivingDexStatus.fromRaw(m.dexStatus)
        }
        com.example.domain.LivingDexAggregator.summarize(pokemon, statusMap, box)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.domain.LivingDexSummary())

    val dexLocatorIndex: StateFlow<com.example.domain.DexLocatorIndex?> = combine(
        ttrpgWorlds,
        activeWorldId,
        allPokemonIndex,
        activeWorldSeason
    ) { worlds, wId, pokemon, season ->
        val world = worlds.firstOrNull { it.id == wId } ?: worlds.firstOrNull()
        if (world == null || pokemon.isEmpty()) {
            null
        } else {
            val atlas = runCatching { com.example.domain.PlanetAtlasEngine.getOrBuildPlanetaryAtlas(world, null) }.getOrNull()
            val placements = if (atlas != null) {
                world.regions.mapIndexed { idx, r ->
                    val pr = atlas.regions.getOrNull(idx % atlas.regions.size.coerceAtLeast(1))
                    com.example.domain.PlanetRegionPlacement(
                        regionId = r.id,
                        numericRegionId = pr?.regionId ?: (idx + 1).toShort(),
                        regionName = r.name,
                        coord = pr?.anchorCoord ?: com.example.domain.PlanetCoord((0.5f - r.atlasY) * 140f, (r.atlasX - 0.5f) * 300f),
                        spanLonDeg = 28f,
                        spanLatDeg = 20f,
                        tier = pr?.tier ?: com.example.domain.PlanetaryRegionTier.CONTINENT,
                        tintArgb = pr?.darkTintArgb ?: 0xFF3E78C8.toInt()
                    )
                }
            } else emptyList()
            com.example.domain.DexLocatorEngine.buildIndex(
                world = world,
                allPokemon = pokemon,
                season = season,
                placements = placements,
                planetaryLinks = atlas?.links.orEmpty()
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun saveTrainerProfile(profile: com.example.domain.TrainerProfile) {
        val clampedDollars = sessionWalletStore.setDollars(profile.pokeDollars)
        viewModelScope.launch {
            repository.saveTrainerProfile(profile.copy(pokeDollars = clampedDollars))
            _snackbarMessage.value = "Trainer Card saved"
        }
    }

    fun setLivingDexStatus(pokemonId: Int, status: com.example.domain.LivingDexStatus) {
        viewModelScope.launch {
            repository.setDexStatus(pokemonId, status)
        }
    }

    fun setLivingDexStatusBatch(ids: List<Int>, status: com.example.domain.LivingDexStatus) {
        viewModelScope.launch {
            repository.setDexStatusBatch(ids, status)
            _snackbarMessage.value = "Marked ${ids.size} entries as ${status.displayLabel}"
        }
    }

    fun setBadgeEarned(badgeId: String, earned: Boolean) {
        viewModelScope.launch {
            repository.setBadgeEarnedAtomic(badgeId, earned)
        }
    }

    fun updateBadgePolish(badgeId: String, level: Int) {
        viewModelScope.launch {
            repository.updateBadgePolishAtomic(badgeId, level)
        }
    }

    fun recordBattleOutcome(won: Boolean, kos: Int = 0) {
        viewModelScope.launch {
            repository.updateTrainerProfile { p ->
                p.copy(
                    battleWins = p.battleWins + if (won) 1 else 0,
                    battleLosses = p.battleLosses + if (!won) 1 else 0,
                    totalKos = p.totalKos + kos.coerceAtLeast(0)
                )
            }
        }
    }

    private fun unlockGymBadge(badge: com.example.domain.PendingGymBadge) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val slot = com.example.domain.CampaignBadgeSlot(
                id = badge.badgeId,
                title = badge.title,
                type = badge.type,
                leaderName = badge.leaderName,
                regionName = badge.regionName,
                earned = true,
                earnedAt = now,
                polishLevel = 0
            )
            repository.upsertBadgeEntry(slot)
            repository.updateTrainerProfile { profile ->
                if (badge.badgeId !in profile.earnedBadgeIds) {
                    profile.copy(earnedBadgeIds = profile.earnedBadgeIds + badge.badgeId)
                } else profile
            }
            // Auto-sync matched Tools League node, Nuzlocke level cap, and Atlas pin marker
            val nodes = gymLeagueNodes.value.ifEmpty { repository.gymLeagueNodes.first() }
            val matchedNode = nodes.firstOrNull {
                it.title.equals(badge.title, ignoreCase = true) ||
                    it.leaderName.equals(badge.leaderName, ignoreCase = true) ||
                    (!it.cleared && it.specialtyType == badge.type)
            }
            if (matchedNode != null) {
                val clearedNode = matchedNode.copy(cleared = true, wins = matchedNode.wins + 1, clearedAt = now)
                repository.saveGymLeagueNode(clearedNode)
                val updatedNodes = nodes.map { if (it.id == matchedNode.id) clearedNode else it }
                val nextCap = com.example.domain.GymLeagueEngine.nextLevelCap(updatedNodes)
                repository.getActiveNuzlockeRunSnapshot()?.let { run ->
                    if (run.hardcoreLevelCap && run.levelCap != nextCap) {
                        repository.saveNuzlockeRun(run.copy(levelCap = nextCap))
                    }
                }
                syncAtlasPinFromLeagueNode(clearedNode, true)
            }
            playSfx(com.example.domain.DsSfxType.BADGE_CHIME_2)
            _snackbarMessage.value = "BADGE EARNED: ${badge.title}"
        }
    }

    fun markMigrationSeen(arcId: String) {
        if (!migrationSightingTracker.markSeen(arcId)) return
        viewModelScope.launch {
            repository.updateTrainerProfile { p ->
                p.copy(migrationsSeen = p.migrationsSeen + 1)
            }
        }
    }

    fun jumpToAtlasHabitat(
        regionId: String,
        tileX: Int,
        tileY: Int,
        method: com.example.domain.EncounterMethod,
        window: com.example.domain.DayWindow
    ) {
        _activeRegionId.value = regionId
        _currentTab.value = MainTab.ATLAS
        _subScreen.value = SubScreen.None
        _pendingHabitatFocus.value = com.example.domain.PendingHabitatFocus(
            regionId = regionId,
            tileX = tileX,
            tileY = tileY,
            method = method,
            window = window,
            serial = ++habitatFocusSerial
        )
        val regionName = ttrpgWorlds.value
            .flatMap { it.regions }
            .firstOrNull { it.id == regionId }?.name ?: "Region"
        _snackbarMessage.value = "$regionName ($tileX,$tileY) · ${method.shortLabel} ${window.label}"
    }

    // --- DS Chiptune SFX Gate ---
    fun playSfx(sfx: com.example.domain.DsSfxType, enabled: Boolean = trainerProfile.value.badgeChimeEnabled) {
        com.example.ui.components.DsChiptunePlayer.playAsync(sfx, enabled)
    }

    // --- Room v12: TTRPG Dice, Persistent Initiative Ladder & GM Encounter Cards ---
    val gmEncounterCards: StateFlow<List<com.example.domain.GmEncounterCard>> = repository.gmEncounterCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val initiativeUnits: StateFlow<List<com.example.domain.InitiativeUnit>> = repository.initiativeUnits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _initiativeTrickRoom = MutableStateFlow(false)
    val initiativeTrickRoom: StateFlow<Boolean> = _initiativeTrickRoom.asStateFlow()

    private val _initiativeRound = MutableStateFlow(1)
    val initiativeRound: StateFlow<Int> = _initiativeRound.asStateFlow()

    private val _diceHistory = MutableStateFlow<List<com.example.domain.DiceRollResult>>(emptyList())
    val diceHistory: StateFlow<List<com.example.domain.DiceRollResult>> = _diceHistory.asStateFlow()

    private val _diagnosticsDbCounts = MutableStateFlow(com.example.data.DiagnosticsDbCounts())
    val diagnosticsDbCounts: StateFlow<com.example.data.DiagnosticsDbCounts> = _diagnosticsDbCounts.asStateFlow()

    fun refreshDiagnosticsDbCounts() {
        viewModelScope.launch {
            _diagnosticsDbCounts.value = repository.loadDiagnosticsDbCounts()
        }
    }

    fun rollDice(request: com.example.domain.DiceRollRequest) {
        val result = com.example.domain.DiceEngine.roll(request)
        _diceHistory.update { listOf(result) + it.take(29) }
        playSfx(com.example.domain.DsSfxType.DICE_CLATTER)
    }

    fun clearDiceHistory() {
        _diceHistory.value = emptyList()
    }

    fun saveGmEncounterCard(card: com.example.domain.GmEncounterCard) {
        viewModelScope.launch {
            repository.saveGmEncounterCard(card)
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Saved GM Card: ${card.title}"
        }
    }

    fun deleteGmEncounterCard(id: String) {
        viewModelScope.launch {
            repository.deleteGmEncounterCard(id)
            playSfx(com.example.domain.DsSfxType.UI_BACK)
        }
    }

    fun launchGmEncounterInArena(card: com.example.domain.GmEncounterCard) {
        if (card.slots.isEmpty()) {
            _snackbarMessage.value = "Add at least 1 unit to this card first"
            return
        }
        val ids = card.slots.map { it.pokemonId }
        val avgLevel = card.slots.map { it.level }.average().toInt().coerceIn(1, 100)
        playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
        sendEncounterPackToArena(ids, avgLevel, "${card.category.code}: ${card.title}")
    }

    fun toggleInitiativeTrickRoom() {
        _initiativeTrickRoom.update { !it }
        playSfx(com.example.domain.DsSfxType.UI_TICK)
    }

    fun addInitiativeUnitByDex(pokemonId: Int) {
        viewModelScope.launch {
            val detail = repository.getPokemonDetail(pokemonId).getOrNull()
            val summary = allPokemonIndex.value.firstOrNull { it.id == pokemonId }
            val name = detail?.displayName ?: summary?.displayName ?: "#$pokemonId"
            val baseStats = detail?.baseStats ?: StatsBlock(60, 60, 60, 60, 60, summary?.bst?.div(6) ?: 80)
            val calc = MainlineMechanics.calculateStats(baseStats, StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, 50, Nature.HARDY, pokemonId)
            val existingCount = initiativeUnits.value.size
            repository.upsertInitiativeUnit(
                com.example.domain.InitiativeUnit(
                    id = 0L,
                    name = name,
                    pokemonId = pokemonId,
                    level = 50,
                    baseSpeed = baseStats.spe,
                    rawSpeed = calc.spe,
                    currentHp = calc.hp,
                    maxHp = calc.hp,
                    sortOrder = existingCount,
                    isActiveTurn = existingCount == 0
                )
            )
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
        }
    }

    fun loadTeamIntoInitiative(team: TeamWithMembers) {
        viewModelScope.launch {
            var order = initiativeUnits.value.size
            team.members.forEachIndexed { idx, m ->
                val calc = m.calculatedStats
                repository.upsertInitiativeUnit(
                    com.example.domain.InitiativeUnit(
                        id = 0L,
                        name = m.displayLabel,
                        pokemonId = m.pokemonId,
                        level = m.level,
                        baseSpeed = m.baseStats.spe,
                        rawSpeed = calc.spe,
                        currentHp = calc.hp,
                        maxHp = calc.hp,
                        hasChoiceScarf = m.heldItemEnum == HeldItem.CHOICE_SCARF,
                        sortOrder = order++,
                        isActiveTurn = order == 1 && idx == 0
                    )
                )
            }
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Loaded ${team.members.size} units into Initiative"
        }
    }

    fun updateInitiativeUnit(unit: com.example.domain.InitiativeUnit) {
        viewModelScope.launch {
            repository.upsertInitiativeUnit(unit)
        }
    }

    fun removeInitiativeUnit(id: Long) {
        viewModelScope.launch {
            repository.deleteInitiativeUnit(id)
        }
    }

    fun clearInitiativeUnits() {
        viewModelScope.launch {
            repository.clearInitiativeUnits()
            _initiativeRound.value = 1
        }
    }

    fun stepInitiativeTurn(forward: Boolean) {
        val ordered = com.example.domain.InitiativeOrder.sort(initiativeUnits.value, _initiativeTrickRoom.value)
        if (ordered.isEmpty()) return
        val curIdx = ordered.indexOfFirst { it.isActiveTurn }
        val nextId = com.example.domain.InitiativeOrder.stepTurn(ordered, forward) ?: return
        if (forward && curIdx == ordered.lastIndex) {
            _initiativeRound.update { it + 1 }
        } else if (!forward && curIdx == 0 && _initiativeRound.value > 1) {
            _initiativeRound.update { it - 1 }
        }
        viewModelScope.launch {
            repository.setActiveInitiativeTurn(nextId)
            playSfx(com.example.domain.DsSfxType.UI_TICK)
        }
    }

    // --- Room v13: Nuzlocke Runs, Shiny Hunts, Gym League Bracket & Multi-Calc Optimizer ---
    val nuzlockeRuns: StateFlow<List<com.example.domain.NuzlockeRunModel>> = repository.nuzlockeRuns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nuzlockeEncounters: StateFlow<List<com.example.domain.NuzlockeEncounterModel>> = repository.nuzlockeEncounters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shinyHunts: StateFlow<List<com.example.domain.ShinyHuntModel>> = repository.shinyHunts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gymLeagueNodes: StateFlow<List<com.example.domain.GymLeagueNodeModel>> = repository.gymLeagueNodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveNuzlockeRun(run: com.example.domain.NuzlockeRunModel) {
        viewModelScope.launch {
            repository.saveNuzlockeRun(run)
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Run saved: ${run.name}"
        }
    }

    fun deleteNuzlockeRun(runId: String) {
        viewModelScope.launch {
            repository.deleteNuzlockeRun(runId)
        }
    }

    fun saveNuzlockeEncounter(entry: com.example.domain.NuzlockeEncounterModel) {
        viewModelScope.launch {
            repository.saveNuzlockeEncounter(entry)
            playSfx(com.example.domain.DsSfxType.UI_TICK)
        }
    }

    fun deleteNuzlockeEncounter(id: Long) {
        viewModelScope.launch {
            repository.deleteNuzlockeEncounter(id)
        }
    }

    fun startShinyHunt(
        pokemon: PokemonSummary,
        method: com.example.domain.ShinyHuntMethod,
        charmActive: Boolean
    ) {
        viewModelScope.launch {
            repository.saveShinyHunt(
                com.example.domain.ShinyHuntModel(
                    id = 0L,
                    pokemonId = pokemon.id,
                    speciesName = pokemon.displayName,
                    method = method,
                    currentCount = 0,
                    charmActive = charmActive,
                    status = com.example.domain.ShinyHuntStatus.ACTIVE,
                    startedAt = System.currentTimeMillis()
                )
            )
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Tracking ${pokemon.displayName} (${method.label})"
        }
    }

    fun adjustShinyHuntCount(hunt: com.example.domain.ShinyHuntModel, newCount: Int) {
        viewModelScope.launch {
            repository.updateShinyHuntCount(hunt.id, newCount.coerceAtLeast(0))
        }
    }

    fun markShinyHuntCaught(hunt: com.example.domain.ShinyHuntModel) {
        viewModelScope.launch {
            repository.saveShinyHunt(
                hunt.copy(
                    status = com.example.domain.ShinyHuntStatus.CAUGHT,
                    caughtAt = System.currentTimeMillis()
                )
            )
            playSfx(com.example.domain.DsSfxType.BADGE_CHIME_2)
            _snackbarMessage.value = "Shiny ${hunt.speciesName} caught in ${hunt.currentCount} checks!"
        }
    }

    fun deleteShinyHunt(id: Long) {
        viewModelScope.launch {
            repository.deleteShinyHunt(id)
        }
    }

    fun toggleLeagueNodeCleared(node: com.example.domain.GymLeagueNodeModel) {
        viewModelScope.launch {
            val nextCleared = !node.cleared
            repository.saveGymLeagueNode(
                node.copy(
                    cleared = nextCleared,
                    wins = if (nextCleared) node.wins + 1 else node.wins,
                    clearedAt = if (nextCleared) System.currentTimeMillis() else 0L
                )
            )
            // Keep Nuzlocke active run level cap synced to next uncleared League stage
            val updatedNodes = repository.gymLeagueNodes.first().map { if (it.id == node.id) it.copy(cleared = nextCleared) else it }
            val nextCap = com.example.domain.GymLeagueEngine.nextLevelCap(updatedNodes)
            repository.getActiveNuzlockeRunSnapshot()?.let { run ->
                if (run.hardcoreLevelCap && run.levelCap != nextCap) {
                    repository.saveNuzlockeRun(run.copy(levelCap = nextCap))
                }
            }
            if (nextCleared && node.orderIndex < 8) {
                val badgeSlot = repository.badgeCaseEntries.first().getOrNull(node.orderIndex)
                if (badgeSlot != null && !badgeSlot.earned) {
                    setBadgeEarned(badgeSlot.id, true)
                }
            }
            syncAtlasPinFromLeagueNode(node, nextCleared)
            playSfx(if (nextCleared) com.example.domain.DsSfxType.BADGE_CHIME_2 else com.example.domain.DsSfxType.UI_TICK)
        }
    }

    fun challengeLeagueNode(node: com.example.domain.GymLeagueNodeModel) {
        val teamCard = com.example.domain.GmEncounterCard(
            id = "league_${node.id}",
            title = "${node.leaderName} · ${node.title}",
            category = com.example.domain.GmEncounterCategory.BOSS,
            regionName = node.regionKey,
            biomeTag = "Stadium",
            weatherTag = "Clear",
            targetLevel = node.levelCap,
            crScore = node.levelCap / 5,
            notes = "League Stage #${node.orderIndex + 1} (Level Cap ${node.levelCap})",
            lootText = node.title,
            slots = node.slots,
            updatedAt = System.currentTimeMillis()
        )
        launchGmEncounterInArena(teamCard)
    }

    fun applyOptimizedEvsToMember(member: TeamMemberModel, nextEvs: StatsBlock) {
        viewModelScope.launch {
            repository.updateTeamMember(member.copy(evs = nextEvs))
            playSfx(com.example.domain.DsSfxType.UI_CONFIRM)
            _snackbarMessage.value = "Updated bulk EVs for ${member.displayLabel}"
        }
    }

    // --- Room v14: Atlas Overhaul (World Chronicle, Factions, Dungeon Progress, GM Painter) ---
    val worldChronicle: StateFlow<List<com.example.domain.WorldChronicleEntry>> = repository.worldChronicle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val factions: StateFlow<List<com.example.domain.FactionStateModel>> = repository.factions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDungeonProgress: StateFlow<List<com.example.domain.DungeonProgressModel>> = repository.allDungeonProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val regionPainterOverrides: StateFlow<List<com.example.domain.RegionPainterOverrideModel>> =
        repository.regionPainterOverrides
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var activeAtlasWorldDay: Int = 1

    fun setActiveAtlasWorldDay(day: Int) {
        activeAtlasWorldDay = day.coerceAtLeast(1)
    }

    fun logChronicle(
        kind: com.example.domain.ChronicleEventKind,
        title: String,
        detail: String = "",
        worldId: String = activeWorldId.value ?: ttrpgWorlds.value.firstOrNull()?.id ?: "default",
        regionId: String = activeRegionId.value.orEmpty(),
        worldDay: Int = activeAtlasWorldDay,
        tileX: Int = -1,
        tileY: Int = -1
    ) {
        viewModelScope.launch {
            repository.logChronicleEntry(
                com.example.domain.WorldChronicleEntry(
                    worldId = worldId,
                    regionId = regionId,
                    worldDay = worldDay,
                    kind = kind,
                    title = title,
                    detail = detail,
                    tileX = tileX,
                    tileY = tileY
                )
            )
        }
    }

    fun deleteChronicleEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteChronicleEntry(id)
        }
    }

    fun saveFactionsForWorld(list: List<com.example.domain.FactionStateModel>) {
        viewModelScope.launch {
            repository.saveFactions(list)
        }
    }

    fun updateFaction(faction: com.example.domain.FactionStateModel) {
        viewModelScope.launch {
            repository.saveFaction(faction)
            playSfx(com.example.domain.DsSfxType.UI_TICK)
        }
    }

    fun rerollWorldNames(worldId: String) {
        val current = ttrpgWorlds.value.firstOrNull { it.id == worldId } ?: return
        viewModelScope.launch {
            val renamed = com.example.domain.WorldNameReroller.rerollWorld(current)
            repository.applyRerolledWorldNames(renamed)
            val worldFactions = factions.value.filter { it.worldId == worldId }
            if (worldFactions.isNotEmpty()) {
                val refreshed = com.example.domain.WorldNameReroller.rerollFactionNames(
                    worldFactions,
                    renamed.seed,
                    renamed.regions
                )
                repository.saveFactions(refreshed)
            }
            playSfx(com.example.domain.DsSfxType.UI_TICK)
            showToastMessage("Refreshed world and group names!")
        }
    }

    fun rebuildWorldEcology(worldId: String) {
        val current = ttrpgWorlds.value.firstOrNull { it.id == worldId } ?: return
        viewModelScope.launch {
            val (result, removedIds) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val rebuilt = com.example.domain.LegendaryPantheonEngine.rebuildWorldEcologyAndSets(
                    world = current,
                    allPokemon = allPokemonIndex.value
                )
                val newIds = rebuilt.world.pins.mapTo(HashSet(rebuilt.world.pins.size)) { it.id }
                val removed = current.pins.mapNotNull { if (it.id !in newIds) it.id else null }
                current.regions.forEach { region ->
                    com.example.domain.HabitatZoneEngine.invalidateRegion(region.id)
                }
                com.example.domain.WorldSimulationEngine.clearRoamerCache()
                rebuilt to removed
            }
            repository.applyRebuiltWorldEcology(result.world, removedIds)
            playSfx(
                if (result.masterSealsCreated > 0) com.example.domain.DsSfxType.SEAL_UNLOCK
                else com.example.domain.DsSfxType.UI_TICK
            )
            showToastMessage(
                "Rebuilt ${result.setsPlaced} sets (${result.pinsPlaced} pins, ${result.masterSealsCreated} sealed masters)!"
            )
        }
    }

    fun resetGroupNamesForWorld(worldId: String) {
        val current = ttrpgWorlds.value.firstOrNull { it.id == worldId } ?: return
        val worldFactions = factions.value.filter { it.worldId == worldId }
        if (worldFactions.isEmpty()) return
        viewModelScope.launch {
            val refreshed = com.example.domain.WorldNameReroller.rerollFactionNames(
                worldFactions,
                current.seed,
                current.regions
            )
            repository.saveFactions(refreshed)
            playSfx(com.example.domain.DsSfxType.UI_TICK)
            showToastMessage("Reset group names!")
        }
    }

    fun saveDungeonProgress(progress: com.example.domain.DungeonProgressModel) {
        val prev = allDungeonProgress.value.firstOrNull { it.id == progress.id }
        viewModelScope.launch {
            repository.saveDungeonProgress(progress)
            val unlockedDoor = prev != null &&
                progress.unlockedDoorsCsv.length > prev.unlockedDoorsCsv.length
            val beatBoss = progress.bossDefeated && prev?.bossDefeated != true
            if (beatBoss || unlockedDoor) {
                playSfx(com.example.domain.DsSfxType.SEAL_UNLOCK)
            }
        }
    }

    fun saveRegionPainterOverride(override: com.example.domain.RegionPainterOverrideModel) {
        viewModelScope.launch {
            repository.saveRegionPainterOverride(override)
            com.example.domain.HabitatZoneEngine.invalidateRegion(override.regionId)
            com.example.domain.WorldSimulationEngine.clearRoamerCache()
        }
    }

    fun resetRegionPainterOverride(regionId: String) {
        viewModelScope.launch {
            repository.deleteRegionPainterOverride(regionId)
            com.example.domain.HabitatZoneEngine.invalidateRegion(regionId)
            com.example.domain.WorldSimulationEngine.clearRoamerCache()
            playSfx(com.example.domain.DsSfxType.UI_BACK)
            _snackbarMessage.value = "Cleared map painter edits"
        }
    }
}



