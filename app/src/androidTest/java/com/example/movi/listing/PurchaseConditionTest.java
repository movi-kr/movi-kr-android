package com.example.movi.listing;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

@RunWith(AndroidJUnit4.class)
public class PurchaseConditionTest {
    @Test
    public void budgetConvertsToWonAndBothRangesIncludeTheirEndpoints() throws JSONException {
        PurchaseRange budget = PurchaseRange.read("2,000.1234", "3,000", true);
        PurchaseRange mileage = PurchaseRange.read("40,000", "50,000", false);
        assertNull(budget.error);
        assertNull(mileage.error);
        assertEquals(20_001_234L, budget.minimum);
        assertEquals(30_000_000L, budget.maximum);

        ListingRepository.Listing minimum = listing("minimum", 20_001_234, 40_000);
        ListingRepository.Listing maximum = listing("maximum", 30_000_000, 50_000);
        ListingRepository.Dataset dataset = dataset(minimum, maximum,
                listing("below-budget", 20_001_233, 45_000),
                listing("above-budget", 30_000_001, 45_000),
                listing("below-mileage", 25_000_000, 39_999),
                listing("above-mileage", 25_000_000, 50_001),
                listing("unknown-price", -1, 45_000),
                listing("unknown-mileage", 25_000_000, -1));
        ListingRepository.Query query = new ListingRepository.Query();
        query.priceType = ListingRepository.CASH;
        query.minPrice = budget.minimum;
        query.maxPrice = budget.maximum;
        query.minMileage = mileage.minimum;
        query.maxMileage = mileage.maximum;

        assertEquals(List.of(minimum, maximum), dataset.search(query));
    }

    @Test
    public void invalidInputReturnsTheExpectedValidationError() {
        assertEquals(PurchaseRange.Error.NEGATIVE, PurchaseRange.read("-1", "", true).error);
        assertEquals(PurchaseRange.Error.FORMAT, PurchaseRange.read("abc", "", true).error);
        assertEquals(PurchaseRange.Error.FORMAT, PurchaseRange.read("3,50", "", true).error);
        assertEquals(PurchaseRange.Error.OVERFLOW,
                PurchaseRange.read("100000000000000000000", "", true).error);
        assertEquals(PurchaseRange.Error.BUDGET_PRECISION, PurchaseRange.read("1.23456", "", true).error);
        assertEquals(PurchaseRange.Error.MILEAGE_DECIMAL, PurchaseRange.read("1.5", "", false).error);
        assertEquals(PurchaseRange.Error.REVERSED, PurchaseRange.read("3500", "2000", true).error);

        PurchaseRange blank = PurchaseRange.read("", "", false);
        assertNull(blank.error);
        assertEquals(-1L, blank.minimum);
        assertEquals(-1L, blank.maximum);
    }

    @Test
    public void listingsMustHaveEverySelectedOptionVerified() throws JSONException {
        ListingRepository.Listing cameraOnly = listing("camera-only", 25_000_000, 45_000, "rear_camera");
        ListingRepository.Listing both = listing("both", 25_000_000, 45_000, "rear_camera", "seat_heat");
        ListingRepository.Dataset dataset = dataset(cameraOnly, both, listing("without-options", 25_000_000, 45_000));
        ListingRepository.Query query = new ListingRepository.Query();
        query.options.add("rear_camera");
        assertEquals(List.of(cameraOnly, both), dataset.search(query));

        query.options.add("seat_heat");
        assertEquals(List.of(both), dataset.search(query));

        query.options.add("surround_view");
        assertEquals(List.of(), dataset.search(query));
    }

    private static ListingRepository.Listing listing(String id, long price, int mileage,
                                                     String... verifiedOptions) throws JSONException {
        return new ListingRepository.Listing(new JSONObject()
                .put("id", id)
                .put("manufacturer", "현대")
                .put("model", "아이오닉 5")
                .put("year", 2024)
                .put("priceType", ListingRepository.CASH)
                .put("priceAmountWon", price)
                .put("mileageKm", mileage)
                .put("verified_option_ids", new JSONArray(List.of(verifiedOptions))));
    }

    private static ListingRepository.Dataset dataset(ListingRepository.Listing... listings) {
        return new ListingRepository.Dataset(List.of(listings), Map.of(), Map.of(), List.of(), List.of(), false);
    }
}
