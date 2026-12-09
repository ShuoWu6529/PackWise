package com.packwise.model;

import java.util.Set;

/**
 * Specialized PackableItem for liquids, gels and aerosols that carry a milliliter volume.
 * Always tagged LIQUID so the security rule checks it.
 */
public class LiquidItem extends PackableItem {
    public static final String TYPE = "LIQUID";

    public LiquidItem(String name, String category, double weightKg, double volumeL, int liquidMl, Set<ItemTag> tags) {
        this(null, name, category, weightKg, volumeL, liquidMl, tags);
    }

    public LiquidItem(String id, String name, String category, double weightKg, double volumeL, int liquidMl,
                      Set<ItemTag> tags) {
        super(id, name, category, weightKg, volumeL, liquidMl, withTag(tags, ItemTag.LIQUID));
    }

    @Override
    public String getItemType() {
        return TYPE;
    }
}
