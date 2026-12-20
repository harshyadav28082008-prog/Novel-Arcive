
package com.novelarchive.app.screens.home;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.novelarchive.app.utils.AppColors;
import com.novelarchive.app.utils.UiHelper;

public class HomePage {

    private final Activity activity;

    private FrameLayout root;
    private FrameLayout menuLayer;
    private TextView plusButton;

    private boolean menuOpen = false;
    private boolean personalShowcase = false;

    private final String[] menuTitles = {
            "Name Bank",
            "Timeline",
            "Notes",
            "Ideas",
            "About"
    };

    private final String[] menuIcons = {
            "Aa", "◷", "▤", "✧", "ⓘ"
    };

    public HomePage(Activity activity) {
        this.activity = activity;
    }

    public View createView() {

        root = new FrameLayout(activity);
        root.setBackgroundColor(AppColors.NAVY);

        buildScreen();

        return root;
    }

    private void buildScreen() {

        root.removeAllViews();

        FrameLayout contentFrame = new FrameLayout(activity);

        root.addView(contentFrame, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);

        scroll.setPadding(0, 0, 0, dp(155));

        contentFrame.addView(scroll, new FrameLayout.LayoutParams(
                -1, -1
        ));

        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        page.setPadding(
                dp(20),
                dp(22),
                dp(20),
                dp(35)
        );

        scroll.addView(page);

        addShowcase(page);
        addRecentCards(page);

        addSemiCircularMenu();
    }

    // TOP SHOWCASE BANNER

    private void addShowcase(LinearLayout page) {

        int screenHeight = (int) (
                activity.getResources().getDisplayMetrics().heightPixels /
                activity.getResources().getDisplayMetrics().density
        );

        int bannerHeight = Math.max(
                dp(230),
                Math.min(dp(370), (int) (screenHeight * 0.32f))
        );

        FrameLayout banner = new FrameLayout(activity);

        banner.setBackground(
                panelBackground(AppColors.CARD, AppColors.GOLD, 26)
        );

        banner.setElevation(dp(10));
        banner.setClipToOutline(true);

        View glow = new View(activity);

        GradientDrawable glowDrawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {
                        Color.rgb(34, 62, 100),
                        AppColors.CARD,
                        AppColors.NAVY
                }
        );

        glowDrawable.setCornerRadius(dp(26));
        glow.setBackground(glowDrawable);

        banner.addView(glow, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);

        content.setPadding(
                dp(25),
                dp(23),
                dp(25),
                dp(23)
        );

        banner.addView(content, new FrameLayout.LayoutParams(-1, -1));

        TextView eyebrow = text(
                "YOUR CREATIVE WORKSPACE",
                10,
                AppColors.GOLD,
                true
        );

        eyebrow.setLetterSpacing(0.18f);
        content.addView(eyebrow);

        TextView title = text(
                "NOVEL ARCHIVE",
                29,
                AppColors.PALE_GOLD,
                true
        );

        title.setLetterSpacing(0.07f);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(-1, -2);

        titleParams.topMargin = dp(10);
        content.addView(title, titleParams);

        View divider = new View(activity);
        divider.setBackgroundColor(Color.rgb(92, 91, 82));

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(dp(55), dp(2));

        dividerParams.topMargin = dp(15);
        dividerParams.bottomMargin = dp(13);

        content.addView(divider, dividerParams);

        TextView headline = text(
                personalShowcase
                        ? "Your worlds,\nyour words."
                        : "A home for\nevery story.",
                25,
                AppColors.WHITE,
                true
        );

        headline.setLineSpacing(dp(3), 1f);
        content.addView(headline);

        TextView description = text(
                personalShowcase
                        ? "Your personal creative collection."
                        : "Novels, characters, universes and ideas — all in one place.",
                13,
                AppColors.MUTED,
                false
        );

        description.setLineSpacing(dp(3), 1.05f);

        LinearLayout.LayoutParams descriptionParams =
                new LinearLayout.LayoutParams(-1, -2);

        descriptionParams.topMargin = dp(12);
        content.addView(description, descriptionParams);

        TextView switcher = text(
                personalShowcase
                        ? "DEFAULT SHOWCASE  ↗"
                        : "PERSONAL SHOWCASE  ↗",
                10,
                AppColors.PALE_GOLD,
                true
        );

        switcher.setLetterSpacing(0.04f);
        switcher.setPadding(0, dp(12), 0, dp(5));

        switcher.setOnClickListener(v -> {
            personalShowcase = !personalShowcase;
            buildScreen();
        });

        LinearLayout.LayoutParams switchParams =
                new LinearLayout.LayoutParams(-2, -2);

        switchParams.topMargin = dp(7);
        content.addView(switcher, switchParams);

        // Preserve the existing 40dp breathing space above the banner.
        View topSpacing = new View(activity);

        LinearLayout.LayoutParams topSpacingParams =
                new LinearLayout.LayoutParams(1, dp(40));

        page.addView(topSpacing, topSpacingParams);

        LinearLayout.LayoutParams bannerParams =
                new LinearLayout.LayoutParams(-1, bannerHeight);

        bannerParams.bottomMargin = dp(27);

        page.addView(banner, bannerParams);
    }

    // RECENTLY OPENED NOVELS AND UNIVERSES

    private void addRecentCards(LinearLayout page) {

        TextView heading = text(
                "RECENTLY OPENED",
                12,
                AppColors.GOLD,
                true
        );

        heading.setLetterSpacing(0.14f);
        page.addView(heading);

        LinearLayout columns = new LinearLayout(activity);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setGravity(Gravity.TOP);

        LinearLayout.LayoutParams columnsParams =
                new LinearLayout.LayoutParams(-1, -2);

        columnsParams.topMargin = dp(15);
        page.addView(columns, columnsParams);

        LinearLayout novelsColumn = createRecentColumn(
                "NOVELS",
                "▤",
                true
        );

        LinearLayout universesColumn = createRecentColumn(
                "UNIVERSES",
                "◎",
                false
        );

        LinearLayout.LayoutParams leftParams =
                new LinearLayout.LayoutParams(0, -2, 1f);

        leftParams.setMargins(0, 0, dp(7), 0);
        columns.addView(novelsColumn, leftParams);

        LinearLayout.LayoutParams rightParams =
                new LinearLayout.LayoutParams(0, -2, 1f);

        rightParams.setMargins(dp(7), 0, 0, 0);
        columns.addView(universesColumn, rightParams);
    }

    private LinearLayout createRecentColumn(
            String heading,
            String icon,
            boolean novels
    ) {

        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);

        column.setPadding(
                dp(13),
                dp(15),
                dp(13),
                dp(15)
        );

        column.setBackground(
                panelBackground(
                        AppColors.NAVY_LIGHT,
                        Color.rgb(49, 70, 101),
                        21
                )
        );

        column.setElevation(dp(6));

        LinearLayout headingRow = new LinearLayout(activity);
        headingRow.setOrientation(LinearLayout.HORIZONTAL);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView symbol = text(
                icon,
                20,
                AppColors.GOLD,
                true
        );

        headingRow.addView(symbol);

        TextView title = text(
                heading,
                11,
                AppColors.PALE_GOLD,
                true
        );

        title.setLetterSpacing(0.04f);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(0, -2, 1f);

        titleParams.leftMargin = dp(7);
        headingRow.addView(title, titleParams);

        column.addView(headingRow);

        View divider = new View(activity);
        divider.setBackgroundColor(Color.rgb(48, 65, 91));

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));

        dividerParams.topMargin = dp(13);
        dividerParams.bottomMargin = dp(12);

        column.addView(divider, dividerParams);

        LinearLayout recentItems = new LinearLayout(activity);
        recentItems.setOrientation(LinearLayout.VERTICAL);

        TextView empty = text(
                novels
                        ? "No recent novels yet."
                        : "No recent universes yet.",
                11,
                AppColors.MUTED,
                false
        );

        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(3), dp(20), dp(3), dp(20));

        recentItems.addView(empty);
        column.addView(recentItems);

        TextView viewAll = text(
                "VIEW ALL  ›",
                10,
                AppColors.GOLD,
                true
        );

        viewAll.setGravity(Gravity.CENTER);
        viewAll.setPadding(0, dp(12), 0, dp(5));

        viewAll.setOnClickListener(v -> {
    if (novels) {
        showMessage("Novel section will be implemented later.");
    } else {
        ((com.novelarchive.app.MainActivity) activity)
                .showUniversePage();
    }
});
        column.addView(viewAll);

        TextView create = text(
                "+  CREATE",
                10,
                AppColors.NAVY,
                true
        );

        create.setGravity(Gravity.CENTER);
        create.setPadding(dp(5), dp(10), dp(5), dp(10));

        create.setBackground(
                panelBackground(
                        AppColors.GOLD,
                        AppColors.GOLD,
                        25
                )
        );

        create.setOnClickListener(v -> {
    if (novels) {
        showMessage(
                "Novel creation will be implemented next."
        );
    } else {
        ((com.novelarchive.app.MainActivity) activity)
                .showUniversePage();
    }
});

        LinearLayout.LayoutParams createParams =
                new LinearLayout.LayoutParams(-1, -2);

        createParams.topMargin = dp(12);
        column.addView(create, createParams);

        return column;
    }

    // MAIN BOTTOM NAVIGATION

    private void addBottomNavigation() {

        LinearLayout nav = new LinearLayout(activity);

        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(5), dp(7), dp(5), dp(7));

        nav.setBackground(
                panelBackground(
                        Color.rgb(9, 25, 52),
                        Color.rgb(36, 55, 83),
                        22
                )
        );

        nav.setElevation(dp(14));

        String[] labels = {
                "Home",
                "Novel",
                "Search",
                "Universe",
                "Calendar"
        };

        String[] icons = {
                "⌂",
                "▤",
                "⌕",
                "◎",
                "▦"
        };

        for (int i = 0; i < labels.length; i++) {

            final String label = labels[i];

            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(3), 0, dp(3));

            TextView icon = text(
                    icons[i],
                    21,
                    i == 0 ? AppColors.GOLD : AppColors.MUTED,
                    true
            );

            icon.setGravity(Gravity.CENTER);

            TextView name = text(
                    labels[i],
                    10,
                    i == 0 ? AppColors.PALE_GOLD : AppColors.MUTED,
                    i == 0
            );

            name.setGravity(Gravity.CENTER);

            item.addView(icon);
            item.addView(name);

            item.setOnClickListener(v -> {

    if ("Universe".equals(label)) {

        ((com.novelarchive.app.MainActivity) activity)
                .showUniversePage();

    } else if (!"Home".equals(label)) {

        showMessage(
                label + " module will be implemented in a later stage."
        );
    }
});
            
            LinearLayout.LayoutParams itemParams =
                    new LinearLayout.LayoutParams(0, -1, 1f);

            nav.addView(item, itemParams);
        }

        FrameLayout.LayoutParams navParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(66),
                        Gravity.BOTTOM
                );

        navParams.setMargins(dp(15), 0, dp(15), dp(30));

        root.addView(nav, navParams);
    }

    // SEMICIRCULAR SECONDARY MENU

    private void addSemiCircularMenu() {

        menuLayer = new FrameLayout(activity);
        menuLayer.setVisibility(View.GONE);

        root.addView(
                menuLayer,
                new FrameLayout.LayoutParams(-1, -1)
        );

        View dim = new View(activity);
        dim.setBackgroundColor(0x99030B19);
        dim.setOnClickListener(v -> closeMenu());

        menuLayer.addView(
                dim,
                new FrameLayout.LayoutParams(-1, -1)
        );

        SemiCircleView semiCircle = new SemiCircleView();

        FrameLayout.LayoutParams semiParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(165),
                        Gravity.BOTTOM
                );

        semiParams.setMargins(dp(25), 0, dp(25), dp(90));

        menuLayer.addView(semiCircle, semiParams);

        float radius = Math.min(
                dp(170),
                activity.getResources().getDisplayMetrics().widthPixels * 0.42f
        );

        float[] angles = {
                205f, 232.5f, 270f, 307.5f, 335f
        };

        for (int i = 0; i < menuTitles.length; i++) {

            final String title = menuTitles[i];

            TextView option = new TextView(activity);

            option.setText(menuIcons[i] + "\n" + menuTitles[i]);
            option.setTextColor(AppColors.PALE_GOLD);
            option.setTextSize(10);
            option.setGravity(Gravity.CENTER);
            option.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

            GradientDrawable optionBackground =
                new GradientDrawable();
        
        optionBackground.setColor(0xA61B3152);
        optionBackground.setCornerRadius(dp(50));
        
        option.setBackground(optionBackground);

            option.setElevation(dp(9));

            FrameLayout.LayoutParams optionParams =
                    new FrameLayout.LayoutParams(
                            dp(70),
                            dp(70),
                            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                    );

            optionParams.bottomMargin = dp(145);

            double radians = Math.toRadians(angles[i]);

            float x = (float) Math.cos(radians) * radius;
            float y = (float) Math.sin(radians) * radius;

            option.setTranslationX(x);
            option.setTranslationY(y);

            option.setScaleX(0.2f);
            option.setScaleY(0.2f);
            option.setAlpha(0f);

            option.setOnClickListener(v -> {
                closeMenu();
                openSecondaryPage(title);
            });

            menuLayer.addView(option, optionParams);
        }

        plusButton = new TextView(activity);

        plusButton.setText("+");
        plusButton.setTextColor(AppColors.NAVY);
        plusButton.setTextSize(32);
        plusButton.setGravity(Gravity.CENTER);
        plusButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        plusButton.setBackground(
                panelBackground(
                        AppColors.GOLD,
                        AppColors.PALE_GOLD,
                        50
                )
        );

        plusButton.setElevation(dp(17));

        plusButton.setOnClickListener(v -> {
            if (menuOpen) {
                closeMenu();
            } else {
                openMenu();
            }
        });

        FrameLayout.LayoutParams plusParams =
                new FrameLayout.LayoutParams(
                        dp(59),
                        dp(59),
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                );

        plusParams.bottomMargin = dp(108);

        root.addView(plusButton, plusParams);
    }

    
private class SemiCircleView extends View {

    private final Paint fillPaint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    public SemiCircleView() {
        super(activity);

        // Soft translucent navy, without a border.
        fillPaint.setColor(0xB30B1D3A);
        fillPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();

        Path path = new Path();

        path.moveTo(0, h);

        path.cubicTo(
                0, h * 0.30f,
                w * 0.22f, 0,
                w * 0.5f, 0
        );

        path.cubicTo(
                w * 0.78f, 0,
                w, h * 0.30f,
                w, h
        );

        path.close();

        canvas.drawPath(path, fillPaint);
    }
}


    private void openMenu() {

        menuOpen = true;
        menuLayer.setVisibility(View.VISIBLE);

        plusButton.animate()
                .rotation(45f)
                .setDuration(200)
                .start();

        for (int i = 2; i < menuLayer.getChildCount(); i++) {

            View option = menuLayer.getChildAt(i);

            option.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(
                            new AccelerateDecelerateInterpolator()
                    )
                    .start();
        }
    }

    private void closeMenu() {

        if (!menuOpen) return;

        menuOpen = false;

        plusButton.animate()
                .rotation(0f)
                .setDuration(180)
                .start();

        for (int i = 2; i < menuLayer.getChildCount(); i++) {

            View option = menuLayer.getChildAt(i);

            option.animate()
                    .alpha(0f)
                    .scaleX(0.2f)
                    .scaleY(0.2f)
                    .setDuration(160)
                    .start();
        }

        menuLayer.postDelayed(() -> {
            if (!menuOpen) {
                menuLayer.setVisibility(View.GONE);
            }
        }, 170);
    }

    // SECONDARY DESTINATIONS

    private void openSecondaryPage(String title) {

    if ("Universe".equals(title)) {

        ((com.novelarchive.app.MainActivity) activity)
                .showUniversePage();

        return;
    }

    showMessage(
            title + " section selected. Its page will be developed separately."
    );
}

    // BACK BUTTON SUPPORT

    public boolean handleBackPressed() {

        if (menuOpen) {
            closeMenu();
            return true;
        }

        return false;
    }

    // COMMON UI HELPERS

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView t = UiHelper.text(
                activity,
                value,
                size,
                color,
                bold
        );

        t.setIncludeFontPadding(true);

        return t;
    }

    private GradientDrawable panelBackground(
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
