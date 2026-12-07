package com.example.movi.auth;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.core.view.ViewCompat;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import static com.example.movi.ui.components.MoviViews.applyTextRole;
import static com.example.movi.ui.components.MoviViews.color;
import static com.example.movi.ui.components.MoviViews.dp;
import static com.example.movi.ui.components.MoviViews.selectableSurface;
import static com.example.movi.ui.components.MoviViews.surface;
import static com.example.movi.ui.components.MoviViews.text;

public final class AuthFlow extends FrameLayout {
    private enum Provider { KAKAO, GOOGLE }

    private final Runnable close;
    private final Runnable returnToListings;
    private final String previewCase;
    private Provider signupProvider;
    private boolean termsAccepted;
    private boolean privacyAccepted;
    private TextView notice;

    public AuthFlow(Context context, Runnable close, Runnable returnToListings, Bundle state, String previewCase) {
        super(context);
        this.close = close;
        this.returnToListings = returnToListings;
        boolean debug = (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        this.previewCase = debug && previewCase != null ? previewCase : "";
        if (state != null) {
            String provider = state.getString("signupProvider");
            if (provider != null) signupProvider = Provider.valueOf(provider);
            termsAccepted = state.getBoolean("terms");
            privacyAccepted = state.getBoolean("privacy");
        }
        setBackgroundColor(color(context, R.color.movi_canvas));
        if (signupProvider != null) showConsent();
        else {
            showEntry();
            if (state == null && this.previewCase.equals("session_expired")) {
                showNotice(R.string.auth_session_expired);
            }
        }
    }

    public Bundle save() {
        Bundle state = new Bundle();
        if (signupProvider != null) state.putString("signupProvider", signupProvider.name());
        state.putBoolean("terms", termsAccepted);
        state.putBoolean("privacy", privacyAccepted);
        return state;
    }

    public void goBack() {
        if (signupProvider == null) {
            close.run();
        } else {
            signupProvider = null;
            termsAccepted = false;
            privacyAccepted = false;
            showEntry();
        }
    }

    private void showEntry() {
        LinearLayout body = page(0);
        Context context = getContext();
        space(body, 138);

        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        ImageView logo = new ImageView(context);
        logo.setImageResource(dark ? R.drawable.movi_wordmark_on_dark : R.drawable.movi_wordmark);
        logo.setContentDescription(getResources().getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(context, 174), dp(context, 58));
        logoParams.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(logo, logoParams);
        body.addView(centered(R.string.auth_motive, TextRole.ITEM_TITLE, R.color.movi_text), row(WRAP_CONTENT, 22));

        space(body, 160);
        body.addView(centered(R.string.auth_new_account, TextRole.SUPPORTING, R.color.movi_secondary), row(WRAP_CONTENT, 0));
        addProvider(body, Provider.KAKAO, R.string.auth_kakao, R.drawable.ic_auth_kakao, 0xFFFEE500, 0, 14);
        addProvider(body, Provider.GOOGLE, R.string.auth_google, R.drawable.ic_auth_google,
                Color.WHITE, 0xFF747775, 12);

        space(body, 66);
        TextView guest = centered(R.string.auth_later, TextRole.LABEL, R.color.movi_secondary);
        guest.setCompoundDrawablePadding(dp(context, 4));
        guest.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_next, 0);
        guest.setOnClickListener(view -> returnToListings.run());
        LinearLayout.LayoutParams guestParams = new LinearLayout.LayoutParams(WRAP_CONTENT, dp(context, 48));
        guestParams.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(guest, guestParams);
    }

    private void showConsent() {
        LinearLayout body = page(R.string.auth_signup);
        Context context = getContext();
        TextView heading = label(R.string.auth_consent_heading, TextRole.TITLE, R.color.movi_text);
        ViewCompat.setAccessibilityHeading(heading, true);
        body.addView(heading, row(WRAP_CONTENT, 48));
        body.addView(label(R.string.auth_consent_hint, TextRole.BODY, R.color.movi_secondary), row(WRAP_CONTENT, 16));

        TextView status = label(R.string.auth_all_accepted, TextRole.SUPPORTING, R.color.movi_secondary);
        status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        TextView submit = centered(R.string.auth_submit, TextRole.LABEL, R.color.movi_on_action);
        submit.setOnClickListener(view -> submitSignup());
        Runnable update = () -> updateConsent(status, submit);

        addConsentRow(body, R.string.auth_terms, R.string.auth_terms_document, false, 42, update);
        View divider = new View(context);
        divider.setBackgroundColor(color(context, R.color.movi_border));
        body.addView(divider, row(1, 0));
        addConsentRow(body, R.string.auth_privacy, R.string.auth_privacy_document, true, 0, update);
        body.addView(status, row(WRAP_CONTENT, 8));
        space(body, 323);
        body.addView(submit, row(52, 0));
        body.setPadding(dp(context, 24), 0, dp(context, 24), dp(context, 20));
        update.run();
    }

    private LinearLayout page(int title) {
        removeAllViews();
        notice = null;
        Context context = getContext();
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        addView(scroll, new LayoutParams(MATCH_PARENT, MATCH_PARENT));

        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(context, 24), 0, dp(context, 24), dp(context, 24));
        body.setClipToPadding(false);
        scroll.addView(body, new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));

        FrameLayout toolbar = new FrameLayout(context);
        LinearLayout.LayoutParams toolbarParams = row(52, 8);
        toolbarParams.setMarginStart(-dp(context, 12));
        toolbarParams.setMarginEnd(-dp(context, 12));
        body.addView(toolbar, toolbarParams);
        if (title != 0) {
            toolbar.addView(centered(title, TextRole.ITEM_TITLE, R.color.movi_text), new LayoutParams(MATCH_PARENT, MATCH_PARENT));
        }
        ImageButton back = new ImageButton(context);
        back.setImageResource(R.drawable.ic_movi_back);
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setImageTintList(ColorStateList.valueOf(color(context, R.color.movi_text)));
        back.setContentDescription(getResources().getString(R.string.auth_back));
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        back.setBackground(selectableSurface(context, color(context, dark ? R.color.movi_subtle : R.color.movi_canvas),
                22, color(context, R.color.movi_border)));
        back.setOnClickListener(view -> goBack());
        toolbar.addView(back, new LayoutParams(dp(context, 44), dp(context, 44),
                Gravity.START | Gravity.CENTER_VERTICAL));
        return body;
    }

    private void addProvider(LinearLayout body, Provider provider, int labelId, int icon, int fill, int stroke, int margin) {
        Context context = getContext();
        LinearLayout button = new LinearLayout(context);
        button.setGravity(Gravity.CENTER);
        button.setBackground(selectableSurface(context, fill, 12, stroke));
        TextView title = text(context, getResources().getText(labelId), TextRole.ITEM_TITLE, 0xFF191919);
        title.setCompoundDrawablePadding(dp(context, 12));
        title.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        button.addView(title);
        title.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        button.setContentDescription(getResources().getText(labelId));
        button.setOnClickListener(view -> openConsent(provider));
        body.addView(button, row(52, margin));
    }

    private void addConsentRow(LinearLayout body, int labelId, int documentId, boolean privacy,
                               int margin, Runnable update) {
        Context context = getContext();
        LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(line, row(67, margin));

        CheckBox check = new AppCompatCheckBox(context);
        check.setText(getResources().getText(labelId));
        applyTextRole(check, TextRole.LABEL);
        check.setTextColor(color(context, R.color.movi_text));
        check.setCompoundDrawablePadding(dp(context, 4));
        check.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{color(context, R.color.movi_action_text), color(context, R.color.movi_control_border)}));
        check.setChecked(privacy ? privacyAccepted : termsAccepted);
        check.setOnCheckedChangeListener((button, checked) -> {
            if (privacy) privacyAccepted = checked;
            else termsAccepted = checked;
            update.run();
        });
        line.addView(check, new LinearLayout.LayoutParams(0, dp(context, 48), 1));

        TextView viewDocument = centered(R.string.auth_view_document, TextRole.LABEL, R.color.movi_secondary);
        viewDocument.setContentDescription(getResources().getString(R.string.auth_open_document,
                getResources().getString(documentId)));
        viewDocument.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_next, 0);
        viewDocument.setPadding(dp(context, 8), 0, dp(context, 12), 0);
        viewDocument.setOnClickListener(view -> new AlertDialog.Builder(context)
                .setTitle(documentId)
                .setMessage(R.string.auth_document_unavailable)
                .setPositiveButton(android.R.string.ok, null)
                .show());
        line.addView(viewDocument, new LinearLayout.LayoutParams(WRAP_CONTENT, dp(context, 48)));
    }

    private void openConsent(Provider provider) {
        int failure = 0;
        switch (previewCase) {
            case "cancelled":
                failure = R.string.auth_cancelled;
                break;
            case "expired":
                failure = R.string.auth_expired;
                break;
            case "network":
                failure = R.string.auth_network;
                break;
            case "unavailable_account":
                failure = R.string.auth_account_unavailable;
                break;
            case "auth_failed":
                failure = R.string.auth_failed;
                break;
            default:
                break;
        }
        if (failure != 0) {
            showNotice(failure);
        } else if (previewCase.equals("existing")) {
            returnToListings.run();
        } else {
            signupProvider = provider;
            showConsent();
        }
    }

    private void submitSignup() {
        if (signupProvider == null || !termsAccepted || !privacyAccepted) return;
        switch (previewCase) {
            case "signup_unknown":
                showNotice(R.string.auth_signup_unknown);
                break;
            case "signup_failed":
                showNotice(R.string.auth_signup_failed);
                break;
            default:
                showNotice(R.string.auth_unavailable);
        }
    }

    private void updateConsent(TextView status, TextView submit) {
        boolean accepted = termsAccepted && privacyAccepted;
        Context context = getContext();
        status.setVisibility(accepted ? VISIBLE : INVISIBLE);
        submit.setEnabled(accepted);
        submit.setTextColor(color(context, accepted ? R.color.movi_on_action : R.color.movi_disabled_text));
        int fill = color(context, accepted ? R.color.movi_action : R.color.movi_disabled_surface);
        submit.setBackground(accepted ? selectableSurface(context, fill, 26, 0) : surface(context, fill, 26, 0));
    }

    private void showNotice(int message) {
        if (notice != null) removeView(notice);
        Context context = getContext();
        TextView current = centered(message, TextRole.CAPTION, R.color.movi_canvas);
        current.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        current.setMinHeight(dp(context, 40));
        current.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        current.setBackground(surface(context, color(context, R.color.movi_text), 20, 0));
        LayoutParams params = new LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        params.setMargins(dp(context, 24), 0, dp(context, 24), dp(context, 84));
        notice = current;
        addView(current, params);
        postDelayed(() -> {
            if (notice != current) return;
            removeView(current);
            notice = null;
        }, 3000);
    }

    private TextView label(int stringId, TextRole role, int textColor) {
        return text(getContext(), getResources().getText(stringId), role, color(getContext(), textColor));
    }

    private TextView centered(int stringId, TextRole role, int textColor) {
        TextView label = label(stringId, role, textColor);
        label.setGravity(Gravity.CENTER);
        return label;
    }

    private LinearLayout.LayoutParams row(int height, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, height < 0 ? height : dp(getContext(), height));
        params.topMargin = dp(getContext(), margin);
        return params;
    }

    private void space(LinearLayout body, int weight) {
        body.addView(new View(getContext()), new LinearLayout.LayoutParams(MATCH_PARENT, 0, weight));
    }
}
