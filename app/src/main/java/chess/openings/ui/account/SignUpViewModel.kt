package chess.openings.ui.account

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.account.AccountError
import chess.openings.data.account.AccountRepository
import chess.openings.data.account.AccountResult
import chess.openings.data.account.Credentials
import chess.openings.data.account.Registration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SignUpErrors(
    val displayName: FieldError? = null,
    val email: FieldError? = null,
    val password: FieldError? = null,
    val confirmation: FieldError? = null,
)

data class SignUpUiState(
    val errors: SignUpErrors = SignUpErrors(),
    val isSubmitting: Boolean = false,
    val failure: AccountError? = null,
    val isSignedIn: Boolean = false,
)

class SignUpViewModel(private val accounts: AccountRepository) : ViewModel() {
    val displayName = TextFieldState()
    val email = TextFieldState()
    val password = TextFieldState()
    val confirmation = TextFieldState()

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    fun submit() {
        if (_uiState.value.isSubmitting) return

        val errors = validate()
        if (errors == SignUpErrors()) register() else _uiState.value = SignUpUiState(errors)
    }

    private fun validate() = SignUpErrors(
        displayName = displayNameError(displayName.text.toString()),
        email = emailError(email.text.toString()),
        password = newPasswordError(password.text.toString()),
        confirmation = confirmationError(password.text.toString(), confirmation.text.toString()),
    )

    private fun register() {
        val registration = Registration(
            displayName = displayName.text.toString().trim(),
            credentials = Credentials(email.text.toString().trim(), password.text.toString()),
        )
        _uiState.value = SignUpUiState(isSubmitting = true)
        viewModelScope.launch {
            _uiState.value = when (val result = accounts.signUp(registration)) {
                is AccountResult.Success -> SignUpUiState(isSignedIn = true)
                is AccountResult.Failure -> SignUpUiState(failure = result.error)
            }
        }
    }
}
