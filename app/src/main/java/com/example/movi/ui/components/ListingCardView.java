package com.example.movi.ui.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.movi.R;
import com.example.movi.ui.components.MoviViews.TextRole;
import com.example.movi.listing.ListingRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.example.movi.ui.components.MoviViews.*;

public final class ListingCardView extends LinearLayout {
    private final ImageView photo;
    private final TextView toggle;
    private final LinearLayout information;

    public ListingCardView(Context context, ListingRepository.Listing item,
                           Map<String, String> optionNames, boolean expanded,
                           Runnable openDetails, OnExpansionChanged onExpansionChanged) {
        super(context);
        setOrientation(VERTICAL);
        setBackground(surface(context, color(context, R.color.movi_card), 24, 0));
        setClipToOutline(true);

        FrameLayout poster = new FrameLayout(context);
        poster.setBackgroundColor(color(context, R.color.movi_shade));
        poster.setOnClickListener(view -> openDetails.run());
        poster.setContentDescription(item.title() + " 차량 상세 보기");
        addView(poster, new LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 254)));

        photo = new ImageView(context);
        photo.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        photo.setImageResource(R.drawable.ic_movi_vehicle_photo);
        photo.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        photo.setContentDescription("차량 사진 미확인");
        poster.addView(photo, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        View scrim = new View(context);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xF511151F, 0x0011151F, 0x0011151F, 0xF511151F}));
        poster.addView(scrim, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        if (item.imagePath.isEmpty()) {
            TextView missing = text(context, "등록 사진 없음", TextRole.CAPTION, Color.WHITE);
            FrameLayout.LayoutParams message = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT,
                    LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            message.topMargin = dp(context, 44);
            poster.addView(missing, message);
        }

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.TOP);
        FrameLayout.LayoutParams headerParams = frameParams(context, Gravity.TOP, LayoutParams.MATCH_PARENT);
        poster.addView(header, headerParams);
        LinearLayout identification = new LinearLayout(context);
        identification.setOrientation(VERTICAL);
        header.addView(identification, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView title = text(context, item.title(), TextRole.VEHICLE_NAME, Color.WHITE);
        identification.addView(title);
        TextView mileage = text(context, item.year + "년식 · " + item.mileageLabel(), TextRole.SUPPORTING, Color.WHITE);
        LayoutParams mileageParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        mileageParams.topMargin = dp(context, 4);
        identification.addView(mileage, mileageParams);

        toggle = text(context, "", TextRole.LABEL, Color.WHITE);
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        toggle.setBackground(surface(context, 0x4D22242C, 22, 0x99FFFFFF));
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_expand, 0);
        toggle.setCompoundDrawableTintList(ColorStateList.valueOf(Color.WHITE));
        toggle.setCompoundDrawablePadding(dp(context, 5));
        header.addView(toggle, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(context, 44)));

        LinearLayout footer = new LinearLayout(context);
        footer.setGravity(Gravity.BOTTOM);
        poster.addView(footer, frameParams(context, Gravity.BOTTOM, LayoutParams.MATCH_PARENT));
        LinearLayout price = new LinearLayout(context);
        price.setOrientation(VERTICAL);
        footer.addView(price, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        String priceType = ListingRepository.MONTHLY.equals(item.priceType)
                || ListingRepository.TRANSFER.equals(item.priceType) ? "월 납입금"
                : ListingRepository.CASH.equals(item.priceType) ? "현금 가격" : "가격";
        if (item.price >= 0) price.addView(text(context, priceType, TextRole.CAPTION, Color.WHITE));
        price.addView(text(context, item.priceLabel(), TextRole.PRICE, Color.WHITE));
        String saleStatus = "ON_SALE".equals(item.status) ? "판매 중"
                : "SOLD".equals(item.status) ? "판매 종료" : "상태 미확인";
        TextView status = text(context, saleStatus, TextRole.CAPTION, Color.WHITE);
        status.setPadding(dp(context, 8), dp(context, 5), dp(context, 8), dp(context, 5));
        status.setBackground(surface(context, 0x8011151F, 13, 0));
        footer.addView(status);

        information = new LinearLayout(context);
        information.setOrientation(VERTICAL);
        information.setPadding(dp(context, 16), dp(context, 14), dp(context, 16), dp(context, 14));
        addView(information, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        information.addView(text(context, "차량 정보", TextRole.SECTION_TITLE, color(context, R.color.movi_text)));
        addInfo("주행거리", item.mileageLabel());
        addInfo("트림 · 연료", known(item.trim) + " · " + known(item.fuel));
        if (ListingRepository.TRANSFER.equals(item.priceType)) {
            addInfo("승계금", ListingRepository.Listing.amountLabel(item.transferAmount));
            addInfo("월 납입금", item.priceLabel());
            addInfo("현금 판매가", "해당 없음");
        }
        List<String> names = new ArrayList<>();
        for (String option : item.options) {
            String name = optionNames.get(option);
            if (name != null) names.add(name);
            if (names.size() == 5) break;
        }
        addInfo("주요 옵션", names.isEmpty() ? "등록된 정보가 없어요." : String.join(", ", names));
        TextView detail = text(context, "차량 상세 보기", TextRole.LABEL, color(context, R.color.movi_action_text));
        detail.setGravity(Gravity.CENTER_VERTICAL);
        detail.setMinHeight(dp(context, 44));
        detail.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_movi_next, 0);
        LinearLayout.LayoutParams detailParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(context, 4);
        information.addView(detail, detailParams);
        detail.setOnClickListener(view -> openDetails.run());

        setExpanded(expanded);
        toggle.setOnClickListener(view -> {
            boolean next = information.getVisibility() != VISIBLE;
            setExpanded(next);
            onExpansionChanged.onChanged(next);
        });
    }

    public interface OnExpansionChanged {
        void onChanged(boolean expanded);
    }

    private String known(String value) {
        return value.isEmpty() ? "미확인" : value;
    }

    public void setPhoto(Bitmap bitmap) {
        if (bitmap == null) return;
        photo.setImageTintList(null);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setImageBitmap(bitmap);
        photo.setContentDescription("차종 예시 사진");
    }

    private void setExpanded(boolean expanded) {
        information.setVisibility(expanded ? VISIBLE : GONE);
        toggle.setText(expanded ? "접기" : "간단히 보기");
        toggle.setSelected(expanded);
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0,
                expanded ? R.drawable.ic_movi_collapse : R.drawable.ic_movi_expand, 0);
    }

    private void addInfo(String label, String value) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.addView(text(context, label, TextRole.SUPPORTING, color(context, R.color.movi_secondary)),
                new LayoutParams(dp(context, 72), LayoutParams.WRAP_CONTENT));
        row.addView(text(context, value, TextRole.BODY, color(context, R.color.movi_text)),
                new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(context, 8);
        information.addView(row, params);
    }

    private static FrameLayout.LayoutParams frameParams(Context context, int gravity, int width) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, LayoutParams.WRAP_CONTENT, gravity);
        int margin = dp(context, 16);
        params.setMargins(margin, margin, margin, margin);
        return params;
    }
}
