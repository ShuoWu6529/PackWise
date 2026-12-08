package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Premium / business-class carrier tier: generous cabin weight and 2 checked bags (32 kg each).
 */
public class PremiumAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("personal item", 1, 10.0, new Dimensions(45, 35, 20));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("carry-on bag", 1, 14.0, new Dimensions(56, 40, 25));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("checked bag", 2, 32.0, new Dimensions(80, 52, 32));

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
        return "1 Personal Item + 1 Carry-On (max 14 kg) + 2 Checked Bags (max 32 kg each) included.";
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
