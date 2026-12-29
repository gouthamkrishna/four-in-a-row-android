package com.fourinarow.game.engine.ai

import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.BoardState
import com.fourinarow.game.engine.Player
import kotlin.random.Random

/**
 * Fast, pure-Kotlin Connect 4 AI powered by a 49-bit bitboard representation,
 * Negamax with Alpha-Beta pruning, center-first move ordering, positional &
 * threat-window heuristics, and a fixed-size transposition table.
 *
 * Bitboard layout (7 columns x (6 rows + 1 sentinel bit) = 49 bits):
 *   Col 0: bits  0..5 (bottom..top), sentinel bit  6
 *   Col 1: bits  7..12,              sentinel bit 13
 *   ...
 *   Col 6: bits 42..47,              sentinel bit 48
 *
 * Because each column has a zero sentinel bit above row 5, shifting by:
 *   - 1 (vertical)
 *   - 7 (horizontal)
 *   - 6 (diagonal /)
 *   - 8 (diagonal \)
 * never wraps across column boundaries.
 */
class ConnectFourAi(
    private val random: Random = Random.Default
) {

    /**
     * Selects the best column (0..6) for [aiPlayer] given the current [board] and [difficulty].
     * Returns null only if the board has no playable columns.
     */
    fun chooseMove(
        board: BoardState,
        aiPlayer: Player,
        difficulty: AiDifficulty
    ): Int? {
        val legalCols = board.availableColumns()
        if (legalCols.isEmpty()) return null
        if (legalCols.size == 1) return legalCols.first()

        val bitboard = BitboardPosition.fromBoardState(board, aiPlayer)

        // Always take an immediate winning move if available (all difficulties).
        for (col in MOVE_ORDER) {
            if (bitboard.canPlay(col) && bitboard.isWinningMove(col)) {
                return col
            }
        }

        // Check if opponent has an immediate winning threat on the next turn.
        val opponentThreats = MOVE_ORDER.filter { col ->
            bitboard.canPlay(col) && bitboard.isOpponentWinningMove(col)
        }
        if (opponentThreats.isNotEmpty()) {
            // Easy mode still blocks most obvious threats so it plays sensibly,
            // while occasionally letting beginners sneak a win through.
            if (difficulty != AiDifficulty.EASY || random.nextFloat() < 0.72f) {
                return opponentThreats.first()
            }
        }

        // Opening book micro-optimization for an empty board on Hard/Medium: center is provably best.
        if (bitboard.movesPlayed == 0 && difficulty != AiDifficulty.EASY) {
            return 3
        }

        val depth = adaptiveDepth(difficulty, bitboard.movesPlayed)
        val tt = TranspositionTable(sizePowerOfTwo = 16) // 65,536 entries (~1 MB, fast & bounded)

        val scoredMoves = mutableListOf<Pair<Int, Int>>()
        var alpha = -INF
        val beta = INF

        for (col in MOVE_ORDER) {
            if (!bitboard.canPlay(col)) continue
            val next = bitboard.play(col)
            val score = -negamax(
                pos = next,
                depth = depth - 1,
                alphaInit = -beta,
                betaInit = -alpha,
                tt = tt
            )
            scoredMoves.add(col to score)
            if (score > alpha) {
                alpha = score
            }
        }

        if (scoredMoves.isEmpty()) return legalCols.first()

        return when (difficulty) {
            AiDifficulty.HARD -> {
                // Pick the highest-scoring move (center-first tie-breaking via MOVE_ORDER).
                scoredMoves.maxByOrNull { it.second }?.first ?: legalCols.first()
            }

            AiDifficulty.MEDIUM -> {
                // Strong tactical play with tiny variety among nearly tied top moves.
                val bestScore = scoredMoves.maxOf { it.second }
                val nearBest = scoredMoves.filter { it.second >= bestScore - 12 }
                nearBest[random.nextInt(nearBest.size)].first
            }

            AiDifficulty.EASY -> {
                // Avoid immediate blunder moves that hand the opponent a direct win if alternatives exist,
                // then pick among the top 3 candidates with randomness so beginners have fun.
                val sorted = scoredMoves.sortedByDescending { it.second }
                val safeMoves = sorted.filter { it.second > -WIN_SCORE / 2 }
                val pool = (if (safeMoves.isNotEmpty()) safeMoves else sorted).take(3)
                pool[random.nextInt(pool.size)].first
            }
        }
    }

    private fun adaptiveDepth(difficulty: AiDifficulty, movesPlayed: Int): Int {
        val base = difficulty.searchDepth
        return when (difficulty) {
            AiDifficulty.HARD -> when {
                movesPlayed >= 24 -> base + 3
                movesPlayed >= 16 -> base + 1
                else -> base
            }
            AiDifficulty.MEDIUM -> if (movesPlayed >= 24) base + 1 else base
            AiDifficulty.EASY -> base
        }
    }

    private fun negamax(
        pos: BitboardPosition,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        tt: TranspositionTable
    ): Int {
        var alpha = alphaInit
        var beta = betaInit

        // Draw check
        if (pos.movesPlayed >= BoardState.TOTAL_CELLS) {
            return 0
        }

        // Immediate winning move shortcut: prefer faster wins (higher remaining plies).
        val winScore = WIN_SCORE - pos.movesPlayed
        for (col in MOVE_ORDER) {
            if (pos.canPlay(col) && pos.isWinningMove(col)) {
                return winScore
            }
        }

        // Upper bound tighten: best possible score is winning on our next turn (2 plies later).
        val maxPossible = WIN_SCORE - (pos.movesPlayed + 2)
        if (beta > maxPossible) {
            beta = maxPossible
            if (alpha >= beta) return beta
        }

        if (depth <= 0) {
            return evaluate(pos)
        }

        // Transposition table lookup
        val key = pos.key()
        val ttHit = tt.probe(key, depth, alpha, beta)
        if (ttHit != TranspositionTable.NO_HIT) {
            return ttHit
        }

        val origAlpha = alpha
        var bestScore = -INF

        for (col in MOVE_ORDER) {
            if (!pos.canPlay(col)) continue
            val next = pos.play(col)
            val score = -negamax(next, depth - 1, -beta, -alpha, tt)
            if (score > bestScore) {
                bestScore = score
            }
            if (bestScore > alpha) {
                alpha = bestScore
            }
            if (alpha >= beta) {
                break // Alpha-beta cutoff
            }
        }

        val flag = when {
            bestScore <= origAlpha -> TranspositionTable.FLAG_UPPER
            bestScore >= beta -> TranspositionTable.FLAG_LOWER
            else -> TranspositionTable.FLAG_EXACT
        }
        tt.store(key, depth, bestScore, flag)

        return bestScore
    }

    /**
     * Static heuristic evaluation from the perspective of the side to move ([pos.current]).
     * Evaluates:
     * 1. Center-column control (center discs participate in the most 4-in-a-row lines).
     * 2. All 69 possible 4-cell windows (3-in-a-row + 1 empty, 2-in-a-row + 2 empty).
     * 3. Immediate winning threats (odd/even threat geometry & multi-threat forks).
     */
    internal fun evaluate(pos: BitboardPosition): Int {
        val my = pos.current
        val opp = pos.opponent()
        val empty = FULL_BOARD_MASK and pos.mask.inv()

        var score = 0

        // 1. Center column preference
        for (col in 0 until BoardState.COLS) {
            val colMask = COLUMN_MASKS[col]
            val weight = COLUMN_WEIGHTS[col]
            score += java.lang.Long.bitCount(my and colMask) * weight
            score -= java.lang.Long.bitCount(opp and colMask) * weight
        }

        // 2. Active winning threat cells (cells that would complete a 4-in-a-row)
        val myThreats = computeWinningSpots(my, pos.mask)
        val oppThreats = computeWinningSpots(opp, pos.mask)
        val myThreatCount = java.lang.Long.bitCount(myThreats)
        val oppThreatCount = java.lang.Long.bitCount(oppThreats)
        score += myThreatCount * 65
        score -= oppThreatCount * 75

        // Double threats / forks are huge
        if (myThreatCount >= 2) score += 90
        if (oppThreatCount >= 2) score -= 110

        // 3. Score all 69 four-cell windows using precomputed bitmasks (zero allocation)
        for (window in ALL_WINDOWS) {
            val myInWindow = my and window
            val oppInWindow = opp and window
            if (myInWindow != 0L && oppInWindow != 0L) {
                continue // Blocked window; neither player can complete it
            }
            if (myInWindow != 0L) {
                when (java.lang.Long.bitCount(myInWindow)) {
                    3 -> score += 28
                    2 -> score += 6
                    1 -> score += 1
                }
            } else if (oppInWindow != 0L) {
                when (java.lang.Long.bitCount(oppInWindow)) {
                    3 -> score -= 32
                    2 -> score -= 7
                    1 -> score -= 1
                }
            }
        }

        // Small bonus for playable immediate threats (directly reachable on top of existing discs)
        val playable = (pos.mask + BOTTOM_MASK) and FULL_BOARD_MASK and empty
        score += java.lang.Long.bitCount(myThreats and playable) * 40
        score -= java.lang.Long.bitCount(oppThreats and playable) * 55

        return score
    }

    companion object {
        private const val INF = 1_000_000
        private const val WIN_SCORE = 100_000

        // Center-outward ordering maximizes alpha-beta cutoffs dramatically
        private val MOVE_ORDER = intArrayOf(3, 2, 4, 1, 5, 0, 6)
        private val COLUMN_WEIGHTS = intArrayOf(1, 3, 6, 10, 6, 3, 1)

        private const val HEIGHT = BoardState.ROWS
        private const val WIDTH = BoardState.COLS
        private const val H1 = HEIGHT + 1 // 7 bits per column (6 playable + 1 sentinel)

        private val BOTTOM_MASK: Long = (0 until WIDTH).fold(0L) { acc, col ->
            acc or (1L shl (col * H1))
        }

        private val FULL_BOARD_MASK: Long = BOTTOM_MASK * ((1L shl HEIGHT) - 1L)

        private val COLUMN_MASKS: LongArray = LongArray(WIDTH) { col ->
            (((1L shl HEIGHT) - 1L) shl (col * H1))
        }

        // Precompute all 69 possible 4-cell winning windows as 64-bit masks
        private val ALL_WINDOWS: LongArray = buildList {
            fun bit(rBottom: Int, c: Int): Long = 1L shl (c * H1 + rBottom)
            // Horizontal (6 rows x 4 starts = 24)
            for (r in 0 until HEIGHT) {
                for (c in 0..WIDTH - 4) {
                    add(bit(r, c) or bit(r, c + 1) or bit(r, c + 2) or bit(r, c + 3))
                }
            }
            // Vertical (3 starts x 7 cols = 21)
            for (c in 0 until WIDTH) {
                for (r in 0..HEIGHT - 4) {
                    add(bit(r, c) or bit(r + 1, c) or bit(r + 2, c) or bit(r + 3, c))
                }
            }
            // Diagonal up-right (3 x 4 = 12)
            for (r in 0..HEIGHT - 4) {
                for (c in 0..WIDTH - 4) {
                    add(bit(r, c) or bit(r + 1, c + 1) or bit(r + 2, c + 2) or bit(r + 3, c + 3))
                }
            }
            // Diagonal down-right (3 x 4 = 12)
            for (r in 3 until HEIGHT) {
                for (c in 0..WIDTH - 4) {
                    add(bit(r, c) or bit(r - 1, c + 1) or bit(r - 2, c + 2) or bit(r - 3, c + 3))
                }
            }
        }.toLongArray()

        /**
         * Bitmask of all empty cells that would immediately create a 4-in-a-row for [position].
         */
        private fun computeWinningSpots(position: Long, mask: Long): Long {
            // Vertical (only 3 stacked below can complete a vertical 4)
            var r = (position shl 1) and (position shl 2) and (position shl 3)

            // Horizontal
            var p = (position shl H1) and (position shl (2 * H1))
            r = r or (p and (position shl (3 * H1)))
            r = r or (p and (position ushr H1))
            p = (position ushr H1) and (position ushr (2 * H1))
            r = r or (p and (position shl H1))
            r = r or (p and (position ushr (3 * H1)))

            // Diagonal / (shift = H1 - 1 = 6)
            val d1 = H1 - 1
            p = (position shl d1) and (position shl (2 * d1))
            r = r or (p and (position shl (3 * d1)))
            r = r or (p and (position ushr d1))
            p = (position ushr d1) and (position ushr (2 * d1))
            r = r or (p and (position shl d1))
            r = r or (p and (position ushr (3 * d1)))

            // Diagonal \ (shift = H1 + 1 = 8)
            val d2 = H1 + 1
            p = (position shl d2) and (position shl (2 * d2))
            r = r or (p and (position shl (3 * d2)))
            r = r or (p and (position ushr d2))
            p = (position ushr d2) and (position ushr (2 * d2))
            r = r or (p and (position shl d2))
            r = r or (p and (position ushr (3 * d2)))

            return r and (FULL_BOARD_MASK xor mask)
        }
    }
}

/**
 * Compact 2-Long bitboard position for Connect 4.
 * [current] holds bits for the side to move; [mask] holds bits for all occupied cells.
 */
internal data class BitboardPosition(
    val current: Long,
    val mask: Long,
    val movesPlayed: Int
) {
    fun opponent(): Long = current xor mask

    fun canPlay(col: Int): Boolean = (mask and topMask(col)) == 0L

    fun play(col: Int): BitboardPosition {
        val nextOpponent = current xor mask
        val nextMask = mask or (mask + bottomMask(col))
        return BitboardPosition(
            current = nextOpponent,
            mask = nextMask,
            movesPlayed = movesPlayed + 1
        )
    }

    fun isWinningMove(col: Int): Boolean {
        val moveBit = (mask + bottomMask(col)) and colMask(col)
        return hasFourInARow(current or moveBit)
    }

    fun isOpponentWinningMove(col: Int): Boolean {
        val moveBit = (mask + bottomMask(col)) and colMask(col)
        return hasFourInARow(opponent() or moveBit)
    }

    /**
     * Unique lossless, strictly non-zero key for any valid Connect 4 position.
     */
    fun key(): Long = current + mask + BOTTOM_MASK_KEY

    companion object {
        private const val HEIGHT = BoardState.ROWS
        private const val H1 = HEIGHT + 1
        private val BOTTOM_MASK_KEY: Long = (0 until BoardState.COLS).fold(0L) { acc, col ->
            acc or (1L shl (col * H1))
        }

        private fun topMask(col: Int): Long = 1L shl (col * H1 + HEIGHT - 1)
        private fun bottomMask(col: Int): Long = 1L shl (col * H1)
        private fun colMask(col: Int): Long = ((1L shl HEIGHT) - 1L) shl (col * H1)

        fun hasFourInARow(pos: Long): Boolean {
            // Horizontal (shift = 7)
            var m = pos and (pos ushr H1)
            if ((m and (m ushr (2 * H1))) != 0L) return true
            // Diagonal / (shift = 6)
            m = pos and (pos ushr (H1 - 1))
            if ((m and (m ushr (2 * (H1 - 1)))) != 0L) return true
            // Diagonal \ (shift = 8)
            m = pos and (pos ushr (H1 + 1))
            if ((m and (m ushr (2 * (H1 + 1)))) != 0L) return true
            // Vertical (shift = 1)
            m = pos and (pos ushr 1)
            if ((m and (m ushr 2)) != 0L) return true
            return false
        }

        fun fromBoardState(board: BoardState, sideToMove: Player): BitboardPosition {
            var currentBits = 0L
            var maskBits = 0L
            var count = 0
            for (col in 0 until BoardState.COLS) {
                for (row in 0 until BoardState.ROWS) {
                    val occupant = board[row, col] ?: continue
                    val rowFromBottom = (BoardState.ROWS - 1) - row
                    val bit = 1L shl (col * H1 + rowFromBottom)
                    maskBits = maskBits or bit
                    if (occupant == sideToMove) {
                        currentBits = currentBits or bit
                    }
                    count++
                }
            }
            return BitboardPosition(
                current = currentBits,
                mask = maskBits,
                movesPlayed = count
            )
        }
    }
}

/**
 * Fixed-size direct-mapped transposition table storing alpha-beta bounds with zero per-entry object allocation.
 */
private class TranspositionTable(sizePowerOfTwo: Int) {
    private val size = 1 shl sizePowerOfTwo
    private val indexMask = size - 1

    private val keys = LongArray(size)
    private val values = IntArray(size)
    private val depths = ByteArray(size)
    private val flags = ByteArray(size)

    fun probe(key: Long, depth: Int, alpha: Int, beta: Int): Int {
        val idx = index(key)
        if (keys[idx] != key) return NO_HIT
        if (depths[idx].toInt() < depth) return NO_HIT

        val value = values[idx]
        return when (flags[idx]) {
            FLAG_EXACT -> value
            FLAG_LOWER -> if (value >= beta) value else NO_HIT
            FLAG_UPPER -> if (value <= alpha) value else NO_HIT
            else -> NO_HIT
        }
    }

    fun store(key: Long, depth: Int, value: Int, flag: Byte) {
        val idx = index(key)
        // Always replace if slot is empty, same position, or searched at >= depth
        if (keys[idx] == 0L || keys[idx] == key || depth >= depths[idx].toInt()) {
            keys[idx] = key
            values[idx] = value
            depths[idx] = depth.toByte()
            flags[idx] = flag
        }
    }

    private fun index(key: Long): Int {
        val mixed = key xor (key ushr 23) xor (key ushr 41)
        return (mixed.toInt()) and indexMask
    }

    companion object {
        const val NO_HIT = Int.MIN_VALUE
        const val FLAG_EXACT: Byte = 1
        const val FLAG_LOWER: Byte = 2
        const val FLAG_UPPER: Byte = 3
    }
}
