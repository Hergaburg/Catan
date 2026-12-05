package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.AiStrategyEngine
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.RivalPersonaAiEngine
import com.example.model.AiDifficulty
import com.example.model.BoardMode
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Hexbound", appName)
    }

    @Test
    fun `local deterministic ai picks legal setup vertex and robber target offline`() {
        val board = BoardGenerator.generateBoard(BoardMode.BALANCED.toConfig())
        val validVertices = CatanRulesEngine.getValidSettlementVertices(
            pid = 1,
            isSetup = true,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap()
        )
        assertTrue(validVertices.isNotEmpty())

        val pickedVertex = AiStrategyEngine.chooseSettlementVertex(
            aiId = 1,
            validVertices = validVertices,
            isSetup = true,
            difficulty = AiDifficulty.HARD,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap()
        )
        assertTrue(pickedVertex in validVertices)

        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Astrid", isHuman = false)
        )
        val robberHex = AiStrategyEngine.chooseRobberHex(
            aiId = 1,
            robberHex = board.desertHexId,
            vpTarget = 10,
            difficulty = AiDifficulty.HARD,
            board = board,
            buildings = emptyMap(),
            players = players,
            longestRoadOwner = null,
            largestArmyOwner = null
        )
        assertTrue(robberHex != board.desertHexId)
        assertTrue(board.hexes.any { it.id == robberHex })
    }

    @Test
    fun `local deterministic table trade engine enforces rival resource availability`() {
        val human = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.BRICK to 2,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 1,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        val rivalWithoutOre = PlayerState(
            id = 1,
            name = "Astrid",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        val round = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = mapOf(ResourceType.BRICK to 1),
            playerRequests = mapOf(ResourceType.ORE to 1),
            vpTarget = 10,
            players = listOf(human, rivalWithoutOre),
            buildings = emptyMap(),
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MEDIUM
        )
        assertEquals(1, round.responses.size)
        // Rival 1 holds zero ORE, so they cannot ACCEPT an offer asking for ORE
        assertTrue(round.responses.first().decision != RivalTradeDecision.ACCEPT)
    }
}
