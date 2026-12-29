package com.fourinarow.game.engine

/**
 * Complete snapshot of a Four in a Row match and active round.
 */
data class GameState(
    val board: BoardState = BoardState.empty(),
    val currentPlayer: Player = Player.RED,
    val startingPlayer: Player = Player.RED,
    val status: GameStatus = GameStatus.InProgress,
    val moveHistory: List<Move> = emptyList(),
    val scoreBoard: ScoreBoard = ScoreBoard(),
    val roundNumber: Int = 1,
    val mode: GameMode = GameMode.TWO_PLAYER,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val aiPlayer: Player = Player.YELLOW
) {
    val lastMove: Move?
        get() = moveHistory.lastOrNull()

    val isGameOver: Boolean
        get() = status !is GameStatus.InProgress

    val isAiTurn: Boolean
        get() = mode == GameMode.VS_AI && status is GameStatus.InProgress && currentPlayer == aiPlayer

    val canUndo: Boolean
        get() = when (mode) {
            GameMode.TWO_PLAYER -> moveHistory.isNotEmpty()
            GameMode.VS_AI -> moveHistory.any { it.player != aiPlayer }
        }
}

/**
 * Pure state-transition engine for Four in a Row rules.
 */
object GameEngine {

    fun initialState(
        startingPlayer: Player = Player.RED,
        mode: GameMode = GameMode.TWO_PLAYER,
        aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
        aiPlayer: Player = Player.YELLOW
    ): GameState = GameState(
        board = BoardState.empty(),
        currentPlayer = startingPlayer,
        startingPlayer = startingPlayer,
        status = GameStatus.InProgress,
        moveHistory = emptyList(),
        scoreBoard = ScoreBoard(),
        roundNumber = 1,
        mode = mode,
        aiDifficulty = aiDifficulty,
        aiPlayer = aiPlayer
    )

    /**
     * Attempts to drop the active player's disc into [col].
     * Returns the next [GameState], or null if the game is already over or [col] cannot be played.
     */
    fun dropDisc(state: GameState, col: Int): GameState? {
        if (state.isGameOver) return null

        val (nextBoard, move) = state.board.drop(col, state.currentPlayer) ?: return null
        val nextStatus = nextBoard.evaluateStatus(move)
        val nextScore = when (nextStatus) {
            is GameStatus.Won -> state.scoreBoard.recordWin(nextStatus.winner)
            is GameStatus.Draw -> state.scoreBoard.recordDraw()
            is GameStatus.InProgress -> state.scoreBoard
        }
        val nextPlayer = when (nextStatus) {
            is GameStatus.InProgress -> state.currentPlayer.opponent()
            else -> state.currentPlayer
        }

        return state.copy(
            board = nextBoard,
            currentPlayer = nextPlayer,
            status = nextStatus,
            moveHistory = state.moveHistory + move,
            scoreBoard = nextScore
        )
    }

    /**
     * Reverts a single move, restoring the previous board, active player,
     * and rolling back any score recorded if that move ended the round.
     */
    fun undoLastMove(state: GameState): GameState? {
        val lastMove = state.moveHistory.lastOrNull() ?: return null
        val revertedBoard = state.board.clear(Cell(lastMove.row, lastMove.col))
        val revertedScore = when (val currentStatus = state.status) {
            is GameStatus.Won -> state.scoreBoard.revertWin(currentStatus.winner)
            is GameStatus.Draw -> state.scoreBoard.revertDraw()
            is GameStatus.InProgress -> state.scoreBoard
        }

        return state.copy(
            board = revertedBoard,
            currentPlayer = lastMove.player,
            status = GameStatus.InProgress,
            moveHistory = state.moveHistory.dropLast(1),
            scoreBoard = revertedScore
        )
    }

    /**
     * Mode-aware undo:
     * - In 2-player mode, reverts the last single move.
     * - In vs-AI mode, returns control to the human player (undoing both the AI's reply and
     *   the human's move when the AI played last, or 1 move if the human played last).
     */
    fun undoTurn(state: GameState): GameState? {
        if (!state.canUndo) return null
        if (state.mode == GameMode.TWO_PLAYER) {
            return undoLastMove(state)
        }

        val lastMove = state.moveHistory.lastOrNull() ?: return null
        return if (lastMove.player == state.aiPlayer) {
            val afterAiUndo = undoLastMove(state) ?: return null
            undoLastMove(afterAiUndo)
        } else {
            undoLastMove(state)
        }
    }

    /**
     * Switches between 2-player and vs-AI mode, starting a clean Round 1 match.
     */
    fun switchMode(state: GameState, mode: GameMode): GameState {
        if (state.mode == mode) return state
        return initialState(
            startingPlayer = Player.RED,
            mode = mode,
            aiDifficulty = state.aiDifficulty,
            aiPlayer = state.aiPlayer
        )
    }

    /**
     * Updates the AI difficulty level without discarding the active board.
     */
    fun setAiDifficulty(state: GameState, difficulty: AiDifficulty): GameState =
        state.copy(aiDifficulty = difficulty)

    /**
     * Starts a fresh round while preserving match scores.
     * By default alternates who moves first each round to eliminate first-mover advantage.
     */
    fun startNewRound(
        state: GameState,
        alternateStarter: Boolean = true
    ): GameState {
        val nextStarter = if (alternateStarter) {
            state.startingPlayer.opponent()
        } else {
            state.startingPlayer
        }
        return state.copy(
            board = BoardState.empty(),
            currentPlayer = nextStarter,
            startingPlayer = nextStarter,
            status = GameStatus.InProgress,
            moveHistory = emptyList(),
            roundNumber = state.roundNumber + 1
        )
    }

    /**
     * Clears the current board without advancing round or alternating starter (mid-round restart).
     */
    fun restartCurrentRound(state: GameState): GameState {
        val revertedScore = when (val currentStatus = state.status) {
            is GameStatus.Won -> state.scoreBoard.revertWin(currentStatus.winner)
            is GameStatus.Draw -> state.scoreBoard.revertDraw()
            is GameStatus.InProgress -> state.scoreBoard
        }
        return state.copy(
            board = BoardState.empty(),
            currentPlayer = state.startingPlayer,
            status = GameStatus.InProgress,
            moveHistory = emptyList(),
            scoreBoard = revertedScore
        )
    }

    /**
     * Resets the entire match back to Round 1 with cleared scores.
     */
    fun resetMatch(state: GameState): GameState =
        initialState(
            startingPlayer = Player.RED,
            mode = state.mode,
            aiDifficulty = state.aiDifficulty,
            aiPlayer = state.aiPlayer
        )
}
