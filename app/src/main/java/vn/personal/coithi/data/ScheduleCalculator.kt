package vn.personal.coithi.data

import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object ScheduleCalculator {

    private val viLocale = Locale("vi", "VN")

    fun activeTimeMap(settings: SchoolSettings): Map<Int, PeriodTimeSlot> {
        if (settings.school != "custom") return TkbDefaults.iuhTimeMap
        val merged = TkbDefaults.iuhTimeMap.toMutableMap()
        settings.customMap.forEach { (period, slot) ->
            if (slot.start.isNotBlank() && slot.end.isNotBlank()) {
                merged[period] = slot
            }
        }
        return merged
    }

    fun normalizeDateToLocalMidnight(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun startTimeString(schedule: ScheduleItem, timeMap: Map<Int, PeriodTimeSlot>): String {
        if (schedule.type == ExamType.SESSION && schedule.examSession.isNotBlank()) {
            return when {
                schedule.examSession.contains("Sáng", ignoreCase = true) -> "07:00"
                schedule.examSession.contains("Chiều", ignoreCase = true) -> "13:00"
                else -> "18:00"
            }
        }
        return timeMap[schedule.startPeriod]?.start ?: "07:00"
    }

    fun endTimeString(schedule: ScheduleItem, timeMap: Map<Int, PeriodTimeSlot>): String? {
        if (schedule.type == ExamType.SESSION && schedule.examSession.isNotBlank()) {
            return when {
                schedule.examSession.contains("Tối", ignoreCase = true) -> "21:00"
                schedule.examSession.contains("Chiều", ignoreCase = true) -> "17:00"
                else -> "11:00"
            }
        }
        return timeMap[schedule.endPeriod]?.end
    }

    fun startDateTimeMillis(schedule: ScheduleItem, timeMap: Map<Int, PeriodTimeSlot>): Long {
        val startStr = startTimeString(schedule, timeMap)
        return combineDateAndHm(schedule.examDateMillis, startStr, defaultHour = 7, defaultMinute = 0)
    }

    fun endDateTimeMillis(schedule: ScheduleItem, timeMap: Map<Int, PeriodTimeSlot>): Long {
        val endStr = endTimeString(schedule, timeMap)
        if (endStr.isNullOrBlank()) {
            return Calendar.getInstance().apply {
                timeInMillis = schedule.examDateMillis
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        return combineDateAndHm(schedule.examDateMillis, endStr, defaultHour = 23, defaultMinute = 59)
    }

    private fun combineDateAndHm(dateMillis: Long, hm: String, defaultHour: Int, defaultMinute: Int): Long {
        val parts = hm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: defaultHour
        val m = parts.getOrNull(1)?.toIntOrNull() ?: defaultMinute
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun convertPeriodToTime(startPeriod: Int, endPeriod: Int, timeMap: Map<Int, PeriodTimeSlot>): String {
        val s = timeMap[startPeriod]?.start
        val e = timeMap[endPeriod]?.end
        return if (!s.isNullOrBlank() && !e.isNullOrBlank()) {
            "$s - $e"
        } else {
            "Tiết $startPeriod - $endPeriod"
        }
    }

    fun formatScheduleTimeLine(schedule: ScheduleItem, timeMap: Map<Int, PeriodTimeSlot>): String {
        return if (schedule.type == ExamType.SESSION && schedule.examSession.isNotBlank()) {
            "Buổi ${schedule.examSession}"
        } else {
            "Tiết ${schedule.startPeriod} - ${schedule.endPeriod} (${convertPeriodToTime(schedule.startPeriod, schedule.endPeriod, timeMap)})"
        }
    }

    fun resolveSessionsToPeriodBounds(sessions: Collection<String>): Pair<Int, Int> {
        var minStart = 16
        var maxEnd = 1
        if (sessions.any { it.contains("Sáng", ignoreCase = true) }) {
            minStart = minOf(minStart, 1)
            maxEnd = maxOf(maxEnd, 5)
        }
        if (sessions.any { it.contains("Chiều", ignoreCase = true) }) {
            minStart = minOf(minStart, 7)
            maxEnd = maxOf(maxEnd, 11)
        }
        if (sessions.any { it.contains("Tối", ignoreCase = true) }) {
            minStart = minOf(minStart, 13)
            maxEnd = maxOf(maxEnd, 16)
        }
        return if (minStart <= maxEnd) minStart to maxEnd else 1 to 5
    }

    fun computeCountdown(
        schedule: ScheduleItem?,
        nowMillis: Long,
        timeMap: Map<Int, PeriodTimeSlot>
    ): CountdownState {
        if (schedule == null) return CountdownState("-", CountdownUrgency.NORMAL)
        val startMs = startDateTimeMillis(schedule, timeMap)
        val endMs = endDateTimeMillis(schedule, timeMap)
        if (nowMillis in startMs..endMs) {
            return CountdownState("Đang diễn ra", CountdownUrgency.ONGOING)
        }
        val diff = startMs - nowMillis
        if (diff <= 0) {
            return CountdownState("Đã kết thúc", CountdownUrgency.NORMAL)
        }
        val days = diff / 86_400_000L
        val hours = (diff % 86_400_000L) / 3_600_000L
        val minutes = (diff % 3_600_000L) / 60_000L
        val text = if (days > 0) "${days}d ${hours}h ${minutes}m" else "${hours}h ${minutes}m"
        val urgency = if (diff <= 2 * 3_600_000L) CountdownUrgency.URGENT else CountdownUrgency.NORMAL
        return CountdownState(text, urgency)
    }

    fun upcomingSchedules(
        schedules: List<ScheduleItem>,
        nowMillis: Long,
        timeMap: Map<Int, PeriodTimeSlot>
    ): List<ScheduleItem> {
        return schedules
            .filter { endDateTimeMillis(it, timeMap) >= nowMillis }
            .sortedWith(compareBy<ScheduleItem> { normalizeDateToLocalMidnight(it.examDateMillis) }.thenBy { it.startPeriod })
    }

    fun filterUpcoming(
        upcoming: List<ScheduleItem>,
        filter: ScheduleFilter,
        nowMillis: Long
    ): List<ScheduleItem> {
        if (filter == ScheduleFilter.ALL) return upcoming
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return upcoming.filter { item ->
            val itemCal = Calendar.getInstance().apply { timeInMillis = item.examDateMillis }
            when (filter) {
                ScheduleFilter.MONTH -> {
                    itemCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                        itemCal.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
                }
                ScheduleFilter.WEEK -> {
                    val monday = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        val day = get(Calendar.DAY_OF_WEEK)
                        val diffToMonday = if (day == Calendar.SUNDAY) -6 else Calendar.MONDAY - day
                        add(Calendar.DAY_OF_MONTH, diffToMonday)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val sunday = (monday.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_MONTH, 6)
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }
                    item.examDateMillis in monday.timeInMillis..sunday.timeInMillis
                }
                ScheduleFilter.ALL -> true
            }
        }
    }

    fun pastSchedules(
        schedules: List<ScheduleItem>,
        nowMillis: Long,
        timeMap: Map<Int, PeriodTimeSlot>
    ): List<ScheduleItem> {
        return schedules
            .filter { endDateTimeMillis(it, timeMap) < nowMillis }
            .sortedWith(compareByDescending<ScheduleItem> { normalizeDateToLocalMidnight(it.examDateMillis) }.thenByDescending { it.startPeriod })
    }

    fun monthKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0]
        val month = parts[1].toIntOrNull() ?: return monthKey
        return "Tháng $month/$year"
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", viLocale).format(Date(millis))
    }

    fun dayBadge(millis: Long): Triple<String, String, Boolean> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val label = when (dow) {
            Calendar.SUNDAY -> "CN"
            Calendar.SATURDAY -> "T7"
            Calendar.MONDAY -> "T2"
            Calendar.TUESDAY -> "T3"
            Calendar.WEDNESDAY -> "T4"
            Calendar.THURSDAY -> "T5"
            else -> "T6"
        }
        val isWeekend = dow == Calendar.SUNDAY || dow == Calendar.SATURDAY
        return Triple(dayNum, label, isWeekend)
    }

    fun computeSixMonthStats(
        schedules: List<ScheduleItem>,
        nowMillis: Long,
        timeMap: Map<Int, PeriodTimeSlot>
    ): List<MonthlyStat> {
        val past = pastSchedules(schedules, nowMillis, timeMap)
        val result = mutableListOf<MonthlyStat>()
        for (i in 5 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -i)
            }
            val targetYear = cal.get(Calendar.YEAR)
            val targetMonth = cal.get(Calendar.MONTH) + 1
            val inMonth = past.filter { s ->
                val sc = Calendar.getInstance().apply { timeInMillis = s.examDateMillis }
                sc.get(Calendar.YEAR) == targetYear && (sc.get(Calendar.MONTH) + 1) == targetMonth
            }
            val sessions = inMonth.sumOf { s ->
                if (s.type == ExamType.SESSION && s.examSession.isNotBlank()) {
                    s.examSession.split(",").count { it.isNotBlank() }.coerceAtLeast(1)
                } else {
                    1
                }
            }
            val periods = inMonth.sumOf { s -> (s.endPeriod - s.startPeriod + 1).coerceAtLeast(1) }
            result.add(
                MonthlyStat(
                    year = targetYear,
                    month = targetMonth,
                    monthLabel = "Tháng $targetMonth/$targetYear",
                    sessions = sessions,
                    periods = periods
                )
            )
        }
        return result
    }

    fun computeIncomeSummary(
        schedules: List<ScheduleItem>,
        selectedMonthKey: String,
        settings: IncomeSettings
    ): IncomeSummary {
        val filtered = if (selectedMonthKey == "all") {
            schedules
        } else {
            schedules.filter { monthKey(it.examDateMillis) == selectedMonthKey }
        }.sortedBy { it.examDateMillis }

        var totalUnits = 0
        var grossIncome = 0L

        data class Acc(
            val subjectName: String,
            var quantity: Int = 0,
            var total: Long = 0L,
            val rate: Long,
            val isSpecific: Boolean,
            val isSession: Boolean,
            val dates: LinkedHashSet<String> = linkedSetOf()
        )

        val map = linkedMapOf<String, Acc>()
        for (s in filtered) {
            val isSpecific = settings.subjectRates.containsKey(s.subject)
            val rate = if (isSpecific) settings.subjectRates[s.subject] ?: settings.defaultRate else settings.defaultRate
            val isSession = s.type == ExamType.SESSION || s.isPriority
            val qty = if (isSession) {
                if (s.examSession.isNotBlank()) s.examSession.split(",").count { it.isNotBlank() }.coerceAtLeast(1) else 1
            } else {
                (s.endPeriod - s.startPeriod + 1).coerceAtLeast(1)
            }
            totalUnits += qty
            val amount = qty * rate
            grossIncome += amount
            val dateStr = formatShortDate(s.examDateMillis)

            val key = "${s.subject}|$isSession"
            val acc = map.getOrPut(key) {
                Acc(subjectName = s.subject, rate = rate, isSpecific = isSpecific, isSession = isSession)
            }
            acc.quantity += qty
            acc.total += amount
            acc.dates.add(dateStr)
        }

        val taxAmount = (grossIncome * (settings.taxRate / 100.0)).roundToLong()
        val netIncome = grossIncome - taxAmount

        val breakdown = map.values.map { acc ->
            IncomeBreakdownItem(
                subject = acc.subjectName,
                quantity = acc.quantity,
                unitLabel = if (acc.isSession) "Buổi" else "Tiết",
                isSession = acc.isSession,
                rate = acc.rate,
                total = acc.total,
                isSpecific = acc.isSpecific,
                dates = acc.dates.toList()
            )
        }

        return IncomeSummary(
            totalUnits = totalUnits,
            grossIncome = grossIncome,
            taxRate = settings.taxRate,
            taxAmount = taxAmount,
            netIncome = netIncome,
            breakdown = breakdown
        )
    }

    fun formatVnd(amount: Long): String {
        return NumberFormat.getInstance(viLocale).format(amount)
    }

    fun normalizeVietnamese(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.US)
            .trim()
    }

    data class ScheduleDayInsight(
        val sameDayCount: Int,
        val shiftIndex: Int,
        val hasConflict: Boolean,
        val conflictSubject: String? = null
    )

    fun computeDayInsights(schedules: List<ScheduleItem>): Map<String, ScheduleDayInsight> {
        if (schedules.isEmpty()) return emptyMap()
        val byDay = schedules.groupBy { normalizeDateToLocalMidnight(it.examDateMillis) }
        val result = HashMap<String, ScheduleDayInsight>(schedules.size)
        byDay.values.forEach { dayList ->
            val sorted = dayList.sortedBy { it.startPeriod }
            val count = sorted.size
            sorted.forEachIndexed { idx, item ->
                val overlapped = sorted.firstOrNull { other ->
                    other.id != item.id &&
                        item.startPeriod <= other.endPeriod &&
                        other.startPeriod <= item.endPeriod
                }
                result[item.id] = ScheduleDayInsight(
                    sameDayCount = count,
                    shiftIndex = idx + 1,
                    hasConflict = overlapped != null,
                    conflictSubject = overlapped?.subject
                )
            }
        }
        return result
    }

    fun filterSchedulesByQuery(
        schedules: List<ScheduleItem>,
        rawQuery: String
    ): List<ScheduleItem> {
        val q = normalizeVietnamese(rawQuery)
        if (q.isEmpty()) return schedules
        return schedules.filter { item ->
            normalizeVietnamese(item.subject).contains(q) ||
                normalizeVietnamese(item.note).contains(q) ||
                normalizeVietnamese(item.examSession).contains(q) ||
                formatShortDate(item.examDateMillis).contains(q)
        }
    }

    fun formatShareSummary(
        schedule: ScheduleItem,
        timeMap: Map<Int, PeriodTimeSlot>
    ): String {
        val dateStr = formatShortDate(schedule.examDateMillis)
        val timeLine = formatScheduleTimeLine(schedule, timeMap)
        val notePart = schedule.note.trim().takeIf { it.isNotEmpty() }?.let { " | $it" }.orEmpty()
        return "Coi thi: ${schedule.subject} | $dateStr | $timeLine$notePart"
    }

    fun extractRoomSuggestions(schedules: List<ScheduleItem>): List<String> {
        return schedules
            .map { it.note.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
    }
}
