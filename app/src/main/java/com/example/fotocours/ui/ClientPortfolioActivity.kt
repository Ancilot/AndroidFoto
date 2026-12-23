package com.example.fotocours.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R

class ClientPortfolioActivity : AppCompatActivity() {

    private var selectedLocation: String = "Все"
    private lateinit var rv: RecyclerView
    private lateinit var adapter: PortfolioAdapter
    private lateinit var btnLocation: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_portfolio)

        val photogFio = intent.getStringExtra("EXTRA_PHOTOGRAPHER_FIO") ?: "Фотограф"
        findViewById<TextView>(R.id.tvClientPortfolioBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvClientPortfolioTitle).text = "Портфолио: $photogFio"

        btnLocation = findViewById(R.id.btnClientFilterLocation)

        rv = findViewById(R.id.rvClientPortfolio)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = PortfolioAdapter(emptyList()) { item ->
            startActivity(Intent(this, PortfolioDetailActivity::class.java).apply {
                putExtra("EXTRA_PORTFOLIO_ID", item.id)
                putExtra("EXTRA_READ_ONLY", true)
            })
        }
        rv.adapter = adapter

        btnLocation.setOnClickListener { showLocationDialog() }
        applyLocationFilter()
    }

    private fun showLocationDialog() {
        val options = listOf("Все") + PortfolioRepository.locations
        val idx = options.indexOf(selectedLocation).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Фильтр по локации")
            .setSingleChoiceItems(options.toTypedArray(), idx) { dialog, which ->
                selectedLocation = options[which]
                btnLocation.text = "Локация: $selectedLocation"
                applyLocationFilter()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun applyLocationFilter() {
        val all = PortfolioRepository.getAll()
        val filtered = if (selectedLocation == "Все") {
            all
        } else {
            all.filter { it.locationName == selectedLocation }
        }
        adapter.submitList(filtered)
    }
}