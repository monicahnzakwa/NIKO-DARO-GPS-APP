package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.databinding.FragmentLecturerProfileBinding
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.launch

class LecturerProfileFragment : Fragment() {
    private var _binding: FragmentLecturerProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    private val viewModel: LecturerViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = sessionManager.getUser() ?: throw IllegalStateException("User not found")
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

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLecturerProfileBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = sessionManager.getUser() ?: return
        binding.tvName.text = user.name
        binding.tvEmail.text = user.email

        binding.toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
        
        binding.btnLogout.setOnClickListener {
            sessionManager.logout()
            findNavController().navigate(R.id.landingFragment, null, androidx.navigation.NavOptions.Builder()
                .setPopUpTo(R.id.nav_graph, true).build())
        }

        val adapter = LecturerClassAdapter(
            onToggleSession = { viewModel.toggleSession(it) },
            onSetGeofence = { cls -> findNavController().navigate(LecturerDashFragmentDirections.actionLecturerDashToSetGeofence(cls.id)) },
            onViewAttendance = { cls -> findNavController().navigate(LecturerDashFragmentDirections.actionLecturerDashToAttendanceView(cls.id)) },
            onDelete = { cls ->
                AlertDialog.Builder(requireContext())
                    .setTitle("Remove Class")
                    .setMessage("Permanently delete ${cls.name}?")
                    .setPositiveButton("Remove") { _, _ -> viewModel.deleteClass(cls) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvManageClasses.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.myClasses.collect { list ->
                adapter.submitList(list)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.analyticsData.collect { analytics ->
                analytics ?: return@collect
                binding.tvTotalClasses.text = analytics.totalClasses.toString()
                binding.tvTotalAttendance.text = analytics.totalAttendance.toString()
                binding.tvUniqueStudents.text = analytics.uniqueStudents.toString()
                binding.tvProxyAlerts.text = analytics.proxyAlerts.toString()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
