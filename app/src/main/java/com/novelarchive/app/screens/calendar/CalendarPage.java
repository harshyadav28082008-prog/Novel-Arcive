
package com.novelarchive.app.screens.calendar;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.database.DatabaseManager;
import com.novelarchive.app.utils.AppColors;
import com.novelarchive.app.utils.UiHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class CalendarPage {

    private final Activity activity;
    private final SQLiteDatabase db;

    private LinearLayout content;
    private LinearLayout eventContainer;

    private Calendar displayedMonth = Calendar.getInstance();
    private Calendar selectedDate = Calendar.getInstance();

    private String currentView = "Calendar";
    private String selectedCalendar = "All";

    private EditText searchInput;

    private final SimpleDateFormat iso =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private final SimpleDateFormat monthFormat =
            new SimpleDateFormat("MMMM yyyy", Locale.getDefault());

    private final SimpleDateFormat displayFormat =
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    public CalendarPage(Activity activity) {
        this.activity = activity;
        this.db = DatabaseManager.getInstance(activity).getWritable();
    }

    public View createView() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(AppColors.NAVY);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(18), dp(16), dp(24));

        scroll.addView(content);

        ensureDefaultCalendar();
        render();

        return scroll;
    }

    private void ensureDefaultCalendar() {
        db.execSQL(
                "INSERT OR IGNORE INTO calendars " +
                "(name, description, color, is_default) " +
                "VALUES ('General', 'Default calendar', '#D6A64B', 1)"
        );
    }

    private void render() {
        content.removeAllViews();

        TextView title = text(
                "Calendar & Timeline",
                25,
                AppColors.PALE_GOLD,
                true
        );
        content.addView(title);

        TextView subtitle = text(
                "Organise the events of your fictional worlds.",
                13,
                AppColors.MUTED,
                false
        );
        content.addView(subtitle);

        addSpace(18);

        LinearLayout switcher = new LinearLayout(activity);
        switcher.setOrientation(LinearLayout.HORIZONTAL);
        switcher.setBackground(
                UiHelper.roundedBackground(
                        AppColors.NAVY_LIGHT,
                        0xFF243753,
                        dp(14),
                        dp(1)
                )
        );

        addSwitchButton(switcher, "Calendar");
        addSwitchButton(switcher, "Timeline");

        content.addView(switcher);
        addSpace(14);

        if ("Calendar".equals(currentView)) {
            renderCalendar();
        } else {
            renderTimeline();
        }
    }

    private void addSwitchButton(
            LinearLayout parent,
            String label
    ) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setTextColor(
                currentView.equals(label)
                        ? AppColors.PALE_GOLD
                        : AppColors.MUTED
        );

        button.setBackgroundColor(
                currentView.equals(label)
                        ? AppColors.CARD
                        : AppColors.NAVY_LIGHT
        );

        button.setOnClickListener(v -> {
            currentView = label;
            render();
        });

        parent.addView(
                button,
                new LinearLayout.LayoutParams(0, dp(46), 1)
        );
    }

    private void renderCalendar() {
        LinearLayout monthBar = new LinearLayout(activity);
        monthBar.setGravity(Gravity.CENTER_VERTICAL);
        monthBar.setOrientation(LinearLayout.HORIZONTAL);

        Button previous = smallButton("‹");
        Button next = smallButton("›");

        TextView monthTitle = text(
                monthFormat.format(displayedMonth.getTime()),
                18,
                AppColors.WHITE,
                true
        );
        monthTitle.setGravity(Gravity.CENTER);

        monthBar.addView(previous);
        monthBar.addView(
                monthTitle,
                new LinearLayout.LayoutParams(0, -2, 1)
        );
        monthBar.addView(next);

        previous.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, -1);
            render();
        });

        next.setOnClickListener(v -> {
            displayedMonth.add(Calendar.MONTH, 1);
            render();
        });

        content.addView(monthBar);
        addSpace(12);

        GridLayout grid = new GridLayout(activity);
        grid.setColumnCount(7);
        grid.setBackground(
                UiHelper.roundedBackground(
                        AppColors.NAVY_LIGHT,
                        0xFF243753,
                        dp(14),
                        dp(1)
                )
        );
        grid.setPadding(dp(5), dp(8), dp(5), dp(8));

        String[] weekdays = {
                "S", "M", "T", "W", "T", "F", "S"
        };

        for (String day : weekdays) {
            TextView label = text(
                    day,
                    12,
                    AppColors.MUTED,
                    true
            );
            label.setGravity(Gravity.CENTER);

            grid.addView(
                    label,
                    new GridLayout.LayoutParams()
            );
        }

        Calendar first = (Calendar) displayedMonth.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);

        int offset = first.get(Calendar.DAY_OF_WEEK) - 1;
        int days = first.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < offset; i++) {
            addDayCell(grid, "", false, false);
        }

        for (int day = 1; day <= days; day++) {
            Calendar date = (Calendar) first.clone();
            date.set(Calendar.DAY_OF_MONTH, day);

            String dateString = iso.format(date.getTime());

            boolean hasEvents = hasEvents(dateString);

            boolean selected =
                    iso.format(selectedDate.getTime()).equals(dateString);

            addDayCell(
                    grid,
                    String.valueOf(day),
                    selected,
                    hasEvents
            ).setOnClickListener(v -> {
                selectedDate = date;
                render();
            });
        }

        content.addView(grid);
        addSpace(12);

        LinearLayout legend = new LinearLayout(activity);
        legend.setGravity(Gravity.CENTER_VERTICAL);

        TextView legendText = text(
                "• Event scheduled",
                12,
                AppColors.GOLD,
                false
        );

        legend.addView(legendText);
        content.addView(legend);

        addSpace(14);

        addSectionTitle(
                "Events · " +
                displayFormat.format(selectedDate.getTime())
        );

        addEventButton();

        eventContainer = new LinearLayout(activity);
        eventContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(eventContainer);

        loadEvents(iso.format(selectedDate.getTime()), false);
    }

    private LinearLayout addDayCell(
            GridLayout grid,
            String day,
            boolean selected,
            boolean hasEvents
    ) {
        LinearLayout cell = new LinearLayout(activity);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(0, dp(8), 0, dp(5));

        if (selected) {
            cell.setBackground(
                    UiHelper.roundedBackground(
                            AppColors.CARD,
                            AppColors.GOLD,
                            dp(9),
                            dp(1)
                    )
            );
        }

        TextView number = text(
                day,
                13,
                selected ? AppColors.PALE_GOLD : AppColors.WHITE,
                selected
        );
        number.setGravity(Gravity.CENTER);

        cell.addView(number);

        TextView dot = text(
                hasEvents ? "•" : " ",
                12,
                AppColors.GOLD,
                true
        );
        dot.setGravity(Gravity.CENTER);
        cell.addView(dot);

        GridLayout.LayoutParams params =
                new GridLayout.LayoutParams();

        params.width = 0;
        params.height = dp(52);
        params.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1,
                1f
        );

        params.setMargins(dp(1), dp(1), dp(1), dp(1));

        grid.addView(cell, params);

        return cell;
    }

    private boolean hasEvents(String date) {
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM timeline_events " +
                "WHERE is_deleted=0 AND " +
                "event_date<=? AND " +
                "(end_date IS NULL OR end_date='' OR end_date>=?)",
                new String[]{date, date}
        );

        boolean result = false;

        if (cursor.moveToFirst()) {
            result = cursor.getInt(0) > 0;
        }

        cursor.close();
        return result;
    }

    private void renderTimeline() {
        addSectionTitle("All events");

        LinearLayout controls = new LinearLayout(activity);
        controls.setOrientation(LinearLayout.VERTICAL);

        searchInput = new EditText(activity);
        searchInput.setSingleLine(true);
        searchInput.setHint("Search events...");
        searchInput.setHintTextColor(AppColors.MUTED);
        searchInput.setTextColor(AppColors.WHITE);
        searchInput.setBackground(
                UiHelper.roundedBackground(
                        AppColors.NAVY_LIGHT,
                        0xFF243753,
                        dp(12),
                        dp(1)
                )
        );
        searchInput.setPadding(dp(12), 0, dp(12), 0);

        controls.addView(
                searchInput,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        addSpace(8);

        Button calendarFilter = smallButton(
                "Calendar: " + selectedCalendar
        );

        calendarFilter.setOnClickListener(v -> chooseCalendar());

        controls.addView(calendarFilter);
        content.addView(controls);

        addSpace(12);
        addEventButton();

        eventContainer = new LinearLayout(activity);
        eventContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(eventContainer);

        searchInput.addTextChangedListener(
                new android.text.TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {
                        loadTimeline(s.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            android.text.Editable s
                    ) {}
                }
        );

        loadTimeline("");
    }

    private void loadTimeline(String query) {
        eventContainer.removeAllViews();

        String sql =
                "SELECT id,title,description,event_date,end_date,calendar_name " +
                "FROM timeline_events WHERE is_deleted=0 " +
                "AND (title LIKE ? OR description LIKE ?)";

        if (!"All".equals(selectedCalendar)) {
            sql += " AND calendar_name=?";
        }

        sql += " ORDER BY event_date ASC, id ASC";

        Cursor cursor;

        if ("All".equals(selectedCalendar)) {
            cursor = db.rawQuery(
                    sql,
                    new String[]{"%" + query + "%", "%" + query + "%"}
            );
        } else {
            cursor = db.rawQuery(
                    sql,
                    new String[]{
                            "%" + query + "%",
                            "%" + query + "%",
                            selectedCalendar
                    }
            );
        }

        addCursorEvents(cursor);
        cursor.close();
    }

    private void loadEvents(String date, boolean unused) {
        eventContainer.removeAllViews();

        Cursor cursor = db.rawQuery(
                "SELECT id,title,description,event_date,end_date,calendar_name " +
                "FROM timeline_events WHERE is_deleted=0 " +
                "AND event_date<=? " +
                "AND (end_date IS NULL OR end_date='' OR end_date>=?) " +
                "ORDER BY event_date ASC",
                new String[]{date, date}
        );

        addCursorEvents(cursor);
        cursor.close();
    }

    private void addCursorEvents(Cursor cursor) {
        if (cursor.getCount() == 0) {
            TextView empty = text(
                    "No events found.",
                    14,
                    AppColors.MUTED,
                    false
            );
            empty.setPadding(0, dp(15), 0, dp(15));
            eventContainer.addView(empty);
            return;
        }

        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            String title = cursor.getString(1);
            String description = cursor.getString(2);
            String start = cursor.getString(3);
            String end = cursor.getString(4);
            String calendar = cursor.getString(5);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));

            card.setBackground(
                    UiHelper.roundedBackground(
                            AppColors.CARD,
                            0xFF243753,
                            dp(13),
                            dp(1)
                    )
            );

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(9);

            eventContainer.addView(card, cardParams);

            TextView name = text(
                    title,
                    16,
                    AppColors.PALE_GOLD,
                    true
            );
            card.addView(name);

            String dateLabel = safeDate(start);

            if (end != null && !end.isEmpty()
                    && !end.equals(start)) {
                dateLabel += " – " + safeDate(end);
            }

            TextView date = text(
                    dateLabel,
                    12,
                    AppColors.GOLD,
                    false
            );
            card.addView(date);

            if (description != null && !description.trim().isEmpty()) {
                TextView desc = text(
                        description,
                        13,
                        AppColors.MUTED,
                        false
                );
                desc.setPadding(0, dp(7), 0, 0);
                card.addView(desc);
            }

            TextView calendarLabel = text(
                    "Calendar: " +
                    (calendar == null ? "General" : calendar),
                    11,
                    AppColors.MUTED,
                    false
            );
            calendarLabel.setPadding(0, dp(7), 0, 0);
            card.addView(calendarLabel);

            LinearLayout actions = new LinearLayout(activity);
            actions.setGravity(Gravity.END);

            Button edit = smallButton("Edit");
            Button delete = smallButton("Delete");

            edit.setOnClickListener(v -> showEventDialog(id));
            delete.setOnClickListener(v -> confirmDelete(id));

            actions.addView(edit);
            actions.addView(delete);

            card.addView(actions);
        }
    }

    private String safeDate(String value) {
        if (value == null || value.isEmpty()) {
            return "Undated";
        }

        try {
            Date date = iso.parse(value);
            return displayFormat.format(date);
        } catch (Exception e) {
            return value;
        }
    }

    private void addEventButton() {
        Button button = smallButton("+ Create event");
        button.setTextColor(AppColors.PALE_GOLD);

        button.setOnClickListener(v -> showEventDialog(-1));

        content.addView(button);
        addSpace(10);
    }

    private void showEventDialog(long eventId) {
        Cursor existing = null;

        String oldTitle = "";
        String oldDescription = "";
        String oldStart = iso.format(selectedDate.getTime());
        String oldEnd = "";
        String oldCalendar = "General";

        if (eventId != -1) {
            existing = db.rawQuery(
                    "SELECT title,description,event_date,end_date,calendar_name " +
                    "FROM timeline_events WHERE id=?",
                    new String[]{String.valueOf(eventId)}
            );

            if (existing.moveToFirst()) {
                oldTitle = value(existing, 0);
                oldDescription = value(existing, 1);
                oldStart = value(existing, 2);
                oldEnd = value(existing, 3);
                oldCalendar = value(existing, 4);
            }
            existing.close();
        }

        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(8));

        EditText titleInput = new EditText(activity);
        titleInput.setSingleLine(true);
        titleInput.setHint("Event title");
        titleInput.setText(oldTitle);
        form.addView(titleInput);

        EditText descriptionInput = new EditText(activity);
        descriptionInput.setHint("Description");
        descriptionInput.setText(oldDescription);
        form.addView(descriptionInput);

        final String[] startDate = {oldStart};
        final String[] endDate = {oldEnd};
        final String[] calendarName = {oldCalendar};

        Button startButton = smallButton(
                "Start: " + safeDate(startDate[0])
        );

        Button endButton = smallButton(
                "End: " +
                (endDate[0].isEmpty()
                        ? "Not set"
                        : safeDate(endDate[0]))
        );

        Button calendarButton = smallButton(
                "Calendar: " + calendarName[0]
        );

        form.addView(startButton);
        form.addView(endButton);
        form.addView(calendarButton);

        startButton.setOnClickListener(v ->
                pickDate(startDate, startButton, "Start")
        );

        endButton.setOnClickListener(v ->
                pickDate(endDate, endButton, "End")
        );

        calendarButton.setOnClickListener(v -> {
            Cursor c = db.rawQuery(
                    "SELECT name FROM calendars WHERE is_deleted=0 ORDER BY name",
                    null
            );

            String[] names = new String[c.getCount()];
            int i = 0;

            while (c.moveToNext()) {
                names[i++] = c.getString(0);
            }
            c.close();

            new AlertDialog.Builder(activity)
                    .setTitle("Choose calendar")
                    .setItems(names, (dialog, which) -> {
                        calendarName[0] = names[which];
                        calendarButton.setText(
                                "Calendar: " + calendarName[0]
                        );
                    })
                    .setNeutralButton("New calendar", (dialog, which) ->
                            showCreateCalendarDialog())
                    .show();
        });

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(eventId == -1 ? "Create event" : "Edit event")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String title = titleInput.getText().toString().trim();

                        if (title.isEmpty()) {
                            titleInput.setError("Enter an event title");
                            return;
                        }

                        if (endDate[0].length() > 0
                                && endDate[0].compareTo(startDate[0]) < 0) {
                            Toast.makeText(
                                    activity,
                                    "End date cannot be before start date.",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("title", title);
                        values.put(
                                "description",
                                descriptionInput.getText().toString().trim()
                        );
                        values.put("event_date", startDate[0]);
                        values.put("end_date", endDate[0]);
                        values.put("calendar_name", calendarName[0]);
                        values.put("updated_at", iso.format(new Date()));

                        if (eventId == -1) {
                            db.insert("timeline_events", null, values);
                        } else {
                            db.update(
                                    "timeline_events",
                                    values,
                                    "id=?",
                                    new String[]{String.valueOf(eventId)}
                            );
                        }

                        dialog.dismiss();
                        render();
                    });
        });

        dialog.show();
    }

    private void pickDate(
            String[] target,
            Button button,
            String label
    ) {
        Calendar calendar = Calendar.getInstance();

        try {
            Date date = iso.parse(target[0]);
            if (date != null) {
                calendar.setTime(date);
            }
        } catch (Exception ignored) {}

        new DatePickerDialog(
                activity,
                (view, year, month, day) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(year, month, day);

                    target[0] = iso.format(chosen.getTime());

                    button.setText(
                            label + ": " + safeDate(target[0])
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void showCreateCalendarDialog() {
        EditText input = new EditText(activity);
        input.setHint("Calendar name");

        new AlertDialog.Builder(activity)
                .setTitle("New calendar")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) return;

                    ContentValues values = new ContentValues();
                    values.put("name", name);
                    values.put("description", "");
                    values.put("color", "#D6A64B");
                    values.put("is_default", 0);

                    long result = db.insert("calendars", null, values);

                    if (result == -1) {
                        Toast.makeText(
                                activity,
                                "A calendar with that name already exists.",
                                Toast.LENGTH_SHORT
                        ).show();
                    } else {
                        selectedCalendar = name;
                        render();
                    }
                })
                .show();
    }

    private void chooseCalendar() {
        Cursor c = db.rawQuery(
                "SELECT name FROM calendars WHERE is_deleted=0 ORDER BY name",
                null
        );

        String[] names = new String[c.getCount() + 1];
        names[0] = "All";

        int i = 1;
        while (c.moveToNext()) {
            names[i++] = c.getString(0);
        }
        c.close();

        new AlertDialog.Builder(activity)
                .setTitle("Filter calendar")
                .setItems(names, (dialog, which) -> {
                    selectedCalendar = names[which];
                    render();
                })
                .setNeutralButton("Manage calendars", (dialog, which) ->
                        showCreateCalendarDialog())
                .show();
    }

    private void confirmDelete(long id) {
        new AlertDialog.Builder(activity)
                .setTitle("Delete event?")
                .setMessage("This event will be moved to the deleted state.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    ContentValues values = new ContentValues();
                    values.put("is_deleted", 1);

                    db.update(
                            "timeline_events",
                            values,
                            "id=?",
                            new String[]{String.valueOf(id)}
                    );

                    render();
                })
                .show();
    }

    private String value(Cursor cursor, int index) {
        String result = cursor.getString(index);
        return result == null ? "" : result;
    }

    private void addSectionTitle(String value) {
        TextView heading = text(
                value,
                17,
                AppColors.PALE_GOLD,
                true
        );
        heading.setPadding(0, dp(4), 0, dp(10));
        content.addView(heading);
    }

    private Button smallButton(String value) {
        Button button = new Button(activity);
        button.setText(value);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(AppColors.WHITE);
        button.setBackground(
                UiHelper.roundedBackground(
                        AppColors.CARD,
                        0xFF243753,
                        dp(10),
                        dp(1)
                )
        );
        return button;
    }

    private TextView text(
            String value,
            float size,
            int color,
            boolean bold
    ) {
        TextView view = UiHelper.text(
                activity,
                value,
                size,
                color,
                bold
        );
        return view;
    }

    private void addSpace(int height) {
        View space = new View(activity);
        content.addView(
                space,
                new LinearLayout.LayoutParams(-1, dp(height))
        );
    }

    private int dp(float value) {
        return UiHelper.dp(activity, value);
    }
}
