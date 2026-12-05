package com.example.network

import com.example.model.TokenColor
import com.example.viewmodel.AppUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Callback bridge between low-level TCP Host/Client sockets and GameViewModel.
 */
interface LanSessionCallbacks {
    // Host callbacks
    fun onHostPeerJoinRequest(
        peerId: String,
        name: String,
        preferredColor: TokenColor,
        reconnectToken: String?
    ): Pair<Int, String>? // returns (seatId, sessionToken) or null if rejected

    fun onHostPeerLobbyUpdate(seatId: Int, name: String?, color: TokenColor?, isReady: Boolean?)
    fun onHostPeerAction(seatId: Int, action: String, payload: Map<String, Any?>)
    fun onHostPeerDisconnected(seatId: Int, voluntary: Boolean)
    fun getHostLobbySnapshot(): LanLobbySnapshot
    fun getHostMatchStateIfActive(): AppUiState?

    // Client callbacks
    fun onClientWelcome(seatId: Int, token: String, lobby: LanLobbySnapshot)
    fun onClientRejected(reason: String)
    fun onClientLobbyState(lobby: LanLobbySnapshot)
    fun onClientMatchState(snapshotJson: String, winnerId: Int?, disconnectedSeats: Set<Int>)
    fun onClientConnectionLost(reconnecting: Boolean, reason: String)
}

/**
 * Pure-JVM & Android TCP Host/Client coordinator using newline-delimited JSON frames.
 * Host runs a ServerSocket and verifies a per-seat random token on every client message.
 * Includes client heartbeat keepalives, half-open socket detection, and resilient auto-reconnect
 * so players temporarily backgrounding the app can always reclaim their seat.
 */
class LanSessionManager(
    private val callbacks: LanSessionCallbacks
) {
    companion object {
        private const val CLIENT_CONNECT_TIMEOUT_MS = 5_000
        private const val CLIENT_SOCKET_READ_TIMEOUT_MS = 14_000
        private const val CLIENT_HEARTBEAT_INTERVAL_MS = 4_000L
        private const val MAX_AUTO_RECONNECT_ATTEMPTS = 60
    }

    private data class ConnectedPeer(
        val peerId: String,
        val seatId: Int,
        val token: String,
        val socket: Socket,
        val writer: BufferedWriter,
        val outbox: Channel<() -> String>,
        val writerJob: Job
    )

    private var scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Host state
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val peersBySeat = ConcurrentHashMap<Int, ConnectedPeer>()
    private val tokenToSeat = ConcurrentHashMap<String, Int>()

    // Client state
    @Volatile
    private var clientSocket: Socket? = null
    @Volatile
    private var clientWriter: BufferedWriter? = null
    @Volatile
    private var clientOutbox: Channel<String>? = null
    private var clientWriterJob: Job? = null
    private var clientHeartbeatJob: Job? = null
    private var clientReadJob: Job? = null
    private var clientRetryWakeChannel: Channel<Unit>? = null
    @Volatile
    private var clientTargetHost: String = ""
    @Volatile
    private var clientTargetPort: Int = 0
    @Volatile
    private var clientName: String = "Player"
    @Volatile
    private var clientColor: TokenColor = TokenColor.BLUE
    @Volatile
    private var clientToken: String? = null
    @Volatile
    private var clientVoluntaryClose: Boolean = false
    @Volatile
    private var clientHostClosed: Boolean = false

    val activeHostPort: Int
        get() = serverSocket?.localPort ?: 0

    // =========================================================================
    // HOST LIFECYCLE
    // =========================================================================

    fun startHost(preferredPort: Int = LanProtocol.DEFAULT_PORT): Result<Int> {
        stopAll()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        return bindHostServerSocket(preferredPort)
    }

    /**
     * Ensures the host ServerSocket is still open after Android background/foreground cycles.
     * Re-binds on [preferredPort] without clearing existing seat tokens so returning clients can reconnect.
     */
    fun ensureHostServerAlive(preferredPort: Int): Result<Int> {
        val current = serverSocket
        if (current != null && !current.isClosed && acceptJob?.isActive == true) {
            return Result.success(current.localPort)
        }
        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        }
        return bindHostServerSocket(preferredPort.takeIf { it in 1..65535 } ?: LanProtocol.DEFAULT_PORT)
    }

    private fun bindHostServerSocket(preferredPort: Int): Result<Int> {
        return runCatching {
            val srv = try {
                ServerSocket(preferredPort).apply { reuseAddress = true }
            } catch (_: Exception) {
                ServerSocket(0).apply { reuseAddress = true }
            }
            serverSocket = srv
            acceptJob?.cancel()
            acceptJob = scope.launch {
                while (isActive && !srv.isClosed) {
                    val sock = try {
                        srv.accept()
                    } catch (_: Exception) {
                        break
                    }
                    sock.tcpNoDelay = true
                    sock.keepAlive = true
                    launch { handleIncomingPeerSocket(sock) }
                }
            }
            srv.localPort
        }
    }

    private suspend fun handleIncomingPeerSocket(socket: Socket) {
        val peerId = UUID.randomUUID().toString().take(12)
        var assignedSeat: Int? = null
        var assignedToken: String? = null
        var assignedPeer: ConnectedPeer? = null
        var voluntaryLeave = false
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

            while (scope.isActive && !socket.isClosed) {
                val line = reader.readLine() ?: break
                val msg = LanProtocol.parseEnvelope(line) ?: continue
                when (msg["type"] as? String) {
                    "PING" -> {
                        val existing = assignedPeer
                        if (existing != null) {
                            existing.outbox.trySend { LanProtocol.encodePong() }
                        } else {
                            if (!sendLineLocked(writer, LanProtocol.encodePong())) break
                        }
                    }
                    "JOIN" -> {
                        val name = LanProtocol.sanitizeName(msg["name"] as? String, "Player")
                        val color = TokenColor.fromNameOrDefault(msg["preferredColor"] as? String, 1)
                        val reconnectToken = msg["reconnectToken"] as? String
                        val result = callbacks.onHostPeerJoinRequest(peerId, name, color, reconnectToken)
                        if (result == null) {
                            sendLineLocked(writer, LanProtocol.encodeReject("Table is full or already in progress."))
                            break
                        }
                        val (seatId, token) = result
                        assignedSeat = seatId
                        assignedToken = token
                        // Close stale socket if reconnecting to the same seat
                        peersBySeat.remove(seatId)?.let { old ->
                            old.outbox.close()
                            old.writerJob.cancel()
                            runCatching { old.socket.close() }
                        }
                        // Remove any stale token mapping pointing to this same seat if a fresh token was issued
                        tokenToSeat.entries.removeIf { (tok, sId) -> sId == seatId && tok != token }

                        val outbox = Channel<() -> String>(Channel.UNLIMITED)
                        val writerJob = scope.launch {
                            for (encodeFrame in outbox) {
                                val frame = runCatching { encodeFrame() }.getOrNull() ?: continue
                                if (!sendLineLocked(writer, frame)) {
                                    runCatching { socket.close() }
                                    break
                                }
                            }
                        }
                        val peer = ConnectedPeer(peerId, seatId, token, socket, writer, outbox, writerJob)
                        assignedPeer = peer
                        peersBySeat[seatId] = peer
                        tokenToSeat[token] = seatId

                        val lobbySnap = callbacks.getHostLobbySnapshot()
                        peer.outbox.trySend { LanProtocol.encodeWelcome(seatId, token, lobbySnap) }

                        val activeState = callbacks.getHostMatchStateIfActive()
                        if (activeState != null) {
                            // Sync full match state to the reconnected seat AND update disconnectedSeatIds for all peers
                            broadcastMatchState(activeState, activeState.lanState.disconnectedSeatIds)
                        } else {
                            broadcastLobby(lobbySnap)
                        }
                    }
                    "LOBBY_UPDATE" -> {
                        val seat = verifySeatToken(msg["token"] as? String, assignedSeat) ?: continue
                        val name = (msg["name"] as? String)?.let { LanProtocol.sanitizeName(it, "Player") }
                        val color = (msg["color"] as? String)?.let {
                            runCatching { TokenColor.valueOf(it) }.getOrNull()
                        }
                        val ready = msg["isReady"] as? Boolean
                        callbacks.onHostPeerLobbyUpdate(seat, name, color, ready)
                    }
                    "ACTION" -> {
                        val seat = verifySeatToken(msg["token"] as? String, assignedSeat) ?: continue
                        val action = msg["action"] as? String ?: continue
                        @Suppress("UNCHECKED_CAST")
                        val payload = (msg["payload"] as? Map<String, Any?>) ?: emptyMap()
                        callbacks.onHostPeerAction(seat, action, payload)
                    }
                    "LEAVE" -> {
                        voluntaryLeave = true
                        break
                    }
                }
            }
        } catch (_: Exception) {
            // Socket dropped; handled in finally
        } finally {
            assignedPeer?.let { p ->
                p.outbox.close()
                p.writerJob.cancel()
            }
            runCatching { socket.close() }
            val seat = assignedSeat
            if (seat != null && peersBySeat[seat]?.peerId == peerId) {
                peersBySeat.remove(seat)
                if (voluntaryLeave && assignedToken != null && callbacks.getHostMatchStateIfActive() == null) {
                    tokenToSeat.remove(assignedToken)
                }
                callbacks.onHostPeerDisconnected(seat, voluntaryLeave)
            }
        }
    }

    private fun verifySeatToken(token: String?, socketSeatId: Int?): Int? {
        if (token.isNullOrBlank() || socketSeatId == null) return null
        val mappedSeat = tokenToSeat[token] ?: return null
        return if (mappedSeat == socketSeatId) mappedSeat else null
    }

    fun broadcastLobby(lobby: LanLobbySnapshot) {
        val encoded = LanProtocol.encodeLobbyState(lobby)
        peersBySeat.values.forEach { peer ->
            peer.outbox.trySend { encoded }
        }
    }

    fun broadcastMatchState(state: AppUiState, disconnectedSeats: Set<Int>) {
        peersBySeat.values.forEach { peer ->
            peer.outbox.trySend {
                LanProtocol.encodeMatchStateForSeat(state, peer.seatId, disconnectedSeats)
            }
        }
    }

    private fun sendMatchStateToSeat(seatId: Int, state: AppUiState, disconnectedSeats: Set<Int>) {
        val peer = peersBySeat[seatId] ?: return
        peer.outbox.trySend {
            LanProtocol.encodeMatchStateForSeat(state, seatId, disconnectedSeats)
        }
    }

    fun clearSeatToken(seatId: Int) {
        peersBySeat.remove(seatId)?.let { old ->
            tokenToSeat.remove(old.token)
            old.outbox.close()
            old.writerJob.cancel()
            runCatching { old.socket.close() }
        }
    }

    /**
     * Closes any stale TCP socket for [seatId] while preserving its reconnect token so the
     * original human player can still reclaim their seat even after temporary AI takeover.
     */
    fun disconnectSeatSocketOnly(seatId: Int) {
        peersBySeat.remove(seatId)?.let { old ->
            old.outbox.close()
            old.writerJob.cancel()
            runCatching { old.socket.close() }
        }
    }

    // =========================================================================
    // CLIENT LIFECYCLE
    // =========================================================================

    fun connectToHost(
        hostIp: String,
        port: Int,
        playerName: String,
        preferredColor: TokenColor,
        reconnectToken: String? = null
    ) {
        // Close any previous sockets WITHOUT sending LEAVE when reconnecting with a token
        stopAllInternal(sendLeave = reconnectToken == null)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        clientVoluntaryClose = false
        clientHostClosed = false
        clientTargetHost = hostIp.trim()
        clientTargetPort = port
        clientName = LanProtocol.sanitizeName(playerName, "Player")
        clientColor = preferredColor
        clientToken = reconnectToken

        val wakeChannel = Channel<Unit>(Channel.CONFLATED)
        clientRetryWakeChannel = wakeChannel

        clientReadJob = scope.launch {
            var attempt = 0
            var hasConnectedOnce = !reconnectToken.isNullOrBlank()
            while (isActive && !clientVoluntaryClose) {
                val connected = runClientLoopOnce()
                if (connected) {
                    hasConnectedOnce = true
                    attempt = 0
                }
                if (clientVoluntaryClose) break

                val canAutoRetry = (hasConnectedOnce || clientToken != null) && attempt < MAX_AUTO_RECONNECT_ATTEMPTS
                if (canAutoRetry) {
                    attempt++
                    val backoffMs = when {
                        attempt == 1 -> 800L
                        attempt == 2 -> 1_500L
                        attempt == 3 -> 2_500L
                        attempt <= 6 -> 3_500L
                        else -> 5_000L
                    }
                    callbacks.onClientConnectionLost(
                        reconnecting = true,
                        reason = "Reconnecting to host (attempt $attempt/$MAX_AUTO_RECONNECT_ATTEMPTS)..."
                    )
                    // Wait for backoff duration OR wake immediately when app resumes / user taps Reconnect
                    withTimeoutOrNull(backoffMs) {
                        wakeChannel.receive()
                    }
                } else {
                    if (!hasConnectedOnce && attempt == 0) {
                        callbacks.onClientConnectionLost(
                            reconnecting = false,
                            reason = "Could not reach host at $clientTargetHost:$clientTargetPort."
                        )
                    } else {
                        callbacks.onClientConnectionLost(
                            reconnecting = false,
                            reason = "Connection lost. Tap Reconnect to reclaim your seat."
                        )
                    }
                    break
                }
            }
        }
    }

    /**
     * Called when the app returns to foreground or the user taps Reconnect Now:
     * - If connected, immediately probes the socket with a PING to detect half-open dead sockets.
     * - If waiting between reconnect attempts, skips backoff and retries immediately.
     * - If the retry loop had stopped after timing out, restarts it cleanly with the saved reconnect token.
     */
    fun triggerImmediateReconnectOrPing(): Boolean {
        if (clientVoluntaryClose || clientHostClosed) return false
        val activeOutbox = clientOutbox
        val activeSock = clientSocket
        if (activeOutbox != null && activeSock != null && !activeSock.isClosed) {
            activeOutbox.trySend(LanProtocol.encodePing())
            return true
        }
        if (clientReadJob?.isActive == true) {
            clientRetryWakeChannel?.trySend(Unit)
            return true
        }
        val host = clientTargetHost
        val port = clientTargetPort
        if (host.isNotBlank() && port in 1..65535) {
            connectToHost(
                hostIp = host,
                port = port,
                playerName = clientName,
                preferredColor = clientColor,
                reconnectToken = clientToken
            )
            return true
        }
        return false
    }

    private fun runClientLoopOnce(): Boolean {
        var reachedHost = false
        val sock = Socket()
        try {
            sock.connect(InetSocketAddress(clientTargetHost, clientTargetPort), CLIENT_CONNECT_TIMEOUT_MS)
            sock.tcpNoDelay = true
            sock.keepAlive = true
            sock.soTimeout = CLIENT_SOCKET_READ_TIMEOUT_MS
            reachedHost = true
            clientSocket = sock
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
            clientWriter = writer
            val outbox = Channel<String>(Channel.UNLIMITED)
            clientOutbox = outbox
            clientWriterJob = scope.launch {
                for (msg in outbox) {
                    if (!sendLineLocked(writer, msg)) {
                        runCatching { sock.close() }
                        break
                    }
                }
            }
            clientHeartbeatJob = scope.launch {
                while (isActive && !sock.isClosed && !clientVoluntaryClose) {
                    delay(CLIENT_HEARTBEAT_INTERVAL_MS)
                    if (outbox.trySend(LanProtocol.encodePing()).isFailure) break
                }
            }

            outbox.trySend(LanProtocol.encodeJoin(clientName, clientColor, clientToken))

            while (scope.isActive && !sock.isClosed && !clientVoluntaryClose) {
                val line = reader.readLine() ?: break
                val msg = LanProtocol.parseEnvelope(line) ?: continue
                when (msg["type"] as? String) {
                    "WELCOME" -> {
                        val seatId = (msg["seatId"] as? Number)?.toInt() ?: continue
                        val token = msg["token"] as? String ?: continue
                        @Suppress("UNCHECKED_CAST")
                        val lobby = LanProtocol.decodeLobbyMap(msg["lobby"] as? Map<String, Any?>) ?: continue
                        clientToken = token
                        callbacks.onClientWelcome(seatId, token, lobby)
                    }
                    "REJECT" -> {
                        clientVoluntaryClose = true
                        callbacks.onClientRejected(msg["reason"] as? String ?: "Join rejected by host.")
                        break
                    }
                    "HOST_CLOSED" -> {
                        clientVoluntaryClose = true
                        clientHostClosed = true
                        callbacks.onClientConnectionLost(
                            reconnecting = false,
                            reason = msg["reason"] as? String ?: "Host closed the table."
                        )
                        break
                    }
                    "LOBBY_STATE" -> {
                        @Suppress("UNCHECKED_CAST")
                        val lobby = LanProtocol.decodeLobbyMap(msg["lobby"] as? Map<String, Any?>) ?: continue
                        callbacks.onClientLobbyState(lobby)
                    }
                    "MATCH_STATE" -> {
                        val snapshotJson = msg["snapshot"] as? String ?: continue
                        val winnerId = (msg["winnerId"] as? Number)?.toInt()
                        val disc = (msg["disconnectedSeats"] as? List<Any?>)
                            ?.mapNotNull { (it as? Number)?.toInt() }
                            ?.toSet() ?: emptySet()
                        callbacks.onClientMatchState(snapshotJson, winnerId, disc)
                    }
                    "PONG" -> Unit
                }
            }
        } catch (_: Exception) {
            // Connection failed, timed out, or dropped
        } finally {
            runCatching { sock.close() }
            if (clientSocket === sock) {
                clientHeartbeatJob?.cancel()
                clientHeartbeatJob = null
                clientOutbox?.close()
                clientWriterJob?.cancel()
                clientOutbox = null
                clientWriterJob = null
                clientSocket = null
                clientWriter = null
            }
        }
        return reachedHost
    }

    fun sendClientLobbyUpdate(name: String? = null, color: TokenColor? = null, isReady: Boolean? = null) {
        val token = clientToken ?: return
        val outbox = clientOutbox ?: return
        if (name != null) clientName = LanProtocol.sanitizeName(name, clientName)
        if (color != null) clientColor = color
        val msg = LanProtocol.encodeLobbyUpdate(token, name, color, isReady)
        outbox.trySend(msg)
    }

    fun sendClientAction(action: String, payload: Map<String, Any?> = emptyMap()) {
        val token = clientToken ?: return
        val outbox = clientOutbox ?: return
        val msg = LanProtocol.encodeAction(token, action, payload)
        outbox.trySend(msg)
    }

    fun stopAll() {
        stopAllInternal(sendLeave = true)
    }

    private fun stopAllInternal(sendLeave: Boolean) {
        clientVoluntaryClose = true
        // Snapshot sockets/writers so HOST_CLOSED and LEAVE writes execute off the Main thread
        val hostPeers = peersBySeat.values.toList()
        peersBySeat.clear()
        tokenToSeat.clear()
        hostPeers.forEach { peer ->
            peer.outbox.close()
            peer.writerJob.cancel()
        }
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null

        val tok = clientToken
        val cw = clientWriter
        val cs = clientSocket
        clientHeartbeatJob?.cancel()
        clientHeartbeatJob = null
        clientOutbox?.close()
        clientOutbox = null
        clientWriterJob?.cancel()
        clientWriterJob = null
        clientSocket = null
        clientWriter = null
        clientToken = null
        clientRetryWakeChannel?.close()
        clientRetryWakeChannel = null
        clientReadJob?.cancel()
        clientReadJob = null

        val oldScope = scope
        runCatching { oldScope.cancel() }

        if (hostPeers.isNotEmpty() || cs != null || (sendLeave && tok != null && cw != null)) {
            CoroutineScope(Dispatchers.IO).launch {
                val closedFrame = LanProtocol.encodeHostClosed("Host left the lobby.")
                hostPeers.forEach { peer ->
                    runCatching {
                        sendLineLocked(peer.writer, closedFrame)
                        peer.socket.close()
                    }
                }
                if (sendLeave && tok != null && cw != null) {
                    runCatching { sendLineLocked(cw, LanProtocol.encodeLeave(tok)) }
                }
                runCatching { cs?.close() }
            }
        }
    }

    private fun sendLineLocked(writer: BufferedWriter, line: String): Boolean {
        return runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.newLine()
                writer.flush()
            }
            true
        }.getOrDefault(false)
    }
}
