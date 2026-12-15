package chess.openings.data.local

import androidx.room.Entity

enum class NoteSyncState { SYNCED, PENDING_SAVE, PENDING_DELETE }

@Entity(tableName = "personal_notes", primaryKeys = ["userId", "positionId"])
data class PersonalNoteEntity(
    val userId: String,
    val positionId: String,
    val text: String,
    val updatedAtMillis: Long,
    val syncState: NoteSyncState,
)
