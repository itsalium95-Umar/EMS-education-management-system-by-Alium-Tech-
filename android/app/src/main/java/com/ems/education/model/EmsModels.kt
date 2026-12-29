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

// Note: PACTA represents Punjab Board (PECTA / BISE) and is preserved for Room/DataStore compatibility
enum class EducationSystem(val shortLabel: String, val label: String) {
    PACTA("Punjab (PECTA)", "Punjab Board (PECTA)"),
    FEDERAL("Federal (FBISE)", "Federal Board (FBISE)"),
    CAMBRIDGE("Cambridge", "Cambridge O / A-Level");

    companion object {
        fun fromString(raw: String?): EducationSystem = when (raw?.trim()?.uppercase()) {
            "FEDERAL" -> FEDERAL
            "CAMBRIDGE" -> CAMBRIDGE
            else -> PACTA
        }
    }
}

data class DefaultSubjectTemplate(
    val name: String,
    val maxMarks: Int
)

object AcademicLevels {
    val examTypes = listOf(
        "Weekly Test",
        "Chapter Test",
        "Monthly Test",
        "Mid-Term",
        "Send-Up",
        "Pre-Board",
        "Final Term"
    )

    val pakClasses = listOf(
        "KG / Prep", "1st", "2nd", "3rd", "4th", "5th",
        "6th", "7th", "8th", "9th", "10th",
        "11th (1st Year)", "12th (2nd Year)"
    )

    val pactaClasses = pakClasses

    val cambridgeClasses = listOf(
        "O-Level Year 1", "O-Level Year 2", "O-Level Year 3",
        "AS-Level", "A2-Level"
    )

    fun classesFor(system: EducationSystem): List<String> =
        if (system == EducationSystem.CAMBRIDGE) cambridgeClasses else pakClasses

    fun groupsFor(system: EducationSystem, classLevel: String): List<String> {
        if (system == EducationSystem.CAMBRIDGE) {
            return listOf("Sciences (Bio/Chem/Phy)", "Computer Science", "Commerce / Business", "Humanities")
        }
        return when (classLevel) {
            "9th", "10th" -> listOf(
                "Matric Science (Biology)",
                "Matric Science (Computer)",
                "Matric Arts / Humanities"
            )
            "11th (1st Year)", "12th (2nd Year)" -> listOf(
                "FSc Pre-Medical",
                "FSc Pre-Engineering",
                "ICS (Physics)",
                "ICS (Statistics)",
                "I.Com",
                "FA (Arts)"
            )
            else -> listOf("General")
        }
    }

    fun normalizeGroup(system: EducationSystem, classLevel: String, rawGroup: String?): String {
        val valid = groupsFor(system, classLevel)
        val trimmed = rawGroup?.trim().orEmpty()
        if (trimmed in valid) return trimmed
        val g = trimmed.lowercase()
        if (system == EducationSystem.CAMBRIDGE) {
            return when {
                "science" in g -> valid[0]
                "comp" in g -> valid[1]
                "comm" in g || "bus" in g -> valid[2]
                "hum" in g || "art" in g -> valid[3]
                else -> valid.first()
            }
        }
        return when (classLevel) {
            "9th", "10th" -> when {
                g == "science" || "bio" in g -> "Matric Science (Biology)"
                "comp" in g || "cs" in g -> "Matric Science (Computer)"
                "art" in g || "hum" in g -> "Matric Arts / Humanities"
                else -> valid.first()
            }
            "11th (1st Year)", "12th (2nd Year)" -> when {
                "med" in g -> "FSc Pre-Medical"
                "eng" in g || "non" in g -> "FSc Pre-Engineering"
                "ics" in g -> if ("stat" in g) "ICS (Statistics)" else "ICS (Physics)"
                "com" in g -> "I.Com"
                "fa" in g || "art" in g -> "FA (Arts)"
                else -> valid.first()
            }
            else -> valid.first()
        }
    }

    fun defaultSubjectsFor(
        system: EducationSystem,
        classLevel: String,
        rawGroup: String
    ): List<DefaultSubjectTemplate> {
        val group = normalizeGroup(system, classLevel, rawGroup)

        if (system == EducationSystem.CAMBRIDGE) {
            val common = listOf(
                DefaultSubjectTemplate("English Language", 100),
                DefaultSubjectTemplate("Mathematics", 100),
                DefaultSubjectTemplate("Urdu", 100),
                DefaultSubjectTemplate("Islamiat", 100),
                DefaultSubjectTemplate("Pakistan Studies", 100)
            )
            return when {
                "Computer" in group -> common + listOf(
                    DefaultSubjectTemplate("Computer Science", 100),
                    DefaultSubjectTemplate("Physics", 100)
                )
                "Commerce" in group -> common + listOf(
                    DefaultSubjectTemplate("Accounting", 100),
                    DefaultSubjectTemplate("Business Studies", 100),
                    DefaultSubjectTemplate("Economics", 100)
                )
                "Humanities" in group -> common + listOf(
                    DefaultSubjectTemplate("Sociology", 100),
                    DefaultSubjectTemplate("Economics", 100)
                )
                else -> common + listOf(
                    DefaultSubjectTemplate("Biology", 100),
                    DefaultSubjectTemplate("Physics", 100),
                    DefaultSubjectTemplate("Chemistry", 100)
                )
            }
        }

        if (classLevel == "9th" || classLevel == "10th") {
            val isPunjab = system == EducationSystem.PACTA
            val base = buildList {
                add(DefaultSubjectTemplate("English", 75))
                add(DefaultSubjectTemplate("Urdu", 75))
                add(DefaultSubjectTemplate("Islamiat (Compulsory)", if (isPunjab) 100 else 50))
                add(DefaultSubjectTemplate("Pakistan Studies", 50))
                if (isPunjab) add(DefaultSubjectTemplate("Tarjuma-tul-Quran", 50))
            }
            return when (group) {
                "Matric Science (Biology)" -> base + listOf(
                    DefaultSubjectTemplate("Mathematics", 75),
                    DefaultSubjectTemplate("Physics", 60),
                    DefaultSubjectTemplate("Chemistry", 60),
                    DefaultSubjectTemplate("Biology", 60)
                )
                "Matric Science (Computer)" -> base + listOf(
                    DefaultSubjectTemplate("Mathematics", 75),
                    DefaultSubjectTemplate("Physics", 60),
                    DefaultSubjectTemplate("Chemistry", 60),
                    DefaultSubjectTemplate("Computer Science", 50)
                )
                else -> base + listOf(
                    DefaultSubjectTemplate("General Mathematics", 75),
                    DefaultSubjectTemplate("General Science", 75),
                    DefaultSubjectTemplate("Education", 75),
                    DefaultSubjectTemplate("Civics / Home Economics", 75)
                )
            }
        }

        if (classLevel == "11th (1st Year)" || classLevel == "12th (2nd Year)") {
            val isFirstYear = classLevel == "11th (1st Year)"
            val compulsory = buildList {
                add(DefaultSubjectTemplate("English", 100))
                add(DefaultSubjectTemplate("Urdu", 100))
                add(
                    if (isFirstYear) DefaultSubjectTemplate("Islamiat (Compulsory)", 50)
                    else DefaultSubjectTemplate("Pakistan Studies", 50)
                )
                if (system == EducationSystem.PACTA) {
                    add(DefaultSubjectTemplate("Tarjuma-tul-Quran", 50))
                }
            }
            return when (group) {
                "FSc Pre-Medical" -> compulsory + listOf(
                    DefaultSubjectTemplate("Biology", 85),
                    DefaultSubjectTemplate("Physics", 85),
                    DefaultSubjectTemplate("Chemistry", 85)
                )
                "FSc Pre-Engineering" -> compulsory + listOf(
                    DefaultSubjectTemplate("Mathematics", 100),
                    DefaultSubjectTemplate("Physics", 85),
                    DefaultSubjectTemplate("Chemistry", 85)
                )
                "ICS (Physics)" -> compulsory + listOf(
                    DefaultSubjectTemplate("Computer Science", 75),
                    DefaultSubjectTemplate("Mathematics", 100),
                    DefaultSubjectTemplate("Physics", 85)
                )
                "ICS (Statistics)" -> compulsory + listOf(
                    DefaultSubjectTemplate("Computer Science", 75),
                    DefaultSubjectTemplate("Mathematics", 100),
                    DefaultSubjectTemplate("Statistics", 85)
                )
                "I.Com" -> compulsory + listOf(
                    DefaultSubjectTemplate("Principles of Accounting", 100),
                    DefaultSubjectTemplate("Principles of Economics", 75),
                    DefaultSubjectTemplate(if (isFirstYear) "Principles of Commerce" else "Commercial Geography", 75),
                    DefaultSubjectTemplate(if (isFirstYear) "Business Mathematics" else "Banking & Statistics", 50)
                )
                else -> compulsory + listOf(
                    DefaultSubjectTemplate("Civics", 100),
                    DefaultSubjectTemplate("Education", 100),
                    DefaultSubjectTemplate("Islamic Studies (Elective)", 100)
                )
            }
        }

        if (classLevel in listOf("6th", "7th", "8th")) {
            return listOf(
                DefaultSubjectTemplate("English", 100),
                DefaultSubjectTemplate("Urdu", 100),
                DefaultSubjectTemplate("Mathematics", 100),
                DefaultSubjectTemplate("General Science", 100),
                DefaultSubjectTemplate("Computer Science", 50),
                DefaultSubjectTemplate("Islamiat", 50),
                DefaultSubjectTemplate("History & Geography", 75)
            )
        }

        return listOf(
            DefaultSubjectTemplate("English", 100),
            DefaultSubjectTemplate("Urdu", 100),
            DefaultSubjectTemplate("Mathematics", 100),
            DefaultSubjectTemplate("General Knowledge / Science", 100),
            DefaultSubjectTemplate("Islamiat", 50)
        )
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

    fun formatOrdinal(rank: Int): String {
        val mod100 = rank % 100
        if (mod100 in 11..13) return "${rank}th"
        return when (rank % 10) {
            1 -> "${rank}st"
            2 -> "${rank}nd"
            3 -> "${rank}rd"
            else -> "${rank}th"
        }
    }

    fun todayIso(): String = runCatching { LocalDate.now().toString() }.getOrDefault("2026-01-01")
    fun currentMonthIso(): String = runCatching { YearMonth.now().toString() }.getOrDefault("2026-01")
    fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(12)}"
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rollNo: String,
    val system: String, // PACTA | FEDERAL | CAMBRIDGE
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
    val scoresJson: String, // JSON array of {subjectId, subjectName, maxMarks, obtainedMarks, passingMarks?, isAbsent?}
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
    val obtainedMarks: Int,
    val passingMarks: Int = 0,
    val isAbsent: Boolean = false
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
