package chess.openings.data.notes

import chess.openings.data.OpeningCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val EXPLAINED_OPENINGS = setOf("italian", "qgd", "french-advance", "kings-indian")

class BuiltInNotesTest {
    private val notes = BuiltInNotes.parse(File("src/main/assets/built_in_notes.json").readText())

    @Test
    fun everyOpeningHasItsIdeaExplained() {
        val unexplained = OpeningCatalog.OPENINGS.map { it.id }.filter { notes.openingIdea(it) == null }

        assertEquals(emptyList<String>(), unexplained)
    }

    @Test
    fun everyMoveOfTheExplainedOpeningsHasANote() {
        val unexplained = OpeningCatalog.OPENINGS
            .filter { it.id in EXPLAINED_OPENINGS }
            .flatMap { it.lines }
            .flatMap { line -> (1..line.displayMoves.size).map { line.displayMoves.take(it) } }
            .filter { notes.moveIdea(it) == null }

        assertEquals(emptyList<List<String>>(), unexplained)
    }

    @Test
    fun unknownMovesReturnNull() {
        assertNull(notes.moveIdea(listOf("a4")))
    }
}
