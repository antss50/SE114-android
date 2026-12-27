package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.storage.DeviceIdStore
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.NotificationApiService
import vn.edu.uit.nearby.data.remote.model.NotificationDto
import vn.edu.uit.nearby.data.remote.model.NotificationPreferencesDto
import vn.edu.uit.nearby.data.remote.model.RegisterDeviceRequest
import vn.edu.uit.nearby.data.remote.model.UpdateNotificationPreferencesRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.AppNotification
import vn.edu.uit.nearby.domain.model.NotificationPage
import vn.edu.uit.nearby.domain.model.NotificationPreferences
import vn.edu.uit.nearby.domain.model.UnreadBadges
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val api: NotificationApiService,
    private val deviceIds: DeviceIdStore,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : NotificationRepository {

    private val _badges = MutableStateFlow(UnreadBadges())
    override val badges: StateFlow<UnreadBadges> = _badges.asStateFlow()

    override fun setBadges(badges: UnreadBadges) {
        _badges.value = badges
    }

    override suspend fun refreshBadges() {
        val result = call { api.getBadges() }
        if (result is AppResult.Success) {
            _badges.value = UnreadBadges(result.data.chatUnread, result.data.notificationUnread)
        }
    }

    override suspend fun getNotifications(cursor: String?) = call {
        val page = api.getNotifications(cursor)
        NotificationPage(page.items.map { it.toDomain() }, page.nextCursor.takeIf { page.hasMore })
    }

    override suspend fun markRead(id: String) = call { api.markRead(id).requireSuccess() }

    override suspend fun markAllRead() = call { api.markAllRead().requireSuccess() }

    override suspend fun getPreferences() = call { api.getPreferences().toDomain() }

    override suspend fun updatePreferences(preferences: NotificationPreferences) = call {
        api.updatePreferences(preferences.toRequest()).toDomain()
    }

    override suspend fun registerDevice(fcmToken: String) = call {
        api.registerDevice(
            deviceIds.get(),
            RegisterDeviceRequest(fcmToken, platform = "ANDROID", appVersion = BuildConfig.VERSION_NAME)
        ).requireSuccess()
    }

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = apiCall(ioDispatcher, errorMapper, block)
}

private fun NotificationDto.toDomain() = AppNotification(
    id = id,
    type = type,
    category = category,
    title = title,
    body = body,
    deepLink = deepLink,
    read = read,
    createdAt = createdAt
)

private fun NotificationPreferencesDto.toDomain() = NotificationPreferences(
    chatPush = chatPush,
    tradePush = tradePush,
    keywordAlertPush = keywordAlertPush,
    marketingPush = marketingPush,
    systemPush = systemPush,
    quietHoursEnabled = dndEnabled,
    quietHoursStart = dndStart,
    quietHoursEnd = dndEnd,
    timeZone = timeZone,
    marketingConsentGranted = marketingConsentGranted,
    version = version
)

private fun NotificationPreferences.toRequest() = UpdateNotificationPreferencesRequest(
    chatPush = chatPush,
    tradePush = tradePush,
    keywordAlertPush = keywordAlertPush,
    marketingPush = marketingPush,
    systemPush = systemPush,
    dndEnabled = quietHoursEnabled,
    dndStart = quietHoursStart,
    dndEnd = quietHoursEnd,
    timeZone = timeZone,
    version = version
)
