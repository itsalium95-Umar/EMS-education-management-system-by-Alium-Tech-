package com.ems.education.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(
    themeSkin: ThemeSkin,
    defaultSystem: EducationSystem,
    branding: InstituteBranding,
    notifPrefs: NotificationPreferences,
    subjectCount: Int,
    onSelectTheme: (ThemeSkin) -> Unit,
    onSelectDefaultSystem: (EducationSystem) -> Unit,
    onSaveBranding: (InstituteBranding) -> Unit,
    onSaveNotifPrefs: (NotificationPreferences) -> Unit,
    onOpenSubjectsManager: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current

    var instName by remember(branding.name) { mutableStateOf(branding.name) }
    var instTag by remember(branding.tagline) { mutableStateOf(branding.tagline) }
    var instPhone by remember(branding.phone) { mutableStateOf(branding.phone) }
    var instAddr by remember(branding.address) { mutableStateOf(branding.address) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val dest = File(dir, "institute_logo.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            onSaveBranding(branding.copy(logoPath = dest.absolutePath))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 4 Liquid Glass Skins
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Liquid Glass Skins", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                ThemeSkin.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { skin ->
                            val active = skin == themeSkin
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.glassStrong)
                                    .border(
                                        width = if (active) 1.5.dp else 0.8.dp,
                                        color = if (active) p.accent else p.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(skin) }
                                    .padding(12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(skin.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            }
                        }
                    }
                }
            }
        }

        // Institute Branding
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Institute Branding", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                OutlinedButton(onClick = { logoPicker.launch("image/*") }) {
                    Text(if (branding.logoPath.isBlank()) "Upload Institute Logo" else "Change Institute Logo")
                }
                OutlinedTextField(value = instName, onValueChange = { instName = it }, label = { Text("Institute Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instTag, onValueChange = { instTag = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instPhone, onValueChange = { instPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instAddr, onValueChange = { instAddr = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveBranding(
                            branding.copy(
                                name = instName.ifBlank { "EMS" },
                                tagline = instTag.ifBlank { "Education Management System" },
                                phone = instPhone,
                                address = instAddr
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Branding") }
            }
        }

        // Education System & Subjects Shortcut
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Class Level System", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EducationSystem.entries.forEach { sys ->
                        FilterChip(
                            selected = defaultSystem == sys,
                            onClick = { onSelectDefaultSystem(sys) },
                            label = { Text(sys.label) }
                        )
                    }
                }
                OutlinedButton(onClick = onOpenSubjectsManager, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Subjects Manager ($subjectCount Subjects)")
                }
            }
        }

        // Notifications
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Offline Notification Alerts", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                NotifToggleRow("Fee Due Reminders", notifPrefs.feeDueEnabled) {
                    onSaveNotifPrefs(notifPrefs.copy(feeDueEnabled = it))
                }
                NotifToggleRow("Paper / Test Alerts", notifPrefs.paperAlertEnabled) {
                    onSaveNotifPrefs(notifPrefs.copy(paperAlertEnabled = it))
                }
                NotifToggleRow("Daily Attendance Reminder", notifPrefs.dailyAttendanceEnabled) {
                    onSaveNotifPrefs(notifPrefs.copy(dailyAttendanceEnabled = it))
                }
                NotifToggleRow("Staff Payroll Alerts", notifPrefs.staffPayrollEnabled) {
                    onSaveNotifPrefs(notifPrefs.copy(staffPayrollEnabled = it))
                }
            }
        }

        // Backup, Restore & Reset
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Offline Backup & Restore", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onCreateBackup, modifier = Modifier.weight(1f)) { Text("Create Backup") }
                    OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f)) { Text("Restore Backup") }
                }
                TextButton(onClick = { showResetConfirm = true }) {
                    Text("Reset All Data", color = p.bad)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Data?") },
            text = { Text("This permanently deletes all offline records on this device.") },
            confirmButton = {
                Button(onClick = {
                    showResetConfirm = false
                    onResetAll()
                }) { Text("Confirm Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val p = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = p.text)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
