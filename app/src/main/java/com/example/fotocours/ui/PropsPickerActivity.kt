package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.PropItem
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

class PropsPickerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_props_picker)

        findViewById<TextView>(R.id.tvPropsBack).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvProps)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = PropsAdapter(BookingRepository.props) { prop ->
            showPropSheet(prop)
        }
    }

    private fun showPropSheet(prop: PropItem) {
        val formatter = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_prop_detail, null)
        view.findViewById<TextView>(R.id.tvSheetPropName).text = prop.name
        view.findViewById<TextView>(R.id.tvSheetPropPrice).text = "${formatter.format(prop.priceRub.toInt())} ₽"
        view.findViewById<TextView>(R.id.tvSheetPropDesc).text =
            prop.description.ifBlank { "Описание отсутствует" }

        view.findViewById<MaterialButton>(R.id.btnAddProp).setOnClickListener {
            dialog.dismiss()
            setResult(RESULT_OK, Intent().putExtra("EXTRA_SELECTED_PROP", prop))
            finish()
        }
        dialog.setContentView(view)
        dialog.show()
    }

    private class PropsAdapter(
        private val items: List<PropItem>,
        private val onClick: (PropItem) -> Unit
    ) : RecyclerView.Adapter<PropsAdapter.VH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_prop, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], onClick)
        override fun getItemCount(): Int = items.size

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivPhoto: ImageView = itemView.findViewById(R.id.ivPropPhoto)
            private val tvName: TextView = itemView.findViewById(R.id.tvPropName)
            private val tvPrice: TextView = itemView.findViewById(R.id.tvPropPrice)

            fun bind(item: PropItem, onClick: (PropItem) -> Unit) {
                val formatter = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
                ivPhoto.visibility = if (item.photoUrlOrPlaceholder.isNullOrBlank()) View.GONE else View.VISIBLE
                tvName.text = item.name
                tvPrice.text = "${formatter.format(item.priceRub.toInt())} ₽"
                itemView.setOnClickListener { onClick(item) }
            }
        }
    }
}