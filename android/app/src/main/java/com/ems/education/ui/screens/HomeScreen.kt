package com.ems.education.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ems.education.model.*
import com.ems.education.ui.components.EmsDivider
import com.ems.education.ui.components.EmsEmptyState
import com.ems.education.ui.components.EmsSectionHeader
import com.ems.education.ui.components.EmsStatusLabel
import com.ems.education.ui.components.emsProgressiveFadeEdges
import com.ems.education.ui.components.emsRubberBandOverscroll
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.EmsType
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.LocalSpecularPhase
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.spotlightGlass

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
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current
    val today = remember { AcademicLevels.todayIso() }
    val month = remember { AcademicLevels.currentMonthIso() }

    val todayAtt = remember(attendance, today) { attendance.filter { it.date == today } }
    val presentCount = remember(todayAtt) { todayAtt.count { it.status == "P" || it.status == "L" } }
    val absentCount = remember(todayAtt) { todayAtt.count { it.status == "A" } }
    val attPct = remember(students, todayAtt, presentCount) {
        if (students.isNotEmpty() && todayAtt.isNotEmpty()) (presentCount * 100) / students.size else 0
    }
    val monthlyCollected = remember(fees, month) {
        fees.filter { it.month == month }.sumOf { it.amount }
    }
    val pendingFeesAmount = remember(students, fees, month) {
        val paidIds = fees.filter { it.month == month }.map { it.studentId }.toSet()
        students.filter { it.monthlyFee > 0 && it.id !in paidIds }.sumOf { it.monthlyFee }
    }
    val pendingStudentsCount = remember(students, fees, month) {
        val paidIds = fees.filter { it.month == month }.map { it.studentId }.toSet()
        students.count { it.monthlyFee > 0 && it.id !in paidIds }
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
        // 1. Primary Critical Stat Spotlight Card (Visual Hierarchy)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightGlass(p, EmsRadius.lg, specularPhase)
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (pendingStudentsCount > 0 && todayAtt.isNotEmpty()) {
                            onQuickCollectFee()
                        } else {
                            onOpenAcademicsSubTab(1)
                        }
                    }
                    .padding(EmsSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Attendance",
                        style = EmsType.CardHeading,
                        color = p.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    EmsStatusLabel(
                        text = if (pendingStudentsCount > 0) "$pendingStudentsCount Fee(s) Due" else "Active Ledger",
                        color = if (pendingStudentsCount > 0) p.warn else p.good
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$attPct%",
                        style = EmsType.Display,
                        color = p.accent,
                        maxLines = 1
                    )
                    Text(
                        text = if (students.isEmpty()) {
                            "No students enrolled yet"
                        } else {
                            "$presentCount Present · $absentCount Absent · ${students.size} Total"
                        },
                        style = EmsType.Secondary,
                        color = p.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                EmsDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pending Fees ($month)",
                            style = EmsType.Label,
                            color = p.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Rs $pendingFeesAmount",
                            style = EmsType.Title,
                            color = if (pendingFeesAmount > 0) p.warn else p.good,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(EmsRadius.sm))
                            .background(p.accentContainer)
                            .border(EmsSize.borderThin, p.accent.copy(alpha = 0.4f), RoundedCornerShape(EmsRadius.sm))
                            .clickable(role = Role.Button) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAcademicsSubTab(1)
                            }
                            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
                    ) {
                        Text(
                            text = "Mark Today",
                            style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                            color = p.accent,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(EmsSize.iconSm)
                        )
                    }
                }
            }
        }

        // 2. Layered Secondary Glass Stats Strip (Equal 3-Column Width & Hierarchy)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryStatCell(
                    label = "Students",
                    value = students.size.toString(),
                    valueColor = p.text,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
                Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                SecondaryStatCell(
                    label = "Fees Collected",
                    value = "Rs $monthlyCollected",
                    valueColor = p.good,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickCollectFee
                )
                Box(Modifier.width(EmsSize.borderThin).fillMaxHeight().background(p.borderSubtle))
                SecondaryStatCell(
                    label = "Staff",
                    value = staff.size.toString(),
                    valueColor = p.text,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(2) }
                )
            }
        }

        item {
            Spacer(Modifier.height(EmsSpacing.xxs))
            EmsSectionHeader(title = "Quick Actions")
        }

        // 3. Spacious Two-Column Action Grid (Uniform 12dp grid gap & card geometry)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    QuickActionCell(
                        label = "Add Student",
                        icon = Icons.Rounded.PersonAdd,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickAddStudent
                    )
                    QuickActionCell(
                        label = "Attendance",
                        icon = Icons.Rounded.FactCheck,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(1) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    QuickActionCell(
                        label = "Collect Fee",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickCollectFee
                    )
                    QuickActionCell(
                        label = "Report Cards",
                        icon = Icons.Rounded.Description,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenAcademicsSubTab(2) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                ) {
                    QuickActionCell(
                        label = "Add Staff",
                        icon = Icons.Rounded.Badge,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickAddStaff
                    )
                    QuickActionCell(
                        label = "Date Sheets",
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
                    subtitle = "Enroll your first student to manage classes, fee receipts, attendance, and exam results.",
                    actionLabel = "Enroll Student",
                    onAction = onQuickAddStudent,
                    secondaryAction = true
                )
            }
        }
    }
}

@Composable
private fun SecondaryStatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 88.dp)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = EmsSpacing.sm, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = EmsType.Label,
            color = p.muted,
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(EmsSpacing.xs))
        Text(
            text = value,
            style = EmsType.Title,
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
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "quick_action_press"
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 100.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .crystalGlass(p, EmsRadius.md, specularPhase = specularPhase)
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
            }
            .padding(EmsSpacing.md),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(EmsSize.avatarSm)
                .clip(RoundedCornerShape(EmsRadius.sm))
                .background(p.accentContainer)
                .border(EmsSize.borderThin, p.accent.copy(alpha = 0.3f), RoundedCornerShape(EmsRadius.sm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(EmsSize.iconMd)
            )
        }
        Spacer(Modifier.height(EmsSpacing.xs))
        Text(
            text = label,
            style = EmsType.Secondary.copy(fontWeight = FontWeight.SemiBold),
            color = p.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
