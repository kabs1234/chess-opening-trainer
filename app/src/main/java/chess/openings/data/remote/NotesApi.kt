package chess.openings.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class NoteDto(val text: String, val sourceUrl: String)

@Serializable
data class EvaluationDto(val centipawns: Int? = null, val mate: Int? = null, val depth: Int)

@Serializable
data class PositionNotesDto(val note: NoteDto?, val evaluation: EvaluationDto?, val isComplete: Boolean)

interface NotesApi {
    @GET("v1/notes")
    suspend fun getNotes(@Query("moves") moves: String): PositionNotesDto
}
