package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarType
import com.example.calendar.DigitStyle
import com.example.calendar.JalaliDate
import com.example.calendar.WeekStartDay
import com.example.prayer.WorldCities
import com.example.ui.theme.MahnegarThemes
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackupPayload(
    val version: Int,
    val exportedAtMillis: Long,
    val notes: List<Pair<JalaliDate, String>>,
    val events: List<PersonalEvent>,
    val countdowns: List<PinnedCountdown>,
    val settings: UserSettings?
) {
    val notesCount: Int get() = notes.size
    val eventsCount: Int get() = events.size
    val countdownsCount: Int get() = countdowns.size
}

sealed class BackupParseResult {
    data class Valid(val payload: ParsedBackupPayload) : BackupParseResult()
    data class Invalid(val reason: Reason) : BackupParseResult()

    enum class Reason {
        TOO_LARGE,
        MALFORMED_JSON,
        UNSUPPORTED_VERSION,
        WRONG_APP,
        CHECKSUM_MISMATCH
    }
}

data class AutoBackupEntry(
    val file: File,
    val fileName: String,
    val timestampMillis: Long,
    val sizeBytes: Long
)

data class PublicDownloadExportResult(
    val fileName: String,
    val contentUri: Uri,
    val shareUri: Uri?
)

object BackupManager {
    const val BACKUP_VERSION = 1
    const val APP_IDENTIFIER = "mahnegar"
    const val OVERDUE_BACKUP_MILLIS = 30L * 86_400_000L
    const val WEEKLY_BACKUP_MILLIS = 7L * 86_400_000L
    const val MAX_AUTO_BACKUP_COPIES = 3
    private const val LEGACY_AUTO_BACKUP_DIR = "auto_backups"
    private const val AUTO_BACKUP_DIR = "backups"
    private const val AUTO_BACKUP_PREFIX = "mahnegar-auto-backup-"
    private const val SHARED_BACKUPS_DIR = "shared_backups"

    fun buildBackupJson(
        notesMap: Map<String, String>,
        events: List<PersonalEvent>,
        countdowns: List<PinnedCountdown>,
        settings: UserSettings,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val dataObj = buildCanonicalDataJson(notesMap, events, countdowns, settings)
        val checksum = sha256Hex(canonicalDataString(dataObj))
        val root = JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("app", APP_IDENTIFIER)
            put("exportedAtMillis", exportedAtMillis)
            put("checksum", checksum)
            put("data", dataObj)
        }
        return root.toString(2)
    }

    fun parseAndVerifyBackup(raw: String): BackupParseResult {
        if (raw.toByteArray(Charsets.UTF_8).size > InputSanitizer.MAX_IMPORT_BYTES) {
            return BackupParseResult.Invalid(BackupParseResult.Reason.TOO_LARGE)
        }
        val root = runCatching { JSONObject(raw) }.getOrNull()
            ?: return BackupParseResult.Invalid(BackupParseResult.Reason.MALFORMED_JSON)

        val version = root.optInt("version", -1)
        if (version != BACKUP_VERSION) {
            return BackupParseResult.Invalid(BackupParseResult.Reason.UNSUPPORTED_VERSION)
        }
        val app = root.optString("app", "")
        if (!app.equals(APP_IDENTIFIER, ignoreCase = true)) {
            return BackupParseResult.Invalid(BackupParseResult.Reason.WRONG_APP)
        }
        val expectedChecksum = root.optString("checksum", "").lowercase()
        val dataObj = root.optJSONObject("data")
            ?: return BackupParseResult.Invalid(BackupParseResult.Reason.MALFORMED_JSON)

        val actualChecksum = sha256Hex(canonicalDataString(dataObj))
        if (expectedChecksum.isBlank() || expectedChecksum != actualChecksum) {
            return BackupParseResult.Invalid(BackupParseResult.Reason.CHECKSUM_MISMATCH)
        }

        val parsedNotes = mutableListOf<Pair<JalaliDate, String>>()
        val notesObj = dataObj.optJSONObject("notes")
        if (notesObj != null) {
            val keys = notesObj.keys()
            while (keys.hasNext() && parsedNotes.size < InputSanitizer.MAX_IMPORT_ITEMS) {
                val rawKey = keys.next()
                val normalized = if (rawKey.startsWith("note:")) rawKey else "note:$rawKey"
                val date = NotesRepository.parseKey(normalized) ?: continue
                val text = InputSanitizer.sanitizeNote(notesObj.optString(rawKey, ""))
                if (text.isNotBlank()) {
                    parsedNotes.add(date to text)
                }
            }
        }

        val eventsArr = dataObj.optJSONArray("events") ?: JSONArray()
        val parsedEvents = mutableListOf<PersonalEvent>()
        val eventLimit = eventsArr.length().coerceAtMost(InputSanitizer.MAX_IMPORT_ITEMS)
        for (i in 0 until eventLimit) {
            val obj = eventsArr.optJSONObject(i) ?: continue
            val candidate = PersonalEvent(
                id = InputSanitizer.sanitizeId(obj.optString("id", "")),
                title = obj.optString("title", ""),
                type = EventType.fromWire(obj.optString("type", "custom")),
                calendar = EventCalendar.fromWire(obj.optString("calendar", "jalali")),
                month = obj.optInt("month", 1),
                day = obj.optInt("day", 1),
                year = obj.optInt("year", 1405),
                repeat = EventRepeat.fromWire(obj.optString("repeat", "none")),
                time = obj.optString("time", "").takeIf { it.isNotBlank() },
                remindDayBefore = obj.optBoolean("remindDayBefore", false),
                note = obj.optString("note", "")
            )
            InputSanitizer.sanitizeEvent(candidate)?.let { parsedEvents.add(it) }
        }

        val countdownsArr = dataObj.optJSONArray("countdowns") ?: JSONArray()
        val parsedCountdowns = CountdownsRepository.parseJsonArray(countdownsArr)

        val settingsObj = dataObj.optJSONObject("settings")
        val parsedSettings = settingsObj?.let { parseSettings(it) }

        return BackupParseResult.Valid(
            ParsedBackupPayload(
                version = version,
                exportedAtMillis = root.optLong("exportedAtMillis", 0L),
                notes = parsedNotes,
                events = parsedEvents,
                countdowns = parsedCountdowns,
                settings = parsedSettings
            )
        )
    }

    suspend fun applyBackup(
        payload: ParsedBackupPayload,
        merge: Boolean,
        db: MahnegarDatabase,
        settingsRepo: SettingsRepository,
        notesRepo: NotesRepository,
        eventsRepo: EventsRepository,
        countdownsRepo: CountdownsRepository
    ) {
        if (merge) {
            db.mergeUserData(payload.notes, payload.events, payload.countdowns)
        } else {
            db.replaceAllUserData(payload.notes, payload.events, payload.countdowns)
            payload.settings?.let { settingsRepo.applyRestoredSettings(it) }
        }
        notesRepo.reloadFromDatabase()
        eventsRepo.reloadFromDatabase()
        countdownsRepo.reloadFromDatabase()
    }

    fun isBackupOverdue(settings: UserSettings, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (settings.lastBackupMillis <= 0L) return false
        return (nowMillis - settings.lastBackupMillis) >= OVERDUE_BACKUP_MILLIS
    }

    fun autoBackupDir(context: Context): File {
        val dir = File(context.filesDir, AUTO_BACKUP_DIR)
        if (!dir.exists()) dir.mkdirs()
        val legacyDir = File(context.filesDir, LEGACY_AUTO_BACKUP_DIR)
        if (legacyDir.exists() && legacyDir.isDirectory) {
            val legacyFile = File(legacyDir, "mahnegar-auto-backup.json")
            if (legacyFile.exists() && legacyFile.isFile && dir.listFiles().isNullOrEmpty()) {
                val migrated = File(dir, "${AUTO_BACKUP_PREFIX}migrated.json")
                runCatching {
                    legacyFile.copyTo(migrated, overwrite = true)
                    migrated.setLastModified(legacyFile.lastModified())
                }
            }
            runCatching { legacyDir.deleteRecursively() }
        }
        return dir
    }

    fun listAutoBackups(context: Context): List<AutoBackupEntry> {
        val dir = autoBackupDir(context)
        return dir.listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
            .orEmpty()
            .sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            .map { file ->
                AutoBackupEntry(
                    file = file,
                    fileName = file.name,
                    timestampMillis = file.lastModified(),
                    sizeBytes = file.length()
                )
            }
    }

    fun readAutoBackupText(file: File): String? {
        return runCatching {
            if (!file.exists() || !file.isFile || file.length() > InputSanitizer.MAX_IMPORT_BYTES) {
                return@runCatching null
            }
            file.readText(Charsets.UTF_8)
        }.getOrNull()
    }

    fun maybeRunWeeklyAutoBackup(
        context: Context,
        settings: UserSettings,
        notesMap: Map<String, String>,
        events: List<PersonalEvent>,
        countdowns: List<PinnedCountdown>,
        nowMillis: Long = System.currentTimeMillis()
    ): File? {
        if (!settings.autoWeeklyBackupEnabled) return null
        val dir = autoBackupDir(context)
        val existing = listAutoBackups(context)
        val newest = existing.firstOrNull()
        if (newest != null && (nowMillis - newest.timestampMillis) < WEEKLY_BACKUP_MILLIS) {
            return null
        }
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(nowMillis))
        var target = File(dir, "$AUTO_BACKUP_PREFIX$stamp.json")
        if (target.exists()) {
            target = File(dir, "$AUTO_BACKUP_PREFIX${stamp}_$nowMillis.json")
        }
        val payload = buildBackupJson(
            notesMap = notesMap,
            events = events,
            countdowns = countdowns,
            settings = settings,
            exportedAtMillis = nowMillis
        )
        target.writeText(payload, Charsets.UTF_8)
        target.setLastModified(nowMillis)
        trimAutoBackups(context, MAX_AUTO_BACKUP_COPIES)
        return target
    }

    private fun trimAutoBackups(context: Context, keepCount: Int) {
        val sorted = listAutoBackups(context)
        if (sorted.size <= keepCount) return
        sorted.drop(keepCount).forEach { entry ->
            runCatching { entry.file.delete() }
        }
    }

    fun saveManualBackupToDownloads(
        context: Context,
        fileName: String,
        jsonContent: String
    ): PublicDownloadExportResult? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Mahnegar")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        val wrote = runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@runCatching false
            true
        }.getOrDefault(false)

        if (!wrote) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }

        val finalizeValues = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        runCatching { resolver.update(uri, finalizeValues, null, null) }
        val shareUri = writeShareableBackupCopy(context, fileName, jsonContent)
        return PublicDownloadExportResult(
            fileName = fileName,
            contentUri = uri,
            shareUri = shareUri ?: uri
        )
    }

    fun writeShareableBackupCopy(
        context: Context,
        fileName: String,
        jsonContent: String
    ): Uri? {
        return runCatching {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dir = File(context.cacheDir, SHARED_BACKUPS_DIR)
            if (!dir.exists()) dir.mkdirs()
            // Keep cache tidy by removing stale backup copies older than this export
            dir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            val outFile = File(dir, safeName)
            outFile.writeText(jsonContent, Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    fun resolveDocumentDisplayLocation(
        context: Context,
        uri: Uri,
        fallbackName: String
    ): String {
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallbackName

        val rawSeg = uri.lastPathSegment.orEmpty()
        val folderPart = rawSeg.substringAfter(':', "").substringBeforeLast('/', "")
        return if (folderPart.isNotBlank()) "$folderPart/$displayName" else displayName
    }

    fun formatFileSize(bytes: Long, language: AppLanguage, digitStyle: DigitStyle): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        return if (safeBytes >= 1024L) {
            val kb = ((safeBytes + 512L) / 1024L).coerceAtLeast(1L)
            val num = CalendarMath.formatDigits(kb.toString(), digitStyle)
            when (language) {
                AppLanguage.PERSIAN -> "$num کیلوبایت"
                AppLanguage.ARABIC -> "$num كيلوبايت"
                AppLanguage.ENGLISH -> "$num KB"
            }
        } else {
            val num = CalendarMath.formatDigits(safeBytes.toString(), digitStyle)
            when (language) {
                AppLanguage.PERSIAN -> "$num بایت"
                AppLanguage.ARABIC -> "$num بايت"
                AppLanguage.ENGLISH -> "$num B"
            }
        }
    }

    private fun buildCanonicalDataJson(
        notesMap: Map<String, String>,
        events: List<PersonalEvent>,
        countdowns: List<PinnedCountdown>,
        settings: UserSettings
    ): JSONObject {
        val notesObj = JSONObject()
        notesMap.toSortedMap().forEach { (k, v) ->
            if (v.isNotBlank()) notesObj.put(k, v)
        }

        val eventsArr = JSONArray()
        events.sortedBy { it.id }.forEach { ev ->
            eventsArr.put(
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

        val countdownsArr = JSONArray()
        countdowns.sortedBy { it.id }.forEach { cd ->
            countdownsArr.put(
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

        val settingsObj = JSONObject().apply {
            put("locationMode", settings.locationMode.name)
            put("selectedCityId", settings.selectedCityId)
            put("gpsLatitude", settings.gpsLatitude)
            put("gpsLongitude", settings.gpsLongitude)
            put("manualLatitude", settings.manualLatitude)
            put("manualLongitude", settings.manualLongitude)
            put("notificationsEnabled", settings.notificationsEnabled)
            put("statusNotificationEnabled", settings.statusNotificationEnabled)
            put("language", settings.language.name)
            put("calendarType", settings.calendarType.wire)
            put("gregorianWeekStart", settings.gregorianWeekStart.wire)
            put("showBottomNav", settings.showBottomNav)
            put("showWeatherOnGrid", settings.showWeatherOnGrid)
            put("textScale", settings.textScale.name)
            put("selectedThemeId", settings.selectedThemeId)
            put("widgetStyle", settings.widgetStyle.name)
            put("widgetCustomColorArgb", settings.widgetCustomColorArgb)
            put("widgetOpacityPercent", settings.widgetOpacityPercent)
            put("widgetCornerSize", settings.widgetCornerSize.name)
            put("widgetTextScale", settings.widgetTextScale.name)
            put("showCountdownInWidget", settings.showCountdownInWidget)
            put("autoWeeklyBackupEnabled", settings.autoWeeklyBackupEnabled)
        }

        return JSONObject().apply {
            put("notes", notesObj)
            put("events", eventsArr)
            put("countdowns", countdownsArr)
            put("settings", settingsObj)
        }
    }

    private fun parseSettings(obj: JSONObject): UserSettings {
        val rawCity = InputSanitizer.sanitizeId(obj.optString("selectedCityId", "tehran")).ifBlank { "tehran" }
        val city = WorldCities.findByIdOrNull(rawCity)?.id ?: rawCity
        val gpsPair = InputSanitizer.sanitizeCoordinates(
            obj.optDouble("gpsLatitude", 35.6892),
            obj.optDouble("gpsLongitude", 51.3890)
        ) ?: (35.6892 to 51.3890)
        val manPair = InputSanitizer.sanitizeCoordinates(
            obj.optDouble("manualLatitude", 35.6892),
            obj.optDouble("manualLongitude", 51.3890)
        ) ?: (35.6892 to 51.3890)
        val theme = MahnegarThemes.byId(obj.optString("selectedThemeId", MahnegarThemes.DEFAULT_THEME_ID)).id

        return UserSettings(
            locationMode = runCatching { LocationMode.valueOf(obj.optString("locationMode", "CITY")) }
                .getOrDefault(LocationMode.CITY),
            selectedCityId = city,
            gpsLatitude = gpsPair.first,
            gpsLongitude = gpsPair.second,
            manualLatitude = manPair.first,
            manualLongitude = manPair.second,
            notificationsEnabled = obj.optBoolean("notificationsEnabled", false),
            statusNotificationEnabled = obj.optBoolean("statusNotificationEnabled", false),
            language = AppLanguage.fromWire(obj.optString("language", "PERSIAN")),
            calendarType = CalendarType.fromWire(obj.optString("calendarType", "jalali")),
            gregorianWeekStart = WeekStartDay.fromWire(obj.optString("gregorianWeekStart", "sun")),
            hasCompletedOnboarding = true,
            showBottomNav = obj.optBoolean("showBottomNav", false),
            showWeatherOnGrid = obj.optBoolean("showWeatherOnGrid", true),
            textScale = runCatching { TextScale.valueOf(obj.optString("textScale", "MEDIUM")) }
                .getOrDefault(TextScale.MEDIUM),
            selectedThemeId = theme,
            widgetStyle = runCatching { WidgetStyle.valueOf(obj.optString("widgetStyle", "APP_THEME")) }
                .getOrDefault(WidgetStyle.APP_THEME),
            widgetCustomColorArgb = obj.optInt("widgetCustomColorArgb", UserSettings.DEFAULT_WIDGET_CUSTOM_COLOR),
            widgetOpacityPercent = obj.optInt("widgetOpacityPercent", 85).coerceIn(0, 100),
            widgetCornerSize = runCatching { WidgetCornerSize.valueOf(obj.optString("widgetCornerSize", "LARGE")) }
                .getOrDefault(WidgetCornerSize.LARGE),
            widgetTextScale = WidgetTextScale.fromWire(obj.optString("widgetTextScale", "LARGE")),
            showCountdownInWidget = obj.optBoolean("showCountdownInWidget", false),
            autoWeeklyBackupEnabled = obj.optBoolean("autoWeeklyBackupEnabled", false)
        )
    }

    /**
     * Canonical deterministic serialization across key ordering and nested objects/arrays
     * so SHA-256 verification succeeds regardless of JSON key iteration order.
     */
    internal fun canonicalDataString(value: Any?): String = when (value) {
        is JSONObject -> {
            val keys = mutableListOf<String>()
            val iter = value.keys()
            while (iter.hasNext()) keys.add(iter.next())
            keys.sort()
            keys.joinToString(prefix = "{", postfix = "}", separator = ",") { k ->
                JSONObject.quote(k) + ":" + canonicalDataString(value.opt(k))
            }
        }
        is JSONArray -> {
            val parts = (0 until value.length()).map { i -> canonicalDataString(value.opt(i)) }
            parts.joinToString(prefix = "[", postfix = "]", separator = ",")
        }
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        else -> "null"
    }

    internal fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
