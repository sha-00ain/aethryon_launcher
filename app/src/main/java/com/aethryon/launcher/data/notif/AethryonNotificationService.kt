package com.aethryon.launcher.data.notif

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AethryonNotificationService : NotificationListenerService() {
    @Inject lateinit var store: NotificationStore

    override fun onListenerConnected() {
        store.connected.value = true
        store.canceller = { key -> try { cancelNotification(key) } catch (e: Exception) { } }
        refresh()
    }

    override fun onListenerDisconnected() {
        store.connected.value = false
        store.items.value = emptyList()
        store.canceller = null
        if (Build.VERSION.SDK_INT >= 24) try { requestRebind(ComponentName(this, AethryonNotificationService::class.java)) } catch (e: Exception) { }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val list = try { activeNotifications?.toList() ?: emptyList() } catch (e: Exception) { emptyList() }
        store.items.value = list.filter { it.packageName != packageName }.map { sbn ->
            val n = sbn.notification
            val ex = n.extras
            NotifItem(
                key = sbn.key, pkg = sbn.packageName,
                title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                text = ex?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                time = sbn.postTime, group = n.group,
                summary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
                ongoing = sbn.isOngoing, clearable = sbn.isClearable
            )
        }
    }
}
