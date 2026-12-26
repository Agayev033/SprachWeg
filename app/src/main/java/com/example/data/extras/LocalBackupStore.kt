package com.example.data.extras

import android.content.Context
import org.json.JSONObject

object LocalBackupStore {
    private val storeNames = listOf(
        "sprachweg_gamification",
        "sprachweg_extras",
        "sprachweg_polyglot_extras",
        "sprachweg_reader_state",
    )

    fun exportAllJson(context: Context): String {
        val root = JSONObject()
        root.put("format", "sprachweg_backup_v1")
        root.put("exportedAtMs", System.currentTimeMillis())
        val storesObj = JSONObject()
        storeNames.forEach { name ->
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val dump = JSONObject()
            prefs.all.forEach { (k, v) ->
                when (v) {
                    is Boolean -> dump.put(k, v)
                    is Int -> dump.put(k, v)
                    is Long -> dump.put(k, v)
                    is Float -> dump.put(k, v.toDouble())
                    is String -> dump.put(k, v)
                }
            }
            storesObj.put(name, dump)
        }
        root.put("stores", storesObj)
        return root.toString(2)
    }

    fun importAllJson(context: Context, jsonText: String): Result<Int> = runCatching {
        val root = JSONObject(jsonText)
        require(root.has("stores")) { "Not a valid SprachWeg backup file." }
        val storesObj = root.getJSONObject("stores")
        var keysRestored = 0
        storeNames.forEach { name ->
            val dump = storesObj.optJSONObject(name) ?: return@forEach
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            val it = dump.keys()
            while (it.hasNext()) {
                val key = it.next()
                val value = dump.get(key)
                when (value) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())
                    is String -> editor.putString(key, value)
                }
                keysRestored++
            }
            editor.apply()
        }
        keysRestored
    }
}
