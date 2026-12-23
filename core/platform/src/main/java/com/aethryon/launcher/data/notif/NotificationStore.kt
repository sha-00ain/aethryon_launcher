package com.aethryon.launcher.data.notif

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class NotifItem(
    val key: String, val pkg: String, val title: String?, val text: String?,
    val time: Long, val group: String?, val summary: Boolean, val ongoing: Boolean, val clearable: Boolean
)

/** In-memory only. Notification content is never written to disk. */
@Singleton
class NotificationStore @Inject constructor(@ApplicationContext private val context: Context) {
    val items = MutableStateFlow<List<NotifItem>>(emptyList())
    val connected = MutableStateFlow(false)
    @Volatile var canceller: ((String) -> Unit)? = null

    fun accessGranted(): Boolean = try {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    } catch (e: Exception) { false }

    fun dismiss(key: String) { canceller?.invoke(key) }
}
