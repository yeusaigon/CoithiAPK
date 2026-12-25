package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.IncomeSettings
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalCoithiPalette

/**
 * Mirrors Web `src/app/admin/income/page.tsx` (Báo cáo thu nhập + Cấu hình đơn giá/ngoại lệ
 * + Xuất báo cáo PDF), with Dự toán Thuế TNCN removed per user request.
 */
@Composable
fun IncomeScreen(
    state: CoithiUiState,
    showRateSheet: Boolean,
    onDismissRateSheet: () -> Unit,
    onOpenRateSheet: () -> Unit,
    onSaveIncomeSettings: (IncomeSettings) -> Unit,
    onExportPdf: (monthKey: String, showDates: Boolean) -> Unit
) {
    val palette = LocalCoithiPalette.current
    val months = remember(state.schedules) {
        state.schedules.map { ScheduleCalculator.monthKey(it.examDateMillis) }.distinct().sortedDescending()
    }
    var selectedMonth by remember { mutableStateOf("all") }
    var initializedMonth by remember { mutableStateOf(false) }

    LaunchedEffect(months) {
        if (!initializedMonth && months.isNotEmpty()) {
            selectedMonth = months.first()
            initializedMonth = true
        }
    }

    var showDates by remember { mutableStateOf(true) }

    val summary = remember(state.schedules, selectedMonth, state.incomeSettings) {
        ScheduleCalculator.computeIncomeSummary(state.schedules, selectedMonth, state.incomeSettings)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active tab badge + Month Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.pillTrack
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.PieChart,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Báo cáo thu nhập",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedMonth == "all",
                        onClick = { selectedMonth = "all" },
                        label = { Text("Tất cả thời gian") }
                    )
                    months.forEach { m ->
                        FilterChip(
                            selected = selectedMonth == m,
                            onClick = { selectedMonth = m },
                            label = { Text(ScheduleCalculator.formatMonthLabel(m)) }
                        )
                    }
                }
            }
        }

        // Google Analytics style 2x2 Summary + Details Card matching income/page.tsx
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AnalyticsCell(
                            label = "Số tiết / Buổi",
                            value = "${summary.totalUnits}",
                            valueColor = palette.textPrimary,
                            bg = palette.card,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(86.dp)
                                .background(palette.border)
                        )
                        AnalyticsCell(
                            label = "Tổng thu nhập (VNĐ)",
                            value = ScheduleCalculator.formatVnd(summary.grossIncome),
                            valueColor = palette.blue,
                            bg = palette.card,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = palette.border)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AnalyticsCell(
                            label = "Thuế tạm thu (${summary.taxRate}%)",
                            value = "- ${ScheduleCalculator.formatVnd(summary.taxAmount)}",
                            valueColor = palette.crimson,
                            bg = palette.crimsonSoft.copy(alpha = 0.35f),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(86.dp)
                                .background(palette.border)
                        )
                        AnalyticsCell(
                            label = "Thực lĩnh (VNĐ)",
                            value = ScheduleCalculator.formatVnd(summary.netIncome),
                            valueColor = palette.emerald,
                            bg = palette.emeraldSoft.copy(alpha = 0.45f),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = palette.border)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.cardAlt)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chi tiết theo môn thi",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Kèm ngày thi", fontSize = 12.sp, color = palette.textSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(checked = showDates, onCheckedChange = { showDates = it })
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    if (summary.breakdown.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 16.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.cardAlt,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.textSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Không có dữ liệu thu nhập trong khoảng thời gian này.",
                                fontSize = 13.sp,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        summary.breakdown.forEachIndexed { idx, item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.subject,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary
                                            )
                                            if (item.isSpecific) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = palette.goldSoft
                                                ) {
                                                    Text(
                                                        text = "Ngoại lệ",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = palette.gold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${item.quantity} ${item.unitLabel} × ${ScheduleCalculator.formatVnd(item.rate)} ₫",
                                            fontSize = 12.sp,
                                            color = palette.textSecondary,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    Text(
                                        text = "${ScheduleCalculator.formatVnd(item.total)} ₫",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                if (showDates && item.dates.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Ngày thi: ${item.dates.joinToString(", ")}",
                                        fontSize = 11.5.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            if (idx < summary.breakdown.lastIndex) {
                                HorizontalDivider(color = palette.separator)
                            }
                        }
                    }
                }
            }
        }

        if (state.incomeSettings.defaultRate <= 0L) {
            item {
                OutlinedButton(
                    onClick = onOpenRateSheet,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Thiết lập đơn giá mặc định ngay")
                }
            }
        }
    }

    if (showRateSheet) {
        val uniqueSubjects = remember(state.schedules) {
            state.schedules.map { it.subject }.distinct().sorted()
        }
        IncomeRateConfigSheet(
            current = state.incomeSettings,
            subjectList = uniqueSubjects,
            onDismiss = onDismissRateSheet,
            onSave = { updated ->
                onSaveIncomeSettings(updated)
                onDismissRateSheet()
            }
        )
    }
}

@Composable
private fun AnalyticsCell(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalCoithiPalette.current
    Column(
        modifier = modifier
            .background(bg)
            .padding(16.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncomeRateConfigSheet(
    current: IncomeSettings,
    subjectList: List<String>,
    onDismiss: () -> Unit,
    onSave: (IncomeSettings) -> Unit
) {
    val palette = LocalCoithiPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var defaultRateText by remember { mutableStateOf(if (current.defaultRate > 0) current.defaultRate.toString() else "") }
    var taxRateText by remember { mutableStateOf(if (current.taxRate > 0) current.taxRate.toString() else "") }
    var subjectRates by remember { mutableStateOf(current.subjectRates) }
    var excSubject by remember { mutableStateOf("") }
    var excRateText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Cấu hình đơn giá",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = defaultRateText,
                onValueChange = { defaultRateText = it.filter(Char::isDigit) },
                label = { Text("Đơn giá mặc định (VNĐ / tiết hoặc buổi)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = taxRateText,
                onValueChange = { taxRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Thuế tạm thu (%)") },
                placeholder = { Text("Ví dụ: 10") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = palette.border)

            Text(
                text = "Đơn giá ngoại lệ theo môn",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            if (subjectList.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjectList.take(10).forEach { subj ->
                        FilterChip(
                            selected = excSubject == subj,
                            onClick = { excSubject = subj },
                            label = { Text(subj, fontSize = 11.5.sp) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = excSubject,
                    onValueChange = { excSubject = it },
                    label = { Text("Tên môn") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = excRateText,
                    onValueChange = { excRateText = it.filter(Char::isDigit) },
                    label = { Text("Đơn giá") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val s = excSubject.trim()
                        val r = excRateText.toLongOrNull() ?: 0L
                        if (s.isNotEmpty() && r > 0L) {
                            subjectRates = subjectRates + (s to r)
                            excSubject = ""
                            excRateText = ""
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Thêm ngoại lệ", tint = palette.blue)
                }
            }

            subjectRates.forEach { (subj, rate) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(subj, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(
                                "${ScheduleCalculator.formatVnd(rate)} ₫",
                                fontSize = 12.sp,
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { subjectRates = subjectRates - subj },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Xóa",
                                tint = palette.crimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Đóng")
                }
                Button(
                    onClick = {
                        val defRate = defaultRateText.toLongOrNull() ?: 0L
                        val tax = (taxRateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                        onSave(
                            IncomeSettings(
                                defaultRate = defRate,
                                taxRate = tax,
                                subjectRates = subjectRates
                            )
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.blue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Lưu cấu hình")
                }
            }
        }
    }
}
