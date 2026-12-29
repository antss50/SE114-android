package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

// Moderation API (backend docs/api/moderation-api.md, endpoints 1 to 14).

@Serializable
data class ReportReasonDto(val id: Int, val code: String = "", val label: String)

@Serializable
data class CreateReportRequest(
    val targetType: String,
    val targetId: String,
    val reasonId: Int,
    val description: String? = null,
    val evidenceImageIds: List<String> = emptyList()
)

@Serializable
data class MyReportDto(
    val id: String,
    val targetType: String,
    val status: String,
    val createdAt: String,
    val handledAt: String? = null
)

@Serializable
data class CursorPageDto<T>(
    val items: List<T> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class EvidenceUploadRequest(val contentType: String, val sizeBytes: Long)

@Serializable
data class EvidenceTicketDto(val imageId: String, val uploadUrl: String, val contentType: String)

@Serializable
data class EvidenceImageDto(val imageId: String, val status: String)

@Serializable
data class OpenDisputeRequest(
    val type: String,
    val transactionId: String? = null,
    val reviewId: String? = null,
    val appointmentId: String? = null,
    val reasonCode: String,
    val description: String,
    val evidenceImageIds: List<String> = emptyList()
)

@Serializable
data class DisputeDto(
    val id: String,
    val type: String,
    val transactionId: String? = null,
    val raisedBy: String,
    val reasonCode: String = "",
    val description: String = "",
    val status: String,
    val resolutionActions: List<String> = emptyList(),
    val resolutionNote: String? = null,
    val createdAt: String,
    val resolvedAt: String? = null,
    val withdrawnAt: String? = null,
    val myEvidence: List<DisputeEvidenceDto> = emptyList(),
    val sellerRefund: SellerRefundDto? = null
)

@Serializable
data class SellerRefundDto(
    val disputeId: String,
    val status: String,
    val amount: Long,
    val role: String? = null,
    val note: String,
    val deadlineAt: String? = null,
    val proofUrls: List<String> = emptyList(),
    val method: String? = null
)

@Serializable
data class SellerRefundQrDto(val qrPayload: String, val transferMemo: String)

@Serializable
data class SellerRefundSentRequest(val method: String, val imageIds: List<String>)

@Serializable
data class SellerRefundNoteRequest(val note: String)

@Serializable
data class DisputeEvidenceDto(
    val id: String,
    val text: String? = null,
    val url: String? = null,
    val createdAt: String
)

@Serializable
data class AddEvidenceRequest(val text: String? = null, val imageIds: List<String> = emptyList())

@Serializable
data class SanctionDto(
    val id: String,
    val type: String,
    val reason: String = "",
    val status: String,
    val startsAt: String,
    val endsAt: String? = null,
    val appealDeadline: String? = null,
    val appealStatus: String? = null
)

@Serializable
data class AppealRequest(val statement: String)
