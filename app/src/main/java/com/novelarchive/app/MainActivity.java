
package com.novelarchive.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import com.novelarchive.app.database.DatabaseManager;
import com.novelarchive.app.screens.home.HomePage;
import com.novelarchive.app.screens.universe.UniversePage;
import com.novelarchive.app.screens.novel.NovelPage;
import com.novelarchive.app.screens.novel.NovelWorkspacePage;
import com.novelarchive.app.screens.universe.UniverseDetailPage;
import com.novelarchive.app.screens.calendar.CalendarPage;
import com.novelarchive.app.utils.AppColors;
import com.novelarchive.app.utils.UiHelper;

public class MainActivity extends Activity {

    private static final int IMAGE_PICK_REQUEST = 4102;

    private FrameLayout root;
    private FrameLayout pageContainer;
    private View bottomNavigation;

    private HomePage homePage;
    private UniversePage universePage;
    private NovelPage novelPage;
    private UniverseDetailPage universeDetailPage;
    private NovelWorkspacePage novelWorkspacePage;
    private CalendarPage calendarPage;

    private OnBackInvokedCallback backCallback;

    private String currentPage = "Home";
    private boolean workspaceOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        DatabaseManager.getInstance(this).getWritable();

        if (getActionBar() != null) {
            getActionBar().hide();
        }

        getWindow().setStatusBarColor(AppColors.NAVY);
        getWindow().setNavigationBarColor(AppColors.NAVY);

        root = new FrameLayout(this);
        root.setBackgroundColor(AppColors.NAVY);

        pageContainer = new FrameLayout(this);

        FrameLayout.LayoutParams contentParams =
                new FrameLayout.LayoutParams(-1, -1);

        contentParams.bottomMargin = dp(88);
        root.addView(pageContainer, contentParams);

        setContentView(root);

        buildBottomNavigation();
        showHomePage();
        registerBackCallback();
    }

    private void buildBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(5), dp(6), dp(5), dp(6));

        nav.setBackground(
                UiHelper.roundedBackground(
                        0xFF091932,
                        0xFF243753,
                        dp(22),
                        dp(1)
                )
        );

        nav.setElevation(dp(14));

        String[] labels = {
                "Home", "Novel", "Search", "Universe", "Calendar"
        };

        String[] icons = {
                "⌂", "▤", "⌕", "◎", "▦"
        };

        for (int i = 0; i < labels.length; i++) {
            final String label = labels[i];

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(3), 0, dp(3));

            boolean selected = label.equals(currentPage);

            TextView icon = new TextView(this);
            icon.setText(icons[i]);
            icon.setTextSize(21);
            icon.setGravity(Gravity.CENTER);
            icon.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            icon.setTextColor(
                    selected ? AppColors.GOLD : AppColors.MUTED
            );

            TextView name = new TextView(this);
            name.setText(label);
            name.setTextSize(10);
            name.setGravity(Gravity.CENTER);
            name.setTextColor(
                    selected ? AppColors.PALE_GOLD : AppColors.MUTED
            );

            name.setTypeface(
                    Typeface.DEFAULT,
                    selected ? Typeface.BOLD : Typeface.NORMAL
            );

            item.addView(icon);
            item.addView(name);

            item.setOnClickListener(v -> navigateTo(label));

            nav.addView(item,
                    new LinearLayout.LayoutParams(0, -1, 1f));
        }

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        -1, dp(66), Gravity.BOTTOM
                );

        params.setMargins(dp(15), 0, dp(15), dp(12));

        bottomNavigation = nav;
        root.addView(nav, params);
    }

    private void navigateTo(String destination) {
        workspaceOpen = false;
        novelWorkspacePage = null;

        if ("Home".equals(destination)) {
            showHomePage();
        } else if ("Universe".equals(destination)) {
            showUniversePage();
        } else if ("Novel".equals(destination)) {
            showNovelPage();
        } else if ("Calendar".equals(destination)) {
            showCalendarPage();
        }

        refreshNavigation();
    }

    private void refreshNavigation() {
        if (bottomNavigation == null || root == null) return;

        bottomNavigation.setVisibility(
                workspaceOpen ? View.GONE : View.VISIBLE
        );

        if (!workspaceOpen) {
            root.removeView(bottomNavigation);
            buildBottomNavigation();
        }
    }

    private void showHomePage() {
        currentPage = "Home";
        workspaceOpen = false;

        homePage = new HomePage(this);

        pageContainer.removeAllViews();
        pageContainer.addView(
                homePage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void showUniversePage() {
        currentPage = "Universe";
        workspaceOpen = false;

        universePage = new UniversePage(this);

        pageContainer.removeAllViews();
        pageContainer.addView(
                universePage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void showNovelPage() {
        currentPage = "Novel";
        workspaceOpen = false;
        novelWorkspacePage = null;

        novelPage = new NovelPage(this);

        pageContainer.removeAllViews();
        pageContainer.addView(
                novelPage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void showCalendarPage() {
        currentPage = "Calendar";
        workspaceOpen = false;
        novelWorkspacePage = null;

        calendarPage = new CalendarPage(this);

        pageContainer.removeAllViews();
        pageContainer.addView(
                calendarPage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void pickUniverseImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivityForResult(intent, IMAGE_PICK_REQUEST);
    }

    public void showUniverseDetail(long universeId) {
        currentPage = "Universe";
        workspaceOpen = false;

        universeDetailPage = new UniverseDetailPage(this, universeId);

        pageContainer.removeAllViews();
        pageContainer.addView(
                universeDetailPage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void createNovelForUniverse(long universeId) {
        currentPage = "Novel";
        workspaceOpen = false;

        novelPage = new NovelPage(this);

        pageContainer.removeAllViews();
        pageContainer.addView(novelPage.createView());

        novelPage.createNovelForUniverse(universeId);
        refreshNavigation();
    }

    public void openNovel(long novelId) {
        currentPage = "Novel";
        workspaceOpen = true;

        novelWorkspacePage = new NovelWorkspacePage(this, novelId);

        pageContainer.removeAllViews();
        pageContainer.addView(
                novelWorkspacePage.createView(),
                new FrameLayout.LayoutParams(-1, -1)
        );

        refreshNavigation();
    }

    public void closeNovelWorkspace() {
        workspaceOpen = false;
        novelWorkspacePage = null;
        showNovelPage();
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == IMAGE_PICK_REQUEST
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null
                && universePage != null) {

            universePage.onImagePicked(data.getData());

        } else if (requestCode == NovelPage.REQUEST_COVER_IMAGE
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null
                && novelPage != null) {

            novelPage.onImagePicked(data.getData());
        }
    }

    private void handleAppBack() {
        if (workspaceOpen) {
            closeNovelWorkspace();
            return;
        }

        if ("Novel".equals(currentPage)
                || "Universe".equals(currentPage)
                || "Calendar".equals(currentPage)) {
            showHomePage();
            return;
        }

        if (homePage != null && homePage.handleBackPressed()) {
            return;
        }

        finish();
    }

    private void registerBackCallback() {
        if (Build.VERSION.SDK_INT >= 33) {
            backCallback = this::handleAppBack;

            getOnBackInvokedDispatcher()
                    .registerOnBackInvokedCallback(
                            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                            backCallback
                    );
        }
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            getOnBackInvokedDispatcher()
                    .unregisterOnBackInvokedCallback(backCallback);
        }

        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        handleAppBack();
    }

    private int dp(float value) {
        return UiHelper.dp(this, value);
    }
}
