package com.aethryon.launcher.perf

import android.os.Process
import android.os.SystemClock
import javax.inject.Inject
import javax.inject.Singleton

/** In-memory counters shown on the Performance page. Nothing is persisted or sent anywhere. */
@Singleton
class PerfMonitor @Inject constructor() {
    @Volatile var coldStartMs: Long = -1
    @Volatile var appScanMs: Long = -1
    @Volatile var appCount: Int = 0
    @Volatile var lastSearchMs: Long = -1
    @Volatile var iconHits: Long = 0
    @Volatile var iconMisses: Long = 0
    @Volatile var lastResumeMs: Long = -1
    private var resumeStart = 0L

    fun firstFrame() {
        if (coldStartMs < 0) coldStartMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
    }
    fun resumeBegin() { resumeStart = SystemClock.elapsedRealtime() }
    fun resumeEnd() { if (resumeStart > 0) lastResumeMs = SystemClock.elapsedRealtime() - resumeStart }
}
