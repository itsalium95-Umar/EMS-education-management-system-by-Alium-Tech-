package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ems.education.data.DemoDataSeeder
import com.ems.education.model.*
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.components.*
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.EmsType
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.LocalSpecularPhase
import com.ems.education.ui.theme.crystalGlass
import java.io.File
import java.io.FileOutputStream

@Composable
fun StudentsScreen(
    students: List<StudentEntity>,
    fees: List<FeePaymentEntity>,
    attendance: List<AttendanceEntity>,
    reportCards: List<ReportCardEntity>,
    branding: InstituteBranding,
    defaultSystem: EducationSystem,
    initialFeeMode: Boolean,
    openAddTrigger: Int,
    openCollectTrigger: Int,
    onUpsertStudent: (StudentEntity) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onAddFee: (FeePaymentEntity) -> Unit,
    onDeleteFee: (String) -> Unit,
    onRemoveDemoStudents: () -> Unit,
    onShowMessage: (String) -> Unit,
    onNotifyIsland: (String?, String?) -> Unit = { _, _ -> }
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var feeMode by remember(initialFeeMode) { mutableStateOf(initialFeeMode) }
    var search by remember { mutableStateOf("") }
    var systemFilter by remember { mutableStateOf("ALL") }

    var showStudentForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var selectedProfile by remember { mutableStateOf<StudentEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<StudentEntity?>(null) }
    var voidFeeCandidate by remember { mutableStateOf<Pair<StudentEntity, FeePaymentEntity>?>(null) }

    var showCollectDialog by remember { mutableStateOf(false) }
    var collectForStudent by remember { mutableStateOf<StudentEntity?>(null) }

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            editingStudent = null
            showStudentForm = true
        }
    }

    LaunchedEffect(openCollectTrigger) {
        if (openCollectTrigger > 0) {
            feeMode = true
            collectForStudent = students.firstOrNull()
            if (collectForStudent != null) {
                showCollectDialog = true
            } else {
                onShowMessage("Enroll a student first to collect fees.")
            }
        }
    }

    val currentMonth = remember { AcademicLevels.currentMonthIso() }
    val filtered = remember(students, systemFilter, search) {
        val q = search.trim()
        students.filter { s ->
            val stuSys = EducationSystem.fromString(s.system)
            val sysOk = systemFilter == "ALL" || stuSys.name == systemFilter
            val qOk = q.isEmpty() || s.name.contains(q, true) || s.rollNo.contains(q, true) || s.guardianPhone.contains(q, true)
            sysOk && qOk
        }
    }

    val demoCount = remember(students) { students.count { DemoDataSeeder.isDemoStudentId(it.id) } }
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .emsProgressiveFadeEdges(edgeColor = p.bg, topFade = 12.dp, bottomFade = 36.dp)
                .emsRubberBandOverscroll(),
            contentPadding = PaddingValues(
                start = EmsSpacing.screen,
                end = EmsSpacing.screen,
                top = EmsSpacing.xs,
                bottom = if (feeMode) EmsSize.bottomDockClearance + navBottomPad
                else EmsSize.fabListBottomClearance + navBottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
        ) {
            item {
                EmsSegmentedControl(
                    options = listOf("Directory", "Fee Ledger"),
                    selectedIndex = if (feeMode) 1 else 0,
                    onSelect = { feeMode = (it == 1) }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)) {
                    EmsExpandingSearchHeader(
                        title = if (feeMode) "Fee Ledger" else "Students",
                        subtitle = "${filtered.size} student(s)",
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = "Search name, roll no, or phone",
                        isPageTitle = true
                    )
                    val filterOptions = listOf("ALL" to "All") + EducationSystem.entries.map { it.name to it.shortLabel }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filterOptions) { (code, lbl) ->
                            val selected = systemFilter == code
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    systemFilter = code
                                },
                                shape = RoundedCornerShape(EmsRadius.sm),
                                color = if (selected) p.accentContainer else p.surfaceSubtle,
                                border = androidx.compose.foundation.BorderStroke(
                                    EmsSize.borderThin,
                                    if (selected) p.accent else p.borderSubtle
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.chipHeight)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = EmsType.Label.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) p.accent else p.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (feeMode) {
                val expected = students.sumOf { it.monthlyFee }
                val collected = fees.filter { it.month == currentMonth }.sumOf { it.amount }
                val paidIds = fees.filter { it.month == currentMonth }.map { it.studentId }.toSet()
                val defaulters = students.count { it.monthlyFee > 0 && it.id !in paidIds }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .crystalGlass(p, EmsRadius.md, specularPhase = specularPhase)
                            .padding(vertical = EmsSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeeStatColumn("Expected", "Rs $expected", p.text, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        FeeStatColumn("Collected", "Rs $collected", p.good, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        FeeStatColumn("Pending", "$defaulters", p.bad, Modifier.weight(1f))
                    }
                }
            }

            if (!feeMode && demoCount > 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, EmsRadius.md, specularPhase = specularPhase)
                            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                    ) {
                        Text(
                            text = "$demoCount sample students present",
                            style = EmsType.Label,
                            color = p.muted,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onRemoveDemoStudents,
                            contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                            modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        ) {
                            Text("Remove Sample", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), color = p.bad)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmsEmptyState(
                        icon = Icons.Rounded.School,
                        title = if (students.isEmpty()) "No students enrolled" else "No matching students",
                        subtitle = if (students.isEmpty()) "Enroll your first student to manage classes, fee receipts, and report cards." else "Adjust your search or system filter.",
                        actionLabel = if (students.isEmpty() && !feeMode) "Enroll Student" else null,
                        onAction = if (students.isEmpty() && !feeMode) {
                            { editingStudent = null; showStudentForm = true }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { stu ->
                    val monthPayments = fees.filter { it.studentId == stu.id && it.month == currentMonth }
                    val paidThisMonth = monthPayments.sumOf { it.amount }
                    val latestPayment = monthPayments.lastOrNull()
                    val isPaid = paidThisMonth > 0 || stu.monthlyFee == 0L

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedProfile = stu
                            }
                            .padding(EmsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsAvatar(
                                name = stu.name,
                                imagePath = stu.photoPath,
                                size = EmsSize.avatarMd,
                                isLogo = false
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stu.name,
                                    style = EmsType.CardHeading,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Roll #${stu.rollNo.ifBlank { "—" }} · ${stu.classLevel} (${stu.groupName})",
                                    style = EmsType.Secondary,
                                    color = p.muted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            EmsStatusLabel(
                                text = if (isPaid) "Paid" else "Due Rs ${stu.monthlyFee}",
                                color = if (isPaid) p.good else p.warn
                            )
                        }

                        EmsDivider()

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${stu.guardianPhone}")))
                                    }.onFailure {
                                        onShowMessage("Could not open dialer.")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(4.dp))
                                Text("Call", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                            }
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val phone = stu.guardianPhone.replace(Regex("[^\\d+]"), "")
                                        val url = "https://wa.me/$phone?text=${Uri.encode("Message from ${branding.name} regarding ${stu.name}.")}"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }.onFailure {
                                        onShowMessage("Could not open WhatsApp.")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                            }
                            Spacer(Modifier.weight(1f))
                            if (feeMode && latestPayment != null) {
                                TextButton(
                                    onClick = { voidFeeCandidate = stu to latestPayment },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Void", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.bad)
                                }
                                TextButton(
                                    onClick = {
                                        onNotifyIsland("Preparing Receipt...", "Receipt PDF Ready")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateFeeReceipt(context, branding, stu, latestPayment)
                                            EmsPdfGenerator.openPdfPreview(context, pdf)
                                        }.onFailure {
                                            onShowMessage("Could not generate receipt PDF.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Receipt", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                                }
                            } else if (feeMode) {
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        collectForStudent = stu
                                        showCollectDialog = true
                                    },
                                    shape = RoundedCornerShape(EmsRadius.xs),
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Collect", style = EmsType.Label.copy(fontWeight = FontWeight.Bold))
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        onNotifyIsland("Building Record PDF...", "Student PDF Ready")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateStudentFullRecord(context, branding, stu, attendance, fees, reportCards)
                                            EmsPdfGenerator.sharePdf(context, pdf, "${stu.name} Full Record (${branding.name})")
                                        }.onFailure {
                                            onShowMessage("Could not export student PDF.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Record PDF", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!feeMode) {
            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    editingStudent = null
                    showStudentForm = true
                },
                containerColor = p.accent,
                contentColor = p.accentInk,
                shape = RoundedCornerShape(EmsRadius.md),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = EmsSpacing.screen, bottom = EmsSize.fabBottomOffset)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Enroll Student")
            }
        }
    }

    if (showStudentForm) {
        StudentFormDialog(
            initial = editingStudent,
            defaultSystem = defaultSystem,
            onDismiss = { showStudentForm = false },
            onSave = { stu ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onUpsertStudent(stu)
                onShowMessage(if (editingStudent == null) "${stu.name} enrolled." else "${stu.name} updated.")
                showStudentForm = false
            }
        )
    }

    selectedProfile?.let { stu ->
        StudentProfileDialog(
            student = stu,
            fees = fees.filter { it.studentId == stu.id },
            attendance = attendance.filter { it.studentId == stu.id },
            reportCards = reportCards.filter { it.studentId == stu.id },
            branding = branding,
            onDismiss = { selectedProfile = null },
            onEdit = {
                selectedProfile = null
                editingStudent = stu
                showStudentForm = true
            },
            onDelete = {
                selectedProfile = null
                deleteCandidate = stu
            },
            onCollectFee = {
                selectedProfile = null
                collectForStudent = stu
                showCollectDialog = true
            },
            onNotifyIsland = onNotifyIsland
        )
    }

    deleteCandidate?.let { stu ->
        EmsConfirmDialog(
            title = "Delete Student?",
            message = "Hold below to permanently remove ${stu.name} along with their fee receipts, attendance, and report cards.",
            confirmLabel = "Delete Student",
            destructive = true,
            requireHold = true,
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                onDeleteStudent(stu.id)
                onShowMessage("${stu.name} removed.")
                deleteCandidate = null
            }
        )
    }

    voidFeeCandidate?.let { (stu, payment) ->
        EmsConfirmDialog(
            title = "Void Fee Receipt?",
            message = "Hold below to void receipt #${payment.receiptNo} (Rs ${payment.amount}) for ${stu.name}.",
            confirmLabel = "Void Receipt",
            destructive = true,
            requireHold = true,
            onDismiss = { voidFeeCandidate = null },
            onConfirm = {
                onDeleteFee(payment.id)
                onShowMessage("Fee receipt #${payment.receiptNo} voided.")
                voidFeeCandidate = null
            }
        )
    }

    if (showCollectDialog && collectForStudent != null) {
        val targetStu = collectForStudent!!
        CollectFeeDialog(
            student = targetStu,
            onDismiss = { showCollectDialog = false },
            onSave = { fee ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onAddFee(fee)
                onShowMessage("Fee recorded: Rs ${fee.amount}")
                onNotifyIsland("Generating Receipt...", "Fee Receipt #${fee.receiptNo}")
                showCollectDialog = false
                runCatching {
                    val pdf = EmsPdfGenerator.generateFeeReceipt(context, branding, targetStu, fee)
                    EmsPdfGenerator.sharePdf(context, pdf, "Fee Receipt #${fee.receiptNo} for ${targetStu.name}")
                }
            }
        )
    }
}

@Composable
private fun FeeStatColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = EmsSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(label, style = EmsType.Label, color = p.muted, maxLines = 1)
        Text(value, style = EmsType.Title, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StudentFormDialog(
    initial: StudentEntity?,
    defaultSystem: EducationSystem,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var rollNo by remember { mutableStateOf(initial?.rollNo ?: "") }
    var system by remember {
        mutableStateOf(
            if (initial != null) EducationSystem.fromString(initial.system) else defaultSystem
        )
    }
    var classLevel by remember {
        mutableStateOf(
            initial?.classLevel?.takeIf { it in AcademicLevels.classesFor(system) }
                ?: AcademicLevels.classesFor(system).first()
        )
    }
    var groupName by remember {
        mutableStateOf(
            if (initial != null) AcademicLevels.normalizeGroup(system, classLevel, initial.groupName)
            else AcademicLevels.groupsFor(system, classLevel).first()
        )
    }
    var monthlyFee by remember { mutableStateOf(initial?.monthlyFee?.takeIf { it > 0 }?.toString() ?: "") }
    var guardianName by remember { mutableStateOf(initial?.guardianName ?: "") }
    var guardianPhone by remember { mutableStateOf(initial?.guardianPhone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var photoPath by remember { mutableStateOf(initial?.photoPath ?: "") }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val classOptions = remember(system) { AcademicLevels.classesFor(system) }
    val groupOptions = remember(system, classLevel) { AcademicLevels.groupsFor(system, classLevel) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "images").apply { mkdirs() }
                val dest = File(dir, "stu_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                photoPath = dest.absolutePath
            }
        }
    }

    EmsFormDialog(
        title = if (initial == null) "Enroll Student" else "Edit Student",
        confirmLabel = if (initial == null) "Enroll" else "Save Changes",
        onDismiss = onDismiss,
        onConfirm = {
            attemptedSubmit = true
            if (name.isBlank() || guardianPhone.isBlank()) return@EmsFormDialog
            onSave(
                StudentEntity(
                    id = initial?.id ?: AcademicLevels.newId("stu"),
                    name = name.trim(),
                    rollNo = rollNo.trim(),
                    system = system.name,
                    classLevel = classLevel.trim(),
                    groupName = groupName.trim(),
                    monthlyFee = monthlyFee.toLongOrNull() ?: 0L,
                    address = address.trim(),
                    guardianName = guardianName.trim(),
                    guardianPhone = guardianPhone.trim(),
                    photoPath = photoPath,
                    admissionDate = initial?.admissionDate ?: AcademicLevels.todayIso(),
                    createdAt = initial?.createdAt ?: System.currentTimeMillis()
                )
            )
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
        ) {
            EmsAvatar(
                name = name.ifBlank { "S" },
                imagePath = photoPath,
                size = EmsSize.avatarMd,
                isLogo = false
            )
            OutlinedButton(
                onClick = { picker.launch("image/*") },
                shape = RoundedCornerShape(EmsRadius.sm),
                border = BorderStroke(EmsSize.borderThin, LocalGlassPalette.current.border),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                Spacer(Modifier.width(EmsSpacing.xs))
                Text(if (photoPath.isBlank()) "Add Student Photo" else "Change Photo", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
            }
        }

        EmsTextField(
            value = name,
            onValueChange = { name = it },
            label = "Student Name *",
            isError = attemptedSubmit && name.isBlank(),
            errorMessage = "Enter student's full name",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            EmsTextField(
                value = rollNo,
                onValueChange = { rollNo = it },
                label = "Roll No",
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            EmsTextField(
                value = monthlyFee,
                onValueChange = { monthlyFee = it.filter { ch -> ch.isDigit() } },
                label = "Monthly Fee (Rs)",
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                )
            )
        }

        val boards = EducationSystem.entries
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Education Board", style = EmsType.Label, color = LocalGlassPalette.current.muted)
                Text(system.label, style = EmsType.Label, color = LocalGlassPalette.current.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            EmsSegmentedControl(
                options = listOf("Punjab", "Federal", "Cambridge"),
                selectedIndex = boards.indexOf(system).coerceAtLeast(0),
                onSelect = { idx ->
                    val nextSys = boards[idx]
                    system = nextSys
                    val validClasses = AcademicLevels.classesFor(nextSys)
                    if (classLevel !in validClasses) classLevel = validClasses.first()
                    val validGroups = AcademicLevels.groupsFor(nextSys, classLevel)
                    if (groupName !in validGroups) groupName = validGroups.first()
                }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            EmsDropdownField(
                label = "Class / Level",
                selectedValue = classLevel,
                options = classOptions,
                onSelect = { cls ->
                    classLevel = cls
                    val validGroups = AcademicLevels.groupsFor(system, cls)
                    if (groupName !in validGroups) groupName = validGroups.first()
                },
                modifier = Modifier.weight(1f)
            )
            EmsDropdownField(
                label = "Group / Stream",
                selectedValue = groupName,
                options = groupOptions,
                onSelect = { groupName = it },
                modifier = Modifier.weight(1f)
            )
        }

        EmsTextField(
            value = guardianName,
            onValueChange = { guardianName = it },
            label = "Guardian Name",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )
        EmsTextField(
            value = guardianPhone,
            onValueChange = { guardianPhone = it },
            label = "Guardian Phone *",
            isError = attemptedSubmit && guardianPhone.isBlank(),
            errorMessage = "Enter guardian contact number",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
        )
        EmsTextField(
            value = address,
            onValueChange = { address = it },
            label = "Address",
            singleLine = false,
            minLines = 3,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            )
        )
    }
}

@Composable
private fun StudentProfileDialog(
    student: StudentEntity,
    fees: List<FeePaymentEntity>,
    attendance: List<AttendanceEntity>,
    reportCards: List<ReportCardEntity>,
    branding: InstituteBranding,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCollectFee: () -> Unit,
    onNotifyIsland: (String?, String?) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current
    val pCount = attendance.count { it.status == "P" }
    val aCount = attendance.count { it.status == "A" }
    val lCount = attendance.count { it.status == "L" }

    EmsFormDialog(
        title = student.name,
        subtitle = "Roll #${student.rollNo.ifBlank { "—" }} · ${student.classLevel} (${student.groupName})",
        confirmLabel = "Edit",
        dismissLabel = "Close",
        onDismiss = onDismiss,
        onConfirm = onEdit
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.md)
        ) {
            EmsAvatar(
                name = student.name,
                imagePath = student.photoPath,
                size = EmsSize.avatarLg,
                isLogo = false
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = student.guardianName.ifBlank { "Guardian Not Set" },
                    style = EmsType.Title,
                    color = p.text
                )
                Text(
                    text = student.guardianPhone,
                    style = EmsType.Body,
                    color = p.muted
                )
                if (student.address.isNotBlank()) {
                    Text(
                        text = student.address,
                        style = EmsType.Label,
                        color = p.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        EmsDivider()

        ProfileStatRow("Attendance", "${pCount} Present · ${aCount} Absent · ${lCount} Leave")
        ProfileStatRow("Fees Paid", "Rs ${fees.sumOf { it.amount }} (${fees.size} receipt(s))")
        ProfileStatRow("Report Cards", "${reportCards.size} saved")

        EmsDivider()

        Button(
            onClick = {
                onNotifyIsland("Building Record PDF...", "Student PDF Ready")
                runCatching {
                    val pdf = EmsPdfGenerator.generateStudentFullRecord(context, branding, student, attendance, fees, reportCards)
                    EmsPdfGenerator.sharePdf(context, pdf, "${student.name} Full Record")
                }
            },
            shape = RoundedCornerShape(EmsRadius.md),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.buttonHeight)
        ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
            Spacer(Modifier.width(EmsSpacing.xs))
            Text("Export Full Record (PDF)", style = EmsType.Label.copy(fontWeight = FontWeight.Bold))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCollectFee,
                shape = RoundedCornerShape(EmsRadius.md),
                border = BorderStroke(EmsSize.borderThin, p.border),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight)
            ) {
                Text("Collect Fee", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
            }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minHeight = EmsSize.buttonHeight)
            ) {
                Text("Delete", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.bad)
            }
        }
    }
}

@Composable
private fun ProfileStatRow(label: String, value: String) {
    val p = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = EmsType.Body, color = p.muted)
        Text(
            text = value,
            style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
            color = p.text,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CollectFeeDialog(
    student: StudentEntity,
    onDismiss: () -> Unit,
    onSave: (FeePaymentEntity) -> Unit
) {
    var amount by remember { mutableStateOf(student.monthlyFee.takeIf { it > 0 }?.toString() ?: "") }
    var month by remember { mutableStateOf(AcademicLevels.currentMonthIso()) }
    var method by remember { mutableStateOf("Cash") }
    var notes by remember { mutableStateOf("") }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val methods = listOf("Cash", "Easypaisa", "JazzCash", "Bank")

    EmsFormDialog(
        title = "Collect Fee",
        subtitle = "${student.name} · ${student.classLevel}",
        confirmLabel = "Save & Receipt PDF",
        onDismiss = onDismiss,
        onConfirm = {
            attemptedSubmit = true
            val amt = amount.toLongOrNull() ?: 0L
            if (amt <= 0L) return@EmsFormDialog
            onSave(
                FeePaymentEntity(
                    id = AcademicLevels.newId("fee"),
                    receiptNo = "RCP-${System.currentTimeMillis().toString().takeLast(6)}",
                    studentId = student.id,
                    month = month.trim().ifBlank { AcademicLevels.currentMonthIso() },
                    amount = amt,
                    method = method,
                    paidDate = AcademicLevels.todayIso(),
                    notes = notes.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    ) {
        EmsTextField(
            value = month,
            onValueChange = { month = it },
            label = "Month (YYYY-MM)",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        EmsTextField(
            value = amount,
            onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
            label = "Amount (Rs) *",
            isError = attemptedSubmit && (amount.toLongOrNull() ?: 0L) <= 0L,
            errorMessage = "Enter an amount greater than 0",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            )
        )
        EmsSegmentedControl(
            options = methods,
            selectedIndex = methods.indexOf(method).coerceAtLeast(0),
            onSelect = { method = methods[it] }
        )
        EmsTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notes (Optional)",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            )
        )
    }
}
