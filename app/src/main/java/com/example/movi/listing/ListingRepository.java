package com.example.movi.listing;

import android.content.res.AssetManager;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ListingRepository {
    public static final String ROOT = "mockdata/";
    public static final String CASH = "CASH";
    public static final String MONTHLY = "MONTHLY";
    public static final String TRANSFER = "TRANSFER";

    private static String normalizeKeyword(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    static final class Inspection {
        // A missing report and a report confirming zero repairs are distinct.
        final boolean recorded;
        final Map<String, String> repairs;
        final String frame, accident, insurance;

        Inspection(JSONObject item) throws JSONException {
            JSONObject report = item.optJSONObject("inspection");
            JSONArray panels = report == null ? null : report.optJSONArray("repairs");
            recorded = panels != null;
            Map<String, String> work = new LinkedHashMap<>();
            if (recorded) {
                for (int i = 0; i < panels.length(); i++) {
                    JSONObject panel = panels.getJSONObject(i);
                    work.put(panel.getString("part"), panel.getString("type"));
                }
            }
            repairs = Collections.unmodifiableMap(work);
            frame = report == null || report.isNull("frame") ? "" : report.getString("frame");
            accident = item.isNull("accidentHistory") ? "" : item.getString("accidentHistory");
            insurance = item.isNull("insuranceHistory") ? "" : item.getString("insuranceHistory");
        }
    }

    public static final class Listing {
        public final String id, manufacturer, model, modelCode, trim, fuel, priceType, imagePath, status;
        public final String transmission, exteriorColor;
        public final int year, mileage;
        public final long price, transferAmount;
        public final List<String> options;
        final List<String> photoPaths;
        final Inspection inspection;

        Listing(JSONObject item) throws JSONException {
            id = item.getString("id");
            inspection = new Inspection(item);
            manufacturer = item.getString("manufacturer");
            model = item.getString("model");
            modelCode = item.optString("modelCode");
            trim = item.isNull("trim") ? "" : item.optString("trim");
            fuel = item.isNull("fuel") ? "" : item.optString("fuel");
            transmission = item.isNull("transmission") ? "" : item.optString("transmission");
            exteriorColor = item.isNull("exteriorColor") ? "" : item.optString("exteriorColor");
            year = item.getInt("year");
            mileage = item.optInt("mileageKm", -1);
            price = item.optLong("priceAmountWon", -1);
            transferAmount = item.optLong("transferAmountWon", -1);
            priceType = item.optString("priceType");
            imagePath = item.isNull("imagePath") ? "" : item.optString("imagePath");
            List<String> paths = new ArrayList<>();
            JSONArray gallery = item.optJSONArray("detailPhotos");
            if (gallery != null) {
                for (int i = 0; i < gallery.length(); i++) {
                    if (!gallery.isNull(i) && !gallery.getString(i).isEmpty()) paths.add(gallery.getString(i));
                }
            }
            if (paths.isEmpty() && !imagePath.isEmpty()) paths.add(imagePath);
            photoPaths = Collections.unmodifiableList(paths);
            status = item.optString("saleStatus");
            JSONArray optionIds = item.optJSONArray("verified_option_ids");
            List<String> verified = new ArrayList<>();
            if (optionIds != null) {
                for (int i = 0; i < optionIds.length(); i++) verified.add(optionIds.getString(i));
            }
            options = Collections.unmodifiableList(verified);
        }

        Listing(Listing source, long price, String status) {
            this.id = source.id;
            this.inspection = source.inspection;
            this.manufacturer = source.manufacturer;
            this.model = source.model;
            this.modelCode = source.modelCode;
            this.trim = source.trim;
            this.fuel = source.fuel;
            this.transmission = source.transmission;
            this.exteriorColor = source.exteriorColor;
            this.year = source.year;
            this.mileage = source.mileage;
            this.price = price;
            this.priceType = source.priceType;
            this.transferAmount = source.transferAmount;
            this.imagePath = source.imagePath;
            this.photoPaths = source.photoPaths;
            this.status = status;
            this.options = source.options;
        }

        public String title() {
            return manufacturer + " " + model;
        }

        public String mileageLabel() {
            return mileage < 0 ? "주행거리 미확인" : String.format(Locale.KOREA, "%,dkm", mileage);
        }

        public String priceLabel() {
            if (price < 0) return "가격 미확인";
            String amount = amountLabel(price);
            return MONTHLY.equals(priceType) || TRANSFER.equals(priceType) ? "월 " + amount : amount;
        }

        public static String amountLabel(long amount) {
            if (amount < 0) return "미확인";
            return amount != 0 && amount % 10_000 == 0
                    ? String.format(Locale.KOREA, "%,d만 원", amount / 10_000)
                    : String.format(Locale.KOREA, "%,d원", amount);
        }
    }

    public static final class Query {
        public String manufacturer = "", model = "", modelCode = "", trim = "", fuel = "", priceType = "", keyword = "";
        public int year;
        public long minPrice = -1, maxPrice = -1, minMileage = -1, maxMileage = -1;
        public final Set<String> options = new LinkedHashSet<>();

        public Bundle save() {
            Bundle state = new Bundle();
            state.putString("manufacturer", manufacturer);
            state.putString("model", model);
            state.putString("modelCode", modelCode);
            state.putString("trim", trim);
            state.putString("fuel", fuel);
            state.putString("priceType", priceType);
            state.putString("keyword", keyword);
            state.putInt("year", year);
            state.putLong("minPrice", minPrice);
            state.putLong("maxPrice", maxPrice);
            state.putLong("maxMileage", maxMileage);
            state.putLong("minMileage", minMileage);
            state.putStringArrayList("options", new ArrayList<>(options));
            return state;
        }

        boolean hasConditions() {
            return !manufacturer.isEmpty() || !model.isEmpty() || !modelCode.isEmpty() || !trim.isEmpty() || year != 0
                    || !fuel.isEmpty() || !priceType.isEmpty() || minPrice >= 0 || maxPrice >= 0
                    || minMileage >= 0 || maxMileage >= 0 || !options.isEmpty();
        }

        void copyPurchaseConditionsFrom(Query source) {
            fuel = source.fuel;
            priceType = source.priceType;
            minPrice = source.minPrice;
            maxPrice = source.maxPrice;
            minMileage = source.minMileage;
            maxMileage = source.maxMileage;
            options.clear();
            options.addAll(source.options);
        }

        public static Query restore(Bundle state) {
            Query query = new Query();
            if (state == null) return query;
            query.manufacturer = state.getString("manufacturer", "");
            query.model = state.getString("model", "");
            query.modelCode = state.getString("modelCode", "");
            query.trim = state.getString("trim", "");
            query.fuel = state.getString("fuel", "");
            query.priceType = state.getString("priceType", "");
            query.keyword = state.getString("keyword", "");
            query.year = state.getInt("year");
            query.minPrice = state.getLong("minPrice", -1);
            query.maxPrice = state.getLong("maxPrice", -1);
            query.maxMileage = state.getLong("maxMileage", -1);
            query.minMileage = state.getLong("minMileage", -1);
            List<String> selected = state.getStringArrayList("options");
            if (selected != null) query.options.addAll(selected);
            return query;
        }

        private boolean matches(Listing item) {
            boolean distanceMatches = (minMileage < 0 && maxMileage < 0) || (item.mileage >= 0
                    && (minMileage < 0 || item.mileage >= minMileage)
                    && (maxMileage < 0 || item.mileage <= maxMileage));
            boolean priceMatches = (minPrice < 0 && maxPrice < 0)
                    || (item.price >= 0 && (minPrice < 0 || item.price >= minPrice)
                    && (maxPrice < 0 || item.price <= maxPrice));
            return matches(manufacturer, item.manufacturer) && matches(model, item.model)
                    && matches(modelCode, item.modelCode) && matches(fuel, item.fuel)
                    && matches(trim, item.trim)
                    && matches(priceType, item.priceType) && (year == 0 || year == item.year)
                    && normalizeKeyword(item.title()).contains(normalizeKeyword(keyword))
                    && distanceMatches && priceMatches && item.options.containsAll(options);
        }

        private boolean matches(String selected, String actual) {
            return selected.isEmpty() || selected.equals(actual);
        }
    }

    public static final class Dataset {
        public final List<Listing> listings;
        public final Map<String, String> optionNames;
        public final Map<String, List<String>> optionGroups;
        final List<CatalogModel> catalogModels;
        final List<String> manufacturersWithoutModels;
        final boolean manufacturerLookupFailsOnce;

        Dataset(List<Listing> listings, Map<String, String> names, Map<String, List<String>> groups,
                List<CatalogModel> catalogModels, List<String> manufacturersWithoutModels,
                boolean manufacturerLookupFailsOnce) {
            this.listings = Collections.unmodifiableList(listings);
            this.optionNames = Collections.unmodifiableMap(names);
            this.optionGroups = Collections.unmodifiableMap(groups);
            this.catalogModels = Collections.unmodifiableList(catalogModels);
            this.manufacturersWithoutModels = Collections.unmodifiableList(manufacturersWithoutModels);
            this.manufacturerLookupFailsOnce = manufacturerLookupFailsOnce;
        }

        Dataset withListings(List<Listing> updated) {
            return new Dataset(updated, optionNames, optionGroups, catalogModels, manufacturersWithoutModels,
                    manufacturerLookupFailsOnce);
        }

        boolean knowsKeyword(String keyword) {
            String normalized = normalizeKeyword(keyword);
            if (normalized.isEmpty()) return false;
            for (Listing item : listings) {
                if (normalizeKeyword(item.title()).contains(normalized)) return true;
            }
            for (CatalogModel model : catalogModels) {
                if (normalizeKeyword(model.manufacturer + " " + model.model).contains(normalized)) return true;
            }
            return false;
        }

        List<ModelSuggestion> suggestModels(String keyword) {
            String value = normalizeKeyword(keyword);
            if (value.isEmpty()) return Collections.emptyList();
            Map<String, ModelSuggestion> matches = new LinkedHashMap<>();
            for (Listing listing : listings) {
                if (!normalizeKeyword(listing.model).startsWith(value)
                        && !normalizeKeyword(listing.title()).startsWith(value)
                        && !normalizeKeyword(listing.manufacturer).startsWith(value)) continue;
                String key = listing.title() + "/" + listing.modelCode;
                ModelSuggestion suggestion = matches.get(key);
                if (suggestion == null) matches.put(key, new ModelSuggestion(listing));
                else suggestion.include(listing);
            }
            return new ArrayList<>(matches.values());
        }

        CatalogModel catalogModel(String make, String model) {
            for (CatalogModel entry : catalogModels) {
                if ((make == null || make.isEmpty() || entry.manufacturer.equals(make)) && entry.model.equals(model)) {
                    return entry;
                }
            }
            return null;
        }

        public List<Listing> search(Query query) {
            List<Listing> matches = new ArrayList<>();
            for (Listing item : listings) {
                if (query.matches(item)) matches.add(item);
            }
            return matches;
        }

        String optionSummary(Set<String> ids) {
            List<String> names = new ArrayList<>();
            for (String id : ids) {
                String name = optionNames.get(id);
                if (name != null) names.add(name);
            }
            if (names.isEmpty()) return "옵션 " + ids.size() + "개";
            if (names.size() <= 2) return String.join(" · ", names);
            return names.get(0) + " 외 " + (names.size() - 1) + "개";
        }
    }

    static final class ModelSuggestion {
        final Listing listing;
        int firstYear, lastYear;

        ModelSuggestion(Listing listing) {
            this.listing = listing;
            firstYear = lastYear = listing.year;
        }

        void include(Listing item) {
            firstYear = Math.min(firstYear, item.year);
            lastYear = Math.max(lastYear, item.year);
        }
    }

    static final class CatalogModel {
        final String manufacturer, model;
        final boolean yearLookupUnavailable, listingLookupFailsOnce, nextPageFailsOnce;

        CatalogModel(JSONObject entry) throws JSONException {
            manufacturer = entry.getString("manufacturer");
            model = entry.getString("model");
            yearLookupUnavailable = "UNAVAILABLE".equals(entry.optString("yearLookup"));
            listingLookupFailsOnce = "FAIL_ONCE".equals(entry.optString("listingLookup"));
            nextPageFailsOnce = "FAIL_ONCE".equals(entry.optString("nextPageLookup"));
        }
    }

    private final AssetManager assets;

    public ListingRepository(AssetManager assets) {
        this.assets = assets;
    }

    public Dataset load() throws IOException, JSONException {
        List<Listing> listings = new ArrayList<>();
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, List<String>> groups = new LinkedHashMap<>();
        List<CatalogModel> catalogModels = new ArrayList<>();
        List<String> manufacturersWithoutModels = new ArrayList<>();
        boolean manufacturerLookupFailsOnce = false;
        String[] root = assets.list("mockdata");
        if (root == null || root.length == 0) {
            return new Dataset(listings, names, groups, catalogModels, manufacturersWithoutModels, false);
        }
        if (Arrays.asList(root).contains("model-catalog.json")) {
            JSONObject registry = read(ROOT + "model-catalog.json");
            manufacturerLookupFailsOnce = "FAIL_ONCE".equals(registry.optString("manufacturerLookup"));
            JSONArray manufacturers = registry.optJSONArray("manufacturersWithoutModels");
            if (manufacturers != null) {
                for (int i = 0; i < manufacturers.length(); i++) manufacturersWithoutModels.add(manufacturers.getString(i));
            }
            JSONArray models = registry.getJSONArray("models");
            for (int i = 0; i < models.length(); i++) catalogModels.add(new CatalogModel(models.getJSONObject(i)));
        }
        JSONObject catalog = read(ROOT + "option-catalog.json").getJSONObject("catalog");
        String[] categories = {"convenience", "assist", "park", "safety", "seat", "exterior", "media", "electric"};
        String[] labels = {"편의·공조", "운전 보조", "주차·시야", "안전", "시트·실내", "외관·조명", "인포테인먼트", "전동화·구동"};
        for (int index = 0; index < categories.length; index++) {
            JSONArray group = catalog.getJSONArray(categories[index]);
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < group.length(); i++) {
                JSONObject option = group.getJSONObject(i);
                String id = option.getString("option_id");
                names.put(id, option.getString("name"));
                ids.add(id);
            }
            groups.put(labels[index], Collections.unmodifiableList(ids));
        }
        for (String manufacturer : Arrays.asList("hyundai", "kia")) {
            String dir = ROOT + manufacturer;
            String[] files = assets.list(dir);
            if (files == null) continue;
            Arrays.sort(files);
            for (String filename : files) {
                if (!filename.endsWith(".json")) continue;
                JSONArray items = read(dir + "/" + filename).getJSONArray("listings");
                for (int i = 0; i < items.length(); i++) listings.add(new Listing(items.getJSONObject(i)));
            }
        }
        return new Dataset(listings, names, groups, catalogModels, manufacturersWithoutModels, manufacturerLookupFailsOnce);
    }

    private JSONObject read(String path) throws IOException, JSONException {
        try (InputStream source = assets.open(path);
             ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int count; (count = source.read(buffer)) != -1;) data.write(buffer, 0, count);
            return new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
        }
    }
}
