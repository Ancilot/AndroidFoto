package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.api.ResetPasswordRequest
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.launch

class ChangePasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        val email = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        val code = intent.getStringExtra("EXTRA_CODE") ?: ""

        val etPassword = findViewById<EditText>(R.id.etNewPassword)
        val etRepeat = findViewById<EditText>(R.id.etNewPasswordRepeat)
        val btnSave = findViewById<Button>(R.id.btnSavePassword)

        btnSave.setOnClickListener {
            val password = etPassword.text.toString()
            val repeat = etRepeat.text.toString()

            if (password.isEmpty() || repeat.isEmpty()) {
                Toast.makeText(this, "Заполните оба поля пароля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != repeat) {
                Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (email.isBlank() || code.isBlank()) {
                Toast.makeText(this, "Не хватает email или кода подтверждения", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.resetPassword(
                        ResetPasswordRequest(
                            email = email,
                            code = code,
                            newPassword = password
                        )
                    )
                    if (response.isSuccessful) {
                        Toast.makeText(this@ChangePasswordActivity, "Пароль обновлён", Toast.LENGTH_SHORT).show()

                        val nextIntent = Intent(this@ChangePasswordActivity, MainActivity::class.java).apply {
                            putExtra("EXTRA_LOGIN", intent.getStringExtra("EXTRA_LOGIN") ?: "guest")
                            putExtra("EXTRA_ROLE", intent.getStringExtra("EXTRA_ROLE") ?: "client")
                            putExtra("EXTRA_SURNAME", intent.getStringExtra("EXTRA_SURNAME") ?: "")
                            putExtra("EXTRA_NAME", intent.getStringExtra("EXTRA_NAME") ?: "")
                            putExtra("EXTRA_PATRONOMIC", intent.getStringExtra("EXTRA_PATRONOMIC") ?: "")
                            putExtra("EXTRA_PHONE", intent.getStringExtra("EXTRA_PHONE") ?: "")
                            putExtra("EXTRA_EMAIL", email)
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(nextIntent)
                        finish()
                    } else {
                        val msg = when (response.code()) {
                            400 -> "Неверный или просроченный код"
                            404 -> "Пользователь не найден"
                            else -> "Ошибка смены пароля (${response.code()})"
                        }
                        Toast.makeText(this@ChangePasswordActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(
                        this@ChangePasswordActivity,
                        "Нет связи с сервером",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    btnSave.isEnabled = true
                }
            }
        }
    }
}