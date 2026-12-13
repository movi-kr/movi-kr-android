package com.example.movi.auth;

import androidx.annotation.StringRes;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.movi.MainActivity;
import com.example.movi.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;

@RunWith(AndroidJUnit4.class)
public class AuthFlowTest {
    @Test
    public void kakaoRequiresBothAgreementsAndRestoresConsent() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            openConsent(R.string.auth_kakao);
            checkSignupEnabled(false);
            toggleAgreement(R.string.auth_terms);
            checkSignupEnabled(false);
            toggleAgreement(R.string.auth_privacy);
            checkSignupEnabled(true);

            scenario.recreate();
            checkSignupEnabled(true);
        }
    }

    @Test
    public void googleRequiresBothAgreementsAndClearsConsentOnBack() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            openConsent(R.string.auth_google);
            checkSignupEnabled(false);
            toggleAgreement(R.string.auth_privacy);
            checkSignupEnabled(false);
            toggleAgreement(R.string.auth_terms);
            checkSignupEnabled(true);

            pressBack();
            openConsent(R.string.auth_google);
            checkSignupEnabled(false);
        }
    }

    private static void openConsent(@StringRes int provider) {
        onView(withContentDescription(provider)).perform(click());
        onView(withText(R.string.auth_consent_heading)).check(matches(isDisplayed()));
    }

    private static void toggleAgreement(@StringRes int agreement) {
        onView(withText(agreement)).perform(click());
    }

    private static void checkSignupEnabled(boolean enabled) {
        onView(withText(R.string.auth_submit)).check(matches(enabled ? isEnabled() : not(isEnabled())));
    }
}
