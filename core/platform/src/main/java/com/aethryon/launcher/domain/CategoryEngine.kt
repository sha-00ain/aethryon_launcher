package com.aethryon.launcher.domain

import android.content.pm.ApplicationInfo
import com.aethryon.launcher.data.apps.AppInfo

/** Local, metadata-only categorizer. Runs in memory; no background work. */
object CategoryEngine {
    const val OTHER = "Other"

    fun auto(app: AppInfo): String {
        when (app.systemCategory) {
            ApplicationInfo.CATEGORY_GAME -> return "Games"
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> return "Media"
            ApplicationInfo.CATEGORY_IMAGE -> return "Photos"
            ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
            ApplicationInfo.CATEGORY_NEWS -> return "News"
            ApplicationInfo.CATEGORY_MAPS -> return "Travel"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivity"
        }
        val h = (app.packageName + " " + app.label).lowercase()
        fun has(vararg k: String) = k.any { h.contains(it) }
        return when {
            has("bank", "wallet", "pay", "finance") -> "Finance"
            has("camera", "gallery", "photo") -> "Photos"
            has("music", "player", "video", "tube", "podcast") -> "Media"
            has("chat", "message", "mail", "sms", "dialer", "contacts", "messenger", "whatsapp", "telegram") -> "Communication"
            has("browser", "chrome", "firefox", "brave") -> "Internet"
            has("setting") -> "System"
            has("game") -> "Games"
            has("map", "taxi", "ride", "travel", "uber") -> "Travel"
            has("shop", "store", "market") -> "Shopping"
            has("calculator", "clock", "calendar", "note", "office", "docs", "drive", "sheets") -> "Productivity"
            else -> OTHER
        }
    }
}
