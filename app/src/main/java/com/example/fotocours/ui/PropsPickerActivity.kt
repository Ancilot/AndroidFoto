package com.example.fotocours.ui

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.fotocours.R
import com.example.fotocours.model.PropItem
import com.example.fotocours.network.ApiClient
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class PropsPickerActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_props_picker)

        findViewById<TextView>(R.id.tvPropsBack).setOnClickListener { finish() }

        rv = findViewById(R.id.rvProps)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = PropsAdapter(emptyList()) { prop -> showPropSheet(prop) }

        lifecycleScope.launch {
            val result = BookingRepository.loadActiveProps()
            result.onSuccess { items ->
                rv.adapter = PropsAdapter(items) { prop -> showPropSheet(prop) }
            }.onFailure { err ->
                Toast.makeText(
                    this@PropsPickerActivity,
                    err.message ?: "Не удалось загрузить реквизит",
                    Toast.LENGTH_SHORT
                ).show()
            }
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
                tvName.text = item.name
                tvPrice.text = "${formatter.format(item.priceRub.toInt())} ₽"
                loadPropImage(ivPhoto, item.photoUrlOrPlaceholder)
                itemView.setOnClickListener { onClick(item) }
            }
        }
    }
}

private fun loadPropImage(imageView: ImageView, rawPath: String?) {
    val trimmed = rawPath?.trim()?.replace('\\', '/').orEmpty()
    if (trimmed.isEmpty()) {
        imageView.visibility = View.GONE
        return
    }

    imageView.visibility = View.VISIBLE
    val placeholderColor = Color.parseColor("#2E2640")
    val baseUrl = ApiClient.BASE_URL.trimEnd('/')

    val sourceModel: Any = when {
        trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("content://", ignoreCase = true) ||
                trimmed.startsWith("file://", ignoreCase = true) -> trimmed
        trimmed.startsWith("/storage/", ignoreCase = true) ||
                trimmed.startsWith("/sdcard/", ignoreCase = true) ||
                trimmed.startsWith("/data/", ignoreCase = true) -> File(trimmed)
        else -> {
            val clean = trimmed.trimStart('/')
            if (baseUrl.isNotBlank()) "$baseUrl/$clean" else clean
        }
    }

    android.util.Log.d("PropsImage", "Loading model=$sourceModel (raw=$rawPath)")

    imageView.load(sourceModel) {
        crossfade(true)
        placeholder(ColorDrawable(placeholderColor))
        error(ColorDrawable(placeholderColor))
        listener(
            onError = { request, result ->
                android.util.Log.e(
                    "PropsImage",
                    "Failed to load ${request.data}",
                    result.throwable
                )
            }
        )
    }
}