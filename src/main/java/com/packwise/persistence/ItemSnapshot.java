package com.packwise.persistence;

import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;

import java.util.Set;

/**
 * Saved form of one PackableItem. Keeps the item's id so it stays the same after a restart.
 */
public record ItemSnapshot(String id, String name, String category, double weightKg, double volumeL,
                           int liquidMl, Set<ItemTag> tags) {

    public static ItemSnapshot from(PackableItem item) {
        return new ItemSnapshot(item.getId(), item.getName(), item.getCategory(), item.getWeightKg(),
                item.getVolumeL(), item.getLiquidMl(), item.getTags());
    }

    public PackableItem toItem() {
        return new PackableItem(id, name, category, weightKg, volumeL, liquidMl, tags);
    }
}
