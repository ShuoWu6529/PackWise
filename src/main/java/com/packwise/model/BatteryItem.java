package com.packwise.model;

import java.util.Set;

/**
 * Specialized PackableItem for power banks and lithium-battery devices with a mAh capacity rating.
 * Always tagged LITHIUM_BATTERY so the security rule checks where it is packed.
 */
public class BatteryItem extends PackableItem {
    public static final String TYPE = "BATTERY";

    private int batteryMah;

    public BatteryItem(String name, String category, double weightKg, double volumeL, int batteryMah, Set<ItemTag> tags) {
        this(null, name, category, weightKg, volumeL, batteryMah, tags);
    }

    public BatteryItem(String id, String name, String category, double weightKg, double volumeL, int batteryMah,
                       Set<ItemTag> tags) {
        super(id, name, category, weightKg, volumeL, 0, withTag(tags, ItemTag.LITHIUM_BATTERY));
        this.batteryMah = requireNonNegative(batteryMah);
    }

    @Override
    public int getBatteryMah() {
        return batteryMah;
    }

    @Override
    public void setBatteryMah(int batteryMah) {
        this.batteryMah = requireNonNegative(batteryMah);
    }

    private static int requireNonNegative(int batteryMah) {
        if (batteryMah < 0) {
            throw new IllegalArgumentException("Battery capacity (mAh) cannot be negative.");
        }
        return batteryMah;
    }

    @Override
    public String getItemType() {
        return TYPE;
    }
}
