package vn.personal.coithi.data

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class ParsedBackup(
    val schedules: List<ScheduleItem>,
    val schoolSettings: SchoolSettings?,
    val incomeSettings: IncomeSettings?
)

object BackupAndExportHelper {

    fun exportBackupJson(
        schedules: List<ScheduleItem>,
        schoolSettings: SchoolSettings,
        incomeSettings: IncomeSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val schedulesArr = JSONArray()
        for (s in schedules) {
            schedulesArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("subject", s.subject)
                    put("examDate", isoFormatter.format(Date(s.examDateMillis)))
                    put("startPeriod", s.startPeriod)
                    put("endPeriod", s.endPeriod)
                    put("note", s.note)
                    put("type", s.type.wireValue)
                    if (s.examSession.isNotBlank()) put("examSession", s.examSession)
                    put("isPriority", s.isPriority)
                }
            )
        }

        val schoolObj = JSONObject().apply {
            put("school", schoolSettings.school)
            if (schoolSettings.customMap.isNotEmpty()) {
                val customObj = JSONObject()
                schoolSettings.customMap.forEach { (period, slot) ->
                    customObj.put(
                        period.toString(),
                        JSONObject().apply {
                            put("start", slot.start)
                            put("end", slot.end)
                        }
                    )
                }
                put("customMap", customObj)
            }
        }

        val ratesObj = JSONObject()
        incomeSettings.subjectRates.forEach { (subj, rate) ->
            ratesObj.put(subj, rate)
        }
        val incomeObj = JSONObject().apply {
            put("defaultRate", incomeSettings.defaultRate)
            put("taxRate", incomeSettings.taxRate)
            put("subjectRates", ratesObj)
        }

        return JSONObject().apply {
            put("version", 1)
            put("timestamp", isoFormatter.format(Date(nowMillis)))
            put("schedules", schedulesArr)
            put(
                "settings",
                JSONObject().apply {
                    put("income", incomeObj)
                    put("school", schoolObj)
                }
            )
        }.toString(2)
    }

    fun parseBackupJson(jsonText: String): ParsedBackup? {
        return runCatching {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("schedules") ?: return@runCatching null
            val list = mutableListOf<ScheduleItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val subject = obj.optString("subject").trim()
                if (subject.isEmpty()) continue
                val examMillis = parseFlexibleDateMillis(obj.opt("examDate"))
                val startP = obj.optInt("startPeriod", 1).coerceIn(1, 16)
                val endP = obj.optInt("endPeriod", startP).coerceIn(startP, 16)
                val note = obj.optString("note").ifBlank { obj.optString("notes") }
                val type = ExamType.fromWire(obj.optString("type"))
                val examSession = obj.optString("examSession")
                val isPriority = obj.optBoolean("isPriority", type == ExamType.SESSION)
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                list.add(
                    ScheduleItem(
                        id = id,
                        subject = subject,
                        examDateMillis = ScheduleCalculator.normalizeDateToLocalMidnight(examMillis),
                        startPeriod = startP,
                        endPeriod = endP,
                        note = note,
                        type = type,
                        examSession = examSession,
                        isPriority = isPriority
                    )
                )
            }

            val settingsObj = root.optJSONObject("settings")
            val schoolObj = settingsObj?.optJSONObject("school")
            val schoolSettings = schoolObj?.let { s ->
                val customMap = mutableMapOf<Int, PeriodTimeSlot>()
                val cObj = s.optJSONObject("customMap")
                if (cObj != null) {
                    val keys = cObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val p = k.toIntOrNull() ?: continue
                        val slot = cObj.optJSONObject(k) ?: continue
                        customMap[p] = PeriodTimeSlot(
                            start = slot.optString("start"),
                            end = slot.optString("end")
                        )
                    }
                }
                SchoolSettings(
                    school = s.optString("school", "iuh").ifBlank { "iuh" },
                    customMap = customMap
                )
            }

            val incomeObj = settingsObj?.optJSONObject("income")
            val incomeSettings = incomeObj?.let { inc ->
                val rates = mutableMapOf<String, Long>()
                val rObj = inc.optJSONObject("subjectRates")
                if (rObj != null) {
                    val keys = rObj.keys()
                    while (keys.hasNext()) {
                        val subj = keys.next()
                        rates[subj] = rObj.optLong(subj, 0L)
                    }
                }
                IncomeSettings(
                    defaultRate = inc.optLong("defaultRate", 0L),
                    taxRate = inc.optDouble("taxRate", 0.0),
                    subjectRates = rates
                )
            }

            ParsedBackup(
                schedules = list,
                schoolSettings = schoolSettings,
                incomeSettings = incomeSettings
            )
        }.getOrNull()
    }

    internal fun parseFlexibleDateMillis(raw: Any?): Long {
        val now = System.currentTimeMillis()
        if (raw == null) return now
        return when (raw) {
            is Number -> raw.toLong()
            is JSONObject -> {
                val sec = raw.optLong("seconds", raw.optLong("_seconds", -1L))
                if (sec > 0) sec * 1000L else now
            }
            is String -> {
                val trimmed = raw.trim()
                runCatching { Instant.parse(trimmed).toEpochMilli() }
                    .recoverCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
                    .recoverCatching {
                        val iso = Regex("""(\d{4})[/-](\d{1,2})[/-](\d{1,2})""").find(trimmed)
                        if (iso != null) {
                            val y = iso.groupValues[1].toInt()
                            val m = iso.groupValues[2].toInt()
                            val d = iso.groupValues[3].toInt()
                            return@recoverCatching Calendar.getInstance().apply {
                                set(y, m - 1, d, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        }
                        val match = Regex("""(\d{1,2})[/-](\d{1,2})[/-](\d{4})""").find(trimmed)
                        if (match != null) {
                            val d = match.groupValues[1].toInt()
                            val m = match.groupValues[2].toInt()
                            val y = match.groupValues[3].toInt()
                            Calendar.getInstance().apply {
                                set(y, m - 1, d, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        } else {
                            trimmed.toLongOrNull() ?: now
                        }
                    }
                    .getOrDefault(now)
            }
            else -> now
        }
    }

    fun buildGoogleCalendarUrl(
        schedule: ScheduleItem,
        timeMap: Map<Int, PeriodTimeSlot>
    ): String {
        val startMs = ScheduleCalculator.startDateTimeMillis(schedule, timeMap)
        val endMs = ScheduleCalculator.endDateTimeMillis(schedule, timeMap)
        val startDt = formatUtcIcs(startMs)
        val endDt = formatUtcIcs(endMs)
        val details = "Ghi chú: ${schedule.note.ifBlank { "Không có" }}"
        return "https://www.google.com/calendar/render?action=TEMPLATE" +
            "&text=${Uri.encode("Coi thi: ${schedule.subject}")}" +
            "&dates=${Uri.encode("$startDt/$endDt")}" +
            "&details=${Uri.encode(details)}"
    }

    fun generateIcsContent(
        schedules: List<ScheduleItem>,
        timeMap: Map<Int, PeriodTimeSlot>,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val dtStamp = formatUtcIcs(nowMillis)
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//SotayCoiThi//VN\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")
        sb.append("METHOD:PUBLISH\r\n")

        for (s in schedules) {
            val startMs = ScheduleCalculator.startDateTimeMillis(s, timeMap)
            val endMs = ScheduleCalculator.endDateTimeMillis(s, timeMap)
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:${s.id}@coithi.app\r\n")
            sb.append("DTSTAMP:$dtStamp\r\n")
            sb.append("DTSTART:${formatUtcIcs(startMs)}\r\n")
            sb.append("DTEND:${formatUtcIcs(endMs)}\r\n")
            sb.append("SUMMARY:Coi thi: ${escapeIcs(s.subject)}\r\n")
            sb.append("DESCRIPTION:${escapeIcs(s.note)}\r\n")
            sb.append("END:VEVENT\r\n")
        }

        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    private fun formatUtcIcs(millis: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    private fun escapeIcs(text: String): String {
        return text
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")
    }
}
