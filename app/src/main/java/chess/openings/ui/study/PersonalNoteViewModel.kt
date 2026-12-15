package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.account.AccountRepository
import chess.openings.data.personal.NotePosition
import chess.openings.data.personal.PersonalNote
import chess.openings.data.personal.PersonalNotesRepository
import chess.openings.ui.OPENING_ID_ARGUMENT
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MILLIS = 5_000L

data class PersonalNoteUiState(val isSignedIn: Boolean = false, val note: PersonalNote? = null)

class PersonalNoteViewModel(
    savedStateHandle: SavedStateHandle,
    private val notes: PersonalNotesRepository,
    accounts: AccountRepository,
) : ViewModel() {
    private val openingId = checkNotNull(savedStateHandle.get<String>(OPENING_ID_ARGUMENT)) { "Missing $OPENING_ID_ARGUMENT" }
    private val position = MutableStateFlow(NotePosition(openingId, moves = emptyList()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PersonalNoteUiState> =
        combine(accounts.account, position.flatMapLatest(notes::observe)) { account, note ->
            PersonalNoteUiState(isSignedIn = account != null, note = note)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PersonalNoteUiState())

    fun onPositionShown(moves: List<String>) {
        position.value = NotePosition(openingId, moves)
    }

    fun save(text: String) {
        val edited = position.value
        viewModelScope.launch { notes.save(edited, text) }
    }

    fun delete() {
        val deleted = position.value
        viewModelScope.launch { notes.delete(deleted) }
    }
}
