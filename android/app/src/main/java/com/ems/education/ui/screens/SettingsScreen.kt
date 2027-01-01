package com.ems.education.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onRemoveDemoStudents: () -> Unit,
    onResetAll: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var instName by remember(branding.name) { mutableStateOf(branding.name) }
    var instTag by remember(branding.tagline) { mutableStateOf(branding.tagline) }
    var instPhone by remember(branding.phone) { mutableStateOf(branding.phone) }
    var instAddr by remember(branding.address) { mutableStateOf(branding.address) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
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
    val primaryThemes = remember {
        listOf(ThemeSkin.AMOLED, ThemeSkin.NAVY, ThemeSkin.DAYLIGHT, ThemeSkin.EMERALD)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .emsProgressiveFadeEdges(edgeColor = p.bg, topFade = 12.dp, bottomFade = 36.dp)
            .emsRubberBandOverscroll(),
        contentPadding = PaddingValues(
            start = EmsSpacing.screen,
            end = EmsSpacing.screen,
            top = EmsSpacing.xs,
            bottom = EmsSize.bottomDockClearance + navBottomPad
        ),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.lg)
    ) {
        // Appearance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Appearance", trailing = themeSkin.label)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    primaryThemes.chunked(2).forEach { row ->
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
                                        .defaultMinSize(minHeight = 88.dp)
                                        .clip(RoundedCornerShape(EmsRadius.md))
                                        .background(if (active) p.accentContainer else p.surfaceSubtle)
                                        .border(
                                            width = if (active) EmsSize.borderFocus else EmsSize.borderThin,
                                            color = if (active) p.accent else p.borderSubtle,
                                            shape = RoundedCornerShape(EmsRadius.md)
                                        )
                                        .clickable(role = Role.RadioButton) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTheme(skin)
                                        }
                                        .padding(EmsSpacing.md),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(skinPal.bg)
                                                .border(EmsSize.borderThin, p.border, CircleShape)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(skinPal.accent, skinPal.tone2, skinPal.tone3).forEach { tone ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(tone)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(EmsSpacing.xs))
                                    Text(
                                        text = skin.label,
                                        style = EmsType.Secondary.copy(fontWeight = FontWeight.SemiBold),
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
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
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
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Institute Logo",
                                style = EmsType.CardHeading,
                                color = p.text,
                                textAlign = TextAlign.Start
                            )
                            Text(
                                text = "Shown on hero banner, PDF receipts, and report cards.",
                                style = EmsType.Secondary,
                                color = p.muted,
                                textAlign = TextAlign.Start
                            )
                        }
                        OutlinedButton(
                            onClick = { logoPicker.launch("image/*") },
                            shape = RoundedCornerShape(EmsRadius.sm),
                            border = BorderStroke(EmsSize.borderThin, p.border),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (branding.logoPath.isBlank()) "Upload" else "Change",
                                style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold)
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
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                        Text("Save Profile", style = EmsType.Label.copy(fontWeight = FontWeight.Bold))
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
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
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
                            .clip(RoundedCornerShape(EmsRadius.xs))
                            .clickable(role = Role.Button) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSubjectsManager()
                            }
                            .padding(vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Subjects Manager", style = EmsType.CardHeading, color = p.text)
                            Text("$subjectCount configured subject(s)", style = EmsType.Secondary, color = p.muted)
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

        // Notifications with Water-Drop Squash & Stretch Switches
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Notifications")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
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
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                        .padding(EmsSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(EmsRadius.sm))
                            .clickable(role = Role.Button) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenMasterSheet()
                            }
                            .padding(vertical = EmsSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(EmsSize.avatarSm)
                                .clip(RoundedCornerShape(EmsRadius.sm))
                                .background(p.accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(EmsSize.iconMd)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Master Institute Sheet",
                                style = EmsType.CardHeading,
                                color = p.text
                            )
                            Text(
                                text = "Excel-style grid view · A4 Landscape PDF export",
                                style = EmsType.Secondary,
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

        // Backup & Data with Hold-to-Confirm Protection
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                EmsSectionHeader(title = "Backup & Data")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCreateBackup()
                            },
                            shape = RoundedCornerShape(EmsRadius.md),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
                        ) {
                            Text("Export Backup", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showRestoreConfirm = true },
                            shape = RoundedCornerShape(EmsRadius.md),
                            border = BorderStroke(EmsSize.borderThin, p.border),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
                        ) {
                            Text("Restore Backup", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (demoCount > 0) {
                        OutlinedButton(
                            onClick = onRemoveDemoStudents,
                            shape = RoundedCornerShape(EmsRadius.md),
                            border = BorderStroke(EmsSize.borderThin, p.border),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        ) {
                            Text(
                                text = "Remove Legacy Sample Students ($demoCount)",
                                style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = p.bad,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                            style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                            color = p.bad
                        )
                    }
                }
            }
        }
    }

    if (showRestoreConfirm) {
        EmsConfirmDialog(
            title = "Restore From Backup?",
            message = "Restoring replaces current local students, staff, fees, attendance, and exam data with your backup file. Hold below to choose a backup JSON.",
            confirmLabel = "Select Backup File",
            destructive = false,
            requireHold = true,
            onDismiss = { showRestoreConfirm = false },
            onConfirm = {
                showRestoreConfirm = false
                onRestoreBackup()
            }
        )
    }

    if (showResetConfirm) {
        EmsConfirmDialog(
            title = "Reset All Data?",
            message = "Hold below to permanently erase all students, staff, fees, attendance, and exam records on this device.",
            confirmLabel = "Reset Everything",
            destructive = true,
            requireHold = true,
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
            .defaultMinSize(minHeight = EmsSize.fieldHeight)
            .padding(vertical = EmsSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
    ) {
        Text(
            text = label,
            style = EmsType.Body,
            color = p.text,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
        EmsSquashSwitch(checked = checked, onCheckedChange = onToggle)
    }
}
