package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fotocours.R

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val etSurname = findViewById<EditText>(R.id.etSurname)
        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etLogin = findViewById<EditText>(R.id.etRegLogin)
        val etPassword = findViewById<EditText>(R.id.etRegPassword)
        val etRepeat = findViewById<EditText>(R.id.etRegPasswordRepeat)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        btnRegister.setOnClickListener {
            val surname = etSurname.text.toString().trim()
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString()
            val repeat = etRepeat.text.toString()

            if (surname.isEmpty() || name.isEmpty() || email.isEmpty() ||
                login.isEmpty() || password.isEmpty() || repeat.isEmpty()
            ) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Введите корректную почту", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != repeat) {
                Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Заглушка: позже здесь будет POST /api/auth/register (отправка кода на почту)
            val intent = Intent(this, VerifyEmailActivity::class.java).apply {
                putExtra("EXTRA_SURNAME", surname)
                putExtra("EXTRA_NAME", name)
                putExtra("EXTRA_EMAIL", email)
                putExtra("EXTRA_LOGIN", login)
                putExtra("EXTRA_ROLE", "client")
            }
            startActivity(intent)
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }
    }
}