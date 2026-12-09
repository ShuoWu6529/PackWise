package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Budget / low-cost carrier tier: 1 personal item only (max 7 kg).
 */
public class BudgetAirlinePolicy extends AirlinePolicy {
    private static final BaggageAllowance PERSONAL_ITEM =
            new BaggageAllowance("Personal Items", 1, 7.0, new Dimensions(40, 30, 18));
    private static final BaggageAllowance CARRY_ON =
            new BaggageAllowance("Carry-Ons", 0, 7.0, new Dimensions(50, 35, 20));
    private static final BaggageAllowance CHECKED_BAG =
            new BaggageAllowance("Checked Bags", 0, 15.0, new Dimensions(75, 48, 30));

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
        return "Includes 1 Personal Item only (max 7 kg). No free Carry-On or Checked Bag.";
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
