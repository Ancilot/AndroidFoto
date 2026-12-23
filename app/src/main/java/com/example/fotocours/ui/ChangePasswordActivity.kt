package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R

class ChangePasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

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

            // Заглушка: позже сюда подключим PUT /api/auth/change-password
            Toast.makeText(this, "Пароль обновлён", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("EXTRA_LOGIN", intent.getStringExtra("EXTRA_LOGIN") ?: "guest")
                putExtra("EXTRA_ROLE", intent.getStringExtra("EXTRA_ROLE") ?: "client")
                putExtra("EXTRA_SURNAME", intent.getStringExtra("EXTRA_SURNAME") ?: "")
                putExtra("EXTRA_NAME", intent.getStringExtra("EXTRA_NAME") ?: "")
                putExtra("EXTRA_PATRONOMIC", intent.getStringExtra("EXTRA_PATRONOMIC") ?: "")
                putExtra("EXTRA_PHONE", intent.getStringExtra("EXTRA_PHONE") ?: "")
                putExtra("EXTRA_EMAIL", intent.getStringExtra("EXTRA_EMAIL") ?: "")
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }
    }
}