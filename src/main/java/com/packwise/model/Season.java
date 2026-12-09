package com.packwise.model;

/**
 * Travel season. Each season carries its own packing reminder (Open/Closed: no switch elsewhere).
 */
public enum Season {
    SPRING("In the spring, pack light layers and rain protection for unpredictable weather."),
    SUMMER("In the summer, pack breathable, lightweight fabrics and sun protection."),
    FALL("In the fall, pack versatile mid-weight layers for cool mornings and evenings."),
    WINTER("In the winter, pack dense, insulated clothing and thermal layers.");

    private final String packingTip;

    Season(String packingTip) {
        this.packingTip = packingTip;
    }

    public String getPackingTip() {
        return packingTip;
    }
}
