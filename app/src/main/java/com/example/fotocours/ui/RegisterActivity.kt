package com.example.fotocours.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fotocours.R
import com.example.fotocours.model.RegisterRequest
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.launch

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
                Toast.makeText(this, "Заполните все обязательные поля", Toast.LENGTH_SHORT).show()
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

            btnRegister.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = ApiClient.authApi.register(
                        RegisterRequest(
                            login = login,
                            password = password,
                            role = "client",
                            email = email,
                            surname = surname,
                            nameUser = name
                        )
                    )
                    if (response.isSuccessful) {
                        val infoMessage = response.body()?.message
                            ?: "Код подтверждения отправлен на почту"
                        Toast.makeText(this@RegisterActivity, infoMessage, Toast.LENGTH_SHORT).show()

                        val intent = Intent(this@RegisterActivity, VerifyEmailActivity::class.java).apply {
                            putExtra("EXTRA_FLOW", "register")
                            putExtra("EXTRA_SURNAME", surname)
                            putExtra("EXTRA_NAME", name)
                            putExtra("EXTRA_EMAIL", email)
                            putExtra("EXTRA_LOGIN", login)
                            putExtra("EXTRA_ROLE", "client")
                        }
                        startActivity(intent)
                    } else {
                        val msg = when (response.code()) {
                            409 -> "Логин, почта или телефон уже заняты"
                            400 -> "Проверьте корректность введённых данных"
                            else -> "Ошибка регистрации (${response.code()})"
                        }
                        Toast.makeText(this@RegisterActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Не удалось выполнить регистрацию",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    btnRegister.isEnabled = true
                }
            }
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }
    }
}