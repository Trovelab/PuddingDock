package com.trovelab.puddingdock.viewdemo;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.trovelab.puddingdock.navigation.view.DockItem;
import com.trovelab.puddingdock.navigation.view.DockItemBadge;
import com.trovelab.puddingdock.navigation.view.DockStyleBuilder;
import com.trovelab.puddingdock.navigation.view.NavigationDockView;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java + XML sample. A plain Activity hosts the native dock; the layout
 * defines appearance and initial destinations, and the Activity handles
 * listeners, badges, and the bottom content inset.
 */
public class MainActivity extends Activity {

    private static final String STATE_SELECTED_INDEX = "selected_index";

    private ScrollView contentScroll;
    private TextView pageTitle;
    private TextView pageBody;
    private NavigationDockView navigationDock;
    private String[] pageTitles;
    private String[] pageBodies;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        updateSystemBarAppearance();
        setContentView(R.layout.activity_main);

        contentScroll = findViewById(R.id.content_scroll);
        pageTitle = findViewById(R.id.page_title);
        pageBody = findViewById(R.id.page_body);
        navigationDock = findViewById(R.id.navigation_dock);
        pageTitles = getResources().getStringArray(R.array.view_demo_titles);
        pageBodies = getResources().getStringArray(R.array.view_demo_bodies);

        // XML provides the base style. DockStyleBuilder lets Java change only
        // the values it needs, using dp/sp floats and Android color integers.
        navigationDock.setDockStyle(new DockStyleBuilder(navigationDock.getDockStyle())
                .accentColor(getColor(R.color.viewdemo_accent))
                .build());

        // XML already provides the initial destinations through app:dockLabels
        // / app:dockIcons. Replace one of them here to demonstrate the
        // Java-side DockItem.Builder and badge APIs.
        List<DockItem> items = new ArrayList<>(navigationDock.getDestinations());
        if (items.size() > 1) {
            DockItem search = items.get(1);
            items.set(1, new DockItem.Builder(search.getIconRes(), search.getLabel())
                    .badge(new DockItemBadge(12, getColor(R.color.viewdemo_badge)))
                    .selectedIconRes(search.getSelectedIconRes())
                    .tinted(search.getTinted())
                    .build());
            navigationDock.setDestinations(items);
        }

        if (savedInstanceState != null) {
            navigationDock.setSelectedIndex(
                    savedInstanceState.getInt(STATE_SELECTED_INDEX, 0)
            );
        }

        navigationDock.setOnDestinationSelectedListener(this::openPage);
        navigationDock.setOnDestinationReselectedListener(
                index -> contentScroll.smoothScrollTo(0, 0)
        );

        // Reserve bottom space based on the dock's actual size; apply the top
        // inset here as well.
        ViewCompat.setOnApplyWindowInsetsListener(contentScroll, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            int horizontal = dp(24);
            view.setPadding(
                    horizontal,
                    bars.top + dp(24),
                    horizontal,
                    navigationDock.getDockInsetPx() + dp(32)
            );
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(contentScroll);

        showPage(navigationDock.getSelectedIndex());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (navigationDock != null) {
            outState.putInt(STATE_SELECTED_INDEX, navigationDock.getSelectedIndex());
        }
    }

    private void openPage(int index) {
        showPage(index);
        contentScroll.smoothScrollTo(0, 0);
    }

    private void showPage(int index) {
        if (pageTitles.length == 0 || pageBodies.length == 0) {
            return;
        }
        int safeIndex = Math.max(0, Math.min(index, Math.min(
                pageTitles.length,
                pageBodies.length
        ) - 1));
        pageTitle.setText(pageTitles[safeIndex]);
        pageBody.setText(pageBodies[safeIndex]);
    }

    private void updateSystemBarAppearance() {
        int nightMode = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        boolean dark = nightMode == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        );
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
