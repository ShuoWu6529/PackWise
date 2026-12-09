package com.packwise.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Specialized PackableItem for liquids, gels, and aerosols that carry a milliliter volume.
 */
public class LiquidItem extends PackableItem {
    public LiquidItem(String name, String category, double weightKg, double volumeL, int liquidMl, Set<ItemTag> tags) {
        super(name, category, weightKg, volumeL, liquidMl, withTag(tags, ItemTag.LIQUID));
    }

    @Override
    public String getItemType() {
        return "LIQUID";
    }

    private static Set<ItemTag> withTag(Set<ItemTag> tags, ItemTag required) {
        Set<ItemTag> copy = (tags == null || tags.isEmpty()) ? EnumSet.noneOf(ItemTag.class) : EnumSet.copyOf(tags);
        copy.add(required);
        return copy;
    }
}
