package vn.personal.coithi.data

import android.content.Context
import android.provider.CalendarContract
import java.util.Calendar

data class SystemCalendarEvent(
    val id: Long,
    val title: String,
    val location: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long
)

object CalendarSyncHelper {

    fun readSystemCalendarEvents(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SystemCalendarEvent> {
        val minStart = nowMillis - 7L * 86_400_000L
        val maxStart = nowMillis + 90L * 86_400_000L

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND
        )
        val selection = "(${CalendarContract.Events.DTSTART} >= ?) AND (${CalendarContract.Events.DTSTART} <= ?) AND (${CalendarContract.Events.DELETED} != 1)"
        val selectionArgs = arrayOf(minStart.toString(), maxStart.toString())

        val events = mutableListOf<SystemCalendarEvent>()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${CalendarContract.Events.DTSTART} ASC"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndex(CalendarContract.Events._ID)
            val idxTitle = cursor.getColumnIndex(CalendarContract.Events.TITLE)
            val idxLoc = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
            val idxDesc = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
            val idxStart = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
            val idxEnd = cursor.getColumnIndex(CalendarContract.Events.DTEND)

            while (cursor.moveToNext()) {
                val id = if (idxId >= 0) cursor.getLong(idxId) else 0L
                val title = if (idxTitle >= 0) cursor.getString(idxTitle).orEmpty().trim() else ""
                val loc = if (idxLoc >= 0) cursor.getString(idxLoc).orEmpty().trim() else ""
                val desc = if (idxDesc >= 0) cursor.getString(idxDesc).orEmpty().trim() else ""
                val dtStart = if (idxStart >= 0) cursor.getLong(idxStart) else 0L
                val dtEnd = if (idxEnd >= 0) cursor.getLong(idxEnd) else dtStart
                if (title.isNotEmpty() && dtStart > 0L) {
                    events += SystemCalendarEvent(
                        id = id,
                        title = title,
                        location = loc,
                        description = desc,
                        startMillis = dtStart,
                        endMillis = dtEnd
                    )
                }
            }
        }
        return events
    }

    fun matchCalendarEvents(
        events: List<SystemCalendarEvent>,
        existing: List<ScheduleItem>,
        timeMap: Map<Int, PeriodTimeSlot>
    ): List<OneUniSyncCandidate> {
        val candidates = mutableListOf<OneUniSyncCandidate>()
        for (ev in events) {
            val evDay = ScheduleCalculator.normalizeDateToLocalMidnight(ev.startMillis)
            val normTitle = ScheduleCalculator.normalizeVietnamese(ev.title)
            val normDesc = ScheduleCalculator.normalizeVietnamese(ev.description)
            val cleanTitle = ev.title
                .replace(Regex("""^(?:Coi\s*thi|L[ịi]ch\s*coi\s*thi|Gi[aá]m\s*th[ịi]|G[aá]c\s*thi)\s*[:\-–]\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
            val normCleanTitle = ScheduleCalculator.normalizeVietnamese(cleanTitle)

            val matched = existing.firstOrNull { item ->
                if (ScheduleCalculator.normalizeDateToLocalMidnight(item.examDateMillis) != evDay) {
                    return@firstOrNull false
                }
                val normItemSubj = ScheduleCalculator.normalizeVietnamese(item.subject)
                val subjectMatch = normCleanTitle.contains(normItemSubj) ||
                    normItemSubj.contains(normCleanTitle) ||
                    normTitle.contains(normItemSubj)
                val itemStartMs = ScheduleCalculator.startDateTimeMillis(item, timeMap)
                val nearStartTime = kotlin.math.abs(itemStartMs - ev.startMillis) <= 45 * 60_000L
                subjectMatch || nearStartTime
            }

            if (matched != null && ev.location.isNotBlank()) {
                val roomText = if (ev.location.startsWith("Phòng", ignoreCase = true)) {
                    ev.location
                } else {
                    "Phòng ${ev.location}"
                }
                if (!matched.note.contains(ev.location, ignoreCase = true)) {
                    val merged = if (matched.note.isBlank()) roomText else "$roomText • ${matched.note}"
                    candidates += OneUniSyncCandidate(
                        key = "cal_${ev.id}_${matched.id}",
                        targetScheduleId = matched.id,
                        existingNote = matched.note,
                        subject = matched.subject,
                        examDateMillis = matched.examDateMillis,
                        startPeriod = matched.startPeriod,
                        endPeriod = matched.endPeriod,
                        proposedNote = merged,
                        sourceLabel = "Lịch điện thoại",
                        selected = true
                    )
                }
            } else if (
                matched == null &&
                listOf("coi thi", "giam thi", "gac thi").any { kw ->
                    normTitle.contains(kw) || normDesc.contains(kw)
                }
            ) {
                val (sP, eP) = inferPeriodBoundsFromMillis(ev.startMillis, ev.endMillis, timeMap)
                val roomText = ev.location.takeIf { it.isNotBlank() }?.let {
                    if (it.startsWith("Phòng", ignoreCase = true)) it else "Phòng $it"
                }.orEmpty()
                candidates += OneUniSyncCandidate(
                    key = "cal_new_${ev.id}",
                    targetScheduleId = null,
                    existingNote = "",
                    subject = cleanTitle.ifEmpty { ev.title },
                    examDateMillis = evDay,
                    startPeriod = sP,
                    endPeriod = eP,
                    proposedNote = roomText,
                    sourceLabel = "Lịch điện thoại",
                    selected = true
                )
            }
        }
        return candidates
    }

    private fun inferPeriodBoundsFromMillis(
        startMillis: Long,
        endMillis: Long,
        timeMap: Map<Int, PeriodTimeSlot>
    ): Pair<Int, Int> {
        val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val startMin = startCal.get(Calendar.HOUR_OF_DAY) * 60 + startCal.get(Calendar.MINUTE)
        val endCal = Calendar.getInstance().apply { timeInMillis = maxOf(endMillis, startMillis + 45 * 60_000L) }
        val endMin = endCal.get(Calendar.HOUR_OF_DAY) * 60 + endCal.get(Calendar.MINUTE)

        fun parseHm(hm: String): Int {
            val parts = hm.split(":")
            return (parts.getOrNull(0)?.toIntOrNull() ?: 7) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
        }

        val startPeriod = timeMap.entries.minByOrNull { (_, slot) ->
            kotlin.math.abs(parseHm(slot.start) - startMin)
        }?.key ?: 1

        val endPeriod = timeMap.entries
            .filter { (p, _) -> p >= startPeriod }
            .minByOrNull { (_, slot) -> kotlin.math.abs(parseHm(slot.end) - endMin) }
            ?.key ?: startPeriod

        return startPeriod to maxOf(startPeriod, endPeriod)
    }
}
