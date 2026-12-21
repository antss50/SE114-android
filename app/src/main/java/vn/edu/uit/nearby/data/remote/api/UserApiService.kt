package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Path
import vn.edu.uit.nearby.data.remote.model.ProfileResponse
import vn.edu.uit.nearby.data.remote.model.PublicSellerDto

interface UserApiService {

    @GET("api/v1/users/me")
    suspend fun getProfile(): ProfileResponse

    @GET("api/v1/users/{id}")
    suspend fun getPublicProfile(
        @Path("id") userId: String
    ): PublicSellerDto
}

