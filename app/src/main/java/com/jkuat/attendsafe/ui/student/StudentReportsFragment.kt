package com.jkuat.attendsafe.ui.student

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.databinding.FragmentStudentReportsBinding
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class StudentReportsFragment : Fragment() {
    private var _binding: FragmentStudentReportsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StudentViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = SessionManager(requireContext()).getUser()!!
        StudentViewModelFactory(
            app.database.classDao(),
            app.database.geofenceDao(),
            app.database.attendanceDao(),
            app.syncManager,
            app.gpsManager,
            user.id
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnExportHistory.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val csv = viewModel.generateCsvReport()
                shareReport(csv)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            combine(viewModel.myAttendance, viewModel.allClasses) { records, classes ->
                records to classes
            }.collect { (records, classes) ->
                if (records.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.rvAttendance.visibility = View.GONE
                } else {
                    binding.tvEmpty.visibility = View.GONE
                    binding.rvAttendance.visibility = View.VISIBLE
                    val adapter = AttendanceAdapter(classes)
                    binding.rvAttendance.adapter = adapter
                    adapter.submitList(records.sortedByDescending { it.signedAt })
                }
            }
        }
    }

    private fun shareReport(csv: String) {
        try {
            val file = java.io.File(requireContext().cacheDir, "MyAttendanceHistory.csv")
            file.writeText(csv)

            val uri = androidx.core.content.FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "My Attendance Report")
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(android.content.Intent.createChooser(intent, "Share Report"))
        } catch (e: Exception) {
            android.util.Log.e("Reports", "Failed to share report", e)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
