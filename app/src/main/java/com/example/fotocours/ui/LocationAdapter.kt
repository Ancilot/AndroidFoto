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
import com.example.fotocours.model.LocationBookingDto
import com.example.fotocours.network.ApiClient
import java.io.File

class LocationAdapter(
    private var items: List<LocationBookingDto> = emptyList(),
    private var photosByLocationId: Map<Int, List<String>> = emptyMap(),
    private val onItemClick: (LocationBookingDto) -> Unit = {}
) : RecyclerView.Adapter<LocationAdapter.LocationViewHolder>() {

    class LocationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvItemName: TextView = itemView.findViewById(R.id.tvItemName)
        val tvItemTheme: TextView = itemView.findViewById(R.id.tvItemTheme)
        val ivPreview1: ImageView = itemView.findViewById(R.id.ivPreview1)
        val ivPreview2: ImageView = itemView.findViewById(R.id.ivPreview2)
        val ivPreview3: ImageView = itemView.findViewById(R.id.ivPreview3)
        val previews = listOf(ivPreview1, ivPreview2, ivPreview3)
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

        val baseUrl = ApiClient.BASE_URL.trimEnd('/')
        val photos = item.idLocation
            ?.let { photosByLocationId[it] }
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        holder.previews.forEachIndexed { idx, imageView ->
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

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(
        newItems: List<LocationBookingDto>,
        newPhotosByLocationId: Map<Int, List<String>> = photosByLocationId
    ) {
        if (items == newItems && photosByLocationId == newPhotosByLocationId) return
        items = newItems
        photosByLocationId = newPhotosByLocationId
        notifyDataSetChanged()
    }

    companion object {
        private val fallbackColors = intArrayOf(
            Color.parseColor("#2E2640"),
            Color.parseColor("#3D2B52"),
            Color.parseColor("#4B2B5C")
        )
    }
}