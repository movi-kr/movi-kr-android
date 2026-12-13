package com.example.movi.ui.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.example.movi.R;

import static com.example.movi.ui.components.Views.color;
import static com.example.movi.ui.components.Views.dp;

public final class TopBarView extends FrameLayout {
    public TopBarView(Context context, @Nullable TextView title, Runnable back,
                          @Nullable Runnable close) {
        super(context);
        if (title != null) {
            title.setGravity(Gravity.CENTER);
            ViewCompat.setAccessibilityHeading(title, true);
            LayoutParams titleParams = new LayoutParams(LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL);
            int titleInset = dp(context, 64);
            titleParams.setMarginStart(titleInset);
            titleParams.setMarginEnd(titleInset);
            addView(title, titleParams);
        }
        addAction(R.drawable.ic_movi_back, context.getString(R.string.auth_back),
                Gravity.START, back);
        if (close != null) {
            addAction(R.drawable.ic_movi_close, context.getString(R.string.movi_close),
                    Gravity.END, close);
        }
    }

    private void addAction(int icon, String description, int side, Runnable action) {
        Context context = getContext();
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setScaleType(ImageButton.ScaleType.CENTER);
        button.setImageTintList(ColorStateList.valueOf(color(context, R.color.movi_text)));
        button.setBackgroundResource(android.R.drawable.list_selector_background);
        button.setContentDescription(description);
        button.setOnClickListener(view -> action.run());

        int size = dp(context, 44);
        int inset = dp(context, 12);
        LayoutParams params = new LayoutParams(size, size, side | Gravity.CENTER_VERTICAL);
        params.setMarginStart(inset);
        params.setMarginEnd(inset);
        addView(button, params);
    }
}
