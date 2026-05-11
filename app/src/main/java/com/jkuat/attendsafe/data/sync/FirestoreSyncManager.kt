package com.jkuat.attendsafe.data.sync

import com.google.firebase.firestore.FirebaseFirestore
import com.jkuat.attendsafe.data.local.*
import com.jkuat.attendsafe.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirestoreSyncManager(
    private val userDao: UserDao,
    private val classDao: ClassDao,
    private val geofenceDao: GeofenceDao,
    private val attendanceDao: AttendanceDao,
    private val scope: CoroutineScope
) {
    private val db = FirebaseFirestore.getInstance()

    suspend fun pushSessionStatus(classId: String, active: Boolean) {
        if (classId.isBlank()) return
        // Update local Room DB first
        classDao.setActive(classId, active)
        
        // Sync to Firestore in background
        scope.launch {
            try {
                db.collection("classes").document(classId).update("active", active).await()
            } catch (e: Exception) {
                android.util.Log.e("SyncManager", "Failed to sync session status", e)
            }
        }
    }

    suspend fun pushClass(cls: ClassUnit) {
        if (cls.id.isBlank()) return
        // Offline-first: Write to Room
        classDao.upsert(cls)
        
        // Sync to Firestore in background
        scope.launch {
            try {
                db.collection("classes").document(cls.id).set(cls).await()
            } catch (e: Exception) {
                android.util.Log.e("SyncManager", "Failed to sync new class", e)
            }
        }
    }

    suspend fun pushUser(user: User) {
        if (user.id.isBlank()) return
        // Offline-first
        userDao.upsert(user)
        
        // Firestore sync
        try {
            db.collection("users").document(user.id).set(user).await()
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to sync user", e)
        }
    }

    suspend fun fetchUserById(uid: String): User? {
        if (uid.isBlank()) return null
        return try {
            val snapshot = db.collection("users").document(uid).get().await()
            val user = snapshot.toObject(User::class.java)
            user?.let { userDao.upsert(it) }
            user
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch user by ID", e)
            null
        }
    }

    suspend fun deleteClass(classId: String) {
        if (classId.isBlank()) return
        val cls = classDao.getClassById(classId)
        cls?.let { classDao.delete(it) }
        db.collection("classes").document(classId).delete().await()
        db.collection("geofences").document(classId).delete().await()
        
        // Also delete attendance records for this class
        val records = attendanceDao.getForClassSync(classId)
        for (record in records) {
            attendanceDao.delete(record)
            if (record.id.isNotBlank()) {
                db.collection("attendance").document(record.id).delete().await()
            }
        }
    }

    suspend fun deleteAllClasses(lecturerId: String) {
        val classes = classDao.getClassesByLecturerSync(lecturerId)
        for (cls in classes) {
            deleteClass(cls.id)
        }
    }

    suspend fun pushGeofenceUpdate(config: GeofenceConfig) {
        if (config.classId.isBlank()) return
        // Offline-first: Write to Room first (very fast)
        geofenceDao.upsert(config)
        
        // Sync to Firestore in the background so the UI doesn't hang
        scope.launch {
            try {
                db.collection("geofences").document(config.classId).set(config).await()
            } catch (e: Exception) {
                android.util.Log.e("SyncManager", "Failed to sync geofence to Firestore", e)
            }
        }
    }

    suspend fun fetchAllClasses() {
        try {
            val snapshot = db.collection("classes").get().await()
            val classes = snapshot.toObjects(ClassUnit::class.java)
            classDao.upsertAll(classes)
            android.util.Log.d("SyncManager", "Fetched ${classes.size} classes from Firestore")
            
            // Also fetch geofences for these classes
            classes.forEach { cls ->
                if (cls.id.isNotBlank()) {
                    val geoSnapshot = db.collection("geofences").document(cls.id).get().await()
                    val geo = geoSnapshot.toObject(GeofenceConfig::class.java)
                    geo?.let { geofenceDao.upsert(it) }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch classes", e)
        }
    }

    suspend fun startGlobalClassListener() {
        db.collection("classes").addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            val classes = snapshot?.toObjects(ClassUnit::class.java) ?: return@addSnapshotListener
            scope.launch {
                classDao.upsertAll(classes)
            }
        }
        db.collection("geofences").addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            val geofences = snapshot?.toObjects(GeofenceConfig::class.java) ?: return@addSnapshotListener
            scope.launch {
                geofences.forEach { geofenceDao.upsert(it) }
            }
        }
    }

    suspend fun startAttendanceListener(classId: String) {
        db.collection("attendance")
            .whereEqualTo("classId", classId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                val records = snapshot?.toObjects(AttendanceRecord::class.java) ?: return@addSnapshotListener
                scope.launch {
                    attendanceDao.upsertAll(records)
                }
            }
    }

    suspend fun fetchAttendanceForClass(classId: String) {
        try {
            val snapshot = db.collection("attendance")
                .whereEqualTo("classId", classId)
                .get()
                .await()
            val records = snapshot.toObjects(AttendanceRecord::class.java)
            attendanceDao.upsertAll(records)
            android.util.Log.d("SyncManager", "Manually fetched ${records.size} records for $classId")
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch attendance", e)
        }
    }

    suspend fun fetchAllAttendance() {
        try {
            val snapshot = db.collection("attendance").get().await()
            val records = snapshot.toObjects(AttendanceRecord::class.java)
            attendanceDao.upsertAll(records)
            android.util.Log.d("SyncManager", "Fetched ${records.size} total attendance records")
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch all attendance", e)
        }
    }

    suspend fun startStudentListeners(classIds: List<String>) {
        classIds.forEach { id ->
            if (id.isBlank()) return@forEach
            db.collection("geofences").document(id).addSnapshotListener { snapshot, _ ->
                val config = snapshot?.toObject(GeofenceConfig::class.java)
                config?.let { scope.launch { geofenceDao.upsert(it) } }
            }
            db.collection("classes").document(id).addSnapshotListener { snapshot, _ ->
                val cls = snapshot?.toObject(ClassUnit::class.java)
                cls?.let { scope.launch { classDao.upsert(it) } }
            }
        }
    }

    suspend fun syncPendingAttendance(): Int {
        val pending = attendanceDao.getUnsynced()
        var count = 0
        for (record in pending) {
            if (record.id.isNotBlank()) {
                try {
                    db.collection("attendance").document(record.id).set(record).await()
                    attendanceDao.markSynced(record.id)
                    count++
                } catch (e: Exception) {
                    android.util.Log.e("SyncManager", "Failed to sync record ${record.id}", e)
                }
            }
        }
        return count
    }

    suspend fun fetchAllUsers() {
        try {
            val snapshot = db.collection("users").get().await()
            val users = snapshot.toObjects(User::class.java)
            if (users.isNotEmpty()) {
                userDao.upsertAll(users)
                android.util.Log.d("SyncManager", "Successfully fetched and saved ${users.size} users to local DB")
            } else {
                android.util.Log.w("SyncManager", "Fetched 0 users from Firestore")
            }
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch all users", e)
        }
    }

    suspend fun fetchAllStudents() {
        try {
            val snapshot = db.collection("users")
                .whereEqualTo("role", "STUDENT")
                .get()
                .await()
            val students = snapshot.toObjects(User::class.java)
            userDao.upsertAll(students)
            android.util.Log.d("SyncManager", "Fetched ${students.size} students from Firestore")
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch students", e)
        }
    }

    suspend fun fetchMyAttendance(studentId: String) {
        try {
            val snapshot = db.collection("attendance")
                .whereEqualTo("studentId", studentId)
                .get()
                .await()
            val records = snapshot.toObjects(AttendanceRecord::class.java)
            attendanceDao.upsertAll(records)
            android.util.Log.d("SyncManager", "Fetched ${records.size} attendance records for student $studentId")
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch attendance for student", e)
        }
    }

    suspend fun fetchPendingUsers() {
        try {
            val snapshot = db.collection("users")
                .whereEqualTo("approved", false)
                .get()
                .await()
            val users = snapshot.toObjects(User::class.java)
            userDao.upsertAll(users)
            android.util.Log.d("SyncManager", "Fetched ${users.size} pending users from Firestore")
        } catch (e: Exception) {
            android.util.Log.e("SyncManager", "Failed to fetch pending users", e)
        }
    }

    suspend fun updateFcmToken(userId: String, token: String) {
        if (userId.isBlank()) return
        userDao.updateFcmToken(userId, token)
        db.collection("users").document(userId).update("fcmToken", token).await()
    }

    suspend fun setUserApproval(userId: String, approved: Boolean) {
        if (userId.isBlank()) return
        if (approved) {
            userDao.setApproved(userId, true)
            db.collection("users").document(userId).update("approved", true).await()
        } else {
            val user = userDao.getUserById(userId)
            user?.let { userDao.delete(it) }
            db.collection("users").document(userId).delete().await()
        }
    }

    fun stopAllListeners() {
        // In a full impl, we'd store listener registrations and remove them
    }
}
