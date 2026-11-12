package com.noetrax.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import android.util.Log

class NoetraxNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val allowedPackages = getSharedPreferences("noetrax_preferences", MODE_PRIVATE)
            .getStringSet("allowed_notification_packages", emptySet())
            ?.toSet().orEmpty()
        if (sbn.packageName !in allowedPackages) return
        try {
            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (title.isBlank() && text.isBlank()) return
            LocalEventStore.add(this, sbn.packageName, title, text)
        } catch (error: Exception) {
            Log.e("NOETRAX", "Could not store notification event", error)
        }
    }
}
