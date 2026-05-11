package com.jkuat.attendsafe.ui.student

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.databinding.FragmentStudentHomeBinding
import com.jkuat.attendsafe.service.LocationState
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class StudentHomeFragment : Fragment() {
    private var _binding: FragmentStudentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    private val viewModel: StudentViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = sessionManager.getUser() ?: throw IllegalStateException("User not found in session")
        StudentViewModelFactory(
            app.database.classDao(),
            app.database.geofenceDao(),
            app.database.attendanceDao(),
            app.syncManager,
            app.gpsManager,
            user.id
        )
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            viewModel.startGps()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentHomeBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = sessionManager.getUser() ?: return
        binding.tvGreeting.text = "Welcome, ${user.name.split(" ")[0]}"
        binding.tvRegNo.text = user.regNo

        if (hasLocationPermission()) {
            viewModel.startGps()
        } else {
            startGpsOrRequest()
        }

        binding.btnLogout.setOnClickListener {
            sessionManager.logout()
            findNavController().navigate(R.id.action_studentHome_to_login)
        }

        binding.cardPresent.root.setOnClickListener {
            findNavController().navigate(R.id.action_studentHome_to_reports)
        }
        binding.cardAbsent.root.setOnClickListener {
            findNavController().navigate(R.id.action_studentHome_to_reports)
        }
        binding.cardRate.root.setOnClickListener {
            findNavController().navigate(R.id.action_studentHome_to_reports)
        }

        val adapter = ClassAdapter { cls ->
            val action = StudentHomeFragmentDirections.actionStudentHomeToAttendance(cls.id)
            findNavController().navigate(action)
        }
        binding.rvClasses.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allClasses.collect { list ->
                adapter.submitList(list)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.locationState.collect { state ->
                updateGpsUI(state)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.myAttendance.collect { list ->
                val present = list.size
                binding.cardPresent.tvMetricValue.text = present.toString()
                binding.cardPresent.tvMetricLabel.text = "Present"
                
                binding.cardAbsent.tvMetricValue.text = "0" // Simplified for demo
                binding.cardAbsent.tvMetricLabel.text = "Absent"
                
                binding.cardRate.tvMetricValue.text = "100%"
                binding.cardRate.tvMetricLabel.text = "Rate"
            }
        }
    }

    private fun startGpsOrRequest() {
        if (hasLocationPermission()) {
            viewModel.startGps()
        } else {
            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    private fun hasLocationPermission() = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun updateGpsUI(state: LocationState) {
        when (state) {
            is LocationState.Acquiring -> {
                binding.tvGpsLabel.text = "GPS STATUS: ACQUIRING"
                binding.tvGpsLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.gold))
                binding.gpsProgressBar.isIndeterminate = true
            }
            is LocationState.Fix -> {
                binding.tvGpsLabel.text = "GPS STATUS: FIXED (±${state.accuracyM.roundToInt()}m)"
                binding.tvGpsLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
                binding.gpsProgressBar.isIndeterminate = false
                binding.gpsProgressBar.progress = 100
            }
            is LocationState.Error -> {
                binding.tvGpsLabel.text = "GPS STATUS: ERROR"
                binding.tvGpsLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))
                binding.gpsProgressBar.isIndeterminate = false
                binding.gpsProgressBar.progress = 0
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
