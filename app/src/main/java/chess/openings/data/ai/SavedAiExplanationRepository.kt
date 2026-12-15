package chess.openings.data.ai

import chess.openings.data.account.AccountError
import chess.openings.data.account.AccountRepository
import chess.openings.data.account.AccountResult
import chess.openings.data.local.AiExplanationDao
import chess.openings.data.local.AiExplanationEntity
import chess.openings.data.remote.ExplanationsApi
import chess.openings.data.remote.readErrorCode
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val DAILY_LIMIT_CODE = "DAILY_LIMIT_REACHED"

class SavedAiExplanationRepository(
    private val dao: AiExplanationDao,
    private val api: ExplanationsApi,
    private val accounts: AccountRepository,
) : AiExplanationRepository {
    override fun observe(topic: ExplanationTopic): Flow<String?> = dao.observeText(topic.toKey())

    override suspend fun generate(topic: ExplanationTopic): AiError? =
        when (val token = accounts.loadIdToken()) {
            is AccountResult.Success -> download(topic, token.value)
            is AccountResult.Failure -> token.error.toAiError()
        }

    private suspend fun download(topic: ExplanationTopic, token: String): AiError? =
        try {
            val answer = api.getExplanation(
                authorization = "Bearer $token",
                opening = topic.openingId,
                scope = topic.scope.toParameter(),
                moves = topic.moves.joinToString(","),
            )
            dao.upsert(AiExplanationEntity(topic.toKey(), answer.text))
            null
        } catch (_: IOException) {
            AiError.NO_CONNECTION
        } catch (exception: HttpException) {
            exception.toAiError()
        } catch (_: SerializationException) {
            AiError.UNAVAILABLE
        }
}

private fun ExplanationTopic.toKey(): String = "$openingId:${scope.toParameter()}:${moves.joinToString(" ")}"

private fun ExplanationScope.toParameter(): String = name.lowercase(Locale.ROOT)

private fun AccountError.toAiError(): AiError =
    if (this == AccountError.NO_CONNECTION) AiError.NO_CONNECTION else AiError.SIGN_IN_REQUIRED

private fun HttpException.toAiError(): AiError = when (code()) {
    HTTP_UNAUTHORIZED -> AiError.SIGN_IN_REQUIRED
    HTTP_TOO_MANY_REQUESTS ->
        if (readErrorCode() == DAILY_LIMIT_CODE) AiError.DAILY_LIMIT_REACHED else AiError.TOO_MANY_REQUESTS
    else -> AiError.UNAVAILABLE
}
