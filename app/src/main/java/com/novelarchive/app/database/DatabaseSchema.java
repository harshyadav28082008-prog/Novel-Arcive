
package com.novelarchive.app.database;

import android.database.sqlite.SQLiteDatabase;

public final class DatabaseSchema {

    private DatabaseSchema() {}

    private static final String COMMON_COLUMNS =
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
            "updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
            "is_deleted INTEGER NOT NULL DEFAULT 0 ";

    private static void create(
            SQLiteDatabase db,
            String table,
            String extraColumns
    ) {
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + table +
                " (" + COMMON_COLUMNS +
                (extraColumns.isEmpty() ? "" : ", " + extraColumns) +
                ")"
        );
    }

    public static void createAll(SQLiteDatabase db) {

        create(db, "novels",
                "title TEXT NOT NULL, description TEXT, " +
                "status TEXT, genre TEXT, language TEXT");

        create(db, "volumes",
                "title TEXT NOT NULL, description TEXT, volume_number INTEGER");

        create(db, "chapters",
                "title TEXT NOT NULL, content TEXT, " +
                "chapter_number INTEGER, status TEXT");

        create(db, "universes",
                "name TEXT NOT NULL, description TEXT, image_path TEXT");

        create(db, "locations",
                "name TEXT NOT NULL, description TEXT, location_type TEXT");

        create(db, "characters",
                "name TEXT NOT NULL, description TEXT, profile_data TEXT");

        create(db, "name_entries",
                "name TEXT NOT NULL, meaning TEXT, origin TEXT, " +
                "pronunciation TEXT, notes TEXT");

        create(db, "name_usages",
                "name_entry_id INTEGER NOT NULL, " +
                "entity_type TEXT NOT NULL, entity_id INTEGER NOT NULL, " +
                "usage_role TEXT");

        createCalendars(db);
        createTimelineEvents(db);

        create(db, "flowcharts",
                "title TEXT NOT NULL, description TEXT, canvas_data TEXT");

        create(db, "flowchart_nodes",
                "flowchart_id INTEGER NOT NULL, node_key TEXT NOT NULL, " +
                "label TEXT, node_type TEXT, position_x REAL, " +
                "position_y REAL, node_data TEXT, " +
                "FOREIGN KEY(flowchart_id) REFERENCES flowcharts(id) ON DELETE CASCADE");

        create(db, "flowchart_edges",
                "flowchart_id INTEGER NOT NULL, " +
                "source_node_id INTEGER NOT NULL, " +
                "target_node_id INTEGER NOT NULL, label TEXT, edge_data TEXT, " +
                "FOREIGN KEY(flowchart_id) REFERENCES flowcharts(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(source_node_id) REFERENCES flowchart_nodes(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(target_node_id) REFERENCES flowchart_nodes(id) ON DELETE CASCADE");

        create(db, "notes",
                "title TEXT NOT NULL, content TEXT, note_type TEXT");

        create(db, "ideas",
                "title TEXT, description TEXT, status TEXT, priority INTEGER");

        create(db, "artifacts",
                "name TEXT NOT NULL, description TEXT, artifact_type TEXT");

        create(db, "lore_entries",
                "title TEXT NOT NULL, content TEXT, lore_type TEXT");

        create(db, "tags",
                "name TEXT NOT NULL UNIQUE, color TEXT");

        create(db, "categories",
                "name TEXT NOT NULL UNIQUE, description TEXT, color TEXT");

        create(db, "entity_tags",
                "entity_type TEXT NOT NULL, entity_id INTEGER NOT NULL, " +
                "tag_id INTEGER NOT NULL, " +
                "UNIQUE(entity_type, entity_id, tag_id), " +
                "FOREIGN KEY(tag_id) REFERENCES tags(id) ON DELETE CASCADE");

        create(db, "entity_categories",
                "entity_type TEXT NOT NULL, entity_id INTEGER NOT NULL, " +
                "category_id INTEGER NOT NULL, " +
                "UNIQUE(entity_type, entity_id, category_id), " +
                "FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE CASCADE");

        create(db, "entity_links",
                "source_type TEXT NOT NULL, source_id INTEGER NOT NULL, " +
                "target_type TEXT NOT NULL, target_id INTEGER NOT NULL, " +
                "link_label TEXT, " +
                "created_at_link TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE(source_type, source_id, target_type, target_id, link_label)");

        create(db, "attachments",
                "file_name TEXT NOT NULL, relative_path TEXT NOT NULL, " +
                "mime_type TEXT, file_size INTEGER DEFAULT 0, " +
                "checksum TEXT, attachment_type TEXT");

        create(db, "attachment_links",
                "attachment_id INTEGER NOT NULL, entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, purpose TEXT, " +
                "FOREIGN KEY(attachment_id) REFERENCES attachments(id) ON DELETE CASCADE, " +
                "UNIQUE(attachment_id, entity_type, entity_id, purpose)");

        create(db, "recent_items",
                "entity_type TEXT NOT NULL, entity_id INTEGER NOT NULL, " +
                "opened_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE(entity_type, entity_id)");

        create(db, "showcase_settings",
                "showcase_mode TEXT NOT NULL DEFAULT 'default', personal_message TEXT");

        create(db, "showcase_images",
                "slot INTEGER NOT NULL UNIQUE, file_path TEXT NOT NULL");

        create(db, "app_settings",
                "setting_key TEXT NOT NULL UNIQUE, setting_value TEXT");

        create(db, "database_metadata",
                "metadata_key TEXT NOT NULL UNIQUE, metadata_value TEXT");

        createIndexes(db);
    }

    private static void createCalendars(SQLiteDatabase db) {

        create(db, "calendars",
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
                "config_json TEXT");

        create(db, "calendar_months",
                "calendar_id INTEGER NOT NULL, " +
                "month_index INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "days_count INTEGER NOT NULL, " +
                "UNIQUE(calendar_id, month_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE");

        create(db, "calendar_weekdays",
                "calendar_id INTEGER NOT NULL, " +
                "weekday_index INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "UNIQUE(calendar_id, weekday_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE");

        create(db, "calendar_special_days",
                "calendar_id INTEGER NOT NULL, " +
                "day_index INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "days_count INTEGER NOT NULL DEFAULT 1, " +
                "weekday_behavior TEXT NOT NULL DEFAULT 'CONTINUE', " +
                "UNIQUE(calendar_id, day_index), " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE CASCADE");

        create(db, "calendar_conversion_links",
                "source_calendar_id INTEGER NOT NULL, " +
                "target_calendar_id INTEGER NOT NULL, " +
                "conversion_type TEXT NOT NULL, " +
                "equal_day_progression INTEGER NOT NULL DEFAULT 0, " +
                "is_bidirectional INTEGER NOT NULL DEFAULT 1, " +
                "notes TEXT, " +
                "UNIQUE(source_calendar_id, target_calendar_id), " +
                "CHECK(source_calendar_id <> target_calendar_id), " +
                "FOREIGN KEY(source_calendar_id) REFERENCES calendars(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(target_calendar_id) REFERENCES calendars(id) ON DELETE CASCADE");

        create(db, "calendar_conversion_anchors",
                "conversion_link_id INTEGER NOT NULL, " +
                "source_date_key TEXT NOT NULL, " +
                "target_date_key TEXT NOT NULL, " +
                "notes TEXT, " +
                "UNIQUE(conversion_link_id, source_date_key), " +
                "FOREIGN KEY(conversion_link_id) REFERENCES calendar_conversion_links(id) ON DELETE CASCADE");
    }

    private static void createTimelineEvents(SQLiteDatabase db) {

        create(db, "timeline_events",
                "title TEXT NOT NULL, description TEXT, " +
                "event_date TEXT, end_date TEXT, calendar_name TEXT, " +
                "calendar_id INTEGER, " +
                "start_time TEXT, end_time TEXT, " +
                "duration_minutes INTEGER, " +
                "time_zone TEXT, " +
                "FOREIGN KEY(calendar_id) REFERENCES calendars(id) ON DELETE SET NULL");
    }

    private static void createIndexes(SQLiteDatabase db) {

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entity_tags " +
                "ON entity_tags(entity_type, entity_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entity_categories " +
                "ON entity_categories(entity_type, entity_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entity_links_source " +
                "ON entity_links(source_type, source_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entity_links_target " +
                "ON entity_links(target_type, target_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_recent_items " +
                "ON recent_items(entity_type, opened_at)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_attachment_links " +
                "ON attachment_links(entity_type, entity_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_name_usages " +
                "ON name_usages(name_entry_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_timeline_events_date " +
                "ON timeline_events(event_date, end_date)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_timeline_events_calendar " +
                "ON timeline_events(calendar_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_calendars_scope " +
                "ON calendars(scope_type, scope_id)");

        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_calendars_scoped_name " +
                "ON calendars(scope_type, scope_id, name)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_calendar_months " +
                "ON calendar_months(calendar_id, month_index)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_calendar_weekdays " +
                "ON calendar_weekdays(calendar_id, weekday_index)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_calendar_conversion_source " +
                "ON calendar_conversion_links(source_calendar_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_calendar_conversion_target " +
                "ON calendar_conversion_links(target_calendar_id)");
    }
}
