package com.example.movi.ui.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;

public final class SkeletonView extends FrameLayout {
    private final ValueAnimator pulse = ValueAnimator.ofFloat(1f, 0.42f);

    public SkeletonView(Context context) {
        super(context);
        pulse.setDuration(620);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.addUpdateListener(animation -> setPlaceholderAlpha((Float) animation.getAnimatedValue()));
    }

    @Override
    public void onVisibilityAggregated(boolean visible) {
        super.onVisibilityAggregated(visible);
        if (visible && ValueAnimator.areAnimatorsEnabled()) {
            if (!pulse.isStarted()) pulse.start();
        } else stopPulse();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPulse();
        super.onDetachedFromWindow();
    }

    private void stopPulse() {
        pulse.cancel();
        setPlaceholderAlpha(1f);
    }

    private void setPlaceholderAlpha(float alpha) {
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setAlpha(alpha);
    }
}
