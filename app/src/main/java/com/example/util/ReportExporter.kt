package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CampusSnapshot
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.domain.AttendanceCalculator
import com.example.domain.CampusConstants
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SubjectAnalyticsRow(
    val sectionId: Long,
    val courseCode: String,
    val courseTitle: String,
    val teacherName: String,
    val totalSessions: Int,
    val averagePercentage: Double,
    val lowAttendanceStudentCount: Int
)

object ReportExporter {

    fun computeSubjectAnalytics(
        snapshot: CampusSnapshot,
        teacherFilterId: Long? = null
    ): List<SubjectAnalyticsRow> {
        val coursesById = snapshot.courses.associateBy { it.id }
        val usersById = snapshot.users.associateBy { it.id }
        val sections = if (teacherFilterId != null) {
            snapshot.sections.filter { it.teacherId == teacherFilterId }
        } else {
            snapshot.sections
        }

        return sections.mapNotNull { section ->
            val course = coursesById[section.courseId] ?: return@mapNotNull null
            val teacherName = usersById[section.teacherId]?.fullName ?: "Faculty"
            val enrolledStudentIds = snapshot.enrollments
                .filter { it.sectionId == section.id }
                .map { it.studentId }

            val slotIds = snapshot.slots.filter { it.sectionId == section.id }.map { it.id }.toSet()
            val sessionCount = snapshot.sessions.count { it.slotId in slotIds }

            val percentages = enrolledStudentIds.mapNotNull { studentId ->
                AttendanceCalculator.calculatePercentage(
                    studentId = studentId,
                    sectionId = section.id,
                    slots = snapshot.slots,
                    sessions = snapshot.sessions,
                    records = snapshot.records
                )
            }
            val avg = if (percentages.isEmpty()) 0.0 else (percentages.average() * 10.0).toInt() / 10.0
            val lowCount = percentages.count { AttendanceCalculator.isLow(it) }

            SubjectAnalyticsRow(
                sectionId = section.id,
                courseCode = course.code,
                courseTitle = course.title,
                teacherName = teacherName,
                totalSessions = sessionCount,
                averagePercentage = avg,
                lowAttendanceStudentCount = lowCount
            )
        }
    }

    fun exportCsv(
        context: Context,
        snapshot: CampusSnapshot,
        currentUser: UserEntity
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(exportDir, "smart_campus_attendance_$timestamp.csv")

        val teacherFilter = if (currentUser.role == UserRole.TEACHER) currentUser.id else null
        val coursesById = snapshot.courses.associateBy { it.id }
        val usersById = snapshot.users.associateBy { it.id }
        val sections = if (teacherFilter != null) {
            snapshot.sections.filter { it.teacherId == teacherFilter }
        } else {
            snapshot.sections
        }

        val sb = StringBuilder()
        sb.appendLine("Course Code,Course Title,Section,Teacher,Student Reg No,Student Name,Present,Total Sessions,Percentage,Status")

        for (section in sections) {
            val course = coursesById[section.courseId] ?: continue
            val teacher = usersById[section.teacherId]?.fullName ?: ""
            val enrolledStudents = snapshot.enrollments
                .filter { it.sectionId == section.id }
                .mapNotNull { usersById[it.studentId] }
                .sortedBy { it.registrationNo.ifBlank { it.fullName } }

            for (student in enrolledStudents) {
                val (present, total) = AttendanceCalculator.countPresent(
                    studentId = student.id,
                    sectionId = section.id,
                    slots = snapshot.slots,
                    sessions = snapshot.sessions,
                    records = snapshot.records
                )
                val pct = AttendanceCalculator.calculatePercentage(
                    studentId = student.id,
                    sectionId = section.id,
                    slots = snapshot.slots,
                    sessions = snapshot.sessions,
                    records = snapshot.records
                )
                val pctStr = pct?.let { "$it%" } ?: "N/A"
                val status = when {
                    pct == null -> "No sessions"
                    AttendanceCalculator.isLow(pct) -> "Below 75%"
                    else -> "OK"
                }
                sb.appendLine(
                    listOf(
                        csvEscape(course.code),
                        csvEscape(course.title),
                        csvEscape(section.name),
                        csvEscape(teacher),
                        csvEscape(student.registrationNo.ifBlank { student.username }),
                        csvEscape(student.fullName),
                        present.toString(),
                        total.toString(),
                        pctStr,
                        status
                    ).joinToString(",")
                )
            }
        }

        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    fun exportPdf(
        context: Context,
        snapshot: CampusSnapshot,
        currentUser: UserEntity
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(exportDir, "smart_campus_attendance_$timestamp.pdf")

        val teacherFilter = if (currentUser.role == UserRole.TEACHER) currentUser.id else null
        val analytics = computeSubjectAnalytics(snapshot, teacherFilter)

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val warnPaint = Paint().apply {
            color = Color.parseColor("#DC2626")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("Smart Campus - Attendance Report", 40f, y, titlePaint)
        y += 18f
        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        canvas.drawText("Bahra University, Shimla Hills  |  Generated by ${currentUser.fullName} on $dateText", 40f, y, subPaint)
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f

        canvas.drawText("Subject-Wise Attendance Summary (Threshold: ${CampusConstants.ATTENDANCE_THRESHOLD.toInt()}%)", 40f, y, headerPaint)
        y += 18f

        for (row in analytics) {
            canvas.drawText(
                "${row.courseCode} - ${row.courseTitle} (${row.teacherName})",
                40f,
                y,
                bodyPaint
            )
            val rightText = "${row.averagePercentage}% avg  |  ${row.totalSessions} sessions  |  ${row.lowAttendanceStudentCount} below 75%"
            canvas.drawText(rightText, 315f, y, if (row.lowAttendanceStudentCount > 0) warnPaint else bodyPaint)
            y += 16f
        }

        y += 12f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f
        canvas.drawText("Student Attendance Breakdown", 40f, y, headerPaint)
        y += 18f

        val coursesById = snapshot.courses.associateBy { it.id }
        val usersById = snapshot.users.associateBy { it.id }
        val sections = if (teacherFilter != null) {
            snapshot.sections.filter { it.teacherId == teacherFilter }
        } else {
            snapshot.sections
        }

        for (section in sections) {
            val course = coursesById[section.courseId] ?: continue
            if (y > pageHeight - 80) {
                document.finishPage(page)
                pageNum += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText("${course.code}: ${course.title}", 40f, y, headerPaint)
            y += 15f

            val enrolled = snapshot.enrollments
                .filter { it.sectionId == section.id }
                .mapNotNull { usersById[it.studentId] }
                .sortedBy { it.registrationNo.ifBlank { it.fullName } }

            for (student in enrolled) {
                if (y > pageHeight - 48) {
                    document.finishPage(page)
                    pageNum += 1
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
                val (present, total) = AttendanceCalculator.countPresent(
                    student.id, section.id, snapshot.slots, snapshot.sessions, snapshot.records
                )
                val pct = AttendanceCalculator.calculatePercentage(
                    student.id, section.id, snapshot.slots, snapshot.sessions, snapshot.records
                )
                val low = AttendanceCalculator.isLow(pct)
                val label = "${student.registrationNo.ifBlank { student.username }}  ${student.fullName}"
                val stats = "$present / $total  (${pct?.let { "$it%" } ?: "N/A"})  ${if (low) "BELOW 75%" else "OK"}"
                canvas.drawText(label, 52f, y, bodyPaint)
                canvas.drawText(stats, 355f, y, if (low) warnPaint else bodyPaint)
                y += 14f
            }
            y += 10f
        }

        document.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Smart Campus Attendance Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Attendance Report"))
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
