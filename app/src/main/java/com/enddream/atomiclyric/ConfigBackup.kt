package com.enddream.atomiclyric

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import org.json.JSONObject
import java.lang.reflect.Field

object ConfigBackup {
    private const val VERSION = 1
    private const val NONE = Int.MIN_VALUE

    fun export(context: Context): String {
        val cr = context.contentResolver
        val values = JSONObject()
        for (key in keys()) {
            val v = read(cr, key)
            if (v != null) {
                values.put(key, v)
            }
        }
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("values", values)
        return root.toString(2)
    }

    fun restore(context: Context, text: String): Int {
        val root = JSONObject(text)
        val values = root.optJSONObject("values") ?: return 0
        val cr = context.contentResolver
        var count = 0
        for (key in values.keys()) {
            if (!isKey(key)) {
                continue
            }
            val v = values.opt(key)
            try {
                when (v) {
                    is Number -> Settings.Global.putInt(cr, key, v.toInt())
                    is String -> Settings.Global.putString(cr, key, v)
                    is Boolean -> Settings.Global.putInt(cr, key, if (v) 1 else 0)
                    else -> continue
                }
                count++
            } catch (_: Throwable) {
            }
        }
        return count
    }

    private fun keys(): List<String> {
        val out = ArrayList<String>()
        try {
            for (f: Field in Config::class.java.fields) {
                if (!f.name.startsWith("KEY_") || f.type != String::class.java) {
                    continue
                }
                val v = f.get(null) as? String ?: continue
                out.add(v)
            }
        } catch (_: Throwable) {
        }
        return out
    }

    private fun isKey(key: String): Boolean = keys().contains(key)

    private fun read(cr: ContentResolver, key: String): Any? {
        return try {
            val i = Settings.Global.getInt(cr, key, NONE)
            if (i != NONE) {
                return i
            }
            val s = Settings.Global.getString(cr, key)
            if (s != null) {
                return s
            }
            val l = Settings.Global.getLong(cr, key, Long.MIN_VALUE)
            if (l != Long.MIN_VALUE) l else null
        } catch (_: Throwable) {
            null
        }
    }
}
