package vn.personal.coithi

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.personal.coithi.data.BackupAndExportHelper
import vn.personal.coithi.data.CountdownUrgency
import vn.personal.coithi.data.ExamType
import vn.personal.coithi.data.GitHubUpdateChecker
import vn.personal.coithi.data.IncomeSettings
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.data.SchoolSettings
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.data.XlsxHelper
import vn.personal.coithi.reminder.ExamReminderScheduler
import vn.personal.coithi.ui.theme.ScreenWidthTier
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Calendar

class CoithiCoreTest {

    private fun dateAtMidnight(year: Int, month1Based: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month1Based - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun timeOn(year: Int, month1Based: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month1Based - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun countdownStates_detectNormalUrgentAndOngoing() {
        val examDay = dateAtMidnight(2026, 12, 26)
        // Period 1 starts 06:30, Period 2 ends 08:10
        val item = ScheduleItem(
            id = "1",
            subject = "Toán cao cấp",
            examDateMillis = examDay,
            startPeriod = 1,
            endPeriod = 2
        )
        val timeMap = TkbDefaults.iuhTimeMap

        val normal = ScheduleCalculator.computeCountdown(item, timeOn(2026, 12, 25, 10, 0), timeMap)
        assertEquals(CountdownUrgency.NORMAL, normal.urgency)

        val urgent = ScheduleCalculator.computeCountdown(item, timeOn(2026, 12, 26, 5, 30), timeMap)
        assertEquals(CountdownUrgency.URGENT, urgent.urgency)
        assertEquals("1h 0m", urgent.text)

        val ongoing = ScheduleCalculator.computeCountdown(item, timeOn(2026, 12, 26, 7, 0), timeMap)
        assertEquals(CountdownUrgency.ONGOING, ongoing.urgency)
        assertEquals("Đang diễn ra", ongoing.text)
    }

    @Test
    fun sessionBounds_mapMorningAfternoonEveningCorrectly() {
        val (s1, e1) = ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Sáng"))
        assertEquals(1, s1)
        assertEquals(5, e1)

        val (s2, e2) = ScheduleCalculator.resolveSessionsToPeriodBounds(listOf("Chiều", "Tối"))
        assertEquals(7, s2)
        assertEquals(16, e2)
    }

    @Test
    fun incomeSummary_handlesDefaultExceptionTaxAndSessionUnits() {
        val schedules = listOf(
            ScheduleItem(
                id = "a",
                subject = "Toán cao cấp",
                examDateMillis = dateAtMidnight(2026, 12, 10),
                startPeriod = 1,
                endPeriod = 3 // 3 periods * 100,000 = 300,000
            ),
            ScheduleItem(
                id = "b",
                subject = "CHỦ NGHĨA XÃ HỘI",
                examDateMillis = dateAtMidnight(2026, 12, 12),
                startPeriod = 1,
                endPeriod = 11,
                type = ExamType.SESSION,
                examSession = "Sáng, Chiều", // 2 sessions * 250,000 = 500,000
                isPriority = true
            )
        )
        val settings = IncomeSettings(
            defaultRate = 100_000L,
            taxRate = 10.0,
            subjectRates = mapOf("CHỦ NGHĨA XÃ HỘI" to 250_000L)
        )

        val summary = ScheduleCalculator.computeIncomeSummary(schedules, "2026-12", settings)
        assertEquals(5, summary.totalUnits)
        assertEquals(800_000L, summary.grossIncome)
        assertEquals(80_000L, summary.taxAmount)
        assertEquals(720_000L, summary.netIncome)
        assertEquals(2, summary.breakdown.size)
    }

    @Test
    fun backupJson_roundTripsWebSchemaCleanly() {
        val schedules = listOf(
            ScheduleItem(
                id = "id1",
                subject = "Vật lý đại cương",
                examDateMillis = dateAtMidnight(2026, 12, 20),
                startPeriod = 7,
                endPeriod = 9,
                note = "Phòng H3.01"
            )
        )
        val school = SchoolSettings(school = "iuh")
        val income = IncomeSettings(defaultRate = 120_000L, taxRate = 10.0, subjectRates = mapOf("A" to 200_000L))

        val json = BackupAndExportHelper.exportBackupJson(schedules, school, income)
        val parsed = BackupAndExportHelper.parseBackupJson(json)

        assertNotNull(parsed)
        assertEquals(1, parsed!!.schedules.size)
        assertEquals("Vật lý đại cương", parsed.schedules.first().subject)
        assertEquals(7, parsed.schedules.first().startPeriod)
        assertEquals(9, parsed.schedules.first().endPeriod)
        assertEquals(120_000L, parsed.incomeSettings?.defaultRate)
        assertEquals(200_000L, parsed.incomeSettings?.subjectRates?.get("A"))
    }

    @Test
    fun xlsxRoundTrip_writesAndParsesSchedules() {
        val schedules = listOf(
            ScheduleItem(
                id = "x1",
                subject = "Kỹ thuật lập trình",
                examDateMillis = dateAtMidnight(2026, 12, 28),
                startPeriod = 4,
                endPeriod = 6,
                note = "Nhà X"
            ),
            ScheduleItem(
                id = "x2",
                subject = "Cấu trúc dữ liệu",
                examDateMillis = dateAtMidnight(2026, 12, 29),
                startPeriod = 7,
                endPeriod = 9,
                note = ""
            )
        )

        val out = ByteArrayOutputStream()
        XlsxHelper.writeSchedulesToXlsx(schedules, out)
        val parsed = XlsxHelper.parseSchedulesFromXlsx(ByteArrayInputStream(out.toByteArray()))

        assertEquals(2, parsed.size)
        assertEquals("Kỹ thuật lập trình", parsed[0].subject)
        assertEquals(4, parsed[0].startPeriod)
        assertEquals(6, parsed[0].endPeriod)
        assertEquals("Nhà X", parsed[0].note)
        assertEquals(dateAtMidnight(2026, 12, 28), parsed[0].examDateMillis)
    }

    @Test
    fun icsAndGitHubChecker_behaveAsExpected() {
        val schedules = listOf(
            ScheduleItem(
                id = "ics1",
                subject = "Toán rời rạc",
                examDateMillis = dateAtMidnight(2026, 12, 30),
                startPeriod = 1,
                endPeriod = 2,
                note = "A101"
            )
        )
        val ics = BackupAndExportHelper.generateIcsContent(schedules, TkbDefaults.iuhTimeMap)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("SUMMARY:Coi thi: Toán rời rạc"))
        assertTrue(ics.contains("END:VCALENDAR"))

        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.2.0", "1.1.0", 2L))
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.2.0", "1.2.0", 3L))

        val html = """<a href="/yeusaigon/CoithiAPK/releases/download/v1.0.1/Coithi_v1.0.1.apk">Download</a>"""
        assertEquals(
            "https://github.com/yeusaigon/CoithiAPK/releases/download/v1.0.1/Coithi_v1.0.1.apk",
            GitHubUpdateChecker.extractApkUrlFromExpandedAssetsHtml(html)
        )
    }

    @Test
    fun screenWidthTier_classifiesAdaptiveBreakpointsCorrectly() {
        assertEquals(ScreenWidthTier.COMPACT, ScreenWidthTier.fromWidth(360.dp))
        assertEquals(ScreenWidthTier.COMPACT, ScreenWidthTier.fromWidth(599.dp))
        assertEquals(ScreenWidthTier.MEDIUM, ScreenWidthTier.fromWidth(600.dp))
        assertEquals(ScreenWidthTier.MEDIUM, ScreenWidthTier.fromWidth(839.dp))
        assertEquals(ScreenWidthTier.EXPANDED, ScreenWidthTier.fromWidth(840.dp))
        assertEquals(ScreenWidthTier.EXPANDED, ScreenWidthTier.fromWidth(1200.dp))
    }

    @Test
    fun reminderTrigger_computesBeforeMinutesAndEveningBefore() {
        val examDay = dateAtMidnight(2026, 12, 26)
        val item = ScheduleItem(
            id = "rem1",
            subject = "Giải tích 1",
            examDateMillis = examDay,
            startPeriod = 1, // 06:30
            endPeriod = 2
        )
        val trigger60 = ExamReminderScheduler.computeTriggerMillis(item, TkbDefaults.iuhTimeMap, 60)
        assertEquals(timeOn(2026, 12, 26, 5, 30), trigger60)

        val triggerEveningBefore = ExamReminderScheduler.computeTriggerMillis(item, TkbDefaults.iuhTimeMap, -1)
        assertEquals(timeOn(2026, 12, 25, 20, 0), triggerEveningBefore)
    }
}
