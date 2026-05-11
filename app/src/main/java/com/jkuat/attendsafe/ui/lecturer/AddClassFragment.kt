package com.jkuat.attendsafe.ui.lecturer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.databinding.FragmentAddClassBinding
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.launch

class AddClassFragment : Fragment() {
    private var _binding: FragmentAddClassBinding? = null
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
        _binding = FragmentAddClassBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnSave.setOnClickListener {
            val name = binding.etClassName.text.toString().trim()
            val code = binding.etClassCode.text.toString().trim()
            val room = binding.etRoom.text.toString().trim()
            val day = binding.etDay.text.toString().trim()
            val start = binding.etStartTime.text.toString().trim()
            val end = binding.etEndTime.text.toString().trim()

            if (name.isEmpty() || code.isEmpty() || room.isEmpty() || day.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            setLoading(true)
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val classId = viewModel.addClass(name, code, room, day, start, end)
                    Toast.makeText(requireContext(), "Class created! Now set the geofence.", Toast.LENGTH_SHORT).show()
                    
                    val action = AddClassFragmentDirections.actionAddClassToSetGeofence(classId)
                    findNavController().navigate(action)
                } catch (e: Exception) {
                    setLoading(false)
                    android.util.Log.e("AddClass", "Error creating class", e)
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSave.isEnabled = !loading
        binding.btnSave.text = if (loading) "" else "Create Class"
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
