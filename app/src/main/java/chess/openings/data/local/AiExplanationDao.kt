package chess.openings.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AiExplanationDao {
    @Query("SELECT text FROM ai_explanations WHERE topic = :topic")
    fun observeText(topic: String): Flow<String?>

    @Upsert
    suspend fun upsert(explanation: AiExplanationEntity)
}
