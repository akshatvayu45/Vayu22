package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserRole
import com.example.domain.CampusConstants
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TealAccent
import com.example.util.SubjectAnalyticsRow

@Composable
fun CampusBrandBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(IndigoVibrant, TealAccent)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.School,
            contentDescription = stringResource(R.string.cd_app_logo),
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun RolePill(role: UserRole, modifier: Modifier = Modifier) {
    val (bg, fg) = when (role) {
        UserRole.ADMIN -> IndigoVibrant.copy(alpha = 0.14f) to IndigoVibrant
        UserRole.TEACHER -> TealAccent.copy(alpha = 0.14f) to TealAccent
        UserRole.STUDENT -> SkyCyan.copy(alpha = 0.22f) to MidnightNavy
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = role.label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AttendanceStatusBadge(isLow: Boolean, hasData: Boolean, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when {
        !hasData -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "No sessions"
        )
        isLow -> Triple(CrimsonContainer, CrimsonOnContainer, "Below 75%")
        else -> Triple(EmeraldContainer, EmeraldOnContainer, "OK")
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AttendanceThresholdBar(
    percentage: Double?,
    modifier: Modifier = Modifier
) {
    val targetFraction = ((percentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "attendance_bar"
    )
    val isLow = percentage != null && percentage < CampusConstants.ATTENDANCE_THRESHOLD
    val fillColor = when {
        percentage == null -> MaterialTheme.colorScheme.outline
        isLow -> CrimsonDanger
        else -> EmeraldSuccess
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val markerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 8.dp.toPx()
        val topOffset = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topOffset),
            size = Size(size.width, barHeight),
            cornerRadius = radius
        )
        if (animatedFraction > 0f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, topOffset),
                size = Size(size.width * animatedFraction, barHeight),
                cornerRadius = radius
            )
        }
        val thresholdX = size.width * (CampusConstants.ATTENDANCE_THRESHOLD.toFloat() / 100f)
        drawLine(
            color = markerColor,
            start = Offset(thresholdX, 0f),
            end = Offset(thresholdX, size.height),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@Composable
fun SubjectAverageBarChart(
    rows: List<SubjectAnalyticsRow>,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No subject attendance data yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val barColor = IndigoVibrant
    val lowBarColor = CrimsonDanger
    val axisColor = MaterialTheme.colorScheme.outline
    val labelTextColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val thresholdColor = CrimsonDanger

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Average attendance by subject",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CrimsonDanger)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Required 75%",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonDanger
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val leftPad = 34.dp.toPx()
            val rightPad = 12.dp.toPx()
            val topPad = 22.dp.toPx()
            val bottomPad = 42.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val labelPaint = android.graphics.Paint().apply {
                color = labelTextColor
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }
            val subPaint = android.graphics.Paint().apply {
                color = subTextColor
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }
            val axisPaint = android.graphics.Paint().apply {
                color = subTextColor
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.RIGHT
                isAntiAlias = true
            }

            // Grid lines at 0, 25, 50, 75, 100
            listOf(0, 25, 50, 75, 100).forEach { pct ->
                val y = topPad + chartH * (1f - pct / 100f)
                drawLine(
                    color = axisColor.copy(alpha = 0.6f),
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "$pct",
                    leftPad - 6.dp.toPx(),
                    y + 3.dp.toPx(),
                    axisPaint
                )
            }

            // 75% dashed line
            val y75 = topPad + chartH * (1f - 0.75f)
            drawLine(
                color = thresholdColor,
                start = Offset(leftPad, y75),
                end = Offset(size.width - rightPad, y75),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            // Bars
            val count = rows.size
            val slotW = chartW / count
            val barW = (slotW * 0.48f).coerceAtMost(42.dp.toPx())
            rows.forEachIndexed { index, row ->
                val centerX = leftPad + slotW * index + slotW / 2f
                val pct = row.averagePercentage.toFloat().coerceIn(0f, 100f)
                val barH = chartH * (pct / 100f)
                val barTop = topPad + chartH - barH

                drawRoundRect(
                    color = if (pct < 75f) lowBarColor else barColor,
                    topLeft = Offset(centerX - barW / 2f, barTop),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                drawContext.canvas.nativeCanvas.drawText(
                    "${row.averagePercentage}%",
                    centerX,
                    barTop - 5.dp.toPx(),
                    labelPaint
                )
                drawContext.canvas.nativeCanvas.drawText(
                    row.courseCode,
                    centerX,
                    topPad + chartH + 16.dp.toPx(),
                    labelPaint
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "${row.lowAttendanceStudentCount} low",
                    centerX,
                    topPad + chartH + 30.dp.toPx(),
                    subPaint
                )
            }
        }
    }
}

@Composable
fun MonoCodeChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
