package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import vn.edu.uit.nearby.data.remote.model.AreaDto
import vn.edu.uit.nearby.data.remote.model.AreaVerificationResponseDto
import vn.edu.uit.nearby.data.remote.model.RenameAreaRequest
import vn.edu.uit.nearby.data.remote.model.RenewAreaRequest
import vn.edu.uit.nearby.data.remote.model.SetActiveAreaRequest
import vn.edu.uit.nearby.data.remote.model.VerifyAreaRequest

interface AreaApiService {

    @GET("api/v1/areas/me")
    suspend fun getMyAreas(): List<AreaDto>

    @POST("api/v1/areas/verifications")
    suspend fun verifyArea(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: VerifyAreaRequest
    ): AreaVerificationResponseDto

    @POST("api/v1/areas/{areaId}/renewals")
    suspend fun renewArea(
        @Path("areaId") areaId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RenewAreaRequest
    ): AreaVerificationResponseDto

    @PATCH("api/v1/areas/{areaId}")
    suspend fun renameArea(
        @Path("areaId") areaId: String,
        @Body request: RenameAreaRequest
    ): AreaDto

    @PUT("api/v1/areas/active")
    suspend fun setActiveArea(
        @Body request: SetActiveAreaRequest
    ): AreaDto

    @DELETE("api/v1/areas/{areaId}")
    suspend fun deleteArea(
        @Path("areaId") areaId: String
    ): Response<Unit>
}

