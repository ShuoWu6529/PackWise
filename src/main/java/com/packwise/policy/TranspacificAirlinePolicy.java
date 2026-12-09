package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Transpacific long-haul carrier tier: 1 personal item + 1 carry-on + 2 checked bags (23 kg each).
 */
public class TranspacificAirlinePolicy extends AirlinePolicy {
    @Override
    public String getTierCode() {
        return "TRANSPACIFIC";
    }

    @Override
    public String getTierName() {
        return "Transpacific Airline";
    }

    @Override
    public String getDescription() {
        return "Includes 1 Personal Item + 1 Carry-On (max 14 kg) + 2 Checked Bags (max 23 kg each).";
    }

    @Override
    public int getMaxPersonalItems() {
        return 1;
    }

    @Override
    public int getMaxCarryOns() {
        return 1;
    }

    @Override
    public int getMaxCheckedBags() {
        return 2;
    }

    @Override
    public double getMaxPersonalItemWeightKg() {
        return 10.0;
    }

    @Override
    public double getMaxCarryOnWeightKg() {
        return 14.0;
    }

    @Override
    public double getMaxCheckedWeightKg() {
        return 23.0;
    }

    @Override
    public Dimensions getMaxPersonalItemDimensions() {
        return new Dimensions(45, 35, 20);
    }

    @Override
    public Dimensions getMaxCarryOnDimensions() {
        return new Dimensions(56, 40, 25);
    }

    @Override
    public Dimensions getMaxCheckedDimensions() {
        return new Dimensions(80, 52, 32);
    }
}
