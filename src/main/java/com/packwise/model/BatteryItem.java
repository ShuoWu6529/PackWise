package com.packwise.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Specialized PackableItem for power banks and lithium-battery devices with a mAh capacity rating.
 */
public class BatteryItem extends PackableItem {
    public static final int MAX_AIRLINE_MAH = 27000; // ~100 Wh at 3.7V FAA/IATA cabin cap
    private int batteryMah;

    public BatteryItem(String name, String category, double weightKg, double volumeL, int batteryMah, Set<ItemTag> tags) {
        super(name, category, weightKg, volumeL, 0, withTag(tags, ItemTag.LITHIUM_BATTERY));
        if (batteryMah < 0) {
            throw new IllegalArgumentException("Battery capacity (mAh) cannot be negative.");
        }
        this.batteryMah = batteryMah;
    }

    public int getBatteryMah() {
        return batteryMah;
    }

    public void setBatteryMah(int batteryMah) {
        if (batteryMah < 0) {
            throw new IllegalArgumentException("Battery capacity (mAh) cannot be negative.");
        }
        this.batteryMah = batteryMah;
    }

    @Override
    public String getItemType() {
        return "BATTERY";
    }

    private static Set<ItemTag> withTag(Set<ItemTag> tags, ItemTag required) {
        Set<ItemTag> copy = (tags == null || tags.isEmpty()) ? EnumSet.noneOf(ItemTag.class) : EnumSet.copyOf(tags);
        copy.add(required);
        return copy;
    }
}
