package chess.openings.data.personal

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import chess.openings.AppContainer
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "sync-personal-notes"
private const val MAX_ATTEMPTS = 5
private const val BACKOFF_SECONDS = 15L
private const val LOG_TAG = "NoteSync"

class NoteSyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val userId = AppContainer.accounts.account.value?.id ?: return Result.success()
        return try {
            AppContainer.noteSyncer.sync(userId)
            Result.success()
        } catch (exception: NoteSyncException) {
            Log.w(LOG_TAG, "Attempt ${runAttemptCount + 1} failed", exception)
            if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }
}

class WorkManagerNoteSyncScheduler(private val context: Context) : NoteSyncScheduler {
    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<NoteSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
