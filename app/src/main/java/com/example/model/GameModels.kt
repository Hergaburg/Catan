package com.example.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

const val VIEW_W = 760f
const val VIEW_H = 700f
const val CX = 380f
const val CY = 350f
const val HEX_R = 54f

enum class ResourceType(
    val displayName: String,
    val shortCode: String,
    val gradTop: Color,
    val gradMid: Color,
    val gradBottom: Color,
    val borderColor: Color,
    val badgeBg: Color,
    val fillColor: Color
) {
    BRICK(
        displayName = "Brick",
        shortCode = "BRK",
        gradTop = Color(0xFF8C4128),
        gradMid = Color(0xFF6B2F1D),
        gradBottom = Color(0xFF3B180E),
        borderColor = Color(0xB3C2704D),
        badgeBg = Color(0xFF7D3822),
        fillColor = Color(0xFFB05A3B)
    ),
    LUMBER(
        displayName = "Lumber",
        shortCode = "LMB",
        gradTop = Color(0xFF28573E),
        gradMid = Color(0xFF1B3E2C),
        gradBottom = Color(0xFF0D2117),
        borderColor = Color(0xB34FA378),
        badgeBg = Color(0xFF214A35),
        fillColor = Color(0xFF3D8560)
    ),
    WOOL(
        displayName = "Wool",
        shortCode = "WOL",
        gradTop = Color(0xFF556E34),
        gradMid = Color(0xFF3B4F24),
        gradBottom = Color(0xFF1D2912),
        borderColor = Color(0xB39BB85C),
        badgeBg = Color(0xFF465E2A),
        fillColor = Color(0xFF84A14B)
    ),
    GRAIN(
        displayName = "Grain",
        shortCode = "GRN",
        gradTop = Color(0xFFA67B28),
        gradMid = Color(0xFF7A561A),
        gradBottom = Color(0xFF3D290A),
        borderColor = Color(0xCCD1A54B),
        badgeBg = Color(0xFF8C641F),
        fillColor = Color(0xFFC2953A)
    ),
    ORE(
        displayName = "Ore",
        shortCode = "ORE",
        gradTop = Color(0xFF56606E),
        gradMid = Color(0xFF38404D),
        gradBottom = Color(0xFF181D24),
        borderColor = Color(0xB39DA8B8),
        badgeBg = Color(0xFF46505E),
        fillColor = Color(0xFF8491A3)
    )
}

enum class TerrainType(val resource: ResourceType?) {
    FOREST(ResourceType.LUMBER),
    HILLS(ResourceType.BRICK),
    PASTURE(ResourceType.WOOL),
    FIELDS(ResourceType.GRAIN),
    MOUNTAINS(ResourceType.ORE),
    DESERT(null),
    LAKE(null),
    GOLD(null),
    SEA(null);

    val isWater: Boolean get() = this == SEA
    val isLand: Boolean get() = this != SEA
    val isRobberAllowed: Boolean get() = isLand && this != LAKE
    val producesResourceOrGold: Boolean get() = resource != null || this == GOLD
    val commodity: CommodityType?
        get() = when (this) {
            PASTURE -> CommodityType.CLOTH
            MOUNTAINS -> CommodityType.COIN
            FOREST -> CommodityType.PAPER
            else -> null
        }
    val displayName: String
        get() = when (this) {
            FOREST -> "Forest"
            HILLS -> "Hills"
            PASTURE -> "Pasture"
            FIELDS -> "Fields"
            MOUNTAINS -> "Mountains"
            DESERT -> "Desert"
            LAKE -> "Lake"
            GOLD -> "Gold River"
            SEA -> "Sea"
        }
}

enum class HarborType(val resource: ResourceType?) {
    ANY(null),
    BRICK(ResourceType.BRICK),
    LUMBER(ResourceType.LUMBER),
    WOOL(ResourceType.WOOL),
    GRAIN(ResourceType.GRAIN),
    ORE(ResourceType.ORE);

    val ratioLabel: String
        get() = if (resource == null) "3:1" else "2:1"

    val subLabel: String
        get() = resource?.displayName?.uppercase() ?: "?"

    val badgeFill: Color
        get() = resource?.badgeBg ?: Color(0xFF4A351E)
}

enum class BoardMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val glyph: AncientGlyph,
    val description: String
) {
    BALANCED(
        id = "balanced",
        title = "Balanced Random",
        subtitle = "No touching 6s & 8s",
        glyph = AncientGlyph.BALANCE_SCALES,
        description = "Shuffled terrain & tokens with no adjacent red 6s or 8s."
    ),
    SPIRAL(
        id = "spiral",
        title = "Spiral Numbers",
        subtitle = "Random tiles, A–R order",
        glyph = AncientGlyph.TOKEN_NUMBER,
        description = "Shuffled island tiles with classic A–R spiral number distribution."
    ),
    CLASSIC(
        id = "classic",
        title = "Classic Standard",
        subtitle = "Official beginner map",
        glyph = AncientGlyph.TEMPLE,
        description = "Official balanced beginner layout for classic opening strategy."
    ),
    PURE(
        id = "pure",
        title = "Pure Random",
        subtitle = "Unrestricted chaos",
        glyph = AncientGlyph.DICE,
        description = "Completely unrestricted random tiles, tokens, and harbors."
    );

    fun toConfig(): BoardRandomizerConfig = when (this) {
        BALANCED -> BoardRandomizerConfig(
            randomizeHexes = true,
            randomizeNumbers = true,
            randomizePorts = true,
            preventAdjacentHotNumbers = true
        )
        SPIRAL -> BoardRandomizerConfig(
            randomizeHexes = true,
            randomizeNumbers = false,
            randomizePorts = true,
            preventAdjacentHotNumbers = true
        )
        CLASSIC -> BoardRandomizerConfig(
            randomizeHexes = false,
            randomizeNumbers = false,
            randomizePorts = false,
            preventAdjacentHotNumbers = true
        )
        PURE -> BoardRandomizerConfig(
            randomizeHexes = true,
            randomizeNumbers = true,
            randomizePorts = true,
            preventAdjacentHotNumbers = false
        )
    }
}

data class BoardRandomizerConfig(
    val randomizeHexes: Boolean = true,
    val randomizeNumbers: Boolean = true,
    val randomizePorts: Boolean = true,
    val preventAdjacentHotNumbers: Boolean = true
) {
    val hasAnyRandomization: Boolean
        get() = randomizeHexes || randomizeNumbers || randomizePorts

    val matchedPreset: BoardMode?
        get() = when {
            randomizeHexes && randomizeNumbers && randomizePorts && preventAdjacentHotNumbers -> BoardMode.BALANCED
            randomizeHexes && !randomizeNumbers && randomizePorts -> BoardMode.SPIRAL
            !randomizeHexes && !randomizeNumbers && !randomizePorts -> BoardMode.CLASSIC
            randomizeHexes && randomizeNumbers && randomizePorts && !preventAdjacentHotNumbers -> BoardMode.PURE
            else -> null
        }

    fun describe(): String {
        matchedPreset?.let { return it.description }
        val randomParts = buildList {
            if (randomizeHexes) add("Hexes")
            if (randomizeNumbers) {
                add(if (preventAdjacentHotNumbers) "Balanced Numbers" else "Pure Numbers")
            }
            if (randomizePorts) add("Ports")
        }
        val classicParts = buildList {
            if (!randomizeHexes) add("Hexes")
            if (!randomizeNumbers) add("Spiral Numbers")
            if (!randomizePorts) add("Ports")
        }
        return "Random ${randomParts.joinToString(" & ")} • Classic ${classicParts.joinToString(" & ")}."
    }
}

enum class AiSpeed(val label: String, val subtitle: String, val multiplier: Float) {
    NORMAL("Normal", "Tabletop", 1.60f),
    FAST("Fast", "Brisk", 1.00f)
}

enum class AiDifficulty(
    val label: String,
    val title: String,
    val description: String
) {
    EASY(
        label = "Easy",
        title = "Relaxed Settlers",
        description = "Forgiving trades, casual placement, and lighter Robber pressure."
    ),
    MEDIUM(
        label = "Medium",
        title = "Balanced Rivals",
        description = "Solid placement, fair table trades, and classic Robber play."
    ),
    HARD(
        label = "Hard",
        title = "Shrewd Tacticians",
        description = "Complementary starts, tighter trades, smart cards, and leader blocking."
    ),
    MASTER(
        label = "Master",
        title = "Grandmasters",
        description = "Optimal synergy, ruthless diplomacy, 2-ply roads, and victory-line play."
    )
}

enum class DevCardType(
    val displayName: String,
    val glyph: AncientGlyph,
    val description: String
) {
    KNIGHT(
        displayName = "Knight",
        glyph = AncientGlyph.SWORD,
        description = "Move the Robber & steal 1 resource from an adjacent player."
    ),
    VP(
        displayName = "Victory Point",
        glyph = AncientGlyph.TEMPLE,
        description = "+1 secret Victory Point (counted automatically toward victory)."
    ),
    ROAD_BUILDING(
        displayName = "Road Building",
        glyph = AncientGlyph.ROAD,
        description = "Place 2 roads immediately at no resource cost."
    ),
    YEAR_OF_PLENTY(
        displayName = "Year of Plenty",
        glyph = AncientGlyph.WHEAT_PLENTY,
        description = "Take any 2 resources of your choice from the bank."
    ),
    MONOPOLY(
        displayName = "Monopoly",
        glyph = AncientGlyph.CROWN,
        description = "Name 1 resource; every opponent hands you all of that card."
    )
}

data class PointF2D(val x: Float, val y: Float)

data class HexTile(
    val id: Int,
    val q: Int,
    val r: Int,
    val cx: Float,
    val cy: Float,
    val corners: List<PointF2D>,
    val vertices: List<Int>,
    val edges: List<Int>,
    val neighbors: List<Int>,
    val terrain: TerrainType,
    val number: Int?,
    val islandId: Int = 1,
    val isFog: Boolean = false
) {
    val isVisibleLand: Boolean get() = !isFog && terrain.isLand
    val isVisibleWater: Boolean get() = !isFog && terrain.isWater
}

data class BoardVertex(
    val id: Int,
    val x: Float,
    val y: Float,
    val hexes: List<Int>,
    val edges: List<Int>,
    val neighbors: List<Int>,
    val port: HarborType?
)

data class BoardEdge(
    val id: Int,
    val v1: Int,
    val v2: Int,
    val hexes: List<Int>,
    val edgeTerrain: EdgeTerrain = EdgeTerrain.LAND
)

data class HarborAnchor(
    val edgeId: Int,
    val v1: Int,
    val v2: Int,
    val mx: Float,
    val my: Float,
    val dx: Float,
    val dy: Float,
    val type: HarborType
)

data class GameBoard(
    val hexes: List<HexTile>,
    val vertices: List<BoardVertex>,
    val edges: List<BoardEdge>,
    val harbors: List<HarborAnchor>,
    val coastLoop: List<PointF2D>,
    val desertHexId: Int,
    val mode: BoardMode? = BoardMode.BALANCED,
    val randomizerConfig: BoardRandomizerConfig = mode?.toConfig() ?: BoardRandomizerConfig(),
    val expansionMode: ExpansionMode = ExpansionMode.BASE,
    val seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
    val minX: Float = 0f,
    val maxX: Float = VIEW_W,
    val minY: Float = 0f,
    val maxY: Float = VIEW_H,
    val islandCoastLoops: List<List<PointF2D>> = if (coastLoop.isNotEmpty()) listOf(coastLoop) else emptyList(),
    val initialPirateHexId: Int? = null,
    val fishingGrounds: List<FishingGroundAnchor> = emptyList(),
    val tradersConfig: TradersVariantConfig = TradersVariantConfig()
)

enum class BuildingType {
    SETTLEMENT,
    CITY
}

data class Building(
    val owner: Int,
    val type: BuildingType
)

data class PlayerPalette(
    val name: String,
    val color: Color,
    val dark: Color,
    val light: Color,
    val roof: Color,
    val outline: Color = Color(0xFF1A1412)
)

val PLAYER_PALETTES = listOf(
    TokenColor.RED.toPalette("You"),
    TokenColor.BLUE.toPalette("Freya"),
    TokenColor.ORANGE.toPalette("Orin"),
    TokenColor.WHITE.toPalette("Lyra")
)

fun List<PlayerState>.paletteFor(pid: Int): PlayerPalette {
    val p = getOrNull(pid)
    return p?.palette ?: TokenColor.defaultForSeat(pid).toPalette(PLAYER_PALETTES.getOrNull(pid)?.name ?: "Player ${pid + 1}")
}

val PIPS = mapOf(
    2 to 1, 3 to 2, 4 to 3, 5 to 4, 6 to 5,
    8 to 5, 9 to 4, 10 to 3, 11 to 2, 12 to 1
)

val TOKEN_LETTER = mapOf(
    2 to "B", 3 to "D", 4 to "J", 5 to "A", 6 to "C",
    8 to "E", 9 to "G", 10 to "F", 11 to "I", 12 to "H"
)

val BUILD_COST_ROAD = mapOf(
    ResourceType.BRICK to 1,
    ResourceType.LUMBER to 1
)

val BUILD_COST_SETTLEMENT = mapOf(
    ResourceType.BRICK to 1,
    ResourceType.LUMBER to 1,
    ResourceType.WOOL to 1,
    ResourceType.GRAIN to 1
)

val BUILD_COST_CITY = mapOf(
    ResourceType.GRAIN to 2,
    ResourceType.ORE to 3
)

val BUILD_COST_DEV = mapOf(
    ResourceType.WOOL to 1,
    ResourceType.GRAIN to 1,
    ResourceType.ORE to 1
)

data class PlayerState(
    val id: Int,
    val name: String,
    val isHuman: Boolean,
    val tokenColor: TokenColor = TokenColor.defaultForSeat(id),
    val res: Map<ResourceType, Int> = ResourceType.entries.associateWith { 0 },
    val dev: List<DevCardType> = emptyList(),
    val newDev: List<DevCardType> = emptyList(),
    val knights: Int = 0,
    val roadsLeft: Int = 15,
    val shipsLeft: Int = 15,
    val settlementsLeft: Int = 5,
    val citiesLeft: Int = 4,
    val longestRoadLen: Int = 0,
    val commodities: Map<CommodityType, Int> = CommodityType.entries.associateWith { 0 },
    val cityImprovements: Map<CityImprovementTrack, Int> = CityImprovementTrack.entries.associateWith { 0 },
    val progressCards: List<ProgressCardType> = emptyList(),
    val revealedVpProgressCards: List<ProgressCardType> = emptyList(),
    val defenderVp: Int = 0,
    val foreignIslandVp: Int = 0,
    val claimedIslands: Set<Int> = emptySet(),
    val homeIslandId: Int? = null,
    val fishTokens: List<Int> = emptyList()
) {
    val palette: PlayerPalette
        get() = tokenColor.toPalette(name)

    val totalResources: Int
        get() = res.values.sum()

    val totalCommodities: Int
        get() = commodities.values.sum()

    val totalCards: Int
        get() = totalResources + totalCommodities

    val ordinaryProgressCards: List<ProgressCardType>
        get() = progressCards.filter { !it.isVictoryPoint }

    val allVpProgressCards: List<ProgressCardType>
        get() = revealedVpProgressCards + progressCards.filter { it.isVictoryPoint }
}

enum class GamePhase {
    SETUP,
    PLAY,
    GAMEOVER
}

enum class UiMode {
    IDLE,
    SETUP_SETTLEMENT,
    SETUP_ROAD,
    BUILD_SETTLEMENT,
    BUILD_ROAD,
    FREE_ROAD,
    BUILD_CITY,
    MOVE_ROBBER,
    BUILD_SHIP,
    MOVE_SHIP_SELECT,
    MOVE_SHIP_DEST,
    MOVE_ROBBER_OR_PIRATE,
    PLACE_KNIGHT,
    MOVE_KNIGHT_DEST,
    BUILD_CITY_WALL,
    PLACE_MERCHANT,
    INVENTOR_PICK_HEX_1,
    INVENTOR_PICK_HEX_2,
    DIPLOMAT_REMOVE_ROAD,
    INTRIGUE_REMOVE_KNIGHT,
    DESERTER_PICK_KNIGHT,
    EARTHQUAKE_DAMAGE_ROAD,
    REPAIR_DAMAGED_ROAD,
    FREE_SHIP_FISH
}

data class LogEntry(
    val turn: String,
    val msg: String,
    val glyph: AncientGlyph? = null
)

data class DiceRollRecord(
    val id: Long,
    val turnNumber: Int,
    val rollerId: Int,
    val die1: Int,
    val die2: Int,
    val eventDie: EventDieFace? = null
) {
    val sum: Int get() = die1 + die2
}

// Animation & FX data models
data class DiceOverlayState(
    val rollerName: String,
    val isHuman: Boolean,
    val die1: Int,
    val die2: Int,
    val isRolling: Boolean,
    val resultText: String,
    val isSeven: Boolean,
    val isHot: Boolean,
    val glyph: AncientGlyph = AncientGlyph.DICE,
    val eventDie: EventDieFace? = null,
    val cityGateMatchNote: String? = null
)

data class RolledHexHighlight(
    val hexIds: Set<Int>,
    val blockedHexIds: Set<Int>,
    val buildingVertexIds: Set<Int>
)

data class RobberFlightAnim(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val progress: Float = 0f,
    val id: Long = System.nanoTime(),
    val durationMs: Int = 720
)

data class RobberLandingShockwave(
    val hexId: Int,
    val cx: Float,
    val cy: Float,
    val id: Long = System.nanoTime(),
    val durationMs: Int = 680
)

enum class BoardPieceAnimKind {
    ROAD_DROP,
    SETTLEMENT_DROP,
    CITY_DROP,
    CITY_WALL_DROP,
    SHIP_DROP,
    SHIP_GLIDE,
    KNIGHT_DROP,
    KNIGHT_FLIP
}

data class BoardPieceAnim(
    val id: Long,
    val kind: BoardPieceAnimKind,
    val vertexId: Int? = null,
    val edgeId: Int? = null,
    val fromEdgeId: Int? = null,
    val ownerId: Int = 0,
    val createdAtMs: Long,
    val durationMs: Int = 320
)

data class DiscardFanAnim(
    val id: Long,
    val resources: List<ResourceType>,
    val durationMs: Int = 720
)

data class FlyingResourceCardAnim(
    val id: Long,
    val resource: ResourceType? = null,
    val commodity: CommodityType? = null,
    val fromSvgX: Float,
    val fromSvgY: Float,
    val targetPlayerId: Int,
    val durationMs: Int
)

data class FlyingStealCardAnim(
    val id: Long,
    val resource: ResourceType,
    val thiefId: Int,
    val victimId: Int,
    val showFace: Boolean,
    val durationMs: Int
)

data class CardDeltaPop(
    val id: Long,
    val resource: ResourceType,
    val delta: Int,
    val label: String,
    val isRobbed: Boolean = false
)

data class CommodityDeltaPop(
    val id: Long,
    val commodity: CommodityType,
    val delta: Int,
    val label: String,
    val isRobbed: Boolean = false
)

data class PlayerHarvestSummary(
    val playerId: Int,
    val playerName: String,
    val resources: Map<ResourceType, Int> = emptyMap(),
    val commodities: Map<CommodityType, Int> = emptyMap(),
    val goldPicks: Int = 0,
    val fishTokensDrawn: List<Int> = emptyList()
) {
    val totalCards: Int
        get() = resources.values.sum() + commodities.values.sum() + goldPicks + fishTokensDrawn.size
}

data class RollHarvestBannerState(
    val id: Long,
    val rollSum: Int,
    val die1: Int,
    val die2: Int,
    val eventDie: EventDieFace? = null,
    val eventNote: String? = null,
    val localPlayerId: Int,
    val localSummary: PlayerHarvestSummary?,
    val otherSummaries: List<PlayerHarvestSummary>,
    val blockedByRobber: Boolean = false,
    val aqueductReadyForLocal: Boolean = false
)

data class ProgressCardRevealState(
    val id: Long,
    val card: ProgressCardType,
    val eventDie: EventDieFace,
    val redDie: Int,
    val playerTrackLevel: Int,
    val rollerName: String,
    val rolledByLocal: Boolean,
    val holdsOverLimitAfterDraw: Boolean = false,
    val customHeaderLabel: String? = null,
    val customTriggerLabel: String? = null
)

data class OpponentCardAlertState(
    val id: Long,
    val actorId: Int,
    val actorName: String,
    val actorTokenColor: TokenColor,
    val cardTitle: String,
    val cardCategoryLabel: String,
    val cardGlyph: AncientGlyph,
    val cardDescription: String,
    val progressDeck: ProgressCardDeck? = null,
    val impactSummary: String,
    val lostResources: Map<ResourceType, Int> = emptyMap(),
    val lostCommodities: Map<CommodityType, Int> = emptyMap(),
    val gainedResources: Map<ResourceType, Int> = emptyMap(),
    val stolenProgressCard: ProgressCardType? = null,
    val boardImpactLabel: String? = null
)

enum class AwardType(
    val title: String,
    val glyph: AncientGlyph,
    val vpBonus: Int = 2
) {
    LONGEST_ROAD(
        title = "LONGEST ROAD",
        glyph = AncientGlyph.ROAD
    ),
    LARGEST_ARMY(
        title = "LARGEST ARMY",
        glyph = AncientGlyph.SWORD
    ),
    METROPOLIS(
        title = "METROPOLIS",
        glyph = AncientGlyph.METROPOLIS
    ),
    DEFENDER_OF_CATAN(
        title = "DEFENDER OF CATAN",
        glyph = AncientGlyph.SHIELD,
        vpBonus = 1
    ),
    FOREIGN_ISLAND(
        title = "ISLAND DISCOVERY",
        glyph = AncientGlyph.COMPASS
    ),
    HARBORMASTER(
        title = "HARBORMASTER",
        glyph = AncientGlyph.HARBOR_PORT
    )
}

data class AwardClaimAnim(
    val id: Long,
    val awardType: AwardType,
    val winnerId: Int,
    val winnerName: String,
    val isHuman: Boolean,
    val previousOwnerId: Int?,
    val previousOwnerName: String?,
    val metricValue: Int,
    val metricLabel: String,
    val durationMs: Int = 2500
)

data class HudVpDeltaPop(
    val id: Long,
    val playerId: Int,
    val deltaVp: Int,
    val label: String,
    val glyph: AncientGlyph? = null
)

// =========================================================================
// AI OPPONENT NAMES, PLAYSTYLES & OPEN-TABLE TRADE MODELS
// =========================================================================
val AI_NAME_POOL: List<String> = listOf(
    "Freya", "Orin", "Lyra", "Soren", "Nora",
    "Callum", "Maren", "Theo", "Clara", "Rowan",
    "Elena", "Marcus", "Tessa", "Julian", "Hannah",
    "Owen", "Iris", "Leo", "Astrid", "Gideon"
)

data class RivalPersona(
    val playerId: Int,
    val name: String,
    val title: String = "",
    val faction: String = "",
    val crestGlyph: AncientGlyph,
    val temperament: String,
    val strategicFocus: String,
    val preferredResources: List<ResourceType>
)

val RIVAL_PERSONAS: Map<Int, RivalPersona> = mapOf(
    1 to RivalPersona(
        playerId = 1,
        name = "Freya",
        title = "",
        faction = "",
        crestGlyph = AncientGlyph.HARBOR_PORT,
        temperament = "Measured • Patient",
        strategicFocus = "Cities, Ore & Coastal Harbors",
        preferredResources = listOf(ResourceType.ORE, ResourceType.GRAIN)
    ),
    2 to RivalPersona(
        playerId = 2,
        name = "Orin",
        title = "",
        faction = "",
        crestGlyph = AncientGlyph.SWORD,
        temperament = "Bold • Expansionist",
        strategicFocus = "Longest Road, Largest Army & Expansion",
        preferredResources = listOf(ResourceType.BRICK, ResourceType.LUMBER)
    ),
    3 to RivalPersona(
        playerId = 3,
        name = "Lyra",
        title = "",
        faction = "",
        crestGlyph = AncientGlyph.CROWN,
        temperament = "Shrewd • Mercantile",
        strategicFocus = "Development Cards, Grain & Trades",
        preferredResources = listOf(ResourceType.GRAIN, ResourceType.WOOL, ResourceType.ORE)
    )
)

enum class RivalTradeDecision {
    ACCEPT,
    COUNTER,
    REJECT
}

data class RivalTradeProposal(
    val rivalId: Int,
    val rivalName: String,
    val rivalTitle: String = "",
    val decision: RivalTradeDecision,
    val dialogue: String,
    val moodTag: String,
    val playerGives: Map<ResourceType, Int> = emptyMap(),
    val playerReceives: Map<ResourceType, Int> = emptyMap(),
    val playerGivesComm: Map<CommodityType, Int> = emptyMap(),
    val playerReceivesComm: Map<CommodityType, Int> = emptyMap()
)

data class TableTradeRoundResult(
    val proposedGives: Map<ResourceType, Int> = emptyMap(),
    val proposedReceives: Map<ResourceType, Int> = emptyMap(),
    val responses: List<RivalTradeProposal> = emptyList(),
    val proposedGivesComm: Map<CommodityType, Int> = emptyMap(),
    val proposedReceivesComm: Map<CommodityType, Int> = emptyMap()
)

sealed class RivalTradeStatus {
    data object Idle : RivalTradeStatus()
    data object Evaluating : RivalTradeStatus()
    data class TableEvaluated(val round: TableTradeRoundResult) : RivalTradeStatus()
}

enum class AiTableOfferPriority {
    CRITICAL_BUILD,
    ROUTINE_BUILD,
    SPECULATIVE
}

data class AiTurnTableOfferCandidate(
    val offers: Map<ResourceType, Int>,
    val requests: Map<ResourceType, Int>,
    val priority: AiTableOfferPriority,
    val goalLabel: String
)

data class AiTableTradeBroadcast(
    val id: Long,
    val proposerId: Int,
    val proposerName: String,
    val proposerTitle: String = "",
    val proposerOffers: Map<ResourceType, Int>,
    val proposerRequests: Map<ResourceType, Int>,
    val proclamation: String,
    val moodTag: String,
    val tableReactions: List<RivalTradeProposal>,
    val aiAcceptorId: Int? = null,
    val aiAcceptorName: String? = null,
    val priority: AiTableOfferPriority = AiTableOfferPriority.ROUTINE_BUILD,
    val goalLabel: String = "",
    val proposerOffersComm: Map<CommodityType, Int> = emptyMap(),
    val proposerRequestsComm: Map<CommodityType, Int> = emptyMap()
)

data class SaveSlotSummary(
    val slotId: String,
    val label: String,
    val isAutoSave: Boolean,
    val savedAtMillis: Long,
    val turnNumber: Int,
    val phase: GamePhase,
    val humanVp: Int,
    val vpTarget: Int,
    val playerCount: Int,
    val difficulty: AiDifficulty,
    val currentPlayerName: String,
    val expansionMode: ExpansionMode = ExpansionMode.BASE,
    val seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
    val tradersConfig: TradersVariantConfig = TradersVariantConfig()
)

sealed class ActiveModal {
    data class Trade(val preselectedGive: ResourceType? = null) : ActiveModal()
    data class AiTableTradeOffer(
        val broadcast: AiTableTradeBroadcast,
        val startInCounterMode: Boolean = false
    ) : ActiveModal()
    data class HumanTradeResponse(val offer: HumanTradeOffer, val responderId: Int) : ActiveModal()
    data class TableTradeBoard(val offer: HumanTradeOffer) : ActiveModal()
    data object DevCards : ActiveModal()
    data class YearOfPlenty(val picks: List<ResourceType> = emptyList()) : ActiveModal()
    data object Monopoly : ActiveModal()
    data class DiscardSeven(val mustDiscard: Int) : ActiveModal()
    data class StealPicker(val targets: List<Int>) : ActiveModal()
    data object Details : ActiveModal()
    data object VictoryPoints : ActiveModal()
    data object Rules : ActiveModal()
    data object Log : ActiveModal()
    data object Menu : ActiveModal()
    data object SaveLoad : ActiveModal()
    data class Victory(val winnerId: Int) : ActiveModal()
    // Expansion modals
    data class GoldPicker(
        val remainingPicks: Int,
        val reason: String = "Gold Field Harvest"
    ) : ActiveModal()
    data class CityImprovements(val initialTrack: CityImprovementTrack? = null) : ActiveModal()
    data class KnightActions(val focusedVertexId: Int? = null) : ActiveModal()
    data object ProgressCards : ActiveModal()
    data class ProgressCardOverflow(
        val newlyDrawnCard: ProgressCardType? = null,
        val isEndTurnCheck: Boolean = false
    ) : ActiveModal()
    data object AlchemistDice : ActiveModal()
    data object TradeMonopoly : ActiveModal()
    data object ResourceMonopoly : ActiveModal()
    data class BarbarianPillage(val cityVertices: List<Int>) : ActiveModal()
    data class BarbarianRewardDeckPicker(
        val knightStrength: Int,
        val barbarianStrength: Int,
        val tiedDefenderNames: String
    ) : ActiveModal()
    data class BarbarianReport(val title: String, val summary: String, val defended: Boolean) : ActiveModal()
    data class SpyPicker(val targetPlayerIds: List<Int>) : ActiveModal()
    data class MasterMerchantPicker(val targetPlayerIds: List<Int>) : ActiveModal()
    data class CommercialHarborPicker(val targetPlayerIds: List<Int>) : ActiveModal()
    // Traders & Barbarians variant modals
    data object FishMarket : ActiveModal()
    data class FishStealPicker(val targets: List<Int>) : ActiveModal()
    data object FishFreeRoadOrShipPicker : ActiveModal()
    data object FishProgressDeckPicker : ActiveModal()
    data object CareerStats : ActiveModal()
}

// =========================================================================
// MATCH TELEMETRY, BOARD INSPECTION & LOCAL CAREER STATS
// =========================================================================
data class PlayerMatchStats(
    val resourcesHarvested: Int = 0,
    val commoditiesHarvested: Int = 0,
    val robberBlockedCards: Int = 0,
    val cardsStolenByMe: Int = 0,
    val cardsStolenFromMe: Int = 0,
    val cardsDiscardedOnSeven: Int = 0,
    val tradesCompleted: Int = 0,
    val robberMoves: Int = 0,
    val devCardsPlayed: Int = 0
) {
    val totalHarvested: Int get() = resourcesHarvested + commoditiesHarvested
    val totalRobberLoss: Int get() = robberBlockedCards + cardsStolenFromMe + cardsDiscardedOnSeven
}

sealed class BoardInspectTarget {
    data class Hex(val hexId: Int) : BoardInspectTarget()
    data class Harbor(val edgeId: Int) : BoardInspectTarget()
}

data class MatchAwardHighlight(
    val title: String,
    val subtitle: String,
    val winnerName: String,
    val winnerId: Int?,
    val metricText: String,
    val glyph: AncientGlyph
)

data class MatchHistoryEntry(
    val timestampMillis: Long,
    val won: Boolean,
    val winnerName: String,
    val localVp: Int,
    val vpTarget: Int,
    val turns: Int,
    val expansionName: String,
    val playerCount: Int,
    val difficultyName: String
)

data class CareerStats(
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val totalVpEarned: Int = 0,
    val highestVpInMatch: Int = 0,
    val fastestWinTurns: Int? = null,
    val totalTurnsPlayed: Int = 0,
    val totalResourcesHarvested: Int = 0,
    val totalTradesCompleted: Int = 0,
    val totalRobberSteals: Int = 0,
    val longestRoadAwards: Int = 0,
    val largestArmyAwards: Int = 0,
    val winsByExpansion: Map<String, Int> = emptyMap(),
    val recentMatches: List<MatchHistoryEntry> = emptyList()
) {
    val winRatePercent: Int
        get() = if (matchesPlayed <= 0) 0 else ((matchesWon * 100 + matchesPlayed / 2) / matchesPlayed)

    val avgVp: Float
        get() = if (matchesPlayed <= 0) 0f else totalVpEarned.toFloat() / matchesPlayed.toFloat()
}





