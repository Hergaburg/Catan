package com.example.domain

import com.example.model.ActiveModal
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.HumanTradeDecision
import com.example.model.PlayMode
import com.example.model.TimerKind
import com.example.model.TurnTimerPreset
import com.example.model.UiMode
import com.example.viewmodel.AppUiState

/**
 * Describes which multiplayer human decision is currently on the clock.
 */
data class ActiveTimerDescriptor(
    val key: String,
    val kind: TimerKind,
    val targetPlayerIds: Set<Int>,
    val totalSec: Int,
    val paused: Boolean,
    val contextLabel: String,
    val isResumableTurnKey: Boolean = false
)

/**
 * Pure, deterministic rules for dynamic multiplayer human timers:
 * - Scales turn duration by preset and expansion (Cities & Knights adds extra time).
 * - Uses shorter clocks for trade responses and single-choice interrupt prompts.
 * - Pauses clocks during Pass & Play device handoffs and brief animations.
 */
object TurnTimerRules {

    const val MIN_RESUME_FLOOR_SEC = 10

    fun durationFor(
        preset: TurnTimerPreset,
        expansionMode: ExpansionMode,
        kind: TimerKind
    ): Int {
        if (!preset.isEnabled) return 0
        return when (kind) {
            TimerKind.TURN -> preset.baseTurnSec + if (expansionMode.hasCitiesAndKnights) preset.ckBonusTurnSec else 0
            TimerKind.SETUP -> preset.setupPlacementSec
            TimerKind.TRADE -> preset.tradeResponseSec
            TimerKind.DECISION -> preset.quickDecisionSec
        }
    }

    fun applyActionBonus(
        remainingSec: Int,
        totalSec: Int,
        preset: TurnTimerPreset
    ): Int {
        if (!preset.isEnabled || totalSec <= 0) return remainingSec
        return (remainingSec + preset.actionBonusSec).coerceAtMost(totalSec)
    }

    fun resolveDescriptor(state: AppUiState): ActiveTimerDescriptor? {
        val preset = state.turnTimerPreset
        if (!preset.isEnabled) return null
        if (!state.isInGame || state.phase == GamePhase.GAMEOVER) return null
        if (state.playMode == PlayMode.SOLO) return null
        if (state.activeModal is ActiveModal.Victory) return null

        val expansion = state.board.expansionMode
        val paused = state.handoffCurtain != null ||
            state.diceOverlay != null ||
            state.robberInFlight ||
            state.pirateInFlight ||
            state.activeEventOverlay != null

        // 1. Multi-human interrupt prompts (pause the active player's turn clock)
        if (state.pendingHumanDiscards.isNotEmpty()) {
            val targets = state.pendingHumanDiscards.keys.filter { isHumanSeat(state, it) }.toSet()
            if (targets.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "discard:${state.turnNumber}:${targets.sorted()}",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = targets,
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Discard"
                )
            }
        }
        if (state.pendingHumanGoldPicks.isNotEmpty()) {
            val targets = state.pendingHumanGoldPicks.keys.filter { isHumanSeat(state, it) }.toSet()
            if (targets.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "gold:${state.turnNumber}:${targets.sorted()}",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = targets,
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Gold Pick"
                )
            }
        }
        if (state.pendingHumanPillage.isNotEmpty()) {
            val targets = state.pendingHumanPillage.keys.filter { isHumanSeat(state, it) }.toSet()
            if (targets.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "pillage:${state.turnNumber}:${targets.sorted()}",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = targets,
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Pillage"
                )
            }
        }
        if (state.pendingBarbarianDeckPicks.isNotEmpty()) {
            val targets = state.pendingBarbarianDeckPicks.keys.filter { isHumanSeat(state, it) }.toSet()
            if (targets.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "barb_deck:${state.turnNumber}:${targets.sorted()}",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = targets,
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Defender"
                )
            }
        }
        if (state.pendingProgressCardDiscards.isNotEmpty()) {
            val targets = state.pendingProgressCardDiscards.keys.filter { isHumanSeat(state, it) }.toSet()
            if (targets.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "prog_discard:${state.turnNumber}:${targets.sorted()}",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = targets,
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Card Limit"
                )
            }
        }
        if (state.pendingEarthquakePlayers.isNotEmpty()) {
            val firstPid = state.pendingEarthquakePlayers.first()
            if (isHumanSeat(state, firstPid)) {
                return ActiveTimerDescriptor(
                    key = "earthquake:${state.turnNumber}:$firstPid",
                    kind = TimerKind.DECISION,
                    targetPlayerIds = setOf(firstPid),
                    totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                    paused = paused,
                    contextLabel = "Earthquake"
                )
            }
        }

        // 2. Active human trade offer waiting on responders (pauses active player's turn clock)
        val tradeOffer = state.activeHumanTradeOffer
        if (tradeOffer != null) {
            val pendingResponders = tradeOffer.responses
                .filter { (pid, decision) ->
                    decision == HumanTradeDecision.PENDING && isHumanSeat(state, pid)
                }
                .keys
            if (pendingResponders.isNotEmpty()) {
                return ActiveTimerDescriptor(
                    key = "trade:${tradeOffer.id}",
                    kind = TimerKind.TRADE,
                    targetPlayerIds = pendingResponders,
                    totalSec = durationFor(preset, expansion, TimerKind.TRADE),
                    paused = paused,
                    contextLabel = "Trade"
                )
            }
        }

        // 3. Active turn player must be human for Setup, single-player prompts, or main Turn
        val activePid = state.currentPlayer
        if (!isHumanSeat(state, activePid)) return null

        // Single-player mandatory interrupt modals or board prompts
        val promptLabel = singlePlayerPromptLabel(state)
        if (promptLabel != null) {
            val promptTag = state.activeModal?.let { it::class.simpleName } ?: state.uiMode.name
            return ActiveTimerDescriptor(
                key = "prompt:${state.turnNumber}:$activePid:$promptTag",
                kind = TimerKind.DECISION,
                targetPlayerIds = setOf(activePid),
                totalSec = durationFor(preset, expansion, TimerKind.DECISION),
                paused = paused,
                contextLabel = promptLabel
            )
        }

        // Setup placement phase
        if (state.phase == GamePhase.SETUP) {
            return ActiveTimerDescriptor(
                key = "setup:${state.setupIdx}:$activePid",
                kind = TimerKind.SETUP,
                targetPlayerIds = setOf(activePid),
                totalSec = durationFor(preset, expansion, TimerKind.SETUP),
                paused = paused,
                contextLabel = "Setup",
                isResumableTurnKey = true
            )
        }

        // Main turn phase (if busy with AI/dice resolution, pause rather than expire)
        return ActiveTimerDescriptor(
            key = "turn:${state.turnNumber}:$activePid",
            kind = TimerKind.TURN,
            targetPlayerIds = setOf(activePid),
            totalSec = durationFor(preset, expansion, TimerKind.TURN),
            paused = paused || state.busy,
            contextLabel = "Turn",
            isResumableTurnKey = true
        )
    }

    private fun isHumanSeat(state: AppUiState, pid: Int): Boolean =
        state.players.getOrNull(pid)?.isHuman == true

    private fun singlePlayerPromptLabel(state: AppUiState): String? {
        when (state.activeModal) {
            is ActiveModal.DiscardSeven -> return "Discard"
            is ActiveModal.StealPicker -> return "Steal"
            is ActiveModal.GoldPicker -> return "Gold Pick"
            is ActiveModal.BarbarianPillage -> return "Pillage"
            is ActiveModal.BarbarianRewardDeckPicker -> return "Defender"
            is ActiveModal.ProgressCardOverflow -> return "Card Limit"
            is ActiveModal.FishStealPicker -> return "Steal"
            is ActiveModal.FishFreeRoadOrShipPicker -> return "Free Route"
            is ActiveModal.FishProgressDeckPicker -> return "Progress Deck"
            is ActiveModal.YearOfPlenty -> return "Year of Plenty"
            is ActiveModal.Monopoly -> return "Monopoly"
            is ActiveModal.ResourceMonopoly -> return "Monopoly"
            is ActiveModal.TradeMonopoly -> return "Trade Monop."
            is ActiveModal.SpyPicker -> return "Spy"
            is ActiveModal.MasterMerchantPicker -> return "Merchant"
            is ActiveModal.CommercialHarborPicker -> return "Harbor"
            is ActiveModal.AlchemistDice -> return "Alchemist"
            else -> Unit
        }
        return when (state.uiMode) {
            UiMode.MOVE_ROBBER -> "Move Robber"
            UiMode.MOVE_ROBBER_OR_PIRATE -> "Robber/Pirate"
            UiMode.EARTHQUAKE_DAMAGE_ROAD -> "Earthquake"
            UiMode.FREE_ROAD, UiMode.FREE_SHIP_FISH -> "Free Route"
            UiMode.PLACE_MERCHANT -> "Merchant"
            UiMode.INVENTOR_PICK_HEX_1, UiMode.INVENTOR_PICK_HEX_2 -> "Inventor"
            UiMode.DESERTER_PICK_KNIGHT -> "Deserter"
            UiMode.DIPLOMAT_REMOVE_ROAD -> "Diplomat"
            UiMode.INTRIGUE_REMOVE_KNIGHT -> "Intrigue"
            else -> null
        }
    }
}
