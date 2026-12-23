package com.example.fotocours.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.LocationBookingDto

class LocationAdapter(
    private var items: List<LocationBookingDto> = emptyList(),
    private val onItemClick: (LocationBookingDto) -> Unit = {}
) : RecyclerView.Adapter<LocationAdapter.LocationViewHolder>() {

    class LocationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvItemName: TextView = itemView.findViewById(R.id.tvItemName)
        val tvItemTheme: TextView = itemView.findViewById(R.id.tvItemTheme)
        val ivPreview1: ImageView = itemView.findViewById(R.id.ivPreview1)
        val ivPreview2: ImageView = itemView.findViewById(R.id.ivPreview2)
        val ivPreview3: ImageView = itemView.findViewById(R.id.ivPreview3)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LocationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_location, parent, false)
        return LocationViewHolder(view)
    }

    override fun onBindViewHolder(holder: LocationViewHolder, position: Int) {
        val item = items[position]
        holder.tvItemName.text = item.nameLocation ?: "Без названия"
        holder.tvItemTheme.text = "Вместимость: ${item.capacity ?: 0}"

        val previews = listOf(holder.ivPreview1, holder.ivPreview2, holder.ivPreview3)
        val fallbackColors = listOf("#2E2640", "#3D2B52", "#4B2B5C")
        previews.forEachIndexed { idx, imageView ->
            imageView.visibility = View.VISIBLE
            imageView.setBackgroundColor(Color.parseColor(fallbackColors[idx % fallbackColors.size]))
        }

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<LocationBookingDto>) {
        items = newItems
        notifyDataSetChanged()
    }
}