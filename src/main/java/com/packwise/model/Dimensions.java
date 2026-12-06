package com.packwise.model;

/**
 * Immutable value object representing external luggage dimensions in centimeters.
 */
public class Dimensions {
    private final double heightCm;
    private final double widthCm;
    private final double depthCm;

    public Dimensions(double heightCm, double widthCm, double depthCm) {
        if (heightCm <= 0 || widthCm <= 0 || depthCm <= 0) {
            throw new IllegalArgumentException("Dimensions must be positive.");
        }
        this.heightCm = heightCm;
        this.widthCm = widthCm;
        this.depthCm = depthCm;
    }

    public double getHeightCm() {
        return heightCm;
    }

    public double getWidthCm() {
        return widthCm;
    }

    public double getDepthCm() {
        return depthCm;
    }

    public double getLinearCm() {
        return heightCm + widthCm + depthCm;
    }

    public boolean fitsWithin(Dimensions maxAllowed) {
        return heightCm <= maxAllowed.heightCm
                && widthCm <= maxAllowed.widthCm
                && depthCm <= maxAllowed.depthCm;
    }

    public String formatted() {
        return String.format("%.0f x %.0f x %.0f cm", heightCm, widthCm, depthCm);
    }
}
