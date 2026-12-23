package com.example.fotocours.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import java.text.NumberFormat
import java.util.Locale

class CatalogAdapter(
    private var items: List<LocationItem>,
    private val onClick: (LocationItem) -> Unit
) : RecyclerView.Adapter<CatalogAdapter.LocationViewHolder>() {

    fun submitList(newItems: List<LocationItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LocationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_location, parent, false)
        return LocationViewHolder(view)
    }

    override fun onBindViewHolder(holder: LocationViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class LocationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.tvItemName)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvItemPrice)
        private val tvTheme: TextView = itemView.findViewById(R.id.tvItemTheme)
        private val iv1: ImageView = itemView.findViewById(R.id.ivPreview1)
        private val iv2: ImageView = itemView.findViewById(R.id.ivPreview2)
        private val iv3: ImageView = itemView.findViewById(R.id.ivPreview3)

        fun bind(item: LocationItem, onClick: (LocationItem) -> Unit) {
            val formatter = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
            tvName.text = item.name
            tvPrice.text = "${formatter.format(item.pricePerHourRub)} ₽"
            tvTheme.text = item.theme

            val previews = listOf(iv1, iv2, iv3)
            val fallbackColors = listOf("#2E2640", "#3D2B52", "#4B2B5C")
            previews.forEachIndexed { idx, imageView ->
                if (idx < item.photos.size) {
                    imageView.visibility = View.VISIBLE
                    imageView.setBackgroundColor(Color.parseColor(fallbackColors[idx % fallbackColors.size]))
                } else {
                    imageView.visibility = View.INVISIBLE
                }
            }

            itemView.setOnClickListener { onClick(item) }
        }
    }
}