package com.example.fotocours.model

data class RegisterRequest(
    val login: String,
    val password: String,
    val role: String = "client",
    val email: String,
    val surname: String,
    val nameUser: String,
    val patronomic: String? = null,
    val phoneNumber: String? = null
)