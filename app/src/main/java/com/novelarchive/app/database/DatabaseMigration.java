
package com.novelarchive.app.database;

import android.database.sqlite.SQLiteDatabase;

public final class DatabaseMigration {

    private DatabaseMigration() {}

    public static void migrate(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {

        if (oldVersion < 2 && newVersion >= 2) {
            db.execSQL(
                    "ALTER TABLE universes ADD COLUMN image_path TEXT"
            );
        }

        if (oldVersion > newVersion) {
            throw new IllegalStateException(
                    "Database downgrade is not supported."
            );
        }
    }
}
