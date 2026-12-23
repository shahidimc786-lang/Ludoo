package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowSoft

enum class LudoColor(
    val displayName: String,
    val primary: Color,
    val dark: Color,
    val soft: Color,
    val startIndex: Int,
    val teamDefault: Int
) {
    RED("Ruby", LudoRed, LudoRedDark, LudoRedSoft, 0, 0),
    GREEN("Emerald", LudoGreen, LudoGreenDark, LudoGreenSoft, 13, 1),
    YELLOW("Gold", LudoYellow, LudoYellowDark, LudoYellowSoft, 26, 0),
    BLUE("Sapphire", LudoBlue, LudoBlueDark, LudoBlueSoft, 39, 1);

    companion object {
        fun fromNameSafe(raw: String): LudoColor =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RED
    }
}

enum class GameMode(val label: String, val playerCount: Int, val isTeamMode: Boolean, val firestoreValue: String) {
    OFFLINE_1V1("1 vs 1", 2, false, "OFFLINE_PVP"),
    OFFLINE_3P("3 Players", 3, false, "OFFLINE_PVP"),
    OFFLINE_4P("4P Classic", 4, false, "OFFLINE_PVP"),
    OFFLINE_2V2("2 vs 2 Teams", 4, true, "OFFLINE_2V2"),
    AI_1V1("vs AI (1v1)", 2, false, "OFFLINE_AI"),
    AI_3P("vs AI (3P)", 3, false, "OFFLINE_AI"),
    AI_4P("vs AI (4P)", 4, false, "OFFLINE_AI"),
    AI_2V2("2v2 with AI", 4, true, "OFFLINE_2V2"),
    ONLINE_1V1("Online 1v1", 2, false, "ONLINE_1V1"),
    ONLINE_4P("Online 4P", 4, false, "ONLINE_4P"),
    ONLINE_2V2("Online 2v2", 4, true, "ONLINE_2V2"),
    PRIVATE("Private Room", 4, false, "PRIVATE")
}

enum class GamePhase {
    ROLL,
    MOVE,
    ANIMATING,
    GAME_OVER
}

data class GameRules(
    val fastMode: Boolean = false,
    val extraTurnOnSix: Boolean = true,
    val threeSixPenalty: Boolean = true,
    val safeStarsEnabled: Boolean = true
)

data class PlayerSlot(
    val slotIndex: Int,
    val name: String,
    val color: LudoColor,
    val team: Int,
    val isBot: Boolean = false,
    val uid: String = "",
    val tokens: List<Int> = List(4) { -1 },
    val captures: Int = 0,
    val sixesRolled: Int = 0,
    val finishRank: Int = 0
) {
    val hasFinishedAll: Boolean get() = tokens.all { it >= 56 }
    val homeCount: Int get() = tokens.count { it >= 56 }
    val yardCount: Int get() = tokens.count { it < 0 }
}

data class MoveOption(
    val slotIndex: Int,
    val tokenIndex: Int,
    val fromStep: Int,
    val toStep: Int,
    val willCapture: Boolean = false,
    val willReachHome: Boolean = false,
    val willUnlock: Boolean = false
)

data class LudoGameState(
    val mode: GameMode = GameMode.AI_4P,
    val players: List<PlayerSlot> = emptyList(),
    val currentTurnSlot: Int = 0,
    val phase: GamePhase = GamePhase.ROLL,
    val diceValue: Int = 0,
    val consecutiveSixes: Int = 0,
    val rollSequence: Int = 0,
    val recentRolls: List<Int> = emptyList(),
    val validMoves: List<MoveOption> = emptyList(),
    val statusMessage: String = "Tap the die to roll!",
    val winnerSlot: Int = -1,
    val winnerTeam: Int = -1,
    val rules: GameRules = GameRules(),
    val customDiceActive: Boolean = false,
    val isOnline: Boolean = false,
    val roomCode: String = "",
    val lastCaptureBurst: Int = 0,
    val lastHomeBurst: Int = 0
) {
    val currentPlayer: PlayerSlot? get() = players.firstOrNull { it.slotIndex == currentTurnSlot }
}

data class GridCell(val row: Int, val col: Int)

/**
 * Traditional 15x15 Ludo Board geometry.
 * Every player uses relative progress steps:
 *   -1     = inside home yard
 *   0..50  = clockwise main track (offset by player.color.startIndex mod 52)
 *   51..55 = colored home stretch lane
 *   56     = reached center HOME crown triangle
 */
object LudoBoardGeometry {

    const val HOME_STEP = 56
    const val TRACK_END_RELATIVE = 50
    const val MAIN_TRACK_SIZE = 52

    // 8 traditional safe cells (4 start cells + 4 star safe cells)
    val SAFE_GLOBAL_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val STAR_GLOBAL_INDICES: Set<Int> = setOf(8, 21, 34, 47)

    // Clockwise 52-cell main loop starting at Red's entry (6, 1)
    val MAIN_TRACK: List<GridCell> = listOf(
        // Red left-to-top-left arm (0..4)
        GridCell(6, 1), GridCell(6, 2), GridCell(6, 3), GridCell(6, 4), GridCell(6, 5),
        // Up to top-left corner (5..10)
        GridCell(5, 6), GridCell(4, 6), GridCell(3, 6), GridCell(2, 6), GridCell(1, 6), GridCell(0, 6),
        // Across top (11..12)
        GridCell(0, 7), GridCell(0, 8),
        // Down Green arm (13..17)
        GridCell(1, 8), GridCell(2, 8), GridCell(3, 8), GridCell(4, 8), GridCell(5, 8),
        // Right across top-right arm (18..23)
        GridCell(6, 9), GridCell(6, 10), GridCell(6, 11), GridCell(6, 12), GridCell(6, 13), GridCell(6, 14),
        // Down right edge (24..25)
        GridCell(7, 14), GridCell(8, 14),
        // Left across Yellow arm (26..30)
        GridCell(8, 13), GridCell(8, 12), GridCell(8, 11), GridCell(8, 10), GridCell(8, 9),
        // Down bottom-right arm (31..36)
        GridCell(9, 8), GridCell(10, 8), GridCell(11, 8), GridCell(12, 8), GridCell(13, 8), GridCell(14, 8),
        // Across bottom (37..38)
        GridCell(14, 7), GridCell(14, 6),
        // Up Blue arm (39..43)
        GridCell(13, 6), GridCell(12, 6), GridCell(11, 6), GridCell(10, 6), GridCell(9, 6),
        // Left across bottom-left arm (44..49)
        GridCell(8, 5), GridCell(8, 4), GridCell(8, 3), GridCell(8, 2), GridCell(8, 1), GridCell(8, 0),
        // Up left edge (50..51)
        GridCell(7, 0), GridCell(6, 0)
    )

    val HOME_PATHS: Map<LudoColor, List<GridCell>> = mapOf(
        LudoColor.RED to listOf(GridCell(7, 1), GridCell(7, 2), GridCell(7, 3), GridCell(7, 4), GridCell(7, 5)),
        LudoColor.GREEN to listOf(GridCell(1, 7), GridCell(2, 7), GridCell(3, 7), GridCell(4, 7), GridCell(5, 7)),
        LudoColor.YELLOW to listOf(GridCell(7, 13), GridCell(7, 12), GridCell(7, 11), GridCell(7, 10), GridCell(7, 9)),
        LudoColor.BLUE to listOf(GridCell(13, 7), GridCell(12, 7), GridCell(11, 7), GridCell(10, 7), GridCell(9, 7))
    )

    // Exact fractional center coordinates (row, col) for the 4 home yard token slots
    val YARD_TOKEN_CENTERS: Map<LudoColor, List<Pair<Float, Float>>> = mapOf(
        LudoColor.RED to listOf(1.9f to 1.9f, 1.9f to 4.1f, 4.1f to 1.9f, 4.1f to 4.1f),
        LudoColor.GREEN to listOf(1.9f to 10.9f, 1.9f to 13.1f, 4.1f to 10.9f, 4.1f to 13.1f),
        LudoColor.YELLOW to listOf(10.9f to 10.9f, 10.9f to 13.1f, 13.1f to 10.9f, 13.1f to 13.1f),
        LudoColor.BLUE to listOf(10.9f to 1.9f, 10.9f to 4.1f, 13.1f to 1.9f, 13.1f to 4.1f)
    )

    // Center finish spots slightly offset inside the player's triangle
    val HOME_FINISH_CENTER: Map<LudoColor, Pair<Float, Float>> = mapOf(
        LudoColor.RED to (7.5f to 6.55f),
        LudoColor.GREEN to (6.55f to 7.5f),
        LudoColor.YELLOW to (7.5f to 8.45f),
        LudoColor.BLUE to (8.45f to 7.5f)
    )

    fun toGlobalIndex(color: LudoColor, relativeStep: Int): Int? {
        if (relativeStep < 0 || relativeStep > TRACK_END_RELATIVE) return null
        return (color.startIndex + relativeStep) % MAIN_TRACK_SIZE
    }

    fun isSafeGlobal(globalIndex: Int, safeStarsEnabled: Boolean): Boolean {
        if (!safeStarsEnabled) return false
        return globalIndex in SAFE_GLOBAL_INDICES
    }

    /** Returns fractional (rowCenter, colCenter) in 0..15 grid space. */
    fun tokenBoardPosition(color: LudoColor, tokenIndex: Int, relativeStep: Int): Pair<Float, Float> {
        return when {
            relativeStep < 0 -> YARD_TOKEN_CENTERS[color]!![tokenIndex.coerceIn(0, 3)]
            relativeStep <= TRACK_END_RELATIVE -> {
                val cell = MAIN_TRACK[toGlobalIndex(color, relativeStep)!!]
                (cell.row + 0.5f) to (cell.col + 0.5f)
            }
            relativeStep in 51..55 -> {
                val cell = HOME_PATHS[color]!![relativeStep - 51]
                (cell.row + 0.5f) to (cell.col + 0.5f)
            }
            else -> {
                val base = HOME_FINISH_CENTER[color]!!
                val jitter = (tokenIndex - 1.5f) * 0.14f
                when (color) {
                    LudoColor.RED, LudoColor.YELLOW -> (base.first + jitter) to base.second
                    LudoColor.GREEN, LudoColor.BLUE -> base.first to (base.second + jitter)
                }
            }
        }
    }
}
