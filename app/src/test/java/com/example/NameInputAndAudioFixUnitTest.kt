package com.example

import com.example.audio.SoundSynthesizer
import com.example.model.PlayMode
import com.example.model.TokenColor
import com.example.network.LanProtocol
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class NameInputAndAudioFixUnitTest {

    @Test
    fun sanitizeNameDraft_allowsBlankAndSpacesWhileFilteringControlChars() {
        assertEquals("", LanProtocol.sanitizeNameDraft(""))
        assertEquals("Alex ", LanProtocol.sanitizeNameDraft("Alex "))
        assertEquals("Alex B", LanProtocol.sanitizeNameDraft("Alex\n\t B\u007F"))
        assertEquals("123456789012345678", LanProtocol.sanitizeNameDraft("123456789012345678999"))
    }

    @Test
    fun passAndPlay_deletingFinalCharacterKeepsFieldEmptyWithoutSnappingBack() {
        val vm = GameViewModel()
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        assertEquals("Player 1", vm.state.value.seatConfigs[0].name)

        // Simulate backspacing down to empty string
        vm.updateSeatName(0, "P")
        assertEquals("P", vm.state.value.seatConfigs[0].name)

        vm.updateSeatName(0, "")
        assertEquals("", vm.state.value.seatConfigs[0].name)

        // Typing a multi-word name preserves mid-input trailing space
        vm.updateSeatName(0, "Alex ")
        assertEquals("Alex ", vm.state.value.seatConfigs[0].name)

        vm.updateSeatName(0, "Alex B")
        assertEquals("Alex B", vm.state.value.seatConfigs[0].name)
    }

    @Test
    fun passAndPlay_blankSeatNameFallsBackGracefullyOnMatchStart() {
        val vm = GameViewModel()
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        vm.updateSeatName(0, "")
        vm.updateSeatName(1, "   ")
        assertEquals("", vm.state.value.seatConfigs[0].name)
        assertEquals("   ", vm.state.value.seatConfigs[1].name)

        vm.startNewMatch()
        assertEquals("Player 1", vm.state.value.players[0].name)
        assertEquals("Player 2", vm.state.value.players[1].name)
    }

    @Test
    fun lanIdentity_deletingFinalCharacterKeepsFieldEmptyWithoutSnappingBack() {
        val vm = GameViewModel()
        vm.setPlayMode(PlayMode.LAN_HOST)

        vm.updateLocalLanIdentity("P", TokenColor.RED)
        assertEquals("P", vm.state.value.lanState.localPlayerName)
        assertEquals("P", vm.state.value.seatConfigs[0].name)

        vm.updateLocalLanIdentity("", TokenColor.RED)
        assertEquals("", vm.state.value.lanState.localPlayerName)
        assertEquals("", vm.state.value.seatConfigs[0].name)

        vm.updateLocalLanIdentity("Sam ", TokenColor.RED)
        assertEquals("Sam ", vm.state.value.lanState.localPlayerName)
        assertEquals("Sam ", vm.state.value.seatConfigs[0].name)

        // Left blank before starting match -> defaults cleanly to Player 1
        vm.updateLocalLanIdentity("", TokenColor.RED)
        vm.startNewMatch()
        assertEquals("Player 1", vm.state.value.players[0].name)
    }

    @Test
    fun softLimitSample_isContinuousAndMonotonicWithNoCliffAtThreshold() {
        // Verify continuity and monotonicity across -50000..50000 (including old 24000 cliff & 22000 knee)
        var prev = SoundSynthesizer.softLimitSample(-50000f).toInt()
        for (x in -49999..50000) {
            val cur = SoundSynthesizer.softLimitSample(x.toFloat()).toInt()
            val delta = cur - prev
            assertTrue("Non-monotonic limiter jump at x=$x: prev=$prev cur=$cur", delta >= 0)
            assertTrue("Discontinuity cliff at x=$x: prev=$prev cur=$cur (delta=$delta)", delta <= 2)
            prev = cur
        }
        // Linear region below knee stays exact
        assertEquals(0.toShort(), SoundSynthesizer.softLimitSample(0f))
        assertEquals(20000.toShort(), SoundSynthesizer.softLimitSample(20000f))
        assertEquals((-20000).toShort(), SoundSynthesizer.softLimitSample(-20000f))
        // High input compresses smoothly below Short.MAX_VALUE without hard overflow
        val high = SoundSynthesizer.softLimitSample(80000f).toInt()
        assertTrue("High amplitude should compress cleanly: $high", high in 32000..Short.MAX_VALUE.toInt())
    }

    @Test
    fun allSynthesizedBuffers_startAndEndSmoothlyAtZeroWithNoEdgeClick() {
        val rng = Random(4242)
        val buffers = mapOf(
            "stoneButtonClick" to SoundSynthesizer.synthesizeStoneButtonClick(rng),
            "bronzeLatch" to SoundSynthesizer.synthesizeBronzeLatch(rng),
            "stoneLayerSlide" to SoundSynthesizer.synthesizeStoneLayerSlide(rng),
            "boardStoneGrind" to SoundSynthesizer.synthesizeBoardStoneGrind(rng),
            "modalOpen" to SoundSynthesizer.synthesizeModalSlide(opening = true, rng = rng),
            "modalClose" to SoundSynthesizer.synthesizeModalSlide(opening = false, rng = rng),
            "undo" to SoundSynthesizer.synthesizeUndo(rng),
            "turnEnd" to SoundSynthesizer.synthesizeTurnEnd(rng),
            "diceBoneTick" to SoundSynthesizer.synthesizeDiceBoneTick(rng),
            "diceSettle" to SoundSynthesizer.synthesizeDiceSettle(rng),
            "bronzeCoins2" to SoundSynthesizer.synthesizeBronzeCoins(coinCount = 2, rng = rng),
            "bronzeCoins3" to SoundSynthesizer.synthesizeBronzeCoins(coinCount = 3, rng = rng),
            "goldCoins" to SoundSynthesizer.synthesizeGoldCoins(rng),
            "tradeRejected" to SoundSynthesizer.synthesizeTradeRejected(rng),
            "incomingTradeKnock" to SoundSynthesizer.synthesizeIncomingTradeKnock(rng),
            "devCardScroll" to SoundSynthesizer.synthesizeDevCardScroll(rng),
            "discardFan" to SoundSynthesizer.synthesizeDiscardFan(rng),
            "yourTurnCue" to SoundSynthesizer.synthesizeYourTurnCue(rng),
            "buildRoad" to SoundSynthesizer.synthesizeBuildRoad(rng),
            "buildSettlement" to SoundSynthesizer.synthesizeBuildSettlement(rng),
            "buildCity" to SoundSynthesizer.synthesizeBuildCity(rng),
            "buildShip" to SoundSynthesizer.synthesizeBuildShip(rng),
            "moveShip" to SoundSynthesizer.synthesizeMoveShip(rng),
            "knightAction" to SoundSynthesizer.synthesizeKnightAction(rng),
            "knightFlip" to SoundSynthesizer.synthesizeKnightFlip(rng),
            "cityImprovementFlip" to SoundSynthesizer.synthesizeCityImprovementFlip(rng),
            "barbarianAdvance" to SoundSynthesizer.synthesizeBarbarianAdvance(rng),
            "robberSlam" to SoundSynthesizer.synthesizeRobberSlam(rng),
            "stolenBad" to SoundSynthesizer.synthesizeStolenBad(rng),
            "startMatch" to SoundSynthesizer.synthesizeStartMatch(rng),
            "barbarianHorn" to SoundSynthesizer.synthesizeBarbarianHorn(rng),
            "awardClaim" to SoundSynthesizer.synthesizeAwardClaim(rng),
            "victory" to SoundSynthesizer.synthesizeVictory(rng)
        )

        buffers.forEach { (name, pcm) ->
            assertEquals("$name must start at 0", 0.toShort(), pcm.first())
            assertEquals("$name must end at 0", 0.toShort(), pcm.last())
            val tailWindow = pcm.takeLast(8).maxOf { abs(it.toInt()) }
            assertTrue("$name has abrupt non-zero tail ($tailWindow)", tailWindow <= 150)
        }
    }
}
