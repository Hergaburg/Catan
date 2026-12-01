package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.GameBoard
import com.example.model.HarborType
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.TerrainType
import kotlin.random.Random

/**
 * Pure local tactical AI decision engine scaling cleanly across all four difficulty tiers
 * (Easy, Medium, Hard, Master) with fair rules, zero cheating, and zero network/API usage.
 */
object AiStrategyEngine {

    // =========================================================================
    // 1. SETTLEMENT, CITY & ROAD PLACEMENT
    // =========================================================================

    fun chooseSettlementVertex(
        aiId: Int,
        validVertices: List<Int>,
        isSetup: Boolean,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        rng: Random = Random.Default
    ): Int {
        if (validVertices.size <= 1) return validVertices.first()

        val ownedResources = collectOwnedResources(aiId, board, buildings)
        val ownedNumbers = collectOwnedNumbers(aiId, board, buildings)

        val scored = validVertices.map { vid ->
            vid to scoreVertexForDifficulty(
                aiId = aiId,
                vid = vid,
                isSetup = isSetup,
                difficulty = difficulty,
                board = board,
                buildings = buildings,
                roads = roads,
                ownedResources = ownedResources,
                ownedNumbers = ownedNumbers,
                rng = rng
            )
        }.sortedByDescending { it.second }

        return when (difficulty) {
            AiDifficulty.EASY -> {
                val poolSize = minOf(5, scored.size)
                scored[rng.nextInt(poolSize)].first
            }
            AiDifficulty.MEDIUM -> {
                val poolSize = minOf(2, scored.size)
                scored[rng.nextInt(poolSize)].first
            }
            AiDifficulty.HARD, AiDifficulty.MASTER -> scored.first().first
        }
    }

    internal fun scoreVertexForDifficulty(
        aiId: Int,
        vid: Int,
        isSetup: Boolean,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ownedResources: Set<ResourceType>,
        ownedNumbers: Set<Int>,
        rng: Random = Random.Default
    ): Float {
        val v = board.vertices[vid]
        var score = 0f
        val localResources = mutableSetOf<ResourceType>()
        val localNumbers = mutableSetOf<Int>()

        v.hexes.forEach { hid ->
            val h = board.hexes[hid]
            if (h.isFog) return@forEach
            val num = h.number ?: return@forEach
            val pips = PIPS[num] ?: 0

            if (h.terrain == TerrainType.GOLD) {
                score += when (difficulty) {
                    AiDifficulty.EASY -> pips * 3.0f + 2.0f
                    AiDifficulty.MEDIUM -> pips * 4.4f + 4.0f
                    AiDifficulty.HARD -> pips * 5.2f + 5.5f
                    AiDifficulty.MASTER -> pips * 5.8f + 6.5f
                }
                return@forEach
            }

            val res = h.terrain.resource ?: return@forEach

            score += when (difficulty) {
                AiDifficulty.EASY -> pips * 2.2f
                AiDifficulty.MEDIUM -> pips * 3.2f
                AiDifficulty.HARD -> pips * 3.5f
                AiDifficulty.MASTER -> pips * 3.8f
            }

            if (localResources.add(res)) {
                score += when (difficulty) {
                    AiDifficulty.EASY -> 0.8f
                    AiDifficulty.MEDIUM -> 2.8f
                    AiDifficulty.HARD -> 3.6f
                    AiDifficulty.MASTER -> 4.2f
                }
            }

            // Grain and Ore drive late-game City and Development Card momentum
            if (res == ResourceType.GRAIN || res == ResourceType.ORE) {
                score += when (difficulty) {
                    AiDifficulty.EASY -> 0f
                    AiDifficulty.MEDIUM -> pips * 0.4f
                    AiDifficulty.HARD -> pips * 0.7f
                    AiDifficulty.MASTER -> pips * 0.9f
                }
            }

            // Hard & Master strongly complement missing resources from prior settlements
            if (difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) {
                if (ownedResources.isNotEmpty() && res !in ownedResources) {
                    val missingBonus = if (difficulty == AiDifficulty.MASTER) 9.5f else 7.5f
                    score += missingBonus + pips * 0.6f
                }
            }

            // Master rewards distinct number tokens so income flows smoothly across dice rolls
            if (difficulty == AiDifficulty.MASTER && localNumbers.add(num) && num !in ownedNumbers) {
                score += 2.2f
            }
        }

        // Harbor synergy valuation
        val port = v.port
        if (port != null) {
            score += when (difficulty) {
                AiDifficulty.EASY -> 1.0f
                AiDifficulty.MEDIUM -> if (port == HarborType.ANY) 3.2f else 2.6f
                AiDifficulty.HARD, AiDifficulty.MASTER -> {
                    if (port == HarborType.ANY) {
                        if (difficulty == AiDifficulty.MASTER) 4.8f else 4.0f
                    } else {
                        val portRes = port.resource
                        val producesPortRes = portRes != null &&
                            (portRes in ownedResources || portRes in localResources)
                        if (producesPortRes) {
                            if (difficulty == AiDifficulty.MASTER) 7.2f else 5.8f
                        } else {
                            2.0f
                        }
                    }
                }
            }
        }

        // Master rewards blocking opponent road expansion lanes in active play
        if (difficulty == AiDifficulty.MASTER && !isSetup) {
            val touchesOpponentRoad = v.edges.any { eid ->
                val owner = roads[eid]
                owner != null && owner != aiId
            }
            if (touchesOpponentRoad) score += 4.5f
        }

        // Master checks expansion room around a setup vertex so it isn't boxed into a dead coast
        if (difficulty == AiDifficulty.MASTER && isSetup) {
            val openTwoStepSpots = v.neighbors.sumOf { mid ->
                board.vertices[mid].neighbors.count { target ->
                    target != vid &&
                        !buildings.containsKey(target) &&
                        board.vertices[target].neighbors.none { buildings.containsKey(it) }
                }
            }
            score += minOf(openTwoStepSpots, 4) * 1.1f
        }

        val noise = when (difficulty) {
            AiDifficulty.EASY -> rng.nextFloat() * 14.0f
            AiDifficulty.MEDIUM -> rng.nextFloat() * 2.2f
            AiDifficulty.HARD -> rng.nextFloat() * 0.4f
            AiDifficulty.MASTER -> 0f
        }
        return score + noise
    }

    fun chooseCityVertex(
        aiId: Int,
        validCities: List<Int>,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        rng: Random = Random.Default
    ): Int {
        if (validCities.size <= 1) return validCities.first()
        if (difficulty == AiDifficulty.EASY) {
            return validCities[rng.nextInt(validCities.size)]
        }
        return validCities.maxByOrNull { vid ->
            val v = board.vertices[vid]
            var production = 0f
            v.hexes.forEach { hid ->
                val h = board.hexes[hid]
                if (h.isFog) return@forEach
                val pips = PIPS[h.number] ?: 0
                if (h.terrain == TerrainType.GOLD) {
                    production += pips * 1.65f
                    return@forEach
                }
                val res = h.terrain.resource ?: return@forEach
                val resWeight = if (difficulty >= AiDifficulty.HARD &&
                    (res == ResourceType.ORE || res == ResourceType.GRAIN)
                ) 1.35f else 1.0f
                production += pips * resWeight
            }
            if (difficulty == AiDifficulty.MEDIUM) {
                production + rng.nextFloat() * 1.5f
            } else {
                production
            }
        } ?: validCities.first()
    }

    fun chooseRoadEdge(
        aiId: Int,
        validEdges: List<Int>,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        rng: Random = Random.Default
    ): Int {
        if (validEdges.size <= 1) return validEdges.first()
        if (difficulty == AiDifficulty.EASY) {
            return validEdges[rng.nextInt(validEdges.size)]
        }

        val ownedResources = collectOwnedResources(aiId, board, buildings)
        val ownedNumbers = collectOwnedNumbers(aiId, board, buildings)
        val currentRoadLen = CatanRulesEngine.computeLongestRoad(aiId, board, buildings, roads)
        val maxOpponentRoad = players
            .filter { it.id != aiId }
            .maxOfOrNull { CatanRulesEngine.computeLongestRoad(it.id, board, buildings, roads) } ?: 0

        return validEdges.maxByOrNull { eid ->
            val edge = board.edges[eid]
            var score = maxOf(
                scoreVertexForDifficulty(
                    aiId, edge.v1, false, difficulty, board, buildings, roads,
                    ownedResources, ownedNumbers, rng
                ),
                scoreVertexForDifficulty(
                    aiId, edge.v2, false, difficulty, board, buildings, roads,
                    ownedResources, ownedNumbers, rng
                )
            ) * 0.45f

            if (difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) {
                // 2-ply lookahead: reward roads pointing toward legal buildable settlement spots
                val endpoints = listOf(edge.v1, edge.v2)
                var bestExpansionSpot = 0f
                for (ep in endpoints) {
                    val canSettleHere = !buildings.containsKey(ep) &&
                        board.vertices[ep].neighbors.none { buildings.containsKey(it) }
                    if (canSettleHere) {
                        val spotScore = scoreVertexForDifficulty(
                            aiId, ep, false, difficulty, board, buildings, roads,
                            ownedResources, ownedNumbers, rng
                        )
                        bestExpansionSpot = maxOf(bestExpansionSpot, spotScore * 1.15f)
                    }
                    // One more hop ahead
                    for (nextV in board.vertices[ep].neighbors) {
                        val canSettleNext = !buildings.containsKey(nextV) &&
                            board.vertices[nextV].neighbors.none { buildings.containsKey(it) }
                        if (canSettleNext) {
                            val hopScore = scoreVertexForDifficulty(
                                aiId, nextV, false, difficulty, board, buildings, roads,
                                ownedResources, ownedNumbers, rng
                            )
                            bestExpansionSpot = maxOf(bestExpansionSpot, hopScore * 0.72f)
                        }
                    }
                }
                score += bestExpansionSpot

                // Evaluate Longest Road race value
                val simRoads = roads + (eid to aiId)
                val newRoadLen = CatanRulesEngine.computeLongestRoad(aiId, board, buildings, simRoads)
                val gainedLength = newRoadLen - currentRoadLen
                if (gainedLength > 0) {
                    val claimsAward = newRoadLen >= 5 && longestRoadOwner != aiId &&
                        (longestRoadOwner == null || newRoadLen > maxOpponentRoad)
                    val defendsAward = longestRoadOwner == aiId && maxOpponentRoad >= newRoadLen - 1
                    score += when {
                        claimsAward -> if (difficulty == AiDifficulty.MASTER) 36f else 24f
                        defendsAward -> if (difficulty == AiDifficulty.MASTER) 16f else 10f
                        newRoadLen >= 4 -> if (difficulty == AiDifficulty.MASTER) 10f else 6f
                        else -> 3f
                    }
                }
            }
            score
        } ?: validEdges.first()
    }

    // =========================================================================
    // 2. ROBBER TARGETING & STEAL VICTIM SELECTION
    // =========================================================================

    fun chooseRobberHex(
        aiId: Int,
        robberHex: Int,
        vpTarget: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        rng: Random = Random.Default
    ): Int {
        if (difficulty == AiDifficulty.MEDIUM) {
            return CatanRulesEngine.chooseAIRobberHex(
                aiId = aiId,
                robberHex = robberHex,
                vpTarget = vpTarget,
                board = board,
                buildings = buildings,
                players = players,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner
            )
        }

        val opponentVps = players
            .filter { it.id != aiId }
            .associate { p ->
                p.id to CatanRulesEngine.calcVP(
                    pid = p.id,
                    includeSecret = false,
                    players = players,
                    buildings = buildings,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner
                )
            }
        val topOpponentVp = opponentVps.values.maxOrNull() ?: 0

        val scoredHexes = board.hexes
            .filter { it.isVisibleLand && it.id != robberHex }
            .map { h ->
                val pips = (PIPS[h.number] ?: 0).toFloat()
                val goldBoost = if (h.terrain == TerrainType.GOLD) 1.55f else 1.0f
                var sc = pips * goldBoost * when (difficulty) {
                    AiDifficulty.EASY -> 0.8f
                    AiDifficulty.HARD -> 1.8f
                    AiDifficulty.MASTER -> 2.1f
                    AiDifficulty.MEDIUM -> 1.4f
                }

                h.vertices.forEach { vid ->
                    val b = buildings[vid] ?: return@forEach
                    if (b.owner == aiId) {
                        val selfPenalty = when (difficulty) {
                            AiDifficulty.EASY -> 16f
                            AiDifficulty.HARD -> 38f
                            AiDifficulty.MASTER -> 58f
                            AiDifficulty.MEDIUM -> 22f
                        }
                        sc -= selfPenalty * (if (b.type == BuildingType.CITY) 1.5f else 1f)
                    } else {
                        val mult = if (b.type == BuildingType.CITY) 2.1f else 1.0f
                        val ownerVp = opponentVps[b.owner] ?: 0
                        val isLeader = ownerVp == topOpponentVp && topOpponentVp >= 3
                        val hasCards = players[b.owner].totalCards > 0

                        sc += when (difficulty) {
                            AiDifficulty.EASY -> (5f * mult) + (if (hasCards) 2f else 0f)
                            AiDifficulty.HARD -> {
                                val leaderBonus = if (isLeader) 10f else 0f
                                val nearWinBonus = if (ownerVp >= vpTarget - 2) 12f else 0f
                                (pips * 1.9f + 8f + leaderBonus + nearWinBonus) * mult +
                                    (if (hasCards) 5f else 0f)
                            }
                            AiDifficulty.MASTER -> {
                                val threatScale = 1.0f +
                                    (if (isLeader) 0.75f else 0f) +
                                    (if (ownerVp >= vpTarget - 3) 0.65f else 0f) +
                                    (if (ownerVp >= vpTarget - 1) 0.90f else 0f)
                                val expectedLoss = (pips * 3.0f + 9f) * mult * threatScale
                                expectedLoss + (if (hasCards) 6.5f else 0f)
                            }
                            AiDifficulty.MEDIUM -> 8f * mult
                        }
                    }
                }

                if (difficulty == AiDifficulty.EASY) {
                    sc += rng.nextFloat() * 18f
                }
                h.id to sc
            }
            .sortedByDescending { it.second }

        return if (difficulty == AiDifficulty.EASY) {
            val pool = minOf(3, scoredHexes.size)
            scoredHexes[rng.nextInt(pool)].first
        } else {
            scoredHexes.first().first
        }
    }

    fun chooseStealVictim(
        targets: List<Int>,
        difficulty: AiDifficulty,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        rng: Random = Random.Default
    ): Int {
        if (targets.size <= 1) return targets.first()
        if (difficulty == AiDifficulty.EASY) {
            return targets[rng.nextInt(targets.size)]
        }
        return targets.maxByOrNull { pid ->
            val vp = CatanRulesEngine.calcVP(
                pid = pid,
                includeSecret = false,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner
            )
            val p = players[pid]
            when (difficulty) {
                AiDifficulty.MEDIUM -> vp * 100 + (if (pid == 0) 1 else 0)
                AiDifficulty.HARD -> vp * 100 + p.totalCards * 3 + (if (pid == 0) 1 else 0)
                AiDifficulty.MASTER -> vp * 120 + p.knights * 12 + p.longestRoadLen * 4 + p.totalCards * 2
                AiDifficulty.EASY -> 0
            }
        } ?: targets.first()
    }

    // =========================================================================
    // 3. SEVEN-ROLL SMART DISCARD
    // =========================================================================

    fun chooseSevenDiscard(
        player: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean,
        rng: Random = Random.Default
    ): Map<ResourceType, Int> {
        val drop = player.totalCards / 2
        if (drop <= 0) return emptyMap()

        val hand = player.res.toMutableMap()
        val discarded = mutableMapOf<ResourceType, Int>()

        if (difficulty == AiDifficulty.EASY) {
            repeat(drop) {
                val available = ResourceType.entries.filter { (hand[it] ?: 0) > 0 }
                if (available.isNotEmpty()) {
                    val pick = available[rng.nextInt(available.size)]
                    hand[pick] = (hand[pick] ?: 1) - 1
                    discarded[pick] = (discarded[pick] ?: 0) + 1
                }
            }
            return discarded
        }

        if (difficulty == AiDifficulty.MEDIUM) {
            repeat(drop) {
                val highest = ResourceType.entries
                    .filter { (hand[it] ?: 0) > 0 }
                    .maxByOrNull { hand[it] ?: 0 }
                if (highest != null) {
                    hand[highest] = (hand[highest] ?: 1) - 1
                    discarded[highest] = (discarded[highest] ?: 0) + 1
                }
            }
            return discarded
        }

        // HARD & MASTER: Protect cards needed for the highest-priority achievable build target
        val targetCost = findBestBuildGoal(player, board, buildings, roads, devDeckNotEmpty)
        val reserve = targetCost?.mapValues { (res, need) ->
            minOf(need, hand[res] ?: 0)
        } ?: emptyMap()

        repeat(drop) {
            // First drop cards strictly above protected build reserve
            val unprotected = ResourceType.entries
                .filter { (hand[it] ?: 0) > (reserve[it] ?: 0) }
                .maxByOrNull { r ->
                    val excess = (hand[r] ?: 0) - (reserve[r] ?: 0)
                    // Prefer discarding non-Ore/Grain excess first on Master
                    val scarcityPenalty = if (difficulty == AiDifficulty.MASTER &&
                        (r == ResourceType.ORE || r == ResourceType.GRAIN)
                    ) -1 else 0
                    excess * 4 + scarcityPenalty
                }

            val pick = unprotected ?: ResourceType.entries
                .filter { (hand[it] ?: 0) > 0 }
                .maxByOrNull { hand[it] ?: 0 }

            if (pick != null) {
                hand[pick] = (hand[pick] ?: 1) - 1
                discarded[pick] = (discarded[pick] ?: 0) + 1
            }
        }
        return discarded
    }

    // =========================================================================
    // 4. DEVELOPMENT CARDS & BUILD PACING
    // =========================================================================

    fun shouldPlayKnightPreRoll(
        aiId: Int,
        difficulty: AiDifficulty,
        robberHex: Int,
        vpTarget: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        rng: Random = Random.Default
    ): Boolean {
        val ai = players[aiId]
        val blockedHex = board.hexes[robberHex]
        val blockedMine = blockedHex.vertices.any { vid -> buildings[vid]?.owner == aiId }
        val maxOtherKnights = players.filter { it.id != aiId }.maxOfOrNull { it.knights } ?: 0
        val wouldClaimArmy = (ai.knights + 1) >= 3 &&
            largestArmyOwner != aiId &&
            (largestArmyOwner == null || (ai.knights + 1) > maxOtherKnights)

        return when (difficulty) {
            AiDifficulty.EASY -> blockedMine && rng.nextFloat() < 0.55f
            AiDifficulty.MEDIUM -> blockedMine || ai.knights >= 2
            AiDifficulty.HARD -> blockedMine || wouldClaimArmy || ai.knights >= 2
            AiDifficulty.MASTER -> {
                val leaderNearWin = players
                    .filter { it.id != aiId }
                    .any { other ->
                        CatanRulesEngine.calcVP(
                            other.id, false, players, buildings, longestRoadOwner, largestArmyOwner
                        ) >= vpTarget - 2
                    }
                blockedMine || wouldClaimArmy || ai.knights >= 2 || leaderNearWin
            }
        }
    }

    fun chooseYearOfPlentyResources(
        ai: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean
    ): Pair<ResourceType, ResourceType> {
        if (difficulty == AiDifficulty.EASY || difficulty == AiDifficulty.MEDIUM) {
            return ResourceType.GRAIN to ResourceType.ORE
        }

        // Hard & Master: pick the exact 2 resources that complete the highest-value build now
        val candidateCosts = buildList {
            if (ai.citiesLeft > 0 && CatanRulesEngine.getValidCityVertices(ai.id, buildings).isNotEmpty()) {
                add(BUILD_COST_CITY)
            }
            if (ai.settlementsLeft > 0 &&
                CatanRulesEngine.getValidSettlementVertices(ai.id, false, board, buildings, roads).isNotEmpty()
            ) {
                add(BUILD_COST_SETTLEMENT)
            }
            if (devDeckNotEmpty) add(BUILD_COST_DEV)
            if (ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads).isNotEmpty()) {
                add(BUILD_COST_ROAD)
            }
        }

        for (cost in candidateCosts) {
            val missingList = mutableListOf<ResourceType>()
            cost.forEach { (res, need) ->
                val gap = need - (ai.res[res] ?: 0)
                repeat(gap.coerceAtLeast(0)) { missingList.add(res) }
            }
            if (missingList.size in 1..2) {
                val r1 = missingList[0]
                val r2 = missingList.getOrElse(1) {
                    // Second pick: fill scarcest useful resource (Ore/Grain priority)
                    listOf(ResourceType.ORE, ResourceType.GRAIN, ResourceType.BRICK, ResourceType.LUMBER, ResourceType.WOOL)
                        .minByOrNull { ai.res[it] ?: 0 } ?: ResourceType.ORE
                }
                return r1 to r2
            }
        }

        // Fallback: take the two most needed City resources
        val needGrain = (2 - (ai.res[ResourceType.GRAIN] ?: 0)).coerceAtLeast(0)
        val needOre = (3 - (ai.res[ResourceType.ORE] ?: 0)).coerceAtLeast(0)
        return when {
            needOre >= 2 -> ResourceType.ORE to ResourceType.ORE
            needGrain >= 2 -> ResourceType.GRAIN to ResourceType.GRAIN
            else -> ResourceType.GRAIN to ResourceType.ORE
        }
    }

    /**
     * Picks the best resource to Monopoly, or returns `null` if Master holds Monopoly for a richer turn.
     */
    fun chooseMonopolyResource(
        aiId: Int,
        difficulty: AiDifficulty,
        players: List<PlayerState>,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean,
        rng: Random = Random.Default
    ): ResourceType? {
        val counts = ResourceType.entries.associateWith { r ->
            players.filter { it.id != aiId }.sumOf { it.res[r] ?: 0 }
        }
        val nonZero = counts.filterValues { it > 0 }
        if (nonZero.isEmpty()) return null

        if (difficulty == AiDifficulty.EASY) {
            val keys = nonZero.keys.toList()
            return keys[rng.nextInt(keys.size)]
        }

        if (difficulty == AiDifficulty.MEDIUM) {
            return nonZero.maxByOrNull { it.value }?.key
        }

        val ai = players[aiId]
        val goalCost = findBestBuildGoal(ai, board, buildings, roads, devDeckNotEmpty)
        val bestEntry = nonZero.maxByOrNull { (res, stolenCount) ->
            val missingForGoal = ((goalCost?.get(res) ?: 0) - (ai.res[res] ?: 0)).coerceAtLeast(0)
            val synergyBonus = if (missingForGoal > 0) minOf(stolenCount, missingForGoal) * 2 else 0
            stolenCount * 3 + synergyBonus
        } ?: return null

        // Master waits if Monopoly would only snag 1 irrelevant card
        if (difficulty == AiDifficulty.MASTER && bestEntry.value < 2) {
            val neededForGoal = ((goalCost?.get(bestEntry.key) ?: 0) - (ai.res[bestEntry.key] ?: 0)) > 0
            if (!neededForGoal) return null
        }
        return bestEntry.key
    }

    fun maxBuildActionsPerTurn(difficulty: AiDifficulty): Int = when (difficulty) {
        AiDifficulty.EASY -> 2
        AiDifficulty.MEDIUM -> 6
        AiDifficulty.HARD -> 7
        AiDifficulty.MASTER -> 8
    }

    fun shouldAttemptTableOffer(difficulty: AiDifficulty, rng: Random = Random.Default): Boolean = when (difficulty) {
        AiDifficulty.EASY -> rng.nextFloat() < 0.40f
        AiDifficulty.MEDIUM -> true
        AiDifficulty.HARD -> true
        AiDifficulty.MASTER -> true
    }

    /**
     * Decides whether an AI turn's table offer should interrupt the human player.
     * Note: AI-to-AI table trading ALWAYS runs independently regardless of this gate,
     * and CRITICAL_BUILD offers (1 trade away from a City/Settlement or a winning move)
     * bypass routine cooldowns so AI strategic strength is never sacrificed.
     */
    fun shouldPromptHumanForAiTableOffer(
        offer: com.example.model.AiTurnTableOfferCandidate,
        human: PlayerState,
        proposerId: Int,
        proposerVp: Int,
        vpTarget: Int,
        currentTurn: Int,
        lastPromptTurnByAi: Map<Int, Int>,
        lastGlobalHumanPromptTurn: Int,
        aiTradeOffersMuted: Boolean,
        difficulty: AiDifficulty
    ): Boolean {
        if (aiTradeOffersMuted) return false

        // 1. Strict affordability gate: never interrupt if the human doesn't hold the requested cards
        if (!CatanRulesEngine.canAfford(human, offer.requests)) return false

        // 2. Generic surplus rebalancing stays AI-to-AI only
        if (offer.priority == com.example.model.AiTableOfferPriority.SPECULATIVE) return false

        // 3. Critical builds (1 trade away from City/Settlement, or near-victory scoring build)
        // bypass routine cooldowns so AI strategy is never handicapped.
        val isNearVictoryPush = proposerVp >= vpTarget - 2 && offer.priority == com.example.model.AiTableOfferPriority.CRITICAL_BUILD
        if (offer.priority == com.example.model.AiTableOfferPriority.CRITICAL_BUILD || isNearVictoryPush) {
            return true
        }

        // 4. Routine build offers respect per-AI cooldown, global per-round breather, and mutual relevance
        val minPerAiGap = if (difficulty == AiDifficulty.EASY) 3 else 2
        val lastFromThisAi = lastPromptTurnByAi[proposerId] ?: -99
        if (currentTurn - lastFromThisAi < minPerAiGap) return false
        if (currentTurn <= lastGlobalHumanPromptTurn) return false

        // Skip routine offers if human is already overflowing (3+) with every resource the AI is offering
        val humanAlreadyOverflowingOffered = offer.offers.keys.isNotEmpty() &&
            offer.offers.keys.all { (human.res[it] ?: 0) >= 3 }
        if (humanAlreadyOverflowingOffered) return false

        return true
    }

    fun allowBankTradeForTarget(
        difficulty: AiDifficulty,
        ai: PlayerState,
        isMajorBuild: Boolean
    ): Boolean = when (difficulty) {
        AiDifficulty.EASY -> isMajorBuild && ai.totalCards >= 7
        AiDifficulty.MEDIUM -> isMajorBuild || ai.totalCards >= 6
        AiDifficulty.HARD -> isMajorBuild || ai.totalCards >= 5
        AiDifficulty.MASTER -> true
    }

    fun shouldBuyDevWithBankTrade(
        difficulty: AiDifficulty,
        ai: PlayerState,
        largestArmyOwner: Int?
    ): Boolean = when (difficulty) {
        AiDifficulty.EASY, AiDifficulty.MEDIUM -> false
        AiDifficulty.HARD -> (ai.knights >= 2 && largestArmyOwner != ai.id) || ai.totalCards >= 8
        AiDifficulty.MASTER -> (ai.knights >= 1 && largestArmyOwner != ai.id) || ai.totalCards >= 7
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private fun collectOwnedResources(
        aiId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Set<ResourceType> {
        val result = mutableSetOf<ResourceType>()
        buildings.forEach { (vid, b) ->
            if (b.owner == aiId) {
                board.vertices[vid].hexes.forEach { hid ->
                    board.hexes[hid].terrain.resource?.let { result.add(it) }
                }
            }
        }
        return result
    }

    private fun collectOwnedNumbers(
        aiId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>
    ): Set<Int> {
        val result = mutableSetOf<Int>()
        buildings.forEach { (vid, b) ->
            if (b.owner == aiId) {
                board.vertices[vid].hexes.forEach { hid ->
                    board.hexes[hid].number?.let { result.add(it) }
                }
            }
        }
        return result
    }

    internal fun findBestBuildGoal(
        ai: PlayerState,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean
    ): Map<ResourceType, Int>? {
        val candidates = buildList {
            if (ai.citiesLeft > 0 && CatanRulesEngine.getValidCityVertices(ai.id, buildings).isNotEmpty()) {
                add(BUILD_COST_CITY)
            }
            if (ai.settlementsLeft > 0 &&
                CatanRulesEngine.getValidSettlementVertices(ai.id, false, board, buildings, roads).isNotEmpty()
            ) {
                add(BUILD_COST_SETTLEMENT)
            }
            if (devDeckNotEmpty) add(BUILD_COST_DEV)
            if (ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads).isNotEmpty()) {
                add(BUILD_COST_ROAD)
            }
        }
        return candidates.minByOrNull { cost ->
            cost.entries.sumOf { (res, need) -> (need - (ai.res[res] ?: 0)).coerceAtLeast(0) }
        }
    }
}
