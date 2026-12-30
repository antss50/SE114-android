package vn.edu.uit.nearby.domain.model

data class AppNotification(
    val id: String,
    val type: String,
    val category: String,
    val title: String,
    val body: String,
    val deepLink: String?,
    val read: Boolean,
    val createdAt: String
)

data class NotificationPage(val items: List<AppNotification>, val nextCursor: String?)

/** Push switches and quiet hours (A30). They filter the push only; the in-app list always gets everything. */
data class NotificationPreferences(
    val chatPush: Boolean,
    val tradePush: Boolean,
    val keywordAlertPush: Boolean,
    val marketingPush: Boolean,
    val systemPush: Boolean,
    val quietHoursEnabled: Boolean,
    /** Local time as HH:mm. */
    val quietHoursStart: String,
    val quietHoursEnd: String,
    val timeZone: String,
    val marketingConsentGranted: Boolean,
    val version: Int
)
