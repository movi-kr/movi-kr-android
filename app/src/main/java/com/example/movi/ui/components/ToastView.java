package com.example.movi.ui.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.view.Gravity;
import android.widget.FrameLayout;

import androidx.annotation.DrawableRes;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.widget.TextViewCompat;

import com.example.movi.R;

import static com.example.movi.ui.components.Views.*;

public final class ToastView extends AppCompatTextView {
    private final Runnable dismiss = this::clear;
    private boolean dismissScheduled;

    public ToastView(Context context) {
        super(context);
        applyTextRole(this, TextRole.CAPTION);
        setTextColor(color(context, R.color.movi_canvas));
        setGravity(Gravity.CENTER);
        setMinHeight(dp(context, 40));
        setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8));
        setBackground(surface(context, color(context, R.color.movi_text), 20, 0));
        setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        setElevation(dp(context, 6));
        setVisibility(GONE);
    }

    public void show(CharSequence message, @DrawableRes int icon) {
        cancelDismiss();
        setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(getCurrentTextColor()));
        setCompoundDrawablePadding(dp(getContext(), 6));
        setText(message);
        setVisibility(VISIBLE);
        bringToFront();
        invalidate();
    }

    public void clear() {
        cancelDismiss();
        setVisibility(GONE);
    }

    public FrameLayout.LayoutParams bottomLayout(int horizontalMarginDp) {
        int margin = dp(getContext(), horizontalMarginDp);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        params.setMargins(margin, 0, margin, dp(getContext(), 84));
        return params;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!dismissScheduled && isShown()) dismissScheduled = postDelayed(dismiss, 3000);
    }

    @Override
    public void onVisibilityAggregated(boolean visible) {
        super.onVisibilityAggregated(visible);
        if (visible) invalidate();
        else cancelDismiss();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelDismiss();
        super.onDetachedFromWindow();
    }

    private void cancelDismiss() {
        removeCallbacks(dismiss);
        dismissScheduled = false;
    }
}
