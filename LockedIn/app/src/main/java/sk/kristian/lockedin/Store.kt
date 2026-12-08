package sk.kristian.lockedin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Jeden zápis: journal, urge alebo ťažký moment. */
data class Entry(
    val id: Long,
    val timestamp: Long,
    val type: String,
    val text: String,
    val intensity: Int,
    val trigger: String
) {
    companion object {
        const val JOURNAL = "JOURNAL"
        const val URGE = "URGE"
        const val HARD = "HARD"
    }
}

/**
 * Všetky dáta appky. Ukladajú sa len lokálne v telefóne:
 * - SharedPreferences: dátum začiatku, rekord, locked-in dni, časy notifikácií
 * - entries.json: zápisy (journal / urges / ťažké momenty)
 */
object Store {
    private const val PREFS = "lockedin"
    private const val KEY_START = "start_epoch_day"
    private const val KEY_BEST = "best_streak"
    private const val KEY_RESETS = "resets"
    private const val KEY_LOCKED = "locked_days"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------- Počítadlo dní ----------

    fun startDate(c: Context): LocalDate {
        val p = prefs(c)
        if (!p.contains(KEY_START)) {
            p.edit().putLong(KEY_START, LocalDate.now().toEpochDay()).apply()
        }
        return LocalDate.ofEpochDay(p.getLong(KEY_START, LocalDate.now().toEpochDay()))
    }

    fun setStartDate(c: Context, date: LocalDate) {
        prefs(c).edit().putLong(KEY_START, date.toEpochDay()).apply()
    }

    /** Počet celých dní bez alkoholu. V deň začiatku = 0, o polnoci +1. */
    fun days(c: Context): Long =
        maxOf(0L, LocalDate.now().toEpochDay() - startDate(c).toEpochDay())

    fun best(c: Context): Long = maxOf(prefs(c).getLong(KEY_BEST, 0L), days(c))

    fun resets(c: Context): Int = prefs(c).getInt(KEY_RESETS, 0)

    /** Relaps: rekord sa uloží, počítadlo začne od dneška. */
    fun resetAfterRelapse(c: Context) {
        val p = prefs(c)
        val newBest = maxOf(p.getLong(KEY_BEST, 0L), days(c))
        p.edit()
            .putLong(KEY_BEST, newBest)
            .putLong(KEY_START, LocalDate.now().toEpochDay())
            .putInt(KEY_RESETS, p.getInt(KEY_RESETS, 0) + 1)
            .apply()
    }

    // ---------- Locked in ----------

    private fun lockedSet(c: Context): Set<String> =
        prefs(c).getStringSet(KEY_LOCKED, emptySet()) ?: emptySet()

    fun isLockedIn(c: Context, date: LocalDate = LocalDate.now()): Boolean =
        lockedSet(c).contains(date.toString())

    fun lockIn(c: Context) {
        val set = HashSet(lockedSet(c))
        set.add(LocalDate.now().toString())
        prefs(c).edit().putStringSet(KEY_LOCKED, set).apply()
    }

    fun lockedCount(c: Context): Int = lockedSet(c).size

    // ---------- Časy notifikácií ----------

    fun morningHour(c: Context) = prefs(c).getInt("morning_h", 7)
    fun morningMinute(c: Context) = prefs(c).getInt("morning_m", 30)
    fun eveningHour(c: Context) = prefs(c).getInt("evening_h", 21)
    fun eveningMinute(c: Context) = prefs(c).getInt("evening_m", 0)

    fun setMorning(c: Context, h: Int, m: Int) {
        prefs(c).edit().putInt("morning_h", h).putInt("morning_m", m).apply()
    }

    fun setEvening(c: Context, h: Int, m: Int) {
        prefs(c).edit().putInt("evening_h", h).putInt("evening_m", m).apply()
    }

    // ---------- Zápisy ----------

    private fun entriesFile(c: Context) = File(c.filesDir, "entries.json")

    fun loadEntries(c: Context): List<Entry> {
        val f = entriesFile(c)
        if (!f.exists()) return emptyList()
        return try {
            entriesFromJson(JSONArray(f.readText()))
        } catch (e: Exception) {
            // Poškodený súbor nemažeme – odložíme kópiu, aby sa nič nestratilo.
            f.copyTo(File(c.filesDir, "entries_backup_${System.currentTimeMillis()}.json"), overwrite = true)
            emptyList()
        }
    }

    private fun entriesFromJson(arr: JSONArray): List<Entry> =
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Entry(
                id = o.getLong("id"),
                timestamp = o.getLong("ts"),
                type = o.optString("type", Entry.JOURNAL),
                text = o.optString("text", ""),
                intensity = o.optInt("intensity", 0),
                trigger = o.optString("trigger", "")
            )
        }.sortedByDescending { it.timestamp }

    private fun entriesToJson(list: List<Entry>): JSONArray {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("ts", e.timestamp)
                    .put("type", e.type)
                    .put("text", e.text)
                    .put("intensity", e.intensity)
                    .put("trigger", e.trigger)
            )
        }
        return arr
    }

    private fun saveEntries(c: Context, list: List<Entry>) {
        entriesFile(c).writeText(entriesToJson(list).toString())
    }

    // ---------- Záloha (export / import) ----------

    /** Celý stav appky ako jeden JSON – dá sa uložiť na Drive a načítať na novom telefóne. */
    fun exportJson(c: Context): String {
        val p = prefs(c)
        return JSONObject()
            .put("app", "LockedIn")
            .put("backupVersion", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("start", startDate(c).toString())
            .put("best", p.getLong(KEY_BEST, 0L))
            .put("resets", resets(c))
            .put("locked", JSONArray(lockedSet(c).sorted()))
            .put("morning_h", morningHour(c))
            .put("morning_m", morningMinute(c))
            .put("evening_h", eveningHour(c))
            .put("evening_m", eveningMinute(c))
            .put("entries", entriesToJson(loadEntries(c)))
            .toString(2)
    }

    /** Prepíše aktuálne dáta zálohou. Pri neplatnom súbore vyhodí výnimku a nič nezmení. */
    fun importJson(c: Context, text: String): Int {
        val o = JSONObject(text)
        require(o.optString("app") == "LockedIn") { "Nie je to záloha z Locked In" }
        val start = LocalDate.parse(o.getString("start"))
        val lockedArr = o.optJSONArray("locked") ?: JSONArray()
        val locked = HashSet<String>()
        for (i in 0 until lockedArr.length()) locked.add(lockedArr.getString(i))
        val entries = entriesFromJson(o.optJSONArray("entries") ?: JSONArray())

        prefs(c).edit()
            .putLong(KEY_START, start.toEpochDay())
            .putLong(KEY_BEST, o.optLong("best", 0L))
            .putInt(KEY_RESETS, o.optInt("resets", 0))
            .putStringSet(KEY_LOCKED, locked)
            .putInt("morning_h", o.optInt("morning_h", 7))
            .putInt("morning_m", o.optInt("morning_m", 30))
            .putInt("evening_h", o.optInt("evening_h", 21))
            .putInt("evening_m", o.optInt("evening_m", 0))
            .apply()
        saveEntries(c, entries)
        return entries.size
    }

    fun addEntry(c: Context, type: String, text: String, intensity: Int, trigger: String) {
        val now = System.currentTimeMillis()
        saveEntries(c, loadEntries(c) + Entry(now, now, type, text, intensity, trigger))
    }

    fun deleteEntry(c: Context, id: Long) {
        saveEntries(c, loadEntries(c).filter { it.id != id })
    }
}
