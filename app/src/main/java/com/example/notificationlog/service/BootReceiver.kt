package com.example.notificationlog.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && ListenerAccess.isEnabled(context)) {
                NotificationListenerService.requestRebind(
                    ComponentName(context, NotifListenerService::class.java)
                )
            }
        } catch (_: Exception) {
        }
    }
}
