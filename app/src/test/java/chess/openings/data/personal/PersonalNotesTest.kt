package chess.openings.data.personal

import chess.openings.data.account.Account
import chess.openings.data.account.FakeAccountRepository
import chess.openings.data.local.NoteSyncState
import chess.openings.data.local.PersonalNoteDao
import chess.openings.data.local.PersonalNoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val USER = "uid"

class PersonalNotesTest {
    private class FakePersonalNoteDao : PersonalNoteDao {
        private val rows = MutableStateFlow<Map<Pair<String, String>, PersonalNoteEntity>>(emptyMap())

        override fun observe(userId: String, positionId: String): Flow<PersonalNoteEntity?> =
            rows.map { it[userId to positionId]?.takeIf { note -> note.syncState != NoteSyncState.PENDING_DELETE } }

        override suspend fun findPending(userId: String) =
            rows.value.values.filter { it.userId == userId && it.syncState != NoteSyncState.SYNCED }

        override suspend fun upsert(note: PersonalNoteEntity) = rows.update { it + (note.key to note) }

        override suspend fun markSynced(userId: String, positionId: String, updatedAtMillis: Long) {
            val note = rows.value[userId to positionId]?.takeIf { it.updatedAtMillis == updatedAtMillis } ?: return
            upsert(note.copy(syncState = NoteSyncState.SYNCED))
        }

        override suspend fun deleteVersion(userId: String, positionId: String, updatedAtMillis: Long) =
            rows.update { saved -> saved.filterNot { (key, note) -> key == userId to positionId && note.updatedAtMillis == updatedAtMillis } }

        override suspend fun deleteSynced(userId: String) =
            rows.update { saved -> saved.filterNot { it.value.userId == userId && it.value.syncState == NoteSyncState.SYNCED } }

        override suspend fun insertMissing(notes: List<PersonalNoteEntity>) =
            rows.update { saved -> notes.associateBy { it.key } + saved }

        private val PersonalNoteEntity.key get() = userId to positionId
    }

    private class FakeRemote : RemotePersonalNotes {
        val notes = mutableMapOf<String, RemoteNote>()
        var isReachable = true
        var onSave: suspend () -> Unit = {}

        override suspend fun fetchAll(userId: String): List<RemoteNote> = answer { notes.values.toList() }

        override suspend fun save(userId: String, note: RemoteNote) {
            answer { notes[note.positionId] = note }
            onSave()
        }

        override suspend fun delete(userId: String, positionId: String) {
            answer { notes.remove(positionId) }
        }

        private fun <T> answer(block: () -> T): T = if (isReachable) block() else throw NoteSyncException("offline")
    }

    private val dao = FakePersonalNoteDao()
    private val remote = FakeRemote()
    private val accounts = FakeAccountRepository().apply { account.value = Account(USER, "player@example.com") }
    private var now = 100L
    private var scheduledSyncs = 0
    private val repository = SyncedPersonalNotesRepository(dao, accounts, { scheduledSyncs++ }, currentTimeMillis = { now })
    private val syncer = PersonalNoteSyncer(dao, remote)
    private val position = NotePosition("italian", listOf("e4", "e5"))

    private suspend fun shownNote(): PersonalNote? = repository.observe(position).first()

    @Test
    fun savedNoteIsShownAtOnceAndWaitsForSync() = runTest {
        repository.save(position, "  Attack f7 ")

        assertEquals(PersonalNote("Attack f7", isSynced = false), shownNote())
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun syncUploadsTheNote() = runTest {
        repository.save(position, "Attack f7")

        syncer.sync(USER)

        assertEquals(RemoteNote("italian:e4_e5", "Attack f7", updatedAtMillis = 100), remote.notes["italian:e4_e5"])
        assertEquals(PersonalNote("Attack f7", isSynced = true), shownNote())
    }

    @Test
    fun syncBringsNotesFromAnotherPhone() = runTest {
        remote.notes[position.id] = RemoteNote(position.id, "From my tablet", updatedAtMillis = 50)

        syncer.sync(USER)

        assertEquals(PersonalNote("From my tablet", isSynced = true), shownNote())
    }

    @Test
    fun theNewestVersionWins() = runTest {
        repository.save(position, "Older, from this phone")
        remote.notes[position.id] = RemoteNote(position.id, "Newer, from my tablet", updatedAtMillis = 200)

        syncer.sync(USER)

        assertEquals("Newer, from my tablet", shownNote()?.text)
        assertEquals("Newer, from my tablet", remote.notes[position.id]?.text)
    }

    @Test
    fun deletedNoteDisappearsEverywhere() = runTest {
        repository.save(position, "Attack f7")
        syncer.sync(USER)
        now = 200

        repository.delete(position)
        assertNull(shownNote())
        syncer.sync(USER)

        assertTrue(remote.notes.isEmpty())
        assertNull(shownNote())
    }

    @Test
    fun noteDeletedOnAnotherPhoneIsRemovedHere() = runTest {
        repository.save(position, "Attack f7")
        syncer.sync(USER)
        remote.notes.clear()

        syncer.sync(USER)

        assertNull(shownNote())
    }

    @Test
    fun failedSyncKeepsTheNoteForLater() = runTest {
        repository.save(position, "Attack f7")
        remote.isReachable = false

        assertTrue(runCatching { syncer.sync(USER) }.exceptionOrNull() is NoteSyncException)

        assertEquals(PersonalNote("Attack f7", isSynced = false), shownNote())
    }

    @Test
    fun editMadeDuringASyncIsKept() = runTest {
        repository.save(position, "First")
        remote.onSave = {
            now = 200
            repository.save(position, "Second")
        }

        syncer.sync(USER)

        assertEquals(PersonalNote("Second", isSynced = false), shownNote())
    }

    @Test
    fun notesBelongToTheSignedInUser() = runTest {
        repository.save(position, "Attack f7")

        accounts.account.value = Account("someone-else", "other@example.com")

        assertNull(shownNote())
    }

    @Test
    fun blankNotesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { runTest { repository.save(position, "   ") } }
    }
}
