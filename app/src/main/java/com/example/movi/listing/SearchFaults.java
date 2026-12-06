package com.example.movi.listing;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** One-shot failures for exercising the local search flow in a debug build. */
public final class SearchFaults {
    private final Set<String> pending = new HashSet<>();
    private final Set<String> attempted = new HashSet<>();

    public SearchFaults(String stages) {
        if (stages != null) pending.addAll(Arrays.asList(stages.split(",")));
    }

    synchronized void check(String stage) throws IOException {
        if (take(stage)) throw new IOException("Simulated search failure: " + stage);
    }

    synchronized boolean take(String stage) {
        return pending.remove(stage);
    }

    synchronized void failFirstAttempt(String key) throws IOException {
        if (attempted.add(key)) throw new IOException("Mock lookup failed: " + key);
    }

    synchronized void enable(String stage) {
        pending.add(stage);
    }
}
