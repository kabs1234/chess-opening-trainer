package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.Opening
import chess.openings.data.OpeningLine
import chess.openings.data.OpeningRepository
import chess.openings.data.account.AccountRepository
import chess.openings.data.ai.AiError
import chess.openings.data.ai.AiExplanationRepository
import chess.openings.data.ai.ExplanationScope
import chess.openings.data.ai.ExplanationTopic
import chess.openings.data.notes.BoardIdea
import chess.openings.data.notes.BuiltInNotes
import chess.openings.data.notes.NotesError
import chess.openings.data.notes.NotesRepository
import chess.openings.data.notes.PositionNotes
import chess.openings.data.remote.ConnectionMonitor
import chess.openings.model.ChessPosition
import chess.openings.ui.requireOpening
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SETTLE_DELAY_MILLIS = 400L

enum class AiAccess { NOT_OFFERED, SIGN_IN_REQUIRED, OFFLINE, AVAILABLE }

data class AiExplanation(val text: String? = null, val isLoading: Boolean = false, val error: AiError? = null)

data class MoveExplanation(
    val idea: String? = null,
    val notes: PositionNotes? = null,
    val isLoading: Boolean = false,
    val error: NotesError? = null,
    val ai: AiExplanation = AiExplanation(),
)

data class StudyUiState(
    val opening: Opening,
    val lineIndex: Int = 0,
    val moveIndex: Int = 0,
    val explanation: MoveExplanation = MoveExplanation(),
    val boardIdea: BoardIdea? = null,
    val aiAccess: AiAccess = AiAccess.NOT_OFFERED,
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
    private val aiExplanations: AiExplanationRepository,
    private val accounts: AccountRepository,
    connection: ConnectionMonitor,
) : ViewModel() {
    private val opening = repository.requireOpening(savedStateHandle)
    private val _uiState = MutableStateFlow(
        StudyUiState(
            opening = opening,
            explanation = MoveExplanation(idea = builtInNotes.openingIdea(opening.id)),
            boardIdea = builtInNotes.boardIdeaFor(opening.id, playedMoves = emptyList()),
        ),
    )
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    private val isAiOffered = builtInNotes.moveIdea(opening.lines.first().displayMoves) != null

    init {
        viewModelScope.launch {
            combine(accounts.account, connection.observeIsOnline()) { account, isOnline -> accessFor(account != null, isOnline) }
                .collect { access -> _uiState.update { it.copy(aiAccess = access) } }
        }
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

    fun explainWithAi() {
        val state = _uiState.value
        if (state.aiAccess != AiAccess.AVAILABLE || state.explanation.ai.isLoading) return

        val playedMoves = state.playedMoves
        viewModelScope.launch {
            updateAi(playedMoves) { it.copy(isLoading = true, error = null) }
            val error = aiExplanations.generate(topicOf(playedMoves))
            updateAi(playedMoves) { it.copy(isLoading = false, error = error) }
        }
    }

    private fun accessFor(isSignedIn: Boolean, isOnline: Boolean): AiAccess = when {
        !isAiOffered -> AiAccess.NOT_OFFERED
        !isSignedIn -> AiAccess.SIGN_IN_REQUIRED
        !isOnline -> AiAccess.OFFLINE
        else -> AiAccess.AVAILABLE
    }

    private fun show(change: (StudyUiState) -> StudyUiState) = _uiState.update { state ->
        val changed = change(state)
        if (changed.playedMoves == state.playedMoves) {
            changed.copy(explanation = state.explanation)
        } else {
            changed.copy(
                explanation = MoveExplanation(idea = ideaOf(changed.playedMoves)),
                boardIdea = builtInNotes.boardIdeaFor(opening.id, changed.playedMoves),
            )
        }
    }

    private fun ideaOf(playedMoves: List<String>): String? =
        if (playedMoves.isEmpty()) builtInNotes.openingIdea(opening.id) else builtInNotes.moveIdea(playedMoves)

    private fun topicOf(playedMoves: List<String>): ExplanationTopic =
        if (playedMoves.isEmpty()) {
            ExplanationTopic(opening.id, ExplanationScope.OPENING, opening.lines.first().displayMoves)
        } else {
            ExplanationTopic(opening.id, ExplanationScope.MOVE, playedMoves)
        }

    private suspend fun explain(playedMoves: List<String>) {
        coroutineScope {
            launch { showSavedAiExplanation(playedMoves) }
            if (playedMoves.isEmpty()) return@coroutineScope

            launch {
                notes.observe(playedMoves).collect { saved -> updateExplanation(playedMoves) { it.copy(notes = saved) } }
            }
            delay(SETTLE_DELAY_MILLIS)
            download(playedMoves, notes::refreshIfStale)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun showSavedAiExplanation(playedMoves: List<String>) {
        accounts.account
            .flatMapLatest { account -> if (account == null) flowOf(null) else aiExplanations.observe(topicOf(playedMoves)) }
            .collect { text -> updateAi(playedMoves) { it.copy(text = text) } }
    }

    private suspend fun download(playedMoves: List<String>, request: suspend (List<String>) -> NotesError?) {
        updateExplanation(playedMoves) { it.copy(isLoading = true, error = null) }
        val error = request(playedMoves)
        updateExplanation(playedMoves) { it.copy(isLoading = false, error = error) }
    }

    private fun updateAi(playedMoves: List<String>, change: (AiExplanation) -> AiExplanation) =
        updateExplanation(playedMoves) { it.copy(ai = change(it.ai)) }

    private fun updateExplanation(playedMoves: List<String>, change: (MoveExplanation) -> MoveExplanation) =
        _uiState.update { if (it.playedMoves == playedMoves) it.copy(explanation = change(it.explanation)) else it }
}
