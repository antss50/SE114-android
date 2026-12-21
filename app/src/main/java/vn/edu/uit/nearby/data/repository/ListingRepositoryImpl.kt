package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ListingApiService
import vn.edu.uit.nearby.data.remote.api.UserApiService
import vn.edu.uit.nearby.data.remote.model.CategoryDto
import vn.edu.uit.nearby.data.remote.model.ListingCardDto
import vn.edu.uit.nearby.data.remote.model.ListingDetailDto
import vn.edu.uit.nearby.data.remote.model.ListingPageDto
import vn.edu.uit.nearby.data.remote.model.ListingPhotoDto
import vn.edu.uit.nearby.data.remote.model.PublicSellerDto
import vn.edu.uit.nearby.data.remote.model.SellerSummaryDto
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.ListingPhoto
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.PublicSellerReputation
import vn.edu.uit.nearby.domain.model.SellerSummary
import vn.edu.uit.nearby.domain.repository.ListingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListingRepositoryImpl @Inject constructor(
    private val listingApiService: ListingApiService,
    private val userApiService: UserApiService,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ListingRepository {

    override suspend fun getCategories(): AppResult<List<ListingCategory>> = safeCall {
        listingApiService.getCategories().map(CategoryDto::toDomain)
    }

    override suspend fun getFeed(
        latitude: Double?,
        longitude: Double?,
        rangeLevel: String,
        cursor: String?
    ): AppResult<ListingPage> = safeCall {
        listingApiService.getFeed(
            latitude = latitude,
            longitude = longitude,
            rangeLevel = rangeLevel,
            cursor = cursor
        ).toDomain()
    }

    override suspend fun searchListings(
        latitude: Double?,
        longitude: Double?,
        query: String?,
        categoryId: Int?,
        sort: String,
        radiusKm: Int,
        cursor: String?
    ): AppResult<ListingPage> = safeCall {
        listingApiService.searchListings(
            latitude = latitude,
            longitude = longitude,
            query = query,
            categoryId = categoryId,
            sort = sort,
            radiusKm = radiusKm,
            cursor = cursor
        ).toDomain()
    }

    override suspend fun getListingDetail(
        id: String,
        latitude: Double?,
        longitude: Double?
    ): AppResult<ListingDetail> = safeCall {
        listingApiService.getListingDetail(
            id = id,
            latitude = latitude,
            longitude = longitude
        ).toDomain()
    }

    override suspend fun getPublicSeller(userId: String): AppResult<PublicSeller> = safeCall {
        userApiService.getPublicProfile(userId).toDomain()
    }

    override suspend fun getUserListings(
        userId: String,
        cursor: String?,
        limit: Int
    ): AppResult<ListingPage> = safeCall {
        listingApiService.getUserListings(
            userId = userId,
            cursor = cursor,
            limit = limit
        ).toDomain()
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(ioDispatcher) {
            try {
                AppResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }
}

private fun CategoryDto.toDomain() = ListingCategory(
    id = id,
    name = name
)

private fun ListingPageDto.toDomain() = ListingPage(
    items = items.map(ListingCardDto::toDomain),
    nextCursor = nextCursor,
    hasMore = hasMore
)

private fun ListingCardDto.toDomain() = ListingCard(
    id = id,
    title = title,
    priceVnd = priceVnd,
    free = free,
    status = status,
    coverThumbnailUrl = coverThumbnailUrl,
    distanceMeters = distanceMeters,
    localityName = localityName,
    postedAt = postedAt,
    sellerTier = sellerTier
)

private fun ListingDetailDto.toDomain() = ListingDetail(
    id = id,
    title = title,
    description = description,
    status = status,
    categoryId = categoryId,
    condition = condition,
    priceVnd = priceVnd,
    free = free,
    acceptOffers = acceptOffers,
    meetingSpot = meetingSpot,
    images = images.map(ListingPhotoDto::toDomain),
    publicPoint = publicPoint?.let { Coordinates(it.latitude, it.longitude) },
    distanceMeters = distanceMeters,
    localityName = localityName,
    seller = seller.toDomain(),
    views = views,
    favorites = favorites,
    postedAt = postedAt
)

private fun ListingPhotoDto.toDomain() = ListingPhoto(
    id = id,
    largeUrl = largeUrl,
    thumbnailUrl = thumbnailUrl
)

private fun SellerSummaryDto.toDomain() = SellerSummary(
    id = id,
    tier = tier,
    score = score
)

private fun PublicSellerDto.toDomain() = PublicSeller(
    id = id,
    displayName = displayName,
    avatarUrl = avatarUrl,
    phoneVerified = phoneVerified,
    joinedAt = joinedAt,
    deleted = deleted,
    localityName = localityName,
    reputation = reputation?.let {
        PublicSellerReputation(
            score = it.score,
            tier = it.tier,
            reviewCount = it.reviewCount,
            completedCount = it.completedCount
        )
    }
)

