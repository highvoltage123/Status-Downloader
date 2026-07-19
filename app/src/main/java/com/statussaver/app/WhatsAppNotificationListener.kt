package com.statussaver.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class WhatsAppNotificationListener : NotificationListenerService() {

    private lateinit var dbHelper: MessageLogDbHelper

    override fun onCreate() {
        super.onCreate()
        dbHelper = MessageLogDbHelper(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in MONITORED_PACKAGES) return
        val notification = sbn.notification ?: return

        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null) {
            val chatName = messagingStyle.conversationTitle?.toString()
                ?: messagingStyle.user.name?.toString()
                ?: sbn.packageName
            messagingStyle.messages.forEach { message ->
                val text = message.text?.toString()?.takeIf { it.isNotBlank() } ?: return@forEach
                dbHelper.insertMessage(sbn.packageName, chatName, text, message.timestamp)
            }
        } else {
            val extras = notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: sbn.packageName
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            if (!text.isNullOrBlank()) {
                dbHelper.insertMessage(sbn.packageName, title, text, sbn.postTime)
            }
        }
    }

    companion object {
        private val MONITORED_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")
    }
}
