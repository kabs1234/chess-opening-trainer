package chess.openings.ui.profile

import chess.openings.MainDispatcherRule
import chess.openings.data.Opening
import chess.openings.data.OpeningCatalog
import chess.openings.data.OpeningProgress
import chess.openings.data.OpeningRepository
import chess.openings.data.PracticeResult
import chess.openings.data.account.Account
import chess.openings.data.account.AccountError
import chess.openings.data.account.FakeAccountRepository
import chess.openings.ui.account.FieldError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private class StubOpeningRepository : OpeningRepository {
        override val progress = MutableStateFlow(
            mapOf(
                "italian" to OpeningProgress(attempts = 3, bestMistakes = 0, lastMistakes = 1, practicedLines = setOf("Main line")),
                "london" to OpeningProgress.firstResult("Main line", mistakes = 2),
            ),
        )

        override fun getOpenings(): List<Opening> = OpeningCatalog.OPENINGS

        override fun getOpening(id: String): Opening? = getOpenings().find { it.id == id }

        override suspend fun recordResult(result: PracticeResult) = Unit
    }

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val accounts = FakeAccountRepository()
    private val viewModel by lazy { ProfileViewModel(accounts, StubOpeningRepository()) }

    private fun TestScope.observeState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun guestSeesLocalStatistics() = runTest {
        observeState()

        val state = viewModel.uiState.value

        assertEquals(ProfileSession.Guest, state.session)
        assertEquals(PracticeStatistics(practicedOpenings = 2, totalOpenings = 9, runs = 4, flawlessOpenings = 1), state.statistics)
    }

    @Test
    fun signingInLoadsTheProfile() = runTest {
        observeState()

        accounts.account.value = Account("uid", "player@example.com")

        assertEquals(ProfileSession.SignedIn(accounts.profile), viewModel.uiState.value.session)
    }

    @Test
    fun failedProfileCanBeRetried() = runTest {
        accounts.account.value = Account("uid", "player@example.com")
        accounts.nextError = AccountError.NO_CONNECTION
        observeState()
        assertEquals(ProfileSession.Failed(AccountError.NO_CONNECTION), viewModel.uiState.value.session)

        accounts.nextError = null
        viewModel.refresh()

        assertEquals(ProfileSession.SignedIn(accounts.profile), viewModel.uiState.value.session)
    }

    @Test
    fun signingOutReturnsToGuest() = runTest {
        accounts.account.value = Account("uid", "player@example.com")
        observeState()

        viewModel.signOut()

        assertEquals(ProfileSession.Guest, viewModel.uiState.value.session)
    }

    @Test
    fun renamingClosesTheEditorAndShowsTheNewName() = runTest {
        accounts.account.value = Account("uid", "player@example.com")
        observeState()
        viewModel.startRenaming()

        viewModel.rename(" New name ")

        val state = viewModel.uiState.value
        assertNull(state.nameEditor)
        assertEquals(ProfileSession.SignedIn(accounts.profile.copy(displayName = "New name")), state.session)
    }

    @Test
    fun blankNameKeepsTheEditorOpenWithAnError() = runTest {
        accounts.account.value = Account("uid", "player@example.com")
        observeState()
        viewModel.startRenaming()

        viewModel.rename(" ")

        assertEquals(NameEditor(fieldError = FieldError.NAME_MISSING), viewModel.uiState.value.nameEditor)
        assertEquals("Player", accounts.profile.displayName)
    }
}
