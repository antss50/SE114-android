package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

// Transaction API (backend docs/api/transaction-api.md) and review API (reputation-api.md).

@Serializable
data class CreateOfferRequest(
    val listingId: String,
    val price: Long,
    val note: String? = null
)

@Serializable
data class TransactionVersionRequest(val version: Long)

@Serializable
data class RejectOfferRequest(val version: Long, val reason: String? = null)

@Serializable
data class CancelTransactionRequest(val version: Long, val reasonCode: String, val note: String? = null)

@Serializable
data class ReserveRequest(val listingId: String, val buyerId: String)

@Serializable
data class MarkSoldRequest(val listingId: String, val buyerId: String? = null)

@Serializable
data class GeoPointDto(val latitude: Double, val longitude: Double)

@Serializable
data class MeetingRequest(
    val meetAt: String,
    val placeName: String,
    val point: GeoPointDto? = null,
    val note: String? = null
)

@Serializable
data class CheckInRequest(
    val nonce: String,
    val point: GeoPointDto,
    val accuracyMeters: Double,
    val fixTime: String
)

@Serializable
data class TransactionSummaryDto(
    val id: String,
    val listingId: String,
    val listingTitle: String? = null,
    val coverThumbnailUrl: String? = null,
    val role: String,
    val counterpartId: String,
    val status: String,
    val price: Long,
    val paymentMethod: String = "CASH",
    val paymentStatus: String = "NONE",
    val expiresAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class TransactionPageDto(
    val items: List<TransactionSummaryDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class AppointmentDto(
    val id: String,
    val proposedBy: String,
    val meetAt: String,
    val placeName: String,
    val place: GeoPointDto? = null,
    val note: String? = null,
    val status: String,
    val noShowReportedBy: String? = null,
    val contestDeadlineAt: String? = null,
    val version: Long = 0
)

@Serializable
data class TransactionDetailDto(
    val summary: TransactionSummaryDto,
    val listPrice: Long = 0,
    val note: String? = null,
    val saleMarkedAt: String? = null,
    val sellerConfirmedAt: String? = null,
    val buyerConfirmedAt: String? = null,
    val autoCompleteAt: String? = null,
    val completedAt: String? = null,
    val cancelReasonCode: String? = null,
    val onHold: Boolean = false,
    val version: Long,
    val appointments: List<AppointmentDto> = emptyList(),
    val actions: List<String> = emptyList()
)

@Serializable
data class CheckInNonceDto(val nonce: String, val expiresAt: String)

@Serializable
data class CheckInReceiptDto(val appointmentId: String, val recordedAt: String)

@Serializable
data class CheckInProgressDto(val appointmentId: String, val status: String, val myRecordedAt: String? = null)

@Serializable
data class ReviewTagDto(
    val code: String,
    val label: String,
    val polarity: String,
    val appliesTo: String
)

@Serializable
data class SubmitReviewRequest(
    val stars: Int,
    val tagCodes: List<String>,
    val wouldTradeAgain: Boolean,
    val comment: String? = null
)

@Serializable
data class EditReviewRequest(
    val stars: Int,
    val tagCodes: List<String>,
    val wouldTradeAgain: Boolean,
    val comment: String? = null,
    val version: Long
)

@Serializable
data class MyReviewDto(
    val id: String,
    val stars: Int,
    val tags: List<ReviewTagDto> = emptyList(),
    val wouldTradeAgain: Boolean = true,
    val comment: String? = null,
    val status: String,
    val publishedAt: String? = null,
    val version: Long = 0
)

@Serializable
data class PartnerReviewDto(
    val stars: Int,
    val positiveTags: List<ReviewTagDto> = emptyList(),
    val comment: String? = null,
    val publishedAt: String? = null
)

@Serializable
data class ReviewPartnerDto(val id: String, val displayName: String? = null, val avatarUrl: String? = null)

@Serializable
data class ReviewContextDto(
    val transactionStatus: String,
    val myRole: String,
    val partner: ReviewPartnerDto? = null,
    val closesAt: String? = null,
    val daysLeft: Int = 0,
    val canReview: Boolean = false,
    val myReview: MyReviewDto? = null,
    val partnerReview: PartnerReviewDto? = null
)
