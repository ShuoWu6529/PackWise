package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

import java.util.EnumSet;
import java.util.List;

public class OutdoorPackingStrategy extends AbstractPackingStrategy {
    @Override
    protected TripPurpose targetPurpose() {
        return TripPurpose.OUTDOOR;
    }

    @Override
    protected void addPurposeSpecificExtras(Destination destination, Season season, int durationDays,
                                            List<PackableItem> items) {
        items.add(new PackableItem("Compact First-Aid Kit", "Outdoor", 0.4, 1.0, 0, EnumSet.of(ItemTag.ESSENTIAL)));
        if (destination.isRainyIn(season)) {
            items.add(new PackableItem("Waterproof Pack Cover", "Outdoor", 0.2, 0.4, 0, EnumSet.noneOf(ItemTag.class)));
        }
    }
}
