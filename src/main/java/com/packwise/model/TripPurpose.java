package com.packwise.model;

import java.util.Optional;

/**
 * Why the traveler is going. Each purpose carries its own luggage advice, so adding a purpose
 * means adding one constant here instead of editing if-chains elsewhere (Open/Closed).
 */
public enum TripPurpose {
    BUSINESS("4-Wheel Spinner & Wrinkle-Free Divider", false),
    LEISURE(null, false),
    OUTDOOR("Ergonomic Backpack Straps / Compression Straps", true);

    private final String luggageFeature;
    private final boolean weatherExposed;

    TripPurpose(String luggageFeature, boolean weatherExposed) {
        this.luggageFeature = luggageFeature;
        this.weatherExposed = weatherExposed;
    }

    /** A luggage feature that suits this kind of trip, if any. */
    public Optional<String> getLuggageFeature() {
        return Optional.ofNullable(luggageFeature);
    }

    /** True when the luggage is likely to be out in the weather (e.g. hiking). */
    public boolean isWeatherExposed() {
        return weatherExposed;
    }
}
