package com.enddream.atomiclyric

import android.content.Context
import android.os.SystemClock
import com.hchen.superlyricapi.SuperLyric

data class SuperLyricInfo(
    val state: Int,
    val serverApi: Int,
    val appVersion: String,
) {
    val connected: Boolean
        get() = state >= SuperLyricProbe.LEGACY

    val statusText: String
        get() = when (state) {
            SuperLyricProbe.LEGACY -> "已连接（3.x 接口）"
            SuperLyricProbe.V4 -> "已连接"
            SuperLyricProbe.DENIED -> "已安装，未授权"
            else -> "未连接"
        }
}

object SuperLyricProbe {
    const val UNAVAILABLE = 0
    const val DENIED = 1
    const val LEGACY = 2
    const val V4 = 3

    private const val PACKAGE = "com.hchen.superlyric"
    private const val THROTTLE_MS = 5000L

    @Volatile
    private var info = SuperLyricInfo(UNAVAILABLE, 0, "")

    @Volatile
    private var at = 0L

    @Volatile
    private var running = false

    fun cached(): SuperLyricInfo = info

    fun refresh(context: Context, force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (running || (!force && now - at < THROTTLE_MS)) {
            return
        }
        running = true
        at = now
        val app = context.applicationContext
        val thread = Thread({
            val next = try {
                query(app)
            } catch (_: Throwable) {
                SuperLyricInfo(UNAVAILABLE, 0, versionOf(app))
            }
            info = next
            running = false
        }, "superlyric-probe")
        thread.isDaemon = true
        thread.start()
    }

    private fun query(context: Context): SuperLyricInfo {
        val version = versionOf(context)
        if (version.isEmpty()) {
            return SuperLyricInfo(UNAVAILABLE, 0, "")
        }
        val available = try {
            SuperLyric.isAvailable()
        } catch (_: Throwable) {
            false
        }
        val api = if (available) {
            try {
                SuperLyric.serverApiVersion()
            } catch (_: Throwable) {
                0
            }
        } else {
            0
        }
        val state = when {
            !available -> UNAVAILABLE
            api > 0 -> V4
            else -> DENIED
        }
        return SuperLyricInfo(state, api, version)
    }

    private fun versionOf(context: Context): String = try {
        context.packageManager.getPackageInfo(PACKAGE, 0).versionName ?: ""
    } catch (_: Throwable) {
        ""
    }
}
