package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.ExamType
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.ui.theme.LocalCoithiPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormSheet(
    editing: ScheduleItem?,
    subjectSuggestions: List<String>,
    timeMap: Map<Int, PeriodTimeSlot>,
    onDismiss: () -> Unit,
    onSave: (ScheduleItem, isNew: Boolean) -> Unit
) {
    val palette = LocalCoithiPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var entryMode by remember(editing) {
        mutableStateOf(if (editing?.type == ExamType.SESSION) ExamType.SESSION else ExamType.STANDARD)
    }
    var examDateMillis by remember(editing) {
        mutableStateOf(
            editing?.examDateMillis ?: ScheduleCalculator.normalizeDateToLocalMidnight(System.currentTimeMillis())
        )
    }
    var subject by remember(editing) { mutableStateOf(editing?.subject.orEmpty()) }
    var startPeriod by remember(editing) { mutableIntStateOf(editing?.startPeriod ?: 1) }
    var endPeriod by remember(editing) { mutableIntStateOf(editing?.endPeriod ?: 5) }
    var selectedSessions by remember(editing) {
        val initial = editing?.examSession
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
        mutableStateOf(initial)
    }
    var note by remember(editing) { mutableStateOf(editing?.note.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var startExpanded by remember { mutableStateOf(false) }
    var endExpanded by remember { mutableStateOf(false) }

    val matchingSuggestions = remember(subject, subjectSuggestions) {
        val norm = ScheduleCalculator.normalizeVietnamese(subject)
        subjectSuggestions.filter {
            norm.isEmpty() || ScheduleCalculator.normalizeVietnamese(it).contains(norm)
        }.take(6)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing == null) "Thêm lịch coi thi" else "Cập nhật lịch thi",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            // Mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModePillButton(
                    label = "Theo Tiết",
                    selected = entryMode == ExamType.STANDARD,
                    onClick = { entryMode = ExamType.STANDARD; errorMsg = null },
                    modifier = Modifier.weight(1f)
                )
                ModePillButton(
                    label = "Theo Buổi (Ưu tiên)",
                    selected = entryMode == ExamType.SESSION,
                    onClick = { entryMode = ExamType.SESSION; errorMsg = null },
                    modifier = Modifier.weight(1f)
                )
            }

            // Date selector
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ngày thi: ${ScheduleCalculator.formatShortDate(examDateMillis)}",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = palette.blue
                    )
                }
            }

            // Subject input + quick chips
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it; errorMsg = null },
                label = { Text("Môn thi") },
                placeholder = { Text("Ví dụ: Toán cao cấp") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (matchingSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingSuggestions.forEach { sug ->
                        FilterChip(
                            selected = subject.equals(sug, ignoreCase = true),
                            onClick = { subject = sug; errorMsg = null },
                            label = { Text(sug, fontSize = 12.sp) }
                        )
                    }
                }
            }

            if (entryMode == ExamType.STANDARD) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = startExpanded,
                        onExpandedChange = { startExpanded = !startExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "Tiết $startPeriod (${timeMap[startPeriod]?.start.orEmpty()})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Từ tiết") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startExpanded) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = startExpanded,
                            onDismissRequest = { startExpanded = false }
                        ) {
                            (1..16).forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("Tiết $p (${timeMap[p]?.start.orEmpty()})") },
                                    onClick = {
                                        startPeriod = p
                                        if (endPeriod < p) endPeriod = p
                                        startExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = endExpanded,
                        onExpandedChange = { endExpanded = !endExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "Tiết $endPeriod (${timeMap[endPeriod]?.end.orEmpty()})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Đến tiết") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = endExpanded) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = endExpanded,
                            onDismissRequest = { endExpanded = false }
                        ) {
                            (startPeriod..16).forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("Tiết $p (${timeMap[p]?.end.orEmpty()})") },
                                    onClick = {
                                        endPeriod = p
                                        endExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Chọn buổi coi thi (ưu tiên)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Sáng", "Chiều", "Tối").forEach { session ->
                        val checked = session in selectedSessions
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (checked) palette.blue.copy(alpha = 0.10f) else palette.cardAlt,
                            border = BorderStroke(1.dp, if (checked) palette.blue else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedSessions = if (checked) selectedSessions - session else selectedSessions + session
                                    errorMsg = null
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = session,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ghi chú (Phòng thi, cơ sở...)") },
                placeholder = { Text("Ví dụ: Phòng B2.03") },
                maxLines = 3,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    color = palette.crimson,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Hủy")
                }
                Button(
                    onClick = {
                        val trimmedSubj = subject.trim()
                        if (trimmedSubj.isEmpty()) {
                            errorMsg = "Vui lòng nhập môn thi"
                            return@Button
                        }
                        if (entryMode == ExamType.SESSION) {
                            if (selectedSessions.isEmpty()) {
                                errorMsg = "Vui lòng chọn ít nhất 1 buổi thi"
                                return@Button
                            }
                            val ordered = listOf("Sáng", "Chiều", "Tối").filter { it in selectedSessions }
                            val (sP, eP) = ScheduleCalculator.resolveSessionsToPeriodBounds(ordered)
                            onSave(
                                ScheduleItem(
                                    id = editing?.id.orEmpty(),
                                    subject = trimmedSubj.uppercase(),
                                    examDateMillis = examDateMillis,
                                    startPeriod = sP,
                                    endPeriod = eP,
                                    note = note.trim(),
                                    type = ExamType.SESSION,
                                    examSession = ordered.joinToString(", "),
                                    isPriority = true
                                ),
                                editing == null
                            )
                        } else {
                            if (endPeriod < startPeriod) {
                                errorMsg = "Tiết kết thúc phải lớn hơn hoặc bằng tiết bắt đầu"
                                return@Button
                            }
                            onSave(
                                ScheduleItem(
                                    id = editing?.id.orEmpty(),
                                    subject = trimmedSubj,
                                    examDateMillis = examDateMillis,
                                    startPeriod = startPeriod,
                                    endPeriod = endPeriod,
                                    note = note.trim(),
                                    type = ExamType.STANDARD,
                                    examSession = "",
                                    isPriority = false
                                ),
                                editing == null
                            )
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.blue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (editing == null) "Lưu lịch" else "Cập nhật")
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = examDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            examDateMillis = ScheduleCalculator.normalizeDateToLocalMidnight(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Chọn")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Đóng")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCoithiPalette.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) palette.navy else palette.cardAlt,
        border = BorderStroke(1.dp, if (selected) palette.navy else palette.border),
        modifier = modifier
            .height(42.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) androidx.compose.ui.graphics.Color.White else palette.textPrimary
            )
        }
    }
}
