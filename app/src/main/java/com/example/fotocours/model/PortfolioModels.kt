package com.example.fotocours.model

import java.io.Serializable

data class PortfolioPhoto(
    val id: Int,
    val title: String,
    val theme: String? = null // тематика опциональна
) : Serializable

data class PortfolioItem(
    val id: Int,
    val title: String,
    val locationName: String,
    val description: String = "",
    val photos: List<PortfolioPhoto> = emptyList()
) : Serializable