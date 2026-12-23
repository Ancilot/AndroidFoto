package com.example.fotocours.ui

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R
import com.example.fotocours.model.PortfolioItem

class PortfolioDetailActivity : AppCompatActivity() {

    private var portfolioId: Int = -1
    private var selectedThemeFilter: String = "Все"
    private var pendingUris: List<Uri> = emptyList()
    private var isReadOnly: Boolean = false

    private val pickPhotosLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNullOrEmpty() || isReadOnly) return@registerForActivityResult
            pendingUris = uris
            showThemeAttachDialog(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portfolio_detail)

        portfolioId = intent.getIntExtra("EXTRA_PORTFOLIO_ID", -1)
        if (portfolioId == -1) {
            finish()
            return
        }

        isReadOnly = intent.getBooleanExtra("EXTRA_READ_ONLY", false)

        findViewById<TextView>(R.id.tvPortfolioBack).setOnClickListener { finish() }

        val btnEdit = findViewById<Button>(R.id.btnEditPortfolio)
        val btnAddPhotos = findViewById<Button>(R.id.btnAddPhotos)
        val btnDeletePhotos = findViewById<Button>(R.id.btnDeletePhotos)
        val btnDeletePortfolio = findViewById<Button>(R.id.btnDeletePortfolio)

        val ownerActionsVisibility = if (isReadOnly) View.GONE else View.VISIBLE
        btnEdit.visibility = ownerActionsVisibility
        btnAddPhotos.visibility = ownerActionsVisibility
        btnDeletePhotos.visibility = ownerActionsVisibility
        btnDeletePortfolio.visibility = ownerActionsVisibility

        btnEdit.setOnClickListener {
            startActivity(Intent(this, PortfolioFormActivity::class.java).apply {
                putExtra("EXTRA_PORTFOLIO_ID", portfolioId)
            })
        }

        btnAddPhotos.setOnClickListener {
            pickPhotosLauncher.launch("image/*")
        }

        btnDeletePhotos.setOnClickListener {
            showDeletePhotosDialog()
        }

        btnDeletePortfolio.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Удалить портфолио?")
                .setMessage("Действие нельзя отменить.")
                .setPositiveButton("Удалить") { _, _ ->
                    PortfolioRepository.deletePortfolio(portfolioId)
                    Toast.makeText(this, "Портфолио удалено", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        findViewById<Button>(R.id.btnFilterPhotoTheme).setOnClickListener {
            showFilterThemeDialog()
        }

        render()
    }

    override fun onResume() {
        super.onResume()
        if (PortfolioRepository.getById(portfolioId) == null) {
            finish()
            return
        }
        render()
    }

    private fun showThemeAttachDialog(uris: List<Uri>) {
        val options = arrayOf("Без тематики") + PortfolioRepository.selectableThemes.toTypedArray()
        var chosenTheme: String? = null

        AlertDialog.Builder(this)
            .setTitle("Прикрепить тематику к фото (необязательно)")
            .setSingleChoiceItems(options, 0) { _, which ->
                chosenTheme = if (which == 0) null else options[which]
            }
            .setPositiveButton("Добавить (${uris.size})") { _, _ ->
                val titles = uris.mapIndexed { idx, uri ->
                    uri.lastPathSegment?.takeLast(12) ?: "Фото ${idx + 1}"
                }
                PortfolioRepository.addPhotos(portfolioId, titles, chosenTheme)
                Toast.makeText(this, "Фото добавлены", Toast.LENGTH_SHORT).show()
                render()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showDeletePhotosDialog() {
        val item = PortfolioRepository.getById(portfolioId) ?: return
        if (item.photos.isEmpty()) {
            Toast.makeText(this, "Нет фотографий для удаления", Toast.LENGTH_SHORT).show()
            return
        }

        val labels = item.photos.map { p ->
            val themePart = p.theme?.let { " [$it]" }.orEmpty()
            "${p.title}$themePart"
        }.toTypedArray()
        val checked = BooleanArray(item.photos.size)

        AlertDialog.Builder(this)
            .setTitle("Выберите фото для удаления")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Удалить") { _, _ ->
                val idsToRemove = item.photos
                    .mapIndexedNotNull { idx, photo -> if (checked[idx]) photo.id else null }
                    .toSet()
                if (idsToRemove.isNotEmpty()) {
                    PortfolioRepository.removePhotos(portfolioId, idsToRemove)
                    Toast.makeText(this, "Выбранные фото удалены", Toast.LENGTH_SHORT).show()
                    render()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showFilterThemeDialog() {
        val themes = PortfolioRepository.themes
        val currentIdx = themes.indexOf(selectedThemeFilter).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Фильтр по тематике")
            .setSingleChoiceItems(themes.toTypedArray(), currentIdx) { dialog, which ->
                selectedThemeFilter = themes[which]
                findViewById<Button>(R.id.btnFilterPhotoTheme).text = "Тематика: $selectedThemeFilter"
                render()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun render() {
        val item: PortfolioItem = PortfolioRepository.getById(portfolioId) ?: return
        findViewById<TextView>(R.id.tvDetailPortfolioTitle).text = item.title
        findViewById<TextView>(R.id.tvDetailPortfolioLocation).text = "Локация: ${item.locationName}"
        findViewById<TextView>(R.id.tvDetailPortfolioDescription).text =
            item.description.ifBlank { "Описание не указано" }

        val container = findViewById<LinearLayout>(R.id.portfolioPhotosContainer)
        container.removeAllViews()

        val filteredPhotos = when (selectedThemeFilter) {
            "Все" -> item.photos
            "Без тематики" -> item.photos.filter { it.theme.isNullOrBlank() }
            else -> item.photos.filter { it.theme == selectedThemeFilter }
        }

        if (filteredPhotos.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "Фотографий по выбранному фильтру нет"
                setTextColor(Color.parseColor("#A19CB8"))
                textSize = 14f
            }
            container.addView(emptyTv)
            return
        }

        val heightPx = (170 * resources.displayMetrics.density).toInt()
        val marginPx = (10 * resources.displayMetrics.density).toInt()
        val colors = listOf("#2E2640", "#3D2B52", "#4B2B5C")

        filteredPhotos.forEachIndexed { idx, photo ->
            val themeLabel = photo.theme?.let { " • $it" } ?: " • без тематики"
            val card = TextView(this).apply {
                text = "${photo.title}$themeLabel"
                setTextColor(Color.parseColor("#F5F3FF"))
                textSize = 15f
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor(colors[idx % colors.size]))
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply {
                bottomMargin = marginPx
            }
            container.addView(card, params)
        }
    }
}