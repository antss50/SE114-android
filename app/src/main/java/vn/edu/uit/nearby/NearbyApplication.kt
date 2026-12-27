package vn.edu.uit.nearby

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre
import vn.edu.uit.nearby.data.realtime.ChatConnection
import javax.inject.Inject

@HiltAndroidApp
class NearbyApplication : Application() {

    @Inject
    lateinit var chatConnection: ChatConnection

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        createNotificationChannel()
        chatConnection.start()
    }

    private fun createNotificationChannel() {
        val channelId = getString(R.string.default_notification_channel_id)
        val channelName = getString(R.string.default_notification_channel_name)
        val channel = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

