package com.aethryon.launcher.data.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.*
import androidx.core.graphics.drawable.toBitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.apps.AppRepository
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.AppIconOverrideEntity
import com.aethryon.launcher.data.settings.IconConfig
import com.aethryon.launcher.data.settings.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class PackInfo(val pkg: String, val label: String)

/** Parsed ADW/Nova-style icon pack (appfilter.xml). Unknown or broken packs simply yield no mappings. */
class IconPack(
    val pkg: String, private val res: Resources, val mapping: Map<String, String>,
    val backs: List<String>, val upon: String?, val mask: String?, val scale: Float
) {
    val names: List<String> = mapping.values.distinct().sorted()

    fun drawable(name: String): Drawable? = try {
        val id = res.getIdentifier(name, "drawable", pkg)
        if (id == 0) null else res.getDrawable(id, null)
    } catch (e: Exception) { null }

    companion object {
        private val COMPONENT = Regex("ComponentInfo\\{([^/]+)/([^}]+)\\}")

        fun load(ctx: Context, pkg: String): IconPack? {
          return try {
            val res = ctx.packageManager.getResourcesForApplication(pkg)
            val parser: XmlPullParser = try {
                XmlPullParserFactory.newInstance().newPullParser().also { it.setInput(res.assets.open("appfilter.xml"), "utf-8") }
            } catch (e: Exception) {
                val id = res.getIdentifier("appfilter", "xml", pkg)
                if (id == 0) return null
                res.getXml(id)
            }
            val map = HashMap<String, String>()
            val backs = ArrayList<String>()
            var upon: String? = null
            var mask: String? = null
            var scale = 0.8f
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "item" -> {
                            val comp = parser.getAttributeValue(null, "component")
                            val d = parser.getAttributeValue(null, "drawable")
                            val m = comp?.let { COMPONENT.find(it) }
                            if (m != null && d != null) {
                                val cls = m.groupValues[2].let { if (it.startsWith(".")) m.groupValues[1] + it else it }
                                map[ComponentName(m.groupValues[1], cls).flattenToString()] = d
                            }
                        }
                        "iconback" -> for (i in 0 until parser.attributeCount) if (parser.getAttributeName(i).startsWith("img")) backs += parser.getAttributeValue(i)
                        "iconupon" -> upon = parser.getAttributeValue(null, "img1")
                        "iconmask" -> mask = parser.getAttributeValue(null, "img1")
                        "scale" -> parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let { scale = it }
                    }
                }
                ev = parser.next()
            }
            IconPack(pkg, res, map, backs, upon, mask, scale)
          } catch (e: Exception) { null }
        }
    }
}

@Singleton
class IconManager @Inject constructor(
    @ApplicationContext private val context: Context,
    store: SettingsStore,
    db: AethryonDatabase,
    private val repo: AppRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pm = context.packageManager
    @Volatile private var cfg = IconConfig()
    @Volatile private var overrides: Map<String, AppIconOverrideEntity> = emptyMap()
    @Volatile var pack: IconPack? = null
        private set
    val packs = MutableStateFlow<List<PackInfo>>(emptyList())

    init {
        repo.iconOverride = { app -> resolve(app) }
        scope.launch {
            store.settings.map { it.icons }.distinctUntilChanged().collect { c ->
                cfg = c
                pack = if (c.pack.isEmpty()) null else IconPack.load(context, c.pack)
                repo.invalidateIcons()
            }
        }
        scope.launch {
            db.iconOverrideDao().observe().collect { l -> overrides = l.associateBy { it.key }; repo.invalidateIcons() }
        }
        refreshPacks()
    }

    fun refreshPacks() {
        val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.anddoes.launcher.THEME", "com.gau.go.launcherex.theme")
        val found = LinkedHashMap<String, String>()
        try {
            for (a in actions) pm.queryIntentActivities(Intent(a), 0).forEach { found[it.activityInfo.packageName] = it.loadLabel(pm).toString() }
        } catch (e: Exception) { }
        packs.value = found.map { PackInfo(it.key, it.value) }.sortedBy { it.label.lowercase() }
    }

    fun resolve(app: AppInfo): Drawable? {
        val c = cfg
        val ov = overrides[app.key]
        val p = pack
        var src: Drawable? = null
        var fromPack = false
        if (ov != null) {
            if (ov.type == "IMAGE") BitmapFactory.decodeFile(ov.value)?.let { src = BitmapDrawable(context.resources, it) }
            else if (ov.type == "PACK") p?.drawable(ov.value)?.let { src = it; fromPack = true }
        }
        if (src == null && p != null) {
            p.mapping[app.key]?.let { n -> p.drawable(n)?.let { src = it; fromPack = true } }
        }
        val found = src
        if (found == null && c.isPlain) return null
        return try {
            val base = found ?: pm.getActivityIcon(app.component)
            render(base, fromPack, app, p, c)
        } catch (e: Exception) { null }
    }

    private fun render(src: Drawable, fromPack: Boolean, app: AppInfo, p: IconPack?, c: IconConfig): Drawable {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val inset = size * c.padding / 100f
        val box = RectF(inset, inset, size - inset, size - inset)
        val scale = c.scale / 100f

        if (fromPack) {
            drawFitted(canvas, src, box, scale)
            return BitmapDrawable(context.resources, bmp)
        }
        // pack fallback: put unthemed icon on one of the pack's backs
        if (p != null && c.packFallbackBack && p.backs.isNotEmpty()) {
            val back = p.drawable(p.backs[abs(app.key.hashCode()) % p.backs.size])
            if (back != null) {
                val maskBmp = p.mask?.let { p.drawable(it) }?.let { m -> try { m.toBitmap(size, size, Bitmap.Config.ARGB_8888) } catch (e: Exception) { null } }
                if (maskBmp != null) canvas.saveLayer(0f, 0f, size.toFloat(), size.toFloat(), null)
                drawFitted(canvas, back, box, 1f)
                drawFitted(canvas, src, box, p.scale * scale)
                if (maskBmp != null) {
                    // iconmask: keep only the pixels the mask covers (Nova/ADW semantics)
                    val maskPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
                    canvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
                    canvas.restore()
                }
                p.upon?.let { p.drawable(it) }?.let { drawFitted(canvas, it, box, 1f) }
                return BitmapDrawable(context.resources, bmp)
            }
        }
        val shaped = c.shape != "DEFAULT"
        canvas.save()
        if (shaped) canvas.clipPath(shapePath(c.shape, box))
        if (c.bg != 0L && (shaped || src !is AdaptiveIconDrawable)) canvas.drawColor(c.bg.toInt())
        if (src is AdaptiveIconDrawable) {
            val layer = box.width() * 1.5f * scale
            val l = box.centerX() - layer / 2; val t = box.centerY() - layer / 2
            src.background?.let { it.setBounds(l.toInt(), t.toInt(), (l + layer).toInt(), (t + layer).toInt()); it.draw(canvas) }
            src.foreground?.let { it.setBounds(l.toInt(), t.toInt(), (l + layer).toInt(), (t + layer).toInt()); it.draw(canvas) }
        } else {
            val wrap = c.legacyWrap && (shaped || c.bg != 0L)
            drawFitted(canvas, src, box, scale * if (wrap) 0.72f else 1f)
        }
        canvas.restore()
        return BitmapDrawable(context.resources, bmp)
    }

    private fun drawFitted(canvas: Canvas, d: Drawable, box: RectF, scale: Float) {
        val w = box.width() * scale; val h = box.height() * scale
        val l = box.centerX() - w / 2; val t = box.centerY() - h / 2
        d.setBounds(l.toInt(), t.toInt(), (l + w).toInt(), (t + h).toInt())
        d.draw(canvas)
    }

    private fun shapePath(shape: String, b: RectF): Path {
        val path = Path()
        val w = b.width()
        when (shape) {
            "CIRCLE" -> path.addOval(b, Path.Direction.CW)
            "SQUARE" -> path.addRoundRect(b, w * 0.06f, w * 0.06f, Path.Direction.CW)
            "TEARDROP" -> {
                val r = w * 0.5f; val s = w * 0.12f
                path.addRoundRect(b, floatArrayOf(r, r, r, r, s, s, r, r), Path.Direction.CW)
            }
            "SQUIRCLE" -> {
                val n = 4.0; val a = w / 2f; val steps = 96
                for (i in 0..steps) {
                    val t = 2 * Math.PI * i / steps
                    val ct = cos(t); val st = sin(t)
                    val x = b.centerX() + a * Math.signum(ct).toFloat() * abs(ct).pow(2.0 / n).toFloat()
                    val y = b.centerY() + a * Math.signum(st).toFloat() * abs(st).pow(2.0 / n).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            else -> path.addRoundRect(b, w * 0.22f, w * 0.22f, Path.Direction.CW)
        }
        return path
    }
}
