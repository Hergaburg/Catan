package com.example

import com.example.model.LanStatus
import com.example.model.PlayMode
import com.example.model.TokenColor
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanReconnectUnitTest {

    private fun waitUntil(timeoutMs: Long = 5_000L, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(25)
        }
        return condition()
    }

    @Test
    fun clientDropAndReconnect_reclaimsExactSeatWithPreservedToken() {
        val host = GameViewModel()
        val client = GameViewModel()
        try {
            host.setPlayMode(PlayMode.LAN_HOST)
            host.startLanHostLobby()
            assertTrue(
                "Host should bind local TCP port",
                waitUntil { host.state.value.lanState.status == LanStatus.HOSTING && host.state.value.lanState.hostPort > 0 }
            )
            val port = host.state.value.lanState.hostPort

            client.setPlayMode(PlayMode.LAN_CLIENT)
            client.updateLocalLanIdentity("Alice", TokenColor.BLUE)
            client.joinLanLobby("127.0.0.1", port)

            assertTrue(
                "Client should connect and receive seat token",
                waitUntil {
                    val lan = client.state.value.lanState
                    lan.status == LanStatus.CONNECTED && lan.localSeatId == 1 && !lan.reconnectToken.isNullOrBlank()
                }
            )
            val savedToken = client.state.value.lanState.reconnectToken
            assertNotNull(savedToken)

            host.startLanMatch(turnOrderOverride = listOf(0, 1, 2, 3))
            assertTrue("Client should enter active match", waitUntil { client.state.value.isInGame })

            // Simulate client leaving the game temporarily (e.g. backing out mid-match)
            client.returnToSetupScreen()
            assertTrue("Client should preserve saved session for quick rejoin", client.state.value.lanState.canRejoinSavedSession)
            assertEquals(savedToken, client.state.value.lanState.reconnectToken)
            assertTrue(
                "Host should flag seat 1 as disconnected",
                waitUntil { 1 in host.state.value.lanState.disconnectedSeatIds }
            )

            // Reconnect in one tap
            client.reconnectLanSeat()
            assertTrue(
                "Client should reclaim seat 1 and re-enter live match",
                waitUntil {
                    val st = client.state.value
                    st.isInGame && st.lanState.status == LanStatus.CONNECTED && st.lanState.localSeatId == 1
                }
            )
            assertTrue(
                "Host should clear disconnected flag for seat 1",
                waitUntil { 1 !in host.state.value.lanState.disconnectedSeatIds }
            )
            assertTrue(host.state.value.players[1].isHuman)
            assertEquals("Alice", host.state.value.players[1].name)
        } finally {
            client.leaveLanSession()
            host.leaveLanSession()
        }
    }

    @Test
    fun hostAiTakeover_stillAllowsReturningClientToReclaimSeatFromAi() {
        val host = GameViewModel()
        val client = GameViewModel()
        try {
            host.setPlayMode(PlayMode.LAN_HOST)
            host.startLanHostLobby()
            assertTrue(waitUntil { host.state.value.lanState.status == LanStatus.HOSTING && host.state.value.lanState.hostPort > 0 })
            val port = host.state.value.lanState.hostPort

            client.setPlayMode(PlayMode.LAN_CLIENT)
            client.updateLocalLanIdentity("Bob", TokenColor.GREEN)
            client.joinLanLobby("127.0.0.1", port)
            assertTrue(waitUntil { client.state.value.lanState.status == LanStatus.CONNECTED && client.state.value.lanState.localSeatId == 1 })

            host.startLanMatch(turnOrderOverride = listOf(0, 1, 2, 3))
            assertTrue(waitUntil { client.state.value.isInGame })

            // Drop client mid-match
            client.returnToSetupScreen()
            assertTrue(waitUntil { 1 in host.state.value.lanState.disconnectedSeatIds })

            // Host temporarily hands seat 1 over to AI so the table doesn't stall
            host.takeOverDisconnectedSeatWithAi(1)
            assertFalse(host.state.value.players[1].isHuman)
            assertEquals("Bob (AI)", host.state.value.players[1].name)
            assertFalse(1 in host.state.value.lanState.disconnectedSeatIds)

            // Original player returns and taps Rejoin
            client.reconnectLanSeat()
            assertTrue(
                "Returning client should reclaim seat back from AI",
                waitUntil {
                    val st = client.state.value
                    st.isInGame && st.lanState.status == LanStatus.CONNECTED && st.lanState.localSeatId == 1
                }
            )
            assertTrue(
                "Host should restore seat 1 to human with original name",
                waitUntil {
                    val p = host.state.value.players[1]
                    p.isHuman && p.name == "Bob"
                }
            )
            assertTrue(
                "Host event log should announce seat reclaim from AI",
                host.state.value.log.any { it.msg.contains("reclaimed their seat from AI", ignoreCase = true) }
            )
        } finally {
            client.leaveLanSession()
            host.leaveLanSession()
        }
    }

    @Test
    fun freshClientWithoutToken_reclaimsDisconnectedSeatByNameFallback() {
        val host = GameViewModel()
        val originalClient = GameViewModel()
        val restartedClient = GameViewModel()
        try {
            host.setPlayMode(PlayMode.LAN_HOST)
            host.startLanHostLobby()
            assertTrue(waitUntil { host.state.value.lanState.status == LanStatus.HOSTING && host.state.value.lanState.hostPort > 0 })
            val port = host.state.value.lanState.hostPort

            originalClient.setPlayMode(PlayMode.LAN_CLIENT)
            originalClient.updateLocalLanIdentity("Clara", TokenColor.ORANGE)
            originalClient.joinLanLobby("127.0.0.1", port)
            assertTrue(waitUntil { originalClient.state.value.lanState.status == LanStatus.CONNECTED && originalClient.state.value.lanState.localSeatId == 1 })

            host.startLanMatch(turnOrderOverride = listOf(0, 1, 2, 3))
            assertTrue(waitUntil { originalClient.state.value.isInGame })

            // Drop original client completely (simulating process kill with no persisted token)
            originalClient.returnToSetupScreen()
            assertTrue(waitUntil { 1 in host.state.value.lanState.disconnectedSeatIds })

            // Fresh ViewModel with same player name joins Host IP directly without a token
            restartedClient.setPlayMode(PlayMode.LAN_CLIENT)
            restartedClient.updateLocalLanIdentity("clara", TokenColor.ORANGE)
            restartedClient.joinLanLobby("127.0.0.1", port)

            assertTrue(
                "Fresh client with matching name should reclaim disconnected seat 1",
                waitUntil {
                    val st = restartedClient.state.value
                    st.isInGame &&
                        st.lanState.status == LanStatus.CONNECTED &&
                        st.lanState.localSeatId == 1 &&
                        !st.lanState.reconnectToken.isNullOrBlank()
                }
            )
            assertTrue(waitUntil { 1 !in host.state.value.lanState.disconnectedSeatIds })
        } finally {
            restartedClient.leaveLanSession()
            originalClient.leaveLanSession()
            host.leaveLanSession()
        }
    }
}
