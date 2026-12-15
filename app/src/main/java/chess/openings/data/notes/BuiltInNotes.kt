package chess.openings.data.notes

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BuiltInNotes(
    private val openings: Map<String, String>,
    private val moves: Map<String, String>,
) {
    fun openingIdea(openingId: String): String? = openings[openingId]

    fun moveIdea(playedMoves: List<String>): String? = moves[playedMoves.joinToString(" ")]

    companion object {
        fun parse(json: String): BuiltInNotes = Json.decodeFromString(json)
    }
}
