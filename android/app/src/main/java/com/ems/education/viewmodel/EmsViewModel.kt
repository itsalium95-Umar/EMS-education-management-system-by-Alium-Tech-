package com.ems.education.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ems.education.backup.EmsBackupManager
import com.ems.education.data.EmsDatabase
import com.ems.education.data.SettingsDataStore
import com.ems.education.model.*
import com.ems.education.notifications.EmsNotificationWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class OfflineAlert(
    val id: String,
    val title: String,
    val detail: String,
    val tabIndex: Int
)

sealed interface DynamicIslandTask {
    data object Idle : DynamicIslandTask
    data class Running(val label: String) : DynamicIslandTask
    data class Completed(val label: String, val isError: Boolean = false) : DynamicIslandTask
}

class EmsViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = EmsDatabase.getInstance(application).emsDao()
    private val settings = SettingsDataStore(application)

    val themeSkin = settings.themeFlow.catch { emit(ThemeSkin.AMOLED) }.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeSkin.AMOLED)
    val defaultSystem = settings.defaultSystemFlow.catch { emit(EducationSystem.PACTA) }.stateIn(viewModelScope, SharingStarted.Eagerly, EducationSystem.PACTA)
    val branding = settings.brandingFlow.catch { emit(InstituteBranding()) }.stateIn(viewModelScope, SharingStarted.Eagerly, InstituteBranding())
    val notifPrefs = settings.notificationPrefsFlow.catch { emit(NotificationPreferences()) }.stateIn(viewModelScope, SharingStarted.Eagerly, NotificationPreferences())

    val students = dao.observeStudents().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val fees = dao.observeFees().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val staff = dao.observeStaff().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val payroll = dao.observePayroll().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val subjects = dao.observeSubjects().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val schedule = dao.observeSchedule().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val attendance = dao.observeAttendance().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reportCards = dao.observeReportCards().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _islandTask = MutableStateFlow<DynamicIslandTask>(DynamicIslandTask.Idle)
    val islandTask: StateFlow<DynamicIslandTask> = _islandTask.asStateFlow()

    private data class AlertSnapshotA(
        val students: List<StudentEntity>,
        val fees: List<FeePaymentEntity>,
        val schedule: List<ExamScheduleEntity>,
        val attendance: List<AttendanceEntity>
    )

    val alerts: StateFlow<List<OfflineAlert>> = combine(
        combine(students, fees, schedule, attendance) { st, fe, sch, att ->
            AlertSnapshotA(st, fe, sch, att)
        },
        staff,
        payroll,
        notifPrefs
    ) { snap, staffList, payList, prefs ->
        runCatching {
            val stList = snap.students
            val feeList = snap.fees
            val schList = snap.schedule
            val attList = snap.attendance

            val today = AcademicLevels.todayIso()
            val month = AcademicLevels.currentMonthIso()
            val out = mutableListOf<OfflineAlert>()

            if (prefs.feeDueEnabled && stList.isNotEmpty()) {
                val paid = feeList.filter { it.month == month }.map { it.studentId }.toSet()
                val due = stList.count { it.monthlyFee > 0 && it.id !in paid }
                if (due > 0) out += OfflineAlert("fee", "$due Monthly Fee(s) Pending", "Tap to view Fee Ledger for $month", 1)
            }
            if (prefs.paperAlertEnabled) {
                val papers = schList.filter { it.date >= today }.take(3)
                papers.forEach {
                    out += OfflineAlert("sch_${it.id}", "Upcoming: ${it.subjectName}", "${it.date} ${it.time} · ${it.classLevel}", 3)
                }
            }
            if (prefs.dailyAttendanceEnabled && stList.isNotEmpty()) {
                val marked = attList.filter { it.date == today }.map { it.studentId }.toSet()
                val unmarked = stList.count { it.id !in marked }
                if (unmarked > 0) out += OfflineAlert("att", "Daily Attendance Reminder", "$unmarked student(s) unmarked for $today", 3)
            }
            if (prefs.staffPayrollEnabled && staffList.isNotEmpty()) {
                val paid = payList.filter { it.month == month && it.status == "Paid" }.map { it.staffId }.toSet()
                val unpaid = staffList.count { it.id !in paid }
                if (unpaid > 0) out += OfflineAlert("pay", "Staff Payroll Pending ($unpaid)", "Tap to manage salaries for $month", 2)
            }
            out.toList()
        }.getOrDefault(emptyList())
    }.catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        runCatching {
            EmsNotificationWorker.schedulePeriodic(application)
        }
        // Zero demo data on launch: never auto-seed sample students.
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun notifyIslandEvent(runningLabel: String? = null, completedLabel: String? = null, isError: Boolean = false) {
        viewModelScope.launch {
            if (!runningLabel.isNullOrBlank()) {
                _islandTask.value = DynamicIslandTask.Running(runningLabel)
                delay(420)
            }
            if (!completedLabel.isNullOrBlank()) {
                _islandTask.value = DynamicIslandTask.Completed(completedLabel, isError)
                delay(2200)
                if (_islandTask.value is DynamicIslandTask.Completed) {
                    _islandTask.value = DynamicIslandTask.Idle
                }
            } else {
                _islandTask.value = DynamicIslandTask.Idle
            }
        }
    }

    fun startIslandTask(label: String) {
        _islandTask.value = DynamicIslandTask.Running(label)
    }

    fun finishIslandTask(label: String, isError: Boolean = false) {
        viewModelScope.launch {
            _islandTask.value = DynamicIslandTask.Completed(label, isError)
            delay(2200)
            if (_islandTask.value is DynamicIslandTask.Completed) {
                _islandTask.value = DynamicIslandTask.Idle
            }
        }
    }

    fun setTheme(skin: ThemeSkin) {
        viewModelScope.launch { runCatching { settings.setTheme(skin) } }
    }

    fun setDefaultSystem(sys: EducationSystem) {
        viewModelScope.launch { runCatching { settings.setDefaultSystem(sys) } }
    }

    fun saveBranding(b: InstituteBranding) {
        viewModelScope.launch { runCatching { settings.setBranding(b) } }
    }

    fun saveNotifPrefs(p: NotificationPreferences) {
        viewModelScope.launch { runCatching { settings.setNotificationPrefs(p) } }
    }

    fun upsertStudent(s: StudentEntity) {
        viewModelScope.launch {
            runCatching { dao.upsertStudent(s) }.onFailure { _statusBanner.value = "Could not save student: ${it.message}" }
        }
    }

    fun deleteStudent(id: String) {
        viewModelScope.launch {
            runCatching {
                dao.deleteFeesForStudent(id)
                dao.deleteAttendanceForStudent(id)
                dao.deleteReportCardsForStudent(id)
                dao.deleteStudentById(id)
            }.onFailure { _statusBanner.value = "Could not delete student: ${it.message}" }
        }
    }

    fun addFee(fee: FeePaymentEntity) {
        viewModelScope.launch {
            runCatching { dao.upsertFee(fee) }.onFailure { _statusBanner.value = "Could not record fee: ${it.message}" }
        }
    }

    fun deleteFee(id: String) {
        viewModelScope.launch { runCatching { dao.deleteFeeById(id) } }
    }

    fun upsertStaff(s: StaffEntity) {
        viewModelScope.launch {
            runCatching { dao.upsertStaff(s) }.onFailure { _statusBanner.value = "Could not save staff: ${it.message}" }
        }
    }

    fun deleteStaff(id: String) {
        viewModelScope.launch {
            runCatching {
                dao.deletePayrollForStaff(id)
                dao.deleteStaffById(id)
            }
        }
    }

    fun upsertPayroll(p: PayrollEntity) {
        viewModelScope.launch { runCatching { dao.upsertPayroll(p) } }
    }

    fun upsertSubject(s: SubjectEntity) {
        viewModelScope.launch { runCatching { dao.upsertSubject(s) } }
    }

    fun upsertSubjectsBatch(items: List<SubjectEntity>) {
        viewModelScope.launch { runCatching { dao.insertAllSubjects(items) } }
    }

    fun deleteSubject(id: String) {
        viewModelScope.launch { runCatching { dao.deleteSubjectById(id) } }
    }

    fun upsertSchedule(item: ExamScheduleEntity) {
        viewModelScope.launch { runCatching { dao.upsertSchedule(item) } }
    }

    fun deleteSchedule(id: String) {
        viewModelScope.launch { runCatching { dao.deleteScheduleById(id) } }
    }

    fun setAttendance(record: AttendanceEntity) {
        viewModelScope.launch { runCatching { dao.upsertAttendance(record) } }
    }

    fun setAttendanceBatch(records: List<AttendanceEntity>) {
        viewModelScope.launch {
            runCatching { dao.insertAllAttendance(records) }
                .onSuccess { finishIslandTask("Attendance Saved (${records.size})") }
        }
    }

    fun deleteAttendanceForDateAndStudents(date: String, studentIds: List<String>) {
        viewModelScope.launch {
            runCatching {
                if (studentIds.isNotEmpty()) {
                    dao.deleteAttendanceForDateAndStudents(date, studentIds)
                }
            }
        }
    }

    fun saveReportCard(card: ReportCardEntity) {
        viewModelScope.launch {
            runCatching {
                val existing = reportCards.value.firstOrNull {
                    it.studentId == card.studentId &&
                        it.examTitle == card.examTitle &&
                        it.termDate == card.termDate
                }
                val toSave = if (existing != null) card.copy(id = existing.id) else card
                dao.upsertReportCard(toSave)
            }.onFailure { _statusBanner.value = "Could not save report card: ${it.message}" }
        }
    }

    fun deleteReportCard(id: String) {
        viewModelScope.launch { runCatching { dao.deleteReportCardById(id) } }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _islandTask.value = DynamicIslandTask.Running("Exporting Backup...")
            runCatching {
                EmsBackupManager.exportToUri(
                    getApplication(), uri, dao,
                    branding.value, themeSkin.value, defaultSystem.value, notifPrefs.value
                )
            }.onSuccess {
                _statusBanner.value = "Backup exported successfully."
                finishIslandTask("Backup Exported")
            }.onFailure {
                _statusBanner.value = "Backup failed: ${it.message}"
                finishIslandTask("Backup Failed", isError = true)
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _islandTask.value = DynamicIslandTask.Running("Restoring Backup...")
            runCatching {
                EmsBackupManager.importFromUri(getApplication(), uri, dao, settings)
            }.onSuccess { count ->
                _statusBanner.value = "Backup restored ($count students)."
                finishIslandTask("Restored $count Students")
            }.onFailure {
                _statusBanner.value = "Restore failed: ${it.message}"
                finishIslandTask("Restore Failed", isError = true)
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            _islandTask.value = DynamicIslandTask.Running("Clearing Data...")
            runCatching {
                settings.setDemoSeeded(true)
                dao.clearAllTablesData()
                settings.setBranding(InstituteBranding())
            }.onSuccess {
                _statusBanner.value = "All local data cleared."
                finishIslandTask("Local Data Cleared")
            }.onFailure {
                _statusBanner.value = "Reset failed: ${it.message}"
                finishIslandTask("Reset Failed", isError = true)
            }
        }
    }

    fun removeDemoStudents() {
        viewModelScope.launch {
            runCatching {
                settings.setDemoSeeded(true)
                dao.removeDemoStudentsData()
            }.onSuccess {
                _statusBanner.value = "Sample students removed."
                finishIslandTask("Sample Data Cleared")
            }.onFailure {
                _statusBanner.value = "Could not remove sample students: ${it.message}"
            }
        }
    }
}
