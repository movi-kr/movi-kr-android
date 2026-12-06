package com.example.movi.listing;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.example.movi.ui.components.MoviViews.*;

final class OptionPickerView extends FrameLayout {
    private static final String SELECTED = "선택한 옵션";
    private static final String[] GROUP_CAPTIONS = {"시동, 실내 온도, 트렁크", "차로, 속도, 충돌 방지",
            "주차 센서, 카메라, 원격 주차", "에어백, 제동, 승객 보호", "열선, 통풍, 전동 시트",
            "램프, 사이드미러, 루프", "내비게이션, 휴대폰, 오디오", "충전, 회생제동, 사륜구동"};
    private final ListingRepository.Dataset dataset;
    private final SearchFaults faults;
    private final Set<String> draft;
    private final Consumer<Set<String>> done;
    private final Runnable close;
    private String category;
    private int request;
    private int loadDelay;

    OptionPickerView(Context context, ListingRepository.Dataset dataset, SearchFaults faults,
                     Set<String> selected, Consumer<Set<String>> done, Runnable close) {
        super(context);
        this.dataset = dataset;
        this.faults = faults;
        this.draft = new LinkedHashSet<>(selected);
        this.done = done;
        this.close = close;
        loadDelay = faults.take("options_loading") ? 2300 : 180;
        load();
    }

    void back() {
        if (category != null) showGroups();
        else closePicker();
    }

    private void closePicker() {
        request++;
        close.run();
    }

    void openCategory(String name) {
        request++;
        category = name;
        boolean selected = SELECTED.equals(name);
        List<String> ids = selected ? new ArrayList<>(draft) : dataset.optionGroups.get(name);
        if ("전동화·구동".equals(name) && faults.take("options_empty")) ids = Collections.emptyList();
        if (ids == null || ids.isEmpty()) {
            if (selected) showStatus(name, "아직 고른 옵션이 없어요",
                    "옵션 목록에서 원하는 장비를 골라 보세요.", "옵션 목록으로", this::showGroups, false);
            else showStatus(name, "지금 고를 수 있는 옵션이 없어요",
                    "이 분류에 등록된 옵션이 아직 없어요. 다른 분류에서 찾아보세요.",
                    "다른 분류 보기", this::showGroups, false);
            return;
        }
        Context context = getContext();
        LinearLayout page = scaffold(name);
        LinearLayout body = scrollBody(page);
        List<CheckBox> boxes = new ArrayList<>();
        if (!selected) {
            LinearLayout tools = new LinearLayout(context);
            tools.setGravity(Gravity.CENTER_VERTICAL);
            body.addView(tools, row(26, 12));
            TextView help = text(context, "필요한 옵션을 모두 골라 주세요.", TextRole.SUPPORTING,
                    color(context, R.color.movi_secondary));
            tools.addView(help, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
            TextView selectAll = text(context, "전체 선택", TextRole.CAPTION, color(context, R.color.movi_action_text));
            selectAll.setGravity(Gravity.CENTER);
            selectAll.setBackground(surface(context, color(context, R.color.movi_card), 22,
                    color(context, R.color.movi_border)));
            selectAll.setOnClickListener(view -> {
                for (CheckBox box : boxes) box.setChecked(true);
            });
            tools.addView(selectAll, new LinearLayout.LayoutParams(dp(context, 77), dp(context, 26)));
        }
        LinearLayout panel = panel();
        body.addView(panel, row(LayoutParams.WRAP_CONTENT, 12));
        for (String id : ids) {
            String option = dataset.optionNames.get(id);
            if (option == null) continue;
            CheckBox row = new CheckBox(context);
            row.setText(option);
            applyTextRole(row, TextRole.ITEM_TITLE);
            row.setTextColor(color(context, R.color.movi_text));
            row.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{color(context, R.color.movi_action), color(context, R.color.movi_control_border)}));
            row.setPadding(dp(context, 12), 0, dp(context, 16), 0);
            row.setCompoundDrawablePadding(dp(context, 8));
            row.setChecked(draft.contains(id));
            row.setOnCheckedChangeListener((button, enabled) -> {
                if (enabled) draft.add(id);
                else draft.remove(id);
            });
            boxes.add(row);
            addDivider(panel);
            panel.addView(row, row(56, 0));
        }
        footer(page, selected ? "옵션 목록으로" : "다른 옵션도 고르기", this::showGroups);
    }

    private void load() {
        category = null;
        int version = ++request;
        showStatus("옵션 선택", "옵션 목록을 불러오고 있어요", "잠시만 기다려 주세요.",
                null, null, true);
        postDelayed(() -> {
            if (version != request) return;
            if (faults.take("options")) {
                showStatus("옵션 선택", "옵션을 불러오지 못했어요", "다시 불러와도 고른 옵션은 그대로예요.",
                        "다시 불러오기", this::load, false);
            } else showGroups();
        }, loadDelay);
        loadDelay = 180;
    }

    private void showGroups() {
        request++;
        category = null;
        Context context = getContext();
        LinearLayout page = scaffold("옵션 선택");
        LinearLayout body = scrollBody(page);
        String selected = draft.isEmpty() ? "선택 안 함" : dataset.optionSummary(draft);
        View summary = optionRow(SELECTED, "", selected, () -> openCategory(SELECTED));
        summary.setBackground(surface(context, color(context, R.color.movi_card), 12, 0));
        body.addView(summary, row(52, 12));
        TextView help = text(context, "고른 옵션이 모두 확인된 매물을 찾아요.",
                TextRole.SUPPORTING, color(context, R.color.movi_secondary));
        body.addView(help, row(LayoutParams.WRAP_CONTENT, 12));
        LinearLayout panel = panel();
        body.addView(panel, row(LayoutParams.WRAP_CONTENT, 12));
        int index = 0;
        for (String group : dataset.optionGroups.keySet()) {
            long count = dataset.optionGroups.get(group).stream().filter(draft::contains).count();
            String caption = index < GROUP_CAPTIONS.length ? GROUP_CAPTIONS[index] : "";
            addDivider(panel);
            panel.addView(optionRow(group, caption, count > 0 ? count + "개" : "",
                    () -> openCategory(group)), row(68, 0));
            index++;
        }
        TextView reset = text(context, "옵션 전체 해제", TextRole.LABEL, color(context, R.color.movi_action_text));
        reset.setGravity(Gravity.CENTER);
        reset.setOnClickListener(view -> {
            draft.clear();
            showGroups();
        });
        body.addView(reset, row(44, 12));
        footer(page, "옵션 선택 완료", this::complete);
    }

    private void complete() {
        done.accept(new LinkedHashSet<>(draft));
        close.run();
    }

    private LinearLayout scaffold(String title) {
        Context context = getContext();
        removeAllViews();
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(color(context, R.color.movi_canvas));
        addView(page, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        FrameLayout header = new FrameLayout(context);
        page.addView(header, row(60, 0));
        TextView heading = text(context, title, TextRole.SECTION_TITLE, color(context, R.color.movi_text));
        header.addView(heading, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        ImageButton back = new ImageButton(context);
        back.setImageResource(R.drawable.ic_movi_back);
        back.setBackgroundResource(android.R.drawable.list_selector_background);
        back.setContentDescription("뒤로");
        back.setOnClickListener(view -> back());
        FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(dp(context, 44), dp(context, 44),
                Gravity.START | Gravity.CENTER_VERTICAL);
        backParams.setMarginStart(dp(context, 12));
        header.addView(back, backParams);
        ImageButton closeButton = new ImageButton(context);
        closeButton.setImageResource(R.drawable.ic_movi_close);
        closeButton.setBackgroundResource(android.R.drawable.list_selector_background);
        closeButton.setContentDescription("닫기");
        closeButton.setOnClickListener(view -> closePicker());
        FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(dp(context, 44), dp(context, 44),
                Gravity.END | Gravity.CENTER_VERTICAL);
        closeParams.setMarginEnd(dp(context, 12));
        header.addView(closeButton, closeParams);
        return page;
    }

    private LinearLayout scrollBody(LinearLayout page) {
        Context context = getContext();
        ScrollView scroll = new ScrollView(context);
        page.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(context, 24), 0, dp(context, 24), 0);
        scroll.addView(body);
        return body;
    }

    private View optionRow(String label, String caption, String selected, Runnable action) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(context, 12), 0, dp(context, 20), 0);
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        row.addView(labels, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        labels.addView(text(context, label, TextRole.ITEM_TITLE, color(context, R.color.movi_text)));
        if (!caption.isEmpty()) labels.addView(text(context, caption, TextRole.SUPPORTING,
                color(context, R.color.movi_secondary)), row(LayoutParams.WRAP_CONTENT, 4));
        if (!selected.isEmpty()) {
            TextView count = text(context, selected, TextRole.LABEL, color(context, R.color.movi_action_text));
            count.setMaxWidth(dp(context, 144));
            count.setMaxLines(1);
            count.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(count);
        }
        ImageView next = new ImageView(context);
        next.setImageResource(R.drawable.ic_movi_next);
        next.setScaleType(ImageView.ScaleType.CENTER);
        LinearLayout.LayoutParams arrow = new LinearLayout.LayoutParams(dp(context, 20), dp(context, 20));
        arrow.setMarginStart(dp(context, 8));
        row.addView(next, arrow);
        row.setOnClickListener(view -> action.run());
        return row;
    }

    private LinearLayout panel() {
        Context context = getContext();
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(surface(context, color(context, R.color.movi_card), 12, 0));
        panel.setClipToOutline(true);
        return panel;
    }

    private void addDivider(LinearLayout panel) {
        if (panel.getChildCount() == 0) return;
        View divider = new View(getContext());
        divider.setBackgroundColor(color(getContext(), R.color.movi_border));
        panel.addView(divider, row(1, 0));
    }

    private void showStatus(String title, String message, String explanation, String button,
                            Runnable action, boolean loading) {
        Context context = getContext();
        LinearLayout page = scaffold(title);
        LinearLayout status = scrollBody(page);
        status.setGravity(Gravity.CENTER);
        ((ScrollView) status.getParent()).setFillViewport(true);
        if (loading) status.addView(new ProgressBar(context),
                new LinearLayout.LayoutParams(dp(context, 32), dp(context, 32)));
        if (SELECTED.equals(title)) {
            ImageView mascot = new ImageView(context);
            mascot.setImageResource(R.drawable.movi_empty_result);
            status.addView(mascot, new LinearLayout.LayoutParams(dp(context, 104), dp(context, 104)));
        }
        TextView messageView = text(context, message, TextRole.SECTION_TITLE, color(context, R.color.movi_text));
        messageView.setGravity(Gravity.CENTER);
        status.addView(messageView, row(LayoutParams.WRAP_CONTENT, 12));
        TextView details = text(context, explanation, TextRole.SUPPORTING, color(context, R.color.movi_secondary));
        details.setGravity(Gravity.CENTER);
        status.addView(details, row(LayoutParams.WRAP_CONTENT, 8));
        if (button != null) footer(page, button, action);
        else page.setPadding(0, 0, 0, dp(context, 84));
    }

    private void footer(LinearLayout page, String label, Runnable action) {
        Context context = getContext();
        TextView button = text(context, label, TextRole.ITEM_TITLE, color(context, R.color.movi_on_action));
        button.setGravity(Gravity.CENTER);
        button.setBackground(surface(context, color(context, R.color.movi_action), 12, 0));
        LinearLayout.LayoutParams params = row(52, 8);
        params.setMargins(dp(context, 24), dp(context, 16), dp(context, 24), dp(context, 84));
        page.addView(button, params);
        button.setOnClickListener(view -> action.run());
    }

    private LinearLayout.LayoutParams row(int height, int margin) {
        Context context = getContext();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT,
                height < 0 ? height : dp(context, height));
        params.topMargin = dp(context, margin);
        return params;
    }
}
