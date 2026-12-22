package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class PostingEligibilityDto(
    val canPost: Boolean,
    val gateFailures: List<String> = emptyList(),
    val remainingToday: Int? = null,
    val dailyLimit: Int? = null,
    val remainingOpen: Int = 0,
    val maxOpenListings: Int = 30
)

@Serializable
data class ListingImageUploadUrlRequest(
    val contentType: String,
    val sizeBytes: Long
)

@Serializable
data class ListingImageUploadUrlResponse(
    val imageId: String,
    val uploadUrl: String,
    val uploadMethod: String = "PUT",
    val contentType: String,
    val expiresAt: String? = null,
    val maxSizeBytes: Long = 5_242_880L
)

@Serializable
data class ListingImageStatusDto(
    val imageId: String,
    val status: String,
    val thumbnailUrl: String? = null,
    val rejectReason: String? = null
)

@Serializable
data class CreateListingRequest(
    val areaId: String,
    val title: String,
    val description: String? = null,
    val condition: String,
    val priceVnd: Long,
    val acceptOffers: Boolean = true,
    val meetingSpot: String? = null,
    val categoryId: Int,
    val latitude: Double,
    val longitude: Double,
    val imageIds: List<String>
)

@Serializable
data class UpdateListingRequest(
    val title: String,
    val description: String? = null,
    val condition: String,
    val priceVnd: Long,
    val acceptOffers: Boolean = true,
    val meetingSpot: String? = null,
    val categoryId: Int,
    val latitude: Double,
    val longitude: Double,
    val imageIds: List<String>,
    val version: Int
)

@Serializable
data class ListingVersionRequest(
    val version: Int
)

@Serializable
data class OwnerListingDto(
    val id: String,
    val status: String,
    val categoryId: Int,
    val areaId: String? = null,
    val title: String,
    val description: String? = null,
    val condition: String,
    val priceVnd: Long,
    val free: Boolean = false,
    val acceptOffers: Boolean = true,
    val meetingSpot: String? = null,
    val pin: PublicPointDto? = null,
    val publicPoint: PublicPointDto? = null,
    val localityName: String? = null,
    val images: List<ListingPhotoDto> = emptyList(),
    val views: Int = 0,
    val favorites: Int = 0,
    val chats: Int = 0,
    val bumpCount: Int = 0,
    val hiddenReason: String? = null,
    val nextBumpAllowedAt: String? = null,
    val version: Int = 0
)

@Serializable
data class MyListingItemDto(
    val id: String,
    val status: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean = false,
    val coverThumbnailUrl: String? = null,
    val views: Int = 0,
    val chats: Int = 0,
    val favorites: Int = 0,
    val openOffers: Int = 0,
    val hiddenReason: String? = null,
    val createdAt: String,
    val version: Int = 0
)

@Serializable
data class MyListingsPageDto(
    val countsByStatus: Map<String, Int> = emptyMap(),
    val items: List<MyListingItemDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class FavoriteItemDto(
    val listingId: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean = false,
    val status: String,
    val available: Boolean = true,
    val coverThumbnailUrl: String? = null,
    val savedAt: String
)

@Serializable
data class FavoritePageDto(
    val items: List<FavoriteItemDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class MapListingPointDto(
    val listingId: String,
    val priceVnd: Long,
    val status: String,
    val location: PublicPointDto
)

@Serializable
data class MapListingClusterDto(
    val listings: Int,
    val center: PublicPointDto
)

@Serializable
data class MapListingsResponseDto(
    val points: List<MapListingPointDto> = emptyList(),
    val clusters: List<MapListingClusterDto> = emptyList()
)

