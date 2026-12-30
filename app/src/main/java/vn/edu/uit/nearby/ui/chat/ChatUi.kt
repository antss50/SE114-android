package vn.edu.uit.nearby.ui.chat

import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val VIETNAM: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
private val TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(VIETNAM)
private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(VIETNAM)

internal fun formatMessageTime(iso: String): String = parse(iso)?.let(TIME::format).orEmpty()

internal fun formatMessageDay(iso: String, today: LocalDate = LocalDate.now(VIETNAM)): String {
    val instant = parse(iso) ?: return ""
    return when (instant.atZone(VIETNAM).toLocalDate()) {
        today -> "Hôm nay"
        today.minusDays(1) -> "Hôm qua"
        else -> DATE.format(instant)
    }
}

/** The time for today, the date for anything older. */
internal fun formatConversationTime(iso: String, today: LocalDate = LocalDate.now(VIETNAM)): String =
    if (formatMessageDay(iso, today) == "Hôm nay") formatMessageTime(iso) else formatMessageDay(iso, today)

private fun parse(iso: String): Instant? = runCatching { Instant.parse(iso) }.getOrNull()

internal fun formatChatError(error: DomainError): String = when (error) {
    is DomainError.NotFound -> when (error.code) {
        "LISTING_NOT_FOUND" -> "Tin này không còn nữa."
        "CONVERSATION_NOT_FOUND" -> "Không tìm thấy cuộc trò chuyện."
        else -> "Nội dung này không còn khả dụng."
    }
    DomainError.ContactNotAllowed -> "Không thể liên hệ người dùng này."
    DomainError.OutOfRange -> "Tin này ngoài khu vực của bạn."
    is DomainError.InvalidListingState -> "Tin không còn khả dụng."
    DomainError.InvalidImage -> "Chỉ nhận ảnh JPEG, PNG hoặc WebP, tối đa 5 MB."
    DomainError.ImageInvalid -> "Ảnh không hợp lệ. Hãy chọn ảnh khác."
    else -> AuthErrorFormatter.genericMessage(error)
}
