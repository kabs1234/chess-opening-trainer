package chess.openings.data.offline

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import chess.openings.AppContainer
import chess.openings.data.Opening
import java.util.concurrent.TimeUnit

private const val OPENING_ID_KEY = "openingId"
private const val MAX_ATTEMPTS = 5
private const val BACKOFF_SECONDS = 15L

class OpeningDownloadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    private val downloader = AppContainer.downloader
    private val notifier = AppContainer.downloadNotifier

    override suspend fun doWork(): Result {
        val opening = inputData.getString(OPENING_ID_KEY)?.let(AppContainer.repository::getOpening) ?: return Result.failure()
        return when (downloader.download(opening.id)) {
            DownloadOutcome.FINISHED -> finish(opening)
            DownloadOutcome.INTERRUPTED -> if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else giveUp(opening)
        }
    }

    private fun finish(opening: Opening): Result {
        notifier.showReady(opening)
        return Result.success()
    }

    private suspend fun giveUp(opening: Opening): Result {
        downloader.giveUp(opening.id)
        notifier.showFailed(opening)
        return Result.failure()
    }
}

class WorkManagerDownloadScheduler(private val context: Context) : DownloadScheduler {
    private val workManager get() = WorkManager.getInstance(context)

    override fun schedule(openingId: String) {
        val request = OneTimeWorkRequestBuilder<OpeningDownloadWorker>()
            .setInputData(workDataOf(OPENING_ID_KEY to openingId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(workName(openingId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(openingId: String) {
        workManager.cancelUniqueWork(workName(openingId))
    }

    private fun workName(openingId: String) = "download-$openingId"
}
