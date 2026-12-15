package chess.openings.data.remote

import chess.openings.data.account.Account
import chess.openings.data.account.AccountError
import chess.openings.data.account.AccountRepository
import chess.openings.data.account.AccountResult
import chess.openings.data.account.Credentials
import chess.openings.data.account.Registration
import chess.openings.data.account.UserProfile
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val REQUEST_TIMEOUT_MILLIS = 15_000L
private const val USERS_COLLECTION = "users"
private const val DISPLAY_NAME_FIELD = "displayName"
private const val CREATED_AT_FIELD = "createdAt"

class FirebaseAccountRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AccountRepository {
    private val _account = MutableStateFlow(auth.currentUser?.toAccount())
    override val account: StateFlow<Account?> = _account.asStateFlow()

    init {
        auth.addAuthStateListener { if (it.currentUser == null) _account.value = null }
    }

    override suspend fun signUp(registration: Registration): AccountResult<Unit> {
        val (email, password) = registration.credentials
        val creation = request { auth.createUserWithEmailAndPassword(email, password).await() }
        if (creation is AccountResult.Success) {
            request { requireUser().updateProfile(userProfileChangeRequest { displayName = registration.displayName }).await() }
            publishCurrentUser()
        }
        return creation.withoutValue()
    }

    override suspend fun signIn(credentials: Credentials): AccountResult<Unit> {
        val signIn = request { auth.signInWithEmailAndPassword(credentials.email, credentials.password).await() }
        if (signIn is AccountResult.Success) publishCurrentUser()
        return signIn.withoutValue()
    }

    override suspend fun sendPasswordReset(email: String): AccountResult<Unit> =
        request { auth.sendPasswordResetEmail(email).await() }.withoutValue()

    override fun signOut() = auth.signOut()

    override suspend fun loadIdToken(): AccountResult<String> {
        val user = auth.currentUser ?: return AccountResult.Failure(AccountError.UNKNOWN)
        return request { checkNotNull(user.getIdToken(false).await().token) { "Firebase returned no token" } }
    }

    override suspend fun loadProfile(): AccountResult<UserProfile> = request {
        val user = requireUser()
        val document = profileDocument(user)
        val existing = document.get().await()
        val snapshot = if (existing.exists()) existing else createProfile(document, user)
        snapshot.toUserProfile(user)
    }

    override suspend fun rename(displayName: String): AccountResult<Unit> = request {
        val document = profileDocument(requireUser())
        firestore.runTransaction { it.update(document, DISPLAY_NAME_FIELD, displayName) }.await()
    }.withoutValue()

    private suspend fun createProfile(document: DocumentReference, user: FirebaseUser): DocumentSnapshot {
        val fields = mapOf(
            DISPLAY_NAME_FIELD to user.fallbackName(),
            CREATED_AT_FIELD to FieldValue.serverTimestamp(),
        )
        document.set(fields).await()
        return document.get().await()
    }

    private fun profileDocument(user: FirebaseUser): DocumentReference =
        firestore.collection(USERS_COLLECTION).document(user.uid)

    private fun requireUser(): FirebaseUser = checkNotNull(auth.currentUser) { "No signed-in user" }

    private fun publishCurrentUser() {
        _account.value = auth.currentUser?.toAccount()
    }

    private suspend fun <T> request(block: suspend () -> T): AccountResult<T> =
        try {
            withTimeoutOrNull(REQUEST_TIMEOUT_MILLIS) { AccountResult.Success(block()) }
                ?: AccountResult.Failure(AccountError.NO_CONNECTION)
        } catch (exception: FirebaseException) {
            AccountResult.Failure(exception.toAccountError())
        }
}

private fun FirebaseUser.toAccount() = Account(id = uid, email = email.orEmpty())

private fun FirebaseUser.fallbackName(): String =
    displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().substringBefore('@')

private fun DocumentSnapshot.toUserProfile(user: FirebaseUser) = UserProfile(
    displayName = getString(DISPLAY_NAME_FIELD) ?: user.fallbackName(),
    email = user.email.orEmpty(),
    memberSinceMillis = getTimestamp(CREATED_AT_FIELD)?.toDate()?.time ?: user.metadata?.creationTimestamp ?: 0L,
)

private fun AccountResult<*>.withoutValue(): AccountResult<Unit> = when (this) {
    is AccountResult.Success -> AccountResult.Success(Unit)
    is AccountResult.Failure -> this
}

private fun FirebaseException.toAccountError(): AccountError = when (this) {
    is FirebaseAuthWeakPasswordException -> AccountError.PASSWORD_TOO_WEAK
    is FirebaseAuthUserCollisionException -> AccountError.EMAIL_TAKEN
    is FirebaseAuthInvalidCredentialsException ->
        if (errorCode == "ERROR_INVALID_EMAIL") AccountError.EMAIL_REJECTED else AccountError.WRONG_CREDENTIALS
    is FirebaseAuthInvalidUserException -> AccountError.WRONG_CREDENTIALS
    is FirebaseTooManyRequestsException -> AccountError.TOO_MANY_ATTEMPTS
    is FirebaseNetworkException -> AccountError.NO_CONNECTION
    is FirebaseFirestoreException ->
        if (code == FirebaseFirestoreException.Code.UNAVAILABLE) AccountError.NO_CONNECTION else AccountError.UNKNOWN
    else -> AccountError.UNKNOWN
}
