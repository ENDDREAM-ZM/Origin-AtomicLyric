package com.enddream.atomiclyric;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

public final class MetaBus {
    public static final String ACTION = "com.dsh.atomiclyric.META";
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_ARTIST = "artist";
    private static final long TTL = 5L * 60L * 1000L;

    private static volatile String title = "";
    private static volatile String artist = "";
    private static volatile long at;
    private static volatile boolean registered;

    private MetaBus() {
    }

    public static void publish(Context ctx, CharSequence t, CharSequence a) {
        if (ctx == null || t == null) {
            return;
        }
        String ts = t.toString().trim();
        if (ts.isEmpty()) {
            return;
        }
        if (ts.equals(title) && System.currentTimeMillis() - at < 3000L) {
            return;
        }
        String as = a == null ? "" : a.toString().trim();
        Intent i = new Intent(ACTION);
        i.setPackage("com.vivo.systemuiplugin");
        i.putExtra(EXTRA_TITLE, ts);
        i.putExtra(EXTRA_ARTIST, as);
        try {
            ctx.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void register(Context ctx) {
        if (registered || ctx == null) {
            return;
        }
        registered = true;
        try {
            IntentFilter f = new IntentFilter(ACTION);
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    accept(i);
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
            } else {
                ctx.registerReceiver(r, f);
            }
            Dump.line("RX registered");
        } catch (Throwable t) {
            Dump.line("RX register fail " + t);
        }
    }

    private static synchronized void accept(Intent i) {
        try {
            String t = i.getStringExtra(EXTRA_TITLE);
            String a = i.getStringExtra(EXTRA_ARTIST);
            if (t == null) {
                t = "";
            }
            if (t.startsWith("__")) {
                Dump.line("RX " + t);
                return;
            }
            if (t.isEmpty()) {
                return;
            }
            if (t.equals(title) && a != null && a.equals(artist)) {
                at = System.currentTimeMillis();
                return;
            }
            title = t;
            artist = a == null ? "" : a;
            at = System.currentTimeMillis();
            Dump.line("RX title=[" + t + "] artist=[" + artist + "]");
        } catch (Throwable ignored) {
        }
    }

    public static boolean fresh() {
        return at > 0 && System.currentTimeMillis() - at < TTL;
    }

    public static String title() {
        return fresh() ? title : "";
    }

    public static String artist() {
        return fresh() ? artist : "";
    }
}
