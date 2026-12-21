package com.aethryon.launcher.domain

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.apps.AppRepository
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.settings.LauncherSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

enum class ResultKind(val title: String) {
    CALC("Calculator"), APP("Apps"), CONTACT("Contacts"), SHORTCUT("App shortcuts"),
    SETTING("Settings"), FILE("Files"), HISTORY("Recent searches"), WEB("Web")
}

data class SearchResult(
    val kind: ResultKind,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val score: Double = 0.0,
    val app: AppInfo? = null,
    val payload: String? = null,   // number / action / url / query / "pkg|id" / content uri
    val extra: String? = null      // email for contacts, mime for files
)

@Singleton
class SearchEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AethryonDatabase,
    private val repo: AppRepository
) {
    fun hasContactsPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun filesPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun hasFilesPermission() = filesPermissions().all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    /** Rank bonus from the user's provider order; earlier = higher. */
    private fun bonus(order: List<String>, kind: ResultKind): Double {
        val i = order.indexOf(kind.name)
        return if (i < 0) 0.0 else (order.size - i) * 12.0
    }

    suspend fun search(query: String, apps: List<AppInfo>, s: LauncherSettings): List<SearchResult> =
        withContext(Dispatchers.Default) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val order = s.providerOrder.split(',')
            val out = ArrayList<SearchResult>()
            val providers = db.searchDao().providers()

            // keyword provider: "g something" searches only that provider
            providers.firstOrNull { it.keyword.isNotBlank() && q.startsWith(it.keyword + " ") }?.let { p ->
                val term = q.removePrefix(p.keyword + " ").trim()
                if (term.isNotEmpty()) return@withContext listOf(
                    SearchResult(ResultKind.WEB, "kw:${p.id}", "Search ${p.name} for \"$term\"", null, 1000.0, payload = p.url.replace("%s", Uri.encode(term)))
                )
            }

            if (s.searchCalculator && Calculator.looksLikeExpression(q)) {
                Calculator.evaluate(q)?.let {
                    out += SearchResult(ResultKind.CALC, "calc", Calculator.format(it), "= $q", 10000.0, payload = Calculator.format(it))
                }
            }

            val excluded = db.searchDao().excluded().toSet()
            val aliasByApp = db.searchDao().aliases().groupBy({ it.key }, { it.alias })
            val searchable = apps.filter { it.key !in excluded }

            if (s.searchApps) {
                val b = bonus(order, ResultKind.APP)
                for (a in searchable) {
                    var sc = Matching.score(q, a.label)
                    aliasByApp[a.key]?.forEach { al -> if (al.startsWith(q.lowercase())) sc = maxOf(sc, if (al == q.lowercase()) 99.0 else 85.0) }
                    if (sc > 0) out += SearchResult(ResultKind.APP, a.key, a.label, null, sc + b, app = a)
                }
            }
            if (s.searchShortcuts) {
                val b = bonus(order, ResultKind.SHORTCUT)
                searchable.map { it to Matching.score(q, it.label) }.filter { it.second >= 70 }
                    .sortedByDescending { it.second }.take(3).forEach { (a, sc) ->
                        repo.shortcuts(a).forEach { sh ->
                            out += SearchResult(ResultKind.SHORTCUT, "sc:${a.packageName}|${sh.id}", sh.shortLabel?.toString() ?: sh.id, a.label, sc + b - 5, app = a, payload = a.packageName + "|" + sh.id)
                        }
                    }
            }
            if (s.searchSettings) {
                val b = bonus(order, ResultKind.SETTING)
                for (e in SystemSettings.entries) {
                    val sc = maxOf(Matching.score(q, e.name), e.keywords.split(' ').maxOf { Matching.score(q, it) } - 10)
                    if (sc > 0) out += SearchResult(ResultKind.SETTING, "set:${e.action}", e.name, "System setting", sc + b, payload = e.action)
                }
            }
            if (s.searchContacts && q.length >= 2 && hasContactsPermission()) {
                val b = bonus(order, ResultKind.CONTACT)
                out += contacts(q).map { it.copy(score = it.score + b) }
            }
            if (s.searchFiles && q.length >= 2 && hasFilesPermission()) {
                val b = bonus(order, ResultKind.FILE)
                out += files(q).map { it.copy(score = it.score + b) }
            }
            if (s.searchHistory) {
                val b = bonus(order, ResultKind.HISTORY)
                db.historyDao().recent(30).forEach { h ->
                    val sc = Matching.score(q, h.query)
                    if (sc > 0 && !h.query.equals(q, true)) out += SearchResult(ResultKind.HISTORY, "h:${h.query}", h.query, null, sc + b, payload = h.query)
                }
            }
            if (s.searchWeb) {
                out += SearchResult(ResultKind.WEB, "web", "Search ${s.webProviderName} for \"$q\"", null, 2.0, payload = s.webProviderUrl.replace("%s", Uri.encode(q)))
                providers.forEach { p ->
                    out += SearchResult(ResultKind.WEB, "web:${p.id}", "Search ${p.name} for \"$q\"", null, 1.0, payload = p.url.replace("%s", Uri.encode(q)))
                }
            }
            out.sortedByDescending { it.score }
        }

    private suspend fun contacts(q: String): List<SearchResult> = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, Uri.encode(q))
            val proj = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID
            )
            val list = ArrayList<SearchResult>()
            context.contentResolver.query(uri, proj, null, null, null)?.use { c ->
                while (c.moveToNext() && list.size < 5) {
                    val name = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    val email = emailFor(c.getLong(2))
                    list += SearchResult(ResultKind.CONTACT, "c:$name:$number", name, number,
                        Matching.score(q, name).coerceAtLeast(30.0), payload = number, extra = email)
                }
            }
            list
        } catch (e: Exception) { emptyList() }
    }

    private fun emailFor(contactId: Long): String? = try {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
            ContactsContract.CommonDataKinds.Email.CONTACT_ID + " = ?", arrayOf(contactId.toString()), null
        )?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: Exception) { null }

    /** MediaStore only. Android 10+ scoped storage means documents outside media collections are not searchable. */
    private suspend fun files(q: String): List<SearchResult> = withContext(Dispatchers.IO) {
        try {
            val uri = MediaStore.Files.getContentUri("external")
            val args = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, MediaStore.Files.FileColumns.DISPLAY_NAME + " LIKE ?")
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf("%$q%"))
                putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC")
                putInt(ContentResolver.QUERY_ARG_LIMIT, 5)
            }
            val proj = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.MIME_TYPE)
            val list = ArrayList<SearchResult>()
            context.contentResolver.query(uri, proj, args, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2)
                    val u = android.content.ContentUris.withAppendedId(uri, id)
                    list += SearchResult(ResultKind.FILE, "f:$id", name, mime, Matching.score(q, name).coerceAtLeast(25.0), payload = u.toString(), extra = mime)
                }
            }
            list
        } catch (e: Exception) { emptyList() }
    }
}
