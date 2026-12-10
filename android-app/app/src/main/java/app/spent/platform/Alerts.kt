package app.spent.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.spent.R
import app.spent.SpentApp
import app.spent.core.AppJson
import app.spent.data.Bootstrap
import java.util.concurrent.TimeUnit

/**
 * Phone notifications for the in-app alerts (bills, budgets, goals, loans, holidays). [Push] delivers them as they
 * happen; this background job also asks the server every few hours, for phones where push does not arrive, and posts
 * each new, unread alert once. The server already leaves out the kinds the person turned off in Preferences.
 */
object Alerts {
    const val CHANNEL = "alerts"
    private const val WORK = "spent-alerts"
    private const val MAX_SINGLE = 4

    fun schedule(context: Context) {
        Push.sync(context)
        ensureChannel(context)
        val request = PeriodicWorkRequestBuilder<AlertsWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) != null) return
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = context.getString(R.string.channel_alerts_description)
        manager.createNotificationChannel(channel)
    }

    /** Android 13 asks at runtime; Android 12 (the lowest this app runs on) has notifications on unless switched off in Settings. */
    fun permissionGranted(context: Context): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= 33) ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        else NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Fetches the alerts and posts the new ones. Returns false if the server could not be reached. */
    suspend fun check(context: Context): Boolean {
        val container = (context.applicationContext as SpentApp).container
        if (!container.api.hasSession() || !container.prefs.phoneAlerts.value) return true
        val boot = try {
            AppJson.decodeFromJsonElement(Bootstrap.serializer(), container.api.query("bootstrap"))
        } catch (e: Exception) {
            return false
        }
        val unread = boot.notifications.filter { !it.read }
        // Without the permission nothing is marked as posted, so the alerts still show once it is granted.
        if (!permissionGranted(context)) return true
        val posted = container.prefs.postedAlertIds
        val fresh = unread.filter { it.id !in posted }
        // Forget ids that are no longer unread, so a repeating alert can show again later.
        container.prefs.postedAlertIds = unread.map { it.id }.toSet()
        if (fresh.isEmpty()) return true

        if (fresh.size <= MAX_SINGLE) {
            fresh.forEach {
                val (title, text) = alertText(it.id, it.title, it.description)
                show(context, it.id, title, text)
            }
        } else {
            show(context, "summary", "${fresh.size} new alerts", "Open Spent to see them.")
        }
        return true
    }

    /** Posts one notification; tapping it opens the Notifications screen (or Wrapped). The same [id] replaces itself. */
    fun show(context: Context, id: String, title: String, text: String) {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            2,
            LaunchActions.intent(context, if (id.startsWith("wrapped:")) LaunchActions.WRAPPED else LaunchActions.NOTIFICATIONS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_alert)
            // The shade's circle behind the icon: Porcelain blue.
            .setColor(0xFF2654F0.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
        } catch (e: SecurityException) {
            // The permission was taken away between the check and the post: nothing to do.
        }
    }
}

class AlertsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (Alerts.check(applicationContext)) Result.success() else Result.retry()
}
