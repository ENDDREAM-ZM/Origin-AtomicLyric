package com.enddream.atomiclyric;

import android.content.ContentResolver;
import android.provider.Settings;

public final class SettingsHelper {
    private SettingsHelper() {
    }

    static int get(ContentResolver cr, String key, int def) {
        try {
            return Settings.Global.getInt(cr, key, def);
        } catch (Throwable t) {
            return def;
        }
    }

    static String get(ContentResolver cr, String key, String def) {
        try {
            String v = Settings.Global.getString(cr, key);
            return v == null ? def : v;
        } catch (Throwable t) {
            return def;
        }
    }

    static boolean put(ContentResolver cr, String key, int value) {
        try {
            Settings.Global.putInt(cr, key, value);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean put(ContentResolver cr, String key, String value) {
        try {
            Settings.Global.putString(cr, key, value);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
