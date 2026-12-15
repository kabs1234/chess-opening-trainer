package chess.openings.ui.account

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.account.AccountError
import chess.openings.data.account.AccountRepository
import chess.openings.data.account.AccountResult
import chess.openings.data.account.Credentials
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SignInErrors(val email: FieldError? = null, val password: FieldError? = null)

data class SignInUiState(
    val errors: SignInErrors = SignInErrors(),
    val isSubmitting: Boolean = false,
    val failure: AccountError? = null,
    val resetSentTo: String? = null,
    val isSignedIn: Boolean = false,
)

class SignInViewModel(private val accounts: AccountRepository) : ViewModel() {
    val email = TextFieldState()
    val password = TextFieldState()

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun submit() {
        val errors = SignInErrors(
            email = emailError(email.text.toString()),
            password = if (password.text.isEmpty()) FieldError.PASSWORD_MISSING else null,
        )
        submitIfValid(errors) {
            accounts.signIn(Credentials(trimmedEmail(), password.text.toString()))
                .toUiState(SignInUiState(isSignedIn = true))
        }
    }

    fun sendPasswordReset() {
        val address = trimmedEmail()
        submitIfValid(SignInErrors(email = emailError(address))) {
            accounts.sendPasswordReset(address).toUiState(SignInUiState(resetSentTo = address))
        }
    }

    private fun submitIfValid(errors: SignInErrors, send: suspend () -> SignInUiState) {
        if (_uiState.value.isSubmitting) return
        if (errors != SignInErrors()) {
            _uiState.value = SignInUiState(errors)
            return
        }
        _uiState.value = SignInUiState(isSubmitting = true)
        viewModelScope.launch { _uiState.value = send() }
    }

    private fun trimmedEmail(): String = email.text.toString().trim()

    private fun AccountResult<Unit>.toUiState(success: SignInUiState): SignInUiState = when (this) {
        is AccountResult.Success -> success
        is AccountResult.Failure -> SignInUiState(failure = error)
    }
}
