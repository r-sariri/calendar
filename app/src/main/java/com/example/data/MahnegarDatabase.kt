package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.calendar.JalaliDate

/**
 * Versioned SQLite persistence layer for Mahnegar user notes and personal events.
 * Includes explicit schema versioning, parameterized SQL only, schema v1->v2 upgrade
 * path, and automatic atomic one-time migration from legacy SharedPreferences.
 */
class MahnegarDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        createSchemaV3(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE daily_notes ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE personal_events ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS schema_meta (" +
                    "meta_key TEXT PRIMARY KEY, " +
                    "meta_value TEXT NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_events_cal_month ON personal_events(calendar, month, day)")
        }
        if (oldVersion < 3) {
            createCountdownsTable(db)
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS daily_notes")
        db.execSQL("DROP TABLE IF EXISTS personal_events")
        db.execSQL("DROP TABLE IF EXISTS pinned_countdowns")
        db.execSQL("DROP TABLE IF EXISTS schema_meta")
        onCreate(db)
    }

    fun migrateLegacyNotesIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(LEGACY_NOTES_PREFS, Context.MODE_PRIVATE)
        val db = writableDatabase
        if (hasMetaFlag(db, META_MIGRATED_NOTES)) return

        val entries = prefs.all
        db.beginTransaction()
        try {
            val now = System.currentTimeMillis()
            for ((k, v) in entries) {
                if (!k.startsWith("note:") || v !is String) continue
                val date = NotesRepository.parseKey(k) ?: continue
                val sanitized = InputSanitizer.sanitizeNote(v)
                if (sanitized.isBlank()) continue
                val cv = ContentValues().apply {
                    put("note_key", NotesRepository.keyFor(date))
                    put("jy", date.year)
                    put("jm", date.month)
                    put("jd", date.day)
                    put("content", sanitized)
                    put("updated_at", now)
                }
                db.insertWithOnConflict("daily_notes", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
            }
            setMetaFlag(db, META_MIGRATED_NOTES, "1")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        prefs.edit().clear().apply()
    }

    fun migrateLegacyEventsIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(LEGACY_EVENTS_PREFS, Context.MODE_PRIVATE)
        val db = writableDatabase
        if (hasMetaFlag(db, META_MIGRATED_EVENTS)) return

        val raw = prefs.getString("events", null)
        db.beginTransaction()
        try {
            if (!raw.isNullOrBlank()) {
                val now = System.currentTimeMillis()
                val parsed = EventsRepository.parseEventsJsonArray(raw)
                parsed.take(InputSanitizer.MAX_IMPORT_ITEMS).forEach { ev ->
                    InputSanitizer.sanitizeEvent(ev)?.let { clean ->
                        db.insertWithOnConflict(
                            "personal_events",
                            null,
                            eventToContentValues(clean, now),
                            SQLiteDatabase.CONFLICT_IGNORE
                        )
                    }
                }
            }
            setMetaFlag(db, META_MIGRATED_EVENTS, "1")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        prefs.edit().clear().apply()
    }

    fun loadAllNotes(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        readableDatabase.rawQuery(
            "SELECT note_key, content FROM daily_notes ORDER BY jy ASC, jm ASC, jd ASC",
            null
        ).use { cursor ->
            val keyIdx = cursor.getColumnIndexOrThrow("note_key")
            val contentIdx = cursor.getColumnIndexOrThrow("content")
            while (cursor.moveToNext()) {
                val k = cursor.getString(keyIdx)
                val c = cursor.getString(contentIdx)
                if (!c.isNullOrBlank()) {
                    result[k] = c
                }
            }
        }
        return result
    }

    fun upsertNote(date: JalaliDate, sanitizedContent: String) {
        val key = NotesRepository.keyFor(date)
        val cv = ContentValues().apply {
            put("note_key", key)
            put("jy", date.year)
            put("jm", date.month)
            put("jd", date.day)
            put("content", sanitizedContent)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("daily_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteNoteByKey(noteKey: String) {
        writableDatabase.delete("daily_notes", "note_key = ?", arrayOf(noteKey))
    }

    fun importNotesBatch(items: List<Pair<JalaliDate, String>>): Int {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        var count = 0
        db.beginTransaction()
        try {
            items.forEach { (date, content) ->
                val cv = ContentValues().apply {
                    put("note_key", NotesRepository.keyFor(date))
                    put("jy", date.year)
                    put("jm", date.month)
                    put("jd", date.day)
                    put("content", content)
                    put("updated_at", now)
                }
                db.insertWithOnConflict("daily_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                count++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return count
    }

    fun loadAllEvents(): List<PersonalEvent> {
        val list = mutableListOf<PersonalEvent>()
        readableDatabase.rawQuery(
            "SELECT id, title, type, calendar, month, day, year, repeat_mode, reminder_time, remind_day_before, note " +
                "FROM personal_events ORDER BY year ASC, month ASC, day ASC, id ASC",
            null
        ).use { cursor ->
            val cId = cursor.getColumnIndexOrThrow("id")
            val cTitle = cursor.getColumnIndexOrThrow("title")
            val cType = cursor.getColumnIndexOrThrow("type")
            val cCal = cursor.getColumnIndexOrThrow("calendar")
            val cMonth = cursor.getColumnIndexOrThrow("month")
            val cDay = cursor.getColumnIndexOrThrow("day")
            val cYear = cursor.getColumnIndexOrThrow("year")
            val cRepeat = cursor.getColumnIndexOrThrow("repeat_mode")
            val cTime = cursor.getColumnIndexOrThrow("reminder_time")
            val cBefore = cursor.getColumnIndexOrThrow("remind_day_before")
            val cNote = cursor.getColumnIndexOrThrow("note")

            while (cursor.moveToNext()) {
                list.add(
                    PersonalEvent(
                        id = cursor.getString(cId),
                        title = cursor.getString(cTitle),
                        type = EventType.fromWire(cursor.getString(cType)),
                        calendar = EventCalendar.fromWire(cursor.getString(cCal)),
                        month = cursor.getInt(cMonth).coerceIn(1, 12),
                        day = cursor.getInt(cDay).coerceIn(1, 31),
                        year = cursor.getInt(cYear),
                        repeat = EventRepeat.fromWire(cursor.getString(cRepeat)),
                        time = cursor.getString(cTime)?.takeIf { it.isNotBlank() },
                        remindDayBefore = cursor.getInt(cBefore) == 1,
                        note = cursor.getString(cNote).orEmpty()
                    )
                )
            }
        }
        return list
    }

    fun upsertEvent(event: PersonalEvent) {
        val cv = eventToContentValues(event, System.currentTimeMillis())
        writableDatabase.insertWithOnConflict("personal_events", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteEventById(id: String) {
        writableDatabase.delete("personal_events", "id = ?", arrayOf(id))
    }

    fun importEventsBatch(events: List<PersonalEvent>): Int {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        var count = 0
        db.beginTransaction()
        try {
            events.forEach { ev ->
                db.insertWithOnConflict(
                    "personal_events",
                    null,
                    eventToContentValues(ev, now),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                count++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return count
    }

    fun loadAllCountdowns(): List<PinnedCountdown> {
        val list = mutableListOf<PinnedCountdown>()
        readableDatabase.rawQuery(
            "SELECT id, title, cal_type, month, day, year, is_recurring, is_holiday, source_event_id, created_at " +
                "FROM pinned_countdowns ORDER BY created_at ASC, id ASC",
            null
        ).use { cursor ->
            val cId = cursor.getColumnIndexOrThrow("id")
            val cTitle = cursor.getColumnIndexOrThrow("title")
            val cCal = cursor.getColumnIndexOrThrow("cal_type")
            val cMonth = cursor.getColumnIndexOrThrow("month")
            val cDay = cursor.getColumnIndexOrThrow("day")
            val cYear = cursor.getColumnIndexOrThrow("year")
            val cRec = cursor.getColumnIndexOrThrow("is_recurring")
            val cHol = cursor.getColumnIndexOrThrow("is_holiday")
            val cSrc = cursor.getColumnIndexOrThrow("source_event_id")
            val cCreated = cursor.getColumnIndexOrThrow("created_at")

            while (cursor.moveToNext()) {
                list.add(
                    PinnedCountdown(
                        id = cursor.getString(cId),
                        title = cursor.getString(cTitle),
                        calType = EventCalendar.fromWire(cursor.getString(cCal)),
                        month = cursor.getInt(cMonth).coerceIn(1, 12),
                        day = cursor.getInt(cDay).coerceIn(1, 31),
                        year = cursor.getInt(cYear),
                        isRecurring = cursor.getInt(cRec) == 1,
                        isHoliday = cursor.getInt(cHol) == 1,
                        sourceEventId = cursor.getString(cSrc)?.takeIf { it.isNotBlank() },
                        createdAt = cursor.getLong(cCreated)
                    )
                )
            }
        }
        return list
    }

    fun upsertCountdown(countdown: PinnedCountdown) {
        val cv = countdownToContentValues(countdown)
        writableDatabase.insertWithOnConflict("pinned_countdowns", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCountdownById(id: String) {
        writableDatabase.delete("pinned_countdowns", "id = ?", arrayOf(id))
    }

    fun replaceAllUserData(
        notes: List<Pair<JalaliDate, String>>,
        events: List<PersonalEvent>,
        countdowns: List<PinnedCountdown>
    ) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            db.delete("daily_notes", null, null)
            db.delete("personal_events", null, null)
            db.delete("pinned_countdowns", null, null)
            notes.forEach { (date, content) ->
                val cv = ContentValues().apply {
                    put("note_key", NotesRepository.keyFor(date))
                    put("jy", date.year)
                    put("jm", date.month)
                    put("jd", date.day)
                    put("content", content)
                    put("updated_at", now)
                }
                db.insertWithOnConflict("daily_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            events.forEach { ev ->
                db.insertWithOnConflict(
                    "personal_events",
                    null,
                    eventToContentValues(ev, now),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            countdowns.take(CountdownsRepository.MAX_PINNED_COUNTDOWNS).forEach { cd ->
                db.insertWithOnConflict(
                    "pinned_countdowns",
                    null,
                    countdownToContentValues(cd),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun mergeUserData(
        notes: List<Pair<JalaliDate, String>>,
        events: List<PersonalEvent>,
        countdowns: List<PinnedCountdown>
    ) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            notes.forEach { (date, content) ->
                val cv = ContentValues().apply {
                    put("note_key", NotesRepository.keyFor(date))
                    put("jy", date.year)
                    put("jm", date.month)
                    put("jd", date.day)
                    put("content", content)
                    put("updated_at", now)
                }
                db.insertWithOnConflict("daily_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            events.forEach { ev ->
                db.insertWithOnConflict(
                    "personal_events",
                    null,
                    eventToContentValues(ev, now),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            var currentCount = 0
            db.rawQuery("SELECT COUNT(*) FROM pinned_countdowns", null).use { c ->
                if (c.moveToFirst()) currentCount = c.getInt(0)
            }
            val existingIds = hashSetOf<String>()
            db.rawQuery("SELECT id FROM pinned_countdowns", null).use { c ->
                while (c.moveToNext()) existingIds.add(c.getString(0))
            }
            for (cd in countdowns) {
                val isUpdate = existingIds.contains(cd.id)
                if (!isUpdate && currentCount >= CountdownsRepository.MAX_PINNED_COUNTDOWNS) continue
                db.insertWithOnConflict(
                    "pinned_countdowns",
                    null,
                    countdownToContentValues(cd),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                if (!isUpdate) {
                    existingIds.add(cd.id)
                    currentCount++
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun hasMetaFlag(db: SQLiteDatabase, key: String): Boolean {
        db.rawQuery(
            "SELECT meta_value FROM schema_meta WHERE meta_key = ? LIMIT 1",
            arrayOf(key)
        ).use { cursor ->
            return cursor.moveToFirst() && cursor.getString(0) == "1"
        }
    }

    private fun setMetaFlag(db: SQLiteDatabase, key: String, value: String) {
        val cv = ContentValues().apply {
            put("meta_key", key)
            put("meta_value", value)
        }
        db.insertWithOnConflict("schema_meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun eventToContentValues(ev: PersonalEvent, updatedAt: Long): ContentValues =
        ContentValues().apply {
            put("id", ev.id)
            put("title", ev.title)
            put("type", ev.type.name.lowercase())
            put("calendar", ev.calendar.name.lowercase())
            put("month", ev.month)
            put("day", ev.day)
            put("year", ev.year)
            put("repeat_mode", ev.repeat.wire)
            if (ev.time.isNullOrBlank()) {
                putNull("reminder_time")
            } else {
                put("reminder_time", ev.time)
            }
            put("remind_day_before", if (ev.remindDayBefore) 1 else 0)
            put("note", ev.note)
            put("updated_at", updatedAt)
        }

    private fun countdownToContentValues(cd: PinnedCountdown): ContentValues =
        ContentValues().apply {
            put("id", cd.id)
            put("title", cd.title)
            put("cal_type", cd.calType.name.lowercase())
            put("month", cd.month)
            put("day", cd.day)
            put("year", cd.year)
            put("is_recurring", if (cd.isRecurring) 1 else 0)
            put("is_holiday", if (cd.isHoliday) 1 else 0)
            if (cd.sourceEventId.isNullOrBlank()) {
                putNull("source_event_id")
            } else {
                put("source_event_id", cd.sourceEventId)
            }
            put("created_at", cd.createdAt)
        }

    companion object {
        const val DATABASE_NAME = "mahnegar.db"
        const val DATABASE_VERSION = 3
        const val LEGACY_NOTES_PREFS = "banoo_daily_notes"
        const val LEGACY_EVENTS_PREFS = "banoo_personal_events"
        private const val META_MIGRATED_NOTES = "migrated_prefs_notes"
        private const val META_MIGRATED_EVENTS = "migrated_prefs_events"

        @Volatile
        private var instance: MahnegarDatabase? = null

        fun getInstance(context: Context): MahnegarDatabase {
            return instance ?: synchronized(this) {
                instance ?: MahnegarDatabase(context.applicationContext).also { instance = it }
            }
        }

        fun createSchemaV1ForTest(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS daily_notes (" +
                    "note_key TEXT PRIMARY KEY, " +
                    "jy INTEGER NOT NULL, " +
                    "jm INTEGER NOT NULL, " +
                    "jd INTEGER NOT NULL, " +
                    "content TEXT NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS personal_events (" +
                    "id TEXT PRIMARY KEY, " +
                    "title TEXT NOT NULL, " +
                    "type TEXT NOT NULL, " +
                    "calendar TEXT NOT NULL, " +
                    "month INTEGER NOT NULL, " +
                    "day INTEGER NOT NULL, " +
                    "year INTEGER NOT NULL, " +
                    "repeat_mode TEXT NOT NULL, " +
                    "reminder_time TEXT, " +
                    "remind_day_before INTEGER NOT NULL DEFAULT 0, " +
                    "note TEXT NOT NULL DEFAULT '')"
            )
        }

        fun createSchemaV2ForTest(db: SQLiteDatabase) {
            createSchemaV2(db)
        }

        private fun createCountdownsTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS pinned_countdowns (" +
                    "id TEXT PRIMARY KEY, " +
                    "title TEXT NOT NULL, " +
                    "cal_type TEXT NOT NULL, " +
                    "month INTEGER NOT NULL, " +
                    "day INTEGER NOT NULL, " +
                    "year INTEGER NOT NULL, " +
                    "is_recurring INTEGER NOT NULL DEFAULT 1, " +
                    "is_holiday INTEGER NOT NULL DEFAULT 0, " +
                    "source_event_id TEXT, " +
                    "created_at INTEGER NOT NULL DEFAULT 0)"
            )
        }

        private fun createSchemaV2(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS daily_notes (" +
                    "note_key TEXT PRIMARY KEY, " +
                    "jy INTEGER NOT NULL, " +
                    "jm INTEGER NOT NULL, " +
                    "jd INTEGER NOT NULL, " +
                    "content TEXT NOT NULL, " +
                    "updated_at INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS personal_events (" +
                    "id TEXT PRIMARY KEY, " +
                    "title TEXT NOT NULL, " +
                    "type TEXT NOT NULL, " +
                    "calendar TEXT NOT NULL, " +
                    "month INTEGER NOT NULL, " +
                    "day INTEGER NOT NULL, " +
                    "year INTEGER NOT NULL, " +
                    "repeat_mode TEXT NOT NULL, " +
                    "reminder_time TEXT, " +
                    "remind_day_before INTEGER NOT NULL DEFAULT 0, " +
                    "note TEXT NOT NULL DEFAULT '', " +
                    "updated_at INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_events_cal_month ON personal_events(calendar, month, day)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS schema_meta (" +
                    "meta_key TEXT PRIMARY KEY, " +
                    "meta_value TEXT NOT NULL)"
            )
        }

        private fun createSchemaV3(db: SQLiteDatabase) {
            createSchemaV2(db)
            createCountdownsTable(db)
        }
    }
}
