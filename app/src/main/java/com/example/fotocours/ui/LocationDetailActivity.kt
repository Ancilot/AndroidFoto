package com.example.fotocours.ui

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import com.example.fotocours.network.ApiClient
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class LocationDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location_detail)

        @Suppress("DEPRECATION")
        val location = intent.getSerializableExtra("EXTRA_LOCATION") as? LocationItem

        if (location == null) {
            Toast.makeText(this, "Не удалось загрузить зону", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val clientId = intent.getIntExtra("EXTRA_CLIENT_ID", -1)
        val formatter = NumberFormat.getIntegerInstance(Locale("ru", "RU"))

        findViewById<TextView>(R.id.tvDetailBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvDetailName).text = location.name
        findViewById<TextView>(R.id.tvDetailDescription).text = location.description
        findViewById<TextView>(R.id.tvDetailCapacity).text = "Вместимость: до ${location.capacity} чел."
        findViewById<TextView>(R.id.tvDetailTheme).text = "Тематика: ${location.theme}"
        findViewById<TextView>(R.id.tvDetailPrice).text =
            "Стоимость: ${formatter.format(location.pricePerHourRub)} ₽"

        val equipmentSection = findViewById<View>(R.id.equipmentSection)
        val equipmentListContainer = findViewById<LinearLayout>(R.id.equipmentListContainer)
        val availableEquipment = location.equipment.filter { it.quantity > 0 && it.name.isNotBlank() }

        if (availableEquipment.isEmpty()) {
            equipmentSection.visibility = View.GONE
        } else {
            equipmentSection.visibility = View.VISIBLE
            equipmentListContainer.removeAllViews()
            availableEquipment.forEach { eq ->
                val row = TextView(this).apply {
                    text = "• ${eq.name} — ${eq.quantity} шт."
                    setTextColor(Color.parseColor("#F5F3FF"))
                    textSize = 14f
                    setPadding(0, 4, 0, 4)
                }
                equipmentListContainer.addView(row)
            }
        }

        findViewById<Button>(R.id.btnBookLocation).setOnClickListener {
            val bookingIntent = Intent(this, BookingActivity::class.java).apply {
                putExtra("EXTRA_LOCATION", location)
                if (clientId > 0) {
                    putExtra("EXTRA_CLIENT_ID", clientId)
                }
            }
            startActivity(bookingIntent)
        }

        val photosContainer = findViewById<LinearLayout>(R.id.detailPhotosContainer)
        photosContainer.removeAllViews()

        val heightPx = (180 * resources.displayMetrics.density).toInt()
        val marginPx = (10 * resources.displayMetrics.density).toInt()
        val placeholderColors = intArrayOf(
            Color.parseColor("#2E2640"),
            Color.parseColor("#3D2B52"),
            Color.parseColor("#4B2B5C"),
            Color.parseColor("#33224A")
        )

        val baseUrl = ApiClient.BASE_URL.trimEnd('/')

        location.photos
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEachIndexed { index, photoSource ->
                val placeholderColor = placeholderColors[index % placeholderColors.size]
                val imageView = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setBackgroundColor(placeholderColor)
                    contentDescription = "Фото локации ${location.name}"
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    heightPx
                ).apply {
                    bottomMargin = marginPx
                }
                photosContainer.addView(imageView, params)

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
                    placeholder(ColorDrawable(placeholderColor))
                    error(ColorDrawable(placeholderColor))
                }
            }
    }
}