package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ems.education.model.*
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.components.*
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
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
    onSaveReportCard: (ReportCardEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current
    val today = remember { AcademicLevels.todayIso() }

    var system by remember { mutableStateOf(defaultSystem) }
    var classLevel by remember { mutableStateOf(AcademicLevels.classesFor(defaultSystem).first()) }
    var groupName by remember { mutableStateOf(AcademicLevels.groupsFor(defaultSystem, classLevel).first()) }

    val classOptions = remember(system) { AcademicLevels.classesFor(system) }
    val groupOptions = remember(system, classLevel) { AcademicLevels.groupsFor(system, classLevel) }

    val matchingSubjects = remember(subjects, system, classLevel, groupName) {
        subjects.filter {
            it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
        }
    }
    val matchingStudents = remember(students, system, classLevel, groupName) {
        students.filter {
            it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
        }
    }

    var paperAllClasses by remember { mutableStateOf(false) }
    var paperSearch by remember { mutableStateOf("") }
    var paperStatusFilter by remember { mutableStateOf("ALL") }
    var showPaperForm by remember { mutableStateOf(false) }
    var editingPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var marksEntryPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var deletePaperCandidate by remember { mutableStateOf<ExamScheduleEntity?>(null) }

    var showAddSubj by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var deleteSubjectCandidate by remember { mutableStateOf<SubjectEntity?>(null) }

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
        contentPadding = PaddingValues(bottom = EmsSize.bottomDockClearance),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
    ) {
        // Concise Sub-Tab Switcher
        item {
            EmsSegmentedControl(
                options = listOf("Papers", "Attendance", "Reports", "Subjects"),
                selectedIndex = subTab.coerceIn(0, 3),
                onSelect = onChangeSubTab
            )
        }

        // System / Class / Group Scope Card (shown for Papers, Attendance, Subjects)
        if (subTab != 2) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    EmsSegmentedControl(
                        options = listOf("PACTA (KG–12)", "Cambridge O/A"),
                        selectedIndex = if (system == EducationSystem.PACTA) 0 else 1,
                        onSelect = { idx ->
                            val next = if (idx == 0) EducationSystem.PACTA else EducationSystem.CAMBRIDGE
                            system = next
                            classLevel = AcademicLevels.classesFor(next).first()
                            groupName = AcademicLevels.groupsFor(next, classLevel).first()
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                        EmsDropdownField(
                            label = "Class",
                            selectedValue = classLevel,
                            options = classOptions,
                            onSelect = { cls ->
                                classLevel = cls
                                val groups = AcademicLevels.groupsFor(system, cls)
                                if (groupName !in groups) groupName = groups.first()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EmsDropdownField(
                            label = "Group",
                            selectedValue = groupName,
                            options = groupOptions,
                            onSelect = { groupName = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        when (subTab) {
            // 0: PAPER & TEST CENTER
            0 -> {
                item {
                    val scopedList = remember(schedule, paperAllClasses, system, classLevel, groupName) {
                        if (paperAllClasses) schedule
                        else schedule.filter {
                            it.system == system.name && it.classLevel == classLevel && it.groupName == groupName
                        }
                    }
                    val totalPapers = scopedList.size
                    val scheduledCount = scopedList.count { it.status == "Scheduled" }
                    val completedCount = scopedList.count { it.status == "Completed" }

                    Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)) {
                        // Single Compact Stat Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .crystalGlass(p, EmsRadius.md)
                                .padding(vertical = EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PaperStatColumn("Total", "$totalPapers", p.text, Modifier.weight(1f))
                            Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                            PaperStatColumn("Scheduled", "$scheduledCount", p.accent, Modifier.weight(1f))
                            Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                            PaperStatColumn("Completed", "$completedCount", p.good, Modifier.weight(1f))
                        }

                        EmsSegmentedControl(
                            options = listOf("This Class", "All Classes (${schedule.size})"),
                            selectedIndex = if (paperAllClasses) 1 else 0,
                            onSelect = { paperAllClasses = (it == 1) }
                        )

                        EmsSearchField(
                            value = paperSearch,
                            onValueChange = { paperSearch = it },
                            placeholder = "Search subject, exam title, or syllabus"
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                            items(listOf("ALL") + PAPER_STATUSES) { st ->
                                FilterChip(
                                    selected = paperStatusFilter == st,
                                    onClick = { paperStatusFilter = st },
                                    label = {
                                        Text(
                                            text = if (st == "ALL") "All" else st,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingPaper = null; showPaperForm = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                                shape = RoundedCornerShape(EmsRadius.md),
                                contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(EmsSpacing.xxs))
                                Text("Add Paper", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                            if (visibleSchedule.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val lbl = if (paperAllClasses) "All Classes" else "$classLevel ($groupName)"
                                            val pdf = EmsPdfGenerator.generateDateSheet(context, branding, visibleSchedule, lbl)
                                            EmsPdfGenerator.openPdfPreview(context, pdf)
                                        }.onFailure {
                                            onShowMessage("Could not generate Date Sheet PDF.")
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.buttonHeight),
                                    shape = RoundedCornerShape(EmsRadius.md),
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                                ) {
                                    Text("Date Sheet", style = MaterialTheme.typography.labelMedium, maxLines = 1)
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
                                        }.onFailure {
                                            onShowMessage("Could not open share app.")
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.buttonHeight),
                                    shape = RoundedCornerShape(EmsRadius.md),
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share Date Sheet", modifier = Modifier.size(EmsSize.iconSm))
                                }
                            }
                        }
                    }
                }

                if (visibleSchedule.isEmpty()) {
                    item {
                        EmsEmptyState(
                            icon = Icons.Rounded.EventNote,
                            title = "No papers scheduled",
                            subtitle = "Add a paper or test to manage exam dates, syllabus, marks entry, and PDF date sheets.",
                            actionLabel = "Add Paper",
                            onAction = { editingPaper = null; showPaperForm = true }
                        )
                    }
                } else {
                    items(visibleSchedule, key = { it.id }) { item ->
                        val isToday = item.date == today
                        val statusColor = when (item.status) {
                            "Completed" -> p.good
                            "Postponed" -> p.warn
                            else -> p.accent
                        }
                        val classStudentsCount = students.count {
                            it.system == item.system && it.classLevel == item.classLevel && it.groupName == item.groupName
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg)
                                .padding(EmsSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    EmsStatusLabel(
                                        text = if (isToday && item.status == "Scheduled") "Today" else item.status,
                                        color = statusColor
                                    )
                                    Text(
                                        text = item.examType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${item.classLevel} (${item.groupName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.subjectName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.title} · ${item.date} at ${item.time} (${item.duration})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.accent,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = "Marks: ${item.totalMarks} (Pass ${item.passingMarks})" +
                                    (if (item.room.isNotBlank()) " · Room ${item.room}" else "") +
                                    (if (item.syllabus.isNotBlank()) "\nSyllabus: ${item.syllabus}" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.muted,
                                textAlign = TextAlign.Start
                            )

                            EmsDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { marksEntryPaper = item },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                    shape = RoundedCornerShape(EmsRadius.sm),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Marks ($classStudentsCount)", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextStatus = if (item.status == "Completed") "Scheduled" else "Completed"
                                        onUpsertSchedule(item.copy(status = nextStatus))
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                    shape = RoundedCornerShape(EmsRadius.sm),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text(if (item.status == "Completed") "Reopen" else "Complete", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { editingPaper = item; showPaperForm = true },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = { deletePaperCandidate = item },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Delete", style = MaterialTheme.typography.labelMedium, color = p.bad)
                                }
                            }
                        }
                    }
                }
            }

            // 1: DAILY & MONTHLY ATTENDANCE
            1 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, EmsRadius.lg)
                            .padding(EmsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                    ) {
                        EmsSectionHeader(title = "Select Date", trailing = attDate)
                        val daysInMonth = currentYm.lengthOfMonth()
                        val rows = (1..daysInMonth).chunked(7)
                        rows.forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs), modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    val iso = currentYm.atDay(day).toString()
                                    val sel = iso == attDate
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(EmsSize.compactButtonHeight)
                                            .clip(RoundedCornerShape(EmsRadius.xs))
                                            .background(if (sel) p.accent else p.surfaceSubtle)
                                            .border(
                                                width = EmsSize.borderThin,
                                                color = if (sel) p.accent else p.borderSubtle,
                                                shape = RoundedCornerShape(EmsRadius.xs)
                                            )
                                            .clickable(role = Role.Button) { attDate = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$day",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) p.accentInk else p.text
                                        )
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                if (matchingStudents.isEmpty()) {
                    item {
                        EmsEmptyState(
                            icon = Icons.Rounded.FactCheck,
                            title = "No students in $classLevel",
                            subtitle = "Students enrolled in $classLevel ($groupName) will appear here for daily attendance."
                        )
                    }
                } else {
                    items(matchingStudents, key = { it.id }) { stu ->
                        val status = attendance.firstOrNull { it.date == attDate && it.studentId == stu.id }?.status
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.md)
                                .padding(EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsAvatar(name = stu.name, imagePath = stu.photoPath, size = EmsSize.avatarSm)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stu.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Roll #${stu.rollNo.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.muted,
                                    maxLines = 1
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
                                listOf("P", "A", "L").forEach { code ->
                                    val selected = status == code
                                    val activeColor = when (code) {
                                        "P" -> p.good
                                        "A" -> p.bad
                                        else -> p.warn
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(EmsSize.compactButtonHeight)
                                            .clip(RoundedCornerShape(EmsRadius.sm))
                                            .background(if (selected) activeColor else p.surfaceSubtle)
                                            .border(
                                                width = EmsSize.borderThin,
                                                color = if (selected) activeColor else p.borderSubtle,
                                                shape = RoundedCornerShape(EmsRadius.sm)
                                            )
                                            .clickable(role = Role.RadioButton) {
                                                onSetAttendance(AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, code))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) p.accentInk else p.text
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2: REPORT CARD BUILDER
            2 -> {
                item {
                    var selectedStu by remember(students) { mutableStateOf(students.firstOrNull()) }
                    var examTitle by remember { mutableStateOf("Final Term Examination") }
                    val stuSubjects = remember(selectedStu, subjects) {
                        selectedStu?.let { st ->
                            subjects.filter { it.system == st.system && it.classLevel == st.classLevel && it.groupName == st.groupName }
                        }.orEmpty()
                    }
                    val marksMap = remember(selectedStu?.id, stuSubjects.size) {
                        mutableStateMapOf<String, String>().apply {
                            stuSubjects.forEach { put(it.id, "0") }
                        }
                    }

                    if (students.isEmpty()) {
                        EmsEmptyState(
                            icon = Icons.Rounded.Description,
                            title = "No students enrolled",
                            subtitle = "Enroll students first to build and share PDF report cards."
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg)
                                .padding(EmsSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsSectionHeader(title = "Report Card Builder")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(
                                        selected = selectedStu?.id == s.id,
                                        onClick = { selectedStu = s },
                                        label = { Text(s.name, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                                    )
                                }
                            }
                            EmsTextField(
                                value = examTitle,
                                onValueChange = { examTitle = it },
                                label = "Exam Title",
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                )
                            )
                            if (stuSubjects.isEmpty()) {
                                Text(
                                    text = "Add subjects for ${selectedStu?.classLevel ?: "this class"} in the Subjects tab first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.muted
                                )
                            } else {
                                stuSubjects.forEach { sub ->
                                    val curStr = marksMap[sub.id] ?: "0"
                                    EmsTextField(
                                        value = curStr,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }
                                            marksMap[sub.id] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, sub.maxMarks).toString()
                                        },
                                        label = "${sub.name} (Max ${sub.maxMarks})",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Next
                                        )
                                    )
                                }

                                val totalMax = stuSubjects.sumOf { it.maxMarks }.coerceAtLeast(1)
                                val totalObt = stuSubjects.sumOf { (marksMap[it.id]?.toIntOrNull() ?: 0).coerceIn(0, it.maxMarks) }
                                val pct = (totalObt.toDouble() / totalMax) * 100.0
                                val (grade, _) = AcademicLevels.calculateGrade(pct)

                                EmsDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total: $totalObt / $totalMax", style = MaterialTheme.typography.titleSmall, color = p.text)
                                    Text("${"%.1f".format(pct)}% ($grade)", style = MaterialTheme.typography.titleSmall, color = p.accent)
                                }

                                Button(
                                    onClick = {
                                        val st = selectedStu ?: return@Button
                                        val (_, remarks) = AcademicLevels.calculateGrade(pct)
                                        val arr = JSONArray().apply {
                                            stuSubjects.forEach { sub ->
                                                put(JSONObject().apply {
                                                    put("subjectId", sub.id)
                                                    put("subjectName", sub.name)
                                                    put("maxMarks", sub.maxMarks)
                                                    put("obtainedMarks", marksMap[sub.id]?.toIntOrNull() ?: 0)
                                                })
                                            }
                                        }
                                        val card = ReportCardEntity(
                                            id = AcademicLevels.newId("rc"),
                                            studentId = st.id,
                                            examTitle = examTitle.trim().ifBlank { "Examination" },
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
                                        onShowMessage("Report card saved for ${st.name}.")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, st, card)
                                            EmsPdfGenerator.sharePdf(context, pdf, "${st.name} Report Card")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.buttonHeight),
                                    shape = RoundedCornerShape(EmsRadius.md)
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                    Spacer(Modifier.width(EmsSpacing.xs))
                                    Text("Save & Share Report Card PDF", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // 3: SUBJECTS MANAGER
            3 -> {
                item {
                    Button(
                        onClick = { editingSubject = null; showAddSubj = true },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = EmsSize.buttonHeight),
                        shape = RoundedCornerShape(EmsRadius.md)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                        Spacer(Modifier.width(EmsSpacing.xs))
                        Text("Add Subject for $classLevel", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (matchingSubjects.isEmpty()) {
                    item {
                        EmsEmptyState(
                            icon = Icons.Rounded.MenuBook,
                            title = "No subjects configured",
                            subtitle = "Add subjects for $classLevel ($groupName) to build papers and report cards."
                        )
                    }
                } else {
                    items(matchingSubjects, key = { it.id }) { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.md)
                                .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(sub.name, style = MaterialTheme.typography.titleSmall, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Max Marks: ${sub.maxMarks}", style = MaterialTheme.typography.bodySmall, color = p.muted)
                            }
                            TextButton(
                                onClick = { editingSubject = sub; showAddSubj = true },
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) { Text("Edit", style = MaterialTheme.typography.labelMedium) }
                            TextButton(
                                onClick = { deleteSubjectCandidate = sub },
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) { Text("Delete", style = MaterialTheme.typography.labelMedium, color = p.bad) }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Subject Dialog (Keyboard-Safe)
    if (showAddSubj) {
        var sName by remember(editingSubject) { mutableStateOf(editingSubject?.name ?: "") }
        var maxM by remember(editingSubject) { mutableStateOf(editingSubject?.maxMarks?.toString() ?: "100") }
        var attemptedSubmit by remember(editingSubject) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editingSubject == null) "Add Subject" else "Edit Subject",
            subtitle = "$classLevel ($groupName)",
            confirmLabel = "Save",
            onDismiss = { showAddSubj = false },
            onConfirm = {
                attemptedSubmit = true
                if (sName.isBlank()) return@EmsFormDialog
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
                onShowMessage(if (editingSubject == null) "Subject added." else "Subject updated.")
                showAddSubj = false
            }
        ) {
            EmsTextField(
                value = sName,
                onValueChange = { sName = it },
                label = "Subject Name *",
                isError = attemptedSubmit && sName.isBlank(),
                errorMessage = "Enter subject name",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
            EmsTextField(
                value = maxM,
                onValueChange = { maxM = it.filter { ch -> ch.isDigit() } },
                label = "Max Marks",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
        }
    }

    // Add / Edit Paper Dialog (Keyboard-Safe)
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
        var attemptedSubmit by remember(editing) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editing == null) "Schedule Paper" else "Edit Paper",
            subtitle = "$classLevel ($groupName)",
            confirmLabel = "Save Paper",
            onDismiss = { showPaperForm = false },
            onConfirm = {
                attemptedSubmit = true
                if (subjectName.isBlank()) return@EmsFormDialog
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
                onShowMessage(if (editing == null) "Paper scheduled." else "Paper updated.")
                showPaperForm = false
            }
        ) {
            Text("Category", style = MaterialTheme.typography.labelMedium, color = p.muted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                items(EXAM_TYPES) { type ->
                    FilterChip(
                        selected = examType == type,
                        onClick = {
                            examType = type
                            if (editing == null && (title.isBlank() || title in EXAM_TYPES)) {
                                title = type
                            }
                        },
                        label = { Text(type, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                    )
                }
            }

            if (matchingSubjects.isNotEmpty()) {
                Text("Select Subject", style = MaterialTheme.typography.labelMedium, color = p.muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                    items(matchingSubjects, key = { it.id }) { sub ->
                        FilterChip(
                            selected = subjectId == sub.id || subjectName == sub.name,
                            onClick = {
                                subjectId = sub.id
                                subjectName = sub.name
                                totalMarks = sub.maxMarks.toString()
                                passingMarks = kotlin.math.round(sub.maxMarks * 0.4).toInt().toString()
                            },
                            label = { Text("${sub.name} (${sub.maxMarks})", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }
            }

            EmsTextField(
                value = title,
                onValueChange = { title = it },
                label = "Exam Title",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            EmsTextField(
                value = subjectName,
                onValueChange = { subjectName = it; subjectId = "" },
                label = "Subject Name *",
                isError = attemptedSubmit && subjectName.isBlank(),
                errorMessage = "Enter subject name",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                EmsTextField(value = date, onValueChange = { date = it }, label = "Date", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                EmsTextField(value = time, onValueChange = { time = it }, label = "Time", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                EmsTextField(value = duration, onValueChange = { duration = it }, label = "Duration", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                EmsTextField(value = room, onValueChange = { room = it }, label = "Room / Hall", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                EmsTextField(
                    value = totalMarks,
                    onValueChange = { totalMarks = it.filter { ch -> ch.isDigit() } },
                    label = "Total Marks",
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                )
                EmsTextField(
                    value = passingMarks,
                    onValueChange = { passingMarks = it.filter { ch -> ch.isDigit() } },
                    label = "Pass Marks",
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                )
            }
            EmsTextField(
                value = syllabus,
                onValueChange = { syllabus = it },
                label = "Syllabus / Chapters",
                singleLine = false,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
            )
            Text("Status", style = MaterialTheme.typography.labelMedium, color = p.muted)
            EmsSegmentedControl(
                options = PAPER_STATUSES,
                selectedIndex = PAPER_STATUSES.indexOf(status).coerceAtLeast(0),
                onSelect = { status = PAPER_STATUSES[it] }
            )
        }
    }

    // Paper Marks Entry Dialog (Keyboard-Safe)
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

        EmsFormDialog(
            title = "Marks: ${paper.subjectName}",
            subtitle = "${paper.classLevel} (${paper.groupName}) · Max ${paper.totalMarks} / Pass ${paper.passingMarks}",
            confirmLabel = "Save & Result PDF",
            showConfirm = enrolled.isNotEmpty(),
            onDismiss = { marksEntryPaper = null },
            onConfirm = {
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
                onShowMessage("Marks saved for ${results.size} student(s).")
                marksEntryPaper = null
                runCatching {
                    val pdf = EmsPdfGenerator.generateTestResultSheet(context, branding, paper, results)
                    EmsPdfGenerator.openPdfPreview(context, pdf)
                }
            }
        ) {
            if (enrolled.isEmpty()) {
                Text(
                    text = "No students enrolled in ${paper.classLevel} (${paper.groupName}) yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.bad
                )
            } else {
                enrolled.forEachIndexed { idx, st ->
                    val curStr = scoreMap[st.id] ?: ""
                    val curNum = curStr.toIntOrNull() ?: 0
                    val passed = curStr.isNotBlank() && curNum >= paper.passingMarks
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmsAvatar(name = st.name, imagePath = st.photoPath, size = EmsSize.avatarSm)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = st.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Roll #${st.rollNo.ifBlank { "—" }}" +
                                    if (curStr.isNotBlank()) (if (passed) " · Pass" else " · Fail") else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (curStr.isBlank()) p.muted else if (passed) p.good else p.bad
                            )
                        }
                        OutlinedTextField(
                            value = curStr,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }
                                scoreMap[st.id] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, paper.totalMarks).toString()
                            },
                            placeholder = { Text("0–${paper.totalMarks}", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = if (idx < enrolled.lastIndex) ImeAction.Next else ImeAction.Done
                            ),
                            modifier = Modifier.width(88.dp),
                            shape = RoundedCornerShape(EmsRadius.sm)
                        )
                    }
                    if (idx < enrolled.lastIndex) EmsDivider()
                }
            }
        }
    }

    deletePaperCandidate?.let { paper ->
        EmsConfirmDialog(
            title = "Delete Paper?",
            message = "Remove ${paper.subjectName} (${paper.title}) from the schedule?",
            confirmLabel = "Delete",
            onDismiss = { deletePaperCandidate = null },
            onConfirm = {
                onDeleteSchedule(paper.id)
                onShowMessage("Paper deleted.")
                deletePaperCandidate = null
            }
        )
    }

    deleteSubjectCandidate?.let { sub ->
        EmsConfirmDialog(
            title = "Delete Subject?",
            message = "Remove ${sub.name} from ${sub.classLevel} (${sub.groupName})?",
            confirmLabel = "Delete",
            onDismiss = { deleteSubjectCandidate = null },
            onConfirm = {
                onDeleteSubject(sub.id)
                onShowMessage("${sub.name} deleted.")
                deleteSubjectCandidate = null
            }
        )
    }
}

@Composable
private fun PaperStatColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = EmsSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
    }
}
