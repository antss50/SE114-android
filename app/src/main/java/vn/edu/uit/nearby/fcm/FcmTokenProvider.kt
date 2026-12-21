package vn.edu.uit.nearby.fcm

import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface FcmTokenProvider {
    suspend fun getCurrentToken(): String?
}

@Singleton
class FirebaseFcmTokenProvider @Inject constructor() : FcmTokenProvider {
    override suspend fun getCurrentToken(): String? = runCatching {
        FirebaseMessaging.getInstance().token.await()
    }.getOrNull()
}

