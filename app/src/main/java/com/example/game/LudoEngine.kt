package com.example.game

import java.security.SecureRandom

/**
 * Pure deterministic Ludo game engine used identically by Offline Pass-and-Play,
 * Smart Computer AI, 2v2 Team Mode, and Online Firestore Room transactions.
 */
object LudoEngine {

    private val secureRandom = SecureRandom()

    fun fairRollDice(): Int = secureRandom.nextInt(6) + 1

    fun createOfflineGame(
        mode: GameMode,
        humanName: String,
        rules: GameRules = GameRules()
    ): LudoGameState {
        val playerName = humanName.ifBlank { "Royal You" }
        val players = when (mode) {
            GameMode.OFFLINE_1V1 -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Player 2", LudoColor.YELLOW, team = 1, isBot = false)
            )
            GameMode.AI_1V1 -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Crown Bot", LudoColor.YELLOW, team = 1, isBot = true)
            )
            GameMode.OFFLINE_3P -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Player 2", LudoColor.GREEN, team = 1, isBot = false),
                PlayerSlot(2, "Player 3", LudoColor.YELLOW, team = 2, isBot = false)
            )
            GameMode.AI_3P -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Emerald Bot", LudoColor.GREEN, team = 1, isBot = true),
                PlayerSlot(2, "Gold Bot", LudoColor.YELLOW, team = 2, isBot = true)
            )
            GameMode.OFFLINE_4P -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Player 2", LudoColor.GREEN, team = 1, isBot = false),
                PlayerSlot(2, "Player 3", LudoColor.YELLOW, team = 2, isBot = false),
                PlayerSlot(3, "Player 4", LudoColor.BLUE, team = 3, isBot = false)
            )
            GameMode.AI_4P -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Emerald Bot", LudoColor.GREEN, team = 1, isBot = true),
                PlayerSlot(2, "Gold Bot", LudoColor.YELLOW, team = 2, isBot = true),
                PlayerSlot(3, "Sapphire Bot", LudoColor.BLUE, team = 3, isBot = true)
            )
            GameMode.OFFLINE_2V2 -> listOf(
                PlayerSlot(0, "$playerName (T1)", LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Jade 1 (T2)", LudoColor.GREEN, team = 1, isBot = false),
                PlayerSlot(2, "Gold 2 (T1)", LudoColor.YELLOW, team = 0, isBot = false),
                PlayerSlot(3, "Jade 2 (T2)", LudoColor.BLUE, team = 1, isBot = false)
            )
            GameMode.AI_2V2 -> listOf(
                PlayerSlot(0, "$playerName (T1)", LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Emerald Bot (T2)", LudoColor.GREEN, team = 1, isBot = true),
                PlayerSlot(2, "Ally Gold (T1)", LudoColor.YELLOW, team = 0, isBot = true),
                PlayerSlot(3, "Sapphire Bot (T2)", LudoColor.BLUE, team = 1, isBot = true)
            )
            else -> listOf(
                PlayerSlot(0, playerName, LudoColor.RED, team = 0, isBot = false),
                PlayerSlot(1, "Emerald Bot", LudoColor.GREEN, team = 1, isBot = true),
                PlayerSlot(2, "Gold Bot", LudoColor.YELLOW, team = 2, isBot = true),
                PlayerSlot(3, "Sapphire Bot", LudoColor.BLUE, team = 3, isBot = true)
            )
        }
        return LudoGameState(
            mode = mode,
            players = players,
            currentTurnSlot = players.first().slotIndex,
            phase = GamePhase.ROLL,
            statusMessage = "${players.first().name}'s turn — Roll the die!",
            rules = rules
        )
    }

    /** Computes all legal moves for the active player (or their teammate if finished in 2v2). */
    fun getValidMoves(
        state: LudoGameState,
        dice: Int
    ): List<MoveOption> {
        val active = state.currentPlayer ?: return emptyList()
        val targetSlot = if (state.mode.isTeamMode && active.hasFinishedAll) {
            state.players.firstOrNull { it.team == active.team && !it.hasFinishedAll } ?: return emptyList()
        } else {
            active
        }

        val canUnlockOnOne = state.rules.fastMode && dice == 1
        val moves = mutableListOf<MoveOption>()

        targetSlot.tokens.forEachIndexed { tokenIndex, currentStep ->
            if (currentStep >= LudoBoardGeometry.HOME_STEP) return@forEachIndexed
            if (currentStep < 0) {
                if (dice == 6 || canUnlockOnOne) {
                    moves.add(
                        MoveOption(
                            slotIndex = targetSlot.slotIndex,
                            tokenIndex = tokenIndex,
                            fromStep = -1,
                            toStep = 0,
                            willUnlock = true
                        )
                    )
                }
            } else {
                val dest = currentStep + dice
                if (dest <= LudoBoardGeometry.HOME_STEP) {
                    val willHome = dest == LudoBoardGeometry.HOME_STEP
                    val willCapture = !willHome && checkCaptureTarget(
                        players = state.players,
                        mover = targetSlot,
                        destRelativeStep = dest,
                        isTeamMode = state.mode.isTeamMode,
                        safeStarsEnabled = state.rules.safeStarsEnabled
                    ).isNotEmpty()
                    moves.add(
                        MoveOption(
                            slotIndex = targetSlot.slotIndex,
                            tokenIndex = tokenIndex,
                            fromStep = currentStep,
                            toStep = dest,
                            willCapture = willCapture,
                            willReachHome = willHome
                        )
                    )
                }
            }
        }
        return moves
    }

    /** Returns list of (opponentSlotIndex, opponentTokenIndex) pairs that would be captured. */
    fun checkCaptureTarget(
        players: List<PlayerSlot>,
        mover: PlayerSlot,
        destRelativeStep: Int,
        isTeamMode: Boolean,
        safeStarsEnabled: Boolean
    ): List<Pair<Int, Int>> {
        val destGlobal = LudoBoardGeometry.toGlobalIndex(mover.color, destRelativeStep) ?: return emptyList()
        if (LudoBoardGeometry.isSafeGlobal(destGlobal, safeStarsEnabled)) return emptyList()

        val targets = mutableListOf<Pair<Int, Int>>()
        for (other in players) {
            if (other.slotIndex == mover.slotIndex) continue
            if (isTeamMode && other.team == mover.team) continue
            other.tokens.forEachIndexed { tIdx, step ->
                val otherGlobal = LudoBoardGeometry.toGlobalIndex(other.color, step)
                if (otherGlobal == destGlobal) {
                    targets.add(other.slotIndex to tIdx)
                }
            }
        }
        return targets
    }

    /** Applies a rolled die value and returns the updated state (before token move). */
    fun applyDiceRoll(state: LudoGameState, rolled: Int): LudoGameState {
        val current = state.currentPlayer ?: return state
        val newRecent = (listOf(rolled) + state.recentRolls).take(12)
        val newSixes = if (rolled == 6) state.consecutiveSixes + 1 else 0
        val updatedPlayers = state.players.map {
            if (it.slotIndex == current.slotIndex && rolled == 6) {
                it.copy(sixesRolled = it.sixesRolled + 1)
            } else it
        }

        val withDice = state.copy(
            players = updatedPlayers,
            diceValue = rolled,
            consecutiveSixes = newSixes,
            rollSequence = state.rollSequence + 1,
            recentRolls = newRecent
        )

        // Optional three consecutive sixes penalty
        if (state.rules.threeSixPenalty && newSixes >= 3) {
            val nextSlot = findNextTurnSlot(withDice)
            val nextName = withDice.players.firstOrNull { it.slotIndex == nextSlot }?.name ?: "Next"
            return withDice.copy(
                currentTurnSlot = nextSlot,
                consecutiveSixes = 0,
                phase = GamePhase.ROLL,
                validMoves = emptyList(),
                statusMessage = "${current.name} rolled three 6s! Turn forfeited to $nextName."
            )
        }

        val validMoves = getValidMoves(withDice, rolled)
        return if (validMoves.isEmpty()) {
            val keepTurn = rolled == 6 && state.rules.extraTurnOnSix
            if (keepTurn) {
                withDice.copy(
                    phase = GamePhase.ROLL,
                    validMoves = emptyList(),
                    statusMessage = "${current.name} rolled 6, no moves — roll again!"
                )
            } else {
                val nextSlot = findNextTurnSlot(withDice)
                val nextName = withDice.players.firstOrNull { it.slotIndex == nextSlot }?.name ?: "Next"
                withDice.copy(
                    currentTurnSlot = nextSlot,
                    consecutiveSixes = 0,
                    phase = GamePhase.ROLL,
                    validMoves = emptyList(),
                    statusMessage = "${current.name} rolled $rolled — no moves. $nextName's turn!"
                )
            }
        } else {
            withDice.copy(
                phase = GamePhase.MOVE,
                validMoves = validMoves,
                statusMessage = if (validMoves.size == 1) {
                    "${current.name} rolled $rolled! Moving token..."
                } else {
                    "${current.name} rolled $rolled! Choose a highlighted token."
                }
            )
        }
    }

    /** Applies a validated token move, handling captures, home crown, extra turns & win detection. */
    fun applyMove(state: LudoGameState, move: MoveOption): LudoGameState {
        val roller = state.currentPlayer ?: return state
        val mover = state.players.firstOrNull { it.slotIndex == move.slotIndex } ?: return state

        val capturedTargets = if (move.toStep < LudoBoardGeometry.HOME_STEP && !move.willUnlock) {
            checkCaptureTarget(
                players = state.players,
                mover = mover,
                destRelativeStep = move.toStep,
                isTeamMode = state.mode.isTeamMode,
                safeStarsEnabled = state.rules.safeStarsEnabled
            )
        } else emptyList()

        val didCapture = capturedTargets.isNotEmpty()
        val didReachHome = move.toStep == LudoBoardGeometry.HOME_STEP

        val nextRankStart = (state.players.maxOfOrNull { it.finishRank } ?: 0) + 1
        var updatedPlayers = state.players.map { p ->
            when {
                p.slotIndex == mover.slotIndex -> {
                    val newTokens = p.tokens.toMutableList().apply { set(move.tokenIndex, move.toStep) }
                    val finishedNow = p.finishRank == 0 && newTokens.all { it >= LudoBoardGeometry.HOME_STEP }
                    p.copy(
                        tokens = newTokens,
                        captures = p.captures + if (didCapture) capturedTargets.size else 0,
                        finishRank = if (finishedNow) nextRankStart else p.finishRank
                    )
                }
                else -> {
                    val hits = capturedTargets.filter { it.first == p.slotIndex }.map { it.second }
                    if (hits.isNotEmpty()) {
                        val newTokens = p.tokens.toMutableList()
                        hits.forEach { newTokens[it] = -1 }
                        p.copy(tokens = newTokens)
                    } else p
                }
            }
        }

        // Check win condition (individual or 2v2 team)
        if (state.mode.isTeamMode) {
            val team0Done = updatedPlayers.filter { it.team == 0 }.all { it.hasFinishedAll }
            val team1Done = updatedPlayers.filter { it.team == 1 }.all { it.hasFinishedAll }
            if (team0Done || team1Done) {
                val winTeam = if (team0Done) 0 else 1
                val winLabel = if (winTeam == 0) "Team Gold (Red & Yellow)" else "Team Jade (Green & Blue)"
                return state.copy(
                    players = updatedPlayers,
                    phase = GamePhase.GAME_OVER,
                    validMoves = emptyList(),
                    winnerTeam = winTeam,
                    winnerSlot = updatedPlayers.first { it.team == winTeam }.slotIndex,
                    lastCaptureBurst = if (didCapture) state.lastCaptureBurst + 1 else state.lastCaptureBurst,
                    lastHomeBurst = if (didReachHome) state.lastHomeBurst + 1 else state.lastHomeBurst,
                    statusMessage = "Victory! $winLabel wins the match!"
                )
            }
        } else {
            val finishedMover = updatedPlayers.first { it.slotIndex == mover.slotIndex }
            if (finishedMover.hasFinishedAll) {
                return state.copy(
                    players = updatedPlayers,
                    phase = GamePhase.GAME_OVER,
                    validMoves = emptyList(),
                    winnerSlot = finishedMover.slotIndex,
                    lastHomeBurst = state.lastHomeBurst + 1,
                    statusMessage = "Crown Winner! ${finishedMover.name} finished all 4 tokens!"
                )
            }
        }

        val bonusTurn = didCapture || didReachHome || (state.diceValue == 6 && state.rules.extraTurnOnSix)
        val nextSlot = if (bonusTurn) {
            // If current roller just finished all tokens in 2v2, they continue rolling to help teammate
            roller.slotIndex
        } else {
            findNextTurnSlot(state.copy(players = updatedPlayers))
        }
        val nextName = updatedPlayers.firstOrNull { it.slotIndex == nextSlot }?.name ?: "Next"

        val msg = when {
            didCapture && didReachHome -> "${mover.name} captured & reached HOME! Roll again!"
            didCapture -> "${mover.name} CAPTURED an opponent token! Bonus roll!"
            didReachHome -> "${mover.name} reached HOME! Bonus roll!"
            move.willUnlock -> "${mover.name} unlocked a token! ${if (bonusTurn) "Bonus roll!" else "$nextName's turn!"}"
            bonusTurn -> "${roller.name} gets a bonus roll!"
            else -> "$nextName's turn — Roll the die!"
        }

        return state.copy(
            players = updatedPlayers,
            currentTurnSlot = nextSlot,
            consecutiveSixes = if (bonusTurn && state.diceValue == 6) state.consecutiveSixes else 0,
            phase = GamePhase.ROLL,
            validMoves = emptyList(),
            lastCaptureBurst = if (didCapture) state.lastCaptureBurst + 1 else state.lastCaptureBurst,
            lastHomeBurst = if (didReachHome) state.lastHomeBurst + 1 else state.lastHomeBurst,
            statusMessage = msg
        )
    }

    fun findNextTurnSlot(state: LudoGameState): Int {
        val count = state.players.size
        if (count == 0) return 0
        val currentIdx = state.players.indexOfFirst { it.slotIndex == state.currentTurnSlot }.coerceAtLeast(0)
        for (offset in 1..count) {
            val candidate = state.players[(currentIdx + offset) % count]
            if (!candidate.hasFinishedAll) return candidate.slotIndex
            if (state.mode.isTeamMode && state.players.any { it.team == candidate.team && !it.hasFinishedAll }) {
                return candidate.slotIndex
            }
        }
        return state.players[currentIdx].slotIndex
    }

    /** Smart tactical AI move selection. */
    fun pickBestAiMove(state: LudoGameState): MoveOption {
        val moves = state.validMoves
        if (moves.size == 1) return moves.first()
        val activeMover = state.players.firstOrNull { it.slotIndex == moves.first().slotIndex }
            ?: return moves.first()

        return moves.maxByOrNull { move ->
            var score = 0
            if (move.willReachHome) score += 1000
            if (move.willCapture) score += 650
            if (move.willUnlock) score += 320
            if (move.toStep in 51..55) score += 260
            val destGlobal = LudoBoardGeometry.toGlobalIndex(activeMover.color, move.toStep)
            if (destGlobal != null && LudoBoardGeometry.isSafeGlobal(destGlobal, state.rules.safeStarsEnabled)) {
                score += 180
            }
            // Prefer moving tokens that are currently exposed to an opponent behind within 6 steps
            val currentGlobal = LudoBoardGeometry.toGlobalIndex(activeMover.color, move.fromStep)
            if (currentGlobal != null && !LudoBoardGeometry.isSafeGlobal(currentGlobal, state.rules.safeStarsEnabled)) {
                if (isThreatened(state.players, activeMover, currentGlobal, state.mode.isTeamMode)) {
                    score += 210
                }
            }
            // Slightly prefer advancing leading tokens
            score += move.toStep * 3
            score
        } ?: moves.first()
    }

    private fun isThreatened(
        players: List<PlayerSlot>,
        owner: PlayerSlot,
        globalPos: Int,
        isTeamMode: Boolean
    ): Boolean {
        for (other in players) {
            if (other.slotIndex == owner.slotIndex) continue
            if (isTeamMode && other.team == owner.team) continue
            for (step in other.tokens) {
                val otherGlobal = LudoBoardGeometry.toGlobalIndex(other.color, step) ?: continue
                val distance = (globalPos - otherGlobal + LudoBoardGeometry.MAIN_TRACK_SIZE) % LudoBoardGeometry.MAIN_TRACK_SIZE
                if (distance in 1..6) return true
            }
        }
        return false
    }

    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
        }
    }
}
