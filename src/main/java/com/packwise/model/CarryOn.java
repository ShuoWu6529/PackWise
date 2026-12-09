package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

/**
 * Overhead-bin carry-on suitcase (default 38L). Travels in the cabin.
 */
public class CarryOn extends Luggage {
    public static final String CATEGORY = "CARRY_ON";

    public CarryOn(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        super(id, name, dimensions, maxCapacityL, emptyWeightKg);
    }

    public static CarryOn createDefault(String id) {
        return new CarryOn(id, "Carry-On Spinner (38L)", new Dimensions(55, 38, 23), 38.0, 2.8);
    }

    @Override
    public String getCategory() {
        return CATEGORY;
    }

    @Override
    public boolean isCabinBag() {
        return true;
    }

    @Override
    public BaggageAllowance getAllowance(AirlinePolicy policy) {
        return policy.getCarryOnAllowance();
    }
}
