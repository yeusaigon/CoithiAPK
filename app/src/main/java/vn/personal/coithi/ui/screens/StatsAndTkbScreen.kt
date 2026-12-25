package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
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
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.data.TkbRow
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalCoithiPalette

private enum class StatsSubTab(val label: String) {
    HISTORY("Lịch sử"),
    SUMMARY("Tổng 6 tháng"),
    TKB("TKB IUH")
}

private enum class TkbTab(val label: String) {
    STUDY("Lý thuyết"),
    EXAM_60("Thi 60 phút"),
    EXAM_90("Thi 90 phút")
}

@Composable
fun StatsAndTkbScreen(
    state: CoithiUiState,
    onDeleteSchedule: (ScheduleItem) -> Unit
) {
    val palette = LocalCoithiPalette.current
    val timeMap = remember(state.schoolSettings) {
        ScheduleCalculator.activeTimeMap(state.schoolSettings)
    }

    var activeTab by remember { mutableStateOf(StatsSubTab.HISTORY) }
    var selectedHistoryMonth by remember { mutableStateOf("all") }
    var tkbTab by remember { mutableStateOf(TkbTab.STUDY) }
    var deleteTarget by remember { mutableStateOf<ScheduleItem?>(null) }

    val pastList = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.pastSchedules(state.schedules, state.nowMillis, timeMap)
    }
    val historyMonths = remember(pastList) {
        pastList.map { ScheduleCalculator.monthKey(it.examDateMillis) }.distinct().sortedDescending()
    }
    val filteredHistory = remember(pastList, selectedHistoryMonth) {
        if (selectedHistoryMonth == "all") pastList
        else pastList.filter { ScheduleCalculator.monthKey(it.examDateMillis) == selectedHistoryMonth }
    }
    val groupedHistory = remember(filteredHistory) {
        filteredHistory.groupBy { ScheduleCalculator.monthKey(it.examDateMillis) }
    }
    val sixMonthStats = remember(state.schedules, state.nowMillis, timeMap) {
        ScheduleCalculator.computeSixMonthStats(state.schedules, state.nowMillis, timeMap).reversed()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "TRA CỨU & PHÂN TÍCH",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = palette.textSecondary
            )
            Text(
                text = "Thống kê & TKB IUH",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.cardAlt,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatsSubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) palette.card else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = tab }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.textPrimary else palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            StatsSubTab.HISTORY -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (historyMonths.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedHistoryMonth == "all",
                                    onClick = { selectedHistoryMonth = "all" },
                                    label = { Text("Tất cả") }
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

                    if (groupedHistory.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Chưa có ca coi thi nào đã kết thúc trong khoảng thời gian này.",
                                    color = palette.textSecondary,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        groupedHistory.forEach { (monthKey, itemsInMonth) ->
                            item(key = "hist_hdr_$monthKey") {
                                Text(
                                    text = ScheduleCalculator.formatMonthLabel(monthKey).uppercase(),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(itemsInMonth, key = { it.id }) { s ->
                                val (dayNum, dayLabel, isWeekend) = ScheduleCalculator.dayBadge(s.examDateMillis)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.card,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isWeekend) palette.crimsonSoft else palette.cardAlt,
                                            modifier = Modifier.width(46.dp)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = dayNum,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isWeekend) palette.crimson else palette.textPrimary
                                                )
                                                Text(
                                                    text = dayLabel,
                                                    fontSize = 10.sp,
                                                    color = if (isWeekend) palette.crimson else palette.textSecondary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = s.subject,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = ScheduleCalculator.formatScheduleTimeLine(s, timeMap),
                                                fontSize = 12.sp,
                                                color = palette.textSecondary
                                            )
                                            if (s.note.isNotBlank()) {
                                                Text(
                                                    text = s.note,
                                                    fontSize = 12.sp,
                                                    color = palette.gold
                                                )
                                            }
                                        }
                                        IconButton(onClick = { deleteTarget = s }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Xóa khỏi lịch sử",
                                                tint = palette.crimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StatsSubTab.SUMMARY -> {
                val totalSessions = sixMonthStats.sumOf { it.sessions }
                val totalPeriods = sixMonthStats.sumOf { it.periods }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Bảng tổng hợp 6 tháng gần nhất",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Thời gian", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary, modifier = Modifier.weight(1.4f))
                                    Text("Số buổi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary, modifier = Modifier.weight(1f))
                                    Text("Số tiết", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textSecondary)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.border)
                                sixMonthStats.forEach { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = row.monthLabel,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        Text(
                                            text = "${row.sessions} buổi",
                                            fontSize = 13.sp,
                                            color = palette.textSecondary,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${row.periods} tiết",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.blue,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("TỔNG CỘNG", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary, modifier = Modifier.weight(1.4f))
                                    Text("$totalSessions buổi", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                    Text("$totalPeriods tiết", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.blue)
                                }
                            }
                        }
                    }
                }
            }

            StatsSubTab.TKB -> {
                val rows = when (tkbTab) {
                    TkbTab.STUDY -> TkbDefaults.studyRows
                    TkbTab.EXAM_60 -> TkbDefaults.exam60Rows
                    TkbTab.EXAM_90 -> TkbDefaults.exam90Rows
                }
                val groupedBySession = remember(rows) { rows.groupBy { it.session } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TkbTab.entries.forEach { t ->
                                FilterChip(
                                    selected = tkbTab == t,
                                    onClick = { tkbTab = t },
                                    label = { Text(t.label, fontSize = 12.5.sp) }
                                )
                            }
                        }
                    }

                    groupedBySession.forEach { (sessionName, sessionRows) ->
                        item(key = "tkb_$sessionName") {
                            TkbSessionCard(sessionName = sessionName, rows = sessionRows)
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
            text = { Text("Xóa vĩnh viễn ca thi \"${target.subject}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSchedule(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.crimson)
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
private fun TkbSessionCard(sessionName: String, rows: List<TkbRow>) {
    val palette = LocalCoithiPalette.current
    val accent = when (sessionName) {
        "Sáng" -> palette.gold
        "Chiều" -> palette.blue
        else -> palette.navy
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Surface(
                color = accent.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "CA $sessionName".uppercase(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            rows.forEachIndexed { idx, r ->
                if (r.isBreak) {
                    Surface(
                        color = palette.goldSoft.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = r.periodLabel.uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.gold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = r.periodLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            if (r.subLabel.isNotBlank()) {
                                Text(
                                    text = r.subLabel,
                                    fontSize = 11.sp,
                                    color = palette.gold
                                )
                            }
                        }
                        Text(
                            text = r.timeLabel,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.blue,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = palette.border.copy(alpha = 0.55f))
                }
            }
        }
    }
}
