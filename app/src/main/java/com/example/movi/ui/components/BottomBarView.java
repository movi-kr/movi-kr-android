package com.example.movi.ui.components;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import androidx.core.content.ContextCompat;

import com.example.movi.R;

public class BottomBarView extends FrameLayout {
    public enum Tab {
        HOME(R.id.bottom_tab_home),
        SEARCH(R.id.bottom_tab_search),
        COMPARE(R.id.bottom_tab_compare),
        PROFILE(R.id.bottom_tab_profile);

        private final int buttonId;

        Tab(int buttonId) {
            this.buttonId = buttonId;
        }
    }

    public interface OnTabSelectedListener {
        void onTabSelected(Tab tab);
    }

    private OnTabSelectedListener listener;

    public BottomBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundResource(R.drawable.movi_bottom_bar);
        setElevation(getResources().getDimension(R.dimen.movi_nav_elevation));
        LayoutInflater.from(context).inflate(R.layout.view_bottom_bar, this, true);
        for (Tab tab : Tab.values()) {
            findViewById(tab.buttonId).setOnClickListener(view -> {
                if (listener != null) {
                    listener.onTabSelected(tab);
                }
            });
        }
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setSelectedTab(Tab selectedTab) {
        for (Tab destination : Tab.values()) {
            ImageButton tab = findViewById(destination.buttonId);
            boolean selected = destination == selectedTab;
            tab.setSelected(selected);
            int fill = selected ? R.color.movi_nav_selection : android.R.color.transparent;
            LayerDrawable highlight = new LayerDrawable(
                    new android.graphics.drawable.Drawable[]{tabHighlight(fill)});
            highlight.setLayerSize(0, dp(60), dp(42));
            highlight.setLayerGravity(0, Gravity.CENTER);
            tab.setBackground(highlight);
            tab.setPadding(0, dp(11), 0, dp(11));
        }
    }

    private StateListDrawable tabHighlight(int fill) {
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, shape(fill, R.color.movi_focus, 21, 2));
        background.addState(new int[]{}, shape(fill, android.R.color.transparent, 21, 0));
        return background;
    }

    private GradientDrawable shape(int fill, int stroke, int radius, int width) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color(fill));
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(width), color(stroke));
        return shape;
    }

    private int color(int resource) {
        return ContextCompat.getColor(getContext(), resource);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
