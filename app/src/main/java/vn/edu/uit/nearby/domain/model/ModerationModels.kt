package vn.edu.uit.nearby.domain.model

import java.time.Instant

data class Page<T>(val items: List<T>, val nextCursor: String?)

enum class ReportTarget { LISTING, USER, MESSAGE, REVIEW }

data class ReportReason(val id: Int, val label: String)

data class ReportInput(
    val target: ReportTarget,
    val targetId: String,
    val reasonId: Int,
    val description: String?,
    val photoIds: List<String>
)

/** The reporter only ever learns the status, never what was done to the other person. */
data class MyReport(
    val id: String,
    val target: String,
    val status: String,
    val createdAt: String,
    val handledAt: String?
)

/** What a dispute can be about in this app. The server also has PAYMENT. */
enum class DisputeType { TRANSACTION, REVIEW, NO_SHOW }

data class DisputeInput(
    val type: DisputeType,
    /** The transaction, review or appointment, depending on [type]. */
    val targetId: String,
    val reasonCode: String,
    val description: String,
    val photoIds: List<String>
)

object DisputeStatus {
    const val OPEN = "OPEN"
    const val IN_REVIEW = "IN_REVIEW"
    const val RESOLVED_UPHELD = "RESOLVED_UPHELD"
    const val RESOLVED_REJECTED = "RESOLVED_REJECTED"
    const val WITHDRAWN = "WITHDRAWN"
}

data class Dispute(
    val id: String,
    val type: String,
    val transactionId: String?,
    val raisedBy: String,
    val reasonCode: String,
    val description: String,
    val status: String,
    val resolutionActions: List<String>,
    val resolutionNote: String?,
    val createdAt: String,
    val endedAt: String?,
    val myEvidence: List<DisputeEvidence>,
    val sellerRefund: SellerRefund? = null
) {
    val acceptsEvidence: Boolean get() = status == DisputeStatus.OPEN || status == DisputeStatus.IN_REVIEW

    fun canWithdraw(userId: String?): Boolean = status == DisputeStatus.OPEN && raisedBy == userId
}

data class SellerRefund(
    val disputeId: String,
    val status: String,
    val amount: Long,
    val role: String?,
    val note: String,
    val deadlineAt: String? = null,
    val proofUrls: List<String> = emptyList(),
    val method: String? = null
) {
    val canSend: Boolean get() = role == "SELLER" && status in setOf("WAITING_ACCOUNT", "REQUESTED", "ESCALATED")
    val canShowQr: Boolean get() = canSend && status != "WAITING_ACCOUNT"
    val canRespond: Boolean get() = role == "BUYER" && status == "SENT"
    val needsReceivingAccount: Boolean get() = role == "BUYER" && status == "WAITING_ACCOUNT"
}

enum class SellerRefundMethod { CASH, BANK_TRANSFER_QR }

data class SellerRefundQr(val payload: String, val memo: String)

data class DisputeEvidence(val id: String, val text: String?, val imageUrl: String?, val createdAt: String)

data class Sanction(
    val id: String,
    val type: String,
    val reason: String,
    val status: String,
    val startsAt: String,
    val endsAt: String?,
    val appealDeadline: String?,
    /** Null until the user appeals. A sanction can be appealed once. */
    val appealStatus: String?
) {
    fun canAppeal(now: Instant): Boolean {
        val deadline = appealDeadline?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return status == "ACTIVE" && appealStatus == null && deadline != null && now.isBefore(deadline)
    }
}

/** Limits from docs/api/moderation-api.md. */
object ModerationLimits {
    const val REPORT_PHOTOS = 3
    const val DISPUTE_PHOTOS = 5
    const val REPORT_DESCRIPTION = 500
    const val DISPUTE_DESCRIPTION = 1_000
    const val APPEAL_STATEMENT = 1_000
}
