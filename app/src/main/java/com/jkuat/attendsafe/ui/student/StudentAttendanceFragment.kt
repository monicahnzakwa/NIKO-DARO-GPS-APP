package com.jkuat.attendsafe.ui.student

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.databinding.FragmentStudentAttendanceBinding
import com.jkuat.attendsafe.service.GeofenceState
import com.jkuat.attendsafe.service.LocationState
import kotlinx.coroutines.launch
import kotlin.math.*

class StudentAttendanceFragment : Fragment() {

    private var _binding: FragmentStudentAttendanceBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StudentViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        StudentViewModelFactory(
            app.database.classDao(),
            app.database.geofenceDao(),
            app.database.attendanceDao(),
            app.syncManager,
            app.gpsManager,
            "STUDENT_ID_PLACEHOLDER"
        )
    }

    private val args: StudentAttendanceFragmentArgs by navArgs()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            viewModel.startGps()
        } else {
            showError("Location permission is required")
        }
    }

    private var scannerAnimator: ObjectAnimator? = null
    private var pulseAnimator: ObjectAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.loadClass(args.classId)
        startGpsOrRequest()
        observeAll()
        startAnimations()

        binding.btnSignAttendance.setOnClickListener { signAttendance() }
    }

    private fun startAnimations() {
        // Scanner sweep animation
        scannerAnimator = ObjectAnimator.ofFloat(binding.viewScannerSweep, View.ROTATION, 0f, 360f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        // Pulse animation for student dot
        pulseAnimator = ObjectAnimator.ofPropertyValuesHolder(
            binding.ivStudentDot,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.5f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.5f, 1f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.6f, 1f)
        ).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun startGpsOrRequest() {
        if (hasLocationPermission()) viewModel.startGps()
        else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun observeAll() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.locationState.collect { state ->
                handleLocationState(state)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.geofenceState.collect { state ->
                handleGeofenceState(state)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.currentClass.collect { cls ->
                cls ?: return@collect
                binding.tvLocationLabel.text = cls.name
                binding.tvGeofenceDetails.text = "${cls.code} · ${cls.room} · ${cls.startTime}–${cls.endTime}"
                updateSignButton()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.signResult.collect { result ->
                result ?: return@collect
                handleSignResult(result)
            }
        }
    }

    private fun handleLocationState(state: LocationState) {
        when (state) {
            is LocationState.Acquiring -> {
                binding.tvVerdict.text = "Acquiring GPS…"
                binding.tvVerdict.setTextColor(colorOf(R.color.gold))
            }
            is LocationState.Fix -> {
                // We handle text update in GeofenceState for a cleaner UI, 
                // but we could show accuracy here if we had a dedicated label.
            }
            is LocationState.Error -> {
                binding.tvVerdict.text = state.message
                binding.tvVerdict.setTextColor(colorOf(R.color.red))
            }
        }
        updateSignButton()
    }

    private fun handleGeofenceState(state: GeofenceState) {
        when (state) {
            is GeofenceState.Unknown -> {
                binding.tvVerdict.text = "Locating class…"
                binding.ivStudentDot.visibility = View.GONE
            }
            is GeofenceState.Known -> {
                binding.ivStudentDot.visibility = View.VISIBLE
                val dist = state.distanceMeters.toInt()
                if (state.inside) {
                    binding.tvVerdict.text = "✓ Inside Range (${dist}m)"
                    binding.tvVerdict.setTextColor(colorOf(R.color.green))
                } else {
                    binding.tvVerdict.text = "✗ Outside Range (${dist}m)"
                    binding.tvVerdict.setTextColor(colorOf(R.color.red))
                }
                updateRadarDot(state)
            }
        }
        updateSignButton()
    }

    private fun updateRadarDot(state: GeofenceState.Known) {
        val locState = viewModel.locationState.value as? LocationState.Fix
        val deviceBearing = locState?.bearing ?: 0f

        // Radar container is ~300dp, outer ring is ~260dp (radius 130dp).
        // We'll scale the radar so that the geofence radius fits within the second ring (~180dp / 2 = 90dp).
        val maxPixelRadius = resources.displayMetrics.density * 130f
        val geofencePixelRadius = resources.displayMetrics.density * 90f
        
        val ratio = state.distanceMeters / state.radiusMeters
        val pixelDist = min(ratio.toFloat() * geofencePixelRadius, maxPixelRadius)

        // The center of our radar is the CLASS LOCATION.
        // bearingToCenter is the bearing FROM STUDENT TO CLASS.
        // To position the STUDENT relative to the CLASS, we need bearing FROM CLASS TO STUDENT.
        val bearingFromClassToStudent = (state.bearingToCenter + 180) % 360
        
        // Adjust for device heading (if student is facing North, 0 is Up).
        val relativeAngle = (bearingFromClassToStudent - deviceBearing + 360) % 360
        val angleRad = Math.toRadians(relativeAngle.toDouble())
        
        val tx = pixelDist * sin(angleRad)
        val ty = -pixelDist * cos(angleRad)

        binding.ivStudentDot.translationX = tx.toFloat()
        binding.ivStudentDot.translationY = ty.toFloat()
    }

    private fun updateSignButton() {
        val geo = viewModel.geofenceState.value
        val cls = viewModel.currentClass.value
        val loc = viewModel.locationState.value

        val sessionOpen = cls?.active == true
        val inside = geo is GeofenceState.Known && geo.inside
        val hasGps = loc is LocationState.Fix
        val isMock = loc is LocationState.Fix && loc.isMock

        when {
            !hasGps -> setSignButtonState(false, "📡 Locating…")
            isMock -> setSignButtonState(false, "❌ Mock GPS Detected")
            !sessionOpen -> setSignButtonState(false, "Session Closed")
            !inside -> setSignButtonState(false, "Move Inside Range")
            else -> setSignButtonState(true, "Sign Attendance")
        }
    }

    private fun setSignButtonState(enabled: Boolean, text: String) {
        binding.btnSignAttendance.isEnabled = enabled
        binding.btnSignAttendance.text = text
    }

    private fun signAttendance() {
        binding.btnSignAttendance.isEnabled = false
        binding.btnSignAttendance.text = "Signing…"
        
        val deviceId = android.provider.Settings.Secure.getString(
            requireContext().contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
        
        viewModel.signAttendance(args.classId, deviceId)
    }

    private fun handleSignResult(result: SignResult) {
        when (result) {
            is SignResult.Success -> {
                Toast.makeText(requireContext(), "Signed successfully! ✅", Toast.LENGTH_LONG).show()
                binding.btnSignAttendance.isEnabled = false
                binding.btnSignAttendance.text = "✅ Signed"
                binding.tvVerdict.text = "Attendance Signed"
                binding.tvVerdict.setTextColor(colorOf(R.color.green))
                
                // Show a dialog to view history
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Attendance Signed")
                    .setMessage("Your attendance has been recorded successfully. Would you like to view your history?")
                    .setPositiveButton("View History") { _, _ ->
                        findNavController().navigate(R.id.action_studentAttendance_to_reports)
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            is SignResult.MockLocation -> {
                showError("Mock location detected! ❌ Proxy sign-ins are forbidden.")
                binding.btnSignAttendance.isEnabled = true
                binding.btnSignAttendance.text = "Sign Attendance"
            }
            else -> showError(result.toString())
        }
    }

    private fun showError(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }

    private fun colorOf(id: Int) = ContextCompat.getColor(requireContext(), id)
    private fun hasLocationPermission() = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun onDestroyView() {
        super.onDestroyView()
        scannerAnimator?.cancel()
        _binding = null
    }
}
