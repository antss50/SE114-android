package vn.edu.uit.nearby.ui.transaction

import androidx.compose.ui.graphics.Color
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.AppointmentStatus
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import java.time.Duration
import java.time.Instant

data class StatusLabel(val text: String, val background: Color, val content: Color)

fun transactionStatusLabel(status: String): StatusLabel = when (status) {
    TransactionStatus.OFFERED -> StatusLabel("Đang chờ trả lời", NearbyColors.WarmAmberBg, NearbyColors.AmberTextDark)
    TransactionStatus.ACCEPTED -> StatusLabel("Đã chấp nhận", NearbyColors.TonalGreenBg, NearbyColors.DeepPine)
    TransactionStatus.COMPLETED -> StatusLabel("Hoàn tất", NearbyColors.DeepPine, NearbyColors.PureWhite)
    TransactionStatus.REJECTED -> StatusLabel("Bị từ chối", NearbyColors.ErrorContainer, NearbyColors.BrickRed)
    TransactionStatus.WITHDRAWN -> StatusLabel("Đã rút đề nghị", NearbyColors.SurfaceContainer, NearbyColors.MutedSlate)
    TransactionStatus.EXPIRED -> StatusLabel("Hết hạn", NearbyColors.SurfaceContainer, NearbyColors.MutedSlate)
    TransactionStatus.CANCELLED -> StatusLabel("Đã hủy", NearbyColors.ErrorContainer, NearbyColors.BrickRed)
    else -> StatusLabel(status, NearbyColors.SurfaceContainer, NearbyColors.MutedSlate)
}

fun appointmentStatusLabel(status: String): String = when (status) {
    "PROPOSED" -> "Chờ xác nhận"
    "CONFIRMED" -> "Đã chốt"
    "DECLINED" -> "Bị từ chối"
    "SUPERSEDED" -> "Đã thay bằng lịch mới"
    "CANCELLED" -> "Đã hủy"
    "NO_SHOW_REPORTED" -> "Có báo vắng mặt"
    "NO_SHOW_CONFIRMED" -> "Đã xác nhận vắng mặt"
    "DISPUTED" -> "Đang khiếu nại vắng mặt"
    "DONE" -> "Đã gặp"
    else -> status
}

/** Backend default of appointment.noshow_grace_minutes; the server has the final say. */
private val NO_SHOW_GRACE: Duration = Duration.ofMinutes(30)

fun canReportNoShow(detail: TransactionDetail, now: Instant): Boolean {
    val meeting = detail.currentAppointment ?: return false
    if (meeting.status != AppointmentStatus.CONFIRMED || detail.onHold) return false
    val meetAt = runCatching { Instant.parse(meeting.meetAt) }.getOrNull() ?: return false
    return !now.isBefore(meetAt.plus(NO_SHOW_GRACE))
}

const val REVIEW_PUBLICATION_RULE = "Đánh giá sẽ hiển thị khi bên kia cũng đánh giá hoặc sau 3 ngày."

fun checkInStateText(state: CheckInState): String = when (state) {
    CheckInState.WAITING -> "Đang chờ: chưa đủ hai bên check-in gần điểm hẹn"
    CheckInState.OUTSIDE_RANGE -> "Có người check-in ở xa điểm hẹn hơn 100 m"
    CheckInState.BOTH_NEAR_MEETING -> "Cả hai bên đã check-in gần điểm hẹn"
    CheckInState.NO_MEETING_POINT -> "Lịch hẹn chưa có tọa độ điểm hẹn nên không so được vị trí"
    CheckInState.UNKNOWN -> "Chưa rõ trạng thái check-in"
}

/** Largest GPS accuracy the backend accepts for a check-in (CheckInCommand, 0 < x <= 100). */
const val MAX_CHECK_IN_ACCURACY_METERS = 100.0

/** Why a fix cannot be sent, or null when it can (W09-B: no fix, weak GPS). */
fun checkInFixProblem(accuracyMeters: Double?): String? = when {
    accuracyMeters == null -> "Không lấy được vị trí. Bật GPS, ra chỗ thoáng rồi thử lại."
    accuracyMeters <= 0.0 || accuracyMeters > MAX_CHECK_IN_ACCURACY_METERS ->
        "GPS yếu (sai số khoảng ${accuracyMeters.toInt()} m, cần dưới 100 m). Ra chỗ thoáng rồi thử lại."
    else -> null
}

/** Backend StarRating.allows: good tags from 3 stars up, bad tags up to 3 stars. */
fun tagFitsStars(positive: Boolean, stars: Int): Boolean = if (positive) stars >= 3 else stars <= 3

fun formatVnd(price: Long): String = formatListingPrice(price, free = price <= 0L)

fun formatTime(iso: String?): String = iso?.let(TimeFormatter::formatDateTime) ?: "—"

fun formatReviewError(error: DomainError): String = when {
    error is DomainError.ConcurrentModification -> "Đánh giá vừa được sửa ở máy khác. Đã tải lại, hãy sửa lại."
    error is DomainError.Conflict && error.code == "INVALID_REVIEW_STATE" ->
        "Đánh giá đã được công bố nên không sửa được nữa."
    error is DomainError.NotFound && error.code == "REVIEW_NOT_FOUND" -> "Không tìm thấy đánh giá này."
    else -> formatTransactionError(error)
}

fun formatTransactionError(error: DomainError): String = when (error) {
    DomainError.Network -> "Không kết nối được Nearby. Kiểm tra mạng rồi thử lại."
    is DomainError.OfferAlreadyOpen -> "Bạn đã có một đề nghị đang mở cho tin này."
    is DomainError.InvalidOfferPrice -> error.listPrice?.let {
        "Giá đề nghị không hợp lệ. Tin này không nhận trả giá, giá là ${formatVnd(it)}."
    } ?: "Giá đề nghị không hợp lệ."
    DomainError.ListingAlreadyReserved -> "Tin đã được giữ cho người mua khác."
    is DomainError.InvalidListingState -> "Trạng thái tin đăng không cho phép thao tác này."
    DomainError.ContactNotAllowed -> "Không thể giao dịch với người dùng này."
    DomainError.OutOfRange -> "Tin nằm ngoài khu vực giao dịch của bạn."
    is DomainError.TradingGateFailed -> "Tài khoản chưa đủ điều kiện giao dịch: xác minh số điện thoại và khu vực, bật chia sẻ vị trí."
    DomainError.LocationConsentRequired -> "Bạn cần đồng ý chia sẻ vị trí chính xác trong Cài đặt trước khi check-in."
    is DomainError.CheckInWindowClosed -> buildString {
        append("Chưa tới giờ check-in hoặc đã quá giờ.")
        if (error.opensAt != null && error.closesAt != null) {
            append(" Check-in mở từ ${formatTime(error.opensAt)} đến ${formatTime(error.closesAt)}.")
        }
    }
    DomainError.CheckInFixStale -> "Vị trí vừa đo đã cũ. Bấm thử lại để đo vị trí mới."
    DomainError.CheckInNonceInvalid -> "Phiên check-in đã hết hạn. Bấm thử lại."
    is DomainError.ReviewWindowClosed -> "Đã quá 14 ngày, không thể đánh giá giao dịch này."
    is DomainError.ReviewExists -> "Bạn đã đánh giá giao dịch này rồi."
    DomainError.DisputeOpen -> "Giao dịch đang có khiếu nại nên tạm dừng."
    is DomainError.ConcurrentModification -> "Giao dịch vừa thay đổi ở máy bên kia. Đã tải lại, hãy thử lại."
    is DomainError.Validation -> "Thông tin chưa hợp lệ: " + error.fieldErrors.values.joinToString()
    is DomainError.Conflict -> when (error.code) {
        "LISTING_NOT_AVAILABLE" -> "Tin không còn bán (đã ẩn, đã giữ hoặc đã bán)."
        "TRANSACTION_NOT_OFFERED" -> "Đề nghị đã hết hạn hoặc đã được trả lời."
        "TX_STATE_CONFLICT", "TRANSACTION_NOT_ACCEPTED" -> "Trạng thái giao dịch không cho phép thao tác này."
        "INVALID_APPOINTMENT_STATE" -> "Lịch hẹn không cho phép thao tác này lúc này. Đã tải lại."
        "SALE_DENY_WINDOW_CLOSED" -> "Đã quá 72 giờ nên không thể từ chối giao dịch này nữa."
        "INVALID_LISTING_STATE" -> "Trạng thái tin đăng không cho phép đánh dấu đã bán."
        "COUNTERPART_UNAVAILABLE" -> "Người mua không còn giao dịch được."
        "CONFIRMATION_RECORDED" -> "Đã có bên xác nhận giao nhận nên không thể hủy."
        else -> error.detail ?: "Thao tác bị từ chối (${error.code})."
    }
    is DomainError.Forbidden -> when (error.code) {
        "ACCESS_DENIED" -> "Bạn không thể làm thao tác này ở phía mình."
        else -> error.detail ?: "Không có quyền thực hiện (${error.code})."
    }
    is DomainError.NotFound -> "Không tìm thấy giao dịch."
    is DomainError.Unknown -> when (error.code) {
        "NOT_A_CHAT_PARTNER" -> "Người này chưa nhắn tin về tin đăng của bạn."
        "SELF_ACTION_NOT_ALLOWED" -> "Bạn không thể mua tin của chính mình."
        else -> error.detail ?: "Nearby chưa xử lý được yêu cầu. Hãy thử lại."
    }
    else -> "Nearby chưa xử lý được yêu cầu. Hãy thử lại."
}
