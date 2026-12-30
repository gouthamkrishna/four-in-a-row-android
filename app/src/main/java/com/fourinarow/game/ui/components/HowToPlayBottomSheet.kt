package com.fourinarow.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourinarow.game.engine.Player
import com.fourinarow.game.ui.theme.GameColors
import com.fourinarow.game.ui.theme.LocalGameColors
import kotlinx.coroutines.launch

/**
 * Swipeable 3-card Material 3 ModalBottomSheet with native Compose mini-board visuals
 * teaching gravity drops, 4-in-a-row win directions, and fair play / AI / undo rules.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToPlayBottomSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "How to Play",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
            ) { page ->
                when (page) {
                    0 -> DropGravitySlide()
                    1 -> ConnectFourWaysSlide()
                    else -> FairPlayAndModesSlide()
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Page indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom navigation controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    ) {
                        Text("Back")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Skip")
                    }
                }

                if (pagerState.currentPage < 2) {
                    Button(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Next")
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Got it, let's play!")
                    }
                }
            }
        }
    }
}

@Composable
private fun DropGravitySlide() {
    val gameColors = LocalGameColors.current
    val wellColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val infinite = rememberInfiniteTransition(label = "dropDemo")
    val dropProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dropProgress"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(width = 180.dp, height = 160.dp)) {
                    val cols = 4
                    val rows = 3
                    val cell = size.width / (cols + 0.5f)
                    val pad = cell * 0.22f
                    val boardW = cols * cell + pad * 2
                    val boardH = rows * cell + pad * 2
                    val left = (size.width - boardW) / 2f
                    val top = size.height - boardH - 4f
                    val holeR = cell * 0.39f
                    val discR = cell * 0.38f

                    // Board interior
                    drawRoundRect(
                        color = wellColor,
                        topLeft = Offset(left, top),
                        size = Size(boardW, boardH),
                        cornerRadius = CornerRadius(14f, 14f)
                    )

                    // Target landing ghost ring at (row 1, col 2) above existing Yellow disc at (row 2, col 2)
                    val targetCx = left + pad + (2 + 0.5f) * cell
                    val targetCy = top + pad + (1 + 0.5f) * cell
                    drawCircle(
                        color = gameColors.redMain.copy(alpha = 0.25f),
                        radius = discR * 0.85f,
                        center = Offset(targetCx, targetCy)
                    )
                    drawCircle(
                        color = gameColors.redMain.copy(alpha = 0.75f),
                        radius = discR * 0.85f,
                        center = Offset(targetCx, targetCy),
                        style = Stroke(width = 2.5f)
                    )

                    // Settled sample discs
                    val settled = listOf(
                        Triple(2, 1, Player.RED),
                        Triple(2, 2, Player.YELLOW),
                        Triple(2, 3, Player.RED)
                    )
                    for ((r, c, p) in settled) {
                        val cx = left + pad + (c + 0.5f) * cell
                        val cy = top + pad + (r + 0.5f) * cell
                        drawDisc(Offset(cx, cy), discR, p, gameColors)
                    }

                    // Animated falling Red disc dropping into col 2
                    val startY = top - cell * 0.52f
                    val clampedT = (dropProgress / 0.65f).coerceIn(0f, 1f)
                    val curY = startY + (targetCy - startY) * (clampedT * clampedT)
                    drawDisc(Offset(targetCx, curY), discR, Player.RED, gameColors)

                    // Downward guide arrow above col 2
                    val arrowX = targetCx - cell * 0.72f
                    drawLine(
                        color = gameColors.redMain.copy(alpha = 0.7f),
                        start = Offset(arrowX, top - cell * 0.65f),
                        end = Offset(arrowX, top - cell * 0.10f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )

                    // Punched blue faceplate over the falling disc
                    val corner = CornerRadius(14f, 14f)
                    val facePath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = left,
                                top = top,
                                right = left + boardW,
                                bottom = top + boardH,
                                cornerRadius = corner
                            )
                        )
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val cx = left + pad + (c + 0.5f) * cell
                                val cy = top + pad + (r + 0.5f) * cell
                                addOval(
                                    androidx.compose.ui.geometry.Rect(
                                        cx - holeR, cy - holeR, cx + holeR, cy + holeR
                                    )
                                )
                            }
                        }
                    }
                    drawPath(
                        path = facePath,
                        brush = Brush.verticalGradient(listOf(gameColors.boardTop, gameColors.boardBottom))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Drop with Gravity",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tap any column — or press and slide across columns to aim. Gravity pulls each disc to the lowest open slot.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ConnectFourWaysSlide() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniWinExample(
                    label = "Horizontal",
                    grid = listOf(
                        "....",
                        "....",
                        ".YY.",
                        "RRRR"
                    ),
                    winCells = setOf(3 to 0, 3 to 1, 3 to 2, 3 to 3)
                )
                MiniWinExample(
                    label = "Vertical",
                    grid = listOf(
                        "..Y.",
                        "..Y.",
                        ".RY.",
                        "RRY."
                    ),
                    winCells = setOf(0 to 2, 1 to 2, 2 to 2, 3 to 2)
                )
                MiniWinExample(
                    label = "Diagonal",
                    grid = listOf(
                        "...R",
                        "..RY",
                        ".RYR",
                        "RYRY"
                    ),
                    winCells = setOf(3 to 0, 2 to 1, 1 to 2, 0 to 3)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Connect 4 in a Row to Win",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Be the first to line up 4 of your discs horizontally, vertically, or diagonally. If all 42 slots fill with no winner, it's a draw.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MiniWinExample(
    label: String,
    grid: List<String>,
    winCells: Set<Pair<Int, Int>>,
    boardSize: Dp = 88.dp
) {
    val gameColors = LocalGameColors.current
    val wellColor = MaterialTheme.colorScheme.surfaceContainerLowest

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(boardSize)) {
            val n = 4
            val pad = size.width * 0.06f
            val cell = (size.width - pad * 2) / n
            val discR = cell * 0.38f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(gameColors.boardTop, gameColors.boardBottom)),
                cornerRadius = CornerRadius(12f, 12f)
            )

            for (r in 0 until n) {
                for (c in 0 until n) {
                    val cx = pad + (c + 0.5f) * cell
                    val cy = pad + (r + 0.5f) * cell
                    when (grid[r][c]) {
                        'R' -> {
                            val isWin = (r to c) in winCells
                            drawDisc(Offset(cx, cy), discR, Player.RED, gameColors, if (isWin) 1f else 0.42f)
                            if (isWin) {
                                drawCircle(
                                    color = Color.White,
                                    radius = discR * 1.08f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.4f)
                                )
                            }
                        }
                        'Y' -> {
                            val isWin = (r to c) in winCells
                            drawDisc(Offset(cx, cy), discR, Player.YELLOW, gameColors, if (isWin) 1f else 0.42f)
                            if (isWin) {
                                drawCircle(
                                    color = Color.White,
                                    radius = discR * 1.08f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.4f)
                                )
                            }
                        }
                        else -> drawCircle(color = wellColor, radius = discR, center = Offset(cx, cy))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FairPlayAndModesSlide() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                RuleFeatureRow(
                    icon = Icons.Rounded.SmartToy,
                    title = "Smart AI or 2 Players",
                    detail = "Challenge Easy, Medium, or Hard AI — or pass-and-play locally."
                )
                RuleFeatureRow(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    title = "1 Undo per Player",
                    detail = "Each human player gets 1 undo per round (AI never uses undo)."
                )
                RuleFeatureRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "Fair Alternating Starts",
                    detail = "Players swap who goes first each round to balance the first-move edge."
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Fair Play & Smart Controls",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tap any human player card to customize names. Your latest drop is marked with a white dot for quick tracking.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RuleFeatureRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}
