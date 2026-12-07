package com.example.movi.listing;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;
import com.example.movi.ui.components.LookupNoticeView;
import com.example.movi.ui.components.SkeletonView;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import static com.example.movi.ui.components.MoviViews.*;

public final class SearchFlow extends FrameLayout {
    private enum Page { START, KEYWORD, KEYWORD_EMPTY, MANUFACTURER, MODEL, YEAR, PURCHASE, OPTIONS, RESULTS }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final ListingRepository repository;
    private final SearchFaults faults;
    private final LookupNoticeView lookupNotice;
    private final Runnable exit;
    private ListingRepository.Dataset dataset;
    private ListingRepository.Query confirmed;
    private ListingScreen results;
    private Bundle resultState;
    private Page page = Page.START;
    private String draftMake = "", draftModel = "", keyword = "";
    private int version;
    private EditText keywordInput;
    private View purchasePanel;
    private OptionPickerView optionsPanel;
    private boolean purchaseFromResults;

    public SearchFlow(Context context, Runnable exit, Bundle state, SearchFaults faults) {
        super(context);
        this.exit = exit;
        this.faults = faults;
        lookupNotice = new LookupNoticeView(context);
        repository = new ListingRepository(context.getAssets());
        confirmed = ListingRepository.Query.restore(state == null ? null : state.getBundle("confirmed"));
        if (state != null) {
            resultState = state.getBundle("results");
            keyword = state.getString("keyword", "");
        }
        showStart();
        if (resultState != null) {
            ListingRepository.Query submitted = ListingRepository.Query.restore(resultState.getBundle("query"));
            showResults(submitted, resultState);
        }
    }

    public Bundle save() {
        Bundle state = new Bundle();
        state.putBundle("confirmed", confirmed.save());
        state.putString("keyword", keyword);
        if (page == Page.RESULTS && results != null) state.putBundle("results", results.save());
        return state;
    }

    public void dispose() {
        version++;
        handler.removeCallbacksAndMessages(null);
        loader.shutdownNow();
        if (results != null) results.dispose();
    }

    public void goBack() {
        switch (page) {
            case START: exit.run(); break;
            case KEYWORD: showStart(); break;
            case KEYWORD_EMPTY: showKeyword(); break;
            case MANUFACTURER: showStart(); break;
            case MODEL: showChoices(Page.MANUFACTURER); break;
            case YEAR: showChoices(Page.MODEL); break;
            case PURCHASE: closePurchase(); break;
            case OPTIONS:
                if (optionsPanel != null) optionsPanel.back();
                else closeOptions();
                break;
            case RESULTS:
                if (results != null && results.closeDetails()) break;
                boolean keywordResult = results != null && !results.currentKeyword().isEmpty();
                if (keywordResult) showKeyword();
                else showStart();
                break;
        }
    }

    private void showStart() {
        reset(Page.START);
        Context context = getContext();
        LinearLayout layout = column();
        addView(layout, fill());
        ScrollView scroll = scroll();
        layout.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout body = column();
        body.setPadding(dp(context, 24), dp(context, 24), dp(context, 24), dp(context, 8));
        scroll.addView(body);
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(text(context, "어떤 차를 찾으세요?", TextRole.TITLE, color(context, R.color.movi_text)),
                new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        body.addView(titleRow);

        TextView search = text(context, "제조사나 모델명을 검색해 보세요", TextRole.BODY, color(context, R.color.movi_secondary));
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        search.setBackgroundResource(R.drawable.movi_search_field);
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_movi_search, 0, 0, 0);
        search.setCompoundDrawablePadding(dp(context, 8));
        body.addView(search, rowParams(52, 14));
        search.setOnClickListener(view -> showKeyword());

        body.addView(actionRow(R.drawable.ic_movi_vehicle, "모델로 찾기", "제조사 · 모델 · 연식",
                () -> showChoices(Page.MANUFACTURER)), rowParams(80, 28));
        View divider = new View(context);
        divider.setBackgroundColor(color(context, R.color.movi_border));
        body.addView(divider, rowParams(1, 4));
        body.addView(actionRow(R.drawable.ic_movi_filter, "조건으로 찾기", "연료 · 주행거리 · 옵션 · 예산",
                this::showPurchaseConditions), rowParams(80, 4));

        LinearLayout summary = column();
        summary.setBackground(surface(context, color(context, R.color.movi_card), 14, 0));
        summary.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16));
        body.addView(summary, rowParams(LayoutParams.WRAP_CONTENT, 26));
        summary.addView(text(context, "선택한 조건", TextRole.ITEM_TITLE, color(context, R.color.movi_text)));
        summary.addView(summaryRow("차종 범위", vehicleSummary()), rowParams(LayoutParams.WRAP_CONTENT, 12));
        summary.addView(summaryRow("구매 조건", purchaseSummary()), rowParams(LayoutParams.WRAP_CONTENT, 12));

        boolean hasConditions = confirmed.hasConditions();
        if (hasConditions) {
            TextView resetConditions = text(context, "조건 초기화", TextRole.CAPTION, color(context, R.color.movi_text));
            resetConditions.setGravity(Gravity.CENTER);
            resetConditions.setBackground(new InsetDrawable(surface(context, color(context, R.color.movi_card),
                    16, color(context, R.color.movi_border)), 0, dp(context, 6), 0, dp(context, 6)));
            LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(dp(context, 80), dp(context, 44));
            resetParams.gravity = Gravity.CENTER_HORIZONTAL;
            layout.addView(resetConditions, resetParams);
            resetConditions.setOnClickListener(view -> {
                confirmed = new ListingRepository.Query();
                showStart();
            });
        }
        TextView searchButton = primaryButton("매물 검색");
        LinearLayout.LayoutParams buttonParams = rowParams(52, 8);
        buttonParams.setMargins(dp(context, 24), dp(context, hasConditions ? 6 : 8), dp(context, 24), dp(context, 84));
        layout.addView(searchButton, buttonParams);
        searchButton.setEnabled(dataset != null);
        searchButton.setOnClickListener(view -> showResults(confirmed, null));
        if (dataset != null) updateSearchButton(searchButton);
        else fetchDataset(searchButton);
    }

    private void fetchDataset(TextView searchButton) {
        int request = version;
        searchButton.setText("매물 수 확인 중");
        loader.execute(() -> {
            try {
                ListingRepository.Dataset loaded = repository.load();
                handler.post(() -> {
                    if (loader.isShutdown()) return;
                    dataset = loaded;
                    if (request != version) return;
                    updateSearchButton(searchButton);
                });
            } catch (IOException | org.json.JSONException error) {
                handler.post(() -> {
                    if (request != version) return;
                    searchButton.setText("다시 시도");
                    searchButton.setEnabled(true);
                    searchButton.setOnClickListener(view -> showStart());
                    notice("매물 수를 확인하지 못했어요.");
                });
            }
        });
    }

    public void acceptComparison(String manufacturer, String model, String code, String trim) {
        if (model == null || model.isEmpty()) return;
        reset(Page.START);
        int request = version;
        loader.execute(() -> {
            try {
                ListingRepository.Dataset loaded = repository.load();
                boolean knownModel = loaded.catalogModel(manufacturer, model) != null;
                boolean compatible = knownModel && (code == null || code.isEmpty())
                        && (trim == null || trim.isEmpty());
                for (ListingRepository.Listing item : loaded.listings) {
                    if (!item.model.equals(model) || (manufacturer != null && !manufacturer.isEmpty()
                            && !manufacturer.equals(item.manufacturer))) continue;
                    knownModel = true;
                    if ((code == null || code.isEmpty() || code.equals(item.modelCode))
                            && (trim == null || trim.isEmpty() || trim.equals(item.trim))) compatible = true;
                }
                boolean hasModel = knownModel;
                boolean hasMatch = compatible;
                handler.post(() -> {
                    if (request != version) return;
                    dataset = loaded;
                    if (hasMatch) {
                        confirmed.manufacturer = manufacturer == null ? "" : manufacturer;
                        confirmed.model = model;
                        confirmed.modelCode = code == null ? "" : code;
                        confirmed.trim = trim == null ? "" : trim;
                        confirmed.year = 0;
                        showStart();
                    } else {
                        showHandoffError(hasModel);
                    }
                });
            } catch (IOException | org.json.JSONException error) {
                handler.post(() -> {
                    if (request != version) return;
                    showStart();
                    notice("차종 정보를 불러오지 못했어요.");
                });
            }
        });
    }

    private void showHandoffError(boolean knownModel) {
        reset(Page.KEYWORD);
        Context context = getContext();
        LinearLayout layout = column();
        addView(layout, fill());
        layout.addView(toolbar("비교에서 받은 차종", false), rowParams(60, 0));
        LinearLayout message = column();
        message.setGravity(Gravity.CENTER);
        message.setPadding(dp(context, 24), 0, dp(context, 24), dp(context, 84));
        layout.addView(message, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        message.addView(text(context, knownModel ? "세대와 트림이 맞지 않아요" : "차종을 다시 골라 주세요", TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
        TextView description = text(context, knownModel
                        ? "비교에서 고른 세대에 해당 트림이 없어요. 차종을 다시 골라 주세요."
                        : "선택했던 모델을 확인할 수 없어요.", TextRole.DETAIL, color(context, R.color.movi_secondary));
        description.setGravity(Gravity.CENTER);
        message.addView(description, rowParams(LayoutParams.WRAP_CONTENT, 12));
        TextView retry = primaryButton("차종 다시 고르기");
        message.addView(retry, rowParams(52, 20));
        retry.setOnClickListener(view -> showChoices(Page.MANUFACTURER));
    }

    private void updateSearchButton(TextView button) {
        int total = dataset.search(confirmed).size();
        button.setText(String.format(Locale.KOREA, "%,d대 매물 검색", total));
        button.setEnabled(true);
    }

    private void showKeyword() {
        reset(Page.KEYWORD);
        Context context = getContext();
        LinearLayout layout = column();
        addView(layout, fill());
        layout.addView(toolbar("검색", false), rowParams(60, 0));

        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(surface(context, color(context, R.color.movi_card), 12,
                color(context, R.color.movi_focus)));
        LinearLayout.LayoutParams params = rowParams(52, 20);
        params.setMargins(dp(context, 24), dp(context, 20), dp(context, 24), 0);
        layout.addView(bar, params);
        ImageButton submit = iconButton(R.drawable.ic_movi_search, "검색", this::submitKeyword);
        bar.addView(submit, new LinearLayout.LayoutParams(dp(context, 42), LayoutParams.MATCH_PARENT));
        EditText input = new EditText(context);
        keywordInput = input;
        input.setSingleLine();
        applyTextRole(input, TextRole.BODY);
        input.setTextColor(color(context, R.color.movi_text));
        input.setHintTextColor(color(context, R.color.movi_secondary));
        input.setHint("제조사나 모델명을 검색해 보세요");
        input.setBackground(null);
        input.setPadding(0, 0, 0, 0);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setText(keyword);
        input.setSelection(input.length());
        bar.addView(input, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        ImageButton clear = iconButton(R.drawable.ic_movi_clear, "검색어 지우기", () -> input.setText(""));
        bar.addView(clear, new LinearLayout.LayoutParams(dp(context, 44), LayoutParams.MATCH_PARENT));
        clear.setVisibility(keyword.isEmpty() ? INVISIBLE : VISIBLE);
        ScrollView suggestions = scroll();
        layout.addView(suggestions, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout rows = column();
        rows.setPadding(dp(context, 24), dp(context, 16), dp(context, 24), 0);
        suggestions.addView(rows);
        suggestions.setPadding(0, 0, 0, dp(context, 84));
        ViewCompat.setOnApplyWindowInsetsListener(suggestions, (view, insets) -> {
            int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int system = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            view.setPadding(0, 0, 0, Math.max(dp(context, 84), ime - system + dp(context, 12)));
            return insets;
        });
        input.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            submitKeyword();
            return true;
        });
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                keyword = s.toString();
                clear.setVisibility(keyword.isEmpty() ? INVISIBLE : VISIBLE);
                renderKeywordSuggestions(rows);
                suggestions.scrollTo(0, 0);
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        input.requestFocus();
        int request = version;
        if (dataset != null) renderKeywordSuggestions(rows);
        else loader.execute(() -> {
            try {
                ListingRepository.Dataset loaded = repository.load();
                handler.post(() -> {
                    if (request != version || page != Page.KEYWORD) return;
                    dataset = loaded;
                    renderKeywordSuggestions(rows);
                });
            } catch (IOException | org.json.JSONException error) {
                handler.post(() -> {
                    if (request == version && page == Page.KEYWORD) notice("차종 목록을 불러오지 못했어요");
                });
            }
        });
        handler.postDelayed(() -> {
            if (request == version) context.getSystemService(InputMethodManager.class)
                    .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        }, 150);
    }

    private void renderKeywordSuggestions(LinearLayout rows) {
        rows.removeAllViews();
        if (dataset == null || keyword.trim().isEmpty()) return;
        Context context = getContext();
        List<ListingRepository.ModelSuggestion> matches = dataset.suggestModels(keyword);
        if (matches.isEmpty()) return;
        TextView heading = text(context, "차량 모델", TextRole.SUPPORTING, color(context, R.color.movi_secondary));
        heading.setPadding(dp(context, 4), 0, dp(context, 4), 0);
        ViewCompat.setAccessibilityHeading(heading, true);
        rows.addView(heading, rowParams(28, 0));
        TypedValue feedback = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, feedback, true);
        for (ListingRepository.ModelSuggestion suggestion : matches) {
            ListingRepository.Listing item = suggestion.listing;
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(feedback.resourceId);
            row.setPadding(dp(context, 4), 0, dp(context, 4), 0);
            rows.addView(row, rowParams(64, 0));

            LinearLayout labels = column();
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
            row.addView(labels, labelParams);
            labels.addView(text(context, item.title(), TextRole.LABEL, color(context, R.color.movi_text)));
            String years = suggestion.firstYear == suggestion.lastYear ? suggestion.firstYear + "년식"
                    : suggestion.firstYear + "~" + suggestion.lastYear + "년식";
            labels.addView(text(context, years, TextRole.DETAIL, color(context, R.color.movi_secondary)),
                    rowParams(LayoutParams.WRAP_CONTENT, 4));
            row.setOnClickListener(view -> {
                ListingRepository.Query query = new ListingRepository.Query();
                query.copyPurchaseConditionsFrom(confirmed);
                query.manufacturer = item.manufacturer;
                query.model = item.model;
                query.modelCode = item.modelCode;
                query.keyword = item.model;
                showResults(query, null);
            });
        }
    }

    private void submitKeyword() {
        if (page != Page.KEYWORD || keyword.trim().isEmpty()) return;
        String value = keyword.trim();
        if (dataset != null) {
            resolveKeyword(value);
            return;
        }
        int request = ++version;
        loader.execute(() -> {
            try {
                ListingRepository.Dataset loaded = repository.load();
                handler.post(() -> {
                    if (request != version || page != Page.KEYWORD || !value.equals(keyword.trim())) return;
                    dataset = loaded;
                    resolveKeyword(value);
                });
            } catch (IOException | org.json.JSONException error) {
                handler.post(() -> {
                    if (request == version && page == Page.KEYWORD) notice("차종 목록을 불러오지 못했어요");
                });
            }
        });
    }

    private void resolveKeyword(String value) {
        if (!dataset.knowsKeyword(value)) {
            showKeywordFailure(value);
            return;
        }
        ListingRepository.Query submitted = ListingRepository.Query.restore(confirmed.save());
        submitted.keyword = value;
        showResults(submitted, null);
    }

    private void showKeywordFailure(String submitted) {
        reset(Page.KEYWORD_EMPTY);
        Context context = getContext();
        LinearLayout page = column();
        addView(page, fill());
        page.addView(toolbar("검색", false), rowParams(60, 0));
        ScrollView scroll = scroll();
        page.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout body = column();
        body.setPadding(dp(context, 24), dp(context, 20), dp(context, 24), dp(context, 84));
        scroll.addView(body);

        TextView search = text(context, submitted, TextRole.BODY, color(context, R.color.movi_text));
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        search.setBackground(surface(context, color(context, R.color.movi_card), 12, color(context, R.color.movi_focus)));
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_movi_search, 0, 0, 0);
        search.setCompoundDrawablePadding(dp(context, 8));
        search.setOnClickListener(view -> showKeyword());
        body.addView(search, rowParams(52, 0));

        LinearLayout message = column();
        int inset = dp(context, 16);
        message.setPadding(inset, inset, inset, inset);
        message.setBackground(surface(context, color(context, R.color.movi_card), 16, 0));
        body.addView(message, rowParams(LayoutParams.WRAP_CONTENT, 16));
        message.addView(text(context, "일치하는 차종이 없어요", TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
        message.addView(text(context, "모델명이나 철자를 다시 확인해 보세요.", TextRole.BODY,
                color(context, R.color.movi_secondary)), rowParams(LayoutParams.WRAP_CONTENT, 12));

        TextView edit = primaryButton("검색어 수정");
        edit.setOnClickListener(view -> showKeyword());
        body.addView(edit, rowParams(52, 16));
    }

    public void openListings() {
        showResults(new ListingRepository.Query(), null);
    }

    private void showResults(ListingRepository.Query submitted, Bundle state) {
        reset(Page.RESULTS);
        Bundle initial = state == null ? new Bundle() : new Bundle(state);
        initial.putBundle("query", submitted.save());
        results = new ListingScreen(getContext(), this::goBack, initial, faults, this::showKeyword,
                draft -> openPurchase(draft, true));
        addView(results, fill());
    }

    private void showPurchaseConditions() {
        openPurchase(confirmed, false);
    }

    private void openPurchase(ListingRepository.Query draft, boolean fromResults) {
        if (fromResults) {
            page = Page.PURCHASE;
            results.setVisibility(GONE);
        } else reset(Page.PURCHASE);
        purchaseFromResults = fromResults;
        PurchaseConditionsForm purchaseForm = new PurchaseConditionsForm(getContext(), draft);
        purchasePanel = purchaseForm.purchasePage(this::closePurchase, updated -> {
            if (fromResults) {
                if (updated.keyword.isEmpty()) confirmed = ListingRepository.Query.restore(updated.save());
                else confirmed.copyPurchaseConditionsFrom(updated);
                closePurchase();
                results.applyQuery(updated);
            } else {
                confirmed = updated;
                showStart();
            }
        }, this::showOptions);
        addView(purchasePanel, fill());
    }

    private void closePurchase() {
        if (!purchaseFromResults) {
            showStart();
            return;
        }
        removeView(purchasePanel);
        purchasePanel = null;
        purchaseFromResults = false;
        results.setVisibility(VISIBLE);
        page = Page.RESULTS;
    }

    private void showOptions(Set<String> selected, Consumer<Set<String>> done) {
        page = Page.OPTIONS;
        purchasePanel.setVisibility(GONE);
        if (dataset != null) {
            attachOptions(dataset, selected, done);
            return;
        }
        int request = ++version;
        loader.execute(() -> {
            try {
                ListingRepository.Dataset loaded = repository.load();
                handler.post(() -> {
                    if (request != version || page != Page.OPTIONS) return;
                    dataset = loaded;
                    attachOptions(dataset, selected, done);
                });
            } catch (IOException | org.json.JSONException error) {
                handler.post(() -> {
                    if (request != version || page != Page.OPTIONS) return;
                    closeOptions();
                    notice("옵션을 불러오지 못했어요.");
                });
            }
        });
    }

    private void attachOptions(ListingRepository.Dataset source, Set<String> selected, Consumer<Set<String>> done) {
        optionsPanel = new OptionPickerView(getContext(), source, faults, selected, done, this::closeOptions);
        addView(optionsPanel, fill());
    }

    private void closeOptions() {
        version++;
        if (optionsPanel != null) removeView(optionsPanel);
        optionsPanel = null;
        page = Page.PURCHASE;
        purchasePanel.setVisibility(VISIBLE);
    }

    private void showChoices(Page stage) {
        reset(stage);
        Context context = getContext();
        String title;
        String fault;
        if (stage == Page.MANUFACTURER) {
            title = "제조사 선택";
            fault = "manufacturer";
        } else if (stage == Page.MODEL) {
            title = "모델 선택";
            fault = "model";
        } else {
            title = "연식 선택";
            fault = "year";
        }
        LinearLayout layout = column();
        addView(layout, fill());
        View loadingHeader = toolbar(title, true);
        layout.addView(loadingHeader, rowParams(60, 0));
        ScrollView scroll = scroll();
        scroll.setPadding(dp(context, 24), dp(context, 20), dp(context, 24), dp(context, 84));
        layout.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout options = column();
        scroll.addView(options);
        if (stage != Page.MANUFACTURER) {
            String subtitle = stage == Page.MODEL ? draftMake : draftMake + " · " + draftModel;
            options.addView(text(context, subtitle, TextRole.SECTION_TITLE, color(context, R.color.movi_text)),
                    rowParams(LayoutParams.WRAP_CONTENT, 0));
        }
        View progress = modelLoadingCard();
        options.addView(progress, rowParams(76, 20));
        int request = version;
        String make = draftMake;
        String model = draftModel;
        long startedAt = SystemClock.uptimeMillis();
        loader.execute(() -> {
            try {
                faults.check(fault);
                ListingRepository.Dataset loaded = repository.load();
                if (stage == Page.MANUFACTURER && loaded.manufacturerLookupFailsOnce) {
                    faults.failFirstAttempt("mock-manufacturer");
                }
                ListingRepository.CatalogModel catalogModel = stage == Page.YEAR
                        ? loaded.catalogModel(make, model) : null;
                boolean unavailable = (stage == Page.MODEL && loaded.manufacturersWithoutModels.contains(make))
                        || (catalogModel != null && catalogModel.yearLookupUnavailable);
                List<String> values = choices(stage, loaded, make, model);
                handler.post(() -> {
                    if (request != version) return;
                    Runnable ready = () -> {
                        if (request != version) return;
                        options.removeView(progress);
                        if (unavailable) {
                            notice(title.replace(" 선택", "") + " 목록을 불러오지 못했어요");
                            return;
                        }
                        if (stage != Page.MANUFACTURER) {
                            layout.removeView(loadingHeader);
                            layout.addView(toolbar(title, false), 0, rowParams(60, 0));
                        }
                        renderChoices(options, stage, make, model, values);
                    };
                    long minimum = faults.take(fault + "_loading") ? 2300
                            : catalogModel != null || unavailable ? 1200 : 320;
                    handler.postAtTime(ready, startedAt + minimum);
                });
            } catch (IOException | org.json.JSONException error) {
                handler.postAtTime(() -> {
                    if (request != version) return;
                    options.removeView(progress);
                    notice(title.replace(" 선택", "") + " 목록을 불러오지 못했어요");
                }, startedAt + 320);
            }
        });
    }

    private void renderChoices(LinearLayout options, Page stage, String make, String model, List<String> values) {
        Context context = getContext();
        options.removeAllViews();
        if (stage == Page.MODEL) {
            LinearLayout heading = new LinearLayout(context);
            heading.setGravity(Gravity.CENTER_VERTICAL);
            heading.addView(text(context, make, TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
            TextView count = text(context, values.size() + "개 모델", TextRole.SUPPORTING,
                    color(context, R.color.movi_secondary));
            count.setPadding(dp(context, 8), 0, 0, 0);
            heading.addView(count);
            options.addView(heading, rowParams(24, 12));
        } else if (stage == Page.YEAR) {
            options.addView(text(context, make, TextRole.SUPPORTING, color(context, R.color.movi_secondary)),
                    rowParams(20, 0));
            options.addView(text(context, model, TextRole.SECTION_TITLE, color(context, R.color.movi_text)),
                    rowParams(24, 4));
        }
        addChoice(options, "전체", stage == Page.MANUFACTURER ? 0 : 16, 54, () -> select(stage, ""));
        if (stage != Page.MANUFACTURER && !values.isEmpty()) {
            View separator = new View(context);
            separator.setBackgroundColor(color(context, R.color.movi_border));
            options.addView(separator, rowParams(1, 8));
        }
        for (String value : values) {
            addChoice(options, stage == Page.YEAR ? value + "년" : value, 8, 52, () -> select(stage, value));
        }
    }

    private List<String> choices(Page stage, ListingRepository.Dataset rows, String make, String model) {
        SortedSet<String> values = stage == Page.YEAR
                ? new TreeSet<>(Collections.reverseOrder()) : new TreeSet<>();
        for (ListingRepository.Listing item : rows.listings) {
            if (stage == Page.MANUFACTURER) values.add(item.manufacturer);
            else if (stage == Page.MODEL && make.equals(item.manufacturer)) values.add(item.model);
            else if (stage == Page.YEAR && make.equals(item.manufacturer) && model.equals(item.model)) {
                values.add(String.valueOf(item.year));
            }
        }
        for (ListingRepository.CatalogModel entry : rows.catalogModels) {
            if (stage == Page.MANUFACTURER) values.add(entry.manufacturer);
            if (stage == Page.MODEL && make.equals(entry.manufacturer)) values.add(entry.model);
        }
        if (stage == Page.MANUFACTURER) values.addAll(rows.manufacturersWithoutModels);
        List<String> ordered = new ArrayList<>(values);
        if (stage == Page.MANUFACTURER && ordered.remove("현대")) ordered.add(0, "현대");
        return ordered;
    }

    private View modelLoadingCard() {
        Context context = getContext();
        SkeletonView skeleton = new SkeletonView(context);
        skeleton.setBackground(surface(context, color(context, R.color.movi_card), 12, 0));
        skeleton.setContentDescription("목록을 불러오는 중");
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        skeleton.addView(card, fill());
        int available = getResources().getDisplayMetrics().widthPixels - dp(context, 80);
        int[] widths = {136, 208, 171};
        for (int i = 0; i < widths.length; i++) {
            View line = new View(context);
            line.setBackground(surface(context, color(context, R.color.movi_border), 6, 0));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Math.max(0, Math.min(dp(context, widths[i]), available)), dp(context, 9));
            if (i > 0) params.topMargin = dp(context, 12);
            card.addView(line, params);
        }
        return skeleton;
    }

    private void select(Page stage, String value) {
        if (stage == Page.MANUFACTURER && !value.isEmpty()) {
            draftMake = value;
            draftModel = "";
            showChoices(Page.MODEL);
            return;
        }
        if (stage == Page.MODEL && !value.isEmpty()) {
            draftModel = value;
            showChoices(Page.YEAR);
            return;
        }
        confirmed.manufacturer = stage == Page.MANUFACTURER ? "" : draftMake;
        confirmed.model = stage == Page.YEAR ? draftModel : "";
        confirmed.modelCode = "";
        confirmed.trim = "";
        confirmed.year = stage == Page.YEAR && !value.isEmpty() ? Integer.parseInt(value) : 0;
        showStart();
    }

    private void reset(Page next) {
        version++;
        if (keywordInput != null) {
            getContext().getSystemService(InputMethodManager.class)
                    .hideSoftInputFromWindow(keywordInput.getWindowToken(), 0);
            keywordInput = null;
        }
        if (results != null) {
            results.dispose();
            results = null;
        }
        purchasePanel = null;
        optionsPanel = null;
        purchaseFromResults = false;
        lookupNotice.clear();
        removeAllViews();
        page = next;
    }

    private String vehicleSummary() {
        List<String> labels = new ArrayList<>();
        for (String value : new String[]{confirmed.manufacturer, confirmed.model, confirmed.modelCode, confirmed.trim}) {
            if (!value.isEmpty()) labels.add(value);
        }
        if (confirmed.year > 0) labels.add(confirmed.year + "년식");
        return labels.isEmpty() ? "전체" : String.join(" · ", labels);
    }

    private String purchaseSummary() {
        List<String> labels = new ArrayList<>();
        if (!confirmed.fuel.isEmpty()) labels.add(confirmed.fuel);
        if (confirmed.minMileage >= 0 || confirmed.maxMileage >= 0) labels.add("주행거리");
        if (!confirmed.options.isEmpty()) labels.add("옵션 " + confirmed.options.size() + "개");
        if (confirmed.minPrice >= 0 || confirmed.maxPrice >= 0) labels.add("현금 예산");
        return labels.isEmpty() ? "제한 없음" : String.join(" · ", labels);
    }

    private View toolbar(String title, boolean close) {
        Context context = getContext();
        FrameLayout bar = new FrameLayout(context);
        ImageButton back = iconButton(R.drawable.ic_movi_back, "뒤로", this::goBack);
        FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(
                dp(context, 44), dp(context, 44), Gravity.START | Gravity.CENTER_VERTICAL);
        backParams.setMarginStart(dp(context, 12));
        bar.addView(back, backParams);
        TextView heading = text(context, title, TextRole.SECTION_TITLE, color(context, R.color.movi_text));
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
        titleParams.setMarginStart(dp(context, 64));
        bar.addView(heading, titleParams);
        if (close) {
            ImageButton button = iconButton(R.drawable.ic_movi_close, "닫기", this::showStart);
            FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(
                    dp(context, 44), dp(context, 44), Gravity.END | Gravity.CENTER_VERTICAL);
            closeParams.setMarginEnd(dp(context, 12));
            bar.addView(button, closeParams);
        }
        return bar;
    }

    private View actionRow(int icon, String title, String caption, Runnable action) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView image = new ImageView(context);
        image.setImageResource(icon);
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setBackground(surface(context, color(context, R.color.movi_subtle), 12, 0));
        row.addView(image, new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        LinearLayout words = column();
        LinearLayout.LayoutParams wordParams = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        wordParams.setMarginStart(dp(context, 12));
        row.addView(words, wordParams);
        words.addView(text(context, title, TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
        words.addView(text(context, caption, TextRole.SUPPORTING, color(context, R.color.movi_secondary)),
                rowParams(LayoutParams.WRAP_CONTENT, 6));
        ImageView next = new ImageView(context);
        next.setImageResource(R.drawable.ic_movi_next);
        next.setScaleType(ImageView.ScaleType.CENTER);
        row.addView(next, new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        row.setOnClickListener(view -> action.run());
        return row;
    }

    private View summaryRow(String label, String value) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.addView(text(context, label, TextRole.SUPPORTING, color(context, R.color.movi_secondary)),
                new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView result = text(context, value, TextRole.LABEL, color(context, R.color.movi_text));
        result.setGravity(Gravity.END);
        row.addView(result);
        return row;
    }

    private void addChoice(LinearLayout options, String label, int margin, int height, Runnable action) {
        Context context = getContext();
        TextView row = text(context, label, TextRole.ITEM_TITLE, color(context, R.color.movi_text));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(context, 16), 0, dp(context, 20), 0);
        row.setBackground(surface(context, color(context, R.color.movi_card), 12, 0));
        row.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_next, 0);
        row.setOnClickListener(view -> action.run());
        options.addView(row, rowParams(height, margin));
    }

    private void notice(String message) {
        if (lookupNotice.getParent() == null) addView(lookupNotice, lookupNotice.aboveBottomBar());
        lookupNotice.show(message, false);
    }

    private TextView primaryButton(String title) {
        Context context = getContext();
        TextView button = text(context, title, TextRole.ITEM_TITLE, color(context, R.color.movi_on_action));
        button.setGravity(Gravity.CENTER);
        button.setBackground(surface(context, color(context, R.color.movi_action), 12, 0));
        return button;
    }

    private ImageButton iconButton(int icon, String description, Runnable action) {
        Context context = getContext();
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setImageTintList(ColorStateList.valueOf(color(context, R.color.movi_text)));
        button.setBackgroundResource(android.R.drawable.list_selector_background);
        button.setContentDescription(description);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private ScrollView scroll() {
        ScrollView scroll = new ScrollView(getContext());
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        return scroll;
    }

    private FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }

    private LinearLayout.LayoutParams rowParams(int height, int margin) {
        Context context = getContext();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT,
                height < 0 ? height : dp(context, height));
        params.topMargin = dp(context, margin);
        return params;
    }
}
