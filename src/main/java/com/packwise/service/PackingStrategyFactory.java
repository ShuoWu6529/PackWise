package com.packwise.service;

import com.packwise.model.TripPurpose;

/**
 * Factory that picks the PackingStrategy for a trip purpose.
 * Keeps the PackingStrategy interface free of references to its own implementations.
 */
public final class PackingStrategyFactory {
    private PackingStrategyFactory() {
    }

    public static PackingStrategy forPurpose(TripPurpose purpose) {
        if (purpose == null) {
            throw new IllegalArgumentException("Trip purpose is required.");
        }
        return switch (purpose) {
            case BUSINESS -> new BusinessPackingStrategy();
            case LEISURE -> new LeisurePackingStrategy();
            case OUTDOOR -> new OutdoorPackingStrategy();
        };
    }
}
