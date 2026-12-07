package com.example.domain

import com.example.data.local.CampusDao

class ClashDetector(private val dao: CampusDao) {

    /**
     * Exact equivalent of Listing 3.4 (`find_clashes`):
     * Two time intervals (s, e) and (ns, ne) overlap iff ns < e && ne > s.
     * Returns a list of human-readable clash messages (empty if no clashes).
     */
    suspend fun findClashes(
        sectionId: Long,
        roomId: Long,
        day: Int,
        startMinutes: Int,
        endMinutes: Int,
        excludeSlotId: Long? = null
    ): List<String> {
        if (startMinutes >= endMinutes) {
            return listOf("End time must be after start time.")
        }

        val targetSection = dao.getSectionById(sectionId)
            ?: return listOf("Selected section does not exist.")
        val targetRoom = dao.getRoomById(roomId)
            ?: return listOf("Selected room does not exist.")

        val overlapping = dao.findOverlappingSlots(day, startMinutes, endMinutes)
            .filter { excludeSlotId == null || it.id != excludeSlotId }

        if (overlapping.isEmpty()) return emptyList()

        val messages = mutableListOf<String>()
        val allSections = dao.getAllSections().associateBy { it.id }

        if (overlapping.any { it.roomId == roomId }) {
            messages.add("Room ${targetRoom.name} is already booked at this time.")
        }

        if (overlapping.any { allSections[it.sectionId]?.teacherId == targetSection.teacherId }) {
            messages.add("The teacher already has a class at this time.")
        }

        val myStudents = dao.getStudentIdsInSection(sectionId).toSet()
        if (myStudents.isNotEmpty()) {
            val otherOverlappingSectionIds = overlapping
                .map { it.sectionId }
                .filter { it != sectionId }
                .distinct()
            var hasStudentClash = false
            for (otherSecId in otherOverlappingSectionIds) {
                val otherStudents = dao.getStudentIdsInSection(otherSecId)
                if (otherStudents.any { it in myStudents }) {
                    hasStudentClash = true
                    break
                }
            }
            if (hasStudentClash) {
                messages.add("Some enrolled students have another class at this time.")
            }
        }

        if (overlapping.any { it.sectionId == sectionId }) {
            messages.add("This section already has a class at this time.")
        }

        return messages
    }
}
