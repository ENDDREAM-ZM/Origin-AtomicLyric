package com.enddream.atomiclyric;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public final class RestartHelper {
    public static final String SYSTEM_UI = "com.android.systemui";

    private RestartHelper() {
    }

    public static boolean root() {
        return exec("id") .contains("uid=0");
    }

    public static final String ISLAND = "com.android.systemui:island";

    public static String restartIsland() {
        StringBuilder sb = new StringBuilder();
        sb.append(exec("pkill -f " + ISLAND));
        sb.append(exec("pkill -f com.vivo.systemuiplugin"));
        return sb.toString().trim();
    }

    public static String restartSystemUi() {
        StringBuilder sb = new StringBuilder();
        sb.append(exec("pkill -f com.vivo.systemuiplugin"));
        sb.append(exec("pkill -f " + SYSTEM_UI));
        sb.append(exec("killall " + SYSTEM_UI));
        return sb.toString().trim();
    }

    public static String restartPackage(String pkg) {
        return exec("am force-stop " + pkg).trim();
    }

    public static List<String> installedMusicApps(Context ctx) {
        List<String> out = new ArrayList<>();
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : new String[]{"com.netease.cloudmusic", "com.tencent.qqmusic", "com.kugou.android"}) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                if (ai != null) {
                    out.add(pkg + "|" + pm.getApplicationLabel(ai));
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static String exec(String cmd) {
        StringBuilder sb = new StringBuilder();
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            p.waitFor();
        } catch (Throwable t) {
            sb.append("err:").append(t);
        } finally {
            if (p != null) {
                p.destroy();
            }
        }
        return sb.toString();
    }
}
