
package com.novelarchive.app.database;

public final class DatabaseContract {

    private DatabaseContract() {}

    public static final String DATABASE_NAME = "novel_archive.db";
    public static final int DATABASE_VERSION = 4;

    public static final String ID = "id";
    public static final String TITLE = "title";
    public static final String NAME = "name";
    public static final String DESCRIPTION = "description";
    public static final String CREATED_AT = "created_at";
    public static final String UPDATED_AT = "updated_at";
    public static final String IS_DELETED = "is_deleted";

    public static final class Tables {
        public static final String NOVELS = "novels";
        public static final String VOLUMES = "volumes";
        public static final String CHAPTERS = "chapters";

        public static final String UNIVERSES = "universes";
        public static final String LOCATIONS = "locations";
        public static final String CHARACTERS = "characters";

        public static final String NAME_ENTRIES = "name_entries";
        public static final String NAME_USAGES = "name_usages";

        public static final String CALENDARS = "calendars";
        public static final String CALENDAR_MONTHS = "calendar_months";
        public static final String CALENDAR_WEEKDAYS = "calendar_weekdays";
        public static final String CALENDAR_SPECIAL_DAYS = "calendar_special_days";
        public static final String CALENDAR_CONVERSION_LINKS = "calendar_conversion_links";
        public static final String CALENDAR_CONVERSION_ANCHORS = "calendar_conversion_anchors";

        public static final String TIMELINE_EVENTS = "timeline_events";

        public static final String FLOWCHARTS = "flowcharts";
        public static final String FLOWCHART_NODES = "flowchart_nodes";
        public static final String FLOWCHART_EDGES = "flowchart_edges";

        public static final String NOTES = "notes";
        public static final String IDEAS = "ideas";

        public static final String ARTIFACTS = "artifacts";
        public static final String LORE_ENTRIES = "lore_entries";

        public static final String TAGS = "tags";
        public static final String CATEGORIES = "categories";
        public static final String ENTITY_TAGS = "entity_tags";
        public static final String ENTITY_CATEGORIES = "entity_categories";
        public static final String ENTITY_LINKS = "entity_links";

        public static final String ATTACHMENTS = "attachments";
        public static final String ATTACHMENT_LINKS = "attachment_links";

        public static final String RECENT_ITEMS = "recent_items";
        public static final String SHOWCASE_SETTINGS = "showcase_settings";
        public static final String SHOWCASE_IMAGES = "showcase_images";

        public static final String APP_SETTINGS = "app_settings";
        public static final String DATABASE_METADATA = "database_metadata";
    }

    public static final class CalendarTypes {
        public static final String GREGORIAN = "GREGORIAN";
        public static final String CUSTOM = "CUSTOM";
    }

    public static final class CalendarScopes {
        public static final String GENERAL = "GENERAL";
        public static final String UNIVERSE = "UNIVERSE";
        public static final String NOVEL = "NOVEL";
    }

    public static final class ConversionTypes {
        public static final String ABSOLUTE_DAY = "ABSOLUTE_DAY";
        public static final String MANUAL_ANCHORS = "MANUAL_ANCHORS";
    }

    public static final class EntityTypes {
        public static final String NOVEL = "novel";
        public static final String VOLUME = "volume";
        public static final String CHAPTER = "chapter";
        public static final String UNIVERSE = "universe";
        public static final String LOCATION = "location";
        public static final String CHARACTER = "character";
        public static final String NAME = "name";
        public static final String TIMELINE_EVENT = "timeline_event";
        public static final String FLOWCHART = "flowchart";
        public static final String NOTE = "note";
        public static final String IDEA = "idea";
        public static final String ARTIFACT = "artifact";
        public static final String LORE = "lore";
    }
}
