package com.example.fotocours.model

import java.io.Serializable

data class LocationEquipmentSummaryDto(
    val name: String?,
    val quantity: Int?
) : Serializable

data class LocationCatalogDto(
    val idLocation: Int?,
    val nameLocation: String?,
    val description: String?,
    val capacity: Int?,
    val topicId: Int?,
    val themeName: String?,
    val pricePerHour: Double?,
    val status: String?,
    val photos: List<String>? = emptyList(),
    val equipment: List<LocationEquipmentSummaryDto>? = emptyList()
)

data class TopicDto(
    val idTopic: Int?,
    val topic: String?
)

fun LocationCatalogDto.toLocationItem(): LocationItem {
    val mappedEquipment = equipment
        .orEmpty()
        .mapNotNull { eq ->
            val eqName = eq.name?.trim().orEmpty()
            val eqQty = eq.quantity ?: 0
            if (eqName.isBlank() || eqQty <= 0) null else EquipmentItem(eqName, eqQty)
        }

    return LocationItem(
        id = idLocation ?: -1,
        name = nameLocation?.ifBlank { "Без названия" } ?: "Без названия",
        description = description.orEmpty(),
        capacity = capacity ?: 0,
        theme = themeName?.ifBlank { "Без тематики" } ?: "Без тематики",
        pricePerHourRub = (pricePerHour ?: 0.0).toInt(),
        status = status?.ifBlank { "Активна" } ?: "Активна",
        photos = photos.orEmpty().filter { it.isNotBlank() },
        equipment = mappedEquipment
    )
}