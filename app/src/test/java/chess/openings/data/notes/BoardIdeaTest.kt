package chess.openings.data.notes

import chess.openings.data.Opening
import chess.openings.data.OpeningCatalog
import chess.openings.model.Board
import chess.openings.model.ChessPosition
import chess.openings.model.Piece
import chess.openings.model.PieceColor
import chess.openings.model.PieceType
import chess.openings.model.squareName
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign
import org.junit.Assert.assertEquals
import org.junit.Test

private val EXPLAINED_OPENINGS = setOf("italian", "qgd", "french-advance", "kings-indian")

class BoardIdeaTest {
    private data class Case(val name: String, val board: Board, val idea: BoardIdea?)

    private data class Step(val from: String, val to: String) {
        val files = to[0] - from[0]
        val ranks = to[1] - from[1]
        val length = max(abs(files), abs(ranks))

        fun squaresBetween(): List<String> = (1 until length).map {
            squareName(from[0] - 'a' + files.sign * it, from[1].digitToInt() + ranks.sign * it)
        }
    }

    private val notes = BuiltInNotes.parse(File("src/main/assets/built_in_notes.json").readText())
    private val cases = OpeningCatalog.OPENINGS.filter { it.id in EXPLAINED_OPENINGS }.flatMap(::casesOf)

    private fun casesOf(opening: Opening): List<Case> = opening.lines.flatMap { line ->
        (0..line.moves.size).map { count ->
            val played = line.displayMoves.take(count)
            Case(
                name = "${opening.id} ${played.joinToString(" ")}",
                board = ChessPosition.after(line.moves.take(count)).pieces,
                idea = notes.boardIdeaFor(opening.id, played),
            )
        }
    }

    @Test
    fun everyExplainedPositionHasABoardIdea() {
        assertEquals(emptyList<String>(), cases.filter { it.idea == null }.map { it.name })
    }

    @Test
    fun controlArrowsShowSquaresThePieceReallyReaches() {
        val wrong = cases.flatMap { case ->
            case.idea?.controls.orEmpty()
                .filterNot { controls(case.board, Step(it.take(2), it.drop(2))) }
                .map { "${case.name}: $it" }
        }

        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun planArrowsFollowTheWayThePieceMoves() {
        val wrong = cases.flatMap { case ->
            case.idea?.plans.orEmpty()
                .filterNot { route ->
                    val piece = case.board[route.take(2)]
                    piece != null && route.chunked(2).zipWithNext(::Step).all { canTravel(piece, it) }
                }
                .map { "${case.name}: $it" }
        }

        assertEquals(emptyList<String>(), wrong)
    }

    private fun controls(board: Board, step: Step): Boolean {
        val piece = board[step.from] ?: return false
        val isPawnCapture = abs(step.files) == 1 && step.ranks == forwardOf(piece)
        val hasShape = if (piece.type == PieceType.PAWN) isPawnCapture else hasMoveShape(piece.type, step)
        return hasShape && (piece.type == PieceType.KNIGHT || step.squaresBetween().none { it in board })
    }

    private fun canTravel(piece: Piece, step: Step): Boolean = when (piece.type) {
        PieceType.PAWN -> step.ranks * forwardOf(piece) in 1..2 && step.files == 0
        PieceType.KING -> step.ranks == 0 && step.files == 2
        else -> hasMoveShape(piece.type, step)
    }

    private fun hasMoveShape(type: PieceType, step: Step): Boolean {
        val isStraight = step.files == 0 || step.ranks == 0
        val isDiagonal = abs(step.files) == abs(step.ranks)
        return when (type) {
            PieceType.KNIGHT -> setOf(abs(step.files), abs(step.ranks)) == setOf(1, 2)
            PieceType.BISHOP -> isDiagonal
            PieceType.ROOK -> isStraight
            PieceType.QUEEN -> isStraight || isDiagonal
            PieceType.KING -> step.length == 1
            PieceType.PAWN -> false
        }
    }

    private fun forwardOf(piece: Piece): Int = if (piece.color == PieceColor.WHITE) 1 else -1
}
