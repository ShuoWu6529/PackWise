package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Budget / low-cost carrier tier: 1 personal item only (max 7 kg).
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
        return "Includes 1 Personal Item only (max 7 kg). No free Carry-On or Checked Bag.";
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
