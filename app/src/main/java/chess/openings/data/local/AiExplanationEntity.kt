package chess.openings.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_explanations")
data class AiExplanationEntity(@PrimaryKey val topic: String, val text: String)
