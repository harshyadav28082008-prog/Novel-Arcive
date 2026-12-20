
package com.novelarchive.app.screens.novel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.database.DatabaseManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NovelPage {

    public static final int REQUEST_COVER_IMAGE = 4103;

    private final Activity activity;
    private final SQLiteDatabase database;

    private LinearLayout pageContent;
    private EditText searchInput;
    private ImageView coverPreview;

    private Uri pendingCoverUri;
    private boolean removeCover = false;
    private String existingCoverPath;

    private String sortMode = "Recently updated";

    private final int BG = Color.rgb(7, 21, 47);
    private final int CARD = Color.rgb(13, 32, 63);
    private final int GOLD = Color.rgb(214, 166, 75);
    private final int PALE = Color.rgb(239, 215, 159);
    private final int MUTED = Color.rgb(166, 180, 202);
    private final int WHITE = Color.WHITE;

    public NovelPage(Activity activity) {
        this.activity = activity;
        database = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createView() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        pageContent = new LinearLayout(activity);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        pageContent.setPadding(dp(22), dp(38), dp(22), dp(40));

        scroll.addView(pageContent);

        buildHeader();
        buildSearchAndSort();
        loadContent();

        return scroll;
    }

    private void buildHeader() {
        TextView eyebrow = text("YOUR LIBRARY", 11, GOLD, true);
        eyebrow.setLetterSpacing(0.16f);
        pageContent.addView(eyebrow);

        TextView title = text("Novels", 32, PALE, true);
        LinearLayout.LayoutParams titleParams = params(-1, -2);
        titleParams.topMargin = dp(9);
        pageContent.addView(title, titleParams);

        TextView subtitle = text(
                "Organise your stories, worlds and manuscripts.",
                13, MUTED, false
        );

        LinearLayout.LayoutParams subParams = params(-1, -2);
        subParams.topMargin = dp(9);
        pageContent.addView(subtitle, subParams);

        Button create = button("+  CREATE NOVEL", true);

        LinearLayout.LayoutParams buttonParams = params(-2, dp(48));
        buttonParams.topMargin = dp(29);
        pageContent.addView(create, buttonParams);

        create.setOnClickListener(v -> showNovelDialog(null));
    }

    private void buildSearchAndSort() {
        searchInput = new EditText(activity);
        searchInput.setSingleLine(true);
        searchInput.setTextColor(WHITE);
        searchInput.setHintTextColor(MUTED);
        searchInput.setHint("Search novels...");
        searchInput.setTextSize(14);
        searchInput.setPadding(dp(14), 0, dp(14), 0);
        searchInput.setBackground(background(CARD, 12));

        LinearLayout.LayoutParams searchParams = params(-1, dp(49));
        searchParams.topMargin = dp(32);
        pageContent.addView(searchInput, searchParams);

        Spinner sort = new Spinner(activity);

        String[] options = {
                "Recently updated",
                "Recently added",
                "Name A-Z",
                "Name Z-A"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                activity,
                android.R.layout.simple_spinner_dropdown_item,
                options
        );

        sort.setAdapter(adapter);

        LinearLayout.LayoutParams sortParams = params(-1, dp(48));
        sortParams.topMargin = dp(12);
        pageContent.addView(sort, sortParams);

        sort.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        sortMode = options[position];
                        loadContent();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {}
                }
        );

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after
            ) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count
            ) {
                loadContent();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadContent() {
        if (pageContent == null) return;

        // Header: eyebrow, title, subtitle, create, search, sort.
        int firstContentIndex = 6;

        while (pageContent.getChildCount() > firstContentIndex) {
            pageContent.removeViewAt(firstContentIndex);
        }

        String query = searchInput == null
                ? ""
                : searchInput.getText().toString().trim();

        List<Novel> all = getNovels(query);

        addSectionTitle("RECENTLY OPENED");

        List<Novel> recent = getRecentNovels(query);

        if (recent.isEmpty()) {
            addEmptyMessage(
                    "Your recently opened novels will appear here."
            );
        } else {
            addNovelGrid(recent);
        }

        List<Universe> universes = getUniverses();
        Set<Long> associatedNovelIds = new HashSet<>();

        for (Universe universe : universes) {
            List<Novel> novels =
                    getNovelsForUniverse(universe.id, query);

            if (novels.isEmpty()) continue;

            addSectionTitle(universe.name);

            for (Novel novel : novels) {
                associatedNovelIds.add(novel.id);
            }

            addNovelGrid(novels);
        }

        List<Novel> independent = new ArrayList<>();

        for (Novel novel : all) {
            if (!associatedNovelIds.contains(novel.id)) {
                independent.add(novel);
            }
        }

        if (!independent.isEmpty()) {
            addSectionTitle("INDEPENDENT NOVELS");
            addNovelGrid(independent);
        }

        if (all.isEmpty()) {
            addEmptyMessage(
                    "No novels found. Create your first novel to begin."
            );
        }
    }

    private List<Novel> getNovels(String query) {
        List<Novel> list = new ArrayList<>();

        String sql =
                "SELECT id, title, description, status, genre, language, " +
                "created_at, updated_at FROM novels " +
                "WHERE is_deleted = 0 AND title LIKE ?";

        Cursor c = database.rawQuery(
                sql,
                new String[]{"%" + query + "%"}
        );

        while (c.moveToNext()) {
            list.add(readNovel(c));
        }

        c.close();
        sortNovels(list);
        return list;
    }

    private List<Novel> getRecentNovels(String query) {
        List<Novel> list = new ArrayList<>();

        Cursor c = database.rawQuery(
                "SELECT n.id, n.title, n.description, n.status, " +
                "n.genre, n.language, n.created_at, n.updated_at " +
                "FROM recent_items r " +
                "INNER JOIN novels n ON n.id = r.entity_id " +
                "WHERE r.entity_type = 'novel' " +
                "AND n.is_deleted = 0 AND n.title LIKE ? " +
                "ORDER BY r.opened_at DESC LIMIT 4",
                new String[]{"%" + query + "%"}
        );

        while (c.moveToNext()) {
            list.add(readNovel(c));
        }

        c.close();
        return list;
    }

    private List<Universe> getUniverses() {
        List<Universe> list = new ArrayList<>();

        Cursor c = database.rawQuery(
                "SELECT id, name FROM universes " +
                "WHERE is_deleted = 0 ORDER BY name COLLATE NOCASE",
                null
        );

        while (c.moveToNext()) {
            Universe u = new Universe();
            u.id = c.getLong(0);
            u.name = c.getString(1);
            list.add(u);
        }

        c.close();
        return list;
    }

    private List<Novel> getNovelsForUniverse(
            long universeId, String query
    ) {
        List<Novel> list = new ArrayList<>();

        Cursor c = database.rawQuery(
                "SELECT n.id, n.title, n.description, n.status, " +
                "n.genre, n.language, n.created_at, n.updated_at " +
                "FROM entity_links l " +
                "INNER JOIN novels n " +
                "ON l.source_type = 'novel' " +
                "AND l.source_id = n.id " +
                "WHERE l.target_type = 'universe' " +
                "AND l.target_id = ? AND n.is_deleted = 0 " +
                "AND n.title LIKE ? " +
                "UNION " +
                "SELECT n.id, n.title, n.description, n.status, " +
                "n.genre, n.language, n.created_at, n.updated_at " +
                "FROM entity_links l " +
                "INNER JOIN novels n " +
                "ON l.target_type = 'novel' " +
                "AND l.target_id = n.id " +
                "WHERE l.source_type = 'universe' " +
                "AND l.source_id = ? AND n.is_deleted = 0 " +
                "AND n.title LIKE ?",
                new String[]{
                        String.valueOf(universeId), "%" + query + "%",
                        String.valueOf(universeId), "%" + query + "%"
                }
        );

        while (c.moveToNext()) {
            list.add(readNovel(c));
        }

        c.close();
        sortNovels(list);
        return list;
    }

    private Novel readNovel(Cursor c) {
        Novel n = new Novel();

        n.id = c.getLong(0);
        n.title = c.getString(1);
        n.description = c.getString(2);
        n.status = c.getString(3);
        n.genre = c.getString(4);
        n.language = c.getString(5);
        n.created = c.getString(6);
        n.updated = c.getString(7);

        return n;
    }

    private void sortNovels(List<Novel> list) {
        Comparator<Novel> comparator;

        switch (sortMode) {
            case "Recently added":
                comparator = (a, b) ->
                        safe(b.created).compareTo(safe(a.created));
                break;

            case "Name A-Z":
                comparator = (a, b) ->
                        safe(a.title).compareToIgnoreCase(safe(b.title));
                break;

            case "Name Z-A":
                comparator = (a, b) ->
                        safe(b.title).compareToIgnoreCase(safe(a.title));
                break;

            default:
                comparator = (a, b) ->
                        safe(b.updated).compareTo(safe(a.updated));
                break;
        }

        Collections.sort(list, comparator);
    }

    private void addSectionTitle(String value) {
        TextView heading = text(value, 17, PALE, true);

        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(31);
        p.bottomMargin = dp(15);

        pageContent.addView(heading, p);
    }

    private void addNovelGrid(List<Novel> novels) {
        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(2);
        grid.setUseDefaultMargins(false);

        for (Novel novel : novels) {
            View card = createNovelCard(novel);

            GridLayout.LayoutParams p =
                    new GridLayout.LayoutParams();

            p.width = 0;
            p.height = dp(205);
            p.columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED, 1f
            );
            p.setMargins(dp(4), dp(4), dp(4), dp(9));

            grid.addView(card, p);
        }

        pageContent.addView(grid, params(-1, -2));
    }

    private View createNovelCard(Novel novel) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(10));
        card.setBackground(background(CARD, 15));
        card.setElevation(dp(3));

        ImageView cover = new ImageView(activity);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(background(
                Color.rgb(21, 43, 76), 10
        ));

        LinearLayout.LayoutParams coverParams =
                params(-1, dp(88));

        card.addView(cover, coverParams);

        String coverPath = getCoverPath(novel.id);

        if (coverPath != null && new File(coverPath).exists()) {
            cover.setImageURI(Uri.fromFile(new File(coverPath)));
        } else {
            cover.setImageDrawable(null);
            cover.setBackground(background(
                    Color.rgb(21, 43, 76), 10
            ));
            cover.setScaleType(ImageView.ScaleType.CENTER);
            cover.setImageResource(android.R.drawable.ic_menu_gallery);
            cover.setColorFilter(GOLD);
        }

        TextView title = text(novel.title, 15, PALE, true);
        title.setMaxLines(2);

        LinearLayout.LayoutParams titleParams = params(-1, -2);
        titleParams.topMargin = dp(9);
        card.addView(title, titleParams);

        TextView description = text(
                emptyFallback(novel.description, "No description"),
                11, MUTED, false
        );
        description.setMaxLines(2);

        LinearLayout.LayoutParams descParams = params(-1, -2);
        descParams.topMargin = dp(4);
        card.addView(description, descParams);

        TextView metadata = text(
                joinMetadata(novel.status, novel.genre),
                10, GOLD, false
        );

        LinearLayout.LayoutParams metaParams = params(-1, -2);
        metaParams.topMargin = dp(5);
        card.addView(metadata, metaParams);

        card.setOnClickListener(v -> {
    recordRecent(novel.id);

    if (activity instanceof com.novelarchive.app.MainActivity) {
        ((com.novelarchive.app.MainActivity) activity)
                .openNovel(novel.id);
    }
});

        card.setOnLongClickListener(v -> {
            showNovelActions(novel);
            return true;
        });

        return card;
    }

    private void recordRecent(long novelId) {
        ContentValues values = new ContentValues();
        values.put("entity_type", "novel");
        values.put("entity_id", novelId);
        values.put("opened_at", System.currentTimeMillis());

        database.insertWithOnConflict(
                "recent_items",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    private void showNovelDialog(Novel novel) {
    showNovelDialog(novel, -1);
    }
    private void showNovelDialog(Novel novel, long initialUniverseId) {
        boolean editing = novel != null;

        pendingCoverUri = null;
        removeCover = false;
        existingCoverPath = editing ? getCoverPath(novel.id) : null;

        ScrollView formScroll = new ScrollView(activity);

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(12));

        formScroll.addView(form);

        TextView coverLabel = text(
                "NOVEL COVER", 11, GOLD, true
        );

        LinearLayout.LayoutParams labelParams = params(-1, -2);
        labelParams.bottomMargin = dp(10);
        form.addView(coverLabel, labelParams);

        coverPreview = new ImageView(activity);
        coverPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        coverPreview.setBackground(background(
                Color.rgb(21, 43, 76), 12
        ));

        LinearLayout.LayoutParams previewParams =
                params(-1, dp(155));

        form.addView(coverPreview, previewParams);
        displayCurrentCover();

        Button chooseCover = button("CHOOSE COVER IMAGE", true);
        LinearLayout.LayoutParams chooseParams = params(-1, dp(44));
        chooseParams.topMargin = dp(12);
        form.addView(chooseCover, chooseParams);

        chooseCover.setOnClickListener(v -> openCoverPicker());

        Button removeCoverButton = button("REMOVE COVER", false);
        LinearLayout.LayoutParams removeParams = params(-1, dp(42));
        removeParams.topMargin = dp(7);
        form.addView(removeCoverButton, removeParams);

        removeCoverButton.setOnClickListener(v -> {
            pendingCoverUri = null;
            removeCover = true;
            existingCoverPath = null;
            showDefaultCoverPreview();
        });

        EditText title = formInput("Novel title");
        EditText description = formInput("Description");
        EditText status = formInput("Status (Draft, Ongoing, Complete)");
        EditText genre = formInput("Genre");
        EditText language = formInput("Language");

        if (editing) {
            title.setText(novel.title);
            description.setText(novel.description);
            status.setText(novel.status);
            genre.setText(novel.genre);
            language.setText(novel.language);
        }

        form.addView(title);
        form.addView(description);
        form.addView(status);
        form.addView(genre);
        form.addView(language);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? "Edit Novel" : "Create Novel")
                .setView(formScroll)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton(
                        editing ? "SAVE CHANGES" : "CREATE",
                        null
                )
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String name = title.getText().toString().trim();

                        if (name.isEmpty()) {
                            title.setError("Enter a novel title");
                            return;
                        }

                        ContentValues values = new ContentValues();

                        values.put("title", name);
                        values.put("description",
                                description.getText().toString().trim());
                        values.put("status",
                                status.getText().toString().trim());
                        values.put("genre",
                                genre.getText().toString().trim());
                        values.put("language",
                                language.getText().toString().trim());
                        values.put("updated_at",
                                String.valueOf(System.currentTimeMillis()));

                        long novelId;

                        if (editing) {
                            database.update(
                                    "novels",
                                    values,
                                    "id = ?",
                                    new String[]{String.valueOf(novel.id)}
                            );

                            novelId = novel.id;
                        } else {
                            values.put(
                                    "created_at",
                                    String.valueOf(System.currentTimeMillis())
                            );
                            values.put("is_deleted", 0);

                            novelId = database.insert(
                                    "novels", null, values
                            );
                        }

                        if (novelId != -1) {
    if (removeCover) {
        removeCoverAssociation(novelId);
    } else if (pendingCoverUri != null) {
        saveCover(novelId, pendingCoverUri);
    }

    if (!editing && initialUniverseId > 0) {
        setUniverseLink(novelId, initialUniverseId, true);
    }
}
                        dialog.dismiss();
                        loadContent();
                    });
        });

        dialog.show();
    }

    private void openCoverPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);

            activity.startActivityForResult(
                    intent,
                    REQUEST_COVER_IMAGE
            );
        } catch (Exception e) {
            Toast.makeText(
                    activity,
                    "Unable to open image picker.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // MainActivity must forward the result to this method.
    public void onImagePicked(Uri uri) {
        if (uri == null) return;

        pendingCoverUri = uri;
        removeCover = false;

        if (coverPreview != null) {
            coverPreview.setImageURI(uri);
            coverPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            coverPreview.setColorFilter(null);
        }
    }
    public void createNovelForUniverse(long universeId) {
    showNovelDialog(null, universeId);
}

public void openNovel(long novelId) {
    Cursor c = database.rawQuery(
            "SELECT id, title, description, status, genre, language, " +
            "created_at, updated_at FROM novels " +
            "WHERE id = ? AND is_deleted = 0 LIMIT 1",
            new String[]{String.valueOf(novelId)}
    );

    try {
        if (c.moveToFirst()) {
            Novel novel = readNovel(c);
            recordRecent(novelId);
            showNovelDialog(novel);
        }
    } finally {
        c.close();
    }
}

    private void displayCurrentCover() {
        if (pendingCoverUri != null) {
            coverPreview.setImageURI(pendingCoverUri);
            coverPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            return;
        }

        if (existingCoverPath != null &&
                new File(existingCoverPath).exists()) {

            coverPreview.setImageURI(
                    Uri.fromFile(new File(existingCoverPath))
            );
            coverPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        } else {
            showDefaultCoverPreview();
        }
    }

    private void showDefaultCoverPreview() {
        if (coverPreview == null) return;

        coverPreview.setImageResource(
                android.R.drawable.ic_menu_gallery
        );
        coverPreview.setColorFilter(GOLD);
        coverPreview.setScaleType(ImageView.ScaleType.CENTER);
    }

    private String copyCoverToInternalStorage(
            Uri uri, long novelId
    ) {
        InputStream input = null;
        FileOutputStream output = null;

        try {
            File directory = new File(
                    activity.getFilesDir(),
                    "novel_covers"
            );

            if (!directory.exists() && !directory.mkdirs()) {
                return null;
            }

            File destination = new File(
                    directory,
                    "novel_" + novelId + "_" +
                            System.currentTimeMillis() + ".jpg"
            );

            input = activity.getContentResolver()
                    .openInputStream(uri);

            if (input == null) return null;

            output = new FileOutputStream(destination);

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();
            return destination.getAbsolutePath();

        } catch (Exception e) {
            Toast.makeText(
                    activity,
                    "Could not save cover image.",
                    Toast.LENGTH_SHORT
            ).show();
            return null;

        } finally {
            try {
                if (input != null) input.close();
            } catch (Exception ignored) {}

            try {
                if (output != null) output.close();
            } catch (Exception ignored) {}
        }
    }

    private void saveCover(long novelId, Uri uri) {
        String path = copyCoverToInternalStorage(uri, novelId);

        if (path == null) return;

        // Remove only the old association. The old attachment
        // record and file are retained to avoid deleting shared data.
        removeCoverAssociation(novelId);

        File file = new File(path);

        ContentValues attachment = new ContentValues();
        attachment.put("file_name", file.getName());
        attachment.put("relative_path", path);
        attachment.put("mime_type", "image/jpeg");
        attachment.put("file_size", file.length());
        attachment.putNull("checksum");
        attachment.put("attachment_type", "image");

        long attachmentId = database.insert(
                "attachments", null, attachment
        );

        if (attachmentId == -1) return;

        ContentValues link = new ContentValues();
        link.put("attachment_id", attachmentId);
        link.put("entity_type", "novel");
        link.put("entity_id", novelId);
        link.put("purpose", "cover");

        database.insert("attachment_links", null, link);
    }

    private void removeCoverAssociation(long novelId) {
        database.delete(
                "attachment_links",
                "entity_type = ? AND entity_id = ? AND purpose = ?",
                new String[]{
                        "novel",
                        String.valueOf(novelId),
                        "cover"
                }
        );
    }

    private String getCoverPath(long novelId) {
        Cursor c = database.rawQuery(
                "SELECT a.relative_path " +
                "FROM attachment_links l " +
                "INNER JOIN attachments a " +
                "ON a.id = l.attachment_id " +
                "WHERE l.entity_type = 'novel' " +
                "AND l.entity_id = ? AND l.purpose = 'cover' " +
                "ORDER BY l.id DESC LIMIT 1",
                new String[]{String.valueOf(novelId)}
        );

        String path = null;

        if (c.moveToFirst()) {
            path = c.getString(0);
        }

        c.close();
        return path;
    }

    private void showNovelActions(Novel novel) {
        String[] actions = {
                "Edit novel",
                "Manage universe associations",
                "Delete novel"
        };

        new AlertDialog.Builder(activity)
                .setTitle(novel.title)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        showNovelDialog(novel);
                    } else if (which == 1) {
                        showUniverseAssociations(novel);
                    } else {
                        confirmDelete(novel);
                    }
                })
                .show();
    }

    private void showUniverseAssociations(Novel novel) {
        List<Universe> universes = getUniverses();

        String[] names = new String[universes.size()];
        boolean[] checked = new boolean[universes.size()];

        for (int i = 0; i < universes.size(); i++) {
            names[i] = universes.get(i).name;
            checked[i] = hasUniverseLink(
                    novel.id, universes.get(i).id
            );
        }

        new AlertDialog.Builder(activity)
                .setTitle("Link to universes")
                .setMultiChoiceItems(
                        names,
                        checked,
                        (dialog, which, isChecked) ->
                                checked[which] = isChecked
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", (dialog, which) -> {
                    for (int i = 0; i < universes.size(); i++) {
                        setUniverseLink(
                                novel.id,
                                universes.get(i).id,
                                checked[i]
                        );
                    }

                    loadContent();
                })
                .show();
    }

    private boolean hasUniverseLink(
            long novelId, long universeId
    ) {
        Cursor c = database.rawQuery(
                "SELECT id FROM entity_links WHERE " +
                "((source_type='novel' AND source_id=? " +
                "AND target_type='universe' AND target_id=?) " +
                "OR (source_type='universe' AND source_id=? " +
                "AND target_type='novel' AND target_id=?))",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(universeId),
                        String.valueOf(universeId),
                        String.valueOf(novelId)
                }
        );

        boolean found = c.moveToFirst();
        c.close();

        return found;
    }

    private void setUniverseLink(
            long novelId, long universeId, boolean linked
    ) {
        if (linked) {
            if (hasUniverseLink(novelId, universeId)) return;

            ContentValues values = new ContentValues();
            values.put("source_type", "novel");
            values.put("source_id", novelId);
            values.put("target_type", "universe");
            values.put("target_id", universeId);
            values.put("link_label", "belongs_to");
            values.put(
                    "created_at_link",
                    String.valueOf(System.currentTimeMillis())
            );

            database.insert("entity_links", null, values);

        } else {
            database.delete(
                    "entity_links",
                    "((source_type='novel' AND source_id=? " +
                    "AND target_type='universe' AND target_id=?) " +
                    "OR (source_type='universe' AND source_id=? " +
                    "AND target_type='novel' AND target_id=?))",
                    new String[]{
                            String.valueOf(novelId),
                            String.valueOf(universeId),
                            String.valueOf(universeId),
                            String.valueOf(novelId)
                    }
            );
        }
    }

    private void confirmDelete(Novel novel) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete novel?")
                .setMessage(
                        "This will hide the novel from your library. " +
                        "Its other linked records will not be deleted."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (dialog, which) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);
                    values.put(
                            "updated_at",
                            String.valueOf(System.currentTimeMillis())
                    );

                    database.update(
                            "novels",
                            values,
                            "id = ?",
                            new String[]{String.valueOf(novel.id)}
                    );

                    loadContent();
                })
                .show();
    }

    private EditText formInput(String hint) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(14);
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setSingleLine(false);
        input.setPadding(dp(10), dp(7), dp(10), dp(7));
        input.setBackground(background(CARD, 9));

        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(12);
        input.setLayoutParams(p);

        return input;
    }

    private void addEmptyMessage(String message) {
        TextView empty = text(message, 12, MUTED, false);
        empty.setPadding(dp(5), dp(10), dp(5), dp(10));
        pageContent.addView(empty);
    }

    private TextView text(
            String value, int size, int color, boolean bold
    ) {
        TextView view = new TextView(activity);
        view.setText(value == null ? "" : value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private Button button(String label, boolean primary) {
        Button button = new Button(activity);
        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(primary ? BG : GOLD);
        button.setBackground(background(
                primary ? GOLD : CARD, 12
        ));

        return button;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private LinearLayout.LayoutParams params(
            int width, int height
    ) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(float value) {
        return (int) (value *
                activity.getResources().getDisplayMetrics().density);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String emptyFallback(
            String value, String fallback
    ) {
        return value == null || value.trim().isEmpty()
                ? fallback : value;
    }

    private String joinMetadata(String status, String genre) {
        String a = safe(status).trim();
        String b = safe(genre).trim();

        if (a.isEmpty()) return b;
        if (b.isEmpty()) return a;

        return a + "  •  " + b;
    }

    private static class Novel {
        long id;
        String title;
        String description;
        String status;
        String genre;
        String language;
        String created;
        String updated;
    }

    private static class Universe {
        long id;
        String name;
    }
}
