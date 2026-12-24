package com.example.fotocours.api

import retrofit2.Response
import retrofit2.http.*

data class ScheduleRequest(
    val idSh: Int? = null,
    val photographerId: Int,
    val startTime: String, // "HH:mm:ss"
    val finishTime: String, // "HH:mm:ss"
    val daySchedule: String
)

data class ScheduleResponse(
    val idSh: Int,
    val photographerId: Int,
    val startTime: String,
    val finishTime: String,
    val daySchedule: String
)

interface ScheduleApi {
    @GET("api/schedules")
    suspend fun getSchedules(
        @Query("photographerId") photographerId: Int
    ): Response<List<ScheduleResponse>>

    @POST("api/schedules")
    suspend fun createSchedule(
        @Body body: ScheduleRequest
    ): Response<ScheduleResponse>

    @PUT("api/schedules/{id}")
    suspend fun updateSchedule(
        @Path("id") id: Int,
        @Body body: ScheduleRequest
    ): Response<ScheduleResponse>

    @DELETE("api/schedules/{id}")
    suspend fun deleteSchedule(
        @Path("id") id: Int
    ): Response<Unit>
}