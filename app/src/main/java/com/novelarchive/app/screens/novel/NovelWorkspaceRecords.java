
package com.novelarchive.app.screens.novel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.database.DatabaseManager;

import java.util.ArrayList;
import java.util.List;

public class NovelWorkspaceRecords {

    private final Activity activity;
    private final SQLiteDatabase db;
    private final long novelId;

    private final int BG = Color.rgb(7, 21, 47);
    private final int CARD = Color.rgb(13, 32, 63);
    private final int GOLD = Color.rgb(214, 166, 75);
    private final int PALE = Color.rgb(239, 215, 159);
    private final int MUTED = Color.rgb(166, 180, 202);
    private final int WHITE = Color.WHITE;

    private LinearLayout container;
    private String currentType;
    private String currentSection;

    public NovelWorkspaceRecords(Activity activity, long novelId) {
        this.activity = activity;
        this.novelId = novelId;
        this.db = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createSection(String section) {
        currentSection = section;

        if ("Characters".equals(section)) {
            currentType = "character";
        } else if ("Locations".equals(section)) {
            currentType = "location";
        } else {
            currentType = "note";
        }

        container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        buildHeader();
        loadRecords("");

        return container;
    }

    private void buildHeader() {
        String heading;
        String description;
        String createLabel;

        if ("character".equals(currentType)) {
            heading = "Characters";
            description = "Create and manage the characters belonging to this novel.";
            createLabel = "+ ADD CHARACTER";
        } else if ("location".equals(currentType)) {
            heading = "Locations";
            description = "Keep track of places and settings in your story.";
            createLabel = "+ ADD LOCATION";
        } else {
            heading = "Notes";
            description = "Store research, reminders, observations and story notes.";
            createLabel = "+ CREATE NOTE";
        }

        addText(currentSection.toUpperCase(), 11, GOLD, true);
        addText(heading, 27, PALE, true);
        addText(description, 13, MUTED, false);
        addGap(14);

        TextView create = text(createLabel, 13, BG, true);
        create.setGravity(Gravity.CENTER);
        create.setPadding(dp(12), dp(13), dp(12), dp(13));
        create.setBackground(background(GOLD, 10));

        LinearLayout.LayoutParams createParams = params(-1, -2);
        createParams.bottomMargin = dp(12);
        container.addView(create, createParams);

        create.setOnClickListener(v -> showEditor(null));

        EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("Search " + heading.toLowerCase() + "...");
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setTextSize(13);
        search.setPadding(dp(12), dp(10), dp(12), dp(10));
        search.setBackground(background(CARD, 10));

        LinearLayout.LayoutParams searchParams = params(-1, -2);
        searchParams.bottomMargin = dp(15);
        container.addView(search, searchParams);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after
            ) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count
            ) {
                loadRecords(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadRecords(String query) {
        if (container == null) return;

        // Keep the header and search field.
        while (container.getChildCount() > 4) {
            container.removeViewAt(4);
        }

        List<RecordItem> records = getRecords(query);

        TextView count = text(
                records.size() + (
                        records.size() == 1 ? " record" : " records"
                ),
                11, MUTED, false
        );

        LinearLayout.LayoutParams countParams = params(-1, -2);
        countParams.bottomMargin = dp(8);
        container.addView(count, countParams);

        if (records.isEmpty()) {
            String message = query.trim().isEmpty()
                    ? getEmptyMessage()
                    : "No matching records found.";

            TextView empty = text(message, 13, MUTED, false);
            empty.setPadding(dp(12), dp(18), dp(12), dp(18));
            container.addView(empty, params(-1, -2));
            return;
        }

        for (RecordItem item : records) {
            addRecordCard(item);
        }
    }

    private String getEmptyMessage() {
        if ("character".equals(currentType)) {
            return "No characters have been added to this novel yet.";
        }

        if ("location".equals(currentType)) {
            return "No locations have been added to this novel yet.";
        }

        return "No notes have been created for this novel yet.";
    }

    private void addRecordCard(RecordItem item) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(background(CARD, 12));

        TextView title = text(item.title, 16, PALE, true);
        card.addView(title);

        String subtitle = "";

        if ("character".equals(currentType)) {
            subtitle = item.secondary;
        } else if ("location".equals(currentType)) {
            subtitle = item.secondary.isEmpty()
                    ? "Location"
                    : item.secondary;
        } else {
            subtitle = item.secondary.isEmpty()
                    ? "General note"
                    : item.secondary;
        }

        TextView type = text(subtitle, 11, GOLD, false);

        LinearLayout.LayoutParams typeParams = params(-1, -2);
        typeParams.topMargin = dp(5);
        card.addView(type, typeParams);

        if (!item.description.isEmpty()) {
            TextView description = text(
                    item.description,
                    12, MUTED, false
            );
            description.setMaxLines(4);

            LinearLayout.LayoutParams descParams = params(-1, -2);
            descParams.topMargin = dp(8);
            card.addView(description, descParams);
        }

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        TextView edit = actionText("EDIT");
        TextView delete = actionText("DELETE");

        actions.addView(edit);
        actions.addView(delete);

        LinearLayout.LayoutParams actionParams = params(-1, -2);
        actionParams.topMargin = dp(9);
        card.addView(actions, actionParams);

        edit.setOnClickListener(v -> showEditor(item));
        title.setOnClickListener(v -> showEditor(item));

        delete.setOnClickListener(v -> confirmDelete(item));

        card.setOnClickListener(v -> showEditor(item));

        LinearLayout.LayoutParams cardParams = params(-1, -2);
        cardParams.bottomMargin = dp(10);
        container.addView(card, cardParams);
    }

    // ---------------------------------------------------------
    // CREATE AND EDIT
    // ---------------------------------------------------------

    private void showEditor(RecordItem existing) {
        boolean editing = existing != null;

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(5));

        EditText title = input(getTitleHint());
        EditText secondary = input(getSecondaryHint());
        EditText description = input(getDescriptionHint());

        if (editing) {
            title.setText(existing.title);
            secondary.setText(existing.secondary);
            description.setText(existing.description);
        }

        form.addView(title);

        if (!"note".equals(currentType)) {
            form.addView(secondary);
        }

        description.setMinLines(
                "note".equals(currentType) ? 8 : 4
        );
        description.setGravity(Gravity.TOP | Gravity.START);
        description.setSingleLine(false);
        description.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        form.addView(description);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(getDialogTitle(editing))
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {
                            String name = title.getText()
                                    .toString().trim();

                            if (name.isEmpty()) {
                                title.setError("This field is required");
                                return;
                            }

                            saveRecord(
                                    existing,
                                    name,
                                    secondary.getText().toString().trim(),
                                    description.getText().toString()
                            );

                            dialog.dismiss();
                            loadRecords("");
                            Toast.makeText(
                                    activity,
                                    editing ? "Record updated" : "Record created",
                                    Toast.LENGTH_SHORT
                            ).show();
                        })
        );

        dialog.show();
    }

    private String getTitleHint() {
        if ("character".equals(currentType)) return "Character name";
        if ("location".equals(currentType)) return "Location name";
        return "Note title";
    }

    private String getSecondaryHint() {
        if ("character".equals(currentType)) {
            return "Short profile information";
        }

        if ("location".equals(currentType)) {
            return "Location type (City, Kingdom, Building...)";
        }

        return "";
    }

    private String getDescriptionHint() {
        if ("character".equals(currentType)) {
            return "Character description and profile information...";
        }

        if ("location".equals(currentType)) {
            return "Describe this location...";
        }

        return "Write your note here...";
    }

    private String getDialogTitle(boolean editing) {
        String action = editing ? "Edit " : "Create ";

        if ("character".equals(currentType)) {
            return action + "Character";
        }

        if ("location".equals(currentType)) {
            return action + "Location";
        }

        return action + "Note";
    }

    private void saveRecord(
            RecordItem existing,
            String title,
            String secondary,
            String description
    ) {
        ContentValues values = new ContentValues();
        values.put("updated_at", now());

        if ("character".equals(currentType)) {
            values.put("name", title);
            values.put("description", description);
            values.put("profile_data", secondary);
        } else if ("location".equals(currentType)) {
            values.put("name", title);
            values.put("description", description);
            values.put("location_type", secondary);
        } else {
            values.put("title", title);
            values.put("content", description);
            values.put("note_type", secondary.isEmpty()
                    ? "General"
                    : secondary);
        }

        if (existing != null) {
            db.update(
                    getTable(),
                    values,
                    "id=?",
                    new String[]{String.valueOf(existing.id)}
            );
            return;
        }

        values.put("created_at", now());
        values.put("is_deleted", 0);

        long id = db.insert(getTable(), null, values);

        if (id != -1) {
            addNovelLink(id);
        } else {
            Toast.makeText(
                    activity,
                    "Could not save this record.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private String getTable() {
        if ("character".equals(currentType)) return "characters";
        if ("location".equals(currentType)) return "locations";
        return "notes";
    }

    // ---------------------------------------------------------
    // DATABASE QUERIES
    // ---------------------------------------------------------

    private List<RecordItem> getRecords(String query) {
        List<RecordItem> result = new ArrayList<>();

        String table = getTable();
        String idColumn = "id";

        String titleColumn =
                "note".equals(currentType) ? "title" : "name";

        String secondaryColumn;
        String descriptionColumn;

        if ("character".equals(currentType)) {
            secondaryColumn = "profile_data";
            descriptionColumn = "description";
        } else if ("location".equals(currentType)) {
            secondaryColumn = "location_type";
            descriptionColumn = "description";
        } else {
            secondaryColumn = "note_type";
            descriptionColumn = "content";
        }

        String sql =
                "SELECT DISTINCT e." + idColumn +
                ", e." + titleColumn +
                ", e." + secondaryColumn +
                ", e." + descriptionColumn +
                " FROM " + table + " e " +
                "INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=? " +
                "AND l.target_type=? AND l.target_id=e.id) " +
                "OR (l.target_type='novel' AND l.target_id=? " +
                "AND l.source_type=? AND l.source_id=e.id)) " +
                "WHERE e.is_deleted=0 " +
                "AND (e." + titleColumn + " LIKE ? " +
                "OR e." + secondaryColumn + " LIKE ? " +
                "OR e." + descriptionColumn + " LIKE ?) " +
                "ORDER BY e." + titleColumn + " COLLATE NOCASE";

        String search = "%" + query.trim() + "%";

        Cursor c = db.rawQuery(
                sql,
                new String[]{
                        String.valueOf(novelId),
                        currentType,
                        String.valueOf(novelId),
                        currentType,
                        search,
                        search,
                        search
                }
        );

        while (c.moveToNext()) {
            RecordItem item = new RecordItem();
            item.id = c.getLong(0);
            item.title = safe(c.getString(1));
            item.secondary = safe(c.getString(2));
            item.description = safe(c.getString(3));
            result.add(item);
        }

        c.close();
        return result;
    }

    private void addNovelLink(long recordId) {
        Cursor c = db.rawQuery(
                "SELECT id FROM entity_links WHERE " +
                "source_type='novel' AND source_id=? " +
                "AND target_type=? AND target_id=?",
                new String[]{
                        String.valueOf(novelId),
                        currentType,
                        String.valueOf(recordId)
                }
        );

        boolean exists = c.moveToFirst();
        c.close();

        if (exists) return;

        ContentValues link = new ContentValues();
        link.put("source_type", "novel");
        link.put("source_id", novelId);
        link.put("target_type", currentType);
        link.put("target_id", recordId);
        link.put("link_label", "contains");
        link.put("created_at_link", now());

        db.insert("entity_links", null, link);
    }

    // ---------------------------------------------------------
    // DELETE
    // ---------------------------------------------------------

    private void confirmDelete(RecordItem item) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete record?")
                .setMessage(
                        "This record will be hidden from this section. " +
                        "Other records and their data will not be deleted."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (dialog, which) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);
                    values.put("updated_at", now());

                    db.update(
                            getTable(),
                            values,
                            "id=?",
                            new String[]{String.valueOf(item.id)}
                    );

                    loadRecords("");
                    Toast.makeText(
                            activity,
                            "Record deleted",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    // ---------------------------------------------------------
    // UI HELPERS
    // ---------------------------------------------------------

    private void addText(
            String value, int size, int color, boolean bold
    ) {
        TextView view = text(value, size, color, bold);

        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(8);
        container.addView(view, p);
    }

    private void addGap(int height) {
        View gap = new View(activity);
        container.addView(gap, params(1, dp(height)));
    }

    private TextView actionText(String value) {
        TextView view = text(value, 10, GOLD, true);
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        return view;
    }

    private EditText input(String hint) {
        EditText edit = new EditText(activity);
        edit.setHint(hint);
        edit.setTextColor(WHITE);
        edit.setHintTextColor(MUTED);
        edit.setTextSize(14);
        edit.setPadding(dp(12), dp(10), dp(12), dp(10));
        edit.setBackground(background(CARD, 9));

        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(10);
        edit.setLayoutParams(p);

        return edit;
    }

    private TextView text(
            String value, int size, int color, boolean bold
    ) {
        TextView t = new TextView(activity);
        t.setText(value == null ? "" : value);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return t;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(float value) {
        return (int) (value *
                activity.getResources().getDisplayMetrics().density);
    }

    private String now() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private static class RecordItem {
        long id;
        String title;
        String secondary;
        String description;
    }
}
