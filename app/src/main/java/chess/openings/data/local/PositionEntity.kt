package chess.openings.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "positions")
data class PositionEntity(
    @PrimaryKey val moves: String,
    val noteText: String?,
    val noteSourceUrl: String?,
    val centipawns: Int?,
    val mateInMoves: Int?,
    val isComplete: Boolean,
    val fetchedAtMillis: Long,
)
