package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Premium carrier tier: 1 personal item + 1 carry-on (14 kg) + 1 checked bag (23 kg).
 */
public class PremiumAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("Personal Items", 1, 10.0, new Dimensions(45, 35, 20));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("Carry-Ons", 1, 14.0, new Dimensions(56, 40, 25));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("Checked Bags", 1, 23.0, new Dimensions(80, 52, 32));

    @Override
    public String getTierCode() {
        return "PREMIUM";
    }

    @Override
    public String getTierName() {
        return "Premium Airline";
    }

    @Override
    public String getDescription() {
        return "Includes 1 Personal Item + 1 Carry-On (max 14 kg) + 1 Checked Bag (max 23 kg).";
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
