package com.packwise.persistence;

import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;
import com.packwise.model.PackableItemFactory;

import java.util.Set;

/**
 * Saved form of one PackableItem. Keeps the item's id and type (general, liquid, battery)
 * so it comes back exactly the same after a restart.
 */
public record ItemSnapshot(String id, String itemType, String name, String category, double weightKg,
                           double volumeL, int liquidMl, int batteryMah, Set<ItemTag> tags) {

    public static ItemSnapshot from(PackableItem item) {
        return new ItemSnapshot(item.getId(), item.getItemType(), item.getName(), item.getCategory(),
                item.getWeightKg(), item.getVolumeL(), item.getLiquidMl(), item.getBatteryMah(), item.getTags());
    }

    public PackableItem toItem() {
        return PackableItemFactory.create(id, itemType, name, category, weightKg, volumeL, liquidMl, batteryMah, tags);
    }
}
