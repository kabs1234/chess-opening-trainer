package chess.openings.data.notes

import kotlinx.coroutines.flow.Flow

data class EngineScore(val centipawns: Int? = null, val mateInMoves: Int? = null)

data class PositionNotes(
    val text: String? = null,
    val sourceUrl: String? = null,
    val score: EngineScore? = null,
)

enum class NotesError { NO_CONNECTION, TOO_MANY_REQUESTS, SERVER_UNAVAILABLE }

interface NotesRepository {
    fun observe(moves: List<String>): Flow<PositionNotes?>

    suspend fun refreshIfStale(moves: List<String>): NotesError?

    suspend fun refresh(moves: List<String>): NotesError?
}
