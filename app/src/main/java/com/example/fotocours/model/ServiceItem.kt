package com.example.fotocours.model

import com.example.fotocours.api.ServiceCatalogDto
import java.io.Serializable

data class ServiceItem(
    val id: Int,
    val title: String,
    val description: String,
    val priceRub: Int
) : Serializable

fun ServiceCatalogDto.toServiceItem(): ServiceItem = ServiceItem(
    id = idServices ?: 0,
    title = nameServices.orEmpty(),
    description = description.orEmpty(),
    priceRub = priceRub ?: 0
)