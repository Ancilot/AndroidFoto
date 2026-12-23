package com.example.fotocours.model

import java.io.Serializable

data class PhotographerItem(
    val id: Int,
    val fio: String,
    val status: String = "Активен"
) : Serializable

data class PropItem(
    val id: Int,
    val name: String,
    val description: String,
    val priceRub: Double,
    val photoUrlOrPlaceholder: String? = null, // может быть null
    val status: String = "Активен"
) : Serializable

data class BookingServiceOption(
    val id: Int,
    val name: String,
    val priceRub: Double
) : Serializable

data class BookingDraft(
    val locationId: Int,
    val locationName: String,
    val locationCapacity: Int,
    val locationPriceRub: Double,
    val photographerId: Int? = null,
    val peopleCount: Int = 1,
    val startIso: String = "",
    val finishIso: String = "",
    val prop: PropItem? = null, // строго 1 реквизит (соответствует booking.props)
    val serviceIds: Set<Int> = emptySet()
) : Serializable