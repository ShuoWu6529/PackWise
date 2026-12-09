package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

/**
 * Cargo-hold checked suitcase (default 72L). Not accessible during flight.
 */
public class CheckedBag extends Luggage {
    public static final String CATEGORY = "CHECKED_BAG";

    public CheckedBag(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        super(id, name, dimensions, maxCapacityL, emptyWeightKg);
    }

    public static CheckedBag createDefault(String id) {
        return new CheckedBag(id, "Checked Suitcase (72L)", new Dimensions(75, 48, 30), 72.0, 4.2);
    }

    @Override
    public String getCategory() {
        return CATEGORY;
    }

    @Override
    public boolean isCabinBag() {
        return false;
    }

    @Override
    public BaggageAllowance getAllowance(AirlinePolicy policy) {
        return policy.getCheckedBagAllowance();
    }
}
