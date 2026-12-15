package chess.openings.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chess.openings.data.notes.EngineScore
import chess.openings.data.notes.NotesError
import chess.openings.data.notes.PositionNotes
import chess.openings.ui.components.InfoPill
import chess.openings.ui.components.PillColors
import java.util.Locale
import kotlin.math.abs

private const val CENTIPAWNS_PER_PAWN = 100.0
private const val COLLAPSED_LINES = 3

@Composable
fun ExplanationCard(
    title: String,
    explanation: MoveExplanation,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    legend: @Composable () -> Unit = {},
    aiSection: @Composable () -> Unit = {},
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardHeader(title, explanation.notes?.score)
            explanation.idea?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            legend()
            aiSection()
            explanation.notes?.let { WikibooksNote(it) }
            if (explanation.isLoading && explanation.notes == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            explanation.error?.let { DownloadError(it, onRetry) }
            if (explanation.isEmpty) MutedText("There's no explanation for this move yet.")
        }
    }
}

@Composable
private fun CardHeader(title: String, score: EngineScore?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        score?.let {
            InfoPill(
                text = "Stockfish ${it.label()}",
                colors = PillColors(
                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@Composable
private fun WikibooksNote(notes: PositionNotes) {
    val uriHandler = LocalUriHandler.current
    val text = notes.text ?: return
    var isExpanded by rememberSaveable(text) { mutableStateOf(value = false) }
    var isShortened by remember(text) { mutableStateOf(value = false) }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (isExpanded) Int.MAX_VALUE else COLLAPSED_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!isExpanded) isShortened = it.hasVisualOverflow },
    )
    if (isShortened || isExpanded) {
        TextButton(onClick = { isExpanded = !isExpanded }) { Text(if (isExpanded) "Show less" else "Show more") }
    }
    notes.sourceUrl?.let { url ->
        TextButton(onClick = { uriHandler.openUri(url) }) { Text("From Wikibooks, CC BY-SA. Read more") }
    }
}

@Composable
private fun DownloadError(error: NotesError, onRetry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MutedText(error.message(), Modifier.weight(1f))
        TextButton(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
internal fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private val MoveExplanation.isEmpty: Boolean
    get() = idea == null && notes?.text == null && !isLoading && error == null

private fun NotesError.message(): String = when (this) {
    NotesError.NO_CONNECTION -> "You're offline, so more notes can't be loaded."
    NotesError.TOO_MANY_REQUESTS -> "Too many requests. Wait a minute and try again."
    NotesError.SERVER_UNAVAILABLE -> "More notes aren't available right now."
}

private fun EngineScore.label(): String = when {
    mateInMoves != null -> "mate in ${abs(mateInMoves)}"
    centipawns != null -> String.format(Locale.US, "%+.2f", centipawns / CENTIPAWNS_PER_PAWN)
    else -> "–"
}
