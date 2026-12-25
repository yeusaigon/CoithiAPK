package vn.personal.coithi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.BackupAndExportHelper
import vn.personal.coithi.data.CountdownUrgency
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleFilter
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalCoithiPalette
import java.util.Calendar

/**
 * Mirrors Web `src/app/admin/dashboard/page.tsx`:
 * - Hero Countdown card (#002147 navy / amber <=2h / crimson ongoing)
 * - Monthly stats widget with "Tạm ẩn / Hiện lại" toggle (3 tiles + Tổng lịch đã lưu)
 * - iOS Segment Control ("Tất cả (N)" / "Tuần này" / "Tháng này")
 * - Month headers + iOS Grouped List cards with Google Calendar, .ICS, Edit, Delete buttons.
 */
@Composable
fun DashboardScreen(
    state: CoithiUiState,
    showExportIcsDialog: Boolean,
    showDeleteUpcomingDialog: Boolean,
    onDismissExportIcsDialog: () -> Unit,
    onDismissDeleteUpcomingDialog: () -> Unit,
    onSelectFilter: (ScheduleFilter) -> Unit,
    onEditSchedule: (ScheduleItem) -> Unit,
    onDeleteSchedule: (ScheduleItem) -> Unit,
    onExportIcs: (List<ScheduleItem>, String) -> Unit,
    onDeleteUpcomingByMonths: (Set<String>) -> Unit,
    onConfirmExcelImport: () -> Unit,
    onDismissExcelImport: () -> Unit
) {
    val palette = LocalCoithiPalette.current
    val context = LocalContext.current
    val timeMap = remember(state.schoolSettings) {
        ScheduleCalculator.activeTimeMap(state.schoolSettings)
    }

    val upcomingAll = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.upcomingSchedules(state.schedules, state.nowMillis, timeMap)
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

    val nowCal = remember(state.nowMillis) {
        Calendar.getInstance().apply { timeInMillis = state.nowMillis }
    }
    val thisMonthKey = remember(state.nowMillis) { ScheduleCalculator.monthKey(state.nowMillis) }
    val thisMonthCount = remember(state.schedules, thisMonthKey) {
        state.schedules.count { ScheduleCalculator.monthKey(it.examDateMillis) == thisMonthKey }
    }
    val thisMonthPriorityCount = remember(state.schedules, thisMonthKey) {
        state.schedules.count { ScheduleCalculator.monthKey(it.examDateMillis) == thisMonthKey && it.isPriority }
    }

    var showStatsCardBody by remember { mutableStateOf(true) }
    var deleteTarget by remember { mutableStateOf<ScheduleItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Countdown Card (matching dashboard/page.tsx)
        item {
            if (nextUpcoming != null) {
                val heroColors = when (countdown.urgency) {
                    CountdownUrgency.ONGOING -> listOf(Color(0xFF800020), Color(0xFF991B1B), Color(0xFFB45309))
                    CountdownUrgency.URGENT -> listOf(Color(0xFFB45309), Color(0xFFC26A1B), Color(0xFFD4AF37))
                    CountdownUrgency.NORMAL -> listOf(Color(0xFF002147), Color(0xFF002B5C), Color(0xFF003366))
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(heroColors))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "LỊCH THI SẮP TỚI",
                                    color = Color(0xFFFFE699),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = ScheduleCalculator.formatShortDate(nextUpcoming.examDateMillis),
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = nextUpcoming.subject,
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFBFDBFE),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ScheduleCalculator.formatScheduleTimeLine(nextUpcoming, timeMap),
                                color = Color(0xFFDBEAFE),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ĐẾM NGƯỢC",
                                    color = Color(0xFFBFDBFE),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = countdown.text,
                                    color = Color(0xFFFFE699),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.navy.copy(alpha = 0.07f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.navy.let { if (palette.isDark) palette.blue else it },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Thư giãn nhé!",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Hiện tại bạn không có lịch coi thi nào sắp tới.",
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // 2. Stats Widget Card (exact match with "Thống kê coi thi" + "Tạm ẩn / Hiện lại")
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "THỐNG KÊ COI THI",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = palette.gold
                            )
                            Text(
                                text = "Tháng ${nowCal.get(Calendar.MONTH) + 1} / ${nowCal.get(Calendar.YEAR)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = if (palette.isDark) palette.textPrimary else palette.navy
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.pillTrack,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.clickable { showStatsCardBody = !showStatsCardBody }
                        ) {
                            Text(
                                text = if (showStatsCardBody) "Tạm ẩn" else "Hiện lại",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (showStatsCardBody) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DashboardStatTile(
                                label = "TỔNG CA",
                                value = "$thisMonthCount",
                                bg = palette.navy.copy(alpha = 0.06f),
                                border = palette.navy.copy(alpha = 0.12f),
                                valueColor = if (palette.isDark) palette.blue else palette.navy,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatTile(
                                label = "SẮP TỚI",
                                value = "${upcomingAll.size}",
                                bg = palette.gold.copy(alpha = 0.07f),
                                border = palette.gold.copy(alpha = 0.14f),
                                valueColor = palette.gold,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatTile(
                                label = "ƯU TIÊN",
                                value = "$thisMonthPriorityCount",
                                bg = palette.emeraldSoft,
                                border = palette.emerald.copy(alpha = 0.2f),
                                valueColor = palette.emerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = palette.separator)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TỔNG LỊCH ĐÃ LƯU:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "${state.schedules.size} ca",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (palette.isDark) palette.textPrimary else palette.navy
                            )
                        }
                    }
                }
            }
        }

        // 3. List Header + iOS Segment Control
        if (upcomingAll.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "DANH SÁCH LỊCH THI",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = palette.textSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF787880).copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ScheduleFilter.entries.forEach { f ->
                                val selected = state.scheduleFilter == f
                                val text = if (f == ScheduleFilter.ALL) "Tất cả (${upcomingAll.size})" else f.label
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) palette.card else Color.Transparent,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectFilter(f) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) palette.textPrimary else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp)
                        ) {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = palette.textSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Không tìm thấy ca thi", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                "Không tìm thấy ca thi nào phù hợp với bộ lọc đã chọn.",
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (monthKey, itemsInMonth) ->
                    val parts = monthKey.split("-")
                    val hdr = if (parts.size == 2) "THÁNG ${parts[1]} / ${parts[0]}" else monthKey
                    item(key = "hdr_$monthKey") {
                        Column {
                            Text(
                                text = hdr,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            HorizontalDivider(color = palette.border)
                        }
                    }

                    // ios-list-group container for the month
                    item(key = "group_$monthKey") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                itemsInMonth.forEachIndexed { idx, s ->
                                    WebScheduleListItem(
                                        schedule = s,
                                        timeMap = timeMap,
                                        onGoogleCalendar = {
                                            val url = BackupAndExportHelper.buildGoogleCalendarUrl(s, timeMap)
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        },
                                        onDownloadIcs = {
                                            val safe = s.subject.replace(Regex("\\s+"), "_")
                                            onExportIcs(listOf(s), "LichCoiThi_$safe.ics")
                                        },
                                        onEdit = { onEditSchedule(s) },
                                        onDelete = { deleteTarget = s }
                                    )
                                    if (idx < itemsInMonth.lastIndex) {
                                        HorizontalDivider(color = palette.separator)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete single confirmation matching modal in dashboard/page.tsx
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa lịch thi này?") },
            text = { Text("Hành động này không thể hoàn tác (${target.subject}).") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = palette.crimson),
                    onClick = {
                        onDeleteSchedule(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Xóa vĩnh viễn")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Đóng") }
            }
        )
    }

    // Export month ICS Dialog
    if (showExportIcsDialog) {
        val months = remember(state.schedules) {
            state.schedules.map { ScheduleCalculator.monthKey(it.examDateMillis) }.distinct().sortedDescending()
        }
        var pickedMonth by remember { mutableStateOf("all") }
        AlertDialog(
            onDismissRequest = onDismissExportIcsDialog,
            title = { Text("Đồng bộ Lịch (.ICS)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tạo file .ICS để nhập lịch thi vào Google Calendar hoặc Outlook:", fontSize = 13.sp)
                    IcsMonthOption("Tất cả thời gian", pickedMonth == "all") { pickedMonth = "all" }
                    months.take(6).forEach { m ->
                        IcsMonthOption(ScheduleCalculator.formatMonthLabel(m), pickedMonth == m) { pickedMonth = m }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val list = if (pickedMonth == "all") state.schedules
                        else state.schedules.filter { ScheduleCalculator.monthKey(it.examDateMillis) == pickedMonth }
                        onExportIcs(list, "lich_coi_thi.ics")
                        onDismissExportIcsDialog()
                    }
                ) {
                    Text("Tải file .ICS")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExportIcsDialog) { Text("Đóng") }
            }
        )
    }

    // Batch Delete Upcoming Dialog
    if (showDeleteUpcomingDialog) {
        val upcomingMonths = remember(upcomingAll) {
            upcomingAll.groupingBy { ScheduleCalculator.monthKey(it.examDateMillis) }.eachCount()
        }
        var selected by remember { mutableStateOf(emptySet<String>()) }
        AlertDialog(
            onDismissRequest = onDismissDeleteUpcomingDialog,
            title = { Text("Dọn dẹp Lịch Sắp Tới") },
            text = {
                if (upcomingMonths.isEmpty()) {
                    Text("Bạn không có lịch sắp tới nào.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chỉ xóa các lịch chưa diễn ra thuộc các tháng bạn chọn:", fontSize = 12.5.sp, color = palette.textSecondary)
                        upcomingMonths.keys.sorted().forEach { m ->
                            val isChecked = m in selected
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (isChecked) selected - m else selected + m
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(checked = isChecked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${ScheduleCalculator.formatMonthLabel(m)} (${upcomingMonths[m]} lịch)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selected.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.gold),
                    onClick = {
                        onDeleteUpcomingByMonths(selected)
                        onDismissDeleteUpcomingDialog()
                    }
                ) {
                    Text("Xóa lịch đã chọn")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteUpcomingDialog) { Text("Đóng") }
            }
        )
    }

    // Excel Import Preview Dialog
    state.pendingExcelImport?.let { candidates ->
        AlertDialog(
            onDismissRequest = onDismissExcelImport,
            title = { Text("Xem trước dữ liệu (${candidates.size} lịch)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Hệ thống sẽ tự động bỏ qua các dòng trùng Môn + Ngày + Tiết bắt đầu.",
                        fontSize = 12.5.sp,
                        color = palette.textSecondary
                    )
                    candidates.take(6).forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.cardAlt,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(item.subject, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${ScheduleCalculator.formatShortDate(item.examDateMillis)} • Tiết ${item.startPeriod}-${item.endPeriod}",
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                    if (candidates.size > 6) {
                        Text("... và ${candidates.size - 6} lịch khác", fontSize = 12.sp, color = palette.textSecondary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = onConfirmExcelImport) {
                    Text("Xác nhận Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExcelImport) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun DashboardStatTile(
    label: String,
    value: String,
    bg: Color,
    border: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalCoithiPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = valueColor,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun WebScheduleListItem(
    schedule: ScheduleItem,
    timeMap: Map<Int, PeriodTimeSlot>,
    onGoogleCalendar: () -> Unit,
    onDownloadIcs: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalCoithiPalette.current
    val (dayNum, dayLabel, isWeekend) = remember(schedule.examDateMillis) {
        ScheduleCalculator.dayBadge(schedule.examDateMillis)
    }
    val dayDisplay = when (dayLabel) {
        "CN" -> "CN"
        "T7" -> "Thứ 7"
        else -> "Thứ ${dayLabel.drop(1)}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isWeekend) palette.gold.copy(alpha = 0.1f) else palette.navy.copy(alpha = 0.06f),
                modifier = Modifier.size(50.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayNum,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isWeekend) palette.gold else if (palette.isDark) palette.blue else palette.navy
                    )
                    Text(
                        text = dayDisplay.uppercase(),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWeekend) palette.gold else palette.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = schedule.subject,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (schedule.isPriority) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.gold.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "ƯU TIÊN",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.gold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.5.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = ScheduleCalculator.formatScheduleTimeLine(schedule, timeMap),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary
                    )
                }
                if (schedule.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = schedule.note,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        color = palette.textSecondary
                    )
                }
            }
        }

        HorizontalDivider(color = palette.separator)

        // Action row mirroring Web buttons (Google Calendar, .ICS, Edit, Delete)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onGoogleCalendar) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Google Lịch", fontSize = 12.sp)
            }
            IconButton(onClick = onDownloadIcs, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.FileDownload, contentDescription = "Tải .ICS", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Sửa", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa", tint = palette.crimson, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun IcsMonthOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalCoithiPalette.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) palette.blue.copy(alpha = 0.1f) else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) palette.blue else palette.textPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}
