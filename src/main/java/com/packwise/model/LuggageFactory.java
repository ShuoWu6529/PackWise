package com.packwise.model;

/**
 * Factory for the preset bags. Creates the n-th bag of a category and rebuilds a saved bag from its id.
 * Bag ids always look like "<prefix>-<number>" (personal-1, carryon-2, checked-1, ...).
 */
public final class LuggageFactory {
    private LuggageFactory() {
    }

    public static Luggage create(String category, int number) {
        return switch (normalize(category)) {
            case PersonalItem.CATEGORY -> PersonalItem.createDefault(number);
            case CarryOn.CATEGORY -> CarryOn.createDefault(number);
            case CheckedBag.CATEGORY -> CheckedBag.createDefault(number);
            default -> throw new IllegalArgumentException("Unknown bag category: " + category);
        };
    }

    public static String idFor(String category, int number) {
        String prefix = switch (normalize(category)) {
            case PersonalItem.CATEGORY -> PersonalItem.ID_PREFIX;
            case CarryOn.CATEGORY -> CarryOn.ID_PREFIX;
            case CheckedBag.CATEGORY -> CheckedBag.ID_PREFIX;
            default -> throw new IllegalArgumentException("Unknown bag category: " + category);
        };
        return prefix + "-" + number;
    }

    /** Rebuilds a saved bag; the id must have been made by this factory. */
    public static Luggage restore(String category, String id) {
        int number;
        try {
            number = Integer.parseInt(id.substring(id.lastIndexOf('-') + 1));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Unrecognised bag id: " + id);
        }
        Luggage bag = create(category, number);
        if (!bag.getId().equals(id)) {
            throw new IllegalArgumentException("Bag id " + id + " does not match category " + category + ".");
        }
        return bag;
    }

    private static String normalize(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Bag category is required.");
        }
        return category.trim().toUpperCase();
    }
}
