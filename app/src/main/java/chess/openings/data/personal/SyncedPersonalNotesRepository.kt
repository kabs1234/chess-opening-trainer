package chess.openings.data.personal

import chess.openings.data.account.AccountRepository
import chess.openings.data.local.NoteSyncState
import chess.openings.data.local.PersonalNoteDao
import chess.openings.data.local.PersonalNoteEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class SyncedPersonalNotesRepository(
    private val dao: PersonalNoteDao,
    private val accounts: AccountRepository,
    private val scheduler: NoteSyncScheduler,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : PersonalNotesRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(position: NotePosition): Flow<PersonalNote?> =
        accounts.account.flatMapLatest { account ->
            if (account == null) flowOf(null) else dao.observe(account.id, position.id).map { it?.toPersonalNote() }
        }

    override suspend fun save(position: NotePosition, text: String) {
        val trimmed = text.trim()
        require(trimmed.length in 1..MAX_NOTE_LENGTH) { "A note needs 1 to $MAX_NOTE_LENGTH characters" }
        store(position, trimmed, NoteSyncState.PENDING_SAVE)
    }

    override suspend fun delete(position: NotePosition) = store(position, text = "", NoteSyncState.PENDING_DELETE)

    private suspend fun store(position: NotePosition, text: String, syncState: NoteSyncState) {
        val userId = accounts.account.value?.id ?: return
        dao.upsert(PersonalNoteEntity(userId, position.id, text, currentTimeMillis(), syncState))
        scheduler.schedule()
    }
}

private fun PersonalNoteEntity.toPersonalNote() = PersonalNote(text, isSynced = syncState == NoteSyncState.SYNCED)
