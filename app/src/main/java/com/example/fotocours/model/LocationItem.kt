package com.example.fotocours.model

import java.io.Serializable

data class EquipmentItem(
    val name: String,
    val quantity: Int
) : Serializable

data class LocationItem(
    val id: Int,
    val name: String,
    val description: String,
    val capacity: Int,
    val theme: String,
    val pricePerHourRub: Int,
    val status: String,
    val photos: List<String>,
    val equipment: List<EquipmentItem> = emptyList()
) : Serializable