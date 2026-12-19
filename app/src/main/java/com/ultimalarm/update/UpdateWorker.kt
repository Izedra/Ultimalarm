package com.ultimalarm.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ultimalarm.R
import java.util.concurrent.TimeUnit

/** Comprueba si hay versión nueva y, si la hay, avisa con una notificación. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val update = runCatching { UpdateChecker.check() }.getOrElse { return Result.retry() }
            ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Un solo aviso por versión, para no insistir.
        if (prefs.getInt(KEY_NOTIFIED, 0) >= update.versionCode) return Result.success()
        if (notify(applicationContext, update)) prefs.edit { putInt(KEY_NOTIFIED, update.versionCode) }
        return Result.success()
    }

    companion object {
        private const val PREFS = "updates"
        private const val KEY_NOTIFIED = "notified_version"
        private const val CHANNEL_ID = "updates"
        private const val NOTIFICATION_ID = 7001
        private const val PERIODIC = "update-check"
        private const val NOW = "update-check-now"

        private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Una comprobación al abrir la app y otra cada hora, aunque no se abra. */
        fun schedule(context: Context) {
            if (!UpdateChecker.enabled) return
            val work = WorkManager.getInstance(context)
            work.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.HOURS).setConstraints(network).build(),
            )
            work.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<UpdateWorker>().setConstraints(network).build(),
            )
        }

        private fun notify(context: Context, update: UpdateInfo): Boolean {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) return false
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_updates),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = context.getString(R.string.channel_updates_description) },
            )
            val open = PendingIntent.getActivity(
                context,
                update.versionCode,
                UpdateActivity.intent(context, update),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(context.getString(R.string.update_available_title))
                .setContentText(context.getString(R.string.update_available_text, update.versionName))
                .setContentIntent(open)
                .addAction(0, context.getString(R.string.update_now), open)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
            return true
        }
    }
}
