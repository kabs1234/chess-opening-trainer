package chess.openings.data.account

import kotlinx.coroutines.flow.MutableStateFlow

class FakeAccountRepository : AccountRepository {
    override val account = MutableStateFlow<Account?>(null)

    var nextError: AccountError? = null
    var profile = UserProfile(displayName = "Player", email = "player@example.com", memberSinceMillis = 0)
    var registrations = emptyList<Registration>()
        private set
    var resetEmails = emptyList<String>()
        private set

    override suspend fun signUp(registration: Registration): AccountResult<Unit> = resultOf {
        registrations = registrations + registration
        account.value = Account("uid", registration.credentials.email)
    }

    override suspend fun signIn(credentials: Credentials): AccountResult<Unit> = resultOf {
        account.value = Account("uid", credentials.email)
    }

    override suspend fun sendPasswordReset(email: String): AccountResult<Unit> = resultOf {
        resetEmails = resetEmails + email
    }

    override fun signOut() {
        account.value = null
    }

    override suspend fun loadIdToken(): AccountResult<String> = resultOf { "token" }

    override suspend fun loadProfile(): AccountResult<UserProfile> = resultOf { profile }

    override suspend fun rename(displayName: String): AccountResult<Unit> = resultOf {
        profile = profile.copy(displayName = displayName)
    }

    private fun <T> resultOf(onSuccess: () -> T): AccountResult<T> =
        nextError?.let { AccountResult.Failure(it) } ?: AccountResult.Success(onSuccess())
}
