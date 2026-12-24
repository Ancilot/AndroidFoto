package com.example.fotocours.api

import com.example.fotocours.model.AuthResponse
import com.example.fotocours.model.LoginRequest
import com.example.fotocours.model.RegisterRequest
import com.example.fotocours.model.RegisterResponse
import com.example.fotocours.model.UpdateProfileRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class MessageResponse(val message: String)
data class VerifyEmailRequest(val email: String, val code: String)
data class ForgotPasswordRequest(val emailOrLogin: String)
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(
        @Header("X-Client-App") clientApp: String = "android",
        @Body body: LoginRequest
    ): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun register(
        @Body body: RegisterRequest
    ): Response<MessageResponse>

    @POST("api/auth/register/confirm")
    suspend fun confirmRegistration(
        @Body body: VerifyEmailRequest
    ): Response<RegisterResponse>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(
        @Body body: ForgotPasswordRequest
    ): Response<MessageResponse>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(
        @Body body: ResetPasswordRequest
    ): Response<MessageResponse>

    @PUT("api/users/{id}/profile")
    suspend fun updateProfile(
        @Path("id") userId: Int,
        @Body body: UpdateProfileRequest
    ): Response<RegisterResponse>
}