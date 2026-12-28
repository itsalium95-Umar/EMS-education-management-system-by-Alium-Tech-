package com.ems.education.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.paletteFor
import com.ems.education.ui.theme.toneGradientSurface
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
            runCatching {
                val dir = File(context.filesDir, "images").apply { mkdirs() }
                val dest = File(dir, "institute_logo.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                onSaveBranding(branding.copy(logoPath = dest.absolutePath))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 6 Liquid Glass Themes (3-Tone Shades)
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Liquid Glass Themes", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                    Text("6 Skins · 3-Tone", fontSize = 11.sp, color = p.muted)
                }
                ThemeSkin.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { skin ->
                            val active = skin == themeSkin
                            val skinPal = paletteFor(skin)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(p.glassStrong)
                                    .border(
                                        width = if (active) 1.5.dp else 0.8.dp,
                                        color = if (active) p.accent else p.border,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectTheme(skin) }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(skinPal.bg)
                                            .border(0.8.dp, Color(0x4DFFFFFF), CircleShape)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        listOf(skinPal.accent, skinPal.tone2, skinPal.tone3).forEach { tone ->
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(tone)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = skin.label,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.text,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        // Institute Branding
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Institute Branding", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                OutlinedButton(
                    onClick = { logoPicker.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(if (branding.logoPath.isBlank()) "Upload Institute Logo" else "Change Institute Logo")
                }
                OutlinedTextField(value = instName, onValueChange = { instName = it }, label = { Text("Institute Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = instTag, onValueChange = { instTag = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = instPhone, onValueChange = { instPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = instAddr, onValueChange = { instAddr = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) { Text("Save Branding") }
            }
        }

        // Education System & Subjects Shortcut
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Class Level System", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    EducationSystem.entries.forEach { sys ->
                        val active = defaultSystem == sys
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .then(
                                    if (active) Modifier.toneGradientSurface(p, 14.dp)
                                    else Modifier.crystalGlass(p, 14.dp, strong = true)
                                )
                                .clickable { onSelectDefaultSystem(sys) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (sys == EducationSystem.PACTA) "PACTA (KG-12)" else "Cambridge O/A",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) p.accentInk else p.text,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenSubjectsManager,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Open Subjects Manager ($subjectCount Subjects)")
                }
            }
        }

        // Notifications
        item {
            Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Offline Backup & Restore", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onCreateBackup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                    ) { Text("Create Backup", fontSize = 12.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp)
                    ) { Text("Restore Backup", fontSize = 12.sp, maxLines = 1) }
                }
                TextButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("Reset All Data", color = p.bad, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Data?", fontWeight = FontWeight.Bold) },
            text = { Text("This permanently deletes all offline records on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) { Text("Confirm Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val p = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, fontSize = 13.sp, color = p.text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
