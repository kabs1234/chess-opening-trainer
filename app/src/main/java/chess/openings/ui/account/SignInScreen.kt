package chess.openings.ui.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import chess.openings.AppContainer
import chess.openings.ui.components.AppTopBar
import chess.openings.ui.components.CenteredColumn
import chess.openings.ui.components.ErrorCard
import chess.openings.ui.components.FormPasswordField
import chess.openings.ui.components.FormTextField
import chess.openings.ui.components.SubmitButton

@Composable
fun SignInScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: SignInViewModel = viewModel { SignInViewModel(AppContainer.accounts) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSignedIn) {
        if (state.isSignedIn) onSignedIn()
    }

    Scaffold(topBar = { AppTopBar("Sign in", onBack) }) { padding ->
        CenteredColumn(Modifier.padding(padding)) {
            state.failure?.let { ErrorCard(it.message) }
            FormTextField(
                state = viewModel.email,
                label = "Email",
                error = state.errors.email?.message,
                contentType = ContentType.EmailAddress,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            FormPasswordField(
                state = viewModel.password,
                label = "Password",
                error = state.errors.password?.message,
                contentType = ContentType.Password,
            )
            SubmitButton("Sign in", isSubmitting = state.isSubmitting, onClick = viewModel::submit)
            TextButton(
                onClick = viewModel::sendPasswordReset,
                enabled = !state.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Forgot password? Email me a reset link")
            }
            state.resetSentTo?.let {
                Text(
                    "If $it has an account, a reset link is on its way. Check your spam folder too.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            TextButton(onClick = onSignUpClick, modifier = Modifier.fillMaxWidth()) {
                Text("New here? Create an account")
            }
        }
    }
}
