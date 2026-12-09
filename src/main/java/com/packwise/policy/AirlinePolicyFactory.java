package com.packwise.policy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory + Flyweight for airline tier policies.
 * Policies hold only constant data, so every Trip can safely share the same object.
 * The factory keeps a pool of the policies it has already created and returns the
 * existing object instead of creating a new one each time.
 */
public final class AirlinePolicyFactory {
    public static final String DEFAULT_TIER = "STANDARD";
    private static final List<String> TIER_CODES = List.of("BUDGET", "STANDARD", "PREMIUM");
    private static final Map<String, AirlinePolicy> POOL = new ConcurrentHashMap<>();

    private AirlinePolicyFactory() {
    }

    /** Returns the shared policy for a tier code (case-insensitive); a missing code means Standard. */
    public static AirlinePolicy fromCode(String tierCode) {
        String code = (tierCode == null || tierCode.isBlank()) ? DEFAULT_TIER : tierCode.trim().toUpperCase();
        if (!TIER_CODES.contains(code)) {
            throw new IllegalArgumentException("Unknown airline tier: " + tierCode);
        }
        return POOL.computeIfAbsent(code, AirlinePolicyFactory::create);
    }

    /** All tiers in display order (Budget, Standard, Premium). */
    public static List<AirlinePolicy> getAllTiers() {
        List<AirlinePolicy> tiers = new ArrayList<>();
        for (String code : TIER_CODES) {
            tiers.add(fromCode(code));
        }
        return tiers;
    }

    private static AirlinePolicy create(String code) {
        return switch (code) {
            case "BUDGET" -> new BudgetAirlinePolicy();
            case "PREMIUM" -> new PremiumAirlinePolicy();
            default -> new StandardAirlinePolicy();
        };
    }
}
