package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

/**
 * Under-seat personal item (e.g., 16L daypack). Always travels in the cabin.
 */
public class PersonalItem extends Luggage {
    public static final String CATEGORY = "PERSONAL_ITEM";

    public PersonalItem(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        super(id, name, dimensions, maxCapacityL, emptyWeightKg);
    }

    public static PersonalItem createDefault(String id) {
        return new PersonalItem(id, "Personal Backpack (16L)", new Dimensions(40, 30, 15), 16.0, 0.7);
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
        return policy.getPersonalItemAllowance();
    }
}
