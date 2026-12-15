package chess.openings.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PositionDao {
    @Query("SELECT * FROM positions WHERE moves = :moves")
    fun observe(moves: String): Flow<PositionEntity?>

    @Query("SELECT * FROM positions WHERE moves = :moves")
    suspend fun find(moves: String): PositionEntity?

    @Upsert
    suspend fun upsert(position: PositionEntity)
}
