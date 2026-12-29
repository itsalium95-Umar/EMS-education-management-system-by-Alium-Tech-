package com.ems.education

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ems.education.data.DemoDataSeeder
import com.ems.education.model.AcademicLevels
import com.ems.education.ui.components.EmsAvatar
import com.ems.education.ui.components.EmsDivider
import com.ems.education.ui.components.EmsFormDialog
import com.ems.education.ui.screens.*
import com.ems.education.ui.theme.*
import com.ems.education.viewmodel.EmsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        setContent {
            val vm: EmsViewModel = viewModel()
            val skin by vm.themeSkin.collectAsState()
            val branding by vm.branding.collectAsState()
            val defaultSystem by vm.defaultSystem.collectAsState()
            val notifPrefs by vm.notifPrefs.collectAsState()
            val students by vm.students.collectAsState()
            val fees by vm.fees.collectAsState()
            val staff by vm.staff.collectAsState()
            val payroll by vm.payroll.collectAsState()
            val subjects by vm.subjects.collectAsState()
            val schedule by vm.schedule.collectAsState()
            val attendance by vm.attendance.collectAsState()
            val reportCards by vm.reportCards.collectAsState()
            val alerts by vm.alerts.collectAsState()
            val statusBanner by vm.statusBanner.collectAsState()

            val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        runCatching { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            }

            val backupExportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri -> if (uri != null) vm.exportBackup(uri) }

            val backupImportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri -> if (uri != null) vm.importBackup(uri) }

            var activeTab by remember { mutableIntStateOf(0) }
            var studentsFeeMode by remember { mutableStateOf(false) }
            var academicsSubTab by remember { mutableIntStateOf(0) }
            var addStudentTrigger by remember { mutableIntStateOf(0) }
            var collectFeeTrigger by remember { mutableIntStateOf(0) }
            var addStaffTrigger by remember { mutableIntStateOf(0) }
            var showNotifications by remember { mutableStateOf(false) }
            var showMasterSheet by remember { mutableStateOf(false) }

            EmsLiquidGlassTheme(skin = skin) {
                val p = LocalGlassPalette.current
                val view = LocalView.current
                SideEffect {
                    runCatching {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !p.isDark
                        controller.isAppearanceLightNavigationBars = !p.isDark
                    }
                }

                val density = LocalDensity.current
                val imeVisible = WindowInsets.ime.getBottom(density) > 0

                Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
                    // Restrained ambient depth washes
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.bgGlowTopLeft, Color.Transparent),
                                center = Offset(size.width * 0.2f, 0f),
                                radius = size.width * 0.8f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.bgGlowTopRight, Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.14f),
                                radius = size.width * 0.68f
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .imePadding()
                            .padding(horizontal = EmsSpacing.md)
                    ) {
                        Spacer(Modifier.height(EmsSpacing.sm))

                        // Clean Minimal Top Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg, strong = true)
                                .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsAvatar(
                                name = branding.name,
                                imagePath = branding.logoPath,
                                size = EmsSize.avatarSm,
                                isLogo = true,
                                useDefaultBrandLogo = branding.name.isBlank() ||
                                    branding.name.trim().equals("EMS", ignoreCase = true)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = branding.name.ifBlank { "EMS" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = branding.tagline.ifBlank { "Education Management System" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.muted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(EmsSize.avatarSm)
                                    .clip(RoundedCornerShape(EmsRadius.sm))
                                    .background(p.surfaceSubtle)
                                    .clickable(role = Role.Button) { showNotifications = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = p.text,
                                    modifier = Modifier.size(EmsSize.iconMd)
                                )
                                if (alerts.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(EmsSpacing.xs)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(p.accent)
                                    )
                                }
                            }
                        }

                        // Status / Feedback Banner
                        AnimatedVisibility(
                            visible = statusBanner != null,
                            enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                            exit = fadeOut(tween(150)) + slideOutVertically { -it / 2 }
                        ) {
                            statusBanner?.let { msg ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = EmsSpacing.xs),
                                    shape = RoundedCornerShape(EmsRadius.md),
                                    color = p.glassStrong,
                                    border = BorderStroke(EmsSize.borderThin, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = p.accent,
                                            modifier = Modifier.size(EmsSize.iconSm)
                                        )
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.text,
                                            textAlign = TextAlign.Start,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = vm::clearBanner,
                                            contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                        ) {
                                            Text("OK", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(EmsSpacing.sm))

                        // Active Screen Content
                        Box(modifier = Modifier.weight(1f)) {
                            Crossfade(
                                targetState = activeTab,
                                animationSpec = tween(durationMillis = 160),
                                label = "main_tab"
                            ) { tab ->
                                when (tab) {
                                    0 -> HomeScreen(
                                        students = students,
                                        staff = staff,
                                        fees = fees,
                                        attendance = attendance,
                                        onNavigateTab = { activeTab = it; studentsFeeMode = false },
                                        onQuickAddStudent = {
                                            studentsFeeMode = false
                                            activeTab = 1
                                            addStudentTrigger++
                                        },
                                        onQuickCollectFee = {
                                            studentsFeeMode = true
                                            activeTab = 1
                                            collectFeeTrigger++
                                        },
                                        onQuickAddStaff = {
                                            activeTab = 2
                                            addStaffTrigger++
                                        },
                                        onOpenAcademicsSubTab = { sub ->
                                            academicsSubTab = sub
                                            activeTab = 3
                                        }
                                    )
                                    1 -> StudentsScreen(
                                        students = students,
                                        fees = fees,
                                        attendance = attendance,
                                        reportCards = reportCards,
                                        branding = branding,
                                        defaultSystem = defaultSystem,
                                        initialFeeMode = studentsFeeMode,
                                        openAddTrigger = addStudentTrigger,
                                        openCollectTrigger = collectFeeTrigger,
                                        onUpsertStudent = vm::upsertStudent,
                                        onDeleteStudent = vm::deleteStudent,
                                        onAddFee = vm::addFee,
                                        onDeleteFee = vm::deleteFee,
                                        onRemoveDemoStudents = vm::removeDemoStudents,
                                        onShowMessage = vm::showBanner
                                    )
                                    2 -> StaffScreen(
                                        staff = staff,
                                        payroll = payroll,
                                        openAddTrigger = addStaffTrigger,
                                        onUpsertStaff = vm::upsertStaff,
                                        onDeleteStaff = vm::deleteStaff,
                                        onUpsertPayroll = vm::upsertPayroll,
                                        onShowMessage = vm::showBanner
                                    )
                                    3 -> AcademicsScreen(
                                        students = students,
                                        subjects = subjects,
                                        schedule = schedule,
                                        attendance = attendance,
                                        reportCards = reportCards,
                                        branding = branding,
                                        defaultSystem = defaultSystem,
                                        subTab = academicsSubTab,
                                        onChangeSubTab = { academicsSubTab = it },
                                        onUpsertSubject = vm::upsertSubject,
                                        onUpsertSubjectsBatch = vm::upsertSubjectsBatch,
                                        onDeleteSubject = vm::deleteSubject,
                                        onUpsertSchedule = vm::upsertSchedule,
                                        onDeleteSchedule = vm::deleteSchedule,
                                        onSetAttendance = vm::setAttendance,
                                        onSetAttendanceBatch = vm::setAttendanceBatch,
                                        onClearAttendanceForDate = vm::deleteAttendanceForDateAndStudents,
                                        onSaveReportCard = vm::saveReportCard,
                                        onDeleteReportCard = vm::deleteReportCard,
                                        onShowMessage = vm::showBanner
                                    )
                                    4 -> SettingsScreen(
                                        themeSkin = skin,
                                        defaultSystem = defaultSystem,
                                        branding = branding,
                                        notifPrefs = notifPrefs,
                                        subjectCount = subjects.size,
                                        demoCount = students.count { DemoDataSeeder.isDemoStudentId(it.id) },
                                        onSelectTheme = vm::setTheme,
                                        onSelectDefaultSystem = vm::setDefaultSystem,
                                        onSaveBranding = vm::saveBranding,
                                        onSaveNotifPrefs = vm::saveNotifPrefs,
                                        onOpenSubjectsManager = {
                                            academicsSubTab = 3
                                            activeTab = 3
                                        },
                                        onOpenMasterSheet = {
                                            showMasterSheet = true
                                        },
                                        onCreateBackup = {
                                            backupExportLauncher.launch("EMS_Backup_${AcademicLevels.todayIso()}.json")
                                        },
                                        onRestoreBackup = {
                                            backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                                        },
                                        onLoadDemoStudents = vm::loadDemoStudents,
                                        onRemoveDemoStudents = vm::removeDemoStudents,
                                        onResetAll = vm::resetAllData,
                                        onShowMessage = vm::showBanner
                                    )
                                }
                            }
                        }
                    }

                    // 5-Tab Bottom Navigation Dock (auto-hides when soft keyboard opens)
                    AnimatedVisibility(
                        visible = !imeVisible,
                        enter = fadeIn(tween(150)) + slideInVertically { it },
                        exit = fadeOut(tween(120)) + slideOutVertically { it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        val tabs = listOf(
                            stringResource(R.string.nav_home) to Icons.Rounded.Home,
                            stringResource(R.string.nav_students) to Icons.Rounded.School,
                            stringResource(R.string.nav_staff) to Icons.Rounded.Groups,
                            stringResource(R.string.nav_academics) to Icons.Rounded.MenuBook,
                            stringResource(R.string.nav_settings) to Icons.Rounded.Settings
                        )
                        Surface(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(EmsRadius.lg),
                            color = p.dockBg,
                            border = BorderStroke(EmsSize.borderThin, p.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(EmsSpacing.xxs),
                                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                            ) {
                                tabs.forEachIndexed { idx, (label, icon) ->
                                    val selected = activeTab == idx
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 56.dp)
                                            .then(
                                                if (selected) Modifier.toneGradientSurface(p, EmsRadius.md)
                                                else Modifier.clip(RoundedCornerShape(EmsRadius.md))
                                            )
                                            .clickable(role = Role.Tab) {
                                                activeTab = idx
                                                if (idx == 1) studentsFeeMode = false
                                            }
                                            .padding(vertical = EmsSpacing.xs, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (selected) p.accentInk else p.muted,
                                            modifier = Modifier.size(EmsSize.iconMd)
                                        )
                                        Spacer(Modifier.height(EmsSpacing.xxs))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                lineHeight = 13.sp,
                                                letterSpacing = (-0.1).sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) p.accentInk else p.muted,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Structured Notifications Dialog
                    if (showNotifications) {
                        EmsFormDialog(
                            title = "Notifications",
                            subtitle = if (alerts.isEmpty()) "All caught up" else "${alerts.size} reminder(s)",
                            confirmLabel = "Done",
                            showConfirm = false,
                            dismissLabel = "Close",
                            onDismiss = { showNotifications = false },
                            onConfirm = { showNotifications = false }
                        ) {
                            if (alerts.isEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = EmsSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = null,
                                        tint = p.muted,
                                        modifier = Modifier.size(EmsSize.iconLg)
                                    )
                                    Text(
                                        text = "No pending alerts right now.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.muted,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            } else {
                                alerts.forEachIndexed { idx, alert ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(EmsRadius.sm))
                                            .clickable {
                                                activeTab = alert.tabIndex
                                                showNotifications = false
                                            }
                                            .padding(vertical = EmsSpacing.xs, horizontal = EmsSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                                    ) {
                                        Text(
                                            text = alert.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.text,
                                            textAlign = TextAlign.Start
                                        )
                                        Text(
                                            text = alert.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.muted,
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                    if (idx < alerts.lastIndex) {
                                        EmsDivider()
                                    }
                                }
                            }
                        }
                    }

                    if (showMasterSheet) {
                        MasterSheetScreen(
                            students = students,
                            staff = staff,
                            fees = fees,
                            payroll = payroll,
                            attendance = attendance,
                            reportCards = reportCards,
                            branding = branding,
                            onClose = { showMasterSheet = false },
                            onShowMessage = vm::showBanner
                        )
                    }
                }
            }
        }
    }
}
