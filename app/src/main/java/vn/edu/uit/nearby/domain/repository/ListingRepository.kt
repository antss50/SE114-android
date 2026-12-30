package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.CreateListingInput
import vn.edu.uit.nearby.domain.model.FavoriteListingsPage
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.MapListingsResult
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.model.OwnerListingSummary
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.UpdateListingInput
import vn.edu.uit.nearby.domain.model.UploadedListingImage

interface ListingRepository {

    suspend fun getCategories(): AppResult<List<ListingCategory>>

    suspend fun getPostingEligibility(): AppResult<PostingEligibility>

    /**
     * 2-step listing image upload + async server processing poll (FL1 steps 3-5):
     * upload-url -> raw PUT -> complete (202) -> poll status until READY or REJECTED.
     */
    suspend fun uploadListingImage(
        contentType: String,
        bytes: ByteArray
    ): AppResult<UploadedListingImage>

    suspend fun createListing(
        idempotencyKey: String,
        input: CreateListingInput
    ): AppResult<OwnerListingSummary>

    suspend fun updateListing(input: UpdateListingInput): AppResult<OwnerListingSummary>

    suspend fun hideListing(listingId: String, version: Int): AppResult<OwnerListingSummary>

    suspend fun unhideListing(listingId: String, version: Int): AppResult<OwnerListingSummary>

    suspend fun markSoldOutside(
        listingId: String,
        idempotencyKey: String,
        version: Int
    ): AppResult<OwnerListingSummary>

    suspend fun bumpListing(listingId: String): AppResult<OwnerListingSummary>

    suspend fun deleteListing(listingId: String): AppResult<Unit>

    suspend fun getMyListings(
        statuses: List<String>? = null,
        cursor: String? = null,
        limit: Int = 20
    ): AppResult<MyListingsPage>

    suspend fun addFavorite(listingId: String): AppResult<Unit>

    suspend fun removeFavorite(listingId: String): AppResult<Unit>

    suspend fun getFavorites(
        cursor: String? = null,
        limit: Int = 20
    ): AppResult<FavoriteListingsPage>

    suspend fun getFeed(
        latitude: Double? = null,
        longitude: Double? = null,
        rangeLevel: String = "NEAR",
        cursor: String? = null
    ): AppResult<ListingPage>

    suspend fun searchListings(
        latitude: Double? = null,
        longitude: Double? = null,
        query: String? = null,
        categoryId: Int? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        conditions: List<String>? = null,
        freeOnly: Boolean? = null,
        includeSold: Boolean? = null,
        sort: String = "NEWEST",
        radiusKm: Int = 2,
        cursor: String? = null
    ): AppResult<ListingPage>

    suspend fun getMapListings(
        south: Double,
        west: Double,
        north: Double,
        east: Double,
        zoom: Int,
        categoryId: Int? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        freeOnly: Boolean? = null
    ): AppResult<MapListingsResult>

    suspend fun getListingDetail(
        id: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): AppResult<ListingDetail>

    suspend fun getPublicSeller(userId: String): AppResult<PublicSeller>

    suspend fun getUserListings(
        userId: String,
        cursor: String? = null,
        limit: Int = 20
    ): AppResult<ListingPage>
}


