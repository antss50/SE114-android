package vn.edu.uit.nearby.ui.payment

import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import vn.edu.uit.nearby.ui.transaction.StatusLabel

const val NO_PAYOUT_ACCOUNT = "SELLER_HAS_NO_PAYOUT_ACCOUNT"

internal fun paymentMethodLabel(method: String): String = when (method) {
    PaymentMethod.CASH -> "Tiền mặt khi gặp"
    PaymentMethod.BANK_TRANSFER_QR -> "Chuyển khoản VietQR"
    PaymentMethod.SAFE_PAYMENT -> "Thanh toán an toàn"
    else -> method
}

internal fun paymentStatusLabel(status: String): StatusLabel = when (status) {
    PaymentStatus.QR_ISSUED -> waiting("Chờ người bán xác nhận")
    PaymentStatus.CONFIRMED_BY_SELLER -> done("Người bán đã nhận tiền")
    PaymentStatus.VOIDED -> ended("Mã QR đã hủy")
    PaymentStatus.PENDING -> waiting("Đang chờ thanh toán")
    PaymentStatus.SUCCEEDED_HELD -> done("Đang giữ hộ")
    PaymentStatus.FAILED -> failed("Thất bại")
    PaymentStatus.EXPIRED -> ended("Hết hạn")
    PaymentStatus.RELEASED -> done("Đã giải ngân")
    PaymentStatus.REFUND_PENDING, PaymentStatus.REFUND_FAILED -> waiting("Đang hoàn tiền")
    PaymentStatus.REFUNDED -> ended("Đã hoàn tiền")
    PaymentStatus.NONE -> ended("Chưa thanh toán")
    else -> ended(status)
}

private fun waiting(text: String) = StatusLabel(text, NearbyColors.WarmAmberBg, NearbyColors.AmberTextDark)
private fun done(text: String) = StatusLabel(text, NearbyColors.TonalGreenBg, NearbyColors.DeepPine)
private fun ended(text: String) = StatusLabel(text, NearbyColors.SurfaceContainer, NearbyColors.MutedSlate)
private fun failed(text: String) = StatusLabel(text, NearbyColors.ErrorContainer, NearbyColors.BrickRed)

/** Whether the transaction screen offers the payment screen: not for gifts, nor a finished cash trade. */
internal fun showsPayment(trade: TransactionSummary): Boolean = trade.price > 0 && (
    trade.status == TransactionStatus.ACCEPTED ||
        (trade.status == TransactionStatus.COMPLETED && trade.paymentMethod != PaymentMethod.CASH)
    )

internal fun disabledReasonText(reason: String?): String = when (reason) {
    "FREE_ITEM" -> "Món tặng không cần thanh toán."
    NO_PAYOUT_ACCOUNT -> "Người bán chưa thêm tài khoản nhận tiền."
    else -> "Cách trả này hiện không dùng được."
}

internal fun formatPaymentError(error: DomainError): String = when (error) {
    is DomainError.PaymentMethodUnavailable -> disabledReasonText(error.reason)
    is DomainError.PaymentAlreadyInitiated -> "Giao dịch đã có thanh toán đang chờ. Đã tải lại."
    is DomainError.ConcurrentModification -> "Giao dịch vừa thay đổi. Đã tải lại, hãy thử lại."
    DomainError.PayoutAccountUnavailable -> "Nearby tạm thời chưa hỗ trợ tài khoản nhận tiền."
    is DomainError.NotFound -> when (error.code) {
        "PAYMENT_NOT_FOUND" -> "Không tìm thấy thanh toán này."
        else -> "Không tìm thấy giao dịch."
    }
    is DomainError.Forbidden -> "Bạn không thể làm thao tác này ở phía mình."
    is DomainError.Conflict -> when (error.code) {
        "TRANSACTION_NOT_ACCEPTED" -> "Giao dịch không còn ở bước thanh toán."
        "PAYMENT_STATUS_CONFLICT" -> "Thanh toán vừa thay đổi trạng thái. Đã tải lại."
        else -> "Thao tác bị từ chối. Hãy tải lại và thử lại."
    }
    else -> AuthErrorFormatter.genericMessage(error)
}
