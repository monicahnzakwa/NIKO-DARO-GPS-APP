package com.jkuat.attendsafe.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jkuat.attendsafe.data.local.AttendanceDao
import com.jkuat.attendsafe.data.local.ClassDao
import com.jkuat.attendsafe.data.local.UserDao
import com.jkuat.attendsafe.data.model.AttendanceRecord
import com.jkuat.attendsafe.data.model.ClassUnit
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.data.sync.FirestoreSyncManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val userDao: UserDao,
    private val classDao: ClassDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager
) : ViewModel() {

    val pendingUsers: StateFlow<List<User>> = userDao.getPendingUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = userDao.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allClasses: StateFlow<List<ClassUnit>> = classDao.getAllClasses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendance: StateFlow<List<AttendanceRecord>> = attendanceDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUsers: StateFlow<Int> = allUsers
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalAttendance: StateFlow<Int> = allAttendance
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            syncManager.fetchPendingUsers()
            syncManager.fetchAllClasses()
            syncManager.fetchAllUsers()
            syncManager.fetchAllAttendance()
        }
    }

    fun handleApproval(user: User, approved: Boolean) {
        viewModelScope.launch {
            syncManager.setUserApproval(user.id, approved)
        }
    }

    fun deleteUser(user: User) {
        viewModelScope.launch {
            // Add syncManager.deleteUser if needed, for now just local + Firestore if possible
            // Reusing setUserApproval(approved=false) acts as deletion in syncManager logic
            syncManager.setUserApproval(user.id, false)
        }
    }

    fun deleteClass(cls: ClassUnit) {
        viewModelScope.launch {
            syncManager.deleteClass(cls.id)
        }
    }
}

class AdminViewModelFactory(
    private val userDao: UserDao,
    private val classDao: ClassDao,
    private val attendanceDao: AttendanceDao,
    private val syncManager: FirestoreSyncManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AdminViewModel(userDao, classDao, attendanceDao, syncManager) as T
    }
}
