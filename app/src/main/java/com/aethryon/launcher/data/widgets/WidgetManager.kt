package com.aethryon.launcher.data.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Drawable
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Thin wrapper around AppWidgetHost/AppWidgetManager. Views are created per composition and never cached here. */
@Singleton
class WidgetManager @Inject constructor(@ApplicationContext private val context: Context) {
    val awm: AppWidgetManager = AppWidgetManager.getInstance(context)
    val host = AppWidgetHost(context, HOST_ID)
    private var listening = false

    fun start() { if (!listening) try { host.startListening(); listening = true } catch (e: Exception) { } }
    fun stop() { if (listening) try { host.stopListening() } catch (e: Exception) { }; listening = false }

    fun providers(): List<AppWidgetProviderInfo> = try {
        awm.installedProviders.sortedBy { it.loadLabel(context.packageManager)?.lowercase() ?: "" }
    } catch (e: Exception) { emptyList() }

    fun info(id: Int): AppWidgetProviderInfo? = if (id < 0) null else try { awm.getAppWidgetInfo(id) } catch (e: Exception) { null }
    fun providerInfo(c: ComponentName): AppWidgetProviderInfo? = providers().firstOrNull { it.provider == c }

    fun allocate(): Int = host.allocateAppWidgetId()
    fun delete(id: Int) { if (id >= 0) try { host.deleteAppWidgetId(id) } catch (e: Exception) { } }
    fun bindIfAllowed(id: Int, provider: ComponentName): Boolean = try { awm.bindAppWidgetIdIfAllowed(id, provider) } catch (e: Exception) { false }

    fun createView(ctx: Context, id: Int): AppWidgetHostView? {
        val info = info(id) ?: return null
        return try { host.createView(ctx, id, info) } catch (e: Exception) { null }
    }

    fun configure(activity: Activity, id: Int, requestCode: Int) {
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, requestCode, null)
    }

    fun label(info: AppWidgetProviderInfo): String = try { info.loadLabel(context.packageManager) ?: "Widget" } catch (e: Exception) { "Widget" }
    fun appLabel(info: AppWidgetProviderInfo): String = try {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(info.provider.packageName, 0)).toString()
    } catch (e: Exception) { info.provider.packageName }
    fun preview(info: AppWidgetProviderInfo): Drawable? = try { info.loadPreviewImage(context, 0) } catch (e: Exception) { null }

    /** Default size in grid cells from the provider's minimum size (classic 70dp-30 cell formula). */
    fun defaultSpan(info: AppWidgetProviderInfo): Pair<Int, Int> {
        val d = context.resources.displayMetrics.density
        val w = (info.minWidth / d); val h = (info.minHeight / d)
        return (((w + 30) / 70).toInt()).coerceAtLeast(1) to (((h + 30) / 70).toInt()).coerceAtLeast(1)
    }

    fun isResizable(info: AppWidgetProviderInfo) = info.resizeMode != AppWidgetProviderInfo.RESIZE_NONE
    fun minSpan(info: AppWidgetProviderInfo): Pair<Int, Int> {
        val d = context.resources.displayMetrics.density
        val w = maxOf(info.minResizeWidth, 40) / d; val h = maxOf(info.minResizeHeight, 40) / d
        return (((w + 30) / 70).toInt()).coerceAtLeast(1) to (((h + 30) / 70).toInt()).coerceAtLeast(1)
    }

    companion object { const val HOST_ID = 0x4145 }
}
