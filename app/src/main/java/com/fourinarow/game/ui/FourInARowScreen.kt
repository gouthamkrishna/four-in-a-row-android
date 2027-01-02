package com.fourinarow.game.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fourinarow.game.engine.GameStatus
import com.fourinarow.game.ui.components.ChangeDifficultyDialog
import com.fourinarow.game.ui.components.ConnectFourBoard
import com.fourinarow.game.ui.components.ControlBar
import com.fourinarow.game.ui.components.FourInARowTopBar
import com.fourinarow.game.ui.components.HowToPlayBottomSheet
import com.fourinarow.game.ui.components.ModeAndDifficultyBar
import com.fourinarow.game.ui.components.PlayGamesDialog
import com.fourinarow.game.ui.components.RenamePlayersDialog
import com.fourinarow.game.ui.components.ResetMatchDialog
import com.fourinarow.game.ui.components.ScoreHeader
import com.fourinarow.game.ui.components.StatusBanner

@Composable
fun FourInARowScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    onPlayGamesSignIn: () -> Unit = {}
) {
    val gameState = uiState.gameState
    val boardInteractive = gameState.status is GameStatus.InProgress &&
        !uiState.isAiThinking &&
        !gameState.isAiTurn

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FourInARowTopBar(
                roundNumber = gameState.roundNumber,
                themePreference = uiState.themePreference,
                isPlayGamesSignedIn = uiState.playGamesState.isSignedIn,
                onPlayGamesClick = { viewModel.onSetPlayGamesDialogVisible(true) },
                onCycleTheme = viewModel::onCycleTheme,
                onRulesClick = { viewModel.onSetRulesDialogVisible(true) }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConnectFourBoard(
                        board = gameState.board,
                        currentPlayer = gameState.currentPlayer,
                        status = gameState.status,
                        lastMove = gameState.lastMove,
                        isInteractive = boardInteractive,
                        showFirstMoveHint = uiState.showFirstMoveHint,
                        previewColumn = uiState.previewColumn,
                        lastDropEvent = uiState.lastDropEvent,
                        invalidColumnEvent = uiState.invalidColumnEvent,
                        onPreviewColumn = viewModel::onPreviewColumn,
                        onDropInColumn = viewModel::onDropInColumn,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )

                    // Vertically centered right-side cluster for balanced tablet landscape layout
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                    ) {
                        ModeAndDifficultyBar(
                            mode = gameState.mode,
                            aiDifficulty = gameState.aiDifficulty,
                            isRoundActive = gameState.isRoundActive,
                            onSelectMode = viewModel::onSwitchMode,
                            onSelectDifficulty = viewModel::onSelectAiDifficulty
                        )
                        ScoreHeader(
                            uiState = uiState,
                            onRenameClick = { viewModel.onSetRenameDialogVisible(true) }
                        )
                        StatusBanner(
                            uiState = uiState,
                            onNextRound = viewModel::onStartNewRound
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ControlBar(
                            canUndo = gameState.canUndo,
                            undosRemaining = gameState.activeUndosRemaining,
                            hasMoves = gameState.moveHistory.isNotEmpty(),
                            isGameOver = gameState.isGameOver,
                            onUndo = viewModel::onUndo,
                            onRestartOrNextRound = viewModel::onStartNewRound,
                            onResetMatch = viewModel::onRequestResetMatch
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeAndDifficultyBar(
                            mode = gameState.mode,
                            aiDifficulty = gameState.aiDifficulty,
                            isRoundActive = gameState.isRoundActive,
                            onSelectMode = viewModel::onSwitchMode,
                            onSelectDifficulty = viewModel::onSelectAiDifficulty
                        )
                        ScoreHeader(
                            uiState = uiState,
                            onRenameClick = { viewModel.onSetRenameDialogVisible(true) }
                        )
                        StatusBanner(
                            uiState = uiState,
                            onNextRound = viewModel::onStartNewRound
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    ConnectFourBoard(
                        board = gameState.board,
                        currentPlayer = gameState.currentPlayer,
                        status = gameState.status,
                        lastMove = gameState.lastMove,
                        isInteractive = boardInteractive,
                        showFirstMoveHint = uiState.showFirstMoveHint,
                        previewColumn = uiState.previewColumn,
                        lastDropEvent = uiState.lastDropEvent,
                        invalidColumnEvent = uiState.invalidColumnEvent,
                        onPreviewColumn = viewModel::onPreviewColumn,
                        onDropInColumn = viewModel::onDropInColumn,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ControlBar(
                        canUndo = gameState.canUndo,
                        undosRemaining = gameState.activeUndosRemaining,
                        hasMoves = gameState.moveHistory.isNotEmpty(),
                        isGameOver = gameState.isGameOver,
                        onUndo = viewModel::onUndo,
                        onRestartOrNextRound = viewModel::onStartNewRound,
                        onResetMatch = viewModel::onRequestResetMatch
                    )
                }
            }
        }
    }

    if (uiState.showRulesDialog) {
        HowToPlayBottomSheet(onDismiss = { viewModel.onSetRulesDialogVisible(false) })
    }

    if (uiState.showRenameDialog) {
        RenamePlayersDialog(
            mode = gameState.mode,
            initialRedName = uiState.redPlayerName,
            initialYellowName = uiState.yellowPlayerName,
            onDismiss = { viewModel.onSetRenameDialogVisible(false) },
            onSave = viewModel::onUpdatePlayerNames
        )
    }

    if (uiState.showResetConfirmDialog) {
        ResetMatchDialog(
            onDismiss = viewModel::onDismissResetDialog,
            onConfirm = viewModel::onConfirmResetMatch
        )
    }

    val pendingDifficulty = uiState.pendingDifficultyChange
    if (pendingDifficulty != null) {
        ChangeDifficultyDialog(
            targetDifficulty = pendingDifficulty,
            onDismiss = viewModel::onDismissDifficultyDialog,
            onConfirm = viewModel::onConfirmDifficultyChange
        )
    }

    if (uiState.showPlayGamesDialog) {
        PlayGamesDialog(
            playGamesState = uiState.playGamesState,
            onDismiss = { viewModel.onSetPlayGamesDialogVisible(false) },
            onSignInClick = onPlayGamesSignIn
        )
    }
}
