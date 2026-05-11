package com.jkuat.attendsafe.data.local

import androidx.room.*
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.jkuat.attendsafe.data.model.*
import kotlinx.coroutines.flow.Flow

// ─── TYPE CONVERTERS ──────────────────────────────────────────────────────────
class Converters {
    private val gson = Gson()

    @TypeConverter fun fromUserRole(r: UserRole): String = r.name
    @TypeConverter fun toUserRole(s: String): UserRole = UserRole.valueOf(s)

    @TypeConverter fun fromStringList(list: List<String>): String = gson.toJson(list)
    @TypeConverter fun toStringList(s: String): List<String> =
        gson.fromJson(s, object : TypeToken<List<String>>() {}.type) ?: emptyList()
}

// ─── DAOs ─────────────────────────────────────────────────────────────────────
@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsersSync(): List<User>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: String): User?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE approved = 0")
    fun getPendingUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE role = :role AND approved = 1")
    fun getUsersByRole(role: UserRole): Flow<List<User>>

    @Query("SELECT * FROM users WHERE role = :role")
    fun getUsersByRoleAll(role: UserRole): Flow<List<User>>

    @Query("UPDATE users SET approved = :approved WHERE id = :id")
    suspend fun setApproved(id: String, approved: Boolean)

    @Query("UPDATE users SET fcmToken = :token WHERE id = :id")
    suspend fun updateFcmToken(id: String, token: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: User)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<User>)

    @Delete
    suspend fun delete(user: User)
}

@Dao
interface ClassDao {
    @Query("SELECT * FROM classes ORDER BY day, startTime")
    fun getAllClasses(): Flow<List<ClassUnit>>

    @Query("SELECT * FROM classes WHERE active = 1")
    fun getActiveClasses(): Flow<List<ClassUnit>>

    @Query("SELECT * FROM classes WHERE lecturerId = :lecturerId")
    fun getClassesByLecturer(lecturerId: String): Flow<List<ClassUnit>>

    @Query("SELECT * FROM classes WHERE lecturerId = :lecturerId")
    suspend fun getClassesByLecturerSync(lecturerId: String): List<ClassUnit>

    @Query("SELECT * FROM classes WHERE id = :id")
    suspend fun getClassById(id: String): ClassUnit?

    @Query("UPDATE classes SET active = :active WHERE id = :id")
    suspend fun setActive(id: String, active: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cls: ClassUnit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(classes: List<ClassUnit>)

    @Delete
    suspend fun delete(cls: ClassUnit)
}

@Dao
interface GeofenceDao {
    @Query("SELECT * FROM geofence_configs WHERE classId = :classId")
    suspend fun getForClass(classId: String): GeofenceConfig?

    @Query("SELECT * FROM geofence_configs WHERE classId = :classId")
    fun observeForClass(classId: String): Flow<GeofenceConfig?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: GeofenceConfig)

    @Query("DELETE FROM geofence_configs WHERE classId = :classId")
    suspend fun deleteForClass(classId: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY signedAt DESC")
    fun getAll(): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId ORDER BY signedAt DESC")
    fun getForStudent(studentId: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE classId = :classId ORDER BY signedAt DESC")
    fun getForClass(classId: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE classId IN (:classIds) ORDER BY signedAt DESC")
    fun getForClasses(classIds: List<String>): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE classId = :classId")
    suspend fun getForClassSync(classId: String): List<AttendanceRecord>

    @Query("""
        SELECT * FROM attendance 
        WHERE studentId = :studentId AND classId = :classId
        AND signedAt > :dayStart
    """)
    suspend fun getForStudentClassToday(
        studentId: String, classId: String, dayStart: Long,
    ): AttendanceRecord?

    @Query("SELECT * FROM attendance WHERE synced = 0")
    suspend fun getUnsynced(): List<AttendanceRecord>

    @Query("UPDATE attendance SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AttendanceRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<AttendanceRecord>)

    @Delete
    suspend fun delete(record: AttendanceRecord)

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}

// ─── DATABASE ─────────────────────────────────────────────────────────────────
@Database(
    entities = [User::class, ClassUnit::class, GeofenceConfig::class, AttendanceRecord::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AttendSafeDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun classDao(): ClassDao
    abstract fun geofenceDao(): GeofenceDao
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        const val DB_NAME = "attendsafe_db"
    }
}
