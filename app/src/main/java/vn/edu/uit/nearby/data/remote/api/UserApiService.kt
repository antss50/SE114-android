package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.AccountDeletionResponse
import vn.edu.uit.nearby.data.remote.model.AvatarUploadUrlRequest
import vn.edu.uit.nearby.data.remote.model.AvatarUploadUrlResponse
import vn.edu.uit.nearby.data.remote.model.BlockedUsersPageResponse
import vn.edu.uit.nearby.data.remote.model.ChangePasswordRequest
import vn.edu.uit.nearby.data.remote.model.ConfirmAvatarRequest
import vn.edu.uit.nearby.data.remote.model.ConsentItemResponse
import vn.edu.uit.nearby.data.remote.model.DeleteAccountRequest
import vn.edu.uit.nearby.data.remote.model.GrantLocationConsentRequest
import vn.edu.uit.nearby.data.remote.model.LocationConsentResponse
import vn.edu.uit.nearby.data.remote.model.ProfileResponse
import vn.edu.uit.nearby.data.remote.model.PublicSellerDto
import vn.edu.uit.nearby.data.remote.model.TradingGateResponse
import vn.edu.uit.nearby.data.remote.model.UpdateEmailRequest
import vn.edu.uit.nearby.data.remote.model.UpdateProfileRequest

interface UserApiService {

    @GET("api/v1/users/me")
    suspend fun getProfile(): ProfileResponse

    @PUT("api/v1/users/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): ProfileResponse

    @POST("api/v1/users/me/avatar/upload-url")
    suspend fun createAvatarUploadUrl(
        @Body request: AvatarUploadUrlRequest
    ): AvatarUploadUrlResponse

    @PUT("api/v1/users/me/avatar")
    suspend fun confirmAvatar(
        @Body request: ConfirmAvatarRequest
    ): ProfileResponse

    @DELETE("api/v1/users/me/avatar")
    suspend fun deleteAvatar(): Response<Unit>

    @PUT("api/v1/users/me/password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<Unit>

    @PUT("api/v1/users/me/email")
    suspend fun updateEmail(
        @Body request: UpdateEmailRequest
    ): Response<Unit>

    @POST("api/v1/users/me/email/verification")
    suspend fun resendEmailVerification(): Response<Unit>

    @GET("api/v1/users/me/location-consent")
    suspend fun getLocationConsent(): LocationConsentResponse

    @PUT("api/v1/users/me/location-consent")
    suspend fun grantLocationConsent(
        @Body request: GrantLocationConsentRequest
    ): LocationConsentResponse

    @DELETE("api/v1/users/me/location-consent")
    suspend fun withdrawLocationConsent(): Response<Unit>

    @GET("api/v1/users/me/consents")
    suspend fun getConsents(): List<ConsentItemResponse>

    @PUT("api/v1/users/me/consents/push-marketing")
    suspend fun grantPushMarketingConsent(): ConsentItemResponse

    @DELETE("api/v1/users/me/consents/push-marketing")
    suspend fun withdrawPushMarketingConsent(): Response<Unit>

    @HTTP(method = "DELETE", path = "api/v1/users/me", hasBody = true)
    suspend fun deleteAccount(
        @Body request: DeleteAccountRequest
    ): AccountDeletionResponse

    @GET("api/v1/users/{id}")
    suspend fun getPublicProfile(
        @Path("id") userId: String
    ): PublicSellerDto

    @GET("api/v1/users/me/blocks")
    suspend fun getBlockedUsers(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20
    ): BlockedUsersPageResponse

    @PUT("api/v1/users/me/blocks/{userId}")
    suspend fun blockUser(
        @Path("userId") userId: String
    ): Response<Unit>

    @DELETE("api/v1/users/me/blocks/{userId}")
    suspend fun unblockUser(
        @Path("userId") userId: String
    ): Response<Unit>

    @GET("api/v1/users/me/trading-gate")
    suspend fun getTradingGate(): TradingGateResponse
}


