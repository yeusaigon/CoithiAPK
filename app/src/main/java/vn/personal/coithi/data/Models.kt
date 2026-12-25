package vn.personal.coithi.data

enum class ExamType(val wireValue: String) {
    STANDARD("standard"),
    SESSION("session");

    companion object {
        fun fromWire(raw: String?): ExamType =
            if (raw == SESSION.wireValue) SESSION else STANDARD
    }
}

enum class ThemeMode(val wireValue: String, val label: String) {
    SYSTEM("system", "Theo hệ thống"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối (OLED)");

    companion object {
        fun fromWire(raw: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == raw } ?: SYSTEM
    }
}

enum class ScheduleFilter(val label: String) {
    ALL("Tất cả"),
    WEEK("Tuần này"),
    MONTH("Tháng này")
}

enum class CountdownUrgency {
    NORMAL,
    URGENT,
    ONGOING
}

data class CountdownState(
    val text: String,
    val urgency: CountdownUrgency
)

data class ScheduleItem(
    val id: String,
    val subject: String,
    val examDateMillis: Long,
    val startPeriod: Int = 1,
    val endPeriod: Int = 2,
    val note: String = "",
    val type: ExamType = ExamType.STANDARD,
    val examSession: String = "",
    val isPriority: Boolean = false
)

data class PeriodTimeSlot(
    val start: String,
    val end: String
)

data class SchoolSettings(
    val school: String = "iuh",
    val customMap: Map<Int, PeriodTimeSlot> = emptyMap()
)

data class IncomeSettings(
    val defaultRate: Long = 0L,
    val taxRate: Double = 0.0,
    val subjectRates: Map<String, Long> = emptyMap()
)

data class ReminderSettings(
    val enabled: Boolean = true,
    val minutesBefore: Int = 60
)

data class MonthlyStat(
    val year: Int,
    val month: Int,
    val monthLabel: String,
    val sessions: Int,
    val periods: Int
)

data class IncomeBreakdownItem(
    val subject: String,
    val quantity: Int,
    val unitLabel: String,
    val isSession: Boolean,
    val rate: Long,
    val total: Long,
    val isSpecific: Boolean,
    val dates: List<String>
)

data class IncomeSummary(
    val totalUnits: Int,
    val grossIncome: Long,
    val taxRate: Double,
    val taxAmount: Long,
    val netIncome: Long,
    val breakdown: List<IncomeBreakdownItem>
)

data class TkbRow(
    val session: String,
    val periodLabel: String,
    val timeLabel: String,
    val subLabel: String = "",
    val isBreak: Boolean = false
)

object TkbDefaults {
    val defaultSubjects = listOf(
        "Toán cao cấp",
        "Tư tưởng Hồ Chí Minh",
        "Đường lối cách mạng của ĐCSVN"
    )

    val iuhTimeMap: Map<Int, PeriodTimeSlot> = mapOf(
        1 to PeriodTimeSlot("06:30", "07:20"),
        2 to PeriodTimeSlot("07:20", "08:10"),
        3 to PeriodTimeSlot("08:10", "09:00"),
        4 to PeriodTimeSlot("09:10", "10:00"),
        5 to PeriodTimeSlot("10:00", "10:50"),
        6 to PeriodTimeSlot("10:50", "11:40"),
        7 to PeriodTimeSlot("12:30", "13:20"),
        8 to PeriodTimeSlot("13:20", "14:10"),
        9 to PeriodTimeSlot("14:10", "15:00"),
        10 to PeriodTimeSlot("15:10", "16:00"),
        11 to PeriodTimeSlot("16:00", "16:50"),
        12 to PeriodTimeSlot("16:50", "17:40"),
        13 to PeriodTimeSlot("18:00", "18:50"),
        14 to PeriodTimeSlot("18:50", "19:40"),
        15 to PeriodTimeSlot("19:50", "20:40"),
        16 to PeriodTimeSlot("20:40", "21:30")
    )

    val studyRows: List<TkbRow> = listOf(
        TkbRow("Sáng", "Tiết 1", "06:30 – 07:20"),
        TkbRow("Sáng", "Tiết 2", "07:20 – 08:10"),
        TkbRow("Sáng", "Tiết 3", "08:10 – 09:00"),
        TkbRow("Sáng", "Giải lao 10 phút", "", isBreak = true),
        TkbRow("Sáng", "Tiết 4", "09:10 – 10:00"),
        TkbRow("Sáng", "Tiết 5", "10:00 – 10:50"),
        TkbRow("Sáng", "Tiết 6", "10:50 – 11:40"),
        TkbRow("Chiều", "Tiết 7", "12:30 – 13:20"),
        TkbRow("Chiều", "Tiết 8", "13:20 – 14:10"),
        TkbRow("Chiều", "Tiết 9", "14:10 – 15:00"),
        TkbRow("Chiều", "Giải lao 10 phút", "", isBreak = true),
        TkbRow("Chiều", "Tiết 10", "15:10 – 16:00"),
        TkbRow("Chiều", "Tiết 11", "16:00 – 16:50"),
        TkbRow("Chiều", "Tiết 12", "16:50 – 17:40"),
        TkbRow("Tối", "Tiết 13", "18:00 – 18:50"),
        TkbRow("Tối", "Tiết 14", "18:50 – 19:40"),
        TkbRow("Tối", "Giải lao 10 phút", "", isBreak = true),
        TkbRow("Tối", "Tiết 15", "19:50 – 20:40"),
        TkbRow("Tối", "Tiết 16", "20:40 – 21:30")
    )

    val exam60Rows: List<TkbRow> = listOf(
        TkbRow("Sáng", "Tiết 1 - 2", "06:30", "Ca 1 • Giờ phát đề"),
        TkbRow("Sáng", "Tiết 3 - 4", "08:20", "Ca 2 • Giờ phát đề"),
        TkbRow("Sáng", "Tiết 5 - 6", "10:10", "Ca 3 • Giờ phát đề"),
        TkbRow("Chiều", "Tiết 7 - 8", "12:30", "Ca 4 • Giờ phát đề"),
        TkbRow("Chiều", "Tiết 9 - 10", "14:20", "Ca 5 • Giờ phát đề"),
        TkbRow("Chiều", "Tiết 11 - 12", "16:10", "Ca 6 • Giờ phát đề"),
        TkbRow("Tối", "Tiết 13 - 14", "18:00", "Ca 7 • Giờ phát đề"),
        TkbRow("Tối", "Tiết 15 - 16", "19:50", "Ca 8 • Giờ phát đề")
    )

    val exam90Rows: List<TkbRow> = listOf(
        TkbRow("Sáng", "Tiết 1 - 3", "06:30", "Ca 1 • Giờ phát đề"),
        TkbRow("Sáng", "Tiết 4 - 6", "09:10", "Ca 2 • Giờ phát đề"),
        TkbRow("Chiều", "Tiết 6 - 8", "12:30", "Ca 3 • Giờ phát đề"),
        TkbRow("Chiều", "Tiết 9 - 12", "15:10", "Ca 4 • Giờ phát đề"),
        TkbRow("Tối", "Tiết 13 - 15", "18:00", "Ca 5 • Giờ phát đề")
    )
}
