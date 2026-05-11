package com.jkuat.attendsafe.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.databinding.FragmentAdminUsersBinding
import kotlinx.coroutines.launch

class AdminUsersFragment : Fragment() {
    private var _binding: FragmentAdminUsersBinding? = null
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

    private lateinit var adapter: UserAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = UserAdapter(onDelete = { user ->
            AlertDialog.Builder(requireContext())
                .setTitle("Delete User")
                .setMessage("Are you sure you want to delete ${user.name}?")
                .setPositiveButton("Delete") { _, _ -> viewModel.deleteUser(user) }
                .setNegativeButton("Cancel", null)
                .show()
        })
        binding.rvUsers.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allUsers.collect { users ->
                adapter.submitList(users)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
