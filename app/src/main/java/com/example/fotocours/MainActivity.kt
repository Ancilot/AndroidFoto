package com.example.fotocours.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.api.ForgotPasswordRequest
import com.example.fotocours.api.ScheduleRequest
import com.example.fotocours.api.ScheduleResponse
import com.example.fotocours.model.BookingHistoryItem
import com.example.fotocours.model.LocationItem
import com.example.fotocours.model.ScheduleItem
import com.example.fotocours.model.UpdateProfileRequest
import com.example.fotocours.model.toLocationItem
import com.example.fotocours.model.toServiceItem
import com.example.fotocours.network.ApiClient
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var profileViewContainer: View
    private lateinit var profileEditContainer: View
    private lateinit var portfolioToolbarContainer: View
    private lateinit var scheduleToolbarContainer: View
    private lateinit var rvLocations: RecyclerView
    private lateinit var tvSectionTitle: TextView
    private lateinit var btnFilterTheme: MaterialButton
    private lateinit var btnFilterPortfolioLocation: MaterialButton
    private lateinit var btnAddPortfolio: MaterialButton
    private lateinit var btnAddSchedule: MaterialButton
    private lateinit var catalogAdapter: CatalogAdapter
    private lateinit var serviceAdapter: ServiceAdapter
    private lateinit var portfolioAdapter: PortfolioAdapter
    private lateinit var scheduleAdapter: ScheduleAdapter
    private lateinit var historyAdapter: BookingHistoryAdapter
    private lateinit var photographerOrdersAdapter: BookingHistoryAdapter

    private val roleMenuButtons = mutableListOf<Pair<String, MaterialButton>>()
    private var activeSectionKey: String = "profile"

    private var catalogCache: List<LocationItem> = emptyList()
    private var selectedTheme: String = "Все"
    private val allThemes = listOf("Все")
    private var topicOptions: List<String> = allThemes

    private var selectedPortfolioLocationId: Int? = null
    private var selectedPortfolioLocationLabel: String = "Все"
    private var portfolioLocations: List<PortfolioRepository.LocationOption> = emptyList()

    private var userId: Int = -1
    private var login: String = ""
    private var role: String = "client"
    private var email: String = ""
    private var surname: String = ""
    private var name: String = ""
    private var patronomic: String = ""
    private var phone: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        readIntentData(intent)
        if (rejectAdminIfNeeded()) return

        setContentView(R.layout.activity_main)

        val tvUserLogin = findViewById<TextView>(R.id.tvUserLogin)
        val tvUserRole = findViewById<TextView>(R.id.tvUserRole)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val roleMenuContainer = findViewById<LinearLayout>(R.id.roleMenuContainer)

        profileViewContainer = findViewById(R.id.profileViewContainer)
        profileEditContainer = findViewById(R.id.profileEditContainer)
        portfolioToolbarContainer = findViewById(R.id.portfolioToolbarContainer)
        scheduleToolbarContainer = findViewById(R.id.scheduleToolbarContainer)
        tvSectionTitle = findViewById(R.id.tvSectionTitle)
        btnFilterTheme = findViewById(R.id.btnFilterTheme)
        btnFilterPortfolioLocation = findViewById(R.id.btnFilterPortfolioLocation)
        btnAddPortfolio = findViewById(R.id.btnAddPortfolio)
        btnAddSchedule = findViewById(R.id.btnAddSchedule)
        rvLocations = findViewById(R.id.rvLocations)

        tvUserLogin.text = "Профиль: $login"
        tvUserRole.text = "Роль: $role"
        renderProfileFields()

        catalogAdapter = CatalogAdapter(emptyList()) { location ->
            val detailIntent = Intent(this, LocationDetailActivity::class.java).apply {
                putExtra("EXTRA_LOCATION", location)
                putExtra("EXTRA_CLIENT_ID", userId)
            }
            startActivity(detailIntent)
        }

        serviceAdapter = ServiceAdapter(emptyList()) { service ->
            Toast.makeText(
                this,
                "Услуга: ${service.title} (${service.priceRub} ₽)",
                Toast.LENGTH_SHORT
            ).show()
        }

        portfolioAdapter = PortfolioAdapter(emptyList()) { portfolio ->
            val effectivePhotogId = portfolio.photographerId?.takeIf { it > 0 } ?: userId
            val detailIntent = Intent(this, PortfolioDetailActivity::class.java).apply {
                putExtra("EXTRA_PORTFOLIO_ID", portfolio.id)
                putExtra("EXTRA_PHOTOGRAPHER_ID", effectivePhotogId)
            }
            startActivity(detailIntent)
        }

        scheduleAdapter = ScheduleAdapter(
            items = ScheduleRepository.getAll(),
            onEdit = { item -> showEditScheduleTimeDialog(item) },
            onDelete = { item -> confirmDeleteSchedule(item) }
        )

        historyAdapter = BookingHistoryAdapter(
            items = emptyList(),
            showCancelButton = true,
            showClientInsteadOfPhotographer = false,
            onCancelClick = { item -> confirmCancelBooking(item) }
        )

        photographerOrdersAdapter = BookingHistoryAdapter(
            items = emptyList(),
            showCancelButton = false,
            showClientInsteadOfPhotographer = true
        )

        rvLocations.layoutManager = LinearLayoutManager(this)
        rvLocations.adapter = catalogAdapter

        btnFilterTheme.setOnClickListener { showThemeFilterDialog() }
        btnFilterPortfolioLocation.setOnClickListener { showPortfolioLocationFilterDialog() }
        btnAddPortfolio.setOnClickListener {
            if (!hasValidPhotographerId()) return@setOnClickListener
            startActivity(Intent(this, PortfolioFormActivity::class.java).apply {
                putExtra("EXTRA_PHOTOGRAPHER_ID", userId)
            })
        }
        btnAddSchedule.setOnClickListener { showAddScheduleDialog() }

        setupProfileActions()
        buildRoleMenu(roleMenuContainer, role)
        showProfileView()

        btnLogout.setOnClickListener {
            PortfolioRepository.clearCache()
            ApiClient.clearSession()
            val logoutIntent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(logoutIntent)
        }
    }

    override fun onResume() {
        super.onResume()
        when (activeSectionKey) {
            "locations" -> loadCatalogFromServer()
            "services" -> loadServicesFromServer()
            "portfolio" -> loadPortfoliosFromServer(photographerId = userId.takeIf { it > 0 })
            "schedule" -> loadSchedulesFromServer()
            "history" -> loadHistoryFromServer()
            "bookings" -> loadPhotographerOrdersFromServer()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val previousUserId = userId
        readIntentData(intent)
        if (rejectAdminIfNeeded()) return
        if (previousUserId != userId) {
            selectedPortfolioLocationId = null
            selectedPortfolioLocationLabel = "Все"
            portfolioLocations = emptyList()
            PortfolioRepository.clearCache()
        }
        findViewById<TextView>(R.id.tvUserLogin).text = "Профиль: $login"
        findViewById<TextView>(R.id.tvUserRole).text = "Роль: $role"
        renderProfileFields()
        buildRoleMenu(findViewById(R.id.roleMenuContainer), role)
        showProfileView()
    }

    private fun rejectAdminIfNeeded(): Boolean {
        if (role != "admin") return false

        Toast.makeText(
            this,
            "Неверный логин или пароль",
            Toast.LENGTH_LONG
        ).show()

        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
        return true
    }

    private fun readIntentData(src: Intent) {
        val extraId = src.getIntExtra("EXTRA_USER_ID", -1)
        if (extraId > 0) userId = extraId

        src.getStringExtra("EXTRA_LOGIN")?.let { if (it.isNotBlank()) login = it }
        src.getStringExtra("EXTRA_ROLE")?.let { if (it.isNotBlank()) role = it.trim().lowercase() }
        src.getStringExtra("EXTRA_EMAIL")?.let { if (it.isNotBlank()) email = it }
        src.getStringExtra("EXTRA_SURNAME")?.let { surname = it }
        src.getStringExtra("EXTRA_NAME")?.let { name = it }
        src.getStringExtra("EXTRA_PATRONOMIC")?.let { patronomic = it }
        src.getStringExtra("EXTRA_PHONE")?.let { phone = it }
    }

    private fun renderProfileFields() {
        findViewById<TextView>(R.id.tvProfileEmail).text = "Почта: ${email.ifBlank { "-" }}"
        findViewById<TextView>(R.id.tvProfileSurname).text = "Фамилия: ${surname.ifBlank { "-" }}"
        findViewById<TextView>(R.id.tvProfileName).text = "Имя: ${name.ifBlank { "-" }}"
        findViewById<TextView>(R.id.tvProfilePatronymic).text = "Отчество: ${patronomic.ifBlank { "-" }}"
        findViewById<TextView>(R.id.tvProfilePhone).text = "Телефон: ${phone.ifBlank { "-" }}"
    }

    private fun setupProfileActions() {
        val btnEdit = findViewById<Button>(R.id.btnEditProfile)
        val btnChangePassword = findViewById<Button>(R.id.btnChangePassword)
        val btnSave = findViewById<Button>(R.id.btnSaveProfile)
        val btnCancel = findViewById<Button>(R.id.btnCancelEdit)

        val etSurname = findViewById<EditText>(R.id.etEditSurname)
        val etName = findViewById<EditText>(R.id.etEditName)
        val etPatronymic = findViewById<EditText>(R.id.etEditPatronymic)
        val etPhone = findViewById<EditText>(R.id.etEditPhone)

        val nameRegex = Regex("^[\\p{L} -]+$")
        val phoneRegex = Regex("^(\\+[0-9]{11}|[0-9]{11})$")

        btnEdit.setOnClickListener {
            etSurname.setText(surname)
            etName.setText(name)
            etPatronymic.setText(patronomic)
            etPhone.setText(phone)
            etSurname.error = null
            etName.error = null
            etPatronymic.error = null
            etPhone.error = null
            showProfileEdit()
        }

        btnCancel.setOnClickListener {
            showProfileView()
        }

        btnSave.setOnClickListener {
            val newSurname = etSurname.text.toString().trim()
            val newName = etName.text.toString().trim()
            val newPatronymic = etPatronymic.text.toString().trim()
            val newPhone = etPhone.text.toString().trim()

            if (newSurname.isEmpty()) {
                etSurname.error = "Фамилия не может быть пустой"
                Toast.makeText(this, "Фамилия не может быть пустой", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!nameRegex.matches(newSurname)) {
                etSurname.error = "Только буквы, пробел и дефис"
                Toast.makeText(this, "Фамилия может содержать только буквы, пробел и дефис", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newName.isEmpty()) {
                etName.error = "Имя не может быть пустым"
                Toast.makeText(this, "Имя не может быть пустым", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!nameRegex.matches(newName)) {
                etName.error = "Только буквы, пробел и дефис"
                Toast.makeText(this, "Имя может содержать только буквы, пробел и дефис", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPatronymic.isNotEmpty() && !nameRegex.matches(newPatronymic)) {
                etPatronymic.error = "Только буквы, пробел и дефис"
                Toast.makeText(this, "Отчество может содержать только буквы, пробел и дефис", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPhone.isNotEmpty() && !phoneRegex.matches(newPhone)) {
                etPhone.error = "Формат: +79990001122 или 79990001122"
                Toast.makeText(this, "Некорректный формат номера телефона", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (userId <= 0) {
                Toast.makeText(this, "Не найден ID пользователя", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.updateProfile(
                        userId = userId,
                        body = UpdateProfileRequest(
                            surname = newSurname,
                            nameUser = newName,
                            patronomic = newPatronymic.ifBlank { null },
                            phoneNumber = newPhone.ifBlank { null }
                        )
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val updated = response.body()!!
                        userId = updated.idUser ?: userId
                        login = updated.login ?: login
                        role = updated.role ?: role
                        email = updated.email ?: email
                        surname = updated.surname ?: newSurname
                        name = updated.nameUser ?: newName
                        patronomic = updated.patronomic ?: ""
                        phone = updated.phoneNumber ?: ""

                        findViewById<TextView>(R.id.tvUserLogin).text = "Профиль: $login"
                        findViewById<TextView>(R.id.tvUserRole).text = "Роль: $role"
                        renderProfileFields()
                        showProfileView()
                        Toast.makeText(this@MainActivity, "Профиль обновлён", Toast.LENGTH_SHORT).show()
                    } else {
                        val msg = when (response.code()) {
                            400 -> "Проверьте корректность данных"
                            404 -> "Пользователь не найден"
                            409 -> "Номер телефона уже используется"
                            503 -> "Сервис временно недоступен"
                            else -> "Ошибка сохранения (${response.code()})"
                        }
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
                } finally {
                    btnSave.isEnabled = true
                }
            }
        }

        btnChangePassword.setOnClickListener {
            val target = email.ifBlank { login }
            if (target.isBlank() || target == "guest") {
                Toast.makeText(this, "Не удалось определить почту или логин", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnChangePassword.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.forgotPassword(
                        ForgotPasswordRequest(emailOrLogin = target)
                    )
                    if (!response.isSuccessful) {
                        val msg = when (response.code()) {
                            404 -> "Пользователь не найден"
                            400 -> "Укажите корректный email или логин"
                            else -> "Не удалось отправить код (${response.code()})"
                        }
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    val intent = Intent(this@MainActivity, VerifyEmailActivity::class.java).apply {
                        putExtra("EXTRA_FLOW", "change_password")
                        putExtra("EXTRA_USER_ID", userId)
                        putExtra("EXTRA_LOGIN", login)
                        putExtra("EXTRA_ROLE", role)
                        putExtra("EXTRA_EMAIL", email)
                        putExtra("EXTRA_SURNAME", surname)
                        putExtra("EXTRA_NAME", name)
                        putExtra("EXTRA_PATRONOMIC", patronomic)
                        putExtra("EXTRA_PHONE", phone)
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(
                        this@MainActivity,
                        "Нет связи с сервером",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    btnChangePassword.isEnabled = true
                }
            }
        }
    }

    private fun buildRoleMenu(container: LinearLayout, role: String) {
        container.removeAllViews()
        roleMenuButtons.clear()

        val buttons = when (role) {
            "photographer" -> listOf(
                "Профиль" to "profile",
                "Расписание" to "schedule",
                "Заказы" to "bookings",
                "Портфолио" to "portfolio"
            )
            else -> listOf(
                "Профиль" to "profile",
                "Каталог" to "locations",
                "История" to "history",
                "Услуги" to "services"
            )
        }

        val spacingPx = (8 * resources.displayMetrics.density).toInt()
        buttons.forEachIndexed { index, (title, key) ->
            val btn = MaterialButton(this).apply {
                text = title
                cornerRadius = (10 * resources.displayMetrics.density).toInt()
                setOnClickListener { openSection(key, title) }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (index > 0) params.marginStart = spacingPx
            container.addView(btn, params)
            roleMenuButtons.add(key to btn)
        }
        updateRoleMenuStyles()
    }

    private fun updateRoleMenuStyles() {
        val activeBg = ColorStateList.valueOf(0xFF9333EA.toInt())
        val inactiveBg = ColorStateList.valueOf(0xFF732880.toInt())
        val activeStroke = ColorStateList.valueOf(0xFFBCB0D4.toInt())
        val inactiveStroke = ColorStateList.valueOf(0xFF904C7B.toInt())
        val strokePx = (1 * resources.displayMetrics.density).toInt()

        roleMenuButtons.forEach { (key, btn) ->
            val isActive = key == activeSectionKey
            btn.backgroundTintList = if (isActive) activeBg else inactiveBg
            btn.setTextColor(0xFFFFFFFF.toInt())
            btn.strokeWidth = if (isActive) 2 * strokePx else strokePx
            btn.strokeColor = if (isActive) activeStroke else inactiveStroke
        }
    }

    private fun showProfileView() {
        activeSectionKey = "profile"
        updateRoleMenuStyles()
        btnFilterTheme.visibility = View.GONE
        portfolioToolbarContainer.visibility = View.GONE
        scheduleToolbarContainer.visibility = View.GONE
        tvSectionTitle.text = "Личные данные"
        profileViewContainer.visibility = View.VISIBLE
        profileEditContainer.visibility = View.GONE
        rvLocations.visibility = View.GONE
    }

    private fun showProfileEdit() {
        activeSectionKey = "profile"
        updateRoleMenuStyles()
        btnFilterTheme.visibility = View.GONE
        portfolioToolbarContainer.visibility = View.GONE
        scheduleToolbarContainer.visibility = View.GONE
        tvSectionTitle.text = "Редактирование профиля"
        profileViewContainer.visibility = View.GONE
        profileEditContainer.visibility = View.VISIBLE
        rvLocations.visibility = View.GONE
    }

    private fun openSection(key: String, title: String) {
        when (key) {
            "profile" -> showProfileView()
            "locations" -> {
                activeSectionKey = "locations"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.VISIBLE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.GONE
                tvSectionTitle.text = title
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = catalogAdapter
                applyCatalogFilter()
                loadCatalogFromServer()
                loadTopicsFromServer()
            }
            "services" -> {
                activeSectionKey = "services"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.GONE
                tvSectionTitle.text = "Наши услуги"
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = serviceAdapter
                serviceAdapter.submitList(emptyList())
                loadServicesFromServer()
            }
            "history" -> {
                activeSectionKey = "history"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.GONE
                tvSectionTitle.text = "История бронирований"
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = historyAdapter
                historyAdapter.submitList(BookingRepository.getHistory())
                loadHistoryFromServer()
            }
            "bookings" -> {
                activeSectionKey = "bookings"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.GONE
                tvSectionTitle.text = "Заказы"
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = photographerOrdersAdapter
                photographerOrdersAdapter.submitList(BookingRepository.getPhotographerOrders())
                loadPhotographerOrdersFromServer()
            }
            "portfolio" -> {
                activeSectionKey = "portfolio"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.VISIBLE
                scheduleToolbarContainer.visibility = View.GONE
                tvSectionTitle.text = "Моё портфолио"
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = portfolioAdapter
                btnFilterPortfolioLocation.text =
                    if (selectedPortfolioLocationId == null) "Локация" else selectedPortfolioLocationLabel
                applyPortfolioFilter()
                loadPortfoliosFromServer(photographerId = userId.takeIf { it > 0 })
            }
            "schedule" -> {
                activeSectionKey = "schedule"
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.VISIBLE
                tvSectionTitle.text = "Моё расписание"
                profileViewContainer.visibility = View.GONE
                profileEditContainer.visibility = View.GONE
                rvLocations.visibility = View.VISIBLE
                rvLocations.adapter = scheduleAdapter
                scheduleAdapter.submitList(ScheduleRepository.getAll())
                loadSchedulesFromServer()
            }
            else -> {
                activeSectionKey = key
                updateRoleMenuStyles()
                btnFilterTheme.visibility = View.GONE
                portfolioToolbarContainer.visibility = View.GONE
                scheduleToolbarContainer.visibility = View.GONE
                Toast.makeText(this, "Раздел недоступен: $title", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadHistoryFromServer() {
        if (userId <= 0) {
            historyAdapter.submitList(emptyList())
            Toast.makeText(this, "Не удалось определить профиль клиента", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            BookingRepository.refreshHistory(userId)
                .onSuccess { list -> historyAdapter.submitList(list) }
                .onFailure { err ->
                    historyAdapter.submitList(BookingRepository.getHistory())
                    Toast.makeText(
                        this@MainActivity,
                        err.message ?: "Не удалось загрузить историю бронирований",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun loadPhotographerOrdersFromServer() {
        if (!hasValidPhotographerId()) return

        lifecycleScope.launch {
            BookingRepository.refreshPhotographerOrders(
                photographerId = userId,
                dayRu = null,
                includeCancelled = true
            )
                .onSuccess { list -> photographerOrdersAdapter.submitList(list) }
                .onFailure { err ->
                    photographerOrdersAdapter.submitList(BookingRepository.getPhotographerOrders())
                    Toast.makeText(
                        this@MainActivity,
                        err.message ?: "Не удалось загрузить заказы",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun confirmCancelBooking(item: BookingHistoryItem) {
        if (item.status != "Забронировано") {
            Toast.makeText(
                this,
                "Отменить можно только бронирование со статусом «Забронировано»",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("Отменить бронирование?")
            .setMessage("${item.locationName}\n${item.dateTimeStart} — ${item.dateTimeFinish}")
            .setPositiveButton("Отменить бронь") { _, _ ->
                lifecycleScope.launch {
                    BookingRepository.cancelBookingOnServer(
                        bookingId = item.id,
                        clientId = userId.takeIf { it > 0 }
                    ).onSuccess { res ->
                        if (res.cancelled) {
                            historyAdapter.submitList(BookingRepository.getHistory())
                            Toast.makeText(
                                this@MainActivity,
                                "Бронирование отменено",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "Не удалось отменить бронирование",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }.onFailure { err ->
                        Toast.makeText(
                            this@MainActivity,
                            err.message ?: "Ошибка отмены бронирования",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Назад", null)
            .show()
    }

    private fun loadServicesFromServer() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.serviceCatalogApi.getCatalog(includeArchived = false)
                if (response.isSuccessful && response.body() != null) {
                    val mapped = response.body()!!.map { it.toServiceItem() }
                    serviceAdapter.submitList(mapped)
                } else {
                    val msg = when (response.code()) {
                        404 -> "Каталог услуг не найден"
                        else -> "Не удалось загрузить услуги (${response.code()})"
                    }
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadCatalogFromServer() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.locationApi.getCatalog(includeArchived = false)
                if (response.isSuccessful && response.body() != null) {
                    catalogCache = response.body()!!.map { it.toLocationItem() }
                    applyCatalogFilter()
                } else {
                    val msg = when (response.code()) {
                        404 -> "Каталог локаций не найден"
                        else -> "Не удалось загрузить локации (${response.code()})"
                    }
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    applyCatalogFilter()
                }
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
                applyCatalogFilter()
            }
        }
    }

    private fun loadTopicsFromServer() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.locationApi.getTopics()
                if (response.isSuccessful && response.body() != null) {
                    val serverTopics = response.body()!!
                        .mapNotNull { it.topic?.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .filterNot { it.equals("Все", ignoreCase = true) }

                    topicOptions = listOf("Все") + serverTopics

                    if (selectedTheme != "Все" &&
                        topicOptions.none { it.equals(selectedTheme, ignoreCase = true) }
                    ) {
                        selectedTheme = "Все"
                        btnFilterTheme.text = "Фильтр"
                        applyCatalogFilter()
                    }
                }
            } catch (_: Exception) {
                // При сетевой ошибке оставляем текущий topicOptions
            }
        }
    }

    private fun showThemeFilterDialog() {
        val options = topicOptions.ifEmpty { listOf("Все") }
        val checkedIndex = options.indexOfFirst { it.equals(selectedTheme, ignoreCase = true) }
            .coerceAtLeast(0)
        android.app.AlertDialog.Builder(this)
            .setTitle("Фильтр по тематике")
            .setSingleChoiceItems(options.toTypedArray(), checkedIndex) { dialog, which ->
                selectedTheme = options[which]
                btnFilterTheme.text = if (selectedTheme == "Все") "Фильтр" else selectedTheme
                applyCatalogFilter()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun applyCatalogFilter() {
        val filtered = if (selectedTheme == "Все") {
            catalogCache
        } else {
            catalogCache.filter { it.theme.equals(selectedTheme, ignoreCase = true) }
        }
        catalogAdapter.submitList(filtered)
    }

    private fun loadPortfoliosFromServer(photographerId: Int?) {
        lifecycleScope.launch {
            portfolioLocations = PortfolioRepository.loadLocationsFromServer()
                .getOrElse { PortfolioRepository.getLocations() }

            val result = PortfolioRepository.loadFromServer(
                photographerId = photographerId,
                locationId = selectedPortfolioLocationId
            )
            result.onFailure { err ->
                Toast.makeText(
                    this@MainActivity,
                    err.message ?: "Не удалось загрузить портфолио",
                    Toast.LENGTH_SHORT
                ).show()
            }
            applyPortfolioFilter()
        }
    }

    private fun showPortfolioLocationFilterDialog() {
        val options = listOf(PortfolioRepository.LocationOption(-1, "Все")) + portfolioLocations
        val labels = options.map { it.name }.toTypedArray()
        val checkedIndex = options.indexOfFirst {
            if (selectedPortfolioLocationId == null) it.id == -1 else it.id == selectedPortfolioLocationId
        }.coerceAtLeast(0)

        android.app.AlertDialog.Builder(this)
            .setTitle("Фильтр по локации")
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                val chosen = options[which]
                if (chosen.id == -1) {
                    selectedPortfolioLocationId = null
                    selectedPortfolioLocationLabel = "Все"
                    btnFilterPortfolioLocation.text = "Локация"
                } else {
                    selectedPortfolioLocationId = chosen.id
                    selectedPortfolioLocationLabel = chosen.name
                    btnFilterPortfolioLocation.text = chosen.name
                }
                dialog.dismiss()
                loadPortfoliosFromServer(photographerId = userId.takeIf { it > 0 })
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun applyPortfolioFilter() {
        val all = PortfolioRepository.getAll()
        val filtered = all.filter { item ->
            val matchPhotog = userId <= 0 || item.photographerId == userId
            val matchLoc = selectedPortfolioLocationId == null || item.locationId == selectedPortfolioLocationId
            matchPhotog && matchLoc
        }
        portfolioAdapter.submitList(filtered)
    }

    private fun hasValidPhotographerId(): Boolean {
        if (userId > 0) return true
        Log.w("MainActivity", "Missing photographer userId ($userId) for operation")
        Toast.makeText(
            this,
            "Не удалось определить профиль фотографа. Войдите заново",
            Toast.LENGTH_SHORT
        ).show()
        return false
    }

    private fun mapScheduleResponse(res: ScheduleResponse): ScheduleItem {
        return ScheduleItem(
            id = res.idSh,
            photographerId = res.photographerId,
            dayOfWeek = res.daySchedule,
            startTime = res.startTime.take(5),
            finishTime = res.finishTime.take(5)
        )
    }

    private fun loadSchedulesFromServer() {
        if (!hasValidPhotographerId()) return

        lifecycleScope.launch {
            try {
                val response = ApiClient.scheduleApi.getSchedules(userId)
                if (response.isSuccessful && response.body() != null) {
                    val mapped = response.body()!!.map(::mapScheduleResponse)
                    ScheduleRepository.replaceAll(mapped)
                    scheduleAdapter.submitList(ScheduleRepository.getAll())
                } else {
                    val msg = when (response.code()) {
                        404 -> "Расписание не найдено"
                        else -> "Не удалось загрузить расписание (${response.code()})"
                    }
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddScheduleDialog() {
        if (!hasValidPhotographerId()) return

        val availableDays = ScheduleRepository.getAvailableDays()
        if (availableDays.isEmpty()) {
            Toast.makeText(
                this,
                "Все дни недели уже добавлены в расписание",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val daysArray = availableDays.toTypedArray()
        var selectedDayIndex = 0

        android.app.AlertDialog.Builder(this)
            .setTitle("Выберите день недели")
            .setSingleChoiceItems(daysArray, 0) { _, which -> selectedDayIndex = which }
            .setPositiveButton("Далее") { _, _ ->
                val day = daysArray[selectedDayIndex]
                pickTime("Время начала ($day)", "10:00") { startTime ->
                    pickTime("Время окончания ($day)", "18:00") { finishTime ->
                        if (!ScheduleRepository.isValidTimeRange(startTime, finishTime)) {
                            Toast.makeText(
                                this,
                                "Время начала должно быть меньше времени окончания",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@pickTime
                        }

                        lifecycleScope.launch {
                            try {
                                val response = ApiClient.scheduleApi.createSchedule(
                                    ScheduleRequest(
                                        photographerId = userId,
                                        startTime = "$startTime:00",
                                        finishTime = "$finishTime:00",
                                        daySchedule = day
                                    )
                                )
                                if (response.isSuccessful && response.body() != null) {
                                    ScheduleRepository.upsert(mapScheduleResponse(response.body()!!))
                                    scheduleAdapter.submitList(ScheduleRepository.getAll())
                                    Toast.makeText(
                                        this@MainActivity,
                                        "День добавлен в расписание",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    val msg = when (response.code()) {
                                        409 -> "Расписание на этот день уже существует"
                                        400 -> "Проверьте корректность времени"
                                        404 -> "Профиль фотографа не найден"
                                        else -> "Ошибка добавления (${response.code()})"
                                    }
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            } catch (_: Exception) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Нет связи с сервером",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showEditScheduleTimeDialog(item: ScheduleItem) {
        pickTime("Новое начало (${item.dayOfWeek})", item.startTime) { startTime ->
            pickTime("Новое окончание (${item.dayOfWeek})", item.finishTime) { finishTime ->
                if (!ScheduleRepository.isValidTimeRange(startTime, finishTime)) {
                    Toast.makeText(
                        this,
                        "Время начала должно быть меньше времени окончания",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@pickTime
                }

                lifecycleScope.launch {
                    try {
                        val response = ApiClient.scheduleApi.updateSchedule(
                            id = item.id,
                            body = ScheduleRequest(
                                idSh = item.id,
                                photographerId = item.photographerId,
                                startTime = "$startTime:00",
                                finishTime = "$finishTime:00",
                                daySchedule = item.dayOfWeek
                            )
                        )
                        if (response.isSuccessful && response.body() != null) {
                            ScheduleRepository.upsert(mapScheduleResponse(response.body()!!))
                            scheduleAdapter.submitList(ScheduleRepository.getAll())
                            Toast.makeText(this@MainActivity, "Время обновлено", Toast.LENGTH_SHORT).show()
                        } else {
                            val msg = when (response.code()) {
                                409 -> "Расписание на этот день уже существует"
                                400 -> "Проверьте корректность времени"
                                404 -> "Запись расписания не найдена"
                                else -> "Ошибка обновления (${response.code()})"
                            }
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun confirmDeleteSchedule(item: ScheduleItem) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Удалить расписание?")
            .setMessage("${item.dayOfWeek}: ${item.startTime} — ${item.finishTime}")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val response = ApiClient.scheduleApi.deleteSchedule(item.id)
                        if (response.isSuccessful) {
                            ScheduleRepository.delete(item.id)
                            scheduleAdapter.submitList(ScheduleRepository.getAll())
                            Toast.makeText(this@MainActivity, "День удалён", Toast.LENGTH_SHORT).show()
                        } else {
                            val msg = when (response.code()) {
                                404 -> "Запись расписания не найдена"
                                else -> "Ошибка удаления (${response.code()})"
                            }
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun pickTime(
        title: String,
        initialHhMm: String,
        onPicked: (String) -> Unit
    ) {
        val parts = initialHhMm.split(":")
        val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 10
        val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        android.app.TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                val formatted = String.format(java.util.Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
                onPicked(formatted)
            },
            initHour,
            initMinute,
            true
        ).apply {
            setTitle(title)
        }.show()
    }
}