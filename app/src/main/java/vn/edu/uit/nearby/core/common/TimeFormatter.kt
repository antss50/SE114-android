package vn.edu.uit.nearby.core.common

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object TimeFormatter {
    private val vietnamZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.forLanguageTag("vi-VN"))
            .withZone(vietnamZone)
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
            .withZone(vietnamZone)
    private val monthYearFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM/yyyy", Locale.forLanguageTag("vi-VN"))
            .withZone(vietnamZone)

    fun formatDateTime(isoUtc: String): String =
        runCatching { dateTimeFormatter.format(Instant.parse(isoUtc)) }.getOrDefault(isoUtc)

    fun formatDate(isoUtc: String): String =
        runCatching { dateFormatter.format(Instant.parse(isoUtc)) }.getOrDefault(isoUtc)

    fun formatMonthYear(isoUtc: String): String =
        runCatching { monthYearFormatter.format(Instant.parse(isoUtc)) }.getOrDefault(isoUtc)

    fun formatRelativeTime(isoUtc: String, now: Instant = Instant.now()): String? {
        val posted = runCatching { Instant.parse(isoUtc) }.getOrNull() ?: return null
        val elapsed = Duration.between(posted, now)
        return when {
            elapsed.toMinutes() < 1 -> "Vừa đăng"
            elapsed.toHours() < 1 -> "${elapsed.toMinutes()} phút trước"
            elapsed.toDays() < 1 -> "${elapsed.toHours()} giờ trước"
            else -> "${elapsed.toDays()} ngày trước"
        }
    }

    fun daysUntil(isoUtc: String, now: Instant = Instant.now()): Long? =
        runCatching {
            val target = Instant.parse(isoUtc)
            ChronoUnit.DAYS.between(now, target)
        }.getOrNull()
}

