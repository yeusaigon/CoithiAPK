package vn.personal.coithi

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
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
import vn.personal.coithi.reminder.NotificationTestResult
import vn.personal.coithi.ui.CoithiViewModel
import vn.personal.coithi.ui.MainTab
import vn.personal.coithi.ui.screens.CoithiSplashOverlay
import vn.personal.coithi.ui.screens.DashboardScreen
import vn.personal.coithi.ui.screens.FaqDialog
import vn.personal.coithi.ui.screens.IncomeScreen
import vn.personal.coithi.ui.screens.LoginScreen
import vn.personal.coithi.ui.screens.ScheduleFormSheet
import vn.personal.coithi.ui.screens.SettingsScreen
import vn.personal.coithi.ui.screens.StatsAndTkbScreen
import vn.personal.coithi.ui.theme.CoithiTheme
import vn.personal.coithi.ui.theme.LocalSemanticTokens
import vn.personal.coithi.ui.theme.ScreenWidthTier
import vn.personal.coithi.ui.theme.isReduceMotionEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: CoithiViewModel by viewModels()

    private fun dispatchIncomingImageShare(incoming: Intent?) {
        if (incoming == null) return
        val action = incoming.action
        if (action == Intent.ACTION_SEND && incoming.type?.startsWith("image/") == true) {
            val uri = IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
            if (uri != null) {
                viewModel.importFromOneUniImages(listOf(uri))
            }
        } else if (action == Intent.ACTION_SEND_MULTIPLE && incoming.type?.startsWith("image/") == true) {
            val uris = IntentCompat.getParcelableArrayListExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
            if (!uris.isNullOrEmpty()) {
                viewModel.importFromOneUniImages(uris)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchIncomingImageShare(intent)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dispatchIncomingImageShare(intent)

        setContent {
            val context = LocalContext.current
            val clipboardManager = LocalClipboardManager.current
            val state by viewModel.uiState.collectAsState()
            var activeTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
            var showSplashOverlay by rememberSaveable { mutableStateOf(true) }
            var offlineBypass by rememberSaveable { mutableStateOf(false) }
            var signingIn by remember { mutableStateOf(false) }

            var formOpen by remember { mutableStateOf(false) }
            var editingSchedule by remember { mutableStateOf<ScheduleItem?>(null) }
            var showToolsMenu by remember { mutableStateOf(false) }
            var showExportIcsDialog by remember { mutableStateOf(false) }
            var showDeleteUpcomingDialog by remember { mutableStateOf(false) }
            var showIncomeRateSheet by remember { mutableStateOf(false) }
            var showFaqDialog by remember { mutableStateOf(false) }

            val dashboardListState = rememberLazyListState()
            val isFabExpanded by remember {
                derivedStateOf {
                    dashboardListState.firstVisibleItemIndex == 0 &&
                        dashboardListState.firstVisibleItemScrollOffset < 40
                }
            }
            val reduceMotion = remember(context) { isReduceMotionEnabled(context) }

            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()

            val excelImportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) viewModel.parseExcelImport(uri)
            }

            val oneUniImageLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                if (uris.isNotEmpty()) viewModel.importFromOneUniImages(uris)
            }

            val calendarPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.syncRoomsFromSystemCalendar()
                } else {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Cần cấp quyền Đọc Lịch để đối chiếu phòng thi từ Lịch máy.")
                    }
                }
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

            var pendingTestNotificationAfterPerm by remember { mutableStateOf(false) }
            val notificationPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (pendingTestNotificationAfterPerm) {
                    pendingTestNotificationAfterPerm = false
                    if (granted) {
                        viewModel.sendTestNotification()
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Cần cấp quyền Thông báo để kiểm tra nhắc lịch.")
                        }
                    }
                } else {
                    viewModel.setReminderSettings(state.reminderSettings.copy(enabled = granted))
                }
            }

            fun openExcelPicker() {
                excelImportLauncher.launch(
                    arrayOf(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/octet-stream"
                    )
                )
            }

            fun openOneUniImagePicker() {
                oneUniImageLauncher.launch(arrayOf("image/*"))
            }

            fun triggerCalendarRoomSync() {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.READ_CALENDAR
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.syncRoomsFromSystemCalendar()
                } else {
                    calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                }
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

            // Predictive Back support for modals and non-home destinations
            BackHandler(enabled = showFaqDialog || formOpen || activeTab != MainTab.DASHBOARD) {
                when {
                    showFaqDialog -> showFaqDialog = false
                    formOpen -> formOpen = false
                    activeTab != MainTab.DASHBOARD -> activeTab = MainTab.DASHBOARD
                }
            }

            CoithiTheme(
                themeMode = state.themeMode,
                dynamicColor = state.dynamicColorEnabled
            ) {
                val showLoginGate = state.isFirebaseConfigured && state.authUser == null && !offlineBypass

                Box(modifier = Modifier.fillMaxSize()) {
                    if (showLoginGate) {
                        LoginScreen(
                            signingIn = signingIn,
                            onGoogleSignIn = ::triggerGoogleSignIn,
                            onContinueOffline = { offlineBypass = true }
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val widthTier = ScreenWidthTier.fromWidth(maxWidth)
                            val semantic = LocalSemanticTokens.current

                            val mainScaffold: @Composable () -> Unit = {
                                Scaffold(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                    topBar = {
                                        Column(
                                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                        ) {
                                            TopAppBar(
                                                colors = TopAppBarDefaults.topAppBarColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                                                ),
                                                title = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        if (activeTab == MainTab.DASHBOARD) {
                                                            Surface(
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = Color.White,
                                                                shadowElevation = 2.dp,
                                                                modifier = Modifier.size(width = 56.dp, height = 38.dp)
                                                            ) {
                                                                Image(
                                                                    painter = painterResource(id = R.drawable.coithi_mark),
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Fit,
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = activeTab.title,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                },
                                                actions = {
                                                    val synced = state.isFirebaseConfigured && state.authUser != null
                                                    val syncLabel = when {
                                                        !state.isFirebaseConfigured -> "Trên máy"
                                                        state.authUser == null -> "Đăng nhập"
                                                        state.isSyncing -> "Đang tải"
                                                        else -> "Cloud"
                                                    }
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 48.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .clickable {
                                                                if (state.isFirebaseConfigured && state.authUser == null) {
                                                                    triggerGoogleSignIn()
                                                                } else {
                                                                    activeTab = MainTab.SETTINGS
                                                                }
                                                            }
                                                            .padding(horizontal = 4.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = if (synced) semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (synced) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
                                                                    contentDescription = null,
                                                                    tint = if (synced) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Text(
                                                                    text = syncLabel,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (synced) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }

                                                    IconButton(onClick = { showFaqDialog = true }) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                                            contentDescription = "Hướng dẫn & Lưu ý"
                                                        )
                                                    }

                                                    when (activeTab) {
                                                        MainTab.DASHBOARD -> {
                                                            Box {
                                                                IconButton(onClick = { showToolsMenu = true }) {
                                                                    Icon(
                                                                        imageVector = Icons.Outlined.MoreVert,
                                                                        contentDescription = "Tiện ích lịch thi"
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
                                                                            openExcelPicker()
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Quét ảnh OneUni") },
                                                                        leadingIcon = { Icon(Icons.Outlined.DocumentScanner, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            openOneUniImagePicker()
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Đồng bộ phòng từ Lịch máy") },
                                                                        leadingIcon = { Icon(Icons.Outlined.Sync, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            triggerCalendarRoomSync()
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Xuất file Excel (.xlsx)") },
                                                                        leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            viewModel.exportExcelAndShare()
                                                                        }
                                                                    )
                                                                    DropdownMenuItem(
                                                                        text = { Text("Xuất lịch (.ics)") },
                                                                        leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            showExportIcsDialog = true
                                                                        }
                                                                    )
                                                                    HorizontalDivider()
                                                                    DropdownMenuItem(
                                                                        text = { Text("Xóa lịch theo tháng", color = MaterialTheme.colorScheme.error) },
                                                                        leadingIcon = {
                                                                            Icon(
                                                                                Icons.Outlined.DeleteOutline,
                                                                                contentDescription = null,
                                                                                tint = MaterialTheme.colorScheme.error
                                                                            )
                                                                        },
                                                                        onClick = {
                                                                            showToolsMenu = false
                                                                            showDeleteUpcomingDialog = true
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        MainTab.INCOME -> {
                                                            IconButton(onClick = { showIncomeRateSheet = true }) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Tune,
                                                                    contentDescription = "Cấu hình đơn giá"
                                                                )
                                                            }
                                                            IconButton(onClick = { viewModel.exportCurrentIncomePdf() }) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.PictureAsPdf,
                                                                    contentDescription = "Xuất báo cáo PDF",
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }

                                                        else -> Unit
                                                    }
                                                }
                                            )
                                            // Coi Thi THi 3-color signature ribbon
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.5.dp)
                                            ) {
                                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(semantic.brandAzure))
                                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(semantic.brandCrimson))
                                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(semantic.brandAmber))
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        if (widthTier == ScreenWidthTier.COMPACT) {
                                            NavigationBar(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                            ) {
                                                MainTab.entries.forEach { tab ->
                                                    val selected = activeTab == tab
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { activeTab = tab },
                                                        icon = {
                                                            Icon(
                                                                imageVector = tabIcon(tab, selected),
                                                                contentDescription = tab.navLabel
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = tab.navLabel,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    floatingActionButton = {
                                        if (activeTab == MainTab.DASHBOARD) {
                                            ExtendedFloatingActionButton(
                                                expanded = isFabExpanded,
                                                onClick = {
                                                    editingSchedule = null
                                                    formOpen = true
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                                icon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Add,
                                                        contentDescription = "Thêm lịch thi"
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        text = "Thêm lịch",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                            )
                                        }
                                    }
                                ) { innerPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding)
                                    ) {
                                        AnimatedContent(
                                            targetState = activeTab,
                                            transitionSpec = {
                                                if (reduceMotion) {
                                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                                } else {
                                                    (fadeIn(tween(220)) + scaleIn(
                                                        initialScale = 0.985f,
                                                        animationSpec = tween(220)
                                                    )) togetherWith fadeOut(tween(140))
                                                }
                                            },
                                            label = "coithi_tab_transition"
                                        ) { tab ->
                                            when (tab) {
                                                MainTab.DASHBOARD -> DashboardScreen(
                                                    state = state,
                                                    widthTier = widthTier,
                                                    listState = dashboardListState,
                                                    showExportIcsDialog = showExportIcsDialog,
                                                    showDeleteUpcomingDialog = showDeleteUpcomingDialog,
                                                    onDismissExportIcsDialog = { showExportIcsDialog = false },
                                                    onDismissDeleteUpcomingDialog = { showDeleteUpcomingDialog = false },
                                                    onSelectFilter = viewModel::setScheduleFilter,
                                                    onSearchQueryChange = viewModel::setSearchQuery,
                                                    onOpenAddSchedule = {
                                                        editingSchedule = null
                                                        formOpen = true
                                                    },
                                                    onOpenImportExcel = ::openExcelPicker,
                                                    onOpenScanOneUni = ::openOneUniImagePicker,
                                                    onQuickUpdateRoom = viewModel::updateScheduleNoteQuick,
                                                    onCopySchedule = { summaryText ->
                                                        clipboardManager.setText(AnnotatedString(summaryText))
                                                        viewModel.notifyCopiedShareText()
                                                    },
                                                    onEditSchedule = {
                                                        editingSchedule = it
                                                        formOpen = true
                                                    },
                                                    onDeleteSchedule = viewModel::deleteSchedule,
                                                    onExportIcs = viewModel::shareIcsForSchedules,
                                                    onDeleteUpcomingByMonths = viewModel::deleteUpcomingByMonths,
                                                    onConfirmExcelImport = viewModel::confirmExcelImport,
                                                    onDismissExcelImport = viewModel::dismissExcelImportPreview,
                                                    onToggleSyncCandidate = viewModel::toggleSyncCandidate,
                                                    onConfirmSyncCandidates = viewModel::confirmSyncCandidates,
                                                    onDismissSyncCandidates = viewModel::dismissSyncCandidates
                                                )

                                                MainTab.STATS_TKB -> StatsAndTkbScreen(
                                                    state = state,
                                                    widthTier = widthTier,
                                                    onDeleteSchedule = viewModel::deleteSchedule
                                                )

                                                MainTab.INCOME -> IncomeScreen(
                                                    state = state,
                                                    widthTier = widthTier,
                                                    showRateSheet = showIncomeRateSheet,
                                                    onSelectMonth = viewModel::setIncomeSelectedMonth,
                                                    onShowDatesChange = viewModel::setIncomeShowDates,
                                                    onDismissRateSheet = { showIncomeRateSheet = false },
                                                    onOpenRateSheet = { showIncomeRateSheet = true },
                                                    onSaveIncomeSettings = viewModel::saveIncomeSettings,
                                                    onExportPdf = { viewModel.exportCurrentIncomePdf() }
                                                )

                                                MainTab.SETTINGS -> SettingsScreen(
                                                    state = state,
                                                    widthTier = widthTier,
                                                    onGoogleSignInClick = ::triggerGoogleSignIn,
                                                    onSignOutClick = { viewModel.signOut() },
                                                    onReminderToggle = { enabled ->
                                                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                            val granted = ContextCompat.checkSelfPermission(
                                                                this@MainActivity,
                                                                Manifest.permission.POST_NOTIFICATIONS
                                                            ) == PackageManager.PERMISSION_GRANTED
                                                            if (granted) {
                                                                viewModel.setReminderSettings(
                                                                    state.reminderSettings.copy(enabled = true)
                                                                )
                                                            } else {
                                                                notificationPermLauncher.launch(
                                                                    Manifest.permission.POST_NOTIFICATIONS
                                                                )
                                                            }
                                                        } else {
                                                            viewModel.setReminderSettings(
                                                                state.reminderSettings.copy(enabled = enabled)
                                                            )
                                                        }
                                                    },
                                                    onReminderMinutesChange = { mins ->
                                                        viewModel.setReminderSettings(
                                                            state.reminderSettings.copy(minutesBefore = mins)
                                                        )
                                                    },
                                                    onTestNotificationClick = {
                                                        val res = viewModel.sendTestNotification()
                                                        if (res == NotificationTestResult.PERMISSION_REQUIRED &&
                                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                                        ) {
                                                            pendingTestNotificationAfterPerm = true
                                                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                    },
                                                    onSaveSchoolSettings = viewModel::saveSchoolSettings,
                                                    onBackupJsonClick = {
                                                        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                                        backupExportLauncher.launch("backup_coithi_$dateStr.json")
                                                    },
                                                    onRestoreJsonClick = {
                                                        backupRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                                                    },
                                                    onThemeModeChange = viewModel::setThemeMode,
                                                    onDynamicColorChange = viewModel::setDynamicColorEnabled,
                                                    onOpenFaqClick = { showFaqDialog = true },
                                                    onCheckUpdatesClick = { viewModel.checkForUpdates(manual = true) },
                                                    onDeleteByMonths = viewModel::deleteAllByMonths,
                                                    onDeleteAll = viewModel::deleteAllSchedules
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            when (widthTier) {
                                ScreenWidthTier.EXPANDED -> {
                                    PermanentNavigationDrawer(
                                        drawerContent = {
                                            CoithiExpandedDrawerSheet(
                                                activeTab = activeTab,
                                                userName = state.authUser?.displayName ?: "Chế độ cục bộ",
                                                userEmail = state.authUser?.email ?: if (state.isFirebaseConfigured) "Chưa đăng nhập" else "Lưu trữ trên máy",
                                                isSignedIn = state.authUser != null,
                                                onSelectTab = { activeTab = it },
                                                onSignInOrOut = {
                                                    if (state.authUser != null) viewModel.signOut()
                                                    else triggerGoogleSignIn()
                                                }
                                            )
                                        },
                                        content = mainScaffold
                                    )
                                }

                                ScreenWidthTier.MEDIUM -> {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier
                                                .statusBarsPadding()
                                                .navigationBarsPadding(),
                                            header = {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color.White,
                                                    shadowElevation = 2.dp,
                                                    modifier = Modifier
                                                        .padding(top = 8.dp, bottom = 12.dp)
                                                        .size(width = 52.dp, height = 36.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.coithi_mark),
                                                        contentDescription = "Coi Thi",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        ) {
                                            MainTab.entries.forEach { tab ->
                                                val selected = activeTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { activeTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = tabIcon(tab, selected),
                                                            contentDescription = tab.navLabel
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tab.navLabel,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            mainScaffold()
                                        }
                                    }
                                }

                                ScreenWidthTier.COMPACT -> mainScaffold()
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

                    if (showFaqDialog) {
                        FaqDialog(onDismiss = { showFaqDialog = false })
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
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Tải về")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { viewModel.dismissUpdateDialog(skipTag = true) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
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

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DASHBOARD -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    MainTab.STATS_TKB -> if (selected) Icons.AutoMirrored.Filled.ShowChart else Icons.AutoMirrored.Outlined.ShowChart
    MainTab.INCOME -> if (selected) Icons.Filled.MonetizationOn else Icons.Outlined.MonetizationOn
    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
private fun CoithiExpandedDrawerSheet(
    activeTab: MainTab,
    userName: String,
    userEmail: String,
    isSignedIn: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onSignInOrOut: () -> Unit
) {
    PermanentDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.width(248.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(width = 58.dp, height = 40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.coithi_mark),
                            contentDescription = "Coi Thi",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Coi Thi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Trợ lý lịch coi thi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                MainTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationDrawerItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = tabIcon(tab, selected),
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = tab.navLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = onSignInOrOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.AutoMirrored.Outlined.Logout else Icons.Outlined.CloudQueue,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSignedIn) "Đăng xuất" else "Đăng nhập Google")
                    }
                }
            }
        }
    }
}
