package com.jkuat.attendsafe.ui.student

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.data.model.AttendanceRecord
import com.jkuat.attendsafe.data.model.ClassUnit
import com.jkuat.attendsafe.databinding.ItemAttendanceBinding
import java.text.SimpleDateFormat
import java.util.*

class AttendanceAdapter(private val classes: List<ClassUnit>) : ListAdapter<AttendanceRecord, AttendanceAdapter.ViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())

    inner class ViewHolder(private val binding: ItemAttendanceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: AttendanceRecord) {
            val cls = classes.find { it.id == record.classId }
            binding.tvClassName.text = cls?.name ?: "Unknown Class"
            binding.tvTime.text = dateFormat.format(Date(record.signedAt))
            binding.tvStatus.text = if (record.synced) "SYNCED" else "PENDING"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemAttendanceBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    object DiffCallback : DiffUtil.ItemCallback<AttendanceRecord>() {
        override fun areItemsTheSame(oldItem: AttendanceRecord, newItem: AttendanceRecord) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: AttendanceRecord, newItem: AttendanceRecord) = oldItem == newItem
    }
}
