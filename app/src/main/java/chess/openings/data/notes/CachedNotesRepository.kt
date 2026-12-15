package chess.openings.data.notes

import chess.openings.data.local.PositionDao
import chess.openings.data.local.PositionEntity
import chess.openings.data.remote.NotesApi
import chess.openings.data.remote.PositionNotesDto
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

private const val FRESH_FOR_MILLIS = 30 * 86_400_000L
private const val HTTP_TOO_MANY_REQUESTS = 429

class CachedNotesRepository(
    private val dao: PositionDao,
    private val api: NotesApi,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : NotesRepository {
    override fun observe(moves: List<String>): Flow<PositionNotes?> =
        dao.observe(moves.toKey()).map { it?.toPositionNotes() }

    override suspend fun refreshIfStale(moves: List<String>): NotesError? {
        val isFresh = dao.find(moves.toKey())?.isFresh() ?: false
        return if (isFresh) null else refresh(moves)
    }

    override suspend fun refresh(moves: List<String>): NotesError? =
        try {
            save(moves.toKey(), api.getNotes(moves.joinToString(",")))
            null
        } catch (_: IOException) {
            NotesError.NO_CONNECTION
        } catch (exception: HttpException) {
            if (exception.code() == HTTP_TOO_MANY_REQUESTS) NotesError.TOO_MANY_REQUESTS else NotesError.SERVER_UNAVAILABLE
        } catch (_: SerializationException) {
            NotesError.SERVER_UNAVAILABLE
        }

    private suspend fun save(key: String, answer: PositionNotesDto) {
        val received = PositionEntity(
            moves = key,
            noteText = answer.note?.text,
            noteSourceUrl = answer.note?.sourceUrl,
            centipawns = answer.evaluation?.centipawns,
            mateInMoves = answer.evaluation?.mate,
            isComplete = answer.isComplete,
            fetchedAtMillis = currentTimeMillis(),
        )
        val saved = dao.find(key)
        dao.upsert(if (received.isComplete || saved == null) received else received.withGapsFilledFrom(saved))
    }

    private fun PositionEntity.isFresh(): Boolean =
        isComplete && currentTimeMillis() - fetchedAtMillis < FRESH_FOR_MILLIS
}

private fun List<String>.toKey(): String = joinToString(" ")

private fun PositionEntity.withGapsFilledFrom(saved: PositionEntity): PositionEntity {
    val hasScore = centipawns != null || mateInMoves != null
    return copy(
        noteText = noteText ?: saved.noteText,
        noteSourceUrl = noteSourceUrl ?: saved.noteSourceUrl,
        centipawns = if (hasScore) centipawns else saved.centipawns,
        mateInMoves = if (hasScore) mateInMoves else saved.mateInMoves,
    )
}

private fun PositionEntity.toPositionNotes() = PositionNotes(
    text = noteText,
    sourceUrl = noteSourceUrl,
    score = if (centipawns == null && mateInMoves == null) null else EngineScore(centipawns, mateInMoves),
)
