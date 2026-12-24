package com.example.fotocours.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import kotlinx.coroutines.launch

class PortfolioFormActivity : AppCompatActivity() {

    private var photographerId: Int = -1
    private var locations: List<PortfolioRepository.LocationOption> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portfolio_form)

        val portfolioId = intent.getIntExtra("EXTRA_PORTFOLIO_ID", -1)
        val extraPhotogId = intent.getIntExtra("EXTRA_PHOTOGRAPHER_ID", -1)
        val isEdit = portfolioId != -1
        val existing = if (isEdit) PortfolioRepository.getById(portfolioId) else null

        photographerId = when {
            extraPhotogId != -1 -> extraPhotogId
            existing?.photographerId != null -> existing.photographerId
            else -> -1
        }

        val tvTitle = findViewById<TextView>(R.id.tvFormTitle)
        val etTitle = findViewById<EditText>(R.id.etPortfolioTitle)
        val spLocation = findViewById<Spinner>(R.id.spPortfolioLocation)
        val etDescription = findViewById<EditText>(R.id.etPortfolioDescription)
        val btnSubmit = findViewById<Button>(R.id.btnSubmitPortfolio)

        if (existing != null) {
            tvTitle.text = "Редактировать портфолио"
            btnSubmit.text = "Сохранить"
            etTitle.setText(existing.title)
            etDescription.setText(existing.description)
        } else {
            btnSubmit.text = "Добавить"
        }

        btnSubmit.isEnabled = false
        lifecycleScope.launch {
            val locResult = PortfolioRepository.loadLocationsFromServer()
            locations = locResult.getOrElse {
                Toast.makeText(
                    this@PortfolioFormActivity,
                    it.message ?: "Не удалось загрузить локации",
                    Toast.LENGTH_SHORT
                ).show()
                PortfolioRepository.getLocations()
            }

            val names = locations.map { it.name }
            val spinnerAdapter = ArrayAdapter(
                this@PortfolioFormActivity,
                R.layout.item_spinner_active,
                names
            ).apply {
                setDropDownViewResource(R.layout.item_spinner_dropdown_active)
            }
            spLocation.adapter = spinnerAdapter

            if (existing != null) {
                val locIdx = locations.indexOfFirst {
                    it.id == existing.locationId || it.name == existing.locationName
                }.coerceAtLeast(0)
                if (names.isNotEmpty()) spLocation.setSelection(locIdx)
            }
            btnSubmit.isEnabled = true
        }

        btnSubmit.setOnClickListener {
            val title = etTitle.text.toString().trim()
            if (title.isEmpty()) {
                etTitle.error = "Введите название"
                Toast.makeText(this, "Название обязательно", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedPos = spLocation.selectedItemPosition
            val selectedLocation = locations.getOrNull(selectedPos)
            if (selectedLocation == null) {
                Toast.makeText(this, "Выберите локацию", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (photographerId <= 0) {
                Toast.makeText(this, "Не определён фотограф", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val description = etDescription.text.toString().trim()
            btnSubmit.isEnabled = false

            lifecycleScope.launch {
                val result = if (existing != null) {
                    PortfolioRepository.updatePortfolio(
                        id = existing.id,
                        title = title,
                        locationId = selectedLocation.id,
                        photographerId = photographerId,
                        description = description
                    )
                } else {
                    PortfolioRepository.createPortfolio(
                        title = title,
                        locationId = selectedLocation.id,
                        photographerId = photographerId,
                        description = description
                    )
                }

                btnSubmit.isEnabled = true
                result.onSuccess {
                    Toast.makeText(
                        this@PortfolioFormActivity,
                        if (existing != null) "Портфолио обновлено" else "Портфолио добавлено",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }.onFailure { err ->
                    Toast.makeText(
                        this@PortfolioFormActivity,
                        err.message ?: "Ошибка сохранения",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}