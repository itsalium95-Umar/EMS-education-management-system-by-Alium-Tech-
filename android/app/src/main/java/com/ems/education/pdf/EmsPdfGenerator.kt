package com.ems.education.pdf

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.ems.education.model.*
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object EmsPdfGenerator {
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun generateStudentFullRecord(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        attendance: List<AttendanceEntity>,
        fees: List<FeePaymentEntity>,
        reportCards: List<ReportCardEntity>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        var y = drawHeader(canvas, branding, "STUDENT FULL RECORD", "Roll #${student.rollNo.ifBlank { "N/A" }} | ${student.system}")

        // Bio card
        val boxPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 108f, 8f, 8f, boxPaint)
        canvas.drawRoundRect(36f, y, A4_WIDTH - 36f, y + 108f, 8f, 8f, borderPaint)

        // Student Photo
        val photoDrawn = drawImageFile(canvas, student.photoPath, 46f, y + 12f, 76f, 84f)
        if (!photoDrawn) {
            val phPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
            canvas.drawRoundRect(46f, y + 12f, 122f, y + 96f, 6f, 6f, phPaint)
            val initPaint = textPaint(24f, true, Color.rgb(71, 85, 105)).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(student.name.take(1).uppercase(), 84f, y + 62f, initPaint)
        }

        val infoX = 136f
        canvas.drawText(student.name, infoX, y + 26f, textPaint(15f, true, Color.rgb(15, 23, 42)))
        canvas.drawText("Class: ${student.classLevel} (${student.groupName})  |  System: ${student.system}", infoX, y + 44f, textPaint(10f, false, Color.rgb(51, 65, 85)))
        canvas.drawText("Roll No: ${student.rollNo.ifBlank { "-" }}  |  Monthly Fee: Rs ${student.monthlyFee}", infoX, y + 60f, textPaint(10f, false, Color.rgb(51, 65, 85)))
        canvas.drawText("Guardian: ${student.guardianName.ifBlank { "-" }}  |  Phone: ${student.guardianPhone}", infoX, y + 76f, textPaint(10f, false, Color.rgb(51, 65, 85)))
        canvas.drawText("Address: ${student.address.ifBlank { "-" }}", infoX, y + 92f, textPaint(10f, false, Color.rgb(51, 65, 85)))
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
            for (f in stFees.take(12)) {
                if (y > A4_HEIGHT - 80) {
                    doc.finishPage(page)
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create()
                    page = doc.startPage(pageInfo)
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
        val stReports = reportCards.filter { it.studentId == student.id }
        y = drawSectionTitle(canvas, y, "3. Exam & Report Card Results")
        if (stReports.isEmpty()) {
            canvas.drawText("No report cards saved yet.", 40f, y + 14f, textPaint(10f, false, Color.rgb(100, 116, 139)))
        } else {
            for (rc in stReports) {
                if (y > A4_HEIGHT - 90) {
                    doc.finishPage(page)
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create()
                    page = doc.startPage(pageInfo)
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
    }

    fun generateFeeReceipt(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        fee: FeePaymentEntity
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
        val canvas = page.canvas

        var y = drawHeader(canvas, branding, "OFFICIAL FEE RECEIPT", "Receipt #${fee.receiptNo}")
        val rows = listOf(
            "Receipt Number" to fee.receiptNo,
            "Payment Date" to fee.paidDate,
            "Fee Month" to fee.month,
            "Student Name" to student.name,
            "Roll Number" to student.rollNo.ifBlank { "-" },
            "Class / Group" to "${student.classLevel} (${student.groupName}) — ${student.system}",
            "Guardian" to "${student.guardianName} (${student.guardianPhone})",
            "Payment Method" to fee.method,
            "Amount Paid" to "Rs ${fee.amount}",
            "Status" to "PAID"
        )
        for ((k, v) in rows) {
            canvas.drawText(k, 44f, y + 14f, textPaint(10.5f, true, Color.rgb(71, 85, 105)))
            canvas.drawText(v, A4_WIDTH - 44f, y + 14f, textPaint(10.5f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
            y += 24f
        }

        drawFooter(canvas, branding, 1)
        doc.finishPage(page)
        return writePdfFile(context, doc, "Fee_Receipt_${safeName(fee.receiptNo)}.pdf")
    }

    fun generateReportCard(
        context: Context,
        branding: InstituteBranding,
        student: StudentEntity,
        reportCard: ReportCardEntity
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
        val canvas = page.canvas

        var y = drawHeader(canvas, branding, "ACADEMIC REPORT CARD", "${reportCard.examTitle} | ${reportCard.termDate}")
        canvas.drawText("Student: ${student.name}   |   Roll #${student.rollNo.ifBlank { "-" }}", 40f, y + 14f, textPaint(12f, true, Color.rgb(15, 23, 42)))
        canvas.drawText("Class: ${student.classLevel} (${student.groupName}) — ${student.system}", 40f, y + 32f, textPaint(10f, false, Color.rgb(51, 65, 85)))
        y += 52f

        val scores = runCatching { JSONArray(reportCard.scoresJson) }.getOrElse { JSONArray() }
        for (i in 0 until scores.length()) {
            val obj = scores.optJSONObject(i) ?: continue
            val sName = obj.optString("subjectName", "Subject")
            val maxM = obj.optInt("maxMarks", 100)
            val obtM = obj.optInt("obtainedMarks", 0)
            canvas.drawText(sName, 44f, y + 14f, textPaint(10.5f, false, Color.rgb(15, 23, 42)))
            canvas.drawText("$obtM / $maxM", A4_WIDTH - 44f, y + 14f, textPaint(10.5f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
            y += 22f
        }

        y += 16f
        canvas.drawText(
            "Total: ${reportCard.totalObtained}/${reportCard.totalMax}   |   Percentage: ${String.format(Locale.US, "%.1f", reportCard.percentage)}%   |   Grade: ${reportCard.grade}",
            40f, y + 14f, textPaint(12f, true, Color.rgb(2, 132, 199))
        )
        canvas.drawText("Remarks: ${reportCard.remarks}", 40f, y + 34f, textPaint(10f, false, Color.rgb(51, 65, 85)))

        drawFooter(canvas, branding, 1)
        doc.finishPage(page)
        return writePdfFile(context, doc, "Report_Card_${safeName(student.name)}.pdf")
    }

    fun generateDateSheet(
        context: Context,
        branding: InstituteBranding,
        items: List<ExamScheduleEntity>,
        filterLabel: String
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
        var canvas = page.canvas

        var y = drawHeader(canvas, branding, "EXAM DATE SHEET", filterLabel)
        val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
        canvas.drawRect(36f, y, A4_WIDTH - 36f, y + 22f, headerBand)
        canvas.drawText("Date & Time", 42f, y + 15f, textPaint(9f, true, Color.WHITE))
        canvas.drawText("Class", 170f, y + 15f, textPaint(9f, true, Color.WHITE))
        canvas.drawText("Subject & Syllabus", 275f, y + 15f, textPaint(9f, true, Color.WHITE))
        canvas.drawText("Marks / Room", A4_WIDTH - 42f, y + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
        y += 28f

        val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }
        for (item in items.sortedBy { it.date }) {
            if (y > A4_HEIGHT - 85f) {
                drawFooter(canvas, branding, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, branding, "EXAM DATE SHEET", filterLabel)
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
    }

    fun generateTestResultSheet(
        context: Context,
        branding: InstituteBranding,
        paper: ExamScheduleEntity,
        results: List<Triple<StudentEntity, Int, Boolean>>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
        var canvas = page.canvas

        var y = drawHeader(canvas, branding, "TEST RESULT SHEET", "${paper.subjectName} | ${paper.classLevel}")
        val passedCount = results.count { it.third }
        canvas.drawText(
            "${paper.title} (${paper.examType}) — Date: ${paper.date} | Max: ${paper.totalMarks} | Pass: ${paper.passingMarks} | Passed: $passedCount/${results.size}",
            40f, y + 14f, textPaint(10f, true, Color.rgb(15, 23, 42))
        )
        y += 30f

        val headerBand = Paint().apply { color = Color.rgb(10, 22, 46) }
        canvas.drawRect(36f, y, A4_WIDTH - 36f, y + 22f, headerBand)
        canvas.drawText("Roll #", 42f, y + 15f, textPaint(9f, true, Color.WHITE))
        canvas.drawText("Student Name", 110f, y + 15f, textPaint(9f, true, Color.WHITE))
        canvas.drawText("Marks", 390f, y + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Grade", 460f, y + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Result", A4_WIDTH - 42f, y + 15f, textPaint(9f, true, Color.WHITE).apply { textAlign = Paint.Align.RIGHT })
        y += 28f

        for ((stu, obt, passed) in results) {
            if (y > A4_HEIGHT - 80f) {
                drawFooter(canvas, branding, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawHeader(canvas, branding, "TEST RESULT SHEET", paper.subjectName)
            }
            val pct = if (paper.totalMarks > 0) (obt.toDouble() / paper.totalMarks) * 100.0 else 0.0
            val (grade, _) = AcademicLevels.calculateGrade(pct)
            canvas.drawText(stu.rollNo.ifBlank { "-" }, 42f, y + 12f, textPaint(9.5f, false, Color.rgb(51, 65, 85)))
            canvas.drawText(stu.name.take(30), 110f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)))
            canvas.drawText("$obt / ${paper.totalMarks}", 390f, y + 12f, textPaint(10f, true, Color.rgb(15, 23, 42)).apply { textAlign = Paint.Align.RIGHT })
            canvas.drawText(grade, 460f, y + 12f, textPaint(10f, false, Color.rgb(51, 65, 85)).apply { textAlign = Paint.Align.RIGHT })
            val resColor = if (passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
            canvas.drawText(if (passed) "PASS" else "FAIL", A4_WIDTH - 42f, y + 12f, textPaint(9.5f, true, resColor).apply { textAlign = Paint.Align.RIGHT })
            y += 20f
        }

        drawFooter(canvas, branding, pageNum)
        doc.finishPage(page)
        return writePdfFile(context, doc, "Test_Result_${safeName(paper.subjectName)}_${safeName(paper.date)}.pdf")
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

        canvas.drawText(branding.name.ifBlank { "EMS" }, 106f, 38f, textPaint(16f, true, Color.WHITE))
        canvas.drawText(branding.tagline, 106f, 56f, textPaint(10f, false, Color.rgb(148, 163, 184)))
        val contact = listOf(branding.phone, branding.address).filter { it.isNotBlank() }.joinToString(" | ")
        if (contact.isNotBlank()) {
            canvas.drawText(contact, 106f, 72f, textPaint(9f, false, Color.rgb(148, 163, 184)))
        }

        canvas.drawText(title, A4_WIDTH - 36f, 40f, textPaint(11f, true, Color.rgb(56, 189, 248)).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText(subtitle, A4_WIDTH - 36f, 58f, textPaint(9.5f, false, Color.rgb(203, 213, 225)).apply { textAlign = Paint.Align.RIGHT })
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
        doc.close()
        return outFile
    }

    private fun safeName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').ifBlank { "Document" }
}
