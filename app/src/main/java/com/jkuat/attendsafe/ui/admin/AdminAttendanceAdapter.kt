package com.jkuat.attendsafe.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.data.model.AttendanceRecord
import com.jkuat.attendsafe.databinding.ItemAttendanceBinding
import java.text.SimpleDateFormat
import java.util.*

class AdminAttendanceAdapter : ListAdapter<AttendanceRecord, AdminAttendanceAdapter.ViewHolder>(DiffCallback()) {

    private val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemAttendanceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: AttendanceRecord) {
            binding.tvClassName.text = "Class ID: ${record.classId}"
            binding.tvTime.text = "${df.format(Date(record.signedAt))} · Student: ${record.studentId}"
            binding.tvStatus.text = "VERIFIED"
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<AttendanceRecord>() {
        override fun areItemsTheSame(oldItem: AttendanceRecord, newItem: AttendanceRecord) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: AttendanceRecord, newItem: AttendanceRecord) = oldItem == newItem
    }
}
