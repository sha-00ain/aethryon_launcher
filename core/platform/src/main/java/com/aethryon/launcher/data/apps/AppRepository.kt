package com.aethryon.launcher.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class AppInfo(
    val key: String,              // flattened ComponentName
    val packageName: String,
    val label: String,
    val installTime: Long,
    val systemCategory: Int
) {
    val component: ComponentName get() = ComponentName.unflattenFromString(key)!!
}

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val perf: com.aethryon.launcher.perf.PerfMonitor
) {

    private val launcherApps: LauncherApps = context.getSystemService(LauncherApps::class.java)
    private val pm = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val user: UserHandle = Process.myUserHandle()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(300)

    /** Hook for per-app icon overrides / icon packs (used by the icon customization milestone). */
    @Volatile var iconOverride: ((AppInfo) -> android.graphics.drawable.Drawable?)? = null
    private var refreshJob: Job? = null
    val iconVersion = MutableStateFlow(0)

    fun invalidateIcons() { iconCache.evictAll(); iconVersion.value++ }

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
    }

    init {
        launcherApps.registerCallback(callback)
        refresh()
    }

    /** Debounced reload; bursts of package events collapse into one scan. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            delay(150)
            val t0 = android.os.SystemClock.elapsedRealtime()
            val list = try {
                launcherApps.getActivityList(null, user)
                    .filter { it.componentName.packageName != context.packageName }
                    .map {
                        AppInfo(
                            key = it.componentName.flattenToString(),
                            packageName = it.componentName.packageName,
                            label = it.label?.toString() ?: it.componentName.packageName,
                            installTime = it.firstInstallTime,
                            systemCategory = it.applicationInfo.category
                        )
                    }
                    .sortedBy { it.label.lowercase() }
            } catch (e: Exception) {
                _apps.value
            }
            perf.appScanMs = android.os.SystemClock.elapsedRealtime() - t0
            perf.appCount = list.size
            iconCache.evictAll()
            _apps.value = list
            _loaded.value = true
        }
    }

    fun cachedIcon(app: AppInfo): ImageBitmap? = iconCache.get(app.key)

    suspend fun loadIcon(app: AppInfo): ImageBitmap? = iconCache.get(app.key)?.also { perf.iconHits++ } ?: withContext(Dispatchers.IO) {
        perf.iconMisses++
        try {
            val drawable = iconOverride?.invoke(app) ?: pm.getActivityIcon(app.component)
            val bmp = drawable.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
            bmp.asImageBitmap().also { iconCache.put(app.key, it) }
        } catch (e: Exception) {
            try {
                pm.defaultActivityIcon.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).asImageBitmap()
            } catch (e2: Exception) { null }
        }
    }

    fun launch(app: AppInfo): Boolean = try {
        launcherApps.startMainActivity(app.component, user, null, null)
        true
    } catch (e: Exception) { false }

    fun openAppInfo(app: AppInfo): Boolean = try {
        launcherApps.startAppDetailsActivity(app.component, user, null, null)
        true
    } catch (e: Exception) { false }

    fun uninstall(packageName: String): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (e: Exception) { false }

    /** Static + dynamic app shortcuts. Only available while Aethryon is the default launcher. */
    fun shortcuts(app: AppInfo): List<ShortcutInfo> = try {
        val q = LauncherApps.ShortcutQuery()
            .setPackage(app.packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        launcherApps.getShortcuts(q, user)?.take(5) ?: emptyList()
    } catch (e: Exception) { emptyList() }

    fun findShortcut(pkg: String, id: String): ShortcutInfo? = try {
        val q = LauncherApps.ShortcutQuery().setPackage(pkg).setShortcutIds(listOf(id)).setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
        )
        launcherApps.getShortcuts(q, user)?.firstOrNull()
    } catch (e: Exception) { null }

    fun appNotificationSettings(packageName: String): Boolean = try {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (e: Exception) { false }

    fun startShortcut(info: ShortcutInfo): Boolean = try {
        launcherApps.startShortcut(info, null, null)
        true
    } catch (e: Exception) { false }

    fun systemCategoryUndefined() = ApplicationInfo.CATEGORY_UNDEFINED

    private companion object { const val ICON_PX = 144 }
}
