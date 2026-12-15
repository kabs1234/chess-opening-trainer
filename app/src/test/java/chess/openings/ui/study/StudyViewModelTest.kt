package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import chess.openings.data.Opening
import chess.openings.data.OpeningCatalog
import chess.openings.data.OpeningProgress
import chess.openings.data.OpeningRepository
import chess.openings.data.PracticeResult
import chess.openings.data.notes.BuiltInNotes
import chess.openings.data.notes.NotesError
import chess.openings.data.notes.NotesRepository
import chess.openings.data.notes.PositionNotes
import chess.openings.ui.OPENING_ID_ARGUMENT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest {
    private object CatalogRepository : OpeningRepository {
        override val progress = MutableStateFlow(emptyMap<String, OpeningProgress>())

        override fun getOpenings(): List<Opening> = OpeningCatalog.OPENINGS

        override fun getOpening(id: String): Opening? = getOpenings().find { it.id == id }

        override suspend fun recordResult(result: PracticeResult) = Unit
    }

    private class FakeNotesRepository : NotesRepository {
        private val saved = MutableStateFlow<Map<List<String>, PositionNotes>>(emptyMap())
        var nextError: NotesError? = null
        var requested = emptyList<List<String>>()
            private set

        override fun observe(moves: List<String>): Flow<PositionNotes?> = saved.map { it[moves] }

        override suspend fun refreshIfStale(moves: List<String>): NotesError? = refresh(moves)

        override suspend fun refresh(moves: List<String>): NotesError? {
            requested = requested + listOf(moves)
            if (nextError == null) saved.update { it + (moves to notesFor(moves)) }
            return nextError
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val notes = FakeNotesRepository()
    private val viewModel by lazy {
        StudyViewModel(
            savedStateHandle = SavedStateHandle(mapOf(OPENING_ID_ARGUMENT to "italian")),
            repository = CatalogRepository,
            notes = notes,
            builtInNotes = BuiltInNotes(openings = mapOf("italian" to "Aim at f7."), moves = mapOf("e4" to "Take space.")),
        )
    }
    private val explanation get() = viewModel.uiState.value.explanation

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun theStartingPositionExplainsTheOpeningWithoutARequest() = runTest(dispatcher) {
        viewModel
        advanceUntilIdle()

        assertEquals(MoveExplanation(idea = "Aim at f7."), explanation)
        assertTrue(notes.requested.isEmpty())
    }

    @Test
    fun aMoveShowsItsBuiltInIdeaAndThenTheDownloadedNotes() = runTest(dispatcher) {
        viewModel.goForward()
        advanceUntilIdle()

        assertEquals(MoveExplanation(idea = "Take space.", notes = notesFor(listOf("e4"))), explanation)
    }

    @Test
    fun skippingThroughMovesRequestsOnlyTheLastOne() = runTest(dispatcher) {
        viewModel
        advanceUntilIdle()

        repeat(3) { viewModel.goForward(); testScheduler.runCurrent() }
        advanceUntilIdle()

        assertEquals(listOf(listOf("e4", "e5", "Nf3")), notes.requested)
    }

    @Test
    fun failedDownloadKeepsTheIdeaAndCanBeRetried() = runTest(dispatcher) {
        notes.nextError = NotesError.NO_CONNECTION
        viewModel.goForward()
        advanceUntilIdle()
        assertEquals(MoveExplanation(idea = "Take space.", error = NotesError.NO_CONNECTION), explanation)

        notes.nextError = null
        viewModel.retryExplanation()
        advanceUntilIdle()

        assertNull(explanation.error)
        assertEquals(notesFor(listOf("e4")), explanation.notes)
    }

    private companion object {
        fun notesFor(moves: List<String>) = PositionNotes(text = "Notes after ${moves.last()}")
    }
}
