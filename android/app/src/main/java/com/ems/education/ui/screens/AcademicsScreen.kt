package com.ems.education.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth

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

    var system by remember { mutableStateOf(defaultSystem) }
    var classLevel by remember { mutableStateOf(AcademicLevels.classesFor(defaultSystem).first()) }
    var groupName by remember { mutableStateOf(AcademicLevels.groupsFor(defaultSystem, classLevel).first()) }

    val matchingSubjects = subjects.filter { it.system == system.name && it.classLevel == classLevel && it.groupName == groupName }
    val matchingSchedule = schedule.filter { it.system == system.name && it.classLevel == classLevel && it.groupName == groupName }
    val matchingStudents = students.filter { it.system == system.name && it.classLevel == classLevel && it.groupName == groupName }

    var showAddSubj by remember { mutableStateOf(false) }
    var showAddSched by remember { mutableStateOf(false) }

    var attDate by remember { mutableStateOf(AcademicLevels.todayIso()) }
    val currentYm = remember { YearMonth.now() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().crystalGlass(p, 18.dp).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Schedule", "Attendance", "Report Card", "Subjects").forEachIndexed { idx, label ->
                    val sel = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) p.accent else p.glassStrong)
                            .clickable { onChangeSubTab(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accentInk else p.text)
                    }
                }
            }
        }

        if (subTab != 2) {
            item {
                var classMenuOpen by remember { mutableStateOf(false) }
                var groupMenuOpen by remember { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EducationSystem.entries.forEach { sys ->
                            FilterChip(
                                selected = system == sys,
                                onClick = {
                                    system = sys
                                    classLevel = AcademicLevels.classesFor(sys).first()
                                    groupName = AcademicLevels.groupsFor(sys, classLevel).first()
                                },
                                label = { Text(sys.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { classMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(classLevel, maxLines = 1)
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
                            OutlinedButton(onClick = { groupMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(groupName, maxLines = 1)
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
            // 0: Paper / Test Schedule
            0 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAddSched = true }) { Text("Add Paper") }
                        if (matchingSchedule.isNotEmpty()) {
                            OutlinedButton(onClick = {
                                val pdf = EmsPdfGenerator.generateDateSheet(context, branding, matchingSchedule, "$classLevel ($groupName)")
                                EmsPdfGenerator.openPdfPreview(context, pdf)
                            }) { Text("Print PDF") }
                        }
                    }
                }
                items(matchingSchedule, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 18.dp).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.subjectName, fontWeight = FontWeight.Bold, color = p.text)
                            Text("${item.title} · ${item.date} ${item.time}", fontSize = 12.sp, color = p.accent)
                        }
                        TextButton(onClick = { onDeleteSchedule(item.id) }) { Text("Delete", color = p.bad) }
                    }
                }
            }

            // 1: Daily & Monthly 7-Column Calendar Attendance
            1 -> {
                item {
                    Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Attendance Date: $attDate", fontWeight = FontWeight.Bold, color = p.text)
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
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) p.accent else p.glassStrong)
                                            .clickable { attDate = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("$day", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accentInk else p.text)
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                items(matchingStudents, key = { it.id }) { stu ->
                    val status = attendance.firstOrNull { it.date == attDate && it.studentId == stu.id }?.status
                    Row(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 16.dp).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stu.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = p.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("P", "A", "L").forEach { code ->
                                FilterChip(
                                    selected = status == code,
                                    onClick = { onSetAttendance(AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, code)) },
                                    label = { Text(code) }
                                )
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

                    Column(Modifier.fillMaxWidth().crystalGlass(p, 20.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Report Card Builder", fontWeight = FontWeight.Bold, color = p.text)
                        if (students.isEmpty()) {
                            Text("Enroll students first.", color = p.muted, fontSize = 12.sp)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(selected = selectedStu?.id == s.id, onClick = { selectedStu = s }, label = { Text(s.name) })
                                }
                            }
                            OutlinedTextField(value = examTitle, onValueChange = { examTitle = it }, label = { Text("Exam Title") }, singleLine = true)
                            stuSubjects.forEach { sub ->
                                val cur = marksMap[sub.id] ?: 0
                                OutlinedTextField(
                                    value = cur.toString(),
                                    onValueChange = { marksMap[sub.id] = (it.toIntOrNull() ?: 0).coerceIn(0, sub.maxMarks) },
                                    label = { Text("${sub.name} (Max ${sub.maxMarks})") },
                                    singleLine = true
                                )
                            }
                            Button(onClick = {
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
                                val pdf = EmsPdfGenerator.generateReportCard(context, branding, st, card)
                                EmsPdfGenerator.sharePdf(context, pdf, "${st.name} Report Card")
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("Save & Share Report Card PDF")
                            }
                        }
                    }
                }
            }

            // 3: Subjects Manager
            3 -> {
                item {
                    Button(onClick = { showAddSubj = true }) { Text("Add Subject") }
                }
                items(matchingSubjects, key = { it.id }) { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 18.dp).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(sub.name, fontWeight = FontWeight.Bold, color = p.text)
                            Text("Max Marks: ${sub.maxMarks}", fontSize = 12.sp, color = p.muted)
                        }
                        TextButton(onClick = { onDeleteSubject(sub.id) }) { Text("Delete", color = p.bad) }
                    }
                }
            }
        }
    }

    if (showAddSubj) {
        var sName by remember { mutableStateOf("") }
        var maxM by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddSubj = false },
            title = { Text("Add Subject ($classLevel)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Subject Name *") }, singleLine = true)
                    OutlinedTextField(value = maxM, onValueChange = { maxM = it }, label = { Text("Max Marks") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sName.isBlank()) return@Button
                    onUpsertSubject(
                        SubjectEntity(
                            id = AcademicLevels.newId("sub"),
                            name = sName.trim(),
                            system = system.name,
                            classLevel = classLevel,
                            groupName = groupName,
                            maxMarks = maxM.toIntOrNull() ?: 100
                        )
                    )
                    showAddSubj = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSubj = false }) { Text("Cancel") } }
        )
    }

    if (showAddSched) {
        var title by remember { mutableStateOf("Mid-Term Exam") }
        var subjectName by remember { mutableStateOf(matchingSubjects.firstOrNull()?.name ?: "") }
        var date by remember { mutableStateOf(AcademicLevels.todayIso()) }
        var time by remember { mutableStateOf("09:00 AM") }
        AlertDialog(
            onDismissRequest = { showAddSched = false },
            title = { Text("Add Paper Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, singleLine = true)
                    OutlinedTextField(value = subjectName, onValueChange = { subjectName = it }, label = { Text("Subject *") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subjectName.isBlank()) return@Button
                    onUpsertSchedule(
                        ExamScheduleEntity(
                            id = AcademicLevels.newId("sch"),
                            title = title.trim(),
                            system = system.name,
                            classLevel = classLevel,
                            groupName = groupName,
                            subjectId = "",
                            subjectName = subjectName.trim(),
                            date = date.trim(),
                            time = time.trim(),
                            room = ""
                        )
                    )
                    showAddSched = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSched = false }) { Text("Cancel") } }
        )
    }
}
