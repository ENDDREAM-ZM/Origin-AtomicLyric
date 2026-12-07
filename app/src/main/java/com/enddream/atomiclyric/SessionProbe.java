package com.enddream.atomiclyric;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.service.notification.StatusBarNotification;

import java.util.List;

public final class SessionProbe {
    private static final long CACHE = 8000L;

    private static volatile String cached;
    private static volatile long stamp;

    private SessionProbe() {
    }

    public static String probe(Context context, String fallback) {
        String fb = fallback == null ? "" : fallback;
        if (context == null) {
            return fb;
        }
        long now = System.currentTimeMillis();
        if (now - stamp >= 2000L) {
            stamp = now;
            String t = fromSession(context);
            if (t == null || t.isEmpty()) {
                t = fromNotification(context);
            }
            if (t != null && !t.isEmpty()) {
                cached = t;
                Dump.line("SP ok [" + t + "]");
                return t;
            }
            Dump.line("SP miss fb=[" + fb + "]");
        }
        if (cached != null && now - stamp < CACHE) {
            return cached;
        }
        return fb;
    }

    private static String fromSession(Context context) {
        try {
            Object svc = context.getSystemService("media_session");
            if (!(svc instanceof MediaSessionManager)) {
                Dump.line("SP no service");
                return null;
            }
            List<MediaController> list =
                    ((MediaSessionManager) svc).getActiveSessions((ComponentName) null);
            if (list == null) {
                Dump.line("SP no session");
                return null;
            }
            StringBuilder sb = new StringBuilder("SP sessions n=" + list.size());
            int seen = 0;
            for (MediaController mc : list) {
                if (seen++ < 6) {
                    sb.append(' ').append(mc.getPackageName());
                }
            }
            Dump.line(sb.toString());
            for (MediaController mc : list) {
                if (!Config.isMusicPackage(mc.getPackageName())) {
                    continue;
                }
                MediaMetadata md = mc.getMetadata();
                String t = md == null ? null
                        : text(md.getText(MediaMetadata.METADATA_KEY_TITLE));
                String a = md == null ? null
                        : text(md.getText(MediaMetadata.METADATA_KEY_ARTIST));
                Dump.line("SP session " + mc.getPackageName() + " T=[" + t + "] A=[" + a + "]");
                if (t != null && !t.isEmpty() && !lyric(t)) {
                    return t;
                }
            }
        } catch (Throwable t) {
            Dump.line("SP session fail " + t);
        }
        return null;
    }

    private static String fromNotification(Context context) {
        try {
            Object svc = context.getSystemService("notification");
            if (!(svc instanceof NotificationManager)) {
                return null;
            }
            StatusBarNotification[] all =
                    ((NotificationManager) svc).getActiveNotifications();
            if (all == null) {
                Dump.line("SP no notif");
                return null;
            }
            int logged = 0;
            for (StatusBarNotification sbn : all) {
                String pkg = sbn.getPackageName();
                Notification n = sbn.getNotification();
                if (n == null || n.extras == null) {
                    continue;
                }
                String t = text(n.extras.getCharSequence(Notification.EXTRA_TITLE));
                String x = text(n.extras.getCharSequence(Notification.EXTRA_TEXT));
                String s = text(n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
                boolean music = Config.isMusicPackage(pkg);
                if (!music) {
                    continue;
                }
                if (logged++ < 8) {
                    Dump.line("SP n " + pkg + " T=[" + t + "] X=[" + x + "] S=[" + s + "]");
                }
                String pick = pick(pkg, t, x, s);
                if (!pick.isEmpty() && !lyric(pick)) {
                    return pick;
                }
            }
        } catch (Throwable t) {
            Dump.line("SP notif fail " + t);
        }
        return null;
    }

    private static String pick(String pkg, String t, String x, String s) {
        if ("com.kugou.android".equals(pkg) || "com.kugou.android.lite".equals(pkg)) {
            if (!s.isEmpty() && !lyric(s)) {
                return s;
            }
            if (!x.isEmpty() && !lyric(x)) {
                return x;
            }
            return t;
        }
        if (!t.isEmpty()) {
            return t;
        }
        if (!x.isEmpty()) {
            return x;
        }
        return s;
    }

    private static boolean lyric(String s) {
        if (s.length() > 24) {
            return true;
        }
        return s.contains("，") || s.contains("。") || s.contains("！") || s.contains("？")
                || s.contains("、") || s.contains("；");
    }

    private static String text(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
