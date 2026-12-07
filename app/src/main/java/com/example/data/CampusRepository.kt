package com.example.data

import android.content.Context
import androidx.room.Room
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.CampusDao
import com.example.data.local.CampusDatabase
import com.example.data.local.CourseEntity
import com.example.data.local.DatabaseSeeder
import com.example.data.local.DepartmentEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.NoticeEntity
import com.example.data.local.RoomEntity
import com.example.data.local.SectionEntity
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.domain.CampusConstants
import com.example.domain.ClashDetector
import com.example.domain.PasswordHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface MarkAttendanceResult {
    data class Success(val message: String, val courseCode: String, val courseTitle: String) : MarkAttendanceResult
    data class InvalidOrExpired(val reason: String) : MarkAttendanceResult
    data class NotEnrolled(val reason: String) : MarkAttendanceResult
    data class AlreadyMarked(val reason: String) : MarkAttendanceResult
    data class Unauthorized(val reason: String) : MarkAttendanceResult
}

data class CampusSnapshot(
    val departments: List<DepartmentEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val courses: List<CourseEntity> = emptyList(),
    val sections: List<SectionEntity> = emptyList(),
    val enrollments: List<EnrollmentEntity> = emptyList(),
    val rooms: List<RoomEntity> = emptyList(),
    val slots: List<TimetableSlotEntity> = emptyList(),
    val sessions: List<AttendanceSessionEntity> = emptyList(),
    val records: List<AttendanceRecordEntity> = emptyList(),
    val notices: List<NoticeEntity> = emptyList()
)

class CampusRepository(
    private val dao: CampusDao,
    private val sessionPrefs: SessionPreferences? = null
) {
    private val clashDetector = ClashDetector(dao)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentUser: Flow<UserEntity?> = sessionPrefs?.loggedInUserId
        ?.flatMapLatest { uid ->
            if (uid == null) flowOf(null) else dao.observeUserById(uid)
        } ?: flowOf(null)

    val campusData: Flow<CampusSnapshot> = combine(
        combine(
            dao.observeDepartments(),
            dao.observeUsers(),
            dao.observeCourses(),
            dao.observeSections(),
            dao.observeEnrollments()
        ) { depts, users, courses, sections, enrollments ->
            PartialA(depts, users, courses, sections, enrollments)
        },
        combine(
            dao.observeRooms(),
            dao.observeTimetableSlots(),
            dao.observeAttendanceSessions(),
            dao.observeAttendanceRecords(),
            dao.observeNotices()
        ) { rooms, slots, sessions, records, notices ->
            PartialB(rooms, slots, sessions, records, notices)
        }
    ) { a, b ->
        CampusSnapshot(
            departments = a.departments,
            users = a.users,
            courses = a.courses,
            sections = a.sections,
            enrollments = a.enrollments,
            rooms = b.rooms,
            slots = b.slots,
            sessions = b.sessions,
            records = b.records,
            notices = b.notices
        )
    }

    private data class PartialA(
        val departments: List<DepartmentEntity>,
        val users: List<UserEntity>,
        val courses: List<CourseEntity>,
        val sections: List<SectionEntity>,
        val enrollments: List<EnrollmentEntity>
    )

    private data class PartialB(
        val rooms: List<RoomEntity>,
        val slots: List<TimetableSlotEntity>,
        val sessions: List<AttendanceSessionEntity>,
        val records: List<AttendanceRecordEntity>,
        val notices: List<NoticeEntity>
    )

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(dao)
    }

    suspend fun login(username: String, password: String): Result<UserEntity> {
        ensureSeeded()
        val trimmed = username.trim()
        if (trimmed.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid username or password."))
        }
        val user = dao.getUserByUsername(trimmed)
            ?: return Result.failure(IllegalArgumentException("Invalid username or password."))
        if (!PasswordHasher.verifyPassword(password, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Invalid username or password."))
        }
        sessionPrefs?.setLoggedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun quickDemoLogin(role: UserRole): Result<UserEntity> {
        ensureSeeded()
        val targetUsername = when (role) {
            UserRole.ADMIN -> "admin"
            UserRole.TEACHER -> "anil"
            UserRole.STUDENT -> "akshat"
        }
        val user = dao.getUserByUsername(targetUsername)
            ?: return Result.failure(IllegalStateException("Demo user not found"))
        sessionPrefs?.setLoggedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun registerUser(
        username: String,
        fullName: String,
        password: String,
        role: UserRole,
        registrationNo: String,
        departmentId: Long?
    ): Result<UserEntity> {
        ensureSeeded()
        val uname = username.trim()
        val fname = fullName.trim()
        if (uname.length < 3) return Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
        if (fname.length < 2) return Result.failure(IllegalArgumentException("Full name is required."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (dao.getUserByUsername(uname) != null) {
            return Result.failure(IllegalArgumentException("Username '$uname' is already taken."))
        }
        val depts = dao.getAllDepartments()
        val resolvedDeptId = departmentId ?: depts.firstOrNull()?.id
        val userId = dao.insertUser(
            UserEntity(
                username = uname,
                fullName = fname,
                registrationNo = registrationNo.trim(),
                passwordHash = PasswordHasher.hashPassword(password),
                role = role,
                departmentId = resolvedDeptId
            )
        )
        val created = dao.getUserById(userId)!!
        sessionPrefs?.setLoggedInUserId(userId)
        return Result.success(created)
    }

    suspend fun logout() {
        sessionPrefs?.setLoggedInUserId(null)
    }

    // --- Admin Management (FR2) ---
    suspend fun createDepartment(name: String, code: String): Result<Long> = runCatching {
        val cleanName = name.trim()
        val cleanCode = code.trim().uppercase(Locale.US)
        require(cleanName.isNotEmpty() && cleanCode.isNotEmpty()) { "Department name and code are required." }
        dao.insertDepartment(DepartmentEntity(name = cleanName, code = cleanCode))
    }

    suspend fun createUserAsAdmin(
        username: String,
        fullName: String,
        password: String,
        role: UserRole,
        registrationNo: String,
        departmentId: Long?
    ): Result<Long> = runCatching {
        val uname = username.trim()
        val fname = fullName.trim()
        require(uname.length >= 3) { "Username must be at least 3 characters." }
        require(fname.length >= 2) { "Full name is required." }
        require(password.length >= 6) { "Password must be at least 6 characters." }
        require(dao.getUserByUsername(uname) == null) { "Username already exists." }
        dao.insertUser(
            UserEntity(
                username = uname,
                fullName = fname,
                registrationNo = registrationNo.trim(),
                passwordHash = PasswordHasher.hashPassword(password),
                role = role,
                departmentId = departmentId
            )
        )
    }

    suspend fun createCourse(code: String, title: String, credits: Int, departmentId: Long): Result<Long> = runCatching {
        val cleanCode = code.trim().uppercase(Locale.US)
        val cleanTitle = title.trim()
        require(cleanCode.isNotEmpty() && cleanTitle.isNotEmpty()) { "Course code and title are required." }
        require(credits in 1..10) { "Credits must be between 1 and 10." }
        dao.insertCourse(CourseEntity(code = cleanCode, title = cleanTitle, credits = credits, departmentId = departmentId))
    }

    suspend fun createSection(courseId: Long, name: String, academicYear: String, teacherId: Long): Result<Long> = runCatching {
        val cleanName = name.trim()
        val cleanYear = academicYear.trim()
        require(cleanName.isNotEmpty() && cleanYear.isNotEmpty()) { "Section name and academic year are required." }
        dao.insertSection(SectionEntity(courseId = courseId, name = cleanName, academicYear = cleanYear, teacherId = teacherId))
    }

    suspend fun toggleEnrollment(studentId: Long, sectionId: Long): Result<Unit> = runCatching {
        if (dao.isStudentEnrolled(studentId, sectionId)) {
            dao.deleteEnrollment(studentId, sectionId)
        } else {
            dao.insertEnrollment(EnrollmentEntity(studentId = studentId, sectionId = sectionId))
        }
    }

    suspend fun createRoom(name: String, capacity: Int): Result<Long> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Room name is required." }
        require(capacity > 0) { "Capacity must be positive." }
        dao.insertRoom(RoomEntity(name = cleanName, capacity = capacity))
    }

    // --- Timetable & Clash Detection (FR3) ---
    suspend fun saveTimetableSlot(
        sectionId: Long,
        roomId: Long,
        day: Int,
        startMinutes: Int,
        endMinutes: Int,
        editSlotId: Long? = null
    ): List<String> {
        val clashes = clashDetector.findClashes(
            sectionId = sectionId,
            roomId = roomId,
            day = day,
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            excludeSlotId = editSlotId
        )
        if (clashes.isNotEmpty()) return clashes

        if (editSlotId == null) {
            dao.insertTimetableSlot(
                TimetableSlotEntity(
                    sectionId = sectionId,
                    roomId = roomId,
                    day = day,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes
                )
            )
        } else {
            dao.updateTimetableSlot(
                TimetableSlotEntity(
                    id = editSlotId,
                    sectionId = sectionId,
                    roomId = roomId,
                    day = day,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes
                )
            )
        }
        return emptyList()
    }

    suspend fun deleteTimetableSlot(slotId: Long) {
        dao.deleteTimetableSlot(slotId)
    }

    // --- Teacher QR Session Workflow (FR4) ---
    suspend fun openOrGetSession(slotId: Long, nowMillis: Long = System.currentTimeMillis()): AttendanceSessionEntity {
        val existing = dao.getOpenSessionForSlot(slotId)
        if (existing != null) {
            return if (existing.expiresAtMillis <= nowMillis) {
                rotateSessionToken(existing.id, nowMillis)
            } else {
                existing
            }
        }
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        val newToken = PasswordHasher.generateQrToken()
        val expiresAt = nowMillis + CampusConstants.QR_TOKEN_TTL_SECONDS * 1000L
        val id = dao.insertAttendanceSession(
            AttendanceSessionEntity(
                slotId = slotId,
                dateIso = dateIso,
                token = newToken,
                expiresAtMillis = expiresAt,
                isOpen = true
            )
        )
        return dao.getSessionById(id)!!
    }

    suspend fun rotateSessionToken(sessionId: Long, nowMillis: Long = System.currentTimeMillis()): AttendanceSessionEntity {
        val newToken = PasswordHasher.generateQrToken()
        val expiresAt = nowMillis + CampusConstants.QR_TOKEN_TTL_SECONDS * 1000L
        dao.updateSessionToken(sessionId, newToken, expiresAt)
        return dao.getSessionById(sessionId)!!
    }

    suspend fun closeSession(sessionId: Long) {
        dao.closeSession(sessionId)
    }

    suspend fun toggleManualAttendance(sessionId: Long, studentId: Long, nowMillis: Long = System.currentTimeMillis()) {
        if (dao.hasAttendanceRecord(sessionId, studentId)) {
            dao.deleteAttendanceRecord(sessionId, studentId)
        } else {
            dao.insertAttendanceRecord(
                AttendanceRecordEntity(sessionId = sessionId, studentId = studentId, markedAtMillis = nowMillis)
            )
        }
    }

    // --- Student QR Verification (FR5, Listing 3.6) ---
    suspend fun markAttendanceByToken(
        studentId: Long,
        token: String,
        nowMillis: Long = System.currentTimeMillis()
    ): MarkAttendanceResult {
        val user = dao.getUserById(studentId)
        if (user == null || user.role != UserRole.STUDENT) {
            return MarkAttendanceResult.Unauthorized("Only enrolled students can mark attendance.")
        }

        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) {
            return MarkAttendanceResult.InvalidOrExpired("Invalid or expired QR code.")
        }

        val session = dao.findValidOpenSessionByToken(cleanToken, nowMillis)
            ?: return MarkAttendanceResult.InvalidOrExpired("Invalid or expired QR code.")

        val slot = dao.getSlotById(session.slotId)
            ?: return MarkAttendanceResult.InvalidOrExpired("Session timetable slot no longer exists.")

        val enrolled = dao.isStudentEnrolled(studentId, slot.sectionId)
        if (!enrolled) {
            return MarkAttendanceResult.NotEnrolled("You are not enrolled in this class.")
        }

        val already = dao.hasAttendanceRecord(session.id, studentId)
        if (already) {
            return MarkAttendanceResult.AlreadyMarked("Attendance already marked.")
        }

        val inserted = dao.insertAttendanceRecord(
            AttendanceRecordEntity(sessionId = session.id, studentId = studentId, markedAtMillis = nowMillis)
        )
        if (inserted == -1L) {
            return MarkAttendanceResult.AlreadyMarked("Attendance already marked.")
        }

        val section = dao.getSectionById(slot.sectionId)
        val course = dao.getAllCourses().firstOrNull { it.id == section?.courseId }
        return MarkAttendanceResult.Success(
            message = "Attendance marked successfully.",
            courseCode = course?.code ?: "",
            courseTitle = course?.title ?: ""
        )
    }

    // --- Notices (FR7) ---
    suspend fun postNotice(
        authorId: Long,
        title: String,
        body: String,
        departmentId: Long?,
        sectionId: Long?
    ): Result<Long> = runCatching {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Notice title and message are required." }
        require(departmentId != null || sectionId != null) { "Select a department or section target." }
        dao.insertNotice(
            NoticeEntity(
                title = cleanTitle,
                body = cleanBody,
                authorId = authorId,
                departmentId = departmentId,
                sectionId = sectionId,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: CampusRepository? = null

        fun getInstance(context: Context): CampusRepository {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val db = Room.databaseBuilder(
                    appContext,
                    CampusDatabase::class.java,
                    "smart_campus.db"
                ).build()
                val repo = CampusRepository(
                    dao = db.campusDao(),
                    sessionPrefs = SessionPreferences(appContext)
                )
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    repo.ensureSeeded()
                }
                INSTANCE = repo
                repo
            }
        }
    }
}
