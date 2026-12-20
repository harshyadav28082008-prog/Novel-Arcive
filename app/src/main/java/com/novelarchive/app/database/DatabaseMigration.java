
package com.novelarchive.app.database;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

public final class DatabaseMigration {

    private static final String TAG = "CalendarMigration";

    private DatabaseMigration() {}

    public static void migrate(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        if (oldVersion > newVersion) {
            throw new IllegalStateException(
                    "Database downgrade is not supported."
            );
        }

        if (oldVersion < 2 && newVersion >= 2) {
            db.execSQL(
                    "ALTER TABLE universes ADD COLUMN image_path TEXT"
            );
        }

        if (oldVersion < 3 && newVersion >= 3) {
            createVersion3Calendars(db);
        }

        if (oldVersion < 4 && newVersion >= 4) {
            migrateToVersion4(db);
        }
    }

    private static void createVersion3Calendars(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendars (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "name TEXT NOT NULL UNIQUE, " +
                "description TEXT, color TEXT, " +
                "is_default INTEGER NOT NULL DEFAULT 0)"
        );

        db.execSQL(
                "INSERT OR IGNORE INTO calendars " +
                "(name, description, color, is_default) " +
                "VALUES ('General', 'Default calendar', '#D6A64B', 1)"
        );

        db.execSQL(
                "UPDATE timeline_events SET calendar_name='General' " +
                "WHERE calendar_name IS NULL OR TRIM(calendar_name)=''"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_timeline_events_date " +
                "ON timeline_events(event_date, end_date)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_timeline_events_calendar " +
                "ON timeline_events(calendar_name)"
        );
    }

    private static void migrateToVersion4(SQLiteDatabase db) {

        db.execSQL(
                "ALTER TABLE calendars RENAME TO calendars_v3_backup"
        );

        db.execSQL(
                "CREATE TABLE calendars (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "name TEXT NOT NULL, " +
                "description TEXT, color TEXT, " +
                "is_default INTEGER NOT NULL DEFAULT 0, " +
                "scope_type TEXT NOT NULL DEFAULT 'GENERAL', " +
                "scope_id INTEGER NOT NULL DEFAULT 0, " +
                "calendar_type TEXT NOT NULL DEFAULT 'GREGORIAN', " +
                "is_main INTEGER NOT NULL DEFAULT 0, " +
                "year_label TEXT, " +
                "year_number_start INTEGER NOT NULL DEFAULT 1, " +
                "days_per_year INTEGER, " +
                "month_count INTEGER, " +
                "week_length INTEGER, " +
                "weekday_cycle_mode TEXT NOT NULL DEFAULT 'CONTINUOUS', " +
                "epoch_absolute_day INTEGER, " +
                "epoch_year INTEGER, " +
                "epoch_month INTEGER, " +
                "epoch_day INTEGER, " +
                "config_json TEXT)"
        );

        // Preserve calendar IDs and generate unique names.
        // Use NOCASE comparison to avoid case-only duplicates.
        db.execSQL(
                "INSERT INTO calendars (" +
                "id, created_at, updated_at, is_deleted, name, " +
                "description, color, is_default, scope_type, scope_id, " +
                "calendar_type, is_main, year_number_start, weekday_cycle_mode" +
                ") " +
                "SELECT " +
                "id, created_at, updated_at, is_deleted, " +
                "CASE WHEN (" +
                "SELECT COUNT(*) FROM calendars_v3_backup p " +
                "WHERE p.name = current.name COLLATE NOCASE " +
                "AND p.id < current.id" +
                ") = 0 " +
                "THEN current.name " +
                "ELSE current.name || ' (' || (" +
                "SELECT COUNT(*) FROM calendars_v3_backup p " +
                "WHERE p.name = current.name COLLATE NOCASE " +
                "AND p.id <= current.id" +
                ") || ')' END, " +
                "description, color, is_default, " +
                "'GENERAL', 0, 'GREGORIAN', is_default, 1, 'CONTINUOUS' " +
                "FROM calendars_v3_backup current ORDER BY id"
        );

        db.execSQL("DROP TABLE calendars_v3_backup");

        db.execSQL(
                "INSERT OR IGNORE INTO calendars " +
                "(name, description, color, is_default, scope_type, " +
                "scope_id, calendar_type, is_main) " +
                "VALUES ('General', 'Default calendar', '#D6A64B', " +
                "1, 'GENERAL', 0, 'GREGORIAN', 1)"
        );

        addColumnIfMissing(db, "timeline_events", "calendar_id", "INTEGER");
        addColumnIfMissing(db, "timeline_events", "start_time", "TEXT");
        addColumnIfMissing(db, "timeline_events", "end_time", "TEXT");
        addColumnIfMissing(db, "timeline_events", "duration_minutes", "INTEGER");
        addColumnIfMissing(db, "timeline_events", "time_zone", "TEXT");

        db.execSQL(
                "UPDATE timeline_events SET calendar_name='General' " +
                "WHERE calendar_name IS NULL OR TRIM(calendar_name)=''"
        );

        db.execSQL(
                "UPDATE timeline_events SET calendar_id=(" +
                "SELECT c.id FROM calendars c " +
                "WHERE c.name=timeline_events.calendar_name COLLATE NOCASE " +
                "AND c.scope_type='GENERAL' AND c.scope_id=0 " +
                "AND c.is_deleted=0 ORDER BY c.id LIMIT 1) " +
                "WHERE calendar_id IS NULL"
        );

        createVersion4Tables(db);

        db.execSQL(
                "DROP INDEX IF EXISTS idx_timeline_events_calendar"
        );

        createVersion4Indexes(db);
    }

    private static void createVersion4Tables(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendar_months (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "calendar_id INTEGER NOT NULL, " +
                "month_index INTEGER NOT NULL, " +
                "name TEXT NOT NULL, days_count INTEGER NOT NULL, " +
                "UNIQUE(calendar_id, month_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE)"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendar_weekdays (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "calendar_id INTEGER NOT NULL, " +
                "weekday_index INTEGER NOT NULL, name TEXT NOT NULL, " +
                "UNIQUE(calendar_id, weekday_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE)"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendar_special_days (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "calendar_id INTEGER NOT NULL, " +
                "day_index INTEGER NOT NULL, name TEXT NOT NULL, " +
                "days_count INTEGER NOT NULL DEFAULT 1, " +
                "weekday_behavior TEXT NOT NULL DEFAULT 'CONTINUE', " +
                "UNIQUE(calendar_id, day_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE)"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendar_conversion_links (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "source_calendar_id INTEGER NOT NULL, " +
                "target_calendar_id INTEGER NOT NULL, " +
                "conversion_type TEXT NOT NULL, " +
                "equal_day_progression INTEGER NOT NULL DEFAULT 0, " +
                "is_bidirectional INTEGER NOT NULL DEFAULT 1, " +
                "notes TEXT, " +
                "UNIQUE(source_calendar_id, target_calendar_id), " +
                "CHECK(source_calendar_id <> target_calendar_id), " +
                "FOREIGN KEY(source_calendar_id) REFERENCES calendars(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(target_calendar_id) REFERENCES calendars(id) ON DELETE CASCADE)"
        );

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS calendar_conversion_anchors (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "is_deleted INTEGER NOT NULL DEFAULT 0, " +
                "conversion_link_id INTEGER NOT NULL, " +
                "source_date_key TEXT NOT NULL, " +
                "target_date_key TEXT NOT NULL, " +
                "notes TEXT, " +
                "UNIQUE(conversion_link_id, source_date_key), " +
                "FOREIGN KEY(conversion_link_id) REFERENCES calendar_conversion_links(id) ON DELETE CASCADE)"
        );
    }

    private static void createVersion4Indexes(SQLiteDatabase db) {

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_timeline_events_calendar " +
                "ON timeline_events(calendar_id)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_calendars_scope " +
                "ON calendars(scope_type, scope_id)"
        );

        // Diagnostic output before creating the unique index.
        Cursor duplicates = db.rawQuery(
                "SELECT scope_type, scope_id, quote(name), COUNT(*) " +
                "FROM calendars " +
                "GROUP BY scope_type, scope_id, name COLLATE NOCASE " +
                "HAVING COUNT(*) > 1",
                null
        );

        try {
            while (duplicates.moveToNext()) {
                Log.e(
                        TAG,
                        "Duplicate: scope=" + duplicates.getString(0) +
                        ", scopeId=" + duplicates.getInt(1) +
                        ", name=" + duplicates.getString(2) +
                        ", count=" + duplicates.getInt(3)
                );
            }
        } finally {
            duplicates.close();
        }

        Cursor all = db.rawQuery(
                "SELECT id, scope_type, scope_id, quote(name) " +
                "FROM calendars ORDER BY id",
                null
        );

        try {
            while (all.moveToNext()) {
                Log.e(
                        TAG,
                        "Calendar: id=" + all.getLong(0) +
                        ", scope=" + all.getString(1) +
                        ", scopeId=" + all.getLong(2) +
                        ", name=" + all.getString(3)
                );
            }
        } finally {
            all.close();
        }

        // Do not create the unique index until diagnostics are checked.
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_calendar_months " +
                "ON calendar_months(calendar_id, month_index)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_calendar_weekdays " +
                "ON calendar_weekdays(calendar_id, weekday_index)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_calendar_conversion_source " +
                "ON calendar_conversion_links(source_calendar_id)"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_calendar_conversion_target " +
                "ON calendar_conversion_links(target_calendar_id)"
        );
    }

    private static void addColumnIfMissing(
            SQLiteDatabase db,
            String table,
            String column,
            String definition
    ) {
        Cursor cursor = db.rawQuery(
                "PRAGMA table_info(" + table + ")",
                null
        );

        boolean exists = false;

        try {
            int nameIndex = cursor.getColumnIndex("name");

            while (cursor.moveToNext()) {
                if (column.equalsIgnoreCase(
                        cursor.getString(nameIndex)
                )) {
                    exists = true;
                    break;
                }
            }
        } finally {
            cursor.close();
        }

        if (!exists) {
            db.execSQL(
                    "ALTER TABLE " + table +
                    " ADD COLUMN " + column + " " + definition
            );
        }
    }
}
