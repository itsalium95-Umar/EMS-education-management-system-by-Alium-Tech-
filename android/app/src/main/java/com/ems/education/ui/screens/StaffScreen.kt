package com.ems.education.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ems.education.model.*
import com.ems.education.ui.components.*
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.EmsType
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.LocalSpecularPhase
import com.ems.education.ui.theme.crystalGlass

@Composable
fun StaffScreen(
    staff: List<StaffEntity>,
    payroll: List<PayrollEntity>,
    openAddTrigger: Int,
    onUpsertStaff: (StaffEntity) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onUpsertPayroll: (PayrollEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<StaffEntity?>(null) }

    val month = remember { AcademicLevels.currentMonthIso() }

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            editingStaff = null
            showForm = true
        }
    }

    val filtered = remember(staff, search) {
        val q = search.trim()
        if (q.isEmpty()) staff
        else staff.filter { s ->
            s.name.contains(q, true) || s.designation.contains(q, true) || s.subject.contains(q, true)
        }
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .emsProgressiveFadeEdges(edgeColor = p.bg, topFade = 12.dp, bottomFade = 36.dp)
                .emsRubberBandOverscroll(),
            contentPadding = PaddingValues(
                start = EmsSpacing.screen,
                end = EmsSpacing.screen,
                top = EmsSpacing.xs,
                bottom = EmsSize.fabListBottomClearance + navBottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(EmsSpacing.md)
        ) {
            item {
                EmsExpandingSearchHeader(
                    title = "Faculty & Staff",
                    subtitle = "${filtered.size} member(s)",
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search staff by name, role, or subject",
                    isPageTitle = true
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmsEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = if (staff.isEmpty()) "No staff members yet" else "No matching staff",
                        subtitle = if (staff.isEmpty()) "Add teachers and administrative staff to manage monthly payroll." else "Try a different name, role, or subject.",
                        actionLabel = if (staff.isEmpty()) "Add Staff" else null,
                        onAction = if (staff.isEmpty()) {
                            { editingStaff = null; showForm = true }
                        } else null,
                        secondaryAction = true
                    )
                }
            } else {
                items(filtered, key = { it.id }) { member ->
                    val pay = payroll.firstOrNull { it.staffId == member.id && it.month == month }
                    val isPaid = pay?.status == "Paid"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
                            .padding(EmsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
                        ) {
                            EmsAvatar(
                                name = member.name,
                                imagePath = "",
                                size = EmsSize.avatarMd,
                                isLogo = false
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = member.name,
                                    style = EmsType.CardHeading,
                                    color = p.text,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(member.designation, member.subject)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = EmsType.Secondary,
                                    color = p.muted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Salary: Rs ${member.monthlySalary}",
                                    style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                                    color = p.accent,
                                    textAlign = TextAlign.Start
                                )
                            }
                            EmsSquashToggleChip(
                                label = if (isPaid) "Paid ✓" else "Mark Paid",
                                selected = isPaid,
                                activeColor = p.good,
                                onClick = {
                                    val nextStatus = if (isPaid) "Pending" else "Paid"
                                    haptics.performHapticFeedback(
                                        if (nextStatus == "Paid") HapticFeedbackType.LongPress
                                        else HapticFeedbackType.TextHandleMove
                                    )
                                    onUpsertPayroll(
                                        PayrollEntity(
                                            id = pay?.id ?: "${month}_${member.id}",
                                            staffId = member.id,
                                            month = month,
                                            amount = member.monthlySalary,
                                            status = nextStatus,
                                            paidDate = if (isPaid) "" else AcademicLevels.todayIso(),
                                            method = "Cash"
                                        )
                                    )
                                    onShowMessage("${member.name}: Salary marked $nextStatus")
                                }
                            )
                        }

                        EmsDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (member.phone.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}")))
                                        }.onFailure {
                                            onShowMessage("Could not open phone dialer.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = { editingStaff = member; showForm = true },
                                contentPadding = PaddingValues(horizontal = EmsSpacing.xs),
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(EmsSize.iconSm))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                            }
                            TextButton(
                                onClick = { deleteCandidate = member },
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

        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                editingStaff = null
                showForm = true
            },
            containerColor = p.accent,
            contentColor = p.accentInk,
            shape = RoundedCornerShape(EmsRadius.md),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = EmsSpacing.screen, bottom = EmsSize.fabBottomOffset)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Staff")
        }
    }

    if (showForm) {
        var name by remember(editingStaff) { mutableStateOf(editingStaff?.name ?: "") }
        var designation by remember(editingStaff) { mutableStateOf(editingStaff?.designation ?: "") }
        var subject by remember(editingStaff) { mutableStateOf(editingStaff?.subject ?: "") }
        var phone by remember(editingStaff) { mutableStateOf(editingStaff?.phone ?: "") }
        var salary by remember(editingStaff) { mutableStateOf(editingStaff?.monthlySalary?.takeIf { it > 0 }?.toString() ?: "") }
        var attemptedSubmit by remember(editingStaff) { mutableStateOf(false) }

        EmsFormDialog(
            title = if (editingStaff == null) "Add Staff Member" else "Edit Staff Member",
            confirmLabel = if (editingStaff == null) "Add Staff" else "Save Changes",
            onDismiss = { showForm = false },
            onConfirm = {
                attemptedSubmit = true
                if (name.isBlank() || designation.isBlank()) return@EmsFormDialog
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                onShowMessage(if (editingStaff == null) "Staff member added." else "Staff member updated.")
                showForm = false
            }
        ) {
            EmsTextField(
                value = name,
                onValueChange = { name = it },
                label = "Full Name *",
                isError = attemptedSubmit && name.isBlank(),
                errorMessage = "Enter staff member's name",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
            EmsTextField(
                value = designation,
                onValueChange = { designation = it },
                label = "Designation *",
                placeholder = "e.g. Senior Lecturer, Coordinator",
                isError = attemptedSubmit && designation.isBlank(),
                errorMessage = "Enter role or designation",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
            EmsTextField(
                value = subject,
                onValueChange = { subject = it },
                label = "Subject / Department",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
            EmsTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                )
            )
            EmsTextField(
                value = salary,
                onValueChange = { salary = it.filter { ch -> ch.isDigit() } },
                label = "Monthly Salary (Rs)",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
        }
    }

    deleteCandidate?.let { member ->
        EmsConfirmDialog(
            title = "Remove Staff Member?",
            message = "Hold below to permanently delete ${member.name} and their payroll records from this device.",
            confirmLabel = "Delete Staff",
            destructive = true,
            requireHold = true,
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                onDeleteStaff(member.id)
                onShowMessage("${member.name} removed.")
                deleteCandidate = null
            }
        )
    }
}
