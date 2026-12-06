package com.example.movi.ui.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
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
    private Tab currentTab;
    private final View indicator;
    private final int touchSlop;
    private float downX, downY, dragOffset;
    private boolean dragging;
    private VelocityTracker swipeVelocity;

    public BottomBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundResource(R.drawable.movi_bottom_bar);
        setElevation(getResources().getDimension(R.dimen.movi_nav_elevation));
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        indicator = new View(context);
        indicator.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        indicator.setBackground(shape(R.color.movi_nav_selection, android.R.color.transparent, 21, 0));
        addView(indicator, new FrameLayout.LayoutParams(dp(60), dp(42), Gravity.LEFT | Gravity.CENTER_VERTICAL));
        LayoutInflater.from(context).inflate(R.layout.view_bottom_bar, this, true);
        for (Tab destination : Tab.values()) {
            ImageButton tab = findViewById(destination.buttonId);
            LayerDrawable highlight = new LayerDrawable(
                    new android.graphics.drawable.Drawable[]{new RippleDrawable(
                            ColorStateList.valueOf(0x38FFFFFF), tabHighlight(),
                            shape(android.R.color.white, android.R.color.transparent, 21, 0))});
            highlight.setLayerSize(0, dp(60), dp(42));
            highlight.setLayerGravity(0, Gravity.CENTER);
            tab.setBackground(highlight);
            tab.setPadding(0, dp(11), 0, dp(11));
            tab.setOnClickListener(view -> {
                if (listener != null) listener.onTabSelected(destination);
            });
        }
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setSelectedTab(Tab selectedTab) {
        boolean animate = currentTab != null;
        currentTab = selectedTab;
        for (Tab tab : Tab.values()) findViewById(tab.buttonId).setSelected(tab == selectedTab);
        moveToTab(animate);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed && !dragging) moveToTab(false);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                recycleSwipeVelocity();
                swipeVelocity = VelocityTracker.obtain();
                swipeVelocity.addMovement(event);
                downX = event.getX();
                downY = event.getY();
                float center = indicator.getTranslationX() + indicator.getWidth() / 2f;
                dragOffset = Math.abs(center - downX) <= indicator.getWidth() / 2f ? center - downX : 0f;
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                if (swipeVelocity != null) swipeVelocity.addMovement(event);
                float horizontal = Math.abs(event.getX() - downX);
                float vertical = Math.abs(event.getY() - downY);
                if (horizontal > touchSlop && horizontal > vertical) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    followFinger(event.getX());
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                recycleSwipeVelocity();
                break;
            default:
                break;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!dragging) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (swipeVelocity != null) swipeVelocity.addMovement(event);
                followFinger(event.getX());
                break;
            case MotionEvent.ACTION_UP:
                dragging = false;
                Tab target = nearestTab(projectedCenter(event));
                recycleSwipeVelocity();
                if (listener != null && target != currentTab) listener.onTabSelected(target);
                else moveToTab(true);
                break;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                recycleSwipeVelocity();
                moveToTab(true);
                break;
            default:
                break;
        }
        return true;
    }

    private void followFinger(float x) {
        float first = centerOf(Tab.HOME);
        float last = centerOf(Tab.PROFILE);
        float center = Math.max(Math.min(first, last), Math.min(Math.max(first, last), x + dragOffset));
        setIndicatorCenter(center, false);
    }

    private float projectedCenter(MotionEvent event) {
        float center = event.getX() + dragOffset;
        if (swipeVelocity == null) return center;
        swipeVelocity.addMovement(event);
        swipeVelocity.computeCurrentVelocity(1000);
        float maxAdvance = Math.abs(centerOf(Tab.SEARCH) - centerOf(Tab.HOME)) * 0.48f;
        float advance = swipeVelocity.getXVelocity() * 0.055f;
        return center + Math.max(-maxAdvance, Math.min(maxAdvance, advance));
    }

    private void recycleSwipeVelocity() {
        if (swipeVelocity == null) return;
        swipeVelocity.recycle();
        swipeVelocity = null;
    }

    @Override
    protected void onDetachedFromWindow() {
        recycleSwipeVelocity();
        indicator.animate().cancel();
        dragging = false;
        super.onDetachedFromWindow();
    }

    private Tab nearestTab(float x) {
        Tab closest = Tab.HOME;
        for (Tab candidate : Tab.values()) {
            if (Math.abs(x - centerOf(candidate)) < Math.abs(x - centerOf(closest))) closest = candidate;
        }
        return closest;
    }

    private float centerOf(Tab destination) {
        View tab = findViewById(destination.buttonId);
        View row = (View) tab.getParent();
        return row.getLeft() + tab.getLeft() + tab.getWidth() / 2f;
    }

    private void moveToTab(boolean animate) {
        if (currentTab == null || getWidth() == 0) return;
        setIndicatorCenter(centerOf(currentTab), animate);
    }

    private void setIndicatorCenter(float center, boolean animate) {
        float translation = center - indicator.getWidth() / 2f;
        indicator.animate().cancel();
        float distance = Math.abs(translation - indicator.getTranslationX());
        boolean motion = ValueAnimator.areAnimatorsEnabled();
        if (animate && motion && (distance >= 1f || indicator.getScaleX() != 1f)) {
            long duration = 210 + Math.round(120 * Math.min(1f, distance / Math.max(1, getWidth() / 2f)));
            indicator.animate().translationX(translation).scaleX(1f).scaleY(1f).setDuration(duration)
                    .setInterpolator(MoviViews.SELECTION_EASE).start();
        } else {
            indicator.setTranslationX(translation);
            indicator.setScaleX(dragging && motion ? 1.06f : 1f);
            indicator.setScaleY(dragging && motion ? 0.97f : 1f);
        }
    }

    private StateListDrawable tabHighlight() {
        int fill = android.R.color.transparent;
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
