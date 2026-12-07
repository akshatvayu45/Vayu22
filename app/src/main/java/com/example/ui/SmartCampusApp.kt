package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.ui.components.RolePill
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminManageScreen
import com.example.ui.screens.AdminTimetableScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.NoticesAndReportsScreen
import com.example.ui.screens.StudentAttendanceScreen
import com.example.ui.screens.StudentScanQrScreen
import com.example.ui.screens.TeacherClassesScreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SkyCyan

private data class NavTabItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun SmartCampusApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel: CampusViewModel = viewModel(factory = CampusViewModel.Factory(context))
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val snapshot by viewModel.campusSnapshot.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val clashMessages by viewModel.clashMessages.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val activeQrSession by viewModel.activeQrSession.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()

    when (val state = authState) {
        is AuthUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is AuthUiState.Unauthenticated -> {
            AuthScreen(
                departments = snapshot.departments,
                authError = authError,
                onLogin = viewModel::login,
                onRegister = viewModel::register,
                onQuickDemoLogin = viewModel::quickDemoLogin,
                onClearError = viewModel::clearAuthError,
                modifier = modifier
            )
        }
        is AuthUiState.Authenticated -> {
            AuthenticatedPortalShell(
                user = state.user,
                viewModel = viewModel,
                snapshot = snapshot,
                clashMessages = clashMessages,
                statusBanner = statusBanner,
                activeQrSession = activeQrSession,
                scanResult = scanResult,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedPortalShell(
    user: UserEntity,
    viewModel: CampusViewModel,
    snapshot: com.example.data.CampusSnapshot,
    clashMessages: List<String>,
    statusBanner: String?,
    activeQrSession: ActiveQrSessionUi?,
    scanResult: com.example.data.MarkAttendanceResult?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            snackbarHostState.showSnackbar(statusBanner)
            viewModel.clearStatusBanner()
        }
    }

    val navItems = remember(user.role) {
        when (user.role) {
            UserRole.ADMIN -> listOf(
                NavTabItem("admin_dash", "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                NavTabItem("admin_manage", "Manage", Icons.Filled.ManageAccounts, Icons.Outlined.ManageAccounts),
                NavTabItem("admin_timetable", "Timetable", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
                NavTabItem("notices_reports", "Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment)
            )
            UserRole.TEACHER -> listOf(
                NavTabItem("teacher_classes", "My Classes", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
                NavTabItem("notices_reports", "Notices", Icons.Filled.Campaign, Icons.Outlined.Campaign)
            )
            UserRole.STUDENT -> listOf(
                NavTabItem("student_attendance", "Attendance", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
                NavTabItem("student_scan", "Scan QR", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner),
                NavTabItem("notices_reports", "Notices", Icons.Filled.Campaign, Icons.Outlined.Campaign)
            )
        }
    }

    var selectedTabIdx by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var manageSubTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    val safeTabIdx = selectedTabIdx.coerceIn(0, navItems.lastIndex)
    val activeTab = navItems[safeTabIdx]

    if (safeTabIdx != 0) {
        BackHandler { selectedTabIdx = 0 }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MidnightNavy,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = "SC",
                        style = MaterialTheme.typography.titleLarge,
                        color = SkyCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.size(20.dp))
                    navItems.forEachIndexed { idx, item ->
                        NavigationRailItem(
                            selected = safeTabIdx == idx,
                            onClick = { selectedTabIdx = idx },
                            icon = {
                                Icon(
                                    imageVector = if (safeTabIdx == idx) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MidnightNavy,
                                selectedTextColor = SkyCyan,
                                indicatorColor = SkyCyan,
                                unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                unselectedTextColor = Color.White.copy(alpha = 0.72f)
                            ),
                            modifier = Modifier.testTag("nav_${item.id}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Smart Campus",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                RolePill(role = user.role)
                            }
                        },
                        actions = {
                            Text(
                                text = user.fullName.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            IconButton(
                                onClick = viewModel::logout,
                                modifier = Modifier.testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_logout)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEachIndexed { idx, item ->
                                NavigationBarItem(
                                    selected = safeTabIdx == idx,
                                    onClick = { selectedTabIdx = idx },
                                    icon = {
                                        Icon(
                                            imageVector = if (safeTabIdx == idx) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.id}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)

                    when (activeTab.id) {
                        "admin_dash" -> AdminDashboardScreen(
                            snapshot = snapshot,
                            onNavigateToManage = { tab ->
                                manageSubTab = tab
                                selectedTabIdx = 1
                            },
                            onNavigateToTimetable = { selectedTabIdx = 2 },
                            modifier = contentModifier
                        )
                        "admin_manage" -> AdminManageScreen(
                            snapshot = snapshot,
                            initialTab = manageSubTab,
                            onCreateUser = viewModel::createUser,
                            onCreateDepartment = viewModel::createDepartment,
                            onCreateCourse = viewModel::createCourse,
                            onCreateSection = viewModel::createSection,
                            onCreateRoom = viewModel::createRoom,
                            onToggleEnrollment = viewModel::toggleEnrollment,
                            modifier = contentModifier
                        )
                        "admin_timetable" -> AdminTimetableScreen(
                            snapshot = snapshot,
                            clashMessages = clashMessages,
                            onSaveSlot = { sec, room, day, start, end, editId ->
                                viewModel.saveTimetableSlot(sec, room, day, start, end, editId)
                            },
                            onDeleteSlot = viewModel::deleteTimetableSlot,
                            onClearClashes = viewModel::clearClashMessages,
                            modifier = contentModifier
                        )
                        "teacher_classes" -> TeacherClassesScreen(
                            teacher = user,
                            snapshot = snapshot,
                            activeQrSession = activeQrSession,
                            onOpenSession = viewModel::openSessionForSlot,
                            onRotateSessionNow = viewModel::rotateActiveSessionNow,
                            onCloseSession = viewModel::closeActiveSession,
                            onToggleManualAttendance = viewModel::toggleManualAttendance,
                            modifier = contentModifier
                        )
                        "student_attendance" -> StudentAttendanceScreen(
                            student = user,
                            snapshot = snapshot,
                            onNavigateToScanQr = { selectedTabIdx = 1 },
                            modifier = contentModifier
                        )
                        "student_scan" -> StudentScanQrScreen(
                            student = user,
                            snapshot = snapshot,
                            scanResult = scanResult,
                            onTokenDetected = { token -> viewModel.submitScannedToken(user.id, token) },
                            onClearResult = viewModel::clearScanResult,
                            modifier = contentModifier
                        )
                        "notices_reports" -> NoticesAndReportsScreen(
                            currentUser = user,
                            snapshot = snapshot,
                            onPostNotice = { title, body, deptId, secId ->
                                viewModel.postNotice(user.id, title, body, deptId, secId)
                            },
                            onExportCsv = { viewModel.exportCsv(context, user) },
                            onExportPdf = { viewModel.exportPdf(context, user) },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
