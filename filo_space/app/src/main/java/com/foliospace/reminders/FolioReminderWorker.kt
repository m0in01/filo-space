package com.foliospace.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.foliospace.MainActivity
import java.util.concurrent.TimeUnit

class FolioReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val reminderId = inputData.getLong(KEY_ID, -1L)
        if (reminderId < 0) return Result.failure()
        val dao = com.foliospace.data.FolioDatabase.getInstance(applicationContext).folioDao()
        val reminder = dao.reminder(reminderId) ?: return Result.success()
        val entry = dao.liveEntry(reminder.entryId) ?: return Result.success()
        val title = entry.title
        val message = reminder.message
        if (reminder.scheduledAt > System.currentTimeMillis() + 1000L) return Result.retry()

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.failure()
        }

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Folio reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        val openApp = PendingIntent.getActivity(
            applicationContext,
            reminderId.toInt(),
            Intent(applicationContext, MainActivity::class.java).putExtra("folioEntry", entry.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message.ifBlank { "Your Folio reminder is due." })
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(reminderId.toInt(), notification)
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "folio_reminders"
        private const val KEY_ID = "reminder_id"
        private const val KEY_TITLE = "title"
        private const val KEY_MESSAGE = "message"

        fun schedule(
            context: Context,
            id: Long,
            atMillis: Long,
            title: String,
            message: String,
        ) {
            val request = OneTimeWorkRequestBuilder<FolioReminderWorker>()
                .setInitialDelay(
                    (atMillis - System.currentTimeMillis()).coerceAtLeast(0),
                    TimeUnit.MILLISECONDS,
                )
                .setInputData(
                    workDataOf(
                        KEY_ID to id,
                        KEY_TITLE to title,
                        KEY_MESSAGE to message,
                    ),
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                workName(id),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun cancel(context: Context, id: Long) {
            WorkManager.getInstance(context).cancelUniqueWork(workName(id))
        }

        private fun workName(id: Long) = "folio-reminder-$id"
    }
}
