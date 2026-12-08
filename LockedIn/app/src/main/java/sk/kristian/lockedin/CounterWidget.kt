package sk.kristian.lockedin

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Widget na ploche: počet dní bez alkoholu + tlačidlo locked in. */
class CounterWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = buildViews(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    override fun onEnabled(context: Context) {
        Scheduler.scheduleAll(context)
    }

    companion object {
        fun updateAll(c: Context) {
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(ComponentName(c, CounterWidget::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(c)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(c: Context): RemoteViews {
            val days = Store.days(c)
            val locked = Store.isLockedIn(c)
            val v = RemoteViews(c.packageName, R.layout.widget_counter)

            v.setTextViewText(R.id.w_days, days.toString())
            v.setTextViewText(R.id.w_label, Messages.daysLabel(days))
            v.setTextViewText(R.id.w_status, if (locked) "🔒 Locked in" else "Ťukni: locked in")
            v.setTextColor(
                R.id.w_status,
                c.getColor(if (locked) R.color.accent else R.color.urge)
            )

            val openApp = PendingIntent.getActivity(
                c, 30, Intent(c, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.w_root, openApp)
            v.setOnClickPendingIntent(R.id.w_status, Scheduler.lockInPendingIntent(c, 31))
            return v
        }
    }
}
