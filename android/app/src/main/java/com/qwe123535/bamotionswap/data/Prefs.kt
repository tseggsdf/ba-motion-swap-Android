package com.qwe123535.bamotionswap.data

import android.content.Context
import android.content.SharedPreferences

/** Small settings store backed by SharedPreferences. */
class Prefs(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("ba-viewer", Context.MODE_PRIVATE)

    var theme: String
        get() = sp.getString("theme", "dark") ?: "dark"
        set(v) = sp.edit().putString("theme", v).apply()

    var toonShading: Boolean
        get() = sp.getBoolean("toon", true)
        set(v) = sp.edit().putBoolean("toon", v).apply()

    var outlines: Boolean
        get() = sp.getBoolean("outlines", true)
        set(v) = sp.edit().putBoolean("outlines", v).apply()

    var groundShadow: Boolean
        get() = sp.getBoolean("shadow", true)
        set(v) = sp.edit().putBoolean("shadow", v).apply()

    var haloMode: Int
        get() = sp.getInt("halo", 0)
        set(v) = sp.edit().putInt("halo", v).apply()

    var headgearMode: Int
        get() = sp.getInt("headgear", 0)
        set(v) = sp.edit().putInt("headgear", v).apply()

    var propsMode: Int
        get() = sp.getInt("props", 0)
        set(v) = sp.edit().putInt("props", v).apply()

    var mouthEnabled: Boolean
        get() = sp.getBoolean("mouth", true)
        set(v) = sp.edit().putBoolean("mouth", v).apply()

    var keepCamera: Boolean
        get() = sp.getBoolean("keepCamera", true)
        set(v) = sp.edit().putBoolean("keepCamera", v).apply()

    var background: Int
        get() = sp.getInt("background", 0xFF0E1420.toInt())
        set(v) = sp.edit().putInt("background", v).apply()

    /** 上次选的 3D 环境（家具 id）与摆放参数，下次启动时恢复。 */
    var environmentId: String?
        get() = sp.getString("envId", null)
        set(v) { sp.edit().putString("envId", v).apply() }

    var envYaw: Float
        get() = sp.getFloat("envYaw", 0f)
        set(v) = sp.edit().putFloat("envYaw", v).apply()

    var envScale: Float
        get() = sp.getFloat("envScale", 1f)
        set(v) = sp.edit().putFloat("envScale", v).apply()

    var envLift: Float
        get() = sp.getFloat("envLift", 0f)
        set(v) = sp.edit().putFloat("envLift", v).apply()

    var speed: Float
        get() = sp.getFloat("speed", 1f)
        set(v) = sp.edit().putFloat("speed", v).apply()

    var loop: Boolean
        get() = sp.getBoolean("loop", true)
        set(v) = sp.edit().putBoolean("loop", v).apply()

    var favorites: Set<String>
        get() = sp.getStringSet("favorites", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("favorites", v).apply()

    var recents: List<String>
        get() = (sp.getString("recents", "") ?: "").split("\n").filter { it.isNotEmpty() }
        set(v) = sp.edit().putString("recents", v.take(20).joinToString("\n")).apply()

    var lastModel: String?
        get() = sp.getString("lastModel", null)
        set(v) = sp.edit().putString("lastModel", v).apply()

    var lastMotion: String?
        get() = sp.getString("lastMotion", null)
        set(v) = sp.edit().putString("lastMotion", v).apply()
}
