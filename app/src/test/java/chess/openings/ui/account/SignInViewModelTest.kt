package chess.openings.ui.account

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import chess.openings.MainDispatcherRule
import chess.openings.data.account.AccountError
import chess.openings.data.account.FakeAccountRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SignInViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val accounts = FakeAccountRepository()
    private val viewModel = SignInViewModel(accounts)

    @Test
    fun emptyFormAsksForEmailAndPassword() {
        viewModel.submit()

        assertEquals(
            SignInErrors(email = FieldError.EMAIL_MISSING, password = FieldError.PASSWORD_MISSING),
            viewModel.uiState.value.errors,
        )
        assertNull(accounts.account.value)
    }

    @Test
    fun correctCredentialsSignTheUserIn() {
        viewModel.email.setTextAndPlaceCursorAtEnd("player@example.com")
        viewModel.password.setTextAndPlaceCursorAtEnd("short")

        viewModel.submit()

        assertTrue(viewModel.uiState.value.isSignedIn)
    }

    @Test
    fun retryAfterAFailureClearsTheFailure() {
        viewModel.email.setTextAndPlaceCursorAtEnd("player@example.com")
        viewModel.password.setTextAndPlaceCursorAtEnd("secret")
        accounts.nextError = AccountError.WRONG_CREDENTIALS
        viewModel.submit()
        assertEquals(AccountError.WRONG_CREDENTIALS, viewModel.uiState.value.failure)

        accounts.nextError = null
        viewModel.submit()

        assertNull(viewModel.uiState.value.failure)
    }

    @Test
    fun passwordResetNeedsOnlyAnEmail() {
        viewModel.email.setTextAndPlaceCursorAtEnd("player@example.com")

        viewModel.sendPasswordReset()

        assertEquals(listOf("player@example.com"), accounts.resetEmails)
        assertEquals("player@example.com", viewModel.uiState.value.resetSentTo)
    }

    @Test
    fun passwordResetAsksForAMissingEmail() {
        viewModel.sendPasswordReset()

        assertEquals(FieldError.EMAIL_MISSING, viewModel.uiState.value.errors.email)
        assertTrue(accounts.resetEmails.isEmpty())
    }
}
