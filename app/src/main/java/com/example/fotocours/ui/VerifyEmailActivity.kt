package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.api.VerifyEmailRequest
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.launch
import java.util.Locale

class VerifyEmailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_email)

        val flow = intent.getStringExtra("EXTRA_FLOW") ?: "register"
        val email = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        val fallbackLogin = intent.getStringExtra("EXTRA_LOGIN") ?: "user"
        val fallbackRole = intent.getStringExtra("EXTRA_ROLE") ?: "client"

        val tvCodeHint = findViewById<TextView>(R.id.tvCodeHint)
        val etCode = findViewById<EditText>(R.id.etCode)
        val btnConfirmCode = findViewById<Button>(R.id.btnConfirmCode)
        val tvTitle = findViewById<TextView>(R.id.tvVerifyTitle)

        val targetHint = if (email.isBlank()) "вашу почту" else email
        val isPasswordFlow = flow == "change_password" || flow == "reset_password"

        if (isPasswordFlow) {
            tvTitle.text = "Подтверждение смены пароля"
            tvCodeHint.text = "Для смены пароля отправили код на $targetHint"
            btnConfirmCode.text = "Подтвердить код"
        } else {
            tvTitle.text = "Подтверждение почты"
            tvCodeHint.text = "Мы отправили код на $targetHint"
            btnConfirmCode.text = "Подтвердить и войти"
        }

        btnConfirmCode.setOnClickListener {
            val code = etCode.text.toString().trim()
            if (code.length < 4) {
                Toast.makeText(this, "Введите код подтверждения", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (isPasswordFlow) {
                val surname = intent.getStringExtra("EXTRA_SURNAME") ?: ""
                val name = intent.getStringExtra("EXTRA_NAME") ?: ""
                val patronomic = intent.getStringExtra("EXTRA_PATRONOMIC") ?: ""
                val phone = intent.getStringExtra("EXTRA_PHONE") ?: ""

                val nextIntent = Intent(this, ChangePasswordActivity::class.java).apply {
                    putExtra("EXTRA_EMAIL", email)
                    putExtra("EXTRA_LOGIN", fallbackLogin)
                    putExtra("EXTRA_ROLE", fallbackRole)
                    putExtra("EXTRA_SURNAME", surname)
                    putExtra("EXTRA_NAME", name)
                    putExtra("EXTRA_PATRONOMIC", patronomic)
                    putExtra("EXTRA_PHONE", phone)
                    putExtra("EXTRA_CODE", code)
                }
                startActivity(nextIntent)
                finish()
                return@setOnClickListener
            }

            if (email.isBlank()) {
                Toast.makeText(this, "Не передан email для подтверждения", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnConfirmCode.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.confirmRegistration(
                        VerifyEmailRequest(email = email, code = code)
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val created = response.body()!!
                        val nextIntent = Intent(this@VerifyEmailActivity, MainActivity::class.java).apply {
                            putExtra("EXTRA_USER_ID", created.idUser)
                            putExtra("EXTRA_LOGIN", created.login)
                            putExtra("EXTRA_ROLE", created.role.trim().lowercase(Locale.ROOT))
                            putExtra("EXTRA_SURNAME", created.surname ?: "")
                            putExtra("EXTRA_NAME", created.nameUser ?: "")
                            putExtra("EXTRA_PATRONOMIC", created.patronomic ?: "")
                            putExtra("EXTRA_PHONE", created.phoneNumber ?: "")
                            putExtra("EXTRA_EMAIL", created.email ?: email)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(nextIntent)
                        finish()
                    } else {
                        val msg = when (response.code()) {
                            400 -> "Неверный или просроченный код"
                            409 -> "Логин, email или телефон уже заняты"
                            else -> "Ошибка подтверждения (${response.code()})"
                        }
                        Toast.makeText(this@VerifyEmailActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(
                        this@VerifyEmailActivity,
                        "Нет связи с сервером",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    btnConfirmCode.isEnabled = true
                }
            }
        }
    }
}