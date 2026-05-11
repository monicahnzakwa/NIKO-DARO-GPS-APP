package com.jkuat.attendsafe.data.model

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

// ─── USER ────────────────────────────────────────────────────────────────────
@Parcelize
@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String = "",          // Firebase UID
    val name: String = "",
    val email: String = "",
    val role: UserRole = UserRole.STUDENT,
    val regNo: String = "",
    val course: String = "",
    val approved: Boolean = false,
    val fcmToken: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastSeen: Long = System.currentTimeMillis(),
) : Parcelable

enum class UserRole { STUDENT, LECTURER, ADMIN }

// ─── CLASS (UNIT) ─────────────────────────────────────────────────────────────
@Parcelize
@Entity(tableName = "classes")
data class ClassUnit(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val code: String = "",
    val lecturerId: String = "",
    val room: String = "",
    val day: String = "",
    val startTime: String = "08:00",
    val endTime: String = "10:00",
    val active: Boolean = false,            // session open/closed
    val enrolledStudentIds: List<String> = emptyList()
) : Parcelable

// ─── GEOFENCE CONFIG ─────────────────────────────────────────────────────────
/**
 * Lecturers set this per-session. Synced to Firestore so all enrolled
 * students instantly receive the correct geofence coordinates.
 *
 * If [useManual] is true → use [manualLat]/[manualLng] instead of real GPS.
 */
@Parcelize
@Entity(tableName = "geofence_configs")
data class GeofenceConfig(
    @PrimaryKey val classId: String = "",
    val lat: Double = -1.09455,             // default: JKUAT COPAS
    val lng: Double = 37.01388,
    val radiusMeters: Float = 150f,
    val useManual: Boolean = false,         // lecturer override flag
    val manualLat: Double = -1.09455,
    val manualLng: Double = 37.01388,
    val locationLabel: String = "JKUAT COPAS",
    val setByLecturerId: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable {
    /** Returns the effective lat/lng (manual or live) */
    fun effectiveLat() = if (useManual) manualLat else lat
    fun effectiveLng() = if (useManual) manualLng else lng
}

// ─── ATTENDANCE RECORD ────────────────────────────────────────────────────────
@Parcelize
@Entity(
    tableName = "attendance",
    primaryKeys = ["id"]
)
data class AttendanceRecord(
    val id: String = "",
    val studentId: String = "",
    val classId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val distanceMeters: Int = 0,
    val accuracyMeters: Float = 0f,
    val signedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,            // local-only until synced to Firestore
    val verifiedByServer: Boolean = false,
    val deviceId: String = ""
) : Parcelable

// ─── SYNC EVENTS (lecturer → student push) ───────────────────────────────────
/**
 * When a lecturer opens a session or changes the geofence, a SyncEvent
 * is written to Firestore. Students listen via Firestore snapshot listeners
 * and update their local GeofenceConfig in real-time.
 */
data class SyncEvent(
    val eventId: String = "",
    val classId: String = "",
    val type: SyncEventType = SyncEventType.SESSION_OPENED,
    val geofenceConfig: GeofenceConfig? = null,
    val triggeredBy: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

enum class SyncEventType {
    SESSION_OPENED,
    SESSION_CLOSED,
    GEOFENCE_UPDATED,
    ATTENDANCE_CONFIRMED
}

// ─── PENDING REGISTRATION ─────────────────────────────────────────────────────
data class PendingRegistration(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val role: UserRole = UserRole.STUDENT,
    val regNo: String = "",
    val course: String = "",
    val requestedAt: Long = System.currentTimeMillis()
)

data class AttendanceDisplayModel(
    val record: AttendanceRecord,
    val studentName: String,
    val studentRegNo: String,
    val isProxy: Boolean
)

data class AnalyticsSummary(
    val totalClasses: Int = 0,
    val totalAttendance: Int = 0,
    val uniqueStudents: Int = 0,
    val proxyAlerts: Int = 0
)
