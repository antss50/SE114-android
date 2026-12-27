package vn.edu.uit.nearby.fcm

import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Tells the server which push token belongs to the signed-in user (FC8). Does nothing without Firebase. */
@Singleton
class PushRegistration @Inject constructor(
    private val fcmTokenProvider: FcmTokenProvider,
    private val tokenStorage: TokenStorage,
    private val notifications: NotificationRepository
) {
    suspend fun register(newToken: String? = null) {
        if (tokenStorage.currentAccessToken() == null) return
        val token = newToken ?: fcmTokenProvider.getCurrentToken() ?: return
        notifications.registerDevice(token)
    }
}
