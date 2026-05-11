package com.jkuat.attendsafe.ui.admin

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
import com.jkuat.attendsafe.databinding.FragmentAdminDashBinding
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.launch

class AdminDashFragment : Fragment() {
    private var _binding: FragmentAdminDashBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    private val viewModel: AdminViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        AdminViewModelFactory(
            app.database.userDao(),
            app.database.classDao(),
            app.database.attendanceDao(),
            app.syncManager
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminDashBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = PendingApprovalAdapter { user, approved ->
            viewModel.handleApproval(user, approved)
        }
        binding.rvPendingApprovals.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.pendingUsers.collect { list ->
                adapter.submitList(list)
                binding.cardPending.tvMetricValue.text = list.size.toString()
                binding.cardPending.tvMetricLabel.text = "Pending"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allClasses.collect { list ->
                binding.cardTotalClasses.tvMetricValue.text = list.size.toString()
                binding.cardTotalClasses.tvMetricLabel.text = "Classes"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.totalUsers.collect { count ->
                binding.cardTotalUsers.tvMetricValue.text = count.toString()
                binding.cardTotalUsers.tvMetricLabel.text = "Users"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.totalAttendance.collect { count ->
                binding.cardSignIns.tvMetricValue.text = count.toString()
                binding.cardSignIns.tvMetricLabel.text = "Sign-ins"
            }
        }
        
        binding.btnManageUsers.setOnClickListener { findNavController().navigate(R.id.action_adminDash_to_users) }
        binding.btnManageClasses.setOnClickListener { findNavController().navigate(R.id.action_adminDash_to_classes) }
        binding.btnViewAttendance.setOnClickListener { findNavController().navigate(R.id.action_adminDash_to_attendance) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
