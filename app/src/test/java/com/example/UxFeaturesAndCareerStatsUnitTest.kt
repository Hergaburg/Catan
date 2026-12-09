package com.example

import com.example.data.LocalCareerStatsStore
import com.example.data.LocalSaveStore
import com.example.domain.CatanRulesEngine
import com.example.model.BoardInspectTarget
import com.example.model.GamePhase
import com.example.model.PlayerMatchStats
import com.example.model.UiMode
import com.example.ui.components.computeMatchAwardHighlights
import com.example.ui.components.computeVertexPipSum
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class UxFeaturesAndCareerStatsUnitTest {

    @Test
    fun localCareerStatsStore_recordsStreaksFastestWinHistoryAndPersistsToDisk() {
        val dir = Files.createTempDirectory("catan_career_test").toFile()
        try {
            val store = LocalCareerStatsStore(dir)
            val empty = store.load()
            assertEquals(0, empty.matchesPlayed)
            assertEquals(0, empty.winRatePercent)
            assertNull(empty.fastestWinTurns)

            store.recordMatch(
                won = true,
                winnerName = "You",
                localVp = 10,
                vpTarget = 10,
                turns = 28,
                expansionName = "Classic",
                playerCount = 4,
                difficultyName = "Medium",
                resourcesHarvested = 45,
                tradesCompleted = 6,
                robberSteals = 2,
                heldLongestRoad = true,
                heldLargestArmy = false,
                nowMillis = 1000L
            )
            store.recordMatch(
                won = true,
                winnerName = "You",
                localVp = 12,
                vpTarget = 12,
                turns = 21,
                expansionName = "Seafarers",
                playerCount = 4,
                difficultyName = "Hard",
                resourcesHarvested = 60,
                tradesCompleted = 9,
                robberSteals = 4,
                heldLongestRoad = false,
                heldLargestArmy = true,
                nowMillis = 2000L
            )
            val afterLoss = store.recordMatch(
                won = false,
                winnerName = "Lord Gareth",
                localVp = 8,
                vpTarget = 10,
                turns = 19,
                expansionName = "Classic",
                playerCount = 4,
                difficultyName = "Hard",
                resourcesHarvested = 30,
                tradesCompleted = 3,
                robberSteals = 1,
                heldLongestRoad = false,
                heldLargestArmy = false,
                nowMillis = 3000L
            )

            // Reload from a fresh store instance pointed at the same directory
            val reloaded = LocalCareerStatsStore(dir).load()
            assertEquals(afterLoss, reloaded)
            assertEquals(3, reloaded.matchesPlayed)
            assertEquals(2, reloaded.matchesWon)
            assertEquals(67, reloaded.winRatePercent)
            assertEquals(0, reloaded.currentWinStreak)
            assertEquals(2, reloaded.bestWinStreak)
            assertEquals(21, reloaded.fastestWinTurns)
            assertEquals(12, reloaded.highestVpInMatch)
            assertEquals(135, reloaded.totalResourcesHarvested)
            assertEquals(18, reloaded.totalTradesCompleted)
            assertEquals(7, reloaded.totalRobberSteals)
            assertEquals(1, reloaded.longestRoadAwards)
            assertEquals(1, reloaded.largestArmyAwards)
            assertEquals(1, reloaded.winsByExpansion["Classic"])
            assertEquals(1, reloaded.winsByExpansion["Seafarers"])
            assertEquals(3, reloaded.recentMatches.size)
            assertEquals("Lord Gareth", reloaded.recentMatches.first().winnerName)

            val cleared = store.reset()
            assertEquals(0, cleared.matchesPlayed)
            assertEquals(0, LocalCareerStatsStore(dir).load().matchesPlayed)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun setupSettlementInteractive_usesTwoStepPreviewThenConfirm() {
        val vm = GameViewModel()
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val initial = vm.state.value
        assertEquals(GamePhase.SETUP, initial.phase)
        assertEquals(UiMode.SETUP_SETTLEMENT, initial.uiMode)

        val validVertices = CatanRulesEngine.getValidSettlementVertices(
            board = initial.board,
            buildings = initial.buildings,
            roads = initial.roads,
            pid = 0,
            isSetup = true
        )
        assertTrue("Expected valid setup vertices", validVertices.isNotEmpty())
        val firstVid = validVertices.first()
        val pipSum = computeVertexPipSum(initial, firstVid)
        assertTrue("Pip sum should be non-negative", pipSum >= 0)

        // First interactive tap selects preview without placing yet
        vm.onBoardVertexTapInteractive(firstVid)
        assertEquals(firstVid, vm.state.value.previewedVertexId)
        assertFalse("Building should not be placed until confirmed", vm.state.value.buildings.containsKey(firstVid))

        // Clearing preview removes selection
        vm.clearVertexPreview()
        assertNull(vm.state.value.previewedVertexId)

        // Tap once to preview, then confirm via button
        vm.onBoardVertexTapInteractive(firstVid)
        assertEquals(firstVid, vm.state.value.previewedVertexId)
        vm.confirmPreviewedVertex()
        assertNull(vm.state.value.previewedVertexId)
        assertTrue("Building should be placed after confirm", vm.state.value.buildings.containsKey(firstVid))
        assertEquals(UiMode.SETUP_ROAD, vm.state.value.uiMode)
    }

    @Test
    fun boardInspectionAndPlayerSpotlight_toggleAndMutuallyExcludeCleanly() {
        val vm = GameViewModel()
        // AI seat 1 goes first -> human seat 0 is in UiMode.IDLE for board inspection
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(1, 2, 3, 0))
        val board = vm.state.value.board
        val hexId = board.hexes.first().id
        val harborEdgeId = board.harbors.first().edgeId

        vm.inspectHex(hexId)
        assertEquals(BoardInspectTarget.Hex(hexId), vm.state.value.inspectTarget)
        assertNull(vm.state.value.spotlightPlayerId)

        // Tapping same hex again clears inspection
        vm.inspectHex(hexId)
        assertNull(vm.state.value.inspectTarget)

        // Harbor inspection works and spotlight clears inspectTarget
        vm.inspectHarbor(harborEdgeId)
        assertEquals(BoardInspectTarget.Harbor(harborEdgeId), vm.state.value.inspectTarget)

        vm.togglePlayerSpotlight(1)
        assertEquals(1, vm.state.value.spotlightPlayerId)
        assertNull(vm.state.value.inspectTarget)

        // Tapping same player again clears spotlight
        vm.togglePlayerSpotlight(1)
        assertNull(vm.state.value.spotlightPlayerId)
    }

    @Test
    fun saveLoadRoundTrip_preservesPlayerMatchStats() {
        val dir = Files.createTempDirectory("catan_save_stats_test").toFile()
        try {
            val vm = GameViewModel()
            vm.attachSaveStore(dir)
            vm.startNewMatch()

            // Save slot 1, then verify LocalSaveStore load preserves playerMatchStats map
            vm.saveGameToSlot(LocalSaveStore.MANUAL_SLOTS.first().first, "Slot 1")
            val loadedPayload = LocalSaveStore(dir).load(LocalSaveStore.MANUAL_SLOTS.first().first)
            assertNotNull(loadedPayload)
            assertEquals(vm.state.value.playerMatchStats, loadedPayload!!.playerMatchStats)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun computeMatchAwardHighlights_identifiesHarvesterTraderBanditAndTarget() {
        val vm = GameViewModel()
        vm.startNewMatch()
        val base = vm.state.value
        val customStats = mapOf(
            0 to PlayerMatchStats(
                resourcesHarvested = 34,
                tradesCompleted = 2,
                cardsStolenByMe = 1,
                robberMoves = 1,
                cardsDiscardedOnSeven = 0,
                robberBlockedCards = 2,
                cardsStolenFromMe = 1
            ),
            1 to PlayerMatchStats(
                resourcesHarvested = 18,
                tradesCompleted = 7,
                cardsStolenByMe = 0,
                robberMoves = 0,
                cardsDiscardedOnSeven = 0,
                robberBlockedCards = 0,
                cardsStolenFromMe = 0
            ),
            2 to PlayerMatchStats(
                resourcesHarvested = 12,
                tradesCompleted = 1,
                cardsStolenByMe = 4,
                robberMoves = 5,
                cardsDiscardedOnSeven = 0,
                robberBlockedCards = 0,
                cardsStolenFromMe = 0
            ),
            3 to PlayerMatchStats(
                resourcesHarvested = 15,
                tradesCompleted = 0,
                cardsStolenByMe = 0,
                robberMoves = 0,
                cardsDiscardedOnSeven = 6,
                robberBlockedCards = 5,
                cardsStolenFromMe = 3
            )
        )
        val awards = computeMatchAwardHighlights(base.copy(playerMatchStats = customStats))
        assertEquals(4, awards.size)
        assertEquals("Master Harvester", awards[0].title)
        assertEquals(0, awards[0].winnerId)
        assertEquals("Savvy Merchant", awards[1].title)
        assertEquals(1, awards[1].winnerId)
        assertEquals("Robber's Target", awards[2].title)
        assertEquals(3, awards[2].winnerId)
        assertEquals("Shadow Bandit", awards[3].title)
        assertEquals(2, awards[3].winnerId)
    }
}
