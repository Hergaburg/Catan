package com.example

import com.example.data.LocalSaveStore
import com.example.domain.BoardGenerator
import com.example.domain.TurnTimerRules
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.BoardMode
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.HumanTradeDecision
import com.example.model.HumanTradeOffer
import com.example.model.PlayMode
import com.example.model.ResourceType
import com.example.model.SeafarersScenario
import com.example.model.TimerKind
import com.example.model.TurnTimerPreset
import com.example.model.UiMode
import com.example.model.defaultSeatConfigs
import com.example.network.LanLobbySnapshot
import com.example.network.LanProtocol
import com.example.viewmodel.GameViewModel
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnTimerUnitTest {

    @Test
    fun durationScalesByPresetExpansionAndDecisionKind() {
        // Base Game Normal
        assertEquals(75, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.BASE, TimerKind.TURN))
        assertEquals(50, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.BASE, TimerKind.SETUP))
        assertEquals(20, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.BASE, TimerKind.TRADE))
        assertEquals(25, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.BASE, TimerKind.DECISION))

        // Cities & Knights adds extra turn time automatically
        assertEquals(95, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.CITIES_AND_KNIGHTS, TimerKind.TURN))
        assertEquals(95, TurnTimerRules.durationFor(TurnTimerPreset.NORMAL, ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, TimerKind.TURN))

        // Fast & Relaxed presets
        assertEquals(45, TurnTimerRules.durationFor(TurnTimerPreset.FAST, ExpansionMode.BASE, TimerKind.TURN))
        assertEquals(60, TurnTimerRules.durationFor(TurnTimerPreset.FAST, ExpansionMode.CITIES_AND_KNIGHTS, TimerKind.TURN))
        assertEquals(15, TurnTimerRules.durationFor(TurnTimerPreset.FAST, ExpansionMode.BASE, TimerKind.TRADE))
        assertEquals(110, TurnTimerRules.durationFor(TurnTimerPreset.RELAXED, ExpansionMode.BASE, TimerKind.TURN))
        assertEquals(140, TurnTimerRules.durationFor(TurnTimerPreset.RELAXED, ExpansionMode.CITIES_AND_KNIGHTS, TimerKind.TURN))

        // Off disables clocks
        assertEquals(0, TurnTimerRules.durationFor(TurnTimerPreset.OFF, ExpansionMode.BASE, TimerKind.TURN))
    }

    @Test
    fun actionBonusExtendsClockUpToCap() {
        assertEquals(50, TurnTimerRules.applyActionBonus(40, 75, TurnTimerPreset.NORMAL))
        assertEquals(75, TurnTimerRules.applyActionBonus(70, 75, TurnTimerPreset.NORMAL))
        assertEquals(38, TurnTimerRules.applyActionBonus(30, 45, TurnTimerPreset.FAST))
        assertEquals(40, TurnTimerRules.applyActionBonus(40, 75, TurnTimerPreset.OFF))
    }

    @Test
    fun defaultPresetSwitchesCleanlyPerPlayMode_andRespectsExplicitUserChoice() {
        val vm = GameViewModel()
        assertEquals(TurnTimerPreset.OFF, vm.state.value.turnTimerPreset)

        vm.setPlayMode(PlayMode.LAN_HOST)
        assertEquals(TurnTimerPreset.NORMAL, vm.state.value.turnTimerPreset)

        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        assertEquals(TurnTimerPreset.OFF, vm.state.value.turnTimerPreset)

        // Explicit user choice sticks across mode switches
        vm.setTurnTimerPreset(TurnTimerPreset.FAST)
        assertEquals(TurnTimerPreset.FAST, vm.state.value.turnTimerPreset)

        vm.setPlayMode(PlayMode.LAN_HOST)
        assertEquals(TurnTimerPreset.FAST, vm.state.value.turnTimerPreset)
    }

    @Test
    fun setupTimeout_autoPlacesSettlementAndRoadWithoutStalling() {
        val vm = GameViewModel()
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        vm.setTurnTimerPreset(TurnTimerPreset.FAST)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        vm.syncTurnTimerNow()
        val initial = vm.state.value
        assertEquals(GamePhase.SETUP, initial.phase)
        assertEquals(UiMode.SETUP_SETTLEMENT, initial.uiMode)
        assertTrue(initial.turnTimer.active)
        assertTrue("Timer should pause while Pass & Play handoff curtain is shown", initial.turnTimer.paused)
        assertEquals(TimerKind.SETUP, initial.turnTimer.kind)
        assertEquals(35, initial.turnTimer.totalSec)
        assertEquals(setOf(0), initial.turnTimer.targetPlayerIds)

        // Player 1 takes the device and dismisses the privacy curtain -> timer unpauses
        vm.dismissHandoffCurtain()
        vm.syncTurnTimerNow()
        assertFalse("Timer should resume once handoff curtain is dismissed", vm.state.value.turnTimer.paused)

        // First timeout auto-places settlement and moves to SETUP_ROAD
        vm.handleTurnTimerExpired()
        val afterSettlement = vm.state.value
        assertEquals(1, afterSettlement.buildings.size)
        assertEquals(UiMode.SETUP_ROAD, afterSettlement.uiMode)

        // Second timeout auto-places road and advances setup to next seat
        vm.handleTurnTimerExpired()
        val afterRoad = vm.state.value
        assertEquals(1, afterRoad.roads.size)
        assertEquals(1, afterRoad.setupIdx)
    }

    @Test
    fun tradeOfferTimeout_declinesPendingHumanResponderAndResumesMainTurnClock() {
        val vm = GameViewModel()
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        vm.setTurnTimerPreset(TurnTimerPreset.NORMAL)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        // Place a clean state in GamePhase.PLAY where Player 0 has rolled and sends a trade offer to Player 1
        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>

        stateFlow.value = stateFlow.value.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            viewingPlayerId = 0,
            handoffCurtain = null,
            hasRolled = true,
            uiMode = UiMode.IDLE,
            busy = false
        )
        vm.syncTurnTimerNow()
        assertEquals(TimerKind.TURN, vm.state.value.turnTimer.kind)
        assertEquals(75, vm.state.value.turnTimer.remainingSec)

        // Simulate 33s elapsed on Player 0's turn (42s left)
        stateFlow.value = stateFlow.value.copy(
            turnTimer = stateFlow.value.turnTimer.copy(remainingSec = 42)
        )

        // Player 0 opens a trade offer to Player 1 -> Trade timer takes over (20s for Player 1)
        val offer = HumanTradeOffer(
            id = 99,
            proposerId = 0,
            give = mapOf(ResourceType.LUMBER to 1),
            want = mapOf(ResourceType.BRICK to 1),
            targetPlayerIds = listOf(1),
            responses = mapOf(1 to HumanTradeDecision.PENDING)
        )
        stateFlow.value = stateFlow.value.copy(activeHumanTradeOffer = offer)
        vm.syncTurnTimerNow()
        assertEquals(TimerKind.TRADE, vm.state.value.turnTimer.kind)
        assertEquals(20, vm.state.value.turnTimer.totalSec)
        assertEquals(setOf(1), vm.state.value.turnTimer.targetPlayerIds)

        // Trade timer expires -> Player 1 is auto-declined
        vm.handleTurnTimerExpired()
        val declinedOffer = vm.state.value.activeHumanTradeOffer
        if (declinedOffer != null) {
            assertEquals(HumanTradeDecision.DECLINED, declinedOffer.responses[1])
        }

        // Sync timer -> Player 0's main turn resumes at the preserved 42s (not reset to 75s)
        vm.syncTurnTimerNow()
        assertEquals(TimerKind.TURN, vm.state.value.turnTimer.kind)
        assertEquals(42, vm.state.value.turnTimer.remainingSec)
        assertEquals(setOf(0), vm.state.value.turnTimer.targetPlayerIds)
    }

    @Test
    fun saveLoadAndLanLobby_preserveTurnTimerPreset() {
        val tempDir = Files.createTempDirectory("catan_timer_save_test").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setPlayMode(PlayMode.PASS_AND_PLAY)
            vm1.setTurnTimerPreset(TurnTimerPreset.FAST)
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            vm1.syncTurnTimerNow()

            assertTrue(vm1.saveGameToSlot("timer_slot", "Timed P&P"))
            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.loadSavedGame("timer_slot"))
            assertEquals(TurnTimerPreset.FAST, vm2.state.value.turnTimerPreset)
            assertFalse(vm2.state.value.playMode == PlayMode.SOLO)

            // Verify LAN lobby round-trip preserves Relaxed timer preset
            val board = BoardGenerator.generateBoard(BoardMode.BALANCED.toConfig())
            val lobby = LanLobbySnapshot(
                hostName = "Host",
                expansionMode = ExpansionMode.CITIES_AND_KNIGHTS,
                seafarersScenario = SeafarersScenario.NEW_SHORES,
                playerCount = 4,
                vpTarget = 13,
                aiDifficulty = AiDifficulty.HARD,
                aiSpeed = AiSpeed.FAST,
                randomizerConfig = BoardMode.BALANCED.toConfig(),
                seats = defaultSeatConfigs(4, PlayMode.LAN_HOST),
                previewBoard = board,
                turnTimerPreset = TurnTimerPreset.RELAXED
            )
            val encoded = LanProtocol.encodeLobbyState(lobby)
            val envelope = LanProtocol.parseEnvelope(encoded)
            @Suppress("UNCHECKED_CAST")
            val decoded = LanProtocol.decodeLobbyMap(envelope?.get("lobby") as? Map<String, Any?>)
            assertNotNull(decoded)
            assertEquals(TurnTimerPreset.RELAXED, decoded!!.turnTimerPreset)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
