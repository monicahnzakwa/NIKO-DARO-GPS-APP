package com.jkuat.attendsafe.ui.admin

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
import com.jkuat.attendsafe.databinding.FragmentAdminClassesBinding
import kotlinx.coroutines.launch

class AdminClassesFragment : Fragment() {
    private var _binding: FragmentAdminClassesBinding? = null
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

    private lateinit var adapter: AdminClassAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminClassesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminClassAdapter(onDelete = { cls ->
            AlertDialog.Builder(requireContext())
                .setTitle("Delete Class")
                .setMessage("Are you sure you want to delete ${cls.name}?")
                .setPositiveButton("Delete") { _, _ -> viewModel.deleteClass(cls) }
                .setNegativeButton("Cancel", null)
                .show()
        })
        binding.rvClasses.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allClasses.collect { classes ->
                adapter.submitList(classes)
            }
        }

        binding.btnAddClass.setOnClickListener {
            findNavController().navigate(AdminClassesFragmentDirections.actionAdminClassesToAddClass())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
