package chess.openings.data.ai

import chess.openings.data.account.AccountError
import chess.openings.data.account.FakeAccountRepository
import chess.openings.data.local.AiExplanationDao
import chess.openings.data.local.AiExplanationEntity
import chess.openings.data.remote.ExplanationDto
import chess.openings.data.remote.ExplanationsApi
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SavedAiExplanationRepositoryTest {
    private class FakeAiExplanationDao : AiExplanationDao {
        private val rows = MutableStateFlow<Map<String, String>>(emptyMap())

        override fun observeText(topic: String): Flow<String?> = rows.map { it[topic] }

        override suspend fun upsert(explanation: AiExplanationEntity) =
            rows.update { it + (explanation.topic to explanation.text) }
    }

    private class FakeExplanationsApi : ExplanationsApi {
        var answer: () -> ExplanationDto = { ExplanationDto("The bishop aims at f7.") }
        var requests = emptyList<List<String>>()
            private set

        override suspend fun getExplanation(
            authorization: String,
            opening: String,
            scope: String,
            moves: String,
        ): ExplanationDto {
            requests = requests + listOf(listOf(authorization, opening, scope, moves))
            return answer()
        }
    }

    private val api = FakeExplanationsApi()
    private val accounts = FakeAccountRepository()
    private val repository = SavedAiExplanationRepository(FakeAiExplanationDao(), api, accounts)
    private val topic = ExplanationTopic("italian", ExplanationScope.MOVE, listOf("e4", "e5"))

    @Test
    fun generatedAnswerIsSavedForItsTopicOnly() = runBlocking {
        assertNull(repository.generate(topic))

        assertEquals(listOf(listOf("Bearer token", "italian", "move", "e4,e5")), api.requests)
        assertEquals("The bishop aims at f7.", repository.observe(topic).first())
        assertNull(repository.observe(topic.copy(scope = ExplanationScope.OPENING)).first())
    }

    @Test
    fun missingTokenStopsTheRequest() = runBlocking {
        accounts.nextError = AccountError.UNKNOWN

        assertEquals(AiError.SIGN_IN_REQUIRED, repository.generate(topic))
        assertTrue(api.requests.isEmpty())
    }

    @Test
    fun serverErrorsAreToldApart() = runBlocking {
        assertEquals(AiError.SIGN_IN_REQUIRED, errorFor(401, "SIGN_IN_REQUIRED"))
        assertEquals(AiError.DAILY_LIMIT_REACHED, errorFor(429, "DAILY_LIMIT_REACHED"))
        assertEquals(AiError.TOO_MANY_REQUESTS, errorFor(429, "TOO_MANY_REQUESTS"))
        assertEquals(AiError.UNAVAILABLE, errorFor(503, "AI_UNAVAILABLE"))

        api.answer = { throw IOException("offline") }
        assertEquals(AiError.NO_CONNECTION, repository.generate(topic))
    }

    private suspend fun errorFor(status: Int, code: String): AiError? {
        api.answer = { throw HttpException(Response.error<Unit>(status, """{"code":"$code"}""".toResponseBody())) }
        return repository.generate(topic)
    }
}
