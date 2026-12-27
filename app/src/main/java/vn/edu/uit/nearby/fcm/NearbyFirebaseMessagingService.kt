package vn.edu.uit.nearby.fcm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.MainActivity
import vn.edu.uit.nearby.R
import vn.edu.uit.nearby.di.ApplicationScope
import javax.inject.Inject
import kotlin.random.Random

/** The key FCM uses for data.deepLink when Android shows the notification itself. */
const val EXTRA_DEEP_LINK = "deepLink"

@AndroidEntryPoint
class NearbyFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var pushRegistration: PushRegistration

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        applicationScope.launch { pushRegistration.register(newToken = token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: return
        showNotification(title = title, body = body, deepLink = message.data[EXTRA_DEEP_LINK])
    }

    private fun showNotification(title: String, body: String, deepLink: String?) {
        val notificationId = Random.nextInt()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DEEP_LINK, deepLink)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            // One request code each, or the newest link would replace the others.
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = getString(R.string.default_notification_channel_id)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, notification)
    }
}

