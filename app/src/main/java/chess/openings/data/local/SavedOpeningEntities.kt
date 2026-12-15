package chess.openings.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "saved_openings")
data class SavedOpeningEntity(@PrimaryKey val openingId: String, val hasFailed: Boolean)

@Entity(
    tableName = "saved_opening_positions",
    primaryKeys = ["openingId", "moves"],
    foreignKeys = [
        ForeignKey(
            entity = SavedOpeningEntity::class,
            parentColumns = ["openingId"],
            childColumns = ["openingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SavedOpeningPositionEntity(val openingId: String, val moves: String)

data class SavedOpeningWithProgress(
    val openingId: String,
    val hasFailed: Boolean,
    val totalPositions: Int,
    val downloadedPositions: Int,
)
