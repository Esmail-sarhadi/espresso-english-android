package ir.esmail.espresso.reminders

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
import kotlinx.coroutines.flow.first
import ir.esmail.espresso.MainActivity
import ir.esmail.espresso.R
import ir.esmail.espresso.data.AppDatabase
import ir.esmail.espresso.data.Dates
import ir.esmail.espresso.ui.Fa
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Daily review reminder.
 *
 * WorkManager has no exact-time periodic API (a `PeriodicWorkRequest` drifts and is deferred in
 * Doze), so this uses a chain of `OneTimeWorkRequest`s: the worker posts the notification and then
 * schedules itself again for the next local HH:mm. [schedule] is idempotent and is re-called on app
 * start, boot, time/time-zone change — so a reboot, a flight or a DST jump can never leave the
 * chain broken.
 *
 * No exact-alarm permission is needed; the OS may delay the run by a few minutes, which is fine for
 * a reminder.
 */
object ReminderScheduler {

    const val CHANNEL_ID = "espresso_review_reminder"
    const val NOTIFICATION_ID = 7301
    private const val UNIQUE_NAME = "espresso_daily_review_reminder"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "یادآوری مرور", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "یادآوری روزانهٔ مرور واژه‌ها و زنجیرهٔ روزها"
            },
        )
    }

    /** (Re)schedules the next reminder for [hhmm] local time; blank or invalid disables it. */
    fun schedule(context: Context, hhmm: String) {
        val wm = WorkManager.getInstance(context)
        if (!validTime(hhmm)) {
            wm.cancelUniqueWork(UNIQUE_NAME)
            return
        }
        val now = LocalDateTime.now()
        val delay = Dates.millisUntil(hhmm, now)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_TIME to hhmm))
            .addTag("reminder")
            .build()
        wm.enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
    }

    fun validTime(value: String): Boolean = Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)

    fun nextFireIn(context: Context): Long {
        val infos = WorkManager.getInstance(context).getWorkInfosForUniqueWork(UNIQUE_NAME).get()
        return infos.firstOrNull { !it.state.isFinished }?.let { 1L } ?: 0L
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_TIME = "time"
    }

    override suspend fun doWork(): Result {
        val context = applicationContext
        val time = inputData.getString(KEY_TIME).orEmpty()
        // Always continue the chain first, so a crash while building the notification cannot stop it.
        if (ReminderScheduler.validTime(time)) ReminderScheduler.schedule(context, time)

        val db = AppDatabase.build(context)
        val dao = db.dao()
        val now = System.currentTimeMillis()
        val dueWords = dao.dueWords(now, 1_000).size
        val duePhrases = dao.duePhrases(now, 1_000).size
        val due = dueWords + duePhrases
        val zone = java.time.ZoneId.systemDefault()
        val streak = Dates.streak(dao.dailyFlow().first(), zone = zone)
        // Nothing to say → stay quiet. A reminder with no content trains the user to ignore it.
        if (due == 0 && streak == 0) return Result.success()

        val title: String
        val text: String
        when {
            due > 0 && streak >= 3 -> {
                title = "${Fa.num(due)} واژه آمادهٔ مرور است"
                text = "زنجیرهٔ ${Fa.num(streak)} روزه‌ات زنده بماند؛ امروز را از دست نده."
            }
            due > 0 -> {
                title = "${Fa.num(due)} واژه آمادهٔ مرور است"
                text = "چند دقیقه مرور فاصله‌دار، واژه‌ها را در حافظهٔ بلندمدت نگه می‌دارد."
            }
            else -> {
                title = "زنجیرهٔ ${Fa.num(streak)} روزه‌ات در خطر است"
                text = "امروز فقط چند دقیقه گوش بده تا زنجیره ادامه پیدا کند."
            }
        }
        post(context, title, text)
        return Result.success()
    }

    private fun post(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ReminderScheduler.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ReminderScheduler.NOTIFICATION_ID, notification) }
    }
}
