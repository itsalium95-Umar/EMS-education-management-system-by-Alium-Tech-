package com.ems.education.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

enum class ThemeSkin(val key: String, val label: String) {
    AMOLED("amoled", "Pure AMOLED Black"),
    NAVY("navy", "Deep Navy Academic"),
    DAYLIGHT("daylight", "Arctic Daylight"),
    EMERALD("emerald", "Emerald Slate"),
    TWILIGHT("twilight", "Twilight Amethyst"),
    AMBER("amber", "Solar Amber Slate");

    companion object {
        fun fromKey(key: String?): ThemeSkin =
            entries.firstOrNull { it.key == key } ?: AMOLED
    }
}

enum class EducationSystem(val label: String) {
    PACTA("PACTA (KG–12)"),
    CAMBRIDGE("Cambridge O / A-Level")
}

object AcademicLevels {
    val pactaClasses = listOf(
        "KG / Prep", "1st", "2nd", "3rd", "4th", "5th",
        "6th", "7th", "8th", "9th", "10th",
        "11th (1st Year)", "12th (2nd Year)"
    )

    val cambridgeClasses = listOf(
        "O-Level Year 1", "O-Level Year 2", "O-Level Year 3",
        "AS-Level", "A2-Level"
    )

    fun classesFor(system: EducationSystem): List<String> =
        if (system == EducationSystem.PACTA) pactaClasses else cambridgeClasses

    fun groupsFor(system: EducationSystem, classLevel: String): List<String> {
        if (system == EducationSystem.CAMBRIDGE) {
            return listOf("Sciences", "Computer Science", "Commerce / Business", "Humanities")
        }
        return when (classLevel) {
            "9th", "10th" -> listOf("Science", "Arts")
            "11th (1st Year)", "12th (2nd Year)" -> listOf(
                "FSc Pre-Medical", "FSc Pre-Engineering", "ICS", "FA / Arts", "ICom"
            )
            else -> listOf("General")
        }
    }

    fun calculateGrade(percentage: Double): Pair<String, String> = when {
        percentage >= 90 -> "A+" to "Outstanding Performance"
        percentage >= 80 -> "A" to "Excellent Effort"
        percentage >= 70 -> "B" to "Very Good Progress"
        percentage >= 60 -> "C" to "Satisfactory Work"
        percentage >= 50 -> "D" to "Needs Improvement"
        percentage >= 40 -> "E" to "Marginal Pass — Extra Focus Needed"
        else -> "F" to "Needs Intensive Support & Retake"
    }

    fun todayIso(): String = LocalDate.now().toString()
    fun currentMonthIso(): String = YearMonth.now().toString()
    fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(12)}"
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rollNo: String,
    val system: String, // PACTA | CAMBRIDGE
    val classLevel: String,
    val groupName: String,
    val monthlyFee: Long,
    val address: String,
    val guardianName: String,
    val guardianPhone: String,
    val photoPath: String,
    val admissionDate: String,
    val createdAt: Long
)

@Entity(tableName = "fee_payments")
data class FeePaymentEntity(
    @PrimaryKey val id: String,
    val receiptNo: String,
    val studentId: String,
    val month: String, // YYYY-MM
    val amount: Long,
    val method: String, // Cash | Easypaisa | JazzCash | Bank
    val paidDate: String,
    val notes: String,
    val createdAt: Long
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val name: String,
    val designation: String,
    val subject: String,
    val phone: String,
    val address: String,
    val monthlySalary: Long,
    val joiningDate: String,
    val createdAt: Long
)

@Entity(tableName = "payroll")
data class PayrollEntity(
    @PrimaryKey val id: String,
    val staffId: String,
    val month: String,
    val amount: Long,
    val status: String, // Paid | Pending
    val paidDate: String,
    val method: String
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val system: String,
    val classLevel: String,
    val groupName: String,
    val maxMarks: Int
)

@Entity(tableName = "exam_schedule")
data class ExamScheduleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val examType: String = "Monthly Test",
    val system: String,
    val classLevel: String,
    val groupName: String,
    val subjectId: String,
    val subjectName: String,
    val date: String,
    val time: String,
    val duration: String = "2 Hours",
    val room: String,
    val totalMarks: Int = 100,
    val passingMarks: Int = 40,
    val syllabus: String = "",
    val status: String = "Scheduled" // Scheduled | Completed | Postponed
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey val id: String, // "${date}_${studentId}"
    val date: String,
    val studentId: String,
    val status: String // P | A | L
)

@Entity(tableName = "report_cards")
data class ReportCardEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val examTitle: String,
    val termDate: String,
    val scoresJson: String, // JSON array of {subjectId, subjectName, maxMarks, obtainedMarks}
    val totalMax: Int,
    val totalObtained: Int,
    val percentage: Double,
    val grade: String,
    val remarks: String,
    val createdAt: Long
)

data class ReportCardScore(
    val subjectId: String,
    val subjectName: String,
    val maxMarks: Int,
    val obtainedMarks: Int
)

data class InstituteBranding(
    val name: String = "EMS",
    val tagline: String = "Education Management System",
    val phone: String = "",
    val address: String = "",
    val logoPath: String = ""
)

data class NotificationPreferences(
    val feeDueEnabled: Boolean = true,
    val paperAlertEnabled: Boolean = true,
    val dailyAttendanceEnabled: Boolean = true,
    val staffPayrollEnabled: Boolean = true
)
