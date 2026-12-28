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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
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
    val today = AcademicLevels.todayIso()
    val month = AcademicLevels.currentMonthIso()

    val todayAtt = attendance.filter { it.date == today }
    val presentCount = todayAtt.count { it.status == "P" || it.status == "L" }
    val attPct = if (students.isNotEmpty() && todayAtt.isNotEmpty()) (presentCount * 100) / students.size else 0
    val monthlyCollected = fees.filter { it.month == month }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Students", students.size.toString(), Modifier.weight(1f)) { onNavigateTab(1) }
                    KpiCard("Attendance Today", "$attPct%", Modifier.weight(1f)) { onOpenAcademicsSubTab(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Fees Collected", "Rs $monthlyCollected", Modifier.weight(1f)) { onQuickCollectFee() }
                    KpiCard("Staff", staff.size.toString(), Modifier.weight(1f)) { onNavigateTab(2) }
                }
            }
        }

        item {
            Text(
                text = "Quick Actions",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = p.text,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Add Student", Icons.Default.Add, Modifier.weight(1f), onQuickAddStudent)
                    QuickActionTile("Attendance", Icons.Default.Check, Modifier.weight(1f)) { onOpenAcademicsSubTab(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Collect Fee", Icons.Default.AccountBalanceWallet, Modifier.weight(1f), onQuickCollectFee)
                    QuickActionTile("Report Card", Icons.Default.Description, Modifier.weight(1f)) { onOpenAcademicsSubTab(2) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Add Staff", Icons.Default.PersonAdd, Modifier.weight(1f), onQuickAddStaff)
                    QuickActionTile("Date Sheet", Icons.Default.DateRange, Modifier.weight(1f)) { onOpenAcademicsSubTab(0) }
                }
            }
        }

        if (students.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .crystalGlass(p, 20.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ready for Your Institute",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.text
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "100% offline workspace with zero demo data. Add your first student or customize Institute Branding in Settings.",
                        fontSize = 12.sp,
                        color = p.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .crystalGlass(p, 20.dp)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(label, fontSize = 12.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActionTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 96.dp)
            .crystalGlass(p, 20.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = p.accentInk, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
