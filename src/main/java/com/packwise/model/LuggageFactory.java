package com.packwise.model;

/**
 * Factory that rebuilds a preset bag from its category, e.g. when a saved trip is loaded.
 */
public final class LuggageFactory {
    private LuggageFactory() {
    }

    public static Luggage createDefault(String category, String id) {
        if (category == null) {
            throw new IllegalArgumentException("Bag category is required.");
        }
        return switch (category) {
            case PersonalItem.CATEGORY -> PersonalItem.createDefault(id);
            case CarryOn.CATEGORY -> CarryOn.createDefault(id);
            case CheckedBag.CATEGORY -> CheckedBag.createDefault(id);
            default -> throw new IllegalArgumentException("Unknown bag category: " + category);
        };
    }
}
