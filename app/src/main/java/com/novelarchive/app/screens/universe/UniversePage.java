
package com.novelarchive.app.screens.universe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.MainActivity;
import com.novelarchive.app.database.DatabaseManager;
import com.novelarchive.app.utils.AppColors;
import com.novelarchive.app.utils.UiHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class UniversePage {

    private final Activity activity;
    private final SQLiteDatabase database;

    private LinearLayout universeList;
    private EditText searchInput;
    private Spinner sortSpinner;
    private TextView countLabel;

    private String currentSearch = "";
    private int currentSort = 0;

    private String pendingImagePath;
    private ImageView dialogImagePreview;
    private AlertDialog activeDialog;

    private final ArrayList<UniverseItem> universes =
            new ArrayList<>();
    private ArrayList<String> selectedTags = new ArrayList<>();
    private ArrayList<String> selectedCategories = new ArrayList<>();
    
    private LinearLayout tagChipContainer;
    private LinearLayout categoryChipContainer;

    public UniversePage(Activity activity) {
        this.activity = activity;
        database = DatabaseManager.getInstance(activity).getWritable();
    }
private void addSelectionSection(
        LinearLayout parent,
        String title,
        boolean isTag
) {

    addFormLabel(parent, title);

    LinearLayout section = new LinearLayout(activity);
    section.setOrientation(LinearLayout.VERTICAL);

    LinearLayout chips = new LinearLayout(activity);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setGravity(Gravity.CENTER_VERTICAL);
    chips.setPadding(0, dp(5), 0, dp(5));

    if (isTag) {
        tagChipContainer = chips;
    } else {
        categoryChipContainer = chips;
    }

    LinearLayout controls = new LinearLayout(activity);
    controls.setOrientation(LinearLayout.HORIZONTAL);
    controls.setGravity(Gravity.CENTER_VERTICAL);

    TextView addButton = text(
            "+", 22, AppColors.GOLD, true
    );

    addButton.setGravity(Gravity.CENTER);
    addButton.setBackground(rounded(
            AppColors.NAVY_LIGHT,
            Color.rgb(70, 94, 130),
            30
    ));

    LinearLayout.LayoutParams plusParams =
            new LinearLayout.LayoutParams(dp(42), dp(42));

    controls.addView(addButton, plusParams);

    TextView hint = text(
            "Select or create " +
                    (isTag ? "tags" : "categories"),
            11, AppColors.MUTED, false
    );

    LinearLayout.LayoutParams hintParams =
            new LinearLayout.LayoutParams(-2, -2);

    hintParams.leftMargin = dp(10);
    controls.addView(hint, hintParams);

    section.addView(chips);
    section.addView(controls);

    LinearLayout.LayoutParams sectionParams =
            new LinearLayout.LayoutParams(-1, -2);

    sectionParams.bottomMargin = dp(12);
    parent.addView(section, sectionParams);

    addButton.setOnClickListener(v ->
            showSelectionDialog(isTag)
    );

    refreshSelectionChips(isTag);
}

private void refreshSelectionChips(boolean isTag) {

    LinearLayout container = isTag
            ? tagChipContainer
            : categoryChipContainer;

    if (container == null) return;

    container.removeAllViews();

    ArrayList<String> selected = isTag
            ? selectedTags
            : selectedCategories;

    if (selected.isEmpty()) {

        TextView empty = text(
                "Nothing selected yet",
                11, AppColors.MUTED, false
        );

        empty.setPadding(dp(3), dp(5), 0, dp(5));
        container.addView(empty);

        return;
    }

    for (String value : selected) {

        TextView chip = text(
                value + "  ×",
                11,
                AppColors.PALE_GOLD,
                true
        );

        chip.setPadding(
                dp(11), dp(7), dp(11), dp(7)
        );

        chip.setBackground(rounded(
                0xFF29466B,
                AppColors.GOLD,
                20
        ));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-2, -2);

        params.rightMargin = dp(7);
        params.bottomMargin = dp(5);

        container.addView(chip, params);

        chip.setOnClickListener(v -> {
            selected.remove(value);
            refreshSelectionChips(isTag);
        });
    }
}

private void showSelectionDialog(boolean isTag) {

    String table = isTag ? "tags" : "categories";

    String title = isTag
            ? "Select Tags"
            : "Select Categories";

    ArrayList<String> available = new ArrayList<>();

    Cursor cursor = database.query(
            table,
            new String[]{"name"},
            "is_deleted = 0",
            null,
            null,
            null,
            "name COLLATE NOCASE ASC"
    );

    try {
        while (cursor.moveToNext()) {
            available.add(cursor.getString(0));
        }
    } finally {
        cursor.close();
    }

    ArrayList<String> selected = isTag
            ? selectedTags
            : selectedCategories;

    boolean[] checked = new boolean[available.size()];

    for (int i = 0; i < available.size(); i++) {
        checked[i] = containsIgnoreCase(
                selected, available.get(i)
        );
    }

    AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(title)
            .setMultiChoiceItems(
                    available.toArray(new String[0]),
                    checked,
                    (d, which, isChecked) -> {

                        String value = available.get(which);

                        if (isChecked) {
                            if (!containsIgnoreCase(selected, value)) {
                                selected.add(value);
                            }
                        } else {
                            removeIgnoreCase(selected, value);
                        }
                    }
            )
            .setPositiveButton("Done", (d, which) ->
                    refreshSelectionChips(isTag)
            )
            .setNeutralButton(
                    "+ Create New",
                    (d, which) -> showCreateSelectionDialog(isTag)
            )
            .setNegativeButton("Cancel", (d, which) ->
                    refreshSelectionChips(isTag)
            )
            .create();

    dialog.show();
}

private void showCreateSelectionDialog(boolean isTag) {

    EditText input = new EditText(activity);
    input.setSingleLine(true);
    input.setHint(
            isTag ? "Enter new tag" : "Enter new category"
    );
    input.setTextColor(Color.WHITE);
    input.setHintTextColor(AppColors.MUTED);

    int padding = dp(18);

    LinearLayout wrapper = new LinearLayout(activity);
    wrapper.setPadding(
            padding, dp(8), padding, dp(4)
    );
    wrapper.addView(input);

    new AlertDialog.Builder(activity)
            .setTitle(
                    isTag ? "Create New Tag" : "Create New Category"
            )
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {

                String value = input.getText()
                        .toString().trim();

                if (value.isEmpty()) {
                    showMessage("Enter a name.");
                    return;
                }

                String table = isTag ? "tags" : "categories";

                long id = findOrCreateName(table, value);

                ArrayList<String> selected = isTag
                        ? selectedTags
                        : selectedCategories;

                if (!containsIgnoreCase(selected, value)) {
                    selected.add(value);
                }

                refreshSelectionChips(isTag);

                showMessage(
                        isTag ? "Tag added." : "Category added."
                );
            })
            .show();
}

private boolean containsIgnoreCase(
        ArrayList<String> values,
        String value
) {
    for (String item : values) {
        if (item.equalsIgnoreCase(value)) {
            return true;
        }
    }

    return false;
}

private void removeIgnoreCase(
        ArrayList<String> values,
        String value
) {
    for (int i = values.size() - 1; i >= 0; i--) {
        if (values.get(i).equalsIgnoreCase(value)) {
            values.remove(i);
        }
    }
}


    public View createView() {

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(AppColors.NAVY);

        ScrollView pageScroll = new ScrollView(activity);
        pageScroll.setFillViewport(false);
        pageScroll.setVerticalScrollBarEnabled(false);

        root.addView(pageScroll,
                new LinearLayout.LayoutParams(-1, -1));

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(38), dp(20), dp(24));

        pageScroll.addView(content);

        buildHeader(content);
        buildCreateButton(content);
        buildSearch(content);
        buildSortRow(content);
        buildUniverseList(content);

        loadUniverses();

        return root;
    }

    private void buildHeader(LinearLayout parent) {

        TextView eyebrow = text(
                "YOUR CREATIVE WORLDS", 10, AppColors.GOLD, true
        );
        eyebrow.setLetterSpacing(0.15f);
        parent.addView(eyebrow);

        TextView title = text(
                "Universes", 31, AppColors.PALE_GOLD, true
        );

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(7);
        parent.addView(title, titleParams);

        TextView subtitle = text(
                "A place for every world you imagine.",
                13, AppColors.MUTED, false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(5);
        subtitleParams.bottomMargin = dp(22);
        parent.addView(subtitle, subtitleParams);
    }

    private void buildCreateButton(LinearLayout parent) {

        LinearLayout button = new LinearLayout(activity);
        button.setOrientation(LinearLayout.HORIZONTAL);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(15), dp(14), dp(15));

        button.setBackground(rounded(
                AppColors.GOLD, AppColors.PALE_GOLD, 17
        ));
        button.setElevation(dp(5));

        TextView plus = text("+", 23, AppColors.NAVY, true);
        button.addView(plus);

        TextView label = text(
                "CREATE UNIVERSE", 12, AppColors.NAVY, true
        );
        label.setLetterSpacing(0.07f);

        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(-2, -2);
        labelParams.leftMargin = dp(9);
        button.addView(label, labelParams);

        button.setOnClickListener(v -> showUniverseDialog(null));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(20);

        parent.addView(button, params);
    }

    private void buildSearch(LinearLayout parent) {

        searchInput = new EditText(activity);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setTextColor(AppColors.WHITE);
        searchInput.setHintTextColor(AppColors.MUTED);
        searchInput.setHint("Search universes...");
        searchInput.setPadding(dp(16), dp(11), dp(16), dp(11));
        searchInput.setBackground(rounded(
                AppColors.NAVY_LIGHT,
                Color.rgb(48, 69, 101),
                15
        ));

        parent.addView(searchInput,
                new LinearLayout.LayoutParams(-1, dp(51)));

        searchInput.addTextChangedListener(
                new android.text.TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start, int before, int count) {
                        currentSearch = s.toString().trim();
                        displayUniverses();
                    }

                    @Override
                    public void afterTextChanged(
                            android.text.Editable s) {}
                }
        );
    }

    private void buildSortRow(LinearLayout parent) {

        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(54));
        params.topMargin = dp(8);

        parent.addView(row, params);

        countLabel = text("0 UNIVERSES", 10, AppColors.GOLD, true);
        countLabel.setLetterSpacing(0.08f);

        row.addView(countLabel,
                new LinearLayout.LayoutParams(0, -2, 1f));

        sortSpinner = new Spinner(activity);

        String[] options = {
                "Recently updated",
                "Recently added",
                "Name: A to Z",
                "Name: Z to A"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                activity,
                android.R.layout.simple_spinner_item,
                options
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        sortSpinner.setAdapter(adapter);

        row.addView(sortSpinner,
                new LinearLayout.LayoutParams(dp(165), dp(43)));

        sortSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        currentSort = position;
                        loadUniverses();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {}
                }
        );
    }

    private void buildUniverseList(LinearLayout parent) {

        universeList = new LinearLayout(activity);
        universeList.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(8);

        parent.addView(universeList, params);
    }

    private void loadUniverses() {

        universes.clear();

        Cursor cursor = database.query(
                "universes",
                new String[]{
                        "id", "name", "description",
                        "created_at", "updated_at", "image_path"
                },
                "is_deleted = 0",
                null, null, null,
                getSortOrder()
        );

        try {
            while (cursor.moveToNext()) {

                UniverseItem item = new UniverseItem();

                item.id = cursor.getLong(0);
                item.name = cursor.getString(1);
                item.description = cursor.getString(2);
                item.createdAt = cursor.getString(3);
                item.updatedAt = cursor.getString(4);
                item.imagePath = cursor.getString(5);

                item.tags = getAssociations(
                        "entity_tags", "tag_id", "tags", item.id
                );

                item.categories = getAssociations(
                        "entity_categories",
                        "category_id",
                        "categories",
                        item.id
                );

                universes.add(item);
            }
        } finally {
            cursor.close();
        }

        displayUniverses();
    }

    private ArrayList<String> getAssociations(
            String linkTable,
            String idColumn,
            String sourceTable,
            long universeId
    ) {

        ArrayList<String> result = new ArrayList<>();

        String sql =
                "SELECT source.name FROM " + sourceTable +
                " source INNER JOIN " + linkTable +
                " link ON source.id = link." + idColumn +
                " WHERE link.entity_type = ? AND link.entity_id = ?" +
                " ORDER BY source.name COLLATE NOCASE";

        Cursor cursor = database.rawQuery(
                sql,
                new String[]{"universe", String.valueOf(universeId)}
        );

        try {
            while (cursor.moveToNext()) {
                result.add(cursor.getString(0));
            }
        } finally {
            cursor.close();
        }

        return result;
    }

    private String getSortOrder() {

        switch (currentSort) {
            case 1:
                return "created_at DESC";
            case 2:
                return "name COLLATE NOCASE ASC";
            case 3:
                return "name COLLATE NOCASE DESC";
            default:
                return "updated_at DESC";
        }
    }

    private void displayUniverses() {

        if (universeList == null) return;

        universeList.removeAllViews();

        ArrayList<UniverseItem> filtered = new ArrayList<>();

        for (UniverseItem item : universes) {

            String name = item.name == null ? "" : item.name;
            String description =
                    item.description == null ? "" : item.description;

            String query = currentSearch.toLowerCase(Locale.ROOT);

            if (query.isEmpty()
                    || name.toLowerCase(Locale.ROOT).contains(query)
                    || description.toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(item);
            }
        }

        countLabel.setText(filtered.size() + " UNIVERSES");

        if (filtered.isEmpty()) {

            TextView empty = text(
                    currentSearch.isEmpty()
                            ? "Your universe collection is empty."
                            : "No matching universes found.",
                    13, AppColors.MUTED, false
            );

            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(15), dp(35), dp(15), dp(35));
            universeList.addView(empty);

            return;
        }

        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(2);
        grid.setUseDefaultMargins(false);

        universeList.addView(grid,
                new LinearLayout.LayoutParams(-1, -2));

        for (UniverseItem item : filtered) {
            addUniverseCard(grid, item);
        }
    }

    private void addUniverseCard(
            GridLayout grid,
            UniverseItem item
    ) {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(12));

        card.setBackground(rounded(
                AppColors.NAVY_LIGHT,
                Color.rgb(46, 67, 99),
                18
        ));

        card.setElevation(dp(3));

        GridLayout.LayoutParams params =
                new GridLayout.LayoutParams();

        params.width = 0;
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        params.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED, 1f
        );

        params.setMargins(dp(4), dp(5), dp(4), dp(9));

        grid.addView(card, params);

        FrameLayout imageFrame = new FrameLayout(activity);
        imageFrame.setBackground(rounded(
                Color.rgb(27, 49, 82),
                Color.rgb(53, 75, 108),
                13
        ));
        imageFrame.setClipToOutline(true);

        ImageView image = new ImageView(activity);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);

        if (item.imagePath != null
                && !item.imagePath.trim().isEmpty()) {

            Bitmap bitmap = BitmapFactory.decodeFile(item.imagePath);

            if (bitmap != null) {
                image.setImageBitmap(bitmap);
            } else {
                addDefaultIcon(imageFrame);
            }

        } else {
            addDefaultIcon(imageFrame);
        }

        if (image.getDrawable() != null) {
            imageFrame.addView(image,
                    new FrameLayout.LayoutParams(-1, -1));
        }

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(-1, dp(105));
        imageParams.bottomMargin = dp(10);

        card.addView(imageFrame, imageParams);

        TextView name = text(
                item.name, 14, AppColors.PALE_GOLD, true
        );
        name.setMaxLines(2);

        card.addView(name);

        if (item.description != null
                && !item.description.trim().isEmpty()) {

            TextView description = text(
                    item.description, 11, AppColors.MUTED, false
            );

            description.setMaxLines(2);
            description.setPadding(0, dp(5), 0, 0);

            card.addView(description);
        }

       addCardAssociationSection(card, item, true);
       addCardAssociationSection(card, item, false);
       
        TextView edit = text(
                "EDIT  ›", 9, AppColors.GOLD, true
        );
        edit.setGravity(Gravity.END);
        edit.setPadding(0, dp(12), 0, 0);

        card.addView(edit);

edit.setOnClickListener(v -> showUniverseDialog(item));

card.setOnClickListener(v ->
        ((MainActivity) activity).showUniverseDetail(item.id)
);

card.setOnLongClickListener(v -> {
    confirmDelete(item);
    return true;
});
    }

    private void addDefaultIcon(FrameLayout frame) {

        TextView symbol = text(
                "◎", 42, AppColors.GOLD, true
        );

        symbol.setGravity(Gravity.CENTER);

        frame.addView(symbol,
                new FrameLayout.LayoutParams(-1, -1));
    }

    
private void addCardAssociationSection(
        LinearLayout parent,
        UniverseItem item,
        boolean isTag
) {
    ArrayList<String> values = isTag
            ? item.tags
            : item.categories;

    LinearLayout section = new LinearLayout(activity);
    section.setOrientation(LinearLayout.VERTICAL);

    LinearLayout heading = new LinearLayout(activity);
    heading.setGravity(Gravity.CENTER_VERTICAL);

    TextView label = text(
            isTag ? "TAGS" : "CATEGORIES",
            9,
            AppColors.GOLD,
            true
    );

    heading.addView(label,
            new LinearLayout.LayoutParams(0, -2, 1f));

    TextView addButton = text(
            "+",
            17,
            AppColors.GOLD,
            true
    );

    addButton.setGravity(Gravity.CENTER);
    addButton.setBackground(rounded(
            AppColors.NAVY,
            Color.rgb(70, 94, 130),
            20
    ));

    heading.addView(addButton,
            new LinearLayout.LayoutParams(dp(28), dp(28)));

    addButton.setOnClickListener(v ->
            showCardAssociationDialog(item, isTag)
    );

    section.addView(heading);

    LinearLayout chips = new LinearLayout(activity);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setGravity(Gravity.CENTER_VERTICAL);
    chips.setPadding(0, dp(5), 0, dp(3));

    if (values.isEmpty()) {
        TextView empty = text(
                isTag ? "No tags" : "No categories",
                9,
                AppColors.MUTED,
                false
        );

        chips.addView(empty);
    } else {
        int shown = Math.min(values.size(), 3);

        for (int i = 0; i < shown; i++) {
            String value = values.get(i);

            TextView chip = text(
                    value + " ×",
                    9,
                    isTag ? AppColors.PALE_GOLD : AppColors.GOLD,
                    true
            );

            chip.setPadding(
                    dp(7), dp(5), dp(7), dp(5)
            );

            chip.setBackground(rounded(
                    isTag ? 0xFF263D5B : 0xFF3B304A,
                    Color.TRANSPARENT,
                    8
            ));

            LinearLayout.LayoutParams chipParams =
                    new LinearLayout.LayoutParams(-2, -2);

            chipParams.rightMargin = dp(5);
            chipParams.bottomMargin = dp(4);

            chips.addView(chip, chipParams);

            chip.setOnClickListener(v ->
                    confirmRemoveCardAssociation(
                            item, value, isTag
                    )
            );
        }

        if (values.size() > shown) {
            TextView more = text(
                    "+" + (values.size() - shown),
                    9,
                    AppColors.MUTED,
                    true
            );

            chips.addView(more);
        }
    }

    section.addView(chips);

    LinearLayout.LayoutParams sectionParams =
            new LinearLayout.LayoutParams(-1, -2);

    sectionParams.topMargin = dp(5);

    parent.addView(section, sectionParams);
}

private void confirmRemoveCardAssociation(
        UniverseItem item,
        String value,
        boolean isTag
) {
    new AlertDialog.Builder(activity)
            .setTitle(
                    isTag ? "Remove Tag?" : "Remove Category?"
            )
            .setMessage(
                    "\"" + value + "\" will be removed only from \"" +
                    item.name + "\". It will remain available in your shared database."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove", (dialog, which) -> {
                removeCardAssociation(item, value, isTag);
            })
            .show();
}

private void removeCardAssociation(
        UniverseItem item,
        String value,
        boolean isTag
) {
    String linkTable = isTag
            ? "entity_tags"
            : "entity_categories";

    String sourceTable = isTag
            ? "tags"
            : "categories";

    String idColumn = isTag
            ? "tag_id"
            : "category_id";

    Cursor cursor = database.rawQuery(
            "SELECT id FROM " + sourceTable +
            " WHERE name = ? COLLATE NOCASE LIMIT 1",
            new String[]{value}
    );

    long associationId = -1;

    try {
        if (cursor.moveToFirst()) {
            associationId = cursor.getLong(0);
        }
    } finally {
        cursor.close();
    }

    if (associationId == -1) {
        showMessage("Association not found.");
        return;
    }

    database.delete(
            linkTable,
            "entity_type = ? AND entity_id = ? AND " +
                    idColumn + " = ?",
            new String[]{
                    "universe",
                    String.valueOf(item.id),
                    String.valueOf(associationId)
            }
    );

    showMessage(
            isTag ? "Tag removed from universe."
                  : "Category removed from universe."
    );

    loadUniverses();
}

private void showCardAssociationDialog(
        UniverseItem item,
        boolean isTag
) {
    String table = isTag ? "tags" : "categories";
    String linkTable = isTag
            ? "entity_tags"
            : "entity_categories";

    String idColumn = isTag ? "tag_id" : "category_id";

    ArrayList<String> names = new ArrayList<>();
    ArrayList<Long> ids = new ArrayList<>();

    Cursor cursor = database.query(
            table,
            new String[]{"id", "name"},
            "is_deleted = 0",
            null,
            null,
            null,
            "name COLLATE NOCASE ASC"
    );

    try {
        while (cursor.moveToNext()) {
            ids.add(cursor.getLong(0));
            names.add(cursor.getString(1));
        }
    } finally {
        cursor.close();
    }

    boolean[] checked = new boolean[names.size()];

    for (int i = 0; i < names.size(); i++) {
        ArrayList<String> current = isTag
                ? item.tags
                : item.categories;

        checked[i] = containsIgnoreCase(
                current, names.get(i)
        );
    }

    new AlertDialog.Builder(activity)
            .setTitle(
                    isTag ? "Manage Universe Tags"
                          : "Manage Universe Categories"
            )
            .setMultiChoiceItems(
                    names.toArray(new String[0]),
                    checked,
                    (dialog, which, selected) -> {
                        long associationId = ids.get(which);

                        if (selected) {
                            ContentValues link = new ContentValues();
                            link.put("entity_type", "universe");
                            link.put("entity_id", item.id);
                            link.put(idColumn, associationId);

                            database.insertWithOnConflict(
                                    linkTable,
                                    null,
                                    link,
                                    SQLiteDatabase.CONFLICT_IGNORE
                            );
                        } else {
                            database.delete(
                                    linkTable,
                                    "entity_type = ? AND entity_id = ? AND " +
                                            idColumn + " = ?",
                                    new String[]{
                                            "universe",
                                            String.valueOf(item.id),
                                            String.valueOf(associationId)
                                    }
                            );
                        }
                    }
            )
            .setPositiveButton("Done", (dialog, which) ->
                    loadUniverses()
            )
            .setNeutralButton("+ Create New", (dialog, which) ->
                    showCreateCardAssociationDialog(item, isTag)
            )
            .setNegativeButton("Cancel", (dialog, which) ->
                    loadUniverses()
            )
            .show();
}

private void showCreateCardAssociationDialog(
        UniverseItem item,
        boolean isTag
) {
    EditText input = new EditText(activity);
    input.setSingleLine(true);
    input.setHint(
            isTag ? "Enter new tag" : "Enter new category"
    );
    input.setTextColor(Color.WHITE);
    input.setHintTextColor(AppColors.MUTED);

    LinearLayout wrapper = new LinearLayout(activity);
    wrapper.setPadding(
            dp(20), dp(8), dp(20), dp(4)
    );
    wrapper.addView(input);

    new AlertDialog.Builder(activity)
            .setTitle(
                    isTag ? "Create New Tag" : "Create New Category"
            )
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {
                String name = input.getText()
                        .toString().trim();

                if (name.isEmpty()) {
                    showMessage("Enter a name.");
                    return;
                }

                try {
                    String table = isTag ? "tags" : "categories";
                    String linkTable = isTag
                            ? "entity_tags"
                            : "entity_categories";

                    String idColumn = isTag
                            ? "tag_id"
                            : "category_id";

                    long id = findOrCreateName(table, name);

                    ContentValues link = new ContentValues();
                    link.put("entity_type", "universe");
                    link.put("entity_id", item.id);
                    link.put(idColumn, id);

                    database.insertWithOnConflict(
                            linkTable,
                            null,
                            link,
                            SQLiteDatabase.CONFLICT_IGNORE
                    );

                    showMessage(
                            isTag ? "Tag added." : "Category added."
                    );

                    loadUniverses();

                } catch (Exception e) {
                    showMessage(
                            "Could not add item: " + e.getMessage()
                    );
                }
            })
            .show();
}

    
    private void showUniverseDialog(UniverseItem existing) {

        boolean editing = existing != null;

        pendingImagePath = editing ? existing.imagePath : null;

        ScrollView scroll = new ScrollView(activity);

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(15));

        scroll.addView(form);

        addFormLabel(form, "UNIVERSE IMAGE");

        FrameLayout imageBox = new FrameLayout(activity);
        imageBox.setBackground(rounded(
                0xFF1B3152,
                0xFF435978,
                16
        ));
        imageBox.setClipToOutline(true);

        dialogImagePreview = new ImageView(activity);
        dialogImagePreview.setScaleType(ImageView.ScaleType.CENTER_CROP);

        updateDialogImage();

        imageBox.addView(dialogImagePreview,
                new FrameLayout.LayoutParams(-1, -1));

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(-1, dp(145));
        imageParams.bottomMargin = dp(10);

        form.addView(imageBox, imageParams);

        TextView chooseImage = actionText("CHOOSE IMAGE");
        chooseImage.setOnClickListener(v ->
                ((MainActivity) activity).pickUniverseImage()
        );

        form.addView(chooseImage);

        TextView removeImage = actionText("REMOVE CUSTOM IMAGE");
        removeImage.setOnClickListener(v -> {
            pendingImagePath = null;
            updateDialogImage();
        });

        form.addView(removeImage);

        EditText nameInput = addInput(
                form, "Universe name", false
        );

        EditText descriptionInput = addInput(
                form, "Describe this universe...", true
        );

        selectedTags = editing
        ? new ArrayList<>(existing.tags)
        : new ArrayList<>();
        
        selectedCategories = editing
        ? new ArrayList<>(existing.categories)
        : new ArrayList<>();
        
        addSelectionSection(form, "TAGS", true);
        addSelectionSection(form, "CATEGORIES", false);

        if (editing) {
            nameInput.setText(existing.name);
            descriptionInput.setText(existing.description); 
        }

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? "Edit Universe" : "Create Universe")
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(editing ? "Save Changes" : "Create", null)
                .create();

        activeDialog = dialog;

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String name = nameInput.getText()
                                .toString().trim();

                        if (name.isEmpty()) {
                            nameInput.setError("Enter a universe name");
                            return;
                        }

                        saveUniverse(
                                existing,
                                name,
                                descriptionInput.getText().toString().trim(),
                                selectedTags,
                                selectedCategories,
                                pendingImagePath

                        );

                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    public void onImagePicked(Uri uri) {

        String path = copyImageToInternalStorage(uri);

        if (path == null) {
            showMessage("Could not load this image.");
            return;
        }

        pendingImagePath = path;
        updateDialogImage();
    }

    private String copyImageToInternalStorage(Uri uri) {

        File directory = new File(
                activity.getFilesDir(), "universe_images"
        );

        if (!directory.exists() && !directory.mkdirs()) {
            return null;
        }

        String fileName =
                "universe_" + System.currentTimeMillis() + ".jpg";

        File destination = new File(directory, fileName);

        try (
                InputStream input =
                        activity.getContentResolver().openInputStream(uri);
                FileOutputStream output =
                        new FileOutputStream(destination)
        ) {

            if (input == null) return null;

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) > 0) {
                output.write(buffer, 0, length);
            }

            output.flush();

            return destination.getAbsolutePath();

        } catch (Exception e) {
            destination.delete();
            return null;
        }
    }

    private void updateDialogImage() {

        if (dialogImagePreview == null) return;

        if (pendingImagePath != null) {

            Bitmap bitmap = BitmapFactory.decodeFile(pendingImagePath);

            if (bitmap != null) {
                dialogImagePreview.setImageBitmap(bitmap);
                return;
            }
        }

        dialogImagePreview.setImageDrawable(null);
        dialogImagePreview.setBackgroundColor(0xFF1B3152);
        dialogImagePreview.setImageResource(android.R.drawable.ic_menu_gallery);
        dialogImagePreview.setColorFilter(AppColors.GOLD);
        dialogImagePreview.setScaleType(ImageView.ScaleType.CENTER);
    }

    private void saveUniverse(
            UniverseItem existing,
            String name,
            String description,
            ArrayList<String> tagNames,
            ArrayList<String> categoryNames,
            String imagePath
    ) {

        database.beginTransaction();

        try {

            ContentValues values = new ContentValues();
            values.put("name", name);
            values.put("description", description);

            if (imagePath == null) {
                values.putNull("image_path");
            } else {
                values.put("image_path", imagePath);
            }

            values.put(
                    "updated_at",
                    new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss",
                            Locale.US
                    ).format(new Date())
            );

            long universeId;

            if (existing == null) {

                universeId = database.insert(
                        "universes", null, values
                );

                if (universeId == -1) {
                    throw new IllegalStateException("Insert failed");
                }

            } else {

                database.update(
                        "universes",
                        values,
                        "id = ? AND is_deleted = 0",
                        new String[]{String.valueOf(existing.id)}
                );

                universeId = existing.id;
            }

            saveAssociations(
                    universeId,
                    "entity_tags",
                    "tag_id",
                    "tags",
                    join(tagNames)
            );

            saveAssociations(
                    universeId,
                    "entity_categories",
                    "category_id",
                    "categories",
                    join(categoryNames)
            );

            database.setTransactionSuccessful();

        } catch (Exception e) {

            showMessage("Could not save universe: " + e.getMessage());
            return;

        } finally {
            database.endTransaction();
        }

        showMessage(existing == null
                ? "Universe created."
                : "Universe updated.");

        loadUniverses();
    }

    private void saveAssociations(
            long universeId,
            String linkTable,
            String idColumn,
            String sourceTable,
            String rawText
    ) {

        database.delete(
                linkTable,
                "entity_type = ? AND entity_id = ?",
                new String[]{"universe", String.valueOf(universeId)}
        );

        ArrayList<String> names = parseNames(rawText);

        for (String name : names) {

            long associationId = findOrCreateName(sourceTable, name);

            ContentValues link = new ContentValues();
            link.put("entity_type", "universe");
            link.put("entity_id", universeId);
            link.put(idColumn, associationId);

            database.insertWithOnConflict(
                    linkTable,
                    null,
                    link,
                    SQLiteDatabase.CONFLICT_IGNORE
            );
        }
    }

    private long findOrCreateName(
            String table,
            String name
    ) {

        Cursor cursor = database.rawQuery(
                "SELECT id FROM " + table +
                " WHERE name = ? COLLATE NOCASE LIMIT 1",
                new String[]{name}
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        } finally {
            cursor.close();
        }

        ContentValues values = new ContentValues();
        values.put("name", name);

        long id = database.insert(table, null, values);

        if (id == -1) {
            throw new IllegalStateException(
                    "Could not create " + name
            );
        }

        return id;
    }

    private ArrayList<String> parseNames(String raw) {

        ArrayList<String> result = new ArrayList<>();

        if (raw == null) return result;

        String[] parts = raw.split(",");

        for (String part : parts) {

            String value = part.trim();

            if (value.isEmpty()) continue;

            boolean duplicate = false;

            for (String existing : result) {
                if (existing.equalsIgnoreCase(value)) {
                    duplicate = true;
                    break;
                }
            }

            if (!duplicate) result.add(value);
        }

        return result;
    }

    private String join(ArrayList<String> values) {

        if (values == null || values.isEmpty()) return "";

        StringBuilder builder = new StringBuilder();

        for (String value : values) {
            if (builder.length() > 0) builder.append(", ");
            builder.append(value);
        }

        return builder.toString();
    }

    private void confirmDelete(UniverseItem item) {

        new AlertDialog.Builder(activity)
                .setTitle("Delete Universe?")
                .setMessage(
                        "Move \"" + item.name +
                        "\" to deleted records? Its tags and categories remain available."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);

                    database.update(
                            "universes",
                            values,
                            "id = ?",
                            new String[]{String.valueOf(item.id)}
                    );

                    showMessage("Universe deleted.");
                    loadUniverses();
                })
                .show();
    }

    private void addFormLabel(
            LinearLayout parent,
            String value
    ) {

        TextView label = text(
                value, 10, AppColors.GOLD, true
        );
        label.setLetterSpacing(0.08f);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(12);
        params.bottomMargin = dp(7);

        parent.addView(label, params);
    }

    private EditText addInput(
            LinearLayout parent,
            String hint,
            boolean multiline
    ) {

        EditText input = new EditText(activity);

        input.setTextSize(14);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xFF9BAAC0);
        input.setHint(hint);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackground(rounded(
                0xFF132A4B,
                0xFF405879,
                12
        ));

        if (multiline) {
            input.setGravity(Gravity.TOP);
            input.setMinLines(2);
            input.setMaxLines(4);
        } else {
            input.setSingleLine(true);
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(9);

        parent.addView(input, params);

        return input;
    }

    private TextView actionText(String value) {

        TextView view = text(
                value, 10, AppColors.GOLD, true
        );

        view.setPadding(0, dp(6), 0, dp(6));

        return view;
    }

    private static class UniverseItem {
        long id;
        String name;
        String description;
        String createdAt;
        String updatedAt;
        String imagePath;

        ArrayList<String> tags = new ArrayList<>();
        ArrayList<String> categories = new ArrayList<>();
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = UiHelper.text(
                activity, value, size, color, bold
        );

        view.setIncludeFontPadding(true);
        return view;
    }

    private GradientDrawable rounded(
            int color,
            int stroke,
            int radius
    ) {

        return UiHelper.roundedBackground(
                color,
                stroke,
                dp(radius),
                dp(1)
        );
    }

    private int dp(float value) {
        return UiHelper.dp(activity, value);
    }

    private void showMessage(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
