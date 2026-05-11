package com.jkuat.attendsafe.ui.lecturer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.data.model.AttendanceRecord
import com.jkuat.attendsafe.data.model.User
import com.jkuat.attendsafe.databinding.ItemAttendanceBinding
import android.graphics.Color
import android.view.View

import com.jkuat.attendsafe.data.model.AttendanceDisplayModel

class LecturerAttendanceAdapter : ListAdapter<AttendanceDisplayModel, LecturerAttendanceAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(private val binding: ItemAttendanceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: AttendanceDisplayModel) {
            binding.tvClassName.text = model.studentName
            binding.tvTime.text = model.studentRegNo
            
            if (model.isProxy) {
                binding.tvStatus.text = "⚠️ PROXY ALERT"
                binding.tvStatus.setTextColor(Color.WHITE)
                binding.tvStatus.setBackgroundColor(Color.RED)
            } else {
                binding.tvStatus.text = "PRESENT"
                binding.tvStatus.setTextColor(Color.parseColor("#28C98A")) // R.color.green
                binding.tvStatus.background = null
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemAttendanceBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    object DiffCallback : DiffUtil.ItemCallback<AttendanceDisplayModel>() {
        override fun areItemsTheSame(oldItem: AttendanceDisplayModel, newItem: AttendanceDisplayModel) = 
            oldItem.record.id == newItem.record.id
            
        override fun areContentsTheSame(oldItem: AttendanceDisplayModel, newItem: AttendanceDisplayModel) = 
            oldItem == newItem
    }
}
