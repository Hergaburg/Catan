package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.GameBoard
import com.example.model.HarborType
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.ShipPiece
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
        rng: Random = Random.Default,
        isRound2: Boolean = false,
        isCitiesAndKnights: Boolean = board.expansionMode.hasCitiesAndKnights
    ): Int {
        if (validVertices.size <= 1) return validVertices.first()

        val ownedResources = collectOwnedResources(aiId, board, buildings)
        val ownedNumbers = collectOwnedNumbers(aiId, board, buildings)
        val ownedProfile = AiTacticalContext.computeProductionProfile(aiId, board, buildings)
        val archetype = AiTacticalContext.archetypeForSeat(aiId)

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
                rng = rng,
                isRound2 = isRound2,
                isCitiesAndKnights = isCitiesAndKnights,
                ownedProfile = ownedProfile,
                archetype = archetype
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
        rng: Random = Random.Default,
        isRound2: Boolean = false,
        isCitiesAndKnights: Boolean = board.expansionMode.hasCitiesAndKnights,
        ownedProfile: PlayerProductionProfile? = null,
        archetype: AiArchetype = AiTacticalContext.archetypeForSeat(aiId)
    ): Float {
        val v = board.vertices[vid]
        var score = 0f
        val localResources = mutableSetOf<ResourceType>()
        val localResPips = mutableMapOf<ResourceType, Int>()
        val localNumbers = mutableSetOf<Int>()
        var localCommodityPips = 0
        val distinctLocalCommodities = mutableSetOf<com.example.model.CommodityType>()

        v.hexes.forEach { hid ->
            val h = board.hexes[hid]
            if (h.isFog) return@forEach
            if (h.terrain == TerrainType.LAKE) {
                // Lake produces fish on 2, 3, 11, 12 (6 total pips, Robber-proof)
                score += when (difficulty) {
                    AiDifficulty.EASY -> 6 * 2.1f + 1.5f
                    AiDifficulty.MEDIUM -> 6 * 3.1f + 2.5f
                    AiDifficulty.HARD -> 6 * 3.4f + 3.2f
                    AiDifficulty.MASTER -> 6 * 3.7f + 3.8f
                }
                return@forEach
            }
            val num = h.number ?: return@forEach
            val pips = PIPS[num] ?: 0

            if (h.terrain == TerrainType.GOLD) {
                score += when (difficulty) {
                    AiDifficulty.EASY -> pips * 3.0f + 2.0f
                    AiDifficulty.MEDIUM -> pips * 4.4f + 4.0f
                    AiDifficulty.HARD -> pips * 5.4f + 6.0f
                    AiDifficulty.MASTER -> pips * 6.0f + 7.2f
                }
                return@forEach
            }

            val res = h.terrain.resource ?: return@forEach
            localResPips[res] = (localResPips[res] ?: 0) + pips

            h.terrain.commodity?.let { comm ->
                localCommodityPips += pips
                distinctLocalCommodities.add(comm)
            }

            score += when (difficulty) {
                AiDifficulty.EASY -> pips * 2.2f
                AiDifficulty.MEDIUM -> pips * 3.2f
                AiDifficulty.HARD -> pips * 3.6f
                AiDifficulty.MASTER -> pips * 3.9f
            }

            if (localResources.add(res)) {
                score += when (difficulty) {
                    AiDifficulty.EASY -> 0.8f
                    AiDifficulty.MEDIUM -> 2.8f
                    AiDifficulty.HARD -> 3.8f
                    AiDifficulty.MASTER -> 4.4f
                }
            }

            // Grain and Ore drive late-game City and Development Card momentum
            if (res == ResourceType.GRAIN || res == ResourceType.ORE) {
                val cityTilt = if (difficulty >= AiDifficulty.HARD) archetype.cityBias else 1.0f
                score += when (difficulty) {
                    AiDifficulty.EASY -> 0f
                    AiDifficulty.MEDIUM -> pips * 0.4f
                    AiDifficulty.HARD -> pips * 0.75f * cityTilt
                    AiDifficulty.MASTER -> pips * 0.95f * cityTilt
                }
            } else if (difficulty >= AiDifficulty.HARD && (res == ResourceType.BRICK || res == ResourceType.LUMBER)) {
                score += pips * 0.25f * archetype.roadBias
            }

            // Hard & Master strongly complement missing resources from prior settlements
            if (difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) {
                val priorPips = ownedProfile?.resourcePips?.get(res) ?: 0
                if (ownedResources.isNotEmpty() && res !in ownedResources) {
                    val missingBonus = if (difficulty == AiDifficulty.MASTER) 10.0f else 7.8f
                    score += missingBonus + pips * 0.65f
                } else if (difficulty == AiDifficulty.MASTER && ownedResources.isNotEmpty() && priorPips <= 2) {
                    score += 3.2f + pips * 0.3f
                }
            }

            // Hard & Master reward distinct number tokens so income flows smoothly across dice rolls
            if (difficulty >= AiDifficulty.HARD && localNumbers.add(num) && num !in ownedNumbers) {
                score += if (difficulty == AiDifficulty.MASTER) 2.5f else 1.4f
            }
        }

        // Complementary Pair Synergy (Hard & Master): Brick+Lumber expansion pair & Ore+Grain+Wool engine
        if (difficulty >= AiDifficulty.HARD) {
            val combinedRes = ownedResources + localResources
            val hasRoadPair = ResourceType.BRICK in combinedRes && ResourceType.LUMBER in combinedRes
            val hasCityPair = ResourceType.ORE in combinedRes && ResourceType.GRAIN in combinedRes
            val hasDevTriplet = hasCityPair && ResourceType.WOOL in combinedRes
            if (hasRoadPair && (ResourceType.BRICK in localResources || ResourceType.LUMBER in localResources)) {
                score += (if (difficulty == AiDifficulty.MASTER) 4.6f else 3.2f) * archetype.roadBias
            }
            if (hasCityPair && (ResourceType.ORE in localResources || ResourceType.GRAIN in localResources)) {
                score += (if (difficulty == AiDifficulty.MASTER) 5.0f else 3.4f) * archetype.cityBias
            }
            if (hasDevTriplet && difficulty == AiDifficulty.MASTER) {
                score += 2.6f * archetype.devBias
            }
        }

        // Round-2 Setup Bonus: immediate Turn-1 cards + Cities & Knights Starting City Commodity Engine
        if (isSetup && isRound2 && difficulty >= AiDifficulty.MEDIUM) {
            val grantsRoadPair = ResourceType.BRICK in localResources && ResourceType.LUMBER in localResources
            if (grantsRoadPair) {
                score += if (difficulty >= AiDifficulty.HARD) 4.2f else 2.2f
            }
            if (isCitiesAndKnights) {
                val commWeight = when (difficulty) {
                    AiDifficulty.MEDIUM -> 1.1f
                    AiDifficulty.HARD -> 2.1f
                    AiDifficulty.MASTER -> 2.8f
                    AiDifficulty.EASY -> 0f
                }
                score += localCommodityPips * commWeight + distinctLocalCommodities.size * (if (difficulty >= AiDifficulty.HARD) 3.4f else 1.5f)
            }
        }

        // Harbor synergy valuation coupled dynamically to actual matching-resource pip production
        val port = v.port
        if (port != null) {
            val harborScale = if (difficulty >= AiDifficulty.HARD) archetype.harborBias else 1.0f
            val hmEnabled = board.tradersConfig.enableHarbormaster
            score += when (difficulty) {
                AiDifficulty.EASY -> 1.0f + if (hmEnabled) 1.5f else 0f
                AiDifficulty.MEDIUM -> if (port == HarborType.ANY) {
                    if (hmEnabled) 5.8f else 3.2f
                } else {
                    if (hmEnabled) 5.0f else 2.6f
                }
                AiDifficulty.HARD, AiDifficulty.MASTER -> {
                    val hmBonus = if (hmEnabled) {
                        (if (difficulty == AiDifficulty.MASTER) 3.4f else 2.8f) * harborScale
                    } else 0f
                    if (port == HarborType.ANY) {
                        (if (difficulty == AiDifficulty.MASTER) 5.4f else 4.2f) * harborScale + hmBonus
                    } else {
                        val portRes = port.resource
                        val ownedMatchPips = if (portRes != null) (ownedProfile?.resourcePips?.get(portRes) ?: 0) else 0
                        val localMatchPips = if (portRes != null) (localResPips[portRes] ?: 0) else 0
                        val totalMatchPips = ownedMatchPips + localMatchPips
                        if (totalMatchPips > 0) {
                            val base = if (difficulty == AiDifficulty.MASTER) 4.2f else 3.2f
                            val pipFactor = if (difficulty == AiDifficulty.MASTER) 1.25f else 1.0f
                            (base + totalMatchPips * pipFactor) * harborScale + hmBonus
                        } else {
                            1.8f + hmBonus
                        }
                    }
                }
            }
        }

        // Coastal Fishing Grounds yield discrete Fish tokens on their printed numbers (4, 5, 6, 8, 9, 10)
        board.fishingGrounds.forEach { fg ->
            if (fg.v1 == vid || fg.v2 == vid) {
                val fgPips = PIPS[fg.number] ?: 0
                score += when (difficulty) {
                    AiDifficulty.EASY -> fgPips * 1.8f + 1.0f
                    AiDifficulty.MEDIUM -> fgPips * 2.5f + 1.8f
                    AiDifficulty.HARD -> fgPips * 2.9f + 2.4f
                    AiDifficulty.MASTER -> fgPips * 3.2f + 2.8f
                }
                if (difficulty >= AiDifficulty.HARD && localNumbers.add(fg.number) && fg.number !in ownedNumbers) {
                    score += if (difficulty == AiDifficulty.MASTER) 1.8f else 1.0f
                }
            }
        }

        // Hard & Master reward blocking opponent road expansion lanes in active play
        if (difficulty >= AiDifficulty.HARD && !isSetup) {
            val touchesOpponentRoad = v.edges.any { eid ->
                val owner = roads[eid]
                owner != null && owner != aiId
            }
            if (touchesOpponentRoad) {
                score += if (difficulty == AiDifficulty.MASTER) 5.5f else 3.2f
            }
        }

        // Hard & Master check expansion room around a setup vertex so it isn't boxed into a dead coast
        if (difficulty >= AiDifficulty.HARD && isSetup) {
            val openTwoStepSpots = v.neighbors.sumOf { mid ->
                board.vertices[mid].neighbors.count { target ->
                    target != vid &&
                        !buildings.containsKey(target) &&
                        board.vertices[target].neighbors.none { buildings.containsKey(it) }
                }
            }
            score += minOf(openTwoStepSpots, 4) * (if (difficulty == AiDifficulty.MASTER) 1.3f else 0.8f)
        }

        val noise = when (difficulty) {
            AiDifficulty.EASY -> rng.nextFloat() * 14.0f
            AiDifficulty.MEDIUM -> rng.nextFloat() * 2.2f
            AiDifficulty.HARD -> rng.nextFloat() * 0.35f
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
        rng: Random = Random.Default,
        isCitiesAndKnights: Boolean = board.expansionMode.hasCitiesAndKnights,
        player: PlayerState? = null
    ): Int {
        if (validCities.size <= 1) return validCities.first()
        if (difficulty == AiDifficulty.EASY) {
            return validCities[rng.nextInt(validCities.size)]
        }
        val profile = AiTacticalContext.computeProductionProfile(aiId, board, buildings)
        return validCities.maxByOrNull { vid ->
            val v = board.vertices[vid]
            var production = 0f
            v.hexes.forEach { hid ->
                val h = board.hexes[hid]
                if (h.isFog) return@forEach
                val pips = PIPS[h.number] ?: 0
                if (h.terrain == TerrainType.GOLD) {
                    production += pips * 1.75f
                    return@forEach
                }
                val res = h.terrain.resource ?: return@forEach
                val resWeight = if (difficulty >= AiDifficulty.HARD &&
                    (res == ResourceType.ORE || res == ResourceType.GRAIN)
                ) 1.38f else 1.0f
                val scarcityBoost = if (difficulty == AiDifficulty.MASTER) {
                    AiTacticalContext.resourceScarcityWeight(res, profile)
                } else 1.0f
                production += pips * resWeight * scarcityBoost

                // In Cities & Knights, upgrading settlements on Forest/Pasture/Mountains unlocks Commodity generation!
                if (isCitiesAndKnights && difficulty >= AiDifficulty.MEDIUM) {
                    val comm = h.terrain.commodity
                    if (comm != null) {
                        val matchingTrack = CityImprovementTrack.entries.firstOrNull { it.commodity == comm }
                        val curLv = matchingTrack?.let { player?.cityImprovements?.get(it) ?: 0 } ?: 0
                        val trackBonus = when {
                            curLv == 3 -> 1.45f // Pushing Lv 4 Metropolis!
                            curLv == 2 -> 1.30f // Pushing Lv 3 special power!
                            else -> 1.12f
                        }
                        val commFactor = if (difficulty >= AiDifficulty.HARD) 0.95f else 0.55f
                        production += pips * commFactor * trackBonus
                    }
                }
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
        val ownedProfile = AiTacticalContext.computeProductionProfile(aiId, board, buildings)
        val archetype = AiTacticalContext.archetypeForSeat(aiId)
        val currentRoadLen = CatanRulesEngine.computeLongestRoad(aiId, board, buildings, roads)
        val maxOpponentRoad = players
            .filter { it.id != aiId }
            .maxOfOrNull { CatanRulesEngine.computeLongestRoad(it.id, board, buildings, roads) } ?: 0

        return validEdges.maxByOrNull { eid ->
            val edge = board.edges[eid]
            var score = maxOf(
                scoreVertexForDifficulty(
                    aiId, edge.v1, false, difficulty, board, buildings, roads,
                    ownedResources, ownedNumbers, rng, ownedProfile = ownedProfile, archetype = archetype
                ),
                scoreVertexForDifficulty(
                    aiId, edge.v2, false, difficulty, board, buildings, roads,
                    ownedResources, ownedNumbers, rng, ownedProfile = ownedProfile, archetype = archetype
                )
            ) * 0.45f

            if (difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) {
                // 2-ply lookahead: reward roads pointing toward legal buildable settlement spots,
                // contested sites opponents are racing toward, and 2:1 ports matching our strongest resource
                val endpoints = listOf(edge.v1, edge.v2)
                var bestExpansionSpot = 0f
                var contestedRaceBonus = 0f
                var harborPursuitBonus = 0f

                for (ep in endpoints) {
                    val vEp = board.vertices[ep]
                    val canSettleHere = !buildings.containsKey(ep) &&
                        vEp.neighbors.none { buildings.containsKey(it) }
                    if (canSettleHere) {
                        val spotScore = scoreVertexForDifficulty(
                            aiId, ep, false, difficulty, board, buildings, roads,
                            ownedResources, ownedNumbers, rng, ownedProfile = ownedProfile, archetype = archetype
                        )
                        bestExpansionSpot = maxOf(bestExpansionSpot, spotScore * 1.18f)

                        // Race-blocking: opponent already has a road touching this open settlement vertex!
                        val opponentRacingHere = vEp.edges.any { otherE ->
                            val owner = roads[otherE]
                            owner != null && owner != aiId
                        }
                        if (opponentRacingHere) {
                            contestedRaceBonus = maxOf(
                                contestedRaceBonus,
                                if (difficulty == AiDifficulty.MASTER) 12.5f else 7.5f
                            )
                        }

                        // Specialty 2:1 harbor matching a strong resource we already produce
                        val portRes = vEp.port?.resource
                        if (portRes != null && (ownedProfile.resourcePips[portRes] ?: 0) >= 4) {
                            harborPursuitBonus = maxOf(
                                harborPursuitBonus,
                                (ownedProfile.resourcePips[portRes] ?: 0) * 1.2f * archetype.harborBias
                            )
                        }
                    }

                    // One more hop ahead
                    for (nextV in vEp.neighbors) {
                        val vNext = board.vertices[nextV]
                        val canSettleNext = !buildings.containsKey(nextV) &&
                            vNext.neighbors.none { buildings.containsKey(it) }
                        if (canSettleNext) {
                            val hopScore = scoreVertexForDifficulty(
                                aiId, nextV, false, difficulty, board, buildings, roads,
                                ownedResources, ownedNumbers, rng, ownedProfile = ownedProfile, archetype = archetype
                            )
                            bestExpansionSpot = maxOf(bestExpansionSpot, hopScore * 0.74f)

                            val portRes = vNext.port?.resource
                            if (portRes != null && (ownedProfile.resourcePips[portRes] ?: 0) >= 4) {
                                harborPursuitBonus = maxOf(
                                    harborPursuitBonus,
                                    (ownedProfile.resourcePips[portRes] ?: 0) * 0.7f * archetype.harborBias
                                )
                            }
                        }
                    }
                }
                score += bestExpansionSpot + contestedRaceBonus + harborPursuitBonus

                // Evaluate Longest Road race value
                val simRoads = roads + (eid to aiId)
                val newRoadLen = CatanRulesEngine.computeLongestRoad(aiId, board, buildings, simRoads)
                val gainedLength = newRoadLen - currentRoadLen
                if (gainedLength > 0) {
                    val claimsAward = newRoadLen >= 5 && longestRoadOwner != aiId &&
                        (longestRoadOwner == null || newRoadLen > maxOpponentRoad)
                    val defendsAward = longestRoadOwner == aiId && maxOpponentRoad >= newRoadLen - 1
                    score += when {
                        claimsAward -> (if (difficulty == AiDifficulty.MASTER) 38f else 26f) * archetype.roadBias
                        defendsAward -> (if (difficulty == AiDifficulty.MASTER) 18f else 11f) * archetype.roadBias
                        newRoadLen >= 4 -> (if (difficulty == AiDifficulty.MASTER) 11f else 6.5f) * archetype.roadBias
                        else -> 3f * archetype.roadBias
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
        rng: Random = Random.Default,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Int = chooseRobberHexOrNull(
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
    ) ?: robberHex

    fun chooseRobberHexOrNull(
        aiId: Int,
        robberHex: Int,
        vpTarget: Int,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        rng: Random = Random.Default,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Int? {
        val validHexIds = TradersRulesEngine.getValidRobberHexes(
            moverId = aiId,
            currentRobberHex = robberHex,
            board = board,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        if (validHexIds.isEmpty()) return null

        if (difficulty == AiDifficulty.MEDIUM &&
            metropolises.isEmpty() &&
            merchant == null &&
            harbormasterOwner == null &&
            !board.tradersConfig.enableFriendlyRobber
        ) {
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

        // Unified visible VP across Base, Seafarers Foreign Islands, Cities & Knights, and Harbormaster
        val opponentVps = players
            .filter { it.id != aiId }
            .associate { p ->
                p.id to ExpansionRulesEngine.calcTotalVP(
                    pid = p.id,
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
        val topOpponentVp = opponentVps.values.maxOrNull() ?: 0
        val metroVertices = metropolises.values.associateBy { it.vertexId }

        val scoredHexes = validHexIds
            .mapNotNull { board.hexes.getOrNull(it) }
            .map { h ->
                val pips = (PIPS[h.number] ?: 0).toFloat()
                val goldBoost = if (h.terrain == TerrainType.GOLD) 1.6f else 1.0f
                val highValueResBoost = if (difficulty >= AiDifficulty.HARD &&
                    (h.terrain.resource == ResourceType.ORE || h.terrain.resource == ResourceType.GRAIN)
                ) 1.15f else 1.0f

                var sc = pips * goldBoost * highValueResBoost * when (difficulty) {
                    AiDifficulty.EASY -> 0.8f
                    AiDifficulty.MEDIUM -> 1.45f
                    AiDifficulty.HARD -> 1.9f
                    AiDifficulty.MASTER -> 2.25f
                }

                // Blocking an opponent's Merchant hex disrupts both 2:1 trades and their target tile
                if (merchant != null && merchant.hexId == h.id && merchant.ownerId != aiId) {
                    sc += when (difficulty) {
                        AiDifficulty.HARD -> 9f
                        AiDifficulty.MASTER -> 14f
                        AiDifficulty.MEDIUM -> 4f
                        AiDifficulty.EASY -> 0f
                    }
                }

                h.vertices.forEach { vid ->
                    val b = buildings[vid] ?: return@forEach
                    if (b.owner == aiId) {
                        val selfPenalty = when (difficulty) {
                            AiDifficulty.EASY -> 16f
                            AiDifficulty.MEDIUM -> 24f
                            AiDifficulty.HARD -> 44f
                            AiDifficulty.MASTER -> 68f
                        }
                        val ownScale = (if (b.type == BuildingType.CITY) 1.6f else 1f) + (pips * 0.25f)
                        sc -= selfPenalty * ownScale
                    } else {
                        val isMetro = metroVertices[vid]?.ownerId == b.owner
                        val mult = when {
                            isMetro -> 2.4f
                            b.type == BuildingType.CITY -> 2.1f
                            else -> 1.0f
                        }
                        val ownerVp = opponentVps[b.owner] ?: 0
                        val isLeader = ownerVp == topOpponentVp && topOpponentVp >= 3
                        val hasCards = players[b.owner].totalCards > 0

                        sc += when (difficulty) {
                            AiDifficulty.EASY -> (5f * mult) + (if (hasCards) 2f else 0f)
                            AiDifficulty.MEDIUM -> (pips * 1.0f + 8f + (if (isLeader) 5f else 0f)) * mult +
                                (if (hasCards) 3f else 0f)
                            AiDifficulty.HARD -> {
                                val leaderBonus = if (isLeader) 12f else 0f
                                val nearWinBonus = if (ownerVp >= vpTarget - 2) 15f else 0f
                                (pips * 2.1f + 8.5f + leaderBonus + nearWinBonus) * mult +
                                    (if (hasCards) 5.5f else 0f)
                            }
                            AiDifficulty.MASTER -> {
                                val threatScale = 1.0f +
                                    (if (isLeader) 0.85f else 0f) +
                                    (if (ownerVp >= vpTarget - 3) 0.70f else 0f) +
                                    (if (ownerVp >= vpTarget - 1) 1.05f else 0f)
                                val expectedLoss = (pips * 3.2f + 10f) * mult * threatScale
                                expectedLoss + (if (hasCards) 7.0f else 0f)
                            }
                        }
                    }
                }

                if (difficulty == AiDifficulty.EASY) {
                    sc += rng.nextFloat() * 18f
                }
                h.id to sc
            }
            .sortedByDescending { it.second }

        if (scoredHexes.isEmpty()) return null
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
        rng: Random = Random.Default,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Int {
        if (targets.size <= 1) return targets.first()
        if (difficulty == AiDifficulty.EASY) {
            return targets[rng.nextInt(targets.size)]
        }
        return targets.maxByOrNull { pid ->
            val vp = ExpansionRulesEngine.calcTotalVP(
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
            val p = players[pid]
            val commBonus = if (p.totalCommodities > 0) 8 else 0
            when (difficulty) {
                AiDifficulty.MEDIUM -> vp * 100 + (if (pid == 0) 1 else 0)
                AiDifficulty.HARD -> vp * 110 + p.totalCards * 3 + commBonus + (if (pid == 0) 1 else 0)
                AiDifficulty.MASTER -> vp * 135 + p.knights * 12 + p.longestRoadLen * 4 + p.totalCards * 2 + commBonus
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
        rng: Random = Random.Default,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        barbarianPosition: Int = 0,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        damagedRoads: Set<Int> = emptySet()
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
        // (including Barbarian-urgent Knight defense and Seafarers Ships) and drop over-produced excess first
        val profile = AiTacticalContext.computeProductionProfile(player.id, board, buildings)
        val archetype = AiTacticalContext.archetypeForSeat(player.id)
        val goal = AiTacticalContext.computeBestBuildGoal(
            ai = player,
            archetype = archetype,
            board = board,
            buildings = buildings,
            roads = roads,
            ships = ships,
            knights = knights,
            metropolises = metropolises,
            barbarianPosition = barbarianPosition,
            devDeckNotEmpty = devDeckNotEmpty,
            damagedRoads = damagedRoads
        )
        val targetCost = goal?.cost ?: findBestBuildGoal(player, board, buildings, roads, devDeckNotEmpty, damagedRoads)
        val reserve = targetCost?.mapValues { (res, need) ->
            minOf(need, hand[res] ?: 0)
        } ?: emptyMap()

        repeat(drop) {
            // First drop cards strictly above protected build reserve, preferring over-produced resources
            val unprotected = ResourceType.entries
                .filter { (hand[it] ?: 0) > (reserve[it] ?: 0) }
                .maxByOrNull { r ->
                    val excess = (hand[r] ?: 0) - (reserve[r] ?: 0)
                    val scarcity = AiTacticalContext.resourceScarcityWeight(r, profile)
                    // Lower scarcity (higher own pip production) => safer to discard first
                    val prodEase = (1.8f - scarcity) * 2.5f
                    val lateGameKeepPenalty = if (difficulty == AiDifficulty.MASTER &&
                        (r == ResourceType.ORE || r == ResourceType.GRAIN)
                    ) -1.2f else 0f
                    excess * 4.0f + prodEase + lateGameKeepPenalty
                }

            val pick = unprotected ?: ResourceType.entries
                .filter { (hand[it] ?: 0) > 0 }
                .maxByOrNull { r ->
                    val count = hand[r] ?: 0
                    val scarcity = AiTacticalContext.resourceScarcityWeight(r, profile)
                    count * 3.0f + (1.8f - scarcity) * 2.0f
                }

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
        rng: Random = Random.Default,
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        harbormasterOwner: Int? = null
    ): Boolean {
        val ai = players[aiId]
        val blockedHex = board.hexes.getOrNull(robberHex)
        val blockedMine = blockedHex?.vertices?.any { vid -> buildings[vid]?.owner == aiId } == true
        val maxOtherKnights = players.filter { it.id != aiId }.maxOfOrNull { it.knights } ?: 0
        val wouldClaimArmy = (ai.knights + 1) >= 3 &&
            largestArmyOwner != aiId &&
            (largestArmyOwner == null || (ai.knights + 1) > maxOtherKnights)
        val defendsArmy = largestArmyOwner == aiId && maxOtherKnights >= ai.knights

        if (board.tradersConfig.enableFriendlyRobber && !wouldClaimArmy && !defendsArmy) {
            val validRobberHexes = TradersRulesEngine.getValidRobberHexes(
                moverId = aiId,
                currentRobberHex = robberHex,
                board = board,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant,
                harbormasterOwner = harbormasterOwner
            )
            if (validRobberHexes.isEmpty()) return false
        }

        return when (difficulty) {
            AiDifficulty.EASY -> blockedMine && rng.nextFloat() < 0.55f
            AiDifficulty.MEDIUM -> blockedMine || ai.knights >= 2
            AiDifficulty.HARD -> blockedMine || wouldClaimArmy || defendsArmy || ai.knights >= 2
            AiDifficulty.MASTER -> {
                val leaderNearWin = players
                    .filter { it.id != aiId }
                    .any { other ->
                        ExpansionRulesEngine.calcTotalVP(
                            other.id, false, players, buildings, longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner
                        ) >= vpTarget - 2
                    }
                blockedMine || wouldClaimArmy || defendsArmy || ai.knights >= 2 || leaderNearWin
            }
        }
    }

    fun chooseYearOfPlentyResources(
        ai: PlayerState,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        devDeckNotEmpty: Boolean,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        damagedRoads: Set<Int> = emptySet()
    ): Pair<ResourceType, ResourceType> {
        if (difficulty == AiDifficulty.EASY || difficulty == AiDifficulty.MEDIUM) {
            return ResourceType.GRAIN to ResourceType.ORE
        }

        val profile = AiTacticalContext.computeProductionProfile(ai.id, board, buildings)

        // Hard & Master: pick the exact 2 resources that complete the highest-value build now
        val candidateCosts = buildList {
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
            if (devDeckNotEmpty && !board.expansionMode.hasCitiesAndKnights) add(BUILD_COST_DEV)
            if (board.expansionMode.hasSeafarers && ai.shipsLeft > 0) add(BUILD_COST_SHIP)
            if (ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights, damagedRoads).isNotEmpty()) {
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
                    // Second pick: fill scarcest-produced resource in hand (weighted by Ore/Grain value)
                    ResourceType.entries.maxByOrNull { res ->
                        val held = ai.res[res] ?: 0
                        val scarcity = AiTacticalContext.resourceScarcityWeight(res, profile)
                        val cityWeight = if (res == ResourceType.ORE || res == ResourceType.GRAIN) 0.35f else 0f
                        scarcity + cityWeight - held * 0.45f
                    } ?: ResourceType.ORE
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
        rng: Random = Random.Default,
        damagedRoads: Set<Int> = emptySet()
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
        val profile = AiTacticalContext.computeProductionProfile(aiId, board, buildings)
        val goalCost = findBestBuildGoal(ai, board, buildings, roads, devDeckNotEmpty, damagedRoads)
        val bestEntry = nonZero.maxByOrNull { (res, stolenCount) ->
            val missingForGoal = ((goalCost?.get(res) ?: 0) - (ai.res[res] ?: 0)).coerceAtLeast(0)
            val synergyBonus = if (missingForGoal > 0) minOf(stolenCount, missingForGoal) * 2.5f else 0f
            val scarcity = AiTacticalContext.resourceScarcityWeight(res, profile)
            stolenCount * 3.0f * scarcity + synergyBonus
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
     * Decides whether an AI turn's table offer should prompt the human player.
     * No artificial cooldowns or strategy-limiting filters are applied — an AI will
     * prompt whenever offers are unmuted and the human actually holds the requested cards.
     * AI-to-AI table trading always runs independently regardless of this gate.
     */
    fun shouldPromptHumanForAiTableOffer(
        offer: com.example.model.AiTurnTableOfferCandidate,
        human: PlayerState,
        aiTradeOffersMuted: Boolean
    ): Boolean {
        if (aiTradeOffersMuted) return false
        return CatanRulesEngine.canAfford(human, offer.requests)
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
        devDeckNotEmpty: Boolean,
        damagedRoads: Set<Int> = emptySet()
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
            if (ai.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, damagedRoads = damagedRoads).isNotEmpty()) {
                add(BUILD_COST_ROAD)
            }
        }
        return candidates.minByOrNull { cost ->
            cost.entries.sumOf { (res, need) -> (need - (ai.res[res] ?: 0)).coerceAtLeast(0) }
        }
    }
}
