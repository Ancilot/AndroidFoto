package com.example.fotocours.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.BookingHistoryItem
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

class BookingHistoryAdapter(
    private var items: List<BookingHistoryItem> = emptyList(),
    private val showCancelButton: Boolean = true,
    private val showClientInsteadOfPhotographer: Boolean = false,
    private val onCancelClick: (BookingHistoryItem) -> Unit = {}
) : RecyclerView.Adapter<BookingHistoryAdapter.VH>() {

    fun submitList(newItems: List<BookingHistoryItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booking_history, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(
            item = items[position],
            showCancelButton = showCancelButton,
            showClientInsteadOfPhotographer = showClientInsteadOfPhotographer,
            onCancelClick = onCancelClick
        )
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvLocation: TextView = itemView.findViewById(R.id.tvHistoryLocation)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvHistoryStatus)
        private val tvPerson: TextView = itemView.findViewById(R.id.tvHistoryPhotographer)
        private val tvInterval: TextView = itemView.findViewById(R.id.tvHistoryInterval)
        private val tvDetails: TextView = itemView.findViewById(R.id.tvHistoryDetails)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvHistoryPrice)
        private val btnCancel: MaterialButton = itemView.findViewById(R.id.btnCancelBooking)

        fun bind(
            item: BookingHistoryItem,
            showCancelButton: Boolean,
            showClientInsteadOfPhotographer: Boolean,
            onCancelClick: (BookingHistoryItem) -> Unit
        ) {
            val fmt = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
            tvLocation.text = item.locationName
            tvStatus.text = item.status
            tvStatus.setBackgroundColor(
                when (item.status) {
                    "Забронировано" -> Color.parseColor("#9333EA")
                    "Выполнено" -> Color.parseColor("#2E7D32")
                    else -> Color.parseColor("#4A4458")
                }
            )

            tvPerson.text = if (showClientInsteadOfPhotographer) {
                val clientLabel = item.clientFio?.takeIf { it.isNotBlank() } ?: "не указан"
                "Клиент: $clientLabel"
            } else {
                val photogLabel = item.photographerFio.ifBlank { "не указан" }
                "Фотограф: $photogLabel"
            }

            tvInterval.text = "Время: ${item.dateTimeStart} — ${item.dateTimeFinish}"

            val propPart = item.propName?.let { "Реквизит: $it" } ?: "Реквизит: нет"
            val servicesPart = if (item.servicesList.isEmpty()) {
                "Услуги: нет"
            } else {
                "Услуги: ${item.servicesList.joinToString(", ")}"
            }
            tvDetails.text = "Человек: ${item.peopleCount} • $propPart • $servicesPart"
            tvPrice.text = "Итого: ${fmt.format(item.finishPriceRub.toInt())} ₽"

            btnCancel.visibility =
                if (showCancelButton && item.status == "Забронировано") View.VISIBLE else View.GONE
            btnCancel.setOnClickListener { onCancelClick(item) }
        }
    }
}