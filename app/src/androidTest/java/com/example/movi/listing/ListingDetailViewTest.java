package com.example.movi.listing;

import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.movi.R;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.FutureTask;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ListingDetailViewTest {
    private Context context;
    private ListingRepository.Dataset data;

    @Before public void load() throws Exception {
        context = new ContextThemeWrapper(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                R.style.Theme_Movi);
        data = new ListingRepository(context.getAssets()).load();
    }

    private ListingDetailView detail(String suffix) {
        for (ListingRepository.Listing item : data.listings) {
            if (item.id.equals("hyundai-ioniq-5-ne-" + suffix)) {
                return new ListingDetailView(context, item, data, "", () -> {});
            }
        }
        throw new AssertionError("Missing IONIQ 5 fixture " + suffix);
    }

    private View find(View root, String value) {
        if (value.equals(root.getContentDescription())
                || (root instanceof TextView && value.equals(((TextView) root).getText()))) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View match = find(group.getChildAt(i), value);
                if (match != null) return match;
            }
        }
        return null;
    }

    private void onMain(Runnable assertions) throws Exception {
        FutureTask<Void> task = new FutureTask<>(assertions, null);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task);
        task.get();
    }

    @Test public void repairSelectionSwitchesAndCollapses() throws Exception {
        onMain(this::checkRepairSelection);
    }

    private void checkRepairSelection() {
        View root = detail("001");
        View fender = find(root, "앞바퀴 위쪽 외판을 교환했어요.");
        View door = find(root, "조수석 뒤쪽 문에 수리 기록이 있어요.");
        assertEquals(View.GONE, fender.getVisibility());
        assertTrue(find(root, "운전석 앞 펜더 교환 수리 내역").performClick());
        assertEquals(View.VISIBLE, fender.getVisibility());
        View row = (View) door.getParent();
        assertTrue(row.performClick());
        assertEquals(View.GONE, fender.getVisibility());
        assertEquals(View.VISIBLE, door.getVisibility());
        assertTrue(row.performClick());
        assertEquals(View.GONE, door.getVisibility());
    }

    @Test public void noReportIsDifferentFromZeroRepairs() throws Exception {
        onMain(this::checkMissingReport);
    }

    private void checkMissingReport() {
        View zero = detail("002");
        assertNotNull(find(zero, "외판 수리 0곳"));
        assertNotNull(find(zero, "운전석"));
        View missing = detail("004");
        assertNotNull(find(missing, "등록된 성능점검 기록이 없어요"));
        assertNull(find(missing, "운전석"));
        assertNotNull(find(missing, "내 차 피해 1건"));
    }

    @Test public void optionArrowsFollowVisibleGroup() throws Exception {
        onMain(this::checkOptionArrows);
    }

    private void checkOptionArrows() {
        View root = detail("001");
        ViewGroup first = (ViewGroup) find(root, "편의·공조").getParent();
        ViewGroup next = (ViewGroup) find(root, "운전 보조").getParent();
        ImageView firstArrow = (ImageView) first.getChildAt(2);
        ImageView nextArrow = (ImageView) next.getChildAt(2);
        assertEquals(180f, firstArrow.getRotation(), 0f);
        assertTrue(next.performClick());
        assertEquals(0f, firstArrow.getRotation(), 0f);
        assertEquals(180f, nextArrow.getRotation(), 0f);
        assertTrue(next.performClick());
        assertEquals(0f, nextArrow.getRotation(), 0f);
    }
}
