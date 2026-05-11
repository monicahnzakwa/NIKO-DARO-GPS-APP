package com.jkuat.attendsafe

import android.app.Application
import androidx.room.Room
import com.jkuat.attendsafe.data.local.AttendSafeDatabase
import com.jkuat.attendsafe.data.sync.FirestoreSyncManager
import com.jkuat.attendsafe.service.AttendanceSyncWorker
import com.jkuat.attendsafe.service.GpsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class AttendSafeApp : Application() {

    val appScope = CoroutineScope(SupervisorJob())

    // ── Room DB ───────────────────────────────────────────────────────────────
    val database: AttendSafeDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AttendSafeDatabase::class.java,
            AttendSafeDatabase.DB_NAME,
        ).fallbackToDestructiveMigration().build()
    }

    // ── GPS Manager (singleton) ───────────────────────────────────────────────
    val gpsManager: GpsManager by lazy { GpsManager(applicationContext) }

    // ── Firestore Sync Manager ────────────────────────────────────────────────
    val syncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(
            userDao      = database.userDao(),
            classDao     = database.classDao(),
            geofenceDao  = database.geofenceDao(),
            attendanceDao = database.attendanceDao(),
            scope        = appScope
        )
    }

    override fun onCreate() {
        super.onCreate()
        // Schedule background attendance sync
        AttendanceSyncWorker.schedule(this)
    }
}
