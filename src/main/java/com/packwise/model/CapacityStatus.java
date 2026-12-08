package com.packwise.model;

/**
 * How full a luggage container is, based on its fill percentage.
 * SAFE: below 85%, TIGHT: 85% to 100%, OVERFLOW: above 100%.
 */
public enum CapacityStatus {
    SAFE,
    TIGHT,
    OVERFLOW
}
