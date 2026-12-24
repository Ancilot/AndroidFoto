package com.example.fotocours.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import com.example.fotocours.model.PropItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

class BookingActivity : AppCompatActivity() {

    private lateinit var location: LocationItem
    private var selectedProp: PropItem? = null
    private val selectedServiceIds = mutableSetOf<Int>()

    private val startCal = Calendar.getInstance().apply {
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.HOUR_OF_DAY, 1)
    }
    private val finishCal = (startCal.clone() as Calendar).apply {
        add(Calendar.HOUR_OF_DAY, 2)
    }

    private val pickPropLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                @Suppress("DEPRECATION")
                selectedProp = res.data?.getSerializableExtra("EXTRA_SELECTED_PROP") as? PropItem
                updateSummary()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        @Suppress("DEPRECATION")
        val extraLocation = intent.getSerializableExtra("EXTRA_LOCATION") as? LocationItem
        if (extraLocation == null) {
            Toast.makeText(this, "Не удалось загрузить локацию", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        location = extraLocation

        val spPhotog = findViewById<Spinner>(R.id.spPhotographer)
        val photogAdapter = ArrayAdapter(
            this,
            R.layout.item_spinner_active,
            BookingRepository.photographers.map { it.fio }
        ).apply { setDropDownViewResource(R.layout.item_spinner_dropdown_active) }
        spPhotog.adapter = photogAdapter

        findViewById<TextView>(R.id.tvBookingLocation).text =
            "Локация: ${location.name} (до ${location.capacity} чел.)"

        findViewById<Button>(R.id.btnViewPhotographerPortfolio).setOnClickListener {
            val ph = BookingRepository.photographers[spPhotog.selectedItemPosition]
            startActivity(Intent(this, ClientPortfolioActivity::class.java).apply {
                putExtra("EXTRA_PHOTOGRAPHER_ID", ph.id)
                putExtra("EXTRA_PHOTOGRAPHER_FIO", ph.fio)
            })
        }

        findViewById<Button>(R.id.btnPickStart).setOnClickListener {
            pickDateTime(startCal) {
                if (!finishCal.after(startCal)) {
                    finishCal.timeInMillis = startCal.timeInMillis
                    finishCal.add(Calendar.HOUR_OF_DAY, 1)
                }
                updateSummary()
            }
        }
        findViewById<Button>(R.id.btnPickFinish).setOnClickListener {
            pickDateTime(finishCal) { updateSummary() }
        }

        findViewById<Button>(R.id.btnChooseProp).setOnClickListener {
            pickPropLauncher.launch(Intent(this, PropsPickerActivity::class.java))
        }

        findViewById<Button>(R.id.btnChooseServices).setOnClickListener {
            showServicesDialog()
        }

        findViewById<Button>(R.id.btnConfirmBooking).setOnClickListener {
            val etPeople = findViewById<EditText>(R.id.etPeopleCount)
            val people = etPeople.text.toString().toIntOrNull() ?: 0
            if (people < 1) {
                etPeople.error = "Минимум 1 человек"
                return@setOnClickListener
            }
            if (location.capacity > 0 && people > location.capacity) {
                etPeople.error = "Максимум ${location.capacity} чел."
                return@setOnClickListener
            }
            if (!finishCal.after(startCal)) {
                Toast.makeText(
                    this,
                    "Время окончания должно быть позже времени начала",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val ph = BookingRepository.photographers[spPhotog.selectedItemPosition]
            val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale("ru", "RU"))
            val dtFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru", "RU"))
            val chosenServices = BookingRepository.services.filter { it.id in selectedServiceIds }
            val total = calculateTotalPrice()

            BookingRepository.addBookingToHistory(
                bookingDate = dateFmt.format(System.currentTimeMillis()),
                dateTimeStart = dtFmt.format(startCal.time),
                dateTimeFinish = dtFmt.format(finishCal.time),
                peopleCount = people,
                finishPriceRub = total,
                locationId = location.id,
                locationName = location.name,
                propName = selectedProp?.name,
                photographerFio = ph.fio,
                servicesList = chosenServices.map { it.name }
            )
            Toast.makeText(this, "Бронирование оформлено", Toast.LENGTH_SHORT).show()
            finish()
        }

        updateSummary()
    }

    private fun calculateTotalPrice(): Double {
        val durationMillis = (finishCal.timeInMillis - startCal.timeInMillis).coerceAtLeast(0L)
        val hours = if (durationMillis == 0L) 1 else ceil(durationMillis / 3_600_000.0).toInt()
        val chosenServices = BookingRepository.services.filter { it.id in selectedServiceIds }
        return location.pricePerHourRub.toDouble() * hours +
                (selectedProp?.priceRub ?: 0.0) +
                chosenServices.sumOf { it.priceRub }
    }

    private fun pickDateTime(target: Calendar, onDone: () -> Unit) {
        DatePickerDialog(
            this,
            { _, y, m, d ->
                target.set(Calendar.YEAR, y)
                target.set(Calendar.MONTH, m)
                target.set(Calendar.DAY_OF_MONTH, d)
                TimePickerDialog(
                    this,
                    { _, h, min ->
                        target.set(Calendar.HOUR_OF_DAY, h)
                        target.set(Calendar.MINUTE, min)
                        target.set(Calendar.SECOND, 0)
                        target.set(Calendar.MILLISECOND, 0)
                        onDone()
                    },
                    target.get(Calendar.HOUR_OF_DAY),
                    target.get(Calendar.MINUTE),
                    true
                ).show()
            },
            target.get(Calendar.YEAR),
            target.get(Calendar.MONTH),
            target.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showServicesDialog() {
        val list = BookingRepository.services
        val labels = list.map { "${it.name} (+${it.priceRub.toInt()} ₽)" }.toTypedArray()
        val checked = BooleanArray(list.size) { idx -> list[idx].id in selectedServiceIds }

        AlertDialog.Builder(this)
            .setTitle("Выберите услуги")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val id = list[which].id
                if (isChecked) selectedServiceIds.add(id) else selectedServiceIds.remove(id)
            }
            .setPositiveButton("Готово") { _, _ -> updateSummary() }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateSummary() {
        val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru", "RU"))
        val numFmt = NumberFormat.getIntegerInstance(Locale("ru", "RU"))

        findViewById<Button>(R.id.btnPickStart).text = "Начало: ${fmt.format(startCal.time)}"
        findViewById<Button>(R.id.btnPickFinish).text = "Конец: ${fmt.format(finishCal.time)}"

        val propText = selectedProp?.let { "${it.name} (${numFmt.format(it.priceRub.toInt())} ₽)" } ?: "Не выбран"
        findViewById<TextView>(R.id.tvSelectedProp).text = "Реквизит: $propText"

        val chosenServices = BookingRepository.services.filter { it.id in selectedServiceIds }
        val srvText = if (chosenServices.isEmpty()) "Не выбраны" else chosenServices.joinToString { it.name }
        findViewById<TextView>(R.id.tvSelectedServices).text = "Услуги: $srvText"

        val total = calculateTotalPrice()
        findViewById<TextView>(R.id.tvBookingTotal).text =
            "Предварительно: ${numFmt.format(total.toInt())} ₽"
    }
}