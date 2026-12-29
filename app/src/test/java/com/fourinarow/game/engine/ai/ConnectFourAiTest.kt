package com.fourinarow.game.engine.ai

import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.BoardState
import com.fourinarow.game.engine.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ConnectFourAiTest {

    private fun boardFromRows(vararg rows: String): BoardState {
        require(rows.size == BoardState.ROWS)
        val cells = rows.flatMap { row ->
            require(row.length == BoardState.COLS)
            row.map { ch ->
                when (ch) {
                    'R' -> Player.RED
                    'Y' -> Player.YELLOW
                    '.' -> null
                    else -> error("Invalid char: $ch")
                }
            }
        }
        return BoardState(cells)
    }

    @Test
    fun takesImmediateHorizontalWinAcrossAllDifficulties() {
        val winBoard = boardFromRows(
            ".......",
            ".......",
            ".......",
            ".......",
            "R.R....",
            ".YYY.RR"
        )
        val ai = ConnectFourAi(Random(42))
        for (diff in AiDifficulty.entries) {
            val move = ai.chooseMove(winBoard, Player.YELLOW, diff)
            assertTrue("Expected col 0 or 4 to win on $diff, got $move", move == 0 || move == 4)
        }
    }

    @Test
    fun takesImmediateVerticalWin() {
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            "...Y...",
            "..RY...",
            ".RRY..."
        )
        val ai = ConnectFourAi(Random(1))
        for (diff in AiDifficulty.entries) {
            assertEquals(3, ai.chooseMove(board, Player.YELLOW, diff))
        }
    }

    @Test
    fun takesImmediateDiagonalWin() {
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            "..YR...",
            ".YRR...",
            "YRRR..."
        )
        // Playing col 3 lands at row 2 col 3, completing diagonal (5,0)-(4,1)-(3,2)-(2,3)
        val ai = ConnectFourAi(Random(7))
        for (diff in AiDifficulty.entries) {
            assertEquals(3, ai.chooseMove(board, Player.YELLOW, diff))
        }
    }

    @Test
    fun blocksOpponentImmediateWinOnMediumAndHard() {
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            ".......",
            "Y......",
            "Y.RRR.."
        )
        val ai = ConnectFourAi(Random(99))
        for (diff in listOf(AiDifficulty.MEDIUM, AiDifficulty.HARD)) {
            val move = ai.chooseMove(board, Player.YELLOW, diff)
            assertTrue("Expected block at col 1 or 5, got $move", move == 1 || move == 5)
        }
    }

    @Test
    fun prefersOwnImmediateWinOverBlockingOpponent() {
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            "R.....Y",
            "R.....Y",
            "R.....Y"
        )
        val ai = ConnectFourAi(Random(3))
        // Yellow can win immediately in col 6 instead of blocking Red in col 0
        for (diff in AiDifficulty.entries) {
            assertEquals(6, ai.chooseMove(board, Player.YELLOW, diff))
        }
    }

    @Test
    fun hardAiOpensInCenterColumn() {
        val ai = ConnectFourAi(Random(5))
        assertEquals(3, ai.chooseMove(BoardState.empty(), Player.YELLOW, AiDifficulty.HARD))
        assertEquals(3, ai.chooseMove(BoardState.empty(), Player.RED, AiDifficulty.MEDIUM))
    }

    @Test
    fun hardAiAvoidsBlunderThatGivesOpponentWinningSlotAbove() {
        // Red has 3-in-a-row on row 4 cols 0,1,2 and needs (4,3) to win.
        // Currently col 3 has NO disc at row 5, so if Yellow plays col 3 (5,3),
        // Red immediately drops col 3 (4,3) and wins!
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            ".......",
            "RRR....",
            "YYR.Y.."
        )
        val ai = ConnectFourAi(Random(11))
        val move = ai.chooseMove(board, Player.YELLOW, AiDifficulty.HARD)
        assertNotNull(move)
        assertNotEquals("AI must not gift Red a winning drop at (4,3)", 3, move)
    }

    @Test
    fun hardAiBlocksOpenTwoSidedForkThreat() {
        // Classic Connect 4 trap: Red has (5,2) and (5,3). If Yellow doesn't block col 1 or col 4,
        // Red plays the other and creates an unstoppable double-ended 3-in-a-row!
        val board = boardFromRows(
            ".......",
            ".......",
            ".......",
            ".......",
            ".......",
            "..RR..Y"
        )
        val ai = ConnectFourAi(Random(17))
        val move = ai.chooseMove(board, Player.YELLOW, AiDifficulty.HARD)
        assertTrue("Expected Hard AI to block the open fork at col 1 or 4, got $move", move == 1 || move == 4)
    }

    @Test
    fun neverPlaysInFullColumnAndReturnsNullWhenBoardFull() {
        // Full draw board
        val fullBoard = boardFromRows(
            "RRYRRYY",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR"
        )
        val ai = ConnectFourAi(Random(13))
        assertNull(ai.chooseMove(fullBoard, Player.YELLOW, AiDifficulty.HARD))

        // Only col 5 has a single open slot at top
        val oneSlotBoard = boardFromRows(
            "RRYRR.Y",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR",
            "RRYRRYY",
            "YYRYYRR"
        )
        assertEquals(5, ai.chooseMove(oneSlotBoard, Player.YELLOW, AiDifficulty.HARD))
    }

    @Test
    fun hardAiRespondsQuicklyInMidgame() {
        val midgame = boardFromRows(
            ".......",
            ".......",
            "...R...",
            "..YY...",
            "..RRY..",
            ".RYRRY."
        )
        val ai = ConnectFourAi(Random(23))
        val start = System.currentTimeMillis()
        val move = ai.chooseMove(midgame, Player.YELLOW, AiDifficulty.HARD)
        val elapsed = System.currentTimeMillis() - start

        assertNotNull(move)
        assertTrue(midgame.canDrop(move!!))
        assertTrue("Expected Hard AI to finish within 2000ms, took ${elapsed}ms", elapsed < 2000L)
    }
}
