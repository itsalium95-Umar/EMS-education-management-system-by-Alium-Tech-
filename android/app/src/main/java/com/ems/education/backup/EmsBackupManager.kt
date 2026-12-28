package com.ems.education.backup

import android.content.Context
import android.net.Uri
import com.ems.education.data.EmsDao
import com.ems.education.data.SettingsDataStore
import com.ems.education.model.*
import org.json.JSONArray
import org.json.JSONObject

object EmsBackupManager {
    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        dao: EmsDao,
        branding: InstituteBranding,
        skin: ThemeSkin,
        defaultSystem: EducationSystem,
        notifPrefs: NotificationPreferences
    ) {
        val root = JSONObject().apply {
            put("app", "EMS-Android")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("theme", skin.key)
                put("defaultSystem", defaultSystem.name)
                put("name", branding.name)
                put("tagline", branding.tagline)
                put("phone", branding.phone)
                put("address", branding.address)
                put("logoPath", branding.logoPath)
                put("feeDueEnabled", notifPrefs.feeDueEnabled)
                put("paperAlertEnabled", notifPrefs.paperAlertEnabled)
                put("dailyAttendanceEnabled", notifPrefs.dailyAttendanceEnabled)
                put("staffPayrollEnabled", notifPrefs.staffPayrollEnabled)
            })
            put("students", JSONArray().apply {
                dao.getAllStudents().forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("name", s.name); put("rollNo", s.rollNo)
                        put("system", s.system); put("classLevel", s.classLevel); put("groupName", s.groupName)
                        put("monthlyFee", s.monthlyFee); put("address", s.address)
                        put("guardianName", s.guardianName); put("guardianPhone", s.guardianPhone)
                        put("photoPath", s.photoPath); put("admissionDate", s.admissionDate)
                        put("createdAt", s.createdAt)
                    })
                }
            })
            put("fees", JSONArray().apply {
                dao.getAllFees().forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id); put("receiptNo", f.receiptNo); put("studentId", f.studentId)
                        put("month", f.month); put("amount", f.amount); put("method", f.method)
                        put("paidDate", f.paidDate); put("notes", f.notes); put("createdAt", f.createdAt)
                    })
                }
            })
            put("staff", JSONArray().apply {
                dao.getAllStaff().forEach { st ->
                    put(JSONObject().apply {
                        put("id", st.id); put("name", st.name); put("designation", st.designation)
                        put("subject", st.subject); put("phone", st.phone); put("address", st.address)
                        put("monthlySalary", st.monthlySalary); put("joiningDate", st.joiningDate)
                        put("createdAt", st.createdAt)
                    })
                }
            })
            put("payroll", JSONArray().apply {
                dao.getAllPayroll().forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("staffId", p.staffId); put("month", p.month)
                        put("amount", p.amount); put("status", p.status); put("paidDate", p.paidDate)
                        put("method", p.method)
                    })
                }
            })
            put("subjects", JSONArray().apply {
                dao.getAllSubjects().forEach { sub ->
                    put(JSONObject().apply {
                        put("id", sub.id); put("name", sub.name); put("system", sub.system)
                        put("classLevel", sub.classLevel); put("groupName", sub.groupName)
                        put("maxMarks", sub.maxMarks)
                    })
                }
            })
            put("schedule", JSONArray().apply {
                dao.getAllSchedule().forEach { sch ->
                    put(JSONObject().apply {
                        put("id", sch.id); put("title", sch.title); put("examType", sch.examType)
                        put("system", sch.system); put("classLevel", sch.classLevel); put("groupName", sch.groupName)
                        put("subjectId", sch.subjectId); put("subjectName", sch.subjectName)
                        put("date", sch.date); put("time", sch.time); put("duration", sch.duration)
                        put("room", sch.room); put("totalMarks", sch.totalMarks)
                        put("passingMarks", sch.passingMarks); put("syllabus", sch.syllabus)
                        put("status", sch.status)
                    })
                }
            })
            put("attendance", JSONArray().apply {
                dao.getAllAttendance().forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("date", a.date); put("studentId", a.studentId)
                        put("status", a.status)
                    })
                }
            })
            put("reportCards", JSONArray().apply {
                dao.getAllReportCards().forEach { rc ->
                    put(JSONObject().apply {
                        put("id", rc.id); put("studentId", rc.studentId); put("examTitle", rc.examTitle)
                        put("termDate", rc.termDate); put("scoresJson", rc.scoresJson)
                        put("totalMax", rc.totalMax); put("totalObtained", rc.totalObtained)
                        put("percentage", rc.percentage); put("grade", rc.grade)
                        put("remarks", rc.remarks); put("createdAt", rc.createdAt)
                    })
                }
            })
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file.")
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        dao: EmsDao,
        settings: SettingsDataStore
    ): Int {
        val text = context.contentResolver.openInputStream(uri)?.use {
            it.bufferedReader().readText()
        } ?: error("Unable to read selected backup file.")

        val root = JSONObject(text)
        require(root.has("students")) { "Invalid EMS backup JSON file." }

        val students = buildList {
            val arr = root.getJSONArray("students")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(StudentEntity(
                    id = o.getString("id"), name = o.getString("name"), rollNo = o.optString("rollNo"),
                    system = o.optString("system", "PACTA"), classLevel = o.optString("classLevel"),
                    groupName = o.optString("groupName"), monthlyFee = o.optLong("monthlyFee"),
                    address = o.optString("address"), guardianName = o.optString("guardianName"),
                    guardianPhone = o.optString("guardianPhone"), photoPath = o.optString("photoPath"),
                    admissionDate = o.optString("admissionDate"), createdAt = o.optLong("createdAt")
                ))
            }
        }
        val fees = buildList {
            val arr = root.optJSONArray("fees") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(FeePaymentEntity(
                    id = o.getString("id"), receiptNo = o.getString("receiptNo"),
                    studentId = o.getString("studentId"), month = o.getString("month"),
                    amount = o.getLong("amount"), method = o.optString("method", "Cash"),
                    paidDate = o.optString("paidDate"), notes = o.optString("notes"),
                    createdAt = o.optLong("createdAt")
                ))
            }
        }
        val staff = buildList {
            val arr = root.optJSONArray("staff") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(StaffEntity(
                    id = o.getString("id"), name = o.getString("name"),
                    designation = o.optString("designation"), subject = o.optString("subject"),
                    phone = o.optString("phone"), address = o.optString("address"),
                    monthlySalary = o.optLong("monthlySalary"), joiningDate = o.optString("joiningDate"),
                    createdAt = o.optLong("createdAt")
                ))
            }
        }
        val payroll = buildList {
            val arr = root.optJSONArray("payroll") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(PayrollEntity(
                    id = o.getString("id"), staffId = o.getString("staffId"),
                    month = o.getString("month"), amount = o.optLong("amount"),
                    status = o.optString("status", "Pending"), paidDate = o.optString("paidDate"),
                    method = o.optString("method", "Cash")
                ))
            }
        }
        val subjects = buildList {
            val arr = root.optJSONArray("subjects") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(SubjectEntity(
                    id = o.getString("id"), name = o.getString("name"),
                    system = o.optString("system", "PACTA"), classLevel = o.optString("classLevel"),
                    groupName = o.optString("groupName"), maxMarks = o.optInt("maxMarks", 100)
                ))
            }
        }
        val schedule = buildList {
            val arr = root.optJSONArray("schedule") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(ExamScheduleEntity(
                    id = o.getString("id"), title = o.optString("title"),
                    examType = o.optString("examType", "Monthly Test"),
                    system = o.optString("system", "PACTA"), classLevel = o.optString("classLevel"),
                    groupName = o.optString("groupName"), subjectId = o.optString("subjectId"),
                    subjectName = o.optString("subjectName"), date = o.optString("date"),
                    time = o.optString("time"), duration = o.optString("duration", "2 Hours"),
                    room = o.optString("room"), totalMarks = o.optInt("totalMarks", 100),
                    passingMarks = o.optInt("passingMarks", 40), syllabus = o.optString("syllabus"),
                    status = o.optString("status", "Scheduled")
                ))
            }
        }
        val attendance = buildList {
            val arr = root.optJSONArray("attendance") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(AttendanceEntity(
                    id = o.getString("id"), date = o.optString("date"),
                    studentId = o.optString("studentId"), status = o.optString("status", "P")
                ))
            }
        }
        val reportCards = buildList {
            val arr = root.optJSONArray("reportCards") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(ReportCardEntity(
                    id = o.getString("id"), studentId = o.optString("studentId"),
                    examTitle = o.optString("examTitle"), termDate = o.optString("termDate"),
                    scoresJson = o.optString("scoresJson", "[]"), totalMax = o.optInt("totalMax"),
                    totalObtained = o.optInt("totalObtained"), percentage = o.optDouble("percentage"),
                    grade = o.optString("grade"), remarks = o.optString("remarks"),
                    createdAt = o.optLong("createdAt")
                ))
            }
        }

        dao.clearAllTablesData()
        dao.insertAllStudents(students)
        dao.insertAllFees(fees)
        dao.insertAllStaff(staff)
        dao.insertAllPayroll(payroll)
        dao.insertAllSubjects(subjects)
        dao.insertAllSchedule(schedule)
        dao.insertAllAttendance(attendance)
        dao.insertAllReportCards(reportCards)

        root.optJSONObject("settings")?.let { s ->
            settings.setTheme(ThemeSkin.fromKey(s.optString("theme")))
            settings.setDefaultSystem(
                if (s.optString("defaultSystem") == EducationSystem.CAMBRIDGE.name)
                    EducationSystem.CAMBRIDGE else EducationSystem.PACTA
            )
            settings.setBranding(
                InstituteBranding(
                    name = s.optString("name", "EMS"),
                    tagline = s.optString("tagline", "Education Management System"),
                    phone = s.optString("phone"),
                    address = s.optString("address"),
                    logoPath = s.optString("logoPath")
                )
            )
            settings.setNotificationPrefs(
                NotificationPreferences(
                    feeDueEnabled = s.optBoolean("feeDueEnabled", true),
                    paperAlertEnabled = s.optBoolean("paperAlertEnabled", true),
                    dailyAttendanceEnabled = s.optBoolean("dailyAttendanceEnabled", true),
                    staffPayrollEnabled = s.optBoolean("staffPayrollEnabled", true)
                )
            )
        }

        return students.size
    }
}
