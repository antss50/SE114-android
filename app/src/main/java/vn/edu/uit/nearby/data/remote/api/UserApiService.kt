package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.GET
import vn.edu.uit.nearby.data.remote.model.ProfileResponse

interface UserApiService {

    @GET("api/v1/users/me")
    suspend fun getProfile(): ProfileResponse
}

