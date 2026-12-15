package chess.openings.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PracticeResultEntity::class, PositionEntity::class, AiExplanationEntity::class], version = 3)
abstract class OpeningDatabase : RoomDatabase() {
    abstract fun practiceResultDao(): PracticeResultDao

    abstract fun positionDao(): PositionDao

    abstract fun aiExplanationDao(): AiExplanationDao

    companion object {
        private const val FILE_NAME = "openings.db"

        private val ADD_POSITIONS = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `positions` (
                        `moves` TEXT NOT NULL,
                        `noteText` TEXT,
                        `noteSourceUrl` TEXT,
                        `centipawns` INTEGER,
                        `mateInMoves` INTEGER,
                        `isComplete` INTEGER NOT NULL,
                        `fetchedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`moves`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val ADD_AI_EXPLANATIONS = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `ai_explanations` (`topic` TEXT NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`topic`))")
            }
        }

        fun create(context: Context): OpeningDatabase =
            Room.databaseBuilder(context, OpeningDatabase::class.java, FILE_NAME)
                .addMigrations(ADD_POSITIONS, ADD_AI_EXPLANATIONS)
                .build()
    }
}
