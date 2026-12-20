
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

        // NOVELS
        create(db, "novels",
                "title TEXT NOT NULL, description TEXT, " +
                "status TEXT, genre TEXT, language TEXT");

        create(db, "volumes",
                "title TEXT NOT NULL, description TEXT, " +
                "volume_number INTEGER");

        create(db, "chapters",
                "title TEXT NOT NULL, content TEXT, " +
                "chapter_number INTEGER, status TEXT");

        // UNIVERSES
        create(db, "universes",
"name TEXT NOT NULL, description TEXT, image_path TEXT");

        create(db, "locations",
                "name TEXT NOT NULL, description TEXT, " +
                "location_type TEXT");

        // CHARACTERS
        create(db, "characters",
                "name TEXT NOT NULL, description TEXT, " +
                "profile_data TEXT");

        // NAME BANK
        create(db, "name_entries",
                "name TEXT NOT NULL, meaning TEXT, " +
                "origin TEXT, pronunciation TEXT, notes TEXT");

        create(db, "name_usages",
                "name_entry_id INTEGER NOT NULL, " +
                "entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, " +
                "usage_role TEXT");

        // TIMELINE
        create(db, "timeline_events",
                "title TEXT NOT NULL, description TEXT, " +
                "event_date TEXT, end_date TEXT, " +
                "calendar_name TEXT");

        // FLOWCHARTS
        create(db, "flowcharts",
                "title TEXT NOT NULL, description TEXT, " +
                "canvas_data TEXT");

        create(db, "flowchart_nodes",
                "flowchart_id INTEGER NOT NULL, " +
                "node_key TEXT NOT NULL, " +
                "label TEXT, node_type TEXT, " +
                "position_x REAL, position_y REAL, " +
                "node_data TEXT, " +
                "FOREIGN KEY(flowchart_id) REFERENCES flowcharts(id) ON DELETE CASCADE");

        create(db, "flowchart_edges",
                "flowchart_id INTEGER NOT NULL, " +
                "source_node_id INTEGER NOT NULL, " +
                "target_node_id INTEGER NOT NULL, " +
                "label TEXT, edge_data TEXT, " +
                "FOREIGN KEY(flowchart_id) REFERENCES flowcharts(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(source_node_id) REFERENCES flowchart_nodes(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(target_node_id) REFERENCES flowchart_nodes(id) ON DELETE CASCADE");

        // NOTES AND IDEAS
        create(db, "notes",
                "title TEXT NOT NULL, content TEXT, " +
                "note_type TEXT");

        create(db, "ideas",
                "title TEXT NOT NULL, description TEXT, " +
                "status TEXT, priority INTEGER");

        // ARTIFACTS AND LORE
        create(db, "artifacts",
                "name TEXT NOT NULL, description TEXT, " +
                "artifact_type TEXT");

        create(db, "lore_entries",
                "title TEXT NOT NULL, content TEXT, " +
                "lore_type TEXT");

        // USER-CREATED TAGS AND CATEGORIES
        create(db, "tags",
                "name TEXT NOT NULL UNIQUE, color TEXT");

        create(db, "categories",
                "name TEXT NOT NULL UNIQUE, description TEXT, color TEXT");

        // GENERIC MANY-TO-MANY ASSOCIATIONS
        create(db, "entity_tags",
                "entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, " +
                "tag_id INTEGER NOT NULL, " +
                "UNIQUE(entity_type, entity_id, tag_id), " +
                "FOREIGN KEY(tag_id) REFERENCES tags(id) ON DELETE CASCADE");

        create(db, "entity_categories",
                "entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, " +
                "category_id INTEGER NOT NULL, " +
                "UNIQUE(entity_type, entity_id, category_id), " +
                "FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE CASCADE");

        create(db, "entity_links",
                "source_type TEXT NOT NULL, " +
                "source_id INTEGER NOT NULL, " +
                "target_type TEXT NOT NULL, " +
                "target_id INTEGER NOT NULL, " +
                "link_label TEXT, " +
                "created_at_link TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE(source_type, source_id, target_type, target_id, link_label)");

        // IMAGE AND FILE STORAGE METADATA
        create(db, "attachments",
                "file_name TEXT NOT NULL, " +
                "relative_path TEXT NOT NULL, " +
                "mime_type TEXT, " +
                "file_size INTEGER DEFAULT 0, " +
                "checksum TEXT, " +
                "attachment_type TEXT");

        create(db, "attachment_links",
                "attachment_id INTEGER NOT NULL, " +
                "entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, " +
                "purpose TEXT, " +
                "FOREIGN KEY(attachment_id) REFERENCES attachments(id) ON DELETE CASCADE, " +
                "UNIQUE(attachment_id, entity_type, entity_id, purpose)");

        // HOME SCREEN
        create(db, "recent_items",
                "entity_type TEXT NOT NULL, " +
                "entity_id INTEGER NOT NULL, " +
                "opened_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE(entity_type, entity_id)");
        
        create(db, "showcase_settings",
                "showcase_mode TEXT NOT NULL DEFAULT 'default', " +
                "personal_message TEXT");
        
        create(db, "showcase_images",
               "slot INTEGER NOT NULL UNIQUE, " +
               "file_path TEXT NOT NULL");

        // APPLICATION SETTINGS
        create(db, "app_settings",
                "setting_key TEXT NOT NULL UNIQUE, " +
                "setting_value TEXT");

        // DATABASE INFORMATION
        create(db, "database_metadata",
                "metadata_key TEXT NOT NULL UNIQUE, " +
                "metadata_value TEXT");

        createIndexes(db);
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
    }
}
