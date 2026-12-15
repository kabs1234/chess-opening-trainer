package chess.openings.ui.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.KeyboardCapitalization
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
fun SignUpScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: SignUpViewModel = viewModel { SignUpViewModel(AppContainer.accounts) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSignedIn) {
        if (state.isSignedIn) onSignedIn()
    }

    Scaffold(topBar = { AppTopBar("Create account", onBack) }) { padding ->
        CenteredColumn(Modifier.padding(padding)) {
            state.failure?.let { ErrorCard(it.message) }
            SignUpFields(viewModel, state.errors)
            SubmitButton("Create account", isSubmitting = state.isSubmitting, onClick = viewModel::submit)
            TextButton(onClick = onSignInClick, modifier = Modifier.fillMaxWidth()) {
                Text("Already have an account? Sign in")
            }
        }
    }
}

@Composable
private fun SignUpFields(viewModel: SignUpViewModel, errors: SignUpErrors) {
    FormTextField(
        state = viewModel.displayName,
        label = "Name",
        error = errors.displayName?.message,
        contentType = ContentType.PersonFullName,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    FormTextField(
        state = viewModel.email,
        label = "Email",
        error = errors.email?.message,
        contentType = ContentType.EmailAddress,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
    )
    FormPasswordField(
        state = viewModel.password,
        label = "Password",
        error = errors.password?.message,
        contentType = ContentType.NewPassword,
    )
    FormPasswordField(
        state = viewModel.confirmation,
        label = "Repeat password",
        error = errors.confirmation?.message,
        contentType = ContentType.NewPassword,
    )
}
