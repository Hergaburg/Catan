package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.AiTableTradeBroadcast
import com.example.model.Building
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.GameBoard
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PlayerState
import com.example.model.RIVAL_PERSONAS
import com.example.model.ResourceType
import com.example.model.RivalPersona
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.ShipPiece
import com.example.model.TableTradeRoundResult

/**
 * Pure local deterministic AI open-table trade evaluator.
 * Evaluates offers using each rival's live build goal, production scarcity, expansion-aware
 * VP standings, and subtle seat archetype — zero network calls, zero cheating.
 */
object RivalPersonaAiEngine {

    fun getPersona(rivalId: Int): RivalPersona {
        return RIVAL_PERSONAS[rivalId] ?: RIVAL_PERSONAS.getValue(1)
    }

    /**
     * Evaluates a human player's open-table trade offer across ALL seated AI opponents locally.
     */
    fun negotiateTableTradeWithAllAi(
        playerGives: Map<ResourceType, Int>,
        playerRequests: Map<ResourceType, Int>,
        vpTarget: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        board: GameBoard? = null,
        roads: Map<Int, Int> = emptyMap(),
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        barbarianPosition: Int = 0,
        devDeckNotEmpty: Boolean = true,
        playerGivesComm: Map<CommodityType, Int> = emptyMap(),
        playerRequestsComm: Map<CommodityType, Int> = emptyMap(),
        proposerId: Int = 0,
        harbormasterOwner: Int? = null,
        damagedRoads: Set<Int> = emptySet()
    ): TableTradeRoundResult {
        val human = players.firstOrNull { it.id == proposerId }
            ?: players.firstOrNull { it.isHuman }
            ?: return TableTradeRoundResult()
        val aiRivals = players.filter { !it.isHuman && it.id != human.id }
        val activeGives = playerGives.filterValues { it > 0 }
        val activeRequests = playerRequests.filterValues { it > 0 }
        val activeGivesComm = playerGivesComm.filterValues { it > 0 }
        val activeRequestsComm = playerRequestsComm.filterValues { it > 0 }

        val proposals = aiRivals.map { rival ->
            evaluateSingleRivalOffer(
                rival = rival,
                human = human,
                activeGives = activeGives,
                activeRequests = activeRequests,
                activeGivesComm = activeGivesComm,
                activeRequestsComm = activeRequestsComm,
                vpTarget = vpTarget,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                difficulty = difficulty,
                preferredIncomingResources = emptySet(),
                board = board,
                roads = roads,
                ships = ships,
                knights = knights,
                metropolises = metropolises,
                merchant = merchant,
                barbarianPosition = barbarianPosition,
                devDeckNotEmpty = devDeckNotEmpty,
                harbormasterOwner = harbormasterOwner,
                damagedRoads = damagedRoads
            )
        }

        return TableTradeRoundResult(
            proposedGives = activeGives,
            proposedReceives = activeRequests,
            responses = proposals,
            proposedGivesComm = activeGivesComm,
            proposedReceivesComm = activeRequestsComm
        )
    }

    /**
     * Evaluates a human player's direct counter-offer sent to a specific AI rival
     * (either during the human's trade negotiation or in response to an AI table broadcast).
     */
    fun evaluateHumanCounterToRival(
        rivalId: Int,
        playerGives: Map<ResourceType, Int>,
        playerRequests: Map<ResourceType, Int>,
        vpTarget: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        broadcastContext: AiTableTradeBroadcast? = null,
        board: GameBoard? = null,
        roads: Map<Int, Int> = emptyMap(),
        ships: Map<Int, ShipPiece> = emptyMap(),
        knights: Map<Int, KnightPiece> = emptyMap(),
        metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
        merchant: MerchantPiece? = null,
        barbarianPosition: Int = 0,
        devDeckNotEmpty: Boolean = true,
        playerGivesComm: Map<CommodityType, Int> = emptyMap(),
        playerRequestsComm: Map<CommodityType, Int> = emptyMap(),
        proposerId: Int = 0,
        harbormasterOwner: Int? = null,
        damagedRoads: Set<Int> = emptySet()
    ): RivalTradeProposal {
        val human = players.firstOrNull { it.id == proposerId }
            ?: players.firstOrNull { it.isHuman }
            ?: return RivalTradeProposal(
                rivalId = rivalId,
                rivalName = players.firstOrNull { it.id == rivalId }?.name ?: "AI",
                decision = RivalTradeDecision.REJECT,
                dialogue = "No trade possible right now.",
                moodTag = "GUARDED"
            )
        val rival = players.firstOrNull { it.id == rivalId }
            ?: return RivalTradeProposal(
                rivalId = rivalId,
                rivalName = "AI",
                decision = RivalTradeDecision.REJECT,
                dialogue = "No trade possible right now.",
                moodTag = "GUARDED"
            )

        val activeGives = playerGives.filterValues { it > 0 }
        val activeRequests = playerRequests.filterValues { it > 0 }
        val activeGivesComm = playerGivesComm.filterValues { it > 0 }
        val activeRequestsComm = playerRequestsComm.filterValues { it > 0 }
        val contextWanted = broadcastContext?.proposerRequests?.filterValues { it > 0 }?.keys ?: emptySet()

        return evaluateSingleRivalOffer(
            rival = rival,
            human = human,
            activeGives = activeGives,
            activeRequests = activeRequests,
            activeGivesComm = activeGivesComm,
            activeRequestsComm = activeRequestsComm,
            vpTarget = vpTarget,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            difficulty = difficulty,
            preferredIncomingResources = contextWanted,
            board = board,
            roads = roads,
            ships = ships,
            knights = knights,
            metropolises = metropolises,
            merchant = merchant,
            barbarianPosition = barbarianPosition,
            devDeckNotEmpty = devDeckNotEmpty,
            harbormasterOwner = harbormasterOwner,
            damagedRoads = damagedRoads
        )
    }

    private fun evaluateSingleRivalOffer(
        rival: PlayerState,
        human: PlayerState,
        activeGives: Map<ResourceType, Int>,
        activeRequests: Map<ResourceType, Int>,
        activeGivesComm: Map<CommodityType, Int>,
        activeRequestsComm: Map<CommodityType, Int>,
        vpTarget: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        difficulty: AiDifficulty,
        preferredIncomingResources: Set<ResourceType>,
        board: GameBoard?,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>,
        knights: Map<Int, KnightPiece>,
        metropolises: Map<CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?,
        barbarianPosition: Int,
        devDeckNotEmpty: Boolean,
        harbormasterOwner: Int?,
        damagedRoads: Set<Int>
    ): RivalTradeProposal {
        val persona = getPersona(rival.id)
        val archetype = AiTacticalContext.archetypeForSeat(rival.id)
        val rivalName = rival.name

        // Expansion-aware visible VP (includes Metropolises, Merchant, Defender VP, Foreign Islands, Harbormaster)
        val humanVp = ExpansionRulesEngine.calcTotalVP(
            pid = human.id,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            metropolises = metropolises,
            merchant = merchant,
            harbormasterOwner = harbormasterOwner
        )
        val rivalVp = ExpansionRulesEngine.calcTotalVP(
            pid = rival.id,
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
            AiDifficulty.MEDIUM -> 1
            AiDifficulty.HARD -> 2
            AiDifficulty.MASTER -> 3
        }
        val humanNearWin = humanVp >= vpTarget - embargoMargin
        val masterLeaderBlock = difficulty == AiDifficulty.MASTER &&
            humanVp >= vpTarget - 4 &&
            humanVp >= rivalVp + 2
        val embargoed = humanNearWin || masterLeaderBlock

        val totalGiveQty = activeGives.values.sum() + activeGivesComm.values.sum()
        val totalReqQty = activeRequests.values.sum() + activeRequestsComm.values.sum()

        val rivalCanSupply = totalReqQty > 0 &&
            CatanRulesEngine.canAffordBundle(rival, activeRequests, activeRequestsComm)
        val humanCanSupply = totalGiveQty > 0 &&
            CatanRulesEngine.canAffordBundle(human, activeGives, activeGivesComm)

        // Compute live build goal & production profile when board is provided
        val prodProfile = board?.let {
            AiTacticalContext.computeProductionProfile(rival.id, it, buildings)
        }
        val rivalGoal = board?.let {
            AiTacticalContext.computeBestBuildGoal(
                ai = rival,
                archetype = archetype,
                board = it,
                buildings = buildings,
                roads = roads,
                ships = ships,
                knights = knights,
                metropolises = metropolises,
                barbarianPosition = barbarianPosition,
                devDeckNotEmpty = devDeckNotEmpty,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                vpTarget = vpTarget,
                selfVp = rivalVp,
                damagedRoads = damagedRoads
            )
        }
        val goalCost = rivalGoal?.cost ?: emptyMap()
        val goalMissingResources = goalCost.entries
            .filter { (r, need) -> (rival.res[r] ?: 0) < need }
            .map { it.key }
            .toSet()

        val givesUsefulCommodity = activeGivesComm.keys.any { c ->
            val trackLv = rival.cityImprovements[c.improvementTrack()] ?: 0
            trackLv < 5 && (rival.commodities[c] ?: 0) < (trackLv + 1)
        }
        val takesPrizedCommodity = activeRequestsComm.entries.any { (c, qty) ->
            val trackLv = rival.cityImprovements[c.improvementTrack()] ?: 0
            trackLv < 5 && ((rival.commodities[c] ?: 0) - qty) < (trackLv + 1)
        }

        val givesGoalCard = activeGives.keys.any { it in goalMissingResources } || givesUsefulCommodity
        val takesGoalReservedCard = activeRequests.entries.any { (r, qty) ->
            val need = goalCost[r] ?: 0
            need > 0 && ((rival.res[r] ?: 0) - qty) < need
        } || takesPrizedCommodity

        val givesScarceToRival = activeGives.keys.any { r ->
            (rival.res[r] ?: 0) == 0 ||
                (prodProfile != null && AiTacticalContext.resourceScarcityWeight(r, prodProfile) >= 1.32f)
        } || activeGivesComm.isNotEmpty()
        val givesPreferredToRival = activeGives.keys.any {
            (it in persona.preferredResources && (rival.res[it] ?: 0) <= 1) ||
                it in preferredIncomingResources ||
                it in goalMissingResources
        } || givesUsefulCommodity
        val givesRequestedBroadcastCard = preferredIncomingResources.isNotEmpty() &&
            activeGives.keys.any { it in preferredIncomingResources }
        val takesPrizedFromRival = activeRequests.entries.any { (r, qty) ->
            (r in persona.preferredResources && ((rival.res[r] ?: 0) - qty) <= 0) ||
                (difficulty >= AiDifficulty.HARD && takesGoalReservedCard)
        } || (difficulty >= AiDifficulty.HARD && takesPrizedCommodity)
        val rivalHasSurplus = activeRequests.entries.all { (r, qty) ->
            val goalReserve = if (difficulty >= AiDifficulty.HARD) (goalCost[r] ?: 0) else 0
            (rival.res[r] ?: 0) - qty >= maxOf(1, goalReserve)
        } && activeRequestsComm.entries.all { (c, qty) ->
            (rival.commodities[c] ?: 0) - qty >= 1
        }

        // Compute net goal + scarcity utility delta for Hard/Master accuracy
        val utilityDelta = if (prodProfile != null) {
            var gain = 0f
            activeGives.forEach { (r, qty) ->
                val scarcity = AiTacticalContext.resourceScarcityWeight(r, prodProfile)
                val goalNeed = ((goalCost[r] ?: 0) - (rival.res[r] ?: 0)).coerceAtLeast(0)
                val goalFulfilled = minOf(qty, goalNeed)
                gain += qty * scarcity + goalFulfilled * 0.75f
            }
            activeGivesComm.forEach { (c, qty) ->
                val trackLv = rival.cityImprovements[c.improvementTrack()] ?: 0
                val need = if (trackLv < 5) ((trackLv + 1) - (rival.commodities[c] ?: 0)).coerceAtLeast(0) else 0
                gain += qty * 1.35f + minOf(qty, need) * 0.65f
            }
            var loss = 0f
            activeRequests.forEach { (r, qty) ->
                val scarcity = AiTacticalContext.resourceScarcityWeight(r, prodProfile)
                val heldAfter = (rival.res[r] ?: 0) - qty
                val goalNeed = goalCost[r] ?: 0
                val goalBreak = (goalNeed - heldAfter).coerceAtLeast(0).coerceAtMost(qty)
                loss += qty * scarcity + goalBreak * 0.90f
            }
            activeRequestsComm.forEach { (c, qty) ->
                val trackLv = rival.cityImprovements[c.improvementTrack()] ?: 0
                val heldAfter = (rival.commodities[c] ?: 0) - qty
                val need = if (trackLv < 5) trackLv + 1 else 0
                val breakPenalty = if (need > 0 && heldAfter < need) 0.85f else 0f
                loss += qty * 1.38f + breakPenalty
            }
            gain - loss + archetype.tradeOpenness
        } else 0f

        val baseSupplyValid = rivalCanSupply && humanCanSupply && !embargoed
        val shouldAccept = baseSupplyValid && when (difficulty) {
            AiDifficulty.EASY -> {
                totalGiveQty >= totalReqQty && (!takesPrizedFromRival || totalGiveQty > totalReqQty || givesRequestedBroadcastCard)
            }
            AiDifficulty.MEDIUM -> {
                (totalGiveQty > totalReqQty) ||
                    (totalGiveQty == totalReqQty && givesRequestedBroadcastCard && (!takesPrizedFromRival || rivalHasSurplus)) ||
                    (totalGiveQty == totalReqQty && (givesGoalCard || givesScarceToRival || givesPreferredToRival) && !takesPrizedFromRival) ||
                    (totalGiveQty == totalReqQty && rivalHasSurplus && givesScarceToRival)
            }
            AiDifficulty.HARD -> {
                (totalGiveQty > totalReqQty && !takesPrizedFromRival && (prodProfile == null || utilityDelta >= 0.15f)) ||
                    (totalGiveQty == totalReqQty && !takesPrizedFromRival &&
                        ((givesGoalCard && (rivalHasSurplus || utilityDelta >= 0.35f)) ||
                            (rivalHasSurplus && (givesScarceToRival || givesRequestedBroadcastCard))))
            }
            AiDifficulty.MASTER -> {
                val completesGoalNow = rivalGoal != null && rivalGoal.missingCards == 1 && givesGoalCard && !takesGoalReservedCard
                (completesGoalNow && totalGiveQty >= totalReqQty && (prodProfile == null || utilityDelta >= 0.25f)) ||
                    (totalGiveQty > totalReqQty && (givesGoalCard || givesScarceToRival || givesPreferredToRival) &&
                        !takesPrizedFromRival && (prodProfile == null || utilityDelta >= 0.45f)) ||
                    (totalGiveQty == totalReqQty && rivalHasSurplus && givesScarceToRival &&
                        (givesGoalCard || givesPreferredToRival) && !takesPrizedFromRival &&
                        (prodProfile == null || utilityDelta >= 0.35f))
            }
        }

        if (shouldAccept) {
            val giveText = CatanRulesEngine.formatTradeBundle(activeGives, activeGivesComm)
            val reqText = CatanRulesEngine.formatTradeBundle(activeRequests, activeRequestsComm)
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.ACCEPT,
                dialogue = "Agreed. I will trade $reqText for your $giveText.",
                moodTag = "PLEASED",
                playerGives = activeGives,
                playerReceives = activeRequests,
                playerGivesComm = activeGivesComm,
                playerReceivesComm = activeRequestsComm
            )
        }

        // Strict leader embargo on Master refuses to negotiate
        if (difficulty == AiDifficulty.MASTER && embargoed) {
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.REJECT,
                dialogue = "You are too close to victory for me to trade.",
                moodTag = "GUARDED"
            )
        }

        // Only make a counter-offer if the rival actually holds at least part of what the player asked for
        val availableRequested = buildMap {
            activeRequests.forEach { (r, reqQty) ->
                val held = rival.res[r] ?: 0
                val avail = minOf(reqQty, held)
                if (avail > 0) put(r, avail)
            }
        }
        val availableRequestedComm = buildMap {
            activeRequestsComm.forEach { (c, reqQty) ->
                val held = rival.commodities[c] ?: 0
                val avail = minOf(reqQty, held)
                if (avail > 0) put(c, avail)
            }
        }

        if (availableRequested.isEmpty() && availableRequestedComm.isEmpty()) {
            val reqText = CatanRulesEngine.formatTradeBundle(activeRequests, activeRequestsComm)
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.REJECT,
                dialogue = "I do not hold any $reqText to trade.",
                moodTag = "GUARDED"
            )
        }

        // For commodity-only counter offers, try sweetening with +1 resource/commodity the human holds
        if (availableRequested.isEmpty() && availableRequestedComm.isNotEmpty()) {
            val extraRes = ResourceType.entries
                .filter { (human.res[it] ?: 0) > (activeGives[it] ?: 0) }
                .maxByOrNull { r ->
                    var score = if (r in goalMissingResources) 8 else 0
                    if ((rival.res[r] ?: 0) == 0) score += 4
                    if (r in persona.preferredResources) score += 2
                    score
                }
            if (!embargoed && extraRes != null) {
                val counterRes = activeGives.toMutableMap().apply {
                    put(extraRes, (get(extraRes) ?: 0) + 1)
                }
                val counterComm = activeGivesComm.filterKeys { it !in availableRequestedComm }
                if (CatanRulesEngine.canAffordBundle(human, counterRes, counterComm) &&
                    CatanRulesEngine.canAffordBundle(rival, emptyMap(), availableRequestedComm)
                ) {
                    val askText = CatanRulesEngine.formatTradeBundle(counterRes, counterComm)
                    val offerText = CatanRulesEngine.formatTradeBundle(emptyMap(), availableRequestedComm)
                    return RivalTradeProposal(
                        rivalId = rival.id,
                        rivalName = rivalName,
                        rivalTitle = "",
                        decision = RivalTradeDecision.COUNTER,
                        dialogue = "Make it $askText and I'll trade you $offerText.",
                        moodTag = "SHREWD",
                        playerGives = counterRes,
                        playerReceives = emptyMap(),
                        playerGivesComm = counterComm,
                        playerReceivesComm = availableRequestedComm
                    )
                }
            }
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.REJECT,
                dialogue = when {
                    embargoed -> "You are too close to victory for me to help."
                    !rivalCanSupply -> "I cannot spare enough of those commodities."
                    else -> "Those commodities are too valuable for that offer."
                },
                moodTag = "GUARDED"
            )
        }

        val counterProposal = buildContextAwareCounter(
            rival = rival,
            human = human,
            persona = persona,
            activeGives = activeGives,
            activeRequests = activeRequests,
            availableRequested = availableRequested,
            embargoed = embargoed,
            difficulty = difficulty,
            preferredIncomingResources = preferredIncomingResources,
            goalMissingResources = goalMissingResources,
            goalCost = goalCost,
            prodProfile = prodProfile
        )

        return counterProposal ?: RivalTradeProposal(
            rivalId = rival.id,
            rivalName = rivalName,
            rivalTitle = "",
            decision = RivalTradeDecision.REJECT,
            dialogue = when {
                embargoed -> "You are too close to victory for me to help."
                !rivalCanSupply -> "I cannot spare enough of what you are asking for."
                else -> "That offer does not serve my hand right now."
            },
            moodTag = "GUARDED"
        )
    }

    /**
     * Builds a counter-offer anchored directly to the human's original offer and the rival's
     * active build goal + production scarcity.
     */
    private fun buildContextAwareCounter(
        rival: PlayerState,
        human: PlayerState,
        persona: RivalPersona,
        activeGives: Map<ResourceType, Int>,
        activeRequests: Map<ResourceType, Int>,
        availableRequested: Map<ResourceType, Int>,
        embargoed: Boolean,
        difficulty: AiDifficulty,
        preferredIncomingResources: Set<ResourceType>,
        goalMissingResources: Set<ResourceType>,
        goalCost: Map<ResourceType, Int>,
        prodProfile: PlayerProductionProfile?
    ): RivalTradeProposal? {
        val rivalName = rival.name
        val totalGiveQty = activeGives.values.sum().coerceAtLeast(1)
        val totalReqQty = activeRequests.values.sum().coerceAtLeast(1)

        val counterReceives: Map<ResourceType, Int> = run {
            val filtered = availableRequested.toMutableMap()
            if ((difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) && filtered.size > 1) {
                val nonPrized = filtered.filter { (r, qty) ->
                    val protectedByGoal = (goalCost[r] ?: 0) > 0 && ((rival.res[r] ?: 0) - qty) < (goalCost[r] ?: 0)
                    val protectedByPersona = r in persona.preferredResources && (rival.res[r] ?: 0) - qty <= 0
                    !protectedByGoal && !protectedByPersona
                }
                if (nonPrized.isNotEmpty()) {
                    filtered.clear()
                    filtered.putAll(nonPrized)
                }
            }
            filtered
        }
        if (counterReceives.isEmpty()) return null

        val counterReceiveQty = counterReceives.values.sum()
        val isPartialFulfillment = counterReceives != activeRequests

        fun rivalDesireScore(r: ResourceType): Int {
            val held = rival.res[r] ?: 0
            var score = 0
            if (r in goalMissingResources) score += 8
            if (r in preferredIncomingResources) score += 6
            if (prodProfile != null) {
                val pips = prodProfile.resourcePips[r] ?: 0
                if (pips == 0) score += 4
                else if (pips <= 2) score += 2
                else if (pips >= 8) score -= 2
            }
            if (held == 0) score += 4
            else if (held == 1) score += 1
            else if (held >= 3) score -= 3
            if (r in persona.preferredResources) score += 2
            return score
        }

        val humanEligibleTypes = ResourceType.entries
            .filter { it !in counterReceives && (human.res[it] ?: 0) > 0 }
            .sortedByDescending { rivalDesireScore(it) }
        if (humanEligibleTypes.isEmpty()) return null

        val humanOfferedClean = activeGives.filterKeys { it !in counterReceives && (human.res[it] ?: 0) > 0 }
        val rivalLikesOriginalOffer = humanOfferedClean.keys.any { rivalDesireScore(it) >= 4 }
        val takesPrizedFromRival = counterReceives.entries.any { (r, qty) ->
            (r in persona.preferredResources && ((rival.res[r] ?: 0) - qty) <= 0) ||
                ((goalCost[r] ?: 0) > 0 && ((rival.res[r] ?: 0) - qty) < (goalCost[r] ?: 0))
        }
        val needsPremium = embargoed || takesPrizedFromRival ||
            difficulty == AiDifficulty.MASTER ||
            (difficulty == AiDifficulty.HARD && counterReceives.any { (r, qty) -> (rival.res[r] ?: 0) <= qty })

        val bestDesiredFromHuman = humanEligibleTypes.first()
        val origGiveText = CatanRulesEngine.formatResourceBundle(activeGives)

        var counterGives: Map<ResourceType, Int>? = null
        var strategyTag = "SWEETEN"

        // Case 1: Partial fulfillment
        if (isPartialFulfillment) {
            val scaledTarget = ((totalGiveQty * counterReceiveQty) / totalReqQty).coerceAtLeast(1)
            val desiredTotal = if (needsPremium) scaledTarget + 1 else scaledTarget
            val built = mutableMapOf<ResourceType, Int>()

            if (rivalLikesOriginalOffer && humanOfferedClean.isNotEmpty()) {
                var remaining = scaledTarget
                for ((r, origQty) in humanOfferedClean.entries.sortedByDescending { rivalDesireScore(it.key) }) {
                    if (remaining <= 0) break
                    val take = minOf(origQty, human.res[r] ?: 0, remaining)
                    if (take > 0) {
                        built[r] = take
                        remaining -= take
                    }
                }
            }
            var remaining = desiredTotal - built.values.sum()
            for (r in humanEligibleTypes) {
                if (remaining <= 0) break
                val already = built[r] ?: 0
                val avail = (human.res[r] ?: 0) - already
                if (avail > 0) {
                    val add = minOf(avail, remaining)
                    built[r] = already + add
                    remaining -= add
                }
            }
            if (built.isNotEmpty()) {
                counterGives = built.filterValues { it > 0 }
                strategyTag = "PARTIAL"
            }
        }

        // Case 2: Swap unwanted payment for a resource the rival actually needs
        if (counterGives == null && !rivalLikesOriginalOffer) {
            val bestNotOffered = humanEligibleTypes.firstOrNull { it !in activeGives }
            if (bestNotOffered != null && rivalDesireScore(bestNotOffered) >= 1) {
                val baseTarget = totalGiveQty.coerceAtLeast(counterReceiveQty)
                val askTotal = if (needsPremium && difficulty != AiDifficulty.EASY) {
                    baseTarget + 1
                } else {
                    baseTarget
                }
                val built = mutableMapOf<ResourceType, Int>()
                var remaining = askTotal
                val swapOrder = humanEligibleTypes.sortedWith(
                    compareByDescending<ResourceType> { rivalDesireScore(it) }
                        .thenByDescending { if (it !in activeGives) 1 else 0 }
                )
                for (r in swapOrder) {
                    if (remaining <= 0) break
                    val avail = human.res[r] ?: 0
                    if (avail > 0) {
                        val take = minOf(avail, remaining)
                        built[r] = take
                        remaining -= take
                    }
                }
                if (built.isNotEmpty() && built != activeGives) {
                    counterGives = built.filterValues { it > 0 }
                    strategyTag = "SWAP"
                }
            }
        }

        // Case 3: Sweeten original offer with +1 card the rival needs
        if (counterGives == null) {
            val built = mutableMapOf<ResourceType, Int>()
            humanOfferedClean.forEach { (r, qty) ->
                val cap = minOf(qty, human.res[r] ?: 0)
                if (cap > 0) built[r] = cap
            }
            val extraRes = humanEligibleTypes.firstOrNull { r ->
                (human.res[r] ?: 0) > (built[r] ?: 0)
            }
            if (extraRes != null) {
                built[extraRes] = (built[extraRes] ?: 0) + 1
                counterGives = built.filterValues { it > 0 }
                strategyTag = "SWEETEN"
            } else if (bestDesiredFromHuman !in activeGives && (human.res[bestDesiredFromHuman] ?: 0) > 0) {
                val swapQty = minOf(human.res[bestDesiredFromHuman] ?: 0, totalGiveQty.coerceAtLeast(1))
                if (swapQty > 0) {
                    counterGives = mapOf(bestDesiredFromHuman to swapQty)
                    strategyTag = "SWAP"
                }
            }
        }

        val finalGives = counterGives?.filterValues { it > 0 } ?: return null

        if (finalGives.isEmpty() || counterReceives.isEmpty()) return null
        if (finalGives.keys.intersect(counterReceives.keys).isNotEmpty()) return null
        if (!CatanRulesEngine.canAfford(human, finalGives)) return null
        if (!CatanRulesEngine.canAfford(rival, counterReceives)) return null
        if (finalGives == activeGives && counterReceives == activeRequests) return null

        val askText = CatanRulesEngine.formatResourceBundle(finalGives)
        val offerText = CatanRulesEngine.formatResourceBundle(counterReceives)
        val finalGiveQty = finalGives.values.sum()
        val mood = if (finalGiveQty > counterReceiveQty) "SHREWD" else "CALCULATING"

        val dialogue = when (strategyTag) {
            "PARTIAL" -> "I only have $offerText to spare. Trade $askText for it?"
            "SWAP" -> "I don't need $origGiveText, but I'll trade $offerText for $askText."
            else -> "Make it $askText and I'll trade you $offerText."
        }

        return RivalTradeProposal(
            rivalId = rival.id,
            rivalName = rivalName,
            rivalTitle = "",
            decision = RivalTradeDecision.COUNTER,
            dialogue = dialogue,
            moodTag = mood,
            playerGives = finalGives,
            playerReceives = counterReceives
        )
    }

    /**
     * Generates a local deterministic open-table trade broadcast during an AI player's turn.
     */
    fun generateAiTurnTableTradeBroadcast(
        broadcastId: Long,
        proposerId: Int,
        proposerOffers: Map<ResourceType, Int>,
        proposerRequests: Map<ResourceType, Int>,
        aiAcceptorId: Int?,
        players: List<PlayerState>,
        priority: com.example.model.AiTableOfferPriority = com.example.model.AiTableOfferPriority.ROUTINE_BUILD,
        goalLabel: String = ""
    ): AiTableTradeBroadcast {
        val proposerName = players.firstOrNull { it.id == proposerId }?.name ?: getPersona(proposerId).name
        val otherAis = players.filter { !it.isHuman && it.id != proposerId }
        val offerSummary = CatanRulesEngine.formatResourceBundle(proposerOffers)
        val requestSummary = CatanRulesEngine.formatResourceBundle(proposerRequests)

        val reactions = otherAis.map { other ->
            val isAcceptor = other.id == aiAcceptorId
            RivalTradeProposal(
                rivalId = other.id,
                rivalName = other.name,
                rivalTitle = "",
                decision = if (isAcceptor) RivalTradeDecision.ACCEPT else RivalTradeDecision.REJECT,
                dialogue = if (isAcceptor) {
                    "I will trade $requestSummary for $offerSummary if you pass."
                } else {
                    "Passing on this offer."
                },
                moodTag = if (isAcceptor) "PLEASED" else "GUARDED",
                playerGives = proposerRequests,
                playerReceives = proposerOffers
            )
        }

        val tag = if (priority == com.example.model.AiTableOfferPriority.CRITICAL_BUILD) {
            "KEY BUILD"
        } else {
            "OPEN OFFER"
        }

        return AiTableTradeBroadcast(
            id = broadcastId,
            proposerId = proposerId,
            proposerName = proposerName,
            proposerTitle = "",
            proposerOffers = proposerOffers,
            proposerRequests = proposerRequests,
            proclamation = "Offering $offerSummary to the table for $requestSummary.",
            moodTag = tag,
            tableReactions = reactions,
            aiAcceptorId = aiAcceptorId,
            aiAcceptorName = aiAcceptorId?.let { id -> players.firstOrNull { it.id == id }?.name },
            priority = priority,
            goalLabel = goalLabel
        )
    }
}
