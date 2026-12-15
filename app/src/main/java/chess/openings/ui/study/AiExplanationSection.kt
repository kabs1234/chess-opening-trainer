package chess.openings.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chess.openings.data.ai.AiError

@Composable
fun AiExplanationSection(
    access: AiAccess,
    explanation: AiExplanation,
    onExplain: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (access == AiAccess.NOT_OFFERED) return

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            explanation.text != null -> AiAnswer(explanation.text)
            explanation.isLoading -> AiProgress()
            access == AiAccess.SIGN_IN_REQUIRED ->
                FilledTonalButton(onClick = onSignIn) { Text("Sign in for AI explanations") }
            else -> AiRequest(access, explanation.error, onExplain)
        }
    }
}

@Composable
private fun AiAnswer(text: String) {
    Text("AI explanation", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Text(text, style = MaterialTheme.typography.bodyMedium)
    MutedText("Written by AI from the notes for this opening. It can make mistakes.")
}

@Composable
private fun AiProgress() {
    MutedText("Writing an explanation…")
    LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
private fun AiRequest(access: AiAccess, error: AiError?, onExplain: () -> Unit) {
    val isOnline = access == AiAccess.AVAILABLE
    error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    FilledTonalButton(onClick = onExplain, enabled = isOnline) { Text("Explain with AI") }
    if (!isOnline) MutedText("AI needs an internet connection.")
}

private fun AiError.message(): String = when (this) {
    AiError.SIGN_IN_REQUIRED -> "Your session has ended. Log out and sign in again."
    AiError.DAILY_LIMIT_REACHED -> "You've used all new AI explanations for today. Try again tomorrow."
    AiError.TOO_MANY_REQUESTS -> "Too many requests. Wait a minute and try again."
    AiError.NO_CONNECTION -> "The server couldn't be reached. Check your connection and try again."
    AiError.UNAVAILABLE -> "The AI isn't answering right now. Try again in a moment."
}
