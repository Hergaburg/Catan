package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_ACTIVATE_KNIGHT
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_CITY_MEDICINE
import com.example.model.BUILD_COST_CITY_WALL
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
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
import com.example.model.ResourceType
import com.example.model.ShipPiece
import com.example.model.TerrainType

/**
 * Subtle seat-derived playstyle tendencies that diversify AI opponents without forcing
 * rigid bad moves when the map dictates another path.
 */
enum class AiArchetype(
    val cityBias: Float,
    val settlementBias: Float,
    val roadBias: Float,
    val devBias: Float,
    val harborBias: Float,
    val improvementBias: Float,
    val knightBias: Float,
    val tradeOpenness: Float
) {
    CITY_HARBOR(
        cityBias = 1.15f,
        settlementBias = 0.96f,
        roadBias = 0.90f,
        devBias = 1.04f,
        harborBias = 1.24f,
        improvementBias = 1.12f,
        knightBias = 0.96f,
        tradeOpenness = 0.0f
    ),
    ROAD_EXPANDER(
        cityBias = 0.95f,
        settlementBias = 1.14f,
        roadBias = 1.22f,
        devBias = 0.94f,
        harborBias = 0.96f,
        improvementBias = 0.96f,
        knightBias = 1.14f,
        tradeOpenness = -0.04f
    ),
    MERCANTILE_DEV(
        cityBias = 1.05f,
        settlementBias = 1.00f,
        roadBias = 0.94f,
        devBias = 1.20f,
        harborBias = 1.14f,
        improvementBias = 1.14f,
        knightBias = 1.00f,
        tradeOpenness = 0.12f
    ),
    METROPOLIS_KNIGHT(
        cityBias = 1.12f,
        settlementBias = 0.98f,
        roadBias = 0.96f,
        devBias = 1.02f,
        harborBias = 1.02f,
        improvementBias = 1.20f,
        knightBias = 1.18f,
        tradeOpenness = 0.04f
    )
}

data class PlayerProductionProfile(
    val resourcePips: Map<ResourceType, Int>,
    val commodityPips: Map<CommodityType, Int>,
    val goldPips: Int,
    val distinctNumbers: Set<Int>,
    val totalPips: Int
)

enum class AiPlannedAction {
    CITY_IMPROVEMENT,
    KNIGHT_DEFENSE,
    CITY_WALL,
    CITY,
    SETTLEMENT,
    SHIP,
    ROAD,
    DEV_CARD,
    HOLD
}

data class AiBuildGoal(
    val action: AiPlannedAction,
    val cost: Map<ResourceType, Int>,
    val label: String,
    val priorityScore: Float,
    val missingCards: Int,
    val isMajor: Boolean
)

data class AiTacticalSnapshot(
    val aiId: Int,
    val archetype: AiArchetype,
    val visibleVp: Map<Int, Int>,
    val selfVp: Int,
    val leaderId: Int?,
    val leaderVp: Int,
    val vpTarget: Int,
    val productionByPlayer: Map<Int, PlayerProductionProfile>,
    val safeHandLimitByPlayer: Map<Int, Int>,
    val myProduction: PlayerProductionProfile,
    val mySafeHandLimit: Int,
    val activeGoal: AiBuildGoal?
)

/**
 * Shared offline tactical board analyzer used across core strategy, trading, and expansion engines.
 * Strictly reads public board state plus the deciding AI's own private hand (zero cheating).
 */
object AiTacticalContext {

    fun archetypeForSeat(playerId: Int): AiArchetype = when (playerId) {
        1 -> AiArchetype.CITY_HARBOR
        2 -> AiArchetype.ROAD_EXPANDER
        3 -> AiArchetype.MERCANTILE_DEV
        else -> AiArchetype.entries[playerId.coerceAtLeast(0) % AiArchetype.entries.size]
    }

    fun computeProductionProfile(
        playerId: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        robberHex: Int? = null
    ): PlayerProductionProfile {
        val resPips = ResourceType.entries.associateWith { 0 }.toMutableMap()
        val commPips = CommodityType.entries.associateWith { 0 }.toMutableMap()
        var goldPips = 0
        val distinctNums = mutableSetOf<Int>()
        val isCK = board.expansionMode.hasCitiesAndKnights

        buildings.forEach { (vid, b) ->
            if (b.owner != playerId) return@forEach
            val v = board.vertices.getOrNull(vid) ?: return@forEach
            val isCity = b.type == BuildingType.CITY
            v.hexes.forEach { hid ->
                val h = board.hexes.getOrNull(hid) ?: return@forEach
                if (!h.isVisibleLand) return@forEach
                val num = h.number ?: return@forEach
                val rawPips = PIPS[num] ?: 0
                if (rawPips <= 0) return@forEach
                // Robber temporarily halves perceived expected production rather than zeroing permanently
                val effectivePips = if (robberHex == hid) (rawPips / 2).coerceAtLeast(1) else rawPips
                distinctNums.add(num)

                if (h.terrain == TerrainType.GOLD) {
                    goldPips += effectivePips * (if (isCity) 2 else 1)
                    return@forEach
                }

                val res = h.terrain.resource ?: return@forEach
                val comm = h.terrain.commodity
                if (isCity && isCK && comm != null) {
                    resPips[res] = (resPips[res] ?: 0) + effectivePips
                    commPips[comm] = (commPips[comm] ?: 0) + effectivePips
                } else {
                    resPips[res] = (resPips[res] ?: 0) + effectivePips * (if (isCity) 2 else 1)
                }
            }
        }

        val total = resPips.values.sum() + commPips.values.sum() + goldPips
        return PlayerProductionProfile(
            resourcePips = resPips,
            commodityPips = commPips,
            goldPips = goldPips,
            distinctNumbers = distinctNums,
            totalPips = total
        )
    }

    /**
     * Returns a scarcity multiplier for [res] based on how poorly [profile] produces it.
     * Higher values mean the AI struggles to draw this resource naturally and values receiving it more.
     */
    fun resourceScarcityWeight(res: ResourceType, profile: PlayerProductionProfile): Float {
        val pips = profile.resourcePips[res] ?: 0
        return when {
            pips <= 0 -> 1.55f
            pips <= 2 -> 1.32f
            pips <= 4 -> 1.12f
            pips <= 7 -> 0.96f
            pips <= 10 -> 0.84f
            else -> 0.72f
        }
    }

    fun buildSnapshot(
        aiId: Int,
        vpTarget: Int,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        players: List<PlayerState>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        cityWalls: Set<Int> = emptySet(),
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        robberHex: Int? = null,
        barbarianPosition: Int = 0,
        devDeckNotEmpty: Boolean = false,
        medicineDiscountActive: Boolean = false,
        harbormasterOwner: Int? = null,
        damagedRoads: Set<Int> = emptySet()
    ): AiTacticalSnapshot {
        val visibleVp = players.associate { p ->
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
        val selfVp = visibleVp[aiId] ?: 0
        val topOpponent = visibleVp.entries.filter { it.key != aiId }.maxByOrNull { it.value }
        val productionMap = players.associate { p ->
            p.id to computeProductionProfile(p.id, board, buildings, robberHex)
        }
        val safeLimits = players.associate { p ->
            p.id to ExpansionRulesEngine.getHandLimit(p.id, buildings, cityWalls)
        }
        val myProd = productionMap[aiId] ?: computeProductionProfile(aiId, board, buildings, robberHex)
        val myLimit = safeLimits[aiId] ?: 7
        val archetype = archetypeForSeat(aiId)
        val ai = players.getOrNull(aiId)

        val goal = if (ai != null) {
            computeBestBuildGoal(
                ai = ai,
                archetype = archetype,
                board = board,
                buildings = buildings,
                roads = roads,
                ships = ships,
                knights = knights,
                cityWalls = cityWalls,
                metropolises = metropolises,
                barbarianPosition = barbarianPosition,
                devDeckNotEmpty = devDeckNotEmpty,
                medicineDiscountActive = medicineDiscountActive,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                vpTarget = vpTarget,
                selfVp = selfVp,
                damagedRoads = damagedRoads
            )
        } else null

        return AiTacticalSnapshot(
            aiId = aiId,
            archetype = archetype,
            visibleVp = visibleVp,
            selfVp = selfVp,
            leaderId = topOpponent?.key,
            leaderVp = topOpponent?.value ?: 0,
            vpTarget = vpTarget,
            productionByPlayer = productionMap,
            safeHandLimitByPlayer = safeLimits,
            myProduction = myProd,
            mySafeHandLimit = myLimit,
            activeGoal = goal
        )
    }

    fun computeBestBuildGoal(
        ai: PlayerState,
        archetype: AiArchetype,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        cityWalls: Set<Int> = emptySet(),
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        barbarianPosition: Int = 0,
        devDeckNotEmpty: Boolean = false,
        medicineDiscountActive: Boolean = false,
        longestRoadOwner: Int? = null,
        largestArmyOwner: Int? = null,
        vpTarget: Int = 10,
        selfVp: Int = 0,
        damagedRoads: Set<Int> = emptySet()
    ): AiBuildGoal? {
        val isCK = board.expansionMode.hasCitiesAndKnights
        val isSeafarers = board.expansionMode.hasSeafarers
        val goals = mutableListOf<AiBuildGoal>()

        fun missingCount(cost: Map<ResourceType, Int>): Int =
            cost.entries.sumOf { (res, need) -> (need - (ai.res[res] ?: 0)).coerceAtLeast(0) }

        val validCities = if (ai.citiesLeft > 0) {
            CatanRulesEngine.getValidCityVertices(ai.id, buildings)
        } else emptyList()
        if (validCities.isNotEmpty()) {
            val cost = if (medicineDiscountActive) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY
            val miss = missingCount(cost)
            val ckCityBonus = if (isCK) 12f else 0f
            val winBonus = if (selfVp + 1 >= vpTarget) 40f else 0f
            val base = (44f + ckCityBonus + winBonus) * archetype.cityBias - miss * 11.5f
            goals.add(AiBuildGoal(AiPlannedAction.CITY, cost, "City", base, miss, isMajor = true))
        }

        val validSet = if (ai.settlementsLeft > 0) {
            CatanRulesEngine.getValidSettlementVertices(ai.id, false, board, buildings, roads, ships, knights)
        } else emptyList()
        if (validSet.isNotEmpty()) {
            val miss = missingCount(BUILD_COST_SETTLEMENT)
            val winBonus = if (selfVp + 1 >= vpTarget) 40f else 0f
            val base = (40f + winBonus) * archetype.settlementBias - miss * 11.0f
            goals.add(AiBuildGoal(AiPlannedAction.SETTLEMENT, BUILD_COST_SETTLEMENT, "Settlement", base, miss, isMajor = true))
        }

        if (isCK) {
            val needDefense = ExpansionAiEngine.shouldPrioritizeBarbarianDefense(
                aiId = ai.id,
                difficulty = AiDifficulty.HARD,
                barbarianPosition = barbarianPosition,
                buildings = buildings,
                knights = knights,
                metropolises = metropolises
            )
            val hasInactive = knights.values.any { it.owner == ai.id && !it.isActive }
            if (hasInactive && (needDefense || barbarianPosition >= 4)) {
                val miss = missingCount(BUILD_COST_ACTIVATE_KNIGHT)
                val urgency = if (barbarianPosition >= 5) 48f else 32f
                goals.add(
                    AiBuildGoal(
                        AiPlannedAction.KNIGHT_DEFENSE,
                        BUILD_COST_ACTIVATE_KNIGHT,
                        "Activate Knight",
                        urgency * archetype.knightBias - miss * 12f,
                        miss,
                        isMajor = needDefense
                    )
                )
            } else if (needDefense && ExpansionRulesEngine.canRecruitBasicKnight(ai.id, knights) &&
                ExpansionRulesEngine.getValidKnightPlacementVertices(ai.id, board, buildings, roads, ships, knights).isNotEmpty()
            ) {
                val miss = missingCount(BUILD_COST_KNIGHT)
                val urgency = if (barbarianPosition >= 5) 46f else 34f
                goals.add(
                    AiBuildGoal(
                        AiPlannedAction.KNIGHT_DEFENSE,
                        BUILD_COST_KNIGHT,
                        "Knight",
                        urgency * archetype.knightBias - miss * 11f,
                        miss,
                        isMajor = true
                    )
                )
            }

            val wallVerts = ExpansionRulesEngine.getValidCityWallVertices(ai.id, buildings, cityWalls)
            if (wallVerts.isNotEmpty() && ai.totalCards >= 5) {
                val miss = missingCount(BUILD_COST_CITY_WALL)
                goals.add(
                    AiBuildGoal(
                        AiPlannedAction.CITY_WALL,
                        BUILD_COST_CITY_WALL,
                        "City Wall",
                        23f - miss * 10f,
                        miss,
                        isMajor = false
                    )
                )
            }
        }

        if (isSeafarers && ai.shipsLeft > 0) {
            val validShips = ExpansionRulesEngine.getValidShipEdges(ai.id, null, board, buildings, roads, ships, knights)
            if (validShips.isNotEmpty()) {
                val miss = missingCount(BUILD_COST_SHIP)
                val islandRace = if (ai.foreignIslandVp == 0) 8f else 2f
                goals.add(
                    AiBuildGoal(
                        AiPlannedAction.SHIP,
                        BUILD_COST_SHIP,
                        "Ship",
                        (24f + islandRace) * archetype.roadBias - miss * 10f,
                        miss,
                        isMajor = false
                    )
                )
            }
        }

        if (ai.roadsLeft > 0) {
            val validRoads = CatanRulesEngine.getValidRoadEdges(ai.id, null, board, buildings, roads, ships, knights, damagedRoads)
            if (validRoads.isNotEmpty()) {
                val miss = missingCount(BUILD_COST_ROAD)
                val roadUrgency = when {
                    validSet.isEmpty() -> 28f
                    ai.longestRoadLen >= 4 && longestRoadOwner != ai.id -> 30f
                    else -> 18f
                }
                goals.add(
                    AiBuildGoal(
                        AiPlannedAction.ROAD,
                        BUILD_COST_ROAD,
                        "Road",
                        roadUrgency * archetype.roadBias - miss * 10f,
                        miss,
                        isMajor = false
                    )
                )
            }
        }

        if (!isCK && devDeckNotEmpty) {
            val miss = missingCount(BUILD_COST_DEV)
            val armyRace = if (ai.knights >= 2 && largestArmyOwner != ai.id) 10f else 0f
            goals.add(
                AiBuildGoal(
                    AiPlannedAction.DEV_CARD,
                    BUILD_COST_DEV,
                    "Dev Card",
                    (22f + armyRace) * archetype.devBias - miss * 10f,
                    miss,
                    isMajor = false
                )
            )
        }

        return goals.maxByOrNull { it.priorityScore }
    }

    /**
     * Utility-scored build planner for a single build iteration on the AI's turn.
     * Evaluates every actionable build option plus a smart HOLD option on Hard/Master when
     * the AI is safely below its discard limit and 1 card away from a major VP upgrade.
     */
    fun chooseBestBuildAction(
        ai: PlayerState,
        difficulty: AiDifficulty,
        snapshot: AiTacticalSnapshot,
        canCityImprovement: Boolean,
        improvementClaimsMetropolis: Boolean,
        improvementUnlocksLv3: Boolean,
        canKnightDefense: Boolean,
        knightDefenseUrgent: Boolean,
        canCityWall: Boolean,
        freeCityWall: Boolean,
        canCity: Boolean,
        canSettlement: Boolean,
        canShip: Boolean,
        shipOpensNewTarget: Boolean,
        canRoad: Boolean,
        roadOpensExpansionOrAward: Boolean,
        canDevCard: Boolean,
        cityCost: Map<ResourceType, Int>,
        hasValidCitySite: Boolean,
        hasValidSettlementSite: Boolean,
        largestArmyOwner: Int?
    ): AiPlannedAction {
        val arch = snapshot.archetype
        val overSafeLimit = ai.totalCards > snapshot.mySafeHandLimit
        val nearSafeLimit = ai.totalCards >= snapshot.mySafeHandLimit
        val winInOne = snapshot.selfVp + 1 >= snapshot.vpTarget
        val winInTwo = snapshot.selfVp + 2 >= snapshot.vpTarget

        val candidates = mutableListOf<Pair<AiPlannedAction, Float>>()

        if (canCityImprovement) {
            val score = when {
                improvementClaimsMetropolis -> if (winInTwo) 140f else 112f
                improvementUnlocksLv3 -> 78f
                else -> 58f
            } * arch.improvementBias
            candidates.add(AiPlannedAction.CITY_IMPROVEMENT to score)
        }

        if (canKnightDefense) {
            val score = (if (knightDefenseUrgent) 96f else 44f) * arch.knightBias
            candidates.add(AiPlannedAction.KNIGHT_DEFENSE to score)
        }

        if (canCity) {
            val score = (if (winInOne) 135f else 84f) * arch.cityBias + (if (overSafeLimit) 10f else 0f)
            candidates.add(AiPlannedAction.CITY to score)
        }

        if (canSettlement) {
            val score = (if (winInOne) 132f else 78f) * arch.settlementBias + (if (overSafeLimit) 10f else 0f)
            candidates.add(AiPlannedAction.SETTLEMENT to score)
        }

        if (canCityWall) {
            val wallScore = when {
                freeCityWall -> 88f
                overSafeLimit -> 56f
                nearSafeLimit -> 42f
                else -> 24f
            }
            candidates.add(AiPlannedAction.CITY_WALL to wallScore)
        }

        if (canShip) {
            val shipScore = (if (shipOpensNewTarget) 54f else 32f) * arch.roadBias + (if (overSafeLimit) 14f else 0f)
            candidates.add(AiPlannedAction.SHIP to shipScore)
        }

        if (canRoad) {
            val roadScore = (if (roadOpensExpansionOrAward) 52f else 26f) * arch.roadBias + (if (overSafeLimit) 14f else 0f)
            candidates.add(AiPlannedAction.ROAD to roadScore)
        }

        if (canDevCard) {
            val armyBoost = if (ai.knights >= 2 && largestArmyOwner != ai.id) 24f else 0f
            val devScore = (38f + armyBoost) * arch.devBias + (if (overSafeLimit) 14f else 0f)
            candidates.add(AiPlannedAction.DEV_CARD to devScore)
        }

        if (candidates.isEmpty()) return AiPlannedAction.HOLD

        // Smart Hold (Hard & Master only): protect cards when safely below discard limit and
        // exactly 1 card short of a City or Settlement instead of wasting them on a low-impact action.
        if (difficulty >= AiDifficulty.HARD && !overSafeLimit && !canCity && !canSettlement) {
            val missingForCity = if (hasValidCitySite) {
                cityCost.entries.sumOf { (r, need) -> (need - (ai.res[r] ?: 0)).coerceAtLeast(0) }
            } else 99
            val missingForSet = if (hasValidSettlementSite) {
                BUILD_COST_SETTLEMENT.entries.sumOf { (r, need) -> (need - (ai.res[r] ?: 0)).coerceAtLeast(0) }
            } else 99

            val closeToMajor = missingForCity == 1 || missingForSet == 1
            if (closeToMajor && ai.totalCards <= snapshot.mySafeHandLimit - (if (difficulty == AiDifficulty.MASTER) 0 else 1)) {
                val holdScore = if (difficulty == AiDifficulty.MASTER) 47f else 41f
                candidates.add(AiPlannedAction.HOLD to holdScore)
            }
        }

        return candidates.maxByOrNull { it.second }?.first ?: AiPlannedAction.HOLD
    }
}
