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
import androidx.navigation.fragment.navArgs
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.databinding.FragmentLecturerAttendanceBinding
import com.jkuat.attendsafe.data.model.*
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class LecturerAttendanceFragment : Fragment() {
    private var _binding: FragmentLecturerAttendanceBinding? = null
    private val binding get() = _binding!!
    private val args: LecturerAttendanceFragmentArgs by navArgs()

    private val viewModel: LecturerViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = SessionManager(requireContext()).getUser() ?: throw IllegalStateException("User not found in session")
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
        _binding = FragmentLecturerAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    private val adapter = LecturerAttendanceAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvAttendance.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getAttendanceDisplayFlow(args.classId).collect { displayModels ->
                adapter.submitList(displayModels)
                
                binding.cardTotalPresent.tvMetricValue.text = displayModels.size.toString()
                binding.cardTotalPresent.tvMetricLabel.text = "Present"
                
                binding.cardRemaining.tvMetricValue.text = "Live"
                binding.cardRemaining.tvMetricLabel.text = "Status"
            }
        }

        binding.btnEndSession.setOnClickListener {
            endSession()
        }
    }

    private fun endSession() {
        viewLifecycleOwner.lifecycleScope.launch {
            val cls = viewModel.getClassById(args.classId)
            if (cls != null) {
                viewModel.toggleSession(cls)
                Toast.makeText(requireContext(), "Session closed. Generating report…", Toast.LENGTH_SHORT).show()
                findNavController().navigate(LecturerAttendanceFragmentDirections.actionAttendanceToReportPreview(cls.id))
            } else {
                Toast.makeText(requireContext(), "Error: Class not found", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun shareReport(csv: String, className: String) {
        try {
            val fileName = "Attendance_${className.replace(" ", "_")}.csv"
            val file = java.io.File(requireContext().cacheDir, fileName)
            file.writeText(csv)

            val uri = androidx.core.content.FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Attendance Report - $className")
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(android.content.Intent.createChooser(intent, "Share Attendance Report"))
        } catch (e: Exception) {
            android.util.Log.e("Attendance", "Failed to share report", e)
            Toast.makeText(requireContext(), "Error sharing report: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
