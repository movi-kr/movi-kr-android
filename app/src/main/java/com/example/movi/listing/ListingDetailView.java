package com.example.movi.listing;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.example.movi.ui.components.MoviViews.*;

final class ListingDetailView extends ScrollView {
    private ImageView photo;

    ListingDetailView(Context context, ListingRepository.Listing item, Map<String, String> names,
                      String change, Runnable back) {
        super(context);
        setFillViewport(true);
        setBackgroundColor(color(context, R.color.movi_canvas));
        setPadding(0, 0, 0, dp(context, 84));
        setClipToPadding(false);
        LinearLayout page = column();
        addView(page);
        FrameLayout header = new FrameLayout(context);
        if (!"deleted".equals(change)) {
            header.setBackgroundColor(color(context, R.color.movi_shade));
            page.addView(header, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 304)));
            photo = new ImageView(context);
            photo.setImageResource(R.drawable.ic_movi_vehicle_photo);
            photo.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            header.addView(photo, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            android.view.View shade = new android.view.View(context);
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xA011151F, 0x0011151F, 0xF511151F}));
            header.addView(shade, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            LinearLayout titles = column();
            FrameLayout.LayoutParams titlesParams = new FrameLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
            titlesParams.setMargins(dp(context, 20), 0, dp(context, 20), dp(context, 16));
            header.addView(titles, titlesParams);
            titles.addView(text(context, item.title(), TextRole.TITLE, Color.WHITE));
            LinearLayout price = new LinearLayout(context);
            price.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams priceParams = new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            priceParams.topMargin = dp(context, 4);
            titles.addView(price, priceParams);
            price.addView(text(context, "sold".equals(change) ? "판매 종료" : item.priceLabel(),
                    TextRole.PRICE, Color.WHITE));
            boolean monthly = ListingRepository.MONTHLY.equals(item.priceType)
                    || ListingRepository.TRANSFER.equals(item.priceType);
            if (monthly && item.price >= 0 && !"sold".equals(change)) {
                TextView caption = text(context, "월 납입금", TextRole.CAPTION, Color.WHITE);
                caption.setPadding(dp(context, 8), 0, 0, 0);
                price.addView(caption);
            }
        } else page.addView(header, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 60)));

        int headerColor = "deleted".equals(change) ? color(context, R.color.movi_text) : Color.WHITE;
        LinearLayout navigation = new LinearLayout(context);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams navigationParams = new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, dp(context, "deleted".equals(change) ? 60 : 76), Gravity.TOP);
        navigationParams.setMarginStart(dp(context, 20));
        header.addView(navigation, navigationParams);
        ImageButton arrow = new ImageButton(context);
        arrow.setImageResource(R.drawable.ic_movi_back);
        arrow.setImageTintList(android.content.res.ColorStateList.valueOf(headerColor));
        arrow.setBackground(surface(context, Color.TRANSPARENT, 22, headerColor));
        arrow.setContentDescription("이전 검색 결과로");
        arrow.setOnClickListener(view -> back.run());
        navigation.addView(arrow, new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        TextView title = text(context, "차량 상세", TextRole.ITEM_TITLE, headerColor);
        title.setPadding(dp(context, 12), 0, 0, 0);
        navigation.addView(title);

        if (!change.isEmpty() && !"reload".equals(change)) {
            LinearLayout card = section(page, "deleted".equals(change) ? "이 매물을 열 수 없어요"
                    : "sold".equals(change) ? "판매가 끝난 매물이에요" : "확인된 현금 가격이 바뀌었어요.");
            if ("deleted".equals(change)) card.addView(text(context, "매물이 삭제되었어요. 목록에서 다른 매물을 확인해 보세요.",
                    TextRole.BODY, color(context, R.color.movi_secondary)));
            TextView button = chip(context, "목록으로", 0, true);
            card.addView(button, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 44)));
            button.setOnClickListener(view -> back.run());
            return;
        }
        addStatus(page, item);
        LinearLayout info = section(page, "차량 정보");
        addInfo(info, "주행거리", item.mileageLabel());
        addInfo(info, "연식", item.year + "년식");
        addInfo(info, "연료", item.fuel.isEmpty() ? "미확인" : item.fuel);
        addInfo(info, "트림", item.trim.isEmpty() ? "미확인" : item.trim);
        LinearLayout options = section(page, "주요 옵션");
        List<String> installed = new ArrayList<>();
        for (String id : item.options) {
            String name = names.get(id);
            if (name != null) installed.add(name);
        }
        TextView optionText = text(context, installed.isEmpty() ? "아직 등록된 옵션 정보가 없어요."
                : String.join(", ", installed), TextRole.BODY, color(context, R.color.movi_secondary));
        LinearLayout.LayoutParams description = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        description.topMargin = dp(context, 8);
        options.addView(optionText, description);
    }

    void setPhoto(Bitmap image) {
        if (photo == null || image == null) return;
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setImageBitmap(image);
        photo.setContentDescription("차종 예시 사진");
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void addStatus(LinearLayout page, ListingRepository.Listing item) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int inset = dp(context, 16);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rowParams.setMargins(inset, inset, inset, 0);
        page.addView(row, rowParams);
        boolean onSale = "ON_SALE".equals(item.status);
        TextView badge = text(context, onSale ? "판매 중" : "SOLD".equals(item.status) ? "판매 종료" : "상태 미확인",
                TextRole.CAPTION, color(context, onSale ? R.color.movi_sale_text : R.color.movi_secondary));
        badge.setPadding(dp(context, 8), dp(context, 4), dp(context, 8), dp(context, 4));
        badge.setBackground(surface(context, color(context, onSale ? R.color.movi_sale_surface : R.color.movi_subtle),
                4, 0));
        row.addView(badge);
        TextView photoSource = text(context, item.imagePath.isEmpty() ? "등록 사진 없음" : "차종 예시 사진",
                TextRole.CAPTION, color(context, R.color.movi_secondary));
        photoSource.setGravity(Gravity.END);
        row.addView(photoSource, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
    }

    private LinearLayout section(LinearLayout page, String title) {
        Context context = getContext();
        LinearLayout section = column();
        int inset = dp(context, 16);
        section.setPadding(inset, inset, inset, inset);
        section.setBackground(surface(context, color(context, R.color.movi_card), 16, 0));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.setMargins(inset, dp(context, 12), inset, 0);
        page.addView(section, params);
        section.addView(text(context, title, TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
        return section;
    }

    private void addInfo(LinearLayout group, String label, String value) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(context, label, TextRole.SUPPORTING, color(context, R.color.movi_secondary)),
                new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        row.addView(text(context, value, TextRole.ITEM_TITLE, color(context, R.color.movi_text)));
        group.addView(row, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 36)));
    }
}
