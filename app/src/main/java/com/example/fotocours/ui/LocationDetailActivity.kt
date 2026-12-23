package com.example.fotocours.ui

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import java.text.NumberFormat
import java.util.Locale
import android.content.Intent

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
            }
            startActivity(bookingIntent)
        }

        val photosContainer = findViewById<LinearLayout>(R.id.detailPhotosContainer)
        val heightPx = (180 * resources.displayMetrics.density).toInt()
        val marginPx = (10 * resources.displayMetrics.density).toInt()
        val placeholderColors = listOf("#2E2640", "#3D2B52", "#4B2B5C", "#33224A")

        location.photos.forEachIndexed { index, photoTitle ->
            val photoCard = TextView(this).apply {
                text = photoTitle
                setTextColor(Color.parseColor("#F5F3FF"))
                textSize = 15f
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor(placeholderColors[index % placeholderColors.size]))
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply {
                bottomMargin = marginPx
            }
            photosContainer.addView(photoCard, params)
        }
    }
}