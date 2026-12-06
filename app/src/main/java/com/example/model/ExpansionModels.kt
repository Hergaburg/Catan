package com.example.model

import androidx.compose.ui.graphics.Color

enum class ExpansionMode(
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val defaultVp: Int,
    val hasSeafarers: Boolean,
    val hasCitiesAndKnights: Boolean,
    val glyph: AncientGlyph
) {
    BASE(
        title = "Base Catan",
        shortLabel = "Base",
        subtitle = "Classic 19-hex Catan island",
        defaultVp = 10,
        hasSeafarers = false,
        hasCitiesAndKnights = false,
        glyph = AncientGlyph.TEMPLE
    ),
    SEAFARERS(
        title = "Seafarers",
        shortLabel = "Seafarers",
        subtitle = "Ships, islands, gold & Pirate",
        defaultVp = 13,
        hasSeafarers = true,
        hasCitiesAndKnights = false,
        glyph = AncientGlyph.SHIP
    ),
    CITIES_AND_KNIGHTS(
        title = "Cities & Knights",
        shortLabel = "Cities & Knights",
        subtitle = "Commodities, knights & Barbarians",
        defaultVp = 13,
        hasSeafarers = false,
        hasCitiesAndKnights = true,
        glyph = AncientGlyph.HELMET
    ),
    SEAFARERS_CITIES_AND_KNIGHTS(
        title = "Seafarers + C&K",
        shortLabel = "Seafarers + C&K",
        subtitle = "Full archipelago & Barbarian campaign",
        defaultVp = 14,
        hasSeafarers = true,
        hasCitiesAndKnights = true,
        glyph = AncientGlyph.METROPOLIS
    )
}

enum class SeafarersScenario(
    val title: String,
    val subtitle: String,
    val glyph: AncientGlyph
) {
    NEW_SHORES(
        title = "Heading for New Shores",
        subtitle = "Mainland + offshore gold islands (+2 VP per foreign island)",
        glyph = AncientGlyph.COMPASS
    ),
    FOUR_ISLANDS(
        title = "The Four Islands",
        subtitle = "Four balanced islands separated by navigable open straits",
        glyph = AncientGlyph.ISLAND
    ),
    FOG_ISLANDS(
        title = "The Fog Islands",
        subtitle = "Sail into uncharted fog to reveal tiles & claim bonus resources",
        glyph = AncientGlyph.SHIP
    ),
    THROUGH_THE_DESERT(
        title = "Through the Desert",
        subtitle = "Cross the 3-hex desert barrier or sail to rich outer islands",
        glyph = AncientGlyph.TRADE_SHIP
    ),
    FORGOTTEN_TRIBE(
        title = "The Forgotten Tribe",
        subtitle = "Central mainland ringed by sanctuary islets with gold & harbors",
        glyph = AncientGlyph.HARBOR_PORT
    ),
    NEW_WORLD(
        title = "New World",
        subtitle = "Randomized archipelago with fresh islands & sea lanes every roll",
        glyph = AncientGlyph.DICE
    )
}

enum class EdgeTerrain {
    LAND,
    COASTAL,
    SEA
}

data class ShipPiece(
    val owner: Int,
    val builtTurn: Int
)

enum class CommodityType(
    val displayName: String,
    val shortCode: String,
    val sourceTerrain: TerrainType,
    val accentColor: Color,
    val bgColor: Color,
    val glyph: AncientGlyph
) {
    CLOTH(
        displayName = "Cloth",
        shortCode = "CLT",
        sourceTerrain = TerrainType.PASTURE,
        accentColor = Color(0xFFEAB308),
        bgColor = Color(0xFF422006),
        glyph = AncientGlyph.CLOTH
    ),
    COIN(
        displayName = "Coin",
        shortCode = "COI",
        sourceTerrain = TerrainType.MOUNTAINS,
        accentColor = Color(0xFF38BDF8),
        bgColor = Color(0xFF0C2D48),
        glyph = AncientGlyph.GOLD_COIN
    ),
    PAPER(
        displayName = "Paper",
        shortCode = "PAP",
        sourceTerrain = TerrainType.FOREST,
        accentColor = Color(0xFF34D399),
        bgColor = Color(0xFF063729),
        glyph = AncientGlyph.PAPER
    );

    fun improvementTrack(): CityImprovementTrack = when (this) {
        CLOTH -> CityImprovementTrack.TRADE
        COIN -> CityImprovementTrack.POLITICS
        PAPER -> CityImprovementTrack.SCIENCE
    }
}

data class CityImprovementTierInfo(
    val level: Int,
    val title: String,
    val redDieMax: Int,
    val specialBadge: String? = null,
    val summary: String
) {
    val redDieRangeLabel: String
        get() = "Red 1–$redDieMax"
}

enum class CityImprovementTrack(
    val displayName: String,
    val shortCode: String,
    val commodity: CommodityType,
    val commoditySourceDesc: String,
    val accentColor: Color,
    val lv3PowerName: String,
    val lv3PowerDesc: String,
    val glyph: AncientGlyph,
    val tiers: List<CityImprovementTierInfo>
) {
    TRADE(
        displayName = "Trade",
        shortCode = "TRD",
        commodity = CommodityType.CLOTH,
        commoditySourceDesc = "Cities on Pasture produce 1 Wool + 1 Cloth.",
        accentColor = Color(0xFFEAB308),
        lv3PowerName = "Merchant Fleet",
        lv3PowerDesc = "Trade any commodity with the bank at 2:1.",
        glyph = AncientGlyph.TRADE_SHIP,
        tiers = listOf(
            CityImprovementTierInfo(
                level = 1,
                title = "Market",
                redDieMax = 2,
                summary = "Draw a Trade Progress Card on Trade Gate with Red Die 1–2."
            ),
            CityImprovementTierInfo(
                level = 2,
                title = "Trading House",
                redDieMax = 3,
                summary = "Expands Trade Gate Progress Card draws to Red Die 1–3."
            ),
            CityImprovementTierInfo(
                level = 3,
                title = "Merchant Guild",
                redDieMax = 4,
                specialBadge = "Merchant Fleet",
                summary = "Unlocks Merchant Fleet: trade any Commodity with the bank at 2:1."
            ),
            CityImprovementTierInfo(
                level = 4,
                title = "Bank",
                redDieMax = 5,
                specialBadge = "Metropolis +2 VP",
                summary = "First to Lv 4 claims the Trade Metropolis (+2 VP & immune to Barbarian pillage)."
            ),
            CityImprovementTierInfo(
                level = 5,
                title = "Great Exchange",
                redDieMax = 6,
                specialBadge = "Max • Steal Metro",
                summary = "Draws on every Trade Gate roll (1–6) and overtakes a rival's Lv 4 Trade Metropolis."
            )
        )
    ),
    POLITICS(
        displayName = "Politics",
        shortCode = "POL",
        commodity = CommodityType.COIN,
        commoditySourceDesc = "Cities on Mountains produce 1 Ore + 1 Coin.",
        accentColor = Color(0xFF38BDF8),
        lv3PowerName = "Mighty Knights",
        lv3PowerDesc = "Promote Strong Knights to Strength-3 Mighty Knights.",
        glyph = AncientGlyph.POLITICS_PILLAR,
        tiers = listOf(
            CityImprovementTierInfo(
                level = 1,
                title = "Town Hall",
                redDieMax = 2,
                summary = "Draw a Politics Progress Card on Politics Gate with Red Die 1–2."
            ),
            CityImprovementTierInfo(
                level = 2,
                title = "Church",
                redDieMax = 3,
                summary = "Expands Politics Gate Progress Card draws to Red Die 1–3."
            ),
            CityImprovementTierInfo(
                level = 3,
                title = "Fortress",
                redDieMax = 4,
                specialBadge = "Mighty Knights",
                summary = "Unlocks Mighty Knights: promote Strong Knights to Strength-3 defenders."
            ),
            CityImprovementTierInfo(
                level = 4,
                title = "Cathedral",
                redDieMax = 5,
                specialBadge = "Metropolis +2 VP",
                summary = "First to Lv 4 claims the Politics Metropolis (+2 VP & immune to Barbarian pillage)."
            ),
            CityImprovementTierInfo(
                level = 5,
                title = "High Council",
                redDieMax = 6,
                specialBadge = "Max • Steal Metro",
                summary = "Draws on every Politics Gate roll (1–6) and overtakes a rival's Lv 4 Politics Metropolis."
            )
        )
    ),
    SCIENCE(
        displayName = "Science",
        shortCode = "SCI",
        commodity = CommodityType.PAPER,
        commoditySourceDesc = "Cities on Forest produce 1 Lumber + 1 Paper.",
        accentColor = Color(0xFF34D399),
        lv3PowerName = "Aqueduct",
        lv3PowerDesc = "Gain 1 chosen resource whenever a non-7 roll gives you nothing.",
        glyph = AncientGlyph.SCIENCE_GEAR,
        tiers = listOf(
            CityImprovementTierInfo(
                level = 1,
                title = "Abbey",
                redDieMax = 2,
                summary = "Draw a Science Progress Card on Science Gate with Red Die 1–2."
            ),
            CityImprovementTierInfo(
                level = 2,
                title = "Library",
                redDieMax = 3,
                summary = "Expands Science Gate Progress Card draws to Red Die 1–3."
            ),
            CityImprovementTierInfo(
                level = 3,
                title = "Aqueduct",
                redDieMax = 4,
                specialBadge = "Aqueduct",
                summary = "Unlocks Aqueduct: pick 1 free resource whenever a non-7 roll gives you nothing."
            ),
            CityImprovementTierInfo(
                level = 4,
                title = "Theater",
                redDieMax = 5,
                specialBadge = "Metropolis +2 VP",
                summary = "First to Lv 4 claims the Science Metropolis (+2 VP & immune to Barbarian pillage)."
            ),
            CityImprovementTierInfo(
                level = 5,
                title = "University",
                redDieMax = 6,
                specialBadge = "Max • Steal Metro",
                summary = "Draws on every Science Gate roll (1–6) and overtakes a rival's Lv 4 Science Metropolis."
            )
        )
    );

    fun tierInfo(level: Int): CityImprovementTierInfo? = tiers.firstOrNull { it.level == level }

    fun currentTitle(level: Int): String = tierInfo(level)?.title ?: "Unimproved"
}

enum class EventDieFace(
    val displayName: String,
    val shortLabel: String,
    val accentColor: Color,
    val track: CityImprovementTrack?,
    val glyph: AncientGlyph
) {
    BARBARIAN_SHIP(
        displayName = "Barbarian Ship",
        shortLabel = "BARB",
        accentColor = Color(0xFFFB7185),
        track = null,
        glyph = AncientGlyph.BARBARIAN
    ),
    TRADE_GATE(
        displayName = "Trade Gate",
        shortLabel = "TRD",
        accentColor = Color(0xFFEAB308),
        track = CityImprovementTrack.TRADE,
        glyph = AncientGlyph.TRADE_SHIP
    ),
    POLITICS_GATE(
        displayName = "Politics Gate",
        shortLabel = "POL",
        accentColor = Color(0xFF38BDF8),
        track = CityImprovementTrack.POLITICS,
        glyph = AncientGlyph.POLITICS_PILLAR
    ),
    SCIENCE_GATE(
        displayName = "Science Gate",
        shortLabel = "SCI",
        accentColor = Color(0xFF34D399),
        track = CityImprovementTrack.SCIENCE,
        glyph = AncientGlyph.SCIENCE_GEAR
    )
}

data class KnightPiece(
    val owner: Int,
    val strength: Int = 1, // 1 = Basic, 2 = Strong, 3 = Mighty
    val isActive: Boolean = false,
    val builtTurn: Int = 1,
    val actedTurn: Int = -1,
    val activatedTurn: Int = -1,
    val promotedTurn: Int = -1
) {
    val tierName: String
        get() = when (strength) {
            1 -> "Basic"
            2 -> "Strong"
            else -> "Mighty"
        }

    fun isActivatedThisTurn(turnNumber: Int): Boolean = activatedTurn == turnNumber

    fun hasActedThisTurn(turnNumber: Int): Boolean = actedTurn == turnNumber

    fun wasPromotedThisTurn(turnNumber: Int): Boolean = promotedTurn == turnNumber

    /**
     * Official C&K rule: A knight may perform an action (move, displace, or chase the robber)
     * only if it is currently active, was NOT activated on the current turn, and has NOT
     * already performed a knight action on the current turn.
     */
    fun canPerformAction(turnNumber: Int): Boolean =
        isActive && activatedTurn != turnNumber && actedTurn != turnNumber
}

data class MetropolisClaim(
    val track: CityImprovementTrack,
    val ownerId: Int,
    val vertexId: Int
)

data class MerchantPiece(
    val ownerId: Int,
    val hexId: Int
)

enum class ProgressCardDeck(
    val displayName: String,
    val accentColor: Color,
    val bgColor: Color,
    val track: CityImprovementTrack
) {
    TRADE(
        displayName = "Trade",
        accentColor = Color(0xFFEAB308),
        bgColor = Color(0xFF3B2606),
        track = CityImprovementTrack.TRADE
    ),
    POLITICS(
        displayName = "Politics",
        accentColor = Color(0xFF38BDF8),
        bgColor = Color(0xFF0A2842),
        track = CityImprovementTrack.POLITICS
    ),
    SCIENCE(
        displayName = "Science",
        accentColor = Color(0xFF34D399),
        bgColor = Color(0xFF063326),
        track = CityImprovementTrack.SCIENCE
    )
}

enum class ProgressCardType(
    val deck: ProgressCardDeck,
    val displayName: String,
    val glyph: AncientGlyph,
    val description: String,
    val isVictoryPoint: Boolean = false
) {
    // Trade Deck (Yellow/Gold)
    COMMERCIAL_HARBOR(
        deck = ProgressCardDeck.TRADE,
        displayName = "Commercial Harbor",
        glyph = AncientGlyph.HARBOR_PORT,
        description = "Give an opponent 1 resource and claim 1 of their commodities."
    ),
    MASTER_MERCHANT(
        deck = ProgressCardDeck.TRADE,
        displayName = "Master Merchant",
        glyph = AncientGlyph.BALANCE_SCALES,
        description = "Steal up to 2 cards from a rival with more Victory Points than you."
    ),
    MERCHANT(
        deck = ProgressCardDeck.TRADE,
        displayName = "Merchant",
        glyph = AncientGlyph.TRADE_SHIP,
        description = "Place the Merchant on an adjacent land hex for 2:1 trades and +1 VP."
    ),
    RESOURCE_MONOPOLY(
        deck = ProgressCardDeck.TRADE,
        displayName = "Resource Monopoly",
        glyph = AncientGlyph.WHEAT_PLENTY,
        description = "Name a resource; each rival hands you up to 2 of that resource."
    ),
    TRADE_MONOPOLY(
        deck = ProgressCardDeck.TRADE,
        displayName = "Trade Monopoly",
        glyph = AncientGlyph.GOLD_COIN,
        description = "Name a commodity; each rival hands you 1 of that commodity."
    ),

    // Politics Deck (Blue)
    BISHOP(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Bishop",
        glyph = AncientGlyph.ROBBER,
        description = "Move the Robber and steal 1 card from every rival adjacent to that hex."
    ),
    DESERTER(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Deserter",
        glyph = AncientGlyph.HELMET,
        description = "Remove an opponent's Knight and place a matching Knight for free."
    ),
    DIPLOMAT(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Diplomat",
        glyph = AncientGlyph.ROAD,
        description = "Remove an open-ended road on the map; if yours, place a free road."
    ),
    INTRIGUE(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Intrigue",
        glyph = AncientGlyph.SWORD,
        description = "Displace a rival Knight adjacent to your roads."
    ),
    SABOTEUR(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Saboteur",
        glyph = AncientGlyph.FLAME,
        description = "Every rival with equal or higher VP discards half their hand."
    ),
    SPY(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Spy",
        glyph = AncientGlyph.SCROLL,
        description = "Steal 1 Progress Card from an opponent."
    ),
    WARLORD(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Warlord",
        glyph = AncientGlyph.SHIELD,
        description = "Activate all of your Knights on the island for free."
    ),
    CONSTITUTION(
        deck = ProgressCardDeck.POLITICS,
        displayName = "Constitution",
        glyph = AncientGlyph.CROWN,
        description = "+1 Victory Point (counted immediately toward victory).",
        isVictoryPoint = true
    ),

    // Science Deck (Emerald)
    ALCHEMIST(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Alchemist",
        glyph = AncientGlyph.DICE,
        description = "Before rolling, choose the exact result of both production dice."
    ),
    CRANE(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Crane",
        glyph = AncientGlyph.SCIENCE_GEAR,
        description = "Your next City Improvement this turn costs 1 fewer commodity."
    ),
    ENGINEER(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Engineer",
        glyph = AncientGlyph.CITY_WALL,
        description = "Build 1 City Wall on any unwalled City for free."
    ),
    INVENTOR(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Inventor",
        glyph = AncientGlyph.TOKEN_NUMBER,
        description = "Swap two number tokens (excluding 2, 6, 8, and 12)."
    ),
    IRRIGATION(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Irrigation",
        glyph = AncientGlyph.WHEAT_PLENTY,
        description = "Gain 2 Grain for each Fields hex bordering your settlements or cities."
    ),
    MEDICINE(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Medicine",
        glyph = AncientGlyph.CITY,
        description = "Your next City upgrade this turn costs 2 Ore + 1 Grain."
    ),
    MINING(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Mining",
        glyph = AncientGlyph.ISLAND,
        description = "Gain 2 Ore for each Mountains hex bordering your settlements or cities."
    ),
    PRINTER(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Printer",
        glyph = AncientGlyph.ALMANAC,
        description = "+1 Victory Point (counted immediately toward victory).",
        isVictoryPoint = true
    ),
    ROAD_BUILDING(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Road Building",
        glyph = AncientGlyph.ROAD,
        description = "Place 2 roads or ships immediately at no resource cost."
    ),
    SMITH(
        deck = ProgressCardDeck.SCIENCE,
        displayName = "Smith",
        glyph = AncientGlyph.HELMET,
        description = "Promote up to 2 of your Knights one level for free."
    )
}

data class PendingGoldPick(
    val playerId: Int,
    val remainingPicks: Int,
    val reason: String = "Gold Field Harvest"
)

val BUILD_COST_SHIP = mapOf(
    ResourceType.WOOL to 1,
    ResourceType.LUMBER to 1
)

val BUILD_COST_KNIGHT = mapOf(
    ResourceType.WOOL to 1,
    ResourceType.ORE to 1
)

val BUILD_COST_ACTIVATE_KNIGHT = mapOf(
    ResourceType.GRAIN to 1
)

val BUILD_COST_CITY_WALL = mapOf(
    ResourceType.BRICK to 2
)

val BUILD_COST_CITY_MEDICINE = mapOf(
    ResourceType.GRAIN to 1,
    ResourceType.ORE to 2
)
