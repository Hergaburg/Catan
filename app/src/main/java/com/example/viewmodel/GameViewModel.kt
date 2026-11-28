package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynthesizer
import com.example.data.LocalSaveStore
import com.example.domain.AiStrategyEngine
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionAiEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.RivalPersonaAiEngine
import com.example.model.AI_NAME_POOL
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.AiTableTradeBroadcast
import com.example.model.AncientGlyph
import com.example.model.AwardClaimAnim
import com.example.model.AwardType
import com.example.model.BUILD_COST_ACTIVATE_KNIGHT
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_CITY_MEDICINE
import com.example.model.BUILD_COST_CITY_WALL
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.BoardMode
import com.example.model.BoardPieceAnim
import com.example.model.BoardPieceAnimKind
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CardDeltaPop
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.DiceOverlayState
import com.example.model.DiceRollRecord
import com.example.model.DiscardFanAnim
import com.example.model.EdgeTerrain
import com.example.model.EventDieFace
import com.example.model.ExpansionMode
import com.example.model.FlyingResourceCardAnim
import com.example.model.FlyingStealCardAnim
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HudVpDeltaPop
import com.example.model.KnightPiece
import com.example.model.LogEntry
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.RivalTradeStatus
import com.example.model.RobberFlightAnim
import com.example.model.RobberLandingShockwave
import com.example.model.RolledHexHighlight
import com.example.model.SaveSlotSummary
import com.example.model.SeafarersScenario
import com.example.model.ShipPiece
import com.example.model.TableTradeRoundResult
import com.example.model.TerrainType
import com.example.model.UiMode
import com.example.ui.haptics.HapticPulseEvent
import com.example.ui.haptics.TactilePulse
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.random.Random

data class AppUiState(
    val isInGame: Boolean = false,
    // Setup configurations
    val playerCount: Int = 4,
    val aiSpeed: AiSpeed = AiSpeed.NORMAL,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val activeAiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val vpTarget: Int = 10,
    val expansionMode: ExpansionMode = ExpansionMode.BASE,
    val seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
    val randomizerConfig: BoardRandomizerConfig = BoardMode.BALANCED.toConfig(),
    val soundEnabled: Boolean = true,
    val previewBoard: GameBoard = BoardGenerator.generateBoard(BoardMode.BALANCED.toConfig()),
    // Active game state
    val board: GameBoard = previewBoard,
    val players: List<PlayerState> = emptyList(),
    val phase: GamePhase = GamePhase.SETUP,
    val turnOrder: List<Int> = emptyList(),
    val setupOrder: List<Int> = emptyList(),
    val setupIdx: Int = 0,
    val setupLastSettlement: Int? = null,
    val currentPlayer: Int = 0,
    val turnNumber: Int = 1,
    val hasRolled: Boolean = false,
    val devPlayedThisTurn: Boolean = false,
    val freeRoadsLeft: Int = 0,
    val uiMode: UiMode = UiMode.SETUP_SETTLEMENT,
    val roads: Map<Int, Int> = emptyMap(),
    val buildings: Map<Int, Building> = emptyMap(),
    val robberHex: Int = 0,
    val robberInFlight: Boolean = false,
    val devDeck: List<DevCardType> = emptyList(),
    val longestRoadOwner: Int? = null,
    val largestArmyOwner: Int? = null,
    val lastRoll: Pair<Int, Int>? = null,
    val busy: Boolean = false,
    val log: List<LogEntry> = emptyList(),
    val eventTicker: String = "Welcome to Settlers of Catan!",
    val eventTickerGlyph: AncientGlyph? = AncientGlyph.TEMPLE,
    // Modal & Animation states
    val activeModal: ActiveModal? = null,
    val tradeFeedbackMsg: String = "",
    val diceOverlay: DiceOverlayState? = null,
    val rolledHighlight: RolledHexHighlight? = null,
    val robberFlight: RobberFlightAnim? = null,
    val robberShockwave: RobberLandingShockwave? = null,
    val pirateInFlight: Boolean = false,
    val pirateFlight: RobberFlightAnim? = null,
    val pieceAnims: List<BoardPieceAnim> = emptyList(),
    val discardFanAnim: DiscardFanAnim? = null,
    val boardShakeTrigger: Int = 0,
    val handRobbedShakeTrigger: Int = 0,
    val robberVignetteActive: Boolean = false,
    val robberBannerText: String? = null,
    val flyingResourceCards: List<FlyingResourceCardAnim> = emptyList(),
    val flyingStealCard: FlyingStealCardAnim? = null,
    val cardDeltaPops: List<CardDeltaPop> = emptyList(),
    val hudPulsePlayerId: Int? = null,
    val awardClaimAnim: AwardClaimAnim? = null,
    val highlightedRoadEdges: Set<Int> = emptySet(),
    val highlightedArmyOwner: Int? = null,
    val hudVpDeltaPops: List<HudVpDeltaPop> = emptyList(),
    val canUndo: Boolean = false,
    val lastUndoLabel: String? = null,
    val recentRolls: List<DiceRollRecord> = emptyList(),
    val rollCounts: Map<Int, Int> = emptyMap(),
    val hapticEvent: HapticPulseEvent? = null,
    // Open-table AI trade negotiation state
    val rivalTradeStatus: RivalTradeStatus = RivalTradeStatus.Idle,
    // Local on-device save slots & status
    val savedSlots: List<SaveSlotSummary> = emptyList(),
    val saveStatusMessage: String = "",
    // Seafarers runtime state
    val ships: Map<Int, ShipPiece> = emptyMap(),
    val pirateHex: Int? = null,
    val shipMovedThisTurn: Boolean = false,
    val selectedMoveShipEdge: Int? = null,
    // Cities & Knights runtime state
    val barbarianPosition: Int = 0,
    val lastEventDie: EventDieFace? = null,
    val lastRedDie: Int? = null,
    val knights: Map<Int, KnightPiece> = emptyMap(),
    val cityWalls: Set<Int> = emptySet(),
    val metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
    val merchant: MerchantPiece? = null,
    val progressDecks: Map<ProgressCardDeck, List<ProgressCardType>> = emptyMap(),
    val selectedKnightVertex: Int? = null,
    val craneDiscountActive: Boolean = false,
    val medicineDiscountActive: Boolean = false,
    val smithUpgradesLeft: Int = 0,
    val alchemistOverride: Pair<Int, Int>? = null,
    val inventorFirstHexId: Int? = null,
    val bishopMoveActive: Boolean = false,
    val engineerFreeWallActive: Boolean = false
)

class GameViewModel : ViewModel() {

    private data class UndoSnapshot(
        val actionLabel: String,
        val players: List<PlayerState>,
        val roads: Map<Int, Int>,
        val buildings: Map<Int, Building>,
        val longestRoadOwner: Int?,
        val largestArmyOwner: Int?,
        val setupLastSettlement: Int?,
        val freeRoadsLeft: Int,
        val restoreUiMode: UiMode,
        val refundedResources: Map<ResourceType, Int> = emptyMap(),
        val revokedResources: Map<ResourceType, Int> = emptyMap()
    )

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var saveStore: LocalSaveStore? = null
    private var attachedSaveDirPath: String? = null
    private var discardDeferred: CompletableDeferred<Unit>? = null
    private var stealDeferred: CompletableDeferred<Int>? = null
    private var aiTableTradeDeferred: CompletableDeferred<HumanTableTradeDecision>? = null
    private var goldPickDeferred: CompletableDeferred<Unit>? = null
    private var pillageDeferred: CompletableDeferred<Int>? = null
    private var activeTurnJob: Job? = null
    private val undoStack = ArrayDeque<UndoSnapshot>()
    private var animIdCounter = 1L

    private sealed class HumanTableTradeDecision {
        data object AcceptExact : HumanTableTradeDecision()
        data object PassToTable : HumanTableTradeDecision()
    }

    // =========================================================================
    // LOCAL SAVE & AUTO-SAVE MANAGEMENT
    // =========================================================================
    fun attachSaveStore(saveDir: File) {
        val path = saveDir.absolutePath
        if (attachedSaveDirPath == path && saveStore != null) return
        attachedSaveDirPath = path
        saveStore = LocalSaveStore(saveDir)
        refreshSavedSlots()
    }

    fun refreshSavedSlots() {
        val store = saveStore ?: return
        val slots = store.listSummaries()
        _state.update { it.copy(savedSlots = slots) }
    }

    fun autoSaveNow(): Boolean {
        val store = saveStore ?: return false
        val s = _state.value
        if (!s.isInGame || s.phase == GamePhase.GAMEOVER || s.players.isEmpty()) return false
        val saved = store.save(
            slotId = LocalSaveStore.SLOT_AUTOSAVE,
            label = "Auto-Save",
            isAutoSave = true,
            state = s
        ) != null
        if (saved) {
            _state.update { it.copy(savedSlots = store.listSummaries()) }
        }
        return saved
    }

    fun saveGameToSlot(slotId: String, customLabel: String? = null): Boolean {
        val store = saveStore ?: return false
        val s = _state.value
        if (!s.isInGame || s.players.isEmpty()) return false
        val defaultLabel = LocalSaveStore.MANUAL_SLOTS.firstOrNull { it.first == slotId }?.second ?: "Saved Match"
        val label = customLabel?.takeIf { it.isNotBlank() } ?: defaultLabel
        val summary = store.save(
            slotId = slotId,
            label = label,
            isAutoSave = false,
            state = s
        ) ?: return false

        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val turnDesc = if (s.phase == GamePhase.SETUP) "Setup" else "Turn ${s.turnNumber}"
        _state.update {
            it.copy(
                savedSlots = store.listSummaries(),
                saveStatusMessage = "Saved to ${summary.label} ($turnDesc)."
            )
        }
        addLog("Game saved locally to ${summary.label} ($turnDesc).", AncientGlyph.SCROLL)
        return true
    }

    fun resumeAutoSave(): Boolean = loadSavedGame(LocalSaveStore.SLOT_AUTOSAVE)

    fun loadSavedGame(slotId: String): Boolean {
        val store = saveStore ?: return false
        val payload = store.load(slotId) ?: return false

        SoundSynthesizer.soundEnabled = payload.soundEnabled
        SoundSynthesizer.sfxStartMatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)

        activeTurnJob?.cancel()
        activeTurnJob = null
        discardDeferred?.cancel()
        discardDeferred = null
        stealDeferred?.cancel()
        stealDeferred = null
        aiTableTradeDeferred?.cancel()
        aiTableTradeDeferred = null
        goldPickDeferred?.cancel()
        goldPickDeferred = null
        pillageDeferred?.cancel()
        pillageDeferred = null
        undoStack.clear()

        val restoredUiMode = when {
            payload.phase == GamePhase.GAMEOVER -> UiMode.IDLE
            payload.phase == GamePhase.SETUP -> {
                if (payload.currentPlayer == 0) {
                    if (payload.setupLastSettlement != null) UiMode.SETUP_ROAD else UiMode.SETUP_SETTLEMENT
                } else {
                    UiMode.IDLE
                }
            }
            payload.currentPlayer != 0 -> UiMode.IDLE
            payload.freeRoadsLeft > 0 -> UiMode.FREE_ROAD
            payload.uiMode == UiMode.MOVE_ROBBER -> UiMode.MOVE_ROBBER
            payload.uiMode == UiMode.MOVE_ROBBER_OR_PIRATE -> UiMode.MOVE_ROBBER_OR_PIRATE
            else -> UiMode.IDLE
        }

        val resumedLog = LogEntry(
            turn = if (payload.phase == GamePhase.SETUP) "Setup" else "T${payload.turnNumber}",
            msg = "Resumed ${payload.summary.label}.",
            glyph = AncientGlyph.SCROLL
        )

        _state.update {
            it.copy(
                isInGame = true,
                playerCount = payload.playerCount,
                aiSpeed = payload.aiSpeed,
                aiDifficulty = payload.aiDifficulty,
                activeAiDifficulty = payload.activeAiDifficulty,
                vpTarget = payload.vpTarget,
                expansionMode = payload.expansionMode,
                seafarersScenario = payload.seafarersScenario,
                soundEnabled = payload.soundEnabled,
                randomizerConfig = payload.randomizerConfig,
                previewBoard = payload.board,
                board = payload.board,
                players = payload.players,
                phase = payload.phase,
                turnOrder = payload.turnOrder,
                setupOrder = payload.setupOrder,
                setupIdx = payload.setupIdx,
                setupLastSettlement = payload.setupLastSettlement,
                currentPlayer = payload.currentPlayer,
                turnNumber = payload.turnNumber,
                hasRolled = payload.hasRolled,
                devPlayedThisTurn = payload.devPlayedThisTurn,
                freeRoadsLeft = payload.freeRoadsLeft,
                uiMode = restoredUiMode,
                roads = payload.roads,
                buildings = payload.buildings,
                robberHex = payload.robberHex,
                robberInFlight = false,
                devDeck = payload.devDeck,
                longestRoadOwner = payload.longestRoadOwner,
                largestArmyOwner = payload.largestArmyOwner,
                lastRoll = payload.lastRoll,
                busy = false,
                log = (listOf(resumedLog) + payload.log).take(80),
                eventTicker = resumedLog.msg,
                eventTickerGlyph = resumedLog.glyph,
                activeModal = payload.pendingModal,
                tradeFeedbackMsg = "",
                saveStatusMessage = "",
                diceOverlay = null,
                rolledHighlight = null,
                robberFlight = null,
                robberShockwave = null,
                flyingResourceCards = emptyList(),
                flyingStealCard = null,
                cardDeltaPops = emptyList(),
                awardClaimAnim = null,
                highlightedRoadEdges = emptySet(),
                highlightedArmyOwner = null,
                hudVpDeltaPops = emptyList(),
                canUndo = false,
                lastUndoLabel = null,
                recentRolls = payload.recentRolls,
                rollCounts = payload.rollCounts,
                rivalTradeStatus = RivalTradeStatus.Idle,
                savedSlots = store.listSummaries(),
                ships = payload.ships,
                pirateHex = payload.pirateHex,
                shipMovedThisTurn = payload.shipMovedThisTurn,
                selectedMoveShipEdge = null,
                barbarianPosition = payload.barbarianPosition,
                lastEventDie = payload.lastEventDie,
                lastRedDie = payload.lastRedDie,
                knights = payload.knights,
                cityWalls = payload.cityWalls,
                metropolises = payload.metropolises,
                merchant = payload.merchant,
                progressDecks = payload.progressDecks,
                selectedKnightVertex = null,
                craneDiscountActive = payload.craneDiscountActive,
                medicineDiscountActive = payload.medicineDiscountActive,
                smithUpgradesLeft = payload.smithUpgradesLeft,
                alchemistOverride = payload.alchemistOverride,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false
            )
        }

        val activePlayer = payload.players.getOrNull(payload.currentPlayer)
        val blockingModal = payload.pendingModal is ActiveModal.DiscardSeven ||
            payload.pendingModal is ActiveModal.GoldPicker ||
            payload.pendingModal is ActiveModal.BarbarianPillage
        if (payload.phase != GamePhase.GAMEOVER &&
            activePlayer != null &&
            !activePlayer.isHuman &&
            !blockingModal
        ) {
            runAITurn()
        }
        return true
    }

    fun deleteSavedGame(slotId: String) {
        val store = saveStore ?: return
        if (store.delete(slotId)) {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
            _state.update {
                it.copy(
                    savedSlots = store.listSummaries(),
                    saveStatusMessage = "Deleted local save."
                )
            }
        }
    }

    override fun onCleared() {
        autoSaveNow()
        super.onCleared()
    }

    private fun speedDelay(baseMs: Int): Long {
        return (baseMs * _state.value.aiSpeed.multiplier).roundToLong().coerceAtLeast(40L)
    }

    private fun emitHaptic(pulse: TactilePulse) {
        val event = HapticPulseEvent(id = animIdCounter++, pulse = pulse)
        _state.update { it.copy(hapticEvent = event) }
    }

    // =========================================================================
    // SETUP SCREEN ACTIONS
    // =========================================================================
    fun setPlayerCount(count: Int) {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(playerCount = count.coerceIn(3, 4)) }
    }

    fun setAiSpeed(speed: AiSpeed) {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(aiSpeed = speed) }
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(aiDifficulty = difficulty) }
    }

    fun toggleAiSpeed() {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        val next = if (_state.value.aiSpeed == AiSpeed.NORMAL) AiSpeed.FAST else AiSpeed.NORMAL
        _state.update { it.copy(aiSpeed = next) }
    }

    fun setVpTarget(vp: Int) {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(vpTarget = vp) }
    }

    fun setExpansionMode(mode: ExpansionMode) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update { s ->
            val newPreview = BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = mode,
                seafarersScenario = s.seafarersScenario
            )
            s.copy(
                expansionMode = mode,
                vpTarget = mode.defaultVp,
                previewBoard = newPreview
            )
        }
    }

    fun setSeafarersScenario(scenario: SeafarersScenario) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val newPreview = BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = s.expansionMode,
                seafarersScenario = scenario
            )
            s.copy(
                seafarersScenario = scenario,
                previewBoard = newPreview
            )
        }
    }

    fun setBoardMode(mode: BoardMode) {
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val s = _state.value
        val config = mode.toConfig()
        val newPreview = BoardGenerator.generateBoard(config, s.expansionMode, s.seafarersScenario)
        _state.update { it.copy(randomizerConfig = config, previewBoard = newPreview) }
    }

    fun toggleRandomizeHexes() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizeHexes = !s.randomizerConfig.randomizeHexes)
            val updatedBoard = BoardGenerator.updateHexLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
    }

    fun toggleRandomizeNumbers() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizeNumbers = !s.randomizerConfig.randomizeNumbers)
            val updatedBoard = BoardGenerator.updateNumberLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
    }

    fun toggleRandomizePorts() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizePorts = !s.randomizerConfig.randomizePorts)
            val updatedBoard = BoardGenerator.updatePortLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
    }

    fun togglePreventAdjacentHotNumbers() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(
                preventAdjacentHotNumbers = !s.randomizerConfig.preventAdjacentHotNumbers
            )
            val updatedBoard = if (nextConfig.randomizeNumbers) {
                BoardGenerator.updateNumberLayer(s.previewBoard, nextConfig)
            } else {
                s.previewBoard.copy(
                    mode = nextConfig.matchedPreset,
                    randomizerConfig = nextConfig
                )
            }
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
    }

    fun rerollPreview() {
        val s = _state.value
        if (!s.randomizerConfig.hasAnyRandomization) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val newPreview = BoardGenerator.generateBoard(s.randomizerConfig, s.expansionMode, s.seafarersScenario)
        _state.update { it.copy(previewBoard = newPreview) }
    }

    fun toggleSound() {
        val next = !_state.value.soundEnabled
        SoundSynthesizer.soundEnabled = next
        _state.update { it.copy(soundEnabled = next) }
        if (next) {
            SoundSynthesizer.sfxBronzeLatch()
        }
        emitHaptic(TactilePulse.STONE_TAP)
    }

    fun openModal(modal: ActiveModal) {
        SoundSynthesizer.sfxModalOpen()
        emitHaptic(TactilePulse.STONE_TAP)
        if (modal is ActiveModal.SaveLoad) {
            refreshSavedSlots()
        }
        _state.update {
            it.copy(
                activeModal = modal,
                tradeFeedbackMsg = "",
                saveStatusMessage = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
    }

    fun closeModal() {
        val current = _state.value.activeModal ?: return
        // Non-dismissible modals during mandatory choices
        if (current is ActiveModal.DiscardSeven ||
            current is ActiveModal.StealPicker ||
            current is ActiveModal.YearOfPlenty ||
            current is ActiveModal.Monopoly ||
            current is ActiveModal.GoldPicker ||
            current is ActiveModal.BarbarianPillage ||
            current is ActiveModal.TradeMonopoly ||
            current is ActiveModal.ResourceMonopoly
        ) {
            return
        }
        if (current is ActiveModal.AiTableTradeOffer) {
            passAiTableTradeOffer()
            return
        }
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                tradeFeedbackMsg = "",
                saveStatusMessage = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
    }

    fun returnToSetupScreen() {
        autoSaveNow()
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        activeTurnJob?.cancel()
        activeTurnJob = null
        discardDeferred?.cancel()
        stealDeferred?.cancel()
        aiTableTradeDeferred?.cancel()
        goldPickDeferred?.cancel()
        pillageDeferred?.cancel()
        undoStack.clear()
        val s = _state.value
        val freshPreview = BoardGenerator.generateBoard(s.randomizerConfig, s.expansionMode, s.seafarersScenario)
        _state.update {
            it.copy(
                isInGame = false,
                activeModal = null,
                previewBoard = freshPreview,
                busy = false,
                diceOverlay = null,
                rolledHighlight = null,
                robberFlight = null,
                robberShockwave = null,
                flyingResourceCards = emptyList(),
                flyingStealCard = null,
                awardClaimAnim = null,
                highlightedRoadEdges = emptySet(),
                highlightedArmyOwner = null,
                hudVpDeltaPops = emptyList(),
                canUndo = false,
                lastUndoLabel = null,
                recentRolls = emptyList(),
                rollCounts = emptyMap(),
                rivalTradeStatus = RivalTradeStatus.Idle,
                saveStatusMessage = ""
            )
        }
        refreshSavedSlots()
    }

    fun startNewMatch(
        usePreviewBoard: Boolean = true,
        turnOrderOverride: List<Int>? = null
    ) {
        SoundSynthesizer.sfxStartMatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        activeTurnJob?.cancel()
        activeTurnJob = null
        discardDeferred?.cancel()
        stealDeferred?.cancel()
        aiTableTradeDeferred?.cancel()
        goldPickDeferred?.cancel()
        pillageDeferred?.cancel()
        undoStack.clear()
        val s = _state.value
        val matchBoard = if (usePreviewBoard) {
            s.previewBoard
        } else {
            BoardGenerator.generateBoard(s.randomizerConfig, s.expansionMode, s.seafarersScenario)
        }
        val randomAiNames = AI_NAME_POOL.shuffled().take((s.playerCount - 1).coerceAtLeast(0))
        val players = (0 until s.playerCount).map { i ->
            PlayerState(
                id = i,
                name = if (i == 0) "You" else randomAiNames[i - 1],
                isHuman = i == 0
            )
        }
        val randomizedOrder = if (
            turnOrderOverride != null &&
            turnOrderOverride.size == s.playerCount &&
            turnOrderOverride.toSet() == (0 until s.playerCount).toSet()
        ) {
            turnOrderOverride
        } else {
            (0 until s.playerCount).shuffled()
        }
        val lockedDifficulty = s.aiDifficulty
        val setupOrder = randomizedOrder + randomizedOrder.reversed()
        val firstPlayer = randomizedOrder.first()
        val orderSummary = randomizedOrder.joinToString(" -> ") { players[it].name }
        val modeLabel = matchBoard.expansionMode.title
        val orderLog = LogEntry(
            "Match",
            "$modeLabel (${s.vpTarget} VP) | ${lockedDifficulty.label} | Order: $orderSummary.",
            matchBoard.expansionMode.glyph
        )
        val firstMsg = if (firstPlayer == 0) {
            if (matchBoard.expansionMode.hasSeafarers) {
                "Setup Round 1: You go first — place your Settlement and Road or Ship."
            } else {
                "Setup Round 1: You go first — place your Settlement and Road."
            }
        } else {
            "Setup Round 1: ${players[firstPlayer].name} goes first."
        }
        val firstLog = LogEntry("Setup", firstMsg, AncientGlyph.TEMPLE)

        _state.update {
            it.copy(
                isInGame = true,
                activeAiDifficulty = lockedDifficulty,
                board = matchBoard,
                players = players,
                phase = GamePhase.SETUP,
                turnOrder = randomizedOrder,
                setupOrder = setupOrder,
                setupIdx = 0,
                setupLastSettlement = null,
                currentPlayer = firstPlayer,
                turnNumber = 1,
                hasRolled = false,
                devPlayedThisTurn = false,
                freeRoadsLeft = 0,
                uiMode = if (firstPlayer == 0) UiMode.SETUP_SETTLEMENT else UiMode.IDLE,
                roads = emptyMap(),
                buildings = emptyMap(),
                robberHex = matchBoard.desertHexId,
                robberInFlight = false,
                devDeck = if (matchBoard.expansionMode.hasCitiesAndKnights) emptyList() else CatanRulesEngine.createDevDeck(),
                longestRoadOwner = null,
                largestArmyOwner = null,
                lastRoll = null,
                busy = false,
                log = listOf(firstLog, orderLog),
                eventTicker = firstLog.msg,
                eventTickerGlyph = firstLog.glyph,
                activeModal = null,
                diceOverlay = null,
                rolledHighlight = null,
                robberFlight = null,
                robberShockwave = null,
                flyingResourceCards = emptyList(),
                flyingStealCard = null,
                cardDeltaPops = emptyList(),
                awardClaimAnim = null,
                highlightedRoadEdges = emptySet(),
                highlightedArmyOwner = null,
                hudVpDeltaPops = emptyList(),
                canUndo = false,
                lastUndoLabel = null,
                recentRolls = emptyList(),
                rollCounts = emptyMap(),
                rivalTradeStatus = RivalTradeStatus.Idle,
                saveStatusMessage = "",
                ships = emptyMap(),
                pirateHex = matchBoard.initialPirateHexId,
                shipMovedThisTurn = false,
                selectedMoveShipEdge = null,
                barbarianPosition = 0,
                lastEventDie = null,
                lastRedDie = null,
                knights = emptyMap(),
                cityWalls = emptySet(),
                metropolises = emptyMap(),
                merchant = null,
                progressDecks = if (matchBoard.expansionMode.hasCitiesAndKnights) {
                    ExpansionRulesEngine.createProgressDecks()
                } else {
                    emptyMap()
                },
                selectedKnightVertex = null,
                craneDiscountActive = false,
                medicineDiscountActive = false,
                smithUpgradesLeft = 0,
                alchemistOverride = null,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false
            )
        }
        autoSaveNow()
        if (firstPlayer != 0) {
            runAITurn()
        }
    }

    private fun pushUndoSnapshot(snapshot: UndoSnapshot) {
        undoStack.addLast(snapshot)
        _state.update {
            it.copy(
                canUndo = true,
                lastUndoLabel = snapshot.actionLabel
            )
        }
    }

    private fun clearUndoHistory() {
        if (undoStack.isEmpty() && !_state.value.canUndo) return
        undoStack.clear()
        _state.update {
            it.copy(
                canUndo = false,
                lastUndoLabel = null
            )
        }
    }

    fun undoLastAction() {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0 || s.phase == GamePhase.GAMEOVER || s.activeModal != null) return
        if (undoStack.isEmpty()) return

        val snap = undoStack.removeLast()
        val lrChanged = s.longestRoadOwner != snap.longestRoadOwner

        _state.update { st ->
            st.copy(
                players = snap.players,
                roads = snap.roads,
                buildings = snap.buildings,
                longestRoadOwner = snap.longestRoadOwner,
                largestArmyOwner = snap.largestArmyOwner,
                setupLastSettlement = snap.setupLastSettlement,
                freeRoadsLeft = snap.freeRoadsLeft,
                uiMode = snap.restoreUiMode,
                canUndo = undoStack.isNotEmpty(),
                lastUndoLabel = undoStack.lastOrNull()?.actionLabel,
                awardClaimAnim = if (lrChanged && st.awardClaimAnim?.awardType == AwardType.LONGEST_ROAD) null else st.awardClaimAnim,
                highlightedRoadEdges = if (lrChanged) emptySet() else st.highlightedRoadEdges
            )
        }

        SoundSynthesizer.sfxUndo()
        emitHaptic(TactilePulse.STONE_TAP)
        snap.refundedResources.forEach { (r, n) -> spawnCardDelta(r, n) }
        snap.revokedResources.forEach { (r, n) -> spawnCardDelta(r, -n) }
        addLog("Undid ${snap.actionLabel}.", AncientGlyph.UNDO)
    }

    private fun addLog(msg: String, glyph: AncientGlyph? = null) {
        _state.update { s ->
            val turnLabel = if (s.phase == GamePhase.SETUP) "Setup" else "T${s.turnNumber}"
            val updated = (listOf(LogEntry(turnLabel, msg, glyph)) + s.log).take(80)
            s.copy(log = updated, eventTicker = msg, eventTickerGlyph = glyph)
        }
    }

    private fun spawnCardDelta(res: ResourceType, delta: Int, customLabel: String? = null, isRobbed: Boolean = false) {
        val popId = animIdCounter++
        val label = customLabel ?: if (delta > 0) "+$delta" else "$delta"
        val pop = CardDeltaPop(id = popId, resource = res, delta = delta, label = label, isRobbed = isRobbed)
        _state.update { it.copy(cardDeltaPops = it.cardDeltaPops + pop) }
        viewModelScope.launch {
            delay(1950L)
            _state.update { s -> s.copy(cardDeltaPops = s.cardDeltaPops.filterNot { p -> p.id == popId }) }
        }
    }

    private fun spawnHudVpDelta(pid: Int, deltaVp: Int, label: String, glyph: AncientGlyph? = null) {
        val popId = animIdCounter++
        val pop = HudVpDeltaPop(id = popId, playerId = pid, deltaVp = deltaVp, label = label, glyph = glyph)
        _state.update { it.copy(hudVpDeltaPops = it.hudVpDeltaPops + pop) }
        viewModelScope.launch {
            delay(2300L)
            _state.update { s -> s.copy(hudVpDeltaPops = s.hudVpDeltaPops.filterNot { p -> p.id == popId }) }
        }
    }

    private fun pulseHudPlayer(pid: Int) {
        _state.update { it.copy(hudPulsePlayerId = pid) }
        viewModelScope.launch {
            delay(720L)
            _state.update { s -> if (s.hudPulsePlayerId == pid) s.copy(hudPulsePlayerId = null) else s }
        }
    }

    private fun triggerAwardClaimAnimation(
        awardType: AwardType,
        winnerId: Int,
        previousOwnerId: Int?,
        metricValue: Int,
        roadEdges: Set<Int> = emptySet()
    ) {
        val s = _state.value
        val winner = s.players.getOrNull(winnerId) ?: return
        val prevOwnerName = previousOwnerId?.let { s.players.getOrNull(it)?.name }
        val animId = animIdCounter++
        val durationMs = (2500 * s.aiSpeed.multiplier).toInt().coerceAtLeast(1400)
        val metricLabel = when (awardType) {
            AwardType.LONGEST_ROAD -> if (s.board.expansionMode.hasSeafarers) {
                "$metricValue Connected Routes"
            } else {
                "$metricValue Connected Roads"
            }
            AwardType.LARGEST_ARMY -> "$metricValue Knights Played"
            AwardType.METROPOLIS -> "Level $metricValue City Metropolis"
            AwardType.DEFENDER_OF_CATAN -> "Barbarian Raid Defended"
            AwardType.FOREIGN_ISLAND -> "New Island Settled"
        }

        val anim = AwardClaimAnim(
            id = animId,
            awardType = awardType,
            winnerId = winnerId,
            winnerName = winner.name,
            isHuman = winner.isHuman,
            previousOwnerId = previousOwnerId,
            previousOwnerName = prevOwnerName,
            metricValue = metricValue,
            metricLabel = metricLabel,
            durationMs = durationMs
        )

        SoundSynthesizer.sfxAwardClaim()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        if (previousOwnerId != null && previousOwnerId != winnerId) {
            spawnHudVpDelta(previousOwnerId, -awardType.vpBonus, "-${awardType.vpBonus} VP", awardType.glyph)
        }

        _state.update {
            it.copy(
                awardClaimAnim = anim,
                highlightedRoadEdges = if (awardType == AwardType.LONGEST_ROAD) roadEdges else it.highlightedRoadEdges,
                highlightedArmyOwner = if (awardType == AwardType.LARGEST_ARMY) winnerId else it.highlightedArmyOwner
            )
        }

        viewModelScope.launch {
            delay((durationMs * 0.62f).toLong())
            spawnHudVpDelta(winnerId, awardType.vpBonus, "+${awardType.vpBonus} VP", awardType.glyph)
            pulseHudPlayer(winnerId)
            delay((durationMs * 0.38f).toLong() + 100L)
            _state.update { st ->
                if (st.awardClaimAnim?.id == animId) st.copy(awardClaimAnim = null) else st
            }
            delay(750L)
            _state.update { st ->
                st.copy(
                    highlightedRoadEdges = if (awardType == AwardType.LONGEST_ROAD) emptySet() else st.highlightedRoadEdges,
                    highlightedArmyOwner = if (awardType == AwardType.LARGEST_ARMY && st.highlightedArmyOwner == winnerId) null else st.highlightedArmyOwner
                )
            }
        }
    }

    // =========================================================================
    // AWARDS & VICTORY CHECK
    // =========================================================================
    private fun updateAwardsAndCheckState() {
        val s = _state.value
        val prevLrOwner = s.longestRoadOwner
        val prevLaOwner = s.largestArmyOwner

        val roadPathsByPlayer = s.players.associate { p ->
            p.id to ExpansionRulesEngine.computeLongestTradeRoutePath(
                pid = p.id,
                board = s.board,
                buildings = s.buildings,
                roads = s.roads,
                ships = s.ships,
                knights = s.knights
            )
        }
        val updatedPlayers = s.players.map { p ->
            p.copy(longestRoadLen = roadPathsByPlayer[p.id]?.size ?: 0)
        }

        var lrOwner = prevLrOwner
        var roadClaimLog: String? = null
        val maxRoadLen = updatedPlayers.maxOfOrNull { it.longestRoadLen } ?: 0
        if (maxRoadLen < 5) {
            lrOwner = null
        } else {
            val leaders = updatedPlayers.filter { it.longestRoadLen == maxRoadLen }
            val prevOwnerStillLeads = prevLrOwner != null && leaders.any { it.id == prevLrOwner }
            if (prevOwnerStillLeads) {
                lrOwner = prevLrOwner
            } else if (leaders.size == 1) {
                val newLeader = leaders.first()
                if (lrOwner != newLeader.id) {
                    lrOwner = newLeader.id
                    val label = if (s.board.expansionMode.hasSeafarers) "Longest Trade Route" else "Longest Road"
                    roadClaimLog = "${newLeader.name} claims $label (${newLeader.longestRoadLen})!"
                }
            } else {
                lrOwner = null
            }
        }

        var laOwner = if (s.board.expansionMode.hasCitiesAndKnights) null else prevLaOwner
        var armyClaimLog: String? = null
        if (!s.board.expansionMode.hasCitiesAndKnights) {
            var bestArmy = if (laOwner != null) updatedPlayers[laOwner].knights else 2
            updatedPlayers.forEach { p ->
                if (p.knights >= 3 && p.knights > bestArmy) {
                    bestArmy = p.knights
                    if (laOwner != p.id) {
                        laOwner = p.id
                        armyClaimLog = "${p.name} claims Largest Army (${p.knights} Knights)!"
                    }
                }
            }
        }

        _state.update {
            it.copy(
                players = updatedPlayers,
                longestRoadOwner = lrOwner,
                largestArmyOwner = laOwner
            )
        }
        roadClaimLog?.let { addLog(it, AncientGlyph.TROPHY) }
        armyClaimLog?.let { addLog(it, AncientGlyph.SWORD) }

        if (lrOwner != prevLrOwner) {
            if (lrOwner != null) {
                val winPath = roadPathsByPlayer[lrOwner]?.toSet() ?: emptySet()
                val winLen = updatedPlayers[lrOwner].longestRoadLen
                triggerAwardClaimAnimation(
                    awardType = AwardType.LONGEST_ROAD,
                    winnerId = lrOwner,
                    previousOwnerId = prevLrOwner,
                    metricValue = winLen,
                    roadEdges = winPath
                )
            } else if (prevLrOwner != null) {
                spawnHudVpDelta(prevLrOwner, -2, "-2 VP", AncientGlyph.ROAD)
                addLog("${updatedPlayers[prevLrOwner].name} lost Longest Road!", AncientGlyph.ROAD)
            }
        }

        if (laOwner != prevLaOwner && laOwner != null) {
            val winKnights = updatedPlayers[laOwner].knights
            triggerAwardClaimAnimation(
                awardType = AwardType.LARGEST_ARMY,
                winnerId = laOwner,
                previousOwnerId = prevLaOwner,
                metricValue = winKnights
            )
        }
    }

    private fun checkVictory(): Boolean {
        val s = _state.value
        for (p in s.players) {
            val vp = ExpansionRulesEngine.calcTotalVP(
                pid = p.id,
                includeSecret = true,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner,
                metropolises = s.metropolises,
                merchant = s.merchant
            )
            if (vp >= s.vpTarget) {
                clearUndoHistory()
                SoundSynthesizer.sfxVictory()
                emitHaptic(TactilePulse.HEAVY_IMPACT)
                addLog("${p.name} wins with $vp Victory Points!", AncientGlyph.CROWN)
                _state.update {
                    it.copy(
                        phase = GamePhase.GAMEOVER,
                        uiMode = UiMode.IDLE,
                        busy = false,
                        activeModal = ActiveModal.Victory(p.id)
                    )
                }
                saveStore?.delete(LocalSaveStore.SLOT_AUTOSAVE)
                refreshSavedSlots()
                return true
            }
        }
        return false
    }

    // =========================================================================
    // BUILDING & SETUP PLACEMENT
    // =========================================================================
    private fun placeSettlementInternal(pid: Int, vid: Int, isFree: Boolean, asCity: Boolean = false) {
        var discoveredIslandId: Int? = null
        _state.update { s ->
            val p = s.players[pid]
            val newRes = if (isFree) p.res else CatanRulesEngine.spendResources(p.res, BUILD_COST_SETTLEMENT)

            val homeIsland = if (p.homeIslandId == null && s.board.expansionMode.hasSeafarers) {
                s.board.vertices[vid].hexes
                    .map { s.board.hexes[it] }
                    .firstOrNull { it.isVisibleLand && it.islandId > 0 }?.islandId
            } else {
                p.homeIslandId
            }

            var claimedIslands = p.claimedIslands
            var foreignVp = p.foreignIslandVp
            if (s.phase == GamePhase.PLAY && s.board.expansionMode.hasSeafarers) {
                val found = ExpansionRulesEngine.detectForeignIslandDiscovery(vid, p.copy(homeIslandId = homeIsland), s.board)
                if (found != null) {
                    discoveredIslandId = found
                    claimedIslands = claimedIslands + found
                    foreignVp += 2
                }
            }

            val updatedPlayer = p.copy(
                res = newRes,
                settlementsLeft = if (asCity) p.settlementsLeft else (p.settlementsLeft - 1).coerceAtLeast(0),
                citiesLeft = if (asCity) (p.citiesLeft - 1).coerceAtLeast(0) else p.citiesLeft,
                homeIslandId = homeIsland,
                claimedIslands = claimedIslands,
                foreignIslandVp = foreignVp
            )
            val newPlayers = s.players.toMutableList().apply { set(pid, updatedPlayer) }
            val bType = if (asCity) BuildingType.CITY else BuildingType.SETTLEMENT
            val newBuildings = s.buildings + (vid to Building(owner = pid, type = bType))
            s.copy(players = newPlayers, buildings = newBuildings)
        }
        if (!isFree && pid == 0) {
            BUILD_COST_SETTLEMENT.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = if (asCity) BoardPieceAnimKind.CITY_DROP else BoardPieceAnimKind.SETTLEMENT_DROP,
            vertexId = vid,
            ownerId = pid,
            durationMs = if (asCity) 340 else 300
        )
        if (asCity) {
            SoundSynthesizer.sfxBuildCity(hushed = pid != 0)
        } else {
            SoundSynthesizer.sfxBuildSettlement(hushed = pid != 0)
        }
        if (pid == 0) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        discoveredIslandId?.let { islandId ->
            val pName = _state.value.players[pid].name
            addLog("$pName discovered Foreign Island #$islandId (+2 VP)!", AncientGlyph.COMPASS)
            triggerAwardClaimAnimation(
                awardType = AwardType.FOREIGN_ISLAND,
                winnerId = pid,
                previousOwnerId = null,
                metricValue = islandId
            )
        }
        updateAwardsAndCheckState()
    }

    private fun spawnPieceAnim(
        kind: BoardPieceAnimKind,
        vertexId: Int? = null,
        edgeId: Int? = null,
        fromEdgeId: Int? = null,
        ownerId: Int = 0,
        durationMs: Int = 310
    ) {
        val now = System.currentTimeMillis()
        val anim = BoardPieceAnim(
            id = animIdCounter++,
            kind = kind,
            vertexId = vertexId,
            edgeId = edgeId,
            fromEdgeId = fromEdgeId,
            ownerId = ownerId,
            createdAtMs = now,
            durationMs = durationMs
        )
        _state.update { s ->
            val active = s.pieceAnims.filter { now - it.createdAtMs < it.durationMs + 250L }
            s.copy(pieceAnims = (active + anim).takeLast(12))
        }
    }

    private fun placeRoadInternal(pid: Int, eid: Int, isFree: Boolean) {
        _state.update { s ->
            val p = s.players[pid]
            val newRes = if (isFree) p.res else CatanRulesEngine.spendResources(p.res, BUILD_COST_ROAD)
            val updatedPlayer = p.copy(
                res = newRes,
                roadsLeft = (p.roadsLeft - 1).coerceAtLeast(0)
            )
            val newPlayers = s.players.toMutableList().apply { set(pid, updatedPlayer) }
            val newRoads = s.roads + (eid to pid)
            s.copy(players = newPlayers, roads = newRoads)
        }
        if (!isFree && pid == 0) {
            BUILD_COST_ROAD.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.ROAD_DROP,
            edgeId = eid,
            ownerId = pid,
            durationMs = 260
        )
        SoundSynthesizer.sfxBuildRoad(hushed = pid != 0)
        if (pid == 0) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        revealAdjacentFogHexes(pid, eid)
        updateAwardsAndCheckState()
    }

    private fun placeShipInternal(pid: Int, eid: Int, isFree: Boolean) {
        _state.update { s ->
            val p = s.players[pid]
            val newRes = if (isFree) p.res else CatanRulesEngine.spendResources(p.res, BUILD_COST_SHIP)
            val updatedPlayer = p.copy(
                res = newRes,
                shipsLeft = (p.shipsLeft - 1).coerceAtLeast(0)
            )
            val newPlayers = s.players.toMutableList().apply { set(pid, updatedPlayer) }
            val newShips = s.ships + (eid to ShipPiece(owner = pid, builtTurn = s.turnNumber))
            s.copy(players = newPlayers, ships = newShips)
        }
        if (!isFree && pid == 0) {
            BUILD_COST_SHIP.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.SHIP_DROP,
            edgeId = eid,
            ownerId = pid,
            durationMs = 310
        )
        SoundSynthesizer.sfxBuildShip(hushed = pid != 0)
        if (pid == 0) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        revealAdjacentFogHexes(pid, eid)
        updateAwardsAndCheckState()
    }

    /**
     * Seafarers Fog Islands rule: whenever a Ship or Road reaches a vertex bordering any
     * unrevealed Fog hex, unveil that hex, update edge terrains & island coastlines, and grant
     * the discovering player +1 free resource (or 1 Gold choice) for newly revealed land tiles.
     */
    private fun revealAdjacentFogHexes(pid: Int, edgeId: Int) {
        val current = _state.value
        if (!current.board.expansionMode.hasSeafarers) return
        val edge = current.board.edges.getOrNull(edgeId) ?: return
        val fogHexIds = (current.board.vertices[edge.v1].hexes + current.board.vertices[edge.v2].hexes)
            .distinct()
            .filter { hid -> current.board.hexes.getOrNull(hid)?.isFog == true }
        if (fogHexIds.isEmpty()) return

        val revealedHexes = fogHexIds.map { current.board.hexes[it].copy(isFog = false) }
        val fogSet = fogHexIds.toSet()

        var humanGoldPicks = 0
        val resourceGains = mutableMapOf<ResourceType, Int>()

        _state.update { s ->
            val newHexes = s.board.hexes.map { h ->
                if (h.id in fogSet) h.copy(isFog = false) else h
            }
            val updatedBoard = BoardGenerator.recomputeSeafarersTopology(s.board.copy(hexes = newHexes))

            var p = s.players[pid]
            val mutableRes = p.res.toMutableMap()
            revealedHexes.forEach { h ->
                val res = h.terrain.resource
                when {
                    res != null -> {
                        mutableRes[res] = (mutableRes[res] ?: 0) + 1
                        resourceGains[res] = (resourceGains[res] ?: 0) + 1
                    }
                    h.terrain == TerrainType.GOLD -> {
                        if (pid == 0) {
                            humanGoldPicks += 1
                        } else {
                            val chosen = ExpansionAiEngine.chooseGoldOrAqueductResource(
                                ai = p,
                                difficulty = s.aiDifficulty,
                                board = updatedBoard,
                                buildings = s.buildings,
                                roads = s.roads,
                                ships = s.ships,
                                knights = s.knights,
                                barbarianPosition = s.barbarianPosition
                            )
                            mutableRes[chosen] = (mutableRes[chosen] ?: 0) + 1
                            resourceGains[chosen] = (resourceGains[chosen] ?: 0) + 1
                        }
                    }
                }
            }
            p = p.copy(res = mutableRes)
            val newPlayers = s.players.toMutableList().apply { set(pid, p) }
            val nextModal = if (pid == 0 && humanGoldPicks > 0 && s.activeModal == null) {
                ActiveModal.GoldPicker(
                    remainingPicks = humanGoldPicks,
                    reason = "Fog Island Gold Discovery"
                )
            } else {
                s.activeModal
            }
            s.copy(
                board = updatedBoard,
                players = newPlayers,
                activeModal = nextModal
            )
        }

        val pName = _state.value.players[pid].name
        revealedHexes.forEach { h ->
            val res = h.terrain.resource
            when {
                res != null -> {
                    val numLabel = h.number?.let { " ($it)" } ?: ""
                    addLog("$pName unveiled ${res.displayName}$numLabel in the Fog (+1 ${res.displayName})!", AncientGlyph.COMPASS)
                    if (pid == 0) spawnCardDelta(res, 1)
                }
                h.terrain == TerrainType.GOLD -> {
                    val numLabel = h.number?.let { " ($it)" } ?: ""
                    addLog("$pName unveiled a Gold Field$numLabel in the Fog (+1 choice)!", AncientGlyph.GOLD_COIN)
                }
                else -> {
                    addLog("$pName charted open sea through the Fog.", AncientGlyph.SHIP)
                }
            }
        }

        if (revealedHexes.any { it.terrain == TerrainType.GOLD }) {
            SoundSynthesizer.sfxGoldCoins(hushed = pid != 0)
        } else if (resourceGains.isNotEmpty()) {
            SoundSynthesizer.sfxCollect(hushed = pid != 0)
        } else {
            SoundSynthesizer.sfxDevCard(hushed = pid != 0)
        }
    }

    private fun placeCityInternal(pid: Int, vid: Int) {
        val useMedicine = _state.value.medicineDiscountActive && _state.value.currentPlayer == pid
        val cost = if (useMedicine) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY
        _state.update { s ->
            val p = s.players[pid]
            val newRes = CatanRulesEngine.spendResources(p.res, cost)
            val updatedPlayer = p.copy(
                res = newRes,
                citiesLeft = (p.citiesLeft - 1).coerceAtLeast(0),
                settlementsLeft = p.settlementsLeft + 1
            )
            val newPlayers = s.players.toMutableList().apply { set(pid, updatedPlayer) }
            val newBuildings = s.buildings + (vid to Building(owner = pid, type = BuildingType.CITY))
            s.copy(
                players = newPlayers,
                buildings = newBuildings,
                medicineDiscountActive = if (useMedicine) false else s.medicineDiscountActive
            )
        }
        if (pid == 0) {
            cost.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.CITY_DROP,
            vertexId = vid,
            ownerId = pid,
            durationMs = 340
        )
        SoundSynthesizer.sfxBuildCity(hushed = pid != 0)
        if (pid == 0) emitHaptic(TactilePulse.HEAVY_IMPACT)
        updateAwardsAndCheckState()
    }

    private fun grantSecondSettlementResources(pid: Int, vid: Int) {
        val s = _state.value
        val gained = mutableListOf<ResourceType>()
        s.board.vertices[vid].hexes.forEach { hid ->
            val h = s.board.hexes[hid]
            if (h.isFog) return@forEach
            val r = h.terrain.resource
            if (r != null) gained.add(r)
        }
        if (gained.isNotEmpty()) {
            _state.update { st ->
                val p = st.players[pid]
                val mutableRes = p.res.toMutableMap()
                gained.forEach { r -> mutableRes[r] = (mutableRes[r] ?: 0) + 1 }
                val newPlayers = st.players.toMutableList().apply { set(pid, p.copy(res = mutableRes)) }
                st.copy(players = newPlayers)
            }
            if (pid == 0) {
                gained.groupingBy { it }.eachCount().forEach { (r, count) ->
                    spawnCardDelta(r, count)
                }
                addLog("Starting resources: +${gained.joinToString(", ") { it.displayName }}.")
            }
        }
    }

    private fun advanceSetup() {
        clearUndoHistory()
        val s = _state.value
        val nextIdx = s.setupIdx + 1
        if (nextIdx >= s.setupOrder.size) {
            val firstPlayPlayer = s.turnOrder.firstOrNull() ?: 0
            _state.update {
                it.copy(
                    phase = GamePhase.PLAY,
                    setupIdx = nextIdx,
                    setupLastSettlement = null,
                    currentPlayer = firstPlayPlayer,
                    hasRolled = false,
                    uiMode = UiMode.IDLE
                )
            }
            if (firstPlayPlayer == 0) {
                addLog("Island settled! Your turn — Roll Dice to begin.")
                autoSaveNow()
            } else {
                addLog("Island settled! ${s.players[firstPlayPlayer].name} rolls first.")
                autoSaveNow()
                runAITurn()
            }
            return
        }
        val nextPlayer = s.setupOrder[nextIdx]
        _state.update {
            it.copy(
                setupIdx = nextIdx,
                setupLastSettlement = null,
                currentPlayer = nextPlayer,
                uiMode = if (nextPlayer == 0) UiMode.SETUP_SETTLEMENT else UiMode.IDLE
            )
        }
        autoSaveNow()
        if (nextPlayer == 0) {
            val roundNum = if (nextIdx < s.players.size) 1 else 2
            val pieceWord = if (roundNum == 2 && s.board.expansionMode.hasCitiesAndKnights) "City" else "Settlement"
            val pathWord = if (s.board.expansionMode.hasSeafarers) "Road or Ship" else "Road"
            addLog("Setup Round $roundNum: Place your $pieceWord and $pathWord.", AncientGlyph.TEMPLE)
        } else {
            runAITurn()
        }
    }

    // =========================================================================
    // BOARD TAP INTERACTIONS
    // =========================================================================
    fun onVertexTapped(vid: Int) {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0) return

        when (s.uiMode) {
            UiMode.IDLE -> {
                if (s.phase == GamePhase.PLAY && s.hasRolled && s.board.expansionMode.hasCitiesAndKnights) {
                    val knight = s.knights[vid]
                    if (knight != null && knight.owner == 0) {
                        openModal(ActiveModal.KnightActions(vid))
                    }
                }
            }
            UiMode.SETUP_SETTLEMENT -> {
                val valid = CatanRulesEngine.getValidSettlementVertices(0, true, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                val isSecondRound = s.setupIdx >= s.players.size
                val placeAsCity = isSecondRound && s.board.expansionMode.hasCitiesAndKnights
                val grantedMap = if (isSecondRound) {
                    s.board.vertices[vid].hexes
                        .mapNotNull { hid -> s.board.hexes[hid].terrain.resource }
                        .groupingBy { it }
                        .eachCount()
                } else emptyMap()
                pushUndoSnapshot(
                    UndoSnapshot(
                        actionLabel = if (placeAsCity) "Setup City" else "Setup Settlement",
                        players = s.players,
                        roads = s.roads,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        setupLastSettlement = s.setupLastSettlement,
                        freeRoadsLeft = s.freeRoadsLeft,
                        restoreUiMode = UiMode.SETUP_SETTLEMENT,
                        revokedResources = grantedMap
                    )
                )
                placeSettlementInternal(0, vid, isFree = true, asCity = placeAsCity)
                if (isSecondRound) {
                    grantSecondSettlementResources(0, vid)
                }
                _state.update { it.copy(setupLastSettlement = vid, uiMode = UiMode.SETUP_ROAD) }
            }
            UiMode.BUILD_SETTLEMENT -> {
                val valid = CatanRulesEngine.getValidSettlementVertices(0, false, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                pushUndoSnapshot(
                    UndoSnapshot(
                        actionLabel = "Settlement",
                        players = s.players,
                        roads = s.roads,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        setupLastSettlement = s.setupLastSettlement,
                        freeRoadsLeft = s.freeRoadsLeft,
                        restoreUiMode = UiMode.IDLE,
                        refundedResources = BUILD_COST_SETTLEMENT
                    )
                )
                placeSettlementInternal(0, vid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("You built a Settlement!", AncientGlyph.SETTLEMENT)
                checkVictory()
            }
            UiMode.BUILD_CITY -> {
                val valid = CatanRulesEngine.getValidCityVertices(0, s.buildings)
                if (!valid.contains(vid)) return
                val cost = if (s.medicineDiscountActive) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY
                pushUndoSnapshot(
                    UndoSnapshot(
                        actionLabel = "City",
                        players = s.players,
                        roads = s.roads,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        setupLastSettlement = s.setupLastSettlement,
                        freeRoadsLeft = s.freeRoadsLeft,
                        restoreUiMode = UiMode.IDLE,
                        refundedResources = cost
                    )
                )
                placeCityInternal(0, vid)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("You upgraded a Settlement to a City!", AncientGlyph.CITY)
                checkVictory()
            }
            UiMode.PLACE_KNIGHT -> {
                val valid = ExpansionRulesEngine.getValidKnightPlacementVertices(0, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                if (!CatanRulesEngine.canAfford(s.players[0], BUILD_COST_KNIGHT)) return
                clearUndoHistory()
                _state.update { st ->
                    val h = st.players[0]
                    val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_KNIGHT)
                    val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
                    val newKnights = st.knights + (vid to KnightPiece(owner = 0, strength = 1, isActive = false, builtTurn = st.turnNumber))
                    st.copy(players = newPlayers, knights = newKnights, uiMode = UiMode.IDLE)
                }
                BUILD_COST_KNIGHT.forEach { (r, n) -> spawnCardDelta(r, -n) }
                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vid, ownerId = 0, durationMs = 290)
                SoundSynthesizer.sfxKnightAction()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("You recruited a Basic Knight!", AncientGlyph.HELMET)
                updateAwardsAndCheckState()
            }
            UiMode.MOVE_KNIGHT_DEST -> {
                val fromVid = s.selectedKnightVertex ?: return
                val knight = s.knights[fromVid] ?: return
                val valid = ExpansionRulesEngine.getValidKnightMoveVertices(fromVid, 0, knight.strength, s.board, s.buildings, s.roads, s.knights)
                if (!valid.contains(vid)) return
                clearUndoHistory()
                val displaced = s.knights[vid]
                _state.update { st ->
                    val mutableKnights = st.knights.toMutableMap()
                    mutableKnights.remove(fromVid)
                    mutableKnights[vid] = knight.copy(isActive = false, actedTurn = st.turnNumber)
                    st.copy(knights = mutableKnights, selectedKnightVertex = null, uiMode = UiMode.IDLE)
                }
                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vid, ownerId = 0, durationMs = 290)
                SoundSynthesizer.sfxKnightAction()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                if (displaced != null) {
                    val oppName = s.players[displaced.owner].name
                    addLog("Your ${knight.tierName} Knight displaced $oppName's ${displaced.tierName} Knight!", AncientGlyph.HELMET)
                } else {
                    addLog("You marched your ${knight.tierName} Knight along your roads.", AncientGlyph.HELMET)
                }
                updateAwardsAndCheckState()
            }
            UiMode.BUILD_CITY_WALL -> {
                val valid = ExpansionRulesEngine.getValidCityWallVertices(0, s.buildings, s.cityWalls)
                if (!valid.contains(vid)) return
                val isFree = s.engineerFreeWallActive
                if (!isFree && !CatanRulesEngine.canAfford(s.players[0], BUILD_COST_CITY_WALL)) return
                clearUndoHistory()
                _state.update { st ->
                    val h = st.players[0]
                    val newRes = if (isFree) h.res else CatanRulesEngine.spendResources(h.res, BUILD_COST_CITY_WALL)
                    val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
                    st.copy(
                        players = newPlayers,
                        cityWalls = st.cityWalls + vid,
                        engineerFreeWallActive = false,
                        uiMode = UiMode.IDLE
                    )
                }
                if (!isFree) BUILD_COST_CITY_WALL.forEach { (r, n) -> spawnCardDelta(r, -n) }
                spawnPieceAnim(kind = BoardPieceAnimKind.CITY_WALL_DROP, vertexId = vid, ownerId = 0, durationMs = 310)
                SoundSynthesizer.sfxBuildCity()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("You built a City Wall (+2 Hand Limit)!", AncientGlyph.CITY_WALL)
            }
            UiMode.INTRIGUE_REMOVE_KNIGHT -> {
                val valid = ExpansionRulesEngine.getIntrigueTargetKnights(0, s.board, s.roads, s.knights)
                if (!valid.contains(vid)) return
                val target = s.knights[vid] ?: return
                _state.update { st ->
                    st.copy(knights = st.knights - vid, uiMode = UiMode.IDLE)
                }
                SoundSynthesizer.sfxKnightAction()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Intrigue displaced ${s.players[target.owner].name}'s ${target.tierName} Knight!", AncientGlyph.SWORD)
                updateAwardsAndCheckState()
            }
            UiMode.DESERTER_PICK_KNIGHT -> {
                val valid = ExpansionRulesEngine.getDeserterTargetKnights(0, s.knights)
                if (!valid.contains(vid)) return
                val target = s.knights[vid] ?: return
                val oppName = s.players[target.owner].name
                val afterRemove = s.knights - vid
                val spawnSpot = ExpansionRulesEngine.getValidKnightPlacementVertices(0, s.board, s.buildings, s.roads, s.ships, afterRemove)
                    .firstOrNull()
                _state.update { st ->
                    val updated = afterRemove.toMutableMap()
                    if (spawnSpot != null) {
                        updated[spawnSpot] = KnightPiece(
                            owner = 0,
                            strength = target.strength,
                            isActive = target.isActive,
                            builtTurn = st.turnNumber
                        )
                    }
                    st.copy(knights = updated, uiMode = UiMode.IDLE)
                }
                SoundSynthesizer.sfxKnightAction()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Deserter: $oppName's ${target.tierName} Knight defected to your banner!", AncientGlyph.HELMET)
                updateAwardsAndCheckState()
            }
            else -> {}
        }
    }

    fun onEdgeTapped(eid: Int) {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0) return

        when (s.uiMode) {
            UiMode.SETUP_ROAD -> {
                val validRoads = CatanRulesEngine.getValidRoadEdges(0, s.setupLastSettlement, s.board, s.buildings, s.roads, s.ships, s.knights)
                val validShips = if (s.board.expansionMode.hasSeafarers) {
                    ExpansionRulesEngine.getValidShipEdges(0, s.setupLastSettlement, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                } else emptyList()
                val edge = s.board.edges.getOrNull(eid) ?: return
                if (edge.edgeTerrain == EdgeTerrain.SEA && validShips.contains(eid)) {
                    placeShipInternal(0, eid, isFree = true)
                    addLog("You launched a starting coastal Ship.", AncientGlyph.SHIP)
                    advanceSetup()
                } else if (validRoads.contains(eid)) {
                    placeRoadInternal(0, eid, isFree = true)
                    addLog("You placed your starting settlement & road.", AncientGlyph.ROAD)
                    advanceSetup()
                } else if (validShips.contains(eid)) {
                    placeShipInternal(0, eid, isFree = true)
                    addLog("You launched a starting coastal Ship.", AncientGlyph.SHIP)
                    advanceSetup()
                }
            }
            UiMode.BUILD_ROAD -> {
                val valid = CatanRulesEngine.getValidRoadEdges(0, null, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(eid)) return
                pushUndoSnapshot(
                    UndoSnapshot(
                        actionLabel = "Road",
                        players = s.players,
                        roads = s.roads,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        setupLastSettlement = s.setupLastSettlement,
                        freeRoadsLeft = s.freeRoadsLeft,
                        restoreUiMode = UiMode.IDLE,
                        refundedResources = BUILD_COST_ROAD
                    )
                )
                placeRoadInternal(0, eid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("You built a Road!", AncientGlyph.ROAD)
                checkVictory()
            }
            UiMode.BUILD_SHIP -> {
                val valid = ExpansionRulesEngine.getValidShipEdges(0, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (!valid.contains(eid)) return
                if (!CatanRulesEngine.canAfford(s.players[0], BUILD_COST_SHIP) || s.players[0].shipsLeft <= 0) return
                clearUndoHistory()
                placeShipInternal(0, eid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("You built a Ship!", AncientGlyph.SHIP)
                checkVictory()
            }
            UiMode.MOVE_SHIP_SELECT -> {
                val movable = ExpansionRulesEngine.getMovableShipEdges(0, s.turnNumber, s.board, s.buildings, s.ships, s.pirateHex)
                if (!movable.contains(eid)) return
                val dests = ExpansionRulesEngine.getValidMoveShipDestinations(0, eid, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (dests.isEmpty()) return
                SoundSynthesizer.sfxBronzeLatch()
                emitHaptic(TactilePulse.STONE_TAP)
                _state.update { it.copy(selectedMoveShipEdge = eid, uiMode = UiMode.MOVE_SHIP_DEST) }
            }
            UiMode.MOVE_SHIP_DEST -> {
                val src = s.selectedMoveShipEdge ?: return
                val dests = ExpansionRulesEngine.getValidMoveShipDestinations(0, src, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (!dests.contains(eid)) return
                clearUndoHistory()
                _state.update { st ->
                    val oldShip = st.ships[src] ?: ShipPiece(0, st.turnNumber)
                    val updated = (st.ships - src) + (eid to oldShip)
                    st.copy(ships = updated, shipMovedThisTurn = true, selectedMoveShipEdge = null, uiMode = UiMode.IDLE)
                }
                spawnPieceAnim(
                    kind = BoardPieceAnimKind.SHIP_GLIDE,
                    edgeId = eid,
                    fromEdgeId = src,
                    ownerId = 0,
                    durationMs = 360
                )
                SoundSynthesizer.sfxMoveShip()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("You sailed a Ship to a new sea lane.", AncientGlyph.SHIP)
                revealAdjacentFogHexes(0, eid)
                updateAwardsAndCheckState()
                checkVictory()
            }
            UiMode.FREE_ROAD -> {
                val validRoads = CatanRulesEngine.getValidRoadEdges(0, null, s.board, s.buildings, s.roads, s.ships, s.knights)
                val validShips = if (s.board.expansionMode.hasSeafarers && s.players[0].shipsLeft > 0) {
                    ExpansionRulesEngine.getValidShipEdges(0, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                } else emptyList()

                val placeShip = !validRoads.contains(eid) && validShips.contains(eid)
                if (!validRoads.contains(eid) && !placeShip) return

                clearUndoHistory()
                if (placeShip) {
                    placeShipInternal(0, eid, isFree = true)
                } else {
                    placeRoadInternal(0, eid, isFree = true)
                }
                val afterState = _state.value
                val left = (afterState.freeRoadsLeft - 1).coerceAtLeast(0)
                val moreRoads = afterState.players[0].roadsLeft > 0 &&
                    CatanRulesEngine.getValidRoadEdges(0, null, afterState.board, afterState.buildings, afterState.roads, afterState.ships, afterState.knights).isNotEmpty()
                val moreShips = afterState.board.expansionMode.hasSeafarers && afterState.players[0].shipsLeft > 0 &&
                    ExpansionRulesEngine.getValidShipEdges(0, null, afterState.board, afterState.buildings, afterState.roads, afterState.ships, afterState.knights, afterState.pirateHex).isNotEmpty()
                if (left > 0 && (moreRoads || moreShips)) {
                    _state.update { it.copy(freeRoadsLeft = left) }
                    addLog("Placed free route ($left left).", AncientGlyph.ROAD)
                } else {
                    _state.update { it.copy(freeRoadsLeft = 0, uiMode = UiMode.IDLE) }
                }
                checkVictory()
            }
            UiMode.DIPLOMAT_REMOVE_ROAD -> {
                val removable = ExpansionRulesEngine.getRemovableDiplomatRoads(s.board, s.buildings, s.roads)
                if (!removable.contains(eid)) return
                val owner = s.roads[eid] ?: return
                clearUndoHistory()
                _state.update { st ->
                    val ownerP = st.players[owner]
                    val newPlayers = st.players.toMutableList().apply {
                        set(owner, ownerP.copy(roadsLeft = (ownerP.roadsLeft + 1).coerceAtMost(15)))
                    }
                    st.copy(
                        players = newPlayers,
                        roads = st.roads - eid,
                        freeRoadsLeft = if (owner == 0) 1 else 0,
                        uiMode = if (owner == 0) UiMode.FREE_ROAD else UiMode.IDLE
                    )
                }
                SoundSynthesizer.sfxUndo()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                val msg = if (owner == 0) {
                    "Diplomat removed your road — place 1 free road!"
                } else {
                    "Diplomat removed ${s.players[owner].name}'s road!"
                }
                addLog(msg, AncientGlyph.ROAD)
                updateAwardsAndCheckState()
            }
            else -> {}
        }
    }

    fun onHexTapped(hexId: Int) {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0) return
        val hex = s.board.hexes.getOrNull(hexId) ?: return

        when (s.uiMode) {
            UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE -> {
                if (hex.isFog) return
                if (hex.isVisibleWater && s.board.expansionMode.hasSeafarers && s.uiMode == UiMode.MOVE_ROBBER_OR_PIRATE) {
                    if (hexId == s.pirateHex) return
                    clearUndoHistory()
                    activeTurnJob = viewModelScope.launch {
                        _state.update { it.copy(busy = true, uiMode = UiMode.IDLE) }
                        executePirateArrival(thiefId = 0, targetSeaHexId = hexId)
                        _state.update { it.copy(busy = false) }
                    }
                } else if (hex.isVisibleLand) {
                    if (hexId == s.robberHex) return
                    clearUndoHistory()
                    val isBishop = s.bishopMoveActive
                    activeTurnJob = viewModelScope.launch {
                        _state.update { it.copy(busy = true, uiMode = UiMode.IDLE, bishopMoveActive = false) }
                        executeRobberArrival(thiefId = 0, targetHexId = hexId, stealFromAll = isBishop)
                        _state.update { it.copy(busy = false) }
                    }
                }
            }
            UiMode.PLACE_MERCHANT -> {
                val valid = ExpansionRulesEngine.getValidMerchantHexes(0, s.board, s.buildings)
                if (!valid.contains(hexId)) return
                _state.update { it.copy(merchant = MerchantPiece(0, hexId), uiMode = UiMode.IDLE) }
                SoundSynthesizer.sfxBronzeLatch()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Merchant placed on ${hex.terrain.resource?.displayName ?: "Land"} (+1 VP & 2:1 trades)!", AncientGlyph.TRADE_SHIP)
                checkVictory()
            }
            UiMode.INVENTOR_PICK_HEX_1 -> {
                val valid = ExpansionRulesEngine.getValidInventorHexes(s.board)
                if (!valid.contains(hexId)) return
                SoundSynthesizer.sfxStoneButtonClick()
                emitHaptic(TactilePulse.STONE_TAP)
                _state.update { it.copy(inventorFirstHexId = hexId, uiMode = UiMode.INVENTOR_PICK_HEX_2) }
            }
            UiMode.INVENTOR_PICK_HEX_2 -> {
                val firstId = s.inventorFirstHexId ?: return
                val valid = ExpansionRulesEngine.getValidInventorHexes(s.board)
                if (!valid.contains(hexId) || hexId == firstId) return
                val n1 = s.board.hexes[firstId].number
                val n2 = s.board.hexes[hexId].number
                _state.update { st ->
                    val swappedHexes = st.board.hexes.map { h ->
                        when (h.id) {
                            firstId -> h.copy(number = n2)
                            hexId -> h.copy(number = n1)
                            else -> h
                        }
                    }
                    st.copy(
                        board = st.board.copy(hexes = swappedHexes),
                        inventorFirstHexId = null,
                        uiMode = UiMode.IDLE
                    )
                }
                SoundSynthesizer.sfxBoardStoneGrind()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Inventor swapped number tokens $n1 and $n2!", AncientGlyph.TOKEN_NUMBER)
            }
            else -> {}
        }
    }

    fun toggleBuildMode(targetMode: UiMode) {
        val s = _state.value
        if (s.busy || s.phase != GamePhase.PLAY || s.currentPlayer != 0 || !s.hasRolled) return
        val arming = s.uiMode != targetMode
        if (arming) SoundSynthesizer.sfxBronzeLatch() else SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                uiMode = if (it.uiMode == targetMode) UiMode.IDLE else targetMode,
                selectedMoveShipEdge = null,
                selectedKnightVertex = null
            )
        }
    }

    fun cancelBuildMode() {
        val s = _state.value
        val cancelable = setOf(
            UiMode.BUILD_ROAD, UiMode.BUILD_SETTLEMENT, UiMode.BUILD_CITY,
            UiMode.BUILD_SHIP, UiMode.MOVE_SHIP_SELECT, UiMode.MOVE_SHIP_DEST,
            UiMode.PLACE_KNIGHT, UiMode.MOVE_KNIGHT_DEST, UiMode.BUILD_CITY_WALL
        )
        if (s.uiMode in cancelable) {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
            _state.update {
                it.copy(
                    uiMode = UiMode.IDLE,
                    selectedMoveShipEdge = null,
                    selectedKnightVertex = null
                )
            }
        }
    }

    // =========================================================================
    // ANIMATED DICE ROLL, RESOURCE PRODUCTION & ROBBER SEQUENCE
    // =========================================================================
    fun rollDiceAction() {
        val s = _state.value
        if (s.busy || s.phase != GamePhase.PLAY || s.hasRolled || s.currentPlayer != 0) return

        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        clearUndoHistory()
        activeTurnJob = viewModelScope.launch {
            val override = _state.value.alchemistOverride
            _state.update { it.copy(busy = true, uiMode = UiMode.IDLE, hasRolled = true, alchemistOverride = null) }
            val d1 = override?.first ?: Random.nextInt(1, 7)
            val d2 = override?.second ?: Random.nextInt(1, 7)
            val sum = d1 + d2
            val eventDie = if (_state.value.board.expansionMode.hasCitiesAndKnights) {
                ExpansionRulesEngine.rollEventDie()
            } else null

            animateDiceRoll(rollerId = 0, d1 = d1, d2 = d2, eventDie = eventDie)
            if (eventDie != null) {
                resolveEventDie(eventDie = eventDie, redDie = d2)
                if (checkVictory()) {
                    _state.update { it.copy(busy = false) }
                    return@launch
                }
            }
            if (sum == 7) {
                handleSevenRoll(rollerId = 0)
            } else {
                produceResourcesForRoll(sum)
            }
            _state.update { it.copy(busy = false) }
        }
    }

    private suspend fun animateDiceRoll(rollerId: Int, d1: Int, d2: Int, eventDie: EventDieFace? = null) {
        val roller = _state.value.players[rollerId]
        val sum = d1 + d2
        val totalMs = if (roller.isHuman) 1050 else 880
        val steps = 11
        val stepDelay = speedDelay(totalMs / steps)
        val eventFaces = EventDieFace.entries

        for (i in 0 until steps) {
            val r1 = Random.nextInt(1, 7)
            val r2 = Random.nextInt(1, 7)
            val rEvent = if (eventDie != null) eventFaces[Random.nextInt(eventFaces.size)] else null
            _state.update {
                it.copy(
                    diceOverlay = DiceOverlayState(
                        rollerName = roller.name,
                        isHuman = roller.isHuman,
                        die1 = r1,
                        die2 = r2,
                        isRolling = true,
                        resultText = "Rolling...",
                        isSeven = false,
                        isHot = false,
                        eventDie = rEvent
                    )
                )
            }
            // Calm AI turns: suppress AI dice-tumble chatter; play soft cup rattle for human rolls only
            if (roller.isHuman && i % 3 == 0) SoundSynthesizer.sfxDiceTick()
            delay(stepDelay)
        }

        val eventSuffix = if (eventDie != null) " | ${eventDie.displayName}" else ""
        val resultLabel = when {
            sum == 7 -> "7 — ROBBER STRIKES$eventSuffix"
            else -> "ROLLED $sum$eventSuffix"
        }
        val resultGlyph = when {
            sum == 7 -> AncientGlyph.ROBBER
            eventDie == EventDieFace.BARBARIAN_SHIP -> AncientGlyph.BARBARIAN
            sum == 6 || sum == 8 -> AncientGlyph.FLAME
            else -> AncientGlyph.DICE
        }
        if (sum == 7) {
            SoundSynthesizer.sfxRobberSlam()
            emitHaptic(TactilePulse.HEAVY_IMPACT)
        } else {
            SoundSynthesizer.sfxDiceSettle(hushed = !roller.isHuman)
            if (roller.isHuman) emitHaptic(TactilePulse.STONE_TAP)
        }

        val rollRecord = DiceRollRecord(
            id = animIdCounter++,
            turnNumber = _state.value.turnNumber,
            rollerId = rollerId,
            die1 = d1,
            die2 = d2,
            eventDie = eventDie
        )

        _state.update {
            it.copy(
                lastRoll = d1 to d2,
                lastEventDie = eventDie,
                lastRedDie = if (eventDie != null) d2 else null,
                recentRolls = (listOf(rollRecord) + it.recentRolls).take(5),
                rollCounts = it.rollCounts + (sum to ((it.rollCounts[sum] ?: 0) + 1)),
                diceOverlay = DiceOverlayState(
                    rollerName = roller.name,
                    isHuman = roller.isHuman,
                    die1 = d1,
                    die2 = d2,
                    isRolling = false,
                    resultText = resultLabel,
                    isSeven = sum == 7,
                    isHot = sum == 6 || sum == 8,
                    glyph = resultGlyph,
                    eventDie = eventDie
                )
            )
        }

        delay(speedDelay(if (sum == 7) 1200 else 950))
        _state.update { it.copy(diceOverlay = null) }
    }

    private suspend fun resolveEventDie(eventDie: EventDieFace, redDie: Int) {
        if (eventDie == EventDieFace.BARBARIAN_SHIP) {
            val nextPos = _state.value.barbarianPosition + 1
            _state.update { it.copy(barbarianPosition = nextPos) }
            if (nextPos >= 7) {
                resolveBarbarianRaid()
            } else {
                SoundSynthesizer.sfxBarbarianAdvance()
                addLog("Barbarian Fleet advances to step $nextPos / 7!", AncientGlyph.BARBARIAN)
            }
            return
        }

        val track = eventDie.track ?: return
        val deckKey = when (track) {
            CityImprovementTrack.TRADE -> ProgressCardDeck.TRADE
            CityImprovementTrack.POLITICS -> ProgressCardDeck.POLITICS
            CityImprovementTrack.SCIENCE -> ProgressCardDeck.SCIENCE
        }
        val winners = mutableListOf<String>()
        _state.update { st ->
            val decks = st.progressDecks.toMutableMap()
            val deck = decks[deckKey]?.toMutableList() ?: mutableListOf()
            val updatedPlayers = st.players.map { p ->
                val lv = p.cityImprovements[track] ?: 0
                val nonVpCount = p.progressCards.count { !it.isVictoryPoint }
                if (ExpansionRulesEngine.doesCityGateTrigger(redDie, lv) && deck.isNotEmpty() && nonVpCount < 4) {
                    val drawn = deck.removeAt(deck.lastIndex)
                    winners.add(if (p.isHuman) "You (${drawn.displayName})" else p.name)
                    p.copy(progressCards = p.progressCards + drawn)
                } else {
                    p
                }
            }
            decks[deckKey] = deck
            st.copy(players = updatedPlayers, progressDecks = decks)
        }
        if (winners.isNotEmpty()) {
            SoundSynthesizer.sfxDevCard()
            addLog("${eventDie.displayName} (Red $redDie): Progress Card drawn by ${winners.joinToString(", ")}!", eventDie.glyph)
        }
    }

    private suspend fun resolveBarbarianRaid() {
        SoundSynthesizer.sfxBarbarianHorn()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val s = _state.value
        val barbStrength = ExpansionRulesEngine.computeBarbarianStrength(s.buildings)
        val knightStrength = ExpansionRulesEngine.computeActiveKnightStrength(s.knights)

        if (barbStrength == 0 || knightStrength >= barbStrength) {
            // Catan Defended!
            val contributions = s.players.associate { p ->
                p.id to ExpansionRulesEngine.computePlayerActiveKnightStrength(p.id, s.knights)
            }
            val topStr = contributions.values.maxOrNull() ?: 0
            val topPlayers = contributions.filterValues { it == topStr && topStr > 0 }.keys.toList()

            val reportSummary = if (topPlayers.size == 1) {
                val heroId = topPlayers.first()
                val heroName = s.players[heroId].name
                _state.update { st ->
                    val updated = st.players.toMutableList()
                    updated[heroId] = updated[heroId].copy(defenderVp = updated[heroId].defenderVp + 1)
                    st.copy(players = updated)
                }
                triggerAwardClaimAnimation(
                    awardType = AwardType.DEFENDER_OF_CATAN,
                    winnerId = heroId,
                    previousOwnerId = null,
                    metricValue = topStr
                )
                "Knights ($knightStrength) repelled the Barbarians ($barbStrength)! $heroName earns +1 Defender of Catan VP."
            } else if (topPlayers.size > 1) {
                val names = topPlayers.map { s.players[it].name }.joinToString(" & ")
                _state.update { st ->
                    val decks = st.progressDecks.toMutableMap()
                    val updated = st.players.toMutableList()
                    for (tid in topPlayers) {
                        val deckChoice = decks.entries.firstOrNull { it.value.isNotEmpty() }
                        if (deckChoice != null) {
                            val list = deckChoice.value.toMutableList()
                            val card = list.removeAt(list.lastIndex)
                            decks[deckChoice.key] = list
                            updated[tid] = updated[tid].copy(progressCards = updated[tid].progressCards + card)
                        }
                    }
                    st.copy(players = updated, progressDecks = decks)
                }
                "Knights ($knightStrength) repelled the Barbarians ($barbStrength)! Tied top defenders ($names) each draw a Progress Card."
            } else {
                "Barbarians arrived with no cities to raid."
            }

            deactivateAllKnightsAndResetBarbarians()
            addLog(reportSummary, AncientGlyph.SHIELD)
            _state.update {
                it.copy(
                    activeModal = ActiveModal.BarbarianReport(
                        title = "Barbarians Repelled!",
                        summary = reportSummary,
                        defended = true
                    )
                )
            }
            delay(speedDelay(900))
        } else {
            // Barbarians pillage lowest contributors with non-metropolis cities!
            val eligibleVictims = s.players.filter { p ->
                ExpansionRulesEngine.getPillagableCities(p.id, s.buildings, s.metropolises).isNotEmpty()
            }
            val minContribution = eligibleVictims.minOfOrNull { p ->
                ExpansionRulesEngine.computePlayerActiveKnightStrength(p.id, s.knights)
            } ?: 0
            val losers = eligibleVictims.filter { p ->
                ExpansionRulesEngine.computePlayerActiveKnightStrength(p.id, s.knights) == minContribution
            }

            val pillagedNames = mutableListOf<String>()
            for (victim in losers) {
                val cities = ExpansionRulesEngine.getPillagableCities(victim.id, _state.value.buildings, _state.value.metropolises)
                if (cities.isEmpty()) continue
                val chosenCityVid = if (victim.isHuman && cities.size > 1) {
                    val deferred = CompletableDeferred<Int>()
                    pillageDeferred = deferred
                    _state.update { it.copy(activeModal = ActiveModal.BarbarianPillage(cities)) }
                    deferred.await()
                } else if (victim.isHuman) {
                    cities.first()
                } else {
                    ExpansionAiEngine.chooseBarbarianPillageCity(cities, _state.value.board)
                }
                downgradePillagedCity(victim.id, chosenCityVid)
                pillagedNames.add(victim.name)
            }

            deactivateAllKnightsAndResetBarbarians()
            val summary = if (pillagedNames.isNotEmpty()) {
                "Barbarians ($barbStrength) overwhelmed the Knights ($knightStrength)! Pillaged a City from: ${pillagedNames.joinToString(", ")}."
            } else {
                "Barbarians ($barbStrength) raided, but all Cities were protected as Metropolises!"
            }
            addLog(summary, AncientGlyph.BARBARIAN)
            _state.update {
                it.copy(
                    activeModal = ActiveModal.BarbarianReport(
                        title = "Barbarian Raid!",
                        summary = summary,
                        defended = false
                    )
                )
            }
            delay(speedDelay(900))
        }
    }

    private fun downgradePillagedCity(pid: Int, cityVertexId: Int) {
        _state.update { st ->
            val p = st.players[pid]
            val newPlayers = st.players.toMutableList().apply {
                set(
                    pid,
                    p.copy(
                        citiesLeft = (p.citiesLeft + 1).coerceAtMost(4),
                        settlementsLeft = (p.settlementsLeft - 1).coerceAtLeast(0)
                    )
                )
            }
            val newBuildings = st.buildings + (cityVertexId to Building(owner = pid, type = BuildingType.SETTLEMENT))
            st.copy(
                players = newPlayers,
                buildings = newBuildings,
                cityWalls = st.cityWalls - cityVertexId
            )
        }
        spawnHudVpDelta(pid, -1, "-1 VP", AncientGlyph.BARBARIAN)
    }

    private fun deactivateAllKnightsAndResetBarbarians() {
        _state.update { st ->
            val deactivated = st.knights.mapValues { (_, k) -> k.copy(isActive = false) }
            st.copy(knights = deactivated, barbarianPosition = 0)
        }
    }

    fun confirmBarbarianPillage(cityVertexId: Int) {
        val modal = _state.value.activeModal as? ActiveModal.BarbarianPillage ?: return
        if (cityVertexId !in modal.cityVertices) return
        SoundSynthesizer.sfxRobberSlam()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update { it.copy(activeModal = null) }
        val deferred = pillageDeferred
        pillageDeferred = null
        if (deferred != null) {
            deferred.complete(cityVertexId)
        } else {
            downgradePillagedCity(0, cityVertexId)
            deactivateAllKnightsAndResetBarbarians()
            addLog("Barbarians pillaged your City.", AncientGlyph.BARBARIAN)
            autoSaveNow()
        }
    }

    private suspend fun produceResourcesForRoll(roll: Int) {
        val s = _state.value
        val matching = s.board.hexes.filter { !it.isFog && it.number == roll }
        val isCk = s.board.expansionMode.hasCitiesAndKnights

        data class ResourceDelivery(
            val pid: Int,
            val res: ResourceType,
            val sx: Float,
            val sy: Float
        )

        val hexIds = matching.map { it.id }.toSet()
        val blockedIds = mutableSetOf<Int>()
        val buildingVids = mutableSetOf<Int>()
        val deliveries = mutableListOf<ResourceDelivery>()
        val commodityGains = mutableMapOf<Int, MutableMap<CommodityType, Int>>()
        val goldPicksByPlayer = mutableMapOf<Int, Int>()
        val playersWhoProduced = mutableSetOf<Int>()

        matching.forEach { h ->
            if (h.id == s.robberHex) {
                blockedIds.add(h.id)
                return@forEach
            }
            if (h.terrain == TerrainType.GOLD) {
                h.vertices.forEach { vid ->
                    val b = s.buildings[vid] ?: return@forEach
                    buildingVids.add(vid)
                    val picks = if (b.type == BuildingType.CITY) 2 else 1
                    goldPicksByPlayer[b.owner] = (goldPicksByPlayer[b.owner] ?: 0) + picks
                    playersWhoProduced.add(b.owner)
                }
                return@forEach
            }
            val res = h.terrain.resource ?: return@forEach
            val cityCommodity = if (isCk) {
                CommodityType.entries.firstOrNull { it.sourceTerrain == h.terrain }
            } else null

            h.vertices.forEach { vid ->
                val b = s.buildings[vid] ?: return@forEach
                val v = s.board.vertices[vid]
                buildingVids.add(vid)
                playersWhoProduced.add(b.owner)
                if (b.type == BuildingType.CITY && cityCommodity != null) {
                    // C&K City on Pasture/Mountains/Forest: 1 Resource + 1 Commodity
                    deliveries.add(ResourceDelivery(b.owner, res, (h.cx + v.x) / 2f, (h.cy + v.y) / 2f))
                    val cMap = commodityGains.getOrPut(b.owner) { mutableMapOf() }
                    cMap[cityCommodity] = (cMap[cityCommodity] ?: 0) + 1
                } else {
                    val count = if (b.type == BuildingType.CITY) 2 else 1
                    repeat(count) {
                        deliveries.add(ResourceDelivery(b.owner, res, (h.cx + v.x) / 2f, (h.cy + v.y) / 2f))
                    }
                }
            }
        }

        if (matching.isNotEmpty()) {
            _state.update {
                it.copy(
                    rolledHighlight = RolledHexHighlight(
                        hexIds = hexIds,
                        blockedHexIds = blockedIds,
                        buildingVertexIds = buildingVids
                    )
                )
            }
        }

        // Apply C&K Commodity gains immediately
        if (commodityGains.isNotEmpty()) {
            _state.update { st ->
                val newPlayers = st.players.map { p ->
                    val gains = commodityGains[p.id] ?: return@map p
                    val mut = p.commodities.toMutableMap()
                    gains.forEach { (c, n) -> mut[c] = (mut[c] ?: 0) + n }
                    p.copy(commodities = mut)
                }
                st.copy(players = newPlayers)
            }
            val commSummary = commodityGains.entries.joinToString(", ") { (pid, map) ->
                val items = map.entries.joinToString("+") { (c, n) -> "$n ${c.displayName}" }
                "${s.players[pid].name} +$items"
            }
            addLog("Commodities produced: $commSummary.", AncientGlyph.GOLD_COIN)
        }

        if (deliveries.isEmpty() && commodityGains.isEmpty() && goldPicksByPlayer.isEmpty()) {
            if (blockedIds.isNotEmpty()) {
                addLog("Rolled $roll — blocked by the Robber!")
            } else {
                addLog("Rolled $roll — no settlements produced resources.")
            }
            delay(speedDelay(950))
            _state.update { it.copy(rolledHighlight = null) }
        } else {
            if (deliveries.isNotEmpty()) {
                val humanReceived = deliveries.any { it.pid == 0 }
                SoundSynthesizer.sfxCollect(hushed = !humanReceived)
                val summary = deliveries.groupingBy { it.pid }.eachCount()
                val parts = summary.entries.joinToString(", ") { (pid, n) -> "${s.players[pid].name} +$n" }
                addLog("Rolled $roll — Produced: $parts.")

                val flightMs = (1100 * s.aiSpeed.multiplier).toInt().coerceAtLeast(350)
                val staggerMs = speedDelay(160)

                val jobs = deliveries.mapIndexed { idx, d ->
                    viewModelScope.launch {
                        delay(idx * staggerMs)
                        val cardId = animIdCounter++
                        val anim = FlyingResourceCardAnim(
                            id = cardId,
                            resource = d.res,
                            fromSvgX = d.sx,
                            fromSvgY = d.sy,
                            targetPlayerId = d.pid,
                            durationMs = flightMs
                        )
                        _state.update { st -> st.copy(flyingResourceCards = st.flyingResourceCards + anim) }
                        delay(flightMs.toLong())
                        _state.update { st ->
                            val p = st.players[d.pid]
                            val newRes = p.res.toMutableMap().apply {
                                put(d.res, (get(d.res) ?: 0) + 1)
                            }
                            val newPlayers = st.players.toMutableList().apply {
                                set(d.pid, p.copy(res = newRes))
                            }
                            st.copy(
                                players = newPlayers,
                                flyingResourceCards = st.flyingResourceCards.filterNot { c -> c.id == cardId }
                            )
                        }
                        if (d.pid == 0) {
                            spawnCardDelta(d.res, 1)
                        } else {
                            pulseHudPlayer(d.pid)
                        }
                    }
                }
                jobs.forEach { it.join() }
            }
            delay(speedDelay(450))
            _state.update { it.copy(rolledHighlight = null) }
        }

        // Resolve Gold Field picks (Seafarers)
        for ((pid, picks) in goldPicksByPlayer) {
            if (pid == 0) {
                val deferred = CompletableDeferred<Unit>()
                goldPickDeferred = deferred
                SoundSynthesizer.sfxGoldCoins()
                _state.update { it.copy(activeModal = ActiveModal.GoldPicker(picks, "Gold Field Harvest")) }
                deferred.await()
            } else {
                SoundSynthesizer.sfxGoldCoins(hushed = true)
                repeat(picks) {
                    val stNow = _state.value
                    val picked = ExpansionAiEngine.chooseGoldOrAqueductResource(
                        ai = stNow.players[pid],
                        difficulty = stNow.activeAiDifficulty,
                        board = stNow.board,
                        buildings = stNow.buildings,
                        roads = stNow.roads,
                        ships = stNow.ships,
                        knights = stNow.knights,
                        barbarianPosition = stNow.barbarianPosition
                    )
                    _state.update { st ->
                        val p = st.players[pid]
                        val newRes = p.res + (picked to ((p.res[picked] ?: 0) + 1))
                        val newPlayers = st.players.toMutableList().apply { set(pid, p.copy(res = newRes)) }
                        st.copy(players = newPlayers)
                    }
                }
                addLog("${_state.value.players[pid].name} harvested $picks Gold Field resource${if (picks > 1) "s" else ""}.", AncientGlyph.GOLD_COIN)
            }
        }

        // Resolve Science Level 3 Aqueduct bonus (C&K) for players who received nothing on this non-7 roll
        if (isCk) {
            val stNow = _state.value
            for (p in stNow.players) {
                val sciLv = p.cityImprovements[CityImprovementTrack.SCIENCE] ?: 0
                if (sciLv >= 3 && p.id !in playersWhoProduced) {
                    if (p.isHuman) {
                        val deferred = CompletableDeferred<Unit>()
                        goldPickDeferred = deferred
                        _state.update { it.copy(activeModal = ActiveModal.GoldPicker(1, "Aqueduct Bonus")) }
                        deferred.await()
                    } else {
                        val picked = ExpansionAiEngine.chooseGoldOrAqueductResource(
                            ai = p,
                            difficulty = stNow.activeAiDifficulty,
                            board = stNow.board,
                            buildings = stNow.buildings,
                            roads = stNow.roads,
                            ships = stNow.ships,
                            knights = stNow.knights,
                            barbarianPosition = stNow.barbarianPosition
                        )
                        _state.update { st ->
                            val aiNow = st.players[p.id]
                            val newRes = aiNow.res + (picked to ((aiNow.res[picked] ?: 0) + 1))
                            val newPlayers = st.players.toMutableList().apply { set(p.id, aiNow.copy(res = newRes)) }
                            st.copy(players = newPlayers)
                        }
                        addLog("${p.name}'s Aqueduct granted 1 ${picked.displayName}.", AncientGlyph.SCIENCE_GEAR)
                    }
                }
            }
        }
    }

    fun pickGoldResource(res: ResourceType) {
        val modal = _state.value.activeModal as? ActiveModal.GoldPicker ?: return
        val remaining = modal.remainingPicks - 1
        _state.update { st ->
            val h = st.players[0]
            val newRes = h.res + (res to ((h.res[res] ?: 0) + 1))
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                activeModal = if (remaining > 0) modal.copy(remainingPicks = remaining) else null
            )
        }
        SoundSynthesizer.sfxCollect()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        spawnCardDelta(res, 1, "+1 GOLD")
        addLog("${modal.reason}: you chose 1 ${res.displayName}.", AncientGlyph.GOLD_COIN)
        if (remaining <= 0) {
            val deferred = goldPickDeferred
            goldPickDeferred = null
            deferred?.complete(Unit)
            autoSaveNow()
        }
    }

    private suspend fun handleSevenRoll(rollerId: Int) {
        val snap = _state.value
        val difficulty = snap.activeAiDifficulty
        val currentPlayers = snap.players.toMutableList()
        val aiLogs = mutableListOf<String>()
        for (i in currentPlayers.indices) {
            val p = currentPlayers[i]
            val handLimit = ExpansionRulesEngine.getHandLimit(p.id, snap.buildings, snap.cityWalls)
            if (!p.isHuman && p.totalCards > handLimit) {
                val mustDrop = p.totalCards / 2
                val discardRes = AiStrategyEngine.chooseSevenDiscard(
                    player = p.copy(),
                    difficulty = difficulty,
                    board = snap.board,
                    buildings = snap.buildings,
                    roads = snap.roads,
                    devDeckNotEmpty = snap.devDeck.isNotEmpty()
                )
                var newRes = CatanRulesEngine.spendResources(p.res, discardRes)
                var leftToDrop = (mustDrop - discardRes.values.sum()).coerceAtLeast(0)
                val newComm = p.commodities.toMutableMap()
                while (leftToDrop > 0) {
                    val topC = CommodityType.entries.filter { (newComm[it] ?: 0) > 0 }.maxByOrNull { newComm[it] ?: 0 }
                    if (topC != null) {
                        newComm[topC] = (newComm[topC] ?: 1) - 1
                        leftToDrop--
                    } else break
                }
                currentPlayers[i] = p.copy(res = newRes, commodities = newComm)
                aiLogs.add("${p.name} discarded $mustDrop cards due to the 7.")
            }
        }
        _state.update { it.copy(players = currentPlayers) }
        aiLogs.forEach { addLog(it) }

        val human = _state.value.players[0]
        val humanLimit = ExpansionRulesEngine.getHandLimit(0, _state.value.buildings, _state.value.cityWalls)
        if (human.totalCards > humanLimit) {
            val mustDiscard = human.totalCards / 2
            val deferred = CompletableDeferred<Unit>()
            discardDeferred = deferred
            _state.update { it.copy(activeModal = ActiveModal.DiscardSeven(mustDiscard)) }
            deferred.await()
        }

        val sNow = _state.value
        val moveMode = if (sNow.board.expansionMode.hasSeafarers) UiMode.MOVE_ROBBER_OR_PIRATE else UiMode.MOVE_ROBBER
        if (rollerId == 0) {
            _state.update { it.copy(uiMode = moveMode) }
            val prompt = if (sNow.board.expansionMode.hasSeafarers) {
                "You rolled a 7! Tap a land hex to move the Robber or a sea hex to move the Pirate."
            } else {
                "You rolled a 7! Tap any highlighted hex to move the Robber."
            }
            addLog(prompt, AncientGlyph.ROBBER)
        } else {
            val (movePirate, targetHex) = ExpansionAiEngine.chooseRobberOrPirateTarget(
                aiId = rollerId,
                robberHex = sNow.robberHex,
                pirateHex = sNow.pirateHex,
                vpTarget = sNow.vpTarget,
                difficulty = sNow.activeAiDifficulty,
                board = sNow.board,
                buildings = sNow.buildings,
                ships = sNow.ships,
                players = sNow.players,
                longestRoadOwner = sNow.longestRoadOwner,
                largestArmyOwner = sNow.largestArmyOwner
            )
            if (movePirate) {
                executePirateArrival(rollerId, targetHex)
            } else {
                executeRobberArrival(rollerId, targetHex)
            }
        }
    }

    fun confirmHumanDiscard(
        discardSelection: Map<ResourceType, Int>,
        commodityDiscard: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val modal = s.activeModal as? ActiveModal.DiscardSeven ?: return
        val totalPicked = discardSelection.values.sum() + commodityDiscard.values.sum()
        if (totalPicked != modal.mustDiscard) return

        _state.update { st ->
            val p = st.players[0]
            val newRes = CatanRulesEngine.spendResources(p.res, discardSelection)
            val newComm = p.commodities.toMutableMap()
            commodityDiscard.forEach { (c, n) ->
                newComm[c] = ((newComm[c] ?: 0) - n).coerceAtLeast(0)
            }
            val newPlayers = st.players.toMutableList().apply { set(0, p.copy(res = newRes, commodities = newComm)) }
            st.copy(players = newPlayers, activeModal = null)
        }
        val discardedCards = buildList {
            discardSelection.forEach { (res, qty) -> repeat(qty) { add(res) } }
            while (size < modal.mustDiscard.coerceAtMost(5)) {
                add(ResourceType.GRAIN)
            }
        }.take(5)
        val fanAnim = DiscardFanAnim(id = animIdCounter++, resources = discardedCards)
        _state.update { it.copy(discardFanAnim = fanAnim) }
        try {
            viewModelScope.launch {
                delay(fanAnim.durationMs.toLong())
                _state.update { st -> if (st.discardFanAnim?.id == fanAnim.id) st.copy(discardFanAnim = null) else st }
            }
        } catch (_: IllegalStateException) {
            _state.update { it.copy(discardFanAnim = null) }
        }
        SoundSynthesizer.sfxDiscardFan()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You discarded ${modal.mustDiscard} cards.")
        val deferred = discardDeferred
        discardDeferred = null
        if (deferred != null) {
            deferred.complete(Unit)
        } else {
            val curr = _state.value
            if (curr.currentPlayer == 0) {
                val moveMode = if (curr.board.expansionMode.hasSeafarers) UiMode.MOVE_ROBBER_OR_PIRATE else UiMode.MOVE_ROBBER
                _state.update { it.copy(uiMode = moveMode) }
                addLog("You rolled a 7! Tap a hex to move the Robber.")
            } else {
                runAITurn()
            }
        }
        autoSaveNow()
    }

    private suspend fun animatePirateMove(fromHexId: Int?, toHexId: Int) {
        val s = _state.value
        val toH = s.board.hexes.getOrNull(toHexId) ?: return
        val fromH = fromHexId?.let { s.board.hexes.getOrNull(it) }
        if (fromH != null && fromHexId != toHexId) {
            _state.update {
                it.copy(
                    pirateInFlight = true,
                    pirateHex = toHexId,
                    pirateFlight = RobberFlightAnim(fromH.cx, fromH.cy, toH.cx, toH.cy, 0f)
                )
            }
            val steps = 20
            val stepDelay = speedDelay(820 / steps)
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                _state.update { st -> st.copy(pirateFlight = st.pirateFlight?.copy(progress = t)) }
                delay(stepDelay)
            }
        } else {
            _state.update { it.copy(pirateHex = toHexId) }
        }
        SoundSynthesizer.sfxRobberSlam()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update {
            it.copy(
                pirateInFlight = false,
                pirateFlight = null,
                robberShockwave = RobberLandingShockwave(toHexId, toH.cx, toH.cy)
            )
        }
        delay(speedDelay(800))
        _state.update { it.copy(robberShockwave = null) }
    }

    private suspend fun executePirateArrival(thiefId: Int, targetSeaHexId: Int) {
        val prevPirate = _state.value.pirateHex
        animatePirateMove(prevPirate, targetSeaHexId)
        val s = _state.value
        val targets = ExpansionRulesEngine.getPirateStealTargets(
            hexId = targetSeaHexId,
            thiefId = thiefId,
            board = s.board,
            ships = s.ships,
            players = s.players
        )
        if (targets.isEmpty()) {
            addLog("${s.players[thiefId].name} sailed the Pirate to open sea.", AncientGlyph.PIRATE)
            _state.update { it.copy(uiMode = UiMode.IDLE) }
            return
        }
        val victimId = if (thiefId == 0) {
            if (targets.size == 1) {
                targets[0]
            } else {
                val deferred = CompletableDeferred<Int>()
                stealDeferred = deferred
                _state.update { it.copy(activeModal = ActiveModal.StealPicker(targets)) }
                deferred.await()
            }
        } else {
            AiStrategyEngine.chooseStealVictim(
                targets = targets,
                difficulty = s.activeAiDifficulty,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner
            )
        }
        performSteal(thiefId, victimId)
        _state.update { it.copy(uiMode = UiMode.IDLE) }
    }

    private suspend fun executeRobberArrival(thiefId: Int, targetHexId: Int, stealFromAll: Boolean = false) {
        val prevHexId = _state.value.robberHex
        animateRobberMove(prevHexId, targetHexId)

        val s = _state.value
        val targets = CatanRulesEngine.getStealTargets(
            hexId = targetHexId,
            thiefId = thiefId,
            board = s.board,
            buildings = s.buildings,
            players = s.players
        )
        if (targets.isEmpty()) {
            addLog("${s.players[thiefId].name} moved the Robber (no cards to steal).")
            _state.update { it.copy(uiMode = UiMode.IDLE) }
            return
        }

        if (stealFromAll) {
            for (vid in targets) {
                performSteal(thiefId, vid)
            }
            _state.update { it.copy(uiMode = UiMode.IDLE) }
            return
        }

        val victimId = if (thiefId == 0) {
            if (targets.size == 1) {
                targets[0]
            } else {
                val deferred = CompletableDeferred<Int>()
                stealDeferred = deferred
                _state.update { it.copy(activeModal = ActiveModal.StealPicker(targets)) }
                deferred.await()
            }
        } else {
            AiStrategyEngine.chooseStealVictim(
                targets = targets,
                difficulty = s.activeAiDifficulty,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner
            )
        }

        performSteal(thiefId, victimId)
        _state.update { it.copy(uiMode = UiMode.IDLE) }
    }

    fun selectStealTarget(victimId: Int) {
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(activeModal = null) }
        val deferred = stealDeferred
        stealDeferred = null
        if (deferred != null) {
            deferred.complete(victimId)
        } else {
            // Resumed from a save taken during the StealPicker prompt
            try {
                viewModelScope.launch {
                    performSteal(0, victimId)
                    _state.update { it.copy(uiMode = UiMode.IDLE) }
                    autoSaveNow()
                }
            } catch (_: IllegalStateException) {
                _state.update { it.copy(uiMode = UiMode.IDLE) }
            }
        }
    }

    private suspend fun animateRobberMove(fromHexId: Int, toHexId: Int) {
        val s = _state.value
        val fromH = s.board.hexes[fromHexId]
        val toH = s.board.hexes[toHexId]
        val fx = if (fromH.number != null) fromH.cx + 22f else fromH.cx
        val fy = if (fromH.number != null) fromH.cy - 18f else fromH.cy - 2f
        val tx = if (toH.number != null) toH.cx + 22f else toH.cx
        val ty = if (toH.number != null) toH.cy - 18f else toH.cy - 2f

        _state.update {
            it.copy(
                robberInFlight = true,
                robberHex = toHexId,
                robberFlight = RobberFlightAnim(fx, fy, tx, ty, 0f)
            )
        }

        val steps = 22
        val stepDelay = speedDelay(980 / steps)
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            _state.update { st ->
                st.copy(robberFlight = st.robberFlight?.copy(progress = t))
            }
            delay(stepDelay)
        }

        SoundSynthesizer.sfxRobberSlam()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update {
            it.copy(
                robberInFlight = false,
                robberFlight = null,
                robberShockwave = RobberLandingShockwave(toHexId, toH.cx, toH.cy)
            )
        }
        delay(speedDelay(920))
        _state.update { it.copy(robberShockwave = null) }
    }

    private fun showRobberBanner(text: String, holdMs: Long) {
        _state.update { it.copy(robberBannerText = text) }
        viewModelScope.launch {
            delay(holdMs)
            _state.update { s -> if (s.robberBannerText == text) s.copy(robberBannerText = null) else s }
        }
    }

    private suspend fun performSteal(thiefId: Int, victimId: Int) {
        val s = _state.value
        val victim = s.players[victimId]
        val thief = s.players[thiefId]
        val pool = mutableListOf<ResourceType>()
        ResourceType.entries.forEach { r ->
            repeat(victim.res[r] ?: 0) { pool.add(r) }
        }
        val commPool = mutableListOf<CommodityType>()
        if (s.board.expansionMode.hasCitiesAndKnights) {
            CommodityType.entries.forEach { c ->
                repeat(victim.commodities[c] ?: 0) { commPool.add(c) }
            }
        }
        if (pool.isEmpty() && commPool.isEmpty()) return

        // If stealing a commodity (either no resources left or randomly picked from combined hand)
        val totalHand = pool.size + commPool.size
        if (commPool.isNotEmpty() && (pool.isEmpty() || Random.nextInt(totalHand) >= pool.size)) {
            val stolenComm = commPool.random()
            _state.update { st ->
                val v = st.players[victimId]
                val t = st.players[thiefId]
                val vComm = v.commodities + (stolenComm to ((v.commodities[stolenComm] ?: 1) - 1).coerceAtLeast(0))
                val tComm = t.commodities + (stolenComm to ((t.commodities[stolenComm] ?: 0) + 1))
                val newPlayers = st.players.toMutableList().apply {
                    set(victimId, v.copy(commodities = vComm))
                    set(thiefId, t.copy(commodities = tComm))
                }
                st.copy(players = newPlayers)
            }
            val revealedName = if (thiefId == 0 || victimId == 0) stolenComm.displayName else "a commodity"
            addLog("${thief.name} stole $revealedName from ${victim.name}!", stolenComm.glyph)
            if (victimId == 0) {
                SoundSynthesizer.sfxStolenBad()
                emitHaptic(TactilePulse.REJECT)
                showRobberBanner("${thief.name} stole 1 ${stolenComm.displayName} from you!", speedDelay(2200))
            } else if (thiefId == 0) {
                SoundSynthesizer.sfxCollect()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                showRobberBanner("You stole 1 ${stolenComm.displayName} from ${victim.name}!", speedDelay(2000))
            }
            pulseHudPlayer(thiefId)
            return
        }

        val stolen = pool.random()

        // Update resource counts
        _state.update { st ->
            val v = st.players[victimId]
            val t = st.players[thiefId]
            val vRes = v.res.toMutableMap().apply { put(stolen, ((get(stolen) ?: 1) - 1).coerceAtLeast(0)) }
            val tRes = t.res.toMutableMap().apply { put(stolen, (get(stolen) ?: 0) + 1) }
            val newPlayers = st.players.toMutableList().apply {
                set(victimId, v.copy(res = vRes))
                set(thiefId, t.copy(res = tRes))
            }
            st.copy(players = newPlayers)
        }

        val revealedName = if (thiefId == 0 || victimId == 0) stolen.displayName else "a resource"
        addLog("${thief.name} stole $revealedName from ${victim.name}!", AncientGlyph.ROBBER)

        if (victimId == 0) {
            SoundSynthesizer.sfxStolenBad()
            emitHaptic(TactilePulse.REJECT)
            _state.update {
                it.copy(
                    robberVignetteActive = true
                )
            }
            viewModelScope.launch {
                delay(1800L)
                _state.update { it.copy(robberVignetteActive = false) }
            }
            spawnCardDelta(stolen, -1, "-1 STOLEN", isRobbed = true)
            showRobberBanner("${thief.name} stole 1 ${stolen.displayName} from you!", speedDelay(2300))
        } else if (thiefId == 0) {
            SoundSynthesizer.sfxCollect()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            showRobberBanner("You stole 1 ${stolen.displayName} from ${victim.name}!", speedDelay(2100))
        } else {
            showRobberBanner("${thief.name} stole a resource from ${victim.name}!", speedDelay(1800))
        }

        val durMs = (1250 * s.aiSpeed.multiplier).toInt().coerceAtLeast(450)
        val stealAnim = FlyingStealCardAnim(
            id = animIdCounter++,
            resource = stolen,
            thiefId = thiefId,
            victimId = victimId,
            showFace = thiefId == 0 || victimId == 0,
            durationMs = durMs
        )
        _state.update { it.copy(flyingStealCard = stealAnim) }
        delay(durMs.toLong())
        _state.update { it.copy(flyingStealCard = null) }

        if (thiefId == 0) {
            spawnCardDelta(stolen, 1, "+1 STOLEN")
        } else {
            pulseHudPlayer(thiefId)
        }
    }

    // =========================================================================
    // OPEN-TABLE AI TRADE NEGOTIATION
    // =========================================================================
    fun negotiateTableTradeWithAi(
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>
    ) {
        val s = _state.value
        val human = s.players.getOrNull(0) ?: return
        if (human.totalCards == 0) {
            _state.update { it.copy(tradeFeedbackMsg = "You hold no resource cards to offer the table.") }
            return
        }

        emitHaptic(TactilePulse.STONE_TAP)

        val round = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = giveMap,
            playerRequests = getMap,
            vpTarget = s.vpTarget,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            difficulty = s.activeAiDifficulty
        )
        _state.update {
            it.copy(
                rivalTradeStatus = RivalTradeStatus.TableEvaluated(round),
                tradeFeedbackMsg = ""
            )
        }
        val anyInterested = round.responses.any { it.decision != RivalTradeDecision.REJECT }
        if (anyInterested) {
            SoundSynthesizer.sfxBronzeLatch()
        } else {
            SoundSynthesizer.sfxTradeRejected()
        }
    }

    fun acceptRivalTradeProposal(proposal: RivalTradeProposal) {
        val s = _state.value
        val human = s.players.getOrNull(0) ?: return
        val rival = s.players.getOrNull(proposal.rivalId) ?: return
        val activeGives = proposal.playerGives.filterValues { it > 0 }
        val activeGets = proposal.playerReceives.filterValues { it > 0 }
        if (activeGives.isEmpty() || activeGets.isEmpty()) return
        if (!CatanRulesEngine.canAfford(human, activeGives)) return
        if (!CatanRulesEngine.canAfford(rival, activeGets)) return

        clearUndoHistory()
        _state.update { st ->
            val h = st.players[0]
            val ai = st.players[rival.id]
            val hRes = h.res.toMutableMap()
            val aiRes = ai.res.toMutableMap()

            activeGives.forEach { (r, qty) ->
                hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                aiRes[r] = (aiRes[r] ?: 0) + qty
            }
            activeGets.forEach { (r, qty) ->
                hRes[r] = (hRes[r] ?: 0) + qty
                aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
            }

            val newPlayers = st.players.toMutableList().apply {
                set(0, h.copy(res = hRes))
                set(rival.id, ai.copy(res = aiRes))
            }
            st.copy(
                players = newPlayers,
                activeModal = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val giveSummary = CatanRulesEngine.formatResourceBundle(activeGives)
        val getSummary = CatanRulesEngine.formatResourceBundle(activeGets)
        addLog("Table trade sealed with ${rival.name}: You gave $giveSummary ↔ received $getSummary!", AncientGlyph.PLAYER_TRADE)
        activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
        activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
        pulseHudPlayer(rival.id)
    }

    fun acceptAiTableTradeBroadcast(broadcast: AiTableTradeBroadcast) {
        val s = _state.value
        val human = s.players.getOrNull(0) ?: return
        val proposer = s.players.getOrNull(broadcast.proposerId) ?: return
        val humanGives = broadcast.proposerRequests.filterValues { it > 0 }
        val humanReceives = broadcast.proposerOffers.filterValues { it > 0 }
        if (!CatanRulesEngine.canAfford(human, humanGives)) return
        if (!CatanRulesEngine.canAfford(proposer, humanReceives)) return

        clearUndoHistory()
        _state.update { st ->
            val h = st.players[0]
            val ai = st.players[proposer.id]
            val hRes = h.res.toMutableMap()
            val aiRes = ai.res.toMutableMap()

            humanGives.forEach { (r, qty) ->
                hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                aiRes[r] = (aiRes[r] ?: 0) + qty
            }
            humanReceives.forEach { (r, qty) ->
                hRes[r] = (hRes[r] ?: 0) + qty
                aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
            }

            val newPlayers = st.players.toMutableList().apply {
                set(0, h.copy(res = hRes))
                set(proposer.id, ai.copy(res = aiRes))
            }
            st.copy(
                players = newPlayers,
                activeModal = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val giveSummary = CatanRulesEngine.formatResourceBundle(humanGives)
        val getSummary = CatanRulesEngine.formatResourceBundle(humanReceives)
        addLog("You accepted ${proposer.name}'s table offer ($giveSummary ↔ $getSummary)!", AncientGlyph.PLAYER_TRADE)
        humanGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
        humanReceives.forEach { (r, qty) -> spawnCardDelta(r, qty) }
        pulseHudPlayer(proposer.id)

        aiTableTradeDeferred?.complete(HumanTableTradeDecision.AcceptExact)
        aiTableTradeDeferred = null
    }

    fun sendCounterOfferToRival(
        rivalId: Int,
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>
    ) {
        val s = _state.value
        val human = s.players.getOrNull(0) ?: return
        val rival = s.players.getOrNull(rivalId) ?: return
        val activeGives = giveMap.filterValues { it > 0 }
        val activeGets = getMap.filterValues { it > 0 }

        if (activeGives.isEmpty() || activeGets.isEmpty()) return
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty()) return
        if (!CatanRulesEngine.canAfford(human, activeGives)) {
            _state.update { it.copy(tradeFeedbackMsg = "You do not hold those cards to offer.") }
            return
        }

        emitHaptic(TactilePulse.STONE_TAP)

        val proposal = RivalPersonaAiEngine.evaluateHumanCounterToRival(
            rivalId = rivalId,
            playerGives = activeGives,
            playerRequests = activeGets,
            vpTarget = s.vpTarget,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            difficulty = s.activeAiDifficulty
        )

        if (proposal.decision == RivalTradeDecision.ACCEPT &&
            CatanRulesEngine.canAfford(rival, activeGets)
        ) {
            clearUndoHistory()
            _state.update { st ->
                val h = st.players[0]
                val ai = st.players[rival.id]
                val hRes = h.res.toMutableMap()
                val aiRes = ai.res.toMutableMap()

                activeGives.forEach { (r, qty) ->
                    hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                    aiRes[r] = (aiRes[r] ?: 0) + qty
                }
                activeGets.forEach { (r, qty) ->
                    hRes[r] = (hRes[r] ?: 0) + qty
                    aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
                }

                val newPlayers = st.players.toMutableList().apply {
                    set(0, h.copy(res = hRes))
                    set(rival.id, ai.copy(res = aiRes))
                }
                st.copy(
                    players = newPlayers,
                    activeModal = null,
                    tradeFeedbackMsg = "",
                    rivalTradeStatus = RivalTradeStatus.Idle
                )
            }
            SoundSynthesizer.sfxTradeComplete()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            val giveSummary = CatanRulesEngine.formatResourceBundle(activeGives)
            val getSummary = CatanRulesEngine.formatResourceBundle(activeGets)
            addLog("Counter-offer accepted by ${rival.name}: You gave $giveSummary ↔ received $getSummary!", AncientGlyph.PLAYER_TRADE)
            activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            pulseHudPlayer(rival.id)
        } else {
            _state.update { st ->
                val existing = (st.rivalTradeStatus as? RivalTradeStatus.TableEvaluated)?.round
                val updatedResponses = if (existing != null && existing.responses.any { it.rivalId == rivalId }) {
                    existing.responses.map { if (it.rivalId == rivalId) proposal else it }
                } else {
                    listOf(proposal)
                }
                st.copy(
                    rivalTradeStatus = RivalTradeStatus.TableEvaluated(
                        TableTradeRoundResult(
                            proposedGives = activeGives,
                            proposedReceives = activeGets,
                            responses = updatedResponses
                        )
                    ),
                    tradeFeedbackMsg = "${rival.name}: ${proposal.dialogue}"
                )
            }
            if (proposal.decision == RivalTradeDecision.COUNTER) {
                SoundSynthesizer.sfxBronzeLatch()
            } else {
                SoundSynthesizer.sfxTradeRejected()
            }
        }
    }

    fun submitCounterToAiBroadcast(
        broadcast: AiTableTradeBroadcast,
        humanGives: Map<ResourceType, Int>,
        humanRequests: Map<ResourceType, Int>
    ) {
        val s = _state.value
        val human = s.players.getOrNull(0) ?: return
        val proposer = s.players.getOrNull(broadcast.proposerId) ?: return
        val activeGives = humanGives.filterValues { it > 0 }
        val activeGets = humanRequests.filterValues { it > 0 }

        if (activeGives.isEmpty() || activeGets.isEmpty()) return
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty()) return
        if (!CatanRulesEngine.canAfford(human, activeGives)) {
            _state.update { it.copy(tradeFeedbackMsg = "You do not hold those cards to offer.") }
            return
        }

        emitHaptic(TactilePulse.STONE_TAP)

        val evaluation = RivalPersonaAiEngine.evaluateHumanCounterToRival(
            rivalId = proposer.id,
            playerGives = activeGives,
            playerRequests = activeGets,
            vpTarget = s.vpTarget,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            difficulty = s.activeAiDifficulty,
            broadcastContext = broadcast
        )

        if (evaluation.decision == RivalTradeDecision.ACCEPT &&
            CatanRulesEngine.canAfford(proposer, activeGets)
        ) {
            clearUndoHistory()
            _state.update { st ->
                val h = st.players[0]
                val ai = st.players[proposer.id]
                val hRes = h.res.toMutableMap()
                val aiRes = ai.res.toMutableMap()

                activeGives.forEach { (r, qty) ->
                    hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                    aiRes[r] = (aiRes[r] ?: 0) + qty
                }
                activeGets.forEach { (r, qty) ->
                    hRes[r] = (hRes[r] ?: 0) + qty
                    aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
                }

                val newPlayers = st.players.toMutableList().apply {
                    set(0, h.copy(res = hRes))
                    set(proposer.id, ai.copy(res = aiRes))
                }
                st.copy(
                    players = newPlayers,
                    activeModal = null,
                    tradeFeedbackMsg = "",
                    rivalTradeStatus = RivalTradeStatus.Idle
                )
            }
            SoundSynthesizer.sfxTradeComplete()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            val giveSummary = CatanRulesEngine.formatResourceBundle(activeGives)
            val getSummary = CatanRulesEngine.formatResourceBundle(activeGets)
            addLog("${proposer.name} accepted your counter-offer ($giveSummary ↔ $getSummary)!", AncientGlyph.PLAYER_TRADE)
            activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            pulseHudPlayer(proposer.id)

            aiTableTradeDeferred?.complete(HumanTableTradeDecision.AcceptExact)
            aiTableTradeDeferred = null
        } else {
            SoundSynthesizer.sfxTradeRejected()
            _state.update {
                it.copy(tradeFeedbackMsg = "${proposer.name}: \"${evaluation.dialogue}\"")
            }
        }
    }

    fun passAiTableTradeOffer() {
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        aiTableTradeDeferred?.complete(HumanTableTradeDecision.PassToTable)
        aiTableTradeDeferred = null
    }

    // =========================================================================
    // TRADING & DEVELOPMENT CARDS
    // =========================================================================
    fun executeBankTrade(giveRes: ResourceType, getRes: ResourceType, batches: Int = 1) {
        val s = _state.value
        if (giveRes == getRes || batches < 1) return
        val p = s.players[0]
        val rate = ExpansionRulesEngine.getEffectiveResourceTradeRate(0, giveRes, s.board, s.buildings, s.merchant)
        val totalGive = rate * batches
        if ((p.res[giveRes] ?: 0) < totalGive) return

        clearUndoHistory()
        _state.update { st ->
            val h = st.players[0]
            val newRes = h.res.toMutableMap().apply {
                put(giveRes, ((get(giveRes) ?: 0) - totalGive).coerceAtLeast(0))
                put(getRes, (get(getRes) ?: 0) + batches)
            }
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                tradeFeedbackMsg = "Traded $totalGive ${giveRes.displayName} -> $batches ${getRes.displayName}!"
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You traded $totalGive ${giveRes.displayName} for $batches ${getRes.displayName}.")
        spawnCardDelta(giveRes, -totalGive)
        spawnCardDelta(getRes, batches)
    }

    fun executeCommodityBankTrade(giveComm: CommodityType, getRes: ResourceType) {
        val s = _state.value
        if (!s.board.expansionMode.hasCitiesAndKnights) return
        val p = s.players[0]
        val rate = ExpansionRulesEngine.getCommodityTradeRate(0, p, s.board, s.buildings)
        if ((p.commodities[giveComm] ?: 0) < rate) return

        clearUndoHistory()
        _state.update { st ->
            val h = st.players[0]
            val newComm = h.commodities + (giveComm to ((h.commodities[giveComm] ?: 0) - rate).coerceAtLeast(0))
            val newRes = h.res + (getRes to ((h.res[getRes] ?: 0) + 1))
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes, commodities = newComm)) }
            st.copy(
                players = newPlayers,
                tradeFeedbackMsg = "Traded $rate ${giveComm.displayName} -> 1 ${getRes.displayName}!"
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You traded $rate ${giveComm.displayName} for 1 ${getRes.displayName}.", AncientGlyph.TRADE_SHIP)
        spawnCardDelta(getRes, 1)
    }

    fun executeAiTrade(
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>
    ) {
        val s = _state.value
        val p = s.players[0]
        val activeGives = giveMap.filterValues { it > 0 }
        val activeGets = getMap.filterValues { it > 0 }

        if (activeGives.isEmpty() || activeGets.isEmpty()) return
        if (!CatanRulesEngine.canAfford(p, activeGives)) return

        // All trades are broadcast to the entire table (never privately to an individual AI)
        val aiCandidates = s.players.drop(1)

        val (partner, rejectionReason) = CatanRulesEngine.evaluateAiTradePartner(
            giveMap = activeGives,
            getMap = activeGets,
            candidates = aiCandidates,
            difficulty = s.activeAiDifficulty
        )

        if (partner != null) {
            clearUndoHistory()
            _state.update { st ->
                val h = st.players[0]
                val ai = st.players[partner.id]
                val hRes = h.res.toMutableMap()
                val aiRes = ai.res.toMutableMap()

                activeGives.forEach { (r, qty) ->
                    hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                    aiRes[r] = (aiRes[r] ?: 0) + qty
                }
                activeGets.forEach { (r, qty) ->
                    hRes[r] = (hRes[r] ?: 0) + qty
                    aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
                }

                val newPlayers = st.players.toMutableList().apply {
                    set(0, h.copy(res = hRes))
                    set(partner.id, ai.copy(res = aiRes))
                }
                st.copy(players = newPlayers, activeModal = null, tradeFeedbackMsg = "")
            }
            SoundSynthesizer.sfxTradeComplete()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            val giveSummary = CatanRulesEngine.formatResourceBundle(activeGives)
            val getSummary = CatanRulesEngine.formatResourceBundle(activeGets)
            addLog("Table trade: ${partner.name} accepted your offer ($giveSummary ↔ $getSummary)!", AncientGlyph.PLAYER_TRADE)
            activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            pulseHudPlayer(partner.id)
        } else {
            // If no AI accepts the exact bundle immediately, show local counter-offers from the table
            negotiateTableTradeWithAi(
                giveMap = activeGives,
                getMap = activeGets
            )
        }
    }

    fun buyDevCard() {
        val s = _state.value
        val p = s.players[0]
        if (!s.hasRolled || s.devDeck.isEmpty() || !CatanRulesEngine.canAfford(p, BUILD_COST_DEV)) return

        clearUndoHistory()
        val drawn = s.devDeck.last()
        val remainingDeck = s.devDeck.dropLast(1)

        _state.update { st ->
            val h = st.players[0]
            val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_DEV)
            val newPlayers = st.players.toMutableList().apply {
                set(0, h.copy(res = newRes, newDev = h.newDev + drawn))
            }
            st.copy(players = newPlayers, devDeck = remainingDeck)
        }
        BUILD_COST_DEV.forEach { (r, n) -> spawnCardDelta(r, -n) }
        SoundSynthesizer.sfxDevCard()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You drew a ${drawn.displayName} card!", AncientGlyph.SCROLL)
        checkVictory()
    }

    fun playDevCard(indexInDev: Int) {
        val s = _state.value
        val p = s.players[0]
        if (s.devPlayedThisTurn || indexInDev !in p.dev.indices) return
        val card = p.dev[indexInDev]
        if (card == DevCardType.VP) return

        SoundSynthesizer.sfxDevCard()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        clearUndoHistory()
        val updatedDev = p.dev.toMutableList().apply { removeAt(indexInDev) }
        _state.update { st ->
            val h = st.players[0]
            val newPlayers = st.players.toMutableList().apply {
                set(
                    0,
                    h.copy(
                        dev = updatedDev,
                        knights = if (card == DevCardType.KNIGHT) h.knights + 1 else h.knights
                    )
                )
            }
            st.copy(players = newPlayers, devPlayedThisTurn = true, activeModal = null)
        }

        when (card) {
            DevCardType.KNIGHT -> {
                updateAwardsAndCheckState()
                val moveMode = if (_state.value.board.expansionMode.hasSeafarers) {
                    UiMode.MOVE_ROBBER_OR_PIRATE
                } else {
                    UiMode.MOVE_ROBBER
                }
                addLog("You played a Knight! Move the Robber.", AncientGlyph.SWORD)
                _state.update { it.copy(uiMode = moveMode) }
                checkVictory()
            }
            DevCardType.ROAD_BUILDING -> {
                val cur = _state.value
                val validEdges = CatanRulesEngine.getValidRoadEdges(0, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights)
                val validShips = if (cur.board.expansionMode.hasSeafarers) {
                    ExpansionRulesEngine.getValidShipEdges(0, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.pirateHex)
                } else emptyList()
                val hasSpots = validEdges.isNotEmpty() || validShips.isNotEmpty()
                val piecesAvail = cur.players[0].roadsLeft + if (cur.board.expansionMode.hasSeafarers) cur.players[0].shipsLeft else 0
                val roadsAvail = if (!hasSpots) 0 else minOf(2, piecesAvail)
                _state.update {
                    it.copy(
                        freeRoadsLeft = roadsAvail,
                        uiMode = if (roadsAvail > 0) UiMode.FREE_ROAD else UiMode.IDLE
                    )
                }
                if (roadsAvail > 0) {
                    addLog("Road Building activated — place up to $roadsAvail free routes!", AncientGlyph.ROAD)
                } else {
                    addLog("Road Building played, but no valid route spots remain.", AncientGlyph.ROAD)
                }
            }
            DevCardType.YEAR_OF_PLENTY -> {
                _state.update { it.copy(activeModal = ActiveModal.YearOfPlenty()) }
            }
            DevCardType.MONOPOLY -> {
                _state.update { it.copy(activeModal = ActiveModal.Monopoly) }
            }
            DevCardType.VP -> {}
        }
    }

    fun pickYearOfPlentyResource(res: ResourceType) {
        val s = _state.value
        val modal = s.activeModal as? ActiveModal.YearOfPlenty ?: return
        val newPicks = modal.picks + res

        _state.update { st ->
            val h = st.players[0]
            val newRes = h.res.toMutableMap().apply { put(res, (get(res) ?: 0) + 1) }
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                activeModal = if (newPicks.size >= 2) null else ActiveModal.YearOfPlenty(newPicks)
            )
        }
        spawnCardDelta(res, 1)
        if (newPicks.size >= 2) {
            SoundSynthesizer.sfxCollect()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            addLog("Year of Plenty: gained ${newPicks.joinToString(" & ") { it.displayName }}.", AncientGlyph.WHEAT_PLENTY)
        } else {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
        }
    }

    fun pickMonopolyResource(res: ResourceType) {
        var taken = 0
        _state.update { st ->
            val newPlayers = st.players.map { p ->
                if (p.id != 0) {
                    val amt = p.res[res] ?: 0
                    taken += amt
                    p.copy(res = p.res + (res to 0))
                } else {
                    p
                }
            }.toMutableList()
            val h = newPlayers[0]
            newPlayers[0] = h.copy(res = h.res + (res to ((h.res[res] ?: 0) + taken)))
            st.copy(players = newPlayers, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        if (taken > 0) {
            spawnCardDelta(res, taken, "+$taken MONO")
        }
        addLog("Monopoly on ${res.displayName}: collected $taken cards!", AncientGlyph.CROWN)
    }

    // =========================================================================
    // CITIES & KNIGHTS: KNIGHT ACTIONS, CITY IMPROVEMENTS & PROGRESS CARDS
    // =========================================================================

    fun activateKnight(vertexId: Int) {
        val s = _state.value
        val knight = s.knights[vertexId] ?: return
        if (knight.owner != 0 || knight.isActive) return
        if (!CatanRulesEngine.canAfford(s.players[0], BUILD_COST_ACTIVATE_KNIGHT)) return
        clearUndoHistory()
        _state.update { st ->
            val h = st.players[0]
            val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_ACTIVATE_KNIGHT)
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                knights = st.knights + (vertexId to knight.copy(isActive = true)),
                activeModal = null
            )
        }
        spawnCardDelta(ResourceType.GRAIN, -1)
        spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_FLIP, vertexId = vertexId, ownerId = 0, durationMs = 280)
        SoundSynthesizer.sfxKnightFlip()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You activated your ${knight.tierName} Knight (Strength ${knight.strength})!", AncientGlyph.SHIELD)
    }

    fun promoteKnight(vertexId: Int) {
        val s = _state.value
        val knight = s.knights[vertexId] ?: return
        val freeSmith = s.smithUpgradesLeft > 0
        if (!ExpansionRulesEngine.canPromoteKnight(vertexId, 0, s.players[0], s.knights, s.turnNumber, ignoreTurnLimit = freeSmith)) return
        if (!freeSmith && !CatanRulesEngine.canAfford(s.players[0], BUILD_COST_KNIGHT)) return
        clearUndoHistory()
        val promoted = knight.copy(strength = knight.strength + 1, actedTurn = if (freeSmith) knight.actedTurn else s.turnNumber)
        _state.update { st ->
            val h = st.players[0]
            val newRes = if (freeSmith) h.res else CatanRulesEngine.spendResources(h.res, BUILD_COST_KNIGHT)
            val newPlayers = st.players.toMutableList().apply { set(0, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                knights = st.knights + (vertexId to promoted),
                smithUpgradesLeft = if (freeSmith) (st.smithUpgradesLeft - 1).coerceAtLeast(0) else st.smithUpgradesLeft,
                activeModal = null
            )
        }
        if (!freeSmith) BUILD_COST_KNIGHT.forEach { (r, n) -> spawnCardDelta(r, -n) }
        spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vertexId, ownerId = 0, durationMs = 290)
        SoundSynthesizer.sfxKnightAction()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("You promoted your Knight to ${promoted.tierName} (Strength ${promoted.strength})!", AncientGlyph.HELMET)
    }

    fun startMoveKnight(vertexId: Int) {
        val s = _state.value
        val knight = s.knights[vertexId] ?: return
        if (knight.owner != 0 || !knight.isActive || knight.actedTurn == s.turnNumber) return
        val dests = ExpansionRulesEngine.getValidKnightMoveVertices(vertexId, 0, knight.strength, s.board, s.buildings, s.roads, s.knights)
        if (dests.isEmpty()) return
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                selectedKnightVertex = vertexId,
                uiMode = UiMode.MOVE_KNIGHT_DEST
            )
        }
    }

    fun chaseRobberWithKnight(vertexId: Int) {
        val s = _state.value
        val knight = s.knights[vertexId] ?: return
        if (!ExpansionRulesEngine.canKnightChaseRobber(vertexId, s.robberHex, s.board, s.knights, s.turnNumber)) return
        clearUndoHistory()
        _state.update { st ->
            val moveMode = if (st.board.expansionMode.hasSeafarers) UiMode.MOVE_ROBBER_OR_PIRATE else UiMode.MOVE_ROBBER
            st.copy(
                knights = st.knights + (vertexId to knight.copy(isActive = false, actedTurn = st.turnNumber)),
                activeModal = null,
                uiMode = moveMode
            )
        }
        SoundSynthesizer.sfxKnightAction()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Your ${knight.tierName} Knight chased away the Robber! Tap a hex to relocate it.", AncientGlyph.SWORD)
    }

    fun upgradeCityImprovement(track: CityImprovementTrack) {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0 || !s.hasRolled || !s.board.expansionMode.hasCitiesAndKnights) return
        val p = s.players[0]
        if (!ExpansionRulesEngine.canUpgradeCityImprovement(0, track, p, s.buildings, s.craneDiscountActive)) return
        val curLv = p.cityImprovements[track] ?: 0
        val newLv = curLv + 1
        val cost = ExpansionRulesEngine.getImprovementCost(curLv, s.craneDiscountActive)
        clearUndoHistory()

        val prevHolder = s.metropolises[track]?.ownerId
        var newMetro: MetropolisClaim? = null

        _state.update { st ->
            val h = st.players[0]
            val newComm = h.commodities + (track.commodity to ((h.commodities[track.commodity] ?: 0) - cost).coerceAtLeast(0))
            val newImp = h.cityImprovements + (track to newLv)
            val newPlayers = st.players.toMutableList().apply {
                set(0, h.copy(commodities = newComm, cityImprovements = newImp))
            }
            val claimed = ExpansionRulesEngine.evaluateMetropolisClaim(
                track = track,
                pid = 0,
                newLevel = newLv,
                players = newPlayers,
                buildings = st.buildings,
                metropolises = st.metropolises
            )
            newMetro = claimed
            val updatedMetros = if (claimed != null) st.metropolises + (track to claimed) else st.metropolises
            st.copy(
                players = newPlayers,
                metropolises = updatedMetros,
                craneDiscountActive = false
            )
        }
        SoundSynthesizer.sfxCityImprovement()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Upgraded ${track.displayName} City Improvement to Level $newLv!", track.glyph)
        if (newLv == 3) {
            addLog("Unlocked ${track.lv3PowerName}: ${track.lv3PowerDesc}", track.glyph)
        }
        if (newMetro != null) {
            addLog("You founded the ${track.displayName} Metropolis (+2 VP)!", AncientGlyph.METROPOLIS)
            triggerAwardClaimAnimation(
                awardType = AwardType.METROPOLIS,
                winnerId = 0,
                previousOwnerId = prevHolder,
                metricValue = newLv
            )
        }
        checkVictory()
    }

    fun playProgressCard(indexInHand: Int) {
        val s = _state.value
        if (s.busy || s.currentPlayer != 0) return
        val h = s.players[0]
        if (indexInHand !in h.progressCards.indices) return
        val card = h.progressCards[indexInHand]
        if (card.isVictoryPoint) return
        if (card == ProgressCardType.ALCHEMIST && s.hasRolled) return
        if (card != ProgressCardType.ALCHEMIST && !s.hasRolled) return

        // Validate cards requiring interactive targets before consuming
        if (card == ProgressCardType.MERCHANT && ExpansionRulesEngine.getValidMerchantHexes(0, s.board, s.buildings).isEmpty()) return
        if (card == ProgressCardType.ENGINEER && ExpansionRulesEngine.getValidCityWallVertices(0, s.buildings, s.cityWalls).isEmpty()) return
        if (card == ProgressCardType.DIPLOMAT && ExpansionRulesEngine.getRemovableDiplomatRoads(s.board, s.buildings, s.roads).isEmpty()) return
        if (card == ProgressCardType.INTRIGUE && ExpansionRulesEngine.getIntrigueTargetKnights(0, s.board, s.roads, s.knights).isEmpty()) return
        if (card == ProgressCardType.DESERTER && ExpansionRulesEngine.getDeserterTargetKnights(0, s.knights).isEmpty()) return

        val spyTargets = s.players.filter { it.id != 0 && it.progressCards.any { c -> !c.isVictoryPoint } }.map { it.id }
        if (card == ProgressCardType.SPY && spyTargets.isEmpty()) return

        val myVp = ExpansionRulesEngine.calcTotalVP(0, false, s.players, s.buildings, s.longestRoadOwner, s.largestArmyOwner, s.metropolises, s.merchant)
        val masterTargets = s.players.filter { p ->
            p.id != 0 && p.totalCards > 0 &&
                ExpansionRulesEngine.calcTotalVP(p.id, false, s.players, s.buildings, s.longestRoadOwner, s.largestArmyOwner, s.metropolises, s.merchant) > myVp
        }.map { it.id }
        if (card == ProgressCardType.MASTER_MERCHANT && masterTargets.isEmpty()) return

        val harborTargets = s.players.filter { it.id != 0 && it.totalCommodities > 0 }.map { it.id }
        if (card == ProgressCardType.COMMERCIAL_HARBOR && (harborTargets.isEmpty() || h.totalResources == 0)) return

        // Consume card from hand
        clearUndoHistory()
        SoundSynthesizer.sfxDevCard()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val remainingCards = h.progressCards.toMutableList().apply { removeAt(indexInHand) }
        _state.update { st ->
            val newPlayers = st.players.toMutableList().apply { set(0, st.players[0].copy(progressCards = remainingCards)) }
            st.copy(players = newPlayers, activeModal = null)
        }

        when (card) {
            ProgressCardType.ALCHEMIST -> {
                _state.update { it.copy(activeModal = ActiveModal.AlchemistDice) }
            }
            ProgressCardType.CRANE -> {
                _state.update { it.copy(craneDiscountActive = true) }
                addLog("Crane active: your next City Improvement this turn costs 1 fewer commodity.", AncientGlyph.SCIENCE_GEAR)
            }
            ProgressCardType.MEDICINE -> {
                _state.update { it.copy(medicineDiscountActive = true) }
                addLog("Medicine active: your next City upgrade this turn costs 2 Ore + 1 Grain.", AncientGlyph.CITY)
            }
            ProgressCardType.ENGINEER -> {
                _state.update { it.copy(engineerFreeWallActive = true, uiMode = UiMode.BUILD_CITY_WALL) }
                addLog("Engineer: tap any unwalled City to build a free City Wall!", AncientGlyph.CITY_WALL)
            }
            ProgressCardType.IRRIGATION -> {
                val fieldsCount = s.board.hexes.count { hex ->
                    hex.terrain == TerrainType.FIELDS && hex.vertices.any { vid -> s.buildings[vid]?.owner == 0 }
                }
                val gain = fieldsCount * 2
                if (gain > 0) {
                    _state.update { st ->
                        val p0 = st.players[0]
                        val newPlayers = st.players.toMutableList().apply {
                            set(0, p0.copy(res = p0.res + (ResourceType.GRAIN to ((p0.res[ResourceType.GRAIN] ?: 0) + gain))))
                        }
                        st.copy(players = newPlayers)
                    }
                    spawnCardDelta(ResourceType.GRAIN, gain, "+$gain GRAIN")
                }
                addLog("Irrigation harvested +$gain Grain!", AncientGlyph.WHEAT_PLENTY)
            }
            ProgressCardType.MINING -> {
                val mtCount = s.board.hexes.count { hex ->
                    hex.terrain == TerrainType.MOUNTAINS && hex.vertices.any { vid -> s.buildings[vid]?.owner == 0 }
                }
                val gain = mtCount * 2
                if (gain > 0) {
                    _state.update { st ->
                        val p0 = st.players[0]
                        val newPlayers = st.players.toMutableList().apply {
                            set(0, p0.copy(res = p0.res + (ResourceType.ORE to ((p0.res[ResourceType.ORE] ?: 0) + gain))))
                        }
                        st.copy(players = newPlayers)
                    }
                    spawnCardDelta(ResourceType.ORE, gain, "+$gain ORE")
                }
                addLog("Mining extracted +$gain Ore!", AncientGlyph.ISLAND)
            }
            ProgressCardType.ROAD_BUILDING -> {
                _state.update { it.copy(freeRoadsLeft = 2, uiMode = UiMode.FREE_ROAD) }
                addLog("Road Building: place up to 2 free roads or ships!", AncientGlyph.ROAD)
            }
            ProgressCardType.SMITH -> {
                _state.update { it.copy(smithUpgradesLeft = 2) }
                addLog("Smith active: tap up to 2 of your Knights to promote them for free!", AncientGlyph.HELMET)
            }
            ProgressCardType.INVENTOR -> {
                _state.update { it.copy(inventorFirstHexId = null, uiMode = UiMode.INVENTOR_PICK_HEX_1) }
                addLog("Inventor: tap two eligible number tokens to swap them!", AncientGlyph.TOKEN_NUMBER)
            }
            ProgressCardType.WARLORD -> {
                _state.update { st ->
                    val activated = st.knights.mapValues { (_, k) ->
                        if (k.owner == 0) k.copy(isActive = true) else k
                    }
                    st.copy(knights = activated)
                }
                SoundSynthesizer.sfxKnightAction()
                addLog("Warlord activated all of your Knights for free!", AncientGlyph.SHIELD)
            }
            ProgressCardType.BISHOP -> {
                _state.update { it.copy(bishopMoveActive = true, uiMode = UiMode.MOVE_ROBBER) }
                addLog("Bishop: move the Robber to steal 1 card from every adjacent rival!", AncientGlyph.ROBBER)
            }
            ProgressCardType.DIPLOMAT -> {
                _state.update { it.copy(uiMode = UiMode.DIPLOMAT_REMOVE_ROAD) }
                addLog("Diplomat: tap any open-ended road to remove it!", AncientGlyph.ROAD)
            }
            ProgressCardType.INTRIGUE -> {
                _state.update { it.copy(uiMode = UiMode.INTRIGUE_REMOVE_KNIGHT) }
                addLog("Intrigue: tap a rival Knight adjacent to your roads to displace it!", AncientGlyph.SWORD)
            }
            ProgressCardType.DESERTER -> {
                _state.update { it.copy(uiMode = UiMode.DESERTER_PICK_KNIGHT) }
                addLog("Deserter: tap a rival Knight to recruit to your side!", AncientGlyph.HELMET)
            }
            ProgressCardType.SABOTEUR -> {
                val victims = mutableListOf<String>()
                _state.update { st ->
                    val updated = st.players.map { p ->
                        val pVp = ExpansionRulesEngine.calcTotalVP(p.id, false, st.players, st.buildings, st.longestRoadOwner, st.largestArmyOwner, st.metropolises, st.merchant)
                        if (p.id != 0 && pVp >= myVp && p.totalCards >= 2) {
                            val drop = p.totalCards / 2
                            val mutRes = p.res.toMutableMap()
                            val mutComm = p.commodities.toMutableMap()
                            var left = drop
                            while (left > 0) {
                                val r = ResourceType.entries.filter { (mutRes[it] ?: 0) > 0 }.maxByOrNull { mutRes[it] ?: 0 }
                                if (r != null) {
                                    mutRes[r] = (mutRes[r] ?: 1) - 1
                                    left--
                                } else {
                                    val c = CommodityType.entries.filter { (mutComm[it] ?: 0) > 0 }.maxByOrNull { mutComm[it] ?: 0 }
                                    if (c != null) {
                                        mutComm[c] = (mutComm[c] ?: 1) - 1
                                        left--
                                    } else break
                                }
                            }
                            victims.add("${p.name} (-$drop)")
                            p.copy(res = mutRes, commodities = mutComm)
                        } else p
                    }
                    st.copy(players = updated)
                }
                addLog("Saboteur struck: ${if (victims.isEmpty()) "no rivals affected" else victims.joinToString(", ")}!", AncientGlyph.FLAME)
            }
            ProgressCardType.MERCHANT -> {
                _state.update { it.copy(uiMode = UiMode.PLACE_MERCHANT) }
                addLog("Merchant: tap an adjacent resource hex to place the Merchant (+1 VP & 2:1 trades)!", AncientGlyph.TRADE_SHIP)
            }
            ProgressCardType.RESOURCE_MONOPOLY -> {
                _state.update { it.copy(activeModal = ActiveModal.ResourceMonopoly) }
            }
            ProgressCardType.TRADE_MONOPOLY -> {
                _state.update { it.copy(activeModal = ActiveModal.TradeMonopoly) }
            }
            ProgressCardType.SPY -> {
                _state.update { it.copy(activeModal = ActiveModal.SpyPicker(spyTargets)) }
            }
            ProgressCardType.MASTER_MERCHANT -> {
                _state.update { it.copy(activeModal = ActiveModal.MasterMerchantPicker(masterTargets)) }
            }
            ProgressCardType.COMMERCIAL_HARBOR -> {
                _state.update { it.copy(activeModal = ActiveModal.CommercialHarborPicker(harborTargets)) }
            }
            ProgressCardType.CONSTITUTION, ProgressCardType.PRINTER -> {}
        }
    }

    fun confirmAlchemistDice(d1: Int, d2: Int) {
        val c1 = d1.coerceIn(1, 6)
        val c2 = d2.coerceIn(1, 6)
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        _state.update { it.copy(alchemistOverride = c1 to c2, activeModal = null) }
        addLog("Alchemist set next roll to $c1 + $c2 = ${c1 + c2}!", AncientGlyph.DICE)
    }

    fun pickTradeMonopolyCommodity(comm: CommodityType) {
        var taken = 0
        _state.update { st ->
            val updated = st.players.map { p ->
                if (p.id != 0 && (p.commodities[comm] ?: 0) > 0) {
                    taken += 1
                    p.copy(commodities = p.commodities + (comm to ((p.commodities[comm] ?: 1) - 1)))
                } else p
            }.toMutableList()
            val h = updated[0]
            updated[0] = h.copy(commodities = h.commodities + (comm to ((h.commodities[comm] ?: 0) + taken)))
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Trade Monopoly on ${comm.displayName}: collected $taken!", comm.glyph)
    }

    fun pickResourceMonopolyResource(res: ResourceType) {
        var taken = 0
        _state.update { st ->
            val updated = st.players.map { p ->
                if (p.id != 0) {
                    val give = minOf(2, p.res[res] ?: 0)
                    taken += give
                    p.copy(res = p.res + (res to ((p.res[res] ?: 0) - give)))
                } else p
            }.toMutableList()
            val h = updated[0]
            updated[0] = h.copy(res = h.res + (res to ((h.res[res] ?: 0) + taken)))
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        if (taken > 0) spawnCardDelta(res, taken, "+$taken MONO")
        addLog("Resource Monopoly on ${res.displayName}: collected $taken!", AncientGlyph.WHEAT_PLENTY)
    }

    fun pickSpyTarget(victimId: Int) {
        val s = _state.value
        val victim = s.players.getOrNull(victimId) ?: return
        val stealable = victim.progressCards.filter { !it.isVictoryPoint }
        if (stealable.isEmpty()) {
            _state.update { it.copy(activeModal = null) }
            return
        }
        val stolen = stealable.random()
        _state.update { st ->
            val v = st.players[victimId]
            val h = st.players[0]
            val vCards = v.progressCards.toMutableList().apply { remove(stolen) }
            val updated = st.players.toMutableList().apply {
                set(victimId, v.copy(progressCards = vCards))
                set(0, h.copy(progressCards = h.progressCards + stolen))
            }
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxDevCard()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Spy stole ${stolen.displayName} from ${victim.name}!", AncientGlyph.SCROLL)
    }

    fun pickMasterMerchantTarget(victimId: Int) {
        val s = _state.value
        val victim = s.players.getOrNull(victimId) ?: return
        var stolenCount = 0
        _state.update { st ->
            val v = st.players[victimId]
            val h = st.players[0]
            val vRes = v.res.toMutableMap()
            val hRes = h.res.toMutableMap()
            val vComm = v.commodities.toMutableMap()
            val hComm = h.commodities.toMutableMap()
            repeat(2) {
                val r = ResourceType.entries.filter { (vRes[it] ?: 0) > 0 }.maxByOrNull { vRes[it] ?: 0 }
                if (r != null) {
                    vRes[r] = (vRes[r] ?: 1) - 1
                    hRes[r] = (hRes[r] ?: 0) + 1
                    stolenCount++
                } else {
                    val c = CommodityType.entries.filter { (vComm[it] ?: 0) > 0 }.maxByOrNull { vComm[it] ?: 0 }
                    if (c != null) {
                        vComm[c] = (vComm[c] ?: 1) - 1
                        hComm[c] = (hComm[c] ?: 0) + 1
                        stolenCount++
                    }
                }
            }
            val updated = st.players.toMutableList().apply {
                set(victimId, v.copy(res = vRes, commodities = vComm))
                set(0, h.copy(res = hRes, commodities = hComm))
            }
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Master Merchant claimed $stolenCount cards from ${victim.name}!", AncientGlyph.BALANCE_SCALES)
    }

    fun confirmCommercialHarbor(victimId: Int, giveRes: ResourceType, takeComm: CommodityType) {
        val s = _state.value
        val h = s.players[0]
        val v = s.players.getOrNull(victimId) ?: return
        if ((h.res[giveRes] ?: 0) < 1 || (v.commodities[takeComm] ?: 0) < 1) return
        _state.update { st ->
            val p0 = st.players[0]
            val pv = st.players[victimId]
            val updated = st.players.toMutableList().apply {
                set(
                    0,
                    p0.copy(
                        res = p0.res + (giveRes to ((p0.res[giveRes] ?: 1) - 1)),
                        commodities = p0.commodities + (takeComm to ((p0.commodities[takeComm] ?: 0) + 1))
                    )
                )
                set(
                    victimId,
                    pv.copy(
                        res = pv.res + (giveRes to ((pv.res[giveRes] ?: 0) + 1)),
                        commodities = pv.commodities + (takeComm to ((pv.commodities[takeComm] ?: 1) - 1))
                    )
                )
            }
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxTradeComplete()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Commercial Harbor: gave 1 ${giveRes.displayName} to ${v.name} for 1 ${takeComm.displayName}!", AncientGlyph.HARBOR_PORT)
    }

    // =========================================================================
    // TURN FLOW & AI ENGINE
    // =========================================================================
    fun endTurnAction() {
        val s = _state.value
        val blockedModes = setOf(
            UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE, UiMode.PLACE_MERCHANT,
            UiMode.INVENTOR_PICK_HEX_1, UiMode.INVENTOR_PICK_HEX_2,
            UiMode.DIPLOMAT_REMOVE_ROAD, UiMode.INTRIGUE_REMOVE_KNIGHT, UiMode.DESERTER_PICK_KNIGHT
        )
        if (s.busy || s.phase != GamePhase.PLAY || !s.hasRolled || s.uiMode in blockedModes || s.freeRoadsLeft > 0) return
        SoundSynthesizer.sfxTurnEnd()
        emitHaptic(TactilePulse.STONE_TAP)
        advanceToNextTurn()
    }

    private fun advanceToNextTurn() {
        clearUndoHistory()
        val s = _state.value
        val currIdx = s.currentPlayer
        val currP = s.players[currIdx]
        val promotedPlayer = currP.copy(
            dev = currP.dev + currP.newDev,
            newDev = emptyList()
        )
        val order = s.turnOrder.ifEmpty { s.players.map { it.id } }
        val orderPos = order.indexOf(currIdx).let { if (it >= 0) it else 0 }
        val nextOrderPos = (orderPos + 1) % order.size
        val nextPlayer = order[nextOrderPos]
        val nextTurnNum = if (nextOrderPos == 0) s.turnNumber + 1 else s.turnNumber

        _state.update { st ->
            val newPlayers = st.players.toMutableList().apply { set(currIdx, promotedPlayer) }
            st.copy(
                players = newPlayers,
                currentPlayer = nextPlayer,
                turnNumber = nextTurnNum,
                hasRolled = false,
                devPlayedThisTurn = false,
                uiMode = UiMode.IDLE,
                shipMovedThisTurn = false,
                selectedMoveShipEdge = null,
                selectedKnightVertex = null,
                craneDiscountActive = false,
                medicineDiscountActive = false,
                smithUpgradesLeft = 0,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false
            )
        }
        addLog("--- ${_state.value.players[nextPlayer].name}'s Turn (T$nextTurnNum) ---")
        autoSaveNow()
        if (_state.value.players[nextPlayer].isHuman) {
            SoundSynthesizer.sfxYourTurnCue()
        } else {
            runAITurn()
        }
    }

    private fun aiBankTradeFor(pid: Int, targetCost: Map<ResourceType, Int>): Boolean {
        var playersList = _state.value.players.toMutableList()
        var ai = playersList[pid]
        val board = _state.value.board
        val buildings = _state.value.buildings
        val logs = mutableListOf<String>()

        for ((needRes, needQty) in targetCost) {
            while ((ai.res[needRes] ?: 0) < needQty) {
                var traded = false
                for (giveRes in ResourceType.entries) {
                    if (giveRes == needRes) continue
                    val rate = CatanRulesEngine.getTradeRate(pid, giveRes, board, buildings)
                    val reserve = targetCost[giveRes] ?: 0
                    if ((ai.res[giveRes] ?: 0) - reserve >= rate) {
                        val mutableRes = ai.res.toMutableMap()
                        mutableRes[giveRes] = (mutableRes[giveRes] ?: rate) - rate
                        mutableRes[needRes] = (mutableRes[needRes] ?: 0) + 1
                        ai = ai.copy(res = mutableRes)
                        playersList[pid] = ai
                        logs.add("${ai.name} traded $rate ${giveRes.displayName} → 1 ${needRes.displayName}.")
                        traded = true
                        break
                    }
                }
                if (!traded) {
                    _state.update { it.copy(players = playersList) }
                    logs.forEach { addLog(it) }
                    return false
                }
            }
        }
        _state.update { it.copy(players = playersList) }
        logs.forEach { addLog(it) }
        return CatanRulesEngine.canAfford(ai, targetCost)
    }

    private fun runAITurn() {
        activeTurnJob = try {
            viewModelScope.launch {
                val initial = _state.value
                if (initial.phase == GamePhase.GAMEOVER) return@launch
                _state.update { it.copy(busy = true) }

            try {
                val pid = _state.value.currentPlayer
                val aiName = _state.value.players[pid].name
                val difficulty = _state.value.activeAiDifficulty

                if (_state.value.phase == GamePhase.SETUP) {
                    delay(speedDelay(700))
                    val s1 = _state.value
                    val isRound2 = s1.setupIdx >= s1.players.size
                    val isCK = s1.board.expansionMode.hasCitiesAndKnights
                    val isSeafarers = s1.board.expansionMode.hasSeafarers
                    val expectedSettlements = (s1.setupIdx / s1.players.size) + 1
                    val existingAiSettlements = s1.buildings.entries.filter { it.value.owner == pid }.map { it.key }
                    val chosenV = if (existingAiSettlements.size >= expectedSettlements) {
                        s1.setupLastSettlement ?: existingAiSettlements.last()
                    } else {
                        val validV = CatanRulesEngine.getValidSettlementVertices(
                            pid, true, s1.board, s1.buildings, s1.roads, s1.ships, s1.knights
                        )
                        val pickedV = AiStrategyEngine.chooseSettlementVertex(
                            aiId = pid,
                            validVertices = validV,
                            isSetup = true,
                            difficulty = difficulty,
                            board = s1.board,
                            buildings = s1.buildings,
                            roads = s1.roads
                        )
                        val placeAsCity = isRound2 && isCK
                        placeSettlementInternal(pid, pickedV, isFree = true, asCity = placeAsCity)
                        if (isRound2) {
                            grantSecondSettlementResources(pid, pickedV)
                        }
                        addLog(if (placeAsCity) "$aiName founded a starting City." else "$aiName founded a settlement.")
                        pickedV
                    }

                    delay(speedDelay(650))
                    val s2 = _state.value
                    val validE = CatanRulesEngine.getValidRoadEdges(
                        pid, chosenV, s2.board, s2.buildings, s2.roads, s2.ships, s2.knights
                    )
                    val validShips = if (isSeafarers) {
                        ExpansionRulesEngine.getValidShipEdges(
                            pid, chosenV, s2.board, s2.buildings, s2.roads, s2.ships, s2.knights, s2.pirateHex
                        )
                    } else emptyList()

                    val preferShip = validShips.isNotEmpty() && (validE.isEmpty() || Random.nextFloat() < 0.35f)
                    if (preferShip) {
                        val chosenS = ExpansionAiEngine.chooseShipEdge(
                            aiId = pid,
                            validShipEdges = validShips,
                            difficulty = difficulty,
                            board = s2.board,
                            buildings = s2.buildings,
                            roads = s2.roads,
                            ships = s2.ships,
                            knights = s2.knights,
                            players = s2.players,
                            longestRoadOwner = s2.longestRoadOwner
                        )
                        placeShipInternal(pid, chosenS, isFree = true)
                    } else if (validE.isNotEmpty()) {
                        val chosenE = AiStrategyEngine.chooseRoadEdge(
                            aiId = pid,
                            validEdges = validE,
                            difficulty = difficulty,
                            board = s2.board,
                            buildings = s2.buildings,
                            roads = s2.roads,
                            players = s2.players,
                            longestRoadOwner = s2.longestRoadOwner
                        )
                        placeRoadInternal(pid, chosenE, isFree = true)
                    }
                    _state.update { it.copy(busy = false) }
                    advanceSetup()
                    return@launch
                }

                // Main Play Turn
                delay(speedDelay(550))
                val isSeafarers = _state.value.board.expansionMode.hasSeafarers
                val isCK = _state.value.board.expansionMode.hasCitiesAndKnights

                if (!_state.value.hasRolled) {
                    // 1. Pre-roll Base Knight evaluation (Base & Seafarers only)
                    val sPre = _state.value
                    if (!isCK) {
                        val aiPre = sPre.players[pid]
                        val knightIdx = aiPre.dev.indexOf(DevCardType.KNIGHT)
                        val playKnight = knightIdx != -1 &&
                            !sPre.devPlayedThisTurn &&
                            AiStrategyEngine.shouldPlayKnightPreRoll(
                                aiId = pid,
                                difficulty = difficulty,
                                robberHex = sPre.robberHex,
                                vpTarget = sPre.vpTarget,
                                board = sPre.board,
                                buildings = sPre.buildings,
                                players = sPre.players,
                                longestRoadOwner = sPre.longestRoadOwner,
                                largestArmyOwner = sPre.largestArmyOwner
                            )
                        if (playKnight) {
                            val newDev = aiPre.dev.toMutableList().apply { removeAt(knightIdx) }
                            _state.update { st ->
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, aiPre.copy(dev = newDev, knights = aiPre.knights + 1))
                                }
                                st.copy(players = newPlayers, devPlayedThisTurn = true)
                            }
                            updateAwardsAndCheckState()
                            addLog("$aiName played a Knight!", AncientGlyph.SWORD)
                            val sAfterKnight = _state.value
                            if (isSeafarers) {
                                val (movePirate, targetHex) = ExpansionAiEngine.chooseRobberOrPirateTarget(
                                    aiId = pid,
                                    robberHex = sAfterKnight.robberHex,
                                    pirateHex = sAfterKnight.pirateHex,
                                    vpTarget = sAfterKnight.vpTarget,
                                    difficulty = difficulty,
                                    board = sAfterKnight.board,
                                    buildings = sAfterKnight.buildings,
                                    ships = sAfterKnight.ships,
                                    players = sAfterKnight.players,
                                    longestRoadOwner = sAfterKnight.longestRoadOwner,
                                    largestArmyOwner = sAfterKnight.largestArmyOwner
                                )
                                if (movePirate) executePirateArrival(pid, targetHex)
                                else executeRobberArrival(pid, targetHex)
                            } else {
                                val targetHex = AiStrategyEngine.chooseRobberHex(
                                    aiId = pid,
                                    robberHex = sAfterKnight.robberHex,
                                    vpTarget = sAfterKnight.vpTarget,
                                    difficulty = difficulty,
                                    board = sAfterKnight.board,
                                    buildings = sAfterKnight.buildings,
                                    players = sAfterKnight.players,
                                    longestRoadOwner = sAfterKnight.longestRoadOwner,
                                    largestArmyOwner = sAfterKnight.largestArmyOwner
                                )
                                executeRobberArrival(pid, targetHex)
                            }
                            if (checkVictory()) return@launch
                        }
                    }

                    // 2. Roll Dice (+ Event Die in Cities & Knights)
                    val d1 = Random.nextInt(1, 7)
                    val d2 = Random.nextInt(1, 7)
                    val eventDie = if (isCK) ExpansionRulesEngine.rollEventDie() else null
                    _state.update { it.copy(hasRolled = true) }
                    animateDiceRoll(pid, d1, d2, eventDie)
                    if (eventDie != null) {
                        resolveEventDie(eventDie, d2)
                        if (checkVictory()) return@launch
                    }
                    if (d1 + d2 == 7) {
                        handleSevenRoll(pid)
                    } else {
                        produceResourcesForRoll(d1 + d2)
                    }
                    if (checkVictory()) return@launch
                }

                delay(speedDelay(650))

                // 3. Play Base Dev Cards OR C&K Progress Cards
                if (isCK) {
                    var playedCount = 0
                    while (playedCount < 2) {
                        val sProg = _state.value
                        val aiProg = sProg.players[pid]
                        val chosenCard = ExpansionAiEngine.chooseProgressCardToPlay(
                            ai = aiProg,
                            difficulty = difficulty,
                            board = sProg.board,
                            buildings = sProg.buildings,
                            roads = sProg.roads,
                            ships = sProg.ships,
                            knights = sProg.knights,
                            cityWalls = sProg.cityWalls,
                            players = sProg.players,
                            metropolises = sProg.metropolises,
                            merchant = sProg.merchant,
                            longestRoadOwner = sProg.longestRoadOwner,
                            largestArmyOwner = sProg.largestArmyOwner
                        ) ?: break
                        val cardIdx = aiProg.progressCards.indexOf(chosenCard)
                        if (cardIdx < 0) break
                        executeAiProgressCard(pid, cardIdx, chosenCard, difficulty)
                        playedCount++
                        if (checkVictory()) return@launch
                        delay(speedDelay(480))
                    }
                } else {
                    val sDev = _state.value
                    val aiDev = sDev.players[pid]
                    if (!sDev.devPlayedThisTurn) {
                        val yopIdx = aiDev.dev.indexOf(DevCardType.YEAR_OF_PLENTY)
                        val monoIdx = aiDev.dev.indexOf(DevCardType.MONOPOLY)
                        val rbIdx = aiDev.dev.indexOf(DevCardType.ROAD_BUILDING)

                        if (yopIdx != -1) {
                            val (r1, r2) = AiStrategyEngine.chooseYearOfPlentyResources(
                                ai = aiDev,
                                difficulty = difficulty,
                                board = sDev.board,
                                buildings = sDev.buildings,
                                roads = sDev.roads,
                                devDeckNotEmpty = sDev.devDeck.isNotEmpty()
                            )
                            val newDev = aiDev.dev.toMutableList().apply { removeAt(yopIdx) }
                            val newRes = aiDev.res.toMutableMap().apply {
                                put(r1, (get(r1) ?: 0) + 1)
                                put(r2, (get(r2) ?: 0) + 1)
                            }
                            _state.update { st ->
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, aiDev.copy(dev = newDev, res = newRes))
                                }
                                st.copy(players = newPlayers, devPlayedThisTurn = true)
                            }
                            addLog("$aiName played Year of Plenty.", AncientGlyph.WHEAT_PLENTY)
                        } else if (monoIdx != -1) {
                            val chosenMono = AiStrategyEngine.chooseMonopolyResource(
                                aiId = pid,
                                difficulty = difficulty,
                                players = sDev.players,
                                board = sDev.board,
                                buildings = sDev.buildings,
                                roads = sDev.roads,
                                devDeckNotEmpty = sDev.devDeck.isNotEmpty()
                            )
                            if (chosenMono != null) {
                                val newDev = aiDev.dev.toMutableList().apply { removeAt(monoIdx) }
                                var gained = 0
                                val humanLoss = sDev.players[0].res[chosenMono] ?: 0
                                _state.update { st ->
                                    val updatedPlayers = st.players.map { p ->
                                        if (p.id != pid) {
                                            val amt = p.res[chosenMono] ?: 0
                                            gained += amt
                                            p.copy(res = p.res + (chosenMono to 0))
                                        } else {
                                            p
                                        }
                                    }.toMutableList()
                                    val self = updatedPlayers[pid]
                                    updatedPlayers[pid] = self.copy(
                                        dev = newDev,
                                        res = self.res + (chosenMono to ((self.res[chosenMono] ?: 0) + gained))
                                    )
                                    st.copy(players = updatedPlayers, devPlayedThisTurn = true)
                                }
                                if (humanLoss > 0) {
                                    spawnCardDelta(chosenMono, -humanLoss, "-$humanLoss MONO")
                                }
                                addLog("$aiName played Monopoly on ${chosenMono.displayName} (+$gained)!", AncientGlyph.CROWN)
                            }
                        } else if (rbIdx != -1 && (aiDev.roadsLeft > 0 || (isSeafarers && aiDev.shipsLeft > 0))) {
                            val newDev = aiDev.dev.toMutableList().apply { removeAt(rbIdx) }
                            _state.update { st ->
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, aiDev.copy(dev = newDev))
                                }
                                st.copy(players = newPlayers, devPlayedThisTurn = true)
                            }
                            repeat(2) {
                                val stNow = _state.value
                                val ve = if (stNow.players[pid].roadsLeft > 0) {
                                    CatanRulesEngine.getValidRoadEdges(pid, null, stNow.board, stNow.buildings, stNow.roads, stNow.ships, stNow.knights)
                                } else emptyList()
                                val vs = if (isSeafarers && stNow.players[pid].shipsLeft > 0) {
                                    ExpansionRulesEngine.getValidShipEdges(pid, null, stNow.board, stNow.buildings, stNow.roads, stNow.ships, stNow.knights, stNow.pirateHex)
                                } else emptyList()
                                if (ve.isNotEmpty()) {
                                    val chosenE = AiStrategyEngine.chooseRoadEdge(
                                        aiId = pid,
                                        validEdges = ve,
                                        difficulty = difficulty,
                                        board = stNow.board,
                                        buildings = stNow.buildings,
                                        roads = stNow.roads,
                                        players = stNow.players,
                                        longestRoadOwner = stNow.longestRoadOwner
                                    )
                                    placeRoadInternal(pid, chosenE, isFree = true)
                                } else if (vs.isNotEmpty()) {
                                    val chosenS = ExpansionAiEngine.chooseShipEdge(
                                        aiId = pid,
                                        validShipEdges = vs,
                                        difficulty = difficulty,
                                        board = stNow.board,
                                        buildings = stNow.buildings,
                                        roads = stNow.roads,
                                        ships = stNow.ships,
                                        knights = stNow.knights,
                                        players = stNow.players,
                                        longestRoadOwner = stNow.longestRoadOwner
                                    )
                                    placeShipInternal(pid, chosenS, isFree = true)
                                }
                            }
                            addLog("$aiName played Road Building.", AncientGlyph.ROAD)
                        }
                        if (checkVictory()) return@launch
                    }
                }

                // 3.5 Open-Table AI Trade Phase (AI offers trades to the whole table and trades with other AIs or Human)
                val sTrade = _state.value
                val aiTrader = sTrade.players[pid]
                val tableOffer = if (AiStrategyEngine.shouldAttemptTableOffer(difficulty)) {
                    CatanRulesEngine.computeAiTurnTableOffer(
                        ai = aiTrader,
                        board = sTrade.board,
                        buildings = sTrade.buildings,
                        roads = sTrade.roads,
                        devDeckNotEmpty = !isCK && sTrade.devDeck.isNotEmpty()
                    )
                } else null
                if (tableOffer != null) {
                    val (proposerOffers, proposerRequests) = tableOffer
                    val otherAiPartner = CatanRulesEngine.evaluateOtherAiTableAcceptance(
                        proposerId = pid,
                        proposerOffers = proposerOffers,
                        proposerRequests = proposerRequests,
                        players = sTrade.players,
                        buildings = sTrade.buildings,
                        longestRoadOwner = sTrade.longestRoadOwner,
                        largestArmyOwner = sTrade.largestArmyOwner,
                        vpTarget = sTrade.vpTarget,
                        difficulty = difficulty
                    )
                    val humanCanAfford = CatanRulesEngine.canAfford(sTrade.players[0], proposerRequests)
                    val humanCanParticipate = humanCanAfford || sTrade.players[0].totalCards > 0

                    if (humanCanParticipate || otherAiPartner != null) {
                        val broadcast = RivalPersonaAiEngine.generateAiTurnTableTradeBroadcast(
                            broadcastId = animIdCounter++,
                            proposerId = pid,
                            proposerOffers = proposerOffers,
                            proposerRequests = proposerRequests,
                            aiAcceptorId = otherAiPartner?.id,
                            players = sTrade.players
                        )

                        val offerSummary = CatanRulesEngine.formatResourceBundle(proposerOffers)
                        val reqSummary = CatanRulesEngine.formatResourceBundle(proposerRequests)
                        addLog(
                            "${aiTrader.name} offers the table: $offerSummary <-> $reqSummary.",
                            AncientGlyph.PLAYER_TRADE
                        )

                        val humanDecision: HumanTableTradeDecision = if (humanCanParticipate) {
                            val deferred = CompletableDeferred<HumanTableTradeDecision>()
                            aiTableTradeDeferred = deferred
                            SoundSynthesizer.sfxIncomingTradeKnock()
                            _state.update {
                                it.copy(
                                    activeModal = ActiveModal.AiTableTradeOffer(broadcast),
                                    tradeFeedbackMsg = "",
                                    rivalTradeStatus = RivalTradeStatus.Idle
                                )
                            }
                            deferred.await()
                        } else {
                            HumanTableTradeDecision.PassToTable
                        }

                        if (humanDecision is HumanTableTradeDecision.PassToTable && otherAiPartner != null) {
                            val partnerId = otherAiPartner.id
                            _state.update { st ->
                                val proposerNow = st.players[pid]
                                val acceptorNow = st.players[partnerId]
                                if (CatanRulesEngine.canAfford(proposerNow, proposerOffers) &&
                                    CatanRulesEngine.canAfford(acceptorNow, proposerRequests)
                                ) {
                                    val pRes = proposerNow.res.toMutableMap()
                                    val aRes = acceptorNow.res.toMutableMap()
                                    proposerOffers.forEach { (r, qty) ->
                                        pRes[r] = ((pRes[r] ?: 0) - qty).coerceAtLeast(0)
                                        aRes[r] = (aRes[r] ?: 0) + qty
                                    }
                                    proposerRequests.forEach { (r, qty) ->
                                        pRes[r] = (pRes[r] ?: 0) + qty
                                        aRes[r] = ((aRes[r] ?: 0) - qty).coerceAtLeast(0)
                                    }
                                    val updatedPlayers = st.players.toMutableList().apply {
                                        set(pid, proposerNow.copy(res = pRes))
                                        set(partnerId, acceptorNow.copy(res = aRes))
                                    }
                                    st.copy(players = updatedPlayers)
                                } else {
                                    st
                                }
                            }
                            SoundSynthesizer.sfxTradeComplete(hushed = true)
                            pulseHudPlayer(pid)
                            pulseHudPlayer(partnerId)
                            addLog(
                                "Table trade sealed: ${otherAiPartner.name} accepted $aiName's offer ($offerSummary <-> $reqSummary)!",
                                AncientGlyph.PLAYER_TRADE
                            )
                            delay(speedDelay(600))
                        }
                    }
                }

                // 4. Build Loop (C&K Improvements & Knights -> Cities -> Settlements -> Ships/Roads -> Dev Cards)
                var acted = true
                var safety = 0
                val maxActions = AiStrategyEngine.maxBuildActionsPerTurn(difficulty) + if (isCK) 2 else 0
                while (acted && safety++ < maxActions) {
                    acted = false
                    val stLoop = _state.value
                    val aiLoop = stLoop.players[pid]

                    // 4a. Cities & Knights: City Improvement upgrade
                    val chosenTrack = if (isCK) {
                        ExpansionAiEngine.chooseCityImprovementTrack(
                            ai = aiLoop,
                            difficulty = difficulty,
                            buildings = stLoop.buildings,
                            metropolises = stLoop.metropolises,
                            craneDiscountActive = stLoop.craneDiscountActive
                        )
                    } else null

                    if (chosenTrack != null) {
                        val curLv = aiLoop.cityImprovements[chosenTrack] ?: 0
                        val newLv = curLv + 1
                        val cost = ExpansionRulesEngine.getImprovementCost(curLv, stLoop.craneDiscountActive)
                        val prevHolder = stLoop.metropolises[chosenTrack]?.ownerId
                        var newMetro: MetropolisClaim? = null
                        _state.update { st ->
                            val p = st.players[pid]
                            val newComm = p.commodities + (chosenTrack.commodity to ((p.commodities[chosenTrack.commodity] ?: 0) - cost).coerceAtLeast(0))
                            val newImp = p.cityImprovements + (chosenTrack to newLv)
                            val newPlayers = st.players.toMutableList().apply {
                                set(pid, p.copy(commodities = newComm, cityImprovements = newImp))
                            }
                            val claimed = ExpansionRulesEngine.evaluateMetropolisClaim(
                                chosenTrack, pid, newLv, newPlayers, st.buildings, st.metropolises
                            )
                            newMetro = claimed
                            val updatedMetros = if (claimed != null) st.metropolises + (chosenTrack to claimed) else st.metropolises
                            st.copy(players = newPlayers, metropolises = updatedMetros, craneDiscountActive = false)
                        }
                        SoundSynthesizer.sfxCityImprovement(hushed = true)
                        addLog("$aiName upgraded ${chosenTrack.displayName} City Improvement to Lv $newLv!", chosenTrack.glyph)
                        if (newMetro != null) {
                            addLog("$aiName founded the ${chosenTrack.displayName} Metropolis (+2 VP)!", AncientGlyph.METROPOLIS)
                            triggerAwardClaimAnimation(AwardType.METROPOLIS, pid, prevHolder, newLv)
                        }
                        acted = true
                    }

                    // 4b. Cities & Knights: Barbarian defense (Activate / Recruit / Promote Knights)
                    if (!acted && isCK) {
                        val needDefense = ExpansionAiEngine.shouldPrioritizeBarbarianDefense(
                            aiId = pid,
                            difficulty = difficulty,
                            barbarianPosition = stLoop.barbarianPosition,
                            buildings = stLoop.buildings,
                            knights = stLoop.knights,
                            metropolises = stLoop.metropolises
                        )
                        val inactiveOwn = stLoop.knights.entries.firstOrNull { it.value.owner == pid && !it.value.isActive }
                        val promotableOwn = stLoop.knights.entries.firstOrNull {
                            ExpansionRulesEngine.canPromoteKnight(it.key, pid, aiLoop, stLoop.knights, stLoop.turnNumber)
                        }
                        val validKnightV = ExpansionRulesEngine.getValidKnightPlacementVertices(
                            pid, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                        )

                        if (inactiveOwn != null && (needDefense || aiLoop.totalCards >= 5) &&
                            CatanRulesEngine.canAfford(aiLoop, BUILD_COST_ACTIVATE_KNIGHT)
                        ) {
                            _state.update { st ->
                                val p = st.players[pid]
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_ACTIVATE_KNIGHT)))
                                }
                                st.copy(
                                    players = newPlayers,
                                    knights = st.knights + (inactiveOwn.key to inactiveOwn.value.copy(isActive = true))
                                )
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_FLIP, vertexId = inactiveOwn.key, ownerId = pid, durationMs = 280)
                            SoundSynthesizer.sfxKnightFlip(hushed = true)
                            addLog("$aiName activated a ${inactiveOwn.value.tierName} Knight!", AncientGlyph.SHIELD)
                            acted = true
                        } else if (needDefense && validKnightV.isNotEmpty() &&
                            ExpansionRulesEngine.canRecruitBasicKnight(pid, stLoop.knights) &&
                            CatanRulesEngine.canAfford(aiLoop, BUILD_COST_KNIGHT)
                        ) {
                            val kv = ExpansionAiEngine.chooseKnightPlacementVertex(
                                aiId = pid,
                                validVertices = validKnightV,
                                robberHex = stLoop.robberHex,
                                board = stLoop.board,
                                buildings = stLoop.buildings
                            )
                            _state.update { st ->
                                val p = st.players[pid]
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_KNIGHT)))
                                }
                                st.copy(
                                    players = newPlayers,
                                    knights = st.knights + (kv to KnightPiece(owner = pid, strength = 1, isActive = false, actedTurn = st.turnNumber))
                                )
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = kv, ownerId = pid, durationMs = 290)
                            SoundSynthesizer.sfxKnightAction(hushed = true)
                            addLog("$aiName recruited a Basic Knight.", AncientGlyph.HELMET)
                            acted = true
                        } else if (needDefense && promotableOwn != null &&
                            CatanRulesEngine.canAfford(aiLoop, BUILD_COST_KNIGHT)
                        ) {
                            val promoted = promotableOwn.value.copy(
                                strength = promotableOwn.value.strength + 1,
                                actedTurn = stLoop.turnNumber
                            )
                            _state.update { st ->
                                val p = st.players[pid]
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_KNIGHT)))
                                }
                                st.copy(players = newPlayers, knights = st.knights + (promotableOwn.key to promoted))
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = promotableOwn.key, ownerId = pid, durationMs = 290)
                            SoundSynthesizer.sfxKnightAction(hushed = true)
                            addLog("$aiName promoted a Knight to ${promoted.tierName}!", AncientGlyph.HELMET)
                            acted = true
                        }
                    }

                    // 4c. Cities & Knights: City Wall
                    if (!acted && isCK) {
                        val wallVerts = ExpansionRulesEngine.getValidCityWallVertices(pid, stLoop.buildings, stLoop.cityWalls)
                        val freeWall = stLoop.engineerFreeWallActive
                        if (wallVerts.isNotEmpty() &&
                            (freeWall || (aiLoop.totalCards >= 6 && CatanRulesEngine.canAfford(aiLoop, BUILD_COST_CITY_WALL)))
                        ) {
                            val wv = wallVerts.first()
                            _state.update { st ->
                                val p = st.players[pid]
                                val newRes = if (freeWall) p.res else CatanRulesEngine.spendResources(p.res, BUILD_COST_CITY_WALL)
                                val newPlayers = st.players.toMutableList().apply { set(pid, p.copy(res = newRes)) }
                                st.copy(
                                    players = newPlayers,
                                    cityWalls = st.cityWalls + wv,
                                    engineerFreeWallActive = false
                                )
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.CITY_WALL_DROP, vertexId = wv, ownerId = pid, durationMs = 310)
                            SoundSynthesizer.sfxBuildCity(hushed = true)
                            addLog("$aiName fortified a City with a City Wall.", AncientGlyph.CITY_WALL)
                            acted = true
                        }
                    }

                    // 4d. City Upgrade
                    if (!acted) {
                        val validCities = if (aiLoop.citiesLeft > 0) {
                            CatanRulesEngine.getValidCityVertices(pid, stLoop.buildings)
                        } else emptyList()
                        val cityCost = if (stLoop.medicineDiscountActive) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY

                        if (validCities.isNotEmpty() &&
                            (CatanRulesEngine.canAfford(aiLoop, cityCost) ||
                                (AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = true) &&
                                    aiBankTradeFor(pid, cityCost)))
                        ) {
                            val bestCityV = AiStrategyEngine.chooseCityVertex(
                                aiId = pid,
                                validCities = validCities,
                                difficulty = difficulty,
                                board = stLoop.board,
                                buildings = stLoop.buildings
                            )
                            placeCityInternal(pid, bestCityV)
                            addLog("$aiName upgraded a Settlement to a City!", AncientGlyph.CITY)
                            acted = true
                        }
                    }

                    // 4e. Settlement
                    if (!acted) {
                        val validSet = if (aiLoop.settlementsLeft > 0) {
                            CatanRulesEngine.getValidSettlementVertices(
                                pid, false, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                            )
                        } else emptyList()

                        if (validSet.isNotEmpty() &&
                            (CatanRulesEngine.canAfford(aiLoop, BUILD_COST_SETTLEMENT) ||
                                (AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = true) &&
                                    aiBankTradeFor(pid, BUILD_COST_SETTLEMENT)))
                        ) {
                            val bestSetV = AiStrategyEngine.chooseSettlementVertex(
                                aiId = pid,
                                validVertices = validSet,
                                isSetup = false,
                                difficulty = difficulty,
                                board = stLoop.board,
                                buildings = stLoop.buildings,
                                roads = stLoop.roads
                            )
                            placeSettlementInternal(pid, bestSetV, isFree = false)
                            addLog("$aiName built a Settlement!", AncientGlyph.SETTLEMENT)
                            acted = true
                        }
                    }

                    // 4f. Seafarers Ship
                    if (!acted && isSeafarers && aiLoop.shipsLeft > 0) {
                        val validShips = ExpansionRulesEngine.getValidShipEdges(
                            pid, null, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights, stLoop.pirateHex
                        )
                        if (validShips.isNotEmpty() &&
                            (CatanRulesEngine.canAfford(aiLoop, BUILD_COST_SHIP) ||
                                (AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = false) &&
                                    aiBankTradeFor(pid, BUILD_COST_SHIP)))
                        ) {
                            val bestShipE = ExpansionAiEngine.chooseShipEdge(
                                aiId = pid,
                                validShipEdges = validShips,
                                difficulty = difficulty,
                                board = stLoop.board,
                                buildings = stLoop.buildings,
                                roads = stLoop.roads,
                                ships = stLoop.ships,
                                knights = stLoop.knights,
                                players = stLoop.players,
                                longestRoadOwner = stLoop.longestRoadOwner
                            )
                            placeShipInternal(pid, bestShipE, isFree = false)
                            addLog("$aiName launched a Ship.", AncientGlyph.SHIP)
                            acted = true
                        }
                    }

                    // 4g. Road
                    if (!acted && aiLoop.roadsLeft > 0) {
                        val validRoads = CatanRulesEngine.getValidRoadEdges(
                            pid, null, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                        )
                        val validSetCount = CatanRulesEngine.getValidSettlementVertices(
                            pid, false, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                        ).size
                        val wantRoad = validRoads.isNotEmpty() && (
                            validSetCount == 0 ||
                                aiLoop.longestRoadLen >= 3 ||
                                (difficulty == AiDifficulty.MASTER && aiLoop.totalCards >= 8)
                            )
                        if (wantRoad &&
                            (CatanRulesEngine.canAfford(aiLoop, BUILD_COST_ROAD) ||
                                (AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = false) &&
                                    aiBankTradeFor(pid, BUILD_COST_ROAD)))
                        ) {
                            val bestRoadE = AiStrategyEngine.chooseRoadEdge(
                                aiId = pid,
                                validEdges = validRoads,
                                difficulty = difficulty,
                                board = stLoop.board,
                                buildings = stLoop.buildings,
                                roads = stLoop.roads,
                                players = stLoop.players,
                                longestRoadOwner = stLoop.longestRoadOwner
                            )
                            placeRoadInternal(pid, bestRoadE, isFree = false)
                            addLog("$aiName built a Road.", AncientGlyph.ROAD)
                            acted = true
                        }
                    }

                    // 4h. Base Development Card (non-C&K only)
                    if (!acted && !isCK && stLoop.devDeck.isNotEmpty() &&
                        (CatanRulesEngine.canAfford(_state.value.players[pid], BUILD_COST_DEV) ||
                            (AiStrategyEngine.shouldBuyDevWithBankTrade(
                                difficulty = difficulty,
                                ai = _state.value.players[pid],
                                largestArmyOwner = stLoop.largestArmyOwner
                            ) && aiBankTradeFor(pid, BUILD_COST_DEV)))
                    ) {
                        _state.update { st ->
                            val pNow = st.players[pid]
                            val drawn = st.devDeck.last()
                            val newRes = CatanRulesEngine.spendResources(pNow.res, BUILD_COST_DEV)
                            val newPlayers = st.players.toMutableList().apply {
                                set(pid, pNow.copy(res = newRes, newDev = pNow.newDev + drawn))
                            }
                            st.copy(players = newPlayers, devDeck = st.devDeck.dropLast(1))
                        }
                        SoundSynthesizer.sfxDevCard(hushed = true)
                        addLog("$aiName bought a Development Card.", AncientGlyph.SCROLL)
                        acted = true
                    }

                    if (acted) {
                        if (checkVictory()) return@launch
                        delay(speedDelay(620))
                    }
                }

                _state.update { it.copy(busy = false) }
                advanceToNextTurn()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _state.update { it.copy(busy = false) }
                if (_state.value.isInGame && _state.value.phase == GamePhase.PLAY) {
                    advanceToNextTurn()
                }
            }
            }
        } catch (_: IllegalStateException) {
            // Safe no-op when Dispatchers.Main is uninitialized in pure JVM unit tests
            null
        }
    }

    private suspend fun executeAiProgressCard(
        pid: Int,
        cardIdx: Int,
        card: ProgressCardType,
        difficulty: AiDifficulty
    ) {
        val s = _state.value
        val ai = s.players[pid]
        val newHand = ai.progressCards.toMutableList().apply { removeAt(cardIdx) }
        _state.update { st ->
            val p = st.players[pid]
            val updated = st.players.toMutableList().apply { set(pid, p.copy(progressCards = newHand)) }
            st.copy(players = updated)
        }
        SoundSynthesizer.sfxDevCard(hushed = true)
        addLog("${ai.name} played ${card.displayName} (${card.deck.displayName})!", card.glyph)

        when (card) {
            ProgressCardType.IRRIGATION -> {
                val fields = s.board.hexes.count { h ->
                    h.terrain == TerrainType.FIELDS && h.vertices.any { s.buildings[it]?.owner == pid }
                }
                if (fields > 0) {
                    _state.update { st ->
                        val p = st.players[pid]
                        val updated = st.players.toMutableList().apply {
                            set(pid, p.copy(res = p.res + (ResourceType.GRAIN to ((p.res[ResourceType.GRAIN] ?: 0) + fields * 2))))
                        }
                        st.copy(players = updated)
                    }
                }
            }
            ProgressCardType.MINING -> {
                val mtns = s.board.hexes.count { h ->
                    h.terrain == TerrainType.MOUNTAINS && h.vertices.any { s.buildings[it]?.owner == pid }
                }
                if (mtns > 0) {
                    _state.update { st ->
                        val p = st.players[pid]
                        val updated = st.players.toMutableList().apply {
                            set(pid, p.copy(res = p.res + (ResourceType.ORE to ((p.res[ResourceType.ORE] ?: 0) + mtns * 2))))
                        }
                        st.copy(players = updated)
                    }
                }
            }
            ProgressCardType.WARLORD -> {
                _state.update { st ->
                    val activated = st.knights.mapValues { (_, k) ->
                        if (k.owner == pid) k.copy(isActive = true) else k
                    }
                    st.copy(knights = activated)
                }
                SoundSynthesizer.sfxKnightFlip(hushed = true)
            }
            ProgressCardType.ENGINEER -> {
                _state.update { it.copy(engineerFreeWallActive = true) }
            }
            ProgressCardType.CRANE -> {
                _state.update { it.copy(craneDiscountActive = true) }
            }
            ProgressCardType.MEDICINE -> {
                _state.update { it.copy(medicineDiscountActive = true) }
            }
            ProgressCardType.MERCHANT -> {
                val validHexes = ExpansionRulesEngine.getValidMerchantHexes(pid, s.board, s.buildings)
                val bestHex = validHexes.maxByOrNull { hid -> PIPS[s.board.hexes[hid].number] ?: 0 }
                if (bestHex != null) {
                    _state.update { it.copy(merchant = MerchantPiece(ownerId = pid, hexId = bestHex)) }
                }
            }
            ProgressCardType.SMITH -> {
                repeat(2) {
                    val cur = _state.value
                    val promotable = cur.knights.entries.firstOrNull {
                        ExpansionRulesEngine.canPromoteKnight(it.key, pid, cur.players[pid], cur.knights, cur.turnNumber, ignoreTurnLimit = true)
                    }
                    if (promotable != null) {
                        _state.update { st ->
                            st.copy(knights = st.knights + (promotable.key to promotable.value.copy(strength = promotable.value.strength + 1)))
                        }
                    }
                }
                SoundSynthesizer.sfxKnightAction(hushed = true)
            }
            ProgressCardType.ROAD_BUILDING -> {
                repeat(2) {
                    val cur = _state.value
                    val ve = if (cur.players[pid].roadsLeft > 0) {
                        CatanRulesEngine.getValidRoadEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights)
                    } else emptyList()
                    if (ve.isNotEmpty()) {
                        val chosenE = AiStrategyEngine.chooseRoadEdge(
                            pid, ve, difficulty, cur.board, cur.buildings, cur.roads, cur.players, cur.longestRoadOwner
                        )
                        placeRoadInternal(pid, chosenE, isFree = true)
                    }
                }
            }
            ProgressCardType.RESOURCE_MONOPOLY -> {
                val targetRes = ExpansionAiEngine.chooseBestResourceMonopoly(pid, s.players)
                var gained = 0
                _state.update { st ->
                    val updated = st.players.map { p ->
                        if (p.id != pid) {
                            val give = minOf(2, p.res[targetRes] ?: 0)
                            gained += give
                            p.copy(res = p.res + (targetRes to ((p.res[targetRes] ?: 0) - give)))
                        } else p
                    }.toMutableList()
                    val self = updated[pid]
                    updated[pid] = self.copy(res = self.res + (targetRes to ((self.res[targetRes] ?: 0) + gained)))
                    st.copy(players = updated)
                }
            }
            ProgressCardType.TRADE_MONOPOLY -> {
                val targetComm = ExpansionAiEngine.chooseBestCommodityMonopoly(pid, s.players)
                var gained = 0
                _state.update { st ->
                    val updated = st.players.map { p ->
                        if (p.id != pid) {
                            val give = minOf(1, p.commodities[targetComm] ?: 0)
                            gained += give
                            p.copy(commodities = p.commodities + (targetComm to ((p.commodities[targetComm] ?: 0) - give)))
                        } else p
                    }.toMutableList()
                    val self = updated[pid]
                    updated[pid] = self.copy(commodities = self.commodities + (targetComm to ((self.commodities[targetComm] ?: 0) + gained)))
                    st.copy(players = updated)
                }
            }
            ProgressCardType.BISHOP -> {
                val cur = _state.value
                val targetHex = AiStrategyEngine.chooseRobberHex(
                    pid, cur.robberHex, cur.vpTarget, difficulty, cur.board, cur.buildings, cur.players, cur.longestRoadOwner, cur.largestArmyOwner
                )
                executeRobberArrival(pid, targetHex, stealFromAll = true)
            }
            ProgressCardType.SABOTEUR -> {
                val cur = _state.value
                val selfVp = ExpansionRulesEngine.calcTotalVP(
                    pid = pid,
                    includeSecret = false,
                    players = cur.players,
                    buildings = cur.buildings,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant
                )
                _state.update { st ->
                    val updated = st.players.map { p ->
                        val pVp = ExpansionRulesEngine.calcTotalVP(
                            pid = p.id,
                            includeSecret = false,
                            players = st.players,
                            buildings = st.buildings,
                            longestRoadOwner = st.longestRoadOwner,
                            largestArmyOwner = st.largestArmyOwner,
                            metropolises = st.metropolises,
                            merchant = st.merchant
                        )
                        if (p.id != pid && pVp >= selfVp && p.totalCards > 1) {
                            var drop = p.totalCards / 2
                            val resM = p.res.toMutableMap()
                            val commM = p.commodities.toMutableMap()
                            while (drop > 0) {
                                val r = resM.entries.filter { it.value > 0 }.maxByOrNull { it.value }?.key
                                if (r != null) {
                                    resM[r] = (resM[r] ?: 1) - 1
                                    drop--
                                } else {
                                    val c = commM.entries.filter { it.value > 0 }.maxByOrNull { it.value }?.key ?: break
                                    commM[c] = (commM[c] ?: 1) - 1
                                    drop--
                                }
                            }
                            p.copy(res = resM, commodities = commM)
                        } else p
                    }
                    st.copy(players = updated)
                }
            }
            ProgressCardType.DIPLOMAT -> {
                val cur = _state.value
                val targets = ExpansionRulesEngine.getRemovableDiplomatRoads(cur.board, cur.buildings, cur.roads)
                val oppRoad = targets.firstOrNull { cur.roads[it] != pid }
                if (oppRoad != null) {
                    val owner = cur.roads[oppRoad]!!
                    _state.update { st ->
                        val p = st.players[owner]
                        val updated = st.players.toMutableList().apply { set(owner, p.copy(roadsLeft = p.roadsLeft + 1)) }
                        st.copy(roads = st.roads - oppRoad, players = updated)
                    }
                    updateAwardsAndCheckState()
                }
            }
            ProgressCardType.INTRIGUE -> {
                val cur = _state.value
                val targets = ExpansionRulesEngine.getIntrigueTargetKnights(pid, cur.board, cur.roads, cur.knights)
                val targetV = targets.firstOrNull()
                if (targetV != null) {
                    _state.update { st -> st.copy(knights = st.knights - targetV) }
                }
            }
            ProgressCardType.DESERTER -> {
                val cur = _state.value
                val targets = ExpansionRulesEngine.getDeserterTargetKnights(pid, cur.knights)
                val targetV = targets.maxByOrNull { cur.knights[it]?.strength ?: 0 }
                if (targetV != null) {
                    val victimK = cur.knights[targetV]!!
                    _state.update { st -> st.copy(knights = st.knights - targetV) }
                    val placeSpots = ExpansionRulesEngine.getValidKnightPlacementVertices(
                        pid, cur.board, cur.buildings, cur.roads, cur.ships, _state.value.knights
                    )
                    if (placeSpots.isNotEmpty()) {
                        val dest = placeSpots.first()
                        _state.update { st ->
                            st.copy(knights = st.knights + (dest to victimK.copy(owner = pid, actedTurn = st.turnNumber)))
                        }
                    }
                }
            }
            else -> {
                // SPY, MASTER_MERCHANT, COMMERCIAL_HARBOR, MERCHANT_FLEET, INVENTOR, ALCHEMIST: safe no-op fallback if selected
            }
        }
    }
}
