package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class EventType(val emoji: String, val labelFa: String, val labelAr: String, val labelEn: String) {
    BIRTHDAY("🎂", "تولد", "عيد ميلاد", "Birthday"),
    WEDDING("💍", "سالگرد ازدواج", "ذكرى الزواج", "Wedding"),
    ANNIVERSARY("💐", "سالگرد", "ذكرى سنوية", "Anniversary"),
    REMINDER("⏰", "قرار/یادآوری", "موعد/تذكير", "Reminder"),
    CUSTOM("✨", "سفارشی", "مخصص", "Custom");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromWire(value: String): EventType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CUSTOM
    }
}

enum class EventCalendar(val labelFa: String, val labelAr: String, val labelEn: String) {
    JALALI("شمسی", "شمسي", "Jalali"),
    HIJRI("قمری", "هجري", "Hijri"),
    GREGORIAN("میلادی", "ميلادي", "Gregorian");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromWire(value: String): EventCalendar =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: JALALI
    }
}

enum class EventRepeat(val wire: String, val labelFa: String, val labelAr: String, val labelEn: String) {
    NONE("none", "بدون تکرار", "بدون تكرار", "No repeat"),
    MONTHLY("monthly", "هر ماه", "كل شهر", "Every month"),
    YEARLY("yearly", "هر سال", "كل سنة", "Every year");

    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ARABIC -> labelAr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromWire(value: String): EventRepeat =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
                ?: NONE
    }
}

@Immutable
data class PersonalEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: EventType = EventType.REMINDER,
    val calendar: EventCalendar = EventCalendar.JALALI,
    val month: Int,
    val day: Int,
    val year: Int,
    val repeat: EventRepeat = EventRepeat.NONE,
    val time: String? = null,
    val remindDayBefore: Boolean = false,
    val note: String = ""
)

@Immutable
data class MatchedPersonalEvent(
    val event: PersonalEvent,
    val ageOrCount: Int?
)

class EventsRepository(
    context: Context,
    private val db: MahnegarDatabase = MahnegarDatabase.getInstance(context)
) {

    init {
        db.migrateLegacyEventsIfNeeded(context)
    }

    private val _eventsFlow = MutableStateFlow(db.loadAllEvents())
    val eventsFlow: StateFlow<List<PersonalEvent>> = _eventsFlow.asStateFlow()

    fun reloadFromDatabase() {
        _eventsFlow.value = db.loadAllEvents()
    }

    fun upsertEvent(event: PersonalEvent) {
        val clean = InputSanitizer.sanitizeEvent(event) ?: return
        db.upsertEvent(clean)
        val current = _eventsFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == clean.id }
        if (idx >= 0) {
            current[idx] = clean
        } else {
            current.add(clean)
        }
        _eventsFlow.value = current
    }

    fun deleteEvent(id: String) {
        val safeId = id.trim()
        if (safeId.isEmpty()) return
        db.deleteEventById(safeId)
        _eventsFlow.value = _eventsFlow.value.filterNot { it.id == safeId }
    }

    fun exportAsJsonArray(): JSONArray {
        val arr = JSONArray()
        _eventsFlow.value.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("title", ev.title)
                    put("type", ev.type.name.lowercase())
                    put("calendar", ev.calendar.name.lowercase())
                    put("month", ev.month)
                    put("day", ev.day)
                    put("year", ev.year)
                    put("repeat", ev.repeat.wire)
                    if (!ev.time.isNullOrBlank()) put("time", ev.time)
                    if (ev.remindDayBefore) put("remindDayBefore", true)
                    if (ev.note.isNotBlank()) put("note", ev.note)
                }
            )
        }
        return arr
    }

    fun importFromJsonArray(arr: JSONArray): Int {
        val maxItems = arr.length().coerceAtMost(InputSanitizer.MAX_IMPORT_ITEMS)
        val parsedBatch = mutableListOf<PersonalEvent>()
        val merged = _eventsFlow.value.associateBy { it.id }.toMutableMap()
        for (i in 0 until maxItems) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsed = parseSingleEvent(obj) ?: continue
            parsedBatch.add(parsed)
            merged[parsed.id] = parsed
        }
        if (parsedBatch.isEmpty()) return 0
        val count = db.importEventsBatch(parsedBatch)
        _eventsFlow.value = merged.values.toList()
        return count
    }

    companion object {
        private fun escapeJsonString(s: String): String = buildString(s.length + 8) {
            append('"')
            for (ch in s) {
                when (ch) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
            append('"')
        }

        private fun splitTopLevelJsonObjects(arrayText: String): List<String> {
            val trimmed = arrayText.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val objects = mutableListOf<String>()
            var depth = 0
            var inString = false
            var escaped = false
            var objStart = -1
            for (i in trimmed.indices) {
                val c = trimmed[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inString = !inString
                    continue
                }
                if (inString) continue
                if (c == '{') {
                    if (depth == 0) objStart = i
                    depth++
                } else if (c == '}') {
                    depth--
                    if (depth == 0 && objStart >= 0) {
                        objects.add(trimmed.substring(objStart, i + 1))
                        objStart = -1
                    }
                }
            }
            return objects
        }

        private fun parseFlatJsonObject(objText: String): Map<String, String> {
            val result = mutableMapOf<String, String>()
            var i = 0
            val n = objText.length
            fun skipWs() {
                while (i < n && objText[i].isWhitespace()) i++
            }
            fun readQuoted(): String? {
                if (i >= n || objText[i] != '"') return null
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = objText[i++]
                    if (c == '\\' && i < n) {
                        when (val esc = objText[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            else -> sb.append(esc)
                        }
                    } else if (c == '"') {
                        return sb.toString()
                    } else {
                        sb.append(c)
                    }
                }
                return null
            }
            skipWs()
            if (i < n && objText[i] == '{') i++
            while (i < n) {
                skipWs()
                if (i < n && objText[i] == '}') break
                if (i < n && objText[i] == ',') {
                    i++
                    continue
                }
                val key = readQuoted() ?: break
                skipWs()
                if (i < n && objText[i] == ':') i++
                skipWs()
                if (i >= n) break
                val value = if (objText[i] == '"') {
                    readQuoted().orEmpty()
                } else {
                    val start = i
                    while (i < n && objText[i] != ',' && objText[i] != '}') i++
                    objText.substring(start, i).trim()
                }
                result[key] = value
            }
            return result
        }

        fun parseEventsJsonArray(raw: String): List<PersonalEvent> {
            if (raw.toByteArray(Charsets.UTF_8).size > InputSanitizer.MAX_IMPORT_BYTES) {
                return emptyList()
            }
            return splitTopLevelJsonObjects(raw)
                .take(InputSanitizer.MAX_IMPORT_ITEMS)
                .mapNotNull { objStr ->
                    val map = parseFlatJsonObject(objStr)
                    val candidate = PersonalEvent(
                        id = InputSanitizer.sanitizeId(map["id"]),
                        title = map["title"].orEmpty(),
                        type = EventType.fromWire(map["type"] ?: "custom"),
                        calendar = EventCalendar.fromWire(map["calendar"] ?: "jalali"),
                        month = (map["month"]?.toIntOrNull() ?: 1).coerceIn(1, 12),
                        day = (map["day"]?.toIntOrNull() ?: 1).coerceIn(1, 31),
                        year = map["year"]?.toIntOrNull() ?: 1405,
                        repeat = EventRepeat.fromWire(map["repeat"] ?: "none"),
                        time = map["time"],
                        remindDayBefore = map["remindDayBefore"]?.equals("true", ignoreCase = true) == true,
                        note = map["note"].orEmpty()
                    )
                    InputSanitizer.sanitizeEvent(candidate)
                }
        }

        private fun parseSingleEvent(obj: JSONObject): PersonalEvent? {
            val candidate = PersonalEvent(
                id = InputSanitizer.sanitizeId(obj.optString("id", "")),
                title = obj.optString("title", ""),
                type = EventType.fromWire(obj.optString("type", "custom")),
                calendar = EventCalendar.fromWire(obj.optString("calendar", "jalali")),
                month = obj.optInt("month", 1).coerceIn(1, 12),
                day = obj.optInt("day", 1).coerceIn(1, 31),
                year = obj.optInt("year", 1405),
                repeat = EventRepeat.fromWire(obj.optString("repeat", "none")),
                time = obj.optString("time", "").takeIf { it.isNotBlank() },
                remindDayBefore = obj.optBoolean("remindDayBefore", false),
                note = obj.optString("note", "")
            )
            return InputSanitizer.sanitizeEvent(candidate)
        }

        fun serializeEventsJsonArray(list: List<PersonalEvent>): String = buildString {
            append('[')
            list.forEachIndexed { idx, ev ->
                if (idx > 0) append(',')
                append('{')
                append("\"id\":").append(escapeJsonString(ev.id))
                append(",\"title\":").append(escapeJsonString(ev.title))
                append(",\"type\":").append(escapeJsonString(ev.type.name.lowercase()))
                append(",\"calendar\":").append(escapeJsonString(ev.calendar.name.lowercase()))
                append(",\"month\":").append(ev.month)
                append(",\"day\":").append(ev.day)
                append(",\"year\":").append(ev.year)
                append(",\"repeat\":").append(escapeJsonString(ev.repeat.wire))
                if (!ev.time.isNullOrBlank()) {
                    append(",\"time\":").append(escapeJsonString(ev.time))
                }
                if (ev.remindDayBefore) {
                    append(",\"remindDayBefore\":true")
                }
                if (ev.note.isNotBlank()) {
                    append(",\"note\":").append(escapeJsonString(ev.note))
                }
                append('}')
            }
            append(']')
        }

        /**
         * Matches a personal event against a candidate Jalali + Hijri + Gregorian day, handling edge cases:
         * - Day 30/31 in shorter months clamps to that month's last day.
         * - 30 Esfand / Feb 29 in a non-leap year clamps to 29 Esfand / Feb 28.
         * - Yearly events return elapsed year count (age / anniversary) when targetYear > originYear.
         */
        fun matchEventOnDate(
            event: PersonalEvent,
            jalali: JalaliDate,
            hijri: HijriDate,
            hijriType: HijriCalendarType,
            gregorian: GregorianDate = CalendarMath.jalaliToGregorian(jalali)
        ): MatchedPersonalEvent? {
            val ty: Int
            val tm: Int
            val td: Int
            val monthLen: Int
            when (event.calendar) {
                EventCalendar.JALALI -> {
                    ty = jalali.year
                    tm = jalali.month
                    td = jalali.day
                    monthLen = CalendarMath.jalaliMonthLength(ty, tm)
                }
                EventCalendar.HIJRI -> {
                    ty = hijri.year
                    tm = hijri.month
                    td = hijri.day
                    monthLen = CalendarMath.hijriMonthLength(ty, tm, hijriType)
                }
                EventCalendar.GREGORIAN -> {
                    ty = gregorian.year
                    tm = gregorian.month
                    td = gregorian.day
                    monthLen = CalendarMath.gregorianMonthLength(ty, tm)
                }
            }

            val clampedTargetDay = event.day.coerceIn(1, monthLen)

            return when (event.repeat) {
                EventRepeat.NONE -> {
                    if (ty == event.year && tm == event.month && td == clampedTargetDay) {
                        MatchedPersonalEvent(event, ageOrCount = null)
                    } else null
                }

                EventRepeat.MONTHLY -> {
                    val onOrAfterStartMonth = (ty > event.year) || (ty == event.year && tm >= event.month)
                    if (onOrAfterStartMonth && td == clampedTargetDay) {
                        MatchedPersonalEvent(event, ageOrCount = null)
                    } else null
                }

                EventRepeat.YEARLY -> {
                    if (ty >= event.year && tm == event.month && td == clampedTargetDay) {
                        val elapsed = (ty - event.year).takeIf { it > 0 }
                        MatchedPersonalEvent(event, ageOrCount = elapsed)
                    } else null
                }
            }
        }

        fun eventsForDate(
            allEvents: List<PersonalEvent>,
            jalali: JalaliDate,
            hijri: HijriDate,
            hijriType: HijriCalendarType,
            gregorian: GregorianDate = CalendarMath.jalaliToGregorian(jalali)
        ): List<MatchedPersonalEvent> {
            return allEvents.mapNotNull { ev -> matchEventOnDate(ev, jalali, hijri, hijriType, gregorian) }
        }

        fun formatMatchedLabel(
            matched: MatchedPersonalEvent,
            digitStyle: DigitStyle,
            language: AppLanguage
        ): String {
            val ev = matched.event
            val count = matched.ageOrCount
            if (count == null || count <= 0) return ev.title
            val num = CalendarMath.formatInt(count, digitStyle)
            return when (language) {
                AppLanguage.PERSIAN -> when (ev.type) {
                    EventType.BIRTHDAY -> "${ev.title} • تولد $num ساله"
                    EventType.WEDDING, EventType.ANNIVERSARY -> "${ev.title} • سالگرد $num ساله"
                    else -> "${ev.title} • $num ساله"
                }
                AppLanguage.ARABIC -> when (ev.type) {
                    EventType.BIRTHDAY -> "${ev.title} • العمر $num"
                    EventType.WEDDING, EventType.ANNIVERSARY -> "${ev.title} • الذكرى الـ$num"
                    else -> "${ev.title} • $num"
                }
                AppLanguage.ENGLISH -> when (ev.type) {
                    EventType.BIRTHDAY -> "${ev.title} • Age $num"
                    EventType.WEDDING, EventType.ANNIVERSARY -> "${ev.title} • ${num}y Anniversary"
                    else -> "${ev.title} • ${num}y"
                }
            }
        }

        fun findNextOccurrenceJdn(
            event: PersonalEvent,
            fromJdn: Int,
            hijriOffset: Int,
            hijriType: HijriCalendarType
        ): Int {
            for (delta in 0..400) {
                val candidateJdn = fromJdn + delta
                val j = CalendarMath.jdnToJalali(candidateJdn)
                val h = CalendarMath.jdnToHijri(candidateJdn, hijriOffset, hijriType)
                val g = CalendarMath.jdnToGregorian(candidateJdn)
                if (matchEventOnDate(event, j, h, hijriType, g) != null) {
                    return candidateJdn
                }
            }
            return when (event.calendar) {
                EventCalendar.JALALI -> {
                    val len = CalendarMath.jalaliMonthLength(event.year, event.month)
                    CalendarMath.jalaliToJdn(event.year, event.month, event.day.coerceIn(1, len))
                }
                EventCalendar.HIJRI -> {
                    val len = CalendarMath.hijriMonthLength(event.year, event.month, hijriType)
                    CalendarMath.hijriToJdn(event.year, event.month, event.day.coerceIn(1, len), hijriOffset, hijriType)
                }
                EventCalendar.GREGORIAN -> {
                    val len = CalendarMath.gregorianMonthLength(event.year, event.month)
                    CalendarMath.gregorianToJdn(event.year, event.month, event.day.coerceIn(1, len))
                }
            }
        }
    }
}
