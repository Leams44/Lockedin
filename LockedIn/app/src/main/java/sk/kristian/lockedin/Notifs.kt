package sk.kristian.lockedin

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build

object Notifs {
    private const val CH_MORNING = "morning"
    private const val CH_EVENING = "evening"
    private const val ID_MORNING = 1
    private const val ID_EVENING = 2

    fun createChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CH_MORNING, "Ranná motivácia", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Ranná správa s tlačidlom Som locked in"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_EVENING, "Večerný journal", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Večerná pripomienka na journal a zápis urges"
            }
        )
    }

    fun canPost(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return c.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true
    }

    private fun openApp(c: Context): PendingIntent =
        PendingIntent.getActivity(
            c, 10,
            Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun openEntry(c: Context, type: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            c, requestCode,
            Intent(c, EntryActivity::class.java).putExtra(EntryActivity.EXTRA_TYPE, type),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun showMorning(c: Context) {
        if (!canPost(c)) return
        createChannels(c)
        val days = Store.days(c)
        val text = Messages.morning(days)
        val b = Notification.Builder(c, CH_MORNING)
            .setSmallIcon(R.drawable.ic_lock)
            .setColor(c.getColor(R.color.accent))
            .setContentTitle(Messages.morningTitle(days))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp(c))
            .setCategory(Notification.CATEGORY_REMINDER)

        if (Store.isLockedIn(c)) {
            b.setAutoCancel(true)
        } else {
            // Ostane visieť, kým neťukneš "Som locked in"
            b.setOngoing(true)
            b.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(c, R.drawable.ic_lock),
                    "🔒 Som locked in",
                    Scheduler.lockInPendingIntent(c, 11)
                ).build()
            )
        }
        c.getSystemService(NotificationManager::class.java)?.notify(ID_MORNING, b.build())
    }

    fun showEvening(c: Context) {
        if (!canPost(c)) return
        createChannels(c)
        val days = Store.days(c)
        val text = "Deň $days skoro za tebou. Ako bol dnešok? Zapíš si pár viet – alebo urge či ťažký moment, ak nejaký bol."
        val b = Notification.Builder(c, CH_EVENING)
            .setSmallIcon(R.drawable.ic_lock)
            .setColor(c.getColor(R.color.accent))
            .setContentTitle("📓 Večerný journal")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openEntry(c, Entry.JOURNAL, 20))
            .setAutoCancel(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(c, R.drawable.ic_lock), "📓 Journal",
                    openEntry(c, Entry.JOURNAL, 21)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(c, R.drawable.ic_lock), "🌊 Urge",
                    openEntry(c, Entry.URGE, 22)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(c, R.drawable.ic_lock), "⛈️ Ťažký moment",
                    openEntry(c, Entry.HARD, 23)
                ).build()
            )
        c.getSystemService(NotificationManager::class.java)?.notify(ID_EVENING, b.build())
    }

    fun cancelMorning(c: Context) {
        c.getSystemService(NotificationManager::class.java)?.cancel(ID_MORNING)
    }

    fun cancelEvening(c: Context) {
        c.getSystemService(NotificationManager::class.java)?.cancel(ID_EVENING)
    }
}
