package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ems.education.model.*
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass

@Composable
fun StaffScreen(
    staff: List<StaffEntity>,
    payroll: List<PayrollEntity>,
    openAddTrigger: Int,
    onUpsertStaff: (StaffEntity) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onUpsertPayroll: (PayrollEntity) -> Unit
) {
    val p = LocalGlassPalette.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }

    val month = AcademicLevels.currentMonthIso()

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            editingStaff = null
            showForm = true
        }
    }

    val filtered = staff.filter { s ->
        val q = search.trim()
        q.isEmpty() || s.name.contains(q, true) || s.designation.contains(q, true) || s.subject.contains(q, true)
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search staff by name, role, subject...", color = p.muted, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (staff.isEmpty()) "No staff records added yet. Tap + to add staff." else "No matching staff.",
                            color = p.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { member ->
                    val pay = payroll.firstOrNull { it.staffId == member.id && it.month == month }
                    val isPaid = pay?.status == "Paid"
                    Column(
                        modifier = Modifier.fillMaxWidth().crystalGlass(p, 22.dp).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(member.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${member.designation} · ${member.subject}", fontSize = 12.sp, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Salary: Rs ${member.monthlySalary}", fontSize = 12.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = {
                                    onUpsertPayroll(
                                        PayrollEntity(
                                            id = pay?.id ?: "${month}_${member.id}",
                                            staffId = member.id,
                                            month = month,
                                            amount = member.monthlySalary,
                                            status = if (isPaid) "Pending" else "Paid",
                                            paidDate = if (isPaid) "" else AcademicLevels.todayIso(),
                                            method = "Cash"
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(if (isPaid) "Paid" else "Mark Paid", color = if (isPaid) p.good else p.warn, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (member.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}")))
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) { Text("Call", fontSize = 12.sp) }
                            }
                            OutlinedButton(
                                onClick = { editingStaff = member; showForm = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) { Text("Edit", fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = { onDeleteStaff(member.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) { Text("Delete", fontSize = 12.sp, color = p.bad) }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingStaff = null; showForm = true },
            containerColor = p.accent,
            contentColor = p.accentInk,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Staff")
        }
    }

    if (showForm) {
        var name by remember { mutableStateOf(editingStaff?.name ?: "") }
        var designation by remember { mutableStateOf(editingStaff?.designation ?: "") }
        var subject by remember { mutableStateOf(editingStaff?.subject ?: "") }
        var phone by remember { mutableStateOf(editingStaff?.phone ?: "") }
        var salary by remember { mutableStateOf(editingStaff?.monthlySalary?.toString() ?: "") }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingStaff == null) "Add Staff Member" else "Edit Staff Member", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Monthly Salary (Rs)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank() || designation.isBlank()) return@Button
                        onUpsertStaff(
                            StaffEntity(
                                id = editingStaff?.id ?: AcademicLevels.newId("stf"),
                                name = name.trim(),
                                designation = designation.trim(),
                                subject = subject.trim(),
                                phone = phone.trim(),
                                address = "",
                                monthlySalary = salary.toLongOrNull() ?: 0L,
                                joiningDate = editingStaff?.joiningDate ?: AcademicLevels.todayIso(),
                                createdAt = editingStaff?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        showForm = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) { Text("Cancel") }
            }
        )
    }
}
