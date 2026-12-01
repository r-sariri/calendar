package com.example.data

import android.content.Context
import com.example.calendar.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class NotesRepository(context: Context) {

    private val prefs = context.getSharedPreferences("banoo_daily_notes", Context.MODE_PRIVATE)

    private val _notesFlow = MutableStateFlow(loadAllNotes())
    val notesFlow: StateFlow<Map<String, String>> = _notesFlow.asStateFlow()

    private fun loadAllNotes(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(KEY_PREFIX) && v is String && v.isNotBlank()) {
                result[k] = v
            }
        }
        return result
    }

    fun saveNote(date: JalaliDate, text: String) {
        val key = keyFor(date)
        val trimmed = text.trimEnd()
        if (trimmed.isBlank()) {
            deleteNote(date)
            return
        }
        prefs.edit().putString(key, text).apply()
        _notesFlow.value = _notesFlow.value.toMutableMap().apply {
            put(key, text)
        }
    }

    fun deleteNote(date: JalaliDate) {
        val key = keyFor(date)
        prefs.edit().remove(key).apply()
        _notesFlow.value = _notesFlow.value.toMutableMap().apply {
            remove(key)
        }
    }

    fun getNote(date: JalaliDate): String = _notesFlow.value[keyFor(date)].orEmpty()

    fun hasNote(date: JalaliDate): Boolean = !_notesFlow.value[keyFor(date)].isNullOrBlank()

    fun exportAsJson(): String {
        val obj = JSONObject()
        _notesFlow.value.toSortedMap().forEach { (k, v) ->
            if (v.isNotBlank()) obj.put(k, v)
        }
        return obj.toString(2)
    }

    fun importFromJson(jsonText: String): Int {
        val obj = JSONObject(jsonText)
        val editor = prefs.edit()
        val updated = _notesFlow.value.toMutableMap()
        var importedCount = 0
        val keys = obj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val value = obj.optString(rawKey, "")
            if (value.isNotBlank()) {
                val normalizedKey = if (rawKey.startsWith(KEY_PREFIX)) rawKey else "$KEY_PREFIX$rawKey"
                editor.putString(normalizedKey, value)
                updated[normalizedKey] = value
                importedCount++
            }
        }
        editor.apply()
        _notesFlow.value = updated
        return importedCount
    }

    companion object {
        private const val KEY_PREFIX = "note:"

        fun keyFor(date: JalaliDate): String =
            "$KEY_PREFIX%04d-%02d-%02d".format(date.year, date.month, date.day)

        fun parseKey(key: String): JalaliDate? {
            if (!key.startsWith(KEY_PREFIX)) return null
            val parts = key.removePrefix(KEY_PREFIX).split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return JalaliDate(y, m, d)
        }

        fun sortNotes(notesMap: Map<String, String>): List<Pair<JalaliDate, String>> {
            return notesMap.entries
                .mapNotNull { (k, v) ->
                    if (v.isBlank()) null else parseKey(k)?.let { date -> date to v }
                }
                .sortedWith(compareBy({ it.first.year }, { it.first.month }, { it.first.day }))
        }
    }
}
