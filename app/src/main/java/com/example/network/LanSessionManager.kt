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
 */
class LanSessionManager(
    private val callbacks: LanSessionCallbacks
) {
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
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var clientOutbox: Channel<String>? = null
    private var clientWriterJob: Job? = null
    private var clientReadJob: Job? = null
    private var clientTargetHost: String = ""
    private var clientTargetPort: Int = 0
    private var clientName: String = "Player"
    private var clientColor: TokenColor = TokenColor.BLUE
    private var clientToken: String? = null
    @Volatile
    private var clientVoluntaryClose: Boolean = false

    val activeHostPort: Int
        get() = serverSocket?.localPort ?: 0

    // =========================================================================
    // HOST LIFECYCLE
    // =========================================================================

    fun startHost(preferredPort: Int = LanProtocol.DEFAULT_PORT): Result<Int> {
        stopAll()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        return runCatching {
            val srv = try {
                ServerSocket(preferredPort).apply { reuseAddress = true }
            } catch (_: Exception) {
                ServerSocket(0).apply { reuseAddress = true }
            }
            serverSocket = srv
            acceptJob = scope.launch {
                while (isActive && !srv.isClosed) {
                    val sock = try {
                        srv.accept()
                    } catch (_: Exception) {
                        break
                    }
                    sock.tcpNoDelay = true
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
                            sendLineLocked(writer, LanProtocol.encodePong())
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
                        val outbox = Channel<() -> String>(Channel.UNLIMITED)
                        val writerJob = scope.launch {
                            for (encodeFrame in outbox) {
                                val frame = runCatching { encodeFrame() }.getOrNull() ?: continue
                                sendLineLocked(writer, frame)
                            }
                        }
                        val peer = ConnectedPeer(peerId, seatId, token, socket, writer, outbox, writerJob)
                        assignedPeer = peer
                        peersBySeat[seatId] = peer
                        tokenToSeat[token] = seatId

                        val lobbySnap = callbacks.getHostLobbySnapshot()
                        peer.outbox.trySend { LanProtocol.encodeWelcome(seatId, token, lobbySnap) }

                        // Broadcast updated lobby to all peers; if match is already running, send snapshot
                        broadcastLobby(lobbySnap)
                        callbacks.getHostMatchStateIfActive()?.let { activeState ->
                            sendMatchStateToSeat(seatId, activeState, activeState.lanState.disconnectedSeatIds)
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
                if (voluntaryLeave && assignedToken != null) {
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
        stopAll()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        clientVoluntaryClose = false
        clientTargetHost = hostIp.trim()
        clientTargetPort = port
        clientName = LanProtocol.sanitizeName(playerName, "Player")
        clientColor = preferredColor
        clientToken = reconnectToken

        clientReadJob = scope.launch {
            var attempt = 0
            var hasConnectedOnce = false
            while (isActive && !clientVoluntaryClose) {
                val connected = runClientLoopOnce()
                if (connected) {
                    hasConnectedOnce = true
                    attempt = 0
                }
                if (clientVoluntaryClose) break
                if (hasConnectedOnce && clientToken != null && attempt < 4) {
                    attempt++
                    callbacks.onClientConnectionLost(
                        reconnecting = true,
                        reason = "Reconnecting to host (attempt $attempt/4)..."
                    )
                    delay(1_200L * attempt)
                } else {
                    if (!hasConnectedOnce && attempt == 0) {
                        callbacks.onClientConnectionLost(
                            reconnecting = false,
                            reason = "Could not reach host at $clientTargetHost:$clientTargetPort."
                        )
                    } else {
                        callbacks.onClientConnectionLost(
                            reconnecting = false,
                            reason = "Disconnected from host table."
                        )
                    }
                    break
                }
            }
        }
    }

    private fun runClientLoopOnce(): Boolean {
        var reachedHost = false
        val sock = Socket()
        try {
            sock.connect(InetSocketAddress(clientTargetHost, clientTargetPort), 5_000)
            sock.tcpNoDelay = true
            reachedHost = true
            clientSocket = sock
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
            clientWriter = writer
            val outbox = Channel<String>(Channel.UNLIMITED)
            clientOutbox = outbox
            clientWriterJob = scope.launch {
                for (msg in outbox) {
                    sendLineLocked(writer, msg)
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
            // Connection failed or dropped
        } finally {
            runCatching { sock.close() }
            if (clientSocket === sock) {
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
        clientOutbox?.close()
        clientOutbox = null
        clientWriterJob?.cancel()
        clientWriterJob = null
        clientSocket = null
        clientWriter = null
        clientToken = null
        clientReadJob?.cancel()
        clientReadJob = null

        val oldScope = scope
        runCatching { oldScope.cancel() }

        if (hostPeers.isNotEmpty() || cs != null || (tok != null && cw != null)) {
            CoroutineScope(Dispatchers.IO).launch {
                val closedFrame = LanProtocol.encodeHostClosed("Host left the lobby.")
                hostPeers.forEach { peer ->
                    runCatching {
                        sendLineLocked(peer.writer, closedFrame)
                        peer.socket.close()
                    }
                }
                if (tok != null && cw != null) {
                    runCatching { sendLineLocked(cw, LanProtocol.encodeLeave(tok)) }
                }
                runCatching { cs?.close() }
            }
        }
    }

    private fun sendLineLocked(writer: BufferedWriter, line: String) {
        runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.newLine()
                writer.flush()
            }
        }
    }
}
