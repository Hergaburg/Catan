package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.Building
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
import kotlin.random.Random

/**
 * Difficulty-scaled AI decision engine for Seafarers and Cities & Knights mechanics.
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

        // Otherwise pick the resource closest to completing City, Settlement, Knight, or Ship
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
                .minByOrNull { (res, need) -> need - (ai.res[res] ?: 0) }
            if (missing != null) return missing.key
        }

        return listOf(ResourceType.ORE, ResourceType.GRAIN, ResourceType.LUMBER, ResourceType.BRICK, ResourceType.WOOL)
            .minByOrNull { ai.res[it] ?: 0 } ?: ResourceType.ORE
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

        // Find all foreign island, gold, and unrevealed Fog vertices to steer shipping lanes toward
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
            val e = board.edges[eid]
            var score = 0f

            // Bonus for reaching a foreign island coast or unveiling a Fog hex directly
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
                    if (touchesForeign) score += if (difficulty >= AiDifficulty.HARD) 42f else 28f
                    if (touchesGold) score += if (difficulty >= AiDifficulty.HARD) 26f else 18f
                }
            }
            if (revealsFogCount > 0) {
                score += if (difficulty >= AiDifficulty.HARD) 36f else 26f
            }

            // Proximity bonus toward nearest foreign island / gold coast / uncharted fog bank
            val mx = (board.vertices[e.v1].x + board.vertices[e.v2].x) / 2f
            val my = (board.vertices[e.v1].y + board.vertices[e.v2].y) / 2f
            if (foreignTargets.isNotEmpty()) {
                val minDist = foreignTargets.minOf { tv ->
                    val dx = tv.x - mx
                    val dy = tv.y - my
                    kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                }
                score += (350f - minDist).coerceAtLeast(0f) * 0.08f
            }
            if (fogHexes.isNotEmpty()) {
                val minFogDist = fogHexes.minOf { fh ->
                    kotlin.math.hypot((fh.cx - mx).toDouble(), (fh.cy - my).toDouble()).toFloat()
                }
                score += (320f - minFogDist).coerceAtLeast(0f) * 0.07f
            }

            // Route extension bonus
            val simShips = ships + (eid to ShipPiece(aiId, 0))
            val newRoute = ExpansionRulesEngine.computeLongestTradeRoute(aiId, board, buildings, roads, simShips, knights)
            if (newRoute > currentRoute) {
                score += if (newRoute >= 5 && longestRoadOwner != aiId) 24f else 8f
            }

            if (difficulty == AiDifficulty.MEDIUM) score += rng.nextFloat() * 4f
            score
        } ?: validShipEdges.first()
    }

    /**
     * Strategically decides whether an AI placing its starting route from a coastal Seafarers
     * settlement should launch a Ship instead of a Road.
     * Favors a starting Ship when sailing directly opens Fog tiles, Gold fields, or foreign
     * islands (+2 VP bonus) or when the AI does not yet have a sea route.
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
                    kotlin.math.hypot((tv.x - mx).toDouble(), (tv.y - my).toDouble()).toFloat()
                }
                sc += (240f - minDist).coerceAtLeast(0f) * 0.14f
            }
            if (fogHexes.isNotEmpty()) {
                val minFog = fogHexes.minOf { fh ->
                    kotlin.math.hypot((fh.cx - mx).toDouble(), (fh.cy - my).toDouble()).toFloat()
                }
                sc += (220f - minFog).coerceAtLeast(0f) * 0.14f
            }
            if (goldHexes.isNotEmpty()) {
                val minGold = goldHexes.minOf { gh ->
                    kotlin.math.hypot((gh.cx - mx).toDouble(), (gh.cy - my).toDouble()).toFloat()
                }
                sc += (220f - minGold).coerceAtLeast(0f) * 0.11f
            }
            sc
        }

        // Evaluate inland road expansion potential (2-hop reachable legal settlement spots)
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
     * Returns Pair(movePirate: Boolean, targetHexId: Int).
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
        rng: Random = Random.Default
    ): Pair<Boolean, Int> {
        val robberTarget = AiStrategyEngine.chooseRobberHex(
            aiId = aiId,
            robberHex = robberHex,
            vpTarget = vpTarget,
            difficulty = difficulty,
            board = board,
            buildings = buildings,
            players = players,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            rng = rng
        )

        if (!board.expansionMode.hasSeafarers) return false to robberTarget

        // Evaluate Sea hexes adjacent to opponent shipping lines
        val seaCandidates = board.hexes.filter { it.isVisibleWater && it.id != pirateHex }
        val bestSea = seaCandidates.mapNotNull { h ->
            val oppShips = h.edges.count { eid -> ships[eid]?.owner?.let { it != aiId } == true }
            val ownShips = h.edges.count { eid -> ships[eid]?.owner == aiId }
            if (oppShips == 0 || ownShips > 0) return@mapNotNull null
            val stealCount = ExpansionRulesEngine.getPirateStealTargets(h.id, aiId, board, ships, players).size
            h.id to (oppShips * 9f + stealCount * 7f)
        }.maxByOrNull { it.second }

        // Prefer Robber unless Pirate blocks strong opponent sea lanes and Robber target is weak
        val robberOppBuildings = board.hexes[robberTarget].vertices.count { vid ->
            buildings[vid]?.owner?.let { it != aiId } == true
        }
        if (bestSea != null && (robberOppBuildings == 0 || (difficulty >= AiDifficulty.HARD && bestSea.second >= 24f))) {
            return true to bestSea.first
        }
        return false to robberTarget
    }

    // =========================================================================
    // CITIES & KNIGHTS AI DECISIONS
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

    fun chooseKnightPlacementVertex(
        aiId: Int,
        validVertices: List<Int>,
        robberHex: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        rng: Random = Random.Default
    ): Int {
        if (validVertices.size <= 1) return validVertices.first()
        return validVertices.maxByOrNull { vid ->
            val v = board.vertices[vid]
            var score = 0f
            // Prefer placing near Robber hex so knight can chase Robber next turn
            if (robberHex in v.hexes) score += 18f
            // Prefer vertices touching own productive hexes to guard them
            v.hexes.forEach { hid ->
                val h = board.hexes[hid]
                if (h.vertices.any { buildings[it]?.owner == aiId }) {
                    score += (PIPS[h.number] ?: 0) * 1.5f
                }
            }
            score + rng.nextFloat() * 2f
        } ?: validVertices.first()
    }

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
                craneDiscountActive = craneDiscountActive
            )
        }
        if (available.isEmpty()) return null

        return available.maxByOrNull { track ->
            val lv = ai.cityImprovements[track] ?: 0
            val nextLv = lv + 1
            var score = 10f
            // Huge priority for reaching Lv 4 or Lv 5 Metropolis!
            val existingMetro = metropolises[track]
            if (nextLv == 4 && existingMetro == null) score += 60f
            if (nextLv == 5 && existingMetro != null && existingMetro.ownerId != ai.id) score += 75f
            // Strong priority for Lv 3 powers (Aqueduct, Merchant Fleet, Mighty Knights)
            if (nextLv == 3) {
                score += when (track) {
                    CityImprovementTrack.SCIENCE -> 34f
                    CityImprovementTrack.TRADE -> 28f
                    CityImprovementTrack.POLITICS -> 24f
                }
            }
            // Prefer cheaper upgrades earlier on Hard/Master
            if (difficulty >= AiDifficulty.HARD) {
                score += (5 - nextLv) * 2.5f
            }
            score
        }
    }

    fun chooseBarbarianPillageCity(
        cityVertices: List<Int>,
        board: GameBoard
    ): Int {
        if (cityVertices.size <= 1) return cityVertices.first()
        // Sacrifice the lowest-producing city
        return cityVertices.minByOrNull { vid ->
            board.vertices[vid].hexes.sumOf { hid -> PIPS[board.hexes[hid].number] ?: 0 }
        } ?: cityVertices.first()
    }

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
        largestArmyOwner: Int?
    ): ProgressCardType? {
        val playable = ai.progressCards.filter { !it.isVictoryPoint && it != ProgressCardType.ALCHEMIST }
        if (playable.isEmpty()) return null

        for (card in playable) {
            when (card) {
                ProgressCardType.IRRIGATION -> {
                    val fields = board.hexes.count { h ->
                        h.terrain == TerrainType.FIELDS && h.vertices.any { buildings[it]?.owner == ai.id }
                    }
                    if (fields > 0) return card
                }
                ProgressCardType.MINING -> {
                    val mountains = board.hexes.count { h ->
                        h.terrain == TerrainType.MOUNTAINS && h.vertices.any { buildings[it]?.owner == ai.id }
                    }
                    if (mountains > 0) return card
                }
                ProgressCardType.WARLORD -> {
                    if (knights.values.any { it.owner == ai.id && !it.isActive }) return card
                }
                ProgressCardType.ENGINEER -> {
                    if (ExpansionRulesEngine.getValidCityWallVertices(ai.id, buildings, cityWalls).isNotEmpty()) {
                        return card
                    }
                }
                ProgressCardType.MERCHANT -> {
                    if (ExpansionRulesEngine.getValidMerchantHexes(ai.id, board, buildings).isNotEmpty()) {
                        return card
                    }
                }
                ProgressCardType.ROAD_BUILDING -> {
                    val hasRoad = ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights).isNotEmpty()
                    val hasShip = board.expansionMode.hasSeafarers && ai.shipsLeft > 0 &&
                        ExpansionRulesEngine.getValidShipEdges(ai.id, null, board, buildings, roads, ships, knights).isNotEmpty()
                    if (hasRoad || hasShip) return card
                }
                ProgressCardType.SMITH -> {
                    val promotable = knights.keys.any { vid ->
                        ExpansionRulesEngine.canPromoteKnight(vid, ai.id, ai, knights, turnNumber = 0, ignoreTurnLimit = true)
                    }
                    if (promotable) return card
                }
                ProgressCardType.RESOURCE_MONOPOLY -> {
                    val hasOppRes = players.filter { it.id != ai.id }.any { it.totalResources > 0 }
                    if (hasOppRes) return card
                }
                ProgressCardType.TRADE_MONOPOLY -> {
                    val hasOppComm = players.filter { it.id != ai.id }.any { it.totalCommodities > 0 }
                    if (hasOppComm) return card
                }
                ProgressCardType.BISHOP -> return card
                ProgressCardType.CRANE -> {
                    val canUpgrade = CityImprovementTrack.entries.any { t ->
                        ExpansionRulesEngine.canUpgradeCityImprovement(ai.id, t, ai, buildings, craneDiscountActive = true)
                    }
                    if (canUpgrade) return card
                }
                ProgressCardType.MEDICINE -> {
                    if (ai.citiesLeft > 0 &&
                        CatanRulesEngine.getValidCityVertices(ai.id, buildings).isNotEmpty() &&
                        (ai.res[ResourceType.ORE] ?: 0) >= 2 &&
                        (ai.res[ResourceType.GRAIN] ?: 0) >= 1
                    ) return card
                }
                ProgressCardType.SABOTEUR -> {
                    val myVp = ExpansionRulesEngine.calcTotalVP(
                        ai.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant
                    )
                    val targets = players.filter { p ->
                        p.id != ai.id && p.totalCards >= 2 &&
                            ExpansionRulesEngine.calcTotalVP(
                                p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant
                            ) >= myVp
                    }
                    if (targets.isNotEmpty()) return card
                }
                ProgressCardType.SPY -> {
                    if (players.any { it.id != ai.id && it.progressCards.any { c -> !c.isVictoryPoint } }) {
                        return card
                    }
                }
                ProgressCardType.MASTER_MERCHANT -> {
                    val myVp = ExpansionRulesEngine.calcTotalVP(
                        ai.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant
                    )
                    if (players.any { p ->
                            p.id != ai.id && p.totalCards >= 2 &&
                                ExpansionRulesEngine.calcTotalVP(
                                    p.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant
                                ) > myVp
                        }
                    ) return card
                }
                ProgressCardType.COMMERCIAL_HARBOR -> {
                    if (ai.totalResources > 0 && players.any { it.id != ai.id && it.totalCommodities > 0 }) {
                        return card
                    }
                }
                ProgressCardType.DESERTER -> {
                    if (ExpansionRulesEngine.getDeserterTargetKnights(ai.id, knights).isNotEmpty()) return card
                }
                ProgressCardType.INTRIGUE -> {
                    if (ExpansionRulesEngine.getIntrigueTargetKnights(ai.id, board, roads, knights).isNotEmpty()) {
                        return card
                    }
                }
                ProgressCardType.DIPLOMAT -> {
                    val oppRemovable = ExpansionRulesEngine.getRemovableDiplomatRoads(board, buildings, roads)
                        .any { eid -> roads[eid] != ai.id }
                    if (oppRemovable && difficulty >= AiDifficulty.MEDIUM) return card
                }
                else -> Unit
            }
        }
        return null
    }

    fun chooseBestCommodityMonopoly(aiId: Int, players: List<PlayerState>): CommodityType {
        return CommodityType.entries.maxByOrNull { c ->
            players.filter { it.id != aiId }.count { (it.commodities[c] ?: 0) > 0 }
        } ?: CommodityType.CLOTH
    }

    fun chooseBestResourceMonopoly(aiId: Int, players: List<PlayerState>): ResourceType {
        return ResourceType.entries.maxByOrNull { r ->
            players.filter { it.id != aiId }.sumOf { minOf(2, it.res[r] ?: 0) }
        } ?: ResourceType.ORE
    }
}
