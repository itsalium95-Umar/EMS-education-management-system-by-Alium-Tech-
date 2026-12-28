package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.toneGradientSurface
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth

private val EXAM_TYPES = listOf("Weekly Test", "Monthly Test", "Mid-Term", "Final Term", "Pre-Board")
private val PAPER_STATUSES = listOf("Scheduled", "Completed", "Postponed")

@Composable
fun AcademicsScreen(
    students: List<StudentEntity>,
    subjects: List<SubjectEntity>,
    schedule: List<ExamScheduleEntity>,
    attendance: List<AttendanceEntity>,
    reportCards: List<ReportCardEntity>,
    branding: InstituteBranding,
    defaultSystem: EducationSystem,
    subTab: Int,
    onChangeSubTab: (Int) -> Unit,
    onUpsertSubject: (SubjectEntity) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onUpsertSchedule: (ExamScheduleEntity) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSetAttendance: (AttendanceEntity) -> Unit,
    onSaveReportCard: (ReportCardEntity) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current
    val today = remember { AcademicLevels.todayIso() }

    var system by remember { mutableStateOf(defaultSystem) }
    var classLevel by remember { mutableStateOf(AcademicLevels.classesFor(defaultSystem).first()) }
    var groupName by remember { mutableStateOf(AcademicLevels.groupsFor(defaultSystem, classLevel).first()) }

    val matchingSubjects = subjects.filter {
        it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
    }
    val matchingStudents = students.filter {
        it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
    }

    // Paper & Test Center state
    var paperAllClasses by remember { mutableStateOf(false) }
    var paperSearch by remember { mutableStateOf("") }
    var paperStatusFilter by remember { mutableStateOf("ALL") }
    var showPaperForm by remember { mutableStateOf(false) }
    var editingPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var marksEntryPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }

    // Subjects modal
    var showAddSubj by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }

    // Attendance calendar
    var attDate by remember { mutableStateOf(today) }
    val currentYm = remember { YearMonth.now() }

    val visibleSchedule = remember(schedule, paperAllClasses, system, classLevel, groupName, paperSearch, paperStatusFilter) {
        val q = paperSearch.trim()
        schedule.filter { item ->
            val scopeOk = paperAllClasses || (
                item.system == system.name &&
                    item.classLevel == classLevel &&
                    item.groupName == groupName
                )
            val statusOk = paperStatusFilter == "ALL" || item.status == paperStatusFilter
            val searchOk = q.isEmpty() ||
                item.subjectName.contains(q, true) ||
                item.title.contains(q, true) ||
                item.examType.contains(q, true) ||
                item.classLevel.contains(q, true) ||
                item.syllabus.contains(q, true)
            scopeOk && statusOk && searchOk
        }.sortedWith(compareBy<ExamScheduleEntity> { it.date }.thenBy { it.time })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-Tab Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Paper / Test", "Attendance", "Report Card", "Subjects").forEachIndexed { idx, label ->
                    val sel = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .then(
                                if (sel) Modifier.toneGradientSurface(p, 15.dp)
                                else Modifier.crystalGlass(p, 15.dp, strong = true)
                            )
                            .clickable { onChangeSubTab(idx) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.5.sp,
                            letterSpacing = (-0.2).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) p.accentInk else p.text,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // System / Class / Group Filter Header (for Paper/Test, Attendance, Subjects)
        if (subTab != 2) {
            item {
                var classMenuOpen by remember { mutableStateOf(false) }
                var groupMenuOpen by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EducationSystem.entries.forEach { sys ->
                            val sel = system == sys
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 42.dp)
                                    .then(
                                        if (sel) Modifier.toneGradientSurface(p, 14.dp)
                                        else Modifier.crystalGlass(p, 14.dp, strong = true)
                                    )
                                    .clickable {
                                        system = sys
                                        classLevel = AcademicLevels.classesFor(sys).first()
                                        groupName = AcademicLevels.groupsFor(sys, classLevel).first()
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (sys == EducationSystem.PACTA) "PACTA (KG-12)" else "Cambridge O/A",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) p.accentInk else p.text,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { classMenuOpen = true },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text(classLevel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = classMenuOpen, onDismissRequest = { classMenuOpen = false }) {
                                AcademicLevels.classesFor(system).forEach { cls ->
                                    DropdownMenuItem(
                                        text = { Text(cls) },
                                        onClick = {
                                            classLevel = cls
                                            val groups = AcademicLevels.groupsFor(system, cls)
                                            if (groupName !in groups) groupName = groups.first()
                                            classMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { groupMenuOpen = true },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text(groupName, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                                AcademicLevels.groupsFor(system, classLevel).forEach { grp ->
                                    DropdownMenuItem(
                                        text = { Text(grp) },
                                        onClick = {
                                            groupName = grp
                                            groupMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (subTab) {
            // 0: COMPLETE PAPER & TEST MANAGEMENT SYSTEM
            0 -> {
                item {
                    val scopedList = if (paperAllClasses) {
                        schedule
                    } else {
                        schedule.filter {
                            it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
                        }
                    }
                    val totalPapers = scopedList.size
                    val scheduledCount = scopedList.count { it.status == "Scheduled" }
                    val completedCount = scopedList.count { it.status == "Completed" }

                    Column(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Summary Strip
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f).crystalGlass(p, 14.dp, strong = true).padding(10.dp)) {
                                Text("Total Papers", fontSize = 11.sp, color = p.muted, maxLines = 1)
                                Text("$totalPapers", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                            }
                            Column(Modifier.weight(1f).crystalGlass(p, 14.dp, strong = true).padding(10.dp)) {
                                Text("Scheduled", fontSize = 11.sp, color = p.muted, maxLines = 1)
                                Text("$scheduledCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.accent)
                            }
                            Column(Modifier.weight(1f).crystalGlass(p, 14.dp, strong = true).padding(10.dp)) {
                                Text("Completed", fontSize = 11.sp, color = p.muted, maxLines = 1)
                                Text("$completedCount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.good)
                            }
                        }

                        // Scope Switch
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(false to "This Class ($classLevel)", true to "All Classes (${schedule.size})").forEach { (isAll, lbl) ->
                                val sel = paperAllClasses == isAll
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp)
                                        .then(
                                            if (sel) Modifier.toneGradientSurface(p, 14.dp)
                                            else Modifier.crystalGlass(p, 14.dp, strong = true)
                                        )
                                        .clickable { paperAllClasses = isAll }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) p.accentInk else p.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Search Bar
                        OutlinedTextField(
                            value = paperSearch,
                            onValueChange = { paperSearch = it },
                            placeholder = { Text("Search subject, test title, or syllabus...", color = p.muted, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Status Filter Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ALL") + PAPER_STATUSES) { st ->
                                FilterChip(
                                    selected = paperStatusFilter == st,
                                    onClick = { paperStatusFilter = st },
                                    label = { Text(if (st == "ALL") "All Status" else st, fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }

                        // Actions Row
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingPaper = null; showPaperForm = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("Add Paper / Test", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (visibleSchedule.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val lbl = if (paperAllClasses) "All Classes" else "$classLevel ($groupName)"
                                            val pdf = EmsPdfGenerator.generateDateSheet(context, branding, visibleSchedule, lbl)
                                            EmsPdfGenerator.openPdfPreview(context, pdf)
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text("Date Sheet", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val lines = visibleSchedule.joinToString("\n") {
                                                "• ${it.date} (${it.time}) - ${it.subjectName} [${it.classLevel}] | ${it.examType} (${it.totalMarks}M)"
                                            }
                                            val msg = "${branding.name.ifBlank { "EMS" }} Date Sheet:\n$lines"
                                            val url = "https://wa.me/?text=${Uri.encode(msg)}"
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text("Share", fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (visibleSchedule.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No Papers Scheduled", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                            Text(
                                "Tap 'Add Paper / Test' above to schedule exams with marks, duration, syllabus, and direct marks entry.",
                                fontSize = 12.sp,
                                color = p.muted
                            )
                        }
                    }
                } else {
                    items(visibleSchedule, key = { it.id }) { item ->
                        val isToday = item.date == today
                        val statusColor = when (item.status) {
                            "Completed" -> p.good
                            "Postponed" -> p.warn
                            else -> p.accent
                        }
                        val classStudents = students.filter {
                            it.system == item.system && it.classLevel == item.classLevel && it.groupName == item.groupName
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isToday && item.status == "Scheduled") "TODAY" else item.status.uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        maxLines = 1
                                    )
                                    Text("·", fontSize = 11.sp, color = p.muted)
                                    Text(item.examType, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = "${item.classLevel} (${item.groupName})",
                                    fontSize = 11.sp,
                                    color = p.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.subjectName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.title} · ${item.date} at ${item.time} (${item.duration})",
                                    fontSize = 12.sp,
                                    color = p.accent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = "Marks: ${item.totalMarks} (Pass ${item.passingMarks})" +
                                    (if (item.room.isNotBlank()) " · Room: ${item.room}" else "") +
                                    (if (item.syllabus.isNotBlank()) "\nSyllabus: ${item.syllabus}" else ""),
                                fontSize = 12.sp,
                                color = p.muted
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { marksEntryPaper = item },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text("Marks (${classStudents.size})", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextStatus = if (item.status == "Completed") "Scheduled" else "Completed"
                                        onUpsertSchedule(item.copy(status = nextStatus))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(if (item.status == "Completed") "Reopen" else "Done", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { editingPaper = item; showPaperForm = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text("Edit", fontSize = 12.sp, maxLines = 1)
                                }
                                TextButton(
                                    onClick = { onDeleteSchedule(item.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text("Delete", fontSize = 12.sp, color = p.bad, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // 1: Daily & Monthly 7-Column Calendar Attendance
            1 -> {
                item {
                    Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Attendance Date: $attDate", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.text)
                        val daysInMonth = currentYm.lengthOfMonth()
                        val rows = (1..daysInMonth).chunked(7)
                        rows.forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    val iso = currentYm.atDay(day).toString()
                                    val sel = iso == attDate
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) p.accent else p.glassStrong)
                                            .clickable { attDate = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("$day", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accentInk else p.text)
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                if (matchingStudents.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No students in $classLevel ($groupName).", fontSize = 13.sp, color = p.muted)
                        }
                    }
                } else {
                    items(matchingStudents, key = { it.id }) { stu ->
                        val status = attendance.firstOrNull { it.date == attDate && it.studentId == stu.id }?.status
                        Row(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stu.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Roll #${stu.rollNo.ifBlank { "-" }}",
                                    fontSize = 11.5.sp,
                                    color = p.muted,
                                    maxLines = 1
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("P", "A", "L").forEach { code ->
                                    val selected = status == code
                                    val activeColor = when (code) {
                                        "P" -> p.good
                                        "A" -> p.bad
                                        else -> p.warn
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .then(
                                                if (selected) Modifier.clip(RoundedCornerShape(12.dp)).background(activeColor)
                                                else Modifier.crystalGlass(p, 12.dp, strong = true)
                                            )
                                            .clickable { onSetAttendance(AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, code)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = code,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) p.accentInk else p.text
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2: Report Card PDF
            2 -> {
                item {
                    var selectedStu by remember { mutableStateOf(students.firstOrNull()) }
                    var examTitle by remember { mutableStateOf("Final Term Examination") }
                    val stuSubjects = selectedStu?.let { st ->
                        subjects.filter { it.system == st.system && it.classLevel == st.classLevel && it.groupName == st.groupName }
                    }.orEmpty()
                    val marksMap = remember(selectedStu?.id, stuSubjects.size) {
                        mutableStateMapOf<String, Int>().apply {
                            stuSubjects.forEach { put(it.id, 0) }
                        }
                    }

                    Column(Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Report Card Builder", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text)
                        if (students.isEmpty()) {
                            Text("Enroll students first.", color = p.muted, fontSize = 13.sp)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(
                                        selected = selectedStu?.id == s.id,
                                        onClick = { selectedStu = s },
                                        label = { Text(s.name, fontSize = 12.sp, maxLines = 1) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = examTitle,
                                onValueChange = { examTitle = it },
                                label = { Text("Exam Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            if (stuSubjects.isEmpty()) {
                                Text("Add subjects for this student's class in the Subjects tab first.", fontSize = 12.sp, color = p.muted)
                            } else {
                                stuSubjects.forEach { sub ->
                                    val cur = marksMap[sub.id] ?: 0
                                    OutlinedTextField(
                                        value = cur.toString(),
                                        onValueChange = { marksMap[sub.id] = (it.toIntOrNull() ?: 0).coerceIn(0, sub.maxMarks) },
                                        label = { Text("${sub.name} (Max ${sub.maxMarks})") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        val st = selectedStu ?: return@Button
                                        val totalMax = stuSubjects.sumOf { it.maxMarks }.coerceAtLeast(1)
                                        val totalObt = stuSubjects.sumOf { marksMap[it.id] ?: 0 }
                                        val pct = (totalObt.toDouble() / totalMax) * 100.0
                                        val (grade, remarks) = AcademicLevels.calculateGrade(pct)
                                        val arr = JSONArray().apply {
                                            stuSubjects.forEach { sub ->
                                                put(JSONObject().apply {
                                                    put("subjectId", sub.id)
                                                    put("subjectName", sub.name)
                                                    put("maxMarks", sub.maxMarks)
                                                    put("obtainedMarks", marksMap[sub.id] ?: 0)
                                                })
                                            }
                                        }
                                        val card = ReportCardEntity(
                                            id = AcademicLevels.newId("rc"),
                                            studentId = st.id,
                                            examTitle = examTitle,
                                            termDate = AcademicLevels.todayIso(),
                                            scoresJson = arr.toString(),
                                            totalMax = totalMax,
                                            totalObtained = totalObt,
                                            percentage = pct,
                                            grade = grade,
                                            remarks = remarks,
                                            createdAt = System.currentTimeMillis()
                                        )
                                        onSaveReportCard(card)
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, st, card)
                                            EmsPdfGenerator.sharePdf(context, pdf, "${st.name} Report Card")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Save & Share Report Card PDF")
                                }
                            }
                        }
                    }
                }
            }

            // 3: Subjects Manager
            3 -> {
                item {
                    Button(
                        onClick = { editingSubject = null; showAddSubj = true },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Add Subject for $classLevel ($groupName)") }
                }
                if (matchingSubjects.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No subjects configured for $classLevel ($groupName).", fontSize = 13.sp, color = p.muted)
                        }
                    }
                } else {
                    items(matchingSubjects, key = { it.id }) { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(sub.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Max Marks: ${sub.maxMarks}", fontSize = 12.sp, color = p.muted)
                            }
                            TextButton(onClick = { editingSubject = sub; showAddSubj = true }, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) { Text("Edit", fontSize = 12.sp) }
                            TextButton(onClick = { onDeleteSubject(sub.id) }, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) { Text("Delete", fontSize = 12.sp, color = p.bad) }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Subject Dialog
    if (showAddSubj) {
        var sName by remember(editingSubject) { mutableStateOf(editingSubject?.name ?: "") }
        var maxM by remember(editingSubject) { mutableStateOf(editingSubject?.maxMarks?.toString() ?: "100") }
        AlertDialog(
            onDismissRequest = { showAddSubj = false },
            title = { Text(if (editingSubject == null) "Add Subject ($classLevel)" else "Edit Subject", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Subject Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = maxM, onValueChange = { maxM = it }, label = { Text("Max Marks") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (sName.isBlank()) return@Button
                        onUpsertSubject(
                            SubjectEntity(
                                id = editingSubject?.id ?: AcademicLevels.newId("sub"),
                                name = sName.trim(),
                                system = editingSubject?.system ?: system.name,
                                classLevel = editingSubject?.classLevel ?: classLevel,
                                groupName = editingSubject?.groupName ?: groupName,
                                maxMarks = (maxM.toIntOrNull() ?: 100).coerceAtLeast(1)
                            )
                        )
                        showAddSubj = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubj = false }, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
            }
        )
    }

    // Complete Add / Edit Paper & Test Dialog
    if (showPaperForm) {
        val editing = editingPaper
        var examType by remember(editing) { mutableStateOf(editing?.examType ?: "Monthly Test") }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "Monthly Test") }
        var subjectId by remember(editing) { mutableStateOf(editing?.subjectId ?: matchingSubjects.firstOrNull()?.id.orEmpty()) }
        var subjectName by remember(editing) { mutableStateOf(editing?.subjectName ?: matchingSubjects.firstOrNull()?.name.orEmpty()) }
        var date by remember(editing) { mutableStateOf(editing?.date ?: today) }
        var time by remember(editing) { mutableStateOf(editing?.time ?: "09:00 AM") }
        var duration by remember(editing) { mutableStateOf(editing?.duration ?: "2 Hours") }
        var room by remember(editing) { mutableStateOf(editing?.room ?: "") }
        var totalMarks by remember(editing) {
            mutableStateOf((editing?.totalMarks ?: matchingSubjects.firstOrNull()?.maxMarks ?: 100).toString())
        }
        var passingMarks by remember(editing) {
            mutableStateOf((editing?.passingMarks ?: 40).toString())
        }
        var syllabus by remember(editing) { mutableStateOf(editing?.syllabus ?: "") }
        var status by remember(editing) { mutableStateOf(editing?.status ?: "Scheduled") }

        AlertDialog(
            onDismissRequest = { showPaperForm = false },
            title = { Text(if (editing == null) "Schedule Paper / Test" else "Edit Paper / Test") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Exam / Test Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EXAM_TYPES) { type ->
                            FilterChip(
                                selected = examType == type,
                                onClick = {
                                    examType = type
                                    if (editing == null && (title.isBlank() || title in EXAM_TYPES)) {
                                        title = type
                                    }
                                },
                                label = { Text(type, fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }

                    if (matchingSubjects.isNotEmpty()) {
                        Text("Quick Pick from Subjects Manager", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(matchingSubjects, key = { it.id }) { sub ->
                                FilterChip(
                                    selected = subjectId == sub.id || subjectName == sub.name,
                                    onClick = {
                                        subjectId = sub.id
                                        subjectName = sub.name
                                        totalMarks = sub.maxMarks.toString()
                                        passingMarks = kotlin.math.round(sub.maxMarks * 0.4).toInt().toString()
                                    },
                                    label = { Text("${sub.name} (${sub.maxMarks}M)", fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Paper / Term Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = subjectName, onValueChange = { subjectName = it; subjectId = "" }, label = { Text("Subject Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                        OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Hall") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = totalMarks, onValueChange = { totalMarks = it }, label = { Text("Total Marks") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                        OutlinedTextField(value = passingMarks, onValueChange = { passingMarks = it }, label = { Text("Pass Marks") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                    }
                    OutlinedTextField(value = syllabus, onValueChange = { syllabus = it }, label = { Text("Syllabus / Chapters") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))

                    Text("Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PAPER_STATUSES) { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st, fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subjectName.isBlank()) return@Button
                        val tot = (totalMarks.toIntOrNull() ?: 100).coerceAtLeast(1)
                        val pass = (passingMarks.toIntOrNull() ?: 40).coerceIn(0, tot)
                        onUpsertSchedule(
                            ExamScheduleEntity(
                                id = editing?.id ?: AcademicLevels.newId("sch"),
                                title = title.trim().ifBlank { examType },
                                examType = examType,
                                system = editing?.system ?: system.name,
                                classLevel = editing?.classLevel ?: classLevel,
                                groupName = editing?.groupName ?: groupName,
                                subjectId = subjectId,
                                subjectName = subjectName.trim(),
                                date = date.trim().ifBlank { today },
                                time = time.trim().ifBlank { "09:00 AM" },
                                duration = duration.trim().ifBlank { "2 Hours" },
                                room = room.trim(),
                                totalMarks = tot,
                                passingMarks = pass,
                                syllabus = syllabus.trim(),
                                status = status
                            )
                        )
                        showPaperForm = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) { Text("Save Paper") }
            },
            dismissButton = {
                TextButton(onClick = { showPaperForm = false }, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
            }
        )
    }

    // Paper Marks Entry & Result Sheet PDF Dialog
    marksEntryPaper?.let { paper ->
        val enrolled = remember(paper.id, students) {
            students.filter {
                it.system == paper.system && it.classLevel == paper.classLevel && it.groupName == paper.groupName
            }
        }
        val scoreMap = remember(paper.id, enrolled.size, reportCards.size) {
            mutableStateMapOf<String, String>().apply {
                enrolled.forEach { st ->
                    val existingCard = reportCards.firstOrNull {
                        it.studentId == st.id && it.examTitle == paper.title && it.termDate == paper.date
                    }
                    var initialScore = ""
                    if (existingCard != null) {
                        runCatching {
                            val arr = JSONArray(existingCard.scoresJson)
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                if (o.optString("subjectName") == paper.subjectName) {
                                    initialScore = o.optInt("obtainedMarks").toString()
                                    break
                                }
                            }
                        }
                    }
                    put(st.id, initialScore)
                }
            }
        }

        AlertDialog(
            onDismissRequest = { marksEntryPaper = null },
            title = { Text("Marks: ${paper.subjectName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${paper.classLevel} (${paper.groupName}) · ${paper.title} · Max ${paper.totalMarks} / Pass ${paper.passingMarks}",
                        fontSize = 12.sp,
                        color = p.muted
                    )
                    if (enrolled.isEmpty()) {
                        Text(
                            "No students enrolled in ${paper.classLevel} (${paper.groupName}) yet.",
                            fontSize = 13.sp,
                            color = p.bad
                        )
                    } else {
                        enrolled.forEach { st ->
                            val curStr = scoreMap[st.id] ?: ""
                            val curNum = curStr.toIntOrNull() ?: 0
                            val passed = curStr.isNotBlank() && curNum >= paper.passingMarks
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(st.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Roll #${st.rollNo.ifBlank { "-" }}" + if (curStr.isNotBlank()) (if (passed) " · PASS" else " · FAIL") else "",
                                        fontSize = 11.sp,
                                        color = if (curStr.isBlank()) p.muted else if (passed) p.good else p.bad
                                    )
                                }
                                OutlinedTextField(
                                    value = curStr,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }
                                        scoreMap[st.id] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, paper.totalMarks).toString()
                                    },
                                    placeholder = { Text("0-${paper.totalMarks}") },
                                    singleLine = true,
                                    modifier = Modifier.width(96.dp),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (enrolled.isNotEmpty()) {
                    Button(
                        onClick = {
                            val results = mutableListOf<Triple<StudentEntity, Int, Boolean>>()
                            enrolled.forEach { st ->
                                val obt = (scoreMap[st.id]?.toIntOrNull() ?: 0).coerceIn(0, paper.totalMarks)
                                val pct = if (paper.totalMarks > 0) (obt.toDouble() / paper.totalMarks) * 100.0 else 0.0
                                val (grade, remarks) = AcademicLevels.calculateGrade(pct)
                                val arr = JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("subjectId", paper.subjectId.ifBlank { paper.subjectName })
                                        put("subjectName", paper.subjectName)
                                        put("maxMarks", paper.totalMarks)
                                        put("obtainedMarks", obt)
                                    })
                                }
                                onSaveReportCard(
                                    ReportCardEntity(
                                        id = AcademicLevels.newId("rc"),
                                        studentId = st.id,
                                        examTitle = paper.title,
                                        termDate = paper.date,
                                        scoresJson = arr.toString(),
                                        totalMax = paper.totalMarks,
                                        totalObtained = obt,
                                        percentage = pct,
                                        grade = grade,
                                        remarks = remarks,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                                results += Triple(st, obt, obt >= paper.passingMarks)
                            }
                            if (paper.status == "Scheduled") {
                                onUpsertSchedule(paper.copy(status = "Completed"))
                            }
                            marksEntryPaper = null
                            runCatching {
                                val pdf = EmsPdfGenerator.generateTestResultSheet(context, branding, paper, results)
                                EmsPdfGenerator.openPdfPreview(context, pdf)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) { Text("Save & Result PDF") }
                }
            },
            dismissButton = {
                TextButton(onClick = { marksEntryPaper = null }, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Close") }
            }
        )
    }
}
