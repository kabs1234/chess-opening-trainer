package chess.openings

import android.content.Context
import chess.openings.data.OpeningRepository
import chess.openings.data.account.AccountRepository
import chess.openings.data.local.OpeningDatabase
import chess.openings.data.local.RoomOpeningRepository
import chess.openings.data.remote.FirebaseAccountRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object AppContainer {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: OpeningRepository
        private set

    lateinit var accounts: AccountRepository
        private set

    fun init(context: Context) {
        val database = OpeningDatabase.create(context.applicationContext)
        repository = RoomOpeningRepository(database.practiceResultDao(), applicationScope)
        accounts = FirebaseAccountRepository(Firebase.auth, Firebase.firestore)
    }
}
