package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.StateFlow
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.NotificationPage
import vn.edu.uit.nearby.domain.model.NotificationPreferences
import vn.edu.uit.nearby.domain.model.UnreadBadges

interface NotificationRepository {
    val badges: StateFlow<UnreadBadges>
    suspend fun refreshBadges()
    fun setBadges(badges: UnreadBadges)

    suspend fun getNotifications(cursor: String? = null): AppResult<NotificationPage>
    suspend fun markRead(id: String): AppResult<Unit>
    suspend fun markAllRead(): AppResult<Unit>
    suspend fun getPreferences(): AppResult<NotificationPreferences>
    suspend fun updatePreferences(preferences: NotificationPreferences): AppResult<NotificationPreferences>
    suspend fun registerDevice(fcmToken: String): AppResult<Unit>
}
