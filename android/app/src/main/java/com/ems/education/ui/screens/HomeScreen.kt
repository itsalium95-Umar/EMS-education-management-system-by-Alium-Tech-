package com.ems.education.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ems.education.model.*
import com.ems.education.ui.components.EmsDivider
import com.ems.education.ui.components.EmsEmptyState
import com.ems.education.ui.components.EmsSectionHeader
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass

@Composable
fun HomeScreen(
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    fees: List<FeePaymentEntity>,
    attendance: List<AttendanceEntity>,
    onNavigateTab: (Int) -> Unit,
    onQuickAddStudent: () -> Unit,
    onQuickCollectFee: () -> Unit,
    onQuickAddStaff: () -> Unit,
    onOpenAcademicsSubTab: (Int) -> Unit
) {
    val p = LocalGlassPalette.current
    val today = remember { AcademicLevels.todayIso() }
    val month = remember { AcademicLevels.currentMonthIso() }

    val attPct = remember(students, attendance, today) {
        val todayAtt = attendance.filter { it.date == today }
        val presentCount = todayAtt.count { it.status == "P" || it.status == "L" }
        if (students.isNotEmpty() && todayAtt.isNotEmpty()) (presentCount * 100) / students.size else 0
    }
    val monthlyCollected = remember(fees, month) {
        fees.filter { it.month == month }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = EmsSize.bottomDockClearance),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
    ) {
        item {
            EmsSectionHeader(title = "Overview")
        }

        // Unified 2x2 Summary Surface (eliminates 4 separate heavy bordered cards)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .crystalGlass(p, EmsRadius.lg)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    KpiCell(
                        label = "Students",
                        value = students.size.toString(),
                        valueColor = p.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                    Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                    KpiCell(
                        label = "Attendance Today",
                        value = "$attPct%",
                        valueColor = p.text,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(1) }
                    )
                }
                EmsDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    KpiCell(
                        label = "Fees This Month",
                        value = "Rs $monthlyCollected",
                        valueColor = p.good,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickCollectFee
                    )
                    Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                    KpiCell(
                        label = "Staff",
                        value = staff.size.toString(),
                        valueColor = p.text,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) }
                    )
                }
            }
        }

        item {
            EmsSectionHeader(title = "Quick Actions")
        }

        // Clean 2-Column Action Grid inside a single grouped surface
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .crystalGlass(p, EmsRadius.lg)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    QuickActionCell(
                        label = "Add Student",
                        icon = Icons.Rounded.PersonAdd,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickAddStudent
                    )
                    Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                    QuickActionCell(
                        label = "Attendance",
                        icon = Icons.Rounded.FactCheck,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(1) }
                    )
                }
                EmsDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    QuickActionCell(
                        label = "Collect Fee",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickCollectFee
                    )
                    Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                    QuickActionCell(
                        label = "Report Card",
                        icon = Icons.Rounded.Description,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(2) }
                    )
                }
                EmsDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    QuickActionCell(
                        label = "Add Staff",
                        icon = Icons.Rounded.Badge,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickAddStaff
                    )
                    Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                    QuickActionCell(
                        label = "Date Sheet",
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(0) }
                    )
                }
            }
        }

        if (students.isEmpty()) {
            item {
                EmsEmptyState(
                    icon = Icons.Rounded.School,
                    title = "No students enrolled yet",
                    subtitle = "Add your first student to start tracking attendance, fee receipts, and exam results.",
                    actionLabel = "Enroll Student",
                    onAction = onQuickAddStudent
                )
            }
        }
    }
}

@Composable
private fun KpiCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 84.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(EmsSpacing.md),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(EmsSpacing.xs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionCell(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalGlassPalette.current
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(EmsRadius.xs))
                .background(p.accentContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(EmsSize.iconMd)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = p.text,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
