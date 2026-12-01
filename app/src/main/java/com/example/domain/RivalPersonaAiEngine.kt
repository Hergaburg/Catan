package com.example.domain

import com.example.model.AiDifficulty
import com.example.model.AiTableTradeBroadcast
import com.example.model.Building
import com.example.model.PlayerState
import com.example.model.RIVAL_PERSONAS
import com.example.model.ResourceType
import com.example.model.RivalPersona
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.TableTradeRoundResult

/**
 * Pure local deterministic AI open-table trade evaluator.
 * Zero network calls, zero external AI APIs, zero token usage.
 */
object RivalPersonaAiEngine {

    fun getPersona(rivalId: Int): RivalPersona {
        return RIVAL_PERSONAS[rivalId] ?: RIVAL_PERSONAS.getValue(1)
    }

    /**
     * Evaluates a human player's open-table trade offer across ALL seated AI opponents locally.
     * Each rival returns ACCEPT, COUNTER, or REJECT based on their actual hand, preferred
     * resources, Victory Point standings, and the match's locked [difficulty] tier.
     */
    fun negotiateTableTradeWithAllAi(
        playerGives: Map<ResourceType, Int>,
        playerRequests: Map<ResourceType, Int>,
        vpTarget: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        difficulty: AiDifficulty = AiDifficulty.MEDIUM
    ): TableTradeRoundResult {
        val human = players.firstOrNull { it.id == 0 }
            ?: return TableTradeRoundResult()
        val aiRivals = players.filter { !it.isHuman }
        val activeGives = playerGives.filterValues { it > 0 }
        val activeRequests = playerRequests.filterValues { it > 0 }

        val proposals = aiRivals.map { rival ->
            evaluateSingleRivalOffer(
                rival = rival,
                human = human,
                activeGives = activeGives,
                activeRequests = activeRequests,
                vpTarget = vpTarget,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                difficulty = difficulty,
                preferredIncomingResources = emptySet()
            )
        }

        return TableTradeRoundResult(
            proposedGives = activeGives,
            proposedReceives = activeRequests,
            responses = proposals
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
        broadcastContext: AiTableTradeBroadcast? = null
    ): RivalTradeProposal {
        val human = players.firstOrNull { it.id == 0 }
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
        val contextWanted = broadcastContext?.proposerRequests?.filterValues { it > 0 }?.keys ?: emptySet()

        return evaluateSingleRivalOffer(
            rival = rival,
            human = human,
            activeGives = activeGives,
            activeRequests = activeRequests,
            vpTarget = vpTarget,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner,
            difficulty = difficulty,
            preferredIncomingResources = contextWanted
        )
    }

    private fun evaluateSingleRivalOffer(
        rival: PlayerState,
        human: PlayerState,
        activeGives: Map<ResourceType, Int>,
        activeRequests: Map<ResourceType, Int>,
        vpTarget: Int,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        difficulty: AiDifficulty,
        preferredIncomingResources: Set<ResourceType>
    ): RivalTradeProposal {
        val persona = getPersona(rival.id)
        val rivalName = rival.name

        val humanVp = CatanRulesEngine.calcVP(
            pid = 0,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner
        )
        val rivalVp = CatanRulesEngine.calcVP(
            pid = rival.id,
            includeSecret = false,
            players = players,
            buildings = buildings,
            longestRoadOwner = longestRoadOwner,
            largestArmyOwner = largestArmyOwner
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

        val totalGiveQty = activeGives.values.sum()
        val totalReqQty = activeRequests.values.sum()

        val rivalCanSupply = activeRequests.isNotEmpty() &&
            activeRequests.all { (r, qty) -> (rival.res[r] ?: 0) >= qty }
        val humanCanSupply = activeGives.isNotEmpty() &&
            activeGives.all { (r, qty) -> (human.res[r] ?: 0) >= qty }

        val givesScarceToRival = activeGives.keys.any { (rival.res[it] ?: 0) == 0 }
        val givesPreferredToRival = activeGives.keys.any {
            (it in persona.preferredResources && (rival.res[it] ?: 0) <= 1) ||
                it in preferredIncomingResources
        }
        val givesRequestedBroadcastCard = preferredIncomingResources.isNotEmpty() &&
            activeGives.keys.any { it in preferredIncomingResources }
        val takesPrizedFromRival = activeRequests.entries.any { (r, qty) ->
            r in persona.preferredResources && ((rival.res[r] ?: 0) - qty) <= 0
        }
        val rivalHasSurplus = activeRequests.entries.all { (r, qty) ->
            (rival.res[r] ?: 0) > qty
        }

        val baseSupplyValid = rivalCanSupply && humanCanSupply && !embargoed
        val shouldAccept = baseSupplyValid && when (difficulty) {
            AiDifficulty.EASY -> {
                totalGiveQty >= totalReqQty && (!takesPrizedFromRival || totalGiveQty > totalReqQty || givesRequestedBroadcastCard)
            }
            AiDifficulty.MEDIUM -> {
                (totalGiveQty > totalReqQty) ||
                    (totalGiveQty == totalReqQty && givesRequestedBroadcastCard && (!takesPrizedFromRival || rivalHasSurplus)) ||
                    (totalGiveQty == totalReqQty && (givesScarceToRival || givesPreferredToRival) && !takesPrizedFromRival) ||
                    (totalGiveQty == totalReqQty && rivalHasSurplus && givesScarceToRival)
            }
            AiDifficulty.HARD -> {
                (totalGiveQty > totalReqQty && !takesPrizedFromRival) ||
                    (totalGiveQty == totalReqQty && rivalHasSurplus && (givesScarceToRival || givesRequestedBroadcastCard) && !takesPrizedFromRival)
            }
            AiDifficulty.MASTER -> {
                (totalGiveQty > totalReqQty && (givesScarceToRival || givesPreferredToRival) && !takesPrizedFromRival) ||
                    (totalGiveQty == totalReqQty && rivalHasSurplus && givesScarceToRival && givesPreferredToRival && !takesPrizedFromRival)
            }
        }

        if (shouldAccept) {
            val giveText = CatanRulesEngine.formatResourceBundle(activeGives)
            val reqText = CatanRulesEngine.formatResourceBundle(activeRequests)
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.ACCEPT,
                dialogue = "Agreed. I will trade $reqText for your $giveText.",
                moodTag = "PLEASED",
                playerGives = activeGives,
                playerReceives = activeRequests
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

        if (availableRequested.isEmpty()) {
            val reqText = CatanRulesEngine.formatResourceBundle(activeRequests)
            return RivalTradeProposal(
                rivalId = rival.id,
                rivalName = rivalName,
                rivalTitle = "",
                decision = RivalTradeDecision.REJECT,
                dialogue = "I do not hold any $reqText to trade.",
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
            preferredIncomingResources = preferredIncomingResources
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
     * Builds a counter-offer anchored directly to the human's original offer:
     * 1. `counterReceives` is always a non-empty subset of what the human actually requested and the rival holds.
     * 2. `counterGives` either:
     *    - Scales down proportionally when the rival can only partially fulfill the human's request,
     *    - Swaps an unwanted offered resource for one the rival actually needs from the human's hand, or
     *    - Keeps the human's original offered cards and asks for +1 sweetening card from the human's hand.
     * 3. Guarantees affordability for both sides, disjoint give/receive types, and strictly different terms.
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
        preferredIncomingResources: Set<ResourceType>
    ): RivalTradeProposal? {
        val rivalName = rival.name
        val totalGiveQty = activeGives.values.sum().coerceAtLeast(1)
        val totalReqQty = activeRequests.values.sum().coerceAtLeast(1)

        // Anchor counterReceives to what the human actually asked for and the rival holds
        val counterReceives: Map<ResourceType, Int> = run {
            val filtered = availableRequested.toMutableMap()
            // On Hard/Master, if the rival holds multiple requested types and one would strip their last prized card, trim that one if another remains
            if ((difficulty == AiDifficulty.HARD || difficulty == AiDifficulty.MASTER) && filtered.size > 1) {
                val nonPrized = filtered.filter { (r, qty) ->
                    !(r in persona.preferredResources && (rival.res[r] ?: 0) - qty <= 0)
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
            if (r in preferredIncomingResources) score += 6
            if (held == 0) score += 4
            else if (held == 1) score += 1
            else if (held >= 3) score -= 3
            if (r in persona.preferredResources) score += 3
            return score
        }

        // All resources human holds that do not overlap with what rival is giving
        val humanEligibleTypes = ResourceType.entries
            .filter { it !in counterReceives && (human.res[it] ?: 0) > 0 }
            .sortedByDescending { rivalDesireScore(it) }
        if (humanEligibleTypes.isEmpty()) return null

        val humanOfferedClean = activeGives.filterKeys { it !in counterReceives && (human.res[it] ?: 0) > 0 }
        val rivalLikesOriginalOffer = humanOfferedClean.keys.any { rivalDesireScore(it) >= 3 }
        val takesPrizedFromRival = counterReceives.entries.any { (r, qty) ->
            r in persona.preferredResources && ((rival.res[r] ?: 0) - qty) <= 0
        }
        val needsPremium = embargoed || takesPrizedFromRival ||
            difficulty == AiDifficulty.MASTER ||
            (difficulty == AiDifficulty.HARD && counterReceives.any { (r, qty) -> (rival.res[r] ?: 0) <= qty })

        val bestDesiredFromHuman = humanEligibleTypes.first()
        val origGiveText = CatanRulesEngine.formatResourceBundle(activeGives)

        var counterGives: Map<ResourceType, Int>? = null
        var strategyTag = "SWEETEN"

        // Case 1: Partial fulfillment (rival holds fewer cards than human asked for, e.g. human asked 2:2, rival has 1)
        if (isPartialFulfillment) {
            val scaledTarget = ((totalGiveQty * counterReceiveQty) / totalReqQty).coerceAtLeast(1)
            val desiredTotal = if (needsPremium) scaledTarget + 1 else scaledTarget
            val built = mutableMapOf<ResourceType, Int>()

            // Start with human's offered resources up to scaledTarget if the rival wants them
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
            // Fill any remaining up to desiredTotal with what the rival actually wants from the human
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

        // Case 2: Swap unwanted payment (rival doesn't want what human offered, e.g. already has plenty)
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
                // Prioritize resources not in original offer first so the swap is clear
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

        // Case 3: Sweeten original offer (keep what human offered and ask for +1 card the rival needs)
        if (counterGives == null) {
            val built = mutableMapOf<ResourceType, Int>()
            humanOfferedClean.forEach { (r, qty) ->
                val cap = minOf(qty, human.res[r] ?: 0)
                if (cap > 0) built[r] = cap
            }
            // Add +1 of the highest-utility card the human still has spare
            val extraRes = humanEligibleTypes.firstOrNull { r ->
                (human.res[r] ?: 0) > (built[r] ?: 0)
            }
            if (extraRes != null) {
                built[extraRes] = (built[extraRes] ?: 0) + 1
                counterGives = built.filterValues { it > 0 }
                strategyTag = "SWEETEN"
            } else if (bestDesiredFromHuman !in activeGives && (human.res[bestDesiredFromHuman] ?: 0) > 0) {
                // Human can't add +1 on top of original offer; swap to the single best resource they hold
                val swapQty = minOf(human.res[bestDesiredFromHuman] ?: 0, totalGiveQty.coerceAtLeast(1))
                if (swapQty > 0) {
                    counterGives = mapOf(bestDesiredFromHuman to swapQty)
                    strategyTag = "SWAP"
                }
            }
        }

        val finalGives = counterGives?.filterValues { it > 0 } ?: return null

        // Enforce strict invariants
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
