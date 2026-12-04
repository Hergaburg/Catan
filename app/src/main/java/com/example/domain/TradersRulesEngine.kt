package com.example.domain

import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.EventCard
import com.example.model.EventCardKind
import com.example.model.ExpansionMode
import com.example.model.GameBoard
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.ShipPiece
import com.example.model.TerrainType
import com.example.model.TradersVariantConfig
import kotlin.random.Random

/**
 * Pure deterministic rules engine for the three modular Traders & Barbarians variants:
 * 1. Harbormaster (+1 VP target, 1 pt settlement / 2 pt city on harbor, 3+ to claim, strict > to transfer, C&K pillage recalc)
 * 2. Catan Event Cards (36-card 2d6 deck + New Year above bottom 5, event-first resolution, C&K knight strength, Earthquake damaged roads)
 * 3. Fishermen of Catan (Lake 2/3/11/12 + 6 Fishing Grounds 4/5/6/8/9/10, discrete 30-token pool, 7-cap, manual no-change spend, Old Boot +1 required VP)
 */
object TradersRulesEngine {

    // =========================================================================
    // 1. HARBORMASTER
    // =========================================================================

    const val HARBORMASTER_MIN_POINTS = 3
    const val HARBORMASTER_VP = 2

    /**
     * Returns the default VP target for [mode] adjusted by +1 when Harbormaster is enabled.
     */
    fun defaultVpTarget(mode: ExpansionMode, config: TradersVariantConfig): Int {
        return mode.defaultVp + if (config.enableHarbormaster) 1 else 0
    }

    /**
     * Counts Harbor Points for [pid]:
     * - 1 Harbor Point per Settlement on a harbor intersection
     * - 2 Harbor Points per City (including Metropolises) on a harbor intersection
     */
    fun computeHarborPoints(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Int {
        var pts = 0
        buildings.forEach { (vid, b) ->
            if (b.owner == pid && board.vertices.getOrNull(vid)?.port != null) {
                pts += if (b.type == BuildingType.CITY) 2 else 1
            }
        }
        return pts
    }

    /**
     * Evaluates Harbormaster ownership after any build, upgrade, or C&K Barbarian pillage.
     * Rules:
     * - Requires at least 3 Harbor Points to claim.
     * - Challenger must have STRICTLY MORE (>) Harbor Points than current holder — never transfers on a tie.
     * - If a pillaged city drops the current holder below 3 Harbor Points or behind another player,
     *   reassigns to the unique player with the highest 3+ Harbor Points (or returns to bank = null if tied or none has 3+).
     */
    fun evaluateHarbormasterOwner(
        currentOwner: Int?,
        board: GameBoard,
        buildings: Map<Int, Building>,
        playerCount: Int
    ): Int? {
        if (playerCount <= 0) return null
        val points = IntArray(playerCount) { pid -> computeHarborPoints(pid, board, buildings) }

        if (currentOwner != null && currentOwner in 0 until playerCount) {
            val holderPts = points[currentOwner]
            val maxOtherPts = (0 until playerCount)
                .filter { it != currentOwner }
                .maxOfOrNull { points[it] } ?: 0

            if (holderPts >= HARBORMASTER_MIN_POINTS) {
                // Holder still qualifies: only loses the card if a challenger has STRICTLY MORE (>)
                if (maxOtherPts > holderPts) {
                    val topChallengers = (0 until playerCount).filter { it != currentOwner && points[it] == maxOtherPts }
                    return if (topChallengers.size == 1) topChallengers.first() else null
                }
                return currentOwner
            } else {
                // Holder dropped below 3 Harbor Points (e.g. C&K Barbarian pillage): reassign or return to bank
                val maxPts = points.maxOrNull() ?: 0
                if (maxPts < HARBORMASTER_MIN_POINTS) return null
                val leaders = (0 until playerCount).filter { points[it] == maxPts }
                return if (leaders.size == 1) leaders.first() else null
            }
        }

        // Currently unclaimed in the bank: first unique player with >= 3 claims it
        val maxPts = points.maxOrNull() ?: 0
        if (maxPts < HARBORMASTER_MIN_POINTS) return null
        val leaders = (0 until playerCount).filter { points[it] == maxPts }
        return if (leaders.size == 1) leaders.first() else null
    }

    fun calcHarborPoints(pid: Int, board: GameBoard, buildings: Map<Int, Building>): Int =
        computeHarborPoints(pid, board, buildings)

    fun evaluateHarbormaster(
        players: List<PlayerState>,
        board: GameBoard,
        buildings: Map<Int, Building>,
        currentOwner: Int?
    ): Int? = evaluateHarbormasterOwner(currentOwner, board, buildings, players.size)

    // =========================================================================
    // 2. CATAN EVENT CARDS & EARTHQUAKE
    // =========================================================================

    const val EVENT_DECK_BASE_SIZE = 36
    const val EVENT_DECK_SET_ASIDE_BOTTOM = 5

    val NEW_YEAR_CARD = EventCard(
        id = "ev_new_year",
        number = 0,
        kind = EventCardKind.NEW_YEAR
    )

    val REPAIR_ROAD_COST = mapOf(
        ResourceType.LUMBER to 1,
        ResourceType.BRICK to 1
    )

    /**
     * Exact 36-card Catan Event Card deck matching the 2d6 probability distribution:
     * 1×2, 2×3, 3×4, 4×5, 5×6, 6×7, 5×8, 4×9, 3×10, 2×11, 1×12 = 36 cards.
     */
    fun createRawEventCards(): List<EventCard> = listOf(
        // 2 (1)
        EventCard("ev_2_1", 2, EventCardKind.PLENTIFUL_YEAR),
        // 3 (2)
        EventCard("ev_3_1", 3, EventCardKind.CALM_HARVEST),
        EventCard("ev_3_2", 3, EventCardKind.NEIGHBORLY_ASSISTANCE),
        // 4 (3)
        EventCard("ev_4_1", 4, EventCardKind.CALM_HARVEST),
        EventCard("ev_4_2", 4, EventCardKind.ROBBER_FLEES),
        EventCard("ev_4_3", 4, EventCardKind.CONFLICT),
        // 5 (4)
        EventCard("ev_5_1", 5, EventCardKind.CALM_HARVEST),
        EventCard("ev_5_2", 5, EventCardKind.CALM_HARVEST),
        EventCard("ev_5_3", 5, EventCardKind.TOURNAMENT),
        EventCard("ev_5_4", 5, EventCardKind.TRADE_ADVANTAGE),
        // 6 (5)
        EventCard("ev_6_1", 6, EventCardKind.CALM_HARVEST),
        EventCard("ev_6_2", 6, EventCardKind.CALM_HARVEST),
        EventCard("ev_6_3", 6, EventCardKind.EARTHQUAKE),
        EventCard("ev_6_4", 6, EventCardKind.EPIDEMIC),
        EventCard("ev_6_5", 6, EventCardKind.GOOD_NEIGHBORS),
        // 7 (6)
        EventCard("ev_7_1", 7, EventCardKind.ROBBER_ATTACK),
        EventCard("ev_7_2", 7, EventCardKind.ROBBER_ATTACK),
        EventCard("ev_7_3", 7, EventCardKind.ROBBER_ATTACK),
        EventCard("ev_7_4", 7, EventCardKind.ROBBER_ATTACK),
        EventCard("ev_7_5", 7, EventCardKind.ROBBER_ATTACK),
        EventCard("ev_7_6", 7, EventCardKind.ROBBER_ATTACK),
        // 8 (5)
        EventCard("ev_8_1", 8, EventCardKind.CALM_HARVEST),
        EventCard("ev_8_2", 8, EventCardKind.CALM_HARVEST),
        EventCard("ev_8_3", 8, EventCardKind.EPIDEMIC),
        EventCard("ev_8_4", 8, EventCardKind.TOURNAMENT),
        EventCard("ev_8_5", 8, EventCardKind.CALM_SEA),
        // 9 (4)
        EventCard("ev_9_1", 9, EventCardKind.CALM_HARVEST),
        EventCard("ev_9_2", 9, EventCardKind.CALM_HARVEST),
        EventCard("ev_9_3", 9, EventCardKind.CALM_SEA),
        EventCard("ev_9_4", 9, EventCardKind.ROBBER_FLEES),
        // 10 (3)
        EventCard("ev_10_1", 10, EventCardKind.CALM_HARVEST),
        EventCard("ev_10_2", 10, EventCardKind.NEIGHBORLY_ASSISTANCE),
        EventCard("ev_10_3", 10, EventCardKind.CONFLICT),
        // 11 (2)
        EventCard("ev_11_1", 11, EventCardKind.CALM_HARVEST),
        EventCard("ev_11_2", 11, EventCardKind.GOOD_NEIGHBORS),
        // 12 (1)
        EventCard("ev_12_1", 12, EventCardKind.PLENTIFUL_YEAR)
    )

    private val EVENT_CARDS_BY_ID: Map<String, EventCard> by lazy {
        (createRawEventCards() + NEW_YEAR_CARD).associateBy { it.id }
    }

    fun eventCardById(id: String): EventCard? = EVENT_CARDS_BY_ID[id]

    /**
     * Builds the anti-counting Event Card stack:
     * 1. Shuffle the 36 Event Cards.
     * 2. Set aside the bottom 5 cards.
     * 3. Place the New Year card directly on top of those 5 cards.
     * 4. Place the remaining 31 cards on top (total 37 cards; New Year at index 31).
     */
    fun buildShuffledEventDeck(random: Random = Random.Default): List<EventCard> {
        val shuffled = createRawEventCards().shuffled(random)
        val top31 = shuffled.take(EVENT_DECK_BASE_SIZE - EVENT_DECK_SET_ASIDE_BOTTOM)
        val bottom5 = shuffled.drop(EVENT_DECK_BASE_SIZE - EVENT_DECK_SET_ASIDE_BOTTOM)
        return top31 + NEW_YEAR_CARD + bottom5
    }

    data class EventDrawResult(
        val card: EventCard,
        val remainingDeck: List<EventCard>,
        val triggeredNewYearReshuffle: Boolean
    ) {
        val reshuffledNewYear: Boolean get() = triggeredNewYearReshuffle
    }

    fun buildStandard36EventCards(): List<EventCard> = createRawEventCards()

    fun createShuffledEventDeck(random: Random = Random.Default): List<EventCard> =
        buildShuffledEventDeck(random)

    /**
     * Draws the next playable Event Card from [deck].
     * When the New Year card is drawn (or the playable prefix is exhausted), immediately reshuffles
     * all 36 cards + New Year (never playing the bottom 5) and draws a fresh card.
     */
    fun drawNextEventCard(
        deck: List<EventCard>,
        random: Random = Random.Default
    ): EventDrawResult {
        if (deck.isEmpty()) {
            val fresh = buildShuffledEventDeck(random)
            return EventDrawResult(
                card = fresh.first(),
                remainingDeck = fresh.drop(1),
                triggeredNewYearReshuffle = true
            )
        }
        val top = deck.first()
        if (top.kind == EventCardKind.NEW_YEAR) {
            val fresh = buildShuffledEventDeck(random)
            return EventDrawResult(
                card = fresh.first(),
                remainingDeck = fresh.drop(1),
                triggeredNewYearReshuffle = true
            )
        }
        return EventDrawResult(
            card = top,
            remainingDeck = deck.drop(1),
            triggeredNewYearReshuffle = false
        )
    }

    fun cardsRemainingBeforeNewYear(deck: List<EventCard>): Int {
        val idx = deck.indexOfFirst { it.kind == EventCardKind.NEW_YEAR }
        return if (idx >= 0) idx else deck.size
    }

    fun cardsBeforeNewYear(deck: List<EventCard>): Int = cardsRemainingBeforeNewYear(deck)

    /**
     * Synthesizes a valid pair of dice (d1, d2) in 1..6 summing to [sum].
     * Used so C&K Red Die progress thresholds and roll history stay 100% consistent with Event Cards.
     */
    fun synthesizeDiceForSum(sum: Int, random: Random = Random.Default): Pair<Int, Int> {
        val clamped = sum.coerceIn(2, 12)
        val minD1 = maxOf(1, clamped - 6)
        val maxD1 = minOf(6, clamped - 1)
        val d1 = random.nextInt(minD1, maxD1 + 1)
        val d2 = clamped - d1
        return d1 to d2
    }

    /**
     * Computes Knight strength for Event Cards (*Tournament* & *Conflict*):
     * - Base / Seafarers: count of played Knight development cards (`player.knights`)
     * - Cities & Knights: sum of **active** knight strength on the board
     */
    fun computeEventKnightScore(
        pid: Int,
        players: List<PlayerState>,
        knights: Map<Int, KnightPiece>,
        isCitiesAndKnights: Boolean
    ): Int {
        return if (isCitiesAndKnights) {
            knights.values
                .filter { it.owner == pid && it.isActive }
                .sumOf { it.strength }
        } else {
            players.getOrNull(pid)?.knights ?: 0
        }
    }

    fun getKnightStrengthLeaders(
        players: List<PlayerState>,
        knights: Map<Int, KnightPiece>,
        isCitiesAndKnights: Boolean
    ): List<Int> {
        val scores = players.associate { it.id to computeEventKnightScore(it.id, players, knights, isCitiesAndKnights) }
        val maxScore = scores.values.maxOrNull() ?: 0
        if (maxScore <= 0) return emptyList()
        return players.filter { (scores[it.id] ?: 0) == maxScore }.map { it.id }
    }

    fun getDamagedRoadEdges(pid: Int, roads: Map<Int, Int>, damagedRoads: Set<Int>): List<Int> {
        return roads.entries
            .filter { (eid, owner) -> owner == pid && eid in damagedRoads }
            .map { it.key }
    }

    fun getDamagedRoadsForPlayer(pid: Int, roads: Map<Int, Int>, damagedRoads: Set<Int>): List<Int> =
        getDamagedRoadEdges(pid, roads, damagedRoads)

    fun getUndamagedRoadEdges(pid: Int, roads: Map<Int, Int>, damagedRoads: Set<Int>): List<Int> {
        return roads.entries
            .filter { (eid, owner) -> owner == pid && eid !in damagedRoads }
            .map { it.key }
    }

    fun getUndamagedRoadsForPlayer(pid: Int, roads: Map<Int, Int>, damagedRoads: Set<Int>): List<Int> =
        getUndamagedRoadEdges(pid, roads, damagedRoads)

    fun hasDamagedRoad(pid: Int, roads: Map<Int, Int>, damagedRoads: Set<Int>): Boolean {
        return roads.any { (eid, owner) -> owner == pid && eid in damagedRoads }
    }

    // =========================================================================
    // 3. FISHERMEN OF CATAN
    // =========================================================================

    val LAKE_NUMBERS = setOf(2, 3, 11, 12)
    val FISHING_GROUND_NUMBERS = listOf(4, 5, 6, 8, 9, 10)
    const val MAX_FISH_TOKENS = 7
    const val MAX_FISH_TOKENS_PER_PLAYER = MAX_FISH_TOKENS
    const val OLD_BOOT_TOKEN = 0

    /**
     * Creates the official 30-token discrete Fish supply:
     * 11× (1-fish), 10× (2-fish), 8× (3-fish), and 1× Old Boot (0).
     */
    fun createShuffledFishPool(random: Random = Random.Default): List<Int> {
        val pool = mutableListOf<Int>()
        repeat(11) { pool.add(1) }
        repeat(10) { pool.add(2) }
        repeat(8) { pool.add(3) }
        pool.add(OLD_BOOT_TOKEN)
        return pool.shuffled(random)
    }

    /**
     * Checks whether [hexId] is legal for Robber placement.
     * In Fishermen of Catan, the Robber cannot be placed on the Lake (or any Sea/Fog hex).
     */
    fun isRobberAllowedOnHex(board: GameBoard, hexId: Int, currentRobberHex: Int): Boolean {
        val hex = board.hexes.getOrNull(hexId) ?: return false
        if (hex.isFog || !hex.terrain.isLand) return false
        if (hex.terrain == TerrainType.LAKE) return false
        if (hexId == currentRobberHex) return false
        return true
    }

    /**
     * Counts how many discrete Fish tokens [pid] should draw for [rollNumber]
     * from Lake hexes (on 2, 3, 11, 12) and Coastal Fishing Grounds (on 4, 5, 6, 8, 9, 10).
     * Settlements yield 1 token, Cities yield 2 tokens.
     */
    fun countFishDrawsForPlayer(
        pid: Int,
        rollNumber: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        epidemicActive: Boolean = false
    ): Int {
        if (!board.tradersConfig.enableFishermen) return 0
        var draws = 0
        // Lake hexes produce on 2, 3, 11, 12 (Robber can never occupy the Lake)
        if (rollNumber in LAKE_NUMBERS) {
            board.hexes.forEach { hex ->
                if (!hex.isFog && hex.terrain == TerrainType.LAKE) {
                    hex.vertices.forEach { vid ->
                        val b = buildings[vid]
                        if (b != null && b.owner == pid) {
                            draws += if (b.type == BuildingType.CITY && !epidemicActive) 2 else 1
                        }
                    }
                }
            }
        }
        // Coastal Fishing Grounds produce on their printed number (4, 5, 6, 8, 9, 10)
        board.fishingGrounds.forEach { fg ->
            if (fg.number == rollNumber) {
                listOf(fg.v1, fg.v2).forEach { vid ->
                    val b = buildings[vid]
                    if (b != null && b.owner == pid) {
                        draws += if (b.type == BuildingType.CITY && !epidemicActive) 2 else 1
                    }
                }
            }
        }
        return draws
    }

    fun computeFishDrawsForRoll(
        rollNumber: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        epidemicActive: Boolean = false
    ): Map<Int, Int> {
        if (!board.tradersConfig.enableFishermen) return emptyMap()
        val owners = buildings.values.map { it.owner }.distinct()
        val result = mutableMapOf<Int, Int>()
        owners.forEach { pid ->
            val cnt = countFishDrawsForPlayer(pid, rollNumber, board, buildings, epidemicActive)
            if (cnt > 0) result[pid] = cnt
        }
        return result
    }

    data class SingleFishDrawResult(
        val updatedHand: List<Int>,
        val updatedPool: List<Int>,
        val updatedOldBootHolder: Int?,
        val drewOldBoot: Boolean
    )

    fun drawFishTokensForPlayer(
        playerId: Int,
        drawCount: Int,
        currentHand: List<Int>,
        currentPool: List<Int>,
        currentOldBootHolder: Int?
    ): SingleFishDrawResult {
        val hand = currentHand.toMutableList()
        val pool = currentPool.toMutableList()
        var bootHolder = currentOldBootHolder
        var drewBoot = false
        repeat(drawCount) {
            if (pool.isEmpty() || hand.size >= MAX_FISH_TOKENS) return@repeat
            val token = pool.removeAt(pool.lastIndex)
            if (token == OLD_BOOT_TOKEN) {
                bootHolder = playerId
                drewBoot = true
            } else {
                hand.add(token)
            }
        }
        return SingleFishDrawResult(hand, pool, bootHolder, drewBoot)
    }

    data class FishHarvestResult(
        val updatedPlayers: List<PlayerState>,
        val updatedFishPool: List<Int>,
        val updatedOldBootHolderId: Int?,
        val newlyDrawnBootHolderId: Int?,
        val drawnTokensByPlayer: Map<Int, List<Int>>
    )

    /**
     * Distributes discrete Fish tokens from [fishPool] in turn order starting at [rollerId].
     * - Enforces the 7-token cap per player (the Old Boot does NOT count toward the 7-token cap).
     * - If the Old Boot (0) is drawn, sets [updatedOldBootHolderId] instead of adding to `fishTokens`.
     */
    fun distributeFishForRoll(
        rollNumber: Int,
        rollerId: Int,
        board: GameBoard,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        fishPool: List<Int>,
        currentOldBootHolderId: Int?,
        epidemicActive: Boolean = false
    ): FishHarvestResult {
        if (!board.tradersConfig.enableFishermen || players.isEmpty()) {
            return FishHarvestResult(players, fishPool, currentOldBootHolderId, null, emptyMap())
        }
        val mutablePool = fishPool.toMutableList()
        val mutablePlayers = players.toMutableList()
        var bootHolder = currentOldBootHolderId
        var newlyDrawnBootHolder: Int? = null
        val drawnByPlayer = mutableMapOf<Int, MutableList<Int>>()

        val order = (0 until players.size).map { (rollerId + it) % players.size }
        for (pid in order) {
            val needed = countFishDrawsForPlayer(pid, rollNumber, board, buildings, epidemicActive)
            if (needed <= 0) continue
            val currentHand = mutablePlayers[pid].fishTokens.toMutableList()
            val drawnThisPlayer = mutableListOf<Int>()

            repeat(needed) {
                if (mutablePool.isEmpty()) return@repeat
                if (currentHand.size >= MAX_FISH_TOKENS) return@repeat
                val token = mutablePool.removeAt(0)
                if (token == OLD_BOOT_TOKEN) {
                    bootHolder = pid
                    newlyDrawnBootHolder = pid
                    drawnThisPlayer.add(OLD_BOOT_TOKEN)
                } else {
                    currentHand.add(token)
                    drawnThisPlayer.add(token)
                }
            }
            if (drawnThisPlayer.isNotEmpty()) {
                mutablePlayers[pid] = mutablePlayers[pid].copy(fishTokens = currentHand)
                drawnByPlayer[pid] = drawnThisPlayer
            }
        }

        return FishHarvestResult(
            updatedPlayers = mutablePlayers,
            updatedFishPool = mutablePool,
            updatedOldBootHolderId = bootHolder,
            newlyDrawnBootHolderId = newlyDrawnBootHolder,
            drawnTokensByPlayer = drawnByPlayer
        )
    }

    data class FishSpendResult(
        val remainingHand: List<Int>,
        val spentTokens: List<Int>,
        val updatedPool: List<Int>,
        val totalSpentFish: Int,
        val wastedOverpay: Int = 0
    ) {
        val totalSpentValue: Int get() = totalSpentFish
    }

    /**
     * Spends the explicitly selected discrete token indices from [hand].
     * Rules:
     * - Total value of selected tokens must be >= [requiredCost].
     * - Strictly NO CHANGE is returned (overpaying wastes the excess fish).
     * - Spent tokens return to [fishPool] and are reshuffled.
     */
    fun spendDiscreteFishTokens(
        hand: List<Int>,
        selectedIndices: Set<Int>,
        requiredCost: Int,
        fishPool: List<Int>,
        random: Random = Random.Default
    ): FishSpendResult? {
        if (selectedIndices.isEmpty()) return null
        if (selectedIndices.any { it !in hand.indices }) return null
        val sortedIdx = selectedIndices.sorted()
        val spent = sortedIdx.map { hand[it] }
        // Old Boot (0) is never stored in hand, but guard defensively
        if (spent.any { it <= 0 }) return null
        val total = spent.sum()
        if (total < requiredCost) return null

        val remaining = hand.filterIndexed { idx, _ -> idx !in selectedIndices }
        val reshuffledPool = (fishPool + spent).shuffled(random)
        return FishSpendResult(
            remainingHand = remaining,
            spentTokens = spent,
            updatedPool = reshuffledPool,
            totalSpentFish = total,
            wastedOverpay = (total - requiredCost).coerceAtLeast(0)
        )
    }

    /**
     * Finds the minimal-overpay subset of discrete token indices in [hand] summing to >= [requiredCost].
     * Used by AI bots and as a helper for smart quick-selection suggestions.
     */
    fun findOptimalTokenIndicesForCost(hand: List<Int>, requiredCost: Int): Set<Int>? {
        if (hand.isEmpty() || hand.sum() < requiredCost) return null
        val n = hand.size.coerceAtMost(MAX_FISH_TOKENS)
        var bestMask = -1
        var bestSum = Int.MAX_VALUE
        var bestCount = Int.MAX_VALUE

        val limit = 1 shl n
        for (mask in 1 until limit) {
            var sum = 0
            var count = 0
            for (i in 0 until n) {
                if ((mask and (1 shl i)) != 0) {
                    sum += hand[i]
                    count++
                }
            }
            if (sum >= requiredCost) {
                // Prefer smallest total sum (least waste); tie-break by fewer tokens spent
                if (sum < bestSum || (sum == bestSum && count < bestCount)) {
                    bestSum = sum
                    bestCount = count
                    bestMask = mask
                }
            }
        }
        if (bestMask < 0) return null
        return buildSet {
            for (i in 0 until n) {
                if ((bestMask and (1 shl i)) != 0) add(i)
            }
        }
    }

    /**
     * Old Boot Win-Target Rule:
     * Do NOT subtract 1 from the holder's VP total (so C&K "in the lead" checks like Master Merchant stay accurate).
     * Instead, increase ONLY the Old Boot holder's required VP to win by +1.
     */
    fun effectiveVpTarget(baseVpTarget: Int, pid: Int, oldBootHolderId: Int?): Int {
        return baseVpTarget + if (oldBootHolderId == pid) 1 else 0
    }

    /**
     * Returns all opponent player IDs eligible to receive the Old Boot from [holderId]:
     * any opponent with equal or more VISIBLE VPs (strictly excluding hidden VP cards).
     */
    fun getEligibleOldBootTargets(
        holderId: Int,
        playerCount: Int,
        visibleVpForPlayer: (Int) -> Int
    ): List<Int> {
        val holderVisible = visibleVpForPlayer(holderId)
        return (0 until playerCount).filter { pid ->
            pid != holderId && visibleVpForPlayer(pid) >= holderVisible
        }
    }

    fun getEligibleOldBootTargets(
        holderId: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        harbormasterOwner: Int?
    ): List<Int> {
        return getEligibleOldBootTargets(
            holderId = holderId,
            playerCount = players.size
        ) { pid ->
            ExpansionRulesEngine.calcTotalVP(
                pid = pid,
                includeSecret = false,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant,
                harbormasterOwner = harbormasterOwner
            )
        }
    }

    // =========================================================================
    // 4. FRIENDLY ROBBER
    // =========================================================================

    /**
     * Visible Victory Point protection threshold for the Friendly Robber variant:
     * - Base Game & Seafarers: <= 2 visible VP (players start at 2 VP)
     * - Cities & Knights & Seafarers + C&K: <= 3 visible VP (players start at 3 VP)
     */
    fun friendlyRobberThreshold(mode: ExpansionMode): Int {
        return if (mode.hasCitiesAndKnights) 3 else 2
    }

    /**
     * Returns true when Friendly Robber is enabled on [board] and [pid] has visible VP
     * (excluding hidden Base Game VP Dev Cards) at or below [friendlyRobberThreshold].
     */
    fun isPlayerProtectedByFriendlyRobber(
        pid: Int,
        board: GameBoard,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Boolean {
        if (!board.tradersConfig.enableFriendlyRobber) return false
        if (pid !in players.indices) return false
        val visibleVp = ExpansionRulesEngine.calcTotalVP(
            pid = pid,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        return visibleVp <= friendlyRobberThreshold(board.expansionMode)
    }

    /**
     * Computes all legal land hex IDs for moving the Robber.
     * Enforces visible land, [TerrainType.isRobberAllowed], `hexId != currentRobberHex`,
     * and Friendly Robber protection (cannot border a protected opponent).
     *
     * Fallback: if every non-current legal land hex borders a protected opponent,
     * allows placing the Robber on a non-current Desert hex (if present); otherwise
     * returns an empty list so callers skip the move without soft-locking.
     */
    fun getValidRobberHexes(
        moverId: Int,
        currentRobberHex: Int,
        board: GameBoard,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): List<Int> {
        val baseLegal = board.hexes
            .filter { it.isVisibleLand && it.terrain.isRobberAllowed && it.id != currentRobberHex }
            .map { it.id }
        if (!board.tradersConfig.enableFriendlyRobber) return baseLegal

        val protectedOpponents = players
            .filter { p ->
                p.id != moverId && isPlayerProtectedByFriendlyRobber(
                    pid = p.id,
                    board = board,
                    players = players,
                    buildings = buildings,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner,
                    metropolises = metropolises,
                    merchant = merchant,
                    harbormasterOwner = harbormasterOwner
                )
            }
            .map { it.id }
            .toSet()

        if (protectedOpponents.isEmpty()) return baseLegal

        val friendlyLegal = baseLegal.filter { hid ->
            board.hexes[hid].vertices.none { vid ->
                val b = buildings[vid]
                b != null && b.owner in protectedOpponents
            }
        }
        if (friendlyLegal.isNotEmpty()) return friendlyLegal

        // Fallback: allow parking on a non-current Desert hex if one exists
        return baseLegal.filter { hid -> board.hexes[hid].terrain == TerrainType.DESERT }
    }

    /**
     * Computes all legal sea hex IDs for moving the Seafarers Pirate.
     * Enforces visible water, `hexId != currentPirateHex`, and Friendly Robber protection
     * (cannot border a ship owned by a protected opponent).
     */
    fun getValidPirateHexes(
        moverId: Int,
        currentPirateHex: Int?,
        board: GameBoard,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        ships: Map<Int, ShipPiece>,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): List<Int> {
        val baseLegal = board.hexes
            .filter { it.isVisibleWater && it.id != currentPirateHex }
            .map { it.id }
        if (!board.tradersConfig.enableFriendlyRobber) return baseLegal

        val protectedOpponents = players
            .filter { p ->
                p.id != moverId && isPlayerProtectedByFriendlyRobber(
                    pid = p.id,
                    board = board,
                    players = players,
                    buildings = buildings,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner,
                    metropolises = metropolises,
                    merchant = merchant,
                    harbormasterOwner = harbormasterOwner
                )
            }
            .map { it.id }
            .toSet()

        if (protectedOpponents.isEmpty()) return baseLegal

        val blockedSeaHexes = mutableSetOf<Int>()
        ships.forEach { (eid, ship) ->
            if (ship.owner in protectedOpponents) {
                board.edges.getOrNull(eid)?.hexes?.forEach { hid ->
                    blockedSeaHexes.add(hid)
                }
            }
        }

        return baseLegal.filter { it !in blockedSeaHexes }
    }
}
