package chess.openings.data.personal

import kotlinx.coroutines.flow.Flow

const val MAX_NOTE_LENGTH = 500

data class NotePosition(val openingId: String, val moves: List<String>) {
    val id: String get() = "$openingId:${moves.joinToString("_")}"
}

data class PersonalNote(val text: String, val isSynced: Boolean)

interface PersonalNotesRepository {
    fun observe(position: NotePosition): Flow<PersonalNote?>

    suspend fun save(position: NotePosition, text: String)

    suspend fun delete(position: NotePosition)
}

fun interface NoteSyncScheduler {
    fun schedule()
}
