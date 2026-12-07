package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CampusSnapshot
import com.example.data.MarkAttendanceResult
import com.example.data.local.UserEntity
import com.example.domain.AttendanceCalculator
import com.example.domain.CampusConstants
import com.example.ui.components.AttendanceStatusBadge
import com.example.ui.components.AttendanceThresholdBar
import com.example.ui.components.MonoCodeChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SkyCyan
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun StudentAttendanceScreen(
    student: UserEntity,
    snapshot: CampusSnapshot,
    onNavigateToScanQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coursesById = snapshot.courses.associateBy { it.id }
    val usersById = snapshot.users.associateBy { it.id }
    val roomsById = snapshot.rooms.associateBy { it.id }

    val enrolledSectionIds = snapshot.enrollments
        .filter { it.studentId == student.id }
        .map { it.sectionId }
        .toSet()
    val enrolledSections = snapshot.sections.filter { it.id in enrolledSectionIds }

    val subjectRows = enrolledSections.mapNotNull { sec ->
        val course = coursesById[sec.courseId] ?: return@mapNotNull null
        val (present, total) = AttendanceCalculator.countPresent(
            student.id, sec.id, snapshot.slots, snapshot.sessions, snapshot.records
        )
        val pct = AttendanceCalculator.calculatePercentage(
            student.id, sec.id, snapshot.slots, snapshot.sessions, snapshot.records
        )
        SubjectRowUi(
            sectionId = sec.id,
            courseCode = course.code,
            courseTitle = course.title,
            teacherName = usersById[sec.teacherId]?.fullName ?: "",
            present = present,
            total = total,
            percentage = pct,
            isLow = AttendanceCalculator.isLow(pct)
        )
    }

    val lowSubjects = subjectRows.filter { it.isLow }
    val mySlots = snapshot.slots.filter { it.sectionId in enrolledSectionIds }
    val sectionsById = enrolledSections.associateBy { it.id }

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
                        text = "My Attendance",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${student.fullName} · ${student.registrationNo.ifBlank { student.username }} · Required: ${CampusConstants.ATTENDANCE_THRESHOLD.toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onNavigateToScanQr,
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("student_quick_scan_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Scan QR")
                }
            }
        }

        // Low attendance warning banner (Figure 4.6)
        if (lowSubjects.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                    border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("low_attendance_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Low attendance warning",
                            tint = CrimsonOnContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        val codes = lowSubjects.joinToString(", ") { it.courseCode }
                        Text(
                            text = "Low attendance warning — your attendance is below 75% in ${lowSubjects.size} subject(s): $codes. You may not be allowed to sit the examination.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonOnContainer
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Subject-wise attendance",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(subjectRows, key = { it.sectionId }) { row ->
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            MonoCodeChip(text = row.courseCode)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = row.courseTitle,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        AttendanceStatusBadge(isLow = row.isLow, hasData = row.percentage != null)
                    }
                    Spacer(Modifier.height(10.dp))
                    AttendanceThresholdBar(percentage = row.percentage)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${row.present} / ${row.total} classes · ${row.teacherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = row.percentage?.let { "$it%" } ?: "—",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (row.isLow) CrimsonDanger else EmeraldSuccess
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "My Timetable",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (mySlots.isEmpty()) {
            item {
                Text(
                    text = "No timetable slots found for your enrolled sections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(mySlots, key = { it.id }) { slot ->
                val sec = sectionsById[slot.sectionId]
                val course = sec?.let { coursesById[it.courseId] }
                val room = roomsById[slot.roomId]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MonoCodeChip(text = CampusConstants.dayName(slot.day))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = CampusConstants.formatSlotRange(slot.startMinutes, slot.endMinutes),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${course?.code ?: ""} · ${course?.title ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        MonoCodeChip(text = "Room ${room?.name ?: "—"}")
                    }
                }
            }
        }
    }
}

private data class SubjectRowUi(
    val sectionId: Long,
    val courseCode: String,
    val courseTitle: String,
    val teacherName: String,
    val present: Int,
    val total: Int,
    val percentage: Double?,
    val isLow: Boolean
)

@Composable
fun StudentScanQrScreen(
    student: UserEntity,
    snapshot: CampusSnapshot,
    scanResult: MarkAttendanceResult?,
    onTokenDetected: (String) -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var manualToken by rememberSaveable { mutableStateOf("") }
    var lastScannedToken by remember { mutableStateOf<String?>(null) }

    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val recentRecords = snapshot.records
        .filter { it.studentId == student.id }
        .take(5)
    val sessionsById = snapshot.sessions.associateBy { it.id }
    val slotsById = snapshot.slots.associateBy { it.id }
    val sectionsById = snapshot.sections.associateBy { it.id }
    val coursesById = snapshot.courses.associateBy { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Scan Attendance QR",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${student.fullName} · ${student.registrationNo.ifBlank { student.username }} · Linked to your account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Camera Scanner Viewport (Figure 4.5)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(MaterialTheme.shapes.large),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission) {
                        QrCameraPreview(
                            onQrDecoded = { decoded ->
                                if (decoded != lastScannedToken) {
                                    lastScannedToken = decoded
                                    onTokenDetected(decoded)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Corner framing brackets
                        Canvas(modifier = Modifier.size(180.dp)) {
                            val stroke = 4.dp.toPx()
                            val len = 28.dp.toPx()
                            val bracketColor = SkyCyan
                            // Top-left
                            drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                            // Top-right
                            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, len), stroke, StrokeCap.Round)
                            // Bottom-left
                            drawLine(bracketColor, Offset(0f, size.height), Offset(len, size.height), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, size.height), Offset(0f, size.height - len), stroke, StrokeCap.Round)
                            // Bottom-right
                            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke, StrokeCap.Round)
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Camera permission required",
                                tint = SkyCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Allow camera access to scan the teacher's live QR code.",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_camera_button")
                            ) {
                                Text("Enable Camera Scanner")
                            }
                        }
                    }
                }
            }
        }

        // Verification Status Card
        item {
            AnimatedVisibility(visible = scanResult != null) {
                val res = scanResult
                if (res != null) {
                    val (bg, fg, icon, title, subtitle) = when (res) {
                        is MarkAttendanceResult.Success -> Quint(
                            EmeraldContainer,
                            EmeraldOnContainer,
                            Icons.Filled.CheckCircle,
                            res.message,
                            "${res.courseCode} · ${res.courseTitle} — linked to your logged-in account."
                        )
                        is MarkAttendanceResult.AlreadyMarked -> Quint(
                            AmberContainer,
                            AmberOnContainer,
                            Icons.Filled.Warning,
                            res.reason,
                            "Duplicate scan blocked (one scan per session)."
                        )
                        is MarkAttendanceResult.NotEnrolled -> Quint(
                            CrimsonContainer,
                            CrimsonOnContainer,
                            Icons.Filled.Error,
                            res.reason,
                            "Enrolment verification failed."
                        )
                        is MarkAttendanceResult.InvalidOrExpired -> Quint(
                            CrimsonContainer,
                            CrimsonOnContainer,
                            Icons.Filled.Error,
                            res.reason,
                            "Ask your teacher for the current rotating QR code."
                        )
                        is MarkAttendanceResult.Unauthorized -> Quint(
                            CrimsonContainer,
                            CrimsonOnContainer,
                            Icons.Filled.Error,
                            res.reason,
                            ""
                        )
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = bg),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_result_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = fg)
                                if (subtitle.isNotBlank()) {
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.9f))
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    lastScannedToken = null
                                    onClearResult()
                                }
                            ) {
                                Text("Scan again")
                            }
                        }
                    }
                }
            }
        }

        // Manual Token Entry (helpful on emulators without physical camera pointing at a second phone)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Verify with session token", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Paste or enter the short-lived QR token displayed on the teacher's screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = manualToken,
                            onValueChange = { manualToken = it },
                            label = { Text("QR Token") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_qr_token_input")
                        )
                        Button(
                            onClick = { onTokenDetected(manualToken) },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("verify_qr_token_button")
                        ) {
                            Text("Verify")
                        }
                    }
                }
            }
        }

        // Recent Scans
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Recent scans", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    if (recentRecords.isEmpty()) {
                        Text(
                            text = "No attendance scans recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recentRecords.forEachIndexed { idx, rec ->
                            val session = sessionsById[rec.sessionId]
                            val slot = session?.let { slotsById[it.slotId] }
                            val sec = slot?.let { sectionsById[it.sectionId] }
                            val course = sec?.let { coursesById[it.courseId] }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${course?.code ?: "Class"} · ${course?.title ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = timeFmt.format(Date(rec.markedAtMillis)),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                            }
                            if (idx < recentRecords.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

@Composable
private fun QrCameraPreview(
    onQrDecoded: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)))
        }
    }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    imageAnalysis.setAnalyzer(executor) { imageProxy ->
                        decodeQrFromImageProxy(imageProxy, reader)?.let { text ->
                            previewView.post { onQrDecoded(text) }
                        }
                        imageProxy.close()
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

private fun decodeQrFromImageProxy(image: ImageProxy, reader: MultiFormatReader): String? {
    val plane = image.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    val source = PlanarYUVLuminanceSource(
        data,
        plane.rowStride,
        image.height,
        0,
        0,
        image.width,
        image.height,
        false
    )
    val bitmap = BinaryBitmap(HybridBinarizer(source))
    return try {
        reader.decodeWithState(bitmap).text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }
}
