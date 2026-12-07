package com.se114.app.data.remote.api

import com.se114.app.data.remote.model.CreateRendezvousRequest
import com.se114.app.data.remote.model.RegisterFcmTokenRequest
import com.se114.app.data.remote.model.RendezvousResponse
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Retrofit service interface aligned with app/src/main/openapi/openapi.yaml.
 */
interface BackendApiService {

    @POST("api/v1/rendezvous")
    suspend fun createRendezvous(
        @Body request: CreateRendezvousRequest
    ): RendezvousResponse

    @POST("api/v1/devices/fcm-token")
    suspend fun registerFcmToken(
        @Body request: RegisterFcmTokenRequest
    )
}

