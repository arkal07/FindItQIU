package com.qiu.findit

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class FindItApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Heads-up notifications need a channel with high importance (Android 8+)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Alerts when new lost or found items are posted" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "item_alerts"
    }
}
