package vn.edu.uit.nearby.domain.usecase.listing

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.CreateListingInput
import vn.edu.uit.nearby.domain.model.FavoriteListingsPage
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.MapListingsResult
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.model.OwnerListingSummary
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.model.UpdateListingInput
import vn.edu.uit.nearby.domain.model.UploadedListingImage
import vn.edu.uit.nearby.domain.repository.ListingRepository
import javax.inject.Inject

class GetPostingEligibilityUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(): AppResult<PostingEligibility> = repository.getPostingEligibility()
}

class GetCategoriesUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(): AppResult<List<ListingCategory>> = repository.getCategories()
}

class UploadListingImageUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(contentType: String, bytes: ByteArray): AppResult<UploadedListingImage> =
        repository.uploadListingImage(contentType, bytes)
}

class CreateListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(
        idempotencyKey: String,
        input: CreateListingInput
    ): AppResult<OwnerListingSummary> = repository.createListing(idempotencyKey, input)
}

class UpdateListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(input: UpdateListingInput): AppResult<OwnerListingSummary> =
        repository.updateListing(input)
}

class GetMyListingsUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(
        statuses: List<String>? = null,
        cursor: String? = null,
        limit: Int = 20
    ): AppResult<MyListingsPage> = repository.getMyListings(statuses, cursor, limit)
}

class HideListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listingId: String, version: Int): AppResult<OwnerListingSummary> =
        repository.hideListing(listingId, version)
}

class UnhideListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listingId: String, version: Int): AppResult<OwnerListingSummary> =
        repository.unhideListing(listingId, version)
}

class MarkSoldOutsideUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(
        listingId: String,
        idempotencyKey: String,
        version: Int
    ): AppResult<OwnerListingSummary> = repository.markSoldOutside(listingId, idempotencyKey, version)
}

class BumpListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listingId: String): AppResult<OwnerListingSummary> =
        repository.bumpListing(listingId)
}

class DeleteListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listingId: String): AppResult<Unit> =
        repository.deleteListing(listingId)
}

class ToggleFavoriteListingUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(listingId: String, currentlySaved: Boolean): AppResult<Unit> =
        if (currentlySaved) repository.removeFavorite(listingId) else repository.addFavorite(listingId)
}

class GetFavoritesUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(cursor: String? = null, limit: Int = 20): AppResult<FavoriteListingsPage> =
        repository.getFavorites(cursor, limit)
}

class GetMapListingsUseCase @Inject constructor(
    private val repository: ListingRepository
) {
    suspend operator fun invoke(
        south: Double,
        west: Double,
        north: Double,
        east: Double,
        zoom: Int,
        categoryId: Int? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        freeOnly: Boolean? = null
    ): AppResult<MapListingsResult> = repository.getMapListings(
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
}

