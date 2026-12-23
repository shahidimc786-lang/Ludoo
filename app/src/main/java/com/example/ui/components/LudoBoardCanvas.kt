package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.LudoColor
import com.example.game.LudoGameState
import com.example.game.MoveOption
import com.example.game.PlayerSlot
import com.example.ui.theme.BoardBrassTrim
import com.example.ui.theme.BoardCellLine
import com.example.ui.theme.BoardIvory
import com.example.ui.theme.BoardWoodFrame
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedToken(
    val slotIndex: Int,
    val tokenIndex: Int,
    val color: LudoColor,
    val row: Float,
    val col: Float,
    val cellKey: String,
    val isSelectable: Boolean,
    val moveOption: MoveOption?
)

@Composable
fun LudoBoardCanvas(
    gameState: LudoGameState,
    canInteract: Boolean,
    onTokenSelected: (MoveOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val tokenList = remember(gameState.players, gameState.validMoves, canInteract) {
        buildRenderedTokens(gameState.players, if (canInteract) gameState.validMoves else emptyList())
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(BoardWoodFrame, Color(0xFF331E13), BoardWoodFrame)
                )
            )
            .border(2.5.dp, BoardBrassTrim, RoundedCornerShape(20.dp))
            .padding(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, BoardBrassTrim.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .testTag("ludo_board_canvas")
                .onSizeChanged { canvasSize = it }
                .pointerInput(tokenList, canInteract) {
                    if (!canInteract) return@pointerInput
                    detectTapGestures { tapOffset ->
                        val cellPx = size.width / 15f
                        if (cellPx <= 0f) return@detectTapGestures
                        val selectable = tokenList.filter { it.isSelectable && it.moveOption != null }
                        val nearest = selectable.minByOrNull { tok ->
                            val cx = tok.col * cellPx
                            val cy = tok.row * cellPx
                            hypot(tapOffset.x - cx, tapOffset.y - cy)
                        }
                        if (nearest != null) {
                            val dist = hypot(
                                tapOffset.x - nearest.col * cellPx,
                                tapOffset.y - nearest.row * cellPx
                            )
                            if (dist <= cellPx * 1.45f) {
                                onTokenSelected(nearest.moveOption!!)
                            }
                        }
                    }
                }
        ) {
            val cell = size.width / 15f

            // Ivory background
            drawRect(color = BoardIvory, size = size)

            // Draw corner home yards
            drawHomeYard(0, 0, cell, LudoColor.RED, gameState.currentPlayer?.color == LudoColor.RED, pulse)
            drawHomeYard(0, 9, cell, LudoColor.GREEN, gameState.currentPlayer?.color == LudoColor.GREEN, pulse)
            drawHomeYard(9, 9, cell, LudoColor.YELLOW, gameState.currentPlayer?.color == LudoColor.YELLOW, pulse)
            drawHomeYard(9, 0, cell, LudoColor.BLUE, gameState.currentPlayer?.color == LudoColor.BLUE, pulse)

            // Draw 52 main track cells
            LudoBoardGeometry.MAIN_TRACK.forEachIndexed { idx, gridCell ->
                val fillColor = when (idx) {
                    0 -> LudoColor.RED.primary
                    13 -> LudoColor.GREEN.primary
                    26 -> LudoColor.YELLOW.primary
                    39 -> LudoColor.BLUE.primary
                    else -> BoardIvory
                }
                val topLeft = Offset(gridCell.col * cell, gridCell.row * cell)
                drawRect(color = fillColor, topLeft = topLeft, size = Size(cell, cell))
                drawRect(
                    color = BoardCellLine,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(width = 1.2f)
                )

                // Safe stars & start cell chevrons
                if (idx in LudoBoardGeometry.STAR_GLOBAL_INDICES) {
                    drawSafeStar(
                        center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                        outerRadius = cell * 0.34f,
                        color = if (gameState.rules.safeStarsEnabled) BoardBrassTrim else BoardCellLine
                    )
                } else if (idx == 0 || idx == 13 || idx == 26 || idx == 39) {
                    drawSafeStar(
                        center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                        outerRadius = cell * 0.31f,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // Draw colored home stretch lanes
            LudoBoardGeometry.HOME_PATHS.forEach { (color, cells) ->
                cells.forEach { gridCell ->
                    val topLeft = Offset(gridCell.col * cell, gridCell.row * cell)
                    drawRect(color = color.primary, topLeft = topLeft, size = Size(cell, cell))
                    drawRect(
                        color = color.dark.copy(alpha = 0.45f),
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Draw directional arrow pips at start entries
            drawEntryArrow(7, 0, cell, LudoColor.RED.primary, 0f)
            drawEntryArrow(0, 7, cell, LudoColor.GREEN.primary, 90f)
            drawEntryArrow(7, 14, cell, LudoColor.YELLOW.primary, 180f)
            drawEntryArrow(14, 7, cell, LudoColor.BLUE.primary, 270f)

            // Draw center crown triangle home
            drawCenterHomeTriangles(cell)

            // Compute grouped offsets for stacked tokens on same track square
            val grouped = tokenList.groupBy { it.cellKey }
            val drawOrder = tokenList.sortedBy { if (it.isSelectable) 1 else 0 }

            drawOrder.forEach { tok ->
                val siblings = grouped[tok.cellKey] ?: listOf(tok)
                val stackIdx = siblings.indexOfFirst {
                    it.slotIndex == tok.slotIndex && it.tokenIndex == tok.tokenIndex
                }.coerceAtLeast(0)
                val stackOffset = computeStackOffset(siblings.size, stackIdx, cell)
                val radiusScale = when {
                    siblings.size >= 4 -> 0.25f
                    siblings.size == 3 -> 0.28f
                    siblings.size == 2 -> 0.31f
                    else -> 0.38f
                }
                val center = Offset(
                    x = tok.col * cell + stackOffset.x,
                    y = tok.row * cell + stackOffset.y
                )
                drawPawnToken(
                    center = center,
                    radius = cell * radiusScale,
                    color = tok.color,
                    isSelectable = tok.isSelectable,
                    pulse = pulse
                )
            }
        }
    }
}

private fun buildRenderedTokens(
    players: List<PlayerSlot>,
    validMoves: List<MoveOption>
): List<RenderedToken> {
    val result = mutableListOf<RenderedToken>()
    players.forEach { player ->
        player.tokens.forEachIndexed { tIdx, step ->
            val (row, col) = LudoBoardGeometry.tokenBoardPosition(player.color, tIdx, step)
            val move = validMoves.firstOrNull {
                it.slotIndex == player.slotIndex && it.tokenIndex == tIdx
            }
            val key = if (step < 0) {
                "yard_${player.slotIndex}_$tIdx"
            } else if (step >= LudoBoardGeometry.HOME_STEP) {
                "home_${player.slotIndex}_$tIdx"
            } else {
                val g = LudoBoardGeometry.toGlobalIndex(player.color, step)
                if (g != null) "track_$g" else "lane_${player.color.name}_$step"
            }
            result.add(
                RenderedToken(
                    slotIndex = player.slotIndex,
                    tokenIndex = tIdx,
                    color = player.color,
                    row = row,
                    col = col,
                    cellKey = key,
                    isSelectable = move != null,
                    moveOption = move
                )
            )
        }
    }
    return result
}

private fun computeStackOffset(count: Int, index: Int, cell: Float): Offset {
    if (count <= 1) return Offset.Zero
    val spread = cell * 0.19f
    return when (count) {
        2 -> if (index == 0) Offset(-spread, -spread * 0.4f) else Offset(spread, spread * 0.4f)
        3 -> when (index) {
            0 -> Offset(0f, -spread)
            1 -> Offset(-spread, spread * 0.7f)
            else -> Offset(spread, spread * 0.7f)
        }
        else -> {
            val angle = (2.0 * PI * index) / count
            Offset((cos(angle) * spread).toFloat(), (sin(angle) * spread).toFloat())
        }
    }
}

private fun DrawScope.drawHomeYard(
    startRow: Int,
    startCol: Int,
    cell: Float,
    color: LudoColor,
    isActiveTurn: Boolean,
    pulse: Float
) {
    val yardSize = cell * 6f
    val topLeft = Offset(startCol * cell, startRow * cell)

    // Outer saturated jewel yard
    drawRect(color = color.primary, topLeft = topLeft, size = Size(yardSize, yardSize))

    // Active turn pulsing gold rim
    if (isActiveTurn) {
        drawRect(
            color = CrownGoldLight.copy(alpha = 0.35f + 0.5f * pulse),
            topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
            size = Size(yardSize - 4f, yardSize - 4f),
            style = Stroke(width = 6f + 3f * pulse)
        )
    }

    // Inner ivory rounded frame
    val pad = cell * 0.9f
    val innerTopLeft = Offset(topLeft.x + pad, topLeft.y + pad)
    val innerSize = Size(yardSize - pad * 2f, yardSize - pad * 2f)
    drawRoundRect(
        color = color.dark.copy(alpha = 0.25f),
        topLeft = Offset(innerTopLeft.x + 2f, innerTopLeft.y + 4f),
        size = innerSize,
        cornerRadius = CornerRadius(cell * 0.45f)
    )
    drawRoundRect(
        color = BoardIvory,
        topLeft = innerTopLeft,
        size = innerSize,
        cornerRadius = CornerRadius(cell * 0.45f)
    )
    drawRoundRect(
        color = color.dark.copy(alpha = 0.35f),
        topLeft = innerTopLeft,
        size = innerSize,
        cornerRadius = CornerRadius(cell * 0.45f),
        style = Stroke(width = 2f)
    )

    // 4 recessed token sockets
    val sockets = LudoBoardGeometry.YARD_TOKEN_CENTERS[color] ?: emptyList()
    sockets.forEach { (r, c) ->
        val center = Offset(c * cell, r * cell)
        drawCircle(color = color.soft, radius = cell * 0.56f, center = center)
        drawCircle(
            color = color.primary,
            radius = cell * 0.56f,
            center = center,
            style = Stroke(width = 3.5f)
        )
        drawCircle(
            color = color.primary.copy(alpha = 0.22f),
            radius = cell * 0.38f,
            center = center
        )
    }
}

private fun DrawScope.drawEntryArrow(row: Int, col: Int, cell: Float, color: Color, rotationDeg: Float) {
    val cx = (col + 0.5f) * cell
    val cy = (row + 0.5f) * cell
    val r = cell * 0.24f
    val rad = rotationDeg * PI / 180.0
    fun rot(dx: Float, dy: Float): Offset = Offset(
        x = cx + (dx * cos(rad) - dy * sin(rad)).toFloat(),
        y = cy + (dx * sin(rad) + dy * cos(rad)).toFloat()
    )
    val path = Path().apply {
        val p1 = rot(r, 0f)
        val p2 = rot(-r * 0.7f, -r * 0.75f)
        val p3 = rot(-r * 0.7f, r * 0.75f)
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawCenterHomeTriangles(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    // Red (left)
    drawPath(Path().apply { moveTo(left, top); lineTo(left, bottom); lineTo(center.x, center.y); close() }, LudoColor.RED.primary)
    // Green (top)
    drawPath(Path().apply { moveTo(left, top); lineTo(right, top); lineTo(center.x, center.y); close() }, LudoColor.GREEN.primary)
    // Yellow (right)
    drawPath(Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(center.x, center.y); close() }, LudoColor.YELLOW.primary)
    // Blue (bottom)
    drawPath(Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(center.x, center.y); close() }, LudoColor.BLUE.primary)

    // Diagonal dividers & outer trim
    drawRect(color = BoardBrassTrim, topLeft = Offset(left, top), size = Size(cell * 3f, cell * 3f), style = Stroke(width = 3f))
    drawLine(BoardIvory.copy(alpha = 0.8f), Offset(left, top), Offset(right, bottom), strokeWidth = 2.5f)
    drawLine(BoardIvory.copy(alpha = 0.8f), Offset(right, top), Offset(left, bottom), strokeWidth = 2.5f)

    // Center golden crown medallion
    drawCircle(color = BoardWoodFrame, radius = cell * 0.44f, center = center)
    drawCircle(
        brush = Brush.radialGradient(listOf(CrownGoldLight, CrownGold), center = center, radius = cell * 0.42f),
        radius = cell * 0.36f,
        center = center
    )
    drawSafeStar(center = center, outerRadius = cell * 0.24f, color = Color.White)
}

private fun DrawScope.drawSafeStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawPawnToken(
    center: Offset,
    radius: Float,
    color: LudoColor,
    isSelectable: Boolean,
    pulse: Float
) {
    // Pulsing selection halo for playable tokens
    if (isSelectable) {
        drawCircle(
            color = CrownGold.copy(alpha = 0.38f + 0.35f * pulse),
            radius = radius * (1.38f + 0.22f * pulse),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = radius * (1.20f + 0.14f * pulse),
            center = center,
            style = Stroke(width = 3.5f)
        )
    }

    val bounceY = if (isSelectable) -radius * 0.24f * pulse else 0f
    val drawCenter = Offset(center.x, center.y + bounceY)

    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.34f),
        radius = radius * 1.02f,
        center = Offset(center.x + 1.5f, center.y + radius * 0.22f)
    )

    // Dark metallic outer base
    drawCircle(color = Color.White, radius = radius, center = drawCenter)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.primary.copy(alpha = 1f), color.dark),
            center = Offset(drawCenter.x - radius * 0.28f, drawCenter.y - radius * 0.28f),
            radius = radius * 1.3f
        ),
        radius = radius * 0.86f,
        center = drawCenter
    )

    // Inner crown ring
    drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = radius * 0.42f,
        center = drawCenter,
        style = Stroke(width = radius * 0.16f)
    )

    // Glossy specular shine
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = radius * 0.18f,
        center = Offset(drawCenter.x - radius * 0.26f, drawCenter.y - radius * 0.28f)
    )
}
