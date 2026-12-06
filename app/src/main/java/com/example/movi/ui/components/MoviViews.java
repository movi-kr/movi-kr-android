package com.example.movi.ui.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.example.movi.R;

public final class MoviViews {
    public static final Interpolator SELECTION_EASE = new PathInterpolator(0.22f, 0.72f, 0.24f, 1f);

    private MoviViews() {}

    public enum TextRole {
        TITLE(R.style.TextAppearance_Movi_Title, R.dimen.movi_title_line_height, 700),
        SECTION_TITLE(R.style.TextAppearance_Movi_SectionTitle, R.dimen.movi_section_title_line_height, 700),
        VEHICLE_NAME(R.style.TextAppearance_Movi_VehicleName, R.dimen.movi_vehicle_name_line_height, 700),
        ITEM_TITLE(R.style.TextAppearance_Movi_ItemTitle, R.dimen.movi_item_title_line_height, 500),
        PRICE(R.style.TextAppearance_Movi_Price, R.dimen.movi_price_line_height, 700),
        BODY(R.style.TextAppearance_Movi_Body, R.dimen.movi_body_line_height, 400),
        LABEL(R.style.TextAppearance_Movi_Label, R.dimen.movi_label_line_height, 500),
        SUPPORTING(R.style.TextAppearance_Movi_Supporting, R.dimen.movi_supporting_line_height, 400),
        CAPTION(R.style.TextAppearance_Movi_Caption, R.dimen.movi_caption_line_height, 500),
        DETAIL(R.style.TextAppearance_Movi_Detail, R.dimen.movi_detail_line_height, 400);

        private final int appearance;
        private final int lineHeight;
        private final String weightAxis;

        TextRole(int appearance, int lineHeight, int weight) {
            this.appearance = appearance;
            this.lineHeight = lineHeight;
            weightAxis = "'wght' " + weight;
        }
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static int color(Context context, int resource) {
        return ContextCompat.getColor(context, resource);
    }

    public static TextView text(Context context, CharSequence value, TextRole role, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        applyTextRole(view, role);
        view.setTextColor(color);
        return view;
    }

    public static void applyTextRole(TextView view, TextRole role) {
        view.setTextAppearance(role.appearance);
        view.setTypeface(view.getResources().getFont(R.font.pretendard_variable), Typeface.NORMAL);
        view.setFontVariationSettings(role.weightAxis);
        view.setIncludeFontPadding(false);
        int lineHeight = view.getResources().getDimensionPixelSize(role.lineHeight);
        TextViewCompat.setLineHeight(view, lineHeight);
        view.setMinHeight(lineHeight);
    }

    public static GradientDrawable surface(Context context, int color, int corner, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, corner));
        if (stroke != 0) shape.setStroke(dp(context, 1), stroke);
        return shape;
    }

    public static RippleDrawable selectableSurface(Context context, int color, int corner, int stroke) {
        int ripple = (color(context, R.color.movi_text) & 0x00FFFFFF) | 0x24000000;
        return new RippleDrawable(ColorStateList.valueOf(ripple), surface(context, color, corner, stroke), null);
    }

    public static TextView chip(Context context, String label, int icon, boolean action) {
        int foreground = color(context, R.color.movi_text);
        TextView chip = text(context, label, TextRole.LABEL, foreground);
        chip.setGravity(Gravity.CENTER);
        int padding = dp(context, 13);
        chip.setPadding(padding, 0, padding, 0);
        GradientDrawable shape = surface(context, color(context, R.color.movi_card), 20,
                action ? foreground : color(context, R.color.movi_border));
        chip.setBackground(action ? new RippleDrawable(ColorStateList.valueOf(0x22000000), shape, null) : shape);
        if (icon != 0) {
            chip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
            chip.setCompoundDrawableTintList(ColorStateList.valueOf(foreground));
            chip.setCompoundDrawablePadding(dp(context, 6));
        }
        return chip;
    }
}
