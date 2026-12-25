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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.BuildConfig
import vn.personal.coithi.data.GitHubUpdateChecker
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.SchoolSettings
import vn.personal.coithi.data.ThemeMode
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalCoithiPalette

private enum class WebSettingsTab(val label: String) {
    SCHOOL("Khung giờ chuẩn"),
    GENERAL("Cài đặt chung")
}

/**
 * Mirrors Web `src/app/admin/settings/page.tsx`: 2 pill tabs ("Khung giờ chuẩn" with
 * ĐH Công nghiệp vs Cá nhân hóa 16 periods, and "Cài đặt chung" with Reminder, Backup JSON,
 * Cloud Auth, Theme, Updates, and Danger Zone).
 */
@Composable
fun SettingsScreen(
    state: CoithiUiState,
    onGoogleSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onReminderMinutesChange: (Int) -> Unit,
    onSaveSchoolSettings: (SchoolSettings) -> Unit,
    onBackupJsonClick: () -> Unit,
    onRestoreJsonClick: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onDeleteByMonths: (Set<String>) -> Unit,
    onDeleteAll: () -> Unit
) {
    val palette = LocalCoithiPalette.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(WebSettingsTab.SCHOOL) }
    var schoolType by remember(state.schoolSettings.school) { mutableStateOf(state.schoolSettings.school) }
    var customMap by remember(state.schoolSettings.customMap) {
        val base = TkbDefaults.iuhTimeMap.toMutableMap()
        state.schoolSettings.customMap.forEach { (k, v) -> base[k] = v }
        mutableStateOf(base.toMap())
    }

    var showCleanMonthDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pill tab navigation matching settings/page.tsx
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
                    WebSettingsTab.entries.forEach { tab ->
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
                                    imageVector = if (tab == WebSettingsTab.SCHOOL) Icons.Outlined.Schedule else Icons.Outlined.Tune,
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

        if (activeTab == WebSettingsTab.SCHOOL) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "Cấu hình khung giờ",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Lựa chọn áp dụng khung giờ học tiêu chuẩn hoặc tùy chỉnh chi tiết cho từng tiết.",
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.pillTrack
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                listOf("iuh" to "ĐH Công nghiệp", "custom" to "Cá nhân hóa").forEach { (key, label) ->
                                    val selected = (if (key == "custom") schoolType == "custom" else schoolType != "custom")
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) palette.card else Color.Transparent,
                                        shadowElevation = if (selected) 1.dp else 0.dp,
                                        modifier = Modifier.clickable { schoolType = key }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) palette.textPrimary else palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val shiftGroups = listOf(
                            Triple("Ca Sáng", "Tiết 1 - Tiết 6", 1..6),
                            Triple("Ca Chiều", "Tiết 7 - Tiết 12", 7..12),
                            Triple("Ca Tối", "Tiết 13 - Tiết 16", 13..16)
                        )

                        shiftGroups.forEach { (title, sub, range) ->
                            val shiftAccent = when (title) {
                                "Ca Sáng" -> palette.blue
                                "Ca Chiều" -> palette.gold
                                else -> palette.indigo
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.cardAlt,
                                border = BorderStroke(1.dp, shiftAccent.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = palette.textPrimary)
                                        Text(sub.uppercase(), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = shiftAccent)
                                    }

                                    range.forEach { p ->
                                        val slot = customMap[p] ?: TkbDefaults.iuhTimeMap[p]!!
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.card,
                                            border = BorderStroke(1.dp, palette.border)
                                        ) {
                                            if (schoolType == "custom") {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Tiết $p",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = shiftAccent,
                                                        modifier = Modifier.width(46.dp)
                                                    )
                                                    OutlinedTextField(
                                                        value = slot.start,
                                                        onValueChange = { s -> customMap = customMap + (p to PeriodTimeSlot(s, slot.end)) },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text("-", color = palette.textSecondary)
                                                    OutlinedTextField(
                                                        value = slot.end,
                                                        onValueChange = { e -> customMap = customMap + (p to PeriodTimeSlot(slot.start, e)) },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = shiftAccent.copy(alpha = 0.1f)
                                                    ) {
                                                        Text(
                                                            text = "Tiết $p",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = shiftAccent,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "${slot.start} - ${slot.end}",
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveSchoolSettings(
                                    SchoolSettings(
                                        school = schoolType,
                                        customMap = if (schoolType == "custom") customMap else emptyMap()
                                    )
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.blue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lưu cấu hình giờ học", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // GENERAL SETTINGS TAB
            // 1. Cloud Account
            item {
                WebSettingsCard(
                    title = "Tài khoản & Đồng bộ Cloud",
                    icon = if (state.isFirebaseConfigured) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
                    iconTint = if (state.authUser != null) palette.emerald else palette.blue
                ) {
                    if (!state.isFirebaseConfigured) {
                        Text(
                            text = "Chưa có google-services.json — đang lưu cục bộ.",
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
                    } else if (state.authUser == null) {
                        Text(
                            text = "Đăng nhập Google để đồng bộ trực tiếp lịch thi với bản Web cũ.",
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onGoogleSignInClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.blue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tiếp tục với Google")
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(6.dp), color = palette.emeraldSoft) {
                            Text(
                                text = if (state.isSyncing) "Đang đồng bộ Cloud..." else "Đã kết nối Cloud Firestore",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.emerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.authUser.displayName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textPrimary)
                        if (state.authUser.email.isNotBlank()) {
                            Text(state.authUser.email, fontSize = 12.5.sp, color = palette.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSignOutClick,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Đăng xuất")
                        }
                    }
                }
            }

            // 2. Assistant Reminder
            item {
                WebSettingsCard(
                    title = "Trợ lý nhắc nhở",
                    icon = Icons.Outlined.NotificationsActive,
                    iconTint = palette.gold
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bật thông báo nhắc lịch", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Nhắc lịch tự động ngay trên điện thoại.", fontSize = 12.sp, color = palette.textSecondary)
                        }
                        Switch(checked = state.reminderSettings.enabled, onCheckedChange = onReminderToggle)
                    }
                    if (state.reminderSettings.enabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30 to "Trước 30p", 60 to "Trước 60p", -1 to "20:00 hôm trước").forEach { (m, l) ->
                                FilterChip(
                                    selected = state.reminderSettings.minutesBefore == m,
                                    onClick = { onReminderMinutesChange(m) },
                                    label = { Text(l, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Sao lưu và khôi phục
            item {
                WebSettingsCard(
                    title = "Sao lưu và khôi phục",
                    icon = Icons.Outlined.Backup,
                    iconTint = palette.emerald
                ) {
                    Text(
                        text = "Xuất toàn bộ lịch thi, thu nhập và cấu hình ra file JSON (tương thích 100% với bản Web).",
                        fontSize = 12.5.sp,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackupJsonClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tạo bản sao")
                        }
                        Button(
                            onClick = onRestoreJsonClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.emerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Khôi phục")
                        }
                    }
                }
            }

            // 4. Theme + Updates
            item {
                WebSettingsCard(
                    title = "Giao diện & Cập nhật",
                    icon = Icons.Outlined.Palette,
                    iconTint = palette.blue
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator)
                    Text(
                        text = "Phiên bản: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckUpdatesClick,
                            enabled = !state.checkingUpdate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.checkingUpdate) "Đang kiểm..." else "Kiểm tra bản mới", fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.RELEASES_URL)))
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.75f)
                        ) {
                            Text("GitHub APK", fontSize = 12.5.sp)
                        }
                    }
                }
            }

            // 5. Danger Zone
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.crimson.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = palette.crimson)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Vùng nguy hiểm", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.crimson)
                                Text("Các thao tác xóa vĩnh viễn không thể khôi phục.", fontSize = 11.5.sp, color = palette.crimson.copy(alpha = 0.8f))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCleanMonthDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Dọn theo tháng", color = palette.gold)
                            }
                            Button(
                                onClick = { showDeleteAllDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.crimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Xóa sạch dữ liệu")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCleanMonthDialog) {
        val monthCounts = remember(state.schedules) {
            state.schedules.groupingBy { ScheduleCalculator.monthKey(it.examDateMillis) }.eachCount()
        }
        var selected by remember { mutableStateOf(emptySet<String>()) }
        AlertDialog(
            onDismissRequest = { showCleanMonthDialog = false },
            title = { Text("Dọn dẹp lịch theo tháng") },
            text = {
                if (monthCounts.isEmpty()) {
                    Text("Chưa có dữ liệu lịch thi.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        monthCounts.keys.sortedDescending().forEach { m ->
                            val checked = m in selected
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selected = if (checked) selected - m else selected + m }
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
                    enabled = selected.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.crimson),
                    onClick = {
                        onDeleteByMonths(selected)
                        showCleanMonthDialog = false
                    }
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanMonthDialog = false }) { Text("Hủy") }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Xóa sạch toàn bộ dữ liệu?") },
            text = { Text("Hành động này sẽ xóa toàn bộ lịch coi thi đang lưu.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = palette.crimson),
                    onClick = {
                        onDeleteAll()
                        showDeleteAllDialog = false
                    }
                ) {
                    Text("Xóa sạch")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun WebSettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit
) {
    val palette = LocalCoithiPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconTint.copy(alpha = 0.1f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.textPrimary)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.separator)
            content()
        }
    }
}
