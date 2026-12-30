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
        DomainError.InvalidVerificationToken -> "Liên kết xác minh đã hết hạn hoặc không hợp lệ."
        DomainError.CurrentPasswordInvalid -> "Mật khẩu hiện tại không đúng."
        DomainError.PasswordReused -> "Mật khẩu mới phải khác mật khẩu hiện tại."
        DomainError.EmailUnavailable -> "Không dùng được email này."
        DomainError.EmailNotSet -> "Tài khoản chưa có địa chỉ email."
        DomainError.OutdatedTermsVersion -> "Điều khoản đã được cập nhật. Vui lòng xem và đồng ý lại."
        DomainError.LocationConsentRequired -> "Bạn cần đồng ý điều khoản sử dụng vị trí chính xác trước khi tiếp tục."
        DomainError.CannotBlockSelf -> "Bạn không thể tự chặn chính mình."
        DomainError.ContactNotAllowed -> "Không thể liên hệ người dùng này."
        is DomainError.TradingGateFailed -> "Tài khoản chưa đủ điều kiện giao dịch. Vui lòng hoàn tất xác minh."
        DomainError.InvalidImage,
        DomainError.ImageInvalid,
        DomainError.AvatarNotUploaded,
        DomainError.InvalidAvatarKey -> "Ảnh không hợp lệ hoặc vượt quá 5 MB. Chỉ nhận JPEG, PNG, WebP."
        is DomainError.AreaVerificationRejected ->
            error.guidance.firstOrNull()?.message ?: "Không thể xác minh vị trí hiện tại."
        is DomainError.OutOfRenewRadius ->
            error.guidance.firstOrNull()?.message ?: "Bạn đang ở quá xa khu vực cần gia hạn."
        is DomainError.AreaLimitReached -> "Bạn đã đạt tối đa 2 khu vực hoạt động."
        is DomainError.AreaHasOpenTransactions -> "Vui lòng hoàn tất hoặc huỷ giao dịch đang mở trước khi thay đổi khu vực."
        DomainError.OutOfRange -> "Tin đăng nằm ngoài khu vực hoạt động của bạn."
        DomainError.PinOutsideArea -> "Ghim vị trí phải nằm trong bán kính 1.500 m của khu vực đã xác minh."
        DomainError.ListingAreaExpired -> "Khu vực của tin đăng đã hết hạn."
        is DomainError.ConcurrentModification -> "Dữ liệu đã thay đổi ở nơi khác. Vui lòng tải lại."
        is DomainError.ListingHasOpenTransactions -> "Tin đang có giao dịch mở, chưa thể thực hiện thao tác này."
        is DomainError.ListingDailyLimit -> "Bạn đã đạt giới hạn đăng tin trong ngày."
        is DomainError.ListingOpenLimit -> "Bạn đã đạt tối đa số tin đang mở."
        is DomainError.BumpTooSoon -> "Chưa đến thời gian đẩy tin tiếp theo."
        is DomainError.BumpLimitReached -> "Tin đã đạt giới hạn số lần đẩy tin."
        is DomainError.InvalidListingState -> error.detail ?: "Trạng thái tin đăng không phù hợp để thực hiện thao tác này."
        DomainError.ConversationClosed -> "Cuộc trò chuyện này đã bị khoá gửi tin nhắn."
        DomainError.MessageTooLong -> "Tin nhắn tối đa 1.000 ký tự."
        is DomainError.OfferAlreadyOpen -> "Bạn đã có một đề nghị đang mở cho tin này."
        is DomainError.InvalidOfferPrice -> "Giá đề nghị không hợp lệ."
        DomainError.ListingAlreadyReserved -> "Tin đăng này đã được giữ cho người mua khác."
        DomainError.DisputeOpen -> "Giao dịch đang tạm giữ để xử lý tranh chấp."
        is DomainError.CheckInWindowClosed -> "Ngoài khung giờ check-in của lịch hẹn."
        DomainError.CheckInNonceInvalid -> "Phiên check-in đã hết hạn. Vui lòng thử lại."
        DomainError.CheckInFixStale -> "Tín hiệu vị trí đã cũ. Vui lòng lấy lại vị trí mới."
        is DomainError.ReviewWindowClosed -> "Đã hết thời gian đánh giá."
        is DomainError.ReviewExists -> "Bạn đã đánh giá giao dịch này rồi."
        is DomainError.SafePaymentLimit -> "Giá trị giao dịch nằm ngoài hạn mức thanh toán an toàn."
        is DomainError.PaymentMethodUnavailable -> "Phương thức thanh toán này hiện không khả dụng."
        is DomainError.PaymentAlreadyInitiated -> "Giao dịch này đã có phiên thanh toán đang xử lý."
        DomainError.GatewayUnavailable -> "Cổng thanh toán tạm thời không khả dụng. Vui lòng thử lại sau."
        DomainError.PayoutAccountUnavailable -> "Tính năng tài khoản nhận tiền tạm thời chưa sẵn sàng."
        is DomainError.Conflict -> error.detail ?: "Yêu cầu bị xung đột dữ liệu."
        is DomainError.Forbidden -> error.detail ?: "Bạn không có quyền thực hiện thao tác này."
        is DomainError.NotFound -> error.detail ?: "Không tìm thấy dữ liệu."
        is DomainError.Unknown -> error.detail ?: "Đã xảy ra lỗi. Vui lòng thử lại."
    }
}

