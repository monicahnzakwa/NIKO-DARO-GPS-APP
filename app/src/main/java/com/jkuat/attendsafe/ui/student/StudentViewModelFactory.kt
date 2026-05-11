package com.jkuat.attendsafe.ui.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jkuat.attendsafe.data.local.AttendanceDao
import com.jkuat.attendsafe.data.local.ClassDao
import com.jkuat.attendsafe.data.local.GeofenceDao
import com.jkuat.attendsafe.data.sync.FirestoreSyncManager
import com.jkuat.attendsafe.service.GpsManager

class StudentViewModelFactory(
    private val classDao: ClassDao,
    private val geofenceDao: GeofenceDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager,
    private val gpsManager: GpsManager,
    private val currentUserId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudentViewModel::class.java)) {
            return StudentViewModel(
                classDao, geofenceDao, attendanceDao, syncManager, gpsManager, currentUserId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
