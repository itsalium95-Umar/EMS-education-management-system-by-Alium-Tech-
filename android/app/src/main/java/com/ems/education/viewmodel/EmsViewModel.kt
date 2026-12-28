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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class OfflineAlert(
    val id: String,
    val title: String,
    val detail: String,
    val tabIndex: Int
)

class EmsViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = EmsDatabase.getInstance(application).emsDao()
    private val settings = SettingsDataStore(application)

    val themeSkin = settings.themeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeSkin.AMOLED)
    val defaultSystem = settings.defaultSystemFlow.stateIn(viewModelScope, SharingStarted.Eagerly, EducationSystem.PACTA)
    val branding = settings.brandingFlow.stateIn(viewModelScope, SharingStarted.Eagerly, InstituteBranding())
    val notifPrefs = settings.notificationPrefsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, NotificationPreferences())

    val students = dao.observeStudents().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val fees = dao.observeFees().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val staff = dao.observeStaff().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val payroll = dao.observePayroll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val subjects = dao.observeSubjects().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val schedule = dao.observeSchedule().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val attendance = dao.observeAttendance().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reportCards = dao.observeReportCards().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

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
        out
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        EmsNotificationWorker.schedulePeriodic(application)
    }

    fun clearBanner() { _statusBanner.value = null }

    fun setTheme(skin: ThemeSkin) = viewModelScope.launch { settings.setTheme(skin) }
    fun setDefaultSystem(sys: EducationSystem) = viewModelScope.launch { settings.setDefaultSystem(sys) }
    fun saveBranding(b: InstituteBranding) = viewModelScope.launch { settings.setBranding(b) }
    fun saveNotifPrefs(p: NotificationPreferences) = viewModelScope.launch { settings.setNotificationPrefs(p) }

    fun upsertStudent(s: StudentEntity) = viewModelScope.launch { dao.upsertStudent(s) }
    fun deleteStudent(id: String) = viewModelScope.launch {
        dao.deleteFeesForStudent(id)
        dao.deleteAttendanceForStudent(id)
        dao.deleteReportCardsForStudent(id)
        dao.deleteStudentById(id)
    }

    fun addFee(fee: FeePaymentEntity) = viewModelScope.launch { dao.upsertFee(fee) }
    fun deleteFee(id: String) = viewModelScope.launch { dao.deleteFeeById(id) }

    fun upsertStaff(s: StaffEntity) = viewModelScope.launch { dao.upsertStaff(s) }
    fun deleteStaff(id: String) = viewModelScope.launch {
        dao.deletePayrollForStaff(id)
        dao.deleteStaffById(id)
    }
    fun upsertPayroll(p: PayrollEntity) = viewModelScope.launch { dao.upsertPayroll(p) }

    fun upsertSubject(s: SubjectEntity) = viewModelScope.launch { dao.upsertSubject(s) }
    fun deleteSubject(id: String) = viewModelScope.launch { dao.deleteSubjectById(id) }

    fun upsertSchedule(item: ExamScheduleEntity) = viewModelScope.launch { dao.upsertSchedule(item) }
    fun deleteSchedule(id: String) = viewModelScope.launch { dao.deleteScheduleById(id) }

    fun setAttendance(record: AttendanceEntity) = viewModelScope.launch { dao.upsertAttendance(record) }
    fun saveReportCard(card: ReportCardEntity) = viewModelScope.launch {
        val existing = reportCards.value.firstOrNull {
            it.studentId == card.studentId &&
                it.examTitle == card.examTitle &&
                it.termDate == card.termDate
        }
        val toSave = if (existing != null) card.copy(id = existing.id) else card
        dao.upsertReportCard(toSave)
    }
    fun deleteReportCard(id: String) = viewModelScope.launch { dao.deleteReportCardById(id) }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            EmsBackupManager.exportToUri(
                getApplication(), uri, dao,
                branding.value, themeSkin.value, defaultSystem.value, notifPrefs.value
            )
        }.onSuccess {
            _statusBanner.value = "Backup exported successfully."
        }.onFailure {
            _statusBanner.value = "Backup failed: ${it.message}"
        }
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        runCatching {
            EmsBackupManager.importFromUri(getApplication(), uri, dao, settings)
        }.onSuccess { count ->
            _statusBanner.value = "Backup restored ($count students)."
        }.onFailure {
            _statusBanner.value = "Restore failed: ${it.message}"
        }
    }

    fun resetAllData() = viewModelScope.launch {
        dao.clearAllTablesData()
        settings.setBranding(InstituteBranding())
        _statusBanner.value = "All local data cleared."
    }
}
