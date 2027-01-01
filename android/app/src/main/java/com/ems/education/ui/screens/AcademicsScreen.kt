package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.sp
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
    onShowMessage: (String) -> Unit,
    onNotifyIsland: (String?, String?) -> Unit = { _, _ -> }
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val today = remember { AcademicLevels.todayIso() }

    var system by remember { mutableStateOf(defaultSystem) }
    var classLevel by remember { mutableStateOf("All Classes") }
    var groupName by remember { mutableStateOf("All Streams") }
    val isAllClasses = classLevel == "All Classes"

    val classOptions = remember(system) { listOf("All Classes") + AcademicLevels.classesFor(system) }
    val groupOptions = remember(system, classLevel) {
        if (classLevel == "All Classes") listOf("All Streams")
        else AcademicLevels.groupsFor(system, classLevel)
    }

    val allClassOrder = remember {
        (AcademicLevels.pakClasses + AcademicLevels.cambridgeClasses)
            .withIndex()
            .associate { it.value to it.index }
    }

    val matchingSubjects = remember(subjects, system, classLevel, groupName) {
        if (classLevel == "All Classes") {
            subjects.sortedWith(
                compareBy<SubjectEntity> { allClassOrder[it.classLevel] ?: Int.MAX_VALUE }
                    .thenBy { it.classLevel }
                    .thenBy { it.name }
            )
        } else {
            subjects.filter {
                EducationSystem.fromString(it.system) == system &&
                    it.classLevel == classLevel &&
                    AcademicLevels.normalizeGroup(system, classLevel, it.groupName) == groupName
            }
        }
    }
    val matchingStudents = remember(students, system, classLevel, groupName) {
        if (classLevel == "All Classes") {
            students.sortedWith(
                compareBy<StudentEntity> { allClassOrder[it.classLevel] ?: Int.MAX_VALUE }
                    .thenBy { it.classLevel }
                    .thenBy { it.rollNo }
                    .thenBy { it.name }
            )
        } else {
            students.filter {
                EducationSystem.fromString(it.system) == system &&
                    it.classLevel == classLevel &&
                    AcademicLevels.normalizeGroup(system, classLevel, it.groupName) == groupName
            }
        }
    }

    // Papers state
    var paperAllClasses by remember { mutableStateOf(true) }
    var paperSearch by remember { mutableStateOf("") }
    var paperStatusFilter by remember { mutableStateOf("ALL") }
    var showPaperForm by remember { mutableStateOf(false) }
    var editingPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var marksEntryPaper by remember { mutableStateOf<ExamScheduleEntity?>(null) }
    var deletePaperCandidate by remember { mutableStateOf<ExamScheduleEntity?>(null) }

    // Subjects state
    var subjSearch by remember { mutableStateOf("") }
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
    var rcClassFilter by remember { mutableStateOf("All Classes") }
    var rcStudentSearch by remember { mutableStateOf("") }
    val rcClassOptions = remember(students) {
        val used = students.map { it.classLevel }.distinct()
        val ordered = (AcademicLevels.pakClasses + AcademicLevels.cambridgeClasses + used).distinct()
        listOf("All Classes") + ordered
    }
    val filteredRcStudents = remember(students, rcClassFilter, rcStudentSearch, allClassOrder) {
        val q = rcStudentSearch.trim()
        students.filter { s ->
            val clsOk = rcClassFilter == "All Classes" || s.classLevel == rcClassFilter
            val qOk = q.isEmpty() ||
                s.name.contains(q, true) ||
                s.rollNo.contains(q, true) ||
                s.classLevel.contains(q, true)
            clsOk && qOk
        }.sortedWith(
            compareBy<StudentEntity> { allClassOrder[it.classLevel] ?: Int.MAX_VALUE }
                .thenBy { it.rollNo }
                .thenBy { it.name }
        )
    }
    var selectedRcStuId by remember { mutableStateOf(students.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(students, filteredRcStudents) {
        val pool = if (filteredRcStudents.isNotEmpty()) filteredRcStudents else students
        if (selectedRcStuId.isBlank() || pool.none { it.id == selectedRcStuId }) {
            selectedRcStuId = pool.firstOrNull()?.id.orEmpty()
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

    val visibleSchedule = remember(schedule, paperAllClasses, isAllClasses, system, classLevel, groupName, paperSearch, paperStatusFilter) {
        val q = paperSearch.trim()
        schedule.filter { item ->
            val itemSys = EducationSystem.fromString(item.system)
            val scopeOk = paperAllClasses || isAllClasses || (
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
        else matchingStudents.filter {
            it.name.contains(q, true) ||
                it.rollNo.contains(q, true) ||
                it.classLevel.contains(q, true) ||
                it.groupName.contains(q, true)
        }
    }

    val visibleSubjects = remember(matchingSubjects, subjSearch) {
        val qSubj = subjSearch.trim()
        if (qSubj.isEmpty()) matchingSubjects
        else matchingSubjects.filter {
            it.name.contains(qSubj, true) ||
                it.classLevel.contains(qSubj, true) ||
                it.groupName.contains(qSubj, true)
        }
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
        if (isAllClasses) {
            val targets = students
                .map { s ->
                    val sSys = EducationSystem.fromString(s.system)
                    val sGrp = AcademicLevels.normalizeGroup(sSys, s.classLevel, s.groupName)
                    Triple(sSys, s.classLevel, sGrp)
                }
                .distinct()
                .ifEmpty {
                    listOf(
                        Triple(system, "9th", AcademicLevels.groupsFor(system, "9th").first()),
                        Triple(system, "10th", AcademicLevels.groupsFor(system, "10th").first())
                    )
                }
            val existingKeys = subjects.map {
                val sSys = EducationSystem.fromString(it.system)
                "${sSys.name}|${it.classLevel}|${AcademicLevels.normalizeGroup(sSys, it.classLevel, it.groupName)}|${it.name.trim().lowercase()}"
            }.toMutableSet()
            val toAdd = mutableListOf<SubjectEntity>()
            targets.forEach { (tSys, tCls, tGrp) ->
                AcademicLevels.defaultSubjectsFor(tSys, tCls, tGrp).forEach { tmpl ->
                    val key = "${tSys.name}|$tCls|$tGrp|${tmpl.name.trim().lowercase()}"
                    if (existingKeys.add(key)) {
                        toAdd += SubjectEntity(
                            id = AcademicLevels.newId("sub"),
                            name = tmpl.name,
                            system = tSys.name,
                            classLevel = tCls,
                            groupName = tGrp,
                            maxMarks = tmpl.maxMarks
                        )
                    }
                }
            }
            if (toAdd.isEmpty()) {
                onShowMessage("All subjects for enrolled classes are already added.")
            } else {
                onUpsertSubjectsBatch(toAdd)
                onShowMessage("Added ${toAdd.size} subject(s) across ${targets.size} class stream(s).")
            }
            return
        }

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

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
    ) {
        // Sub-Tab Switcher (scrollable so "Attendance" never clips on narrower screens)
        item {
            EmsSegmentedControl(
                options = listOf("Papers", "Attendance", "Reports", "Subjects"),
                selectedIndex = subTab.coerceIn(0, 3),
                onSelect = onChangeSubTab,
                scrollable = true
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
                        Text("Board & Stream", style = EmsType.Label, color = p.muted)
                        Text(
                            text = if (isAllClasses) "All Classes · Unified View" else system.label,
                            style = EmsType.Caption,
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
                            if (classLevel != "All Classes") {
                                val validClasses = AcademicLevels.classesFor(next)
                                if (classLevel !in validClasses) {
                                    classLevel = if ("9th" in validClasses) "9th" else validClasses.first()
                                }
                                val validGroups = AcademicLevels.groupsFor(next, classLevel)
                                if (groupName !in validGroups) groupName = validGroups.first()
                            } else {
                                groupName = "All Streams"
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                        EmsDropdownField(
                            label = "Class / Level",
                            selectedValue = classLevel,
                            options = classOptions,
                            onSelect = { cls ->
                                classLevel = cls
                                if (cls == "All Classes") {
                                    groupName = "All Streams"
                                    paperAllClasses = true
                                } else {
                                    val groups = AcademicLevels.groupsFor(system, cls)
                                    if (groupName !in groups) groupName = groups.first()
                                    paperAllClasses = false
                                }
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
                    val scopedList = remember(schedule, paperAllClasses, isAllClasses, system, classLevel, groupName) {
                        if (paperAllClasses || isAllClasses) schedule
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
                            options = listOf("All Classes (${schedule.size})", "This Class"),
                            selectedIndex = if (paperAllClasses || isAllClasses) 0 else 1,
                            onSelect = { idx ->
                                if (idx == 0) {
                                    paperAllClasses = true
                                } else {
                                    paperAllClasses = false
                                    if (classLevel == "All Classes") {
                                        val fallbackCls = if ("9th" in classOptions) "9th" else AcademicLevels.classesFor(system).first()
                                        classLevel = fallbackCls
                                        groupName = AcademicLevels.groupsFor(system, fallbackCls).first()
                                    }
                                }
                            }
                        )

                        EmsExpandingSearchHeader(
                            title = "Exam & Test Schedule",
                            subtitle = "${visibleSchedule.size} paper(s)",
                            query = paperSearch,
                            onQueryChange = { paperSearch = it },
                            placeholder = "Search subject, class, exam title, or syllabus"
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                            items(listOf("ALL") + PAPER_STATUSES) { st ->
                                val selected = paperStatusFilter == st
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        paperStatusFilter = st
                                    },
                                    shape = RoundedCornerShape(EmsRadius.sm),
                                    color = if (selected) p.accentContainer else p.surfaceSubtle,
                                    border = BorderStroke(EmsSize.borderThin, if (selected) p.accent else p.borderSubtle),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.chipHeight)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (st == "ALL") "All" else st,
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

                        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingPaper = null; showPaperForm = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                                shape = RoundedCornerShape(EmsRadius.md),
                                contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Paper", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                            if (visibleSchedule.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNotifyIsland("Building Date Sheet...", "Date Sheet PDF Ready")
                                        runCatching {
                                            val lbl = if (paperAllClasses || isAllClasses) "All Classes" else "$classLevel ($groupName)"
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
                                    Text("Date Sheet", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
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
                                    EmsStatusLabel(
                                        text = item.classLevel,
                                        color = p.accent
                                    )
                                    Text(
                                        text = item.examType,
                                        style = EmsType.Caption,
                                        color = p.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${itemSys.shortLabel} · $itemGrp",
                                    style = EmsType.Caption,
                                    color = p.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.subjectName,
                                    style = EmsType.CardHeading,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.title} · ${item.date} at ${item.time} (${item.duration})",
                                    style = EmsType.Secondary,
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
                                style = EmsType.Secondary,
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
                                    Text("Marks ($classStudentsCount)", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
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
                                    Text(if (item.status == "Completed") "Reopen" else "Complete", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { editingPaper = item; showPaperForm = true },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Edit", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                                }
                                TextButton(
                                    onClick = { deletePaperCandidate = item },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("Delete", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.bad)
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
                            .padding(vertical = EmsSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AttStatCol("Present", "$pDay", p.good, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Absent", "$aDay", p.bad, Modifier.weight(1f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Late", "$lDay", p.warn, Modifier.weight(0.85f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Unmarked", "$unDay", p.muted, Modifier.weight(1.25f))
                        Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                        AttStatCol("Rate", "$rateDay%", p.accent, Modifier.weight(0.9f))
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(monthTitle, style = EmsType.Title, color = p.text)
                                Text("Selected: $attDate", style = EmsType.Caption, color = p.accent)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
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
                                    style = EmsType.Caption,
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
                                        Spacer(Modifier.weight(1f).height(48.dp))
                                    } else {
                                        val iso = calMonth.atDay(day).toString()
                                        val sel = iso == attDate
                                        val summary = attendanceSummaryByDate[iso]
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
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
                                                style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (sel) p.accentInk else p.text
                                            )
                                            if (summary != null) {
                                                Text(
                                                    text = "${summary.first}P/${summary.second}A",
                                                    fontSize = 10.sp,
                                                    lineHeight = 11.sp,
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
                            title = if (isAllClasses) "No students enrolled" else "No students in $classLevel",
                            subtitle = if (isAllClasses) {
                                "Enroll students in any class to mark daily attendance."
                            } else {
                                "Students enrolled in $classLevel ($groupName) will appear here for daily attendance."
                            }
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
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSetAttendanceBatch(
                                                matchingStudents.map { stu ->
                                                    AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, "P")
                                                }
                                            )
                                            onShowMessage("Marked all ${matchingStudents.size} student(s) Present on $attDate.")
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.xs),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("All Present", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            val unmarked = matchingStudents.filter { it.id !in attendanceMapForDay }
                                            if (unmarked.isEmpty()) {
                                                onShowMessage("All students already marked for $attDate.")
                                            } else {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSetAttendanceBatch(
                                                    unmarked.map { stu ->
                                                        AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, "P")
                                                    }
                                                )
                                                onShowMessage("Marked ${unmarked.size} unmarked student(s) Present.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.xs),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("Unmarked → P", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { confirmClearAtt = true },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.xs),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Text("Clear Day", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.bad, maxLines = 1, softWrap = false)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNotifyIsland("Building Month PDF...", "Attendance PDF Ready")
                                            runCatching {
                                                val scopeLabel = if (isAllClasses) "All Classes" else "$classLevel ($groupName)"
                                                val pdf = EmsPdfGenerator.generateAttendanceReport(
                                                    context,
                                                    branding,
                                                    scopeLabel,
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
                                        shape = RoundedCornerShape(EmsRadius.xs),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Month PDF", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val absentees = matchingStudents.filter { attendanceMapForDay[it.id] == "A" }
                                                val lates = matchingStudents.filter { attendanceMapForDay[it.id] == "L" }
                                                val presentCount = matchingStudents.count { attendanceMapForDay[it.id] == "P" }
                                                val scopeLabel = if (isAllClasses) "All Classes" else "$classLevel ($groupName)"
                                                val msg = buildString {
                                                    append("*${branding.name.ifBlank { "EMS" }} — Attendance Summary*\n")
                                                    append("Class: *$scopeLabel* · $attDate\n")
                                                    append("Present: $presentCount | Absent: ${absentees.size} | Late: ${lates.size}\n")
                                                    if (absentees.isNotEmpty()) {
                                                        append("\n*Absent:*\n")
                                                        absentees.forEach {
                                                            val clsTag = if (isAllClasses) " [${it.classLevel}]" else ""
                                                            append("• ${it.name}$clsTag (Roll #${it.rollNo.ifBlank { "—" }})\n")
                                                        }
                                                    }
                                                    if (lates.isNotEmpty()) {
                                                        append("\n*Late:*\n")
                                                        lates.forEach {
                                                            val clsTag = if (isAllClasses) " [${it.classLevel}]" else ""
                                                            append("• ${it.name}$clsTag (Roll #${it.rollNo.ifBlank { "—" }})\n")
                                                        }
                                                    }
                                                }
                                                val url = "https://wa.me/?text=${Uri.encode(msg)}"
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                onShowMessage("Could not open share app.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                                        shape = RoundedCornerShape(EmsRadius.xs),
                                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share Attendance", modifier = Modifier.size(EmsSize.iconSm))
                                    }
                                }
                            }

                            EmsExpandingSearchHeader(
                                title = "Students List",
                                subtitle = "${filteredAttendanceStudents.size} student(s)",
                                query = attSearch,
                                onQueryChange = { attSearch = it },
                                placeholder = "Search student by name, roll #, or class"
                            )
                        }
                    }

                    items(filteredAttendanceStudents, key = { it.id }) { stu ->
                        val status = attendanceMapForDay[stu.id]
                        val stuSys = EducationSystem.fromString(stu.system)
                        val stuGrp = AcademicLevels.normalizeGroup(stuSys, stu.classLevel, stu.groupName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.md, specularPhase = specularPhase)
                                .padding(EmsSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsAvatar(name = stu.name, imagePath = stu.photoPath, size = EmsSize.avatarSm)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                                ) {
                                    Text(
                                        text = stu.name,
                                        style = EmsType.CardHeading,
                                        color = p.text,
                                        textAlign = TextAlign.Start,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    EmsStatusLabel(text = stu.classLevel, color = p.accent)
                                }
                                Text(
                                    text = "Roll #${stu.rollNo.ifBlank { "—" }} · $stuGrp",
                                    style = EmsType.Secondary,
                                    color = p.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("P", "A", "L").forEach { code ->
                                    val selected = status == code
                                    val activeColor = when (code) {
                                        "P" -> p.good
                                        "A" -> p.bad
                                        else -> p.warn
                                    }
                                    EmsSquashToggleChip(
                                        label = code,
                                        selected = selected,
                                        activeColor = activeColor,
                                        onClick = {
                                            onSetAttendance(AttendanceEntity("${attDate}_${stu.id}", attDate, stu.id, code))
                                        }
                                    )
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
                                    style = EmsType.SectionHeading,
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
                                        Text("Auto-Fill", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                    }
                                }
                            }

                            EmsDropdownField(
                                label = "Class Filter",
                                selectedValue = rcClassFilter,
                                options = rcClassOptions,
                                onSelect = { rcClassFilter = it }
                            )

                            EmsExpandingSearchHeader(
                                title = "Select Student",
                                subtitle = "${filteredRcStudents.size} student(s)",
                                query = rcStudentSearch,
                                onQueryChange = { rcStudentSearch = it },
                                placeholder = "Search student by name, roll #, or class"
                            )

                            if (filteredRcStudents.isEmpty()) {
                                Text(
                                    text = "No students match \"$rcStudentSearch\".",
                                    style = EmsType.Secondary,
                                    color = p.muted
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 216.dp)
                                        .clip(RoundedCornerShape(EmsRadius.md))
                                        .background(p.surfaceSubtle)
                                        .border(EmsSize.borderThin, p.borderSubtle, RoundedCornerShape(EmsRadius.md))
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    filteredRcStudents.forEachIndexed { idx, s ->
                                        val selected = st?.id == s.id
                                        val sSys = EducationSystem.fromString(s.system)
                                        val sGrp = AcademicLevels.normalizeGroup(sSys, s.classLevel, s.groupName)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (selected) p.accentContainer else Color.Transparent)
                                                .clickable(role = Role.RadioButton) {
                                                    if (selectedRcStuId != s.id) {
                                                        rcLoadedRows = null
                                                        rcLoadedStudentId = null
                                                        selectedRcStuId = s.id
                                                    }
                                                }
                                                .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                                        ) {
                                            EmsAvatar(name = s.name, imagePath = s.photoPath, size = 32.dp)
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = s.name,
                                                    style = EmsType.Secondary.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (selected) p.accent else p.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Roll #${s.rollNo.ifBlank { "—" }} · $sGrp",
                                                    style = EmsType.Caption,
                                                    color = p.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            EmsStatusLabel(
                                                text = s.classLevel,
                                                color = if (selected) p.accent else p.muted
                                            )
                                        }
                                        if (idx < filteredRcStudents.lastIndex) EmsDivider()
                                    }
                                }
                            }

                            if (st != null) {
                                val stSys = EducationSystem.fromString(st.system)
                                Text(
                                    text = "${stSys.shortLabel} · ${st.classLevel} (${st.groupName}) · Roll #${st.rollNo.ifBlank { "—" }}",
                                    style = EmsType.Secondary,
                                    color = p.muted
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                                EmsTextField(
                                    value = rcExamTitle,
                                    onValueChange = { rcExamTitle = it },
                                    label = "Exam Title",
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    )
                                )
                                EmsTextField(
                                    value = rcTermDate,
                                    onValueChange = { rcTermDate = it },
                                    label = "Result Date",
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                            }

                            if (rcActiveRows.isEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                    Text(
                                        text = "Add subjects for ${st?.classLevel ?: "this class"} in the Subjects tab first.",
                                        style = EmsType.Secondary,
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
                                        Text("Open Subjects Manager", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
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
                                                style = EmsType.CardHeading,
                                                color = p.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Max ${sub.maxMarks} · Pass ${sub.passingMarks} · " +
                                                    if (isAbs) "AB" else "${"%.0f".format(subPct)}% ($subGrade)",
                                                style = EmsType.Caption,
                                                color = if (isFail) p.bad else p.good
                                            )
                                        }
                                        EmsSquashToggleChip(
                                            label = "AB",
                                            selected = isAbs,
                                            activeColor = p.bad,
                                            onClick = {
                                                val nextAbs = !isAbs
                                                rcAbsentMap[sub.subjectId] = nextAbs
                                                if (nextAbs) rcScoreMap[sub.subjectId] = "0"
                                            }
                                        )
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
                                    Text("Total: $totalObt / $totalMax", style = EmsType.CardHeading, color = p.text)
                                    Text(
                                        text = "${"%.1f".format(pct)}% ($grade)",
                                        style = EmsType.CardHeading,
                                        color = if (anyFailed) p.warn else p.accent
                                    )
                                }

                                EmsHoldToConfirmButton(
                                    label = "Hold to Finalize & Share PDF",
                                    destructive = false,
                                    onConfirmed = {
                                        val targetStu = st ?: return@EmsHoldToConfirmButton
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
                                        onShowMessage("Report card finalized for ${targetStu.name}.")
                                        onNotifyIsland("Building Report Card...", "Report Card Finalized")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, targetStu, card, attendance)
                                            EmsPdfGenerator.sharePdf(context, pdf, "${targetStu.name} Report Card")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (reportCards.isNotEmpty()) {
                    val qHist = rcStudentSearch.trim()
                    val filteredHistory = reportCards.filter { rc ->
                        val arrLen = runCatching { JSONArray(rc.scoresJson).length() }.getOrDefault(0)
                        val typeOk = when (rcHistoryFilter) {
                            "report" -> arrLen > 1
                            "test" -> arrLen <= 1
                            else -> true
                        }
                        val stMatch = students.firstOrNull { it.id == rc.studentId }
                        val classOk = rcClassFilter == "All Classes" || stMatch?.classLevel == rcClassFilter
                        val searchOk = qHist.isEmpty() || (stMatch != null && (
                            stMatch.name.contains(qHist, true) ||
                                stMatch.rollNo.contains(qHist, true) ||
                                stMatch.classLevel.contains(qHist, true) ||
                                rc.examTitle.contains(qHist, true)
                            ))
                        typeOk && classOk && searchOk
                    }.sortedByDescending { it.createdAt }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.lg)
                                .padding(EmsSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsSectionHeader(title = "Saved Results & Report Cards", trailing = "${filteredHistory.size}")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                                items(listOf("all" to "All", "report" to "Report Cards", "test" to "Test Results")) { (id, lbl) ->
                                    val selected = rcHistoryFilter == id
                                    Surface(
                                        onClick = { rcHistoryFilter = id },
                                        shape = RoundedCornerShape(EmsRadius.sm),
                                        color = if (selected) p.accentContainer else p.surfaceSubtle,
                                        border = BorderStroke(EmsSize.borderThin, if (selected) p.accent else p.borderSubtle),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                                    ) {
                                        Text(
                                            text = "${st.name} — ${rc.examTitle}",
                                            style = EmsType.CardHeading,
                                            color = p.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        EmsStatusLabel(text = st.classLevel, color = p.accent)
                                    }
                                    Text(
                                        text = "${rc.termDate} · ${rc.totalObtained}/${rc.totalMax} (${"%.1f".format(rc.percentage)}%) · Grade ${rc.grade}",
                                        style = EmsType.Secondary,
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
                                    Text("Edit", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                                }
                                TextButton(
                                    onClick = {
                                        onNotifyIsland("Building Report Card...", "Report Card PDF Ready")
                                        runCatching {
                                            val pdf = EmsPdfGenerator.generateReportCard(context, branding, st, rc, attendance)
                                            EmsPdfGenerator.openPdfPreview(context, pdf)
                                        }.onFailure {
                                            onShowMessage("Could not open Report Card PDF.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Text("PDF", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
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
                    Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingSubject = null; showAddSubj = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                                shape = RoundedCornerShape(EmsRadius.md),
                                contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(EmsSpacing.xxs))
                                Text("Add Subject", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { loadBoardSubjects() },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = EmsSize.buttonHeight),
                                shape = RoundedCornerShape(EmsRadius.md),
                                contentPadding = PaddingValues(horizontal = EmsSpacing.sm)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(EmsSpacing.xxs))
                                Text(
                                    text = if (isAllClasses) "Load All (${visibleSubjects.size})" else "Load ${system.shortLabel}",
                                    style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (matchingSubjects.isNotEmpty()) {
                            EmsExpandingSearchHeader(
                                title = "Configured Subjects",
                                subtitle = "${visibleSubjects.size} subject(s)",
                                query = subjSearch,
                                onQueryChange = { subjSearch = it },
                                placeholder = "Search subject, class, or stream"
                            )
                        }
                    }
                }
                if (visibleSubjects.isEmpty()) {
                    item {
                        EmsEmptyState(
                            icon = Icons.Rounded.MenuBook,
                            title = if (matchingSubjects.isEmpty()) "No subjects configured" else "No matching subjects",
                            subtitle = if (isAllClasses) {
                                "Tap \"Load All\" to populate board subjects for your enrolled classes, or add subjects manually."
                            } else {
                                "Tap \"Load Board Subjects\" to populate standard ${system.shortLabel} subjects for $classLevel ($groupName), or add them manually."
                            },
                            actionLabel = if (matchingSubjects.isEmpty()) "Load Board Subjects" else null,
                            onAction = if (matchingSubjects.isEmpty()) { { loadBoardSubjects() } } else null,
                            secondaryAction = true
                        )
                    }
                } else {
                    items(visibleSubjects, key = { it.id }) { sub ->
                        val passMarks = (sub.maxMarks * 0.4).roundToInt()
                        val subSys = EducationSystem.fromString(sub.system)
                        val subGrp = AcademicLevels.normalizeGroup(subSys, sub.classLevel, sub.groupName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .crystalGlass(p, EmsRadius.md)
                                .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                                ) {
                                    Text(
                                        text = sub.name,
                                        style = EmsType.CardHeading,
                                        color = p.text,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    EmsStatusLabel(text = sub.classLevel, color = p.accent)
                                }
                                Text(
                                    text = "${subSys.shortLabel} · $subGrp · Max ${sub.maxMarks} (Pass $passMarks)",
                                    style = EmsType.Secondary,
                                    color = p.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { editingSubject = sub; showAddSubj = true },
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) { Text("Edit", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold)) }
                            TextButton(
                                onClick = { deleteSubjectCandidate = sub },
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) { Text("Delete", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.bad) }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Subject Dialog
    if (showAddSubj) {
        val editing = editingSubject
        val initialDlgSys = editing?.let { EducationSystem.fromString(it.system) } ?: system
        val initialDlgClasses = AcademicLevels.classesFor(initialDlgSys)
        val initialDlgClass = when {
            editing != null -> editing.classLevel
            !isAllClasses && classLevel in initialDlgClasses -> classLevel
            "9th" in initialDlgClasses -> "9th"
            else -> initialDlgClasses.first()
        }
        val initialDlgGroup = editing?.let { AcademicLevels.normalizeGroup(initialDlgSys, initialDlgClass, it.groupName) }
            ?: AcademicLevels.normalizeGroup(initialDlgSys, initialDlgClass, groupName)

        var dlgSystem by remember(editing) { mutableStateOf(initialDlgSys) }
        var dlgClass by remember(editing) { mutableStateOf(initialDlgClass) }
        var dlgGroup by remember(editing) { mutableStateOf(initialDlgGroup) }
        var sName by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var maxM by remember(editing) { mutableStateOf(editing?.maxMarks?.toString() ?: "100") }
        var attemptedSubmit by remember(editing) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editing == null) "Add Subject" else "Edit Subject",
            subtitle = "${dlgSystem.shortLabel} · $dlgClass ($dlgGroup)",
            confirmLabel = "Save",
            onDismiss = { showAddSubj = false },
            onConfirm = {
                attemptedSubmit = true
                if (sName.isBlank()) return@EmsFormDialog
                onUpsertSubject(
                    SubjectEntity(
                        id = editing?.id ?: AcademicLevels.newId("sub"),
                        name = sName.trim(),
                        system = dlgSystem.name,
                        classLevel = dlgClass,
                        groupName = dlgGroup,
                        maxMarks = (maxM.toIntOrNull() ?: 100).coerceAtLeast(1)
                    )
                )
                onShowMessage(if (editing == null) "Subject added." else "Subject updated.")
                showAddSubj = false
            }
        ) {
            if (isAllClasses || editing != null) {
                EmsSegmentedControl(
                    options = listOf("Punjab", "Federal", "Cambridge"),
                    selectedIndex = EducationSystem.entries.indexOf(dlgSystem).coerceAtLeast(0),
                    onSelect = { idx ->
                        val next = EducationSystem.entries[idx]
                        dlgSystem = next
                        val validClasses = AcademicLevels.classesFor(next)
                        if (dlgClass !in validClasses) {
                            dlgClass = if ("9th" in validClasses) "9th" else validClasses.first()
                        }
                        dlgGroup = AcademicLevels.normalizeGroup(next, dlgClass, dlgGroup)
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs), modifier = Modifier.fillMaxWidth()) {
                    EmsDropdownField(
                        label = "Class",
                        selectedValue = dlgClass,
                        options = AcademicLevels.classesFor(dlgSystem),
                        onSelect = { cls ->
                            dlgClass = cls
                            dlgGroup = AcademicLevels.normalizeGroup(dlgSystem, cls, dlgGroup)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EmsDropdownField(
                        label = "Stream",
                        selectedValue = dlgGroup,
                        options = AcademicLevels.groupsFor(dlgSystem, dlgClass),
                        onSelect = { dlgGroup = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
        val initialPaperSys = editing?.let { EducationSystem.fromString(it.system) } ?: system
        val initialPaperClasses = AcademicLevels.classesFor(initialPaperSys)
        val initialPaperClass = when {
            editing != null -> editing.classLevel
            !isAllClasses && classLevel in initialPaperClasses -> classLevel
            "9th" in initialPaperClasses -> "9th"
            else -> initialPaperClasses.first()
        }
        val initialPaperGroup = editing?.let { AcademicLevels.normalizeGroup(initialPaperSys, initialPaperClass, it.groupName) }
            ?: AcademicLevels.normalizeGroup(initialPaperSys, initialPaperClass, groupName)

        var dlgPaperSys by remember(editing) { mutableStateOf(initialPaperSys) }
        var dlgPaperClass by remember(editing) { mutableStateOf(initialPaperClass) }
        var dlgPaperGroup by remember(editing) { mutableStateOf(initialPaperGroup) }

        val dlgSubjects = remember(subjects, dlgPaperSys, dlgPaperClass, dlgPaperGroup) {
            subjects.filter {
                EducationSystem.fromString(it.system) == dlgPaperSys &&
                    it.classLevel == dlgPaperClass &&
                    AcademicLevels.normalizeGroup(dlgPaperSys, dlgPaperClass, it.groupName) == dlgPaperGroup
            }
        }

        var examType by remember(editing) { mutableStateOf(editing?.examType ?: "Monthly Test") }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "Monthly Test") }
        var subjectId by remember(editing) { mutableStateOf(editing?.subjectId ?: dlgSubjects.firstOrNull()?.id.orEmpty()) }
        var subjectName by remember(editing) { mutableStateOf(editing?.subjectName ?: dlgSubjects.firstOrNull()?.name.orEmpty()) }
        var date by remember(editing) { mutableStateOf(editing?.date ?: today) }
        var time by remember(editing) { mutableStateOf(editing?.time ?: "09:00 AM") }
        var duration by remember(editing) { mutableStateOf(editing?.duration ?: "2 Hours") }
        var room by remember(editing) { mutableStateOf(editing?.room ?: "") }
        var totalMarks by remember(editing) {
            mutableStateOf((editing?.totalMarks ?: dlgSubjects.firstOrNull()?.maxMarks ?: 100).toString())
        }
        var passingMarks by remember(editing) {
            val m = editing?.totalMarks ?: dlgSubjects.firstOrNull()?.maxMarks ?: 100
            mutableStateOf((editing?.passingMarks ?: (m * 0.4).roundToInt()).toString())
        }
        var syllabus by remember(editing) { mutableStateOf(editing?.syllabus ?: "") }
        var status by remember(editing) { mutableStateOf(editing?.status ?: "Scheduled") }
        var attemptedSubmit by remember(editing) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editing == null) "Schedule Paper" else "Edit Paper",
            subtitle = "${dlgPaperSys.shortLabel} · $dlgPaperClass ($dlgPaperGroup)",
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
                        system = dlgPaperSys.name,
                        classLevel = dlgPaperClass,
                        groupName = dlgPaperGroup,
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
            if (isAllClasses || paperAllClasses || editing != null) {
                EmsSegmentedControl(
                    options = listOf("Punjab", "Federal", "Cambridge"),
                    selectedIndex = EducationSystem.entries.indexOf(dlgPaperSys).coerceAtLeast(0),
                    onSelect = { idx ->
                        val next = EducationSystem.entries[idx]
                        dlgPaperSys = next
                        val validClasses = AcademicLevels.classesFor(next)
                        if (dlgPaperClass !in validClasses) {
                            dlgPaperClass = if ("9th" in validClasses) "9th" else validClasses.first()
                        }
                        dlgPaperGroup = AcademicLevels.normalizeGroup(next, dlgPaperClass, dlgPaperGroup)
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    EmsDropdownField(
                        label = "Class",
                        selectedValue = dlgPaperClass,
                        options = AcademicLevels.classesFor(dlgPaperSys),
                        onSelect = { cls ->
                            dlgPaperClass = cls
                            dlgPaperGroup = AcademicLevels.normalizeGroup(dlgPaperSys, cls, dlgPaperGroup)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EmsDropdownField(
                        label = "Stream",
                        selectedValue = dlgPaperGroup,
                        options = AcademicLevels.groupsFor(dlgPaperSys, dlgPaperClass),
                        onSelect = { dlgPaperGroup = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text("Category", style = EmsType.Label, color = p.muted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                items(AcademicLevels.examTypes) { type ->
                    val selected = examType == type
                    Surface(
                        onClick = {
                            examType = type
                            if (editing == null && (title.isBlank() || title in AcademicLevels.examTypes)) {
                                title = type
                            }
                        },
                        shape = RoundedCornerShape(EmsRadius.sm),
                        color = if (selected) p.accentContainer else p.surfaceSubtle,
                        border = BorderStroke(EmsSize.borderThin, if (selected) p.accent else p.borderSubtle),
                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.chipHeight)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type,
                                style = EmsType.Label.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                color = if (selected) p.accent else p.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (dlgSubjects.isNotEmpty()) {
                Text("Select Subject", style = EmsType.Label, color = p.muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)) {
                    items(dlgSubjects, key = { it.id }) { sub ->
                        val selected = subjectId == sub.id || subjectName == sub.name
                        Surface(
                            onClick = {
                                subjectId = sub.id
                                subjectName = sub.name
                                totalMarks = sub.maxMarks.toString()
                                passingMarks = (sub.maxMarks * 0.4).roundToInt().toString()
                            },
                            shape = RoundedCornerShape(EmsRadius.sm),
                            color = if (selected) p.accentContainer else p.surfaceSubtle,
                            border = BorderStroke(EmsSize.borderThin, if (selected) p.accent else p.borderSubtle),
                            modifier = Modifier.defaultMinSize(minHeight = EmsSize.chipHeight)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${sub.name} (${sub.maxMarks})",
                                    style = EmsType.Label.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) p.accent else p.muted,
                                    maxLines = 1
                                )
                            }
                        }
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
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                EmsTextField(value = date, onValueChange = { date = it }, label = "Date", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                EmsTextField(value = time, onValueChange = { time = it }, label = "Time", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                EmsTextField(value = duration, onValueChange = { duration = it }, label = "Duration", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                EmsTextField(value = room, onValueChange = { room = it }, label = "Room / Hall", modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm), modifier = Modifier.fillMaxWidth()) {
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
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
            )
            Text("Status", style = EmsType.Label, color = p.muted)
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
                onNotifyIsland("Building Result Sheet...", "Result PDF Ready")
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
                    style = EmsType.Body,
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
                                style = EmsType.CardHeading,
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
                                style = EmsType.Caption,
                                color = when {
                                    isAbs -> p.warn
                                    curStr.isBlank() -> p.muted
                                    passed -> p.good
                                    else -> p.bad
                                }
                            )
                        }
                        EmsSquashToggleChip(
                            label = "AB",
                            selected = isAbs,
                            activeColor = p.warn,
                            onClick = {
                                val nextAbs = !isAbs
                                absentMap[st.id] = nextAbs
                                if (nextAbs) scoreMap[st.id] = "0"
                            }
                        )
                        OutlinedTextField(
                            value = if (isAbs) "0" else curStr,
                            enabled = !isAbs,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }
                                scoreMap[st.id] = if (digits.isEmpty()) "" else digits.toInt().coerceIn(0, maxM).toString()
                                absentMap[st.id] = false
                            },
                            placeholder = { Text("0–$maxM", style = EmsType.Caption) },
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
            message = "Hold below to remove marked attendance on $attDate for ${if (isAllClasses) "All Classes" else "$classLevel ($groupName)"}?",
            confirmLabel = "Clear Day",
            destructive = true,
            requireHold = true,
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
            message = "Hold below to remove ${paper.subjectName} (${paper.title}) from the schedule.",
            confirmLabel = "Delete Paper",
            destructive = true,
            requireHold = true,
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
            message = "Hold below to remove ${sub.name} from ${sub.classLevel} (${sub.groupName}).",
            confirmLabel = "Delete Subject",
            destructive = true,
            requireHold = true,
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
            message = "Hold below to delete \"${rc.examTitle}\" from saved results.",
            confirmLabel = "Delete Result",
            destructive = true,
            requireHold = true,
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
        Text(label, style = EmsType.Label, color = p.muted, maxLines = 1)
        Text(value, style = EmsType.Title, color = color, maxLines = 1)
    }
}

@Composable
private fun AttStatCol(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = EmsType.Caption,
            color = p.muted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = EmsType.CardHeading,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
