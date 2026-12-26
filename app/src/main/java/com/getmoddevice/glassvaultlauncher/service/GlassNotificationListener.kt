package com.getmoddevice.glassvaultlauncher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional offline-only NotificationListenerService providing unread badge counts per package.
 * Never transmits or logs notification contents; only tracks aggregate counts in RAM.
 */
class GlassNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        recomputeCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        recomputeCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recomputeCounts()
    }

    private fun recomputeCounts() {
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val counts = mutableMapOf<String, Int>()
        active.forEach { n ->
            if (!n.isOngoing) {
                counts[n.packageName] = (counts[n.packageName] ?: 0) + 1
            }
        }
        _badgeCounts.value = counts
    }

    companion object {
        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()
    }
}
