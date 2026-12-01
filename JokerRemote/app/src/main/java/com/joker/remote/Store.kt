package com.joker.remote

import android.content.Context
import org.json.JSONObject

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("joker", Context.MODE_PRIVATE)

    var hubIp: String
        get() = p.getString("hubIp", "") ?: ""
        set(v) = p.edit().putString("hubIp", v).apply()
    var hubType: Int
        get() = p.getInt("hubType", 0)
        set(v) = p.edit().putInt("hubType", v).apply()
    var hubMac: String
        get() = p.getString("hubMac", "") ?: ""
        set(v) = p.edit().putString("hubMac", v).apply()
    var useBuiltIn: Boolean
        get() = p.getBoolean("useBuiltIn", false)
        set(v) = p.edit().putBoolean("useBuiltIn", v).apply()
    var current: String
        get() = p.getString("current", "رسيفر 1") ?: "رسيفر 1"
        set(v) = p.edit().putString("current", v).apply()

    private fun load(): JSONObject = try {
        JSONObject(p.getString("profiles", "{}") ?: "{}")
    } catch (_: Exception) { JSONObject() }

    fun profileNames(): List<String> {
        val j = load()
        val l = j.keys().asSequence().toMutableList()
        if (current !in l) l.add(0, current)
        return l
    }

    fun codes(profile: String): Map<String, String> {
        val j = load().optJSONObject(profile) ?: return emptyMap()
        return j.keys().asSequence().associateWith { j.getString(it) }
    }

    fun putCode(profile: String, button: String, hex: String) {
        val j = load()
        val o = j.optJSONObject(profile) ?: JSONObject()
        o.put(button, hex)
        j.put(profile, o)
        p.edit().putString("profiles", j.toString()).apply()
    }

    fun removeCode(profile: String, button: String) {
        val j = load()
        j.optJSONObject(profile)?.remove(button)
        p.edit().putString("profiles", j.toString()).apply()
    }

    fun ensureProfile(name: String) {
        val j = load()
        if (!j.has(name)) {
            j.put(name, JSONObject())
            p.edit().putString("profiles", j.toString()).apply()
        }
    }

    fun deleteProfile(name: String) {
        val j = load()
        j.remove(name)
        p.edit().putString("profiles", j.toString()).apply()
    }
}
