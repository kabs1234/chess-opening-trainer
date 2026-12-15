package chess.openings.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private const val READ_TIMEOUT_SECONDS = 40L

private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class ErrorDto(val code: String)

fun createServerClient(serverUrl: String): Retrofit = Retrofit.Builder()
    .baseUrl(serverUrl)
    .client(OkHttpClient.Builder().readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS).build())
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()

fun HttpException.readErrorCode(): String? =
    try {
        response()?.errorBody()?.string()?.let { json.decodeFromString<ErrorDto>(it).code }
    } catch (_: SerializationException) {
        null
    }
