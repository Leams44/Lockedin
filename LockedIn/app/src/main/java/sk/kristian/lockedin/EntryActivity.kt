package sk.kristian.lockedin

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Nový zápis: journal / urge / ťažký moment. */
class EntryActivity : Activity() {

    companion object {
        const val EXTRA_TYPE = "type"
    }

    private val triggers = arrayOf(
        "Stres", "Emócie", "Spoločenská akcia", "Tlak okolia", "Nuda", "Únava", "Oslava / odmena", "Iné"
    )

    private lateinit var rgType: RadioGroup
    private lateinit var boxTip: View
    private lateinit var tvTip: TextView
    private lateinit var boxIntensity: View
    private lateinit var tvIntensity: TextView
    private lateinit var sbIntensity: SeekBar
    private lateinit var spTrigger: Spinner
    private lateinit var etText: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entry)

        rgType = findViewById(R.id.rg_type)
        boxTip = findViewById(R.id.box_tip)
        tvTip = findViewById(R.id.tv_tip)
        boxIntensity = findViewById(R.id.box_intensity)
        tvIntensity = findViewById(R.id.tv_intensity)
        sbIntensity = findViewById(R.id.sb_intensity)
        spTrigger = findViewById(R.id.sp_trigger)
        etText = findViewById(R.id.et_text)

        findViewById<TextView>(R.id.tv_date).text =
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("d. M. yyyy · HH:mm")) +
                "  ·  deň ${Store.days(this)}"

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, triggers)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spTrigger.adapter = adapter

        tvIntensity.text = "Sila: ${sbIntensity.progress}/10"
        sbIntensity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvIntensity.text = "Sila: $progress/10"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        val startType = intent.getStringExtra(EXTRA_TYPE) ?: Entry.JOURNAL
        rgType.check(
            when (startType) {
                Entry.URGE -> R.id.rb_urge
                Entry.HARD -> R.id.rb_hard
                else -> R.id.rb_journal
            }
        )
        updateUi()
        rgType.setOnCheckedChangeListener { _, _ -> updateUi() }

        findViewById<Button>(R.id.btn_save).setOnClickListener { save() }
    }

    private fun currentType(): String = when (rgType.checkedRadioButtonId) {
        R.id.rb_urge -> Entry.URGE
        R.id.rb_hard -> Entry.HARD
        else -> Entry.JOURNAL
    }

    private fun updateUi() {
        when (currentType()) {
            Entry.JOURNAL -> {
                boxTip.visibility = View.GONE
                boxIntensity.visibility = View.GONE
                etText.hint = "Ako bol dnešok?\nČo sa podarilo? Za čo si vďačný?\nČo bolo ťažké a ako si to zvládol?"
            }
            Entry.URGE -> {
                boxTip.visibility = View.VISIBLE
                tvTip.text = "🌊 Chuť je vlna – vrcholí a do 15–30 minút opadne.\n\n" +
                    "• Domysli to do konca: nie prvý dúšok, ale desiate pivo a ráno potom.\n" +
                    "• Vypi pohár vody, niečo zjedz.\n" +
                    "• Pohni sa – prechádzka alebo beh, aj 10 minút.\n" +
                    "• Napíš alebo zavolaj niekomu.\n\n" +
                    "Zapíš si ju – už tým jej berieš silu."
                boxIntensity.visibility = View.VISIBLE
                etText.hint = "Čo sa stalo? Kde si bol, s kým?\nČo si cítil?\nČo urobíš namiesto pitia?"
            }
            Entry.HARD -> {
                boxTip.visibility = View.VISIBLE
                tvTip.text = "⛈️ Ťažké chvíle prídu. Nemusíš ich riešiť pohárom.\n\n" +
                    "Pomenuj, čo sa deje, a napíš si jednu malú vec, ktorá ti teraz pomôže."
                boxIntensity.visibility = View.VISIBLE
                etText.hint = "Čo sa deje?\nČo cítiš?\nČo ti teraz pomôže?"
            }
        }
    }

    private fun save() {
        val type = currentType()
        val text = etText.text.toString().trim()
        if (type == Entry.JOURNAL && text.isEmpty()) {
            Toast.makeText(this, "Napíš aspoň pár slov ✍️", Toast.LENGTH_SHORT).show()
            return
        }
        val withDetails = type != Entry.JOURNAL
        Store.addEntry(
            this,
            type = type,
            text = text,
            intensity = if (withDetails) sbIntensity.progress else 0,
            trigger = if (withDetails) triggers[spTrigger.selectedItemPosition] else ""
        )
        val msg = when (type) {
            Entry.URGE -> "Urge zapísaný. Prejde to. 🌊"
            Entry.HARD -> "Zapísané. Zvládneš to. 💪"
            else -> "Journal uložený. Dobrá práca. 📓"
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        finish()
    }
}
