package sk.kristian.lockedin

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {

    private val dateFmt = DateTimeFormatter.ofPattern("d. M. yyyy")

    // ---------- Podrž 2 sekundy = locked in ----------
    private val holdMs = 2000L
    private var holdAnimator: ValueAnimator? = null
    private lateinit var holdFill: Drawable

    @SuppressLint("ClickableViewAccessibility")
    private fun setupHoldButton() {
        val btn = findViewById<Button>(R.id.btn_lock)
        val layers = btn.background.mutate() as LayerDrawable
        holdFill = layers.findDrawableByLayerId(R.id.hold_progress)
        holdFill.level = 0

        btn.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    // Nech ScrollView "neukradne" prst, kým držíš
                    v.parent.requestDisallowInterceptTouchEvent(true)
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    startHold(v)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    if (holdAnimator?.isRunning == true) {
                        holdAnimator?.cancel()
                        holdFill.level = 0
                        if (event.actionMasked == MotionEvent.ACTION_UP) {
                            v.performClick()
                            Toast.makeText(this, "Drž prst 2 sekundy 🔒", Toast.LENGTH_SHORT).show()
                        }
                    }
                    true
                }
                else -> true
            }
        }
    }

    private fun startHold(v: View) {
        holdAnimator?.cancel()
        holdAnimator = ValueAnimator.ofInt(0, 10000).apply {
            duration = holdMs
            interpolator = LinearInterpolator()
            addUpdateListener { holdFill.level = it.animatedValue as Int }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }
                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    Actions.lockIn(this@MainActivity)
                    refresh()
                }
            })
            start()
        }
    }

    override fun onPause() {
        super.onPause()
        holdAnimator?.cancel()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Notifs.createChannels(this)
        Scheduler.scheduleAll(this)
        askNotificationPermission()

        setupHoldButton()
        findViewById<Button>(R.id.btn_journal).setOnClickListener { openEntry(Entry.JOURNAL) }
        findViewById<Button>(R.id.btn_urge).setOnClickListener { openEntry(Entry.URGE) }
        findViewById<Button>(R.id.btn_hard).setOnClickListener { openEntry(Entry.HARD) }
        findViewById<Button>(R.id.btn_history).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        findViewById<View>(R.id.row_morning).setOnClickListener { pickTime(morning = true) }
        findViewById<View>(R.id.row_evening).setOnClickListener { pickTime(morning = false) }
        findViewById<View>(R.id.row_start).setOnClickListener { pickStartDate() }
        findViewById<View>(R.id.row_relapse).setOnClickListener { confirmRelapse() }
        findViewById<View>(R.id.row_test).setOnClickListener {
            Notifs.showMorning(this)
            if (!Notifs.canPost(this)) {
                Toast.makeText(this, "Notifikácie sú vypnuté – zapni ich v nastaveniach.", Toast.LENGTH_LONG).show()
            }
        }
        findViewById<TextView>(R.id.tv_warning).setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        CounterWidget.updateAll(this)
    }

    private fun refresh() {
        val days = Store.days(this)
        val best = Store.best(this)

        findViewById<TextView>(R.id.tv_days).text = days.toString()
        findViewById<TextView>(R.id.tv_days_label).text = Messages.daysLabel(days)
        findViewById<TextView>(R.id.tv_since).text =
            "od ${Store.startDate(this).format(dateFmt)}  ·  rekord $best ${Messages.dayWord(best)}"

        val locked = Store.isLockedIn(this)
        val btn = findViewById<Button>(R.id.btn_lock)
        btn.isEnabled = !locked
        btn.alpha = if (locked) 0.7f else 1f
        btn.text = if (locked) "✓  Dnes si locked in" else "🔒  Podrž 2 s · Som locked in"
        if (holdAnimator?.isRunning != true) holdFill.level = if (locked) 10000 else 0
        findViewById<TextView>(R.id.tv_locked_count).text =
            "Locked in spolu: ${Store.lockedCount(this)}×"

        findViewById<TextView>(R.id.tv_message).text = Messages.morning(days)

        findViewById<TextView>(R.id.tv_morning_time).text =
            time(Store.morningHour(this), Store.morningMinute(this))
        findViewById<TextView>(R.id.tv_evening_time).text =
            time(Store.eveningHour(this), Store.eveningMinute(this))
        findViewById<TextView>(R.id.tv_start).text = Store.startDate(this).format(dateFmt)

        findViewById<Button>(R.id.btn_history).text =
            "História zápisov (${Store.loadEntries(this).size})"

        findViewById<TextView>(R.id.tv_warning).visibility =
            if (Notifs.canPost(this)) View.GONE else View.VISIBLE
    }

    private fun time(h: Int, m: Int) = String.format("%02d:%02d", h, m)

    private fun openEntry(type: String) {
        startActivity(Intent(this, EntryActivity::class.java).putExtra(EntryActivity.EXTRA_TYPE, type))
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    private fun pickTime(morning: Boolean) {
        val h = if (morning) Store.morningHour(this) else Store.eveningHour(this)
        val m = if (morning) Store.morningMinute(this) else Store.eveningMinute(this)
        TimePickerDialog(this, { _, hour, minute ->
            if (morning) Store.setMorning(this, hour, minute) else Store.setEvening(this, hour, minute)
            Scheduler.scheduleAll(this)
            refresh()
        }, h, m, true).show()
    }

    private fun pickStartDate() {
        val s = Store.startDate(this)
        val dialog = DatePickerDialog(this, { _, y, month, d ->
            Store.setStartDate(this, LocalDate.of(y, month + 1, d))
            refresh()
            CounterWidget.updateAll(this)
        }, s.year, s.monthValue - 1, s.dayOfMonth)
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun confirmRelapse() {
        val best = Store.best(this)
        AlertDialog.Builder(this)
            .setTitle("Začať odznova?")
            .setMessage(
                "Relaps nie je koniec – je to informácia.\n\n" +
                    "Počítadlo sa vynuluje, tvoj rekord ($best ${Messages.dayWord(best)}) ostane uložený.\n\n" +
                    "Hneď potom si skús zapísať, čo sa stalo a čo tomu predchádzalo. Nabudúce to spoznáš skôr."
            )
            .setPositiveButton("Začať odznova") { _, _ ->
                Store.resetAfterRelapse(this)
                refresh()
                CounterWidget.updateAll(this)
                openEntry(Entry.HARD)
            }
            .setNegativeButton("Zrušiť", null)
            .show()
    }
}
