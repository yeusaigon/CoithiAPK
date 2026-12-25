package vn.personal.coithi.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.personal.coithi.BuildConfig
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.SchoolSettings
import vn.personal.coithi.data.ThemeMode
import vn.personal.coithi.data.TkbDefaults
import vn.personal.coithi.reminder.ExamReminderScheduler
import vn.personal.coithi.ui.CoithiUiState
import vn.personal.coithi.ui.theme.LocalSemanticTokens
import vn.personal.coithi.ui.theme.ScreenWidthTier

private enum class SettingsTab(val label: String) {
    GENERAL("Cài đặt chung"),
    SCHOOL("Khung giờ chuẩn")
}

@Composable
fun SettingsScreen(
    state: CoithiUiState,
    widthTier: ScreenWidthTier,
    onGoogleSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onReminderMinutesChange: (Int) -> Unit,
    onTestNotificationClick: () -> Unit,
    onSaveSchoolSettings: (SchoolSettings) -> Unit,
    onBackupJsonClick: () -> Unit,
    onRestoreJsonClick: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOpenFaqClick: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onDeleteByMonths: (Set<String>) -> Unit,
    onDeleteAll: () -> Unit
) {
    val semantic = LocalSemanticTokens.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(SettingsTab.GENERAL) }
    var selectedSchool by remember(state.schoolSettings) { mutableStateOf(state.schoolSettings.school) }
    var customMap by remember(state.schoolSettings) {
        val base = TkbDefaults.iuhTimeMap.toMutableMap()
        state.schoolSettings.customMap.forEach { (k, v) -> base[k] = v }
        mutableStateOf(base.toMap())
    }

    var showCleanMonthDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    val accountCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Tài khoản Google",
            icon = if (state.authUser != null) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
            containerColor = if (state.authUser != null) semantic.successContainer else MaterialTheme.colorScheme.primaryContainer,
            iconTint = if (state.authUser != null) semantic.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            if (!state.isFirebaseConfigured) {
                Text(
                    text = "Tính năng đồng bộ tạm chưa khả dụng.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (state.authUser != null) {
                Text(
                    text = state.authUser.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = state.authUser.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Đang tự động đồng bộ lịch thi và đơn giá.",
                    style = MaterialTheme.typography.labelMedium,
                    color = semantic.success,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Đăng xuất", color = MaterialTheme.colorScheme.error)
                }
            } else {
                Text(
                    text = "Đăng nhập Google để tự động lưu và đồng bộ dữ liệu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onGoogleSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Đăng nhập bằng Google", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    val themeCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Giao diện",
            icon = Icons.Outlined.Palette,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = state.themeMode == mode
                    val modeIcon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                    SelectableOptionSurface(
                        selected = selected,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { onThemeModeChange(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorOptionChip(
                        label = "Coi Thi",
                        selected = !state.dynamicColorEnabled,
                        onClick = { onDynamicColorChange(false) },
                        modifier = Modifier.weight(1f),
                        leading = {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                listOf(
                                    semantic.brandAzure,
                                    semantic.brandCrimson,
                                    semantic.brandAmber
                                ).forEach { dotColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    )
                    ColorOptionChip(
                        label = "Hình nền",
                        selected = state.dynamicColorEnabled,
                        onClick = { onDynamicColorChange(true) },
                        modifier = Modifier.weight(1f),
                        leading = {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = if (state.dynamicColorEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }
    }

    val reminderCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Nhắc lịch trước giờ thi",
            icon = Icons.Outlined.NotificationsActive,
            containerColor = semantic.warningContainer,
            iconTint = semantic.onWarningContainer
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bật thông báo nhắc giờ", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Nhắc trước giờ coi thi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.reminderSettings.enabled,
                    onCheckedChange = onReminderToggle
                )
            }

            if (state.reminderSettings.enabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 60, 120).forEach { mins ->
                        val label = if (mins >= 60) "${mins / 60} giờ" else "$mins phút"
                        FilterChip(
                            selected = state.reminderSettings.minutesBefore == mins,
                            onClick = { onReminderMinutesChange(mins) },
                            label = { Text("Trước $label") }
                        )
                    }
                }

                val notifReady = ExamReminderScheduler.areNotificationsReady(context)
                val exactReady = ExamReminderScheduler.canScheduleExactAlarms(context)
                if (!notifReady || !exactReady) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!notifReady) MaterialTheme.colorScheme.errorContainer
                        else semantic.warningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (!notifReady) {
                                    "Thông báo của Coi Thi đang bị tắt trong hệ thống — nhắc lịch sẽ không hiển thị."
                                } else {
                                    "Bật quyền Báo thức & lời nhắc để thông báo nổ đúng giờ (tránh trễ khi máy khóa)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!notifReady) MaterialTheme.colorScheme.onErrorContainer
                                else semantic.onWarningContainer
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val action = if (!notifReady) {
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            }
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        } else {
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        }
                                        context.startActivity(action)
                                    }
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = if (!notifReady) "Mở cài đặt thông báo" else "Cấp quyền báo thức đúng giờ",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            FilledTonalButton(
                onClick = onTestNotificationClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gửi thông báo thử ngay", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    val backupCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Sao lưu & Phục hồi",
            icon = Icons.Outlined.Backup,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = "Lưu hoặc khôi phục toàn bộ dữ liệu ra tệp dự phòng (.json).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackupJsonClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sao lưu", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onRestoreJsonClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Phục hồi", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    val helpAndUpdatesCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Trợ giúp & Cập nhật",
            icon = Icons.Outlined.SystemUpdate,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenFaqClick)
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Hướng dẫn & Lưu ý",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cập nhật ứng dụng",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Phiên bản ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onCheckUpdatesClick,
                    enabled = !state.checkingUpdate,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    if (state.checkingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đang kiểm", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kiểm tra", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    val dangerCard: @Composable () -> Unit = {
        M3SettingsCard(
            title = "Vùng nguy hiểm",
            icon = Icons.Outlined.WarningAmber,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            iconTint = MaterialTheme.colorScheme.onErrorContainer
        ) {
            Text(
                text = "Dữ liệu đã xóa không thể hoàn tác nếu chưa sao lưu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showCleanMonthDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "Dọn theo tháng",
                        color = semantic.warning,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = { showDeleteAllDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Xóa sạch", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val tabs = SettingsTab.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (activeTab == SettingsTab.SCHOOL) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        M3SettingsCard(
                            title = "Khung giờ chuẩn trường học",
                            icon = Icons.Outlined.Schedule,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            val schools = listOf("iuh" to "ĐH Công nghiệp (IUH)", "custom" to "Cá nhân hóa")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                schools.forEachIndexed { index, (id, label) ->
                                    SegmentedButton(
                                        selected = selectedSchool == id,
                                        onClick = { selectedSchool = id },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = schools.size),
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

                            if (selectedSchool == "custom") {
                                Column(
                                    modifier = Modifier.padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Tùy chỉnh giờ bắt đầu và kết thúc cho 16 tiết học:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    (1..16).forEach { period ->
                                        val slot = customMap[period] ?: PeriodTimeSlot("07:00", "07:50")
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Tiết $period",
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.width(56.dp)
                                            )
                                            OutlinedTextField(
                                                value = slot.start,
                                                onValueChange = { v ->
                                                    customMap = customMap + (period to slot.copy(start = v))
                                                },
                                                label = { Text("Bắt đầu") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = slot.end,
                                                onValueChange = { v ->
                                                    customMap = customMap + (period to slot.copy(end = v))
                                                },
                                                label = { Text("Kết thúc") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Áp dụng khung giờ 16 tiết chuẩn IUH.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    onSaveSchoolSettings(
                                        SchoolSettings(
                                            school = selectedSchool,
                                            customMap = if (selectedSchool == "custom") customMap else emptyMap()
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lưu khung giờ", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        } else if (widthTier == ScreenWidthTier.EXPANDED) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    accountCard()
                    reminderCard()
                    backupCard()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    themeCard()
                    helpAndUpdatesCard()
                    dangerCard()
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { accountCard() }
                item { themeCard() }
                item { reminderCard() }
                item { backupCard() }
                item { helpAndUpdatesCard() }
                item { dangerCard() }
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
                                    .defaultMinSize(minHeight = 48.dp)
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteByMonths(selected)
                        showCleanMonthDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCleanMonthDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Hủy")
                }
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteAll()
                        showDeleteAllDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Xóa sạch")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAllDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun SelectableOptionSurface(
    selected: Boolean,
    selectedContainerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier,
        content = content
    )
}

@Composable
private fun ColorOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit
) {
    SelectableOptionSurface(
        selected = selected,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            leading()
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun M3SettingsCard(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            content()
        }
    }
}
