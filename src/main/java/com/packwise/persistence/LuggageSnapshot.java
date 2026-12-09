package com.packwise.persistence;

import com.packwise.model.Luggage;
import com.packwise.model.LuggageFactory;
import com.packwise.model.PackableItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Saved form of one bag: which preset bag it is (category + id such as "carryon-2") and the items packed in it.
 */
public record LuggageSnapshot(String id, String category, List<ItemSnapshot> items) {

    public static LuggageSnapshot from(Luggage bag) {
        List<ItemSnapshot> saved = new ArrayList<>();
        for (PackableItem item : bag.getItems()) {
            saved.add(ItemSnapshot.from(item));
        }
        return new LuggageSnapshot(bag.getId(), bag.getCategory(), saved);
    }

    public Luggage toLuggage() {
        Luggage bag = LuggageFactory.restore(category, id);
        if (items != null) {
            for (ItemSnapshot item : items) {
                bag.addItem(item.toItem());
            }
        }
        return bag;
    }
}
