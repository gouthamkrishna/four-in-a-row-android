package com.fourinarow.game.engine

/**
 * Immutable representation of a standard 7-column by 6-row Four in a Row board.
 * Pure Kotlin with zero Android dependencies so it can be reused directly by an AI search engine.
 */
data class BoardState(
    private val cells: List<Player?> = List(TOTAL_CELLS) { null }
) {
    init {
        require(cells.size == TOTAL_CELLS) {
            "Board must have exactly $TOTAL_CELLS cells, got ${cells.size}"
        }
    }

    operator fun get(row: Int, col: Int): Player? {
        if (!isValidCell(row, col)) return null
        return cells[indexOf(row, col)]
    }

    fun isValidCell(row: Int, col: Int): Boolean =
        row in 0 until ROWS && col in 0 until COLS

    fun isValidColumn(col: Int): Boolean = col in 0 until COLS

    /**
     * Returns the lowest unoccupied row index in [col], or null if [col] is invalid or full.
     */
    fun findDropRow(col: Int): Int? {
        if (!isValidColumn(col)) return null
        for (row in ROWS - 1 downTo 0) {
            if (get(row, col) == null) return row
        }
        return null
    }

    fun canDrop(col: Int): Boolean = findDropRow(col) != null

    /**
     * Returns all column indices that currently have at least one open slot.
     */
    fun availableColumns(): List<Int> = (0 until COLS).filter(::canDrop)

    fun countDiscs(player: Player): Int = cells.count { it == player }

    fun remainingDiscs(player: Player): Int =
        (DISCS_PER_PLAYER - countDiscs(player)).coerceAtLeast(0)

    fun totalDiscs(): Int = cells.count { it != null }

    fun isFull(): Boolean = cells.none { it == null }

    /**
     * Drops a disc for [player] into [col] under gravity.
     * Returns the resulting [BoardState] and [Move], or null if the column is full or invalid.
     */
    fun drop(col: Int, player: Player): Pair<BoardState, Move>? {
        val targetRow = findDropRow(col) ?: return null
        val updatedCells = cells.toMutableList()
        updatedCells[indexOf(targetRow, col)] = player
        return BoardState(updatedCells) to Move(row = targetRow, col = col, player = player)
    }

    /**
     * Returns a copy of the board with [cell] cleared (used for undo).
     */
    fun clear(cell: Cell): BoardState {
        if (!isValidCell(cell.row, cell.col)) return this
        val updatedCells = cells.toMutableList()
        updatedCells[indexOf(cell.row, cell.col)] = null
        return BoardState(updatedCells)
    }

    /**
     * Finds all cells belonging to any 4-in-a-row (or longer) line passing through [lastMove].
     * Returns an empty list if [lastMove] did not complete a winning line.
     */
    fun findWinningCells(lastMove: Move): List<Cell> {
        val player = get(lastMove.row, lastMove.col) ?: return emptyList()
        if (player != lastMove.player) return emptyList()

        val winningSet = linkedSetOf<Cell>()

        for ((dRow, dCol) in DIRECTIONS) {
            val line = mutableListOf<Cell>()

            // Walk backward along the axis
            var r = lastMove.row - dRow
            var c = lastMove.col - dCol
            val backward = mutableListOf<Cell>()
            while (isValidCell(r, c) && get(r, c) == player) {
                backward.add(Cell(r, c))
                r -= dRow
                c -= dCol
            }
            backward.reverse()
            line.addAll(backward)

            // Include the origin cell
            line.add(Cell(lastMove.row, lastMove.col))

            // Walk forward along the axis
            r = lastMove.row + dRow
            c = lastMove.col + dCol
            while (isValidCell(r, c) && get(r, c) == player) {
                line.add(Cell(r, c))
                r += dRow
                c += dCol
            }

            if (line.size >= CONNECT_COUNT) {
                winningSet.addAll(line)
            }
        }

        return winningSet.toList()
    }

    /**
     * Evaluates whether [lastMove] produced a win, a draw, or leaves the game in progress.
     */
    fun evaluateStatus(lastMove: Move?): GameStatus {
        if (lastMove != null) {
            val winningCells = findWinningCells(lastMove)
            if (winningCells.isNotEmpty()) {
                return GameStatus.Won(winner = lastMove.player, winningCells = winningCells)
            }
        }
        return if (isFull()) GameStatus.Draw else GameStatus.InProgress
    }

    companion object {
        const val ROWS = 6
        const val COLS = 7
        const val CONNECT_COUNT = 4
        const val TOTAL_CELLS = ROWS * COLS
        const val DISCS_PER_PLAYER = TOTAL_CELLS / 2

        private val DIRECTIONS = listOf(
            0 to 1,   // Horizontal
            1 to 0,   // Vertical
            1 to 1,   // Diagonal down-right
            1 to -1   // Diagonal down-left
        )

        private fun indexOf(row: Int, col: Int): Int = row * COLS + col

        fun empty(): BoardState = BoardState()
    }
}
