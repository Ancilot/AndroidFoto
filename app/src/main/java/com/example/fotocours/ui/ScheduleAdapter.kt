package com.example.fotocours.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.ScheduleItem
import com.google.android.material.button.MaterialButton

class ScheduleAdapter(
    private var items: List<ScheduleItem> = emptyList(),
    private val onEdit: (ScheduleItem) -> Unit,
    private val onDelete: (ScheduleItem) -> Unit
) : RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    fun submitList(newItems: List<ScheduleItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_schedule, parent, false)
        return ScheduleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        holder.bind(items[position], onEdit, onDelete)
    }

    override fun getItemCount(): Int = items.size

    class ScheduleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvDay: TextView = itemView.findViewById(R.id.tvScheduleDay)
        private val tvTime: TextView = itemView.findViewById(R.id.tvScheduleTime)
        private val btnEdit: MaterialButton = itemView.findViewById(R.id.btnEditSchedule)
        private val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDeleteSchedule)

        fun bind(
            item: ScheduleItem,
            onEdit: (ScheduleItem) -> Unit,
            onDelete: (ScheduleItem) -> Unit
        ) {
            tvDay.text = item.dayOfWeek
            tvTime.text = "${item.startTime} — ${item.finishTime}"
            btnEdit.setOnClickListener { onEdit(item) }
            btnDelete.setOnClickListener { onDelete(item) }
        }
    }
}