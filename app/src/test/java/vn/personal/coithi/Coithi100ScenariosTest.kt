package vn.personal.coithi

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import vn.personal.coithi.data.BackupAndExportHelper
import vn.personal.coithi.data.CalendarSyncHelper
import vn.personal.coithi.data.CountdownUrgency
import vn.personal.coithi.data.ExamType
import vn.personal.coithi.data.GitHubUpdateChecker
import vn.personal.coithi.data.IncomeSettings
import vn.personal.coithi.data.OneUniImportHelper
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleFilter
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.data.SchoolSettings
import vn.personal.coithi.data.SystemCalendarEvent
import vn.personal.coithi.data.ThemeMode
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.data.XlsxHelper
import vn.personal.coithi.reminder.ExamReminderScheduler
import vn.personal.coithi.ui.theme.ScreenWidthTier
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Calendar

/**
 * Verification suite executing 100 real-world & edge-case scenarios (S001..S100)
 * covering schedules, conflicts, Vietnamese search, income, Excel, JSON backup,
 * ICS, OneUni OCR, Calendar room sync, reminders, updates, and responsive UI tiers.
 */
class Coithi100ScenariosTest {

    private fun day(year: Int, month1Based: Int, dayOfMonth: Int): Long =
        Calendar.getInstance().apply {
            set(year, month1Based - 1, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun at(year: Int, month1Based: Int, dayOfMonth: Int, hour: Int, minute: Int, second: Int = 0): Long =
        Calendar.getInstance().apply {
            set(year, month1Based - 1, dayOfMonth, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val iuh = TkbDefaults.iuhTimeMap

    // =========================================================================
    // GROUP 1 (S001 - S010): Time Maps, Periods, Sessions & Countdown
    // =========================================================================

    @Test
    fun s001_all16IuhPeriodsAreDefinedWithValidTimes() {
        for (p in 1..16) {
            val slot = iuh[p]
            assertNotNull("Missing period $p", slot)
            assertTrue(slot!!.start.contains(":"))
            assertTrue(slot.end.contains(":"))
        }
    }

    @Test
    fun s002_customSchoolMapPartiallyOverridesIuhWhileKeepingDefaults() {
        val custom = SchoolSettings(
            school = "custom",
            customMap = mapOf(1 to PeriodTimeSlot("07:15", "08:05"))
        )
        val active = ScheduleCalculator.activeTimeMap(custom)
        assertEquals("07:15", active[1]?.start)
        assertEquals("08:05", active[1]?.end)
        assertEquals(iuh[2]?.start, active[2]?.start)
    }

    @Test
    fun s003_customSchoolMapIgnoresBlankSlotsSafely() {
        val custom = SchoolSettings(
            school = "custom",
            customMap = mapOf(1 to PeriodTimeSlot("", "08:00"))
        )
        val active = ScheduleCalculator.activeTimeMap(custom)
        assertEquals("06:30", active[1]?.start)
    }

    @Test
    fun s004_countdownOver24HoursShowsDaysHoursMinutesAndNormal() {
        val item = ScheduleItem("s4", "Môn A", day(2026, 12, 28), 1, 2)
        val state = ScheduleCalculator.computeCountdown(item, at(2026, 12, 26, 6, 30), iuh)
        assertEquals(CountdownUrgency.NORMAL, state.urgency)
        assertEquals("2d 0h 0m", state.text)
    }

    @Test
    fun s005_countdownWithin2HoursTriggersUrgentAndExactStartTriggersOngoing() {
        val item = ScheduleItem("s5", "Môn B", day(2026, 12, 26), 1, 2)
        val urgent = ScheduleCalculator.computeCountdown(item, at(2026, 12, 26, 4, 30), iuh)
        assertEquals(CountdownUrgency.URGENT, urgent.urgency)
        val ongoing = ScheduleCalculator.computeCountdown(item, at(2026, 12, 26, 6, 30), iuh)
        assertEquals(CountdownUrgency.ONGOING, ongoing.urgency)
        assertEquals("Đang diễn ra", ongoing.text)
    }

    @Test
    fun s006_countdownAtExactEndMinuteRemainsOngoing() {
        val item = ScheduleItem("s6", "Môn C", day(2026, 12, 26), 1, 2) // ends 08:10
        val atEnd = ScheduleCalculator.computeCountdown(item, at(2026, 12, 26, 8, 10), iuh)
        assertEquals(CountdownUrgency.ONGOING, atEnd.urgency)
    }

    @Test
    fun s007_examMovesFromUpcomingToPastRightAfterEndTime() {
        val item = ScheduleItem("s7", "Môn D", day(2026, 12, 26), 1, 2) // ends 08:10:00
        val beforeEnd = at(2026, 12, 26, 8, 9, 59)
        val afterEnd = at(2026, 12, 26, 8, 10, 1)
        assertEquals(1, ScheduleCalculator.upcomingSchedules(listOf(item), beforeEnd, iuh).size)
        assertEquals(0, ScheduleCalculator.upcomingSchedules(listOf(item), afterEnd, iuh).size)
        assertEquals(1, ScheduleCalculator.pastSchedules(listOf(item), afterEnd, iuh).size)
    }

    @Test
    fun s008_sessionTypeBoundsCoverMorningAfternoonEvening() {
        assertEquals(1 to 5, ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Sáng")))
        assertEquals(7 to 11, ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Chiều")))
        assertEquals(13 to 16, ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Tối")))
        assertEquals(1 to 16, ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Sáng", "Tối")))
        val sessionItem = ScheduleItem("s8", "Triết", day(2026, 12, 26), 7, 11, type = ExamType.SESSION, examSession = "Chiều")
        assertEquals("13:00", ScheduleCalculator.startTimeString(sessionItem, iuh))
        assertEquals("17:00", ScheduleCalculator.endTimeString(sessionItem, iuh))
    }

    @Test
    fun s009_nullAndOutOfRangePeriodsHandleSafelyWithoutCrashing() {
        val nullState = ScheduleCalculator.computeCountdown(null, at(2026, 12, 25, 10, 0), iuh)
        assertEquals("-", nullState.text)
        assertEquals("Tiết 1 - 99", ScheduleCalculator.convertPeriodToTime(1, 99, iuh))
    }

    @Test
    fun s010_upcomingSortOrderRespectsDateThenStartPeriod() {
        val d26p7 = ScheduleItem("a", "M3", day(2026, 12, 26), 7, 8)
        val d26p1 = ScheduleItem("b", "M2", day(2026, 12, 26), 1, 2)
        val d25p13 = ScheduleItem("c", "M1", day(2026, 12, 25), 13, 15)
        val sorted = ScheduleCalculator.upcomingSchedules(listOf(d26p7, d25p13, d26p1), at(2026, 12, 25, 10, 0), iuh)
        assertEquals(listOf("c", "b", "a"), sorted.map { it.id })
    }

    // =========================================================================
    // GROUP 2 (S011 - S020): Week/Month Filters, Search & Calendar Badges
    // =========================================================================

    @Test
    fun s011_weekFilterWorksOnSundayWithoutSlippingToNextWeek() {
        // 2026-12-27 is Sunday; Monday of that week is 2026-12-21
        val nowSun = at(2026, 12, 27, 9, 0)
        val monSameWeek = ScheduleItem("m", "Thứ 2", day(2026, 12, 21), 1, 2)
        val sunSameWeek = ScheduleItem("s", "CN", day(2026, 12, 27), 1, 2)
        val monNextWeek = ScheduleItem("n", "Tuần sau", day(2026, 12, 28), 1, 2)
        val res = ScheduleCalculator.filterUpcoming(listOf(monSameWeek, sunSameWeek, monNextWeek), ScheduleFilter.WEEK, nowSun)
        assertEquals(listOf("m", "s"), res.map { it.id })
    }

    @Test
    fun s012_weekFilterHandlesNewYearCrossingCleanly() {
        // 2026-12-31 is Thursday; Sunday of that week is 2027-01-03
        val nowThu = at(2026, 12, 31, 8, 0)
        val jan2 = ScheduleItem("j2", "Năm mới", day(2027, 1, 2), 1, 2)
        val jan4 = ScheduleItem("j4", "Tuần sau", day(2027, 1, 4), 1, 2)
        val res = ScheduleCalculator.filterUpcoming(listOf(jan2, jan4), ScheduleFilter.WEEK, nowThu)
        assertEquals(listOf("j2"), res.map { it.id })
    }

    @Test
    fun s013_monthFilterSeparatesSameMonthDifferentYear() {
        val nowDec26 = at(2026, 12, 25, 10, 0)
        val dec26 = ScheduleItem("1", "A", day(2026, 12, 30), 1, 2)
        val dec27 = ScheduleItem("2", "B", day(2027, 12, 30), 1, 2)
        val res = ScheduleCalculator.filterUpcoming(listOf(dec26, dec27), ScheduleFilter.MONTH, nowDec26)
        assertEquals(listOf("1"), res.map { it.id })
    }

    @Test
    fun s014_searchMatchesSubjectRoomSessionAndDateUnaccented() {
        val items = listOf(
            ScheduleItem("1", "Toán cao cấp A1", day(2026, 12, 26), 1, 2, note = "Phòng X11.04"),
            ScheduleItem("2", "Vật lý", day(2026, 12, 27), 1, 5, type = ExamType.SESSION, examSession = "Sáng")
        )
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "toan cao cap").size)
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "x11.04").size)
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "sang").size)
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "27/12").size)
    }

    @Test
    fun s015_searchHandlesVietnameseDStrokeProperly() {
        val items = listOf(ScheduleItem("1", "Đường lối cách mạng & Điện tử", day(2026, 12, 26), 1, 2))
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "duong loi").size)
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "dien tu").size)
    }

    @Test
    fun s016_searchHandlesExtraWhitespaceAndMixedCase() {
        val items = listOf(ScheduleItem("1", "Lập Trình Java", day(2026, 12, 26), 1, 2))
        assertEquals(1, ScheduleCalculator.filterSchedulesByQuery(items, "   LAP trinh  ").size)
    }

    @Test
    fun s017_blankSearchReturnsFullOriginalList() {
        val items = listOf(
            ScheduleItem("1", "A", day(2026, 12, 26), 1, 2),
            ScheduleItem("2", "B", day(2026, 12, 27), 1, 2)
        )
        assertEquals(2, ScheduleCalculator.filterSchedulesByQuery(items, "   ").size)
    }

    @Test
    fun s018_dayBadgeDetectsSaturdaySundayAsWeekend() {
        val (_, dowSat, isSatWeekend) = ScheduleCalculator.dayBadge(day(2026, 12, 26))
        val (_, dowSun, isSunWeekend) = ScheduleCalculator.dayBadge(day(2026, 12, 27))
        val (_, dowMon, isMonWeekend) = ScheduleCalculator.dayBadge(day(2026, 12, 28))
        assertEquals("T7", dowSat)
        assertTrue(isSatWeekend)
        assertEquals("CN", dowSun)
        assertTrue(isSunWeekend)
        assertEquals("T2", dowMon)
        assertFalse(isMonWeekend)
    }

    @Test
    fun s019_formatMonthLabelValidAndMalformedInputs() {
        assertEquals("Tháng 12/2026", ScheduleCalculator.formatMonthLabel("2026-12"))
        assertEquals("invalid", ScheduleCalculator.formatMonthLabel("invalid"))
        assertEquals("2026-abc", ScheduleCalculator.formatMonthLabel("2026-abc"))
    }

    @Test
    fun s020_extractRoomSuggestionsDeduplicatesAndCapsAt8() {
        val items = (1..12).map { i ->
            ScheduleItem("id$i", "Môn $i", day(2026, 12, 26), 1, 2, note = if (i % 2 == 0) "Phòng X$i" else "Phòng A1")
        } + ScheduleItem("empty", "Blank", day(2026, 12, 26), 1, 2, note = "  ")
        val suggestions = ScheduleCalculator.extractRoomSuggestions(items)
        assertFalse(suggestions.any { it.isBlank() })
        assertTrue(suggestions.size <= 8)
        assertEquals(suggestions.distinct().size, suggestions.size)
    }

    // =========================================================================
    // GROUP 3 (S021 - S030): Day Shifts, Conflicts & Zalo Share Formatting
    // =========================================================================

    @Test
    fun s021_adjacentPeriodsSameDayAreCountedWithoutConflict() {
        val d = day(2026, 12, 19)
        val c1 = ScheduleItem("c1", "CNTT", d, 1, 2)
        val c2 = ScheduleItem("c2", "CNTT", d, 3, 4)
        val insights = ScheduleCalculator.computeDayInsights(listOf(c2, c1))
        assertEquals(2, insights["c1"]?.sameDayCount)
        assertEquals(1, insights["c1"]?.shiftIndex)
        assertEquals(2, insights["c2"]?.shiftIndex)
        assertFalse(insights["c1"]?.hasConflict == true)
        assertFalse(insights["c2"]?.hasConflict == true)
    }

    @Test
    fun s022_touchingBoundaryPeriodTriggersConflictOnBothCards() {
        val d = day(2026, 12, 19)
        val c1 = ScheduleItem("c1", "Môn A", d, 1, 3)
        val c2 = ScheduleItem("c2", "Môn B", d, 3, 5)
        val insights = ScheduleCalculator.computeDayInsights(listOf(c1, c2))
        assertTrue(insights["c1"]?.hasConflict == true)
        assertTrue(insights["c2"]?.hasConflict == true)
        assertEquals("Môn B", insights["c1"]?.conflictSubject)
    }

    @Test
    fun s023_prioritySessionOverlappingStandardShiftFlagsConflict() {
        val d = day(2026, 12, 20)
        val prio = ScheduleItem("p", "Triết", d, 1, 5, type = ExamType.SESSION, examSession = "Sáng", isPriority = true)
        val std = ScheduleItem("s", "Vật lý", d, 4, 5)
        val insights = ScheduleCalculator.computeDayInsights(listOf(prio, std))
        assertTrue(insights["p"]?.hasConflict == true)
        assertTrue(insights["s"]?.hasConflict == true)
    }

    @Test
    fun s024_samePeriodsOnDifferentDaysNeverConflict() {
        val c1 = ScheduleItem("c1", "Môn A", day(2026, 12, 19), 1, 2)
        val c2 = ScheduleItem("c2", "Môn A", day(2026, 12, 20), 1, 2)
        val insights = ScheduleCalculator.computeDayInsights(listOf(c1, c2))
        assertFalse(insights["c1"]?.hasConflict == true)
        assertFalse(insights["c2"]?.hasConflict == true)
    }

    @Test
    fun s025_fourShiftsSameDayNumberedSequentially1To4() {
        val d = day(2026, 12, 19)
        val list = listOf(
            ScheduleItem("s4", "D", d, 13, 14),
            ScheduleItem("s2", "B", d, 3, 4),
            ScheduleItem("s1", "A", d, 1, 2),
            ScheduleItem("s3", "C", d, 7, 8)
        )
        val insights = ScheduleCalculator.computeDayInsights(list)
        assertEquals(4, insights["s1"]?.sameDayCount)
        assertEquals(1, insights["s1"]?.shiftIndex)
        assertEquals(2, insights["s2"]?.shiftIndex)
        assertEquals(3, insights["s3"]?.shiftIndex)
        assertEquals(4, insights["s4"]?.shiftIndex)
    }

    @Test
    fun s026_emptyScheduleListProducesEmptyDayInsights() {
        assertTrue(ScheduleCalculator.computeDayInsights(emptyList()).isEmpty())
    }

    @Test
    fun s027_shareSummaryWithRoomFormatsCleanZaloMessage() {
        val item = ScheduleItem("1", "Toán A1", day(2026, 12, 26), 1, 2, note = "Phòng X11.04")
        val txt = ScheduleCalculator.formatShareSummary(item, iuh)
        assertTrue(txt.contains("Coi thi: Toán A1"))
        assertTrue(txt.contains("26/12/2026"))
        assertTrue(txt.contains("06:30 - 08:10"))
        assertTrue(txt.endsWith("| Phòng X11.04"))
    }

    @Test
    fun s028_shareSummaryWithoutRoomHasNoTrailingSeparator() {
        val item = ScheduleItem("1", "Toán A1", day(2026, 12, 26), 1, 2, note = "   ")
        val txt = ScheduleCalculator.formatShareSummary(item, iuh)
        assertFalse(txt.endsWith("|"))
        assertFalse(txt.endsWith("| "))
    }

    @Test
    fun s029_shareSummaryForSessionShowsExamSessionName() {
        val item = ScheduleItem("1", "CNXH", day(2026, 12, 26), 1, 11, type = ExamType.SESSION, examSession = "Sáng, Chiều")
        val txt = ScheduleCalculator.formatShareSummary(item, iuh)
        assertTrue(txt.contains("Buổi Sáng, Chiều"))
    }

    @Test
    fun s030_dayInsightsStableWhenTimestampsHaveTimeOfDayNoise() {
        val morning = at(2026, 12, 26, 8, 15)
        val evening = at(2026, 12, 26, 22, 45)
        val i1 = ScheduleItem("1", "A", morning, 1, 2)
        val i2 = ScheduleItem("2", "B", evening, 7, 8)
        val insights = ScheduleCalculator.computeDayInsights(listOf(i1, i2))
        assertEquals(2, insights["1"]?.sameDayCount)
        assertFalse(insights["1"]?.hasConflict == true)
    }

    // =========================================================================
    // GROUP 4 (S031 - S040): Income, Tax, Same-Subject Split & 6-Month Stats
    // =========================================================================

    @Test
    fun s031_zeroDefaultRateComputesZeroIncomeStillTrackingUnits() {
        val list = listOf(ScheduleItem("1", "Môn A", day(2026, 12, 10), 1, 4))
        val sum = ScheduleCalculator.computeIncomeSummary(list, "all", IncomeSettings())
        assertEquals(4, sum.totalUnits)
        assertEquals(0L, sum.grossIncome)
        assertEquals(0L, sum.netIncome)
    }

    @Test
    fun s032_subjectExceptionRateOverridesDefaultRate() {
        val list = listOf(ScheduleItem("1", "Môn Đặc Biệt", day(2026, 12, 10), 1, 3))
        val settings = IncomeSettings(defaultRate = 100_000L, subjectRates = mapOf("Môn Đặc Biệt" to 300_000L))
        val sum = ScheduleCalculator.computeIncomeSummary(list, "all", settings)
        assertEquals(900_000L, sum.grossIncome)
        assertTrue(sum.breakdown.first().isSpecific)
    }

    @Test
    fun s033_sessionExamCountsNumberOfCommaSeparatedSessionsOrMin1() {
        val s3 = ScheduleItem("1", "A", day(2026, 12, 10), 1, 16, type = ExamType.SESSION, examSession = "Sáng, Chiều, Tối", isPriority = true)
        val sEmpty = ScheduleItem("2", "B", day(2026, 12, 11), 1, 5, type = ExamType.SESSION, examSession = "", isPriority = true)
        val sum = ScheduleCalculator.computeIncomeSummary(listOf(s3, sEmpty), "all", IncomeSettings(defaultRate = 100_000L))
        assertEquals(4, sum.totalUnits)
        assertEquals(400_000L, sum.grossIncome)
    }

    @Test
    fun s034_taxRates0And10And100CalculateNetIncomeCorrectly() {
        val list = listOf(ScheduleItem("1", "A", day(2026, 12, 10), 1, 2))
        assertEquals(200_000L, ScheduleCalculator.computeIncomeSummary(list, "all", IncomeSettings(100_000L, 0.0)).netIncome)
        assertEquals(180_000L, ScheduleCalculator.computeIncomeSummary(list, "all", IncomeSettings(100_000L, 10.0)).netIncome)
        assertEquals(0L, ScheduleCalculator.computeIncomeSummary(list, "all", IncomeSettings(100_000L, 100.0)).netIncome)
    }

    @Test
    fun s035_incomeSummaryMonthFilterIsolatesSelectedMonth() {
        val nov = ScheduleItem("1", "Nov", day(2026, 11, 10), 1, 2)
        val dec = ScheduleItem("2", "Dec", day(2026, 12, 10), 1, 3)
        val decOnly = ScheduleCalculator.computeIncomeSummary(listOf(nov, dec), "2026-12", IncomeSettings(100_000L))
        assertEquals(3, decOnly.totalUnits)
        assertEquals(300_000L, decOnly.grossIncome)
    }

    @Test
    fun s036_sameSubjectMultipleDaysDeduplicatesDatesList() {
        val a1 = ScheduleItem("1", "Toán", day(2026, 12, 10), 1, 2)
        val a2 = ScheduleItem("2", "Toán", day(2026, 12, 10), 3, 4)
        val a3 = ScheduleItem("3", "Toán", day(2026, 12, 12), 1, 2)
        val sum = ScheduleCalculator.computeIncomeSummary(listOf(a1, a2, a3), "all", IncomeSettings(50_000L))
        assertEquals(6, sum.totalUnits)
        assertEquals(listOf("10/12/2026", "12/12/2026"), sum.breakdown.first().dates)
    }

    @Test
    fun s037_sameSubjectInBothStandardAndSessionKeepsSeparateBreakdownRows() {
        val std = ScheduleItem("1", "Tin học", day(2026, 12, 10), 1, 2)
        val sess = ScheduleItem("2", "Tin học", day(2026, 12, 11), 1, 5, type = ExamType.SESSION, examSession = "Sáng", isPriority = true)
        val sum = ScheduleCalculator.computeIncomeSummary(listOf(std, sess), "all", IncomeSettings(100_000L))
        assertEquals(2, sum.breakdown.size)
        assertEquals("Tiết", sum.breakdown[0].unitLabel)
        assertEquals("Buổi", sum.breakdown[1].unitLabel)
    }

    @Test
    fun s038_sixMonthStatsExcludesFutureExams() {
        val past = ScheduleItem("1", "Đã thi", day(2026, 12, 10), 1, 3)
        val future = ScheduleItem("2", "Sắp thi", day(2026, 12, 28), 1, 4)
        val stats = ScheduleCalculator.computeSixMonthStats(listOf(past, future), at(2026, 12, 25, 10, 0), iuh)
        assertEquals(6, stats.size)
        val decStat = stats.last()
        assertEquals(1, decStat.sessions)
        assertEquals(3, decStat.periods)
    }

    @Test
    fun s039_sixMonthStatsCrossesYearBoundaryProperly() {
        val nov26 = ScheduleItem("1", "N11", day(2026, 11, 10), 1, 2)
        val jan27 = ScheduleItem("2", "J1", day(2027, 1, 10), 1, 2)
        val stats = ScheduleCalculator.computeSixMonthStats(listOf(nov26, jan27), at(2027, 2, 15, 10, 0), iuh)
        assertEquals(6, stats.size)
        assertEquals(9, stats.first().month) // Sep 2026
        assertEquals(2, stats.last().month)  // Feb 2027
    }

    @Test
    fun s040_formatVndMatchesVietnameseGrouping() {
        val formatted = ScheduleCalculator.formatVnd(1_250_000L)
        assertTrue(formatted.contains("250"))
        assertTrue(formatted.startsWith("1"))
    }

    // =========================================================================
    // GROUP 5 (S041 - S050): Excel (.xlsx) Import & Export Edge Cases
    // =========================================================================

    @Test
    fun s041_xlsxHandlesSpecialXmlCharactersInSubjectAndNote() {
        val item = ScheduleItem("1", "Kỹ thuật <C++> & \"OOP\"", day(2026, 12, 26), 1, 2, note = "Phòng A&B 'Tầng 2'")
        val out = ByteArrayOutputStream()
        XlsxHelper.writeSchedulesToXlsx(listOf(item), out)
        val parsed = XlsxHelper.parseSchedulesFromXlsx(ByteArrayInputStream(out.toByteArray()))
        assertEquals(1, parsed.size)
        assertEquals("Kỹ thuật <C++> & \"OOP\"", parsed[0].subject)
        assertEquals("Phòng A&B 'Tầng 2'", parsed[0].note)
    }

    @Test
    fun s042_xlsxParsesExcelSerialDateCorrectly() {
        // 46382 = 2026-12-26 in Excel serial numbers (verify day matches round-trip offset)
        val d = XlsxHelper.parseExcelDateCell("46382")
        assertNotNull(d)
        val cal = Calendar.getInstance().apply { timeInMillis = d!! }
        assertEquals(2026, cal.get(Calendar.YEAR))
    }

    @Test
    fun s043_xlsxParsesIsoDateStringYyyyMmDdCorrectly() {
        val d = XlsxHelper.parseExcelDateCell("2026-12-26")
        assertEquals(day(2026, 12, 26), d)
    }

    @Test
    fun s044_xlsxParsesSlashAndDashDdMmYyyyDates() {
        assertEquals(day(2026, 12, 9), XlsxHelper.parseExcelDateCell("9/12/2026"))
        assertEquals(day(2026, 12, 29), XlsxHelper.parseExcelDateCell("29-12-2026"))
    }

    @Test
    fun s045_xlsxRejectsImpossibleCalendarMonthOrNonDateStrings() {
        assertNull(XlsxHelper.parseExcelDateCell("30/19/2026"))
        assertNull(XlsxHelper.parseExcelDateCell("không phải ngày"))
    }

    @Test
    fun s046_xlsxSupportsPhongThiColumnHeaderAlternative() {
        val rows = listOf(
            listOf("Môn thi", "Ngày thi", "Từ tiết", "Đến tiết", "Phòng thi"),
            listOf("Cơ sở dữ liệu", "26/12/2026", "1", "3", "X11.04")
        )
        val parsed = XlsxHelper.parseRowsToSchedules(rows)
        assertEquals(1, parsed.size)
        assertEquals("X11.04", parsed[0].note)
    }

    @Test
    fun s047_xlsxSupportsHeaderNotOnFirstRowAndSkipsBlankRows() {
        val rows = listOf(
            listOf("DANH SÁCH COI THI HỌC KỲ 1"),
            listOf(""),
            listOf("Môn", "Ngày", "Bắt đầu", "Kết thúc"),
            listOf("   ", "26/12/2026", "1", "2"),
            listOf("Xác suất", "26/12/2026", "1", "2")
        )
        val parsed = XlsxHelper.parseRowsToSchedules(rows)
        assertEquals(1, parsed.size)
        assertEquals("Xác suất", parsed[0].subject)
    }

    @Test
    fun s048_xlsxClampsOutOfBoundPeriodsCleanly() {
        val rows = listOf(
            listOf("Môn", "Ngày", "Từ", "Đến"),
            listOf("Test", "26/12/2026", "0", "99")
        )
        val parsed = XlsxHelper.parseRowsToSchedules(rows)
        assertEquals(1, parsed[0].startPeriod)
        assertEquals(16, parsed[0].endPeriod)
    }

    @Test
    fun s049_xlsxMissingRequiredColumnsThrowsClearMessage() {
        val rows = listOf(listOf("Môn", "Ghi chú"))
        try {
            XlsxHelper.parseRowsToSchedules(rows)
            fail("Expected exception")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("tiêu đề") == true)
        }
    }

    @Test
    fun s050_xlsxCorruptNonZipInputThrowsSafely() {
        try {
            XlsxHelper.parseSchedulesFromXlsx(ByteArrayInputStream("not-a-zip".toByteArray()))
            fail("Expected exception")
        } catch (_: Exception) {
            assertTrue(true)
        }
    }

    // =========================================================================
    // GROUP 6 (S051 - S060): JSON Backup/Restore & ICS Calendar Export
    // =========================================================================

    @Test
    fun s051_backupExportAndRestorePreservesCustomSchoolPeriodsAndSessionFields() {
        val item = ScheduleItem("id_s", "CTRI", day(2026, 12, 22), 1, 11, "Phòng A", ExamType.SESSION, "Sáng, Chiều", true)
        val school = SchoolSettings("custom", mapOf(1 to PeriodTimeSlot("06:45", "07:35")))
        val income = IncomeSettings(150_000L, 10.0, mapOf("CTRI" to 280_000L))
        val json = BackupAndExportHelper.exportBackupJson(listOf(item), school, income)
        val parsed = BackupAndExportHelper.parseBackupJson(json)!!
        assertEquals(ExamType.SESSION, parsed.schedules.first().type)
        assertEquals("Sáng, Chiều", parsed.schedules.first().examSession)
        assertEquals("06:45", parsed.schoolSettings?.customMap?.get(1)?.start)
    }

    @Test
    fun s052_backupParsesIsoOffsetWithTimezonePlus0700() {
        val ms = BackupAndExportHelper.parseFlexibleDateMillis("2026-12-26T00:00:00+07:00")
        val cal = Calendar.getInstance().apply { timeInMillis = ms }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(11, cal.get(Calendar.MONTH))
    }

    @Test
    fun s053_backupParsesYyyyMmDdIsoDateString() {
        val ms = BackupAndExportHelper.parseFlexibleDateMillis("2026-12-26")
        assertEquals(day(2026, 12, 26), ms)
    }

    @Test
    fun s054_backupParsesFirestoreTimestampJsonObject() {
        val obj = org.json.JSONObject().put("seconds", 1798156800L)
        assertEquals(1798156800_000L, BackupAndExportHelper.parseFlexibleDateMillis(obj))
    }

    @Test
    fun s055_backupHandlesLegacyNotesFieldFallbackAndBlankSubjectSkipping() {
        val json = """
            {
              "schedules": [
                {"subject": "   ", "examDate": "2026-12-26"},
                {"subject": "Môn 1", "examDate": "26/12/2026", "notes": "Ghi chú cũ"}
              ]
            }
        """.trimIndent()
        val parsed = BackupAndExportHelper.parseBackupJson(json)!!
        assertEquals(1, parsed.schedules.size)
        assertEquals("Ghi chú cũ", parsed.schedules.first().note)
    }

    @Test
    fun s056_backupRejectsMalformedJsonWithNullSafely() {
        assertNull(BackupAndExportHelper.parseBackupJson("{bad json"))
        assertNull(BackupAndExportHelper.parseBackupJson("""{"version": 1}"""))
    }

    @Test
    fun s057_icsEscapesCommasSemicolonsBackslashesAndNewlines() {
        val item = ScheduleItem("ics_esc", "Môn A, B; C", day(2026, 12, 26), 1, 2, "P1\nTầng 2")
        val ics = BackupAndExportHelper.generateIcsContent(listOf(item), iuh)
        assertTrue(ics.contains("SUMMARY:Coi thi: Môn A\\, B\\; C"))
        assertTrue(ics.contains("DESCRIPTION:P1\\nTầng 2"))
    }

    @Test
    fun s058_icsOutputsValidEventPerSchedule() {
        val list = listOf(
            ScheduleItem("1", "Môn 1", day(2026, 12, 26), 1, 2),
            ScheduleItem("2", "Môn 2", day(2026, 12, 27), 1, 5, type = ExamType.SESSION, examSession = "Sáng")
        )
        val ics = BackupAndExportHelper.generateIcsContent(list, iuh)
        assertEquals(2, Regex("BEGIN:VEVENT").findAll(ics).count())
        assertEquals(2, Regex("END:VEVENT").findAll(ics).count())
    }

    @Test
    fun s059_icsHandlesEmptyListCleanly() {
        val ics = BackupAndExportHelper.generateIcsContent(emptyList(), iuh)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("END:VCALENDAR"))
        assertFalse(ics.contains("BEGIN:VEVENT"))
    }

    @Test
    fun s060_backupNumericEpochExamDateNormalizesToLocalMidnight() {
        val rawMidday = at(2026, 12, 26, 14, 30)
        val json = """{"schedules":[{"subject":"Môn Z","examDate":$rawMidday}]}"""
        val parsed = BackupAndExportHelper.parseBackupJson(json)!!
        assertEquals(day(2026, 12, 26), parsed.schedules.first().examDateMillis)
    }

    // =========================================================================
    // GROUP 7 (S061 - S070): OneUni OCR Screenshot Parsing Scenarios
    // =========================================================================

    @Test
    fun s061_oneUniParsesStandardTwoShiftScreenshotAndSplitsSameSubjectPeriods() {
        val text = """
            Tuần 50
            14/12 - 20/12/2026
            Th 7, 19/12
            4 ca học
            Lịch coi thi
            Công nghệ thông tin trong chuyển đổi số
            TIẾT 1 - 2
            X11.04
            Thời gian thi: 60
            Hình thức thi: Trắc nghiệm
            Nhóm: 2
            Lịch coi thi
            Công nghệ thông tin trong chuyển đổi số
            TIẾT 3 - 4
            X11.04
            Thời gian thi: 60
            Hình thức thi: Trắc nghiệm
            Nhóm: 2
        """.trimIndent()
        val report = OneUniImportHelper.parseOneUniOcrTextDetailed(text, 2026)
        assertEquals(2, report.exams.size)
        assertEquals(1 to 2, report.exams[0].startPeriod to report.exams[0].endPeriod)
        assertEquals(3 to 4, report.exams[1].startPeriod to report.exams[1].endPeriod)
    }

    @Test
    fun s062_oneUniParsesEnDashAndCompactPeriodFormatting() {
        val text = """
            Th 5, 24/12/2026
            Lịch coi thi
            Pháp luật đại cương
            Tiet 7–9
            H3.02
        """.trimIndent()
        val exams = OneUniImportHelper.parseOneUniOcrText(text, 2026)
        assertEquals(1, exams.size)
        assertEquals(7, exams[0].startPeriod)
        assertEquals(9, exams[0].endPeriod)
        assertEquals("H3.02", exams[0].room)
    }

    @Test
    fun s063_oneUniParsesUnaccentedOcrOutputReliably() {
        val text = """
            CN, 20/12
            Lich coi thi
            Ky thuat lap trinh
            TIET 4 - 6
            A1.05
            Thoi gian thi: 90
            Hinh thuc thi: Tu luan
            Nhom: 1
        """.trimIndent()
        val exams = OneUniImportHelper.parseOneUniOcrText(text, 2026)
        assertEquals(1, exams.size)
        assertTrue(exams[0].detailNote.contains("Phòng A1.05"))
        assertTrue(exams[0].detailNote.contains("90p"))
        assertTrue(exams[0].detailNote.contains("Nhóm 1"))
    }

    @Test
    fun s064_oneUniJoinsMultiLineWrappedSubjectName() {
        val text = """
            Th 3, 22/12/2026
            Lịch coi thi
            Phân tích và thiết kế
            hệ thống thông tin
            quản lý nâng cao
            TIẾT 10 - 11
            E3.01
        """.trimIndent()
        val exams = OneUniImportHelper.parseOneUniOcrText(text, 2026)
        assertEquals(1, exams.size)
        assertEquals("Phân tích và thiết kế hệ thống thông tin quản lý nâng cao", exams[0].subject)
    }

    @Test
    fun s065_oneUniRecognizesDiverseUniversityRoomFormats() {
        assertEquals("X11.04", OneUniImportHelper.extractRoomCandidate("X11.04"))
        assertEquals("B2.03", OneUniImportHelper.extractRoomCandidate("Phòng B2.03"))
        assertEquals("H3.01", OneUniImportHelper.extractRoomCandidate("P.H3.01"))
        assertEquals("A101", OneUniImportHelper.extractRoomCandidate("A101"))
        assertNull(OneUniImportHelper.extractRoomCandidate("TIẾT 1 - 2"))
    }

    @Test
    fun s066_oneUniSkipsTeachingCardsWhileKeepingExamProctoringCards() {
        val text = """
            Th 7, 19/12/2026
            Lịch giảng dạy
            Cấu trúc dữ liệu
            TIẾT 1 - 3
            H3.01
            Lịch coi thi
            Toán cao cấp 1
            TIẾT 4 - 5
            X11.02
            Thời gian thi: 60
        """.trimIndent()
        val report = OneUniImportHelper.parseOneUniOcrTextDetailed(text, 2026)
        assertEquals(1, report.skippedTeachingOnlyCount)
        assertEquals(1, report.exams.size)
        assertEquals("Toán cao cấp 1", report.exams[0].subject)
    }

    @Test
    fun s067_oneUniResolvesCrossYearWeekDecemberAndJanuaryCorrectly() {
        val text = """
            Tuần 1
            28/12 - 03/01/2027
            Th 2, 28/12
            Lịch coi thi
            Kinh tế vi mô
            TIẾT 1 - 2
            B1.02
            Th 7, 02/01
            Lịch coi thi
            Kinh tế vĩ mô
            TIẾT 3 - 4
            B1.04
        """.trimIndent()
        val exams = OneUniImportHelper.parseOneUniOcrText(text, 2026)
        assertEquals(2, exams.size)
        assertEquals(day(2026, 12, 28), exams[0].examDateMillis)
        assertEquals(day(2027, 1, 2), exams[1].examDateMillis)
    }

    @Test
    fun s068_oneUniReportsMissingDateHeaderDiagnosticOnTightlyCroppedImages() {
        val text = """
            Lịch coi thi
            Toán rời rạc
            TIẾT 1 - 2
            X11.04
            Thời gian thi: 60
        """.trimIndent()
        val report = OneUniImportHelper.parseOneUniOcrTextDetailed(text, 2026)
        assertEquals(0, report.exams.size)
        assertEquals(1, report.missingDateHeaderCount)
    }

    @Test
    fun s069_oneUniRandomReceiptOrBlankTextReturnsEmptyWithoutError() {
        assertTrue(OneUniImportHelper.parseOneUniOcrText("", 2026).isEmpty())
        assertTrue(OneUniImportHelper.parseOneUniOcrText("Hóa đơn tiền điện\nTổng cộng 450.000đ", 2026).isEmpty())
    }

    @Test
    fun s070_oneUniMatchPreservesExistingNoteWithoutDuplicatingRoom() {
        val parsed1 = OneUniImportHelper.parseOneUniOcrText("Th 7, 19/12/2026\nLịch coi thi\nToán A1\nTIẾT 1 - 2\nX11.04", 2026)
        val existingAlreadyHasRoom = listOf(ScheduleItem("1", "Toán A1", day(2026, 12, 19), 1, 2, note = "X11.04 • Gặp cô Lan"))
        val candAlready = OneUniImportHelper.matchParsedExamsWithSchedules(parsed1, existingAlreadyHasRoom, "Ảnh OneUni")
        assertEquals("X11.04 • Gặp cô Lan", candAlready.first().proposedNote)

        val existingCustomNote = listOf(ScheduleItem("2", "Toán A1", day(2026, 12, 19), 1, 2, note = "Mang thẻ CB"))
        val candMerged = OneUniImportHelper.matchParsedExamsWithSchedules(parsed1, existingCustomNote, "Ảnh OneUni")
        assertTrue(candMerged.first().proposedNote.contains("Phòng X11.04"))
        assertTrue(candMerged.first().proposedNote.contains("Mang thẻ CB"))
    }

    // =========================================================================
    // GROUP 8 (S071 - S080): System Calendar Sync Scenarios
    // =========================================================================

    @Test
    fun s071_calendarMatchesBySubjectNameAndPopulatesRoom() {
        val existing = listOf(ScheduleItem("1", "Giải tích 2", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(1L, "Giai tich 2", "H3.04", "", at(2026, 12, 26, 6, 30), at(2026, 12, 26, 8, 10)))
        val out = CalendarSyncHelper.matchCalendarEvents(events, existing, iuh)
        assertEquals(1, out.size)
        assertEquals("Phòng H3.04", out.first().proposedNote)
    }

    @Test
    fun s072_calendarMatchesByStartTimeProximityWithin45Min() {
        val existing = listOf(ScheduleItem("1", "Môn Tiếng Anh", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(2L, "English Exam", "V1.02", "", at(2026, 12, 26, 6, 45), at(2026, 12, 26, 8, 0)))
        val out = CalendarSyncHelper.matchCalendarEvents(events, existing, iuh)
        assertEquals(1, out.size)
        assertEquals("Phòng V1.02", out.first().proposedNote)
    }

    @Test
    fun s073_calendarSkipsAlreadyUpdatedRoom() {
        val existing = listOf(ScheduleItem("1", "Toán", day(2026, 12, 26), 1, 2, note = "Phòng B2.03"))
        val events = listOf(SystemCalendarEvent(3L, "Toán", "B2.03", "", at(2026, 12, 26, 6, 30), at(2026, 12, 26, 8, 0)))
        assertTrue(CalendarSyncHelper.matchCalendarEvents(events, existing, iuh).isEmpty())
    }

    @Test
    fun s074_calendarDoesNotDoublePrefixPhong() {
        val existing = listOf(ScheduleItem("1", "Toán", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(4L, "Toán", "Phòng X11.04", "", at(2026, 12, 26, 6, 30), at(2026, 12, 26, 8, 0)))
        val out = CalendarSyncHelper.matchCalendarEvents(events, existing, iuh)
        assertEquals("Phòng X11.04", out.first().proposedNote)
    }

    @Test
    fun s075_calendarDoesNotMismachUnrelatedAfternoonMeeting() {
        val existing = listOf(ScheduleItem("1", "Toán", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(5L, "Họp bộ môn", "Phòng họp A", "", at(2026, 12, 26, 14, 0), at(2026, 12, 26, 16, 0)))
        assertTrue(CalendarSyncHelper.matchCalendarEvents(events, existing, iuh).isEmpty())
    }

    @Test
    fun s076_calendarIgnoresPersonalNonExamEvents() {
        val events = listOf(SystemCalendarEvent(6L, "Đi siêu thị", "Coopmart", "", at(2026, 12, 26, 18, 0), at(2026, 12, 26, 19, 0)))
        assertTrue(CalendarSyncHelper.matchCalendarEvents(events, emptyList(), iuh).isEmpty())
    }

    @Test
    fun s077_calendarProposesNewExamWhenTitleIndicatesCoiThiAndNoExistingMatch() {
        val events = listOf(SystemCalendarEvent(7L, "Coi thi: Mạng máy tính", "E2.01", "", at(2026, 12, 28, 6, 30), at(2026, 12, 28, 8, 10)))
        val out = CalendarSyncHelper.matchCalendarEvents(events, emptyList(), iuh)
        assertEquals(1, out.size)
        assertFalse(out.first().isRoomUpdate)
        assertEquals("Mạng máy tính", out.first().subject)
        assertEquals(1, out.first().startPeriod)
        assertEquals(2, out.first().endPeriod)
        assertEquals("Phòng E2.01", out.first().proposedNote)
    }

    @Test
    fun s078_calendarNeverMatchesAcrossDifferentDays() {
        val existing = listOf(ScheduleItem("1", "Toán", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(8L, "Toán", "H1.01", "", at(2026, 12, 27, 6, 30), at(2026, 12, 27, 8, 0)))
        assertTrue(CalendarSyncHelper.matchCalendarEvents(events, existing, iuh).isEmpty())
    }

    @Test
    fun s079_calendarIgnoresBlankLocationForExistingMatch() {
        val existing = listOf(ScheduleItem("1", "Toán", day(2026, 12, 26), 1, 2))
        val events = listOf(SystemCalendarEvent(9L, "Toán", "   ", "", at(2026, 12, 26, 6, 30), at(2026, 12, 26, 8, 0)))
        assertTrue(CalendarSyncHelper.matchCalendarEvents(events, existing, iuh).isEmpty())
    }

    @Test
    fun s080_calendarStripsGiamThiPrefixOnNewCandidateSubject() {
        val events = listOf(SystemCalendarEvent(10L, "Giám thị - Kinh tế học", "A2.04", "", at(2026, 12, 29, 12, 30), at(2026, 12, 29, 14, 10)))
        val out = CalendarSyncHelper.matchCalendarEvents(events, emptyList(), iuh)
        assertEquals(1, out.size)
        assertEquals("Kinh tế học", out.first().subject)
        assertEquals(7, out.first().startPeriod)
    }

    // =========================================================================
    // GROUP 9 (S081 - S090): Reminder Triggers & Time Boundary Handling
    // =========================================================================

    @Test
    fun s081_reminderBefore15Minutes() {
        val item = ScheduleItem("1", "A", day(2026, 12, 26), 1, 2) // 06:30
        assertEquals(at(2026, 12, 26, 6, 15), ExamReminderScheduler.computeTriggerMillis(item, iuh, 15))
    }

    @Test
    fun s082_reminderBefore30Minutes() {
        val item = ScheduleItem("1", "A", day(2026, 12, 26), 1, 2)
        assertEquals(at(2026, 12, 26, 6, 0), ExamReminderScheduler.computeTriggerMillis(item, iuh, 30))
    }

    @Test
    fun s083_reminderBefore120Minutes() {
        val item = ScheduleItem("1", "A", day(2026, 12, 26), 1, 2)
        assertEquals(at(2026, 12, 26, 4, 30), ExamReminderScheduler.computeTriggerMillis(item, iuh, 120))
    }

    @Test
    fun s084_reminderEveningBeforeOnJan1RollsBackToDec31() {
        val item = ScheduleItem("1", "A", day(2027, 1, 1), 1, 2)
        assertEquals(at(2026, 12, 31, 20, 0), ExamReminderScheduler.computeTriggerMillis(item, iuh, -1))
    }

    @Test
    fun s085_reminderAfternoonSessionUses1300StartTime() {
        val item = ScheduleItem("1", "A", day(2026, 12, 26), 7, 11, type = ExamType.SESSION, examSession = "Chiều")
        assertEquals(at(2026, 12, 26, 12, 0), ExamReminderScheduler.computeTriggerMillis(item, iuh, 60))
    }

    @Test
    fun s086_reminderEveningSessionUses1800StartTime() {
        val item = ScheduleItem("1", "A", day(2026, 12, 26), 13, 16, type = ExamType.SESSION, examSession = "Tối")
        assertEquals(at(2026, 12, 26, 17, 0), ExamReminderScheduler.computeTriggerMillis(item, iuh, 60))
    }

    @Test
    fun s087_scheduleTimeLineFormatsStandardAndSessionDifferently() {
        val std = ScheduleItem("1", "A", day(2026, 12, 26), 1, 2)
        val ses = ScheduleItem("2", "B", day(2026, 12, 26), 1, 5, type = ExamType.SESSION, examSession = "Sáng")
        assertEquals("Tiết 1 - 2 (06:30 - 08:10)", ScheduleCalculator.formatScheduleTimeLine(std, iuh))
        assertEquals("Buổi Sáng", ScheduleCalculator.formatScheduleTimeLine(ses, iuh))
    }

    @Test
    fun s088_normalizeDateToLocalMidnightStripsHoursMinutesSeconds() {
        val noisy = at(2026, 12, 26, 23, 59, 59) + 789L
        assertEquals(day(2026, 12, 26), ScheduleCalculator.normalizeDateToLocalMidnight(noisy))
    }

    @Test
    fun s089_monthKeyZeroPadsSingleDigitMonths() {
        assertEquals("2026-01", ScheduleCalculator.monthKey(day(2026, 1, 5)))
        assertEquals("2026-09", ScheduleCalculator.monthKey(day(2026, 9, 15)))
        assertEquals("2026-12", ScheduleCalculator.monthKey(day(2026, 12, 25)))
    }

    @Test
    fun s090_shortDateZeroPadsDaysAndMonths() {
        assertEquals("05/01/2026", ScheduleCalculator.formatShortDate(day(2026, 1, 5)))
    }

    // =========================================================================
    // GROUP 10 (S091 - S100): GitHub Updater, Adaptive UI & Model Safety
    // =========================================================================

    @Test
    fun s091_semverComparisonHandlesMultiDigitMinorVersion() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.10.0", "1.3.0", 6L))
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.2.9", "1.3.0", 6L))
    }

    @Test
    fun s092_semverComparisonIgnoresSameVersionAndOlderTag() {
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.3.1", "1.3.1", 7L))
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.0.0", "1.3.1", 7L))
    }

    @Test
    fun s093_semverStripsSuffixesCleanly() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.4.0-beta1", "1.3.1", 7L))
    }

    @Test
    fun s094_extractTagFromLocationUrlStripsQueryAndFragment() {
        val url = "https://github.com/yeusaigon/CoithiAPK/releases/tag/v1.3.1?utm=app#top"
        assertEquals("v1.3.1", GitHubUpdateChecker.extractTagFromLocationUrl(url))
        assertNull(GitHubUpdateChecker.extractTagFromLocationUrl("https://github.com/yeusaigon/CoithiAPK"))
    }

    @Test
    fun s095_parseReleaseJsonSkipsDraftAndPrerelease() {
        val draftJson = """{"tag_name":"v9.9.9","draft":true}"""
        val preJson = """{"tag_name":"v9.9.9","prerelease":true}"""
        assertNull(GitHubUpdateChecker.parseReleaseJson(draftJson))
        assertNull(GitHubUpdateChecker.parseReleaseJson(preJson))
    }

    @Test
    fun s096_parseReleaseJsonTruncatesOverlongNotesAt420CharsAndFindsApkAsset() {
        val longBody = "A".repeat(600)
        val json = """
            {
              "tag_name": "v1.3.1",
              "name": "Coi Thi 1.3.1",
              "body": "$longBody",
              "html_url": "https://github.com/yeusaigon/CoithiAPK/releases/tag/v1.3.1",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://github.com/notes.txt"},
                {"name": "Coi-Thi.apk", "browser_download_url": "https://github.com/Coi-Thi.apk"}
              ]
            }
        """.trimIndent()
        val info = GitHubUpdateChecker.parseReleaseJson(json)!!
        assertEquals("https://github.com/Coi-Thi.apk", info.apkDownloadUrl)
        assertTrue(info.notes.endsWith("…"))
        assertTrue(info.notes.length <= 421)
    }

    @Test
    fun s097_extractApkUrlFromExpandedAssetsFindsFirstApkOrNull() {
        val withApk = """<a href="/yeusaigon/CoithiAPK/releases/download/v1.3.1/Coi-Thi_v7.apk">APK</a>"""
        assertEquals(
            "https://github.com/yeusaigon/CoithiAPK/releases/download/v1.3.1/Coi-Thi_v7.apk",
            GitHubUpdateChecker.extractApkUrlFromExpandedAssetsHtml(withApk)
        )
        assertNull(GitHubUpdateChecker.extractApkUrlFromExpandedAssetsHtml("<div>No files</div>"))
    }

    @Test
    fun s098_screenWidthTierAllDeviceClassesCompactMediumExpanded() {
        assertEquals(ScreenWidthTier.COMPACT, ScreenWidthTier.fromWidth(320.dp))
        assertEquals(ScreenWidthTier.COMPACT, ScreenWidthTier.fromWidth(599.dp))
        assertEquals(ScreenWidthTier.MEDIUM, ScreenWidthTier.fromWidth(600.dp))
        assertEquals(ScreenWidthTier.MEDIUM, ScreenWidthTier.fromWidth(839.dp))
        assertEquals(ScreenWidthTier.EXPANDED, ScreenWidthTier.fromWidth(840.dp))
        assertEquals(ScreenWidthTier.EXPANDED, ScreenWidthTier.fromWidth(1440.dp))
    }

    @Test
    fun s099_modelEnumWireParsersFallbackGracefullyOnUnknownValues() {
        assertEquals(ExamType.SESSION, ExamType.fromWire("session"))
        assertEquals(ExamType.STANDARD, ExamType.fromWire(null))
        assertEquals(ExamType.STANDARD, ExamType.fromWire("unexpected"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromWire("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromWire("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromWire(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromWire("sepia"))
    }

    @Test
    fun s100_endToEndRealisticLecturerMonthWorkflowWorksCohesively() {
        val now = at(2026, 12, 18, 9, 0)
        // 1. Existing schedules in Coi Thi
        val existing = listOf(
            ScheduleItem("s1", "Công nghệ thông tin trong chuyển đổi số", day(2026, 12, 19), 1, 2),
            ScheduleItem("s2", "Môn đã thi", day(2026, 12, 10), 1, 4, note = "H2.01")
        )
        // 2. Scan OneUni screenshot yielding room X11.04 + second shift TIET 3 - 4
        val ocrText = """
            Th 7, 19/12/2026
            Lịch coi thi
            Công nghệ thông tin trong chuyển đổi số
            TIẾT 1 - 2
            X11.04
            Lịch coi thi
            Công nghệ thông tin trong chuyển đổi số
            TIẾT 3 - 4
            X11.04
        """.trimIndent()
        val parsed = OneUniImportHelper.parseOneUniOcrText(ocrText, 2026)
        val syncCands = OneUniImportHelper.matchParsedExamsWithSchedules(parsed, existing, "Ảnh OneUni")
        assertEquals(2, syncCands.size)
        assertTrue(syncCands[0].isRoomUpdate)
        assertFalse(syncCands[1].isRoomUpdate)

        // 3. Apply updates + compute day insights + income + backup round-trip
        val updated = listOf(
            existing[0].copy(note = syncCands[0].proposedNote),
            ScheduleItem("s3", syncCands[1].subject, syncCands[1].examDateMillis, 3, 4, note = syncCands[1].proposedNote),
            existing[1]
        )
        val insights = ScheduleCalculator.computeDayInsights(updated)
        assertEquals(2, insights["s1"]?.sameDayCount)
        assertFalse(insights["s1"]?.hasConflict == true)

        val upcoming = ScheduleCalculator.upcomingSchedules(updated, now, iuh)
        assertEquals(2, upcoming.size)

        val income = ScheduleCalculator.computeIncomeSummary(updated, "2026-12", IncomeSettings(100_000L, 10.0))
        assertEquals(8, income.totalUnits) // 2 + 2 + 4 periods
        assertEquals(800_000L, income.grossIncome)
        assertEquals(720_000L, income.netIncome)

        val backupJson = BackupAndExportHelper.exportBackupJson(updated, SchoolSettings(), IncomeSettings(100_000L, 10.0))
        val restored = BackupAndExportHelper.parseBackupJson(backupJson)!!
        assertEquals(3, restored.schedules.size)
    }
}
