package sk.kristian.lockedin

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Zoznam všetkých zápisov. Dlhé podržanie = vymazať. */
class HistoryActivity : Activity() {

    private val fmt = DateTimeFormatter.ofPattern("EEE d. M. yyyy · HH:mm")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        render()
    }

    private fun render() {
        val container = findViewById<LinearLayout>(R.id.list)
        container.removeAllViews()
        val entries = Store.loadEntries(this)

        val journals = entries.count { it.type == Entry.JOURNAL }
        val urges = entries.count { it.type == Entry.URGE }
        val hard = entries.count { it.type == Entry.HARD }
        findViewById<TextView>(R.id.tv_stats).text =
            "📓 $journals journal  ·  🌊 $urges urges  ·  ⛈️ $hard ťažkých"

        findViewById<TextView>(R.id.tv_empty).visibility =
            if (entries.isEmpty()) View.VISIBLE else View.GONE

        entries.forEach { e ->
            val v = layoutInflater.inflate(R.layout.item_entry, container, false)
            val tvType = v.findViewById<TextView>(R.id.tv_type)
            val (label, color) = when (e.type) {
                Entry.URGE -> "🌊 Urge" to R.color.urge
                Entry.HARD -> "⛈️ Ťažký moment" to R.color.hard
                else -> "📓 Journal" to R.color.journal
            }
            tvType.text = label
            tvType.setTextColor(getColor(color))

            v.findViewById<TextView>(R.id.tv_time).text =
                Instant.ofEpochMilli(e.timestamp).atZone(ZoneId.systemDefault()).format(fmt)

            val meta = v.findViewById<TextView>(R.id.tv_meta)
            if (e.type == Entry.JOURNAL) {
                meta.visibility = View.GONE
            } else {
                meta.visibility = View.VISIBLE
                meta.text = "Sila ${e.intensity}/10  ·  ${e.trigger}"
            }

            val tvText = v.findViewById<TextView>(R.id.tv_text)
            tvText.text = e.text.ifEmpty { "(bez textu)" }

            v.setOnLongClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Vymazať zápis?")
                    .setPositiveButton("Vymazať") { _, _ ->
                        Store.deleteEntry(this, e.id)
                        render()
                    }
                    .setNegativeButton("Zrušiť", null)
                    .show()
                true
            }
            container.addView(v)
        }
    }
}
