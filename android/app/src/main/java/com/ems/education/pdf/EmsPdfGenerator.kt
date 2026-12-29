package com.ems.education.pdf

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.ems.education.R
import com.ems.education.model.*
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object EmsPdfGenerator {
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val LANDSCAPE_WIDTH = 842
    private const val LANDSCAPE_HEIGHT = 595

    data class PdfTableColumn(
        val title: String,
        val weight: Float,
        val alignRight: Boolean = false
    )

    data class PdfTableSection(
        val title: String,
        val subtitle: String = "",
        val columns: List<PdfTableColumn>,
        val rows: List<List<String>>
    )

    fun generateStudentFullRecord(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        attendance: List<AttendanceEntity>,
        fees: List<FeePaymentEntity>,
        reportCards: List<ReportCardEntity>
    ): File {
        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            var canvas = page.canvas
            val sysLabel = EducationSystem.fromString(student.system).shortLabel

            var y = drawHeader(canvas, branding, "STUDENT FULL RECORD", "Roll #${student.rollNo.ifBlank { "N/A" }} | $sysLabel")

            val boxPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
            val borderPaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 108f, 8f, 8f, boxPaint)
            canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 108f, 8f, 8f, borderPaint)

            val photoDrawn = drawImageFile(canvas, student.photoPath, 46f, y + 12f, 76f, 84f)
            if (!photoDrawn) {
                val phPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
                canvas.drawRoundRect(46f, y + 12f, 122f, y + 96f, 6f, 6f, phPaint)
                val initPaint = textPaint(24f, true, Color.rgb(71, 85, 105)).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText(student.name.take(1).uppercase().ifBlank { "S" }, 84f, y + 62f, initPaint)
            }

            val infoX = 136f
            canvas.drawText(student.name.take(36), infoX, y + 26f, textPaint(15f, true, Color.rgb(15, 23, 42)))
            canvas.drawText("Class: ${student.classLevel} (${student.groupName})  |  $sysLabel", infoX, y + 44f, textPaint(10f, false, Color.rgb(51, 65, 85)))
            canvas.drawText("Roll No: ${student.rollNo.ifBlank { "-" }}  |  Monthly Fee: Rs ${student.monthlyFee}", infoX, y + 60f, textPaint(10f, false, Color.rgb(51, 65, 85)))
            canvas.drawText("Guardian: ${student.guardianName.ifBlank { "-" }}  |  Phone: ${student.guardianPhone}", infoX, y + 76f, textPaint(10f, false, Color.rgb(51, 65, 85)))
            canvas.drawText("Address: ${student.address.ifBlank { "-" }.take(46)}", infoX, y + 92f, textPaint(10f, false, Color.rgb(51, 65, 85)))
            y += 124f

            // Attendance Summary
            val stAtt = attendance.filter { it.studentId == student.id }
            val pCount = stAtt.count { it.status == "P" }
            val aCount = stAtt.count { it.status == "A" }
            val lCount = stAtt.count { it.status == "L" }
            val pct = if (stAtt.isNotEmpty()) (((pCount + lCount * 0.5) / stAtt.size) * 100).toInt() else 0

            y = drawSectionTitle(canvas, y, "1. Attendance Summary")
            canvas.drawText("Present: $pCount   |   Absent: $aCount   |   Late: $lCount   |   Rate: $pct%", 40f, y + 14f, textPaint(11f, true, Color.rgb(15, 23, 42)))
            y += 32f

            // Fee History
            val stFees = fees.filter { it.studentId == student.id }.sortedByDescending { it.paidDate }
            val totalPaid = stFees.sumOf { it.amount }
            y = drawSectionTitle(canvas, y, "2. Fee History (Total Paid: Rs $totalPaid)")
            if (stFees.isEmpty()) {
                canvas.drawText("No fee payments recorded yet.", 40f, y + 14f, textPaint(10f, false, Color.rgb(100, 116, 139)))
                y += 28f
            } else {
                for (f in stFees) {
                    if (y > A4_HEIGHT - 80) {
                        drawFooter(canvas, branding, pageNum)
                        doc.finishPage(page)
                        pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = drawHeader(canvas, branding, "STUDENT FULL RECORD", student.name)
                    }
                    canvas.drawText("${f.receiptNo}  |  ${f.month}  |  ${f.paidDate}  |  ${f.method}", 40f, y + 12f, textPaint(10f, false, Color.rgb(30, 41, 59)))
                    canvas.drawText("Rs ${f.amount}", A4_WIDTH - 40f, y + 12f, textPaint(10f, true, Color.rgb(22, 163, 74)).apply { textAlign = Paint.Align.RIGHT })
                    y += 18f
                }
                y += 10f
            }

            // Exam Results
            val stReports = reportCards.filter { it.studentId == student.id }.sortedByDescending { it.createdAt }
            if (y > A4_HEIGHT - 110) {
                drawFooter(canvas, branding, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, branding, "STUDENT FULL RECORD", student.name)
            }
            y = drawSectionTitle(canvas, y, "3. Exam & Report Card Results")
            if (stReports.isEmpty()) {
                canvas.drawText("No report cards saved yet.", 40f, y + 14f, textPaint(10f, false, Color.rgb(100, 116, 139)))
            } else {
                for (rc in stReports) {
                    if (y > A4_HEIGHT - 90) {
                        drawFooter(canvas, branding, pageNum)
                        doc.finishPage(page)
                        pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = drawHeader(canvas, branding, "STUDENT FULL RECORD", student.name)
                    }
                    canvas.drawText(
                        "${rc.examTitle} (${rc.termDate}) — ${rc.totalObtained}/${rc.totalMax} (${String.format(Locale.US, "%.1f", rc.percentage)}%) | Grade ${rc.grade}",
                        40f, y + 14f, textPaint(10.5f, true, Color.rgb(15, 23, 42))
                    )
                    y += 22f
                }
            }

            drawFooter(canvas, branding, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "${safeName(student.name)}_Full_Record.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    fun generateFeeReceipt(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        fee: FeePaymentEntity
    ): File {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
            val canvas = page.canvas
            val sysLabel = EducationSystem.fromString(student.system).shortLabel

            var y = drawHeader(canvas, branding, "OFFICIAL FEE RECEIPT", "Receipt #${fee.receiptNo}")
            val rows = listOf(
                "Receipt Number" to fee.receiptNo,
                "Payment Date" to fee.paidDate,
                "Fee Month" to fee.month,
                "Student Name" to student.name,
                "Roll Number" to student.rollNo.ifBlank { "-" },
                "Class / Stream" to "${student.classLevel} (${student.groupName}) — $sysLabel",
                "Guardian" to "${student.guardianName} (${student.guardianPhone})",
                "Payment Method" to fee.method,
                "Amount Paid" to "Rs ${fee.amount}",
                "Status" to "PAID"
            )
            for ((k, v) in rows) {
                canvas.drawText(k, 44f, y + 14f, textPaint(10.5f, true, Color.rgb(71, 85, 105)))
                canvas.drawText(v.take(42), A4_WIDTH - 44f, y + 14f, textPaint(10.5f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
                y += 24f
            }

            drawFooter(canvas, branding, 1)
            doc.finishPage(page)
            return writePdfFile(context, doc, "Fee_Receipt_${safeName(fee.receiptNo)}.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    fun generateReportCard(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        reportCard: ReportCardEntity,
        attendance: List<AttendanceEntity> = emptyList()
    ): File {
        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            var canvas = page.canvas
            val sysLabel = EducationSystem.fromString(student.system).shortLabel

            var y = drawHeader(canvas, branding, "ACADEMIC REPORT CARD", "${reportCard.examTitle} | ${reportCard.termDate}")
            canvas.drawText("Student: ${student.name}   |   Roll #${student.rollNo.ifBlank { "-" }}", 40f, y + 14f, textPaint(12f, true, Color.rgb(15, 23, 42)))
            canvas.drawText("Class: ${student.classLevel} (${student.groupName}) — $sysLabel", 40f, y + 32f, textPaint(10f, false, Color.rgb(51, 65, 85)))

            val stAtt = attendance.filter { it.studentId == student.id }
            if (stAtt.isNotEmpty()) {
                val pCount = stAtt.count { it.status == "P" }
                val aCount = stAtt.count { it.status == "A" }
                val lCount = stAtt.count { it.status == "L" }
                val attPct = (((pCount + lCount * 0.5) / stAtt.size) * 100).toInt()
                canvas.drawText("Attendance: $attPct% (${pCount}P / ${aCount}A / ${lCount}L)", 40f, y + 48f, textPaint(9.5f, false, Color.rgb(71, 85, 105)))
                y += 66f
            } else {
                y += 50f
            }

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
                c.drawRect(36f, topY, A4_WIDTH - 36f, topY + 22f, headerBand)
                c.drawText("Subject", 44f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Max", 310f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Pass", 365f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Obtained", 435f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("%", 490f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Grade", A4_WIDTH - 44f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                return topY + 28f
            }

            y = drawTableHeader(canvas, y)
            val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }

            val scores = runCatching { JSONArray(reportCard.scoresJson) }.getOrElse { JSONArray() }
            for (i in 0 until scores.length()) {
                val obj = scores.optJSONObject(i) ?: continue
                if (y > A4_HEIGHT - 110f) {
                    drawFooter(canvas, branding, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(canvas, branding, "ACADEMIC REPORT CARD", reportCard.examTitle)
                    y = drawTableHeader(canvas, y)
                }
                val sName = obj.optString("subjectName", "Subject")
                val maxM = obj.optInt("maxMarks", 100).coerceAtLeast(1)
                val passM = obj.optInt("passingMarks", kotlin.math.round(maxM * 0.4).toInt())
                val isAbsent = obj.optBoolean("isAbsent", false)
                val obtM = obj.optInt("obtainedMarks", 0).coerceIn(0, maxM)
                val subPct = (obtM.toDouble() / maxM) * 100.0
                val (subGrade, _) = AcademicLevels.calculateGrade(subPct)
                val failed = isAbsent || obtM < passM

                canvas.drawText(sName.take(30), 44f, y + 12f, textPaint(10f, false, Color.rgb(15, 23, 42)))
                canvas.drawText("$maxM", 310f, y + 12f, textPaint(10f, false, Color.rgb(51, 65, 85)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText("$passM", 365f, y + 12f, textPaint(10f, false, Color.rgb(100, 116, 139)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText(
                    if (isAbsent) "AB" else "$obtM",
                    435f, y + 12f,
                    textPaint(10f, true, if (isAbsent) Color.rgb(220, 38, 38) else Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT }
                )
                canvas.drawText(
                    if (isAbsent) "—" else "${String.format(Locale.US, "%.1f", subPct)}%",
                    490f, y + 12f,
                    textPaint(10f, false, Color.rgb(51, 65, 85)).apply { textAlign = Paint.Align.RIGHT }
                )
                canvas.drawText(
                    if (isAbsent) "AB" else subGrade,
                    A4_WIDTH - 44f, y + 12f,
                    textPaint(10f, true, if (failed) Color.rgb(220, 38, 38) else Color.rgb(2, 132, 199)).apply { textAlign = Paint.Align.RIGHT }
                )
                canvas.drawLine(36f, y + 18f, A4_WIDTH - 36f, y + 18f, linePaint)
                y += 22f
            }

            if (y > A4_HEIGHT - 120f) {
                drawFooter(canvas, branding, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, branding, "ACADEMIC REPORT CARD", reportCard.examTitle)
            }

            y += 14f
            canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 54f, 6f, 6f, Paint().apply { color = Color.rgb(241, 245, 249) })
            canvas.drawText(
                "Total: ${reportCard.totalObtained}/${reportCard.totalMax}   |   Percentage: ${String.format(Locale.US, "%.1f", reportCard.percentage)}%   |   Grade: ${reportCard.grade}",
                46f, y + 22f,
                textPaint(11.5f, true, if (reportCard.grade == "F") Color.rgb(220, 38, 38) else Color.rgb(2, 132, 199))
            )
            canvas.drawText("Remarks: ${reportCard.remarks}", 46f, y + 40f, textPaint(9.5f, false, Color.rgb(51, 65, 85)))

            y += 88f
            val sigLine = Paint().apply { color = Color.rgb(148, 163, 184); strokeWidth = 1f }
            canvas.drawLine(46f, y, 200f, y, sigLine)
            canvas.drawLine(A4_WIDTH - 200f, y, A4_WIDTH - 46f, y, sigLine)
            canvas.drawText("Class Teacher Signature", 123f, y + 14f, textPaint(9f, false, Color.rgb(71, 85, 105)).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText("Principal Signature & Stamp", A4_WIDTH - 123f, y + 14f, textPaint(9f, false, Color.rgb(71, 85, 105)).apply { textAlign = Paint.Align.CENTER })

            drawFooter(canvas, branding, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "Report_Card_${safeName(student.name)}.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    fun generateDateSheet(
        context: Context,
        branding: InstituteBranding,
        items: List<ExamScheduleEntity>,
        filterLabel: String
    ): File {
        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            var canvas = page.canvas

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
                c.drawRect(36f, topY, A4_WIDTH - 36f, topY + 22f, headerBand)
                c.drawText("Date & Time", 42f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Class", 170f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Subject & Syllabus", 275f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Marks / Room", A4_WIDTH - 42f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                return topY + 28f
            }

            var y = drawHeader(canvas, branding, "EXAM DATE SHEET", filterLabel)
            y = drawTableHeader(canvas, y)

            val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }
            for (item in items.sortedWith(compareBy<ExamScheduleEntity> { it.date }.thenBy { it.time })) {
                if (y > A4_HEIGHT - 85f) {
                    drawFooter(canvas, branding, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(canvas, branding, "EXAM DATE SHEET", filterLabel)
                    y = drawTableHeader(canvas, y)
                }
                canvas.drawText("${item.date} · ${item.time}", 42f, y + 12f, textPaint(9.5f, true, Color.rgb(2, 132, 199)))
                canvas.drawText("${item.duration} (${item.examType})", 42f, y + 24f, textPaint(8.5f, false, Color.rgb(100, 116, 139)))
                canvas.drawText("${item.classLevel} (${item.groupName})".take(20), 170f, y + 14f, textPaint(9.5f, false, Color.rgb(15, 23, 42)))
                canvas.drawText(item.subjectName.take(24), 275f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)))
                canvas.drawText((item.syllabus.ifBlank { item.title }).take(28), 275f, y + 24f, textPaint(8.5f, false, Color.rgb(71, 85, 105)))
                val rightText = "${item.totalMarks}M (Pass ${item.passingMarks})${if (item.room.isNotBlank()) " · ${item.room}" else ""}"
                canvas.drawText(rightText, A4_WIDTH - 42f, y + 14f, textPaint(9f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawLine(36f, y + 30f, A4_WIDTH - 36f, y + 30f, linePaint)
                y += 34f
            }

            drawFooter(canvas, branding, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "Date_Sheet_${safeName(filterLabel)}.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    data class TestResultPdfRow(
        val student: StudentEntity,
        val obtainedMarks: Int,
        val passed: Boolean,
        val isAbsent: Boolean = false
    )

    fun generateTestResultSheet(
        context: Context,
        branding: InstituteBranding,
        paper: ExamScheduleEntity,
        results: List<TestResultPdfRow>
    ): File {
        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            var canvas = page.canvas

            val maxM = paper.totalMarks.coerceAtLeast(1)
            val appeared = results.filter { !it.isAbsent }
            val absentCount = results.size - appeared.size
            val passedCount = appeared.count { it.passed }
            val highest = appeared.maxOfOrNull { it.obtainedMarks } ?: 0
            val avgPct = if (appeared.isNotEmpty()) {
                appeared.sumOf { (it.obtainedMarks.toDouble() / maxM) * 100.0 } / appeared.size
            } else 0.0

            val distinctScores = appeared.map { it.obtainedMarks }.distinct().sortedDescending()
            fun rankFor(r: TestResultPdfRow): String {
                if (r.isAbsent) return "—"
                val idx = distinctScores.indexOf(r.obtainedMarks)
                return if (idx >= 0) AcademicLevels.formatOrdinal(idx + 1) else "—"
            }

            var y = drawHeader(canvas, branding, "TEST RESULT SHEET", "${paper.subjectName} | ${paper.classLevel}")
            canvas.drawText(
                "${paper.title} (${paper.examType}) — Date: ${paper.date} | Max: $maxM | Pass: ${paper.passingMarks}",
                40f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42))
            )
            canvas.drawText(
                "Appeared: ${appeared.size} | Absent: $absentCount | Passed: $passedCount | Highest: $highest/$maxM | Avg: ${String.format(Locale.US, "%.1f", avgPct)}%",
                40f, y + 26f, textPaint(9.5f, false, Color.rgb(51, 65, 85))
            )
            y += 40f

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
                c.drawRect(36f, topY, A4_WIDTH - 36f, topY + 22f, headerBand)
                c.drawText("Pos", 42f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Roll #", 80f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Student Name", 136f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Marks", 390f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Grade", 460f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Result", A4_WIDTH - 42f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                return topY + 28f
            }
            y = drawTableHeader(canvas, y)

            val ordered = results.sortedWith(
                compareBy<TestResultPdfRow> { it.isAbsent }
                    .thenByDescending { it.obtainedMarks }
                    .thenBy { it.student.name }
            )

            for (row in ordered) {
                if (y > A4_HEIGHT - 80f) {
                    drawFooter(canvas, branding, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(canvas, branding, "TEST RESULT SHEET", paper.subjectName)
                    y = drawTableHeader(canvas, y)
                }
                val pct = (row.obtainedMarks.toDouble() / maxM) * 100.0
                val (grade, _) = AcademicLevels.calculateGrade(pct)
                canvas.drawText(rankFor(row), 42f, y + 12f, textPaint(9.5f, true, Color.rgb(2, 132, 199)))
                canvas.drawText(row.student.rollNo.ifBlank { "-" }, 80f, y + 12f, textPaint(9.5f, false, Color.rgb(51, 65, 85)))
                canvas.drawText(row.student.name.take(28), 136f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)))
                canvas.drawText(
                    if (row.isAbsent) "AB / $maxM" else "${row.obtainedMarks} / $maxM",
                    390f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT }
                )
                canvas.drawText(if (row.isAbsent) "AB" else grade, 460f, y + 12f, textPaint(10f, false, Color.rgb(51, 65, 85)).apply { textAlign = Paint.Align.RIGHT })
                val (resText, resColor) = when {
                    row.isAbsent -> "ABSENT" to Color.rgb(217, 119, 6)
                    row.passed -> "PASS" to Color.rgb(22, 163, 74)
                    else -> "FAIL" to Color.rgb(220, 38, 38)
                }
                canvas.drawText(resText, A4_WIDTH - 42f, y + 12f, textPaint(9.5f, true, resColor).apply { textAlign = Paint.Align.RIGHT })
                y += 20f
            }

            drawFooter(canvas, branding, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "Test_Result_${safeName(paper.subjectName)}_${safeName(paper.date)}.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    fun generateAttendanceReport(
        context: Context,
        branding: InstituteBranding,
        classLabel: String,
        monthIso: String,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>
    ): File {
        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            var canvas = page.canvas

            val studentIds = students.map { it.id }.toSet()
            val monthLogs = attendance.filter { it.date.startsWith(monthIso) && it.studentId in studentIds }
            val daysMarked = monthLogs.map { it.date }.distinct().size
            val totalP = monthLogs.count { it.status == "P" }
            val totalA = monthLogs.count { it.status == "A" }
            val totalL = monthLogs.count { it.status == "L" }
            val overallRate = if (monthLogs.isNotEmpty()) (((totalP + totalL * 0.5) / monthLogs.size) * 100).toInt() else 0

            var y = drawHeader(canvas, branding, "ATTENDANCE REPORT", "$classLabel | $monthIso")
            canvas.drawText(
                "$classLabel — Month: $monthIso | Days Marked: $daysMarked | P: $totalP | A: $totalA | L: $totalL | Rate: $overallRate%",
                40f, y + 14f, textPaint(9.5f, true, Color.rgb(15, 23, 42))
            )
            y += 30f

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
                c.drawRect(36f, topY, A4_WIDTH - 36f, topY + 22f, headerBand)
                c.drawText("Roll #", 42f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("Student Name", 110f, topY + 15f, textPaint(9f, true, Color.WHITE))
                c.drawText("P", 340f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("A", 385f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("L", 430f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Rate", 490f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Status", A4_WIDTH - 42f, topY + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
                return topY + 28f
            }
            y = drawTableHeader(canvas, y)
            val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }

            for (stu in students) {
                if (y > A4_HEIGHT - 80f) {
                    drawFooter(canvas, branding, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = drawHeader(canvas, branding, "ATTENDANCE REPORT", "$classLabel | $monthIso")
                    y = drawTableHeader(canvas, y)
                }
                val logs = monthLogs.filter { it.studentId == stu.id }
                val pCount = logs.count { it.status == "P" }
                val aCount = logs.count { it.status == "A" }
                val lCount = logs.count { it.status == "L" }
                val rate = if (logs.isNotEmpty()) (((pCount + lCount * 0.5) / logs.size) * 100).toInt() else 0
                val standing = if (logs.isEmpty()) "N/A" else if (rate >= 75) "GOOD" else "LOW"

                canvas.drawText(stu.rollNo.ifBlank { "-" }, 42f, y + 12f, textPaint(9.5f, false, Color.rgb(51, 65, 85)))
                canvas.drawText(stu.name.take(30), 110f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)))
                canvas.drawText("$pCount", 340f, y + 12f, textPaint(10f, true, Color.rgb(22, 163, 74)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText("$aCount", 385f, y + 12f, textPaint(10f, true, Color.rgb(220, 38, 38)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText("$lCount", 430f, y + 12f, textPaint(10f, true, Color.rgb(217, 119, 6)).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawText(if (logs.isNotEmpty()) "$rate%" else "—", 490f, y + 12f, textPaint(10f, false, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
                val stColor = when (standing) {
                    "GOOD" -> Color.rgb(22, 163, 74)
                    "LOW" -> Color.rgb(220, 38, 38)
                    else -> Color.rgb(100, 116, 139)
                }
                canvas.drawText(standing, A4_WIDTH - 42f, y + 12f, textPaint(9.5f, true, stColor).apply { textAlign = Paint.Align.RIGHT })
                canvas.drawLine(36f, y + 18f, A4_WIDTH - 36f, y + 18f, linePaint)
                y += 22f
            }

            drawFooter(canvas, branding, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "Attendance_${safeName(classLabel)}_${safeName(monthIso)}.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    fun sharePdf(context: Context, file: File, summaryText: String) {
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, summaryText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF via WhatsApp or App"))
        } catch (_: Exception) {
        }
    }

    fun generateLandscapeReport(
        context: Context,
        branding: InstituteBranding,
        reportTitle: String,
        reportSubtitle: String,
        sections: List<PdfTableSection>,
        fileNamePrefix: String
    ): File {
        val doc = PdfDocument()
        try {
            val margin = 28f
            val usableWidth = LANDSCAPE_WIDTH - margin * 2f
            val generatedDate = AcademicLevels.todayIso()
            var pageNum = 1
            var page = doc.startPage(
                PdfDocument.PageInfo.Builder(LANDSCAPE_WIDTH, LANDSCAPE_HEIGHT, pageNum).create()
            )
            var canvas = page.canvas
            var y = drawLandscapeHeader(context, canvas, branding, reportTitle, reportSubtitle, generatedDate)

            fun startNewPage() {
                drawLandscapeFooter(canvas, branding, generatedDate, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(
                    PdfDocument.PageInfo.Builder(LANDSCAPE_WIDTH, LANDSCAPE_HEIGHT, pageNum).create()
                )
                canvas = page.canvas
                y = drawLandscapeHeader(context, canvas, branding, reportTitle, reportSubtitle, generatedDate)
            }

            val linePaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 0.8f
            }
            val zebraPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
            val sectionBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
            val headerBandPaint = Paint().apply { color = Color.rgb(10, 22, 46) }

            sections.forEachIndexed { secIdx, section ->
                if (secIdx > 0) {
                    if (y > LANDSCAPE_HEIGHT - 130f) {
                        startNewPage()
                    } else {
                        y += 14f
                    }
                }

                // Section Title Bar
                canvas.drawRoundRect(margin, y, LANDSCAPE_WIDTH - margin, y + 22f, 4f, 4f, sectionBgPaint)
                canvas.drawText(
                    section.title,
                    margin + 8f,
                    y + 15f,
                    textPaint(10.5f, true, Color.rgb(15, 23, 42))
                )
                if (section.subtitle.isNotBlank()) {
                    canvas.drawText(
                        section.subtitle.take(70),
                        LANDSCAPE_WIDTH - margin - 8f,
                        y + 15f,
                        textPaint(8.5f, false, Color.rgb(71, 85, 105)).apply { textAlign = Paint.Align.RIGHT }
                    )
                }
                y += 28f

                val totalWeight = section.columns.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
                val colWidths = section.columns.map { (it.weight / totalWeight) * usableWidth }

                fun drawColHeader(topY: Float): Float {
                    canvas.drawRect(margin, topY, LANDSCAPE_WIDTH - margin, topY + 20f, headerBandPaint)
                    var curX = margin
                    section.columns.forEachIndexed { i, col ->
                        val cw = colWidths[i]
                        val p = textPaint(8.5f, true, Color.WHITE).apply {
                            textAlign = if (col.alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
                        }
                        val fitted = fitPdfText(col.title, p, cw - 8f)
                        val tx = if (col.alignRight) curX + cw - 4f else curX + 4f
                        canvas.drawText(fitted, tx, topY + 13.5f, p)
                        curX += cw
                    }
                    return topY + 22f
                }

                if (y > LANDSCAPE_HEIGHT - 80f) {
                    startNewPage()
                }
                y = drawColHeader(y)

                if (section.rows.isEmpty()) {
                    canvas.drawText(
                        "No records found for current filter.",
                        margin + 8f,
                        y + 14f,
                        textPaint(9f, false, Color.rgb(100, 116, 139))
                    )
                    y += 22f
                } else {
                    section.rows.forEachIndexed { rowIdx, cells ->
                        if (y > LANDSCAPE_HEIGHT - 54f) {
                            startNewPage()
                            canvas.drawText(
                                "${section.title} (cont.)",
                                margin + 4f,
                                y + 10f,
                                textPaint(9f, true, Color.rgb(71, 85, 105))
                            )
                            y += 14f
                            y = drawColHeader(y)
                        }
                        if (rowIdx % 2 == 1) {
                            canvas.drawRect(margin, y, LANDSCAPE_WIDTH - margin, y + 18f, zebraPaint)
                        }
                        var curX = margin
                        section.columns.forEachIndexed { colIdx, col ->
                            val cw = colWidths[colIdx]
                            val rawVal = cells.getOrNull(colIdx).orEmpty()
                            val cellPaint = textPaint(
                                8.5f,
                                colIdx == 0,
                                if (colIdx == 0) Color.rgb(15, 23, 42) else Color.rgb(51, 65, 85)
                            ).apply {
                                textAlign = if (col.alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
                            }
                            val fitted = fitPdfText(rawVal, cellPaint, cw - 8f)
                            val tx = if (col.alignRight) curX + cw - 4f else curX + 4f
                            canvas.drawText(fitted, tx, y + 12.5f, cellPaint)
                            curX += cw
                        }
                        canvas.drawLine(margin, y + 18f, LANDSCAPE_WIDTH - margin, y + 18f, linePaint)
                        y += 18f
                    }
                }
            }

            drawLandscapeFooter(canvas, branding, generatedDate, pageNum)
            doc.finishPage(page)
            return writePdfFile(context, doc, "${safeName(fileNamePrefix)}_$generatedDate.pdf")
        } finally {
            runCatching { doc.close() }
        }
    }

    private fun fitPdfText(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 4f || text.isEmpty()) return ""
        val clean = text.replace('\n', ' ').trim()
        if (paint.measureText(clean) <= maxWidth) return clean
        val ellipsis = "…"
        val ellW = paint.measureText(ellipsis)
        val count = paint.breakText(clean, true, (maxWidth - ellW).coerceAtLeast(1f), null)
        return if (count > 0) clean.substring(0, count) + ellipsis else clean.take(1)
    }

    private fun drawLandscapeHeader(
        context: Context,
        canvas: Canvas,
        branding: InstituteBranding,
        title: String,
        subtitle: String,
        generatedDate: String
    ): Float {
        val margin = 28f
        val bgPaint = Paint().apply { color = Color.rgb(10, 22, 46) }
        val accentPaint = Paint().apply { color = Color.rgb(56, 189, 248) }
        canvas.drawRect(0f, 0f, LANDSCAPE_WIDTH.toFloat(), 72f, bgPaint)
        canvas.drawRect(0f, 72f, LANDSCAPE_WIDTH.toFloat(), 75f, accentPaint)

        val customLogo = drawImageFile(canvas, branding.logoPath, margin, 12f, 48f, 48f)
        val defaultLogo = if (!customLogo && (branding.name.isBlank() || branding.name.trim().equals("EMS", ignoreCase = true))) {
            drawBrandResourceLogo(context, canvas, margin, 12f, 48f, 48f)
        } else false

        if (!customLogo && !defaultLogo) {
            canvas.drawRoundRect(margin, 12f, margin + 48f, 60f, 10f, 10f, accentPaint)
            val initP = textPaint(20f, true, Color.rgb(2, 16, 25)).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(branding.name.take(1).uppercase().ifBlank { "E" }, margin + 24f, 43f, initP)
        }

        val textX = margin + 60f
        canvas.drawText(branding.name.ifBlank { "EMS" }.take(40), textX, 31f, textPaint(15f, true, Color.WHITE))
        canvas.drawText(branding.tagline.take(56), textX, 46f, textPaint(9f, false, Color.rgb(148, 163, 184)))
        val contact = listOf(branding.phone, branding.address).filter { it.isNotBlank() }.joinToString(" | ")
        if (contact.isNotBlank()) {
            canvas.drawText(contact.take(64), textX, 59f, textPaint(8.5f, false, Color.rgb(148, 163, 184)))
        }

        canvas.drawText(
            title,
            LANDSCAPE_WIDTH - margin,
            30f,
            textPaint(12f, true, Color.rgb(56, 189, 248)).apply { textAlign = Paint.Align.RIGHT }
        )
        canvas.drawText(
            subtitle.take(52),
            LANDSCAPE_WIDTH - margin,
            45f,
            textPaint(9f, false, Color.rgb(203, 213, 225)).apply { textAlign = Paint.Align.RIGHT }
        )
        canvas.drawText(
            "Generated: $generatedDate",
            LANDSCAPE_WIDTH - margin,
            58f,
            textPaint(8.5f, false, Color.rgb(148, 163, 184)).apply { textAlign = Paint.Align.RIGHT }
        )
        return 86f
    }

    private fun drawLandscapeFooter(
        canvas: Canvas,
        branding: InstituteBranding,
        generatedDate: String,
        pageNum: Int
    ) {
        val margin = 28f
        val p = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }
        canvas.drawLine(margin, LANDSCAPE_HEIGHT - 32f, LANDSCAPE_WIDTH - margin, LANDSCAPE_HEIGHT - 32f, p)
        canvas.drawText(
            "${branding.name.ifBlank { "EMS" }} — Master Institute Sheet ($generatedDate)",
            margin,
            LANDSCAPE_HEIGHT - 16f,
            textPaint(8.5f, false, Color.rgb(100, 116, 139))
        )
        canvas.drawText(
            "Page $pageNum",
            LANDSCAPE_WIDTH - margin,
            LANDSCAPE_HEIGHT - 16f,
            textPaint(8.5f, false, Color.rgb(100, 116, 139)).apply { textAlign = Paint.Align.RIGHT }
        )
    }

    private fun drawBrandResourceLogo(
        context: Context,
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float
    ): Boolean {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.ems_brand_logo, opts) ?: return false
            canvas.drawBitmap(bmp, null, RectF(x, y, x + w, y + h), null)
            bmp.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openPdfPreview(context: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                sharePdf(context, file, file.name)
            }
        } catch (_: Exception) {
        }
    }

    private fun drawHeader(canvas: Canvas, branding: InstituteBranding, title: String, subtitle: String): Float {
        val bgPaint = Paint().apply { color = Color.rgb(10, 22, 46) }
        val accentPaint = Paint().apply { color = Color.rgb(56, 189, 248) }
        canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 92f, bgPaint)
        canvas.drawRect(0f, 92f, A4_WIDTH.toFloat(), 96f, accentPaint)

        val logoDrawn = drawImageFile(canvas, branding.logoPath, 36f, 18f, 56f, 56f)
        if (!logoDrawn) {
            canvas.drawRoundRect(36f, 18f, 92f, 74f, 12f, 12f, accentPaint)
            val initP = textPaint(22f, true, Color.rgb(2, 16, 25)).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(branding.name.take(1).uppercase().ifBlank { "E" }, 64f, 54f, initP)
        }

        canvas.drawText(branding.name.ifBlank { "EMS" }.take(34), 106f, 38f, textPaint(16f, true, Color.WHITE))
        canvas.drawText(branding.tagline.take(46), 106f, 56f, textPaint(10f, false, Color.rgb(148, 163, 184)))
        val contact = listOf(branding.phone, branding.address).filter { it.isNotBlank() }.joinToString(" | ")
        if (contact.isNotBlank()) {
            canvas.drawText(contact.take(52), 106f, 72f, textPaint(9f, false, Color.rgb(148, 163, 184)))
        }

        canvas.drawText(title, A4_WIDTH - 36f, 40f, textPaint(11f, true, Color.rgb(56, 189, 248)).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText(subtitle.take(36), A4_WIDTH - 36f, 58f, textPaint(9.5f, false, Color.rgb(203, 213, 225)).apply { textAlign = Paint.Align.RIGHT })
        return 114f
    }

    private fun drawSectionTitle(canvas: Canvas, y: Float, title: String): Float {
        val p = Paint().apply { color = Color.rgb(241, 245, 249) }
        canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 24f, 4f, 4f, p)
        canvas.drawText(title, 44f, y + 16f, textPaint(10.5f, true, Color.rgb(15, 23, 42)))
        return y + 32f
    }

    private fun drawFooter(canvas: Canvas, branding: InstituteBranding, pageNum: Int) {
        val p = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }
        canvas.drawLine(36f, A4_HEIGHT - 40f, A4_WIDTH - 36f, A4_HEIGHT - 40f, p)
        canvas.drawText("${branding.name.ifBlank { "EMS" }} — Official Record", 36f, A4_HEIGHT - 22f, textPaint(9f, false, Color.rgb(100, 116, 139)))
        canvas.drawText("Page $pageNum", A4_WIDTH - 36f, A4_HEIGHT - 22f, textPaint(9f, false, Color.rgb(100, 116, 139)).apply { textAlign = Paint.Align.RIGHT })
    }

    private fun drawImageFile(canvas: Canvas, path: String, x: Float, y: Float, w: Float, h: Float): Boolean {
        return try {
            if (path.isBlank()) return false
            val file = File(path)
            if (!file.exists()) return false
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(path, opts) ?: return false
            canvas.drawBitmap(bmp, null, RectF(x, y, x + w, y + h), null)
            bmp.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun textPaint(size: Float, bold: Boolean, color: Int): Paint = Paint().apply {
        isAntiAlias = true
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun writePdfFile(context: Context, doc: PdfDocument, filename: String): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(dir, filename)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        return outFile
    }

    private fun safeName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').ifBlank { "Document" }
}
