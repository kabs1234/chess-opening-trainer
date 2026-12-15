package chess.openings.ui.study

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chess.openings.data.offline.SavedOpening
import chess.openings.data.offline.SavedOpeningsRepository
import chess.openings.ui.OPENING_ID_ARGUMENT
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MILLIS = 5_000L

class SavedOpeningViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SavedOpeningsRepository,
) : ViewModel() {
    private val openingId = checkNotNull(savedStateHandle.get<String>(OPENING_ID_ARGUMENT)) { "Missing $OPENING_ID_ARGUMENT" }

    val savedOpening: StateFlow<SavedOpening?> = repository.savedOpenings
        .map { it[openingId] }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    fun save() {
        viewModelScope.launch { repository.save(openingId) }
    }

    fun remove() {
        viewModelScope.launch { repository.remove(openingId) }
    }
}
