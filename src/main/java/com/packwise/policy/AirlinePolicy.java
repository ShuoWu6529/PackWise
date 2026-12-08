package com.packwise.policy;

/**
 * Abstract airline tier policy. Each tier describes itself and provides one BaggageAllowance
 * per kind of bag. Subclassed by BudgetAirlinePolicy, StandardAirlinePolicy and PremiumAirlinePolicy.
 */
public abstract class AirlinePolicy {
    public abstract String getTierCode();

    public abstract String getTierName();

    public abstract String getDescription();

    public abstract BaggageAllowance getPersonalItemAllowance();

    public abstract BaggageAllowance getCarryOnAllowance();

    public abstract BaggageAllowance getCheckedBagAllowance();
}
