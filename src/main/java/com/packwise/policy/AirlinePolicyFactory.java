package com.packwise.policy;

import java.util.List;

/**
 * Factory for creating AirlinePolicy instances from tier codes.
 */
public final class AirlinePolicyFactory {
    private AirlinePolicyFactory() {
    }

    public static AirlinePolicy fromCode(String tierCode) {
        if (tierCode == null) {
            return new StandardAirlinePolicy();
        }
        return switch (tierCode.trim().toUpperCase()) {
            case "BUDGET" -> new BudgetAirlinePolicy();
            case "NORMAL", "STANDARD" -> new StandardAirlinePolicy();
            case "PREMIUM" -> new PremiumAirlinePolicy();
            case "TRANSPACIFIC" -> new TranspacificAirlinePolicy();
            default -> throw new IllegalArgumentException("Unknown airline tier: " + tierCode);
        };
    }

    public static List<AirlinePolicy> getAllTiers() {
        return List.of(
                new BudgetAirlinePolicy(),
                new StandardAirlinePolicy(),
                new PremiumAirlinePolicy(),
                new TranspacificAirlinePolicy()
        );
    }
}
