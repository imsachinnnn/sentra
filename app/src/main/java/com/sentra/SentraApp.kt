package com.sentra

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class SentraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val emergencyChannel = NotificationChannel(
                EMERGENCY_CHANNEL_ID,
                "Emergency Protocol",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows persistent notification when SOS is active"
            }
            
            val safetyChannel = NotificationChannel(
                SAFETY_CHANNEL_ID,
                "Safety Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Shows smart safety alerts"
            }

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(emergencyChannel)
            manager.createNotificationChannel(safetyChannel)
        }
    }

    companion object {
        const val EMERGENCY_CHANNEL_ID = "emergency_channel"
        const val SAFETY_CHANNEL_ID = "safety_channel"
    }
}
