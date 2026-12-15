package chess.openings.data.account

import kotlinx.coroutines.flow.StateFlow

data class Account(val id: String, val email: String)

data class UserProfile(val displayName: String, val email: String, val memberSinceMillis: Long)

data class Credentials(val email: String, val password: String)

data class Registration(val displayName: String, val credentials: Credentials)

enum class AccountError {
    EMAIL_TAKEN,
    EMAIL_REJECTED,
    PASSWORD_TOO_WEAK,
    WRONG_CREDENTIALS,
    TOO_MANY_ATTEMPTS,
    NO_CONNECTION,
    UNKNOWN,
}

sealed interface AccountResult<out T> {
    data class Success<T>(val value: T) : AccountResult<T>
    data class Failure(val error: AccountError) : AccountResult<Nothing>
}

interface AccountRepository {
    val account: StateFlow<Account?>

    suspend fun signUp(registration: Registration): AccountResult<Unit>

    suspend fun signIn(credentials: Credentials): AccountResult<Unit>

    suspend fun sendPasswordReset(email: String): AccountResult<Unit>

    fun signOut()

    suspend fun loadIdToken(): AccountResult<String>

    suspend fun loadProfile(): AccountResult<UserProfile>

    suspend fun rename(displayName: String): AccountResult<Unit>
}
