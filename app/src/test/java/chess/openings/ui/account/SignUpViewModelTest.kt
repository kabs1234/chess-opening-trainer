package chess.openings.ui.account

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import chess.openings.MainDispatcherRule
import chess.openings.data.account.AccountError
import chess.openings.data.account.Credentials
import chess.openings.data.account.FakeAccountRepository
import chess.openings.data.account.Registration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SignUpViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val accounts = FakeAccountRepository()
    private val viewModel = SignUpViewModel(accounts)

    private fun fillValidForm() {
        viewModel.displayName.setTextAndPlaceCursorAtEnd(" Player ")
        viewModel.email.setTextAndPlaceCursorAtEnd(" player@example.com ")
        viewModel.password.setTextAndPlaceCursorAtEnd("long enough")
        viewModel.confirmation.setTextAndPlaceCursorAtEnd("long enough")
    }

    @Test
    fun invalidFormShowsEveryErrorAndStaysLocal() {
        viewModel.submit()

        assertEquals(
            SignUpErrors(
                displayName = FieldError.NAME_MISSING,
                email = FieldError.EMAIL_MISSING,
                password = FieldError.PASSWORD_TOO_SHORT,
            ),
            viewModel.uiState.value.errors,
        )
        assertTrue(accounts.registrations.isEmpty())
    }

    @Test
    fun validFormIsSentWithTrimmedNameAndEmail() {
        fillValidForm()

        viewModel.submit()

        assertEquals(
            listOf(Registration("Player", Credentials("player@example.com", "long enough"))),
            accounts.registrations,
        )
        assertTrue(viewModel.uiState.value.isSignedIn)
    }

    @Test
    fun takenEmailKeepsTheUserOnTheFormWithTheReason() {
        fillValidForm()
        accounts.nextError = AccountError.EMAIL_TAKEN

        viewModel.submit()

        val state = viewModel.uiState.value
        assertEquals(AccountError.EMAIL_TAKEN, state.failure)
        assertFalse(state.isSignedIn)
        assertFalse(state.isSubmitting)
    }
}
