package com.example.fotocours.ui

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.api.PortfolioTopicDto
import com.example.fotocours.model.PortfolioItem
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class PortfolioDetailActivity : AppCompatActivity() {

    private var portfolioId: Int = -1
    private var photographerId: Int = -1
    private var selectedThemeFilter: String = "Все"
    private var isReadOnly: Boolean = false
    private var topics: List<PortfolioTopicDto> = emptyList()

    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    private val ruCollator: Collator by lazy {
        Collator.getInstance(Locale("ru", "RU")).apply {
            strength = Collator.PRIMARY
        }
    }

    private val pickPhotosLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNullOrEmpty() || isReadOnly) return@registerForActivityResult
            lifecycleScope.launch {
                if (topics.isEmpty()) {
                    topics = PortfolioRepository.loadTopicsFromServer().getOrElse { emptyList() }
                }
                showThemeAttachDialog(uris)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portfolio_detail)

        portfolioId = intent.getIntExtra("EXTRA_PORTFOLIO_ID", -1)
        if (portfolioId == -1) {
            finish()
            return
        }

        photographerId = intent.getIntExtra("EXTRA_PHOTOGRAPHER_ID", -1)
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
            val targetPhotogId = if (photographerId != -1) {
                photographerId
            } else {
                PortfolioRepository.getById(portfolioId)?.photographerId ?: -1
            }
            startActivity(Intent(this, PortfolioFormActivity::class.java).apply {
                putExtra("EXTRA_PORTFOLIO_ID", portfolioId)
                putExtra("EXTRA_PHOTOGRAPHER_ID", targetPhotogId)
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
                    lifecycleScope.launch {
                        PortfolioRepository.deletePortfolio(portfolioId)
                            .onSuccess {
                                Toast.makeText(
                                    this@PortfolioDetailActivity,
                                    "Портфолио удалено",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                            .onFailure { err ->
                                Toast.makeText(
                                    this@PortfolioDetailActivity,
                                    err.message ?: "Ошибка удаления",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        findViewById<Button>(R.id.btnFilterPhotoTheme).setOnClickListener {
            showFilterThemeDialog()
        }

        refreshFromServer()
    }

    override fun onResume() {
        super.onResume()
        refreshFromServer()
    }

    private fun refreshFromServer() {
        lifecycleScope.launch {
            topics = PortfolioRepository.loadTopicsFromServer().getOrElse { PortfolioRepository.getTopics() }
            val photogFilter = if (photographerId > 0) photographerId else null
            PortfolioRepository.loadFromServer(photographerId = photogFilter)
            if (PortfolioRepository.getById(portfolioId) == null) {
                finish()
                return@launch
            }
            render()
        }
    }

    private fun showThemeAttachDialog(uris: List<Uri>) {
        val selectable = PortfolioRepository.getSelectableTopics()
            .sortedWith { a, b ->
                ruCollator.compare(a.topic.orEmpty().trim(), b.topic.orEmpty().trim())
            }
        val options = arrayOf("Без тематики") + selectable.map { it.topic.orEmpty() }.toTypedArray()
        var chosenTopicId: Int? = null

        AlertDialog.Builder(this)
            .setTitle("Прикрепить тематику к фото (необязательно)")
            .setSingleChoiceItems(options, 0) { _, which ->
                chosenTopicId = if (which == 0) null else selectable[which - 1].idTopic
            }
            .setPositiveButton("Добавить (${uris.size})") { _, _ ->
                uploadSelectedUris(uris, chosenTopicId)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun uploadSelectedUris(uris: List<Uri>, topicId: Int?) {
        lifecycleScope.launch {
            var uploadedCount = 0
            var lastError: String? = null

            for ((idx, uri) in uris.withIndex()) {
                val tempPair = copyUriToTempFile(uri, idx)
                if (tempPair == null) {
                    lastError = "Не удалось прочитать файл"
                    continue
                }
                val (tempFile, mimeType) = tempPair
                val res = PortfolioRepository.uploadPhoto(
                    portfolioId = portfolioId,
                    file = tempFile,
                    mimeType = mimeType,
                    topicId = topicId
                )
                tempFile.delete()
                res.onSuccess { uploadedCount++ }
                    .onFailure { lastError = it.message ?: "Ошибка загрузки" }
            }

            if (uploadedCount > 0) {
                Toast.makeText(
                    this@PortfolioDetailActivity,
                    "Загружено фото: $uploadedCount",
                    Toast.LENGTH_SHORT
                ).show()
            }
            if (lastError != null) {
                Toast.makeText(this@PortfolioDetailActivity, lastError, Toast.LENGTH_SHORT).show()
            }
            refreshFromServer()
        }
    }

    private suspend fun copyUriToTempFile(uri: Uri, index: Int): Pair<File, String>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
                val ext = when {
                    mimeType.contains("png") -> ".png"
                    mimeType.contains("webp") -> ".webp"
                    else -> ".jpg"
                }
                val outFile = File.createTempFile("portfolio_${portfolioId}_${index}_", ext, cacheDir)
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                outFile to mimeType
            }.getOrNull()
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
                    .mapIndexedNotNull { idx, photo ->
                        if (checked[idx] && photo.id > 0) photo.id else null
                    }
                    .toSet()
                if (idsToRemove.isNotEmpty()) {
                    lifecycleScope.launch {
                        PortfolioRepository.deletePhotos(portfolioId, idsToRemove)
                            .onSuccess {
                                Toast.makeText(
                                    this@PortfolioDetailActivity,
                                    "Выбранные фото удалены",
                                    Toast.LENGTH_SHORT
                                ).show()
                                refreshFromServer()
                            }
                            .onFailure { err ->
                                Toast.makeText(
                                    this@PortfolioDetailActivity,
                                    err.message ?: "Ошибка удаления",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showFilterThemeDialog() {
        val rawThemes = PortfolioRepository.getFilterThemeNames()
        val pinned = listOf("Все", "Без тематики").filter { it in rawThemes }
        val sortedDynamic = rawThemes
            .filterNot { it == "Все" || it == "Без тематики" }
            .sortedWith { a, b -> ruCollator.compare(a.trim(), b.trim()) }
        val themes = pinned + sortedDynamic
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

        val heightPx = (190 * resources.displayMetrics.density).toInt()
        val marginPx = (10 * resources.displayMetrics.density).toInt()

        filteredPhotos.forEach { photo ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#2E2640"))
            }
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            val caption = TextView(this).apply {
                val themeLabel = photo.theme?.let { " • $it" } ?: " • без тематики"
                text = "${photo.title}$themeLabel"
                setTextColor(Color.parseColor("#F5F3FF"))
                textSize = 13f
                gravity = Gravity.START
                setPadding(24, 12, 24, 12)
            }

            card.addView(
                iv,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heightPx)
            )
            card.addView(caption)

            val fullUrl = buildPhotoUrl(photo.url)
            card.setOnClickListener {
                if (fullUrl.isNotBlank()) {
                    openFullPhotoDialog(fullUrl, caption.text.toString(), bitmapCache[fullUrl])
                }
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = marginPx
            }
            container.addView(card, params)

            if (fullUrl.isNotBlank()) {
                bitmapCache[fullUrl]?.let { cached ->
                    iv.setImageBitmap(cached)
                    return@forEach
                }
                lifecycleScope.launch {
                    val bmp = downloadBitmap(fullUrl)
                    if (bmp != null) {
                        bitmapCache[fullUrl] = bmp
                        iv.setImageBitmap(bmp)
                    }
                }
            }
        }
    }

    private fun openFullPhotoDialog(url: String, title: String, preloaded: Bitmap?) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        var scaleFactor = 1f
        val imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val scaleDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                scaleFactor = (scaleFactor * detector.scaleFactor).coerceIn(1f, 4f)
                imageView.scaleX = scaleFactor
                imageView.scaleY = scaleFactor
                return true
            }
        })

        imageView.setOnTouchListener { v, event ->
            scaleDetector.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_UP && scaleFactor <= 1.05f) {
                v.performClick()
            }
            true
        }
        imageView.setOnClickListener {
            if (scaleFactor > 1.05f) {
                scaleFactor = 1f
                imageView.scaleX = 1f
                imageView.scaleY = 1f
            }
        }

        val closeBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(Color.parseColor("#66000000"))
            setColorFilter(Color.WHITE)
            contentDescription = "Закрыть"
            val size = (48 * resources.displayMetrics.density).toInt()
            layoutParams = FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply {
                topMargin = (16 * resources.displayMetrics.density).toInt()
                rightMargin = (16 * resources.displayMetrics.density).toInt()
            }
            setOnClickListener { dialog.dismiss() }
        }

        val titleTv = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 13f
            setBackgroundColor(Color.parseColor("#88000000"))
            val padH = (16 * resources.displayMetrics.density).toInt()
            val padV = (10 * resources.displayMetrics.density).toInt()
            setPadding(padH, padV, padH, padV)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        root.addView(imageView)
        root.addView(closeBtn)
        root.addView(titleTv)
        dialog.setContentView(root)
        dialog.show()

        if (preloaded != null) {
            imageView.setImageBitmap(preloaded)
        } else {
            lifecycleScope.launch {
                val bmp = downloadBitmap(url)
                if (bmp != null) {
                    bitmapCache[url] = bmp
                    imageView.setImageBitmap(bmp)
                }
            }
        }
    }

    private fun buildPhotoUrl(path: String): String {
        if (path.isBlank()) return ""
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val base = ApiClient.BASE_URL.removeSuffix("/")
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$base$cleanPath"
    }

    private suspend fun downloadBitmap(urlStr: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                doInput = true
            }
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
}