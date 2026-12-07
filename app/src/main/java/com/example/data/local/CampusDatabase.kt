package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class CampusConverters {
    @TypeConverter
    fun fromUserRole(role: UserRole): String = role.name

    @TypeConverter
    fun toUserRole(raw: String): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == raw } ?: UserRole.STUDENT
}

@Database(
    entities = [
        DepartmentEntity::class,
        UserEntity::class,
        CourseEntity::class,
        SectionEntity::class,
        EnrollmentEntity::class,
        RoomEntity::class,
        TimetableSlotEntity::class,
        AttendanceSessionEntity::class,
        AttendanceRecordEntity::class,
        NoticeEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(CampusConverters::class)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao
}
