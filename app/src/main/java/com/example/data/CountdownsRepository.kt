package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class PinnedCountdown(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val calType: EventCalendar = EventCalendar.JALALI,
    val month: Int,
    val day: Int,
    val year: Int,
    val isRecurring: Boolean = true,
    val isHoliday: Boolean = false,
    val sourceEventId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun nextOccurrenceJdn(
        fromJdn: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
    ): Int? {
        if (!isRecurring) {
            val fixedJdn = exactJdnForYear(year, hijriOffset, hijriType)
            return if (fixedJdn >= fromJdn) fixedJdn else null
        }
        return when (calType) {
            EventCalendar.JALALI -> {
                val baseJ = CalendarMath.jdnToJalali(fromJdn)
                for (yOffset in 0..2) {
                    val candidateY = baseJ.year + yOffset
                    val len = CalendarMath.jalaliMonthLength(candidateY, month)
                    val jdn = CalendarMath.jalaliToJdn(candidateY, month, day.coerceIn(1, len))
                    if (jdn >= fromJdn) return jdn
                }
                null
            }
            EventCalendar.HIJRI -> {
                val baseH = CalendarMath.jdnToHijri(fromJdn, hijriOffset, hijriType)
                for (yOffset in 0..2) {
                    val candidateY = baseH.year + yOffset
                    val len = CalendarMath.hijriMonthLength(candidateY, month, hijriType)
                    val jdn = CalendarMath.hijriToJdn(candidateY, month, day.coerceIn(1, len), hijriOffset, hijriType)
                    if (jdn >= fromJdn) return jdn
                }
                null
            }
            EventCalendar.GREGORIAN -> {
                val baseG = CalendarMath.jdnToGregorian(fromJdn)
                for (yOffset in 0..2) {
                    val candidateY = baseG.year + yOffset
                    val len = CalendarMath.gregorianMonthLength(candidateY, month)
                    val jdn = CalendarMath.gregorianToJdn(candidateY, month, day.coerceIn(1, len))
                    if (jdn >= fromJdn) return jdn
                }
                null
            }
        }
    }

    fun daysRemaining(
        fromJdn: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
    ): Int? {
        val target = nextOccurrenceJdn(fromJdn, hijriOffset, hijriType) ?: return null
        return (target - fromJdn).coerceAtLeast(0)
    }

    fun progressFraction(
        fromJdn: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
    ): Float {
        val nextJdn = nextOccurrenceJdn(fromJdn, hijriOffset, hijriType) ?: return 1f
        if (nextJdn <= fromJdn) return 1f
        val daysLeft = nextJdn - fromJdn
        val span = if (isRecurring) {
            when (calType) {
                EventCalendar.JALALI -> {
                    val nj = CalendarMath.jdnToJalali(nextJdn)
                    val prevY = nj.year - 1
                    val prevLen = CalendarMath.jalaliMonthLength(prevY, month)
                    val prevJdn = CalendarMath.jalaliToJdn(prevY, month, day.coerceIn(1, prevLen))
                    (nextJdn - prevJdn).coerceIn(1, 366)
                }
                EventCalendar.HIJRI -> 354
                EventCalendar.GREGORIAN -> 365
            }
        } else {
            val createdDaysAgo = ((System.currentTimeMillis() - createdAt) / 86_400_000L).toInt().coerceAtLeast(0)
            (daysLeft + createdDaysAgo).coerceAtLeast(30)
        }
        return (1f - (daysLeft.toFloat() / span.toFloat())).coerceIn(0.04f, 1f)
    }

    private fun exactJdnForYear(
        targetYear: Int,
        hijriOffset: Int,
        hijriType: HijriCalendarType
    ): Int = when (calType) {
        EventCalendar.JALALI -> {
            val len = CalendarMath.jalaliMonthLength(targetYear, month)
            CalendarMath.jalaliToJdn(targetYear, month, day.coerceIn(1, len))
        }
        EventCalendar.HIJRI -> {
            val len = CalendarMath.hijriMonthLength(targetYear, month, hijriType)
            CalendarMath.hijriToJdn(targetYear, month, day.coerceIn(1, len), hijriOffset, hijriType)
        }
        EventCalendar.GREGORIAN -> {
            val len = CalendarMath.gregorianMonthLength(targetYear, month)
            CalendarMath.gregorianToJdn(targetYear, month, day.coerceIn(1, len))
        }
    }
}

@Immutable
data class ResolvedCountdown(
    val countdown: PinnedCountdown,
    val targetJdn: Int,
    val daysRemaining: Int,
    val progress: Float
)

enum class PinCountdownResult {
    ADDED,
    REMOVED,
    LIMIT_REACHED
}

class CountdownsRepository(
    context: Context,
    private val db: MahnegarDatabase = MahnegarDatabase.getInstance(context)
) {
    private val _countdownsFlow = MutableStateFlow(db.loadAllCountdowns())
    val countdownsFlow: StateFlow<List<PinnedCountdown>> = _countdownsFlow.asStateFlow()

    fun reloadFromDatabase() {
        _countdownsFlow.value = db.loadAllCountdowns()
    }

    fun isOccasionPinned(occ: CalendarOccasion): Boolean {
        val calType = occ.calendar.toEventCalendar()
        return _countdownsFlow.value.any {
            it.calType == calType &&
                it.month == occ.month &&
                it.day == occ.day &&
                (it.title == occ.titleFa || it.title == occ.titleAr || it.title == occ.titleEn)
        }
    }

    fun toggleOccasionPin(
        occ: CalendarOccasion,
        referenceJdn: Int,
        language: AppLanguage = AppLanguage.PERSIAN
    ): PinCountdownResult {
        val calType = occ.calendar.toEventCalendar()
        val existing = _countdownsFlow.value.firstOrNull {
            it.calType == calType &&
                it.month == occ.month &&
                it.day == occ.day &&
                (it.title == occ.titleFa || it.title == occ.titleAr || it.title == occ.titleEn)
        }
        if (existing != null) {
            removeCountdown(existing.id)
            return PinCountdownResult.REMOVED
        }
        if (_countdownsFlow.value.size >= MAX_PINNED_COUNTDOWNS) {
            return PinCountdownResult.LIMIT_REACHED
        }
        val refYear = when (calType) {
            EventCalendar.JALALI -> CalendarMath.jdnToJalali(referenceJdn).year
            EventCalendar.HIJRI -> CalendarMath.jdnToHijri(referenceJdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA).year
            EventCalendar.GREGORIAN -> CalendarMath.jdnToGregorian(referenceJdn).year
        }
        val pin = PinnedCountdown(
            id = "occ_${calType.name.lowercase()}_${occ.month}_${occ.day}_${occ.titleFa.hashCode().toUInt()}",
            title = occ.localizedTitle(language),
            calType = calType,
            month = occ.month,
            day = occ.day,
            year = refYear,
            isRecurring = true,
            isHoliday = occ.isHoliday
        )
        val clean = InputSanitizer.sanitizeCountdown(pin) ?: return PinCountdownResult.REMOVED
        db.upsertCountdown(clean)
        _countdownsFlow.value = _countdownsFlow.value + clean
        return PinCountdownResult.ADDED
    }

    fun addCustomCountdown(countdown: PinnedCountdown): PinCountdownResult {
        val clean = InputSanitizer.sanitizeCountdown(countdown) ?: return PinCountdownResult.REMOVED
        val existingIdx = _countdownsFlow.value.indexOfFirst { it.id == clean.id }
        if (existingIdx < 0 && _countdownsFlow.value.size >= MAX_PINNED_COUNTDOWNS) {
            return PinCountdownResult.LIMIT_REACHED
        }
        db.upsertCountdown(clean)
        val updated = _countdownsFlow.value.toMutableList()
        if (existingIdx >= 0) {
            updated[existingIdx] = clean
        } else {
            updated.add(clean)
        }
        _countdownsFlow.value = updated
        return PinCountdownResult.ADDED
    }

    fun removeCountdown(id: String) {
        val safeId = id.trim()
        if (safeId.isEmpty()) return
        db.deleteCountdownById(safeId)
        _countdownsFlow.value = _countdownsFlow.value.filterNot { it.id == safeId }
    }

    fun sortedResolvedCountdowns(
        fromJdn: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
    ): List<ResolvedCountdown> = resolveAndSort(_countdownsFlow.value, fromJdn, hijriOffset, hijriType)

    fun nearestResolvedCountdown(
        fromJdn: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
    ): ResolvedCountdown? = sortedResolvedCountdowns(fromJdn, hijriOffset, hijriType).firstOrNull()

    fun exportAsJsonArray(): JSONArray {
        val arr = JSONArray()
        _countdownsFlow.value.forEach { cd ->
            arr.put(
                JSONObject().apply {
                    put("id", cd.id)
                    put("title", cd.title)
                    put("calType", cd.calType.name.lowercase())
                    put("month", cd.month)
                    put("day", cd.day)
                    put("year", cd.year)
                    put("isRecurring", cd.isRecurring)
                    put("isHoliday", cd.isHoliday)
                    if (!cd.sourceEventId.isNullOrBlank()) put("sourceEventId", cd.sourceEventId)
                    put("createdAt", cd.createdAt)
                }
            )
        }
        return arr
    }

    companion object {
        const val MAX_PINNED_COUNTDOWNS = 5

        fun resolveAndSort(
            countdowns: List<PinnedCountdown>,
            fromJdn: Int,
            hijriOffset: Int = AppConstants.HIJRI_OFFSET,
            hijriType: HijriCalendarType = HijriCalendarType.UMALQURA
        ): List<ResolvedCountdown> {
            return countdowns.mapNotNull { cd ->
                val nextJdn = cd.nextOccurrenceJdn(fromJdn, hijriOffset, hijriType) ?: return@mapNotNull null
                val days = (nextJdn - fromJdn).coerceAtLeast(0)
                val progress = cd.progressFraction(fromJdn, hijriOffset, hijriType)
                ResolvedCountdown(
                    countdown = cd,
                    targetJdn = nextJdn,
                    daysRemaining = days,
                    progress = progress
                )
            }.sortedWith(compareBy({ it.daysRemaining }, { it.countdown.createdAt }))
        }

        fun parseJsonArray(arr: JSONArray): List<PinnedCountdown> {
            val out = mutableListOf<PinnedCountdown>()
            val limit = arr.length().coerceAtMost(MAX_PINNED_COUNTDOWNS)
            for (i in 0 until limit) {
                val obj = arr.optJSONObject(i) ?: continue
                val calType = EventCalendar.fromWire(obj.optString("calType", "jalali"))
                val candidate = PinnedCountdown(
                    id = InputSanitizer.sanitizeId(obj.optString("id", "")),
                    title = obj.optString("title", ""),
                    calType = calType,
                    month = obj.optInt("month", 1),
                    day = obj.optInt("day", 1),
                    year = obj.optInt("year", if (calType == EventCalendar.GREGORIAN) 2026 else 1405),
                    isRecurring = obj.optBoolean("isRecurring", true),
                    isHoliday = obj.optBoolean("isHoliday", false),
                    sourceEventId = obj.optString("sourceEventId", "").takeIf { it.isNotBlank() },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
                InputSanitizer.sanitizeCountdown(candidate)?.let { out.add(it) }
            }
            return out
        }

        fun formatCountdownRemaining(
            daysRemaining: Int,
            digitStyle: DigitStyle,
            language: AppLanguage
        ): String {
            return when (language) {
                AppLanguage.PERSIAN -> when (daysRemaining) {
                    0 -> "امروز!"
                    1 -> "فردا (${CalendarMath.formatInt(1, digitStyle)} روز دیگر)"
                    else -> "${CalendarMath.formatInt(daysRemaining, digitStyle)} روز مانده"
                }
                AppLanguage.ARABIC -> when (daysRemaining) {
                    0 -> "اليوم!"
                    1 -> "غداً (متبقي ${CalendarMath.formatInt(1, digitStyle)} يوم)"
                    else -> "متبقي ${CalendarMath.formatInt(daysRemaining, digitStyle)} يوم"
                }
                AppLanguage.ENGLISH -> when (daysRemaining) {
                    0 -> "Today!"
                    1 -> "Tomorrow (${CalendarMath.formatInt(1, digitStyle)} day)"
                    else -> "${CalendarMath.formatInt(daysRemaining, digitStyle)} days left"
                }
            }
        }
    }
}

private fun OccasionCalendar.toEventCalendar(): EventCalendar = when (this) {
    OccasionCalendar.JALALI -> EventCalendar.JALALI
    OccasionCalendar.HIJRI -> EventCalendar.HIJRI
    OccasionCalendar.GREGORIAN -> EventCalendar.GREGORIAN
}
