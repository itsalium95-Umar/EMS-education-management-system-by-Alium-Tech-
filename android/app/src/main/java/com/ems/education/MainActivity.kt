package com.ems.education

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ems.education.ui.screens.*
import com.ems.education.ui.theme.EmsLiquidGlassTheme
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.viewmodel.EmsViewModel
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

            EmsLiquidGlassTheme(skin = skin) {
                val p = LocalGlassPalette.current
                Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
                    // Ambient radial glows matching CSS --bg-glow
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.bgGlowTopLeft, androidx.compose.ui.graphics.Color.Transparent),
                                center = Offset(size.width * 0.2f, 0f),
                                radius = size.width * 0.85f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.bgGlowTopRight, androidx.compose.ui.graphics.Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.15f),
                                radius = size.width * 0.7f
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Clean Top Header (No Skin Switcher Here)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, 20.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (branding.logoPath.isNotBlank() && File(branding.logoPath).exists()) {
                                    AsyncImage(
                                        model = File(branding.logoPath),
                                        contentDescription = branding.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                } else if (branding.name.isBlank() || branding.name.trim().equals("EMS", ignoreCase = true)) {
                                    Image(
                                        painter = painterResource(id = R.mipmap.ic_launcher),
                                        contentDescription = "EMS Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(p.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            branding.name.take(1).uppercase(),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            color = p.accentInk
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(branding.name.ifBlank { "EMS" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(branding.tagline, fontSize = 12.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .crystalGlass(p, 14.dp)
                                    .clickable { showNotifications = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = p.text)
                            }
                        }

                        statusBanner?.let { msg ->
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().crystalGlass(p, 14.dp).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(msg, fontSize = 12.sp, color = p.accent, modifier = Modifier.weight(1f))
                                TextButton(onClick = vm::clearBanner) { Text("OK") }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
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
                                    onDeleteFee = vm::deleteFee
                                )
                                2 -> StaffScreen(
                                    staff = staff,
                                    payroll = payroll,
                                    openAddTrigger = addStaffTrigger,
                                    onUpsertStaff = vm::upsertStaff,
                                    onDeleteStaff = vm::deleteStaff,
                                    onUpsertPayroll = vm::upsertPayroll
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
                                    onDeleteSubject = vm::deleteSubject,
                                    onUpsertSchedule = vm::upsertSchedule,
                                    onDeleteSchedule = vm::deleteSchedule,
                                    onSetAttendance = vm::setAttendance,
                                    onSaveReportCard = vm::saveReportCard
                                )
                                4 -> SettingsScreen(
                                    themeSkin = skin,
                                    defaultSystem = defaultSystem,
                                    branding = branding,
                                    notifPrefs = notifPrefs,
                                    subjectCount = subjects.size,
                                    onSelectTheme = vm::setTheme,
                                    onSelectDefaultSystem = vm::setDefaultSystem,
                                    onSaveBranding = vm::saveBranding,
                                    onSaveNotifPrefs = vm::saveNotifPrefs,
                                    onOpenSubjectsManager = {
                                        academicsSubTab = 3
                                        activeTab = 3
                                    },
                                    onCreateBackup = {
                                        backupExportLauncher.launch("EMS_Backup_${com.ems.education.model.AcademicLevels.todayIso()}.json")
                                    },
                                    onRestoreBackup = {
                                        backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onResetAll = vm::resetAllData
                                )
                            }
                        }
                    }

                    // 5-Tab Floating Liquid Glass Bottom Dock
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth()
                            .crystalGlass(p, 24.dp, strong = true)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "Home" to Icons.Default.Home,
                            "Students" to Icons.Default.School,
                            "Staff" to Icons.Default.Groups,
                            "Academics" to Icons.Default.MenuBook,
                            "Settings" to Icons.Default.Settings
                        )
                        tabs.forEachIndexed { idx, (label, icon) ->
                            val selected = activeTab == idx
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) p.accent else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        activeTab = idx
                                        if (idx == 1) studentsFeeMode = false
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(icon, contentDescription = label, tint = if (selected) p.accentInk else p.muted, modifier = Modifier.size(18.dp))
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (selected) p.accentInk else p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    if (showNotifications) {
                        AlertDialog(
                            onDismissRequest = { showNotifications = false },
                            title = { Text("Notification Center") },
                            text = {
                                if (alerts.isEmpty()) {
                                    Text("No pending offline alerts right now.")
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        alerts.forEach { a ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        activeTab = a.tabIndex
                                                        showNotifications = false
                                                    }
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Text(a.title, fontWeight = FontWeight.Bold)
                                                Text(a.detail, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showNotifications = false }) { Text("Close") }
                            }
                        )
                    }
                }
            }
        }
    }
}
