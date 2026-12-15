package chess.openings.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

@Serializable
data class ExplanationDto(val text: String)

interface ExplanationsApi {
    @GET("v1/explanations")
    suspend fun getExplanation(
        @Header("Authorization") authorization: String,
        @Query("opening") opening: String,
        @Query("scope") scope: String,
        @Query("moves") moves: String,
    ): ExplanationDto
}
