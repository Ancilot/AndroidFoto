package com.example.fotocours.ui

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import com.example.fotocours.network.ApiClient
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class CatalogAdapter(
    private var items: List<LocationItem>,
    private val onClick: (LocationItem) -> Unit
) : RecyclerView.Adapter<CatalogAdapter.LocationViewHolder>() {

    fun submitList(newItems: List<LocationItem>) {
        if (items == newItems) return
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

        private val previews = listOf(iv1, iv2, iv3)

        fun bind(item: LocationItem, onClick: (LocationItem) -> Unit) {
            tvName.text = item.name
            tvPrice.text = "${priceFormatter.format(item.pricePerHourRub)} ₽"
            tvTheme.text = item.theme

            val baseUrl = ApiClient.BASE_URL.trimEnd('/')
            val photos = item.photos.map { it.trim() }.filter { it.isNotEmpty() }

            previews.forEachIndexed { idx, imageView ->
                val fallbackColor = fallbackColors[idx % fallbackColors.size]
                if (idx < photos.size) {
                    imageView.visibility = View.VISIBLE
                    imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                    val photoSource = photos[idx]
                    val sourceModel: Any = when {
                        photoSource.startsWith("http://", ignoreCase = true) ||
                                photoSource.startsWith("https://", ignoreCase = true) -> photoSource
                        photoSource.startsWith("content://", ignoreCase = true) ||
                                photoSource.startsWith("file://", ignoreCase = true) -> photoSource
                        photoSource.startsWith("/") -> File(photoSource)
                        else -> {
                            val cleanPath = photoSource.trimStart('/')
                            if (baseUrl.isNotBlank()) "$baseUrl/$cleanPath" else cleanPath
                        }
                    }
                    imageView.load(sourceModel) {
                        crossfade(true)
                        placeholder(ColorDrawable(fallbackColor))
                        error(ColorDrawable(fallbackColor))
                    }
                } else {
                    imageView.visibility = View.INVISIBLE
                    imageView.setImageDrawable(null)
                    imageView.setBackgroundColor(fallbackColor)
                }
            }

            itemView.setOnClickListener { onClick(item) }
        }

        companion object {
            private val priceFormatter: NumberFormat by lazy {
                NumberFormat.getIntegerInstance(Locale("ru", "RU"))
            }
            private val fallbackColors = intArrayOf(
                Color.parseColor("#2E2640"),
                Color.parseColor("#3D2B52"),
                Color.parseColor("#4B2B5C")
            )
        }
    }
}