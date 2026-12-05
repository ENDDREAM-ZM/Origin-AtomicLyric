package com.enddream.atomiclyric;

import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import android.os.SystemClock;

public final class NowPlaying {
    public static volatile String title = "";
    public static volatile String artist = "";
    public static volatile String album = "";
    public static volatile String pkg = "";
    public static volatile long duration;
    public static volatile Lrc lrc;

    private static volatile long basePosition;
    private static volatile long baseRealtime = SystemClock.elapsedRealtime();
    private static volatile float speed = 1f;
    private static volatile int state = PlaybackState.STATE_NONE;

    private NowPlaying() {
    }

    public static void metadata(MediaMetadata md, String packageName) {
        if (md == null) {
            return;
        }
        String t = md.getString(MediaMetadata.METADATA_KEY_TITLE);
        String a = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
        String al = md.getString(MediaMetadata.METADATA_KEY_ALBUM);
        String nt = t == null ? "" : t;
        if (!nt.equals(title)) {
            lrc = null;
            SuperLyricSource.onTrackChanged();
        }
        title = nt;
        artist = a == null ? "" : a;
        album = al == null ? "" : al;
        pkg = packageName == null ? pkg : packageName;
        duration = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
    }

    public static void state(PlaybackState ps) {
        if (ps == null) {
            return;
        }
        state = ps.getState();
        basePosition = ps.getPosition();
        baseRealtime = ps.getLastPositionUpdateTime() > 0
                ? ps.getLastPositionUpdateTime() : SystemClock.elapsedRealtime();
        speed = ps.getPlaybackSpeed() <= 0f ? 1f : ps.getPlaybackSpeed();
    }

    public static boolean playing() {
        return state == PlaybackState.STATE_PLAYING;
    }

    public static long position() {
        long p = basePosition;
        if (state == PlaybackState.STATE_PLAYING) {
            p += (long) ((SystemClock.elapsedRealtime() - baseRealtime) * speed);
        }
        return p < 0 ? 0 : p;
    }
}
