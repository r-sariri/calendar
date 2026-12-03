package com.example.data

import java.util.UUID

/**
 * Centralized input validation & sanitization helpers enforcing OWASP MASVS
 * input bounds, character hygiene, and import payload limits.
 */
object InputSanitizer {
    const val MAX_NOTE_LENGTH = 4000
    const val MAX_EVENT_TITLE_LENGTH = 120
    const val MAX_EVENT_NOTE_LENGTH = 1000
    const val MAX_CITY_QUERY_LENGTH = 60
    const val MAX_IMPORT_BYTES = 512 * 1024
    const val MAX_IMPORT_ITEMS = 1000

    private val TIME_HH_MM_REGEX = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")
    private val ID_SAFE_REGEX = Regex("^[A-Za-z0-9_-]{1,64}$")

    fun stripUnsafeControlChars(input: String, preserveNewlines: Boolean): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            val isBidiOverride = code in 0x202A..0x202E
            val isNullOrUnsafeCtrl = when {
                code == 0x00 || code == 0x7F -> true
                ch == '\n' || ch == '\t' -> !preserveNewlines
                ch == '\r' -> false // normalized below
                code < 0x20 -> true
                else -> false
            }
            if (!isNullOrUnsafeCtrl && !isBidiOverride) {
                if (ch == '\r') {
                    if (preserveNewlines) sb.append('\n')
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    fun sanitizeNote(raw: String): String {
        val cleaned = stripUnsafeControlChars(raw, preserveNewlines = true)
            .replace(Regex("\n{3,}"), "\n\n")
            .trimEnd()
        return if (cleaned.length > MAX_NOTE_LENGTH) cleaned.take(MAX_NOTE_LENGTH) else cleaned
    }

    fun sanitizeSingleLine(raw: String, maxLen: Int): String {
        val cleaned = stripUnsafeControlChars(raw, preserveNewlines = false)
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length > maxLen) cleaned.take(maxLen) else cleaned
    }

    fun sanitizeSearchQuery(raw: String): String =
        sanitizeSingleLine(raw, MAX_CITY_QUERY_LENGTH)

    fun sanitizeTimeHHmm(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = stripUnsafeControlChars(raw, preserveNewlines = false).trim()
        val match = TIME_HH_MM_REGEX.matchEntire(cleaned) ?: return null
        val h = match.groupValues[1].toInt()
        val m = match.groupValues[2].toInt()
        return "%02d:%02d".format(h, m)
    }

    fun sanitizeId(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (ID_SAFE_REGEX.matches(trimmed)) trimmed else UUID.randomUUID().toString()
    }

    fun sanitizeCoordinates(lat: Double, lon: Double): Pair<Double, Double>? {
        if (!lat.isFinite() || !lon.isFinite()) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }

    fun sanitizeEvent(event: PersonalEvent): PersonalEvent? {
        val title = sanitizeSingleLine(event.title, MAX_EVENT_TITLE_LENGTH)
        if (title.isBlank()) return null
        val note = sanitizeNote(event.note).let {
            if (it.length > MAX_EVENT_NOTE_LENGTH) it.take(MAX_EVENT_NOTE_LENGTH) else it
        }
        val yearRange = if (event.calendar == EventCalendar.GREGORIAN) 1900..2100 else 1200..1600
        return event.copy(
            id = sanitizeId(event.id),
            title = title,
            month = event.month.coerceIn(1, 12),
            day = event.day.coerceIn(1, 31),
            year = event.year.coerceIn(yearRange.first, yearRange.last),
            time = sanitizeTimeHHmm(event.time),
            note = note
        )
    }

    fun sanitizeCountdown(countdown: PinnedCountdown): PinnedCountdown? {
        val title = sanitizeSingleLine(countdown.title, 100)
        if (title.isBlank()) return null
        val yearRange = if (countdown.calType == EventCalendar.GREGORIAN) 1900..2100 else 1200..1600
        return countdown.copy(
            id = sanitizeId(countdown.id),
            title = title,
            month = countdown.month.coerceIn(1, 12),
            day = countdown.day.coerceIn(1, 31),
            year = countdown.year.coerceIn(yearRange.first, yearRange.last),
            sourceEventId = countdown.sourceEventId?.let { sanitizeId(it) },
            createdAt = countdown.createdAt.coerceAtLeast(0L)
        )
    }
}
