package com.example.network

import android.content.Context
import com.example.R
import com.example.data.SaveJsonCodec
import com.example.data.SavedMatchPayload
import com.example.domain.BoardGenerator
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.BoardRandomizerConfig
import com.example.model.ExpansionMode
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HarborType
import com.example.model.OnlineActionItem
import com.example.model.OnlineRoomStatus
import com.example.model.OnlineRoomSummary
import com.example.model.OnlineRoomVisibility
import com.example.model.OnlineSeatInfo
import com.example.model.OnlineSeatSlotMode
import com.example.model.SaveSlotSummary
import com.example.model.SeafarersScenario
import com.example.model.TerrainType
import com.example.model.TokenColor
import com.example.viewmodel.AppUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Authenticated Firestore repository for cross-internet Catan rooms, per-seat masked snapshots,
 * host authoritative cloud recovery, and gameplay action queuing.
 *
 * CRITICAL: Always connects to the provisioned named database ID (`R.string.firestore_database_id`).
 */
class OnlineMatchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val COLLECTION_ROOMS = "onlineRooms"
        const val SUB_SEAT_VIEWS = "seatViews"
        const val SUB_HOST_SECRETS = "hostSecrets"
        const val DOC_AUTHORITATIVE = "authoritative"
        const val SUB_ACTIONS = "actions"

        // Unambiguous uppercase alphanumeric characters (excludes 0/O and 1/I)
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun normalizeRoomCode(raw: String): String =
            raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

        fun isValidRoomCode(code: String): Boolean =
            code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }

        fun generateRoomCode(random: Random = Random.Default): String =
            (1..6).map { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] }.joinToString("")
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before playing Online.")
    }

    // =========================================================================
    // REALTIME OBSERVATION FLOWS (Aligned 1:1 with firestore.rules allow list)
    // =========================================================================

    fun observePublicLobbies(): Flow<List<OnlineRoomSummary>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_ROOMS
        emitAll(
            db.collection(COLLECTION_ROOMS)
                .whereEqualTo("visibility", OnlineRoomVisibility.PUBLIC.name)
                .whereEqualTo("status", OnlineRoomStatus.LOBBY.name)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseRoomSummary(it) }
                        .sortedByDescending { it.updatedAtMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyActiveMatches(uid: String): Flow<List<OnlineRoomSummary>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid) { "Auth UID mismatch while observing active matches." }
        val path = COLLECTION_ROOMS
        emitAll(
            db.collection(COLLECTION_ROOMS)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseRoomSummary(it) }
                        .filter { it.status != OnlineRoomStatus.FINISHED }
                        .sortedByDescending { it.updatedAtMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoomSummary?> = flow {
        val uid = requireUserId()
        val code = normalizeRoomCode(roomCode)
        require(isValidRoomCode(code)) { "Invalid room code" }
        val path = "$COLLECTION_ROOMS/$code"
        emitAll(
            db.collection(COLLECTION_ROOMS).document(code)
                .snapshots()
                .map { doc -> if (doc.exists()) parseRoomSummary(doc) else null }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    data class SeatViewUpdate(
        val seatIndex: Int,
        val stateVersion: Int,
        val winnerId: Int,
        val payload: SavedMatchPayload
    )

    fun observeSeatView(roomCode: String, seatUid: String): Flow<SeatViewUpdate?> = flow {
        val uid = requireUserId()
        check(uid == seatUid) { "Cannot observe another player's private seat view." }
        val code = normalizeRoomCode(roomCode)
        val path = "$COLLECTION_ROOMS/$code/$SUB_SEAT_VIEWS/$seatUid"
        emitAll(
            db.collection(COLLECTION_ROOMS).document(code)
                .collection(SUB_SEAT_VIEWS).document(seatUid)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) return@map null
                    val data = doc.data ?: return@map null
                    @Suppress("UNCHECKED_CAST")
                    val snapMap = data["snapshot"] as? Map<String, Any?> ?: return@map null
                    val decoded = SaveJsonCodec.decodeFromNativeMap(snapMap) ?: return@map null
                    SeatViewUpdate(
                        seatIndex = (data["seatIndex"] as? Number)?.toInt() ?: 0,
                        stateVersion = (data["stateVersion"] as? Number)?.toInt() ?: 0,
                        winnerId = (data["winnerId"] as? Number)?.toInt() ?: -1,
                        payload = decoded
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingActions(roomCode: String, hostUid: String): Flow<List<OnlineActionItem>> = flow {
        val uid = requireUserId()
        check(uid == hostUid) { "Only the room host may observe incoming actions." }
        val code = normalizeRoomCode(roomCode)
        val path = "$COLLECTION_ROOMS/$code/$SUB_ACTIONS"
        emitAll(
            db.collection(COLLECTION_ROOMS).document(code)
                .collection(SUB_ACTIONS)
                .whereEqualTo("hostUid", hostUid)
                .whereEqualTo("processed", false)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        @Suppress("UNCHECKED_CAST")
                        val payload = (d["payload"] as? Map<String, Any?>) ?: emptyMap()
                        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        OnlineActionItem(
                            id = doc.id,
                            roomCode = (d["roomCode"] as? String) ?: code,
                            hostUid = (d["hostUid"] as? String) ?: hostUid,
                            actorUid = (d["actorUid"] as? String) ?: "",
                            seatIndex = (d["seatIndex"] as? Number)?.toInt() ?: -1,
                            actionType = (d["actionType"] as? String) ?: "",
                            payload = payload,
                            processed = (d["processed"] as? Boolean) ?: false,
                            createdAtMillis = ts?.toDate()?.time ?: 0L
                        )
                    }.sortedBy { it.createdAtMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // =========================================================================
    // MUTATIONS (Crash-Safe Result<T> + Server Timestamps + Rule Parity)
    // =========================================================================

    suspend fun createRoom(
        hostName: String,
        hostColor: TokenColor,
        visibility: OnlineRoomVisibility,
        expansionMode: ExpansionMode,
        seafarersScenario: SeafarersScenario,
        playerCount: Int,
        vpTarget: Int,
        aiDifficulty: AiDifficulty,
        aiSpeed: AiSpeed,
        randomizerConfig: BoardRandomizerConfig,
        previewBoard: GameBoard
    ): Result<OnlineRoomSummary> {
        var docPath = COLLECTION_ROOMS
        return try {
            val uid = requireUserId()
            val cleanHostName = LanProtocol.sanitizeName(hostName, "Host")
            val clampedPlayers = playerCount.coerceIn(3, 4)
            val clampedVp = vpTarget.coerceIn(6, 20)

            var chosenCode = ""
            for (attempt in 0 until 6) {
                val candidate = generateRoomCode()
                val existing = db.collection(COLLECTION_ROOMS).document(candidate).get().await()
                if (!existing.exists()) {
                    chosenCode = candidate
                    break
                }
            }
            if (chosenCode.isEmpty()) {
                return Result.failure(IllegalStateException("Could not allocate a unique room code. Please try again."))
            }

            docPath = "$COLLECTION_ROOMS/$chosenCode"
            val seats = com.example.model.defaultOnlineSeats(
                hostUid = uid,
                hostName = cleanHostName,
                hostColor = hostColor,
                playerCount = clampedPlayers
            )
            val payload = hashMapOf<String, Any>(
                "roomCode" to chosenCode,
                "hostUid" to uid,
                "hostName" to cleanHostName,
                "visibility" to visibility.name,
                "status" to OnlineRoomStatus.LOBBY.name,
                "expansionMode" to expansionMode.name,
                "seafarersScenario" to seafarersScenario.name,
                "playerCount" to clampedPlayers,
                "vpTarget" to clampedVp,
                "aiDifficulty" to aiDifficulty.name,
                "aiSpeed" to aiSpeed.name,
                "randomizerConfig" to encodeRandomizerMap(randomizerConfig),
                "previewBoard" to encodeBoardMap(previewBoard),
                "memberUids" to listOf(uid),
                "seats" to seats.map { encodeSeatMap(it) },
                "turnNumber" to 0,
                "currentPlayer" to 0,
                "phase" to GamePhase.SETUP.name,
                "winnerId" to -1,
                "stateVersion" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_ROOMS).document(chosenCode).set(payload).await()
            val summary = OnlineRoomSummary(
                roomCode = chosenCode,
                hostUid = uid,
                hostName = cleanHostName,
                visibility = visibility,
                status = OnlineRoomStatus.LOBBY,
                expansionMode = expansionMode,
                seafarersScenario = seafarersScenario,
                playerCount = clampedPlayers,
                vpTarget = clampedVp,
                aiDifficulty = aiDifficulty,
                aiSpeed = aiSpeed,
                randomizerConfig = randomizerConfig,
                memberUids = listOf(uid),
                seats = seats,
                previewBoard = previewBoard,
                updatedAtMillis = System.currentTimeMillis()
            )
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        rawRoomCode: String,
        playerName: String,
        preferredColor: TokenColor
    ): Result<Pair<OnlineRoomSummary, Int>> {
        val code = normalizeRoomCode(rawRoomCode)
        if (!isValidRoomCode(code)) {
            return Result.failure(IllegalArgumentException("Enter a 6-character room code."))
        }
        val docPath = "$COLLECTION_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val cleanName = LanProtocol.sanitizeName(playerName, "Player")
            val docRef = db.collection(COLLECTION_ROOMS).document(code)

            val resultPair = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("No online room found for code $code.")
                }
                val room = parseRoomSummary(snap)
                    ?: throw IllegalStateException("Room data could not be read.")

                // Already seated? Allow instant rejoin regardless of LOBBY or ACTIVE status!
                val alreadySeated = room.seats.firstOrNull {
                    it.slotMode == OnlineSeatSlotMode.HUMAN && it.uid == uid
                }
                if (alreadySeated != null) {
                    return@runTransaction room to alreadySeated.seatIndex
                }

                if (room.status != OnlineRoomStatus.LOBBY) {
                    throw IllegalStateException("This match has already started.")
                }

                val openSeat = room.seats.firstOrNull { it.slotMode == OnlineSeatSlotMode.OPEN }
                    ?: throw IllegalStateException("This table has no open seats left.")

                val takenColors = room.seats
                    .filter { it.seatIndex != openSeat.seatIndex && it.slotMode != OnlineSeatSlotMode.CLOSED }
                    .map { it.tokenColor }
                    .toSet()
                val assignedColor = when {
                    preferredColor !in takenColors -> preferredColor
                    openSeat.tokenColor !in takenColors -> openSeat.tokenColor
                    else -> TokenColor.entries.first { it !in takenColors }
                }

                val updatedSeats = room.seats.map { s ->
                    if (s.seatIndex == openSeat.seatIndex) {
                        s.copy(
                            slotMode = OnlineSeatSlotMode.HUMAN,
                            uid = uid,
                            name = cleanName,
                            tokenColor = assignedColor,
                            ready = false
                        )
                    } else s
                }
                val updatedMembers = (room.memberUids + uid).distinct().take(4)

                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "seats" to updatedSeats.map { encodeSeatMap(it) },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                room.copy(memberUids = updatedMembers, seats = updatedSeats) to openSeat.seatIndex
            }.await()

            Result.success(resultPair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGuestSeat(
        roomCode: String,
        newName: String? = null,
        newColor: TokenColor? = null,
        newReady: Boolean? = null
    ): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_ROOMS).document(code)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val room = parseRoomSummary(snap) ?: throw IllegalStateException("Room no longer exists.")
                if (room.status != OnlineRoomStatus.LOBBY) return@runTransaction
                val mySeat = room.seats.firstOrNull {
                    it.slotMode == OnlineSeatSlotMode.HUMAN && it.uid == uid
                } ?: return@runTransaction

                var updatedSeats = room.seats.toMutableList()
                val targetName = newName?.let { LanProtocol.sanitizeName(it, mySeat.name) } ?: mySeat.name
                val targetReady = newReady ?: mySeat.ready
                var targetColor = mySeat.tokenColor

                if (newColor != null && newColor != mySeat.tokenColor) {
                    val conflictIdx = updatedSeats.indexOfFirst {
                        it.seatIndex != mySeat.seatIndex && it.tokenColor == newColor
                    }
                    if (conflictIdx >= 0) {
                        val conflictSeat = updatedSeats[conflictIdx]
                        // Only swap with AI/OPEN/CLOSED seats; never steal another human's chosen color
                        if (conflictSeat.slotMode != OnlineSeatSlotMode.HUMAN) {
                            updatedSeats[conflictIdx] = conflictSeat.copy(tokenColor = mySeat.tokenColor)
                            targetColor = newColor
                        }
                    } else {
                        targetColor = newColor
                    }
                }

                updatedSeats[mySeat.seatIndex] = mySeat.copy(
                    name = targetName,
                    tokenColor = targetColor,
                    ready = targetReady
                )

                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to room.memberUids,
                        "seats" to updatedSeats.map { encodeSeatMap(it) },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveRoomLobby(roomCode: String): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_ROOMS).document(code)
            val snap = docRef.get().await()
            val room = parseRoomSummary(snap) ?: return Result.success(Unit)
            if (room.hostUid == uid && room.status == OnlineRoomStatus.LOBBY) {
                docRef.delete().await()
                return Result.success(Unit)
            }
            if (room.status == OnlineRoomStatus.LOBBY && uid in room.memberUids) {
                db.runTransaction { tx ->
                    val curSnap = tx.get(docRef)
                    val curRoom = parseRoomSummary(curSnap) ?: return@runTransaction
                    if (curRoom.status != OnlineRoomStatus.LOBBY) return@runTransaction
                    val updatedSeats = curRoom.seats.map { s ->
                        if (s.slotMode == OnlineSeatSlotMode.HUMAN && s.uid == uid) {
                            s.copy(
                                slotMode = OnlineSeatSlotMode.OPEN,
                                uid = "",
                                name = "Open Seat",
                                ready = false
                            )
                        } else s
                    }
                    val updatedMembers = curRoom.memberUids.filterNot { it == uid }
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to updatedMembers,
                            "seats" to updatedSeats.map { encodeSeatMap(it) },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun hostUpdateLobby(
        roomCode: String,
        hostName: String,
        visibility: OnlineRoomVisibility,
        expansionMode: ExpansionMode,
        seafarersScenario: SeafarersScenario,
        vpTarget: Int,
        aiDifficulty: AiDifficulty,
        aiSpeed: AiSpeed,
        randomizerConfig: BoardRandomizerConfig,
        previewBoard: GameBoard,
        seats: List<OnlineSeatInfo>
    ): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code"
        return try {
            val uid = requireUserId()
            val cleanHostName = LanProtocol.sanitizeName(hostName, "Host")
            val activeCount = seats.count { it.slotMode != OnlineSeatSlotMode.CLOSED }.coerceIn(3, 4)
            val memberUids = (listOf(uid) + seats
                .filter { it.slotMode == OnlineSeatSlotMode.HUMAN && it.uid.isNotBlank() }
                .map { it.uid })
                .distinct()
                .take(4)

            db.collection(COLLECTION_ROOMS).document(code).update(
                mapOf(
                    "hostName" to cleanHostName,
                    "visibility" to visibility.name,
                    "expansionMode" to expansionMode.name,
                    "seafarersScenario" to seafarersScenario.name,
                    "playerCount" to activeCount,
                    "vpTarget" to vpTarget.coerceIn(6, 20),
                    "aiDifficulty" to aiDifficulty.name,
                    "aiSpeed" to aiSpeed.name,
                    "randomizerConfig" to encodeRandomizerMap(randomizerConfig),
                    "previewBoard" to encodeBoardMap(previewBoard),
                    "memberUids" to memberUids,
                    "seats" to seats.map { encodeSeatMap(it) },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically publishes Host's full unmasked authoritative recovery state,
     * per-seat privacy-masked native state Maps, and room metadata in a single WriteBatch.
     */
    suspend fun hostPublishMatchState(
        roomCode: String,
        fullState: AppUiState,
        activeSeats: List<OnlineSeatInfo>,
        stateVersion: Int,
        winnerId: Int,
        roomStatus: OnlineRoomStatus
    ): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code"
        return try {
            val hostUid = requireUserId()
            val roomRef = db.collection(COLLECTION_ROOMS).document(code)
            val batch = db.batch()

            val summary = SaveSlotSummary(
                slotId = "online_$code",
                label = "Online #$code",
                isAutoSave = true,
                savedAtMillis = System.currentTimeMillis(),
                turnNumber = fullState.turnNumber,
                phase = fullState.phase,
                humanVp = 0,
                vpTarget = fullState.vpTarget,
                playerCount = fullState.players.size,
                difficulty = fullState.activeAiDifficulty,
                currentPlayerName = fullState.players.getOrNull(fullState.currentPlayer)?.name ?: "Player",
                expansionMode = fullState.board.expansionMode,
                seafarersScenario = fullState.board.seafarersScenario
            )

            // 1. Host-only authoritative full recovery document (keeps draw decks & secret cards private to Host)
            val fullNativeMap = SaveJsonCodec.encodeToNativeMap(summary, fullState)
            val hostSecretRef = roomRef.collection(SUB_HOST_SECRETS).document(DOC_AUTHORITATIVE)
            batch.set(
                hostSecretRef,
                mapOf(
                    "roomCode" to code,
                    "hostUid" to hostUid,
                    "stateVersion" to stateVersion,
                    "snapshot" to fullNativeMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Per-seat privacy-masked views (opponents' hidden cards & draw decks stripped)
            activeSeats.forEachIndexed { playerIdx, seat ->
                if (seat.slotMode == OnlineSeatSlotMode.HUMAN && seat.uid.isNotBlank()) {
                    val maskedState = LanProtocol.maskStateForRecipient(fullState, playerIdx)
                    val maskedMap = SaveJsonCodec.encodeToNativeMap(summary, maskedState)
                    val seatViewRef = roomRef.collection(SUB_SEAT_VIEWS).document(seat.uid)
                    batch.set(
                        seatViewRef,
                        mapOf(
                            "roomCode" to code,
                            "hostUid" to hostUid,
                            "seatUid" to seat.uid,
                            "seatIndex" to playerIdx,
                            "stateVersion" to stateVersion,
                            "winnerId" to winnerId,
                            "snapshot" to maskedMap,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // 3. Parent room progress metadata
            batch.update(
                roomRef,
                mapOf(
                    "status" to roomStatus.name,
                    "turnNumber" to fullState.turnNumber.coerceAtLeast(0),
                    "currentPlayer" to fullState.currentPlayer.coerceIn(0, 3),
                    "phase" to fullState.phase.name,
                    "winnerId" to winnerId.coerceIn(-1, 3),
                    "stateVersion" to stateVersion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadHostAuthoritativeState(roomCode: String): Result<Pair<SavedMatchPayload, Int>?> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code/$SUB_HOST_SECRETS/$DOC_AUTHORITATIVE"
        return try {
            requireUserId()
            val doc = db.collection(COLLECTION_ROOMS).document(code)
                .collection(SUB_HOST_SECRETS).document(DOC_AUTHORITATIVE)
                .get().await()
            if (!doc.exists()) return Result.success(null)
            val data = doc.data ?: return Result.success(null)
            @Suppress("UNCHECKED_CAST")
            val snapMap = data["snapshot"] as? Map<String, Any?> ?: return Result.success(null)
            val decoded = SaveJsonCodec.decodeFromNativeMap(snapMap) ?: return Result.success(null)
            val ver = (data["stateVersion"] as? Number)?.toInt() ?: 0
            Result.success(decoded to ver)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitAction(
        roomCode: String,
        hostUid: String,
        seatIndex: Int,
        actionType: String,
        payload: Map<String, Any?> = emptyMap()
    ): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code/$SUB_ACTIONS"
        return try {
            val uid = requireUserId()
            val cleanPayload = payload.filterValues { it != null }
            val actionRef = db.collection(COLLECTION_ROOMS).document(code)
                .collection(SUB_ACTIONS).document()
            actionRef.set(
                mapOf(
                    "roomCode" to code,
                    "hostUid" to hostUid,
                    "actorUid" to uid,
                    "seatIndex" to seatIndex.coerceIn(0, 3),
                    "actionType" to actionType.take(48),
                    "payload" to cleanPayload,
                    "processed" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markActionProcessed(roomCode: String, actionId: String): Result<Unit> {
        val code = normalizeRoomCode(roomCode)
        val docPath = "$COLLECTION_ROOMS/$code/$SUB_ACTIONS/$actionId"
        return try {
            requireUserId()
            db.collection(COLLECTION_ROOMS).document(code)
                .collection(SUB_ACTIONS).document(actionId)
                .update(mapOf("processed" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =========================================================================
    // NATIVE MAP CODEC HELPERS
    // =========================================================================

    private fun encodeRandomizerMap(cfg: BoardRandomizerConfig): Map<String, Any> = mapOf(
        "randomizeHexes" to cfg.randomizeHexes,
        "randomizeNumbers" to cfg.randomizeNumbers,
        "randomizePorts" to cfg.randomizePorts,
        "preventAdjacentHotNumbers" to cfg.preventAdjacentHotNumbers
    )

    private fun encodeBoardMap(board: GameBoard): Map<String, Any> = mapOf(
        "hexTerrains" to board.hexes.map { it.terrain.name },
        "hexNumbers" to board.hexes.map { it.number },
        "hexIsFog" to board.hexes.map { it.isFog },
        "harborTypes" to board.harbors.map { it.type.name },
        "harborEdgeIds" to board.harbors.map { it.edgeId }
    )

    private fun encodeSeatMap(seat: OnlineSeatInfo): Map<String, Any> = mapOf(
        "seatIndex" to seat.seatIndex,
        "slotMode" to seat.slotMode.name,
        "uid" to seat.uid,
        "name" to LanProtocol.sanitizeName(seat.name, "Player ${seat.seatIndex + 1}"),
        "tokenColor" to seat.tokenColor.name,
        "ready" to seat.ready
    )

    @Suppress("UNCHECKED_CAST")
    private fun parseRoomSummary(doc: DocumentSnapshot): OnlineRoomSummary? {
        val d = doc.data ?: return null
        val roomCode = (d["roomCode"] as? String) ?: doc.id
        val hostUid = (d["hostUid"] as? String) ?: return null
        val hostName = (d["hostName"] as? String) ?: "Host"
        val visibility = OnlineRoomVisibility.fromRaw(d["visibility"] as? String)
        val status = OnlineRoomStatus.fromRaw(d["status"] as? String)
        val expansionMode = ExpansionMode.entries.firstOrNull { it.name == d["expansionMode"] } ?: ExpansionMode.BASE
        val seafarersScenario = SeafarersScenario.entries.firstOrNull { it.name == d["seafarersScenario"] }
            ?: SeafarersScenario.NEW_SHORES
        val playerCount = ((d["playerCount"] as? Number)?.toInt() ?: 4).coerceIn(3, 4)
        val vpTarget = ((d["vpTarget"] as? Number)?.toInt() ?: expansionMode.defaultVp).coerceIn(6, 20)
        val aiDifficulty = AiDifficulty.entries.firstOrNull { it.name == d["aiDifficulty"] } ?: AiDifficulty.MEDIUM
        val aiSpeed = AiSpeed.entries.firstOrNull { it.name == d["aiSpeed"] } ?: AiSpeed.NORMAL

        val randObj = d["randomizerConfig"] as? Map<String, Any?> ?: emptyMap()
        val randCfg = BoardRandomizerConfig(
            randomizeHexes = (randObj["randomizeHexes"] as? Boolean) ?: true,
            randomizeNumbers = (randObj["randomizeNumbers"] as? Boolean) ?: true,
            randomizePorts = (randObj["randomizePorts"] as? Boolean) ?: true,
            preventAdjacentHotNumbers = (randObj["preventAdjacentHotNumbers"] as? Boolean) ?: true
        )

        val memberUids = (d["memberUids"] as? List<Any?>)?.mapNotNull { it as? String } ?: emptyList()
        val seats = (d["seats"] as? List<Any?>)?.mapIndexedNotNull { idx, raw ->
            val m = raw as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val sIdx = (m["seatIndex"] as? Number)?.toInt() ?: idx
            OnlineSeatInfo(
                seatIndex = sIdx,
                slotMode = OnlineSeatSlotMode.fromRaw(m["slotMode"] as? String),
                uid = (m["uid"] as? String) ?: "",
                name = (m["name"] as? String) ?: "Player ${sIdx + 1}",
                tokenColor = TokenColor.fromNameOrDefault(m["tokenColor"] as? String, sIdx),
                ready = (m["ready"] as? Boolean) ?: false
            )
        } ?: emptyList()

        val boardObj = d["previewBoard"] as? Map<String, Any?>
        val previewBoard = boardObj?.let { b ->
            val terrains = (b["hexTerrains"] as? List<Any?>)?.mapNotNull { raw ->
                (raw as? String)?.let { n -> TerrainType.entries.firstOrNull { it.name == n } }
            }
            val numbers = (b["hexNumbers"] as? List<Any?>)?.map { (it as? Number)?.toInt() }
            val fogs = (b["hexIsFog"] as? List<Any?>)?.map { (it as? Boolean) ?: false }
            val harbors = (b["harborTypes"] as? List<Any?>)?.mapNotNull { raw ->
                (raw as? String)?.let { n -> HarborType.entries.firstOrNull { it.name == n } }
            }
            val harborEdgeIds = (b["harborEdgeIds"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }
            if (terrains != null && numbers != null && harbors != null && terrains.isNotEmpty()) {
                runCatching {
                    BoardGenerator.buildBoardFromSavedLayout(
                        terrains = terrains,
                        numbers = numbers,
                        portTypes = harbors,
                        config = randCfg,
                        expansionMode = expansionMode,
                        seafarersScenario = seafarersScenario,
                        hexIsFog = fogs,
                        harborEdgeIds = harborEdgeIds
                    )
                }.getOrNull()
            } else null
        }

        val phase = GamePhase.entries.firstOrNull { it.name == d["phase"] } ?: GamePhase.SETUP
        val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        return OnlineRoomSummary(
            roomCode = roomCode,
            hostUid = hostUid,
            hostName = hostName,
            visibility = visibility,
            status = status,
            expansionMode = expansionMode,
            seafarersScenario = seafarersScenario,
            playerCount = playerCount,
            vpTarget = vpTarget,
            aiDifficulty = aiDifficulty,
            aiSpeed = aiSpeed,
            randomizerConfig = randCfg,
            memberUids = memberUids,
            seats = seats,
            previewBoard = previewBoard,
            turnNumber = (d["turnNumber"] as? Number)?.toInt() ?: 0,
            currentPlayer = (d["currentPlayer"] as? Number)?.toInt() ?: 0,
            phase = phase,
            winnerId = (d["winnerId"] as? Number)?.toInt() ?: -1,
            stateVersion = (d["stateVersion"] as? Number)?.toInt() ?: 0,
            updatedAtMillis = ts?.toDate()?.time ?: 0L
        )
    }
}
