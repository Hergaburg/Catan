package com.example.model

import androidx.compose.ui.graphics.Color

/**
 * 10 handcrafted painted-wood player token colors (Classic 6 + Purple, Pink, Black, Teal).
 */
enum class TokenColor(
    val label: String,
    val color: Color,
    val dark: Color,
    val light: Color,
    val roof: Color,
    val outline: Color
) {
    RED(
        label = "Red",
        color = Color(0xFFFF2A3C),
        dark = Color(0xFF8C0D1A),
        light = Color(0xFFFFB3BC),
        roof = Color(0xFFC81426),
        outline = Color(0xFF231412)
    ),
    BLUE(
        label = "Blue",
        color = Color(0xFF1D8CF8),
        dark = Color(0xFF0A3A8A),
        light = Color(0xFFBAE0FF),
        roof = Color(0xFF115EC4),
        outline = Color(0xFF101B2D)
    ),
    ORANGE(
        label = "Orange",
        color = Color(0xFFFF7A00),
        dark = Color(0xFF8A3400),
        light = Color(0xFFFFD5A8),
        roof = Color(0xFFD65600),
        outline = Color(0xFF26150A)
    ),
    WHITE(
        label = "White",
        color = Color(0xFFF8FAFC),
        dark = Color(0xFF64748B),
        light = Color(0xFFFFFFFF),
        roof = Color(0xFFCBD5E1),
        outline = Color(0xFF1E293B)
    ),
    GREEN(
        label = "Green",
        color = Color(0xFF16A34A),
        dark = Color(0xFF0E5A2B),
        light = Color(0xFFA7F3C0),
        roof = Color(0xFF15803D),
        outline = Color(0xFF0E2416)
    ),
    BROWN(
        label = "Brown",
        color = Color(0xFF9A5B2C),
        dark = Color(0xFF4E2A12),
        light = Color(0xFFE6C2A3),
        roof = Color(0xFF73421E),
        outline = Color(0xFF1F120A)
    ),
    PURPLE(
        label = "Purple",
        color = Color(0xFF9333EA),
        dark = Color(0xFF4C1D95),
        light = Color(0xFFE4C4FF),
        roof = Color(0xFF7E22CE),
        outline = Color(0xFF1E0F33)
    ),
    PINK(
        label = "Pink",
        color = Color(0xFFEC4899),
        dark = Color(0xFF831843),
        light = Color(0xFFFBCFE8),
        roof = Color(0xFFDB2777),
        outline = Color(0xFF2A0E1C)
    ),
    BLACK(
        label = "Black",
        color = Color(0xFF27272A),
        dark = Color(0xFF09090B),
        light = Color(0xFFD4D4D8),
        roof = Color(0xFF3F3F46),
        outline = Color(0xFFD4D4D8)
    ),
    TEAL(
        label = "Teal",
        color = Color(0xFF14B8A6),
        dark = Color(0xFF115E59),
        light = Color(0xFF99F6E4),
        roof = Color(0xFF0D9488),
        outline = Color(0xFF0A2624)
    );

    fun toPalette(playerName: String = label): PlayerPalette = PlayerPalette(
        name = playerName,
        color = color,
        dark = dark,
        light = light,
        roof = roof,
        outline = outline
    )

    companion object {
        fun defaultForSeat(seatIndex: Int): TokenColor = when (seatIndex) {
            0 -> RED
            1 -> BLUE
            2 -> ORANGE
            3 -> WHITE
            else -> entries[seatIndex.mod(entries.size)]
        }

        fun fromNameOrDefault(name: String?, fallbackSeat: Int): TokenColor =
            name?.let { runCatching { valueOf(it) }.getOrNull() } ?: defaultForSeat(fallbackSeat)
    }
}

enum class PlayMode(
    val title: String,
    val subtitle: String,
    val glyph: AncientGlyph
) {
    SOLO(
        title = "Solo",
        subtitle = "Play against strategic AI rivals on one device",
        glyph = AncientGlyph.CROWN
    ),
    PASS_AND_PLAY(
        title = "Pass & Play",
        subtitle = "Share one phone with privacy handoffs and Human/AI mix",
        glyph = AncientGlyph.SETTLEMENT
    ),
    LAN_HOST(
        title = "Wi-Fi LAN",
        subtitle = "Play across phones on the same Wi-Fi network",
        glyph = AncientGlyph.COMPASS
    ),
    LAN_CLIENT(
        title = "Wi-Fi LAN",
        subtitle = "Joined a table over local Wi-Fi",
        glyph = AncientGlyph.COMPASS
    ),
    ONLINE_HOST(
        title = "Online",
        subtitle = "Play over any internet connection with room codes & lobbies",
        glyph = AncientGlyph.HARBOR_PORT
    ),
    ONLINE_CLIENT(
        title = "Online",
        subtitle = "Joined a cloud table over the internet",
        glyph = AncientGlyph.HARBOR_PORT
    );

    val isLan: Boolean get() = this == LAN_HOST || this == LAN_CLIENT
    val isSetupLanTab: Boolean get() = this == LAN_HOST || this == LAN_CLIENT
    val isOnline: Boolean get() = this == ONLINE_HOST || this == ONLINE_CLIENT
    val isSetupOnlineTab: Boolean get() = this == ONLINE_HOST || this == ONLINE_CLIENT
    val isRemoteHost: Boolean get() = this == LAN_HOST || this == ONLINE_HOST
    val isRemoteClient: Boolean get() = this == LAN_CLIENT || this == ONLINE_CLIENT
}

data class SeatConfig(
    val seatIndex: Int,
    val name: String,
    val isHuman: Boolean,
    val tokenColor: TokenColor,
    val peerId: String? = null,
    val isReady: Boolean = false,
    val isConnected: Boolean = true
)

data class PassAndPlayHandoff(
    val targetPlayerId: Int,
    val reason: String,
    val subtitle: String = "Tap below once the device is in your hands"
)

enum class HumanTradeDecision {
    PENDING,
    ACCEPTED,
    DECLINED
}

data class HumanTradeOffer(
    val id: Int,
    val proposerId: Int,
    val give: Map<ResourceType, Int>,
    val want: Map<ResourceType, Int>,
    val targetPlayerIds: List<Int>,
    val responses: Map<Int, HumanTradeDecision> = targetPlayerIds.associateWith { HumanTradeDecision.PENDING }
)

data class DiscoveredLanGame(
    val serviceName: String,
    val hostName: String,
    val hostAddress: String,
    val port: Int,
    val expansionLabel: String = "Base Catan",
    val humanCount: Int = 1,
    val maxPlayers: Int = 4
)

enum class LanStatus {
    IDLE,
    HOSTING,
    SCANNING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class LanSessionUiState(
    val status: LanStatus = LanStatus.IDLE,
    val hostIp: String = "",
    val hostPort: Int = 0,
    val localSeatId: Int = 0,
    val localPlayerName: String = "Player 1",
    val localPreferredColor: TokenColor = TokenColor.RED,
    val discoveredGames: List<DiscoveredLanGame> = emptyList(),
    val manualIpInput: String = "",
    val manualPortInput: String = "38421",
    val errorMessage: String? = null,
    val disconnectedSeatIds: Set<Int> = emptySet(),
    val statusNote: String = ""
)

// =============================================================================
// ONLINE CROSS-INTERNET MULTIPLAYER MODELS (FIREBASE FIRESTORE)
// =============================================================================

enum class OnlineSeatSlotMode(val label: String) {
    HUMAN("Player"),
    AI("AI Rival"),
    OPEN("Open"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): OnlineSeatSlotMode =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class OnlineRoomVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private");

    companion object {
        fun fromRaw(raw: String?): OnlineRoomVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class OnlineRoomStatus(val label: String) {
    LOBBY("Lobby"),
    ACTIVE("In Progress"),
    FINISHED("Finished");

    companion object {
        fun fromRaw(raw: String?): OnlineRoomStatus =
            entries.firstOrNull { it.name == raw } ?: LOBBY
    }
}

data class OnlineSeatInfo(
    val seatIndex: Int,
    val slotMode: OnlineSeatSlotMode,
    val uid: String = "",
    val name: String = "",
    val tokenColor: TokenColor = TokenColor.defaultForSeat(seatIndex),
    val ready: Boolean = false
)

data class OnlineRoomSummary(
    val roomCode: String,
    val hostUid: String,
    val hostName: String,
    val visibility: OnlineRoomVisibility,
    val status: OnlineRoomStatus,
    val expansionMode: ExpansionMode,
    val seafarersScenario: SeafarersScenario,
    val playerCount: Int,
    val vpTarget: Int,
    val aiDifficulty: AiDifficulty,
    val aiSpeed: AiSpeed,
    val randomizerConfig: BoardRandomizerConfig,
    val memberUids: List<String>,
    val seats: List<OnlineSeatInfo>,
    val previewBoard: GameBoard?,
    val turnNumber: Int = 0,
    val currentPlayer: Int = 0,
    val phase: GamePhase = GamePhase.SETUP,
    val winnerId: Int = -1,
    val stateVersion: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    val activeSeats: List<OnlineSeatInfo>
        get() = seats.filter { it.slotMode != OnlineSeatSlotMode.CLOSED }

    val openSeatCount: Int
        get() = seats.count { it.slotMode == OnlineSeatSlotMode.OPEN }

    val humanSeatCount: Int
        get() = seats.count { it.slotMode == OnlineSeatSlotMode.HUMAN }

    val canHostStartMatch: Boolean
        get() {
            val active = activeSeats
            if (active.size !in 3..4) return false
            if (active.any { it.slotMode == OnlineSeatSlotMode.OPEN }) return false
            return active.filter { it.slotMode == OnlineSeatSlotMode.HUMAN }.all { it.ready }
        }
}

data class OnlineActionItem(
    val id: String,
    val roomCode: String,
    val hostUid: String,
    val actorUid: String,
    val seatIndex: Int,
    val actionType: String,
    val payload: Map<String, Any?>,
    val processed: Boolean,
    val createdAtMillis: Long
)

enum class OnlineConnectionStatus {
    SIGNED_OUT,
    IDLE,
    CREATING,
    JOINING,
    IN_LOBBY,
    IN_MATCH,
    ERROR
}

data class OnlineSessionUiState(
    val authUid: String? = null,
    val authDisplayName: String? = null,
    val isSigningIn: Boolean = false,
    val authError: String? = null,
    val status: OnlineConnectionStatus = OnlineConnectionStatus.SIGNED_OUT,
    val activeRoomCode: String? = null,
    val activeRoom: OnlineRoomSummary? = null,
    val localSeatId: Int = 0,
    val preferredVisibility: OnlineRoomVisibility = OnlineRoomVisibility.PUBLIC,
    val joinCodeInput: String = "",
    val localPlayerName: String = "Player",
    val localPreferredColor: TokenColor = TokenColor.RED,
    val publicLobbies: List<OnlineRoomSummary> = emptyList(),
    val myActiveMatches: List<OnlineRoomSummary> = emptyList(),
    val isLoadingBrowser: Boolean = false,
    val errorMessage: String? = null,
    val statusNote: String = ""
) {
    val isSignedIn: Boolean get() = !authUid.isNullOrBlank()
}

val DEFAULT_AI_NAMES = listOf("You", "Freya", "Orin", "Lyra")

fun defaultSeatConfigs(count: Int, playMode: PlayMode): List<SeatConfig> {
    val safeCount = count.coerceIn(3, 4)
    return List(safeCount) { idx ->
        val isHuman = when (playMode) {
            PlayMode.SOLO -> idx == 0
            PlayMode.PASS_AND_PLAY -> idx <= 1
            PlayMode.LAN_HOST, PlayMode.LAN_CLIENT,
            PlayMode.ONLINE_HOST, PlayMode.ONLINE_CLIENT -> idx == 0
        }
        val defaultName = when {
            playMode == PlayMode.SOLO && idx == 0 -> "You"
            playMode == PlayMode.PASS_AND_PLAY && isHuman -> "Player ${idx + 1}"
            (playMode.isLan || playMode.isOnline) && idx == 0 -> "Host"
            else -> DEFAULT_AI_NAMES.getOrElse(idx) { "Rival ${idx + 1}" }
        }
        SeatConfig(
            seatIndex = idx,
            name = defaultName,
            isHuman = isHuman,
            tokenColor = TokenColor.defaultForSeat(idx),
            isReady = idx == 0 || !isHuman
        )
    }
}

fun defaultOnlineSeats(
    hostUid: String,
    hostName: String,
    hostColor: TokenColor,
    playerCount: Int
): List<OnlineSeatInfo> {
    val usedColors = mutableListOf(hostColor)
    fun pickNextColor(seatIdx: Int): TokenColor {
        val preferred = TokenColor.defaultForSeat(seatIdx)
        val chosen = if (preferred !in usedColors) preferred
        else TokenColor.entries.first { it !in usedColors }
        usedColors.add(chosen)
        return chosen
    }
    return List(4) { idx ->
        when {
            idx == 0 -> OnlineSeatInfo(
                seatIndex = 0,
                slotMode = OnlineSeatSlotMode.HUMAN,
                uid = hostUid,
                name = hostName,
                tokenColor = hostColor,
                ready = true
            )
            idx >= playerCount -> OnlineSeatInfo(
                seatIndex = idx,
                slotMode = OnlineSeatSlotMode.CLOSED,
                uid = "",
                name = "Closed",
                tokenColor = pickNextColor(idx),
                ready = true
            )
            else -> OnlineSeatInfo(
                seatIndex = idx,
                slotMode = OnlineSeatSlotMode.OPEN,
                uid = "",
                name = "Open Seat",
                tokenColor = pickNextColor(idx),
                ready = false
            )
        }
    }
}

