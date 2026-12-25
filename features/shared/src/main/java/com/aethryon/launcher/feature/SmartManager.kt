package com.aethryon.launcher.feature

import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.LaunchStatEntity
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.SettingsStore
import com.aethryon.launcher.data.system.UsageAccess
import com.aethryon.launcher.domain.SmartEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmartManager @Inject constructor(
    private val db: AethryonDatabase,
    private val store: SettingsStore,
    val usage: UsageAccess,
    private val msg: Messenger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun slotNow(): Pair<Int, Boolean> {
        val c = Calendar.getInstance()
        val dow = c.get(Calendar.DAY_OF_WEEK)
        return c.get(Calendar.HOUR_OF_DAY) to (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
    }

    /** Called on each launch from Aethryon when learning is on. Stores aggregated counts only. */
    suspend fun record(key: String, s: LauncherSettings, now: Long = System.currentTimeMillis()) {
        if (!s.smartLearning || key in s.smartExcluded) return
        val old = db.statsDao().get(key)
        db.statsDao().upsert(LaunchStatEntity(key, (old?.count ?: 0) + 1, now))
        val (h, w) = slotNow()
        db.usageDao().add(key, SmartEngine.slot(h, w), 1)
    }

    /** Recomputed when data, settings or [tick] change. No polling. */
    fun suggestions(apps: Flow<List<AppInfo>>, settings: Flow<LauncherSettings>, tick: Flow<Int>): Flow<List<AppInfo>> =
        combine(apps, db.statsDao().observe(), db.usageDao().observe(), settings, tick) { a, stats, buckets, s, _ ->
            if (!s.smartRecommendations || !s.smartLearning) emptyList() else {
                val byKey = a.associateBy { it.key }
                val st = stats.associate { it.key to SmartEngine.Stat(it.count, it.lastLaunch) }
                val bk = buckets.groupBy { it.key }.mapValues { (_, l) -> IntArray(SmartEngine.SLOTS).also { arr -> l.forEach { b -> if (b.slot in arr.indices) arr[b.slot] = b.count } } }
                val (h, w) = slotNow()
                val keys = SmartEngine.recommend(byKey.keys.toList(), st, bk, System.currentTimeMillis(), h, w, s.smartCount, s.smartExcluded)
                val learned = keys.mapNotNull { byKey[it] }
                // recently installed apps the user has not opened yet fill remaining slots
                val fresh = a.filter { it.key !in st && it.key !in s.smartExcluded }.sortedByDescending { it.installTime }
                    .filter { System.currentTimeMillis() - it.installTime < 7L * 24 * 3600 * 1000 }
                (learned + fresh).distinctBy { it.key }.take(s.smartCount)
            }
        }.flowOn(Dispatchers.Default)

    fun clearLearning() {
        scope.launch { db.statsDao().clear(); db.usageDao().clear(); store.set(Keys.smartImportAt, 0L); msg.toast("Learning data deleted") }
    }

    /** Optional: folds Android's own foreground-app history into the local aggregates (needs Usage Access). */
    fun importUsage(apps: List<AppInfo>, s: LauncherSettings) {
        if (!s.smartLearning || !usage.granted()) return
        val now = System.currentTimeMillis()
        if (now - s.smartImportAt < 6L * 3600 * 1000) return
        scope.launch {
            val since = if (s.smartImportAt == 0L) now - 7L * 24 * 3600 * 1000 else s.smartImportAt
            val byPkg = apps.groupBy { it.packageName }.mapValues { it.value.first() }
            val cal = Calendar.getInstance()
            for ((pkg, ts) in usage.foregroundEvents(since, now)) {
                val app = byPkg[pkg] ?: continue
                if (app.key in s.smartExcluded) continue
                cal.timeInMillis = ts
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val old = db.statsDao().get(app.key)
                db.statsDao().upsert(LaunchStatEntity(app.key, (old?.count ?: 0) + 1, maxOf(old?.lastLaunch ?: 0L, ts)))
                db.usageDao().add(app.key, SmartEngine.slot(cal.get(Calendar.HOUR_OF_DAY), dow == Calendar.SATURDAY || dow == Calendar.SUNDAY), 1)
            }
            store.set(Keys.smartImportAt, now)
        }
    }
}
