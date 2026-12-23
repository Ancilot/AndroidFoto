package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R

class VerifyEmailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_email)

        val flow = intent.getStringExtra("EXTRA_FLOW") ?: "register"
        val surname = intent.getStringExtra("EXTRA_SURNAME") ?: "Пользователь"
        val name = intent.getStringExtra("EXTRA_NAME") ?: "Новый"
        val patronomic = intent.getStringExtra("EXTRA_PATRONOMIC") ?: ""
        val phone = intent.getStringExtra("EXTRA_PHONE") ?: ""
        val email = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        val login = intent.getStringExtra("EXTRA_LOGIN") ?: "user"
        val role = intent.getStringExtra("EXTRA_ROLE") ?: "client"

        val tvCodeHint = findViewById<TextView>(R.id.tvCodeHint)
        val etCode = findViewById<EditText>(R.id.etCode)
        val btnConfirmCode = findViewById<Button>(R.id.btnConfirmCode)



        val targetHint = if (email.isBlank()) "вашу почту" else email

        val tvTitle = findViewById<TextView>(R.id.tvVerifyTitle) // добавь id в activity_verify_email.xml

        val isPasswordFlow = flow == "change_password" || flow == "reset_password"

        if (isPasswordFlow) {
            tvTitle.text = "Подтверждение смены пароля"
            tvCodeHint.text = "Для смены пароля отправили код на $targetHint (для теста: 1234)"
            btnConfirmCode.text = "Подтвердить код"
        } else {
            tvTitle.text = "Подтверждение почты"
            tvCodeHint.text = "Мы отправили код на $targetHint (для теста: 1234)"
            btnConfirmCode.text = "Подтвердить и войти"
        }

        btnConfirmCode.setOnClickListener {
            val code = etCode.text.toString().trim()
            if (code.length < 4) {
                Toast.makeText(this, "Введите код подтверждения", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (isPasswordFlow) {
                val intent = Intent(this, ChangePasswordActivity::class.java).apply {
                    putExtra("EXTRA_LOGIN", login)
                    putExtra("EXTRA_ROLE", role)
                    putExtra("EXTRA_SURNAME", surname)
                    putExtra("EXTRA_NAME", name)
                    putExtra("EXTRA_PATRONOMIC", patronomic)
                    putExtra("EXTRA_PHONE", phone)
                    putExtra("EXTRA_EMAIL", email)
                }
                startActivity(intent)
                finish()
            } else {
                val intent = Intent(this, MainActivity::class.java).apply {
                    putExtra("EXTRA_LOGIN", login)
                    putExtra("EXTRA_ROLE", role)
                    putExtra("EXTRA_SURNAME", surname)
                    putExtra("EXTRA_NAME", name)
                    putExtra("EXTRA_PATRONOMIC", patronomic)
                    putExtra("EXTRA_PHONE", phone)
                    putExtra("EXTRA_EMAIL", email)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            }

            if (flow == "change_password") {
                val intent = Intent(this, ChangePasswordActivity::class.java).apply {
                    putExtra("EXTRA_LOGIN", login)
                    putExtra("EXTRA_ROLE", role)
                    putExtra("EXTRA_SURNAME", surname)
                    putExtra("EXTRA_NAME", name)
                    putExtra("EXTRA_PATRONOMIC", patronomic)
                    putExtra("EXTRA_PHONE", phone)
                    putExtra("EXTRA_EMAIL", email)
                }
                startActivity(intent)
                finish()
            } else {
                val intent = Intent(this, MainActivity::class.java).apply {
                    putExtra("EXTRA_LOGIN", login)
                    putExtra("EXTRA_ROLE", role)
                    putExtra("EXTRA_SURNAME", surname)
                    putExtra("EXTRA_NAME", name)
                    putExtra("EXTRA_PATRONOMIC", patronomic)
                    putExtra("EXTRA_PHONE", phone)
                    putExtra("EXTRA_EMAIL", email)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            }
        }
    }
}