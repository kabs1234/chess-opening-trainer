package chess.openings

import android.content.Context
import chess.openings.data.OpeningRepository
import chess.openings.data.account.AccountRepository
import chess.openings.data.local.OpeningDatabase
import chess.openings.data.local.RoomOpeningRepository
import chess.openings.data.notes.BuiltInNotes
import chess.openings.data.notes.CachedNotesRepository
import chess.openings.data.notes.NotesRepository
import chess.openings.data.remote.FirebaseAccountRepository
import chess.openings.data.remote.NotesApi
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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

    fun init(context: Context) {
        val database = OpeningDatabase.create(context.applicationContext)
        repository = RoomOpeningRepository(database.practiceResultDao(), applicationScope)
        notes = CachedNotesRepository(database.positionDao(), NotesApi.create(BuildConfig.SERVER_URL))
        builtInNotes = BuiltInNotes.parse(context.assets.open(BUILT_IN_NOTES_FILE).bufferedReader().use { it.readText() })
        accounts = FirebaseAccountRepository(Firebase.auth, Firebase.firestore)
    }
}
