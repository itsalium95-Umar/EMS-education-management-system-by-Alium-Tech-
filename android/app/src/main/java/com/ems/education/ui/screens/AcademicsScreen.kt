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
import androidx.compose.ui.unit.sp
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
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val PAPER_STATUSES = listOf("Scheduled", "Completed", "Postponed")

private data class RcDraftRow(
    val subjectId: String,
    val subjectName: String,
    val maxMarks: Int,
    val passingMarks: Int
)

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
    onUpsertSubjectsBatch: (List<SubjectEntity>) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onUpsertSchedule: (ExamScheduleEntity) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSetAttendance: (AttendanceEntity) -> Unit,
    onSetAttendanceBatch: (List<AttendanceEntity>) -> Unit,
    onClearAttendanceForDate: (String, List<String>) -> Unit,
    onSaveReportCard: (ReportCardEntity) -> Unit,
    onDeleteReportCard: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current
    val today = remember { AcademicLevels.todayIso() }

    var system by remember { mutableStateOf(defaultSystem) }
    var classLevel by remember {
        val classes = AcademicLevels.classesFor(defaultSystem)
        mutableStateOf(if ("9th" in classes) "9th" else classes.first())
    }
    var groupName by remember {
        mutableStateOf(AcademicLevels.groupsFor(defaultSystem, classLevel).first())
    }

    val classOptions = remember(system) { AcademicLevels.classesFor(system) }
    val groupOptions = remember(system, classLevel) { AcademicLevels.groupsFor(system, classLevel) }

    val matchingSubjects = remember(subjects, system, classLevel, groupName) {
        subjects.filter {
            EducationSystem.fromString(it.system) == system &&
                it.classLevel == classLevel &&
                AcademicLevels.normalizeGroup(system, classLevel, it.groupName) == groupName
        }
    }
    val matchingStudents = remember(students, system, classLevel, groupName) {
        students.filter {
            EducationSystem.fromString(it.system) == system &&
                it.classLevel == classLevel &&
                AcademicLevels.normalizeGroup(system, classLevel, it.groupName) == groupName
        }
    }

    // Papers state
    var paperAllClasses by remember { mutableStateOf(false) }
    var paperSearch by remember { mutableStateOf("") }
    var paperStatusFilter by remember { mutableStateOf("ALL") }
    var showPaperForm by remember { mutableStateOf(false) }
    var editingPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var marksEntryPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var deletePaperCandidate by remember { mutableStateOf<ExamScheduleEntity?>(null) }

    // Subjects state
    var showAddSubj by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var deleteSubjectCandidate by remember { mutableStateOf<SubjectEntity?>(null) }

    // Attendance state
    var attDate by remember { mutableStateOf(today) }
    var attSearch by remember { mutableStateOf("") }
    var calMonth by remember {
        mutableStateOf(runCatching { YearMonth.now() }.getOrElse { YearMonth.of(2026, 1) })
    }
    var confirmClearAtt by remember { mutableStateOf(false) }

    // Report Cards state
    var selectedRcStuId by remember { mutableStateOf(students.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(students) {
        if (selectedRcStuId.isBlank() || students.none { it.id == selectedRcStuId }) {
            selectedRcStuId = students.firstOrNull()?.id.orEmpty()
        }
    }
    val selectedRcStu = remember(students, selectedRcStuId) {
        students.firstOrNull { it.id == selectedRcStuId } ?: students.firstOrNull()
    }
    var rcExamTitle by remember { mutableStateOf("Final Term Examination") }
    var rcTermDate by remember { mutableStateOf(today) }
    var rcHistoryFilter by remember { mutableStateOf("all") }
    var deleteReportCandidate by remember { mutableStateOf<ReportCardEntity?>(null) }

    val rcStuSubjects = remember(selectedRcStu?.id, selectedRcStu?.system, selectedRcStu?.classLevel, selectedRcStu?.groupName, subjects) {
        selectedRcStu?.let { st ->
            val stuSys = EducationSystem.fromString(st.system)
            val stuGrp = AcademicLevels.normalizeGroup(stuSys, st.classLevel, st.groupName)
            subjects.filter {
                EducationSystem.fromString(it.system) == stuSys &&
                    it.classLevel == st.classLevel &&
                    AcademicLevels.normalizeGroup(stuSys, st.classLevel, it.groupName) == stuGrp
            }.map {
                RcDraftRow(
                    subjectId = it.id,
                    subjectName = it.name,
                    maxMarks = it.maxMarks,
                    passingMarks = (it.maxMarks * 0.4).roundToInt()
                )
            }
        }.orEmpty()
    }
    var rcLoadedRows by remember { mutableStateOf<List<RcDraftRow>?>(null) }
    val rcActiveRows = rcLoadedRows ?: rcStuSubjects
    val rcScoreMap = remember { mutableStateMapOf<String, String>() }
    val rcAbsentMap = remember { mutableStateMapOf<String, Boolean>() }
    var rcLoadedStudentId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedRcStu?.id, rcStuSubjects) {
        val curId = selectedRcStu?.id ?: return@LaunchedEffect
        if (rcLoadedStudentId == curId) return@LaunchedEffect
        rcLoadedStudentId = curId
        rcLoadedRows = null
        rcScoreMap.clear()
        rcAbsentMap.clear()
        rcStuSubjects.forEach {
            rcScoreMap[it.subjectId] = "0"
            rcAbsentMap[it.subjectId] = false
        }
    }

    val visibleSchedule = remember(schedule, paperAllClasses, system, classLevel, groupName, paperSearch, paperStatusFilter) {
        val q = paperSearch.trim()
        schedule.filter { item ->
            val itemSys = EducationSystem.fromString(item.system)
            val scopeOk = paperAllClasses || (
                itemSys == system &&
                    item.classLevel == classLevel &&
                    AcademicLevels.normalizeGroup(system, classLevel, item.groupName) == groupName
                )
            val statusOk = paperStatusFilter == "ALL" || item.status == paperStatusFilter
            val searchOk = q.isEmpty() ||
                item.subjectName.contains(q, true) ||
                item.title.contains(q, true) ||
                item.examType.contains(q, true) ||
                item.classLevel.contains(q, true) ||
                item.groupName.contains(q, true) ||
                item.syllabus.contains(q, true)
            scopeOk && statusOk && searchOk
        }.sortedWith(compareBy<ExamScheduleEntity> { it.date }.thenBy { it.time })
    }

    val filteredAttendanceStudents = remember(matchingStudents, attSearch) {
        val q = attSearch.trim()
        if (q.isEmpty()) matchingStudents
        else matchingStudents.filter { it.name.contains(q, true) || it.rollNo.contains(q, true) }
    }

    val attendanceMapForDay = remember(attendance, attDate) {
        attendance.filter { it.date == attDate }.associate { it.studentId to it.status }
    }

    val attendanceSummaryByDate = remember(attendance, matchingStudents) {
        val ids = matchingStudents.map { it.id }.toSet()
        val map = mutableMapOf<String, Pair<Int, Int>>() // date -> (P, A)
        attendance.forEach { rec ->
            if (rec.studentId in ids) {
                val cur = map[rec.date] ?: (0 to 0)
                when (rec.status) {
                    "P" -> map[rec.date] = (cur.first + 1) to cur.second
                    "A" -> map[rec.date] = cur.first to (cur.second + 1)
                }
            }
        }
        map
    }

    fun loadBoardSubjects() {
        val templates = AcademicLevels.defaultSubjectsFor(system, classLevel, groupName)
        val existingNames = matchingSubjects.map { it.name.trim().lowercase() }.toSet()
        val toAdd = templates.filter { it.name.trim().lowercase() !in existingNames }.map { t ->
            SubjectEntity(
                id = AcademicLevels.newId("sub"),
                name = t.name,
                system = system.name,
                classLevel = classLevel,
                groupName = groupName,
                maxMarks = t.maxMarks
            )
        }
        if (toAdd.isEmpty()) {
            onShowMessage("All ${system.shortLabel} subjects for $classLevel are already added.")
        } else {
            onUpsertSubjectsBatch(toAdd)
            onShowMessage("Added ${toAdd.size} ${system.shortLabel} subject(s) for $classLevel.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = EmsSize.bottomDockClearance),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
    ) {
        // Sub-Tab Switcher
        item {
            EmsSegmentedControl(
                options = listOf("Papers", "Attendance", "Reports", "Subjects"),
                selectedIndex = subTab.coerceIn(0, 3),
                onSelect = onChangeSubTab
            )
        }

        // Board / Class / Stream Scope Card (shown for Papers, Attendance, Subjects)
        if (subTab != 2) {
            item {
                val boards = EducationSystem.entries
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, EmsRadius.lg)
                        .padding(EmsSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Board & Stream", style = MaterialTheme.typography.labelMedium, color = p.muted)
                        Text(
                            text = system.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    EmsSegmentedControl(
                        options = listOf("Punjab", "Federal", "Cambridge"),
                        selectedIndex = boards.indexOf(system).coerceAtLeast(0),
                        onSelect = { idx ->
                            val next = boards[idx]
                            system = next
                            val validClasses = AcademicLevels.classesFor(next)
                            if (classLevel !in validClasses) {
                                classLevel = if ("9th" in validClasses) "9th" else validClasses.first()
                            }
                            val validGroups = AcademicLevels.groupsFor(next, classLevel)
                            if (groupName !in validGroups) groupName = validGroups.first()
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                        EmsDropdownField(
                            label = "Class / Level",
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
                            label = "Group / Stream",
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
                            EducationSystem.fromString(it.system) == system &&
                                it.classLevel == classLevel &&
                                AcademicLevels.normalizeGroup(system, classLevel, it.groupName) == groupName
                        }
                    }
                    val totalPapers = scopedList.size
                    val scheduledCount = scopedList.count { it.status == "Scheduled" }
                    val completedCount = scopedList.count { it.status == "Completed" }

                    Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)) {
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
                                            val lines = visibleSchedule.take(15).joinToString("\n") {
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
                        val itemSys = EducationSystem.fromString(item.system)
                        val itemGrp = AcademicLevels.normalizeGroup(itemSys, item.classLevel, item.groupName)
                        val classStudentsCount = students.count {
                            EducationSystem.fromString(it.system) == itemSys &&
                                it.classLevel == item.classLevel &&
                                AcademicLevels.normalizeGroup(itemSys, item.classLevel, it.groupName) == itemGrp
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
                                    text = "${itemSys.shortLabel} · ${item.classLevel}",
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
                                text = "Stream: $itemGrp · Marks: ${item.totalMarks} (Pass ${item.passingMarks})" +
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
                    val pDay = matchingStudents.count { attendanceMapForDay[it.id] == "P" }
                    val aDay = matchingStudents.count { attendanceMapForDay[it.id] == "A" }
                    val lDay = matchingStudents.count { attendanceMapForDay[it.id] == "L" }
                    val unDay = (matchingStudents.size - (pDay + aDay + lDay)).coerceAtLeast(0)
                    val markedDay = pDay + aDay + lDay
                    val rateDay = if (markedDay > 0) (((pDay + lDay * 0.5) / markedDay) * 100).roundToInt() else 0

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .crystalGlass(p, EmsRadius.md)
                            .padding(vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AttStatCol("Present", "$pDay", p.good, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Absent", "$aDay", p.bad, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Late", "$lDay", p.warn, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Unmarked", "$unDay", p.muted, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Rate", "$rateDay%", p.accent, Modifier.weight(1f))
                    }
                }

                // 7-Column Sun–Sat Calendar with Month Navigation & pP/aA badges
                item {
                    val monthTitle = remember(calMonth) {
                        "${calMonth.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${calMonth.year}"
                    }
                    val firstDayOffset = remember(calMonth) { calMonth.atDay(1).dayOfWeek.value % 7 }
                    val daysInMonth = remember(calMonth) { calMonth.lengthOfMonth() }
                    val cells = remember(calMonth) {
                        buildList<Int?> {
                            repeat(firstDayOffset) { add(null) }
                            for (d in 1..daysInMonth) add(d)
                            while (size % 7 != 0) add(null)
                        }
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(monthTitle, style = MaterialTheme.typography.titleMedium, color = p.text)
                                Text("Selected: $attDate", style = MaterialTheme.typography.labelSmall, color = p.accent)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(EmsRadius.sm))
                                        .background(p.surfaceSubtle)
                                        .clickable(role = Role.Button) { calMonth = calMonth.minusMonths(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = p.text, modifier = Modifier.size(EmsSize.iconMd))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(EmsRadius.sm))
                                        .background(p.surfaceSubtle)
                                        .clickable(role = Role.Button) { calMonth = calMonth.plusMonths(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = p.text, modifier = Modifier.size(EmsSize.iconMd))
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { wd ->
                                Text(
                                    text = wd,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.muted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        cells.chunked(7).forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs), modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(Modifier.weight(1f).height(42.dp))
                                    } else {
                                        val iso = calMonth.atDay(day).toString()
                                        val sel = iso == attDate
                                        val summary = attendanceSummaryByDate[iso]
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(EmsRadius.xs))
                                                .background(if (sel) p.accent else p.surfaceSubtle)
                                                .border(
                                                    width = EmsSize.borderThin,
                                                    color = if (sel) p.accent else p.borderSubtle,
                                                    shape = RoundedCornerShape(EmsRadius.xs)
                                                )
                                                .clickable(role = Role.Button) { attDate = iso },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (sel) p.accentInk else p.text
                                            )
                                            if (summary != null) {
                                                Text(
                                                    text = "${summary.first}P/${summary.second}A",
                                                    fontSize = 8.sp,
                                                    lineHeight = 9.sp,
                                                    color = if (sel) p.accentInk else p.good,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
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
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    Button(
                                        onClick = {
                                            onSetAttendanceBatch(
                                                matchingStudents.map { stu ->
                                                    AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, "P")
                                                }
                                            )
                                            onShowMessage("Marked all ${matchingStudents.size} student(s) Present on $attDate.")
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("All Present", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            val unmarked = matchingStudents.filter { it.id !in attendanceMapForDay }
                                            if (unmarked.isEmpty()) {
                                                onShowMessage("All students already marked for $attDate.")
                                            } else {
                                                onSetAttendanceBatch(
                                                    unmarked.map { stu ->
                                                        AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, "P")
                                                    }
                                                )
                                                onShowMessage("Marked ${unmarked.size} unmarked student(s) Present.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("Unmarked → P", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { confirmClearAtt = true },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("Clear Day", style = MaterialTheme.typography.labelMedium, color = p.bad, maxLines = 1)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val pdf = EmsPdfGenerator.generateAttendanceReport(
                                                    context,
                                                    branding,
                                                    "$classLevel ($groupName)",
                                                    calMonth.toString(),
                                                    matchingStudents,
                                                    attendance
                                                )
                                                EmsPdfGenerator.openPdfPreview(context, pdf)
                                            }.onFailure {
                                                onShowMessage("Could not generate Attendance Report PDF.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                        Spacer(Modifier.width(EmsSpacing.xxs))
                                        Text("Month PDF", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val absentees = matchingStudents.filter { attendanceMapForDay[it.id] == "A" }
                                                val lates = matchingStudents.filter { attendanceMapForDay[it.id] == "L" }
                                                val presentCount = matchingStudents.count { attendanceMapForDay[it.id] == "P" }
                                                val msg = buildString {
                                                    append("*${branding.name.ifBlank { "EMS" }} — Attendance Summary*\n")
                                                    append("Class: *$classLevel ($groupName)* · $attDate\n")
                                                    append("Present: $presentCount | Absent: ${absentees.size} | Late: ${lates.size}\n")
                                                    if (absentees.isNotEmpty()) {
                                                        append("\n*Absent:*\n")
                                                        absentees.forEach { append("• ${it.name} (Roll #${it.rollNo.ifBlank { "—" }})\n") }
                                                    }
                                                    if (lates.isNotEmpty()) {
                                                        append("\n*Late:*\n")
                                                        lates.forEach { append("• ${it.name} (Roll #${it.rollNo.ifBlank { "—" }})\n") }
                                                    }
                                                }
                                                val url = "https://wa.me/?text=${Uri.encode(msg)}"
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                onShowMessage("Could not open share app.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share Attendance", modifier = Modifier.size(EmsSize.iconSm))
                                    }
                                }
                            }

                            if (matchingStudents.size > 4) {
                                EmsSearchField(
                                    value = attSearch,
                                    onValueChange = { attSearch = it },
                                    placeholder = "Search student by name or roll #"
                                )
                            }
                        }
                    }

                    items(filteredAttendanceStudents, key = { it.id }) { stu ->
                        val status = attendanceMapForDay[stu.id]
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

            // 2: REPORT CARD BUILDER & SAVED RESULTS HISTORY
            2 -> {
                item {
                    if (students.isEmpty()) {
                        EmsEmptyState(
                            icon = Icons.Rounded.Description,
                            title = "No students enrolled",
                            subtitle = "Enroll students first to build and share PDF report cards."
                        )
                    } else {
                        val st = selectedRcStu
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg)
                                .padding(EmsSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Report Card Builder",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.text,
                                    modifier = Modifier.weight(1f)
                                )
                                if (st != null && rcActiveRows.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val stuCards = reportCards
                                                .filter { it.studentId == st.id }
                                                .sortedByDescending { it.createdAt }
                                            var matched = 0
                                            rcActiveRows.forEach { row ->
                                                var found = false
                                                for (rc in stuCards) {
                                                    val arr = runCatching { JSONArray(rc.scoresJson) }.getOrNull() ?: continue
                                                    for (i in 0 until arr.length()) {
                                                        val obj = arr.optJSONObject(i) ?: continue
                                                        val sId = obj.optString("subjectId")
                                                        val sName = obj.optString("subjectName")
                                                        if (sId == row.subjectId || sName.trim().equals(row.subjectName.trim(), ignoreCase = true)) {
                                                            val isAbs = obj.optBoolean("isAbsent", false)
                                                            val maxM = obj.optInt("maxMarks", row.maxMarks).coerceAtLeast(1)
                                                            val obtM = obj.optInt("obtainedMarks", 0)
                                                            val scaled = if (maxM != row.maxMarks) {
                                                                ((obtM.toDouble() / maxM) * row.maxMarks).roundToInt()
                                                            } else obtM
                                                            rcAbsentMap[row.subjectId] = isAbs
                                                            rcScoreMap[row.subjectId] = if (isAbs) "0" else scaled.coerceIn(0, row.maxMarks).toString()
                                                            matched++
                                                            found = true
                                                            break
                                                        }
                                                    }
                                                    if (found) break
                                                }
                                            }
                                            onShowMessage(
                                                if (matched > 0) "Auto-filled $matched subject mark(s) from saved tests."
                                                else "No saved test scores found yet for ${st.name}."
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(EmsSpacing.xxs))
                                        Text("Auto-Fill", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(
                                        selected = st?.id == s.id,
                                        onClick = {
                                            if (selectedRcStuId != s.id) {
                                                rcLoadedRows = null
                                                rcLoadedStudentId = null
                                                selectedRcStuId = s.id
                                            }
                                        },
                                        label = { Text(s.name, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                                    )
                                }
                            }

                            if (st != null) {
                                val stSys = EducationSystem.fromString(st.system)
                                Text(
                                    text = "${stSys.shortLabel} · ${st.classLevel} (${st.groupName}) · Roll #${st.rollNo.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.muted
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                                EmsTextField(
                                    value = rcExamTitle,
                                    onValueChange = { rcExamTitle = it },
                                    label = "Exam Title",
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    )
                                )
                                EmsTextField(
                                    value = rcTermDate,
                                    onValueChange = { rcTermDate = it },
                                    label = "Result Date",
                                    modifier = Modifier.weight(0.8f),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                            }

                            if (rcActiveRows.isEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                    Text(
                                        text = "Add subjects for ${st?.classLevel ?: "this class"} in the Subjects tab first.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.muted
                                    )
                                    TextButton(
                                        onClick = {
                                            if (st != null) {
                                                val sSys = EducationSystem.fromString(st.system)
                                                system = sSys
                                                classLevel = st.classLevel
                                                groupName = AcademicLevels.normalizeGroup(sSys, st.classLevel, st.groupName)
                                            }
                                            onChangeSubTab(3)
                                        }
                                    ) {
                                        Text("Open Subjects Manager", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else {
                                rcActiveRows.forEach { sub ->
                                    val isAbs = rcAbsentMap[sub.subjectId] == true
                                    val curStr = rcScoreMap[sub.subjectId] ?: "0"
                                    val curNum = if (isAbs) 0 else (curStr.toIntOrNull() ?: 0).coerceIn(0, sub.maxMarks)
                                    val subPct = if (sub.maxMarks > 0) (curNum.toDouble() / sub.maxMarks) * 100.0 else 0.0
                                    val (subGrade, _) = AcademicLevels.calculateGrade(subPct)
                                    val isFail = isAbs || curNum < sub.passingMarks

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = sub.subjectName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = p.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Max ${sub.maxMarks} · Pass ${sub.passingMarks} · " +
                                                    if (isAbs) "AB" else "${"%.0f".format(subPct)}% ($subGrade)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isFail) p.bad else p.good
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(EmsRadius.sm))
                                                .background(if (isAbs) p.bad else p.surfaceSubtle)
                                                .border(EmsSize.borderThin, if (isAbs) p.bad else p.borderSubtle, RoundedCornerShape(EmsRadius.sm))
                                                .clickable(role = Role.Checkbox) {
                                                    val nextAbs = !isAbs
                                                    rcAbsentMap[sub.subjectId] = nextAbs
                                                    if (nextAbs) rcScoreMap[sub.subjectId] = "0"
                                                }
                                                .padding(horizontal = EmsSpacing.xs),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "AB",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isAbs) p.accentInk else p.muted
                                            )
                                        }
                                        OutlinedTextField(
                                            value = if (isAbs) "0" else curStr,
                                            enabled = !isAbs,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }
                                                rcScoreMap[sub.subjectId] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, sub.maxMarks).toString()
                                                rcAbsentMap[sub.subjectId] = false
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Number,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier.width(78.dp),
                                            shape = RoundedCornerShape(EmsRadius.sm)
                                        )
                                    }
                                }

                                val totalMax = rcActiveRows.sumOf { it.maxMarks }.coerceAtLeast(1)
                                val totalObt = rcActiveRows.sumOf {
                                    if (rcAbsentMap[it.subjectId] == true) 0
                                    else (rcScoreMap[it.subjectId]?.toIntOrNull() ?: 0).coerceIn(0, it.maxMarks)
                                }
                                val anyFailed = rcActiveRows.any {
                                    val isAbs = rcAbsentMap[it.subjectId] == true
                                    val obt = (rcScoreMap[it.subjectId]?.toIntOrNull() ?: 0).coerceIn(0, it.maxMarks)
                                    isAbs || obt < it.passingMarks
                                }
                                val pct = (totalObt.toDouble() / totalMax) * 100.0
                                val (grade, baseRemarks) = AcademicLevels.calculateGrade(pct)
                                val finalRemarks = if (anyFailed) "Subject(s) need attention — $baseRemarks" else baseRemarks

                                EmsDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total: $totalObt / $totalMax", style = MaterialTheme.typography.titleSmall, color = p.text)
                                    Text(
                                        text = "${"%.1f".format(pct)}% ($grade)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (anyFailed) p.warn else p.accent
                                    )
                                }

                                Button(
                                    onClick = {
                                        val targetStu = st ?: return@Button
                                        val arr = JSONArray().apply {
                                            rcActiveRows.forEach { sub ->
                                                val isAbs = rcAbsentMap[sub.subjectId] == true
                                                val obt = if (isAbs) 0 else (rcScoreMap[sub.subjectId]?.toIntOrNull() ?: 0).coerceIn(0, sub.maxMarks)
                                                put(JSONObject().apply {
                                                    put("subjectId", sub.subjectId)
                                                    put("subjectName", sub.subjectName)
                                                    put("maxMarks", sub.maxMarks)
                                                    put("passingMarks", sub.passingMarks)
                                                    put("obtainedMarks", obt)
                                                    put("isAbsent", isAbs)
                                                })
                                            }
                                        }
                                        val card = ReportCardEntity(
                                            id = AcademicLevels.newId("rc"),
                                            studentId = targetStu.id,
                                            examTitle = rcExamTitle.trim().ifBlank { "Examination" },
                                            termDate = rcTermDate.trim().ifBlank { AcademicLevels.todayIso() },
                                            scoresJson = arr.toString(),
                                            totalMax = totalMax,
                                            totalObtained = totalObt,
                                            percentage = pct,
                                            grade = grade,
                                            remarks = finalRemarks,
                                            createdAt = System.currentTimeMillis()
                                        )
                                        onSaveReportCard(card)
                                        onShowMessage("Report card saved for ${targetStu.name}.")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, targetStu, card, attendance)
                                            EmsPdfGenerator.sharePdf(context, pdf, "${targetStu.name} Report Card")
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

                if (reportCards.isNotEmpty()) {
                    val filteredHistory = reportCards.filter { rc ->
                        val arrLen = runCatching { JSONArray(rc.scoresJson).length() }.getOrDefault(0)
                        when (rcHistoryFilter) {
                            "report" -> arrLen > 1
                            "test" -> arrLen <= 1
                            else -> true
                        }
                    }.sortedByDescending { it.createdAt }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg)
                                .padding(EmsSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                        ) {
                            EmsSectionHeader(title = "Saved Results & Report Cards", trailing = "${filteredHistory.size}")
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                listOf("all" to "All", "report" to "Report Cards", "test" to "Test Results").forEach { (id, lbl) ->
                                    FilterChip(
                                        selected = rcHistoryFilter == id,
                                        onClick = { rcHistoryFilter = id },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }

                    items(filteredHistory, key = { it.id }) { rc ->
                        val st = students.firstOrNull { it.id == rc.studentId }
                        if (st != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .crystalGlass(p, EmsRadius.md)
                                    .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${st.name} — ${rc.examTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${rc.termDate} · ${rc.totalObtained}/${rc.totalMax} (${"%.1f".format(rc.percentage)}%) · Grade ${rc.grade}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val parsedRows = mutableListOf<RcDraftRow>()
                                        val arr = runCatching { JSONArray(rc.scoresJson) }.getOrNull() ?: JSONArray()
                                        rcScoreMap.clear()
                                        rcAbsentMap.clear()
                                        for (i in 0 until arr.length()) {
                                            val obj = arr.optJSONObject(i) ?: continue
                                            val sid = obj.optString("subjectId").ifBlank { "sub_$i" }
                                            val sname = obj.optString("subjectName", "Subject")
                                            val maxM = obj.optInt("maxMarks", 100).coerceAtLeast(1)
                                            val passM = obj.optInt("passingMarks", (maxM * 0.4).roundToInt())
                                            val isAbs = obj.optBoolean("isAbsent", false)
                                            val obt = obj.optInt("obtainedMarks", 0)
                                            parsedRows += RcDraftRow(sid, sname, maxM, passM)
                                            rcScoreMap[sid] = if (isAbs) "0" else obt.toString()
                                            rcAbsentMap[sid] = isAbs
                                        }
                                        rcLoadedStudentId = st.id
                                        selectedRcStuId = st.id
                                        rcExamTitle = rc.examTitle
                                        rcTermDate = rc.termDate
                                        rcLoadedRows = parsedRows
                                        onShowMessage("Loaded \"${rc.examTitle}\" for ${st.name}.")
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, st, rc, attendance)
                                            EmsPdfGenerator.openPdfPreview(context, pdf)
                                        }.onFailure {
                                            onShowMessage("Could not open Report Card PDF.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                ) {
                                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                                }
                                IconButton(
                                    onClick = { deleteReportCandidate = rc },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = p.bad, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3: SUBJECTS MANAGER
            3 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { editingSubject = null; showAddSubj = true },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                            shape = RoundedCornerShape(EmsRadius.md),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                            Spacer(Modifier.width(EmsSpacing.xxs))
                            Text("Add Subject", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { loadBoardSubjects() },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                            shape = RoundedCornerShape(EmsRadius.md),
                            contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                            Spacer(Modifier.width(EmsSpacing.xxs))
                            Text("Load ${system.shortLabel}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (matchingSubjects.isEmpty()) {
                    item {
                        EmsEmptyState(
                            icon = Icons.Rounded.MenuBook,
                            title = "No subjects configured",
                            subtitle = "Tap \"Load Board Subjects\" to populate standard ${system.shortLabel} subjects for $classLevel ($groupName), or add them manually.",
                            actionLabel = "Load Board Subjects",
                            onAction = { loadBoardSubjects() }
                        )
                    }
                } else {
                    items(matchingSubjects, key = { it.id }) { sub ->
                        val passMarks = (sub.maxMarks * 0.4).roundToInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.md)
                                .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(sub.name, style = MaterialTheme.typography.titleSmall, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Max Marks: ${sub.maxMarks} · Pass: $passMarks", style = MaterialTheme.typography.bodySmall, color = p.muted)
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

    // Add / Edit Subject Dialog
    if (showAddSubj) {
        var sName by remember(editingSubject) { mutableStateOf(editingSubject?.name ?: "") }
        var maxM by remember(editingSubject) { mutableStateOf(editingSubject?.maxMarks?.toString() ?: "100") }
        var attemptedSubmit by remember(editingSubject) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editingSubject == null) "Add Subject" else "Edit Subject",
            subtitle = "${system.shortLabel} · $classLevel ($groupName)",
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

    // Add / Edit Paper Dialog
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
            val m = editing?.totalMarks ?: matchingSubjects.firstOrNull()?.maxMarks ?: 100
            mutableStateOf((editing?.passingMarks ?: (m * 0.4).roundToInt()).toString())
        }
        var syllabus by remember(editing) { mutableStateOf(editing?.syllabus ?: "") }
        var status by remember(editing) { mutableStateOf(editing?.status ?: "Scheduled") }
        var attemptedSubmit by remember(editing) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editing == null) "Schedule Paper" else "Edit Paper",
            subtitle = "${system.shortLabel} · $classLevel ($groupName)",
            confirmLabel = "Save Paper",
            onDismiss = { showPaperForm = false },
            onConfirm = {
                attemptedSubmit = true
                if (subjectName.isBlank()) return@EmsFormDialog
                val tot = (totalMarks.toIntOrNull() ?: 100).coerceAtLeast(1)
                val pass = (passingMarks.toIntOrNull() ?: (tot * 0.4).roundToInt()).coerceIn(0, tot)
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
                items(AcademicLevels.examTypes) { type ->
                    FilterChip(
                        selected = examType == type,
                        onClick = {
                            examType = type
                            if (editing == null && (title.isBlank() || title in AcademicLevels.examTypes)) {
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
                                passingMarks = (sub.maxMarks * 0.4).roundToInt().toString()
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
                    onValueChange = { raw ->
                        val digits = raw.filter { ch -> ch.isDigit() }
                        totalMarks = digits
                        val num = digits.toIntOrNull()
                        if (num != null && num > 0) {
                            passingMarks = (num * 0.4).roundToInt().toString()
                        }
                    },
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

    // Paper Marks Entry Dialog with AB Toggle & Live Summary
    marksEntryPaper?.let { paper ->
        val pSys = EducationSystem.fromString(paper.system)
        val pGrp = AcademicLevels.normalizeGroup(pSys, paper.classLevel, paper.groupName)
        val enrolled = remember(paper.id, students) {
            students.filter {
                EducationSystem.fromString(it.system) == pSys &&
                    it.classLevel == paper.classLevel &&
                    AcademicLevels.normalizeGroup(pSys, paper.classLevel, it.groupName) == pGrp
            }
        }
        val scoreMap = remember(paper.id) {
            mutableStateMapOf<String, String>().apply {
                enrolled.forEach { st ->
                    val existingCard = reportCards.firstOrNull {
                        it.studentId == st.id &&
                            (it.examTitle == "${paper.title} — ${paper.subjectName}" || it.examTitle == paper.title) &&
                            it.termDate == paper.date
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
        val absentMap = remember(paper.id) {
            mutableStateMapOf<String, Boolean>().apply {
                enrolled.forEach { st ->
                    val existingCard = reportCards.firstOrNull {
                        it.studentId == st.id &&
                            (it.examTitle == "${paper.title} — ${paper.subjectName}" || it.examTitle == paper.title) &&
                            it.termDate == paper.date
                    }
                    var initialAbsent = false
                    if (existingCard != null) {
                        runCatching {
                            val arr = JSONArray(existingCard.scoresJson)
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                if (o.optString("subjectName") == paper.subjectName) {
                                    initialAbsent = o.optBoolean("isAbsent", false)
                                    break
                                }
                            }
                        }
                    }
                    put(st.id, initialAbsent)
                }
            }
        }

        val maxM = paper.totalMarks.coerceAtLeast(1)
        val appeared = enrolled.filter { absentMap[it.id] != true }
        val absCount = enrolled.size - appeared.size
        val passCount = appeared.count { (scoreMap[it.id]?.toIntOrNull() ?: 0) >= paper.passingMarks }
        val highest = appeared.maxOfOrNull { scoreMap[it.id]?.toIntOrNull() ?: 0 } ?: 0
        val avgPct = if (appeared.isNotEmpty()) {
            appeared.sumOf { ((scoreMap[it.id]?.toIntOrNull() ?: 0).toDouble() / maxM) * 100.0 } / appeared.size
        } else 0.0

        EmsFormDialog(
            title = "Marks: ${paper.subjectName}",
            subtitle = "${paper.classLevel} ($pGrp) · Max $maxM (Pass ${paper.passingMarks})",
            confirmLabel = "Save & Result PDF",
            showConfirm = enrolled.isNotEmpty(),
            onDismiss = { marksEntryPaper = null },
            onConfirm = {
                val results = mutableListOf<EmsPdfGenerator.TestResultPdfRow>()
                enrolled.forEach { st ->
                    val isAbs = absentMap[st.id] == true
                    val obt = if (isAbs) 0 else (scoreMap[st.id]?.toIntOrNull() ?: 0).coerceIn(0, maxM)
                    val pct = (obt.toDouble() / maxM) * 100.0
                    val (grade, remarks) = if (isAbs) "AB" to "Absent in Examination" else AcademicLevels.calculateGrade(pct)
                    val passed = !isAbs && obt >= paper.passingMarks
                    val arr = JSONArray().apply {
                        put(JSONObject().apply {
                            put("subjectId", paper.subjectId.ifBlank { paper.subjectName })
                            put("subjectName", paper.subjectName)
                            put("maxMarks", maxM)
                            put("passingMarks", paper.passingMarks)
                            put("obtainedMarks", obt)
                            put("isAbsent", isAbs)
                        })
                    }
                    onSaveReportCard(
                        ReportCardEntity(
                            id = AcademicLevels.newId("rc"),
                            studentId = st.id,
                            examTitle = "${paper.title} — ${paper.subjectName}",
                            termDate = paper.date,
                            scoresJson = arr.toString(),
                            totalMax = maxM,
                            totalObtained = obt,
                            percentage = pct,
                            grade = grade,
                            remarks = if (isAbs) "Absent" else "${if (passed) "Passed" else "Failed"} ($remarks)",
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    results += EmsPdfGenerator.TestResultPdfRow(
                        student = st,
                        obtainedMarks = obt,
                        passed = passed,
                        isAbsent = isAbs
                    )
                }
                if (paper.status != "Completed") {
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
                    text = "No students enrolled in ${paper.classLevel} ($pGrp) yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.bad
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(EmsRadius.sm))
                        .background(p.surfaceSubtle)
                        .padding(vertical = EmsSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AttStatCol("Appeared", "${appeared.size}/${enrolled.size}", p.text, Modifier.weight(1f))
                    AttStatCol("Passed", "$passCount", p.good, Modifier.weight(1f))
                    AttStatCol("Absent", "$absCount", p.bad, Modifier.weight(1f))
                    AttStatCol("Avg / Hi", "${avgPct.roundToInt()}% / $highest", p.accent, Modifier.weight(1f))
                }

                enrolled.forEachIndexed { idx, st ->
                    val isAbs = absentMap[st.id] == true
                    val curStr = scoreMap[st.id] ?: ""
                    val curNum = curStr.toIntOrNull() ?: 0
                    val passed = !isAbs && curStr.isNotBlank() && curNum >= paper.passingMarks
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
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
                                text = "Roll #${st.rollNo.ifBlank { "—" }}" + when {
                                    isAbs -> " · Absent"
                                    curStr.isNotBlank() -> if (passed) " · Pass" else " · Fail"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isAbs -> p.warn
                                    curStr.isBlank() -> p.muted
                                    passed -> p.good
                                    else -> p.bad
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(EmsRadius.sm))
                                .background(if (isAbs) p.warn else p.surfaceSubtle)
                                .border(EmsSize.borderThin, if (isAbs) p.warn else p.borderSubtle, RoundedCornerShape(EmsRadius.sm))
                                .clickable(role = Role.Checkbox) {
                                    val nextAbs = !isAbs
                                    absentMap[st.id] = nextAbs
                                    if (nextAbs) scoreMap[st.id] = "0"
                                }
                                .padding(horizontal = EmsSpacing.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "AB",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isAbs) p.accentInk else p.muted
                            )
                        }
                        OutlinedTextField(
                            value = if (isAbs) "0" else curStr,
                            enabled = !isAbs,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }
                                scoreMap[st.id] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, maxM).toString()
                                absentMap[st.id] = false
                            },
                            placeholder = { Text("0–$maxM", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = if (idx < enrolled.lastIndex) ImeAction.Next else ImeAction.Done
                            ),
                            modifier = Modifier.width(78.dp),
                            shape = RoundedCornerShape(EmsRadius.sm)
                        )
                    }
                    if (idx < enrolled.lastIndex) EmsDivider()
                }
            }
        }
    }

    if (confirmClearAtt) {
        EmsConfirmDialog(
            title = "Clear Day Attendance?",
            message = "Remove marked attendance on $attDate for $classLevel ($groupName)?",
            confirmLabel = "Clear Day",
            onDismiss = { confirmClearAtt = false },
            onConfirm = {
                onClearAttendanceForDate(attDate, matchingStudents.map { it.id })
                onShowMessage("Cleared attendance on $attDate.")
                confirmClearAtt = false
            }
        )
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

    deleteReportCandidate?.let { rc ->
        EmsConfirmDialog(
            title = "Delete Report Card?",
            message = "Delete \"${rc.examTitle}\" from saved results?",
            confirmLabel = "Delete",
            onDismiss = { deleteReportCandidate = null },
            onConfirm = {
                onDeleteReportCard(rc.id)
                onShowMessage("Report card deleted.")
                deleteReportCandidate = null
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

@Composable
private fun AttStatCol(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = EmsSpacing.xxs),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
