package com.fourinarow.game.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun initialState_hasEmpty7x6BoardAnd21DiscsEach() {
        val state = GameEngine.initialState()

        assertEquals(6, BoardState.ROWS)
        assertEquals(7, BoardState.COLS)
        assertEquals(Player.RED, state.currentPlayer)
        assertEquals(Player.RED, state.startingPlayer)
        assertEquals(GameStatus.InProgress, state.status)
        assertEquals(21, state.board.remainingDiscs(Player.RED))
        assertEquals(21, state.board.remainingDiscs(Player.YELLOW))
        assertEquals((0..6).toList(), state.board.availableColumns())
        assertFalse(state.canUndo)
        assertFalse(state.isGameOver)
    }

    @Test
    fun dropDisc_appliesGravityAndAlternatesTurns() {
        var state = GameEngine.initialState()

        state = requireNotNull(GameEngine.dropDisc(state, 3))
        assertEquals(Player.RED, state.board[5, 3])
        assertEquals(Player.YELLOW, state.currentPlayer)
        assertEquals(20, state.board.remainingDiscs(Player.RED))
        assertEquals(21, state.board.remainingDiscs(Player.YELLOW))

        state = requireNotNull(GameEngine.dropDisc(state, 3))
        assertEquals(Player.YELLOW, state.board[4, 3])
        assertEquals(Player.RED, state.currentPlayer)
        assertEquals(20, state.board.remainingDiscs(Player.YELLOW))
    }

    @Test
    fun dropDisc_rejectsOutOfBoundsAndFullColumn() {
        var state = GameEngine.initialState()
        assertNull(GameEngine.dropDisc(state, -1))
        assertNull(GameEngine.dropDisc(state, 7))

        // Fill column 0 (6 rows tall)
        repeat(6) {
            state = requireNotNull(GameEngine.dropDisc(state, 0))
        }
        assertFalse(state.board.canDrop(0))
        assertFalse(0 in state.board.availableColumns())
        assertNull(GameEngine.dropDisc(state, 0))
    }

    @Test
    fun horizontalWin_detectedAndUpdatesScore() {
        var state = GameEngine.initialState()
        // Red plays 0, 1, 2, 3 on bottom row; Yellow plays 0, 1, 2 on row 4
        val moves = listOf(0, 0, 1, 1, 2, 2, 3)
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val status = state.status as? GameStatus.Won
        assertNotNull(status)
        assertEquals(Player.RED, status!!.winner)
        assertEquals(
            setOf(Cell(5, 0), Cell(5, 1), Cell(5, 2), Cell(5, 3)),
            status.winningCells.toSet()
        )
        assertEquals(1, state.scoreBoard.redWins)
        assertEquals(0, state.scoreBoard.yellowWins)
        // No further moves allowed after win
        assertNull(GameEngine.dropDisc(state, 4))
    }

    @Test
    fun verticalWin_detected() {
        var state = GameEngine.initialState()
        // Red stacks col 2 four times; Yellow stacks col 3 three times
        val moves = listOf(2, 3, 2, 3, 2, 3, 2)
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val status = state.status as? GameStatus.Won
        assertNotNull(status)
        assertEquals(Player.RED, status!!.winner)
        assertEquals(
            setOf(Cell(5, 2), Cell(4, 2), Cell(3, 2), Cell(2, 2)),
            status.winningCells.toSet()
        )
    }

    @Test
    fun diagonalUpRightWin_detected() {
        var state = GameEngine.initialState()
        // Build Red diagonal at (5,0), (4,1), (3,2), (2,3)
        val moves = listOf(
            0, // R (5,0)
            1, // Y (5,1)
            1, // R (4,1)
            2, // Y (5,2)
            2, // R (4,2)
            3, // Y (5,3)
            2, // R (3,2)
            3, // Y (4,3)
            3, // R (3,3)
            6, // Y (5,6)
            3  // R (2,3) -> diagonal win!
        )
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val status = state.status as? GameStatus.Won
        assertNotNull(status)
        assertEquals(Player.RED, status!!.winner)
        assertEquals(
            setOf(Cell(5, 0), Cell(4, 1), Cell(3, 2), Cell(2, 3)),
            status.winningCells.toSet()
        )
    }

    @Test
    fun diagonalDownRightWin_detectedForYellow() {
        var state = GameEngine.initialState()
        // Build Yellow diagonal at (2,0), (3,1), (4,2), (5,3)
        val exactMoves = listOf(
            0, // R (5,0)
            3, // Y (5,3)
            2, // R (5,2)
            2, // Y (4,2)
            1, // R (5,1)
            0, // Y (4,0)
            1, // R (4,1)
            1, // Y (3,1)
            0, // R (3,0)
            0  // Y (2,0) -> Yellow wins (2,0)-(3,1)-(4,2)-(5,3)!
        )
        for (col in exactMoves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val status = state.status as? GameStatus.Won
        assertNotNull(status)
        assertEquals(Player.YELLOW, status!!.winner)
        assertEquals(
            setOf(Cell(2, 0), Cell(3, 1), Cell(4, 2), Cell(5, 3)),
            status.winningCells.toSet()
        )
        assertEquals(1, state.scoreBoard.yellowWins)
    }

    @Test
    fun connectFive_returnsAllFiveWinningCells() {
        var state = GameEngine.initialState()
        // Red places at cols 0,1 and 3,4 then bridges with col 2 for 5 in a row
        val moves = listOf(
            0, 0,
            1, 1,
            3, 3,
            4, 4,
            2
        )
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val status = state.status as? GameStatus.Won
        assertNotNull(status)
        assertEquals(5, status!!.winningCells.size)
        assertEquals(
            setOf(Cell(5, 0), Cell(5, 1), Cell(5, 2), Cell(5, 3), Cell(5, 4)),
            status.winningCells.toSet()
        )
    }

    @Test
    fun fullBoardWithNoFourInARow_detectedAsDraw() {
        // Known draw pattern for 6 rows x 7 cols (no 4 in a row horizontally, vertically, or diagonally)
        // Row-by-row pattern (row 0 = top, row 5 = bottom):
        // Cols 0,1,2,4,5,6 alternate in blocks of 2 per row; Col 3 breaks horizontal runs.
        val drawGrid = listOf(
            "RRYRRYY",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR"
        )
        val cells = drawGrid.flatMap { row ->
            row.map { ch -> if (ch == 'R') Player.RED else Player.YELLOW }
        }
        // Verify none of the 42 cells have a 4-in-a-row
        val fullBoard = BoardState(cells)
        assertTrue(fullBoard.isFull())
        for (r in 0 until BoardState.ROWS) {
            for (c in 0 until BoardState.COLS) {
                val p = fullBoard[r, c]!!
                assertTrue(
                    "Unexpected win at ($r,$c)",
                    fullBoard.findWinningCells(Move(r, c, p)).isEmpty()
                )
            }
        }
        // Clear top-right cell (0,6) so one last move triggers Draw via GameEngine
        val almostFull = fullBoard.clear(Cell(0, 6))
        val lastPlayer = fullBoard[0, 6]!!
        val preDrawState = GameState(
            board = almostFull,
            currentPlayer = lastPlayer,
            startingPlayer = Player.RED,
            status = GameStatus.InProgress
        )

        val finalState = requireNotNull(GameEngine.dropDisc(preDrawState, 6))
        assertEquals(GameStatus.Draw, finalState.status)
        assertEquals(1, finalState.scoreBoard.draws)
        assertTrue(finalState.isGameOver)
    }

    @Test
    fun undoLastMove_revertsBoardTurnAndWinningScore() {
        var state = GameEngine.initialState()
        val moves = listOf(0, 0, 1, 1, 2, 2, 3) // Red wins on col 3
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }
        assertTrue(state.status is GameStatus.Won)
        assertEquals(1, state.scoreBoard.redWins)

        val undone = requireNotNull(GameEngine.undoLastMove(state))
        assertEquals(GameStatus.InProgress, undone.status)
        assertEquals(Player.RED, undone.currentPlayer)
        assertNull(undone.board[5, 3])
        assertEquals(0, undone.scoreBoard.redWins)
        assertEquals(6, undone.moveHistory.size)
    }

    @Test
    fun startNewRound_alternatesStartingPlayerAndPreservesScores() {
        var state = GameEngine.initialState(startingPlayer = Player.RED)
        val moves = listOf(0, 0, 1, 1, 2, 2, 3)
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val round2 = GameEngine.startNewRound(state, alternateStarter = true)
        assertEquals(2, round2.roundNumber)
        assertEquals(Player.YELLOW, round2.startingPlayer)
        assertEquals(Player.YELLOW, round2.currentPlayer)
        assertEquals(1, round2.scoreBoard.redWins)
        assertEquals(0, round2.board.totalDiscs())
        assertEquals(GameStatus.InProgress, round2.status)

        val round3 = GameEngine.startNewRound(round2, alternateStarter = true)
        assertEquals(3, round3.roundNumber)
        assertEquals(Player.RED, round3.startingPlayer)
    }

    @Test
    fun resetMatch_clearsScoresAndReturnsToRound1() {
        var state = GameEngine.initialState()
        val moves = listOf(0, 0, 1, 1, 2, 2, 3)
        for (col in moves) {
            state = requireNotNull(GameEngine.dropDisc(state, col))
        }

        val reset = GameEngine.resetMatch(state)
        assertEquals(1, reset.roundNumber)
        assertEquals(ScoreBoard(), reset.scoreBoard)
        assertEquals(Player.RED, reset.currentPlayer)
        assertEquals(0, reset.board.totalDiscs())
    }

    @Test
    fun vsAiMode_undoTurnRevertsHumanAndAiReplyTogether() {
        var state = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.HARD)
        assertFalse(state.canUndo)

        // Human (Red) drops col 3 -> AI's turn
        state = requireNotNull(GameEngine.dropDisc(state, 3))
        assertTrue(state.isAiTurn)
        assertTrue(state.canUndo)

        // AI (Yellow) replies col 2 -> Human's turn
        state = requireNotNull(GameEngine.dropDisc(state, 2))
        assertFalse(state.isAiTurn)
        assertEquals(2, state.moveHistory.size)

        // Undo in VS_AI mode reverts BOTH AI's reply and Human's move
        val undone = requireNotNull(GameEngine.undoTurn(state))
        assertEquals(0, undone.moveHistory.size)
        assertEquals(Player.RED, undone.currentPlayer)
        assertFalse(undone.canUndo)
    }

    @Test
    fun vsAiMode_cannotUndoBeforeHumanMovesWhenAiStartsRound() {
        var state = GameEngine.initialState(
            startingPlayer = Player.YELLOW,
            mode = GameMode.VS_AI,
            aiPlayer = Player.YELLOW
        )
        assertTrue(state.isAiTurn)
        assertFalse(state.canUndo)

        // AI makes opening move
        state = requireNotNull(GameEngine.dropDisc(state, 3))
        assertEquals(Player.RED, state.currentPlayer)
        assertFalse(state.canUndo)
        assertNull(GameEngine.undoTurn(state))
    }

    @Test
    fun switchModeAndSetDifficulty_updateStateCleanly() {
        var state = GameEngine.initialState(mode = GameMode.TWO_PLAYER)
        state = requireNotNull(GameEngine.dropDisc(state, 3))

        val aiState = GameEngine.switchMode(state, GameMode.VS_AI)
        assertEquals(GameMode.VS_AI, aiState.mode)
        assertEquals(0, aiState.board.totalDiscs())
        assertEquals(1, aiState.roundNumber)

        val hardState = GameEngine.setAiDifficulty(aiState, AiDifficulty.HARD)
        assertEquals(AiDifficulty.HARD, hardState.aiDifficulty)
    }

    @Test
    fun twoPlayerMode_limitsEachPlayerToOneUndoPerRound() {
        var state = GameEngine.initialState(mode = GameMode.TWO_PLAYER)
        assertEquals(1, state.undosRemainingFor(Player.RED))
        assertEquals(1, state.undosRemainingFor(Player.YELLOW))

        // Red plays col 3, then uses Red's 1 undo
        state = requireNotNull(GameEngine.dropDisc(state, 3))
        state = requireNotNull(GameEngine.undoTurn(state))
        assertEquals(0, state.undosRemainingFor(Player.RED))
        assertEquals(1, state.undosRemainingFor(Player.YELLOW))

        // Red plays col 2 -> Red has 0 undos left, so cannot undo again
        state = requireNotNull(GameEngine.dropDisc(state, 2))
        assertFalse(state.canUndo)
        assertNull(GameEngine.undoTurn(state))

        // Yellow plays col 4 -> Yellow still has 1 undo left and can undo
        state = requireNotNull(GameEngine.dropDisc(state, 4))
        assertTrue(state.canUndo)
        state = requireNotNull(GameEngine.undoTurn(state))
        assertEquals(0, state.undosRemainingFor(Player.YELLOW))

        // Yellow plays col 5 -> Yellow now has 0 undos left
        state = requireNotNull(GameEngine.dropDisc(state, 5))
        assertFalse(state.canUndo)
        assertNull(GameEngine.undoTurn(state))

        // Starting a new round replenishes both players' undos
        val nextRound = GameEngine.startNewRound(state)
        assertEquals(1, nextRound.undosRemainingFor(Player.RED))
        assertEquals(1, nextRound.undosRemainingFor(Player.YELLOW))
    }

    @Test
    fun vsAiMode_humanGetsOneUndoPerRoundAndAiGetsZero() {
        var state = GameEngine.initialState(mode = GameMode.VS_AI, aiPlayer = Player.YELLOW)
        assertEquals(1, state.undosRemainingFor(Player.RED))
        assertEquals(0, state.undosRemainingFor(Player.YELLOW))

        // Turn 1: Human + AI
        state = requireNotNull(GameEngine.dropDisc(state, 3))
        state = requireNotNull(GameEngine.dropDisc(state, 2))
        assertTrue(state.canUndo)

        // Human consumes their 1 undo for this round
        state = requireNotNull(GameEngine.undoTurn(state))
        assertEquals(0, state.undosRemainingFor(Player.RED))
        assertEquals(0, state.moveHistory.size)

        // Turn 2: Human + AI -> Human has 0 undos remaining
        state = requireNotNull(GameEngine.dropDisc(state, 4))
        state = requireNotNull(GameEngine.dropDisc(state, 3))
        assertFalse(state.canUndo)
        assertNull(GameEngine.undoTurn(state))

        // Restarting the round replenishes Human's 1 undo (AI stays 0)
        val restarted = GameEngine.restartCurrentRound(state)
        assertEquals(1, restarted.undosRemainingFor(Player.RED))
        assertEquals(0, restarted.undosRemainingFor(Player.YELLOW))
    }
}
