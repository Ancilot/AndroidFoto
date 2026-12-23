package com.example.fotocours.model

import java.io.Serializable

data class BookingHistoryItem(
    val id: Int,
    val bookingDate: String,
    val dateTimeStart: String,
    val dateTimeFinish: String,
    val status: String, // "Забронировано", "Выполнено", "Отменено"
    val peopleCount: Int,
    val finishPriceRub: Double,
    val locationId: Int,
    val locationName: String,
    val propName: String? = null,
    val photographerFio: String,
    val clientFio: String = "Клиент студии",
    val servicesList: List<String> = emptyList()
) : Serializable