package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import coil.compose.AsyncImage
import com.ems.education.model.*
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.toneGradientSurface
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
    onDeleteFee: (String) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current

    var feeMode by remember(initialFeeMode) { mutableStateOf(initialFeeMode) }
    var search by remember { mutableStateOf("") }
    var systemFilter by remember { mutableStateOf("ALL") }

    var showStudentForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var selectedProfile by remember { mutableStateOf<StudentEntity?>(null) }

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
            if (collectForStudent != null) showCollectDialog = true
        }
    }

    val currentMonth = AcademicLevels.currentMonthIso()
    val filtered = students.filter { s ->
        val sysOk = systemFilter == "ALL" || s.system == systemFilter
        val q = search.trim()
        val qOk = q.isEmpty() || s.name.contains(q, true) || s.rollNo.contains(q, true) || s.guardianPhone.contains(q, true)
        sysOk && qOk
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, 20.dp)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegmentedChip("Students", !feeMode, Modifier.weight(1f)) { feeMode = false }
                    SegmentedChip("Fee Ledger", feeMode, Modifier.weight(1f)) { feeMode = true }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, 22.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search name, roll no, or phone...", color = p.muted, fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("ALL" to "All", "PACTA" to "PACTA", "CAMBRIDGE" to "O/A Level").forEach { (code, lbl) ->
                            SegmentedChip(lbl, systemFilter == code, Modifier.weight(1f)) { systemFilter = code }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f).crystalGlass(p, 18.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Expected", fontSize = 11.sp, color = p.muted)
                            Text("Rs $expected", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.text, maxLines = 2)
                        }
                        Column(Modifier.weight(1f).crystalGlass(p, 18.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Collected", fontSize = 11.sp, color = p.muted)
                            Text("Rs $collected", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.good, maxLines = 2)
                        }
                        Column(Modifier.weight(1f).crystalGlass(p, 18.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Defaulters", fontSize = 11.sp, color = p.muted)
                            Text("$defaulters", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.bad, maxLines = 2)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, 22.dp)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (students.isEmpty()) "No students added yet. Tap + to enroll your first student." else "No matching students.",
                            color = p.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { stu ->
                    val monthPayments = fees.filter { it.studentId == stu.id && it.month == currentMonth }
                    val paidThisMonth = monthPayments.sumOf { it.amount }
                    val latestPayment = monthPayments.lastOrNull()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, 22.dp)
                            .clickable { selectedProfile = stu }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (stu.photoPath.isNotBlank() && File(stu.photoPath).exists()) {
                                AsyncImage(
                                    model = File(stu.photoPath),
                                    contentDescription = stu.name,
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(p.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(stu.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = p.accentInk)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stu.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Roll #${stu.rollNo.ifBlank { "N/A" }} · ${stu.system} · ${stu.classLevel} (${stu.groupName})", fontSize = 12.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = if (paidThisMonth > 0 || stu.monthlyFee == 0L) "Paid" else "Due Rs ${stu.monthlyFee}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (paidThisMonth > 0 || stu.monthlyFee == 0L) p.good else p.warn
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            SmallActionBtn("Call", Icons.Default.Call, Modifier.weight(1f)) {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${stu.guardianPhone}"))
                                    context.startActivity(intent)
                                }
                            }
                            SmallActionBtn("WhatsApp", Icons.Default.Share, Modifier.weight(1f)) {
                                runCatching {
                                    val phone = stu.guardianPhone.replace(Regex("[^\\d+]"), "")
                                    val url = "https://wa.me/$phone?text=${Uri.encode("Message from ${branding.name} regarding ${stu.name}.")}"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                            if (feeMode && latestPayment != null) {
                                SmallActionBtn("Receipt", Icons.Default.PictureAsPdf, Modifier.weight(1f)) {
                                    runCatching {
                                        val pdf = EmsPdfGenerator.generateFeeReceipt(context, branding, stu, latestPayment)
                                        EmsPdfGenerator.openPdfPreview(context, pdf)
                                    }
                                }
                            } else if (feeMode) {
                                SmallActionBtn("Collect", Icons.Default.Payment, Modifier.weight(1f)) {
                                    collectForStudent = stu
                                    showCollectDialog = true
                                }
                            } else {
                                SmallActionBtn("Full PDF", Icons.Default.PictureAsPdf, Modifier.weight(1f)) {
                                    runCatching {
                                        val pdf = EmsPdfGenerator.generateStudentFullRecord(context, branding, stu, attendance, fees, reportCards)
                                        EmsPdfGenerator.sharePdf(context, pdf, "${stu.name} Full Record (${branding.name})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!feeMode) {
            FloatingActionButton(
                onClick = { editingStudent = null; showStudentForm = true },
                containerColor = p.accent,
                contentColor = p.accentInk,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 104.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Student")
            }
        }
    }

    if (showStudentForm) {
        StudentFormDialog(
            initial = editingStudent,
            defaultSystem = defaultSystem,
            onDismiss = { showStudentForm = false },
            onSave = { stu ->
                onUpsertStudent(stu)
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
                onDeleteStudent(stu.id)
            },
            onCollectFee = {
                selectedProfile = null
                collectForStudent = stu
                showCollectDialog = true
            }
        )
    }

    if (showCollectDialog && collectForStudent != null) {
        val targetStu = collectForStudent!!
        CollectFeeDialog(
            student = targetStu,
            onDismiss = { showCollectDialog = false },
            onSave = { fee ->
                onAddFee(fee)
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
private fun SegmentedChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalGlassPalette.current
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .then(
                if (selected) Modifier.toneGradientSurface(p, 14.dp)
                else Modifier.crystalGlass(p, 14.dp, strong = true)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) p.accentInk else p.text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmallActionBtn(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalGlassPalette.current
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .crystalGlass(p, 12.dp, strong = true)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = p.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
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
            if (initial?.system == EducationSystem.CAMBRIDGE.name) EducationSystem.CAMBRIDGE
            else if (initial != null) EducationSystem.PACTA
            else defaultSystem
        )
    }
    var classLevel by remember { mutableStateOf(initial?.classLevel ?: AcademicLevels.classesFor(system).first()) }
    var groupName by remember { mutableStateOf(initial?.groupName ?: AcademicLevels.groupsFor(system, classLevel).first()) }
    var monthlyFee by remember { mutableStateOf(initial?.monthlyFee?.toString() ?: "") }
    var guardianName by remember { mutableStateOf(initial?.guardianName ?: "") }
    var guardianPhone by remember { mutableStateOf(initial?.guardianPhone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var photoPath by remember { mutableStateOf(initial?.photoPath ?: "") }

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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Enroll Student" else "Edit Student", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (photoPath.isBlank()) "Pick Student Photo" else "Change Photo")
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll Number") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    EducationSystem.entries.forEach { sys ->
                        SegmentedChip(
                            label = if (sys == EducationSystem.PACTA) "PACTA" else "Cambridge",
                            selected = system == sys,
                            modifier = Modifier.weight(1f)
                        ) {
                            system = sys
                            classLevel = AcademicLevels.classesFor(sys).first()
                            groupName = AcademicLevels.groupsFor(sys, classLevel).first()
                        }
                    }
                }
                OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class / Level") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("Group / Stream") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = monthlyFee, onValueChange = { monthlyFee = it }, label = { Text("Monthly Fee (Rs)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = guardianPhone, onValueChange = { guardianPhone = it }, label = { Text("Guardian Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || guardianPhone.isBlank()) return@Button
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
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
        }
    )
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
    onCollectFee: () -> Unit
) {
    val context = LocalContext.current
    val pCount = attendance.count { it.status == "P" }
    val aCount = attendance.count { it.status == "A" }
    val lCount = attendance.count { it.status == "L" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(student.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Roll #${student.rollNo} · ${student.system} · ${student.classLevel} (${student.groupName})")
                Text("Guardian: ${student.guardianName} · ${student.guardianPhone}")
                Text("Attendance: ${pCount}P / ${aCount}A / ${lCount}L")
                Text("Fees Paid: Rs ${fees.sumOf { it.amount }} (${fees.size} receipts)")
                Text("Report Cards: ${reportCards.size}")
                Button(
                    onClick = {
                        runCatching {
                            val pdf = EmsPdfGenerator.generateStudentFullRecord(context, branding, student, attendance, fees, reportCards)
                            EmsPdfGenerator.sharePdf(context, pdf, "${student.name} Full Record")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Export Full Record (PDF) & Share")
                }
                OutlinedButton(
                    onClick = onCollectFee,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Collect Fee")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEdit, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Edit") }
        },
        dismissButton = {
            TextButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Delete") }
        }
    )
}

@Composable
private fun CollectFeeDialog(
    student: StudentEntity,
    onDismiss: () -> Unit,
    onSave: (FeePaymentEntity) -> Unit
) {
    var amount by remember { mutableStateOf(student.monthlyFee.toString()) }
    var month by remember { mutableStateOf(AcademicLevels.currentMonthIso()) }
    var method by remember { mutableStateOf("Cash") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collect Fee — ${student.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = month, onValueChange = { month = it }, label = { Text("Month (YYYY-MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (Rs)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                listOf("Cash", "Easypaisa", "JazzCash", "Bank").chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { m ->
                            SegmentedChip(
                                label = m,
                                selected = method == m,
                                modifier = Modifier.weight(1f)
                            ) { method = m }
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt <= 0L) return@Button
                    onSave(
                        FeePaymentEntity(
                            id = AcademicLevels.newId("fee"),
                            receiptNo = "RCP-${System.currentTimeMillis().toString().takeLast(6)}",
                            studentId = student.id,
                            month = month.trim(),
                            amount = amt,
                            method = method,
                            paidDate = AcademicLevels.todayIso(),
                            notes = notes.trim(),
                            createdAt = System.currentTimeMillis()
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
            ) { Text("Save & Receipt PDF") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
        }
    )
}
