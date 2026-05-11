package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.databinding.FragmentLecturerDashBinding
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.launch

class LecturerDashFragment : Fragment() {
    private var _binding: FragmentLecturerDashBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    private val viewModel: LecturerViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = sessionManager.getUser() ?: throw IllegalStateException("User not found in session")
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
        _binding = FragmentLecturerDashBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val user = sessionManager.getUser() ?: return
        binding.tvLecturerName.text = user.name
        
        binding.btnProfile.setOnClickListener {
            findNavController().navigate(R.id.action_lecturerDash_to_profile)
        }

        binding.btnAddClass.setOnClickListener {
            findNavController().navigate(R.id.action_lecturerDash_to_addClass)
        }

        binding.btnRemoveAll.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Remove All Classes")
                .setMessage("Are you sure you want to delete all your classes? This cannot be undone.")
                .setPositiveButton("Delete All") { _, _ -> viewModel.deleteAllClasses() }
                .setNegativeButton("Cancel", null)
                .show()
        }

        val adapter = LecturerClassAdapter(
            onToggleSession = { cls -> viewModel.toggleSession(cls) },
            onSetGeofence = { cls -> findNavController().navigate(LecturerDashFragmentDirections.actionLecturerDashToSetGeofence(cls.id)) },
            onViewAttendance = { cls -> findNavController().navigate(LecturerDashFragmentDirections.actionLecturerDashToAttendanceView(cls.id)) },
            onDelete = { cls -> 
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Delete Class")
                    .setMessage("Are you sure you want to delete ${cls.name}? This cannot be undone.")
                    .setPositiveButton("Delete") { _, _ -> viewModel.deleteClass(cls) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvLecturerClasses.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.myClasses.collect { list ->
                adapter.submitList(list)
                binding.cardClasses.tvMetricValue.text = list.size.toString()
                binding.cardClasses.tvMetricLabel.text = "My Classes"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
