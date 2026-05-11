package com.jkuat.attendsafe.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.data.model.ClassUnit
import com.jkuat.attendsafe.databinding.ItemClassBinding

class AdminClassAdapter(
    private val onDelete: (ClassUnit) -> Unit
) : ListAdapter<ClassUnit, AdminClassAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemClassBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemClassBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(cls: ClassUnit) {
            binding.tvClassName.text = cls.name
            binding.tvClassCode.text = "${cls.code} · ${cls.room}"
            binding.tvClassTime.text = "${cls.day} ${cls.startTime}–${cls.endTime}"
            binding.tvStatus.text = if (cls.active) "● ACTIVE" else "● INACTIVE"
            binding.tvStatus.setTextColor(android.graphics.Color.parseColor(if (cls.active) "#28C98A" else "#FF4B4B"))
            
            binding.root.setOnLongClickListener {
                onDelete(cls)
                true
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ClassUnit>() {
        override fun areItemsTheSame(oldItem: ClassUnit, newItem: ClassUnit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: ClassUnit, newItem: ClassUnit) = oldItem == newItem
    }
}
