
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
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.database.DatabaseManager;

import java.util.ArrayList;
import java.util.List;

public class NovelWorkspaceNotes {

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
    private LinearLayout recordsContainer;

    private final List<VolumeItem> volumes = new ArrayList<>();
    private final List<ChapterItem> chapters = new ArrayList<>();

    private String currentSearch = "";

    public NovelWorkspaceNotes(Activity activity, long novelId) {
        this.activity = activity;
        this.novelId = novelId;
        this.db = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createSection() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(15), dp(12), dp(15), dp(20));

        scroll.addView(container);

        buildScreen();
        return scroll;
    }

    private void buildScreen() {
        container.removeAllViews();

        addText("CHAPTER PLANNING", 11, GOLD, true);
        addText("Notes Workspace", 27, PALE, true);
        addText(
                "Keep your plot ideas, character arcs and chapter plans organised.",
                13, MUTED, false
        );

        addGap(12);

        addText("STORY LOCATION", 11, GOLD, true);
        addText("Universe: " + getUniverseName(), 13, PALE, false);
        addText("Novel: " + getNovelName(), 13, PALE, false);

        addGap(15);

        TextView create = actionButton("+ CREATE NOTE");
        container.addView(create, params(-1, dp(48)));
        create.setOnClickListener(v -> showCreateDialog());

        addGap(14);

        addText("YOUR NOTES", 11, GOLD, true);

        EditText search = input("Search notes...");
        container.addView(search, params(-1, -2));

        recordsContainer = new LinearLayout(activity);
        recordsContainer.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams recordsParams = params(-1, -2);
        recordsParams.topMargin = dp(10);
        container.addView(recordsContainer, recordsParams);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after
            ) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count
            ) {
                currentSearch = s.toString();
                loadNotes(currentSearch);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadNotes("");
    }

    // ---------------------------------------------------------
    // NOTE LIST
    // ---------------------------------------------------------

    private void loadNotes(String query) {
        if (recordsContainer == null) return;

        recordsContainer.removeAllViews();

        String pattern = "%" + query.trim() + "%";

        Cursor c = db.rawQuery(
                "SELECT DISTINCT n.id, n.title, n.content, n.note_type " +
                "FROM notes n INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=? " +
                "AND l.target_type='note' AND l.target_id=n.id) " +
                "OR (l.source_type='note' AND l.source_id=n.id " +
                "AND l.target_type='novel' AND l.target_id=?)) " +
                "WHERE n.is_deleted=0 AND " +
                "(n.title LIKE ? OR n.content LIKE ?) " +
                "ORDER BY n.updated_at DESC, n.id DESC",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(novelId),
                        pattern,
                        pattern
                }
        );

        int count = 0;

        while (c.moveToNext()) {
            count++;

            NoteItem item = new NoteItem();
            item.id = c.getLong(0);
            item.title = safe(c.getString(1));
            item.content = safe(c.getString(2));
            item.type = safe(c.getString(3));

            item.volumeId = getLinkedId(
                    "note", item.id, "volume"
            );

            item.chapterId = getLinkedId(
                    "note", item.id, "chapter"
            );

            addNoteCard(item);
        }

        c.close();

        if (count == 0) {
            addRecordText(
                    query.trim().isEmpty()
                            ? "No notes yet. Create your first chapter plan."
                            : "No matching notes found."
            );
        } else {
            addRecordText(count + (count == 1 ? " note" : " notes"));
        }
    }

    private void addNoteCard(NoteItem item) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(background(CARD, 12));

        TextView title = text(item.title, 16, PALE, true);
        card.addView(title);

        TextView type = text(
                item.type.isEmpty() ? "Text" : item.type,
                11, GOLD, true
        );

        LinearLayout.LayoutParams typeParams = params(-1, -2);
        typeParams.topMargin = dp(5);
        card.addView(type, typeParams);

        String location = getVolumeTitle(item.volumeId)
                + "  /  " + getChapterTitle(item.chapterId);

        TextView locationText = text(location, 11, MUTED, false);
        LinearLayout.LayoutParams locationParams = params(-1, -2);
        locationParams.topMargin = dp(5);
        card.addView(locationText, locationParams);

        if (!item.content.isEmpty()) {
            TextView content = text(item.content, 13, MUTED, false);
            content.setMaxLines(5);

            LinearLayout.LayoutParams contentParams = params(-1, -2);
            contentParams.topMargin = dp(8);
            card.addView(content, contentParams);
        }

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.END);

        TextView edit = text("EDIT", 11, GOLD, true);
        TextView delete = text("DELETE", 11, GOLD, true);

        edit.setPadding(dp(12), dp(10), dp(12), dp(5));
        delete.setPadding(dp(12), dp(10), dp(5), dp(5));

        actions.addView(edit);
        actions.addView(delete);
        card.addView(actions);

        edit.setOnClickListener(v -> showEditDialog(item));
        title.setOnClickListener(v -> showEditDialog(item));
        delete.setOnClickListener(v -> confirmDelete(item));

        LinearLayout.LayoutParams cardParams = params(-1, -2);
        cardParams.bottomMargin = dp(10);
        recordsContainer.addView(card, cardParams);
    }

    // ---------------------------------------------------------
    // CREATE NOTE DIALOG
    // ---------------------------------------------------------

    private void showCreateDialog() {
        showNoteDialog(null);
    }

    private void showEditDialog(NoteItem item) {
        showNoteDialog(item);
    }

    private void showNoteDialog(NoteItem existing) {
        boolean editing = existing != null;

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(16), dp(8), dp(16), dp(8));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(form);

        EditText title = input("Note title");

        TextView typeLabel = text("NOTE FORMAT", 11, GOLD, true);
        Spinner typeSpinner = new Spinner(activity);

        List<String> types = new ArrayList<>();
        types.add("Text");
        types.add("Flowchart");
        types.add("Combined");

        setSpinner(typeSpinner, types);

        EditText content = input("Write your story ideas here...");
        content.setMinLines(5);
        content.setGravity(Gravity.TOP | Gravity.START);
        content.setSingleLine(false);
        content.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );

        TextView volumeLabel = text("VOLUME", 11, GOLD, true);
        Spinner volumeSpinner = new Spinner(activity);

        TextView chapterLabel = text("CHAPTER", 11, GOLD, true);
        Spinner chapterSpinner = new Spinner(activity);

        TextView volumeCreate = actionButton("+ CREATE VOLUME");
        TextView chapterCreate = actionButton("+ CREATE CHAPTER");

        loadVolumes();

        populateVolumeSpinner(volumeSpinner, -1);
        populateChapterSpinner(chapterSpinner, -1);

        final long[] selectedVolume = {-1};
        final long[] selectedChapter = {-1};

        volumeSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        selectedVolume[0] = position == 0
                                ? -1 : volumes.get(position - 1).id;

                        loadChapters(selectedVolume[0]);
                        populateChapterSpinner(chapterSpinner, -1);
                        selectedChapter[0] = -1;
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                }
        );

        chapterSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        selectedChapter[0] = position == 0
                                ? -1 : chapters.get(position - 1).id;
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                }
        );

        volumeCreate.setOnClickListener(v ->
                showCreateVolume(volumeSpinner, chapterSpinner)
        );

        chapterCreate.setOnClickListener(v -> {
            if (selectedVolume[0] == -1) {
                toast("Select a volume first.");
                return;
            }

            showCreateChapter(
                    selectedVolume[0],
                    volumeSpinner,
                    chapterSpinner
            );
        });

        form.addView(title);
        addFormGap(form, 10);
        form.addView(typeLabel);
        form.addView(typeSpinner);
        addFormGap(form, 12);
        form.addView(volumeLabel);
        form.addView(volumeSpinner);
        addFormGap(form, 6);
        form.addView(volumeCreate);
        addFormGap(form, 12);
        form.addView(chapterLabel);
        form.addView(chapterSpinner);
        addFormGap(form, 6);
        form.addView(chapterCreate);
        addFormGap(form, 14);
        form.addView(text("NOTE CONTENT", 11, GOLD, true));
        form.addView(content);

        if (editing) {
            title.setText(existing.title);
            content.setText(existing.content);

            int typeIndex = types.indexOf(existing.type);
            if (typeIndex >= 0) {
                typeSpinner.setSelection(typeIndex);
            }

            // Select the existing volume and chapter.
            if (existing.volumeId != -1) {
                int volumePosition = findVolumePosition(existing.volumeId);
                if (volumePosition >= 0) {
                    volumeSpinner.setSelection(volumePosition);
                    selectedVolume[0] = existing.volumeId;

                    loadChapters(existing.volumeId);
                    populateChapterSpinner(
                            chapterSpinner, existing.chapterId
                    );

                    selectedChapter[0] = existing.chapterId;
                }
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? "Edit Note" : "Create Note")
                .setView(scroll)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {
                            String name = title.getText().toString().trim();

                            if (name.isEmpty()) {
                                title.setError("Enter a note title.");
                                return;
                            }

                            if (selectedVolume[0] == -1) {
                                toast("Select a volume.");
                                return;
                            }

                            if (selectedChapter[0] == -1) {
                                toast("Select a chapter.");
                                return;
                            }

                            String noteType = typeSpinner
                                    .getSelectedItem().toString();

                            saveNote(
                                    existing,
                                    name,
                                    content.getText().toString(),
                                    noteType,
                                    selectedVolume[0],
                                    selectedChapter[0]
                            );

                            dialog.dismiss();
                            loadNotes(currentSearch);
                        })
        );

        dialog.show();
    }

    private void populateVolumeSpinner(
            Spinner spinner, long selectedId
    ) {
        loadVolumes();

        List<String> names = new ArrayList<>();
        names.add("Select a volume");

        for (VolumeItem item : volumes) {
            names.add(item.title);
        }

        setSpinner(spinner, names);

        int position = findVolumePosition(selectedId);
        if (position >= 0) spinner.setSelection(position);
    }

    private void populateChapterSpinner(
            Spinner spinner, long selectedId
    ) {
        List<String> names = new ArrayList<>();
        names.add("Select a chapter");

        for (ChapterItem item : chapters) {
            names.add(item.title);
        }

        setSpinner(spinner, names);

        int position = findChapterPosition(selectedId);
        if (position >= 0) spinner.setSelection(position);
    }

    private int findVolumePosition(long id) {
        if (id == -1) return 0;

        for (int i = 0; i < volumes.size(); i++) {
            if (volumes.get(i).id == id) return i + 1;
        }

        return -1;
    }

    private int findChapterPosition(long id) {
        if (id == -1) return 0;

        for (int i = 0; i < chapters.size(); i++) {
            if (chapters.get(i).id == id) return i + 1;
        }

        return -1;
    }

    // ---------------------------------------------------------
    // VOLUME AND CHAPTER CREATION
    // ---------------------------------------------------------

    private void showCreateVolume(
            Spinner volumeSpinner,
            Spinner chapterSpinner
    ) {
        EditText title = input("Volume title");

        new AlertDialog.Builder(activity)
                .setTitle("Create Volume")
                .setView(title)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("CREATE", (dialog, which) -> {
                    String name = title.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("Enter a volume title.");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("title", name);
                    values.put("volume_number", getNextVolumeNumber());
                    values.put("created_at", now());
                    values.put("updated_at", now());
                    values.put("is_deleted", 0);

                    long id = db.insert("volumes", null, values);

                    if (id == -1) {
                        toast("Could not create volume.");
                        return;
                    }

                    insertLink(
                            "novel", novelId,
                            "volume", id, "contains"
                    );

                    loadVolumes();
                    populateVolumeSpinner(volumeSpinner, id);
                    loadChapters(id);
                    populateChapterSpinner(chapterSpinner, -1);

                    toast("Volume created");
                })
                .show();
    }

    private void showCreateChapter(
            long volumeId,
            Spinner volumeSpinner,
            Spinner chapterSpinner
    ) {
        EditText title = input("Chapter title");

        new AlertDialog.Builder(activity)
                .setTitle("Create Chapter")
                .setView(title)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("CREATE", (dialog, which) -> {
                    String name = title.getText().toString().trim();

                    if (name.isEmpty()) {
                        toast("Enter a chapter title.");
                        return;
                    }

                    loadChapters(volumeId);

                    ContentValues values = new ContentValues();
                    values.put("title", name);
                    values.put("chapter_number", chapters.size() + 1);
                    values.put("content", "");
                    values.put("status", "Draft");
                    values.put("created_at", now());
                    values.put("updated_at", now());
                    values.put("is_deleted", 0);

                    long id = db.insert("chapters", null, values);

                    if (id == -1) {
                        toast("Could not create chapter.");
                        return;
                    }

                    insertLink(
                            "volume", volumeId,
                            "chapter", id, "contains"
                    );

                    loadChapters(volumeId);
                    populateChapterSpinner(chapterSpinner, id);

                    toast("Chapter created");
                })
                .show();
    }

    private int getNextVolumeNumber() {
        Cursor c = db.rawQuery(
                "SELECT MAX(v.volume_number) FROM volumes v " +
                "INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=? " +
                "AND l.target_type='volume' AND l.target_id=v.id) " +
                "OR (l.source_type='volume' AND l.source_id=v.id " +
                "AND l.target_type='novel' AND l.target_id=?)) " +
                "WHERE v.is_deleted=0",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(novelId)
                }
        );

        int number = 1;
        if (c.moveToFirst() && !c.isNull(0)) {
            number = c.getInt(0) + 1;
        }
        c.close();
        return number;
    }

    // ---------------------------------------------------------
    // SAVE NOTE AND RELATIONSHIPS
    // ---------------------------------------------------------

    private void saveNote(
            NoteItem existing,
            String title,
            String content,
            String type,
            long volumeId,
            long chapterId
    ) {
        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("content", content);
        values.put("note_type", type);
        values.put("updated_at", now());

        if (existing != null) {
            db.beginTransaction();

            try {
                db.update(
                        "notes",
                        values,
                        "id=?",
                        new String[]{String.valueOf(existing.id)}
                );

                // Remove only the old location relationships.
                db.delete(
                        "entity_links",
                        "((source_type='volume' AND source_id=? " +
                        "AND target_type='note' AND target_id=?) " +
                        "OR (source_type='note' AND source_id=? " +
                        "AND target_type='volume' AND target_id=?) " +
                        "OR (source_type='chapter' AND source_id=? " +
                        "AND target_type='note' AND target_id=?) " +
                        "OR (source_type='note' AND source_id=? " +
                        "AND target_type='chapter' AND target_id=?))",
                        new String[]{
                                String.valueOf(existing.volumeId),
                                String.valueOf(existing.id),
                                String.valueOf(existing.id),
                                String.valueOf(existing.volumeId),
                                String.valueOf(existing.chapterId),
                                String.valueOf(existing.id),
                                String.valueOf(existing.id),
                                String.valueOf(existing.chapterId)
                        }
                );

                insertLink(
                        "volume", volumeId,
                        "note", existing.id, "contains"
                );

                insertLink(
                        "chapter", chapterId,
                        "note", existing.id, "contains"
                );

                db.setTransactionSuccessful();
                toast("Note updated");
            } finally {
                db.endTransaction();
            }

            return;
        }

        values.put("created_at", now());
        values.put("is_deleted", 0);

        db.beginTransaction();

        try {
            long id = db.insert("notes", null, values);

            if (id == -1) {
                toast("Could not save note.");
                return;
            }

            insertLink(
                    "novel", novelId, "note", id, "contains"
            );

            insertLink(
                    "volume", volumeId, "note", id, "contains"
            );

            insertLink(
                    "chapter", chapterId, "note", id, "contains"
            );

            db.setTransactionSuccessful();
            toast("Note created");
        } finally {
            db.endTransaction();
        }
    }

    private void insertLink(
            String sourceType,
            long sourceId,
            String targetType,
            long targetId,
            String label
    ) {
        ContentValues link = new ContentValues();
        link.put("source_type", sourceType);
        link.put("source_id", sourceId);
        link.put("target_type", targetType);
        link.put("target_id", targetId);
        link.put("link_label", label);
        link.put("created_at_link", now());

        db.insertWithOnConflict(
                "entity_links",
                null,
                link,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    private long getLinkedId(
            String entityType,
            long entityId,
            String linkedType
    ) {
        Cursor c = db.rawQuery(
                "SELECT target_id FROM entity_links " +
                "WHERE source_type=? AND source_id=? AND target_type=? " +
                "UNION " +
                "SELECT source_id FROM entity_links " +
                "WHERE target_type=? AND target_id=? AND source_type=? " +
                "LIMIT 1",
                new String[]{
                        entityType,
                        String.valueOf(entityId),
                        linkedType,
                        entityType,
                        String.valueOf(entityId),
                        linkedType
                }
        );

        long result = -1;
        if (c.moveToFirst()) result = c.getLong(0);
        c.close();
        return result;
    }

    // ---------------------------------------------------------
    // LOAD VOLUMES AND CHAPTERS
    // ---------------------------------------------------------

    private void loadVolumes() {
        volumes.clear();

        Cursor c = db.rawQuery(
                "SELECT DISTINCT v.id, v.title, v.volume_number " +
                "FROM volumes v INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=? " +
                "AND l.target_type='volume' AND l.target_id=v.id) " +
                "OR (l.source_type='volume' AND l.source_id=v.id " +
                "AND l.target_type='novel' AND l.target_id=?)) " +
                "WHERE v.is_deleted=0 " +
                "ORDER BY v.volume_number, v.id",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(novelId)
                }
        );

        while (c.moveToNext()) {
            VolumeItem item = new VolumeItem();
            item.id = c.getLong(0);
            item.title = safe(c.getString(1));
            item.number = c.getInt(2);
            volumes.add(item);
        }

        c.close();
    }

    private void loadChapters(long volumeId) {
        chapters.clear();

        if (volumeId == -1) return;

        Cursor c = db.rawQuery(
                "SELECT DISTINCT ch.id, ch.title, ch.chapter_number " +
                "FROM chapters ch INNER JOIN entity_links l ON " +
                "((l.source_type='volume' AND l.source_id=? " +
                "AND l.target_type='chapter' AND l.target_id=ch.id) " +
                "OR (l.source_type='chapter' AND l.source_id=ch.id " +
                "AND l.target_type='volume' AND l.target_id=?)) " +
                "WHERE ch.is_deleted=0 " +
                "ORDER BY ch.chapter_number, ch.id",
                new String[]{
                        String.valueOf(volumeId),
                        String.valueOf(volumeId)
                }
        );

        while (c.moveToNext()) {
            ChapterItem item = new ChapterItem();
            item.id = c.getLong(0);
            item.title = safe(c.getString(1));
            item.number = c.getInt(2);
            chapters.add(item);
        }

        c.close();
    }

    // ---------------------------------------------------------
    // DELETE NOTE
    // ---------------------------------------------------------

    private void confirmDelete(NoteItem item) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete note?")
                .setMessage(
                        "This note will be hidden from the workspace."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (dialog, which) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);
                    values.put("updated_at", now());

                    db.update(
                            "notes",
                            values,
                            "id=?",
                            new String[]{String.valueOf(item.id)}
                    );

                    loadNotes(currentSearch);
                    toast("Note deleted");
                })
                .show();
    }

    // ---------------------------------------------------------
    // DISPLAY HELPERS
    // ---------------------------------------------------------

    private String getNovelName() {
        Cursor c = db.rawQuery(
                "SELECT title FROM novels WHERE id=? AND is_deleted=0",
                new String[]{String.valueOf(novelId)}
        );

        String name = "Unknown novel";
        if (c.moveToFirst()) name = safe(c.getString(0));
        c.close();

        return name;
    }

    private String getUniverseName() {
        Cursor c = db.rawQuery(
                "SELECT u.name FROM universes u " +
                "INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=? " +
                "AND l.target_type='universe' AND l.target_id=u.id) " +
                "OR (l.source_type='universe' AND l.source_id=u.id " +
                "AND l.target_type='novel' AND l.target_id=?)) " +
                "WHERE u.is_deleted=0 LIMIT 1",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(novelId)
                }
        );

        String name = "Not linked to a universe";
        if (c.moveToFirst()) name = safe(c.getString(0));
        c.close();

        return name;
    }

    private String getVolumeTitle(long id) {
        if (id == -1) return "No volume";

        Cursor c = db.rawQuery(
                "SELECT title FROM volumes WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        String value = "Unknown volume";
        if (c.moveToFirst()) value = safe(c.getString(0));
        c.close();

        return value;
    }

    private String getChapterTitle(long id) {
        if (id == -1) return "No chapter";

        Cursor c = db.rawQuery(
                "SELECT title FROM chapters WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        String value = "Unknown chapter";
        if (c.moveToFirst()) value = safe(c.getString(0));
        c.close();

        return value;
    }

    private void setSpinner(Spinner spinner, List<String> values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                activity,
                android.R.layout.simple_spinner_item,
                values
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    private void addRecordText(String value) {
        TextView t = text(value, 12, MUTED, false);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        recordsContainer.addView(t);
    }

    private void addText(
            String value, int size, int color, boolean bold
    ) {
        TextView t = text(value, size, color, bold);
        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(7);
        container.addView(t, p);
    }

    private void addGap(int height) {
        View v = new View(activity);
        container.addView(v, params(1, dp(height)));
    }

    private void addFormGap(LinearLayout parent, int height) {
        View gap = new View(activity);
        parent.addView(gap, params(1, dp(height)));
    }

    private TextView actionButton(String value) {
        TextView t = text(value, 13, BG, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
        t.setBackground(background(GOLD, 10));
        return t;
    }

    private EditText input(String hint) {
        EditText e = new EditText(activity);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setTextSize(14);
        e.setPadding(dp(12), dp(9), dp(12), dp(9));
        e.setBackground(background(CARD, 9));
        return e;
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

    private void toast(String message) {
        Toast.makeText(
                activity, message, Toast.LENGTH_SHORT
        ).show();
    }

    private static class VolumeItem {
        long id;
        String title;
        int number;
    }

    private static class ChapterItem {
        long id;
        String title;
        int number;
    }

    private static class NoteItem {
        long id;
        String title;
        String content;
        String type;
        long volumeId = -1;
        long chapterId = -1;
    }
}
