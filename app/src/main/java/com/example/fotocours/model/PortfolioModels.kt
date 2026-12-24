package com.example.fotocours.model

import java.io.Serializable

data class PortfolioPhoto(
    val id: Int,
    val title: String,
    val url: String = "",
    val topicId: Int? = null,
    val theme: String? = null
) : Serializable

data class PortfolioItem(
    val id: Int,
    val title: String,
    val locationId: Int = 0,
    val locationName: String,
    val photographerId: Int? = null,
    val description: String = "",
    val photos: List<PortfolioPhoto> = emptyList()
) : Serializable