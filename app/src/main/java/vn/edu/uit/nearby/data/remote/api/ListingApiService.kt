package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.CategoryDto
import vn.edu.uit.nearby.data.remote.model.ListingDetailDto
import vn.edu.uit.nearby.data.remote.model.ListingPageDto

interface ListingApiService {

    @GET("api/v1/categories")
    suspend fun getCategories(): List<CategoryDto>

    @GET("api/v1/feed")
    suspend fun getFeed(
        @Query("lat") latitude: Double? = null,
        @Query("lon") longitude: Double? = null,
        @Query("rangeLevel") rangeLevel: String = "NEAR",
        @Query("cursor") cursor: String? = null
    ): ListingPageDto

    @GET("api/v1/search")
    suspend fun searchListings(
        @Query("lat") latitude: Double? = null,
        @Query("lon") longitude: Double? = null,
        @Query("q") query: String? = null,
        @Query("categoryId") categoryId: Int? = null,
        @Query("sort") sort: String = "NEWEST",
        @Query("radiusKm") radiusKm: Int = 2,
        @Query("cursor") cursor: String? = null
    ): ListingPageDto

    @GET("api/v1/listings/{id}")
    suspend fun getListingDetail(
        @Path("id") id: String,
        @Query("lat") latitude: Double? = null,
        @Query("lon") longitude: Double? = null
    ): ListingDetailDto

    @GET("api/v1/users/{userId}/listings")
    suspend fun getUserListings(
        @Path("userId") userId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20
    ): ListingPageDto
}

