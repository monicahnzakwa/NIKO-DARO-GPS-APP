package com.jkuat.attendsafe.service

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.core.location.LocationCompat
import com.google.android.gms.location.*
import com.jkuat.attendsafe.data.model.GeofenceConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.*

private const val TAG = "GpsManager"

/**
 * GpsManager — central GPS/geofence controller.
 *
 * FEATURES:
 * ── Real GPS tracking with accuracy reporting
 * ── Manual location override (lecturer sets custom pin)
 * ── Haversine geofence check against synced GeofenceConfig
 * ── Distance + bearing to geofence center
 * ── StateFlow-based reactive updates for UI
 */
class GpsManager(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    // ── State ─────────────────────────────────────────────────────────────────
    private val _locationState = MutableStateFlow<LocationState>(LocationState.Acquiring)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private val _geofenceState = MutableStateFlow<GeofenceState>(GeofenceState.Unknown)
    val geofenceState: StateFlow<GeofenceState> = _geofenceState.asStateFlow()

    private var currentGeofenceConfig: GeofenceConfig? = null

    // ── Location request (high accuracy, 5-second interval) ──────────────────
    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY, 5_000L
    ).apply {
        setMinUpdateIntervalMillis(2_500L)
        setWaitForAccurateLocation(true)
        setMinUpdateDistanceMeters(1f)
    }.build()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            handleNewLocation(loc)
        }
    }

    private var isTracking = false

    // ── Start / Stop ──────────────────────────────────────────────────────────
    @SuppressLint("MissingPermission")
    fun startUpdates() {
        if (isTracking) return
        
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        val isGpsEnabled = lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)
        val isNetworkEnabled = lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)

        if (!isGpsEnabled && !isNetworkEnabled) {
            _locationState.value = LocationState.Error("GPS/Location is disabled. Please enable it in Settings.")
            return
        }

        _locationState.value = LocationState.Acquiring
        isTracking = true

        // Get last known location for a quick start
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            loc?.let { handleNewLocation(it) }
        }

        try {
            fusedClient.requestLocationUpdates(
                locationRequest, locationCallback, Looper.getMainLooper()
            ).addOnFailureListener { e ->
                Log.e(TAG, "Failed to start location updates", e)
                _locationState.value = LocationState.Error("Failed to start GPS: ${e.localizedMessage}")
                isTracking = false
            }
        } catch (e: SecurityException) {
            _locationState.value = LocationState.Error("Location permission missing")
            isTracking = false
        } catch (e: Exception) {
            _locationState.value = LocationState.Error("GPS Error: ${e.localizedMessage}")
            isTracking = false
        }
    }

    fun stopUpdates() {
        if (!isTracking) return
        fusedClient.removeLocationUpdates(locationCallback)
        isTracking = false
    }

    // ── Handle incoming GPS fix ───────────────────────────────────────────────
    private fun handleNewLocation(loc: Location) {
        val wasAcquiring = _locationState.value is LocationState.Acquiring
        val state = LocationState.Fix(
            lat = loc.latitude,
            lng = loc.longitude,
            accuracyM = loc.accuracy,
            altitudeM = loc.altitude,
            speedMs = loc.speed,
            bearing = loc.bearing,
            provider = loc.provider ?: "unknown",
            isMock = LocationCompat.isMock(loc)
        )
        _locationState.value = state
        currentGeofenceConfig?.let { checkGeofence(state, it) }
        Log.d(TAG, "GPS: ${loc.latitude}, ${loc.longitude} ±${loc.accuracy}m (Mock: ${state.isMock})")
    }

    // ── Update geofence and recheck ───────────────────────────────────────────
    fun updateGeofenceConfig(config: GeofenceConfig) {
        currentGeofenceConfig = config
        val loc = _locationState.value
        if (loc is LocationState.Fix) checkGeofence(loc, config)
    }

    // ── Geofence check ────────────────────────────────────────────────────────
    private fun checkGeofence(fix: LocationState.Fix, config: GeofenceConfig) {
        val targetLat = config.effectiveLat()
        val targetLng = config.effectiveLng()
        val distance = haversineMeters(fix.lat, fix.lng, targetLat, targetLng)
        val inside = distance <= config.radiusMeters
        val bearing = bearingDegrees(fix.lat, fix.lng, targetLat, targetLng)

        _geofenceState.value = GeofenceState.Known(
            distanceMeters = distance,
            radiusMeters = config.radiusMeters.toDouble(),
            inside = inside,
            bearingToCenter = bearing,
            locationLabel = config.locationLabel,
            isManualOverride = config.useManual
        )
        Log.d(TAG, "Geofence: dist=${distance.toInt()}m inside=$inside (r=${config.radiusMeters}m)")
    }

    // ── MANUAL OVERRIDE: Lecturer sets a custom geofence center ──────────────
    /**
     * Lecturer API — call from SetGeofenceFragment.
     * Returns a GeofenceConfig with useManual=true and the given coords.
     * Caller should push this to FirestoreSyncManager.pushGeofenceUpdate().
     */
    fun buildManualGeofenceConfig(
        classId: String,
        lecturerId: String,
        manualLat: Double,
        manualLng: Double,
        radiusMeters: Float = 150f,
        label: String = "Custom Location"
    ): GeofenceConfig {
        return GeofenceConfig(
            classId = classId,
            lat = (locationState.value as? LocationState.Fix)?.lat ?: manualLat,
            lng = (locationState.value as? LocationState.Fix)?.lng ?: manualLng,
            radiusMeters = radiusMeters,
            useManual = true,
            manualLat = manualLat,
            manualLng = manualLng,
            locationLabel = label,
            setByLecturerId = lecturerId,
            updatedAt = System.currentTimeMillis()
        )
    }

    /**
     * Lecturer uses their current GPS location as the geofence center.
     */
    fun buildLiveGeofenceConfig(
        classId: String,
        lecturerId: String,
        radiusMeters: Float = 150f
    ): GeofenceConfig? {
        val fix = locationState.value as? LocationState.Fix ?: return null
        return GeofenceConfig(
            classId = classId,
            lat = fix.lat,
            lng = fix.lng,
            radiusMeters = radiusMeters,
            useManual = false,
            manualLat = fix.lat,
            manualLng = fix.lng,
            locationLabel = "Lecturer's Location",
            setByLecturerId = lecturerId,
            updatedAt = System.currentTimeMillis()
        )
    }

    // ── MATH ──────────────────────────────────────────────────────────────────
    companion object {
        fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val R = 6_371_000.0
            val phi1 = Math.toRadians(lat1); val phi2 = Math.toRadians(lat2)
            val dPhi = Math.toRadians(lat2 - lat1)
            val dLam = Math.toRadians(lng2 - lng1)
            val a = sin(dPhi/2).pow(2) + cos(phi1)*cos(phi2)*sin(dLam/2).pow(2)
            return R * 2 * atan2(sqrt(a), sqrt(1-a))
        }

        fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
            val phi1 = Math.toRadians(lat1); val phi2 = Math.toRadians(lat2)
            val dLam = Math.toRadians(lng2 - lng1)
            val y = sin(dLam) * cos(phi2)
            val x = cos(phi1)*sin(phi2) - sin(phi1)*cos(phi2)*cos(dLam)
            return ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
        }
    }
}

// ── State classes ─────────────────────────────────────────────────────────────
sealed class LocationState {
    object Acquiring : LocationState()
    data class Fix(
        val lat: Double,
        val lng: Double,
        val accuracyM: Float,
        val altitudeM: Double,
        val speedMs: Float,
        val bearing: Float,
        val provider: String,
        val isMock: Boolean
    ) : LocationState()
    data class Error(val message: String) : LocationState()
}

sealed class GeofenceState {
    object Unknown : GeofenceState()
    data class Known(
        val distanceMeters: Double,
        val radiusMeters: Double,
        val inside: Boolean,
        val bearingToCenter: Float,
        val locationLabel: String,
        val isManualOverride: Boolean
    ) : GeofenceState()
}
