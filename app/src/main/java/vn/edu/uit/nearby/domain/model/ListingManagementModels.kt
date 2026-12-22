package vn.edu.uit.nearby.domain.model

enum class ListingCondition(val apiValue: String, val labelVi: String) {
    NEW("NEW", "Mới 100%"),
    LIKE_NEW("LIKE_NEW", "Như mới"),
    USED("USED", "Đã sử dụng"),
    WORN("WORN", "Cũ / có dấu hiệu dùng");

    companion object {
        fun fromApi(value: String?): ListingCondition =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: USED
    }
}

enum class SearchSortOption(val apiValue: String, val labelVi: String) {
    NEWEST("NEWEST", "Mới nhất"),
    NEAREST("NEAREST", "Gần nhất"),
    RELEVANT("RELEVANT", "Liên quan")
}

data class PostingEligibility(
    val canPost: Boolean,
    val gateFailures: List<String>,
    val remainingToday: Int?,
    val dailyLimit: Int?,
    val remainingOpen: Int,
    val maxOpenListings: Int
)

data class UploadedListingImage(
    val imageId: String,
    val status: String,
    val thumbnailUrl: String?,
    val rejectReason: String?
)

data class CreateListingInput(
    val areaId: String,
    val title: String,
    val description: String?,
    val condition: ListingCondition,
    val priceVnd: Long,
    val acceptOffers: Boolean,
    val meetingSpot: String?,
    val categoryId: Int,
    val latitude: Double,
    val longitude: Double,
    val imageIds: List<String>
)

data class UpdateListingInput(
    val listingId: String,
    val title: String,
    val description: String?,
    val condition: ListingCondition,
    val priceVnd: Long,
    val acceptOffers: Boolean,
    val meetingSpot: String?,
    val categoryId: Int,
    val latitude: Double,
    val longitude: Double,
    val imageIds: List<String>,
    val version: Int
)

data class OwnerListingSummary(
    val id: String,
    val status: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean,
    val version: Int,
    val nextBumpAllowedAt: String? = null
)

data class MyListingItem(
    val id: String,
    val status: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean,
    val coverThumbnailUrl: String?,
    val views: Int,
    val chats: Int,
    val favorites: Int,
    val openOffers: Int,
    val hiddenReason: String?,
    val createdAt: String,
    val version: Int
)

data class MyListingsPage(
    val countsByStatus: Map<String, Int>,
    val items: List<MyListingItem>,
    val nextCursor: String?,
    val hasMore: Boolean
)

data class FavoriteListingItem(
    val listingId: String,
    val title: String,
    val priceVnd: Long,
    val free: Boolean,
    val status: String,
    val available: Boolean,
    val coverThumbnailUrl: String?,
    val savedAt: String
)

data class FavoriteListingsPage(
    val items: List<FavoriteListingItem>,
    val nextCursor: String?,
    val hasMore: Boolean
)

data class MapListingPoint(
    val listingId: String,
    val priceVnd: Long,
    val status: String,
    val location: Coordinates
)

data class MapListingCluster(
    val listings: Int,
    val center: Coordinates
)

data class MapListingsResult(
    val points: List<MapListingPoint>,
    val clusters: List<MapListingCluster>
)

