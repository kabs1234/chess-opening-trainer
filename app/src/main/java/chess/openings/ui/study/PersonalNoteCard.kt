package chess.openings.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chess.openings.data.personal.MAX_NOTE_LENGTH
import chess.openings.data.personal.PersonalNote

private val EDITOR_LINES = TextFieldLineLimits.MultiLine(minHeightInLines = 4, maxHeightInLines = 8)

@Composable
fun PersonalNoteCard(
    state: PersonalNoteUiState,
    onEdit: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("My note", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (state.isSignedIn) {
                    TextButton(onClick = onEdit) { Text(if (state.note == null) "Add" else "Edit") }
                } else {
                    TextButton(onClick = onSignIn) { Text("Sign in") }
                }
            }
            NoteText(state)
        }
    }
}

@Composable
private fun NoteText(state: PersonalNoteUiState) {
    val note = state.note
    when {
        !state.isSignedIn -> MutedText("Sign in to write your own notes and keep them in your account.")
        note == null -> MutedText("Write down what you want to remember here.")
        else -> {
            Text(note.text, style = MaterialTheme.typography.bodyMedium)
            if (!note.isSynced) MutedText("Saved on this phone. Waiting to sync.")
        }
    }
}

@Composable
fun PersonalNoteEditor(note: PersonalNote?, onSave: (String) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val draft = rememberTextFieldState(initialText = note?.text.orEmpty())
    val length = draft.text.trim().length
    val isTooLong = length > MAX_NOTE_LENGTH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (note == null) "Add a note" else "Edit note") },
        text = {
            OutlinedTextField(
                state = draft,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Your note") },
                isError = isTooLong,
                supportingText = { Text(if (isTooLong) "Too long: $length/$MAX_NOTE_LENGTH" else "$length/$MAX_NOTE_LENGTH") },
                lineLimits = EDITOR_LINES,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft.text.toString()) }, enabled = length > 0 && !isTooLong) { Text("Save") }
        },
        dismissButton = {
            if (note != null) TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
