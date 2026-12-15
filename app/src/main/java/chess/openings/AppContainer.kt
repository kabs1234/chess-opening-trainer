package chess.openings

import android.content.Context
import chess.openings.data.OpeningRepository
import chess.openings.data.account.AccountRepository
import chess.openings.data.ai.AiExplanationRepository
import chess.openings.data.ai.SavedAiExplanationRepository
import chess.openings.data.local.OpeningDatabase
import chess.openings.data.local.RoomOpeningRepository
import chess.openings.data.notes.BuiltInNotes
import chess.openings.data.notes.CachedNotesRepository
import chess.openings.data.notes.NotesRepository
import chess.openings.data.offline.DownloadNotifier
import chess.openings.data.offline.OpeningDownloader
import chess.openings.data.offline.RoomSavedOpeningsRepository
import chess.openings.data.offline.SavedOpeningsRepository
import chess.openings.data.offline.WorkManagerDownloadScheduler
import chess.openings.data.remote.AndroidConnectionMonitor
import chess.openings.data.remote.ConnectionMonitor
import chess.openings.data.remote.FirebaseAccountRepository
import chess.openings.data.remote.createServerClient
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import retrofit2.create

private const val BUILT_IN_NOTES_FILE = "built_in_notes.json"

object AppContainer {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: OpeningRepository
        private set

    lateinit var accounts: AccountRepository
        private set

    lateinit var notes: NotesRepository
        private set

    lateinit var builtInNotes: BuiltInNotes
        private set

    lateinit var aiExplanations: AiExplanationRepository
        private set

    lateinit var connection: ConnectionMonitor
        private set

    lateinit var savedOpenings: SavedOpeningsRepository
        private set

    lateinit var downloader: OpeningDownloader
        private set

    lateinit var downloadNotifier: DownloadNotifier
        private set

    fun init(context: Context) {
        val database = OpeningDatabase.create(context.applicationContext)
        val server = createServerClient(BuildConfig.SERVER_URL)
        repository = RoomOpeningRepository(database.practiceResultDao(), applicationScope)
        notes = CachedNotesRepository(database.positionDao(), server.create())
        builtInNotes = BuiltInNotes.parse(context.assets.open(BUILT_IN_NOTES_FILE).bufferedReader().use { it.readText() })
        accounts = FirebaseAccountRepository(Firebase.auth, Firebase.firestore)
        aiExplanations = SavedAiExplanationRepository(database.aiExplanationDao(), server.create(), accounts)
        connection = AndroidConnectionMonitor(context.applicationContext)
        savedOpenings = RoomSavedOpeningsRepository(
            dao = database.savedOpeningDao(),
            openings = repository,
            scheduler = WorkManagerDownloadScheduler(context.applicationContext),
        )
        downloader = OpeningDownloader(database.savedOpeningDao(), notes)
        downloadNotifier = DownloadNotifier(context.applicationContext).also { it.createChannel() }
    }
}
