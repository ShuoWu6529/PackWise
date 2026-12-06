package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Abstract airline tier policy defining baggage allowances, weight caps, and dimension limits.
 * Subclassed by BudgetAirlinePolicy, StandardAirlinePolicy, and PremiumAirlinePolicy.
 */
public abstract class AirlinePolicy {
    public abstract String getTierCode();
    public abstract String getTierName();
    public abstract String getDescription();

    public abstract int getMaxPersonalItems();
    public abstract int getMaxCarryOns();
    public abstract int getMaxCheckedBags();

    public abstract double getMaxPersonalItemWeightKg();
    public abstract double getMaxCarryOnWeightKg();
    public abstract double getMaxCheckedWeightKg();

    public abstract Dimensions getMaxPersonalItemDimensions();
    public abstract Dimensions getMaxCarryOnDimensions();
    public abstract Dimensions getMaxCheckedDimensions();
}
