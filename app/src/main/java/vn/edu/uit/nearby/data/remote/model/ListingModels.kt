package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryDto(
    val id: Int,
    val name: String
)

@Serializable
data class ListingPageDto(
    val items: List<ListingCardDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val radiusMeters: Int? = null,
    val radiusAdjusted: Boolean = false,
    val suggestWiderRadius: Boolean = false
)

@Serializable
data class ListingCardDto(
    val id: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean = false,
    val status: String,
    val coverThumbnailUrl: String? = null,
    val distanceMeters: Long? = null,
    val localityName: String? = null,
    val postedAt: String,
    val sellerTier: String = "STANDARD"
)

@Serializable
data class PublicPointDto(
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class ListingActionStateDto(
    val enabled: Boolean = false,
    val reason: String? = null,
    val gateFailures: List<String> = emptyList()
)

@Serializable
data class ListingActionsDto(
    val ownListing: Boolean = false,
    val chat: ListingActionStateDto? = null,
    val offer: ListingActionStateDto? = null,
    val save: ListingActionStateDto? = null,
    val report: ListingActionStateDto? = null
)

@Serializable
data class ListingDetailDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: String,
    val categoryId: Int,
    val condition: String,
    val priceVnd: Long,
    val free: Boolean = false,
    val acceptOffers: Boolean = false,
    val meetingSpot: String? = null,
    val images: List<ListingPhotoDto> = emptyList(),
    val pin: PublicPointDto? = null,
    val publicPoint: PublicPointDto? = null,
    val distanceMeters: Long? = null,
    val localityName: String? = null,
    val seller: SellerSummaryDto,
    val views: Int = 0,
    val favorites: Int = 0,
    val savedByViewer: Boolean = false,
    val postedAt: String,
    val actions: ListingActionsDto? = null,
    val hiddenReason: String? = null,
    val version: Int = 0
)

@Serializable
data class ListingPhotoDto(
    val id: String,
    val largeUrl: String = "",
    val thumbnailUrl: String = ""
)

@Serializable
data class SellerSummaryDto(
    val id: String,
    val tier: String = "STANDARD",
    val score: Double? = null
)

@Serializable
data class PublicSellerReputationDto(
    val score: Double? = null,
    val tier: String? = null,
    val reviewCount: Int = 0,
    val completedCount: Int = 0
)

@Serializable
data class PublicSellerDto(
    val id: String = "",
    val displayName: String,
    val avatarUrl: String? = null,
    val phoneVerified: Boolean = false,
    val joinedAt: String? = null,
    val deleted: Boolean = false,
    val localityName: String? = null,
    val reputation: PublicSellerReputationDto? = null
)

