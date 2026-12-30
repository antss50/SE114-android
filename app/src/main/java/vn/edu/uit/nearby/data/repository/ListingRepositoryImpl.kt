package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.Response
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ListingApiService
import vn.edu.uit.nearby.data.remote.api.UserApiService
import vn.edu.uit.nearby.data.remote.model.CategoryDto
import vn.edu.uit.nearby.data.remote.model.CreateListingRequest
import vn.edu.uit.nearby.data.remote.model.FavoriteItemDto
import vn.edu.uit.nearby.data.remote.model.ListingActionStateDto
import vn.edu.uit.nearby.data.remote.model.ListingCardDto
import vn.edu.uit.nearby.data.remote.model.ListingDetailDto
import vn.edu.uit.nearby.data.remote.model.ListingImageStatusDto
import vn.edu.uit.nearby.data.remote.model.ListingImageUploadUrlRequest
import vn.edu.uit.nearby.data.remote.model.ListingPageDto
import vn.edu.uit.nearby.data.remote.model.ListingPhotoDto
import vn.edu.uit.nearby.data.remote.model.ListingVersionRequest
import vn.edu.uit.nearby.data.remote.model.MyListingItemDto
import vn.edu.uit.nearby.data.remote.model.OwnerListingDto
import vn.edu.uit.nearby.data.remote.model.PublicSellerDto
import vn.edu.uit.nearby.data.remote.model.SellerSummaryDto
import vn.edu.uit.nearby.data.remote.model.UpdateListingRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.CreateListingInput
import vn.edu.uit.nearby.domain.model.FavoriteListingItem
import vn.edu.uit.nearby.domain.model.FavoriteListingsPage
import vn.edu.uit.nearby.domain.model.ListingActionState
import vn.edu.uit.nearby.domain.model.ListingActions
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.ListingPhoto
import vn.edu.uit.nearby.domain.model.MapListingCluster
import vn.edu.uit.nearby.domain.model.MapListingPoint
import vn.edu.uit.nearby.domain.model.MapListingsResult
import vn.edu.uit.nearby.domain.model.MyListingItem
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.model.OwnerListingSummary
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.PublicSellerReputation
import vn.edu.uit.nearby.domain.model.SellerSummary
import vn.edu.uit.nearby.domain.model.UpdateListingInput
import vn.edu.uit.nearby.domain.model.UploadedListingImage
import vn.edu.uit.nearby.domain.repository.ListingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListingRepositoryImpl @Inject constructor(
    private val listingApiService: ListingApiService,
    private val userApiService: UserApiService,
    private val presignedUploader: PresignedUploader,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ListingRepository {

    override suspend fun getCategories(): AppResult<List<ListingCategory>> = safeCall {
        listingApiService.getCategories().map(CategoryDto::toDomain)
    }

    override suspend fun getPostingEligibility(): AppResult<PostingEligibility> = safeCall {
        val dto = listingApiService.getPostingEligibility()
        PostingEligibility(
            canPost = dto.canPost,
            gateFailures = dto.gateFailures,
            remainingToday = dto.remainingToday,
            dailyLimit = dto.dailyLimit,
            remainingOpen = dto.remainingOpen,
            maxOpenListings = dto.maxOpenListings
        )
    }

    override suspend fun uploadListingImage(
        contentType: String,
        bytes: ByteArray
    ): AppResult<UploadedListingImage> = withContext(ioDispatcher) {
        val normalized = PresignedUploader.normalizeContentType(contentType)
        if (!PresignedUploader.isAllowedImage(normalized, bytes.size.toLong())) {
            return@withContext AppResult.Error(DomainError.InvalidImage)
        }
        try {
            val ticket = listingApiService.createListingImageUploadUrl(
                ListingImageUploadUrlRequest(
                    contentType = normalized,
                    sizeBytes = bytes.size.toLong()
                )
            )
            when (
                val putResult = presignedUploader.uploadBytes(
                    uploadUrl = ticket.uploadUrl,
                    bytes = bytes,
                    requiredHeaders = mapOf("Content-Type" to ticket.contentType)
                )
            ) {
                is AppResult.Error -> return@withContext putResult
                is AppResult.Success -> Unit
            }

            // Trigger backend async validation (magic bytes, EXIF strip, 320/1080 WebP) and poll until settled.
            var statusDto = listingApiService.completeListingImageUpload(ticket.imageId)
            var attempts = 0
            while (statusDto.status == "UPLOADING" && attempts < MAX_IMAGE_POLL_ATTEMPTS) {
                delay(IMAGE_POLL_INTERVAL_MS)
                statusDto = listingApiService.getListingImageStatus(ticket.imageId)
                attempts++
            }
            AppResult.Success(statusDto.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(errorMapper.map(t))
        }
    }

    override suspend fun createListing(
        idempotencyKey: String,
        input: CreateListingInput
    ): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.createListing(
            idempotencyKey = idempotencyKey,
            request = CreateListingRequest(
                areaId = input.areaId,
                title = input.title.trim(),
                description = input.description?.trim()?.takeIf { it.isNotBlank() },
                condition = input.condition.apiValue,
                priceVnd = input.priceVnd,
                acceptOffers = input.acceptOffers,
                meetingSpot = input.meetingSpot?.trim()?.takeIf { it.isNotBlank() },
                categoryId = input.categoryId,
                latitude = input.latitude,
                longitude = input.longitude,
                imageIds = input.imageIds
            )
        ).toSummary()
    }

    override suspend fun updateListing(input: UpdateListingInput): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.updateListing(
            listingId = input.listingId,
            request = UpdateListingRequest(
                title = input.title.trim(),
                description = input.description?.trim()?.takeIf { it.isNotBlank() },
                condition = input.condition.apiValue,
                priceVnd = input.priceVnd,
                acceptOffers = input.acceptOffers,
                meetingSpot = input.meetingSpot?.trim()?.takeIf { it.isNotBlank() },
                categoryId = input.categoryId,
                latitude = input.latitude,
                longitude = input.longitude,
                imageIds = input.imageIds,
                version = input.version
            )
        ).toSummary()
    }

    override suspend fun hideListing(listingId: String, version: Int): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.hideListing(listingId, ListingVersionRequest(version)).toSummary()
    }

    override suspend fun unhideListing(listingId: String, version: Int): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.unhideListing(listingId, ListingVersionRequest(version)).toSummary()
    }

    override suspend fun markSoldOutside(
        listingId: String,
        idempotencyKey: String,
        version: Int
    ): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.markSoldOutside(
            listingId = listingId,
            idempotencyKey = idempotencyKey,
            request = ListingVersionRequest(version)
        ).toSummary()
    }

    override suspend fun bumpListing(listingId: String): AppResult<OwnerListingSummary> = safeCall {
        listingApiService.bumpListing(listingId).toSummary()
    }

    override suspend fun deleteListing(listingId: String): AppResult<Unit> = safeUnitCall {
        listingApiService.deleteListing(listingId)
    }

    override suspend fun getMyListings(
        statuses: List<String>?,
        cursor: String?,
        limit: Int
    ): AppResult<MyListingsPage> = safeCall {
        val dto = listingApiService.getMyListings(statuses = statuses, cursor = cursor, limit = limit)
        MyListingsPage(
            countsByStatus = dto.countsByStatus,
            items = dto.items.map(MyListingItemDto::toDomain),
            nextCursor = dto.nextCursor,
            hasMore = dto.hasMore
        )
    }

    override suspend fun addFavorite(listingId: String): AppResult<Unit> = safeUnitCall {
        listingApiService.addFavorite(listingId)
    }

    override suspend fun removeFavorite(listingId: String): AppResult<Unit> = safeUnitCall {
        listingApiService.removeFavorite(listingId)
    }

    override suspend fun getFavorites(cursor: String?, limit: Int): AppResult<FavoriteListingsPage> = safeCall {
        val dto = listingApiService.getFavorites(cursor = cursor, limit = limit)
        FavoriteListingsPage(
            items = dto.items.map(FavoriteItemDto::toDomain),
            nextCursor = dto.nextCursor,
            hasMore = dto.hasMore
        )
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
        minPrice: Long?,
        maxPrice: Long?,
        conditions: List<String>?,
        freeOnly: Boolean?,
        includeSold: Boolean?,
        sort: String,
        radiusKm: Int,
        cursor: String?
    ): AppResult<ListingPage> = safeCall {
        listingApiService.searchListings(
            latitude = latitude,
            longitude = longitude,
            query = query,
            categoryId = categoryId,
            minPrice = minPrice,
            maxPrice = maxPrice,
            conditions = conditions?.takeIf { it.isNotEmpty() },
            freeOnly = freeOnly,
            includeSold = includeSold,
            sort = sort,
            radiusKm = radiusKm,
            cursor = cursor
        ).toDomain()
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
    ): AppResult<MapListingsResult> = safeCall {
        val dto = listingApiService.getMapListings(
            south = south,
            west = west,
            north = north,
            east = east,
            zoom = zoom,
            categoryId = categoryId,
            minPrice = minPrice,
            maxPrice = maxPrice,
            freeOnly = freeOnly
        )
        MapListingsResult(
            points = dto.points.map {
                MapListingPoint(
                    listingId = it.listingId,
                    priceVnd = it.priceVnd,
                    status = it.status,
                    location = Coordinates(it.location.latitude, it.location.longitude)
                )
            },
            clusters = dto.clusters.map {
                MapListingCluster(
                    listings = it.listings,
                    center = Coordinates(it.center.latitude, it.center.longitude)
                )
            }
        )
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

    private suspend inline fun safeUnitCall(
        crossinline block: suspend () -> Response<Unit>
    ): AppResult<Unit> = withContext(ioDispatcher) {
        try {
            val response = block()
            if (response.isSuccessful) {
                AppResult.Success(Unit)
            } else {
                AppResult.Error(
                    errorMapper.mapHttpError(
                        statusCode = response.code(),
                        rawBody = response.errorBody()?.string(),
                        retryAfterHeader = response.headers()["Retry-After"],
                        fallbackMessage = response.message()
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(errorMapper.map(t))
        }
    }

    companion object {
        private const val MAX_IMAGE_POLL_ATTEMPTS = 15
        private const val IMAGE_POLL_INTERVAL_MS = 1_200L
    }
}

private fun CategoryDto.toDomain() = ListingCategory(id = id, name = name)

private fun ListingImageStatusDto.toDomain() = UploadedListingImage(
    imageId = imageId,
    status = status,
    thumbnailUrl = thumbnailUrl,
    rejectReason = rejectReason
)

private fun OwnerListingDto.toSummary() = OwnerListingSummary(
    id = id,
    status = status,
    title = title,
    priceVnd = priceVnd,
    free = free,
    version = version,
    nextBumpAllowedAt = nextBumpAllowedAt
)

private fun MyListingItemDto.toDomain() = MyListingItem(
    id = id,
    status = status,
    title = title,
    priceVnd = priceVnd,
    free = free,
    coverThumbnailUrl = coverThumbnailUrl,
    views = views,
    chats = chats,
    favorites = favorites,
    openOffers = openOffers,
    hiddenReason = hiddenReason,
    createdAt = createdAt,
    version = version
)

private fun FavoriteItemDto.toDomain() = FavoriteListingItem(
    listingId = listingId,
    title = title,
    priceVnd = priceVnd,
    free = free,
    status = status,
    available = available,
    coverThumbnailUrl = coverThumbnailUrl,
    savedAt = savedAt
)

private fun ListingPageDto.toDomain() = ListingPage(
    items = items.map(ListingCardDto::toDomain),
    nextCursor = nextCursor,
    hasMore = hasMore,
    radiusMeters = radiusMeters,
    radiusAdjusted = radiusAdjusted,
    suggestWiderRadius = suggestWiderRadius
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

private fun ListingActionStateDto.toDomain() = ListingActionState(
    enabled = enabled,
    reason = reason,
    gateFailures = gateFailures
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
    pin = pin?.let { Coordinates(it.latitude, it.longitude) },
    publicPoint = publicPoint?.let { Coordinates(it.latitude, it.longitude) },
    distanceMeters = distanceMeters,
    localityName = localityName,
    seller = seller.toDomain(),
    views = views,
    favorites = favorites,
    savedByViewer = savedByViewer,
    postedAt = postedAt,
    actions = actions?.let {
        ListingActions(
            ownListing = it.ownListing,
            chat = it.chat?.toDomain(),
            offer = it.offer?.toDomain(),
            save = it.save?.toDomain(),
            report = it.report?.toDomain()
        )
    },
    hiddenReason = hiddenReason,
    version = version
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
