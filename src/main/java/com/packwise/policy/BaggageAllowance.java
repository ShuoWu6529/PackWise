package com.packwise.policy;

import com.packwise.model.Dimensions;

/**
 * Immutable value object describing what an airline tier allows for ONE kind of bag:
 * how many may be brought, the maximum weight of each, and the maximum external size.
 */
public class BaggageAllowance {
    private final String bagType;
    private final int maxCount;
    private final double maxWeightKg;
    private final Dimensions maxDimensions;

    public BaggageAllowance(String bagType, int maxCount, double maxWeightKg, Dimensions maxDimensions) {
        if (bagType == null || bagType.isBlank()) {
            throw new IllegalArgumentException("Bag type cannot be blank.");
        }
        if (maxCount < 0 || maxWeightKg <= 0 || maxDimensions == null) {
            throw new IllegalArgumentException("Allowance needs a non-negative count, a positive weight and dimensions.");
        }
        this.bagType = bagType;
        this.maxCount = maxCount;
        this.maxWeightKg = maxWeightKg;
        this.maxDimensions = maxDimensions;
    }

    public String getBagType() {
        return bagType;
    }

    public int getMaxCount() {
        return maxCount;
    }

    public double getMaxWeightKg() {
        return maxWeightKg;
    }

    public Dimensions getMaxDimensions() {
        return maxDimensions;
    }
}
