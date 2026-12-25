package com.example.fotocours.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.model.LocationItem
import com.example.fotocours.model.PhotographerItem
import com.example.fotocours.model.PropItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

class BookingActivity : AppCompatActivity() {

    private companion object {
        const val NO_PHOTOGRAPHER_LABEL = "Нет подходящего фотографа на указанное время и день"
    }

    private lateinit var location: LocationItem
    private var clientId: Int = -1
    private var selectedProp: PropItem? = null
    private val selectedServiceIds = mutableSetOf<Int>()
    private var availablePhotographers: List<PhotographerItem> = emptyList()
    private var serverCalculatedTotal: Double? = null
    private var priceJob: Job? = null
    private var photographersJob: Job? = null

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
                refreshServerPrice()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        clientId = intent.getIntExtra("EXTRA_CLIENT_ID", -1)
        if (clientId <= 0) {
            Toast.makeText(this, "Не определён клиент для бронирования", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        @Suppress("DEPRECATION")
        val extraLocation = intent.getSerializableExtra("EXTRA_LOCATION") as? LocationItem
        if (extraLocation == null) {
            Toast.makeText(this, "Не удалось загрузить локацию", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        location = extraLocation

        val spPhotog = findViewById<Spinner>(R.id.spPhotographer)
        val btnPortfolio = findViewById<Button>(R.id.btnViewPhotographerPortfolio)
        val btnConfirm = findViewById<Button>(R.id.btnConfirmBooking)

        setPhotographersSpinnerPlaceholder(spPhotog, NO_PHOTOGRAPHER_LABEL, btnPortfolio, btnConfirm)

        findViewById<TextView>(R.id.tvBookingLocation).text =
            "Локация: ${location.name} (до ${location.capacity} чел.)"

        btnPortfolio.setOnClickListener {
            val ph = availablePhotographers.getOrNull(spPhotog.selectedItemPosition)
            if (ph == null) {
                Toast.makeText(this, NO_PHOTOGRAPHER_LABEL, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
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
                reloadPhotographersAndPrice(spPhotog, btnPortfolio, btnConfirm)
            }
        }
        findViewById<Button>(R.id.btnPickFinish).setOnClickListener {
            pickDateTime(finishCal) {
                updateSummary()
                reloadPhotographersAndPrice(spPhotog, btnPortfolio, btnConfirm)
            }
        }

        findViewById<Button>(R.id.btnChooseProp).setOnClickListener {
            pickPropLauncher.launch(Intent(this, PropsPickerActivity::class.java))
        }

        findViewById<Button>(R.id.btnChooseServices).setOnClickListener {
            showServicesDialog()
        }

        btnConfirm.setOnClickListener {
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
            val ph = availablePhotographers.getOrNull(spPhotog.selectedItemPosition)
            if (ph == null) {
                Toast.makeText(this, NO_PHOTOGRAPHER_LABEL, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val startIso = toOffsetDateTime(startCal).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val finishIso = toOffsetDateTime(finishCal).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val priceDateIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

            lifecycleScope.launch {
                BookingRepository.createBookingAndRefreshHistory(
                    clientId = clientId,
                    photographerId = ph.id,
                    locationId = location.id,
                    numberPeople = people,
                    dateTimeStartIso = startIso,
                    dateTimeFinishIso = finishIso,
                    propsId = selectedProp?.id,
                    serviceIds = selectedServiceIds.toList(),
                    priceDateIso = priceDateIso
                ).onSuccess {
                    Toast.makeText(this@BookingActivity, "Бронирование оформлено", Toast.LENGTH_SHORT).show()
                    finish()
                }.onFailure { err ->
                    Toast.makeText(
                        this@BookingActivity,
                        err.message ?: "Ошибка при оформлении бронирования",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        lifecycleScope.launch {
            BookingRepository.loadActiveServices(LocalDate.now().toString())
            updateSummary()
        }
        reloadPhotographersAndPrice(spPhotog, btnPortfolio, btnConfirm)
    }

    private fun reloadPhotographersAndPrice(
        spPhotog: Spinner,
        btnPortfolio: Button,
        btnConfirm: Button
    ) {
        photographersJob?.cancel()
        setPhotographersSpinnerPlaceholder(spPhotog, "Загрузка фотографов...", btnPortfolio, btnConfirm)

        val startIso = toOffsetDateTime(startCal).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val finishIso = toOffsetDateTime(finishCal).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        photographersJob = lifecycleScope.launch {
            BookingRepository.loadAvailablePhotographers(startIso, finishIso)
                .onSuccess { list ->
                    availablePhotographers = list
                    if (list.isEmpty()) {
                        setPhotographersSpinnerPlaceholder(
                            spPhotog,
                            NO_PHOTOGRAPHER_LABEL,
                            btnPortfolio,
                            btnConfirm
                        )
                    } else {
                        val adapter = ArrayAdapter(
                            this@BookingActivity,
                            R.layout.item_spinner_active,
                            list.map { it.fio }
                        ).apply { setDropDownViewResource(R.layout.item_spinner_dropdown_active) }
                        spPhotog.adapter = adapter
                        spPhotog.isEnabled = true
                        btnPortfolio.isEnabled = true
                        btnConfirm.isEnabled = true
                    }
                }
                .onFailure { err ->
                    Log.e("BookingActivity", "Failed to load photographers", err)
                    availablePhotographers = emptyList()
                    setPhotographersSpinnerPlaceholder(
                        spPhotog,
                        NO_PHOTOGRAPHER_LABEL,
                        btnPortfolio,
                        btnConfirm
                    )
                    Toast.makeText(
                        this@BookingActivity,
                        err.message ?: "Не удалось загрузить фотографов",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            refreshServerPrice()
        }
    }

    private fun setPhotographersSpinnerPlaceholder(
        spPhotog: Spinner,
        message: String,
        btnPortfolio: Button,
        btnConfirm: Button
    ) {
        val adapter = ArrayAdapter(
            this,
            R.layout.item_spinner_active,
            listOf(message)
        ).apply { setDropDownViewResource(R.layout.item_spinner_dropdown_active) }
        spPhotog.adapter = adapter
        spPhotog.isEnabled = false
        btnPortfolio.isEnabled = false
        btnConfirm.isEnabled = false
    }

    private fun refreshServerPrice() {
        priceJob?.cancel()
        val priceDateIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        priceJob = lifecycleScope.launch {
            BookingRepository.calculatePrice(
                locationId = location.id,
                propsId = selectedProp?.id,
                serviceIds = selectedServiceIds.toList(),
                priceDate = priceDateIso
            ).onSuccess { price ->
                serverCalculatedTotal = price
                renderTotal()
            }.onFailure {
                serverCalculatedTotal = null
                renderTotal()
            }
        }
    }

    private fun toOffsetDateTime(cal: Calendar): OffsetDateTime {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(cal.timeInMillis).atZone(zone).toOffsetDateTime()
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
            .setPositiveButton("Готово") { _, _ ->
                updateSummary()
                refreshServerPrice()
            }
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

        renderTotal()
    }

    private fun renderTotal() {
        val numFmt = NumberFormat.getIntegerInstance(Locale("ru", "RU"))
        val tvTotal = findViewById<TextView>(R.id.tvBookingTotal)
        val total = serverCalculatedTotal
        tvTotal.text = if (total != null) {
            "Итого: ${numFmt.format(total.toInt())} ₽"
        } else {
            "Итого: уточняется..."
        }
    }
}