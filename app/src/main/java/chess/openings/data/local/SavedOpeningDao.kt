package chess.openings.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedOpeningDao {
    @Query(
        """
        SELECT saved.openingId, saved.hasFailed,
            COUNT(needed.moves) AS totalPositions,
            COUNT(downloaded.moves) AS downloadedPositions
        FROM saved_openings AS saved
        JOIN saved_opening_positions AS needed ON needed.openingId = saved.openingId
        LEFT JOIN positions AS downloaded ON downloaded.moves = needed.moves
        GROUP BY saved.openingId
        """,
    )
    fun observeWithProgress(): Flow<List<SavedOpeningWithProgress>>

    @Query(
        """
        SELECT needed.moves FROM saved_opening_positions AS needed
        LEFT JOIN positions AS downloaded ON downloaded.moves = needed.moves
        WHERE needed.openingId = :openingId AND downloaded.moves IS NULL
        ORDER BY LENGTH(needed.moves)
        """,
    )
    suspend fun findMissingPositions(openingId: String): List<String>

    @Transaction
    suspend fun save(opening: SavedOpeningEntity, positions: List<SavedOpeningPositionEntity>) {
        upsertOpening(opening)
        upsertPositions(positions)
    }

    @Upsert
    suspend fun upsertOpening(opening: SavedOpeningEntity)

    @Upsert
    suspend fun upsertPositions(positions: List<SavedOpeningPositionEntity>)

    @Query("UPDATE saved_openings SET hasFailed = 1 WHERE openingId = :openingId")
    suspend fun markFailed(openingId: String)

    @Query("DELETE FROM saved_openings WHERE openingId = :openingId")
    suspend fun delete(openingId: String)
}
