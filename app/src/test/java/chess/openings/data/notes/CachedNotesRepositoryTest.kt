package chess.openings.data.notes

import chess.openings.data.local.PositionDao
import chess.openings.data.local.PositionEntity
import chess.openings.data.remote.EvaluationDto
import chess.openings.data.remote.NoteDto
import chess.openings.data.remote.NotesApi
import chess.openings.data.remote.PositionNotesDto
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

private const val MILLIS_PER_DAY = 86_400_000L

class CachedNotesRepositoryTest {
    private class FakePositionDao : PositionDao {
        private val rows = MutableStateFlow<Map<String, PositionEntity>>(emptyMap())

        override fun observe(moves: String): Flow<PositionEntity?> = rows.map { it[moves] }

        override suspend fun find(moves: String): PositionEntity? = rows.value[moves]

        override suspend fun upsert(position: PositionEntity) = rows.update { it + (position.moves to position) }
    }

    private class FakeNotesApi : NotesApi {
        var answer: () -> PositionNotesDto = { COMPLETE_NOTES }
        var requests = emptyList<String>()
            private set

        override suspend fun getNotes(moves: String): PositionNotesDto {
            requests = requests + moves
            return answer()
        }
    }

    private val api = FakeNotesApi()
    private var now = 0L
    private val repository = CachedNotesRepository(FakePositionDao(), api, currentTimeMillis = { now })
    private val moves = listOf("e4", "e5")

    @Test
    fun fetchedNotesReachObserversFromTheDatabase() = runBlocking {
        assertNull(repository.observe(moves).first())

        assertNull(repository.refreshIfStale(moves))

        assertEquals(
            PositionNotes(text = "Both sides share the centre.", sourceUrl = "https://example.org", score = EngineScore(centipawns = 18)),
            repository.observe(moves).first(),
        )
        assertEquals(listOf("e4,e5"), api.requests)
    }

    @Test
    fun notesAreRequestedAgainOnlyAfterAMonth() = runBlocking {
        repository.refreshIfStale(moves)
        now = 29 * MILLIS_PER_DAY
        repository.refreshIfStale(moves)
        assertEquals(1, api.requests.size)

        now = 31 * MILLIS_PER_DAY
        repository.refreshIfStale(moves)
        assertEquals(2, api.requests.size)
    }

    @Test
    fun savedNotesSurviveAFailedRefresh() = runBlocking {
        repository.refresh(moves)
        api.answer = { throw IOException("offline") }

        assertEquals(NotesError.NO_CONNECTION, repository.refresh(moves))

        assertEquals("Both sides share the centre.", repository.observe(moves).first()?.text)
    }

    @Test
    fun incompleteAnswerKeepsSavedPartsAndIsRequestedAgain() = runBlocking {
        repository.refresh(moves)
        api.answer = { COMPLETE_NOTES.copy(evaluation = null, isComplete = false) }

        repository.refresh(moves)
        assertEquals(EngineScore(centipawns = 18), repository.observe(moves).first()?.score)

        repository.refreshIfStale(moves)
        assertEquals(3, api.requests.size)
    }

    @Test
    fun serverErrorsAreToldApart() = runBlocking {
        api.answer = { throw HttpException(Response.error<Unit>(429, "".toResponseBody())) }
        assertEquals(NotesError.TOO_MANY_REQUESTS, repository.refresh(moves))

        api.answer = { throw HttpException(Response.error<Unit>(502, "".toResponseBody())) }
        assertEquals(NotesError.SERVER_UNAVAILABLE, repository.refresh(moves))
    }

    private companion object {
        val COMPLETE_NOTES = PositionNotesDto(
            note = NoteDto(text = "Both sides share the centre.", sourceUrl = "https://example.org"),
            evaluation = EvaluationDto(centipawns = 18, depth = 70),
            isComplete = true,
        )
    }
}
