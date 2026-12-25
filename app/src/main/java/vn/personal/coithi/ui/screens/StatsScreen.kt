package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalCoithiPalette

private enum class WebStatsTab(val label: String) {
    HISTORY("Lịch sử coi thi"),
    SUMMARY("Bảng tổng hợp 6 tháng")
}

private enum class StatsSortCol { DATE, SESSIONS, PERIODS }

/**
 * Mirrors Web `src/app/admin/stats/page.tsx`: 2 pill tabs ("Lịch sử coi thi" timeline with
 * circular date badges & "Bảng tổng hợp 6 tháng" sortable table).
 */
@Composable
fun StatsScreen(
    state: CoithiUiState,
    onDeleteSchedule: (ScheduleItem) -> Unit
) {
    val palette = LocalCoithiPalette.current
    val timeMap = remember(state.schoolSettings) {
        ScheduleCalculator.activeTimeMap(state.schoolSettings)
    }

    var activeTab by remember { mutableStateOf(WebStatsTab.HISTORY) }
    var selectedHistoryMonth by remember { mutableStateOf("all") }
    var initializedMonth by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ScheduleItem?>(null) }

    var sortCol by remember { mutableStateOf(StatsSortCol.DATE) }
    var sortAsc by remember { mutableStateOf(false) }

    val pastList = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.pastSchedules(state.schedules, state.nowMillis, timeMap)
    }
    val historyMonths = remember(pastList) {
        pastList.map { ScheduleCalculator.monthKey(it.examDateMillis) }.distinct().sortedDescending()
    }

    LaunchedEffect(historyMonths) {
        if (!initializedMonth && historyMonths.isNotEmpty()) {
            selectedHistoryMonth = historyMonths.first()
            initializedMonth = true
        }
    }

    val filteredHistory = remember(pastList, selectedHistoryMonth) {
        if (selectedHistoryMonth == "all") pastList
        else pastList.filter { ScheduleCalculator.monthKey(it.examDateMillis) == selectedHistoryMonth }
    }
    val groupedHistory = remember(filteredHistory) {
        filteredHistory.groupBy { ScheduleCalculator.monthKey(it.examDateMillis) }
    }

    val rawSixMonthStats = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.computeSixMonthStats(state.schedules, state.nowMillis, timeMap)
    }
    val sortedStats = remember(rawSixMonthStats, sortCol, sortAsc) {
        val comparator = when (sortCol) {
            StatsSortCol.DATE -> compareBy<vn.personal.coithi.data.MonthlyStat> { it.year * 12 + it.month }
            StatsSortCol.SESSIONS -> compareBy { it.sessions }
            StatsSortCol.PERIODS -> compareBy { it.periods }
        }
        val list = rawSixMonthStats.sortedWith(comparator)
        if (sortAsc) list else list.reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pill tab bar matching stats/page.tsx
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.pillTrack,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WebStatsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.card else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier.clickable { activeTab = tab }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (tab == WebStatsTab.HISTORY) Icons.Outlined.History else Icons.Outlined.BarChart,
                                    contentDescription = null,
                                    tint = if (selected) palette.textPrimary else palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) palette.textPrimary else palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == WebStatsTab.HISTORY) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // Header Card
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.blue.copy(alpha = 0.1f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            tint = palette.blue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Lịch sử coi thi",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Dòng thời gian các ca thi đã hoàn thành",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            if (historyMonths.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedHistoryMonth == "all",
                                        onClick = { selectedHistoryMonth = "all" },
                                        label = { Text("Tất cả thời gian") }
                                    )
                                    historyMonths.forEach { m ->
                                        FilterChip(
                                            selected = selectedHistoryMonth == m,
                                            onClick = { selectedHistoryMonth = m },
                                            label = { Text(ScheduleCalculator.formatMonthLabel(m)) }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = palette.border)

                        if (filteredHistory.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 16.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Không có dữ liệu", fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Bạn chưa có lịch sử coi thi nào trong khoảng thời gian này.",
                                    fontSize = 12.5.sp,
                                    color = palette.textSecondary
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                groupedHistory.entries.sortedByDescending { it.key }.forEach { (monthKey, group) ->
                                    Text(
                                        text = ScheduleCalculator.formatMonthLabel(monthKey),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    group.forEachIndexed { idx, s ->
                                        val (dayNum, dayLabel, isWeekend) = ScheduleCalculator.dayBadge(s.examDateMillis)
                                        val prev = if (idx > 0) group[idx - 1] else null
                                        val showDate = prev == null || ScheduleCalculator.dayBadge(prev.examDateMillis).first != dayNum

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.width(46.dp)
                                            ) {
                                                if (showDate) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isWeekend) palette.crimsonSoft else palette.card,
                                                        border = BorderStroke(1.dp, palette.border),
                                                        modifier = Modifier.size(42.dp)
                                                    ) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = dayNum,
                                                                fontSize = 14.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = if (isWeekend) palette.crimson else palette.textPrimary
                                                            )
                                                            Text(
                                                                text = dayLabel,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isWeekend) palette.crimson else palette.textSecondary
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = palette.border,
                                                        modifier = Modifier.size(9.dp)
                                                    ) {}
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = palette.card,
                                                border = BorderStroke(1.dp, palette.border),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = s.subject,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = palette.textPrimary
                                                            )
                                                            if (s.isPriority) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(4.dp),
                                                                    color = palette.crimsonSoft
                                                                ) {
                                                                    Text(
                                                                        text = "Ưu tiên",
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                        color = palette.crimson,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                Icons.Outlined.Schedule,
                                                                contentDescription = null,
                                                                tint = palette.textSecondary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = ScheduleCalculator.formatScheduleTimeLine(s, timeMap),
                                                                fontSize = 11.5.sp,
                                                                color = palette.textSecondary
                                                            )
                                                        }
                                                        if (s.note.isNotBlank()) {
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = s.note,
                                                                fontSize = 11.5.sp,
                                                                color = palette.gold
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { deleteTarget = s },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Xóa khỏi lịch sử",
                                                            tint = palette.textSecondary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val totalSessions = sortedStats.sumOf { it.sessions }
            val totalPeriods = sortedStats.sumOf { it.periods }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.blue.copy(alpha = 0.1f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.BarChart,
                                        contentDescription = null,
                                        tint = palette.blue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Bảng tổng hợp 6 tháng",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Thống kê số buổi và số tiết đã coi thi",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.cardAlt)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#", fontSize = 12.sp, color = palette.textSecondary, modifier = Modifier.width(26.dp))
                            SortableHeader(
                                label = "Thời gian",
                                active = sortCol == StatsSortCol.DATE,
                                asc = sortAsc,
                                onClick = {
                                    if (sortCol == StatsSortCol.DATE) sortAsc = !sortAsc
                                    else { sortCol = StatsSortCol.DATE; sortAsc = false }
                                },
                                modifier = Modifier.weight(1.3f)
                            )
                            SortableHeader(
                                label = "Số buổi",
                                active = sortCol == StatsSortCol.SESSIONS,
                                asc = sortAsc,
                                onClick = {
                                    if (sortCol == StatsSortCol.SESSIONS) sortAsc = !sortAsc
                                    else { sortCol = StatsSortCol.SESSIONS; sortAsc = false }
                                },
                                modifier = Modifier.weight(0.9f)
                            )
                            SortableHeader(
                                label = "Số tiết",
                                active = sortCol == StatsSortCol.PERIODS,
                                asc = sortAsc,
                                onClick = {
                                    if (sortCol == StatsSortCol.PERIODS) sortAsc = !sortAsc
                                    else { sortCol = StatsSortCol.PERIODS; sortAsc = false }
                                },
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        sortedStats.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}", fontSize = 12.5.sp, color = palette.textSecondary, modifier = Modifier.width(26.dp))
                                Text(row.monthLabel, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, modifier = Modifier.weight(1.3f))
                                Text("${row.sessions} buổi", fontSize = 13.sp, color = palette.textSecondary, style = TextStyle(fontFeatureSettings = "tnum"), modifier = Modifier.weight(0.9f))
                                Text("${row.periods} tiết", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.blue, style = TextStyle(fontFeatureSettings = "tnum"), modifier = Modifier.weight(0.9f))
                            }
                            HorizontalDivider(color = palette.separator)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.cardAlt)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("∑", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.width(26.dp))
                            Text("TỔNG CỘNG 6 THÁNG", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary, modifier = Modifier.weight(1.3f))
                            Text("$totalSessions buổi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, modifier = Modifier.weight(0.9f))
                            Text("$totalPeriods tiết", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.blue, modifier = Modifier.weight(0.9f))
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa khỏi lịch sử?") },
            text = { Text("Hành động này sẽ xóa ca thi \"${target.subject}\" vĩnh viễn và không thể hoàn tác.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = palette.crimson),
                    onClick = {
                        onDeleteSchedule(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun SortableHeader(
    label: String,
    active: Boolean,
    asc: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCoithiPalette.current
    val arrow = if (!active) "↕" else if (asc) "▲" else "▼"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = "$label $arrow",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) palette.blue else palette.textSecondary
        )
    }
}
