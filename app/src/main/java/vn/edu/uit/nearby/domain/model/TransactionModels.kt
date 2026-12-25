package vn.edu.uit.nearby.domain.model

/** Statuses of the transaction state machine (backend transaction-api.md). */
object TransactionStatus {
    const val OFFERED = "OFFERED"
    const val ACCEPTED = "ACCEPTED"
    const val COMPLETED = "COMPLETED"
    const val CANCELLED = "CANCELLED"
    const val REJECTED = "REJECTED"
    const val EXPIRED = "EXPIRED"
    const val WITHDRAWN = "WITHDRAWN"
}

/** Values of `actions` on the transaction detail. */
object TransactionAction {
    const val ACCEPT = "ACCEPT"
    const val REJECT = "REJECT"
    const val WITHDRAW = "WITHDRAW"
    const val CONFIRM_HANDOVER = "CONFIRM_HANDOVER"
    const val CONFIRM_RECEIPT = "CONFIRM_RECEIPT"
    const val CANCEL = "CANCEL"
    const val PROPOSE_APPOINTMENT = "PROPOSE_APPOINTMENT"
}

enum class TradeRole { BUYER, SELLER;
    companion object {
        fun fromApi(value: String): TradeRole = if (value == "SELLER") SELLER else BUYER
    }
}

data class TransactionSummary(
    val id: String,
    val listingId: String,
    val listingTitle: String?,
    val coverThumbnailUrl: String?,
    val role: TradeRole,
    val counterpartId: String,
    val status: String,
    val price: Long,
    val expiresAt: String?,
    val updatedAt: String
)

data class TransactionPage(
    val items: List<TransactionSummary>,
    val nextCursor: String?
)

data class MeetingPoint(val latitude: Double, val longitude: Double)

data class Appointment(
    val id: String,
    val proposedBy: String,
    val meetAt: String,
    val placeName: String,
    val place: MeetingPoint?,
    val note: String?,
    val status: String
) {
    val isLive: Boolean get() = status == "PROPOSED" || status == "CONFIRMED"
}

data class TransactionDetail(
    val summary: TransactionSummary,
    val listPrice: Long,
    val note: String?,
    val sellerConfirmedAt: String?,
    val buyerConfirmedAt: String?,
    val autoCompleteAt: String?,
    val completedAt: String?,
    val cancelReasonCode: String?,
    val onHold: Boolean,
    val version: Long,
    val appointments: List<Appointment>,
    val actions: Set<String>
) {
    /** The newest live appointment (the API lists them newest first). */
    val currentAppointment: Appointment? get() = appointments.firstOrNull { it.isLive }
}

/** Aggregate check-in state of both parties for one appointment. */
enum class CheckInState { WAITING, OUTSIDE_RANGE, BOTH_NEAR_MEETING, NO_MEETING_POINT, UNKNOWN;
    companion object {
        fun fromApi(value: String): CheckInState = entries.firstOrNull { it.name == value } ?: UNKNOWN
    }
}

data class CheckInFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val fixTimeIso: String
)

data class ReviewTag(
    val code: String,
    val label: String,
    val positive: Boolean,
    val appliesTo: String
)

data class ReviewSummary(
    val stars: Int,
    val tags: List<ReviewTag>,
    val comment: String?,
    val status: String?
)

data class ReviewContext(
    val transactionStatus: String,
    val myRole: TradeRole,
    val partnerName: String?,
    val daysLeft: Int,
    val canReview: Boolean,
    val myReview: ReviewSummary?,
    val partnerReview: ReviewSummary?
)

data class ReviewInput(
    val stars: Int,
    val tagCodes: List<String>,
    val wouldTradeAgain: Boolean,
    val comment: String?
)
