package chess.openings.data.offline

import chess.openings.data.Opening
import chess.openings.data.OpeningCatalog
import chess.openings.data.OpeningProgress
import chess.openings.data.OpeningRepository
import chess.openings.data.PracticeResult
import chess.openings.data.local.SavedOpeningDao
import chess.openings.data.local.SavedOpeningEntity
import chess.openings.data.local.SavedOpeningPositionEntity
import chess.openings.data.local.SavedOpeningWithProgress
import chess.openings.data.notes.NotesError
import chess.openings.data.notes.NotesRepository
import chess.openings.data.notes.PositionNotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedOpeningsTest {
    private object CatalogRepository : OpeningRepository {
        override val progress = MutableStateFlow(emptyMap<String, OpeningProgress>())

        override fun getOpenings(): List<Opening> = OpeningCatalog.OPENINGS

        override fun getOpening(id: String): Opening? = getOpenings().find { it.id == id }

        override suspend fun recordResult(result: PracticeResult) = Unit
    }

    private class FakeSavedOpeningDao(private val downloaded: MutableStateFlow<Set<String>>) : SavedOpeningDao {
        private val openings = MutableStateFlow<Map<String, SavedOpeningEntity>>(emptyMap())
        private var needed = emptySet<SavedOpeningPositionEntity>()

        override fun observeWithProgress(): Flow<List<SavedOpeningWithProgress>> =
            combine(openings, downloaded) { saved, positions ->
                saved.values.map { opening ->
                    val moves = needed.filter { it.openingId == opening.openingId }.map { it.moves }
                    SavedOpeningWithProgress(opening.openingId, opening.hasFailed, moves.size, moves.count { it in positions })
                }
            }

        override suspend fun findMissingPositions(openingId: String): List<String> =
            needed.filter { it.openingId == openingId && it.moves !in downloaded.value }.map { it.moves }

        override suspend fun upsertOpening(opening: SavedOpeningEntity) =
            openings.update { it + (opening.openingId to opening) }

        override suspend fun upsertPositions(positions: List<SavedOpeningPositionEntity>) {
            needed = needed + positions
        }

        override suspend fun markFailed(openingId: String) = upsertOpening(SavedOpeningEntity(openingId, hasFailed = true))

        override suspend fun delete(openingId: String) = openings.update { it - openingId }
    }

    private class FakeNotesRepository(private val downloaded: MutableStateFlow<Set<String>>) : NotesRepository {
        var answersLeft = Int.MAX_VALUE

        override fun observe(moves: List<String>): Flow<PositionNotes?> = emptyFlow()

        override suspend fun refreshIfStale(moves: List<String>): NotesError? = refresh(moves)

        override suspend fun refresh(moves: List<String>): NotesError? {
            if (answersLeft == 0) return NotesError.NO_CONNECTION
            answersLeft--
            downloaded.update { it + moves.joinToString(" ") }
            return null
        }
    }

    private class RecordingScheduler : DownloadScheduler {
        var events = emptyList<String>()
            private set

        override fun schedule(openingId: String) {
            events = events + "schedule $openingId"
        }

        override fun cancel(openingId: String) {
            events = events + "cancel $openingId"
        }
    }

    private val downloaded = MutableStateFlow(emptySet<String>())
    private val dao = FakeSavedOpeningDao(downloaded)
    private val notes = FakeNotesRepository(downloaded)
    private val scheduler = RecordingScheduler()
    private val repository = RoomSavedOpeningsRepository(dao, CatalogRepository, scheduler)
    private val downloader = OpeningDownloader(dao, notes)

    private suspend fun savedItalian(): SavedOpening? = repository.savedOpenings.first()["italian"]

    @Test
    fun savingSchedulesADownloadOfEveryPositionInEveryLine() = runTest {
        repository.save("italian")

        val positions = OpeningCatalog.OPENINGS.first { it.id == "italian" }.lines
            .flatMap { line -> line.moves.indices.map { line.moves.take(it + 1) } }
            .distinct()
        assertEquals(SavedOpening("italian", downloadedPositions = 0, totalPositions = positions.size), savedItalian())
        assertEquals(listOf("schedule italian"), scheduler.events)
    }

    @Test
    fun finishedDownloadMakesTheOpeningReady() = runTest {
        repository.save("italian")

        assertEquals(DownloadOutcome.FINISHED, downloader.download("italian"))

        assertEquals(DownloadStatus.READY, savedItalian()?.status)
    }

    @Test
    fun interruptedDownloadContinuesWhereItStopped() = runTest {
        repository.save("italian")
        notes.answersLeft = 3

        assertEquals(DownloadOutcome.INTERRUPTED, downloader.download("italian"))
        assertEquals(3, savedItalian()?.downloadedPositions)
        assertEquals(DownloadStatus.DOWNLOADING, savedItalian()?.status)

        notes.answersLeft = checkNotNull(savedItalian()).totalPositions - 3
        assertEquals(DownloadOutcome.FINISHED, downloader.download("italian"))
    }

    @Test
    fun savingAgainClearsAFailure() = runTest {
        repository.save("italian")
        downloader.giveUp("italian")
        assertEquals(DownloadStatus.FAILED, savedItalian()?.status)

        repository.save("italian")

        assertEquals(DownloadStatus.DOWNLOADING, savedItalian()?.status)
    }

    @Test
    fun removingCancelsTheDownload() = runTest {
        repository.save("italian")

        repository.remove("italian")

        assertNull(savedItalian())
        assertEquals(listOf("schedule italian", "cancel italian"), scheduler.events)
    }
}
