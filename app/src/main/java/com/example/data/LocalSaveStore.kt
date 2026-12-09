package com.example.data

import com.example.domain.BoardGenerator
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.AncientGlyph
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.DiceRollRecord
import com.example.model.EventCard
import com.example.model.EventCardKind
import com.example.model.EventDieFace
import com.example.model.ExpansionMode
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HarborType
import com.example.model.KnightPiece
import com.example.model.LogEntry
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.HumanTradeDecision
import com.example.model.HumanTradeOffer
import com.example.model.PlayMode
import com.example.model.PlayerMatchStats
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.SaveSlotSummary
import com.example.model.SeafarersScenario
import com.example.model.ShipPiece
import com.example.model.TerrainType
import com.example.model.TimerKind
import com.example.model.TokenColor
import com.example.model.TradersVariantConfig
import com.example.model.TurnTimerPreset
import com.example.model.TurnTimerState
import com.example.model.UiMode
import com.example.viewmodel.AppUiState
import java.io.File

data class SavedMatchPayload(
    val summary: SaveSlotSummary,
    val playerCount: Int,
    val aiSpeed: AiSpeed,
    val aiDifficulty: AiDifficulty,
    val activeAiDifficulty: AiDifficulty,
    val vpTarget: Int,
    val soundEnabled: Boolean,
    val randomizerConfig: BoardRandomizerConfig,
    val expansionMode: ExpansionMode = ExpansionMode.BASE,
    val seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
    val board: GameBoard,
    val players: List<PlayerState>,
    val phase: GamePhase,
    val turnOrder: List<Int>,
    val setupOrder: List<Int>,
    val setupIdx: Int,
    val setupLastSettlement: Int?,
    val currentPlayer: Int,
    val turnNumber: Int,
    val hasRolled: Boolean,
    val devPlayedThisTurn: Boolean,
    val freeRoadsLeft: Int,
    val uiMode: UiMode,
    val roads: Map<Int, Int>,
    val buildings: Map<Int, Building>,
    val robberHex: Int,
    val devDeck: List<DevCardType>,
    val longestRoadOwner: Int?,
    val largestArmyOwner: Int?,
    val lastRoll: Pair<Int, Int>?,
    val log: List<LogEntry>,
    val eventTicker: String,
    val eventTickerGlyph: AncientGlyph?,
    val recentRolls: List<DiceRollRecord>,
    val rollCounts: Map<Int, Int>,
    val pendingModal: ActiveModal?,
    // Seafarers & Cities & Knights state (v2)
    val ships: Map<Int, ShipPiece> = emptyMap(),
    val pirateHex: Int? = null,
    val shipMovedThisTurn: Boolean = false,
    val barbarianPosition: Int = 0,
    val firstBarbarianAttackResolved: Boolean = false,
    val lastEventDie: EventDieFace? = null,
    val lastRedDie: Int? = null,
    val knights: Map<Int, KnightPiece> = emptyMap(),
    val cityWalls: Set<Int> = emptySet(),
    val metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
    val merchant: MerchantPiece? = null,
    val progressDecks: Map<ProgressCardDeck, List<ProgressCardType>> = emptyMap(),
    val craneDiscountActive: Boolean = false,
    val medicineDiscountActive: Boolean = false,
    val smithUpgradesLeft: Int = 0,
    val alchemistOverride: Pair<Int, Int>? = null,
    // Multiplayer state (v3 backward-compatible)
    val playMode: PlayMode = PlayMode.SOLO,
    val pendingHumanDiscards: Map<Int, Int> = emptyMap(),
    val pendingHumanGoldPicks: Map<Int, Int> = emptyMap(),
    val pendingHumanPillage: Map<Int, List<Int>> = emptyMap(),
    val pendingBarbarianDeckPicks: Map<Int, ActiveModal.BarbarianRewardDeckPicker> = emptyMap(),
    val pendingProgressCardDiscards: Map<Int, ProgressCardType?> = emptyMap(),
    val activeHumanTradeOffer: HumanTradeOffer? = null,
    // Traders & Barbarians variants state (v4 backward-compatible)
    val tradersConfig: TradersVariantConfig = TradersVariantConfig(),
    val harbormasterOwner: Int? = null,
    val eventDeck: List<EventCard> = emptyList(),
    val epidemicActiveThisRoll: Boolean = false,
    val damagedRoads: Set<Int> = emptySet(),
    val pendingEarthquakePlayers: List<Int> = emptyList(),
    val fishPool: List<Int> = emptyList(),
    val oldBootHolderId: Int? = null,
    val freeShipsFishLeft: Int = 0,
    // Multiplayer dynamic turn timer state (v5 backward-compatible)
    val turnTimerPreset: TurnTimerPreset = TurnTimerPreset.OFF,
    val turnTimer: TurnTimerState = TurnTimerState(),
    // Match telemetry ledger (v6 backward-compatible)
    val playerMatchStats: Map<Int, PlayerMatchStats> = emptyMap()
)

/**
 * Pure local on-device save manager with atomic file writes and a self-contained JSON codec.
 * Supports Schema v2 (Seafarers + Cities & Knights) with full backward compatibility for v1 Base saves.
 */
class LocalSaveStore(private val saveDir: File) {

    companion object {
        const val SCHEMA_VERSION = 2
        const val SLOT_AUTOSAVE = "autosave"
        val MANUAL_SLOTS: List<Pair<String, String>> = listOf(
            "slot_1" to "Save Slot 1",
            "slot_2" to "Save Slot 2",
            "slot_3" to "Save Slot 3"
        )
        private const val MAX_LOG_ENTRIES = 50
        private const val MAX_RECENT_ROLLS = 20
    }

    private fun slotFile(slotId: String): File {
        val safe = slotId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        return File(saveDir, "$safe.json")
    }

    @Synchronized
    fun save(
        slotId: String,
        label: String,
        isAutoSave: Boolean,
        state: AppUiState,
        nowMillis: Long = System.currentTimeMillis()
    ): SaveSlotSummary? {
        if (!state.isInGame || state.players.isEmpty()) return null
        return runCatching {
            if (!saveDir.exists()) saveDir.mkdirs()

            val primaryHumanId = state.players.firstOrNull { it.isHuman }?.id ?: 0
            val humanVp = ExpansionRulesEngine.calcTotalVP(
                pid = primaryHumanId,
                includeSecret = true,
                players = state.players,
                buildings = state.buildings,
                longestRoadOwner = state.longestRoadOwner,
                largestArmyOwner = state.largestArmyOwner,
                metropolises = state.metropolises,
                merchant = state.merchant,
                harbormasterOwner = state.harbormasterOwner
            )
            val currentPlayerName = state.players.getOrNull(state.currentPlayer)?.name ?: "You"
            val summary = SaveSlotSummary(
                slotId = slotId,
                label = label,
                isAutoSave = isAutoSave,
                savedAtMillis = nowMillis,
                turnNumber = state.turnNumber,
                phase = state.phase,
                humanVp = humanVp,
                vpTarget = state.vpTarget,
                playerCount = state.players.size,
                difficulty = state.activeAiDifficulty,
                currentPlayerName = currentPlayerName,
                expansionMode = state.board.expansionMode,
                seafarersScenario = state.board.seafarersScenario,
                tradersConfig = state.tradersConfig
            )

            val json = SaveJsonCodec.encode(summary, state)
            val target = slotFile(slotId)
            val tmp = File(saveDir, "${target.name}.tmp")
            tmp.writeText(json, Charsets.UTF_8)
            if (target.exists() && !tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            } else if (!target.exists()) {
                tmp.renameTo(target)
            }
            summary
        }.getOrNull()
    }

    @Synchronized
    fun load(slotId: String): SavedMatchPayload? {
        val file = slotFile(slotId)
        if (!file.exists()) return null
        return runCatching {
            SaveJsonCodec.decode(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    @Synchronized
    fun listSummaries(): List<SaveSlotSummary> {
        val orderedIds = listOf(SLOT_AUTOSAVE) + MANUAL_SLOTS.map { it.first }
        return orderedIds.mapNotNull { id -> load(id)?.summary }
    }

    @Synchronized
    fun getAutoSaveSummary(): SaveSlotSummary? {
        return load(SLOT_AUTOSAVE)?.summary
    }

    @Synchronized
    fun delete(slotId: String): Boolean {
        val file = slotFile(slotId)
        return if (file.exists()) file.delete() else false
    }
}

/**
 * Self-contained, dependency-free JSON serializer & parser for local Catan match snapshots.
 */
internal object SaveJsonCodec {

    fun encode(summary: SaveSlotSummary, state: AppUiState): String {
        return writeValue(encodeToNativeMap(summary, state))
    }

    fun encodeToNativeMap(summary: SaveSlotSummary, state: AppUiState): Map<String, Any?> {
        val root = linkedMapOf<String, Any?>(
            "version" to LocalSaveStore.SCHEMA_VERSION,
            "summary" to linkedMapOf(
                "slotId" to summary.slotId,
                "label" to summary.label,
                "isAutoSave" to summary.isAutoSave,
                "savedAtMillis" to summary.savedAtMillis,
                "turnNumber" to summary.turnNumber,
                "phase" to summary.phase.name,
                "humanVp" to summary.humanVp,
                "vpTarget" to summary.vpTarget,
                "playerCount" to summary.playerCount,
                "difficulty" to summary.difficulty.name,
                "currentPlayerName" to summary.currentPlayerName,
                "expansionMode" to summary.expansionMode.name,
                "seafarersScenario" to summary.seafarersScenario.name,
                "tradersConfig" to linkedMapOf(
                    "enableHarbormaster" to summary.tradersConfig.enableHarbormaster,
                    "enableEventCards" to summary.tradersConfig.enableEventCards,
                    "enableFishermen" to summary.tradersConfig.enableFishermen,
                    "enableFriendlyRobber" to summary.tradersConfig.enableFriendlyRobber
                )
            ),
            "config" to linkedMapOf(
                "playerCount" to state.playerCount,
                "playMode" to state.playMode.name,
                "aiSpeed" to state.aiSpeed.name,
                "aiDifficulty" to state.aiDifficulty.name,
                "activeAiDifficulty" to state.activeAiDifficulty.name,
                "vpTarget" to state.vpTarget,
                "soundEnabled" to state.soundEnabled,
                "expansionMode" to state.board.expansionMode.name,
                "seafarersScenario" to state.board.seafarersScenario.name,
                "tradersConfig" to linkedMapOf(
                    "enableHarbormaster" to state.tradersConfig.enableHarbormaster,
                    "enableEventCards" to state.tradersConfig.enableEventCards,
                    "enableFishermen" to state.tradersConfig.enableFishermen,
                    "enableFriendlyRobber" to state.tradersConfig.enableFriendlyRobber
                ),
                "randomizerConfig" to linkedMapOf(
                    "randomizeHexes" to state.randomizerConfig.randomizeHexes,
                    "randomizeNumbers" to state.randomizerConfig.randomizeNumbers,
                    "randomizePorts" to state.randomizerConfig.randomizePorts,
                    "preventAdjacentHotNumbers" to state.randomizerConfig.preventAdjacentHotNumbers
                )
            ),
            "board" to linkedMapOf(
                "expansionMode" to state.board.expansionMode.name,
                "seafarersScenario" to state.board.seafarersScenario.name,
                "hexTerrains" to state.board.hexes.map { it.terrain.name },
                "hexNumbers" to state.board.hexes.map { it.number },
                "hexIsFog" to state.board.hexes.map { it.isFog },
                "harborTypes" to state.board.harbors.map { it.type.name },
                "harborEdgeIds" to state.board.harbors.map { it.edgeId },
                "fishingGroundEdgeIds" to state.board.fishingGrounds.map { it.edgeId },
                "fishingGroundNumbers" to state.board.fishingGrounds.map { it.number }
            ),
            "players" to state.players.map { p ->
                linkedMapOf(
                    "id" to p.id,
                    "name" to p.name,
                    "isHuman" to p.isHuman,
                    "tokenColor" to p.tokenColor.name,
                    "res" to ResourceType.entries.associate { r -> r.name to (p.res[r] ?: 0) },
                    "dev" to p.dev.map { it.name },
                    "newDev" to p.newDev.map { it.name },
                    "knights" to p.knights,
                    "roadsLeft" to p.roadsLeft,
                    "shipsLeft" to p.shipsLeft,
                    "settlementsLeft" to p.settlementsLeft,
                    "citiesLeft" to p.citiesLeft,
                    "longestRoadLen" to p.longestRoadLen,
                    "commodities" to CommodityType.entries.associate { c -> c.name to (p.commodities[c] ?: 0) },
                    "cityImprovements" to CityImprovementTrack.entries.associate { t -> t.name to (p.cityImprovements[t] ?: 0) },
                    "progressCards" to p.progressCards.map { it.name },
                    "revealedVpProgressCards" to p.revealedVpProgressCards.map { it.name },
                    "defenderVp" to p.defenderVp,
                    "foreignIslandVp" to p.foreignIslandVp,
                    "claimedIslands" to p.claimedIslands.toList(),
                    "homeIslandId" to p.homeIslandId,
                    "fishTokens" to p.fishTokens
                )
            },
            "match" to linkedMapOf(
                "phase" to state.phase.name,
                "turnOrder" to state.turnOrder,
                "setupOrder" to state.setupOrder,
                "setupIdx" to state.setupIdx,
                "setupLastSettlement" to state.setupLastSettlement,
                "currentPlayer" to state.currentPlayer,
                "turnNumber" to state.turnNumber,
                "hasRolled" to state.hasRolled,
                "devPlayedThisTurn" to state.devPlayedThisTurn,
                "freeRoadsLeft" to state.freeRoadsLeft,
                "uiMode" to state.uiMode.name,
                "roads" to state.roads.entries.associate { (k, v) -> k.toString() to v },
                "buildings" to state.buildings.entries.associate { (k, b) ->
                    k.toString() to linkedMapOf("owner" to b.owner, "type" to b.type.name)
                },
                "robberHex" to state.robberHex,
                "devDeck" to state.devDeck.map { it.name },
                "longestRoadOwner" to state.longestRoadOwner,
                "largestArmyOwner" to state.largestArmyOwner,
                "lastRoll" to state.lastRoll?.let { listOf(it.first, it.second) },
                "log" to state.log.take(50).map { entry ->
                    linkedMapOf(
                        "turn" to entry.turn,
                        "msg" to entry.msg,
                        "glyph" to entry.glyph?.name
                    )
                },
                "eventTicker" to state.eventTicker,
                "eventTickerGlyph" to state.eventTickerGlyph?.name,
                "recentRolls" to state.recentRolls.take(20).map { r ->
                    linkedMapOf(
                        "id" to r.id,
                        "turnNumber" to r.turnNumber,
                        "rollerId" to r.rollerId,
                        "die1" to r.die1,
                        "die2" to r.die2,
                        "eventDie" to r.eventDie?.name
                    )
                },
                "rollCounts" to state.rollCounts.entries.associate { (k, v) -> k.toString() to v },
                "pendingModal" to encodePendingModal(state.activeModal),
                // Expansion runtime state (v2)
                "ships" to state.ships.entries.associate { (k, sh) ->
                    k.toString() to linkedMapOf("owner" to sh.owner, "builtTurn" to sh.builtTurn)
                },
                "pirateHex" to state.pirateHex,
                "shipMovedThisTurn" to state.shipMovedThisTurn,
                "barbarianPosition" to state.barbarianPosition,
                "firstBarbarianAttackResolved" to state.firstBarbarianAttackResolved,
                "lastEventDie" to state.lastEventDie?.name,
                "lastRedDie" to state.lastRedDie,
                "knights" to state.knights.entries.associate { (k, kn) ->
                    k.toString() to linkedMapOf(
                        "owner" to kn.owner,
                        "strength" to kn.strength,
                        "isActive" to kn.isActive,
                        "builtTurn" to kn.builtTurn,
                        "actedTurn" to kn.actedTurn,
                        "activatedTurn" to kn.activatedTurn,
                        "promotedTurn" to kn.promotedTurn
                    )
                },
                "cityWalls" to state.cityWalls.toList(),
                "metropolises" to state.metropolises.entries.associate { (track, claim) ->
                    track.name to linkedMapOf("ownerId" to claim.ownerId, "vertexId" to claim.vertexId)
                },
                "merchant" to state.merchant?.let { m ->
                    linkedMapOf("ownerId" to m.ownerId, "hexId" to m.hexId)
                },
                "progressDecks" to state.progressDecks.entries.associate { (deck, cards) ->
                    deck.name to cards.map { it.name }
                },
                "craneDiscountActive" to state.craneDiscountActive,
                "medicineDiscountActive" to state.medicineDiscountActive,
                "smithUpgradesLeft" to state.smithUpgradesLeft,
                "alchemistOverride" to state.alchemistOverride?.let { listOf(it.first, it.second) },
                "pendingHumanDiscards" to state.pendingHumanDiscards.entries.associate { (k, v) -> k.toString() to v },
                "pendingHumanGoldPicks" to state.pendingHumanGoldPicks.entries.associate { (k, v) -> k.toString() to v },
                "pendingHumanPillage" to state.pendingHumanPillage.entries.associate { (k, v) -> k.toString() to v },
                "pendingBarbarianDeckPicks" to state.pendingBarbarianDeckPicks.entries.associate { (k, v) ->
                    k.toString() to linkedMapOf(
                        "knightStrength" to v.knightStrength,
                        "barbarianStrength" to v.barbarianStrength,
                        "tiedDefenderNames" to v.tiedDefenderNames
                    )
                },
                "pendingProgressCardDiscards" to state.pendingProgressCardDiscards.entries.associate { (k, v) -> k.toString() to v?.name },
                "activeHumanTradeOffer" to state.activeHumanTradeOffer?.let { offer ->
                    linkedMapOf(
                        "id" to offer.id,
                        "proposerId" to offer.proposerId,
                        "give" to offer.give.entries.associate { (r, c) -> r.name to c },
                        "want" to offer.want.entries.associate { (r, c) -> r.name to c },
                        "giveComm" to offer.giveComm.entries.associate { (cm, c) -> cm.name to c },
                        "wantComm" to offer.wantComm.entries.associate { (cm, c) -> cm.name to c },
                        "targetPlayerIds" to offer.targetPlayerIds,
                        "responses" to offer.responses.entries.associate { (pid, d) -> pid.toString() to d.name },
                        "aiProposals" to offer.aiProposals.entries.associate { (aid, prop) ->
                            aid.toString() to linkedMapOf(
                                "rivalId" to prop.rivalId,
                                "rivalName" to prop.rivalName,
                                "rivalTitle" to prop.rivalTitle,
                                "decision" to prop.decision.name,
                                "dialogue" to prop.dialogue,
                                "moodTag" to prop.moodTag,
                                "playerGives" to prop.playerGives.entries.associate { (r, c) -> r.name to c },
                                "playerReceives" to prop.playerReceives.entries.associate { (r, c) -> r.name to c },
                                "playerGivesComm" to prop.playerGivesComm.entries.associate { (cm, c) -> cm.name to c },
                                "playerReceivesComm" to prop.playerReceivesComm.entries.associate { (cm, c) -> cm.name to c }
                            )
                        },
                        "isAiInitiated" to offer.isAiInitiated,
                        "proclamation" to offer.proclamation,
                        "moodTag" to offer.moodTag,
                        "expiresAtMillis" to offer.expiresAtMillis
                    )
                },
                // Traders & Barbarians variant state
                "harbormasterOwner" to state.harbormasterOwner,
                "eventDeck" to state.eventDeck.map { it.id },
                "epidemicActiveThisRoll" to state.epidemicActiveThisRoll,
                "damagedRoads" to state.damagedRoads.toList(),
                "pendingEarthquakePlayers" to state.pendingEarthquakePlayers,
                "fishPool" to state.fishPool,
                "oldBootHolderId" to state.oldBootHolderId,
                "freeShipsFishLeft" to state.freeShipsFishLeft,
                "turnTimerPreset" to state.turnTimerPreset.name,
                "turnTimer" to linkedMapOf(
                    "active" to state.turnTimer.active,
                    "kind" to state.turnTimer.kind.name,
                    "targetPlayerIds" to state.turnTimer.targetPlayerIds.sorted(),
                    "remainingSec" to state.turnTimer.remainingSec,
                    "totalSec" to state.turnTimer.totalSec,
                    "paused" to state.turnTimer.paused,
                    "contextLabel" to state.turnTimer.contextLabel,
                    "lastBonusEventId" to state.turnTimer.lastBonusEventId,
                    "lastBonusSec" to state.turnTimer.lastBonusSec
                ),
                "playerMatchStats" to state.playerMatchStats.entries.associate { (pid, st) ->
                    pid.toString() to linkedMapOf(
                        "resourcesHarvested" to st.resourcesHarvested,
                        "commoditiesHarvested" to st.commoditiesHarvested,
                        "robberBlockedCards" to st.robberBlockedCards,
                        "cardsStolenByMe" to st.cardsStolenByMe,
                        "cardsStolenFromMe" to st.cardsStolenFromMe,
                        "cardsDiscardedOnSeven" to st.cardsDiscardedOnSeven,
                        "tradesCompleted" to st.tradesCompleted,
                        "robberMoves" to st.robberMoves,
                        "devCardsPlayed" to st.devCardsPlayed
                    )
                }
            )
        )
        return root
    }

    private fun encodePendingModal(modal: ActiveModal?): Map<String, Any?>? {
        return when (modal) {
            is ActiveModal.DiscardSeven -> linkedMapOf(
                "type" to "DISCARD_SEVEN",
                "mustDiscard" to modal.mustDiscard
            )
            is ActiveModal.StealPicker -> linkedMapOf(
                "type" to "STEAL_PICKER",
                "targets" to modal.targets
            )
            is ActiveModal.YearOfPlenty -> linkedMapOf(
                "type" to "YEAR_OF_PLENTY",
                "picks" to modal.picks.map { it.name }
            )
            is ActiveModal.Monopoly -> linkedMapOf("type" to "MONOPOLY")
            is ActiveModal.GoldPicker -> linkedMapOf(
                "type" to "GOLD_PICKER",
                "remainingPicks" to modal.remainingPicks,
                "reason" to modal.reason
            )
            is ActiveModal.BarbarianPillage -> linkedMapOf(
                "type" to "BARBARIAN_PILLAGE",
                "cityVertices" to modal.cityVertices
            )
            is ActiveModal.BarbarianRewardDeckPicker -> linkedMapOf(
                "type" to "BARBARIAN_REWARD_DECK_PICKER",
                "knightStrength" to modal.knightStrength,
                "barbarianStrength" to modal.barbarianStrength,
                "tiedDefenderNames" to modal.tiedDefenderNames
            )
            is ActiveModal.ProgressCardOverflow -> linkedMapOf(
                "type" to "PROGRESS_CARD_OVERFLOW",
                "newlyDrawnCard" to modal.newlyDrawnCard?.name,
                "isEndTurnCheck" to modal.isEndTurnCheck
            )
            is ActiveModal.TradeMonopoly -> linkedMapOf("type" to "TRADE_MONOPOLY")
            is ActiveModal.ResourceMonopoly -> linkedMapOf("type" to "RESOURCE_MONOPOLY")
            is ActiveModal.AlchemistDice -> linkedMapOf("type" to "ALCHEMIST_DICE")
            is ActiveModal.SpyPicker -> linkedMapOf(
                "type" to "SPY_PICKER",
                "targetPlayerIds" to modal.targetPlayerIds
            )
            is ActiveModal.MasterMerchantPicker -> linkedMapOf(
                "type" to "MASTER_MERCHANT_PICKER",
                "targetPlayerIds" to modal.targetPlayerIds
            )
            is ActiveModal.CommercialHarborPicker -> linkedMapOf(
                "type" to "COMMERCIAL_HARBOR_PICKER",
                "targetPlayerIds" to modal.targetPlayerIds
            )
            is ActiveModal.HumanTradeResponse -> linkedMapOf(
                "type" to "HUMAN_TRADE_RESPONSE",
                "responderId" to modal.responderId
            )
            is ActiveModal.TableTradeBoard -> linkedMapOf(
                "type" to "TABLE_TRADE_BOARD"
            )
            is ActiveModal.FishStealPicker -> linkedMapOf(
                "type" to "FISH_STEAL_PICKER",
                "targets" to modal.targets
            )
            is ActiveModal.FishFreeRoadOrShipPicker -> linkedMapOf("type" to "FISH_FREE_ROAD_OR_SHIP")
            is ActiveModal.FishProgressDeckPicker -> linkedMapOf("type" to "FISH_PROGRESS_DECK")
            else -> null
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(raw: String): SavedMatchPayload? {
        val root = JsonParser(raw).parseValue() as? Map<String, Any?> ?: return null
        return decodeFromNativeMap(root)
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeFromNativeMap(root: Map<String, Any?>): SavedMatchPayload? {
        val sumObj = root["summary"] as? Map<String, Any?> ?: return null
        val cfgObj = root["config"] as? Map<String, Any?> ?: return null
        val boardObj = root["board"] as? Map<String, Any?> ?: return null
        val playersArr = root["players"] as? List<Any?> ?: return null
        val matchObj = root["match"] as? Map<String, Any?> ?: return null

        val randObj = cfgObj["randomizerConfig"] as? Map<String, Any?> ?: emptyMap()
        val randomizerConfig = BoardRandomizerConfig(
            randomizeHexes = randObj.boolOr("randomizeHexes", true),
            randomizeNumbers = randObj.boolOr("randomizeNumbers", true),
            randomizePorts = randObj.boolOr("randomizePorts", true),
            preventAdjacentHotNumbers = randObj.boolOr("preventAdjacentHotNumbers", true)
        )

        val expansionMode = enumValueOrNull<ExpansionMode>(
            boardObj.strOr("expansionMode", cfgObj.strOr("expansionMode", "BASE"))
        ) ?: ExpansionMode.BASE
        val seafarersScenario = enumValueOrNull<SeafarersScenario>(
            boardObj.strOr("seafarersScenario", cfgObj.strOr("seafarersScenario", "NEW_SHORES"))
        ) ?: SeafarersScenario.NEW_SHORES

        val tradersObj = cfgObj["tradersConfig"] as? Map<String, Any?>
            ?: sumObj["tradersConfig"] as? Map<String, Any?>
            ?: emptyMap()
        val tradersConfig = TradersVariantConfig(
            enableHarbormaster = tradersObj.boolOr("enableHarbormaster", false),
            enableEventCards = tradersObj.boolOr("enableEventCards", false),
            enableFishermen = tradersObj.boolOr("enableFishermen", false),
            enableFriendlyRobber = tradersObj.boolOr("enableFriendlyRobber", false)
        )

        val terrains = (boardObj["hexTerrains"] as? List<Any?>)?.mapNotNull {
            (it as? String)?.let { name -> enumValueOrNull<TerrainType>(name) }
        } ?: return null
        val numbers = (boardObj["hexNumbers"] as? List<Any?>)?.map {
            (it as? Number)?.toInt()
        } ?: return null
        val hexIsFog = (boardObj["hexIsFog"] as? List<Any?>)?.map {
            it as? Boolean ?: false
        }
        val harbors = (boardObj["harborTypes"] as? List<Any?>)?.mapNotNull {
            (it as? String)?.let { name -> enumValueOrNull<HarborType>(name) }
        } ?: return null
        val harborEdgeIds = (boardObj["harborEdgeIds"] as? List<Any?>)?.mapNotNull {
            (it as? Number)?.toInt()
        }
        val fgEdgeIds = (boardObj["fishingGroundEdgeIds"] as? List<Any?>)?.mapNotNull {
            (it as? Number)?.toInt()
        }
        val fgNumbers = (boardObj["fishingGroundNumbers"] as? List<Any?>)?.mapNotNull {
            (it as? Number)?.toInt()
        }

        val board = BoardGenerator.buildBoardFromSavedLayout(
            terrains = terrains,
            numbers = numbers,
            portTypes = harbors,
            config = randomizerConfig,
            expansionMode = expansionMode,
            seafarersScenario = seafarersScenario,
            hexIsFog = hexIsFog,
            harborEdgeIds = harborEdgeIds,
            tradersConfig = tradersConfig,
            fishingGroundEdgeIds = fgEdgeIds,
            fishingGroundNumbers = fgNumbers
        )

        val players = playersArr.mapNotNull { item ->
            val pObj = item as? Map<String, Any?> ?: return@mapNotNull null
            val resObj = pObj["res"] as? Map<String, Any?> ?: emptyMap()
            val resMap = ResourceType.entries.associateWith { r -> resObj.intOr(r.name, 0) }
            val devList = (pObj["dev"] as? List<Any?>)?.mapNotNull {
                (it as? String)?.let { name -> enumValueOrNull<DevCardType>(name) }
            } ?: emptyList()
            val newDevList = (pObj["newDev"] as? List<Any?>)?.mapNotNull {
                (it as? String)?.let { name -> enumValueOrNull<DevCardType>(name) }
            } ?: emptyList()
            val commObj = pObj["commodities"] as? Map<String, Any?> ?: emptyMap()
            val commMap = CommodityType.entries.associateWith { c -> commObj.intOr(c.name, 0) }
            val impObj = pObj["cityImprovements"] as? Map<String, Any?> ?: emptyMap()
            val impMap = CityImprovementTrack.entries.associateWith { t -> impObj.intOr(t.name, 0) }
            val rawProgList = (pObj["progressCards"] as? List<Any?>)?.mapNotNull {
                (it as? String)?.let { name -> enumValueOrNull<ProgressCardType>(name) }
            } ?: emptyList()
            val explicitRevealedVp = (pObj["revealedVpProgressCards"] as? List<Any?>)?.mapNotNull {
                (it as? String)?.let { name -> enumValueOrNull<ProgressCardType>(name) }
            } ?: emptyList()
            val (legacyVpInHand, ordinaryProgList) = rawProgList.partition { it.isVictoryPoint }
            val revealedVpList = explicitRevealedVp + legacyVpInHand
            val claimed = (pObj["claimedIslands"] as? List<Any?>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?.toSet() ?: emptySet()

            val pid = pObj.intOr("id", 0)
            PlayerState(
                id = pid,
                name = pObj.strOr("name", "Player"),
                isHuman = pObj.boolOr("isHuman", false),
                tokenColor = TokenColor.fromNameOrDefault(pObj["tokenColor"] as? String, pid),
                res = resMap,
                dev = devList,
                newDev = newDevList,
                knights = pObj.intOr("knights", 0),
                roadsLeft = pObj.intOr("roadsLeft", 15),
                shipsLeft = pObj.intOr("shipsLeft", 15),
                settlementsLeft = pObj.intOr("settlementsLeft", 5),
                citiesLeft = pObj.intOr("citiesLeft", 4),
                longestRoadLen = pObj.intOr("longestRoadLen", 0),
                commodities = commMap,
                cityImprovements = impMap,
                progressCards = ordinaryProgList,
                revealedVpProgressCards = revealedVpList,
                defenderVp = pObj.intOr("defenderVp", 0),
                foreignIslandVp = pObj.intOr("foreignIslandVp", 0),
                claimedIslands = claimed,
                homeIslandId = (pObj["homeIslandId"] as? Number)?.toInt(),
                fishTokens = (pObj["fishTokens"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
            )
        }.let { loaded ->
            val used = mutableSetOf<TokenColor>()
            loaded.map { player ->
                val resolved = if (player.tokenColor !in used) {
                    player.tokenColor
                } else {
                    TokenColor.entries.firstOrNull { it !in used } ?: player.tokenColor
                }
                used.add(resolved)
                if (resolved == player.tokenColor) player else player.copy(tokenColor = resolved)
            }
        }
        if (players.isEmpty()) return null

        val roadsObj = matchObj["roads"] as? Map<String, Any?> ?: emptyMap()
        val roads = roadsObj.entries.mapNotNull { (k, v) ->
            val eid = k.toIntOrNull() ?: return@mapNotNull null
            val owner = (v as? Number)?.toInt() ?: return@mapNotNull null
            eid to owner
        }.toMap()

        val buildingsObj = matchObj["buildings"] as? Map<String, Any?> ?: emptyMap()
        val buildings = buildingsObj.entries.mapNotNull { (k, v) ->
            val vid = k.toIntOrNull() ?: return@mapNotNull null
            val bObj = v as? Map<String, Any?> ?: return@mapNotNull null
            val owner = bObj.intOr("owner", 0)
            val type = enumValueOrNull<BuildingType>(bObj.strOr("type", "SETTLEMENT")) ?: BuildingType.SETTLEMENT
            vid to Building(owner = owner, type = type)
        }.toMap()

        val shipsObj = matchObj["ships"] as? Map<String, Any?> ?: emptyMap()
        val ships = shipsObj.entries.mapNotNull { (k, v) ->
            val eid = k.toIntOrNull() ?: return@mapNotNull null
            val shObj = v as? Map<String, Any?> ?: return@mapNotNull null
            eid to ShipPiece(owner = shObj.intOr("owner", 0), builtTurn = shObj.intOr("builtTurn", 1))
        }.toMap()

        val knightsObj = matchObj["knights"] as? Map<String, Any?> ?: emptyMap()
        val knights = knightsObj.entries.mapNotNull { (k, v) ->
            val vid = k.toIntOrNull() ?: return@mapNotNull null
            val kObj = v as? Map<String, Any?> ?: return@mapNotNull null
            vid to KnightPiece(
                owner = kObj.intOr("owner", 0),
                strength = kObj.intOr("strength", 1),
                isActive = kObj.boolOr("isActive", false),
                builtTurn = kObj.intOr("builtTurn", 1),
                actedTurn = kObj.intOr("actedTurn", -1),
                activatedTurn = kObj.intOr("activatedTurn", -1),
                promotedTurn = kObj.intOr("promotedTurn", -1)
            )
        }.toMap()

        val cityWalls = (matchObj["cityWalls"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?.toSet() ?: emptySet()

        val metroObj = matchObj["metropolises"] as? Map<String, Any?> ?: emptyMap()
        val metropolises = metroObj.entries.mapNotNull { (k, v) ->
            val track = enumValueOrNull<CityImprovementTrack>(k) ?: return@mapNotNull null
            val mObj = v as? Map<String, Any?> ?: return@mapNotNull null
            track to MetropolisClaim(
                track = track,
                ownerId = mObj.intOr("ownerId", 0),
                vertexId = mObj.intOr("vertexId", 0)
            )
        }.toMap()

        val merchantObj = matchObj["merchant"] as? Map<String, Any?>
        val merchant = merchantObj?.let {
            MerchantPiece(ownerId = it.intOr("ownerId", 0), hexId = it.intOr("hexId", 0))
        }

        val decksObj = matchObj["progressDecks"] as? Map<String, Any?> ?: emptyMap()
        val progressDecks = decksObj.entries.mapNotNull { (k, v) ->
            val deck = enumValueOrNull<ProgressCardDeck>(k) ?: return@mapNotNull null
            val list = (v as? List<Any?>)?.mapNotNull {
                (it as? String)?.let { name -> enumValueOrNull<ProgressCardType>(name) }
            } ?: emptyList()
            deck to list
        }.toMap()

        val turnOrder = (matchObj["turnOrder"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
            ?: players.map { it.id }
        val setupOrder = (matchObj["setupOrder"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
            ?: (turnOrder + turnOrder.reversed())
        val devDeck = (matchObj["devDeck"] as? List<Any?>)?.mapNotNull {
            (it as? String)?.let { name -> enumValueOrNull<DevCardType>(name) }
        } ?: emptyList()

        val lastRollList = matchObj["lastRoll"] as? List<Any?>
        val lastRoll = if (lastRollList != null && lastRollList.size == 2) {
            val d1 = (lastRollList[0] as? Number)?.toInt()
            val d2 = (lastRollList[1] as? Number)?.toInt()
            if (d1 != null && d2 != null) d1 to d2 else null
        } else null

        val alchList = matchObj["alchemistOverride"] as? List<Any?>
        val alchemistOverride = if (alchList != null && alchList.size == 2) {
            val d1 = (alchList[0] as? Number)?.toInt()
            val d2 = (alchList[1] as? Number)?.toInt()
            if (d1 != null && d2 != null) d1 to d2 else null
        } else null

        val logEntries = (matchObj["log"] as? List<Any?>)?.mapNotNull { item ->
            val lObj = item as? Map<String, Any?> ?: return@mapNotNull null
            LogEntry(
                turn = lObj.strOr("turn", "T1"),
                msg = lObj.strOr("msg", ""),
                glyph = (lObj["glyph"] as? String)?.let { enumValueOrNull<AncientGlyph>(it) }
            )
        } ?: emptyList()

        val recentRolls = (matchObj["recentRolls"] as? List<Any?>)?.mapNotNull { item ->
            val rObj = item as? Map<String, Any?> ?: return@mapNotNull null
            DiceRollRecord(
                id = rObj.longOr("id", 0L),
                turnNumber = rObj.intOr("turnNumber", 1),
                rollerId = rObj.intOr("rollerId", 0),
                die1 = rObj.intOr("die1", 1),
                die2 = rObj.intOr("die2", 1),
                eventDie = (rObj["eventDie"] as? String)?.let { enumValueOrNull<EventDieFace>(it) }
            )
        } ?: emptyList()

        val rollCountsObj = matchObj["rollCounts"] as? Map<String, Any?> ?: emptyMap()
        val rollCounts = rollCountsObj.entries.mapNotNull { (k, v) ->
            val sum = k.toIntOrNull() ?: return@mapNotNull null
            val cnt = (v as? Number)?.toInt() ?: return@mapNotNull null
            sum to cnt
        }.toMap()

        val pendingModalObj = matchObj["pendingModal"] as? Map<String, Any?>
        val pendingModal = when (pendingModalObj?.get("type") as? String) {
            "DISCARD_SEVEN" -> ActiveModal.DiscardSeven(pendingModalObj.intOr("mustDiscard", 4))
            "STEAL_PICKER" -> {
                val targets = (pendingModalObj["targets"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (targets.isNotEmpty()) ActiveModal.StealPicker(targets) else null
            }
            "YEAR_OF_PLENTY" -> {
                val picks = (pendingModalObj["picks"] as? List<Any?>)?.mapNotNull {
                    (it as? String)?.let { name -> enumValueOrNull<ResourceType>(name) }
                } ?: emptyList()
                ActiveModal.YearOfPlenty(picks)
            }
            "MONOPOLY" -> ActiveModal.Monopoly
            "GOLD_PICKER" -> ActiveModal.GoldPicker(
                remainingPicks = pendingModalObj.intOr("remainingPicks", 1),
                reason = pendingModalObj.strOr("reason", "Gold Field Harvest")
            )
            "BARBARIAN_PILLAGE" -> {
                val cities = (pendingModalObj["cityVertices"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (cities.isNotEmpty()) ActiveModal.BarbarianPillage(cities) else null
            }
            "BARBARIAN_REWARD_DECK_PICKER" -> ActiveModal.BarbarianRewardDeckPicker(
                knightStrength = pendingModalObj.intOr("knightStrength", 0),
                barbarianStrength = pendingModalObj.intOr("barbarianStrength", 0),
                tiedDefenderNames = pendingModalObj.strOr("tiedDefenderNames", "")
            )
            "PROGRESS_CARD_OVERFLOW" -> ActiveModal.ProgressCardOverflow(
                newlyDrawnCard = (pendingModalObj["newlyDrawnCard"] as? String)?.let { enumValueOrNull<ProgressCardType>(it) },
                isEndTurnCheck = pendingModalObj.boolOr("isEndTurnCheck", false)
            )
            "TRADE_MONOPOLY" -> ActiveModal.TradeMonopoly
            "RESOURCE_MONOPOLY" -> ActiveModal.ResourceMonopoly
            "ALCHEMIST_DICE" -> ActiveModal.AlchemistDice
            "SPY_PICKER" -> {
                val targets = (pendingModalObj["targetPlayerIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (targets.isNotEmpty()) ActiveModal.SpyPicker(targets) else null
            }
            "MASTER_MERCHANT_PICKER" -> {
                val targets = (pendingModalObj["targetPlayerIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (targets.isNotEmpty()) ActiveModal.MasterMerchantPicker(targets) else null
            }
            "COMMERCIAL_HARBOR_PICKER" -> {
                val targets = (pendingModalObj["targetPlayerIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (targets.isNotEmpty()) ActiveModal.CommercialHarborPicker(targets) else null
            }
            "FISH_STEAL_PICKER" -> {
                val targets = (pendingModalObj["targets"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
                    ?: emptyList()
                if (targets.isNotEmpty()) ActiveModal.FishStealPicker(targets) else null
            }
            "FISH_FREE_ROAD_OR_SHIP" -> ActiveModal.FishFreeRoadOrShipPicker
            "FISH_PROGRESS_DECK" -> ActiveModal.FishProgressDeckPicker
            else -> null
        }

        val phase = enumValueOrNull<GamePhase>(matchObj.strOr("phase", "PLAY")) ?: GamePhase.PLAY
        val activeDiff = enumValueOrNull<AiDifficulty>(cfgObj.strOr("activeAiDifficulty", "MEDIUM"))
            ?: AiDifficulty.MEDIUM
        val uiMode = enumValueOrNull<UiMode>(matchObj.strOr("uiMode", "IDLE")) ?: UiMode.IDLE
        val summary = SaveSlotSummary(
            slotId = sumObj.strOr("slotId", LocalSaveStore.SLOT_AUTOSAVE),
            label = sumObj.strOr("label", "Saved Match"),
            isAutoSave = sumObj.boolOr("isAutoSave", false),
            savedAtMillis = sumObj.longOr("savedAtMillis", 0L),
            turnNumber = sumObj.intOr("turnNumber", matchObj.intOr("turnNumber", 1)),
            phase = enumValueOrNull<GamePhase>(sumObj.strOr("phase", phase.name)) ?: phase,
            humanVp = sumObj.intOr("humanVp", 0),
            vpTarget = sumObj.intOr("vpTarget", cfgObj.intOr("vpTarget", expansionMode.defaultVp)),
            playerCount = sumObj.intOr("playerCount", players.size),
            difficulty = enumValueOrNull<AiDifficulty>(sumObj.strOr("difficulty", activeDiff.name)) ?: activeDiff,
            currentPlayerName = sumObj.strOr("currentPlayerName", players.first().name),
            expansionMode = enumValueOrNull<ExpansionMode>(sumObj.strOr("expansionMode", expansionMode.name)) ?: expansionMode,
            seafarersScenario = enumValueOrNull<SeafarersScenario>(sumObj.strOr("seafarersScenario", seafarersScenario.name)) ?: seafarersScenario,
            tradersConfig = tradersConfig
        )

        val pendingDiscards = (matchObj["pendingHumanDiscards"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val pid = k.toIntOrNull() ?: return@mapNotNull null
            val cnt = (v as? Number)?.toInt() ?: return@mapNotNull null
            pid to cnt
        }?.toMap() ?: emptyMap()

        val pendingGold = (matchObj["pendingHumanGoldPicks"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val pid = k.toIntOrNull() ?: return@mapNotNull null
            val cnt = (v as? Number)?.toInt() ?: return@mapNotNull null
            pid to cnt
        }?.toMap() ?: emptyMap()

        val pendingPillage = (matchObj["pendingHumanPillage"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val pid = k.toIntOrNull() ?: return@mapNotNull null
            val verts = (v as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
            pid to verts
        }?.toMap() ?: emptyMap()

        val pendingBarbarianDeckPicks = (matchObj["pendingBarbarianDeckPicks"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val pid = k.toIntOrNull() ?: return@mapNotNull null
            val m = v as? Map<String, Any?> ?: return@mapNotNull null
            pid to ActiveModal.BarbarianRewardDeckPicker(
                knightStrength = m.intOr("knightStrength", 0),
                barbarianStrength = m.intOr("barbarianStrength", 0),
                tiedDefenderNames = m.strOr("tiedDefenderNames", "")
            )
        }?.toMap() ?: emptyMap()

        val pendingProgressDiscards = (matchObj["pendingProgressCardDiscards"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val pid = k.toIntOrNull() ?: return@mapNotNull null
            val card = (v as? String)?.let { enumValueOrNull<ProgressCardType>(it) }
            pid to card
        }?.toMap() ?: emptyMap()

        val tradeOfferObj = matchObj["activeHumanTradeOffer"] as? Map<String, Any?>
        val activeHumanTradeOffer = tradeOfferObj?.let { o ->
            val giveMap = (o["give"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val r = enumValueOrNull<ResourceType>(k) ?: return@mapNotNull null
                val c = (v as? Number)?.toInt() ?: return@mapNotNull null
                r to c
            }?.toMap() ?: emptyMap()
            val wantMap = (o["want"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val r = enumValueOrNull<ResourceType>(k) ?: return@mapNotNull null
                val c = (v as? Number)?.toInt() ?: return@mapNotNull null
                r to c
            }?.toMap() ?: emptyMap()
            val giveCommMap = (o["giveComm"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val cm = enumValueOrNull<CommodityType>(k) ?: return@mapNotNull null
                val c = (v as? Number)?.toInt() ?: return@mapNotNull null
                cm to c
            }?.toMap() ?: emptyMap()
            val wantCommMap = (o["wantComm"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val cm = enumValueOrNull<CommodityType>(k) ?: return@mapNotNull null
                val c = (v as? Number)?.toInt() ?: return@mapNotNull null
                cm to c
            }?.toMap() ?: emptyMap()
            val targets = (o["targetPlayerIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
            val responses = (o["responses"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val pid = k.toIntOrNull() ?: return@mapNotNull null
                val dec = (v as? String)?.let { enumValueOrNull<HumanTradeDecision>(it) } ?: HumanTradeDecision.PENDING
                pid to dec
            }?.toMap() ?: targets.associateWith { HumanTradeDecision.PENDING }
            val aiProposalsMap = (o["aiProposals"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val aid = k.toIntOrNull() ?: return@mapNotNull null
                val pm = v as? Map<String, Any?> ?: return@mapNotNull null
                val dec = (pm["decision"] as? String)?.let { enumValueOrNull<RivalTradeDecision>(it) }
                    ?: RivalTradeDecision.REJECT
                val pGives = (pm["playerGives"] as? Map<String, Any?>)?.entries?.mapNotNull { (rk, rv) ->
                    val r = enumValueOrNull<ResourceType>(rk) ?: return@mapNotNull null
                    val c = (rv as? Number)?.toInt() ?: return@mapNotNull null
                    r to c
                }?.toMap() ?: emptyMap()
                val pRec = (pm["playerReceives"] as? Map<String, Any?>)?.entries?.mapNotNull { (rk, rv) ->
                    val r = enumValueOrNull<ResourceType>(rk) ?: return@mapNotNull null
                    val c = (rv as? Number)?.toInt() ?: return@mapNotNull null
                    r to c
                }?.toMap() ?: emptyMap()
                val pGivesComm = (pm["playerGivesComm"] as? Map<String, Any?>)?.entries?.mapNotNull { (ck, cv) ->
                    val cm = enumValueOrNull<CommodityType>(ck) ?: return@mapNotNull null
                    val c = (cv as? Number)?.toInt() ?: return@mapNotNull null
                    cm to c
                }?.toMap() ?: emptyMap()
                val pRecComm = (pm["playerReceivesComm"] as? Map<String, Any?>)?.entries?.mapNotNull { (ck, cv) ->
                    val cm = enumValueOrNull<CommodityType>(ck) ?: return@mapNotNull null
                    val c = (cv as? Number)?.toInt() ?: return@mapNotNull null
                    cm to c
                }?.toMap() ?: emptyMap()
                aid to RivalTradeProposal(
                    rivalId = pm.intOr("rivalId", aid),
                    rivalName = pm.strOr("rivalName", "AI"),
                    rivalTitle = pm.strOr("rivalTitle", ""),
                    decision = dec,
                    dialogue = pm.strOr("dialogue", ""),
                    moodTag = pm.strOr("moodTag", ""),
                    playerGives = pGives,
                    playerReceives = pRec,
                    playerGivesComm = pGivesComm,
                    playerReceivesComm = pRecComm
                )
            }?.toMap() ?: emptyMap()
            HumanTradeOffer(
                id = o.intOr("id", 1),
                proposerId = o.intOr("proposerId", 0),
                give = giveMap,
                want = wantMap,
                targetPlayerIds = targets,
                responses = responses,
                giveComm = giveCommMap,
                wantComm = wantCommMap,
                aiProposals = aiProposalsMap,
                isAiInitiated = o.boolOr("isAiInitiated", false),
                proclamation = o.strOr("proclamation", ""),
                moodTag = o.strOr("moodTag", ""),
                expiresAtMillis = (o["expiresAtMillis"] as? Number)?.toLong()
            )
        }

        val pendingModalFinal = when {
            pendingModalObj?.get("type") as? String == "HUMAN_TRADE_RESPONSE" && activeHumanTradeOffer != null ->
                ActiveModal.HumanTradeResponse(
                    offer = activeHumanTradeOffer,
                    responderId = pendingModalObj.intOr("responderId", 0)
                )
            pendingModalObj?.get("type") as? String == "TABLE_TRADE_BOARD" && activeHumanTradeOffer != null ->
                ActiveModal.TableTradeBoard(offer = activeHumanTradeOffer)
            else -> pendingModal
        }

        val savedPlayMode = enumValueOrNull<PlayMode>(cfgObj.strOr("playMode", "SOLO"))
            ?: if (players.count { it.isHuman } > 1) PlayMode.PASS_AND_PLAY else PlayMode.SOLO

        val rawRobberHex = matchObj.intOr(
            "robberHex",
            if (expansionMode.hasCitiesAndKnights || tradersConfig.enableFishermen) -1 else board.desertHexId
        )
        val firstBarbarianAttackResolved = if (matchObj.containsKey("firstBarbarianAttackResolved")) {
            matchObj.boolOr("firstBarbarianAttackResolved", !expansionMode.hasCitiesAndKnights)
        } else {
            !expansionMode.hasCitiesAndKnights || rawRobberHex >= 0
        }
        val allowOffBoardRobber = tradersConfig.enableFishermen ||
            tradersConfig.enableEventCards ||
            (expansionMode.hasCitiesAndKnights && !firstBarbarianAttackResolved)
        val decodedRobberHex = if (allowOffBoardRobber && rawRobberHex < 0) {
            -1
        } else {
            rawRobberHex.coerceIn(0, board.hexes.lastIndex)
        }

        val eventDeck = (matchObj["eventDeck"] as? List<Any?>)?.mapNotNull { raw ->
            val id = raw as? String ?: return@mapNotNull null
            TradersRulesEngine.eventCardById(id)
                ?: if (id == "masked") EventCard("masked", 0, EventCardKind.CALM_HARVEST) else null
        } ?: emptyList()
        val damagedRoads = (matchObj["damagedRoads"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?.toSet() ?: emptySet()
        val pendingEarthquakePlayers = (matchObj["pendingEarthquakePlayers"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
        val fishPool = (matchObj["fishPool"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()

        return SavedMatchPayload(
            summary = summary,
            playerCount = cfgObj.intOr("playerCount", players.size),
            aiSpeed = enumValueOrNull<AiSpeed>(cfgObj.strOr("aiSpeed", "NORMAL")) ?: AiSpeed.NORMAL,
            aiDifficulty = enumValueOrNull<AiDifficulty>(cfgObj.strOr("aiDifficulty", activeDiff.name)) ?: activeDiff,
            activeAiDifficulty = activeDiff,
            vpTarget = cfgObj.intOr("vpTarget", expansionMode.defaultVp),
            soundEnabled = cfgObj.boolOr("soundEnabled", true),
            randomizerConfig = randomizerConfig,
            expansionMode = expansionMode,
            seafarersScenario = seafarersScenario,
            board = board,
            players = players,
            phase = phase,
            turnOrder = turnOrder,
            setupOrder = setupOrder,
            setupIdx = matchObj.intOr("setupIdx", 0),
            setupLastSettlement = (matchObj["setupLastSettlement"] as? Number)?.toInt(),
            currentPlayer = matchObj.intOr("currentPlayer", 0).coerceIn(0, players.lastIndex),
            turnNumber = matchObj.intOr("turnNumber", 1),
            hasRolled = matchObj.boolOr("hasRolled", false),
            devPlayedThisTurn = matchObj.boolOr("devPlayedThisTurn", false),
            freeRoadsLeft = matchObj.intOr("freeRoadsLeft", 0),
            uiMode = uiMode,
            roads = roads,
            buildings = buildings,
            robberHex = decodedRobberHex,
            devDeck = devDeck,
            longestRoadOwner = (matchObj["longestRoadOwner"] as? Number)?.toInt(),
            largestArmyOwner = (matchObj["largestArmyOwner"] as? Number)?.toInt(),
            lastRoll = lastRoll,
            log = logEntries,
            eventTicker = matchObj.strOr("eventTicker", "Resumed saved match."),
            eventTickerGlyph = (matchObj["eventTickerGlyph"] as? String)?.let { enumValueOrNull<AncientGlyph>(it) },
            recentRolls = recentRolls,
            rollCounts = rollCounts,
            pendingModal = pendingModalFinal,
            ships = ships,
            pirateHex = (matchObj["pirateHex"] as? Number)?.toInt(),
            shipMovedThisTurn = matchObj.boolOr("shipMovedThisTurn", false),
            barbarianPosition = matchObj.intOr("barbarianPosition", 0),
            firstBarbarianAttackResolved = firstBarbarianAttackResolved,
            lastEventDie = (matchObj["lastEventDie"] as? String)?.let { enumValueOrNull<EventDieFace>(it) },
            lastRedDie = (matchObj["lastRedDie"] as? Number)?.toInt(),
            knights = knights,
            cityWalls = cityWalls,
            metropolises = metropolises,
            merchant = merchant,
            progressDecks = progressDecks,
            craneDiscountActive = matchObj.boolOr("craneDiscountActive", false),
            medicineDiscountActive = matchObj.boolOr("medicineDiscountActive", false),
            smithUpgradesLeft = matchObj.intOr("smithUpgradesLeft", 0),
            alchemistOverride = alchemistOverride,
            playMode = savedPlayMode,
            pendingHumanDiscards = pendingDiscards,
            pendingHumanGoldPicks = pendingGold,
            pendingHumanPillage = pendingPillage,
            pendingBarbarianDeckPicks = pendingBarbarianDeckPicks,
            pendingProgressCardDiscards = pendingProgressDiscards,
            activeHumanTradeOffer = activeHumanTradeOffer,
            tradersConfig = tradersConfig,
            harbormasterOwner = (matchObj["harbormasterOwner"] as? Number)?.toInt(),
            eventDeck = eventDeck,
            epidemicActiveThisRoll = matchObj.boolOr("epidemicActiveThisRoll", false),
            damagedRoads = damagedRoads,
            pendingEarthquakePlayers = pendingEarthquakePlayers,
            fishPool = fishPool,
            oldBootHolderId = (matchObj["oldBootHolderId"] as? Number)?.toInt(),
            freeShipsFishLeft = matchObj.intOr("freeShipsFishLeft", 0),
            turnTimerPreset = TurnTimerPreset.fromNameOrDefault(matchObj.strOr("turnTimerPreset", "OFF"), TurnTimerPreset.OFF),
            turnTimer = run {
                val ttObj = matchObj["turnTimer"] as? Map<String, Any?> ?: return@run TurnTimerState()
                val kind = ttObj.strOr("kind", "TURN").let { k ->
                    runCatching { TimerKind.valueOf(k) }.getOrDefault(TimerKind.TURN)
                }
                val targets = (ttObj["targetPlayerIds"] as? List<Any?>)
                    ?.mapNotNull { (it as? Number)?.toInt() }
                    ?.toSet()
                    ?: emptySet()
                TurnTimerState(
                    active = ttObj.boolOr("active", false),
                    kind = kind,
                    targetPlayerIds = targets,
                    remainingSec = ttObj.intOr("remainingSec", 0),
                    totalSec = ttObj.intOr("totalSec", 0),
                    paused = ttObj.boolOr("paused", false),
                    contextLabel = ttObj.strOr("contextLabel", ""),
                    lastBonusEventId = ttObj.longOr("lastBonusEventId", 0L),
                    lastBonusSec = ttObj.intOr("lastBonusSec", 0)
                )
            },
            playerMatchStats = (matchObj["playerMatchStats"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
                val pid = k.toIntOrNull() ?: return@mapNotNull null
                val sObj = v as? Map<String, Any?> ?: return@mapNotNull null
                pid to PlayerMatchStats(
                    resourcesHarvested = sObj.intOr("resourcesHarvested", 0),
                    commoditiesHarvested = sObj.intOr("commoditiesHarvested", 0),
                    robberBlockedCards = sObj.intOr("robberBlockedCards", 0),
                    cardsStolenByMe = sObj.intOr("cardsStolenByMe", 0),
                    cardsStolenFromMe = sObj.intOr("cardsStolenFromMe", 0),
                    cardsDiscardedOnSeven = sObj.intOr("cardsDiscardedOnSeven", 0),
                    tradesCompleted = sObj.intOr("tradesCompleted", 0),
                    robberMoves = sObj.intOr("robberMoves", 0),
                    devCardsPlayed = sObj.intOr("devCardsPlayed", 0)
                )
            }?.toMap() ?: emptyMap()
        )
    }

    fun writeJson(value: Any?): String = writeValue(value)

    fun parseJson(src: String): Any? = JsonParser(src).parseValue()

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? =
        runCatching { enumValueOf<T>(name) }.getOrNull()

    private fun Map<String, Any?>.strOr(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.intOr(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.longOr(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.boolOr(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private fun writeValue(value: Any?): String {
        val sb = StringBuilder()
        appendValue(sb, value)
        return sb.toString()
    }

    private fun appendValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Number -> sb.append(value.toString())
            is String -> appendString(sb, value)
            is List<*> -> {
                sb.append('[')
                value.forEachIndexed { i, item ->
                    if (i > 0) sb.append(',')
                    appendValue(sb, item)
                }
                sb.append(']')
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                value.forEach { (k, v) ->
                    if (!first) sb.append(',')
                    first = false
                    appendString(sb, k.toString())
                    sb.append(':')
                    appendValue(sb, v)
                }
                sb.append('}')
            }
            else -> appendString(sb, value.toString())
        }
    }

    private fun appendString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u%04x".format(ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected JSON char '${src[pos]}' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                } else {
                    error("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                } else {
                    error("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseString(): String {
            require(pos < src.length && src[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < src.length) { "Unterminated escape" }
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun parseLiteral(expected: String, result: Any?): Any? {
            require(src.startsWith(expected, pos)) { "Expected '$expected' at $pos" }
            pos += expected.length
            return result
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
