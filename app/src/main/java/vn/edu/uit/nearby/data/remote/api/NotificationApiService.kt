package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.BadgesDto
import vn.edu.uit.nearby.data.remote.model.NotificationPageDto
import vn.edu.uit.nearby.data.remote.model.NotificationPreferencesDto
import vn.edu.uit.nearby.data.remote.model.RegisterDeviceRequest
import vn.edu.uit.nearby.data.remote.model.UpdateNotificationPreferencesRequest

interface NotificationApiService {

    @GET("api/v1/notifications")
    suspend fun getNotifications(@Query("cursor") cursor: String? = null): NotificationPageDto

    @POST("api/v1/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: String): Response<Unit>

    @POST("api/v1/notifications/read-all")
    suspend fun markAllRead(): Response<Unit>

    @GET("api/v1/users/me/badges")
    suspend fun getBadges(): BadgesDto

    @GET("api/v1/users/me/notification-preferences")
    suspend fun getPreferences(): NotificationPreferencesDto

    @PUT("api/v1/users/me/notification-preferences")
    suspend fun updatePreferences(@Body request: UpdateNotificationPreferencesRequest): NotificationPreferencesDto

    @PUT("api/v1/devices/{deviceId}")
    suspend fun registerDevice(@Path("deviceId") deviceId: String, @Body request: RegisterDeviceRequest): Response<Unit>
}
