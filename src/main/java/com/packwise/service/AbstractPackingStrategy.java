package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTemplate;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

import java.util.ArrayList;
import java.util.List;

/**
 * Template Method: fixes the steps of building a starter list (filter the catalog, then add extras)
 * and lets each subclass supply its purpose and its purpose-specific extras.
 */
public abstract class AbstractPackingStrategy implements PackingStrategy {

    protected abstract TripPurpose targetPurpose();

    @Override
    public final List<PackableItem> generateStarterList(Destination destination, Season season, int durationDays,
                                                        List<ItemTemplate> catalog) {
        List<PackableItem> result = new ArrayList<>();
        TripPurpose purpose = targetPurpose();
        for (ItemTemplate template : catalog) {
            if (template.matches(season, purpose)) {
                result.add(template.toPackableItem(durationDays));
            }
        }
        addPurposeSpecificExtras(destination, season, durationDays, result);
        return result;
    }

    /** Hook for subclasses; adds nothing by default. */
    protected void addPurposeSpecificExtras(Destination destination, Season season, int durationDays,
                                            List<PackableItem> items) {
    }
}
