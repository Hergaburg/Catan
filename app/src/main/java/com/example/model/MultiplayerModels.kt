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
    );

    val isLan: Boolean get() = this == LAN_HOST || this == LAN_CLIENT
    val isSetupLanTab: Boolean get() = this == LAN_HOST || this == LAN_CLIENT
    val isRemoteHost: Boolean get() = this == LAN_HOST
    val isRemoteClient: Boolean get() = this == LAN_CLIENT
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
    WILLING,
    COUNTER,
    ACCEPTED,
    DECLINED;

    val isWilling: Boolean
        get() = this == WILLING || this == ACCEPTED
}

data class HumanTradeOffer(
    val id: Int,
    val proposerId: Int,
    val give: Map<ResourceType, Int>,
    val want: Map<ResourceType, Int>,
    val targetPlayerIds: List<Int>,
    val responses: Map<Int, HumanTradeDecision> = targetPlayerIds.associateWith { HumanTradeDecision.PENDING },
    val giveComm: Map<CommodityType, Int> = emptyMap(),
    val wantComm: Map<CommodityType, Int> = emptyMap(),
    val aiProposals: Map<Int, RivalTradeProposal> = emptyMap(),
    val isAiInitiated: Boolean = false,
    val proclamation: String = "",
    val moodTag: String = "",
    val expiresAtMillis: Long? = null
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

val DEFAULT_AI_NAMES = listOf("You", "Freya", "Orin", "Lyra")

fun defaultSeatConfigs(count: Int, playMode: PlayMode): List<SeatConfig> {
    val safeCount = count.coerceIn(3, 4)
    return List(safeCount) { idx ->
        val isHuman = when (playMode) {
            PlayMode.SOLO -> idx == 0
            PlayMode.PASS_AND_PLAY -> idx <= 1
            PlayMode.LAN_HOST, PlayMode.LAN_CLIENT -> idx == 0
        }
        val defaultName = when {
            playMode == PlayMode.SOLO && idx == 0 -> "You"
            playMode == PlayMode.PASS_AND_PLAY && isHuman -> "Player ${idx + 1}"
            playMode.isLan && idx == 0 -> "Host"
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

