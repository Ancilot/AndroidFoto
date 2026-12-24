package com.example.fotocours.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

data class ServiceCatalogDto(
    val idServices: Int?,
    val nameServices: String?,
    val description: String?,
    val status: String?,
    val priceRub: Int?
)

interface ServiceCatalogApi {
    @GET("api/services/catalog")
    suspend fun getCatalog(
        @Query("includeArchived") includeArchived: Boolean = false
    ): Response<List<ServiceCatalogDto>>
}