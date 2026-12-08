package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Budget / low-cost carrier tier: strict personal-item-only allowance and tight weight caps.
 */
public class BudgetAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("personal item", 1, 7.0, new Dimensions(40, 30, 18));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("carry-on bag", 0, 7.0, new Dimensions(50, 35, 20));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("checked bag", 0, 15.0, new Dimensions(75, 48, 30));

    @Override
    public String getTierCode() {
        return "BUDGET";
    }

    @Override
    public String getTierName() {
        return "Budget Airline";
    }

    @Override
    public String getDescription() {
        return "1 Personal Item (max 7 kg) included; Carry-On & Checked bags incur extra fees.";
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
