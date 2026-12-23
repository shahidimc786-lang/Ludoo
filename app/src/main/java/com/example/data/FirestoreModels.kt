package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Royal Player",
    val avatarIndex: Long = 0L,
    val coins: Long = 1000L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val matchesPlayed: Long = 0L,
    val captures: Long = 0L,
    val sixesRolled: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarIndex: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val coins: Long = 1000L,
    val rating: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchHistoryEntry(
    @DocumentId val id: String = "",
    val mode: String = "OFFLINE_AI",
    val result: String = "LOSS",
    val playerCount: Long = 4L,
    val rank: Long = 1L,
    val captures: Long = 0L,
    val sixesRolled: Long = 0L,
    val coinsDelta: Long = 0L,
    val opponentSummary: String = "",
    val roomCode: String = "",
    val customModeUsed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val visibility: String = "PRIVATE",
    val mode: String = "ONE_VS_ONE",
    val status: String = "WAITING",
    val maxPlayers: Long = 2L,
    val memberUids: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    val playerColors: List<String> = emptyList(),
    val playerTeams: List<Long> = emptyList(),
    val tokenPositions: List<Long> = List(16) { -1L },
    val currentTurnSlot: Long = 0L,
    val turnPhase: String = "ROLL",
    val diceValue: Long = 0L,
    val consecutiveSixes: Long = 0L,
    val lastDiceRollId: Long = 0L,
    val recentRolls: List<Long> = emptyList(),
    val lastActionText: String = "Waiting for players...",
    val winnerSlot: Long = -1L,
    val winnerTeam: Long = -1L,
    val customDiceEnabled: Boolean = false,
    val forcedNextDice: Long = 0L,
    val fastMode: Boolean = false,
    val extraTurnOnSix: Boolean = true,
    val threeSixPenalty: Boolean = true,
    val safeStarsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val actionType: String = "",
    val roomCode: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
