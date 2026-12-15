package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import chess.openings.data.Opening
import chess.openings.data.OpeningCatalog
import chess.openings.data.OpeningProgress
import chess.openings.data.OpeningRepository
import chess.openings.data.PracticeResult
import chess.openings.data.account.Account
import chess.openings.data.account.FakeAccountRepository
import chess.openings.data.ai.AiError
import chess.openings.data.ai.AiExplanationRepository
import chess.openings.data.ai.ExplanationScope
import chess.openings.data.ai.ExplanationTopic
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

    private class FakeAiExplanationRepository : AiExplanationRepository {
        private val saved = MutableStateFlow<Map<ExplanationTopic, String>>(emptyMap())
        var nextError: AiError? = null
        var requested = emptyList<ExplanationTopic>()
            private set

        override fun observe(topic: ExplanationTopic): Flow<String?> = saved.map { it[topic] }

        override suspend fun generate(topic: ExplanationTopic): AiError? {
            requested = requested + topic
            if (nextError == null) saved.update { it + (topic to "AI answer") }
            return nextError
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val notes = FakeNotesRepository()
    private val ai = FakeAiExplanationRepository()
    private val accounts = FakeAccountRepository()
    private val isOnline = MutableStateFlow(true)
    private val viewModel by lazy {
        StudyViewModel(
            savedStateHandle = SavedStateHandle(mapOf(OPENING_ID_ARGUMENT to "italian")),
            repository = CatalogRepository,
            notes = notes,
            builtInNotes = BuiltInNotes(
                openings = mapOf("italian" to "Aim at f7."),
                moves = mapOf("e4" to "Take space.", MAIN_LINE.joinToString(" ") to "Both sides have castled."),
            ),
            aiExplanations = ai,
            accounts = accounts,
            connection = { isOnline },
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

    @Test
    fun guestsAreAskedToSignInAndSendNoAiRequest() = runTest(dispatcher) {
        viewModel
        advanceUntilIdle()

        viewModel.explainWithAi()
        advanceUntilIdle()

        assertEquals(AiAccess.SIGN_IN_REQUIRED, viewModel.uiState.value.aiAccess)
        assertTrue(ai.requested.isEmpty())
    }

    @Test
    fun aiExplainsTheOpeningAtTheStartAndTheMoveAfterwards() = runTest(dispatcher) {
        signIn()

        viewModel.explainWithAi()
        advanceUntilIdle()
        assertEquals(AiExplanation(text = "AI answer"), explanation.ai)

        viewModel.goForward()
        advanceUntilIdle()
        assertEquals(AiExplanation(), explanation.ai)
        viewModel.explainWithAi()
        advanceUntilIdle()

        assertEquals(
            listOf(
                ExplanationTopic("italian", ExplanationScope.OPENING, MAIN_LINE),
                ExplanationTopic("italian", ExplanationScope.MOVE, listOf("e4")),
            ),
            ai.requested,
        )
    }

    @Test
    fun savedAiAnswersStayReadableOfflineWhileNewOnesAreDisabled() = runTest(dispatcher) {
        signIn()
        viewModel.explainWithAi()
        advanceUntilIdle()

        isOnline.value = false
        viewModel.goForward()
        advanceUntilIdle()
        viewModel.explainWithAi()
        viewModel.goBack()
        advanceUntilIdle()

        assertEquals(AiAccess.OFFLINE, viewModel.uiState.value.aiAccess)
        assertEquals("AI answer", explanation.ai.text)
        assertEquals(1, ai.requested.size)
    }

    @Test
    fun failedAiRequestCanBeRepeated() = runTest(dispatcher) {
        signIn()
        ai.nextError = AiError.UNAVAILABLE
        viewModel.explainWithAi()
        advanceUntilIdle()
        assertEquals(AiExplanation(error = AiError.UNAVAILABLE), explanation.ai)

        ai.nextError = null
        viewModel.explainWithAi()
        advanceUntilIdle()

        assertEquals(AiExplanation(text = "AI answer"), explanation.ai)
    }

    @Test
    fun signingOutHidesAiAnswers() = runTest(dispatcher) {
        signIn()
        viewModel.explainWithAi()
        advanceUntilIdle()

        accounts.signOut()
        advanceUntilIdle()

        assertNull(explanation.ai.text)
    }

    private fun signIn() {
        accounts.account.value = Account("uid", "player@example.com")
        viewModel
        dispatcher.scheduler.advanceUntilIdle()
    }

    private companion object {
        val MAIN_LINE = OpeningCatalog.OPENINGS.first { it.id == "italian" }.lines.first().displayMoves

        fun notesFor(moves: List<String>) = PositionNotes(text = "Notes after ${moves.last()}")
    }
}
