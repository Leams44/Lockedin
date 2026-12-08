package sk.kristian.lockedin

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import java.time.LocalDateTime
import java.time.ZoneId

/** Plánuje tri denné budíky: polnoc (widget), ráno (motivácia), večer (journal). */
object Scheduler {
    const val ACTION_MIDNIGHT = "sk.kristian.lockedin.MIDNIGHT"
    const val ACTION_MORNING = "sk.kristian.lockedin.MORNING"
    const val ACTION_EVENING = "sk.kristian.lockedin.EVENING"
    const val ACTION_LOCK_IN = "sk.kristian.lockedin.LOCK_IN"

    fun scheduleAll(c: Context) {
        // 5 sekúnd po polnoci, aby bol dátum už určite nový
        schedule(c, ACTION_MIDNIGHT, 100, 0, 0, 5)
        schedule(c, ACTION_MORNING, 101, Store.morningHour(c), Store.morningMinute(c), 0)
        schedule(c, ACTION_EVENING, 102, Store.eveningHour(c), Store.eveningMinute(c), 0)
    }

    private fun nextTrigger(h: Int, m: Int, s: Int): Long {
        val now = LocalDateTime.now()
        var t = now.toLocalDate().atTime(h, m, s)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun schedule(c: Context, action: String, requestCode: Int, h: Int, m: Int, s: Int) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(c, AlarmReceiver::class.java).setAction(action)
        val pi = PendingIntent.getBroadcast(
            c, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val at = nextTrigger(h, m, s)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** PendingIntent pre tlačidlo "locked in" (notifikácia aj widget). */
    fun lockInPendingIntent(c: Context, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, requestCode,
            Intent(c, AlarmReceiver::class.java).setAction(ACTION_LOCK_IN),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

object Actions {
    fun lockIn(c: Context, showToast: Boolean = true) {
        val already = Store.isLockedIn(c)
        Store.lockIn(c)
        Notifs.cancelMorning(c)
        CounterWidget.updateAll(c)
        if (showToast) {
            val d = Store.days(c)
            val msg = if (already) "Už si dnes locked in 🔒" else "🔒 Locked in. Deň $d. Drž sa."
            Toast.makeText(c, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
