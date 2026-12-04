package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.BoardVertex
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.GameBoard
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.ShipPiece
import com.example.model.TerrainType
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Difficulty-scaled AI decision engine for Seafarers and Cities & Knights mechanics.
 * Pure local deterministic heuristics — zero external network calls, zero cheating.
 */
object ExpansionAiEngine {

    // =========================================================================
    // SEAFARERS AI DECISIONS
    // =========================================================================

    fun chooseGoldOrAqueductResource(
        ai: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        barbarianPosition: Int,
        rng: Random = Random.Default
    ): ResourceType {
        if (difficulty == AiDifficulty.EASY) {
            return ResourceType.entries[rng.nextInt(ResourceType.entries.size)]
        }

        // If Barbarians are close and AI needs a Knight or activation, prioritize Wool/Ore/Grain
        if (board.expansionMode.hasCitiesAndKnights && barbarianPosition >= 4) {
            val activeStrength = ExpansionRulesEngine.computeActiveKnightStrength(knights)
            val barbStrength = ExpansionRulesEngine.computeBarbarianStrength(buildings)
            if (activeStrength < barbStrength) {
                val hasInactiveKnight = knights.values.any { it.owner == ai.id && !it.isActive }
                if (hasInactiveKnight && (ai.res[ResourceType.GRAIN] ?: 0) == 0) {
                    return ResourceType.GRAIN
                }
                if ((ai.res[ResourceType.ORE] ?: 0) == 0) return ResourceType.ORE
                if ((ai.res[ResourceType.WOOL] ?: 0) == 0) return ResourceType.WOOL
            }
        }

        val profile = AiTacticalContext.computeProductionProfile(ai.id, board, buildings)

        // Otherwise pick the resource closest to completing City, Settlement, Knight, or Ship
        // weighted by production scarcity so AI grabs the hardest-to-roll missing card first
        val goals = buildList {
            if (ai.citiesLeft > 0 && CatanRulesEngine.getValidCityVertices(ai.id, buildings).isNotEmpty()) {
                add(BUILD_COST_CITY)
            }
            if (ai.settlementsLeft > 0 &&
                CatanRulesEngine.getValidSettlementVertices(ai.id, false, board, buildings, roads, ships, knights).isNotEmpty()
            ) {
                add(BUILD_COST_SETTLEMENT)
            }
            if (board.expansionMode.hasCitiesAndKnights && ExpansionRulesEngine.canRecruitBasicKnight(ai.id, knights)) {
                add(BUILD_COST_KNIGHT)
            }
            if (board.expansionMode.hasSeafarers && ai.shipsLeft > 0) {
                add(BUILD_COST_SHIP)
            }
        }

        for (cost in goals) {
            val missing = cost.entries
                .filter { (res, need) -> (ai.res[res] ?: 0) < need }
                .maxByOrNull { (res, need) ->
                    val gap = need - (ai.res[res] ?: 0)
                    val scarcity = if (difficulty >= AiDifficulty.HARD) {
                        AiTacticalContext.resourceScarcityWeight(res, profile)
                    } else 1.0f
                    scarcity * 3f - gap * 0.6f
                }
            if (missing != null) return missing.key
        }

        return ResourceType.entries.maxByOrNull { r ->
            val held = ai.res[r] ?: 0
            val scarcity = AiTacticalContext.resourceScarcityWeight(r, profile)
            val cityTilt = if (r == ResourceType.ORE || r == ResourceType.GRAIN) 0.35f else 0f
            scarcity + cityTilt - held * 0.45f
        } ?: ResourceType.ORE
    }

    fun chooseShipEdge(
        aiId: Int,
        validShipEdges: List<Int>,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        rng: Random = Random.Default
    ): Int {
        if (validShipEdges.size <= 1) return validShipEdges.first()
        if (difficulty == AiDifficulty.EASY) {
            return validShipEdges[rng.nextInt(validShipEdges.size)]
        }

        val player = players[aiId]
        val currentRoute = ExpansionRulesEngine.computeLongestTradeRoute(aiId, board, buildings, roads, ships, knights)

        val foreignTargets = board.vertices.filter { v ->
            val touchesForeignLand = v.hexes.any { hid ->
                val h = board.hexes[hid]
                h.isVisibleLand && h.islandId != player.homeIslandId && h.islandId !in player.claimedIslands
            }
            touchesForeignLand && !buildings.containsKey(v.id) &&
                v.neighbors.none { buildings.containsKey(it) }
        }
        val fogHexes = board.hexes.filter { it.isFog }

        return validShipEdges.maxByOrNull { eid ->
            scoreShipEdge(
                eid = eid,
                aiId = aiId,
                player = player,
                difficulty = difficulty,
                board = board,
                buildings = buildings,
                roads = roads,
                ships = ships,
                knights = knights,
                longestRoadOwner = longestRoadOwner,
                currentRoute = currentRoute,
                foreignTargets = foreignTargets,
                fogHexes = fogHexes,
                rng = rng
            )
        } ?: validShipEdges.first()
    }

    private fun scoreShipEdge(
        eid: Int,
        aiId: Int,
        player: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        longestRoadOwner: Int?,
        currentRoute: Int,
        foreignTargets: List<BoardVertex>,
        fogHexes: List<com.example.model.HexTile>,
        rng: Random = Random.Default
    ): Float {
        val e = board.edges[eid]
        var score = 0f

        var revealsFogCount = 0
        for (ep in listOf(e.v1, e.v2)) {
            val v = board.vertices[ep]
            revealsFogCount += v.hexes.count { hid -> board.hexes[hid].isFog }
            if (!buildings.containsKey(ep) && v.neighbors.none { buildings.containsKey(it) }) {
                val touchesForeign = v.hexes.any { hid ->
                    val h = board.hexes[hid]
                    h.isVisibleLand && h.islandId != player.homeIslandId && h.islandId !in player.claimedIslands
                }
                val touchesGold = v.hexes.any { board.hexes[it].isVisibleLand && board.hexes[it].terrain == TerrainType.GOLD }
                if (touchesForeign) score += if (difficulty >= AiDifficulty.HARD) 46f else 28f
                if (touchesGold) score += if (difficulty >= AiDifficulty.HARD) 28f else 18f
            }
        }
        if (revealsFogCount > 0) {
            score += if (difficulty >= AiDifficulty.HARD) 38f else 26f
        }

        val mx = (board.vertices[e.v1].x + board.vertices[e.v2].x) / 2f
        val my = (board.vertices[e.v1].y + board.vertices[e.v2].y) / 2f
        if (foreignTargets.isNotEmpty()) {
            val minDist = foreignTargets.minOf { tv ->
                hypot((tv.x - mx).toDouble(), (tv.y - my).toDouble()).toFloat()
            }
            score += (360f - minDist).coerceAtLeast(0f) * 0.09f
        }
        if (fogHexes.isNotEmpty()) {
            val minFogDist = fogHexes.minOf { fh ->
                hypot((fh.cx - mx).toDouble(), (fh.cy - my).toDouble()).toFloat()
            }
            score += (330f - minFogDist).coerceAtLeast(0f) * 0.075f
        }

        val simShips = ships + (eid to ShipPiece(aiId, 0))
        val newRoute = ExpansionRulesEngine.computeLongestTradeRoute(aiId, board, buildings, roads, simShips, knights)
        if (newRoute > currentRoute) {
            score += if (newRoute >= 5 && longestRoadOwner != aiId) 26f else 9f
        }

        if (difficulty == AiDifficulty.MEDIUM) score += rng.nextFloat() * 4f
        return score
    }

    /**
     * Evaluates whether a Hard/Master Seafarers AI can relocate an open-ended Ship for free
     * to pivot toward a foreign island, Gold hex, or Fog tile without shrinking its Longest Trade Route.
     * Returns `Pair(sourceEdgeId, destinationEdgeId)` or `null` if no strictly better move exists.
     */
    fun chooseShipRelocation(
        aiId: Int,
        turnNumber: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        pirateHex: Int?,
        players: List<PlayerState>,
        longestRoadOwner: Int?
    ): Pair<Int, Int>? {
        if (!board.expansionMode.hasSeafarers || difficulty < AiDifficulty.HARD) return null
        val movable = ExpansionRulesEngine.getMovableShipEdges(aiId, turnNumber, board, buildings, ships, pirateHex)
        if (movable.isEmpty()) return null

        val player = players[aiId]
        val currentRoute = ExpansionRulesEngine.computeLongestTradeRoute(aiId, board, buildings, roads, ships, knights)
        val foreignTargets = board.vertices.filter { v ->
            val touchesForeignLand = v.hexes.any { hid ->
                val h = board.hexes[hid]
                h.isVisibleLand && h.islandId != player.homeIslandId && h.islandId !in player.claimedIslands
            }
            touchesForeignLand && !buildings.containsKey(v.id) &&
                v.neighbors.none { buildings.containsKey(it) }
        }
        val fogHexes = board.hexes.filter { it.isFog }
        if (foreignTargets.isEmpty() && fogHexes.isEmpty()) return null

        var bestMove: Pair<Int, Int>? = null
        var bestGain = 10f // Require a meaningful strategic improvement before relocating

        for (srcEdge in movable) {
            val baseShips = ships - srcEdge
            val srcScore = scoreShipEdge(
                eid = srcEdge,
                aiId = aiId,
                player = player,
                difficulty = difficulty,
                board = board,
                buildings = buildings,
                roads = roads,
                ships = baseShips,
                knights = knights,
                longestRoadOwner = longestRoadOwner,
                currentRoute = currentRoute,
                foreignTargets = foreignTargets,
                fogHexes = fogHexes
            )
            val dests = ExpansionRulesEngine.getValidMoveShipDestinations(
                pid = aiId,
                sourceEdgeId = srcEdge,
                board = board,
                buildings = buildings,
                roads = roads,
                ships = ships,
                knights = knights,
                pirateHex = pirateHex
            )
            for (dstEdge in dests) {
                val movedShips = baseShips + (dstEdge to ShipPiece(aiId, turnNumber))
                val newRoute = ExpansionRulesEngine.computeLongestTradeRoute(aiId, board, buildings, roads, movedShips, knights)
                // Never sacrifice Longest Road / Trade Route ownership
                if (longestRoadOwner == aiId && newRoute < currentRoute) continue
                val dstScore = scoreShipEdge(
                    eid = dstEdge,
                    aiId = aiId,
                    player = player,
                    difficulty = difficulty,
                    board = board,
                    buildings = buildings,
                    roads = roads,
                    ships = baseShips,
                    knights = knights,
                    longestRoadOwner = longestRoadOwner,
                    currentRoute = currentRoute,
                    foreignTargets = foreignTargets,
                    fogHexes = fogHexes
                )
                val gain = dstScore - srcScore
                if (gain > bestGain) {
                    bestGain = gain
                    bestMove = srcEdge to dstEdge
                }
            }
        }
        return bestMove
    }

    /**
     * Strategically decides whether an AI placing its starting route from a coastal Seafarers
     * settlement should launch a Ship instead of a Road.
     */
    fun shouldPreferStartingShip(
        aiId: Int,
        settlementVertexId: Int,
        validRoadEdges: List<Int>,
        validShipEdges: List<Int>,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        ships: Map<Int, ShipPiece>,
        players: List<PlayerState>,
        rng: Random = Random.Default
    ): Boolean {
        if (validShipEdges.isEmpty()) return false
        if (validRoadEdges.isEmpty()) return true
        if (difficulty == AiDifficulty.EASY) {
            return rng.nextFloat() < 0.45f
        }

        val player = players.getOrNull(aiId) ?: return false
        val alreadyHasShip = ships.values.any { it.owner == aiId }
        val homeIslandId = player.homeIslandId ?: board.vertices.getOrNull(settlementVertexId)
            ?.hexes?.firstNotNullOfOrNull { hid -> board.hexes[hid].takeIf { it.isVisibleLand }?.islandId }

        val foreignTargets = board.vertices.filter { v ->
            val touchesForeign = v.hexes.any { hid ->
                val h = board.hexes[hid]
                h.isVisibleLand && h.islandId != homeIslandId
            }
            touchesForeign && !buildings.containsKey(v.id) &&
                v.neighbors.none { buildings.containsKey(it) }
        }
        val fogHexes = board.hexes.filter { it.isFog }
        val goldHexes = board.hexes.filter { it.isVisibleLand && it.terrain == TerrainType.GOLD }

        val bestShipScore = validShipEdges.maxOf { eid ->
            val e = board.edges[eid]
            var sc = if (!alreadyHasShip) 14f else 4f
            val otherEnd = if (e.v1 == settlementVertexId) e.v2 else e.v1
            val v = board.vertices[otherEnd]
            if (v.hexes.any { board.hexes[it].isFog }) sc += 32f
            if (v.hexes.any { board.hexes[it].isVisibleLand && board.hexes[it].terrain == TerrainType.GOLD }) sc += 26f
            if (v.hexes.any { hid ->
                    val h = board.hexes[hid]
                    h.isVisibleLand && h.islandId != homeIslandId
                }
            ) sc += 34f

            val mx = (board.vertices[e.v1].x + board.vertices[e.v2].x) / 2f
            val my = (board.vertices[e.v1].y + board.vertices[e.v2].y) / 2f
            if (foreignTargets.isNotEmpty()) {
                val minDist = foreignTargets.minOf { tv ->
                    hypot((tv.x - mx).toDouble(), (tv.y - my).toDouble()).toFloat()
                }
                sc += (240f - minDist).coerceAtLeast(0f) * 0.14f
            }
            if (fogHexes.isNotEmpty()) {
                val minFog = fogHexes.minOf { fh ->
                    hypot((fh.cx - mx).toDouble(), (fh.cy - my).toDouble()).toFloat()
                }
                sc += (220f - minFog).coerceAtLeast(0f) * 0.14f
            }
            if (goldHexes.isNotEmpty()) {
                val minGold = goldHexes.minOf { gh ->
                    hypot((gh.cx - mx).toDouble(), (gh.cy - my).toDouble()).toFloat()
                }
                sc += (220f - minGold).coerceAtLeast(0f) * 0.11f
            }
            sc
        }

        val bestRoadScore = validRoadEdges.maxOf { eid ->
            val e = board.edges[eid]
            val otherEnd = if (e.v1 == settlementVertexId) e.v2 else e.v1
            val openTwoHopSpots = board.vertices[otherEnd].neighbors.filter { target ->
                target != settlementVertexId &&
                    !buildings.containsKey(target) &&
                    board.vertices[target].neighbors.none { buildings.containsKey(it) }
            }
            val maxSpotPips = openTwoHopSpots.maxOfOrNull { target ->
                board.vertices[target].hexes.sumOf { hid ->
                    val h = board.hexes[hid]
                    if (!h.isVisibleLand) 0 else (PIPS[h.number] ?: 0)
                }
            } ?: 0
            val portBonus = if (openTwoHopSpots.any { board.vertices[it].port != null }) 6f else 0f
            maxSpotPips * 2.4f + portBonus
        }

        val noise = if (difficulty == AiDifficulty.MEDIUM) (rng.nextFloat() - 0.5f) * 6f else 0f
        return (bestShipScore + noise) >= bestRoadScore
    }

    /**
     * Decides whether the AI should move the Pirate (on a SEA hex) instead of the Robber (on a LAND hex).
     * Returns Pair(movePirate: Boolean, targetHexId: Int), or `null` when Friendly Robber leaves no legal target.
     */
    fun chooseRobberOrPirateTarget(
        aiId: Int,
        robberHex: Int,
        pirateHex: Int?,
        vpTarget: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        ships: Map<Int, ShipPiece>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        rng: Random = Random.Default,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Pair<Boolean, Int>? {
        val robberTarget = AiStrategyEngine.chooseRobberHexOrNull(
            aiId = aiId,
            robberHex = robberHex,
            vpTarget = vpTarget,
            difficulty = difficulty,
            board = board,
            buildings = buildings,
            players = players,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            rng = rng,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )

        if (!board.expansionMode.hasSeafarers) return robberTarget?.let { false to it }

        val oppVps = players.filter { it.id != aiId }.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
        }
        val topOppVp = oppVps.values.maxOrNull() ?: 0

        val validPirateIds = TradersRulesEngine.getValidPirateHexes(
            moverId = aiId,
            currentPirateHex = pirateHex,
            board = board,
            players = players,
            buildings = buildings,
            ships = ships,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        val seaCandidates = validPirateIds.mapNotNull { board.hexes.getOrNull(it) }
        val bestSea = seaCandidates.mapNotNull { h ->
            val oppShipOwners = h.edges.mapNotNull { eid -> ships[eid]?.owner?.takeIf { it != aiId } }
            val ownShips = h.edges.count { eid -> ships[eid]?.owner == aiId }
            if (oppShipOwners.isEmpty() || ownShips > 0) return@mapNotNull null
            val stealCount = ExpansionRulesEngine.getPirateStealTargets(
                hexId = h.id,
                thiefId = aiId,
                board = board,
                ships = ships,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant,
                harbormasterOwner = harbormasterOwner
            ).size
            val leaderTouch = oppShipOwners.any { (oppVps[it] ?: 0) == topOppVp && topOppVp >= 3 }
            val leaderBonus = if (leaderTouch && difficulty >= AiDifficulty.HARD) 9f else 0f
            h.id to (oppShipOwners.size * 9f + stealCount * 7f + leaderBonus)
        }.maxByOrNull { it.second }

        if (robberTarget == null) {
            if (bestSea != null) return true to bestSea.first
            return validPirateIds.firstOrNull()?.let { true to it }
        }

        val robberOppBuildings = board.hexes[robberTarget].vertices.count { vid ->
            buildings[vid]?.owner?.let { it != aiId } == true
        }
        if (bestSea != null && (robberOppBuildings == 0 || (difficulty >= AiDifficulty.HARD && bestSea.second >= 24f))) {
            return true to bestSea.first
        }
        return false to robberTarget
    }

    // =========================================================================
    // CITIES & KNIGHTS AI DECISIONS — KNIGHT TACTICS & BARBARIAN DEFENSE
    // =========================================================================

    fun shouldPrioritizeBarbarianDefense(
        aiId: Int,
        difficulty: AiDifficulty,
        barbarianPosition: Int,
        buildings: Map<Int, Building>,
        knights: Map<Int, KnightPiece>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>
    ): Boolean {
        val hasVulnerableCity = ExpansionRulesEngine.getPillagableCities(aiId, buildings, metropolises).isNotEmpty()
        if (!hasVulnerableCity) return false
        val barbStrength = ExpansionRulesEngine.computeBarbarianStrength(buildings)
        val activeStrength = ExpansionRulesEngine.computeActiveKnightStrength(knights)
        val myActive = ExpansionRulesEngine.computePlayerActiveKnightStrength(aiId, knights)
        val dangerThreshold = when (difficulty) {
            AiDifficulty.EASY -> 6
            AiDifficulty.MEDIUM -> 5
            AiDifficulty.HARD -> 4
            AiDifficulty.MASTER -> 3
        }
        return barbarianPosition >= dangerThreshold && (activeStrength < barbStrength || myActive == 0)
    }

    /**
     * Checks whether deactivating [knight] right now would dangerously expose [aiId]'s cities to
     * an imminent Barbarian raid (position >= 6).
     */
    private fun wouldEndangerBarbarianDefense(
        aiId: Int,
        knight: KnightPiece,
        barbarianPosition: Int,
        buildings: Map<Int, Building>,
        knights: Map<Int, KnightPiece>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>
    ): Boolean {
        if (barbarianPosition < 6) return false
        if (ExpansionRulesEngine.getPillagableCities(aiId, buildings, metropolises).isEmpty()) return false
        val barbStrength = ExpansionRulesEngine.computeBarbarianStrength(buildings)
        val activeNow = ExpansionRulesEngine.computeActiveKnightStrength(knights)
        val activeAfter = activeNow - knight.strength
        val myActiveAfter = ExpansionRulesEngine.computePlayerActiveKnightStrength(aiId, knights) - knight.strength
        return activeAfter < barbStrength && myActiveAfter <= 0
    }

    /**
     * Picks an active knight vertex owned by [aiId] that should chase the Robber away this turn.
     * Prioritizes clearing the Robber off own high-pip hexes (or relocating it onto the leader on Master)
     * while avoiding leaving cities undefended when Barbarians are at the gates.
     */
    fun chooseKnightRobberChaseVertex(
        aiId: Int,
        robberHex: Int,
        turnNumber: Int,
        difficulty: AiDifficulty,
        barbarianPosition: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        knights: Map<Int, KnightPiece>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        rng: Random = Random.Default
    ): Int? {
        if (!board.expansionMode.hasCitiesAndKnights || robberHex < 0) return null
        val eligible = knights.entries.filter { (vid, k) ->
            k.owner == aiId &&
                ExpansionRulesEngine.canKnightChaseRobber(vid, robberHex, board, knights, turnNumber) &&
                !wouldEndangerBarbarianDefense(aiId, k, barbarianPosition, buildings, knights, metropolises)
        }
        if (eligible.isEmpty()) return null

        val rHex = board.hexes.getOrNull(robberHex) ?: return null
        val ownPipsBlocked = rHex.vertices.sumOf { vid ->
            val b = buildings[vid]
            if (b?.owner == aiId) {
                (PIPS[rHex.number] ?: 0) * (if (b.type == BuildingType.CITY) 2 else 1)
            } else 0
        }

        val shouldChase = when (difficulty) {
            AiDifficulty.EASY -> ownPipsBlocked >= 6 && rng.nextFloat() < 0.45f
            AiDifficulty.MEDIUM -> ownPipsBlocked >= 3
            AiDifficulty.HARD -> ownPipsBlocked > 0
            AiDifficulty.MASTER -> ownPipsBlocked > 0 || barbarianPosition <= 4
        }
        if (!shouldChase) return null

        // Prefer spending the lowest-strength eligible knight to preserve stronger knights for Barbarian defense
        return eligible.minByOrNull { it.value.strength }?.key
    }

    /**
     * Picks a tactical active-knight move `Pair(fromVid, toVid)` for Hard/Master AI:
     * 1. Displace a weaker enemy knight (prioritizing the VP leader's knights).
     * 2. Move adjacent to the Robber when the Robber blocks an AI-owned producing hex.
     * 3. Cut an opponent's road expansion lane or guard a contested settlement spot.
     */
    fun chooseKnightMoveAction(
        aiId: Int,
        robberHex: Int,
        turnNumber: Int,
        difficulty: AiDifficulty,
        barbarianPosition: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        knights: Map<Int, KnightPiece>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        ships: Map<Int, ShipPiece> = emptyMap(),
        harbormasterOwner: Int? = null
    ): Pair<Int, Int>? {
        if (!board.expansionMode.hasCitiesAndKnights || difficulty < AiDifficulty.HARD) return null

        val oppVps = players.filter { it.id != aiId }.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
        }
        val topOppVp = oppVps.values.maxOrNull() ?: 0
        val robberBlocksMine = robberHex >= 0 &&
            board.hexes.getOrNull(robberHex)?.vertices?.any { buildings[it]?.owner == aiId } == true

        var bestMove: Pair<Int, Int>? = null
        var bestScore = 16f // Minimum tactical threshold so knights don't deactivate pointlessly

        for ((fromVid, k) in knights) {
            if (k.owner != aiId || !k.canPerformAction(turnNumber)) continue
            if (wouldEndangerBarbarianDefense(aiId, k, barbarianPosition, buildings, knights, metropolises)) continue

            val alreadyNextToRobber = robberHex >= 0 &&
                robberHex in (board.vertices.getOrNull(fromVid)?.hexes ?: emptyList())
            val dests = ExpansionRulesEngine.getValidKnightMoveVertices(
                fromVid = fromVid,
                pid = aiId,
                strength = k.strength,
                board = board,
                buildings = buildings,
                roads = roads,
                knights = knights,
                ships = ships
            )
            for (toVid in dests) {
                var sc = 0f
                val targetKnight = knights[toVid]
                if (targetKnight != null && targetKnight.owner != aiId && targetKnight.strength < k.strength) {
                    val isLeader = (oppVps[targetKnight.owner] ?: 0) == topOppVp && topOppVp >= 3
                    sc += 34f + targetKnight.strength * 10f + (if (isLeader) 14f else 0f)
                }

                val vTo = board.vertices[toVid]
                if (robberBlocksMine && !alreadyNextToRobber && robberHex in vTo.hexes) {
                    val rPips = PIPS[board.hexes[robberHex].number] ?: 0
                    sc += 22f + rPips * 2.5f
                }

                // Cut an opponent road or occupy a high-pip open settlement vertex adjacent to an opponent's road
                val oppRoadCount = vTo.edges.count { eid ->
                    val owner = roads[eid]
                    owner != null && owner != aiId
                }
                if (oppRoadCount >= 2) {
                    // Splitting a continuous opponent road chain!
                    sc += if (difficulty == AiDifficulty.MASTER) 28f else 20f
                } else if (oppRoadCount == 1 && !buildings.containsKey(toVid) &&
                    vTo.neighbors.none { buildings.containsKey(it) } &&
                    difficulty == AiDifficulty.MASTER
                ) {
                    val spotPips = vTo.hexes.sumOf { hid -> PIPS[board.hexes[hid].number] ?: 0 }
                    if (spotPips >= 9) sc += 18f + (spotPips - 9) * 1.5f
                }

                // Slight preference to move a weaker knight when scores tie
                sc -= k.strength * 1.5f

                if (sc > bestScore) {
                    bestScore = sc
                    bestMove = fromVid to toVid
                }
            }
        }
        return bestMove
    }

    fun chooseKnightPlacementVertex(
        aiId: Int,
        validVertices: List<Int>,
        robberHex: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        rng: Random = Random.Default,
        roads: Map<Int, Int> = emptyMap()
    ): Int {
        if (validVertices.size <= 1) return validVertices.first()
        return validVertices.maxByOrNull { vid ->
            val v = board.vertices[vid]
            var score = 0f
            // Prefer placing near Robber hex so knight can chase Robber next turn
            if (robberHex in v.hexes) score += 20f
            // Prefer cutting an opponent's road expansion
            val oppRoads = v.edges.count { eid -> roads[eid]?.let { it != aiId } == true }
            if (oppRoads > 0) score += 12f * oppRoads
            // Prefer vertices touching own productive hexes to guard them
            v.hexes.forEach { hid ->
                val h = board.hexes[hid]
                if (h.vertices.any { buildings[it]?.owner == aiId }) {
                    score += (PIPS[h.number] ?: 0) * 1.6f
                }
            }
            score + rng.nextFloat() * 2f
        } ?: validVertices.first()
    }

    // =========================================================================
    // CITIES & KNIGHTS — PRE-ROLL ALCHEMIST OPTIMIZER
    // =========================================================================

    /**
     * Selects the optimal `(yellowDie, redDie)` pair when an AI plays the Alchemist Progress Card
     * before rolling in Cities & Knights. Maximizes `(own harvest - leader threat harvest)`,
     * avoids rolling 7 when over own hand limit, and optimizes the red die for Progress Card draws.
     */
    fun chooseAlchemistDice(
        aiId: Int,
        difficulty: AiDifficulty,
        robberHex: Int,
        vpTarget: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        cityWalls: Set<Int>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        harbormasterOwner: Int? = null
    ): Pair<Int, Int>? {
        if (difficulty == AiDifficulty.EASY) return null
        val ai = players.getOrNull(aiId) ?: return null
        val mySafeLimit = ExpansionRulesEngine.getHandLimit(aiId, buildings, cityWalls)
        val myMaxTrackLv = ai.cityImprovements.values.maxOrNull() ?: 0

        val oppVps = players.filter { it.id != aiId }.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
        }
        val topOppVp = oppVps.values.maxOrNull() ?: 0
        val leaderId = oppVps.maxByOrNull { it.value }?.key
        val oppWeight = when (difficulty) {
            AiDifficulty.MEDIUM -> 0.45f
            AiDifficulty.HARD -> 0.85f
            AiDifficulty.MASTER -> 1.15f
            AiDifficulty.EASY -> 0.2f
        }

        var bestPair: Pair<Int, Int>? = null
        var bestScore = Float.NEGATIVE_INFINITY

        for (d1 in 1..6) {
            for (d2 in 1..6) {
                val sum = d1 + d2
                var sc = 0f

                if (sum == 7) {
                    if (ai.totalCards > mySafeLimit) {
                        sc -= 80f // Never rob ourselves!
                    } else {
                        // Rolling 7 is great if the leader is over their safe hand limit
                        val leaderOver = leaderId?.let { lid ->
                            val lp = players[lid]
                            lp.totalCards > ExpansionRulesEngine.getHandLimit(lid, buildings, cityWalls)
                        } == true
                        val totalOppOver = players.count { p ->
                            p.id != aiId && p.totalCards > ExpansionRulesEngine.getHandLimit(p.id, buildings, cityWalls)
                        }
                        sc += if (leaderOver) 22f else 0f
                        sc += totalOppOver * 10f - 4f
                    }
                } else {
                    for (h in board.hexes) {
                        if (!h.isVisibleLand || h.id == robberHex || h.number != sum) continue
                        val isGold = h.terrain == TerrainType.GOLD
                        val hasComm = h.terrain.commodity != null
                        h.vertices.forEach { vid ->
                            val b = buildings[vid] ?: return@forEach
                            val yieldVal = when {
                                isGold && b.type == BuildingType.CITY -> 11f
                                isGold -> 6f
                                b.type == BuildingType.CITY && hasComm -> 10.5f // 1 res + 1 commodity!
                                b.type == BuildingType.CITY -> 8.5f
                                else -> 4.5f
                            }
                            if (b.owner == aiId) {
                                sc += yieldVal
                            } else {
                                val isLeader = (oppVps[b.owner] ?: 0) == topOppVp && topOppVp >= 3
                                val nearWin = (oppVps[b.owner] ?: 0) >= vpTarget - 2
                                val mult = oppWeight * (if (isLeader) 1.35f else 1.0f) * (if (nearWin) 1.3f else 1.0f)
                                sc -= yieldVal * mult
                            }
                        }
                    }
                }

                // Red die (d2) determines C&K Progress Card draws on Trade/Politics/Science event rolls:
                // d2 <= (trackLevel + 1) triggers a draw! Prefer red die values within our highest track reach.
                if (myMaxTrackLv > 0 && d2 <= myMaxTrackLv + 1) {
                    sc += if (difficulty == AiDifficulty.MASTER) 3.5f else 2.0f
                }

                if (sc > bestScore) {
                    bestScore = sc
                    bestPair = d1 to d2
                }
            }
        }

        // Only burn Alchemist if the chosen roll gives strong positive value
        return if (bestScore >= 8f) bestPair else null
    }

    // =========================================================================
    // CITIES & KNIGHTS — CITY IMPROVEMENTS, PROGRESS CARDS & SMART RETURNS
    // =========================================================================

    fun chooseCityImprovementTrack(
        ai: PlayerState,
        difficulty: AiDifficulty,
        buildings: Map<Int, Building>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        craneDiscountActive: Boolean
    ): CityImprovementTrack? {
        val available = CityImprovementTrack.entries.filter { track ->
            ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = ai.id,
                track = track,
                player = ai,
                buildings = buildings,
                craneDiscountActive = craneDiscountActive,
                metropolises = metropolises
            )
        }
        if (available.isEmpty()) return null

        val archetype = AiTacticalContext.archetypeForSeat(ai.id)
        return available.maxByOrNull { track ->
            val lv = ai.cityImprovements[track] ?: 0
            val nextLv = lv + 1
            var score = 10f
            val existingMetro = metropolises[track]
            if (nextLv == 4 && existingMetro == null) score += 65f
            if (nextLv == 5 && existingMetro != null && existingMetro.ownerId != ai.id) score += 80f
            if (nextLv == 3) {
                score += when (track) {
                    CityImprovementTrack.SCIENCE -> 36f
                    CityImprovementTrack.TRADE -> 30f
                    CityImprovementTrack.POLITICS -> 26f
                }
            }
            if (difficulty >= AiDifficulty.HARD) {
                score += (5 - nextLv) * 2.5f
                if (archetype == AiArchetype.MERCANTILE_DEV && track == CityImprovementTrack.TRADE) score += 4f
                if (archetype == AiArchetype.CITY_HARBOR && track == CityImprovementTrack.SCIENCE) score += 4f
                if (archetype == AiArchetype.ROAD_EXPANDER && track == CityImprovementTrack.POLITICS) score += 4f
            }
            score
        }
    }

    fun chooseBarbarianPillageCity(
        cityVertices: List<Int>,
        board: GameBoard
    ): Int {
        if (cityVertices.size <= 1) return cityVertices.first()
        return cityVertices.minByOrNull { vid ->
            board.vertices[vid].hexes.sumOf { hid ->
                val h = board.hexes[hid]
                val pips = PIPS[h.number] ?: 0
                val commBonus = if (h.terrain.commodity != null) 2 else 0
                pips + commBonus
            }
        } ?: cityVertices.first()
    }

    /**
     * Impact-scored Progress Card selector replacing the old arbitrary first-match loop.
     * Scores every playable card in [ai.progressCards] against live board state and picks
     * the highest-impact play first (e.g., harvesting Irrigation/Mining before building,
     * disrupting the VP leader with Saboteur/Spy/Master Merchant/Diplomat/Deserter, etc.).
     */
    fun chooseProgressCardToPlay(
        ai: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        cityWalls: Set<Int>,
        players: List<PlayerState>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        robberHex: Int = board.desertHexId,
        harbormasterOwner: Int? = null,
        damagedRoads: Set<Int> = emptySet()
    ): ProgressCardType? {
        val playable = ai.progressCards.filter { !it.isVictoryPoint && it != ProgressCardType.ALCHEMIST }
        if (playable.isEmpty()) return null

        val myVp = ExpansionRulesEngine.calcTotalVP(
            ai.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
        )
        val oppVps = players.filter { it.id != ai.id }.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
        }
        val topOppVp = oppVps.values.maxOrNull() ?: 0

        val scored = playable.mapNotNull { card ->
            val sc = scoreProgressCardPlay(
                card = card,
                ai = ai,
                myVp = myVp,
                oppVps = oppVps,
                topOppVp = topOppVp,
                difficulty = difficulty,
                board = board,
                buildings = buildings,
                roads = roads,
                ships = ships,
                knights = knights,
                cityWalls = cityWalls,
                players = players,
                metropolises = metropolises,
                merchant = merchant,
                longestRoadOwner = longestRoadOwner,
                robberHex = robberHex,
                harbormasterOwner = harbormasterOwner,
                damagedRoads = damagedRoads
            )
            if (sc > 0f) card to sc else null
        }.sortedByDescending { it.second }

        return scored.firstOrNull()?.first
    }

    private fun scoreProgressCardPlay(
        card: ProgressCardType,
        ai: PlayerState,
        myVp: Int,
        oppVps: Map<Int, Int>,
        topOppVp: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        cityWalls: Set<Int>,
        players: List<PlayerState>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        longestRoadOwner: Int?,
        robberHex: Int,
        harbormasterOwner: Int?,
        damagedRoads: Set<Int>
    ): Float = when (card) {
        ProgressCardType.IRRIGATION -> {
            val fields = board.hexes.count { h ->
                h.terrain == TerrainType.FIELDS && h.vertices.any { buildings[it]?.owner == ai.id }
            }
            if (fields > 0) 44f + fields * 18f else 0f
        }
        ProgressCardType.MINING -> {
            val mountains = board.hexes.count { h ->
                h.terrain == TerrainType.MOUNTAINS && h.vertices.any { buildings[it]?.owner == ai.id }
            }
            if (mountains > 0) 46f + mountains * 20f else 0f
        }
        ProgressCardType.MEDICINE -> {
            val canCityDiscounted = ai.citiesLeft > 0 &&
                CatanRulesEngine.getValidCityVertices(ai.id, buildings).isNotEmpty() &&
                (ai.res[ResourceType.ORE] ?: 0) >= 2 &&
                (ai.res[ResourceType.GRAIN] ?: 0) >= 1
            if (canCityDiscounted) 92f else 0f
        }
        ProgressCardType.CRANE -> {
            val canUpgrade = CityImprovementTrack.entries.any { t ->
                ExpansionRulesEngine.canUpgradeCityImprovement(
                    pid = ai.id,
                    track = t,
                    player = ai,
                    buildings = buildings,
                    craneDiscountActive = true,
                    metropolises = metropolises
                )
            }
            if (canUpgrade) 82f else 0f
        }
        ProgressCardType.MERCHANT -> {
            val validHexes = ExpansionRulesEngine.getValidMerchantHexes(ai.id, board, buildings)
            if (validHexes.isEmpty()) 0f
            else if (merchant?.ownerId != ai.id) 88f // Grants +1 VP immediately!
            else 18f // Already own Merchant; only move if helpful
        }
        ProgressCardType.DESERTER -> {
            val targets = ExpansionRulesEngine.getDeserterTargetKnights(ai.id, knights)
            if (targets.isEmpty()) 0f
            else {
                val maxStr = targets.maxOf { knights[it]?.strength ?: 1 }
                62f + maxStr * 14f
            }
        }
        ProgressCardType.MASTER_MERCHANT -> {
            val targets = players.filter { p ->
                p.id != ai.id && p.totalCards >= 2 && (oppVps[p.id] ?: 0) > myVp
            }
            if (targets.isEmpty()) 0f else 78f
        }
        ProgressCardType.SPY -> {
            val targets = players.filter { p ->
                p.id != ai.id && p.progressCards.any { !it.isVictoryPoint }
            }
            if (targets.isEmpty()) 0f else 72f
        }
        ProgressCardType.RESOURCE_MONOPOLY -> {
            val bestRes = chooseBestResourceMonopoly(ai.id, players)
            val gain = players.filter { it.id != ai.id }.sumOf { minOf(2, it.res[bestRes] ?: 0) }
            when {
                gain <= 0 -> 0f
                difficulty == AiDifficulty.MASTER && gain == 1 -> 0f
                else -> 40f + gain * 14f
            }
        }
        ProgressCardType.TRADE_MONOPOLY -> {
            val bestComm = chooseBestCommodityMonopoly(ai.id, players)
            val gain = players.filter { it.id != ai.id }.count { (it.commodities[bestComm] ?: 0) > 0 }
            if (gain > 0) 52f + gain * 18f else 0f
        }
        ProgressCardType.WARLORD -> {
            val inactiveCount = knights.values.count { it.owner == ai.id && !it.isActive }
            if (inactiveCount > 0) 48f + inactiveCount * 16f else 0f
        }
        ProgressCardType.SMITH -> {
            val promotableCount = knights.keys.count { vid ->
                ExpansionRulesEngine.canPromoteKnight(vid, ai.id, ai, knights, turnNumber = 0, ignoreTurnLimit = true)
            }
            if (promotableCount > 0) 50f + minOf(2, promotableCount) * 18f else 0f
        }
        ProgressCardType.ROAD_BUILDING -> {
            val hasRoad = ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights, damagedRoads).isNotEmpty()
            val hasShip = board.expansionMode.hasSeafarers && ai.shipsLeft > 0 &&
                ExpansionRulesEngine.getValidShipEdges(ai.id, null, board, buildings, roads, ships, knights).isNotEmpty()
            if (hasRoad || hasShip) 66f else 0f
        }
        ProgressCardType.ENGINEER -> {
            if (ExpansionRulesEngine.getValidCityWallVertices(ai.id, buildings, cityWalls).isNotEmpty()) 58f else 0f
        }
        ProgressCardType.SABOTEUR -> {
            val affected = players.filter { p ->
                p.id != ai.id && p.totalCards >= 2 && (oppVps[p.id] ?: 0) >= myVp
            }
            val totalDropped = affected.sumOf { it.totalCards / 2 }
            when {
                affected.isEmpty() -> 0f
                difficulty >= AiDifficulty.HARD && totalDropped < 2 -> 0f
                else -> 42f + totalDropped * 11f
            }
        }
        ProgressCardType.BISHOP -> {
            if (robberHex < 0) return 0f
            val targetHex = AiStrategyEngine.chooseRobberHexOrNull(
                ai.id, robberHex, 13, difficulty, board, buildings, players, longestRoadOwner, null,
                metropolises = metropolises, merchant = merchant, harbormasterOwner = harbormasterOwner
            ) ?: return 0f
            val victims = CatanRulesEngine.getStealTargets(
                hexId = targetHex,
                thiefId = ai.id,
                board = board,
                buildings = buildings,
                players = players,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = null,
                metropolises = metropolises,
                merchant = merchant,
                harbormasterOwner = harbormasterOwner
            ).size
            36f + victims * 18f
        }
        ProgressCardType.COMMERCIAL_HARBOR -> {
            if (ai.totalResources > 0 && players.any { it.id != ai.id && it.totalCommodities > 0 }) 60f else 0f
        }
        ProgressCardType.INTRIGUE -> {
            if (ExpansionRulesEngine.getIntrigueTargetKnights(ai.id, board, roads, knights).isNotEmpty()) 54f else 0f
        }
        ProgressCardType.DIPLOMAT -> {
            val oppRemovable = ExpansionRulesEngine.getRemovableDiplomatRoads(board, buildings, roads)
                .filter { eid -> roads[eid] != ai.id }
            if (oppRemovable.isNotEmpty() && difficulty >= AiDifficulty.MEDIUM) {
                val hitsLongest = oppRemovable.any { roads[it] == longestRoadOwner }
                if (hitsLongest) 64f else 44f
            } else 0f
        }
        ProgressCardType.INVENTOR -> {
            val swap = chooseInventorSwap(ai.id, difficulty, board, buildings, oppVps, topOppVp)
            if (swap != null) 56f else 0f
        }
        else -> 0f
    }

    // =========================================================================
    // LEADER-TARGETED PROGRESS CARD EXECUTION HELPERS
    // =========================================================================

    fun chooseDiplomatRoadTarget(
        aiId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        knights: Map<Int, KnightPiece> = emptyMap(),
        harbormasterOwner: Int? = null
    ): Int? {
        val oppRemovable = ExpansionRulesEngine.getRemovableDiplomatRoads(board, buildings, roads)
            .filter { eid -> roads[eid] != aiId }
        if (oppRemovable.isEmpty()) return null

        return oppRemovable.maxByOrNull { eid ->
            val owner = roads[eid]!!
            val ownerVp = ExpansionRulesEngine.calcTotalVP(
                owner, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
            val curLen = CatanRulesEngine.computeLongestRoad(owner, board, buildings, roads, knights)
            val newLen = CatanRulesEngine.computeLongestRoad(owner, board, buildings, roads - eid, knights)
            val shrinksRoad = (curLen - newLen).coerceAtLeast(0)
            val breaksLongest = owner == longestRoadOwner && shrinksRoad > 0
            ownerVp * 10 + shrinksRoad * 18 + (if (breaksLongest) 45 else 0)
        }
    }

    fun chooseMerchantHex(
        aiId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        player: PlayerState
    ): Int? {
        val validHexes = ExpansionRulesEngine.getValidMerchantHexes(aiId, board, buildings)
        if (validHexes.isEmpty()) return null
        val profile = AiTacticalContext.computeProductionProfile(aiId, board, buildings)
        return validHexes.maxByOrNull { hid ->
            val h = board.hexes[hid]
            val res = h.terrain.resource
            val pips = PIPS[h.number] ?: 0
            val ownResPips = res?.let { profile.resourcePips[it] ?: 0 } ?: 0
            val heldNow = res?.let { player.res[it] ?: 0 } ?: 0
            // Merchant grants 2:1 bank trades on this hex's resource — place on our highest-volume resource!
            ownResPips * 3.0f + heldNow * 4.0f + pips * 1.2f
        }
    }

    fun chooseSpyTarget(
        aiId: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        harbormasterOwner: Int? = null
    ): Int? {
        return players
            .filter { it.id != aiId && it.progressCards.any { c -> !c.isVictoryPoint } }
            .maxByOrNull { p ->
                val vp = ExpansionRulesEngine.calcTotalVP(
                    p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
                )
                vp * 20 + p.progressCards.count { !it.isVictoryPoint } * 5
            }?.id
    }

    fun chooseMasterMerchantTarget(
        aiId: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        harbormasterOwner: Int? = null
    ): Int? {
        val myVp = ExpansionRulesEngine.calcTotalVP(
            aiId, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
        )
        return players
            .filter { p ->
                p.id != aiId && p.totalCards >= 2 &&
                    ExpansionRulesEngine.calcTotalVP(
                        p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
                    ) > myVp
            }
            .maxByOrNull { p ->
                val vp = ExpansionRulesEngine.calcTotalVP(
                    p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
                )
                vp * 25 + p.totalCards * 3 + p.totalCommodities * 5
            }?.id
    }

    /**
     * Picks `(victimId, giveResource, takeCommodity)` for AI playing Commercial Harbor.
     * Gives away its most surplus/high-production resource to steal the commodity closest to upgrading a track.
     */
    fun chooseCommercialHarborAction(
        ai: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        harbormasterOwner: Int? = null
    ): Triple<Int, ResourceType, CommodityType>? {
        val profile = AiTacticalContext.computeProductionProfile(ai.id, board, buildings)
        val giveRes = ResourceType.entries
            .filter { (ai.res[it] ?: 0) > 0 }
            .maxByOrNull { r ->
                val held = ai.res[r] ?: 0
                val scarcity = AiTacticalContext.resourceScarcityWeight(r, profile)
                held * 3f + (1.8f - scarcity) * 2f
            } ?: return null

        val bestTarget = players
            .filter { it.id != ai.id && it.totalCommodities > 0 }
            .flatMap { opp ->
                val oppVp = ExpansionRulesEngine.calcTotalVP(
                    opp.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
                )
                CommodityType.entries
                    .filter { (opp.commodities[it] ?: 0) > 0 }
                    .map { comm ->
                        val track = CityImprovementTrack.entries.first { it.commodity == comm }
                        val curLv = ai.cityImprovements[track] ?: 0
                        val myHeld = ai.commodities[comm] ?: 0
                        val need = ExpansionRulesEngine.getImprovementCost(curLv, craneDiscountActive = false)
                        val completesUpgrade = (myHeld + 1) >= need
                        val score = oppVp * 4 + (if (completesUpgrade) 35 else 0) + (if (curLv in 2..3) 18 else 6)
                        Triple(opp.id, giveRes, comm) to score
                    }
            }
            .maxByOrNull { it.second }
            ?.first

        return bestTarget
    }

    /**
     * Picks two valid Inventor hexes `(ownWeakHexId, oppStrongHexId)` to swap number tokens
     * so AI upgrades a weak number on its own hex while downgrading an opponent's strong hex.
     */
    fun chooseInventorSwap(
        aiId: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        oppVps: Map<Int, Int>,
        topOppVp: Int
    ): Pair<Int, Int>? {
        if (difficulty == AiDifficulty.EASY) return null
        val validHexIds = ExpansionRulesEngine.getValidInventorHexes(board)
        if (validHexIds.size < 2) return null

        // Own hex with lowest pips (that opponents don't share heavily)
        val ownWeak = validHexIds.mapNotNull { hid ->
            val h = board.hexes[hid]
            val ownWeight = h.vertices.sumOf { vid ->
                val b = buildings[vid]
                if (b?.owner == aiId) (if (b.type == BuildingType.CITY) 2 else 1) else 0
            }
            val oppWeight = h.vertices.sumOf { vid ->
                val b = buildings[vid]
                if (b != null && b.owner != aiId) (if (b.type == BuildingType.CITY) 2 else 1) else 0
            }
            if (ownWeight <= oppWeight) return@mapNotNull null
            val pips = PIPS[h.number] ?: 0
            if (pips >= 4) return@mapNotNull null // Already a 5 or 9
            Triple(hid, pips, ownWeight - oppWeight)
        }.minByOrNull { it.second * 10 - it.third * 3 } ?: return null

        // Opponent-only (or neutral) hex with highest pips
        val oppStrong = validHexIds.mapNotNull { hid ->
            if (hid == ownWeak.first) return@mapNotNull null
            val h = board.hexes[hid]
            val pips = PIPS[h.number] ?: 0
            if (pips <= ownWeak.second) return@mapNotNull null
            val ownWeight = h.vertices.count { buildings[it]?.owner == aiId }
            if (ownWeight > 0) return@mapNotNull null
            val oppThreat = h.vertices.sumOf { vid ->
                val b = buildings[vid] ?: return@sumOf 0
                val isLeader = (oppVps[b.owner] ?: 0) == topOppVp && topOppVp >= 3
                val mult = if (b.type == BuildingType.CITY) 2 else 1
                mult * (if (isLeader) 3 else 1)
            }
            Triple(hid, pips, oppThreat)
        }.maxByOrNull { (it.second - ownWeak.second) * 12 + it.third * 8 } ?: return null

        return ownWeak.first to oppStrong.first
    }

    fun chooseBestCommodityMonopoly(aiId: Int, players: List<PlayerState>): CommodityType {
        val ai = players.getOrNull(aiId)
        return CommodityType.entries.maxByOrNull { c ->
            val gain = players.filter { it.id != aiId }.count { (it.commodities[c] ?: 0) > 0 }
            val track = CityImprovementTrack.entries.first { it.commodity == c }
            val lv = ai?.cityImprovements?.get(track) ?: 0
            val trackBoost = if (lv in 2..3) 1.5f else 0f
            gain * 10f + (if (gain > 0) trackBoost else 0f)
        } ?: CommodityType.CLOTH
    }

    fun chooseBestResourceMonopoly(aiId: Int, players: List<PlayerState>): ResourceType {
        return ResourceType.entries.maxByOrNull { r ->
            players.filter { it.id != aiId }.sumOf { minOf(2, it.res[r] ?: 0) }
        } ?: ResourceType.ORE
    }

    /**
     * Picks the lowest-priority ordinary Progress Card index in [ai.progressCards] to return
     * face down to the bottom of its matching colored deck when [ai] exceeds the 4-card hand limit.
     */
    fun chooseProgressCardToReturn(ai: PlayerState): Int {
        val ordinaryIndices = ai.progressCards.indices.filter { !ai.progressCards[it].isVictoryPoint }
        if (ordinaryIndices.isEmpty()) return -1

        return ordinaryIndices.minByOrNull { idx -> staticProgressCardKeepScore(ai.progressCards[idx]) }
            ?: ordinaryIndices.last()
    }

    /**
     * Board-aware 4-card hand-limit discard selector: dynamically downgrades cards that are
     * currently unusable on the live board (e.g., Engineer when all cities are walled, Warlord
     * with no inactive knights, Master Merchant while in 1st place) so AI returns dead cards first.
     */
    fun chooseProgressCardToReturn(
        ai: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        cityWalls: Set<Int>,
        players: List<PlayerState>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        harbormasterOwner: Int? = null,
        damagedRoads: Set<Int> = emptySet()
    ): Int {
        val ordinaryIndices = ai.progressCards.indices.filter { !ai.progressCards[it].isVictoryPoint }
        if (ordinaryIndices.isEmpty()) return -1

        val myVp = ExpansionRulesEngine.calcTotalVP(
            ai.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
        )
        val oppVps = players.filter { it.id != ai.id }.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
            )
        }
        val isStrictlyAhead = oppVps.values.all { it < myVp }

        fun liveKeepScore(card: ProgressCardType): Int {
            var base = staticProgressCardKeepScore(card)
            when (card) {
                ProgressCardType.ENGINEER -> {
                    if (ExpansionRulesEngine.getValidCityWallVertices(ai.id, buildings, cityWalls).isEmpty()) base -= 45
                }
                ProgressCardType.WARLORD -> {
                    if (knights.values.none { it.owner == ai.id }) base -= 40
                }
                ProgressCardType.SMITH -> {
                    if (knights.keys.none { vid ->
                            ExpansionRulesEngine.canPromoteKnight(vid, ai.id, ai, knights, 0, ignoreTurnLimit = true)
                        }
                    ) base -= 42
                }
                ProgressCardType.IRRIGATION -> {
                    val fields = board.hexes.count { it.terrain == TerrainType.FIELDS && it.vertices.any { v -> buildings[v]?.owner == ai.id } }
                    if (fields == 0) base -= 55 else base += fields * 8
                }
                ProgressCardType.MINING -> {
                    val mtns = board.hexes.count { it.terrain == TerrainType.MOUNTAINS && it.vertices.any { v -> buildings[v]?.owner == ai.id } }
                    if (mtns == 0) base -= 55 else base += mtns * 8
                }
                ProgressCardType.MEDICINE -> {
                    if (ai.citiesLeft == 0 || CatanRulesEngine.getValidCityVertices(ai.id, buildings).isEmpty()) {
                        base -= 50
                    } else if ((ai.res[ResourceType.ORE] ?: 0) >= 2 && (ai.res[ResourceType.GRAIN] ?: 0) >= 1) {
                        base += 28
                    }
                }
                ProgressCardType.MASTER_MERCHANT -> {
                    if (isStrictlyAhead) base -= 52
                }
                ProgressCardType.SABOTEUR -> {
                    if (isStrictlyAhead) base -= 42
                }
                ProgressCardType.MERCHANT -> {
                    if (merchant?.ownerId == ai.id) base -= 32
                }
                ProgressCardType.ROAD_BUILDING -> {
                    val hasRoad = ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights, damagedRoads).isNotEmpty()
                    val hasShip = board.expansionMode.hasSeafarers && ai.shipsLeft > 0
                    if (!hasRoad && !hasShip) base -= 55
                }
                ProgressCardType.DESERTER -> {
                    if (ExpansionRulesEngine.getDeserterTargetKnights(ai.id, knights).isEmpty()) base -= 35
                }
                ProgressCardType.INTRIGUE -> {
                    if (ExpansionRulesEngine.getIntrigueTargetKnights(ai.id, board, roads, knights).isEmpty()) base -= 35
                }
                else -> Unit
            }
            return base
        }

        return ordinaryIndices.minByOrNull { idx -> liveKeepScore(ai.progressCards[idx]) }
            ?: ordinaryIndices.last()
    }

    private fun staticProgressCardKeepScore(card: ProgressCardType): Int = when (card) {
        ProgressCardType.ALCHEMIST -> 90
        ProgressCardType.DESERTER -> 86
        ProgressCardType.MASTER_MERCHANT -> 84
        ProgressCardType.SPY -> 82
        ProgressCardType.RESOURCE_MONOPOLY -> 80
        ProgressCardType.TRADE_MONOPOLY -> 78
        ProgressCardType.MERCHANT -> 76
        ProgressCardType.ROAD_BUILDING -> 74
        ProgressCardType.SMITH -> 72
        ProgressCardType.WARLORD -> 70
        ProgressCardType.IRRIGATION -> 68
        ProgressCardType.MINING -> 66
        ProgressCardType.BISHOP -> 64
        ProgressCardType.MEDICINE -> 62
        ProgressCardType.CRANE -> 60
        ProgressCardType.SABOTEUR -> 58
        ProgressCardType.COMMERCIAL_HARBOR -> 56
        ProgressCardType.ENGINEER -> 54
        ProgressCardType.INTRIGUE -> 50
        ProgressCardType.DIPLOMAT -> 48
        ProgressCardType.INVENTOR -> 42
        ProgressCardType.CONSTITUTION, ProgressCardType.PRINTER -> 1000
    }
}
