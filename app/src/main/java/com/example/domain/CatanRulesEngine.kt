package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.EdgeTerrain
import com.example.model.GameBoard
import com.example.model.HarborType
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.SeafarersScenario
import com.example.model.ShipPiece
import com.example.model.TerrainType
import kotlin.random.Random

object CatanRulesEngine {

    fun createDevDeck(random: Random = Random.Default): List<DevCardType> {
        val deck = mutableListOf<DevCardType>()
        repeat(14) { deck.add(DevCardType.KNIGHT) }
        repeat(5) { deck.add(DevCardType.VP) }
        repeat(2) { deck.add(DevCardType.ROAD_BUILDING) }
        repeat(2) { deck.add(DevCardType.YEAR_OF_PLENTY) }
        repeat(2) { deck.add(DevCardType.MONOPOLY) }
        return deck.shuffled(random)
    }

    fun canAfford(player: PlayerState, cost: Map<ResourceType, Int>): Boolean {
        return cost.all { (res, needed) -> (player.res[res] ?: 0) >= needed }
    }

    fun canAffordBundle(
        player: PlayerState,
        resCost: Map<ResourceType, Int>,
        commCost: Map<CommodityType, Int> = emptyMap()
    ): Boolean {
        return resCost.all { (res, needed) -> needed <= 0 || (player.res[res] ?: 0) >= needed } &&
            commCost.all { (comm, needed) -> needed <= 0 || (player.commodities[comm] ?: 0) >= needed }
    }

    fun spendResources(
        resMap: Map<ResourceType, Int>,
        cost: Map<ResourceType, Int>
    ): Map<ResourceType, Int> {
        val mutable = resMap.toMutableMap()
        cost.forEach { (r, n) ->
            mutable[r] = ((mutable[r] ?: 0) - n).coerceAtLeast(0)
        }
        return mutable
    }

    fun getPlayerPorts(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Set<HarborType> {
        val ports = mutableSetOf<HarborType>()
        buildings.forEach { (vid, b) ->
            if (b.owner == pid) {
                board.vertices.getOrNull(vid)?.port?.let { ports.add(it) }
            }
        }
        return ports
    }

    fun getTradeRate(
        pid: Int,
        res: ResourceType,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Int {
        val ports = getPlayerPorts(pid, board, buildings)
        if (ports.any { it.resource == res }) return 2
        if (ports.contains(HarborType.ANY)) return 3
        return 4
    }

    fun getValidSettlementVertices(
        pid: Int,
        isSetup: Boolean,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap()
    ): List<Int> {
        return board.vertices.filter { v ->
            if (!v.hexes.any { hid -> board.hexes[hid].isVisibleLand }) return@filter false
            if (buildings.containsKey(v.id) || knights.containsKey(v.id)) return@filter false
            if (v.neighbors.any { nid -> buildings.containsKey(nid) }) return@filter false
            if (isSetup) {
                if (board.expansionMode.hasSeafarers) {
                    when (board.seafarersScenario) {
                        SeafarersScenario.NEW_SHORES,
                        SeafarersScenario.FORGOTTEN_TRIBE -> {
                            return@filter v.hexes.any { hid ->
                                val h = board.hexes[hid]
                                h.isVisibleLand && h.islandId == 1
                            }
                        }
                        SeafarersScenario.THROUGH_THE_DESERT -> {
                            val touchesHomeland = v.hexes.any { hid ->
                                val h = board.hexes[hid]
                                h.isVisibleLand && h.islandId == 1
                            }
                            val touchesBeyondDesert = v.hexes.any { hid ->
                                board.hexes[hid].islandId == 2
                            }
                            return@filter touchesHomeland && !touchesBeyondDesert
                        }
                        else -> {}
                    }
                }
                return@filter true
            }
            v.edges.any { eid -> roads[eid] == pid || ships[eid]?.owner == pid }
        }.map { it.id }
    }

    fun getValidRoadEdges(
        pid: Int,
        anchorVertex: Int?,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        damagedRoads: Set<Int> = emptySet()
    ): List<Int> {
        // Earthquake Event Card rule: a player with any damaged road cannot build new roads until repaired
        if (anchorVertex == null && TradersRulesEngine.hasDamagedRoad(pid, roads, damagedRoads)) {
            return emptyList()
        }
        return board.edges.filter { e ->
            if (e.edgeTerrain == EdgeTerrain.SEA) return@filter false
            if (roads.containsKey(e.id) || ships.containsKey(e.id)) return@filter false
            if (anchorVertex != null) {
                return@filter e.v1 == anchorVertex || e.v2 == anchorVertex
            }
            listOf(e.v1, e.v2).any { vid ->
                val b = buildings[vid]
                if (b != null && b.owner == pid) return@any true
                if (b != null && b.owner != pid) return@any false // Blocked by opponent settlement
                val k = knights[vid]
                if (k != null && k.owner != pid) return@any false // Blocked by opponent knight
                board.vertices[vid].edges.any { eid -> roads[eid] == pid }
            }
        }.map { it.id }
    }

    fun getValidCityVertices(
        pid: Int,
        buildings: Map<Int, Building>
    ): List<Int> {
        return buildings.entries
            .filter { (_, b) -> b.owner == pid && b.type == BuildingType.SETTLEMENT }
            .map { it.key }
    }

    // Exact DFS Longest Road respecting enemy settlement and enemy knight splits, returning the ordered edge IDs
    fun computeLongestRoadPath(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        knights: Map<Int, KnightPiece> = emptyMap()
    ): List<Int> {
        data class AdjEdge(val to: Int, val eid: Int)
        val adj = mutableMapOf<Int, MutableList<AdjEdge>>()
        roads.forEach { (eid, owner) ->
            if (owner == pid) {
                val e = board.edges[eid]
                adj.getOrPut(e.v1) { mutableListOf() }.add(AdjEdge(e.v2, eid))
                adj.getOrPut(e.v2) { mutableListOf() }.add(AdjEdge(e.v1, eid))
            }
        }
        var bestPath = emptyList<Int>()
        val used = mutableSetOf<Int>()
        val currentPath = mutableListOf<Int>()

        fun dfs(v: Int) {
            if (currentPath.size > bestPath.size) {
                bestPath = currentPath.toList()
            }
            val nexts = adj[v] ?: emptyList()
            for (edge in nexts) {
                if (used.contains(edge.eid)) continue
                used.add(edge.eid)
                currentPath.add(edge.eid)
                val buildingBlocker = buildings[edge.to]?.let { it.owner != pid } ?: false
                val knightBlocker = knights[edge.to]?.let { it.owner != pid } ?: false
                if (buildingBlocker || knightBlocker) {
                    if (currentPath.size > bestPath.size) {
                        bestPath = currentPath.toList()
                    }
                } else {
                    dfs(edge.to)
                }
                currentPath.removeAt(currentPath.lastIndex)
                used.remove(edge.eid)
            }
        }

        for (startV in adj.keys) {
            dfs(startV)
        }
        return bestPath
    }

    fun computeLongestRoad(
        pid: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        knights: Map<Int, KnightPiece> = emptyMap()
    ): Int {
        return computeLongestRoadPath(pid, board, buildings, roads, knights).size
    }

    fun calcVP(
        pid: Int,
        includeSecret: Boolean,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?
    ): Int {
        var vp = 0
        buildings.values.forEach { b ->
            if (b.owner == pid) {
                vp += if (b.type == BuildingType.CITY) 2 else 1
            }
        }
        if (longestRoadOwner == pid) vp += 2
        if (largestArmyOwner == pid) vp += 2
        if (includeSecret) {
            val p = players.getOrNull(pid)
            if (p != null) {
                vp += (p.dev + p.newDev).count { it == DevCardType.VP }
            }
        }
        return vp
    }

    fun getStealTargets(
        hexId: Int,
        thiefId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): List<Int> {
        val hex = board.hexes.getOrNull(hexId) ?: return emptyList()
        val set = linkedSetOf<Int>()
        hex.vertices.forEach { vid ->
            val b = buildings[vid]
            if (b != null && b.owner != thiefId && players[b.owner].totalCards > 0) {
                val protected = board.tradersConfig.enableFriendlyRobber &&
                    TradersRulesEngine.isPlayerProtectedByFriendlyRobber(
                        pid = b.owner,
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
                    set.add(b.owner)
                }
            }
        }
        return set.toList()
    }

    fun scoreVertex(
        vid: Int,
        board: GameBoard
    ): Float {
        val v = board.vertices[vid]
        var score = 0f
        val seenRes = mutableSetOf<ResourceType>()
        v.hexes.forEach { hid ->
            val h = board.hexes[hid]
            if (h.isFog) return@forEach
            val res = h.terrain.resource
            val num = h.number
            if (h.terrain == TerrainType.GOLD && num != null) {
                val p = PIPS[num] ?: 0
                score += p * 4.4f + 4.0f
            } else if (h.terrain == TerrainType.LAKE) {
                // Lake produces fish on 2, 3, 11, 12 (6 total pips, Robber-proof)
                score += 6 * 3.1f + 2.5f
            } else if (res != null && num != null) {
                val p = PIPS[num] ?: 0
                score += p * 3.2f
                if (seenRes.add(res)) {
                    score += 2.8f
                }
                if (res == ResourceType.GRAIN || res == ResourceType.ORE) {
                    score += p * 0.4f
                }
            }
        }
        when (v.port) {
            HarborType.ANY -> score += if (board.tradersConfig.enableHarbormaster) 5.8f else 3.2f
            null -> {}
            else -> score += if (board.tradersConfig.enableHarbormaster) 5.0f else 2.6f
        }
        // Fishing Grounds yield discrete Fish tokens on their printed numbers (4, 5, 6, 8, 9, 10)
        board.fishingGrounds.forEach { fg ->
            if (fg.v1 == vid || fg.v2 == vid) {
                val p = PIPS[fg.number] ?: 0
                score += p * 2.5f + 1.8f
            }
        }
        return score + Random.nextFloat() * 0.6f
    }

    fun chooseAIRobberHex(
        aiId: Int,
        robberHex: Int,
        vpTarget: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?
    ): Int {
        val validIds = TradersRulesEngine.getValidRobberHexes(
            moverId = aiId,
            currentRobberHex = robberHex,
            board = board,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner
        )
        val landHexes = validIds.mapNotNull { board.hexes.getOrNull(it) }
        if (landHexes.isEmpty()) return robberHex
        var bestId = landHexes.first().id
        var bestScore = -999f
        landHexes.forEach { h ->
            var sc = (PIPS[h.number] ?: 0) * if (h.terrain == TerrainType.GOLD) 2.2f else 1.4f
            h.vertices.forEach { vid ->
                val b = buildings[vid] ?: return@forEach
                if (b.owner == aiId) {
                    sc -= 22f
                } else {
                    val mult = if (b.type == BuildingType.CITY) 2f else 1f
                    val ownerVp = calcVP(b.owner, false, players, buildings, longestRoadOwner, largestArmyOwner)
                    val vpBonus = if (ownerVp >= vpTarget - 3) 6f else 0f
                    val cardBonus = if (players[b.owner].totalCards > 0) 4f else 0f
                    sc += (8f + vpBonus) * mult + cardBonus
                }
            }
            if (sc > bestScore) {
                bestScore = sc
                bestId = h.id
            }
        }
        return bestId
    }

    /**
     * Evaluates a custom trade offer (any resource amounts offered vs requested) against AI players.
     *
     * @param giveMap Resources and quantities offered by the human player.
     * @param getMap Resources and quantities requested from the AI.
     * @param candidates List of AI PlayerStates to consider (all AI or a targeted AI).
     * @return Pair of (Accepting AI PlayerState?, Rejection Reason if null).
     */
    fun evaluateAiTradePartner(
        giveMap: Map<ResourceType, Int>,
        getMap: Map<ResourceType, Int>,
        candidates: List<PlayerState>,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        giveCommMap: Map<CommodityType, Int> = emptyMap(),
        getCommMap: Map<CommodityType, Int> = emptyMap()
    ): Pair<PlayerState?, String> {
        val activeGives = giveMap.filterValues { it > 0 }
        val activeGets = getMap.filterValues { it > 0 }
        val activeGiveComms = giveCommMap.filterValues { it > 0 }
        val activeGetComms = getCommMap.filterValues { it > 0 }

        if ((activeGives.isEmpty() && activeGiveComms.isEmpty()) ||
            (activeGets.isEmpty() && activeGetComms.isEmpty())
        ) {
            return null to "Select at least 1 card to give and 1 to receive."
        }
        if (activeGives.keys.intersect(activeGets.keys).isNotEmpty() ||
            activeGiveComms.keys.intersect(activeGetComms.keys).isNotEmpty()
        ) {
            return null to "Cannot offer and request the same card type in one trade."
        }

        // Filter AI candidates that actually possess all the requested resource + commodity amounts
        val capableCandidates = candidates.filter { ai ->
            canAffordBundle(ai, activeGets, activeGetComms)
        }

        if (capableCandidates.isEmpty()) {
            val targetLabel = if (candidates.size == 1) candidates.first().name else "No AI opponent"
            return null to "$targetLabel currently holds enough of the requested cards."
        }

        val minUtility = when (difficulty) {
            AiDifficulty.EASY -> -0.55f
            AiDifficulty.MEDIUM -> -0.05f
            AiDifficulty.HARD -> 0.20f
            AiDifficulty.MASTER -> 0.40f
        }

        var bestPartner: PlayerState? = null
        var bestUtility = Float.NEGATIVE_INFINITY

        for (ai in capableCandidates) {
            var utility = 0f

            // Value of resources the AI receives from the human player
            activeGives.forEach { (res, qty) ->
                val currentHeld = ai.res[res] ?: 0
                for (i in 0 until qty) {
                    val heldAfter = currentHeld + i
                    val cardVal = when {
                        heldAfter == 0 -> 1.45f
                        heldAfter == 1 -> 1.15f
                        heldAfter == 2 -> 0.90f
                        else -> 0.70f
                    }
                    utility += cardVal
                }
            }

            // Value of commodities the AI receives (slightly higher value for City Improvements)
            activeGiveComms.forEach { (comm, qty) ->
                val trackLv = ai.cityImprovements[comm.improvementTrack()] ?: 0
                val nextCost = (trackLv + 1).coerceAtMost(5)
                val currentHeld = ai.commodities[comm] ?: 0
                for (i in 0 until qty) {
                    val heldAfter = currentHeld + i
                    val cardVal = when {
                        trackLv < 5 && heldAfter < nextCost -> 1.55f
                        heldAfter == 0 -> 1.35f
                        else -> 0.95f
                    }
                    utility += cardVal
                }
            }

            // Cost of resources the AI gives up to the human player
            activeGets.forEach { (res, qty) ->
                val currentHeld = ai.res[res] ?: 0
                for (i in 0 until qty) {
                    val remainingBeforeGive = currentHeld - i
                    val cardCost = when {
                        remainingBeforeGive >= 3 -> 0.85f
                        remainingBeforeGive == 2 -> 1.05f
                        else -> 1.55f
                    }
                    utility -= cardCost
                }
            }

            // Cost of commodities the AI gives up
            activeGetComms.forEach { (comm, qty) ->
                val trackLv = ai.cityImprovements[comm.improvementTrack()] ?: 0
                val nextCost = (trackLv + 1).coerceAtMost(5)
                val currentHeld = ai.commodities[comm] ?: 0
                for (i in 0 until qty) {
                    val remainingBeforeGive = currentHeld - i
                    val cardCost = when {
                        trackLv < 5 && remainingBeforeGive <= nextCost -> 1.65f
                        remainingBeforeGive >= 3 -> 1.05f
                        else -> 1.35f
                    }
                    utility -= cardCost
                }
            }

            if (utility >= minUtility && utility > bestUtility) {
                bestUtility = utility
                bestPartner = ai
            }
        }

        return if (bestPartner != null) {
            bestPartner to ""
        } else {
            val who = if (candidates.size == 1) candidates.first().name else "The AI opponents"
            null to "$who declined — try offering more cards or requesting cards they have in surplus."
        }
    }

    fun formatResourceBundle(bundle: Map<ResourceType, Int>): String {
        return bundle.entries
            .filter { it.value > 0 }
            .joinToString(", ") { (res, qty) -> "$qty ${res.displayName}" }
    }

    fun formatTradeBundle(
        resBundle: Map<ResourceType, Int>,
        commBundle: Map<CommodityType, Int> = emptyMap()
    ): String {
        val parts = buildList {
            resBundle.entries.filter { it.value > 0 }.forEach { (res, qty) ->
                add("$qty ${res.displayName}")
            }
            commBundle.entries.filter { it.value > 0 }.forEach { (comm, qty) ->
                add("$qty ${comm.displayName}")
            }
        }
        return parts.joinToString(", ")
    }

    /**
     * Determines if an AI on its turn has a strategic trade it wants to offer to the entire table.
     * It looks at the AI's closest build target (City, Settlement, Dev Card, or Road) where the AI
     * is missing 1–2 cards and holds a surplus resource it can offer to the table at a better rate
     * than a 4:1 bank trade.
     *
     * @return Pair(proposerOffersMap, proposerRequestsMap) or null if no trade is needed/possible.
     */
    fun computeAiTurnTableOffer(
        ai: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean
    ): Pair<Map<ResourceType, Int>, Map<ResourceType, Int>>? {
        return computeAiTurnTableOfferClassified(
            ai = ai,
            board = board,
            buildings = buildings,
            roads = roads,
            devDeckNotEmpty = devDeckNotEmpty
        )?.let { it.offers to it.requests }
    }

    /**
     * Classifies an AI turn table offer by strategic importance:
     * - CRITICAL_BUILD: 1 card away from building a City, Settlement, or Barbarian-urgent Knight.
     * - ROUTINE_BUILD: 1-2 cards away from a Ship/Knight/Wall/Dev Card/Road, or 2 cards away from a City/Settlement.
     * - SPECULATIVE: Generic surplus rebalancing fallback (AI-to-AI only; never interrupts human).
     */
    fun computeAiTurnTableOfferClassified(
        ai: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean,
        ships: Map<Int, com.example.model.ShipPiece> = emptyMap(),
        knights: Map<Int, com.example.model.KnightPiece> = emptyMap(),
        cityWalls: Set<Int> = emptySet(),
        barbarianPosition: Int = 0,
        metropolises: Map<com.example.model.CityImprovementTrack, com.example.model.MetropolisClaim> = emptyMap(),
        damagedRoads: Set<Int> = emptySet()
    ): com.example.model.AiTurnTableOfferCandidate? {
        if (ai.totalCards < 2) return null

        val profile = AiTacticalContext.computeProductionProfile(ai.id, board, buildings)
        val isCK = board.expansionMode.hasCitiesAndKnights
        val isSeafarers = board.expansionMode.hasSeafarers

        data class BuildTarget(
            val cost: Map<ResourceType, Int>,
            val label: String,
            val isMajor: Boolean
        )

        val candidateTargets = buildList {
            if (isCK) {
                val needDefense = ExpansionAiEngine.shouldPrioritizeBarbarianDefense(
                    aiId = ai.id,
                    difficulty = AiDifficulty.HARD,
                    barbarianPosition = barbarianPosition,
                    buildings = buildings,
                    knights = knights,
                    metropolises = metropolises
                )
                val hasInactiveKnight = knights.values.any { it.owner == ai.id && !it.isActive }
                if (needDefense && hasInactiveKnight) {
                    add(BuildTarget(com.example.model.BUILD_COST_ACTIVATE_KNIGHT, "Knight Activation", isMajor = true))
                } else if (needDefense && ExpansionRulesEngine.canRecruitBasicKnight(ai.id, knights) &&
                    ExpansionRulesEngine.getValidKnightPlacementVertices(ai.id, board, buildings, roads, ships, knights).isNotEmpty()
                ) {
                    add(BuildTarget(com.example.model.BUILD_COST_KNIGHT, "Knight", isMajor = true))
                }
            }
            if (ai.citiesLeft > 0 && getValidCityVertices(ai.id, buildings).isNotEmpty()) {
                add(BuildTarget(BUILD_COST_CITY, "City", isMajor = true))
            }
            if (ai.settlementsLeft > 0 && getValidSettlementVertices(ai.id, false, board, buildings, roads, ships, knights).isNotEmpty()) {
                add(BuildTarget(BUILD_COST_SETTLEMENT, "Settlement", isMajor = true))
            }
            if (isCK && ai.totalCards >= 5 &&
                ExpansionRulesEngine.getValidCityWallVertices(ai.id, buildings, cityWalls).isNotEmpty()
            ) {
                add(BuildTarget(com.example.model.BUILD_COST_CITY_WALL, "City Wall", isMajor = false))
            }
            if (isSeafarers && ai.shipsLeft > 0 &&
                ExpansionRulesEngine.getValidShipEdges(ai.id, null, board, buildings, roads, ships, knights).isNotEmpty()
            ) {
                add(BuildTarget(com.example.model.BUILD_COST_SHIP, "Ship", isMajor = false))
            }
            if (!isCK && devDeckNotEmpty) {
                add(BuildTarget(BUILD_COST_DEV, "Dev Card", isMajor = false))
            }
            if (ai.roadsLeft > 0 && getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights, damagedRoads).isNotEmpty()) {
                add(BuildTarget(BUILD_COST_ROAD, "Road", isMajor = false))
            }
        }

        for (target in candidateTargets) {
            val cost = target.cost
            if (canAfford(ai, cost)) continue

            val missing = mutableMapOf<ResourceType, Int>()
            cost.forEach { (r, needed) ->
                val have = ai.res[r] ?: 0
                if (have < needed) {
                    missing[r] = needed - have
                }
            }
            val totalMissing = missing.values.sum()
            if (totalMissing !in 1..2) continue

            // Request the scarcest-produced missing resource first
            val reqRes = missing.keys.maxByOrNull { r ->
                AiTacticalContext.resourceScarcityWeight(r, profile)
            } ?: missing.keys.first()
            val reqQty = 1

            // Offer the most surplus / easiest-to-regenerate resource above this target's reserve
            val surplusEntry = ResourceType.entries
                .filter { it != reqRes }
                .map { r ->
                    val have = ai.res[r] ?: 0
                    val reserve = cost[r] ?: 0
                    val spare = have - reserve
                    val ease = 2.0f - AiTacticalContext.resourceScarcityWeight(r, profile)
                    Triple(r, spare, spare * 3.0f + ease)
                }
                .filter { (_, spare, _) -> spare >= 1 }
                .maxByOrNull { (_, _, score) -> score }

            if (surplusEntry != null) {
                val (offerRes, spareCount, _) = surplusEntry
                val offerQty = if (spareCount >= 3) 2 else 1
                val priority = if (target.isMajor && totalMissing == 1) {
                    com.example.model.AiTableOfferPriority.CRITICAL_BUILD
                } else {
                    com.example.model.AiTableOfferPriority.ROUTINE_BUILD
                }
                return com.example.model.AiTurnTableOfferCandidate(
                    offers = mapOf(offerRes to offerQty),
                    requests = mapOf(reqRes to reqQty),
                    priority = priority,
                    goalLabel = target.label
                )
            }
        }

        // Fallback: if AI has >= 5 cards and at least 3 of a single resource, offer 1 of that surplus for its scarcest missing resource
        val heavySurplus = ResourceType.entries
            .filter { (ai.res[it] ?: 0) >= 3 }
            .maxByOrNull { r ->
                val held = ai.res[r] ?: 0
                held * 3.0f + (2.0f - AiTacticalContext.resourceScarcityWeight(r, profile))
            }
        val scarceRes = ResourceType.entries
            .filter { it != heavySurplus && (ai.res[it] ?: 0) == 0 }
            .maxByOrNull { AiTacticalContext.resourceScarcityWeight(it, profile) }
        if (heavySurplus != null && scarceRes != null) {
            return com.example.model.AiTurnTableOfferCandidate(
                offers = mapOf(heavySurplus to 1),
                requests = mapOf(scarceRes to 1),
                priority = com.example.model.AiTableOfferPriority.SPECULATIVE,
                goalLabel = "Surplus"
            )
        }

        return null
    }

    /**
     * Evaluates whether another AI at the table wants to accept the active AI's open table broadcast offer.
     * Respects expansion-aware victory point threat blocking (won't trade with a leader near winning).
     */
    fun evaluateOtherAiTableAcceptance(
        proposerId: Int,
        proposerOffers: Map<ResourceType, Int>,
        proposerRequests: Map<ResourceType, Int>,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        vpTarget: Int,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        metropolises: Map<com.example.model.CityImprovementTrack, com.example.model.MetropolisClaim> = emptyMap(),
        merchant: com.example.model.MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): PlayerState? {
        val proposerVp = ExpansionRulesEngine.calcTotalVP(
            pid = proposerId,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        val embargoMargin = when (difficulty) {
            AiDifficulty.EASY -> 0
            AiDifficulty.MEDIUM -> 2
            AiDifficulty.HARD -> 2
            AiDifficulty.MASTER -> 3
        }
        if (proposerVp >= vpTarget - embargoMargin) return null

        val otherAis = players.filter { !it.isHuman && it.id != proposerId }
        val (partner, _) = evaluateAiTradePartner(
            giveMap = proposerOffers,
            getMap = proposerRequests,
            candidates = otherAis,
            difficulty = difficulty
        )
        return partner
    }

    /**
     * Evaluates every other AI bot at the table individually for an AI-initiated table offer,
     * returning all AI seats that are willing and able to fulfill the request.
     */
    fun evaluateAllOtherAiTableAcceptors(
        proposerId: Int,
        proposerOffers: Map<ResourceType, Int>,
        proposerRequests: Map<ResourceType, Int>,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        vpTarget: Int,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        metropolises: Map<com.example.model.CityImprovementTrack, com.example.model.MetropolisClaim> = emptyMap(),
        merchant: com.example.model.MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): List<PlayerState> {
        val proposerVp = ExpansionRulesEngine.calcTotalVP(
            pid = proposerId,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        val embargoMargin = when (difficulty) {
            AiDifficulty.EASY -> 0
            AiDifficulty.MEDIUM -> 2
            AiDifficulty.HARD -> 2
            AiDifficulty.MASTER -> 3
        }
        if (proposerVp >= vpTarget - embargoMargin) return emptyList()

        return players.filter { candidate ->
            if (candidate.isHuman || candidate.id == proposerId) return@filter false
            val (partner, _) = evaluateAiTradePartner(
                giveMap = proposerOffers,
                getMap = proposerRequests,
                candidates = listOf(candidate),
                difficulty = difficulty
            )
            partner != null
        }
    }
}


