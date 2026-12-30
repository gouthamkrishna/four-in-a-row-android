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
    val aiPlayer: Player = Player.YELLOW,
    val redUndosRemaining: Int = MAX_UNDOS_PER_PLAYER,
    val yellowUndosRemaining: Int = MAX_UNDOS_PER_PLAYER
) {
    val lastMove: Move?
        get() = moveHistory.lastOrNull()

    val isGameOver: Boolean
        get() = status !is GameStatus.InProgress

    val isRoundActive: Boolean
        get() = moveHistory.isNotEmpty() && !isGameOver

    val isAiTurn: Boolean
        get() = mode == GameMode.VS_AI && status is GameStatus.InProgress && currentPlayer == aiPlayer

    fun undosRemainingFor(player: Player): Int = when {
        mode == GameMode.VS_AI && player == aiPlayer -> 0
        player == Player.RED -> redUndosRemaining
        else -> yellowUndosRemaining
    }

    /**
     * Identifies which player would consume an undo right now, or null if undo is unavailable.
     * - In 2-player mode: the player who made [lastMove] (must still have an undo remaining).
     * - In vs-AI mode: always the human player (AI never gets an undo; human must have moved
     *   and still have their 1 undo remaining).
     */
    val undoActor: Player?
        get() = when (mode) {
            GameMode.TWO_PLAYER -> {
                val mover = lastMove?.player ?: return null
                mover.takeIf { undosRemainingFor(it) > 0 }
            }
            GameMode.VS_AI -> {
                val humanPlayer = aiPlayer.opponent()
                val humanHasMoved = moveHistory.any { it.player == humanPlayer }
                if (humanHasMoved && undosRemainingFor(humanPlayer) > 0) humanPlayer else null
            }
        }

    val canUndo: Boolean
        get() = undoActor != null

    val activeUndosRemaining: Int
        get() = when (mode) {
            GameMode.VS_AI -> undosRemainingFor(aiPlayer.opponent())
            GameMode.TWO_PLAYER -> lastMove?.player?.let(::undosRemainingFor) ?: MAX_UNDOS_PER_PLAYER
        }

    companion object {
        const val MAX_UNDOS_PER_PLAYER = 1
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
        aiPlayer = aiPlayer,
        redUndosRemaining = initialUndosFor(Player.RED, mode, aiPlayer),
        yellowUndosRemaining = initialUndosFor(Player.YELLOW, mode, aiPlayer)
    )

    private fun initialUndosFor(player: Player, mode: GameMode, aiPlayer: Player): Int =
        if (mode == GameMode.VS_AI && player == aiPlayer) 0 else GameState.MAX_UNDOS_PER_PLAYER

    private fun decrementUndo(state: GameState, player: Player): GameState = when (player) {
        Player.RED -> state.copy(redUndosRemaining = (state.redUndosRemaining - 1).coerceAtLeast(0))
        Player.YELLOW -> state.copy(yellowUndosRemaining = (state.yellowUndosRemaining - 1).coerceAtLeast(0))
    }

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
     * Reverts a single move without checking mode limits (internal building block for [undoTurn]).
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
     * Mode-aware undo enforcing 1 undo per human player per round (AI players never get undos):
     * - In 2-player mode, reverts the last move and consumes 1 undo from the player who made it.
     * - In vs-AI mode, returns control to the human player (undoing both the AI's reply and
     *   the human's move when the AI played last, or 1 move if the human played last) and
     *   consumes the human player's 1 undo for the round.
     */
    fun undoTurn(state: GameState): GameState? {
        val actor = state.undoActor ?: return null

        val reverted = if (state.mode == GameMode.TWO_PLAYER) {
            undoLastMove(state)
        } else {
            val lastMove = state.moveHistory.lastOrNull() ?: return null
            if (lastMove.player == state.aiPlayer) {
                val afterAiUndo = undoLastMove(state) ?: return null
                undoLastMove(afterAiUndo)
            } else {
                undoLastMove(state)
            }
        } ?: return null

        return decrementUndo(reverted, actor)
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
     * Starts a fresh round while preserving match scores and replenishing per-round undos.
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
            roundNumber = state.roundNumber + 1,
            redUndosRemaining = initialUndosFor(Player.RED, state.mode, state.aiPlayer),
            yellowUndosRemaining = initialUndosFor(Player.YELLOW, state.mode, state.aiPlayer)
        )
    }

    /**
     * Clears the current board without advancing round or alternating starter (mid-round restart),
     * replenishing per-round undos.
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
            scoreBoard = revertedScore,
            redUndosRemaining = initialUndosFor(Player.RED, state.mode, state.aiPlayer),
            yellowUndosRemaining = initialUndosFor(Player.YELLOW, state.mode, state.aiPlayer)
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
