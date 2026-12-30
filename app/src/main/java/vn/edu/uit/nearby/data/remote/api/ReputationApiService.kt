package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.PublicReviewPageDto
import vn.edu.uit.nearby.data.remote.model.ReputationPanelDto

interface ReputationApiService {

    @GET("api/v1/users/{userId}/reviews")
    suspend fun getUserReviews(
        @Path("userId") userId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int
    ): PublicReviewPageDto

    @GET("api/v1/users/me/reputation")
    suspend fun getMyReputation(): ReputationPanelDto
}
