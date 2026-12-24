package com.example.fotocours.model

data class UpdateProfileRequest(
    val surname: String,
    val nameUser: String,
    val patronomic: String?,
    val phoneNumber: String?
)