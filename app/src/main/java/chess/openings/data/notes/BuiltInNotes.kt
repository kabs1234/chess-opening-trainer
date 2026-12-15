package chess.openings.data.notes

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BoardIdea(
    val controls: List<String> = emptyList(),
    val plans: List<String> = emptyList(),
    val keySquares: List<String> = emptyList(),
)

@Serializable
data class BuiltInNotes(
    private val openings: Map<String, String>,
    private val moves: Map<String, String>,
    private val boardIdeas: Map<String, BoardIdea> = emptyMap(),
) {
    fun openingIdea(openingId: String): String? = openings[openingId]

    fun moveIdea(playedMoves: List<String>): String? = moves[playedMoves.joinToString(" ")]

    fun boardIdeaFor(openingId: String, playedMoves: List<String>): BoardIdea? =
        boardIdeas[if (playedMoves.isEmpty()) openingId else playedMoves.joinToString(" ")]

    companion object {
        fun parse(json: String): BuiltInNotes = Json.decodeFromString(json)
    }
}
