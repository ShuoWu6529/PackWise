package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Normal / standard economy carrier tier: 1 personal item + 1 carry-on (max 10 kg).
 */
public class StandardAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("Personal Items", 1, 8.0, new Dimensions(42, 32, 18));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("Carry-Ons", 1, 10.0, new Dimensions(55, 38, 23));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("Checked Bags", 0, 23.0, new Dimensions(78, 50, 32));

    @Override
    public String getTierCode() {
        return "NORMAL";
    }

    @Override
    public String getTierName() {
        return "Normal Airline";
    }

    @Override
    public String getDescription() {
        return "Includes 1 Personal Item (max 8 kg) + 1 Carry-On (max 10 kg). Checked bags are extra.";
    }

    @Override
    public BaggageAllowance getPersonalItemAllowance() {
        return PERSONAL_ITEM;
    }

    @Override
    public BaggageAllowance getCarryOnAllowance() {
        return CARRY_ON;
    }

    @Override
    public BaggageAllowance getCheckedBagAllowance() {
        return CHECKED_BAG;
    }
}
