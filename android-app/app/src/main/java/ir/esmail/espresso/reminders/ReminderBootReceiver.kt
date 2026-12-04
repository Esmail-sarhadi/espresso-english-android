package ir.esmail.espresso.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.esmail.espresso.data.AppSettings
import ir.esmail.espresso.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Re-arms the reminder chain after a reboot, an app update, a time-zone change or a manual clock
 * change. WorkManager survives reboots itself, but the *delay* was computed against the old clock,
 * so the next fire is recomputed from the stored HH:mm.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> Unit
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.build(context)
                try {
                    val rows = db.dao().settingsFlow().first()
                    val time = rows.firstOrNull { it.key == AppSettings.KEY_REMINDER }?.value.orEmpty()
                    if (ReminderScheduler.validTime(time)) ReminderScheduler.schedule(context, time)
                } finally {
                    db.close()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
