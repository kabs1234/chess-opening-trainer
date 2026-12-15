package chess.openings.data.offline

import chess.openings.data.Opening
import chess.openings.data.OpeningRepository
import chess.openings.data.local.SavedOpeningDao
import chess.openings.data.local.SavedOpeningEntity
import chess.openings.data.local.SavedOpeningPositionEntity
import chess.openings.data.local.SavedOpeningWithProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomSavedOpeningsRepository(
    private val dao: SavedOpeningDao,
    private val openings: OpeningRepository,
    private val scheduler: DownloadScheduler,
) : SavedOpeningsRepository {
    override val savedOpenings: Flow<Map<String, SavedOpening>> =
        dao.observeWithProgress().map { rows -> rows.associate { it.openingId to it.toSavedOpening() } }

    override suspend fun save(openingId: String) {
        val opening = requireNotNull(openings.getOpening(openingId)) { "Unknown opening $openingId" }
        val positions = opening.positionKeys().map { SavedOpeningPositionEntity(openingId, it) }
        dao.save(SavedOpeningEntity(openingId, hasFailed = false), positions)
        scheduler.schedule(openingId)
    }

    override suspend fun remove(openingId: String) {
        scheduler.cancel(openingId)
        dao.delete(openingId)
    }
}

private fun Opening.positionKeys(): Set<String> =
    lines.flatMap { line -> line.displayMoves.indices.map { line.displayMoves.take(it + 1).joinToString(" ") } }.toSet()

private fun SavedOpeningWithProgress.toSavedOpening() =
    SavedOpening(openingId, downloadedPositions, totalPositions, hasFailed)
