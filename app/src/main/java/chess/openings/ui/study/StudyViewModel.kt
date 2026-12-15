package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.Opening
import chess.openings.data.OpeningLine
import chess.openings.data.OpeningRepository
import chess.openings.data.notes.BuiltInNotes
import chess.openings.data.notes.NotesError
import chess.openings.data.notes.NotesRepository
import chess.openings.data.notes.PositionNotes
import chess.openings.model.ChessPosition
import chess.openings.ui.requireOpening
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SETTLE_DELAY_MILLIS = 400L

data class MoveExplanation(
    val idea: String? = null,
    val notes: PositionNotes? = null,
    val isLoading: Boolean = false,
    val error: NotesError? = null,
)

data class StudyUiState(
    val opening: Opening,
    val lineIndex: Int = 0,
    val moveIndex: Int = 0,
    val explanation: MoveExplanation = MoveExplanation(),
) {
    val line: OpeningLine get() = opening.lines[lineIndex]
    val position: ChessPosition by lazy { ChessPosition.after(line.moves.take(moveIndex)) }
    val playedMoves: List<String> get() = line.displayMoves.take(moveIndex)
    val lastMove: String? get() = line.moves.getOrNull(moveIndex - 1)
    val canGoBack: Boolean get() = moveIndex > 0
    val canGoForward: Boolean get() = moveIndex < line.moves.size
}

class StudyViewModel(
    savedStateHandle: SavedStateHandle,
    repository: OpeningRepository,
    private val notes: NotesRepository,
    private val builtInNotes: BuiltInNotes,
) : ViewModel() {
    private val opening = repository.requireOpening(savedStateHandle)
    private val _uiState = MutableStateFlow(
        StudyUiState(opening, explanation = MoveExplanation(idea = builtInNotes.openingIdea(opening.id))),
    )
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.map { it.playedMoves }.distinctUntilChanged().collectLatest(::explain)
        }
    }

    fun goToStart() = goTo(0)

    fun goBack() = goTo(_uiState.value.moveIndex - 1)

    fun goForward() = goTo(_uiState.value.moveIndex + 1)

    fun goToEnd() = goTo(_uiState.value.line.moves.size)

    fun goTo(moveIndex: Int) = show { it.copy(moveIndex = moveIndex.coerceIn(0, it.line.moves.size)) }

    fun selectLine(lineIndex: Int) = show { state ->
        val selected = state.copy(lineIndex = lineIndex.coerceIn(0, opening.lines.lastIndex))
        selected.copy(moveIndex = state.moveIndex.coerceAtMost(selected.line.moves.size))
    }

    fun retryExplanation() {
        val playedMoves = _uiState.value.playedMoves
        viewModelScope.launch { download(playedMoves, notes::refresh) }
    }

    private fun show(change: (StudyUiState) -> StudyUiState) = _uiState.update { state ->
        val changed = change(state)
        if (changed.playedMoves == state.playedMoves) {
            changed.copy(explanation = state.explanation)
        } else {
            changed.copy(explanation = MoveExplanation(idea = ideaOf(changed.playedMoves)))
        }
    }

    private fun ideaOf(playedMoves: List<String>): String? =
        if (playedMoves.isEmpty()) builtInNotes.openingIdea(opening.id) else builtInNotes.moveIdea(playedMoves)

    private suspend fun explain(playedMoves: List<String>) {
        if (playedMoves.isEmpty()) return

        coroutineScope {
            launch {
                notes.observe(playedMoves).collect { saved -> updateExplanation(playedMoves) { it.copy(notes = saved) } }
            }
            delay(SETTLE_DELAY_MILLIS)
            download(playedMoves, notes::refreshIfStale)
        }
    }

    private suspend fun download(playedMoves: List<String>, request: suspend (List<String>) -> NotesError?) {
        updateExplanation(playedMoves) { it.copy(isLoading = true, error = null) }
        val error = request(playedMoves)
        updateExplanation(playedMoves) { it.copy(isLoading = false, error = error) }
    }

    private fun updateExplanation(playedMoves: List<String>, change: (MoveExplanation) -> MoveExplanation) =
        _uiState.update { if (it.playedMoves == playedMoves) it.copy(explanation = change(it.explanation)) else it }
}
