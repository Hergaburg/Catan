package com.example.model

/**
 * Modular Traders & Barbarians variant toggles.
 * Independent boolean flags that compose cleanly across Base Game, Seafarers,
 * Cities & Knights, and Seafarers + C&K using purely local deterministic state.
 */
data class TradersVariantConfig(
    val enableHarbormaster: Boolean = false,
    val enableEventCards: Boolean = false,
    val enableFishermen: Boolean = false,
    val enableFriendlyRobber: Boolean = false
) {
    val anyEnabled: Boolean
        get() = enableHarbormaster || enableEventCards || enableFishermen || enableFriendlyRobber

    fun activeLabels(): List<String> = buildList {
        if (enableHarbormaster) add("Harbormaster")
        if (enableEventCards) add("Event Cards")
        if (enableFishermen) add("Fishermen")
        if (enableFriendlyRobber) add("Friendly Robber")
    }
}

/**
 * Coastal Fishing Ground medallion anchored along a non-harbor board perimeter edge.
 * Produces discrete Fish tokens when [number] (4, 5, 6, 8, 9, or 10) is rolled.
 */
data class FishingGroundAnchor(
    val edgeId: Int,
    val v1: Int,
    val v2: Int,
    val mx: Float,
    val my: Float,
    val dx: Float,
    val dy: Float,
    val number: Int
)

/**
 * Official Catan Event Card archetypes across the 36-card probability-matched deck
 * plus the New Year anti-counting reshuffle sentinel.
 */
enum class EventCardKind(
    val title: String,
    val subtitle: String,
    val glyph: AncientGlyph
) {
    NEW_YEAR(
        title = "New Year",
        subtitle = "Reshuffle all 36 Event Cards + New Year (bottom 5 untouched) and draw again.",
        glyph = AncientGlyph.EVENT_CARD
    ),
    CALM_HARVEST(
        title = "Calm Harvest",
        subtitle = "Peaceful skies across the island — resolve normal production for this number.",
        glyph = AncientGlyph.WHEAT_PLENTY
    ),
    ROBBER_ATTACK(
        title = "Robber Attacks!",
        subtitle = "Discard over hand limit, then move the Robber (or Pirate) and steal.",
        glyph = AncientGlyph.ROBBER
    ),
    PLENTIFUL_YEAR(
        title = "Plentiful Year",
        subtitle = "Before production, every player takes 1 resource of choice from the bank.",
        glyph = AncientGlyph.WHEAT_PLENTY
    ),
    EPIDEMIC(
        title = "Epidemic",
        subtitle = "Before production, cities yield only 1 resource (no double yield or commodity) this turn.",
        glyph = AncientGlyph.FLAME
    ),
    EARTHQUAKE(
        title = "Earthquake",
        subtitle = "Before production, each player with roads marks 1 road Damaged (blocks new roads until repaired for 1 Wood + 1 Brick).",
        glyph = AncientGlyph.EARTHQUAKE
    ),
    TOURNAMENT(
        title = "Tournament",
        subtitle = "Before production, player(s) with the most Knights (active knight strength in C&K) take 1 free resource.",
        glyph = AncientGlyph.SWORD
    ),
    CONFLICT(
        title = "Conflict",
        subtitle = "Before production, the single Knight leader (active knight strength in C&K) steals 1 random card from a rival.",
        glyph = AncientGlyph.HELMET
    ),
    TRADE_ADVANTAGE(
        title = "Trade Advantage",
        subtitle = "Before production, the Longest Road holder takes 1 random card from another player.",
        glyph = AncientGlyph.ROAD
    ),
    CALM_SEA(
        title = "Calm Sea",
        subtitle = "Before production, player(s) with the most Harbor Points take 1 free resource.",
        glyph = AncientGlyph.HARBOR_PORT
    ),
    ROBBER_FLEES(
        title = "Robber Flees",
        subtitle = "Before production, the Robber flees off the board so its hex produces normally.",
        glyph = AncientGlyph.SHIELD
    ),
    GOOD_NEIGHBORS(
        title = "Good Neighbors",
        subtitle = "Before production, each player with cards passes 1 card clockwise to the next player.",
        glyph = AncientGlyph.PLAYER_TRADE
    ),
    NEIGHBORLY_ASSISTANCE(
        title = "Neighborly Assistance",
        subtitle = "Before production, the leader(s) in visible VP give 1 card to the player(s) with the fewest visible VP.",
        glyph = AncientGlyph.BALANCE_SCALES
    )
}

data class EventCard(
    val id: String,
    val number: Int, // 0 for NEW_YEAR, 2..12 for the 36 deck cards
    val kind: EventCardKind
)

/**
 * Transient overlay banner shown when an Event Card flips at the start of a turn.
 */
data class EventCardOverlayState(
    val id: Long,
    val card: EventCard,
    val rollerName: String,
    val isHuman: Boolean,
    val newYearReshuffled: Boolean,
    val eventOutcomeNote: String,
    val eventDie: EventDieFace? = null,
    val redDie: Int? = null,
    val cardsRemainingBeforeNewYear: Int = 0
)

/**
 * Official Fishermen of Catan Fish Market spending actions.
 */
enum class FishActionType(
    val cost: Int,
    val title: String,
    val subtitle: String,
    val glyph: AncientGlyph
) {
    REMOVE_ROBBER(
        cost = 2,
        title = "Chase Robber",
        subtitle = "Remove the Robber from the board (no steal).",
        glyph = AncientGlyph.ROBBER
    ),
    STEAL_CARD(
        cost = 3,
        title = "Steal a Card",
        subtitle = "Steal 1 random resource or commodity from any opponent.",
        glyph = AncientGlyph.PLAYER_TRADE
    ),
    TAKE_BANK_RESOURCE(
        cost = 4,
        title = "Take Any Resource",
        subtitle = "Take 1 resource of your choice from the bank.",
        glyph = AncientGlyph.WHEAT_PLENTY
    ),
    FREE_ROAD_OR_SHIP(
        cost = 5,
        title = "Free Road / Ship",
        subtitle = "Build 1 free Road (or Ship in Seafarers).",
        glyph = AncientGlyph.ROAD
    ),
    FREE_DEV_OR_PROGRESS(
        cost = 7,
        title = "Free Card",
        subtitle = "Draw 1 free Development Card (or Progress Card in C&K).",
        glyph = AncientGlyph.CARDS
    )
}
