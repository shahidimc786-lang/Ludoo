package com.example.data

import android.content.Context
import com.example.R
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameRules
import com.example.game.LudoColor
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.MoveOption
import com.example.game.PlayerSlot
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_BOOTSTRAP_EMAIL = "SHAHIDIMC786@gmail.com"

class LudoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // --- USER PROFILE & STATS ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    suspend fun ensureUserProfile(displayNameHint: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayNameHint.trim().take(36).ifBlank { "Royal Player" }
                val profile = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarIndex" to 0L,
                    "coins" to 1000L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "matchesPlayed" to 0L,
                    "captures" to 0L,
                    "sixesRolled" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(profile).await()
                syncLeaderboardEntry(uid, safeName, 0L, 0L, 0L, 1000L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayProfile(displayName: String, avatarIndex: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(36).ifBlank { "Royal Player" }
            val safeAvatar = avatarIndex.coerceIn(0L, 11L)
            val ref = db.collection("users").document(uid)
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarIndex" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val snap = ref.get().await()
            val wins = snap.getLong("wins") ?: 0L
            val played = snap.getLong("matchesPlayed") ?: 0L
            val coins = snap.getLong("coins") ?: 1000L
            syncLeaderboardEntry(uid, cleanName, safeAvatar, wins, played, coins)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        mode: String,
        result: String,
        playerCount: Int,
        rank: Int,
        captures: Int,
        sixesRolled: Int,
        coinsDelta: Int,
        opponentSummary: String,
        roomCode: String = "",
        customModeUsed: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val historyRef = userRef.collection("matchHistory").document()

            val payload = mapOf(
                "mode" to mode,
                "result" to result,
                "playerCount" to playerCount.coerceIn(2, 4).toLong(),
                "rank" to rank.coerceIn(1, 4).toLong(),
                "captures" to captures.coerceIn(0, 200).toLong(),
                "sixesRolled" to sixesRolled.coerceIn(0, 500).toLong(),
                "coinsDelta" to coinsDelta.coerceIn(-100000, 100000).toLong(),
                "opponentSummary" to opponentSummary.take(150),
                "roomCode" to roomCode.take(12),
                "customModeUsed" to customModeUsed,
                "createdAt" to FieldValue.serverTimestamp()
            )
            historyRef.set(payload).await()

            val won = result == "WIN" || result == "TEAM_WIN"
            val userSnap = userRef.get().await()
            val curCoins = userSnap.getLong("coins") ?: 1000L
            val curWins = userSnap.getLong("wins") ?: 0L
            val curLosses = userSnap.getLong("losses") ?: 0L
            val curPlayed = userSnap.getLong("matchesPlayed") ?: 0L
            val curCaps = userSnap.getLong("captures") ?: 0L
            val curSixes = userSnap.getLong("sixesRolled") ?: 0L
            val curName = (userSnap.getString("displayName") ?: "Royal Player").take(36)
            val curAvatar = userSnap.getLong("avatarIndex") ?: 0L

            val newCoins = (curCoins + coinsDelta).coerceAtLeast(0L)
            val newWins = curWins + if (won) 1L else 0L
            val newLosses = curLosses + if (won) 0L else 1L
            val newPlayed = curPlayed + 1L

            userRef.update(
                mapOf(
                    "coins" to newCoins,
                    "wins" to newWins,
                    "losses" to newLosses,
                    "matchesPlayed" to newPlayed,
                    "captures" to (curCaps + captures.coerceAtLeast(0)),
                    "sixesRolled" to (curSixes + sixesRolled.coerceAtLeast(0)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(uid, curName, curAvatar, newWins, newPlayed, newCoins)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        displayName: String,
        avatarIndex: Long,
        wins: Long,
        matchesPlayed: Long,
        coins: Long
    ) {
        val rating = (wins * 120L) + (matchesPlayed * 15L) + (coins / 25L)
        val entry = mapOf(
            "userId" to uid,
            "displayName" to displayName.take(36).ifBlank { "Player" },
            "avatarIndex" to avatarIndex.coerceIn(0L, 11L),
            "wins" to wins.coerceAtLeast(0L),
            "matchesPlayed" to matchesPlayed.coerceAtLeast(0L),
            "coins" to coins.coerceAtLeast(0L),
            "rating" to rating.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("leaderboard").document(uid).set(entry).await()
    }

    suspend fun claimDailyReward(bonusCoins: Long = 250L): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "coins" to FieldValue.increment(bonusCoins),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val snap = userRef.get().await()
            syncLeaderboardEntry(
                uid = uid,
                displayName = snap.getString("displayName") ?: "Royal Player",
                avatarIndex = snap.getLong("avatarIndex") ?: 0L,
                wins = snap.getLong("wins") ?: 0L,
                matchesPlayed = snap.getLong("matchesPlayed") ?: 0L,
                coins = snap.getLong("coins") ?: 1000L
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- HISTORY & LEADERBOARD ---

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryEntry>> =
        db.collection("users").document(userId).collection("matchHistory")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(MatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "users/$userId/matchHistory", userId)
                throw error
            }

    fun observeLeaderboard(currentUid: String): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy("rating", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "leaderboard", currentUid)
                throw error
            }

    // --- ONLINE MULTIPLAYER ROOMS ---

    fun observePublicWaitingRooms(currentUid: String): Flow<List<GameRoom>> =
        db.collection("rooms")
            .whereEqualTo("visibility", "PUBLIC")
            .whereEqualTo("status", "WAITING")
            .snapshots()
            .map { snap ->
                snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "rooms", currentUid)
                throw error
            }

    fun observeMyRooms(currentUid: String): Flow<List<GameRoom>> =
        db.collection("rooms")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "rooms", currentUid)
                throw error
            }

    fun observeRoom(roomCode: String, currentUid: String): Flow<GameRoom?> =
        db.collection("rooms").document(roomCode.uppercase())
            .snapshots()
            .map { snap ->
                snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.GET, "rooms/$roomCode", currentUid)
                throw error
            }

    suspend fun createRoom(
        visibility: String,
        mode: GameMode,
        displayName: String,
        rules: GameRules = GameRules()
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val roomCode = LudoEngine.generateRoomCode()
        val roomMode = when (mode) {
            GameMode.ONLINE_1V1 -> "ONE_VS_ONE"
            GameMode.ONLINE_2V2 -> "TWO_VS_TWO"
            else -> "FOUR_PLAYER"
        }
        val maxPlayers = if (roomMode == "ONE_VS_ONE") 2L else 4L
        val cleanName = displayName.trim().take(28).ifBlank { "Host" }
        val payload = mapOf(
            "roomCode" to roomCode,
            "hostUid" to uid,
            "visibility" to if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE",
            "mode" to roomMode,
            "status" to "WAITING",
            "maxPlayers" to maxPlayers,
            "memberUids" to listOf(uid),
            "playerNames" to listOf(cleanName),
            "playerColors" to listOf("RED"),
            "playerTeams" to listOf(0L),
            "tokenPositions" to List(16) { -1L },
            "currentTurnSlot" to 0L,
            "turnPhase" to "ROLL",
            "diceValue" to 0L,
            "consecutiveSixes" to 0L,
            "lastDiceRollId" to 0L,
            "recentRolls" to emptyList<Long>(),
            "lastActionText" to "$cleanName created room $roomCode. Waiting for players...",
            "winnerSlot" to -1L,
            "winnerTeam" to -1L,
            "customDiceEnabled" to false,
            "forcedNextDice" to 0L,
            "fastMode" to rules.fastMode,
            "extraTurnOnSix" to rules.extraTurnOnSix,
            "threeSixPenalty" to rules.threeSixPenalty,
            "safeStarsEnabled" to rules.safeStarsEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("rooms").document(roomCode).set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCodeInput: String, displayName: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val roomCode = roomCodeInput.trim().uppercase()
        if (roomCode.length !in 4..12 || !roomCode.matches(Regex("^[A-Z0-9]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        val cleanName = displayName.trim().take(28).ifBlank { "Player" }
        val docRef = db.collection("rooms").document(roomCode)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) error("Room $roomCode not found.")
                val room = snap.toObject(GameRoom::class.java) ?: error("Invalid room data.")
                if (uid in room.memberUids) return@runTransaction roomCode
                if (room.status != "WAITING") error("Match already started.")
                if (room.memberUids.size >= room.maxPlayers.toInt()) error("Room is full.")

                val nextIdx = room.memberUids.size
                val color = when {
                    room.mode == "ONE_VS_ONE" -> if (nextIdx == 0) "RED" else "YELLOW"
                    else -> listOf("RED", "GREEN", "YELLOW", "BLUE")[nextIdx]
                }
                val team = when {
                    room.mode == "TWO_VS_TWO" -> if (nextIdx == 0 || nextIdx == 2) 0L else 1L
                    else -> nextIdx.toLong()
                }
                val newMembers = room.memberUids + uid
                val newNames = room.playerNames + cleanName
                val newColors = room.playerColors + color
                val newTeams = room.playerTeams + team
                val newStatus = if (newMembers.size >= room.maxPlayers.toInt()) "PLAYING" else "WAITING"
                val msg = if (newStatus == "PLAYING") {
                    "$cleanName joined! Match is LIVE!"
                } else {
                    "$cleanName joined (${newMembers.size}/${room.maxPlayers})."
                }

                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "playerNames" to newNames,
                        "playerColors" to newColors,
                        "playerTeams" to newTeams,
                        "status" to newStatus,
                        "lastActionText" to msg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                roomCode
            }.await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun startRoomNow(roomCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("rooms").document(roomCode)
        return try {
            val snap = docRef.get().await()
            val room = snap.toObject(GameRoom::class.java) ?: return Result.failure(IllegalStateException("Room missing"))
            if (room.hostUid != uid) return Result.failure(IllegalStateException("Only host can start."))
            if (room.memberUids.size < 2) return Result.failure(IllegalStateException("Need at least 2 players."))
            docRef.update(
                mapOf(
                    "status" to "PLAYING",
                    "lastActionText" to "Host started the match! Roll to begin.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun rollRoomDice(roomCode: String): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("rooms").document(roomCode)
        return try {
            val rolledValue = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val room = snap.toObject(GameRoom::class.java) ?: error("Room not found")
                if (room.status != "PLAYING") error("Match is not active.")
                if (room.turnPhase != "ROLL") error("Move your token first.")
                val slotIdx = room.currentTurnSlot.toInt()
                if (room.memberUids.getOrNull(slotIdx) != uid) error("Not your turn.")

                val useForced = room.visibility == "PRIVATE" && room.customDiceEnabled && room.forcedNextDice in 1L..6L
                val rolled = if (useForced) room.forcedNextDice.toInt() else LudoEngine.fairRollDice()
                val engineState = roomToGameState(room)
                val nextState = LudoEngine.applyDiceRoll(engineState, rolled)

                val updates = mutableMapOf<String, Any>(
                    "diceValue" to rolled.toLong(),
                    "consecutiveSixes" to nextState.consecutiveSixes.toLong(),
                    "lastDiceRollId" to (room.lastDiceRollId + 1L),
                    "recentRolls" to nextState.recentRolls.map { it.toLong() },
                    "currentTurnSlot" to nextState.currentTurnSlot.toLong(),
                    "turnPhase" to if (nextState.phase == GamePhase.MOVE) "MOVE" else "ROLL",
                    "lastActionText" to nextState.statusMessage.take(155),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (useForced) updates["forcedNextDice"] = 0L
                tx.update(docRef, updates)
                rolled
            }.await()
            Result.success(rolledValue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun moveRoomToken(roomCode: String, move: MoveOption): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("rooms").document(roomCode)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val room = snap.toObject(GameRoom::class.java) ?: error("Room not found")
                if (room.status != "PLAYING" || room.turnPhase != "MOVE") error("Not move phase.")
                val turnSlot = room.currentTurnSlot.toInt()
                if (room.memberUids.getOrNull(turnSlot) != uid) error("Not your turn.")

                val engineState = roomToGameState(room)
                val valid = LudoEngine.getValidMoves(engineState, room.diceValue.toInt())
                val matched = valid.firstOrNull {
                    it.slotIndex == move.slotIndex && it.tokenIndex == move.tokenIndex
                } ?: error("Invalid move.")

                val nextState = LudoEngine.applyMove(engineState, matched)
                val flatTokens = MutableList(16) { -1L }
                nextState.players.forEach { p ->
                    p.tokens.forEachIndexed { tIdx, step ->
                        flatTokens[p.slotIndex * 4 + tIdx] = step.toLong()
                    }
                }
                val newStatus = if (nextState.phase == GamePhase.GAME_OVER) "FINISHED" else "PLAYING"
                tx.update(
                    docRef,
                    mapOf(
                        "tokenPositions" to flatTokens,
                        "currentTurnSlot" to nextState.currentTurnSlot.toLong(),
                        "turnPhase" to "ROLL",
                        "consecutiveSixes" to nextState.consecutiveSixes.toLong(),
                        "lastActionText" to nextState.statusMessage.take(155),
                        "status" to newStatus,
                        "winnerSlot" to nextState.winnerSlot.toLong(),
                        "winnerTeam" to nextState.winnerTeam.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    // --- REMOTE ADMIN CONSOLE ---

    fun observeAllRoomsForAdmin(adminUid: String): Flow<List<GameRoom>> =
        db.collection("rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "rooms", adminUid)
                throw error
            }

    fun observeAdminAuditLogs(adminUid: String): Flow<List<AdminAuditLog>> =
        db.collection("adminAuditLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfActiveFirestoreError(error, OperationType.LIST, "adminAuditLogs", adminUid)
                throw error
            }

    suspend fun adminToggleCustomDice(roomCode: String, enabled: Boolean): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val roomRef = db.collection("rooms").document(roomCode)
            val snap = roomRef.get().await()
            val room = snap.toObject(GameRoom::class.java) ?: error("Room not found")
            if (room.visibility != "PRIVATE") error("Custom dice mode is strictly prohibited in PUBLIC matchmaking rooms.")

            roomRef.update(
                mapOf(
                    "customDiceEnabled" to enabled,
                    "forcedNextDice" to 0L,
                    "lastActionText" to if (enabled) {
                        "NOTICE: Custom Dice Mode ENABLED by Admin"
                    } else {
                        "Custom Dice Mode disabled — Fair Random Dice active"
                    },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                adminUid = user.uid,
                adminEmail = user.email ?: "admin",
                actionType = if (enabled) "ENABLE_CUSTOM_DICE" else "DISABLE_CUSTOM_DICE",
                roomCode = roomCode,
                details = "Toggled custom dice mode to $enabled on private match $roomCode"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun adminSetForcedDice(roomCode: String, diceValue: Int): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeValue = diceValue.coerceIn(0, 6)
        return try {
            val roomRef = db.collection("rooms").document(roomCode)
            val snap = roomRef.get().await()
            val room = snap.toObject(GameRoom::class.java) ?: error("Room not found")
            if (room.visibility != "PRIVATE") error("Manual dice forbidden in public matches.")
            if (!room.customDiceEnabled && safeValue != 0) error("Enable Custom Dice Mode first.")

            roomRef.update(
                mapOf(
                    "forcedNextDice" to safeValue.toLong(),
                    "lastActionText" to if (safeValue == 0) {
                        "Next roll reset to random (Custom Mode visible)"
                    } else {
                        "Admin queued next dice value in disclosed Custom Mode"
                    },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                adminUid = user.uid,
                adminEmail = user.email ?: "admin",
                actionType = "SET_FORCED_DICE",
                roomCode = roomCode,
                details = if (safeValue == 0) "Cleared forced die" else "Queued next die = $safeValue"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRoomRules(
        roomCode: String,
        fastMode: Boolean,
        extraTurnOnSix: Boolean,
        threeSixPenalty: Boolean,
        safeStarsEnabled: Boolean
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "fastMode" to fastMode,
                    "extraTurnOnSix" to extraTurnOnSix,
                    "threeSixPenalty" to threeSixPenalty,
                    "safeStarsEnabled" to safeStarsEnabled,
                    "lastActionText" to "Match rules updated by Admin",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                adminUid = user.uid,
                adminEmail = user.email ?: "admin",
                actionType = "UPDATE_RULES",
                roomCode = roomCode,
                details = "fast=$fastMode, extra6=$extraTurnOnSix, 3x6Penalty=$threeSixPenalty, safeStars=$safeStarsEnabled"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        adminUid: String,
        adminEmail: String,
        actionType: String,
        roomCode: String,
        details: String
    ) {
        db.collection("adminAuditLogs").document().set(
            mapOf(
                "adminUid" to adminUid,
                "adminEmail" to adminEmail.take(120),
                "actionType" to actionType.take(60),
                "roomCode" to roomCode.take(16),
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun logIfActiveFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        fun roomToGameState(room: GameRoom): LudoGameState {
            val mode = when (room.mode) {
                "ONE_VS_ONE" -> GameMode.ONLINE_1V1
                "TWO_VS_TWO" -> GameMode.ONLINE_2V2
                else -> GameMode.ONLINE_4P
            }
            val players = room.memberUids.mapIndexed { idx, uid ->
                val colorName = room.playerColors.getOrElse(idx) { listOf("RED", "GREEN", "YELLOW", "BLUE")[idx] }
                val tokens = (0 until 4).map { t ->
                    room.tokenPositions.getOrElse(idx * 4 + t) { -1L }.toInt()
                }
                PlayerSlot(
                    slotIndex = idx,
                    name = room.playerNames.getOrElse(idx) { "Player ${idx + 1}" },
                    color = LudoColor.fromNameSafe(colorName),
                    team = room.playerTeams.getOrElse(idx) { idx.toLong() }.toInt(),
                    isBot = false,
                    uid = uid,
                    tokens = tokens
                )
            }
            val phase = when (room.status) {
                "FINISHED" -> GamePhase.GAME_OVER
                "PLAYING" -> if (room.turnPhase == "MOVE") GamePhase.MOVE else GamePhase.ROLL
                else -> GamePhase.ROLL
            }
            val state = LudoGameState(
                mode = mode,
                players = players,
                currentTurnSlot = room.currentTurnSlot.toInt(),
                phase = phase,
                diceValue = room.diceValue.toInt(),
                consecutiveSixes = room.consecutiveSixes.toInt(),
                rollSequence = room.lastDiceRollId.toInt(),
                recentRolls = room.recentRolls.map { it.toInt() },
                statusMessage = room.lastActionText,
                winnerSlot = room.winnerSlot.toInt(),
                winnerTeam = room.winnerTeam.toInt(),
                rules = GameRules(
                    fastMode = room.fastMode,
                    extraTurnOnSix = room.extraTurnOnSix,
                    threeSixPenalty = room.threeSixPenalty,
                    safeStarsEnabled = room.safeStarsEnabled
                ),
                customDiceActive = room.customDiceEnabled,
                isOnline = true,
                roomCode = room.roomCode
            )
            return if (phase == GamePhase.MOVE && room.diceValue > 0L) {
                state.copy(validMoves = LudoEngine.getValidMoves(state, room.diceValue.toInt()))
            } else {
                state
            }
        }
    }
}
