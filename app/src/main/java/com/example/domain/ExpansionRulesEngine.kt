package com.example.domain

import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.EdgeTerrain
import com.example.model.EventDieFace
import com.example.model.GameBoard
import com.example.model.HarborType
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.ShipPiece
import kotlin.random.Random

/**
 * Pure domain rules engine for the Seafarers and Cities & Knights expansions.
 * Designed to compose cleanly alongside [CatanRulesEngine] without altering Base Game behavior.
 */
object ExpansionRulesEngine {

    // =========================================================================
    // SEAFARERS: SHIPS, PIRATE, COMBINED TRADE ROUTE & ISLAND DISCOVERY
    // =========================================================================

    fun getValidShipEdges(
        pid: Int,
        anchorVertex: Int?,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece> = emptyMap(),
        pirateHex: Int? = null
    ): List<Int> {
        if (!board.expansionMode.hasSeafarers) return emptyList()
        return board.edges.filter { e ->
            if (e.edgeTerrain == EdgeTerrain.LAND) return@filter false
            if (roads.containsKey(e.id) || ships.containsKey(e.id)) return@filter false
            if (pirateHex != null && pirateHex in e.hexes) return@filter false

            if (anchorVertex != null) {
                return@filter e.v1 == anchorVertex || e.v2 == anchorVertex
            }

            listOf(e.v1, e.v2).any { vid ->
                val b = buildings[vid]
                if (b != null) return@any b.owner == pid
                val k = knights[vid]
                if (k != null && k.owner != pid) return@any false
                board.vertices[vid].edges.any { eid -> ships[eid]?.owner == pid }
            }
        }.map { it.id }
    }

    /**
     * An open-ended ship may be moved once per turn if it was not built this turn,
     * does not touch the Pirate hex, and has at least one open endpoint (no own building
     * and no other own ship touching that endpoint).
     */
    fun getMovableShipEdges(
        pid: Int,
        turnNumber: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        ships: Map<Int, ShipPiece>,
        pirateHex: Int?
    ): List<Int> {
        if (!board.expansionMode.hasSeafarers) return emptyList()
        return ships.entries.filter { (eid, ship) ->
            if (ship.owner != pid) return@filter false
            if (ship.builtTurn >= turnNumber) return@filter false
            val edge = board.edges.getOrNull(eid) ?: return@filter false
            if (pirateHex != null && pirateHex in edge.hexes) return@filter false

            val v1Open = buildings[edge.v1]?.owner != pid &&
                board.vertices[edge.v1].edges.none { other -> other != eid && ships[other]?.owner == pid }
            val v2Open = buildings[edge.v2]?.owner != pid &&
                board.vertices[edge.v2].edges.none { other -> other != eid && ships[other]?.owner == pid }
            v1Open || v2Open
        }.map { it.key }
    }

    fun getValidMoveShipDestinations(
        pid: Int,
        sourceEdgeId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece> = emptyMap(),
        pirateHex: Int? = null
    ): List<Int> {
        val remainingShips = ships - sourceEdgeId
        return getValidShipEdges(
            pid = pid,
            anchorVertex = null,
            board = board,
            buildings = buildings,
            roads = roads,
            ships = remainingShips,
            knights = knights,
            pirateHex = pirateHex
        ).filter { it != sourceEdgeId }
    }

    fun getPirateStealTargets(
        hexId: Int,
        thiefId: Int,
        board: GameBoard,
        ships: Map<Int, ShipPiece>,
        players: List<PlayerState>,
        buildings: Map<Int, Building> = emptyMap(),
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): List<Int> {
        val hex = board.hexes.getOrNull(hexId) ?: return emptyList()
        val set = linkedSetOf<Int>()
        hex.edges.forEach { eid ->
            val owner = ships[eid]?.owner ?: return@forEach
            if (owner != thiefId && players[owner].totalCards > 0) {
                val protected = board.tradersConfig.enableFriendlyRobber &&
                    TradersRulesEngine.isPlayerProtectedByFriendlyRobber(
                        pid = owner,
                        board = board,
                        players = players,
                        buildings = buildings,
                        longestRoadOwner = longestRoadOwner,
                        largestArmyOwner = largestArmyOwner,
                        metropolises = metropolises,
                        merchant = merchant,
                        harbormasterOwner = harbormasterOwner
                    )
                if (!protected) {
                    set.add(owner)
                }
            }
        }
        return set.toList()
    }

    /**
     * Exact DFS Longest Trade Route combining Roads and Ships.
     * Official Seafarers rule: roads and ships may only transition into each other across a vertex
     * where the player owns a Settlement or City. Opponent buildings or knights split any route.
     */
    fun computeLongestTradeRoutePath(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece> = emptyMap()
    ): List<Int> {
        if (ships.isEmpty() && knights.isEmpty()) {
            return CatanRulesEngine.computeLongestRoadPath(pid, board, buildings, roads)
        }

        data class AdjEdge(val to: Int, val eid: Int, val isShip: Boolean)
        val adj = mutableMapOf<Int, MutableList<AdjEdge>>()

        roads.forEach { (eid, owner) ->
            if (owner == pid) {
                val e = board.edges[eid]
                adj.getOrPut(e.v1) { mutableListOf() }.add(AdjEdge(e.v2, eid, isShip = false))
                adj.getOrPut(e.v2) { mutableListOf() }.add(AdjEdge(e.v1, eid, isShip = false))
            }
        }
        ships.forEach { (eid, ship) ->
            if (ship.owner == pid) {
                val e = board.edges[eid]
                adj.getOrPut(e.v1) { mutableListOf() }.add(AdjEdge(e.v2, eid, isShip = true))
                adj.getOrPut(e.v2) { mutableListOf() }.add(AdjEdge(e.v1, eid, isShip = true))
            }
        }

        var bestPath = emptyList<Int>()
        val used = mutableSetOf<Int>()
        val currentPath = mutableListOf<Int>()

        fun dfs(v: Int, lastWasShip: Boolean?) {
            if (currentPath.size > bestPath.size) {
                bestPath = currentPath.toList()
            }
            val nexts = adj[v] ?: emptyList()
            val ownsJunction = buildings[v]?.owner == pid
            for (edge in nexts) {
                if (used.contains(edge.eid)) continue
                if (lastWasShip != null && lastWasShip != edge.isShip && !ownsJunction) continue

                used.add(edge.eid)
                currentPath.add(edge.eid)
                val blockedByBuilding = buildings[edge.to]?.let { it.owner != pid } ?: false
                val blockedByKnight = knights[edge.to]?.let { it.owner != pid } ?: false
                if (blockedByBuilding || blockedByKnight) {
                    if (currentPath.size > bestPath.size) {
                        bestPath = currentPath.toList()
                    }
                } else {
                    dfs(edge.to, edge.isShip)
                }
                currentPath.removeAt(currentPath.lastIndex)
                used.remove(edge.eid)
            }
        }

        for (startV in adj.keys) {
            dfs(startV, null)
        }
        return bestPath
    }

    fun computeLongestTradeRoute(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece> = emptyMap()
    ): Int = computeLongestTradeRoutePath(pid, board, buildings, roads, ships, knights).size

    /**
     * Checks if settling at [vid] during active play discovers a new foreign island (+2 VP once per island).
     * Returns the newly discovered island ID, or null if not a foreign discovery.
     */
    fun detectForeignIslandDiscovery(
        vid: Int,
        player: PlayerState,
        board: GameBoard
    ): Int? {
        if (!board.expansionMode.hasSeafarers) return null
        val v = board.vertices.getOrNull(vid) ?: return null
        val landIslands = v.hexes
            .map { board.hexes[it] }
            .filter { it.isVisibleLand && it.islandId > 0 }
            .map { it.islandId }
            .distinct()

        for (island in landIslands) {
            if (island != player.homeIslandId && island !in player.claimedIslands) {
                return island
            }
        }
        return null
    }

    // =========================================================================
    // CITIES & KNIGHTS: PROGRESS DECKS, EVENT DIE, COMMODITIES & BARBARIANS
    // =========================================================================

    const val MAX_ORDINARY_PROGRESS_CARDS = 4

    /**
     * Returns an ordinary Progress Card face down to the bottom of its matching colored deck.
     * Decks draw from [List.lastIndex] (top of deck), so index 0 is the bottom of the deck.
     */
    fun returnProgressCardToDeckBottom(
        decks: Map<ProgressCardDeck, List<ProgressCardType>>,
        card: ProgressCardType
    ): Map<ProgressCardDeck, List<ProgressCardType>> {
        val updated = decks.toMutableMap()
        val existing = updated[card.deck]?.toMutableList() ?: mutableListOf()
        existing.add(0, card)
        updated[card.deck] = existing
        return updated
    }

    fun createProgressDecks(random: Random = Random.Default): Map<ProgressCardDeck, List<ProgressCardType>> {
        val trade = buildList {
            repeat(2) { add(ProgressCardType.COMMERCIAL_HARBOR) }
            repeat(2) { add(ProgressCardType.MASTER_MERCHANT) }
            repeat(6) { add(ProgressCardType.MERCHANT) }
            repeat(4) { add(ProgressCardType.RESOURCE_MONOPOLY) }
            repeat(2) { add(ProgressCardType.TRADE_MONOPOLY) }
        }.shuffled(random)

        val politics = buildList {
            repeat(2) { add(ProgressCardType.BISHOP) }
            repeat(2) { add(ProgressCardType.DESERTER) }
            repeat(2) { add(ProgressCardType.DIPLOMAT) }
            repeat(2) { add(ProgressCardType.INTRIGUE) }
            repeat(2) { add(ProgressCardType.SABOTEUR) }
            repeat(3) { add(ProgressCardType.SPY) }
            repeat(2) { add(ProgressCardType.WARLORD) }
            add(ProgressCardType.CONSTITUTION)
        }.shuffled(random)

        val science = buildList {
            repeat(2) { add(ProgressCardType.ALCHEMIST) }
            repeat(2) { add(ProgressCardType.CRANE) }
            add(ProgressCardType.ENGINEER)
            repeat(2) { add(ProgressCardType.INVENTOR) }
            repeat(2) { add(ProgressCardType.IRRIGATION) }
            repeat(2) { add(ProgressCardType.MEDICINE) }
            repeat(2) { add(ProgressCardType.MINING) }
            add(ProgressCardType.PRINTER)
            repeat(2) { add(ProgressCardType.ROAD_BUILDING) }
            repeat(2) { add(ProgressCardType.SMITH) }
        }.shuffled(random)

        return mapOf(
            ProgressCardDeck.TRADE to trade,
            ProgressCardDeck.POLITICS to politics,
            ProgressCardDeck.SCIENCE to science
        )
    }

    /** Official Event Die faces: 3 Barbarian Ships + 1 Trade Gate + 1 Politics Gate + 1 Science Gate. */
    fun rollEventDie(random: Random = Random.Default): EventDieFace {
        return when (random.nextInt(6)) {
            0, 1, 2 -> EventDieFace.BARBARIAN_SHIP
            3 -> EventDieFace.TRADE_GATE
            4 -> EventDieFace.POLITICS_GATE
            else -> EventDieFace.SCIENCE_GATE
        }
    }

    /**
     * Official C&K City Gate trigger:
     * Level 1 triggers on Red Die 1–2, Level 2 on 1–3, Level 3 on 1–4, Level 4 on 1–5, Level 5 on 1–6.
     */
    fun doesCityGateTrigger(redDie: Int, improvementLevel: Int): Boolean {
        return improvementLevel >= 1 && redDie <= improvementLevel + 1
    }

    fun getHandLimit(
        pid: Int,
        buildings: Map<Int, Building>,
        cityWalls: Set<Int>
    ): Int {
        val wallsOwned = cityWalls.count { vid ->
            val b = buildings[vid]
            b?.owner == pid && b.type == BuildingType.CITY
        }.coerceAtMost(3)
        return 7 + wallsOwned * 2
    }

    fun getEffectiveResourceTradeRate(
        pid: Int,
        res: ResourceType,
        board: GameBoard,
        buildings: Map<Int, Building>,
        merchant: MerchantPiece?
    ): Int {
        val baseRate = CatanRulesEngine.getTradeRate(pid, res, board, buildings)
        if (merchant != null && merchant.ownerId == pid) {
            val merchantRes = board.hexes.getOrNull(merchant.hexId)?.terrain?.resource
            if (merchantRes == res) return 2
        }
        return baseRate
    }

    fun getCommodityTradeRate(
        pid: Int,
        player: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Int {
        val tradeLv = player.cityImprovements[CityImprovementTrack.TRADE] ?: 0
        if (tradeLv >= 3) return 2 // Merchant Fleet unlock!
        val ports = CatanRulesEngine.getPlayerPorts(pid, board, buildings)
        return if (ports.contains(HarborType.ANY)) 3 else 4
    }

    fun computeBarbarianStrength(buildings: Map<Int, Building>): Int {
        return buildings.values.count { it.type == BuildingType.CITY }
    }

    fun computeActiveKnightStrength(knights: Map<Int, KnightPiece>): Int {
        return knights.values.filter { it.isActive }.sumOf { it.strength }
    }

    fun computePlayerActiveKnightStrength(pid: Int, knights: Map<Int, KnightPiece>): Int {
        return knights.values.filter { it.owner == pid && it.isActive }.sumOf { it.strength }
    }

    // =========================================================================
    // CITIES & KNIGHTS: KNIGHTS, CITY WALLS, IMPROVEMENTS & METROPOLISES
    // =========================================================================

    fun countPlayerKnightsOfTier(pid: Int, strength: Int, knights: Map<Int, KnightPiece>): Int {
        return knights.values.count { it.owner == pid && it.strength == strength }
    }

    fun canRecruitBasicKnight(pid: Int, knights: Map<Int, KnightPiece>): Boolean {
        return countPlayerKnightsOfTier(pid, 1, knights) < 2 &&
            knights.values.count { it.owner == pid } < 6
    }

    fun canPromoteKnight(
        vid: Int,
        pid: Int,
        player: PlayerState,
        knights: Map<Int, KnightPiece>,
        turnNumber: Int,
        ignoreTurnLimit: Boolean = false
    ): Boolean {
        val k = knights[vid] ?: return false
        if (k.owner != pid) return false
        if (!ignoreTurnLimit && k.wasPromotedThisTurn(turnNumber)) return false
        if (k.strength >= 3) return false
        val nextStrength = k.strength + 1
        if (nextStrength == 3 && (player.cityImprovements[CityImprovementTrack.POLITICS] ?: 0) < 3) {
            return false // Requires Fortress (Politics Level 3)
        }
        return countPlayerKnightsOfTier(pid, nextStrength, knights) < 2
    }

    /**
     * Picks the highest available knight strength tier <= [desiredStrength] within the player's
     * official piece supply limits (max 2 Basic, 2 Strong, 2 Mighty; 6 total). Used by Deserter.
     */
    fun pickAvailableKnightTier(
        pid: Int,
        desiredStrength: Int,
        knights: Map<Int, KnightPiece>
    ): Int? {
        if (knights.values.count { it.owner == pid } >= 6) return null
        val capped = desiredStrength.coerceIn(1, 3)
        for (tier in capped downTo 1) {
            if (countPlayerKnightsOfTier(pid, tier, knights) < 2) {
                return tier
            }
        }
        return null
    }

    /**
     * All open visible land vertices connected to [pid]'s roads or ships (ignoring tier supply).
     */
    fun getOpenConnectedKnightVertices(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>
    ): List<Int> {
        if (!board.expansionMode.hasCitiesAndKnights) return emptyList()
        return board.vertices.filter { v ->
            if (!v.hexes.any { hid -> board.hexes[hid].isVisibleLand }) return@filter false
            if (buildings.containsKey(v.id) || knights.containsKey(v.id)) return@filter false
            v.edges.any { eid -> roads[eid] == pid || ships[eid]?.owner == pid }
        }.map { it.id }
    }

    fun getValidKnightPlacementVertices(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>
    ): List<Int> {
        if (!board.expansionMode.hasCitiesAndKnights) return emptyList()
        if (!canRecruitBasicKnight(pid, knights)) return emptyList()
        return getOpenConnectedKnightVertices(pid, board, buildings, roads, ships, knights)
    }

    /**
     * Finds all legal destination vertices reachable by an active Knight moving along the player's
     * connected road/ship network.
     * - Can pass through own settlements/cities and own knights along own connected roads/ships.
     * - Cannot pass through opponent settlements/cities or opponent knights.
     * - Can stop on an empty visible land vertex OR displace a strictly weaker enemy knight.
     */
    fun getValidKnightMoveVertices(
        fromVid: Int,
        pid: Int,
        strength: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        knights: Map<Int, KnightPiece>,
        ships: Map<Int, ShipPiece> = emptyMap()
    ): List<Int> {
        val visited = mutableSetOf(fromVid)
        val queue = ArrayDeque<Int>()
        queue.add(fromVid)
        val destinations = mutableListOf<Int>()

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (eid in board.vertices[cur].edges) {
                if (roads[eid] != pid && ships[eid]?.owner != pid) continue
                val edge = board.edges[eid]
                val next = if (edge.v1 == cur) edge.v2 else edge.v1
                if (!visited.add(next)) continue

                val b = buildings[next]
                if (b != null) {
                    if (b.owner == pid) {
                        queue.add(next) // May pass through own settlements/cities
                    }
                    continue // Cannot stop on any building; opponent buildings block passage
                }

                val k = knights[next]
                if (k == null) {
                    if (board.vertices[next].hexes.any { board.hexes[it].isVisibleLand }) {
                        destinations.add(next)
                    }
                    queue.add(next)
                } else if (k.owner == pid) {
                    queue.add(next) // May pass through own knights
                } else {
                    // Opposing knights block passage along roads — never enqueue `next`
                    if (k.strength < strength) {
                        // Can stop and displace a strictly weaker enemy knight
                        destinations.add(next)
                    }
                }
            }
        }
        return destinations
    }

    /**
     * Finds legal retreat vertices for a displaced knight along its owner's connected roads/ships.
     * If empty, the displaced knight is removed from the board back to supply.
     */
    fun getValidKnightRetreatVertices(
        fromVid: Int,
        ownerId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>
    ): List<Int> {
        val visited = mutableSetOf(fromVid)
        val queue = ArrayDeque<Int>()
        queue.add(fromVid)
        val retreatSpots = mutableListOf<Int>()

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (eid in board.vertices[cur].edges) {
                if (roads[eid] != ownerId && ships[eid]?.owner != ownerId) continue
                val edge = board.edges[eid]
                val next = if (edge.v1 == cur) edge.v2 else edge.v1
                if (!visited.add(next)) continue

                val b = buildings[next]
                if (b != null) {
                    if (b.owner == ownerId) {
                        queue.add(next)
                    }
                    continue
                }

                val k = knights[next]
                if (k == null) {
                    if (board.vertices[next].hexes.any { board.hexes[it].isVisibleLand }) {
                        retreatSpots.add(next)
                    }
                    queue.add(next)
                } else if (k.owner == ownerId) {
                    queue.add(next) // May pass through own knights, never opponent knights
                }
            }
        }
        return retreatSpots
    }

    fun canKnightChaseRobber(
        knightVid: Int,
        robberHex: Int,
        board: GameBoard,
        knights: Map<Int, KnightPiece>,
        turnNumber: Int,
        robberUnlocked: Boolean = robberHex >= 0
    ): Boolean {
        if (!robberUnlocked || robberHex < 0) return false
        val k = knights[knightVid] ?: return false
        if (!k.canPerformAction(turnNumber)) return false
        val v = board.vertices.getOrNull(knightVid) ?: return false
        return robberHex in v.hexes
    }

    fun getValidCityWallVertices(
        pid: Int,
        buildings: Map<Int, Building>,
        cityWalls: Set<Int>
    ): List<Int> {
        val ownedWalls = cityWalls.count { vid ->
            val b = buildings[vid]
            b?.owner == pid && b.type == BuildingType.CITY
        }
        if (ownedWalls >= 3) return emptyList()
        return buildings.entries
            .filter { (vid, b) -> b.owner == pid && b.type == BuildingType.CITY && vid !in cityWalls }
            .map { it.key }
    }

    fun getImprovementCost(
        currentLevel: Int,
        craneDiscountActive: Boolean
    ): Int {
        val base = currentLevel + 1
        return if (craneDiscountActive) (base - 1).coerceAtLeast(1) else base
    }

    fun canUpgradeCityImprovement(
        pid: Int,
        track: CityImprovementTrack,
        player: PlayerState,
        buildings: Map<Int, Building>,
        craneDiscountActive: Boolean,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap()
    ): Boolean {
        val currentLevel = player.cityImprovements[track] ?: 0
        if (currentLevel >= 5) return false
        val hasCity = buildings.values.any { it.owner == pid && it.type == BuildingType.CITY }
        if (!hasCity) return false
        val nextLevel = currentLevel + 1
        if (nextLevel >= 4 && getPillagableCities(pid, buildings, metropolises).isEmpty()) {
            return false // Official C&K rule: must own at least 1 non-Metropolis city before purchasing Lv 4 or Lv 5
        }
        val cost = getImprovementCost(currentLevel, craneDiscountActive)
        return (player.commodities[track.commodity] ?: 0) >= cost
    }

    /**
     * Evaluates whether reaching [newLevel] on [track] claims or overtakes that track's Metropolis.
     * Returns the new [MetropolisClaim] if awarded, or null otherwise.
     */
    fun evaluateMetropolisClaim(
        track: CityImprovementTrack,
        pid: Int,
        newLevel: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>
    ): MetropolisClaim? {
        if (newLevel < 4) return null
        val existing = metropolises[track]
        if (existing != null) {
            if (existing.ownerId == pid) return null // Already owns this Metropolis
            val holderLevel = players.getOrNull(existing.ownerId)?.cityImprovements?.get(track) ?: 0
            if (newLevel <= holderLevel) return null // Must strictly surpass existing holder (e.g. Lv 5 beats Lv 4)
        }
        val metroVertices = metropolises.values.map { it.vertexId }.toSet()
        val eligibleCity = buildings.entries
            .firstOrNull { (vid, b) -> b.owner == pid && b.type == BuildingType.CITY && vid !in metroVertices }?.key
            ?: return null

        return MetropolisClaim(track = track, ownerId = pid, vertexId = eligibleCity)
    }

    fun getPillagableCities(
        pid: Int,
        buildings: Map<Int, Building>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>
    ): List<Int> {
        val metroVertices = metropolises.values.map { it.vertexId }.toSet()
        return buildings.entries
            .filter { (vid, b) -> b.owner == pid && b.type == BuildingType.CITY && vid !in metroVertices }
            .map { it.key }
    }

    // =========================================================================
    // C&K PROGRESS CARD TARGET HELPERS
    // =========================================================================

    fun getValidMerchantHexes(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): List<Int> {
        return board.hexes.filter { h ->
            !h.isFog && h.terrain.resource != null &&
                h.vertices.any { vid -> buildings[vid]?.owner == pid }
        }.map { it.id }
    }

    fun getValidInventorHexes(board: GameBoard): List<Int> {
        val excluded = setOf(2, 6, 8, 12)
        return board.hexes.filter { h ->
            val n = h.number
            !h.isFog && h.terrain.producesResourceOrGold && n != null && n !in excluded
        }.map { it.id }
    }

    fun getRemovableDiplomatRoads(
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>
    ): List<Int> {
        return roads.entries.filter { (eid, owner) ->
            val e = board.edges[eid]
            val v1Open = buildings[e.v1]?.owner != owner &&
                board.vertices[e.v1].edges.none { other -> other != eid && roads[other] == owner }
            val v2Open = buildings[e.v2]?.owner != owner &&
                board.vertices[e.v2].edges.none { other -> other != eid && roads[other] == owner }
            v1Open || v2Open
        }.map { it.key }
    }

    fun getIntrigueTargetKnights(
        pid: Int,
        board: GameBoard,
        roads: Map<Int, Int>,
        knights: Map<Int, KnightPiece>
    ): List<Int> {
        return knights.entries.filter { (vid, k) ->
            k.owner != pid && board.vertices[vid].edges.any { eid -> roads[eid] == pid }
        }.map { it.key }
    }

    fun getDeserterTargetKnights(
        pid: Int,
        knights: Map<Int, KnightPiece>
    ): List<Int> {
        return knights.entries.filter { (_, k) -> k.owner != pid }.map { it.key }
    }

    // =========================================================================
    // UNIFIED VICTORY POINT CALCULATION
    // =========================================================================

    fun calcTotalVP(
        pid: Int,
        includeSecret: Boolean,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Int {
        var vp = CatanRulesEngine.calcVP(
            pid = pid,
            includeSecret = includeSecret,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner
        )
        vp += metropolises.values.count { it.ownerId == pid } * 2
        if (merchant?.ownerId == pid) vp += 1
        if (harbormasterOwner == pid) vp += TradersRulesEngine.HARBORMASTER_VP
        val p = players.getOrNull(pid)
        if (p != null) {
            vp += p.defenderVp
            vp += p.foreignIslandVp
            // Constitution & Printer are revealed face up immediately in C&K and grant +1 VP each
            vp += p.revealedVpProgressCards.size + p.progressCards.count { it.isVictoryPoint }
        }
        return vp
    }
}
