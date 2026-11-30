package com.wa.beastclient.core.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.wa.beastclient.domain.notifications.SmartNotificationCategory
import com.wa.beastclient.domain.notifications.SmartNotificationManager

/**
 * Optional opt-in NotificationListenerService used ONLY when the user explicitly
 * grants Android Notification Access and turns on Local Notification History
 * inside Settings -> Bildirimler. Records local notification summaries on-device only.
 */
class WpNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName.orEmpty()
        if (pkg !in TARGET_PACKAGES) return

        val appCtx = applicationContext
        SmartNotificationManager.init(appCtx)
        val cfg = SmartNotificationManager.config.value
        if (!cfg.listenerConsentAccepted || !cfg.listenerCaptureEnabled) return

        val notif = sbn.notification ?: return
        if ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty().trim()
        if (title.isBlank() && text.isBlank()) return

        val category = when (notif.category) {
            Notification.CATEGORY_CALL -> SmartNotificationCategory.CALL
            Notification.CATEGORY_STATUS -> SmartNotificationCategory.STATUS_UPDATE
            else -> SmartNotificationCategory.LISTENER_CAPTURE
        }

        SmartNotificationManager.recordNotification(
            context = appCtx,
            category = category,
            sender = title.ifBlank { "WhatsApp" },
            preview = text.ifBlank { "Bildirim alındı" },
            sourcePackage = pkg,
            timestampMs = sbn.postTime
        )
    }

    companion object {
        private val TARGET_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b"
        )
    }
}
