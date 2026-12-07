package com.se114.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.se114.app.di.AppContainer
import org.maplibre.android.MapLibre

class SE114Application : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        createNotificationChannel()
        container = AppContainer(this)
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

