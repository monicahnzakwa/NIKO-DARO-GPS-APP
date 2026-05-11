package com.jkuat.attendsafe.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jkuat.attendsafe.data.local.*
import com.jkuat.attendsafe.data.model.*
import com.jkuat.attendsafe.data.sync.FirestoreSyncManager
import com.jkuat.attendsafe.service.GeofenceState
import com.jkuat.attendsafe.service.GpsManager
import com.jkuat.attendsafe.service.LocationState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID

class StudentViewModel(
    private val classDao: ClassDao,
    private val geofenceDao: GeofenceDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager,
    private val gpsManager: GpsManager,
    val currentUserId: String
) : ViewModel() {

    // ── GPS passthrough ───────────────────────────────────────────────────────
    val locationState: StateFlow<LocationState> = gpsManager.locationState
    val geofenceState: StateFlow<GeofenceState> = gpsManager.geofenceState

    init {
        viewModelScope.launch {
            syncManager.fetchMyAttendance(currentUserId)
            syncManager.fetchAllClasses()
            syncManager.startGlobalClassListener()
        }
    }

    fun startGps() = gpsManager.startUpdates()

    // ── Current class ─────────────────────────────────────────────────────────
    private val _classId = MutableStateFlow<String?>(null)

    val currentClass: StateFlow<ClassUnit?> = _classId
        .filterNotNull()
        .flatMapLatest { classDao.getAllClasses().map { list -> list.find { it.id == _classId.value } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun loadClass(classId: String) {
        _classId.value = classId

        // Subscribe to geofence changes from Firestore for this class
        viewModelScope.launch {
            geofenceDao.observeForClass(classId).collect { config ->
                config?.let { gpsManager.updateGeofenceConfig(it) }
            }
        }

        // Start Firestore listener for this class's geofence + session status
        viewModelScope.launch {
            syncManager.startStudentListeners(listOf(classId))
        }
    }

    // ── Already signed today? ─────────────────────────────────────────────────
    val alreadySigned: StateFlow<Boolean> = _classId
        .filterNotNull()
        .flatMapLatest { classId ->
            flow {
                val dayStart = getDayStart()
                val existing = attendanceDao.getForStudentClassToday(currentUserId, classId, dayStart)
                emit(existing != null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // ── Sign attendance ───────────────────────────────────────────────────────
    private val _signResult = MutableStateFlow<SignResult?>(null)
    val signResult: StateFlow<SignResult?> = _signResult.asStateFlow()

    fun signAttendance(classId: String, deviceId: String) {
        viewModelScope.launch {
            val cls = classDao.getClassById(classId)
            if (cls == null || !cls.active) {
                _signResult.value = SignResult.SessionClosed; return@launch
            }

            // Check already signed
            val dayStart = getDayStart()
            val existing = attendanceDao.getForStudentClassToday(currentUserId, classId, dayStart)
            if (existing != null) {
                _signResult.value = SignResult.AlreadySigned; return@launch
            }

            // Check geofence
            val geo = geofenceState.value
            if (geo !is GeofenceState.Known || !geo.inside) {
                _signResult.value = SignResult.OutsideGeofence; return@launch
            }

            val loc = locationState.value
            if (loc !is LocationState.Fix) {
                _signResult.value = SignResult.Error("No GPS fix available"); return@launch
            }

            if (loc.isMock) {
                _signResult.value = SignResult.MockLocation; return@launch
            }

            // Save locally (synced = false, will be uploaded by worker)
            val record = AttendanceRecord(
                id             = UUID.randomUUID().toString(),
                studentId      = currentUserId,
                classId        = classId,
                lat            = loc.lat,
                lng            = loc.lng,
                distanceMeters = geo.distanceMeters.toInt(),
                accuracyMeters = loc.accuracyM,
                signedAt       = System.currentTimeMillis(),
                synced         = false,
                deviceId       = deviceId
            )
            attendanceDao.upsert(record)

            // Attempt immediate Firestore sync
            syncManager.syncPendingAttendance()

            _signResult.value = SignResult.Success(record)
        }
    }

    // ── Student's own attendance history ─────────────────────────────────────
    val myAttendance: StateFlow<List<AttendanceRecord>> = attendanceDao
        .getForStudent(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── All enrolled classes (for home screen) ────────────────────────────────
    val allClasses: StateFlow<List<ClassUnit>> = classDao
        .getAllClasses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun generateCsvReport(): String {
        val records = myAttendance.value
        val classes = allClasses.value
        val classMap = classes.associateBy { it.id }

        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM for Excel
        sb.append("Date,Class Code,Class Name,Room,Distance(m),Status\n")
        
        val df = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())

        records.forEach { record ->
            val cls = classMap[record.classId]
            val className = cls?.name ?: "Unknown"
            val classCode = cls?.code ?: "N/A"
            val room = cls?.room ?: "N/A"
            val date = df.format(java.util.Date(record.signedAt))
            sb.append("$date,$classCode,\"$className\",$room,${record.distanceMeters},Present\n")
        }
        return sb.toString()
    }

    private fun getDayStart(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    override fun onCleared() {
        super.onCleared()
        gpsManager.stopUpdates()
        syncManager.stopAllListeners()
    }
}

sealed class SignResult {
    data class Success(val record: AttendanceRecord) : SignResult()
    object AlreadySigned : SignResult()
    object OutsideGeofence : SignResult()
    object SessionClosed : SignResult()
    object MockLocation : SignResult()
    data class Error(val message: String) : SignResult()
}
