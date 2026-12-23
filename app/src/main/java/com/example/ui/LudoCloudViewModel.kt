package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuditLog
import com.example.data.GameRoom
import com.example.data.LeaderboardEntry
import com.example.data.LudoRepository
import com.example.data.MatchHistoryEntry
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.MoveOption
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LudoCloudViewModel(
    private val repository: LudoRepository,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _selectedRoomCode = MutableStateFlow<String?>(null)
    val selectedRoomCode: StateFlow<String?> = _selectedRoomCode.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("observeProfile")

    val historyState: StateFlow<UiState<List<MatchHistoryEntry>>> =
        repository.observeMatchHistory(currentUserId).toUiStateFlow("observeHistory")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId).toUiStateFlow("observeLeaderboard")

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> =
        repository.observePublicWaitingRooms(currentUserId).toUiStateFlow("observePublicRooms")

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> =
        repository.observeMyRooms(currentUserId).toUiStateFlow("observeMyRooms")

    val activeRoomState: StateFlow<UiState<GameRoom?>> = _selectedRoomCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf<GameRoom?>(null)
            else repository.observeRoom(code, currentUserId)
        }
        .toUiStateFlow("observeActiveRoom")

    val adminRoomsState: StateFlow<UiState<List<GameRoom>>> =
        if (isAdmin) repository.observeAllRoomsForAdmin(currentUserId).toUiStateFlow("observeAdminRooms")
        else flowOf<UiState<List<GameRoom>>>(UiState.Success(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val adminLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        if (isAdmin) repository.observeAdminAuditLogs(currentUserId).toUiStateFlow("observeAdminLogs")
        else flowOf<UiState<List<AdminAuditLog>>>(UiState.Success(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectRoom(roomCode: String?) {
        _selectedRoomCode.value = roomCode?.trim()?.uppercase()?.ifBlank { null }
    }

    fun updateProfile(name: String, avatarIndex: Long) {
        runAction("Profile updated!") {
            repository.updateDisplayProfile(name, avatarIndex)
        }
    }

    fun claimDailyReward() {
        runAction("+250 virtual coins claimed!") {
            repository.claimDailyReward(250L)
        }
    }

    fun recordMatchResult(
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
    ) {
        viewModelScope.launch {
            repository.recordMatchResult(
                mode = mode,
                result = result,
                playerCount = playerCount,
                rank = rank,
                captures = captures,
                sixesRolled = sixesRolled,
                coinsDelta = coinsDelta,
                opponentSummary = opponentSummary,
                roomCode = roomCode,
                customModeUsed = customModeUsed
            )
        }
    }

    fun createOnlineRoom(
        visibility: String,
        mode: GameMode,
        displayName: String,
        rules: GameRules,
        onRoomReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRoom(visibility, mode, displayName, rules)
            _isBusy.value = false
            res.onSuccess { code ->
                _selectedRoomCode.value = code
                _actionMessage.value = "Room $code created!"
                onRoomReady(code)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to create room."
            }
        }
    }

    fun joinOnlineRoom(roomCode: String, displayName: String, onJoined: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoom(roomCode, displayName)
            _isBusy.value = false
            res.onSuccess { code ->
                _selectedRoomCode.value = code
                _actionMessage.value = "Joined room $code!"
                onJoined(code)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not join room."
            }
        }
    }

    fun startRoomNow(roomCode: String) {
        runAction("Match started!") { repository.startRoomNow(roomCode) }
    }

    fun rollRoomDice(roomCode: String, onRolled: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.rollRoomDice(roomCode)
            _isBusy.value = false
            res.onSuccess(onRolled)
                .onFailure { _actionMessage.value = it.message ?: "Unable to roll right now." }
        }
    }

    fun moveRoomToken(roomCode: String, move: MoveOption, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.moveRoomToken(roomCode, move)
            _isBusy.value = false
            res.onSuccess { onDone() }
                .onFailure { _actionMessage.value = it.message ?: "Unable to move token." }
        }
    }

    fun adminToggleCustomDice(roomCode: String, enabled: Boolean) {
        runAction(if (enabled) "Custom dice enabled on $roomCode" else "Custom dice disabled on $roomCode") {
            repository.adminToggleCustomDice(roomCode, enabled)
        }
    }

    fun adminSetForcedDice(roomCode: String, value: Int) {
        runAction(if (value == 0) "Cleared manual die on $roomCode" else "Queued next roll = $value on $roomCode") {
            repository.adminSetForcedDice(roomCode, value)
        }
    }

    fun adminUpdateRules(
        roomCode: String,
        fastMode: Boolean,
        extraTurnOnSix: Boolean,
        threeSixPenalty: Boolean,
        safeStarsEnabled: Boolean
    ) {
        runAction("Updated rules on $roomCode") {
            repository.adminUpdateRoomRules(roomCode, fastMode, extraTurnOnSix, threeSixPenalty, safeStarsEnabled)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { _actionMessage.value = successMessage }
                .onFailure { _actionMessage.value = it.message ?: "Action failed." }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("LudoCloudVM", "Error in $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load data."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
