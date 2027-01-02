package com.fourinarow.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.GameMode
import com.fourinarow.game.engine.GameStatus
import com.fourinarow.game.engine.Player
import com.fourinarow.game.ui.GameUiState
import com.fourinarow.game.ui.ThemePreference
import com.fourinarow.game.ui.theme.LocalGameColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FourInARowTopBar(
    roundNumber: Int,
    themePreference: ThemePreference,
    isPlayGamesSignedIn: Boolean = false,
    onPlayGamesClick: () -> Unit = {},
    onCycleTheme: () -> Unit,
    onRulesClick: () -> Unit
) {
    val themeIcon = when (themePreference) {
        ThemePreference.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemePreference.LIGHT -> Icons.Rounded.LightMode
        ThemePreference.DARK -> Icons.Rounded.DarkMode
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Four in a Row",
                    style = MaterialTheme.typography.titleLarge
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Round $roundNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onPlayGamesClick) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = if (isPlayGamesSignedIn) {
                        "Play Games connected"
                    } else {
                        "Sign in to Play Games"
                    },
                    tint = if (isPlayGamesSignedIn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            IconButton(onClick = onCycleTheme) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = "Theme: ${themePreference.label}"
                )
            }
            IconButton(onClick = onRulesClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "Game rules"
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeAndDifficultyBar(
    mode: GameMode,
    aiDifficulty: AiDifficulty,
    isRoundActive: Boolean,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = mode == GameMode.VS_AI,
                onClick = { onSelectMode(GameMode.VS_AI) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text("vs AI")
            }
            SegmentedButton(
                selected = mode == GameMode.TWO_PLAYER,
                onClick = { onSelectMode(GameMode.TWO_PLAYER) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text("2 Players")
            }
        }

        AnimatedVisibility(
            visible = mode == GameMode.VS_AI,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isRoundActive) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked during active round",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "AI Level:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AiDifficulty.entries.forEach { diff ->
                    val isSelected = aiDifficulty == diff
                    val chipAlpha by animateFloatAsState(
                        targetValue = if (isRoundActive && !isSelected) 0.48f else 1f,
                        animationSpec = tween(180),
                        label = "difficultyChipAlpha"
                    )
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectDifficulty(diff) },
                        modifier = Modifier.alpha(chipAlpha),
                        label = {
                            Text(
                                text = diff.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreHeader(
    uiState: GameUiState,
    onRenameClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameState = uiState.gameState
    val isInProgress = gameState.status is GameStatus.InProgress
    val winner = (gameState.status as? GameStatus.Won)?.winner

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerScoreCard(
            player = Player.RED,
            name = uiState.displayNameFor(Player.RED),
            wins = gameState.scoreBoard.redWins,
            remainingDiscs = gameState.board.remainingDiscs(Player.RED),
            isActive = isInProgress && gameState.currentPlayer == Player.RED,
            isWinner = winner == Player.RED,
            onClick = onRenameClick,
            modifier = Modifier.weight(1f)
        )

        if (gameState.scoreBoard.draws > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${gameState.scoreBoard.draws}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (gameState.scoreBoard.draws == 1) "Draw" else "Draws",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }
        }

        PlayerScoreCard(
            player = Player.YELLOW,
            name = uiState.displayNameFor(Player.YELLOW),
            wins = gameState.scoreBoard.yellowWins,
            remainingDiscs = gameState.board.remainingDiscs(Player.YELLOW),
            isActive = isInProgress && gameState.currentPlayer == Player.YELLOW,
            isWinner = winner == Player.YELLOW,
            isAiPlayer = gameState.mode == GameMode.VS_AI && gameState.aiPlayer == Player.YELLOW,
            onClick = if (gameState.mode == GameMode.TWO_PLAYER) onRenameClick else null,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlayerScoreCard(
    player: Player,
    name: String,
    wins: Int,
    remainingDiscs: Int,
    isActive: Boolean,
    isWinner: Boolean,
    isAiPlayer: Boolean = false,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val gameColors = LocalGameColors.current
    val discAccent = if (player == Player.RED) gameColors.redMain else gameColors.yellowDark
    val containerColor by animateColorAsState(
        targetValue = when {
            isWinner -> MaterialTheme.colorScheme.primaryContainer
            isActive -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(220),
        label = "cardContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isWinner -> MaterialTheme.colorScheme.primary
            isActive -> discAccent
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(220),
        label = "cardBorder"
    )

    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    val primaryTextColor = if (isWinner) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (isWinner) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = if (isActive || isWinner) 3.dp else 0.dp
        ),
        modifier = cardModifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(if (isActive || isWinner) 2.dp else 1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    DiscBadge(player = player, size = 28.dp)
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (onClick != null) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Tap to edit name",
                                    tint = secondaryTextColor.copy(alpha = 0.72f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = when {
                                isWinner -> "Winner!"
                                isActive && !isAiPlayer -> "Your turn"
                                else -> "$remainingDiscs left"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isWinner -> primaryTextColor
                                isActive && !isAiPlayer -> discAccent
                                else -> secondaryTextColor
                            },
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$wins",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        color = primaryTextColor
                    )
                    Text(
                        text = if (wins == 1) "win" else "wins",
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryTextColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBanner(
    uiState: GameUiState,
    onNextRound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameState = uiState.gameState
    val gameColors = LocalGameColors.current

    AnimatedVisibility(
        visible = gameState.isGameOver,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        when (val status = gameState.status) {
            is GameStatus.InProgress -> Unit

            is GameStatus.Won -> {
                val winnerName = uiState.displayNameFor(status.winner)
                val winHeadline = if (winnerName == "You") "You Win!" else "$winnerName Wins!"
                val nextStarterName = uiState.displayNameFor(gameState.startingPlayer.opponent())
                val nextStarterText = if (nextStarterName == "You") {
                    "Next round: You go first"
                } else {
                    "Next round: $nextStarterName goes first"
                }
                val trophyTint = if (status.winner == Player.RED) gameColors.redMain else gameColors.yellowDark
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = trophyTint,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = winHeadline,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = nextStarterText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Button(
                            onClick = onNextRound,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Next", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            is GameStatus.Draw -> {
                val nextStarterName = uiState.displayNameFor(gameState.startingPlayer.opponent())
                val nextStarterText = if (nextStarterName == "You") {
                    "Board full • Next: You start"
                } else {
                    "Board full • Next: $nextStarterName starts"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "It's a Draw!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = nextStarterText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = onNextRound,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Play Again", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ControlBar(
    canUndo: Boolean,
    undosRemaining: Int,
    hasMoves: Boolean,
    isGameOver: Boolean,
    onUndo: () -> Unit,
    onRestartOrNextRound: () -> Unit,
    onResetMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val undoLabel = when {
        canUndo -> "Undo ($undosRemaining)"
        hasMoves && undosRemaining == 0 -> "Undo (0)"
        else -> "Undo"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = onUndo,
            enabled = canUndo,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            modifier = Modifier.weight(1.05f)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(undoLabel, maxLines = 1)
        }

        FilledTonalButton(
            onClick = onRestartOrNextRound,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            modifier = Modifier.weight(1.15f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isGameOver) "Next Round" else "Restart",
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onResetMatch,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            modifier = Modifier.weight(0.95f)
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset", maxLines = 1)
        }
    }
}

@Composable
fun DiscBadge(
    player: Player,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val gameColors = LocalGameColors.current
    Canvas(modifier = modifier.size(size)) {
        drawDisc(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension / 2f,
            player = player,
            gameColors = gameColors
        )
    }
}
