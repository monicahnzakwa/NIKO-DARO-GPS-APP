package com.jkuat.attendsafe.ui.student

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jkuat.attendsafe.R
import com.jkuat.attendsafe.data.model.ClassUnit
import com.jkuat.attendsafe.databinding.ItemClassBinding

class ClassAdapter(private val onClick: (ClassUnit) -> Unit) :
    ListAdapter<ClassUnit, ClassAdapter.ClassViewHolder>(ClassDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClassViewHolder {
        val binding = ItemClassBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ClassViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ClassViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ClassViewHolder(private val binding: ItemClassBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(cls: ClassUnit) {
            binding.tvClassName.text = cls.name
            binding.tvClassCode.text = "${cls.code} · ${cls.room}"
            binding.tvClassTime.text = "${cls.day} ${cls.startTime}–${cls.endTime}"
            
            if (cls.active) {
                binding.tvStatus.text = "● ACTIVE"
                binding.tvStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.green))
                binding.tvStatus.visibility = View.VISIBLE
            } else {
                binding.tvStatus.visibility = View.GONE
            }

            binding.root.setOnClickListener { onClick(cls) }
        }
    }

    class ClassDiffCallback : DiffUtil.ItemCallback<ClassUnit>() {
        override fun areItemsTheSame(oldItem: ClassUnit, newItem: ClassUnit): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ClassUnit, newItem: ClassUnit): Boolean =
            oldItem == newItem
    }
}
