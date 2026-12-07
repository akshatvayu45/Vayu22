package com.example.data.local

import com.example.domain.PasswordHasher

object DatabaseSeeder {
    suspend fun seedIfEmpty(dao: CampusDao) {
        if (dao.getUserCount() > 0) return

        val cseDeptId = dao.insertDepartment(
            DepartmentEntity(
                name = "Computer Science and Engineering",
                code = "CSE"
            )
        )

        // Admin
        val adminId = dao.insertUser(
            UserEntity(
                username = "admin",
                fullName = "Admin Office",
                registrationNo = "ADMIN-CSE",
                passwordHash = PasswordHasher.hashPassword("admin123"),
                role = UserRole.ADMIN,
                departmentId = cseDeptId
            )
        )

        // Teachers
        val anilId = dao.insertUser(
            UserEntity(
                username = "anil",
                fullName = "Anil Verma",
                registrationNo = "FAC-CS-01",
                passwordHash = PasswordHasher.hashPassword("teacher123"),
                role = UserRole.TEACHER,
                departmentId = cseDeptId
            )
        )
        val nehaId = dao.insertUser(
            UserEntity(
                username = "neha",
                fullName = "Neha Kapoor",
                registrationNo = "FAC-CS-02",
                passwordHash = PasswordHasher.hashPassword("teacher123"),
                role = UserRole.TEACHER,
                departmentId = cseDeptId
            )
        )
        val rakeshId = dao.insertUser(
            UserEntity(
                username = "rakesh",
                fullName = "Rakesh Thakur",
                registrationNo = "FAC-CS-03",
                passwordHash = PasswordHasher.hashPassword("teacher123"),
                role = UserRole.TEACHER,
                departmentId = cseDeptId
            )
        )

        // 12 Students (matching Figure 4.2 & 4.4 & 4.6)
        val studentPass = PasswordHasher.hashPassword("student123")
        val akshatId = dao.insertUser(
            UserEntity(
                username = "akshat",
                fullName = "Akshat Vayu",
                registrationNo = "BU2023UGCS112",
                passwordHash = studentPass,
                role = UserRole.STUDENT,
                departmentId = cseDeptId
            )
        )
        val otherStudents = listOf(
            Triple("rohit", "Rohit Sood", "BU2023UGCS127"),
            Triple("manya", "Manya Dogra", "BU2023UGCS130"),
            Triple("aman", "Aman Chauhan", "BU2023UGCS103"),
            Triple("karan", "Karan Mehta", "BU2023UGCS104"),
            Triple("sneha", "Sneha Gupta", "BU2023UGCS124"),
            Triple("simran", "Simran Kaur", "BU2023UGCS107"),
            Triple("riya", "Riya Sharma", "BU2023UGCS101"),
            Triple("pooja", "Pooja Negi", "BU2023UGCS110"),
            Triple("ishita", "Ishita Bhardwaj", "BU2023UGCS118"),
            Triple("aarav", "Aarav Thakur", "BU2023UGCS109"),
            Triple("diya", "Diya Rana", "BU2023UGCS115")
        ).map { (uname, fname, reg) ->
            dao.insertUser(
                UserEntity(
                    username = uname,
                    fullName = fname,
                    registrationNo = reg,
                    passwordHash = studentPass,
                    role = UserRole.STUDENT,
                    departmentId = cseDeptId
                )
            )
        }
        val allStudents = listOf(akshatId) + otherStudents

        // Courses
        val cs301 = dao.insertCourse(CourseEntity(code = "CS301", title = "Database Management Systems", credits = 4, departmentId = cseDeptId))
        val cs302 = dao.insertCourse(CourseEntity(code = "CS302", title = "Operating Systems", credits = 4, departmentId = cseDeptId))
        val cs303 = dao.insertCourse(CourseEntity(code = "CS303", title = "Computer Networks", credits = 3, departmentId = cseDeptId))
        val cs304 = dao.insertCourse(CourseEntity(code = "CS304", title = "Software Engineering", credits = 3, departmentId = cseDeptId))
        val cs305 = dao.insertCourse(CourseEntity(code = "CS305", title = "Web Technologies", credits = 3, departmentId = cseDeptId))

        // Sections
        val sec301 = dao.insertSection(SectionEntity(courseId = cs301, name = "5th Sem A", academicYear = "2026-27", teacherId = anilId))
        val sec302 = dao.insertSection(SectionEntity(courseId = cs302, name = "5th Sem A", academicYear = "2026-27", teacherId = nehaId))
        val sec303 = dao.insertSection(SectionEntity(courseId = cs303, name = "5th Sem A", academicYear = "2026-27", teacherId = rakeshId))
        val sec304 = dao.insertSection(SectionEntity(courseId = cs304, name = "5th Sem A", academicYear = "2026-27", teacherId = anilId))
        val sec305 = dao.insertSection(SectionEntity(courseId = cs305, name = "5th Sem A", academicYear = "2026-27", teacherId = nehaId))
        val allSections = listOf(sec301, sec302, sec303, sec304, sec305)

        // Enroll all 12 students in all 5 sections
        for (studentId in allStudents) {
            for (sectionId in allSections) {
                dao.insertEnrollment(EnrollmentEntity(studentId = studentId, sectionId = sectionId))
            }
        }

        // Rooms
        val roomA101 = dao.insertRoom(RoomEntity(name = "A101", capacity = 60))
        val roomA102 = dao.insertRoom(RoomEntity(name = "A102", capacity = 60))
        val roomB201 = dao.insertRoom(RoomEntity(name = "B201", capacity = 45))
        val roomLab1 = dao.insertRoom(RoomEntity(name = "Lab-1", capacity = 30))

        // Clash-free Timetable Slots (Mon=0 .. Sat=5, matching Figure 4.3)
        val slotMon301 = dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec301, roomId = roomA101, day = 0, startMinutes = 9 * 60, endMinutes = 10 * 60))
        val slotMon302 = dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec302, roomId = roomA101, day = 0, startMinutes = 10 * 60, endMinutes = 11 * 60))
        val slotMon303 = dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec303, roomId = roomB201, day = 0, startMinutes = 11 * 60 + 15, endMinutes = 12 * 60 + 15))
        val slotTue304 = dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec304, roomId = roomA102, day = 1, startMinutes = 9 * 60, endMinutes = 10 * 60))
        val slotTue305 = dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec305, roomId = roomA102, day = 1, startMinutes = 10 * 60, endMinutes = 11 * 60))
        dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec301, roomId = roomA101, day = 2, startMinutes = 9 * 60, endMinutes = 10 * 60))
        dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec303, roomId = roomB201, day = 2, startMinutes = 10 * 60, endMinutes = 11 * 60))
        dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec305, roomId = roomLab1, day = 3, startMinutes = 11 * 60 + 15, endMinutes = 12 * 60 + 15))
        dao.insertTimetableSlot(TimetableSlotEntity(sectionId = sec301, roomId = roomA101, day = 5, startMinutes = 13 * 60 + 30, endMinutes = 14 * 60 + 30))

        // Historical closed attendance sessions & records for realistic dashboards & Figure 4.6 percentages:
        // CS301: 21 sessions -> Akshat 18/21 (85.7%)
        // CS302: 18 sessions -> Akshat 15/18 (83.3%)
        // CS303: 16 sessions -> Akshat 11/16 (68.8% - Below 75%)
        // CS304: 15 sessions -> Akshat 14/15 (93.3%)
        // CS305: 14 sessions -> Akshat 9/14  (64.3% - Below 75%)
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        suspend fun seedHistory(
            slotId: Long,
            totalSessions: Int,
            akshatPresentCount: Int,
            defaultDropModulo: Int
        ) {
            for (i in 0 until totalSessions) {
                val ts = now - (totalSessions - i) * dayMs
                val sessionId = dao.insertAttendanceSession(
                    AttendanceSessionEntity(
                        slotId = slotId,
                        dateIso = "2026-11-${(10 + i).coerceAtMost(30)}",
                        token = "hist_${slotId}_$i",
                        expiresAtMillis = ts,
                        isOpen = false
                    )
                )
                if (i < akshatPresentCount) {
                    dao.insertAttendanceRecord(
                        AttendanceRecordEntity(sessionId = sessionId, studentId = akshatId, markedAtMillis = ts + 1000)
                    )
                }
                otherStudents.forEachIndexed { idx, sid ->
                    val shouldAttend = ((idx + i) % defaultDropModulo) != 0
                    if (shouldAttend) {
                        dao.insertAttendanceRecord(
                            AttendanceRecordEntity(sessionId = sessionId, studentId = sid, markedAtMillis = ts + 1500 + idx * 100L)
                        )
                    }
                }
            }
        }

        seedHistory(slotMon301, totalSessions = 21, akshatPresentCount = 18, defaultDropModulo = 6)
        seedHistory(slotMon302, totalSessions = 18, akshatPresentCount = 15, defaultDropModulo = 6)
        seedHistory(slotMon303, totalSessions = 16, akshatPresentCount = 11, defaultDropModulo = 5)
        seedHistory(slotTue304, totalSessions = 15, akshatPresentCount = 14, defaultDropModulo = 7)
        seedHistory(slotTue305, totalSessions = 14, akshatPresentCount = 9, defaultDropModulo = 5)

        // Notices matching Figure 4.7
        dao.insertNotice(
            NoticeEntity(
                title = "Database Systems: assignment 2 deadline",
                body = "Assignment 2 (normalisation and SQL queries) must be submitted through the portal by Friday, 11 December.",
                authorId = anilId,
                departmentId = null,
                sectionId = sec301,
                createdAtMillis = now - 1 * dayMs
            )
        )
        dao.insertNotice(
            NoticeEntity(
                title = "Mid-semester examination schedule",
                body = "The mid-semester examinations for B.Tech CSE (5th semester) will begin on 14 December. The detailed date sheet is available with the department office.",
                authorId = adminId,
                departmentId = cseDeptId,
                sectionId = null,
                createdAtMillis = now - 2 * dayMs
            )
        )
        dao.insertNotice(
            NoticeEntity(
                title = "Attendance below 75%",
                body = "Students whose attendance is below 75% in any subject are advised to meet their class teacher. Condonation is not guaranteed.",
                authorId = adminId,
                departmentId = cseDeptId,
                sectionId = null,
                createdAtMillis = now - 3 * dayMs
            )
        )
        dao.insertNotice(
            NoticeEntity(
                title = "Computer Networks lab rescheduled",
                body = "The Computer Networks lab of Thursday is moved to Lab-1 at 11:15 AM.",
                authorId = rakeshId,
                departmentId = null,
                sectionId = sec303,
                createdAtMillis = now - 4 * dayMs
            )
        )
    }
}
