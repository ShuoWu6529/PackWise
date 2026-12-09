package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Normal / standard economy carrier tier: 1 personal item + 1 carry-on (max 10 kg).
 */
public class StandardAirlinePolicy extends AirlinePolicy {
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
    public int getMaxPersonalItems() {
        return 1;
    }

    @Override
    public int getMaxCarryOns() {
        return 1;
    }

    @Override
    public int getMaxCheckedBags() {
        return 0;
    }

    @Override
    public double getMaxPersonalItemWeightKg() {
        return 8.0;
    }

    @Override
    public double getMaxCarryOnWeightKg() {
        return 10.0;
    }

    @Override
    public double getMaxCheckedWeightKg() {
        return 23.0;
    }

    @Override
    public Dimensions getMaxPersonalItemDimensions() {
        return new Dimensions(42, 32, 18);
    }

    @Override
    public Dimensions getMaxCarryOnDimensions() {
        return new Dimensions(55, 38, 23);
    }

    @Override
    public Dimensions getMaxCheckedDimensions() {
        return new Dimensions(78, 50, 32);
    }
}
