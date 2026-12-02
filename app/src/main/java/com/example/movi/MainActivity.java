package com.example.movi;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DimenRes;
import androidx.annotation.StyleRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.movi.ui.components.BottomBarView;
import com.example.movi.ui.components.BottomBarView.Tab;

public class MainActivity extends AppCompatActivity {
    private Tab selectedTab = Tab.SEARCH;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(!isDarkMode());
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        content = findViewById(R.id.icon_gallery);
        if (savedInstanceState != null) {
            selectedTab = Tab.valueOf(savedInstanceState.getString("tab", Tab.SEARCH.name()));
        }
        BottomBarView bottomBar = findViewById(R.id.bottom_bar);
        bottomBar.setSelectedTab(selectedTab);
        bottomBar.setOnTabSelectedListener(tab -> {
            selectedTab = tab;
            bottomBar.setSelectedTab(tab);
        });
        addIconGallery();
    }

    @Override
    protected void onSaveInstanceState(@androidx.annotation.NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("tab", selectedTab.name());
    }

    private void addIconGallery() {
        TextView heading = label("MOVI 에셋", R.style.TextAppearance_Movi_Title,
                R.dimen.movi_title_line_height);
        ViewCompat.setAccessibilityHeading(heading, true);
        addToGallery(heading, R.dimen.movi_space_24);
        addThemeToggle();
        addGalleryImage(R.drawable.movi_app_icon, R.string.movi_app_icon_description, 128);
        addGalleryImage(R.drawable.movi_wordmark, R.string.movi_wordmark_description, 96);
        ImageView wordmarkOnDark = addGalleryImage(
                R.drawable.movi_wordmark_on_dark, R.string.movi_wordmark_on_dark_description, 96);
        wordmarkOnDark.setBackgroundColor(color(R.color.movi_brand_dark_surface));
        addGalleryImage(R.drawable.movi_empty_result, R.string.movi_empty_result_description, 128);

        addIconGroup("조작 아이콘 · 20dp", new String[]{
                "뒤로", "닫기", "검색", "입력 지우기", "선택", "다음", "펼치기",
                "필터", "도움말", "주의", "다시 시도", "확인 시각", "비교", "비용"
        }, new int[]{
                R.drawable.ic_movi_back, R.drawable.ic_movi_close, R.drawable.ic_movi_search,
                R.drawable.ic_movi_clear, R.drawable.ic_movi_check, R.drawable.ic_movi_next,
                R.drawable.ic_movi_expand, R.drawable.ic_movi_filter, R.drawable.ic_movi_help,
                R.drawable.ic_movi_warning, R.drawable.ic_movi_retry, R.drawable.ic_movi_checked_at,
                R.drawable.ic_movi_compare, R.drawable.ic_movi_cost
        });

        addIconGroup("차량 정보 및 메뉴 아이콘 · 24dp", new String[]{
                "차량", "연식", "주행거리", "연료", "차량 사진", "가격", "정렬", "자료 출처", "마이페이지"
        }, new int[]{
                R.drawable.ic_movi_vehicle, R.drawable.ic_movi_year, R.drawable.ic_movi_mileage,
                R.drawable.ic_movi_fuel, R.drawable.ic_movi_vehicle_photo, R.drawable.ic_movi_price,
                R.drawable.ic_movi_sort, R.drawable.ic_movi_source, R.drawable.ic_movi_profile
        });
    }

    private ImageView addGalleryImage(int drawable, int description, int maxHeightDp) {
        ImageView image = new ImageView(this);
        image.setImageResource(drawable);
        image.setContentDescription(getString(description));
        image.setAdjustViewBounds(true);
        image.setMaxHeight(dp(maxHeightDp));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int padding = dimension(R.dimen.movi_space_12);
        image.setPadding(padding, padding, padding, padding);
        addToGallery(image, R.dimen.movi_space_12);
        return image;
    }

    private boolean isDarkMode() {
        int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private void addThemeToggle() {
        boolean darkMode = isDarkMode();
        Button toggle = new Button(this);
        toggle.setText(darkMode ? "라이트 모드로 전환" : "다크 모드로 전환");
        toggle.setTextColor(color(R.color.movi_on_action));
        toggle.setMinHeight(dp(52));
        toggle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color(R.color.movi_action)));
        toggle.setOnClickListener(view -> getDelegate().setLocalNightMode(
                darkMode ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES));
        addToGallery(toggle, R.dimen.movi_space_8);
    }

    private void addIconGroup(String title, String[] names, int[] icons) {
        TextView heading = label(title, R.style.TextAppearance_Movi_SectionTitle,
                R.dimen.movi_section_title_line_height);
        ViewCompat.setAccessibilityHeading(heading, true);
        addToGallery(heading, R.dimen.movi_space_12);

        for (int start = 0; start < icons.length; start += 3) {
            LinearLayout row = new LinearLayout(this);
            for (int column = 0; column < 3; column++) {
                int index = start + column;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
                if (column > 0) {
                    params.setMarginStart(dimension(R.dimen.movi_space_8));
                }
                if (index >= icons.length) {
                    params.height = 0;
                    row.addView(new View(this), params);
                    continue;
                }
                TextView tile = label(names[index], R.style.TextAppearance_Movi_Label,
                        R.dimen.movi_label_line_height);
                tile.setGravity(Gravity.CENTER_HORIZONTAL);
                tile.setMinHeight(dp(72));
                tile.setBackgroundResource(R.drawable.movi_gallery_tile);
                int horizontalPadding = dimension(R.dimen.movi_space_4);
                int verticalPadding = dimension(R.dimen.movi_space_12);
                tile.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
                tile.setCompoundDrawablesRelativeWithIntrinsicBounds(0, icons[index], 0, 0);
                tile.setCompoundDrawablePadding(dp(6));
                row.addView(tile, params);
            }
            addToGallery(row, R.dimen.movi_space_8);
        }
    }

    private void addToGallery(View child, @DimenRes int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dimension(topMargin);
        content.addView(child, params);
    }

    private TextView label(String text, @StyleRes int appearance, @DimenRes int lineHeight) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextAppearance(appearance);
        label.setIncludeFontPadding(false);
        androidx.core.widget.TextViewCompat.setLineHeight(label, dimension(lineHeight));
        return label;
    }

    private int dimension(@DimenRes int resource) {
        return getResources().getDimensionPixelSize(resource);
    }

    private int color(int resource) {
        return androidx.core.content.ContextCompat.getColor(this, resource);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
