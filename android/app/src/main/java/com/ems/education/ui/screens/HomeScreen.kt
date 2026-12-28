package com.ems.education.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.toneGradientSurface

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
    val today = AcademicLevels.todayIso()
    val month = AcademicLevels.currentMonthIso()

    val todayAtt = attendance.filter { it.date == today }
    val presentCount = todayAtt.count { it.status == "P" || it.status == "L" }
    val attPct = if (students.isNotEmpty() && todayAtt.isNotEmpty()) (presentCount * 100) / students.size else 0
    val monthlyCollected = fees.filter { it.month == month }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Students", students.size.toString(), p.accent, Modifier.weight(1f)) { onNavigateTab(1) }
                    KpiCard("Attendance Today", "$attPct%", p.tone2, Modifier.weight(1f)) { onOpenAcademicsSubTab(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Fees Collected", "Rs $monthlyCollected", p.tone3, Modifier.weight(1f)) { onQuickCollectFee() }
                    KpiCard("Staff", staff.size.toString(), p.text, Modifier.weight(1f)) { onNavigateTab(2) }
                }
            }
        }

        item {
            Text(
                text = "Quick Actions",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = p.text,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Add Student", Icons.Default.Add, 0, Modifier.weight(1f), onQuickAddStudent)
                    QuickActionTile("Attendance", Icons.Default.Check, 1, Modifier.weight(1f)) { onOpenAcademicsSubTab(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Collect Fee", Icons.Default.AccountBalanceWallet, 2, Modifier.weight(1f), onQuickCollectFee)
                    QuickActionTile("Report Card", Icons.Default.Description, 0, Modifier.weight(1f)) { onOpenAcademicsSubTab(2) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Add Staff", Icons.Default.PersonAdd, 1, Modifier.weight(1f), onQuickAddStaff)
                    QuickActionTile("Date Sheet", Icons.Default.DateRange, 2, Modifier.weight(1f)) { onOpenAcademicsSubTab(0) }
                }
            }
        }

        if (students.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, 22.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ready for Your Institute",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.text
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "100% offline workspace with zero demo data. Add your first student or customize Institute Branding in Settings.",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = p.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, valueColor: Color, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 92.dp)
            .crystalGlass(p, 22.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, lineHeight = 15.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActionTile(label: String, icon: ImageVector, toneOffset: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 100.dp)
            .crystalGlass(p, 22.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .toneGradientSurface(p, 13.dp, toneOffset),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = p.accentInk, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
