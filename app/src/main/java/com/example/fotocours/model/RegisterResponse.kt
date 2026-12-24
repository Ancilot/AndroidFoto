package com.example.fotocours.model

data class RegisterResponse(
    val idUser: Int,
    val login: String,
    val role: String,
    val email: String? = null,
    val surname: String? = null,
    val nameUser: String? = null,
    val patronomic: String? = null,
    val phoneNumber: String? = null
)