package com.example.movi.listing;

import android.os.SystemClock;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.movi.MainActivity;
import com.example.movi.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.pressImeActionButton;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

@RunWith(AndroidJUnit4.class)
public class VehicleSearchTest {
    private static final String SEARCH_PROMPT = "제조사나 모델명을 검색해 보세요";
    private static final String K5_LISTING_COUNT = "매물 16대";

    @Test
    public void knownModelShowsMatchingListings() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            openKeywordSearch();
            submitKeyword("k5");

            awaitDisplayedText(K5_LISTING_COUNT);
            onView(withText("검색어 · k5")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void unknownModelCanBeCorrectedAndResubmitted() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            openKeywordSearch();
            submitKeyword("no-such-model-123");

            awaitDisplayedText("일치하는 차종이 없어요");
            onView(withText("검색어 수정")).perform(click());
            submitKeyword("K5");

            awaitDisplayedText(K5_LISTING_COUNT);
        }
    }

    private static void openKeywordSearch() {
        onView(withId(R.id.bottom_tab_search)).perform(click());
        onView(withText(SEARCH_PROMPT)).perform(click());
    }

    private static void submitKeyword(String keyword) {
        onView(withHint(SEARCH_PROMPT)).perform(replaceText(keyword), pressImeActionButton());
    }

    private static void awaitDisplayedText(String expected) {
        // Search loads assets on a background executor before presenting results.
        long deadline = SystemClock.uptimeMillis() + 10_000;
        while (true) {
            try {
                onView(withText(expected)).check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException pending) {
                if (SystemClock.uptimeMillis() >= deadline) {
                    throw pending;
                }
                SystemClock.sleep(50);
            }
        }
    }
}
