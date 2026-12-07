package com.example.movi;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.movi.auth.AuthFlow;
import com.example.movi.listing.SearchFaults;
import com.example.movi.listing.SearchFlow;
import com.example.movi.ui.components.BottomBarView;
import com.example.movi.ui.components.BottomBarView.Tab;
import com.example.movi.ui.components.MoviViews;
import com.example.movi.ui.components.MoviViews.TextRole;

public class MainActivity extends AppCompatActivity {
    private Tab selectedTab = Tab.HOME;
    private BottomBarView bottomBar;
    private FrameLayout content;
    private View placeholder;
    private SearchFlow searchFlow;
    private AuthFlow authFlow;
    private boolean startupAuth;
    private Bundle listingState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(night != Configuration.UI_MODE_NIGHT_YES);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (root, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            root.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        if (savedInstanceState != null) {
            selectedTab = Tab.valueOf(savedInstanceState.getString("tab", Tab.HOME.name()));
            listingState = savedInstanceState.getBundle("listings");
        }
        content = findViewById(R.id.tab_content);
        bottomBar = findViewById(R.id.bottom_bar);
        placeholder = createPlaceholder();
        content.addView(placeholder, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        bottomBar.setOnTabSelectedListener(tab -> {
            if (tab == Tab.PROFILE) openAuth(null, false);
            else showTab(tab);
        });
        showTab(selectedTab);
        if (savedInstanceState == null) {
            openAuth(null, true);
        } else if (savedInstanceState.containsKey("auth")) {
            openAuth(savedInstanceState.getBundle("auth"), savedInstanceState.getBoolean("startupAuth"));
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (authFlow != null) authFlow.goBack();
                else if (selectedTab == Tab.SEARCH && searchFlow != null) searchFlow.goBack();
                else if (selectedTab != Tab.HOME) showTab(Tab.HOME);
                else finish();
            }
        });
    }

    private void openAuth(Bundle state, boolean startup) {
        if (authFlow != null) return;
        startupAuth = startup;
        View view = getCurrentFocus();
        if (view != null) {
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
        content.setVisibility(View.INVISIBLE);
        bottomBar.setVisibility(View.GONE);
        authFlow = new AuthFlow(this, startup ? this::finish : this::closeAuth, this::returnFromAuth, state,
                getIntent().getStringExtra("uc01_case"));
        FrameLayout root = findViewById(R.id.main);
        root.addView(authFlow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void closeAuth() {
        FrameLayout root = findViewById(R.id.main);
        root.removeView(authFlow);
        authFlow = null;
        startupAuth = false;
        content.setVisibility(View.VISIBLE);
        bottomBar.setVisibility(View.VISIBLE);
        bottomBar.setSelectedTab(selectedTab);
    }

    private void returnFromAuth() {
        closeAuth();
        if (selectedTab == Tab.SEARCH) return;
        showTab(Tab.SEARCH);
        searchFlow.openListings();
    }

    private void showTab(Tab tab) {
        selectedTab = tab;
        bottomBar.setSelectedTab(tab);
        boolean search = tab == Tab.SEARCH;
        if (search && searchFlow == null) {
            String failures = (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                    ? getIntent().getStringExtra("uc11_failure") : null;
            searchFlow = new SearchFlow(this, () -> showTab(Tab.HOME), listingState, new SearchFaults(failures));
            content.addView(searchFlow, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            if (listingState == null) {
                searchFlow.acceptComparison(getIntent().getStringExtra("uc11_make"),
                        getIntent().getStringExtra("uc11_model"), getIntent().getStringExtra("uc11_generation"),
                        getIntent().getStringExtra("uc11_trim"));
            }
        }
        placeholder.setVisibility(search ? View.GONE : View.VISIBLE);
        if (searchFlow != null) searchFlow.setVisibility(search ? View.VISIBLE : View.GONE);
    }

    private View createPlaceholder() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(0, 0, 0, MoviViews.dp(this, 72));
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.movi_empty_result);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int imageSize = MoviViews.dp(this, 128);
        panel.addView(image, new LinearLayout.LayoutParams(imageSize, imageSize));
        TextView title = MoviViews.text(this, getString(R.string.movi_preparing), TextRole.SECTION_TITLE, MoviViews.color(this, R.color.movi_text));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = MoviViews.dp(this, 12);
        panel.addView(title, titleParams);
        return panel;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("tab", selectedTab.name());
        outState.putBundle("listings", searchFlow == null ? listingState : searchFlow.save());
        if (authFlow != null) {
            outState.putBundle("auth", authFlow.save());
            outState.putBoolean("startupAuth", startupAuth);
        }
    }

    @Override
    protected void onDestroy() {
        if (searchFlow != null) searchFlow.dispose();
        super.onDestroy();
    }
}
