package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.GeminiRobberDecision
import com.example.domain.GeminiTacticalAdvisor
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        assertEquals("Catan", appName)
    }

    @Test
    fun `gemini setup json parser accepts legal candidate and rejects out of bounds`() {
        val valid = GeminiTacticalAdvisor.parseSetupDecisionJson(
            jsonStr = """{"vertexId": 14, "preferShip": true}""",
            validCandidates = setOf(5, 14, 22)
        )
        assertNotNull(valid)
        assertEquals(14, valid?.vertexId)
        assertTrue(valid?.preferShip == true)

        val invalid = GeminiTacticalAdvisor.parseSetupDecisionJson(
            jsonStr = """{"vertexId": 99, "preferShip": false}""",
            validCandidates = setOf(5, 14, 22)
        )
        assertNull(invalid)
    }

    @Test
    fun `gemini robber json parser handles victim and minus one cleanly`() {
        val withVictim = GeminiTacticalAdvisor.parseRobberDecisionJson(
            jsonStr = """{"movePirate": false, "hexId": 7, "victimId": 2}"""
        ) { hexId, movePirate, victimId ->
            if (hexId == 7) GeminiRobberDecision(movePirate, hexId, victimId) else null
        }
        assertNotNull(withVictim)
        assertFalse(withVictim?.movePirate == true)
        assertEquals(7, withVictim?.hexId)
        assertEquals(2, withVictim?.victimId)

        val noVictim = GeminiTacticalAdvisor.parseRobberDecisionJson(
            jsonStr = """{"movePirate": true, "hexId": 12, "victimId": -1}"""
        ) { hexId, movePirate, victimId ->
            if (hexId == 12) GeminiRobberDecision(movePirate, hexId, victimId) else null
        }
        assertNotNull(noVictim)
        assertTrue(noVictim?.movePirate == true)
        assertNull(noVictim?.victimId)
    }

    @Test
    fun `gemini trade batch parser enforces affordability on accept and counter`() {
        val human = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.BRICK to 2,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 1,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        val rivalCanAccept = PlayerState(
            id = 1,
            name = "Astrid",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 2
            )
        )
        val rivalCannotAccept = PlayerState(
            id = 2,
            name = "Bjorn",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )

        val json = """
            {
              "decisions": [
                {"rivalId": 1, "decision": "ACCEPT", "askFromHuman": "NONE", "giveToHuman": "NONE"},
                {"rivalId": 2, "decision": "ACCEPT", "askFromHuman": "NONE", "giveToHuman": "NONE"}
              ]
            }
        """.trimIndent()

        val parsed = GeminiTacticalAdvisor.parseTradeBatchJson(
            jsonStr = json,
            human = human,
            aiRivals = listOf(rivalCanAccept, rivalCannotAccept),
            playerGives = mapOf(ResourceType.BRICK to 1),
            playerRequests = mapOf(ResourceType.ORE to 1)
        )
        assertNotNull(parsed)
        assertEquals(RivalTradeDecision.ACCEPT, parsed?.get(1)?.decision)
        // Rival 2 has no ORE, so illegal ACCEPT must be downgraded to REJECT
        assertEquals(RivalTradeDecision.REJECT, parsed?.get(2)?.decision)

        // Hidden-hand counter: Rival 1 can legally ask human for GRAIN (even though human has 0)
        // as long as Rival 1 owns ORE; Rival 2 cannot counter offering ORE it does not hold.
        val counterJson = """
            {
              "decisions": [
                {"rivalId": 1, "decision": "COUNTER", "askFromHuman": "GRAIN", "giveToHuman": "ORE"},
                {"rivalId": 2, "decision": "COUNTER", "askFromHuman": "WOOL", "giveToHuman": "ORE"}
              ]
            }
        """.trimIndent()
        val parsedCounter = GeminiTacticalAdvisor.parseTradeBatchJson(
            jsonStr = counterJson,
            human = human,
            aiRivals = listOf(rivalCanAccept, rivalCannotAccept),
            playerGives = mapOf(ResourceType.BRICK to 1),
            playerRequests = mapOf(ResourceType.ORE to 1)
        )
        assertEquals(RivalTradeDecision.COUNTER, parsedCounter?.get(1)?.decision)
        assertEquals(mapOf(ResourceType.GRAIN to 1), parsedCounter?.get(1)?.counterPlayerGives)
        assertEquals(mapOf(ResourceType.ORE to 1), parsedCounter?.get(1)?.counterPlayerReceives)
        // Rival 2 has 0 ORE so its counter offering ORE must be coerced to REJECT
        assertEquals(RivalTradeDecision.REJECT, parsedCounter?.get(2)?.decision)
    }

    @Test
    fun `gemini turn action parser validates action codes and resources`() {
        val valid = GeminiTacticalAdvisor.parseTurnActionJson(
            jsonStr = """{"actionCode": "PLAY_YOP", "resource1": "ORE", "resource2": "GRAIN"}""",
            validCodes = setOf("PLAY_YOP", "HOLD_DEV")
        )
        assertNotNull(valid)
        assertEquals("PLAY_YOP", valid?.actionCode)
        assertEquals(ResourceType.ORE, valid?.resource1)
        assertEquals(ResourceType.GRAIN, valid?.resource2)

        val invalid = GeminiTacticalAdvisor.parseTurnActionJson(
            jsonStr = """{"actionCode": "CHEAT_WIN", "resource1": "NONE", "resource2": "NONE"}""",
            validCodes = setOf("CITY", "SETTLEMENT", "HOLD")
        )
        assertNull(invalid)
    }
}
