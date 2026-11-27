package com.ziracode.calculator

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A finished calculation, stored only on this phone. */
data class HistoryEntry(val expression: String, val value: Double, val time: Long)

/**
 * History of the last calculations.
 *
 * It is stored in the app's private preferences: nothing ever leaves the
 * phone (and the file is excluded from backups, see data_extraction_rules.xml).
 */
object History {

    // Persisted names: frozen once the app is on Play. Renaming them would
    // wipe users' data on update (PREFS_NAME also appears in data_extraction_rules.xml).
    private const val PREFS_NAME = "history"
    private const val KEY = "entries"
    private const val JSON_EXPRESSION = "expr"
    private const val JSON_VALUE = "value"
    private const val JSON_TIME = "time"
    private const val MAX_ENTRIES = 100

    fun load(context: Context): MutableList<HistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY, null) ?: return mutableListOf()
        return try {
            val array = JSONArray(json)
            val list = ArrayList<HistoryEntry>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    HistoryEntry(
                        obj.getString(JSON_EXPRESSION),
                        obj.getDouble(JSON_VALUE),
                        obj.getLong(JSON_TIME)
                    )
                )
            }
            list
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun save(context: Context, entries: List<HistoryEntry>) {
        val array = JSONArray()
        for (e in entries.take(MAX_ENTRIES)) {
            array.put(
                JSONObject()
                    .put(JSON_EXPRESSION, e.expression)
                    .put(JSON_VALUE, e.value)
                    .put(JSON_TIME, e.time)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, array.toString())
            .apply()
    }

    /** Adds an entry at the very top; if it repeats the last one, refreshes its time. */
    fun add(context: Context, expression: String, value: Double) {
        val list = load(context)
        val now = System.currentTimeMillis()
        if (list.isNotEmpty() && list[0].expression == expression) {
            list[0] = HistoryEntry(expression, value, now)
        } else {
            list.add(0, HistoryEntry(expression, value, now))
        }
        while (list.size > MAX_ENTRIES) list.removeAt(list.size - 1)
        save(context, list)
    }
}
