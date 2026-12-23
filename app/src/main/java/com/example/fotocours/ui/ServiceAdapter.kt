package com.example.fotocours.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.ServiceItem
import java.text.NumberFormat
import java.util.Locale

class ServiceAdapter(
    private var items: List<ServiceItem> = emptyList(),
    private val onClick: (ServiceItem) -> Unit = {}
) : RecyclerView.Adapter<ServiceAdapter.ServiceViewHolder>() {

    fun submitList(newItems: List<ServiceItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ServiceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_service, parent, false)
        return ServiceViewHolder(view)
    }

    override fun onBindViewHolder(holder: ServiceViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class ServiceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvServiceTitle)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvServicePrice)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvServiceDescription)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvServiceDuration)

        fun bind(item: ServiceItem, onClick: (ServiceItem) -> Unit) {
            val formatter = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
            tvTitle.text = item.title
            tvPrice.text = "${formatter.format(item.priceRub)} ₽"
            tvDescription.text = item.description
            tvDuration.text = "Длительность: ${item.durationMinutes} мин"

            itemView.setOnClickListener { onClick(item) }
        }
    }
}