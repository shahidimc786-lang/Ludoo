package com.example.game

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages a live Offline Ludo game session (Pass & Play, vs AI, 1v1, 3P, 4P, 2v2 Teams)
 * with animated dice tumble, step-by-step pawn hopping, sound effects, and smart AI turns.
 */
class OfflineGameController(
    private val scope: CoroutineScope,
    private val soundManager: SoundManager,
    private val onMatchFinished: (mode: GameMode, won: Boolean, rank: Int, captures: Int, sixes: Int, coinsDelta: Int, opponentSummary: String) -> Unit
) {
    private val _state = MutableStateFlow(LudoGameState())
    val state: StateFlow<LudoGameState> = _state.asStateFlow()

    private val _isDiceRolling = MutableStateFlow(false)
    val isDiceRolling: StateFlow<Boolean> = _isDiceRolling.asStateFlow()

    private var activeJob: Job? = null
    private var recordedGameOver = false

    fun startNewGame(mode: GameMode, humanName: String, rules: GameRules = GameRules()) {
        activeJob?.cancel()
        recordedGameOver = false
        _isDiceRolling.value = false
        _state.value = LudoEngine.createOfflineGame(mode, humanName, rules)
        scheduleAiTurnIfNeeded()
    }

    fun rollDice() {
        val current = _state.value
        if (current.phase != GamePhase.ROLL || _isDiceRolling.value) return
        if (current.currentPlayer?.isBot == true) return
        performDiceRoll()
    }

    fun selectMove(move: MoveOption) {
        val current = _state.value
        if (current.phase != GamePhase.MOVE) return
        if (current.currentPlayer?.isBot == true) return
        if (current.validMoves.none { it.slotIndex == move.slotIndex && it.tokenIndex == move.tokenIndex }) return
        animateAndApplyMove(move)
    }

    private fun performDiceRoll() {
        activeJob?.cancel()
        activeJob = scope.launch {
            _isDiceRolling.value = true
            soundManager.playDiceRoll()
            delay(460)
            val rolled = LudoEngine.fairRollDice()
            val afterRoll = LudoEngine.applyDiceRoll(_state.value, rolled)
            _state.value = afterRoll
            _isDiceRolling.value = false

            when (afterRoll.phase) {
                GamePhase.MOVE -> {
                    val active = afterRoll.currentPlayer
                    if (active?.isBot == true) {
                        delay(420)
                        animateAndApplyMove(LudoEngine.pickBestAiMove(afterRoll))
                    } else if (afterRoll.validMoves.size == 1) {
                        delay(300)
                        animateAndApplyMove(afterRoll.validMoves.first())
                    }
                }
                GamePhase.ROLL -> {
                    delay(520)
                    scheduleAiTurnIfNeeded()
                }
                else -> Unit
            }
        }
    }

    private fun animateAndApplyMove(move: MoveOption) {
        activeJob?.cancel()
        activeJob = scope.launch {
            val baseState = _state.value
            val prevCaptures = baseState.lastCaptureBurst
            val prevHomes = baseState.lastHomeBurst

            _state.value = baseState.copy(phase = GamePhase.ANIMATING, validMoves = emptyList())

            // Step-by-step hopping animation
            if (move.willUnlock) {
                soundManager.playUnlock()
                _state.value = _state.value.copy(
                    players = _state.value.players.map { p ->
                        if (p.slotIndex == move.slotIndex) {
                            p.copy(tokens = p.tokens.toMutableList().apply { set(move.tokenIndex, 0) })
                        } else p
                    }
                )
                delay(200)
            } else {
                var step = move.fromStep
                while (step < move.toStep) {
                    step++
                    soundManager.playHop()
                    _state.value = _state.value.copy(
                        players = _state.value.players.map { p ->
                            if (p.slotIndex == move.slotIndex) {
                                p.copy(tokens = p.tokens.toMutableList().apply { set(move.tokenIndex, step) })
                            } else p
                        }
                    )
                    delay(125)
                }
            }

            // Apply final authoritative move rules on the pre-animation snapshot
            val finalState = LudoEngine.applyMove(baseState, move)
            _state.value = finalState

            if (finalState.lastCaptureBurst > prevCaptures) {
                soundManager.playCapture()
            } else if (finalState.lastHomeBurst > prevHomes) {
                soundManager.playHome()
            }

            if (finalState.phase == GamePhase.GAME_OVER) {
                soundManager.playVictory()
                if (!recordedGameOver) {
                    recordedGameOver = true
                    val p0 = finalState.players.firstOrNull()
                    val won = if (finalState.mode.isTeamMode) {
                        finalState.winnerTeam == (p0?.team ?: 0)
                    } else {
                        finalState.winnerSlot == 0
                    }
                    val coinsDelta = if (won) 200 else 35
                    val opponents = finalState.players.drop(1).joinToString(", ") { it.name }.take(120)
                    onMatchFinished(
                        finalState.mode,
                        won,
                        if (won) 1 else 2,
                        p0?.captures ?: 0,
                        p0?.sixesRolled ?: 0,
                        coinsDelta,
                        opponents
                    )
                }
            } else {
                delay(320)
                scheduleAiTurnIfNeeded()
            }
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        val current = _state.value
        if (current.phase == GamePhase.ROLL && current.currentPlayer?.isBot == true) {
            activeJob?.cancel()
            activeJob = scope.launch {
                delay(560)
                performDiceRoll()
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
    }
}
