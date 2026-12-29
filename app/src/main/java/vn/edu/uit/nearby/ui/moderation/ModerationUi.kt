package vn.edu.uit.nearby.ui.moderation

import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.model.DisputeStatus
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter

internal fun reportTargetLabel(target: String): String = when (target) {
    ReportTarget.LISTING.name -> "Tin đăng"
    ReportTarget.USER.name -> "Người dùng"
    ReportTarget.MESSAGE.name -> "Tin nhắn"
    ReportTarget.REVIEW.name -> "Đánh giá"
    else -> "Nội dung"
}

internal fun reportStatusLabel(status: String): String = when (status) {
    "OPEN" -> "Đang chờ xử lý"
    "IN_REVIEW" -> "Đang xem xét"
    "UPHELD" -> "Đã xác nhận vi phạm"
    "DISMISSED" -> "Không vi phạm"
    else -> status
}

internal fun disputeTypeLabel(type: String): String = when (type) {
    DisputeType.TRANSACTION.name -> "Khiếu nại giao dịch"
    DisputeType.REVIEW.name -> "Khiếu nại đánh giá"
    DisputeType.NO_SHOW.name -> "Phản đối báo vắng mặt"
    "PAYMENT" -> "Khiếu nại thanh toán"
    else -> "Khiếu nại"
}

internal fun disputeStatusLabel(status: String): String = when (status) {
    DisputeStatus.OPEN -> "Đang chờ xử lý"
    DisputeStatus.IN_REVIEW -> "Đang xem xét"
    DisputeStatus.RESOLVED_UPHELD -> "Khiếu nại được chấp nhận"
    DisputeStatus.RESOLVED_REJECTED -> "Khiếu nại bị bác"
    DisputeStatus.WITHDRAWN -> "Đã rút"
    else -> status
}

internal fun disputeActionLabel(action: String): String? = when (action) {
    "REFUND" -> "Hoàn tiền cho người mua qua Safe Payment"
    "SELLER_REFUND" -> "Yêu cầu người bán hoàn tiền"
    "CANCEL_TRADE" -> "Hủy giao dịch chưa thanh toán"
    "RELEASE" -> "Chuyển tiền cho người bán"
    "RESTORE_SCORE" -> "Khôi phục điểm uy tín"
    "HIDE_REVIEW" -> "Ẩn đánh giá"
    "APPLY_PENALTY" -> "Xử phạt bên vi phạm"
    else -> null
}

internal data class DisputeReason(val code: String, val label: String)

private val OTHER_REASON = DisputeReason("OTHER", "Lý do khác")

/** The server takes any code up to 30 characters; moderators read these on W07. */
internal fun disputeReasons(type: DisputeType): List<DisputeReason> = when (type) {
    DisputeType.TRANSACTION -> listOf(
        DisputeReason("NOT_AS_DESCRIBED", "Hàng không đúng mô tả"),
        DisputeReason("DEFECTIVE", "Hàng bị lỗi hoặc hỏng"),
        DisputeReason("NOT_RECEIVED", "Chưa nhận được hàng"),
        DisputeReason("NOT_PAID", "Chưa nhận được tiền"),
        DisputeReason("PARTNER_UNRESPONSIVE", "Bên kia không phản hồi")
    )
    DisputeType.REVIEW -> listOf(
        DisputeReason("UNFAIR_REVIEW", "Đánh giá sai sự thật"),
        DisputeReason("ABUSIVE_REVIEW", "Đánh giá xúc phạm, quấy rối")
    )
    DisputeType.NO_SHOW -> listOf(
        DisputeReason("WAS_PRESENT", "Tôi đã đến điểm hẹn"),
        DisputeReason("MEETING_CHANGED", "Hai bên đã đổi lịch hẹn"),
        DisputeReason("PARTNER_ABSENT", "Bên kia mới là người không đến")
    )
} + OTHER_REASON

internal fun disputeReasonLabel(code: String): String =
    DisputeType.entries.flatMap(::disputeReasons).firstOrNull { it.code == code }?.label ?: OTHER_REASON.label

internal fun sanctionTypeLabel(type: String): String = when (type) {
    "WARNING" -> "Cảnh cáo"
    "SUSPENSION" -> "Tạm khoá tài khoản"
    "PERMANENT_BAN" -> "Khoá vĩnh viễn"
    else -> "Xử phạt"
}

internal fun sanctionStatusLabel(status: String): String = when (status) {
    "ACTIVE" -> "Đang hiệu lực"
    "EXPIRED" -> "Đã hết hạn"
    "LIFTED" -> "Đã được gỡ"
    else -> status
}

internal fun appealStatusLabel(status: String): String = when (status) {
    "SUBMITTED" -> "Đã gửi kháng nghị, đang chờ xem xét"
    "IN_REVIEW" -> "Kháng nghị đang được xem xét"
    "SANCTION_UPHELD" -> "Kháng nghị không được chấp nhận"
    "SANCTION_LIFTED" -> "Kháng nghị được chấp nhận"
    else -> status
}

internal fun formatModerationError(error: DomainError): String = when (error) {
    DomainError.InvalidImage -> "Chỉ nhận ảnh JPEG, PNG hoặc WebP, tối đa 5 MB."
    DomainError.ImageInvalid -> "Ảnh không dùng được. Hãy chọn ảnh khác."
    DomainError.DisputeOpen -> "Đã có khiếu nại đang mở về việc này. Xem ở Hồ sơ, mục Khiếu nại của tôi."
    is DomainError.NotFound -> when (error.code) {
        "DISPUTE_NOT_FOUND" -> "Không tìm thấy khiếu nại này."
        "SELLER_REFUND_NOT_FOUND" -> "Không tìm thấy yêu cầu hoàn tiền."
        "SANCTION_NOT_FOUND" -> "Không tìm thấy quyết định xử phạt này."
        "IMAGE_NOT_FOUND" -> "Ảnh không còn trên máy chủ. Hãy chọn lại ảnh."
        else -> "Nội dung không còn tồn tại."
    }
    is DomainError.Conflict -> when (error.code) {
        "REPORT_DUPLICATE" -> "Bạn đã báo cáo nội dung này trong 24 giờ qua."
        "DISPUTE_WINDOW_CLOSED" -> "Đã quá hạn khiếu nại."
        "DISPUTE_STATUS_CONFLICT" -> "Khiếu nại vừa thay đổi trạng thái nên không làm được thao tác này."
        "SELLER_REFUND_STATUS_CONFLICT" -> "Yêu cầu hoàn tiền vừa thay đổi. Hãy tải lại."
        "SELLER_REFUND_ACCOUNT_REQUIRED" -> "Người mua chưa thêm tài khoản nhận tiền."
        "APPEAL_EXISTS" -> "Bạn đã kháng nghị quyết định này rồi."
        "APPEAL_WINDOW_CLOSED" -> "Đã quá hạn kháng nghị."
        "SANCTION_STATUS_CONFLICT" -> "Quyết định này không còn hiệu lực nên không cần kháng nghị."
        else -> "Thao tác bị từ chối. Hãy tải lại và thử lại."
    }
    is DomainError.Unknown -> when (error.code) {
        "SELF_REPORT_NOT_ALLOWED" -> "Bạn không thể báo cáo nội dung của chính mình."
        else -> AuthErrorFormatter.genericMessage(error)
    }
    else -> AuthErrorFormatter.genericMessage(error)
}
