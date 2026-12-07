package com.example.domain

import java.util.Locale

object CampusConstants {
    const val ATTENDANCE_THRESHOLD = 75.0
    const val QR_TOKEN_TTL_SECONDS = 90L
    const val QR_ROTATION_SECONDS = 60L

    val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun dayName(dayIndex: Int): String = DAYS.getOrElse(dayIndex) { "Mon" }

    fun formatMinutes24h(minutes: Int): String {
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatMinutes12h(minutes: Int): String {
        val total = minutes.coerceIn(0, 23 * 60 + 59)
        val h24 = total / 60
        val m = total % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, m, amPm)
    }

    fun formatSlotRange(startMinutes: Int, endMinutes: Int): String {
        return "${formatMinutes24h(startMinutes)}–${formatMinutes24h(endMinutes)}"
    }
}
