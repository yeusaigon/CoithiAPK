package vn.personal.coithi.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.personal.coithi.BuildConfig
import vn.personal.coithi.data.AuthUserInfo
import vn.personal.coithi.data.BackupAndExportHelper
import vn.personal.coithi.data.CalendarSyncHelper
import vn.personal.coithi.data.FirebaseSyncRepository
import vn.personal.coithi.data.GitHubReleaseInfo
import vn.personal.coithi.data.GitHubUpdateChecker
import vn.personal.coithi.data.IncomeSettings
import vn.personal.coithi.data.LocalScheduleStore
import vn.personal.coithi.data.OneUniImportHelper
import vn.personal.coithi.data.OneUniSyncCandidate
import vn.personal.coithi.data.PdfReportExporter
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ReminderSettings
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleFilter
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.data.SchoolSettings
import vn.personal.coithi.data.ThemeMode
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.data.XlsxHelper
import vn.personal.coithi.reminder.ExamReminderScheduler
import vn.personal.coithi.reminder.NotificationTestResult
import vn.personal.coithi.widget.NextExamWidgetProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class MainTab(
    val navLabel: String,
    val title: String
) {
    DASHBOARD("Lịch thi", "Coi Thi"),
    STATS_TKB("Thống kê", "Thống kê & TKB"),
    INCOME("Thu nhập", "Thu nhập"),
    SETTINGS("Cài đặt", "Cài đặt")
}

data class UiBannerMessage(
    val text: String,
    val undoSchedule: ScheduleItem? = null
)

data class CoithiUiState(
    val schedules: List<ScheduleItem> = emptyList(),
    val schoolSettings: SchoolSettings = SchoolSettings(),
    val incomeSettings: IncomeSettings = IncomeSettings(),
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val scheduleFilter: ScheduleFilter = ScheduleFilter.ALL,
    val incomeSelectedMonth: String = "all",
    val incomeShowDates: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val isFirebaseConfigured: Boolean = false,
    val authUser: AuthUserInfo? = null,
    val isSyncing: Boolean = false,
    val availableUpdate: GitHubReleaseInfo? = null,
    val latestFoundUpdate: GitHubReleaseInfo? = null,
    val checkingUpdate: Boolean = false,
    val pendingExcelImport: List<ScheduleItem>? = null,
    val pendingSyncCandidates: List<OneUniSyncCandidate>? = null,
    val scanningOneUni: Boolean = false
)

class CoithiViewModel(application: Application) : AndroidViewModel(application) {

    private val store = LocalScheduleStore(application)
    private val firebase = FirebaseSyncRepository(application)
    private var incomeMonthInitialized = false

    private val _uiState = MutableStateFlow(
        CoithiUiState(
            schedules = store.loadSchedules(),
            schoolSettings = store.loadSchoolSettings(),
            incomeSettings = store.loadIncomeSettings(),
            reminderSettings = store.loadReminderSettings(),
            themeMode = store.loadThemeMode(),
            dynamicColorEnabled = store.loadDynamicColorEnabled(),
            isFirebaseConfigured = firebase.isConfigured,
            authUser = firebase.currentUser()
        )
    )
    val uiState: StateFlow<CoithiUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiBannerMessage>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var listenerDetacher: (() -> Unit)? = null

    init {
        initIncomeMonthDefault(_uiState.value.schedules)
        startClockTicker()
        attachFirebaseIfSignedIn()
        refreshSideEffects()
        checkForUpdates(manual = false)
    }

    private fun initIncomeMonthDefault(schedules: List<ScheduleItem>) {
        if (!incomeMonthInitialized && schedules.isNotEmpty()) {
            val latestMonth = schedules
                .map { ScheduleCalculator.monthKey(it.examDateMillis) }
                .distinct()
                .maxOrNull()
            if (latestMonth != null) {
                incomeMonthInitialized = true
                _uiState.update { it.copy(incomeSelectedMonth = latestMonth) }
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                _uiState.update { it.copy(nowMillis = System.currentTimeMillis()) }
                NextExamWidgetProvider.refreshAll(getApplication())
            }
        }
    }

    fun refreshNow() {
        _uiState.update { it.copy(nowMillis = System.currentTimeMillis()) }
    }

    fun setScheduleFilter(filter: ScheduleFilter) {
        _uiState.update { it.copy(scheduleFilter = filter) }
    }

    fun setIncomeSelectedMonth(monthKey: String) {
        incomeMonthInitialized = true
        _uiState.update { it.copy(incomeSelectedMonth = monthKey) }
    }

    fun setIncomeShowDates(show: Boolean) {
        _uiState.update { it.copy(incomeShowDates = show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        store.saveDynamicColorEnabled(enabled)
        _uiState.update { it.copy(dynamicColorEnabled = enabled) }
    }

    fun setReminderSettings(settings: ReminderSettings) {
        store.saveReminderSettings(settings)
        _uiState.update { it.copy(reminderSettings = settings) }
        refreshSideEffects()
        emitMessage(if (settings.enabled) "Đã bật nhắc lịch coi thi" else "Đã tắt nhắc lịch")
    }

    fun sendTestNotification(): NotificationTestResult {
        val state = _uiState.value
        val timeMap = ScheduleCalculator.activeTimeMap(state.schoolSettings)
        val next = ScheduleCalculator.upcomingSchedules(state.schedules, System.currentTimeMillis(), timeMap).firstOrNull()
        val result = ExamReminderScheduler.sendTestNotification(getApplication(), next, timeMap)
        when (result) {
            NotificationTestResult.SENT -> emitMessage("Đã gửi thông báo thử nghiệm lên thanh trạng thái")
            NotificationTestResult.SYSTEM_DISABLED -> emitMessage("Thông báo của ứng dụng đang bị tắt trong Cài đặt máy")
            NotificationTestResult.PERMISSION_REQUIRED -> Unit
        }
        return result
    }

    fun upsertSchedule(item: ScheduleItem, isNew: Boolean) {
        val normalizedItem = item.copy(
            id = if (item.id.isBlank()) UUID.randomUUID().toString() else item.id,
            examDateMillis = ScheduleCalculator.normalizeDateToLocalMidnight(item.examDateMillis)
        )
        val updatedList = if (isNew) {
            listOf(normalizedItem) + _uiState.value.schedules
        } else {
            _uiState.value.schedules.map { if (it.id == normalizedItem.id) normalizedItem else it }
        }
        persistLocalSchedules(updatedList)
        val conflict = ScheduleCalculator.computeDayInsights(updatedList)[normalizedItem.id]
        if (conflict?.hasConflict == true && !conflict.conflictSubject.isNullOrBlank()) {
            emitMessage("⚠️ Lưu ý: Trùng tiết với môn \"${conflict.conflictSubject}\" cùng ngày!")
        } else {
            emitMessage(if (isNew) "Đã thêm lịch thi mới" else "Đã cập nhật lịch thi")
        }

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch {
                firebase.upsertSchedule(uid, normalizedItem, isNew)
                    .onFailure { emitMessage("Lưu cục bộ OK; lỗi đồng bộ Cloud: ${it.localizedMessage}") }
            }
        }
    }

    fun deleteSchedule(schedule: ScheduleItem) {
        val updated = _uiState.value.schedules.filterNot { it.id == schedule.id }
        persistLocalSchedules(updated)
        _messages.tryEmit(UiBannerMessage("Đã xóa: ${schedule.subject}", undoSchedule = schedule))

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.deleteSchedules(uid, listOf(schedule.id)) }
        }
    }

    fun restoreDeletedSchedule(schedule: ScheduleItem) {
        upsertSchedule(schedule, isNew = true)
    }

    fun deleteUpcomingByMonths(monthKeys: Set<String>) {
        if (monthKeys.isEmpty()) return
        val state = _uiState.value
        val timeMap = ScheduleCalculator.activeTimeMap(state.schoolSettings)
        val now = System.currentTimeMillis()
        val toDeleteIds = state.schedules.filter { s ->
            ScheduleCalculator.endDateTimeMillis(s, timeMap) >= now &&
                ScheduleCalculator.monthKey(s.examDateMillis) in monthKeys
        }.map { it.id }

        if (toDeleteIds.isEmpty()) {
            emitMessage("Không có lịch sắp tới phù hợp để xóa")
            return
        }

        val idSet = toDeleteIds.toSet()
        persistLocalSchedules(state.schedules.filterNot { it.id in idSet })
        emitMessage("Đã xóa ${toDeleteIds.size} lịch sắp tới")

        val uid = state.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.deleteSchedules(uid, toDeleteIds) }
        }
    }

    fun deleteAllByMonths(monthKeys: Set<String>) {
        if (monthKeys.isEmpty()) return
        val state = _uiState.value
        val toDeleteIds = state.schedules.filter { s ->
            ScheduleCalculator.monthKey(s.examDateMillis) in monthKeys
        }.map { it.id }
        if (toDeleteIds.isEmpty()) return
        val idSet = toDeleteIds.toSet()
        persistLocalSchedules(state.schedules.filterNot { it.id in idSet })
        emitMessage("Đã dọn dẹp ${toDeleteIds.size} lịch thi")

        val uid = state.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.deleteSchedules(uid, toDeleteIds) }
        }
    }

    fun deleteAllSchedules() {
        val ids = _uiState.value.schedules.map { it.id }
        persistLocalSchedules(emptyList())
        emitMessage("Đã xóa toàn bộ lịch coi thi")

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured && ids.isNotEmpty()) {
            viewModelScope.launch { firebase.deleteSchedules(uid, ids) }
        }
    }

    fun saveSchoolSettings(settings: SchoolSettings) {
        store.saveSchoolSettings(settings)
        _uiState.update { it.copy(schoolSettings = settings) }
        refreshSideEffects()
        emitMessage("Đã lưu cấu hình khung giờ")

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.saveSchoolSettings(uid, settings) }
        }
    }

    fun saveIncomeSettings(settings: IncomeSettings) {
        store.saveIncomeSettings(settings)
        _uiState.update { it.copy(incomeSettings = settings) }
        emitMessage("Đã lưu cấu hình đơn giá")

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.saveIncomeSettings(uid, settings) }
        }
    }

    fun parseExcelImport(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        XlsxHelper.parseSchedulesFromXlsx(stream)
                    } ?: error("Không đọc được file đã chọn")
                }
            }
            result.onSuccess { items ->
                if (items.isEmpty()) {
                    emitMessage("Không tìm thấy dữ liệu hợp lệ trong file Excel")
                } else {
                    _uiState.update { it.copy(pendingExcelImport = items) }
                }
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Lỗi phân tích file Excel (.xlsx)")
            }
        }
    }

    fun dismissExcelImportPreview() {
        _uiState.update { it.copy(pendingExcelImport = null) }
    }

    fun confirmExcelImport() {
        val candidates = _uiState.value.pendingExcelImport ?: return
        val existing = _uiState.value.schedules
        val toAdd = candidates.filter { cand ->
            existing.none { ex ->
                ex.subject.equals(cand.subject, ignoreCase = true) &&
                    ScheduleCalculator.normalizeDateToLocalMidnight(ex.examDateMillis) ==
                    ScheduleCalculator.normalizeDateToLocalMidnight(cand.examDateMillis) &&
                    ex.startPeriod == cand.startPeriod
            }
        }
        _uiState.update { it.copy(pendingExcelImport = null) }

        if (toAdd.isEmpty()) {
            emitMessage("Không có dữ liệu mới để thêm")
            return
        }

        persistLocalSchedules(toAdd + existing)
        emitMessage("Đã nhập ${toAdd.size} lịch coi thi mới")

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch { firebase.batchAddSchedules(uid, toAdd) }
        }
    }

    fun updateScheduleNoteQuick(schedule: ScheduleItem, newNote: String) {
        val updated = schedule.copy(note = newNote.trim())
        upsertSchedule(updated, isNew = false)
    }

    fun notifyCopiedShareText() {
        emitMessage("Đã sao chép thông tin ca coi thi")
    }

    fun importFromOneUniImages(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.scanningOneUni) return
        _uiState.update { it.copy(scanningOneUni = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                OneUniImportHelper.scanImagesFromUris(
                    context = getApplication(),
                    uris = uris,
                    existingSchedules = _uiState.value.schedules
                )
            }
            _uiState.update { it.copy(scanningOneUni = false) }
            res.onSuccess { scanResult ->
                val candidates = scanResult.candidates
                if (candidates.isEmpty()) {
                    val hint = when {
                        scanResult.missingDateHeaderCount > 0 ->
                            "Thấy ${scanResult.missingDateHeaderCount} ca thi nhưng thiếu tiêu đề ngày (VD: Th 7, 19/12) trong ảnh."
                        scanResult.skippedTeachingOnlyCount > 0 ->
                            "Ảnh chỉ thấy Lịch giảng dạy (${scanResult.skippedTeachingOnlyCount} mục), chưa thấy Lịch coi thi."
                        else -> "Không nhận diện được ca coi thi từ ảnh đã chọn."
                    }
                    emitMessage(hint)
                } else {
                    _uiState.update { it.copy(pendingSyncCandidates = candidates) }
                    if (scanResult.missingDateHeaderCount > 0) {
                        emitMessage("Lưu ý: Có ${scanResult.missingDateHeaderCount} ca trong ảnh bị thiếu tiêu đề ngày phía trên.")
                    }
                }
            }.onFailure { err ->
                emitMessage("Lỗi đọc ảnh: ${err.localizedMessage ?: err.javaClass.simpleName}")
            }
        }
    }

    fun syncRoomsFromSystemCalendar() {
        viewModelScope.launch {
            val state = _uiState.value
            val timeMap = ScheduleCalculator.activeTimeMap(state.schoolSettings)
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val events = CalendarSyncHelper.readSystemCalendarEvents(getApplication())
                    CalendarSyncHelper.matchCalendarEvents(events, state.schedules, timeMap)
                }
            }
            res.onSuccess { candidates ->
                if (candidates.isEmpty()) {
                    emitMessage("Chưa thấy phòng thi mới trong Lịch máy. Hãy kiểm tra đồng bộ Lịch của OneUni.")
                } else {
                    _uiState.update { it.copy(pendingSyncCandidates = candidates) }
                }
            }.onFailure { err ->
                emitMessage("Không đọc được Lịch điện thoại: ${err.localizedMessage}")
            }
        }
    }

    fun toggleSyncCandidate(key: String) {
        _uiState.update { state ->
            state.copy(
                pendingSyncCandidates = state.pendingSyncCandidates?.map { cand ->
                    if (cand.key == key) cand.copy(selected = !cand.selected) else cand
                }
            )
        }
    }

    fun dismissSyncCandidates() {
        _uiState.update { it.copy(pendingSyncCandidates = null) }
    }

    fun confirmSyncCandidates() {
        val selected = _uiState.value.pendingSyncCandidates?.filter { it.selected } ?: return
        _uiState.update { it.copy(pendingSyncCandidates = null) }
        if (selected.isEmpty()) return

        var updatedCount = 0
        var addedCount = 0
        val current = _uiState.value.schedules.toMutableList()
        val toAdd = mutableListOf<ScheduleItem>()
        val toUpsertCloud = mutableListOf<Pair<ScheduleItem, Boolean>>()

        for (cand in selected) {
            if (cand.targetScheduleId != null) {
                val idx = current.indexOfFirst { it.id == cand.targetScheduleId }
                if (idx >= 0) {
                    val updatedItem = current[idx].copy(note = cand.proposedNote)
                    current[idx] = updatedItem
                    toUpsertCloud += updatedItem to false
                    updatedCount++
                }
            } else {
                val newItem = ScheduleItem(
                    id = UUID.randomUUID().toString(),
                    subject = cand.subject,
                    examDateMillis = ScheduleCalculator.normalizeDateToLocalMidnight(cand.examDateMillis),
                    startPeriod = cand.startPeriod,
                    endPeriod = cand.endPeriod,
                    note = cand.proposedNote
                )
                toAdd += newItem
                toUpsertCloud += newItem to true
                addedCount++
            }
        }

        val finalList = toAdd + current
        persistLocalSchedules(finalList)

        val summary = buildList {
            if (updatedCount > 0) add("cập nhật phòng $updatedCount ca")
            if (addedCount > 0) add("thêm mới $addedCount ca")
        }.joinToString(", ")
        emitMessage("Đã $summary")

        val uid = _uiState.value.authUser?.uid
        if (uid != null && firebase.isConfigured) {
            viewModelScope.launch {
                toUpsertCloud.forEach { (item, isNew) ->
                    firebase.upsertSchedule(uid, item, isNew)
                }
            }
        }
    }

    fun exportExcelAndShare() {
        val schedules = _uiState.value.schedules
        if (schedules.isEmpty()) {
            emitMessage("Không có dữ liệu để xuất")
            return
        }
        viewModelScope.launch {
            val fileResult = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(getApplication<Application>().cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, "lich_coi_thi_sotay.xlsx")
                    FileOutputStream(file).use { out ->
                        XlsxHelper.writeSchedulesToXlsx(schedules, out)
                    }
                    file
                }
            }
            fileResult.onSuccess { file ->
                shareCacheFile(
                    file = file,
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    title = "Xuất lịch coi thi Excel"
                )
            }.onFailure {
                emitMessage("Lỗi xuất Excel: ${it.localizedMessage}")
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        val state = _uiState.value
        val json = BackupAndExportHelper.exportBackupJson(
            schedules = state.schedules,
            schoolSettings = state.schoolSettings,
            incomeSettings = state.incomeSettings
        )
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Không ghi được file sao lưu")
                }
            }
            res.onSuccess { emitMessage("Đã lưu bản sao JSON thành công") }
                .onFailure { emitMessage("Lỗi sao lưu: ${it.localizedMessage}") }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    } ?: error("Không đọc được file JSON")
                    BackupAndExportHelper.parseBackupJson(text)
                        ?: error("File JSON không hợp lệ")
                }
            }
            parsed.onSuccess { backup ->
                persistLocalSchedules(backup.schedules)
                backup.schoolSettings?.let {
                    store.saveSchoolSettings(it)
                    _uiState.update { st -> st.copy(schoolSettings = it) }
                }
                backup.incomeSettings?.let {
                    store.saveIncomeSettings(it)
                    _uiState.update { st -> st.copy(incomeSettings = it) }
                }
                refreshSideEffects()
                emitMessage("Đã khôi phục ${backup.schedules.size} lịch thi")

                val uid = _uiState.value.authUser?.uid
                if (uid != null && firebase.isConfigured) {
                    firebase.replaceAllFromBackup(
                        uid = uid,
                        schedules = backup.schedules,
                        schoolSettings = backup.schoolSettings,
                        incomeSettings = backup.incomeSettings
                    )
                }
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Lỗi khôi phục file JSON")
            }
        }
    }

    fun shareIcsForSchedules(schedules: List<ScheduleItem>, fileName: String) {
        if (schedules.isEmpty()) {
            emitMessage("Không có dữ liệu lịch để xuất")
            return
        }
        val timeMap = ScheduleCalculator.activeTimeMap(_uiState.value.schoolSettings)
        viewModelScope.launch {
            val fileRes = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(getApplication<Application>().cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file.writeText(BackupAndExportHelper.generateIcsContent(schedules, timeMap), Charsets.UTF_8)
                    file
                }
            }
            fileRes.onSuccess { file ->
                shareCacheFile(file, "text/calendar", "Đồng bộ lịch (.ics)")
            }.onFailure {
                emitMessage("Lỗi tạo file .ics")
            }
        }
    }

    fun exportCurrentIncomePdf() {
        val state = _uiState.value
        val selectedMonthKey = state.incomeSelectedMonth
        val showDates = state.incomeShowDates
        val summary = ScheduleCalculator.computeIncomeSummary(
            schedules = state.schedules,
            selectedMonthKey = selectedMonthKey,
            settings = state.incomeSettings
        )
        if (summary.breakdown.isEmpty()) {
            emitMessage("Không có dữ liệu thu nhập trong giai đoạn đã chọn")
            return
        }
        val periodLabel = if (selectedMonthKey == "all") "Tất cả thời gian" else ScheduleCalculator.formatMonthLabel(selectedMonthKey)
        val userName = state.authUser?.displayName ?: "Giảng viên"
        val userEmail = state.authUser?.email.orEmpty()

        viewModelScope.launch {
            val fileRes = withContext(Dispatchers.IO) {
                runCatching {
                    PdfReportExporter.exportIncomePdf(
                        context = getApplication(),
                        userName = userName,
                        userEmail = userEmail,
                        periodLabel = periodLabel,
                        showDates = showDates,
                        summary = summary
                    )
                }
            }
            fileRes.onSuccess { file ->
                shareCacheFile(file, "application/pdf", "Báo cáo thu nhập PDF")
            }.onFailure {
                emitMessage("Lỗi xuất PDF: ${it.localizedMessage}")
            }
        }
    }

    fun checkForUpdates(manual: Boolean, minIntervalMs: Long? = null) {
        if (_uiState.value.checkingUpdate) return
        _uiState.update { it.copy(checkingUpdate = true) }
        viewModelScope.launch {
            val interval = minIntervalMs ?: if (manual) 0L else (12L * 60L * 60L * 1000L)
            val res = withContext(Dispatchers.IO) {
                GitHubUpdateChecker.checkLatestRelease(
                    context = getApplication(),
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
                    manual = manual,
                    minIntervalMs = interval
                )
            }
            _uiState.update { it.copy(checkingUpdate = false) }
            when (res) {
                is GitHubUpdateChecker.CheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(availableUpdate = res.release, latestFoundUpdate = res.release)
                    }
                }
                is GitHubUpdateChecker.CheckResult.UpToDate -> {
                    _uiState.update { it.copy(latestFoundUpdate = null) }
                    if (manual) emitMessage("Bạn đang dùng phiên bản mới nhất (${BuildConfig.VERSION_NAME})")
                }
                is GitHubUpdateChecker.CheckResult.Error -> {
                    if (manual) emitMessage("Kiểm tra cập nhật: ${res.reason}")
                }
                GitHubUpdateChecker.CheckResult.SkippedOrThrottled -> Unit
            }
        }
    }

    fun checkForUpdatesOnSettingsOpen() {
        if (_uiState.value.availableUpdate != null || _uiState.value.checkingUpdate) return
        checkForUpdates(manual = false, minIntervalMs = 60_000L)
    }

    fun reopenDiscoveredUpdate() {
        val found = _uiState.value.latestFoundUpdate
        if (found != null) {
            _uiState.update { it.copy(availableUpdate = found) }
        } else {
            checkForUpdates(manual = true)
        }
    }

    fun dismissUpdateDialog(skipTag: Boolean) {
        val tag = _uiState.value.availableUpdate?.tagName
        if (skipTag && !tag.isNullOrBlank()) {
            GitHubUpdateChecker.markTagSkipped(getApplication(), tag)
        }
        _uiState.update { it.copy(availableUpdate = null) }
    }

    fun getGoogleWebClientId(): String? = firebase.getDefaultWebClientId()

    fun signInWithGoogleToken(idToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            firebase.signInWithGoogleIdToken(idToken)
                .onSuccess { user ->
                    _uiState.update { it.copy(authUser = user, isSyncing = false) }
                    attachFirebaseIfSignedIn()
                    emitMessage("Chào mừng trở lại, ${user.displayName}")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSyncing = false) }
                    emitMessage("Đăng nhập thất bại: ${err.localizedMessage}")
                }
        }
    }

    fun signOut() {
        listenerDetacher?.invoke()
        listenerDetacher = null
        firebase.signOut()
        _uiState.update { it.copy(authUser = null, isSyncing = false) }
        emitMessage("Đã đăng xuất khỏi tài khoản Cloud")
    }

    private fun attachFirebaseIfSignedIn() {
        val uid = _uiState.value.authUser?.uid ?: return
        if (!firebase.isConfigured) return
        listenerDetacher?.invoke()
        _uiState.update { it.copy(isSyncing = true) }
        listenerDetacher = firebase.listenUserData(
            uid = uid,
            onSchedules = { cloudSchedules ->
                persistLocalSchedules(cloudSchedules)
                _uiState.update { it.copy(isSyncing = false) }
            },
            onSchoolSettings = { school ->
                store.saveSchoolSettings(school)
                _uiState.update { it.copy(schoolSettings = school) }
                refreshSideEffects()
            },
            onIncomeSettings = { income ->
                store.saveIncomeSettings(income)
                _uiState.update { it.copy(incomeSettings = income) }
            },
            onError = { err ->
                _uiState.update { it.copy(isSyncing = false) }
                emitMessage(err)
            }
        )
    }

    private fun persistLocalSchedules(list: List<ScheduleItem>) {
        store.saveSchedules(list)
        initIncomeMonthDefault(list)
        _uiState.update { it.copy(schedules = list) }
        refreshSideEffects()
    }

    private fun refreshSideEffects() {
        val app = getApplication<Application>()
        val state = _uiState.value
        val timeMap = ScheduleCalculator.activeTimeMap(state.schoolSettings)
        ExamReminderScheduler.rescheduleAll(app, state.schedules, timeMap, state.reminderSettings)
        NextExamWidgetProvider.refreshAll(app)
    }

    private fun shareCacheFile(file: File, mimeType: String, title: String) {
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(chooser)
    }

    private fun emitMessage(msg: String) {
        _messages.tryEmit(UiBannerMessage(msg))
    }

    override fun onCleared() {
        listenerDetacher?.invoke()
        super.onCleared()
    }

    fun subjectSuggestions(): List<String> {
        val set = linkedSetOf<String>()
        set.addAll(TkbDefaults.defaultSubjects)
        _uiState.value.schedules.forEach { set.add(it.subject) }
        return set.toList()
    }

    fun activeTimeMap(): Map<Int, PeriodTimeSlot> =
        ScheduleCalculator.activeTimeMap(_uiState.value.schoolSettings)
}
