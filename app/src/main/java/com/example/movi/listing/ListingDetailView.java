package com.example.movi.listing;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.example.movi.R;
import com.example.movi.ui.components.SkeletonView;
import com.example.movi.ui.components.Views.TextRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static com.example.movi.ui.components.Views.*;

final class ListingDetailView extends LinearLayout {
    private final ScrollView scroll;
    private final LinearLayout page;
    private final LinearLayout tabs;
    private final View[] sections = new View[4];
    private final List<FrameLayout> photos = new ArrayList<>();
    private final List<ViewPager> pagers = new ArrayList<>();
    private int photoIndex;
    private int active = -1;
    private RepairRow selectedRepair;
    private Runnable collapseOption;

    ListingDetailView(Context context, ListingRepository.Listing item, ListingRepository.Dataset data,
                      String change, Runnable back) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(tone(R.color.movi_canvas));
        LinearLayout bar = row();
        bar.setPadding(d(12), 0, d(12), 0);
        bar.setMinimumHeight(d(52));
        ImageButton arrow = button(R.drawable.ic_movi_back, "이전 검색 결과로");
        arrow.setOnClickListener(v -> back.run());
        bar.addView(arrow, d(44), d(44));
        TextView title = label("매물 상세", TextRole.ITEM_TITLE);
        title.setTextSize(18);
        bar.addView(title, spacing(12, 0));
        addView(bar);
        scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        addView(scroll, MATCH_PARENT, MATCH_PARENT);
        page = column();
        page.setPadding(0, 0, 0, d(96));
        scroll.addView(page, MATCH_PARENT, WRAP_CONTENT);
        tabs = row();

        if ("loading".equals(change)) {
            for (int height : new int[]{242, 26, 20, 30, 44, 172}) {
                SkeletonView block = new SkeletonView(context);
                block.setBackground(surface(context, tone(R.color.movi_border), 16, 0));
                LayoutParams size = spacing(height == 242 ? 16 : 24, 12);
                size.height = d(height);
                if (height < 44) size.width = d(height == 30 ? 112 : 164);
                page.addView(block, size);
            }
            return;
        }

        addPhoto(page, true);
        addSummary(item, change);
        addTabs();
        LinearLayout info = card(page, 0);
        info.setPadding(d(9), d(17), d(9), d(13));
        sections[0] = info;
        LinearLayout specs = row();
        specs.setGravity(Gravity.TOP);
        info.addView(specs);
        spec(specs, R.drawable.ic_movi_year, "연식", item.year + "년식");
        spec(specs, R.drawable.ic_movi_mileage, "주행거리", item.mileage < 0 ? "" : item.mileageLabel());
        spec(specs, R.drawable.ic_movi_fuel, "연료", item.fuel);
        View divider = new View(context);
        divider.setBackgroundColor(tone(R.color.movi_border));
        LayoutParams rule = spacing(7, 15);
        rule.height = d(1);
        info.addView(divider, rule);
        LinearLayout details = column();
        info.addView(details, spacing(7, 12));
        infoRow(details, "트림", item.trim);
        infoRow(details, "변속기", item.transmission);
        infoRow(details, "색상", item.exteriorColor);
        addOptions(item, data);
        sections[2] = heading("매물 사진", "");
        addPhoto(page, false);
        addInspection(item.inspection);

        // Leave room for the last section to reach the pinned tabs on tall screens.
        View tail = new View(context);
        page.addView(tail, MATCH_PARENT, 0);
        page.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int extra = Math.max(0, scroll.getHeight() - page.getPaddingBottom()
                    - (tail.getTop() - target(3)));
            if (tail.getLayoutParams().height != extra) {
                tail.getLayoutParams().height = extra;
                tail.requestLayout();
            }
            syncTabs();
        });
        scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> syncTabs());
    }

    private void spec(LinearLayout row, int icon, String name, String value) {
        LinearLayout cell = column();
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView image = new ImageView(getContext());
        image.setImageResource(icon);
        image.setImageTintList(ColorStateList.valueOf(tone(R.color.movi_secondary)));
        cell.addView(image, d(20), d(20));
        TextView caption = label(name, TextRole.SUPPORTING);
        caption.setTextColor(tone(R.color.movi_secondary));
        caption.setGravity(Gravity.CENTER);
        cell.addView(caption, spacing(0, 4));
        TextView number = label(value.isEmpty() ? "미확인" : value, TextRole.LABEL);
        number.setGravity(Gravity.CENTER);
        cell.addView(number, spacing(0, 3));
        row.addView(cell, new LayoutParams(0, WRAP_CONTENT, 1));
    }

    private void addInspection(ListingRepository.Inspection report) {
        sections[3] = heading("성능점검표", report.recorded
                ? "외판 수리 " + report.repairs.size() + "곳" : "미확인");
        if (!report.recorded) {
            page.addView(empty("등록된 성능점검 기록이 없어요"), spacing(24, 12));
        } else {
            LinearLayout panels = card(page, 8);
            List<RepairRow> rows = new ArrayList<>();
            for (Map.Entry<String, String> repair : report.repairs.entrySet()) {
                rows.add(new RepairRow(repair.getKey(), repair.getValue()));
            }
            addDiagram(panels, rows);
            if (report.repairs.isEmpty()) {
                TextView none = label("외판 교환이나 판금·용접 기록이 없어요", TextRole.BODY);
                none.setGravity(Gravity.CENTER);
                none.setMinHeight(d(52));
                panels.addView(none);
            }
            for (int i = 0; i < rows.size(); i++) {
                if (i > 0) divider(panels);
                panels.addView(rows.get(i).container);
            }
        }
        LinearLayout history = card(page, 8);
        infoRow(history, "차체 프레임", report.frame);
        infoRow(history, "사고 이력", report.accident);
        infoRow(history, "보험 이력", report.insurance);
    }

    private final class RepairRow implements OnClickListener {
        final String part, code, work;
        final LinearLayout container = column();
        final TextView explanation;
        final ImageView arrow = disclosureIcon();
        final List<TextView> markers = new ArrayList<>();

        RepairRow(String part, String code) {
            this.part = part;
            this.code = code;
            work = "X".equals(code) ? "교환" : "W".equals(code) ? "판금·용접" : "미확인";
            LinearLayout line = row();
            line.setMinimumHeight(d(46));
            line.addView(marker(code), d(25), d(25));
            TextView name = label(part, TextRole.LABEL);
            name.setPadding(d(10), 0, d(6), 0);
            line.addView(name, new LayoutParams(0, WRAP_CONTENT, 1));
            TextView type = label(work, TextRole.SUPPORTING);
            type.setTextColor(tone(R.color.movi_secondary));
            line.addView(type);
            LayoutParams icon = new LayoutParams(d(18), d(18));
            icon.setMargins(d(8), 0, d(6), 0);
            line.addView(arrow, icon);
            container.addView(line);
            String detail = "운전석 앞 펜더".equals(part) && "X".equals(code)
                    ? "앞바퀴 위쪽 외판을 교환했어요."
                    : "조수석 뒷문".equals(part) && "W".equals(code)
                    ? "조수석 뒤쪽 문에 수리 기록이 있어요." : part + " 수리 유형은 " + work + "입니다.";
            explanation = label(detail, TextRole.SUPPORTING);
            explanation.setTextColor(tone(R.color.movi_secondary));
            explanation.setPadding(d(35), 0, d(4), d(16));
            container.addView(explanation);
            container.setOnClickListener(this);
            container.setFocusable(true);
            render(false);
        }

        void bind(View target, TextView badge) {
            markers.add(badge);
            target.setOnClickListener(this);
            target.setFocusable(true);
            target.setContentDescription(part + " " + work + " 수리 내역");
        }

        void render(boolean open) {
            explanation.setVisibility(open ? VISIBLE : GONE);
            arrow.setRotation(open ? 180f : 0f);
            container.setBackground(selectableSurface(getContext(),
                    open ? tone(R.color.movi_selection) : Color.TRANSPARENT, 8, 0));
            container.setContentDescription(part + " " + work
                    + (open ? ", " + explanation.getText() + ", 접기" : ", 펼치기"));
            for (TextView badge : markers) {
                ((GradientDrawable) badge.getBackground()).setStroke(d(open ? 3 : 1),
                        tone(open ? R.color.movi_text : R.color.movi_card));
                badge.setSelected(open);
            }
        }

        @Override public void onClick(View v) {
            boolean opening = selectedRepair != this;
            if (selectedRepair != null) selectedRepair.render(false);
            selectedRepair = opening ? this : null;
            if (!opening) return;
            render(true);
            // Wait for the expanded row to be measured before clearing the floating dock.
            container.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    container.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    if (selectedRepair != RepairRow.this) return;
                    int bottom = ((View) container.getParent()).getTop() + container.getBottom();
                    int delta = bottom + d(92) - scroll.getHeight() - scroll.getScrollY();
                    if (delta > 0) scroll.smoothScrollBy(0, delta);
                }
            });
        }
    }

    private TextView marker(String code) {
        TextView badge = label(code, TextRole.LABEL);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(Color.WHITE);
        badge.setBackground(surface(getContext(), "X".equals(code) ? 0xFFD73753 : 0xFFA86108, 13, Color.WHITE));
        return badge;
    }

    private void addDiagram(LinearLayout panels, List<RepairRow> repairs) {
        RepairRow left = null, right = null;
        for (RepairRow repair : repairs) {
            if ("X".equals(repair.code) && "운전석 앞 펜더".equals(repair.part)) left = repair;
            if ("W".equals(repair.code) && "조수석 뒷문".equals(repair.part)) right = repair;
        }
        LinearLayout legend = row();
        legend.setGravity(Gravity.CENTER);
        addLegend(legend, "X", "교환", left);
        addLegend(legend, "W", "판금·용접", right);
        panels.addView(legend);

        // Both Figma exports share the same 251 x 252 canvas, split along the car's axis.
        FrameLayout diagram = new FrameLayout(getContext());
        LayoutParams size = new LayoutParams(d(251), d(252));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        panels.addView(diagram, size);
        Drawable driver = diagramHalf(left != null, Gravity.LEFT);
        Drawable passenger = diagramHalf(right != null, Gravity.RIGHT);
        LayerDrawable body = new LayerDrawable(new Drawable[]{driver, passenger});
        body.setLevel(5000);
        diagram.setBackground(body);
        diagramLabel(diagram, "운전석", Gravity.TOP | Gravity.LEFT);
        diagramLabel(diagram, "조수석", Gravity.TOP | Gravity.RIGHT);
        diagramLabel(diagram, "앞", Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        diagramLabel(diagram, "뒤", Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        if (left != null) diagramMarker(diagram, left, 40, 47);
        if (right != null) diagramMarker(diagram, right, 197, 141);
        divider(panels);
    }

    private Drawable diagramHalf(boolean repaired, int side) {
        Drawable image = getContext().getDrawable(repaired
                ? R.drawable.movi_inspection : R.drawable.movi_inspection_clear);
        return new ClipDrawable(image, side, ClipDrawable.HORIZONTAL);
    }

    private void diagramLabel(FrameLayout diagram, String name, int gravity) {
        TextView text = label(name, TextRole.CAPTION);
        text.setTextColor(tone(R.color.movi_secondary));
        text.setGravity(Gravity.CENTER);
        diagram.addView(text, new FrameLayout.LayoutParams(d(70), WRAP_CONTENT, gravity));
    }

    private void addLegend(LinearLayout legend, String code, String name, RepairRow repair) {
        LinearLayout entry = row();
        entry.setMinimumHeight(d(44));
        TextView badge = marker(code);
        entry.addView(badge, d(22), d(22));
        TextView caption = label(name, TextRole.LABEL);
        caption.setPadding(d(6), 0, d(16), 0);
        entry.addView(caption);
        if (repair != null) repair.bind(entry, badge);
        legend.addView(entry);
    }

    private void diagramMarker(FrameLayout diagram, RepairRow repair, int x, int y) {
        TextView symbol = marker(repair.code);
        FrameLayout hit = new FrameLayout(getContext());
        hit.addView(symbol, new FrameLayout.LayoutParams(d(25), d(25), Gravity.CENTER));
        repair.bind(hit, symbol);
        diagram.addView(hit, new FrameLayout.LayoutParams(d(48), d(48), Gravity.TOP | Gravity.LEFT));
        diagram.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            hit.setX((r - l) * (x + 12.5f) / 251 - hit.getWidth() / 2f);
            hit.setY(d(y) + (d(25) - hit.getHeight()) / 2f);
        });
    }

    private void addSummary(ListingRepository.Listing item, String change) {
        LinearLayout summary = column();
        page.addView(summary, spacing(24, 16));
        LinearLayout name = row();
        summary.addView(name);
        name.addView(label(item.title(), TextRole.VEHICLE_NAME), new LayoutParams(0, WRAP_CONTENT, 1));
        boolean sale = "ON_SALE".equals(item.status);
        TextView status = label(sale ? "판매 중" : "상태 미확인", TextRole.CAPTION);
        status.setTextColor(tone(sale ? R.color.movi_sale_text : R.color.movi_secondary));
        status.setPadding(d(8), d(4), d(8), d(4));
        status.setBackground(surface(getContext(), tone(sale ? R.color.movi_sale_surface : R.color.movi_subtle), 20, 0));
        name.addView(status);
        TextView trim = label(item.trim.isEmpty() ? "트림 미확인" : item.trim, TextRole.LABEL);
        trim.setTextColor(tone(R.color.movi_secondary));
        summary.addView(trim, spacing(0, 4));
        summary.addView(label(item.priceLabel(), TextRole.PRICE), spacing(0, 11));
        if (ListingRepository.TRANSFER.equals(item.priceType)) {
            summary.addView(label("인수금 " + ListingRepository.Listing.amountLabel(item.transferAmount), TextRole.LABEL));
        }
        if (!change.isEmpty()) {
            String notice = "reload".equals(change) ? "최신 정보를 확인하지 못했어요"
                    : "가격이 변경됐어요";
            TextView message = label(notice, TextRole.LABEL);
            message.setTextColor(tone(R.color.movi_action_text));
            summary.addView(message, spacing(0, 6));
        }
    }

    private void addTabs() {
        LinearLayout strip = row();
        strip.setBackground(surface(getContext(), tone(R.color.movi_subtle), 22, 0));
        strip.setMinimumHeight(d(44));
        strip.setPadding(d(4), d(4), d(4), d(4));
        tabs.setBackgroundColor(tone(R.color.movi_canvas));
        tabs.setPadding(d(24), d(4), d(24), 0);
        tabs.setTranslationZ(1);
        tabs.addView(strip, MATCH_PARENT, WRAP_CONTENT);
        page.addView(tabs, spacing(0, 16));
        for (String value : new String[]{"기본 정보", "옵션", "사진", "차량 상태"}) {
            int index = strip.getChildCount();
            TextView tab = label(value, TextRole.LABEL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(d(36));
            tab.setOnClickListener(v -> scroll.smoothScrollTo(0, target(index)));
            strip.addView(tab, new LayoutParams(0, MATCH_PARENT, 1));
        }
    }

    private int target(int index) {
        return sections[index].getTop() - tabs.getHeight() - d(16);
    }

    private void syncTabs() {
        int y = scroll.getScrollY();
        tabs.setTranslationY(Math.max(0, y - tabs.getTop()));
        int current = 0;
        while (current + 1 < sections.length && y >= target(current + 1)) current++;
        if (active == current) return;
        active = current;
        LinearLayout strip = (LinearLayout) tabs.getChildAt(0);
        for (int i = 0; i < sections.length; i++) {
            TextView tab = (TextView) strip.getChildAt(i);
            tab.setSelected(i == active);
            tab.setTextColor(tone(i == active ? R.color.movi_action_text : R.color.movi_secondary));
            tab.setBackground(i == active ? surface(getContext(), tone(R.color.movi_card), 18, 0) : null);
        }
    }

    private void divider(LinearLayout parent) {
        View rule = new View(getContext());
        rule.setBackgroundColor(tone(R.color.movi_border));
        parent.addView(rule, MATCH_PARENT, d(1));
    }

    private ImageView disclosureIcon() {
        ImageView arrow = new ImageView(getContext());
        arrow.setImageResource(R.drawable.ic_movi_expand);
        return arrow;
    }

    private LinearLayout optionGrid(List<String> names) {
        LinearLayout grid = column();
        grid.setPadding(0, 0, 0, d(12));
        for (int i = 0; i < names.size(); i += 2) {
            LinearLayout pair = row();
            pair.setGravity(Gravity.TOP);
            pair.setWeightSum(2);
            grid.addView(pair);
            for (int j = i; j < Math.min(i + 2, names.size()); j++) {
                LinearLayout cell = row();
                cell.setGravity(Gravity.TOP);
                cell.setPadding(j == i ? 0 : d(6), 0, 0, d(9));
                ImageView check = new ImageView(getContext());
                check.setImageResource(R.drawable.ic_movi_check);
                LayoutParams icon = new LayoutParams(d(16), d(16));
                icon.setMargins(0, d(2), d(5), 0);
                cell.addView(check, icon);
                TextView name = label(names.get(j), TextRole.SUPPORTING);
                name.setTextColor(tone(R.color.movi_secondary));
                cell.addView(name, new LayoutParams(0, WRAP_CONTENT, 1));
                pair.addView(cell, new LayoutParams(0, WRAP_CONTENT, 1));
            }
        }
        return grid;
    }

    private void addOptions(ListingRepository.Listing item, ListingRepository.Dataset data) {
        LinearLayout title = heading("장착 옵션", "");
        sections[1] = title;
        LinearLayout options = card(page, 0);
        int total = 0;
        for (Map.Entry<String, List<String>> group : data.optionGroups.entrySet()) {
            List<String> names = new ArrayList<>();
            for (String id : group.getValue()) {
                if (item.options.contains(id)) names.add(data.optionNames.get(id));
            }
            if (names.isEmpty()) continue;
            if (total > 0) divider(options);
            LinearLayout toggle = row();
            toggle.setMinimumHeight(d(52));
            toggle.addView(label(group.getKey(), TextRole.ITEM_TITLE), new LayoutParams(0, WRAP_CONTENT, 1));
            TextView count = label(names.size() + "개", TextRole.LABEL);
            count.setTextColor(tone(R.color.movi_secondary));
            toggle.addView(count);
            ImageView arrow = disclosureIcon();
            LayoutParams icon = new LayoutParams(d(20), d(20));
            icon.setMargins(d(9), 0, d(4), 0);
            toggle.addView(arrow, icon);
            options.addView(toggle);
            LinearLayout values = optionGrid(names);
            options.addView(values);
            expand(toggle, arrow, values, total == 0);
            toggle.setOnClickListener(v -> expand(toggle, arrow, values, values.getVisibility() != VISIBLE));
            total += names.size();
        }
        if (total == 0) {
            TextView none = label("확인된 옵션 정보가 없어요", TextRole.BODY);
            none.setGravity(Gravity.CENTER);
            none.setMinHeight(d(65));
            options.addView(none);
        } else {
            ((TextView) title.getChildAt(1)).setText(total + "개");
        }
    }

    private void expand(LinearLayout toggle, ImageView arrow, View values, boolean open) {
        if (open) {
            if (collapseOption != null) collapseOption.run();
            collapseOption = () -> expand(toggle, arrow, values, false);
        } else if (values.getVisibility() == VISIBLE && toggle.isSelected()) {
            collapseOption = null;
        }
        toggle.setSelected(open);
        values.setVisibility(open ? VISIBLE : GONE);
        arrow.setRotation(open ? 180f : 0f);
        TextView count = (TextView) toggle.getChildAt(1);
        toggle.setContentDescription(((TextView) toggle.getChildAt(0)).getText()
                + " " + count.getText() + (open ? " 접기" : " 펼치기"));
    }

    private void addPhoto(LinearLayout parent, boolean hero) {
        FrameLayout slot = new FrameLayout(getContext());
        slot.setBackground(surface(getContext(), tone(R.color.movi_card), hero ? 20 : 18, 0));
        slot.setClipToOutline(true);
        slot.addView(empty("등록된 사진이 없어요"), MATCH_PARENT, MATCH_PARENT);
        LayoutParams params = spacing(hero ? 16 : 24, hero ? 6 : 12);
        params.height = d(hero ? 242 : 223);
        parent.addView(slot, params);
        photos.add(slot);
    }

    void setPhotos(List<Bitmap> images) {
        if (photos.isEmpty() || images.isEmpty()) return;
        ((TextView) ((LinearLayout) sections[2]).getChildAt(1)).setText("차종 예시 사진");
        for (FrameLayout slot : photos) {
            slot.removeAllViews();
            slot.addView(gallery(images, false), MATCH_PARENT, MATCH_PARENT);
        }
    }

    private ViewPager gallery(List<Bitmap> images, boolean fullscreen) {
        ViewPager pager = new ViewPager(getContext());
        pager.setAdapter(new PagerAdapter() {
            @Override public int getCount() { return images.size(); }
            @Override public boolean isViewFromObject(View view, Object page) { return view == page; }

            @Override public Object instantiateItem(ViewGroup parent, int index) {
                ImageView photo = new ImageView(getContext());
                photo.setScaleType(fullscreen ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                photo.setImageBitmap(images.get(index));
                photo.setContentDescription(fullscreen ? "차종 예시 사진" : "차종 예시 사진 확대");
                if (!fullscreen) photo.setOnClickListener(v -> showPhoto(images));
                parent.addView(photo);
                return photo;
            }

            @Override public void destroyItem(ViewGroup parent, int index, Object page) {
                parent.removeView((View) page);
            }
        });
        pager.setCurrentItem(photoIndex, false);
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override public void onPageSelected(int index) {
                if (index == photoIndex) return;
                photoIndex = index;
                for (ViewPager other : pagers) {
                    if (pager != other) other.setCurrentItem(index, false);
                }
            }
        });
        pagers.add(pager);
        return pager;
    }

    private void showPhoto(List<Bitmap> images) {
        Context context = getContext();
        Dialog dialog = new Dialog(context, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout viewer = new FrameLayout(context);
        viewer.setBackgroundColor(Color.BLACK);
        ViewPager fullscreen = gallery(images, true);
        viewer.addView(fullscreen, MATCH_PARENT, MATCH_PARENT);
        dialog.setOnDismissListener(ignored -> pagers.remove(fullscreen));
        ImageButton close = button(R.drawable.ic_movi_close, "사진 닫기");
        close.setImageTintList(ColorStateList.valueOf(Color.BLACK));
        close.setBackground(selectableSurface(context, Color.WHITE, 22, 0));
        close.setOnClickListener(v -> dialog.dismiss());
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(d(48), d(48), Gravity.TOP | Gravity.END);
        params.setMargins(0, d(16), d(16), 0);
        viewer.addView(close, params);
        dialog.setContentView(viewer);
        dialog.show();
    }

    private LinearLayout empty(String value) {
        LinearLayout block = column();
        block.setGravity(Gravity.CENTER);
        block.setMinimumHeight(d(170));
        block.setBackground(surface(getContext(), tone(R.color.movi_card), 18, 0));
        ImageView icon = new ImageView(getContext());
        icon.setImageResource(R.drawable.ic_movi_vehicle_photo);
        icon.setImageTintList(ColorStateList.valueOf(tone(R.color.movi_secondary)));
        block.addView(icon, d(36), d(36));
        TextView text = label(value, TextRole.BODY);
        text.setGravity(Gravity.CENTER);
        text.setTextColor(tone(R.color.movi_secondary));
        block.addView(text, spacing(0, 18));
        return block;
    }

    private LinearLayout heading(String name, String hint) {
        LinearLayout header = row();
        header.addView(label(name, TextRole.VEHICLE_NAME), new LayoutParams(0, WRAP_CONTENT, 1));
        TextView note = label(hint, TextRole.LABEL);
        note.setTextColor(tone(R.color.movi_action_text));
        header.addView(note);
        page.addView(header, spacing(24, 20));
        return header;
    }

    private LinearLayout card(LinearLayout parent, int padding) {
        LinearLayout card = column();
        card.setBackground(surface(getContext(), tone(R.color.movi_card), 18, 0));
        card.setPadding(d(16), d(padding), d(16), d(padding));
        parent.addView(card, spacing(24, 16));
        return card;
    }

    private void infoRow(LinearLayout card, String key, String value) {
        LinearLayout line = row();
        line.setMinimumHeight(d(34));
        TextView field = label(key, TextRole.LABEL);
        field.setTextColor(tone(R.color.movi_secondary));
        line.addView(field, d(89), WRAP_CONTENT);
        TextView content = label(value.isEmpty() ? "미확인" : value, TextRole.LABEL);
        content.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        line.addView(content, new LayoutParams(0, WRAP_CONTENT, 1));
        card.addView(line);
    }

    private ImageButton button(int icon, String description) {
        ImageButton button = new ImageButton(getContext());
        button.setImageResource(icon);
        button.setPadding(0, 0, 0, 0);
        button.setImageTintList(ColorStateList.valueOf(tone(R.color.movi_text)));
        button.setBackground(selectableSurface(getContext(), Color.TRANSPARENT, 12, 0));
        button.setContentDescription(description);
        return button;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LayoutParams spacing(int inset, int top) {
        LayoutParams params = new LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.setMargins(d(inset), d(top), d(inset), 0);
        return params;
    }

    private TextView label(String value, TextRole role) {
        return text(getContext(), value, role, tone(R.color.movi_text));
    }

    private int tone(int resource) {
        return color(getContext(), resource);
    }

    private int d(int value) {
        return dp(getContext(), value);
    }
}
