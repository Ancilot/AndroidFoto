package com.example.fotocours.ui

import com.example.fotocours.api.ForgotPasswordRequest
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.model.LoginRequest
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.launch
import java.util.Locale

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etLogin = findViewById<EditText>(R.id.etLogin)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvGoRegister = findViewById<TextView>(R.id.tvGoRegister)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString()

            if (login.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Введите логин и пароль", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.login(
                        clientApp = "android",
                        body = LoginRequest(login = login, password = password)
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val user = response.body()!!
                        val role = user.role.trim().lowercase(Locale.ROOT)
                        if (role == "admin") {
                            Toast.makeText(
                                this@LoginActivity,
                                "Вход с ролью администратора недоступен в приложении",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@launch
                        }

                        val intent = Intent(this@LoginActivity, MainActivity::class.java).apply {
                            putExtra("EXTRA_USER_ID", user.idUser)
                            putExtra("EXTRA_LOGIN", user.login)
                            putExtra("EXTRA_ROLE", role)
                            putExtra("EXTRA_EMAIL", user.email ?: "")
                            putExtra("EXTRA_SURNAME", user.surname ?: "")
                            putExtra("EXTRA_NAME", user.nameUser ?: "")
                            putExtra("EXTRA_PATRONOMIC", user.patronomic ?: "")
                            putExtra("EXTRA_PHONE", user.phoneNumber ?: "")
                        }
                        startActivity(intent)
                    } else {
                        val msg = if (response.code() == 401) {
                            "Неверный логин или пароль"
                        } else {
                            "Ошибка входа (${response.code()})"
                        }
                        Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(
                        this@LoginActivity,
                        "Нет связи с сервером",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    btnLogin.isEnabled = true
                }
            }
        }

        tvForgotPassword.setOnClickListener {
            val input = EditText(this).apply {
                hint = "Почта или логин"
                setText(etLogin.text.toString().trim())
            }

            android.app.AlertDialog.Builder(this)
                .setTitle("Восстановление пароля")
                .setMessage("Укажите почту или логин, чтобы отправить код подтверждения")
                .setView(input)
                .setPositiveButton("Отправить код") { _, _ ->
                    val target = input.text.toString().trim()
                    if (target.isEmpty()) {
                        Toast.makeText(this, "Введите почту или логин", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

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
                                Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_SHORT).show()
                                return@launch
                            }

                            val emailExtra = if (target.contains("@")) target else ""
                            val intent = Intent(this@LoginActivity, VerifyEmailActivity::class.java).apply {
                                putExtra("EXTRA_FLOW", "reset_password")
                                putExtra("EXTRA_LOGIN", if (target.contains("@")) "" else target)
                                putExtra("EXTRA_EMAIL", emailExtra)
                                putExtra("EXTRA_ROLE", "client")
                            }
                            startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(
                                this@LoginActivity,
                                "Нет связи с сервером",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}