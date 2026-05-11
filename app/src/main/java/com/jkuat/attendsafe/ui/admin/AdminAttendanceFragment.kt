package com.jkuat.attendsafe.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.databinding.FragmentAdminAttendanceBinding
import kotlinx.coroutines.launch

class AdminAttendanceFragment : Fragment() {
    private var _binding: FragmentAdminAttendanceBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        AdminViewModelFactory(
            app.database.userDao(),
            app.database.classDao(),
            app.database.attendanceDao(),
            app.syncManager
        )
    }

    private lateinit var adapter: AdminAttendanceAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminAttendanceAdapter()
        binding.rvAttendance.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allAttendance.collect { records ->
                adapter.submitList(records)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
