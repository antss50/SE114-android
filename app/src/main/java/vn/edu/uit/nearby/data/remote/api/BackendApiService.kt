package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.Body
import retrofit2.http.POST
import vn.edu.uit.nearby.data.remote.model.CreateRendezvousRequest
import vn.edu.uit.nearby.data.remote.model.RegisterFcmTokenRequest
import vn.edu.uit.nearby.data.remote.model.RendezvousResponse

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

