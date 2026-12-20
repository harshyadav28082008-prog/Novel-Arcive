
package com.novelarchive.app.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseManager extends SQLiteOpenHelper {

    private static DatabaseManager instance;

    private DatabaseManager(Context context) {
        super(
                context.getApplicationContext(),
                DatabaseContract.DATABASE_NAME,
                null,
                DatabaseContract.DATABASE_VERSION
        );
    }

    public static synchronized DatabaseManager getInstance(
            Context context
    ) {
        if (instance == null) {
            instance = new DatabaseManager(context);
        }

        return instance;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.beginTransaction();

        try {
            DatabaseSchema.createAll(db);

            db.execSQL(
                    "INSERT INTO calendars " +
                    "(name, description, color, is_default, " +
                    "scope_type, scope_id, calendar_type, is_main) " +
                    "VALUES ('General', 'Default calendar', '#D6A64B', " +
                    "1, 'GENERAL', 0, 'GREGORIAN', 1)"
            );

            db.execSQL(
                    "INSERT INTO showcase_settings " +
                    "(id, showcase_mode, personal_message) " +
                    "VALUES (1, 'default', '')"
            );

            db.execSQL(
                    "INSERT OR REPLACE INTO database_metadata " +
                    "(metadata_key, metadata_value) " +
                    "VALUES ('schema_version', ?)",
                    new Object[]{
                            String.valueOf(DatabaseContract.DATABASE_VERSION)
                    }
            );

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {

        db.beginTransaction();

        try {
            DatabaseMigration.migrate(
                    db,
                    oldVersion,
                    newVersion
            );

            db.execSQL(
                    "INSERT OR REPLACE INTO database_metadata " +
                    "(metadata_key, metadata_value) " +
                    "VALUES ('schema_version', ?)",
                    new Object[]{String.valueOf(newVersion)}
            );

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void onDowngrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        throw new IllegalStateException(
                "Database downgrade is not supported."
        );
    }

    public SQLiteDatabase getReadable() {
        return getReadableDatabase();
    }

    public SQLiteDatabase getWritable() {
        return getWritableDatabase();
    }
}
