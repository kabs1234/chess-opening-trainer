package chess.openings.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PracticeResultEntity::class,
        PositionEntity::class,
        AiExplanationEntity::class,
        SavedOpeningEntity::class,
        SavedOpeningPositionEntity::class,
        PersonalNoteEntity::class,
    ],
    version = 5,
)
abstract class OpeningDatabase : RoomDatabase() {
    abstract fun practiceResultDao(): PracticeResultDao

    abstract fun positionDao(): PositionDao

    abstract fun aiExplanationDao(): AiExplanationDao

    abstract fun savedOpeningDao(): SavedOpeningDao

    abstract fun personalNoteDao(): PersonalNoteDao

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

        private val ADD_SAVED_OPENINGS = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `saved_openings` (`openingId` TEXT NOT NULL, `hasFailed` INTEGER NOT NULL, PRIMARY KEY(`openingId`))")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_opening_positions` (
                        `openingId` TEXT NOT NULL,
                        `moves` TEXT NOT NULL,
                        PRIMARY KEY(`openingId`, `moves`),
                        FOREIGN KEY(`openingId`) REFERENCES `saved_openings`(`openingId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
            }
        }

        private val ADD_PERSONAL_NOTES = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personal_notes` (
                        `userId` TEXT NOT NULL,
                        `positionId` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        PRIMARY KEY(`userId`, `positionId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun create(context: Context): OpeningDatabase =
            Room.databaseBuilder(context, OpeningDatabase::class.java, FILE_NAME)
                .addMigrations(ADD_POSITIONS, ADD_AI_EXPLANATIONS, ADD_SAVED_OPENINGS, ADD_PERSONAL_NOTES)
                .build()
    }
}
