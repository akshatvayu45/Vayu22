package com.example

import com.example.data.CampusRepository
import com.example.data.MarkAttendanceResult
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.CampusDao
import com.example.data.local.CourseEntity
import com.example.data.local.DepartmentEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.NoticeEntity
import com.example.data.local.RoomEntity
import com.example.data.local.SectionEntity
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.domain.AttendanceCalculator
import com.example.domain.CampusConstants
import com.example.domain.ClashDetector
import com.example.domain.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SmartCampusTest {

    private lateinit var dao: FakeCampusDao
    private lateinit var repository: CampusRepository
    private lateinit var clashDetector: ClashDetector

    private var deptId = 0L
    private var teacher1Id = 0L
    private var teacher2Id = 0L
    private var studentEnrolledId = 0L
    private var studentOutsiderId = 0L
    private var section1Id = 0L
    private var section2SameStudentId = 0L
    private var section3NoSharedStudentId = 0L
    private var roomA101Id = 0L
    private var roomB201Id = 0L

    @Before
    fun setUp() = runTest {
        dao = FakeCampusDao()
        repository = CampusRepository(dao, null)
        clashDetector = ClashDetector(dao)

        deptId = dao.insertDepartment(DepartmentEntity(name = "CSE", code = "CSE"))
        teacher1Id = dao.insertUser(
            UserEntity(username = "t1", fullName = "Teacher One", passwordHash = PasswordHasher.hashPassword("pw"), role = UserRole.TEACHER, departmentId = deptId)
        )
        teacher2Id = dao.insertUser(
            UserEntity(username = "t2", fullName = "Teacher Two", passwordHash = PasswordHasher.hashPassword("pw"), role = UserRole.TEACHER, departmentId = deptId)
        )
        studentEnrolledId = dao.insertUser(
            UserEntity(username = "s1", fullName = "Student One", passwordHash = PasswordHasher.hashPassword("pw"), role = UserRole.STUDENT, departmentId = deptId)
        )
        studentOutsiderId = dao.insertUser(
            UserEntity(username = "s2", fullName = "Student Two", passwordHash = PasswordHasher.hashPassword("pw"), role = UserRole.STUDENT, departmentId = deptId)
        )

        val c1 = dao.insertCourse(CourseEntity(code = "CS301", title = "DBMS", credits = 4, departmentId = deptId))
        val c2 = dao.insertCourse(CourseEntity(code = "CS302", title = "OS", credits = 4, departmentId = deptId))
        val c3 = dao.insertCourse(CourseEntity(code = "CS303", title = "CN", credits = 3, departmentId = deptId))

        section1Id = dao.insertSection(SectionEntity(courseId = c1, name = "A", academicYear = "2026-27", teacherId = teacher1Id))
        section2SameStudentId = dao.insertSection(SectionEntity(courseId = c2, name = "A", academicYear = "2026-27", teacherId = teacher2Id))
        section3NoSharedStudentId = dao.insertSection(SectionEntity(courseId = c3, name = "B", academicYear = "2026-27", teacherId = teacher2Id))

        dao.insertEnrollment(EnrollmentEntity(studentId = studentEnrolledId, sectionId = section1Id))
        dao.insertEnrollment(EnrollmentEntity(studentId = studentEnrolledId, sectionId = section2SameStudentId))
        dao.insertEnrollment(EnrollmentEntity(studentId = studentOutsiderId, sectionId = section3NoSharedStudentId))

        roomA101Id = dao.insertRoom(RoomEntity(name = "A101", capacity = 60))
        roomB201Id = dao.insertRoom(RoomEntity(name = "B201", capacity = 45))

        dao.insertTimetableSlot(
            TimetableSlotEntity(sectionId = section1Id, roomId = roomA101Id, day = 0, startMinutes = 9 * 60, endMinutes = 10 * 60)
        )
    }

    @Test
    fun `T2 overlapping slot in same room is rejected`() = runTest {
        val msgs = clashDetector.findClashes(
            sectionId = section3NoSharedStudentId,
            roomId = roomA101Id,
            day = 0,
            startMinutes = 9 * 60 + 30,
            endMinutes = 10 * 60 + 30
        )
        assertTrue(msgs.any { it.contains("A101") })
    }

    @Test
    fun `overlapping slot with same teacher is rejected`() = runTest {
        val c4 = dao.insertCourse(CourseEntity(code = "CS304", title = "SE", credits = 3, departmentId = deptId))
        val secSameTeacher = dao.insertSection(SectionEntity(courseId = c4, name = "B", academicYear = "2026-27", teacherId = teacher1Id))
        val msgs = clashDetector.findClashes(
            sectionId = secSameTeacher,
            roomId = roomB201Id,
            day = 0,
            startMinutes = 9 * 60 + 30,
            endMinutes = 10 * 60 + 30
        )
        assertTrue(msgs.any { it.contains("teacher") })
    }

    @Test
    fun `overlapping slot with shared enrolled student is rejected`() = runTest {
        val msgs = clashDetector.findClashes(
            sectionId = section2SameStudentId,
            roomId = roomB201Id,
            day = 0,
            startMinutes = 9 * 60 + 15,
            endMinutes = 10 * 60 + 15
        )
        assertTrue(msgs.any { it.contains("enrolled students") })
    }

    @Test
    fun `T3 back to back classes are allowed`() = runTest {
        val msgs = clashDetector.findClashes(
            sectionId = section3NoSharedStudentId,
            roomId = roomA101Id,
            day = 0,
            startMinutes = 10 * 60,
            endMinutes = 11 * 60
        )
        assertEquals(emptyList<String>(), msgs)
    }

    @Test
    fun `different day is allowed`() = runTest {
        val msgs = clashDetector.findClashes(
            sectionId = section3NoSharedStudentId,
            roomId = roomA101Id,
            day = 1,
            startMinutes = 9 * 60,
            endMinutes = 10 * 60
        )
        assertEquals(emptyList<String>(), msgs)
    }

    @Test
    fun `T4 T5 T6 T7 qr attendance lifecycle checks`() = runTest {
        val slotId = dao.findOverlappingSlots(0, 9 * 60, 10 * 60).first().id
        val now = 1_700_000_000_000L
        val session = repository.openOrGetSession(slotId, now)

        // T7: Not enrolled student refused
        val nonEnrolledRes = repository.markAttendanceByToken(studentOutsiderId, session.token, now + 1000L)
        assertTrue(nonEnrolledRes is MarkAttendanceResult.NotEnrolled)

        // T6: Expired token refused
        val expiredRes = repository.markAttendanceByToken(
            studentEnrolledId,
            session.token,
            now + (CampusConstants.QR_TOKEN_TTL_SECONDS + 5) * 1000L
        )
        assertTrue(expiredRes is MarkAttendanceResult.InvalidOrExpired)

        // T4: Valid scan marks attendance once
        val successRes = repository.markAttendanceByToken(studentEnrolledId, session.token, now + 5000L)
        assertTrue(successRes is MarkAttendanceResult.Success)

        // T5: Duplicate scan refused
        val duplicateRes = repository.markAttendanceByToken(studentEnrolledId, session.token, now + 6000L)
        assertTrue(duplicateRes is MarkAttendanceResult.AlreadyMarked)
    }

    @Test
    fun `T8 attendance percentage and low warning at 70 percent`() {
        val slots = listOf(TimetableSlotEntity(id = 1, sectionId = 10, roomId = 1, day = 0, startMinutes = 540, endMinutes = 600))
        val sessions = (1L..10L).map { AttendanceSessionEntity(id = it, slotId = 1, dateIso = "2026-12-0$it", token = "t$it", expiresAtMillis = 0L, isOpen = false) }
        val records = (1L..7L).map { AttendanceRecordEntity(id = it, sessionId = it, studentId = 99, markedAtMillis = 0L) }

        val pct = AttendanceCalculator.calculatePercentage(99, 10, slots, sessions, records)
        assertEquals(70.0, pct)
        assertTrue(AttendanceCalculator.isLow(pct))
        assertFalse(AttendanceCalculator.isLow(75.0))
        assertFalse(AttendanceCalculator.isLow(null))
    }

    @Test
    fun `password hashing verifies correctly`() {
        val hash = PasswordHasher.hashPassword("admin123")
        assertTrue(PasswordHasher.verifyPassword("admin123", hash))
        assertFalse(PasswordHasher.verifyPassword("wrong", hash))
    }
}

private class FakeCampusDao : CampusDao {
    private var nextId = 1L
    private val depts = MutableStateFlow<List<DepartmentEntity>>(emptyList())
    private val users = MutableStateFlow<List<UserEntity>>(emptyList())
    private val courses = MutableStateFlow<List<CourseEntity>>(emptyList())
    private val sections = MutableStateFlow<List<SectionEntity>>(emptyList())
    private val enrollments = MutableStateFlow<List<EnrollmentEntity>>(emptyList())
    private val rooms = MutableStateFlow<List<RoomEntity>>(emptyList())
    private val slots = MutableStateFlow<List<TimetableSlotEntity>>(emptyList())
    private val sessions = MutableStateFlow<List<AttendanceSessionEntity>>(emptyList())
    private val records = MutableStateFlow<List<AttendanceRecordEntity>>(emptyList())
    private val notices = MutableStateFlow<List<NoticeEntity>>(emptyList())

    override fun observeDepartments(): Flow<List<DepartmentEntity>> = depts
    override suspend fun getAllDepartments(): List<DepartmentEntity> = depts.value
    override suspend fun insertDepartment(dept: DepartmentEntity): Long {
        val item = dept.copy(id = nextId++)
        depts.value = depts.value + item
        return item.id
    }

    override fun observeUsers(): Flow<List<UserEntity>> = users
    override fun observeUserById(id: Long): Flow<UserEntity?> = users.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getUserById(id: Long): UserEntity? = users.value.firstOrNull { it.id == id }
    override suspend fun getUserByUsername(username: String): UserEntity? = users.value.firstOrNull { it.username.equals(username, ignoreCase = true) }
    override suspend fun getUserCount(): Int = users.value.size
    override suspend fun insertUser(user: UserEntity): Long {
        val item = user.copy(id = nextId++)
        users.value = users.value + item
        return item.id
    }

    override fun observeCourses(): Flow<List<CourseEntity>> = courses
    override suspend fun getAllCourses(): List<CourseEntity> = courses.value
    override suspend fun insertCourse(course: CourseEntity): Long {
        val item = course.copy(id = nextId++)
        courses.value = courses.value + item
        return item.id
    }

    override fun observeSections(): Flow<List<SectionEntity>> = sections
    override suspend fun getSectionById(id: Long): SectionEntity? = sections.value.firstOrNull { it.id == id }
    override suspend fun getAllSections(): List<SectionEntity> = sections.value
    override suspend fun insertSection(section: SectionEntity): Long {
        val item = section.copy(id = nextId++)
        sections.value = sections.value + item
        return item.id
    }

    override fun observeEnrollments(): Flow<List<EnrollmentEntity>> = enrollments
    override suspend fun getStudentIdsInSection(sectionId: Long): List<Long> =
        enrollments.value.filter { it.sectionId == sectionId }.map { it.studentId }
    override suspend fun isStudentEnrolled(studentId: Long, sectionId: Long): Boolean =
        enrollments.value.any { it.studentId == studentId && it.sectionId == sectionId }
    override suspend fun insertEnrollment(enrollment: EnrollmentEntity): Long {
        if (isStudentEnrolled(enrollment.studentId, enrollment.sectionId)) return -1L
        val item = enrollment.copy(id = nextId++)
        enrollments.value = enrollments.value + item
        return item.id
    }
    override suspend fun deleteEnrollment(studentId: Long, sectionId: Long) {
        enrollments.value = enrollments.value.filterNot { it.studentId == studentId && it.sectionId == sectionId }
    }

    override fun observeRooms(): Flow<List<RoomEntity>> = rooms
    override suspend fun getRoomById(id: Long): RoomEntity? = rooms.value.firstOrNull { it.id == id }
    override suspend fun insertRoom(room: RoomEntity): Long {
        val item = room.copy(id = nextId++)
        rooms.value = rooms.value + item
        return item.id
    }

    override fun observeTimetableSlots(): Flow<List<TimetableSlotEntity>> = slots
    override suspend fun findOverlappingSlots(day: Int, startMinutes: Int, endMinutes: Int): List<TimetableSlotEntity> =
        slots.value.filter { it.day == day && it.startMinutes < endMinutes && it.endMinutes > startMinutes }
    override suspend fun getSlotById(id: Long): TimetableSlotEntity? = slots.value.firstOrNull { it.id == id }
    override suspend fun insertTimetableSlot(slot: TimetableSlotEntity): Long {
        val item = slot.copy(id = nextId++)
        slots.value = slots.value + item
        return item.id
    }
    override suspend fun updateTimetableSlot(slot: TimetableSlotEntity) {
        slots.value = slots.value.map { if (it.id == slot.id) slot else it }
    }
    override suspend fun deleteTimetableSlot(slotId: Long) {
        slots.value = slots.value.filterNot { it.id == slotId }
    }

    override fun observeAttendanceSessions(): Flow<List<AttendanceSessionEntity>> = sessions
    override suspend fun getSessionById(id: Long): AttendanceSessionEntity? = sessions.value.firstOrNull { it.id == id }
    override suspend fun findValidOpenSessionByToken(token: String, nowMillis: Long): AttendanceSessionEntity? =
        sessions.value.firstOrNull { it.token == token && it.isOpen && it.expiresAtMillis > nowMillis }
    override suspend fun getOpenSessionForSlot(slotId: Long): AttendanceSessionEntity? =
        sessions.value.lastOrNull { it.slotId == slotId && it.isOpen }
    override suspend fun insertAttendanceSession(session: AttendanceSessionEntity): Long {
        val item = session.copy(id = nextId++)
        sessions.value = sessions.value + item
        return item.id
    }
    override suspend fun updateSessionToken(sessionId: Long, token: String, expiresAtMillis: Long) {
        sessions.value = sessions.value.map {
            if (it.id == sessionId) it.copy(token = token, expiresAtMillis = expiresAtMillis) else it
        }
    }
    override suspend fun closeSession(sessionId: Long) {
        sessions.value = sessions.value.map { if (it.id == sessionId) it.copy(isOpen = false) else it }
    }

    override fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>> = records
    override suspend fun hasAttendanceRecord(sessionId: Long, studentId: Long): Boolean =
        records.value.any { it.sessionId == sessionId && it.studentId == studentId }
    override suspend fun insertAttendanceRecord(record: AttendanceRecordEntity): Long {
        if (hasAttendanceRecord(record.sessionId, record.studentId)) return -1L
        val item = record.copy(id = nextId++)
        records.value = records.value + item
        return item.id
    }
    override suspend fun deleteAttendanceRecord(sessionId: Long, studentId: Long) {
        records.value = records.value.filterNot { it.sessionId == sessionId && it.studentId == studentId }
    }

    override fun observeNotices(): Flow<List<NoticeEntity>> = notices
    override suspend fun insertNotice(notice: NoticeEntity): Long {
        val item = notice.copy(id = nextId++)
        notices.value = notices.value + item
        return item.id
    }
}
