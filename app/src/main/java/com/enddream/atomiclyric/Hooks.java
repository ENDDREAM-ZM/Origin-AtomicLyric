package com.enddream.atomiclyric;

import android.app.Notification;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Parcelable;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;

public final class Hooks {
    private static final long BEAT = 15000L;
    private static final long META_HOLD = 10000L;

    private static String pkg = "";
    private static boolean hooked;
    private static volatile boolean helloDone;
    private static volatile boolean playing;
    private static volatile String lastTitle = "";
    private static volatile String lastArtist = "";
    private static volatile long lastMetaAt;

    private Hooks() {
    }

    static synchronized void install(XposedModule m, ClassLoader cl, String packageName) {
        if (hooked) {
            return;
        }
        hooked = true;
        pkg = packageName == null ? "" : packageName;
        Logx.i("hooks for " + pkg + " process=" + android.os.Process.myPid());
        hookMedia(m, cl);
        hookNotify(m, cl);
        heartbeat();
        hello();
    }

    private static void hookMedia(XposedModule m, ClassLoader cl) {
        try {
            Class<?> ms = Class.forName("android.media.session.MediaSession", false, cl);
            Method setMeta = ms.getDeclaredMethod("setMetadata", MediaMetadata.class);
            m.hook(setMeta).intercept(chain -> {
                try {
                    Object arg = chain.getArg(0);
                    if (arg instanceof MediaMetadata) {
                        MediaMetadata md = (MediaMetadata) arg;
                        onMeta(md.getText(MediaMetadata.METADATA_KEY_TITLE),
                                md.getText(MediaMetadata.METADATA_KEY_ARTIST));
                    }
                } catch (Throwable t) {
                    Logx.e("meta publish", t);
                }
                return chain.proceed();
            });
            Logx.i("media hook ok");
        } catch (Throwable t) {
            Logx.e("media hook", t);
        }
        try {
            Class<?> ms = Class.forName("android.media.session.MediaSession", false, cl);
            Method setState = ms.getDeclaredMethod("setPlaybackState", PlaybackState.class);
            m.hook(setState).intercept(chain -> {
                try {
                    Object arg = chain.getArg(0);
                    if (arg instanceof PlaybackState) {
                        playing = ((PlaybackState) arg).getState() == PlaybackState.STATE_PLAYING;
                    }
                } catch (Throwable t) {
                    Logx.e("state hook", t);
                }
                return chain.proceed();
            });
            Logx.i("state hook ok");
        } catch (Throwable t) {
            Logx.e("state hook", t);
        }
    }

    private static void onMeta(CharSequence t, CharSequence a) {
        String title = t == null ? "" : t.toString().trim();
        String artist = a == null ? "" : a.toString().trim();
        if (title.isEmpty()) {
            return;
        }
        if (lyricInTitle() && isLyric(title)) {
            Dump.line("PUB meta lyric [" + title + "]");
            return;
        }
        lastTitle = title;
        lastArtist = artist;
        lastMetaAt = System.currentTimeMillis();
        Dump.line("PUB meta title=[" + title + "] artist=[" + artist + "]");
        MetaBus.publish(app(), title, artist);
    }

    private static void hookNotify(XposedModule m, ClassLoader cl) {
        try {
            Class<?> nm = Class.forName("android.app.NotificationManager", false, cl);
            int count = 0;
            for (Method mm : nm.getDeclaredMethods()) {
                if (!"notify".equals(mm.getName())) {
                    continue;
                }
                boolean has = false;
                for (Class<?> p : mm.getParameterTypes()) {
                    if (p == Notification.class) {
                        has = true;
                    }
                }
                if (!has) {
                    continue;
                }
                m.hook(mm).intercept(chain -> {
                    try {
                        Context ctx = null;
                        Notification n = null;
                        for (int i = 0; i < 5; i++) {
                            Object a;
                            try {
                                a = chain.getArg(i);
                            } catch (Throwable t) {
                                break;
                            }
                            if (a instanceof Context && ctx == null) {
                                ctx = (Context) a;
                            }
                            if (a instanceof Notification && n == null) {
                                n = (Notification) a;
                            }
                        }
                        if (n != null) {
                            onNotification(ctx, n);
                        }
                    } catch (Throwable t) {
                        Logx.e("notify hook", t);
                    }
                    return chain.proceed();
                });
                count++;
            }
            Logx.i("notify hooks " + count);
        } catch (Throwable t) {
            Logx.e("notify hook", t);
        }
    }

    private static void onNotification(Context ctx, Notification n) {
        Bundle e = n.extras;
        if (e == null) {
            return;
        }
        Parcelable token = e.getParcelable(Notification.EXTRA_MEDIA_SESSION);
        boolean media = token != null || Notification.CATEGORY_TRANSPORT.equals(n.category);
        if (!media) {
            return;
        }
        if (ctx == null) {
            ctx = app();
        }
        if (token instanceof MediaSession.Token && ctx != null) {
            if (fromController(ctx, (MediaSession.Token) token)) {
                return;
            }
        }
        if (System.currentTimeMillis() - lastMetaAt < META_HOLD) {
            return;
        }
        String t = text(e.getCharSequence(Notification.EXTRA_TITLE));
        String x = text(e.getCharSequence(Notification.EXTRA_TEXT));
        String s = text(e.getCharSequence(Notification.EXTRA_SUB_TEXT));
        Dump.line("NTF title=[" + t + "] text=[" + x + "] sub=[" + s + "]");
        String title = pickTitle(t, x, s);
        if (title.isEmpty() || isLyric(title)) {
            return;
        }
        MetaBus.publish(ctx, title, pickArtist(t, x, s));
    }

    private static boolean fromController(Context ctx, MediaSession.Token token) {
        try {
            android.media.session.MediaController mc =
                    new android.media.session.MediaController(ctx, token);
            PlaybackState ps = mc.getPlaybackState();
            if (ps != null) {
                playing = ps.getState() == PlaybackState.STATE_PLAYING;
            }
            MediaMetadata md = mc.getMetadata();
            if (md == null) {
                return false;
            }
            String title = text(md.getText(MediaMetadata.METADATA_KEY_TITLE));
            if (title.isEmpty() || (lyricInTitle() && isLyric(title))) {
                return false;
            }
            String artist = text(md.getText(MediaMetadata.METADATA_KEY_ARTIST));
            lastTitle = title;
            lastArtist = artist;
            lastMetaAt = System.currentTimeMillis();
            Dump.line("PUB token title=[" + title + "] artist=[" + artist + "]");
            MetaBus.publish(ctx, title, artist);
            return true;
        } catch (Throwable t) {
            Dump.line("PUB token fail " + t);
            return false;
        }
    }

    private static boolean lyricInTitle() {
        return "com.kugou.android".equals(pkg) || "com.kugou.android.lite".equals(pkg);
    }

    private static String pickTitle(String t, String x, String s) {
        if (lyricInTitle()) {
            if (!s.isEmpty() && !isLyric(s)) {
                return s;
            }
            if (!x.isEmpty() && !isLyric(x)) {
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

    private static String pickArtist(String t, String x, String s) {
        if (lyricInTitle()) {
            return t.equals(x) || t.equals(s) ? "" : t;
        }
        if (!x.isEmpty() && !x.equals(t)) {
            return x;
        }
        return s.equals(t) ? "" : s;
    }

    private static boolean isLyric(String s) {
        if (s.isEmpty()) {
            return false;
        }
        if (s.length() > 24) {
            return true;
        }
        return s.contains("，") || s.contains("。") || s.contains("！") || s.contains("？")
                || s.contains("、") || s.contains("；");
    }

    private static String text(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    private static void heartbeat() {
        Thread th = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(BEAT);
                } catch (InterruptedException e) {
                    return;
                }
                try {
                    if (!playing) {
                        continue;
                    }
                    String t = lastTitle;
                    if (t.isEmpty()) {
                        continue;
                    }
                    Context c = app();
                    if (c == null) {
                        continue;
                    }
                    lastMetaAt = System.currentTimeMillis();
                    MetaBus.publish(c, t, lastArtist);
                } catch (Throwable ignored) {
                }
            }
        }, "meta-beat");
        th.setDaemon(true);
        th.start();
    }

    private static void hello() {
        if (helloDone) {
            return;
        }
        helloDone = true;
        Thread th = new Thread(() -> {
            for (int i = 0; i < 30; i++) {
                Context c = app();
                if (c != null) {
                    MetaBus.publish(c, "__HELLO__ " + pkg, "");
                    Logx.i("hello sent " + pkg);
                    Dump.line("HELLO " + pkg + " pid=" + android.os.Process.myPid());
                    return;
                }
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException ignored) {
                }
            }
        }, "meta-hello");
        th.setDaemon(true);
        th.start();
    }

    private static Context app() {
        try {
            Object o = Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            if (o instanceof Context) {
                return (Context) o;
            }
        } catch (Throwable ignored) {
        }
        try {
            Object at = Class.forName("android.app.ActivityThread")
                    .getMethod("currentActivityThread").invoke(null);
            if (at != null) {
                Object o = at.getClass().getMethod("getSystemContext").invoke(at);
                if (o instanceof Context) {
                    return (Context) o;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
