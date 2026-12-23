package com.example.fotocours.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R

class PortfolioFormActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portfolio_form)

        val portfolioId = intent.getIntExtra("EXTRA_PORTFOLIO_ID", -1)
        val isEdit = portfolioId != -1
        val existing = if (isEdit) PortfolioRepository.getById(portfolioId) else null

        val tvTitle = findViewById<TextView>(R.id.tvFormTitle)
        val etTitle = findViewById<EditText>(R.id.etPortfolioTitle)
        val spLocation = findViewById<Spinner>(R.id.spPortfolioLocation)
        val etDescription = findViewById<EditText>(R.id.etPortfolioDescription)
        val btnSubmit = findViewById<Button>(R.id.btnSubmitPortfolio)

        val adapter = ArrayAdapter(
            this,
            R.layout.item_spinner_active,
            PortfolioRepository.locations
        ).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown_active)
        }
        spLocation.adapter = adapter

        if (existing != null) {
            tvTitle.text = "Редактировать портфолио"
            btnSubmit.text = "Сохранить"
            etTitle.setText(existing.title)
            etDescription.setText(existing.description)
            val locIdx = PortfolioRepository.locations.indexOf(existing.locationName).coerceAtLeast(0)
            spLocation.setSelection(locIdx)
        } else {
            btnSubmit.text = "Добавить"
        }

        btnSubmit.setOnClickListener {
            val title = etTitle.text.toString().trim()
            if (title.isEmpty()) {
                etTitle.error = "Введите название"
                Toast.makeText(this, "Название обязательно", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val location = spLocation.selectedItem?.toString().orEmpty()
            val description = etDescription.text.toString().trim()

            if (existing != null) {
                PortfolioRepository.updatePortfolio(existing.id, title, location, description)
                Toast.makeText(this, "Портфолио обновлено", Toast.LENGTH_SHORT).show()
            } else {
                PortfolioRepository.addPortfolio(title, location, description)
                Toast.makeText(this, "Портфолио добавлено", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}