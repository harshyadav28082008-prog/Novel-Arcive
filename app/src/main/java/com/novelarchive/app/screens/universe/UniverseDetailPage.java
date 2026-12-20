
package com.novelarchive.app.screens.universe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.MainActivity;
import com.novelarchive.app.database.DatabaseManager;
import com.novelarchive.app.utils.AppColors;
import com.novelarchive.app.utils.UiHelper;

import java.io.File;

public class UniverseDetailPage {

    private final Activity activity;
    private final SQLiteDatabase db;
    private final long universeId;

    private LinearLayout content;
    private String universeName = "";
    private String description = "";

    public UniverseDetailPage(Activity activity, long universeId) {
        this.activity = activity;
        this.universeId = universeId;
        db = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createView() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(AppColors.NAVY);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(36), dp(22), dp(35));

        scroll.addView(content);

        loadUniverse();
        buildHeader();
        buildActions();
        buildNovelSection();

        return scroll;
    }

    private void loadUniverse() {
        Cursor c = db.query(
                "universes",
                new String[]{"name", "description"},
                "id = ? AND is_deleted = 0",
                new String[]{String.valueOf(universeId)},
                null, null, null
        );

        try {
            if (c.moveToFirst()) {
                universeName = safe(c.getString(0));
                description = safe(c.getString(1));
            }
        } finally {
            c.close();
        }
    }

    private void buildHeader() {
        TextView back = text("‹  ALL UNIVERSES", 12, AppColors.GOLD, true);
        back.setPadding(0, 0, 0, dp(20));
        back.setOnClickListener(v ->
                ((MainActivity) activity).showUniversePage()
        );
        content.addView(back);

        TextView eyebrow = text(
                "UNIVERSE DOSSIER", 10, AppColors.GOLD, true
        );
        content.addView(eyebrow);

        TextView title = text(
                universeName, 30, AppColors.PALE_GOLD, true
        );
        LinearLayout.LayoutParams tp = params(-1, -2);
        tp.topMargin = dp(8);
        content.addView(title, tp);

        if (!description.trim().isEmpty()) {
            TextView desc = text(description, 13, AppColors.MUTED, false);
            LinearLayout.LayoutParams dp = params(-1, -2);
            dp.topMargin = dp(9);
            content.addView(desc, dp);
        }
    }

    private void buildActions() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams rp = params(-1, -2);
        rp.topMargin = dp(25);
        content.addView(row, rp);

        Button addExisting = actionButton(
                "+  ADD EXISTING NOVEL", true
        );
        row.addView(addExisting, params(-1, dp(48)));

        Button create = actionButton(
                "+  CREATE NEW NOVEL", false
        );

        LinearLayout.LayoutParams cp = params(-1, dp(46));
        cp.topMargin = dp(9);
        row.addView(create, cp);

        addExisting.setOnClickListener(v -> showExistingNovels());
        create.setOnClickListener(v ->
                ((MainActivity) activity).createNovelForUniverse(universeId)
        );
    }

    private void buildNovelSection() {
        TextView heading = text(
                "NOVELS IN THIS UNIVERSE", 16,
                AppColors.PALE_GOLD, true
        );

        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(32);
        hp.bottomMargin = dp(14);
        content.addView(heading, hp);

        Cursor c = db.rawQuery(
                "SELECT DISTINCT n.id, n.title, n.description, n.status, n.genre " +
                "FROM novels n INNER JOIN entity_links l ON " +
                "((l.source_type='novel' AND l.source_id=n.id " +
                "AND l.target_type='universe' AND l.target_id=?) " +
                "OR (l.source_type='universe' AND l.source_id=? " +
                "AND l.target_type='novel' AND l.target_id=n.id)) " +
                "WHERE n.is_deleted=0 ORDER BY n.title COLLATE NOCASE",
                new String[]{
                        String.valueOf(universeId),
                        String.valueOf(universeId)
                }
        );

        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(2);

        int count = 0;

        try {
            while (c.moveToNext()) {
                count++;

                long id = c.getLong(0);
                String title = safe(c.getString(1));
                String novelDescription = safe(c.getString(2));
                String status = safe(c.getString(3));
                String genre = safe(c.getString(4));

                grid.addView(
                        createNovelCard(
                                id, title, novelDescription, status, genre
                        ),
                        gridParams()
                );
            }
        } finally {
            c.close();
        }

        if (count == 0) {
            TextView empty = text(
                    "No novels are linked to this universe yet.",
                    12, AppColors.MUTED, false
            );
            empty.setPadding(0, dp(12), 0, dp(20));
            content.addView(empty);
        } else {
            content.addView(grid, params(-1, -2));
        }
    }

    private View createNovelCard(
            long id,
            String title,
            String description,
            String status,
            String genre
    ) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(11), dp(11), dp(11), dp(11));
        card.setBackground(rounded(
                0xFF0D203F, 0xFF2E4363, 15
        ));
        card.setElevation(dp(3));

        ImageView cover = new ImageView(activity);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(rounded(0xFF152B4C, 10, 0));

        String path = getCoverPath(id);
        if (path != null && new File(path).exists()) {
            cover.setImageURI(Uri.fromFile(new File(path)));
        } else {
            cover.setImageResource(android.R.drawable.ic_menu_gallery);
            cover.setColorFilter(AppColors.GOLD);
            cover.setScaleType(ImageView.ScaleType.CENTER);
        }

        card.addView(cover, params(-1, dp(90)));

        TextView name = text(title, 14, AppColors.PALE_GOLD, true);
        LinearLayout.LayoutParams np = params(-1, -2);
        np.topMargin = dp(9);
        card.addView(name, np);

        if (!description.trim().isEmpty()) {
            TextView desc = text(description, 10, AppColors.MUTED, false);
            desc.setMaxLines(2);
            LinearLayout.LayoutParams dp = params(-1, -2);
            dp.topMargin = dp(4);
            card.addView(desc, dp);
        }

        String metadata = status;
        if (!genre.isEmpty()) {
            metadata = metadata.isEmpty() ? genre : metadata + " • " + genre;
        }

        TextView meta = text(metadata, 10, AppColors.GOLD, false);
        LinearLayout.LayoutParams mp = params(-1, -2);
        mp.topMargin = dp(5);
        card.addView(meta, mp);

        TextView remove = text(
                "REMOVE FROM UNIVERSE", 9, AppColors.MUTED, true
        );
        remove.setGravity(Gravity.END);
        LinearLayout.LayoutParams removeParams = params(-1, -2);
        removeParams.topMargin = dp(12);
        card.addView(remove, removeParams);

        card.setOnClickListener(v ->
                ((MainActivity) activity).openNovel(id)
        );

        remove.setOnClickListener(v -> confirmRemoveNovel(id, title));

        return card;
    }

    private void showExistingNovels() {
        Cursor c = db.rawQuery(
                "SELECT id, title FROM novels WHERE is_deleted=0 " +
                "ORDER BY title COLLATE NOCASE",
                null
        );

        java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
        java.util.ArrayList<String> names = new java.util.ArrayList<>();

        try {
            while (c.moveToNext()) {
                long id = c.getLong(0);

                if (!hasLink(id)) {
                    ids.add(id);
                    names.add(c.getString(1));
                }
            }
        } finally {
            c.close();
        }

        if (names.isEmpty()) {
            message("There are no unlinked novels available.");
            return;
        }

        String[] choices = names.toArray(new String[0]);
        boolean[] checked = new boolean[choices.length];

        new AlertDialog.Builder(activity)
                .setTitle("Add Existing Novels")
                .setMultiChoiceItems(
                        choices, checked,
                        (dialog, which, selected) ->
                                checked[which] = selected
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("ADD SELECTED", (dialog, which) -> {
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            addLink(ids.get(i));
                        }
                    }
                    refreshPage();
                    message("Selected novels added.");
                })
                .show();
    }

    private boolean hasLink(long novelId) {
        Cursor c = db.rawQuery(
                "SELECT id FROM entity_links WHERE " +
                "((source_type='novel' AND source_id=? " +
                "AND target_type='universe' AND target_id=?) " +
                "OR (source_type='universe' AND source_id=? " +
                "AND target_type='novel' AND target_id=?)) LIMIT 1",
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

    private void addLink(long novelId) {
        if (hasLink(novelId)) return;

        ContentValues values = new ContentValues();
        values.put("source_type", "novel");
        values.put("source_id", novelId);
        values.put("target_type", "universe");
        values.put("target_id", universeId);
        values.put("link_label", "belongs_to");
        values.put("created_at_link", String.valueOf(System.currentTimeMillis()));

        db.insertWithOnConflict(
                "entity_links", null, values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    private void confirmRemoveNovel(long novelId, String title) {
        new AlertDialog.Builder(activity)
                .setTitle("Remove Novel?")
                .setMessage(
                        "\"" + title + "\" will be unlinked from this universe. " +
                        "The novel itself will remain in your library."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("REMOVE", (dialog, which) -> {
                    db.delete(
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
                    refreshPage();
                })
                .show();
    }

    private String getCoverPath(long novelId) {
        Cursor c = db.rawQuery(
                "SELECT a.relative_path FROM attachment_links l " +
                "INNER JOIN attachments a ON a.id=l.attachment_id " +
                "WHERE l.entity_type='novel' AND l.entity_id=? " +
                "AND l.purpose='cover' ORDER BY l.id DESC LIMIT 1",
                new String[]{String.valueOf(novelId)}
        );

        String path = null;
        if (c.moveToFirst()) path = c.getString(0);
        c.close();
        return path;
    }

    private void refreshPage() {
        View view = createView();
        ((MainActivity) activity).showUniverseDetail(universeId);
    }

    private Button actionButton(String label, boolean primary) {
        Button b = new Button(activity);
        b.setText(label);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? AppColors.NAVY : AppColors.GOLD);
        b.setBackground(rounded(
                primary ? AppColors.GOLD : 0xFF102747,
                primary ? AppColors.PALE_GOLD : 0xFF405879,
                13
        ));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = UiHelper.text(activity, value, size, color, bold);
        t.setIncludeFontPadding(true);
        return t;
    }

    private GradientDrawable rounded(int color, int stroke, int radius) {
        return UiHelper.roundedBackground(
                color, stroke, dp(radius), dp(1)
        );
    }

    private GridLayout.LayoutParams gridParams() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = dp(220);
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(9));
        return p;
    }

    private LinearLayout.LayoutParams params(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private int dp(float value) {
        return UiHelper.dp(activity, value);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void message(String value) {
        Toast.makeText(activity, value, Toast.LENGTH_SHORT).show();
    }
}
