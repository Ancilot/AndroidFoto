package com.example.fotocours.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class PortfolioPhotoCatalogDto(
    val idFoto: Int?,
    val foto: String?,
    val topicId: Int?,
    val topicName: String?
)

data class PortfolioCatalogDto(
    val idPortfolio: Int?,
    val locationPort: Int?,
    val locationName: String?,
    val photographer: Int?,
    val namePortfolio: String?,
    val description: String?,
    val photos: List<PortfolioPhotoCatalogDto>?
)

data class PortfolioRequestDto(
    val idPortfolio: Int? = null,
    val locationPort: Int,
    val photographer: Int,
    val namePortfolio: String,
    val description: String
)

data class PortfolioResponseDto(
    val idPortfolio: Int?,
    val locationPort: Int?,
    val photographer: Int?,
    val namePortfolio: String?,
    val description: String?
)

data class PortfolioTopicDto(
    val idTopic: Int?,
    val topic: String?
)

data class FotoPortfolioResponseDto(
    val idFoto: Int?,
    val portfolio: Int?,
    val foto: String?,
    val topic: Int?
)

interface PortfolioApi {
    @GET("api/portfolios/catalog")
    suspend fun getCatalog(
        @Query("photographerId") photographerId: Int? = null,
        @Query("locationId") locationId: Int? = null
    ): Response<List<PortfolioCatalogDto>>

    @POST("api/portfolios")
    suspend fun createPortfolio(@Body body: PortfolioRequestDto): Response<PortfolioResponseDto>

    @PUT("api/portfolios/{id}")
    suspend fun updatePortfolio(
        @Path("id") id: Int,
        @Body body: PortfolioRequestDto
    ): Response<PortfolioResponseDto>

    @DELETE("api/portfolios/{id}")
    suspend fun deletePortfolio(@Path("id") id: Int): Response<Unit>

    @GET("api/portfolio-topics")
    suspend fun getTopics(): Response<List<PortfolioTopicDto>>

    @Multipart
    @POST("api/portfolio-photos/upload")
    suspend fun uploadPhoto(
        @Part("portfolioId") portfolioId: RequestBody,
        @Part("topicId") topicId: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<FotoPortfolioResponseDto>

    @DELETE("api/portfolio-photos/{id}")
    suspend fun deletePhoto(@Path("id") id: Int): Response<Unit>
}