package chess.openings.data.personal

import chess.openings.data.local.NoteSyncState
import chess.openings.data.local.PersonalNoteDao
import chess.openings.data.local.PersonalNoteEntity
import java.io.IOException

data class RemoteNote(val positionId: String, val text: String, val updatedAtMillis: Long)

class NoteSyncException(message: String, cause: Throwable? = null) : IOException(message, cause)

interface RemotePersonalNotes {
    suspend fun fetchAll(userId: String): List<RemoteNote>

    suspend fun save(userId: String, note: RemoteNote)

    suspend fun delete(userId: String, positionId: String)
}

class PersonalNoteSyncer(private val dao: PersonalNoteDao, private val remote: RemotePersonalNotes) {
    suspend fun sync(userId: String) {
        val remoteNotes = remote.fetchAll(userId).associateBy { it.positionId }
        val (winning, outdated) = dao.findPending(userId).partition { it.isNewerThan(remoteNotes[it.positionId]) }

        outdated.forEach { dao.deleteVersion(userId, it.positionId, it.updatedAtMillis) }
        winning.forEach { upload(it) }
        dao.replaceSynced(userId, remote.fetchAll(userId).map { it.toEntity(userId) })
    }

    private suspend fun upload(note: PersonalNoteEntity) {
        if (note.syncState == NoteSyncState.PENDING_DELETE) {
            remote.delete(note.userId, note.positionId)
            dao.deleteVersion(note.userId, note.positionId, note.updatedAtMillis)
        } else {
            remote.save(note.userId, RemoteNote(note.positionId, note.text, note.updatedAtMillis))
            dao.markSynced(note.userId, note.positionId, note.updatedAtMillis)
        }
    }
}

private fun PersonalNoteEntity.isNewerThan(other: RemoteNote?): Boolean =
    other == null || updatedAtMillis >= other.updatedAtMillis

private fun RemoteNote.toEntity(userId: String) =
    PersonalNoteEntity(userId, positionId, text, updatedAtMillis, NoteSyncState.SYNCED)
