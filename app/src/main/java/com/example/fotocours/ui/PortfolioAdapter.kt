package com.example.fotocours.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.PortfolioItem

class PortfolioAdapter(
    private var items: List<PortfolioItem>,
    private val onClick: (PortfolioItem) -> Unit
) : RecyclerView.Adapter<PortfolioAdapter.PortfolioViewHolder>() {

    fun submitList(newItems: List<PortfolioItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PortfolioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_portfolio, parent, false)
        return PortfolioViewHolder(view)
    }

    override fun onBindViewHolder(holder: PortfolioViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class PortfolioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvPortfolioTitle)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvPortfolioLocation)
        private val iv1: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto1)
        private val iv2: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto2)
        private val iv3: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto3)

        fun bind(item: PortfolioItem, onClick: (PortfolioItem) -> Unit) {
            tvTitle.text = item.title
            tvLocation.text = "Локация: ${item.locationName}"

            val previews = listOf(iv1, iv2, iv3)
            val fallbackColors = listOf("#2E2640", "#3D2B52", "#4B2B5C")
            previews.forEachIndexed { idx, imageView ->
                if (idx < item.photos.size) {
                    imageView.visibility = View.VISIBLE
                    imageView.setBackgroundColor(Color.parseColor(fallbackColors[idx % fallbackColors.size]))
                } else {
                    imageView.visibility = View.GONE
                }
            }

            itemView.setOnClickListener { onClick(item) }
        }
    }
}