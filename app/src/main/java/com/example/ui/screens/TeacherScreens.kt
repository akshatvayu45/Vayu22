package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CampusSnapshot
import com.example.data.local.UserEntity
import com.example.domain.CampusConstants
import com.example.ui.ActiveQrSessionUi
import com.example.ui.components.MonoCodeChip
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.QrBitmapGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeacherClassesScreen(
    teacher: UserEntity,
    snapshot: CampusSnapshot,
    activeQrSession: ActiveQrSessionUi?,
    onOpenSession: (slotId: Long) -> Unit,
    onRotateSessionNow: () -> Unit,
    onCloseSession: () -> Unit,
    onToggleManualAttendance: (sessionId: Long, studentId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeQrSession != null) {
        BackHandler { onCloseSession() }
        TeacherQrSessionView(
            snapshot = snapshot,
            sessionUi = activeQrSession,
            onRotateNow = onRotateSessionNow,
            onCloseSession = onCloseSession,
            onToggleManualAttendance = onToggleManualAttendance,
            modifier = modifier
        )
        return
    }

    val coursesById = snapshot.courses.associateBy { it.id }
    val roomsById = snapshot.rooms.associateBy { it.id }
    val teacherSections = snapshot.sections.filter { it.teacherId == teacher.id }
    val teacherSectionIds = teacherSections.map { it.id }.toSet()
    val sectionsById = teacherSections.associateBy { it.id }
    val teacherSlots = snapshot.slots.filter { it.sectionId in teacherSectionIds }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "My Classes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Open an attendance session for any scheduled class to display a short-lived QR code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (teacherSlots.isEmpty()) {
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
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No timetable slots assigned yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ask the administrator to schedule a slot for your sections.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(teacherSlots, key = { it.id }) { slot ->
                val section = sectionsById[slot.sectionId]
                val course = section?.let { coursesById[it.courseId] }
                val room = roomsById[slot.roomId]
                val enrolledCount = snapshot.enrollments.count { it.sectionId == slot.sectionId }
                val sessionCount = snapshot.sessions.count { it.slotId == slot.id }
                val isCurrentlyOpen = snapshot.sessions.any { it.slotId == slot.id && it.isOpen }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MonoCodeChip(text = course?.code ?: "—")
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${CampusConstants.dayName(slot.day)} · ${CampusConstants.formatSlotRange(slot.startMinutes, slot.endMinutes)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            MonoCodeChip(text = "Room ${room?.name ?: "—"}")
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = course?.title ?: "Class",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Section ${section?.name ?: ""} · $enrolledCount students · $sessionCount sessions held",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onOpenSession(slot.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrentlyOpen) EmeraldSuccess else IndigoVibrant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_qr_session_${slot.id}")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isCurrentlyOpen) "Resume live QR session" else "Open QR attendance session")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherQrSessionView(
    snapshot: CampusSnapshot,
    sessionUi: ActiveQrSessionUi,
    onRotateNow: () -> Unit,
    onCloseSession: () -> Unit,
    onToggleManualAttendance: (sessionId: Long, studentId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val session = sessionUi.session
    val slot = snapshot.slots.firstOrNull { it.id == session.slotId }
    val section = slot?.let { s -> snapshot.sections.firstOrNull { it.id == s.sectionId } }
    val course = section?.let { sec -> snapshot.courses.firstOrNull { it.id == sec.courseId } }
    val room = slot?.let { s -> snapshot.rooms.firstOrNull { it.id == s.roomId } }

    val usersById = snapshot.users.associateBy { it.id }
    val enrolledStudents = remember(snapshot.enrollments, snapshot.users, section?.id) {
        if (section == null) emptyList()
        else snapshot.enrollments
            .filter { it.sectionId == section.id }
            .mapNotNull { usersById[it.studentId] }
            .sortedBy { it.fullName }
    }
    val presentRecords = snapshot.records
        .filter { it.sessionId == session.id }
        .sortedByDescending { it.markedAtMillis }
    val presentIds = presentRecords.map { it.studentId }.toSet()

    val qrBitmap = remember(session.token) {
        QrBitmapGenerator.generateQrBitmap(session.token, 520).asImageBitmap()
    }
    val timeFmt = remember { SimpleDateFormat("hh:mm:ss a", Locale.US) }
    var showManualEditor by remember { mutableStateOf(false) }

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onCloseSession) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close session")
                    }
                    Column {
                        Text(
                            text = "${course?.code ?: ""} · ${course?.title ?: "Live Session"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val slotDesc = if (slot != null) {
                            "${CampusConstants.dayName(slot.day)} ${CampusConstants.formatSlotRange(slot.startMinutes, slot.endMinutes)} · Room ${room?.name ?: "—"} · Session #${session.id}"
                        } else {
                            "Session #${session.id}"
                        }
                        Text(
                            text = slotDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(EmeraldSuccess)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "SESSION OPEN",
                            color = EmeraldOnContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // QR Code Card (Figure 4.4)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Scan to mark attendance",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = stringResource(R.string.cd_qr_code),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    val mm = (sessionUi.secondsUntilRefresh / 60).toInt()
                    val ss = (sessionUi.secondsUntilRefresh % 60).toInt()
                    Text(
                        text = String.format(Locale.US, "Code refreshes in %d:%02d", mm, ss),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = IndigoVibrant,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "The code changes every minute and is valid for 90 seconds (expires in ${sessionUi.secondsRemainingTtl}s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    // Copyable token pill for emulator / single-device testing
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Token: ${session.token}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("QR Token", session.token))
                                    Toast.makeText(context, "Session token copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy token", modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRotateNow,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rotate_qr_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Rotate now")
                        }
                        Button(
                            onClick = onCloseSession,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("close_qr_session_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Close session")
                        }
                    }
                }
            }
        }

        // Present Students Live List + Manual Fallback (Figure 4.4)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Present students",
                            style = MaterialTheme.typography.titleMedium
                        )
                        MonoCodeChip(text = "${presentIds.size} / ${enrolledStudents.size}")
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showManualEditor) "Tap students below to mark or remove manually:" else "Wrong entry or no phone?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showManualEditor = !showManualEditor },
                            modifier = Modifier.testTag("toggle_manual_attendance")
                        ) {
                            Text(if (showManualEditor) "Done" else "Mark / remove manually")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(Modifier.height(6.dp))

                    if (showManualEditor) {
                        enrolledStudents.forEach { stu ->
                            val isPresent = stu.id in presentIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stu.fullName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = stu.registrationNo.ifBlank { stu.username },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = isPresent,
                                    onCheckedChange = { onToggleManualAttendance(session.id, stu.id) }
                                )
                            }
                        }
                    } else if (presentRecords.isEmpty()) {
                        Text(
                            text = "Waiting for students to scan the QR code...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        presentRecords.forEachIndexed { idx, rec ->
                            val stu = usersById[rec.studentId]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stu?.fullName ?: "Student", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = stu?.registrationNo?.ifBlank { stu.username } ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = timeFmt.format(Date(rec.markedAtMillis)),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                            if (idx < presentRecords.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}
