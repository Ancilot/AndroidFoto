package com.example.fotocours.api

import com.example.fotocours.model.LocationCatalogDto
import com.example.fotocours.model.TopicDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface LocationApi {

    @GET("api/locations/catalog")
    suspend fun getCatalog(
        @Query("theme") theme: String? = null,
        @Query("includeArchived") includeArchived: Boolean = false
    ): Response<List<LocationCatalogDto>>

    @GET("api/topics")
    suspend fun getTopics(): Response<List<TopicDto>>
}