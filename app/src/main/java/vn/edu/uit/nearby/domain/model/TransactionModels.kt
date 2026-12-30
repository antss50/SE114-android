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
    const val MARK_SOLD = "MARK_SOLD"
    const val DENY_SALE = "DENY_SALE"
    const val CANCEL = "CANCEL"
    const val PROPOSE_APPOINTMENT = "PROPOSE_APPOINTMENT"
    const val REPORT_PROBLEM = "REPORT_PROBLEM"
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
    val updatedAt: String,
    val paymentMethod: String = PaymentMethod.CASH,
    val paymentStatus: String = PaymentStatus.NONE
)

data class TransactionPage(
    val items: List<TransactionSummary>,
    val nextCursor: String?
)

data class MeetingPoint(val latitude: Double, val longitude: Double)

object AppointmentStatus {
    const val PROPOSED = "PROPOSED"
    const val CONFIRMED = "CONFIRMED"
    const val NO_SHOW_REPORTED = "NO_SHOW_REPORTED"
    const val NO_SHOW_CONFIRMED = "NO_SHOW_CONFIRMED"
    const val DISPUTED = "DISPUTED"
}

data class Appointment(
    val id: String,
    val proposedBy: String,
    val meetAt: String,
    val placeName: String,
    val place: MeetingPoint?,
    val note: String?,
    val status: String,
    val noShowReportedBy: String? = null,
    val contestDeadlineAt: String? = null
) {
    val isLive: Boolean get() = status == AppointmentStatus.PROPOSED || status == AppointmentStatus.CONFIRMED

    val hasNoShowReport: Boolean
        get() = status == AppointmentStatus.NO_SHOW_REPORTED ||
            status == AppointmentStatus.NO_SHOW_CONFIRMED ||
            status == AppointmentStatus.DISPUTED
}

data class TransactionDetail(
    val summary: TransactionSummary,
    val listPrice: Long,
    val note: String?,
    val saleMarkedAt: String? = null,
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

    /** The newest meeting when somebody was reported absent from it and no new one was proposed since. */
    val noShowAppointment: Appointment? get() = appointments.firstOrNull()?.takeIf { it.hasNoShowReport }

    /**
     * The meeting the partner says the caller missed, while it can still be contested. It stays open to
     * contest after a new meeting is proposed or the trade is cancelled.
     */
    val contestableNoShow: Appointment?
        get() = appointments.firstOrNull {
            it.status == AppointmentStatus.NO_SHOW_REPORTED && it.noShowReportedBy == summary.counterpartId
        }
}

/** Aggregate check-in state of both parties for one appointment. */
enum class CheckInState { WAITING, OUTSIDE_RANGE, BOTH_NEAR_MEETING, NO_MEETING_POINT, UNKNOWN;
    companion object {
        fun fromApi(value: String): CheckInState = entries.firstOrNull { it.name == value } ?: UNKNOWN
    }
}

data class CheckInProgress(val state: CheckInState, val myRecordedAt: String? = null)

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

/** The caller's own review. It can be edited with [version] while it is pending. */
data class MyReview(
    val id: String,
    val version: Long,
    val wouldTradeAgain: Boolean,
    val content: ReviewSummary
) {
    val isPending: Boolean get() = content.status == "PENDING"
}

data class ReviewContext(
    val transactionStatus: String,
    val myRole: TradeRole,
    val partnerName: String?,
    val daysLeft: Int,
    val canReview: Boolean,
    val myReview: MyReview?,
    val partnerReview: ReviewSummary?
)

data class ReviewInput(
    val stars: Int,
    val tagCodes: List<String>,
    val wouldTradeAgain: Boolean,
    val comment: String?
)
