package com.jkuat.attendsafe.ui.lecturer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.data.model.ClassUnit
import com.jkuat.attendsafe.databinding.ItemLecturerClassBinding

class LecturerClassAdapter(
    private val onToggleSession: (ClassUnit) -> Unit,
    private val onSetGeofence: (ClassUnit) -> Unit,
    private val onViewAttendance: (ClassUnit) -> Unit,
    private val onDelete: (ClassUnit) -> Unit
) : ListAdapter<ClassUnit, LecturerClassAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLecturerClassBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemLecturerClassBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(cls: ClassUnit) {
            binding.tvClassName.text = cls.name
            binding.tvClassDetails.text = "${cls.code} · ${cls.room} · ${cls.day} ${cls.startTime}"
            
            binding.btnToggleSession.text = if (cls.active) "Close Session" else "Open Session"
            binding.btnToggleSession.setTextColor(ContextCompat.getColor(binding.root.context, if (cls.active) R.color.red else R.color.green))
            binding.btnToggleSession.setOnClickListener { onToggleSession(cls) }
            
            binding.btnSetGeofence.setOnClickListener { onSetGeofence(cls) }
            binding.btnDelete.setOnClickListener { onDelete(cls) }
            binding.root.setOnClickListener { onViewAttendance(cls) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ClassUnit>() {
        override fun areItemsTheSame(oldItem: ClassUnit, newItem: ClassUnit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: ClassUnit, newItem: ClassUnit) = oldItem == newItem
    }
}
