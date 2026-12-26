package vn.personal.coithi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.BackupAndExportHelper
import vn.personal.coithi.data.CountdownState
import vn.personal.coithi.data.CountdownUrgency
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleFilter
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalSemanticTokens
import vn.personal.coithi.ui.theme.ScreenWidthTier
import vn.personal.coithi.ui.theme.isReduceMotionEnabled

@Composable
fun DashboardScreen(
    state: CoithiUiState,
    widthTier: ScreenWidthTier,
    listState: LazyListState,
    showExportIcsDialog: Boolean,
    showDeleteUpcomingDialog: Boolean,
    onDismissExportIcsDialog: () -> Unit,
    onDismissDeleteUpcomingDialog: () -> Unit,
    onSelectFilter: (ScheduleFilter) -> Unit,
    onOpenAddSchedule: () -> Unit,
    onOpenImportExcel: () -> Unit,
    onOpenScanOneUni: () -> Unit,
    onQuickUpdateRoom: (ScheduleItem, String) -> Unit,
    onCopySchedule: (String) -> Unit,
    onEditSchedule: (ScheduleItem) -> Unit,
    onDeleteSchedule: (ScheduleItem) -> Unit,
    onExportIcs: (List<ScheduleItem>, String) -> Unit,
    onDeleteUpcomingByMonths: (Set<String>) -> Unit,
    onConfirmExcelImport: () -> Unit,
    onDismissExcelImport: () -> Unit,
    onToggleSyncCandidate: (String) -> Unit,
    onConfirmSyncCandidates: () -> Unit,
    onDismissSyncCandidates: () -> Unit
) {
    val semantic = LocalSemanticTokens.current
    val context = LocalContext.current
    val timeMap = remember(state.schoolSettings) {
        ScheduleCalculator.activeTimeMap(state.schoolSettings)
    }

    val upcomingAll = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.upcomingSchedules(state.schedules, state.nowMillis, timeMap)
    }
    val dayInsights = remember(state.schedules) {
        ScheduleCalculator.computeDayInsights(state.schedules)
    }
    val roomSuggestions = remember(state.schedules) {
        ScheduleCalculator.extractRoomSuggestions(state.schedules)
    }
    val nextUpcoming = upcomingAll.firstOrNull()
    val countdown = remember(nextUpcoming, state.nowMillis, timeMap) {
        ScheduleCalculator.computeCountdown(nextUpcoming, state.nowMillis, timeMap)
    }
    val filteredUpcoming = remember(upcomingAll, state.scheduleFilter, state.nowMillis) {
        ScheduleCalculator.filterUpcoming(upcomingAll, state.scheduleFilter, state.nowMillis)
    }
    val grouped = remember(filteredUpcoming) {
        filteredUpcoming.groupBy { ScheduleCalculator.monthKey(it.examDateMillis) }
    }

    var deleteTarget by remember { mutableStateOf<ScheduleItem?>(null) }
    var quickRoomTarget by remember { mutableStateOf<ScheduleItem?>(null) }

    val openGoogleCalendar: (ScheduleItem) -> Unit = { item ->
        val url = BackupAndExportHelper.buildGoogleCalendarUrl(item, timeMap)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    if (widthTier == ScreenWidthTier.EXPANDED) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeroCountdownSection(
                    nextUpcoming = nextUpcoming,
                    countdown = countdown,
                    timeMap = timeMap,
                    semantic = semantic
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FilterSegmentBar(
                    selectedFilter = state.scheduleFilter,
                    allCount = upcomingAll.size,
                    onSelectFilter = onSelectFilter
                )
                if (state.scanningOneUni) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredUpcoming.isEmpty()) {
                        item {
                            DashboardEmptyState(
                                hasTotalSchedules = state.schedules.isNotEmpty(),
                                onAddSchedule = onOpenAddSchedule,
                                onImportExcel = onOpenImportExcel,
                                onScanOneUni = onOpenScanOneUni
                            )
                        }
                    } else {
                        grouped.forEach { (monthKey, itemsInMonth) ->
                            item(key = "header_$monthKey") {
                                MonthGroupHeader(monthKey = monthKey, count = itemsInMonth.size)
                            }
                            items(itemsInMonth, key = { it.id }) { schedule ->
                                ScheduleItemCard(
                                    schedule = schedule,
                                    timeMap = timeMap,
                                    insight = dayInsights[schedule.id],
                                    onQuickRoomClick = { quickRoomTarget = schedule },
                                    onCopySummary = {
                                        onCopySchedule(ScheduleCalculator.formatShareSummary(schedule, timeMap))
                                    },
                                    onAddGoogleCalendar = { openGoogleCalendar(schedule) },
                                    onExportSingleIcs = {
                                        onExportIcs(listOf(schedule), "lich_coi_thi_${schedule.id.take(8)}.ics")
                                    },
                                    onEdit = { onEditSchedule(schedule) },
                                    onDelete = { deleteTarget = schedule }
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.scanningOneUni) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                HeroCountdownSection(
                    nextUpcoming = nextUpcoming,
                    countdown = countdown,
                    timeMap = timeMap,
                    semantic = semantic
                )
            }

            item {
                FilterSegmentBar(
                    selectedFilter = state.scheduleFilter,
                    allCount = upcomingAll.size,
                    onSelectFilter = onSelectFilter
                )
            }

            if (filteredUpcoming.isEmpty()) {
                item {
                    DashboardEmptyState(
                        hasTotalSchedules = state.schedules.isNotEmpty(),
                        onAddSchedule = onOpenAddSchedule,
                        onImportExcel = onOpenImportExcel,
                        onScanOneUni = onOpenScanOneUni
                    )
                }
            } else {
                grouped.forEach { (monthKey, itemsInMonth) ->
                    item(key = "header_$monthKey") {
                        MonthGroupHeader(monthKey = monthKey, count = itemsInMonth.size)
                    }
                    items(itemsInMonth, key = { it.id }) { schedule ->
                        ScheduleItemCard(
                            schedule = schedule,
                            timeMap = timeMap,
                            insight = dayInsights[schedule.id],
                            onQuickRoomClick = { quickRoomTarget = schedule },
                            onCopySummary = {
                                onCopySchedule(ScheduleCalculator.formatShareSummary(schedule, timeMap))
                            },
                            onAddGoogleCalendar = { openGoogleCalendar(schedule) },
                            onExportSingleIcs = {
                                onExportIcs(listOf(schedule), "lich_coi_thi_${schedule.id.take(8)}.ics")
                            },
                            onEdit = { onEditSchedule(schedule) },
                            onDelete = { deleteTarget = schedule }
                        )
                    }
                }
            }
        }
    }

    // Confirm single delete
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa lịch coi thi?") },
            text = {
                Text(
                    "Bạn có chắc muốn xóa lịch môn \"${target.subject}\" ngày ${
                        ScheduleCalculator.formatShortDate(target.examDateMillis)
                    }?"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteSchedule(target)
                        deleteTarget = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    // Export .ICS multi-month dialog
    if (showExportIcsDialog) {
        val monthCounts = remember(upcomingAll) {
            upcomingAll.groupingBy { ScheduleCalculator.monthKey(it.examDateMillis) }.eachCount()
        }
        var selectedMonths by remember(upcomingAll) { mutableStateOf(monthCounts.keys.toSet()) }

        AlertDialog(
            onDismissRequest = onDismissExportIcsDialog,
            title = { Text("Xuất lịch (.ics)") },
            text = {
                if (monthCounts.isEmpty()) {
                    Text("Không có lịch sắp tới để xuất.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = "Chọn tháng cần xuất sang Lịch:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        monthCounts.keys.sorted().forEach { m ->
                            val checked = m in selectedMonths
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        selectedMonths = if (checked) selectedMonths - m else selectedMonths + m
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${ScheduleCalculator.formatMonthLabel(m)} (${monthCounts[m]} lịch)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedMonths.isNotEmpty() && upcomingAll.isNotEmpty(),
                    onClick = {
                        val picked = upcomingAll.filter { ScheduleCalculator.monthKey(it.examDateMillis) in selectedMonths }
                        onExportIcs(picked, "lich_coi_thi_sap_toi.ics")
                        onDismissExportIcsDialog()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Xuất file .ics")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissExportIcsDialog,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Đóng")
                }
            }
        )
    }

    // Delete upcoming by month dialog
    if (showDeleteUpcomingDialog) {
        val monthCounts = remember(upcomingAll) {
            upcomingAll.groupingBy { ScheduleCalculator.monthKey(it.examDateMillis) }.eachCount()
        }
        var selectedMonths by remember(upcomingAll) { mutableStateOf(emptySet<String>()) }

        AlertDialog(
            onDismissRequest = onDismissDeleteUpcomingDialog,
            title = { Text("Xóa lịch sắp tới theo tháng") },
            text = {
                if (monthCounts.isEmpty()) {
                    Text("Không có lịch sắp tới nào.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        monthCounts.keys.sorted().forEach { m ->
                            val checked = m in selectedMonths
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        selectedMonths = if (checked) selectedMonths - m else selectedMonths + m
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${ScheduleCalculator.formatMonthLabel(m)} (${monthCounts[m]} lịch)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedMonths.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteUpcomingByMonths(selectedMonths)
                        onDismissDeleteUpcomingDialog()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Xóa đã chọn")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDeleteUpcomingDialog,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    // Excel import preview dialog
    val importPreview = state.pendingExcelImport
    if (importPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissExcelImport,
            title = { Text("Xem trước nhập Excel (${importPreview.size} lịch)") },
            text = {
                Column(
                    modifier = Modifier
                        .height(260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    importPreview.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ScheduleCalculator.formatShortDate(item.examDateMillis)} • ${
                                        ScheduleCalculator.formatScheduleTimeLine(item, timeMap)
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmExcelImport,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Nhập vào lịch")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissExcelImport,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    // 1-Tap Quick Room / Note Editor Dialog
    quickRoomTarget?.let { target ->
        var noteText by remember(target.id) { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { quickRoomTarget = null },
            title = { Text("Cập nhật phòng thi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.subject} • ${ScheduleCalculator.formatShortDate(target.examDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Phòng thi / Ghi chú") },
                        placeholder = { Text("Ví dụ: Phòng X11.04") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (roomSuggestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            roomSuggestions.forEach { suggestion ->
                                FilterChip(
                                    selected = noteText == suggestion,
                                    onClick = { noteText = suggestion },
                                    label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onQuickUpdateRoom(target, noteText)
                        quickRoomTarget = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Lưu phòng")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { quickRoomTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Đóng")
                }
            }
        )
    }

    // OneUni / Calendar Room Sync Preview Dialog
    val syncCandidates = state.pendingSyncCandidates
    if (syncCandidates != null) {
        val selectedCount = syncCandidates.count { it.selected }
        AlertDialog(
            onDismissRequest = onDismissSyncCandidates,
            title = { Text("Kết quả đồng bộ (${syncCandidates.size} ca)") },
            text = {
                Column(
                    modifier = Modifier
                        .height(300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    syncCandidates.forEach { cand ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (cand.selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleSyncCandidate(cand.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(checked = cand.selected, onCheckedChange = null)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (cand.isRoomUpdate) semantic.successContainer
                                            else MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = if (cand.isRoomUpdate) "Cập nhật phòng" else "Thêm ca mới",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (cand.isRoomUpdate) semantic.onSuccessContainer
                                                else MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = cand.sourceLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = cand.subject,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${ScheduleCalculator.formatShortDate(cand.examDateMillis)} • Tiết ${cand.startPeriod} - ${cand.endPeriod}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (cand.proposedNote.isNotBlank()) {
                                        Text(
                                            text = cand.proposedNote,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedCount > 0,
                    onClick = onConfirmSyncCandidates,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Áp dụng ($selectedCount)")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissSyncCandidates,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun HeroCountdownSection(
    nextUpcoming: ScheduleItem?,
    countdown: CountdownState,
    timeMap: Map<Int, PeriodTimeSlot>,
    semantic: vn.personal.coithi.ui.theme.SemanticTokens
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }
    val pulseAlpha = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "hero_live_dot")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        anim
    }

    if (nextUpcoming != null) {
        val heroColors = when (countdown.urgency) {
            CountdownUrgency.ONGOING -> listOf(Color(0xFF7F1D1D), semantic.brandCrimson, semantic.brandAmber)
            CountdownUrgency.URGENT -> listOf(Color(0xFF92400E), semantic.warning, semantic.brandAmber)
            CountdownUrgency.NORMAL -> listOf(semantic.navyHeroStart, Color(0xFF00326B), semantic.brandAzure)
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.background(Brush.linearGradient(heroColors))) {
                if (countdown.urgency == CountdownUrgency.NORMAL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandAzure))
                        Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandCrimson))
                        Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandAmber))
                    }
                }
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = semantic.heroAccentText.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, semantic.heroAccentText.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(
                                            when (countdown.urgency) {
                                                CountdownUrgency.ONGOING -> semantic.brandCrimson
                                                CountdownUrgency.URGENT -> semantic.heroAccentText
                                                CountdownUrgency.NORMAL -> semantic.brandAmber
                                            }
                                        )
                                )
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = semantic.heroAccentText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Sắp tới",
                                    color = semantic.heroAccentText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = ScheduleCalculator.formatShortDate(nextUpcoming.examDateMillis),
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Text(
                        text = nextUpcoming.subject,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFDBEAFE),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ScheduleCalculator.formatScheduleTimeLine(nextUpcoming, timeMap),
                                color = Color(0xFFDBEAFE),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val roomPart = nextUpcoming.note.trim()
                        if (roomPart.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MeetingRoom,
                                    contentDescription = null,
                                    tint = semantic.heroAccentText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = roomPart,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = "Đếm ngược",
                                tint = Color(0xFFDBEAFE),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = countdown.text,
                                color = semantic.heroAccentText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandAzure))
                    Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandCrimson))
                    Box(modifier = Modifier.weight(1f).height(4.dp).background(semantic.brandAmber))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Chưa có lịch thi sắp tới",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSegmentBar(
    selectedFilter: ScheduleFilter,
    allCount: Int,
    onSelectFilter: (ScheduleFilter) -> Unit
) {
    val filters = ScheduleFilter.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        filters.forEachIndexed { index, filter ->
            val label = when (filter) {
                ScheduleFilter.ALL -> "Tất cả ($allCount)"
                ScheduleFilter.WEEK -> "Tuần"
                ScheduleFilter.MONTH -> "Tháng"
            }
            SegmentedButton(
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = filters.size),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardEmptyState(
    hasTotalSchedules: Boolean,
    onAddSchedule: () -> Unit,
    onImportExcel: () -> Unit,
    onScanOneUni: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.EventNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = if (!hasTotalSchedules) "Chưa có lịch coi thi" else "Không có lịch trong khung này",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple("Thêm", Icons.Outlined.Add, onAddSchedule),
                    Triple("Excel", Icons.Outlined.UploadFile, onImportExcel),
                    Triple("OneUni", Icons.Outlined.DocumentScanner, onScanOneUni)
                ).forEachIndexed { idx, (label, icon, action) ->
                    Surface(
                        onClick = action,
                        shape = RoundedCornerShape(16.dp),
                        color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (idx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (idx == 0) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (idx == 0) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGroupHeader(monthKey: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = ScheduleCalculator.formatMonthLabel(monthKey),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ScheduleItemCard(
    schedule: ScheduleItem,
    timeMap: Map<Int, PeriodTimeSlot>,
    insight: ScheduleCalculator.ScheduleDayInsight?,
    onQuickRoomClick: () -> Unit,
    onCopySummary: () -> Unit,
    onAddGoogleCalendar: () -> Unit,
    onExportSingleIcs: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalSemanticTokens.current
    val (dayNum, dowLabel, isWeekend) = remember(schedule.examDateMillis) {
        ScheduleCalculator.dayBadge(schedule.examDateMillis)
    }
    val accentBarColor = when {
        schedule.isPriority -> semantic.brandAmber
        isWeekend -> semantic.brandCrimson
        else -> semantic.brandAzure
    }
    val badgeBg = when {
        schedule.isPriority -> MaterialTheme.colorScheme.tertiaryContainer
        isWeekend -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = when {
        schedule.isPriority -> MaterialTheme.colorScheme.onTertiaryContainer
        isWeekend -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (schedule.isPriority) semantic.brandAmber.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentBarColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Day badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = badgeBg,
                    modifier = Modifier.size(width = 50.dp, height = 56.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dayNum,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeFg,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = dowLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg.copy(alpha = 0.85f)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = schedule.subject,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (schedule.isPriority) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Ưu tiên",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .size(13.dp)
                                )
                            }
                        }
                        if (insight?.hasConflict == true) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = "Trùng tiết",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Trùng",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else if ((insight?.sameDayCount ?: 0) >= 2) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Layers,
                                        contentDescription = "Số ca trong ngày",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${insight!!.shiftIndex}/${insight.sameDayCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = ScheduleCalculator.formatScheduleTimeLine(schedule, timeMap),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (insight?.hasConflict == true && !insight.conflictSubject.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = insight.conflictSubject,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 1-tap Room / Note Quick Action (>= 48dp touch target)
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onQuickRoomClick)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (schedule.note.isNotBlank()) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MeetingRoom,
                                    contentDescription = "Phòng thi",
                                    tint = if (schedule.note.isNotBlank()) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = schedule.note.ifBlank { "+ Phòng thi" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (schedule.note.isBlank()) FontWeight.Bold else FontWeight.Medium,
                                    fontStyle = if (schedule.note.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                                    color = if (schedule.note.isNotBlank()) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 48dp minimum touch targets for all icon card actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddGoogleCalendar) {
                        Icon(
                            imageVector = Icons.Outlined.EditCalendar,
                            contentDescription = "Thêm vào Google Calendar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onExportSingleIcs) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = "Xuất file .ics",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onCopySummary) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Sao chép lịch",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Sửa lịch",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Xóa lịch",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        }
    }
}
