package com.fourinarow.game.engine

/**
 * Represents the two players in Four in a Row.
 */
enum class Player(val defaultName: String) {
    RED("Red"),
    YELLOW("Yellow");

    fun opponent(): Player = when (this) {
        RED -> YELLOW
        YELLOW -> RED
    }
}

/**
 * Zero-indexed coordinate on the 6x7 board.
 * [row] 0 is the top row; [row] 5 is the bottom row.
 * [col] 0 is the leftmost column; [col] 6 is the rightmost column.
 */
data class Cell(
    val row: Int,
    val col: Int
)

/**
 * Records a single disc drop on the board.
 */
data class Move(
    val row: Int,
    val col: Int,
    val player: Player
)

/**
 * Current outcome state of a round.
 */
sealed interface GameStatus {
    data object InProgress : GameStatus

    data class Won(
        val winner: Player,
        val winningCells: List<Cell>
    ) : GameStatus

    data object Draw : GameStatus
}

/**
 * Supported game modes.
 */
enum class GameMode {
    TWO_PLAYER,
    VS_AI
}

/**
 * Difficulty levels for the AI opponent.
 */
enum class AiDifficulty(val label: String, val searchDepth: Int) {
    EASY("Easy", 2),
    MEDIUM("Medium", 5),
    HARD("Hard", 8)
}

/**
 * Cumulative match score across rounds.
 */
data class ScoreBoard(
    val redWins: Int = 0,
    val yellowWins: Int = 0,
    val draws: Int = 0
) {
    fun recordWin(winner: Player): ScoreBoard = when (winner) {
        Player.RED -> copy(redWins = redWins + 1)
        Player.YELLOW -> copy(yellowWins = yellowWins + 1)
    }

    fun revertWin(winner: Player): ScoreBoard = when (winner) {
        Player.RED -> copy(redWins = (redWins - 1).coerceAtLeast(0))
        Player.YELLOW -> copy(yellowWins = (yellowWins - 1).coerceAtLeast(0))
    }

    fun recordDraw(): ScoreBoard = copy(draws = draws + 1)

    fun revertDraw(): ScoreBoard = copy(draws = (draws - 1).coerceAtLeast(0))

    fun winsFor(player: Player): Int = when (player) {
        Player.RED -> redWins
        Player.YELLOW -> yellowWins
    }
}
