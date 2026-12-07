package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CampusSnapshot
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.ui.components.MonoCodeChip
import com.example.ui.components.SubjectAverageBarChart
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ReportExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoticesAndReportsScreen(
    currentUser: UserEntity,
    snapshot: CampusSnapshot,
    onPostNotice: (title: String, body: String, departmentId: Long?, sectionId: Long?) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTeacherOrAdmin = currentUser.role == UserRole.ADMIN || currentUser.role == UserRole.TEACHER
    val departmentsById = snapshot.departments.associateBy { it.id }
    val sectionsById = snapshot.sections.associateBy { it.id }
    val coursesById = snapshot.courses.associateBy { it.id }
    val usersById = snapshot.users.associateBy { it.id }

    val enrolledSectionIds = remember(snapshot.enrollments, currentUser.id) {
        snapshot.enrollments.filter { it.studentId == currentUser.id }.map { it.sectionId }.toSet()
    }
    val teacherSectionIds = remember(snapshot.sections, currentUser.id) {
        snapshot.sections.filter { it.teacherId == currentUser.id }.map { it.id }.toSet()
    }

    val visibleNotices = remember(snapshot.notices, currentUser, enrolledSectionIds, teacherSectionIds) {
        when (currentUser.role) {
            UserRole.ADMIN -> snapshot.notices
            UserRole.TEACHER -> snapshot.notices.filter {
                (it.departmentId != null && it.departmentId == currentUser.departmentId) ||
                    (it.sectionId != null && it.sectionId in teacherSectionIds) ||
                    it.authorId == currentUser.id
            }
            UserRole.STUDENT -> snapshot.notices.filter {
                (it.departmentId != null && it.departmentId == currentUser.departmentId) ||
                    (it.sectionId != null && it.sectionId in enrolledSectionIds)
            }
        }
    }

    val analyticsRows = remember(snapshot, currentUser) {
        if (!isTeacherOrAdmin) emptyList()
        else {
            val teacherFilter = if (currentUser.role == UserRole.TEACHER) currentUser.id else null
            ReportExporter.computeSubjectAnalytics(snapshot, teacherFilter)
        }
    }

    var showPostDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTeacherOrAdmin) "Notices & Reports" else "Campus Notices",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isTeacherOrAdmin) {
                            "Announcements and attendance analytics for your department"
                        } else {
                            "Official announcements for your department and enrolled classes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isTeacherOrAdmin) {
                    Button(
                        onClick = { showPostDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("post_notice_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Notice")
                    }
                }
            }
        }

        // Analytics & Exports (Teacher & Admin ONLY — Figure 4.7)
        if (isTeacherOrAdmin) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SubjectAverageBarChart(rows = analyticsRows)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportCsv,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                            Button(
                                onClick = onExportPdf,
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notice board", style = MaterialTheme.typography.titleMedium)
                MonoCodeChip(text = "${visibleNotices.size} notices")
            }
        }

        if (visibleNotices.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text("No notices posted for your classes yet.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(visibleNotices, key = { it.id }) { notice ->
                val author = usersById[notice.authorId]
                val targetLabel = when {
                    notice.sectionId != null -> {
                        val sec = sectionsById[notice.sectionId]
                        val course = sec?.let { coursesById[it.courseId] }
                        "Section ${course?.code ?: sec?.name ?: ""}"
                    }
                    notice.departmentId != null -> {
                        val dept = departmentsById[notice.departmentId]
                        "Dept ${dept?.code ?: ""}"
                    }
                    else -> "Campus"
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            MonoCodeChip(text = targetLabel)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = notice.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Posted by ${author?.fullName ?: "Faculty"} · ${dateFmt.format(Date(notice.createdAtMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isTeacherOrAdmin && analyticsRows.isNotEmpty()) {
            item {
                Text(
                    text = "Subject attendance breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(analyticsRows, key = { it.sectionId }) { row ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${row.courseCode} · ${row.courseTitle}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${row.teacherName} · ${row.totalSessions} sessions · ${row.lowAttendanceStudentCount} below 75%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${row.averagePercentage}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (row.averagePercentage < 75.0) CrimsonDanger else EmeraldSuccess
                        )
                    }
                }
            }
        }
    }

    if (showPostDialog) {
        PostNoticeDialog(
            currentUser = currentUser,
            snapshot = snapshot,
            onDismiss = { showPostDialog = false },
            onSave = { title, body, deptId, secId ->
                onPostNotice(title, body, deptId, secId)
                showPostDialog = false
            }
        )
    }
}

@Composable
private fun PostNoticeDialog(
    currentUser: UserEntity,
    snapshot: CampusSnapshot,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, departmentId: Long?, sectionId: Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var targetDepartment by remember { mutableStateOf(true) }
    val availableSections = remember(snapshot.sections, currentUser) {
        if (currentUser.role == UserRole.ADMIN) snapshot.sections
        else snapshot.sections.filter { it.teacherId == currentUser.id }
    }
    val coursesById = snapshot.courses.associateBy { it.id }
    var selectedSectionId by remember { mutableLongStateOf(availableSections.firstOrNull()?.id ?: 0L) }
    val deptId = currentUser.departmentId ?: snapshot.departments.firstOrNull()?.id

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Notice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.testTag("notice_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier.testTag("notice_body_input")
                )
                Text("Target audience", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetDepartment,
                        onClick = { targetDepartment = true },
                        label = { Text("Department") }
                    )
                    if (availableSections.isNotEmpty()) {
                        FilterChip(
                            selected = !targetDepartment,
                            onClick = { targetDepartment = false },
                            label = { Text("Section") }
                        )
                    }
                }
                if (!targetDepartment && availableSections.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableSections.take(3).forEach { sec ->
                            val code = coursesById[sec.courseId]?.code ?: sec.name
                            FilterChip(
                                selected = selectedSectionId == sec.id,
                                onClick = { selectedSectionId = sec.id },
                                label = { Text(code) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        body,
                        if (targetDepartment) deptId else null,
                        if (!targetDepartment && selectedSectionId > 0L) selectedSectionId else null
                    )
                },
                modifier = Modifier.testTag("submit_notice_button")
            ) {
                Text("Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
