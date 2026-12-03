package com.example.data

import android.content.Context
import com.example.calendar.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class NotesRepository(
    context: Context,
    private val db: MahnegarDatabase = MahnegarDatabase.getInstance(context)
) {

    init {
        db.migrateLegacyNotesIfNeeded(context)
    }

    private val _notesFlow = MutableStateFlow(db.loadAllNotes())
    val notesFlow: StateFlow<Map<String, String>> = _notesFlow.asStateFlow()

    fun reloadFromDatabase() {
        _notesFlow.value = db.loadAllNotes()
    }

    fun saveNote(date: JalaliDate, text: String) {
        val key = keyFor(date)
        val sanitized = InputSanitizer.sanitizeNote(text)
        if (sanitized.isBlank()) {
            deleteNote(date)
            return
        }
        db.upsertNote(date, sanitized)
        _notesFlow.value = _notesFlow.value.toMutableMap().apply {
            put(key, sanitized)
        }
    }

    fun deleteNote(date: JalaliDate) {
        val key = keyFor(date)
        db.deleteNoteByKey(key)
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
        if (jsonText.toByteArray(Charsets.UTF_8).size > InputSanitizer.MAX_IMPORT_BYTES) {
            return 0
        }
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return 0
        val toPersist = mutableListOf<Pair<JalaliDate, String>>()
        val updated = _notesFlow.value.toMutableMap()
        val keys = obj.keys()
        while (keys.hasNext() && toPersist.size < InputSanitizer.MAX_IMPORT_ITEMS) {
            val rawKey = keys.next()
            val normalizedKey = if (rawKey.startsWith(KEY_PREFIX)) rawKey else "$KEY_PREFIX$rawKey"
            val parsedDate = parseKey(normalizedKey) ?: continue
            val rawValue = obj.opt(rawKey) as? String ?: continue
            val sanitizedValue = InputSanitizer.sanitizeNote(rawValue)
            if (sanitizedValue.isNotBlank()) {
                toPersist.add(parsedDate to sanitizedValue)
                updated[keyFor(parsedDate)] = sanitizedValue
            }
        }
        if (toPersist.isEmpty()) return 0
        val count = db.importNotesBatch(toPersist)
        _notesFlow.value = updated
        return count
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
            if (y !in 1200..1600 || m !in 1..12 || d !in 1..31) return null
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
