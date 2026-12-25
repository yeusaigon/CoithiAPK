package vn.personal.coithi.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LocalScheduleStore(context: Context) {

    private val prefs = context.getSharedPreferences("coithi_local_store", Context.MODE_PRIVATE)

    fun loadSchedules(): List<ScheduleItem> {
        val raw = prefs.getString(KEY_SCHEDULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val subject = o.optString("subject").trim()
                    if (subject.isEmpty()) continue
                    add(
                        ScheduleItem(
                            id = o.optString("id"),
                            subject = subject,
                            examDateMillis = o.optLong("examDateMillis"),
                            startPeriod = o.optInt("startPeriod", 1).coerceIn(1, 16),
                            endPeriod = o.optInt("endPeriod", 2).coerceIn(1, 16),
                            note = o.optString("note"),
                            type = ExamType.fromWire(o.optString("type")),
                            examSession = o.optString("examSession"),
                            isPriority = o.optBoolean("isPriority", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSchedules(schedules: List<ScheduleItem>) {
        val arr = JSONArray()
        for (s in schedules) {
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("subject", s.subject)
                    put("examDateMillis", s.examDateMillis)
                    put("startPeriod", s.startPeriod)
                    put("endPeriod", s.endPeriod)
                    put("note", s.note)
                    put("type", s.type.wireValue)
                    put("examSession", s.examSession)
                    put("isPriority", s.isPriority)
                }
            )
        }
        prefs.edit().putString(KEY_SCHEDULES, arr.toString()).apply()
    }

    fun loadSchoolSettings(): SchoolSettings {
        val raw = prefs.getString(KEY_SCHOOL, null) ?: return SchoolSettings()
        return runCatching {
            val obj = JSONObject(raw)
            val school = obj.optString("school", "iuh").ifBlank { "iuh" }
            val customMap = mutableMapOf<Int, PeriodTimeSlot>()
            val cObj = obj.optJSONObject("customMap")
            if (cObj != null) {
                val keys = cObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val p = k.toIntOrNull() ?: continue
                    val slot = cObj.optJSONObject(k) ?: continue
                    customMap[p] = PeriodTimeSlot(slot.optString("start"), slot.optString("end"))
                }
            }
            SchoolSettings(school = school, customMap = customMap)
        }.getOrDefault(SchoolSettings())
    }

    fun saveSchoolSettings(settings: SchoolSettings) {
        val customObj = JSONObject()
        settings.customMap.forEach { (p, slot) ->
            customObj.put(
                p.toString(),
                JSONObject().apply {
                    put("start", slot.start)
                    put("end", slot.end)
                }
            )
        }
        val obj = JSONObject().apply {
            put("school", settings.school)
            put("customMap", customObj)
        }
        prefs.edit().putString(KEY_SCHOOL, obj.toString()).apply()
    }

    fun loadIncomeSettings(): IncomeSettings {
        val raw = prefs.getString(KEY_INCOME, null) ?: return IncomeSettings()
        return runCatching {
            val obj = JSONObject(raw)
            val rates = mutableMapOf<String, Long>()
            val rObj = obj.optJSONObject("subjectRates")
            if (rObj != null) {
                val keys = rObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    rates[k] = rObj.optLong(k, 0L)
                }
            }
            IncomeSettings(
                defaultRate = obj.optLong("defaultRate", 0L),
                taxRate = obj.optDouble("taxRate", 0.0),
                subjectRates = rates
            )
        }.getOrDefault(IncomeSettings())
    }

    fun saveIncomeSettings(settings: IncomeSettings) {
        val rObj = JSONObject()
        settings.subjectRates.forEach { (k, v) -> rObj.put(k, v) }
        val obj = JSONObject().apply {
            put("defaultRate", settings.defaultRate)
            put("taxRate", settings.taxRate)
            put("subjectRates", rObj)
        }
        prefs.edit().putString(KEY_INCOME, obj.toString()).apply()
    }

    fun loadReminderSettings(): ReminderSettings {
        return ReminderSettings(
            enabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
            minutesBefore = prefs.getInt(KEY_REMINDER_MINUTES, 60)
        )
    }

    fun saveReminderSettings(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, settings.enabled)
            .putInt(KEY_REMINDER_MINUTES, settings.minutesBefore)
            .apply()
    }

    fun loadThemeMode(): ThemeMode {
        return ThemeMode.fromWire(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.wireValue))
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.wireValue).apply()
    }

    fun loadDynamicColorEnabled(): Boolean {
        return prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
    }

    fun saveDynamicColorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    companion object {
        private const val KEY_SCHEDULES = "schedules_json"
        private const val KEY_SCHOOL = "school_settings_json"
        private const val KEY_INCOME = "income_settings_json"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_MINUTES = "reminder_minutes_before"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color_enabled"
    }
}
