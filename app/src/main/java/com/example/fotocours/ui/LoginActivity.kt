package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etLogin = findViewById<EditText>(R.id.etLogin)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvGoRegister = findViewById<TextView>(R.id.tvGoRegister)

        btnLogin.setOnClickListener {
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString()

            if (login.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Введите логин и пароль", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Временная заглушка для проверки UI до подключения API:
            // Если в логине есть "photo" — имитируем роль photographer, иначе client
            val mockRole = if (login.contains("photo", ignoreCase = true)) {
                "photographer"
            } else {
                "client"
            }

            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("EXTRA_LOGIN", login)
                putExtra("EXTRA_ROLE", mockRole)
            }
            startActivity(intent)
        }
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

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

                    val isEmail = target.contains("@")
                    val intent = Intent(this, VerifyEmailActivity::class.java).apply {
                        putExtra("EXTRA_FLOW", "reset_password")
                        putExtra("EXTRA_LOGIN", if (isEmail) "user" else target)
                        putExtra("EXTRA_EMAIL", if (isEmail) target else "")
                        putExtra("EXTRA_ROLE", "client")
                    }
                    startActivity(intent)
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}