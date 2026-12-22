package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.CategoryDto
import vn.edu.uit.nearby.data.remote.model.CreateListingRequest
import vn.edu.uit.nearby.data.remote.model.FavoritePageDto
import vn.edu.uit.nearby.data.remote.model.ListingDetailDto
import vn.edu.uit.nearby.data.remote.model.ListingImageStatusDto
import vn.edu.uit.nearby.data.remote.model.ListingImageUploadUrlRequest
import vn.edu.uit.nearby.data.remote.model.ListingImageUploadUrlResponse
import vn.edu.uit.nearby.data.remote.model.ListingPageDto
import vn.edu.uit.nearby.data.remote.model.ListingVersionRequest
import vn.edu.uit.nearby.data.remote.model.MapListingsResponseDto
import vn.edu.uit.nearby.data.remote.model.MyListingsPageDto
import vn.edu.uit.nearby.data.remote.model.OwnerListingDto
import vn.edu.uit.nearby.data.remote.model.PostingEligibilityDto
import vn.edu.uit.nearby.data.remote.model.UpdateListingRequest

interface ListingApiService {

    @GET("api/v1/categories")
    suspend fun getCategories(): List<CategoryDto>

    @GET("api/v1/listings/posting-eligibility")
    suspend fun getPostingEligibility(): PostingEligibilityDto

    @POST("api/v1/listings/images/upload-url")
    suspend fun createListingImageUploadUrl(
        @Body request: ListingImageUploadUrlRequest
    ): ListingImageUploadUrlResponse

    @POST("api/v1/listings/images/{imageId}/complete")
    suspend fun completeListingImageUpload(
        @Path("imageId") imageId: String
    ): ListingImageStatusDto

    @GET("api/v1/listings/images/{imageId}")
    suspend fun getListingImageStatus(
        @Path("imageId") imageId: String
    ): ListingImageStatusDto

    @POST("api/v1/listings")
    suspend fun createListing(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateListingRequest
    ): OwnerListingDto

    @PUT("api/v1/listings/{listingId}")
    suspend fun updateListing(
        @Path("listingId") listingId: String,
        @Body request: UpdateListingRequest
    ): OwnerListingDto

    @POST("api/v1/listings/{listingId}/hide")
    suspend fun hideListing(
        @Path("listingId") listingId: String,
        @Body request: ListingVersionRequest
    ): OwnerListingDto

    @POST("api/v1/listings/{listingId}/unhide")
    suspend fun unhideListing(
        @Path("listingId") listingId: String,
        @Body request: ListingVersionRequest
    ): OwnerListingDto

    @POST("api/v1/listings/{listingId}/sold-outside")
    suspend fun markSoldOutside(
        @Path("listingId") listingId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: ListingVersionRequest
    ): OwnerListingDto

    @POST("api/v1/listings/{listingId}/bump")
    suspend fun bumpListing(
        @Path("listingId") listingId: String
    ): OwnerListingDto

    @DELETE("api/v1/listings/{listingId}")
    suspend fun deleteListing(
        @Path("listingId") listingId: String
    ): Response<Unit>

    @GET("api/v1/listings/me")
    suspend fun getMyListings(
        @Query("status") statuses: List<String>? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20
    ): MyListingsPageDto

    @PUT("api/v1/listings/{listingId}/favorite")
    suspend fun addFavorite(
        @Path("listingId") listingId: String
    ): Response<Unit>

    @DELETE("api/v1/listings/{listingId}/favorite")
    suspend fun removeFavorite(
        @Path("listingId") listingId: String
    ): Response<Unit>

    @GET("api/v1/users/me/favorites")
    suspend fun getFavorites(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20
    ): FavoritePageDto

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
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("condition") conditions: List<String>? = null,
        @Query("freeOnly") freeOnly: Boolean? = null,
        @Query("includeSold") includeSold: Boolean? = null,
        @Query("sort") sort: String = "NEWEST",
        @Query("radiusKm") radiusKm: Int = 2,
        @Query("cursor") cursor: String? = null
    ): ListingPageDto

    @GET("api/v1/map/listings")
    suspend fun getMapListings(
        @Query("south") south: Double,
        @Query("west") west: Double,
        @Query("north") north: Double,
        @Query("east") east: Double,
        @Query("zoom") zoom: Int,
        @Query("categoryId") categoryId: Int? = null,
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("freeOnly") freeOnly: Boolean? = null
    ): MapListingsResponseDto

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


