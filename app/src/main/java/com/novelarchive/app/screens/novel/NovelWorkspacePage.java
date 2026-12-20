
package com.novelarchive.app.screens.novel;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.AlignmentSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.database.DatabaseManager;

import java.util.ArrayList;
import java.util.List;

public class NovelWorkspacePage {

    private final Activity activity;
    private final SQLiteDatabase db;
    private final long novelId;

    private final int BG = Color.rgb(7, 21, 47);
    private final int CARD = Color.rgb(13, 32, 63);
    private final int GOLD = Color.rgb(214, 166, 75);
    private final int PALE = Color.rgb(239, 215, 159);
    private final int MUTED = Color.rgb(166, 180, 202);
    private final int WHITE = Color.WHITE;

    private LinearLayout root;
    private LinearLayout navigation;
    private LinearLayout content;
    private TextView novelTitle;
    private String currentSection = "Overview";

    private final String[] sections = {
            "Overview",
            "Manuscript",
            "Characters",
            "Locations",
            "Notes"
    };

    public NovelWorkspacePage(Activity activity, long novelId) {
        this.activity = activity;
        this.novelId = novelId;
        db = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createView() {
        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        buildTopBar();

        int screenWidth = activity.getResources()
                .getDisplayMetrics().widthPixels;

        float density = activity.getResources()
                .getDisplayMetrics().density;

        boolean tablet = screenWidth / density >= 700;

        if (tablet) {
            buildTabletLayout();
        } else {
            buildPhoneLayout();
        }

        showSection("Overview");

        return root;
    }

    private void buildTopBar() {
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(15), dp(10), dp(15), dp(10));
        top.setBackgroundColor(CARD);

        TextView back = text("‹", 32, GOLD, true);
        back.setGravity(Gravity.CENTER);
        top.addView(back, new LinearLayout.LayoutParams(dp(42), dp(48)));

        back.setOnClickListener(v -> {
            if (activity instanceof com.novelarchive.app.MainActivity) {
                ((com.novelarchive.app.MainActivity) activity)
                        .closeNovelWorkspace();
            }
        });

        LinearLayout titleBox = new LinearLayout(activity);
        titleBox.setOrientation(LinearLayout.VERTICAL);

        TextView eyebrow = text("NOVEL WORKSPACE", 9, GOLD, true);
        TextView title = text(getNovelTitle(), 17, PALE, true);
        title.setMaxLines(1);

        titleBox.addView(eyebrow);
        titleBox.addView(title);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(0, -2, 1f);
        top.addView(titleBox, titleParams);

        root.addView(top, new LinearLayout.LayoutParams(-1, dp(66)));
    }

    private void buildTabletLayout() {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.HORIZONTAL);

        navigation = new LinearLayout(activity);
        navigation.setOrientation(LinearLayout.VERTICAL);
        navigation.setPadding(dp(10), dp(18), dp(10), dp(12));
        navigation.setBackgroundColor(Color.rgb(9, 25, 50));

        body.addView(navigation,
                new LinearLayout.LayoutParams(dp(205), -1));

        FrameLayout contentFrame = new FrameLayout(activity);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(24), dp(22), dp(35));

        scroll.addView(content);
        contentFrame.addView(scroll);

        body.addView(contentFrame,
                new LinearLayout.LayoutParams(0, -1, 1f));

        root.addView(body,
                new LinearLayout.LayoutParams(-1, 0, 1f));

        buildNavigationItems();
    }

    private void buildPhoneLayout() {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);

        navigation = new LinearLayout(activity);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setPadding(dp(8), dp(6), dp(8), dp(6));
        navigation.setBackgroundColor(Color.rgb(9, 25, 50));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(22), dp(18), dp(35));

        scroll.addView(content);

        body.addView(navigation,
                new LinearLayout.LayoutParams(-1, -2));

        body.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1f));

        root.addView(body,
                new LinearLayout.LayoutParams(-1, 0, 1f));

        buildNavigationItems();
    }

    private void buildNavigationItems() {
        navigation.removeAllViews();

        for (String section : sections) {
            TextView item = text(
                    section,
                    12,
                    section.equals(currentSection) ? GOLD : MUTED,
                    section.equals(currentSection)
            );

            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(12), dp(12), dp(12), dp(12));
            item.setBackground(background(
                    section.equals(currentSection)
                            ? Color.rgb(31, 48, 75)
                            : Color.TRANSPARENT,
                    10
            ));

            item.setOnClickListener(v -> showSection(section));

            if (navigation.getOrientation() == LinearLayout.VERTICAL) {
                LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = dp(6);
                navigation.addView(item, p);
            } else {
                navigation.addView(item,
                        new LinearLayout.LayoutParams(-2, -2));
            }
        }
    }

    private void showSection(String section) {
    currentSection = section;

    if (content == null) return;

    content.removeAllViews();
    buildNavigationItems();

    if ("Overview".equals(section)) {
        showOverview();

    } else if ("Manuscript".equals(section)) {
        showManuscript();

    } else if (
        "Characters".equals(section) ||
        "Locations".equals(section)
) {
    NovelWorkspaceRecords records =
            new NovelWorkspaceRecords(activity, novelId);

    content.addView(
            records.createSection(section),
            new LinearLayout.LayoutParams(-1, -2)
    );

} else if ("Notes".equals(section)) {

    NovelWorkspaceNotes notes =
            new NovelWorkspaceNotes(activity, novelId);

    content.addView(
            notes.createSection(),
            new LinearLayout.LayoutParams(-1, -1)
    );
}
}

    // ---------------------------------------------------------
    // OVERVIEW
    // ---------------------------------------------------------

    private void showOverview() {
        addText("OVERVIEW", 11, GOLD, true);
        addText(getNovelTitle(), 29, PALE, true);

        String description = getNovelDescription();

        addText(
                description.isEmpty()
                        ? "No description has been added yet."
                        : description,
                14,
                MUTED,
                false
        );

        addGap(22);

        addText("MANUSCRIPT SUMMARY", 12, GOLD, true);

        int volumes = countLinked("novel", novelId, "volume");
        int chapters = countAllChapters();
        int words = countAllWords();

        LinearLayout stats = new LinearLayout(activity);
        stats.setOrientation(LinearLayout.HORIZONTAL);

        addStatCard(stats, "Volumes", String.valueOf(volumes));
        addStatCard(stats, "Chapters", String.valueOf(chapters));
        addStatCard(stats, "Words", String.valueOf(words));

        content.addView(stats);

        addGap(25);

        addText("MANUSCRIPT", 12, GOLD, true);

        Button open = button("OPEN MANUSCRIPT", true);
        content.addView(open, params(-1, 48));
        open.setOnClickListener(v -> showSection("Manuscript"));

        addGap(18);

        addText("NOVEL DETAILS", 12, GOLD, true);

        addDetail("Status", getNovelField("status"));
        addDetail("Genre", getNovelField("genre"));
        addDetail("Language", getNovelField("language"));
    }

    private void addStatCard(
            LinearLayout parent, String label, String value
    ) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(14), dp(10), dp(14));
        card.setBackground(background(CARD, 12));

        TextView number = text(value, 21, PALE, true);
        TextView caption = text(label, 10, MUTED, false);

        card.addView(number);
        card.addView(caption);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(3), dp(5), dp(3), dp(5));

        parent.addView(card, p);
    }

    private void addDetail(String label, String value) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(13), dp(12), dp(13));
        row.setBackground(background(CARD, 10));

        TextView left = text(label, 12, MUTED, false);
        TextView right = text(
                value.isEmpty() ? "Not specified" : value,
                12,
                PALE,
                true
        );

        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(right);

        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(7);
        content.addView(row, p);
    }

    // ---------------------------------------------------------
    // MANUSCRIPT
    // ---------------------------------------------------------

    private void showManuscript() {
        addText("MANUSCRIPT", 11, GOLD, true);
        addText("Volumes & Chapters", 27, PALE, true);
        addText(
                "Organise your manuscript into volumes and chapters.",
                13, MUTED, false
        );

        addGap(16);

        Button createVolume = button("+ CREATE VOLUME", true);
        content.addView(createVolume, params(-1, 48));
        createVolume.setOnClickListener(v -> showVolumeDialog(null));

        addGap(15);

        List<VolumeItem> volumes = getVolumes();

        if (volumes.isEmpty()) {
            addText(
                    "No volumes yet. Create your first volume to begin.",
                    13, MUTED, false
            );
            return;
        }

        for (VolumeItem volume : volumes) {
            addVolumeCard(volume);
        }
    }

    private void addVolumeCard(VolumeItem volume) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(background(CARD, 13));

        TextView heading = text(
                volume.title,
                17, PALE, true
        );

        card.addView(heading);

        String description = volume.description;
        if (!description.isEmpty()) {
            TextView desc = text(description, 12, MUTED, false);
            LinearLayout.LayoutParams p = params(-1, -2);
            p.topMargin = dp(5);
            card.addView(desc, p);
        }

        int chapterCount = getChapters(volume.id).size();

        TextView count = text(
                chapterCount + " chapters",
                11, GOLD, false
        );

        LinearLayout.LayoutParams countParams = params(-1, -2);
        countParams.topMargin = dp(8);
        card.addView(count, countParams);

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        TextView addChapter = actionText("+ CHAPTER");
        TextView edit = actionText("EDIT");
        TextView delete = actionText("DELETE");

        actions.addView(addChapter);
        actions.addView(edit);
        actions.addView(delete);

        LinearLayout.LayoutParams actionParams = params(-1, -2);
        actionParams.topMargin = dp(9);
        card.addView(actions, actionParams);

        addChapter.setOnClickListener(
                v -> showChapterEditor(volume, null)
        );

        edit.setOnClickListener(
                v -> showVolumeDialog(volume)
        );

        delete.setOnClickListener(
                v -> confirmDeleteVolume(volume)
        );

        List<ChapterItem> chapters = getChapters(volume.id);

        for (ChapterItem chapter : chapters) {
            addChapterRow(card, volume, chapter);
        }

        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(12);
        content.addView(card, p);
    }

    private void addChapterRow(
            LinearLayout parent,
            VolumeItem volume,
            ChapterItem chapter
    ) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(11), dp(10), dp(11), dp(10));
        row.setBackground(background(
                Color.rgb(18, 40, 72), 9
        ));

        LinearLayout.LayoutParams rowParams = params(-1, -2);
        rowParams.topMargin = dp(8);
        parent.addView(row, rowParams);

        TextView title = text(
                chapter.title,
                14, PALE, true
        );
        row.addView(title);

        TextView meta = text(
                chapter.wordCount + " words  •  " +
                        empty(chapter.status, "Draft"),
                10, MUTED, false
        );

        LinearLayout.LayoutParams metaParams = params(-1, -2);
        metaParams.topMargin = dp(4);
        row.addView(meta, metaParams);

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.END);

        TextView edit = actionText("EDIT");
        TextView delete = actionText("DELETE");

        actions.addView(edit);
        actions.addView(delete);

        LinearLayout.LayoutParams actionParams = params(-1, -2);
        actionParams.topMargin = dp(5);
        row.addView(actions, actionParams);

        title.setOnClickListener(
                v -> showChapterEditor(volume, chapter)
        );

        edit.setOnClickListener(
                v -> showChapterEditor(volume, chapter)
        );

        delete.setOnClickListener(
                v -> confirmDeleteChapter(chapter)
        );
    }

    // ---------------------------------------------------------
    // VOLUME CRUD
    // ---------------------------------------------------------

    private void showVolumeDialog(VolumeItem existing) {
        boolean editing = existing != null;

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(5));

        EditText title = input("Volume title");
        EditText description = input("Description");
        EditText number = input("Volume number");

        number.setInputType(InputType.TYPE_CLASS_NUMBER);

        if (editing) {
            title.setText(existing.title);
            description.setText(existing.description);
            number.setText(String.valueOf(existing.number));
        }

        form.addView(title);
        form.addView(description);
        form.addView(number);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? "Edit Volume" : "Create Volume")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {
                            String name = title.getText().toString().trim();

                            if (name.isEmpty()) {
                                title.setError("Enter a volume title");
                                return;
                            }

                            ContentValues values = new ContentValues();
                            values.put("title", name);
                            values.put("description",
                                    description.getText().toString().trim());
                            values.put("volume_number",
                                    parseNumber(number.getText().toString()));

                            values.put("updated_at", now());

                            long volumeId;

                            if (editing) {
                                db.update("volumes", values,
                                        "id = ?",
                                        new String[]{String.valueOf(existing.id)});
                                volumeId = existing.id;
                            } else {
                                values.put("is_deleted", 0);
                                values.put("created_at", now());

                                volumeId = db.insert("volumes", null, values);
                            }

                            if (volumeId != -1 && !editing) {
                                addLink(
                                        "novel", novelId,
                                        "volume", volumeId,
                                        "contains"
                                );
                            }

                            dialog.dismiss();
                            showSection("Manuscript");
                        })
        );

        dialog.show();
    }

    // ---------------------------------------------------------
    // CHAPTER CRUD
    // ---------------------------------------------------------


private void showChapterEditor(
        VolumeItem volume, ChapterItem chapter
) {
    boolean isNewChapter = chapter == null;

    Dialog editorDialog = new Dialog(activity);

    LinearLayout editorRoot = new LinearLayout(activity);
    editorRoot.setOrientation(LinearLayout.VERTICAL);
    editorRoot.setBackgroundColor(BG);

    // HEADER
    LinearLayout header = new LinearLayout(activity);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setPadding(dp(12), dp(8), dp(12), dp(8));
    header.setBackgroundColor(CARD);

    TextView back = text("‹", 30, GOLD, true);
    back.setGravity(Gravity.CENTER);
    header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(45)));

    LinearLayout headingBox = new LinearLayout(activity);
    headingBox.setOrientation(LinearLayout.VERTICAL);
    headingBox.addView(text(
            isNewChapter ? "NEW CHAPTER" : "MANUSCRIPT EDITOR",
            10, GOLD, true
    ));
    headingBox.addView(text(
            isNewChapter ? "Create your chapter" : "Write your story",
            14, PALE, true
    ));

    header.addView(headingBox,
            new LinearLayout.LayoutParams(0, -2, 1f));

    TextView save = text("SAVE", 12, BG, true);
    save.setGravity(Gravity.CENTER);
    save.setPadding(dp(16), dp(10), dp(16), dp(10));
    save.setBackground(background(GOLD, 9));
    header.addView(save);

    editorRoot.addView(header,
            new LinearLayout.LayoutParams(-1, -2));

    // TITLE
    LinearLayout titleBox = new LinearLayout(activity);
    titleBox.setOrientation(LinearLayout.VERTICAL);
    titleBox.setPadding(dp(18), dp(12), dp(18), dp(6));

    titleBox.addView(text("CHAPTER TITLE", 10, GOLD, true));

    EditText title = new EditText(activity);

    if (!isNewChapter) {
        title.setText(chapter.title);
    }

    title.setTextSize(21);
    title.setTextColor(PALE);
    title.setHintTextColor(MUTED);
    title.setHint("Chapter title");
    title.setSingleLine(true);
    title.setPadding(0, dp(6), 0, dp(6));
    title.setBackgroundColor(Color.TRANSPARENT);

    titleBox.addView(title);
    editorRoot.addView(titleBox,
            new LinearLayout.LayoutParams(-1, -2));

    // STATISTICS
    LinearLayout statistics = new LinearLayout(activity);
    statistics.setGravity(Gravity.CENTER_VERTICAL);
    statistics.setPadding(dp(18), dp(6), dp(18), dp(6));
    statistics.setBackgroundColor(Color.rgb(10, 27, 53));

    TextView wordCount = text("0 words", 11, GOLD, true);
    TextView characterCount = text("0 characters", 11, MUTED, false);

    statistics.addView(wordCount,
            new LinearLayout.LayoutParams(0, -2, 1f));
    statistics.addView(characterCount);

    editorRoot.addView(statistics,
            new LinearLayout.LayoutParams(-1, -2));

    // TOOLBAR
    HorizontalScrollView toolbarScroll =
            new HorizontalScrollView(activity);

    toolbarScroll.setHorizontalScrollBarEnabled(false);
    toolbarScroll.setBackgroundColor(CARD);

    LinearLayout toolbar = new LinearLayout(activity);
    toolbar.setGravity(Gravity.CENTER_VERTICAL);
    toolbar.setPadding(dp(7), dp(7), dp(7), dp(7));
    toolbarScroll.addView(toolbar);

    final boolean[] active = {false, false, false, false};
    final int[] activeFontSize = {16};
    final TextView[] formatButtons = new TextView[4];

    EditText body = new EditText(activity);
    body.setTextColor(Color.rgb(230, 235, 243));
    body.setHint("Start writing your story...");
    body.setHintTextColor(Color.rgb(110, 130, 158));
    body.setTextSize(16);
    body.setLineSpacing(dp(5), 1.12f);
    body.setGravity(Gravity.TOP | Gravity.START);
    body.setPadding(dp(20), dp(18), dp(20), dp(30));
    body.setBackgroundColor(Color.TRANSPARENT);
    body.setSingleLine(false);
    body.setInputType(
            android.text.InputType.TYPE_CLASS_TEXT |
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE |
            android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES |
            android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
    );

    // LOAD EXISTING CONTENT
    if (!isNewChapter) {
        String saved = chapter.content == null
                ? "" : chapter.content;

        try {
            body.setText(Html.fromHtml(
                    saved,
                    Html.FROM_HTML_MODE_LEGACY
            ));
        } catch (Exception e) {
            body.setText(saved);
        }
    }

    // TOOLBAR BUTTON HELPER
    java.util.function.BiFunction<String, Runnable, TextView> addTool =
            (label, action) -> {
                TextView tool = text(label, 16, PALE, true);
                tool.setGravity(Gravity.CENTER);
                tool.setMinWidth(dp(38));
                tool.setPadding(dp(10), dp(9), dp(10), dp(9));
                tool.setBackground(background(
                        Color.rgb(30, 49, 76), 7
                ));

                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(-2, -2);

                lp.setMargins(dp(3), 0, dp(3), 0);
                toolbar.addView(tool, lp);

                tool.setOnClickListener(v -> {
                    body.requestFocus();
                    action.run();
                });

                return tool;
            };

    // FORMAT BUTTON REFRESH
    Runnable refreshFormatButtons = () -> {
        for (int i = 0; i < formatButtons.length; i++) {
            if (formatButtons[i] != null) {
                formatButtons[i].setBackground(background(
                        active[i]
                                ? GOLD
                                : Color.rgb(30, 49, 76),
                        7
                ));

                formatButtons[i].setTextColor(
                        active[i] ? BG : PALE
                );
            }
        }
    };

    // BOLD, ITALIC, UNDERLINE, STRIKETHROUGH
    String[] symbols = {"B", "I", "U", "S"};

    for (int i = 0; i < 4; i++) {
        final int type = i;

        formatButtons[i] = addTool.apply(symbols[i], () -> {
            int start = body.getSelectionStart();
            int end = body.getSelectionEnd();

            if (start < 0 || end < 0) return;

            if (start != end) {
                applyCharacterFormatting(body, type);
            }

            active[type] = !active[type];
            refreshFormatButtons.run();
        });
    }

    // FONT SIZE
    final TextView[] fontSizeButton = new TextView[1];

    fontSizeButton[0] = addTool.apply("16 ▾", () -> {
        PopupMenu menu = new PopupMenu(activity, toolbar);

        int[] sizes = {
                8, 9, 10, 11, 12, 14, 16, 18, 20,
                22, 24, 26, 28, 32, 36, 40, 44, 48
        };

        for (int size : sizes) {
            menu.getMenu().add(size + " sp")
                    .setOnMenuItemClickListener(item -> {
                        activeFontSize[0] = size;
                        fontSizeButton[0].setText(size + " ▾");

                        int start = body.getSelectionStart();
                        int end = body.getSelectionEnd();

                        if (start >= 0 && end >= 0 && start != end) {
                            applyFontSize(body, size);
                        }

                        body.requestFocus();
                        return true;
                    });
        }

        menu.show();
    });

    // HEADINGS
    addTool.apply("H ▾", () -> {
        PopupMenu menu = new PopupMenu(activity, toolbar);

        String[] headings = {
                "Normal", "Title", "Heading 1",
                "Heading 2", "Heading 3", "Subtitle"
        };

        int[] headingSizes = {16, 30, 26, 22, 19, 18};

        for (int i = 0; i < headings.length; i++) {
            final int index = i;

            menu.getMenu().add(headings[i])
                    .setOnMenuItemClickListener(item -> {
                        int size = headingSizes[index];
                        activeFontSize[0] = size;
                        fontSizeButton[0].setText(size + " ▾");

                        applyFontSize(body, size);
                        return true;
                    });
        }

        menu.show();
    });

    // ALIGNMENT
    addTool.apply("≡ ▾", () -> {
        PopupMenu menu = new PopupMenu(activity, toolbar);

        menu.getMenu().add("Left").setOnMenuItemClickListener(item -> {
            applyParagraphAlignment(body,
                    Layout.Alignment.ALIGN_NORMAL);
            return true;
        });

        menu.getMenu().add("Centre").setOnMenuItemClickListener(item -> {
            applyParagraphAlignment(body,
                    Layout.Alignment.ALIGN_CENTER);
            return true;
        });

        menu.getMenu().add("Right").setOnMenuItemClickListener(item -> {
            applyParagraphAlignment(body,
                    Layout.Alignment.ALIGN_OPPOSITE);
            return true;
        });

        menu.getMenu().add("Justified").setOnMenuItemClickListener(item -> {
            applyParagraphAlignment(body,
                    Layout.Alignment.ALIGN_NORMAL);
            body.setJustificationMode(
                    Layout.JUSTIFICATION_MODE_INTER_WORD
            );
            return true;
        });

        menu.show();
    });

    // LISTS
    addTool.apply("☷ ▾", () -> {
        PopupMenu menu = new PopupMenu(activity, toolbar);

        menu.getMenu().add("• Bulleted list")
                .setOnMenuItemClickListener(item -> {
                    insertListPrefix(body, "• ");
                    return true;
                });

        menu.getMenu().add("1. Numbered list")
                .setOnMenuItemClickListener(item -> {
                    insertListPrefix(body, "1. ");
                    return true;
                });

        menu.getMenu().add("Remove list")
                .setOnMenuItemClickListener(item -> {
                    removeListPrefix(body);
                    return true;
                });

        menu.show();
    });

    editorRoot.addView(toolbarScroll,
            new LinearLayout.LayoutParams(-1, -2));

    // WRITING AREA
    ScrollView writingScroll = new ScrollView(activity);
    writingScroll.setFillViewport(true);
    writingScroll.setBackgroundColor(BG);

    body.setMinHeight(dp(450));

    writingScroll.addView(body,
            new ScrollView.LayoutParams(-1, -2));

    editorRoot.addView(writingScroll,
            new LinearLayout.LayoutParams(-1, 0, 1f));

    // FOOTER
    LinearLayout footer = new LinearLayout(activity);
    footer.setGravity(Gravity.CENTER_VERTICAL);
    footer.setPadding(dp(15), dp(8), dp(15), dp(8));
    footer.setBackgroundColor(CARD);

    TextView cancel = text("CANCEL", 12, MUTED, true);
    cancel.setGravity(Gravity.CENTER);
    cancel.setPadding(dp(16), dp(12), dp(16), dp(12));

    TextView saveBottom = text("SAVE CHAPTER", 12, BG, true);
    saveBottom.setGravity(Gravity.CENTER);
    saveBottom.setPadding(dp(18), dp(12), dp(18), dp(12));
    saveBottom.setBackground(background(GOLD, 9));

    footer.addView(cancel,
            new LinearLayout.LayoutParams(0, -2, 1f));
    footer.addView(saveBottom);

    editorRoot.addView(footer,
            new LinearLayout.LayoutParams(-1, -2));

    // AUTOMATIC LIST CONTINUATION
    final boolean[] editingList = {false};

    body.addTextChangedListener(new TextWatcher() {
        @Override
        public void beforeTextChanged(
                CharSequence s, int start, int count, int after
        ) {}

        @Override
        public void onTextChanged(
                CharSequence s, int start, int before, int count
        ) {
            if (editingList[0] || count == 0) return;

            String inserted = s.subSequence(start, start + count)
                    .toString();

            if (!inserted.contains("\n")) return;

            int cursor = start + count;

            if (cursor <= 0 || cursor > s.length()) return;
            if (s.charAt(cursor - 1) != '\n') return;

            String all = s.toString();

            int previousEnd = cursor - 1;
            int previousStart = all.lastIndexOf(
                    "\n", Math.max(0, previousEnd - 1)
            ) + 1;

            String previousLine = all.substring(
                    previousStart, previousEnd
            );

            String prefix = null;

            if (previousLine.startsWith("• ")) {
                prefix = "• ";
            } else if (previousLine.matches("^\\d+\\. .*")) {
                try {
                    int number = Integer.parseInt(
                            previousLine.substring(
                                    0, previousLine.indexOf('.')
                            )
                    );
                    prefix = (number + 1) + ". ";
                } catch (Exception ignored) {}
            }

            if (prefix == null) return;

            if (previousLine.trim().equals("•")
                    || previousLine.matches("^\\d+\\.$")) {

                editingList[0] = true;

                body.getText().delete(previousStart, cursor);

                editingList[0] = false;
                return;
            }

            editingList[0] = true;

            body.getText().insert(cursor, prefix);
            body.setSelection(cursor + prefix.length());

            editingList[0] = false;
        }

        @Override
        public void afterTextChanged(Editable s) {}
    });

    // APPLY ACTIVE FORMATTING TO NEW TEXT
    body.setFilters(new InputFilter[]{
            (source, start, end, dest, dstart, dend) -> {
                if (start == end) return null;

                SpannableString styled = new SpannableString(
                        source.subSequence(start, end)
                );

                styled.setSpan(
                        new AbsoluteSizeSpan(activeFontSize[0], true),
                        0,
                        styled.length(),
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );

                int flags = Spannable.SPAN_EXCLUSIVE_EXCLUSIVE;

                if (active[0]) {
                    styled.setSpan(
                            new StyleSpan(Typeface.BOLD),
                            0, styled.length(), flags
                    );
                }

                if (active[1]) {
                    styled.setSpan(
                            new StyleSpan(Typeface.ITALIC),
                            0, styled.length(), flags
                    );
                }

                if (active[2]) {
                    styled.setSpan(
                            new UnderlineSpan(),
                            0, styled.length(), flags
                    );
                }

                if (active[3]) {
                    styled.setSpan(
                            new StrikethroughSpan(),
                            0, styled.length(), flags
                    );
                }

                return styled;
            }
    });

    // LIVE STATISTICS
    Runnable updateStatistics = () -> {
        String value = body.getText().toString();

        wordCount.setText(countWords(value) + " words");
        characterCount.setText(value.length() + " characters");
    };

    body.addTextChangedListener(new TextWatcher() {
        @Override
        public void beforeTextChanged(
                CharSequence s, int start, int count, int after
        ) {}

        @Override
        public void onTextChanged(
                CharSequence s, int start, int before, int count
        ) {
            updateStatistics.run();
        }

        @Override
        public void afterTextChanged(Editable s) {}
    });

    updateStatistics.run();

    // SAVE CHAPTER
    Runnable saveChapter = () -> {
        String chapterName = title.getText().toString().trim();

        if (chapterName.isEmpty()) {
            title.setError("Enter a chapter title");
            title.requestFocus();
            return;
        }

        String html = Html.toHtml(
                body.getText(),
                Html.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE
        );

        ContentValues values = new ContentValues();
        values.put("title", chapterName);
        values.put("content", html);
        values.put("updated_at", now());

        long savedChapterId;

        if (isNewChapter) {

            values.put("chapter_number",
                    getNextChapterNumber(volume.id));

            values.put("status", "Draft");
            values.put("created_at", now());
            values.put("is_deleted", 0);

            savedChapterId = db.insert(
                    "chapters", null, values
            );

            if (savedChapterId != -1) {
                addLink(
                        "volume", volume.id,
                        "chapter", savedChapterId,
                        "contains"
                );
            }

        } else {

            int updated = db.update(
                    "chapters",
                    values,
                    "id=? AND is_deleted=0",
                    new String[]{String.valueOf(chapter.id)}
            );

            savedChapterId = updated > 0 ? chapter.id : -1;
        }

        if (savedChapterId != -1) {
            editorDialog.dismiss();

            Toast.makeText(
                    activity,
                    isNewChapter
                            ? "Chapter created successfully"
                            : "Chapter saved successfully",
                    Toast.LENGTH_SHORT
            ).show();

            showSection("Manuscript");

        } else {
            Toast.makeText(
                    activity,
                    "Could not save chapter",
                    Toast.LENGTH_LONG
            ).show();
        }
    };

    save.setOnClickListener(v -> saveChapter.run());
    saveBottom.setOnClickListener(v -> saveChapter.run());

    cancel.setOnClickListener(v -> editorDialog.dismiss());
    back.setOnClickListener(v -> editorDialog.dismiss());

    editorDialog.setContentView(editorRoot);
    editorDialog.setCancelable(true);
    editorDialog.show();

    Window window = editorDialog.getWindow();

    if (window != null) {
        window.setBackgroundDrawableResource(
                android.R.color.transparent
        );

        window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
        );

        window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );
    }
}


private void applyCharacterFormatting(EditText editor, int type) {
    int start = editor.getSelectionStart();
    int end = editor.getSelectionEnd();

    if (start < 0 || end < 0 || start == end) {
        Toast.makeText(activity,
                "Select text first",
                Toast.LENGTH_SHORT).show();
        return;
    }

    if (start > end) {
        int temp = start;
        start = end;
        end = temp;
    }

    Editable editable = editor.getText();

    Object span;

    switch (type) {
        case 0:
            span = new StyleSpan(android.graphics.Typeface.BOLD);
            break;
        case 1:
            span = new StyleSpan(android.graphics.Typeface.ITALIC);
            break;
        case 2:
            span = new UnderlineSpan();
            break;
        default:
            span = new StrikethroughSpan();
            break;
    }

    editable.setSpan(
            span,
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
    );

    editor.setSelection(start, end);
}

private void applyFontSize(EditText editor, int size) {
    int start = editor.getSelectionStart();
    int end = editor.getSelectionEnd();

    if (start < 0 || end < 0 || start == end) {
        Toast.makeText(activity,
                "Select text first",
                Toast.LENGTH_SHORT).show();
        return;
    }

    if (start > end) {
        int temp = start;
        start = end;
        end = temp;
    }

    editor.getText().setSpan(
            new AbsoluteSizeSpan(size, true),
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
    );

    editor.setSelection(start, end);
}

private void applyParagraphAlignment(
        EditText editor,
        Layout.Alignment alignment
) {
    int start = editor.getSelectionStart();
    int end = editor.getSelectionEnd();

    if (start < 0) start = 0;
    if (end < 0) end = start;

    if (start > end) {
        int temp = start;
        start = end;
        end = temp;
    }

    Editable editable = editor.getText();
    String content = editable.toString();

    int paragraphStart = content.lastIndexOf(
            "\n", Math.max(0, start - 1)
    ) + 1;

    int paragraphEnd = content.indexOf("\n", end);

    if (paragraphEnd < 0) {
        paragraphEnd = content.length();
    }

    if (paragraphEnd > paragraphStart) {
        editable.setSpan(
                new AlignmentSpan.Standard(alignment),
                paragraphStart,
                paragraphEnd,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        editor.setSelection(start, end);
    }
}

private void insertListPrefix(EditText editor, String prefix) {
    Editable editable = editor.getText();

    int cursor = editor.getSelectionStart();
    if (cursor < 0) cursor = editable.length();

    int lineStart = editable.toString().lastIndexOf(
            "\n", Math.max(0, cursor - 1)
    ) + 1;

    editable.insert(lineStart, prefix);

    editor.setSelection(cursor + prefix.length());
}

private void removeListPrefix(EditText editor) {
    Editable editable = editor.getText();

    int cursor = editor.getSelectionStart();
    if (cursor < 0) cursor = editable.length();

    String content = editable.toString();

    int lineStart = content.lastIndexOf(
            "\n", Math.max(0, cursor - 1)
    ) + 1;

    int lineEnd = content.indexOf("\n", lineStart);
    if (lineEnd < 0) lineEnd = content.length();

    String line = content.substring(lineStart, lineEnd);

    int prefixLength = 0;

    if (line.startsWith("• ")) {
        prefixLength = 2;
    } else if (line.matches("^\\d+\\. .*")) {
        prefixLength = line.indexOf('.') + 2;
    }

    if (prefixLength > 0) {
        editable.delete(lineStart, lineStart + prefixLength);

        editor.setSelection(
                Math.max(lineStart, cursor - prefixLength)
        );
    }
}


    // ---------------------------------------------------------
    // DELETE
    // ---------------------------------------------------------

    private void confirmDeleteVolume(VolumeItem volume) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete volume?")
                .setMessage(
                        "The volume will be hidden. Its chapters will " +
                        "not be deleted."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (d, w) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);
                    values.put("updated_at", now());

                    db.update("volumes", values,
                            "id = ?",
                            new String[]{String.valueOf(volume.id)});

                    showSection("Manuscript");
                })
                .show();
    }

    private void confirmDeleteChapter(ChapterItem chapter) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete chapter?")
                .setMessage("The chapter will be hidden from the manuscript.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE", (d, w) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);
                    values.put("updated_at", now());

                    db.update("chapters", values,
                            "id = ?",
                            new String[]{String.valueOf(chapter.id)});

                    showSection("Manuscript");
                })
                .show();
    }

    // ---------------------------------------------------------
    // DATABASE
    // ---------------------------------------------------------

    
private int getNextChapterNumber(long volumeId) {
    Cursor c = db.rawQuery(
            "SELECT COALESCE(MAX(c.chapter_number), 0) + 1 " +
            "FROM chapters c " +
            "INNER JOIN entity_links l ON " +
            "((l.source_type='volume' AND l.source_id=? " +
            "AND l.target_type='chapter' AND l.target_id=c.id) " +
            "OR (l.target_type='volume' AND l.target_id=? " +
            "AND l.source_type='chapter' AND l.source_id=c.id)) " +
            "WHERE c.is_deleted=0",
            new String[]{
                    String.valueOf(volumeId),
                    String.valueOf(volumeId)
            }
    );

    int nextNumber = 1;

    if (c.moveToFirst()) {
        nextNumber = c.getInt(0);
    }

    c.close();

    return nextNumber;
}

    
    private List<VolumeItem> getVolumes() {
        List<VolumeItem> list = new ArrayList<>();

        Cursor c = db.rawQuery(
                "SELECT v.id, v.title, v.description, v.volume_number " +
                "FROM volumes v INNER JOIN entity_links l " +
                "ON l.target_type='volume' AND l.target_id=v.id " +
                "WHERE l.source_type='novel' AND l.source_id=? " +
                "AND v.is_deleted=0 " +
                "UNION " +
                "SELECT v.id, v.title, v.description, v.volume_number " +
                "FROM volumes v INNER JOIN entity_links l " +
                "ON l.source_type='volume' AND l.source_id=v.id " +
                "WHERE l.target_type='novel' AND l.target_id=? " +
                "AND v.is_deleted=0 " +
                "ORDER BY 4, 2 COLLATE NOCASE",
                new String[]{
                        String.valueOf(novelId),
                        String.valueOf(novelId)
                }
        );

        while (c.moveToNext()) {
            VolumeItem item = new VolumeItem();
            item.id = c.getLong(0);
            item.title = c.getString(1);
            item.description = safe(c.getString(2));
            item.number = c.getInt(3);
            list.add(item);
        }

        c.close();
        return list;
    }

    private List<ChapterItem> getChapters(long volumeId) {
        List<ChapterItem> list = new ArrayList<>();

        Cursor c = db.rawQuery(
                "SELECT c.id, c.title, c.content, c.chapter_number, c.status " +
                "FROM chapters c INNER JOIN entity_links l " +
                "ON l.target_type='chapter' AND l.target_id=c.id " +
                "WHERE l.source_type='volume' AND l.source_id=? " +
                "AND c.is_deleted=0 " +
                "UNION " +
                "SELECT c.id, c.title, c.content, c.chapter_number, c.status " +
                "FROM chapters c INNER JOIN entity_links l " +
                "ON l.source_type='chapter' AND l.source_id=c.id " +
                "WHERE l.target_type='volume' AND l.target_id=? " +
                "AND c.is_deleted=0 " +
                "ORDER BY 4, 2 COLLATE NOCASE",
                new String[]{
                        String.valueOf(volumeId),
                        String.valueOf(volumeId)
                }
        );

        while (c.moveToNext()) {
            ChapterItem item = new ChapterItem();
            item.id = c.getLong(0);
            item.title = c.getString(1);
            item.content = safe(c.getString(2));
            item.number = c.getInt(3);
            item.status = safe(c.getString(4));
            item.wordCount = countWords(item.content);
            list.add(item);
        }

        c.close();
        return list;
    }

    private void addLink(
            String sourceType,
            long sourceId,
            String targetType,
            long targetId,
            String label
    ) {
        Cursor c = db.rawQuery(
                "SELECT id FROM entity_links WHERE " +
                "source_type=? AND source_id=? AND " +
                "target_type=? AND target_id=?",
                new String[]{
                        sourceType,
                        String.valueOf(sourceId),
                        targetType,
                        String.valueOf(targetId)
                }
        );

        boolean exists = c.moveToFirst();
        c.close();

        if (exists) return;

        ContentValues values = new ContentValues();
        values.put("source_type", sourceType);
        values.put("source_id", sourceId);
        values.put("target_type", targetType);
        values.put("target_id", targetId);
        values.put("link_label", label);
        values.put("created_at_link", now());

        db.insert("entity_links", null, values);
    }

    private int countLinked(
            String sourceType, long sourceId, String targetType
    ) {
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM entity_links l " +
                "INNER JOIN volumes v ON " +
                "((l.target_type='volume' AND l.target_id=v.id) OR " +
                "(l.source_type='volume' AND l.source_id=v.id)) " +
                "WHERE ((l.source_type=? AND l.source_id=? " +
                "AND l.target_type=?) OR " +
                "(l.target_type=? AND l.target_id=? " +
                "AND l.source_type=?)) AND v.is_deleted=0",
                new String[]{
                        sourceType, String.valueOf(sourceId), targetType,
                        sourceType, String.valueOf(sourceId), targetType
                }
        );

        int count = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return count;
    }

    private int countAllChapters() {
        int count = 0;
        for (VolumeItem volume : getVolumes()) {
            count += getChapters(volume.id).size();
        }
        return count;
    }

    private int countAllWords() {
        int count = 0;
        for (VolumeItem volume : getVolumes()) {
            for (ChapterItem chapter : getChapters(volume.id)) {
                count += chapter.wordCount;
            }
        }
        return count;
    }

    private String getNovelTitle() {
        return getNovelField("title");
    }

    private String getNovelDescription() {
        return getNovelField("description");
    }

    private String getNovelField(String field) {
        Cursor c = db.rawQuery(
                "SELECT " + field +
                " FROM novels WHERE id=? AND is_deleted=0 LIMIT 1",
                new String[]{String.valueOf(novelId)}
        );

        String value = "";
        if (c.moveToFirst()) value = safe(c.getString(0));
        c.close();
        return value;
    }

    // ---------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------

    private int countWords(String value) {
        if (value == null || value.trim().isEmpty()) return 0;
        return value.trim().split("\\s+").length;
    }

    private int parseNumber(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String now() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String empty(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback : value;
    }

    private void addText(
            String value, int size, int color, boolean bold
    ) {
        TextView view = text(value, size, color, bold);

        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(9);
        content.addView(view, p);
    }

    private void addGap(int height) {
        View gap = new View(activity);
        content.addView(gap, params(1, dp(height)));
    }

    private TextView actionText(String value) {
        TextView view = text(value, 10, GOLD, true);
        view.setPadding(dp(9), dp(7), dp(9), dp(7));
        return view;
    }

    private EditText input(String hint) {
        EditText edit = new EditText(activity);
        edit.setHint(hint);
        edit.setTextColor(WHITE);
        edit.setHintTextColor(MUTED);
        edit.setTextSize(14);
        edit.setPadding(dp(12), dp(9), dp(12), dp(9));
        edit.setBackground(background(CARD, 9));

        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(10);
        edit.setLayoutParams(p);

        return edit;
    }

    private Button button(String value, boolean primary) {
        Button b = new Button(activity);
        b.setText(value);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? BG : GOLD);
        b.setBackground(background(primary ? GOLD : CARD, 11));
        return b;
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

    private LinearLayout.LayoutParams params(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private int dp(float value) {
        return (int) (value *
                activity.getResources().getDisplayMetrics().density);
    }

    private static class VolumeItem {
        long id;
        String title;
        String description;
        int number;
    }

    private static class ChapterItem {
        long id;
        String title;
        String content;
        String status;
        int number;
        int wordCount;
    }
}
