package com.fourinarow.game.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.GameEngine
import com.fourinarow.game.engine.GameMode
import com.fourinarow.game.engine.GameState
import com.fourinarow.game.engine.Move
import com.fourinarow.game.engine.Player
import com.fourinarow.game.engine.ai.ConnectFourAi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class DropAnimationEvent(
    val move: Move,
    val sequence: Int
)

data class InvalidColumnEvent(
    val col: Int,
    val sequence: Int
)

data class GameUiState(
    val gameState: GameState = GameEngine.initialState(mode = GameMode.VS_AI),
    val previewColumn: Int? = null,
    val lastDropEvent: DropAnimationEvent? = null,
    val invalidColumnEvent: InvalidColumnEvent? = null,
    val isAiThinking: Boolean = false,
    val redPlayerName: String = "Player 1",
    val yellowPlayerName: String = "Player 2",
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val showRulesDialog: Boolean = false,
    val showRenameDialog: Boolean = false,
    val showResetConfirmDialog: Boolean = false
) {
    fun displayNameFor(player: Player): String = when {
        gameState.mode == GameMode.VS_AI && player == gameState.aiPlayer ->
            "AI (${gameState.aiDifficulty.label})"
        gameState.mode == GameMode.VS_AI && redPlayerName == "Player 1" && player == Player.RED ->
            "You"
        player == Player.RED -> redPlayerName
        else -> yellowPlayerName
    }
}

class GameViewModel(
    private val ai: ConnectFourAi = ConnectFourAi(),
    private val aiDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val minAiDelayMs: Long = 420L
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var dropCounter = 0
    private var invalidCounter = 0
    private var aiJob: Job? = null

    fun onPreviewColumn(col: Int?) {
        _uiState.update { state ->
            if (state.gameState.isGameOver || state.isAiThinking || state.gameState.isAiTurn) {
                state.copy(previewColumn = null)
            } else {
                state.copy(previewColumn = col)
            }
        }
    }

    fun onDropInColumn(col: Int): Boolean {
        val current = _uiState.value
        if (current.gameState.isGameOver || current.isAiThinking || current.gameState.isAiTurn) {
            return false
        }

        val nextGameState = GameEngine.dropDisc(current.gameState, col)
        if (nextGameState == null) {
            invalidCounter++
            _uiState.update {
                it.copy(
                    previewColumn = null,
                    invalidColumnEvent = InvalidColumnEvent(col = col, sequence = invalidCounter)
                )
            }
            return false
        }

        val move = nextGameState.lastMove
        dropCounter++
        _uiState.update {
            it.copy(
                gameState = nextGameState,
                previewColumn = null,
                lastDropEvent = move?.let { m -> DropAnimationEvent(move = m, sequence = dropCounter) }
            )
        }

        scheduleAiMoveIfNeeded()
        return true
    }

    fun onSwitchMode(mode: GameMode) {
        if (_uiState.value.gameState.mode == mode) return
        cancelAiJob()
        _uiState.update { current ->
            current.copy(
                gameState = GameEngine.switchMode(current.gameState, mode),
                previewColumn = null,
                lastDropEvent = null,
                isAiThinking = false
            )
        }
        scheduleAiMoveIfNeeded()
    }

    fun onSelectAiDifficulty(difficulty: AiDifficulty) {
        if (_uiState.value.gameState.aiDifficulty == difficulty) return
        val wasAiTurn = _uiState.value.gameState.isAiTurn
        if (wasAiTurn) cancelAiJob()
        _uiState.update { current ->
            current.copy(
                gameState = GameEngine.setAiDifficulty(current.gameState, difficulty),
                isAiThinking = false
            )
        }
        if (wasAiTurn) {
            scheduleAiMoveIfNeeded()
        }
    }

    fun onCycleTheme() {
        _uiState.update { current ->
            val next = when (current.themePreference) {
                ThemePreference.SYSTEM -> ThemePreference.LIGHT
                ThemePreference.LIGHT -> ThemePreference.DARK
                ThemePreference.DARK -> ThemePreference.SYSTEM
            }
            current.copy(themePreference = next)
        }
    }

    fun onUndo() {
        cancelAiJob()
        _uiState.update { current ->
            val reverted = GameEngine.undoTurn(current.gameState) ?: return@update current.copy(
                isAiThinking = false
            )
            current.copy(
                gameState = reverted,
                previewColumn = null,
                lastDropEvent = null,
                isAiThinking = false
            )
        }
    }

    fun onStartNewRound() {
        cancelAiJob()
        _uiState.update { current ->
            val next = if (current.gameState.isGameOver) {
                GameEngine.startNewRound(current.gameState, alternateStarter = true)
            } else {
                GameEngine.restartCurrentRound(current.gameState)
            }
            current.copy(
                gameState = next,
                previewColumn = null,
                lastDropEvent = null,
                isAiThinking = false
            )
        }
        scheduleAiMoveIfNeeded()
    }

    fun onRequestResetMatch() {
        val score = _uiState.value.gameState.scoreBoard
        val hasProgress = score.redWins > 0 || score.yellowWins > 0 || score.draws > 0 ||
            _uiState.value.gameState.moveHistory.isNotEmpty()
        if (hasProgress) {
            _uiState.update { it.copy(showResetConfirmDialog = true) }
        } else {
            onConfirmResetMatch()
        }
    }

    fun onDismissResetDialog() {
        _uiState.update { it.copy(showResetConfirmDialog = false) }
    }

    fun onConfirmResetMatch() {
        cancelAiJob()
        _uiState.update { current ->
            current.copy(
                gameState = GameEngine.resetMatch(current.gameState),
                previewColumn = null,
                lastDropEvent = null,
                isAiThinking = false,
                showResetConfirmDialog = false
            )
        }
        scheduleAiMoveIfNeeded()
    }

    fun onSetRulesDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showRulesDialog = visible) }
    }

    fun onSetRenameDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showRenameDialog = visible) }
    }

    fun onUpdatePlayerNames(redName: String, yellowName: String) {
        val cleanRed = redName.trim().ifEmpty { "Player 1" }.take(16)
        val cleanYellow = yellowName.trim().ifEmpty { "Player 2" }.take(16)
        _uiState.update {
            it.copy(
                redPlayerName = cleanRed,
                yellowPlayerName = cleanYellow,
                showRenameDialog = false
            )
        }
    }

    private fun scheduleAiMoveIfNeeded() {
        val snapshot = _uiState.value.gameState
        if (!snapshot.isAiTurn) return

        cancelAiJob()
        _uiState.update { it.copy(isAiThinking = true, previewColumn = null) }

        aiJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val chosenCol = withContext(aiDispatcher) {
                ai.chooseMove(
                    board = snapshot.board,
                    aiPlayer = snapshot.aiPlayer,
                    difficulty = snapshot.aiDifficulty
                )
            }
            val elapsed = System.currentTimeMillis() - startTime
            val remainingDelay = minAiDelayMs - elapsed
            if (remainingDelay > 0L) {
                delay(remainingDelay)
            }

            if (chosenCol == null) {
                _uiState.update { it.copy(isAiThinking = false) }
                return@launch
            }

            _uiState.update { current ->
                // Guard against stale state if mode/round changed before commit
                if (!current.gameState.isAiTurn || current.gameState.board != snapshot.board) {
                    return@update current.copy(isAiThinking = false)
                }
                val nextGameState = GameEngine.dropDisc(current.gameState, chosenCol)
                    ?: return@update current.copy(isAiThinking = false)
                dropCounter++
                val move = nextGameState.lastMove
                current.copy(
                    gameState = nextGameState,
                    isAiThinking = false,
                    lastDropEvent = move?.let { m -> DropAnimationEvent(move = m, sequence = dropCounter) }
                )
            }
        }
    }

    private fun cancelAiJob() {
        aiJob?.cancel()
        aiJob = null
    }
}
