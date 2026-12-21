package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.PublicSeller

interface ListingRepository {

    suspend fun getCategories(): AppResult<List<ListingCategory>>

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
        sort: String = "NEWEST",
        radiusKm: Int = 2,
        cursor: String? = null
    ): AppResult<ListingPage>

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

