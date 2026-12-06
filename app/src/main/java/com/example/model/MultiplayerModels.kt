package com.example.model

import androidx.compose.ui.graphics.Color

/**
 * 6 classic Catan player token colors retuned into Gothic Dark Fantasy jewel & mineral enamels
 * so pieces stand out clearly on the dark oil-painted board without neon clash.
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
        color = Color(0xFFC82838),   // Blood Crimson Enamel
        dark = Color(0xFF6B121D),
        light = Color(0xFFE89AA3),
        roof = Color(0xFF981A28),
        outline = Color(0xFF1C0B0E)
    ),
    BLUE(
        label = "Blue",
        color = Color(0xFF3273B8),   // Sapphire Heraldic Steel
        dark = Color(0xFF173A66),
        light = Color(0xFFA8CBEB),
        roof = Color(0xFF23558C),
        outline = Color(0xFF0D1826)
    ),
    ORANGE(
        label = "Orange",
        color = Color(0xFFD97224),   // Burnished Copper-Amber
        dark = Color(0xFF75340C),
        light = Color(0xFFF2C69B),
        roof = Color(0xFFAA4E14),
        outline = Color(0xFF221208)
    ),
    WHITE(
        label = "White",
        color = Color(0xFFE5DAC4),   // Aged Bone Ivory
        dark = Color(0xFF706556),
        light = Color(0xFFF5EFE1),
        roof = Color(0xFFC7B89E),
        outline = Color(0xFF1C1714)
    ),
    GREEN(
        label = "Green",
        color = Color(0xFF2E8A57),   // Cathedral Emerald
        dark = Color(0xFF14472B),
        light = Color(0xFF9BD4B4),
        roof = Color(0xFF20663F),
        outline = Color(0xFF0B1E14)
    ),
    BROWN(
        label = "Brown",
        color = Color(0xFF9E6A42),   // Antiqued Burnished Bronze
        dark = Color(0xFF4D2F19),
        light = Color(0xFFDEC0A2),
        roof = Color(0xFF754B2B),
        outline = Color(0xFF1A100A)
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
            4 -> GREEN
            5 -> BROWN
            else -> entries[seatIndex.mod(entries.size)]
        }

        /**
         * Parses a stored color name, gracefully migrating removed legacy color names
         * (PURPLE, PINK, BLACK, TEAL) onto classic gothic equivalents.
         */
        fun fromNameOrNull(name: String?): TokenColor? {
            if (name.isNullOrBlank()) return null
            val normalized = name.trim().uppercase()
            return runCatching { valueOf(normalized) }.getOrNull() ?: when (normalized) {
                "PURPLE" -> BLUE
                "PINK" -> RED
                "BLACK" -> BROWN
                "TEAL" -> GREEN
                else -> null
            }
        }

        fun fromNameOrDefault(name: String?, fallbackSeat: Int): TokenColor =
            fromNameOrNull(name) ?: defaultForSeat(fallbackSeat)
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
    val statusNote: String = "",
    val reconnectHostIp: String = "",
    val reconnectHostPort: Int = 0,
    val reconnectToken: String? = null
) {
    val canRejoinSavedSession: Boolean
        get() = reconnectHostIp.isNotBlank() && reconnectHostPort in 1..65535 && !reconnectToken.isNullOrBlank()
}

enum class TurnTimerPreset(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val baseTurnSec: Int,
    val ckBonusTurnSec: Int,
    val setupPlacementSec: Int,
    val tradeResponseSec: Int,
    val quickDecisionSec: Int,
    val actionBonusSec: Int
) {
    OFF(
        label = "Off",
        shortLabel = "Off",
        subtitle = "No turn or decision clocks",
        baseTurnSec = 0,
        ckBonusTurnSec = 0,
        setupPlacementSec = 0,
        tradeResponseSec = 0,
        quickDecisionSec = 0,
        actionBonusSec = 0
    ),
    FAST(
        label = "Fast",
        shortLabel = "Fast",
        subtitle = "45s turn · 15s trade · 20s prompts (+8s/action)",
        baseTurnSec = 45,
        ckBonusTurnSec = 15,
        setupPlacementSec = 35,
        tradeResponseSec = 15,
        quickDecisionSec = 20,
        actionBonusSec = 8
    ),
    NORMAL(
        label = "Normal",
        shortLabel = "Normal",
        subtitle = "75s turn · 20s trade · 25s prompts (+10s/action)",
        baseTurnSec = 75,
        ckBonusTurnSec = 20,
        setupPlacementSec = 50,
        tradeResponseSec = 20,
        quickDecisionSec = 25,
        actionBonusSec = 10
    ),
    RELAXED(
        label = "Relaxed",
        shortLabel = "Relaxed",
        subtitle = "110s turn · 30s trade · 40s prompts (+15s/action)",
        baseTurnSec = 110,
        ckBonusTurnSec = 30,
        setupPlacementSec = 75,
        tradeResponseSec = 30,
        quickDecisionSec = 40,
        actionBonusSec = 15
    );

    val isEnabled: Boolean get() = this != OFF

    companion object {
        fun defaultForPlayMode(playMode: PlayMode): TurnTimerPreset = when (playMode) {
            PlayMode.LAN_HOST, PlayMode.LAN_CLIENT -> NORMAL
            PlayMode.PASS_AND_PLAY, PlayMode.SOLO -> OFF
        }

        fun fromNameOrDefault(name: String?, fallback: TurnTimerPreset = OFF): TurnTimerPreset =
            name?.let { runCatching { valueOf(it) }.getOrNull() } ?: fallback
    }
}

enum class TimerKind(val label: String) {
    SETUP("Setup"),
    TURN("Turn"),
    TRADE("Trade"),
    DECISION("Prompt")
}

data class TurnTimerState(
    val active: Boolean = false,
    val kind: TimerKind = TimerKind.TURN,
    val targetPlayerIds: Set<Int> = emptySet(),
    val remainingSec: Int = 0,
    val totalSec: Int = 0,
    val paused: Boolean = false,
    val contextLabel: String = "",
    val lastBonusEventId: Long = 0L,
    val lastBonusSec: Int = 0
) {
    val progress: Float
        get() = if (totalSec > 0) (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f) else 0f

    val isUrgent: Boolean
        get() = active && !paused && remainingSec in 1..10

    val isWarning: Boolean
        get() = active && !paused && remainingSec in 11..20

    fun formattedClock(): String {
        val clamped = remainingSec.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return if (mins > 0) "$mins:${secs.toString().padStart(2, '0')}" else "${secs}s"
    }
}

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

