package chess.openings.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import chess.openings.AppContainer
import chess.openings.R
import chess.openings.data.OpeningLine
import chess.openings.model.PieceColor
import chess.openings.ui.components.AppTopBar
import chess.openings.ui.components.BoardWithPanel
import chess.openings.ui.components.ChessBoard
import chess.openings.ui.components.MoveList
import chess.openings.ui.components.SideBadge
import chess.openings.ui.components.lastMoveHighlights

@Composable
fun StudyScreen(
    onBack: () -> Unit,
    onPractice: (String) -> Unit,
    onSignIn: () -> Unit,
    viewModel: StudyViewModel = viewModel {
        StudyViewModel(
            savedStateHandle = createSavedStateHandle(),
            repository = AppContainer.repository,
            notes = AppContainer.notes,
            builtInNotes = AppContainer.builtInNotes,
            aiExplanations = AppContainer.aiExplanations,
            accounts = AppContainer.accounts,
            connection = AppContainer.connection,
        )
    },
    savedOpeningViewModel: SavedOpeningViewModel = viewModel {
        SavedOpeningViewModel(createSavedStateHandle(), AppContainer.savedOpenings)
    },
    personalNoteViewModel: PersonalNoteViewModel = viewModel {
        PersonalNoteViewModel(createSavedStateHandle(), AppContainer.personalNotes, AppContainer.accounts)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedOpening by savedOpeningViewModel.savedOpening.collectAsStateWithLifecycle()
    val personalNote by personalNoteViewModel.uiState.collectAsStateWithLifecycle()
    var isEditingNote by rememberSaveable { mutableStateOf(value = false) }
    var areIdeasVisible by rememberSaveable { mutableStateOf(value = true) }
    val visibleIdea = state.boardIdea.takeIf { areIdeasVisible }
    var isMoveListVisible by rememberSaveable { mutableStateOf(value = true) }

    LaunchedEffect(state.playedMoves) { personalNoteViewModel.onPositionShown(state.playedMoves) }

    if (isEditingNote && personalNote.isSignedIn) {
        PersonalNoteEditor(
            note = personalNote.note,
            onSave = { isEditingNote = false; personalNoteViewModel.save(it) },
            onDelete = { isEditingNote = false; personalNoteViewModel.delete() },
            onDismiss = { isEditingNote = false },
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(state.opening.name, onBack) {
                if (state.boardIdea != null) IdeasToggle(areIdeasVisible, onToggle = { areIdeasVisible = !areIdeasVisible })
                SaveOpeningButton(
                    savedOpening = savedOpening,
                    onSave = savedOpeningViewModel::save,
                    onRemove = savedOpeningViewModel::remove,
                )
            }
        },
    ) { padding ->
        BoardWithPanel(
            modifier = Modifier.padding(padding),
            board = { boardModifier ->
                ChessBoard(
                    board = state.position.pieces,
                    modifier = boardModifier,
                    isFlipped = state.opening.side == PieceColor.BLACK,
                    highlights = keySquareHighlights(visibleIdea) + lastMoveHighlights(state.lastMove),
                    arrows = visibleIdea.toArrows(),
                )
            },
            footer = {
                Button(
                    onClick = { onPractice(state.opening.id) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Text("Practice this opening",modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
                }
            },
        ) {
            NavigationButtons(state = state, viewModel = viewModel)
            if (state.opening.lines.size > 1) {
                LinePicker(lines = state.opening.lines, selectedIndex = state.lineIndex, onSelect = viewModel::selectLine)
            }
            ExplanationCard(
                title = state.explanationTitle(),
                explanation = state.explanation,
                onRetry = viewModel::retryExplanation,
                legend = { ArrowLegend(visibleIdea) },
                aiSection = {
                    AiExplanationSection(
                        access = state.aiAccess,
                        explanation = state.explanation.ai,
                        onExplain = viewModel::explainWithAi,
                        onSignIn = onSignIn,
                    )
                },
            )
            PersonalNoteCard(
                state = personalNote,
                onEdit = { isEditingNote = true },
                onSignIn = onSignIn,
            )
            MovesHeader(isExpanded = isMoveListVisible, onToggle = { isMoveListVisible = !isMoveListVisible })
            if (isMoveListVisible) {
                MoveList(
                    moves = state.line.displayMoves,
                    highlightedIndex = state.moveIndex - 1,
                    onMoveClick = { index -> viewModel.goTo(index + 1) },
                )
            }
            OpeningSummary(description = state.opening.description, side = state.opening.side)
        }
    }
}

private fun StudyUiState.explanationTitle(): String {
    val move = playedMoves.lastOrNull() ?: return "The idea of the opening"
    val moveNumber = (moveIndex + 1) / 2
    return if (moveIndex % 2 == 1) "$moveNumber. $move" else "$moveNumber...$move"
}

@Composable
private fun OpeningSummary(description: String, side: PieceColor) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SideBadge(side)
            Text(description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun NavigationButtons(state: StudyUiState, viewModel: StudyViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(painterResource(R.drawable.ic_first_move), "First move", state.canGoBack, viewModel::goToStart)
        StepButton(rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowLeft), "Previous move", state.canGoBack, viewModel::goBack)
        Text(
            "Move ${state.moveIndex} / ${state.line.moves.size}",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        StepButton(rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowRight), "Next move", state.canGoForward, viewModel::goForward)
        StepButton(painterResource(R.drawable.ic_last_move), "Last move", state.canGoForward, viewModel::goToEnd)
    }
}

@Composable
private fun StepButton(icon: Painter, description: String, isEnabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, enabled = isEnabled) {
        Icon(icon, contentDescription = description)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinePicker(lines: List<OpeningLine>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEachIndexed { index, line ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(line.name) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun MovesHeader(isExpanded: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Moves", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        TextButton(onClick = onToggle) {
            Text(if (isExpanded) "Hide" else "Show")
            Icon(
                if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        }
    }
}
