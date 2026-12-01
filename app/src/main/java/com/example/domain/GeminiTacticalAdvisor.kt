package com.example.domain

import android.util.Log
import com.example.model.AiDifficulty
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.EdgeTerrain
import com.example.model.GameBoard
import com.example.model.MetropolisClaim
import com.example.model.MerchantPiece
import com.example.model.PIPS
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import com.example.model.ShipPiece
import com.example.model.TerrainType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiTacticalAdvisor"
private const val MODEL_NAME = "gemini-3.5-flash-lite"
private const val CALL_TIMEOUT_MS = 10_000L

sealed interface GeminiCallResult<out T> {
    data class Success<T>(val value: T) : GeminiCallResult<T>
    data class Error(val message: String) : GeminiCallResult<Nothing>
}

data class GeminiSetupDecision(
    val vertexId: Int,
    val preferShip: Boolean
)

data class GeminiRobberDecision(
    val movePirate: Boolean,
    val hexId: Int,
    val victimId: Int?
)

data class GeminiTradeRivalDecision(
    val rivalId: Int,
    val decision: RivalTradeDecision,
    val counterPlayerGives: Map<ResourceType, Int> = emptyMap(),
    val counterPlayerReceives: Map<ResourceType, Int> = emptyMap()
)

data class GeminiTurnActionOption(
    val code: String,
    val summary: String
)

data class GeminiTurnActionDecision(
    val actionCode: String,
    val resource1: ResourceType? = null,
    val resource2: ResourceType? = null
)

/**
 * Token-efficient hybrid tactical advisor powered by Firebase AI Logic (gemini-3.5-flash-lite).
 *
 * Design principles:
 * - Zero personality, banter, or chat history.
 * - Pre-filters legal candidates locally so Gemini selects strictly from valid IDs.
 * - Uses strict Schema.obj JSON output (~15–45 output tokens per decision).
 * - Initializes Firebase.ai lazily so unit tests and startup never trigger eager SDK init.
 */
object GeminiTacticalAdvisor {

    private val setupSchema = Schema.obj(
        properties = mapOf(
            "vertexId" to Schema.integer(description = "Chosen legal vertex ID from candidates"),
            "preferShip" to Schema.boolean(description = "True to launch coastal Ship instead of Road when available")
        )
    )

    private val robberSchema = Schema.obj(
        properties = mapOf(
            "movePirate" to Schema.boolean(description = "True to move Pirate onto a sea candidate, false for Robber"),
            "hexId" to Schema.integer(description = "Chosen legal hex ID from candidates"),
            "victimId" to Schema.integer(description = "Chosen steal target player ID on hexId, or -1 if none")
        )
    )

    private val tradeBatchSchema = Schema.obj(
        properties = mapOf(
            "decisions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "rivalId" to Schema.integer(description = "AI player ID"),
                        "decision" to Schema.enumeration(
                            values = listOf("ACCEPT", "COUNTER", "REJECT"),
                            description = "Trade response"
                        ),
                        "askFromHuman" to Schema.enumeration(
                            values = listOf("NONE", "BRICK", "LUMBER", "WOOL", "GRAIN", "ORE"),
                            description = "Single resource AI asks human to give if COUNTER, else NONE"
                        ),
                        "giveToHuman" to Schema.enumeration(
                            values = listOf("NONE", "BRICK", "LUMBER", "WOOL", "GRAIN", "ORE"),
                            description = "Single resource AI offers human if COUNTER, else NONE"
                        )
                    ),
                    optionalProperties = listOf("askFromHuman", "giveToHuman")
                ),
                description = "One tactical response per rival ID"
            )
        )
    )

    private val turnActionSchema = Schema.obj(
        properties = mapOf(
            "actionCode" to Schema.string(description = "Exact action code from the legal options list"),
            "resource1" to Schema.enumeration(
                values = listOf("NONE", "BRICK", "LUMBER", "WOOL", "GRAIN", "ORE"),
                description = "Primary resource for PLAY_YOP or PLAY_MONOPOLY, else NONE"
            ),
            "resource2" to Schema.enumeration(
                values = listOf("NONE", "BRICK", "LUMBER", "WOOL", "GRAIN", "ORE"),
                description = "Second resource for PLAY_YOP, else NONE"
            )
        ),
        optionalProperties = listOf("resource1", "resource2")
    )

    private val setupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 64
                responseMimeType = "application/json"
                responseSchema = setupSchema
            }
        )
    }

    private val robberModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 64
                responseMimeType = "application/json"
                responseSchema = robberSchema
            }
        )
    }

    private val tradeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 300
                responseMimeType = "application/json"
                responseSchema = tradeBatchSchema
            }
        )
    }

    private val turnActionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 64
                responseMimeType = "application/json"
                responseSchema = turnActionSchema
            }
        )
    }

    private fun difficultyDirective(difficulty: AiDifficulty): String = when (difficulty) {
        AiDifficulty.EASY -> "Play casually; solid basic choice."
        AiDifficulty.MEDIUM -> "Play balanced Catan tactics."
        AiDifficulty.HARD -> "Play strong optimal Catan strategy."
        AiDifficulty.MASTER -> "Play ruthless tournament Catan: maximize VP tempo, block leaders, deny wins."
    }

    private fun shortRes(r: ResourceType): String = when (r) {
        ResourceType.BRICK -> "B"
        ResourceType.LUMBER -> "L"
        ResourceType.WOOL -> "W"
        ResourceType.GRAIN -> "G"
        ResourceType.ORE -> "O"
    }

    private fun formatHandCompact(res: Map<ResourceType, Int>): String =
        ResourceType.entries.joinToString(",") { "${shortRes(it)}:${res[it] ?: 0}" }

    private fun formatBundleCompact(map: Map<ResourceType, Int>): String =
        map.filterValues { it > 0 }.entries.joinToString("+") { "${it.value}${shortRes(it.key)}" }

    private fun parseResourceOrNull(raw: String?): ResourceType? {
        if (raw.isNullOrBlank() || raw.equals("NONE", ignoreCase = true)) return null
        return ResourceType.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }

    // =========================================================================
    // 1. INITIAL SETUP SETTLEMENT (+ COASTAL SHIP CHOICE)
    // =========================================================================

    suspend fun chooseSetupMove(
        aiId: Int,
        validVertices: List<Int>,
        isRound2: Boolean,
        isSeafarers: Boolean,
        isCK: Boolean,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        roads: Map<Int, Int>,
        ships: Map<Int, ShipPiece>
    ): GeminiCallResult<GeminiSetupDecision> {
        if (validVertices.isEmpty()) return GeminiCallResult.Error("No valid setup vertices.")

        // Shortlist top 6 candidates using local heuristic score so prompts stay tiny and focused
        val ranked = validVertices.sortedByDescending { vid ->
            val v = board.vertices[vid]
            var sc = 0f
            val seen = mutableSetOf<ResourceType>()
            v.hexes.forEach { hid ->
                val h = board.hexes[hid]
                val p = PIPS[h.number ?: 0] ?: 0
                sc += p * 2.2f
                h.terrain.resource?.let { seen.add(it) }
                if (h.terrain == TerrainType.GOLD) sc += 5f
            }
            sc += seen.size * 3.5f
            if (v.port != null) sc += 2.5f
            sc
        }.take(6)

        val candidateSet = ranked.toSet()
        val prompt = buildSetupPrompt(
            aiId = aiId,
            candidates = ranked,
            isRound2 = isRound2,
            isSeafarers = isSeafarers,
            isCK = isCK,
            difficulty = difficulty,
            board = board,
            buildings = buildings,
            ships = ships
        )

        return executeStructuredCall(setupModel, prompt) { jsonStr ->
            parseSetupDecisionJson(jsonStr, candidateSet)
        }
    }

    internal fun buildSetupPrompt(
        aiId: Int,
        candidates: List<Int>,
        isRound2: Boolean,
        isSeafarers: Boolean,
        isCK: Boolean,
        difficulty: AiDifficulty,
        board: GameBoard,
        buildings: Map<Int, Building>,
        ships: Map<Int, ShipPiece>
    ): String {
        val sb = StringBuilder(380)
        sb.append("Catan setup R").append(if (isRound2) 2 else 1)
        if (isSeafarers) sb.append(" Seafarers")
        if (isCK) sb.append(" C&K(R2=City)")
        sb.append(". ").append(difficultyDirective(difficulty)).append('\n')

        val ownedHexDesc = buildings.entries
            .filter { it.value.owner == aiId }
            .joinToString("; ") { (vid, _) ->
                val v = board.vertices[vid]
                val res = v.hexes.mapNotNull { hid ->
                    val h = board.hexes[hid]
                    val r = h.terrain.resource?.let(::shortRes) ?: if (h.terrain == TerrainType.GOLD) "AU" else null
                    r?.let { "$it${h.number ?: ""}" }
                }.joinToString("/")
                "v$vid($res${v.port?.let { ",P:${it.name}" } ?: ""})"
            }
        if (ownedHexDesc.isNotEmpty()) {
            sb.append("Own: ").append(ownedHexDesc).append('\n')
        }
        if (isSeafarers) {
            val hasShip = ships.values.any { it.owner == aiId }
            sb.append("HasShip:").append(hasShip).append('\n')
        }
        sb.append("Candidates:\n")
        candidates.forEach { vid ->
            val v = board.vertices[vid]
            var totalPips = 0
            val tiles = v.hexes.mapNotNull { hid ->
                val h = board.hexes[hid]
                val p = PIPS[h.number ?: 0] ?: 0
                totalPips += p
                val tag = when {
                    h.terrain == TerrainType.GOLD -> "AU"
                    h.terrain.resource != null -> shortRes(h.terrain.resource)
                    else -> null
                }
                tag?.let { "$it${h.number ?: ""}(p$p)" }
            }.joinToString(",")
            val hasSea = isSeafarers && v.edges.any { board.edges[it].edgeTerrain != EdgeTerrain.LAND }
            val nearFog = isSeafarers && v.neighbors.any { n -> board.vertices[n].hexes.any { board.hexes[it].isFog } }
            sb.append("id=").append(vid)
                .append(" pips=").append(totalPips)
                .append(" [").append(tiles).append(']')
            v.port?.let { sb.append(" port=").append(it.name) }
            if (hasSea) sb.append(" coastal")
            if (nearFog) sb.append(" nearFog")
            sb.append('\n')
        }
        sb.append("Pick best vertexId (and preferShip=true only if coastal Seafarers opening toward fog/gold/islands beats inland road).")
        return sb.toString()
    }

    internal fun parseSetupDecisionJson(jsonStr: String, validCandidates: Set<Int>): GeminiSetupDecision? {
        val obj = JSONObject(jsonStr)
        if (!obj.has("vertexId")) return null
        val vid = obj.getInt("vertexId")
        if (vid !in validCandidates) return null
        val preferShip = obj.optBoolean("preferShip", false)
        return GeminiSetupDecision(vertexId = vid, preferShip = preferShip)
    }

    // =========================================================================
    // 2. ROBBER / PIRATE TARGETING & STEAL VICTIM
    // =========================================================================

    suspend fun chooseRobberOrPirateMove(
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
        metropolises: Map<com.example.model.CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?
    ): GeminiCallResult<GeminiRobberDecision> {
        val vps = players.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                pid = p.id,
                includeSecret = false,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant
            )
        }

        // Pre-rank top 4 land hexes for Robber + top 2 sea hexes for Pirate (if Seafarers)
        data class CandidateHex(
            val hexId: Int,
            val isPirate: Boolean,
            val score: Float,
            val summary: String,
            val validVictims: List<Int>
        )

        val landCandidates = board.hexes
            .filter { it.isVisibleLand && it.id != robberHex }
            .map { h ->
                val pips = PIPS[h.number ?: 0] ?: 0
                var oppScore = 0f
                var selfHit = false
                val hits = mutableListOf<String>()
                h.vertices.forEach { vid ->
                    val b = buildings[vid] ?: return@forEach
                    val mult = if (b.type == BuildingType.CITY) 2 else 1
                    if (b.owner == aiId) {
                        selfHit = true
                        oppScore -= (pips * mult * 3f + 8f)
                    } else {
                        val ovp = vps[b.owner] ?: 2
                        val oCards = players[b.owner].totalCards
                        oppScore += pips * mult * (1f + ovp * 0.25f) + if (oCards > 0) 4f else 0f
                        hits.add("P${b.owner}(${if (mult == 2) "C" else "S"})")
                    }
                }
                val victims = CatanRulesEngine.getStealTargets(h.id, aiId, board, buildings, players)
                val resTag = h.terrain.resource?.let(::shortRes) ?: if (h.terrain == TerrainType.GOLD) "AU" else "D"
                CandidateHex(
                    hexId = h.id,
                    isPirate = false,
                    score = oppScore,
                    summary = "ROB hex=${h.id} $resTag${h.number ?: 0}(p$pips) hits=[${hits.joinToString(",")}]${if (selfHit) " SELF_HIT" else ""} steal=${victims}",
                    validVictims = victims
                )
            }
            .sortedByDescending { it.score }
            .take(4)

        val seaCandidates = if (board.expansionMode.hasSeafarers) {
            board.hexes
                .filter { it.isVisibleWater && it.id != pirateHex }
                .mapNotNull { h ->
                    val victims = ExpansionRulesEngine.getPirateStealTargets(h.id, aiId, board, ships, players)
                    val adjOppShips = h.edges.count { eid -> ships[eid]?.let { it.owner != aiId } == true }
                    val adjSelfShips = h.edges.count { eid -> ships[eid]?.owner == aiId }
                    if (adjOppShips == 0) return@mapNotNull null
                    val sc = adjOppShips * 10f - adjSelfShips * 14f + victims.maxOfOrNull { (vps[it] ?: 2) * 2f }.orZero()
                    CandidateHex(
                        hexId = h.id,
                        isPirate = true,
                        score = sc,
                        summary = "PIR hex=${h.id} oppShips=$adjOppShips${if (adjSelfShips > 0) " SELF_SHIP" else ""} steal=$victims",
                        validVictims = victims
                    )
                }
                .sortedByDescending { it.score }
                .take(2)
        } else {
            emptyList()
        }

        val combined = landCandidates + seaCandidates
        if (combined.size < 2) return GeminiCallResult.Error("Insufficient robber candidates.")

        val sb = StringBuilder(420)
        sb.append("Catan Robber/Pirate move (goal=").append(vpTarget).append("VP). ")
            .append(difficultyDirective(difficulty)).append('\n')
        sb.append("Players: ")
            .append(players.joinToString(" ") { p ->
                "P${p.id}${if (p.id == aiId) "(ME)" else ""}:${vps[p.id]}VP,${p.totalCards}c"
            })
            .append('\n')
        sb.append("Options:\n")
        combined.forEach { c -> sb.append(c.summary).append('\n') }
        sb.append("Pick best hexId, movePirate, and victimId (from that hex's steal list or -1) to slow the biggest threat.")

        val validMap = combined.associateBy { it.hexId to it.isPirate }
        return executeStructuredCall(robberModel, sb.toString()) { jsonStr ->
            parseRobberDecisionJson(jsonStr) { hexId, movePirate, victimId ->
                val match = validMap[hexId to movePirate]
                    ?: combined.firstOrNull { it.hexId == hexId }
                    ?: return@parseRobberDecisionJson null
                val cleanVictim = victimId?.takeIf { it in match.validVictims }
                    ?: match.validVictims.firstOrNull()
                GeminiRobberDecision(
                    movePirate = match.isPirate,
                    hexId = match.hexId,
                    victimId = cleanVictim
                )
            }
        }
    }

    internal fun parseRobberDecisionJson(
        jsonStr: String,
        validator: (hexId: Int, movePirate: Boolean, victimId: Int?) -> GeminiRobberDecision?
    ): GeminiRobberDecision? {
        val obj = JSONObject(jsonStr)
        if (!obj.has("hexId")) return null
        val hexId = obj.getInt("hexId")
        val movePirate = obj.optBoolean("movePirate", false)
        val rawVictim = obj.optInt("victimId", -1)
        val victim = if (rawVictim >= 0) rawVictim else null
        return validator(hexId, movePirate, victim)
    }

    // =========================================================================
    // 3. BATCHED TABLE TRADE EVALUATION (ALL AI RIVALS IN 1 CALL)
    // =========================================================================

    suspend fun evaluateTableTradeBatch(
        humanId: Int,
        playerGives: Map<ResourceType, Int>,
        playerRequests: Map<ResourceType, Int>,
        vpTarget: Int,
        difficulty: AiDifficulty,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<com.example.model.CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?
    ): GeminiCallResult<Map<Int, GeminiTradeRivalDecision>> {
        val human = players.getOrNull(humanId) ?: return GeminiCallResult.Error("Missing proposer.")
        val activeGives = playerGives.filterValues { it > 0 }
        val activeReqs = playerRequests.filterValues { it > 0 }
        if (activeGives.isEmpty() || activeReqs.isEmpty()) {
            return GeminiCallResult.Error("Empty trade offer.")
        }

        val aiRivals = players.filter { !it.isHuman && it.id != humanId }
        if (aiRivals.isEmpty()) return GeminiCallResult.Error("No AI rivals.")

        val vps = players.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                pid = p.id,
                includeSecret = false,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant
            )
        }

        val sb = StringBuilder(460)
        sb.append("Catan table trade (goal=").append(vpTarget).append("VP). ")
            .append(difficultyDirective(difficulty)).append('\n')
        sb.append("Human P").append(humanId).append(" (").append(vps[humanId]).append("VP, ")
            .append(human.totalCards).append(" cards) offers: gives ")
            .append(formatBundleCompact(activeGives)).append(" for ")
            .append(formatBundleCompact(activeReqs)).append(".\n")
        sb.append("Rivals:\n")
        aiRivals.forEach { ai ->
            val canGiveReq = CatanRulesEngine.canAfford(ai, activeReqs)
            sb.append("id=").append(ai.id)
                .append(" vp=").append(vps[ai.id])
                .append(" hand=").append(formatHandCompact(ai.res))
                .append(" canAccept=").append(canGiveReq)
                .append('\n')
        }
        sb.append("Decide ACCEPT (only if canAccept=true and helps AI without handing leader the win), COUNTER (1:1 swap offering a resource AI holds for any resource AI wants), or REJECT for each rival.")

        return executeStructuredCall(tradeModel, sb.toString()) { jsonStr ->
            parseTradeBatchJson(
                jsonStr = jsonStr,
                human = human,
                aiRivals = aiRivals,
                playerGives = activeGives,
                playerRequests = activeReqs
            )
        }
    }

    internal fun parseTradeBatchJson(
        jsonStr: String,
        human: PlayerState,
        aiRivals: List<PlayerState>,
        playerGives: Map<ResourceType, Int>,
        playerRequests: Map<ResourceType, Int>
    ): Map<Int, GeminiTradeRivalDecision>? {
        val obj = JSONObject(jsonStr)
        val arr = obj.optJSONArray("decisions") ?: return null
        val rivalById = aiRivals.associateBy { it.id }
        val result = mutableMapOf<Int, GeminiTradeRivalDecision>()

        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val rid = item.optInt("rivalId", -1)
            val rival = rivalById[rid] ?: continue
            val rawDec = item.optString("decision", "REJECT").uppercase()
            when (rawDec) {
                "ACCEPT" -> {
                    if (CatanRulesEngine.canAfford(rival, playerRequests) &&
                        CatanRulesEngine.canAfford(human, playerGives)
                    ) {
                        result[rid] = GeminiTradeRivalDecision(
                            rivalId = rid,
                            decision = RivalTradeDecision.ACCEPT,
                            counterPlayerGives = playerGives,
                            counterPlayerReceives = playerRequests
                        )
                    } else {
                        result[rid] = GeminiTradeRivalDecision(rid, RivalTradeDecision.REJECT)
                    }
                }
                "COUNTER" -> {
                    val askFromHuman = parseResourceOrNull(item.optString("askFromHuman"))
                    val giveToHuman = parseResourceOrNull(item.optString("giveToHuman"))
                    val validCounter = askFromHuman != null &&
                        giveToHuman != null &&
                        askFromHuman != giveToHuman &&
                        (rival.res[giveToHuman] ?: 0) >= 1 &&
                        !(mapOf(askFromHuman to 1) == playerGives && mapOf(giveToHuman to 1) == playerRequests)
                    if (validCounter) {
                        result[rid] = GeminiTradeRivalDecision(
                            rivalId = rid,
                            decision = RivalTradeDecision.COUNTER,
                            counterPlayerGives = mapOf(askFromHuman!! to 1),
                            counterPlayerReceives = mapOf(giveToHuman!! to 1)
                        )
                    } else {
                        result[rid] = GeminiTradeRivalDecision(rid, RivalTradeDecision.REJECT)
                    }
                }
                else -> {
                    result[rid] = GeminiTradeRivalDecision(rid, RivalTradeDecision.REJECT)
                }
            }
        }
        return if (result.isEmpty()) null else result
    }

    // =========================================================================
    // 4. MID-GAME BUILD & DEVELOPMENT CARD PRIORITY
    // =========================================================================

    suspend fun chooseTurnAction(
        aiId: Int,
        vpTarget: Int,
        difficulty: AiDifficulty,
        options: List<GeminiTurnActionOption>,
        players: List<PlayerState>,
        buildings: Map<Int, Building>,
        longestRoadOwner: Int?,
        largestArmyOwner: Int?,
        metropolises: Map<com.example.model.CityImprovementTrack, MetropolisClaim>,
        merchant: MerchantPiece?
    ): GeminiCallResult<GeminiTurnActionDecision> {
        if (options.size < 2) return GeminiCallResult.Error("Fewer than 2 competing actions.")
        val ai = players.getOrNull(aiId) ?: return GeminiCallResult.Error("Missing AI player.")
        val vps = players.associate { p ->
            p.id to ExpansionRulesEngine.calcTotalVP(
                pid = p.id,
                includeSecret = p.id == aiId,
                players = players,
                buildings = buildings,
                longestRoadOwner = longestRoadOwner,
                largestArmyOwner = largestArmyOwner,
                metropolises = metropolises,
                merchant = merchant
            )
        }

        val sb = StringBuilder(440)
        sb.append("Catan AI turn priority (goal=").append(vpTarget).append("VP). ")
            .append(difficultyDirective(difficulty)).append('\n')
        sb.append("Me P").append(aiId).append(": ").append(vps[aiId]).append("VP, hand=")
            .append(formatHandCompact(ai.res))
            .append(" (tot=").append(ai.totalCards).append(")")
            .append(" road=").append(ai.longestRoadLen)
            .append(" knights=").append(ai.knights)
            .append(" left[C:").append(ai.citiesLeft)
            .append(",S:").append(ai.settlementsLeft)
            .append(",R:").append(ai.roadsLeft).append("]\n")
        sb.append("Standings: ")
            .append(players.joinToString(" ") { p ->
                val tags = buildString {
                    if (longestRoadOwner == p.id) append("LR")
                    if (largestArmyOwner == p.id) append("LA")
                }
                "P${p.id}:${vps[p.id]}VP,${p.totalCards}c${if (tags.isNotEmpty()) "[$tags]" else ""}"
            })
            .append('\n')
        sb.append("Legal actions:\n")
        options.forEach { opt ->
            sb.append(opt.code).append(": ").append(opt.summary).append('\n')
        }
        sb.append("Pick best actionCode (for PLAY_YOP set resource1 & resource2; for PLAY_MONOPOLY set resource1).")

        val validCodes = options.map { it.code }.toSet()
        return executeStructuredCall(turnActionModel, sb.toString()) { jsonStr ->
            parseTurnActionJson(jsonStr, validCodes)
        }
    }

    internal fun parseTurnActionJson(
        jsonStr: String,
        validCodes: Set<String>
    ): GeminiTurnActionDecision? {
        val obj = JSONObject(jsonStr)
        val code = obj.optString("actionCode", "").trim()
        if (code !in validCodes) return null
        val r1 = parseResourceOrNull(obj.optString("resource1"))
        val r2 = parseResourceOrNull(obj.optString("resource2"))
        if (code == "PLAY_YOP" && (r1 == null || r2 == null)) return null
        if (code == "PLAY_MONOPOLY" && r1 == null) return null
        return GeminiTurnActionDecision(actionCode = code, resource1 = r1, resource2 = r2)
    }

    // =========================================================================
    // SHARED STRUCTURED CALL EXECUTOR (TIMEOUT + CANCELLATION + ERROR SURFACING)
    // =========================================================================

    private suspend fun <T> executeStructuredCall(
        model: com.google.firebase.ai.GenerativeModel,
        prompt: String,
        parser: (String) -> T?
    ): GeminiCallResult<T> {
        return try {
            val response = withTimeout(CALL_TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val text = response.text
            if (text.isNullOrBlank()) {
                Log.e(TAG, "Gemini returned an empty response.")
                return GeminiCallResult.Error("Gemini returned an empty response.")
            }
            val parsed = parser(text)
            if (parsed != null) {
                GeminiCallResult.Success(parsed)
            } else {
                Log.e(TAG, "Gemini response did not match legal candidates: $text")
                GeminiCallResult.Error("Gemini returned an out-of-bounds choice; fell back to local tactics.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini tactical decision timed out after ${CALL_TIMEOUT_MS / 1000}s", e)
            GeminiCallResult.Error("Gemini timed out after ${CALL_TIMEOUT_MS / 1000}s.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini tactical decision failed", e)
            val msg = e.localizedMessage?.take(120) ?: "Gemini request failed."
            GeminiCallResult.Error(msg)
        }
    }

    private fun Float?.orZero(): Float = this ?: 0f
}
