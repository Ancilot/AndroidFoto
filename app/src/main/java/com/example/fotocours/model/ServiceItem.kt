package com.example.fotocours.model

import java.io.Serializable

data class ServiceItem(
    val id: Int,
    val title: String,
    val description: String,
    val priceRub: Int,
    val durationMinutes: Int
) : Serializable