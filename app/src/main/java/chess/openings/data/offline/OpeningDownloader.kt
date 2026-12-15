package chess.openings.data.offline

import chess.openings.data.local.SavedOpeningDao
import chess.openings.data.notes.NotesRepository
import kotlinx.coroutines.delay

private const val PAUSE_BETWEEN_REQUESTS_MILLIS = 600L

enum class DownloadOutcome { FINISHED, INTERRUPTED }

class OpeningDownloader(private val dao: SavedOpeningDao, private val notes: NotesRepository) {
    suspend fun download(openingId: String): DownloadOutcome {
        for (position in dao.findMissingPositions(openingId)) {
            if (notes.refresh(position.split(" ")) != null) return DownloadOutcome.INTERRUPTED
            delay(PAUSE_BETWEEN_REQUESTS_MILLIS)
        }
        return DownloadOutcome.FINISHED
    }

    suspend fun giveUp(openingId: String) = dao.markFailed(openingId)
}
