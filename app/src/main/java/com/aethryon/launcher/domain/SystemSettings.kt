package com.aethryon.launcher.domain

import android.provider.Settings

data class SystemSetting(val name: String, val action: String, val keywords: String)

object SystemSettings {
    val entries = listOf(
        SystemSetting("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi wireless network internet"),
        SystemSetting("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth pair"),
        SystemSetting("Display", Settings.ACTION_DISPLAY_SETTINGS, "display brightness screen dark"),
        SystemSetting("Sound", Settings.ACTION_SOUND_SETTINGS, "sound volume ringtone"),
        SystemSetting("Battery saver", Settings.ACTION_BATTERY_SAVER_SETTINGS, "battery power saver"),
        SystemSetting("Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "location gps"),
        SystemSetting("Airplane mode", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "airplane flight"),
        SystemSetting("Apps", Settings.ACTION_APPLICATION_SETTINGS, "apps applications manage"),
        SystemSetting("Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "storage memory space"),
        SystemSetting("Date & time", Settings.ACTION_DATE_SETTINGS, "date time clock timezone"),
        SystemSetting("Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, "accessibility talkback"),
        SystemSetting("Security", Settings.ACTION_SECURITY_SETTINGS, "security lock screen"),
        SystemSetting("Language", Settings.ACTION_LOCALE_SETTINGS, "language locale"),
        SystemSetting("NFC", Settings.ACTION_NFC_SETTINGS, "nfc tap"),
        SystemSetting("Default apps", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "default apps home launcher"),
        SystemSetting("Settings", Settings.ACTION_SETTINGS, "settings system")
    )
    /** Subset shown in the quick panel. */
    val quick = listOf("Wi-Fi", "Bluetooth", "Display", "Sound", "Battery saver", "Location", "Airplane mode", "Settings")
        .mapNotNull { n -> entries.firstOrNull { it.name == n } }
}
