package chess.openings.data.offline

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import chess.openings.MainActivity
import chess.openings.R
import chess.openings.data.Opening
import chess.openings.ui.studyDeepLink

private const val CHANNEL_ID = "downloads"
private const val NOTIFICATION_ID = 1

class DownloadNotifier(private val context: Context) {
    private val notifications = NotificationManagerCompat.from(context)

    fun createChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName("Offline openings")
            .setDescription("Tells you when an opening is saved for offline study")
            .build()
        notifications.createNotificationChannel(channel)
    }

    fun showReady(opening: Opening) =
        show(opening, title = "${opening.name} is ready offline", text = "All its notes are saved on this device.")

    fun showFailed(opening: Opening) =
        show(opening, title = "${opening.name} wasn't fully saved", text = "The server didn't answer. Open it to try again.")

    @SuppressLint("MissingPermission")
    private fun show(opening: Opening, title: String, text: String) {
        if (!canNotify()) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(createStudyIntent(opening.id))
            .setAutoCancel(true)
            .build()
        notifications.notify(opening.id, NOTIFICATION_ID, notification)
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun createStudyIntent(openingId: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, studyDeepLink(openingId).toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
