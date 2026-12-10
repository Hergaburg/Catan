package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynthesizer
import com.example.data.LocalCareerStatsStore
import com.example.data.LocalSaveStore
import com.example.domain.AiPlannedAction
import com.example.domain.AiStrategyEngine
import com.example.domain.AiTacticalContext
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionAiEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.RivalPersonaAiEngine
import com.example.domain.TradersRulesEngine
import com.example.domain.TurnTimerRules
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
import com.example.model.BoardInspectTarget
import com.example.model.BoardMode
import com.example.model.BoardPieceAnim
import com.example.model.BoardPieceAnimKind
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CardDeltaPop
import com.example.model.CareerStats
import com.example.model.CityImprovementTrack
import com.example.model.CommodityDeltaPop
import com.example.model.CommodityType
import com.example.model.DEFAULT_AI_NAMES
import com.example.model.DevCardType
import com.example.model.DiceOverlayState
import com.example.model.DiceRollRecord
import com.example.model.DiscardFanAnim
import com.example.model.EdgeTerrain
import com.example.model.EventCard
import com.example.model.EventCardKind
import com.example.model.EventCardOverlayState
import com.example.model.EventDieFace
import com.example.model.ExpansionMode
import com.example.model.FishActionType
import com.example.model.FlyingResourceCardAnim
import com.example.model.FlyingStealCardAnim
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HudVpDeltaPop
import com.example.model.HumanTradeDecision
import com.example.model.HumanTradeOffer
import com.example.model.KnightPiece
import com.example.model.LanSessionUiState
import com.example.model.LanStatus
import com.example.model.LogEntry
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.OpponentCardAlertState
import com.example.model.PIPS
import com.example.model.PassAndPlayHandoff
import com.example.model.PlayMode
import com.example.model.PlayerHarvestSummary
import com.example.model.PlayerMatchStats
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardRevealState
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.RivalTradeStatus
import com.example.model.RobberFlightAnim
import com.example.model.RobberLandingShockwave
import com.example.model.RollHarvestBannerState
import com.example.model.RolledHexHighlight
import com.example.model.SaveSlotSummary
import com.example.model.SeafarersScenario
import com.example.model.SeatConfig
import com.example.model.ShipPiece
import com.example.model.TableTradeRoundResult
import com.example.model.TerrainType
import com.example.model.TimerKind
import com.example.model.TokenColor
import com.example.model.TradersVariantConfig
import com.example.model.TurnTimerPreset
import com.example.model.TurnTimerState
import com.example.model.UiMode
import com.example.model.defaultSeatConfigs
import com.example.network.LanLobbySnapshot
import com.example.network.LanNsdDiscovery
import com.example.network.LanProtocol
import com.example.network.LanSessionCallbacks
import com.example.network.LanSessionManager
import com.example.ui.haptics.HapticPulseEvent
import com.example.ui.haptics.TactilePulse
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
    val soundVolume: Float = 1.0f,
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
    val setupRouteIsShip: Boolean = false,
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
    val commodityDeltaPops: List<CommodityDeltaPop> = emptyList(),
    val rollHarvestBanner: RollHarvestBannerState? = null,
    val harvestGlowResources: Map<ResourceType, Int> = emptyMap(),
    val harvestGlowCommodities: Map<CommodityType, Int> = emptyMap(),
    val hudPulsePlayerId: Int? = null,
    val awardClaimAnim: AwardClaimAnim? = null,
    val highlightedRoadEdges: Set<Int> = emptySet(),
    val highlightedArmyOwner: Int? = null,
    val hudVpDeltaPops: List<HudVpDeltaPop> = emptyList(),
    val canUndo: Boolean = false,
    val undoCount: Int = 0,
    val lastUndoLabel: String? = null,
    val progressCardReveal: ProgressCardRevealState? = null,
    val opponentCardAlert: OpponentCardAlertState? = null,
    val recentRolls: List<DiceRollRecord> = emptyList(),
    val rollCounts: Map<Int, Int> = emptyMap(),
    val hapticEvent: HapticPulseEvent? = null,
    // Open-table AI trade negotiation state
    val rivalTradeStatus: RivalTradeStatus = RivalTradeStatus.Idle,
    val pendingAiTradeOffer: AiTableTradeBroadcast? = null,
    val aiTradeOffersMuted: Boolean = false,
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
    val firstBarbarianAttackResolved: Boolean = false,
    val lastEventDie: EventDieFace? = null,
    val lastRedDie: Int? = null,
    val knights: Map<Int, KnightPiece> = emptyMap(),
    val cityWalls: Set<Int> = emptySet(),
    val metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
    val merchant: MerchantPiece? = null,
    val progressDecks: Map<ProgressCardDeck, List<ProgressCardType>> = emptyMap(),
    val selectedKnightVertex: Int? = null,
    val highlightedKnightVertex: Int? = null,
    val craneDiscountActive: Boolean = false,
    val medicineDiscountActive: Boolean = false,
    val smithUpgradesLeft: Int = 0,
    val alchemistOverride: Pair<Int, Int>? = null,
    val inventorFirstHexId: Int? = null,
    val bishopMoveActive: Boolean = false,
    val engineerFreeWallActive: Boolean = false,
    // Multiplayer & Token Color state
    val playMode: PlayMode = PlayMode.SOLO,
    val seatConfigs: List<SeatConfig> = defaultSeatConfigs(4, PlayMode.SOLO),
    val viewingPlayerId: Int = 0,
    val handoffCurtain: PassAndPlayHandoff? = null,
    val pendingHumanDiscards: Map<Int, Int> = emptyMap(),
    val pendingHumanGoldPicks: Map<Int, Int> = emptyMap(),
    val pendingHumanPillage: Map<Int, List<Int>> = emptyMap(),
    val pendingBarbarianDeckPicks: Map<Int, ActiveModal.BarbarianRewardDeckPicker> = emptyMap(),
    val pendingProgressCardDiscards: Map<Int, ProgressCardType?> = emptyMap(),
    val activeHumanTradeOffer: HumanTradeOffer? = null,
    val lanState: LanSessionUiState = LanSessionUiState(),
    val turnTimerPreset: TurnTimerPreset = TurnTimerPreset.OFF,
    val turnTimer: TurnTimerState = TurnTimerState(),
    // Traders & Barbarians modular variants state
    val tradersConfig: TradersVariantConfig = TradersVariantConfig(),
    val harbormasterOwner: Int? = null,
    val eventDeck: List<EventCard> = emptyList(),
    val activeEventOverlay: EventCardOverlayState? = null,
    val epidemicActiveThisRoll: Boolean = false,
    val damagedRoads: Set<Int> = emptySet(),
    val pendingEarthquakePlayers: List<Int> = emptyList(),
    val fishPool: List<Int> = emptyList(),
    val oldBootHolderId: Int? = null,
    val freeShipsFishLeft: Int = 0,
    // Match telemetry, local career stats, setup preview & idle board inspection
    val playerMatchStats: Map<Int, PlayerMatchStats> = emptyMap(),
    val careerStats: CareerStats = CareerStats(),
    val previewedVertexId: Int? = null,
    val inspectTarget: BoardInspectTarget? = null,
    val spotlightPlayerId: Int? = null
) {
    val isRobberLockedOut: Boolean
        get() = board.expansionMode.hasCitiesAndKnights && !firstBarbarianAttackResolved

    val localSeatId: Int
        get() = when {
            playMode.isLan -> lanState.localSeatId
            else -> viewingPlayerId
        }

    val isLocalPlayersTurn: Boolean
        get() = players.getOrNull(currentPlayer)?.isHuman == true &&
            when (playMode) {
                PlayMode.SOLO -> currentPlayer == 0
                PlayMode.PASS_AND_PLAY -> handoffCurtain == null && currentPlayer == viewingPlayerId
                PlayMode.LAN_HOST, PlayMode.LAN_CLIENT -> currentPlayer == lanState.localSeatId
            }
}

class GameViewModel : ViewModel() {

    private data class UndoSnapshot(
        val actionLabel: String,
        val board: GameBoard,
        val players: List<PlayerState>,
        val roads: Map<Int, Int>,
        val buildings: Map<Int, Building>,
        val ships: Map<Int, ShipPiece>,
        val knights: Map<Int, KnightPiece>,
        val cityWalls: Set<Int>,
        val metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        val merchant: MerchantPiece?,
        val robberHex: Int,
        val pirateHex: Int?,
        val devDeck: List<DevCardType>,
        val progressDecks: Map<ProgressCardDeck, List<ProgressCardType>>,
        val longestRoadOwner: Int?,
        val largestArmyOwner: Int?,
        val setupLastSettlement: Int?,
        val setupRouteIsShip: Boolean,
        val freeRoadsLeft: Int,
        val devPlayedThisTurn: Boolean,
        val shipMovedThisTurn: Boolean,
        val selectedMoveShipEdge: Int?,
        val selectedKnightVertex: Int?,
        val craneDiscountActive: Boolean,
        val medicineDiscountActive: Boolean,
        val smithUpgradesLeft: Int,
        val alchemistOverride: Pair<Int, Int>?,
        val inventorFirstHexId: Int?,
        val bishopMoveActive: Boolean,
        val engineerFreeWallActive: Boolean,
        val harbormasterOwner: Int?,
        val damagedRoads: Set<Int>,
        val fishPool: List<Int>,
        val oldBootHolderId: Int?,
        val freeShipsFishLeft: Int,
        val restoreUiMode: UiMode
    )

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var saveStore: LocalSaveStore? = null
    private var careerStatsStore: LocalCareerStatsStore? = null
    private var matchCareerRecorded: Boolean = false
    private var attachedSaveDirPath: String? = null
    private var discardDeferred: CompletableDeferred<Unit>? = null
    private var stealDeferred: CompletableDeferred<Int>? = null
    private var aiTableTradeDeferred: CompletableDeferred<HumanTableTradeDecision>? = null
    private var aiMultiTableTradeDeferred: CompletableDeferred<HumanTradeOffer>? = null
    private var goldPickDeferred: CompletableDeferred<Unit>? = null
    private var pillageDeferred: CompletableDeferred<Int>? = null
    private var barbarianDeckPickDeferred: CompletableDeferred<ProgressCardDeck>? = null
    private var progressDiscardDeferred: CompletableDeferred<Unit>? = null
    private var opponentCardAlertDeferred: CompletableDeferred<Unit>? = null
    private var multiHumanWaitDeferred: CompletableDeferred<Unit>? = null
    private var earthquakeDeferred: CompletableDeferred<Unit>? = null
    private var activeTurnJob: Job? = null
    private val undoStack = ArrayDeque<UndoSnapshot>()
    private var animIdCounter = 1L
    private var humanTradeIdCounter = 1

    // LAN networking state
    private var lanAppContext: Context? = null
    private var lanNsdDiscovery: LanNsdDiscovery? = null
    private val lanSeatTokensBySeat = mutableMapOf<Int, String>()
    private val lanTokenToSeat = mutableMapOf<String, Int>()
    private val lanOriginalHumanNames = mutableMapOf<Int, String>()
    private val lanSessionManager: LanSessionManager by lazy {
        LanSessionManager(createLanCallbacks())
    }
    private var lastBroadcastFingerprint: Int = 0

    // Dynamic multiplayer turn/trade/prompt timer state
    private var userSetTimerPreset: Boolean = false
    private var turnTimerJob: Job? = null
    private var lanClientTimerJob: Job? = null
    private var activeTimerKey: String? = null
    private var activeTimerWasResumable: Boolean = false
    private var lastActionProgressScore: Int = -1
    private val pausedTurnRemainingSec = mutableMapOf<String, Int>()
    private var timedOutAutoEndTurn: Pair<Int, Int>? = null

    init {
        // Coalesced structural-state broadcaster for LAN Host matches + dynamic timer sync
        try {
            viewModelScope.launch {
                _state.collect { s ->
                    syncTurnTimerWithState(s)
                    val latest = _state.value
                    if (latest.playMode == PlayMode.LAN_HOST && latest.isInGame) {
                        val fp = computeLanSyncFingerprint(latest)
                        if (fp != lastBroadcastFingerprint) {
                            lastBroadcastFingerprint = fp
                            lanSessionManager.broadcastMatchState(latest, latest.lanState.disconnectedSeatIds)
                        }
                    }
                }
            }
        } catch (_: IllegalStateException) {
            // Unit test environment without Main dispatcher
        }
    }

    override fun onCleared() {
        autoSaveNow()
        turnTimerJob?.cancel()
        lanClientTimerJob?.cancel()
        lanNsdDiscovery?.releaseAll()
        lanSessionManager.stopAll()
        super.onCleared()
    }

    private fun computeLanSyncFingerprint(s: AppUiState): Int {
        var h = s.phase.hashCode()
        h = 31 * h + s.currentPlayer
        h = 31 * h + s.turnNumber
        h = 31 * h + s.hasRolled.hashCode()
        h = 31 * h + s.devPlayedThisTurn.hashCode()
        h = 31 * h + s.freeRoadsLeft
        h = 31 * h + s.uiMode.hashCode()
        h = 31 * h + s.players.hashCode()
        h = 31 * h + s.roads.hashCode()
        h = 31 * h + s.buildings.hashCode()
        h = 31 * h + s.ships.hashCode()
        h = 31 * h + s.knights.hashCode()
        h = 31 * h + s.cityWalls.hashCode()
        h = 31 * h + s.metropolises.hashCode()
        h = 31 * h + (s.merchant?.hashCode() ?: 0)
        h = 31 * h + s.robberHex
        h = 31 * h + (s.pirateHex ?: -1)
        h = 31 * h + s.barbarianPosition
        h = 31 * h + s.firstBarbarianAttackResolved.hashCode()
        h = 31 * h + (s.lastRoll?.hashCode() ?: 0)
        h = 31 * h + (s.lastEventDie?.hashCode() ?: 0)
        h = 31 * h + (s.longestRoadOwner ?: -1)
        h = 31 * h + (s.largestArmyOwner ?: -1)
        h = 31 * h + s.pendingHumanDiscards.hashCode()
        h = 31 * h + s.pendingHumanGoldPicks.hashCode()
        h = 31 * h + s.pendingHumanPillage.hashCode()
        h = 31 * h + s.pendingBarbarianDeckPicks.hashCode()
        h = 31 * h + s.pendingProgressCardDiscards.hashCode()
        h = 31 * h + (s.activeHumanTradeOffer?.hashCode() ?: 0)
        h = 31 * h + (s.activeModal?.hashCode() ?: 0)
        h = 31 * h + s.board.hexes.hashCode()
        h = 31 * h + (s.log.firstOrNull()?.hashCode() ?: 0)
        h = 31 * h + s.lanState.disconnectedSeatIds.hashCode()
        h = 31 * h + s.tradersConfig.hashCode()
        h = 31 * h + (s.harbormasterOwner ?: -1)
        h = 31 * h + s.eventDeck.size
        h = 31 * h + s.damagedRoads.hashCode()
        h = 31 * h + s.pendingEarthquakePlayers.hashCode()
        h = 31 * h + s.fishPool.size
        h = 31 * h + (s.oldBootHolderId ?: -1)
        h = 31 * h + s.freeShipsFishLeft
        h = 31 * h + (s.activeEventOverlay?.id?.hashCode() ?: 0)
        h = 31 * h + s.turnTimerPreset.hashCode()
        h = 31 * h + s.turnTimer.active.hashCode()
        h = 31 * h + s.turnTimer.kind.hashCode()
        h = 31 * h + s.turnTimer.targetPlayerIds.hashCode()
        h = 31 * h + s.turnTimer.totalSec
        h = 31 * h + s.turnTimer.paused.hashCode()
        h = 31 * h + s.turnTimer.contextLabel.hashCode()
        h = 31 * h + s.turnTimer.lastBonusEventId.hashCode()
        return h
    }

    internal fun broadcastLanMatchStateNow() {
        val s = _state.value
        if (s.playMode == PlayMode.LAN_HOST && s.isInGame) {
            lastBroadcastFingerprint = computeLanSyncFingerprint(s)
            lanSessionManager.broadcastMatchState(s, s.lanState.disconnectedSeatIds)
        }
    }

    private var remoteActingSeatId: Int? = null

    private fun currentActorSeat(s: AppUiState = _state.value): Int =
        remoteActingSeatId ?: s.localSeatId

    private fun actingHumanId(s: AppUiState = _state.value): Int = s.currentPlayer

    private fun isActiveHumanTurn(s: AppUiState = _state.value): Boolean =
        s.players.getOrNull(s.currentPlayer)?.isHuman == true

    private fun canActOnCurrentTurn(s: AppUiState = _state.value): Boolean {
        if (s.busy || s.phase == GamePhase.GAMEOVER) return false
        val actor = currentActorSeat(s)
        if (s.playMode == PlayMode.PASS_AND_PLAY && s.handoffCurtain != null) return false
        return s.currentPlayer == actor && s.players.getOrNull(actor)?.isHuman == true
    }

    private fun isLocalHudPlayer(pid: Int, s: AppUiState = _state.value): Boolean =
        pid == s.localSeatId

    private fun actorLabel(pid: Int, s: AppUiState = _state.value): String {
        val p = s.players.getOrNull(pid) ?: return "Player ${pid + 1}"
        return if (s.playMode == PlayMode.SOLO && pid == 0) "You" else p.name
    }

    private fun triggerPassAndPlayHandoffIfNeeded(
        targetPid: Int,
        reason: String,
        subtitle: String = "Pass the device and tap below to reveal your hand"
    ) {
        val s = _state.value
        if (s.playMode != PlayMode.PASS_AND_PLAY) return
        val target = s.players.getOrNull(targetPid) ?: return
        if (!target.isHuman) return
        val needCurtain = s.viewingPlayerId != targetPid || s.handoffCurtain != null
        _state.update {
            it.copy(
                viewingPlayerId = targetPid,
                handoffCurtain = if (needCurtain) PassAndPlayHandoff(targetPid, reason, subtitle) else null
            )
        }
    }

    fun dismissHandoffCurtain() {
        if (_state.value.handoffCurtain == null) return
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(handoffCurtain = null) }
        syncTurnTimerWithState(_state.value)
    }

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
        careerStatsStore = LocalCareerStatsStore(saveDir)
        val loadedCareer = careerStatsStore?.load() ?: CareerStats()
        _state.update { it.copy(careerStats = loadedCareer) }
        refreshSavedSlots()
    }

    fun resetCareerStats() {
        val cleared = careerStatsStore?.reset() ?: CareerStats()
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(careerStats = cleared) }
    }

    private fun updatePlayerMatchStats(updates: Map<Int, (PlayerMatchStats) -> PlayerMatchStats>) {
        if (updates.isEmpty()) return
        _state.update { st ->
            val map = st.playerMatchStats.toMutableMap()
            updates.forEach { (pid, fn) ->
                map[pid] = fn(map[pid] ?: PlayerMatchStats())
            }
            st.copy(playerMatchStats = map)
        }
    }

    private fun updatePlayerMatchStat(pid: Int, transform: (PlayerMatchStats) -> PlayerMatchStats) {
        _state.update { st ->
            val current = st.playerMatchStats[pid] ?: PlayerMatchStats()
            st.copy(playerMatchStats = st.playerMatchStats + (pid to transform(current)))
        }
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
        matchCareerRecorded = false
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
        aiMultiTableTradeDeferred?.cancel()
        aiMultiTableTradeDeferred = null
        goldPickDeferred?.cancel()
        goldPickDeferred = null
        pillageDeferred?.cancel()
        pillageDeferred = null
        barbarianDeckPickDeferred?.cancel()
        barbarianDeckPickDeferred = null
        progressDiscardDeferred?.cancel()
        progressDiscardDeferred = null
        opponentCardAlertDeferred?.cancel()
        opponentCardAlertDeferred = null
        multiHumanWaitDeferred?.cancel()
        multiHumanWaitDeferred = null
        earthquakeDeferred?.cancel()
        earthquakeDeferred = null
        resetTurnTimerTracking()
        undoStack.clear()

        val activePlayerIsHuman = payload.players.getOrNull(payload.currentPlayer)?.isHuman == true
        val restoredUiMode = when {
            payload.phase == GamePhase.GAMEOVER -> UiMode.IDLE
            payload.phase == GamePhase.SETUP -> {
                if (activePlayerIsHuman) {
                    if (payload.setupLastSettlement != null) UiMode.SETUP_ROAD else UiMode.SETUP_SETTLEMENT
                } else {
                    UiMode.IDLE
                }
            }
            payload.pendingEarthquakePlayers.isNotEmpty() -> UiMode.EARTHQUAKE_DAMAGE_ROAD
            !activePlayerIsHuman -> UiMode.IDLE
            payload.freeRoadsLeft > 0 -> UiMode.FREE_ROAD
            payload.freeShipsFishLeft > 0 -> UiMode.FREE_SHIP_FISH
            payload.uiMode == UiMode.MOVE_ROBBER -> UiMode.MOVE_ROBBER
            payload.uiMode == UiMode.MOVE_ROBBER_OR_PIRATE -> UiMode.MOVE_ROBBER_OR_PIRATE
            else -> UiMode.IDLE
        }
        val restoredViewingPid = when {
            activePlayerIsHuman -> payload.currentPlayer
            else -> payload.players.firstOrNull { it.isHuman }?.id ?: 0
        }
        val restoredPlayMode = if (payload.playMode.isLan) {
            if (payload.players.count { it.isHuman } > 1) PlayMode.PASS_AND_PLAY else PlayMode.SOLO
        } else {
            payload.playMode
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
                undoCount = 0,
                lastUndoLabel = null,
                progressCardReveal = null,
                opponentCardAlert = null,
                recentRolls = payload.recentRolls,
                rollCounts = payload.rollCounts,
                playerMatchStats = payload.playerMatchStats,
                previewedVertexId = null,
                inspectTarget = null,
                spotlightPlayerId = null,
                rivalTradeStatus = RivalTradeStatus.Idle,
                savedSlots = store.listSummaries(),
                ships = payload.ships,
                pirateHex = payload.pirateHex,
                shipMovedThisTurn = payload.shipMovedThisTurn,
                selectedMoveShipEdge = null,
                barbarianPosition = payload.barbarianPosition,
                firstBarbarianAttackResolved = payload.firstBarbarianAttackResolved,
                lastEventDie = payload.lastEventDie,
                lastRedDie = payload.lastRedDie,
                knights = payload.knights,
                cityWalls = payload.cityWalls,
                metropolises = payload.metropolises,
                merchant = payload.merchant,
                progressDecks = payload.progressDecks,
                selectedKnightVertex = null,
                highlightedKnightVertex = null,
                craneDiscountActive = payload.craneDiscountActive,
                medicineDiscountActive = payload.medicineDiscountActive,
                smithUpgradesLeft = payload.smithUpgradesLeft,
                alchemistOverride = payload.alchemistOverride,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false,
                playMode = restoredPlayMode,
                viewingPlayerId = restoredViewingPid,
                turnTimerPreset = payload.turnTimerPreset,
                turnTimer = TurnTimerState(),
                handoffCurtain = null,
                pendingHumanDiscards = payload.pendingHumanDiscards,
                pendingHumanGoldPicks = payload.pendingHumanGoldPicks,
                pendingHumanPillage = payload.pendingHumanPillage,
                pendingBarbarianDeckPicks = payload.pendingBarbarianDeckPicks,
                pendingProgressCardDiscards = payload.pendingProgressCardDiscards,
                activeHumanTradeOffer = payload.activeHumanTradeOffer,
                tradersConfig = payload.tradersConfig,
                harbormasterOwner = payload.harbormasterOwner,
                eventDeck = payload.eventDeck,
                activeEventOverlay = null,
                epidemicActiveThisRoll = payload.epidemicActiveThisRoll,
                damagedRoads = payload.damagedRoads,
                pendingEarthquakePlayers = payload.pendingEarthquakePlayers,
                fishPool = payload.fishPool,
                oldBootHolderId = payload.oldBootHolderId,
                freeShipsFishLeft = payload.freeShipsFishLeft
            )
        }

        val activePlayer = payload.players.getOrNull(payload.currentPlayer)
        val blockingModal = payload.pendingModal is ActiveModal.DiscardSeven ||
            payload.pendingModal is ActiveModal.GoldPicker ||
            payload.pendingModal is ActiveModal.BarbarianPillage ||
            payload.pendingModal is ActiveModal.BarbarianRewardDeckPicker ||
            payload.pendingModal is ActiveModal.ProgressCardOverflow ||
            payload.pendingBarbarianDeckPicks.isNotEmpty() ||
            payload.pendingProgressCardDiscards.isNotEmpty() ||
            payload.pendingEarthquakePlayers.isNotEmpty()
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

    // onCleared() is defined above alongside LAN cleanup.

    private fun speedDelay(baseMs: Int): Long {
        return (baseMs * _state.value.aiSpeed.multiplier).roundToLong().coerceAtLeast(40L)
    }

    private fun emitHaptic(pulse: TactilePulse) {
        val event = HapticPulseEvent(id = animIdCounter++, pulse = pulse)
        _state.update { it.copy(hapticEvent = event) }
    }

    // =========================================================================
    // SETUP SCREEN, TOKEN COLORS & MULTIPLAYER LOBBY ACTIONS
    // =========================================================================

    fun attachLanContext(context: Context) {
        val appCtx = context.applicationContext
        lanAppContext = appCtx
        if (lanNsdDiscovery == null) {
            lanNsdDiscovery = LanNsdDiscovery(appCtx) { games ->
                _state.update { s ->
                    s.copy(lanState = s.lanState.copy(discoveredGames = games))
                }
            }
        }
        loadPersistedLanClientSession()
        loadPersistedSoundPreference()
    }

    private var lastNonZeroVolume: Float = 1.0f

    private fun loadPersistedSoundPreference() {
        val ctx = lanAppContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences("catan_audio_prefs", Context.MODE_PRIVATE)
            val enabled = if (prefs.contains("soundEnabled")) {
                prefs.getBoolean("soundEnabled", true)
            } else {
                !prefs.getBoolean("masterMuted", false)
            }
            val savedVol = prefs.getFloat("soundVolume", 1.0f).coerceIn(0f, 1f)
            if (savedVol > 0.001f) {
                lastNonZeroVolume = savedVol
            }
            val effectiveEnabled = enabled && savedVol > 0.001f
            SoundSynthesizer.masterVolume = savedVol
            SoundSynthesizer.soundEnabled = effectiveEnabled
            _state.update { it.copy(soundEnabled = effectiveEnabled, soundVolume = savedVol) }
        }
    }

    private fun persistSoundPreference(enabled: Boolean, volume: Float = _state.value.soundVolume) {
        val ctx = lanAppContext ?: return
        runCatching {
            ctx.getSharedPreferences("catan_audio_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("soundEnabled", enabled)
                .putBoolean("masterMuted", !enabled)
                .putFloat("soundVolume", volume.coerceIn(0f, 1f))
                .apply()
        }
    }

    private fun persistLanClientSession(
        hostIp: String,
        port: Int,
        token: String,
        playerName: String,
        color: TokenColor
    ) {
        val ctx = lanAppContext ?: return
        if (hostIp.isBlank() || port !in 1..65535 || token.isBlank()) return
        runCatching {
            ctx.getSharedPreferences("catan_lan_session", Context.MODE_PRIVATE)
                .edit()
                .putString("hostIp", hostIp)
                .putInt("hostPort", port)
                .putString("token", token)
                .putString("playerName", playerName)
                .putString("color", color.name)
                .putLong("savedAtMs", System.currentTimeMillis())
                .apply()
        }
    }

    private fun clearPersistedLanClientSession() {
        val ctx = lanAppContext ?: return
        runCatching {
            ctx.getSharedPreferences("catan_lan_session", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }

    private fun loadPersistedLanClientSession() {
        val ctx = lanAppContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences("catan_lan_session", Context.MODE_PRIVATE)
            val savedAt = prefs.getLong("savedAtMs", 0L)
            val maxAgeMs = 6L * 60L * 60L * 1000L // 6 hours
            if (savedAt <= 0L || System.currentTimeMillis() - savedAt > maxAgeMs) {
                if (savedAt > 0L) clearPersistedLanClientSession()
                return
            }
            val hostIp = prefs.getString("hostIp", "")?.trim().orEmpty()
            val hostPort = prefs.getInt("hostPort", 0)
            val token = prefs.getString("token", null)
            val name = prefs.getString("playerName", null)
            val color = prefs.getString("color", null)?.let {
                TokenColor.fromNameOrNull(it)
            }
            if (hostIp.isNotBlank() && hostPort in 1..65535 && !token.isNullOrBlank()) {
                _state.update { s ->
                    if (s.lanState.reconnectToken != null) return@update s
                    s.copy(
                        lanState = s.lanState.copy(
                            reconnectHostIp = hostIp,
                            reconnectHostPort = hostPort,
                            reconnectToken = token,
                            manualIpInput = s.lanState.manualIpInput.ifBlank { hostIp },
                            manualPortInput = hostPort.toString(),
                            localPlayerName = name?.takeIf { it.isNotBlank() } ?: s.lanState.localPlayerName,
                            localPreferredColor = color ?: s.lanState.localPreferredColor
                        )
                    )
                }
            }
        }
    }

    /**
     * Called when the Activity resumes after being backgrounded.
     * Immediately probes or restores LAN connections so players don't lose their seat after app-switching.
     */
    fun onAppForegrounded() {
        val s = _state.value
        SoundSynthesizer.masterVolume = s.soundVolume
        SoundSynthesizer.soundEnabled = s.soundEnabled
        when (s.playMode) {
            PlayMode.LAN_CLIENT -> {
                val activeClient = s.isInGame || s.lanState.status in setOf(
                    LanStatus.CONNECTED,
                    LanStatus.CONNECTING,
                    LanStatus.RECONNECTING,
                    LanStatus.ERROR
                )
                if (activeClient) {
                    if (s.lanState.status == LanStatus.CONNECTED) {
                        lanSessionManager.triggerImmediateReconnectOrPing()
                    } else {
                        reconnectLanSeat()
                    }
                }
            }
            PlayMode.LAN_HOST -> {
                if (s.lanState.status == LanStatus.HOSTING) {
                    lanSessionManager.ensureHostServerAlive(s.lanState.hostPort)
                    if (s.isInGame) {
                        broadcastLanMatchStateNow()
                    }
                }
            }
            else -> Unit
        }
    }

    fun setPlayMode(mode: PlayMode) {
        if (_state.value.isInGame) return
        if (_state.value.playMode == mode) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        if (_state.value.playMode.isLan && !mode.isLan) {
            leaveLanSessionInternal()
        }
        _state.update { s ->
            val currentColors = s.seatConfigs.map { it.tokenColor }
            val rebuilt = defaultSeatConfigs(s.playerCount, mode).mapIndexed { idx, def ->
                val keptColor = currentColors.getOrNull(idx) ?: def.tokenColor
                val keptName = when {
                    mode == PlayMode.SOLO && idx == 0 -> "You"
                    mode == PlayMode.LAN_HOST && idx == 0 -> s.lanState.localPlayerName.ifBlank { "Host" }
                    mode == PlayMode.PASS_AND_PLAY && def.isHuman -> s.seatConfigs.getOrNull(idx)?.name
                        ?.takeIf { it.isNotBlank() && it != "You" && it !in DEFAULT_AI_NAMES } ?: "Player ${idx + 1}"
                    else -> def.name
                }
                def.copy(name = keptName, tokenColor = keptColor)
            }
            val uniqueSeats = ensureUniqueSeatColors(rebuilt)
            val resolvedTimerPreset = if (userSetTimerPreset) {
                s.turnTimerPreset
            } else {
                TurnTimerPreset.defaultForPlayMode(mode)
            }
            s.copy(
                playMode = mode,
                seatConfigs = uniqueSeats,
                turnTimerPreset = resolvedTimerPreset,
                lanState = s.lanState.copy(
                    localPreferredColor = uniqueSeats.firstOrNull()?.tokenColor ?: TokenColor.RED,
                    errorMessage = null
                )
            )
        }
    }

    fun setTurnTimerPreset(preset: TurnTimerPreset) {
        if (_state.value.isInGame) return
        if (_state.value.playMode.isRemoteClient) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        userSetTimerPreset = true
        _state.update { it.copy(turnTimerPreset = preset) }
        broadcastLanLobbyIfHosting()
    }

    private fun ensureUniqueSeatColors(seats: List<SeatConfig>): List<SeatConfig> {
        val used = mutableSetOf<TokenColor>()
        return seats.map { seat ->
            if (used.add(seat.tokenColor)) {
                seat
            } else {
                val nextColor = TokenColor.entries.first { it !in used }
                used.add(nextColor)
                seat.copy(tokenColor = nextColor)
            }
        }
    }

    fun selectSeatColor(seatIndex: Int, color: TokenColor) {
        val s = _state.value
        if (s.isInGame) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        if (s.playMode == PlayMode.LAN_CLIENT && s.lanState.status == LanStatus.CONNECTED) {
            _state.update { it.copy(lanState = it.lanState.copy(localPreferredColor = color)) }
            lanSessionManager.sendClientLobbyUpdate(color = color)
            return
        }
        _state.update { st ->
            if (seatIndex !in st.seatConfigs.indices) return@update st
            val updated = applyColorSelectionWithSwap(st.seatConfigs, seatIndex, color)
            st.copy(
                seatConfigs = updated,
                lanState = if (seatIndex == 0) st.lanState.copy(localPreferredColor = color) else st.lanState
            )
        }
        broadcastLanLobbyIfHosting()
    }

    private fun applyColorSelectionWithSwap(
        seats: List<SeatConfig>,
        seatIndex: Int,
        newColor: TokenColor
    ): List<SeatConfig> {
        if (seatIndex !in seats.indices) return seats
        val currentColor = seats[seatIndex].tokenColor
        if (currentColor == newColor) return seats
        val holderIdx = seats.indexOfFirst { it.seatIndex != seatIndex && it.tokenColor == newColor }
        return seats.mapIndexed { idx, seat ->
            when (idx) {
                seatIndex -> seat.copy(tokenColor = newColor)
                holderIdx -> seat.copy(tokenColor = currentColor)
                else -> seat
            }
        }
    }

    fun updateSeatName(seatIndex: Int, name: String) {
        val s = _state.value
        if (s.isInGame) return
        val draft = LanProtocol.sanitizeNameDraft(name)
        if (s.playMode == PlayMode.LAN_CLIENT && s.lanState.status == LanStatus.CONNECTED) {
            _state.update { st ->
                val updatedSeats = if (seatIndex in st.seatConfigs.indices) {
                    st.seatConfigs.toMutableList().apply {
                        set(seatIndex, get(seatIndex).copy(name = draft))
                    }
                } else {
                    st.seatConfigs
                }
                st.copy(
                    seatConfigs = updatedSeats,
                    lanState = st.lanState.copy(localPlayerName = draft)
                )
            }
            val trimmed = draft.trim()
            if (trimmed.isNotEmpty()) {
                lanSessionManager.sendClientLobbyUpdate(name = trimmed)
            }
            return
        }
        _state.update { st ->
            if (seatIndex !in st.seatConfigs.indices) return@update st
            val updated = st.seatConfigs.toMutableList().apply {
                set(seatIndex, get(seatIndex).copy(name = draft))
            }
            st.copy(
                seatConfigs = updated,
                lanState = if (seatIndex == 0) st.lanState.copy(localPlayerName = draft) else st.lanState
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleSeatHuman(seatIndex: Int) {
        val s = _state.value
        if (s.isInGame || s.playMode != PlayMode.PASS_AND_PLAY) return
        if (seatIndex !in s.seatConfigs.indices) return
        val target = s.seatConfigs[seatIndex]
        val currentHumans = s.seatConfigs.count { it.isHuman }
        // Require at least 1 human player at the table
        if (target.isHuman && currentHumans <= 1) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { st ->
            val nextHuman = !target.isHuman
            val nextName = if (nextHuman) {
                if (target.name in DEFAULT_AI_NAMES || target.name in AI_NAME_POOL) "Player ${seatIndex + 1}" else target.name
            } else {
                DEFAULT_AI_NAMES.getOrElse(seatIndex) { "Rival ${seatIndex + 1}" }
            }
            val updated = st.seatConfigs.toMutableList().apply {
                set(seatIndex, target.copy(isHuman = nextHuman, name = nextName))
            }
            st.copy(seatConfigs = updated)
        }
    }

    fun setPlayerCount(count: Int) {
        val safeCount = count.coerceIn(3, 4)
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val existing = s.seatConfigs
            val resized = if (safeCount <= existing.size) {
                existing.take(safeCount)
            } else {
                val usedColors = existing.map { it.tokenColor }.toSet()
                val nextColor = TokenColor.entries.first { it !in usedColors }
                val isHumanNew = s.playMode == PlayMode.PASS_AND_PLAY && existing.count { it.isHuman } < 2
                existing + SeatConfig(
                    seatIndex = safeCount - 1,
                    name = if (isHumanNew) "Player $safeCount" else DEFAULT_AI_NAMES.getOrElse(safeCount - 1) { "Rival $safeCount" },
                    isHuman = isHumanNew,
                    tokenColor = nextColor,
                    isReady = !isHumanNew
                )
            }
            s.copy(playerCount = safeCount, seatConfigs = resized)
        }
        broadcastLanLobbyIfHosting()
    }

    fun setAiSpeed(speed: AiSpeed) {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(aiSpeed = speed) }
        broadcastLanLobbyIfHosting()
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(aiDifficulty = difficulty) }
        broadcastLanLobbyIfHosting()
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
        broadcastLanLobbyIfHosting()
    }

    fun setExpansionMode(mode: ExpansionMode) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update { s ->
            val newPreview = BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = mode,
                seafarersScenario = s.seafarersScenario,
                tradersConfig = s.tradersConfig
            )
            s.copy(
                expansionMode = mode,
                vpTarget = TradersRulesEngine.defaultVpTarget(mode, s.tradersConfig),
                previewBoard = newPreview
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun setSeafarersScenario(scenario: SeafarersScenario) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val newPreview = BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = s.expansionMode,
                seafarersScenario = scenario,
                tradersConfig = s.tradersConfig
            )
            s.copy(
                seafarersScenario = scenario,
                previewBoard = newPreview
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun setBoardMode(mode: BoardMode) {
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val s = _state.value
        val config = mode.toConfig()
        val newPreview = BoardGenerator.generateBoard(
            config = config,
            expansionMode = s.expansionMode,
            seafarersScenario = s.seafarersScenario,
            tradersConfig = s.tradersConfig
        )
        _state.update { it.copy(randomizerConfig = config, previewBoard = newPreview) }
        broadcastLanLobbyIfHosting()
    }

    fun toggleHarbormaster() {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextEnabled = !s.tradersConfig.enableHarbormaster
            val nextConfig = s.tradersConfig.copy(enableHarbormaster = nextEnabled)
            val delta = if (nextEnabled) 1 else -1
            s.copy(
                tradersConfig = nextConfig,
                vpTarget = (s.vpTarget + delta).coerceIn(6, 20),
                previewBoard = s.previewBoard.copy(tradersConfig = nextConfig)
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleEventCards() {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.tradersConfig.copy(enableEventCards = !s.tradersConfig.enableEventCards)
            s.copy(
                tradersConfig = nextConfig,
                previewBoard = s.previewBoard.copy(tradersConfig = nextConfig)
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleFishermen() {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.tradersConfig.copy(enableFishermen = !s.tradersConfig.enableFishermen)
            val newPreview = BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = s.expansionMode,
                seafarersScenario = s.seafarersScenario,
                tradersConfig = nextConfig
            )
            s.copy(
                tradersConfig = nextConfig,
                previewBoard = newPreview
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleFriendlyRobber() {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.tradersConfig.copy(enableFriendlyRobber = !s.tradersConfig.enableFriendlyRobber)
            s.copy(
                tradersConfig = nextConfig,
                previewBoard = s.previewBoard.copy(tradersConfig = nextConfig)
            )
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleRandomizeHexes() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizeHexes = !s.randomizerConfig.randomizeHexes)
            val updatedBoard = BoardGenerator.updateHexLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleRandomizeNumbers() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizeNumbers = !s.randomizerConfig.randomizeNumbers)
            val updatedBoard = BoardGenerator.updateNumberLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
        broadcastLanLobbyIfHosting()
    }

    fun toggleRandomizePorts() {
        SoundSynthesizer.sfxStoneLayerSlide()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { s ->
            val nextConfig = s.randomizerConfig.copy(randomizePorts = !s.randomizerConfig.randomizePorts)
            val updatedBoard = BoardGenerator.updatePortLayer(s.previewBoard, nextConfig)
            s.copy(randomizerConfig = nextConfig, previewBoard = updatedBoard)
        }
        broadcastLanLobbyIfHosting()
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
        broadcastLanLobbyIfHosting()
    }

    fun rerollPreview() {
        val s = _state.value
        if (!s.randomizerConfig.hasAnyRandomization) return
        SoundSynthesizer.sfxBoardStoneGrind()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val newPreview = BoardGenerator.generateBoard(
            config = s.randomizerConfig,
            expansionMode = s.expansionMode,
            seafarersScenario = s.seafarersScenario,
            tradersConfig = s.tradersConfig
        )
        _state.update { it.copy(previewBoard = newPreview) }
        broadcastLanLobbyIfHosting()
    }

    fun toggleSound() {
        val cur = _state.value
        val next = !cur.soundEnabled
        val nextVolume = if (next && cur.soundVolume <= 0.001f) {
            lastNonZeroVolume.coerceIn(0.25f, 1.0f)
        } else {
            cur.soundVolume
        }
        SoundSynthesizer.masterVolume = nextVolume
        SoundSynthesizer.soundEnabled = next
        _state.update { it.copy(soundEnabled = next, soundVolume = nextVolume) }
        persistSoundPreference(next, nextVolume)
        if (next) {
            SoundSynthesizer.sfxBronzeLatch()
        }
        emitHaptic(TactilePulse.STONE_TAP)
    }

    fun setSoundVolume(volume: Float, playPreviewTick: Boolean = false) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped > 0.001f) {
            lastNonZeroVolume = clamped
        }
        val enabled = clamped > 0.001f
        SoundSynthesizer.masterVolume = clamped
        SoundSynthesizer.soundEnabled = enabled
        _state.update { it.copy(soundEnabled = enabled, soundVolume = clamped) }
        persistSoundPreference(enabled, clamped)
        if (playPreviewTick && enabled) {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
        }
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
                highlightedKnightVertex = if (modal is ActiveModal.KnightActions) modal.focusedVertexId else null,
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
            current is ActiveModal.BarbarianRewardDeckPicker ||
            current is ActiveModal.ProgressCardOverflow ||
            current is ActiveModal.TradeMonopoly ||
            current is ActiveModal.ResourceMonopoly ||
            current is ActiveModal.AlchemistDice ||
            current is ActiveModal.HumanTradeResponse ||
            current is ActiveModal.TableTradeBoard
        ) {
            return
        }
        if (current is ActiveModal.AiTableTradeOffer) {
            if (_state.value.pendingAiTradeOffer != null) {
                // Closing the Counter-Offer modal returns cleanly to the compact floating offer bar
                SoundSynthesizer.sfxModalClose()
                emitHaptic(TactilePulse.STONE_TAP)
                _state.update {
                    it.copy(
                        activeModal = null,
                        tradeFeedbackMsg = "",
                        rivalTradeStatus = RivalTradeStatus.Idle
                    )
                }
            } else {
                passAiTableTradeOffer()
            }
            return
        }
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                highlightedKnightVertex = null,
                tradeFeedbackMsg = "",
                saveStatusMessage = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
    }

    fun returnToSetupScreen() {
        matchCareerRecorded = false
        val currentMode = _state.value.playMode
        val preserveClientReconnect = currentMode == PlayMode.LAN_CLIENT && _state.value.phase != GamePhase.GAMEOVER
        if (currentMode.isLan) {
            leaveLanSessionInternal(preserveSavedClientSession = preserveClientReconnect)
        } else {
            autoSaveNow()
        }
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        activeTurnJob?.cancel()
        activeTurnJob = null
        discardDeferred?.cancel()
        stealDeferred?.cancel()
        aiTableTradeDeferred?.cancel()
        aiMultiTableTradeDeferred?.cancel()
        aiMultiTableTradeDeferred = null
        goldPickDeferred?.cancel()
        pillageDeferred?.cancel()
        barbarianDeckPickDeferred?.cancel()
        barbarianDeckPickDeferred = null
        progressDiscardDeferred?.cancel()
        progressDiscardDeferred = null
        opponentCardAlertDeferred?.cancel()
        opponentCardAlertDeferred = null
        multiHumanWaitDeferred?.cancel()
        multiHumanWaitDeferred = null
        earthquakeDeferred?.cancel()
        earthquakeDeferred = null
        resetTurnTimerTracking()
        undoStack.clear()
        val s = _state.value
        val freshPreview = BoardGenerator.generateBoard(
            config = s.randomizerConfig,
            expansionMode = s.expansionMode,
            seafarersScenario = s.seafarersScenario,
            tradersConfig = s.tradersConfig
        )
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
                undoCount = 0,
                lastUndoLabel = null,
                progressCardReveal = null,
                opponentCardAlert = null,
                recentRolls = emptyList(),
                rollCounts = emptyMap(),
                playerMatchStats = emptyMap(),
                previewedVertexId = null,
                inspectTarget = null,
                spotlightPlayerId = null,
                rivalTradeStatus = RivalTradeStatus.Idle,
                pendingAiTradeOffer = null,
                rollHarvestBanner = null,
                harvestGlowResources = emptyMap(),
                harvestGlowCommodities = emptyMap(),
                commodityDeltaPops = emptyList(),
                saveStatusMessage = "",
                handoffCurtain = null,
                pendingHumanDiscards = emptyMap(),
                pendingHumanGoldPicks = emptyMap(),
                pendingHumanPillage = emptyMap(),
                pendingBarbarianDeckPicks = emptyMap(),
                pendingProgressCardDiscards = emptyMap(),
                activeHumanTradeOffer = null,
                activeEventOverlay = null,
                pendingEarthquakePlayers = emptyList(),
                epidemicActiveThisRoll = false,
                freeShipsFishLeft = 0,
                turnTimer = TurnTimerState(),
                playMode = when (it.playMode) {
                    PlayMode.LAN_CLIENT -> PlayMode.LAN_HOST
                    else -> it.playMode
                }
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
        matchCareerRecorded = false
        activeTurnJob?.cancel()
        activeTurnJob = null
        discardDeferred?.cancel()
        stealDeferred?.cancel()
        aiTableTradeDeferred?.cancel()
        aiTableTradeDeferred = null
        aiMultiTableTradeDeferred?.cancel()
        aiMultiTableTradeDeferred = null
        goldPickDeferred?.cancel()
        pillageDeferred?.cancel()
        barbarianDeckPickDeferred?.cancel()
        barbarianDeckPickDeferred = null
        progressDiscardDeferred?.cancel()
        progressDiscardDeferred = null
        opponentCardAlertDeferred?.cancel()
        opponentCardAlertDeferred = null
        multiHumanWaitDeferred?.cancel()
        earthquakeDeferred?.cancel()
        earthquakeDeferred = null
        resetTurnTimerTracking()
        undoStack.clear()
        val s = _state.value
        if (s.playMode == PlayMode.LAN_HOST) {
            lanNsdDiscovery?.unregisterHostService()
        }
        val matchBoard = if (usePreviewBoard && s.previewBoard.tradersConfig == s.tradersConfig) {
            s.previewBoard
        } else {
            BoardGenerator.generateBoard(
                config = s.randomizerConfig,
                expansionMode = s.expansionMode,
                seafarersScenario = s.seafarersScenario,
                tradersConfig = s.tradersConfig
            )
        }
        val randomAiNames = AI_NAME_POOL.shuffled()
        var aiNameIdx = 0
        val seats = if (s.seatConfigs.size == s.playerCount) {
            s.seatConfigs
        } else {
            defaultSeatConfigs(s.playerCount, s.playMode)
        }
        val players = seats.mapIndexed { i, seat ->
            val finalIsHuman = when (s.playMode) {
                PlayMode.SOLO -> i == 0
                PlayMode.PASS_AND_PLAY -> seat.isHuman
                PlayMode.LAN_HOST -> i == 0 || (seat.isHuman && seat.peerId != null)
                PlayMode.LAN_CLIENT -> seat.isHuman
            }
            val trimmedSeatName = seat.name.trim()
            val finalName = when {
                s.playMode == PlayMode.SOLO && i == 0 -> "You"
                !finalIsHuman && (trimmedSeatName.isEmpty() || trimmedSeatName in DEFAULT_AI_NAMES || trimmedSeatName.startsWith("Player ")) ->
                    randomAiNames.getOrElse(aiNameIdx++) { trimmedSeatName.ifEmpty { "Rival ${i + 1}" } }
                else -> trimmedSeatName.ifEmpty { if (finalIsHuman) "Player ${i + 1}" else "Rival ${i + 1}" }
            }
            PlayerState(
                id = i,
                name = finalName,
                isHuman = finalIsHuman,
                tokenColor = seat.tokenColor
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
        val firstIsHuman = players[firstPlayer].isHuman
        val orderSummary = randomizedOrder.joinToString(" -> ") { players[it].name }
        val modeLabel = matchBoard.expansionMode.title
        val orderLog = LogEntry(
            "Match",
            "$modeLabel (${s.vpTarget} VP) | ${lockedDifficulty.label} | Order: $orderSummary.",
            matchBoard.expansionMode.glyph
        )
        val firstMsg = if (firstIsHuman) {
            val who = if (s.playMode == PlayMode.SOLO) "You go" else "${players[firstPlayer].name} goes"
            if (matchBoard.expansionMode.hasSeafarers) {
                "Setup Round 1: $who first — place Settlement and Road or Ship."
            } else {
                "Setup Round 1: $who first — place Settlement and Road."
            }
        } else {
            "Setup Round 1: ${players[firstPlayer].name} goes first."
        }
        val firstLog = LogEntry("Setup", firstMsg, AncientGlyph.TEMPLE)

        val initialViewingPid = when (s.playMode) {
            PlayMode.SOLO -> 0
            PlayMode.LAN_HOST -> 0
            PlayMode.LAN_CLIENT -> s.lanState.localSeatId
            PlayMode.PASS_AND_PLAY -> if (firstIsHuman) firstPlayer else (players.firstOrNull { it.isHuman }?.id ?: 0)
        }
        val initialHandoff = if (s.playMode == PlayMode.PASS_AND_PLAY && firstIsHuman) {
            PassAndPlayHandoff(
                targetPlayerId = firstPlayer,
                reason = "Setup Round 1: ${players[firstPlayer].name}'s Turn",
                subtitle = "Place your starting Settlement and ${if (matchBoard.expansionMode.hasSeafarers) "Road or Ship" else "Road"}"
            )
        } else null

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
                viewingPlayerId = initialViewingPid,
                handoffCurtain = initialHandoff,
                pendingHumanDiscards = emptyMap(),
                pendingHumanGoldPicks = emptyMap(),
                pendingHumanPillage = emptyMap(),
                pendingBarbarianDeckPicks = emptyMap(),
                pendingProgressCardDiscards = emptyMap(),
                activeHumanTradeOffer = null,
                turnNumber = 1,
                hasRolled = false,
                devPlayedThisTurn = false,
                freeRoadsLeft = 0,
                setupRouteIsShip = false,
                uiMode = if (firstIsHuman) UiMode.SETUP_SETTLEMENT else UiMode.IDLE,
                roads = emptyMap(),
                buildings = emptyMap(),
                robberHex = if (matchBoard.expansionMode.hasCitiesAndKnights || matchBoard.tradersConfig.enableFishermen) -1 else matchBoard.desertHexId,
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
                undoCount = 0,
                lastUndoLabel = null,
                progressCardReveal = null,
                opponentCardAlert = null,
                recentRolls = emptyList(),
                rollCounts = emptyMap(),
                playerMatchStats = emptyMap(),
                previewedVertexId = null,
                inspectTarget = null,
                spotlightPlayerId = null,
                rivalTradeStatus = RivalTradeStatus.Idle,
                pendingAiTradeOffer = null,
                rollHarvestBanner = null,
                harvestGlowResources = emptyMap(),
                harvestGlowCommodities = emptyMap(),
                commodityDeltaPops = emptyList(),
                saveStatusMessage = "",
                ships = emptyMap(),
                pirateHex = matchBoard.initialPirateHexId,
                shipMovedThisTurn = false,
                selectedMoveShipEdge = null,
                barbarianPosition = 0,
                firstBarbarianAttackResolved = !matchBoard.expansionMode.hasCitiesAndKnights,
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
                highlightedKnightVertex = null,
                craneDiscountActive = false,
                medicineDiscountActive = false,
                smithUpgradesLeft = 0,
                alchemistOverride = null,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false,
                tradersConfig = matchBoard.tradersConfig,
                harbormasterOwner = null,
                eventDeck = if (matchBoard.tradersConfig.enableEventCards) TradersRulesEngine.buildShuffledEventDeck() else emptyList(),
                activeEventOverlay = null,
                epidemicActiveThisRoll = false,
                damagedRoads = emptySet(),
                pendingEarthquakePlayers = emptyList(),
                fishPool = if (matchBoard.tradersConfig.enableFishermen) TradersRulesEngine.createShuffledFishPool() else emptyList(),
                oldBootHolderId = null,
                freeShipsFishLeft = 0
            )
        }
        if (!s.playMode.isLan) {
            autoSaveNow()
        } else {
            broadcastLanMatchStateNow()
        }
        if (!firstIsHuman) {
            runAITurn()
        }
    }

    private fun recordUndoAction(
        s: AppUiState,
        actionLabel: String,
        restoreUiMode: UiMode = UiMode.IDLE
    ) {
        val current = s.players.getOrNull(s.currentPlayer) ?: return
        if (!current.isHuman) return
        val snapshot = UndoSnapshot(
            actionLabel = actionLabel,
            board = s.board,
            players = s.players,
            roads = s.roads,
            buildings = s.buildings,
            ships = s.ships,
            knights = s.knights,
            cityWalls = s.cityWalls,
            metropolises = s.metropolises,
            merchant = s.merchant,
            robberHex = s.robberHex,
            pirateHex = s.pirateHex,
            devDeck = s.devDeck,
            progressDecks = s.progressDecks,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            setupLastSettlement = s.setupLastSettlement,
            setupRouteIsShip = s.setupRouteIsShip,
            freeRoadsLeft = s.freeRoadsLeft,
            devPlayedThisTurn = s.devPlayedThisTurn,
            shipMovedThisTurn = s.shipMovedThisTurn,
            selectedMoveShipEdge = s.selectedMoveShipEdge,
            selectedKnightVertex = s.selectedKnightVertex,
            craneDiscountActive = s.craneDiscountActive,
            medicineDiscountActive = s.medicineDiscountActive,
            smithUpgradesLeft = s.smithUpgradesLeft,
            alchemistOverride = s.alchemistOverride,
            inventorFirstHexId = s.inventorFirstHexId,
            bishopMoveActive = s.bishopMoveActive,
            engineerFreeWallActive = s.engineerFreeWallActive,
            harbormasterOwner = s.harbormasterOwner,
            damagedRoads = s.damagedRoads,
            fishPool = s.fishPool,
            oldBootHolderId = s.oldBootHolderId,
            freeShipsFishLeft = s.freeShipsFishLeft,
            restoreUiMode = restoreUiMode
        )
        undoStack.addLast(snapshot)
        _state.update {
            it.copy(
                canUndo = true,
                undoCount = undoStack.size,
                lastUndoLabel = snapshot.actionLabel
            )
        }
    }

    private fun clearUndoHistory() {
        if (undoStack.isEmpty() && !_state.value.canUndo && _state.value.undoCount == 0) return
        undoStack.clear()
        _state.update {
            it.copy(
                canUndo = false,
                undoCount = 0,
                lastUndoLabel = null
            )
        }
    }

    fun undoLastAction() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("UNDO")
            return
        }
        if (!canActOnCurrentTurn(s) || s.activeModal != null) return
        if (undoStack.isEmpty()) return

        val snap = undoStack.removeLast()
        val lrChanged = s.longestRoadOwner != snap.longestRoadOwner
        val laChanged = s.largestArmyOwner != snap.largestArmyOwner
        val metroChanged = s.metropolises != snap.metropolises
        val hmChanged = s.harbormasterOwner != snap.harbormasterOwner
        val localPid = s.localSeatId
        val beforeLocal = s.players.getOrNull(localPid)
        val restoredLocal = snap.players.getOrNull(localPid)

        _state.update { st ->
            st.copy(
                board = snap.board,
                players = snap.players,
                roads = snap.roads,
                buildings = snap.buildings,
                ships = snap.ships,
                knights = snap.knights,
                cityWalls = snap.cityWalls,
                metropolises = snap.metropolises,
                merchant = snap.merchant,
                robberHex = snap.robberHex,
                pirateHex = snap.pirateHex,
                devDeck = snap.devDeck,
                progressDecks = snap.progressDecks,
                longestRoadOwner = snap.longestRoadOwner,
                largestArmyOwner = snap.largestArmyOwner,
                setupLastSettlement = snap.setupLastSettlement,
                setupRouteIsShip = snap.setupRouteIsShip,
                freeRoadsLeft = snap.freeRoadsLeft,
                devPlayedThisTurn = snap.devPlayedThisTurn,
                shipMovedThisTurn = snap.shipMovedThisTurn,
                selectedMoveShipEdge = snap.selectedMoveShipEdge,
                selectedKnightVertex = snap.selectedKnightVertex,
                highlightedKnightVertex = null,
                craneDiscountActive = snap.craneDiscountActive,
                medicineDiscountActive = snap.medicineDiscountActive,
                smithUpgradesLeft = snap.smithUpgradesLeft,
                alchemistOverride = snap.alchemistOverride,
                inventorFirstHexId = snap.inventorFirstHexId,
                bishopMoveActive = snap.bishopMoveActive,
                engineerFreeWallActive = snap.engineerFreeWallActive,
                harbormasterOwner = snap.harbormasterOwner,
                damagedRoads = snap.damagedRoads,
                fishPool = snap.fishPool,
                oldBootHolderId = snap.oldBootHolderId,
                freeShipsFishLeft = snap.freeShipsFishLeft,
                uiMode = snap.restoreUiMode,
                tradeFeedbackMsg = "",
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                lastUndoLabel = undoStack.lastOrNull()?.actionLabel,
                awardClaimAnim = if ((lrChanged && st.awardClaimAnim?.awardType == AwardType.LONGEST_ROAD) ||
                    (laChanged && st.awardClaimAnim?.awardType == AwardType.LARGEST_ARMY) ||
                    (metroChanged && st.awardClaimAnim?.awardType == AwardType.METROPOLIS) ||
                    (hmChanged && st.awardClaimAnim?.awardType == AwardType.HARBORMASTER)
                ) null else st.awardClaimAnim,
                highlightedRoadEdges = if (lrChanged) emptySet() else st.highlightedRoadEdges,
                highlightedArmyOwner = if (laChanged) null else st.highlightedArmyOwner
            )
        }

        SoundSynthesizer.sfxUndo()
        emitHaptic(TactilePulse.STONE_TAP)
        if (beforeLocal != null && restoredLocal != null) {
            ResourceType.entries.forEach { r ->
                val diff = (restoredLocal.res[r] ?: 0) - (beforeLocal.res[r] ?: 0)
                if (diff != 0) spawnCardDelta(r, diff)
            }
            CommodityType.entries.forEach { c ->
                val diff = (restoredLocal.commodities[c] ?: 0) - (beforeLocal.commodities[c] ?: 0)
                if (diff != 0) spawnCommodityDelta(c, diff)
            }
        }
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
        val holdMs = (1950f * _state.value.aiSpeed.multiplier).roundToLong().coerceIn(1850L, 3200L)
        viewModelScope.launch {
            delay(holdMs)
            _state.update { s -> s.copy(cardDeltaPops = s.cardDeltaPops.filterNot { p -> p.id == popId }) }
        }
    }

    private fun spawnCommodityDelta(comm: CommodityType, delta: Int, customLabel: String? = null, isRobbed: Boolean = false) {
        val popId = animIdCounter++
        val label = customLabel ?: if (delta > 0) "+$delta" else "$delta"
        val pop = CommodityDeltaPop(id = popId, commodity = comm, delta = delta, label = label, isRobbed = isRobbed)
        _state.update { it.copy(commodityDeltaPops = it.commodityDeltaPops + pop) }
        val holdMs = (1950f * _state.value.aiSpeed.multiplier).roundToLong().coerceIn(1850L, 3200L)
        viewModelScope.launch {
            delay(holdMs)
            _state.update { s -> s.copy(commodityDeltaPops = s.commodityDeltaPops.filterNot { p -> p.id == popId }) }
        }
    }

    fun dismissRollHarvestBanner() {
        _state.update {
            it.copy(
                rollHarvestBanner = null,
                harvestGlowResources = emptyMap(),
                harvestGlowCommodities = emptyMap()
            )
        }
    }

    fun dismissProgressCardReveal() {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(progressCardReveal = null) }
    }

    fun openProgressCardsFromReveal() {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(progressCardReveal = null, activeModal = ActiveModal.ProgressCards) }
    }

    fun dismissOpponentCardAlert() {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(opponentCardAlert = null, robberVignetteActive = false) }
        val deferred = opponentCardAlertDeferred
        opponentCardAlertDeferred = null
        deferred?.complete(Unit)
    }

    private suspend fun awaitOpponentCardAlert(
        actorId: Int,
        cardTitle: String,
        cardGlyph: AncientGlyph,
        cardDescription: String,
        progressDeck: ProgressCardDeck? = null,
        impactSummary: String,
        lostResources: Map<ResourceType, Int> = emptyMap(),
        lostCommodities: Map<CommodityType, Int> = emptyMap(),
        gainedResources: Map<ResourceType, Int> = emptyMap(),
        stolenProgressCard: ProgressCardType? = null,
        boardImpactLabel: String? = null,
        playImpactSound: Boolean = true
    ) {
        val s = _state.value
        if (!s.isInGame || s.playMode.isRemoteClient) return
        val actor = s.players.getOrNull(actorId) ?: return
        if (actor.isHuman || isLocalHudPlayer(actorId, s)) return

        pulseHudPlayer(actorId)
        if (playImpactSound) {
            SoundSynthesizer.sfxStolenBad()
        }
        emitHaptic(TactilePulse.REJECT)

        val categoryLabel = progressDeck?.let { "${it.displayName.uppercase()} PROGRESS CARD" }
            ?: "DEVELOPMENT CARD"
        val alert = OpponentCardAlertState(
            id = animIdCounter++,
            actorId = actorId,
            actorName = actor.name,
            actorTokenColor = actor.tokenColor,
            cardTitle = cardTitle,
            cardCategoryLabel = categoryLabel,
            cardGlyph = cardGlyph,
            cardDescription = cardDescription,
            progressDeck = progressDeck,
            impactSummary = impactSummary,
            lostResources = lostResources,
            lostCommodities = lostCommodities,
            gainedResources = gainedResources,
            stolenProgressCard = stolenProgressCard,
            boardImpactLabel = boardImpactLabel
        )
        opponentCardAlertDeferred?.cancel()
        val deferred = CompletableDeferred<Unit>()
        opponentCardAlertDeferred = deferred
        _state.update {
            it.copy(
                opponentCardAlert = alert,
                rollHarvestBanner = null,
                robberVignetteActive = true
            )
        }
        try {
            deferred.await()
        } finally {
            if (opponentCardAlertDeferred === deferred) {
                opponentCardAlertDeferred = null
            }
            _state.update { st ->
                if (st.opponentCardAlert?.id == alert.id) {
                    st.copy(opponentCardAlert = null, robberVignetteActive = false)
                } else {
                    st.copy(robberVignetteActive = false)
                }
            }
        }
    }

    private fun diffLostResources(
        before: Map<ResourceType, Int>,
        after: Map<ResourceType, Int>
    ): Map<ResourceType, Int> = buildMap {
        ResourceType.entries.forEach { res ->
            val diff = (before[res] ?: 0) - (after[res] ?: 0)
            if (diff > 0) put(res, diff)
        }
    }

    private fun diffLostCommodities(
        before: Map<CommodityType, Int>,
        after: Map<CommodityType, Int>
    ): Map<CommodityType, Int> = buildMap {
        CommodityType.entries.forEach { comm ->
            val diff = (before[comm] ?: 0) - (after[comm] ?: 0)
            if (diff > 0) put(comm, diff)
        }
    }

    private fun knightTierName(strength: Int): String = when (strength) {
        3 -> "Mighty"
        2 -> "Strong"
        else -> "Basic"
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
            AwardType.HARBORMASTER -> "$metricValue Harbor Points"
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
        val prevHmOwner = s.harbormasterOwner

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

        val hmOwner = if (s.tradersConfig.enableHarbormaster) {
            TradersRulesEngine.evaluateHarbormasterOwner(
                currentOwner = prevHmOwner,
                board = s.board,
                buildings = s.buildings,
                playerCount = updatedPlayers.size
            )
        } else null
        val hmClaimLog = if (hmOwner != prevHmOwner && hmOwner != null) {
            val pts = TradersRulesEngine.computeHarborPoints(hmOwner, s.board, s.buildings)
            "${updatedPlayers[hmOwner].name} claims Harbormaster ($pts Harbor Points, +2 VP)!"
        } else null

        _state.update {
            it.copy(
                players = updatedPlayers,
                longestRoadOwner = lrOwner,
                largestArmyOwner = laOwner,
                harbormasterOwner = hmOwner
            )
        }
        roadClaimLog?.let { addLog(it, AncientGlyph.TROPHY) }
        armyClaimLog?.let { addLog(it, AncientGlyph.SWORD) }
        hmClaimLog?.let { addLog(it, AncientGlyph.HARBOR_PORT) }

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

        if (hmOwner != prevHmOwner) {
            if (hmOwner != null) {
                val pts = TradersRulesEngine.computeHarborPoints(hmOwner, s.board, s.buildings)
                triggerAwardClaimAnimation(
                    awardType = AwardType.HARBORMASTER,
                    winnerId = hmOwner,
                    previousOwnerId = prevHmOwner,
                    metricValue = pts
                )
            } else if (prevHmOwner != null) {
                spawnHudVpDelta(prevHmOwner, -2, "-2 VP", AncientGlyph.HARBOR_PORT)
                addLog("${updatedPlayers[prevHmOwner].name} lost Harbormaster (returned to bank)!", AncientGlyph.HARBOR_PORT)
            }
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
                merchant = s.merchant,
                harbormasterOwner = s.harbormasterOwner
            )
            val neededVp = TradersRulesEngine.effectiveVpTarget(s.vpTarget, p.id, s.oldBootHolderId)
            if (vp >= neededVp) {
                clearUndoHistory()
                SoundSynthesizer.sfxVictory()
                emitHaptic(TactilePulse.HEAVY_IMPACT)
                addLog("${p.name} wins with $vp Victory Points!", AncientGlyph.CROWN)
                val updatedCareer = if (!matchCareerRecorded) {
                    matchCareerRecorded = true
                    val localPid = s.localSeatId
                    val localVp = ExpansionRulesEngine.calcTotalVP(
                        pid = localPid,
                        includeSecret = true,
                        players = s.players,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        metropolises = s.metropolises,
                        merchant = s.merchant,
                        harbormasterOwner = s.harbormasterOwner
                    )
                    val localStats = s.playerMatchStats[localPid] ?: PlayerMatchStats()
                    careerStatsStore?.recordMatch(
                        won = p.id == localPid,
                        winnerName = p.name,
                        localVp = localVp,
                        vpTarget = s.vpTarget,
                        turns = s.turnNumber,
                        expansionName = s.board.expansionMode.shortLabel,
                        playerCount = s.players.size,
                        difficultyName = if (s.playMode == PlayMode.SOLO) s.activeAiDifficulty.label else s.playMode.name,
                        resourcesHarvested = localStats.totalHarvested,
                        tradesCompleted = localStats.tradesCompleted,
                        robberSteals = localStats.cardsStolenByMe,
                        heldLongestRoad = s.longestRoadOwner == localPid,
                        heldLargestArmy = s.largestArmyOwner == localPid
                    ) ?: s.careerStats
                } else {
                    s.careerStats
                }
                _state.update {
                    it.copy(
                        phase = GamePhase.GAMEOVER,
                        uiMode = UiMode.IDLE,
                        busy = false,
                        previewedVertexId = null,
                        inspectTarget = null,
                        spotlightPlayerId = null,
                        careerStats = updatedCareer,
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
        val isLocal = isLocalHudPlayer(pid)
        if (!isFree && isLocal) {
            BUILD_COST_SETTLEMENT.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = if (asCity) BoardPieceAnimKind.CITY_DROP else BoardPieceAnimKind.SETTLEMENT_DROP,
            vertexId = vid,
            ownerId = pid,
            durationMs = if (asCity) 340 else 300
        )
        if (asCity) {
            SoundSynthesizer.sfxBuildCity(hushed = !isLocal)
        } else {
            SoundSynthesizer.sfxBuildSettlement(hushed = !isLocal)
        }
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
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
        val isLocal = isLocalHudPlayer(pid)
        if (!isFree && isLocal) {
            BUILD_COST_ROAD.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.ROAD_DROP,
            edgeId = eid,
            ownerId = pid,
            durationMs = 260
        )
        SoundSynthesizer.sfxBuildRoad(hushed = !isLocal)
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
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
        val isLocal = isLocalHudPlayer(pid)
        if (!isFree && isLocal) {
            BUILD_COST_SHIP.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.SHIP_DROP,
            edgeId = eid,
            ownerId = pid,
            durationMs = 310
        )
        SoundSynthesizer.sfxBuildShip(hushed = !isLocal)
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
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
                        if (p.isHuman) {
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
            val nextPendingGold = if (p.isHuman && humanGoldPicks > 0) {
                s.pendingHumanGoldPicks + (pid to ((s.pendingHumanGoldPicks[pid] ?: 0) + humanGoldPicks))
            } else {
                s.pendingHumanGoldPicks
            }
            val nextModal = if (p.isHuman && humanGoldPicks > 0 && s.activeModal == null && isLocalHudPlayer(pid, s)) {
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
                pendingHumanGoldPicks = nextPendingGold,
                activeModal = nextModal
            )
        }

        val pName = _state.value.players[pid].name
        val isLocal = isLocalHudPlayer(pid)
        revealedHexes.forEach { h ->
            val res = h.terrain.resource
            when {
                res != null -> {
                    val numLabel = h.number?.let { " ($it)" } ?: ""
                    addLog("$pName unveiled ${res.displayName}$numLabel in the Fog (+1 ${res.displayName})!", AncientGlyph.COMPASS)
                    if (isLocal) spawnCardDelta(res, 1)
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
            SoundSynthesizer.sfxGoldCoins(hushed = !isLocal)
        } else if (resourceGains.isNotEmpty()) {
            SoundSynthesizer.sfxCollect(hushed = !isLocal)
        } else {
            SoundSynthesizer.sfxDevCard(hushed = !isLocal)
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
        val isLocal = isLocalHudPlayer(pid)
        if (isLocal) {
            cost.forEach { (r, n) -> spawnCardDelta(r, -n) }
        }
        spawnPieceAnim(
            kind = BoardPieceAnimKind.CITY_DROP,
            vertexId = vid,
            ownerId = pid,
            durationMs = 340
        )
        SoundSynthesizer.sfxBuildCity(hushed = !isLocal)
        if (isLocal) emitHaptic(TactilePulse.HEAVY_IMPACT)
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
            if (isLocalHudPlayer(pid)) {
                gained.groupingBy { it }.eachCount().forEach { (r, count) ->
                    spawnCardDelta(r, count)
                }
            }
            if (_state.value.players[pid].isHuman) {
                val who = actorLabel(pid)
                addLog("$who starting resources: +${gained.joinToString(", ") { it.displayName }}.")
            }
        }
    }

    private fun advanceSetup() {
        clearUndoHistory()
        val s = _state.value
        val nextIdx = s.setupIdx + 1
        if (nextIdx >= s.setupOrder.size) {
            val firstPlayPlayer = s.turnOrder.firstOrNull() ?: 0
            val firstIsHuman = s.players.getOrNull(firstPlayPlayer)?.isHuman == true
            _state.update {
                it.copy(
                    phase = GamePhase.PLAY,
                    setupIdx = nextIdx,
                    setupLastSettlement = null,
                    setupRouteIsShip = false,
                    currentPlayer = firstPlayPlayer,
                    hasRolled = false,
                    uiMode = UiMode.IDLE
                )
            }
            if (firstIsHuman) {
                val who = actorLabel(firstPlayPlayer)
                addLog("Island settled! $who to roll — Roll Dice to begin.")
                if (!s.playMode.isLan) autoSaveNow()
                triggerPassAndPlayHandoffIfNeeded(
                    targetPid = firstPlayPlayer,
                    reason = "Match Begins: ${s.players[firstPlayPlayer].name}'s Turn",
                    subtitle = "Roll the dice to start Turn 1"
                )
            } else {
                addLog("Island settled! ${s.players[firstPlayPlayer].name} rolls first.")
                if (!s.playMode.isLan) autoSaveNow()
                runAITurn()
            }
            return
        }
        val nextPlayer = s.setupOrder[nextIdx]
        val nextIsHuman = s.players.getOrNull(nextPlayer)?.isHuman == true
        _state.update {
            it.copy(
                setupIdx = nextIdx,
                setupLastSettlement = null,
                setupRouteIsShip = false,
                currentPlayer = nextPlayer,
                uiMode = if (nextIsHuman) UiMode.SETUP_SETTLEMENT else UiMode.IDLE
            )
        }
        if (!s.playMode.isLan) autoSaveNow()
        if (nextIsHuman) {
            val roundNum = if (nextIdx < s.players.size) 1 else 2
            val pieceWord = if (roundNum == 2 && s.board.expansionMode.hasCitiesAndKnights) "City" else "Settlement"
            val pathWord = if (s.board.expansionMode.hasSeafarers) "Road or Ship" else "Road"
            val who = actorLabel(nextPlayer)
            addLog("Setup Round $roundNum ($who): Place $pieceWord and $pathWord.", AncientGlyph.TEMPLE)
            triggerPassAndPlayHandoffIfNeeded(
                targetPid = nextPlayer,
                reason = "Setup Round $roundNum: ${s.players[nextPlayer].name}",
                subtitle = "Place your starting $pieceWord and $pathWord"
            )
        } else {
            runAITurn()
        }
    }

    // =========================================================================
    // BOARD TAP INTERACTIONS
    // =========================================================================
    fun onVertexTapped(vid: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            if (s.uiMode == UiMode.IDLE && s.phase == GamePhase.PLAY && s.hasRolled && s.board.expansionMode.hasCitiesAndKnights) {
                val knight = s.knights[vid]
                if (knight != null && knight.owner == s.localSeatId) {
                    openModal(ActiveModal.KnightActions(vid))
                }
                return
            }
            sendRemoteClientAction("TAP_VERTEX", mapOf("vid" to vid))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val who = actorLabel(pid, s)
        val isLocal = isLocalHudPlayer(pid, s)

        when (s.uiMode) {
            UiMode.IDLE -> {
                if (s.phase == GamePhase.PLAY && s.hasRolled && s.board.expansionMode.hasCitiesAndKnights) {
                    val knight = s.knights[vid]
                    if (knight != null && knight.owner == pid) {
                        openModal(ActiveModal.KnightActions(vid))
                    }
                }
            }
            UiMode.SETUP_SETTLEMENT -> {
                val valid = CatanRulesEngine.getValidSettlementVertices(pid, true, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                val isSecondRound = s.setupIdx >= s.players.size
                val placeAsCity = isSecondRound && s.board.expansionMode.hasCitiesAndKnights
                val grantedMap = if (isSecondRound) {
                    s.board.vertices[vid].hexes
                        .mapNotNull { hid -> s.board.hexes[hid].terrain.resource }
                        .groupingBy { it }
                        .eachCount()
                } else emptyMap()
                recordUndoAction(
                    s = s,
                    actionLabel = if (placeAsCity) "Setup City" else "Setup Settlement",
                    restoreUiMode = UiMode.SETUP_SETTLEMENT
                )
                placeSettlementInternal(pid, vid, isFree = true, asCity = placeAsCity)
                if (isSecondRound) {
                    grantSecondSettlementResources(pid, vid)
                }
                val afterPlace = _state.value
                val roadEdges = CatanRulesEngine.getValidRoadEdges(
                    pid, vid, afterPlace.board, afterPlace.buildings, afterPlace.roads, afterPlace.ships, afterPlace.knights
                )
                val shipEdges = if (afterPlace.board.expansionMode.hasSeafarers) {
                    ExpansionRulesEngine.getValidShipEdges(
                        pid, vid, afterPlace.board, afterPlace.buildings, afterPlace.roads, afterPlace.ships, afterPlace.knights, afterPlace.pirateHex
                    )
                } else emptyList()
                val defaultToShip = roadEdges.isEmpty() && shipEdges.isNotEmpty()
                _state.update {
                    it.copy(
                        setupLastSettlement = vid,
                        setupRouteIsShip = defaultToShip,
                        previewedVertexId = null,
                        inspectTarget = null,
                        uiMode = UiMode.SETUP_ROAD
                    )
                }
            }
            UiMode.BUILD_SETTLEMENT -> {
                val valid = CatanRulesEngine.getValidSettlementVertices(pid, false, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                recordUndoAction(s = s, actionLabel = "Settlement", restoreUiMode = UiMode.IDLE)
                placeSettlementInternal(pid, vid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE, previewedVertexId = null, inspectTarget = null) }
                addLog("$who built a Settlement!", AncientGlyph.SETTLEMENT)
                checkVictory()
            }
            UiMode.BUILD_CITY -> {
                val valid = CatanRulesEngine.getValidCityVertices(pid, s.buildings)
                if (!valid.contains(vid)) return
                recordUndoAction(s = s, actionLabel = "City", restoreUiMode = UiMode.IDLE)
                placeCityInternal(pid, vid)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("$who upgraded a Settlement to a City!", AncientGlyph.CITY)
                checkVictory()
            }
            UiMode.PLACE_KNIGHT -> {
                val valid = ExpansionRulesEngine.getValidKnightPlacementVertices(pid, s.board, s.buildings, s.roads, s.ships, s.knights)
                if (!valid.contains(vid)) return
                if (!CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_KNIGHT)) return
                recordUndoAction(s = s, actionLabel = "Recruit Knight", restoreUiMode = UiMode.IDLE)
                _state.update { st ->
                    val h = st.players[pid]
                    val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_KNIGHT)
                    val newPlayers = st.players.toMutableList().apply { set(pid, h.copy(res = newRes)) }
                    val newKnights = st.knights + (vid to KnightPiece(owner = pid, strength = 1, isActive = false, builtTurn = st.turnNumber))
                    st.copy(players = newPlayers, knights = newKnights, uiMode = UiMode.IDLE)
                }
                if (isLocal) BUILD_COST_KNIGHT.forEach { (r, n) -> spawnCardDelta(r, -n) }
                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vid, ownerId = pid, durationMs = 290)
                SoundSynthesizer.sfxKnightAction()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("$who recruited a Basic Knight!", AncientGlyph.HELMET)
                updateAwardsAndCheckState()
            }
            UiMode.MOVE_KNIGHT_DEST -> {
                val fromVid = s.selectedKnightVertex ?: return
                val knight = s.knights[fromVid] ?: return
                if (!knight.canPerformAction(s.turnNumber)) return
                val valid = ExpansionRulesEngine.getValidKnightMoveVertices(
                    fromVid = fromVid,
                    pid = pid,
                    strength = knight.strength,
                    board = s.board,
                    buildings = s.buildings,
                    roads = s.roads,
                    knights = s.knights,
                    ships = s.ships
                )
                if (!valid.contains(vid)) return
                recordUndoAction(s = s, actionLabel = "Move Knight", restoreUiMode = UiMode.IDLE)
                val displaced = s.knights[vid]
                var retreatedTo: Int? = null
                _state.update { st ->
                    val mutableKnights = st.knights.toMutableMap()
                    mutableKnights.remove(fromVid)
                    mutableKnights[vid] = knight.copy(isActive = false, actedTurn = st.turnNumber)
                    if (displaced != null) {
                        val retreatSpots = ExpansionRulesEngine.getValidKnightRetreatVertices(
                            fromVid = vid,
                            ownerId = displaced.owner,
                            board = st.board,
                            buildings = st.buildings,
                            roads = st.roads,
                            ships = st.ships,
                            knights = mutableKnights
                        )
                        val spot = retreatSpots.firstOrNull()
                        if (spot != null) {
                            retreatedTo = spot
                            mutableKnights[spot] = displaced
                        }
                    }
                    st.copy(knights = mutableKnights, selectedKnightVertex = null, uiMode = UiMode.IDLE)
                }
                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vid, ownerId = pid, durationMs = 290)
                retreatedTo?.let { rVid ->
                    spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = rVid, ownerId = displaced!!.owner, durationMs = 290)
                }
                SoundSynthesizer.sfxKnightAction()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                if (displaced != null) {
                    val oppName = s.players[displaced.owner].name
                    val suffix = if (retreatedTo != null) " (forced to retreat)" else " (removed to supply)"
                    addLog("$who's ${knight.tierName} Knight displaced $oppName's ${displaced.tierName} Knight$suffix!", AncientGlyph.HELMET)
                } else {
                    addLog("$who marched a ${knight.tierName} Knight along roads.", AncientGlyph.HELMET)
                }
                updateAwardsAndCheckState()
            }
            UiMode.BUILD_CITY_WALL -> {
                val valid = ExpansionRulesEngine.getValidCityWallVertices(pid, s.buildings, s.cityWalls)
                if (!valid.contains(vid)) return
                val isFree = s.engineerFreeWallActive
                if (!isFree && !CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_CITY_WALL)) return
                recordUndoAction(
                    s = s,
                    actionLabel = "City Wall",
                    restoreUiMode = if (isFree) UiMode.BUILD_CITY_WALL else UiMode.IDLE
                )
                _state.update { st ->
                    val h = st.players[pid]
                    val newRes = if (isFree) h.res else CatanRulesEngine.spendResources(h.res, BUILD_COST_CITY_WALL)
                    val newPlayers = st.players.toMutableList().apply { set(pid, h.copy(res = newRes)) }
                    st.copy(
                        players = newPlayers,
                        cityWalls = st.cityWalls + vid,
                        engineerFreeWallActive = false,
                        uiMode = UiMode.IDLE
                    )
                }
                if (!isFree && isLocal) BUILD_COST_CITY_WALL.forEach { (r, n) -> spawnCardDelta(r, -n) }
                spawnPieceAnim(kind = BoardPieceAnimKind.CITY_WALL_DROP, vertexId = vid, ownerId = pid, durationMs = 310)
                SoundSynthesizer.sfxBuildCity()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("$who built a City Wall (+2 Hand Limit)!", AncientGlyph.CITY_WALL)
            }
            UiMode.INTRIGUE_REMOVE_KNIGHT -> {
                val valid = ExpansionRulesEngine.getIntrigueTargetKnights(pid, s.board, s.roads, s.knights)
                if (!valid.contains(vid)) return
                val target = s.knights[vid] ?: return
                recordUndoAction(s = s, actionLabel = "Intrigue", restoreUiMode = UiMode.INTRIGUE_REMOVE_KNIGHT)
                var retreatedTo: Int? = null
                _state.update { st ->
                    val updated = (st.knights - vid).toMutableMap()
                    val retreatSpots = ExpansionRulesEngine.getValidKnightRetreatVertices(
                        fromVid = vid,
                        ownerId = target.owner,
                        board = st.board,
                        buildings = st.buildings,
                        roads = st.roads,
                        ships = st.ships,
                        knights = updated
                    )
                    val spot = retreatSpots.firstOrNull()
                    if (spot != null) {
                        retreatedTo = spot
                        updated[spot] = target
                    }
                    st.copy(knights = updated, uiMode = UiMode.IDLE)
                }
                SoundSynthesizer.sfxKnightAction()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                val suffix = if (retreatedTo != null) " (forced to retreat)" else " (removed to supply)"
                addLog("Intrigue displaced ${s.players[target.owner].name}'s ${target.tierName} Knight$suffix!", AncientGlyph.SWORD)
                updateAwardsAndCheckState()
            }
            UiMode.DESERTER_PICK_KNIGHT -> {
                val valid = ExpansionRulesEngine.getDeserterTargetKnights(pid, s.knights)
                if (!valid.contains(vid)) return
                val target = s.knights[vid] ?: return
                recordUndoAction(s = s, actionLabel = "Deserter", restoreUiMode = UiMode.DESERTER_PICK_KNIGHT)
                val oppName = s.players[target.owner].name
                val afterRemove = s.knights - vid
                val availableTier = ExpansionRulesEngine.pickAvailableKnightTier(pid, target.strength, afterRemove)
                val spawnSpot = if (availableTier != null) {
                    ExpansionRulesEngine.getOpenConnectedKnightVertices(
                        pid, s.board, s.buildings, s.roads, s.ships, afterRemove
                    ).firstOrNull()
                } else null
                _state.update { st ->
                    val updated = afterRemove.toMutableMap()
                    if (spawnSpot != null && availableTier != null) {
                        updated[spawnSpot] = KnightPiece(
                            owner = pid,
                            strength = availableTier,
                            isActive = target.isActive,
                            builtTurn = st.turnNumber,
                            actedTurn = -1,
                            activatedTurn = -1,
                            promotedTurn = -1
                        )
                    }
                    st.copy(knights = updated, uiMode = UiMode.IDLE)
                }
                SoundSynthesizer.sfxKnightAction()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Deserter: $oppName's ${target.tierName} Knight defected to $who!", AncientGlyph.HELMET)
                updateAwardsAndCheckState()
            }
            else -> {}
        }
    }

    fun setSetupRouteIsShip(useShip: Boolean) {
        val s = _state.value
        if (!s.board.expansionMode.hasSeafarers) return
        if (s.setupRouteIsShip == useShip) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(setupRouteIsShip = useShip) }
    }

    fun onEdgeTapped(eid: Int, preferShip: Boolean? = null) {
        val s = _state.value
        if (s.uiMode == UiMode.EARTHQUAKE_DAMAGE_ROAD) {
            val eqPid = s.pendingEarthquakePlayers.firstOrNull() ?: return
            if (s.playMode.isRemoteClient) {
                if (s.localSeatId != eqPid) return
                sendRemoteClientAction("TAP_EDGE", mapOf("eid" to eid))
                return
            }
            if (s.playMode == PlayMode.PASS_AND_PLAY && s.handoffCurtain != null) return
            val actor = currentActorSeat(s)
            if (actor != eqPid) return
            if (s.roads[eid] != eqPid || eid in s.damagedRoads) return
            SoundSynthesizer.sfxRobberSlam()
            if (isLocalHudPlayer(eqPid, s)) emitHaptic(TactilePulse.HEAVY_IMPACT)
            val remaining = s.pendingEarthquakePlayers.drop(1)
            _state.update { st ->
                st.copy(
                    damagedRoads = st.damagedRoads + eid,
                    pendingEarthquakePlayers = remaining,
                    uiMode = if (remaining.isEmpty()) UiMode.IDLE else UiMode.EARTHQUAKE_DAMAGE_ROAD
                )
            }
            addLog("Earthquake damaged ${actorLabel(eqPid, s)}'s road (repair: 1 Lumber + 1 Brick).", AncientGlyph.EARTHQUAKE)
            if (remaining.isEmpty()) {
                val def = earthquakeDeferred
                earthquakeDeferred = null
                if (def != null) {
                    def.complete(Unit)
                } else {
                    val curr = _state.value
                    if (curr.phase != GamePhase.GAMEOVER &&
                        curr.players.getOrNull(curr.currentPlayer)?.isHuman != true
                    ) {
                        runAITurn()
                    }
                }
            } else {
                val nextPid = remaining.first()
                if (_state.value.playMode == PlayMode.PASS_AND_PLAY) {
                    val nextName = _state.value.players.getOrNull(nextPid)?.name ?: "Player ${nextPid + 1}"
                    triggerPassAndPlayHandoffIfNeeded(
                        targetPid = nextPid,
                        reason = "Earthquake: $nextName",
                        subtitle = "Tap one of your roads to mark it as damaged"
                    )
                }
            }
            return
        }

        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("TAP_EDGE", mapOf("eid" to eid, "asShip" to (preferShip ?: s.setupRouteIsShip)))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val who = actorLabel(pid, s)
        val isLocal = isLocalHudPlayer(pid, s)

        when (s.uiMode) {
            UiMode.SETUP_ROAD -> {
                val validRoads = CatanRulesEngine.getValidRoadEdges(pid, s.setupLastSettlement, s.board, s.buildings, s.roads, s.ships, s.knights)
                val validShips = if (s.board.expansionMode.hasSeafarers && s.players[pid].shipsLeft > 0) {
                    ExpansionRulesEngine.getValidShipEdges(pid, s.setupLastSettlement, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                } else emptyList()
                val edge = s.board.edges.getOrNull(eid) ?: return
                val wantShip = preferShip ?: s.setupRouteIsShip
                val placeShip = when {
                    edge.edgeTerrain == EdgeTerrain.SEA && validShips.contains(eid) -> true
                    wantShip && validShips.contains(eid) -> true
                    !wantShip && validRoads.contains(eid) -> false
                    validShips.contains(eid) -> true
                    validRoads.contains(eid) -> false
                    else -> return
                }
                if (placeShip) {
                    placeShipInternal(pid, eid, isFree = true)
                    addLog("$who launched a starting coastal Ship.", AncientGlyph.SHIP)
                    advanceSetup()
                } else {
                    placeRoadInternal(pid, eid, isFree = true)
                    addLog("$who placed a starting settlement & road.", AncientGlyph.ROAD)
                    advanceSetup()
                }
            }
            UiMode.BUILD_ROAD -> {
                val valid = CatanRulesEngine.getValidRoadEdges(pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.damagedRoads)
                if (!valid.contains(eid)) return
                recordUndoAction(s = s, actionLabel = "Road", restoreUiMode = UiMode.IDLE)
                placeRoadInternal(pid, eid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("$who built a Road!", AncientGlyph.ROAD)
                checkVictory()
            }
            UiMode.REPAIR_DAMAGED_ROAD -> {
                if (s.roads[eid] != pid || eid !in s.damagedRoads) return
                if (!CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_ROAD)) return
                recordUndoAction(s = s, actionLabel = "Repair Road", restoreUiMode = UiMode.IDLE)
                _state.update { st ->
                    val p = st.players[pid]
                    val newRes = CatanRulesEngine.spendResources(p.res, BUILD_COST_ROAD)
                    val newPlayers = st.players.toMutableList().apply { set(pid, p.copy(res = newRes)) }
                    st.copy(
                        players = newPlayers,
                        damagedRoads = st.damagedRoads - eid,
                        uiMode = UiMode.IDLE
                    )
                }
                SoundSynthesizer.sfxBuildRoad()
                if (isLocal) {
                    emitHaptic(TactilePulse.BRONZE_CONFIRM)
                    spawnCardDelta(ResourceType.LUMBER, -1)
                    spawnCardDelta(ResourceType.BRICK, -1)
                }
                addLog("$who repaired a damaged road!", AncientGlyph.WRENCH)
            }
            UiMode.BUILD_SHIP -> {
                val valid = ExpansionRulesEngine.getValidShipEdges(pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (!valid.contains(eid)) return
                if (!CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_SHIP) || s.players[pid].shipsLeft <= 0) return
                recordUndoAction(s = s, actionLabel = "Ship", restoreUiMode = UiMode.IDLE)
                placeShipInternal(pid, eid, isFree = false)
                _state.update { it.copy(uiMode = UiMode.IDLE) }
                addLog("$who built a Ship!", AncientGlyph.SHIP)
                checkVictory()
            }
            UiMode.FREE_SHIP_FISH -> {
                val valid = ExpansionRulesEngine.getValidShipEdges(pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (!valid.contains(eid) || s.players[pid].shipsLeft <= 0) return
                placeShipInternal(pid, eid, isFree = true)
                val left = (_state.value.freeShipsFishLeft - 1).coerceAtLeast(0)
                _state.update {
                    it.copy(
                        freeShipsFishLeft = left,
                        uiMode = if (left > 0) UiMode.FREE_SHIP_FISH else UiMode.IDLE
                    )
                }
                addLog("$who launched a free Ship using Fish!", AncientGlyph.SHIP)
                checkVictory()
            }
            UiMode.MOVE_SHIP_SELECT -> {
                val movable = ExpansionRulesEngine.getMovableShipEdges(pid, s.turnNumber, s.board, s.buildings, s.ships, s.pirateHex)
                if (!movable.contains(eid)) return
                val dests = ExpansionRulesEngine.getValidMoveShipDestinations(pid, eid, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (dests.isEmpty()) return
                SoundSynthesizer.sfxBronzeLatch()
                if (isLocal) emitHaptic(TactilePulse.STONE_TAP)
                _state.update { it.copy(selectedMoveShipEdge = eid, uiMode = UiMode.MOVE_SHIP_DEST) }
            }
            UiMode.MOVE_SHIP_DEST -> {
                val src = s.selectedMoveShipEdge ?: return
                val dests = ExpansionRulesEngine.getValidMoveShipDestinations(pid, src, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                if (!dests.contains(eid)) return
                recordUndoAction(s = s, actionLabel = "Move Ship", restoreUiMode = UiMode.IDLE)
                _state.update { st ->
                    val oldShip = st.ships[src] ?: ShipPiece(pid, st.turnNumber)
                    val updated = (st.ships - src) + (eid to oldShip)
                    st.copy(ships = updated, shipMovedThisTurn = true, selectedMoveShipEdge = null, uiMode = UiMode.IDLE)
                }
                spawnPieceAnim(
                    kind = BoardPieceAnimKind.SHIP_GLIDE,
                    edgeId = eid,
                    fromEdgeId = src,
                    ownerId = pid,
                    durationMs = 360
                )
                SoundSynthesizer.sfxMoveShip()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("$who sailed a Ship to a new sea lane.", AncientGlyph.SHIP)
                revealAdjacentFogHexes(pid, eid)
                updateAwardsAndCheckState()
                checkVictory()
            }
            UiMode.FREE_ROAD -> {
                val validRoads = CatanRulesEngine.getValidRoadEdges(pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.damagedRoads)
                val validShips = if (s.board.expansionMode.hasSeafarers && s.players[pid].shipsLeft > 0) {
                    ExpansionRulesEngine.getValidShipEdges(pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex)
                } else emptyList()
                val edge = s.board.edges.getOrNull(eid) ?: return
                val wantShip = preferShip ?: s.setupRouteIsShip

                val placeShip = when {
                    edge.edgeTerrain == EdgeTerrain.SEA && validShips.contains(eid) -> true
                    wantShip && validShips.contains(eid) -> true
                    !wantShip && validRoads.contains(eid) -> false
                    validShips.contains(eid) -> true
                    validRoads.contains(eid) -> false
                    else -> return
                }

                recordUndoAction(
                    s = s,
                    actionLabel = if (placeShip) "Free Ship" else "Free Road",
                    restoreUiMode = UiMode.FREE_ROAD
                )
                if (placeShip) {
                    placeShipInternal(pid, eid, isFree = true)
                } else {
                    placeRoadInternal(pid, eid, isFree = true)
                }
                val afterState = _state.value
                val left = (afterState.freeRoadsLeft - 1).coerceAtLeast(0)
                val moreRoads = afterState.players[pid].roadsLeft > 0 &&
                    CatanRulesEngine.getValidRoadEdges(pid, null, afterState.board, afterState.buildings, afterState.roads, afterState.ships, afterState.knights, afterState.damagedRoads).isNotEmpty()
                val moreShips = afterState.board.expansionMode.hasSeafarers && afterState.players[pid].shipsLeft > 0 &&
                    ExpansionRulesEngine.getValidShipEdges(pid, null, afterState.board, afterState.buildings, afterState.roads, afterState.ships, afterState.knights, afterState.pirateHex).isNotEmpty()
                if (left > 0 && (moreRoads || moreShips)) {
                    val autoShip = !moreRoads && moreShips
                    _state.update {
                        it.copy(
                            freeRoadsLeft = left,
                            setupRouteIsShip = if (autoShip) true else if (!moreShips) false else it.setupRouteIsShip
                        )
                    }
                    addLog(
                        if (placeShip) "$who launched a free Ship ($left left)." else "$who placed a free Road ($left left).",
                        if (placeShip) AncientGlyph.SHIP else AncientGlyph.ROAD
                    )
                } else {
                    _state.update { it.copy(freeRoadsLeft = 0, setupRouteIsShip = false, uiMode = UiMode.IDLE) }
                }
                checkVictory()
            }
            UiMode.DIPLOMAT_REMOVE_ROAD -> {
                val removable = ExpansionRulesEngine.getRemovableDiplomatRoads(s.board, s.buildings, s.roads)
                if (!removable.contains(eid)) return
                val owner = s.roads[eid] ?: return
                recordUndoAction(s = s, actionLabel = "Diplomat", restoreUiMode = UiMode.DIPLOMAT_REMOVE_ROAD)
                _state.update { st ->
                    val ownerP = st.players[owner]
                    val newPlayers = st.players.toMutableList().apply {
                        set(owner, ownerP.copy(roadsLeft = (ownerP.roadsLeft + 1).coerceAtMost(15)))
                    }
                    st.copy(
                        players = newPlayers,
                        roads = st.roads - eid,
                        damagedRoads = st.damagedRoads - eid,
                        freeRoadsLeft = if (owner == pid) 1 else 0,
                        uiMode = if (owner == pid) UiMode.FREE_ROAD else UiMode.IDLE
                    )
                }
                SoundSynthesizer.sfxUndo()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                val msg = if (owner == pid) {
                    "Diplomat removed $who's road — place 1 free road!"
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
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("TAP_HEX", mapOf("hexId" to hexId))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val who = actorLabel(pid, s)
        val isLocal = isLocalHudPlayer(pid, s)
        val hex = s.board.hexes.getOrNull(hexId) ?: return

        when (s.uiMode) {
            UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE -> {
                if (hex.isFog) return
                if (hex.isVisibleWater && s.board.expansionMode.hasSeafarers && s.uiMode == UiMode.MOVE_ROBBER_OR_PIRATE) {
                    val validPirateHexes = TradersRulesEngine.getValidPirateHexes(
                        moverId = pid,
                        currentPirateHex = s.pirateHex,
                        board = s.board,
                        players = s.players,
                        buildings = s.buildings,
                        ships = s.ships,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        metropolises = s.metropolises,
                        merchant = s.merchant,
                        harbormasterOwner = s.harbormasterOwner
                    )
                    if (hexId !in validPirateHexes) return
                    recordUndoAction(s = s, actionLabel = "Move Pirate", restoreUiMode = s.uiMode)
                    activeTurnJob = viewModelScope.launch {
                        _state.update { it.copy(busy = true, uiMode = UiMode.IDLE) }
                        executePirateArrival(thiefId = pid, targetSeaHexId = hexId)
                        _state.update { it.copy(busy = false) }
                    }
                } else if (hex.isVisibleLand && hex.terrain.isRobberAllowed) {
                    val validRobberHexes = TradersRulesEngine.getValidRobberHexes(
                        moverId = pid,
                        currentRobberHex = s.robberHex,
                        board = s.board,
                        players = s.players,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        metropolises = s.metropolises,
                        merchant = s.merchant,
                        harbormasterOwner = s.harbormasterOwner
                    )
                    if (hexId !in validRobberHexes) return
                    recordUndoAction(s = s, actionLabel = "Move Robber", restoreUiMode = s.uiMode)
                    val isBishop = s.bishopMoveActive
                    activeTurnJob = viewModelScope.launch {
                        _state.update { it.copy(busy = true, uiMode = UiMode.IDLE, bishopMoveActive = false) }
                        executeRobberArrival(thiefId = pid, targetHexId = hexId, stealFromAll = isBishop)
                        _state.update { it.copy(busy = false) }
                    }
                }
            }
            UiMode.PLACE_MERCHANT -> {
                val valid = ExpansionRulesEngine.getValidMerchantHexes(pid, s.board, s.buildings)
                if (!valid.contains(hexId)) return
                recordUndoAction(s = s, actionLabel = "Place Merchant", restoreUiMode = UiMode.PLACE_MERCHANT)
                _state.update { it.copy(merchant = MerchantPiece(pid, hexId), uiMode = UiMode.IDLE) }
                SoundSynthesizer.sfxBronzeLatch()
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("$who placed the Merchant on ${hex.terrain.resource?.displayName ?: "Land"} (+1 VP & 2:1 trades)!", AncientGlyph.TRADE_SHIP)
                checkVictory()
            }
            UiMode.INVENTOR_PICK_HEX_1 -> {
                val valid = ExpansionRulesEngine.getValidInventorHexes(s.board)
                if (!valid.contains(hexId)) return
                SoundSynthesizer.sfxStoneButtonClick()
                if (isLocal) emitHaptic(TactilePulse.STONE_TAP)
                _state.update { it.copy(inventorFirstHexId = hexId, uiMode = UiMode.INVENTOR_PICK_HEX_2) }
            }
            UiMode.INVENTOR_PICK_HEX_2 -> {
                val firstId = s.inventorFirstHexId ?: return
                val valid = ExpansionRulesEngine.getValidInventorHexes(s.board)
                if (!valid.contains(hexId) || hexId == firstId) return
                recordUndoAction(s = s, actionLabel = "Inventor Swap", restoreUiMode = UiMode.INVENTOR_PICK_HEX_1)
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
                if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
                addLog("Inventor swapped number tokens $n1 and $n2!", AncientGlyph.TOKEN_NUMBER)
            }
            else -> {}
        }
    }

    fun toggleBuildMode(targetMode: UiMode) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || !s.isLocalPlayersTurn || !s.hasRolled) return
            SoundSynthesizer.sfxBronzeLatch()
            emitHaptic(TactilePulse.STONE_TAP)
            sendRemoteClientAction("TOGGLE_BUILD_MODE", mapOf("mode" to targetMode.name))
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || !s.hasRolled) return
        if (targetMode == UiMode.BUILD_ROAD &&
            TradersRulesEngine.hasDamagedRoad(s.currentPlayer, s.roads, s.damagedRoads)
        ) {
            SoundSynthesizer.sfxTradeRejected()
            if (isLocalHudPlayer(s.currentPlayer, s)) emitHaptic(TactilePulse.REJECT)
            addLog("Repair your Earthquake-damaged road (1 Lumber + 1 Brick) before building new roads!", AncientGlyph.WRENCH)
            return
        }
        val arming = s.uiMode != targetMode
        if (isLocalHudPlayer(s.currentPlayer, s)) {
            if (arming) SoundSynthesizer.sfxBronzeLatch() else SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
        }
        _state.update {
            it.copy(
                uiMode = if (it.uiMode == targetMode) UiMode.IDLE else targetMode,
                selectedMoveShipEdge = null,
                selectedKnightVertex = null,
                highlightedKnightVertex = null
            )
        }
    }

    fun cancelBuildMode() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("CANCEL_BUILD_MODE")
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val cancelable = setOf(
            UiMode.BUILD_ROAD, UiMode.REPAIR_DAMAGED_ROAD, UiMode.BUILD_SETTLEMENT, UiMode.BUILD_CITY,
            UiMode.BUILD_SHIP, UiMode.MOVE_SHIP_SELECT, UiMode.MOVE_SHIP_DEST,
            UiMode.PLACE_KNIGHT, UiMode.MOVE_KNIGHT_DEST, UiMode.BUILD_CITY_WALL
        )
        if (s.uiMode in cancelable) {
            if (isLocalHudPlayer(s.currentPlayer, s)) {
                SoundSynthesizer.sfxStoneButtonClick()
                emitHaptic(TactilePulse.STONE_TAP)
            }
            _state.update {
                it.copy(
                    uiMode = UiMode.IDLE,
                    selectedMoveShipEdge = null,
                    selectedKnightVertex = null,
                    highlightedKnightVertex = null,
                    previewedVertexId = null
                )
            }
        }
    }

    // =========================================================================
    // SETUP / BUILD PIP-SUM PREVIEW, IDLE BOARD INSPECTION & PLAYER SPOTLIGHT
    // =========================================================================
    fun onBoardVertexTapInteractive(vid: Int) {
        val s = _state.value
        val isPreviewEligible = s.uiMode == UiMode.SETUP_SETTLEMENT || s.uiMode == UiMode.BUILD_SETTLEMENT
        if (!isPreviewEligible || !s.isLocalPlayersTurn) {
            onVertexTapped(vid)
            return
        }
        val valid = CatanRulesEngine.getValidSettlementVertices(
            pid = s.currentPlayer,
            isSetup = s.phase == GamePhase.SETUP,
            board = s.board,
            buildings = s.buildings,
            roads = s.roads,
            ships = s.ships,
            knights = s.knights
        )
        if (vid !in valid) return

        if (s.previewedVertexId == vid) {
            // Second tap on the same intersection confirms placement immediately
            _state.update { it.copy(previewedVertexId = null) }
            onVertexTapped(vid)
        } else {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
            _state.update { it.copy(previewedVertexId = vid, inspectTarget = null, spotlightPlayerId = null) }
        }
    }

    fun confirmPreviewedVertex() {
        val vid = _state.value.previewedVertexId ?: return
        _state.update { it.copy(previewedVertexId = null) }
        onVertexTapped(vid)
    }

    fun clearVertexPreview() {
        if (_state.value.previewedVertexId != null) {
            SoundSynthesizer.sfxStoneButtonClick()
            _state.update { it.copy(previewedVertexId = null) }
        }
    }

    fun inspectHex(hexId: Int) {
        val s = _state.value
        if (s.uiMode != UiMode.IDLE || hexId !in s.board.hexes.indices) return
        val current = s.inspectTarget
        if (current is BoardInspectTarget.Hex && current.hexId == hexId) {
            _state.update { it.copy(inspectTarget = null) }
            return
        }
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(inspectTarget = BoardInspectTarget.Hex(hexId), spotlightPlayerId = null) }
    }

    fun inspectHarbor(edgeId: Int) {
        val s = _state.value
        if (s.uiMode != UiMode.IDLE) return
        if (s.board.harbors.none { it.edgeId == edgeId }) return
        val current = s.inspectTarget
        if (current is BoardInspectTarget.Harbor && current.edgeId == edgeId) {
            _state.update { it.copy(inspectTarget = null) }
            return
        }
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(inspectTarget = BoardInspectTarget.Harbor(edgeId), spotlightPlayerId = null) }
    }

    fun clearBoardInspection() {
        val s = _state.value
        if (s.inspectTarget != null || s.spotlightPlayerId != null) {
            _state.update { it.copy(inspectTarget = null, spotlightPlayerId = null) }
        }
    }

    fun togglePlayerSpotlight(playerId: Int) {
        val s = _state.value
        if (playerId !in s.players.indices) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        val next = if (s.spotlightPlayerId == playerId) null else playerId
        _state.update { it.copy(spotlightPlayerId = next, inspectTarget = null) }
    }

    fun clearPlayerSpotlight() {
        if (_state.value.spotlightPlayerId != null) {
            _state.update { it.copy(spotlightPlayerId = null) }
        }
    }

    // =========================================================================
    // ANIMATED DICE ROLL, RESOURCE PRODUCTION & ROBBER SEQUENCE
    // =========================================================================
    fun rollDiceAction() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || s.hasRolled || !s.isLocalPlayersTurn) return
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            sendRemoteClientAction("ROLL_DICE")
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || s.hasRolled) return
        val rollerPid = s.currentPlayer

        if (isLocalHudPlayer(rollerPid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        clearUndoHistory()
        activeTurnJob = viewModelScope.launch {
            val override = _state.value.alchemistOverride
            _state.update {
                it.copy(
                    busy = true,
                    uiMode = UiMode.IDLE,
                    hasRolled = true,
                    alchemistOverride = null,
                    rollHarvestBanner = null,
                    progressCardReveal = null,
                    activeEventOverlay = null,
                    harvestGlowResources = emptyMap(),
                    harvestGlowCommodities = emptyMap()
                )
            }
            executeTurnRollSequence(rollerPid = rollerPid, alchemistOverride = override)
            _state.update { it.copy(busy = false) }
        }
    }

    private suspend fun executeTurnRollSequence(
        rollerPid: Int,
        alchemistOverride: Pair<Int, Int>?
    ): Boolean {
        val st0 = _state.value
        val isCk = st0.board.expansionMode.hasCitiesAndKnights
        val eventDie = if (isCk) ExpansionRulesEngine.rollEventDie() else null

        if (st0.tradersConfig.enableEventCards && alchemistOverride == null) {
            val draw = TradersRulesEngine.drawNextEventCard(st0.eventDeck)
            val card = draw.card
            val (d1, d2) = TradersRulesEngine.synthesizeDiceForSum(card.number)
            val sum = card.number
            val rollRecord = DiceRollRecord(
                id = animIdCounter++,
                turnNumber = st0.turnNumber,
                rollerId = rollerPid,
                die1 = d1,
                die2 = d2,
                eventDie = eventDie
            )
            val remainingBeforeNewYear = TradersRulesEngine.cardsRemainingBeforeNewYear(draw.remainingDeck)
            val overlayId = animIdCounter++
            val roller = st0.players[rollerPid]
            val initialOverlay = EventCardOverlayState(
                id = overlayId,
                card = card,
                rollerName = roller.name,
                isHuman = roller.isHuman,
                newYearReshuffled = draw.triggeredNewYearReshuffle,
                eventOutcomeNote = "",
                eventDie = eventDie,
                redDie = if (eventDie != null) d2 else null,
                cardsRemainingBeforeNewYear = remainingBeforeNewYear
            )
            _state.update {
                it.copy(
                    eventDeck = draw.remainingDeck,
                    lastRoll = d1 to d2,
                    lastEventDie = eventDie,
                    lastRedDie = if (eventDie != null) d2 else null,
                    recentRolls = (listOf(rollRecord) + it.recentRolls).take(5),
                    rollCounts = it.rollCounts + (sum to ((it.rollCounts[sum] ?: 0) + 1)),
                    activeEventOverlay = initialOverlay
                )
            }
            if (draw.triggeredNewYearReshuffle) {
                addLog("New Year! Event Card deck reshuffled (bottom 5 set aside).", AncientGlyph.EVENT_CARD)
            }
            SoundSynthesizer.sfxDevCard(hushed = !roller.isHuman)
            if (roller.isHuman) emitHaptic(TactilePulse.STONE_TAP)
            addLog(
                "${roller.name} drew Event Card: ${card.kind.title} (${card.number}) — ${card.kind.subtitle}",
                card.kind.glyph
            )
            delay(speedDelay(1350))

            // 1) ALWAYS resolve the Event Card's event FIRST before production
            val eventSummary = resolveEventCardEffect(card = card, rollerPid = rollerPid)
            if (eventSummary != null) {
                _state.update { st ->
                    if (st.activeEventOverlay?.id == overlayId) {
                        st.copy(activeEventOverlay = st.activeEventOverlay.copy(eventOutcomeNote = eventSummary))
                    } else st
                }
            }
            if (checkVictory()) {
                _state.update { it.copy(activeEventOverlay = null) }
                return true
            }

            // 2) Resolve C&K Event Die alongside the Event Card
            var ckEventNote: String? = null
            if (eventDie != null) {
                ckEventNote = resolveEventDie(
                    eventDie = eventDie,
                    redDie = d2,
                    rollerName = _state.value.players[rollerPid].name,
                    rolledByLocal = isLocalHudPlayer(rollerPid)
                )
                if (checkVictory()) {
                    _state.update { it.copy(activeEventOverlay = null) }
                    return true
                }
            }

            // Dismiss overlay after event resolves so board production is unobstructed
            viewModelScope.launch {
                delay(speedDelay(1200))
                _state.update { st -> if (st.activeEventOverlay?.id == overlayId) st.copy(activeEventOverlay = null) else st }
            }

            val combinedNote = listOfNotNull(
                if (card.kind != EventCardKind.CALM_HARVEST && card.kind != EventCardKind.ROBBER_ATTACK) {
                    eventSummary ?: card.kind.title
                } else null,
                ckEventNote
            ).joinToString(" • ").ifBlank { null }

            // 3) Resolve Resource & Fish Production SECOND (or Robber on 7)
            if (sum == 7) {
                handleSevenRoll(rollerId = rollerPid)
            } else {
                produceResourcesForRoll(
                    roll = sum,
                    die1 = d1,
                    die2 = d2,
                    eventDie = eventDie,
                    eventNote = combinedNote
                )
            }
            return checkVictory()
        }

        // Standard 2d6 dice roll (or C&K Alchemist override)
        val d1 = alchemistOverride?.first ?: Random.nextInt(1, 7)
        val d2 = alchemistOverride?.second ?: Random.nextInt(1, 7)
        val sum = d1 + d2

        animateDiceRoll(rollerId = rollerPid, d1 = d1, d2 = d2, eventDie = eventDie)
        var eventNote: String? = null
        if (eventDie != null) {
            eventNote = resolveEventDie(
                eventDie = eventDie,
                redDie = d2,
                rollerName = _state.value.players[rollerPid].name,
                rolledByLocal = isLocalHudPlayer(rollerPid)
            )
            if (checkVictory()) return true
        }
        if (sum == 7) {
            handleSevenRoll(rollerId = rollerPid)
        } else {
            produceResourcesForRoll(
                roll = sum,
                die1 = d1,
                die2 = d2,
                eventDie = eventDie,
                eventNote = eventNote
            )
        }
        return checkVictory()
    }

    private suspend fun resolveEventCardEffect(card: EventCard, rollerPid: Int): String? {
        val s = _state.value
        val mode = s.board.expansionMode
        val order = s.turnOrder.ifEmpty { s.players.map { it.id } }
        val startIdx = order.indexOf(rollerPid).let { if (it >= 0) it else 0 }
        val orderedPids = List(order.size) { offset -> order[(startIdx + offset) % order.size] }

        return when (card.kind) {
            EventCardKind.NEW_YEAR,
            EventCardKind.CALM_HARVEST,
            EventCardKind.ROBBER_ATTACK -> null

            EventCardKind.ROBBER_FLEES -> {
                if (s.robberHex >= 0) {
                    _state.update { it.copy(robberHex = -1) }
                    SoundSynthesizer.sfxRobberSlam()
                    val msg = "The Robber fled off the island before production!"
                    addLog(msg, AncientGlyph.ROBBER)
                    msg
                } else {
                    "The Robber is already off the island."
                }
            }

            EventCardKind.EPIDEMIC -> {
                _state.update { it.copy(epidemicActiveThisRoll = true) }
                val msg = "Epidemic: Cities produce only 1 resource (no commodities) this turn."
                addLog(msg, AncientGlyph.EVENT_CARD)
                msg
            }

            EventCardKind.EARTHQUAKE -> {
                val humanNeedsPick = mutableListOf<Int>()
                val autoDamagedNames = mutableListOf<String>()
                val autoDamagedEdges = mutableSetOf<Int>()
                for (pid in orderedPids) {
                    val undamaged = TradersRulesEngine.getUndamagedRoadsForPlayer(pid, s.roads, s.damagedRoads)
                    if (undamaged.isEmpty()) continue
                    val player = s.players[pid]
                    if (!player.isHuman || undamaged.size == 1) {
                        val chosenEdge = undamaged.first()
                        autoDamagedEdges.add(chosenEdge)
                        autoDamagedNames.add(player.name)
                    } else {
                        humanNeedsPick.add(pid)
                    }
                }
                if (autoDamagedEdges.isNotEmpty()) {
                    _state.update { it.copy(damagedRoads = it.damagedRoads + autoDamagedEdges) }
                    SoundSynthesizer.sfxRobberSlam()
                    addLog(
                        "Earthquake damaged a road for: ${autoDamagedNames.joinToString(", ")}.",
                        AncientGlyph.EARTHQUAKE
                    )
                }
                if (humanNeedsPick.isNotEmpty()) {
                    val deferred = CompletableDeferred<Unit>()
                    earthquakeDeferred = deferred
                    val firstHuman = humanNeedsPick.first()
                    if (s.playMode == PlayMode.PASS_AND_PLAY) {
                        triggerPassAndPlayHandoffIfNeeded(
                            targetPid = firstHuman,
                            reason = "Earthquake: ${s.players[firstHuman].name}",
                            subtitle = "Tap one of your roads to mark it as damaged"
                        )
                    }
                    _state.update {
                        it.copy(
                            pendingEarthquakePlayers = humanNeedsPick,
                            uiMode = UiMode.EARTHQUAKE_DAMAGE_ROAD
                        )
                    }
                    addLog(
                        "Earthquake! ${s.players[firstHuman].name}, tap one of your roads to damage it.",
                        AncientGlyph.EARTHQUAKE
                    )
                    deferred.await()
                    if (s.playMode == PlayMode.PASS_AND_PLAY && s.players.getOrNull(rollerPid)?.isHuman == true) {
                        triggerPassAndPlayHandoffIfNeeded(
                            targetPid = rollerPid,
                            reason = "Return to ${s.players[rollerPid].name}",
                            subtitle = "Continue your turn"
                        )
                    }
                }
                if (autoDamagedEdges.isEmpty() && humanNeedsPick.isEmpty()) {
                    "Earthquake struck, but no undamaged roads were affected."
                } else {
                    "Earthquake damaged roads! Repair for 1 Lumber + 1 Brick before building new roads."
                }
            }

            EventCardKind.PLENTIFUL_YEAR -> {
                val humanPicks = linkedMapOf<Int, Int>()
                for (pid in orderedPids) {
                    val p = _state.value.players[pid]
                    if (p.isHuman) {
                        humanPicks[pid] = 1
                    } else {
                        grantAiChoiceResource(pid, "Plentiful Year")
                    }
                }
                if (humanPicks.isNotEmpty()) {
                    resolveHumanGoldPicks(humanPicks, "Plentiful Year", rollerPid)
                }
                "Plentiful Year: Every settler gained 1 resource of choice!"
            }

            EventCardKind.TOURNAMENT -> {
                val scores = s.players.associate { p ->
                    p.id to TradersRulesEngine.computeEventKnightScore(
                        pid = p.id,
                        players = s.players,
                        knights = s.knights,
                        isCitiesAndKnights = mode.hasCitiesAndKnights
                    )
                }
                val maxScore = scores.values.maxOrNull() ?: 0
                if (maxScore <= 0) {
                    val msg = if (mode.hasCitiesAndKnights) {
                        "Tournament: No active Knights on the board."
                    } else {
                        "Tournament: No Knights have been played yet."
                    }
                    addLog(msg, AncientGlyph.SWORD)
                    msg
                } else {
                    val winners = orderedPids.filter { (scores[it] ?: 0) == maxScore }
                    val humanPicks = linkedMapOf<Int, Int>()
                    winners.forEach { pid ->
                        if (_state.value.players[pid].isHuman) {
                            humanPicks[pid] = 1
                        } else {
                            grantAiChoiceResource(pid, "Tournament")
                        }
                    }
                    if (humanPicks.isNotEmpty()) {
                        resolveHumanGoldPicks(humanPicks, "Tournament Reward", rollerPid)
                    }
                    val names = winners.joinToString(", ") { _state.value.players[it].name }
                    val metric = if (mode.hasCitiesAndKnights) "strength $maxScore" else "$maxScore knights"
                    val msg = "Tournament won by $names ($metric) — +1 resource of choice!"
                    addLog(msg, AncientGlyph.SWORD)
                    msg
                }
            }

            EventCardKind.CONFLICT -> {
                val scores = s.players.associate { p ->
                    p.id to TradersRulesEngine.computeEventKnightScore(
                        pid = p.id,
                        players = s.players,
                        knights = s.knights,
                        isCitiesAndKnights = mode.hasCitiesAndKnights
                    )
                }
                val maxScore = scores.values.maxOrNull() ?: 0
                if (maxScore <= 0) {
                    val msg = if (mode.hasCitiesAndKnights) {
                        "Conflict: No active Knights to claim spoils."
                    } else {
                        "Conflict: No played Knights to claim spoils."
                    }
                    addLog(msg, AncientGlyph.SWORD)
                    msg
                } else {
                    val winners = orderedPids.filter { (scores[it] ?: 0) == maxScore }
                    if (winners.size == 1) {
                        val winnerId = winners.first()
                        val stNow = _state.value
                        val victim = stNow.players
                            .filter { it.id != winnerId && it.totalCards > 0 }
                            .maxByOrNull { cand ->
                                ExpansionRulesEngine.calcTotalVP(
                                    pid = cand.id,
                                    includeSecret = false,
                                    players = stNow.players,
                                    buildings = stNow.buildings,
                                    longestRoadOwner = stNow.longestRoadOwner,
                                    largestArmyOwner = stNow.largestArmyOwner,
                                    metropolises = stNow.metropolises,
                                    merchant = stNow.merchant,
                                    harbormasterOwner = stNow.harbormasterOwner
                                ) * 100 + cand.totalCards
                            }
                        if (victim != null) {
                            performSteal(thiefId = winnerId, victimId = victim.id)
                            "${stNow.players[winnerId].name} took 1 card from ${victim.name}"
                        } else {
                            "Conflict: No rivals held cards to take."
                        }
                    } else {
                        val msg = "Conflict: Tied for most Knights — no card stolen."
                        addLog(msg, AncientGlyph.SWORD)
                        msg
                    }
                }
            }

            EventCardKind.TRADE_ADVANTAGE -> {
                val lrOwner = s.longestRoadOwner
                if (lrOwner == null) {
                    "Trade Advantage: No player currently holds Longest Road."
                } else {
                    val richestRival = s.players
                        .filter { it.id != lrOwner && it.totalCards > 0 }
                        .maxByOrNull { it.totalCards }
                    if (richestRival != null) {
                        performSteal(thiefId = lrOwner, victimId = richestRival.id)
                        "${s.players[lrOwner].name} (Longest Road) took 1 card from ${richestRival.name}!"
                    } else {
                        "Trade Advantage: No rival held cards to claim."
                    }
                }
            }

            EventCardKind.CALM_SEA -> {
                val harborScores = s.players.associate { p ->
                    p.id to TradersRulesEngine.computeHarborPoints(p.id, s.board, s.buildings)
                }
                val best = harborScores.values.maxOrNull() ?: 0
                if (best <= 0) {
                    "Calm Sea: No settlements on harbors yet."
                } else {
                    val winners = orderedPids.filter { (harborScores[it] ?: 0) == best }
                    val humanPicks = linkedMapOf<Int, Int>()
                    winners.forEach { pid ->
                        if (_state.value.players[pid].isHuman) {
                            humanPicks[pid] = 1
                        } else {
                            grantAiChoiceResource(pid, "Calm Sea")
                        }
                    }
                    if (humanPicks.isNotEmpty()) {
                        resolveHumanGoldPicks(humanPicks, "Calm Sea Bonus", rollerPid)
                    }
                    val names = winners.joinToString(", ") { _state.value.players[it].name }
                    val msg = "Calm Sea: $names ($best Harbor Pts) gained 1 resource!"
                    addLog(msg, AncientGlyph.HARBOR_PORT)
                    msg
                }
            }

            EventCardKind.GOOD_NEIGHBORS -> {
                val transfers = mutableListOf<Triple<Int, Int, ResourceType>>()
                for (i in order.indices) {
                    val fromPid = order[i]
                    val toPid = order[(i + 1) % order.size]
                    val giver = s.players[fromPid]
                    val res = ResourceType.entries
                        .filter { (giver.res[it] ?: 0) > 0 }
                        .maxByOrNull { giver.res[it] ?: 0 }
                    if (res != null && fromPid != toPid) {
                        transfers.add(Triple(fromPid, toPid, res))
                    }
                }
                if (transfers.isNotEmpty()) {
                    _state.update { st ->
                        val mutPlayers = st.players.toMutableList()
                        for ((fromPid, toPid, res) in transfers) {
                            val fromP = mutPlayers[fromPid]
                            mutPlayers[fromPid] = fromP.copy(
                                res = fromP.res + (res to ((fromP.res[res] ?: 1) - 1).coerceAtLeast(0))
                            )
                            val toP = mutPlayers[toPid]
                            mutPlayers[toPid] = toP.copy(
                                res = toP.res + (res to ((toP.res[res] ?: 0) + 1))
                            )
                        }
                        st.copy(players = mutPlayers)
                    }
                    val msg = "Good Neighbors: Every player with cards passed 1 resource clockwise."
                    addLog(msg, AncientGlyph.TRADE_SHIP)
                    msg
                } else {
                    "Good Neighbors: No players held resources to pass."
                }
            }

            EventCardKind.NEIGHBORLY_ASSISTANCE -> {
                val visVps = s.players.associate { p ->
                    p.id to ExpansionRulesEngine.calcTotalVP(
                        pid = p.id,
                        includeSecret = false,
                        players = s.players,
                        buildings = s.buildings,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        metropolises = s.metropolises,
                        merchant = s.merchant,
                        harbormasterOwner = s.harbormasterOwner
                    )
                }
                val maxVp = visVps.values.maxOrNull() ?: 0
                val minVp = visVps.values.minOrNull() ?: 0
                if (maxVp <= minVp) {
                    "Neighborly Assistance: All players are tied in visible VP."
                } else {
                    val leaders = orderedPids.filter { visVps[it] == maxVp }
                    val trailers = orderedPids.filter { visVps[it] == minVp }
                    var transferred = 0
                    _state.update { st ->
                        val mutPlayers = st.players.toMutableList()
                        for (leaderId in leaders) {
                            for (trailerId in trailers) {
                                val giver = mutPlayers[leaderId]
                                val res = ResourceType.entries
                                    .filter { (giver.res[it] ?: 0) > 0 }
                                    .maxByOrNull { giver.res[it] ?: 0 } ?: break
                                mutPlayers[leaderId] = giver.copy(
                                    res = giver.res + (res to ((giver.res[res] ?: 1) - 1).coerceAtLeast(0))
                                )
                                val receiver = mutPlayers[trailerId]
                                mutPlayers[trailerId] = receiver.copy(
                                    res = receiver.res + (res to ((receiver.res[res] ?: 0) + 1))
                                )
                                transferred++
                            }
                        }
                        st.copy(players = mutPlayers)
                    }
                    val msg = if (transferred > 0) {
                        "Neighborly Assistance: VP leaders donated $transferred resource${if (transferred > 1) "s" else ""} to trailing settlers."
                    } else {
                        "Neighborly Assistance: Leaders had no resources to donate."
                    }
                    addLog(msg, AncientGlyph.TRADE_SHIP)
                    msg
                }
            }
        }
    }

    private fun grantAiChoiceResource(pid: Int, sourceLabel: String) {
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
        addLog("$sourceLabel: ${_state.value.players[pid].name} took 1 ${picked.displayName}.", AncientGlyph.GOLD_COIN)
    }

    private suspend fun animateDiceRoll(rollerId: Int, d1: Int, d2: Int, eventDie: EventDieFace? = null) {
        val roller = _state.value.players[rollerId]
        val sum = d1 + d2
        val totalMs = if (roller.isHuman) 1050 else 880
        val steps = 11
        val stepDelay = speedDelay(totalMs / steps).coerceIn(55L, 145L)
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

        val curState = _state.value
        val eventSuffix = if (eventDie != null) " • RED $d2 • ${eventDie.displayName.uppercase()}" else ""
        val resultLabel = when {
            sum == 7 && curState.isRobberLockedOut -> "7 — DISCARD ONLY (ROBBER LOCKED)$eventSuffix"
            sum == 7 -> "7 — ROBBER STRIKES$eventSuffix"
            else -> "ROLLED $sum$eventSuffix"
        }
        val localPlayer = curState.players.getOrNull(curState.localSeatId)
        val cityGateMatchNote = if (eventDie?.track != null && localPlayer != null) {
            val track = eventDie.track
            val localLv = localPlayer.cityImprovements[track] ?: 0
            if (ExpansionRulesEngine.doesCityGateTrigger(d2, localLv)) {
                "CITY GATE TRIGGERED — YOUR ${track.displayName.uppercase()} LV $localLv!"
            } else {
                null
            }
        } else {
            null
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
                    eventDie = eventDie,
                    cityGateMatchNote = cityGateMatchNote
                )
            )
        }

        delay(speedDelay(if (sum == 7) 1300 else if (cityGateMatchNote != null) 1280 else 1080))
        _state.update { it.copy(diceOverlay = null) }
    }

    internal suspend fun resolveEventDie(
        eventDie: EventDieFace,
        redDie: Int,
        rollerName: String = "",
        rolledByLocal: Boolean = false
    ): String? {
        if (eventDie == EventDieFace.BARBARIAN_SHIP) {
            val nextPos = _state.value.barbarianPosition + 1
            _state.update { it.copy(barbarianPosition = nextPos) }
            if (nextPos >= 7) {
                resolveBarbarianRaid()
                return "Barbarian Fleet struck Catan!"
            } else {
                SoundSynthesizer.sfxBarbarianAdvance()
                addLog("Barbarian Fleet advances to step $nextPos / 7!", AncientGlyph.BARBARIAN)
                return "Barbarian Fleet advanced ($nextPos / 7)"
            }
        }

        val track = eventDie.track ?: return null
        val deckKey = when (track) {
            CityImprovementTrack.TRADE -> ProgressCardDeck.TRADE
            CityImprovementTrack.POLITICS -> ProgressCardDeck.POLITICS
            CityImprovementTrack.SCIENCE -> ProgressCardDeck.SCIENCE
        }
        val winners = mutableListOf<String>()
        val vpRevealedEvents = mutableListOf<Triple<Int, String, ProgressCardType>>()
        val offTurnOverflows = linkedMapOf<Int, ProgressCardType>()
        var localDrawnCard: ProgressCardType? = null
        var localTrackLevel = 0
        var localOrdinaryCountAfter = 0
        val curSnapshot = _state.value
        val localSeat = curSnapshot.localSeatId
        val activePlayerId = curSnapshot.currentPlayer
        _state.update { st ->
            val decks = st.progressDecks.toMutableMap()
            val deck = decks[deckKey]?.toMutableList() ?: mutableListOf()
            val updatedPlayers = st.players.map { p ->
                val lv = p.cityImprovements[track] ?: 0
                if (ExpansionRulesEngine.doesCityGateTrigger(redDie, lv) && deck.isNotEmpty()) {
                    val drawn = deck.removeAt(deck.lastIndex)
                    if (drawn.isVictoryPoint) {
                        // Rule 1: VP Progress Cards (Printer, Constitution) are revealed face up immediately
                        // in the player's play area, award +1 VP even off-turn, and never consume hand capacity.
                        vpRevealedEvents.add(Triple(p.id, p.name, drawn))
                        if (p.id == localSeat) {
                            localDrawnCard = drawn
                            localTrackLevel = lv
                            localOrdinaryCountAfter = p.ordinaryProgressCards.size
                            winners.add("You (${drawn.displayName} +1 VP)")
                        } else {
                            winners.add("${p.name} (${drawn.displayName} +1 VP)")
                        }
                        p.copy(revealedVpProgressCards = p.revealedVpProgressCards + drawn)
                    } else {
                        val nextHand = p.progressCards + drawn
                        val ordinaryAfter = nextHand.count { !it.isVictoryPoint }
                        if (p.id == localSeat) {
                            localDrawnCard = drawn
                            localTrackLevel = lv
                            localOrdinaryCountAfter = ordinaryAfter
                            winners.add("You (${drawn.displayName})")
                        } else {
                            winners.add(p.name)
                        }
                        if (p.id != activePlayerId && ordinaryAfter > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) {
                            offTurnOverflows[p.id] = drawn
                        }
                        p.copy(progressCards = nextHand)
                    }
                } else {
                    p
                }
            }
            decks[deckKey] = deck
            val revealCard = localDrawnCard?.takeIf { !offTurnOverflows.containsKey(localSeat) }
            st.copy(
                players = updatedPlayers,
                progressDecks = decks,
                progressCardReveal = if (revealCard != null) {
                    ProgressCardRevealState(
                        id = animIdCounter++,
                        card = revealCard,
                        eventDie = eventDie,
                        redDie = redDie,
                        playerTrackLevel = localTrackLevel,
                        rollerName = rollerName,
                        rolledByLocal = rolledByLocal,
                        holdsOverLimitAfterDraw = !revealCard.isVictoryPoint &&
                            localOrdinaryCountAfter > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS
                    )
                } else {
                    st.progressCardReveal
                }
            )
        }
        for ((vpPid, vpName, vpCard) in vpRevealedEvents) {
            spawnHudVpDelta(vpPid, +1, "+1 VP", vpCard.glyph)
            addLog("$vpName drew ${vpCard.displayName} and revealed it face up for +1 VP!", vpCard.glyph)
        }
        if (winners.isNotEmpty()) {
            SoundSynthesizer.sfxDevCard()
            if (localDrawnCard != null) emitHaptic(TactilePulse.BRONZE_CONFIRM)
            addLog("${eventDie.displayName} (Red $redDie): Progress Card drawn by ${winners.joinToString(", ")}!", eventDie.glyph)
        }
        if (offTurnOverflows.isNotEmpty()) {
            resolveOffTurnProgressCardOverflows(offTurnOverflows)
        }
        if (winners.isNotEmpty()) {
            val drawnLocal = localDrawnCard
            return if (drawnLocal != null) {
                if (drawnLocal.isVictoryPoint) {
                    "${eventDie.displayName} (Red $redDie): You revealed ${drawnLocal.displayName} face up (+1 VP)!"
                } else {
                    "${eventDie.displayName} (Red $redDie): You drew ${drawnLocal.displayName} (${track.displayName} Lv $localTrackLevel)!"
                }
            } else {
                "${eventDie.displayName} (Red $redDie): Drawn by ${winners.joinToString(", ")}"
            }
        }
        return "${eventDie.displayName} (Red $redDie): No City Gate triggered"
    }

    private suspend fun resolveOffTurnProgressCardOverflows(overflows: Map<Int, ProgressCardType?>) {
        if (overflows.isEmpty()) return
        val activeAtStart = _state.value.currentPlayer

        // 1. Resolve AI off-turn overflows immediately by returning a card face down to the bottom of its matching deck
        val humanOverflows = linkedMapOf<Int, ProgressCardType?>()
        for ((pid, newlyDrawn) in overflows) {
            val p = _state.value.players.getOrNull(pid) ?: continue
            if (p.ordinaryProgressCards.size <= ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) continue
            if (!p.isHuman) {
                enforceAiProgressCardHandLimit(pid)
            } else {
                humanOverflows[pid] = newlyDrawn
            }
        }
        if (humanOverflows.isEmpty()) return

        // 2. Prompt affected off-turn human players to view all 5 cards and return 1 face down to its deck bottom
        if (_state.value.playMode == PlayMode.PASS_AND_PLAY) {
            for ((pid, newlyDrawn) in humanOverflows) {
                val pNow = _state.value.players.getOrNull(pid) ?: continue
                if (pNow.ordinaryProgressCards.size <= ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) continue
                triggerPassAndPlayHandoffIfNeeded(
                    targetPid = pid,
                    reason = "Progress Card Limit: ${pNow.name}",
                    subtitle = "You hold ${pNow.ordinaryProgressCards.size} cards (max 4) — select 1 to return to its deck bottom"
                )
                val def = CompletableDeferred<Unit>()
                progressDiscardDeferred = def
                _state.update { st ->
                    st.copy(
                        pendingProgressCardDiscards = mapOf(pid to newlyDrawn),
                        activeModal = ActiveModal.ProgressCardOverflow(
                            newlyDrawnCard = newlyDrawn,
                            isEndTurnCheck = false
                        ),
                        progressCardReveal = null
                    )
                }
                def.await()
            }
            if (_state.value.players.getOrNull(activeAtStart)?.isHuman == true) {
                triggerPassAndPlayHandoffIfNeeded(
                    targetPid = activeAtStart,
                    reason = "Return to ${_state.value.players[activeAtStart].name}",
                    subtitle = "Continue your turn"
                )
            }
        } else {
            val def = CompletableDeferred<Unit>()
            progressDiscardDeferred = def
            _state.update { st ->
                val localOverflowCard = humanOverflows[st.localSeatId]
                val showLocalNow = humanOverflows.containsKey(st.localSeatId)
                st.copy(
                    pendingProgressCardDiscards = st.pendingProgressCardDiscards + humanOverflows,
                    activeModal = if (showLocalNow) {
                        ActiveModal.ProgressCardOverflow(
                            newlyDrawnCard = localOverflowCard,
                            isEndTurnCheck = false
                        )
                    } else {
                        st.activeModal
                    },
                    progressCardReveal = if (showLocalNow) null else st.progressCardReveal
                )
            }
            broadcastLanMatchStateNow()
            def.await()
        }
    }

    private fun enforceAiProgressCardHandLimit(pid: Int) {
        while (true) {
            val stNow = _state.value
            val ai = stNow.players.getOrNull(pid) ?: return
            if (ai.ordinaryProgressCards.size <= ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) return
            val dropIdx = ExpansionAiEngine.chooseProgressCardToReturn(
                ai = ai,
                board = stNow.board,
                buildings = stNow.buildings,
                roads = stNow.roads,
                ships = stNow.ships,
                knights = stNow.knights,
                cityWalls = stNow.cityWalls,
                players = stNow.players,
                metropolises = stNow.metropolises,
                merchant = stNow.merchant,
                longestRoadOwner = stNow.longestRoadOwner,
                largestArmyOwner = stNow.largestArmyOwner,
                harbormasterOwner = stNow.harbormasterOwner,
                damagedRoads = stNow.damagedRoads
            )
            if (dropIdx !in ai.progressCards.indices) return
            val returned = ai.progressCards[dropIdx]
            _state.update { st ->
                val p = st.players[pid]
                if (dropIdx !in p.progressCards.indices) return@update st
                val nextHand = p.progressCards.toMutableList().apply { removeAt(dropIdx) }
                val nextPlayers = st.players.toMutableList().apply { set(pid, p.copy(progressCards = nextHand)) }
                val nextDecks = ExpansionRulesEngine.returnProgressCardToDeckBottom(st.progressDecks, returned)
                st.copy(players = nextPlayers, progressDecks = nextDecks)
            }
            addLog(
                "${ai.name} returned 1 Progress Card face down to the bottom of the ${returned.deck.displayName} deck.",
                AncientGlyph.SCROLL
            )
        }
    }

    fun returnOverflowProgressCard(indexInHand: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("RETURN_PROGRESS_CARD", mapOf("idx" to indexInHand))
            return
        }
        val actorPid = currentActorSeat(s)
        val isPendingOffTurn = s.pendingProgressCardDiscards.containsKey(actorPid)
        val activeOverflowModal = s.activeModal as? ActiveModal.ProgressCardOverflow
        val isEndTurnBlock = activeOverflowModal?.isEndTurnCheck == true &&
            actorPid == s.currentPlayer &&
            !isPendingOffTurn
        if (!isPendingOffTurn && !isEndTurnBlock) return

        val p = s.players.getOrNull(actorPid) ?: return
        if (indexInHand !in p.progressCards.indices) return
        val returnedCard = p.progressCards[indexInHand]
        if (returnedCard.isVictoryPoint) return

        val isLocal = isLocalHudPlayer(actorPid, s)
        SoundSynthesizer.sfxDiscardFan()
        if (isLocal) emitHaptic(TactilePulse.STONE_TAP)

        var remainingOrdinary = 0
        _state.update { st ->
            val pNow = st.players[actorPid]
            if (indexInHand !in pNow.progressCards.indices) return@update st
            val nextHand = pNow.progressCards.toMutableList().apply { removeAt(indexInHand) }
            remainingOrdinary = nextHand.count { !it.isVictoryPoint }
            val nextPlayers = st.players.toMutableList().apply {
                set(actorPid, pNow.copy(progressCards = nextHand))
            }
            val nextDecks = ExpansionRulesEngine.returnProgressCardToDeckBottom(st.progressDecks, returnedCard)
            val resolvedForActor = remainingOrdinary <= ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS
            val nextPending = if (resolvedForActor) {
                st.pendingProgressCardDiscards - actorPid
            } else {
                st.pendingProgressCardDiscards + (actorPid to null)
            }
            val nextModal = when {
                !resolvedForActor && isLocalHudPlayer(actorPid, st) ->
                    ActiveModal.ProgressCardOverflow(newlyDrawnCard = null, isEndTurnCheck = isEndTurnBlock)
                resolvedForActor && (isLocalHudPlayer(actorPid, st) || isEndTurnBlock) -> null
                else -> st.activeModal
            }
            st.copy(
                players = nextPlayers,
                progressDecks = nextDecks,
                pendingProgressCardDiscards = nextPending,
                activeModal = nextModal
            )
        }

        addLog(
            "${actorLabel(actorPid)} returned 1 Progress Card face down to the bottom of the ${returnedCard.deck.displayName} deck.",
            AncientGlyph.SCROLL
        )

        if (_state.value.pendingProgressCardDiscards.isEmpty() && progressDiscardDeferred != null) {
            val def = progressDiscardDeferred
            progressDiscardDeferred = null
            def?.complete(Unit)
        } else if (isEndTurnBlock && remainingOrdinary <= ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) {
            SoundSynthesizer.sfxTurnEnd()
            if (isLocal) emitHaptic(TactilePulse.STONE_TAP)
            advanceToNextTurn()
        } else if (!s.playMode.isLan) {
            autoSaveNow()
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

            val raidVpReveals = mutableListOf<Triple<Int, String, ProgressCardType>>()
            val raidOffTurnOverflows = linkedMapOf<Int, ProgressCardType>()
            val activePlayerId = _state.value.currentPlayer
            var localHumanRewardCard: ProgressCardType? = null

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
                val rollerAtStart = _state.value.currentPlayer
                val drawNotes = mutableListOf<String>()
                var anyDeckEmptyBlock = false

                for (tid in topPlayers) {
                    val currentSt = _state.value
                    val availableDecks = ProgressCardDeck.entries.filter { (currentSt.progressDecks[it]?.isNotEmpty() == true) }
                    if (availableDecks.isEmpty()) {
                        anyDeckEmptyBlock = true
                        continue
                    }
                    val defender = currentSt.players[tid]
                    val chosenDeck = if (defender.isHuman) {
                        val deferred = CompletableDeferred<ProgressCardDeck>()
                        barbarianDeckPickDeferred = deferred
                        val pickerModal = ActiveModal.BarbarianRewardDeckPicker(
                            knightStrength = knightStrength,
                            barbarianStrength = barbStrength,
                            tiedDefenderNames = names
                        )
                        if (currentSt.playMode == PlayMode.PASS_AND_PLAY) {
                            triggerPassAndPlayHandoffIfNeeded(
                                targetPid = tid,
                                reason = "Barbarian Defense Reward: ${defender.name}",
                                subtitle = "Tied top defender — choose a Progress Card deck"
                            )
                        }
                        _state.update { st ->
                            val showModalNow = isLocalHudPlayer(tid, st)
                            st.copy(
                                pendingBarbarianDeckPicks = st.pendingBarbarianDeckPicks + (tid to pickerModal),
                                activeModal = if (showModalNow) pickerModal else st.activeModal
                            )
                        }
                        deferred.await()
                    } else {
                        // AI picks its highest-improved track deck if non-empty, otherwise largest deck
                        availableDecks.maxByOrNull { deck ->
                            val track = when (deck) {
                                ProgressCardDeck.TRADE -> CityImprovementTrack.TRADE
                                ProgressCardDeck.POLITICS -> CityImprovementTrack.POLITICS
                                ProgressCardDeck.SCIENCE -> CityImprovementTrack.SCIENCE
                            }
                            (defender.cityImprovements[track] ?: 0) * 100 + (currentSt.progressDecks[deck]?.size ?: 0)
                        } ?: availableDecks.first()
                    }

                    var drawnCard: ProgressCardType? = null
                    _state.update { st ->
                        val decks = st.progressDecks.toMutableMap()
                        val effectiveDeck = if ((decks[chosenDeck]?.isNotEmpty() == true)) {
                            chosenDeck
                        } else {
                            ProgressCardDeck.entries.firstOrNull { decks[it]?.isNotEmpty() == true }
                        }
                        if (effectiveDeck == null) {
                            st
                        } else {
                            val list = decks[effectiveDeck].orEmpty().toMutableList()
                            val card = list.removeAt(list.lastIndex)
                            drawnCard = card
                            decks[effectiveDeck] = list
                            val updated = st.players.toMutableList()
                            val targetP = updated[tid]
                            if (card.isVictoryPoint) {
                                raidVpReveals.add(Triple(tid, targetP.name, card))
                                updated[tid] = targetP.copy(revealedVpProgressCards = targetP.revealedVpProgressCards + card)
                            } else {
                                val nextHand = targetP.progressCards + card
                                if (tid != activePlayerId && nextHand.count { !it.isVictoryPoint } > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS) {
                                    raidOffTurnOverflows[tid] = card
                                }
                                updated[tid] = targetP.copy(progressCards = nextHand)
                            }
                            st.copy(players = updated, progressDecks = decks)
                        }
                    }

                    val card = drawnCard
                    if (card != null) {
                        val isLocalDef = isLocalHudPlayer(tid, _state.value)
                        SoundSynthesizer.sfxDevCard(hushed = !isLocalDef)
                        if (isLocalDef && !card.isVictoryPoint && tid !in raidOffTurnOverflows) {
                            localHumanRewardCard = card
                        }
                        val note = when {
                            card.isVictoryPoint -> "${defender.name}: ${card.displayName} (+1 VP)"
                            isLocalDef -> "${defender.name}: ${card.displayName} (${card.deck.displayName})"
                            else -> "${defender.name}: 1 ${card.deck.displayName} card"
                        }
                        drawNotes.add(note)
                    }
                }

                if (_state.value.playMode == PlayMode.PASS_AND_PLAY && _state.value.players.getOrNull(rollerAtStart)?.isHuman == true) {
                    triggerPassAndPlayHandoffIfNeeded(
                        targetPid = rollerAtStart,
                        reason = "Return to ${_state.value.players[rollerAtStart].name}",
                        subtitle = "Continue your turn"
                    )
                }

                when {
                    drawNotes.isNotEmpty() ->
                        "Knights ($knightStrength) repelled the Barbarians ($barbStrength)! Tied top defenders ($names) drew: ${drawNotes.joinToString("; ")}."
                    anyDeckEmptyBlock ->
                        "Knights ($knightStrength) repelled the Barbarians ($barbStrength)! Tied top defenders ($names) could not draw because all Progress Decks were empty."
                    else ->
                        "Knights ($knightStrength) repelled the Barbarians ($barbStrength)! Tied top defenders ($names) each draw a Progress Card."
                }
            } else {
                "Barbarians arrived with no cities to raid."
            }

            for ((vpPid, vpName, vpCard) in raidVpReveals) {
                spawnHudVpDelta(vpPid, +1, "+1 VP", vpCard.glyph)
                addLog("$vpName drew ${vpCard.displayName} and revealed it face up for +1 VP!", vpCard.glyph)
            }
            deactivateAllKnightsAndResetBarbarians()
            addLog(reportSummary, AncientGlyph.SHIELD)
            if (raidOffTurnOverflows.isNotEmpty()) {
                resolveOffTurnProgressCardOverflows(raidOffTurnOverflows)
            }
            _state.update { st ->
                val revealState = localHumanRewardCard?.let { card ->
                    val eventFace = when (card.deck) {
                        ProgressCardDeck.TRADE -> EventDieFace.TRADE_GATE
                        ProgressCardDeck.POLITICS -> EventDieFace.POLITICS_GATE
                        ProgressCardDeck.SCIENCE -> EventDieFace.SCIENCE_GATE
                    }
                    ProgressCardRevealState(
                        id = animIdCounter++,
                        card = card,
                        eventDie = eventFace,
                        redDie = 0,
                        playerTrackLevel = 0,
                        rollerName = st.players.getOrNull(st.currentPlayer)?.name ?: "",
                        rolledByLocal = st.currentPlayer == st.localSeatId,
                        customHeaderLabel = "BARBARIAN DEFENSE REWARD",
                        customTriggerLabel = "Tied Top Defender — ${card.deck.displayName} Deck"
                    )
                } ?: st.progressCardReveal
                st.copy(
                    progressCardReveal = revealState,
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
            val rollerAtStart = _state.value.currentPlayer
            for (victim in losers) {
                val cities = ExpansionRulesEngine.getPillagableCities(victim.id, _state.value.buildings, _state.value.metropolises)
                if (cities.isEmpty()) continue
                val chosenCityVid = if (victim.isHuman && cities.size > 1) {
                    val deferred = CompletableDeferred<Int>()
                    pillageDeferred = deferred
                    if (_state.value.playMode == PlayMode.PASS_AND_PLAY) {
                        triggerPassAndPlayHandoffIfNeeded(
                            targetPid = victim.id,
                            reason = "Barbarian Raid: ${victim.name} Must Choose",
                            subtitle = "Choose which City is pillaged into a Settlement"
                        )
                    }
                    _state.update { st ->
                        val showModalNow = isLocalHudPlayer(victim.id, st)
                        st.copy(
                            pendingHumanPillage = st.pendingHumanPillage + (victim.id to cities),
                            activeModal = if (showModalNow) ActiveModal.BarbarianPillage(cities) else st.activeModal
                        )
                    }
                    deferred.await()
                } else if (victim.isHuman) {
                    cities.first()
                } else {
                    ExpansionAiEngine.chooseBarbarianPillageCity(cities, _state.value.board)
                }
                downgradePillagedCity(victim.id, chosenCityVid)
                pillagedNames.add(victim.name)
            }
            if (_state.value.playMode == PlayMode.PASS_AND_PLAY && _state.value.players.getOrNull(rollerAtStart)?.isHuman == true) {
                triggerPassAndPlayHandoffIfNeeded(
                    targetPid = rollerAtStart,
                    reason = "Return to ${_state.value.players[rollerAtStart].name}",
                    subtitle = "Continue your turn"
                )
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
        updateAwardsAndCheckState()
    }

    private fun deactivateAllKnightsAndResetBarbarians() {
        var unlockedRobber = false
        var fishMode = false
        _state.update { st ->
            val deactivated = st.knights.mapValues { (_, k) -> k.copy(isActive = false) }
            val unlockingNow = st.board.expansionMode.hasCitiesAndKnights && !st.firstBarbarianAttackResolved
            if (unlockingNow) {
                unlockedRobber = true
                fishMode = st.tradersConfig.enableFishermen
            }
            st.copy(
                knights = deactivated,
                barbarianPosition = 0,
                firstBarbarianAttackResolved = true,
                robberHex = if (unlockingNow && !st.tradersConfig.enableFishermen) st.board.desertHexId else st.robberHex
            )
        }
        if (unlockedRobber) {
            if (fishMode) {
                addLog("First Barbarian attack resolved — the Robber is now active (remains off-board until a 7 or Knight)!", AncientGlyph.ROBBER)
            } else {
                addLog("First Barbarian attack resolved — the Robber enters the Desert and is now active!", AncientGlyph.ROBBER)
            }
        }
    }

    fun confirmBarbarianPillage(cityVertexId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PILLAGE_CITY", mapOf("vid" to cityVertexId))
            return
        }
        val actorPid = currentActorSeat(s)
        val allowedCities = s.pendingHumanPillage[actorPid]
            ?: (s.activeModal as? ActiveModal.BarbarianPillage)?.cityVertices
            ?: return
        if (cityVertexId !in allowedCities) return
        SoundSynthesizer.sfxRobberSlam()
        if (isLocalHudPlayer(actorPid, s)) emitHaptic(TactilePulse.HEAVY_IMPACT)
        _state.update { st ->
            st.copy(
                pendingHumanPillage = st.pendingHumanPillage - actorPid,
                activeModal = if (isLocalHudPlayer(actorPid, st)) null else st.activeModal
            )
        }
        val deferred = pillageDeferred
        pillageDeferred = null
        if (deferred != null) {
            deferred.complete(cityVertexId)
        } else {
            downgradePillagedCity(actorPid, cityVertexId)
            deactivateAllKnightsAndResetBarbarians()
            addLog("Barbarians pillaged ${actorLabel(actorPid)}'s City.", AncientGlyph.BARBARIAN)
            if (!s.playMode.isLan) autoSaveNow()
        }
    }

    fun confirmBarbarianRewardDeck(deck: ProgressCardDeck) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_BARBARIAN_DECK", mapOf("deck" to deck.name))
            return
        }
        val actorPid = currentActorSeat(s)
        val hasPending = s.pendingBarbarianDeckPicks.containsKey(actorPid) ||
            s.activeModal is ActiveModal.BarbarianRewardDeckPicker
        if (!hasPending) return
        if (s.progressDecks[deck].isNullOrEmpty()) return

        SoundSynthesizer.sfxBronzeLatch()
        if (isLocalHudPlayer(actorPid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        _state.update { st ->
            st.copy(
                pendingBarbarianDeckPicks = st.pendingBarbarianDeckPicks - actorPid,
                activeModal = if (isLocalHudPlayer(actorPid, st)) null else st.activeModal
            )
        }
        val deferred = barbarianDeckPickDeferred
        barbarianDeckPickDeferred = null
        if (deferred != null) {
            deferred.complete(deck)
        } else {
            // Resumed from local save where coroutine deferred was lost — draw directly
            var drawnCard: ProgressCardType? = null
            _state.update { st ->
                val decks = st.progressDecks.toMutableMap()
                val list = decks[deck].orEmpty().toMutableList()
                if (list.isEmpty()) return@update st
                val card = list.removeAt(list.lastIndex)
                drawnCard = card
                decks[deck] = list
                val updated = st.players.toMutableList()
                val targetP = updated[actorPid]
                if (card.isVictoryPoint) {
                    updated[actorPid] = targetP.copy(revealedVpProgressCards = targetP.revealedVpProgressCards + card)
                } else {
                    updated[actorPid] = targetP.copy(progressCards = targetP.progressCards + card)
                }
                val reveal = if (isLocalHudPlayer(actorPid, st) && !card.isVictoryPoint) {
                    val eventFace = when (card.deck) {
                        ProgressCardDeck.TRADE -> EventDieFace.TRADE_GATE
                        ProgressCardDeck.POLITICS -> EventDieFace.POLITICS_GATE
                        ProgressCardDeck.SCIENCE -> EventDieFace.SCIENCE_GATE
                    }
                    ProgressCardRevealState(
                        id = animIdCounter++,
                        card = card,
                        eventDie = eventFace,
                        redDie = 0,
                        playerTrackLevel = 0,
                        rollerName = st.players.getOrNull(st.currentPlayer)?.name ?: "",
                        rolledByLocal = st.currentPlayer == st.localSeatId,
                        customHeaderLabel = "BARBARIAN DEFENSE REWARD",
                        customTriggerLabel = "Tied Top Defender — ${card.deck.displayName} Deck"
                    )
                } else st.progressCardReveal
                st.copy(players = updated, progressDecks = decks, progressCardReveal = reveal)
            }
            drawnCard?.let { card ->
                SoundSynthesizer.sfxDevCard(hushed = !isLocalHudPlayer(actorPid, _state.value))
                if (card.isVictoryPoint) {
                    spawnHudVpDelta(actorPid, +1, "+1 VP", card.glyph)
                    addLog("${actorLabel(actorPid)} drew ${card.displayName} (+1 VP) for defending Catan!", card.glyph)
                } else {
                    addLog("${actorLabel(actorPid)} drew a ${card.deck.displayName} Progress Card for defending Catan.", card.glyph)
                }
            }
            if (!s.playMode.isLan) autoSaveNow()
        }
    }

    private suspend fun produceResourcesForRoll(
        roll: Int,
        die1: Int = (roll / 2).coerceIn(1, 6),
        die2: Int = (roll - (roll / 2).coerceIn(1, 6)).coerceIn(1, 6),
        eventDie: EventDieFace? = null,
        eventNote: String? = null
    ) {
        val s = _state.value
        val matching = s.board.hexes.filter { !it.isFog && it.number == roll }
        val isCk = s.board.expansionMode.hasCitiesAndKnights
        val isEpidemic = s.epidemicActiveThisRoll

        data class ProductionDelivery(
            val pid: Int,
            val res: ResourceType? = null,
            val comm: CommodityType? = null,
            val sx: Float,
            val sy: Float
        )

        val lakeHighlightIds = if (s.tradersConfig.enableFishermen && roll in TradersRulesEngine.LAKE_NUMBERS) {
            s.board.hexes.filter { it.terrain == TerrainType.LAKE }.map { it.id }.toSet()
        } else emptySet()
        val hexIds = matching.map { it.id }.toSet() + lakeHighlightIds
        val blockedIds = mutableSetOf<Int>()
        val buildingVids = mutableSetOf<Int>()
        val deliveries = mutableListOf<ProductionDelivery>()
        val resourceGainsByPlayer = mutableMapOf<Int, MutableMap<ResourceType, Int>>()
        val commodityGainsByPlayer = mutableMapOf<Int, MutableMap<CommodityType, Int>>()
        val goldPicksByPlayer = mutableMapOf<Int, Int>()
        val playersWhoProduced = mutableSetOf<Int>()

        val robberBlockedByPlayer = mutableMapOf<Int, Int>()
        matching.forEach { h ->
            if (s.robberHex >= 0 && h.id == s.robberHex) {
                blockedIds.add(h.id)
                if (h.terrain.producesResourceOrGold) {
                    h.vertices.forEach { vid ->
                        val b = s.buildings[vid] ?: return@forEach
                        val lost = if (b.type == BuildingType.CITY && !isEpidemic) 2 else 1
                        robberBlockedByPlayer[b.owner] = (robberBlockedByPlayer[b.owner] ?: 0) + lost
                    }
                }
                return@forEach
            }
            if (h.terrain == TerrainType.GOLD) {
                h.vertices.forEach { vid ->
                    val b = s.buildings[vid] ?: return@forEach
                    buildingVids.add(vid)
                    val picks = if (b.type == BuildingType.CITY && !isEpidemic) 2 else 1
                    goldPicksByPlayer[b.owner] = (goldPicksByPlayer[b.owner] ?: 0) + picks
                    playersWhoProduced.add(b.owner)
                }
                return@forEach
            }
            val res = h.terrain.resource ?: return@forEach
            val cityCommodity = if (isCk && !isEpidemic) {
                CommodityType.entries.firstOrNull { it.sourceTerrain == h.terrain }
            } else null

            h.vertices.forEach { vid ->
                val b = s.buildings[vid] ?: return@forEach
                val v = s.board.vertices[vid]
                buildingVids.add(vid)
                playersWhoProduced.add(b.owner)
                val sx = (h.cx + v.x) / 2f
                val sy = (h.cy + v.y) / 2f
                if (b.type == BuildingType.CITY && cityCommodity != null) {
                    // C&K City on Pasture/Mountains/Forest: 1 Resource + 1 Commodity (both fly!)
                    deliveries.add(ProductionDelivery(pid = b.owner, res = res, sx = sx, sy = sy))
                    deliveries.add(ProductionDelivery(pid = b.owner, comm = cityCommodity, sx = sx, sy = sy))
                    val rMap = resourceGainsByPlayer.getOrPut(b.owner) { mutableMapOf() }
                    rMap[res] = (rMap[res] ?: 0) + 1
                    val cMap = commodityGainsByPlayer.getOrPut(b.owner) { mutableMapOf() }
                    cMap[cityCommodity] = (cMap[cityCommodity] ?: 0) + 1
                } else {
                    val count = if (b.type == BuildingType.CITY && !isEpidemic) 2 else 1
                    repeat(count) {
                        deliveries.add(ProductionDelivery(pid = b.owner, res = res, sx = sx, sy = sy))
                    }
                    val rMap = resourceGainsByPlayer.getOrPut(b.owner) { mutableMapOf() }
                    rMap[res] = (rMap[res] ?: 0) + count
                }
            }
        }

        // Fishermen of Catan production (Lake on 2/3/11/12 & coastal Fishing Grounds on 4/5/6/8/9/10)
        var fishDrawnByPlayer: Map<Int, List<Int>> = emptyMap()
        if (s.tradersConfig.enableFishermen) {
            val fishResult = TradersRulesEngine.distributeFishForRoll(
                rollNumber = roll,
                rollerId = s.currentPlayer,
                board = s.board,
                players = _state.value.players,
                buildings = s.buildings,
                fishPool = s.fishPool,
                currentOldBootHolderId = s.oldBootHolderId,
                epidemicActive = isEpidemic
            )
            fishDrawnByPlayer = fishResult.drawnTokensByPlayer
            playersWhoProduced.addAll(fishDrawnByPlayer.keys)
            if (fishDrawnByPlayer.isNotEmpty() || fishResult.newlyDrawnBootHolderId != null) {
                _state.update { st ->
                    st.copy(
                        players = fishResult.updatedPlayers,
                        fishPool = fishResult.updatedFishPool,
                        oldBootHolderId = fishResult.updatedOldBootHolderId
                    )
                }
                val fishLogParts = fishDrawnByPlayer.entries.mapNotNull { (pid, drawn) ->
                    val realFishCount = drawn.count { it > 0 }
                    if (realFishCount > 0) {
                        val pName = s.players.getOrNull(pid)?.name ?: "Player ${pid + 1}"
                        "$pName +$realFishCount fish token${if (realFishCount > 1) "s" else ""}"
                    } else null
                }
                if (fishLogParts.isNotEmpty()) {
                    addLog("Fishing harvest: ${fishLogParts.joinToString(", ")}.", AncientGlyph.FISH)
                }
                fishResult.newlyDrawnBootHolderId?.let { bootPid ->
                    val pName = s.players.getOrNull(bootPid)?.name ?: "Player ${bootPid + 1}"
                    addLog(
                        "$pName fished up the Old Boot! Requires +1 extra VP to win until passed to a rival with equal or more visible VP.",
                        AncientGlyph.OLD_BOOT
                    )
                }
            }
        }

        // Build Roll Harvest Summary Banner & Hand Glow Maps
        val localPid = s.localSeatId
        val localPlayer = s.players.getOrNull(localPid)
        val localResMap = resourceGainsByPlayer[localPid]?.toMap() ?: emptyMap()
        val localCommMap = commodityGainsByPlayer[localPid]?.toMap() ?: emptyMap()
        val localGold = goldPicksByPlayer[localPid] ?: 0
        val localFishTokens = fishDrawnByPlayer[localPid].orEmpty().filter { it > 0 }
        val localSummary = localPlayer?.let {
            PlayerHarvestSummary(
                playerId = it.id,
                playerName = it.name,
                resources = localResMap,
                commodities = localCommMap,
                goldPicks = localGold,
                fishTokensDrawn = localFishTokens
            )
        }
        val otherSummaries = s.players
            .filter { it.id != localPid }
            .mapNotNull { p ->
                val rMap = resourceGainsByPlayer[p.id]?.toMap() ?: emptyMap()
                val cMap = commodityGainsByPlayer[p.id]?.toMap() ?: emptyMap()
                val gPicks = goldPicksByPlayer[p.id] ?: 0
                val fTokens = fishDrawnByPlayer[p.id].orEmpty().filter { it > 0 }
                if (rMap.isEmpty() && cMap.isEmpty() && gPicks == 0 && fTokens.isEmpty()) {
                    null
                } else {
                    PlayerHarvestSummary(
                        playerId = p.id,
                        playerName = p.name,
                        resources = rMap,
                        commodities = cMap,
                        goldPicks = gPicks,
                        fishTokensDrawn = fTokens
                    )
                }
            }
        val localSciLv = localPlayer?.cityImprovements?.get(CityImprovementTrack.SCIENCE) ?: 0
        val aqueductReadyForLocal = isCk && localSciLv >= 3 && localPid !in playersWhoProduced
        val bannerId = animIdCounter++
        val harvestBanner = RollHarvestBannerState(
            id = bannerId,
            rollSum = roll,
            die1 = die1,
            die2 = die2,
            eventDie = eventDie,
            eventNote = eventNote,
            localPlayerId = localPid,
            localSummary = localSummary,
            otherSummaries = otherSummaries,
            blockedByRobber = blockedIds.isNotEmpty() && deliveries.isEmpty() && goldPicksByPlayer.isEmpty() && fishDrawnByPlayer.isEmpty(),
            aqueductReadyForLocal = aqueductReadyForLocal
        )

        _state.update {
            it.copy(
                epidemicActiveThisRoll = false,
                rolledHighlight = if (hexIds.isNotEmpty()) {
                    RolledHexHighlight(
                        hexIds = hexIds,
                        blockedHexIds = blockedIds,
                        buildingVertexIds = buildingVids
                    )
                } else {
                    null
                },
                rollHarvestBanner = harvestBanner,
                harvestGlowResources = localResMap,
                harvestGlowCommodities = localCommMap
            )
        }

        // Record harvest & robber-blocked telemetry into the match ledger
        val statUpdates = mutableMapOf<Int, (PlayerMatchStats) -> PlayerMatchStats>()
        val affectedPids = resourceGainsByPlayer.keys + commodityGainsByPlayer.keys +
            goldPicksByPlayer.keys + robberBlockedByPlayer.keys
        affectedPids.forEach { pid ->
            val resGain = (resourceGainsByPlayer[pid]?.values?.sum() ?: 0) + (goldPicksByPlayer[pid] ?: 0)
            val commGain = commodityGainsByPlayer[pid]?.values?.sum() ?: 0
            val blocked = robberBlockedByPlayer[pid] ?: 0
            if (resGain > 0 || commGain > 0 || blocked > 0) {
                statUpdates[pid] = { prev ->
                    prev.copy(
                        resourcesHarvested = prev.resourcesHarvested + resGain,
                        commoditiesHarvested = prev.commoditiesHarvested + commGain,
                        robberBlockedCards = prev.robberBlockedCards + blocked
                    )
                }
            }
        }
        updatePlayerMatchStats(statUpdates)

        if (commodityGainsByPlayer.isNotEmpty()) {
            val commSummary = commodityGainsByPlayer.entries.joinToString(", ") { (pid, map) ->
                val items = map.entries.joinToString("+") { (c, n) -> "$n ${c.displayName}" }
                "${s.players[pid].name} +$items"
            }
            addLog("Commodities produced: $commSummary.", AncientGlyph.GOLD_COIN)
        }

        if (deliveries.isEmpty() && goldPicksByPlayer.isEmpty()) {
            if (fishDrawnByPlayer.isEmpty()) {
                if (blockedIds.isNotEmpty()) {
                    addLog("Rolled $roll — blocked by the Robber!")
                } else {
                    addLog("Rolled $roll — no settlements produced resources.")
                }
            }
            delay(speedDelay(950))
            _state.update { it.copy(rolledHighlight = null) }
        } else {
            if (deliveries.isNotEmpty()) {
                val localReceived = deliveries.any { isLocalHudPlayer(it.pid) }
                SoundSynthesizer.sfxCollect(hushed = !localReceived)
                val resCountsByPlayer = resourceGainsByPlayer.mapValues { it.value.values.sum() }
                if (resCountsByPlayer.isNotEmpty()) {
                    val parts = resCountsByPlayer.entries.joinToString(", ") { (pid, n) -> "${s.players[pid].name} +$n" }
                    addLog("Rolled $roll — Produced: $parts.")
                }

                val flightMs = (1050 * s.aiSpeed.multiplier).toInt().coerceAtLeast(450)
                val staggerMs = speedDelay(150)

                val jobs = deliveries.mapIndexed { idx, d ->
                    viewModelScope.launch {
                        delay(idx * staggerMs)
                        val cardId = animIdCounter++
                        val anim = FlyingResourceCardAnim(
                            id = cardId,
                            resource = d.res,
                            commodity = d.comm,
                            fromSvgX = d.sx,
                            fromSvgY = d.sy,
                            targetPlayerId = d.pid,
                            durationMs = flightMs
                        )
                        _state.update { st -> st.copy(flyingResourceCards = st.flyingResourceCards + anim) }
                        delay(flightMs.toLong())
                        _state.update { st ->
                            val p = st.players[d.pid]
                            val updatedPlayer = when {
                                d.res != null -> {
                                    val newRes = p.res.toMutableMap().apply {
                                        put(d.res, (get(d.res) ?: 0) + 1)
                                    }
                                    p.copy(res = newRes)
                                }
                                d.comm != null -> {
                                    val newComm = p.commodities.toMutableMap().apply {
                                        put(d.comm, (get(d.comm) ?: 0) + 1)
                                    }
                                    p.copy(commodities = newComm)
                                }
                                else -> p
                            }
                            val newPlayers = st.players.toMutableList().apply {
                                set(d.pid, updatedPlayer)
                            }
                            st.copy(
                                players = newPlayers,
                                flyingResourceCards = st.flyingResourceCards.filterNot { c -> c.id == cardId }
                            )
                        }
                        if (isLocalHudPlayer(d.pid)) {
                            if (d.res != null) {
                                spawnCardDelta(d.res, 1)
                            } else if (d.comm != null) {
                                spawnCommodityDelta(d.comm, 1)
                            }
                        } else {
                            pulseHudPlayer(d.pid)
                        }
                    }
                }
                jobs.forEach { it.join() }
            }
            delay(speedDelay(550))
            _state.update { it.copy(rolledHighlight = null) }
        }

        // Auto-clear the Roll Harvest Banner & Hand Glow after a comfortable tabletop reading window
        val bannerHoldMs = speedDelay(if (localResMap.isNotEmpty() || localCommMap.isNotEmpty()) 2600 else 1900)
        viewModelScope.launch {
            delay(bannerHoldMs)
            _state.update { st ->
                if (st.rollHarvestBanner?.id == bannerId) {
                    st.copy(
                        rollHarvestBanner = null,
                        harvestGlowResources = emptyMap(),
                        harvestGlowCommodities = emptyMap()
                    )
                } else {
                    st
                }
            }
        }

        val activeRollerPid = _state.value.currentPlayer

        // Resolve Gold Field picks (Seafarers)
        val humanGoldMap = linkedMapOf<Int, Int>()
        for ((pid, picks) in goldPicksByPlayer) {
            if (_state.value.players[pid].isHuman) {
                humanGoldMap[pid] = picks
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
        if (humanGoldMap.isNotEmpty()) {
            resolveHumanGoldPicks(humanGoldMap, "Gold Field Harvest", activeRollerPid)
        }

        // Resolve Science Level 3 Aqueduct bonus (C&K) for players who received nothing on this non-7 roll
        if (isCk) {
            val stNow = _state.value
            val humanAqueductMap = linkedMapOf<Int, Int>()
            for (p in stNow.players) {
                val sciLv = p.cityImprovements[CityImprovementTrack.SCIENCE] ?: 0
                if (sciLv >= 3 && p.id !in playersWhoProduced) {
                    if (p.isHuman) {
                        humanAqueductMap[p.id] = 1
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
            if (humanAqueductMap.isNotEmpty()) {
                resolveHumanGoldPicks(humanAqueductMap, "Aqueduct Bonus", activeRollerPid)
            }
        }
    }

    private suspend fun resolveHumanGoldPicks(
        picksBySeat: Map<Int, Int>,
        reason: String,
        returnToPid: Int
    ) {
        if (picksBySeat.isEmpty()) return
        val mode = _state.value.playMode
        if (mode.isRemoteHost) {
            val deferred = CompletableDeferred<Unit>()
            goldPickDeferred = deferred
            SoundSynthesizer.sfxGoldCoins()
            _state.update { st ->
                val hostPicks = picksBySeat[0]
                st.copy(
                    pendingHumanGoldPicks = st.pendingHumanGoldPicks + picksBySeat,
                    activeModal = if (hostPicks != null) ActiveModal.GoldPicker(hostPicks, reason) else st.activeModal
                )
            }
            deferred.await()
        } else {
            for ((pid, picks) in picksBySeat) {
                val deferred = CompletableDeferred<Unit>()
                goldPickDeferred = deferred
                if (mode == PlayMode.PASS_AND_PLAY) {
                    triggerPassAndPlayHandoffIfNeeded(
                        targetPid = pid,
                        reason = "$reason: ${_state.value.players[pid].name}",
                        subtitle = "Choose $picks free resource${if (picks > 1) "s" else ""}"
                    )
                }
                SoundSynthesizer.sfxGoldCoins()
                _state.update { st ->
                    st.copy(
                        pendingHumanGoldPicks = mapOf(pid to picks),
                        activeModal = ActiveModal.GoldPicker(picks, reason)
                    )
                }
                deferred.await()
            }
            if (mode == PlayMode.PASS_AND_PLAY && _state.value.players.getOrNull(returnToPid)?.isHuman == true) {
                triggerPassAndPlayHandoffIfNeeded(
                    targetPid = returnToPid,
                    reason = "Return to ${_state.value.players[returnToPid].name}",
                    subtitle = "Continue your turn"
                )
            }
        }
    }

    fun pickGoldResource(res: ResourceType) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_GOLD", mapOf("res" to res.name))
            return
        }
        val actorPid = currentActorSeat(s)
        val pendingCount = s.pendingHumanGoldPicks[actorPid]
            ?: (s.activeModal as? ActiveModal.GoldPicker)?.remainingPicks
            ?: return
        val reason = (s.activeModal as? ActiveModal.GoldPicker)?.reason ?: "Gold Field Harvest"
        val remaining = pendingCount - 1
        val isLocal = isLocalHudPlayer(actorPid, s)
        _state.update { st ->
            val h = st.players[actorPid]
            val newRes = h.res + (res to ((h.res[res] ?: 0) + 1))
            val newPlayers = st.players.toMutableList().apply { set(actorPid, h.copy(res = newRes)) }
            val nextPending = if (remaining > 0) {
                st.pendingHumanGoldPicks + (actorPid to remaining)
            } else {
                st.pendingHumanGoldPicks - actorPid
            }
            val nextModal = if (isLocal) {
                if (remaining > 0) ActiveModal.GoldPicker(remaining, reason) else null
            } else {
                st.activeModal
            }
            st.copy(
                players = newPlayers,
                pendingHumanGoldPicks = nextPending,
                activeModal = nextModal
            )
        }
        SoundSynthesizer.sfxCollect(hushed = !isLocal)
        if (isLocal) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            spawnCardDelta(res, 1, "+1 GOLD")
        }
        addLog("$reason: ${actorLabel(actorPid)} chose 1 ${res.displayName}.", AncientGlyph.GOLD_COIN)
        if (_state.value.pendingHumanGoldPicks.isEmpty()) {
            val deferred = goldPickDeferred
            goldPickDeferred = null
            deferred?.complete(Unit)
            if (!s.playMode.isLan) autoSaveNow()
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
                    devDeckNotEmpty = snap.devDeck.isNotEmpty(),
                    ships = snap.ships,
                    knights = snap.knights,
                    barbarianPosition = snap.barbarianPosition,
                    metropolises = snap.metropolises,
                    damagedRoads = snap.damagedRoads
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
                updatePlayerMatchStat(p.id) { prev ->
                    prev.copy(cardsDiscardedOnSeven = prev.cardsDiscardedOnSeven + mustDrop)
                }
                aiLogs.add("${p.name} discarded $mustDrop cards due to the 7.")
            }
        }
        _state.update { it.copy(players = currentPlayers) }
        aiLogs.forEach { addLog(it) }

        val humanDiscardMap = linkedMapOf<Int, Int>()
        val stAfterAi = _state.value
        stAfterAi.players.forEach { p ->
            if (p.isHuman) {
                val limit = ExpansionRulesEngine.getHandLimit(p.id, stAfterAi.buildings, stAfterAi.cityWalls)
                if (p.totalCards > limit) {
                    humanDiscardMap[p.id] = p.totalCards / 2
                }
            }
        }
        if (humanDiscardMap.isNotEmpty()) {
            if (stAfterAi.playMode.isRemoteHost) {
                val deferred = CompletableDeferred<Unit>()
                discardDeferred = deferred
                _state.update { st ->
                    val hostMust = humanDiscardMap[0]
                    st.copy(
                        pendingHumanDiscards = humanDiscardMap,
                        activeModal = if (hostMust != null) ActiveModal.DiscardSeven(hostMust) else st.activeModal
                    )
                }
                deferred.await()
            } else {
                for ((pid, mustDiscard) in humanDiscardMap) {
                    val deferred = CompletableDeferred<Unit>()
                    discardDeferred = deferred
                    if (stAfterAi.playMode == PlayMode.PASS_AND_PLAY) {
                        triggerPassAndPlayHandoffIfNeeded(
                            targetPid = pid,
                            reason = "Rolled 7: ${_state.value.players[pid].name} Must Discard",
                            subtitle = "Choose $mustDiscard cards to discard"
                        )
                    }
                    _state.update { st ->
                        st.copy(
                            pendingHumanDiscards = mapOf(pid to mustDiscard),
                            activeModal = ActiveModal.DiscardSeven(mustDiscard)
                        )
                    }
                    deferred.await()
                }
                if (stAfterAi.playMode == PlayMode.PASS_AND_PLAY && _state.value.players.getOrNull(rollerId)?.isHuman == true) {
                    triggerPassAndPlayHandoffIfNeeded(
                        targetPid = rollerId,
                        reason = "${_state.value.players[rollerId].name}: Move the Robber",
                        subtitle = "Pass the device back to place the Robber"
                    )
                }
            }
        }

        val sNow = _state.value
        if (sNow.isRobberLockedOut) {
            addLog(
                "A 7 was rolled before the first Barbarian attack — hand-limit discards resolved, and the Robber stays off the island!",
                AncientGlyph.BARBARIAN
            )
            return
        }
        val rollerIsHuman = sNow.players.getOrNull(rollerId)?.isHuman == true
        if (rollerIsHuman) {
            val who = actorLabel(rollerId, sNow)
            val prompt = if (sNow.board.expansionMode.hasSeafarers) {
                "$who rolled a 7! Tap a land hex to move the Robber or a sea hex to move the Pirate."
            } else {
                "$who rolled a 7! Tap any highlighted hex to move the Robber."
            }
            enterRobberMoveOrSkip(
                moverId = rollerId,
                allowPirate = sNow.board.expansionMode.hasSeafarers,
                moveLogPrompt = prompt,
                moveLogGlyph = AncientGlyph.ROBBER
            )
        } else {
            val target = ExpansionAiEngine.chooseRobberOrPirateTarget(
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
                largestArmyOwner = sNow.largestArmyOwner,
                metropolises = sNow.metropolises,
                merchant = sNow.merchant,
                harbormasterOwner = sNow.harbormasterOwner
            )
            if (target == null) {
                addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
            } else {
                val (movePirate, targetHex) = target
                if (movePirate) {
                    executePirateArrival(rollerId, targetHex)
                } else {
                    executeRobberArrival(rollerId, targetHex)
                }
            }
        }
    }

    private fun enterRobberMoveOrSkip(
        moverId: Int,
        allowPirate: Boolean,
        isBishop: Boolean = false,
        moveLogPrompt: String,
        moveLogGlyph: AncientGlyph = AncientGlyph.ROBBER
    ): Boolean {
        val s = _state.value
        val validRobber = TradersRulesEngine.getValidRobberHexes(
            moverId = moverId,
            currentRobberHex = s.robberHex,
            board = s.board,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            metropolises = s.metropolises,
            merchant = s.merchant,
            harbormasterOwner = s.harbormasterOwner
        )
        val validPirate = if (allowPirate && s.board.expansionMode.hasSeafarers) {
            TradersRulesEngine.getValidPirateHexes(
                moverId = moverId,
                currentPirateHex = s.pirateHex,
                board = s.board,
                players = s.players,
                buildings = s.buildings,
                ships = s.ships,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner,
                metropolises = s.metropolises,
                merchant = s.merchant,
                harbormasterOwner = s.harbormasterOwner
            )
        } else emptyList()

        if (validRobber.isEmpty() && validPirate.isEmpty()) {
            _state.update { it.copy(uiMode = UiMode.IDLE, bishopMoveActive = false) }
            addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
            return false
        }

        val nextMode = if (allowPirate && s.board.expansionMode.hasSeafarers && validPirate.isNotEmpty()) {
            UiMode.MOVE_ROBBER_OR_PIRATE
        } else {
            UiMode.MOVE_ROBBER
        }
        _state.update { it.copy(uiMode = nextMode, bishopMoveActive = isBishop) }
        addLog(moveLogPrompt, moveLogGlyph)
        return true
    }

    fun confirmHumanDiscard(
        discardSelection: Map<ResourceType, Int>,
        commodityDiscard: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction(
                "DISCARD_SEVEN",
                mapOf(
                    "res" to discardSelection.entries.associate { it.key.name to it.value },
                    "comm" to commodityDiscard.entries.associate { it.key.name to it.value }
                )
            )
            return
        }
        val actorPid = currentActorSeat(s)
        val mustDiscard = s.pendingHumanDiscards[actorPid]
            ?: (s.activeModal as? ActiveModal.DiscardSeven)?.mustDiscard
            ?: return
        val totalPicked = discardSelection.values.sum() + commodityDiscard.values.sum()
        if (totalPicked != mustDiscard) return
        val actorPlayer = s.players.getOrNull(actorPid) ?: return
        if (!CatanRulesEngine.canAfford(actorPlayer, discardSelection)) return
        val commOk = commodityDiscard.all { (c, qty) -> (actorPlayer.commodities[c] ?: 0) >= qty }
        if (!commOk) return

        val isLocal = isLocalHudPlayer(actorPid, s)
        _state.update { st ->
            val p = st.players[actorPid]
            val newRes = CatanRulesEngine.spendResources(p.res, discardSelection)
            val newComm = p.commodities.toMutableMap()
            commodityDiscard.forEach { (c, n) ->
                newComm[c] = ((newComm[c] ?: 0) - n).coerceAtLeast(0)
            }
            val newPlayers = st.players.toMutableList().apply { set(actorPid, p.copy(res = newRes, commodities = newComm)) }
            st.copy(
                players = newPlayers,
                pendingHumanDiscards = st.pendingHumanDiscards - actorPid,
                activeModal = if (isLocal) null else st.activeModal
            )
        }
        updatePlayerMatchStat(actorPid) { prev ->
            prev.copy(cardsDiscardedOnSeven = prev.cardsDiscardedOnSeven + mustDiscard)
        }
        if (isLocal) {
            val discardedCards = buildList {
                discardSelection.forEach { (res, qty) -> repeat(qty) { add(res) } }
                while (size < mustDiscard.coerceAtMost(5)) {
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
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
        }
        SoundSynthesizer.sfxDiscardFan()
        addLog("${actorLabel(actorPid)} discarded $mustDiscard cards.")
        if (_state.value.pendingHumanDiscards.isEmpty()) {
            val deferred = discardDeferred
            discardDeferred = null
            if (deferred != null) {
                deferred.complete(Unit)
            } else {
                val curr = _state.value
                if (curr.isRobberLockedOut) {
                    addLog(
                        "Hand-limit discards resolved. The Robber remains off the island until after the first Barbarian attack.",
                        AncientGlyph.BARBARIAN
                    )
                    if (curr.players.getOrNull(curr.currentPlayer)?.isHuman != true) {
                        runAITurn()
                    }
                } else if (curr.players.getOrNull(curr.currentPlayer)?.isHuman == true) {
                    enterRobberMoveOrSkip(
                        moverId = curr.currentPlayer,
                        allowPirate = curr.board.expansionMode.hasSeafarers,
                        moveLogPrompt = "${actorLabel(curr.currentPlayer)} rolled a 7! Tap a hex to move the Robber.",
                        moveLogGlyph = AncientGlyph.ROBBER
                    )
                } else {
                    runAITurn()
                }
            }
            if (!s.playMode.isLan) autoSaveNow()
        }
    }

    private suspend fun animatePirateMove(fromHexId: Int?, toHexId: Int) {
        val s = _state.value
        val toH = s.board.hexes.getOrNull(toHexId) ?: return
        val fromH = fromHexId?.let { s.board.hexes.getOrNull(it) }
        if (fromH != null && fromHexId != toHexId) {
            val flightMs = speedDelay(760).toInt().coerceIn(360, 1400)
            _state.update {
                it.copy(
                    pirateInFlight = true,
                    pirateHex = toHexId,
                    pirateFlight = RobberFlightAnim(
                        fromX = fromH.cx,
                        fromY = fromH.cy,
                        toX = toH.cx,
                        toY = toH.cy,
                        durationMs = flightMs
                    )
                )
            }
            delay(flightMs.toLong())
        } else {
            _state.update { it.copy(pirateHex = toHexId) }
        }
        SoundSynthesizer.sfxRobberSlam()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val shockMs = speedDelay(720).toInt().coerceIn(380, 1200)
        _state.update {
            it.copy(
                pirateInFlight = false,
                pirateFlight = null,
                robberShockwave = RobberLandingShockwave(toHexId, toH.cx, toH.cy, durationMs = shockMs)
            )
        }
        delay(shockMs.toLong())
        _state.update { it.copy(robberShockwave = null) }
    }

    private suspend fun executePirateArrival(
        thiefId: Int,
        targetSeaHexId: Int,
        preferredVictimId: Int? = null
    ) {
        val prevPirate = _state.value.pirateHex
        animatePirateMove(prevPirate, targetSeaHexId)
        val s = _state.value
        val targets = ExpansionRulesEngine.getPirateStealTargets(
            hexId = targetSeaHexId,
            thiefId = thiefId,
            board = s.board,
            ships = s.ships,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            metropolises = s.metropolises,
            merchant = s.merchant,
            harbormasterOwner = s.harbormasterOwner
        )
        if (targets.isEmpty()) {
            addLog("${s.players[thiefId].name} sailed the Pirate to open sea.", AncientGlyph.PIRATE)
            _state.update { it.copy(uiMode = UiMode.IDLE) }
            return
        }
        val victimId = if (s.players[thiefId].isHuman) {
            if (targets.size == 1) {
                targets[0]
            } else {
                val deferred = CompletableDeferred<Int>()
                stealDeferred = deferred
                _state.update { it.copy(activeModal = ActiveModal.StealPicker(targets)) }
                deferred.await()
            }
        } else {
            preferredVictimId?.takeIf { it in targets } ?: AiStrategyEngine.chooseStealVictim(
                targets = targets,
                difficulty = s.activeAiDifficulty,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner,
                metropolises = s.metropolises,
                merchant = s.merchant,
                harbormasterOwner = s.harbormasterOwner
            )
        }
        performSteal(thiefId, victimId)
        _state.update { it.copy(uiMode = UiMode.IDLE) }
    }

    private suspend fun executeRobberArrival(
        thiefId: Int,
        targetHexId: Int,
        stealFromAll: Boolean = false,
        preferredVictimId: Int? = null
    ) {
        val prevHexId = _state.value.robberHex
        updatePlayerMatchStat(thiefId) { prev -> prev.copy(robberMoves = prev.robberMoves + 1) }
        animateRobberMove(prevHexId, targetHexId)

        val s = _state.value
        val targets = CatanRulesEngine.getStealTargets(
            hexId = targetHexId,
            thiefId = thiefId,
            board = s.board,
            buildings = s.buildings,
            players = s.players,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            metropolises = s.metropolises,
            merchant = s.merchant,
            harbormasterOwner = s.harbormasterOwner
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

        val victimId = if (s.players[thiefId].isHuman) {
            if (targets.size == 1) {
                targets[0]
            } else {
                val deferred = CompletableDeferred<Int>()
                stealDeferred = deferred
                _state.update { it.copy(activeModal = ActiveModal.StealPicker(targets)) }
                deferred.await()
            }
        } else {
            preferredVictimId?.takeIf { it in targets } ?: AiStrategyEngine.chooseStealVictim(
                targets = targets,
                difficulty = s.activeAiDifficulty,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner,
                metropolises = s.metropolises,
                merchant = s.merchant,
                harbormasterOwner = s.harbormasterOwner
            )
        }

        performSteal(thiefId, victimId)
        _state.update { it.copy(uiMode = UiMode.IDLE) }
    }

    fun selectStealTarget(victimId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("SELECT_STEAL", mapOf("victimId" to victimId))
            return
        }
        val actorPid = currentActorSeat(s)
        if (s.currentPlayer != actorPid) return
        SoundSynthesizer.sfxBronzeLatch()
        if (isLocalHudPlayer(actorPid, s)) emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(activeModal = null) }
        val deferred = stealDeferred
        stealDeferred = null
        if (deferred != null) {
            deferred.complete(victimId)
        } else {
            // Resumed from a save taken during the StealPicker prompt
            try {
                viewModelScope.launch {
                    performSteal(actorPid, victimId)
                    _state.update { it.copy(uiMode = UiMode.IDLE) }
                    if (!s.playMode.isLan) autoSaveNow()
                }
            } catch (_: IllegalStateException) {
                _state.update { it.copy(uiMode = UiMode.IDLE) }
            }
        }
    }

    private suspend fun animateRobberMove(fromHexId: Int, toHexId: Int) {
        val s = _state.value
        val toH = s.board.hexes.getOrNull(toHexId) ?: return
        val fromH = s.board.hexes.getOrNull(fromHexId) ?: s.board.hexes.getOrNull(s.board.desertHexId) ?: toH
        val fx = if (fromH.number != null) fromH.cx + 22f else fromH.cx
        val fy = if (fromH.number != null) fromH.cy - 18f else fromH.cy - 2f
        val tx = if (toH.number != null) toH.cx + 22f else toH.cx
        val ty = if (toH.number != null) toH.cy - 18f else toH.cy - 2f

        val flightMs = speedDelay(820).toInt().coerceIn(380, 1450)
        _state.update {
            it.copy(
                robberInFlight = true,
                robberHex = toHexId,
                robberFlight = RobberFlightAnim(
                    fromX = fx,
                    fromY = fy,
                    toX = tx,
                    toY = ty,
                    durationMs = flightMs
                )
            )
        }
        delay(flightMs.toLong())

        SoundSynthesizer.sfxRobberSlam()
        emitHaptic(TactilePulse.HEAVY_IMPACT)
        val shockMs = speedDelay(760).toInt().coerceIn(380, 1250)
        _state.update {
            it.copy(
                robberInFlight = false,
                robberFlight = null,
                robberShockwave = RobberLandingShockwave(toHexId, toH.cx, toH.cy, durationMs = shockMs)
            )
        }
        delay(shockMs.toLong())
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
            updatePlayerMatchStats(
                mapOf(
                    thiefId to { prev -> prev.copy(cardsStolenByMe = prev.cardsStolenByMe + 1) },
                    victimId to { prev -> prev.copy(cardsStolenFromMe = prev.cardsStolenFromMe + 1) }
                )
            )
            val revealToLocal = isLocalHudPlayer(thiefId) || isLocalHudPlayer(victimId)
            val revealedName = if (revealToLocal) stolenComm.displayName else "a commodity"
            addLog("${thief.name} stole $revealedName from ${victim.name}!", stolenComm.glyph)
            if (isLocalHudPlayer(victimId)) {
                SoundSynthesizer.sfxStolenBad()
                emitHaptic(TactilePulse.REJECT)
                spawnCommodityDelta(stolenComm, -1, customLabel = "STOLEN", isRobbed = true)
                showRobberBanner("${thief.name} stole 1 ${stolenComm.displayName} from you!", speedDelay(2200))
            } else if (isLocalHudPlayer(thiefId)) {
                SoundSynthesizer.sfxCollect()
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                spawnCommodityDelta(stolenComm, 1)
                showRobberBanner("Stole 1 ${stolenComm.displayName} from ${victim.name}!", speedDelay(2000))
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
        updatePlayerMatchStats(
            mapOf(
                thiefId to { prev -> prev.copy(cardsStolenByMe = prev.cardsStolenByMe + 1) },
                victimId to { prev -> prev.copy(cardsStolenFromMe = prev.cardsStolenFromMe + 1) }
            )
        )

        val revealToLocal = isLocalHudPlayer(thiefId) || isLocalHudPlayer(victimId)
        val revealedName = if (revealToLocal) stolen.displayName else "a resource"
        addLog("${thief.name} stole $revealedName from ${victim.name}!", AncientGlyph.ROBBER)

        if (isLocalHudPlayer(victimId)) {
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
        } else if (isLocalHudPlayer(thiefId)) {
            SoundSynthesizer.sfxCollect()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            showRobberBanner("Stole 1 ${stolen.displayName} from ${victim.name}!", speedDelay(2100))
        } else {
            showRobberBanner("${thief.name} stole a resource from ${victim.name}!", speedDelay(1800))
        }

        val durMs = (1250 * s.aiSpeed.multiplier).toInt().coerceAtLeast(450)
        val stealAnim = FlyingStealCardAnim(
            id = animIdCounter++,
            resource = stolen,
            thiefId = thiefId,
            victimId = victimId,
            showFace = revealToLocal,
            durationMs = durMs
        )
        _state.update { it.copy(flyingStealCard = stealAnim) }
        delay(durMs.toLong())
        _state.update { it.copy(flyingStealCard = null) }

        if (isLocalHudPlayer(thiefId)) {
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
        getMap: Map<ResourceType, Int>,
        giveCommMap: Map<CommodityType, Int> = emptyMap(),
        getCommMap: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val pid = currentActorSeat(s)
        val human = s.players.getOrNull(pid) ?: return
        if (human.totalCards == 0) {
            _state.update { it.copy(tradeFeedbackMsg = "You hold no resource or commodity cards to offer the table.") }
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
            difficulty = s.activeAiDifficulty,
            board = s.board,
            roads = s.roads,
            ships = s.ships,
            knights = s.knights,
            metropolises = s.metropolises,
            merchant = s.merchant,
            barbarianPosition = s.barbarianPosition,
            devDeckNotEmpty = !s.board.expansionMode.hasCitiesAndKnights && s.devDeck.isNotEmpty(),
            playerGivesComm = giveCommMap,
            playerRequestsComm = getCommMap,
            proposerId = pid,
            harbormasterOwner = s.harbormasterOwner,
            damagedRoads = s.damagedRoads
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
        val activeGives = proposal.playerGives.filterValues { it > 0 }
        val activeGets = proposal.playerReceives.filterValues { it > 0 }
        val activeGivesComm = proposal.playerGivesComm.filterValues { it > 0 }
        val activeGetsComm = proposal.playerReceivesComm.filterValues { it > 0 }
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction(
                "AI_DIRECT_TRADE",
                mapOf(
                    "rivalId" to proposal.rivalId,
                    "give" to activeGives.entries.associate { it.key.name to it.value },
                    "get" to activeGets.entries.associate { it.key.name to it.value },
                    "giveComm" to activeGivesComm.entries.associate { it.key.name to it.value },
                    "getComm" to activeGetsComm.entries.associate { it.key.name to it.value }
                )
            )
            _state.update { it.copy(activeModal = null, rivalTradeStatus = RivalTradeStatus.Idle) }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val human = s.players.getOrNull(pid) ?: return
        val rival = s.players.getOrNull(proposal.rivalId) ?: return
        if ((activeGives.isEmpty() && activeGivesComm.isEmpty()) ||
            (activeGets.isEmpty() && activeGetsComm.isEmpty())
        ) return
        if (!CatanRulesEngine.canAffordBundle(human, activeGives, activeGivesComm)) return
        if (!CatanRulesEngine.canAffordBundle(rival, activeGets, activeGetsComm)) return

        recordUndoAction(s = s, actionLabel = "Trade", restoreUiMode = UiMode.IDLE)
        val isLocal = isLocalHudPlayer(pid, s)
        _state.update { st ->
            val h = st.players[pid]
            val ai = st.players[rival.id]
            val hRes = h.res.toMutableMap()
            val aiRes = ai.res.toMutableMap()
            val hComm = h.commodities.toMutableMap()
            val aiComm = ai.commodities.toMutableMap()

            activeGives.forEach { (r, qty) ->
                hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                aiRes[r] = (aiRes[r] ?: 0) + qty
            }
            activeGets.forEach { (r, qty) ->
                hRes[r] = (hRes[r] ?: 0) + qty
                aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
            }
            activeGivesComm.forEach { (c, qty) ->
                hComm[c] = ((hComm[c] ?: 0) - qty).coerceAtLeast(0)
                aiComm[c] = (aiComm[c] ?: 0) + qty
            }
            activeGetsComm.forEach { (c, qty) ->
                hComm[c] = (hComm[c] ?: 0) + qty
                aiComm[c] = ((aiComm[c] ?: 0) - qty).coerceAtLeast(0)
            }

            val newPlayers = st.players.toMutableList().apply {
                set(pid, h.copy(res = hRes, commodities = hComm))
                set(rival.id, ai.copy(res = aiRes, commodities = aiComm))
            }
            st.copy(
                players = newPlayers,
                activeModal = if (isLocal) null else st.activeModal,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        updatePlayerMatchStats(
            mapOf(
                pid to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) },
                rival.id to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) }
            )
        )
        if (isLocal) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            activeGivesComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
            activeGetsComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
        }
        val giveSummary = CatanRulesEngine.formatTradeBundle(activeGives, activeGivesComm)
        val getSummary = CatanRulesEngine.formatTradeBundle(activeGets, activeGetsComm)
        addLog("Table trade sealed with ${rival.name}: ${actorLabel(pid)} gave $giveSummary <-> received $getSummary!", AncientGlyph.PLAYER_TRADE)
        pulseHudPlayer(rival.id)
    }

    fun acceptAiTableTradeBroadcast(broadcast: AiTableTradeBroadcast) {
        val s = _state.value
        val pid = currentActorSeat(s)
        val human = s.players.getOrNull(pid) ?: return
        val proposer = s.players.getOrNull(broadcast.proposerId) ?: return
        val humanGives = broadcast.proposerRequests.filterValues { it > 0 }
        val humanReceives = broadcast.proposerOffers.filterValues { it > 0 }
        val humanGivesComm = broadcast.proposerRequestsComm.filterValues { it > 0 }
        val humanReceivesComm = broadcast.proposerOffersComm.filterValues { it > 0 }
        if (!CatanRulesEngine.canAffordBundle(human, humanGives, humanGivesComm)) return
        if (!CatanRulesEngine.canAffordBundle(proposer, humanReceives, humanReceivesComm)) return

        clearUndoHistory()
        _state.update { st ->
            val h = st.players[pid]
            val ai = st.players[proposer.id]
            val hRes = h.res.toMutableMap()
            val aiRes = ai.res.toMutableMap()
            val hComm = h.commodities.toMutableMap()
            val aiComm = ai.commodities.toMutableMap()

            humanGives.forEach { (r, qty) ->
                hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                aiRes[r] = (aiRes[r] ?: 0) + qty
            }
            humanReceives.forEach { (r, qty) ->
                hRes[r] = (hRes[r] ?: 0) + qty
                aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
            }
            humanGivesComm.forEach { (c, qty) ->
                hComm[c] = ((hComm[c] ?: 0) - qty).coerceAtLeast(0)
                aiComm[c] = (aiComm[c] ?: 0) + qty
            }
            humanReceivesComm.forEach { (c, qty) ->
                hComm[c] = (hComm[c] ?: 0) + qty
                aiComm[c] = ((aiComm[c] ?: 0) - qty).coerceAtLeast(0)
            }

            val newPlayers = st.players.toMutableList().apply {
                set(pid, h.copy(res = hRes, commodities = hComm))
                set(proposer.id, ai.copy(res = aiRes, commodities = aiComm))
            }
            st.copy(
                players = newPlayers,
                activeModal = null,
                pendingAiTradeOffer = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        updatePlayerMatchStats(
            mapOf(
                pid to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) },
                proposer.id to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) }
            )
        )
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val giveSummary = CatanRulesEngine.formatTradeBundle(humanGives, humanGivesComm)
        val getSummary = CatanRulesEngine.formatTradeBundle(humanReceives, humanReceivesComm)
        addLog("${actorLabel(pid)} accepted ${proposer.name}'s table offer ($giveSummary <-> $getSummary)!", AncientGlyph.PLAYER_TRADE)
        humanGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
        humanReceives.forEach { (r, qty) -> spawnCardDelta(r, qty) }
        humanGivesComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
        humanReceivesComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
        pulseHudPlayer(proposer.id)

        aiTableTradeDeferred?.complete(HumanTableTradeDecision.AcceptExact)
        aiTableTradeDeferred = null
    }

    fun sendCounterOfferToRival(
        rivalId: Int,
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>,
        giveCommMap: Map<CommodityType, Int> = emptyMap(),
        getCommMap: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val pid = currentActorSeat(s)
        val human = s.players.getOrNull(pid) ?: return
        val rival = s.players.getOrNull(rivalId) ?: return
        val activeGives = giveMap.filterValues { it > 0 }
        val activeGets = getMap.filterValues { it > 0 }
        val activeGivesComm = if (s.board.expansionMode.hasCitiesAndKnights) giveCommMap.filterValues { it > 0 } else emptyMap()
        val activeGetsComm = if (s.board.expansionMode.hasCitiesAndKnights) getCommMap.filterValues { it > 0 } else emptyMap()

        if ((activeGives.isEmpty() && activeGivesComm.isEmpty()) ||
            (activeGets.isEmpty() && activeGetsComm.isEmpty())
        ) return
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty()) return
        if (activeGivesComm.keys.intersect(activeGetsComm.keys).isNotEmpty()) return
        if (!CatanRulesEngine.canAffordBundle(human, activeGives, activeGivesComm)) {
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
            difficulty = s.activeAiDifficulty,
            board = s.board,
            roads = s.roads,
            ships = s.ships,
            knights = s.knights,
            metropolises = s.metropolises,
            merchant = s.merchant,
            barbarianPosition = s.barbarianPosition,
            devDeckNotEmpty = !s.board.expansionMode.hasCitiesAndKnights && s.devDeck.isNotEmpty(),
            playerGivesComm = activeGivesComm,
            playerRequestsComm = activeGetsComm,
            proposerId = pid,
            harbormasterOwner = s.harbormasterOwner,
            damagedRoads = s.damagedRoads
        )

        if (proposal.decision == RivalTradeDecision.ACCEPT &&
            CatanRulesEngine.canAffordBundle(rival, activeGets, activeGetsComm)
        ) {
            acceptRivalTradeProposal(
                RivalTradeProposal(
                    rivalId = rival.id,
                    rivalName = rival.name,
                    rivalTitle = proposal.rivalTitle,
                    decision = RivalTradeDecision.ACCEPT,
                    dialogue = proposal.dialogue,
                    moodTag = proposal.moodTag,
                    playerGives = activeGives,
                    playerReceives = activeGets,
                    playerGivesComm = activeGivesComm,
                    playerReceivesComm = activeGetsComm
                )
            )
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
                            responses = updatedResponses,
                            proposedGivesComm = activeGivesComm,
                            proposedReceivesComm = activeGetsComm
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
        humanRequests: Map<ResourceType, Int>,
        humanGivesComm: Map<CommodityType, Int> = emptyMap(),
        humanRequestsComm: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val pid = currentActorSeat(s)
        val human = s.players.getOrNull(pid) ?: return
        val proposer = s.players.getOrNull(broadcast.proposerId) ?: return
        val activeGives = humanGives.filterValues { it > 0 }
        val activeGets = humanRequests.filterValues { it > 0 }
        val activeGivesComm = if (s.board.expansionMode.hasCitiesAndKnights) humanGivesComm.filterValues { it > 0 } else emptyMap()
        val activeGetsComm = if (s.board.expansionMode.hasCitiesAndKnights) humanRequestsComm.filterValues { it > 0 } else emptyMap()

        if ((activeGives.isEmpty() && activeGivesComm.isEmpty()) ||
            (activeGets.isEmpty() && activeGetsComm.isEmpty())
        ) return
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty()) return
        if (activeGivesComm.keys.intersect(activeGetsComm.keys).isNotEmpty()) return
        if (!CatanRulesEngine.canAffordBundle(human, activeGives, activeGivesComm)) {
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
            broadcastContext = broadcast,
            board = s.board,
            roads = s.roads,
            ships = s.ships,
            knights = s.knights,
            metropolises = s.metropolises,
            merchant = s.merchant,
            barbarianPosition = s.barbarianPosition,
            devDeckNotEmpty = !s.board.expansionMode.hasCitiesAndKnights && s.devDeck.isNotEmpty(),
            playerGivesComm = activeGivesComm,
            playerRequestsComm = activeGetsComm,
            proposerId = pid,
            harbormasterOwner = s.harbormasterOwner,
            damagedRoads = s.damagedRoads
        )

        if (evaluation.decision == RivalTradeDecision.ACCEPT &&
            CatanRulesEngine.canAffordBundle(proposer, activeGets, activeGetsComm)
        ) {
            clearUndoHistory()
            _state.update { st ->
                val h = st.players[pid]
                val ai = st.players[proposer.id]
                val hRes = h.res.toMutableMap()
                val aiRes = ai.res.toMutableMap()
                val hComm = h.commodities.toMutableMap()
                val aiComm = ai.commodities.toMutableMap()

                activeGives.forEach { (r, qty) ->
                    hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                    aiRes[r] = (aiRes[r] ?: 0) + qty
                }
                activeGets.forEach { (r, qty) ->
                    hRes[r] = (hRes[r] ?: 0) + qty
                    aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
                }
                activeGivesComm.forEach { (c, qty) ->
                    hComm[c] = ((hComm[c] ?: 0) - qty).coerceAtLeast(0)
                    aiComm[c] = (aiComm[c] ?: 0) + qty
                }
                activeGetsComm.forEach { (c, qty) ->
                    hComm[c] = (hComm[c] ?: 0) + qty
                    aiComm[c] = ((aiComm[c] ?: 0) - qty).coerceAtLeast(0)
                }

                val newPlayers = st.players.toMutableList().apply {
                    set(pid, h.copy(res = hRes, commodities = hComm))
                    set(proposer.id, ai.copy(res = aiRes, commodities = aiComm))
                }
                st.copy(
                    players = newPlayers,
                    activeModal = null,
                    pendingAiTradeOffer = null,
                    tradeFeedbackMsg = "",
                    rivalTradeStatus = RivalTradeStatus.Idle
                )
            }
            SoundSynthesizer.sfxTradeComplete()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            val giveSummary = CatanRulesEngine.formatTradeBundle(activeGives, activeGivesComm)
            val getSummary = CatanRulesEngine.formatTradeBundle(activeGets, activeGetsComm)
            addLog("${proposer.name} accepted ${actorLabel(pid)}'s counter-offer ($giveSummary <-> $getSummary)!", AncientGlyph.PLAYER_TRADE)
            activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            activeGivesComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
            activeGetsComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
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

    fun openCounterForPendingAiTrade() {
        val pending = _state.value.pendingAiTradeOffer ?: return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = ActiveModal.AiTableTradeOffer(
                    broadcast = pending,
                    startInCounterMode = true
                ),
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
    }

    fun toggleAiTradeOffersMuted() {
        val nextMuted = !_state.value.aiTradeOffersMuted
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { it.copy(aiTradeOffersMuted = nextMuted) }
        if (nextMuted) {
            addLog("Incoming AI trade offers muted (AI rivals still trade with each other).", AncientGlyph.PLAYER_TRADE)
        } else {
            addLog("Incoming AI trade offers enabled.", AncientGlyph.PLAYER_TRADE)
        }
    }

    fun muteAiTradeOffersAndPass() {
        val s = _state.value
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        val activeOffer = s.activeHumanTradeOffer
        if (activeOffer != null && activeOffer.isAiInitiated) {
            if (s.playMode.isRemoteClient) {
                sendRemoteClientAction("RESPOND_HUMAN_TRADE", mapOf("accept" to false))
                _state.update {
                    it.copy(
                        aiTradeOffersMuted = true,
                        activeModal = null,
                        tradeFeedbackMsg = ""
                    )
                }
                addLog("Incoming AI trade offers muted.", AncientGlyph.PLAYER_TRADE)
                return
            }
            val nextResponses = activeOffer.responses.mapValues { (seatId, dec) ->
                if (dec == HumanTradeDecision.PENDING && s.players.getOrNull(seatId)?.isHuman == true) {
                    HumanTradeDecision.DECLINED
                } else {
                    dec
                }
            }
            val updatedOffer = activeOffer.copy(responses = nextResponses)
            _state.update {
                it.copy(
                    aiTradeOffersMuted = true,
                    activeHumanTradeOffer = updatedOffer,
                    activeModal = null,
                    pendingAiTradeOffer = null,
                    tradeFeedbackMsg = "",
                    rivalTradeStatus = RivalTradeStatus.Idle
                )
            }
            addLog("Incoming AI trade offers muted — re-enable anytime in the HUD or Menu.", AncientGlyph.PLAYER_TRADE)
            aiMultiTableTradeDeferred?.complete(updatedOffer)
            aiMultiTableTradeDeferred = null
            return
        }
        _state.update {
            it.copy(
                aiTradeOffersMuted = true,
                activeModal = null,
                pendingAiTradeOffer = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        addLog("Incoming AI trade offers muted — re-enable anytime in the HUD or Menu.", AncientGlyph.PLAYER_TRADE)
        aiTableTradeDeferred?.complete(HumanTableTradeDecision.PassToTable)
        aiTableTradeDeferred = null
    }

    fun passAiTableTradeOffer() {
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                pendingAiTradeOffer = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        aiTableTradeDeferred?.complete(HumanTableTradeDecision.PassToTable)
        aiTableTradeDeferred = null
    }

    // =========================================================================
    // WHOLE-TABLE TRADING (PASS & PLAY + WI-FI LAN + AI BOTS)
    // =========================================================================
    fun proposeHumanTrade(
        giveMap: Map<ResourceType, Int>,
        wantMap: Map<ResourceType, Int>,
        targetPlayerIds: List<Int> = emptyList(),
        giveCommMap: Map<CommodityType, Int> = emptyMap(),
        wantCommMap: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val activeGives = giveMap.filterValues { it > 0 }
        val activeWants = wantMap.filterValues { it > 0 }
        val activeGivesComm = if (s.board.expansionMode.hasCitiesAndKnights) giveCommMap.filterValues { it > 0 } else emptyMap()
        val activeWantsComm = if (s.board.expansionMode.hasCitiesAndKnights) wantCommMap.filterValues { it > 0 } else emptyMap()
        if ((activeGives.isEmpty() && activeGivesComm.isEmpty()) ||
            (activeWants.isEmpty() && activeWantsComm.isEmpty())
        ) return
        if (activeGives.keys.intersect(activeWants.keys).isNotEmpty()) return
        if (activeGivesComm.keys.intersect(activeWantsComm.keys).isNotEmpty()) return

        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || !s.hasRolled) return
            sendRemoteClientAction(
                "PROPOSE_HUMAN_TRADE",
                mapOf(
                    "give" to activeGives.entries.associate { it.key.name to it.value },
                    "want" to activeWants.entries.associate { it.key.name to it.value },
                    "giveComm" to activeGivesComm.entries.associate { it.key.name to it.value },
                    "wantComm" to activeWantsComm.entries.associate { it.key.name to it.value }
                )
            )
            _state.update { it.copy(activeModal = null, tradeFeedbackMsg = "Table trade offer broadcast to all players.") }
            return
        }

        if (!canActOnCurrentTurn(s) || !s.hasRolled) return
        val pid = s.currentPlayer
        val proposer = s.players.getOrNull(pid) ?: return
        if (!CatanRulesEngine.canAffordBundle(proposer, activeGives, activeGivesComm)) {
            _state.update { it.copy(tradeFeedbackMsg = "You do not hold those cards to offer.") }
            return
        }

        // Always broadcast to the ENTIRE table (all other humans AND all AI bots)
        val allTargets = s.players.filter { it.id != pid }.map { it.id }
        if (allTargets.isEmpty()) return

        val aiTargets = allTargets.filter { tid -> s.players.getOrNull(tid)?.isHuman == false }
        val aiProposalsMap = mutableMapOf<Int, RivalTradeProposal>()
        if (aiTargets.isNotEmpty()) {
            val round = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
                playerGives = activeGives,
                playerRequests = activeWants,
                vpTarget = s.vpTarget,
                players = s.players,
                buildings = s.buildings,
                longestRoadOwner = s.longestRoadOwner,
                largestArmyOwner = s.largestArmyOwner,
                difficulty = s.activeAiDifficulty,
                board = s.board,
                roads = s.roads,
                ships = s.ships,
                knights = s.knights,
                metropolises = s.metropolises,
                merchant = s.merchant,
                barbarianPosition = s.barbarianPosition,
                devDeckNotEmpty = !s.board.expansionMode.hasCitiesAndKnights && s.devDeck.isNotEmpty(),
                playerGivesComm = activeGivesComm,
                playerRequestsComm = activeWantsComm,
                proposerId = pid,
                harbormasterOwner = s.harbormasterOwner,
                damagedRoads = s.damagedRoads
            )
            round.responses.forEach { prop ->
                if (prop.rivalId in aiTargets) {
                    aiProposalsMap[prop.rivalId] = prop
                }
            }
        }

        val initialResponses = allTargets.associateWith { tid ->
            val seat = s.players.getOrNull(tid)
            when {
                seat == null -> HumanTradeDecision.DECLINED
                !seat.isHuman -> when (aiProposalsMap[tid]?.decision) {
                    RivalTradeDecision.ACCEPT -> HumanTradeDecision.WILLING
                    RivalTradeDecision.COUNTER -> HumanTradeDecision.COUNTER
                    else -> HumanTradeDecision.DECLINED
                }
                s.playMode == PlayMode.LAN_HOST && tid in s.lanState.disconnectedSeatIds ->
                    HumanTradeDecision.DECLINED
                else -> HumanTradeDecision.PENDING
            }
        }

        val anyTableAlive = initialResponses.values.any {
            it == HumanTradeDecision.PENDING || it.isWilling || it == HumanTradeDecision.COUNTER
        }
        val giveSummary = CatanRulesEngine.formatTradeBundle(activeGives, activeGivesComm)
        val wantSummary = CatanRulesEngine.formatTradeBundle(activeWants, activeWantsComm)

        if (!anyTableAlive) {
            SoundSynthesizer.sfxTradeRejected()
            addLog("${proposer.name} offered the table ($giveSummary <-> $wantSummary), but everyone declined.", AncientGlyph.PLAYER_TRADE)
            _state.update { it.copy(tradeFeedbackMsg = "Everyone at the table declined that offer.") }
            return
        }

        val offer = HumanTradeOffer(
            id = humanTradeIdCounter++,
            proposerId = pid,
            give = activeGives,
            want = activeWants,
            giveComm = activeGivesComm,
            wantComm = activeWantsComm,
            targetPlayerIds = allTargets,
            responses = initialResponses,
            aiProposals = aiProposalsMap,
            isAiInitiated = false
        )

        SoundSynthesizer.sfxIncomingTradeKnock()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("${proposer.name} offered the whole table: $giveSummary <-> $wantSummary.", AncientGlyph.PLAYER_TRADE)

        if (s.playMode == PlayMode.PASS_AND_PLAY) {
            // Shared table response board — no slow privacy handoff screens
            _state.update {
                it.copy(
                    activeHumanTradeOffer = offer,
                    activeModal = ActiveModal.TableTradeBoard(offer),
                    tradeFeedbackMsg = ""
                )
            }
        } else {
            // LAN_HOST: Proposer sees live TableTradeBoard; pending humans see HumanTradeResponse
            _state.update { st ->
                val hostModal = when {
                    pid == 0 -> ActiveModal.TableTradeBoard(offer)
                    initialResponses[0] == HumanTradeDecision.PENDING -> ActiveModal.HumanTradeResponse(offer, 0)
                    else -> null
                }
                st.copy(
                    activeHumanTradeOffer = offer,
                    activeModal = hostModal,
                    tradeFeedbackMsg = ""
                )
            }
        }
    }

    fun respondToHumanTrade(accept: Boolean, explicitResponderId: Int? = null) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("RESPOND_HUMAN_TRADE", mapOf("accept" to accept))
            _state.update { it.copy(activeModal = null, tradeFeedbackMsg = "") }
            return
        }
        val offer = s.activeHumanTradeOffer ?: return
        val responderId = if (s.playMode == PlayMode.PASS_AND_PLAY && explicitResponderId != null) {
            explicitResponderId
        } else {
            currentActorSeat(s)
        }
        if (responderId !in offer.targetPlayerIds) return
        val responder = s.players.getOrNull(responderId) ?: return
        if (!responder.isHuman) return

        // On LAN (or AI offers), ignore duplicate clicks once already answered; on Pass & Play human offers allow toggling
        val currentDec = offer.responses[responderId] ?: HumanTradeDecision.PENDING
        if (offer.isAiInitiated && currentDec != HumanTradeDecision.PENDING) return
        if (s.playMode != PlayMode.PASS_AND_PLAY && currentDec != HumanTradeDecision.PENDING) return

        // Deferred affordability check: protects card secrecy on the shared Pass & Play board
        if (accept && !CatanRulesEngine.canAffordBundle(responder, offer.want, offer.wantComm)) {
            SoundSynthesizer.sfxTradeRejected()
            emitHaptic(TactilePulse.STONE_TAP)
            _state.update {
                it.copy(tradeFeedbackMsg = "${responder.name} does not hold the requested cards.")
            }
            return
        }

        val nextDecision = if (accept) HumanTradeDecision.WILLING else HumanTradeDecision.DECLINED
        val nextResponses = offer.responses + (responderId to nextDecision)
        val updatedOffer = offer.copy(responses = nextResponses)

        if (accept) {
            SoundSynthesizer.sfxBronzeLatch()
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
        } else {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
        }

        // Branch A: AI-initiated multiplayer table offer — wait for all connected humans, then AI resolves by lowest VP
        if (offer.isAiInitiated) {
            val remainingPendingHumans = updatedOffer.targetPlayerIds.any { tid ->
                val seat = s.players.getOrNull(tid)
                seat != null && seat.isHuman &&
                    updatedOffer.responses[tid] == HumanTradeDecision.PENDING &&
                    (s.playMode != PlayMode.LAN_HOST || tid !in s.lanState.disconnectedSeatIds)
            }
            _state.update { st ->
                val nextModal = when {
                    !remainingPendingHumans -> null
                    st.playMode == PlayMode.PASS_AND_PLAY -> ActiveModal.TableTradeBoard(updatedOffer)
                    responderId == 0 -> null
                    st.activeModal is ActiveModal.HumanTradeResponse ->
                        ActiveModal.HumanTradeResponse(updatedOffer, 0)
                    else -> st.activeModal
                }
                st.copy(
                    activeHumanTradeOffer = updatedOffer,
                    activeModal = nextModal,
                    tradeFeedbackMsg = ""
                )
            }
            if (!remainingPendingHumans) {
                aiMultiTableTradeDeferred?.complete(updatedOffer)
                aiMultiTableTradeDeferred = null
            }
            return
        }

        // Branch B: Human-initiated table offer — proposer chooses from willing partners (human or AI)
        val anyAlive = nextResponses.values.any {
            it == HumanTradeDecision.PENDING || it.isWilling || it == HumanTradeDecision.COUNTER
        }
        val proposerName = s.players.getOrNull(offer.proposerId)?.name ?: "Player ${offer.proposerId + 1}"
        if (!anyAlive) {
            SoundSynthesizer.sfxTradeRejected()
            _state.update { st ->
                st.copy(
                    activeHumanTradeOffer = null,
                    activeModal = if (st.activeModal is ActiveModal.TableTradeBoard || st.activeModal is ActiveModal.HumanTradeResponse) null else st.activeModal,
                    tradeFeedbackMsg = "Everyone at the table declined the offer."
                )
            }
            addLog("Table trade offer from $proposerName was declined by the whole table.", AncientGlyph.PLAYER_TRADE)
            return
        }

        _state.update { st ->
            val nextModal = when {
                st.playMode == PlayMode.PASS_AND_PLAY -> ActiveModal.TableTradeBoard(updatedOffer)
                offer.proposerId == 0 -> ActiveModal.TableTradeBoard(updatedOffer)
                responderId == 0 -> null
                st.activeModal is ActiveModal.HumanTradeResponse -> ActiveModal.HumanTradeResponse(updatedOffer, 0)
                else -> st.activeModal
            }
            st.copy(
                activeHumanTradeOffer = updatedOffer,
                activeModal = nextModal,
                tradeFeedbackMsg = ""
            )
        }
    }

    fun selectTableTradePartner(partnerId: Int, acceptAiCounter: Boolean = false) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction(
                "SELECT_TRADE_PARTNER",
                mapOf("partnerId" to partnerId, "acceptCounter" to acceptAiCounter)
            )
            _state.update { it.copy(activeModal = null, tradeFeedbackMsg = "") }
            return
        }
        val offer = s.activeHumanTradeOffer ?: return
        if (offer.isAiInitiated) return
        if (offer.proposerId != currentActorSeat(s)) return
        if (partnerId !in offer.targetPlayerIds) return

        val proposer = s.players.getOrNull(offer.proposerId) ?: return
        val partner = s.players.getOrNull(partnerId) ?: return

        val finalGive: Map<ResourceType, Int>
        val finalGiveComm: Map<CommodityType, Int>
        val finalWant: Map<ResourceType, Int>
        val finalWantComm: Map<CommodityType, Int>

        if (acceptAiCounter) {
            val aiProp = offer.aiProposals[partnerId] ?: return
            if (aiProp.decision != RivalTradeDecision.COUNTER) return
            finalGive = aiProp.playerGives.filterValues { it > 0 }
            finalGiveComm = aiProp.playerGivesComm.filterValues { it > 0 }
            finalWant = aiProp.playerReceives.filterValues { it > 0 }
            finalWantComm = aiProp.playerReceivesComm.filterValues { it > 0 }
        } else {
            if (offer.responses[partnerId]?.isWilling != true) return
            finalGive = offer.give
            finalGiveComm = offer.giveComm
            finalWant = offer.want
            finalWantComm = offer.wantComm
        }

        if (!CatanRulesEngine.canAffordBundle(proposer, finalGive, finalGiveComm) ||
            !CatanRulesEngine.canAffordBundle(partner, finalWant, finalWantComm)
        ) {
            SoundSynthesizer.sfxTradeRejected()
            _state.update { it.copy(tradeFeedbackMsg = "One of the players no longer holds those cards.") }
            return
        }

        recordUndoAction(s = s, actionLabel = "Table Trade", restoreUiMode = UiMode.IDLE)
        _state.update { st ->
            val p = st.players[offer.proposerId]
            val r = st.players[partnerId]
            val pRes = p.res.toMutableMap()
            val rRes = r.res.toMutableMap()
            val pComm = p.commodities.toMutableMap()
            val rComm = r.commodities.toMutableMap()
            finalGive.forEach { (res, qty) ->
                pRes[res] = ((pRes[res] ?: 0) - qty).coerceAtLeast(0)
                rRes[res] = (rRes[res] ?: 0) + qty
            }
            finalWant.forEach { (res, qty) ->
                pRes[res] = (pRes[res] ?: 0) + qty
                rRes[res] = ((rRes[res] ?: 0) - qty).coerceAtLeast(0)
            }
            finalGiveComm.forEach { (comm, qty) ->
                pComm[comm] = ((pComm[comm] ?: 0) - qty).coerceAtLeast(0)
                rComm[comm] = (rComm[comm] ?: 0) + qty
            }
            finalWantComm.forEach { (comm, qty) ->
                pComm[comm] = (pComm[comm] ?: 0) + qty
                rComm[comm] = ((rComm[comm] ?: 0) - qty).coerceAtLeast(0)
            }
            val updated = st.players.toMutableList().apply {
                set(offer.proposerId, p.copy(res = pRes, commodities = pComm))
                set(partnerId, r.copy(res = rRes, commodities = rComm))
            }
            st.copy(
                players = updated,
                activeHumanTradeOffer = null,
                activeModal = null,
                tradeFeedbackMsg = "",
                rivalTradeStatus = RivalTradeStatus.Idle
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        updatePlayerMatchStats(
            mapOf(
                offer.proposerId to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) },
                partnerId to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) }
            )
        )
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val giveSummary = CatanRulesEngine.formatTradeBundle(finalGive, finalGiveComm)
        val wantSummary = CatanRulesEngine.formatTradeBundle(finalWant, finalWantComm)
        val counterSuffix = if (acceptAiCounter) " (counter-offer)" else ""
        addLog(
            "Table trade sealed$counterSuffix: ${proposer.name} ($giveSummary) <-> ${partner.name} ($wantSummary)!",
            AncientGlyph.PLAYER_TRADE
        )
        if (isLocalHudPlayer(offer.proposerId, s)) {
            finalGive.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            finalWant.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            finalGiveComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
            finalWantComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
        } else if (isLocalHudPlayer(partnerId, s)) {
            finalGive.forEach { (r, qty) -> spawnCardDelta(r, qty) }
            finalWant.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
            finalGiveComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
            finalWantComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
        }
        pulseHudPlayer(offer.proposerId)
        pulseHudPlayer(partnerId)
        grantTurnTimerActionBonus()
        if (!s.playMode.isLan) autoSaveNow()
    }

    fun cancelHumanTradeOffer() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("CANCEL_HUMAN_TRADE")
            _state.update { it.copy(activeModal = null) }
            return
        }
        val offer = s.activeHumanTradeOffer ?: return
        if (offer.isAiInitiated) return
        if (offer.proposerId != currentActorSeat(s)) return
        SoundSynthesizer.sfxModalClose()
        _state.update { st ->
            st.copy(
                activeHumanTradeOffer = null,
                activeModal = if (st.activeModal is ActiveModal.HumanTradeResponse || st.activeModal is ActiveModal.TableTradeBoard) null else st.activeModal,
                tradeFeedbackMsg = ""
            )
        }
        addLog("${actorLabel(offer.proposerId)} withdrew the table trade offer.", AncientGlyph.PLAYER_TRADE)
    }

    // =========================================================================
    // TRADING & DEVELOPMENT CARDS
    // =========================================================================
    fun executeMaritimeBankTrade(
        giveRes: ResourceType? = null,
        giveComm: CommodityType? = null,
        getRes: ResourceType? = null,
        getComm: CommodityType? = null,
        batches: Int = 1
    ) {
        val s = _state.value
        if (batches < 1) return
        // Require exactly one Give type and one Get type, never identical
        if ((giveRes == null) == (giveComm == null)) return
        if ((getRes == null) == (getComm == null)) return
        if (giveRes != null && giveRes == getRes) return
        if (giveComm != null && giveComm == getComm) return
        if ((giveComm != null || getComm != null) && !s.board.expansionMode.hasCitiesAndKnights) return

        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || !s.hasRolled) return
            val payload = mutableMapOf<String, Any?>("batches" to batches)
            giveRes?.let { payload["give"] = it.name }
            giveComm?.let { payload["giveComm"] = it.name }
            getRes?.let { payload["get"] = it.name }
            getComm?.let { payload["getComm"] = it.name }
            sendRemoteClientAction("BANK_TRADE", payload)
            return
        }

        if (!canActOnCurrentTurn(s) || !s.hasRolled) return
        val pid = s.currentPlayer
        val p = s.players[pid]

        val rate = if (giveRes != null) {
            ExpansionRulesEngine.getEffectiveResourceTradeRate(pid, giveRes, s.board, s.buildings, s.merchant)
        } else {
            ExpansionRulesEngine.getCommodityTradeRate(pid, p, s.board, s.buildings)
        }
        val totalGive = rate * batches
        val available = if (giveRes != null) (p.res[giveRes] ?: 0) else (p.commodities[giveComm!!] ?: 0)
        if (available < totalGive) return

        val giveLabel = giveRes?.displayName ?: giveComm!!.displayName
        val getLabel = getRes?.displayName ?: getComm!!.displayName
        recordUndoAction(s = s, actionLabel = "Bank Trade", restoreUiMode = UiMode.IDLE)
        val isLocal = isLocalHudPlayer(pid, s)
        _state.update { st ->
            val h = st.players[pid]
            val newRes = h.res.toMutableMap()
            val newComm = h.commodities.toMutableMap()
            if (giveRes != null) {
                newRes[giveRes] = ((newRes[giveRes] ?: 0) - totalGive).coerceAtLeast(0)
            } else if (giveComm != null) {
                newComm[giveComm] = ((newComm[giveComm] ?: 0) - totalGive).coerceAtLeast(0)
            }
            if (getRes != null) {
                newRes[getRes] = (newRes[getRes] ?: 0) + batches
            } else if (getComm != null) {
                newComm[getComm] = (newComm[getComm] ?: 0) + batches
            }
            val newPlayers = st.players.toMutableList().apply {
                set(pid, h.copy(res = newRes, commodities = newComm))
            }
            st.copy(
                players = newPlayers,
                tradeFeedbackMsg = "Traded $totalGive $giveLabel -> $batches $getLabel!"
            )
        }
        SoundSynthesizer.sfxTradeComplete()
        updatePlayerMatchStat(pid) { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) }
        if (isLocal) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            giveRes?.let { spawnCardDelta(it, -totalGive) }
            giveComm?.let { spawnCommodityDelta(it, -totalGive) }
            getRes?.let { spawnCardDelta(it, batches) }
            getComm?.let { spawnCommodityDelta(it, batches) }
        }
        val glyph = if (giveComm != null || getComm != null) AncientGlyph.TRADE_SHIP else AncientGlyph.BALANCE_SCALES
        addLog("${actorLabel(pid)} traded $totalGive $giveLabel for $batches $getLabel.", glyph)
    }

    fun executeBankTrade(giveRes: ResourceType, getRes: ResourceType, batches: Int = 1) {
        executeMaritimeBankTrade(giveRes = giveRes, getRes = getRes, batches = batches)
    }

    fun executeCommodityBankTrade(giveComm: CommodityType, getRes: ResourceType, batches: Int = 1) {
        executeMaritimeBankTrade(giveComm = giveComm, getRes = getRes, batches = batches)
    }

    fun executeAiTrade(
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>,
        giveCommMap: Map<CommodityType, Int> = emptyMap(),
        getCommMap: Map<CommodityType, Int> = emptyMap()
    ) {
        val s = _state.value
        val activeGives = giveMap.filterValues { it > 0 }
        val activeGets = getMap.filterValues { it > 0 }
        val activeGivesComm = if (s.board.expansionMode.hasCitiesAndKnights) giveCommMap.filterValues { it > 0 } else emptyMap()
        val activeGetsComm = if (s.board.expansionMode.hasCitiesAndKnights) getCommMap.filterValues { it > 0 } else emptyMap()
        if ((activeGives.isEmpty() && activeGivesComm.isEmpty()) ||
            (activeGets.isEmpty() && activeGetsComm.isEmpty())
        ) return
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty()) return
        if (activeGivesComm.keys.intersect(activeGetsComm.keys).isNotEmpty()) return
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || !s.hasRolled) return
            sendRemoteClientAction(
                "AI_TABLE_TRADE",
                mapOf(
                    "give" to activeGives.entries.associate { it.key.name to it.value },
                    "get" to activeGets.entries.associate { it.key.name to it.value },
                    "giveComm" to activeGivesComm.entries.associate { it.key.name to it.value },
                    "getComm" to activeGetsComm.entries.associate { it.key.name to it.value }
                )
            )
            return
        }
        if (!canActOnCurrentTurn(s) || !s.hasRolled) return
        val pid = s.currentPlayer
        val p = s.players[pid]
        if (!CatanRulesEngine.canAffordBundle(p, activeGives, activeGivesComm)) return

        val aiCandidates = s.players.filter { !it.isHuman && it.id != pid }
        if (aiCandidates.isEmpty()) {
            _state.update { it.copy(tradeFeedbackMsg = "No AI rivals at this table — use the Players tab to trade with human players.") }
            return
        }

        val (partner, _) = CatanRulesEngine.evaluateAiTradePartner(
            giveMap = activeGives,
            getMap = activeGets,
            candidates = aiCandidates,
            difficulty = s.activeAiDifficulty,
            giveCommMap = activeGivesComm,
            getCommMap = activeGetsComm
        )

        if (partner != null) {
            recordUndoAction(s = s, actionLabel = "Trade", restoreUiMode = UiMode.IDLE)
            val isLocal = isLocalHudPlayer(pid, s)
            _state.update { st ->
                val h = st.players[pid]
                val ai = st.players[partner.id]
                val hRes = h.res.toMutableMap()
                val aiRes = ai.res.toMutableMap()
                val hComm = h.commodities.toMutableMap()
                val aiComm = ai.commodities.toMutableMap()

                activeGives.forEach { (r, qty) ->
                    hRes[r] = ((hRes[r] ?: 0) - qty).coerceAtLeast(0)
                    aiRes[r] = (aiRes[r] ?: 0) + qty
                }
                activeGets.forEach { (r, qty) ->
                    hRes[r] = (hRes[r] ?: 0) + qty
                    aiRes[r] = ((aiRes[r] ?: 0) - qty).coerceAtLeast(0)
                }
                activeGivesComm.forEach { (c, qty) ->
                    hComm[c] = ((hComm[c] ?: 0) - qty).coerceAtLeast(0)
                    aiComm[c] = (aiComm[c] ?: 0) + qty
                }
                activeGetsComm.forEach { (c, qty) ->
                    hComm[c] = (hComm[c] ?: 0) + qty
                    aiComm[c] = ((aiComm[c] ?: 0) - qty).coerceAtLeast(0)
                }

                val newPlayers = st.players.toMutableList().apply {
                    set(pid, h.copy(res = hRes, commodities = hComm))
                    set(partner.id, ai.copy(res = aiRes, commodities = aiComm))
                }
                st.copy(players = newPlayers, activeModal = if (isLocal) null else st.activeModal, tradeFeedbackMsg = "")
            }
            SoundSynthesizer.sfxTradeComplete()
            updatePlayerMatchStats(
                mapOf(
                    pid to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) },
                    partner.id to { prev -> prev.copy(tradesCompleted = prev.tradesCompleted + 1) }
                )
            )
            if (isLocal) {
                emitHaptic(TactilePulse.BRONZE_CONFIRM)
                activeGives.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
                activeGets.forEach { (r, qty) -> spawnCardDelta(r, qty) }
                activeGivesComm.forEach { (c, qty) -> spawnCommodityDelta(c, -qty) }
                activeGetsComm.forEach { (c, qty) -> spawnCommodityDelta(c, qty) }
            }
            val giveSummary = CatanRulesEngine.formatTradeBundle(activeGives, activeGivesComm)
            val getSummary = CatanRulesEngine.formatTradeBundle(activeGets, activeGetsComm)
            addLog("Table trade: ${partner.name} accepted ${actorLabel(pid)}'s offer ($giveSummary <-> $getSummary)!", AncientGlyph.PLAYER_TRADE)
            pulseHudPlayer(partner.id)
        } else {
            negotiateTableTradeWithAi(
                giveMap = activeGives,
                getMap = activeGets,
                giveCommMap = activeGivesComm,
                getCommMap = activeGetsComm
            )
        }
    }

    fun buyDevCard() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || !s.hasRolled) return
            sendRemoteClientAction("BUY_DEV")
            return
        }
        if (!canActOnCurrentTurn(s) || !s.hasRolled) return
        val pid = s.currentPlayer
        val p = s.players[pid]
        if (s.devDeck.isEmpty() || !CatanRulesEngine.canAfford(p, BUILD_COST_DEV)) return

        recordUndoAction(s = s, actionLabel = "Buy Dev Card", restoreUiMode = UiMode.IDLE)
        val drawn = s.devDeck.last()
        val remainingDeck = s.devDeck.dropLast(1)
        val isLocal = isLocalHudPlayer(pid, s)

        _state.update { st ->
            val h = st.players[pid]
            val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_DEV)
            val newPlayers = st.players.toMutableList().apply {
                set(pid, h.copy(res = newRes, newDev = h.newDev + drawn))
            }
            st.copy(players = newPlayers, devDeck = remainingDeck)
        }
        if (isLocal) {
            BUILD_COST_DEV.forEach { (r, n) -> spawnCardDelta(r, -n) }
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
        }
        SoundSynthesizer.sfxDevCard(hushed = !isLocal)
        if (s.playMode == PlayMode.SOLO && pid == 0) {
            addLog("You drew a ${drawn.displayName} card!", AncientGlyph.SCROLL)
        } else {
            addLog("${actorLabel(pid)} bought a Development Card!", AncientGlyph.SCROLL)
        }
        checkVictory()
    }

    fun playDevCard(indexInDev: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || s.devPlayedThisTurn) return
            sendRemoteClientAction("PLAY_DEV", mapOf("idx" to indexInDev))
            _state.update { it.copy(activeModal = null) }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val p = s.players[pid]
        if (s.devPlayedThisTurn || indexInDev !in p.dev.indices) return
        val card = p.dev[indexInDev]
        if (card == DevCardType.VP) return

        val isLocal = isLocalHudPlayer(pid, s)
        val who = actorLabel(pid, s)
        SoundSynthesizer.sfxDevCard(hushed = !isLocal)
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        recordUndoAction(s = s, actionLabel = "Play ${card.displayName}", restoreUiMode = UiMode.IDLE)
        val updatedDev = p.dev.toMutableList().apply { removeAt(indexInDev) }
        _state.update { st ->
            val h = st.players[pid]
            val newPlayers = st.players.toMutableList().apply {
                set(
                    pid,
                    h.copy(
                        dev = updatedDev,
                        knights = if (card == DevCardType.KNIGHT) h.knights + 1 else h.knights
                    )
                )
            }
            st.copy(players = newPlayers, devPlayedThisTurn = true, activeModal = null)
        }
        updatePlayerMatchStat(pid) { prev -> prev.copy(devCardsPlayed = prev.devCardsPlayed + 1) }

        when (card) {
            DevCardType.KNIGHT -> {
                updateAwardsAndCheckState()
                enterRobberMoveOrSkip(
                    moverId = pid,
                    allowPirate = _state.value.board.expansionMode.hasSeafarers,
                    moveLogPrompt = "$who played a Knight! Move the Robber.",
                    moveLogGlyph = AncientGlyph.SWORD
                )
                checkVictory()
            }
            DevCardType.ROAD_BUILDING -> {
                val cur = _state.value
                val validEdges = CatanRulesEngine.getValidRoadEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.damagedRoads)
                val validShips = if (cur.board.expansionMode.hasSeafarers) {
                    ExpansionRulesEngine.getValidShipEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.pirateHex)
                } else emptyList()
                val canBuildRoad = validEdges.isNotEmpty() && cur.players[pid].roadsLeft > 0
                val canBuildShip = validShips.isNotEmpty() && cur.players[pid].shipsLeft > 0
                val piecesAvail = cur.players[pid].roadsLeft + if (cur.board.expansionMode.hasSeafarers) cur.players[pid].shipsLeft else 0
                val roadsAvail = if (!canBuildRoad && !canBuildShip) 0 else minOf(2, piecesAvail)
                _state.update {
                    it.copy(
                        freeRoadsLeft = roadsAvail,
                        setupRouteIsShip = !canBuildRoad && canBuildShip,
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
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_YOP", mapOf("res" to res.name))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val modal = s.activeModal as? ActiveModal.YearOfPlenty ?: return
        val newPicks = modal.picks + res
        val isLocal = isLocalHudPlayer(pid, s)

        _state.update { st ->
            val h = st.players[pid]
            val newRes = h.res.toMutableMap().apply { put(res, (get(res) ?: 0) + 1) }
            val newPlayers = st.players.toMutableList().apply { set(pid, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                activeModal = if (newPicks.size >= 2) null else ActiveModal.YearOfPlenty(newPicks)
            )
        }
        if (isLocal) spawnCardDelta(res, 1)
        if (newPicks.size >= 2) {
            SoundSynthesizer.sfxCollect(hushed = !isLocal)
            if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
            addLog("Year of Plenty: ${actorLabel(pid)} gained ${newPicks.joinToString(" & ") { it.displayName }}.", AncientGlyph.WHEAT_PLENTY)
        } else if (isLocal) {
            SoundSynthesizer.sfxStoneButtonClick()
            emitHaptic(TactilePulse.STONE_TAP)
        }
    }

    fun pickMonopolyResource(res: ResourceType) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_MONOPOLY", mapOf("res" to res.name))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val isLocal = isLocalHudPlayer(pid, s)
        var taken = 0
        _state.update { st ->
            val newPlayers = st.players.map { p ->
                if (p.id != pid) {
                    val amt = p.res[res] ?: 0
                    taken += amt
                    p.copy(res = p.res + (res to 0))
                } else {
                    p
                }
            }.toMutableList()
            val h = newPlayers[pid]
            newPlayers[pid] = h.copy(res = h.res + (res to ((h.res[res] ?: 0) + taken)))
            st.copy(players = newPlayers, activeModal = null)
        }
        SoundSynthesizer.sfxCollect(hushed = !isLocal)
        if (isLocal) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            if (taken > 0) spawnCardDelta(res, taken, "+$taken MONO")
        }
        addLog("${actorLabel(pid)} played Monopoly on ${res.displayName}: collected $taken cards!", AncientGlyph.CROWN)
    }

    // =========================================================================
    // CITIES & KNIGHTS: KNIGHT ACTIONS, CITY IMPROVEMENTS & PROGRESS CARDS
    // =========================================================================

    fun highlightKnightOnMap(vertexId: Int?, closeModal: Boolean = false) {
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        _state.update { st ->
            st.copy(
                highlightedKnightVertex = vertexId,
                activeModal = if (closeModal) null else st.activeModal
            )
        }
    }

    fun clearKnightHighlight() {
        if (_state.value.highlightedKnightVertex == null) return
        _state.update { it.copy(highlightedKnightVertex = null) }
    }

    fun startRecruitKnightFromModal() {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || !s.isLocalPlayersTurn || !s.hasRolled) return
            SoundSynthesizer.sfxBronzeLatch()
            emitHaptic(TactilePulse.STONE_TAP)
            _state.update { it.copy(activeModal = null, highlightedKnightVertex = null) }
            if (s.uiMode != UiMode.PLACE_KNIGHT) {
                sendRemoteClientAction("TOGGLE_BUILD_MODE", mapOf("mode" to UiMode.PLACE_KNIGHT.name))
            }
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || !s.hasRolled) return
        val pid = s.currentPlayer
        val p = s.players.getOrNull(pid) ?: return
        val canRecruit = ExpansionRulesEngine.canRecruitBasicKnight(pid, s.knights) &&
            CatanRulesEngine.canAfford(p, BUILD_COST_KNIGHT) &&
            ExpansionRulesEngine.getValidKnightPlacementVertices(pid, s.board, s.buildings, s.roads, s.ships, s.knights).isNotEmpty()
        if (!canRecruit) return
        if (isLocalHudPlayer(pid, s)) {
            SoundSynthesizer.sfxBronzeLatch()
            emitHaptic(TactilePulse.STONE_TAP)
        }
        _state.update {
            it.copy(
                activeModal = null,
                highlightedKnightVertex = null,
                selectedMoveShipEdge = null,
                selectedKnightVertex = null,
                uiMode = UiMode.PLACE_KNIGHT
            )
        }
    }

    fun activateKnight(vertexId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("ACTIVATE_KNIGHT", mapOf("vid" to vertexId))
            _state.update { st ->
                st.copy(
                    highlightedKnightVertex = vertexId,
                    activeModal = if (st.activeModal is ActiveModal.KnightActions) st.activeModal else null
                )
            }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val knight = s.knights[vertexId] ?: return
        if (knight.owner != pid || knight.isActive) return
        if (!CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_ACTIVATE_KNIGHT)) return
        recordUndoAction(s = s, actionLabel = "Activate Knight", restoreUiMode = UiMode.IDLE)
        val isLocal = isLocalHudPlayer(pid, s)
        _state.update { st ->
            val h = st.players[pid]
            val newRes = CatanRulesEngine.spendResources(h.res, BUILD_COST_ACTIVATE_KNIGHT)
            val newPlayers = st.players.toMutableList().apply { set(pid, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                knights = st.knights + (vertexId to knight.copy(isActive = true, activatedTurn = st.turnNumber)),
                highlightedKnightVertex = if (st.activeModal is ActiveModal.KnightActions) vertexId else null,
                activeModal = if (st.activeModal is ActiveModal.KnightActions) st.activeModal else null
            )
        }
        if (isLocal) {
            spawnCardDelta(ResourceType.GRAIN, -1)
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
        }
        spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_FLIP, vertexId = vertexId, ownerId = pid, durationMs = 280)
        SoundSynthesizer.sfxKnightFlip()
        addLog("${actorLabel(pid)} activated a ${knight.tierName} Knight (Strength ${knight.strength})!", AncientGlyph.SHIELD)
    }

    fun promoteKnight(vertexId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PROMOTE_KNIGHT", mapOf("vid" to vertexId))
            _state.update { st ->
                st.copy(
                    highlightedKnightVertex = vertexId,
                    activeModal = if (st.activeModal is ActiveModal.KnightActions) st.activeModal else null
                )
            }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val knight = s.knights[vertexId] ?: return
        val freeSmith = s.smithUpgradesLeft > 0
        if (!ExpansionRulesEngine.canPromoteKnight(vertexId, pid, s.players[pid], s.knights, s.turnNumber)) return
        if (!freeSmith && !CatanRulesEngine.canAfford(s.players[pid], BUILD_COST_KNIGHT)) return
        recordUndoAction(s = s, actionLabel = "Promote Knight", restoreUiMode = UiMode.IDLE)
        val isLocal = isLocalHudPlayer(pid, s)
        val promoted = knight.copy(
            strength = knight.strength + 1,
            promotedTurn = s.turnNumber
        )
        _state.update { st ->
            val h = st.players[pid]
            val newRes = if (freeSmith) h.res else CatanRulesEngine.spendResources(h.res, BUILD_COST_KNIGHT)
            val newPlayers = st.players.toMutableList().apply { set(pid, h.copy(res = newRes)) }
            st.copy(
                players = newPlayers,
                knights = st.knights + (vertexId to promoted),
                smithUpgradesLeft = if (freeSmith) (st.smithUpgradesLeft - 1).coerceAtLeast(0) else st.smithUpgradesLeft,
                highlightedKnightVertex = if (st.activeModal is ActiveModal.KnightActions) vertexId else null,
                activeModal = if (st.activeModal is ActiveModal.KnightActions) st.activeModal else null
            )
        }
        if (!freeSmith && isLocal) BUILD_COST_KNIGHT.forEach { (r, n) -> spawnCardDelta(r, -n) }
        spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = vertexId, ownerId = pid, durationMs = 290)
        SoundSynthesizer.sfxKnightAction()
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("${actorLabel(pid)} promoted a Knight to ${promoted.tierName} (Strength ${promoted.strength})!", AncientGlyph.HELMET)
    }

    fun startMoveKnight(vertexId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("START_MOVE_KNIGHT", mapOf("vid" to vertexId))
            _state.update { it.copy(activeModal = null, highlightedKnightVertex = null) }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val knight = s.knights[vertexId] ?: return
        if (knight.owner != pid || !knight.canPerformAction(s.turnNumber)) return
        val dests = ExpansionRulesEngine.getValidKnightMoveVertices(
            fromVid = vertexId,
            pid = pid,
            strength = knight.strength,
            board = s.board,
            buildings = s.buildings,
            roads = s.roads,
            knights = s.knights,
            ships = s.ships
        )
        if (dests.isEmpty()) return
        SoundSynthesizer.sfxBronzeLatch()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.STONE_TAP)
        _state.update {
            it.copy(
                activeModal = null,
                highlightedKnightVertex = null,
                selectedKnightVertex = vertexId,
                uiMode = UiMode.MOVE_KNIGHT_DEST
            )
        }
    }

    fun chaseRobberWithKnight(vertexId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("CHASE_ROBBER_KNIGHT", mapOf("vid" to vertexId))
            _state.update { it.copy(activeModal = null, highlightedKnightVertex = null) }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        if (s.isRobberLockedOut) return
        val pid = s.currentPlayer
        val knight = s.knights[vertexId] ?: return
        if (knight.owner != pid) return
        if (!ExpansionRulesEngine.canKnightChaseRobber(
                knightVid = vertexId,
                robberHex = s.robberHex,
                board = s.board,
                knights = s.knights,
                turnNumber = s.turnNumber,
                robberUnlocked = !s.isRobberLockedOut
            )
        ) return
        recordUndoAction(s = s, actionLabel = "Chase Robber", restoreUiMode = UiMode.IDLE)
        _state.update { st ->
            st.copy(
                knights = st.knights + (vertexId to knight.copy(isActive = false, actedTurn = st.turnNumber)),
                activeModal = null,
                highlightedKnightVertex = null
            )
        }
        SoundSynthesizer.sfxKnightAction()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        enterRobberMoveOrSkip(
            moverId = pid,
            allowPirate = _state.value.board.expansionMode.hasSeafarers,
            moveLogPrompt = "${actorLabel(pid)}'s ${knight.tierName} Knight chased away the Robber! Tap a hex to relocate it.",
            moveLogGlyph = AncientGlyph.SWORD
        )
    }

    fun upgradeCityImprovement(track: CityImprovementTrack) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn || !s.hasRolled) return
            sendRemoteClientAction("UPGRADE_IMPROVEMENT", mapOf("track" to track.name))
            return
        }
        if (!canActOnCurrentTurn(s) || !s.hasRolled || !s.board.expansionMode.hasCitiesAndKnights) return
        val pid = s.currentPlayer
        val p = s.players[pid]
        if (!ExpansionRulesEngine.canUpgradeCityImprovement(pid, track, p, s.buildings, s.craneDiscountActive, s.metropolises)) return
        val curLv = p.cityImprovements[track] ?: 0
        val newLv = curLv + 1
        val cost = ExpansionRulesEngine.getImprovementCost(curLv, s.craneDiscountActive)
        recordUndoAction(s = s, actionLabel = "Upgrade ${track.displayName}", restoreUiMode = UiMode.IDLE)

        val prevHolder = s.metropolises[track]?.ownerId
        var newMetro: MetropolisClaim? = null

        _state.update { st ->
            val h = st.players[pid]
            val newComm = h.commodities + (track.commodity to ((h.commodities[track.commodity] ?: 0) - cost).coerceAtLeast(0))
            val newImp = h.cityImprovements + (track to newLv)
            val newPlayers = st.players.toMutableList().apply {
                set(pid, h.copy(commodities = newComm, cityImprovements = newImp))
            }
            val claimed = ExpansionRulesEngine.evaluateMetropolisClaim(
                track = track,
                pid = pid,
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
        if (isLocalHudPlayer(pid, s)) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            spawnCommodityDelta(track.commodity, -cost)
        }
        val who = actorLabel(pid, s)
        addLog("$who upgraded ${track.displayName} City Improvement to Level $newLv!", track.glyph)
        if (newLv == 3) {
            addLog("Unlocked ${track.lv3PowerName}: ${track.lv3PowerDesc}", track.glyph)
        }
        if (newMetro != null) {
            if (prevHolder != null && prevHolder != pid) {
                val prevName = s.players.getOrNull(prevHolder)?.name ?: "rival"
                addLog("$who stole the ${track.displayName} Metropolis from $prevName (+2 VP)!", AncientGlyph.METROPOLIS)
            } else {
                addLog("$who founded the ${track.displayName} Metropolis (+2 VP)!", AncientGlyph.METROPOLIS)
            }
            triggerAwardClaimAnimation(
                awardType = AwardType.METROPOLIS,
                winnerId = pid,
                previousOwnerId = prevHolder,
                metricValue = newLv
            )
        }
        checkVictory()
    }

    fun playProgressCard(indexInHand: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("PLAY_PROGRESS", mapOf("idx" to indexInHand))
            _state.update { it.copy(activeModal = null) }
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val h = s.players[pid]
        if (indexInHand !in h.progressCards.indices) return
        val card = h.progressCards[indexInHand]
        if (card.isVictoryPoint) return
        if (card == ProgressCardType.ALCHEMIST && (s.hasRolled || s.alchemistOverride != null)) return
        if (card != ProgressCardType.ALCHEMIST && !s.hasRolled) return

        // Validate cards requiring interactive targets before consuming
        if (card == ProgressCardType.BISHOP && s.isRobberLockedOut) return
        if (card == ProgressCardType.MERCHANT && ExpansionRulesEngine.getValidMerchantHexes(pid, s.board, s.buildings).isEmpty()) return
        if (card == ProgressCardType.ENGINEER && ExpansionRulesEngine.getValidCityWallVertices(pid, s.buildings, s.cityWalls).isEmpty()) return
        if (card == ProgressCardType.DIPLOMAT && ExpansionRulesEngine.getRemovableDiplomatRoads(s.board, s.buildings, s.roads).isEmpty()) return
        if (card == ProgressCardType.INTRIGUE && ExpansionRulesEngine.getIntrigueTargetKnights(pid, s.board, s.roads, s.knights).isEmpty()) return
        if (card == ProgressCardType.DESERTER && ExpansionRulesEngine.getDeserterTargetKnights(pid, s.knights).isEmpty()) return

        val spyTargets = s.players.filter { it.id != pid && it.progressCards.any { c -> !c.isVictoryPoint } }.map { it.id }
        if (card == ProgressCardType.SPY && spyTargets.isEmpty()) return

        val myVp = ExpansionRulesEngine.calcTotalVP(pid, false, s.players, s.buildings, s.longestRoadOwner, s.largestArmyOwner, s.metropolises, s.merchant, s.harbormasterOwner)
        val masterTargets = s.players.filter { p ->
            p.id != pid && p.totalCards > 0 &&
                ExpansionRulesEngine.calcTotalVP(p.id, false, s.players, s.buildings, s.longestRoadOwner, s.largestArmyOwner, s.metropolises, s.merchant, s.harbormasterOwner) > myVp
        }.map { it.id }
        if (card == ProgressCardType.MASTER_MERCHANT && masterTargets.isEmpty()) return

        val harborTargets = s.players.filter { it.id != pid && it.totalCommodities > 0 }.map { it.id }
        if (card == ProgressCardType.COMMERCIAL_HARBOR && (harborTargets.isEmpty() || h.totalResources == 0)) return

        // Consume card from hand
        recordUndoAction(s = s, actionLabel = "Play ${card.displayName}", restoreUiMode = UiMode.IDLE)
        val isLocal = isLocalHudPlayer(pid, s)
        val who = actorLabel(pid, s)
        SoundSynthesizer.sfxDevCard(hushed = !isLocal)
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        val remainingCards = h.progressCards.toMutableList().apply { removeAt(indexInHand) }
        _state.update { st ->
            val newPlayers = st.players.toMutableList().apply { set(pid, st.players[pid].copy(progressCards = remainingCards)) }
            val nextDecks = if (card.isVictoryPoint) {
                st.progressDecks
            } else {
                ExpansionRulesEngine.returnProgressCardToDeckBottom(st.progressDecks, card)
            }
            st.copy(players = newPlayers, progressDecks = nextDecks, activeModal = null)
        }

        when (card) {
            ProgressCardType.ALCHEMIST -> {
                _state.update { it.copy(activeModal = ActiveModal.AlchemistDice) }
            }
            ProgressCardType.CRANE -> {
                _state.update { it.copy(craneDiscountActive = true) }
                addLog("Crane active: $who's next City Improvement this turn costs 1 fewer commodity.", AncientGlyph.SCIENCE_GEAR)
            }
            ProgressCardType.MEDICINE -> {
                _state.update { it.copy(medicineDiscountActive = true) }
                addLog("Medicine active: $who's next City upgrade this turn costs 2 Ore + 1 Grain.", AncientGlyph.CITY)
            }
            ProgressCardType.ENGINEER -> {
                _state.update { it.copy(engineerFreeWallActive = true, uiMode = UiMode.BUILD_CITY_WALL) }
                addLog("Engineer: tap any unwalled City to build a free City Wall!", AncientGlyph.CITY_WALL)
            }
            ProgressCardType.IRRIGATION -> {
                val fieldsCount = s.board.hexes.count { hex ->
                    hex.terrain == TerrainType.FIELDS && hex.vertices.any { vid -> s.buildings[vid]?.owner == pid }
                }
                val gain = fieldsCount * 2
                if (gain > 0) {
                    _state.update { st ->
                        val p0 = st.players[pid]
                        val newPlayers = st.players.toMutableList().apply {
                            set(pid, p0.copy(res = p0.res + (ResourceType.GRAIN to ((p0.res[ResourceType.GRAIN] ?: 0) + gain))))
                        }
                        st.copy(players = newPlayers)
                    }
                    if (isLocal) spawnCardDelta(ResourceType.GRAIN, gain, "+$gain GRAIN")
                }
                addLog("Irrigation harvested +$gain Grain for $who!", AncientGlyph.WHEAT_PLENTY)
            }
            ProgressCardType.MINING -> {
                val mtCount = s.board.hexes.count { hex ->
                    hex.terrain == TerrainType.MOUNTAINS && hex.vertices.any { vid -> s.buildings[vid]?.owner == pid }
                }
                val gain = mtCount * 2
                if (gain > 0) {
                    _state.update { st ->
                        val p0 = st.players[pid]
                        val newPlayers = st.players.toMutableList().apply {
                            set(pid, p0.copy(res = p0.res + (ResourceType.ORE to ((p0.res[ResourceType.ORE] ?: 0) + gain))))
                        }
                        st.copy(players = newPlayers)
                    }
                    if (isLocal) spawnCardDelta(ResourceType.ORE, gain, "+$gain ORE")
                }
                addLog("Mining extracted +$gain Ore for $who!", AncientGlyph.ISLAND)
            }
            ProgressCardType.ROAD_BUILDING -> {
                val cur = _state.value
                val validEdges = CatanRulesEngine.getValidRoadEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.damagedRoads)
                val validShips = if (cur.board.expansionMode.hasSeafarers) {
                    ExpansionRulesEngine.getValidShipEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.pirateHex)
                } else emptyList()
                val canBuildRoad = validEdges.isNotEmpty() && cur.players[pid].roadsLeft > 0
                val canBuildShip = validShips.isNotEmpty() && cur.players[pid].shipsLeft > 0
                _state.update {
                    it.copy(
                        freeRoadsLeft = 2,
                        setupRouteIsShip = !canBuildRoad && canBuildShip,
                        uiMode = UiMode.FREE_ROAD
                    )
                }
                addLog("Road Building: place up to 2 free roads or ships!", AncientGlyph.ROAD)
            }
            ProgressCardType.SMITH -> {
                _state.update { it.copy(smithUpgradesLeft = 2) }
                addLog("Smith active: tap up to 2 Knights to promote them for free!", AncientGlyph.HELMET)
            }
            ProgressCardType.INVENTOR -> {
                _state.update { it.copy(inventorFirstHexId = null, uiMode = UiMode.INVENTOR_PICK_HEX_1) }
                addLog("Inventor: tap two eligible number tokens to swap them!", AncientGlyph.TOKEN_NUMBER)
            }
            ProgressCardType.WARLORD -> {
                _state.update { st ->
                    val activated = st.knights.mapValues { (_, k) ->
                        if (k.owner == pid && !k.isActive) {
                            k.copy(isActive = true, activatedTurn = st.turnNumber)
                        } else k
                    }
                    st.copy(knights = activated)
                }
                SoundSynthesizer.sfxKnightAction()
                addLog("Warlord activated all of $who's Knights for free!", AncientGlyph.SHIELD)
            }
            ProgressCardType.BISHOP -> {
                enterRobberMoveOrSkip(
                    moverId = pid,
                    allowPirate = false,
                    isBishop = true,
                    moveLogPrompt = "Bishop: move the Robber to steal 1 card from every adjacent rival!",
                    moveLogGlyph = AncientGlyph.ROBBER
                )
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
                        val pVp = ExpansionRulesEngine.calcTotalVP(p.id, false, st.players, st.buildings, st.longestRoadOwner, st.largestArmyOwner, st.metropolises, st.merchant, st.harbormasterOwner)
                        if (p.id != pid && pVp >= myVp && p.totalCards >= 2) {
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
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("CONFIRM_ALCHEMIST", mapOf("d1" to d1, "d2" to d2))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val c1 = d1.coerceIn(1, 6)
        val c2 = d2.coerceIn(1, 6)
        SoundSynthesizer.sfxBronzeLatch()
        if (isLocalHudPlayer(s.currentPlayer, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        _state.update { it.copy(alchemistOverride = c1 to c2, activeModal = null) }
        addLog("Alchemist set next roll to $c1 + $c2 = ${c1 + c2}!", AncientGlyph.DICE)
    }

    fun pickTradeMonopolyCommodity(comm: CommodityType) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_TRADE_MONO", mapOf("comm" to comm.name))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        var taken = 0
        _state.update { st ->
            val updated = st.players.map { p ->
                if (p.id != pid && (p.commodities[comm] ?: 0) > 0) {
                    taken += 1
                    p.copy(commodities = p.commodities + (comm to ((p.commodities[comm] ?: 1) - 1)))
                } else p
            }.toMutableList()
            val h = updated[pid]
            updated[pid] = h.copy(commodities = h.commodities + (comm to ((h.commodities[comm] ?: 0) + taken)))
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Trade Monopoly on ${comm.displayName}: ${actorLabel(pid)} collected $taken!", comm.glyph)
    }

    fun pickResourceMonopolyResource(res: ResourceType) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_RES_MONO", mapOf("res" to res.name))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val isLocal = isLocalHudPlayer(pid, s)
        var taken = 0
        _state.update { st ->
            val updated = st.players.map { p ->
                if (p.id != pid) {
                    val give = minOf(2, p.res[res] ?: 0)
                    taken += give
                    p.copy(res = p.res + (res to ((p.res[res] ?: 0) - give)))
                } else p
            }.toMutableList()
            val h = updated[pid]
            updated[pid] = h.copy(res = h.res + (res to ((h.res[res] ?: 0) + taken)))
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect(hushed = !isLocal)
        if (isLocal) {
            emitHaptic(TactilePulse.BRONZE_CONFIRM)
            if (taken > 0) spawnCardDelta(res, taken, "+$taken MONO")
        }
        addLog("Resource Monopoly on ${res.displayName}: ${actorLabel(pid)} collected $taken!", AncientGlyph.WHEAT_PLENTY)
    }

    fun pickSpyTarget(victimId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_SPY", mapOf("victimId" to victimId))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val victim = s.players.getOrNull(victimId) ?: return
        val stealable = victim.progressCards.filter { !it.isVictoryPoint }
        if (stealable.isEmpty()) {
            _state.update { it.copy(activeModal = null) }
            return
        }
        val stolen = stealable.random()
        _state.update { st ->
            val v = st.players[victimId]
            val h = st.players[pid]
            val vCards = v.progressCards.toMutableList().apply { remove(stolen) }
            val updated = st.players.toMutableList().apply {
                set(victimId, v.copy(progressCards = vCards))
                set(pid, h.copy(progressCards = h.progressCards + stolen))
            }
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxDevCard()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Spy stole a Progress Card from ${victim.name}!", AncientGlyph.SCROLL)
    }

    fun pickMasterMerchantTarget(victimId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction("PICK_MASTER_MERCHANT", mapOf("victimId" to victimId))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val victim = s.players.getOrNull(victimId) ?: return
        var stolenCount = 0
        _state.update { st ->
            val v = st.players[victimId]
            val h = st.players[pid]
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
                set(pid, h.copy(res = hRes, commodities = hComm))
            }
            st.copy(players = updated, activeModal = null)
        }
        SoundSynthesizer.sfxCollect()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Master Merchant claimed $stolenCount cards from ${victim.name}!", AncientGlyph.BALANCE_SCALES)
    }

    fun confirmCommercialHarbor(victimId: Int, giveRes: ResourceType, takeComm: CommodityType) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            sendRemoteClientAction(
                "CONFIRM_HARBOR",
                mapOf("victimId" to victimId, "giveRes" to giveRes.name, "takeComm" to takeComm.name)
            )
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val h = s.players[pid]
        val v = s.players.getOrNull(victimId) ?: return
        if ((h.res[giveRes] ?: 0) < 1 || (v.commodities[takeComm] ?: 0) < 1) return
        _state.update { st ->
            val p0 = st.players[pid]
            val pv = st.players[victimId]
            val updated = st.players.toMutableList().apply {
                set(
                    pid,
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
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        addLog("Commercial Harbor: ${actorLabel(pid)} gave 1 ${giveRes.displayName} to ${v.name} for 1 ${takeComm.displayName}!", AncientGlyph.HARBOR_PORT)
    }

    // =========================================================================
    // FISHERMEN OF CATAN — FISH MARKET, OLD BOOT & EVENT OVERLAY ACTIONS
    // =========================================================================
    fun dismissEventCardOverlay() {
        _state.update { it.copy(activeEventOverlay = null) }
    }

    fun spendFishAction(action: FishActionType, selectedTokenIndices: Set<Int>) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || !s.hasRolled || !s.isLocalPlayersTurn) return
            sendRemoteClientAction(
                "SPEND_FISH",
                mapOf("action" to action.name, "indices" to selectedTokenIndices.toList())
            )
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || !s.hasRolled) return
        if (!s.tradersConfig.enableFishermen) return
        val pid = s.currentPlayer
        val p = s.players.getOrNull(pid) ?: return
        val isCk = s.board.expansionMode.hasCitiesAndKnights
        val isSeafarers = s.board.expansionMode.hasSeafarers
        val who = actorLabel(pid, s)
        val isLocal = isLocalHudPlayer(pid, s)

        // Pre-validate action eligibility before burning discrete fish tokens
        val eligibleStealVictims = if (action == FishActionType.STEAL_CARD) {
            s.players.filter { it.id != pid && it.totalCards > 0 }.map { it.id }
        } else emptyList()
        val canFreeRoad = if (action == FishActionType.FREE_ROAD_OR_SHIP) {
            p.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(
                pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.damagedRoads
            ).isNotEmpty()
        } else false
        val canFreeShip = if (action == FishActionType.FREE_ROAD_OR_SHIP) {
            isSeafarers && p.shipsLeft > 0 && ExpansionRulesEngine.getValidShipEdges(
                pid, null, s.board, s.buildings, s.roads, s.ships, s.knights, s.pirateHex
            ).isNotEmpty()
        } else false
        val availableProgressDecks = if (action == FishActionType.FREE_DEV_OR_PROGRESS && isCk) {
            ProgressCardDeck.entries.filter { !s.progressDecks[it].isNullOrEmpty() }
        } else emptyList()

        val actionValid = when (action) {
            FishActionType.REMOVE_ROBBER -> s.robberHex >= 0
            FishActionType.STEAL_CARD -> eligibleStealVictims.isNotEmpty()
            FishActionType.TAKE_BANK_RESOURCE -> true
            FishActionType.FREE_ROAD_OR_SHIP -> canFreeRoad || canFreeShip
            FishActionType.FREE_DEV_OR_PROGRESS -> if (isCk) availableProgressDecks.isNotEmpty() else s.devDeck.isNotEmpty()
        }
        if (!actionValid) {
            SoundSynthesizer.sfxTradeRejected()
            if (isLocal) emitHaptic(TactilePulse.REJECT)
            return
        }

        val spend = TradersRulesEngine.spendDiscreteFishTokens(
            hand = p.fishTokens,
            selectedIndices = selectedTokenIndices,
            requiredCost = action.cost,
            fishPool = s.fishPool
        ) ?: run {
            SoundSynthesizer.sfxTradeRejected()
            if (isLocal) emitHaptic(TactilePulse.REJECT)
            return
        }

        clearUndoHistory()
        SoundSynthesizer.sfxBronzeLatch()
        if (isLocal) emitHaptic(TactilePulse.BRONZE_CONFIRM)

        _state.update { st ->
            val updatedPlayers = st.players.toMutableList().apply {
                set(pid, st.players[pid].copy(fishTokens = spend.remainingHand))
            }
            st.copy(
                players = updatedPlayers,
                fishPool = spend.updatedPool,
                activeModal = null
            )
        }
        val overpayNote = if (spend.wastedOverpay > 0) " (${spend.wastedOverpay} excess wasted)" else ""

        when (action) {
            FishActionType.REMOVE_ROBBER -> {
                _state.update { it.copy(robberHex = -1) }
                SoundSynthesizer.sfxRobberSlam()
                addLog("$who spent ${spend.totalSpentValue} fish$overpayNote to remove the Robber from the island!", AncientGlyph.FISH)
            }
            FishActionType.STEAL_CARD -> {
                if (eligibleStealVictims.size == 1) {
                    val onlyVictim = eligibleStealVictims.first()
                    addLog("$who spent ${spend.totalSpentValue} fish$overpayNote to steal a card!", AncientGlyph.FISH)
                    viewModelScope.launch { performSteal(pid, onlyVictim) }
                } else {
                    _state.update { it.copy(activeModal = ActiveModal.FishStealPicker(eligibleStealVictims)) }
                    addLog("$who spent ${spend.totalSpentValue} fish$overpayNote — choose an opponent to steal from.", AncientGlyph.FISH)
                }
            }
            FishActionType.TAKE_BANK_RESOURCE -> {
                _state.update {
                    it.copy(
                        pendingHumanGoldPicks = it.pendingHumanGoldPicks + (pid to 1),
                        activeModal = if (isLocal) ActiveModal.GoldPicker(1, "Fish Market (4 Fish)") else it.activeModal
                    )
                }
                addLog("$who spent ${spend.totalSpentValue} fish$overpayNote to take 1 resource from the bank.", AncientGlyph.FISH)
            }
            FishActionType.FREE_ROAD_OR_SHIP -> {
                if (canFreeRoad && canFreeShip) {
                    _state.update {
                        it.copy(activeModal = ActiveModal.FishFreeRoadOrShipPicker)
                    }
                    addLog("$who spent ${spend.totalSpentValue} fish$overpayNote — choose Road or Ship.", AncientGlyph.FISH)
                } else if (canFreeRoad) {
                    _state.update {
                        it.copy(freeRoadsLeft = 1, setupRouteIsShip = false, uiMode = UiMode.FREE_ROAD)
                    }
                    addLog("$who spent ${spend.totalSpentValue} fish$overpayNote for 1 free Road!", AncientGlyph.ROAD)
                } else {
                    _state.update {
                        it.copy(freeShipsFishLeft = 1, uiMode = UiMode.FREE_SHIP_FISH)
                    }
                    addLog("$who spent ${spend.totalSpentValue} fish$overpayNote for 1 free Ship!", AncientGlyph.SHIP)
                }
            }
            FishActionType.FREE_DEV_OR_PROGRESS -> {
                if (isCk) {
                    if (availableProgressDecks.size == 1) {
                        drawFreeFishProgressCard(pid, availableProgressDecks.first(), spend.totalSpentValue, overpayNote)
                    } else {
                        _state.update { it.copy(activeModal = ActiveModal.FishProgressDeckPicker) }
                        addLog("$who spent ${spend.totalSpentValue} fish$overpayNote — pick a Progress Card deck.", AncientGlyph.SCROLL)
                    }
                } else {
                    var drawn: DevCardType? = null
                    _state.update { st ->
                        if (st.devDeck.isEmpty()) return@update st
                        val card = st.devDeck.last()
                        drawn = card
                        val deckLeft = st.devDeck.dropLast(1)
                        val curP = st.players[pid]
                        val updatedP = if (card == DevCardType.VP) {
                            curP.copy(dev = curP.dev + card)
                        } else {
                            curP.copy(newDev = curP.newDev + card)
                        }
                        val updatedPlayers = st.players.toMutableList().apply { set(pid, updatedP) }
                        st.copy(players = updatedPlayers, devDeck = deckLeft)
                    }
                    drawn?.let { card ->
                        SoundSynthesizer.sfxDevCard(hushed = !isLocal)
                        val name = if (isLocal) card.displayName else "a Development Card"
                        addLog("$who spent ${spend.totalSpentValue} fish$overpayNote and drew $name!", AncientGlyph.SCROLL)
                        checkVictory()
                    }
                }
            }
        }
    }

    fun confirmFishStealTarget(victimId: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("FISH_STEAL", mapOf("victimId" to victimId))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        val victim = s.players.getOrNull(victimId) ?: return
        if (victimId == pid || victim.totalCards <= 0) return
        _state.update { it.copy(activeModal = null) }
        viewModelScope.launch { performSteal(pid, victimId) }
    }

    fun chooseFishFreeRoadOrShip(asShip: Boolean) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("FISH_FREE_CHOICE", mapOf("asShip" to asShip))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        if (asShip) {
            _state.update { it.copy(activeModal = null, freeShipsFishLeft = 1, uiMode = UiMode.FREE_SHIP_FISH) }
            addLog("${actorLabel(s.currentPlayer, s)} chose a free Ship from the Fish Market!", AncientGlyph.SHIP)
        } else {
            _state.update { it.copy(activeModal = null, freeRoadsLeft = 1, setupRouteIsShip = false, uiMode = UiMode.FREE_ROAD) }
            addLog("${actorLabel(s.currentPlayer, s)} chose a free Road from the Fish Market!", AncientGlyph.ROAD)
        }
    }

    fun chooseFishProgressDeck(deck: ProgressCardDeck) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (!s.isLocalPlayersTurn) return
            sendRemoteClientAction("FISH_PROGRESS_DECK", mapOf("deck" to deck.name))
            return
        }
        if (!canActOnCurrentTurn(s)) return
        val pid = s.currentPlayer
        if (s.progressDecks[deck].isNullOrEmpty()) return
        _state.update { it.copy(activeModal = null) }
        drawFreeFishProgressCard(pid, deck, FishActionType.FREE_DEV_OR_PROGRESS.cost, "")
    }

    private fun drawFreeFishProgressCard(pid: Int, deck: ProgressCardDeck, spentVal: Int, overpayNote: String) {
        val isLocal = isLocalHudPlayer(pid)
        var drawnCard: ProgressCardType? = null
        _state.update { st ->
            val decks = st.progressDecks.toMutableMap()
            val list = decks[deck].orEmpty().toMutableList()
            if (list.isEmpty()) return@update st
            val card = list.removeAt(list.lastIndex)
            drawnCard = card
            decks[deck] = list
            val curP = st.players[pid]
            val updatedP = if (card.isVictoryPoint) {
                curP.copy(revealedVpProgressCards = curP.revealedVpProgressCards + card)
            } else {
                curP.copy(progressCards = curP.progressCards + card)
            }
            val updatedPlayers = st.players.toMutableList().apply { set(pid, updatedP) }
            st.copy(players = updatedPlayers, progressDecks = decks)
        }
        drawnCard?.let { card ->
            SoundSynthesizer.sfxDevCard(hushed = !isLocal)
            if (card.isVictoryPoint) {
                spawnHudVpDelta(pid, +1, "+1 VP", card.glyph)
                addLog("${actorLabel(pid)} spent $spentVal fish$overpayNote and drew ${card.displayName} (+1 VP)!", card.glyph)
            } else {
                addLog("${actorLabel(pid)} spent $spentVal fish$overpayNote and drew a ${deck.displayName} Progress Card!", card.glyph)
            }
            checkVictory()
        }
    }

    fun passOldBootToPlayer(targetPid: Int) {
        val s = _state.value
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || !s.hasRolled || !s.isLocalPlayersTurn) return
            sendRemoteClientAction("PASS_OLD_BOOT", mapOf("targetPid" to targetPid))
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || !s.hasRolled) return
        val pid = s.currentPlayer
        if (s.oldBootHolderId != pid) return
        val eligible = TradersRulesEngine.getEligibleOldBootTargets(
            holderId = pid,
            players = s.players,
            buildings = s.buildings,
            longestRoadOwner = s.longestRoadOwner,
            largestArmyOwner = s.largestArmyOwner,
            metropolises = s.metropolises,
            merchant = s.merchant,
            harbormasterOwner = s.harbormasterOwner
        )
        if (targetPid !in eligible) return
        recordUndoAction(s = s, actionLabel = "Pass Old Boot", restoreUiMode = UiMode.IDLE)
        SoundSynthesizer.sfxBronzeLatch()
        if (isLocalHudPlayer(pid, s)) emitHaptic(TactilePulse.BRONZE_CONFIRM)
        _state.update { it.copy(oldBootHolderId = targetPid) }
        val targetName = s.players.getOrNull(targetPid)?.name ?: "Player ${targetPid + 1}"
        addLog("${actorLabel(pid, s)} passed the Old Boot to $targetName!", AncientGlyph.OLD_BOOT)
        checkVictory()
    }

    // =========================================================================
    // TURN FLOW & AI ENGINE
    // =========================================================================
    fun endTurnAction() {
        val s = _state.value
        val blockedModes = setOf(
            UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE, UiMode.PLACE_MERCHANT,
            UiMode.INVENTOR_PICK_HEX_1, UiMode.INVENTOR_PICK_HEX_2,
            UiMode.DIPLOMAT_REMOVE_ROAD, UiMode.INTRIGUE_REMOVE_KNIGHT, UiMode.DESERTER_PICK_KNIGHT,
            UiMode.EARTHQUAKE_DAMAGE_ROAD, UiMode.FREE_SHIP_FISH
        )
        if (s.playMode.isRemoteClient) {
            if (s.busy || s.phase != GamePhase.PLAY || !s.hasRolled || !s.isLocalPlayersTurn || s.uiMode in blockedModes || s.freeRoadsLeft > 0 || s.freeShipsFishLeft > 0) return
            SoundSynthesizer.sfxTurnEnd()
            emitHaptic(TactilePulse.STONE_TAP)
            sendRemoteClientAction("END_TURN")
            return
        }
        if (!canActOnCurrentTurn(s) || s.phase != GamePhase.PLAY || !s.hasRolled || s.uiMode in blockedModes || s.freeRoadsLeft > 0 || s.freeShipsFishLeft > 0) return
        val activeP = s.players.getOrNull(s.currentPlayer)
        if (s.board.expansionMode.hasCitiesAndKnights &&
            activeP != null &&
            activeP.ordinaryProgressCards.size > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS
        ) {
            SoundSynthesizer.sfxTradeRejected()
            if (isLocalHudPlayer(s.currentPlayer, s)) emitHaptic(TactilePulse.REJECT)
            _state.update {
                it.copy(
                    activeModal = ActiveModal.ProgressCardOverflow(
                        newlyDrawnCard = null,
                        isEndTurnCheck = true
                    ),
                    progressCardReveal = null
                )
            }
            addLog(
                "${activeP.name} holds ${activeP.ordinaryProgressCards.size} Progress Cards (max 4) — select 1 to return to its deck bottom before ending turn.",
                AncientGlyph.SCROLL
            )
            return
        }
        SoundSynthesizer.sfxTurnEnd()
        if (isLocalHudPlayer(s.currentPlayer, s)) emitHaptic(TactilePulse.STONE_TAP)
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
                highlightedKnightVertex = null,
                craneDiscountActive = false,
                medicineDiscountActive = false,
                smithUpgradesLeft = 0,
                inventorFirstHexId = null,
                bishopMoveActive = false,
                engineerFreeWallActive = false,
                epidemicActiveThisRoll = false,
                activeEventOverlay = null,
                freeShipsFishLeft = 0,
                activeHumanTradeOffer = null
            )
        }
        addLog("--- ${_state.value.players[nextPlayer].name}'s Turn (T$nextTurnNum) ---")
        if (!s.playMode.isLan) autoSaveNow()
        val nextP = _state.value.players[nextPlayer]
        if (nextP.isHuman) {
            if (isLocalHudPlayer(nextPlayer)) {
                SoundSynthesizer.sfxYourTurnCue()
            }
            triggerPassAndPlayHandoffIfNeeded(
                targetPid = nextPlayer,
                reason = "Turn $nextTurnNum: ${nextP.name}'s Turn",
                subtitle = "Pass the device and tap below to reveal your hand"
            )
        } else {
            runAITurn()
        }
    }

    private fun canAiBankTradeFor(
        ai: PlayerState,
        targetCost: Map<ResourceType, Int>,
        board: GameBoard,
        buildings: Map<Int, Building>,
        merchant: MerchantPiece?
    ): Boolean {
        val simRes = ai.res.toMutableMap()
        for ((needRes, needQty) in targetCost) {
            while ((simRes[needRes] ?: 0) < needQty) {
                val giveCandidate = ResourceType.entries
                    .filter { it != needRes }
                    .mapNotNull { giveRes ->
                        val rate = ExpansionRulesEngine.getEffectiveResourceTradeRate(ai.id, giveRes, board, buildings, merchant)
                        val reserve = targetCost[giveRes] ?: 0
                        val surplus = (simRes[giveRes] ?: 0) - reserve
                        if (surplus >= rate) Triple(giveRes, rate, surplus) else null
                    }
                    .minWithOrNull(compareBy<Triple<ResourceType, Int, Int>> { it.second }.thenByDescending { it.third })
                    ?: return false
                simRes[giveCandidate.first] = (simRes[giveCandidate.first] ?: giveCandidate.second) - giveCandidate.second
                simRes[needRes] = (simRes[needRes] ?: 0) + 1
            }
        }
        return targetCost.all { (r, q) -> (simRes[r] ?: 0) >= q }
    }

    private fun aiBankTradeFor(pid: Int, targetCost: Map<ResourceType, Int>): Boolean {
        val snap = _state.value
        val playersList = snap.players.toMutableList()
        var ai = playersList[pid]
        val board = snap.board
        val buildings = snap.buildings
        val merchant = snap.merchant
        val logs = mutableListOf<String>()

        for ((needRes, needQty) in targetCost) {
            while ((ai.res[needRes] ?: 0) < needQty) {
                val giveCandidate = ResourceType.entries
                    .filter { it != needRes }
                    .mapNotNull { giveRes ->
                        val rate = ExpansionRulesEngine.getEffectiveResourceTradeRate(pid, giveRes, board, buildings, merchant)
                        val reserve = targetCost[giveRes] ?: 0
                        val surplus = (ai.res[giveRes] ?: 0) - reserve
                        if (surplus >= rate) Triple(giveRes, rate, surplus) else null
                    }
                    .minWithOrNull(compareBy<Triple<ResourceType, Int, Int>> { it.second }.thenByDescending { it.third })

                if (giveCandidate != null) {
                    val (giveRes, rate, _) = giveCandidate
                    val mutableRes = ai.res.toMutableMap()
                    mutableRes[giveRes] = (mutableRes[giveRes] ?: rate) - rate
                    mutableRes[needRes] = (mutableRes[needRes] ?: 0) + 1
                    ai = ai.copy(res = mutableRes)
                    playersList[pid] = ai
                    logs.add("${ai.name} traded $rate ${giveRes.displayName} → 1 ${needRes.displayName}.")
                } else {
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
                            roads = s1.roads,
                            isRound2 = isRound2,
                            isCitiesAndKnights = isCK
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

                    val preferShip = ExpansionAiEngine.shouldPreferStartingShip(
                        aiId = pid,
                        settlementVertexId = chosenV,
                        validRoadEdges = validE,
                        validShipEdges = validShips,
                        difficulty = difficulty,
                        board = s2.board,
                        buildings = s2.buildings,
                        ships = s2.ships,
                        players = s2.players
                    )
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
                        addLog("$aiName launched a starting coastal Ship.", AncientGlyph.SHIP)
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
                                largestArmyOwner = sPre.largestArmyOwner,
                                metropolises = sPre.metropolises,
                                merchant = sPre.merchant,
                                harbormasterOwner = sPre.harbormasterOwner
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
                            val localSeat = sAfterKnight.localSeatId
                            val localBefore = sAfterKnight.players.getOrNull(localSeat)
                            val beforeRes = localBefore?.res ?: emptyMap()
                            val beforeComm = localBefore?.commodities ?: emptyMap()
                            var movedPirate = false
                            var chosenTargetHex: Int? = null
                            if (isSeafarers) {
                                val target = ExpansionAiEngine.chooseRobberOrPirateTarget(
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
                                    largestArmyOwner = sAfterKnight.largestArmyOwner,
                                    metropolises = sAfterKnight.metropolises,
                                    merchant = sAfterKnight.merchant,
                                    harbormasterOwner = sAfterKnight.harbormasterOwner
                                )
                                if (target == null) {
                                    addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
                                } else {
                                    val (movePirate, targetHex) = target
                                    movedPirate = movePirate
                                    chosenTargetHex = targetHex
                                    if (movePirate) executePirateArrival(pid, targetHex)
                                    else executeRobberArrival(pid, targetHex)
                                }
                            } else {
                                val targetHex = AiStrategyEngine.chooseRobberHexOrNull(
                                    aiId = pid,
                                    robberHex = sAfterKnight.robberHex,
                                    vpTarget = sAfterKnight.vpTarget,
                                    difficulty = difficulty,
                                    board = sAfterKnight.board,
                                    buildings = sAfterKnight.buildings,
                                    players = sAfterKnight.players,
                                    longestRoadOwner = sAfterKnight.longestRoadOwner,
                                    largestArmyOwner = sAfterKnight.largestArmyOwner,
                                    metropolises = sAfterKnight.metropolises,
                                    merchant = sAfterKnight.merchant,
                                    harbormasterOwner = sAfterKnight.harbormasterOwner
                                )
                                if (targetHex == null) {
                                    addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
                                } else {
                                    chosenTargetHex = targetHex
                                    executeRobberArrival(pid, targetHex)
                                }
                            }
                            val sPostKnight = _state.value
                            val localAfter = sPostKnight.players.getOrNull(localSeat)
                            val lostRes = diffLostResources(beforeRes, localAfter?.res ?: emptyMap())
                            val lostComm = diffLostCommodities(beforeComm, localAfter?.commodities ?: emptyMap())
                            val hexTile = chosenTargetHex?.let { sPostKnight.board.hexes.getOrNull(it) }
                            val touchedLocal = if (chosenTargetHex == null) {
                                false
                            } else if (movedPirate) {
                                hexTile != null && sPostKnight.board.edges.any { e ->
                                    chosenTargetHex in e.hexes && sPostKnight.ships[e.id]?.owner == localSeat
                                }
                            } else {
                                hexTile != null && hexTile.vertices.any { sPostKnight.buildings[it]?.owner == localSeat }
                            }
                            if (lostRes.isNotEmpty() || lostComm.isNotEmpty() || touchedLocal) {
                                val stolenAny = lostRes.isNotEmpty() || lostComm.isNotEmpty()
                                val hexDesc = hexTile?.let { h ->
                                    if (h.number != null) "${h.terrain.displayName} (${h.number})" else h.terrain.displayName
                                } ?: "your tile"
                                val impactSummary = when {
                                    movedPirate && stolenAny -> "Sailed the Pirate onto your shipping lane and stole a card from you!"
                                    movedPirate -> "Sailed the Pirate onto your shipping lane, blocking your ships!"
                                    stolenAny -> "Moved the Robber onto your $hexDesc and stole a card from you!"
                                    else -> "Moved the Robber onto your $hexDesc, blocking its production!"
                                }
                                awaitOpponentCardAlert(
                                    actorId = pid,
                                    cardTitle = DevCardType.KNIGHT.displayName,
                                    cardGlyph = DevCardType.KNIGHT.glyph,
                                    cardDescription = DevCardType.KNIGHT.description,
                                    progressDeck = null,
                                    impactSummary = impactSummary,
                                    lostResources = lostRes,
                                    lostCommodities = lostComm,
                                    boardImpactLabel = if (movedPirate) "Pirate on Your Sea Lane" else "Robber on $hexDesc",
                                    playImpactSound = !stolenAny
                                )
                            }
                            if (checkVictory()) return@launch
                        }
                    }

                    // 1.5 Pre-roll Alchemist (Cities & Knights only)
                    var alchemistDice: Pair<Int, Int>? = null
                    if (isCK) {
                        val sAlch = _state.value
                        val aiAlch = sAlch.players[pid]
                        val alchIdx = aiAlch.progressCards.indexOf(ProgressCardType.ALCHEMIST)
                        if (alchIdx != -1) {
                            val chosenPair = ExpansionAiEngine.chooseAlchemistDice(
                                aiId = pid,
                                difficulty = difficulty,
                                robberHex = sAlch.robberHex,
                                vpTarget = sAlch.vpTarget,
                                board = sAlch.board,
                                buildings = sAlch.buildings,
                                cityWalls = sAlch.cityWalls,
                                players = sAlch.players,
                                longestRoadOwner = sAlch.longestRoadOwner,
                                largestArmyOwner = sAlch.largestArmyOwner,
                                metropolises = sAlch.metropolises,
                                merchant = sAlch.merchant,
                                harbormasterOwner = sAlch.harbormasterOwner
                            )
                            if (chosenPair != null) {
                                alchemistDice = chosenPair
                                _state.update { st ->
                                    val p = st.players[pid]
                                    val hand = p.progressCards.toMutableList().apply { removeAt(alchIdx) }
                                    val updated = st.players.toMutableList().apply { set(pid, p.copy(progressCards = hand)) }
                                    val nextDecks = ExpansionRulesEngine.returnProgressCardToDeckBottom(
                                        st.progressDecks,
                                        ProgressCardType.ALCHEMIST
                                    )
                                    st.copy(players = updated, progressDecks = nextDecks)
                                }
                                SoundSynthesizer.sfxDevCard(hushed = true)
                                addLog(
                                    "$aiName played Alchemist and set the dice to ${chosenPair.first} + ${chosenPair.second}!",
                                    ProgressCardType.ALCHEMIST.glyph
                                )
                                delay(speedDelay(420))
                            }
                        }
                    }

                    // 2. Roll Dice or Draw Event Card (+ Event Die in Cities & Knights)
                    _state.update {
                        it.copy(
                            hasRolled = true,
                            rollHarvestBanner = null,
                            activeEventOverlay = null,
                            harvestGlowResources = emptyMap(),
                            harvestGlowCommodities = emptyMap()
                        )
                    }
                    if (executeTurnRollSequence(rollerPid = pid, alchemistOverride = alchemistDice)) {
                        return@launch
                    }
                }

                delay(speedDelay(650))

                // 2.5 Traders & Barbarians AI Actions (Pass Old Boot, Repair Earthquake Roads, Spend Fish Tokens)
                if (runAiTradersActions(pid, difficulty)) return@launch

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
                            largestArmyOwner = sProg.largestArmyOwner,
                            robberHex = sProg.robberHex,
                            harbormasterOwner = sProg.harbormasterOwner,
                            damagedRoads = sProg.damagedRoads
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
                        val canRb = rbIdx != -1 && (aiDev.roadsLeft > 0 || (isSeafarers && aiDev.shipsLeft > 0))

                        val chosenDevCode = when {
                            yopIdx != -1 -> "PLAY_YOP"
                            monoIdx != -1 -> "PLAY_MONOPOLY"
                            canRb -> "PLAY_ROAD_BUILDING"
                            else -> "HOLD_DEV"
                        }

                        if (chosenDevCode == "PLAY_YOP" && yopIdx != -1) {
                            val (r1, r2) = AiStrategyEngine.chooseYearOfPlentyResources(
                                ai = aiDev,
                                difficulty = difficulty,
                                board = sDev.board,
                                buildings = sDev.buildings,
                                roads = sDev.roads,
                                devDeckNotEmpty = sDev.devDeck.isNotEmpty(),
                                ships = sDev.ships,
                                knights = sDev.knights,
                                damagedRoads = sDev.damagedRoads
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
                        } else if (chosenDevCode == "PLAY_MONOPOLY" && monoIdx != -1) {
                            val chosenMono = AiStrategyEngine.chooseMonopolyResource(
                                aiId = pid,
                                difficulty = difficulty,
                                players = sDev.players,
                                board = sDev.board,
                                buildings = sDev.buildings,
                                roads = sDev.roads,
                                devDeckNotEmpty = sDev.devDeck.isNotEmpty(),
                                damagedRoads = sDev.damagedRoads
                            )
                            if (chosenMono != null) {
                                val newDev = aiDev.dev.toMutableList().apply { removeAt(monoIdx) }
                                var gained = 0
                                val localSeat = sDev.localSeatId
                                val humanLoss = sDev.players.getOrNull(localSeat)?.res?.get(chosenMono) ?: 0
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
                                    spawnCardDelta(chosenMono, -humanLoss, "-$humanLoss MONO", isRobbed = true)
                                }
                                addLog("$aiName played Monopoly on ${chosenMono.displayName} (+$gained)!", AncientGlyph.CROWN)
                                if (humanLoss > 0) {
                                    awaitOpponentCardAlert(
                                        actorId = pid,
                                        cardTitle = DevCardType.MONOPOLY.displayName,
                                        cardGlyph = DevCardType.MONOPOLY.glyph,
                                        cardDescription = DevCardType.MONOPOLY.description,
                                        progressDeck = null,
                                        impactSummary = "Claimed all $humanLoss of your ${chosenMono.displayName}!",
                                        lostResources = mapOf(chosenMono to humanLoss)
                                    )
                                }
                            }
                        } else if (chosenDevCode == "PLAY_ROAD_BUILDING" && canRb) {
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
                                    CatanRulesEngine.getValidRoadEdges(pid, null, stNow.board, stNow.buildings, stNow.roads, stNow.ships, stNow.knights, stNow.damagedRoads)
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

                // 3.5 Open-Table AI Trade Phase (Whole-table in Solo, Pass & Play, and Wi-Fi LAN; AI picks lowest visible-VP willing partner)
                val sTrade = _state.value
                val aiTrader = sTrade.players[pid]
                val tableOffer = if (AiStrategyEngine.shouldAttemptTableOffer(difficulty)) {
                    CatanRulesEngine.computeAiTurnTableOfferClassified(
                        ai = aiTrader,
                        board = sTrade.board,
                        buildings = sTrade.buildings,
                        roads = sTrade.roads,
                        devDeckNotEmpty = !isCK && sTrade.devDeck.isNotEmpty(),
                        ships = sTrade.ships,
                        knights = sTrade.knights,
                        cityWalls = sTrade.cityWalls,
                        barbarianPosition = sTrade.barbarianPosition,
                        metropolises = sTrade.metropolises,
                        damagedRoads = sTrade.damagedRoads
                    )
                } else null
                if (tableOffer != null) {
                    val proposerOffers = tableOffer.offers
                    val proposerRequests = tableOffer.requests
                    val willingOtherAis = CatanRulesEngine.evaluateAllOtherAiTableAcceptors(
                        proposerId = pid,
                        proposerOffers = proposerOffers,
                        proposerRequests = proposerRequests,
                        players = sTrade.players,
                        buildings = sTrade.buildings,
                        longestRoadOwner = sTrade.longestRoadOwner,
                        largestArmyOwner = sTrade.largestArmyOwner,
                        vpTarget = sTrade.vpTarget,
                        difficulty = difficulty,
                        metropolises = sTrade.metropolises,
                        merchant = sTrade.merchant,
                        harbormasterOwner = sTrade.harbormasterOwner
                    )
                    val totalSeats = sTrade.players.size.coerceAtLeast(1)
                    val lowestVpWillingAi = willingOtherAis.minWithOrNull(
                        compareBy<PlayerState> { cand ->
                            ExpansionRulesEngine.calcTotalVP(
                                pid = cand.id,
                                includeSecret = false,
                                players = sTrade.players,
                                buildings = sTrade.buildings,
                                longestRoadOwner = sTrade.longestRoadOwner,
                                largestArmyOwner = sTrade.largestArmyOwner,
                                metropolises = sTrade.metropolises,
                                merchant = sTrade.merchant,
                                harbormasterOwner = sTrade.harbormasterOwner
                            )
                        }.thenBy { cand -> (cand.id - pid + totalSeats) % totalSeats }
                    )

                    val offerSummary = CatanRulesEngine.formatResourceBundle(proposerOffers)
                    val reqSummary = CatanRulesEngine.formatResourceBundle(proposerRequests)

                    if (sTrade.playMode == PlayMode.SOLO) {
                        val shouldPromptHuman = AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                            offer = tableOffer,
                            human = sTrade.players[0],
                            aiTradeOffersMuted = sTrade.aiTradeOffersMuted
                        )
                        if (shouldPromptHuman || lowestVpWillingAi != null) {
                            val broadcast = RivalPersonaAiEngine.generateAiTurnTableTradeBroadcast(
                                broadcastId = animIdCounter++,
                                proposerId = pid,
                                proposerOffers = proposerOffers,
                                proposerRequests = proposerRequests,
                                aiAcceptorId = lowestVpWillingAi?.id,
                                players = sTrade.players,
                                priority = tableOffer.priority,
                                goalLabel = tableOffer.goalLabel
                            )
                            addLog(
                                "${aiTrader.name} offers the table: $offerSummary <-> $reqSummary.",
                                AncientGlyph.PLAYER_TRADE
                            )
                            val humanDecision: HumanTableTradeDecision = if (shouldPromptHuman) {
                                val deferred = CompletableDeferred<HumanTableTradeDecision>()
                                aiTableTradeDeferred = deferred
                                SoundSynthesizer.sfxIncomingTradeKnock()
                                _state.update {
                                    it.copy(
                                        pendingAiTradeOffer = broadcast,
                                        tradeFeedbackMsg = "",
                                        rivalTradeStatus = RivalTradeStatus.Idle
                                    )
                                }
                                deferred.await()
                            } else {
                                HumanTableTradeDecision.PassToTable
                            }

                            if (humanDecision is HumanTableTradeDecision.PassToTable && lowestVpWillingAi != null) {
                                val partnerId = lowestVpWillingAi.id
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
                                    "Table trade sealed: ${lowestVpWillingAi.name} accepted $aiName's offer ($offerSummary <-> $reqSummary)!",
                                    AncientGlyph.PLAYER_TRADE
                                )
                                delay(speedDelay(600))
                            }
                        }
                    } else {
                        // Multiplayer (Pass & Play / Wi-Fi LAN): offer to whole table (all humans + all other AIs);
                        // once all connected humans respond (or LAN 25s safety timer elapses), pick lowest visible-VP willing partner.
                        val connectedHumans = sTrade.players.filter { p ->
                            p.isHuman && p.id != pid &&
                                (sTrade.playMode != PlayMode.LAN_HOST || p.id !in sTrade.lanState.disconnectedSeatIds)
                        }
                        val anyHumanCanAfford = connectedHumans.any { CatanRulesEngine.canAfford(it, proposerRequests) }
                        val shouldPromptMultiHumans = !sTrade.aiTradeOffersMuted &&
                            connectedHumans.isNotEmpty() &&
                            anyHumanCanAfford

                        if (shouldPromptMultiHumans || willingOtherAis.isNotEmpty()) {
                            val broadcast = RivalPersonaAiEngine.generateAiTurnTableTradeBroadcast(
                                broadcastId = animIdCounter++,
                                proposerId = pid,
                                proposerOffers = proposerOffers,
                                proposerRequests = proposerRequests,
                                aiAcceptorId = lowestVpWillingAi?.id,
                                players = sTrade.players,
                                priority = tableOffer.priority,
                                goalLabel = tableOffer.goalLabel
                            )
                            addLog(
                                "${aiTrader.name} offers the whole table: $offerSummary <-> $reqSummary.",
                                AncientGlyph.PLAYER_TRADE
                            )

                            val allTargets = sTrade.players.filter { it.id != pid }.map { it.id }
                            val willingAiIds = willingOtherAis.map { it.id }.toSet()
                            val initialResponses = allTargets.associateWith { tid ->
                                val seat = sTrade.players.getOrNull(tid)
                                when {
                                    seat == null -> HumanTradeDecision.DECLINED
                                    !seat.isHuman -> if (tid in willingAiIds) HumanTradeDecision.WILLING else HumanTradeDecision.DECLINED
                                    !shouldPromptMultiHumans -> HumanTradeDecision.DECLINED
                                    sTrade.playMode == PlayMode.LAN_HOST && tid in sTrade.lanState.disconnectedSeatIds ->
                                        HumanTradeDecision.DECLINED
                                    else -> HumanTradeDecision.PENDING
                                }
                            }

                            val resolvedOffer: HumanTradeOffer = if (shouldPromptMultiHumans) {
                                val lanTimeoutMs = 25_000L
                                val multiOffer = HumanTradeOffer(
                                    id = humanTradeIdCounter++,
                                    proposerId = pid,
                                    give = proposerOffers,
                                    want = proposerRequests,
                                    targetPlayerIds = allTargets,
                                    responses = initialResponses,
                                    isAiInitiated = true,
                                    proclamation = broadcast.proclamation,
                                    moodTag = broadcast.moodTag,
                                    expiresAtMillis = if (sTrade.playMode == PlayMode.LAN_HOST) {
                                        System.currentTimeMillis() + lanTimeoutMs
                                    } else null
                                )
                                val multiDeferred = CompletableDeferred<HumanTradeOffer>()
                                aiMultiTableTradeDeferred = multiDeferred
                                SoundSynthesizer.sfxIncomingTradeKnock()
                                _state.update { st ->
                                    val hostModal = when {
                                        st.playMode == PlayMode.PASS_AND_PLAY -> ActiveModal.TableTradeBoard(multiOffer)
                                        initialResponses[0] == HumanTradeDecision.PENDING -> ActiveModal.HumanTradeResponse(multiOffer, 0)
                                        else -> null
                                    }
                                    st.copy(
                                        activeHumanTradeOffer = multiOffer,
                                        activeModal = hostModal,
                                        tradeFeedbackMsg = "",
                                        rivalTradeStatus = RivalTradeStatus.Idle
                                    )
                                }
                                val awaited = if (sTrade.playMode == PlayMode.LAN_HOST) {
                                    withTimeoutOrNull(lanTimeoutMs) { multiDeferred.await() }
                                        ?: (_state.value.activeHumanTradeOffer ?: multiOffer)
                                } else {
                                    multiDeferred.await()
                                }
                                aiMultiTableTradeDeferred = null
                                _state.update { st ->
                                    st.copy(
                                        activeHumanTradeOffer = null,
                                        activeModal = if (st.activeModal is ActiveModal.TableTradeBoard || st.activeModal is ActiveModal.HumanTradeResponse) null else st.activeModal,
                                        tradeFeedbackMsg = ""
                                    )
                                }
                                awaited
                            } else {
                                HumanTradeOffer(
                                    id = humanTradeIdCounter++,
                                    proposerId = pid,
                                    give = proposerOffers,
                                    want = proposerRequests,
                                    targetPlayerIds = allTargets,
                                    responses = initialResponses,
                                    isAiInitiated = true
                                )
                            }

                            val sResolve = _state.value
                            val willingCandidateIds = resolvedOffer.responses
                                .filterValues { it.isWilling }
                                .keys
                                .filter { cid ->
                                    val cand = sResolve.players.getOrNull(cid)
                                    cand != null && CatanRulesEngine.canAfford(cand, proposerRequests)
                                }
                                .sortedWith(
                                    compareBy<Int> { cid ->
                                        ExpansionRulesEngine.calcTotalVP(
                                            pid = cid,
                                            includeSecret = false,
                                            players = sResolve.players,
                                            buildings = sResolve.buildings,
                                            longestRoadOwner = sResolve.longestRoadOwner,
                                            largestArmyOwner = sResolve.largestArmyOwner,
                                            metropolises = sResolve.metropolises,
                                            merchant = sResolve.merchant,
                                            harbormasterOwner = sResolve.harbormasterOwner
                                        )
                                    }.thenBy { cid -> (cid - pid + totalSeats) % totalSeats }
                                )

                            val chosenPartnerId = willingCandidateIds.firstOrNull()
                            if (chosenPartnerId != null) {
                                val chosenName = sResolve.players.getOrNull(chosenPartnerId)?.name ?: "Player ${chosenPartnerId + 1}"
                                _state.update { st ->
                                    val proposerNow = st.players[pid]
                                    val acceptorNow = st.players[chosenPartnerId]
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
                                            set(chosenPartnerId, acceptorNow.copy(res = aRes))
                                        }
                                        st.copy(players = updatedPlayers)
                                    } else {
                                        st
                                    }
                                }
                                SoundSynthesizer.sfxTradeComplete(hushed = !isLocalHudPlayer(chosenPartnerId))
                                if (isLocalHudPlayer(chosenPartnerId)) {
                                    emitHaptic(TactilePulse.BRONZE_CONFIRM)
                                    proposerOffers.forEach { (r, qty) -> spawnCardDelta(r, qty) }
                                    proposerRequests.forEach { (r, qty) -> spawnCardDelta(r, -qty) }
                                }
                                pulseHudPlayer(pid)
                                pulseHudPlayer(chosenPartnerId)
                                val tieNote = if (willingCandidateIds.size > 1) {
                                    " (lowest VP among ${willingCandidateIds.size} willing)"
                                } else ""
                                addLog(
                                    "Table trade sealed: $aiName chose $chosenName$tieNote — $offerSummary <-> $reqSummary!",
                                    AncientGlyph.PLAYER_TRADE
                                )
                                delay(speedDelay(600))
                            } else if (shouldPromptMultiHumans) {
                                addLog(
                                    "No one accepted $aiName's table offer ($offerSummary <-> $reqSummary).",
                                    AncientGlyph.PLAYER_TRADE
                                )
                            }
                        }
                    }
                }

                // 3.7 Active C&K Knight Tactics (Chase Robber / Move & Displace Enemy Knights)
                if (isCK) {
                    val sKnightChase = _state.value
                    val chaseVid = ExpansionAiEngine.chooseKnightRobberChaseVertex(
                        aiId = pid,
                        robberHex = sKnightChase.robberHex,
                        turnNumber = sKnightChase.turnNumber,
                        difficulty = difficulty,
                        barbarianPosition = sKnightChase.barbarianPosition,
                        board = sKnightChase.board,
                        buildings = sKnightChase.buildings,
                        knights = sKnightChase.knights,
                        metropolises = sKnightChase.metropolises
                    )
                    if (chaseVid != null) {
                        val k = sKnightChase.knights[chaseVid]
                        if (k != null) {
                            _state.update { st ->
                                st.copy(knights = st.knights + (chaseVid to k.copy(isActive = false, actedTurn = st.turnNumber)))
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_FLIP, vertexId = chaseVid, ownerId = pid, durationMs = 280)
                            SoundSynthesizer.sfxKnightAction(hushed = true)
                            addLog("$aiName's ${k.tierName} Knight chased away the Robber!", AncientGlyph.SWORD)
                            val sChaseNow = _state.value
                            if (isSeafarers) {
                                val target = ExpansionAiEngine.chooseRobberOrPirateTarget(
                                    aiId = pid,
                                    robberHex = sChaseNow.robberHex,
                                    pirateHex = sChaseNow.pirateHex,
                                    vpTarget = sChaseNow.vpTarget,
                                    difficulty = difficulty,
                                    board = sChaseNow.board,
                                    buildings = sChaseNow.buildings,
                                    ships = sChaseNow.ships,
                                    players = sChaseNow.players,
                                    longestRoadOwner = sChaseNow.longestRoadOwner,
                                    largestArmyOwner = sChaseNow.largestArmyOwner,
                                    metropolises = sChaseNow.metropolises,
                                    merchant = sChaseNow.merchant,
                                    harbormasterOwner = sChaseNow.harbormasterOwner
                                )
                                if (target == null) {
                                    addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
                                } else {
                                    val (movePirate, targetHex) = target
                                    if (movePirate) executePirateArrival(pid, targetHex)
                                    else executeRobberArrival(pid, targetHex)
                                }
                            } else {
                                val targetHex = AiStrategyEngine.chooseRobberHexOrNull(
                                    aiId = pid,
                                    robberHex = sChaseNow.robberHex,
                                    vpTarget = sChaseNow.vpTarget,
                                    difficulty = difficulty,
                                    board = sChaseNow.board,
                                    buildings = sChaseNow.buildings,
                                    players = sChaseNow.players,
                                    longestRoadOwner = sChaseNow.longestRoadOwner,
                                    largestArmyOwner = sChaseNow.largestArmyOwner,
                                    metropolises = sChaseNow.metropolises,
                                    merchant = sChaseNow.merchant,
                                    harbormasterOwner = sChaseNow.harbormasterOwner
                                )
                                if (targetHex == null) {
                                    addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
                                } else {
                                    executeRobberArrival(pid, targetHex)
                                }
                            }
                            if (checkVictory()) return@launch
                            delay(speedDelay(460))
                        }
                    }

                    val sKnightMove = _state.value
                    val knightMove = ExpansionAiEngine.chooseKnightMoveAction(
                        aiId = pid,
                        robberHex = sKnightMove.robberHex,
                        turnNumber = sKnightMove.turnNumber,
                        difficulty = difficulty,
                        barbarianPosition = sKnightMove.barbarianPosition,
                        board = sKnightMove.board,
                        buildings = sKnightMove.buildings,
                        roads = sKnightMove.roads,
                        knights = sKnightMove.knights,
                        players = sKnightMove.players,
                        longestRoadOwner = sKnightMove.longestRoadOwner,
                        largestArmyOwner = sKnightMove.largestArmyOwner,
                        metropolises = sKnightMove.metropolises,
                        merchant = sKnightMove.merchant,
                        ships = sKnightMove.ships,
                        harbormasterOwner = sKnightMove.harbormasterOwner
                    )
                    if (knightMove != null) {
                        val (fromVid, toVid) = knightMove
                        val mover = sKnightMove.knights[fromVid]
                        val displaced = sKnightMove.knights[toVid]
                        if (mover != null && mover.canPerformAction(sKnightMove.turnNumber)) {
                            var retreatedTo: Int? = null
                            _state.update { st ->
                                val mutableKnights = st.knights.toMutableMap()
                                mutableKnights.remove(fromVid)
                                mutableKnights[toVid] = mover.copy(isActive = false, actedTurn = st.turnNumber)
                                if (displaced != null) {
                                    val retreatSpots = ExpansionRulesEngine.getValidKnightRetreatVertices(
                                        fromVid = toVid,
                                        ownerId = displaced.owner,
                                        board = st.board,
                                        buildings = st.buildings,
                                        roads = st.roads,
                                        ships = st.ships,
                                        knights = mutableKnights
                                    )
                                    val spot = retreatSpots.firstOrNull()
                                    if (spot != null) {
                                        retreatedTo = spot
                                        mutableKnights[spot] = displaced
                                    }
                                }
                                st.copy(knights = mutableKnights)
                            }
                            spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = toVid, ownerId = pid, durationMs = 290)
                            SoundSynthesizer.sfxKnightAction(hushed = true)
                            if (displaced != null) {
                                val oppName = sKnightMove.players[displaced.owner].name
                                val suffix = if (retreatedTo != null) " (forced to retreat)" else " (removed to supply)"
                                addLog(
                                    "$aiName's ${mover.tierName} Knight displaced $oppName's ${displaced.tierName} Knight$suffix!",
                                    AncientGlyph.HELMET
                                )
                            } else {
                                addLog("$aiName marched a ${mover.tierName} Knight along roads.", AncientGlyph.HELMET)
                            }
                            updateAwardsAndCheckState()
                            if (checkVictory()) return@launch
                            delay(speedDelay(460))
                        }
                    }
                }

                // 3.8 Seafarers Free Ship Relocation (1x per turn on Hard/Master)
                if (isSeafarers && !_state.value.shipMovedThisTurn) {
                    val sShipMove = _state.value
                    val shipMove = ExpansionAiEngine.chooseShipRelocation(
                        aiId = pid,
                        turnNumber = sShipMove.turnNumber,
                        difficulty = difficulty,
                        board = sShipMove.board,
                        buildings = sShipMove.buildings,
                        roads = sShipMove.roads,
                        ships = sShipMove.ships,
                        knights = sShipMove.knights,
                        pirateHex = sShipMove.pirateHex,
                        players = sShipMove.players,
                        longestRoadOwner = sShipMove.longestRoadOwner
                    )
                    if (shipMove != null) {
                        val (srcEdge, dstEdge) = shipMove
                        _state.update { st ->
                            val oldShip = st.ships[srcEdge] ?: ShipPiece(pid, st.turnNumber)
                            val updated = (st.ships - srcEdge) + (dstEdge to oldShip)
                            st.copy(ships = updated, shipMovedThisTurn = true)
                        }
                        spawnPieceAnim(
                            kind = BoardPieceAnimKind.SHIP_GLIDE,
                            edgeId = dstEdge,
                            fromEdgeId = srcEdge,
                            ownerId = pid,
                            durationMs = 360
                        )
                        SoundSynthesizer.sfxMoveShip(hushed = true)
                        addLog("$aiName sailed a Ship to a new sea lane.", AncientGlyph.SHIP)
                        revealAdjacentFogHexes(pid, dstEdge)
                        updateAwardsAndCheckState()
                        if (checkVictory()) return@launch
                        delay(speedDelay(480))
                    }
                }

                // 4. Utility-Scored Tactical Build Loop (with Smart Hold on Hard/Master)
                var acted = true
                var safety = 0
                val maxActions = AiStrategyEngine.maxBuildActionsPerTurn(difficulty) + if (isCK) 2 else 0
                while (acted && safety++ < maxActions) {
                    acted = false
                    val stLoop = _state.value
                    val aiLoop = stLoop.players[pid]

                    val snapshot = AiTacticalContext.buildSnapshot(
                        aiId = pid,
                        vpTarget = stLoop.vpTarget,
                        board = stLoop.board,
                        buildings = stLoop.buildings,
                        roads = stLoop.roads,
                        players = stLoop.players,
                        longestRoadOwner = stLoop.longestRoadOwner,
                        largestArmyOwner = stLoop.largestArmyOwner,
                        ships = stLoop.ships,
                        knights = stLoop.knights,
                        cityWalls = stLoop.cityWalls,
                        metropolises = stLoop.metropolises,
                        merchant = stLoop.merchant,
                        robberHex = stLoop.robberHex,
                        barbarianPosition = stLoop.barbarianPosition,
                        devDeckNotEmpty = !isCK && stLoop.devDeck.isNotEmpty(),
                        medicineDiscountActive = stLoop.medicineDiscountActive,
                        harbormasterOwner = stLoop.harbormasterOwner,
                        damagedRoads = stLoop.damagedRoads
                    )

                    val chosenTrack = if (isCK) {
                        ExpansionAiEngine.chooseCityImprovementTrack(
                            ai = aiLoop,
                            difficulty = difficulty,
                            buildings = stLoop.buildings,
                            metropolises = stLoop.metropolises,
                            craneDiscountActive = stLoop.craneDiscountActive
                        )
                    } else null
                    val nextTrackLv = chosenTrack?.let { (aiLoop.cityImprovements[it] ?: 0) + 1 } ?: 0
                    val improvementClaimsMetropolis = chosenTrack != null && (
                        (nextTrackLv == 4 && stLoop.metropolises[chosenTrack] == null) ||
                            (nextTrackLv == 5 && stLoop.metropolises[chosenTrack]?.ownerId != pid)
                        )
                    val improvementUnlocksLv3 = chosenTrack != null && nextTrackLv == 3

                    val needDefense = if (isCK) {
                        ExpansionAiEngine.shouldPrioritizeBarbarianDefense(
                            aiId = pid,
                            difficulty = difficulty,
                            barbarianPosition = stLoop.barbarianPosition,
                            buildings = stLoop.buildings,
                            knights = stLoop.knights,
                            metropolises = stLoop.metropolises
                        )
                    } else false
                    val inactiveOwnNow = if (isCK) {
                        stLoop.knights.entries.firstOrNull { it.value.owner == pid && !it.value.isActive }
                    } else null
                    val promotableOwnNow = if (isCK) {
                        stLoop.knights.entries.firstOrNull {
                            ExpansionRulesEngine.canPromoteKnight(it.key, pid, aiLoop, stLoop.knights, stLoop.turnNumber)
                        }
                    } else null
                    val validKnightVNow = if (isCK) {
                        ExpansionRulesEngine.getValidKnightPlacementVertices(
                            pid, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                        )
                    } else emptyList()

                    val canActivateKnight = isCK && inactiveOwnNow != null &&
                        (needDefense || aiLoop.totalCards >= 5) &&
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_ACTIVATE_KNIGHT)
                    val canRecruitKnight = isCK && needDefense && validKnightVNow.isNotEmpty() &&
                        ExpansionRulesEngine.canRecruitBasicKnight(pid, stLoop.knights) &&
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_KNIGHT)
                    val canPromoteKnight = isCK && needDefense && promotableOwnNow != null &&
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_KNIGHT)
                    val canKnightDefense = canActivateKnight || canRecruitKnight || canPromoteKnight

                    val wallVertsNow = if (isCK) {
                        ExpansionRulesEngine.getValidCityWallVertices(pid, stLoop.buildings, stLoop.cityWalls)
                    } else emptyList()
                    val freeWallNow = isCK && stLoop.engineerFreeWallActive
                    val canCityWall = isCK && wallVertsNow.isNotEmpty() &&
                        (freeWallNow || (aiLoop.totalCards >= 6 && CatanRulesEngine.canAfford(aiLoop, BUILD_COST_CITY_WALL)))

                    val validCitiesNow = if (aiLoop.citiesLeft > 0) {
                        CatanRulesEngine.getValidCityVertices(pid, stLoop.buildings)
                    } else emptyList()
                    val cityCostNow = if (stLoop.medicineDiscountActive) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY
                    val allowMajorBank = AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = true)
                    val allowMinorBank = AiStrategyEngine.allowBankTradeForTarget(difficulty, aiLoop, isMajorBuild = false)

                    val canCity = validCitiesNow.isNotEmpty() && (
                        CatanRulesEngine.canAfford(aiLoop, cityCostNow) ||
                            (allowMajorBank && canAiBankTradeFor(aiLoop, cityCostNow, stLoop.board, stLoop.buildings, stLoop.merchant))
                        )

                    val validSetNow = if (aiLoop.settlementsLeft > 0) {
                        CatanRulesEngine.getValidSettlementVertices(
                            pid, false, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights
                        )
                    } else emptyList()
                    val canSettlement = validSetNow.isNotEmpty() && (
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_SETTLEMENT) ||
                            (allowMajorBank && canAiBankTradeFor(aiLoop, BUILD_COST_SETTLEMENT, stLoop.board, stLoop.buildings, stLoop.merchant))
                        )

                    val validShipsNow = if (isSeafarers && aiLoop.shipsLeft > 0) {
                        ExpansionRulesEngine.getValidShipEdges(
                            pid, null, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights, stLoop.pirateHex
                        )
                    } else emptyList()
                    val canShip = isSeafarers && aiLoop.shipsLeft > 0 && validShipsNow.isNotEmpty() && (
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_SHIP) ||
                            (allowMinorBank && canAiBankTradeFor(aiLoop, BUILD_COST_SHIP, stLoop.board, stLoop.buildings, stLoop.merchant))
                        )
                    val shipOpensNewTarget = isSeafarers && validShipsNow.isNotEmpty() && (
                        aiLoop.foreignIslandVp == 0 || stLoop.board.hexes.any { it.isFog }
                        )

                    val validRoadsNow = if (aiLoop.roadsLeft > 0) {
                        CatanRulesEngine.getValidRoadEdges(
                            pid, null, stLoop.board, stLoop.buildings, stLoop.roads, stLoop.ships, stLoop.knights, stLoop.damagedRoads
                        )
                    } else emptyList()
                    val roadOpensExpansionOrAward = validSetNow.isEmpty() ||
                        (aiLoop.longestRoadLen >= 3 && stLoop.longestRoadOwner != pid)
                    val wantRoad = validRoadsNow.isNotEmpty() && (
                        roadOpensExpansionOrAward ||
                            aiLoop.longestRoadLen >= 3 ||
                            aiLoop.totalCards > snapshot.mySafeHandLimit
                        )
                    val canRoad = aiLoop.roadsLeft > 0 && wantRoad && (
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_ROAD) ||
                            (allowMinorBank && canAiBankTradeFor(aiLoop, BUILD_COST_ROAD, stLoop.board, stLoop.buildings, stLoop.merchant))
                        )

                    val canDevCard = !isCK && stLoop.devDeck.isNotEmpty() && (
                        CatanRulesEngine.canAfford(aiLoop, BUILD_COST_DEV) ||
                            (AiStrategyEngine.shouldBuyDevWithBankTrade(
                                difficulty = difficulty,
                                ai = aiLoop,
                                largestArmyOwner = stLoop.largestArmyOwner
                            ) && canAiBankTradeFor(aiLoop, BUILD_COST_DEV, stLoop.board, stLoop.buildings, stLoop.merchant))
                        )

                    val plannedAction = AiTacticalContext.chooseBestBuildAction(
                        ai = aiLoop,
                        difficulty = difficulty,
                        snapshot = snapshot,
                        canCityImprovement = chosenTrack != null,
                        improvementClaimsMetropolis = improvementClaimsMetropolis,
                        improvementUnlocksLv3 = improvementUnlocksLv3,
                        canKnightDefense = canKnightDefense,
                        knightDefenseUrgent = needDefense,
                        canCityWall = canCityWall,
                        freeCityWall = freeWallNow,
                        canCity = canCity,
                        canSettlement = canSettlement,
                        canShip = canShip,
                        shipOpensNewTarget = shipOpensNewTarget,
                        canRoad = canRoad,
                        roadOpensExpansionOrAward = roadOpensExpansionOrAward,
                        canDevCard = canDevCard,
                        cityCost = cityCostNow,
                        hasValidCitySite = validCitiesNow.isNotEmpty(),
                        hasValidSettlementSite = validSetNow.isNotEmpty(),
                        largestArmyOwner = stLoop.largestArmyOwner
                    )

                    when (plannedAction) {
                        AiPlannedAction.HOLD -> break

                        AiPlannedAction.CITY_IMPROVEMENT -> {
                            val track = chosenTrack ?: break
                            val curLv = aiLoop.cityImprovements[track] ?: 0
                            val newLv = curLv + 1
                            val cost = ExpansionRulesEngine.getImprovementCost(curLv, stLoop.craneDiscountActive)
                            val prevHolder = stLoop.metropolises[track]?.ownerId
                            var newMetro: MetropolisClaim? = null
                            _state.update { st ->
                                val p = st.players[pid]
                                val newComm = p.commodities + (track.commodity to ((p.commodities[track.commodity] ?: 0) - cost).coerceAtLeast(0))
                                val newImp = p.cityImprovements + (track to newLv)
                                val newPlayers = st.players.toMutableList().apply {
                                    set(pid, p.copy(commodities = newComm, cityImprovements = newImp))
                                }
                                val claimed = ExpansionRulesEngine.evaluateMetropolisClaim(
                                    track, pid, newLv, newPlayers, st.buildings, st.metropolises
                                )
                                newMetro = claimed
                                val updatedMetros = if (claimed != null) st.metropolises + (track to claimed) else st.metropolises
                                st.copy(players = newPlayers, metropolises = updatedMetros, craneDiscountActive = false)
                            }
                            SoundSynthesizer.sfxCityImprovement(hushed = true)
                            addLog("$aiName upgraded ${track.displayName} City Improvement to Lv $newLv!", track.glyph)
                            if (newMetro != null) {
                                if (prevHolder != null && prevHolder != pid) {
                                    val prevName = stLoop.players.getOrNull(prevHolder)?.name ?: "rival"
                                    addLog("$aiName stole the ${track.displayName} Metropolis from $prevName (+2 VP)!", AncientGlyph.METROPOLIS)
                                } else {
                                    addLog("$aiName founded the ${track.displayName} Metropolis (+2 VP)!", AncientGlyph.METROPOLIS)
                                }
                                triggerAwardClaimAnimation(AwardType.METROPOLIS, pid, prevHolder, newLv)
                            }
                            acted = true
                        }

                        AiPlannedAction.KNIGHT_DEFENSE -> {
                            if (canActivateKnight) {
                                _state.update { st ->
                                    val p = st.players[pid]
                                    val newPlayers = st.players.toMutableList().apply {
                                        set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_ACTIVATE_KNIGHT)))
                                    }
                                    st.copy(
                                        players = newPlayers,
                                        knights = st.knights + (
                                            inactiveOwnNow.key to inactiveOwnNow.value.copy(
                                                isActive = true,
                                                activatedTurn = st.turnNumber
                                            )
                                            )
                                    )
                                }
                                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_FLIP, vertexId = inactiveOwnNow.key, ownerId = pid, durationMs = 280)
                                SoundSynthesizer.sfxKnightFlip(hushed = true)
                                addLog("$aiName activated a ${inactiveOwnNow.value.tierName} Knight!", AncientGlyph.SHIELD)
                                acted = true
                            } else if (canRecruitKnight && validKnightVNow.isNotEmpty()) {
                                val kv = ExpansionAiEngine.chooseKnightPlacementVertex(
                                    aiId = pid,
                                    validVertices = validKnightVNow,
                                    robberHex = stLoop.robberHex,
                                    board = stLoop.board,
                                    buildings = stLoop.buildings,
                                    roads = stLoop.roads
                                )
                                _state.update { st ->
                                    val p = st.players[pid]
                                    val newPlayers = st.players.toMutableList().apply {
                                        set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_KNIGHT)))
                                    }
                                    st.copy(
                                        players = newPlayers,
                                        knights = st.knights + (kv to KnightPiece(owner = pid, strength = 1, isActive = false, builtTurn = st.turnNumber))
                                    )
                                }
                                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = kv, ownerId = pid, durationMs = 290)
                                SoundSynthesizer.sfxKnightAction(hushed = true)
                                addLog("$aiName recruited a Basic Knight.", AncientGlyph.HELMET)
                                acted = true
                            } else if (canPromoteKnight) {
                                val promoted = promotableOwnNow.value.copy(
                                    strength = promotableOwnNow.value.strength + 1,
                                    promotedTurn = stLoop.turnNumber
                                )
                                _state.update { st ->
                                    val p = st.players[pid]
                                    val newPlayers = st.players.toMutableList().apply {
                                        set(pid, p.copy(res = CatanRulesEngine.spendResources(p.res, BUILD_COST_KNIGHT)))
                                    }
                                    st.copy(players = newPlayers, knights = st.knights + (promotableOwnNow.key to promoted))
                                }
                                spawnPieceAnim(kind = BoardPieceAnimKind.KNIGHT_DROP, vertexId = promotableOwnNow.key, ownerId = pid, durationMs = 290)
                                SoundSynthesizer.sfxKnightAction(hushed = true)
                                addLog("$aiName promoted a Knight to ${promoted.tierName}!", AncientGlyph.HELMET)
                                acted = true
                            }
                        }

                        AiPlannedAction.CITY_WALL -> {
                            val wv = wallVertsNow.firstOrNull()
                            if (wv != null) {
                                _state.update { st ->
                                    val p = st.players[pid]
                                    val newRes = if (freeWallNow) p.res else CatanRulesEngine.spendResources(p.res, BUILD_COST_CITY_WALL)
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

                        AiPlannedAction.CITY -> {
                            if (CatanRulesEngine.canAfford(_state.value.players[pid], cityCostNow) || aiBankTradeFor(pid, cityCostNow)) {
                                val cur = _state.value
                                val bestCityV = AiStrategyEngine.chooseCityVertex(
                                    aiId = pid,
                                    validCities = validCitiesNow,
                                    difficulty = difficulty,
                                    board = cur.board,
                                    buildings = cur.buildings,
                                    isCitiesAndKnights = isCK,
                                    player = cur.players[pid]
                                )
                                placeCityInternal(pid, bestCityV)
                                addLog("$aiName upgraded a Settlement to a City!", AncientGlyph.CITY)
                                acted = true
                            }
                        }

                        AiPlannedAction.SETTLEMENT -> {
                            if (CatanRulesEngine.canAfford(_state.value.players[pid], BUILD_COST_SETTLEMENT) ||
                                aiBankTradeFor(pid, BUILD_COST_SETTLEMENT)
                            ) {
                                val cur = _state.value
                                val bestSetV = AiStrategyEngine.chooseSettlementVertex(
                                    aiId = pid,
                                    validVertices = validSetNow,
                                    isSetup = false,
                                    difficulty = difficulty,
                                    board = cur.board,
                                    buildings = cur.buildings,
                                    roads = cur.roads,
                                    isCitiesAndKnights = isCK
                                )
                                placeSettlementInternal(pid, bestSetV, isFree = false)
                                addLog("$aiName built a Settlement!", AncientGlyph.SETTLEMENT)
                                acted = true
                            }
                        }

                        AiPlannedAction.SHIP -> {
                            if (CatanRulesEngine.canAfford(_state.value.players[pid], BUILD_COST_SHIP) ||
                                aiBankTradeFor(pid, BUILD_COST_SHIP)
                            ) {
                                val cur = _state.value
                                val bestShipE = ExpansionAiEngine.chooseShipEdge(
                                    aiId = pid,
                                    validShipEdges = validShipsNow,
                                    difficulty = difficulty,
                                    board = cur.board,
                                    buildings = cur.buildings,
                                    roads = cur.roads,
                                    ships = cur.ships,
                                    knights = cur.knights,
                                    players = cur.players,
                                    longestRoadOwner = cur.longestRoadOwner
                                )
                                placeShipInternal(pid, bestShipE, isFree = false)
                                addLog("$aiName launched a Ship.", AncientGlyph.SHIP)
                                acted = true
                            }
                        }

                        AiPlannedAction.ROAD -> {
                            if (CatanRulesEngine.canAfford(_state.value.players[pid], BUILD_COST_ROAD) ||
                                aiBankTradeFor(pid, BUILD_COST_ROAD)
                            ) {
                                val cur = _state.value
                                val bestRoadE = AiStrategyEngine.chooseRoadEdge(
                                    aiId = pid,
                                    validEdges = validRoadsNow,
                                    difficulty = difficulty,
                                    board = cur.board,
                                    buildings = cur.buildings,
                                    roads = cur.roads,
                                    players = cur.players,
                                    longestRoadOwner = cur.longestRoadOwner
                                )
                                placeRoadInternal(pid, bestRoadE, isFree = false)
                                addLog("$aiName built a Road.", AncientGlyph.ROAD)
                                acted = true
                            }
                        }

                        AiPlannedAction.DEV_CARD -> {
                            if (CatanRulesEngine.canAfford(_state.value.players[pid], BUILD_COST_DEV) ||
                                aiBankTradeFor(pid, BUILD_COST_DEV)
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
                        }
                    }

                    if (acted) {
                        if (checkVictory()) return@launch
                        delay(speedDelay(620))
                    }
                }

                if (isCK) {
                    enforceAiProgressCardHandLimit(pid)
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
            val nextDecks = if (card.isVictoryPoint) {
                st.progressDecks
            } else {
                ExpansionRulesEngine.returnProgressCardToDeckBottom(st.progressDecks, card)
            }
            st.copy(players = updated, progressDecks = nextDecks)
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
                        if (k.owner == pid && !k.isActive) {
                            k.copy(isActive = true, activatedTurn = st.turnNumber)
                        } else k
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
                val prevMerchantOwner = s.merchant?.ownerId
                val bestHex = ExpansionAiEngine.chooseMerchantHex(pid, s.board, s.buildings, s.players[pid])
                if (bestHex != null) {
                    _state.update { it.copy(merchant = MerchantPiece(ownerId = pid, hexId = bestHex)) }
                    if (prevMerchantOwner != null && isLocalHudPlayer(prevMerchantOwner)) {
                        val hexTerrain = s.board.hexes.getOrNull(bestHex)?.terrain?.displayName ?: "a hex"
                        awaitOpponentCardAlert(
                            actorId = pid,
                            cardTitle = card.displayName,
                            cardGlyph = card.glyph,
                            cardDescription = card.description,
                            progressDeck = card.deck,
                            impactSummary = "Claimed the Merchant token away from you (-1 VP) and moved it to $hexTerrain.",
                            boardImpactLabel = "-1 VP Merchant Claimed"
                        )
                    }
                }
            }
            ProgressCardType.SMITH -> {
                repeat(2) {
                    val cur = _state.value
                    val promotable = cur.knights.entries.firstOrNull {
                        ExpansionRulesEngine.canPromoteKnight(it.key, pid, cur.players[pid], cur.knights, cur.turnNumber)
                    }
                    if (promotable != null) {
                        _state.update { st ->
                            st.copy(
                                knights = st.knights + (
                                    promotable.key to promotable.value.copy(
                                        strength = promotable.value.strength + 1,
                                        promotedTurn = st.turnNumber
                                    )
                                    )
                            )
                        }
                    }
                }
                SoundSynthesizer.sfxKnightAction(hushed = true)
            }
            ProgressCardType.ROAD_BUILDING -> {
                repeat(2) {
                    val cur = _state.value
                    val ve = if (cur.players[pid].roadsLeft > 0) {
                        CatanRulesEngine.getValidRoadEdges(pid, null, cur.board, cur.buildings, cur.roads, cur.ships, cur.knights, cur.damagedRoads)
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
                val localSeat = s.localSeatId
                val humanLoss = minOf(2, s.players.getOrNull(localSeat)?.res?.get(targetRes) ?: 0)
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
                if (humanLoss > 0) {
                    spawnCardDelta(targetRes, -humanLoss, "-$humanLoss MONO", isRobbed = true)
                    awaitOpponentCardAlert(
                        actorId = pid,
                        cardTitle = card.displayName,
                        cardGlyph = card.glyph,
                        cardDescription = card.description,
                        progressDeck = card.deck,
                        impactSummary = "Forced you to hand over $humanLoss ${targetRes.displayName}!",
                        lostResources = mapOf(targetRes to humanLoss)
                    )
                }
            }
            ProgressCardType.TRADE_MONOPOLY -> {
                val targetComm = ExpansionAiEngine.chooseBestCommodityMonopoly(pid, s.players)
                val localSeat = s.localSeatId
                val humanLoss = minOf(1, s.players.getOrNull(localSeat)?.commodities?.get(targetComm) ?: 0)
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
                if (humanLoss > 0) {
                    spawnCommodityDelta(targetComm, -humanLoss, customLabel = "-$humanLoss MONO", isRobbed = true)
                    awaitOpponentCardAlert(
                        actorId = pid,
                        cardTitle = card.displayName,
                        cardGlyph = card.glyph,
                        cardDescription = card.description,
                        progressDeck = card.deck,
                        impactSummary = "Forced you to hand over $humanLoss ${targetComm.displayName}!",
                        lostCommodities = mapOf(targetComm to humanLoss)
                    )
                }
            }
            ProgressCardType.BISHOP -> {
                val cur = _state.value
                if (cur.isRobberLockedOut) return
                val localSeat = cur.localSeatId
                val beforeRes = cur.players.getOrNull(localSeat)?.res ?: emptyMap()
                val beforeComm = cur.players.getOrNull(localSeat)?.commodities ?: emptyMap()
                val targetHex = AiStrategyEngine.chooseRobberHexOrNull(
                    aiId = pid,
                    robberHex = cur.robberHex,
                    vpTarget = cur.vpTarget,
                    difficulty = difficulty,
                    board = cur.board,
                    buildings = cur.buildings,
                    players = cur.players,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    harbormasterOwner = cur.harbormasterOwner
                )
                if (targetHex == null) {
                    addLog("Friendly Robber: no valid hex available — Robber stays put and no one is robbed.", AncientGlyph.ROBBER)
                    return
                }
                executeRobberArrival(pid, targetHex, stealFromAll = true)
                val post = _state.value
                val afterLocal = post.players.getOrNull(localSeat)
                val lostRes = diffLostResources(beforeRes, afterLocal?.res ?: emptyMap())
                val lostComm = diffLostCommodities(beforeComm, afterLocal?.commodities ?: emptyMap())
                val hexTile = post.board.hexes.getOrNull(targetHex)
                val touchedLocal = hexTile != null && hexTile.vertices.any { post.buildings[it]?.owner == localSeat }
                if (lostRes.isNotEmpty() || lostComm.isNotEmpty() || touchedLocal) {
                    val stolenAny = lostRes.isNotEmpty() || lostComm.isNotEmpty()
                    val hexDesc = hexTile?.let { h ->
                        if (h.number != null) "${h.terrain.displayName} (${h.number})" else h.terrain.displayName
                    } ?: "your hex"
                    val summary = if (stolenAny) {
                        "Moved the Robber onto your $hexDesc and stole a card from you!"
                    } else {
                        "Moved the Robber onto your $hexDesc, blocking its production!"
                    }
                    awaitOpponentCardAlert(
                        actorId = pid,
                        cardTitle = card.displayName,
                        cardGlyph = card.glyph,
                        cardDescription = card.description,
                        progressDeck = card.deck,
                        impactSummary = summary,
                        lostResources = lostRes,
                        lostCommodities = lostComm,
                        boardImpactLabel = "Robber on $hexDesc",
                        playImpactSound = !stolenAny
                    )
                }
            }
            ProgressCardType.SABOTEUR -> {
                val cur = _state.value
                val localSeat = cur.localSeatId
                val beforeRes = cur.players.getOrNull(localSeat)?.res ?: emptyMap()
                val beforeComm = cur.players.getOrNull(localSeat)?.commodities ?: emptyMap()
                val selfVp = ExpansionRulesEngine.calcTotalVP(
                    pid = pid,
                    includeSecret = false,
                    players = cur.players,
                    buildings = cur.buildings,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    harbormasterOwner = cur.harbormasterOwner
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
                            merchant = st.merchant,
                            harbormasterOwner = st.harbormasterOwner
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
                val afterLocal = _state.value.players.getOrNull(localSeat)
                val lostRes = diffLostResources(beforeRes, afterLocal?.res ?: emptyMap())
                val lostComm = diffLostCommodities(beforeComm, afterLocal?.commodities ?: emptyMap())
                val totalLost = lostRes.values.sum() + lostComm.values.sum()
                if (totalLost > 0) {
                    lostRes.forEach { (res, amt) ->
                        spawnCardDelta(res, -amt, "-$amt SABOTAGE", isRobbed = true)
                    }
                    lostComm.forEach { (comm, amt) ->
                        spawnCommodityDelta(comm, -amt, customLabel = "-$amt SABOTAGE", isRobbed = true)
                    }
                    SoundSynthesizer.sfxDiscardFan()
                    awaitOpponentCardAlert(
                        actorId = pid,
                        cardTitle = card.displayName,
                        cardGlyph = card.glyph,
                        cardDescription = card.description,
                        progressDeck = card.deck,
                        impactSummary = "Forced you to discard $totalLost card${if (totalLost == 1) "" else "s"} (half your hand)!",
                        lostResources = lostRes,
                        lostCommodities = lostComm,
                        playImpactSound = false
                    )
                }
            }
            ProgressCardType.DIPLOMAT -> {
                val cur = _state.value
                val oppRoad = ExpansionAiEngine.chooseDiplomatRoadTarget(
                    aiId = pid,
                    board = cur.board,
                    buildings = cur.buildings,
                    roads = cur.roads,
                    players = cur.players,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    knights = cur.knights,
                    harbormasterOwner = cur.harbormasterOwner
                )
                if (oppRoad != null) {
                    val owner = cur.roads[oppRoad]!!
                    _state.update { st ->
                        val p = st.players[owner]
                        val updated = st.players.toMutableList().apply { set(owner, p.copy(roadsLeft = p.roadsLeft + 1)) }
                        st.copy(roads = st.roads - oppRoad, players = updated)
                    }
                    updateAwardsAndCheckState()
                    if (isLocalHudPlayer(owner)) {
                        SoundSynthesizer.sfxBoardStoneGrind()
                        awaitOpponentCardAlert(
                            actorId = pid,
                            cardTitle = card.displayName,
                            cardGlyph = card.glyph,
                            cardDescription = card.description,
                            progressDeck = card.deck,
                            impactSummary = "Removed 1 of your open Roads from the island and returned it to your supply!",
                            boardImpactLabel = "1 Open Road Removed",
                            playImpactSound = false
                        )
                    }
                }
            }
            ProgressCardType.INTRIGUE -> {
                val cur = _state.value
                val targets = ExpansionRulesEngine.getIntrigueTargetKnights(pid, cur.board, cur.roads, cur.knights)
                val targetV = targets.maxByOrNull { cur.knights[it]?.strength ?: 0 }
                if (targetV != null) {
                    val victimK = cur.knights[targetV]
                    var retreatedTo: Int? = null
                    _state.update { st ->
                        val updated = (st.knights - targetV).toMutableMap()
                        if (victimK != null) {
                            val retreatSpots = ExpansionRulesEngine.getValidKnightRetreatVertices(
                                fromVid = targetV,
                                ownerId = victimK.owner,
                                board = st.board,
                                buildings = st.buildings,
                                roads = st.roads,
                                ships = st.ships,
                                knights = updated
                            )
                            val spot = retreatSpots.firstOrNull()
                            if (spot != null) {
                                retreatedTo = spot
                                updated[spot] = victimK
                            }
                        }
                        st.copy(knights = updated)
                    }
                    updateAwardsAndCheckState()
                    if (victimK != null && isLocalHudPlayer(victimK.owner)) {
                        SoundSynthesizer.sfxKnightFlip()
                        val tier = knightTierName(victimK.strength)
                        val impactDetail = if (retreatedTo != null) {
                            "Forced your $tier Knight (Strength ${victimK.strength}) to retreat along your road network!"
                        } else {
                            "Displaced your $tier Knight (Strength ${victimK.strength}) from the island!"
                        }
                        awaitOpponentCardAlert(
                            actorId = pid,
                            cardTitle = card.displayName,
                            cardGlyph = card.glyph,
                            cardDescription = card.description,
                            progressDeck = card.deck,
                            impactSummary = impactDetail,
                            boardImpactLabel = "$tier Knight Displaced",
                            playImpactSound = false
                        )
                    }
                }
            }
            ProgressCardType.DESERTER -> {
                val cur = _state.value
                val targets = ExpansionRulesEngine.getDeserterTargetKnights(pid, cur.knights)
                val targetV = targets.maxByOrNull { cur.knights[it]?.strength ?: 0 }
                if (targetV != null) {
                    val victimK = cur.knights[targetV]!!
                    _state.update { st -> st.copy(knights = st.knights - targetV) }
                    val afterRemove = _state.value.knights
                    val availableTier = ExpansionRulesEngine.pickAvailableKnightTier(pid, victimK.strength, afterRemove)
                    val placeSpots = if (availableTier != null) {
                        ExpansionRulesEngine.getOpenConnectedKnightVertices(
                            pid, cur.board, cur.buildings, cur.roads, cur.ships, afterRemove
                        )
                    } else emptyList()
                    if (placeSpots.isNotEmpty() && availableTier != null) {
                        val dest = ExpansionAiEngine.chooseKnightPlacementVertex(
                            aiId = pid,
                            validVertices = placeSpots,
                            robberHex = cur.robberHex,
                            board = cur.board,
                            buildings = cur.buildings,
                            roads = cur.roads
                        )
                        _state.update { st ->
                            st.copy(
                                knights = st.knights + (
                                    dest to KnightPiece(
                                        owner = pid,
                                        strength = availableTier,
                                        isActive = victimK.isActive,
                                        builtTurn = st.turnNumber,
                                        actedTurn = -1,
                                        activatedTurn = -1,
                                        promotedTurn = -1
                                    )
                                    )
                            )
                        }
                    }
                    updateAwardsAndCheckState()
                    if (isLocalHudPlayer(victimK.owner)) {
                        SoundSynthesizer.sfxKnightFlip()
                        val tier = knightTierName(victimK.strength)
                        awaitOpponentCardAlert(
                            actorId = pid,
                            cardTitle = card.displayName,
                            cardGlyph = card.glyph,
                            cardDescription = card.description,
                            progressDeck = card.deck,
                            impactSummary = "Forced your $tier Knight (Strength ${victimK.strength}) to desert and join ${ai.name}!",
                            boardImpactLabel = "$tier Knight Deserted",
                            playImpactSound = false
                        )
                    }
                }
            }
            ProgressCardType.SPY -> {
                val cur = _state.value
                val victimId = ExpansionAiEngine.chooseSpyTarget(
                    aiId = pid,
                    players = cur.players,
                    buildings = cur.buildings,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    harbormasterOwner = cur.harbormasterOwner
                )
                if (victimId != null) {
                    val victim = cur.players[victimId]
                    val stealable = victim.progressCards.filter { !it.isVictoryPoint }
                    if (stealable.isNotEmpty()) {
                        val stolen = stealable.random()
                        _state.update { st ->
                            val v = st.players[victimId]
                            val p = st.players[pid]
                            val vCards = v.progressCards.toMutableList().apply { remove(stolen) }
                            val updated = st.players.toMutableList().apply {
                                set(victimId, v.copy(progressCards = vCards))
                                set(pid, p.copy(progressCards = p.progressCards + stolen))
                            }
                            st.copy(players = updated)
                        }
                        addLog("${ai.name} used Spy to steal a Progress Card from ${victim.name}!", AncientGlyph.SCROLL)
                        if (isLocalHudPlayer(victimId)) {
                            awaitOpponentCardAlert(
                                actorId = pid,
                                cardTitle = card.displayName,
                                cardGlyph = card.glyph,
                                cardDescription = card.description,
                                progressDeck = card.deck,
                                impactSummary = "Infiltrated your hand and stole your ${stolen.displayName} Progress Card!",
                                stolenProgressCard = stolen
                            )
                        }
                    }
                }
            }
            ProgressCardType.MASTER_MERCHANT -> {
                val cur = _state.value
                val victimId = ExpansionAiEngine.chooseMasterMerchantTarget(
                    aiId = pid,
                    players = cur.players,
                    buildings = cur.buildings,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    harbormasterOwner = cur.harbormasterOwner
                )
                if (victimId != null) {
                    val victimName = cur.players[victimId].name
                    val beforeRes = cur.players[victimId].res
                    val beforeComm = cur.players[victimId].commodities
                    val snapshot = AiTacticalContext.buildSnapshot(
                        aiId = pid,
                        vpTarget = cur.vpTarget,
                        board = cur.board,
                        buildings = cur.buildings,
                        roads = cur.roads,
                        players = cur.players,
                        longestRoadOwner = cur.longestRoadOwner,
                        largestArmyOwner = cur.largestArmyOwner,
                        ships = cur.ships,
                        knights = cur.knights,
                        cityWalls = cur.cityWalls,
                        metropolises = cur.metropolises,
                        merchant = cur.merchant,
                        robberHex = cur.robberHex,
                        barbarianPosition = cur.barbarianPosition,
                        harbormasterOwner = cur.harbormasterOwner,
                        damagedRoads = cur.damagedRoads
                    )
                    var stolenCount = 0
                    _state.update { st ->
                        val v = st.players[victimId]
                        val p = st.players[pid]
                        val vRes = v.res.toMutableMap()
                        val pRes = p.res.toMutableMap()
                        val vComm = v.commodities.toMutableMap()
                        val pComm = p.commodities.toMutableMap()
                        repeat(2) {
                            // Prefer commodities if victim has them, else resources needed for AI's goal / scarcest
                            val bestComm = CommodityType.entries.filter { (vComm[it] ?: 0) > 0 }.maxByOrNull { c ->
                                val track = CityImprovementTrack.entries.first { it.commodity == c }
                                (p.cityImprovements[track] ?: 0) * 10 + (pComm[c] ?: 0) * 3
                            }
                            val goalCost = snapshot.activeGoal?.cost ?: emptyMap()
                            val neededRes = ResourceType.entries.filter { (vRes[it] ?: 0) > 0 }.maxByOrNull { r ->
                                val missing = ((goalCost[r] ?: 0) - (pRes[r] ?: 0)).coerceAtLeast(0)
                                missing * 10f + AiTacticalContext.resourceScarcityWeight(r, snapshot.myProduction) * 3f
                            }
                            if (bestComm != null && (neededRes == null || (goalCost[neededRes] ?: 0) <= (pRes[neededRes] ?: 0))) {
                                vComm[bestComm] = (vComm[bestComm] ?: 1) - 1
                                pComm[bestComm] = (pComm[bestComm] ?: 0) + 1
                                stolenCount++
                            } else if (neededRes != null) {
                                vRes[neededRes] = (vRes[neededRes] ?: 1) - 1
                                pRes[neededRes] = (pRes[neededRes] ?: 0) + 1
                                stolenCount++
                            } else if (bestComm != null) {
                                vComm[bestComm] = (vComm[bestComm] ?: 1) - 1
                                pComm[bestComm] = (pComm[bestComm] ?: 0) + 1
                                stolenCount++
                            }
                        }
                        val updated = st.players.toMutableList().apply {
                            set(victimId, v.copy(res = vRes, commodities = vComm))
                            set(pid, p.copy(res = pRes, commodities = pComm))
                        }
                        st.copy(players = updated)
                    }
                    if (stolenCount > 0) {
                        addLog("${ai.name} used Master Merchant to claim $stolenCount cards from $victimName!", AncientGlyph.BALANCE_SCALES)
                        if (isLocalHudPlayer(victimId)) {
                            val afterVictim = _state.value.players[victimId]
                            val lostRes = diffLostResources(beforeRes, afterVictim.res)
                            val lostComm = diffLostCommodities(beforeComm, afterVictim.commodities)
                            lostRes.forEach { (res, amt) ->
                                spawnCardDelta(res, -amt, "-$amt STOLEN", isRobbed = true)
                            }
                            lostComm.forEach { (comm, amt) ->
                                spawnCommodityDelta(comm, -amt, customLabel = "-$amt STOLEN", isRobbed = true)
                            }
                            awaitOpponentCardAlert(
                                actorId = pid,
                                cardTitle = card.displayName,
                                cardGlyph = card.glyph,
                                cardDescription = card.description,
                                progressDeck = card.deck,
                                impactSummary = "Hand-picked $stolenCount card${if (stolenCount == 1) "" else "s"} straight from your hand!",
                                lostResources = lostRes,
                                lostCommodities = lostComm
                            )
                        } else {
                            SoundSynthesizer.sfxCollect(hushed = true)
                        }
                    }
                }
            }
            ProgressCardType.COMMERCIAL_HARBOR -> {
                val cur = _state.value
                val action = ExpansionAiEngine.chooseCommercialHarborAction(
                    ai = cur.players[pid],
                    board = cur.board,
                    buildings = cur.buildings,
                    players = cur.players,
                    longestRoadOwner = cur.longestRoadOwner,
                    largestArmyOwner = cur.largestArmyOwner,
                    metropolises = cur.metropolises,
                    merchant = cur.merchant,
                    harbormasterOwner = cur.harbormasterOwner
                )
                if (action != null) {
                    val (victimId, giveRes, takeComm) = action
                    val victimName = cur.players[victimId].name
                    val beforeComm = cur.players[victimId].commodities[takeComm] ?: 0
                    _state.update { st ->
                        val p0 = st.players[pid]
                        val pv = st.players[victimId]
                        if ((p0.res[giveRes] ?: 0) < 1 || (pv.commodities[takeComm] ?: 0) < 1) return@update st
                        val updated = st.players.toMutableList().apply {
                            set(
                                pid,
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
                        st.copy(players = updated)
                    }
                    val afterComm = _state.value.players[victimId].commodities[takeComm] ?: 0
                    if (afterComm < beforeComm) {
                        SoundSynthesizer.sfxTradeComplete(hushed = !isLocalHudPlayer(victimId))
                        addLog(
                            "Commercial Harbor: ${ai.name} gave 1 ${giveRes.displayName} to $victimName for 1 ${takeComm.displayName}!",
                            AncientGlyph.HARBOR_PORT
                        )
                        if (isLocalHudPlayer(victimId)) {
                            spawnCommodityDelta(takeComm, -1, customLabel = "-1 HARBOR", isRobbed = true)
                            spawnCardDelta(giveRes, 1, "+1 HARBOR")
                            awaitOpponentCardAlert(
                                actorId = pid,
                                cardTitle = card.displayName,
                                cardGlyph = card.glyph,
                                cardDescription = card.description,
                                progressDeck = card.deck,
                                impactSummary = "Forced a harbor trade: took 1 ${takeComm.displayName} from you and gave you 1 ${giveRes.displayName}.",
                                lostCommodities = mapOf(takeComm to 1),
                                gainedResources = mapOf(giveRes to 1),
                                playImpactSound = false
                            )
                        }
                    }
                }
            }
            ProgressCardType.INVENTOR -> {
                val cur = _state.value
                val oppVps = cur.players.filter { it.id != pid }.associate { p ->
                    p.id to ExpansionRulesEngine.calcTotalVP(
                        p.id, false, cur.players, cur.buildings, cur.longestRoadOwner, cur.largestArmyOwner, cur.metropolises, cur.merchant, cur.harbormasterOwner
                    )
                }
                val topOppVp = oppVps.values.maxOrNull() ?: 0
                val swap = ExpansionAiEngine.chooseInventorSwap(
                    aiId = pid,
                    difficulty = difficulty,
                    board = cur.board,
                    buildings = cur.buildings,
                    oppVps = oppVps,
                    topOppVp = topOppVp
                )
                if (swap != null) {
                    val (firstId, secondId) = swap
                    val h1 = cur.board.hexes[firstId]
                    val h2 = cur.board.hexes[secondId]
                    val n1 = h1.number
                    val n2 = h2.number
                    _state.update { st ->
                        val swappedHexes = st.board.hexes.map { h ->
                            when (h.id) {
                                firstId -> h.copy(number = n2)
                                secondId -> h.copy(number = n1)
                                else -> h
                            }
                        }
                        st.copy(board = st.board.copy(hexes = swappedHexes))
                    }
                    SoundSynthesizer.sfxBoardStoneGrind()
                    addLog("${ai.name} played Inventor and swapped number tokens $n1 and $n2!", AncientGlyph.TOKEN_NUMBER)
                    val localSeat = cur.localSeatId
                    val hitsFirst = h1.vertices.any { cur.buildings[it]?.owner == localSeat }
                    val hitsSecond = h2.vertices.any { cur.buildings[it]?.owner == localSeat }
                    if ((hitsFirst || hitsSecond) && n1 != null && n2 != null) {
                        val summary = when {
                            hitsFirst && hitsSecond -> "Swapped two of your hexes: ${h1.terrain.displayName} ($n1 → $n2) and ${h2.terrain.displayName} ($n2 → $n1)."
                            hitsFirst -> "Changed your ${h1.terrain.displayName} hex token from $n1 to $n2 (swapped with ${h2.terrain.displayName})."
                            else -> "Changed your ${h2.terrain.displayName} hex token from $n2 to $n1 (swapped with ${h1.terrain.displayName})."
                        }
                        awaitOpponentCardAlert(
                            actorId = pid,
                            cardTitle = card.displayName,
                            cardGlyph = card.glyph,
                            cardDescription = card.description,
                            progressDeck = card.deck,
                            impactSummary = summary,
                            boardImpactLabel = "Tokens Swapped: $n1 ↔ $n2",
                            playImpactSound = false
                        )
                    }
                }
            }
            else -> {
                // ALCHEMIST is played pre-roll; CONSTITUTION/PRINTER are revealed immediately upon draw.
            }
        }
    }

    // =========================================================================
    // WI-FI LAN MULTIPLAYER LOBBY, HOST ACTION DISPATCH & CLIENT SYNC
    // =========================================================================

    fun getActiveLanHostPort(): Int = lanSessionManager.activeHostPort

    fun setManualLanInput(ip: String, port: String) {
        _state.update { s ->
            s.copy(lanState = s.lanState.copy(manualIpInput = ip.trim(), manualPortInput = port.filter { it.isDigit() }.take(5)))
        }
    }

    fun updateLocalLanIdentity(name: String, preferredColor: TokenColor) {
        val draft = LanProtocol.sanitizeNameDraft(name)
        val s = _state.value
        _state.update { st ->
            st.copy(
                lanState = st.lanState.copy(
                    localPlayerName = draft,
                    localPreferredColor = preferredColor
                )
            )
        }
        if (s.playMode == PlayMode.LAN_CLIENT && s.lanState.status == LanStatus.CONNECTED) {
            val trimmed = draft.trim()
            val colorChanged = s.lanState.localPreferredColor != preferredColor
            if (trimmed.isNotEmpty() || colorChanged) {
                lanSessionManager.sendClientLobbyUpdate(
                    name = trimmed.takeIf { it.isNotEmpty() },
                    color = if (colorChanged) preferredColor else null
                )
            }
        } else if (s.playMode == PlayMode.LAN_HOST) {
            updateSeatName(0, draft)
            if (s.seatConfigs.firstOrNull()?.tokenColor != preferredColor) {
                selectSeatColor(0, preferredColor)
            }
        }
    }

    fun startLanHostLobby(preferredPort: Int = LanProtocol.DEFAULT_PORT) {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        lanNsdDiscovery?.releaseAll()
        lanSeatTokensBySeat.clear()
        lanTokenToSeat.clear()
        lanOriginalHumanNames.clear()

        val result = lanSessionManager.startHost(preferredPort)
        result.onSuccess { boundPort ->
            val hostIp = LanNsdDiscovery.findLocalIpv4Address()
            _state.update { s ->
                val hostName = LanProtocol.sanitizeName(s.lanState.localPlayerName, "Host")
                val seats = defaultSeatConfigs(s.playerCount, PlayMode.LAN_HOST).mapIndexed { idx, def ->
                    val keptColor = s.seatConfigs.getOrNull(idx)?.tokenColor ?: def.tokenColor
                    if (idx == 0) def.copy(name = hostName, tokenColor = keptColor, isHuman = true, peerId = "HOST", isReady = true)
                    else def.copy(tokenColor = keptColor, isHuman = false, peerId = null, isReady = true)
                }
                val uniqueSeats = ensureUniqueSeatColors(seats)
                s.copy(
                    playMode = PlayMode.LAN_HOST,
                    seatConfigs = uniqueSeats,
                    lanState = s.lanState.copy(
                        status = LanStatus.HOSTING,
                        hostIp = hostIp,
                        hostPort = boundPort,
                        localSeatId = 0,
                        localPlayerName = hostName,
                        localPreferredColor = uniqueSeats.first().tokenColor,
                        errorMessage = null,
                        disconnectedSeatIds = emptySet()
                    )
                )
            }
            val current = _state.value
            lanNsdDiscovery?.registerHostService(
                hostName = current.seatConfigs.firstOrNull()?.name ?: "Host",
                port = boundPort,
                expansionLabel = current.expansionMode.title,
                humanCount = current.seatConfigs.count { it.isHuman },
                maxPlayers = current.playerCount
            )
        }.onFailure { err ->
            _state.update { s ->
                s.copy(
                    lanState = s.lanState.copy(
                        status = LanStatus.ERROR,
                        errorMessage = "Could not start Wi-Fi host: ${err.message ?: "port unavailable"}"
                    )
                )
            }
        }
    }

    fun startLanScanning() {
        if (_state.value.isInGame) return
        SoundSynthesizer.sfxStoneButtonClick()
        emitHaptic(TactilePulse.STONE_TAP)
        if (_state.value.lanState.status == LanStatus.HOSTING) {
            leaveLanSessionInternal()
        }
        _state.update { s ->
            s.copy(
                playMode = PlayMode.LAN_CLIENT,
                lanState = s.lanState.copy(
                    status = LanStatus.SCANNING,
                    discoveredGames = emptyList(),
                    errorMessage = null
                )
            )
        }
        lanNsdDiscovery?.startDiscovery()
    }

    fun stopLanScanning() {
        lanNsdDiscovery?.stopDiscovery()
        _state.update { s ->
            if (s.lanState.status == LanStatus.SCANNING) {
                s.copy(lanState = s.lanState.copy(status = LanStatus.IDLE))
            } else s
        }
    }

    fun joinLanLobby(hostIp: String, port: Int) {
        val cleanIp = hostIp.trim()
        if (cleanIp.isEmpty() || port !in 1..65535) {
            _state.update { s ->
                s.copy(lanState = s.lanState.copy(errorMessage = "Enter a valid Host IP and Port."))
            }
            return
        }
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.BRONZE_CONFIRM)
        lanNsdDiscovery?.stopDiscovery()
        val s = _state.value
        val playerName = LanProtocol.sanitizeName(s.lanState.localPlayerName, "Player")
        val prefColor = s.lanState.localPreferredColor
        val matchingReconnectToken = if (
            s.lanState.reconnectHostIp == cleanIp &&
            s.lanState.reconnectHostPort == port &&
            !s.lanState.reconnectToken.isNullOrBlank()
        ) {
            s.lanState.reconnectToken
        } else {
            null
        }
        _state.update { st ->
            st.copy(
                playMode = PlayMode.LAN_CLIENT,
                lanState = st.lanState.copy(
                    status = LanStatus.CONNECTING,
                    hostIp = cleanIp,
                    hostPort = port,
                    manualIpInput = cleanIp,
                    manualPortInput = port.toString(),
                    errorMessage = null
                )
            )
        }
        lanSessionManager.connectToHost(
            hostIp = cleanIp,
            port = port,
            playerName = playerName,
            preferredColor = prefColor,
            reconnectToken = matchingReconnectToken
        )
    }

    /**
     * Immediately wakes a paused reconnect loop or re-connects using the saved session token
     * so a player returning from background or app restart can reclaim their seat in one tap.
     */
    fun reconnectLanSeat() {
        val s = _state.value
        val lan = s.lanState
        val targetIp = lan.hostIp.ifBlank { lan.reconnectHostIp }.trim()
        val targetPort = lan.hostPort.takeIf { it in 1..65535 } ?: lan.reconnectHostPort
        val token = lan.reconnectToken

        if (s.playMode == PlayMode.LAN_CLIENT && lanSessionManager.triggerImmediateReconnectOrPing()) {
            if (lan.status != LanStatus.CONNECTED) {
                _state.update { st ->
                    st.copy(
                        lanState = st.lanState.copy(
                            status = LanStatus.RECONNECTING,
                            errorMessage = null,
                            statusNote = "Reconnecting to host..."
                        )
                    )
                }
            }
            return
        }

        if (targetIp.isBlank() || targetPort !in 1..65535) return
        lanNsdDiscovery?.stopDiscovery()
        val playerName = LanProtocol.sanitizeName(lan.localPlayerName, "Player")
        val prefColor = lan.localPreferredColor
        _state.update { st ->
            st.copy(
                playMode = PlayMode.LAN_CLIENT,
                lanState = st.lanState.copy(
                    status = LanStatus.RECONNECTING,
                    hostIp = targetIp,
                    hostPort = targetPort,
                    manualIpInput = targetIp,
                    manualPortInput = targetPort.toString(),
                    errorMessage = null,
                    statusNote = "Reconnecting to $targetIp:$targetPort..."
                )
            )
        }
        lanSessionManager.connectToHost(
            hostIp = targetIp,
            port = targetPort,
            playerName = playerName,
            preferredColor = prefColor,
            reconnectToken = token
        )
    }

    fun toggleLanClientReady() {
        val s = _state.value
        if (s.playMode != PlayMode.LAN_CLIENT || s.lanState.status != LanStatus.CONNECTED) return
        val mySeat = s.seatConfigs.getOrNull(s.lanState.localSeatId) ?: return
        SoundSynthesizer.sfxBronzeLatch()
        emitHaptic(TactilePulse.STONE_TAP)
        lanSessionManager.sendClientLobbyUpdate(isReady = !mySeat.isReady)
    }

    fun leaveLanSession() {
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        leaveLanSessionInternal(preserveSavedClientSession = false)
    }

    fun dismissSavedLanSession() {
        SoundSynthesizer.sfxModalClose()
        emitHaptic(TactilePulse.STONE_TAP)
        clearPersistedLanClientSession()
        _state.update { s ->
            s.copy(
                lanState = s.lanState.copy(
                    reconnectHostIp = "",
                    reconnectHostPort = 0,
                    reconnectToken = null
                )
            )
        }
    }

    private fun leaveLanSessionInternal(preserveSavedClientSession: Boolean = false) {
        lanNsdDiscovery?.releaseAll()
        lanSessionManager.stopAll()
        lanSeatTokensBySeat.clear()
        lanTokenToSeat.clear()
        lanOriginalHumanNames.clear()
        if (!preserveSavedClientSession) {
            clearPersistedLanClientSession()
        }
        _state.update { s ->
            s.copy(
                lanState = s.lanState.copy(
                    status = LanStatus.IDLE,
                    hostIp = "",
                    hostPort = 0,
                    localSeatId = 0,
                    errorMessage = null,
                    statusNote = "",
                    disconnectedSeatIds = emptySet(),
                    reconnectHostIp = if (preserveSavedClientSession) s.lanState.reconnectHostIp else "",
                    reconnectHostPort = if (preserveSavedClientSession) s.lanState.reconnectHostPort else 0,
                    reconnectToken = if (preserveSavedClientSession) s.lanState.reconnectToken else null
                )
            )
        }
    }

    fun startLanMatch(turnOrderOverride: List<Int>? = null) {
        val s = _state.value
        if (s.playMode != PlayMode.LAN_HOST || s.lanState.status != LanStatus.HOSTING) return
        startNewMatch(usePreviewBoard = true, turnOrderOverride = turnOrderOverride)
    }

    fun takeOverDisconnectedSeatWithAi(seatId: Int) {
        val s = _state.value
        if (s.playMode != PlayMode.LAN_HOST || !s.isInGame) return
        if (seatId <= 0 || seatId !in s.players.indices) return
        val target = s.players[seatId]
        if (!target.isHuman) return

        // Close stale socket only — preserve seat token & original name so the player can still reclaim their seat!
        lanOriginalHumanNames.putIfAbsent(seatId, target.name.removeSuffix(" (AI)").trim())
        lanSessionManager.disconnectSeatSocketOnly(seatId)

        val updatedName = if (target.name.endsWith("(AI)")) target.name else "${target.name} (AI)"
        _state.update { st ->
            val newPlayers = st.players.toMutableList().apply {
                set(seatId, target.copy(isHuman = false, name = updatedName))
            }
            st.copy(
                players = newPlayers,
                pendingHumanDiscards = st.pendingHumanDiscards - seatId,
                pendingHumanGoldPicks = st.pendingHumanGoldPicks - seatId,
                pendingHumanPillage = st.pendingHumanPillage - seatId,
                pendingProgressCardDiscards = st.pendingProgressCardDiscards - seatId,
                lanState = st.lanState.copy(
                    disconnectedSeatIds = st.lanState.disconnectedSeatIds - seatId
                )
            )
        }
        enforceAiProgressCardHandLimit(seatId)
        addLog("AI took over disconnected seat: $updatedName.", AncientGlyph.CROWN)
        if (_state.value.pendingHumanDiscards.isEmpty()) {
            discardDeferred?.complete(Unit)
            discardDeferred = null
        }
        if (_state.value.pendingHumanGoldPicks.isEmpty()) {
            goldPickDeferred?.complete(Unit)
            goldPickDeferred = null
        }
        if (_state.value.pendingProgressCardDiscards.isEmpty()) {
            progressDiscardDeferred?.complete(Unit)
            progressDiscardDeferred = null
        }
        if (_state.value.currentPlayer == seatId && !_state.value.busy) {
            runAITurn()
        }
        broadcastLanMatchStateNow()
    }

    private suspend fun runAiTradersActions(pid: Int, difficulty: AiDifficulty): Boolean {
        // 1) Pass Old Boot to the highest-visible-VP eligible opponent
        val s0 = _state.value
        if (s0.tradersConfig.enableFishermen && s0.oldBootHolderId == pid) {
            val eligible = TradersRulesEngine.getEligibleOldBootTargets(
                holderId = pid,
                players = s0.players,
                buildings = s0.buildings,
                longestRoadOwner = s0.longestRoadOwner,
                largestArmyOwner = s0.largestArmyOwner,
                metropolises = s0.metropolises,
                merchant = s0.merchant,
                harbormasterOwner = s0.harbormasterOwner
            )
            val bestTarget = eligible.maxByOrNull { tid ->
                ExpansionRulesEngine.calcTotalVP(
                    pid = tid,
                    includeSecret = false,
                    players = s0.players,
                    buildings = s0.buildings,
                    longestRoadOwner = s0.longestRoadOwner,
                    largestArmyOwner = s0.largestArmyOwner,
                    metropolises = s0.metropolises,
                    merchant = s0.merchant,
                    harbormasterOwner = s0.harbormasterOwner
                )
            }
            if (bestTarget != null) {
                _state.update { it.copy(oldBootHolderId = bestTarget) }
                addLog("${s0.players[pid].name} passed the Old Boot to ${s0.players[bestTarget].name}!", AncientGlyph.OLD_BOOT)
                delay(speedDelay(360))
                if (checkVictory()) return true
            }
        }

        // 2) Repair any Earthquake-damaged road if affordable so AI can build new roads
        while (true) {
            val stRep = _state.value
            val damagedEdge = TradersRulesEngine.getDamagedRoadsForPlayer(pid, stRep.roads, stRep.damagedRoads).firstOrNull()
                ?: break
            val aiRep = stRep.players[pid]
            if (!CatanRulesEngine.canAfford(aiRep, BUILD_COST_ROAD)) break
            _state.update { st ->
                val p = st.players[pid]
                val newRes = CatanRulesEngine.spendResources(p.res, BUILD_COST_ROAD)
                val newPlayers = st.players.toMutableList().apply { set(pid, p.copy(res = newRes)) }
                st.copy(players = newPlayers, damagedRoads = st.damagedRoads - damagedEdge)
            }
            SoundSynthesizer.sfxBuildRoad(hushed = true)
            addLog("${aiRep.name} repaired a damaged road.", AncientGlyph.WRENCH)
            delay(speedDelay(320))
        }

        // 3) Spend discrete Fish tokens tactically (up to 2 fish market purchases per turn)
        if (!_state.value.tradersConfig.enableFishermen) return false
        repeat(2) {
            val st = _state.value
            val ai = st.players[pid]
            if (ai.fishTokens.isEmpty()) return false
            val isCk = st.board.expansionMode.hasCitiesAndKnights
            val isSeafarers = st.board.expansionMode.hasSeafarers
            val aiName = ai.name

            // Priority A: Remove Robber (2 fish) if it sits on AI's own producing hex
            val robberHex = st.board.hexes.getOrNull(st.robberHex)
            val robberBlocksAi = robberHex != null && robberHex.vertices.any { st.buildings[it]?.owner == pid }
            if (robberBlocksAi) {
                val idx = TradersRulesEngine.findOptimalTokenIndicesForCost(ai.fishTokens, 2)
                if (idx != null) {
                    val spend = TradersRulesEngine.spendDiscreteFishTokens(ai.fishTokens, idx, 2, st.fishPool)
                    if (spend != null) {
                        _state.update { sNow ->
                            val newPlayers = sNow.players.toMutableList().apply { set(pid, sNow.players[pid].copy(fishTokens = spend.remainingHand)) }
                            sNow.copy(players = newPlayers, fishPool = spend.updatedPool, robberHex = -1)
                        }
                        addLog("$aiName spent ${spend.totalSpentValue} fish to chase the Robber off the island!", AncientGlyph.FISH)
                        delay(speedDelay(400))
                        return@repeat
                    }
                }
            }

            // Priority B: Free Dev / Progress Card (7 fish)
            val canDrawCard = if (isCk) st.progressDecks.values.any { it.isNotEmpty() } else st.devDeck.isNotEmpty()
            val idx7 = if (canDrawCard) TradersRulesEngine.findOptimalTokenIndicesForCost(ai.fishTokens, 7) else null
            if (idx7 != null) {
                val spend = TradersRulesEngine.spendDiscreteFishTokens(ai.fishTokens, idx7, 7, st.fishPool)
                if (spend != null) {
                    _state.update { sNow ->
                        val newPlayers = sNow.players.toMutableList().apply { set(pid, sNow.players[pid].copy(fishTokens = spend.remainingHand)) }
                        sNow.copy(players = newPlayers, fishPool = spend.updatedPool)
                    }
                    if (isCk) {
                        val deck = ProgressCardDeck.entries.firstOrNull { !st.progressDecks[it].isNullOrEmpty() }
                        if (deck != null) {
                            drawFreeFishProgressCard(pid, deck, spend.totalSpentValue, "")
                        }
                    } else {
                        _state.update { sNow ->
                            if (sNow.devDeck.isEmpty()) return@update sNow
                            val card = sNow.devDeck.last()
                            val pNow = sNow.players[pid]
                            val nextP = if (card == DevCardType.VP) pNow.copy(dev = pNow.dev + card) else pNow.copy(newDev = pNow.newDev + card)
                            val newPlayers = sNow.players.toMutableList().apply { set(pid, nextP) }
                            sNow.copy(players = newPlayers, devDeck = sNow.devDeck.dropLast(1))
                        }
                        addLog("$aiName spent ${spend.totalSpentValue} fish for a free Development Card!", AncientGlyph.FISH)
                    }
                    delay(speedDelay(400))
                    if (checkVictory()) return true
                    return@repeat
                }
            }

            // Priority C: Free Road / Ship (5 fish)
            val validRoads = if (ai.roadsLeft > 0) {
                CatanRulesEngine.getValidRoadEdges(pid, null, st.board, st.buildings, st.roads, st.ships, st.knights, st.damagedRoads)
            } else emptyList()
            val validShips = if (isSeafarers && ai.shipsLeft > 0) {
                ExpansionRulesEngine.getValidShipEdges(pid, null, st.board, st.buildings, st.roads, st.ships, st.knights, st.pirateHex)
            } else emptyList()
            val idx5 = if (validRoads.isNotEmpty() || validShips.isNotEmpty()) {
                TradersRulesEngine.findOptimalTokenIndicesForCost(ai.fishTokens, 5)
            } else null
            if (idx5 != null) {
                val spend = TradersRulesEngine.spendDiscreteFishTokens(ai.fishTokens, idx5, 5, st.fishPool)
                if (spend != null) {
                    _state.update { sNow ->
                        val newPlayers = sNow.players.toMutableList().apply { set(pid, sNow.players[pid].copy(fishTokens = spend.remainingHand)) }
                        sNow.copy(players = newPlayers, fishPool = spend.updatedPool)
                    }
                    if (validRoads.isNotEmpty()) {
                        val edge = AiStrategyEngine.chooseRoadEdge(pid, validRoads, difficulty, st.board, st.buildings, st.roads, st.players, st.longestRoadOwner)
                        placeRoadInternal(pid, edge, isFree = true)
                        addLog("$aiName spent ${spend.totalSpentValue} fish for a free Road!", AncientGlyph.FISH)
                    } else if (validShips.isNotEmpty()) {
                        val edge = ExpansionAiEngine.chooseShipEdge(pid, validShips, difficulty, st.board, st.buildings, st.roads, st.ships, st.knights, st.players, st.longestRoadOwner)
                        placeShipInternal(pid, edge, isFree = true)
                        addLog("$aiName spent ${spend.totalSpentValue} fish for a free Ship!", AncientGlyph.FISH)
                    }
                    delay(speedDelay(400))
                    if (checkVictory()) return true
                    return@repeat
                }
            }

            // Priority D: Free Bank Resource (4 fish) when holding >= 3 tokens so AI avoids hitting the 7-token cap
            val idx4 = if (ai.fishTokens.size >= 3) {
                TradersRulesEngine.findOptimalTokenIndicesForCost(ai.fishTokens, 4)
            } else null
            if (idx4 != null) {
                val spend = TradersRulesEngine.spendDiscreteFishTokens(ai.fishTokens, idx4, 4, st.fishPool)
                if (spend != null) {
                    _state.update { sNow ->
                        val newPlayers = sNow.players.toMutableList().apply { set(pid, sNow.players[pid].copy(fishTokens = spend.remainingHand)) }
                        sNow.copy(players = newPlayers, fishPool = spend.updatedPool)
                    }
                    grantAiChoiceResource(pid, "Fish Market")
                    delay(speedDelay(360))
                    return@repeat
                }
            }

            // Priority E: Steal from highest-VP rival (3 fish) if near 7-token cap
            val stealTarget = st.players.filter { it.id != pid && it.totalCards > 0 }.maxByOrNull { cand ->
                ExpansionRulesEngine.calcTotalVP(
                    cand.id, false, st.players, st.buildings, st.longestRoadOwner, st.largestArmyOwner, st.metropolises, st.merchant, st.harbormasterOwner
                ) * 100 + cand.totalCards
            }
            val idx3 = if (ai.fishTokens.size >= 5 && stealTarget != null) {
                TradersRulesEngine.findOptimalTokenIndicesForCost(ai.fishTokens, 3)
            } else null
            if (idx3 != null && stealTarget != null) {
                val spend = TradersRulesEngine.spendDiscreteFishTokens(ai.fishTokens, idx3, 3, st.fishPool)
                if (spend != null) {
                    _state.update { sNow ->
                        val newPlayers = sNow.players.toMutableList().apply { set(pid, sNow.players[pid].copy(fishTokens = spend.remainingHand)) }
                        sNow.copy(players = newPlayers, fishPool = spend.updatedPool)
                    }
                    addLog("$aiName spent ${spend.totalSpentValue} fish to steal a card!", AncientGlyph.FISH)
                    performSteal(pid, stealTarget.id)
                    delay(speedDelay(360))
                    return@repeat
                }
            }
            return false
        }
        return false
    }

    private fun buildHostLobbySnapshot(s: AppUiState = _state.value): LanLobbySnapshot {
        val sanitizedSeats = s.seatConfigs.map { seat ->
            val fallback = if (seat.isHuman) "Player ${seat.seatIndex + 1}" else "Rival ${seat.seatIndex + 1}"
            seat.copy(name = LanProtocol.sanitizeName(seat.name, fallback))
        }
        return LanLobbySnapshot(
            hostName = LanProtocol.sanitizeName(s.seatConfigs.firstOrNull()?.name, "Host"),
            expansionMode = s.expansionMode,
            seafarersScenario = s.seafarersScenario,
            playerCount = s.playerCount,
            vpTarget = s.vpTarget,
            aiDifficulty = s.aiDifficulty,
            aiSpeed = s.aiSpeed,
            randomizerConfig = s.randomizerConfig,
            tradersConfig = s.tradersConfig,
            seats = sanitizedSeats,
            previewBoard = s.previewBoard,
            turnTimerPreset = s.turnTimerPreset
        )
    }

    private fun broadcastLanLobbyIfHosting() {
        val s = _state.value
        if (s.playMode == PlayMode.LAN_HOST && s.lanState.status == LanStatus.HOSTING && !s.isInGame) {
            lanSessionManager.broadcastLobby(buildHostLobbySnapshot(s))
        }
    }

    private fun runOnMainOrDirect(block: () -> Unit) {
        try {
            viewModelScope.launch { block() }
        } catch (_: IllegalStateException) {
            block()
        }
    }

    private fun createLanCallbacks(): LanSessionCallbacks = object : LanSessionCallbacks {
        override fun onHostPeerJoinRequest(
            peerId: String,
            name: String,
            preferredColor: TokenColor,
            reconnectToken: String?
        ): Pair<Int, String>? {
            synchronized(this@GameViewModel) {
                val s = _state.value
                // 1) Exact reconnect token match (works in lobby, active match, AND after temporary AI takeover!)
                if (!reconnectToken.isNullOrBlank()) {
                    val existingSeat = lanTokenToSeat[reconnectToken]
                    if (existingSeat != null && existingSeat in 1 until s.playerCount) {
                        val wasAiTakeover = s.isInGame && s.players.getOrNull(existingSeat)?.isHuman == false
                        val restoredName = lanOriginalHumanNames.remove(existingSeat)
                            ?: s.players.getOrNull(existingSeat)?.name?.removeSuffix(" (AI)")?.trim()
                            ?: name
                        _state.update { st ->
                            val updatedSeats = st.seatConfigs.map { seat ->
                                if (seat.seatIndex == existingSeat) {
                                    seat.copy(peerId = peerId, isConnected = true, isHuman = true, name = restoredName)
                                } else seat
                            }
                            val updatedPlayers = if (wasAiTakeover && existingSeat in st.players.indices) {
                                st.players.toMutableList().apply {
                                    set(existingSeat, get(existingSeat).copy(isHuman = true, name = restoredName))
                                }
                            } else st.players
                            st.copy(
                                seatConfigs = updatedSeats,
                                players = updatedPlayers,
                                lanState = st.lanState.copy(
                                    disconnectedSeatIds = st.lanState.disconnectedSeatIds - existingSeat
                                )
                            )
                        }
                        if (s.isInGame) {
                            val msg = if (wasAiTakeover) {
                                "$restoredName reclaimed their seat from AI!"
                            } else {
                                "${_state.value.players.getOrNull(existingSeat)?.name ?: restoredName} reconnected!"
                            }
                            addLog(msg, AncientGlyph.TEMPLE)
                        }
                        return existingSeat to reconnectToken
                    }
                }

                // 2) Active match fallback reclaim (e.g., after OS process kill or manual IP reconnect without token):
                // Match a currently disconnected human seat by name (or sole disconnected human seat), or AI-taken-over seat by original name.
                if (s.isInGame) {
                    val disconnectedHumanSeats = s.lanState.disconnectedSeatIds
                        .filter { idx -> idx in 1 until s.playerCount && s.players.getOrNull(idx)?.isHuman == true }
                    val matchedSeat = disconnectedHumanSeats.firstOrNull { idx ->
                        s.players.getOrNull(idx)?.name.equals(name, ignoreCase = true)
                    } ?: disconnectedHumanSeats.singleOrNull()
                        ?: lanOriginalHumanNames.entries.firstOrNull { (idx, origName) ->
                            idx in 1 until s.playerCount && origName.equals(name, ignoreCase = true)
                        }?.key

                    if (matchedSeat != null) {
                        val token = lanSeatTokensBySeat[matchedSeat] ?: UUID.randomUUID().toString()
                        lanSeatTokensBySeat[matchedSeat] = token
                        lanTokenToSeat[token] = matchedSeat
                        val wasAiTakeover = s.players.getOrNull(matchedSeat)?.isHuman == false
                        val restoredName = lanOriginalHumanNames.remove(matchedSeat)
                            ?: s.players.getOrNull(matchedSeat)?.name?.removeSuffix(" (AI)")?.trim()
                            ?: name
                        _state.update { st ->
                            val updatedSeats = st.seatConfigs.map { seat ->
                                if (seat.seatIndex == matchedSeat) {
                                    seat.copy(peerId = peerId, isConnected = true, isHuman = true, name = restoredName)
                                } else seat
                            }
                            val updatedPlayers = if (wasAiTakeover && matchedSeat in st.players.indices) {
                                st.players.toMutableList().apply {
                                    set(matchedSeat, get(matchedSeat).copy(isHuman = true, name = restoredName))
                                }
                            } else st.players
                            st.copy(
                                seatConfigs = updatedSeats,
                                players = updatedPlayers,
                                lanState = st.lanState.copy(
                                    disconnectedSeatIds = st.lanState.disconnectedSeatIds - matchedSeat
                                )
                            )
                        }
                        addLog(
                            if (wasAiTakeover) "$restoredName reclaimed their seat from AI!"
                            else "$restoredName reclaimed their seat!",
                            AncientGlyph.TEMPLE
                        )
                        return matchedSeat to token
                    }
                    return null
                }
                val openIdx = s.seatConfigs.indexOfFirst { it.seatIndex > 0 && it.peerId == null }
                if (openIdx < 0) return null

                val token = UUID.randomUUID().toString()
                lanSeatTokensBySeat[openIdx] = token
                lanTokenToSeat[token] = openIdx

                _state.update { st ->
                    val currentSeats = st.seatConfigs.toMutableList()
                    val takenByOthers = currentSeats.filterIndexed { i, _ -> i != openIdx }.map { it.tokenColor }.toSet()
                    val assignedColor = if (preferredColor !in takenByOthers) {
                        preferredColor
                    } else {
                        currentSeats[openIdx].tokenColor
                    }
                    currentSeats[openIdx] = currentSeats[openIdx].copy(
                        name = LanProtocol.sanitizeName(name, "Player ${openIdx + 1}"),
                        isHuman = true,
                        tokenColor = assignedColor,
                        peerId = peerId,
                        isReady = false,
                        isConnected = true
                    )
                    st.copy(seatConfigs = ensureUniqueSeatColors(currentSeats))
                }
                return openIdx to token
            }
        }

        override fun onHostPeerLobbyUpdate(seatId: Int, name: String?, color: TokenColor?, isReady: Boolean?) {
            runOnMainOrDirect {
                val s = _state.value
                if (s.isInGame || seatId !in 1 until s.seatConfigs.size) return@runOnMainOrDirect
                _state.update { st ->
                    var seats = st.seatConfigs
                    val cur = seats[seatId]
                    val updatedSelf = cur.copy(
                        name = name ?: cur.name,
                        isReady = isReady ?: cur.isReady
                    )
                    seats = seats.toMutableList().apply { set(seatId, updatedSelf) }
                    if (color != null) {
                        // Only swap with AI seats or uncontested colors; never steal another human's chosen color
                        val holder = seats.firstOrNull { it.seatIndex != seatId && it.tokenColor == color }
                        if (holder == null || !holder.isHuman) {
                            seats = applyColorSelectionWithSwap(seats, seatId, color)
                        }
                    }
                    st.copy(seatConfigs = seats)
                }
                broadcastLanLobbyIfHosting()
            }
        }

        override fun onHostPeerAction(seatId: Int, action: String, payload: Map<String, Any?>) {
            runOnMainOrDirect {
                handleHostPeerAction(seatId, action, payload)
            }
        }

        override fun onHostPeerDisconnected(seatId: Int, voluntary: Boolean) {
            runOnMainOrDirect {
                val s = _state.value
                if (!s.isInGame) {
                    if (seatId in 1 until s.seatConfigs.size) {
                        lanSeatTokensBySeat.remove(seatId)?.let { lanTokenToSeat.remove(it) }
                        _state.update { st ->
                            val updated = st.seatConfigs.toMutableList()
                            updated[seatId] = updated[seatId].copy(
                                name = DEFAULT_AI_NAMES.getOrElse(seatId) { "Rival ${seatId + 1}" },
                                isHuman = false,
                                peerId = null,
                                isReady = true,
                                isConnected = true
                            )
                            st.copy(seatConfigs = updated)
                        }
                        broadcastLanLobbyIfHosting()
                    }
                } else {
                    _state.update { st ->
                        val nextDisconnected = st.lanState.disconnectedSeatIds + seatId
                        val currentOffer = st.activeHumanTradeOffer
                        val updatedOffer = if (currentOffer != null && currentOffer.responses[seatId] == HumanTradeDecision.PENDING) {
                            currentOffer.copy(responses = currentOffer.responses + (seatId to HumanTradeDecision.DECLINED))
                        } else {
                            currentOffer
                        }
                        st.copy(
                            activeHumanTradeOffer = updatedOffer,
                            lanState = st.lanState.copy(
                                disconnectedSeatIds = nextDisconnected
                            )
                        )
                    }
                    val postDisconnectState = _state.value
                    val postOffer = postDisconnectState.activeHumanTradeOffer
                    if (postOffer != null && postOffer.isAiInitiated) {
                        val anyPendingLeft = postOffer.targetPlayerIds.any { tid ->
                            postDisconnectState.players.getOrNull(tid)?.isHuman == true &&
                                postOffer.responses[tid] == HumanTradeDecision.PENDING &&
                                tid !in postDisconnectState.lanState.disconnectedSeatIds
                        }
                        if (!anyPendingLeft) {
                            aiMultiTableTradeDeferred?.complete(postOffer)
                            aiMultiTableTradeDeferred = null
                        }
                    }
                    val pname = s.players.getOrNull(seatId)?.name ?: "Seat ${seatId + 1}"
                    addLog("$pname disconnected. Waiting for reconnect (or tap AI Takeover).", AncientGlyph.SHIELD)
                    broadcastLanMatchStateNow()
                }
            }
        }

        override fun getHostLobbySnapshot(): LanLobbySnapshot = buildHostLobbySnapshot()

        override fun getHostMatchStateIfActive(): AppUiState? {
            val s = _state.value
            return if (s.isInGame && s.playMode == PlayMode.LAN_HOST) s else null
        }

        override fun onClientWelcome(seatId: Int, token: String, lobby: LanLobbySnapshot) {
            runOnMainOrDirect {
                SoundSynthesizer.sfxBronzeLatch()
                applyLobbySnapshotOnClient(lobby, seatId = seatId, token = token)
            }
        }

        override fun onClientRejected(reason: String) {
            runOnMainOrDirect {
                SoundSynthesizer.sfxTradeRejected()
                _state.update { st ->
                    st.copy(
                        lanState = st.lanState.copy(
                            status = LanStatus.ERROR,
                            errorMessage = reason
                        )
                    )
                }
            }
        }

        override fun onClientLobbyState(lobby: LanLobbySnapshot) {
            runOnMainOrDirect {
                applyLobbySnapshotOnClient(lobby)
            }
        }

        override fun onClientMatchState(snapshotJson: String, winnerId: Int?, disconnectedSeats: Set<Int>) {
            runOnMainOrDirect {
                applyLanClientMatchSnapshot(snapshotJson, winnerId, disconnectedSeats)
            }
        }

        override fun onClientConnectionLost(reconnecting: Boolean, reason: String) {
            runOnMainOrDirect {
                val hostClosed = !reconnecting && reason.contains("Host", ignoreCase = true) &&
                    (reason.contains("closed", ignoreCase = true) || reason.contains("left", ignoreCase = true))
                if (hostClosed) {
                    clearPersistedLanClientSession()
                }
                _state.update { st ->
                    st.copy(
                        lanState = st.lanState.copy(
                            status = if (reconnecting) LanStatus.RECONNECTING else LanStatus.ERROR,
                            errorMessage = reason,
                            statusNote = if (reconnecting) reason else "",
                            reconnectToken = if (hostClosed) null else st.lanState.reconnectToken,
                            reconnectHostIp = if (hostClosed) "" else st.lanState.reconnectHostIp,
                            reconnectHostPort = if (hostClosed) 0 else st.lanState.reconnectHostPort
                        )
                    )
                }
            }
        }
    }

    private fun applyLobbySnapshotOnClient(
        lobby: LanLobbySnapshot,
        seatId: Int? = null,
        token: String? = null
    ) {
        var persistTarget: Triple<String, Int, String>? = null
        var persistIdentity: Pair<String, TokenColor>? = null
        _state.update { st ->
            val mySeatId = seatId ?: st.lanState.localSeatId
            val mySeat = lobby.seats.getOrNull(mySeatId)
            val resolvedToken = token ?: st.lanState.reconnectToken
            val resolvedHostIp = st.lanState.hostIp.ifBlank { st.lanState.reconnectHostIp }
            val resolvedHostPort = st.lanState.hostPort.takeIf { it in 1..65535 } ?: st.lanState.reconnectHostPort
            // On initial WELCOME (seatId != null) adopt the host-confirmed seat name; on subsequent
            // LOBBY_STATE echoes keep the user's in-progress local draft so clearing/typing never bounces.
            val resolvedName = if (seatId != null) {
                mySeat?.name ?: st.lanState.localPlayerName
            } else {
                st.lanState.localPlayerName
            }
            val persistedName = LanProtocol.sanitizeName(resolvedName, mySeat?.name ?: "Player")
            val resolvedColor = mySeat?.tokenColor ?: st.lanState.localPreferredColor
            if (!resolvedToken.isNullOrBlank() && resolvedHostIp.isNotBlank() && resolvedHostPort in 1..65535) {
                persistTarget = Triple(resolvedHostIp, resolvedHostPort, resolvedToken)
                persistIdentity = persistedName to resolvedColor
            }
            st.copy(
                playMode = PlayMode.LAN_CLIENT,
                playerCount = lobby.playerCount,
                vpTarget = lobby.vpTarget,
                expansionMode = lobby.expansionMode,
                seafarersScenario = lobby.seafarersScenario,
                aiDifficulty = lobby.aiDifficulty,
                aiSpeed = lobby.aiSpeed,
                randomizerConfig = lobby.randomizerConfig,
                tradersConfig = lobby.tradersConfig,
                turnTimerPreset = lobby.turnTimerPreset,
                previewBoard = lobby.previewBoard,
                seatConfigs = lobby.seats,
                lanState = st.lanState.copy(
                    status = LanStatus.CONNECTED,
                    localSeatId = mySeatId,
                    localPlayerName = resolvedName,
                    localPreferredColor = resolvedColor,
                    errorMessage = null,
                    statusNote = "",
                    reconnectHostIp = resolvedHostIp,
                    reconnectHostPort = resolvedHostPort,
                    reconnectToken = resolvedToken
                )
            )
        }
        persistTarget?.let { (ip, port, tok) ->
            val (name, color) = persistIdentity ?: return@let
            persistLanClientSession(ip, port, tok, name, color)
        }
    }

    private fun applyLanClientMatchSnapshot(
        snapshotJson: String,
        winnerId: Int?,
        disconnectedSeats: Set<Int>
    ) {
        val payload = LanProtocol.decodeMatchSnapshot(snapshotJson) ?: return
        _state.update { st ->
            val mySeatId = st.lanState.localSeatId
            val wasMyTurn = st.isInGame && st.currentPlayer == mySeatId
            val isNowMyTurn = payload.currentPlayer == mySeatId && payload.phase != GamePhase.GAMEOVER
            if (!wasMyTurn && isNowMyTurn) {
                SoundSynthesizer.sfxYourTurnCue()
            }
            val syncedModal = when {
                payload.phase == GamePhase.GAMEOVER && winnerId != null -> ActiveModal.Victory(winnerId)
                payload.pendingModal != null -> payload.pendingModal
                st.activeModal is ActiveModal.Trade ||
                    st.activeModal is ActiveModal.DevCards ||
                    st.activeModal is ActiveModal.CityImprovements ||
                    st.activeModal is ActiveModal.ProgressCards ||
                    st.activeModal is ActiveModal.KnightActions ||
                    st.activeModal is ActiveModal.FishMarket ||
                    st.activeModal is ActiveModal.Log ||
                    st.activeModal is ActiveModal.VictoryPoints ||
                    st.activeModal is ActiveModal.Rules ||
                    st.activeModal is ActiveModal.Details ||
                    st.activeModal is ActiveModal.Menu -> st.activeModal
                else -> null
            }
            st.copy(
                isInGame = true,
                playMode = PlayMode.LAN_CLIENT,
                viewingPlayerId = mySeatId,
                playerCount = payload.playerCount,
                activeAiDifficulty = payload.activeAiDifficulty,
                vpTarget = payload.vpTarget,
                expansionMode = payload.expansionMode,
                seafarersScenario = payload.seafarersScenario,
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
                uiMode = payload.uiMode,
                roads = payload.roads,
                buildings = payload.buildings,
                robberHex = payload.robberHex,
                longestRoadOwner = payload.longestRoadOwner,
                largestArmyOwner = payload.largestArmyOwner,
                lastRoll = payload.lastRoll,
                log = payload.log,
                eventTicker = payload.log.firstOrNull()?.msg ?: st.eventTicker,
                eventTickerGlyph = payload.log.firstOrNull()?.glyph,
                recentRolls = payload.recentRolls,
                rollCounts = payload.rollCounts,
                playerMatchStats = payload.playerMatchStats,
                ships = payload.ships,
                pirateHex = payload.pirateHex,
                shipMovedThisTurn = payload.shipMovedThisTurn,
                barbarianPosition = payload.barbarianPosition,
                firstBarbarianAttackResolved = payload.firstBarbarianAttackResolved,
                lastEventDie = payload.lastEventDie,
                lastRedDie = payload.lastRedDie,
                knights = payload.knights,
                cityWalls = payload.cityWalls,
                metropolises = payload.metropolises,
                merchant = payload.merchant,
                craneDiscountActive = payload.craneDiscountActive,
                medicineDiscountActive = payload.medicineDiscountActive,
                smithUpgradesLeft = payload.smithUpgradesLeft,
                alchemistOverride = payload.alchemistOverride,
                pendingHumanDiscards = payload.pendingHumanDiscards,
                pendingHumanGoldPicks = payload.pendingHumanGoldPicks,
                pendingHumanPillage = payload.pendingHumanPillage,
                pendingBarbarianDeckPicks = payload.pendingBarbarianDeckPicks,
                pendingProgressCardDiscards = payload.pendingProgressCardDiscards,
                activeHumanTradeOffer = payload.activeHumanTradeOffer,
                tradersConfig = payload.tradersConfig,
                harbormasterOwner = payload.harbormasterOwner,
                eventDeck = payload.eventDeck,
                epidemicActiveThisRoll = payload.epidemicActiveThisRoll,
                damagedRoads = payload.damagedRoads,
                pendingEarthquakePlayers = payload.pendingEarthquakePlayers,
                fishPool = payload.fishPool,
                oldBootHolderId = payload.oldBootHolderId,
                freeShipsFishLeft = payload.freeShipsFishLeft,
                turnTimerPreset = payload.turnTimerPreset,
                turnTimer = payload.turnTimer,
                activeModal = syncedModal,
                handoffCurtain = null,
                lanState = st.lanState.copy(
                    status = LanStatus.CONNECTED,
                    disconnectedSeatIds = disconnectedSeats,
                    errorMessage = null
                )
            )
        }
        startLanClientDisplayTimerLoopIfNeeded()
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseResMap(raw: Any?): Map<ResourceType, Int> {
        val m = raw as? Map<String, Any?> ?: return emptyMap()
        val out = mutableMapOf<ResourceType, Int>()
        m.forEach { (k, v) ->
            val res = runCatching { ResourceType.valueOf(k) }.getOrNull() ?: return@forEach
            val qty = (v as? Number)?.toInt() ?: 0
            if (qty > 0) out[res] = qty
        }
        return out
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseCommMap(raw: Any?): Map<CommodityType, Int> {
        val m = raw as? Map<String, Any?> ?: return emptyMap()
        val out = mutableMapOf<CommodityType, Int>()
        m.forEach { (k, v) ->
            val comm = runCatching { CommodityType.valueOf(k) }.getOrNull() ?: return@forEach
            val qty = (v as? Number)?.toInt() ?: 0
            if (qty > 0) out[comm] = qty
        }
        return out
    }

    private fun handleHostPeerAction(seatId: Int, action: String, payload: Map<String, Any?>) {
        val s = _state.value
        if (!s.playMode.isRemoteHost || !s.isInGame) return
        if (s.players.getOrNull(seatId)?.isHuman != true) return

        val prevRemote = remoteActingSeatId
        remoteActingSeatId = seatId
        try {
            when (action) {
                "TAP_VERTEX" -> (payload["vid"] as? Number)?.toInt()?.let { onVertexTapped(it) }
                "TAP_EDGE" -> (payload["eid"] as? Number)?.toInt()?.let { eid ->
                    onEdgeTapped(eid, preferShip = payload["asShip"] as? Boolean)
                }
                "TAP_HEX" -> (payload["hexId"] as? Number)?.toInt()?.let { onHexTapped(it) }
                "TOGGLE_BUILD_MODE" -> (payload["mode"] as? String)?.let {
                    runCatching { UiMode.valueOf(it) }.getOrNull()?.let { m -> toggleBuildMode(m) }
                }
                "CANCEL_BUILD_MODE" -> cancelBuildMode()
                "UNDO" -> undoLastAction()
                "ROLL_DICE" -> rollDiceAction()
                "END_TURN" -> endTurnAction()
                "DISCARD_SEVEN" -> confirmHumanDiscard(parseResMap(payload["res"]), parseCommMap(payload["comm"]))
                "PICK_GOLD" -> (payload["res"] as? String)?.let {
                    runCatching { ResourceType.valueOf(it) }.getOrNull()?.let { r -> pickGoldResource(r) }
                }
                "PILLAGE_CITY" -> (payload["vid"] as? Number)?.toInt()?.let { confirmBarbarianPillage(it) }
                "PICK_BARBARIAN_DECK" -> (payload["deck"] as? String)?.let {
                    runCatching { ProgressCardDeck.valueOf(it) }.getOrNull()?.let { d -> confirmBarbarianRewardDeck(d) }
                }
                "SELECT_STEAL" -> (payload["victimId"] as? Number)?.toInt()?.let { selectStealTarget(it) }
                "BANK_TRADE" -> {
                    val giveRes = (payload["give"] as? String)?.let { runCatching { ResourceType.valueOf(it) }.getOrNull() }
                    val giveComm = (payload["giveComm"] as? String)?.let { runCatching { CommodityType.valueOf(it) }.getOrNull() }
                    val getRes = (payload["get"] as? String)?.let { runCatching { ResourceType.valueOf(it) }.getOrNull() }
                    val getComm = (payload["getComm"] as? String)?.let { runCatching { CommodityType.valueOf(it) }.getOrNull() }
                    val batches = ((payload["batches"] as? Number)?.toInt() ?: 1).coerceIn(1, 10)
                    executeMaritimeBankTrade(giveRes, giveComm, getRes, getComm, batches)
                }
                "COMMODITY_BANK_TRADE" -> {
                    val give = (payload["give"] as? String)?.let { runCatching { CommodityType.valueOf(it) }.getOrNull() }
                    val getRes = (payload["get"] as? String)?.let { runCatching { ResourceType.valueOf(it) }.getOrNull() }
                    val getComm = (payload["getComm"] as? String)?.let { runCatching { CommodityType.valueOf(it) }.getOrNull() }
                    val batches = ((payload["batches"] as? Number)?.toInt() ?: 1).coerceIn(1, 10)
                    if (give != null && (getRes != null || getComm != null)) {
                        executeMaritimeBankTrade(giveComm = give, getRes = getRes, getComm = getComm, batches = batches)
                    }
                }
                "AI_TABLE_TRADE" -> executeAiTrade(
                    giveMap = parseResMap(payload["give"]),
                    getMap = parseResMap(payload["get"]),
                    giveCommMap = parseCommMap(payload["giveComm"]),
                    getCommMap = parseCommMap(payload["getComm"])
                )
                "AI_DIRECT_TRADE" -> {
                    val rivalId = (payload["rivalId"] as? Number)?.toInt() ?: return
                    val give = parseResMap(payload["give"])
                    val get = parseResMap(payload["get"])
                    val giveComm = parseCommMap(payload["giveComm"])
                    val getComm = parseCommMap(payload["getComm"])
                    sendCounterOfferToRival(rivalId, give, get, giveComm, getComm)
                }
                "PROPOSE_HUMAN_TRADE" -> {
                    val give = parseResMap(payload["give"])
                    val want = parseResMap(payload["want"])
                    val giveComm = parseCommMap(payload["giveComm"])
                    val wantComm = parseCommMap(payload["wantComm"])
                    proposeHumanTrade(give, want, emptyList(), giveComm, wantComm)
                }
                "RESPOND_HUMAN_TRADE" -> {
                    val accept = payload["accept"] as? Boolean ?: false
                    respondToHumanTrade(accept)
                }
                "SELECT_TRADE_PARTNER" -> {
                    val partnerId = (payload["partnerId"] as? Number)?.toInt() ?: return
                    val acceptCounter = payload["acceptCounter"] as? Boolean ?: false
                    selectTableTradePartner(partnerId, acceptCounter)
                }
                "CANCEL_HUMAN_TRADE" -> cancelHumanTradeOffer()
                "BUY_DEV" -> buyDevCard()
                "PLAY_DEV" -> (payload["idx"] as? Number)?.toInt()?.let { playDevCard(it) }
                "PICK_YOP" -> (payload["res"] as? String)?.let {
                    runCatching { ResourceType.valueOf(it) }.getOrNull()?.let { r -> pickYearOfPlentyResource(r) }
                }
                "PICK_MONOPOLY" -> (payload["res"] as? String)?.let {
                    runCatching { ResourceType.valueOf(it) }.getOrNull()?.let { r -> pickMonopolyResource(r) }
                }
                "ACTIVATE_KNIGHT" -> (payload["vid"] as? Number)?.toInt()?.let { activateKnight(it) }
                "PROMOTE_KNIGHT" -> (payload["vid"] as? Number)?.toInt()?.let { promoteKnight(it) }
                "START_MOVE_KNIGHT" -> (payload["vid"] as? Number)?.toInt()?.let { startMoveKnight(it) }
                "CHASE_ROBBER_KNIGHT" -> (payload["vid"] as? Number)?.toInt()?.let { chaseRobberWithKnight(it) }
                "UPGRADE_IMPROVEMENT" -> (payload["track"] as? String)?.let {
                    runCatching { CityImprovementTrack.valueOf(it) }.getOrNull()?.let { t -> upgradeCityImprovement(t) }
                }
                "PLAY_PROGRESS" -> (payload["idx"] as? Number)?.toInt()?.let { playProgressCard(it) }
                "RETURN_PROGRESS_CARD" -> (payload["idx"] as? Number)?.toInt()?.let { returnOverflowProgressCard(it) }
                "CONFIRM_ALCHEMIST" -> {
                    val d1 = (payload["d1"] as? Number)?.toInt() ?: 3
                    val d2 = (payload["d2"] as? Number)?.toInt() ?: 4
                    confirmAlchemistDice(d1, d2)
                }
                "PICK_TRADE_MONO" -> (payload["comm"] as? String)?.let {
                    runCatching { CommodityType.valueOf(it) }.getOrNull()?.let { c -> pickTradeMonopolyCommodity(c) }
                }
                "PICK_RES_MONO" -> (payload["res"] as? String)?.let {
                    runCatching { ResourceType.valueOf(it) }.getOrNull()?.let { r -> pickResourceMonopolyResource(r) }
                }
                "PICK_SPY" -> (payload["victimId"] as? Number)?.toInt()?.let { pickSpyTarget(it) }
                "PICK_MASTER_MERCHANT" -> (payload["victimId"] as? Number)?.toInt()?.let { pickMasterMerchantTarget(it) }
                "CONFIRM_HARBOR" -> {
                    val victimId = (payload["victimId"] as? Number)?.toInt() ?: return
                    val giveRes = (payload["giveRes"] as? String)?.let { runCatching { ResourceType.valueOf(it) }.getOrNull() } ?: return
                    val takeComm = (payload["takeComm"] as? String)?.let { runCatching { CommodityType.valueOf(it) }.getOrNull() } ?: return
                    confirmCommercialHarbor(victimId, giveRes, takeComm)
                }
                "SPEND_FISH" -> {
                    val action = (payload["action"] as? String)?.let { runCatching { FishActionType.valueOf(it) }.getOrNull() } ?: return
                    val rawIndices = payload["indices"] as? List<*> ?: emptyList<Any?>()
                    val indices = rawIndices.mapNotNull { (it as? Number)?.toInt() }.toSet()
                    spendFishAction(action, indices)
                }
                "FISH_STEAL" -> (payload["victimId"] as? Number)?.toInt()?.let { confirmFishStealTarget(it) }
                "FISH_FREE_CHOICE" -> (payload["asShip"] as? Boolean)?.let { chooseFishFreeRoadOrShip(it) }
                "FISH_PROGRESS_DECK" -> (payload["deck"] as? String)?.let {
                    runCatching { ProgressCardDeck.valueOf(it) }.getOrNull()?.let { d -> chooseFishProgressDeck(d) }
                }
                "PASS_OLD_BOOT" -> (payload["targetPid"] as? Number)?.toInt()?.let { passOldBootToPlayer(it) }
            }
        } finally {
            remoteActingSeatId = prevRemote
            broadcastLanMatchStateNow()
        }
    }

    private fun sendRemoteClientAction(action: String, payload: Map<String, Any?> = emptyMap()) {
        val s = _state.value
        if (s.playMode == PlayMode.LAN_CLIENT) {
            lanSessionManager.sendClientAction(action, payload)
        }
    }

    // =========================================================================
    // DYNAMIC MULTIPLAYER TURN / TRADE / DECISION TIMER ENGINE
    // =========================================================================

    private fun resetTurnTimerTracking() {
        turnTimerJob?.cancel()
        turnTimerJob = null
        lanClientTimerJob?.cancel()
        lanClientTimerJob = null
        activeTimerKey = null
        activeTimerWasResumable = false
        lastActionProgressScore = -1
        pausedTurnRemainingSec.clear()
        timedOutAutoEndTurn = null
    }

    internal fun syncTurnTimerNow() {
        syncTurnTimerWithState(_state.value)
    }

    private fun syncTurnTimerWithState(s: AppUiState) {
        if (s.playMode == PlayMode.LAN_CLIENT) {
            turnTimerJob?.cancel()
            turnTimerJob = null
            if (!s.isInGame || !s.turnTimer.active || s.turnTimer.paused) {
                lanClientTimerJob?.cancel()
                lanClientTimerJob = null
            } else {
                startLanClientDisplayTimerLoopIfNeeded()
            }
            return
        }

        // If a player timed out before rolling and the auto-roll finished with no prompts left, finish their turn automatically.
        val pendingAutoEnd = timedOutAutoEndTurn
        if (pendingAutoEnd != null) {
            if (s.phase != GamePhase.PLAY || s.turnNumber != pendingAutoEnd.first || s.currentPlayer != pendingAutoEnd.second) {
                timedOutAutoEndTurn = null
            } else if (
                s.hasRolled &&
                !s.busy &&
                s.activeModal == null &&
                s.uiMode == UiMode.IDLE &&
                s.pendingHumanDiscards.isEmpty() &&
                s.pendingHumanGoldPicks.isEmpty() &&
                s.pendingHumanPillage.isEmpty() &&
                s.pendingBarbarianDeckPicks.isEmpty() &&
                s.pendingProgressCardDiscards.isEmpty() &&
                s.pendingEarthquakePlayers.isEmpty() &&
                s.activeHumanTradeOffer == null
            ) {
                timedOutAutoEndTurn = null
                runAsSeat(pendingAutoEnd.second) { endTurnAction() }
                return
            }
        }

        val desc = TurnTimerRules.resolveDescriptor(s)
        if (desc == null) {
            if (activeTimerKey != null || s.turnTimer.active) {
                activeTimerKey = null
                activeTimerWasResumable = false
                lastActionProgressScore = -1
                turnTimerJob?.cancel()
                turnTimerJob = null
                if (s.turnTimer.active) {
                    _state.update { it.copy(turnTimer = TurnTimerState()) }
                }
            }
            return
        }

        val currentScore = if (desc.isResumableTurnKey) computeActionProgressScore(s, s.currentPlayer) else -1

        if (desc.key != activeTimerKey) {
            val prevKey = activeTimerKey
            if (prevKey != null && activeTimerWasResumable && s.turnTimer.active && s.turnTimer.remainingSec > 0) {
                pausedTurnRemainingSec[prevKey] = s.turnTimer.remainingSec
            }
            val initialRemaining = if (desc.isResumableTurnKey) {
                pausedTurnRemainingSec.remove(desc.key)
                    ?.coerceAtLeast(TurnTimerRules.MIN_RESUME_FLOOR_SEC)
                    ?.coerceAtMost(desc.totalSec)
                    ?: desc.totalSec
            } else {
                desc.totalSec
            }
            activeTimerKey = desc.key
            activeTimerWasResumable = desc.isResumableTurnKey
            lastActionProgressScore = currentScore
            _state.update { st ->
                st.copy(
                    turnTimer = TurnTimerState(
                        active = true,
                        kind = desc.kind,
                        targetPlayerIds = desc.targetPlayerIds,
                        remainingSec = initialRemaining,
                        totalSec = desc.totalSec,
                        paused = desc.paused,
                        contextLabel = desc.contextLabel
                    )
                )
            }
            if (desc.paused) {
                turnTimerJob?.cancel()
                turnTimerJob = null
            } else {
                startAuthoritativeTurnTimerLoop()
            }
            return
        }

        // Same active timer key — check for activity progress bonus (+actionBonusSec)
        if (desc.isResumableTurnKey && lastActionProgressScore >= 0 && currentScore > lastActionProgressScore) {
            lastActionProgressScore = currentScore
            grantTurnTimerActionBonus()
        } else if (desc.isResumableTurnKey && currentScore >= 0) {
            lastActionProgressScore = currentScore
        }

        val latestTimer = _state.value.turnTimer
        if (
            !latestTimer.active ||
            latestTimer.paused != desc.paused ||
            latestTimer.targetPlayerIds != desc.targetPlayerIds ||
            latestTimer.contextLabel != desc.contextLabel ||
            latestTimer.totalSec != desc.totalSec
        ) {
            _state.update { st ->
                st.copy(
                    turnTimer = st.turnTimer.copy(
                        active = true,
                        kind = desc.kind,
                        targetPlayerIds = desc.targetPlayerIds,
                        totalSec = desc.totalSec,
                        remainingSec = st.turnTimer.remainingSec.coerceAtMost(desc.totalSec),
                        paused = desc.paused,
                        contextLabel = desc.contextLabel
                    )
                )
            }
        }

        if (desc.paused) {
            turnTimerJob?.cancel()
            turnTimerJob = null
        } else if (turnTimerJob?.isActive != true) {
            startAuthoritativeTurnTimerLoop()
        }
    }

    internal fun grantTurnTimerActionBonus() {
        val s = _state.value
        if (s.playMode == PlayMode.LAN_CLIENT || !s.turnTimerPreset.isEnabled) return
        val timer = s.turnTimer
        if (!timer.active || (timer.kind != TimerKind.TURN && timer.kind != TimerKind.SETUP)) return
        val boosted = TurnTimerRules.applyActionBonus(timer.remainingSec, timer.totalSec, s.turnTimerPreset)
        val delta = boosted - timer.remainingSec
        if (delta <= 0) return
        _state.update { st ->
            st.copy(
                turnTimer = st.turnTimer.copy(
                    remainingSec = boosted,
                    lastBonusEventId = ++animIdCounter,
                    lastBonusSec = delta
                )
            )
        }
    }

    private fun startAuthoritativeTurnTimerLoop() {
        turnTimerJob?.cancel()
        try {
            turnTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val s = _state.value
                    val timer = s.turnTimer
                    if (!s.isInGame || !timer.active || timer.paused || s.playMode == PlayMode.LAN_CLIENT) {
                        break
                    }
                    val nextSec = (timer.remainingSec - 1).coerceAtLeast(0)
                    _state.update { st ->
                        if (!st.turnTimer.active) st
                        else st.copy(turnTimer = st.turnTimer.copy(remainingSec = nextSec))
                    }
                    if (nextSec <= 0) {
                        handleTurnTimerExpired()
                        break
                    }
                }
            }
        } catch (_: IllegalStateException) {
            // Unit test environment without Main dispatcher
        }
    }

    private fun startLanClientDisplayTimerLoopIfNeeded() {
        val s = _state.value
        if (s.playMode != PlayMode.LAN_CLIENT || !s.isInGame || !s.turnTimer.active || s.turnTimer.paused) {
            lanClientTimerJob?.cancel()
            lanClientTimerJob = null
            return
        }
        if (lanClientTimerJob?.isActive == true) return
        try {
            lanClientTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val st = _state.value
                    val timer = st.turnTimer
                    if (st.playMode != PlayMode.LAN_CLIENT || !st.isInGame || !timer.active || timer.paused) {
                        break
                    }
                    if (timer.remainingSec > 0) {
                        _state.update { cur ->
                            if (!cur.turnTimer.active || cur.turnTimer.paused) cur
                            else cur.copy(
                                turnTimer = cur.turnTimer.copy(
                                    remainingSec = (cur.turnTimer.remainingSec - 1).coerceAtLeast(0)
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: IllegalStateException) {
            // Unit test environment without Main dispatcher
        }
    }

    private inline fun runAsSeat(seatId: Int, block: () -> Unit) {
        val prev = remoteActingSeatId
        remoteActingSeatId = seatId
        try {
            block()
        } finally {
            remoteActingSeatId = prev
        }
    }

    private fun computeActionProgressScore(s: AppUiState, pid: Int): Int {
        val p = s.players.getOrNull(pid) ?: return 0
        val buildingScore = s.buildings.values.count { it.owner == pid && it.type == BuildingType.SETTLEMENT } +
            s.buildings.values.count { it.owner == pid && it.type == BuildingType.CITY } * 2
        val routeScore = s.roads.values.count { it == pid } + s.ships.values.count { it.owner == pid }
        val knightScore = s.knights.values.filter { it.owner == pid }.sumOf { it.strength + if (it.isActive) 1 else 0 }
        val wallScore = s.cityWalls.count { s.buildings[it]?.owner == pid }
        val devScore = p.dev.size + p.newDev.size + p.knights + if (s.devPlayedThisTurn) 1 else 0
        val improvementScore = p.cityImprovements.values.sum()
        return buildingScore + routeScore + knightScore + wallScore + devScore + improvementScore
    }

    private fun chooseAutoDiscard(
        player: PlayerState,
        mustDiscard: Int
    ): Pair<Map<ResourceType, Int>, Map<CommodityType, Int>> {
        val resPick = mutableMapOf<ResourceType, Int>()
        val commPick = mutableMapOf<CommodityType, Int>()
        var remaining = mustDiscard

        val resCounts = player.res.toMutableMap()
        val commCounts = player.commodities.toMutableMap()
        while (remaining > 0) {
            val topRes = resCounts.entries.filter { it.value > 0 }.maxByOrNull { it.value }
            val topComm = commCounts.entries.filter { it.value > 0 }.maxByOrNull { it.value }
            if (topRes != null && (topComm == null || topRes.value >= topComm.value)) {
                resPick[topRes.key] = (resPick[topRes.key] ?: 0) + 1
                resCounts[topRes.key] = topRes.value - 1
                remaining--
            } else if (topComm != null) {
                commPick[topComm.key] = (commPick[topComm.key] ?: 0) + 1
                commCounts[topComm.key] = topComm.value - 1
                remaining--
            } else {
                break
            }
        }
        return resPick to commPick
    }

    private fun pickRarestResource(player: PlayerState): ResourceType =
        ResourceType.entries.minByOrNull { player.res[it] ?: 0 } ?: ResourceType.GRAIN

    /**
     * Authoritative timeout auto-resolver (Host in LAN, local device in Pass & Play).
     * Safely resolves any pending human trade, interrupt prompt, setup placement, or idle turn
     * so a match can never soft-lock when a player runs out of time.
     */
    internal fun handleTurnTimerExpired() {
        val s = _state.value
        if (!s.isInGame || s.phase == GamePhase.GAMEOVER || s.playMode == PlayMode.LAN_CLIENT) return

        // 1. Multi-human interrupt prompts
        if (s.pendingHumanDiscards.isNotEmpty()) {
            val entries = s.pendingHumanDiscards.entries.toList()
            for ((pid, mustDiscard) in entries) {
                val p = _state.value.players.getOrNull(pid) ?: continue
                val (resPick, commPick) = chooseAutoDiscard(p, mustDiscard)
                addLog("${actorLabel(pid)} timed out — auto-discarded $mustDiscard cards.", AncientGlyph.ROBBER)
                runAsSeat(pid) { confirmHumanDiscard(resPick, commPick) }
            }
            broadcastLanMatchStateNow()
            return
        }

        if (s.pendingHumanGoldPicks.isNotEmpty()) {
            val entries = s.pendingHumanGoldPicks.entries.toList()
            for ((pid, count) in entries) {
                addLog("${actorLabel(pid)} timed out — auto-picked Gold harvest.", AncientGlyph.CROWN)
                repeat(count) {
                    val p = _state.value.players.getOrNull(pid) ?: return@repeat
                    runAsSeat(pid) { pickGoldResource(pickRarestResource(p)) }
                }
            }
            broadcastLanMatchStateNow()
            return
        }

        if (s.pendingHumanPillage.isNotEmpty()) {
            val entries = s.pendingHumanPillage.entries.toList()
            for ((pid, cityVerts) in entries) {
                val targetV = cityVerts.firstOrNull() ?: continue
                addLog("${actorLabel(pid)} timed out — Barbarians pillaged a city.", AncientGlyph.BARBARIAN)
                runAsSeat(pid) { confirmBarbarianPillage(targetV) }
            }
            broadcastLanMatchStateNow()
            return
        }

        if (s.pendingBarbarianDeckPicks.isNotEmpty()) {
            val pids = s.pendingBarbarianDeckPicks.keys.toList()
            for (pid in pids) {
                val deck = ProgressCardDeck.entries.firstOrNull { (_state.value.progressDecks[it]?.size ?: 0) > 0 }
                    ?: ProgressCardDeck.TRADE
                addLog("${actorLabel(pid)} timed out — auto-picked ${deck.displayName} reward deck.", AncientGlyph.SHIELD)
                runAsSeat(pid) { confirmBarbarianRewardDeck(deck) }
            }
            broadcastLanMatchStateNow()
            return
        }

        if (s.pendingProgressCardDiscards.isNotEmpty()) {
            val pids = s.pendingProgressCardDiscards.keys.toList()
            for (pid in pids) {
                val p = _state.value.players.getOrNull(pid) ?: continue
                val dropIdx = p.progressCards.indexOfFirst { !it.isVictoryPoint }
                if (dropIdx >= 0) {
                    addLog("${actorLabel(pid)} timed out — returned 1 Progress Card.", AncientGlyph.SCROLL)
                    runAsSeat(pid) { returnOverflowProgressCard(dropIdx) }
                }
            }
            broadcastLanMatchStateNow()
            return
        }

        if (s.pendingEarthquakePlayers.isNotEmpty()) {
            val pid = s.pendingEarthquakePlayers.first()
            val edgeId = s.roads.entries.firstOrNull { (eid, owner) ->
                owner == pid && eid !in s.damagedRoads
            }?.key
            if (edgeId != null) {
                addLog("${actorLabel(pid)} timed out — Earthquake damaged a road.", AncientGlyph.ROAD)
                runAsSeat(pid) { onEdgeTapped(edgeId) }
            } else {
                _state.update { st ->
                    st.copy(
                        pendingEarthquakePlayers = st.pendingEarthquakePlayers.drop(1),
                        uiMode = if (st.pendingEarthquakePlayers.size <= 1) UiMode.IDLE else st.uiMode
                    )
                }
            }
            broadcastLanMatchStateNow()
            return
        }

        // 2. Active human trade offer waiting on responders
        val offer = s.activeHumanTradeOffer
        if (offer != null) {
            val pendingResponders = offer.responses
                .filter { (pid, dec) -> dec == HumanTradeDecision.PENDING && s.players.getOrNull(pid)?.isHuman == true }
                .keys
                .toList()
            if (pendingResponders.isNotEmpty()) {
                addLog("Trade offer timed out — unanswered invites declined.", AncientGlyph.PLAYER_TRADE)
                pendingResponders.forEach { pid ->
                    respondToHumanTrade(accept = false, explicitResponderId = pid)
                }
                broadcastLanMatchStateNow()
                return
            }
        }

        // 3. Active player single-player mandatory modals
        val pid = s.currentPlayer
        val activePlayer = s.players.getOrNull(pid) ?: return
        if (!activePlayer.isHuman) return

        when (val modal = s.activeModal) {
            is ActiveModal.DiscardSeven -> {
                val (resPick, commPick) = chooseAutoDiscard(activePlayer, modal.mustDiscard)
                addLog("${actorLabel(pid)} timed out — auto-discarded ${modal.mustDiscard} cards.", AncientGlyph.ROBBER)
                runAsSeat(pid) { confirmHumanDiscard(resPick, commPick) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.StealPicker -> {
                val target = modal.targets.firstOrNull()
                if (target != null) {
                    addLog("${actorLabel(pid)} timed out — auto-stole from ${actorLabel(target)}.", AncientGlyph.ROBBER)
                    runAsSeat(pid) { selectStealTarget(target) }
                } else {
                    runAsSeat(pid) { closeModal() }
                }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.GoldPicker -> {
                addLog("${actorLabel(pid)} timed out — auto-picked Gold harvest.", AncientGlyph.CROWN)
                repeat(modal.remainingPicks) {
                    val curP = _state.value.players.getOrNull(pid) ?: return@repeat
                    runAsSeat(pid) { pickGoldResource(pickRarestResource(curP)) }
                }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.BarbarianPillage -> {
                val v = modal.cityVertices.firstOrNull()
                if (v != null) {
                    runAsSeat(pid) { confirmBarbarianPillage(v) }
                } else {
                    runAsSeat(pid) { closeModal() }
                }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.BarbarianRewardDeckPicker -> {
                val deck = ProgressCardDeck.entries.firstOrNull { (s.progressDecks[it]?.size ?: 0) > 0 }
                    ?: ProgressCardDeck.TRADE
                runAsSeat(pid) { confirmBarbarianRewardDeck(deck) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.ProgressCardOverflow -> {
                val dropIdx = activePlayer.progressCards.indexOfFirst { !it.isVictoryPoint }
                if (dropIdx >= 0) {
                    runAsSeat(pid) { returnOverflowProgressCard(dropIdx) }
                } else {
                    _state.update { it.copy(activeModal = null) }
                }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.FishStealPicker -> {
                val target = modal.targets.firstOrNull()
                if (target != null) runAsSeat(pid) { confirmFishStealTarget(target) }
                else _state.update { it.copy(activeModal = null) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.FishFreeRoadOrShipPicker -> {
                runAsSeat(pid) { chooseFishFreeRoadOrShip(asShip = false) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.FishProgressDeckPicker -> {
                val deck = ProgressCardDeck.entries.firstOrNull { (s.progressDecks[it]?.size ?: 0) > 0 }
                    ?: ProgressCardDeck.TRADE
                runAsSeat(pid) { chooseFishProgressDeck(deck) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.YearOfPlenty -> {
                val needed = (2 - modal.picks.size).coerceAtLeast(1)
                repeat(needed) {
                    val curP = _state.value.players.getOrNull(pid) ?: return@repeat
                    runAsSeat(pid) { pickYearOfPlentyResource(pickRarestResource(curP)) }
                }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.Monopoly -> {
                runAsSeat(pid) { pickMonopolyResource(pickRarestResource(activePlayer)) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.ResourceMonopoly -> {
                runAsSeat(pid) { pickResourceMonopolyResource(pickRarestResource(activePlayer)) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.TradeMonopoly -> {
                runAsSeat(pid) { pickTradeMonopolyCommodity(CommodityType.PAPER) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.SpyPicker -> {
                val target = modal.targetPlayerIds.firstOrNull()
                if (target != null) runAsSeat(pid) { pickSpyTarget(target) } else _state.update { it.copy(activeModal = null) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.MasterMerchantPicker -> {
                val target = modal.targetPlayerIds.firstOrNull()
                if (target != null) runAsSeat(pid) { pickMasterMerchantTarget(target) } else _state.update { it.copy(activeModal = null) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.AlchemistDice -> {
                runAsSeat(pid) { confirmAlchemistDice(3, 4) }
                broadcastLanMatchStateNow()
                return
            }
            is ActiveModal.CommercialHarborPicker -> {
                _state.update { it.copy(activeModal = null) }
                broadcastLanMatchStateNow()
                return
            }
            else -> Unit
        }

        // 4. Mandatory board placement / selection UiModes
        when (s.uiMode) {
            UiMode.SETUP_SETTLEMENT -> {
                val validVerts = CatanRulesEngine.getValidSettlementVertices(
                    pid = pid,
                    isSetup = true,
                    board = s.board,
                    buildings = s.buildings,
                    roads = s.roads,
                    ships = s.ships,
                    knights = s.knights
                )
                val bestV = validVerts.maxByOrNull { v ->
                    CatanRulesEngine.scoreVertex(v, s.board)
                }
                if (bestV != null) {
                    addLog("${actorLabel(pid)} timed out — auto-placed Setup Settlement.", AncientGlyph.SETTLEMENT)
                    runAsSeat(pid) { onVertexTapped(bestV) }
                }
                broadcastLanMatchStateNow()
                return
            }
            UiMode.SETUP_ROAD -> {
                val anchorV = s.setupLastSettlement
                val validRoad = CatanRulesEngine.getValidRoadEdges(
                    pid = pid,
                    anchorVertex = anchorV,
                    board = s.board,
                    buildings = s.buildings,
                    roads = s.roads,
                    ships = s.ships,
                    knights = s.knights,
                    damagedRoads = s.damagedRoads
                ).firstOrNull()
                if (validRoad != null) {
                    addLog("${actorLabel(pid)} timed out — auto-placed Setup Road.", AncientGlyph.ROAD)
                    runAsSeat(pid) { onEdgeTapped(validRoad, preferShip = false) }
                } else {
                    val validShip = ExpansionRulesEngine.getValidShipEdges(
                        pid = pid,
                        anchorVertex = anchorV,
                        board = s.board,
                        buildings = s.buildings,
                        roads = s.roads,
                        ships = s.ships,
                        knights = s.knights,
                        pirateHex = s.pirateHex
                    ).firstOrNull()
                    if (validShip != null) {
                        addLog("${actorLabel(pid)} timed out — auto-placed Setup Ship.", AncientGlyph.SHIP)
                        runAsSeat(pid) { onEdgeTapped(validShip, preferShip = true) }
                    }
                }
                broadcastLanMatchStateNow()
                return
            }
            UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE -> {
                val validRobber = TradersRulesEngine.getValidRobberHexes(
                    moverId = pid,
                    currentRobberHex = s.robberHex,
                    board = s.board,
                    players = s.players,
                    buildings = s.buildings,
                    longestRoadOwner = s.longestRoadOwner,
                    largestArmyOwner = s.largestArmyOwner,
                    harbormasterOwner = s.harbormasterOwner,
                    metropolises = s.metropolises,
                    merchant = s.merchant
                )
                val chosenHex = validRobber.firstOrNull() ?: if (s.uiMode == UiMode.MOVE_ROBBER_OR_PIRATE) {
                    TradersRulesEngine.getValidPirateHexes(
                        moverId = pid,
                        currentPirateHex = s.pirateHex,
                        board = s.board,
                        players = s.players,
                        buildings = s.buildings,
                        ships = s.ships,
                        longestRoadOwner = s.longestRoadOwner,
                        largestArmyOwner = s.largestArmyOwner,
                        harbormasterOwner = s.harbormasterOwner,
                        metropolises = s.metropolises,
                        merchant = s.merchant
                    ).firstOrNull()
                } else {
                    null
                }
                if (chosenHex != null) {
                    addLog("${actorLabel(pid)} timed out — auto-moved Robber.", AncientGlyph.ROBBER)
                    runAsSeat(pid) { onHexTapped(chosenHex) }
                } else {
                    _state.update { it.copy(uiMode = UiMode.IDLE, bishopMoveActive = false) }
                }
                broadcastLanMatchStateNow()
                return
            }
            UiMode.EARTHQUAKE_DAMAGE_ROAD -> {
                val edgeId = s.roads.entries.firstOrNull { (eid, owner) ->
                    owner == pid && eid !in s.damagedRoads
                }?.key
                if (edgeId != null) {
                    runAsSeat(pid) { onEdgeTapped(edgeId) }
                } else {
                    _state.update { it.copy(uiMode = UiMode.IDLE) }
                }
                broadcastLanMatchStateNow()
                return
            }
            UiMode.FREE_ROAD, UiMode.FREE_SHIP_FISH -> {
                _state.update { it.copy(uiMode = UiMode.IDLE, freeRoadsLeft = 0, freeShipsFishLeft = 0) }
                addLog("${actorLabel(pid)} timed out — skipped remaining free route placement.", AncientGlyph.ROAD)
                broadcastLanMatchStateNow()
                return
            }
            UiMode.PLACE_MERCHANT,
            UiMode.INVENTOR_PICK_HEX_1,
            UiMode.INVENTOR_PICK_HEX_2,
            UiMode.DESERTER_PICK_KNIGHT,
            UiMode.DIPLOMAT_REMOVE_ROAD,
            UiMode.INTRIGUE_REMOVE_KNIGHT -> {
                _state.update {
                    it.copy(
                        uiMode = UiMode.IDLE,
                        inventorFirstHexId = null,
                        smithUpgradesLeft = 0
                    )
                }
                addLog("${actorLabel(pid)} timed out — cancelled pending card selection.", AncientGlyph.SCROLL)
                broadcastLanMatchStateNow()
                return
            }
            else -> Unit
        }

        // 5. Main Play Turn timeout: cancel any optional modal/build mode, then auto-roll or end turn
        if (s.phase == GamePhase.PLAY) {
            if (s.activeModal != null || s.uiMode != UiMode.IDLE) {
                _state.update {
                    it.copy(
                        activeModal = null,
                        uiMode = UiMode.IDLE,
                        selectedKnightVertex = null,
                        selectedMoveShipEdge = null
                    )
                }
            }
            if (!s.hasRolled) {
                timedOutAutoEndTurn = s.turnNumber to pid
                addLog("${actorLabel(pid)} ran out of time — auto-rolling and ending turn.", AncientGlyph.DICE)
                runAsSeat(pid) { rollDiceAction() }
            } else {
                addLog("${actorLabel(pid)} ran out of time — turn ended.", AncientGlyph.DICE)
                runAsSeat(pid) { endTurnAction() }
            }
            broadcastLanMatchStateNow()
        }
    }
}
