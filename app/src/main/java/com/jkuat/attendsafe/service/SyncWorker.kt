package com.jkuat.attendsafe.service

import android.content.Context
import android.util.Log
import androidx.work.*
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val TAG = "SyncWorker"

/**
 * AttendanceSyncWorker — background WorkManager job.
 * Runs every 15 minutes and whenever network is restored.
 * Uploads any attendance records that failed to sync while offline.
 */
class AttendanceSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val syncManager = (context.applicationContext as com.jkuat.attendsafe.AttendSafeApp).syncManager

    override suspend fun doWork(): Result {
        return try {
            val count = syncManager.syncPendingAttendance()
            Log.d(TAG, "Synced $count attendance records")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Sync failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "attendance_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            // Periodic: every 15 minutes
            val periodicRequest = PeriodicWorkRequestBuilder<AttendanceSyncWorker>(
                15, TimeUnit.MINUTES
            ).setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        }

        // One-shot sync (call after signing attendance)
        fun runNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val oneShot = OneTimeWorkRequestBuilder<AttendanceSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueue(oneShot)
        }
    }
}

// ─── FCM Service ─────────────────────────────────────────────────────────────
class AttendSafeFcmService : com.google.firebase.messaging.FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "New token: $token")
        
        val app = applicationContext as com.jkuat.attendsafe.AttendSafeApp
        val userId = com.jkuat.attendsafe.util.SessionManager(this).getUser()?.id
        
        if (userId != null) {
            app.appScope.launch {
                try {
                    app.syncManager.updateFcmToken(userId, token)
                } catch (e: Exception) {
                    Log.e("FCM", "Failed to update token in Firestore", e)
                }
            }
        }
    }

    override fun onMessageReceived(message: com.google.firebase.messaging.RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body  = message.notification?.body  ?: message.data["body"]  ?: ""
        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "attendsafe_main"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                android.app.NotificationChannel(channelId, "AttendSafe", android.app.NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val notif = androidx.core.app.NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify(System.currentTimeMillis().toInt(), notif)
    }
}

// ─── Boot Receiver ────────────────────────────────────────────────────────────
class BootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
        if (intent.action == android.content.Intent.ACTION_BOOT_COMPLETED) {
            AttendanceSyncWorker.schedule(context)
        }
    }
}
