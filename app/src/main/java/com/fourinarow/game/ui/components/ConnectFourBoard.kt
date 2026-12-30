package com.fourinarow.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.fourinarow.game.engine.BoardState
import com.fourinarow.game.engine.Cell
import com.fourinarow.game.engine.GameStatus
import com.fourinarow.game.engine.Move
import com.fourinarow.game.engine.Player
import com.fourinarow.game.ui.DropAnimationEvent
import com.fourinarow.game.ui.InvalidColumnEvent
import com.fourinarow.game.ui.theme.GameColors
import com.fourinarow.game.ui.theme.LocalGameColors
import kotlin.math.min

/**
 * Material 3 themed interactive 7x6 Connect 4 board with:
 * - Surface-integrated cutouts so empty slots reveal the Material 3 background cleanly in Light & Dark mode
 * - Press-and-drag column targeting with hovering preview disc and target landing ring
 * - Layered faceplate compositing so falling discs drop behind the blue grid slots with bounce physics
 * - Subtle last-move dot so human & AI drops are immediately easy to track
 * - Pulsing win-line highlight
 */
@Composable
fun ConnectFourBoard(
    board: BoardState,
    currentPlayer: Player,
    status: GameStatus,
    lastMove: Move?,
    isInteractive: Boolean,
    showFirstMoveHint: Boolean = false,
    previewColumn: Int?,
    lastDropEvent: DropAnimationEvent?,
    invalidColumnEvent: InvalidColumnEvent?,
    onPreviewColumn: (Int?) -> Unit,
    onDropInColumn: (Int) -> Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val gameColors = LocalGameColors.current
    val slotWellColor = MaterialTheme.colorScheme.surfaceContainerLowest

    // Animated Y coordinate (in row units, starting above row 0) for the most recent drop
    val fallingRowAnim = remember { Animatable(0f) }
    var activeDropEvent by remember { mutableStateOf<DropAnimationEvent?>(null) }

    LaunchedEffect(lastDropEvent?.sequence) {
        val event = lastDropEvent
        if (event == null) {
            activeDropEvent = null
            return@LaunchedEffect
        }
        activeDropEvent = event
        val targetRow = event.move.row.toFloat()
        val dropDistance = targetRow + 1.15f
        val fallDuration = (150 + (dropDistance * 38f)).toInt().coerceIn(190, 420)
        val bouncePeak = (targetRow - 0.18f).coerceAtLeast(-0.2f)

        fallingRowAnim.snapTo(-1.15f)
        fallingRowAnim.animateTo(
            targetValue = targetRow,
            animationSpec = keyframes {
                durationMillis = fallDuration + 120
                -1.15f at 0 using FastOutLinearInEasing
                targetRow at fallDuration using LinearEasing
                bouncePeak at fallDuration + 55 using LinearEasing
                targetRow at fallDuration + 120 using FastOutLinearInEasing
            }
        )
        activeDropEvent = null
    }

    // Subtle red flash when tapping a full column
    val invalidAlpha = remember { Animatable(0f) }
    var invalidCol by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(invalidColumnEvent?.sequence) {
        val event = invalidColumnEvent ?: return@LaunchedEffect
        invalidCol = event.col
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        invalidAlpha.snapTo(0.6f)
        invalidAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
        invalidCol = null
    }

    // Haptic feedback when a player wins
    LaunchedEffect(status) {
        if (status is GameStatus.Won) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Pulsing animation for winning 4-in-a-row highlight & gentle first-move cue bob
    val infiniteTransition = rememberInfiniteTransition(label = "boardPulse")
    val winPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "winPulseAlpha"
    )
    val hintBob by infiniteTransition.animateFloat(
        initialValue = -0.09f,
        targetValue = 0.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hintBob"
    )

    val displayFirstMoveCue = showFirstMoveHint && isInteractive &&
        previewColumn == null && board.totalDiscs() == 0

    val winningCells = remember(status) {
        (status as? GameStatus.Won)?.winningCells.orEmpty()
    }
    val winningCellSet = remember(winningCells) { winningCells.toSet() }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val maxW = maxWidth
        val maxH = maxHeight
        val cellDp = min(
            maxW.value / (BoardState.COLS + 0.45f),
            maxH.value / (BoardState.ROWS + 1.48f)
        ).dp

        val boardPaddingDp = cellDp * 0.22f
        val boardWidthDp = cellDp * BoardState.COLS + boardPaddingDp * 2
        val boardHeightDp = cellDp * BoardState.ROWS + boardPaddingDp * 2
        val previewTrayHeightDp = cellDp * 0.80f
        val standHeightDp = cellDp * 0.26f

        val cellPx = with(density) { cellDp.toPx() }
        val paddingPx = with(density) { boardPaddingDp.toPx() }
        val discRadiusPx = cellPx * 0.41f
        val holeRadiusPx = cellPx * 0.42f

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top preview tray showing subtle column guides & hovering disc
            Canvas(
                modifier = Modifier.size(width = boardWidthDp, height = previewTrayHeightDp)
            ) {
                if (isInteractive) {
                    val cueCol = if (displayFirstMoveCue) 3 else null
                    for (col in 0 until BoardState.COLS) {
                        val centerX = paddingPx + (col + 0.5f) * cellPx
                        val canPlay = board.canDrop(col)
                        val isTargeted = previewColumn == col || cueCol == col

                        if (canPlay && !isTargeted) {
                            val chevronY = size.height * 0.70f
                            val chevronSize = cellPx * 0.105f
                            val chevronPath = Path().apply {
                                moveTo(centerX - chevronSize, chevronY - chevronSize * 0.5f)
                                lineTo(centerX, chevronY + chevronSize * 0.6f)
                                lineTo(centerX + chevronSize, chevronY - chevronSize * 0.5f)
                            }
                            drawPath(
                                path = chevronPath,
                                color = gameColors.chevronGuide.copy(alpha = 0.62f),
                                style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    val targetCol = previewColumn
                    if (targetCol != null && board.canDrop(targetCol)) {
                        val cx = paddingPx + (targetCol + 0.5f) * cellPx
                        val cy = size.height * 0.46f
                        drawDisc(
                            center = Offset(cx, cy),
                            radius = discRadiusPx * 0.90f,
                            player = currentPlayer,
                            gameColors = gameColors
                        )
                    } else if (displayFirstMoveCue) {
                        // Gentle floating disc cue above center column on launch #1
                        val cx = paddingPx + (3 + 0.5f) * cellPx
                        val cy = size.height * (0.46f + hintBob)
                        drawDisc(
                            center = Offset(cx, cy),
                            radius = discRadiusPx * 0.86f,
                            player = currentPlayer,
                            gameColors = gameColors,
                            alpha = 0.78f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Main 7x6 board container with tap & press-and-drag column targeting
            Box(
                modifier = Modifier
                    .size(width = boardWidthDp, height = boardHeightDp)
                    .pointerInput(isInteractive, board) {
                        if (!isInteractive) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            fun xToCol(x: Float): Int? {
                                val raw = ((x - paddingPx) / cellPx).toInt()
                                return raw.takeIf { it in 0 until BoardState.COLS }
                            }

                            var trackedCol = xToCol(down.position.x)
                            onPreviewColumn(trackedCol)

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull() ?: break
                                val pos = change.position
                                val insideVertically = pos.y >= -cellPx * 1.5f && pos.y <= size.height + cellPx * 0.8f
                                val insideHorizontally = pos.x >= 0f && pos.x <= size.width

                                if (change.pressed) {
                                    val col = if (insideVertically && insideHorizontally) {
                                        xToCol(pos.x)
                                    } else {
                                        null
                                    }
                                    if (col != trackedCol) {
                                        trackedCol = col
                                        onPreviewColumn(col)
                                    }
                                    change.consume()
                                } else {
                                    val dropCol = if (insideVertically && insideHorizontally) {
                                        xToCol(pos.x)
                                    } else {
                                        null
                                    }
                                    onPreviewColumn(null)
                                    if (dropCol != null) {
                                        val dropped = onDropInColumn(dropCol)
                                        if (dropped) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    }
            ) {
                val cornerRadiusPx = cellPx * 0.36f

                // LAYER 1: Material surface well, column highlight, ghost landing slot, and discs
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = slotWellColor,
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                    )

                    val previewCol = previewColumn
                    if (isInteractive && previewCol != null && board.isValidColumn(previewCol)) {
                        val colLeft = paddingPx + previewCol * cellPx
                        val canPlay = board.canDrop(previewCol)
                        val beamColor = if (canPlay) {
                            playerMainColor(currentPlayer, gameColors).copy(alpha = 0.14f)
                        } else {
                            gameColors.redMain.copy(alpha = 0.18f)
                        }
                        drawRect(
                            color = beamColor,
                            topLeft = Offset(colLeft, paddingPx),
                            size = Size(cellPx, cellPx * BoardState.ROWS)
                        )

                        val dropRow = board.findDropRow(previewCol)
                        if (dropRow != null) {
                            val cx = paddingPx + (previewCol + 0.5f) * cellPx
                            val cy = paddingPx + (dropRow + 0.5f) * cellPx
                            val accent = playerMainColor(currentPlayer, gameColors)
                            drawCircle(
                                color = accent.copy(alpha = 0.24f),
                                radius = discRadiusPx * 0.88f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.78f),
                                radius = discRadiusPx * 0.88f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.5f)
                            )
                        }
                    }

                    val badCol = invalidCol
                    if (badCol != null && invalidAlpha.value > 0.01f) {
                        val colLeft = paddingPx + badCol * cellPx
                        drawRect(
                            color = gameColors.redMain.copy(alpha = invalidAlpha.value * 0.45f),
                            topLeft = Offset(colLeft, paddingPx),
                            size = Size(cellPx, cellPx * BoardState.ROWS)
                        )
                    }

                    val animMove = activeDropEvent?.move
                    for (row in 0 until BoardState.ROWS) {
                        for (col in 0 until BoardState.COLS) {
                            val occupant = board[row, col] ?: continue
                            if (animMove != null && animMove.row == row && animMove.col == col) {
                                continue
                            }
                            val cx = paddingPx + (col + 0.5f) * cellPx
                            val cy = paddingPx + (row + 0.5f) * cellPx
                            val dimNonWinners = winningCellSet.isNotEmpty() && Cell(row, col) !in winningCellSet
                            drawDisc(
                                center = Offset(cx, cy),
                                radius = discRadiusPx,
                                player = occupant,
                                gameColors = gameColors,
                                alpha = if (dimNonWinners) 0.40f else 1f
                            )

                            // Subtle center dot marking the most recent move (great for spotting AI replies)
                            if (winningCellSet.isEmpty() && lastMove != null &&
                                lastMove.row == row && lastMove.col == col
                            ) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = discRadiusPx * 0.19f,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }

                    if (animMove != null) {
                        val cx = paddingPx + (animMove.col + 0.5f) * cellPx
                        val cy = paddingPx + (fallingRowAnim.value + 0.5f) * cellPx
                        drawDisc(
                            center = Offset(cx, cy),
                            radius = discRadiusPx,
                            player = animMove.player,
                            gameColors = gameColors
                        )
                    }
                }

                // LAYER 2: Royal blue faceplate with 42 geometric circular cutouts (EvenOdd fill)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                    val holesRects = ArrayList<androidx.compose.ui.geometry.Rect>(BoardState.TOTAL_CELLS)
                    for (row in 0 until BoardState.ROWS) {
                        for (col in 0 until BoardState.COLS) {
                            val cx = paddingPx + (col + 0.5f) * cellPx
                            val cy = paddingPx + (row + 0.5f) * cellPx
                            holesRects.add(
                                androidx.compose.ui.geometry.Rect(
                                    left = cx - holeRadiusPx,
                                    top = cy - holeRadiusPx,
                                    right = cx + holeRadiusPx,
                                    bottom = cy + holeRadiusPx
                                )
                            )
                        }
                    }

                    // Bottom depth shadow frame (also punched with the 42 holes)
                    val shadowPath = Path().apply {
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = 0f,
                                top = 5f,
                                right = size.width,
                                bottom = size.height,
                                cornerRadius = corner
                            )
                        )
                        for (hole in holesRects) addOval(hole)
                    }
                    drawPath(path = shadowPath, color = gameColors.boardEdgeShadow)

                    // Main royal blue faceplate with 42 circular cutouts
                    val facePath = Path().apply {
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = 0f,
                                top = 0f,
                                right = size.width,
                                bottom = size.height - 5f,
                                cornerRadius = corner
                            )
                        )
                        for (hole in holesRects) addOval(hole)
                    }
                    drawPath(
                        path = facePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(gameColors.boardTop, gameColors.boardBottom)
                        )
                    )

                    // Top highlight rim around the outer frame
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(2f, 2f),
                        size = Size(size.width - 4f, size.height - 9f),
                        cornerRadius = corner,
                        style = Stroke(width = 2.5f)
                    )

                    // Inner shadow ring around each slot cutout
                    for (row in 0 until BoardState.ROWS) {
                        for (col in 0 until BoardState.COLS) {
                            val cx = paddingPx + (col + 0.5f) * cellPx
                            val cy = paddingPx + (row + 0.5f) * cellPx
                            drawCircle(
                                color = gameColors.slotInnerRim,
                                radius = holeRadiusPx,
                                center = Offset(cx, cy),
                                style = Stroke(width = cellPx * 0.045f)
                            )
                        }
                    }
                }

                // LAYER 3: Winning cells glow & connecting highlight
                if (winningCells.isNotEmpty() && activeDropEvent == null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (winningCells.size >= BoardState.CONNECT_COUNT && areCollinear(winningCells)) {
                            val sorted = winningCells.sortedWith(compareBy<Cell> { it.col }.thenBy { it.row })
                            val first = sorted.first()
                            val last = sorted.last()
                            val start = Offset(
                                paddingPx + (first.col + 0.5f) * cellPx,
                                paddingPx + (first.row + 0.5f) * cellPx
                            )
                            val end = Offset(
                                paddingPx + (last.col + 0.5f) * cellPx,
                                paddingPx + (last.row + 0.5f) * cellPx
                            )
                            drawLine(
                                color = gameColors.winHalo.copy(alpha = 0.38f * winPulse),
                                start = start,
                                end = end,
                                strokeWidth = cellPx * 0.24f,
                                cap = StrokeCap.Round
                            )
                        }

                        for (cell in winningCells) {
                            val cx = paddingPx + (cell.col + 0.5f) * cellPx
                            val cy = paddingPx + (cell.row + 0.5f) * cellPx
                            drawCircle(
                                color = gameColors.winHalo.copy(alpha = winPulse),
                                radius = holeRadiusPx * 0.96f,
                                center = Offset(cx, cy),
                                style = Stroke(width = cellPx * 0.09f)
                            )
                        }
                    }
                }
            }

            // Tabletop board stand feet
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(standHeightDp)
            ) {
                val barWidth = with(density) { boardWidthDp.toPx() }
                val startX = (size.width - barWidth) / 2f
                val footWidth = cellPx * 0.52f
                val corner = CornerRadius(cellPx * 0.14f, cellPx * 0.14f)

                drawRoundRect(
                    color = gameColors.boardStand,
                    topLeft = Offset(startX - footWidth * 0.2f, -4f),
                    size = Size(footWidth, size.height + 4f),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = gameColors.boardStand,
                    topLeft = Offset(startX + barWidth - footWidth * 0.8f, -4f),
                    size = Size(footWidth, size.height + 4f),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = gameColors.boardEdgeShadow,
                    topLeft = Offset(startX - footWidth * 0.32f, size.height * 0.45f),
                    size = Size(barWidth + footWidth * 0.64f, size.height * 0.55f),
                    cornerRadius = corner
                )
            }

            if (displayFirstMoveCue) {
                Spacer(modifier = Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    text = "Tap or slide a column to drop",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun areCollinear(cells: List<Cell>): Boolean {
    if (cells.size < 2) return true
    val sameRow = cells.all { it.row == cells[0].row }
    val sameCol = cells.all { it.col == cells[0].col }
    val sameMainDiag = cells.all { it.row - it.col == cells[0].row - cells[0].col }
    val sameAntiDiag = cells.all { it.row + it.col == cells[0].row + cells[0].col }
    return sameRow || sameCol || sameMainDiag || sameAntiDiag
}

private fun playerMainColor(player: Player, gameColors: GameColors): Color = when (player) {
    Player.RED -> gameColors.redMain
    Player.YELLOW -> gameColors.yellowMain
}

/**
 * Renders a glossy tactile Connect 4 disc with gradient lighting and an embossed inner ring.
 */
fun DrawScope.drawDisc(
    center: Offset,
    radius: Float,
    player: Player,
    gameColors: GameColors,
    alpha: Float = 1f
) {
    val main = if (player == Player.RED) gameColors.redMain else gameColors.yellowMain
    val dark = if (player == Player.RED) gameColors.redDark else gameColors.yellowDark
    val highlight = if (player == Player.RED) gameColors.redHighlight else gameColors.yellowHighlight

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight.copy(alpha = alpha), main.copy(alpha = alpha), dark.copy(alpha = alpha)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )

    drawCircle(
        color = dark.copy(alpha = 0.38f * alpha),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = radius * 0.11f)
    )

    drawCircle(
        color = Color.White.copy(alpha = 0.26f * alpha),
        radius = radius * 0.64f,
        center = Offset(center.x - radius * 0.05f, center.y - radius * 0.05f),
        style = Stroke(width = radius * 0.05f)
    )
}
