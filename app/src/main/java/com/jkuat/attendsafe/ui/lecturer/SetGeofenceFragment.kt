package com.jkuat.attendsafe.ui.lecturer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.navArgs
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.data.model.GeofenceConfig
import com.jkuat.attendsafe.databinding.FragmentSetGeofenceBinding
import com.jkuat.attendsafe.service.LocationState
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * SetGeofenceFragment — Lecturer geofence configuration screen.
 *
 * Three ways to set the geofence center:
 *  1. [USE MY GPS]     — tap button → use current device location
 *  2. [DROP PIN]       — long-press or tap on map
 *  3. [MANUAL COORDS]  — type lat/lng directly into text fields
 *
 * On confirm → pushes GeofenceConfig to Firestore → all enrolled students
 * receive the update via their snapshot listeners in real time.
 */
class SetGeofenceFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentSetGeofenceBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager
    private val viewModel: LecturerViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = sessionManager.getUser()!!
        LecturerViewModelFactory(
            app.database.userDao(),
            app.database.classDao(),
            app.database.geofenceDao(),
            app.database.attendanceDao(),
            app.syncManager,
            app.gpsManager,
            user.id
        )
    }
    private val args: SetGeofenceFragmentArgs by navArgs()

    private var gMap: GoogleMap? = null
    private var geofenceCircle: Circle? = null
    private var centerMarker: Marker? = null
    private var currentConfig: GeofenceConfig? = null
    private var selectedLat = -1.09455   // default: JKUAT COPAS
    private var selectedLng = 37.01388
    private var selectedRadius = 150f
    private var isManual = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            startGps()
        } else {
            Toast.makeText(requireContext(), "Location permission needed for GPS mode", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSetGeofenceBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFrag = childFragmentManager.findFragmentById(R.id.map_fragment) as SupportMapFragment
        mapFrag.getMapAsync(this)

        // Load existing config if present
        viewLifecycleOwner.lifecycleScope.launch {
            currentConfig = viewModel.getGeofenceConfig(args.classId)
            currentConfig?.let {
                selectedLat = it.effectiveLat()
                selectedLng = it.effectiveLng()
                selectedRadius = it.radiusMeters
                isManual = it.useManual
                populateFields(it)
                updateMapOverlay(selectedLat, selectedLng, selectedRadius)
            }
        }

        setupButtons()
        setupRadiusSlider()
        observeGps()

        if (hasLocationPermission()) {
            viewModel.gpsManager.startUpdates()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        gMap = map
        updateMapOverlay(selectedLat, selectedLng, selectedRadius)

        // Long-press to drop pin
        map.setOnMapLongClickListener { latLng ->
            selectedLat = latLng.latitude
            selectedLng = latLng.longitude
            isManual = true
            updateMapOverlay(selectedLat, selectedLng, selectedRadius)
            binding.etLat.setText("%.6f".format(selectedLat))
            binding.etLng.setText("%.6f".format(selectedLng))
            binding.tvLocationMode.text = "📍 Pin dropped on map"
            binding.tvLocationMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.gold))
        }

        // Single-tap also moves pin
        map.setOnMapClickListener { latLng ->
            selectedLat = latLng.latitude
            selectedLng = latLng.longitude
            isManual = true
            updateMapOverlay(selectedLat, selectedLng, selectedRadius)
            binding.etLat.setText("%.6f".format(selectedLat))
            binding.etLng.setText("%.6f".format(selectedLng))
            binding.tvLocationMode.text = "📍 Map tap selected"
            binding.tvLocationMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.gold))
        }
    }

    private fun setupButtons() {
        // ── Use My GPS Location ──────────────────────────────────────────────
        binding.btnUseGps.setOnClickListener {
            if (hasLocationPermission()) startGps()
            else permissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }

        // ── Apply Manual Coords ──────────────────────────────────────────────
        binding.btnApplyManual.setOnClickListener {
            val lat = binding.etLat.text.toString().toDoubleOrNull()
            val lng = binding.etLng.text.toString().toDoubleOrNull()
            if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                binding.tilLat.error = "Invalid coordinates"
                return@setOnClickListener
            }
            binding.tilLat.error = null
            selectedLat = lat; selectedLng = lng; isManual = true
            updateMapOverlay(lat, lng, selectedRadius)
            binding.tvLocationMode.text = "⌨️ Manual coordinates set"
            binding.tvLocationMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
        }

        // ── Reset to JKUAT COPAS Default ────────────────────────────────────
        binding.btnResetDefault.setOnClickListener {
            selectedLat = -1.09455; selectedLng = 37.01388; isManual = false
            binding.etLat.setText("%.6f".format(selectedLat))
            binding.etLng.setText("%.6f".format(selectedLng))
            updateMapOverlay(selectedLat, selectedLng, selectedRadius)
            binding.tvLocationMode.text = "🏛 Reset to JKUAT COPAS default"
            binding.tvLocationMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.blue))
        }

        // ── Confirm & Push to Students ───────────────────────────────────────
        binding.btnConfirm.setOnClickListener {
            val label = binding.etLabel.text.toString().ifBlank { "Class Location" }
            pushGeofence(label)
        }

        // ── Cancel ───────────────────────────────────────────────────────────
        binding.btnCancel.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupRadiusSlider() {
        binding.sliderRadius.value = selectedRadius
        binding.tvRadiusValue.text = "${selectedRadius.toInt()} m"
        binding.sliderRadius.addOnChangeListener { _, value, _ ->
            selectedRadius = value
            binding.tvRadiusValue.text = "${value.toInt()} m"
            updateMapOverlay(selectedLat, selectedLng, selectedRadius)
        }
    }

    private fun observeGps() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.gpsManager.locationState.collect { state ->
                when (state) {
                    is LocationState.Acquiring -> {
                        binding.tvGpsStatus.text = "📡 Acquiring GPS…"
                    }
                    is LocationState.Fix -> {
                        binding.tvGpsStatus.text =
                            "✓ GPS: %.5f, %.5f ±%.0fm".format(state.lat, state.lng, state.accuracyM)
                        binding.btnUseGps.isEnabled = true
                    }
                    is LocationState.Error -> {
                        binding.tvGpsStatus.text = "⚠ ${state.message}"
                    }
                }
            }
        }
    }

    private fun startGps() {
        viewModel.gpsManager.startUpdates()
        viewLifecycleOwner.lifecycleScope.launch {
            val state = viewModel.gpsManager.locationState
                .filterIsInstance<LocationState.Fix>()
                .first()

            selectedLat = state.lat
            selectedLng = state.lng
            isManual = false
            binding.etLat.setText("%.6f".format(state.lat))
            binding.etLng.setText("%.6f".format(state.lng))
            updateMapOverlay(state.lat, state.lng, selectedRadius)
            binding.tvLocationMode.text = "📡 Using live GPS location"
            binding.tvLocationMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
        }
    }

    private fun pushGeofence(label: String) {
        android.util.Log.d("SetGeofence", "Pushing geofence for class: ${args.classId}")
        binding.btnConfirm.isEnabled = false
        binding.btnConfirm.text = "Pushing…"

        val config = GeofenceConfig(
            classId          = args.classId,
            lat              = selectedLat,
            lng              = selectedLng,
            radiusMeters     = selectedRadius,
            useManual        = isManual,
            manualLat        = selectedLat,
            manualLng        = selectedLng,
            locationLabel    = label,
            setByLecturerId  = viewModel.currentUserId,
            updatedAt        = System.currentTimeMillis()
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.pushGeofenceUpdate(config)
                    .onSuccess {
                        android.util.Log.d("SetGeofence", "Push successful")
                        Toast.makeText(
                            requireContext(),
                            "✓ Geofence updated — students notified!",
                            Toast.LENGTH_LONG
                        ).show()
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                    .onFailure { e ->
                        android.util.Log.e("SetGeofence", "Push failed", e)
                        binding.btnConfirm.isEnabled = true
                        binding.btnConfirm.text = "Confirm & Push to Students"
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            } catch (e: Exception) {
                android.util.Log.e("SetGeofence", "Exception during push", e)
                binding.btnConfirm.isEnabled = true
                binding.btnConfirm.text = "Confirm & Push to Students"
                Toast.makeText(requireContext(), "Unexpected error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateMapOverlay(lat: Double, lng: Double, radius: Float) {
        val gm = gMap ?: return
        val pos = LatLng(lat, lng)

        centerMarker?.remove()
        geofenceCircle?.remove()

        centerMarker = gm.addMarker(
            MarkerOptions()
                .position(pos)
                .title("Geofence Center")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW))
        )

        geofenceCircle = gm.addCircle(
            CircleOptions()
                .center(pos)
                .radius(radius.toDouble())
                .strokeColor(0xFFF5A623.toInt())
                .fillColor(0x22F5A623)
                .strokeWidth(3f)
        )

        gm.animateCamera(
            CameraUpdateFactory.newLatLngZoom(pos, 18f)
        )
    }

    private fun populateFields(config: GeofenceConfig) {
        binding.etLat.setText("%.6f".format(config.effectiveLat()))
        binding.etLng.setText("%.6f".format(config.effectiveLng()))
        binding.etLabel.setText(config.locationLabel)
        binding.sliderRadius.value = config.radiusMeters
        binding.tvRadiusValue.text = "${config.radiusMeters.toInt()} m"
        binding.tvLocationMode.text = if (config.useManual) "Manual override active" else "GPS-derived location"
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
