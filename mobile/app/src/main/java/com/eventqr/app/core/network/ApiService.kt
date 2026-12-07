package com.eventqr.app.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): SessionDto

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): SessionDto

    @GET("events")
    suspend fun events(): List<EventDto>

    @GET("events/{id}")
    suspend fun event(@Path("id") id: Long): EventDto

    @POST("events")
    suspend fun createEvent(@Body body: EventRequest): EventDto

    @PUT("events/{id}")
    suspend fun updateEvent(@Path("id") id: Long, @Body body: EventRequest): EventDto

    @POST("events/{id}/registrations")
    suspend fun register(@Path("id") eventId: Long): RegistrationDto

    @GET("events/{id}/registrations")
    suspend fun registrations(@Path("id") eventId: Long): List<AttendeeDto>

    @GET("me/registrations")
    suspend fun myRegistrations(): List<RegistrationDto>

    @GET("registrations/{id}/qr")
    suspend fun qr(@Path("id") registrationId: Long): QrDto

    @GET("registrations/{id}/certificate")
    suspend fun certificate(@Path("id") registrationId: Long): CertificateDto

    @GET("registrations/{id}/certificates")
    suspend fun certificates(@Path("id") registrationId: Long): List<CertificateDto>

    @DELETE("events/{id}")
    suspend fun deleteEvent(@Path("id") eventId: Long)

    @GET("events/{id}/staff")
    suspend fun staff(@Path("id") eventId: Long): List<StaffDto>

    @POST("events/{id}/staff")
    suspend fun addStaff(@Path("id") eventId: Long, @Body body: AddStaffRequest): StaffDto

    @DELETE("events/{id}/staff/{assignmentId}")
    suspend fun removeStaff(@Path("id") eventId: Long, @Path("assignmentId") assignmentId: Long): Response<Unit>

    @GET("events/{id}/scan-purposes")
    suspend fun purposes(@Path("id") eventId: Long): List<ScanPurposeDto>

    @POST("events/{id}/scan-purposes")
    suspend fun addPurpose(@Path("id") eventId: Long, @Body body: AddPurposeRequest): ScanPurposeDto

    @POST("events/{id}/scans")
    suspend fun scan(@Path("id") eventId: Long, @Body body: ScanRequest): ScanDto
}
