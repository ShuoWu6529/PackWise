package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Standard full-service carrier tier: 1 personal item, 1 carry-on (10 kg), 1 checked bag (23 kg).
 */
public class StandardAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("personal item", 1, 8.0, new Dimensions(42, 32, 18));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("carry-on bag", 1, 10.0, new Dimensions(55, 38, 23));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("checked bag", 1, 23.0, new Dimensions(78, 50, 32));

    @Override
    public String getTierCode() {
        return "STANDARD";
    }

    @Override
    public String getTierName() {
        return "Standard Airline";
    }

    @Override
    public String getDescription() {
        return "1 Personal Item + 1 Carry-On (max 10 kg) + 1 Checked Bag (max 23 kg) included.";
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
