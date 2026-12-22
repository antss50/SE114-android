package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.CreateListingInput
import vn.edu.uit.nearby.domain.model.FavoriteListingsPage
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.MapListingsResult
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.model.OwnerListingSummary
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.SellerSummary
import vn.edu.uit.nearby.domain.model.UpdateListingInput
import vn.edu.uit.nearby.domain.model.UploadedListingImage
import vn.edu.uit.nearby.domain.repository.ListingRepository

class FakeListingRepository : ListingRepository {

    data class FeedCall(
        val latitude: Double?,
        val longitude: Double?,
        val rangeLevel: String,
        val cursor: String?
    )

    data class SearchCall(
        val latitude: Double?,
        val longitude: Double?,
        val query: String?,
        val categoryId: Int?,
        val sort: String,
        val radiusKm: Int,
        val cursor: String?
    )

    var categoriesResult: AppResult<List<ListingCategory>> = AppResult.Success(
        listOf(
            ListingCategory(1, "Đồ gia dụng"),
            ListingCategory(2, "Xe cộ")
        )
    )
    var feedResult: AppResult<ListingPage> = AppResult.Success(
        ListingPage(
            items = listOf(defaultCard("l1")),
            nextCursor = "cursor-2",
            hasMore = true
        )
    )
    var nextFeedResult: AppResult<ListingPage>? = null
    var searchResult: AppResult<ListingPage> = AppResult.Success(
        ListingPage(
            items = listOf(defaultCard("s1", "Máy pha cà phê")),
            nextCursor = null,
            hasMore = false
        )
    )
    var detailResult: AppResult<ListingDetail> = AppResult.Success(defaultDetail("l1"))
    var sellerResult: AppResult<PublicSeller> = AppResult.Success(
        PublicSeller(
            displayName = "Minh Trần",
            avatarUrl = null,
            phoneVerified = true
        )
    )

    val feedCalls = mutableListOf<FeedCall>()
    val searchCalls = mutableListOf<SearchCall>()
    var lastDetailRequest: Triple<String, Double?, Double?>? = null

    var eligibilityResult: AppResult<PostingEligibility> = AppResult.Success(
        PostingEligibility(true, emptyList(), 3, 3, 30, 30)
    )
    var uploadImageResult: AppResult<UploadedListingImage> = AppResult.Success(
        UploadedListingImage("img-1", "READY", "https://cdn/thumb.webp", null)
    )
    var createListingResult: AppResult<OwnerListingSummary> = AppResult.Success(
        OwnerListingSummary("new-1", "ACTIVE", "Tin mới", 150_000L, false, 0)
    )
    var updateListingResult: AppResult<OwnerListingSummary> = AppResult.Success(
        OwnerListingSummary("l1", "ACTIVE", "Tin đã sửa", 150_000L, false, 1)
    )
    var myListingsResult: AppResult<MyListingsPage> = AppResult.Success(
        MyListingsPage(mapOf("ACTIVE" to 1), emptyList(), null, false)
    )
    var favoritesResult: AppResult<FavoriteListingsPage> = AppResult.Success(
        FavoriteListingsPage(emptyList(), null, false)
    )
    var mapListingsResult: AppResult<MapListingsResult> = AppResult.Success(
        MapListingsResult(emptyList(), emptyList())
    )
    var favoriteToggleResult: AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun getCategories(): AppResult<List<ListingCategory>> = categoriesResult

    override suspend fun getPostingEligibility(): AppResult<PostingEligibility> = eligibilityResult

    override suspend fun uploadListingImage(
        contentType: String,
        bytes: ByteArray
    ): AppResult<UploadedListingImage> = uploadImageResult

    override suspend fun createListing(
        idempotencyKey: String,
        input: CreateListingInput
    ): AppResult<OwnerListingSummary> = createListingResult

    override suspend fun updateListing(input: UpdateListingInput): AppResult<OwnerListingSummary> =
        updateListingResult

    override suspend fun hideListing(listingId: String, version: Int): AppResult<OwnerListingSummary> =
        updateListingResult

    override suspend fun unhideListing(listingId: String, version: Int): AppResult<OwnerListingSummary> =
        updateListingResult

    override suspend fun markSoldOutside(
        listingId: String,
        idempotencyKey: String,
        version: Int
    ): AppResult<OwnerListingSummary> = updateListingResult

    override suspend fun bumpListing(listingId: String): AppResult<OwnerListingSummary> =
        updateListingResult

    override suspend fun deleteListing(listingId: String): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun getMyListings(
        statuses: List<String>?,
        cursor: String?,
        limit: Int
    ): AppResult<MyListingsPage> = myListingsResult

    override suspend fun addFavorite(listingId: String): AppResult<Unit> = favoriteToggleResult

    override suspend fun removeFavorite(listingId: String): AppResult<Unit> = favoriteToggleResult

    override suspend fun getFavorites(cursor: String?, limit: Int): AppResult<FavoriteListingsPage> =
        favoritesResult

    override suspend fun getFeed(
        latitude: Double?,
        longitude: Double?,
        rangeLevel: String,
        cursor: String?
    ): AppResult<ListingPage> {
        feedCalls += FeedCall(latitude, longitude, rangeLevel, cursor)
        return if (cursor != null && nextFeedResult != null) {
            nextFeedResult!!
        } else {
            feedResult
        }
    }

    override suspend fun searchListings(
        latitude: Double?,
        longitude: Double?,
        query: String?,
        categoryId: Int?,
        minPrice: Long?,
        maxPrice: Long?,
        conditions: List<String>?,
        freeOnly: Boolean?,
        includeSold: Boolean?,
        sort: String,
        radiusKm: Int,
        cursor: String?
    ): AppResult<ListingPage> {
        searchCalls += SearchCall(latitude, longitude, query, categoryId, sort, radiusKm, cursor)
        return searchResult
    }

    override suspend fun getMapListings(
        south: Double,
        west: Double,
        north: Double,
        east: Double,
        zoom: Int,
        categoryId: Int?,
        minPrice: Long?,
        maxPrice: Long?,
        freeOnly: Boolean?
    ): AppResult<MapListingsResult> = mapListingsResult

    override suspend fun getListingDetail(
        id: String,
        latitude: Double?,
        longitude: Double?
    ): AppResult<ListingDetail> {
        lastDetailRequest = Triple(id, latitude, longitude)
        return detailResult
    }

    override suspend fun getPublicSeller(userId: String): AppResult<PublicSeller> = sellerResult

    var userListingsResult: AppResult<ListingPage> = AppResult.Success(
        ListingPage(items = listOf(defaultCard("u1")), nextCursor = null, hasMore = false)
    )

    override suspend fun getUserListings(
        userId: String,
        cursor: String?,
        limit: Int
    ): AppResult<ListingPage> = userListingsResult

    companion object {
        fun defaultCard(id: String, title: String = "Xe đạp đường phố") = ListingCard(
            id = id,
            title = title,
            priceVnd = 1_500_000L,
            free = false,
            status = "ACTIVE",
            coverThumbnailUrl = null,
            distanceMeters = 500L,
            localityName = "Linh Trung",
            postedAt = "2026-12-21T05:00:00Z",
            sellerTier = "TRUSTED"
        )

        fun defaultDetail(id: String) = ListingDetail(
            id = id,
            title = "Xe đạp đường phố",
            description = "Còn mới, ít đi",
            status = "ACTIVE",
            categoryId = 2,
            condition = "LIKE_NEW",
            priceVnd = 1_500_000L,
            free = false,
            acceptOffers = true,
            meetingSpot = "Cổng chính ĐH CNTT",
            images = emptyList(),
            distanceMeters = 500L,
            localityName = "Linh Trung",
            seller = SellerSummary(id = "seller-1", tier = "HIGHLY_TRUSTED", score = 95.0),
            views = 12,
            favorites = 3,
            postedAt = "2026-12-21T05:00:00Z"
        )
    }
}

