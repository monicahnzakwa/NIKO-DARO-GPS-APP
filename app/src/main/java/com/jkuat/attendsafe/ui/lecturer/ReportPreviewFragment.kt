package com.jkuat.attendsafe.ui.lecturer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.jkuat.attendsafe.AttendSafeApp
import com.jkuat.attendsafe.databinding.FragmentReportPreviewBinding
import com.jkuat.attendsafe.data.model.*
import com.jkuat.attendsafe.util.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class ReportPreviewFragment : Fragment() {
    private var _binding: FragmentReportPreviewBinding? = null
    private val binding get() = _binding!!
    private val args: ReportPreviewFragmentArgs by navArgs()

    private val viewModel: LecturerViewModel by viewModels {
        val app = requireActivity().application as AttendSafeApp
        val user = SessionManager(requireContext()).getUser()!!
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
        _binding = FragmentReportPreviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().popBackStack() }

        loadReportData()

        binding.btnExport.setOnClickListener {
            showExportOptions()
        }
    }

    private fun loadReportData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val cls = viewModel.getClassById(args.classId) ?: return@launch
            
            // Wait for data to be loaded from Firestore/Local
            viewModel.getAttendanceDisplayFlow(args.classId).collect { displayModels ->
                binding.tvClassName.text = "Class: ${cls.name}"
                binding.tvClassCode.text = "Code: ${cls.code}"
                binding.tvLecturer.text = "Lecturer ID: ${cls.lecturerId}"
                binding.tvTotalPresent.text = "Total Present: ${displayModels.size}"
                binding.tvReportDate.text = "Generated on: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}"

                binding.llStudentList.removeAllViews()
                val timeDf = SimpleDateFormat("HH:mm", Locale.getDefault())

                displayModels.forEach { model ->
                    val row = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        setPadding(0, 8, 0, 8)
                    }

                    row.addView(createReportText(model.studentRegNo, 1.2f))
                    row.addView(createReportText(model.studentName, 2f))
                    row.addView(createReportText(timeDf.format(Date(model.record.signedAt)), 1f))

                    binding.llStudentList.addView(row)
                    
                    // Divider
                    val divider = View(requireContext()).apply {
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                        setBackgroundColor(Color.LTGRAY)
                    }
                    binding.llStudentList.addView(divider)
                }
            }
        }
    }

    private fun createReportText(text: String, weight: Float): TextView {
        return TextView(requireContext()).apply {
            this.text = text
            this.setTextColor(Color.BLACK)
            this.textSize = 12f
            this.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun showExportOptions() {
        val options = arrayOf("Export as CSV", "Export as PDF")
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Select Format")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> exportCsv()
                    1 -> exportPdf()
                }
            }
            .show()
    }

    private fun exportCsv() {
        viewLifecycleOwner.lifecycleScope.launch {
            val csv = viewModel.generateCsvReport(args.classId)
            val file = File(requireContext().cacheDir, "Report_${args.classId}.csv")
            file.writeText(csv)
            shareFile(file, "text/csv")
        }
    }

    private fun exportPdf() {
        try {
            val scrollView = binding.reportContent
            val bitmap = Bitmap.createBitmap(scrollView.width, scrollView.getChildAt(0).height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            scrollView.draw(canvas)

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            pdfDocument.finishPage(page)

            val file = File(requireContext().cacheDir, "Report_${args.classId}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()

            shareFile(file, "application/pdf")
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "PDF Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(android.content.Intent.createChooser(intent, "Share Report"))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
