package com.aethryon.launcher.domain

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.settings.LauncherSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

enum class ResultKind(val title: String, val priority: Double) {
    CALC("Calculator", 1000.0),
    APP("Apps", 100.0),
    CONTACT("Contacts", 60.0),
    SETTING("Settings", 40.0),
    HISTORY("Recent searches", 20.0),
    WEB("Web", 0.0)
}

data class SearchResult(
    val kind: ResultKind,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val score: Double = 0.0,
    val app: AppInfo? = null,
    val payload: String? = null,   // number / action / url / query depending on kind
    val extra: String? = null      // contact lookup uri
)

@Singleton
class SearchEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AethryonDatabase
) {
    private data class SettingEntry(val name: String, val action: String, val keywords: String)

    private val settingEntries = listOf(
        SettingEntry("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi wireless network internet"),
        SettingEntry("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth pair"),
        SettingEntry("Display", Settings.ACTION_DISPLAY_SETTINGS, "display brightness screen dark"),
        SettingEntry("Sound", Settings.ACTION_SOUND_SETTINGS, "sound volume ringtone"),
        SettingEntry("Battery saver", Settings.ACTION_BATTERY_SAVER_SETTINGS, "battery power saver"),
        SettingEntry("Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "location gps"),
        SettingEntry("Airplane mode", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "airplane flight"),
        SettingEntry("Apps", Settings.ACTION_APPLICATION_SETTINGS, "apps applications manage"),
        SettingEntry("Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "storage memory space"),
        SettingEntry("Date & time", Settings.ACTION_DATE_SETTINGS, "date time clock timezone"),
        SettingEntry("Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, "accessibility talkback"),
        SettingEntry("Security", Settings.ACTION_SECURITY_SETTINGS, "security lock screen"),
        SettingEntry("Language", Settings.ACTION_LOCALE_SETTINGS, "language locale"),
        SettingEntry("NFC", Settings.ACTION_NFC_SETTINGS, "nfc tap"),
        SettingEntry("Default apps", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "default apps home launcher"),
        SettingEntry("Settings", Settings.ACTION_SETTINGS, "settings system")
    )

    fun hasContactsPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    suspend fun search(query: String, apps: List<AppInfo>, s: LauncherSettings): List<SearchResult> =
        withContext(Dispatchers.Default) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val out = ArrayList<SearchResult>()

            if (s.searchCalculator && Calculator.looksLikeExpression(q)) {
                Calculator.evaluate(q)?.let {
                    out += SearchResult(ResultKind.CALC, "calc", Calculator.format(it), "= $q", 10000.0, payload = Calculator.format(it))
                }
            }
            if (s.searchApps) {
                for (a in apps) {
                    val sc = Matching.score(q, a.label)
                    if (sc > 0) out += SearchResult(ResultKind.APP, a.key, a.label, null, sc + ResultKind.APP.priority, app = a)
                }
            }
            if (s.searchSettings) {
                for (e in settingEntries) {
                    val sc = maxOf(Matching.score(q, e.name), e.keywords.split(' ').maxOf { Matching.score(q, it) } - 10)
                    if (sc > 0) out += SearchResult(ResultKind.SETTING, "set:${e.action}", e.name, "System setting", sc + ResultKind.SETTING.priority, payload = e.action)
                }
            }
            if (s.searchContacts && q.length >= 2 && hasContactsPermission()) out += contacts(q)
            if (s.searchHistory) {
                db.historyDao().recent(30).forEach { h ->
                    val sc = Matching.score(q, h.query)
                    if (sc > 0 && !h.query.equals(q, true)) out += SearchResult(ResultKind.HISTORY, "h:${h.query}", h.query, null, sc + ResultKind.HISTORY.priority, payload = h.query)
                }
            }
            if (s.searchWeb) {
                out += SearchResult(ResultKind.WEB, "web", "Search ${s.webProviderName} for \"$q\"", null, 1.0,
                    payload = s.webProviderUrl.replace("%s", Uri.encode(q)))
            }
            out.sortedByDescending { it.score }
        }

    private suspend fun contacts(q: String): List<SearchResult> = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, Uri.encode(q))
            val proj = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val list = ArrayList<SearchResult>()
            context.contentResolver.query(uri, proj, null, null, null)?.use { c ->
                while (c.moveToNext() && list.size < 5) {
                    val name = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    list += SearchResult(ResultKind.CONTACT, "c:$name:$number", name, number,
                        Matching.score(q, name).coerceAtLeast(30.0) + ResultKind.CONTACT.priority, payload = number)
                }
            }
            list
        } catch (e: Exception) { emptyList() }
    }
}
