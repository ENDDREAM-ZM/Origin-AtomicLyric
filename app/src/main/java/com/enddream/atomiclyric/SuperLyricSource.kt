package com.enddream.atomiclyric

import android.os.SystemClock
import com.hchen.superlyricapi.LyricListener
import com.hchen.superlyricapi.LyricView
import com.hchen.superlyricapi.Receiver
import com.hchen.superlyricapi.SuperLyric
import com.hchen.superlyricapi.model.Stop

object SuperLyricSource {
    private const val FRESH_MS = 15000L
    private const val RETRY_MS = 3000L
    private const val CHECK_MS = 5000L

    private val lock = Any()

    @Volatile
    private var installed = false

    @Volatile
    private var lastFrameAt = 0L

    @Volatile
    private var lastId = ""

    @Volatile
    private var cached: Lrc? = null

    @Volatile
    private var lastResult: Receiver.RegisterResult? = null

    private val listener = object : LyricListener {
        override fun onLyric(view: LyricView) {
            try {
                accept(view)
            } catch (t: Throwable) {
                Logx.e("superlyric frame", t)
            }
        }

        override fun onStop(stop: Stop) {
            lastFrameAt = 0L
            lastId = ""
            cached = null
            NowPlaying.lrc = null
        }
    }

    @JvmStatic
    fun install() {
        if (installed) {
            return
        }
        synchronized(lock) {
            if (installed) {
                return
            }
            installed = true
        }
        val thread = Thread({ loop() }, "superlyric")
        thread.isDaemon = true
        thread.priority = Thread.MIN_PRIORITY
        thread.start()
    }

    @JvmStatic
    fun active(): Boolean {
        val at = lastFrameAt
        return at > 0L && SystemClock.elapsedRealtime() - at < FRESH_MS
    }

    @JvmStatic
    fun cachedLrc(): Lrc? = cached

    @JvmStatic
    fun onTrackChanged() {
        cached = null
        lastId = ""
    }

    private fun loop() {
        while (true) {
            try {
                if (!SuperLyric.isAvailable()) {
                    sleep(RETRY_MS)
                    continue
                }
                val result = SuperLyric.receiver().register(listener)
                if (result != lastResult) {
                    lastResult = result
                    Logx.i("superlyric register " + result)
                }
                if (result != Receiver.RegisterResult.OK) {
                    sleep(RETRY_MS)
                    continue
                }
                while (true) {
                    sleep(CHECK_MS)
                    if (!SuperLyric.isAvailable()) {
                        break
                    }
                    if (!SuperLyric.receiver().isRegistered(listener)) {
                        break
                    }
                }
            } catch (t: Throwable) {
                Logx.e("superlyric loop", t)
            }
            sleep(RETRY_MS)
        }
    }

    private fun sleep(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
        }
    }

    private fun accept(view: LyricView) {
        val doc = view.lyric
        val id = doc.id
        if (id == lastId && cached != null) {
            lastFrameAt = SystemClock.elapsedRealtime()
            return
        }
        val src = doc.lines
        if (src.isEmpty()) {
            return
        }
        val times = LongArray(src.size)
        val texts = arrayOfNulls<String>(src.size)
        val trans = arrayOfNulls<String>(src.size)
        for (i in src.indices) {
            val line = src[i]
            times[i] = line.start
            texts[i] = line.text
            trans[i] = line.translation
        }
        val lrc = Lrc.fromLines(times, texts, trans) ?: return
        cached = lrc
        lastId = id
        lastFrameAt = SystemClock.elapsedRealtime()
        NowPlaying.lrc = lrc
        Logx.i("superlyric frame " + src.size + " lines id=" + id)
    }
}
