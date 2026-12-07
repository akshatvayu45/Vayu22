package com.example.domain

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.TimetableSlotEntity
import kotlin.math.roundToInt

object AttendanceCalculator {
    fun calculatePercentage(
        studentId: Long,
        sectionId: Long,
        slots: List<TimetableSlotEntity>,
        sessions: List<AttendanceSessionEntity>,
        records: List<AttendanceRecordEntity>
    ): Double? {
        val sectionSlotIds = slots.filter { it.sectionId == sectionId }.map { it.id }.toSet()
        val sectionSessionIds = sessions.filter { it.slotId in sectionSlotIds }.map { it.id }.toSet()
        val total = sectionSessionIds.size
        if (total == 0) return null
        val present = records.count { it.studentId == studentId && it.sessionId in sectionSessionIds }
        return (present * 1000.0 / total).roundToInt() / 10.0
    }

    fun isLow(percentage: Double?): Boolean {
        return percentage != null && percentage < CampusConstants.ATTENDANCE_THRESHOLD
    }

    fun countPresent(
        studentId: Long,
        sectionId: Long,
        slots: List<TimetableSlotEntity>,
        sessions: List<AttendanceSessionEntity>,
        records: List<AttendanceRecordEntity>
    ): Pair<Int, Int> {
        val sectionSlotIds = slots.filter { it.sectionId == sectionId }.map { it.id }.toSet()
        val sectionSessionIds = sessions.filter { it.slotId in sectionSlotIds }.map { it.id }.toSet()
        val total = sectionSessionIds.size
        val present = records.count { it.studentId == studentId && it.sessionId in sectionSessionIds }
        return present to total
    }
}
