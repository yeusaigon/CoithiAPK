package vn.personal.coithi

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import vn.personal.coithi.data.ScheduleItem
import vn.personal.coithi.ui.CoithiViewModel
import vn.personal.coithi.ui.MainPage
import vn.personal.coithi.ui.screens.CoithiSplashOverlay
import vn.personal.coithi.ui.screens.DashboardScreen
import vn.personal.coithi.ui.screens.FaqScreen
import vn.personal.coithi.ui.screens.IncomeScreen
import vn.personal.coithi.ui.screens.LoginScreen
import vn.personal.coithi.ui.screens.ScheduleFormSheet
import vn.personal.coithi.ui.screens.SettingsScreen
import vn.personal.coithi.ui.screens.StatsScreen
import vn.personal.coithi.ui.screens.TkbScreen
import vn.personal.coithi.ui.theme.CoithiTheme
import vn.personal.coithi.ui.theme.LocalCoithiPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: CoithiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsState()
            var activePage by rememberSaveable { mutableStateOf(MainPage.DASHBOARD) }
            var showSplashOverlay by rememberSaveable { mutableStateOf(true) }
            var offlineBypass by rememberSaveable { mutableStateOf(false) }
            var signingIn by remember { mutableStateOf(false) }

            var formOpen by remember { mutableStateOf(false) }
            var editingSchedule by remember { mutableStateOf<ScheduleItem?>(null) }
            var showToolsMenu by remember { mutableStateOf(false) }
            var showExportIcsDialog by remember { mutableStateOf(false) }
            var showDeleteUpcomingDialog by remember { mutableStateOf(false) }
            var showIncomeRateSheet by remember { mutableStateOf(false) }

            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()

            val excelImportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.parseExcelImport(uri)
            }

            val backupExportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) viewModel.exportBackupToUri(uri)
            }

            val backupRestoreLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.restoreBackupFromUri(uri)
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.setReminderSettings(state.reminderSettings.copy(enabled = granted))
            }

            fun triggerGoogleSignIn() {
                val webClientId = viewModel.getGoogleWebClientId()
                if (webClientId == null) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Thiếu default_web_client_id từ google-services.json")
                    }
                    return
                }
                signingIn = true
                coroutineScope.launch {
                    runCatching {
                        val cm = CredentialManager.create(this@MainActivity)
                        val opt = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val req = GetCredentialRequest.Builder().addCredentialOption(opt).build()
                        val result = cm.getCredential(this@MainActivity, req)
                        val cred = result.credential
                        if (cred is CustomCredential &&
                            cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                            viewModel.signInWithGoogleToken(googleCred.idToken)
                        } else {
                            snackbarHostState.showSnackbar("Không nhận được Google ID Token hợp lệ.")
                        }
                    }.onFailure { err ->
                        val msg = when (err) {
                            is GetCredentialCancellationException -> "Bạn đã đóng cửa sổ đăng nhập."
                            is NoCredentialException -> "Không tìm thấy tài khoản Google khả dụng trên máy."
                            else -> "Đã xảy ra lỗi khi đăng nhập: ${err.localizedMessage ?: err.javaClass.simpleName}"
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                    signingIn = false
                }
            }

            LaunchedEffect(Unit) {
                viewModel.messages.collect { msg ->
                    val res = snackbarHostState.showSnackbar(
                        message = msg.text,
                        actionLabel = if (msg.undoSchedule != null) "Hoàn tác" else null,
                        duration = if (msg.undoSchedule != null) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed && msg.undoSchedule != null) {
                        viewModel.restoreDeletedSchedule(msg.undoSchedule)
                    }
                }
            }

            CoithiTheme(themeMode = state.themeMode) {
                val palette = LocalCoithiPalette.current
                val showLoginGate = state.isFirebaseConfigured && state.authUser == null && !offlineBypass

                Box(modifier = Modifier.fillMaxSize()) {
                    if (showLoginGate) {
                        LoginScreen(
                            signingIn = signingIn,
                            onGoogleSignIn = ::triggerGoogleSignIn,
                            onContinueOffline = { offlineBypass = true }
                        )
                    } else {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                CoithiWebSidebarDrawer(
                                    activePage = activePage,
                                    userName = state.authUser?.displayName ?: "Giảng viên (Offline)",
                                    userEmail = state.authUser?.email ?: if (state.isFirebaseConfigured) "Chưa đăng nhập Cloud" else "Chế độ cục bộ",
                                    isSignedIn = state.authUser != null,
                                    onSelectPage = { page ->
                                        activePage = page
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    onSignInOrOut = {
                                        coroutineScope.launch { drawerState.close() }
                                        if (state.authUser != null) {
                                            viewModel.signOut()
                                        } else {
                                            triggerGoogleSignIn()
                                        }
                                    }
                                )
                            }
                        ) {
                            Scaffold(
                                containerColor = palette.canvas,
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                topBar = {
                                    // Sticky Top White Header matching Web header
                                    Surface(
                                        color = palette.card,
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.statusBarsPadding()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(60.dp)
                                                    .padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { coroutineScope.launch { drawerState.open() } }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Menu,
                                                            contentDescription = "Mở menu",
                                                            tint = palette.textSecondary
                                                        )
                                                    }
                                                    Column {
                                                        Text(
                                                            text = activePage.subtitle,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.8.sp,
                                                            color = palette.textSecondary
                                                        )
                                                        Text(
                                                            text = activePage.title,
                                                            fontSize = 17.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = palette.textPrimary
                                                        )
                                                    }
                                                }

                                                // Screen-specific right header actions matching Web
                                                when (activePage) {
                                                    MainPage.DASHBOARD -> {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            val synced = state.isFirebaseConfigured && state.authUser != null
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = if (synced) palette.emeraldSoft else palette.pillTrack,
                                                                modifier = Modifier.clickable { activePage = MainPage.SETTINGS }
                                                            ) {
                                                                Text(
                                                                    text = when {
                                                                        !state.isFirebaseConfigured -> "Offline"
                                                                        state.authUser == null -> "Chưa đồng bộ"
                                                                        state.isSyncing -> "Đang đồng bộ"
                                                                        else -> "Cloud"
                                                                    },
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (synced) palette.emerald else palette.textSecondary,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                                )
                                                            }
                                                            Box {
                                                                IconButton(onClick = { showToolsMenu = true }) {
                                                                    Icon(
                                                                        Icons.Outlined.Settings,
                                                                        contentDescription = "Tiện ích lịch thi",
                                                                        tint = palette.textSecondary
                                                                    )
                                                                }
                                                                DropdownMenu(
                                                                    expanded = showToolsMenu,
                                                                    onDismissRequest = { showToolsMenu = false }
                                                                ) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Tạo lịch thi mới") },
                                                                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            editingSchedule = null
                                                                            formOpen = true
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Nhập từ Excel (.xlsx)") },
                                                                        leadingIcon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            excelImportLauncher.launch(
                                                                                arrayOf(
                                                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                                                    "application/octet-stream"
                                                                                )
                                                                            )
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Xuất ra Excel (.xlsx)") },
                                                                        leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            viewModel.exportExcelAndShare()
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Lưu vào Google Lịch (.ICS)") },
                                                                        leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            showExportIcsDialog = true
                                                                        }
                                                                    )
                                                                    HorizontalDivider()
                                                                    DropdownMenuItem(
                                                                        text = { Text("Xóa lịch sắp tới", color = palette.crimson) },
                                                                        leadingIcon = {
                                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = palette.crimson)
                                                                        },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            showDeleteUpcomingDialog = true
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    MainPage.INCOME -> {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = { viewModel.exportIncomePdfAndShare("all", true) }
                                                            ) {
                                                                Icon(
                                                                    Icons.Outlined.PictureAsPdf,
                                                                    contentDescription = "Xuất báo cáo PDF",
                                                                    tint = palette.blue
                                                                )
                                                            }
                                                            IconButton(onClick = { showIncomeRateSheet = true }) {
                                                                Icon(
                                                                    Icons.Outlined.Tune,
                                                                    contentDescription = "Cấu hình đơn giá",
                                                                    tint = palette.textSecondary
                                                                )
                                                            }
                                                        }
                                                    }

                                                    else -> Unit
                                                }
                                            }
                                            HorizontalDivider(color = palette.border)
                                        }
                                    }
                                },
                                floatingActionButton = {
                                    if (activePage == MainPage.DASHBOARD) {
                                        FloatingActionButton(
                                            onClick = {
                                                editingSchedule = null
                                                formOpen = true
                                            },
                                            shape = CircleShape,
                                            containerColor = palette.blue,
                                            contentColor = Color.White
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Thêm lịch mới")
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    when (activePage) {
                                        MainPage.DASHBOARD -> DashboardScreen(
                                            state = state,
                                            showExportIcsDialog = showExportIcsDialog,
                                            showDeleteUpcomingDialog = showDeleteUpcomingDialog,
                                            onDismissExportIcsDialog = { showExportIcsDialog = false },
                                            onDismissDeleteUpcomingDialog = { showDeleteUpcomingDialog = false },
                                            onSelectFilter = viewModel::setScheduleFilter,
                                            onEditSchedule = {
                                                editingSchedule = it
                                                formOpen = true
                                            },
                                            onDeleteSchedule = viewModel::deleteSchedule,
                                            onExportIcs = viewModel::shareIcsForSchedules,
                                            onDeleteUpcomingByMonths = viewModel::deleteUpcomingByMonths,
                                            onConfirmExcelImport = viewModel::confirmExcelImport,
                                            onDismissExcelImport = viewModel::dismissExcelImportPreview
                                        )

                                        MainPage.STATS -> StatsScreen(
                                            state = state,
                                            onDeleteSchedule = viewModel::deleteSchedule
                                        )

                                        MainPage.INCOME -> IncomeScreen(
                                            state = state,
                                            showRateSheet = showIncomeRateSheet,
                                            onDismissRateSheet = { showIncomeRateSheet = false },
                                            onOpenRateSheet = { showIncomeRateSheet = true },
                                            onSaveIncomeSettings = viewModel::saveIncomeSettings,
                                            onExportPdf = viewModel::exportIncomePdfAndShare
                                        )

                                        MainPage.TKB -> TkbScreen()

                                        MainPage.SETTINGS -> SettingsScreen(
                                            state = state,
                                            onGoogleSignInClick = ::triggerGoogleSignIn,
                                            onSignOutClick = viewModel::signOut,
                                            onReminderToggle = { enable ->
                                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        this@MainActivity,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (!granted) {
                                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        return@SettingsScreen
                                                    }
                                                }
                                                viewModel.setReminderSettings(state.reminderSettings.copy(enabled = enable))
                                            },
                                            onReminderMinutesChange = { mins ->
                                                viewModel.setReminderSettings(state.reminderSettings.copy(minutesBefore = mins))
                                            },
                                            onSaveSchoolSettings = viewModel::saveSchoolSettings,
                                            onBackupJsonClick = {
                                                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                                backupExportLauncher.launch("backup_sotay_$dateStr.json")
                                            },
                                            onRestoreJsonClick = {
                                                backupRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                                            },
                                            onThemeModeChange = viewModel::setThemeMode,
                                            onCheckUpdatesClick = { viewModel.checkForUpdates(manual = true) },
                                            onDeleteByMonths = viewModel::deleteAllByMonths,
                                            onDeleteAll = viewModel::deleteAllSchedules
                                        )

                                        MainPage.FAQ -> FaqScreen()
                                    }
                                }
                            }
                        }
                    }

                    if (formOpen) {
                        ScheduleFormSheet(
                            editing = editingSchedule,
                            subjectSuggestions = viewModel.subjectSuggestions(),
                            timeMap = viewModel.activeTimeMap(),
                            onDismiss = { formOpen = false },
                            onSave = { item, isNew ->
                                viewModel.upsertSchedule(item, isNew)
                                formOpen = false
                            }
                        )
                    }

                    state.availableUpdate?.let { rel ->
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissUpdateDialog(skipTag = false) },
                            title = { Text("Có bản cập nhật mới ${rel.tagName}") },
                            text = { Text(rel.notes.ifBlank { rel.title }) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val targetUrl = rel.apkDownloadUrl ?: rel.htmlUrl
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                        viewModel.dismissUpdateDialog(skipTag = false)
                                    }
                                ) {
                                    Text("Tải về")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissUpdateDialog(skipTag = true) }) {
                                    Text("Bỏ qua bản này")
                                }
                            }
                        )
                    }

                    if (showSplashOverlay) {
                        CoithiSplashOverlay(onFinished = { showSplashOverlay = false })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNow()
    }
}

/**
 * Exact Web `src/components/Sidebar.tsx` layout: 6 navigation links + bottom brand/user card.
 */
@Composable
private fun CoithiWebSidebarDrawer(
    activePage: MainPage,
    userName: String,
    userEmail: String,
    isSignedIn: Boolean,
    onSelectPage: (MainPage) -> Unit,
    onSignInOrOut: () -> Unit
) {
    val palette = LocalCoithiPalette.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    ModalDrawerSheet(
        drawerContainerColor = palette.card,
        modifier = Modifier.width(296.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MainPage.entries.forEach { page ->
                    val isActive = activePage == page
                    val icon = when (page) {
                        MainPage.DASHBOARD -> Icons.Outlined.Home
                        MainPage.STATS -> Icons.Outlined.ShowChart
                        MainPage.INCOME -> Icons.Outlined.MonetizationOn
                        MainPage.TKB -> Icons.Outlined.CalendarToday
                        MainPage.SETTINGS -> Icons.Outlined.Settings
                        MainPage.FAQ -> Icons.AutoMirrored.Outlined.HelpOutline
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) palette.blue.copy(alpha = 0.1f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPage(page) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isActive) palette.blue else palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = page.drawerLabel,
                                fontSize = 14.5.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isActive) palette.blue else palette.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Brand, Account & Copyright Card matching Sidebar.tsx
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onSelectPage(MainPage.DASHBOARD) }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.coithi_logo),
                                contentDescription = "Coithi",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "SỔ TAY COI THI",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = if (palette.isDark) palette.blue else palette.navy
                            )
                            Text(
                                text = "Trợ lý giảng viên",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userEmail,
                                fontSize = 11.5.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSignedIn) palette.crimsonSoft else palette.blue.copy(alpha = 0.1f),
                            modifier = Modifier
                                .size(36.dp)
                                .clickable(onClick = onSignInOrOut)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = if (isSignedIn) "Đăng xuất" else "Đăng nhập",
                                    tint = if (isSignedIn) palette.crimson else palette.blue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = 10.dp, bottom = 8.dp), color = palette.separator)

                    Text(
                        text = "© $currentYear Phan Minh Trí",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
