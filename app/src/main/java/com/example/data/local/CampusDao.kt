package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CampusDao {
    // Departments
    @Query("SELECT * FROM departments ORDER BY name ASC")
    fun observeDepartments(): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments ORDER BY name ASC")
    suspend fun getAllDepartments(): List<DepartmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDepartment(dept: DepartmentEntity): Long

    // Users
    @Query("SELECT * FROM users ORDER BY role ASC, fullName ASC")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    // Courses
    @Query("SELECT * FROM courses ORDER BY code ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY code ASC")
    suspend fun getAllCourses(): List<CourseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCourse(course: CourseEntity): Long

    // Sections
    @Query("SELECT * FROM sections ORDER BY id ASC")
    fun observeSections(): Flow<List<SectionEntity>>

    @Query("SELECT * FROM sections WHERE id = :id")
    suspend fun getSectionById(id: Long): SectionEntity?

    @Query("SELECT * FROM sections ORDER BY id ASC")
    suspend fun getAllSections(): List<SectionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSection(section: SectionEntity): Long

    // Enrollments
    @Query("SELECT * FROM enrollments")
    fun observeEnrollments(): Flow<List<EnrollmentEntity>>

    @Query("SELECT studentId FROM enrollments WHERE sectionId = :sectionId")
    suspend fun getStudentIdsInSection(sectionId: Long): List<Long>

    @Query("SELECT EXISTS(SELECT 1 FROM enrollments WHERE studentId = :studentId AND sectionId = :sectionId)")
    suspend fun isStudentEnrolled(studentId: Long, sectionId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEnrollment(enrollment: EnrollmentEntity): Long

    @Query("DELETE FROM enrollments WHERE studentId = :studentId AND sectionId = :sectionId")
    suspend fun deleteEnrollment(studentId: Long, sectionId: Long)

    // Rooms
    @Query("SELECT * FROM rooms ORDER BY name ASC")
    fun observeRooms(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun getRoomById(id: Long): RoomEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoom(room: RoomEntity): Long

    // Timetable Slots
    @Query("SELECT * FROM timetable_slots ORDER BY day ASC, startMinutes ASC")
    fun observeTimetableSlots(): Flow<List<TimetableSlotEntity>>

    @Query("SELECT * FROM timetable_slots WHERE day = :day AND startMinutes < :endMinutes AND endMinutes > :startMinutes")
    suspend fun findOverlappingSlots(day: Int, startMinutes: Int, endMinutes: Int): List<TimetableSlotEntity>

    @Query("SELECT * FROM timetable_slots WHERE id = :id")
    suspend fun getSlotById(id: Long): TimetableSlotEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTimetableSlot(slot: TimetableSlotEntity): Long

    @Update
    suspend fun updateTimetableSlot(slot: TimetableSlotEntity)

    @Query("DELETE FROM timetable_slots WHERE id = :slotId")
    suspend fun deleteTimetableSlot(slotId: Long)

    // Attendance Sessions
    @Query("SELECT * FROM attendance_sessions ORDER BY id DESC")
    fun observeAttendanceSessions(): Flow<List<AttendanceSessionEntity>>

    @Query("SELECT * FROM attendance_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): AttendanceSessionEntity?

    @Query("SELECT * FROM attendance_sessions WHERE token = :token AND isOpen = 1 AND expiresAtMillis > :nowMillis LIMIT 1")
    suspend fun findValidOpenSessionByToken(token: String, nowMillis: Long): AttendanceSessionEntity?

    @Query("SELECT * FROM attendance_sessions WHERE slotId = :slotId AND isOpen = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getOpenSessionForSlot(slotId: Long): AttendanceSessionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttendanceSession(session: AttendanceSessionEntity): Long

    @Query("UPDATE attendance_sessions SET token = :token, expiresAtMillis = :expiresAtMillis WHERE id = :sessionId")
    suspend fun updateSessionToken(sessionId: Long, token: String, expiresAtMillis: Long)

    @Query("UPDATE attendance_sessions SET isOpen = 0 WHERE id = :sessionId")
    suspend fun closeSession(sessionId: Long)

    // Attendance Records
    @Query("SELECT * FROM attendance_records ORDER BY markedAtMillis DESC")
    fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM attendance_records WHERE sessionId = :sessionId AND studentId = :studentId)")
    suspend fun hasAttendanceRecord(sessionId: Long, studentId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttendanceRecord(record: AttendanceRecordEntity): Long

    @Query("DELETE FROM attendance_records WHERE sessionId = :sessionId AND studentId = :studentId")
    suspend fun deleteAttendanceRecord(sessionId: Long, studentId: Long)

    // Notices
    @Query("SELECT * FROM notices ORDER BY createdAtMillis DESC")
    fun observeNotices(): Flow<List<NoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotice(notice: NoticeEntity): Long
}
