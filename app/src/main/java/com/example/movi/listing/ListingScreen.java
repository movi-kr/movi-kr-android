package com.example.movi.listing;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;
import com.example.movi.ui.components.ListingCardView;
import com.example.movi.ui.components.LookupNoticeView;
import com.example.movi.ui.components.SkeletonView;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import static com.example.movi.ui.components.MoviViews.*;

public final class ListingScreen extends FrameLayout {
    private static final int PAGE_SIZE = 16;
    private static final String TAG = "ListingScreen";

    private final ListingRepository repository;
    private final SearchFaults faults;
    private int pageSize = PAGE_SIZE;
    private final Runnable editKeyword;
    private final Consumer<ListingRepository.Query> openConditions;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService photos = Executors.newSingleThreadExecutor();
    private final LruCache<String, Bitmap> photoCache = new LruCache<>(16);
    private final Set<String> expanded = new HashSet<>();
    private final TextView count;
    private final LinearLayout chips;
    private final HorizontalScrollView chipScroll;
    private final View headerDivider;
    private final ScrollView scroll;
    private final LinearLayout cards;
    private final LookupNoticeView pageNotice;
    private ListingRepository.Dataset dataset;
    private ListingRepository.Query query;
    private List<ListingRepository.Listing> matches = Collections.emptyList();
    private int loaded, request, restoreCount, restoreScroll;
    private int pageFailureScroll = -1;
    private boolean paging;
    private boolean emptyHeader;
    private ListingDetailView detail;
    private String detailChange = "";
    private ListingRepository.Listing detailOriginal;

    public ListingScreen(Context context, Runnable back, Bundle state, SearchFaults faults,
                         Runnable editKeyword,
                         Consumer<ListingRepository.Query> openConditions) {
        super(context);
        repository = new ListingRepository(context.getAssets());
        this.faults = faults;
        this.editKeyword = editKeyword;
        this.openConditions = openConditions;
        query = ListingRepository.Query.restore(state == null ? null : state.getBundle("query"));
        if (state != null) {
            List<String> restored = state.getStringArrayList("expanded");
            if (restored != null) expanded.addAll(restored);
            restoreCount = state.getInt("loaded");
            restoreScroll = state.getInt("scroll");
        }

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        addView(layout, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        FrameLayout navigation = new FrameLayout(context);
        navigation.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        layout.addView(navigation, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 60)));
        count = text(context, "매물 리스트", TextRole.ITEM_TITLE, color(context, R.color.movi_text));
        count.setTranslationY(dp(context, 2));
        ViewCompat.setAccessibilityHeading(count, true);
        navigation.addView(count, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        ImageButton backButton = new ImageButton(context);
        backButton.setImageResource(R.drawable.ic_movi_back);
        backButton.setImageTintList(ColorStateList.valueOf(color(context, R.color.movi_text)));
        backButton.setBackgroundResource(android.R.drawable.list_selector_background);
        backButton.setContentDescription("뒤로");
        backButton.setOnClickListener(view -> back.run());
        navigation.addView(backButton, new FrameLayout.LayoutParams(dp(context, 44),
                dp(context, 44), Gravity.START | Gravity.CENTER_VERTICAL));

        chipScroll = new HorizontalScrollView(context);
        chipScroll.setHorizontalScrollBarEnabled(false);
        layout.addView(chipScroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 48)));
        chips = new LinearLayout(context);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        chipScroll.addView(chips, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        headerDivider = new View(context);
        headerDivider.setBackgroundColor(color(context, R.color.movi_border));
        layout.addView(headerDivider, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 1)));

        scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(context, 16), dp(context, 12), dp(context, 16), dp(context, 92));
        layout.addView(scroll, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        cards = new LinearLayout(context);
        cards.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(cards, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            if (pageFailureScroll >= 0) {
                if (y >= pageFailureScroll) return;
                pageFailureScroll = -1;
            }
            int remaining = cards.getBottom() + scroll.getPaddingBottom() - scroll.getHeight() - y;
            if (y > oldY && remaining <= dp(context, 420)) nextPage();
        });

        pageNotice = new LookupNoticeView(context);
        addView(pageNotice, pageNotice.aboveBottomBar());

        updateChips();
        loadDataset();
    }

    public Bundle save() {
        Bundle bundle = new Bundle();
        bundle.putBundle("query", query.save());
        bundle.putInt("loaded", loaded);
        bundle.putInt("scroll", scroll.getScrollY());
        bundle.putStringArrayList("expanded", new ArrayList<>(expanded));
        return bundle;
    }

    String currentKeyword() {
        return query.keyword;
    }

    public void dispose() {
        request++;
        worker.shutdownNow();
        photos.shutdownNow();
    }

    private void loadDataset() {
        showLoading();
        int version = ++request;
        worker.execute(() -> {
            try {
                faults.check("results");
                ListingRepository.Dataset result = repository.load();
                ListingRepository.CatalogModel model = result.catalogModel(query.manufacturer, query.model);
                if (model != null && model.listingLookupFailsOnce) {
                    faults.failFirstAttempt("mock-results:" + model.model);
                }
                post(() -> {
                    if (version != request) return;
                    dataset = result;
                    if (model != null && model.nextPageFailsOnce) {
                        pageSize = 2;
                        int bottom = Math.max(dp(getContext(), 168), scroll.getHeight() - dp(getContext(), 464));
                        scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(), scroll.getPaddingRight(), bottom);
                    }
                    updateChips();
                    if (faults.take("results_loading")) postDelayed(() -> {
                        if (version == request) search(false);
                    }, 2300);
                    else search(false);
                });
            } catch (IOException | org.json.JSONException exception) {
                Log.w(TAG, "Unable to load listing assets", exception);
                post(() -> {
                    if (version == request) {
                        cards.removeAllViews();
                        showNotice("매물을 불러오지 못했어요", version);
                    }
                });
            }
        });
    }

    private void search(boolean refresh) {
        int version = ++request;
        long startedAt = SystemClock.uptimeMillis();
        boolean staleResponse = faults.take("late_response");
        ListingRepository.Query submitted = ListingRepository.Query.restore(query.save());
        matches = Collections.emptyList();
        loaded = 0;
        paging = false;
        pageFailureScroll = -1;
        pageNotice.clear();
        showLoading();
        worker.execute(() -> {
            final List<ListingRepository.Listing> result;
            try {
                if (refresh) {
                    faults.check("requery");
                    ListingRepository.CatalogModel model = dataset.catalogModel(submitted.manufacturer, submitted.model);
                    if (model != null && model.listingLookupFailsOnce) {
                        faults.failFirstAttempt("mock-requery:" + model.model);
                    }
                }
                result = dataset.search(submitted);
            } catch (IOException exception) {
                post(() -> {
                    if (version != request) return;
                    cards.removeAllViews();
                    showNotice("매물을 불러오지 못했어요", version);
                });
                return;
            }
            Runnable present = () -> {
                if (version != request) return;
                cards.removeAllViews();
                matches = result;
                count.setText(String.format(Locale.KOREA, "매물 %,d대", matches.size()));
                if (matches.isEmpty()) {
                    showEmpty();
                    return;
                }
                int firstPage = Math.min(matches.size(), Math.max(pageSize, restoreCount));
                append(matches.subList(0, firstPage));
                int offset = restoreScroll;
                restoreCount = 0;
                restoreScroll = 0;
                if (offset != 0) scroll.post(() -> scroll.scrollTo(0, offset));
            };
            if (staleResponse) {
                postDelayed(present, 1600);
                post(() -> {
                    if (version != request) return;
                    ListingRepository.Query newer = ListingRepository.Query.restore(submitted.save());
                    newer.model = "EV3";
                    applyQuery(newer);
                });
            } else postDelayed(present, Math.max(0L, startedAt + 320 - SystemClock.uptimeMillis()));
        });
    }

    private void nextPage() {
        if (paging || loaded == 0 || loaded >= matches.size()) return;
        paging = true;
        int version = request;
        int start = loaded;
        ListingRepository.CatalogModel model = dataset.catalogModel(query.manufacturer, query.model);
        List<ListingRepository.Listing> result = matches;
        ProgressBar progress = new ProgressBar(getContext());
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(dp(getContext(), 28), dp(getContext(), 28));
        progressParams.gravity = Gravity.CENTER_HORIZONTAL;
        progressParams.bottomMargin = dp(getContext(), 12);
        cards.addView(progress, progressParams);
        worker.execute(() -> {
            try {
                faults.check("page");
                if (model != null && model.nextPageFailsOnce) {
                    faults.failFirstAttempt("mock-page:" + model.model);
                }
                List<ListingRepository.Listing> page = new ArrayList<>(
                        result.subList(start, Math.min(start + pageSize, result.size())));
                Runnable present = () -> {
                    if (version != request) return;
                    cards.removeView(progress);
                    append(page);
                    if (pageSize != PAGE_SIZE) {
                        scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(), scroll.getPaddingRight(),
                                dp(getContext(), 92));
                    }
                    paging = false;
                };
                post(present);
            } catch (IOException exception) {
                Log.w(TAG, "Unable to read next listing page", exception);
                post(() -> {
                    if (version != request) return;
                    cards.removeView(progress);
                    paging = false;
                    pageFailureScroll = scroll.getScrollY();
                    showNotice("다음 매물을 불러오지 못했어요", version);
                });
            }
        });
    }

    private void showNotice(String message, int version) {
        if (version == request) pageNotice.show(message, true);
    }

    private void append(List<ListingRepository.Listing> page) {
        for (ListingRepository.Listing item : page) {
            ListingCardView card = new ListingCardView(getContext(), item, dataset.optionNames,
                    expanded.contains(item.id), () -> openDetails(item), isExpanded -> {
                        if (isExpanded) expanded.add(item.id);
                        else expanded.remove(item.id);
                    });
            addCard(card, LayoutParams.WRAP_CONTENT);
            loadPhoto(item.imagePath, card);
        }
        loaded += page.size();
    }

    private void loadPhoto(String path, ListingCardView card) {
        if (path.isEmpty()) return;
        loadPhoto(path, result -> {
            if (card.getParent() == cards) card.setPhoto(result);
        });
    }

    private void loadPhoto(String path, Consumer<Bitmap> onPhoto) {
        if (path.isEmpty()) return;
        photos.execute(() -> {
            Bitmap image = photoCache.get(path);
            if (image == null) {
                try (InputStream stream = getContext().getAssets().open(ListingRepository.ROOT + path)) {
                    image = BitmapFactory.decodeStream(stream);
                    if (image != null) photoCache.put(path, image);
                } catch (IOException exception) {
                    Log.w(TAG, "Unable to open photo " + path, exception);
                }
            }
            Bitmap result = image;
            if (result != null) post(() -> onPhoto.accept(result));
        });
    }

    private void editFilters() {
        if (dataset == null) return;
        openConditions.accept(ListingRepository.Query.restore(query.save()));
    }

    void applyQuery(ListingRepository.Query next) {
        query = next;
        expanded.clear();
        restoreCount = 0;
        restoreScroll = 0;
        scroll.scrollTo(0, 0);
        updateChips();
        search(true);
    }

    private void updateChips() {
        Context context = getContext();
        chips.removeAllViews();
        if (!emptyHeader) {
            TextView filter = chip(context, "조건", R.drawable.ic_movi_filter, true);
            filter.setEnabled(dataset != null);
            filter.setOnClickListener(view -> editFilters());
            addChip(filter);
            View divider = new View(context);
            divider.setBackgroundColor(color(context, R.color.movi_border));
            LinearLayout.LayoutParams separator = new LinearLayout.LayoutParams(dp(context, 1), dp(context, 17));
            separator.setMarginEnd(dp(context, 8));
            chips.addView(divider, separator);
        }
        boolean showKeyword = !query.keyword.isEmpty() && !query.keyword.equals(query.model);
        if (showKeyword) {
            TextView keywordChip = chip(context, "검색어 · " + query.keyword, 0, true);
            keywordChip.setOnClickListener(view -> editKeyword.run());
            addChip(keywordChip);
        }
        List<String> applied = new ArrayList<>();
        String make = emptyHeader && !query.model.isEmpty() ? "" : query.manufacturer;
        for (String value : new String[]{make, query.model, query.modelCode, query.trim, query.fuel}) {
            if (!value.isEmpty()) applied.add(value);
        }
        if (query.year > 0) applied.add(query.year + "년식");
        boolean budget = query.minPrice >= 0 || query.maxPrice >= 0;
        if (!query.priceType.isEmpty()) applied.add(ListingRepository.MONTHLY.equals(query.priceType)
                ? "월 납입금" : emptyHeader && budget ? "현금 예산" : "현금");
        if (budget && !emptyHeader) {
            String min = query.minPrice >= 0 ? amountInManWon(query.minPrice) : "";
            String max = query.maxPrice >= 0 ? amountInManWon(query.maxPrice) : "";
            applied.add(min + " ~ " + max + "만 원");
        }
        if (query.minMileage >= 0) applied.add(String.format(Locale.KOREA, "%,dkm 이상", query.minMileage));
        if (query.maxMileage >= 0) applied.add(String.format(Locale.KOREA, "%,dkm 이하", query.maxMileage));
        if (!query.options.isEmpty()) {
            applied.add(dataset == null ? "옵션 " + query.options.size() + "개" : dataset.optionSummary(query.options));
        }
        if (applied.isEmpty() && !showKeyword) applied.add("전체 매물");
        for (String label : applied) {
            TextView selected = chip(context, label, 0, false);
            if (emptyHeader || "전체 매물".equals(label)) {
                selected.setBackground(surface(context, color(context, R.color.movi_card), 20,
                        color(context, R.color.movi_control_border)));
            }
            if (emptyHeader) selected.setOnClickListener(view -> editFilters());
            addChip(selected);
        }
    }

    private String amountInManWon(long price) {
        return java.math.BigDecimal.valueOf(price, 4).stripTrailingZeros().toPlainString();
    }

    private void addChip(TextView chip) {
        Context context = getContext();
        int height = emptyHeader ? 32 : 36;
        if (chip.isClickable()) {
            int inset = dp(context, (44 - height) / 2);
            int start = chip.getPaddingStart();
            int end = chip.getPaddingEnd();
            chip.setBackground(new InsetDrawable(chip.getBackground(), 0, inset, 0, inset));
            chip.setPaddingRelative(start, 0, end, 0);
            height = 44;
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(context, height));
        params.setMarginEnd(dp(getContext(), 8));
        chips.addView(chip, params);
    }

    private void showLoading() {
        Context context = getContext();
        setEmptyHeader(false);
        count.setText("매물 리스트");
        cards.removeAllViews();
        for (int i = 0; i < 2; i++) {
            SkeletonView placeholder = new SkeletonView(context);
            placeholder.setBackground(surface(context, color(context, R.color.movi_border), 24, 0));
            if (i == 0) placeholder.setContentDescription("매물을 불러오는 중");
            addSkeletonLine(placeholder, Gravity.TOP | Gravity.START, 144, 16, 16, 21);
            addSkeletonLine(placeholder, Gravity.TOP | Gravity.START, 104, 10, 16, 47);
            addSkeletonLine(placeholder, Gravity.TOP | Gravity.END, 68, 22, 16, 26);
            addSkeletonLine(placeholder, Gravity.BOTTOM | Gravity.START, 42, 8, 16, 50);
            addSkeletonLine(placeholder, Gravity.BOTTOM | Gravity.START, 104, 18, 16, 20);
            addSkeletonLine(placeholder, Gravity.BOTTOM | Gravity.END, 48, 14, 16, 23);
            addCard(placeholder, dp(context, 254));
        }
    }

    private void addSkeletonLine(FrameLayout placeholder, int gravity, int width, int height,
                                 int horizontal, int vertical) {
        Context context = getContext();
        View line = new View(context);
        line.setBackground(surface(context, color(context, R.color.movi_subtle), 12, 0));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                dp(context, width), dp(context, height), gravity);
        params.setMargins(dp(context, horizontal), dp(context, vertical),
                dp(context, horizontal), dp(context, vertical));
        placeholder.addView(line, params);
    }

    private void addCard(View card, int height) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, height);
        params.bottomMargin = dp(getContext(), 12);
        cards.addView(card, params);
    }

    private void showEmpty() {
        Context context = getContext();
        setEmptyHeader(true);
        cards.removeAllViews();
        LinearLayout status = new LinearLayout(context);
        status.setGravity(Gravity.CENTER);
        status.setOrientation(LinearLayout.VERTICAL);
        cards.addView(status, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        ImageView illustration = new ImageView(context);
        illustration.setImageResource(R.drawable.movi_empty_result);
        int size = dp(context, 128);
        status.addView(illustration, new LinearLayout.LayoutParams(size, size));
        TextView title = text(context, "조건에 맞는 매물이 없어요", TextRole.SECTION_TITLE, color(context, R.color.movi_text));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(context, 16);
        status.addView(title, titleParams);
    }

    private void setEmptyHeader(boolean empty) {
        if (emptyHeader == empty) return;
        emptyHeader = empty;
        Context context = getContext();
        applyTextRole(count, empty ? TextRole.SECTION_TITLE : TextRole.ITEM_TITLE);
        FrameLayout.LayoutParams title = (FrameLayout.LayoutParams) count.getLayoutParams();
        title.gravity = empty ? Gravity.START | Gravity.CENTER_VERTICAL : Gravity.CENTER;
        title.setMarginStart(empty ? dp(context, 52) : 0);
        count.setLayoutParams(title);
        LinearLayout.LayoutParams filters = (LinearLayout.LayoutParams) chipScroll.getLayoutParams();
        filters.height = dp(context, empty ? 72 : 48);
        chipScroll.setLayoutParams(filters);
        chips.setPadding(dp(context, empty ? 24 : 16), 0, dp(context, 16), 0);
        headerDivider.setVisibility(empty ? GONE : VISIBLE);
        updateChips();
    }

    private void openDetails(ListingRepository.Listing item) {
        pageNotice.clear();
        detailOriginal = item;
        detailChange = faults.take("detail_deleted") ? "deleted" : faults.take("detail_sold") ? "sold"
                : faults.take("detail_price") ? "price" : faults.take("detail_reload") ? "reload" : "";
        ListingRepository.Listing displayed = "price".equals(detailChange)
                ? new ListingRepository.Listing(item, Math.max(0, item.price - 900000), item.status) : item;
        detail = new ListingDetailView(getContext(), displayed, dataset.optionNames, detailChange, this::closeDetails);
        addView(detail, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        ListingDetailView visible = detail;
        loadPhoto(item.imagePath, image -> {
            if (visible == detail) visible.setPhoto(image);
        });
    }

    boolean closeDetails() {
        if (detail == null) return false;
        removeView(detail);
        detail = null;
        if (detailChange.isEmpty()) return true;
        List<ListingRepository.Listing> updated = new ArrayList<>(dataset.listings);
        int position = updated.indexOf(detailOriginal);
        if (position < 0) return true;
        if ("deleted".equals(detailChange)) updated.remove(position);
        else if ("sold".equals(detailChange)) {
            updated.set(position, new ListingRepository.Listing(detailOriginal, detailOriginal.price, "SOLD"));
        } else {
            long price = Math.max(0, detailOriginal.price - 900000);
            updated.set(position, new ListingRepository.Listing(detailOriginal, price, detailOriginal.status));
        }
        dataset = dataset.withListings(updated);
        restoreCount = loaded;
        restoreScroll = scroll.getScrollY();
        search(false);
        int version = request;
        postDelayed(() -> {
            if (version == request) pageNotice.show("매물이 바뀌어 목록을 새로 불러왔어요.", false);
        }, 280);
        return true;
    }
}
