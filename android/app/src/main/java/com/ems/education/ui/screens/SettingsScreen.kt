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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.ui.components.*
import com.ems.education.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(
    themeSkin: ThemeSkin,
    defaultSystem: EducationSystem,
    branding: InstituteBranding,
    notifPrefs: NotificationPreferences,
    subjectCount: Int,
    demoCount: Int,
    onSelectTheme: (ThemeSkin) -> Unit,
    onSelectDefaultSystem: (EducationSystem) -> Unit,
    onSaveBranding: (InstituteBranding) -> Unit,
    onSaveNotifPrefs: (NotificationPreferences) -> Unit,
    onOpenSubjectsManager: () -> Unit,
    onOpenMasterSheet: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onLoadDemoStudents: () -> Unit,
    onRemoveDemoStudents: () -> Unit,
    onResetAll: () -> Unit,
    onShowMessage: (String) -> Unit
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
                onShowMessage("Institute logo updated.")
            }.onFailure {
                onShowMessage("Could not load selected image.")
            }
        }
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = EmsSize.bottomDockClearance + navBottomPad),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
    ) {
        // Appearance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Appearance", trailing = themeSkin.label)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    ThemeSkin.entries.chunked(2).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { skin ->
                                val active = skin == themeSkin
                                val skinPal = paletteFor(skin)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 76.dp)
                                        .clip(RoundedCornerShape(EmsRadius.md))
                                        .background(if (active) p.accentContainer else p.surfaceSubtle)
                                        .border(
                                            width = if (active) EmsSize.borderFocus else EmsSize.borderThin,
                                            color = if (active) p.accent else p.borderSubtle,
                                            shape = RoundedCornerShape(EmsRadius.md)
                                        )
                                        .clickable(role = Role.RadioButton) { onSelectTheme(skin) }
                                        .padding(EmsSpacing.sm),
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
                                                .border(EmsSize.borderThin, p.border, CircleShape)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
                                            listOf(skinPal.accent, skinPal.tone2, skinPal.tone3).forEach { tone ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(tone)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(EmsSpacing.xs))
                                    Text(
                                        text = skin.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = p.text,
                                        textAlign = TextAlign.Start,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Institute Profile
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Institute Profile")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                    ) {
                        EmsAvatar(
                            name = branding.name,
                            imagePath = branding.logoPath,
                            size = EmsSize.avatarLg,
                            isLogo = true,
                            useDefaultBrandLogo = branding.logoPath.isBlank()
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                        ) {
                            Text(
                                text = "Institute Logo",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.text,
                                textAlign = TextAlign.Start
                            )
                            Text(
                                text = "Shown on top bar, PDF receipts, and report cards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted,
                                textAlign = TextAlign.Start
                            )
                        }
                        OutlinedButton(
                            onClick = { logoPicker.launch("image/*") },
                            shape = RoundedCornerShape(EmsRadius.sm),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                            Spacer(Modifier.width(EmsSpacing.xxs))
                            Text(
                                text = if (branding.logoPath.isBlank()) "Upload" else "Change",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    EmsDivider()

                    EmsTextField(
                        value = instName,
                        onValueChange = { instName = it },
                        label = "Institute Name",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        )
                    )
                    EmsTextField(
                        value = instTag,
                        onValueChange = { instTag = it },
                        label = "Tagline",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        )
                    )
                    EmsTextField(
                        value = instPhone,
                        onValueChange = { instPhone = it },
                        label = "Contact Phone",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        )
                    )
                    EmsTextField(
                        value = instAddr,
                        onValueChange = { instAddr = it },
                        label = "Address",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        )
                    )
                    Button(
                        onClick = {
                            onSaveBranding(
                                branding.copy(
                                    name = instName.trim().ifBlank { "EMS" },
                                    tagline = instTag.trim().ifBlank { "Education Management System" },
                                    phone = instPhone.trim(),
                                    address = instAddr.trim()
                                )
                            )
                            onShowMessage("Institute profile saved.")
                        },
                        shape = RoundedCornerShape(EmsRadius.md),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.buttonHeight)
                    ) {
                        Text("Save Profile", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Academic System
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Academic System", trailing = defaultSystem.label)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    val boardOptions = EducationSystem.entries
                    EmsSegmentedControl(
                        options = listOf("Punjab", "Federal", "Cambridge"),
                        selectedIndex = boardOptions.indexOf(defaultSystem).coerceAtLeast(0),
                        onSelect = { idx ->
                            val sys = boardOptions[idx]
                            onSelectDefaultSystem(sys)
                            onShowMessage("Default system set to ${sys.label}.")
                        }
                    )
                    EmsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(EmsRadius.sm))
                            .clickable(role = Role.Button, onClick = onOpenSubjectsManager)
                            .padding(vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Subjects Manager", style = MaterialTheme.typography.titleSmall, color = p.text)
                            Text("$subjectCount configured subject(s)", style = MaterialTheme.typography.bodySmall, color = p.muted)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = p.muted,
                            modifier = Modifier.size(EmsSize.iconMd)
                        )
                    }
                }
            }
        }

        // Notifications
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Notifications")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs)
                ) {
                    NotifToggleRow("Fee due reminders", notifPrefs.feeDueEnabled) {
                        onSaveNotifPrefs(notifPrefs.copy(feeDueEnabled = it))
                    }
                    EmsDivider()
                    NotifToggleRow("Exam & test alerts", notifPrefs.paperAlertEnabled) {
                        onSaveNotifPrefs(notifPrefs.copy(paperAlertEnabled = it))
                    }
                    EmsDivider()
                    NotifToggleRow("Daily attendance reminder", notifPrefs.dailyAttendanceEnabled) {
                        onSaveNotifPrefs(notifPrefs.copy(dailyAttendanceEnabled = it))
                    }
                    EmsDivider()
                    NotifToggleRow("Staff payroll alerts", notifPrefs.staffPayrollEnabled) {
                        onSaveNotifPrefs(notifPrefs.copy(staffPayrollEnabled = it))
                    }
                }
            }
        }

        // Reports (Master Institute Sheet)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Reports")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(EmsRadius.sm))
                            .clickable(role = Role.Button, onClick = onOpenMasterSheet)
                            .padding(vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(EmsSize.iconMd)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Master Institute Sheet (Excel View)",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.text
                            )
                            Text(
                                text = "Spreadsheet view of all data & Landscape PDF export",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = p.muted,
                            modifier = Modifier.size(EmsSize.iconMd)
                        )
                    }
                }
            }
        }

        // Backup & Data
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Backup & Data")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onCreateBackup,
                            shape = RoundedCornerShape(EmsRadius.md),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
                        ) {
                            Text("Export Backup", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onRestoreBackup,
                            shape = RoundedCornerShape(EmsRadius.md),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
                        ) {
                            Text("Restore Backup", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = if (demoCount > 0) onRemoveDemoStudents else onLoadDemoStudents,
                        shape = RoundedCornerShape(EmsRadius.md),
                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                    ) {
                        Text(
                            text = if (demoCount > 0) "Remove Sample Students ($demoCount)" else "Load 50 Sample Students",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (demoCount > 0) p.bad else p.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    EmsDivider()
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = p.bad,
                            modifier = Modifier.size(EmsSize.iconSm)
                        )
                        Spacer(Modifier.width(EmsSpacing.xs))
                        Text(
                            text = "Reset All Data",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.bad
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        EmsConfirmDialog(
            title = "Reset All Data?",
            message = "This permanently deletes all students, staff, fees, attendance, and exam records on this device.",
            confirmLabel = "Confirm Reset",
            onDismiss = { showResetConfirm = false },
            onConfirm = {
                showResetConfirm = false
                onResetAll()
            }
        )
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val p = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = EmsSize.minTouchTarget)
            .padding(vertical = EmsSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = p.text,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
