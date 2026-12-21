package vn.edu.uit.nearby.domain.model

data class ListingCategory(
    val id: Int,
    val name: String
)

data class ListingPage(
    val items: List<ListingCard>,
    val nextCursor: String?,
    val hasMore: Boolean
)

data class ListingCard(
    val id: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean,
    val status: String,
    val coverThumbnailUrl: String?,
    val distanceMeters: Long?,
    val localityName: String?,
    val postedAt: String,
    val sellerTier: String
)

data class ListingDetail(
    val id: String,
    val title: String,
    val description: String?,
    val status: String,
    val categoryId: Int,
    val condition: String,
    val priceVnd: Long,
    val free: Boolean,
    val acceptOffers: Boolean,
    val meetingSpot: String?,
    val images: List<ListingPhoto>,
    val publicPoint: Coordinates? = null,
    val distanceMeters: Long?,
    val localityName: String?,
    val seller: SellerSummary,
    val views: Int,
    val favorites: Int,
    val postedAt: String
)

data class ListingPhoto(
    val id: String,
    val largeUrl: String,
    val thumbnailUrl: String
)

data class SellerSummary(
    val id: String,
    val tier: String,
    val score: Double?
)

data class PublicSellerReputation(
    val score: Double?,
    val tier: String?,
    val reviewCount: Int,
    val completedCount: Int
)

data class PublicSeller(
    val id: String = "",
    val displayName: String,
    val avatarUrl: String?,
    val phoneVerified: Boolean,
    val joinedAt: String? = null,
    val deleted: Boolean = false,
    val localityName: String? = null,
    val reputation: PublicSellerReputation? = null
)

