package com.packwise.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Factory creating the appropriate PackableItem subtype (General, LiquidItem, BatteryItem, or Food)
 * so callers and the UI only supply attributes relevant to that item type.
 */
public final class PackableItemFactory {
    private PackableItemFactory() {
    }

    public static PackableItem create(String itemType, String name, String category,
                                      double weightKg, double volumeL,
                                      int liquidMl, int batteryMah, Set<ItemTag> tags) {
        String type = (itemType == null || itemType.isBlank()) ? "GENERAL" : itemType.trim().toUpperCase();
        Set<ItemTag> tagSet = (tags == null || tags.isEmpty())
                ? EnumSet.noneOf(ItemTag.class)
                : EnumSet.copyOf(tags);

        return switch (type) {
            case "LIQUID" -> new LiquidItem(name, category, weightKg, volumeL, liquidMl, tagSet);
            case "BATTERY" -> new BatteryItem(name, category, weightKg, volumeL, batteryMah, tagSet);
            case "FOOD" -> {
                tagSet.add(ItemTag.PROHIBITED_FOOD);
                yield new PackableItem(name, (category == null || category.isBlank()) ? "Food" : category,
                        weightKg, volumeL, 0, tagSet);
            }
            default -> {
                if (liquidMl > 0 || tagSet.contains(ItemTag.LIQUID)) {
                    yield new LiquidItem(name, category, weightKg, volumeL, liquidMl, tagSet);
                }
                if (batteryMah > 0 || tagSet.contains(ItemTag.LITHIUM_BATTERY)) {
                    yield new BatteryItem(name, category, weightKg, volumeL, batteryMah, tagSet);
                }
                yield new PackableItem(name, category, weightKg, volumeL, 0, tagSet);
            }
        };
    }
}
