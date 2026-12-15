package chess.openings.data.offline

import kotlinx.coroutines.flow.Flow

enum class DownloadStatus { DOWNLOADING, READY, FAILED }

data class SavedOpening(
    val openingId: String,
    val downloadedPositions: Int,
    val totalPositions: Int,
    val hasFailed: Boolean = false,
) {
    val status: DownloadStatus
        get() = when {
            downloadedPositions >= totalPositions -> DownloadStatus.READY
            hasFailed -> DownloadStatus.FAILED
            else -> DownloadStatus.DOWNLOADING
        }
}

interface SavedOpeningsRepository {
    val savedOpenings: Flow<Map<String, SavedOpening>>

    suspend fun save(openingId: String)

    suspend fun remove(openingId: String)
}

interface DownloadScheduler {
    fun schedule(openingId: String)

    fun cancel(openingId: String)
}
