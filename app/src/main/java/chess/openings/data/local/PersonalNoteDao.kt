package chess.openings.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalNoteDao {
    @Query(
        """
        SELECT * FROM personal_notes
        WHERE userId = :userId AND positionId = :positionId AND syncState != 'PENDING_DELETE'
        """,
    )
    fun observe(userId: String, positionId: String): Flow<PersonalNoteEntity?>

    @Query("SELECT * FROM personal_notes WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun findPending(userId: String): List<PersonalNoteEntity>

    @Upsert
    suspend fun upsert(note: PersonalNoteEntity)

    @Query(
        """
        UPDATE personal_notes SET syncState = 'SYNCED'
        WHERE userId = :userId AND positionId = :positionId AND updatedAtMillis = :updatedAtMillis
        """,
    )
    suspend fun markSynced(userId: String, positionId: String, updatedAtMillis: Long)

    @Query(
        """
        DELETE FROM personal_notes
        WHERE userId = :userId AND positionId = :positionId AND updatedAtMillis = :updatedAtMillis
        """,
    )
    suspend fun deleteVersion(userId: String, positionId: String, updatedAtMillis: Long)

    @Transaction
    suspend fun replaceSynced(userId: String, notes: List<PersonalNoteEntity>) {
        deleteSynced(userId)
        insertMissing(notes)
    }

    @Query("DELETE FROM personal_notes WHERE userId = :userId AND syncState = 'SYNCED'")
    suspend fun deleteSynced(userId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(notes: List<PersonalNoteEntity>)
}
