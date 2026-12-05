package com.example.network

import com.example.data.SaveJsonCodec
import com.example.data.SavedMatchPayload
import com.example.domain.BoardGenerator
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.BoardRandomizerConfig
import com.example.model.DevCardType
import com.example.model.EventCard
import com.example.model.EventCardKind
import com.example.model.ExpansionMode
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HarborType
import com.example.model.HumanTradeDecision
import com.example.model.ProgressCardType
import com.example.model.SaveSlotSummary
import com.example.model.SeafarersScenario
import com.example.model.SeatConfig
import com.example.model.TerrainType
import com.example.model.TokenColor
import com.example.model.TradersVariantConfig
import com.example.model.TurnTimerPreset
import com.example.model.UiMode
import com.example.viewmodel.AppUiState

/**
 * Typed LAN lobby snapshot broadcast from Host to Clients before the match begins.
 */
data class LanLobbySnapshot(
    val hostName: String,
    val expansionMode: ExpansionMode,
    val seafarersScenario: SeafarersScenario,
    val playerCount: Int,
    val vpTarget: Int,
    val aiDifficulty: AiDifficulty,
    val aiSpeed: AiSpeed,
    val randomizerConfig: BoardRandomizerConfig,
    val seats: List<SeatConfig>,
    val previewBoard: GameBoard,
    val tradersConfig: TradersVariantConfig = TradersVariantConfig(),
    val turnTimerPreset: TurnTimerPreset = TurnTimerPreset.NORMAL
)

/**
 * Typed client-to-host action envelope.
 */
data class LanActionCommand(
    val token: String,
    val action: String,
    val payload: Map<String, Any?> = emptyMap()
)

/**
 * Pure-Kotlin, dependency-free newline-delimited JSON protocol for Wi-Fi LAN Catan play.
 * Enforces strict frame-size limits, input sanitization, and per-seat hidden card masking.
 */
object LanProtocol {

    const val SERVICE_TYPE = "_catanlan._tcp."
    const val DEFAULT_PORT = 38421
    const val MAX_LINE_BYTES = 196_608 // 192 KB hard cap against malformed/oversized frames

    fun sanitizeName(raw: String?, fallback: String): String {
        val cleaned = (raw ?: "")
            .filter { it >= ' ' && it != '\u007F' }
            .trim()
            .take(18)
        return cleaned.ifEmpty { fallback }
    }

    /**
     * Live-input sanitizer used while the player is actively typing or clearing a text field.
     * Strips control characters and enforces the 18-character limit without replacing an empty
     * field with a default name or stripping trailing spaces mid-edit.
     */
    fun sanitizeNameDraft(raw: String?): String {
        return (raw ?: "")
            .filter { it >= ' ' && it != '\u007F' }
            .take(18)
    }

    fun isFrameWithinLimit(line: String): Boolean = line.toByteArray(Charsets.UTF_8).size <= MAX_LINE_BYTES

    @Suppress("UNCHECKED_CAST")
    fun parseEnvelope(line: String): Map<String, Any?>? {
        if (line.isBlank() || !isFrameWithinLimit(line)) return null
        return runCatching { SaveJsonCodec.parseJson(line) as? Map<String, Any?> }.getOrNull()
    }

    // -------------------------------------------------------------------------
    // Client -> Host Messages
    // -------------------------------------------------------------------------

    fun encodeJoin(name: String, preferredColor: TokenColor, reconnectToken: String? = null): String {
        val map = linkedMapOf<String, Any?>(
            "type" to "JOIN",
            "name" to sanitizeName(name, "Player"),
            "preferredColor" to preferredColor.name,
            "reconnectToken" to reconnectToken
        )
        return SaveJsonCodec.writeJson(map)
    }

    fun encodeLobbyUpdate(
        token: String,
        name: String? = null,
        color: TokenColor? = null,
        isReady: Boolean? = null
    ): String {
        val map = linkedMapOf<String, Any?>(
            "type" to "LOBBY_UPDATE",
            "token" to token,
            "name" to name?.let { sanitizeName(it, "Player") },
            "color" to color?.name,
            "isReady" to isReady
        )
        return SaveJsonCodec.writeJson(map)
    }

    fun encodeAction(token: String, action: String, payload: Map<String, Any?> = emptyMap()): String {
        val map = linkedMapOf<String, Any?>(
            "type" to "ACTION",
            "token" to token,
            "action" to action,
            "payload" to payload
        )
        return SaveJsonCodec.writeJson(map)
    }

    fun encodeLeave(token: String): String = SaveJsonCodec.writeJson(
        linkedMapOf("type" to "LEAVE", "token" to token)
    )

    fun encodePing(): String = """{"type":"PING"}"""
    fun encodePong(): String = """{"type":"PONG"}"""

    // -------------------------------------------------------------------------
    // Host -> Client Messages
    // -------------------------------------------------------------------------

    fun encodeWelcome(seatId: Int, token: String, lobby: LanLobbySnapshot): String {
        val map = linkedMapOf<String, Any?>(
            "type" to "WELCOME",
            "seatId" to seatId,
            "token" to token,
            "lobby" to encodeLobbyMap(lobby)
        )
        return SaveJsonCodec.writeJson(map)
    }

    fun encodeReject(reason: String): String = SaveJsonCodec.writeJson(
        linkedMapOf("type" to "REJECT", "reason" to reason)
    )

    fun encodeHostClosed(reason: String): String = SaveJsonCodec.writeJson(
        linkedMapOf("type" to "HOST_CLOSED", "reason" to reason)
    )

    fun encodeLobbyState(lobby: LanLobbySnapshot): String = SaveJsonCodec.writeJson(
        linkedMapOf(
            "type" to "LOBBY_STATE",
            "lobby" to encodeLobbyMap(lobby)
        )
    )

    /**
     * Produces a privacy-masked authoritative match snapshot for [recipientSeatId].
     * Opponents' secret Dev/Progress cards and hidden draw decks are never transmitted.
     */
    fun maskStateForRecipient(state: AppUiState, recipientSeatId: Int): AppUiState {
        val isGameOver = state.phase == GamePhase.GAMEOVER
        val maskedPlayers = state.players.map { p ->
            if (p.id == recipientSeatId || isGameOver) {
                p
            } else {
                // Keep exact card & fish token counts while masking secret VP/Dev/Progress/Fish identities;
                // revealedVpProgressCards and Old Boot ownership remain face-up and visible to all players.
                p.copy(
                    dev = List(p.dev.size) { DevCardType.KNIGHT },
                    newDev = List(p.newDev.size) { DevCardType.KNIGHT },
                    progressCards = List(p.progressCards.size) { ProgressCardType.SMITH },
                    fishTokens = List(p.fishTokens.size) { 0 }
                )
            }
        }

        // Compute the recipient-specific pending modal so each phone only receives prompts meant for its seat
        val recipientModal: ActiveModal? = when {
            state.phase == GamePhase.GAMEOVER && state.activeModal is ActiveModal.Victory -> state.activeModal
            state.pendingHumanDiscards.containsKey(recipientSeatId) ->
                ActiveModal.DiscardSeven(state.pendingHumanDiscards[recipientSeatId] ?: 4)
            state.pendingHumanGoldPicks.containsKey(recipientSeatId) ->
                ActiveModal.GoldPicker(state.pendingHumanGoldPicks[recipientSeatId] ?: 1, "Gold Field Harvest")
            state.pendingHumanPillage.containsKey(recipientSeatId) ->
                ActiveModal.BarbarianPillage(state.pendingHumanPillage[recipientSeatId] ?: emptyList())
            state.pendingBarbarianDeckPicks.containsKey(recipientSeatId) ->
                state.pendingBarbarianDeckPicks[recipientSeatId]
            state.pendingProgressCardDiscards.containsKey(recipientSeatId) ->
                ActiveModal.ProgressCardOverflow(
                    newlyDrawnCard = state.pendingProgressCardDiscards[recipientSeatId],
                    isEndTurnCheck = false
                )
            state.activeHumanTradeOffer != null &&
                !state.activeHumanTradeOffer.isAiInitiated &&
                state.activeHumanTradeOffer.proposerId == recipientSeatId ->
                ActiveModal.TableTradeBoard(state.activeHumanTradeOffer)
            state.activeHumanTradeOffer != null &&
                state.activeHumanTradeOffer.responses[recipientSeatId] == HumanTradeDecision.PENDING ->
                ActiveModal.HumanTradeResponse(state.activeHumanTradeOffer, recipientSeatId)
            state.currentPlayer == recipientSeatId -> state.activeModal
            else -> null
        }

        // Only force interactive placement uiModes on the seat that is actually acting
        val recipientUiMode = when {
            state.pendingEarthquakePlayers.firstOrNull() == recipientSeatId -> UiMode.EARTHQUAKE_DAMAGE_ROAD
            state.currentPlayer == recipientSeatId -> state.uiMode
            else -> UiMode.IDLE
        }

        val maskedEventDeck = if (state.tradersConfig.enableEventCards) {
            val remainingBeforeNewYear = TradersRulesEngine.cardsRemainingBeforeNewYear(state.eventDeck)
            List(remainingBeforeNewYear) { EventCard("masked", 0, EventCardKind.CALM_HARVEST) } +
                TradersRulesEngine.NEW_YEAR_CARD
        } else {
            emptyList()
        }

        val maskedDevDeck = List(state.devDeck.size) { DevCardType.KNIGHT }
        val maskedProgressDecks = state.progressDecks.mapValues { (deck, cards) ->
            val placeholder = ProgressCardType.entries.firstOrNull { it.deck == deck } ?: ProgressCardType.SMITH
            List(cards.size) { placeholder }
        }

        return state.copy(
            players = maskedPlayers,
            devDeck = maskedDevDeck,
            progressDecks = maskedProgressDecks,
            eventDeck = maskedEventDeck,
            fishPool = List(state.fishPool.size) { 1 },
            activeModal = recipientModal,
            uiMode = recipientUiMode
        )
    }

    fun encodeMatchStateForSeat(
        state: AppUiState,
        recipientSeatId: Int,
        disconnectedSeats: Set<Int>
    ): String {
        val masked = maskStateForRecipient(state, recipientSeatId)
        val summary = SaveSlotSummary(
            slotId = "lan_sync",
            label = "LAN Match",
            isAutoSave = true,
            savedAtMillis = System.currentTimeMillis(),
            turnNumber = masked.turnNumber,
            phase = masked.phase,
            humanVp = 0,
            vpTarget = masked.vpTarget,
            playerCount = masked.players.size,
            difficulty = masked.activeAiDifficulty,
            currentPlayerName = masked.players.getOrNull(masked.currentPlayer)?.name ?: "Player",
            expansionMode = masked.board.expansionMode,
            seafarersScenario = masked.board.seafarersScenario,
            tradersConfig = masked.tradersConfig
        )
        val snapshotJson = SaveJsonCodec.encode(summary, masked)
        val winnerId = (masked.activeModal as? ActiveModal.Victory)?.winnerId
        val map = linkedMapOf<String, Any?>(
            "type" to "MATCH_STATE",
            "snapshot" to snapshotJson,
            "winnerId" to winnerId,
            "disconnectedSeats" to disconnectedSeats.toList()
        )
        return SaveJsonCodec.writeJson(map)
    }

    fun decodeMatchSnapshot(snapshotJson: String): SavedMatchPayload? = SaveJsonCodec.decode(snapshotJson)

    // -------------------------------------------------------------------------
    // Lobby Codec Helpers
    // -------------------------------------------------------------------------

    private fun encodeLobbyMap(lobby: LanLobbySnapshot): Map<String, Any?> = linkedMapOf(
        "hostName" to lobby.hostName,
        "expansionMode" to lobby.expansionMode.name,
        "seafarersScenario" to lobby.seafarersScenario.name,
        "playerCount" to lobby.playerCount,
        "vpTarget" to lobby.vpTarget,
        "aiDifficulty" to lobby.aiDifficulty.name,
        "aiSpeed" to lobby.aiSpeed.name,
        "turnTimerPreset" to lobby.turnTimerPreset.name,
        "tradersConfig" to linkedMapOf(
            "enableHarbormaster" to lobby.tradersConfig.enableHarbormaster,
            "enableEventCards" to lobby.tradersConfig.enableEventCards,
            "enableFishermen" to lobby.tradersConfig.enableFishermen,
            "enableFriendlyRobber" to lobby.tradersConfig.enableFriendlyRobber
        ),
        "randomizerConfig" to linkedMapOf(
            "randomizeHexes" to lobby.randomizerConfig.randomizeHexes,
            "randomizeNumbers" to lobby.randomizerConfig.randomizeNumbers,
            "randomizePorts" to lobby.randomizerConfig.randomizePorts,
            "preventAdjacentHotNumbers" to lobby.randomizerConfig.preventAdjacentHotNumbers
        ),
        "seats" to lobby.seats.map { s ->
            linkedMapOf(
                "seatIndex" to s.seatIndex,
                "name" to s.name,
                "isHuman" to s.isHuman,
                "tokenColor" to s.tokenColor.name,
                "peerId" to s.peerId,
                "isReady" to s.isReady,
                "isConnected" to s.isConnected
            )
        },
        "board" to linkedMapOf(
            "hexTerrains" to lobby.previewBoard.hexes.map { it.terrain.name },
            "hexNumbers" to lobby.previewBoard.hexes.map { it.number },
            "hexIsFog" to lobby.previewBoard.hexes.map { it.isFog },
            "harborTypes" to lobby.previewBoard.harbors.map { it.type.name },
            "harborEdgeIds" to lobby.previewBoard.harbors.map { it.edgeId },
            "fishingGroundEdgeIds" to lobby.previewBoard.fishingGrounds.map { it.edgeId },
            "fishingGroundNumbers" to lobby.previewBoard.fishingGrounds.map { it.number }
        )
    )

    @Suppress("UNCHECKED_CAST")
    fun decodeLobbyMap(obj: Map<String, Any?>?): LanLobbySnapshot? {
        if (obj == null) return null
        val exp = (obj["expansionMode"] as? String)?.let {
            runCatching { ExpansionMode.valueOf(it) }.getOrNull()
        } ?: ExpansionMode.BASE
        val scen = (obj["seafarersScenario"] as? String)?.let {
            runCatching { SeafarersScenario.valueOf(it) }.getOrNull()
        } ?: SeafarersScenario.NEW_SHORES
        val tradersObj = obj["tradersConfig"] as? Map<String, Any?> ?: emptyMap()
        val tradersCfg = TradersVariantConfig(
            enableHarbormaster = tradersObj["enableHarbormaster"] as? Boolean ?: false,
            enableEventCards = tradersObj["enableEventCards"] as? Boolean ?: false,
            enableFishermen = tradersObj["enableFishermen"] as? Boolean ?: false,
            enableFriendlyRobber = tradersObj["enableFriendlyRobber"] as? Boolean ?: false
        )
        val randObj = obj["randomizerConfig"] as? Map<String, Any?> ?: emptyMap()
        val randCfg = BoardRandomizerConfig(
            randomizeHexes = randObj["randomizeHexes"] as? Boolean ?: true,
            randomizeNumbers = randObj["randomizeNumbers"] as? Boolean ?: true,
            randomizePorts = randObj["randomizePorts"] as? Boolean ?: true,
            preventAdjacentHotNumbers = randObj["preventAdjacentHotNumbers"] as? Boolean ?: true
        )
        val seats = (obj["seats"] as? List<Any?>)?.mapIndexedNotNull { idx, raw ->
            val sObj = raw as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val seatIndex = (sObj["seatIndex"] as? Number)?.toInt() ?: idx
            SeatConfig(
                seatIndex = seatIndex,
                name = sanitizeName(sObj["name"] as? String, "Player ${seatIndex + 1}"),
                isHuman = sObj["isHuman"] as? Boolean ?: (seatIndex == 0),
                tokenColor = TokenColor.fromNameOrDefault(sObj["tokenColor"] as? String, seatIndex),
                peerId = sObj["peerId"] as? String,
                isReady = sObj["isReady"] as? Boolean ?: false,
                isConnected = sObj["isConnected"] as? Boolean ?: true
            )
        } ?: emptyList()

        val boardObj = obj["board"] as? Map<String, Any?> ?: return null
        val terrains = (boardObj["hexTerrains"] as? List<Any?>)?.mapNotNull {
            (it as? String)?.let { n -> runCatching { TerrainType.valueOf(n) }.getOrNull() }
        } ?: return null
        val numbers = (boardObj["hexNumbers"] as? List<Any?>)?.map { (it as? Number)?.toInt() } ?: return null
        val hexIsFog = (boardObj["hexIsFog"] as? List<Any?>)?.map { it as? Boolean ?: false }
        val harbors = (boardObj["harborTypes"] as? List<Any?>)?.mapNotNull {
            (it as? String)?.let { n -> runCatching { HarborType.valueOf(n) }.getOrNull() }
        } ?: return null
        val harborEdgeIds = (boardObj["harborEdgeIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
        val fgEdgeIds = (boardObj["fishingGroundEdgeIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
        val fgNumbers = (boardObj["fishingGroundNumbers"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }

        val previewBoard = BoardGenerator.buildBoardFromSavedLayout(
            terrains = terrains,
            numbers = numbers,
            portTypes = harbors,
            config = randCfg,
            expansionMode = exp,
            seafarersScenario = scen,
            hexIsFog = hexIsFog,
            harborEdgeIds = harborEdgeIds,
            tradersConfig = tradersCfg,
            fishingGroundEdgeIds = fgEdgeIds,
            fishingGroundNumbers = fgNumbers
        )

        return LanLobbySnapshot(
            hostName = sanitizeName(obj["hostName"] as? String, "Host"),
            expansionMode = exp,
            seafarersScenario = scen,
            playerCount = ((obj["playerCount"] as? Number)?.toInt() ?: seats.size).coerceIn(3, 4),
            vpTarget = (obj["vpTarget"] as? Number)?.toInt() ?: TradersRulesEngine.defaultVpTarget(exp, tradersCfg),
            aiDifficulty = (obj["aiDifficulty"] as? String)?.let {
                runCatching { AiDifficulty.valueOf(it) }.getOrNull()
            } ?: AiDifficulty.MEDIUM,
            aiSpeed = (obj["aiSpeed"] as? String)?.let {
                runCatching { AiSpeed.valueOf(it) }.getOrNull()
            } ?: AiSpeed.NORMAL,
            randomizerConfig = randCfg,
            seats = seats,
            previewBoard = previewBoard,
            tradersConfig = tradersCfg,
            turnTimerPreset = TurnTimerPreset.fromNameOrDefault(
                obj["turnTimerPreset"] as? String,
                TurnTimerPreset.NORMAL
            )
        )
    }
}
