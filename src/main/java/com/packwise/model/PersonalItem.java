package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

/**
 * Under-seat personal item (e.g., 16L daypack). Always travels in the cabin.
 */
public class PersonalItem extends Luggage {
    public static final String CATEGORY = "PERSONAL_ITEM";
    public static final String ID_PREFIX = "personal";

    public PersonalItem(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        super(id, name, dimensions, maxCapacityL, emptyWeightKg);
    }

    /** The preset bag number n of this kind, e.g. id "personal-2", name "Personal Backpack #2 (16L)". */
    public static PersonalItem createDefault(int number) {
        return new PersonalItem(ID_PREFIX + "-" + requirePositive(number),
                "Personal Backpack" + numberSuffix(number) + " (16L)", new Dimensions(40, 30, 15), 16.0, 0.7);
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
