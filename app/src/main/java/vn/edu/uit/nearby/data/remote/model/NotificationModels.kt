package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

// Notification part of the chat API (backend docs/api/chat-api.md, endpoints 11 to 18).

@Serializable
data class NotificationDto(
    val id: String,
    val category: String = "",
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val deepLink: String? = null,
    val read: Boolean = false,
    val createdAt: String
)

@Serializable
data class NotificationPageDto(
    val items: List<NotificationDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class BadgesDto(val chatUnread: Int = 0, val notificationUnread: Int = 0)

@Serializable
data class NotificationPreferencesDto(
    val chatPush: Boolean,
    val tradePush: Boolean,
    val keywordAlertPush: Boolean,
    val marketingPush: Boolean,
    val systemPush: Boolean,
    val dndEnabled: Boolean,
    val dndStart: String,
    val dndEnd: String,
    val timeZone: String,
    val marketingConsentGranted: Boolean = false,
    val version: Int
)

@Serializable
data class UpdateNotificationPreferencesRequest(
    val chatPush: Boolean,
    val tradePush: Boolean,
    val keywordAlertPush: Boolean,
    val marketingPush: Boolean,
    val systemPush: Boolean,
    val dndEnabled: Boolean,
    val dndStart: String,
    val dndEnd: String,
    val timeZone: String,
    val version: Int
)

@Serializable
data class RegisterDeviceRequest(val fcmToken: String, val platform: String, val appVersion: String)
