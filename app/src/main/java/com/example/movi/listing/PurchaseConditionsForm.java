package com.example.movi.listing;

import android.content.Context;
import android.animation.ValueAnimator;
import android.animation.ArgbEvaluator;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.View;
import android.view.Gravity;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;
import com.example.movi.ui.components.MoviViews;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class PurchaseConditionsForm {
    private static final PathInterpolator FUEL_SELECTION_EASE = new PathInterpolator(0.42f, 0f, 0.28f, 1f);

    private final Context context;
    private final ListingRepository.Query draft;
    private final LinearLayout form;
    private final EditText minPrice, maxPrice, minMileage, maxMileage;
    private final LinearLayout options;
    private final TextView optionCount;
    private final TextView mileageError, priceError;
    private String purchaseFuel;
    private final List<FrameLayout> fuelChips = new ArrayList<>();
    private final ArgbEvaluator fuelColors = new ArgbEvaluator();
    private float[] fuelProgress;
    private Drawable[] fuelChecks;
    private ValueAnimator fuelTransition;

    PurchaseConditionsForm(Context context, ListingRepository.Query query) {
        this.context = context;
        draft = ListingRepository.Query.restore(query.save());
        purchaseFuel = draft.fuel;
        form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = MoviViews.dp(context, 20);
        form.setPadding(padding, 0, padding, padding);

        addFuelChips();
        addLabel("누적 주행거리", TextRole.LABEL, 20);
        minMileage = addNumber("최소 주행거리 (km)", draft.minMileage, false);
        maxMileage = addNumber("최대 주행거리 (km)", draft.maxMileage, false);
        mileageError = pair(minMileage, maxMileage, "km");
        addLabel("옵션", TextRole.SECTION_TITLE, 20);
        TextView help = MoviViews.text(context, "고른 옵션이 모두 있는 매물을 찾아요.", TextRole.SUPPORTING,
                MoviViews.color(context, R.color.movi_secondary));
        LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        helpParams.topMargin = MoviViews.dp(context, 8);
        form.addView(help, helpParams);
        options = new LinearLayout(context);
        options.setGravity(Gravity.CENTER_VERTICAL);
        options.setPadding(MoviViews.dp(context, 12), 0, MoviViews.dp(context, 16), 0);
        options.setBackground(MoviViews.surface(context, MoviViews.color(context, R.color.movi_card),
                12, MoviViews.color(context, R.color.movi_control_border)));
        TextView optionTitle = MoviViews.text(context, "옵션 목록 보기", TextRole.ITEM_TITLE,
                MoviViews.color(context, R.color.movi_text));
        options.addView(optionTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        optionCount = MoviViews.text(context, "", TextRole.SUPPORTING, MoviViews.color(context, R.color.movi_secondary));
        optionCount.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_next, 0);
        optionCount.setCompoundDrawablePadding(MoviViews.dp(context, 8));
        options.addView(optionCount);
        LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 48));
        optionParams.topMargin = MoviViews.dp(context, 8);
        form.addView(options, optionParams);
        updateOptionsLabel();
        addLabel("현금 예산", TextRole.LABEL, 18);
        minPrice = addNumber("최소 예산 (만 원)", draft.minPrice, true);
        maxPrice = addNumber("최대 예산 (만 원)", draft.maxPrice, true);
        priceError = pair(minPrice, maxPrice, "만 원");
    }

    View purchasePage(Runnable close, Consumer<ListingRepository.Query> apply,
                      BiConsumer<Set<String>, Consumer<Set<String>>> openOptions) {
        options.setOnClickListener(view -> showPurchaseOptions(openOptions));
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(MoviViews.dp(context, 20), 0, MoviViews.dp(context, 20), 0);
        page.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 72)));
        TextView title = MoviViews.text(context, "조건 고르기", TextRole.SECTION_TITLE, MoviViews.color(context, R.color.movi_text));
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        android.widget.ImageButton cancel = new android.widget.ImageButton(context);
        cancel.setBackground(MoviViews.surface(context, MoviViews.color(context, R.color.movi_canvas),
                22, MoviViews.color(context, R.color.movi_border)));
        cancel.setImageResource(R.drawable.ic_movi_close);
        cancel.setContentDescription("닫기");
        cancel.setOnClickListener(view -> close.run());
        header.addView(cancel, new LinearLayout.LayoutParams(
                MoviViews.dp(context, 44), MoviViews.dp(context, 44)));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(form);
        page.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        TextView button = MoviViews.text(context, "조건 적용", TextRole.LABEL, MoviViews.color(context, R.color.movi_on_action));
        button.setGravity(Gravity.CENTER);
        int[][] buttonStates = {{-android.R.attr.state_enabled}, {}};
        button.setTextColor(new ColorStateList(buttonStates, new int[]{
                MoviViews.color(context, R.color.movi_disabled_text),
                MoviViews.color(context, R.color.movi_on_action)}));
        StateListDrawable background = new StateListDrawable();
        background.addState(buttonStates[0], MoviViews.surface(context,
                MoviViews.color(context, R.color.movi_disabled_surface), 26, 0));
        background.addState(buttonStates[1], MoviViews.surface(context,
                MoviViews.color(context, R.color.movi_action), 26, 0));
        button.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 52));
        params.setMargins(MoviViews.dp(context, 24), MoviViews.dp(context, 8), MoviViews.dp(context, 24),
                MoviViews.dp(context, 84));
        page.addView(button, params);
        Runnable validate = () -> button.setEnabled(readQuery());
        attachValidation(validate);
        validate.run();
        button.setOnClickListener(view -> {
            if (readQuery()) apply.accept(draft);
        });
        return page;
    }

    private void showPurchaseOptions(BiConsumer<Set<String>, Consumer<Set<String>>> openOptions) {
        openOptions.accept(draft.options, selected -> {
            draft.options.clear();
            draft.options.addAll(selected);
            updateOptionsLabel();
        });
    }

    private void attachValidation(Runnable validate) {
        for (EditText input : new EditText[]{minMileage, maxMileage, minPrice, maxPrice}) {
            input.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    validate.run();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void addFuelChips() {
        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 44));
        headingParams.topMargin = MoviViews.dp(context, 8);
        form.addView(heading, headingParams);
        TextView headingLabel = MoviViews.text(context, "차량 연료", TextRole.SECTION_TITLE,
                MoviViews.color(context, R.color.movi_text));
        heading.addView(headingLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView clear = MoviViews.text(context, "전체 해제", TextRole.SUPPORTING,
                MoviViews.color(context, R.color.movi_action_text));
        clear.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        clear.setOnClickListener(view -> {
            selectFuel("");
        });
        heading.addView(clear, new LinearLayout.LayoutParams(MoviViews.dp(context, 80), MoviViews.dp(context, 44)));
        List<String> fuels = Arrays.asList("", "가솔린", "디젤", "하이브리드", "전기", "LPG");
        for (int start = 0; start < fuels.size(); start += 3) {
            LinearLayout row = new LinearLayout(context);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 44));
            rowParams.topMargin = MoviViews.dp(context, 8);
            form.addView(row, rowParams);
            for (int i = start; i < start + 3; i++) {
                String value = fuels.get(i);
                TextView label = MoviViews.chip(context, value.isEmpty() ? "전체"
                        : "가솔린".equals(value) ? "휘발유" : value, 0, true);
                label.setBackground(null);
                label.setPadding(0, 0, 0, 0);
                label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                FrameLayout chip = new FrameLayout(context);
                chip.setContentDescription(label.getText());
                chip.addView(label, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
                int inset = MoviViews.dp(context, 12);
                chip.setPaddingRelative(inset, 0, inset, 0);
                chip.setTag(value);
                chip.setOnClickListener(view -> {
                    selectFuel(value);
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                if (i != start) params.setMarginStart(MoviViews.dp(context, 8));
                row.addView(chip, params);
                fuelChips.add(chip);
            }
        }
        fuelProgress = new float[fuelChips.size()];
        fuelChecks = new Drawable[fuelChips.size()];
        bindFuelChips(false);
    }

    private void bindFuelChips(boolean animate) {
        if (fuelTransition != null) {
            fuelTransition.cancel();
            fuelTransition = null;
        }
        float[] start = fuelProgress.clone();
        float[] target = new float[fuelProgress.length];
        for (int i = 0; i < fuelChips.size(); i++) {
            FrameLayout chip = fuelChips.get(i);
            boolean selected = chip.getTag().equals(purchaseFuel);
            target[i] = selected ? 1f : 0f;
            chip.setSelected(selected);
            if (!animate) {
                RippleDrawable background = MoviViews.selectableSurface(context,
                        MoviViews.color(context, R.color.movi_card), 22, MoviViews.color(context, R.color.movi_border));
                int ripple = (MoviViews.color(context, R.color.movi_text) & 0x00FFFFFF) | 0x0C000000;
                background.setColor(ColorStateList.valueOf(ripple));
                chip.setBackground(background);
                fuelChecks[i] = context.getDrawable(R.drawable.ic_movi_check).mutate();
            }
        }
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            updateFuelColors(start, target, 1f);
            return;
        }
        fuelTransition = ValueAnimator.ofFloat(0f, 1f);
        fuelTransition.setDuration(340);
        fuelTransition.setInterpolator(FUEL_SELECTION_EASE);
        fuelTransition.addUpdateListener(animation ->
                updateFuelColors(start, target, (float) animation.getAnimatedValue()));
        fuelTransition.start();
    }

    private void updateFuelColors(float[] start, float[] target, float progress) {
        for (int i = 0; i < fuelChips.size(); i++) {
            fuelProgress[i] = start[i] + (target[i] - start[i]) * progress;
            FrameLayout chip = fuelChips.get(i);
            TextView label = (TextView) chip.getChildAt(0);
            RippleDrawable background = (RippleDrawable) chip.getBackground();
            GradientDrawable surface = (GradientDrawable) background.getDrawable(0);
            surface.setColor(fuelColor(fuelProgress[i], R.color.movi_card, R.color.movi_selection));
            surface.setStroke(MoviViews.dp(context, 1),
                    fuelColor(fuelProgress[i], R.color.movi_border, R.color.movi_action_text));
            label.setTextColor(fuelColor(fuelProgress[i], R.color.movi_secondary, R.color.movi_action_text));
            Drawable check = fuelChecks[i];
            int width = Math.round(check.getIntrinsicWidth() * fuelProgress[i]);
            check.setAlpha(Math.round(255 * fuelProgress[i]));
            check.setBounds(0, 0, width, check.getIntrinsicHeight());
            label.setCompoundDrawablePadding(Math.round(MoviViews.dp(context, 4) * fuelProgress[i]));
            label.setCompoundDrawablesRelative(width == 0 ? null : check, null, null, null);
        }
    }

    private int fuelColor(float progress, int unselected, int selected) {
        return (int) fuelColors.evaluate(progress, MoviViews.color(context, unselected), MoviViews.color(context, selected));
    }

    private void selectFuel(String value) {
        if (value.equals(purchaseFuel)) return;
        purchaseFuel = value;
        bindFuelChips(true);
    }

    private TextView pair(EditText minimum, EditText maximum, String units) {
        form.removeView(minimum);
        form.removeView(maximum);
        LinearLayout row = new LinearLayout(context);
        addBoundary(row, minimum, "최소", units);
        addBoundary(row, maximum, "최대", units);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = MoviViews.dp(context, 8);
        form.addView(row, params);
        TextView error = MoviViews.text(context, "", TextRole.DETAIL, MoviViews.color(context, R.color.movi_error));
        error.setVisibility(View.GONE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = MoviViews.dp(context, 8);
        form.addView(error, messageParams);
        return error;
    }

    private void addBoundary(LinearLayout row, EditText input, String label, String units) {
        LinearLayout field = new LinearLayout(context);
        field.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        if (row.getChildCount() > 0) params.setMarginStart(MoviViews.dp(context, 16));
        row.addView(field, params);
        TextView caption = MoviViews.text(context, label, TextRole.CAPTION, MoviViews.color(context, R.color.movi_secondary));
        input.setId(View.generateViewId());
        caption.setLabelFor(input.getId());
        field.addView(caption);
        LinearLayout box = new LinearLayout(context);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(MoviViews.dp(context, 12), 0, MoviViews.dp(context, 12), 0);
        box.setBackground(MoviViews.surface(context, MoviViews.color(context, R.color.movi_card), 16,
                MoviViews.color(context, R.color.movi_control_border)));
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, MoviViews.dp(context, 44));
        boxParams.topMargin = MoviViews.dp(context, 6);
        field.addView(box, boxParams);
        input.setHint("제한 없음");
        input.setBackground(null);
        input.setPadding(0, 0, 0, 0);
        FrameLayout valueArea = new FrameLayout(context);
        box.addView(valueArea, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        valueArea.addView(input, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        input.setHorizontallyScrolling(true);
        TextView display = MoviViews.text(context, "", TextRole.LABEL, MoviViews.color(context, R.color.movi_text));
        display.setGravity(Gravity.CENTER_VERTICAL);
        display.setMaxLines(1);
        display.setEllipsize(TextUtils.TruncateAt.END);
        valueArea.addView(display, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        Runnable refresh = () -> {
            boolean editing = input.hasFocus();
            boolean empty = input.length() == 0;
            display.setText(empty ? input.getHint() : input.getText().toString());
            display.setTextColor(MoviViews.color(context, empty ? R.color.movi_secondary : R.color.movi_text));
            display.setVisibility(editing ? View.GONE : View.VISIBLE);
            input.setVisibility(editing ? View.VISIBLE : View.INVISIBLE);
        };
        input.setOnFocusChangeListener((view, focused) -> refresh.run());
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            context.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(), 0);
            input.clearFocus();
            return true;
        });
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { refresh.run(); }
        });
        display.setOnClickListener(view -> {
            input.setVisibility(View.VISIBLE);
            if (input.requestFocus()) {
                input.setSelection(input.length());
                context.getSystemService(InputMethodManager.class).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        refresh.run();
        TextView unit = MoviViews.text(context, units, TextRole.CAPTION, MoviViews.color(context, R.color.movi_secondary));
        LinearLayout.LayoutParams unitParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        unitParams.setMarginStart(MoviViews.dp(context, 8));
        box.addView(unit, unitParams);
    }

    private boolean readQuery() {
        PurchaseRange mileage = readRange(minMileage, maxMileage, mileageError, false);
        PurchaseRange budget = readRange(minPrice, maxPrice, priceError, true);
        if (mileage.error != null || budget.error != null) return false;
        draft.minMileage = mileage.minimum;
        draft.maxMileage = mileage.maximum;
        draft.minPrice = budget.minimum;
        draft.maxPrice = budget.maximum;
        draft.fuel = purchaseFuel;
        draft.priceType = draft.minPrice >= 0 || draft.maxPrice >= 0 ? ListingRepository.CASH : "";
        return true;
    }

    private PurchaseRange readRange(EditText minimum, EditText maximum, TextView message, boolean money) {
        PurchaseRange range = PurchaseRange.read(minimum.getText().toString(), maximum.getText().toString(), money);
        setBorder(minimum, range.field == PurchaseRange.Field.MINIMUM || range.field == PurchaseRange.Field.BOTH);
        setBorder(maximum, range.field == PurchaseRange.Field.MAXIMUM || range.field == PurchaseRange.Field.BOTH);
        if (range.error != null) message.setText(errorMessage(range.error));
        message.setVisibility(range.error == null ? View.GONE : View.VISIBLE);
        return range;
    }

    private String errorMessage(PurchaseRange.Error error) {
        switch (error) {
            case NEGATIVE: return "0 이상으로 입력해 주세요.";
            case FORMAT: return "숫자로 입력해 주세요.";
            case MILEAGE_DECIMAL: return "주행거리는 소수점 없이 입력해 주세요.";
            case BUDGET_PRECISION: return "소수점 아래 네 자리까지 입력해 주세요.";
            case OVERFLOW: return "입력한 숫자가 너무 커요. 값을 확인해 주세요.";
            case REVERSED: return "최댓값을 최솟값 이상으로 입력해 주세요.";
            default: throw new AssertionError(error);
        }
    }

    private void setBorder(EditText input, boolean invalid) {
        ((View) input.getParent().getParent()).setBackground(MoviViews.surface(context,
                MoviViews.color(context, R.color.movi_card), 16,
                MoviViews.color(context, invalid ? R.color.movi_error : R.color.movi_control_border)));
    }

    private void updateOptionsLabel() {
        optionCount.setText(draft.options.size() + "개 선택");
    }

    private void addLabel(String title, TextRole role, int topMargin) {
        TextView label = MoviViews.text(context, title, role, MoviViews.color(context, R.color.movi_text));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = MoviViews.dp(context, topMargin);
        form.addView(label, params);
    }

    private EditText addNumber(String title, long existing, boolean money) {
        EditText input = new EditText(context);
        input.setHint(title);
        MoviViews.applyTextRole(input, TextRole.LABEL);
        input.setSingleLine(true);
        input.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (existing >= 0) input.setText(money
                ? BigDecimal.valueOf(existing, 4).stripTrailingZeros().toPlainString() : Long.toString(existing));
        form.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return input;
    }
}
