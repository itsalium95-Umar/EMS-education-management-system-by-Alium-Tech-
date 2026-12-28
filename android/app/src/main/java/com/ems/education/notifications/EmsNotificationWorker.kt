package com.ems.education.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.ems.education.data.EmsDatabase
import com.ems.education.data.SettingsDataStore
import com.ems.education.model.AcademicLevels
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class EmsNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return Result.success()
            }

            val dao = EmsDatabase.getInstance(applicationContext).emsDao()
            val settings = SettingsDataStore(applicationContext)
            val prefs = settings.notificationPrefsFlow.first()
            val branding = settings.brandingFlow.first()

            val students = dao.getAllStudents()
            val fees = dao.getAllFees()
            val schedule = dao.getAllSchedule()
            val attendance = dao.getAllAttendance()
            val staff = dao.getAllStaff()
            val payroll = dao.getAllPayroll()

            val today = AcademicLevels.todayIso()
            val tomorrow = LocalDate.now().plusDays(1).toString()
            val month = AcademicLevels.currentMonthIso()

            val messages = mutableListOf<String>()
            if (prefs.feeDueEnabled && students.isNotEmpty()) {
                val paidIds = fees.filter { it.month == month }.map { it.studentId }.toSet()
                val due = students.count { it.monthlyFee > 0 && it.id !in paidIds }
                if (due > 0) messages += "$due monthly fee(s) pending for $month."
            }
            if (prefs.paperAlertEnabled) {
                val upcoming = schedule.count { it.date == today || it.date == tomorrow }
                if (upcoming > 0) messages += "$upcoming exam paper(s) scheduled today/tomorrow."
            }
            if (prefs.dailyAttendanceEnabled && students.isNotEmpty()) {
                val marked = attendance.filter { it.date == today }.map { it.studentId }.toSet()
                val unmarked = students.count { it.id !in marked }
                if (unmarked > 0) messages += "Attendance unmarked for $unmarked student(s) today."
            }
            if (prefs.staffPayrollEnabled && staff.isNotEmpty()) {
                val paidStaff = payroll.filter { it.month == month && it.status == "Paid" }.map { it.staffId }.toSet()
                val unpaid = staff.count { it.id !in paidStaff }
                if (unpaid > 0) messages += "$unpaid staff salary/salaries pending."
            }

            if (messages.isNotEmpty()) {
                showNotification(
                    applicationContext,
                    "${branding.name.ifBlank { "EMS" }} Daily Summary",
                    messages.joinToString(" • ")
                )
            }
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }

    companion object {
        private const val CHANNEL_ID = "ems_offline_alerts"

        fun schedulePeriodic(context: Context) {
            try {
                val req = PeriodicWorkRequestBuilder<EmsNotificationWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    "ems_daily_alerts",
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            } catch (_: Exception) {
            }
        }

        @SuppressLint("MissingPermission")
        fun showNotification(context: Context, title: String, body: String) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) return
                }

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "EMS Offline Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)

                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .build()
                nm.notify(1001, notification)
            } catch (_: Exception) {
            }
        }
    }
}
