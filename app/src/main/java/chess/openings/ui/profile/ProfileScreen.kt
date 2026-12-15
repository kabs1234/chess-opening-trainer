package chess.openings.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import chess.openings.AppContainer
import chess.openings.data.account.AccountError
import chess.openings.data.account.UserProfile
import chess.openings.ui.account.message
import chess.openings.ui.components.AppTopBar
import chess.openings.ui.components.CenteredColumn
import chess.openings.ui.components.ErrorCard
import chess.openings.ui.components.FormTextField
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfileScreen(
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: ProfileViewModel = viewModel { ProfileViewModel(AppContainer.accounts, AppContainer.repository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(topBar = { AppTopBar("Profile") }) { padding ->
        CenteredColumn(Modifier.padding(padding)) {
            when (val session = state.session) {
                ProfileSession.Guest -> GuestCard(onSignInClick, onSignUpClick)
                ProfileSession.Loading -> LoadingCard()
                is ProfileSession.SignedIn -> AccountCard(session.profile, viewModel)
                is ProfileSession.Failed -> FailedProfile(session.error, viewModel::refresh)
            }
            StatisticsCard(state.statistics)
            if (state.session != ProfileSession.Guest) {
                OutlinedButton(onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
            }
        }
    }

    val session = state.session
    val editor = state.nameEditor
    if (session is ProfileSession.SignedIn && editor != null) {
        RenameDialog(session.profile.displayName, editor, viewModel)
    }
}

@Composable
private fun ProfileCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun GuestCard(onSignInClick: () -> Unit, onSignUpClick: () -> Unit) {
    ProfileCard {
        Text("You're a guest", style = MaterialTheme.typography.titleLarge)
        Text(
            "Study and practice work without an account, and your progress stays on this device. " +
                "Create an account to get AI explanations and keep your own notes.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onSignUpClick, modifier = Modifier.fillMaxWidth()) { Text("Create account") }
        OutlinedButton(onClick = onSignInClick, modifier = Modifier.fillMaxWidth()) { Text("Sign in") }
    }
}

@Composable
private fun LoadingCard() {
    ProfileCard {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

@Composable
private fun AccountCard(profile: UserProfile, viewModel: ProfileViewModel) {
    ProfileCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                profile.displayName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::startRenaming) { Icon(Icons.Filled.Edit, contentDescription = "Change name") }
            IconButton(onClick = viewModel::refresh) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh profile") }
        }
        Text(profile.email, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Member since ${DateFormat.getDateInstance(DateFormat.LONG).format(Date(profile.memberSinceMillis))}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FailedProfile(error: AccountError, onRetry: () -> Unit) {
    ErrorCard("Your profile couldn't be loaded. ${error.message}")
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
}

@Composable
private fun StatisticsCard(statistics: PracticeStatistics) {
    ProfileCard {
        Text("Practice on this device", style = MaterialTheme.typography.titleMedium)
        StatisticRow("Openings practiced", "${statistics.practicedOpenings} of ${statistics.totalOpenings}")
        StatisticRow("Finished runs", statistics.runs.toString())
        StatisticRow("Openings with a flawless run", statistics.flawlessOpenings.toString())
    }
}

@Composable
private fun StatisticRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun RenameDialog(currentName: String, editor: NameEditor, viewModel: ProfileViewModel) {
    val name = rememberTextFieldState(currentName)

    AlertDialog(
        onDismissRequest = viewModel::cancelRenaming,
        title = { Text("Change name") },
        text = {
            FormTextField(state = name, label = "Name", error = editor.fieldError?.message ?: editor.failure?.message)
        },
        confirmButton = {
            TextButton(onClick = { viewModel.rename(name.text.toString()) }, enabled = !editor.isSaving) {
                Text(if (editor.isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = { TextButton(onClick = viewModel::cancelRenaming) { Text("Cancel") } },
    )
}
