package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

import java.util.EnumSet;
import java.util.List;

public class BusinessPackingStrategy extends AbstractPackingStrategy {
    @Override
    protected TripPurpose targetPurpose() {
        return TripPurpose.BUSINESS;
    }

    @Override
    protected void addPurposeSpecificExtras(Destination destination, Season season, int durationDays,
                                            List<PackableItem> items) {
        items.add(new PackableItem("Work Notebook & Pen", "Business", 0.35, 0.6, 0, EnumSet.noneOf(ItemTag.class)));
    }
}
