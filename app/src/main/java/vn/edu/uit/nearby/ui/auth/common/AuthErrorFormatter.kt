package vn.edu.uit.nearby.ui.auth.common

import vn.edu.uit.nearby.core.common.DomainError

object AuthErrorFormatter {
    fun formatCountdown(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins > 0) {
            "%d:%02d".format(mins, secs)
        } else {
            "${secs}s"
        }
    }

    fun genericMessage(error: DomainError): String = when (error) {
        DomainError.Network -> "Không có kết nối mạng. Vui lòng thử lại."
        DomainError.Unauthenticated -> "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại."
        DomainError.InvalidCredentials -> "Số điện thoại, email hoặc mật khẩu không đúng."
        DomainError.InvalidPhone -> "Số điện thoại hoặc email không hợp lệ."
        is DomainError.OtpInvalid -> "Mã sai, còn ${error.remainingAttempts} lần."
        DomainError.OtpExpired -> "Mã xác thực đã hết hạn. Vui lòng yêu cầu mã mới."
        DomainError.OtpAttemptsExceeded -> "Bạn đã nhập sai quá số lần cho phép. Vui lòng yêu cầu mã mới."
        is DomainError.LoginLocked -> {
            val suffix = error.retryAfterSeconds?.let { " sau ${formatCountdown(it)}" }.orEmpty()
            "Đăng nhập tạm bị khoá do nhập sai nhiều lần. Vui lòng thử lại$suffix."
        }
        is DomainError.RateLimited -> {
            val suffix = error.retryAfterSeconds?.let { " sau ${formatCountdown(it)}" }.orEmpty()
            "Bạn thao tác quá nhanh. Vui lòng thử lại$suffix."
        }
        DomainError.SmsUnavailable -> "Không gửi được SMS, thử lại sau."
        DomainError.ConsentRequired -> "Bạn cần đồng ý Điều khoản sử dụng và Chính sách bảo mật."
        DomainError.PolicyVersionStale -> "Điều khoản và chính sách đã cập nhật. Vui lòng xác nhận lại."
        DomainError.PhoneAlreadyRegistered -> "Số điện thoại này đã được đăng ký tài khoản."
        DomainError.InvalidRefreshToken,
        DomainError.RefreshTokenReused -> "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại."
        DomainError.ResetTokenInvalid -> "Liên kết hoặc phiên đặt lại mật khẩu đã hết hạn. Vui lòng thực hiện lại."
        is DomainError.WeakPassword -> {
            if (error.violations.isNotEmpty()) {
                error.violations.joinToString("\n")
            } else {
                "Mật khẩu chưa đáp ứng yêu cầu bảo mật."
            }
        }
        is DomainError.Validation -> {
            error.fieldErrors.values.firstOrNull() ?: "Thông tin chưa hợp lệ. Vui lòng kiểm tra lại."
        }
        is DomainError.AccountSuspended -> error.reason ?: "Tài khoản đang bị tạm khoá."
        is DomainError.AccountBanned -> error.reason ?: "Tài khoản đã bị khoá vĩnh viễn."
        is DomainError.NameChangeTooSoon -> "Bạn chưa thể đổi tên hiển thị lúc này."
        is DomainError.AccountDeletionBlocked -> "Không thể xoá tài khoản khi còn giao dịch đang mở."
        is DomainError.Conflict -> error.detail ?: "Yêu cầu bị xung đột dữ liệu."
        is DomainError.Forbidden -> error.detail ?: "Bạn không có quyền thực hiện thao tác này."
        is DomainError.NotFound -> error.detail ?: "Không tìm thấy dữ liệu."
        is DomainError.Unknown -> error.detail ?: "Đã xảy ra lỗi. Vui lòng thử lại."
    }
}

