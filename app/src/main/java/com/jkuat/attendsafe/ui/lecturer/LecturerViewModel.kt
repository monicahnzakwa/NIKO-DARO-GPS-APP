package com.jkuat.attendsafe.ui.lecturer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jkuat.attendsafe.data.local.*
import com.jkuat.attendsafe.data.model.*
import com.jkuat.attendsafe.data.sync.FirestoreSyncManager
import com.jkuat.attendsafe.service.GpsManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.*

class LecturerViewModel(
    private val userDao: UserDao,
    private val classDao: ClassDao,
    private val geofenceDao: GeofenceDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager,
    val gpsManager: GpsManager,
    val currentUserId: String,
) : ViewModel() {

    val myClasses: StateFlow<List<ClassUnit>> = classDao.getClassesByLecturer(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val analyticsData: StateFlow<AnalyticsSummary?> = myClasses.flatMapLatest { classes ->
        if (classes.isEmpty()) flowOf(null)
        else {
            val classIds = classes.map { it.id }
            attendanceDao.getForClasses(classIds).map { myRecords ->
                val totalPresent = myRecords.size
                val uniqueStudents = myRecords.map { it.studentId }.distinct().size
                val proxies = myRecords.groupBy { it.deviceId }
                    .filter { it.value.map { r -> r.studentId }.distinct().size > 1 }
                    .size

                AnalyticsSummary(
                    totalClasses = classes.size,
                    totalAttendance = totalPresent,
                    uniqueStudents = uniqueStudents,
                    proxyAlerts = proxies
                )
            }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            syncManager.fetchAllUsers()
            syncManager.fetchAllClasses()
        }
    }

    fun toggleSession(cls: ClassUnit) {
        viewModelScope.launch {
            val newState = !cls.active
            classDao.setActive(cls.id, newState)
            syncManager.pushSessionStatus(cls.id, newState)
        }
    }

    suspend fun addClass(name: String, code: String, room: String, day: String, start: String, end: String): String {
        val newId = java.util.UUID.randomUUID().toString()
        val newClass = ClassUnit(
            id = newId,
            name = name,
            code = code,
            lecturerId = currentUserId,
            room = room,
            day = day,
            startTime = start,
            endTime = end,
            active = false
        )
        syncManager.pushClass(newClass)
        return newId
    }

    fun getAttendanceForClass(classId: String): StateFlow<List<AttendanceRecord>> {
        viewModelScope.launch {
            syncManager.startAttendanceListener(classId)
        }
        return attendanceDao.getForClass(classId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun getAttendanceDisplayFlow(classId: String): Flow<List<AttendanceDisplayModel>> {
        viewModelScope.launch {
            // Aggressively fetch all users to ensure mapping works
            syncManager.fetchAllUsers()
            syncManager.startAttendanceListener(classId)
        }
        return combine(
            attendanceDao.getForClass(classId),
            userDao.getAllUsers() // Use getAllUsers instead of role-filtered to be safe
        ) { records, allUsers ->
            val studentMap = allUsers.associateBy { it.id }
            val proxyDeviceIds = records.groupBy { it.deviceId }
                .filter { it.value.map { r -> r.studentId }.distinct().size > 1 }
                .keys
            
            records.map { record ->
                val student = studentMap[record.studentId]
                AttendanceDisplayModel(
                    record = record,
                    studentName = student?.name ?: "Unknown (${record.studentId.takeLast(4)})",
                    studentRegNo = student?.regNo ?: "N/A",
                    isProxy = proxyDeviceIds.contains(record.deviceId)
                )
            }
        }.flowOn(kotlinx.coroutines.Dispatchers.Default)
    }

    suspend fun getClassById(classId: String) = classDao.getClassById(classId)

    suspend fun generateCsvReport(classId: String): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        // Ensure data is synced before generating report
        syncManager.fetchAllUsers()
        syncManager.fetchAttendanceForClass(classId)
        
        val records = attendanceDao.getForClassSync(classId)
        val students = userDao.getAllUsersSync()
        val studentMap = students.associateBy { it.id }
        
        android.util.Log.d("LecturerViewModel", "Generating report for $classId. Records: ${records.size}")

        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("Registration No,Name,Email,Course,Signed At,Distance(m),Accuracy(m),Device ID\n")

        val df = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())

        records.forEach { record ->
            val student = studentMap[record.studentId]
            val name = student?.name ?: "Unknown (${record.studentId.takeLast(4)})"
            val regNo = student?.regNo ?: "N/A"
            val email = student?.email ?: "N/A"
            val course = student?.course ?: "N/A"
            val date = df.format(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).apply { timeZone = java.util.TimeZone.getDefault() }.calendar.time) // Re-instantiating date format or fixing the one above
            
            // Using the actual record.signedAt
            val formattedDate = df.format(java.util.Date(record.signedAt))
            
            sb.append("$regNo,\"$name\",$email,$course,$formattedDate,${record.distanceMeters},${record.accuracyMeters},${record.deviceId}\n")
        }
        sb.toString()
    }

    fun getAllStudents(): StateFlow<List<User>> {
        return userDao.getUsersByRole(com.jkuat.attendsafe.data.model.UserRole.STUDENT)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    suspend fun getGeofenceConfig(classId: String): GeofenceConfig? {
        return geofenceDao.getForClass(classId)
    }

    suspend fun pushGeofenceUpdate(config: GeofenceConfig): Result<Unit> {
        return try {
            syncManager.pushGeofenceUpdate(config)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteClass(cls: ClassUnit) {
        viewModelScope.launch {
            syncManager.deleteClass(cls.id)
        }
    }

    fun deleteAllClasses() {
        viewModelScope.launch {
            syncManager.deleteAllClasses(currentUserId)
        }
    }
}

class LecturerViewModelFactory(
    private val userDao: UserDao,
    private val classDao: ClassDao,
    private val geofenceDao: GeofenceDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager,
    private val gpsManager: GpsManager,
    private val currentUserId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LecturerViewModel(userDao, classDao, geofenceDao, attendanceDao, syncManager, gpsManager, currentUserId) as T
    }
}
