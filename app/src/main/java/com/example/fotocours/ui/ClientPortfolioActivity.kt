package com.example.fotocours.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import kotlinx.coroutines.launch

class ClientPortfolioActivity : AppCompatActivity() {

    private var photographerId: Int? = null
    private var selectedLocationId: Int? = null
    private var selectedLocationLabel: String = "Все"
    private var locations: List<PortfolioRepository.LocationOption> = emptyList()

    private lateinit var rv: RecyclerView
    private lateinit var adapter: PortfolioAdapter
    private lateinit var btnLocation: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_portfolio)

        val extraId = intent.getIntExtra("EXTRA_PHOTOGRAPHER_ID", -1)
        photographerId = if (extraId > 0) extraId else null

        val photogFio = intent.getStringExtra("EXTRA_PHOTOGRAPHER_FIO") ?: "Фотограф"
        findViewById<TextView>(R.id.tvClientPortfolioBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvClientPortfolioTitle).text = "Портфолио: $photogFio"

        btnLocation = findViewById(R.id.btnClientFilterLocation)
        btnLocation.text = "Локация: $selectedLocationLabel"

        rv = findViewById(R.id.rvClientPortfolio)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = PortfolioAdapter(emptyList()) { item ->
            startActivity(Intent(this, PortfolioDetailActivity::class.java).apply {
                putExtra("EXTRA_PORTFOLIO_ID", item.id)
                putExtra("EXTRA_PHOTOGRAPHER_ID", item.photographerId ?: (photographerId ?: -1))
                putExtra("EXTRA_READ_ONLY", true)
            })
        }
        rv.adapter = adapter

        btnLocation.setOnClickListener { showLocationDialog() }
        loadData()
    }

    private fun loadData() {
        lifecycleScope.launch {
            locations = PortfolioRepository.loadLocationsFromServer().getOrElse { emptyList() }
            PortfolioRepository.loadFromServer(
                photographerId = photographerId,
                locationId = selectedLocationId
            )
            applyLocationFilter()
        }
    }

    private fun showLocationDialog() {
        val options = listOf(PortfolioRepository.LocationOption(-1, "Все")) + locations
        val labels = options.map { it.name }.toTypedArray()
        val currentIdx = options.indexOfFirst {
            if (selectedLocationId == null) it.id == -1 else it.id == selectedLocationId
        }.coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Фильтр по локации")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                val chosen = options[which]
                if (chosen.id == -1) {
                    selectedLocationId = null
                    selectedLocationLabel = "Все"
                } else {
                    selectedLocationId = chosen.id
                    selectedLocationLabel = chosen.name
                }
                btnLocation.text = "Локация: $selectedLocationLabel"
                loadData()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun applyLocationFilter() {
        val filtered = PortfolioRepository.getAll().filter { item ->
            val matchPhotog = photographerId == null || item.photographerId == photographerId
            val matchLoc = selectedLocationId == null || item.locationId == selectedLocationId
            matchPhotog && matchLoc
        }
        adapter.submitList(filtered)
    }
}