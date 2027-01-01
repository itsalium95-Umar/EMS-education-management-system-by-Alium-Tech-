package com.ems.education.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ems.education.model.*
import com.ems.education.pdf.EmsPdfGenerator
import com.ems.education.ui.components.EmsDivider
import com.ems.education.ui.components.EmsSearchField
import com.ems.education.ui.theme.*
import org.json.JSONArray
import kotlin.math.roundToInt

private enum class MasterSheetTab(val label: String) {
    OVERVIEW("Overview"),
    STUDENTS("Students"),
    ATTENDANCE("Attendance"),
    FEES("Fees & Accounts"),
    RESULTS("Results / Reports"),
    STAFF("Staff & Payroll")
}

private data class SheetColumn(
    val title: String,
    val width: Dp,
    val pdfWeight: Float,
    val align: TextAlign = TextAlign.Start
)

private data class SheetCell(
    val text: String,
    val color: Color? = null,
    val bold: Boolean = false
)

private data class SheetRow(
    val key: String,
    val pinnedPrimary: String,
    val pinnedSecondary: String = "",
    val cells: List<SheetCell>,
    val isSummary: Boolean = false
)

@Composable
fun MasterSheetScreen(
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    fees: List<FeePaymentEntity>,
    payroll: List<PayrollEntity>,
    attendance: List<AttendanceEntity>,
    reportCards: List<ReportCardEntity>,
    branding: InstituteBranding,
    onClose: () -> Unit,
    onShowMessage: (String) -> Unit,
    onNotifyIsland: (String?, String?) -> Unit = { _, _ -> }
) {
    BackHandler { onClose() }

    val p = LocalGlassPalette.current
    val context = LocalContext.current
    val today = remember { AcademicLevels.todayIso() }
    val currentMonth = remember { AcademicLevels.currentMonthIso() }

    var activeTab by remember { mutableStateOf(MasterSheetTab.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("All Classes") }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    var showClassMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }

    val horizontalScrollState = rememberScrollState()
    LaunchedEffect(activeTab) {
        horizontalScrollState.scrollTo(0)
    }

    val classFilterOptions = remember(students) {
        val base = AcademicLevels.pakClasses + AcademicLevels.cambridgeClasses
        val extra = students.map { it.classLevel.trim() }.filter { it.isNotBlank() && it !in base }.distinct()
        listOf("All Classes") + base + extra
    }

    val monthFilterOptions = remember(fees, payroll, currentMonth) {
        val months = (fees.map { it.month } + payroll.map { it.month } + currentMonth)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedDescending()
        months
    }

    val studentMap = remember(students) { students.associateBy { it.id } }

    val classFilteredStudents = remember(students, selectedClass) {
        if (selectedClass == "All Classes") students
        else students.filter { it.classLevel == selectedClass }
    }

    val filteredStudents = remember(classFilteredStudents, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) classFilteredStudents
        else classFilteredStudents.filter { s ->
            s.name.contains(q, true) ||
                s.rollNo.contains(q, true) ||
                s.guardianName.contains(q, true) ||
                s.guardianPhone.contains(q, true) ||
                s.address.contains(q, true) ||
                s.classLevel.contains(q, true) ||
                s.groupName.contains(q, true)
        }
    }

    val allAttendanceDates = remember(attendance, today) {
        val dates = attendance.map { it.date }.filter { it.isNotBlank() }.distinct().sorted()
        if (dates.isEmpty()) listOf(today) else dates
    }

    val filteredAttendanceLookup = remember(attendance) {
        attendance.associateBy { "${it.studentId}__${it.date}" }
    }

    val filteredReportCards = remember(reportCards, studentMap, selectedClass, searchQuery) {
        val q = searchQuery.trim()
        reportCards.filter { rc ->
            val stu = studentMap[rc.studentId] ?: return@filter false
            val classOk = selectedClass == "All Classes" || stu.classLevel == selectedClass
            val searchOk = q.isEmpty() ||
                stu.name.contains(q, true) ||
                stu.rollNo.contains(q, true) ||
                stu.classLevel.contains(q, true) ||
                rc.examTitle.contains(q, true) ||
                rc.grade.contains(q, true) ||
                rc.scoresJson.contains(q, true)
            classOk && searchOk
        }.sortedByDescending { it.createdAt }
    }

    val filteredStaff = remember(staff, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) staff
        else staff.filter { st ->
            st.name.contains(q, true) ||
                st.designation.contains(q, true) ||
                st.subject.contains(q, true) ||
                st.phone.contains(q, true)
        }
    }

    // Build table schema & rows per tab
    val sheetData = remember(
        activeTab,
        filteredStudents,
        classFilteredStudents,
        allAttendanceDates,
        filteredAttendanceLookup,
        attendance,
        fees,
        selectedMonth,
        filteredReportCards,
        filteredStaff,
        payroll,
        studentMap,
        selectedClass,
        searchQuery,
        today,
        p
    ) {
        buildSheetModel(
            tab = activeTab,
            students = filteredStudents,
            allClassStudents = classFilteredStudents,
            attendanceDates = allAttendanceDates,
            attendanceLookup = filteredAttendanceLookup,
            allAttendance = attendance,
            fees = fees,
            selectedMonth = selectedMonth,
            reportCards = filteredReportCards,
            staff = filteredStaff,
            allStaff = staff,
            payroll = payroll,
            studentMap = studentMap,
            selectedClass = selectedClass,
            searchQuery = searchQuery,
            today = today,
            p = p
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Spreadsheet Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.glassStrong)
                    .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(EmsSize.avatarSm)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Settings",
                        tint = p.text
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Master Institute Sheet",
                        style = EmsType.CardHeading,
                        color = p.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${branding.name.ifBlank { "EMS" }} · Excel Grid View",
                        style = EmsType.Caption,
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    Button(
                        onClick = { showExportMenu = true },
                        shape = RoundedCornerShape(EmsRadius.sm),
                        contentPadding = PaddingValues(horizontal = EmsSpacing.sm),
                        modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(EmsSize.iconSm)
                        )
                        Spacer(Modifier.width(EmsSpacing.xxs))
                        Text("Export PDF", style = EmsType.Label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Export Current Sheet", style = EmsType.Body.copy(fontWeight = FontWeight.SemiBold), color = p.text)
                                    Text("A4 Landscape PDF (${activeTab.label})", style = EmsType.Secondary, color = p.muted)
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null) },
                            onClick = {
                                showExportMenu = false
                                onNotifyIsland("Exporting ${activeTab.label} PDF...", "Sheet PDF Exported")
                                runCatching {
                                    val sections = buildPdfSectionsForTab(
                                        tab = activeTab,
                                        students = filteredStudents,
                                        allClassStudents = classFilteredStudents,
                                        attendanceDates = allAttendanceDates,
                                        attendanceLookup = filteredAttendanceLookup,
                                        allAttendance = attendance,
                                        fees = fees,
                                        selectedMonth = selectedMonth,
                                        reportCards = filteredReportCards,
                                        staff = filteredStaff,
                                        allStaff = staff,
                                        payroll = payroll,
                                        studentMap = studentMap,
                                        selectedClass = selectedClass,
                                        today = today
                                    )
                                    val pdf = EmsPdfGenerator.generateLandscapeReport(
                                        context = context,
                                        branding = branding,
                                        reportTitle = "MASTER SHEET — ${activeTab.label.uppercase()}",
                                        reportSubtitle = "Scope: $selectedClass | Month: $selectedMonth",
                                        sections = sections,
                                        fileNamePrefix = "EMS_Sheet_${activeTab.name}"
                                    )
                                    onShowMessage("Exported ${activeTab.label} Landscape PDF.")
                                    EmsPdfGenerator.openPdfPreview(context, pdf)
                                }.onFailure {
                                    onShowMessage("Could not export Landscape PDF: ${it.message}")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Export Complete Institute Report", style = EmsType.Body.copy(fontWeight = FontWeight.SemiBold), color = p.text)
                                    Text("Multi-page A4 Landscape (All 6 Sheets)", style = EmsType.Secondary, color = p.muted)
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            onClick = {
                                showExportMenu = false
                                onNotifyIsland("Exporting Complete Report...", "Institute PDF Exported")
                                runCatching {
                                    val allSections = MasterSheetTab.entries.flatMap { tab ->
                                        buildPdfSectionsForTab(
                                            tab = tab,
                                            students = filteredStudents,
                                            allClassStudents = classFilteredStudents,
                                            attendanceDates = allAttendanceDates,
                                            attendanceLookup = filteredAttendanceLookup,
                                            allAttendance = attendance,
                                            fees = fees,
                                            selectedMonth = selectedMonth,
                                            reportCards = filteredReportCards,
                                            staff = filteredStaff,
                                            allStaff = staff,
                                            payroll = payroll,
                                            studentMap = studentMap,
                                            selectedClass = selectedClass,
                                            today = today
                                        )
                                    }
                                    val pdf = EmsPdfGenerator.generateLandscapeReport(
                                        context = context,
                                        branding = branding,
                                        reportTitle = "COMPLETE INSTITUTE REPORT",
                                        reportSubtitle = "Scope: $selectedClass | Month: $selectedMonth | All Modules",
                                        sections = allSections,
                                        fileNamePrefix = "EMS_Complete_Institute_Report"
                                    )
                                    onShowMessage("Exported Complete Institute Report PDF.")
                                    EmsPdfGenerator.openPdfPreview(context, pdf)
                                }.onFailure {
                                    onShowMessage("Could not export Complete Report PDF: ${it.message}")
                                }
                            }
                        )
                    }
                }
            }

            EmsDivider()

            // Sheet Tabs Strip (Excel Workbook Tabs at Top)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.glass),
                contentPadding = PaddingValues(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
            ) {
                items(MasterSheetTab.entries) { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(RoundedCornerShape(EmsRadius.sm))
                            .background(if (selected) p.accent else p.surfaceSubtle)
                            .border(
                                width = EmsSize.borderThin,
                                color = if (selected) p.accent else p.borderSubtle,
                                shape = RoundedCornerShape(EmsRadius.sm)
                            )
                            .clickable(role = Role.Tab) { activeTab = tab }
                            .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xxs),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = EmsType.Label.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) p.accentInk else p.text,
                            maxLines = 1
                        )
                    }
                }
            }

            EmsDivider()

            // Search & Class / Month Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmsSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search name, roll #, phone, class, subject",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Class Filter Dropdown Chip
                    Box {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = EmsSize.chipHeight)
                                .clickable(role = Role.Button) { showClassMenu = true },
                            shape = RoundedCornerShape(EmsRadius.sm),
                            color = if (selectedClass != "All Classes") p.accentContainer else p.surfaceSubtle,
                            border = BorderStroke(
                                EmsSize.borderThin,
                                if (selectedClass != "All Classes") p.accent else p.borderSubtle
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = if (selectedClass != "All Classes") p.accent else p.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = selectedClass,
                                    style = EmsType.Label,
                                    color = p.text,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = p.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showClassMenu,
                            onDismissRequest = { showClassMenu = false }
                        ) {
                            classFilterOptions.forEach { cls ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = cls,
                                            fontWeight = if (cls == selectedClass) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedClass = cls
                                        showClassMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Month Selector (especially helpful for Fees & Staff Payroll tabs)
                    if (activeTab == MasterSheetTab.FEES || activeTab == MasterSheetTab.STAFF || activeTab == MasterSheetTab.OVERVIEW) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = EmsSize.chipHeight)
                                    .clickable(role = Role.Button) { showMonthMenu = true },
                                shape = RoundedCornerShape(EmsRadius.sm),
                                color = p.surfaceSubtle,
                                border = BorderStroke(EmsSize.borderThin, p.borderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xxs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = p.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = selectedMonth,
                                        style = EmsType.Label,
                                        color = p.text,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = p.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showMonthMenu,
                                onDismissRequest = { showMonthMenu = false }
                            ) {
                                monthFilterOptions.forEach { m ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = m,
                                                style = EmsType.Body.copy(
                                                    fontWeight = if (m == selectedMonth) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                        },
                                        onClick = {
                                            selectedMonth = m
                                            showMonthMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        text = "${sheetData.rows.size} row(s)",
                        style = EmsType.Caption,
                        color = p.muted
                    )
                }
            }

            // Excel-Style Spreadsheet Grid (Pinned Header Row + Pinned First Column + Synced Horizontal Scroll)
            val pinnedColWidth = 152.dp
            val headerHeight = 44.dp
            val rowHeight = 56.dp

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = EmsSpacing.md)
                    .clip(RoundedCornerShape(EmsRadius.md))
                    .border(EmsSize.borderThin, p.border, RoundedCornerShape(EmsRadius.md))
                    .background(p.glass)
            ) {
                // Pinned Top Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight)
                        .background(p.surfaceSubtle)
                ) {
                    // Frozen Top-Left Header Cell
                    Box(
                        modifier = Modifier
                            .width(pinnedColWidth)
                            .fillMaxHeight()
                            .background(p.glassStrong)
                            .padding(horizontal = EmsSpacing.sm),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = sheetData.pinnedTitle,
                            style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                            color = p.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Frozen Column Right Border
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .fillMaxHeight()
                            .background(p.border)
                    )
                    // Scrollable Header Columns
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        sheetData.columns.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .width(col.width)
                                    .fillMaxHeight()
                                    .padding(horizontal = EmsSpacing.sm),
                                contentAlignment = if (col.align == TextAlign.End) Alignment.CenterEnd
                                    else if (col.align == TextAlign.Center) Alignment.Center
                                    else Alignment.CenterStart
                            ) {
                                Text(
                                    text = col.title,
                                    style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                                    color = p.text,
                                    textAlign = col.align,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(EmsSize.borderThin)
                                    .fillMaxHeight()
                                    .background(p.borderSubtle)
                            )
                        }
                        Spacer(Modifier.width(EmsSpacing.md))
                    }
                }

                HorizontalDivider(thickness = 1.5.dp, color = p.border)

                if (sheetData.rows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(EmsSpacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No records match the selected class or search filter.",
                            style = EmsType.Body,
                            color = p.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(sheetData.rows, key = { idx, item -> "${item.key}_$idx" }) { idx, row ->
                            val rowBg = when {
                                row.isSummary -> p.accentContainer
                                idx % 2 == 1 -> p.surfaceSubtle.copy(alpha = 0.38f)
                                else -> Color.Transparent
                            }
                            val pinnedBg = when {
                                row.isSummary -> p.accentContainer
                                idx % 2 == 1 -> p.glassStrong
                                else -> p.glass
                            }
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(rowHeight)
                                        .background(rowBg)
                                ) {
                                    // Pinned First Column Cell (Name / Roll No)
                                    Column(
                                        modifier = Modifier
                                            .width(pinnedColWidth)
                                            .fillMaxHeight()
                                            .background(pinnedBg)
                                            .padding(horizontal = EmsSpacing.sm),
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = row.pinnedPrimary,
                                            style = EmsType.Secondary.copy(
                                                fontWeight = if (row.isSummary) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (row.isSummary) p.accent else p.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.pinnedSecondary.isNotBlank()) {
                                            Text(
                                                text = row.pinnedSecondary,
                                                style = EmsType.Caption,
                                                color = p.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.5.dp)
                                            .fillMaxHeight()
                                            .background(p.border)
                                    )
                                    // Horizontally Scrollable Row Cells
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .horizontalScroll(horizontalScrollState)
                                    ) {
                                        sheetData.columns.forEachIndexed { colIdx, col ->
                                            val cell = row.cells.getOrNull(colIdx) ?: SheetCell("")
                                            Box(
                                                modifier = Modifier
                                                    .width(col.width)
                                                    .fillMaxHeight()
                                                    .padding(horizontal = EmsSpacing.sm),
                                                contentAlignment = if (col.align == TextAlign.End) Alignment.CenterEnd
                                                    else if (col.align == TextAlign.Center) Alignment.Center
                                                    else Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = cell.text,
                                                    style = EmsType.Secondary.copy(
                                                        fontWeight = if (cell.bold || row.isSummary) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = cell.color ?: p.text,
                                                    textAlign = col.align,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(EmsSize.borderThin)
                                                    .fillMaxHeight()
                                                    .background(p.borderSubtle)
                                            )
                                        }
                                        Spacer(Modifier.width(EmsSpacing.md))
                                    }
                                }
                                HorizontalDivider(thickness = EmsSize.borderThin, color = p.borderSubtle)
                            }
                        }
                    }
                }
            }

            // Bottom Sheet Status Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sheetData.footerSummary,
                    style = EmsType.Caption,
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Swipe grid →",
                    style = EmsType.Caption,
                    color = p.accent
                )
            }
        }
    }
}

private data class SheetModel(
    val pinnedTitle: String,
    val columns: List<SheetColumn>,
    val rows: List<SheetRow>,
    val footerSummary: String
)

private fun buildSheetModel(
    tab: MasterSheetTab,
    students: List<StudentEntity>,
    allClassStudents: List<StudentEntity>,
    attendanceDates: List<String>,
    attendanceLookup: Map<String, AttendanceEntity>,
    allAttendance: List<AttendanceEntity>,
    fees: List<FeePaymentEntity>,
    selectedMonth: String,
    reportCards: List<ReportCardEntity>,
    staff: List<StaffEntity>,
    allStaff: List<StaffEntity>,
    payroll: List<PayrollEntity>,
    studentMap: Map<String, StudentEntity>,
    selectedClass: String,
    searchQuery: String,
    today: String,
    p: LiquidGlassPalette
): SheetModel {
    return when (tab) {
        MasterSheetTab.OVERVIEW -> {
            val cols = listOf(
                SheetColumn("Category", 120.dp, 1.3f),
                SheetColumn("Count / Students", 120.dp, 1.1f, TextAlign.End),
                SheetColumn("Collected / Paid", 130.dp, 1.3f, TextAlign.End),
                SheetColumn("Pending / Due", 130.dp, 1.3f, TextAlign.End),
                SheetColumn("Notes / Rate", 160.dp, 1.6f)
            )
            val scopedIds = allClassStudents.map { it.id }.toSet()
            val expectedFee = allClassStudents.sumOf { it.monthlyFee }
            val collectedFee = fees.filter { it.month == selectedMonth && it.studentId in scopedIds }.sumOf { it.amount }
            val pendingFee = (expectedFee - collectedFee).coerceAtLeast(0L)
            val classGroups = allClassStudents.map { "${it.classLevel} (${it.groupName})" }.distinct().size
            val totalSalary = allStaff.sumOf { it.monthlySalary }
            val paidSalary = payroll.filter { it.month == selectedMonth && it.status == "Paid" }.sumOf { it.amount }
            val pendingSalary = (totalSalary - paidSalary).coerceAtLeast(0L)
            val todayAtt = allAttendance.filter { it.date == today && it.studentId in scopedIds }
            val todayP = todayAtt.count { it.status == "P" || it.status == "L" }
            val todayRate = if (allClassStudents.isNotEmpty() && todayAtt.isNotEmpty()) {
                ((todayP * 100.0) / allClassStudents.size).roundToInt()
            } else 0

            val rows = mutableListOf<SheetRow>()
            rows += SheetRow(
                key = "ov_students",
                pinnedPrimary = "Total Students",
                pinnedSecondary = selectedClass,
                cells = listOf(
                    SheetCell("Enrollment"),
                    SheetCell("${allClassStudents.size}", bold = true),
                    SheetCell("$classGroups classes/streams"),
                    SheetCell("—"),
                    SheetCell("Today Att: $todayRate% ($todayP/${allClassStudents.size})")
                )
            )
            rows += SheetRow(
                key = "ov_fees",
                pinnedPrimary = "Fees ($selectedMonth)",
                pinnedSecondary = "Accounts",
                cells = listOf(
                    SheetCell("Monthly Fees"),
                    SheetCell("Rs $expectedFee"),
                    SheetCell("Rs $collectedFee", color = p.good, bold = true),
                    SheetCell("Rs $pendingFee", color = if (pendingFee > 0) p.bad else p.good, bold = true),
                    SheetCell(if (expectedFee > 0) "${((collectedFee * 100.0) / expectedFee).roundToInt()}% collected" else "No fee set")
                )
            )
            rows += SheetRow(
                key = "ov_staff",
                pinnedPrimary = "Staff & Payroll",
                pinnedSecondary = selectedMonth,
                cells = listOf(
                    SheetCell("HR & Salary"),
                    SheetCell("${allStaff.size} staff", bold = true),
                    SheetCell("Rs $paidSalary", color = p.good, bold = true),
                    SheetCell("Rs $pendingSalary", color = if (pendingSalary > 0) p.warn else p.good, bold = true),
                    SheetCell("Total Payroll: Rs $totalSalary")
                )
            )

            // Class-wise breakdown rows
            val groupedByClass = allClassStudents.groupBy { it.classLevel }
            groupedByClass.forEach { (cls, clsStudents) ->
                val clsIds = clsStudents.map { it.id }.toSet()
                val clsExp = clsStudents.sumOf { it.monthlyFee }
                val clsPaid = fees.filter { it.month == selectedMonth && it.studentId in clsIds }.sumOf { it.amount }
                val clsPend = (clsExp - clsPaid).coerceAtLeast(0L)
                val clsAtt = allAttendance.filter { it.studentId in clsIds }
                val clsRate = if (clsAtt.isNotEmpty()) {
                    val pCnt = clsAtt.count { it.status == "P" }
                    val lCnt = clsAtt.count { it.status == "L" }
                    (((pCnt + lCnt * 0.5) / clsAtt.size) * 100.0).roundToInt()
                } else 0
                rows += SheetRow(
                    key = "ov_cls_$cls",
                    pinnedPrimary = cls,
                    pinnedSecondary = "Class Summary",
                    cells = listOf(
                        SheetCell("Class Breakdown"),
                        SheetCell("${clsStudents.size} student(s)"),
                        SheetCell("Rs $clsPaid", color = p.good),
                        SheetCell("Rs $clsPend", color = if (clsPend > 0) p.warn else p.good),
                        SheetCell("Avg Att: $clsRate%")
                    )
                )
            }

            val q = searchQuery.trim()
            val finalRows = if (q.isEmpty()) rows else rows.filter {
                it.pinnedPrimary.contains(q, true) || it.cells.any { c -> c.text.contains(q, true) }
            }

            SheetModel(
                pinnedTitle = "Metric / Class",
                columns = cols,
                rows = finalRows,
                footerSummary = "Students: ${allClassStudents.size} · Collected: Rs $collectedFee · Pending: Rs $pendingFee"
            )
        }

        MasterSheetTab.STUDENTS -> {
            val cols = listOf(
                SheetColumn("Roll No", 86.dp, 0.8f),
                SheetColumn("Father / Guardian", 145.dp, 1.4f),
                SheetColumn("Class", 110.dp, 1.0f),
                SheetColumn("Stream / Group", 150.dp, 1.4f),
                SheetColumn("Board", 105.dp, 1.0f),
                SheetColumn("Phone", 125.dp, 1.2f),
                SheetColumn("Address", 190.dp, 1.8f),
                SheetColumn("Monthly Fee", 100.dp, 1.0f, TextAlign.End)
            )
            val rows = students.map { s ->
                SheetRow(
                    key = s.id,
                    pinnedPrimary = s.name,
                    pinnedSecondary = "Roll #${s.rollNo.ifBlank { "—" }}",
                    cells = listOf(
                        SheetCell(s.rollNo.ifBlank { "—" }),
                        SheetCell(s.guardianName.ifBlank { "—" }),
                        SheetCell(s.classLevel),
                        SheetCell(s.groupName),
                        SheetCell(EducationSystem.fromString(s.system).shortLabel),
                        SheetCell(s.guardianPhone.ifBlank { "—" }),
                        SheetCell(s.address.ifBlank { "—" }),
                        SheetCell("Rs ${s.monthlyFee}", bold = true)
                    )
                )
            }
            SheetModel(
                pinnedTitle = "Name / Roll #",
                columns = cols,
                rows = rows,
                footerSummary = "Showing ${rows.size} student(s)"
            )
        }

        MasterSheetTab.ATTENDANCE -> {
            val cols = listOf(
                SheetColumn("P", 48.dp, 0.5f, TextAlign.Center),
                SheetColumn("A", 48.dp, 0.5f, TextAlign.Center),
                SheetColumn("L", 48.dp, 0.5f, TextAlign.Center),
                SheetColumn("Rate %", 68.dp, 0.7f, TextAlign.End)
            ) + attendanceDates.map { d ->
                val shortLabel = if (d.length >= 10) d.substring(5) else d
                SheetColumn(shortLabel, 64.dp, 0.65f, TextAlign.Center)
            }

            val rows = students.map { s ->
                val stuLogs = attendanceDates.mapNotNull { d -> attendanceLookup["${s.id}__$d"] }
                val pCnt = stuLogs.count { it.status == "P" }
                val aCnt = stuLogs.count { it.status == "A" }
                val lCnt = stuLogs.count { it.status == "L" }
                val rate = if (stuLogs.isNotEmpty()) (((pCnt + lCnt * 0.5) / stuLogs.size) * 100.0).roundToInt() else 0

                val dateCells = attendanceDates.map { d ->
                    val status = attendanceLookup["${s.id}__$d"]?.status ?: "—"
                    val color = when (status) {
                        "P" -> p.good
                        "A" -> p.bad
                        "L" -> p.warn
                        else -> p.muted
                    }
                    SheetCell(status, color = color, bold = status != "—")
                }

                SheetRow(
                    key = s.id,
                    pinnedPrimary = s.name,
                    pinnedSecondary = "#${s.rollNo.ifBlank { "—" }} · ${s.classLevel}",
                    cells = listOf(
                        SheetCell("$pCnt", color = p.good, bold = true),
                        SheetCell("$aCnt", color = p.bad, bold = true),
                        SheetCell("$lCnt", color = p.warn, bold = true),
                        SheetCell(if (stuLogs.isNotEmpty()) "$rate%" else "—", color = if (rate >= 75) p.good else p.bad)
                    ) + dateCells
                )
            }
            SheetModel(
                pinnedTitle = "Student / Roll #",
                columns = cols,
                rows = rows,
                footerSummary = "${rows.size} student(s) · ${attendanceDates.size} date column(s)"
            )
        }

        MasterSheetTab.FEES -> {
            val cols = listOf(
                SheetColumn("Class", 110.dp, 1.0f),
                SheetColumn("Month", 86.dp, 0.9f),
                SheetColumn("Total Fee", 105.dp, 1.0f, TextAlign.End),
                SheetColumn("Paid", 105.dp, 1.0f, TextAlign.End),
                SheetColumn("Pending", 105.dp, 1.0f, TextAlign.End),
                SheetColumn("Status", 86.dp, 0.8f, TextAlign.Center),
                SheetColumn("Last Paid", 100.dp, 1.0f),
                SheetColumn("Method", 95.dp, 0.9f)
            )
            var sumTotal = 0L
            var sumPaid = 0L
            var sumPending = 0L

            val rows = students.map { s ->
                val monthPays = fees.filter { it.studentId == s.id && it.month == selectedMonth }
                val paidAmt = monthPays.sumOf { it.amount }
                val totalFee = s.monthlyFee
                val pending = (totalFee - paidAmt).coerceAtLeast(0L)
                val lastPay = monthPays.maxByOrNull { it.createdAt }
                val (statusText, statusColor) = when {
                    totalFee == 0L -> "Exempt" to p.muted
                    pending == 0L -> "Paid" to p.good
                    paidAmt > 0L -> "Partial" to p.warn
                    else -> "Pending" to p.bad
                }
                sumTotal += totalFee
                sumPaid += paidAmt
                sumPending += pending

                SheetRow(
                    key = s.id,
                    pinnedPrimary = s.name,
                    pinnedSecondary = "Roll #${s.rollNo.ifBlank { "—" }}",
                    cells = listOf(
                        SheetCell(s.classLevel),
                        SheetCell(selectedMonth),
                        SheetCell("Rs $totalFee"),
                        SheetCell("Rs $paidAmt", color = p.good, bold = paidAmt > 0),
                        SheetCell("Rs $pending", color = if (pending > 0) p.bad else p.good, bold = pending > 0),
                        SheetCell(statusText, color = statusColor, bold = true),
                        SheetCell(lastPay?.paidDate?.ifBlank { "—" } ?: "—"),
                        SheetCell(lastPay?.method?.ifBlank { "—" } ?: "—")
                    )
                )
            } + if (students.isNotEmpty()) {
                listOf(
                    SheetRow(
                        key = "fees_total_row",
                        pinnedPrimary = "TOTAL (${students.size})",
                        pinnedSecondary = selectedMonth,
                        isSummary = true,
                        cells = listOf(
                            SheetCell("All Filtered"),
                            SheetCell(selectedMonth),
                            SheetCell("Rs $sumTotal", bold = true),
                            SheetCell("Rs $sumPaid", color = p.good, bold = true),
                            SheetCell("Rs $sumPending", color = if (sumPending > 0) p.bad else p.good, bold = true),
                            SheetCell(if (sumTotal > 0) "${((sumPaid * 100.0) / sumTotal).roundToInt()}%" else "—"),
                            SheetCell("—"),
                            SheetCell("—")
                        )
                    )
                )
            } else emptyList()

            SheetModel(
                pinnedTitle = "Student / Roll #",
                columns = cols,
                rows = rows,
                footerSummary = "Month $selectedMonth · Expected: Rs $sumTotal · Paid: Rs $sumPaid · Pending: Rs $sumPending"
            )
        }

        MasterSheetTab.RESULTS -> {
            val cols = listOf(
                SheetColumn("Class", 110.dp, 1.0f),
                SheetColumn("Exam Title", 150.dp, 1.4f),
                SheetColumn("Date", 96.dp, 0.9f),
                SheetColumn("Subject Marks", 240.dp, 2.4f),
                SheetColumn("Score", 96.dp, 0.9f, TextAlign.End),
                SheetColumn("%", 72.dp, 0.7f, TextAlign.End),
                SheetColumn("Grade", 68.dp, 0.65f, TextAlign.Center),
                SheetColumn("Remarks", 160.dp, 1.4f)
            )
            val rows = reportCards.mapNotNull { rc ->
                val stu = studentMap[rc.studentId] ?: return@mapNotNull null
                val subjectSummary = formatScoresSummary(rc.scoresJson)
                val gradeColor = when (rc.grade) {
                    "A+", "A", "B" -> p.good
                    "C", "D" -> p.accent
                    "AB", "E" -> p.warn
                    else -> p.bad
                }
                SheetRow(
                    key = rc.id,
                    pinnedPrimary = stu.name,
                    pinnedSecondary = "Roll #${stu.rollNo.ifBlank { "—" }}",
                    cells = listOf(
                        SheetCell(stu.classLevel),
                        SheetCell(rc.examTitle),
                        SheetCell(rc.termDate),
                        SheetCell(subjectSummary),
                        SheetCell("${rc.totalObtained} / ${rc.totalMax}", bold = true),
                        SheetCell("${"%.1f".format(rc.percentage)}%"),
                        SheetCell(rc.grade, color = gradeColor, bold = true),
                        SheetCell(rc.remarks.ifBlank { "—" })
                    )
                )
            }
            val avgPct = if (reportCards.isNotEmpty()) reportCards.sumOf { it.percentage } / reportCards.size else 0.0
            SheetModel(
                pinnedTitle = "Student / Roll #",
                columns = cols,
                rows = rows,
                footerSummary = "${rows.size} result record(s) · Average: ${"%.1f".format(avgPct)}%"
            )
        }

        MasterSheetTab.STAFF -> {
            val cols = listOf(
                SheetColumn("Designation", 140.dp, 1.3f),
                SheetColumn("Subject / Dept", 140.dp, 1.3f),
                SheetColumn("Phone", 120.dp, 1.1f),
                SheetColumn("Salary", 105.dp, 1.0f, TextAlign.End),
                SheetColumn("Month", 86.dp, 0.85f),
                SheetColumn("Payment Status", 110.dp, 1.0f, TextAlign.Center),
                SheetColumn("Paid Date", 100.dp, 0.95f)
            )
            var sumSalary = 0L
            var sumPaid = 0L

            val rows = staff.map { member ->
                val pay = payroll.firstOrNull { it.staffId == member.id && it.month == selectedMonth }
                val isPaid = pay?.status == "Paid"
                sumSalary += member.monthlySalary
                if (isPaid) sumPaid += pay?.amount ?: member.monthlySalary

                SheetRow(
                    key = member.id,
                    pinnedPrimary = member.name,
                    pinnedSecondary = member.designation.ifBlank { "Staff" },
                    cells = listOf(
                        SheetCell(member.designation.ifBlank { "—" }),
                        SheetCell(member.subject.ifBlank { "—" }),
                        SheetCell(member.phone.ifBlank { "—" }),
                        SheetCell("Rs ${member.monthlySalary}", bold = true),
                        SheetCell(selectedMonth),
                        SheetCell(
                            if (isPaid) "Paid" else "Pending",
                            color = if (isPaid) p.good else p.warn,
                            bold = true
                        ),
                        SheetCell(pay?.paidDate?.ifBlank { "—" } ?: "—")
                    )
                )
            } + if (staff.isNotEmpty()) {
                val pendingSal = (sumSalary - sumPaid).coerceAtLeast(0L)
                listOf(
                    SheetRow(
                        key = "staff_total_row",
                        pinnedPrimary = "TOTAL (${staff.size})",
                        pinnedSecondary = selectedMonth,
                        isSummary = true,
                        cells = listOf(
                            SheetCell("All Staff"),
                            SheetCell("Payroll Summary"),
                            SheetCell("—"),
                            SheetCell("Rs $sumSalary", bold = true),
                            SheetCell(selectedMonth),
                            SheetCell("Paid Rs $sumPaid", color = p.good, bold = true),
                            SheetCell("Due Rs $pendingSal", color = if (pendingSal > 0) p.warn else p.good)
                        )
                    )
                )
            } else emptyList()

            SheetModel(
                pinnedTitle = "Staff Name",
                columns = cols,
                rows = rows,
                footerSummary = "${staff.size} staff · Total Salary: Rs $sumSalary · Paid ($selectedMonth): Rs $sumPaid"
            )
        }
    }
}

private fun formatScoresSummary(scoresJson: String): String {
    val arr = runCatching { JSONArray(scoresJson) }.getOrNull() ?: return "—"
    if (arr.length() == 0) return "—"
    val parts = mutableListOf<String>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val name = obj.optString("subjectName", "Sub").take(14)
        val max = obj.optInt("maxMarks", 100)
        val obt = obj.optInt("obtainedMarks", 0)
        val isAbs = obj.optBoolean("isAbsent", false)
        parts += if (isAbs) "$name: AB" else "$name: $obt/$max"
    }
    return parts.joinToString(", ").ifBlank { "—" }
}

private fun buildPdfSectionsForTab(
    tab: MasterSheetTab,
    students: List<StudentEntity>,
    allClassStudents: List<StudentEntity>,
    attendanceDates: List<String>,
    attendanceLookup: Map<String, AttendanceEntity>,
    allAttendance: List<AttendanceEntity>,
    fees: List<FeePaymentEntity>,
    selectedMonth: String,
    reportCards: List<ReportCardEntity>,
    staff: List<StaffEntity>,
    allStaff: List<StaffEntity>,
    payroll: List<PayrollEntity>,
    studentMap: Map<String, StudentEntity>,
    selectedClass: String,
    today: String
): List<EmsPdfGenerator.PdfTableSection> {
    return when (tab) {
        MasterSheetTab.OVERVIEW -> {
            val scopedIds = allClassStudents.map { it.id }.toSet()
            val expectedFee = allClassStudents.sumOf { it.monthlyFee }
            val collectedFee = fees.filter { it.month == selectedMonth && it.studentId in scopedIds }.sumOf { it.amount }
            val pendingFee = (expectedFee - collectedFee).coerceAtLeast(0L)
            val totalSalary = allStaff.sumOf { it.monthlySalary }
            val paidSalary = payroll.filter { it.month == selectedMonth && it.status == "Paid" }.sumOf { it.amount }
            val pendingSalary = (totalSalary - paidSalary).coerceAtLeast(0L)
            val todayAtt = allAttendance.filter { it.date == today && it.studentId in scopedIds }
            val todayP = todayAtt.count { it.status == "P" || it.status == "L" }
            val todayRate = if (allClassStudents.isNotEmpty() && todayAtt.isNotEmpty()) {
                ((todayP * 100.0) / allClassStudents.size).roundToInt()
            } else 0

            val rows = mutableListOf(
                listOf("Total Students ($selectedClass)", "Enrollment", "${allClassStudents.size}", "$todayP present today", "—", "Attendance Rate: $todayRate%"),
                listOf("Monthly Fees ($selectedMonth)", "Accounts", "Rs $expectedFee", "Rs $collectedFee", "Rs $pendingFee", if (expectedFee > 0) "${((collectedFee * 100.0) / expectedFee).roundToInt()}% collected" else "—"),
                listOf("Staff & Payroll ($selectedMonth)", "HR", "${allStaff.size} staff", "Rs $paidSalary", "Rs $pendingSalary", "Total Payroll: Rs $totalSalary")
            )
            allClassStudents.groupBy { it.classLevel }.forEach { (cls, clsStudents) ->
                val clsIds = clsStudents.map { it.id }.toSet()
                val clsExp = clsStudents.sumOf { it.monthlyFee }
                val clsPaid = fees.filter { it.month == selectedMonth && it.studentId in clsIds }.sumOf { it.amount }
                val clsPend = (clsExp - clsPaid).coerceAtLeast(0L)
                val clsAtt = allAttendance.filter { it.studentId in clsIds }
                val clsRate = if (clsAtt.isNotEmpty()) {
                    val pCnt = clsAtt.count { it.status == "P" }
                    val lCnt = clsAtt.count { it.status == "L" }
                    (((pCnt + lCnt * 0.5) / clsAtt.size) * 100.0).roundToInt()
                } else 0
                rows += listOf("Class $cls", "Breakdown", "${clsStudents.size} stu", "Rs $clsPaid", "Rs $clsPend", "Avg Att: $clsRate%")
            }

            listOf(
                EmsPdfGenerator.PdfTableSection(
                    title = "1. Overview & Summary",
                    subtitle = "Class Filter: $selectedClass | Month: $selectedMonth",
                    columns = listOf(
                        EmsPdfGenerator.PdfTableColumn("Metric / Class", 2.0f),
                        EmsPdfGenerator.PdfTableColumn("Category", 1.1f),
                        EmsPdfGenerator.PdfTableColumn("Total / Count", 1.1f, true),
                        EmsPdfGenerator.PdfTableColumn("Collected / Paid", 1.2f, true),
                        EmsPdfGenerator.PdfTableColumn("Pending", 1.2f, true),
                        EmsPdfGenerator.PdfTableColumn("Notes / Rate", 1.6f)
                    ),
                    rows = rows
                )
            )
        }

        MasterSheetTab.STUDENTS -> listOf(
            EmsPdfGenerator.PdfTableSection(
                title = "Students Directory",
                subtitle = "${students.size} student(s) · $selectedClass",
                columns = listOf(
                    EmsPdfGenerator.PdfTableColumn("Roll #", 0.7f),
                    EmsPdfGenerator.PdfTableColumn("Student Name", 1.6f),
                    EmsPdfGenerator.PdfTableColumn("Father / Guardian", 1.5f),
                    EmsPdfGenerator.PdfTableColumn("Class & Stream", 1.6f),
                    EmsPdfGenerator.PdfTableColumn("Phone", 1.2f),
                    EmsPdfGenerator.PdfTableColumn("Address", 2.0f),
                    EmsPdfGenerator.PdfTableColumn("Fee", 0.8f, true)
                ),
                rows = students.map { s ->
                    listOf(
                        s.rollNo.ifBlank { "-" },
                        s.name,
                        s.guardianName.ifBlank { "-" },
                        "${s.classLevel} (${s.groupName})",
                        s.guardianPhone.ifBlank { "-" },
                        s.address.ifBlank { "-" },
                        "Rs ${s.monthlyFee}"
                    )
                }
            )
        )

        MasterSheetTab.ATTENDANCE -> {
            // Chunk date columns in groups of 10 so A4 Landscape remains crisp and readable
            val dateChunks = attendanceDates.chunked(10)
            dateChunks.mapIndexed { chunkIdx, chunk ->
                val partSuffix = if (dateChunks.size > 1) " (Dates ${chunkIdx + 1}/${dateChunks.size})" else ""
                val cols = listOf(
                    EmsPdfGenerator.PdfTableColumn("Roll #", 0.7f),
                    EmsPdfGenerator.PdfTableColumn("Student Name", 1.8f),
                    EmsPdfGenerator.PdfTableColumn("P", 0.45f, true),
                    EmsPdfGenerator.PdfTableColumn("A", 0.45f, true),
                    EmsPdfGenerator.PdfTableColumn("L", 0.45f, true),
                    EmsPdfGenerator.PdfTableColumn("Rate", 0.65f, true)
                ) + chunk.map { d ->
                    EmsPdfGenerator.PdfTableColumn(if (d.length >= 10) d.substring(5) else d, 0.55f, true)
                }
                val rows = students.map { s ->
                    val stuLogs = attendanceDates.mapNotNull { d -> attendanceLookup["${s.id}__$d"] }
                    val pCnt = stuLogs.count { it.status == "P" }
                    val aCnt = stuLogs.count { it.status == "A" }
                    val lCnt = stuLogs.count { it.status == "L" }
                    val rate = if (stuLogs.isNotEmpty()) (((pCnt + lCnt * 0.5) / stuLogs.size) * 100.0).roundToInt() else 0
                    listOf(
                        s.rollNo.ifBlank { "-" },
                        s.name,
                        "$pCnt",
                        "$aCnt",
                        "$lCnt",
                        if (stuLogs.isNotEmpty()) "$rate%" else "-"
                    ) + chunk.map { d -> attendanceLookup["${s.id}__$d"]?.status ?: "-" }
                }
                EmsPdfGenerator.PdfTableSection(
                    title = "Attendance Grid$partSuffix",
                    subtitle = "${students.size} student(s) · $selectedClass",
                    columns = cols,
                    rows = rows
                )
            }
        }

        MasterSheetTab.FEES -> {
            var sumTotal = 0L
            var sumPaid = 0L
            var sumPending = 0L
            val rows = students.map { s ->
                val monthPays = fees.filter { it.studentId == s.id && it.month == selectedMonth }
                val paidAmt = monthPays.sumOf { it.amount }
                val totalFee = s.monthlyFee
                val pending = (totalFee - paidAmt).coerceAtLeast(0L)
                val lastPay = monthPays.maxByOrNull { it.createdAt }
                val status = when {
                    totalFee == 0L -> "Exempt"
                    pending == 0L -> "Paid"
                    paidAmt > 0L -> "Partial"
                    else -> "Pending"
                }
                sumTotal += totalFee
                sumPaid += paidAmt
                sumPending += pending
                listOf(
                    s.rollNo.ifBlank { "-" },
                    s.name,
                    s.classLevel,
                    selectedMonth,
                    "Rs $totalFee",
                    "Rs $paidAmt",
                    "Rs $pending",
                    status,
                    lastPay?.method ?: "-"
                )
            } + if (students.isNotEmpty()) {
                listOf(
                    listOf("", "TOTAL (${students.size})", selectedClass, selectedMonth, "Rs $sumTotal", "Rs $sumPaid", "Rs $sumPending", "", "")
                )
            } else emptyList()

            listOf(
                EmsPdfGenerator.PdfTableSection(
                    title = "Fees & Accounts Ledger ($selectedMonth)",
                    subtitle = "Expected: Rs $sumTotal | Paid: Rs $sumPaid | Pending: Rs $sumPending",
                    columns = listOf(
                        EmsPdfGenerator.PdfTableColumn("Roll #", 0.7f),
                        EmsPdfGenerator.PdfTableColumn("Student Name", 1.7f),
                        EmsPdfGenerator.PdfTableColumn("Class", 1.0f),
                        EmsPdfGenerator.PdfTableColumn("Month", 0.85f),
                        EmsPdfGenerator.PdfTableColumn("Total Fee", 1.0f, true),
                        EmsPdfGenerator.PdfTableColumn("Paid", 1.0f, true),
                        EmsPdfGenerator.PdfTableColumn("Pending", 1.0f, true),
                        EmsPdfGenerator.PdfTableColumn("Status", 0.85f, true),
                        EmsPdfGenerator.PdfTableColumn("Method", 0.9f)
                    ),
                    rows = rows
                )
            )
        }

        MasterSheetTab.RESULTS -> listOf(
            EmsPdfGenerator.PdfTableSection(
                title = "Results & Report Cards",
                subtitle = "${reportCards.size} record(s) · $selectedClass",
                columns = listOf(
                    EmsPdfGenerator.PdfTableColumn("Student Name", 1.5f),
                    EmsPdfGenerator.PdfTableColumn("Class", 0.9f),
                    EmsPdfGenerator.PdfTableColumn("Exam Title", 1.4f),
                    EmsPdfGenerator.PdfTableColumn("Subject Marks", 2.8f),
                    EmsPdfGenerator.PdfTableColumn("Score", 0.9f, true),
                    EmsPdfGenerator.PdfTableColumn("%", 0.65f, true),
                    EmsPdfGenerator.PdfTableColumn("Grade", 0.6f, true)
                ),
                rows = reportCards.mapNotNull { rc ->
                    val stu = studentMap[rc.studentId] ?: return@mapNotNull null
                    listOf(
                        "${stu.name} (#${stu.rollNo.ifBlank { "-" }})",
                        stu.classLevel,
                        rc.examTitle,
                        formatScoresSummary(rc.scoresJson),
                        "${rc.totalObtained}/${rc.totalMax}",
                        "${"%.1f".format(rc.percentage)}%",
                        rc.grade
                    )
                }
            )
        )

        MasterSheetTab.STAFF -> {
            var sumSal = 0L
            var sumPaid = 0L
            val rows = staff.map { member ->
                val pay = payroll.firstOrNull { it.staffId == member.id && it.month == selectedMonth }
                val isPaid = pay?.status == "Paid"
                sumSal += member.monthlySalary
                if (isPaid) sumPaid += pay?.amount ?: member.monthlySalary
                listOf(
                    member.name,
                    member.designation.ifBlank { "-" },
                    member.subject.ifBlank { "-" },
                    member.phone.ifBlank { "-" },
                    "Rs ${member.monthlySalary}",
                    selectedMonth,
                    if (isPaid) "Paid" else "Pending",
                    pay?.paidDate?.ifBlank { "-" } ?: "-"
                )
            } + if (staff.isNotEmpty()) {
                listOf(listOf("TOTAL (${staff.size})", "Payroll", "", "", "Rs $sumSal", selectedMonth, "Paid Rs $sumPaid", ""))
            } else emptyList()

            listOf(
                EmsPdfGenerator.PdfTableSection(
                    title = "Staff & Payroll ($selectedMonth)",
                    subtitle = "${staff.size} staff | Total Payroll: Rs $sumSal | Paid: Rs $sumPaid",
                    columns = listOf(
                        EmsPdfGenerator.PdfTableColumn("Staff Name", 1.5f),
                        EmsPdfGenerator.PdfTableColumn("Designation", 1.3f),
                        EmsPdfGenerator.PdfTableColumn("Subject / Dept", 1.2f),
                        EmsPdfGenerator.PdfTableColumn("Phone", 1.1f),
                        EmsPdfGenerator.PdfTableColumn("Salary", 0.95f, true),
                        EmsPdfGenerator.PdfTableColumn("Month", 0.8f),
                        EmsPdfGenerator.PdfTableColumn("Status", 0.85f, true),
                        EmsPdfGenerator.PdfTableColumn("Paid Date", 0.95f)
                    ),
                    rows = rows
                )
            )
        }
    }
}
