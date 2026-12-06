package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Budget / low-cost carrier tier: strict personal-item-only allowance and tight weight caps.
 */
public class BudgetAirlinePolicy extends AirlinePolicy {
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
    public int getMaxPersonalItems() {
        return 1;
    }

    @Override
    public int getMaxCarryOns() {
        return 0;
    }

    @Override
    public int getMaxCheckedBags() {
        return 0;
    }

    @Override
    public double getMaxPersonalItemWeightKg() {
        return 7.0;
    }

    @Override
    public double getMaxCarryOnWeightKg() {
        return 7.0;
    }

    @Override
    public double getMaxCheckedWeightKg() {
        return 15.0;
    }

    @Override
    public Dimensions getMaxPersonalItemDimensions() {
        return new Dimensions(40, 30, 18);
    }

    @Override
    public Dimensions getMaxCarryOnDimensions() {
        return new Dimensions(50, 35, 20);
    }

    @Override
    public Dimensions getMaxCheckedDimensions() {
        return new Dimensions(75, 48, 30);
    }
}
