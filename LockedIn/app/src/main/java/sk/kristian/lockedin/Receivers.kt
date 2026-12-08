package sk.kristian.lockedin

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Spracuje budíky (polnoc / ráno / večer) a ťuknutie na "locked in". */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Scheduler.ACTION_MIDNIGHT -> {
                // Nový deň: včerajšie notifikácie preč, widget +1
                Notifs.cancelMorning(context)
                Notifs.cancelEvening(context)
                CounterWidget.updateAll(context)
                Scheduler.scheduleAll(context)
            }
            Scheduler.ACTION_MORNING -> {
                Notifs.showMorning(context)
                CounterWidget.updateAll(context)
                Scheduler.scheduleAll(context)
            }
            Scheduler.ACTION_EVENING -> {
                Notifs.showEvening(context)
                Scheduler.scheduleAll(context)
            }
            Scheduler.ACTION_LOCK_IN -> Actions.lockIn(context)
        }
    }
}

/** Po reštarte telefónu / zmene času sa budíky musia naplánovať znova. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifs.createChannels(context)
        Scheduler.scheduleAll(context)
        CounterWidget.updateAll(context)
    }
}
