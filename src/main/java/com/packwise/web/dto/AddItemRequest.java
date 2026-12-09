package com.packwise.web.dto;

import com.packwise.model.ItemTag;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * JSON body of POST /api/items. itemType is GENERAL, LIQUID, BATTERY or FOOD (blank = detect from the data).
 * Converts its tag names into ItemTag values.
 */
public record AddItemRequest(String itemType, String name, String category, double weightKg, double volumeL,
                             int liquidMl, int batteryMah, List<String> tags, String targetBagId) {

    public Set<ItemTag> toItemTags() {
        Set<ItemTag> parsed = EnumSet.noneOf(ItemTag.class);
        if (tags == null) {
            return parsed;
        }
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                parsed.add(EnumParser.parse(ItemTag.class, tag, "item tag"));
            }
        }
        return parsed;
    }
}
