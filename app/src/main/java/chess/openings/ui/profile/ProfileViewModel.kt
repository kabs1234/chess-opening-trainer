package chess.openings.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.OpeningProgress
import chess.openings.data.OpeningRepository
import chess.openings.data.account.Account
import chess.openings.data.account.AccountError
import chess.openings.data.account.AccountRepository
import chess.openings.data.account.AccountResult
import chess.openings.data.account.UserProfile
import chess.openings.ui.account.FieldError
import chess.openings.ui.account.displayNameError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MILLIS = 5_000L

data class PracticeStatistics(
    val practicedOpenings: Int,
    val totalOpenings: Int,
    val runs: Int,
    val flawlessOpenings: Int,
)

sealed interface ProfileSession {
    data object Guest : ProfileSession
    data object Loading : ProfileSession
    data class SignedIn(val profile: UserProfile) : ProfileSession
    data class Failed(val error: AccountError) : ProfileSession
}

data class NameEditor(
    val isSaving: Boolean = false,
    val fieldError: FieldError? = null,
    val failure: AccountError? = null,
)

data class ProfileUiState(
    val session: ProfileSession,
    val statistics: PracticeStatistics,
    val nameEditor: NameEditor? = null,
)

class ProfileViewModel(
    private val accounts: AccountRepository,
    private val openings: OpeningRepository,
) : ViewModel() {
    private val session = MutableStateFlow(initialSession())
    private val nameEditor = MutableStateFlow<NameEditor?>(null)
    private val refreshCount = MutableStateFlow(0)

    val uiState: StateFlow<ProfileUiState> =
        combine(session, openings.progress, nameEditor) { session, progress, editor ->
            ProfileUiState(session, statisticsOf(progress), editor)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProfileUiState(session.value, statisticsOf(openings.progress.value)),
        )

    init {
        viewModelScope.launch {
            combine(accounts.account, refreshCount) { account, _ -> account }.collectLatest(::showAccount)
        }
    }

    fun refresh() {
        refreshCount.update { it + 1 }
    }

    fun signOut() = accounts.signOut()

    fun startRenaming() {
        nameEditor.value = NameEditor()
    }

    fun cancelRenaming() {
        nameEditor.value = null
    }

    fun rename(displayName: String) {
        if (nameEditor.value?.isSaving == true) return

        val fieldError = displayNameError(displayName)
        if (fieldError == null) saveName(displayName.trim()) else nameEditor.value = NameEditor(fieldError = fieldError)
    }

    private fun saveName(displayName: String) {
        nameEditor.value = NameEditor(isSaving = true)
        viewModelScope.launch {
            when (val result = accounts.rename(displayName)) {
                is AccountResult.Success -> {
                    showSavedName(displayName)
                    nameEditor.value = null
                }
                is AccountResult.Failure -> nameEditor.value = NameEditor(failure = result.error)
            }
        }
    }

    private fun showSavedName(displayName: String) {
        session.update { current ->
            if (current is ProfileSession.SignedIn) {
                ProfileSession.SignedIn(current.profile.copy(displayName = displayName))
            } else {
                current
            }
        }
    }

    private suspend fun showAccount(account: Account?) {
        if (account == null) {
            nameEditor.value = null
            session.value = ProfileSession.Guest
            return
        }
        session.value = ProfileSession.Loading
        session.value = when (val result = accounts.loadProfile()) {
            is AccountResult.Success -> ProfileSession.SignedIn(result.value)
            is AccountResult.Failure -> ProfileSession.Failed(result.error)
        }
    }

    private fun initialSession(): ProfileSession =
        if (accounts.account.value == null) ProfileSession.Guest else ProfileSession.Loading

    private fun statisticsOf(progress: Map<String, OpeningProgress>) = PracticeStatistics(
        practicedOpenings = progress.size,
        totalOpenings = openings.getOpenings().size,
        runs = progress.values.sumOf { it.attempts },
        flawlessOpenings = progress.values.count { it.bestMistakes == 0 },
    )
}
