package chess.openings.data.ai

import kotlinx.coroutines.flow.Flow

enum class ExplanationScope { MOVE, OPENING }

data class ExplanationTopic(val openingId: String, val scope: ExplanationScope, val moves: List<String>)

enum class AiError { SIGN_IN_REQUIRED, DAILY_LIMIT_REACHED, TOO_MANY_REQUESTS, NO_CONNECTION, UNAVAILABLE }

interface AiExplanationRepository {
    fun observe(topic: ExplanationTopic): Flow<String?>

    suspend fun generate(topic: ExplanationTopic): AiError?
}
